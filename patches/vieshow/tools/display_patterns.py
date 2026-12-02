"""Translate known dynamic display formats in the Vie Show Dart Text widget."""

import struct


DIGITS = b"\x03"
AMOUNT = b"\x04"
SPACE = b"\x05"
DIVIDER = b"\x06"
AUDITORIUM_ID = b"\x07"


def literal(text):
    return bytes((1, len(text))) + text.encode("utf-16le")


def english(text):
    return bytes((2, len(text))) + text.encode("ascii")


def pattern_table():
    rules = []
    def add(*tokens):
        rule = b"".join(literal(token) if isinstance(token, str) else token for token in tokens) + b"\0"
        rules.append(struct.pack("<I", len(rule)) + rule)

    for name, code in (
        ("英語", "EN"), ("英文", "EN"), ("國語", "ZH"), ("中文", "ZH"),
        ("日語", "JA"), ("日文", "JA"), ("韓語", "KO"), ("粵語", "YUE"),
    ):
        add("第", SPACE, english("Aud. "), AUDITORIUM_ID, SPACE, "廳", SPACE, DIVIDER,
            SPACE, name, english(" | " + code), SPACE)
    add("第", SPACE, english("Aud. "), AUDITORIUM_ID, SPACE, "廳", SPACE)

    add(DIGITS, SPACE, "小時", english("h "), SPACE, DIGITS, SPACE, "分鐘", english("m"))
    add(DIGITS, SPACE, "分鐘", english("m"))
    add("明年度會員已達黃金等級", SPACE, "，", SPACE, english("Gold next year. By "),
        DIGITS, "/", english("/"), DIGITS, SPACE, "前再消費", SPACE, "$",
        SPACE, english(", spend NT$"), AMOUNT, SPACE, "元", SPACE, "，", SPACE,
        "即可成為白金影迷", "。", english(" more to reach Platinum."), SPACE)
    add("星展一般", SPACE, "****", english("DBS standard ****"), DIGITS)
    for label, translated in (
        ("星展一般卡假日優惠", "DBS standard card weekend discount"),
        ("星展一般卡假日優惠 PLUS20", "DBS standard card weekend discount PLUS20"),
        ("星展一般卡平日2D", "DBS 2D Weekday"),
        ("APP星展中可小爆加購49", "DBS Coke & popcorn add-on (NT$49)"),
        ("APP星展中可小爆加購49元", "DBS Coke & popcorn add-on (NT$49)"),
        ("手續費", "Processing fee"),
    ):
        add(label, SPACE, "x", SPACE, english(translated + " x"), DIGITS, SPACE)
    add("新年首映禮_中可小爆", SPACE, "x", english("New Year Coke & popcorn x"), DIGITS)
    for title in ("頂級影廳尊享專屬禮遇", "頂級影廳尊享專屬禮御"):
        add("GOLD CLASS", SPACE, title, SPACE, "x", english("Gold Class exclusive gift x"), DIGITS)

    data = b"".join(rules) + bytes(4)
    return "\n".join(".byte " + ",".join(map(str, data[i:i+24])) for i in range(0, len(data), 24))


# Entry from the English display hook. x3 is a TwoByteString. The caller saves
# x7-x14 and flags and reserves a 128-byte output buffer at sp+80. The match
# consumes the entire input and copies only ASCII auditorium IDs, digits, or
# amount separators.
# Allocation follows build 31's OneByteString substring fast path at 0x9c3470.
# It makes no Dart calls, runs no safepoints, and keeps the original on failure.
FORMAT_CODE = f"""
    format_dynamic:
        ldur w7, [x3, #7]
        cmp w7, #256
        b.hi done
        add x7, x3, w7, uxtw
        add x7, x7, #15
        adr x9, pattern_table
    pattern_next:
        ldr w12, [x9], #4
        cbz w12, done
        add x10, x9, w12, uxtw
        add x8, x3, #15
        add x11, sp, #80
    pattern_token:
        ldrb w13, [x9], #1
        cbz w13, pattern_end
        cmp w13, #1
        b.eq pattern_literal
        cmp w13, #2
        b.eq pattern_output
        cmp w13, #5
        b.eq pattern_space
        cmp w13, #6
        b.eq pattern_divider
        mov w12, w13
        b pattern_digit_start
    pattern_literal:
        ldrb w12, [x9], #1
    pattern_literal_unit:
        cmp x8, x7
        b.hs pattern_fail
        ldrh w13, [x8], #2
        ldrh w14, [x9], #2
        cmp w13, w14
        b.ne pattern_fail
        subs w12, w12, #1
        b.ne pattern_literal_unit
        b pattern_token
    pattern_output:
        ldrb w12, [x9], #1
    pattern_output_byte:
        add x14, sp, #208
        cmp x11, x14
        b.hs pattern_fail
        ldrb w13, [x9], #1
        strb w13, [x11], #1
        subs w12, w12, #1
        b.ne pattern_output_byte
        b pattern_token
    pattern_digit_start:
        cmp x8, x7
        b.hs pattern_fail
        ldrh w13, [x8]
        sub w14, w13, #48
        cmp w14, #9
        b.ls pattern_copy_digit
        cmp w12, #7
        b.ne pattern_fail
        orr w14, w13, #0x20
        sub w14, w14, #97
        cmp w14, #25
        b.hi pattern_fail
        add x14, sp, #208
        cmp x11, x14
        b.hs pattern_fail
        strb w13, [x11], #1
        add x8, x8, #2
        b pattern_token
    pattern_copy_digit:
        add x14, sp, #208
        cmp x11, x14
        b.hs pattern_fail
        strb w13, [x11], #1
        add x8, x8, #2
        cmp x8, x7
        b.hs pattern_token
        ldrh w13, [x8]
        sub w14, w13, #48
        cmp w14, #9
        b.ls pattern_copy_digit
        cmp w12, #4
        b.ne pattern_token
        cmp w13, #44
        b.eq pattern_copy_digit
        b pattern_token
    pattern_space:
        cmp x8, x7
        b.hs pattern_token
        ldrh w13, [x8]
        cmp w13, #32
        b.eq pattern_space_next
        cmp w13, #0x3000
        b.ne pattern_token
    pattern_space_next:
        add x8, x8, #2
        b pattern_space
    pattern_divider:
        cmp x8, x7
        b.hs pattern_fail
        ldrh w13, [x8], #2
        cmp w13, #124
        b.eq pattern_token
        mov w14, #0xff5c
        cmp w13, w14
        b.eq pattern_token
        mov w14, #0x2502
        cmp w13, w14
        b.eq pattern_token
    pattern_fail:
        mov x9, x10
        b pattern_next
    pattern_end:
        cmp x8, x7
        b.ne pattern_fail
        add x8, sp, #80
        sub x9, x11, x8
        add x12, x9, #31
        and x12, x12, #-16
        ldp x13, x14, [x26, #0x60]
        adds x10, x13, x12
        b.hs done
        cmp x10, x14
        b.hs done
        str x10, [x26, #0x60]
        stp xzr, xzr, [x10, #-16]
        mov x14, #0xe09c
        movk x14, #5, lsl #16
        orr x14, x14, x12, lsl #4
        str x14, [x13]
        dmb ishst
        lsl w9, w9, #1
        str x9, [x13, #8]
        add x3, x13, #1
        add x10, x13, #16
    pattern_copy:
        ldrb w14, [x8], #1
        strb w14, [x10], #1
        cmp x8, x11
        b.lo pattern_copy
        b done
    pattern_table:
        {pattern_table()}
    .balign 4
"""
