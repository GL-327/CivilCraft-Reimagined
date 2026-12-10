"""Strange game: trophies cut from miscopied animals. Stitched hide, gut lashings, bone toggles and scrimshaw, with the wrongness
of each trophy as the showpiece. Held things stand upright with the middle at x 8, z 8. Helmets face north (z 0)."""

import math

from models import *  # noqa: F401,F403


def stairs(m, x, y, run, rise, count, thick, depth, tex, zc=8.0, cap=None, flip=1):
    """A staircase of boxes going up and out from (x, y): `run` across and `rise` up for each step. cap puts a lit tip on the last."""
    for i in range(count):
        x0 = x + flip * run * i
        y0 = y + rise * i
        xa, xb = (x0, x0 + flip * run) if flip > 0 else (x0 + flip * run, x0)
        m.box(xa, y0, zc - depth / 2, xb + (thick if flip > 0 else 0), y0 + thick, zc + depth / 2, tex)
        m.box(xb - (thick if flip > 0 else 0) if flip > 0 else xa, y0, zc - depth / 2, xb if flip > 0 else xa + thick, y0 + rise + thick, zc + depth / 2, tex)
    if cap:
        tx = x + flip * run * count
        ty = y + rise * count
        m.gem(tx, ty + 0.4, 1.5, depth * 0.8, cap, zc=zc, glow=True)
    return m


def plume(m, x, y, length, lean, z=8.0, tex='same_feather', width=1.7, depth=0.7, vein='brass'):
    """One feather standing on (x, y), leaning `lean` degrees to the left of straight up. Every one is the same feather."""
    a = math.radians(lean)
    cx, cy = x - math.sin(a) * length / 2, y + math.cos(a) * length / 2
    m.rbox(cx, cy, z, width, length, depth, tex, 'z', lean)
    m.rbox(cx - math.sin(a) * 0.1, cy, z + depth / 2 + 0.04, 0.28, length * 0.94, 0.1, vein, 'z', lean)
    m.rbox(x - math.sin(a) * (length + 0.4), y + math.cos(a) * (length + 0.4), z, width * 0.4, 1.0, depth * 0.8, tex, 'z', lean)
    return m


def toggle(m, x, y, z=8.0, angle=0, size=1.0):
    """A bone toggle on a gut loop."""
    m.rbox(x, y, z, 1.0 * size, 2.8 * size, 1.0 * size, 'bone', 'z', angle)
    m.rbox(x, y + 1.7 * size, z, 1.9 * size, 0.5 * size, 0.7 * size, 'gut_lashing', 'z', angle)


def stitch(m, x0, y0, x1, y1, z, count, tex='gut_lashing', size=0.55):
    """Cross stitches along a line, laid on a surface at depth z."""
    for k in range(count):
        t = (k + 0.5) / count
        x, y = x0 + (x1 - x0) * t, y0 + (y1 - y0) * t
        m.rbox(x, y, z, size * 2.4, 0.3, 0.2, tex, 'z', 45)
        m.rbox(x, y, z, size * 2.4, 0.3, 0.2, tex, 'z', -45)


# ------------------------------------------------------------------ the weapons

@model('skipstep_sabre', grip=(8, 2))
def skipstep_sabre(m):
    # Cut from an elk that blinked a few steps over. The blade is three pieces, each a step ahead of the last, joined by the blink.
    haft(m, -3.5, 8, 1.9, 'wood_dark_oak', 'gut_lashing', [(-2.4, 1.2), (4.6, 7.6)], cap='brass')
    for y in (2.6, 3.6):
        m.rod(8, y, y + 0.35, 2.6, 'wrap_black')
    m.rbox(8, -5.6, 8, 3.8, 1.2, 1.5, 'bone')
    m.rbox(6.2, -5.6, 8, 0.9, 1.6, 1.8, 'brass')
    m.rbox(9.8, -5.6, 8, 0.9, 1.6, 1.8, 'brass')
    m.chain([(8, -6.2), (9.4, -9), (7.6, -11.6)], 'gut_lashing', link=1.6, thick=0.5, zc=8)
    for k, (dx, ln, lean) in enumerate(((0, 4.2, 168), (1.0, 3.6, 180), (-1.0, 3.4, 192))):
        plume(m, 7.6 + dx, -10.6 - k * 0.2, ln, lean, z=8.6 + k * 0.2, width=1.3)
    # guard: a brass block with two antler tines curling forward
    m.box(5.4, 8, 6.4, 10.6, 9.8, 9.6, 'riveted_brass')
    m.slab(5.8, 8.4, 10.2, 9.4, 3.0, 'gold')
    for s in (-1, 1):
        m.arc(8 + s * 3.2, 9.6, 2.5, 200 if s < 0 else -20, 330 if s < 0 else 110, 0.9, 1.5, 'stair_antler', 7)
        m.box(8 + s * 5.4 - 0.4, 9.4, 7.3, 8 + s * 5.4 + 0.4, 12.4, 8.7, 'stair_antler')
        m.gem(8 + s * 5.4, 12.8, 1.4, 1.2, 'blink_glint', glow=True)
    m.slab(6.4, 9.8, 9.6, 12.2, 3.5, 'scrimshaw')
    toggle(m, 5.2, 7.2, z=9.2, angle=15)
    toggle(m, 10.8, 7.0, z=9.2, angle=-15)
    # the blade: three pieces, each one step along from the one before
    segs = ((12.2, 18.2, 3.2, 2.9, 0.0), (19.8, 25.4, 2.9, 2.5, 1.1), (27.0, 31.4, 2.5, 0.6, 2.2))
    for y0, y1, w0, w1, shift in segs:
        m.blade(y0, y1, w0, w1, 1.3, 'steel', steps=3, cx=8 + shift, edge='silver', fuller=('blink_glint', True))
    for y, shift in ((18.2, 0.5), (25.4, 1.6)):
        m.slab(8 + shift - 2.8, y, 8 + shift + 2.8, y + 1.6, 1.0, 'blink_glint', glow=True)
        m.slab(8 + shift - 2.2, y + 0.4, 8 + shift + 2.2, y + 1.2, 1.7, 'energy_white', glow=True)
        for s in (-1, 1):
            m.gem(8 + shift + s * 3.2, y + 0.8, 1.2, 0.9, 'blink_glint', glow=True)
    # a ghost of the blade one step behind, and a staircase of light climbing beside it
    for y0, y1, w0, w1, shift in segs[:2]:
        m.slab(8 + shift - 2.2 - w0 * 0.45, y0 + 0.4, 8 + shift - 2.2 + w0 * 0.45, y1 + 0.4, 0.4, 'blink_glint', zc=6.7, glow=True)
    stairs(m, 11.4, 12.4, 0.8, 3.4, 4, 0.7, 0.9, 'blink_glint', zc=8.0, cap='energy_white')
    for y in (12.4, 18.9, 25.9):
        m.rod(8 + (0 if y < 15 else 1.1 if y < 22 else 2.2), y, y + 0.35, 4.4, 'dark_iron', depth=1.5)
    m.gem(8, 11.0, 1.6, 2.0, 'energy_amber', glow=True)


@model('blockjaw_maul', grip=(8, 0))
def blockjaw_maul(m):
    # A jaw that kept the block it had for a head. It hits, and the hit comes back a little smaller.
    m.rod(8, -6, 13.6, 2.2, 'bone')
    m.rbox(7.0, -6.2, 8, 1.8, 1.6, 2.4, 'bone')
    m.rbox(9.0, -6.2, 8, 1.8, 1.6, 2.4, 'bone')
    for a, b in ((-3.4, -0.8), (3.2, 6.6), (9.2, 11.6)):
        m.rod(8, a, b, 2.9, 'gut_lashing')
    for y in (-0.8, 6.6):
        m.rod(8, y, y + 0.5, 3.3, 'dark_iron')
    m.chain([(10.2, 6.6), (12.0, 3.2), (10.6, 0.2)], 'gut_lashing', link=1.6, thick=0.5, zc=8.4)
    toggle(m, 10.6, -1.2, z=8.4, angle=-10)
    # the jaw cradling the block
    m.ribbon([(2.8, 26), (2.4, 20.5), (3.8, 15.8), (8, 13.6), (12.2, 15.8), (13.6, 20.5), (13.2, 26)], 2.6, 2.0, 3.4, 'bone', edge='stair_antler', edge_width=0.6, samples=2)
    m.teeth(4.2, 15.6, 11.8, 15.6, 4, 2.2, 'bone', side=1, depth=1.6)
    m.teeth(3.9, 17.4, 3.9, 24.0, 3, 2.0, 'bone', side=-1, depth=1.6)
    m.teeth(12.1, 17.4, 12.1, 24.0, 3, 2.0, 'bone', side=1, depth=1.6)
    m.box(7.2, 13.0, 6.2, 8.8, 14.6, 9.8, 'stair_antler')
    # the block: mossy stone with a face stitched on
    m.box(4.8, 17.6, 4.6, 11.2, 25.2, 11.4, 'stone')
    m.box(4.4, 24.6, 4.4, 11.6, 25.8, 11.6, 'moss')
    m.box(5.2, 21.0, 11.3, 7.4, 23.2, 11.7, 'obsidian')
    m.box(8.6, 21.4, 11.3, 10.4, 22.8, 11.7, 'obsidian')
    m.gem(6.3, 22.1, 1.6, 0.5, 'energy_amber', zc=11.8, glow=True)
    m.gem(9.5, 22.1, 0.8, 0.5, 'energy_amber', zc=11.8, glow=True)
    stitch(m, 5.4, 19.2, 10.6, 19.2, 11.5, 5)
    m.rod(8, 18.6, 19.8, 0.4, 'gut_lashing', depth=0.3, zc=11.5)
    # a halo of wrong sizes behind it, and the hit coming back smaller down the line
    m.ring(8, 21.4, 9.2, 0.7, 0.8, 'size_pulse', 12, zc=7.0, glow=True)
    for cx, cy, size in ((16.0, 26.6, 4.6), (20.6, 28.4, 3.2), (23.8, 29.6, 2.0)):
        m.box(cx - size / 2, cy - size / 2, 8 - size / 2, cx + size / 2, cy + size / 2, 8 + size / 2, 'stone')
        m.ring(cx, cy, size * 0.8, 0.4, 0.5, 'size_pulse', 6, zc=8, glow=True)
        m.gem(cx, cy, size * 0.3, 0.5, 'energy_amber', zc=8 + size * 0.5, glow=True)
    m.bar(11.4, 24.2, 13.6, 25.4, 0.5, 0.5, 'size_pulse', glow=True)
    # staircase horns on top of the block
    stairs(m, 4.8, 25.8, 0.9, 1.5, 2, 0.8, 1.2, 'stair_antler', zc=6.2)
    stairs(m, 10.8, 25.8, -0.9, 1.5, 2, 0.8, 1.2, 'stair_antler', zc=6.2, flip=-1)


@model('stairhorn_bow', kind='bow', grip=(3.2, 8), scale=0.66)
def stairhorn_bow(m):
    # Antlers that grew as a staircase make the limbs. Arrows stop on the top step and look down before they go.
    for sign in (1, -1):
        stairs(m, 3.3, 10.6 if sign > 0 else 5.4, 1.35, 2.7 * sign, 5, 1.6, 2.2, 'stair_antler', zc=8.0, cap='held_frame')
        stairs(m, 2.5, 10.2 if sign > 0 else 5.8, 1.35, 2.7 * sign, 4, 0.8, 3.0, 'wood_dark_oak', zc=8.0)
        for i in range(1, 5):
            y = 10.6 + 2.7 * i if sign > 0 else 5.4 - 2.7 * i
            m.rod(3.3 + 1.35 * i + 0.4, y - 0.1, y + 1.7, 0.7, 'gut_lashing', depth=2.7)
            m.spike(3.3 + 1.35 * i, y + (1.4 if sign > 0 else 0.2), 1.6 + 1.0 * i, y + (3.4 if sign > 0 else -1.8), 1.0, 'bone', 1.0, 3)
    # the riser: a jaw bone grip wound in gut with a scrimshaw cheek
    m.slab(1.8, 4.6, 4.6, 11.4, 3.4, 'bone')
    m.slab(2.4, 5.6, 3.8, 10.4, 4.0, 'wrap_cord')
    m.slab(1.5, 4.0, 4.9, 5.0, 3.8, 'stair_antler').slab(1.5, 11.0, 4.9, 12.0, 3.8, 'stair_antler')
    m.slab(2.6, 6.4, 4.0, 9.6, 4.3, 'scrimshaw')
    toggle(m, 1.4, 7.0, z=9.8, angle=90)
    toggle(m, 1.4, 9.0, z=6.2, angle=90)
    # the viewfinder at the arrow rest: a held frame with a still picture in it
    m.slab(4.6, 6.0, 8.6, 10.0, 0.5, 'held_frame', glow=True, zc=8.0)
    for sx in (-1, 1):
        for sy in (-1, 1):
            cx, cy = 6.6 + sx * 2.3, 8.0 + sy * 2.3
            m.box(cx - 0.4 - (0.7 if sx < 0 else 0) + (0.7 if sx > 0 else 0) * 0, cy - 0.35, 8.5, cx + 0.4 + (0.0 if sx < 0 else 0.7), cy + 0.35, 9.3, 'bone')
            m.box(cx - 0.35, cy - 0.4 - (0.7 if sy < 0 else 0), 8.5, cx + 0.35, cy + 0.4 + (0.7 if sy > 0 else 0), 9.3, 'bone')
    m.gem(6.6, 8.0, 1.2, 1.0, 'energy_white', zc=8.9, glow=True)
    m.box(4.4, 7.6, 7.0, 6.4, 8.4, 9.0, 'dark_iron')
    # the string, and a hanging bunch of the same feather
    m.slab(9.6, -7.0, 9.9, 23.0, 0.35, 'cloth_white')
    for k, (dx, dy, ln, lean) in enumerate(((0.8, 4.2, 4.6, 172), (2.0, 3.8, 4.0, 180), (-0.1, 3.4, 3.4, 188))):
        plume(m, 2.4 + dx, dy, ln, lean, z=9.6 + k * 0.3, width=1.3, depth=0.5)


@model('stowaway_spear', grip=(8, 0))
def stowaway_spear(m):
    # A spear with a rider carved on the shaft. It sits a little higher every time you look.
    haft(m, -8, 21, 1.8, 'wood_birch', 'gut_lashing', [(-4.5, 0.5), (3, 6.5), (16.5, 19.5)], cap='bone')
    m.cone(8, -11, -8, 0.4, 1.7, 'bone', steps=3)
    for y in (0.5, 6.5):
        m.rod(8, y, y + 0.5, 2.7, 'dark_iron')
    toggle(m, 9.8, 1.4, z=8.6, angle=-12)
    toggle(m, 6.2, 5.2, z=8.6, angle=12)
    # the rider: a hunter in a pelt jacket on a little scrimshaw saddle, one arm up
    m.rod(8, 10.2, 12.6, 3.0, 'scrimshaw')
    m.rod(8, 12.6, 13.2, 3.4, 'gut_lashing')
    m.box(6.6, 13.2, 6.9, 9.4, 16.6, 9.1, 'wrong_hide')
    m.box(6.9, 16.6, 7.0, 9.1, 18.8, 9.0, 'leather_tan')
    m.box(6.6, 18.4, 6.7, 9.4, 19.4, 9.3, 'wrong_hide')
    m.box(7.1, 19.4, 7.2, 8.9, 20.6, 8.8, 'wrong_hide')
    m.rbox(5.4, 15.8, 8, 0.9, 2.8, 0.9, 'wrong_hide', 'z', 30)
    m.rbox(10.7, 17.6, 8, 0.9, 3.4, 0.9, 'wrong_hide', 'z', -25)
    m.rbox(12.2, 19.6, 8, 0.4, 3.4, 0.4, 'wood_dark_oak', 'z', -25)
    m.gem(12.5, 21.6, 1.0, 0.6, 'steel')
    m.gem(7.6, 17.7, 0.5, 0.4, 'energy_amber', zc=6.8, glow=True)
    m.gem(8.5, 17.7, 0.5, 0.4, 'energy_amber', zc=6.8, glow=True)
    m.rbox(8, 12.5, 6.4, 2.6, 0.3, 0.3, 'wrong_hide', 'z', 20)
    m.rbox(6.7, 12.1, 8, 1.4, 0.5, 1.4, 'bone', 'z', 25)
    m.rbox(9.3, 12.1, 8, 1.4, 0.5, 1.4, 'bone', 'z', -25)
    # the head: a leaf of antler bone with tines and a socket of brass
    m.box(6.6, 21, 6.6, 9.4, 22.6, 9.4, 'riveted_brass')
    m.rod(8, 22.6, 23.4, 3.2, 'gut_lashing')
    m.blade(23.4, 31.6, 4.4, 0.7, 1.5, 'stair_antler', steps=6, edge='bone')
    m.slab(7.6, 23.8, 8.4, 30, 1.9, 'scrimshaw')
    m.slab(7.7, 24.4, 8.3, 29, 2.0, 'blink_glint', glow=True)
    m.teeth(5.8, 24.4, 6.5, 28.4, 3, 2.2, 'stair_antler', side=1, depth=1.0, lean=0.5)
    m.teeth(10.2, 24.4, 9.5, 28.4, 3, 2.2, 'stair_antler', side=-1, depth=1.0, lean=0.5)
    for s in (-1, 1):
        m.rbox(8 + s * 3.4, 23.8, 8, 0.9, 2.8, 1.0, 'brass', 'z', s * -25)
    # pennant of the same feather, tied under the socket
    m.chain([(8, 21), (6.4, 18.8)], 'gut_lashing', link=1.4, thick=0.45, zc=9.6)
    for k, lean in enumerate((150, 168, 186)):
        plume(m, 6.4, 18.6, 4.6 - k * 0.5, lean, z=9.6 + k * 0.3, width=1.3, depth=0.5)
    m.gem(8, 13.0, 1.0, 3.6, 'energy_amber', zc=8, glow=True)


@model('misfit_horn', grip=(8, 0))
def misfit_horn(m):
    # A ram's horn that came out the wrong size. The mouth of it is ringed in sizes that grow and shrink at once.
    m.cone(8, -6.4, 1.8, 0.7, 1.9, 'brass', steps=4)
    m.rod(8, 1.8, 3.4, 3.2, 'riveted_brass')
    m.rod(8, 3.4, 3.9, 3.6, 'gut_lashing')
    m.ribbon([(8, 3.6), (10.2, 6.0), (12.4, 9.6), (12.6, 14.4), (10.2, 18.6), (6.6, 20.0), (4.4, 17.6), (5.0, 14.2), (7.6, 13.4), (9.2, 15.2)],
             4.2, 1.5, 3.4, 'bone', edge='stair_antler', edge_width=0.9, samples=2)
    # growth rings on the horn, each one a band of gut, and the lacing between them
    for (x, y, a) in ((11.0, 7.6, 62), (12.5, 11.4, 92), (11.8, 16.2, 130), (8.8, 19.6, 160)):
        m.rbox(x, y, 8, 5.0, 0.8, 3.7, 'gut_lashing', 'z', a - 90)
    for (x, y, a) in ((11.7, 9.4, 78), (12.5, 13.0, 100), (11.0, 17.4, 140)):
        m.rbox(x, y, 8, 5.0, 0.4, 3.9, 'stair_antler', 'z', a - 90)
    m.chain([(8, 4.2), (6.0, 7.2), (4.4, 11.0), (4.0, 14.4)], 'gut_lashing', link=1.7, thick=0.5, zc=9.4)
    toggle(m, 4.0, 15.4, z=9.4, angle=0)
    # a scrimshaw plaque on the flat of the horn and a brass band at the bell
    m.rbox(11.4, 12.4, 9.8, 2.6, 4.2, 0.5, 'scrimshaw', 'z', 12)
    m.rbox(8.8, 20.0, 8, 4.6, 0.9, 4.0, 'brass', 'z', 20)
    # the mouth: three rings in different sizes, turning against each other
    for r, w, tex in ((4.2, 0.7, 'size_pulse'), (3.0, 0.6, 'size_pulse'), (1.8, 0.5, 'size_pulse')):
        m.ring(7.6, 14.6, r, w, 0.9, tex, 12, zc=8, glow=True, plane='yz' if False else 'xy')
    m.gem(8.2, 14.6, 1.2, 1.6, 'energy_white', glow=True)
    for a in range(0, 360, 60):
        x, y = 7.6 + 5.6 * math.cos(math.radians(a)), 14.6 + 5.6 * math.sin(math.radians(a))
        m.gem(x, y, 0.9 if (a // 60) % 2 else 1.5, 0.8, 'size_pulse', glow=True)
    # a huge tuft and a tiny one, tied on the same cord
    m.beam((4.6, 18.0, 8), (2.4, 21.4, 8), 1.0, 1.4, 'wrong_hide')
    for k, ln in enumerate((5.0, 2.0)):
        plume(m, 2.4 - k * 0.8, 21.4 + k * 0.6, ln, 24 + k * 30, z=8.4, width=2.0 if k == 0 else 0.8, depth=0.8)
    stairs(m, 11.6, 16.6, 0.9, 1.5, 3, 0.7, 1.1, 'stair_antler', zc=8.0, flip=1)


@model('switchback_net', grip=(8, 0))
def switchback_net(m):
    # A hand net strung with gut. Two hoops cross where the net swaps what it holds, and every weight on the rim is the same feather.
    haft(m, -6, 14.6, 1.9, 'wood_dark_oak', 'gut_lashing', [(-4, 0), (4.6, 8.6)], cap='bone', bands=(11.4,), band='brass')
    for y in (0.4, 9.2):
        m.rod(8, y, y + 0.45, 2.8, 'dark_iron')
    toggle(m, 9.8, 2.6, z=8.4, angle=-14)
    toggle(m, 6.2, 11.6, z=8.4, angle=14)
    m.box(6.4, 14.6, 6.4, 9.6, 16.6, 9.6, 'riveted_brass')
    m.gem(8, 17.2, 2.2, 3.0, 'bone')
    # hoop one is flat to you and carries the net
    cx, cy, r = 8, 24.0, 6.6
    m.ring(cx, cy, r, 1.1, 1.5, 'bone', 16, zc=8)
    m.ring(cx, cy, r + 0.2, 0.5, 1.7, 'stair_antler', 16, zc=8)
    for k in range(-3, 4):
        d = k * 1.75
        span = math.sqrt(max(0.0, (r - 0.4) ** 2 - d * d))
        m.beam((cx - span * 0.707 + d * 0.707, cy + span * 0.707 + d * 0.707, 8), (cx + span * 0.707 + d * 0.707, cy - span * 0.707 + d * 0.707, 8), 0.34, 0.5, 'gut_lashing')
        m.beam((cx - span * 0.707 + d * 0.707, cy - span * 0.707 - d * 0.707, 8.2), (cx + span * 0.707 + d * 0.707, cy + span * 0.707 - d * 0.707, 8.2), 0.34, 0.5, 'gut_lashing')
    for i in (-2, 0, 2):
        for j in (-2, 0, 2):
            if (i + j) % 4 == 0 and math.hypot(i, j) < 3.2:
                m.gem(cx + i * 1.7, cy + j * 1.7, 0.9, 0.8, 'bone', zc=8.2)
    # hoop two stands side on and crosses the first: the swap
    m.ring(cx, cy, 4.8, 0.8, 1.1, 'brass', 12, zc=8, plane='yz')
    m.ring(cx, cy, 4.8, 0.5, 1.3, 'blink_glint', 12, zc=8, plane='yz', glow=True)
    m.gem(cx, cy, 1.7, 2.4, 'energy_amber', glow=True)
    for dz in (-1, 1):
        m.gem(cx, cy + 4.8, 1.0, 1.2, 'energy_amber', zc=8 + dz * 0.01, glow=True)
    # the weights: the same feather every time, and bone toggles between them
    for k in range(7):
        a = 200 + k * 23.3
        x, y = cx + r * math.cos(math.radians(a)), cy + r * math.sin(math.radians(a))
        plume(m, x, y, 3.0, a - 90 - 180 + 360, z=8.0 + (k % 2) * 0.6, width=1.5, depth=0.6)
    for a in (-40, 20, 160):
        x, y = cx + r * math.cos(math.radians(a)), cy + r * math.sin(math.radians(a))
        toggle(m, x, y + 0.4, z=8.0, angle=a - 90, size=0.8)
    stairs(m, 13.2, 19.0, 0.7, 1.4, 2, 0.6, 1.0, 'stair_antler', zc=8.0)
    stairs(m, 2.8, 19.0, -0.7, 1.4, 2, 0.6, 1.0, 'stair_antler', zc=8.0, flip=-1)


# ------------------------------------------------------------------ the helmets

@model('wrongpelt_helmet', kind='helmet')
def wrongpelt_helmet(m):
    # A hood of three animals sewn together: the ears do not match, the eyes are two sizes and the pattern changes at the seam.
    m.box(0.6, 3.2, 0.8, 15.4, 11.4, 15.4, 'wrong_hide')
    m.cone(8, 11.4, 15.8, 7.4, 3.0, 'wrong_hide', steps=4)
    m.box(0.4, 3.0, 0.6, 7.9, 11.6, 1.2, 'wrong_hide')
    m.box(8.1, 3.0, 0.6, 15.6, 11.6, 1.2, 'leather_dark')
    m.box(8.1, 4.0, 0.3, 15.6, 5.2, 0.7, 'wrong_hide')
    m.box(0.4, 8.6, 0.3, 7.9, 9.6, 0.7, 'leather_dark')
    stitch(m, 8, 3.4, 8, 11.0, 0.15, 4, size=0.6)
    m.box(1.2, 0.2, 13.2, 14.8, 4.2, 15.8, 'wrong_hide')
    m.teeth(1, 3.4, 15, 3.4, 4, 2.2, 'wrong_hide', side=-1, depth=1.2, zc=1.4)
    # the face: a dark slot, a wide eye and a small one, and a muzzle that belongs to something else
    m.box(2.6, 5.4, 0.1, 13.4, 9.2, 0.9, 'obsidian')
    m.gem(5.0, 7.4, 2.6, 0.6, 'energy_amber', zc=0.3, glow=True)
    m.gem(11.2, 7.4, 1.0, 0.6, 'energy_amber', zc=0.3, glow=True)
    m.box(5.6, 3.0, -1.0, 10.4, 5.6, 0.2, 'wrong_hide')
    m.box(6.4, 3.4, -2.2, 9.6, 5.0, -1.0, 'wrong_hide')
    m.box(7.2, 4.2, -2.6, 8.8, 5.0, -2.2, 'obsidian')
    for s in (-1, 1):
        for k, ang in enumerate((-12, 12)):
            m.rbox(8 + s * 3.8, 3.6 + k * 0.5, -1.0, 2.6, 0.15, 0.15, 'bone', 'z', ang * s)
    m.teeth(6.2, 3.1, 9.8, 3.1, 3, 1.0, 'bone', side=-1, depth=0.6, zc=-0.6)
    # ears: a tall one and a round one, from different animals
    m.cone(3.4, 11.0, 20.4, 2.6, 0.5, 'leather_tan', steps=5)
    m.cone(3.6, 11.4, 17.4, 1.2, 0.3, 'clay_orange', steps=3, zc=7.1)
    m.cone(12.4, 11.0, 14.6, 2.9, 2.6, 'leather_dark', steps=3)
    m.cone(12.4, 14.6, 15.2, 2.0, 1.4, 'leather_dark', steps=1)
    m.cone(12.4, 11.4, 14.2, 1.8, 1.4, 'clay_brown', steps=2, zc=6.7)
    # antler stubs on the stripe side, growing as stairs
    stairs(m, 9.6, 14.8, 0.9, 1.4, 3, 0.8, 1.2, 'stair_antler', zc=5.4)
    # straps, toggles and a collar of fur
    for s, x in ((-1, 0.4), (1, 14.8)):
        m.box(x, 1.0, 2.4, x + 0.8, 7.0, 6.0, 'wrap_cord')
        toggle(m, x + (0.1 if s < 0 else 0.7), 1.0, z=4.0, angle=90)
    m.box(1.4, 0.4, 0.6, 14.6, 1.6, 15.4, 'wrap_brown')
    m.chain([(2.0, 1.2), (5.0, 0.2), (8, 0.8), (11, 0.2), (14, 1.2)], 'gut_lashing', link=1.6, thick=0.5, zc=0.6)
    m.gem(8, 12.8, 1.4, 1.0, 'size_pulse', zc=0.6, glow=True)
    m.ring(8, 12.2, 1.9, 0.4, 0.5, 'bone', 8, zc=0.4)
    # spots on one side and stripes on the other, raised so the pattern reads from the front
    for i, (x, y) in enumerate(((2.0, 9.8), (4.2, 10.4), (3.2, 7.2), (12.6, 9.4))):
        m.box(x - 0.6, y - 0.5, 0.2, x + 0.6, y + 0.5, 0.8, 'leather_dark')
    for k, y in enumerate((9.6, 10.6)):
        m.box(9.2, y, 0.2, 15.0, y + 0.5, 0.7, 'leather_dark')


@model('doorback_helmet', kind='helmet')
def doorback_helmet(m):
    # A shell cap with a brass door in the front, a crown of antlers that grew as stairs and one feather copied down the back.
    m.box(0.6, 4.0, 0.8, 15.4, 11.8, 15.4, 'door_shell')
    m.cone(8, 11.8, 15.4, 7.5, 3.4, 'door_shell', steps=4)
    m.cone(8, 15.2, 16.6, 2.6, 1.2, 'bone', steps=2)
    m.box(0.3, 4.0, 0.5, 15.7, 5.2, 15.7, 'riveted_brass')
    m.box(0.3, 10.2, 0.5, 15.7, 11.2, 15.7, 'riveted_brass')
    # the door: arched, with a frame, a knob and a keyhole, and a glow behind the slit under it
    m.box(5.6, 5.2, -0.4, 10.4, 10.4, 0.5, 'brass')
    m.box(6.2, 5.6, -0.6, 9.8, 9.6, 0.3, 'wood_dark_oak')
    m.box(6.6, 9.6, -0.5, 9.4, 10.2, 0.3, 'wood_dark_oak')
    m.gem(8, 10.4, 3.4, 0.6, 'brass', zc=0.1)
    m.box(7.9, 5.6, -0.8, 8.1, 9.6, -0.5, 'dark_iron')
    m.gem(9.0, 7.4, 0.9, 0.5, 'gold', zc=-0.7)
    m.gem(7.0, 6.2, 0.7, 0.5, 'obsidian', zc=-0.7)
    m.box(6.4, 4.2, -0.2, 9.6, 5.0, 0.2, 'energy_amber', glow=True)
    for s, x in ((-1, 2.4), (1, 12.0)):
        m.box(x, 6.4, 0.0, x + 1.6, 8.4, 0.9, 'obsidian')
        m.gem(x + 0.8, 7.4, 1.0, 0.7, 'energy_amber', zc=0.2, glow=True)
        m.rbox(x + 0.8, 8.9, 0.1, 2.0, 0.4, 0.5, 'brass', 'z', s * 12)
    # shell plates: scutes in rows with brass seams
    for k in range(4):
        m.rbox(3.0 + k * 3.4, 11.4, 4.0, 3.0, 0.5, 3.0, 'door_shell', 'x', 0)
        m.box(2.4 + k * 3.4, 10.9, 6.8, 5.6 + k * 3.4, 11.5, 8.2, 'brass')
    # the crown: two antlers growing as staircases from the temples, each step capped with a lit tip
    for s in (-1, 1):
        x = 1.6 if s < 0 else 14.4
        stairs(m, x, 11.6, 0.9, 2.4, 4, 1.2, 1.5, 'stair_antler', zc=7.8, flip=-1 if s < 0 else 1)
        stairs(m, x, 11.6, 0.8, 2.2, 3, 1.0, 1.2, 'bone', zc=5.0, flip=-1 if s < 0 else 1)
        m.gem(x + s * 3.6, 21.6, 1.4, 1.2, 'energy_amber', zc=7.8, glow=True)
        m.gem(x + s * 2.8, 17.4, 1.0, 1.0, 'energy_amber', zc=5.0, glow=True)
        m.rod(x + s * 0.2, 9.0, 11.8, 1.8, 'gut_lashing', depth=2.0, zc=7.8)
    # cheek plates with toggles and a gut strap
    for s, x in ((-1, 0.0), (1, 15.2)):
        m.box(x, 4.2, 2.4, x + 0.8, 8.0, 13.0, 'door_shell')
        m.box(x, 2.0, 4.0, x + 0.8, 4.2, 10.0, 'door_shell')
        m.box(x - 0.1, 1.4, 5.0, x + 0.9, 2.2, 8.5, 'brass')
        toggle(m, x + (-0.4 if s < 0 else 1.2), 1.2, z=6.2, angle=90)
    m.chain([(0.8, 1.6), (4, 0.6), (8, 1.0), (12, 0.6), (15.2, 1.6)], 'gut_lashing', link=1.7, thick=0.5, zc=1.0)
    # the same feather, over and over down the back
    for i, x in enumerate((2.6, 5.0, 7.4, 9.8, 12.2)):
        plume(m, x + 0.3, 11.0, 6.4 - abs(i - 2) * 0.6, (i - 2) * -9, z=15.4, width=2.3, depth=0.7)
    for i, y in enumerate((10.6, 8.6, 6.6)):
        plume(m, 8, y, 5.0 - i * 0.4, 56 + i * 10, z=13.6 + i * 0.6, width=2.0, depth=0.7)
    m.box(1.4, 2.2, 14.6, 14.6, 6.4, 15.8, 'riveted_brass')


# ------------------------------------------------------------------ the armour icons and the small things

icons('wrongpelt', pieces=('chestplate', 'leggings', 'boots'), main='wrong_hide', trim='gut_lashing', dark='leather_dark', accent='bone', lit='energy_amber',
      arms='short', front='buttons', legs='kilt', boots='tall')
icons('doorback', pieces=('chestplate', 'leggings', 'boots'), main='door_shell', trim='brass', dark='coal', accent='stair_antler', lit='energy_amber',
      arms='pads', front='plate', legs='full', boots='tall')

charm('bone_toggle', 'bone', 'gut_lashing', accent='stair_antler', style='knot')
plate('scrimshaw_lure', 'scrimshaw', trim='gut_lashing', accent='stair_antler', style='disc')
plate('wrong_pelt', 'wrong_hide', trim='gut_lashing', accent='leather_dark', style='sheet')
plate('door_shell', 'door_shell', trim='brass', accent='dark_iron', style='disc')
charm('same_feather', 'same_feather', 'brass', accent='silver', style='tooth')
charm('blockjaw', 'bone', 'stone', accent='stair_antler', style='tooth')
plate('scrimshaw_plate', 'scrimshaw', trim='bone', accent='dark_iron', style='sheet')
charm('gut_lashing', 'gut_lashing', 'bone', style='knot')


@model('stair_antler', kind='block')
def stair_antler(m):
    # A single antler that grew as a staircase, lying across the slot.
    stairs(m, 3.0, 2.4, 1.6, 2.0, 5, 1.7, 2.2, 'stair_antler', zc=8.0, cap='energy_amber')
    m.box(2.0, 1.4, 6.6, 4.6, 3.0, 9.4, 'bone')
    m.rod(3.3, 1.0, 3.6, 2.8, 'gut_lashing')
    m.spike(6.4, 6.6, 4.8, 9.6, 1.4, 'stair_antler', 1.4, 3)
    m.spike(9.6, 10.2, 8.2, 12.8, 1.4, 'stair_antler', 1.4, 3)
