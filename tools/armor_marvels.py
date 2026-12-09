"""Marvels: a suit of feathers from something that never came down.
"""

from armor import armor, boots, cap, cracks, folds, grain, helm, hood, mottled, pants, plates, ragged, ribbed, scales, sleeves, speckle, sprinkle, stencil, torso, weave  # noqa: F401


@armor('galecrest')
def galecrest(s):
    s.mat('feather', 0xECF5F9, shine=0.3, grit=0.2).mat('sky', 0x9BD3EE, grit=0.2).mat('storm', 0x566C82, grit=0.25).mat('beak', 0xE9B54A, shine=0.5, grit=0.1)
    eye = 0xD4F6FF
    helm(s, 'feather', 'none')
    scales(s.head, 'feather', 0.8)
    s.head.rect('f', 1, 3, 7, 5, 'storm', -0.8).rect('f', 3, 4, 5, 7, 'beak').px('f', 3, 7, 'beak', -0.5).glow('f', 1, 3, eye).glow('f', 2, 3, eye).glow('f', 5, 3, eye).glow('f', 6, 3, eye)
    s.head.rows(6, 8, 'storm', 0, 'rlb')
    s.hat.top('sky', 0, 3, 0, 5, 8).rect('b', 2, 0, 6, 6, 'sky').rect('b', 3, 6, 5, 8, 'feather').rect('r', 0, 1, 3, 3, 'sky').rect('l', 5, 1, 8, 3, 'sky')
    torso(s, 'feather')
    scales(s.body, 'feather', 0.9)
    s.body.rows(4, 8, 'sky').rows(8, 12, 'storm')
    scales(s.body, 'sky', 0.9)
    ragged(s.body, 8, 'sky')
    s.body.rect('f', 3, 0, 5, 2, 'beak').glow('f', 3, 2, eye).glow('f', 4, 2, eye)
    sleeves(s, 'feather', 0, 6)
    scales(s.arm, 'feather', 0.9)
    ragged(s.arm, 6, 'sky')
    s.arm.rows(8, 12, 'storm').rows(11, 12, 'beak').top('feather')
    s.waist.rows(7, 8, 'beak').rows(8, 11, 'sky')
    ragged(s.waist, 11, 'feather')
    scales(s.waist, 'sky', 0.9)
    s.leg.rows(0, 10, 'storm').top('storm').rows(0, 3, 'sky')
    ragged(s.leg, 3, 'feather')
    s.leg.rows(6, 7, 'beak')
    boots(s, 'storm', 6)
    s.foot.rows(6, 7, 'sky').rect('f', 0, 10, 4, 12, 'beak').px('f', 1, 10, 'storm').px('f', 2, 10, 'storm').rows(11, 12, 'beak', 0, 'r')
