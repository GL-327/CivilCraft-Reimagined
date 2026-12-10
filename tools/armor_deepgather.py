"""Deep gathering: the two worn sets. Seamwarden is the survey rig of a miner who listens to the rock, Lampwright is the coat of a
farmer who carries the sun."""

from armor import *  # noqa: F403


@armor('seamwarden')
def seamwarden(s):
    """Blued steel plate with a brass band at the brow and a three lamp bar, an amber visor, a strata coloured tabard, seismograph
    traces running down the chest and a brass lamp low on the breastplate. A survey cape hangs behind."""
    s.mat('plate', 0x35527F, shine=0.55, grit=0.15).mat('brass', 0xC9A040, shine=0.6, grit=0.1).mat('dark', 0x1B2029, shine=0.3, grit=0.25)
    s.mat('strata', 0x8C6C4A, grit=0.5).mat('rock', 0x5C4838, grit=0.5).mat('canvas', 0x5E5A44, grit=0.35).mat('glass', 0xD88A28, shine=0.35, grit=0.1)
    amber, trace = 0xFFB52E, 0x7FFFD0

    helm(s, 'plate', 'none')
    plates(s.head, 'plate', [4], 'rlb')
    engraving(s.head, 'plate', None, 0.6, 'border', 'rlb', rows=(0, 8))
    s.head.rect('f', 0, 1.2, 8, 2.9, 'brass')
    s.head.rect('f', 1, 3.2, 7, 5.6, 'glass')
    s.head.rect('f', 3.6, 3.2, 4.4, 5.6, 'brass')
    for x, size in ((1.4, 1.1), (4.0, 1.5), (6.6, 1.1)):
        gem(s.head, 'f', x, 2.05, amber, size, 'dark', 'round', 1.0)
    for x in (1.7, 2.7, 5.3, 6.3):
        s.head.glow('f', int(x), 4, 0xFFC860, 0.6)
    trim(s.head, 'brass', 6.2, 'rlb', 0.4)
    rivets(s.head, 'brass', 'f', [(0.5, 3.0), (7.5, 3.0), (0.5, 5.2), (7.5, 5.2)], 0.4)
    s.head.rect('r', 1.5, 3, 5.5, 5.5, 'dark').rect('l', 2.5, 3, 6.5, 5.5, 'dark')
    s.head.glow('r', 3, 4, trace).glow('l', 4, 4, trace)
    s.hat.rows(0, 1.2, 'brass').top('brass', 0, 3, 0, 5, 8)
    points(s.hat, 1.2, 1.4, 1.5, 'fb')
    s.hat.rect('b', 3.4, 0, 4.6, 8, 'dark')

    torso(s, 'plate')
    plates(s.body, 'plate', [4, 8], 'rflb')
    engraving(s.body, 'plate', None, 0.55, 'border', 'fb', rows=(0, 8))
    circuitry(s.body, 'plate', trace, 0.5, 'f', rows=(0.6, 5.4))
    s.body.rect('f', 3, 1.6, 5, 5.2, 'brass')
    gem(s.body, 'f', 4, 3.4, amber, 2.4, 'brass', 'diamond', 1.0)
    s.body.rows(8, 12, 'strata')
    grain(s.body, 'strata', 1.0, 'rflb')
    for k, y in enumerate((9.2, 10.4, 11.4)):
        s.body.rect('f', 0, y, 8, y + 0.45, 'rock' if k % 2 else 'canvas')
    trim(s.body, 'brass', 8.0, 'rflb', 0.45)
    tatters(s.body, 'strata', 10.8, 1.2, 'rflb')
    rivets(s.body, 'brass', 'f', [(0.8, 0.8), (7.2, 0.8), (0.8, 7.2), (7.2, 7.2)], 0.45)
    s.body.rect('b', 1, 1, 7, 7.5, 'dark')
    s.body.rect('b', 1.5, 1.5, 3.3, 7, 'strata').rect('b', 4.7, 1.5, 6.5, 7, 'strata')
    circuitry(s.body, 'dark', trace, 0.4, 'b', rows=(1, 7))

    sleeves(s, 'plate', 0, 12)
    plates(s.arm, 'plate', [3, 6], 'rflb')
    s.arm.rows(0, 1.4, 'brass')
    trim(s.arm, 'brass', 5.4, 'rflb', 0.5)
    s.arm.rows(5.9, 8.6, 'dark')
    weave(s.arm, 'dark', 1.0)
    s.arm.rows(8.6, 12, 'strata')
    grain(s.arm, 'strata', 1.0, 'rflb')
    trim(s.arm, 'brass', 8.6, 'rflb', 0.45)
    circuitry(s.arm, 'plate', trace, 0.4, 'rf', rows=(1.5, 5))
    cracks(s.arm, 'rock', 2, 'rf')
    gem(s.arm, 'r', 2, 3.2, amber, 1.0, 'brass', 'square', 0.8)

    s.waist.rows(7, 8, 'brass').rows(8, 12, 'strata')
    grain(s.waist, 'strata', 1.0, 'rflb')
    trim(s.waist, 'rock', 9.6, 'rflb', 0.45)
    tatters(s.waist, 'strata', 10.8, 1.4, 'rflb')
    s.leg.rows(0, 10, 'plate').top('plate')
    plates(s.leg, 'plate', [3, 7], 'rflb')
    s.leg.rows(3.0, 4.6, 'brass')
    gem(s.leg, 'f', 2, 3.8, amber, 0.9, 'dark', 'diamond', 0.7)
    circuitry(s.leg, 'plate', trace, 0.4, 'rf', rows=(5, 9))
    trim(s.leg, 'brass', 6.8, 'rflb', 0.35)
    s.leg.rows(9, 10, 'dark')

    boots(s, 'plate', 6)
    plates(s.foot, 'plate', [8], 'rflb')
    s.foot.rows(6, 7.2, 'brass')
    chevrons(s.foot, 'dark', 'brass', 1.2, 0.3, 'f', rows=(8, 11))
    s.foot.rows(11, 12, 'dark')
    points(s.foot, 11.4, 0.9, 1.6)

    wings(s, 'canvas', 'cape', 'strata', 'brass')
    s.wing.rows(0, 2, 'brass')
    for k, y in enumerate((12.0, 13.6, 15.0, 16.2, 17.6, 18.8)):
        s.wing.rect('b', 0, y, 10, y + 0.8, 'strata' if k % 2 else 'rock')
    circuitry(s.wing, 'canvas', trace, 0.4, 'b', rows=(2.4, 11))
    trim(s.wing, 'brass', 11.4, 'bf', 0.45)
    ragged(s.wing, 19, 'rock', 'b')
    gem(s.wing, 'b', 5, 6, amber, 1.8, 'brass', 'diamond', 1.0)


@armor('lampwright')
def lampwright(s):
    """A straw brimmed hat over a leather coat the colour of a ripe field, with a grow lamp that burns magenta where a buckle would
    be, green stitching, seed pockets and petal shaped vanes on the back."""
    s.mat('leather', 0xB98A4E, grit=0.4).mat('hide', 0x6E4A2A, grit=0.4).mat('straw', 0xE3C46C, grit=0.45).mat('lamp', 0xC8A24A, shine=0.55, grit=0.1)
    s.mat('leaf', 0x4F9A3A, grit=0.35).mat('deep', 0x2C5A28, grit=0.35).mat('soil', 0x4A3322, grit=0.5).mat('petal', 0xE45FB8, shine=0.2, grit=0.15)
    s.mat('lining', 0xF6C8E8, grit=0.2)
    pink, green = 0xFF5AD8, 0x70E88C

    cap(s, 'straw', 4)
    weave(s.head, 'straw', 1.2, 'rflb')
    s.head.rect('f', 0, 3, 8, 4.2, 'hide')
    trim(s.head, 'lamp', 3.0, 'rflb', 0.4)
    gem(s.head, 'f', 4, 1.5, pink, 1.8, 'lamp', 'round', 1.0)
    s.hat.rows(0, 2.4, 'straw')
    weave(s.hat, 'straw', 1.2, 'rflb')
    s.hat.top('straw', 0, 0, 0, 8, 8)
    s.hat.rows(2.4, 3.2, 'hide')
    s.hat.rect('f', 3.4, 0.2, 4.6, 2.4, 'leaf')
    points(s.hat, 3.2, 1.2, 2.0)
    gem(s.hat, 'r', 2, 1.6, green, 0.9, 'lamp', 'diamond', 0.7)

    torso(s, 'leather')
    leather(s.body, 'leather', 1.0, 'rflb')
    plates(s.body, 'leather', [6], 'f')
    s.body.rect('f', 3.2, 0, 4.8, 8, 'hide')
    for y in (1.6, 3.4, 5.2):
        s.body.rect('f', 3.2, y, 4.8, y + 0.5, 'lamp')
    gem(s.body, 'f', 4, 3.0, pink, 2.2, 'lamp', 'round', 1.0)
    for x, y in ((1.2, 2.0), (6.8, 2.0)):
        s.body.rect('f', x - 0.9, y, x + 0.9, y + 2.4, 'hide')
        s.body.rect('f', x - 0.9, y, x + 0.9, y + 0.6, 'lamp')
        stitches(s.body, 'deep', 'f', x - 0.7, y + 2.0, x + 0.7, y + 2.0)
    s.body.rows(8, 12, 'deep')
    weave(s.body, 'deep', 1.0, 'rflb')
    trim(s.body, 'lamp', 8.0, 'rflb', 0.45)
    tatters(s.body, 'deep', 10.4, 1.8, 'rflb')
    s.body.rect('b', 1, 1, 7, 7, 'hide')
    stitches(s.body, 'leaf', 'b', 1.5, 1.6, 6.5, 1.6)
    rivets(s.body, 'lamp', 'b', [(1.4, 1.4), (6.6, 1.4), (1.4, 6.6), (6.6, 6.6)], 0.45)
    gem(s.body, 'b', 4, 4, green, 1.8, 'lamp', 'diamond', 1.0)

    sleeves(s, 'leather', 0, 12)
    leather(s.arm, 'leather', 1.0, 'rflb')
    s.arm.rows(0, 2, 'leaf')
    feathers(s.arm, 'leaf', (0, 2.6), 1.8, 'rflb', 'deep')
    trim(s.arm, 'lamp', 5.0, 'rflb', 0.5)
    s.arm.rows(8.4, 12, 'hide')
    weave(s.arm, 'hide', 1.0)
    trim(s.arm, 'lamp', 8.4, 'rflb', 0.45)
    stitches(s.arm, 'leaf', 'f', 0.6, 6.6, 3.4, 6.6)
    gem(s.arm, 'r', 2, 3.6, pink, 1.0, 'lamp', 'diamond', 0.8)

    s.waist.rows(7, 8, 'lamp').rows(8, 12, 'deep')
    weave(s.waist, 'deep', 1.0)
    tatters(s.waist, 'deep', 10.2, 2.0, 'rflb')
    s.leg.rows(0, 10, 'leather').top('leather')
    leather(s.leg, 'leather', 1.0, 'rflb')
    for y in (3.0, 6.0):
        s.leg.rect('f', 0, y, 4, y + 0.6, 'hide')
    s.leg.rows(7, 10, 'soil')
    mottled(s.leg, 'soil', 1.0, 'rflb')
    ragged(s.leg, 7, 'soil')
    gem(s.leg, 'f', 2, 4.6, green, 0.9, 'lamp', 'round', 0.7)

    boots(s, 'hide', 5)
    leather(s.foot, 'hide', 1.0, 'rflb')
    s.foot.rows(5, 6.4, 'lamp')
    s.foot.rows(8, 12, 'soil')
    mottled(s.foot, 'soil', 1.0, 'rflb')
    points(s.foot, 10.8, 1.2, 1.5)
    trim(s.foot, 'lamp', 7.6, 'rflb', 0.35)

    wings(s, 'petal', 'bat', 'lining', 'lamp')
    s.wing.rows(0, 2.6, 'deep')
    feathers(s.wing, 'petal', (3, 20), 2.6, 'b', 'lining')
    filigree(s.wing, 'petal', 'lamp', 0.8, 'b', rows=(2, 16))
    trim(s.wing, 'lamp', 2.8, 'bf', 0.45)
    gem(s.wing, 'b', 1.8, 3, green, 1.1, 'lamp', 'diamond', 0.8)
    gem(s.wing, 'b', 3, 9, pink, 1.1, 'lamp', 'round', 0.8)
