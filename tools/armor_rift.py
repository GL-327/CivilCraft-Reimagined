"""Rift gear: a sealed suit from further down.
"""

from armor import armor, boots, cap, cracks, folds, grain, helm, hood, mottled, pants, plates, ragged, ribbed, scales, sleeves, speckle, sprinkle, stencil, torso, weave  # noqa: F401


@armor('farwalker')
def farwalker(s):
    s.mat('suit', 0xDAD3BF, grit=0.25).mat('seal', 0x6D6977, grit=0.2).mat('glass', 0x15101F, shine=0.6, grit=0.05).mat('dark', 0x3A3644, grit=0.2)
    rift = 0xC86BFF
    vials = (0xBFEFFF, 0x6BD66B, 0xF2D27A, 0x2FB8A8, 0xFF8A3D, 0xB04ACF)
    helm(s, 'suit', 'none')
    folds(s.head, 'suit', 0.5)
    s.head.rect('f', 0, 2, 8, 6, 'glass').rect('r', 4, 2, 8, 6, 'glass').rect('l', 0, 2, 4, 6, 'glass')
    for x, y in ((1, 2), (2, 2), (3, 3), (6, 4)):
        s.head.glow('f', x, y, rift)
    s.head.rect('f', 3, 6, 5, 8, 'seal').rows(7, 8, 'seal', 0, 'rlb').rows(1, 2, 'seal', 0, 'rfl').glow('b', 3, 3, rift).glow('b', 4, 3, rift)
    s.hat.top('seal', 0, 3, 0, 5, 8).rect('f', 3, 0, 5, 1, 'seal').glow('f', 3, 0, rift)
    torso(s, 'suit')
    folds(s.body, 'suit', 0.5)
    s.body.rect('f', 1, 0, 2, 5, 'seal').rect('f', 6, 0, 7, 5, 'seal').rect('f', 0, 5, 8, 7, 'seal').rect('b', 1, 1, 7, 8, 'dark').rect('b', 2, 2, 6, 7, 'seal')
    for n, colour in enumerate(vials):
        s.body.glow('f', 1 + n, 5, colour)
    s.body.rect('r', 1, 0, 2, 12, 'dark').rect('l', 2, 0, 3, 12, 'dark').glow('b', 3, 4, rift).glow('b', 4, 4, rift).glow('b', 3, 5, rift).glow('b', 4, 5, rift)
    s.body.rows(11, 12, 'seal')
    sleeves(s, 'suit', 0, 12)
    folds(s.arm, 'suit', 0.5)
    s.arm.rows(10, 12, 'seal').rows(4, 5, 'seal').rect('r', 1, 7, 3, 9, 'dark').glow('r', 1, 8, rift).glow('r', 2, 7, vials[2]).top('seal')
    pants(s, 'suit', 7, 11)
    folds(s.leg, 'suit', 0.5)
    s.waist.rows(7, 8, 'seal').rect('r', 1, 8, 3, 11, 'dark').rect('l', 1, 8, 3, 11, 'dark').glow('f', 4, 7, rift)
    s.leg.rows(4, 6, 'seal').rect('r', 1, 0, 2, 4, 'dark').rect('r', 1, 6, 2, 11, 'dark')
    boots(s, 'seal', 5)
    s.foot.rows(5, 6, 'dark').rows(11, 12, 'dark').rect('f', 0, 9, 4, 11, 'dark', 0.4)
    for face in 'rfb':
        for x in (0, 2):
            s.foot.glow(face, x, 7, rift)
