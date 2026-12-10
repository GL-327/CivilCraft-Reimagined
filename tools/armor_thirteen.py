"""Late-issue powered armour scrapped from Division 13 and above: a heavy assault frame and a light recon rig."""

from armor import *  # noqa: F401,F403


@armor('redoubt')
def redoubt(s):
    """The heavy frame: gunmetal plate in layers, hazard stripes on the shoulders and shins, heat sinks down the back, amber lights."""
    s.mat('gun', 0x3B4048, shine=0.5, grit=0.12).mat('plate', 0x6C737D, shine=0.55, grit=0.1).mat('dark', 0x16181D, shine=0.2, grit=0.15)
    s.mat('haz', 0xE8861A, shine=0.3, grit=0.1).mat('brass', 0xB88A3A, shine=0.6, grit=0.08).mat('white', 0xE6E3DA, grit=0.2).mat('cable', 0x2B2A2E, grit=0.3)
    lamp = 0xFFB02E

    # helm: slot visor, brow stripes, canisters under the chin
    helm(s, 'gun', 'none')
    plates(s.head, 'gun', [3, 6], 'rflb')
    s.head.cutpoly('f', [(1.0, 3.6), (7.0, 3.6), (6.4, 4.8), (1.6, 4.8)])
    s.head.rect('f', 1.4, 3.9, 6.6, 4.5, 'dark').glow('f', 2, 4, lamp).glow('f', 3, 4, lamp).glow('f', 4, 4, lamp).glow('f', 5, 4, lamp)
    s.head.rows(2, 3, 'plate', 0, 'f')
    chevrons(s.head, 'plate', 'haz', 1.0, 0.3, 'f', rows=(1.8, 3))
    hexmesh(s.head, 'gun', 'dark', 1.0, 'rl', rows=(4.8, 8))
    s.head.rect('f', 2.4, 5.6, 5.6, 8, 'plate')
    for x in (3, 4, 5):
        s.head.px('f', x, 6.2, 'dark').px('f', x, 7.0, 'dark')
    trim(s.head, 'brass', 3.0, 'rlb', 0.25)
    circuitry(s.head, 'gun', lamp, 0.5, 'b', rows=(0.5, 3))
    s.hat.top('plate', 0, 3.2, 0, 4.8, 8).rect('b', 3.2, 0, 4.8, 5, 'plate').rect('r', 2.8, 0, 5.2, 2, 'haz').rect('l', 2.8, 0, 5.2, 2, 'haz')
    points(s.hat, 5.5, 1.5, 1.6, 'b')

    # cuirass: layered plate, a chest sink, hazard collar, stencilled unit mark
    torso(s, 'gun')
    plates(s.body, 'gun', [4, 8], 'rflb')
    s.body.rect('f', 1, 1, 7, 6, 'plate')
    hexmesh(s.body, 'plate', 'dark', 1.2, 'f', rows=(1, 6))
    engraving(s.body, 'plate', None, 0.5, 'border', 'f', rows=(0, 6.5))
    s.body.rect('f', 3, 1.6, 5, 3.6, 'dark').glow('f', 3, 2, lamp).glow('f', 4, 2, lamp).glow('f', 3, 3, lamp).glow('f', 4, 3, lamp)
    gem(s.body, 'f', 4, 5.2, lamp, 1.2, 'brass', 'diamond', 0.9)
    s.body.rows(6.6, 8, 'haz', 0, 'rflb')
    chevrons(s.body, 'dark', None, 1.0, 0.35, 'rflb', rows=(6.6, 8))
    s.body.rows(8, 12, 'cable', 0, 'rflb')
    plates(s.body, 'gun', [], 'rflb')
    s.body.rect('f', 0, 8, 8, 9, 'gun').rect('f', 0, 11, 8, 12, 'gun')
    stencil(s.body, 'f', 0.5, 9.2, '13', 'white')
    rivets(s.body, 'brass', 'f', [(0.6, 0.6), (7.4, 0.6), (0.6, 6.6), (7.4, 6.6)], 0.5)
    trim(s.body, 'brass', 6.5, 'rflb', 0.25)
    s.body.rect('b', 1, 0, 7, 8, 'gun')
    for x in (1.5, 3, 4.5, 6):
        s.body.rect('b', x, 1, x + 0.9, 7, 'dark')
        s.body.glow('b', int(x), 2, lamp)
    circuitry(s.body, 'gun', lamp, 0.6, 'rl', rows=(0.5, 6.5))

    # sleeves: pauldrons with hazard bands, plated vambraces
    sleeves(s, 'gun', 0, 12)
    plates(s.arm, 'gun', [4, 8], 'rflb')
    s.arm.rows(0, 4, 'plate').top('plate')
    chevrons(s.arm, 'plate', 'dark', 1.2, 0.35, 'rflb', rows=(0, 4))
    s.arm.rows(4, 5, 'haz')
    trim(s.arm, 'brass', 5.5, 'rflb', 0.25)
    s.arm.rows(8, 12, 'plate')
    hexmesh(s.arm, 'plate', 'dark', 1.0, 'rflb', rows=(8, 12))
    trim(s.arm, 'brass', 8.0, 'rflb', 0.25)
    s.arm.glow('f', 1, 6, lamp).glow('f', 2, 6, lamp)
    points(s.arm, 10.4, 1.6, 2.0)

    # leggings: tasset belt, hazard shins, knee lamps
    s.waist.rows(7, 12, 'gun')
    plates(s.waist, 'gun', [9.5], 'rflb')
    s.waist.rows(7, 8, 'brass')
    rivets(s.waist, 'brass', 'f', [(1, 8.6), (3.5, 8.6), (6, 8.6)], 0.45)
    s.leg.rows(0, 10, 'gun').top('gun')
    plates(s.leg, 'gun', [3, 7], 'rflb')
    s.leg.rows(4, 8, 'plate')
    hexmesh(s.leg, 'plate', 'dark', 1.1, 'rflb', rows=(4, 8))
    gem(s.leg, 'f', 2, 2.2, lamp, 1.2, 'brass', 'round', 0.9)
    s.leg.rows(8, 10, 'haz')
    chevrons(s.leg, 'dark', None, 1.0, 0.35, 'rflb', rows=(8, 10))
    trim(s.leg, 'brass', 4.0, 'rflb', 0.25)
    circuitry(s.leg, 'gun', lamp, 0.5, 'rlb', rows=(0.5, 3.5))

    # boots: armoured toe cap and a heat-sink heel
    boots(s, 'gun', 5)
    plates(s.foot, 'gun', [8], 'rflb')
    s.foot.rows(5, 7, 'plate')
    s.foot.rect('f', 0, 9, 4, 12, 'plate')
    chevrons(s.foot, 'haz', None, 0.9, 0.3, 'f', rows=(9, 12))
    trim(s.foot, 'brass', 7.0, 'rflb', 0.25)
    s.foot.glow('f', 1, 8, lamp).glow('f', 2, 8, lamp)


@armor('vane')
def vane(s):
    """The light rig: pale armour in trim panels with blue circuit lines, a lens visor, a chest core and thruster fins on the back."""
    s.mat('shell', 0xDCE1E7, shine=0.6, grit=0.1).mat('grey', 0x8B939E, shine=0.5, grit=0.1).mat('dark', 0x232830, shine=0.3, grit=0.15)
    s.mat('blue', 0x2F8FD8, shine=0.5, grit=0.1).mat('under', 0x1A1E26, grit=0.25).mat('steel', 0xA9B1BC, shine=0.7, grit=0.08).mat('white', 0xF2F4F6, grit=0.2)
    lamp = 0x5CE6FF

    # helm: a wraparound lens, a respirator mask and swept ear fins
    helm(s, 'shell', 'none')
    plates(s.head, 'shell', [4], 'rflb')
    s.head.cutpoly('f', [(0.6, 3.2), (7.4, 3.2), (6.8, 5.0), (1.2, 5.0)])
    s.head.rect('f', 0.8, 3.5, 7.2, 4.5, 'dark').glow('f', 1, 4, lamp).glow('f', 2, 4, lamp).glow('f', 3, 4, lamp).glow('f', 4, 4, lamp).glow('f', 5, 4, lamp).glow('f', 6, 4, lamp)
    s.head.rect('f', 2, 5.2, 6, 8, 'grey')
    for y in (5.9, 6.6, 7.3):
        s.head.rect('f', 2.4, y, 5.6, y + 0.3, 'dark')
    chevrons(s.head, 'shell', 'blue', 1.2, 0.3, 'f', rows=(0.4, 3))
    circuitry(s.head, 'shell', lamp, 0.8, 'rlb', rows=(0.5, 7.5))
    trim(s.head, 'steel', 3.0, 'rlb', 0.25)
    s.hat.top('blue', 0, 3.2, 0, 4.8, 8).rect('b', 2.6, 0, 5.4, 7, 'shell').rect('r', 2.4, 0, 5.6, 4, 'blue').rect('l', 2.4, 0, 5.6, 4, 'blue')
    points(s.hat, 6.5, 1.5, 1.4, 'b')

    # harness: a slim chest with a lit core, trim panels and a dark undersuit
    torso(s, 'shell')
    plates(s.body, 'shell', [5], 'rflb')
    s.body.rows(7, 12, 'under')
    weave(s.body, 'under', 1.0, 'rflb')
    s.body.rect('f', 2, 0, 6, 7, 'shell')
    s.body.rect('f', 0, 0, 2, 7, 'grey').rect('f', 6, 0, 8, 7, 'grey')
    engraving(s.body, 'shell', None, 0.5, 'border', 'f', rows=(0, 7))
    gem(s.body, 'f', 4, 3.0, lamp, 2.2, 'steel', 'diamond', 1.0)
    chevrons(s.body, 'shell', 'blue', 1.4, 0.3, 'f', rows=(4.6, 7))
    s.body.rect('f', 3.6, 0, 4.4, 1.6, 'blue')
    trim(s.body, 'steel', 7.0, 'rflb', 0.3)
    s.body.rect('f', 0, 7, 8, 8, 'grey')
    rivets(s.body, 'steel', 'f', [(0.8, 0.8), (7.2, 0.8), (0.8, 6.2), (7.2, 6.2)], 0.45)
    s.body.rect('b', 1, 0, 7, 7, 'grey')
    circuitry(s.body, 'grey', lamp, 1.1, 'b', rows=(0.5, 7))
    for x in (1, 6):
        s.body.rect('b', x, 7.4, x + 1, 9, 'dark').glow('b', x, 8, lamp)
    circuitry(s.body, 'shell', lamp, 0.6, 'rl', rows=(0.5, 6.5))

    # sleeves: short shoulder shells over bare dark arms, banded gauntlets
    sleeves(s, 'under', 0, 12)
    weave(s.arm, 'under', 1.0)
    s.arm.rows(0, 5, 'shell').top('shell')
    chevrons(s.arm, 'shell', 'blue', 1.2, 0.3, 'rflb', rows=(0, 4))
    trim(s.arm, 'steel', 5.0, 'rflb', 0.3)
    s.arm.rows(8, 12, 'grey')
    plates(s.arm, 'grey', [10], 'rflb')
    trim(s.arm, 'blue', 8.0, 'rflb', 0.3)
    s.arm.glow('f', 1, 9, lamp).glow('f', 2, 9, lamp)
    points(s.arm, 10.4, 1.6, 2.0)

    # leggings: a light belt skirt with panels, thigh plates and lit knee guards
    s.waist.rows(7, 12, 'under')
    weave(s.waist, 'under', 1.0)
    s.waist.rows(7, 8, 'steel')
    s.waist.rect('f', 2, 8, 6, 11, 'shell')
    chevrons(s.waist, 'shell', 'blue', 1.2, 0.3, 'f', rows=(8, 11))
    s.leg.rows(0, 10, 'under').top('under')
    weave(s.leg, 'under', 1.0)
    s.leg.rows(0, 5, 'shell')
    plates(s.leg, 'shell', [2.5], 'rflb')
    gem(s.leg, 'f', 2, 3.4, lamp, 1.2, 'steel', 'diamond', 0.8)
    s.leg.rows(5, 6, 'steel')
    s.leg.rows(6, 10, 'grey')
    circuitry(s.leg, 'grey', lamp, 0.7, 'rlb', rows=(6, 10))
    trim(s.leg, 'blue', 6.0, 'rflb', 0.3)

    # boots: light shoes with a lit heel stripe
    boots(s, 'shell', 6)
    s.foot.rows(6, 8, 'grey')
    s.foot.rect('f', 0, 9, 4, 12, 'grey')
    chevrons(s.foot, 'shell', 'blue', 0.9, 0.3, 'f', rows=(9, 12))
    trim(s.foot, 'steel', 8.0, 'rflb', 0.3)
    s.foot.glow('f', 1, 8, lamp).glow('f', 2, 8, lamp)

    # fins: two swept thruster blades on the back, each with a lit edge and a vent row
    wings(s, 'shell', 'bat', 'under', 'steel')
    plates(s.wing, 'shell', [5, 10, 15], 'b')
    chevrons(s.wing, 'shell', 'blue', 1.6, 0.35, 'b', rows=(2, 17))
    circuitry(s.wing, 'shell', lamp, 0.9, 'b', rows=(1, 18))
    trim(s.wing, 'blue', 0.5, 'bf', 0.5)
    s.wing.rect('b', 0, 0, 1.2, 14, 'grey')
    for y in (3, 6, 9, 12):
        s.wing.glow('b', 1, y, lamp)
    weave(s.wing, 'under', 1.0, 'f')
