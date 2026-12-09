"""The voidstone batch: worn textures for the set made from what was in the void."""

from armor import armor, boots, cap, cracks, folds, grain, helm, hood, mottled, pants, plates, ragged, ribbed, scales, sleeves, speckle, sprinkle, stencil, torso, weave  # noqa: F401

@armor('slagscale')
def slagscale(s):
    s.mat('basalt', 0x33343B, shine=0.3, grit=0.25).mat('crust', 0x1A1A20, grit=0.15).mat('glass', 0xC26A1C, shine=0.6, grit=0.1)
    lava, hot = 0xFF7A1A, 0xFFD15A
    helm(s, 'basalt', 'none')
    plates(s.head, 'basalt', (2, 6))
    s.head.rect('f', 1, 3, 7, 6, 'glass').rect('r', 5, 3, 8, 5, 'glass').rect('l', 0, 3, 3, 5, 'glass').glow('f', 1, 3, hot).glow('f', 2, 4, hot)
    s.head.rows(7, 8, 'crust')
    torso(s, 'basalt')
    scales(s.body, 'basalt', 0.7)
    for y in (3, 7):
        s.body.rows(y, y + 1, 'crust')
        for face in 'rflb':
            for x in range(s.body.width[face]):
                if (x + y) % 3 != 0:
                    s.body.glow(face, x, y, lava if (x + y) % 2 else hot)
    s.body.rows(11, 12, 'crust').rect('f', 3, 0, 5, 2, 'glass')
    sleeves(s, 'basalt', 0, 5)
    scales(s.arm, 'basalt', 0.7)
    s.arm.rows(5, 8, 'crust').rows(8, 12, 'basalt').top('crust')
    for face in 'rflb':
        for x in (0, 2):
            s.arm.glow(face, x, 4, lava)
    s.waist.rows(7, 12, 'basalt').rows(7, 8, 'crust')
    s.leg.rows(0, 12, 'crust').top('basalt').rows(0, 5, 'basalt').rows(7, 9, 'basalt')
    scales(s.leg, 'basalt', 0.7)
    for face in 'rflb':
        for x in (1, 3):
            s.leg.glow(face, x, 5, lava)
    boots(s, 'basalt', 4)
    plates(s.foot, 'basalt', (7,))
    s.foot.rows(11, 12, 'crust').under('crust')
    for face in 'rflb':
        for x in range(4):
            s.foot.glow(face, x, 10, lava if x % 2 else hot)
