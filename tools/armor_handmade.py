"""The handmade batch: six humble sets, each from one thing a person with nothing could work by hand."""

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
