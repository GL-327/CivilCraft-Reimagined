"""The sets that were in the game before they had textures of their own: issue kit, the gathering details,
containment gear, boss and dragon sets and the powered armour.
"""

from armor import armor, boots, cap, cracks, folds, grain, helm, hood, mottled, pants, plates, ragged, ribbed, scales, sleeves, speckle, sprinkle, stencil, torso, weave  # noqa: F401


def _division(s, visor):
    s.mat('plate', 0x596070, shine=0.5, grit=0.2).mat('suit', 0x1E2129, grit=0.15).mat('trim', 0x2E2A36, shine=0.3, grit=0.15)
    s.mat('paint', 0xC4CAD4, grit=0.35).mat('hazard', 0xE2B21C, grit=0.2).mat('glass', 0x0C1018, shine=0.6, grit=0.05)
    light = 0x7FC4FF
    helm(s, 'plate', 'none')
    s.head.rect('f', 1, 3, 7, 5, 'glass').rect('r', 5, 3, 8, 5, 'glass').rect('l', 0, 3, 3, 5, 'glass')
    s.head.rows(7, 8, 'trim').rect('f', 3, 5, 5, 8, 'trim').rect('b', 2, 2, 6, 6, 'trim')
    s.head.px('f', 2, 6, 'suit').px('f', 5, 6, 'suit').px('r', 2, 5, 'suit').px('l', 5, 5, 'suit')
    s.head.glow('b', 3, 4, light).glow('b', 4, 4, light)
    s.head.top('trim', 0, 3, 0, 5, 8)
    s.hat.rect('f', 0, 2, 8, 3, 'plate', 0.4).rect('r', 4, 2, 8, 3, 'plate', 0.4).rect('l', 0, 2, 4, 3, 'plate', 0.4)
    s.hat.top('trim', 0.3, 3, 1, 5, 8)
    if visor:
        for x in range(1, 7):
            s.head.glow('f', x, 3, visor)
        s.head.glow('r', 6, 3, visor).glow('r', 7, 3, visor).glow('l', 0, 3, visor).glow('l', 1, 3, visor)
        s.hat.glow('r', 2, 1, visor).glow('l', 5, 1, visor)
    torso(s, 'plate')
    s.body.rows(7, 12, 'suit').rect('f', 1, 8, 7, 9, 'plate').rect('f', 2, 10, 6, 11, 'plate').rect('b', 1, 8, 7, 9, 'plate')
    plates(s.body, 'plate', (3,), 'f')
    s.body.rect('f', 3, 0, 5, 2, 'trim').rect('b', 2, 1, 6, 7, 'trim').rect('r', 1, 2, 3, 6, 'trim').rect('l', 1, 2, 3, 6, 'trim')
    stencil(s.body, 'b', 1, 8, '13', 'paint')
    s.body.art('f', 1, 4, ['###', '# #'], {'#': ('paint', 0.3)})
    s.body.glow('f', 5, 4, light).glow('f', 6, 4, light).glow('b', 3, 2, light).glow('b', 4, 2, light).glow('b', 3, 5, light).glow('b', 4, 5, light)
    sleeves(s, 'plate', 0, 5)
    s.arm.rows(5, 8, 'suit').rows(8, 12, 'plate').rows(11, 12, 'trim')
    s.arm.art('r', 0, 1, ['#..#', '.##.', '#..#'], {'#': 'hazard'}).rows(4, 5, 'trim').glow('r', 2, 9, light)
    s.arm.top('trim')
    s.waist.rows(7, 9, 'trim').rows(9, 12, 'plate', -0.2).rect('f', 3, 7, 5, 9, 'plate', 0.5)
    s.leg.rows(0, 5, 'plate').rows(5, 7, 'trim').rows(7, 10, 'suit').top('plate')
    plates(s.leg, 'plate', (2,))
    s.leg.rect('f', 1, 7, 3, 10, 'plate').glow('r', 1, 1, light)
    boots(s, 'plate', 6)
    s.foot.rows(6, 7, 'trim').rows(11, 12, 'suit').rect('f', 0, 9, 4, 11, 'trim', 0.3)


@armor('division_plate')
def division_plate(s):
    _division(s, None)


@armor('drius_helm')
def drius_helm(s):
    _division(s, 0x8FD0FF)


@armor('wildstalker')
def wildstalker(s):
    s.mat('hide', 0x6F5230, grit=0.4).mat('fur', 0xC2A475, grit=0.5).mat('cord', 0x3A2916, grit=0.3).mat('claw', 0xD3432B, grit=0.1)
    hood(s, 'hide')
    mottled(s.head, 'hide')
    s.head.rect('f', 0, 2, 1, 8, 'fur').rect('f', 7, 2, 8, 8, 'fur').rect('f', 1, 1, 7, 2, 'fur')
    s.hat.top('fur', 0.3, 1, 2, 3, 4).top('fur', 0.3, 5, 2, 7, 4).px('f', 1, 0, 'hide').px('f', 6, 0, 'hide')
    torso(s, 'hide')
    mottled(s.body, 'hide')
    s.body.rows(0, 2, 'fur')
    ragged(s.body, 2, 'fur')
    s.body.art('f', 1, 4, ['#.#.#.', '.#.#.#', '.#.#.#', '..#.#.'], {'#': 'claw'})
    s.body.rect('b', 2, 4, 6, 9, 'fur', -0.3)
    sleeves(s, 'hide', 0, 5)
    s.arm.rows(4, 5, 'fur').rows(9, 12, 'cord').top('fur')
    weave(s.arm, 'cord', 0.7)
    pants(s, 'hide', 7, 10)
    mottled(s.leg, 'hide')
    s.waist.rows(7, 8, 'cord').px('f', 3, 7, 'claw').px('f', 4, 7, 'claw')
    s.leg.rows(4, 6, 'fur')
    boots(s, 'hide', 6)
    s.foot.rows(6, 8, 'fur').rows(11, 12, 'cord')


@armor('ironbark')
def ironbark(s):
    s.mat('iron', 0x9099A4, shine=0.6, grit=0.2).mat('bark', 0x6A492C, grit=0.35).mat('copper', 0xCC733B, shine=0.5, grit=0.1)
    helm(s, 'iron', 'tee')
    plates(s.head, 'iron', (2,))
    s.head.top('bark', 0, 3, 0, 5, 8).rows(7, 8, 'bark', 0, 'rlb').px('f', 0, 4, 'copper').px('f', 7, 4, 'copper').px('r', 4, 4, 'copper').px('l', 3, 4, 'copper')
    torso(s, 'iron')
    plates(s.body, 'iron', (3, 8))
    s.body.rect('f', 2, 1, 6, 10, 'bark').rect('b', 2, 1, 6, 10, 'bark')
    grain(s.body, 'bark')
    for x, y in ((1, 1), (6, 1), (1, 10), (6, 10)):
        s.body.px('f', x, y, 'copper', 0.5).px('b', x, y, 'copper', 0.5)
    sleeves(s, 'iron', 0, 5)
    plates(s.arm, 'iron', (2,))
    s.arm.rows(4, 5, 'bark').rows(8, 12, 'bark').rows(9, 10, 'iron').top('iron').px('r', 1, 1, 'copper', 0.5).px('r', 2, 1, 'copper', 0.5)
    grain(s.arm, 'bark')
    s.waist.rows(7, 9, 'bark').rows(9, 12, 'iron').px('f', 3, 7, 'copper').px('f', 4, 7, 'copper')
    s.leg.rows(0, 10, 'iron').top('iron').rows(4, 6, 'bark')
    plates(s.leg, 'iron', (2, 8))
    boots(s, 'iron', 6)
    s.foot.rows(6, 7, 'bark').rows(11, 12, 'bark')
    plates(s.foot, 'iron', (9,))


@armor('prospector')
def prospector(s):
    s.mat('canvas', 0xA07E50, grit=0.4).mat('leather', 0x57391F, grit=0.3).mat('metal', 0x8D939B, shine=0.5, grit=0.15).mat('dust', 0x6F5A3C, grit=0.4)
    lamp = 0xFFE27A
    cap(s, 'canvas', 4)
    s.head.rows(3, 4, 'leather').rect('f', 3, 0, 5, 3, 'metal').glow('f', 3, 1, lamp).glow('f', 4, 1, lamp)
    s.hat.rect('f', 2, 0, 6, 1, 'metal', 0.3).glow('f', 3, 1, lamp).glow('f', 4, 1, lamp)
    torso(s, 'canvas')
    folds(s.body, 'canvas')
    s.body.cut('f', 3, 0, 5, 3).rect('f', 1, 0, 2, 12, 'leather').rect('f', 6, 0, 7, 12, 'leather').rect('b', 1, 0, 2, 12, 'leather').rect('b', 6, 0, 7, 12, 'leather')
    s.body.rect('f', 2, 7, 6, 10, 'dust').rect('f', 2, 7, 6, 8, 'leather').px('f', 4, 4, 'metal', 0.5)
    sleeves(s, 'canvas', 0, 4)
    s.arm.rows(3, 4, 'dust')
    pants(s, 'canvas', 7, 10)
    folds(s.leg, 'canvas')
    s.waist.rows(7, 8, 'leather').px('f', 3, 7, 'metal', 0.5).px('f', 4, 7, 'metal', 0.5).rect('r', 1, 8, 3, 11, 'dust').rect('l', 1, 8, 3, 11, 'dust')
    s.leg.rect('f', 1, 4, 3, 7, 'leather')
    boots(s, 'leather', 7)
    s.foot.rect('f', 0, 10, 4, 12, 'metal').rows(7, 8, 'dust')


@armor('deepdelver')
def deepdelver(s):
    s.mat('steel', 0x4F5966, shine=0.5, grit=0.2).mat('rubber', 0x1B1F26, grit=0.15).mat('lapis', 0x2D58C4, shine=0.4, grit=0.15)
    ping = 0x79A8FF
    helm(s, 'steel', 'none')
    s.head.rect('f', 1, 3, 7, 5, 'rubber').rect('f', 3, 5, 5, 8, 'rubber').rect('r', 2, 2, 6, 6, 'rubber').rect('l', 2, 2, 6, 6, 'rubber')
    for x in range(2, 6):
        s.head.glow('f', x, 3, ping)
    s.head.glow('r', 4, 4, ping).glow('l', 3, 4, ping).rows(7, 8, 'lapis')
    s.hat.top('lapis', 0, 2, 2, 6, 6).top('steel', 0.4, 3, 3, 5, 5)
    torso(s, 'steel')
    s.body.rows(8, 12, 'rubber').rect('f', 1, 9, 7, 10, 'steel').rect('b', 1, 9, 7, 10, 'steel')
    s.body.art('f', 1, 1, ['.####.', '#....#', '#.##.#', '#.##.#', '#....#', '.####.'], {'#': ('lapis', 0.2)})
    s.body.glow('f', 3, 3, ping).glow('f', 4, 4, ping).rect('b', 2, 1, 6, 7, 'rubber').glow('b', 3, 3, ping).glow('b', 4, 3, ping)
    sleeves(s, 'steel', 0, 5)
    s.arm.rows(5, 8, 'rubber').rows(8, 12, 'steel').rows(4, 5, 'lapis').glow('r', 1, 9, ping).top('lapis')
    s.waist.rows(7, 9, 'lapis').rows(9, 12, 'steel')
    s.leg.rows(0, 5, 'steel').rows(5, 10, 'rubber').top('steel').rect('f', 0, 6, 4, 9, 'steel')
    plates(s.leg, 'steel', (2,))
    boots(s, 'steel', 6)
    s.foot.rows(6, 7, 'lapis').rows(11, 12, 'rubber')


@armor('tiller')
def tiller(s):
    s.mat('straw', 0xDDBE66, grit=0.3).mat('cloth', 0xB9A07A, grit=0.4).mat('band', 0x8C4A2C, grit=0.25).mat('patch', 0x6E8F4C, grit=0.3).mat('wood', 0x8A6A3C, grit=0.35)
    cap(s, 'straw', 3)
    weave(s.head, 'straw', 0.9)
    s.head.rows(2, 3, 'band')
    s.hat.rows(2, 4, 'straw', 0.3).top('straw', 0.2)
    weave(s.hat, 'straw', 0.9)
    torso(s, 'cloth')
    folds(s.body, 'cloth')
    s.body.cut('f', 3, 0, 5, 2).rect('f', 5, 6, 7, 9, 'patch').rect('b', 1, 3, 3, 5, 'patch').rows(11, 12, 'band')
    sleeves(s, 'cloth', 0, 6)
    folds(s.arm, 'cloth')
    s.arm.rows(5, 6, 'band')
    pants(s, 'band', 7, 8)
    s.waist.rows(7, 8, 'straw')
    s.leg.rect('f', 1, 3, 3, 5, 'patch')
    ragged(s.leg, 8, 'band')
    boots(s, 'wood', 9)
    grain(s.foot, 'wood')


@armor('harvestwarden')
def harvestwarden(s):
    s.mat('cloth', 0x2E6B3B, grit=0.35).mat('gold', 0xE4B43A, shine=0.6, grit=0.15).mat('deep', 0x1C3A25, grit=0.3)
    gem = 0x57F08C
    hood(s, 'cloth')
    folds(s.head, 'cloth')
    s.head.rect('f', 0, 1, 8, 2, 'gold').rect('f', 0, 2, 1, 8, 'gold').rect('f', 7, 2, 8, 8, 'gold').glow('f', 3, 0, gem).glow('f', 4, 0, gem)
    torso(s, 'cloth')
    folds(s.body, 'cloth')
    s.body.art('f', 2, 1, ['.#.#', '#.#.', '.#.#', '#.#.', '..#.', '..#.', '..#.', '..#.'], {'#': ('gold', 0.3)})
    s.body.rows(11, 12, 'gold').rect('b', 3, 0, 5, 11, 'deep').px('f', 1, 3, 'gold').px('f', 1, 6, 'gold').glow('f', 1, 1, gem)
    sleeves(s, 'cloth', 0, 11)
    folds(s.arm, 'cloth')
    s.arm.rows(9, 11, 'gold').top('gold').rows(0, 1, 'gold')
    pants(s, 'deep', 7, 10)
    s.waist.rows(7, 8, 'gold').glow('f', 3, 7, gem).glow('f', 4, 7, gem)
    s.leg.rows(4, 6, 'gold')
    boots(s, 'deep', 6)
    s.foot.rows(6, 7, 'gold').rect('f', 0, 10, 4, 12, 'gold')


@armor('garden_heart_overalls')
def garden_heart_overalls(s):
    s.mat('denim', 0x3B6EA8, grit=0.35).mat('stitch', 0xE9C35C, grit=0.1).mat('heart', 0xE2455C, grit=0.1).mat('leaf', 0x61B04C, grit=0.2)
    s.waist.rows(5, 12, 'denim').rect('f', 1, 2, 7, 5, 'denim').rect('b', 1, 3, 7, 5, 'denim')
    s.waist.rect('f', 1, 0, 2, 2, 'denim').rect('f', 6, 0, 7, 2, 'denim').rect('b', 1, 0, 2, 3, 'denim').rect('b', 6, 0, 7, 3, 'denim')
    s.waist.px('f', 1, 2, 'stitch').px('f', 6, 2, 'stitch').rows(5, 6, 'stitch', 0, 'rl')
    s.waist.art('f', 2, 3, ['#.#.', '###.', '.#.o'], {'#': 'heart', 'o': 'leaf'})
    s.waist.rect('f', 2, 8, 6, 9, 'stitch').rect('b', 1, 8, 3, 11, 'denim', -0.6).rect('b', 5, 8, 7, 11, 'denim', -0.6)
    s.leg.rows(0, 12, 'denim').top('denim')
    folds(s.leg, 'denim')
    s.leg.rows(10, 11, 'stitch').rect('f', 1, 4, 3, 7, 'leaf').px('f', 1, 5, 'heart').px('r', 1, 2, 'stitch').px('r', 2, 2, 'stitch')


@armor('angler')
def angler(s):
    s.mat('oilskin', 0x3A6E8F, shine=0.3, grit=0.25).mat('yellow', 0xE9C63C, shine=0.2, grit=0.2).mat('rubber', 0x223E50, grit=0.2)
    cap(s, 'yellow', 3)
    s.hat.rows(2, 4, 'yellow', 0.2).rect('b', 0, 4, 8, 6, 'yellow').top('yellow', 0.1)
    s.head.rows(2, 3, 'oilskin')
    torso(s, 'oilskin')
    folds(s.body, 'oilskin', 0.7)
    s.body.rows(0, 1, 'yellow').rect('f', 3, 1, 5, 12, 'rubber', 0.6)
    for y in (2, 5, 8):
        s.body.px('f', 3, y, 'yellow', 0.6)
    s.body.rows(11, 12, 'yellow')
    sleeves(s, 'oilskin', 0, 8)
    s.arm.rows(7, 8, 'yellow').top('oilskin')
    s.waist.rows(7, 12, 'rubber').rect('f', 1, 3, 7, 7, 'rubber').rect('b', 1, 4, 7, 7, 'rubber')
    s.waist.rect('f', 1, 0, 2, 3, 'yellow').rect('f', 6, 0, 7, 3, 'yellow').rect('b', 1, 0, 2, 4, 'yellow').rect('b', 6, 0, 7, 4, 'yellow').px('f', 3, 4, 'yellow').px('f', 4, 4, 'yellow')
    s.leg.rows(0, 12, 'rubber').top('rubber')
    folds(s.leg, 'rubber', 0.6)
    boots(s, 'yellow', 7)
    s.foot.rows(11, 12, 'rubber').rows(7, 8, 'oilskin')


@armor('tideborn')
def tideborn(s):
    s.mat('scale', 0x1F8090, shine=0.5, grit=0.2).mat('deep', 0x0E3A47, grit=0.2).mat('fin', 0x62DCEC, shine=0.5, grit=0.15).mat('pearl', 0xEAF6F2, shine=0.7, grit=0.05)
    helm(s, 'scale', 'tee')
    scales(s.head, 'scale')
    s.head.rows(7, 8, 'deep', 0, 'rlb').px('f', 0, 3, 'pearl').px('f', 7, 3, 'pearl')
    s.hat.top('fin', 0, 3, 0, 5, 8).rect('b', 3, 0, 5, 6, 'fin').rect('r', 3, 2, 5, 5, 'fin').rect('l', 3, 2, 5, 5, 'fin')
    torso(s, 'scale')
    scales(s.body, 'scale')
    s.body.rows(0, 1, 'pearl').rows(10, 12, 'deep').rect('f', 3, 1, 5, 3, 'fin').rect('b', 3, 1, 5, 9, 'fin')
    sleeves(s, 'scale', 0, 5)
    scales(s.arm, 'scale')
    s.arm.rows(4, 5, 'fin').rows(8, 12, 'deep').rect('r', 1, 8, 3, 12, 'fin').top('fin')
    s.waist.rows(7, 12, 'scale').rows(7, 8, 'pearl')
    s.leg.rows(0, 10, 'scale').top('scale').rect('r', 1, 2, 3, 8, 'fin')
    scales(s.waist, 'scale')
    scales(s.leg, 'scale')
    boots(s, 'deep', 7)
    s.foot.rows(10, 12, 'fin').rows(7, 8, 'scale')
    ragged(s.foot, 9, 'fin')


@armor('canopy')
def canopy(s):
    s.mat('cloth', 0x4C7A2C, grit=0.4).mat('leaf', 0x7FB347, grit=0.35).mat('bark', 0x5A4026, grit=0.35).mat('shade', 0x2B4A1E, grit=0.3)
    gem = 0x5BEA92
    hood(s, 'cloth')
    folds(s.head, 'cloth')
    s.head.rect('f', 1, 1, 7, 2, 'leaf')
    ragged(s.head, 7, 'leaf', 'rlb')
    s.hat.top('leaf', 0.2, 1, 1, 4, 4).top('leaf', -0.2, 4, 3, 7, 7).px('f', 0, 1, 'leaf').px('f', 7, 1, 'leaf')
    torso(s, 'cloth')
    folds(s.body, 'cloth')
    s.body.rect('f', 0, 0, 8, 2, 'shade').glow('f', 3, 1, gem).glow('f', 4, 1, gem).rect('f', 1, 3, 2, 12, 'bark').rect('f', 6, 3, 7, 12, 'bark')
    s.body.art('b', 0, 0, ['########', '.######.', '.##..##.', '..#..#..', '.##..##.', '..#..#..', '.#....#.'], {'#': ('leaf', 0.2)})
    sleeves(s, 'cloth', 0, 5)
    ragged(s.arm, 5, 'leaf')
    s.arm.rows(8, 12, 'bark').top('leaf')
    grain(s.arm, 'bark')
    pants(s, 'shade', 7, 10)
    s.waist.rows(7, 8, 'bark').glow('f', 4, 7, gem)
    ragged(s.waist, 9, 'leaf')
    s.leg.rows(4, 5, 'leaf')
    boots(s, 'bark', 6)
    grain(s.foot, 'bark')
    s.foot.rows(6, 7, 'leaf')


@armor('gravecaller')
def gravecaller(s):
    s.mat('iron', 0x4E565C, shine=0.3, grit=0.3).mat('rust', 0x7C4A2C, grit=0.4).mat('bone', 0xCEC7AC, grit=0.2, depth=0.8).mat('pit', 0x14181A, grit=0.1)
    rot = 0x93E64C
    helm(s, 'iron', 'tee')
    mottled(s.head, 'iron', 0.6)
    s.head.rect('f', 0, 5, 3, 8, 'bone').rect('f', 5, 5, 8, 8, 'bone').rows(0, 1, 'rust').glow('r', 5, 3, rot).glow('l', 2, 3, rot)
    s.hat.top('rust', 0, 3, 0, 5, 8)
    torso(s, 'iron')
    mottled(s.body, 'iron', 0.6)
    s.body.rect('f', 1, 2, 7, 9, 'pit')
    for y in (2, 4, 6, 8):
        s.body.rect('f', 1, y, 7, y + 1, 'bone')
    s.body.rect('f', 3, 1, 5, 10, 'bone', 0.3).glow('f', 3, 5, rot).glow('f', 4, 5, rot).glow('f', 3, 3, rot)
    s.body.rect('b', 2, 2, 6, 8, 'rust').rect('b', 3, 3, 5, 7, 'pit').glow('b', 3, 5, rot).glow('b', 4, 4, rot)
    sleeves(s, 'iron', 0, 5)
    s.arm.rows(4, 5, 'rust').rows(8, 12, 'iron').rect('r', 1, 8, 3, 11, 'bone').top('rust')
    s.waist.rows(7, 8, 'rust').rows(8, 12, 'iron')
    s.leg.rows(0, 10, 'iron').top('iron').rows(4, 6, 'rust').rect('f', 1, 6, 3, 10, 'bone')
    mottled(s.leg, 'iron', 0.6)
    boots(s, 'iron', 6)
    s.foot.rows(6, 7, 'rust').rows(11, 12, 'pit').glow('f', 1, 9, rot)


@armor('broodsilk')
def broodsilk(s):
    s.mat('silk', 0x3F2C55, grit=0.3).mat('web', 0xB4A0D2, grit=0.2).mat('fang', 0xEAE3D0, grit=0.1).mat('night', 0x1F1530, grit=0.2)
    eye = 0xFF3A3A
    hood(s, 'silk')
    folds(s.head, 'silk')
    for face, x, y in (('f', 1, 1), ('f', 3, 0), ('f', 4, 0), ('f', 6, 1), ('r', 6, 2), ('r', 7, 4), ('l', 1, 2), ('l', 0, 4)):
        s.head.glow(face, x, y, eye)
    s.head.px('f', 2, 7, 'fang').px('f', 5, 7, 'fang')
    torso(s, 'silk')
    for n in range(12):
        s.body.rect('f', 0, n, 8, n + 1, 'web' if n % 4 == 1 else 'silk', 0.2 if n % 4 == 1 else -0.2 * (n % 2))
    s.body.art('b', 0, 1, ['#..##..#', '.#.##.#.', '..####..', '########', '..####..', '.#.##.#.', '#..##..#'], {'#': ('web', 0.1)})
    s.body.glow('f', 3, 4, eye).glow('f', 4, 4, eye)
    sleeves(s, 'silk', 0, 12)
    for y in (1, 4, 7, 10):
        s.arm.rows(y, y + 1, 'web')
    pants(s, 'night', 7, 10)
    s.waist.rows(7, 8, 'web')
    s.leg.rows(3, 4, 'web').rows(6, 7, 'silk').px('r', 1, 5, 'web').px('r', 2, 4, 'web')
    boots(s, 'silk', 9)
    s.foot.rows(9, 10, 'web').px('f', 1, 11, 'fang').px('f', 2, 11, 'fang')


@armor('ossuary')
def ossuary(s):
    s.mat('bone', 0xE9E3D1, grit=0.25, depth=0.85).mat('cloth', 0x2A2530, grit=0.25).mat('pit', 0x0E0C12, grit=0.05).mat('blood', 0x9B2A2A, grit=0.2)
    helm(s, 'bone', 'none')
    s.head.art('f', 0, 2, ['.##..##.', '.##..##.', '...##...', '........', '#.#.#.#.'], {'#': 'pit'}).rows(7, 8, 'cloth', 0, 'rlb').rect('f', 0, 7, 8, 8, 'cloth')
    cracks(s.head, 'bone', 3)
    s.hat.top('bone', 0.3, 3, 1, 5, 7)
    torso(s, 'cloth')
    for y in (1, 3, 5, 7):
        s.body.rows(y, y + 1, 'bone')
    s.body.rect('f', 3, 0, 5, 9, 'bone', 0.4).rect('b', 3, 0, 5, 12, 'bone', 0.4).rows(10, 12, 'cloth').rect('f', 2, 10, 6, 11, 'blood')
    for y in range(0, 12, 2):
        s.body.px('b', 3, y, 'pit').px('b', 4, y, 'pit')
    sleeves(s, 'bone', 0, 4)
    s.arm.art('r', 0, 1, ['#..#', '#..#', '.##.'], {'#': 'pit'}).rows(4, 12, 'cloth').rect('r', 1, 5, 3, 11, 'bone').rows(8, 9, 'blood').top('bone')
    s.waist.rows(7, 12, 'cloth').rows(7, 8, 'blood')
    for x in range(0, 8, 2):
        s.waist.rect('f', x, 8, x + 1, 12, 'bone').rect('b', x, 8, x + 1, 12, 'bone')
    s.leg.rows(0, 10, 'cloth').top('cloth').rect('f', 1, 0, 3, 9, 'bone').rect('r', 1, 1, 3, 8, 'bone').rows(4, 5, 'blood')
    boots(s, 'cloth', 7)
    s.foot.rect('f', 0, 9, 4, 12, 'bone').rect('r', 2, 9, 4, 12, 'bone').px('f', 1, 9, 'pit').px('f', 2, 9, 'pit')


@armor('bogmantle')
def bogmantle(s):
    s.mat('slime', 0x4F7F3A, shine=0.3, grit=0.25).mat('ooze', 0x93E35C, shine=0.4, grit=0.2).mat('murk', 0x26391F, grit=0.25)
    bubble = 0xD2FF9A
    hood(s, 'slime')
    s.head.rect('f', 1, 1, 7, 2, 'ooze').px('f', 1, 2, 'ooze').px('f', 1, 3, 'ooze').px('f', 6, 2, 'ooze').px('b', 4, 3, 'ooze').px('b', 4, 4, 'ooze')
    s.head.top('ooze', 0, 2, 2, 6, 6).glow('r', 3, 2, bubble).glow('l', 5, 4, bubble)
    torso(s, 'slime')
    folds(s.body, 'slime')
    s.body.rows(0, 2, 'ooze')
    for face, x, length in (('f', 0, 5), ('f', 2, 3), ('f', 5, 6), ('f', 7, 4), ('b', 1, 6), ('b', 3, 3), ('b', 6, 5), ('r', 1, 4), ('l', 2, 5)):
        s.body.rect(face, x, 2, x + 1, 2 + length, 'ooze')
    s.body.rows(11, 12, 'murk').glow('f', 3, 6, bubble).glow('f', 6, 9, bubble).glow('b', 4, 8, bubble)
    sleeves(s, 'slime', 0, 11)
    s.arm.rows(0, 2, 'ooze').rect('r', 1, 2, 2, 7, 'ooze').rect('f', 2, 2, 3, 5, 'ooze').rows(10, 11, 'murk').top('ooze')
    ragged(s.arm, 11, 'ooze')
    pants(s, 'murk', 7, 10)
    s.waist.rows(7, 8, 'ooze')
    s.leg.rows(4, 6, 'slime').rect('f', 1, 6, 2, 9, 'ooze')
    boots(s, 'slime', 6)
    s.foot.rows(6, 7, 'ooze').rect('f', 1, 7, 2, 10, 'ooze').rows(11, 12, 'murk').glow('r', 2, 9, bubble)


@armor('nullweave')
def nullweave(s):
    s.mat('void', 0x1D0F31, grit=0.2).mat('weave', 0x3D2163, grit=0.25).mat('rim', 0x6B3FA0, shine=0.3, grit=0.15)
    star, dust = 0xE57CFF, 0x9C6BFF
    helm(s, 'void', 'none')
    weave(s.head, 'void', 0.5)
    s.head.rect('f', 0, 2, 8, 6, 'weave').glow('f', 1, 3, star).glow('f', 2, 3, star).glow('f', 5, 3, star).glow('f', 6, 3, star)
    s.head.rows(7, 8, 'rim', 0, 'rlb')
    sprinkle(s.head, (dust, star), 4, 'void', 'rlb')
    torso(s, 'void')
    weave(s.body, 'void', 0.5)
    s.body.rect('f', 3, 0, 5, 12, 'weave').rows(0, 1, 'rim').rows(11, 12, 'rim')
    sprinkle(s.body, (dust, star, dust), 10, 'void')
    sleeves(s, 'void', 0, 12)
    weave(s.arm, 'void', 0.5)
    s.arm.rows(10, 12, 'weave').rows(11, 12, 'rim').top('rim')
    sprinkle(s.arm, (dust, star), 5, 'void')
    pants(s, 'void', 7, 11)
    weave(s.leg, 'void', 0.5)
    s.waist.rows(7, 8, 'rim')
    ragged(s.leg, 11, 'weave')
    sprinkle(s.leg, (dust, star), 5, 'void')
    sprinkle(s.waist, (dust,), 3, 'void')
    boots(s, 'weave', 8)
    s.foot.rows(8, 9, 'rim').glow('f', 1, 10, star).glow('r', 2, 10, dust)


@armor('warplate')
def warplate(s):
    s.mat('gold', 0xDFA72C, shine=0.6, grit=0.2).mat('black', 0x2C282F, shine=0.3, grit=0.15).mat('red', 0xAA271E, grit=0.3).mat('tusk', 0xECE1C4, grit=0.1)
    helm(s, 'gold', 'tee')
    plates(s.head, 'gold', (2,))
    s.head.rect('f', 3, 5, 5, 8, 'black').rows(7, 8, 'black', 0, 'rlb').px('f', 1, 6, 'tusk').px('f', 1, 7, 'tusk').px('f', 6, 6, 'tusk').px('f', 6, 7, 'tusk')
    s.hat.top('red', 0, 3, 0, 5, 8).rect('b', 3, 0, 5, 7, 'red').rect('f', 0, 5, 2, 8, 'tusk').rect('f', 6, 5, 8, 8, 'tusk')
    torso(s, 'gold')
    plates(s.body, 'gold', (3, 7))
    s.body.rect('f', 3, 0, 5, 12, 'red').rows(0, 1, 'black').rows(11, 12, 'black').rect('b', 2, 2, 6, 6, 'black').px('f', 3, 3, 'gold', 1).px('f', 4, 3, 'gold', 1)
    folds(s.body, 'red', 0.6)
    sleeves(s, 'gold', 0, 6)
    plates(s.arm, 'gold', (2, 4))
    s.arm.rows(5, 6, 'black').rows(8, 12, 'black').rows(9, 11, 'gold').top('black').px('r', 1, 0, 'tusk').px('r', 2, 0, 'tusk')
    s.waist.rows(7, 8, 'black').rows(8, 12, 'gold').rect('f', 3, 8, 5, 12, 'red')
    s.leg.rows(0, 10, 'black').top('gold').rows(0, 4, 'gold').rows(5, 7, 'gold')
    plates(s.leg, 'gold', (2,))
    boots(s, 'gold', 6)
    plates(s.foot, 'gold', (8,))
    s.foot.rows(6, 7, 'black').rows(11, 12, 'black')


@armor('echoplate')
def echoplate(s):
    s.mat('plate', 0x12343B, shine=0.3, grit=0.2).mat('deep', 0x07181C, grit=0.15).mat('horn', 0xD9D3B6, grit=0.2)
    vein, soul = 0x2BE4EE, 0x0E8C9C
    helm(s, 'plate', 'none')
    s.head.rect('f', 1, 3, 7, 6, 'deep').rect('f', 2, 6, 6, 8, 'deep', -0.3)
    for x in (2, 3, 4, 5):
        s.head.glow('f', x, 7, soul)
    s.head.glow('r', 3, 2, vein).glow('r', 4, 3, vein).glow('r', 4, 4, soul).glow('l', 4, 2, vein).glow('l', 3, 3, vein).glow('l', 3, 4, soul)
    s.hat.rect('r', 2, 0, 5, 3, 'horn').rect('l', 3, 0, 6, 3, 'horn').top('horn', 0, 0, 2, 1, 5).top('horn', 0, 7, 2, 8, 5)
    s.hat.px('r', 3, 3, 'horn', -0.5).px('l', 4, 3, 'horn', -0.5)
    torso(s, 'plate')
    plates(s.body, 'plate', (9,))
    s.body.rect('f', 2, 3, 6, 8, 'deep')
    for y in (3, 5, 7):
        s.body.rect('f', 2, y, 6, y + 1, 'plate', 0.5)
    for y in (4, 6):
        s.body.glow('f', 3, y, vein).glow('f', 4, y, vein).glow('f', 2, y, soul).glow('f', 5, y, soul)
    sprinkle(s.body, (vein, soul), 7, 'plate', 'rlb')
    sleeves(s, 'plate', 0, 6)
    s.arm.rows(6, 8, 'deep').rows(8, 12, 'plate').rows(5, 6, 'deep')
    sprinkle(s.arm, (vein, soul), 4, 'plate')
    s.waist.rows(7, 12, 'plate').rows(7, 8, 'deep')
    s.leg.rows(0, 10, 'plate').top('plate').rows(4, 5, 'deep')
    plates(s.leg, 'plate', (7,))
    sprinkle(s.leg, (vein, soul), 4, 'plate')
    sprinkle(s.waist, (vein,), 3, 'plate')
    boots(s, 'plate', 5)
    s.foot.rows(5, 6, 'deep').rows(11, 12, 'deep')
    sprinkle(s.foot, (vein, soul), 3, 'plate')


@armor('colossus')
def colossus(s):
    s.mat('stone', 0x82868C, grit=0.45).mat('dark', 0x494C52, grit=0.3).mat('moss', 0x5F8238, grit=0.4)
    heart, ember = 0xFFB347, 0xFF7A1F
    helm(s, 'stone', 'none')
    mottled(s.head, 'stone')
    cracks(s.head, 'stone', 3)
    s.head.rect('f', 1, 3, 7, 5, 'dark')
    for x in (1, 2, 5, 6):
        s.head.glow('f', x, 4, heart)
    s.head.rows(7, 8, 'dark').top('moss', 0, 0, 0, 3, 3).top('moss', 0, 5, 4, 8, 8)
    s.hat.top('stone', 0.4, 0, 0, 2, 2).top('stone', 0.4, 6, 0, 8, 2).top('stone', 0.4, 0, 6, 2, 8).top('stone', 0.4, 6, 6, 8, 8)
    torso(s, 'stone')
    mottled(s.body, 'stone')
    plates(s.body, 'stone', (4, 8))
    s.body.art('f', 2, 2, ['.o..', '.#o.', '..#.', '.##.', '.o..', '..o.'], {'#': heart, 'o': ember})
    s.body.rect('b', 0, 0, 8, 2, 'moss').rows(11, 12, 'dark')
    cracks(s.body, 'stone', 4, 'rlb')
    sleeves(s, 'stone', 0, 6)
    mottled(s.arm, 'stone')
    s.arm.top('moss').rows(5, 6, 'dark').rows(8, 12, 'stone').rows(11, 12, 'dark').glow('r', 2, 3, ember)
    s.waist.rows(7, 12, 'stone').rows(7, 8, 'dark')
    s.leg.rows(0, 10, 'stone').top('stone')
    ribbed(s.leg, 'stone', 0.8)
    s.leg.rows(0, 1, 'dark').rows(9, 10, 'dark').glow('f', 1, 5, ember)
    boots(s, 'dark', 6)
    s.foot.rows(6, 8, 'stone').rows(11, 12, 'stone', 0.5)
    mottled(s.foot, 'stone')


@armor('cinderscale')
def cinderscale(s):
    s.mat('scale', 0x3A1716, shine=0.2, grit=0.2).mat('char', 0x150A0B, grit=0.1).mat('rust', 0x8F2414, grit=0.25).mat('horn', 0x241516, shine=0.4, grit=0.1)
    ember, flame = 0xFF6A1F, 0xFFC247
    helm(s, 'scale', 'none')
    scales(s.head, 'scale', 1.1)
    s.head.rect('f', 1, 3, 7, 5, 'char').rect('f', 3, 5, 5, 8, 'rust')
    for x in (1, 2, 5, 6):
        s.head.glow('f', x, 3, ember if x in (1, 6) else flame)
    s.hat.rect('r', 1, 0, 3, 4, 'horn').rect('l', 5, 0, 7, 4, 'horn').rect('r', 3, 1, 5, 3, 'horn', -0.4).rect('l', 3, 1, 5, 3, 'horn', -0.4)
    s.hat.top('horn', 0, 0, 5, 2, 8).top('horn', 0, 6, 5, 8, 8).top('rust', 0.2, 3, 0, 5, 8)
    torso(s, 'scale')
    scales(s.body, 'scale', 1.1)
    s.body.rect('f', 2, 2, 6, 9, 'rust')
    plates(s.body, 'rust', (4, 6, 8), 'f')
    s.body.glow('f', 3, 3, flame).glow('f', 4, 3, flame).glow('f', 3, 5, ember).glow('f', 4, 5, ember).glow('f', 3, 7, ember).glow('f', 4, 7, ember)
    sprinkle(s.body, (ember, flame, ember), 9, 'scale', 'rlb')
    sleeves(s, 'scale', 0, 5)
    scales(s.arm, 'scale', 1.1)
    s.arm.rows(5, 8, 'char').rows(8, 12, 'scale').rows(11, 12, 'rust').top('rust')
    sprinkle(s.arm, (ember, flame), 4, 'scale')
    s.waist.rows(7, 12, 'scale').rows(7, 8, 'rust')
    s.leg.rows(0, 10, 'scale').top('scale').rows(5, 6, 'rust')
    scales(s.waist, 'scale', 1.1)
    scales(s.leg, 'scale', 1.1)
    sprinkle(s.leg, (ember, flame), 5, 'scale')
    boots(s, 'scale', 6)
    scales(s.foot, 'scale', 1.1)
    s.foot.rows(6, 7, 'rust').rect('f', 0, 11, 4, 12, 'horn').rect('f', 0, 10, 1, 11, 'horn').rect('f', 3, 10, 4, 11, 'horn')
    sprinkle(s.foot, (ember,), 2, 'scale')


@armor('stormwing')
def stormwing(s):
    s.mat('scale', 0xB9E2F0, shine=0.5, grit=0.2).mat('storm', 0x46627F, grit=0.2).mat('amethyst', 0x8E5FD8, shine=0.4, grit=0.15)
    bolt, white = 0xC9A6FF, 0xFFFFFF
    helm(s, 'scale', 'none')
    scales(s.head, 'scale', 0.9)
    s.head.rect('f', 1, 3, 7, 5, 'storm', -1).rect('f', 3, 5, 5, 8, 'storm')
    for x in (1, 2, 5, 6):
        s.head.glow('f', x, 3, bolt if x in (1, 6) else white)
    s.hat.top('amethyst', 0, 3, 0, 5, 8).rect('b', 3, 0, 5, 5, 'amethyst').rect('r', 0, 1, 3, 3, 'scale', 0.5).rect('l', 5, 1, 8, 3, 'scale', 0.5)
    torso(s, 'scale')
    scales(s.body, 'scale', 0.9)
    s.body.rows(8, 12, 'storm').rect('f', 2, 8, 6, 10, 'scale')
    s.body.art('f', 2, 1, ['..##', '.##.', '####', '.##.', '##..', '#...'], {'#': bolt})
    s.body.art('b', 0, 1, ['#......#', '##....##', '###..###', '.##..##.', '..#..#..'], {'#': ('amethyst', 0.3)})
    sleeves(s, 'scale', 0, 5)
    scales(s.arm, 'scale', 0.9)
    s.arm.rows(5, 8, 'storm').rows(8, 12, 'scale').rows(11, 12, 'amethyst').top('amethyst').glow('r', 1, 9, bolt).glow('r', 2, 10, white)
    s.waist.rows(7, 12, 'scale').rows(7, 8, 'amethyst')
    s.leg.rows(0, 10, 'storm').top('scale').rows(0, 4, 'scale').rows(6, 8, 'scale')
    scales(s.waist, 'scale', 0.9)
    scales(s.leg, 'scale', 0.9)
    s.leg.glow('r', 1, 5, bolt).glow('r', 2, 4, bolt)
    boots(s, 'scale', 6)
    scales(s.foot, 'scale', 0.9)
    s.foot.rows(6, 7, 'amethyst').rows(11, 12, 'storm').glow('f', 1, 9, bolt).glow('f', 2, 8, white)


@armor('hermes_shoes')
def hermes_shoes(s):
    s.mat('white', 0xF4EFE0, grit=0.15).mat('gold', 0xE8B93A, shine=0.6, grit=0.1).mat('feather', 0xFFFFFF, grit=0.1, depth=0.6)
    s.foot.rows(9, 12, 'white').under('gold').rows(8, 9, 'gold').rows(11, 12, 'gold').rows(6, 7, 'gold', 0, 'rfb')
    s.foot.px('f', 1, 7, 'gold').px('f', 2, 7, 'gold')
    s.foot.art('r', 0, 1, ['#...', '##..', '###.', '####', '.###'], {'#': 'feather'})
    s.foot.px('r', 0, 2, 'gold').px('r', 1, 3, 'gold').px('r', 2, 4, 'gold').px('b', 3, 3, 'feather').px('b', 3, 4, 'feather').px('b', 2, 4, 'feather').px('b', 3, 5, 'feather')
