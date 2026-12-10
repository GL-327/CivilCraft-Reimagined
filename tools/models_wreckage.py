"""The wreckage of the tunnel: ring plating, aperture leaves, coolant lines and the kit of the crew sent to close it. Heavy
industrial metal with hazard paint and a thin rim of light where a part still thinks it is holding something open. Held things
stand upright with the middle at x 8, z 8. Helmets face north (z 0)."""

import math

from models import *  # noqa: F401,F403


def _pt(cx, cy, r, deg):
    return cx + r * math.cos(math.radians(deg)), cy + r * math.sin(math.radians(deg))


def iris(m, cx, cy, r, z=8.0, leaves=8, tex='steel', core='iris_flow', edge=None):
    """Overlapping leaves round a lit hole, each laid across the radius at a slant like the blades of a camera iris."""
    for i in range(leaves):
        a = 360.0 * i / leaves
        x, y = _pt(cx, cy, r * 0.62, a)
        m.rbox(x, y, z + 0.25 * (i % 2), r * 0.8, r * 0.3, 0.5, tex, 'z', a + 58)
        if edge:
            m.rbox(x, y, z + 0.25 * (i % 2) + 0.28, r * 0.78, r * 0.07, 0.1, edge, 'z', a + 58)
    m.gem(cx, cy, r * 0.5, 0.8, core, zc=z + 0.45, glow=True)


def bolts(m, centre, r, count, z, tex='silver', size=0.8, start=0.0):
    for i in range(count):
        x, y = _pt(centre[0], centre[1], r, start + 360.0 * i / count)
        m.gem(x, y, size, 0.4, tex, zc=z)


# ------------------------------------------------------------------ the weapons

@model('twin_aperture', grip=(8, 3))
def twin_aperture(m):
    # A pole with a camera-iris ring on the end and a smaller one on the butt: two apertures on one staff. The big one is lit.
    m.rod(8, -9, 16, 1.9, 'dark_iron')
    for a, b in ((-8.4, -5.4), (-0.6, 2.2), (10.6, 13.4)):
        m.rod(8, a, b, 2.5, 'hazard_stripe')
    m.rod(8, 3.4, 9.6, 2.4, 'wrap_black')
    m.rod(8, -10.4, -9, 3.2, 'ring_steel')
    m.ring(8, -12.4, 2.5, 1.0, 1.8, 'ring_steel', 10)
    iris(m, 8, -12.4, 2.3, z=8.0, leaves=6, edge='silver')
    # the clamp that holds the big ring: two arms
    m.box(6.2, 15.6, 6.6, 9.8, 17.4, 9.4, 'riveted_iron')
    for s in (-1, 1):
        m.beam((8 + s * 1.2, 16.8, 8), (8 + s * 5.2, 19.2, 8), 1.3, 1.8, 'ring_steel')
    cy = 22.6
    m.ring(8, cy, 6.8, 1.6, 2.8, 'ring_steel', 14)
    m.ring(8, cy, 5.6, 0.5, 1.3, 'silver', 12)
    m.ring(8, cy, 7.9, 0.35, 0.6, 'rim_light', 12, glow=True)
    iris(m, 8, cy, 5.4, z=8.1, leaves=8, tex='steel', core='iris_flow')
    for a in (45, 135, 225, 315):
        x, y = _pt(8, cy, 6.8, a)
        m.box(x - 0.9, y - 0.9, 6.7, x + 0.9, y + 0.9, 9.3, 'hazard_stripe')
    bolts(m, (8, cy), 6.8, 8, 9.45, start=22.5)
    # the second aperture of the pair stands behind and to one side, tilted a little out of the first
    m.ring(14.2, 27.0, 3.3, 1.0, 1.6, 'ring_steel', 12, zc=5.6)
    m.ring(14.2, 27.0, 4.0, 0.3, 0.5, 'rim_light', 12, zc=5.6, glow=True)
    iris(m, 14.2, 27.0, 2.8, z=5.6, leaves=6, tex='blued_steel')
    m.chain([(10.8, 19.0), (12.8, 21.6), (14.0, 23.6)], 'wrap_black', link=1.4, thick=0.5, zc=6.4)
    for x, y0 in ((4.8, 9.4), (11.4, 8.4)):
        m.box(x, y0, 8.2, x + 0.7, y0 + 5.4, 8.5, 'hazard_stripe')


@model('door_cutter', grip=(8, 2))
def door_cutter(m):
    # A cutting torch from the crew's kit: a blade of cold light on a heavy body, a gas tank strapped to the side.
    m.rod(8, -4, 7, 2.4, 'crew_enamel')
    for y in (-3, 0, 3, 6):
        m.rod(8, y, y + 0.9, 2.9, 'wrap_black')
    m.rod(8, -5.4, -4, 3.3, 'steel')
    m.gem(8, -6.6, 2.4, 2.6, 'hazard_stripe')
    m.bar(9.2, 3.4, 11.6, 0.2, 0.7, 1.0, 'brass')
    m.box(5.6, 7, 6.2, 10.4, 12, 9.8, 'riveted_iron')
    m.box(5.2, 11, 6.0, 10.8, 12.4, 10, 'hazard_stripe')
    for i in range(4):
        m.box(5.9 + i * 1.0, 8, 5.9, 6.5 + i * 1.0, 10.6, 6.2, 'coal')
    m.box(4.4, 7.4, 7.2, 5.6, 11.6, 8.8, 'scorched_plate')
    m.box(6.8, 12.4, 6.8, 9.2, 14.0, 9.2, 'brass')
    m.box(7.2, 14, 7.2, 8.8, 15, 8.8, 'silver')
    # the blade: a sheet of rim light with a white core and sparks thrown off it
    m.blade(14.8, 29.5, 3.2, 0.8, 1.2, 'rim_light', steps=8, edge='silver')
    m.slab(7.55, 15.2, 8.45, 28.4, 1.5, 'energy_white', glow=True)
    for x, y in ((5, 18), (11.4, 21), (4.4, 24.5), (12.2, 26.6), (6, 29.4)):
        m.gem(x, y, 0.9, 0.5, 'energy_amber', glow=True)
    # the tank, with a valve and a gauge, and a hose up to the head
    m.rod(13, -1, 9, 3.0, 'crew_enamel')
    m.rod(13, 9, 10, 3.4, 'steel').rod(13, -2, -1, 3.4, 'steel')
    m.rod(13, 1, 2.2, 3.5, 'hazard_stripe').rod(13, 5.5, 6.7, 3.5, 'hazard_stripe')
    m.box(12.2, 10, 7.4, 13.8, 11.2, 8.6, 'brass')
    m.gem(13, 12.2, 1.8, 1.0, 'silver')
    m.ring(13, 3.8, 1.2, 0.4, 0.5, 'silver', 8, zc=9.7)
    m.gem(13, 3.8, 1.2, 0.3, 'energy_amber', zc=9.55, glow=True)
    m.chain([(13, 12.8), (13.8, 14.4), (11.6, 15.4), (8.8, 13.4)], 'wrap_black', link=1.4, thick=0.5, zc=8.0)
    m.path([(5.4, 9), (3.4, 10.6), (2.6, 13), (3.6, 15.6)], 0.9, 1.2, 'steel', taper=0.6)
    m.box(10.4, 8.0, 7.2, 11.4, 10.8, 8.8, 'scorched_plate')
    for y in (8.6, 9.8):
        m.gem(10.9, y, 0.7, 0.3, 'energy_amber', zc=8.95, glow=True)
    m.slab(6.4, 5.0, 9.6, 5.8, 3.0, 'ring_steel')


@model('holdopen_pike', grip=(8, 2))
def holdopen_pike(m):
    # A spreader collar on a pole: two halves of a ring pushed apart by jacks, and the light that is still inside the gap.
    m.rod(8, -12, 20, 1.8, 'dark_iron')
    for a, b in ((-11.4, -8.4), (3.6, 6.4), (14, 16.8)):
        m.rod(8, a, b, 2.4, 'hazard_stripe')
    m.rod(8, -7.4, -0.6, 2.4, 'wrap_black')
    m.rod(8, 8, 12, 2.3, 'wrap_black')
    m.rod(8, -12.8, -11.4, 3.2, 'steel')
    m.spike(8, -12.8, 8, -15, 2.2, 'steel', 2.2, 4)
    cy = 21.0
    for s in (-1, 1):
        shift = s * 1.8
        a0, a1 = (95, 265) if s < 0 else (-85, 85)
        m.arc(8 + shift, cy, 5.2, a0, a1, 2.2, 3.2, 'ring_steel', 8)
        m.arc(8 + shift, cy, 6.4, a0, a1, 0.4, 1.0, 'rim_light', 8, glow=True)
        m.arc(8 + shift, cy, 3.9, a0, a1, 0.35, 1.2, 'silver', 6)
        for k in (-2, 0, 2):
            x, y = _pt(8 + shift, cy, 5.2, 180 * (s < 0) + k * 28)
            m.box(x - 0.8, y - 0.8, 6.6, x + 0.8, y + 0.8, 9.4, 'hazard_stripe')
    m.slab(5.4, cy - 4.4, 10.6, cy + 4.4, 0.7, 'rim_light', glow=True)
    for y in (cy - 3.4, cy, cy + 3.4):
        m.box(3.2, y - 0.8, 6.9, 7.0, y + 0.8, 9.1, 'crew_enamel')
        m.box(7.0, y - 0.45, 7.55, 12.8, y + 0.45, 8.45, 'silver')
        m.box(11.6, y - 0.9, 6.8, 13.0, y + 0.9, 9.2, 'brass')
    m.box(6.4, 15.6, 6.6, 9.6, 18.0, 9.4, 'riveted_iron')
    for s in (-1, 1):
        m.beam((8 + s * 1.0, 17.4, 8), (8 + s * 3.8, 20.2, 8), 1.1, 1.6, 'ring_steel')
    m.box(5.6, 26.4, 6.8, 10.4, 27.6, 9.2, 'riveted_iron')
    m.spike(8, 27.6, 8, 31.8, 2.6, 'steel', 2.2, 5)
    m.spike(8, 27.6, 8, 31.8, 0.9, 'rim_light', 2.8, 5, glow=True)
    bolts(m, (8, cy), 6.6, 8, 9.5, start=10)
    for x, y in ((5.0, 9.6), (11.2, 14.4)):
        m.box(x, y, 8.3, x + 0.8, y + 3.6, 8.6, 'hazard_stripe')
    m.chain([(9.2, 15.4), (10.6, 13.0), (10.0, 10.6)], 'wrap_black', link=1.3, thick=0.5, zc=7.0)


@model('coolant_bow', kind='bow', grip=(3.2, 8), scale=0.66)
def coolant_bow(m):
    upper = [(3.2, 10.4), (3.8, 14.4), (5.3, 18.4), (7.2, 21.9), (8.9, 24.6)]
    lower = [(x, 16 - y) for x, y in upper]
    for limb in (upper, lower):
        m.path(limb, 1.9, 1.5, 'coolant_pipe', taper=0.55)
        m.path([(x + 0.7, y) for x, y in limb], 0.5, 1.9, 'steel', taper=0.6)
        for x, y in limb[1:4]:
            m.gem(x, y, 2.6, 2.1, 'steel')
        for k, (x, y) in enumerate(limb[1:4]):
            m.spike(x - 0.8, y, x - 3.6 + k * 0.4, y + (2.4 if limb is upper else -2.4), 1.0, 'ice', 1.0, 3)
        m.gem(limb[-1][0], limb[-1][1], 1.5, 1.8, 'energy_blue', glow=True)
    m.slab(1.7, 4.6, 4.7, 11.4, 3.6, 'ring_steel')
    m.slab(1.5, 4.2, 4.9, 5.2, 3.8, 'hazard_stripe').slab(1.5, 10.8, 4.9, 11.8, 3.8, 'hazard_stripe')
    m.slab(2.6, 5.6, 3.6, 10.4, 4.0, 'wrap_black', zc=8.0)
    m.gem(3.2, 8, 1.8, 4.4, 'brass')
    for zc in (10.6, 5.4):
        m.rod(4.4, 4.2, 11.8, 1.9, 'crew_enamel', zc=zc)
        m.rod(4.4, 3.6, 4.4, 2.3, 'steel', zc=zc).rod(4.4, 11.6, 12.4, 2.3, 'steel', zc=zc)
        m.rod(4.4, 6.4, 7.4, 2.4, 'hazard_stripe', zc=zc)
        m.chain([(4.4, 12.6), (5.2, 14.6), (6.0, 16.4)], 'wrap_black', link=1.3, thick=0.5, zc=zc)
        m.chain([(4.4, 3.4), (5.2, 1.4), (6.0, -0.4)], 'wrap_black', link=1.3, thick=0.5, zc=zc)
    m.ring(4.4, 9.4, 0.8, 0.3, 0.4, 'silver', 8, zc=11.7)
    m.gem(4.4, 9.4, 0.8, 0.3, 'energy_amber', zc=11.55, glow=True)
    m.box(4.6, 7.4, 6.8, 6.4, 8.6, 9.2, 'brass')
    m.slab(6.4, 7.7, 8.6, 8.3, 0.7, 'rim_light', glow=True)
    m.slab(8.7, -8.4, 9.1, 24.4, 0.4, 'coolant_flow', glow=True)
    m.teeth(2.2, 4.4, 2.2, 11.6, 5, 1.0, 'ice', side=-1)


@model('ring_cleaver', grip=(8, 0))
def ring_cleaver(m):
    # An axe whose head is a segment of the great ring: flanged, bolted, a rim of light along the edge and one end torn off.
    m.rod(8, -8, 16, 2.0, 'dark_iron')
    for a, b in ((-7.6, -5.2), (3.4, 5.8)):
        m.rod(8, a, b, 2.7, 'hazard_stripe')
    m.rod(8, -3.6, 3.0, 2.6, 'wrap_black')
    m.rod(8, -9.4, -8, 3.2, 'steel')
    m.ring(8, -11.8, 2.2, 0.6, 0.9, 'steel', 8)
    cx, cy, R = 8, 2.0, 15.5
    m.arc(cx, cy, R, 38, 126, 3.8, 3.0, 'ring_steel', 14)
    m.arc(cx, cy, R - 2.3, 36, 128, 1.0, 3.8, 'scorched_plate', 14)
    m.arc(cx, cy, R + 2.1, 40, 124, 0.9, 3.6, 'riveted_iron', 14)
    m.arc(cx, cy, R + 2.9, 41, 123, 0.5, 1.0, 'rim_light', 14, glow=True)
    for a in range(48, 122, 12):
        x, y = _pt(cx, cy, R, a)
        m.gem(x, y, 0.9, 0.4, 'silver', zc=9.6)
    for a in (40, 126):
        x, y = _pt(cx, cy, R, a)
        m.rbox(x, y, 8, 4.4, 1.9, 3.4, 'hazard_stripe', 'z', a + 90)
    for k, a in enumerate((126, 120, 114)):
        x, y = _pt(cx, cy, R + 1.6, a)
        m.spike(x, y, x - 1.2, y + 2.2 + k * 0.7, 1.0, 'steel', 1.4, 3)
    for a in (56, 108):
        x, y = _pt(cx, cy, R - 2.4, a)
        m.beam((8, 12.4, 8), (x, y, 8), 1.1, 1.5, 'riveted_iron')
    m.beam((8, 12.6, 8), (8, 16.2, 8), 1.4, 1.8, 'riveted_iron')
    m.box(5.6, 8.6, 6.8, 10.4, 12.4, 9.2, 'crew_enamel')
    m.box(5.4, 9.8, 6.7, 10.6, 10.8, 9.3, 'hazard_stripe')
    m.gem(8, 11.4, 1.1, 0.5, 'energy_amber', zc=9.35, glow=True)
    m.rod(8, 12.4, 14.4, 2.8, 'riveted_iron')
    for x in (6.4, 9.6):
        m.gem(x, 13.4, 0.8, 0.4, 'silver', zc=9.5)


@model('closing_charge', grip=(8, 0))
def closing_charge(m):
    # A wide breaching blade with three charge canisters on its flat and a funnel for a point: everything it touches is drawn in.
    m.rod(8, -6.5, 4, 2.3, 'wrap_black')
    for y in (-5.4, -2, 1.4):
        m.rod(8, y, y + 0.6, 2.8, 'brass')
    m.rod(8, -7.9, -6.5, 3.4, 'steel')
    m.gem(8, -9.2, 2.6, 2.6, 'hazard_stripe')
    m.box(2.6, 4, 6.6, 13.4, 5.6, 9.4, 'riveted_iron')
    for x in (3.0, 11.4):
        m.box(x, 3.6, 6.4, x + 1.6, 6.0, 9.6, 'hazard_stripe')
    m.blade(5.6, 24, 4.8, 2.2, 1.4, 'ring_steel', steps=9, edge='scorched_plate')
    m.slab(7.1, 6.4, 8.9, 17, 1.7, 'hazard_stripe')
    for x in (6.0, 8.0, 10.0):
        m.rod(x, 6.6, 13.0, 1.5, 'crew_enamel', zc=9.8)
        m.rod(x, 13.0, 13.8, 1.7, 'brass', zc=9.8)
        m.rod(x, 8.4, 9.2, 1.8, 'hazard_stripe', zc=9.8)
        m.gem(x, 11.0, 0.9, 0.4, 'energy_amber', zc=10.65, glow=True)
    m.chain([(6.0, 13.8), (7.0, 15.4), (9.0, 15.4), (10.0, 13.8)], 'wrap_black', link=1.2, thick=0.45, zc=10.2)
    m.cone(8, 24, 28.2, 3.4, 0.5, 'steel', steps=6, facets=8)
    m.cone(8, 24.2, 27.4, 3.9, 1.0, 'iris_flow', steps=4, facets=8, glow=True)
    m.gem(8, 29.4, 1.8, 1.8, 'iris_flow', glow=True)
    m.gem(8, 29.4, 3.2, 0.3, 'rim_light', glow=True)
    for s in (-1, 1):
        for k, y in enumerate((9.5, 14.0, 18.5)):
            w = 2.4 - k * 0.45
            m.beam((8 + s * w, y, 8), (8 + s * (w - 0.9), y + 3.4, 8), 0.4, 1.0, 'rim_light', glow=True)
        m.box(8 + s * 5.4, 3.2, 7.2, 8 + s * 6.2, 7.0, 8.8, 'scorched_plate')
    for x in (3.6, 12.4):
        m.gem(x, 4.8, 0.8, 0.3, 'silver', zc=9.5)
    for k in range(5):
        m.box(7.0 + k * 0.45, 5.8, 9.5, 7.3 + k * 0.45, 6.4, 9.6, 'energy_red')


# ------------------------------------------------------------------ helmets

@model('crewseal_helmet', kind='helmet')
def crewseal_helmet(m):
    # The closure crew's sealed suit: orange enamel, a hazard band, an amber visor, a respirator and a lamp on the crown.
    m.box(0.5, 4.6, 0.5, 15.5, 13.6, 15.5, 'crew_enamel')
    m.cone(8, 13.6, 16.2, 7.4, 3.4, 'crew_enamel', steps=4)
    m.box(1.0, 1.2, 1.0, 15.0, 4.8, 15.0, 'scorched_plate')
    m.box(0.2, 11.4, 0.2, 15.8, 12.6, 15.8, 'hazard_stripe')
    m.box(0.3, 4.4, 0.3, 15.7, 5.2, 15.7, 'steel')
    # the visor: amber glass in a steel frame with a lit slit across it
    m.box(2.2, 5.6, -0.2, 13.8, 11.0, 0.8, 'steel')
    m.box(2.8, 6.2, -0.5, 13.2, 10.4, 0.6, 'glass_amber')
    m.box(3.4, 7.6, -0.6, 12.6, 8.8, 0.3, 'energy_amber', glow=True)
    m.box(7.5, 6.2, -0.7, 8.5, 10.4, 0.2, 'dark_iron')
    for x, y in ((2.2, 5.6), (13.8, 5.6), (2.2, 11.0), (13.8, 11.0)):
        m.gem(x, y, 1.0, 0.5, 'silver', zc=-0.1)
    # respirator and filter cans
    m.box(5.2, 1.4, -1.8, 10.8, 5.0, 0.4, 'riveted_iron')
    for i in range(4):
        m.box(5.6, 1.8 + i * 0.8, -2.0, 10.4, 2.2 + i * 0.8, -1.7, 'coal')
    for x in (2.2, 13.8):
        m.cone(x, 1.4, 5.6, 1.7, 1.7, 'steel', zc=-0.8, steps=3)
        m.box(x - 1.9, 3.0, -2.7, x + 1.9, 3.9, 1.1, 'hazard_stripe')
    m.chain([(2.2, 1.0), (3.4, -0.4), (8, -0.8), (12.6, -0.4), (13.8, 1.0)], 'wrap_black', link=1.5, thick=0.55, zc=15.8)
    # crown lamp, vents, antenna and comm pods
    m.box(5.8, 16.0, 4.4, 10.2, 17.4, 9.6, 'riveted_iron')
    m.box(6.4, 16.3, 3.8, 9.6, 17.1, 4.5, 'energy_white', glow=True)
    for i in range(4):
        m.box(3.0 + i * 3.0, 13.5, 8, 3.8 + i * 3.0, 14.1, 14.6, 'coal')
    m.rod(13.6, 13.6, 21, 0.55, 'steel', zc=12)
    m.gem(13.6, 21.4, 0.9, 0.9, 'energy_red', zc=12, glow=True)
    for x in (-0.9, 15.2):
        m.box(x, 6.4, 4.4, x + 1.7, 10.6, 10.6, 'riveted_iron')
        m.gem(x + 0.85, 8.5, 0.9, 1.9, 'energy_amber', zc=7.5, glow=True)
    m.box(2.0, 2.0, 14.6, 14.0, 10.6, 15.9, 'ring_steel')
    for k in range(3):
        m.box(5.4 + k * 2.0, 5.0, 15.9, 6.2 + k * 2.0, 8.2, 16.1, 'energy_amber', glow=True)
    for x in (4.6, 11.4):
        m.rod(x, 11.8, 13.6, 0.8, 'silver', zc=0.0)
    for x in (1.6, 14.4):
        m.rod(x, 5.4, 11.4, 0.7, 'steel', zc=0.0)
    m.box(1.0, 9.6, 0.0, 3.0, 10.4, 0.5, 'hazard_stripe')
    m.box(13.0, 9.6, 0.0, 15.0, 10.4, 0.5, 'hazard_stripe')


@model('ringplate_helmet', kind='helmet')
def ringplate_helmet(m):
    # Ring plating cut into a helm, with a rim of light for a visor and a ring segment standing up behind like a crest.
    m.box(0.6, 3.4, 0.8, 15.4, 12.6, 15.4, 'ring_steel')
    m.cone(8, 12.6, 16.0, 7.4, 3.6, 'ring_steel', steps=4)
    m.box(0.3, 9.6, 0.5, 15.7, 10.6, 15.7, 'scorched_plate')
    m.box(0.3, 3.2, 0.5, 15.7, 4.0, 15.7, 'riveted_iron')
    m.box(2.0, 6.0, -0.3, 14.0, 8.2, 0.7, 'coal')
    m.box(2.6, 6.6, -0.5, 13.4, 7.6, 0.3, 'rim_light', glow=True)
    m.box(3.4, 6.9, -0.6, 12.6, 7.3, 0.1, 'energy_white', glow=True)
    m.box(7.2, 3.6, -0.3, 8.8, 9.8, 0.6, 'steel')
    for s, x in ((-1, 2.0), (1, 14.0)):
        m.box(x - 1.1, 4.2, 0.0, x + 1.1, 9.4, 0.8, 'riveted_iron')
        m.gem(x, 5.2, 1.1, 0.4, 'silver', zc=-0.2)
    # chevrons on the brow, like the marks painted on a floor
    for k in range(3):
        y = 10.9 + k * 0.0
        m.rbox(5.6 + k * 2.4, y + 0.2, 0.3, 2.0, 0.8, 0.4, 'hazard_stripe', 'z', 35 * (1 if k % 2 else -1))
    # cheek apertures: little irises that open on each side
    for x in (-0.3, 16.3):
        m.ring(x, 7.2, 1.7, 0.6, 0.7, 'silver', 8, zc=7.4, plane='yz')
        m.box(x - 0.4, 6.4, 6.6, x + 0.4, 8.0, 8.2, 'iris_flow', glow=True)
    m.box(-0.6, 3.6, 3.4, 0.6, 9.4, 12.4, 'riveted_iron')
    m.box(15.4, 3.6, 3.4, 16.6, 9.4, 12.4, 'riveted_iron')
    m.box(3.0, 0.8, 0.4, 13.0, 3.4, 1.8, 'ring_steel')
    for i in range(5):
        m.box(3.6 + i * 2.0, 1.2, 0.2, 4.2 + i * 2.0, 3.0, 0.5, 'coal')
    # the ring segment behind the head, with a lit edge, bolts and a torn end
    cx, cy, zc = 8, 4.6, 16.6
    m.arc(cx, cy, 11.6, 32, 148, 2.4, 1.8, 'ring_steel', 11, zc=zc)
    m.arc(cx, cy, 13.0, 34, 146, 0.5, 1.0, 'rim_light', 11, zc=zc, glow=True)
    m.arc(cx, cy, 10.0, 32, 148, 0.7, 2.2, 'scorched_plate', 11, zc=zc)
    for a in range(44, 140, 16):
        x, y = _pt(cx, cy, 11.6, a)
        m.gem(x, y, 0.9, 0.4, 'silver', zc=zc - 1.0)
    for a in (32, 148):
        x, y = _pt(cx, cy, 11.6, a)
        m.rbox(x, y, zc, 3.6, 1.8, 2.2, 'hazard_stripe', 'z', a + 90)
    for s in (-1, 1):
        m.beam((8 + s * 3.0, 11.8, 15.4), (8 + s * 5.2, 14.4, 16.4), 1.0, 1.3, 'riveted_iron', plane='xy')
    m.fin(0.6, 13.2, 0.6, 17.4, 3.4, 'steel', depth=0.8, sweep=0.5, steps=4, side=-1, zc=4.0)
    m.fin(15.4, 13.2, 15.4, 17.4, 3.4, 'steel', depth=0.8, sweep=0.5, steps=4, side=1, zc=4.0)
    m.gem(8, 16.4, 1.6, 0.8, 'iris_flow', zc=1.2, glow=True)
    m.rod(8, 14.2, 15.4, 1.8, 'hazard_stripe', depth=0.8, zc=0.8)


# ------------------------------------------------------------------ armour icons, relics and parts

icons('crewseal', pieces=('chestplate', 'leggings', 'boots'), main='crew_enamel', trim='hazard_stripe', dark='dark_iron', accent='steel', lit='energy_amber',
      arms='pads', front='plate', legs='full', boots='tall')
icons('ringplate', pieces=('chestplate', 'leggings', 'boots'), main='ring_steel', trim='riveted_iron', dark='coal', accent='silver', lit='rim_light',
      arms='pads', front='ribs', legs='kilt', boots='boots')

charm('crew_tag', 'hazard_stripe', 'steel', accent='crew_enamel', glow='energy_amber', style='tag')
charm('held_rim', 'ring_steel', 'silver', accent='scorched_plate', glow='rim_light', style='disc')
plate('ring_plating', 'ring_steel', trim='riveted_iron', accent='hazard_stripe', style='sheet')
shard('aperture_leaf', 'steel', trim='silver', glow='iris_flow', count=3, style='splinter')
vial('coolant_line', 'coolant_pipe', 'steel', accent='hazard_stripe', glow='coolant_flow', style='tall', glass='glass_blue')
orb('held_light', 'glass', trim='riveted_iron', glow='rim_light', size=8, style='ringed')
plate('hazard_tape', 'hazard_stripe', trim='steel', accent='coal', style='disc')
