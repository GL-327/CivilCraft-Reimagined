"""Field issue: canvas patched with plate off the later Divisions.
"""

from armor import armor, boots, cap, cracks, folds, grain, helm, hood, mottled, pants, plates, ragged, ribbed, scales, sleeves, speckle, sprinkle, stencil, torso, weave  # noqa: F401


@armor('salvager')
def salvager(s):
    s.mat('canvas', 0x8D7B56, grit=0.4).mat('plate', 0x596070, shine=0.5, grit=0.2).mat('rust', 0xA9572B, grit=0.4).mat('strap', 0x372E26, grit=0.25)
    s.mat('tape', 0xE2B21C, grit=0.15)
    lens = 0xFFB02E
    helm(s, 'canvas', 'none')
    folds(s.head, 'canvas', 0.6)
    s.head.rect('f', 0, 2, 8, 5, 'strap').rect('f', 2, 5, 6, 8, 'plate').rows(3, 4, 'strap', 0, 'rlb').px('f', 3, 6, 'strap').px('f', 4, 6, 'strap').px('f', 3, 7, 'rust')
    for x in (1, 2, 5, 6):
        s.head.glow('f', x, 3, lens)
    s.head.px('f', 1, 2, 'plate', 0.6).px('f', 6, 2, 'plate', 0.6).top('plate', 0, 1, 1, 4, 5).top('rust', 0, 5, 3, 7, 6)
    torso(s, 'canvas')
    folds(s.body, 'canvas', 0.6)
    s.body.rect('f', 0, 1, 4, 6, 'plate').rect('f', 5, 3, 8, 7, 'rust').rect('b', 2, 1, 7, 5, 'plate').rect('b', 0, 6, 3, 9, 'rust')
    s.body.rect('f', 0, 3, 4, 4, 'tape').px('f', 1, 3, 'strap').px('f', 3, 3, 'strap')
    for n in range(8):
        s.body.px('b', n, 2 + n, 'strap').px('b', 7 - n, 2 + n, 'strap')
    s.body.px('f', 0, 1, 'strap', 1).px('f', 3, 1, 'strap', 1).px('f', 0, 5, 'strap', 1).px('f', 3, 5, 'strap', 1)
    sleeves(s, 'canvas', 0, 8)
    folds(s.arm, 'canvas', 0.6)
    s.arm.rect('r', 0, 0, 4, 4, 'plate').rect('f', 2, 0, 4, 3, 'plate').rect('b', 0, 0, 2, 3, 'plate').top('plate').rows(5, 6, 'rust', 0, 'rf').rows(7, 8, 'strap')
    s.arm.px('r', 0, 0, 'strap', 1).px('r', 3, 0, 'strap', 1).px('r', 1, 2, 'tape').px('r', 2, 2, 'tape')
    pants(s, 'canvas', 7, 10)
    folds(s.leg, 'canvas', 0.6)
    s.waist.rows(7, 9, 'strap').rect('f', 0, 8, 2, 11, 'rust').rect('f', 6, 8, 8, 11, 'plate').rect('r', 1, 8, 3, 11, 'strap').px('f', 3, 7, 'tape').px('f', 4, 7, 'tape')
    s.leg.rect('f', 0, 4, 4, 7, 'plate').rect('r', 1, 4, 4, 7, 'plate').px('f', 0, 4, 'strap', 1).px('f', 3, 6, 'strap', 1).rows(9, 10, 'strap')
    boots(s, 'strap', 6)
    s.foot.rect('f', 0, 9, 4, 12, 'plate').rect('r', 2, 9, 4, 12, 'plate').rows(6, 7, 'rust').px('f', 1, 8, 'tape')
