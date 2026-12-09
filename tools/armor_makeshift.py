"""The makeshift batch: what a survivor makes from what the copy grows.
"""

from armor import armor, boots, cap, cracks, folds, grain, helm, hood, mottled, pants, plates, ragged, ribbed, scales, sleeves, speckle, sprinkle, stencil, torso, weave  # noqa: F401


@armor('leafwrap')
def leafwrap(s):
    s.mat('leaf', 0x4C9A34, grit=0.45).mat('pale', 0x9BCB4B, grit=0.3).mat('twig', 0x6E4B2A, grit=0.3).mat('berry', 0xD8452F, grit=0.1)
    hood(s, 'leaf')
    scales(s.head, 'leaf', 1.2)
    for face, x, y in (('f', 0, 0), ('f', 3, 1), ('f', 6, 0), ('r', 2, 1), ('r', 6, 3), ('l', 1, 2), ('l', 5, 0), ('b', 1, 1), ('b', 4, 3), ('b', 6, 6), ('f', 7, 5), ('f', 0, 6)):
        s.hat.px(face, x, y, 'pale', 0.4)
    s.hat.top('leaf', 0.4, 2, 2, 4, 4).top('pale', 0.6, 4, 4, 6, 6)
    torso(s, 'leaf')
    scales(s.body, 'leaf', 1.2)
    for n in range(8):
        s.body.px('f', n, 2 + n, 'twig').px('f', n, 3 + n, 'twig', -0.5)
    s.body.px('f', 2, 3, 'berry', 0.5).px('f', 5, 9, 'berry', 0.5).px('f', 6, 6, 'pale', 0.8)
    ragged(s.body, 11, 'pale')
    sleeves(s, 'leaf', 0, 4)
    scales(s.arm, 'leaf', 1.2)
    ragged(s.arm, 4, 'pale')
    s.waist.rows(7, 8, 'twig').rows(8, 12, 'leaf')
    s.leg.rows(0, 5, 'leaf').top('leaf')
    scales(s.waist, 'leaf', 1.2)
    scales(s.leg, 'leaf', 1.2)
    ragged(s.leg, 5, 'pale')
    s.waist.px('f', 3, 7, 'berry', 0.5)
    s.foot.rows(6, 8, 'leaf').rows(9, 10, 'twig', 0, 'rf').rows(11, 12, 'twig').under('twig')
    ragged(s.foot, 8, 'pale')
