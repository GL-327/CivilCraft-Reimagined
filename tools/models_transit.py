"""The Copy Transit Device: a handheld instrument that opens a way between copies of the world.

It is built from what its recipe names. An echo lattice makes the cage (three crossed frames, an octahedron of thin metal),
stuck pixels sit on its nodes and drift loose, torn facets hang off one broken edge and a runic keystone shines at the heart.

Held things stand upright: X runs across the flat of the item, Y from pommel to tip, Z through it.
"""

from models import *  # noqa: F401,F403

CENTRE = (8.0, 14.0, 8.0)
HALF_WIDE, HALF_TALL = 5.0, 8.0


def lattice(m):
    """The cage: a tall diamond facing the holder, the same diamond turned across it and a ring round the waist."""
    cx, cy, cz = CENTRE
    bottom, top = (cx, cy - HALF_TALL), (cx, cy + HALF_TALL)
    right, left = (cx + HALF_WIDE, cy), (cx - HALF_WIDE, cy)
    # The front frame. Its upper left edge is torn in the middle, so it is built in two stubs.
    edges = [(bottom, right), (right, top), (bottom, left)]
    for (x0, y0), (x1, y1) in edges:
        m.beam((x0, y0, cz), (x1, y1, cz), 0.85, 0.85, 'blued_steel', 'xy', over=0.25)
    (x0, y0), (x1, y1) = left, top
    for a, b in ((0.0, 0.36), (0.66, 1.0)):
        m.beam((x0 + (x1 - x0) * a, y0 + (y1 - y0) * a, cz), (x0 + (x1 - x0) * b, y0 + (y1 - y0) * b, cz), 0.85, 0.85, 'blued_steel', 'xy', over=0.25)
    # The side frame, whole.
    side = [((cx, bottom[1], cz), (cx, cy, cz + HALF_WIDE)), ((cx, cy, cz + HALF_WIDE), (cx, top[1], cz)),
            ((cx, top[1], cz), (cx, cy, cz - HALF_WIDE)), ((cx, cy, cz - HALF_WIDE), (cx, bottom[1], cz))]
    for p0, p1 in side:
        m.beam(p0, p1, 0.85, 0.85, 'ring_steel', 'yz', over=0.25)
    # The waist ring, lying flat, in a lighter metal so the three frames read apart.
    m.ring(cx, cy, HALF_WIDE - 0.4, 0.7, 0.7, 'silver', segs=12, zc=cz, plane='xz')


def nodes(m):
    """A stuck pixel on every point of the cage: one lit square that never changes colour with its neighbours."""
    cx, cy, cz = CENTRE
    for (x, y, z), tex in (((cx, cy + HALF_TALL, cz), 'energy_blue'), ((cx, cy - HALF_TALL, cz), 'energy_red'),
                           ((cx + HALF_WIDE, cy, cz), 'energy_green'), ((cx - HALF_WIDE, cy, cz), 'energy_magenta')):
        m.box(x - 0.75, y - 0.75, z - 0.75, x + 0.75, y + 0.75, z + 0.75, tex, glow=True)
    for z, tex in ((cz + HALF_WIDE, 'energy_white'), (cz - HALF_WIDE, 'energy_amber')):
        m.box(cx - 0.6, cy - 0.6, z - 0.6, cx + 0.6, cy + 0.6, z + 0.6, tex, glow=True)
    # Loose ones that have come off the torn edge and drift up and away.
    for x, y, z, tex in ((3.1, 19.3, 8.6, 'energy_green'), (1.9, 21.4, 7.2, 'energy_white'), (4.0, 23.2, 9.1, 'energy_magenta'),
                         (12.3, 20.3, 6.4, 'energy_blue')):
        m.box(x - 0.4, y - 0.4, z - 0.4, x + 0.4, y + 0.4, z + 0.4, tex, glow=True)


def torn(m):
    """The middle of the broken edge, shifted out of line and tilted, and four facets that came away with it."""
    cx, cy, cz = CENTRE
    x0, y0, x1, y1 = cx - HALF_WIDE, cy, cx, cy + HALF_TALL
    mid_x, mid_y = x0 + (x1 - x0) * 0.51, y0 + (y1 - y0) * 0.51
    m.rbox(mid_x - 1.7, mid_y + 0.9, cz + 1.1, 0.85, 3.7, 0.85, 'blued_steel', 'z', -14)
    m.rbox(mid_x - 2.6, mid_y + 3.2, cz + 2.0, 0.6, 1.9, 0.6, 'rune_metal', 'x', 30)
    for x, y, z, sx, sy, sz, tex, axis, angle in (
            (13.6, 20.6, 9.8, 0.5, 3.0, 2.0, 'crystal_white', 'z', 24),
            (2.1, 8.4, 5.0, 0.5, 2.6, 1.7, 'glass_purple', 'z', -31),
            (13.9, 7.2, 4.8, 2.1, 0.5, 2.7, 'prismarine', 'y', 20),
            (3.2, 24.4, 6.0, 1.7, 0.5, 2.4, 'crystal_white', 'x', 35)):
        m.rbox(x, y, z, sx, sy, sz, tex, axis, angle)


def keystone(m):
    """The runic keystone at the heart: a stone set on its corner with a glyph cut into the face and light running up and down the axis."""
    cx, cy, cz = CENTRE
    m.gem(cx, cy, 3.6, 3.0, 'obsidian', zc=cz)
    m.box(cx - 0.35, cy - 1.45, cz + 1.5, cx + 0.35, cy + 1.45, cz + 1.7, 'energy_void', glow=True)
    m.box(cx - 1.05, cy - 0.35, cz + 1.5, cx + 1.05, cy + 0.35, cz + 1.7, 'energy_void', glow=True)
    m.box(cx - 0.35, cy - 1.45, cz - 1.7, cx + 0.35, cy + 1.45, cz - 1.5, 'energy_void', glow=True)
    # The way itself: a thin line of light above and below the stone.
    m.box(cx - 0.2, cy - 6.4, cz - 0.2, cx + 0.2, cy - 2.4, cz + 0.2, 'energy_blue', glow=True)
    m.box(cx - 0.2, cy + 2.4, cz - 0.2, cx + 0.2, cy + 6.4, cz + 0.2, 'energy_blue', glow=True)


def grip(m):
    """A wrapped handle, a collar with a small dial and a thumb stud, and a pommel."""
    m.rod(8, -8.2, 0.6, 1.8, 'wrap_black')
    for y in (-6.6, -3.6, -0.6):
        m.rod(8, y, y + 0.7, 2.3, 'silver')
    m.cone(8, -10.0, -8.2, 1.2, 1.7, 'blued_steel', steps=3)
    m.box(7.45, -10.6, 7.45, 8.55, -10.0, 8.55, 'energy_green', glow=True)
    # The collar the cage stands in.
    m.box(5.6, 0.6, 5.6, 10.4, 4.6, 10.4, 'blued_steel')
    m.box(5.3, 2.2, 5.3, 10.7, 2.9, 10.7, 'rune_metal')
    m.box(6.2, 4.6, 6.2, 9.8, 5.8, 9.8, 'silver')
    m.cone(8, 5.8, 6.4, 1.6, 0.9, 'silver', steps=1, facets=4)
    # The dial on the front of the collar and the stud on its side.
    m.ring(8, 2.6, 1.3, 0.5, 0.4, 'silver', segs=8, zc=10.55)
    m.box(7.9, 2.6, 10.45, 8.2, 3.7, 10.7, 'energy_amber', glow=True)
    m.box(10.4, 1.4, 7.1, 11.5, 3.4, 8.9, 'silver')


@model('copy_transit_device', grip=(8, -3))
def copy_transit_device(m):
    grip(m)
    lattice(m)
    nodes(m)
    torn(m)
    keystone(m)
