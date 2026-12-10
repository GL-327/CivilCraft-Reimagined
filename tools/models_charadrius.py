"""What Project Charadrius left behind: clinical white hardware grown through with feathers and gold leaf, and the soot-black
rigs the rejects wore. Held things stand upright with the middle at x 8, z 8. Helmets face north (z 0)."""

import math

from models import *  # noqa: F401,F403


def quill(m, x, y, length, lean, tex='feather_white', width=1.8, depth=0.7, z=8.0, vein='gold', plane='xy', glow=False, light=False):
    """One feather standing on (x, y) and leaning `lean` degrees off straight up: to the left in the face-on plane, backwards
    (towards +z) in the side plane. A narrow base, a full middle and a pointed tip over a thin quill."""
    a = math.radians(lean)
    dy = math.cos(a)
    dh = -math.sin(a) if plane == 'xy' else math.sin(a)
    for lo, hi, w in (((0.0, 1.0, 1.0),) if light else ((0.0, 0.3, 0.5), (0.3, 0.72, 1.0), (0.72, 1.0, 0.5))):
        mid = (lo + hi) / 2 * length
        cx, cy = (x + dh * mid, y + dy * mid) if plane == 'xy' else (x, y + dy * mid)
        cz = z if plane == 'xy' else z + dh * mid
        size = (width * w, (hi - lo) * length + 0.2, depth)
        if plane == 'xy':
            m.rbox(cx, cy, cz, size[0], size[1], size[2], tex, 'z', lean, glow=glow)
        else:
            m.rbox(cx, cy, cz, size[2], size[1], size[0], tex, 'x', lean, glow=glow)
    mid = length * 0.5
    if plane == 'xy':
        m.rbox(x + dh * mid, y + dy * mid, z + depth / 2 + 0.04, 0.3, length * 0.96, 0.12, vein, 'z', lean)
    else:
        m.rbox(x + depth / 2 + 0.04, y + dy * mid, z + dh * mid, 0.12, length * 0.96, 0.3, vein, 'x', lean)
    return m


def fan(m, x, y, lengths, leans, **more):
    """A fan of feathers from one root."""
    for length, lean in zip(lengths, leans):
        quill(m, x, y, length, lean, **more)
    return m


# ------------------------------------------------------------------ the weapons

@model('bedside_lancet', grip=(8, 2))
def bedside_lancet(m):
    # A surgical lancet: gauze-wrapped enamel grip, a hospital steel blade ruled like a thermometer and a vial of what it took.
    m.rod(8, -2.5, 9, 1.9, 'enamel_white')
    for a, b in ((-1.6, 0.2), (2.4, 4.0), (6.2, 8.0)):
        m.rod(8, a, b, 2.5, 'wrap_black')
    for y in (0.2, 4.0, 8.0):
        m.rod(8, y, y + 0.55, 2.9, 'gold')
    m.gem(8, -3.6, 2.8, 2.2, 'gold')
    m.gem(8, -3.6, 1.5, 2.5, 'crystal_ruby', glow=True)
    # a pair of swept guard feathers that double as a crossguard, and a gold ricasso over them
    m.box(6.2, 9, 6.5, 9.8, 10.4, 9.5, 'gold')
    for s in (-1, 1):
        fan(m, 8 + s * 1.2, 9.6, (5.2, 4.4, 3.4), [s * -a for a in (62, 82, 100)] if s > 0 else (62, 82, 100), width=1.5, depth=0.8)
    # the blade, with a cut-out channel that runs sickly green
    m.blade(10.4, 25, 3.2, 1.4, 1.0, 'steel', steps=8, edge='silver')
    m.spike(8, 25, 8, 30, 1.7, 'silver', 0.8, 5)
    m.slab(7.55, 11, 8.45, 25.5, 1.3, 'energy_green', glow=True)
    for i in range(6):
        m.box(5.8 if i % 2 else 6.1, 12 + i * 2.1, 8.5, 6.6 if i % 2 else 6.5, 12.2 + i * 2.1, 8.56, 'dark_iron')
    # the vial: glass over green light, capped in gold, with a needle point
    m.box(11.0, 9.5, 7.2, 12.8, 20.5, 8.8, 'glass_green')
    m.box(11.3, 10.2, 7.45, 12.5, 18.5, 8.55, 'energy_green', glow=True)
    m.box(10.8, 20.5, 7.0, 13.0, 21.5, 9.0, 'gold').box(10.8, 8.9, 7.0, 13.0, 9.8, 9.0, 'gold')
    m.beam((11.9, 21.5, 8), (11.9, 25.5, 8), 0.7, 0.7, 'silver')
    m.beam((9.6, 10, 8), (11, 9.2, 8), 0.8, 1.0, 'gold')
    for dx, dy in ((14.6, 17), (2.2, 15)):
        m.gem(dx, dy, 1.3, 0.8, 'feather_white')


@model('examination_lamp', grip=(8, 0))
def examination_lamp(m):
    # A clinical examination lamp on a pole. The lamp is an eye, with feathers where a halo of lights would be.
    m.rod(8, -6, 16, 1.9, 'enamel_white')
    for y in (-3, 2, 7.5, 12.5):
        m.rod(8, y, y + 0.8, 2.7, 'gold')
    m.rod(8, -7.4, -5.5, 3.0, 'brass')
    m.chain([(9.6, -1), (10.6, 4), (10.2, 9), (9.4, 14)], 'wrap_black', link=2.0, thick=0.5, zc=9.4)
    m.box(6.4, 16, 6.2, 9.6, 18.4, 9.8, 'riveted_brass')
    m.gem(8, 17.2, 2.4, 3.8, 'gold')
    # the feather halo behind the lamp: two ranks
    cx, cy = 8, 21.5
    for i in range(10):
        a = 90 + i * 36
        x, y = cx + 4.4 * math.cos(math.radians(a)), cy + 4.4 * math.sin(math.radians(a))
        quill(m, x, y, 5.4 if i % 2 else 4.4, a - 90, width=2.0, z=7.0, light=i % 2 == 0)
    for i in range(10):
        a = 108 + i * 36
        x, y = cx + 4.4 * math.cos(math.radians(a)), cy + 4.4 * math.sin(math.radians(a))
        quill(m, x, y, 3.6, a - 90, tex='feather_dark' if i % 2 else 'feather_white', width=1.6, z=7.4, vein='silver', light=True)
    # the eye: rim, lid, iris, pupil
    m.ring(cx, cy, 4.2, 1.1, 1.6, 'gold', 14, zc=8.6)
    m.ring(cx, cy, 3.2, 0.9, 1.6, 'enamel_white', 12, zc=8.9)
    m.box(cx - 3.0, cy - 2.3, 9.1, cx + 3.0, cy + 2.3, 9.4, 'quartz')
    m.arc(cx, cy, 3.4, 20, 160, 0.7, 1.9, 'gold', 8, zc=9.0)
    m.ring(cx, cy, 1.9, 0.9, 1.9, 'crystal_blue', 8, zc=9.3)
    m.gem(cx, cy, 2.0, 1.2, 'energy_white', zc=9.6, glow=True)
    m.box(cx - 0.35, cy - 1.2, 10.3, cx + 0.35, cy + 1.2, 10.4, 'obsidian')
    for dx in (-5.2, 5.2):
        m.gem(cx + dx, cy, 1.2, 1.0, 'crystal_ruby', zc=8.6, glow=True)
    # a pair of folded wings at the joint and a spike foot
    for s in (-1, 1):
        fan(m, 8 + s * 0.6, 13, (7.5, 6.5, 5.5, 4.5), [s * -a for a in (-4, 12, 26, 42)] if s > 0 else (-4, 12, 26, 42), z=7.2 + s * 0.4, width=1.7)
    m.spike(8, -7.4, 8, -11, 2.0, 'brass', 1.6, 4)


@model('moult_bow', kind='bow', grip=(3.2, 8), scale=0.66)
def moult_bow(m):
    upper = [(3.2, 10.4), (3.8, 14.4), (5.3, 18.4), (7.2, 21.9), (8.9, 24.6)]
    lower = [(x, 16 - y) for x, y in upper]
    for limb in (upper, lower):
        m.path(limb, 1.8, 1.4, 'enamel_white', taper=0.55)
        m.path([(x + 0.5, y) for x, y in limb], 0.5, 1.8, 'gold', taper=0.6)
    # coverts: short feathers laid along the back of each limb, like the leading edge of a wing
    for sign, limb in ((1, upper), (-1, lower)):
        for i, (x, y) in enumerate(limb[:-1]):
            nx, ny = limb[i + 1]
            tangent = math.degrees(math.atan2(ny - y, nx - x)) if sign > 0 else math.degrees(math.atan2(y - ny, nx - x))
            lean = tangent - 40 if sign > 0 else -tangent - 140
            quill(m, x - 0.6, y, 5.2 - i * 0.5, lean, width=1.6, depth=0.6, z=7.3, light=True)
    # the riser: a clinical grip with a lit slit and a gold-leaf cheek plate
    m.slab(1.7, 4.6, 4.7, 11.4, 3.6, 'enamel_white')
    m.slab(1.5, 4.2, 4.9, 5.2, 3.8, 'gold').slab(1.5, 10.8, 4.9, 11.8, 3.8, 'gold')
    m.slab(2.6, 5.6, 3.6, 10.4, 4.0, 'wrap_black', zc=8.0)
    m.slab(3.0, 6.4, 3.4, 9.6, 4.3, 'energy_amber', glow=True)
    m.gem(3.2, 8, 1.8, 4.4, 'gold')
    # arrow rest and a hanging pennant of loose feathers
    m.box(4.6, 7.4, 6.8, 6.4, 8.6, 9.2, 'brass')
    for k, (dx, dy, ln) in enumerate(((0.8, 4.2, 5.0), (2.0, 3.8, 4.2), (-0.1, 3.4, 3.4))):
        quill(m, 2.6 + dx, dy, ln, 170 + k * 8, width=1.3, z=8.8 + k * 0.3, tex='feather_white', depth=0.5)
    for y in (24.2, -8.2):
        m.gem(9.0, y, 1.3, 1.4, 'crystal_ruby', glow=True)
    m.slab(8.75, -8.4, 9.05, 24.4, 0.4, 'cloth_white')


@model('borrowed_cleaver', grip=(8, 0))
def borrowed_cleaver(m):
    # A cleaver built from parts that were not made for it. The brass pins are the Understudy's own joints.
    haft(m, -6, 17, 2.0, 'wood_dark_oak', 'leather_dark', [(-4.5, 1), (5, 9.5)], cap='brass', bands=(12.5,), band='riveted_brass')
    m.gem(8, -7.4, 3.2, 2.6, 'bronze')
    m.box(6, 16.6, 5.6, 10, 19, 10.4, 'riveted_brass')
    # the head: a broad crescent of cleaver steel
    m.ribbon([(9.4, 14.5), (13.2, 15.6), (15.6, 19.8), (14.4, 24.6), (10.4, 27)], 3.4, 2.6, 1.7, 'steel', edge='silver', edge_width=0.7)
    m.slab(8, 14.4, 11.6, 27.6, 2.6, 'dark_iron')
    # grafted patches, each a different animal
    m.slab(11.4, 17, 14.2, 20, 2.1, 'chitin_crimson')
    m.slab(11.8, 21.2, 14, 24, 2.0, 'scale_green')
    m.slab(10, 24.6, 12.2, 26.4, 2.0, 'bone')
    # the back of the head: bone ridge, a hinged second jaw and a soot feather tassel
    m.teeth(7.6, 15, 7.6, 27, 5, 3.2, 'bone', side=1, depth=1.3, lean=0.3)
    m.box(3.8, 18.5, 6.9, 7.8, 21.2, 9.1, 'bronze')
    m.gem(5.4, 19.9, 2.2, 2.4, 'gold')
    m.beam((4, 19.9, 8), (1.2, 22.6, 8), 1.4, 1.0, 'rusted')
    m.beam((4, 19.9, 8), (1.4, 17.6, 8), 1.4, 1.0, 'rusted')
    for k, (dx, ln, lean) in enumerate(((0, 5.6, 168), (1.1, 4.8, 178), (-1.1, 4.4, 188))):
        quill(m, 6.2 + dx, 18.2 - k * 0.2, ln, lean, tex='feather_dark', width=1.5, depth=0.6, z=8.6, vein='brass')
    # pins and a lamp
    for x, y in ((9.2, 16.5), (13.6, 16.8), (14.6, 21.6), (13, 25.6), (10.6, 26.4)):
        m.box(x - 0.45, y - 0.45, 9.0, x + 0.45, y + 0.45, 9.55, 'gold')
    m.gem(10, 20.6, 1.9, 2.4, 'energy_red', glow=True)
    m.chain([(8, 16.4), (5.4, 13.6), (7.8, 10.6)], 'dark_iron', link=2.0, thick=0.5, zc=9.3)


@model('sunward_blade', grip=(8, 2))
def sunward_blade(m):
    # A long white-gold blade ruled like a clinical thermometer, with a halo of rays behind the guard.
    m.rod(8, -3, 8, 1.9, 'enamel_white')
    for a, b in ((-1.8, 0.4), (3, 5.2)):
        m.rod(8, a, b, 2.5, 'wrap_cord')
    m.rod(8, 0.4, 1.2, 2.9, 'gold').rod(8, 5.2, 6.0, 2.9, 'gold')
    m.gem(8, -4.1, 3.0, 2.4, 'gold')
    m.gem(8, -4.1, 1.5, 2.7, 'energy_amber', glow=True)
    # guard: swept wings of feather and gold leaf
    m.slab(4.2, 8, 11.8, 9.4, 2.4, 'gold')
    for s in (-1, 1):
        fan(m, 8 + s * 3.4, 9.0, (6.4, 5.4, 4.4), [s * -a for a in (50, 74, 98)] if s > 0 else (50, 74, 98), width=1.7, depth=0.9)
        m.gem(8 + s * 5.2, 8.7, 1.4, 1.2, 'crystal_ruby', glow=True)
    m.ring(8, 11.5, 3.0, 0.7, 1.0, 'gold', 10, zc=8.0)
    m.gem(8, 11.5, 2.3, 1.6, 'energy_amber', glow=True)
    # the blade: layered, with barbs down each edge like the vane of a feather
    m.blade(13.5, 28, 4.6, 2.4, 1.3, 'marble', steps=9, edge='gold')
    m.spike(8, 28, 8, 31.2, 2.6, 'marble', 1.0, 5)
    m.slab(7.5, 14, 8.5, 28.5, 1.6, 'quartz')
    m.slab(7.6, 14.4, 8.4, 24.5, 1.8, 'energy_amber', glow=True)
    for y in (15.5, 18, 20.5, 23, 25.5, 28):
        m.box(7.1, y, 8.85, 8.9, y + 0.22, 8.92, 'dark_iron')
    m.teeth(5.6, 15, 6.2, 27, 6, 2.0, 'feather_white', side=1, depth=0.9, lean=0.7)
    m.teeth(10.4, 15, 9.8, 27, 6, 2.0, 'feather_white', side=-1, depth=0.9, lean=0.7)
    # a halo of rays floating behind the blade
    m.ring(8, 21, 7.2, 0.5, 0.5, 'gold', 16, zc=6.6)
    for i in range(8):
        a = i * 45 + 22
        x, y = 8 + 7.2 * math.cos(math.radians(a)), 21 + 7.2 * math.sin(math.radians(a))
        m.beam((x, y, 6.6), (8 + 9.6 * math.cos(math.radians(a)), 21 + 9.6 * math.sin(math.radians(a)), 6.6), 0.6, 0.5, 'energy_amber', glow=True)


# ------------------------------------------------------------------ the helmets

@model('whitebird_helmet', kind='helmet')
def whitebird_helmet(m):
    # The frame built for the one who never came: a pale cap and brow band, a clinical head mirror on the forehead,
    # wing feathers swept from the temples and a halo that floats a hand above the crown.
    m.box(0.5, 9, 0.5, 15.5, 12.0, 15.5, 'enamel_white')
    m.cone(8, 12.0, 16.2, 7.3, 3.2, 'enamel_white', steps=4)
    m.cone(8, 15.6, 16.8, 2.0, 1.2, 'gold', steps=2)
    m.box(0.2, 8.4, 0.2, 15.8, 9.6, 15.8, 'gold')
    m.box(1.4, 9.6, 0.1, 14.6, 10.1, 0.5, 'rune_gold')
    for x in (3.5, 12.5):
        m.rod(x, 10, 14, 1.0, 'gold', depth=0.4, zc=0.3)
    m.ring(8, 11.8, 2.4, 0.7, 0.6, 'silver', 10, zc=0.3)
    m.gem(8, 11.8, 2.6, 0.35, 'silver', zc=0.35)
    m.gem(8, 11.8, 0.9, 0.5, 'obsidian', zc=0.3)
    m.gem(8, 14.0, 1.6, 0.6, 'crystal_ruby', zc=0.8, glow=True)
    # cheek guards and a nasal bar
    for s, x in ((-1, 0.0), (1, 15.2)):
        m.box(x, 5.5, 2.5, x + 0.8, 8.4, 13.5, 'enamel_white')
        m.box(x, 3.4, 4.2, x + 0.8, 5.5, 10.5, 'enamel_white')
        m.box(x - 0.1 + (0.0 if s < 0 else 0.7), 3.2, 4, x + 0.1 + (0.0 if s < 0 else 0.7), 8.5, 4.4, 'gold')
        m.gem(x + (0.2 if s < 0 else 0.6), 6.4, 1.5, 0.9, 'crystal_white', zc=8.6, axis='x', glow=True)
    m.box(7.3, 3.4, 0.0, 8.7, 8.4, 0.7, 'gold')
    m.box(6.6, 3.0, 0.0, 9.4, 4.2, 0.7, 'gold')
    # nape plate and tail feathers down the back
    m.box(1.5, 3, 14.6, 14.5, 9, 15.4, 'enamel_white').box(1.5, 8.4, 14.7, 14.5, 9.2, 15.5, 'gold')
    for i, x in enumerate((3.4, 5.7, 8, 10.3, 12.6)):
        quill(m, x, 8.6, 7.0 - abs(i - 2) * 0.9, (i - 2) * -6, width=2.4, z=15.5, depth=0.6, light=True)
    # wing feathers: out to the side and swept back
    for s in (-1, 1):
        x = 0.4 if s < 0 else 15.6
        fan(m, x, 10.8, (6.6, 8.6, 10.2), [60, 42, 24] if s < 0 else [-60, -42, -24], z=4.4, width=2.8, depth=0.8)
        fan(m, x, 11.4, (7, 9, 11), (66, 48, 32), z=8.2, width=2.8, depth=0.8, plane='yz', light=True)
    # the halo
    m.ring(8, 20, 6.4, 1.0, 1.0, 'gold', 16, zc=8.0, plane='xz')
    m.ring(8, 19.8, 5.3, 0.5, 0.5, 'energy_white', 14, zc=8.0, plane='xz', glow=True)
    for a in (0, 90, 180, 270):
        x, z = 8 + 6.4 * math.cos(math.radians(a)), 8 + 6.4 * math.sin(math.radians(a))
        m.gem(x, 20, 1.4, 1.2, 'crystal_white', zc=z, glow=True)
    for a in (45, 135, 225, 315):
        x, z = 8 + 3.2 * math.cos(math.radians(a)), 8 + 3.2 * math.sin(math.radians(a))
        m.box(x - 0.3, 15, z - 0.3, x + 0.3, 19.6, z + 0.3, 'gold')


@model('sootbird_helmet', kind='helmet')
def sootbird_helmet(m):
    # What the rejects wore: a soot-black hood with a brass beak, a red indicator lamp for an eye and a filter on each cheek.
    m.box(0.6, 3.0, 0.8, 15.4, 11.2, 15.4, 'feather_dark')
    m.cone(8, 11.2, 16.4, 7.5, 3.6, 'feather_dark', steps=5)
    m.cone(8, 16.0, 17.2, 2.4, 1.2, 'coal', steps=2)
    for y in (5, 8.4):
        m.box(0.3, y, 0.5, 15.7, y + 0.6, 15.7, 'coal')
    m.teeth(1, 3.2, 15, 3.2, 7, 2.6, 'feather_dark', side=-1, depth=1.2, zc=1.4)
    m.teeth(1, 3.2, 15, 3.2, 7, 3.4, 'feather_dark', side=-1, depth=1.2, zc=14.8)
    m.box(0.5, 0.2, 13.0, 15.5, 3.4, 15.6, 'feather_dark')
    # the open face: a dark slot between hood and beak
    m.box(2.6, 3.0, 0.1, 13.4, 4.0, 0.9, 'coal')
    m.box(3, 8.2, 0.0, 13, 9.4, 0.8, 'riveted_brass')
    m.box(3, 5.2, 0.0, 5, 8.2, 0.8, 'bronze').box(11, 5.2, 0.0, 13, 8.2, 0.8, 'bronze')
    # the beak, deepening to a point
    m.box(6.2, 4.4, -0.8, 9.8, 9.2, 0.2, 'bronze')
    m.box(6.8, 4.9, -2.0, 9.2, 8.8, -0.8, 'bronze')
    m.box(7.3, 5.4, -3.2, 8.7, 8.2, -2.0, 'brass')
    m.box(7.6, 5.8, -4.2, 8.4, 7.6, -3.2, 'brass')
    m.box(7.9, 6.2, -5.0, 8.1, 7.0, -4.2, 'gold')
    m.box(6.6, 4.4, -0.7, 9.4, 4.9, -0.0, 'riveted_brass')
    m.box(7.1, 4.0, -2.0, 8.9, 4.4, -0.9, 'dark_iron')
    m.box(7.5, 6.4, -3.0, 8.5, 7.0, -2.9, 'dark_iron')
    # the red indicator eyes in brass cages
    for x in (4.2, 11.8):
        m.ring(x, 9.6, 1.5, 0.5, 0.5, 'brass', 8, zc=0.3)
        m.gem(x, 9.6, 1.8, 0.8, 'energy_red', zc=0.45, glow=True)
        m.box(x - 0.15, 8.0, 0.0, x + 0.15, 11.2, 0.2, 'brass')
    # filter canisters on the cheeks, with hoses to the nape
    for s, x in ((-1, 0.2), (1, 13.8)):
        m.cone(x + 1.0, 2.2, 7.4, 1.0, 1.9, 'riveted_brass', zc=3.4, steps=4)
        m.cone(x + 1.0, 7.4, 8.4, 1.9, 1.4, 'brass', zc=3.4, steps=2)
        m.box(x + 0.4, 2.0, 2.8, x + 1.6, 2.5, 4.0, 'dark_iron')
        m.chain([(x + 1.0, 2.2), (x + 1.0, 1.0)], 'wrap_black', link=1.6, thick=0.5, zc=3.4)
    m.box(1.4, 1.4, 14.6, 14.6, 6.4, 15.8, 'coal')
    m.chain([(1.6, 2.4), (4.4, 1.4), (8, 1.8), (11.6, 1.4), (14.4, 2.4)], 'wrap_black', link=1.8, thick=0.6, zc=16.4)
    # the crest: dirty feathers dragged back like a mane, and a few quills standing
    for i, x in enumerate((3.5, 5.8, 8, 10.2, 12.5)):
        quill(m, x * 0.6 + 3.2, 14.6, 6.4 - abs(i - 2) * 0.8, (i - 2) * -11, tex='feather_dark', width=2.2, vein='brass', z=5.4, depth=0.8)
    for i, y in enumerate((14.6, 13.2, 11.4)):
        quill(m, 8, y, 7.6 - i * 1.2, 52 + i * 12, tex='feather_dark', width=2.3, vein='bronze', z=11 + i * 1.6, plane='yz', depth=0.9)
    for s, x in ((-1, 0.3), (1, 15.7)):
        fan(m, x, 12, (5.0, 6.4, 7.8), [32, 52, 74] if s < 0 else [-32, -52, -74], tex='feather_dark', vein='brass', z=7.0, width=2.0, depth=0.7)
        m.gem(8, 13.4, 2.0, 1.0, 'energy_red', zc=0.9, glow=True)


# ------------------------------------------------------------------ the armour icons and the small things

icons('whitebird', pieces=('chestplate', 'leggings', 'boots'), main='enamel_white', trim='gold', dark='feather_white', accent='crystal_white', lit='energy_white',
      arms='pads', front='plate', legs='full', boots='tall')
icons('sootbird', pieces=('chestplate', 'leggings', 'boots'), main='feather_dark', trim='brass', dark='coal', accent='riveted_brass', lit='energy_red',
      arms='straps', front='ribs', legs='wraps', boots='tall')

charm('patient_band', 'enamel_white', 'gold', accent='crystal_white', glow='energy_green', style='tag')
charm('dropped_primary', 'feather_white', 'gold', accent='silver', style='tooth')
plate('gold_leaf', 'gold', trim='brass', accent='rune_gold', style='sheet')
charm('ward_feather', 'feather_white', 'gold', accent='silver', style='tooth')
plate('soot_plume', 'feather_dark', trim='brass', accent='coal', style='scrap')
vial('sterile_lens', 'glass', 'silver', accent='crystal_white', glow='energy_white', style='round')
orb('indicator_lamp', 'glass', trim='riveted_brass', glow='energy_red', size=8, style='stand')
