"""The tidewater batch: the Spinecoat."""

from armor import armor, boots, cap, cracks, folds, grain, helm, hood, mottled, pants, plates, ragged, ribbed, scales, sleeves, speckle, sprinkle, stencil, torso, weave  # noqa: F401


@armor('spinecoat')
def spinecoat(s):
    s.mat('cactus', 0x5C9A3E, grit=0.25).mat('rib', 0x3D7030, grit=0.2).mat('spine', 0xF0E9C4, grit=0.05).mat('bloom', 0xEA5D9B, grit=0.15)

    def flesh(part, faces='rflb'):
        ribbed(part, 'cactus', 1.0, faces)
        for _ in range(part.length * part.h // 9):
            along, y = part.suit.rng.randrange(0, part.length, 2), part.suit.rng.randrange(part.h)
            for face in faces:
                x = along - part.start[face]
                if 0 <= x < part.width[face] and part.has(face, x, y):
                    part.px(face, x, y, 'spine', 0.6)

    cap(s, 'cactus', 4)
    flesh(s.head)
    s.head.rows(3, 4, 'rib').top('bloom', 0, 3, 3, 5, 5)
    s.hat.top('bloom', 0.3, 2, 2, 6, 6).top('spine', 0.5, 3, 3, 5, 5)
    torso(s, 'cactus')
    flesh(s.body)
    s.body.cut('f', 3, 0, 5, 2).rows(11, 12, 'rib').px('f', 6, 2, 'bloom', 0.4).px('f', 6, 3, 'bloom')
    sleeves(s, 'cactus', 0, 5)
    flesh(s.arm)
    s.arm.rows(4, 5, 'rib')
    pants(s, 'cactus', 7, 10)
    flesh(s.leg)
    flesh(s.waist)
    s.waist.rows(7, 8, 'rib')
    s.leg.rows(9, 10, 'rib')
    boots(s, 'cactus', 7)
    flesh(s.foot)
    s.foot.rows(7, 8, 'rib').rows(11, 12, 'rib')
