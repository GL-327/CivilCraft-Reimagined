"""What a rebuild leaves behind. Ashcast is the grey cast lifted off the floor, cracked, with a smoulder in every crack. Emberbuilt is a
rebuild that finished: clean white plate with copper coils and a pair of wings of ember on the back."""

from armor import *  # noqa: F403


@armor('ashcast')
def ashcast(s):
    """A death mask for a whole body: ash plate that kept the shape it was pressed in, burnt cloth under it, copper where the rebuild
    hardware was left on and a dull orange light in the cracks."""
    s.mat('cast', 0x9A948B, shine=0.2, grit=0.4).mat('ash', 0x6E6861, grit=0.45).mat('char', 0x2F2B28, grit=0.4)
    s.mat('copper', 0xB4683A, shine=0.55, grit=0.15).mat('cloth', 0x57514B, grit=0.3).mat('smoke', 0xBDB8B0, grit=0.4)
    ember = 0xFF8A3D
    hot = 0xFFC27A

    # The helm: a blank mask with burnt-through eyes, a seam down one cheek and a hood of cloth behind it.
    helm(s, 'cast', 'none')
    plates(s.head, 'cast', [3, 6], 'rflb')
    s.head.rows(0, 2, 'ash')
    cracks(s.head, 'char', 4, 'f')
    s.head.cutpoly('f', [(1.0, 6.6), (2.6, 6.6), (2.0, 8.0), (1.0, 8.0)])
    s.head.cutpoly('f', [(5.4, 6.6), (7.0, 6.6), (7.0, 8.0), (6.0, 8.0)])
    s.head.rect('f', 3.4, 3.0, 4.6, 7.0, 'ash')
    s.head.rect('f', 1.0, 3.6, 3.2, 4.8, 'char').rect('f', 4.8, 3.6, 7.0, 4.8, 'char')
    gem(s.head, 'f', 2.1, 4.2, ember, 1.3, 'char', 'square', 1.0)
    gem(s.head, 'f', 5.9, 4.2, ember, 1.3, 'char', 'square', 1.0)
    s.head.line('f', 6.6, 0.6, 5.8, 3.2, 'copper', 0.3)
    s.head.glow('f', 6, 2, ember, 0.8).glow('f', 6, 1, ember, 0.8)
    trim(s.head, 'copper', 2.0, 'rlbf', 0.3)
    engraving(s.head, 'cast', None, 0.5, 'border', 'rlb', rows=(2, 8))
    tatters(s.head, 'cloth', 6.0, 2.2, 'rlb')
    s.hat.top('char', 0, 2, 0, 6, 8)
    s.hat.rect('b', 2.4, 0, 5.6, 5, 'cloth')
    points(s.hat, 5.0, 2.2, 2.0, 'b')

    # The cuirass: pressed plates split by cracks, a hole at the breastbone with the light behind it and a hem of burnt cloth.
    torso(s, 'cast')
    plates(s.body, 'cast', [4, 8], 'rflb')
    cracks(s.body, 'char', 6, 'fb')
    s.body.rows(0, 1.5, 'ash')
    engraving(s.body, 'cast', None, 0.55, 'border', 'fb', rows=(1.5, 8))
    s.body.rows(8, 12, 'cloth')
    weave(s.body, 'cloth', 1.0, 'rflb')
    trim(s.body, 'copper', 8.0, 'rflb', 0.3)
    tatters(s.body, 'cloth', 10.4, 2.4, 'rflb')
    s.body.rect('f', 2.8, 1.8, 5.2, 5.6, 'char')
    gem(s.body, 'f', 4, 3.7, ember, 2.2, 'copper', 'diamond', 1.0)
    s.body.line('f', 4, 5.6, 4.6, 7.4, 'copper', 0.3)
    rivets(s.body, 'copper', 'f', [(0.9, 1.0), (7.1, 1.0), (0.9, 7.0), (7.1, 7.0)], 0.5)
    filigree(s.body, 'copper', None, 0.7, 'b', rows=(2, 8))
    s.body.glow('b', 3, 4, ember, 0.6)

    # The sleeves: dark pauldron plates edged in copper over cloth, the lower arm wrapped and ragged at the wrist.
    sleeves(s, 'cloth', 0, 12)
    weave(s.arm, 'cloth', 1.0)
    s.arm.rows(0, 5, 'cast').top('cast')
    plates(s.arm, 'cast', [2.5], 'rflb')
    cracks(s.arm, 'char', 2, 'rf')
    trim(s.arm, 'copper', 5.0, 'rflb', 0.4)
    points(s.arm, 11.0, 1.6, 2.0)
    gem(s.arm, 'r', 2, 2.8, ember, 1.0, 'copper', 'diamond', 0.6)

    # The leggings: a short skirt of ash plate over cloth, with a burnt edge.
    s.waist.rows(7, 8, 'copper').rows(8, 12, 'cloth')
    weave(s.waist, 'cloth', 1.0)
    tatters(s.waist, 'cloth', 9.4, 2.6, 'rflb')
    s.leg.rows(0, 10, 'cast').top('cast')
    plates(s.leg, 'cast', [3, 7], 'rflb')
    cracks(s.leg, 'char', 3, 'rflb')
    s.leg.rows(3, 4, 'copper')
    trim(s.leg, 'copper', 7.0, 'rflb', 0.3)
    gem(s.leg, 'f', 2, 5.0, ember, 1.0, 'copper', 'diamond', 0.6)
    ragged(s.leg, 8.5, 'cloth')

    # The boots: cast plate, a copper collar and a burnt hem.
    boots(s, 'cast', 6)
    s.foot.rows(6, 8, 'copper')
    plates(s.foot, 'cast', [9.5], 'rflb')
    cracks(s.foot, 'char', 2, 'rflb')
    points(s.foot, 11.5, 1.0, 2.0)
    trim(s.foot, 'copper', 9.5, 'rflb', 0.3)


@armor('emberbuilt')
def emberbuilt(s):
    """A rebuild that finished: lacquered white plate, copper coils laced with ember light and wings that are the colour of the last
    of the fire. It is whole everywhere except the edges, where it is still smoke."""
    s.mat('plate', 0xF0ECE4, shine=0.55, grit=0.1).mat('char', 0x2B2623, grit=0.35).mat('copper', 0xC27240, shine=0.65, grit=0.12)
    s.mat('smoke', 0x9A948C, grit=0.4).mat('flame', 0xE8662A, shine=0.3, grit=0.2).mat('under', 0x3B3430, grit=0.3)
    ember = 0xFF7A2E
    hot = 0xFFC070

    # The helm: a white face with a coal visor lit from behind and a crown of copper points.
    helm(s, 'plate', 'none')
    s.head.cutpoly('f', [(1.0, 3.2), (7.0, 3.2), (6.4, 5.0), (1.6, 5.0)])
    s.head.rect('f', 1.0, 3.2, 7.0, 5.0, 'char')
    s.head.rect('f', 1.4, 3.8, 6.6, 4.4, 'flame')
    s.head.glow('f', 2, 4, hot, 1.0).glow('f', 5, 4, hot, 1.0)
    engraving(s.head, 'plate', None, 0.6, 'border', 'rlb', rows=(0, 8))
    chevrons(s.head, 'plate', 'copper', 1.3, 0.3, 'f', rows=(5.2, 8))
    trim(s.head, 'copper', 2.6, 'rlbf', 0.4)
    s.head.rect('f', 3.5, 5.0, 4.5, 8, 'copper')
    s.hat.rect('b', 2.6, 0, 5.4, 8, 'copper').top('copper', 0, 3, 0, 5, 8)
    s.hat.rect('r', 2.6, 0, 5.4, 3, 'copper').rect('l', 2.6, 0, 5.4, 3, 'copper')
    points(s.hat, 5.0, 2.6, 1.6, 'rlb')
    gem(s.head, 'f', 4, 1.2, ember, 1.2, 'copper', 'diamond', 1.0)

    # The cuirass: banded white plate, copper chevrons, a ring of lit coil at the heart and a tabard of smoke.
    torso(s, 'plate')
    plates(s.body, 'plate', [4, 8], 'rflb')
    engraving(s.body, 'plate', None, 0.55, 'border', 'fb', rows=(0, 8))
    chevrons(s.body, 'plate', 'copper', 1.5, 0.3, 'f', rows=(4.6, 8))
    circuitry(s.body, 'plate', ember, 0.9, 'b', rows=(0.5, 7.5))
    s.body.rows(8, 12, 'under')
    weave(s.body, 'under', 1.0, 'rflb')
    trim(s.body, 'copper', 8.0, 'rflb', 0.4)
    trim(s.body, 'copper', 11.3, 'rflb', 0.25)
    tatters(s.body, 'smoke', 10.4, 2.2, 'rflb')
    s.body.rect('f', 3.0, 1.2, 5.0, 4.6, 'copper')
    gem(s.body, 'f', 4, 3.0, hot, 2.4, 'copper', 'round', 1.0)
    rivets(s.body, 'copper', 'f', [(0.9, 1.0), (7.1, 1.0), (0.9, 7.0), (7.1, 7.0)], 0.5)
    s.body.rows(0, 1.0, 'copper')

    # The sleeves: white pauldrons with a copper rim, dark lower arms laced with ember circuitry, pointed cuffs.
    sleeves(s, 'under', 0, 12)
    weave(s.arm, 'under', 1.0)
    s.arm.rows(0, 5, 'plate').top('plate')
    plates(s.arm, 'plate', [2.5], 'rflb')
    s.arm.rows(5, 6, 'copper')
    circuitry(s.arm, 'under', ember, 0.8, 'rflb', rows=(6.5, 10.5))
    s.arm.rows(10.5, 12, 'plate')
    trim(s.arm, 'copper', 10.5, 'rflb', 0.4)
    points(s.arm, 11.0, 1.4, 2.0)
    gem(s.arm, 'r', 2, 2.8, hot, 1.0, 'copper', 'diamond', 0.7)

    # The leggings: tabard of smoke over white greaves with a lit seam down each side.
    s.waist.rows(7, 8, 'copper').rows(8, 12, 'under')
    weave(s.waist, 'under', 1.0)
    tatters(s.waist, 'smoke', 9.5, 2.4, 'rflb')
    s.leg.rows(0, 10, 'plate').top('plate')
    plates(s.leg, 'plate', [3, 7], 'rflb')
    engraving(s.leg, 'plate', None, 0.5, 'border', 'rflb', rows=(0, 3))
    s.leg.rows(3, 4, 'copper')
    circuitry(s.leg, 'plate', ember, 0.6, 'rlb', rows=(4.5, 9.5))
    trim(s.leg, 'copper', 7.0, 'rflb', 0.3)
    gem(s.leg, 'f', 2, 5.4, hot, 1.0, 'copper', 'diamond', 0.7)

    # The boots: white with copper at the collar and a pointed toe cap.
    boots(s, 'plate', 6)
    s.foot.rows(6, 8, 'copper')
    plates(s.foot, 'plate', [9.5], 'rflb')
    points(s.foot, 11.5, 1.0, 2.0)
    trim(s.foot, 'copper', 9.5, 'rflb', 0.3)
    s.foot.rect('f', 0, 10.4, 4, 12, 'copper')

    # The wings: charred at the root, ember at the tips, a smoke lining. Cracks run through the vanes and the edge is lit.
    wings(s, 'char', 'wing', 'smoke', 'copper')
    feathers(s.wing, 'flame', (6, 20), 2.5, 'b', 'char')
    feathers(s.wing, 'char', (0, 8), 2.4, 'b', 'under')
    cracks(s.wing, 'copper', 8, 'b')
    s.wing.rows(0, 2.5, 'copper')
    ragged(s.wing, 17, 'char')
    torn(s.wing, 17, 2.2, 'b')
    sprinkle(s.wing, [ember, hot], 30, None, 'b')
    gem(s.wing, 'b', 1.5, 2.0, hot, 1.0, 'copper', 'diamond', 0.8)
    trim(s.wing, 'copper', 0.5, 'bf', 0.5)
    tatters(s.wing, 'smoke', 14, 2.0, 'f')
