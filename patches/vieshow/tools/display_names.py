"""Build 1.0.5 English display strings and render-time lookups."""

import struct

from keystone import KS_ARCH_ARM64, KS_MODE_LITTLE_ENDIAN, Ks

from display_patterns import FORMAT_CODE
from member_menu import BENEFITS_ACTION, GUARANTEE_URL, LANGUAGE_ACTION, PRIVACY_URL, member_caption, member_menu_edits
from movie_titles import DISPLAY_CODE_START, branch, executable_segment_edits, load_word, words


STOCK_OBJECTS = 169488
STOCK_POOL_SIZE = 36553
POOL_FIRST_OFFSET = 0x10
TEXT_BUILD_SITE = 0x6102BC
WEEKDAY_SITE = 0x769128
UNRATED_ASSET_SITE = 0x619FE0
UNRECOGNIZED_RATING_SITE = 0x61A2F4
UNRATED_ASSET = "assets/icons/vieshow_unrated.png"
GENERAL_RATING_SITE = 0x61A2E0
GENERAL_RATING_ASSET = "assets/icons/vieshow_rating_g.png"
PACKAGE_DESCRIPTION_LINES = 0x796EFC
PACKAGE_FIELDS = (
    ("package_name", 0x796E48, 1, 0x0F, 0x13, 0),
    ("package_description", 0x796EB4, 3, 0x33, 0x37, 0),
)
TICKET_INFO_FIELD = ("ticket_info_description", 0x70CEB8, 0, 0x37, 0x0F, 2)
INFO_FIELDS = (*PACKAGE_FIELDS, TICKET_INFO_FIELD)
# Localize the name before the order card adds indentation and a quantity.
ORDER_ITEM_FIELDS = (
    ("order_ticket_name", 0x62B494, 0, None, 7, 3),
    ("order_concession_name", 0x62B8E0, 0, None, 7, 5),
)
CONCESSION_NAME_FIELDS = (
    ("concession_list_name", 0x6FABDC, 3, 0x17, 0x13, 2),
    ("concession_detail_name", 0x636BF4, 6, 0x17, 0x13, 3),
    ("concession_picker_name", 0x63BD88, 1, 0x17, 0x13, 0),
)
DISPLAY_FIELDS = (*INFO_FIELDS, *ORDER_ITEM_FIELDS, *CONCESSION_NAME_FIELDS)
BOOKING_HEADER_BADGE_HEIGHT = 0x623654
BOOKING_INFO_LABEL_WIDTH = 0x6E56A4
RATING_ASSETS = (
    (UNRATED_ASSET, UNRATED_ASSET_SITE, 0xF9471000, (UNRATED_ASSET_SITE, UNRECOGNIZED_RATING_SITE)),
    (GENERAL_RATING_ASSET, GENERAL_RATING_SITE, 0xF9475C00, (GENERAL_RATING_SITE,)),
    ("assets/icons/vieshow_rating_r.png", 0x61A098, 0xF9472000, (0x61A098,)),
    ("assets/icons/vieshow_rating_pg15.png", 0x61A12C, 0xF9473000, (0x61A12C,)),
    ("assets/icons/vieshow_rating_pg12.png", 0x61A1C0, 0xF9474000, (0x61A1C0,)),
    ("assets/icons/vieshow_rating_p.png", 0x61A254, 0xF9475000, (0x61A254,)),
)
DICTIONARY_START = 0x3DD580
WEEKDAYS = ("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")


def encode_ref(number):
    digits = [0x80 | (number & 0x7F)]
    while number >= 0x80:
        number >>= 7
        digits.append(number & 0x7F)
    return bytes(reversed(digits))


def string_snapshot_edits(stock, values, encode_unsigned):
    # Dart allocates every object before reading any fill records. Append a
    # noncanonical String cluster and pool entries so existing IDs and slots
    # keep pointing to the same objects.
    tags = []
    payloads = []
    for value in values:
        try:
            payload = value.encode("latin-1")
            tag = len(payload) << 1
        except UnicodeEncodeError:
            payload = value.encode("utf-16le")
            tag = len(payload) | 1
        encoded_tag = encode_unsigned(tag)
        tags.append(encoded_tag)
        payloads.append(encoded_tag + payload)
    count = len(tags)
    edits = []
    for begin, end, old, new in (
        (0x4686, 0x4689, STOCK_OBJECTS, STOCK_OBJECTS + count),
        (0x4689, 0x468B, 845, 846),
        (0x2E041, 0x2E044, STOCK_POOL_SIZE, STOCK_POOL_SIZE + count),
        (0x257B6B, 0x257B6E, STOCK_POOL_SIZE, STOCK_POOL_SIZE + count),
    ):
        if stock[begin:end] != encode_unsigned(old):
            raise ValueError(f"Unexpected Dart snapshot field at {begin:#x}")
        edits.append((begin, end, encode_unsigned(new)))
    refs = b"".join(b"\x11" + encode_ref(STOCK_OBJECTS + i + 1) for i in range(count))
    alloc = bytes.fromhex("0021d7") + encode_unsigned(count) + b"".join(tags)
    edits.extend([
        (0x35552, 0x35552, alloc),
        (0x276873, 0x276873, refs),
        (0x31BEDA, 0x31BEDA, b"".join(payloads)),
    ])
    return edits


def render_code(display_names, pool_offsets, bilingual_booking):
    keys = sorted(
        ((key.encode("utf-16le"), pool_offsets[value]) for key, value in display_names.items()),
        key=lambda entry: (len(entry[0]), entry[0]),
    )
    if not keys or not keys[0][0]:
        raise ValueError("Display name lookup requires nonempty keys")
    max_length = max(len(key) for key, _ in keys)
    # Index the first entry for each UTF-16 length. Only strings of that
    # length need to be compared, including generated runtime labels.
    table = bytearray(4 * (max_length // 2 + 1))
    previous_length = 0
    for key, pool_offset in keys:
        if len(key) != previous_length:
            struct.pack_into("<I", table, 2 * len(key), len(table))
            previous_length = len(key)
        # Pool slots are eight bytes apart. Store the slot index in the table.
        table.extend(struct.pack("<HH", len(key), pool_offset // 8))
        table.extend(key)
        table.extend(bytes(-len(key) % 4))
    table.extend(words(0))

    machine = Ks(KS_ARCH_ARM64, KS_MODE_LITTLE_ENDIAN)
    info_loads = "\n".join(localized_field_code(*field) for field in DISPLAY_FIELDS)
    info_entries = "\n".join(f"b {label}" for label, *_ in DISPLAY_FIELDS)
    preserve_subtitle = """
        add x9, x27, #0x1e, lsl #12
        ldr x9, [x9, #0x108]
        ldur w10, [x0, #0x13]
        cmp w9, w10
        b.ne translate
        ldur w10, [x0, #0x3b]
        cmp w10, w3
        b.eq done
    translate:
    """ if bilingual_booking else ""
    # Exact replacements are preloaded by Dart. Dynamic formats build a
    # display-only string without changing the source or calling Dart.
    display, _ = machine.asm(f"""
        b text_display
        {info_entries}
    text_display:
        sub sp, sp, #208
        stp x7, x8, [sp, #0]
        stp x9, x10, [sp, #16]
        stp x11, x12, [sp, #32]
        stp x13, x14, [sp, #48]
        mrs x9, nzcv
        str x9, [sp, #64]
        str x30, [sp, #72]
        cmp w3, w22
        b.eq done
        {preserve_subtitle}
        ldur w9, [x3, #-1]
        ubfx w9, w9, #12, #20
        cmp w9, #95
        b.ne done
        bl find_two_byte
        cbz w14, format_dynamic
        b done
    find_exact:
        cmp w3, w22
        b.eq not_found
        ldur w9, [x3, #-1]
        ubfx w9, w9, #12, #20
        cmp w9, #95
        b.ne not_found
    find_two_byte:
        ldur w9, [x3, #7]
        add x8, x3, #15
    find_display_slice:
        cmp w9, #{max_length}
        b.hi not_found
        adrp x10, {DICTIONARY_START & ~0xfff:#x}
        add x10, x10, #{DICTIONARY_START & 0xfff}
        lsr w11, w9, #1
        ldr w11, [x10, w11, uxtw #2]
        cbz w11, not_found
        add x10, x10, w11, uxtw
    next_entry:
        ldrh w11, [x10]
        cmp w11, w9
        b.ne not_found
        add x12, x10, #4
        add x14, x12, w9, uxtw
        mov x11, x8
    compare_unit:
        ldrh w13, [x11], #2
        ldrh w7, [x12], #2
        cmp w13, w7
        b.ne skip_entry
        cmp x12, x14
        b.ne compare_unit
        ldrh w9, [x10, #2]
        ldr x3, [x27, x9, lsl #3]
        mov w14, #1
        ret
    skip_entry:
        add x10, x14, #3
        and x10, x10, #-4
        b next_entry
    not_found:
        mov w14, #0
        ret
    done:
        ldr x9, [sp, #64]
        ldr x30, [sp, #72]
        msr nzcv, x9
        ldp x7, x8, [sp, #0]
        ldp x9, x10, [sp, #16]
        ldp x11, x12, [sp, #32]
        ldp x13, x14, [sp, #48]
        add sp, sp, #208
        stur x3, [x29, #-48]
        b {TEXT_BUILD_SITE + 4:#x}
        {info_loads}
        {API_ENGLISH_CODE}
        {CONCESSION_NAME_CODE}
        {FORMAT_CODE}
    """, addr=DISPLAY_CODE_START, as_bytes=True)
    payload = display
    weekday_address = DISPLAY_CODE_START + len(payload)
    weekday, _ = machine.asm(f"""
        adr x16, weekdays
        ldr w16, [x16, x2, lsl #2]
        ldr x0, [x27, x16]
        b {WEEKDAY_SITE + 24:#x}
    weekdays:
        .word 0
    """, addr=weekday_address, as_bytes=True)
    payload += weekday[:-4] + words(*(pool_offsets[day] for day in WEEKDAYS))
    return bytes(payload), weekday_address, bytes(table)


def localized_field_code(label, site, result, alternate, original, receiver):
    # Resolve display text after the sale record is built. Use a known
    # translation or an alternate when it contains Latin letters.
    restore_text = "ldr x3, [sp, #72]" if result != 3 else ""
    alternate_code = "" if alternate is None else f"""
        cbnz w14, {label}_done
        ldur w7, [x{receiver}, #{alternate}]
        cmp w7, w22
        b.eq {label}_done
        add x8, x7, x28, lsl #32
        ldur w9, [x8, #-1]
        ubfx w9, w9, #12, #20
        cmp w9, #94
        b.ne {label}_done
        ldur w9, [x8, #7]
        lsr w9, w9, #1
        cbz w9, {label}_done
        add x10, x8, #15
    {label}_scan:
        ldrb w11, [x10], #1
        orr w11, w11, #0x20
        sub w11, w11, #97
        cmp w11, #25
        b.ls {label}_english
        subs w9, w9, #1
        b.ne {label}_scan
        b {label}_done
    {label}_english:
        mov x3, x8
    """
    lookup_code = f"""
        ldur w3, [x{receiver}, #{original}]
        add x3, x3, x28, lsl #32
        bl find_exact
        {alternate_code}
    """
    if label == "package_description":
        lookup_code = package_description_code(alternate, original)
    elif label.startswith("concession_"):
        lookup_code = concession_name_code(label, alternate, original, receiver)
    return f"""
    {label}:
        sub sp, sp, #96
        stp x7, x8, [sp]
        stp x9, x10, [sp, #16]
        stp x11, x12, [sp, #32]
        stp x13, x14, [sp, #48]
        mrs x9, nzcv
        stp x9, x3, [sp, #64]
        str x30, [sp, #80]
        {lookup_code}
    {label}_done:
        mov w{result}, w3
        {restore_text}
        ldr x9, [sp, #64]
        msr nzcv, x9
        ldr x30, [sp, #80]
        ldp x7, x8, [sp]
        ldp x9, x10, [sp, #16]
        ldp x11, x12, [sp, #32]
        ldp x13, x14, [sp, #48]
        add sp, sp, #96
        b {site + 4:#x}
    """


# w7 is a compressed String. Return its pointer in x8 and a nonzero w14
# for Latin text with Western punctuation, including UTF-16 curly quotes.
API_ENGLISH_CODE = """
    find_api_english:
        cmp w7, w22
        b.eq not_found
        add x8, x7, x28, lsl #32
        ldur w9, [x8, #-1]
        ubfx w9, w9, #12, #20
        sub w9, w9, #94
        cmp w9, #1
        b.hi not_found
        ldur w10, [x8, #7]
        lsr w10, w10, #1
        cbz w10, not_found
        add x11, x8, #15
        mov w14, #0
    api_english_scan:
        cbnz w9, api_english_wide
        ldrb w12, [x11], #1
        b api_english_character
    api_english_wide:
        ldrh w12, [x11], #2
    api_english_character:
        cmp w12, #0xff
        b.ls api_english_letter
        sub w13, w12, #2, lsl #12
        cmp w13, #0x6f
        b.hi not_found
    api_english_letter:
        orr w12, w12, #0x20
        sub w12, w12, #97
        cmp w12, #25
        cinc w14, w14, ls
        subs w10, w10, #1
        b.ne api_english_scan
        ret
"""


# Match a known APP product with the TI or MU suffix removed. This only
# returns a replacement when the remaining name exists in the dictionary.
CONCESSION_NAME_CODE = """
    find_concession_name:
        cmp w3, w22
        b.eq not_found
        ldur w9, [x3, #-1]
        ubfx w9, w9, #12, #20
        cmp w9, #95
        b.ne not_found
        str x30, [sp, #88]
        bl find_two_byte
        cbnz w14, concession_name_return
        bl find_concession_suffix
    concession_name_return:
        ldr x30, [sp, #88]
        ret
    find_concession_suffix:
        ldur w9, [x3, #7]
        cmp w9, #12
        b.lo not_found
        add x8, x3, #15
        ldr w7, [x8]
        movz w11, #65
        movk w11, #80, lsl #16
        cmp w7, w11
        b.ne not_found
        ldrh w7, [x8, #4]
        cmp w7, #80
        b.ne not_found
        add x11, x8, w9, uxtw
        ldur w7, [x11, #-4]
        movz w12, #84
        movk w12, #73, lsl #16
        cmp w7, w12
        b.eq concession_suffix_found
        movz w12, #77
        movk w12, #85, lsl #16
        cmp w7, w12
        b.ne not_found
    concession_suffix_found:
        sub x11, x11, #4
    concession_trim_space:
        ldrh w7, [x11, #-2]!
        cmp w7, #32
        b.eq concession_trim_space
        cmp w7, #0x3000
        b.eq concession_trim_space
        add x11, x11, #2
        sub w9, w11, w8
        b find_display_slice
"""


def concession_name_code(label, alternate, original, receiver):
    restore_item = "ldr x3, [sp, #72]" if receiver == 3 else ""
    return f"""
        ldur w7, [x{receiver}, #{alternate}]
        bl find_api_english
        cbz w14, {label}_original
        mov x3, x8
        b {label}_done
    {label}_original:
        ldur w3, [x{receiver}, #{alternate}]
        add x3, x3, x28, lsl #32
        bl find_concession_name
        cbnz w14, {label}_done
        {restore_item}
        ldur w3, [x{receiver}, #{original}]
        add x3, x3, x28, lsl #32
        cmp w3, w22
        b.eq {label}_alternate
        ldur w9, [x3, #7]
        cbz w9, {label}_alternate
        bl find_concession_name
        b {label}_done
    {label}_alternate:
        {restore_item}
        ldur w3, [x{receiver}, #{alternate}]
        add x3, x3, x28, lsl #32
    """


def package_description_code(alternate, original):
    # After trying API English, match the saved website wording against
    # either the full Chinese description or the body after its prefix.
    return f"""
        ldur w7, [x0, #{alternate}]
        bl find_api_english
        cbz w14, package_description_original
        mov x3, x8
        b package_description_done
    package_description_original:
        ldur w3, [x0, #{original}]
        add x3, x3, x28, lsl #32
        cmp w3, w22
        b.eq package_description_done
        ldur w9, [x3, #-1]
        ubfx w9, w9, #12, #20
        cmp w9, #95
        b.ne package_description_done
        bl find_two_byte
        cbnz w14, package_description_done
        ldur w9, [x3, #7]
        cmp w9, #12
        b.lo package_description_done
        add x8, x3, #15
        ldr x7, [x8]
        movz x11, #{ord("套"):#x}
        movk x11, #{ord("票"):#x}, lsl #16
        movk x11, #{ord("內"):#x}, lsl #32
        movk x11, #{ord("容"):#x}, lsl #48
        cmp x7, x11
        b.ne package_description_done
        ldrh w7, [x8, #8]
        cmp w7, #58
        b.eq package_description_body
        mov w11, #0xff1a
        cmp w7, w11
        b.ne package_description_done
    package_description_body:
        add x8, x8, #10
        sub w9, w9, #10
    package_description_space:
        cbz w9, package_description_done
        ldrh w7, [x8]
        cmp w7, #32
        b.eq package_description_skip
        cmp w7, #0x3000
        b.ne package_description_lookup
    package_description_skip:
        add x8, x8, #2
        sub w9, w9, #2
        b package_description_space
    package_description_lookup:
        bl find_display_slice
    """


def display_name_edits(stock, display_names, encode_unsigned, bilingual_booking=False):
    member_label = member_caption(display_names is not None)
    values = []
    if display_names is not None:
        values = list(dict.fromkeys([*display_names.values(), *WEEKDAYS]))
        values.extend(asset for asset, *_ in RATING_ASSETS)
    values.extend([LANGUAGE_ACTION, member_label, GUARANTEE_URL, PRIVACY_URL])
    if display_names is not None:
        values.append(BENEFITS_ACTION)
    values = list(dict.fromkeys(values))
    pool_offsets = {
        value: POOL_FIRST_OFFSET + (STOCK_POOL_SIZE + i) * 8
        for i, value in enumerate(values)
    }
    snapshot = string_snapshot_edits(stock, values, encode_unsigned)
    if display_names is None:
        menu, end = member_menu_edits(stock, DISPLAY_CODE_START, pool_offsets, member_label)
        return snapshot, executable_segment_edits(stock, end) + menu, b""
    payload, weekday_address, table = render_code(display_names, pool_offsets, bilingual_booking)
    machine = Ks(KS_ARCH_ARM64, KS_MODE_LITTLE_ENDIAN)
    checks = [
        (TEXT_BUILD_SITE, words(0xF81D03A3)),
        (WEEKDAY_SITE, words(0x9140AB60, 0xF940F800, 0x8B020810, 0xB840F201, 0x8B1C8021, 0xAA0103E0)),
        (PACKAGE_DESCRIPTION_LINES, words(0xD2800080, 0xB8037060, 0xAA0003E2)),
        (BOOKING_HEADER_BADGE_HEIGHT, words(0x1E669000)),
        (BOOKING_INFO_LABEL_WIDTH, words(0x91406760, 0xF9418000)),
    ]
    code = [
        (TEXT_BUILD_SITE, TEXT_BUILD_SITE + 4, words(branch(TEXT_BUILD_SITE, DISPLAY_CODE_START))),
        (WEEKDAY_SITE, WEEKDAY_SITE + 4, words(branch(WEEKDAY_SITE, weekday_address))),
        # Flutter stores maxLines as a tagged Smi. Allow four lines and
        # keep the stock array allocation that follows at two elements.
        (PACKAGE_DESCRIPTION_LINES, PACKAGE_DESCRIPTION_LINES + 12,
         words(0xD2800100, 0xB8037060, 0xD2800082)),
        (BOOKING_HEADER_BADGE_HEIGHT, BOOKING_HEADER_BADGE_HEIGHT + 4, words(0x1E665000)),
        # buildInfoRow uses a SizedBox to align the labels. Load the stock
        # boxed 96.0 at PP+0x27bf8 in place of the original 65.0.
        (BOOKING_INFO_LABEL_WIDTH, BOOKING_INFO_LABEL_WIDTH + 8, words(0x91409F60, 0xF945FC00)),
    ]
    for index, field in enumerate(DISPLAY_FIELDS, 1):
        _, site, result, alternate, original, receiver = field
        stock_offset = alternate if field in CONCESSION_NAME_FIELDS else original
        checks.append((site, words(load_word(result, receiver, stock_offset))))
        code.append((site, site + 4, words(branch(site, DISPLAY_CODE_START + index * 4))))
    for asset, return_site, original_load, sites in RATING_ASSETS:
        rating_address = DISPLAY_CODE_START + len(payload)
        pool_offset = pool_offsets[asset]
        rating, _ = machine.asm(f"""
            movz x0, #{pool_offset & 0xffff}
            movk x0, #{pool_offset >> 16}, lsl #16
            ldr x0, [x27, x0]
            b {return_site + 8:#x}
        """, addr=rating_address, as_bytes=True)
        payload += rating
        for site in sites:
            checks.append((site, words(0x91408760, original_load, 0xAA1D03EF, 0xA8C179FD, 0xD65F03C0)))
            code.append((site, site + 4, words(branch(site, rating_address))))
    for site, expected in checks:
        if stock[site:site + len(expected)] != expected:
            raise ValueError(f"Unexpected Dart display instructions at {site:#x}")
    end = DISPLAY_CODE_START + len(payload)
    if any(stock[DISPLAY_CODE_START:end]):
        raise ValueError("New display code would overwrite existing instructions")
    code.append((DISPLAY_CODE_START, end, payload))
    menu, end = member_menu_edits(stock, end, pool_offsets, member_label)
    return snapshot, executable_segment_edits(stock, end) + code + menu, table
