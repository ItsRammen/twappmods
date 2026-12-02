"""Choose alternate display strings in Vie Show 1.0.5 card layouts."""

import struct

from keystone import KS_ARCH_ARM64, KS_MODE_LITTLE_ENDIAN, Ks


TEXT_START = 0x3E0000
TEXT_END = 0x9CEAF0
DISPLAY_CODE_START = TEXT_END + 0x380
NEXT_SEGMENT = 0x9D0000
SECTION_HEADERS = 0x9D00D0
CARD_TITLE_LOADS = (
    (0x6CF1F4, 0, 2),  # Booking list
    (0x6CFA90, 1, 2),  # Booking grid
    (0x63C790, 1, 2),  # Search results
)
BOOKING_TITLE_LOAD = (0x6FCD9C, 0, 2)
CINEMA_TITLE_LOAD = (0x6E66E8, 0, 2)
BOOKING_FLOW_TITLE_LOAD = (0x623580, 0, 2)  # Collapsible header in seats, tickets and checkout
TITLE_LOADS = (*CARD_TITLE_LOADS, BOOKING_TITLE_LOAD, CINEMA_TITLE_LOAD, BOOKING_FLOW_TITLE_LOAD)
BOOKING_SUBTITLE_LOAD = (0x6FCDE4, 0, 2)
BOOKING_SUBTITLE_DATA = 0x6FCE0C
CINEMA_SUBTITLE_LOAD = (0x6E6730, 0, 2)
CINEMA_SUBTITLE_DATA = 0x6E6758
SUBTITLE_LOADS = (BOOKING_SUBTITLE_LOAD, CINEMA_SUBTITLE_LOAD)
SUBTITLE_DATA_SITES = (BOOKING_SUBTITLE_DATA, CINEMA_SUBTITLE_DATA)


def words(*instructions):
    return struct.pack(f"<{len(instructions)}I", *instructions)


def load_word(destination, receiver, offset):
    # LDUR Wt, [Xn, #signed_imm9]
    return 0xB8400000 | (offset << 12) | (receiver << 5) | destination


def branch(source, destination):
    delta = destination - source
    if delta % 4 or not -(1 << 27) <= delta < (1 << 27):
        raise ValueError("The movie card branch is out of range")
    return 0x14000000 | ((delta // 4) & 0x03FFFFFF)


def alternate_string_edits(stock, *, movie_language=None):
    loads = []
    if movie_language == "en":
        # title_E is explicitly English. title is also used as the detail
        # screen's English subtitle but can be Chinese in some records.
        loads.extend((site, receiver, result, 0x17, (0x8F, 0x13), 0x17)
                     for site, receiver, result in TITLE_LOADS)
        loads.extend((site, receiver, result, 0x13, (0x93,), 0x17)
                     for site, receiver, result in SUBTITLE_LOADS)
    elif movie_language == "zh-TW":
        loads.extend((site, receiver, result, 0x17, (0x93,), 0x17)
                     for site, receiver, result in TITLE_LOADS)
    edits = []
    trampolines = bytearray()
    machine = Ks(KS_ARCH_ARM64, KS_MODE_LITTLE_ENDIAN)
    for site, receiver, result, original, candidates, fallback in loads:
        expected = words(load_word(result, receiver, original))
        if stock[site:site + 4] != expected:
            raise ValueError(f"Unexpected card string load at {site:#x}")
        stub = TEXT_END + len(trampolines)
        edits.append((site, site + 4, words(branch(site, stub))))
        code = ["stp x16, x17, [sp, #-32]!", "mrs x17, nzcv", "str x17, [sp, #16]"]
        for index, candidate in enumerate(candidates):
            code.extend([
                f"ldur w{result}, [x{receiver}, #{candidate}]",
                f"cmp w{result}, w22",
                f"b.eq next_{index}",
                f"add x16, x{result}, x28, lsl #32",
                "ldur w17, [x16, #7]",
                f"cbz w17, next_{index}",
            ])
            # The fallback movie field is only a safe alternate if its
            # contents fit Dart's single-byte string representation.
            if candidate == 0x13:
                code.extend(["ldur w17, [x16, #-1]", "ubfx w17, w17, #12, #20",
                             "cmp w17, #94", f"b.ne next_{index}"])
            code.extend(["b done", f"next_{index}:"])
        code.extend([
            f"ldur w{result}, [x{receiver}, #{fallback}]",
            "done:", "ldr x17, [sp, #16]", "msr nzcv, x17",
            "ldp x16, x17, [sp], #32", f"b {site + 4:#x}",
        ])
        payload, _ = machine.asm("\n".join(code), addr=stub, as_bytes=True)
        trampolines.extend(payload)

    if movie_language == "en":
        # The Chinese subtitle also serves as its accessibility label.
        # Its Text widget can then bypass the global English name lookup.
        for site in SUBTITLE_DATA_SITES:
            if stock[site:site + 4] != words(0xB800B020):
                raise ValueError(f"Unexpected booking subtitle Text initialization at {site:#x}")
            stub = TEXT_END + len(trampolines)
            edits.append((site, site + 4, words(branch(site, stub))))
            payload, _ = machine.asm(f"""
                stur w0, [x1, #0xb]
                stur w0, [x1, #0x3b]
                b {site + 4:#x}
            """, addr=stub, as_bytes=True)
            trampolines.extend(payload)

    new_end = TEXT_END + len(trampolines)
    if new_end > DISPLAY_CODE_START or any(stock[TEXT_END:new_end]):
        raise ValueError("The card string code exceeds its ELF padding")
    edits.append((TEXT_END, new_end, bytes(trampolines)))
    return edits


def executable_segment_edits(stock, new_end):
    if new_end > NEXT_SEGMENT:
        raise ValueError("The new display code exceeds ELF executable padding")
    edits = []
    segment_size = new_end - TEXT_START
    for field in (0x40 + 2 * 56 + 32, 0x40 + 2 * 56 + 40, SECTION_HEADERS + 7 * 64 + 32):
        if struct.unpack_from("<Q", stock, field)[0] != TEXT_END - TEXT_START:
            raise ValueError(f"Unexpected executable segment size at {field:#x}")
        edits.append((field, field + 8, struct.pack("<Q", segment_size)))
    return edits
