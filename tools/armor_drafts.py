"""Finished sets with no item yet. Move one into your own armor_<batch>.py to use it. Nothing here is painted
unless armor.py is run with --drafts.
"""

from armor import armor, boots, cap, cracks, folds, grain, helm, hood, mottled, pants, plates, ragged, ribbed, scales, sleeves, speckle, sprinkle, stencil, torso, weave  # noqa: F401


@armor('bonework')
def bonework(s):
    s.mat('bone', 0xE4DCC2, grit=0.3, depth=0.8).mat('cord', 0x5B4631, grit=0.4).mat('pit', 0x8F856C, grit=0.2)
    cap(s, 'bone', 3)
    s.head.rect('r', 5, 3, 8, 6, 'bone').rect('l', 0, 3, 3, 6, 'bone').rect('f', 0, 3, 1, 6, 'bone').rect('f', 7, 3, 8, 6, 'bone')
    s.head.rect('f', 3, 3, 5, 5, 'bone', 0.3).px('f', 2, 2, 'pit', -1).px('f', 5, 2, 'pit', -1).rows(7, 8, 'cord', 0, 'rlb')
    s.head.top('pit', -0.5, 3, 1, 5, 7)
    cracks(s.head, 'bone', 2)
    for y in (1, 3, 5, 7):
        s.body.rows(y, y + 1, 'bone')
        s.body.cut('f', 3, y, 5, y + 1) if y == 7 else None
    s.body.rect('f', 3, 0, 5, 7, 'bone', 0.4).rect('b', 3, 0, 5, 12, 'bone', 0.4).top('bone')
    for y in (2, 4, 6):
        s.body.px('r', 1, y, 'cord').px('l', 2, y, 'cord').px('b', 1, y, 'cord').px('b', 6, y, 'cord')
    for y in range(0, 12, 2):
        s.body.px('b', 3, y, 'pit', -0.8).px('b', 4, y, 'pit', -0.8)
    s.arm.rows(0, 3, 'bone').top('bone').rect('r', 1, 4, 3, 11, 'bone').rows(5, 6, 'cord').rows(9, 10, 'cord')
    s.arm.px('r', 1, 1, 'pit', -1).px('r', 2, 1, 'pit', -1)
    s.waist.rows(7, 8, 'cord')
    for x in range(8):
        s.waist.rect('f', x, 8, x + 1, 11 if x % 2 else 12, 'bone', 0.2 if x % 2 else -0.1)
        s.waist.rect('b', x, 8, x + 1, 11 if x % 2 else 12, 'bone', 0.2 if x % 2 else -0.1)
    s.leg.rect('f', 1, 0, 3, 9, 'bone').rect('r', 1, 1, 3, 8, 'bone').rows(2, 3, 'cord').rows(7, 8, 'cord')
    s.foot.rows(8, 12, 'cord').under('cord').rect('f', 0, 10, 4, 12, 'bone').rect('r', 2, 10, 4, 12, 'bone').rows(7, 8, 'bone', 0, 'f')
    weave(s.foot, 'cord', 0.8)


@armor('gourd')
def gourd(s):
    s.mat('rind', 0xE2861A, grit=0.25).mat('stem', 0x5F8A2B, grit=0.35).mat('hollow', 0x3A1A06, grit=0.1)
    fire = 0xFFD54A
    helm(s, 'rind', 'none')
    ribbed(s.head, 'rind', 0.9)
    face = ['.#....#.', '##....##', '........', '#.#..#.#', '########', '.#.##.#.']
    s.head.art('f', 0, 1, face, {'#': 'hollow'})
    for x, y in ((0, 2), (7, 2), (1, 5), (3, 5), (4, 5), (6, 5)):
        s.head.glow('f', x, y, fire)
    s.head.top('stem', 0, 3, 3, 5, 5)
    s.hat.top('stem', 0.5, 3, 3, 5, 5).px('f', 3, 0, 'stem').px('b', 4, 0, 'stem').px('r', 3, 0, 'stem')
    torso(s, 'rind')
    ribbed(s.body, 'rind', 0.9)
    for n in range(7):
        s.body.px('f', 7 - n, 1 + n, 'stem', 0.2).px('b', n, 2 + n, 'stem', 0.2)
    s.body.rect('f', 0, 7, 2, 9, 'stem', 0.6).px('f', 1, 6, 'stem', 0.8)
    sleeves(s, 'rind', 0, 4)
    ribbed(s.arm, 'rind', 0.9)
    s.arm.rows(4, 5, 'stem')
    s.waist.rows(7, 8, 'stem').rows(8, 11, 'rind')
    ragged(s.waist, 11, 'rind')
    s.leg.rows(0, 10, 'stem').top('stem').rows(4, 7, 'rind')
    folds(s.leg, 'stem', 0.8)
    ribbed(s.leg, 'rind', 0.9)
    boots(s, 'rind', 7)
    s.foot.rows(6, 7, 'stem')
    ribbed(s.foot, 'rind', 0.9)


@armor('barkhide')
def barkhide(s):
    s.mat('bark', 0x6C4A2A, grit=0.4).mat('wood', 0xBA8E58, grit=0.3).mat('moss', 0x5E8F3A, grit=0.4).mat('cord', 0x3F2E1C, grit=0.3)
    cap(s, 'bark', 4)
    grain(s.head, 'bark', 1.2)
    s.head.rows(3, 4, 'wood').top('wood', 0, 2, 2, 6, 6).top('bark', -0.6, 3, 3, 5, 5)
    s.hat.top('moss', 0, 0, 0, 3, 2).px('b', 2, 1, 'moss').px('r', 5, 0, 'moss')
    torso(s, 'bark')
    grain(s.body, 'bark', 1.2)
    s.body.cut('f', 3, 0, 5, 2).rect('f', 3, 2, 5, 12, 'cord', -0.3).rows(11, 12, 'wood').rect('b', 0, 0, 3, 2, 'moss').rect('b', 5, 3, 7, 5, 'moss')
    for y in (3, 6, 9):
        s.body.px('f', 3, y, 'wood').px('f', 4, y, 'wood')
    s.arm.rows(0, 3, 'bark').top('moss')
    grain(s.arm, 'bark', 1.2)
    s.arm.rows(2, 3, 'wood')
    s.waist.rows(7, 8, 'cord')
    s.leg.rect('f', 0, 0, 4, 10, 'bark').rect('r', 0, 0, 4, 10, 'bark').top('bark')
    grain(s.leg, 'bark', 1.2)
    s.leg.rows(9, 10, 'wood', 0, 'fr').rows(4, 5, 'cord', 0, 'lb').rows(1, 2, 'cord', 0, 'lb')
    boots(s, 'wood', 9)
    grain(s.foot, 'wood')
    s.foot.rows(8, 9, 'cord', 0, 'rf')


@armor('reedweave')
def reedweave(s):
    s.mat('reed', 0xCDB862, grit=0.3).mat('green', 0x8CA648, grit=0.3).mat('cord', 0x7B5B2F, grit=0.3)
    cap(s, 'reed', 2)
    weave(s.head, 'reed')
    s.hat.rows(1, 3, 'reed', 0.2).top('reed', 0.3).top('green', 0.2, 3, 3, 5, 5)
    weave(s.hat, 'reed')
    s.hat.rows(2, 3, 'green')
    torso(s, 'reed')
    weave(s.body, 'reed')
    s.body.cut('f', 3, 0, 5, 2).rows(0, 1, 'green').rows(11, 12, 'green').rect('f', 2, 1, 3, 3, 'green').rect('f', 5, 1, 6, 3, 'green')
    sleeves(s, 'reed', 0, 4)
    weave(s.arm, 'reed')
    s.arm.rows(3, 4, 'green')
    s.waist.rows(7, 8, 'cord').rows(8, 12, 'reed')
    s.leg.rows(0, 4, 'reed').top('reed')
    ribbed(s.waist, 'reed', 1.1)
    ribbed(s.leg, 'reed', 1.1)
    ragged(s.leg, 4, 'green')
    s.foot.rows(11, 12, 'reed').under('reed').rows(8, 9, 'cord', 0, 'rf').rows(10, 11, 'cord', 0, 'f').rows(6, 7, 'green')


@armor('rawhide')
def rawhide(s):
    s.mat('hide', 0x9B6C44, grit=0.4).mat('fur', 0xDBC7A2, grit=0.5).mat('stitch', 0x3B2818, grit=0.1).mat('patch', 0xB98758, grit=0.35)
    hood(s, 'hide')
    mottled(s.head, 'hide')
    s.head.rect('f', 0, 1, 8, 2, 'fur').rect('f', 0, 2, 1, 8, 'fur').rect('f', 7, 2, 8, 8, 'fur')
    for y in (1, 3, 5):
        s.head.px('b', 4, y, 'stitch')
    torso(s, 'hide')
    mottled(s.body, 'hide')
    s.body.rows(0, 2, 'fur').rect('f', 1, 5, 3, 8, 'patch').rect('b', 4, 4, 7, 7, 'patch')
    for y in range(2, 12, 2):
        s.body.px('f', 4, y, 'stitch')
    for x, y in ((0, 5), (3, 6), (1, 8), (2, 4)):
        s.body.px('f', x, y, 'stitch')
    for x, y in ((4, 3), (7, 5), (5, 7), (3, 6)):
        s.body.px('b', x, y, 'stitch')
    sleeves(s, 'hide', 0, 10)
    mottled(s.arm, 'hide')
    s.arm.rows(9, 10, 'fur').rect('r', 1, 4, 3, 7, 'patch').px('r', 0, 5, 'stitch').px('r', 3, 5, 'stitch').top('fur')
    pants(s, 'hide', 7, 10)
    mottled(s.leg, 'hide')
    s.waist.rows(7, 8, 'stitch').rows(8, 9, 'fur')
    s.leg.rect('f', 1, 4, 3, 7, 'patch').px('f', 0, 5, 'stitch').px('f', 3, 5, 'stitch')
    boots(s, 'hide', 4)
    s.foot.rows(4, 6, 'fur').rows(11, 12, 'stitch').px('f', 1, 8, 'stitch').px('f', 2, 9, 'stitch')


@armor('kilnware')
def kilnware(s):
    s.mat('clay', 0xB7613A, grit=0.3).mat('glaze', 0xE3A86B, shine=0.4, grit=0.15).mat('cord', 0x3C2B22, grit=0.3)
    helm(s, 'clay', 'slit')
    cracks(s.head, 'clay', 4)
    s.head.rows(0, 1, 'glaze').rows(7, 8, 'glaze').top('glaze', 0, 2, 2, 6, 6)
    s.hat.rect('r', 3, 3, 5, 6, 'clay').rect('l', 3, 3, 5, 6, 'clay').px('r', 4, 4, 'cord').px('l', 3, 4, 'cord')
    s.body.rect('f', 1, 1, 7, 10, 'clay').rect('f', 0, 3, 8, 8, 'clay').rect('b', 1, 1, 7, 10, 'clay').rect('b', 0, 3, 8, 8, 'clay')
    cracks(s.body, 'clay', 4, 'fb')
    s.body.rect('f', 1, 5, 7, 6, 'glaze').rect('b', 1, 5, 7, 6, 'glaze').rows(4, 5, 'cord', 0, 'rl').rows(7, 8, 'cord', 0, 'rl')
    s.body.rect('f', 0, 0, 1, 2, 'cord').rect('f', 7, 0, 8, 2, 'cord').rect('b', 0, 0, 1, 2, 'cord').rect('b', 7, 0, 8, 2, 'cord')
    s.arm.rows(0, 4, 'clay').top('glaze').rows(3, 4, 'glaze')
    cracks(s.arm, 'clay', 2)
    s.waist.rows(7, 8, 'cord')
    for x in range(8):
        s.waist.rect('f', x, 8, x + 1, 11 if x % 3 == 1 else 12, 'clay', 0.3 if x % 2 else -0.2)
        s.waist.rect('b', x, 8, x + 1, 11 if x % 3 == 2 else 12, 'clay', 0.3 if x % 2 else -0.2)
    s.leg.rect('f', 0, 4, 4, 10, 'clay').rect('r', 1, 5, 4, 9, 'clay').rows(3, 4, 'cord').rows(9, 10, 'cord', 0, 'lb').rect('f', 0, 6, 4, 7, 'glaze')
    boots(s, 'clay', 9)
    s.foot.rows(9, 10, 'glaze')


@armor('fieldstone')
def fieldstone(s):
    s.mat('stone', 0x8C8F92, grit=0.45).mat('mortar', 0x4E5155, grit=0.2).mat('moss', 0x6C9147, grit=0.4).mat('twine', 0x7C6341, grit=0.3)

    def stones(part, faces='rflb'):
        part.shade(lambda face, x, y, along: -1.6 if (y % 3 == 2 or (along + (y // 3) * 2) % 4 == 3) else 0.25, 'stone', faces)
        mottled(part, 'stone', 0.7, faces)

    helm(s, 'stone', 'open')
    stones(s.head)
    s.head.top('moss', 0, 0, 0, 4, 3).top('moss', 0, 5, 5, 8, 8)
    torso(s, 'stone')
    stones(s.body)
    for n in range(8):
        s.body.px('f', n, 2 + n, 'twine').px('f', 7 - n, 2 + n, 'twine').px('b', n, 2 + n, 'twine').px('b', 7 - n, 2 + n, 'twine')
    s.body.rect('b', 0, 0, 4, 1, 'moss')
    sleeves(s, 'stone', 0, 4)
    stones(s.arm)
    s.arm.rows(4, 5, 'twine').top('moss')
    s.waist.rows(7, 8, 'twine').rows(8, 12, 'stone')
    s.leg.rows(0, 9, 'stone').top('stone')
    stones(s.waist)
    stones(s.leg)
    s.leg.rows(4, 5, 'twine')
    boots(s, 'stone', 6)
    stones(s.foot)
    s.foot.rows(6, 7, 'twine')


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


@armor('feltcoat')
def feltcoat(s):
    s.mat('felt', 0x8D98A7, grit=0.35).mat('dark', 0x5B6575, grit=0.3).mat('button', 0xC23B2C, shine=0.3, grit=0.05).mat('thread', 0xE9E3D2, grit=0.05)
    cap(s, 'felt', 3)
    s.head.rect('r', 2, 3, 7, 7, 'felt').rect('l', 1, 3, 6, 7, 'felt').rows(2, 3, 'dark').px('r', 4, 6, 'thread').px('l', 3, 6, 'thread')
    s.hat.top('button', 0.3, 3, 3, 5, 5)
    torso(s, 'felt')
    folds(s.body, 'felt', 0.6)
    s.body.rows(0, 2, 'dark').rect('f', 3, 2, 5, 12, 'dark', 0.4)
    for y in (3, 6, 9):
        s.body.px('f', 2, y, 'button', 0.4).px('f', 5, y, 'button', 0.4)
    for x in range(0, 8, 2):
        s.body.px('f', x, 11, 'thread').px('b', x, 11, 'thread')
    for x in range(0, 4, 2):
        s.body.px('r', x, 11, 'thread').px('l', x, 11, 'thread')
    sleeves(s, 'felt', 0, 11)
    folds(s.arm, 'felt', 0.6)
    s.arm.rows(9, 11, 'dark').px('r', 1, 10, 'button').top('dark')
    pants(s, 'dark', 7, 11)
    folds(s.leg, 'dark', 0.6)
    s.waist.rows(7, 8, 'felt').px('f', 3, 7, 'button').px('f', 4, 7, 'button')
    s.leg.rect('f', 1, 4, 3, 6, 'felt').px('f', 1, 4, 'thread').px('f', 2, 5, 'thread')
    boots(s, 'felt', 5)
    s.foot.rows(5, 6, 'dark').rows(11, 12, 'dark')
    for y in (7, 9):
        s.foot.px('f', 1, y, 'thread').px('f', 2, y, 'thread')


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
