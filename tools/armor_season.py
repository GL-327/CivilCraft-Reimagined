"""The season batch: the Feltcoat of Deepfrost and the Gourd of Emberfall."""

from armor import armor, boots, cap, cracks, folds, grain, helm, hood, mottled, pants, plates, ragged, ribbed, scales, sleeves, speckle, sprinkle, stencil, torso, weave  # noqa: F401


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
