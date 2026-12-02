#!/usr/bin/env python3
"""Generate the Morphe patch data from Vie Show's original ARM64 XAPK."""

import argparse
import hashlib
import struct
import zipfile
from io import BytesIO
from pathlib import Path

from display_names import DICTIONARY_START, display_name_edits
from movie_titles import alternate_string_edits

ROOT = Path(__file__).resolve().parents[1]
ORIGINAL_SHA256 = "659a9a17244acb2bd64b99b2fdd39f1cb049546365e924fad6db66eb7e0e6650"
SNAPSHOT_START = 0x45C0
STRING_ALLOC = 0x4695
STRING_FILL = 0x35552
STRING_COUNT = 33717
RODATA_END = 0x3D6660
EH_FRAME_END = 0x3D66A2
TEXT_START = 0x3E0000
SECTION_HEADERS = 0x9D00D0
MASK = 0xFFFFFFFF
HASH_MASK = (1 << 30) - 1
SELECTORS = tuple(range(0xFE00, 0xFE10))
INVERSE_1025 = pow(1025, -1, 1 << 32)
INVERSE_32769 = pow(32769, -1, 1 << 32)
INVERSE_9 = pow(9, -1, 1 << 32)


def require(condition, message):
    if not condition:
        raise ValueError(message)


def uvar(data, offset):
    result = 0
    shift = 0
    while True:
        byte = data[offset]
        offset += 1
        result |= (byte & 0x7F) << shift
        if byte & 0x80:
            return result, offset
        shift += 7


def encode_uvar(value):
    result = bytearray()
    while value >= 0x80:
        result.append(value & 0x7F)
        value >>= 7
    result.append(value | 0x80)
    return bytes(result)


def units(text):
    encoded = text.encode("utf-16le", errors="surrogatepass")
    return struct.unpack(f"<{len(encoded) // 2}H", encoded)


def combine(state, unit):
    state = ((state + unit) * 1025) & MASK
    return state ^ (state >> 6)


def undo_xor(value, shift):
    result = value
    for n in range(shift, 32, shift):
        result ^= value >> n
    return result


def uncombine(state, unit):
    return (undo_xor(state, 6) * INVERSE_1025 - unit) & MASK


def hash_state(code_units):
    result = 0
    for unit in code_units:
        result = combine(result, unit)
    return result


def dart_hash(text):
    result = (hash_state(units(text)) * 9) & MASK
    result ^= result >> 11
    return ((result * 32769) & HASH_MASK) or 1


def undo_finalize(value):
    return (undo_xor((value * INVERSE_32769) & MASK, 11) * INVERSE_9) & MASK


def forward_states(initial):
    states = {initial: ()}
    for _ in range(4):
        states = {
            combine(state, unit): path + (unit,)
            for state, path in states.items()
            for unit in SELECTORS
        }
    return states


def backward_states(state, depth):
    if depth == 0:
        yield state, ()
        return
    for unit in SELECTORS:
        for predecessor, path in backward_states(uncombine(state, unit), depth - 1):
            yield predecessor, path + (unit,)


def retain_hash(original, translation, existing):
    # The serialized canonical table retains its original slots. Keep the exact
    # 30-bit hash using invisible selectors after a word joiner, away from letters.
    target = dart_hash(original)
    for marker in ("\u2060", "\u2060\u2060", "\u2060\u2060\u2060"):
        start = hash_state(units(translation + marker))
        forward = forward_states(start)
        for high in range(4):
            end = undo_finalize(target | (high << 30))
            for state, suffix in backward_states(end, 4):
                if state not in forward:
                    continue
                candidate = translation + marker + "".join(map(chr, forward[state] + suffix))
                if candidate not in existing:
                    require(dart_hash(candidate) == target, "Dart hash did not round-trip")
                    return candidate
    raise ValueError(f"No hash-preserving translation found for {translation!r}")


def strings(data):
    allocation = STRING_ALLOC
    fill = STRING_FILL
    for _ in range(STRING_COUNT):
        alloc_start = allocation
        fill_start = fill
        alloc_value, allocation = uvar(data, allocation)
        fill_value, fill = uvar(data, fill)
        require(alloc_value == fill_value, "The snapshot's string records disagree")
        encoding = "utf-16le" if fill_value & 1 else "latin-1"
        end = fill + (fill_value >> 1) * (2 if fill_value & 1 else 1)
        value = data[fill:end].decode(encoding, errors="surrogatepass")
        yield value, alloc_start, allocation, fill_start, end
        fill = end
    require(uvar(data, allocation)[0] == 65538, "Unexpected canonical table capacity")


def change_u64(edits, offset, value):
    edits.append((offset, offset + 8, struct.pack("<Q", value)))


def apply(data, edits):
    previous = 0
    result = BytesIO()
    for start, end, replacement in sorted(edits):
        require(previous <= start <= end <= len(data), "Overlapping or invalid patch records")
        result.write(data[previous:start])
        result.write(replacement)
        previous = end
    result.write(data[previous:])
    return result.getvalue()


def translation_edits(data, translations):
    original_strings = list(strings(data))
    by_text = {obj[0]: obj[1:] for obj in original_strings}
    existing = set(by_text)
    edits = []
    missing = sorted(set(translations) - existing)
    require(not missing, f"Translations missing from this build: {', '.join(missing)}")
    for original, translation in translations.items():
        a_start, a_end, f_start, f_end = by_text[original]
        replacement = retain_hash(original, translation, existing)
        existing.add(replacement)
        encoded = replacement.encode("utf-16le")
        tag = encode_uvar(len(encoded) | 1)
        edits.extend([(a_start, a_end, tag), (f_start, f_end, tag + encoded)])
    return edits


def build(data, labels, display_names, bilingual_booking=False):
    snapshot, display_code, table = display_name_edits(data, display_names, encode_uvar, bilingual_booking)
    edits = [*labels, *snapshot]
    # Move the data image and unwind section into the unused space ahead of
    # the executable segment. Dart's image references are relative to that image.
    original_length = struct.unpack_from("<Q", data, SNAPSHOT_START + 4)[0] + 4
    length_delta = sum(len(replacement) - (end - start) for start, end, replacement in edits)
    new_length = original_length + length_delta
    image_start = SNAPSHOT_START + ((original_length + 63) & ~63)
    new_image_start = SNAPSHOT_START + ((new_length + 63) & ~63)
    image_shift = new_image_start - image_start
    require(0 <= image_shift < TEXT_START - EH_FRAME_END, "The new image exceeds the ELF segment padding")
    require(struct.unpack_from("<QQ", data, image_start) == (RODATA_END - image_start, 0), "Unexpected Dart image geometry")
    old_stream_end = SNAPSHOT_START + original_length
    edits.append((old_stream_end, image_start, bytes(new_image_start - SNAPSHOT_START - new_length)))
    change_u64(edits, SNAPSHOT_START + 4, new_length - 4)
    change_u64(edits, 0x270 + 4 * 24 + 16, RODATA_END + image_shift - SNAPSHOT_START)
    readonly_end = EH_FRAME_END + image_shift
    if table:
        require(readonly_end <= DICTIONARY_START, "The Dart image overlaps the display dictionary")
        readonly_end = DICTIONARY_START + len(table)
        require(readonly_end <= TEXT_START, "The display dictionary exceeds read-only ELF padding")
    change_u64(edits, 0x40 + 56 + 32, readonly_end)
    change_u64(edits, 0x40 + 56 + 40, readonly_end)
    change_u64(edits, SECTION_HEADERS + 5 * 64 + 32, RODATA_END + image_shift - 0x340)
    change_u64(edits, SECTION_HEADERS + 6 * 64 + 16, RODATA_END + image_shift)
    change_u64(edits, SECTION_HEADERS + 6 * 64 + 24, RODATA_END + image_shift)
    for field in (RODATA_END + 0x1C, RODATA_END + 0x31):
        displacement = struct.unpack_from("<i", data, field)[0]
        edits.append((field, field + 4, struct.pack("<i", displacement - image_shift)))
    require(not any(data[EH_FRAME_END:TEXT_START]), "Unexpected data in ELF alignment padding")
    edits.append((EH_FRAME_END, EH_FRAME_END + image_shift, b""))
    if table:
        edits.append((DICTIONARY_START, readonly_end, table))
    patched = apply(data, edits)
    require(len(data) == len(patched), "The ELF file changed size")
    require(patched[TEXT_START:SECTION_HEADERS] == data[TEXT_START:SECTION_HEADERS], "Executable contents changed")
    require(patched[new_image_start:RODATA_END + image_shift] == data[image_start:RODATA_END], "Data image contents changed")
    return sorted(edits + display_code)


def write_recipe(path, stock, edits, patched):
    require(len(stock) == len(patched), "The patched library changed size")
    with path.open("wb") as recipe:
        recipe.write(hashlib.sha256(stock).digest())
        recipe.write(hashlib.sha256(patched).digest())
        recipe.write(struct.pack(">I", len(edits)))
        for start, end, replacement in sorted(edits):
            recipe.write(struct.pack(">III", start, end, len(replacement)))
            recipe.write(replacement)


def read_pairs(filename):
    pairs = [tuple(field.replace(r"\n", "\n") for field in line.split("\t"))
             for line in (ROOT / filename).read_text().splitlines() if line]
    translations = dict(pairs)
    require(len(translations) == len(pairs), f"Duplicate source in {filename}")
    return translations


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("xapk", type=Path)
    parser.add_argument("recipe", type=Path)
    parser.add_argument("--library-output", type=Path)
    parser.add_argument("--traditional-recipe", type=Path)
    parser.add_argument("--combined-recipe", type=Path)
    args = parser.parse_args()
    with zipfile.ZipFile(args.xapk) as bundle:
        with zipfile.ZipFile(BytesIO(bundle.read("config.arm64_v8a.apk"))) as split:
            data = split.read("lib/arm64-v8a/libapp.so")
    require(hashlib.sha256(data).hexdigest() == ORIGINAL_SHA256, "Unsupported Vie Show ARM64 library")
    translations = read_pairs("translations.tsv")
    display_names = read_pairs("display_names.tsv")
    movie_names = read_pairs("movie_names.tsv")
    require(not (display_names.keys() & movie_names.keys()), "Movie titles overlap other display names")
    display_names.update((f"第{number}廳", f"Aud. {number}") for number in range(1, 41))
    package_prefix = "套票內容："
    for name, value in list(display_names.items()):
        if name.startswith(package_prefix):
            display_names.setdefault(package_prefix + " " + name[len(package_prefix):], value)
    labels = translation_edits(data, translations)
    edits = build(data, labels, display_names)
    patched = apply(data, edits)
    write_recipe(args.recipe, data, edits, patched)
    if args.traditional_recipe:
        traditional = build(data, [], None) + alternate_string_edits(data, movie_language="zh-TW")
        write_recipe(args.traditional_recipe, data, traditional, apply(data, traditional))
    if args.combined_recipe:
        combined = build(data, labels, {**display_names, **movie_names}, bilingual_booking=True)
        combined += alternate_string_edits(data, movie_language="en")
        write_recipe(args.combined_recipe, data, combined, apply(data, combined))
    if args.library_output:
        args.library_output.write_bytes(patched)
    print(f"Verified Dart hashes for {len(translations)} built-in labels and added "
          f"{len(display_names)} display mappings and {len(movie_names)} catalogue title mappings.")


if __name__ == "__main__":
    main()
