"""Deep copy gear: the Scanfault suit, built from parts of a scan that did not finish.

Blued steel plates over a black under layer, silver trim, a lit seam where each piece has been joined to the next and
a few cutouts where a piece of the suit was never copied. Light is cyan, the echo of it is magenta.
"""

from armor import *  # noqa: F403


def limb(p, f, r, b=None, l=None, y=0):
    """Paints the four sides of an arm, leg or boot; the back and the inner side repeat the front and the outer side unless given."""
    p.map('f', f, y=y).map('r', r, y=y).map('b', b or f, y=y).map('l', l or r, y=y)


@armor('scanfault')
def scanfault(s):
    """The scan stopped half way down the body. The left of the suit is finished plate. The right is only the wireframe the scan
    laid down first, a lattice of lit lines on black, and between the two a band has slipped sideways and left a magenta echo of its edge."""
    # S blued steel, W silver, C the cyan light, K the black under layer, M the magenta echo
    s.ramp('steel', ['C8D8F4', '8AA4D4', '465A92', '242E56'], 'SsdD')
    s.ramp('cyan', ['E2FFFF', '70E6FF', '2AA2DA'], 'Ccq')
    s.ramp('echo', ['FFC8FF', 'FF5EE2', 'A81C98'], 'Mmx')
    s.dot('W', 0xEAF1FF).dot('K', 0x0A0A18)

    # Helm: the left half a closed shell with a lit visor, the right half only the lattice, and the visor line doubled in magenta below.
    h = s.head
    h.shade('steel')
    h.map('f', [
        'WSSscccc',
        'WSssKKcK',
        'WssdKKcK',
        'WCCCcccc',
        'WdddKKcK',
        'mmmmmmmm',
        'sdddcccc',
        '.dDDKKc.',
    ])
    h.map('r', [
        'WSSSSssd',
        'WSsssssd',
        'WsssssdD',
        'WsCCCCdD',
        'WsdddddD',
        'Wmmmmmmx',
        'WsddddDD',
        '.sdDDDD.',
    ])
    h.map('l', [
        'cccccKKK',
        'KKcKKKcK',
        'KKcKKKcK',
        'ccccccc.',
        'KKcKKKcK',
        'mmmmmmmm',
        'ccccccc.',
        '.KKcKKK.',
    ])
    h.map('b', [
        'ccccSSsW',
        'KKcKsSsW',
        'KKcKsssW',
        'ccccsssW',
        'KKcKsddW',
        'mmmmmmmm',
        'ccccsddW',
        '.KKcdD..',
    ])
    h.map('t', [
        'WSSSccKK',
        'WSssccKK',
        'WSssccKK',
        'WSsscKKK',
        'WSsscKKK',
        'WSsscKKK',
        'WSssccKK',
        'dddcccKK',
    ])
    h.outline('steel', faces='rflb', borders='b', rows=(0, 3))

    # Cuirass: finished plate on the left with a lit gem and a silver rim, the right a wireframe, and a band across the middle that has
    # slipped one unit right of where it belongs, outlined in magenta. The lower right corner was never copied.
    b = s.body
    b.shade('steel')
    b.map('f', [
        'WSSscccc',
        'WSsscKKK',
        'WSsdcKKK',
        'WsCCcccc',
        'WsCqcKKK',
        'WsddcKKK',
        'mWWWWWWW',
        'msssssdD',
        'mdddddDD',
        'WSssm...',
        'Wsddm...',
        'Wdd.m...',
    ])
    b.map('b', [
        'ccccSSsW',
        'cKKKsssW',
        'cKKKsssW',
        'ccccsssW',
        'cKKKsssW',
        'cKKKsddW',
        'WWWWWWWm',
        'Ddsssssm',
        'DDdddddm',
        '...mSsdW',
        '...msddW',
        '...mddd.',
    ])
    b.map('r', ['WSSs', 'WSsd', 'WsCd', 'WsCd', 'WsdD', 'WsdD', 'WWWm', 'sssm', 'ddDm', 'WSsd', 'Wsdd', 'Wdd.'])
    b.map('l', ['cccc', 'cKKK', 'cKKK', 'cccc', 'cKKK', 'cKKK', 'WWWW', 'ssdD', 'dddD', '....', '....', '....'])
    b.map('t', ['WSSSccKK', 'WSsscKKK', 'WSsscKKK', 'dddccKKK'])
    b.outline('steel', faces='fb', borders='b', rows=(9, 12))

    # Arms: a pauldron of three plates with its outer corner dropped, then a forearm that is plate outside and wireframe inside.
    a = s.arm
    limb(a, [
        '.SSs', 'WSsd', 'WsdD', 'cccc', '.c.c', '.c.c', 'cccc', 'WSsd', 'WsdD', 'WdDD', '....', '....',
    ], [
        '.SSs', 'WSsd', 'WsdD', 'WWWm', 'WsdD', 'WsdD', 'WsdD', 'WSsd', 'WsdD', 'WdDD', '....', '....',
    ], l=[
        'cccc', 'KKcK', 'KKcK', 'cccc', '.c.c', '.c.c', 'cccc', 'cccc', 'KKcK', 'cccc', '....', '....',
    ])
    a.map('t', ['WSSs', 'WSsd', 'WsdD', 'dddD'])

    # Hips and legs: a tasset with a notch dropped from it, a knee plate with a stone, a wireframe shin and a lit sole.
    w = s.waist
    w.map('f', ['WWWWWWWm', 'WSssccKK', 'WsdcKKcK', 'Wdd.ccc.', '........'], y=7)
    w.map('b', ['mWWWWWWW', 'ccKKSssW', 'KcKKcdsW', '.cccdddW', '........'], y=7)
    w.map('r', ['WWWm', 'WSsd', 'Wsdd', 'Wdd.', '....'], y=7)
    w.map('l', ['WWWW', 'cccc', 'KKcK', '.cc.', '....'], y=7)
    g = s.leg
    limb(g, [
        'WSsd', 'WsdD', 'WdDD', '....', 'WSSs', 'WsCq', 'WsdD', 'c..c', 'cccc', 'c..c', 'WCCW', 'WdDD',
    ], [
        'WSsd', 'WsdD', 'WdDD', '....', 'WSSs', 'WsdD', 'WsdD', 'c..c', 'cccc', 'c..c', 'WCCW', 'WdDD',
    ], l=[
        'cccc', 'KKcK', 'cccc', '....', 'cccc', 'KcKc', 'cccc', 'c..c', 'cccc', 'c..c', 'WCCW', 'WdDD',
    ])
    f = s.foot
    limb(f, ['WSsd', 'WsdD', 'WdDD', 'WSsd', 'CCCC', 'DDDD'], ['WSsd', 'WsdD', 'WdDD', 'WSsd', 'CCCC', 'DDDD'], y=6)
    f.shade('steel', faces='u')
