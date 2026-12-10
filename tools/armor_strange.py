"""Strange game: hunter's craft in two sets. Wrongpelt is a hide stitched from the wrong animals, with a pelt cape. Doorback is
a shell with a door in it, antler stairs and wings made of one feather copied over and over."""

from armor import *  # noqa: F403


def recut(s, shape):
    """Clears whatever was painted outside the wing shape, on both faces."""
    for y, row in enumerate(WING_SHAPES[shape]):
        for x, ch in enumerate(row):
            if ch != '#':
                s.wing.put('b', x, y, None)
                s.wing.put('f', 9 - x, y, None)


@armor('wrongpelt')
def wrongpelt(s):
    """Stripes down one side and patches down the other, joined by a seam of gut stitches that wanders. The cape is a second pelt from a
    third animal, cut with its legs and tail still on. Bone toggles close every strap and the light in the eyes is two different sizes."""
    # H hide, S stripe, P patch, F fur, G gut, B bone (lightest tone first in every ramp)
    s.ramp('hide', ['F4C680', 'CC9050', '90602E', '54351A'], 'HhoO')
    s.ramp('stripe', ['6E4628', '40260E', '231108'], 'SsZ')
    s.ramp('patch', ['F2EAD8', 'C8BCA2', '8E8068'], 'PpQ')
    s.ramp('fur', ['FFF6DC', 'E8D8AC', 'B6A074', '7A6648'], 'FfuU')
    s.ramp('gut', ['F4E8BC', 'CEBC86', '8E7C4A'], 'GgN')
    s.ramp('bone', ['FFFFF6', 'DCD4BC', '9C957E'], 'BbY')
    s.dot('A', 0xFFB45A).dot('a', 0xFFE8A8)

    def stripes(part, face, x0, x1, y0, y1):
        for y in range(y0, y1):
            for x in range(x0, x1):
                if (x + y) % 4 in (0, 1):
                    part.dots(face, 's', (x, y))

    def seam(part, face, xs, y0=0):
        for n, x in enumerate(xs):
            part.dots(face, 'G' if n % 2 == 0 else 'g', (x, y0 + n))

    # Helm: a pelt mask, striped on the wearer's right and patched on the left, a seam of gut stitches down the middle, one big amber eye
    # and one small, a snout with two bone fangs.
    h = s.head
    h.shade('hide')
    stripes(h, 'f', 0, 4, 0, 8)
    stripes(h, 'r', 0, 8, 0, 8)
    h.map('f', [
        '____PPPP',
        '____PPPp',
        '____PPpp',
        '____PPPP',
        '____PPPp',
        '____PpPp',
        '____pp__',
        '________',
    ])
    h.map('f', [
        'ZZZ_____',
        'ZaAZ__Z_',
        'ZAAZ_ZAZ',
        'ZZZ___Z_',
    ], y=2)
    h.map('f', ['oBhhhhBo', 'OoBbbBoO'], y=6)
    seam(h, 'f', [4, 4, 3, 3, 4, 4, 3, 3])
    h.map('l', [
        'PPPpHhhh',
        'PPpphHhh',
        'PpPphhHo',
        'ppPPPPoo',
        'hPPppooO',
        'hhPpooOO',
        'hHhooOOO',
        'ooooOOOO',
    ])
    stripes(h, 'b', 0, 4, 0, 8)
    h.map('b', ['____PPPP', '____PPPp', '____PPpp', '____PPPP', '____Pppp', '____ppoo', '________', '________'])
    seam(h, 'b', [4, 4, 3, 3, 4, 4, 3, 3])
    stripes(h, 't', 0, 4, 0, 8)
    h.map('t', ['____PPPP', '____PPPp', '____PPpp', '____PPPP', '____Pppp', '____ppoo', '________', '________'])
    h.map('t', ['ZZ____ZZ', 'ZSZ__ZPZ'], y=0)
    seam(h, 't', [4, 4, 3, 3, 4, 4, 3, 3])
    h.outline('hide', faces='rflb', borders='b', rows=(0, 8))

    # Cuirass: stripes down the wearer's right, patches down the left, a seam of gut stitches that wanders, bone toggles on the straps, a fur hem.
    b = s.body
    b.shade('hide')
    stripes(b, 'f', 0, 4, 0, 7)
    b.map('f', [
        '____PPPP',
        '____PPPp',
        '____PPPp',
        '____PPPp',
        '____PPpp',
        '____PPpp',
        '____Pppp',
    ])
    seam(b, 'f', [4, 4, 4, 4, 3, 3, 3])
    b.map('f', ['OOOoOOoO'], y=7)
    b.map('f', ['FfFfFfFf', 'fFuFuFuF', 'uUFuUuFu', 'UuUuUuUu'], y=8)
    stripes(b, 'b', 0, 4, 0, 7)
    b.map('b', [
        '____PPPP',
        '____PPPp',
        '____PPPp',
        '____PPPp',
        '____PPpp',
        '____PPpp',
        '____Pppp',
    ])
    seam(b, 'b', [4, 4, 4, 4, 3, 3, 3])
    b.map('b', ['OOOoOOoO'], y=7)
    b.map('b', ['FfFfFfFf', 'fFuFuFuF', 'uUFuUuFu', 'UuUuUuUu'], y=8)
    b.notch('f', 'b', [1, 0, 2, 0, 1, 3, 0, 1])
    b.notch('b', 'b', [0, 2, 0, 1, 3, 0, 2, 1])
    stripes(b, 'r', 0, 4, 0, 7)
    b.map('r', ['OOoO', 'FfFf', 'fFuF', 'uUFu', 'UuUu'], y=7)
    b.map('l', ['PPpp', 'PPpp', 'pPPp', 'pPPP', 'PPpp', 'PpPp', 'ppPP', 'OOoO', 'FfFf', 'fFuF', 'uUFu', 'UuUu'])
    b.map('t', ['HhhhHhPP', 'hHhhhPpP', 'ooooOOOO', 'OOOOOOOO'])
    b.outline('fur', faces='fb', borders='b', rows=(8, 12))

    # Arm: a pelt shoulder striped and patched, a gut stitched cuff, a bare forearm and a hide wrap with a bone toggle.
    a = s.arm
    a.shade('hide', rows=(0, 6))
    stripes(a, 'r', 0, 4, 0, 5)
    stripes(a, 'b', 0, 4, 0, 5)
    stripes(a, 'f', 0, 2, 0, 5)
    a.map('f', ['__PP', '__PP', '__pP', '__PP', '__pp'])
    a.map('l', ['PPpp', 'PpPp', 'pPPp', 'PPpp', 'pppP'])
    for face in 'rflb':
        a.map(face, ['GgGg'], y=5)
        a.map(face, ['OoBo', 'OOoO'], y=10)
    a.outline('hide', faces='rflb', borders='', rows=(0, 5))

    # Leggings: a ragged fur kilt, striped thighs on one side, patched on the other, bare knees, hide wrapped shins.
    w = s.waist
    w.shade('hide', rows=(7, 12), faces='rflb')
    w.map('f', ['OOOBBOOO', 'FfFfFfFf', 'fFuFuFuF', 'uUFuUuFu', 'UuUuUuUu'], y=7)
    w.map('b', ['OOOOOOOO', 'FfFfFfFf', 'fFuFuFuF', 'uUFuUuFu', 'UuUuUuUu'], y=7)
    w.map('r', ['OOoO', 'FfFf', 'fFuF', 'uUFu', 'UuUu'], y=7)
    w.copy('r', 'l', flip=True)
    w.notch('f', 'b', [1, 0, 2, 0, 1, 2, 0, 1])
    w.notch('b', 'b', [0, 2, 0, 1, 0, 1, 2, 0])
    g = s.leg
    g.shade('hide', rows=(0, 5))
    stripes(g, 'r', 0, 4, 0, 4)
    stripes(g, 'b', 0, 4, 0, 4)
    stripes(g, 'f', 0, 2, 0, 4)
    g.map('f', ['__PP', '__PP', '__pP', '__pp'])
    g.map('l', ['PPpp', 'PpPp', 'pPPp', 'pppP'])
    for face in 'rflb':
        g.map(face, ['GgGg'], y=4)
        g.map(face, ['OoOo', 'hhhh', 'GgGg', 'oooO', 'OOOO'], y=7)
    g.map('f', ['_B__'], y=8)

    # Boots: hide wraps lashed with gut, a bone toggle at the ankle, a dark sole.
    f = s.foot
    f.map('f', ['GgGg', 'HhHh', 'hBhh', 'GgGg', 'ooOO', 'OOOO'], y=6)
    f.map('r', ['GgGg', 'HhHh', 'hBhh', 'GgGg', 'ooOO', 'OOOO'], y=6)
    f.map('l', ['gNgN', 'hhhh', 'hhhh', 'gNgN', 'oOOO', 'OOOO'], y=6)
    f.map('b', ['GgGg', 'HhHh', 'hhhh', 'GgGg', 'ooOO', 'OOOO'], y=6)
    f.shade('hide', faces='u')

    # Cape: a second pelt, with the legs and the tail left on, striped, with a dark tip to the tail and fur on the inside.
    wings(s, 'hide', 'cape', 'fur', 'gut')
    c = s.wing
    c.rect('b', 0, 2, 10, 20, ('hide', 1))
    c.rect('f', 0, 2, 10, 20, ('fur', 1))
    stripes(c, 'b', 0, 10, 2, 20)
    c.map('b', ['GgGgGgGgGg', 'gNgNgNgNgN'], y=0)
    c.map('b', ['ZZ', 'ss'], x=4, y=15)
    c.map('b', ['OO'], x=0, y=17)
    c.map('b', ['OO'], x=8, y=17)
    c.notch('b', 'b', [0, 0, 8, 7, 2, 2, 7, 8, 0, 0])
    c.notch('f', 'b', [0, 0, 8, 7, 2, 2, 7, 8, 0, 0])
    c.map('f', ['GgGgGgGgGg', 'gNgNgNgNgN'], y=0)
    c.outline('hide', faces='b', borders='b')
    c.outline('fur', faces='f', borders='b')


@armor('doorback')
def doorback(s):
    """A shell worn as a house: olive scutes between brass seams over a domed carapace, a small brass door with a stair of antler under it,
    antler stairs on the helm and wings that are one feather copied over and over."""
    # S shell, B brass, A antler, F feather, T hide, K dark, M lamp (lightest tone first in every ramp)
    s.ramp('shell', ['B2B06A', '838148', '58562A', '34341A'], 'SsdD')
    s.ramp('brass', ['FFE292', 'D8A44A', '9C6628', '5C3A14'], 'BbrR')
    s.ramp('antler', ['FBF2D6', 'DCCBA0', 'AA966A', '6E5C3A'], 'AaeE')
    s.ramp('feather', ['B8F0E8', '66A8AC', '3E7080', '203E4C'], 'FfhH')
    s.ramp('hide', ['947C58', '63502F', '3C301C'], 'TtU')
    s.dot('K', 0x1C1A0E).dot('M', 0xFFB45A).dot('Q', 0xE8FFF8)

    # Helm: a domed carapace, a brass arched doorway with two lit eyes in the dark, a threshold and a flight of antler steps on the crest.
    h = s.head
    h.shade('shell')
    h.streak('shell', (0,), period=7)
    h.map('f', [
        'SSSAAsdd',
        'SsAsAdsd',
        'sBBBBBBd',
        'sBKKKKBd',
        'sBMKKMBd',
        'sBKKKKBd',
        'sBBBBBBd',
        'dAAaaAAD',
    ])
    h.map('r', [
        'SSAAssdd',
        'SsAsAdsd',
        'ssBBBBBb',
        'ssdsdsdd',
        'sdssdsdd',
        'sdsdsdsd',
        'ssBBBBBb',
        'dAaaaAAD',
    ])
    h.copy('r', 'l', flip=True)
    h.map('b', [
        'SSAAAssd',
        'SsAsAdsd',
        'ssBBBBsd',
        'sdsddsdd',
        'sdsBBsdd',
        'sdsddsdd',
        'ssdsdsdD',
        'dddDDdDD',
    ])
    h.map('t', [
        'SSSsssdd',
        'SsAAAsdd',
        'SsAeeAsd',
        'SsAEEAsd',
        'SsAeAAsd',
        'SsAAAsdd',
        'ssdsddDD',
        'dsddDDDD',
    ])
    h.outline('shell', faces='rflb', borders='b', rows=(0, 8))

    # Cuirass: scutes between brass seams, a small brass door with a flight of antler steps under it, a brass belt.
    b = s.body
    b.shade('shell')
    b.map('f', [
        'SSssSSsd',
        'BBBBBBBB',
        'sSssSssd',
        'sSBBBBsd',
        'sSBKKBsd',
        'sSBKMBsd',
        'sSBKKBsd',
        'sBBBBBBd',
        'SAAAAAAd',
        'sdAAAAdD',
        'sddAAddD',
        'ddddddDD',
    ])
    b.map('b', [
        'SSssSSsd',
        'BBBBbBBB',
        'sSssSssd',
        'BsSBBsSB',
        'bsSBBsSb',
        'sSssSssd',
        'BsSBBsSB',
        'bBBBBBBb',
        'SssSSssd',
        'sdssdsdD',
        'sddsdddD',
        'ddddddDD',
    ])
    b.notch('f', 'b', [1, 0, 0, 2, 2, 0, 0, 1])
    b.notch('b', 'b', [1, 2, 0, 1, 1, 0, 2, 1])
    b.map('r', ['SSss', 'BBBb', 'sSsd', 'BbBb', 'sSsd', 'ssdd', 'BbBb', 'BBBb', 'SssS', 'sdsd', 'sddD', 'dddD'])
    b.copy('r', 'l', flip=True)
    b.map('t', ['SSSSSSSS', 'SsssssdD', 'BBBBBBBB', 'ddddDDDD'])
    b.outline('shell', faces='fb', borders='b', rows=(8, 12))

    # Arm: a domed pauldron of scutes with a brass rim, a bare arm, a brass bracer and an antler cuff.
    a = s.arm
    a.map('r', ['SSSs', 'SssS', 'ssdd', 'BBbb', '....', '....', '....', '....', 'BBBb', 'bbrr', 'AAaa', 'aeEE'])
    a.map('f', ['SSSs', 'SssS', 'ssdd', 'BBbb', '....', '....', '....', '....', 'BBBb', 'bbrr', 'AAaa', 'aeEE'])
    a.map('l', ['sssd', 'sddD', 'ddDD', 'bbrr', '....', '....', '....', '....', 'bbrr', 'rrRR', 'aaee', 'eEEE'])
    a.map('b', ['SSSs', 'SssS', 'ssdd', 'BBbb', '....', '....', '....', '....', 'BBBb', 'bbrr', 'AAaa', 'aeEE'])
    a.map('t', ['SSSS', 'SssS', 'ssdd', 'ddDD'])
    a.outline('shell', faces='rflb', borders='', rows=(0, 3))

    # Leggings: a brass belt, bare thighs, a brass knee ring, shell shins with a seam.
    w = s.waist
    w.shade('shell', rows=(7, 12), faces='rflb')
    w.map('f', ['BBBbbBBB', 'SssSSssd', 'sdssdsdd', 'sddsdddD', 'ddddDDDD'], y=7)
    w.map('b', ['BBBbbBBB', 'SssSSssd', 'sdssdsdd', 'sddsdddD', 'ddddDDDD'], y=7)
    w.map('r', ['BBbb', 'SssS', 'sdsd', 'sddD', 'dddD'], y=7)
    w.copy('r', 'l', flip=True)
    w.notch('f', 'b', [0, 1, 0, 2, 2, 0, 1, 0])
    g = s.leg
    g.map('f', ['....', '....', '....', '....', 'BBBb', 'BbbB', 'bbrr', 'SSSs', 'SssS', 'sdsd', 'sddD', 'AaaE'])
    g.map('r', ['....', '....', '....', '....', 'BBBb', 'BbbB', 'bbrr', 'SSSs', 'SssS', 'sdsd', 'sddD', 'AaaE'])
    g.map('l', ['....', '....', '....', '....', 'bbbr', 'brrR', 'rrRR', 'sssd', 'sddD', 'ddDD', 'dDDD', 'aeEE'])
    g.map('b', ['....', '....', '....', '....', 'BBBb', 'BbbB', 'bbrr', 'SSSs', 'SssS', 'sdsd', 'sddD', 'AaaE'])
    g.map('t', ['SSSS', 'SssS', 'ssdd', 'ddDD'])

    # Boots: shell toes with a brass seam and an antler heel.
    f = s.foot
    f.map('f', ['BBBb', 'SSSs', 'SssS', 'bBBb', 'sdsd', 'AaeE'], y=6)
    f.map('r', ['BBBb', 'SSSs', 'SssS', 'bBBb', 'sdsd', 'AaeE'], y=6)
    f.map('l', ['bbbr', 'sssd', 'sddD', 'brrR', 'dDDD', 'aeEE'], y=6)
    f.map('b', ['BBBb', 'SSSs', 'SssS', 'bBBb', 'sdsd', 'AaeE'], y=6)
    f.shade('shell', faces='u')

    # Wings: one feather, copied over and over in staggered rows, with a pale quill down the middle of every one.
    wings(s, 'feather', 'wing', 'hide', 'brass')
    wg = s.wing
    feather = ['__Q__', '_QFf_', 'QFFff', 'FFfhh', '_fhhH', '__hH_']
    for row, y in enumerate(range(0, 20, 3)):
        for x0 in ((0, 5) if row % 2 == 0 else (-2, 3, 8)):
            for dy, line in enumerate(feather):
                for dx, ch in enumerate(line):
                    if ch != '_' and 0 <= x0 + dx < 10 and y + dy < 20:
                        wg.dots('b', ch, (x0 + dx, y + dy))
    recut(s, 'wing')
    for y in range(0, 20, 4):
        wg.hline('f', y, 0, 10, ('hide', 2))
    wg.outline('feather', faces='b', borders='b')
    wg.outline('hide', faces='f', borders='b')
