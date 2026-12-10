"""Deep gathering: the survey and extraction kit MFLUX built for itself and what long-serving gatherers made from what the deep copies
grow. Mining is seismic and core sample hardware, farming is growth lamps and seed vaults, foraging is canopy rigging and resin,
fishing is sounding gear and tide instruments. Held things stand upright with the middle at x 8, z 8. Helmets face north (z 0)."""

import math

from models import *  # noqa: F401,F403


def both_sides(m, build):
    """build(s) for the left (-1) and the right (+1)."""
    for s in (-1, 1):
        build(s)
    return m


def tube(m, x, y0, y1, width, fill, glass='glass_amber', cap='brass', zc=8.0, glow=False):
    """A sample tube: a stained jacket round a filling, capped at both ends."""
    m.rod(x, y0, y1, width, glass, zc=zc)
    m.rod(x, y0 + 0.5, y1 - 0.5, width * 0.66, fill, depth=width * 0.66, zc=zc, glow=glow)
    m.rod(x, y0 - 0.5, y0 + 0.3, width + 0.5, cap, zc=zc)
    m.rod(x, y1 - 0.3, y1 + 0.5, width + 0.5, cap, zc=zc)
    return m


def blades_of(m, x, y, count, length, lean, tex, zc=8.0, width=1.5, depth=0.5, spread=1.0):
    """A tuft of leaves that fan from one point."""
    for i in range(count):
        k = (i - (count - 1) / 2) * spread
        m.rbox(x + math.sin(math.radians(k * lean)) * length * 0.5, y + math.cos(math.radians(k * lean)) * length * 0.5, zc + (i % 2) * 0.4, width,
               length, depth, tex, 'z', -k * lean)
    return m


# ------------------------------------------------------------------ mining

@model('faultmap_pick', grip=(8, 2))
def faultmap_pick(m):
    # A survey pick: ruled brass haft, a blued steel head with a seismograph screen in its collar, core tubes strapped to the haft
    # and a plumb bob on the butt.
    m.rod(8, -5, 21, 1.9, 'survey_brass')
    for a, b in ((-3.5, 2.5), (6.5, 9.5)):
        m.rod(8, a, b, 2.5, 'wrap_black')
    for y in (2.5, 5.2, 10.2, 13.6, 17.8):
        m.rod(8, y, y + 0.6, 2.7, 'riveted_brass')
    m.rod(8, -7.0, -5.0, 3.4, 'dark_iron')
    m.gem(8, -8.0, 3.0, 3.0, 'brass')
    m.chain([(8, -9.0), (8, -12.2)], 'silver', link=1.9, thick=0.45)
    m.cone(8, -15.8, -12.4, 0.2, 1.9, 'survey_brass', steps=4)
    # the head: two swept arms of blued steel with a banded strata inlay and hot tips
    m.box(5.2, 19.4, 6.0, 10.8, 24.2, 10.0, 'riveted_brass')
    m.box(4.8, 22.8, 5.8, 11.2, 24.6, 10.2, 'dark_iron')

    def arm(s):
        pts = [(8 + s * 1.6, 25.0), (8 + s * 4.8, 24.8), (8 + s * 7.4, 22.6), (8 + s * 8.4, 19.4)]
        m.ribbon(pts, 3.8, 1.6, 2.8, 'blued_steel', edge='silver', edge_width=0.6, samples=2)
        m.ribbon([(8 + s * 2.2, 23.4), (8 + s * 4.6, 23.2), (8 + s * 6.4, 21.6), (8 + s * 7.2, 19.8)], 1.0, 0.8, 3.1, 'strata_core', samples=2)
        m.spike(8 + s * 8.2, 20.4, 8 + s * 9.9, 15.6, 1.9, 'silver', 1.5, 4)
        m.beam((8 + s * 8.4, 19.6, 8), (8 + s * 9.3, 17.0, 8), 0.7, 0.9, 'energy_amber', glow=True)
        m.beam((8 + s * 2.4, 26.0, 8), (8 + s * 6.2, 25.2, 8), 0.7, 0.8, 'energy_amber', glow=True)
    both_sides(m, arm)
    # the seismograph: a screen on each face of the collar and a drum with a needle on top
    for z, d in ((10.0, 1), (6.0, -1)):
        m.box(5.6, 20.0, min(z, z + 0.6 * d), 10.4, 23.4, max(z, z + 0.6 * d), 'riveted_brass')
        m.box(6.0, 20.4, min(z + 0.6 * d, z + 1.2 * d), 10.0, 23.0, max(z + 0.6 * d, z + 1.2 * d), 'seismic_trace', glow=True)
        m.box(6.2, 20.2, min(z + 0.6 * d, z + 1.0 * d), 9.8, 20.6, max(z + 0.6 * d, z + 1.0 * d), 'energy_green', glow=True)
    m.cone(8, 25.0, 28.4, 2.2, 2.2, 'dark_iron', steps=2)
    m.ring(8, 28.4, 2.3, 0.5, 0.6, 'brass', 8, plane='xz')
    m.beam((8, 27.0, 8), (12.2, 29.4, 8), 0.5, 0.6, 'silver')
    m.gem(12.6, 29.6, 1.3, 0.9, 'energy_red', glow=True)
    m.rod(8, 28.6, 30.0, 0.6, 'silver')
    m.gem(8, 30.6, 1.2, 1.2, 'energy_amber', glow=True)
    # core tubes strapped on either side of the haft
    for s in (-1, 1):
        tube(m, 8 + s * 2.9, 8.5, 16.5, 1.5, 'strata_core')
    for y in (9.6, 15.0):
        m.box(4.6, y, 7.2, 11.4, y + 0.9, 8.8, 'wrap_black')
    m.ring(8, 19.1, 3.5, 0.6, 0.6, 'energy_amber', 12, plane='xz', glow=True)
    m.ring(8, 12.2, 2.2, 0.35, 0.35, 'energy_amber', 8, plane='xz', glow=True)


@model('coring_drill', grip=(8, 1))
def coring_drill(m):
    # A hand corer: a wrapped grip, a motor block with a lit gauge and a core running out of its side, and a hollow bit
    # with a crown of teeth and thread flights that wind round it.
    haft(m, -6, 7, 2.2, 'dark_iron', 'wrap_black', [(-4.5, 0.5), (2.5, 6)], cap='brass', bands=(1.2,), band='riveted_brass')
    m.box(4.4, 7.0, 5.0, 11.6, 16.0, 11.0, 'riveted_brass')
    m.box(4.0, 15.0, 4.6, 12.0, 16.8, 11.4, 'dark_iron')
    m.box(4.0, 6.4, 4.6, 12.0, 8.0, 11.4, 'dark_iron')
    for z, d in ((11.0, 1), (5.0, -1)):
        zz = z + 0.01 * d
        m.box(5.2, 9.0, min(zz, zz + 0.7 * d), 10.8, 13.4, max(zz, zz + 0.7 * d), 'tech_panel')
        m.box(5.8, 10.6, min(zz, zz + 1.1 * d), 10.2, 12.8, max(zz, zz + 1.1 * d), 'seismic_trace', glow=True)
        m.box(5.4, 9.2, min(zz, zz + 1.1 * d), 6.4, 10.0, max(zz, zz + 1.1 * d), 'energy_green', glow=True)
        m.box(7.0, 9.2, min(zz, zz + 1.1 * d), 8.0, 10.0, max(zz, zz + 1.1 * d), 'energy_amber', glow=True)
    # the bit: a hollow barrel with flights
    m.cone(8, 16.8, 18.4, 3.1, 2.1, 'steel', steps=2)
    m.rod(8, 18.4, 27.6, 3.0, 'steel')
    m.rod(8, 18.6, 27.4, 1.5, 'void_matter', depth=3.2)
    for i in range(9):
        y = 18.8 + i * 1.0
        m.rbox(8, y + 0.4, 8, 5.0 - 0.15 * i, 0.55, 3.0, 'blued_steel' if i % 2 == 0 else 'dark_iron', 'y', i * 28)
    m.ring(8, 27.8, 2.2, 1.0, 1.4, 'silver', 8, plane='xz')
    for i in range(8):
        a = math.radians(i * 45)
        x, z = 8 + 2.3 * math.cos(a), 8 + 2.3 * math.sin(a)
        m.box(x - 0.5, 28.0, z - 0.5, x + 0.5, 30.2, z + 0.5, 'gold')
        m.box(x - 0.25, 30.2, z - 0.25, x + 0.25, 31.0, z + 0.25, 'energy_amber', glow=True)
    m.ring(8, 24.2, 2.9, 0.5, 0.5, 'energy_amber', 10, plane='xz', glow=True)
    m.ring(8, 20.6, 3.3, 0.5, 0.5, 'energy_amber', 10, plane='xz', glow=True)
    # the core coming out of the side, in its sleeve, and a hose to the grip
    m.rod(15.2, 11.0, 12.0, 1.0, 'brass', depth=1.0)
    m.box(11.6, 10.8, 7.2, 16.4, 12.4, 8.8, 'riveted_brass')
    m.box(16.4, 10.9, 7.3, 24.0, 12.3, 8.7, 'strata_core')
    for x in (18.6, 21.2):
        m.box(x, 10.7, 7.1, x + 0.5, 12.5, 8.9, 'survey_brass')
    m.gem(24.4, 11.6, 1.4, 1.2, 'energy_amber', glow=True)
    m.chain([(5.2, 9.0), (2.6, 6.6), (3.6, 3.0), (6.8, 1.4)], 'wrap_black', link=1.7, thick=0.55)
    m.cone(2.4, 8.2, 12.4, 1.6, 1.0, 'brass', zc=7.2, steps=3)
    m.rod(11.0, 16.8, 20.0, 0.7, 'silver', zc=10.0)
    m.gem(11.0, 20.6, 1.3, 1.0, 'energy_red', zc=10.0, glow=True)


# ------------------------------------------------------------------ farming

@model('growlamp_hoe', grip=(8, 2))
def growlamp_hoe(m):
    # A hoe that carries its own sun: a bamboo haft wound with a living vine, a steel blade, and a brass reflector over it with a
    # grow lamp that burns magenta. The beam of the lamp falls on the blade.
    haft(m, -6, 20, 1.9, 'wood_bamboo', 'leather_tan', [(-4.5, 1.5), (6, 9)], cap='brass', bands=(12, 16), band='lamp_brass')
    m.path([(7.4, -2), (8.9, 2), (7.2, 6), (8.9, 10), (7.2, 14), (8.8, 18)], 0.8, 0.8, 'leaf', zc=8.8)
    for x, y, a in ((9.6, 4.0, 40), (6.4, 8.0, -40), (9.6, 12.0, 40), (6.6, 16.0, -40)):
        m.rbox(x, y, 9.2, 2.4, 1.2, 0.4, 'leaf', 'z', a)
    for x, y in ((9.7, 6.2), (6.3, 14.0)):
        m.gem(x, y, 1.1, 0.9, 'crystal_ruby', zc=9.0)
    # the blade: broad, a little forward, with a bright edge
    m.box(5.8, 19.6, 6.4, 10.2, 22.4, 9.6, 'riveted_brass')
    m.ribbon([(9.8, 21.6), (13.2, 21.8), (16.2, 19.6), (17.2, 15.6)], 4.2, 2.4, 1.6, 'steel', edge='silver', edge_width=0.7, samples=2)
    m.ribbon([(10.6, 22.2), (13.4, 22.4), (15.4, 20.8)], 0.9, 0.7, 1.9, 'energy_magenta', samples=2, glow=True)
    m.spike(17.0, 16.6, 17.4, 12.6, 2.2, 'silver', 1.4, 4)
    # the lamp: a reflector hood over a lens that looks down the blade
    m.cone(8, 22.4, 27.2, 1.4, 4.8, 'lamp_brass', steps=5)
    m.ring(8, 27.4, 4.8, 0.7, 0.8, 'brass', 12, plane='xz')
    m.gem(8, 25.0, 4.2, 1.2, 'growlight', zc=11.4 - 0.9, glow=True)
    m.gem(8, 25.0, 5.4, 0.8, 'riveted_brass', zc=10.4)
    m.gem(8, 25.0, 4.2, 1.2, 'growlight', zc=5.2, glow=True)
    m.gem(8, 25.0, 5.4, 0.8, 'riveted_brass', zc=5.8)
    m.box(7.0, 28.2, 7.0, 9.0, 29.2, 9.0, 'growlight', glow=True)
    m.crystal(8, 22.6, 24.6, 1.0, 'energy_magenta', glow=True)
    for dx in (-3, 3):
        m.rbox(8 + dx, 21.2, 8, 0.7, 4.2, 0.7, 'energy_magenta', 'z', -dx * 6, glow=True)
    # a seed pouch and the lamp's lead
    m.box(10.0, 7.0, 6.6, 12.6, 10.6, 9.4, 'leather_tan')
    m.box(10.0, 9.6, 6.4, 12.6, 10.4, 9.6, 'leather_brown')
    m.gem(11.3, 8.4, 1.0, 0.9, 'wheat_gold', zc=9.5)
    m.chain([(9.0, 20.4), (11.0, 17.6), (10.2, 13.6), (10.8, 10.6)], 'wrap_black', link=1.5, thick=0.45, zc=9.4)
    for x, y in ((12.6, 12.8), (13.2, 14.4), (12.2, 15.8)):
        m.gem(x, y, 0.9, 0.7, 'energy_green', zc=8, glow=True)


@model('vault_sickle', grip=(8, 0))
def vault_sickle(m):
    # A sickle whose haft top is a seed vault: a round door with a wheel and a dial, a funnel to catch grain and a long curved
    # blade that leans back over the haft.
    haft(m, -6, 13, 1.9, 'wood_bamboo', 'wrap_cord', [(-4.5, 1), (5, 8.5)], cap='brass', bands=(3.4,), band='riveted_brass')
    m.cone(8, 13.0, 14.6, 2.2, 3.4, 'riveted_iron', steps=2)
    m.cone(8, 14.6, 21.0, 3.6, 3.6, 'riveted_iron', steps=3)
    m.cone(8, 21.0, 22.0, 3.6, 2.8, 'steel', steps=2)
    for y in (15.4, 20.0):
        m.ring(8, y, 3.9, 0.7, 0.9, 'dark_iron', 10, plane='xz')
    # the door and its wheel, on both faces
    for z, d in ((11.6, 1), (4.4, -1)):
        m.ring(8, 17.8, 2.4, 0.8, 0.8, 'gold', 10, zc=z)
        m.gem(8, 17.8, 3.4, 0.9, 'rune_gold', zc=z - 0.4 * d)
        m.gem(8, 17.8, 1.4, 1.2, 'energy_green', zc=z + 0.2 * d, glow=True)
        for a in (0, 90):
            r = math.radians(a)
            m.beam((8 - 2.0 * math.cos(r), 17.8 - 2.0 * math.sin(r), z + 0.8 * d), (8 + 2.0 * math.cos(r), 17.8 + 2.0 * math.sin(r), z + 0.8 * d), 0.5, 0.5, 'brass')
    # the funnel and the grain in it
    m.cone(8, 22.0, 26.0, 2.2, 4.2, 'steel', steps=4)
    m.ring(8, 26.2, 4.2, 0.5, 0.6, 'silver', 10, plane='xz')
    m.cone(8, 24.2, 26.0, 2.6, 3.8, 'wheat_gold', steps=2)
    for x, z, y in ((6.4, 7.0, 26.8), (9.2, 9.0, 27.0)):
        m.box(x - 0.4, y, z - 0.4, x + 0.4, y + 0.9, z + 0.4, 'wheat_gold')
    # the spout and seed spilling out
    m.beam((11.0, 16.0, 8), (14.6, 14.4, 8), 1.4, 1.4, 'brass')
    m.box(14.4, 13.6, 7.4, 15.6, 14.8, 8.6, 'dark_iron')
    for x, y, z in ((15.0, 11.8, 8.2), (15.8, 9.6, 7.6), (14.8, 7.4, 8.4)):
        m.box(x - 0.4, y, z - 0.4, x + 0.4, y + 0.8, z + 0.4, 'wheat_gold')
    # the blade
    pts = arcpts(2.4, 17.6, 9.6, -20, 116, 7)
    m.ribbon([(5.2, 20.6)] + pts[1:], 3.8, 1.0, 1.7, 'steel', edge='silver', edge_width=0.7, samples=2)
    m.ribbon(pts[2:], 0.9, 0.7, 1.8, 'blued_steel', samples=2)
    m.spike(pts[-1][0], pts[-1][1], pts[-1][0] - 1.0, pts[-1][1] + 3.0, 1.0, 'silver', 1.0, 3)
    for x, y in ((2.0, 27.6), (-1.0, 24.6), (-2.6, 20.8)):
        m.gem(x, y, 0.8, 0.6, 'energy_green', zc=9.0, glow=True)
    m.path([(7.2, 1), (8.8, 4), (7.2, 7), (8.8, 11)], 0.7, 0.7, 'leaf', zc=8.9)
    m.gem(9.8, 5.4, 1.2, 1.0, 'crystal_emerald', zc=9.1)


# ------------------------------------------------------------------ foraging

@model('rigline_axe', grip=(8, 0))
def rigline_axe(m):
    # A felling axe fitted for the canopy: a coil of rope on the haft, a pulley on the poll, a carabiner on the head and a
    # hook at the butt. The loose end of the line trails off the pulley.
    haft(m, -7, 20, 2.0, 'wood_oak', 'leather_dark', [(-5, 0.5)], cap='survey_brass', bands=(), band='riveted_brass')
    for i in range(9):
        y = 2.4 + i * 1.35
        m.rbox(8, y, 8, 3.3, 0.8, 3.3, 'wrap_cord', 'y', 20 * (i % 3))
    m.rod(8, 2.0, 2.5, 3.8, 'riveted_brass')
    m.rod(8, 14.3, 14.8, 3.8, 'riveted_brass')
    m.arc(8, -9.0, 3.4, 180, 330, 1.0, 1.4, 'dark_iron', 8)
    m.spike(11.3, -9.4, 11.3, -6.4, 1.0, 'dark_iron', 1.0, 3)
    # the head: a broad bit with a bright edge, a thick poll and a pulley
    m.box(5.4, 18.0, 6.0, 10.6, 24.0, 10.0, 'riveted_iron')
    m.ribbon([(9.4, 19.0), (13.0, 18.2), (15.2, 21.6), (14.0, 25.8), (10.6, 27.0)], 4.4, 3.2, 1.7, 'steel', edge='silver', edge_width=0.8, samples=2)
    m.slab(8.4, 18.2, 11.0, 26.8, 2.2, 'dark_iron')
    m.rbox(14.2, 22.6, 8, 0.9, 6.2, 1.2, 'energy_amber', 'z', 8, glow=True)
    m.gem(11.6, 22.6, 2.4, 2.4, 'resin_amber', zc=8, glow=True)
    m.box(1.6, 20.0, 6.4, 5.8, 24.8, 9.6, 'canopy_bark')
    m.teeth(1.6, 24.8, 5.6, 24.8, 3, 1.6, 'dark_iron', side=1, depth=1.4)
    for z in (10.0, 6.0):
        m.ring(3.4, 22.4, 1.9, 0.6, 0.7, 'brass', 10, zc=z + (0.5 if z > 8 else -0.5))
        m.gem(3.4, 22.4, 1.1, 0.8, 'silver', zc=z + (0.5 if z > 8 else -0.5))
    # the carabiner and the trailing line
    m.arc(8, 27.4, 2.2, 0, 180, 0.7, 0.9, 'silver', 7)
    m.beam((5.8, 27.4, 8), (10.2, 27.4, 8), 0.7, 0.9, 'silver')
    m.rod(8, 25.2, 27.4, 0.8, 'silver')
    m.gem(10.0, 27.4, 0.9, 1.0, 'energy_amber', glow=True)
    m.chain([(3.4, 21.2), (2.4, 17.2), (3.8, 13.0), (1.6, 9.0), (3.4, 5.0), (2.2, 1.0)], 'wrap_cord', link=1.8, thick=0.6, zc=7.2)
    m.gem(2.4, 0.4, 1.6, 1.6, 'resin_amber', zc=7.2)
    for x, y in ((13.8, 20.2), (14.6, 24.4)):
        m.gem(x, y, 0.8, 0.5, 'moss', zc=9.0)


@model('resin_adze', grip=(8, 0))
def resin_adze(m):
    # An adze with a tank: a bark-wrapped haft, a curved blade set across the haft, and an amber reservoir on the poll that drips
    # through a brass tap. Moss climbs the haft from the foot.
    m.rod(8, -6, 20, 2.0, 'canopy_bark')
    for a, b in ((-4.5, 1.5), (6, 9.5)):
        m.rod(8, a, b, 2.6, 'wrap_cord')
    for y in (1.6, 9.6, 14.0):
        m.rod(8, y, y + 0.7, 2.8, 'survey_brass')
    m.gem(8, -7.2, 3.0, 3.0, 'survey_brass')
    for x, y, z in ((9.2, -2.0, 9.0), (6.8, 1.4, 9.0), (9.0, 4.0, 9.0), (7.0, 12.4, 9.1)):
        m.rbox(x, y, z, 1.6, 1.4, 0.7, 'moss', 'z', 12 * x)
    # the blade: a scoop that curves down in front of the haft
    m.box(5.2, 18.6, 6.0, 10.8, 23.6, 10.0, 'riveted_brass')
    m.ribbon([(10.0, 22.0), (13.4, 22.4), (16.0, 20.4), (16.8, 16.8)], 4.2, 2.2, 3.4, 'steel', edge='silver', edge_width=0.7, samples=2)
    m.ribbon([(10.6, 22.6), (13.4, 23.0), (15.4, 21.4)], 1.0, 0.8, 3.6, 'canopy_bark', samples=2)
    m.spike(16.6, 17.6, 17.2, 13.6, 2.0, 'silver', 1.6, 4)
    m.beam((16.2, 18.2, 8), (16.9, 14.8, 8), 0.6, 1.8, 'energy_amber', glow=True)
    # the tank: a teardrop of amber on a cradle, brass ribs and a tap
    m.cone(8, 23.4, 26.0, 2.2, 3.8, 'resin_amber', steps=3)
    m.cone(8, 26.0, 29.0, 3.8, 0.7, 'resin_amber', steps=4)
    m.rod(8, 24.0, 28.0, 2.2, 'energy_amber', depth=2.2, glow=True)
    for y in (24.6, 27.2):
        m.ring(8, y, 3.5 if y < 26 else 2.5, 0.5, 0.6, 'survey_brass', 8, plane='xz')
    m.rod(8, 29.0, 30.0, 1.6, 'brass')
    m.gem(8, 30.6, 1.1, 1.1, 'energy_amber', glow=True)
    m.beam((5.0, 22.4, 8), (2.4, 22.0, 8), 1.0, 1.0, 'brass')
    m.box(0.8, 20.6, 7.2, 2.6, 22.8, 8.8, 'dark_iron')
    m.gem(1.6, 18.8, 1.5, 1.2, 'resin_amber', glow=True)
    m.gem(1.6, 15.6, 1.1, 1.0, 'resin_amber', glow=True)
    m.gem(1.6, 12.8, 0.8, 0.8, 'resin_amber')
    # resin gathered at the foot of the blade and a glass gauge on the haft
    tube(m, 11.2, 4.0, 12.0, 1.3, 'resin_amber', glass='glass', glow=True)
    m.chain([(10.4, 14.4), (8.4, 15.2), (6.2, 14.4)], 'wrap_cord', link=1.5, thick=0.5, zc=9.4)
    for x, y in ((6.0, 21.4), (10.2, 25.4)):
        m.gem(x, y, 0.9, 0.7, 'crystal_amber', zc=10.2, glow=True)


# ------------------------------------------------------------------ fishing

@model('sounding_rod', grip=(8, 0))
def sounding_rod(m):
    # A long sounding rod: a reel that is a sonar scope, a bent bamboo blank with brass guides, a dish at the tip that listens to the
    # water and a lead on the end of the line that pings blue.
    m.rod(8, -6, 3.6, 2.0, 'wood_bamboo')
    m.rod(8, -6.6, -5, 2.8, 'brass')
    m.path([(8, 3.6), (8.4, 9), (9.4, 15), (11.2, 21), (14.0, 26)], 1.3, 1.3, 'wood_bamboo', taper=0.55)
    for a, b in ((-3.6, 1.4),):
        m.rod(8, a, b, 2.6, 'wrap_black')
    for x, y, r in ((8.2, 7.6, 0.9), (9.0, 12.4, 0.8), (10.0, 17.2, 0.75), (12.0, 22.0, 0.7)):
        m.ring(x, y, r, 0.35, 0.4, 'brass', 6, zc=8.9 - 0.2 * (y / 10))
    # the reel
    m.box(4.6, 1.0, 5.6, 11.4, 8.0, 9.6, 'riveted_brass')
    for z, d in ((9.6, 1), (5.6, -1)):
        m.box(5.0, 1.4, min(z, z + 0.5 * d), 11.0, 7.6, max(z, z + 0.5 * d), 'survey_brass')
        m.box(5.6, 2.0, min(z + 0.5 * d, z + 1.0 * d), 10.4, 7.0, max(z + 0.5 * d, z + 1.0 * d), 'sonar_sweep', glow=True)
        m.gem(8, 4.5, 4.4, 0.3, 'energy_green', zc=z + 1.1 * d, glow=True)
    m.box(11.2, 3.2, 7.4, 13.6, 5.6, 8.6, 'brass')
    m.box(13.4, 3.6, 7.2, 14.6, 5.2, 8.8, 'dark_iron')
    m.rod(7.0, 8.0, 9.4, 1.2, 'brass')
    # the dish
    m.cone(14.2, 26.6, 28.4, 0.6, 1.6, 'steel', steps=2, lean=0)
    m.ring(14.8, 28.8, 3.8, 0.8, 1.0, 'silver', 12, plane='xz')
    m.ring(14.8, 27.8, 2.6, 0.7, 0.9, 'steel', 10, plane='xz')
    m.ring(14.8, 27.0, 1.4, 0.7, 0.9, 'brass', 8, plane='xz')
    m.gem(14.8, 28.2, 1.5, 1.5, 'energy_blue', zc=8, glow=True)
    m.rod(14.8, 29.6, 30.8, 0.6, 'silver')
    m.gem(14.8, 31.2, 1.2, 1.2, 'energy_blue', glow=True)
    # the line, and a ping lead at its end
    m.path([(14.0, 26.0), (16.4, 20.0), (17.6, 13.0), (17.0, 6.0), (16.6, -1.0)], 0.35, 0.35, 'cloth_white')
    m.cone(16.6, -7.6, -1.6, 0.3, 1.5, 'steel', steps=4)
    m.ring(16.6, -4.6, 2.2, 0.35, 0.35, 'energy_blue', 8, plane='xz', glow=True)
    m.ring(16.6, -6.4, 3.0, 0.3, 0.3, 'energy_blue', 8, plane='xz', glow=True)
    m.gem(16.6, -8.2, 1.4, 1.4, 'energy_blue', glow=True)
    # coral and a barnacle ring on the butt
    for x, y, a in ((9.6, -2.2, 30), (6.4, -4.0, -30), (9.4, 0.2, 60)):
        m.rbox(x, y, 9.2, 0.9, 2.2, 0.8, 'coral_red', 'z', a)


@model('tidewheel_rod', grip=(8, 0))
def tidewheel_rod(m):
    # A tide instrument on a pole: a great dial of patinated copper with a lit water gauge in it, a pearl hub and a tide
    # float strapped to the blank. The tip carries a moon hook.
    m.rod(8, -6, 14, 1.9, 'copper_patina')
    m.rod(8, -6.8, -5.0, 2.8, 'bronze')
    for a, b in ((-4, 2), (8.5, 11.5)):
        m.rod(8, a, b, 2.5, 'wrap_cord')
    m.path([(8, 14), (8.6, 20), (10.4, 26), (13.0, 29)], 1.5, 1.5, 'copper_patina', taper=0.55)
    # the dial
    cx, cy = 8, 21.2
    m.ring(cx, cy, 6.6, 1.2, 2.2, 'copper_patina', 16, zc=8)
    m.ring(cx, cy, 5.4, 0.7, 2.6, 'brass', 14, zc=8)
    m.ring(cx, cy, 4.2, 0.5, 1.4, 'riveted_brass', 12, zc=8)
    for i in range(12):
        a = math.radians(i * 30)
        m.rbox(cx + 6.0 * math.cos(a), cy + 6.0 * math.sin(a), 8, 0.7, 1.1 if i % 3 else 1.8, 2.7, 'silver', 'z', i * 30 - 90)
    for z, d in ((10.0, 1), (6.0, -1)):
        zz = z - 0.2 * d
        m.box(cx - 3.2, cy - 3.2, min(zz, zz + 0.4 * d), cx + 3.2, cy + 3.2, max(zz, zz + 0.4 * d), 'sonar_sweep', glow=True)
        m.box(cx - 3.1, cy - 3.0, min(zz + 0.4 * d, zz + 0.8 * d), cx + 3.1, cy - 0.5, max(zz + 0.4 * d, zz + 0.8 * d), 'energy_blue', glow=True)
        m.gem(cx, cy, 1.8, 1.2, 'quartz', zc=zz + 1.2 * d)
    for a in (0, 90, 180, 270):
        r = math.radians(a + 45)
        m.beam((cx + 1.0 * math.cos(r), cy + 1.0 * math.sin(r), 8), (cx + 4.2 * math.cos(r), cy + 4.2 * math.sin(r), 8), 0.5, 0.8, 'brass')
    m.beam((cx, cy, 8), (cx + 3.4, cy + 2.6, 8), 0.5, 3.0, 'energy_red', glow=True)
    # the float: a glass tube with a lit column
    tube(m, 11.4, 1.0, 12.0, 1.7, 'energy_blue', glass='glass_blue', glow=True)
    m.gem(11.4, 6.0, 1.9, 1.9, 'saltglass', glow=True)
    for y in (3.0, 9.5):
        m.box(7.0, y, 6.8, 12.8, y + 0.7, 9.2, 'wrap_black')
    # the moon hook and a pearl lure on a line
    m.arc(14.4, 28.6, 2.4, 90, 300, 0.8, 1.0, 'silver', 7)
    m.gem(13.8, 30.6, 1.3, 1.3, 'energy_blue', glow=True)
    m.path([(16.4, 28.2), (17.2, 22.0), (16.6, 14.0), (17.2, 6.0)], 0.35, 0.35, 'cloth_white')
    m.gem(17.2, 3.6, 2.8, 2.8, 'saltglass', glow=True)
    m.crystal(17.2, -0.4, 2.0, 0.7, 'energy_blue', glow=True)
    for x, y, a in ((6.0, 11.6, -40), (9.8, 12.6, 40), (6.4, 6.0, -60)):
        m.rbox(x, y, 9.2, 0.9, 2.0, 0.7, 'coral_blue', 'z', a)


# ------------------------------------------------------------------ the helmets

@model('seamwarden_helmet', kind='helmet')
def seamwarden_helmet(m):
    # A survey helmet: a blued steel shell with a brass band, a visor of amber glass, a three lamp bar on the brow, ear defenders with
    # hoses, rock bit teeth along the crown and a seismograph vane standing up behind them.
    m.box(0.5, 4.0, 0.7, 15.5, 11.6, 15.5, 'blued_steel')
    m.cone(8, 11.6, 16.4, 7.5, 3.8, 'blued_steel', steps=5)
    m.box(0.2, 8.6, 0.4, 15.8, 10.0, 15.8, 'survey_brass')
    m.box(0.2, 5.2, 0.4, 15.8, 5.9, 15.8, 'riveted_brass')
    m.box(2.6, 4.0, 0.1, 13.4, 8.4, 0.8, 'glass_amber')
    m.box(2.8, 4.2, 0.0, 13.2, 5.0, 0.4, 'dark_iron')
    m.box(7.4, 4.0, 0.0, 8.6, 8.4, 0.5, 'brass')
    # brow lamp bar
    m.box(2.2, 10.0, -0.9, 13.8, 12.2, 0.7, 'riveted_brass')
    for x, big in ((3.6, 0), (8, 1), (12.4, 0)):
        m.ring(x, 11.1, 1.7 if big else 1.2, 0.5, 0.6, 'brass', 8, zc=-1.0)
        m.gem(x, 11.1, 2.0 if big else 1.4, 0.7, 'energy_amber', zc=-1.0, glow=True)
    m.beam((8, 12.2, -0.6), (8, 14.8, -0.6), 0.9, 0.9, 'dark_iron')
    # ear defenders and hoses
    for x in (-0.9, 15.9):
        m.box(x - 0.9, 4.2, 4.2, x + 0.9, 8.6, 10.8, 'riveted_brass')
        m.box(x - 0.5, 5.0, 5.0, x + 0.5, 7.8, 10.0, 'dark_iron')
    m.chain([(0.6, 8.2), (1.2, 10.4), (4.0, 11.8), (7.0, 11.4)], 'wrap_black', link=1.6, thick=0.45, zc=3.4)
    m.chain([(15.4, 8.2), (14.8, 10.4), (12.0, 11.8), (9.0, 11.4)], 'wrap_black', link=1.6, thick=0.45, zc=3.4)
    # rock bit teeth along the crown, front to back
    for i in range(7):
        z = 2.6 + i * 1.8
        m.rbox(8, 17.0 - 0.1 * (i - 3) ** 2, z, 1.2, 2.6, 1.2, 'silver', 'x', 0)
        m.rbox(8, 18.6 - 0.1 * (i - 3) ** 2, z, 0.7, 1.0, 0.7, 'energy_amber', 'x', 0, glow=True)
    # the vane: a plate on a stalk at the back, with the trace on both faces
    m.box(7.4, 11.0, 12.6, 8.6, 20.8, 14.4, 'dark_iron')
    m.box(8.6, 12.4, 12.2, 9.4, 19.2, 14.8, 'seismic_trace', glow=True)
    m.box(6.6, 12.4, 12.2, 7.4, 19.2, 14.8, 'seismic_trace', glow=True)
    m.gem(8, 21.4, 1.5, 1.5, 'energy_red', zc=13.5, glow=True)
    # nape plate and two core tubes slung behind
    m.box(1.4, 2.6, 14.4, 14.6, 8.4, 15.6, 'riveted_brass')
    for x in (4.4, 11.6):
        tube(m, x, 2.4, 10.4, 1.7, 'strata_core', zc=16.6)
    m.box(1.6, 3.2, 12.4, 14.4, 4.4, 16.2, 'wrap_black')


@model('lampwright_helmet', kind='helmet')
def lampwright_helmet(m):
    # A wide brimmed hat with a grow lamp for a crown: a woven brim, a leather band, a lens on the front that looks down at the
    # plants, a seedling coming up through the top and goggles pushed up on the brim.
    m.box(0.5, 5.0, 0.6, 15.5, 11.0, 15.5, 'leather_tan')
    for r, w in ((11.2, 1.8), (9.4, 2.0), (7.4, 2.4)):
        m.ring(8, 11.0, r, w, 0.9, 'wheat_gold', 12, plane='xz')
    m.ring(8, 11.6, 11.6, 0.6, 0.6, 'leather_brown', 12, plane='xz')
    m.box(0.2, 10.0, 0.2, 15.8, 11.2, 15.8, 'leather_brown')
    m.box(0.0, 9.6, 0.0, 16.0, 10.2, 16.0, 'lamp_brass')
    # the crown: a hood of brass round a lens
    m.cone(8, 11.8, 18.4, 6.4, 3.0, 'lamp_brass', steps=6)
    m.ring(8, 18.6, 3.2, 0.6, 0.8, 'brass', 10, plane='xz')
    for z, d in ((3.6, -1), (12.4, 1)):
        m.gem(8, 14.6, 5.0, 1.0, 'growlight', zc=z + 0.1 * d, glow=True)
        m.ring(8, 14.6, 3.2, 0.6, 0.9, 'riveted_brass', 8, zc=z + 0.4 * d)
    for x in (3.4, 12.6):
        m.gem(x, 14.4, 2.4, 1.0, 'growlight', zc=8, glow=True)
        m.box(x - 0.2, 12.4, 7.2, x + 0.2, 14.4, 8.8, 'brass')
    # a seedling out of the top
    m.rod(8, 18.4, 22.0, 0.8, 'leaf')
    m.rbox(6.0, 22.2, 8, 3.2, 1.6, 0.5, 'leaf', 'z', 32)
    m.rbox(10.0, 22.8, 8, 3.2, 1.6, 0.5, 'leaf', 'z', -32)
    m.rbox(8.0, 23.8, 8, 1.4, 2.6, 0.5, 'leaf', 'z', 0)
    m.gem(8, 22.0, 1.2, 1.2, 'energy_green', glow=True)
    # goggles pushed up on the brim, a seed pouch and a flower on the band
    m.box(2.8, 12.0, -3.0, 13.2, 13.0, -2.0, 'leather_dark')
    for x in (5.0, 11.0):
        m.ring(x, 12.8, 1.6, 0.6, 1.2, 'brass', 8, zc=-3.2)
        m.gem(x, 12.8, 2.0, 0.8, 'crystal_emerald', zc=-3.6, glow=True)
    m.box(14.8, 4.4, 2.6, 17.4, 8.6, 6.2, 'leather_brown')
    m.box(14.6, 8.0, 2.4, 17.6, 9.0, 6.4, 'leather_tan')
    m.gem(16.0, 6.4, 1.2, 1.0, 'wheat_gold', zc=6.5)
    m.chain([(14.8, 9.4), (13.0, 10.8), (11.0, 11.0)], 'wrap_cord', link=1.4, thick=0.45, zc=3.6)
    for x, y, tex in ((1.6, 10.6, 'crystal_ruby'), (3.2, 10.9, 'crystal_amber')):
        m.gem(x, y, 1.4, 1.2, tex, zc=0.3)
    m.box(1.8, 2.0, 0.4, 14.2, 4.6, 1.2, 'leather_dark')
    m.box(3.4, 2.4, 0.0, 12.6, 3.6, 0.6, 'lamp_brass')
    # leaf fringe on the back of the brim
    for i in range(5):
        m.rbox(3.4 + i * 2.3, 9.4, 15.8, 1.3, 3.0, 0.4, 'leaf', 'x', 25 + (i % 2) * 10)


# ------------------------------------------------------------------ the armour icons and the small things

icons('seamwarden', pieces=('chestplate', 'leggings', 'boots'), main='blued_steel', trim='survey_brass', dark='dark_iron', accent='riveted_brass', lit='energy_amber',
      arms='pads', front='core', legs='full', boots='tall')
icons('lampwright', pieces=('chestplate', 'leggings', 'boots'), main='leather_tan', trim='lamp_brass', dark='wood_dark_oak', accent='leaf', lit='energy_green',
      arms='sleeves', front='buttons', legs='wraps', boots='boots')

charm('strata_stylus', 'strata_core', 'survey_brass', accent='silver', glow='energy_amber', style='tag')
orb('weather_glass', 'glass_blue', trim='survey_brass', glow='energy_blue', size=8, style='stand')
vial('core_sample', 'strata_core', 'survey_brass', accent='silver', style='tall', glass='glass_amber')
orb('growth_lens', 'crystal_emerald', trim='lamp_brass', glow='growlight', size=8, style='ringed')
charm('rigging_cable', 'wrap_cord', 'riveted_brass', accent='steel', style='knot')
plate('tide_dial', 'sonar_sweep', trim='copper_patina', accent='brass', style='disc')
