"""The pieces missing from lines that already existed: three maces, three spears, a crossbow and the icons of two armour sets.

Held things stand upright with the middle at x 8, z 8. The crossbow is built the same way, butt down and bow end up: in the
hands it lies level, so its +z side is its top, where the bolt rides, and its -z side the underside with the trigger."""

from models import *  # noqa: F401,F403


def zspike(m, cx, cy, z0, z1, width, height, tex, steps=3, **more):
    """A wedge like m.spike, pointing along z from z0 out to z1."""
    for i in range(steps):
        share = 1 - 0.8 * i / steps
        a, b = z0 + (z1 - z0) * i / steps, z0 + (z1 - z0) * (i + 1) / steps
        m.box(cx - width * share / 2, cy - height * share / 2, a, cx + width * share / 2, cy + height * share / 2, b, tex, **more)


def flanges(m, cx, cy, half, height, out, tex, thick=1.1, zc=8.0):
    """Four flanges round a mace head: a stepped plate on each face, tallest against the head and coming to a blunt point."""
    for k, share in enumerate((1.0, 0.62, 0.3)):
        a, b = half + out * k / 3, half + out * (k + 1) / 3
        h = height * share / 2
        m.box(cx + a, cy - h, zc - thick / 2, cx + b, cy + h, zc + thick / 2, tex)
        m.box(cx - b, cy - h, zc - thick / 2, cx - a, cy + h, zc + thick / 2, tex)
        m.box(cx - thick / 2, cy - h, zc + a, cx + thick / 2, cy + h, zc + b, tex)
        m.box(cx - thick / 2, cy - h, zc - b, cx + thick / 2, cy + h, zc - a, tex)


def disc(m, cx, y0, y1, r, tex, zc=8.0, **more):
    """A round slice the way blocks make one: a square with a long plate through it each way."""
    m.box(cx - r, y0, zc - r * 0.45, cx + r, y1, zc + r * 0.45, tex, **more)
    m.box(cx - r * 0.45, y0, zc - r, cx + r * 0.45, y1, zc + r, tex, **more)
    m.box(cx - r * 0.75, y0, zc - r * 0.75, cx + r * 0.75, y1, zc + r * 0.75, tex, **more)


# ------------------------------------------------------------------ maces

@model('sporecap_mace', grip=(8, 1))
def sporecap_mace(m):
    # A mushroom that set hard: the stalk is the haft and the cap is the head. Nothing on it was carved.
    m.rod(8, -5, 13.6, 2.3, 'bone')
    m.cone(8, -7.4, -5, 1.0, 1.8, 'bone', steps=2)
    m.bar(7.3, -7.2, 5.6, -8.9, 0.45, 0.45, 'cloth_white')
    m.bar(8.7, -7.2, 10.3, -8.6, 0.45, 0.45, 'cloth_white')
    m.bar(8.0, -7.4, 8.3, -9.4, 0.4, 0.4, 'cloth_white', zc=8.8)
    for a, b in ((-2.6, -1.4), (-0.4, 0.8), (1.8, 3.0)):
        m.rod(8, a, b, 2.8, 'wrap_cord')
    # the skirt left on the stalk where the cap tore free of it
    m.cone(8, 9.4, 11.0, 2.7, 1.3, 'clay', steps=2)
    m.rod(8, 11.0, 11.5, 2.7, 'bone')
    # a second cap budding from the stalk, and a shelf of it lower down
    m.rbox(10.3, 6.0, 8, 0.9, 2.4, 0.9, 'bone', 'z', -38)
    m.box(10.2, 6.7, 6.7, 13.0, 8.0, 9.3, 'clay_brown')
    m.box(10.8, 8.0, 7.2, 12.4, 8.7, 8.8, 'clay_brown')
    m.box(10.4, 6.4, 6.9, 12.8, 6.7, 9.1, 'clay')
    m.box(5.0, 3.6, 7.0, 6.9, 4.1, 9.0, 'clay_brown')
    m.box(5.6, 4.1, 7.3, 6.9, 4.5, 8.7, 'clay_brown')
    # gills, pale and close set, with the cold light of the dark it grew in between them
    disc(m, 8, 13.4, 14.3, 4.6, 'clay')
    disc(m, 8, 13.15, 13.45, 3.9, 'energy_green', glow=True)
    for k in range(4):
        m.rbox(8, 13.3, 8, 0.4, 0.4, 8.6, 'bone', 'y', k * 45)
    # the cap: a dark lip, a belly and a dome
    disc(m, 8, 14.0, 14.5, 5.4, 'brick_red')
    for y0, y1, r in ((14.3, 15.6, 5.2), (15.6, 18.6, 6.0), (18.6, 20.2, 5.4), (20.2, 21.6, 4.4), (21.6, 22.7, 3.2), (22.7, 23.4, 1.9)):
        disc(m, 8, y0, y1, r, 'wart')

    def wart(side, y, off, w, h, r=6.0):
        """A pale scab on one of the four faces: 0 front, 1 right, 2 back, 3 left."""
        a, b = (8 - r - 0.25, 8 - r + 0.1) if side in (0, 3) else (8 + r - 0.1, 8 + r + 0.25)
        if side in (0, 2):
            m.box(8 + off - w / 2, y, a, 8 + off + w / 2, y + h, b, 'quartz')
        else:
            m.box(a, y, 8 + off - w / 2, b, y + h, 8 + off + w / 2, 'quartz')

    for side, y, off, w, h in ((0, 16.6, -1.2, 1.9, 1.4), (0, 17.4, 1.4, 1.2, 0.9), (1, 16.9, -0.7, 2.0, 1.3), (1, 16.1, 1.5, 1.0, 0.8),
                               (2, 16.8, 1.0, 1.9, 1.3), (2, 16.2, -1.4, 1.1, 0.9), (3, 16.5, 0.6, 1.9, 1.4), (3, 17.5, -1.3, 1.2, 0.8)):
        wart(side, y, off, w, h)
    for side, off, w in ((0, 0.9, 1.2), (1, -0.4, 1.4), (2, -0.7, 1.1), (3, 0.5, 1.3)):
        wart(side, 14.7, off, w, 0.7, 5.2)
        wart(side, 18.9, -off, w, 0.8, 5.4)
    for side, off, w in ((0, -0.8, 1.2), (2, 0.6, 1.3)):
        wart(side, 20.5, off, w, 0.7, 4.4)
    # the corners of the belly carry them too
    for sx, sz, y in ((-1, -1, 16.4), (1, -1, 17.2), (1, 1, 16.3), (-1, 1, 17.0)):
        m.box(8 + sx * 3.3 - 0.6, y, 8 + sz * 4.5 - 0.2, 8 + sx * 3.3 + 0.6, y + 1.1, 8 + sz * 4.5 + 0.2, 'quartz')
        m.box(8 + sx * 4.5 - 0.2, y + 0.3, 8 + sz * 3.4 - 0.5, 8 + sx * 4.5 + 0.2, y + 1.2, 8 + sz * 3.4 + 0.5, 'quartz')
    for x, y, z, w, d in ((7.0, 23.4, 7.2, 1.8, 1.7), (4.6, 21.6, 6.9, 1.2, 1.5), (9.9, 21.6, 9.6, 1.4, 1.1), (6.6, 22.7, 9.4, 1.3, 0.9),
                          (9.2, 22.7, 6.0, 1.1, 1.2), (3.4, 20.2, 9.0, 1.1, 1.4), (11.2, 20.2, 5.4, 1.3, 1.1), (5.8, 20.2, 3.6, 1.4, 1.0),
                          (9.6, 20.2, 11.6, 1.2, 1.0), (2.6, 18.6, 6.2, 1.0, 1.3), (12.6, 18.6, 8.6, 0.9, 1.4)):
        m.box(x, y, z, x + w, y + 0.3, z + d, 'quartz')
    # a bite out of the rim where it has already been used
    m.box(12.9, 14.1, 6.6, 14.25, 16.0, 8.8, 'clay')
    # spores it has not finished letting go of
    m.gem(15.6, 12.4, 0.7, 0.4, 'energy_green', glow=True)
    m.gem(1.2, 11.2, 0.6, 0.4, 'energy_green', zc=9.4, glow=True)
    m.gem(13.4, 10.6, 0.5, 0.4, 'energy_green', zc=6.4, glow=True)


@model('ironbark_mace', grip=(8, 1))
def ironbark_mace(m):
    # An oak root that grew round its own iron. The bands only keep it shut.
    haft(m, -6, 15.4, 2.0, 'wood_dark_oak', 'leather_dark', [(-3.3, -1.9), (-1.0, 0.4), (1.3, 2.7)], cap='riveted_iron')
    m.ring(8, -8.6, 1.4, 0.55, 0.6, 'dark_iron', 8)
    for y in (5.6, 12.0):
        m.rod(8, y, y + 0.8, 2.8, 'dark_iron')
    m.rbox(9.2, 8.8, 8, 1.3, 1.3, 1.5, 'wood_oak', 'z', 45)
    m.rbox(6.9, 10.4, 8.3, 1.0, 1.0, 1.2, 'wood_oak', 'z', 45)
    # roots running down from the head and biting into the haft
    m.path([(4.9, 17.6), (5.7, 14.6), (6.9, 12.9)], 1.2, 1.2, 'wood_oak', taper=0.5)
    m.path([(11.1, 17.6), (10.4, 15.0), (9.2, 13.4)], 1.2, 1.2, 'wood_oak', taper=0.5)
    m.path([(8.4, 17.0), (8.7, 14.4), (8.1, 12.9)], 1.0, 1.1, 'wood_oak', zc=9.5, taper=0.5)
    m.path([(7.6, 17.0), (7.3, 14.8), (7.9, 13.4)], 1.0, 1.1, 'wood_oak', zc=6.5, taper=0.5)
    # the head: a burl with the bark still on its belly and heartwood at both ends
    m.box(4.7, 16.6, 4.7, 11.3, 24.6, 11.3, 'wood_oak')
    m.box(4.0, 18.0, 4.0, 12.0, 23.2, 12.0, 'wood_dark_oak')
    m.box(5.5, 24.6, 5.5, 10.5, 25.6, 10.5, 'wood_oak')
    m.box(6.5, 25.6, 6.5, 9.5, 26.3, 9.5, 'wood_birch')
    m.box(5.3, 15.9, 5.3, 10.7, 16.6, 10.7, 'wood_dark_oak')
    # two bands the wood has swallowed at the corners, riveted where they still show
    for y in (18.5, 21.6):
        m.box(3.7, y, 3.7, 12.3, y + 1.1, 12.3, 'riveted_iron')
        for cx, cz in ((3.7, 3.7), (12.3, 3.7), (3.7, 12.3), (12.3, 12.3)):
            m.box(cx - 0.75, y - 0.45, cz - 0.75, cx + 0.75, y + 1.55, cz + 0.75, 'wood_dark_oak')
        for c in (5.6, 8.0, 10.4):
            for far in (3.45, 12.25):
                m.box(c - 0.25, y + 0.3, far, c + 0.25, y + 0.8, far + 0.3, 'steel')
                m.box(far, y + 0.3, c - 0.25, far + 0.3, y + 0.8, c + 0.25, 'steel')
    # four flanges driven in between the bands
    flanges(m, 8, 20.6, 4.0, 6.4, 3.4, 'steel')
    for s in (-1, 1):
        m.box(8 + s * 4.0 - 0.3, 17.2, 7.2, 8 + s * 4.0 + 0.3, 24.0, 8.8, 'dark_iron')
        m.box(7.2, 17.2, 8 + s * 4.0 - 0.3, 8.8, 24.0, 8 + s * 4.0 + 0.3, 'dark_iron')
    # a spike through the crown, and one green shoot the iron did not stop
    m.cone(8, 26.3, 28.6, 1.15, 0.2, 'steel', steps=4)
    m.rod(8, 26.0, 26.5, 2.6, 'dark_iron')
    m.bar(10.3, 25.2, 12.3, 27.6, 0.5, 0.5, 'wood_oak', zc=9.6)
    m.rbox(13.0, 28.3, 9.6, 2.0, 1.1, 0.45, 'leaf', 'z', 38)
    m.rbox(11.3, 27.6, 9.9, 1.4, 0.8, 0.4, 'leaf', 'z', -25)
    m.rbox(12.4, 26.4, 9.3, 1.2, 0.7, 0.4, 'leaf', 'z', 5)


@model('soulwick_censer', grip=(8, 1), motion='hammer')
def soulwick_censer(m):
    # A burner on a chain. What smoulders in it was not put there by anyone.
    haft(m, -6, 10.6, 1.9, 'wood_charred', 'cloth_black', [(-3.1, -1.5), (-0.5, 1.1), (2.1, 3.7)], cap='silver')
    m.cone(8, -9.2, -7.2, 0.25, 1.0, 'silver', steps=3)
    for y in (5.2, 9.0):
        m.rod(8, y, y + 0.7, 2.7, 'silver')
    # a strip of the dark cloth tied under the top band, cold light in its hem
    m.rbox(6.1, 7.2, 8, 0.5, 3.6, 1.7, 'cloth_black', 'z', 12)
    m.rbox(5.75, 5.5, 8, 0.5, 0.5, 1.7, 'energy_blue', 'z', 12, glow=True)
    m.rbox(6.6, 7.6, 9.3, 0.5, 2.8, 1.2, 'cloth_black', 'z', 20)
    # the bone ring of the staff it goes with
    m.rod(8, 10.4, 11.2, 2.7, 'silver')
    m.ring(8, 13.1, 2.2, 0.95, 1.1, 'bone', 10)
    # four links of chain, swung out
    m.chain([(8.7, 15.1), (10.1, 16.9), (11.5, 18.3), (12.1, 19.5)], 'silver', link=1.5, thick=0.42)
    cx, base = 12.2, 19.8
    # the bowl on its foot
    m.rod(cx, base - 0.5, base + 0.3, 1.5, 'rune_metal')
    m.cone(cx, base + 0.2, base + 2.2, 2.0, 3.6, 'silver', steps=3)
    # the band between bowl and lid, and four flanges on it: this is a mace
    m.cone(cx, base + 2.2, base + 3.1, 3.9, 3.9, 'rune_metal', steps=1)
    flanges(m, cx, base + 2.65, 3.9, 2.4, 2.2, 'silver', thick=1.0)
    # the fire, and the pierced lid over it
    m.cone(cx, base + 3.1, base + 6.4, 2.9, 0.7, 'energy_blue', steps=4, glow=True)
    for s in (-1, 1):
        m.bar(cx + s * 3.5, base + 3.1, cx + s * 1.0, base + 6.8, 0.7, 0.9, 'silver')
        m.beam((cx, base + 3.1, 8 + s * 3.5), (cx, base + 6.8, 8 + s * 1.0), 0.9, 0.7, 'silver', plane='yz')
    m.ring(cx, base + 4.8, 2.6, 0.5, 0.55, 'silver', 8, zc=8, plane='xz')
    m.rod(cx, base + 6.6, base + 7.4, 2.4, 'rune_metal')
    m.cone(cx, base + 7.4, base + 9.0, 0.9, 0.2, 'silver', steps=3)
    m.gem(cx, base + 8.2, 1.4, 0.7, 'bone')
    # smoke that leans toward whoever is nearest
    m.gem(cx + 1.2, base + 9.6, 1.0, 0.45, 'energy_blue', glow=True)
    m.gem(cx + 2.0, base + 10.5, 0.75, 0.4, 'energy_blue', glow=True)
    m.gem(cx + 1.6, base + 11.2, 0.5, 0.35, 'energy_blue', zc=8.6, glow=True)


# ------------------------------------------------------------------ spears

@model('gourd_pike', grip=(8, 2), motion='polearm')
def gourd_pike(m):
    # A pike with a gourd lantern hung under the point. The candle in it has not gone out since the autumn it was cut.
    haft(m, -11, 21.4, 1.7, 'wood_oak', 'wrap_cord', [(-1.6, 0.2), (1.5, 3.3), (4.6, 6.4)])
    m.cone(8, -13.4, -11, 0.3, 1.15, 'wood_charred', steps=3)
    for y in (-6.6, 12.2):
        m.rod(8, y, y + 0.8, 2.3, 'moss')
    # a vine up the shaft
    for y, x, lean, z in ((8.2, 9.3, 32, 8.5), (10.4, 6.7, -34, 7.5), (14.6, 9.2, 28, 7.4), (17.0, 6.8, -30, 8.6)):
        m.rbox(x, y, z, 1.7, 0.95, 0.4, 'leaf', 'z', lean)
    m.path([(8.9, 7.0), (7.1, 9.6), (8.9, 13.6), (7.1, 16.4), (8.6, 19.0)], 0.4, 0.4, 'moss', zc=8.95)
    # socket and a yard lashed across it
    m.rod(8, 20.6, 22.5, 2.6, 'copper')
    m.rod(8, 21.0, 21.5, 3.0, 'wrap_cord')
    m.bar(4.6, 21.9, 12.8, 21.9, 1.0, 1.0, 'wood_dark_oak')
    m.rbox(8, 21.9, 8, 1.9, 1.9, 1.5, 'wrap_cord', 'z', 45)
    # the head: a long leaf of fire hardened wood with the ember still in its spine
    m.blade(22.5, 31.8, 4.2, 0.6, 1.35, 'wood_charred', steps=7, edge='wood_oak', fuller=('energy_amber', True))
    m.slab(7.1, 22.5, 8.9, 24.6, 1.7, 'wood_oak')
    # the lantern on its wire
    gx, gy = 12.4, 15.3
    m.chain([(gx, 21.4), (gx, 18.7)], 'dark_iron', link=1.2, thick=0.34)
    m.box(gx - 2.3, gy - 2.0, 5.7, gx + 2.3, gy + 2.0, 10.3, 'pumpkin_side')
    m.box(gx - 1.9, gy - 2.5, 6.1, gx + 1.9, gy + 2.5, 9.9, 'pumpkin_side')
    m.box(gx - 2.6, gy - 1.2, 6.3, gx + 2.6, gy + 1.2, 9.7, 'pumpkin_side')
    m.rbox(gx + 0.2, gy + 2.9, 8, 0.8, 1.1, 0.8, 'moss', 'z', -14)
    m.rbox(gx + 0.9, gy + 3.3, 8, 1.3, 0.5, 0.6, 'leaf', 'z', 20)
    for z in (5.62, 10.38):
        m.gem(gx - 1.0, gy + 0.6, 1.0, 0.16, 'shroomlight', zc=z, glow=True)
        m.gem(gx + 1.0, gy + 0.6, 1.0, 0.16, 'shroomlight', zc=z, glow=True)
        m.slab(gx - 1.3, gy - 1.3, gx + 1.3, gy - 0.8, 0.16, 'shroomlight', zc=z, glow=True)
        m.slab(gx - 0.6, gy - 0.9, gx - 0.2, gy - 0.5, 0.16, 'shroomlight', zc=z, glow=True)
        m.slab(gx + 0.4, gy - 0.9, gx + 0.8, gy - 0.5, 0.16, 'shroomlight', zc=z, glow=True)
    # two leaves of the season tied to the short end of the yard
    m.rbox(5.0, 19.9, 8, 1.3, 2.5, 0.4, 'clay_orange', 'z', 10)
    m.rbox(4.0, 20.3, 8.35, 1.0, 2.0, 0.4, 'clay_yellow', 'z', 28)
    m.rbox(5.6, 20.4, 7.65, 0.9, 1.6, 0.4, 'brick_red', 'z', -12)


@model('magmaweave_harpoon', grip=(8, 2), motion='polearm')
def magmaweave_harpoon(m):
    # For what the rod brings up and the line cannot hold.
    haft(m, -10, 20, 1.8, 'obsidian', 'scale_red', [(-2.2, 0.0), (1.0, 3.2), (4.2, 6.4)], cap='brass')
    m.ring(8, -12.9, 1.5, 0.6, 0.7, 'brass', 8)
    for y in (9.2, 15.6):
        m.rod(8, y, y + 0.8, 2.6, 'brass')
    # the line: tied off at the upper band, coiled on the shaft and run down to the eye at the butt
    for k in range(5):
        m.rbox(8, 10.5 + k * 0.95, 8, 2.75, 0.55, 2.75, 'wrap_cord', 'z', 10)
    m.path([(9.3, 10.2), (10.0, 6.0), (9.6, 0.4), (10.1, -6.0), (9.0, -11.6)], 0.42, 0.42, 'wrap_cord', zc=9.0)
    # a molten fin along the shaft under the socket
    m.fin(8.9, 19.4, 8.9, 13.4, 3.1, 'energy_amber', depth=0.5, sweep=0.55, side=1, glow=True)
    m.slab(8.7, 13.2, 9.3, 19.6, 0.9, 'scale_red')
    # socket
    m.rod(8, 19.4, 20.3, 3.0, 'dark_iron')
    m.cone(8, 20.3, 22.6, 1.75, 1.15, 'brass', steps=3)
    # the point: black glass with a vein of magma
    m.blade(22.6, 31.8, 3.4, 0.5, 1.4, 'obsidian', steps=8, edge='dark_iron', fuller=('magma', True))
    # two great barbs swept back from under the point, lit along the inner edge, and two small ones above
    for s in (-1, 1):
        m.ribbon([(8 + s * 1.1, 26.6), (8 + s * 3.6, 24.4), (8 + s * 5.0, 21.0), (8 + s * 5.3, 18.4)], 1.9, 0.5, 1.1, 'obsidian', samples=2)
        m.bar(8 + s * 2.0, 25.2, 8 + s * 3.9, 22.2, 0.35, 1.25, 'magma', glow=True)
        m.spike(8 + s * 0.9, 29.6, 8 + s * 2.9, 27.6, 1.3, 'obsidian', depth=0.9)
    m.rod(8, 22.4, 23.3, 2.9, 'scale_red')


@model('warp_javelin', grip=(8, 4), motion='polearm')
def warp_javelin(m):
    # It leaves the hand and you leave with it. Part of the shaft has already gone.
    m.rod(8, -9, 11.6, 1.5, 'wood_warped')
    m.rod(8, 17.0, 21.6, 1.5, 'wood_warped')
    for a, b in ((1.6, 3.2), (4.0, 5.6), (6.4, 8.0)):
        m.rod(8, a, b, 2.0, 'wrap_black')
    for y in (-3.2, 10.6, 17.0):
        m.rod(8, y, y + 0.8, 2.2, 'chitin_teal')
    # the slip: a length of the shaft sits to one side of where it should be, with a ring at each end of the gap
    m.rod(9.5, 12.0, 16.6, 1.5, 'wood_warped')
    m.rod(9.5, 13.6, 14.4, 2.2, 'chitin_teal')
    m.rod(8, 11.6, 17.0, 0.5, 'energy_magenta', glow=True)
    for y in (11.7, 16.9):
        m.ring(8.7, y, 2.5, 0.42, 0.45, 'energy_magenta', 10, zc=8, plane='xz', glow=True)
    # tail vanes of filament and a counterweight
    for s in (-1, 1):
        m.fin(8 + s * 0.6, -4.2, 8 + s * 0.6, -9.4, 2.7, 'glass_purple', depth=0.4, sweep=0.9, side=s)
        m.box(7.8, -9.0, 8 + s * 0.7, 8.2, -4.4, 8 + s * 2.7, 'glass_purple')
        m.box(7.8, -9.6, 8 + s * 0.7, 8.2, -9.0, 8 + s * 2.0, 'crystal_amethyst')
    m.cone(8, -10.8, -9, 0.35, 1.05, 'crystal_amethyst', steps=3)
    # the head: a long shell of chitin over void, with two barbs swept back
    m.rod(8, 21.4, 23.2, 2.4, 'void_matter')
    m.rod(8, 22.0, 22.6, 2.9, 'crystal_amethyst')
    m.blade(23.2, 31.8, 3.2, 0.4, 1.25, 'chitin_teal', steps=8, edge='crystal_amethyst', fuller=('energy_magenta', True))
    for s in (-1, 1):
        m.fin(8 + s * 1.2, 26.2, 8 + s * 1.2, 21.4, 2.5, 'chitin_teal', depth=0.8, sweep=0.85, side=s)
        m.bar(8 + s * 1.5, 25.6, 8 + s * 3.4, 22.2, 0.3, 0.9, 'crystal_amethyst')


# ------------------------------------------------------------------ the crossbow

def _stalker_crossbow(m, loaded):
    # The tiller is a thighbone, the prod two horns lashed nose to nose, the string gut.
    m.rod(8, -3, 24.4, 2.0, 'bone')
    m.rbox(7.0, -4.3, 8, 1.9, 2.6, 2.3, 'bone', 'z', 12)
    m.rbox(9.0, -4.3, 8, 1.9, 2.6, 2.3, 'bone', 'z', -12)
    for a, b in ((0.0, 1.6), (2.4, 4.0), (4.8, 6.4)):
        m.rod(8, a, b, 2.6, 'leather_brown')
    m.rod(8, 7.0, 7.6, 2.5, 'copper')
    # hide along both cheeks of the stock, stitched on
    for s in (-1, 1):
        m.box(8 + s * 1.0, 11.4, 6.9, 8 + s * 1.35, 19.4, 9.1, 'leather_tan')
        for y in (12.4, 14.4, 16.4, 18.4):
            m.box(8 + s * 1.3, y, 7.7, 8 + s * 1.5, y + 0.5, 8.3, 'gut_lashing')
    # trigger: a fang under the stock, and a guard of bent copper
    m.rbox(8, 8.6, 6.2, 0.7, 0.8, 2.0, 'bone', 'x', -20)
    m.box(7.7, 6.6, 5.0, 8.3, 10.6, 5.4, 'copper')
    m.box(7.7, 6.6, 5.0, 8.3, 7.0, 7.0, 'copper')
    m.box(7.7, 10.2, 5.0, 8.3, 10.6, 7.0, 'copper')
    # the nut and the bolt channel on top
    m.box(7.1, 9.0, 8.9, 8.9, 10.4, 9.9, 'copper')
    m.box(7.5, 10.4, 8.95, 8.5, 24.4, 9.2, 'wood_dark_oak')
    # the prod: two horns, tips swept back, bound at the nose
    left = [(8.0, 21.8), (5.0, 21.3), (2.4, 19.8), (0.7, 17.4), (0.0, 14.8)]
    m.path(left, 1.7, 1.5, 'wood_charred', zc=8.5, taper=0.5)
    m.path([(16 - x, y) for x, y in left], 1.7, 1.5, 'wood_charred', zc=8.5, taper=0.5)
    for x, y in ((4.4, 21.2), (2.0, 19.4)):
        m.rbox(x, y, 8.5, 0.6, 2.0, 1.8, 'bone', 'z', 62 if x > 3 else 40)
        m.rbox(16 - x, y, 8.5, 0.6, 2.0, 1.8, 'bone', 'z', -62 if x > 3 else -40)
    for x in (0.0, 16.0):
        m.box(x - 0.55, 13.6, 7.9, x + 0.55, 15.0, 9.1, 'copper')
    m.rod(8, 20.4, 23.0, 2.9, 'gut_lashing', depth=2.6)
    m.rbox(8, 21.7, 9.9, 3.4, 0.5, 0.3, 'gut_lashing', 'z', 35)
    m.rbox(8, 21.7, 9.9, 3.4, 0.5, 0.3, 'gut_lashing', 'z', -35)
    # stirrup
    m.ring(8, 26.0, 1.9, 0.6, 0.8, 'copper', 8)
    m.rod(8, 24.0, 24.8, 2.5, 'copper')
    # two claws for a sight
    for s in (-1, 1):
        zspike(m, 8 + s * 0.75, 23.4, 9.4, 11.2, 0.6, 0.8, 'bone')
    # feathers off the last thing it brought down, tied to one limb
    m.rbox(3.2, 17.9, 8.5, 1.0, 3.0, 0.4, 'feather_red', 'z', 24)
    m.rbox(2.2, 17.4, 8.9, 0.9, 2.6, 0.4, 'feather_dark', 'z', 40)
    m.rbox(3.9, 19.6, 8.5, 0.5, 0.9, 0.6, 'gut_lashing', 'z', 24)
    if not loaded:
        m.bar(0.2, 14.4, 15.8, 14.4, 0.34, 0.34, 'gut_lashing', zc=9.4)
        return
    # spanned: the string is back on the nut and a bolt lies in the channel
    m.bar(0.2, 14.4, 7.6, 9.9, 0.34, 0.34, 'gut_lashing', zc=9.4)
    m.bar(15.8, 14.4, 8.4, 9.9, 0.34, 0.34, 'gut_lashing', zc=9.4)
    m.rod(8, 9.8, 25.0, 0.7, 'wood_oak', zc=9.6)
    m.cone(8, 25.0, 28.4, 0.95, 0.15, 'deepslate', zc=9.6, steps=4, facets=4)
    m.rod(8, 24.6, 25.2, 1.1, 'gut_lashing', zc=9.6)
    for s in (-1, 1):
        m.rbox(8 + s * 0.75, 11.6, 9.6, 0.9, 2.6, 0.25, 'feather_red', 'z', s * 12)
    m.box(7.85, 10.4, 9.9, 8.15, 13.0, 10.9, 'feather_dark')


@model('wildstalker_crossbow', grip=(8, 3), motion='crossbow')
def wildstalker_crossbow(m):
    _stalker_crossbow(m, False)


@model('wildstalker_crossbow_charged', grip=(8, 3), motion='crossbow_loaded')
def wildstalker_crossbow_charged(m):
    _stalker_crossbow(m, True)


# ------------------------------------------------------------------ helmets, worn as models

@model('magmaweave_helmet', kind='helmet')
def magmaweave_helmet(m):
    # A diver's helm of cooled crust. The cracks in it never closed, and the fin of what it was made from still stands on the crown.
    m.box(0.8, 2.8, 0.8, 15.2, 12.2, 15.2, 'obsidian')
    disc(m, 8, 12.2, 13.6, 7.0, 'obsidian')
    disc(m, 8, 13.6, 14.8, 5.4, 'obsidian')
    # a brass collar and an apron of scale over the neck
    m.box(0.4, 1.4, 0.4, 15.6, 2.8, 15.6, 'brass')
    m.box(1.0, 0.0, 9.0, 15.0, 1.6, 15.5, 'scale_red')
    m.teeth(1.2, 0.2, 14.8, 0.2, 5, 1.5, 'scale_red', side=-1, depth=0.8, zc=15.2)
    for x in (2.4, 6.0, 9.6, 13.2):
        m.box(x - 0.35, 1.75, 0.15, x + 0.35, 2.45, 0.45, 'copper')
    # the great porthole: smoked glass in a bolted ring, and two lights behind it
    m.box(4.4, 4.0, 0.45, 11.6, 11.2, 0.85, 'glass_amber')
    m.ring(8, 7.6, 3.9, 1.0, 1.1, 'brass', 10, zc=0.45)
    for bx, by in ((8, 12.0), (8, 3.2), (3.6, 7.6), (12.4, 7.6)):
        m.box(bx - 0.4, by - 0.4, -0.3, bx + 0.4, by + 0.4, 0.1, 'copper')
    m.gem(6.4, 8.0, 1.5, 0.3, 'energy_amber', zc=0.55, glow=True)
    m.gem(9.6, 8.0, 1.5, 0.3, 'energy_amber', zc=0.55, glow=True)
    m.box(7.7, 4.0, 0.2, 8.3, 11.2, 0.6, 'brass')
    # a small port over each ear
    for x in (0.55, 15.45):
        m.ring(x, 7.8, 1.9, 0.7, 0.7, 'brass', 8, zc=7.2, plane='yz')
        m.box(x - 0.2, 6.5, 5.9, x + 0.2, 9.1, 8.5, 'energy_amber', glow=True)
        for k in range(3):
            m.box(x - 0.25, 4.0, 10.6 + k * 1.3, x + 0.25, 6.6, 11.2 + k * 1.3, 'scale_red')
    # the cracks: bright where they are deep
    m.path([(1.3, 11.6), (2.6, 10.4), (2.0, 8.8), (3.0, 7.4)], 0.42, 0.2, 'magma', zc=0.72, glow=True)
    m.path([(14.7, 4.2), (13.3, 5.2), (13.8, 6.8)], 0.42, 0.2, 'magma', zc=0.72, glow=True)
    m.path([(11.0, 11.8), (12.6, 11.0), (13.9, 11.6)], 0.36, 0.2, 'magma', zc=0.72, glow=True)
    for x, pts in ((0.72, ((11.6, 2.4), (10.2, 4.0), (10.8, 5.2))), (15.28, ((11.4, 12.6), (10.0, 13.6), (8.6, 12.8)))):
        for (y0, z0), (y1, z1) in zip(pts, pts[1:]):
            m.beam((x, y0, z0), (x, y1, z1), 0.42, 0.2, 'magma', plane='yz', over=0.1, glow=True)
    m.path([(4.0, 10.6), (5.6, 9.2), (5.0, 7.4), (6.6, 5.8)], 0.42, 0.2, 'magma', zc=15.28, glow=True)
    # the fin: seven rays and the molten web between them, tallest behind the brow and raked down to the nape
    for z, h in ((2.6, 1.8), (4.3, 3.6), (6.0, 5.0), (7.7, 5.4), (9.4, 4.6), (11.1, 3.4), (12.8, 2.0)):
        m.box(7.4, 14.4, z, 8.6, 14.7 + h, z + 1.75, 'energy_amber', glow=True)
        m.box(7.15, 14.4, z + 1.35, 8.85, 15.3 + h, z + 1.75, 'scale_red')
    m.box(6.9, 14.4, 2.2, 9.1, 15.0, 14.8, 'obsidian')
    # a smaller fin behind each ear port, so the helm has a shape from the front too
    for s in (-1, 1):
        for out, y0, y1 in ((9.0, 5.6, 11.0), (10.4, 6.6, 10.4), (11.4, 7.6, 9.6)):
            m.box(8 + s * 7.2, y0, 10.6, 8 + s * out, y1, 11.2, 'energy_amber', glow=True)
        for out, y in ((10.0, 10.8), (11.8, 8.3), (9.6, 5.4)):
            m.box(8 + s * 7.2, y, 10.4, 8 + s * out, y + 0.5, 11.4, 'scale_red')
    # the air bottle on the back
    m.box(5.6, 3.4, 15.2, 10.4, 10.0, 16.7, 'copper')
    for y in (4.2, 8.6):
        m.box(5.3, y, 15.1, 10.7, y + 0.7, 16.9, 'brass')
    m.box(7.3, 10.0, 15.5, 8.7, 11.0, 16.4, 'brass')
    m.gem(8, 6.8, 1.2, 0.3, 'energy_amber', zc=16.75, glow=True)


@model('lintwoven_helmet', kind='helmet')
def lintwoven_helmet(m):
    # A felt hood with a tail too long for it, two buttons for eyes that were never a pair and a tag nobody filled in.
    m.box(0.6, 2.4, 0.6, 15.4, 12.6, 15.4, 'felt_lilac')
    disc(m, 8, 12.6, 14.0, 6.8, 'felt_lilac')
    disc(m, 8.6, 14.0, 15.2, 4.8, 'felt_lilac')
    # one half of it is a darker felt, off a different coat
    m.box(8.0, 2.3, 0.5, 15.5, 12.7, 15.5, 'felt_plum')
    m.box(8.0, 12.6, 1.4, 14.9, 14.05, 14.6, 'felt_plum')
    for y in (3.4, 5.6, 7.8, 10.0, 12.0):
        m.rbox(8.0, y, 0.42, 1.2, 0.3, 0.2, 'energy_blue' if y == 7.8 else 'cloth_white', 'z', 30, glow=y == 7.8)
        m.rbox(8.0, y, 15.58, 1.2, 0.3, 0.2, 'cloth_white', 'z', 30)
    # the tail of the hood: up, over to one side and down, thinner all the way
    tail = [(9.4, 15.0, 3.8), (11.8, 16.6, 3.2), (14.4, 17.0, 2.7), (16.6, 16.0, 2.2), (18.0, 14.0, 1.9), (18.6, 11.6, 1.6), (18.7, 9.4, 1.3)]
    for (x0, y0, w0), (x1, y1, w1) in zip(tail, tail[1:]):
        m.bar(x0, y0, x1, y1, (w0 + w1) / 2, (w0 + w1) / 2, 'felt_lilac', zc=9.6, over=0.45)
    m.bar(14.0, 17.9, 16.0, 17.2, 0.5, 1.4, 'felt_plum', zc=9.6)
    m.gem(18.7, 8.2, 1.7, 1.3, 'brass', zc=9.6)
    m.bar(18.7, 7.4, 18.3, 5.8, 0.25, 0.25, 'cloth_white', zc=9.6)
    m.rbox(18.2, 4.5, 9.6, 1.9, 2.7, 0.35, 'sandstone', 'z', 8)
    m.rbox(18.3, 5.3, 9.6, 0.5, 0.5, 0.45, 'cloth_black', 'z', 8)
    # the face: shadow under the hood, a rolled edge round it
    m.box(2.6, 3.6, 0.2, 13.4, 10.4, 1.0, 'cloth_black')
    m.box(1.6, 10.2, -0.1, 14.4, 11.5, 1.2, 'felt_lilac')
    m.box(1.4, 3.0, -0.1, 2.8, 10.4, 1.2, 'felt_lilac')
    m.box(13.2, 3.0, -0.1, 14.6, 10.4, 1.2, 'felt_lilac')
    m.box(2.6, 2.5, -0.1, 13.4, 3.8, 1.2, 'felt_lilac')
    # a big blue button with its thread crossed, and a small brass one that is lit
    disc(m, 5.3, 6.1, 6.6, 1.0, 'ice')
    m.box(3.9, 6.2, -0.05, 6.7, 9.0, 0.4, 'crystal_blue')
    m.box(4.3, 5.8, -0.05, 6.3, 9.4, 0.4, 'crystal_blue')
    m.rbox(5.3, 7.6, -0.1, 1.9, 0.3, 0.2, 'cloth_white', 'z', 45)
    m.rbox(5.3, 7.6, -0.1, 1.9, 0.3, 0.2, 'cloth_white', 'z', -45)
    m.gem(10.9, 7.9, 1.7, 0.5, 'brass', zc=0.15)
    m.gem(10.9, 7.9, 0.7, 0.6, 'energy_blue', zc=0.1, glow=True)
    # a smile put in with five stitches
    for x, y, lean in ((5.8, 5.4, -28), (6.9, 4.85, -14), (8.0, 4.65, 0), (9.1, 4.85, 14), (10.2, 5.4, 28)):
        m.rbox(x, y, 0.1, 0.95, 0.3, 0.2, 'cloth_white', 'z', lean)
        m.rbox(x, y, 0.08, 0.25, 0.9, 0.2, 'cloth_white', 'z', lean)
    # rime mail hung across the brow
    m.chain([(1.6, 12.2), (4.8, 11.5), (8, 11.3), (11.2, 11.5), (14.4, 12.2)], 'ice', link=1.5, thick=0.45, zc=-0.3)
    # patches off three other things, each stitched on
    m.box(0.25, 5.6, 4.0, 0.65, 10.0, 9.0, 'sandstone')
    for z in (4.6, 6.4, 8.2):
        m.box(0.15, 9.7, z, 0.5, 10.3, z + 0.4, 'cloth_white')
        m.box(0.15, 5.3, z, 0.5, 5.9, z + 0.4, 'cloth_white')
    m.box(3.6, 13.95, 3.6, 7.2, 14.3, 7.4, 'leaf')
    m.box(15.35, 4.4, 8.6, 15.75, 8.0, 13.0, 'clay_orange')
    m.box(5.0, 4.8, 15.35, 10.6, 9.4, 15.75, 'felt_plum')
    m.rbox(7.8, 7.1, 15.8, 2.2, 0.3, 0.2, 'energy_blue', 'z', 45, glow=True)
    m.rbox(7.8, 7.1, 15.8, 2.2, 0.3, 0.2, 'cloth_white', 'z', -45)
    # a scarf wound twice at the neck, striped, with the knot under one ear
    m.box(0.2, 0.4, 0.2, 15.8, 2.6, 15.8, 'cloth_cyan')
    for x in (1.6, 5.2, 8.8, 12.4):
        m.box(x, 0.3, 0.1, x + 1.6, 2.7, 15.9, 'cloth_white')
    m.box(13.4, -0.4, -0.4, 16.4, 2.4, 2.4, 'cloth_cyan')
    m.box(14.2, -2.6, 0.2, 15.8, -0.2, 1.6, 'cloth_white')
    m.box(14.3, -4.4, 0.3, 15.7, -2.6, 1.5, 'cloth_cyan')


# ------------------------------------------------------------------ armour icons

icons('magmaweave', pieces=('chestplate', 'leggings', 'boots'), main='obsidian', trim='brass', dark='coal', accent='scale_red', lit='magma',
      arms='pads', front='core', legs='full', boots='tall')
icons('lintwoven', pieces=('chestplate', 'leggings', 'boots'), main='felt_lilac', trim='felt_plum', dark='cloth_black', accent='cloth_cyan',
      arms='sleeves', front='buttons', legs='wraps', boots='shoes')
