"""Deep copy gear: the Scanfault suit, built from parts of a scan that did not finish.

Blued steel plates over a black under layer, silver trim, a lit seam where each piece has been joined to the next and
a few cutouts where a piece of the suit was never copied. Light is cyan, the echo of it is magenta.
"""

from armor import *  # noqa: F401,F403


@armor('scanfault')
def scanfault(s):
    s.mat('shell', 0x34426A, shine=0.5, grit=0.2).mat('plate', 0x6B82B0, shine=0.65, grit=0.12).mat('silver', 0xE4ECFA, shine=0.9, grit=0.08)
    s.mat('void', 0x0A0A16, shine=0.2, grit=0.1).mat('rune', 0xC59A3F, shine=0.8, grit=0.15).mat('dark', 0x151B2C, shine=0.4, grit=0.2)
    cyan, echo, white = 0x5FF3FF, 0xFF4FD8, 0xF2FAFF

    # Helmet: a closed shell with a split visor. The middle of the face is not there, and one corner of the brow has been dropped.
    helm(s, 'shell', 'none')
    plates(s.head, 'shell', [3, 6])
    s.head.rect('f', 0, 0, 8, 2.5, 'plate').rect('f', 1, 3, 7, 5.5, 'void').rect('f', 2, 6, 6, 8, 'silver').rows(7, 8, 'dark', 0, 'rl')
    s.head.glow('f', 1, 4, cyan).glow('f', 2, 4, cyan).glow('f', 5, 4, cyan).glow('f', 6, 4, cyan).glow('f', 3, 4, echo).glow('f', 4, 4, echo)
    for x in (2.5, 3.5, 4.5, 5.5):
        s.head.rect('f', x, 6.5, x + 0.5, 7.75, 'void')
    s.head.cutpoly('f', [(0, 0), (2, 0), (0, 2)])
    s.head.rect('r', 1, 3, 7, 5, 'void').rect('l', 1, 3, 7, 5, 'void').glow('r', 2, 4, cyan).glow('r', 3, 4, cyan).glow('l', 4, 4, cyan).glow('l', 5, 4, cyan)
    engraving(s.head, 'shell', 'rune', 0.6, 'border', 'rlb', rows=(0, 3))
    circuitry(s.head, 'shell', cyan, 0.8, 'b')
    s.head.rect('b', 2, 5, 6, 7, 'plate').glow('b', 3, 6, echo).glow('b', 4, 6, echo)
    s.hat.top('plate', 0, 3, 0, 5, 8).rect('f', 3, 0, 5, 1, 'rune').rect('b', 2, 0, 6, 3, 'silver').rect('b', 3, 3, 5, 5, 'plate')
    s.hat.rect('r', 0, 1, 4, 2, 'silver').rect('l', 4, 1, 8, 2, 'silver').glow('b', 3, 1, cyan).glow('b', 4, 1, cyan)
    s.hat.cutpoly('r', [(6, 0), (8, 0), (8, 3)])

    # Chestplate: layered. Two chest plates over banded steel with a dark spine between them, a lit core, a seam of circuitry
    # down the back and a lower corner that never came.
    torso(s, 'shell')
    plates(s.body, 'shell', [4, 7, 10])
    s.body.rect('f', 0, 0, 3.5, 5, 'plate').rect('f', 4.5, 0, 8, 5, 'plate').rect('f', 3.5, 0, 4.5, 12, 'dark').rect('f', 0, 5, 8, 6, 'silver')
    engraving(s.body, 'plate', 'silver', 0.45, 'border', 'f', rows=(0, 5))
    gem(s.body, 'f', 4, 2.6, cyan, 2.2, 'silver', 'diamond', 1.0)
    s.body.rect('f', 1, 7, 3, 9.5, 'dark').rect('f', 5, 7, 7, 9.5, 'dark')
    s.body.glow('f', 3, 7, echo).glow('f', 4, 9, cyan).glow('f', 3, 11, echo)
    circuitry(s.body, 'dark', cyan, 1.0, 'f', rows=(6, 12))
    circuitry(s.body, 'shell', cyan, 0.9, 'b')
    s.body.rect('b', 2, 1, 6, 8, 'plate').rect('b', 3, 2, 5, 7, 'dark').glow('b', 3, 4, cyan).glow('b', 4, 4, echo).glow('b', 3, 5, echo).glow('b', 4, 5, cyan)
    trim(s.body, 'rune', 5, 'rflb')
    trim(s.body, 'rune', 11, 'rflb')
    s.body.cutpoly('f', [(6, 12), (8, 8.5), (8, 12)])
    s.body.line('f', 6, 12, 8, 8.5, 'void', 0.5)
    s.body.glow('f', 6, 11, echo).glow('f', 7, 9, echo).glow('f', 7, 10, echo)
    points(s.body, 10.5, 1.5, 2.0, 'rflb')

    # Arms: a pauldron in three layers with its corner cut away, a dark sleeve and a gauntlet with its cuff dropped a little off.
    sleeves(s, 'dark', 0, 12)
    s.arm.rows(0, 5, 'shell').rows(0, 3, 'plate').rows(0, 1, 'silver').rows(5, 6, 'rune').rows(3, 4, 'silver', 0, 'rlfb')
    plates(s.arm, 'shell', [2, 4], 'rflb')
    s.arm.rows(8, 12, 'plate').rows(8, 9, 'silver')
    engraving(s.arm, 'plate', 'silver', 0.4, 'border', 'rflb', rows=(8, 12))
    s.arm.glow('r', 1, 6, cyan).glow('r', 2, 6, cyan).glow('f', 1, 10, echo).glow('f', 2, 10, cyan).glow('r', 1, 1, cyan).glow('r', 2, 1, cyan)
    s.arm.cutpoly('r', [(0, 12), (0, 10), (1.5, 12)])
    s.arm.cutpoly('f', [(0, 0), (1.5, 0), (0, 1.5)])
    points(s.arm, 11, 1, 2.0, 'rflb')
    s.arm.top('silver')

    # Leggings: a belt, tassets in points, plates on the thigh and a knee guard with a lit stone.
    pants(s, 'shell', 6, 12)
    s.waist.rows(6, 8, 'silver').rows(7, 8, 'rune').rect('f', 3, 8, 5, 12, 'dark')
    plates(s.waist, 'shell', [9, 10], 'rflb')
    engraving(s.waist, 'shell', 'silver', 0.5, 'border', 'f', rows=(8, 12))
    gem(s.waist, 'f', 4, 6.8, echo, 1.4, 'silver', 'square', 1.0)
    points(s.waist, 10, 2.0, 2.0, 'rflb')
    s.leg.rows(0, 12, 'shell').rows(3, 6, 'plate').rows(6, 7, 'silver').rows(9, 12, 'dark')
    plates(s.leg, 'shell', [3], 'rflb')
    s.leg.rect('f', 0.5, 3.5, 3.5, 6, 'plate')
    gem(s.leg, 'f', 2, 4.7, cyan, 1.3, 'silver', 'diamond', 1.0)
    circuitry(s.leg, 'dark', cyan, 0.8, 'rl', rows=(7, 12))
    s.leg.cutpoly('f', [(0, 12), (0, 10), (2, 12)])
    s.leg.glow('r', 1, 9, echo).glow('l', 2, 8, cyan)

    # Boots: a tall shaft with a silver cuff, a plated toe and a light along the sole.
    boots(s, 'shell', 4)
    s.foot.rows(4, 6, 'silver').rows(5, 6, 'rune').rect('f', 0, 7, 4, 11, 'plate').rect('f', 0.5, 7.5, 3.5, 8.5, 'silver')
    plates(s.foot, 'shell', [8], 'rflb')
    s.foot.rows(11, 12, 'dark')
    for face in 'rlfb':
        s.foot.glow(face, 1, 11, cyan).glow(face, 2, 11, echo)
    s.foot.glow('r', 0, 7, cyan)
    s.foot.cutpoly('f', [(0, 4), (1.5, 4), (0, 5.5)])
