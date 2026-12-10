"""Finished armour specs with no item yet. Move one into a batch file to use it. They are only built with --drafts."""

from armor import *  # noqa: F403


@armor('gatewarden')
def gatewarden(s):
    """The plate of the keepers who stand at a tunnel mouth, where the copied world touches the real one. The traces are the
    seam between the two worlds, lit where they meet; the feathered mantle and the wings are for the keepers who walk the
    drop shafts, since a fall is the only way out of a tunnel that has closed."""
    s.mat('plate', 0xB7B0A3, shine=0.45, grit=0.12).mat('gilt', 0xD8A838, shine=0.6, grit=0.08).mat('cloth', 0x2E3A4C, grit=0.2)
    s.mat('fur', 0xE9E3D5, grit=0.3).mat('plume', 0xDDD3BC, shine=0.1, grit=0.2).mat('leather', 0x6A4530, grit=0.3).mat('feather', 0xF2ECDC, shine=0.15, grit=0.15).mat('shell', 0x6E7F94, shine=0.3, grit=0.1)
    seam = 0x4FF8FF

    # The helm: a visor slit, angled gilt crest, etched cheeks and traces up the sides.
    helm(s, 'plate', 'none')
    s.head.cutpoly('f', [(1.0, 3.4), (7.0, 3.4), (6.3, 4.4), (1.7, 4.4)])
    engraving(s.head, 'plate', None, 0.6, 'border', 'rlb', rows=(0, 8))
    engraving(s.head, 'plate', None, 0.5, 'hatch', 'f', rows=(4.6, 8))
    circuitry(s.head, 'plate', seam, 0.8, 'rlb', rows=(0.5, 7.5))
    s.head.rect('f', 3.4, 0, 4.6, 3.4, 'gilt')
    filigree(s.head, 'gilt', None, 1.0, 'f', rows=(0, 3.4))
    gem(s.head, 'f', 4, 5.6, 0xFF4D5E, 1.2, 'gilt', 'diamond', 0.6)
    s.hat.rect('b', 3.2, 0, 4.8, 8, 'gilt').rect('r', 2.8, 0, 5.2, 3, 'gilt').rect('l', 2.8, 0, 5.2, 3, 'gilt').top('gilt', 0, 3.2, 0, 4.8, 8)
    points(s.hat, 5.5, 2.0, 1.6, 'b')

    # The cuirass: banded plate, chevrons below the chest, a gem in a bezel and a fur mantle on top.
    torso(s, 'plate')
    plates(s.body, 'plate', [8], 'rflb')
    chevrons(s.body, 'plate', 'gilt', 1.5, 0.3, 'fb', rows=(3, 8))
    engraving(s.body, 'plate', None, 0.55, 'border', 'fb', rows=(0, 8))
    s.body.rows(8, 12, 'cloth')
    weave(s.body, 'cloth', 1.0, 'rflb')
    trim(s.body, 'gilt', 8.0, 'rflb', 0.25)
    trim(s.body, 'gilt', 11.5, 'rflb', 0.25)
    tatters(s.body, 'cloth', 9.5, 2.4, 'rflb')
    rivets(s.body, 'gilt', 'f', [(1.0, 1.0), (7.0, 1.0), (1.0, 7.0), (7.0, 7.0)], 0.6)
    gem(s.body, 'f', 4, 4.6, seam, 1.8, 'gilt', 'round', 1.0)
    circuitry(s.body, 'plate', seam, 0.9, 'b', rows=(0.5, 7.5))
    fur(s.body, 'fur', 0, 2.5, 'rflb', 0.9)

    # The sleeves: feathered pauldrons, cloth, and pointed gilt cuffs.
    sleeves(s, 'cloth', 0, 12)
    weave(s.arm, 'cloth', 1.0)
    s.arm.rows(0, 5, 'feather').top('feather')
    feathers(s.arm, 'feather', (0, 5), 2.3, 'rflb', 'plume')
    s.arm.rows(8.5, 12, 'plate')
    chevrons(s.arm, 'plate', 'gilt', 1.2, 0.35, 'rflb', rows=(8.5, 12))
    trim(s.arm, 'gilt', 8.5, 'rflb', 0.5)
    points(s.arm, 10.0, 2.0, 2.0)
    stitches(s.arm, 'gilt', 'f', 0.5, 6.4, 3.5, 6.4)

    # The leggings: a tattered tabard over hex mesh greaves.
    s.waist.rows(7, 8, 'leather').rows(8, 12, 'cloth')
    weave(s.waist, 'cloth', 1.0)
    stitches(s.waist, 'gilt', 'f', 0.5, 7.5, 7.5, 7.5)
    rivets(s.waist, 'gilt', 'f', [(1.5, 7.5), (4, 7.5), (6.5, 7.5)], 0.5)
    tatters(s.waist, 'cloth', 9.0, 3.0, 'rflb')
    s.leg.rows(0, 10, 'plate').top('plate')
    hexmesh(s.leg, 'plate', 'gilt', 1.1, 'rflb', rows=(4, 10))
    engraving(s.leg, 'plate', None, 0.5, 'border', 'rflb', rows=(0, 4))
    gem(s.leg, 'f', 2, 2.0, 0xFF4D5E, 1.2, 'gilt', 'diamond', 0.5)
    trim(s.leg, 'gilt', 4.0, 'rflb', 0.25)
    circuitry(s.leg, 'plate', seam, 0.6, 'rlb', rows=(0.5, 3.5))

    # The boots: leather with a torn gilt collar.
    boots(s, 'leather', 5)
    leather(s.foot, 'leather', 1.0)
    s.foot.rows(5, 7, 'plate')
    trim(s.foot, 'gilt', 7.0, 'rflb', 0.25)
    stitches(s.foot, 'gilt', 'f', 0.4, 9.0, 3.6, 9.0)
    torn(s.foot, 5, 1.0, 'rflb')

    # The wings: a feathered span lined in cloth, laid on the elytra model.
    wings(s, 'feather', 'wing', 'cloth', 'gilt')
    feathers(s.wing, 'feather', (0, 20), 2.5, 'b', 'plume')
    filigree(s.wing, 'cloth', 'gilt', 0.6, 'f', rows=(2, 16))
    trim(s.wing, 'gilt', 0.5, 'bf', 0.5)
