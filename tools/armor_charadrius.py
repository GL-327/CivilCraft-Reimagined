"""What Project Charadrius left behind. Two frames: the white one built for the one who never came, and the soot-black rigs the
rejects wore."""

from armor import *  # noqa: F403


def limb(p, f, r, b=None, l=None, y=0):
    """Paints the four sides of an arm, leg or boot; the back and the inner side repeat the front and the outer side unless given."""
    p.map('f', f, y=y).map('r', r, y=y).map('b', b or f, y=y).map('l', l or r, y=y)


def over(p, face, rows, x=0, y=0):
    """Paints a picture only where the face is already solid, so a wing keeps its cut shape."""
    for dy, row in enumerate(rows):
        for dx, ch in enumerate(row):
            if ch not in '._' and p.solid(face, x + dx, y + dy):
                p.put(face, x + dx, y + dy, ch)


def ranks(p, face, light, mid, dark, y0, y1):
    """Rows of overlapping feathers: a lit scallop, a body row and a dark lip, every other group shifted by half a feather."""
    for y in range(y0, y1):
        k = (y - y0) % 3
        shift = ((y - y0) // 3) % 2 * 2
        tone = (light, mid, dark)[k]
        row = ''.join(tone if (x + shift) % 4 < 3 else (dark if k else mid) for x in range(10))
        over(p, face, [row], y=y)


@armor('whitebird')
def whitebird(s):
    """The frame for the one who never came: lacquered white plate cut long and slender, gold leaf swept out from a pale light behind
    the breastbone like folded wings, a hospital gown lining that falls to a point, feathered pauldrons and a span of real feathers."""
    # W lacquer, G gold leaf, N gown, L the pale light, K the visor slit
    s.ramp('plate', ['FFFFFF', 'EEEBE2', 'C5C4C4', '8E94A8'], 'WwvV')
    s.ramp('gilt', ['FFF2A6', 'F2C84E', 'BC8431', '744818'], 'GgoO')
    s.ramp('gown', ['EAF1F8', 'BDCCDE', '8DA1BC'], 'Nnm')
    s.dot('L', 0xC4F6FF).dot('K', 0x262C3C)

    # Helm: a smooth lacquered shell, a gold fin down the crown, a ring of leaf at the brow and one thin lit visor slit.
    h = s.head
    h.shade('plate')
    h.map('f', [
        'WWWGgWWv',
        'WwwGgwwV',
        'oGgGGgGo',
        'WwwwwwwV',
        'KKLLLLKK',
        'WwwwwwwV',
        '.WwwwwV.',
        '..vwwV..',
    ])
    h.map('r', [
        'GGGGGGGg',
        'WwwwwwwV',
        'oGGGGGGO',
        'WwwwwwwV',
        'WwwwwKLK',
        'WwwwwwwV',
        '.WwwwwV.',
        '..vwwV..',
    ])
    h.copy('r', 'l', flip=True)
    h.map('b', [
        'WWWGgWWv',
        'WwwGgwwV',
        'oGgGGgGO',
        'WwwGgwwV',
        'WwwwwwwV',
        'vwwwwwvV',
        '.vwwwvV.',
        '..vvvV..',
    ])
    h.map('t', [
        'WWWGgWWw',
        'WwwGgwwV',
        'WwwGgwwV',
        'WwwGgwwV',
        'WwwGgwwV',
        'WwwGgwwV',
        'WwwGgwwV',
        'vvvOOvvV',
    ])
    h.outline('plate', faces='rflb', borders='b')

    # Cuirass: two breast plates rimmed in gold with a pale light between them, leaf swept out from it like wings, a nipped waist,
    # then the gown falling in pleats to long points.
    b = s.body
    b.shade('plate')
    b.map('f', [
        'WwwWWwwV',
        'WGgwwgGV',
        'WwGGggwV',
        'GgGLLGgG',
        'WwoGGowV',
        'WwwoOwwV',
        '.WwwwwV.',
        '.OGGGGO.',
        'NnNnNnNm',
        'nNnNnNnm',
        'mnmNnmnm',
        'mnm.nm.m',
    ])
    b.map('b', [
        'WwwWWwwV',
        'WwwwwwwV',
        'WwwGgwwV',
        'WwwGgwwV',
        'WwwoOwwV',
        'WwwGgwwV',
        '.WwoOwV.',
        '.OGGGGO.',
        'NnNnNnNm',
        'nNnNnNnm',
        'mnmNnmnm',
        'mnm.nm.m',
    ])
    b.map('r', ['WwwV', 'WGgV', 'WwoV', 'GgoV', 'WwwV', 'WwwV', '.wwV', '.OGO', 'NnNm', 'nNnm', 'mnmm', 'nm.m'])
    b.copy('r', 'l', flip=True)
    b.map('t', ['WWWWWWWW', 'WwwwwwwV', 'WwwwwwwV', 'vvvvvvvV'])
    b.notch('f', 'b', [3, 1, 3, 1, 1, 3, 1, 3])
    b.notch('b', 'b', [1, 3, 1, 3, 3, 1, 3, 1])
    b.outline('plate', faces='fb', borders='b', rows=(0, 8))

    # Pauldrons: tiers of long feathers over each shoulder, a gold cuff and a gown sleeve hanging to a point. The forearm is bare.
    a = s.arm
    limb(a, [
        'WWWW', 'WwwW', 'wvwv', 'wWwW', 'vVvV', '.vV.', '....', '....', '....', 'GgoG', 'NnNm', '.nm.',
    ], [
        'WWWw', 'WwwW', 'wvwv', 'wWwW', 'vVvV', '.vV.', '....', '....', '....', 'GgoG', 'NnNm', '.nm.',
    ])
    a.map('t', ['WWWW', 'WwwV', 'wwwV', 'vvvV'])

    # Skirt: the gown over the hips with a gold line at the hem, thighs half bare, gold knees and slender greaves.
    w = s.waist
    w.map('f', ['OGGGGGGO', 'NnNnNnNm', 'nNnNnNnm', 'mnmNnmnm', 'mnm.nm.m'], y=7)
    w.map('b', ['OGGGGGGO', 'NnNnNnNm', 'nNnNnNnm', 'mnmNnmnm', 'mnm.nm.m'], y=7)
    w.map('r', ['OGGO', 'NnNm', 'nNnm', 'mnmm', 'nm.m'], y=7)
    w.copy('r', 'l', flip=True)
    w.notch('f', 'b', [2, 0, 2, 0, 0, 2, 0, 2])
    w.notch('b', 'b', [0, 2, 0, 2, 2, 0, 2, 0])
    g = s.leg
    limb(g, [
        'NnNm', 'nNnm', 'mnmm', '....', 'GggG', 'GgoG', 'WwwV', 'WwwV', 'WwvV', 'WwvV', 'wvvV', 'vVVV',
    ], [
        'NnNm', 'nNnm', 'mnmm', '....', 'GggG', 'GgoG', 'WwwV', 'WwwV', 'WwvV', 'WwvV', 'wvvV', 'vVVV',
    ])
    f = s.foot
    limb(f, ['GGgG', 'WwwV', 'WwvV', 'WvvV', 'GgoG', 'OOOO'], ['GGgG', 'WwwV', 'WwvV', 'WvvV', 'GgoG', 'OOOO'], y=6)
    f.shade('plate', faces='u')

    # Wings: ranks of white feathers lined in gown, gold along the leading edge, one pale light at the root.
    wings(s, 'plate', 'wing', 'gown', 'gilt')
    ranks(s.wing, 'b', 'W', 'w', 'v', 2, 20)
    over(s.wing, 'b', ['GGGGGGGGGG', 'GgLLggoooO'])
    over(s.wing, 'f', ['NnNnNnNnNn'] * 20)
    over(s.wing, 'f', ['OGGGGGGGGG'] + ['mnNnNnNnNn'] * 0)
    s.wing.outline('plate', faces='b', borders='b')


@armor('sootbird')
def sootbird(s):
    """What the rejects wore: ragged soot feathers over tarnished brass, a beak respirator with hoses that run to a canister on the back,
    a cracked brass plate on one side of the chest and a single red indicator light that was lit when it was handed out."""
    # S soot feather, B brass, V verdigris, W wine, R the one lit lamp, O a lens
    s.ramp('soot', ['7A6F66', '544C45', '2F2B28', '151311'], 'SsdD')
    s.ramp('brass', ['E6BE70', 'B98C40', '7F5C27', '4A3216'], 'BbcC')
    s.ramp('verdi', ['A5C9A8', '62907A', '37593F'], 'Vvu')
    s.ramp('wine', ['A83245', '67192A', '3C0E18'], 'WwQ')
    s.dot('R', 0xFF3B30).dot('O', 0xEAE29A)

    # Cowl: a ragged feathered hood, two round brass lenses and a long beak between them that runs down to a respirator, a hose on each side.
    h = s.head
    h.shade('soot')
    h.map('f', [
        'SSsSSsSd',
        'SsdsdSsd',
        'BBBbbBBB',
        'BOBbbBOB',
        'BBBcCBBB',
        'ssdcCdss',
        'VvdsCsvu',
        '.sd.Cds.',
    ])
    h.map('r', [
        'SSsSSsSd',
        'SsdsdSsd',
        'sdsBBBBB',
        'sdsBOOBb',
        'sdsBBBBb',
        'sdsdbcCc',
        'VvsdbcCu',
        '.sdsdcC.',
    ])
    h.copy('r', 'l', flip=True)
    h.map('b', [
        'SSsSSsSd',
        'SsdsdSsd',
        'SsdsSdsd',
        'sdsVvsdd',
        'sdsVvsdd',
        'sdssdsdD',
        'sdsdsdDD',
        '.dsdsdD.',
    ])
    h.map('t', [
        'SSsSSsSs',
        'SsdsdSsd',
        'SsdSSdsd',
        'SsSdsSsd',
        'SsdSsdsd',
        'SsdsSdsd',
        'ssdsdsdD',
        'dddddddD',
    ])
    h.outline('soot', faces='rflb', borders='b', rows=(0, 6))

    # Chest: soot feathers lapped over the hide on the left, a cracked brass plate on the right with the red lamp in a round housing,
    # a verdigris strap across. The back carries a filter canister and the tail feathers.
    b = s.body
    b.shade('soot')
    b.map('f', [
        'SSssBBBb',
        'SsssBbbc',
        'ssddBbbc',
        'SssdBRRb',
        'ssddBRRc',
        'ssddBbcc',
        'sdddbcCc',
        'sdddbcCC',
        'sdddbCCc',
        'sdddCcCc',
        'sdddddDD',
        'dddddddD',
    ])
    b.map('b', [
        'SSsssssd',
        'SsssssdD',
        'ssBBBBdd',
        'ssBbbcdD',
        'ssBBbcdD',
        'ssBbbcdD',
        'ssBBbcdD',
        'ssBcccdD',
        'sddddddD',
        'sdddddDD',
        'sddddddD',
        'ddddddDD',
    ])
    b.map('r', ['SSsd', 'SsdD', 'sSBb', 'SsBc', 'sdBb', 'SsdD', 'sdSd', 'dsSd', 'SsSd', 'sSdD', 'SsdD', 'sdsD'])
    b.copy('r', 'l', flip=True)
    b.map('t', ['SSsSSsSd', 'SsdsdSsd', 'ssdsdsdD', 'dddddddD'])
    b.notch('f', 'b', [1, 3, 0, 2, 1, 3, 0, 2])
    b.notch('b', 'b', [3, 1, 3, 0, 0, 3, 1, 3])
    b.outline('soot', faces='fb', borders='b', rows=(9, 12))

    # Mantles: broad tiers of feathers on the shoulders, a bare forearm, a brass bracer gone green at the wrist.
    a = s.arm
    limb(a, [
        'SSSs', 'SsdS', 'sdsd', 'SsdD', 'dsdD', '.dD.', '....', '....', 'VvVu', 'BbbB', 'bccb', '....',
    ], [
        'SSSs', 'SsdS', 'sdsd', 'SsdD', 'dsdD', '.dD.', '....', '....', 'VvVu', 'BbbB', 'bccb', '....',
    ])
    a.map('t', ['SSSS', 'SsdD', 'sddD', 'DDDD'])

    # Skirt of torn hide and feathers, shaggy thighs, bare knees and brass talons.
    w = s.waist
    w.map('f', ['CcCcCcCc', 'SsdSsdSd', 'sdSdsDsd', 'dsDd.dDs', 'D.sD.D.d'], y=7)
    w.map('b', ['CcCcCcCc', 'SsdSsdSd', 'WwSdsDwd', 'dsDdWdDs', 'D.sD.D.d'], y=7)
    w.map('r', ['CcCc', 'SsdS', 'sdSd', 'dsDd', 'D.sD'], y=7)
    w.copy('r', 'l', flip=True)
    g = s.leg
    limb(g, [
        'SsdS', 'sdSd', 'dsDd', '.D.d', '....', '....', 'dsdD', 'sdsd', 'dsDd', 'sdsd', 'BbcB', 'bccb',
    ], [
        'SsdS', 'sdSd', 'dsDd', '.D.d', '....', '....', 'dsdD', 'sdsd', 'dsDd', 'sdsd', 'BbcB', 'bccb',
    ])
    f = s.foot
    limb(f, ['SsdS', 'sdSd', 'dsdD', 'BbbB', 'bccb', 'B.B.'], ['SsdS', 'sdSd', 'dsdD', 'BbbB', 'bccb', 'bBBB'], y=6)
    f.shade('soot', faces='u')

    # Wings: black feather tiers frayed at the tips, wine lining, a brass bar at the root with the lamp repeated.
    wings(s, 'soot', 'bat', 'wine', 'brass')
    ranks(s.wing, 'b', 'S', 's', 'd', 2, 20)
    over(s.wing, 'b', ['BBb.......', 'BRRb', 'BBbc', 'bcc.', 'BBb.', 'bcc.'], y=0)
    over(s.wing, 'f', ['WwWwWwWwWw', 'wQwQwQwQwQ'] * 10)
    over(s.wing, 'f', ['.......bBB', '.......bBB'], y=0)
    s.wing.outline('soot', faces='b', borders='b')
