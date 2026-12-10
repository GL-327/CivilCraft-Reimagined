"""Late-issue field hardware from Division 13 and above: gunmetal plate, status lights, heat sinks, cable runs, stencilled marks.
Held things stand upright with the middle at x 8, z 8. Helmets face north (z 0).
Each weapon has its own glow so it can be told apart in a hotbar: rail white, spade amber, splice green, shieldwall cyan,
tagline magenta, redline red."""

import math

from models import *  # noqa: F401,F403


def lamps(m, x, ys, z, tex, size=0.7, glow=True, depth=0.5):
    """A column of small status lights on a face."""
    for y in ys:
        m.box(x - size / 2, y, z - depth / 2, x + size / 2, y + size, z + depth / 2, tex, glow=glow)


def studs(m, spots, z0, z1, tex='brass', size=0.6):
    """Rivet heads on both faces: spots are (x, y), z0 and z1 the two face planes."""
    for x, y in spots:
        for z in (z0, z1):
            m.box(x - size / 2, y - size / 2, z - 0.15, x + size / 2, y + size / 2, z + 0.15, tex)


def hazard(m, x0, x1, y0, y1, z, depth=0.5, step=1.6, on='enamel_orange', off='enamel_black'):
    """Warning stripes: alternating blocks along x."""
    n = max(1, int((x1 - x0) / step))
    for i in range(n):
        m.box(x0 + i * step, y0, z - depth / 2, x0 + (i + 1) * step, y1, z + depth / 2, on if i % 2 == 0 else off)


# ------------------------------------------------------------------ rail

@model('spindle_rail', grip=(8, 2))
def spindle_rail(m):
    # grip and pommel with a stencil plate
    m.box(6.7, -6, 6.7, 9.3, 3.2, 9.3, 'wrap_black')
    for y in (-4.6, -2.4, -0.2, 2.0):
        m.box(6.4, y, 6.4, 9.6, y + 0.5, 9.6, 'steel')
    m.box(6.2, -7.2, 6.2, 9.8, -5.8, 9.8, 'dark_iron')
    m.box(7, -7.8, 7, 9, -7.2, 9, 'energy_white', glow=True)
    # trigger guard
    m.arc(8, 3.4, 2.6, 180, 360, 0.6, 1.2, 'dark_iron', segs=5, plane='yz', zc=8.0)
    # receiver: panelled body, status strip, bolts
    m.box(4.8, 3.2, 5.0, 11.2, 11.6, 11.0, 'tech_panel')
    m.box(4.4, 3.8, 5.4, 4.8, 11.0, 10.6, 'dark_iron').box(11.2, 3.8, 5.4, 11.6, 11.0, 10.6, 'dark_iron')
    m.box(4.6, 11.4, 5.2, 11.4, 12.4, 10.8, 'steel')
    m.box(5.2, 3.0, 5.2, 10.8, 3.8, 10.8, 'steel')
    for z in (4.8, 11.2):
        m.box(5.6, 9.2, z - 0.2, 10.4, 10.2, z + 0.2, 'energy_white', glow=True)
        lamps(m, 6.0, (5.0, 6.6), z, 'energy_blue', 0.8)
        lamps(m, 10.0, (5.0, 6.6), z, 'energy_amber', 0.8)
    studs(m, [(5.4, 3.8), (10.6, 3.8), (5.4, 11.0), (10.6, 11.0)], 4.85, 11.15)
    # the two rails and the lit channel between them
    m.box(5.6, 12.4, 6.4, 7.3, 27.4, 9.6, 'blued_steel')
    m.box(8.7, 12.4, 6.4, 10.4, 27.4, 9.6, 'blued_steel')
    m.box(5.8, 12.4, 6.2, 6.4, 27.0, 9.8, 'steel').box(9.6, 12.4, 6.2, 10.2, 27.0, 9.8, 'steel')
    m.box(7.3, 12.4, 7.0, 8.7, 27.8, 9.0, 'energy_white', glow=True)
    # field coils wound round the rails
    for y in (13.8, 17.2, 20.6, 24.0):
        m.box(5.0, y, 5.8, 11.0, y + 1.5, 10.2, 'copper')
        m.box(5.0, y + 0.45, 5.6, 11.0, y + 1.05, 10.4, 'energy_blue', glow=True)
        m.box(4.8, y - 0.2, 5.6, 5.2, y + 1.7, 10.4, 'dark_iron').box(10.8, y - 0.2, 5.6, 11.2, y + 1.7, 10.4, 'dark_iron')
    # muzzle: split brake with two prongs and a lit ring
    m.spike(5.8, 26.4, 4.8, 31.8, 1.8, 'steel', 2.4, 4)
    m.spike(10.2, 26.4, 11.2, 31.8, 1.8, 'steel', 2.4, 4)
    m.ring(8, 29.6, 2.4, 0.5, 0.6, 'energy_white', 8, glow=True, zc=8.0)
    m.gem(8, 27.8, 1.5, 1.4, 'brass')
    # capacitor pack and its cable run
    m.box(1.8, 4.6, 5.4, 4.6, 14.4, 10.6, 'riveted_iron')
    m.box(1.4, 4.2, 5.2, 4.9, 5.4, 10.8, 'dark_iron').box(1.4, 13.8, 5.2, 4.9, 14.8, 10.8, 'dark_iron')
    for k, y in enumerate((6.4, 8.8, 11.2)):
        m.box(2.4, y, 5.1, 4.0, y + 1.3, 5.5, 'energy_blue', glow=True)
        m.box(2.4, y, 10.5, 4.0, y + 1.3, 10.9, 'energy_blue', glow=True)
    m.beam((3.2, 14.6, 8), (5.4, 17.6, 8), 0.8, 0.8, 'wrap_cord')
    m.beam((5.4, 17.6, 8), (5.2, 13.0, 8), 0.7, 0.7, 'wrap_cord')
    # optic: a short tube on the right with a lens and a lamp
    m.box(11.6, 7.4, 6.6, 12.4, 12.8, 9.4, 'dark_iron')
    m.box(12.4, 7.0, 6.2, 14.6, 14.4, 9.8, 'enamel_black')
    m.box(12.1, 14.4, 6.4, 14.9, 15.4, 9.6, 'steel')
    m.box(12.6, 14.6, 6.9, 14.4, 15.0, 9.1, 'glass_blue', glow=True)
    m.box(13.0, 6.2, 7.0, 14.0, 7.0, 9.0, 'steel')
    # heat fins down the left rail
    m.teeth(5.6, 13, 5.6, 26, 5, 1.4, 'steel', side=1, depth=2.0)
    # stencilled mark on the receiver
    for x in (5.6, 6.6, 7.6):
        m.box(x, 4.2, 4.75, x + 0.5, 6.2, 5.0, 'enamel_white')
        m.box(x, 4.2, 11.0, x + 0.5, 6.2, 11.25, 'enamel_white')


# ------------------------------------------------------------------ sentry spade

@model('emplacement_spade', grip=(8, 0))
def emplacement_spade(m):
    # a folding entrenching spade: haft with a D-grip, a broad blade and a sentry pod folded onto its back
    m.box(7.0, -6, 7.0, 9.0, 12, 9.0, 'wood_charred')
    for a, b in ((-4.4, -1.4), (3.6, 6.2)):
        m.box(6.6, a, 6.6, 9.4, b, 9.4, 'wrap_black')
    m.box(6.4, 9.0, 6.4, 9.6, 10.4, 9.6, 'steel')
    m.box(5.6, -7.2, 7.1, 10.4, -6, 8.9, 'steel')
    m.box(5.4, -7.2, 6.8, 6.4, -4.2, 9.2, 'steel').box(9.6, -7.2, 6.8, 10.6, -4.2, 9.2, 'steel')
    m.box(6.0, -6.4, 7.4, 10.0, -5.8, 8.6, 'enamel_orange')
    # collar between haft and blade
    m.box(5.8, 11.6, 6.0, 10.2, 14.0, 10.0, 'riveted_iron')
    m.box(6.2, 14.0, 6.4, 9.8, 14.8, 9.6, 'dark_iron')
    studs(m, [(6.4, 12.8), (9.6, 12.8)], 5.9, 10.1)
    # blade: a pointed panel, a bright cutting lip and a ribbed centre
    m.box(3.2, 14.8, 7.0, 12.8, 21.0, 9.0, 'steel')
    m.box(4.2, 21.0, 7.0, 11.8, 23.6, 9.0, 'steel')
    m.box(5.2, 23.6, 7.05, 10.8, 26.0, 8.95, 'steel')
    m.box(6.2, 26.0, 7.1, 9.8, 28.2, 8.9, 'steel')
    m.box(7.0, 28.2, 7.15, 9.0, 30.2, 8.85, 'steel')
    m.box(7.6, 30.2, 7.3, 8.4, 31.6, 8.7, 'energy_amber', glow=True)
    m.box(2.6, 14.8, 7.2, 3.4, 21.4, 8.8, 'dark_iron').box(12.6, 14.8, 7.2, 13.4, 21.4, 8.8, 'dark_iron')
    m.bar(3.4, 21.2, 7.2, 29.6, 0.7, 1.7, 'dark_iron').bar(12.6, 21.2, 8.8, 29.6, 0.7, 1.7, 'dark_iron')
    m.box(3.4, 14.4, 6.8, 12.6, 15.2, 9.2, 'brass')
    hazard(m, 3.6, 12.4, 15.4, 17.0, 6.85, 0.3)
    hazard(m, 3.6, 12.4, 15.4, 17.0, 9.15, 0.3)
    for x in (6.4, 9.6):
        m.box(x - 0.3, 17.4, 6.85, x + 0.3, 25.0, 7.0, 'dark_iron').box(x - 0.3, 17.4, 9.0, x + 0.3, 25.0, 9.15, 'dark_iron')
    m.box(7.4, 17.8, 6.8, 8.6, 27.4, 7.05, 'energy_amber', glow=True)
    m.box(7.4, 17.8, 8.95, 8.6, 27.4, 9.2, 'energy_amber', glow=True)
    # folded sentry pod standing on the back of the blade
    m.box(4.6, 17.4, 9.0, 11.4, 25.0, 11.8, 'tech_panel')
    m.box(4.2, 17.0, 9.2, 4.8, 25.4, 11.6, 'dark_iron').box(11.2, 17.0, 9.2, 11.8, 25.4, 11.6, 'dark_iron')
    m.cone(6.4, 24.6, 28.6, 0.9, 0.9, 'blued_steel', zc=10.4, steps=1, facets=4)
    m.cone(9.6, 24.6, 28.6, 0.9, 0.9, 'blued_steel', zc=10.4, steps=1, facets=4)
    m.box(5.4, 28.2, 9.8, 10.6, 28.9, 11.2, 'dark_iron')
    m.box(5.9, 28.3, 11.2, 7.1, 28.7, 11.6, 'energy_amber', glow=True).box(8.9, 28.3, 11.2, 10.1, 28.7, 11.6, 'energy_amber', glow=True)
    m.gem(8, 21.2, 2.2, 0.8, 'enamel_black', zc=11.9)
    m.gem(8, 21.2, 1.2, 0.9, 'energy_amber', zc=11.95, glow=True)
    # splayed tripod legs, folded flat
    m.spike(4.4, 21, 0.4, 14.6, 1.6, 'steel', 1.6, 4, zc=8.0)
    m.spike(11.6, 21, 15.6, 14.6, 1.6, 'steel', 1.6, 4, zc=8.0)
    m.box(-0.2, 14.0, 7.2, 1.4, 14.8, 8.8, 'brass').box(14.6, 14.0, 7.2, 16.2, 14.8, 8.8, 'brass')
    # sling clip and a spare belt of rounds
    m.chain([(10.4, 10), (12.2, 5), (11.6, 0)], 'brass', link=1.8, thick=0.6, zc=8.0)


# ------------------------------------------------------------------ splice knife

@model('splice_knife', grip=(8, 2))
def splice_knife(m):
    # the handle is a cable reel: wrapped green cord on a steel spool, a hook at the pommel
    m.box(6.8, -5, 6.8, 9.2, 5, 9.2, 'wrap_black')
    m.box(5.2, 0.8, 5.2, 10.8, 4.6, 10.8, 'wrap_cord')
    m.box(4.8, 4.6, 4.8, 11.2, 5.6, 11.2, 'steel')
    m.box(4.8, -0.4, 4.8, 11.2, 0.8, 11.2, 'steel')
    for k in range(6):
        m.box(5.0, 1.0 + k * 0.6, 5.0, 11.0, 1.35 + k * 0.6, 11.0, 'energy_green' if k == 3 else 'wrap_cord', glow=(k == 3))
    m.ring(8, -6.6, 2.2, 0.7, 0.7, 'dark_iron', 8, plane='yz', zc=8.0)
    m.ring(8, -6.6, 2.2, 0.7, 0.7, 'steel', 8, plane='xy', zc=8.0)
    m.box(6.6, -5.6, 6.6, 9.4, -4.6, 9.4, 'steel')
    # loose cord running off the spool and back
    m.chain([(10.8, 3), (13.6, 1), (13.8, -4), (11.4, -7.5)], 'wrap_cord', link=1.4, thick=0.5, hollow=False)
    # guard: a plate with a status light each side
    m.box(4.0, 5.6, 6.0, 12.0, 7.4, 10.0, 'riveted_iron')
    m.box(3.4, 5.8, 6.4, 4.2, 7.2, 9.6, 'dark_iron').box(11.8, 5.8, 6.4, 12.6, 7.2, 9.6, 'dark_iron')
    m.gem(8, 6.5, 1.6, 0.4, 'energy_green', zc=5.8, glow=True).gem(8, 6.5, 1.6, 0.4, 'energy_green', zc=10.2, glow=True)
    studs(m, [(4.8, 6.5), (11.2, 6.5)], 5.95, 10.05)
    # ricasso and the fork: two tines that bridge an arc of green current
    m.box(6.2, 7.4, 7.0, 9.8, 12.0, 9.0, 'blued_steel')
    m.box(7.5, 7.6, 6.85, 8.5, 11.8, 7.0, 'energy_green', glow=True)
    m.box(7.5, 7.6, 9.0, 8.5, 11.8, 9.15, 'energy_green', glow=True)
    m.ribbon([(6.4, 12), (5.6, 17), (5.2, 22), (5.8, 27), (6.8, 31)], 2.0, 0.5, 1.6, 'blued_steel', edge='silver', edge_width=0.4, samples=1)
    m.ribbon([(9.6, 12), (10.4, 17), (10.8, 22), (10.2, 27), (9.2, 31)], 2.0, 0.5, 1.6, 'blued_steel', edge='silver', edge_width=0.4, samples=1)
    for y, w in ((17.2, 2.8), (22.4, 3.4), (26.6, 2.6)):
        m.bar(8 - w / 2 - 0.4, y, 8 + w / 2 + 0.4, y, 0.6, 0.8, 'energy_green', glow=True)
    m.box(7.5, 12.4, 7.2, 8.5, 29.4, 8.8, 'energy_white', glow=True)
    m.gem(8, 31.4, 1.2, 1.0, 'energy_green', glow=True)
    # teeth on the outer edges: a stripper's notches
    m.teeth(5.0, 13.5, 5.4, 25, 4, 1.1, 'dark_iron', side=1, depth=1.2)
    m.teeth(11.0, 13.5, 10.6, 25, 4, 1.1, 'dark_iron', side=-1, depth=1.2)
    # a stencil band across the ricasso
    for x in (6.5, 7.6, 8.7):
        m.box(x, 8.4, 6.8, x + 0.5, 10.0, 6.85, 'enamel_white')


# ------------------------------------------------------------------ shieldwall axe

@model('shieldwall_axe', grip=(8, 1))
def shieldwall_axe(m):
    # a riot plate welded to an axe: the plate takes the blow, the bit on the far side finishes it
    m.box(7.0, -6, 7.0, 9.0, 14, 9.0, 'dark_iron')
    for a, b in ((-4.8, -1.2), (3.0, 6.4)):
        m.box(6.6, a, 6.6, 9.4, b, 9.4, 'wrap_black')
    for y in (-0.6, 2.4, 6.8, 10.4):
        m.box(6.5, y, 6.5, 9.5, y + 0.6, 9.5, 'steel')
    m.box(6.2, -7.2, 6.2, 9.8, -6, 9.8, 'steel')
    m.spike(8, -7, 8, -11, 2.2, 'steel', 2.2, 3)
    m.box(7.2, 4.4, 6.8, 8.8, 5.6, 9.2, 'energy_blue', glow=True)
    # collar and the two mounting straps
    m.box(5.4, 13.2, 6.0, 10.6, 15.6, 10.0, 'riveted_iron')
    studs(m, [(6.2, 14.4), (9.8, 14.4)], 5.9, 10.1)
    # the plate: two squares turned against each other make an octagon, rimmed, panelled and lit
    m.rbox(5.2, 22.4, 8, 10.6, 10.6, 1.8, 'tech_panel', 'z', 0)
    m.rbox(5.2, 22.4, 8, 10.6, 10.6, 1.8, 'tech_panel', 'z', 45)
    m.ring(5.2, 22.4, 6.0, 1.0, 2.4, 'steel', 8, zc=8.0)
    m.ring(5.2, 22.4, 4.0, 0.6, 2.1, 'dark_iron', 6)
    m.ring(5.2, 22.4, 3.2, 0.55, 2.3, 'energy_blue', 6, glow=True)
    m.gem(5.2, 22.4, 2.4, 2.6, 'steel')
    m.gem(5.2, 22.4, 1.3, 2.8, 'energy_blue', glow=True)
    for k in range(6):
        a = math.radians(30 + k * 60)
        m.beam((5.2 + 3.2 * math.cos(a), 22.4 + 3.2 * math.sin(a), 9.2), (5.2 + 5.2 * math.cos(a), 22.4 + 5.2 * math.sin(a), 9.2), 0.5, 0.4, 'steel')
        m.beam((5.2 + 3.2 * math.cos(a), 22.4 + 3.2 * math.sin(a), 6.8), (5.2 + 5.2 * math.cos(a), 22.4 + 5.2 * math.sin(a), 6.8), 0.5, 0.4, 'steel')
    # chevrons below the plate
    for k, y in enumerate((15.6, 17.0)):
        m.bar(0.6, y + 1.2, 3.4, y, 0.9, 2.2, 'enamel_orange')
        m.bar(3.4, y, 6.2, y + 1.2, 0.9, 2.2, 'enamel_orange')
    # the bit on the far side: a swept crescent with a lit edge
    m.ribbon([(9.0, 28.4), (13.4, 27.4), (16.6, 23.6), (16.0, 18.4), (12.4, 15.4)], 3.2, 0.7, 1.6, 'blued_steel', edge='energy_blue', edge_width=0.6, samples=1, glow=False)
    m.box(8.6, 24.6, 7.2, 11.2, 27.2, 8.8, 'riveted_iron')
    m.box(8.6, 17.4, 7.2, 11.2, 20.4, 8.8, 'riveted_iron')
    m.spike(2.6, 27.6, 1.2, 31, 2.2, 'steel', 2.0, 3)
    m.box(8.6, 20.4, 7.0, 10.2, 24.6, 9.0, 'dark_iron')
    for y in (21.0, 22.8):
        m.box(8.9, y, 6.85, 9.9, y + 0.6, 7.0, 'energy_blue', glow=True).box(8.9, y, 9.0, 9.9, y + 0.6, 9.15, 'energy_blue', glow=True)
    lamps(m, 0.0, (19, 21), 8.0, 'energy_blue', 0.6)


# ------------------------------------------------------------------ tagline bow

@model('tagline_bow', kind='bow', grip=(3.2, 8), scale=0.66)
def tagline_bow(m):
    upper = [(3.2, 10.8), (3.6, 14.4), (5.0, 18.4), (7.2, 22), (9.2, 25.4)]
    lower = [(x, 16 - y) for x, y in upper]
    for pts in (upper, lower):
        m.path(pts, 1.8, 1.8, 'blued_steel', zc=8.0, taper=0.6)
        m.path([(x + 0.5, y) for x, y in pts], 0.6, 2.3, 'energy_magenta', zc=8.0, taper=0.7, glow=True)
        m.path([(x - 0.7, y) for x, y in pts], 0.5, 2.1, 'steel', zc=8.0, taper=0.7)
    for y in (13.0, 3.0):
        m.box(1.6, y - 0.5, 6.6, 5.4, y + 0.5, 9.4, 'steel')
    for y in (26.0, -10.0):
        m.box(7.4, y - 0.4, 6.8, 11.0, y + 0.8, 9.2, 'brass')
    m.gem(9.6, 25.8, 1.8, 2.6, 'steel').gem(9.6, -9.8, 1.8, 2.6, 'steel')
    # the string, taut, with a lit nock
    m.slab(9.2, -9.4, 9.5, 25.4, 0.3, 'white_wool')
    m.box(9.0, 7.0, 7.6, 9.8, 9.0, 8.4, 'energy_magenta', glow=True)
    # riser: a panelled block with the designator on the front
    m.box(0.6, 4.2, 5.6, 4.8, 11.8, 10.4, 'tech_panel')
    m.box(0.2, 3.6, 5.8, 1.0, 12.4, 10.2, 'dark_iron')
    m.box(4.4, 4.6, 6.0, 5.2, 11.4, 10.0, 'dark_iron')
    m.box(0.0, 6.2, 6.4, 2.0, 9.8, 9.6, 'enamel_black')
    m.box(-0.5, 6.8, 7.0, 1.0, 9.2, 9.0, 'energy_magenta', glow=True)
    m.gem(-0.4, 8, 1.2, 1.6, 'glass_smoke')
    # arrow rest and the cable down to the limbs
    m.box(4.6, 7.2, 6.8, 6.8, 8.8, 9.2, 'steel')
    m.box(4.8, 8.2, 7.0, 7.0, 8.9, 9.0, 'brass')
    m.beam((2.6, 11.8, 10.6), (3.4, 18, 10.6), 0.5, 0.5, 'wrap_cord', plane='xy')
    m.beam((2.6, 4.2, 10.6), (3.4, -2, 10.6), 0.5, 0.5, 'wrap_cord', plane='xy')
    # stabiliser spurs and a lamp column
    m.spike(2.4, 3.6, 2.0, -3.0, 1.2, 'dark_iron', 1.6, 3)
    m.spike(2.4, 12.4, 2.0, 19.0, 1.2, 'dark_iron', 1.6, 3)
    lamps(m, 3.0, (5.0, 6.2, 7.4, 8.6, 9.8), 10.5, 'energy_magenta', 0.5, depth=0.4)
    studs(m, [(2.0, 4.8), (4.0, 4.8), (2.0, 11.2), (4.0, 11.2)], 5.5, 10.5)
    # wire loops along the limb: marker beads
    for x, y in ((4.0, 15.6), (5.8, 19.2), (4.0, 0.4), (5.8, -3.2)):
        m.gem(x, y, 0.9, 2.4, 'energy_magenta', glow=True)


# ------------------------------------------------------------------ redline cutter

@model('redline_cutter', grip=(8, 1))
def redline_cutter(m):
    # a coolant tank for a pommel, a thermal core in the guard and a spine of vents
    m.box(6.8, -5, 6.8, 9.2, 2.4, 9.2, 'wrap_black')
    for y in (-3.8, -1.6, 0.6):
        m.box(6.5, y, 6.5, 9.5, y + 0.5, 9.5, 'steel')
    m.cone(8, -10, -5, 2.6, 2.6, 'glass_amber', steps=1, facets=8)
    m.box(7, -9.4, 7, 9, -5.4, 9, 'energy_red', glow=True)
    m.box(5.2, -10.6, 5.2, 10.8, -9.6, 10.8, 'dark_iron').box(5.2, -5.6, 5.2, 10.8, -4.8, 10.8, 'dark_iron')
    # guard
    m.box(2.6, 2.4, 6.0, 13.4, 4.4, 10.0, 'riveted_iron')
    m.box(2.0, 2.8, 6.4, 3.0, 4.2, 9.6, 'dark_iron').box(13.0, 2.8, 6.4, 14.0, 4.2, 9.6, 'dark_iron')
    m.gem(8, 3.4, 2.2, 0.6, 'energy_red', zc=5.8, glow=True).gem(8, 3.4, 2.2, 0.6, 'energy_red', zc=10.2, glow=True)
    m.cone(3.0, 4.4, 9.2, 1.0, 0.7, 'steel', steps=2, lean=-14)
    m.cone(13.0, 4.4, 9.2, 1.0, 0.7, 'steel', steps=2, lean=14)
    studs(m, [(3.6, 3.4), (12.4, 3.4)], 5.9, 10.1)
    # blade: a thick slab that steps in toward a clipped point
    m.box(5.0, 4.4, 7.0, 11.0, 12.4, 9.0, 'dark_iron')
    m.box(4.8, 12.4, 7.0, 11.2, 21.0, 9.0, 'dark_iron')
    m.box(5.2, 21.0, 7.1, 11.0, 25.6, 8.9, 'dark_iron')
    m.box(6.0, 25.6, 7.2, 10.4, 28.4, 8.8, 'dark_iron')
    m.box(7.2, 28.4, 7.3, 9.8, 30.6, 8.7, 'dark_iron')
    m.box(8.4, 30.6, 7.4, 9.6, 31.8, 8.6, 'dark_iron')
    # the cutting edge: a bright steel lip with a hot line inside it
    m.box(4.2, 4.6, 7.2, 5.2, 24.6, 8.8, 'steel')
    m.box(4.7, 24.6, 7.25, 6.2, 27.6, 8.75, 'steel')
    m.box(5.6, 27.6, 7.3, 7.4, 30.0, 8.7, 'steel')
    m.box(5.0, 6.0, 6.9, 5.6, 25.0, 9.1, 'energy_red', glow=True)
    # spine vents, lit and toothed
    m.box(10.6, 5.2, 6.8, 11.8, 24.6, 9.2, 'steel')
    for y in (7.0, 10.4, 13.8, 17.2, 20.6):
        m.box(11.6, y, 6.9, 12.8, y + 1.6, 9.1, 'energy_red', glow=True)
        m.box(11.0, y - 0.35, 6.7, 12.0, y, 9.3, 'dark_iron').box(11.0, y + 1.6, 6.7, 12.0, y + 1.95, 9.3, 'dark_iron')
    # panel lines and slots down the flat of the blade, on both faces
    for z in (6.85, 9.15):
        for y in (8.0, 12.0, 16.0, 20.0):
            m.box(6.0, y, z - 0.1, 9.8, y + 2.6, z + 0.1, 'enamel_black')
            m.box(6.4, y + 0.9, z - 0.15, 9.4, y + 1.7, z + 0.15, 'energy_red', glow=True)
        m.box(5.2, 4.8, z - 0.1, 10.4, 5.4, z + 0.1, 'brass')
        m.box(5.4, 23.2, z - 0.1, 9.4, 23.8, z + 0.1, 'brass')
    studs(m, [(5.8, 6.8), (9.8, 6.8), (5.8, 14.6), (9.8, 14.6)], 6.78, 9.22, size=0.5)
    # exhaust stubs off the shoulders
    m.cone(11.8, 24.6, 28.6, 0.5, 1.1, 'steel', steps=2, facets=4)
    m.box(11.4, 28.4, 7.4, 12.6, 28.9, 8.6, 'energy_amber', glow=True)


# ------------------------------------------------------------------ the helmets

@model('redoubt_helmet', kind='helmet')
def redoubt_helmet(m):
    # The heavy assault frame: a gunmetal shell with a hazard-striped brow, a slot visor lit amber, rebreather canisters,
    # a crest rail and exhaust stacks at the back.
    m.box(0.6, 7.6, 0.6, 15.4, 14.6, 15.4, 'dark_iron')
    m.box(1.6, 14.6, 1.8, 14.4, 15.6, 14.4, 'tech_panel')
    m.box(2.6, 15.6, 3.2, 13.4, 16.2, 12.8, 'steel')
    for i, h in enumerate((3.2, 3.0, 2.6, 2.1, 1.6)):
        z = 2.0 + i * 2.6
        m.box(7.1, 16.2, z, 8.9, 16.2 + h, z + 2.2, 'riveted_iron')
    m.box(7.4, 17.2, 2.4, 8.6, 17.8, 13.4, 'energy_amber', glow=True)
    # brow: a heavy overhang with warning stripes along its front edge
    m.box(0.2, 9.4, -1.0, 15.8, 11.0, 2.2, 'steel')
    hazard(m, 0.4, 15.6, 9.5, 10.9, -1.15, 0.3, 1.9)
    m.box(0.0, 11.0, -0.4, 16.0, 11.8, 1.8, 'dark_iron')
    m.box(6.2, 11.8, -0.8, 9.8, 14.0, 0.8, 'riveted_iron')
    m.ring(8, 12.8, 1.4, 0.45, 0.4, 'energy_amber', 6, zc=-0.95, glow=True)
    m.box(7.5, 12.5, -1.05, 8.5, 13.1, -0.85, 'energy_amber', glow=True)
    # visor: a recessed slot with a hot band, stepped corners
    m.box(1.6, 5.4, -0.2, 14.4, 8.0, 0.8, 'enamel_black')
    m.box(2.4, 6.2, -0.35, 13.6, 7.2, 0.3, 'energy_amber', glow=True)
    m.bar(1.2, 8.0, 2.8, 6.0, 0.8, 1.0, 'steel', zc=-0.3).bar(14.8, 8.0, 13.2, 6.0, 0.8, 1.0, 'steel', zc=-0.3)
    # cheeks with vent slots and pauldron-style ear pods
    for x0, x1 in ((0.0, 2.2), (13.8, 16.0)):
        m.box(x0, 2.8, 0.0, x1, 8.0, 8.6, 'tech_panel')
        m.box(x0 - 0.2, 2.4, 0.2, x1 + 0.2, 3.4, 8.8, 'steel')
        for k in range(3):
            side = x0 - 0.15 if x0 < 1 else x1 - 0.05
            m.box(side, 3.8 + k * 1.3, 1.4, side + 0.2, 4.4 + k * 1.3, 6.8, 'enamel_black')
        m.box(x0 - 0.8 if x0 < 1 else x1 - 0.2, 8.4, 4.0, x0 + 0.2 if x0 < 1 else x1 + 0.8, 13.0, 11.0, 'riveted_iron')
        m.box(x0 - 1.0 if x0 < 1 else x1 + 0.4, 9.2, 5.0, x0 - 0.7 if x0 < 1 else x1 + 1.0, 12.2, 10.0, 'energy_amber', glow=True)
    # chin guard and two rebreather canisters
    m.box(4.0, 1.6, -0.8, 12.0, 3.2, 1.4, 'steel')
    m.box(5.0, 3.2, -0.4, 11.0, 5.4, 0.6, 'dark_iron')
    for x in (5.0, 11.0):
        m.cone(x, 2.2, 5.8, 1.5, 1.5, 'riveted_iron', zc=-1.4, steps=2, facets=8)
        m.box(x - 0.5, 4.0, -3.1, x + 0.5, 4.6, -2.7, 'energy_amber', glow=True)
    m.box(7.2, 3.4, -1.0, 8.8, 5.2, -0.2, 'steel')
    # back: nape plate, exhaust stacks and a cable run
    m.box(1.0, 3.2, 14.2, 15.0, 9.4, 15.8, 'tech_panel')
    m.box(0.8, 8.8, 14.0, 15.2, 9.6, 16.0, 'steel')
    for x in (3.6, 12.4):
        m.cone(x, 9.6, 15.2, 1.1, 1.4, 'dark_iron', zc=14.8, steps=3, facets=8)
        m.box(x - 0.9, 15.0, 13.9, x + 0.9, 15.5, 15.7, 'energy_amber', glow=True)
    m.chain([(3, 6.4), (6, 5.6), (10, 5.6), (13, 6.4)], 'wrap_cord', link=1.6, thick=0.5, zc=16.1, hollow=False)
    for y in (4.2, 6.0):
        m.box(5.6, y, 15.8, 10.4, y + 0.5, 16.1, 'energy_amber', glow=True)
    # antenna and a stencilled unit mark on the crown
    m.rod(14.2, 14.6, 20.6, 0.5, 'steel', zc=11.6)
    m.box(13.6, 20.2, 11.0, 14.8, 21.0, 12.2, 'energy_amber', glow=True)
    m.box(2.6, 14.6, 8.4, 3.2, 15.8, 11.6, 'enamel_white').box(3.6, 14.6, 8.4, 4.2, 15.8, 11.6, 'enamel_white')


@model('vane_helmet', kind='helmet')
def vane_helmet(m):
    # The light recon rig: a pale shell with a wraparound lens, a respirator mask and thruster fins swept back off the temples.
    m.box(0.8, 6.6, 0.8, 15.2, 14.2, 15.2, 'enamel_white')
    m.box(2.0, 14.2, 2.0, 14.0, 15.2, 14.0, 'enamel_white')
    m.box(3.4, 15.2, 3.6, 12.6, 15.7, 12.4, 'circuit')
    m.box(7.2, 14.4, 0.0, 8.8, 15.5, 15.0, 'steel')
    m.box(7.5, 15.5, 1.4, 8.5, 15.9, 13.6, 'energy_blue', glow=True)
    m.box(0.4, 8.2, 0.6, 15.6, 9.0, 15.4, 'steel')
    # the lens band: a pale blue pane over a lit strip, with pointed outer corners
    m.box(1.2, 5.6, -0.5, 14.8, 8.4, 0.5, 'glass_blue')
    m.box(2.2, 6.2, -0.6, 13.8, 7.6, 0.2, 'energy_blue', glow=True)
    m.box(7.6, 5.4, -0.7, 8.4, 8.6, 0.1, 'steel')
    m.bar(0.6, 8.8, 2.4, 5.6, 0.9, 1.0, 'steel', zc=-0.2).bar(15.4, 8.8, 13.6, 5.6, 0.9, 1.0, 'steel', zc=-0.2)
    # forehead chevrons
    for k, y in enumerate((9.6, 11.0, 12.4)):
        m.bar(5.2, y, 8, y + 1.0, 0.7, 0.5, 'energy_blue', zc=-0.1, glow=(k == 0)).bar(8, y + 1.0, 10.8, y, 0.7, 0.5, 'energy_blue', zc=-0.1, glow=(k == 0))
    # respirator mask with slats and a nose duct
    m.box(3.8, 2.0, -0.2, 12.2, 5.6, 1.2, 'steel')
    m.box(4.6, 1.2, 0.0, 11.4, 2.2, 1.6, 'dark_iron')
    for k in range(3):
        m.box(5.0, 2.8 + k * 0.9, -0.5, 11.0, 3.2 + k * 0.9, -0.2, 'enamel_black')
    m.box(7.0, 4.0, -1.2, 9.0, 6.0, -0.2, 'dark_iron')
    m.box(7.4, 3.2, -1.5, 8.6, 4.6, -0.8, 'energy_blue', glow=True)
    for x in (3.4, 12.6):
        m.cone(x, 2.4, 5.4, 1.0, 1.0, 'steel', zc=0.8, steps=1, facets=8)
    # cheek plates and ear pods with lamps
    for x0, x1 in ((0.2, 1.6), (14.4, 15.8)):
        m.box(x0, 2.8, 2.0, x1, 6.6, 9.6, 'enamel_white')
        m.box(x0 - 0.4 if x0 < 1 else x1 - 0.2, 6.2, 5.0, x0 + 0.2 if x0 < 1 else x1 + 0.4, 10.2, 10.0, 'tech_panel')
        m.box(x0 - 0.5 if x0 < 1 else x1 + 0.3, 7.0, 6.4, x0 - 0.3 if x0 < 1 else x1 + 0.5, 9.2, 8.6, 'energy_blue', glow=True)
    # thruster fins swept back off each temple, each with a lit edge and a vent
    for sx in (0.0, 16.0):
        d = -1 if sx < 8 else 1
        x = sx + d * 0.1
        m.beam((x, 10.6, 7.0), (x, 16.0, 18.0), 2.8, 1.0, 'enamel_white', plane='yz')
        m.beam((x, 8.8, 8.0), (x, 11.0, 19.0), 1.8, 1.0, 'steel', plane='yz')
        m.beam((x + d * 0.55, 10.8, 8.0), (x + d * 0.55, 15.6, 17.4), 0.6, 0.3, 'energy_blue', plane='yz', glow=True)
        m.box(sx - 0.7 if sx < 8 else sx - 0.3, 8.6, 14.2, sx + 0.3 if sx < 8 else sx + 0.7, 11.2, 16.0, 'dark_iron')
        m.box(sx - 0.8 if sx < 8 else sx - 0.2, 9.2, 15.8, sx + 0.2 if sx < 8 else sx + 0.8, 10.6, 16.2, 'energy_blue', glow=True)
    # nape plate with a status stack and a short antenna
    m.box(2.0, 3.6, 14.4, 14.0, 9.4, 15.6, 'tech_panel')
    for k, tex in enumerate(('energy_blue', 'energy_white', 'energy_blue')):
        m.box(5.6 + k * 1.8, 4.6, 15.5, 6.6 + k * 1.8, 7.8, 15.8, tex, glow=True)
    m.rod(13.4, 14.2, 19.6, 0.4, 'steel', zc=6.0)
    m.box(12.9, 19.4, 5.5, 13.9, 20.2, 6.5, 'energy_blue', glow=True)
    m.box(2.4, 15.4, 10.0, 3.0, 16.0, 12.8, 'enamel_black')
    m.box(3.4, 15.4, 10.0, 4.0, 16.0, 12.8, 'enamel_black')


# ------------------------------------------------------------------ relics and materials

@model('reserve_cell', kind='block')
def reserve_cell(m):
    # a spare power cell with a charge window and a clip, kept sealed until it is wanted
    m.cone(8, 1.0, 12.4, 4.2, 4.2, 'riveted_iron', steps=2, facets=8)
    m.box(3.4, 0.4, 3.4, 12.6, 1.6, 12.6, 'dark_iron').box(3.4, 11.8, 3.4, 12.6, 13.0, 12.6, 'dark_iron')
    m.box(5.2, 3.0, 3.2, 10.8, 10.6, 3.6, 'glass_amber').box(5.2, 3.0, 12.4, 10.8, 10.6, 12.8, 'glass_amber')
    m.box(6.0, 3.6, 3.0, 10.0, 10.0, 3.3, 'energy_amber', glow=True).box(6.0, 3.6, 12.7, 10.0, 10.0, 13.0, 'energy_amber', glow=True)
    m.box(6.4, 13.0, 6.4, 9.6, 14.4, 9.6, 'brass')
    m.box(7.2, 14.4, 7.2, 8.8, 15.2, 8.8, 'steel')
    m.box(2.0, 6.0, 7.0, 3.4, 9.0, 9.0, 'steel').box(12.6, 6.0, 7.0, 14.0, 9.0, 9.0, 'steel')
    for k, x in enumerate((5.6, 7.4, 9.2)):
        m.box(x, 11.0, 3.0, x + 1.0, 11.8, 3.3, 'enamel_orange' if k != 1 else 'enamel_black')


@model('failsafe_lamp', kind='block')
def failsafe_lamp(m):
    # a hazard lamp on a bracket: it stays dark until the wearer is in trouble
    m.box(4.0, 0.6, 4.0, 12.0, 3.0, 12.0, 'dark_iron')
    m.box(3.4, 0.4, 3.4, 12.6, 1.0, 12.6, 'steel')
    m.cone(8, 3.0, 11.6, 3.6, 3.6, 'glass_amber', steps=2, facets=8)
    m.cone(8, 4.2, 10.4, 2.0, 2.0, 'energy_red', steps=1, facets=8, glow=True)
    m.ring(8, 7.5, 4.2, 0.6, 0.6, 'steel', 8, plane='xz')
    for x in (4.6, 11.4):
        m.box(x - 0.4, 3.0, 4.0, x + 0.4, 11.8, 4.8, 'steel').box(x - 0.4, 3.0, 11.2, x + 0.4, 11.8, 12.0, 'steel')
    m.cone(8, 11.6, 13.6, 3.4, 2.0, 'dark_iron', steps=2)
    m.ring(8, 14.8, 1.8, 0.7, 0.7, 'steel', 8, plane='yz')
    m.box(7.0, 12.8, 7.0, 9.0, 13.6, 9.0, 'brass')
    hazard(m, 4.4, 11.6, 1.2, 2.4, 3.9, 0.3, 1.2)


@model('late_issue_plating', kind='block')
def late_issue_plating(m):
    m.box(1.8, 3.0, 2.6, 14.2, 6.2, 13.4, 'tech_panel')
    m.box(1.4, 6.0, 2.2, 14.6, 7.0, 13.8, 'steel')
    m.box(2.6, 7.0, 3.2, 13.4, 9.6, 12.8, 'blued_steel')
    m.box(3.0, 9.6, 3.6, 13.0, 10.2, 12.4, 'steel')
    hazard(m, 2.0, 14.0, 3.0, 3.8, 2.4, 0.3, 1.8)
    for x, z in ((2.4, 3.2), (13.6, 3.2), (2.4, 12.8), (13.6, 12.8)):
        m.box(x - 0.4, 7.0, z - 0.4, x + 0.4, 7.5, z + 0.4, 'brass')
    m.box(6.0, 10.2, 6.0, 10.0, 10.5, 10.0, 'enamel_white')
    m.box(6.6, 10.5, 7.0, 9.4, 10.7, 9.0, 'enamel_black')


@model('spent_heat_sink', kind='block')
def spent_heat_sink(m):
    m.box(2.0, 1.0, 3.0, 14.0, 3.0, 13.0, 'copper')
    for k in range(9):
        m.box(2.6 + k * 1.3, 3.0, 3.6, 3.4 + k * 1.3, 12.0, 12.4, 'steel' if k % 2 else 'dark_iron')
    m.box(2.0, 11.6, 3.0, 14.0, 12.6, 13.0, 'blued_steel')
    m.box(6.0, 5.0, 2.6, 10.0, 8.4, 3.0, 'energy_amber', glow=True)
    m.box(4.0, 0.6, 5.0, 12.0, 1.0, 11.0, 'dark_iron')
    m.box(1.4, 6.6, 6.6, 2.0, 7.6, 9.4, 'brass').box(14.0, 6.6, 6.6, 14.6, 7.6, 9.4, 'brass')


@model('bus_cabling', kind='block')
def bus_cabling(m):
    m.ring(8, 5.0, 5.8, 1.6, 2.4, 'wrap_cord', 12, plane='xz')
    m.ring(8, 7.0, 5.0, 1.6, 2.4, 'wrap_black', 12, plane='xz')
    m.ring(8, 9.0, 4.2, 1.6, 2.4, 'wrap_cord', 12, plane='xz')
    m.box(7.2, 3.6, 11.8, 8.8, 10.2, 13.4, 'wrap_black')
    m.box(6.6, 2.8, 12.6, 9.4, 3.8, 14.8, 'brass').box(6.6, 9.8, 12.6, 9.4, 10.8, 14.8, 'brass')
    m.box(7.2, 4.4, 14.8, 8.8, 5.0, 15.4, 'energy_green', glow=True).box(7.2, 8.6, 14.8, 8.8, 9.2, 15.4, 'energy_green', glow=True)
    m.box(3.2, 4.0, 2.0, 4.4, 10.0, 3.0, 'enamel_white')


@model('charged_capacitor', kind='block')
def charged_capacitor(m):
    m.cone(8, 1.0, 13.0, 4.2, 4.2, 'enamel_blue', steps=2, facets=8)
    m.box(3.4, 0.6, 3.4, 12.6, 1.8, 12.6, 'dark_iron')
    m.cone(8, 12.4, 14.0, 4.4, 4.4, 'steel', steps=1, facets=8)
    m.box(6.6, 14.0, 6.6, 9.4, 15.4, 9.4, 'brass')
    m.box(7.2, 15.4, 7.2, 8.8, 16.0, 8.8, 'energy_white', glow=True)
    m.box(3.6, 5.0, 3.0, 12.4, 5.8, 3.6, 'energy_white', glow=True).box(3.6, 5.0, 12.4, 12.4, 5.8, 13.0, 'energy_white', glow=True)
    m.box(3.6, 8.0, 3.0, 12.4, 8.8, 3.6, 'energy_blue', glow=True).box(3.6, 8.0, 12.4, 12.4, 8.8, 13.0, 'energy_blue', glow=True)
    m.box(7.2, 10.2, 2.9, 8.8, 11.6, 3.2, 'enamel_white')


# ------------------------------------------------------------------ armour inventory icons (helmets are above)

icons('redoubt', pieces=('chestplate', 'leggings', 'boots'), main='dark_iron', trim='steel', dark='enamel_black', accent='enamel_orange', lit='energy_amber',
      arms='pads', front='plate', legs='full', boots='boots')
icons('vane', pieces=('chestplate', 'leggings', 'boots'), main='enamel_white', trim='steel', dark='dark_iron', accent='blued_steel', lit='energy_blue',
      arms='short', front='core', back='pack', legs='full', boots='shoes')
