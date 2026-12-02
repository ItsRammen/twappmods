"""Add language settings to the stock Flutter Member menu in build 31."""

from keystone import KS_ARCH_ARM64, KS_MODE_LITTLE_ENDIAN, Ks

from movie_titles import branch, words


LANGUAGE_ACTION = "VieShowEnglish.openLanguageOptions"
GUARANTEE_URL = "file:///android_asset/legal-guarantee.html"
PRIVACY_URL = "file:///android_asset/legal-privacy.html"
BENEFITS_ACTION = "VieShowEnglish.openBenefits"


def member_caption(english):
    return "Language options" if english else "語言選項"


def member_menu_edits(stock, start, pool_offsets, member_label):
    machine = Ks(KS_ARCH_ARM64, KS_MODE_LITTLE_ENDIAN)
    payload = bytearray()
    edits = []

    def hook(site, expected, source, *, link=False):
        if stock[site:site + 4] != words(expected):
            raise ValueError(f"Unexpected Dart menu instructions at {site:#x}")
        target = start + len(payload)
        code, _ = machine.asm(source, addr=target, as_bytes=True)
        payload.extend(code)
        edits.append((site, site + 4, words(branch(site, target) | (0x80000000 if link else 0))))

    def pool_load(value, register):
        offset = pool_offsets[value]
        return f"""
            movz {register}, #{offset & 0xFFFF}
            movk {register}, #{offset >> 16}, lsl #16
            ldr {register}, [x27, {register}]
        """

    # The Member closure uses a null context. Stock drawer closures keep
    # their own context and follow the original drawer navigation.
    hook(0x719A80, 0xAA1603E1, """
        ldur x3, [x29, #-8]
        cmp x3, x22
        b.ne stock_drawer
        mov x0, x22
        b 0x719afc
    stock_drawer:
        mov x1, x22
        b 0x719a84
    """)
    hook(0x719AFC, 0xB8413003, f"""
        cmp x0, x22
        b.eq open_settings
        ldur w3, [x0, #0x13]
        b 0x719b00
    open_settings:
        stp x22, x22, [x29, #-0x20]
        stur x22, [x29, #-0x10]
        stur x22, [x29, #-0x28]
        ldr x16, [x27, #0x68]
        ldr x17, [x27, #0x1ad0]
        stp x17, x16, [x15, #8]
        {pool_load(LANGUAGE_ACTION, "x16")}
        stp x16, x17, [x15]
        ldr x4, [x27, #0x40]
        b 0x719ba8
    """)
    # Call the platform channel from the stock call site so Dart can
    # still find the callback's stack map at the return address.
    hook(0x719BA8, branch(0x719BA8, 0x51918C) | 0x80000000, f"""
        {pool_load(LANGUAGE_ACTION, "x16")}
        ldr x17, [x15]
        cmp x16, x17
        b.ne stock_push
        b 0x98ec2c
    stock_push:
        b 0x51918c
    """, link=True)

    if BENEFITS_ACTION in pool_offsets:
        site = 0x7191BC
        hook(site, branch(site, 0x51918C) | 0x80000000, f"""
            ldr x16, [x27, #0x68]
            ldr x17, [x27, #0x1ad0]
            stp x16, x22, [x15, #16]
            {pool_load(BENEFITS_ACTION, "x16")}
            stp x16, x17, [x15]
            ldr x4, [x27, #0x40]
            b 0x98ec2c
        """, link=True)

    # Let Other keep its MaterialPageRoute and Navigator. Its builders use
    # the app's VieshowWebViewPage, whose scaffold owns the stock app bar.
    for site, url, title in (
        (0x6242B8, PRIVACY_URL, 0x270),
        (0x6243E0, GUARANTEE_URL, 0x260),
    ):
        if stock[site:site + 4] != words(branch(site, 0x6242DC) | 0x80000000):
            raise ValueError(f"Unexpected legal page allocation at {site:#x}")
        edits.append((site, site + 4, words(branch(site, 0x655390) | 0x80000000)))
        hook(site + 4, 0x91405F61, f"""
            {pool_load(url, "x1")}
            stur w1, [x0, #0xb]
            add x1, x27, #0x17, lsl #12
            ldr x1, [x1, #{title}]
            stur w1, [x0, #0xf]
            b {site + 0x18:#x}
        """)

    # Repeat the Member list's Account settings row construction once, using
    # the stock layout and allocation sites. The local row uses the drawer's
    # synchronous callback with a null context.
    hook(0x7151D0, 0x91000444, """
        stur xzr, [x29, #-0x40]
        add x4, x2, #1
        b 0x7151d4
    """)
    hook(0x715224, 0x91409F60, """
        ldur x17, [x29, #-0x40]
        cbz x17, account_icon
        add x0, x27, #0x1e, lsl #12
        ldr x0, [x0, #0xc50]
        b 0x71522c
    account_icon:
        add x0, x27, #0x27, lsl #12
        b 0x715228
    """)
    hook(0x715234, 0x91405F60, f"""
        ldur x17, [x29, #-0x40]
        cbz x17, account_label
        {pool_load(member_label, "x0")}
        b 0x71523c
    account_label:
        add x0, x27, #0x17, lsl #12
        b 0x715238
    """)
    hook(0x715240, 0xF85F03A2, """
        ldur x17, [x29, #-0x40]
        cbz x17, account_callback
        mov x2, x22
        add x1, x27, #0x27, lsl #12
        ldr x1, [x1, #0x798]
        b 0x71524c
    account_callback:
        ldur x2, [x29, #-0x10]
        b 0x715244
    """)
    hook(0x7152C8, 0x37200584, """
        ldur x17, [x29, #-0x40]
        cbnz x17, continue_member
        mov x17, #2
        stur x17, [x29, #-0x40]
        ldur x16, [x29, #-0x28]
        ldur w17, [x16, #0xb]
        lsr x17, x17, #1
        stur x17, [x29, #-0x48]
        ldur w17, [x16, #0xf]
        add x17, x17, x28, lsl #32
        stur x17, [x29, #-0x38]
        b 0x71521c
    continue_member:
        tbnz w4, #4, skip_signout
        b 0x7152cc
    skip_signout:
        b 0x715378
    """)

    end = start + len(payload)
    if any(stock[start:end]):
        raise ValueError("Member menu code would overwrite existing instructions")
    return edits + [(start, end, payload)], end
