"""The Understudy's skin: graphite lacquer cut with brass seams, a ball joint at every hinge, paper specimen tags at the waist, a wind-up
key between the shoulder blades and one vertical slit of light where a face should be."""

from armor import *  # noqa: F403


def limb(p, f, r, b=None, l=None, y=0):
    """Paints the four sides of an arm, leg or boot; the back and the inner side repeat the front and the outer side unless given."""
    p.map('f', f, y=y).map('r', r, y=y).map('b', b or f, y=y).map('l', l or r, y=y)


@armor('understudy')
def understudy(s):
    """A stage puppet of lacquered graphite. Every limb is a jointed segment with a brass ball at the hinge, the tailcoat splits into two
    long tails at the back, tailored seams in brass curve over the chest, and the head is a blank oval with a single lit slit."""
    # L graphite lacquer, F the blank faceplate, B brass, P paper tags, E and e the one slit of light
    s.ramp('lacquer', ['9AA2B8', '5E6578', '383D4C', '15171E'], 'LlkK')
    s.ramp('face', ['9AA1B4', '6B7286', '444A5A'], 'Ffg')
    s.ramp('brass', ['F6DC86', 'C99E3E', '85621F', '4A3510'], 'BbcC')
    s.ramp('paper', ['F6F0DA', 'CFC6A6'], 'Pp')
    s.dot('E', 0xFFF6D2).dot('e', 0xFF9A2E)

    # Head: a smooth hood, a blank oval faceplate in a brass rim and one vertical slit of light where a face should be.
    h = s.head
    h.shade('lacquer')
    h.map('f', [
        'LLLllkkK',
        'LlBBBbkK',
        'LBFEeFbK',
        'lBFEegbk',
        'lBFEegbk',
        'lBFEegbk',
        'lkBBbckK',
        '.kkllkK.',
    ])
    h.map('r', [
        'LLLllkkK',
        'LllllkkK',
        'LllBBbkK',
        'llllbckK',
        'llllbckK',
        'llllbckK',
        'lkkllkkK',
        '.kkllkK.',
    ])
    h.copy('r', 'l', flip=True)
    h.map('b', [
        'LLLllkkK',
        'LllllkkK',
        'LllllkkK',
        'llBBBbkk',
        'llcCCckk',
        'lllllkkK',
        'lkkllkkK',
        '.kkllkK.',
    ])
    h.map('t', [
        'LLLLllkk',
        'LllllkkK',
        'LllBBbkK',
        'LlBllbkK',
        'LlBllbkK',
        'LllbbckK',
        'lllllkkK',
        'kkkkkkKK',
    ])
    h.outline('lacquer', faces='rflb', borders='b', rows=(0, 7))

    # Torso: an hourglass of lacquer, two tailored brass seams curving from the shoulders to the waist, a brass belt, a wind-up key on
    # the back with a bow and a split shank, and the tailcoat parted into two long tails.
    b = s.body
    b.shade('lacquer')
    b.map('f', [
        'LBlllbkK',
        'LlBllbkK',
        'LlBllbkK',
        'LllBlbkK',
        'LllBbckK',
        'lllbBckK',
        'lllcBbkK',
        'lllkBblk',
        'kkkkBbkk',
        'BBBBBBBb',
        'bcCcbCcb',
        'LlklkkKK',
    ])
    b.line('f', 1, 0, 2, 3, ('brass', 1))
    b.line('f', 6, 0, 5, 3, ('brass', 1))
    b.dots('f', 'b', (2, 4), (5, 4), (3, 6), (4, 6))
    b.map('b', [
        'LlllllkK',
        'LlBBllkK',
        'LlBBllkK',
        'LllbbllK',
        'LlllbBlk',
        'LlllbBlk',
        'LlllbBkk',
        'lllllbkk',
        'kkkkkkkk',
        'BBBBBBBb',
        'bcCcbCcb',
        'LlklkkKK',
    ])
    b.map('b', ['.BB..BB.', '.Bb..bB.', '..bBBb..', '...cC...', '...cC...', '..bcCb..'], y=1)
    b.map('r', ['LlkK', 'LlkK', 'LlkK', 'LlkK', 'LlkK', 'lkkK', 'lkkK', 'lkkK', 'kkkk', 'BBBb', 'bcCb', 'LlkK'])
    b.copy('r', 'l', flip=True)
    b.map('t', ['LLLLLLLl', 'LlllllkK', 'llllllkK', 'kkkkkkKK'])
    b.notch('f', 'b', [0, 1, 0, 0, 0, 0, 1, 0])
    b.notch('b', 'b', [0, 1, 4, 4, 4, 4, 1, 0])
    b.outline('lacquer', faces='fb', borders='b', rows=(9, 12))

    # Arms: a brass ball at the shoulder and another at the elbow, graphite segments with a lit seam between, a dark cuff.
    a = s.arm
    limb(a, [
        'BBBb', 'BBbc', 'LllK', 'LlkK', 'LlkK', 'BBBb', 'BBbc', 'LllK', 'LlkK', 'LlkK', 'kkkk', 'KKKK',
    ], [
        'BBBb', 'BBbc', 'LllK', 'LlkK', 'LlkK', 'BBBb', 'BBbc', 'LllK', 'LlkK', 'LlkK', 'kkkk', 'KKKK',
    ])
    a.map('t', ['BBBB', 'BbbC', 'LllK', 'kkkK'])

    # Hips: a brass ring, two paper specimen tags hung on cord, short dark skirts. Legs: a brass ball at the knee, graphite below.
    w = s.waist
    w.map('f', ['BBBBBBBb', 'LllPPlkK', 'LlkPpkKK', 'lkkpplkK', 'kkkkkkKK'], y=7)
    w.map('b', ['BBBBBBBb', 'LlkkllkK', 'LlkkkkkK', 'lkkkklkK', 'kkkkkkKK'], y=7)
    w.map('r', ['BBBb', 'LlkK', 'LlkK', 'lkkK', 'kkKK'], y=7)
    w.copy('r', 'l', flip=True)
    w.notch('f', 'b', [0, 1, 0, 2, 2, 0, 1, 0])
    w.notch('b', 'b', [0, 1, 0, 1, 1, 0, 1, 0])
    g = s.leg
    limb(g, [
        'LllK', 'LlkK', 'LlkK', 'lkkK', 'BBBb', 'BBbc', 'LllK', 'LlkK', 'LlkK', 'lkkK', 'kkkK', 'KKKK',
    ], [
        'LllK', 'LbkK', 'LbkK', 'lbkK', 'BBBb', 'BBbc', 'LllK', 'LbkK', 'LbkK', 'lbkK', 'kkkK', 'KKKK',
    ])

    # Boots: lacquer with a brass collar and a rounded toe like a doll's shoe.
    f = s.foot
    limb(f, ['BBBb', 'LllK', 'LlkK', 'lkkK', 'kkkK', 'KKKK'], ['BBBb', 'LllK', 'LlkK', 'lkkK', 'kkkK', 'KKKK'], y=6)
    f.notch('f', 'b', [1, 0, 0, 1])
    f.notch('r', 'b', [0, 0, 0, 1])
    f.shade('lacquer', faces='u')
