"""What the copies share: the broken tunnel that stands in the wild of the server world."""

from copykit import *  # noqa: F401,F403

c = Copy('shared')

t = c.build('broken_tunnel', (17, 12, 17), 'MFLUX\'s tunnel was copied into every world with the rest; in the first copy its rings lie about the wild, cracked and dark',
            dirt='coarse_dirt', stone='deepslate_tiles', crack='cracked_deepslate_tiles', block='polished_deepslate', iron='iron_block', bars='iron_bars', cable='black_concrete', dark='gray_concrete', copper='weathered_cut_copper', copper2='oxidized_cut_copper',
            tape='yellow_concrete', lamp='redstone_lamp', crate='barrel[facing=up]', moss='moss_carpet', web='cobweb', slab='deepslate_tile_slab[type=bottom]', glass='tinted_glass', chain='iron_chain[axis=y]')
t.disc(8, 0, 8, 7.4, ['stone', 'stone', 'crack', 'dirt']).disc(8, 0, 8, 3.4, 'block').disc(8, 0, 8, 1.4, 'glass')
for a in range(0, 360, 12):
    x, z = 8 + 6.4 * math.cos(math.radians(a)), 8 + 6.4 * math.sin(math.radians(a))
    if a % 24 == 0:
        t.set(x, 1, z, 'slab')
# The ring: half of it still stands behind the gate, the rest has come down.
t.arc(8, 4, 13, 6, 18, 162, 'copper', thick=1.1)
t.arc(8, 4, 13, 6, 18, 162, 'iron')
t.swap('copper', 'copper2', 0.4)
t.fill(1, 1, 12, 3, 5, 14, 'block').fill(13, 1, 12, 15, 3, 14, 'block').fill(2, 5, 13, 2, 6, 13, 'lamp')
t.line((14, 1, 5), (16, 3, 8), 'copper', thick=1).line((1, 1, 4), (0, 2, 9), 'copper2', thick=1)
for x, z in ((4, 3), (12, 3)):
    t.fill(x, 1, z, x, 3, z, 'bars').set(x, 4, z, 'lamp')
t.line((3, 1, 12), (4, 1, 4), 'cable').line((13, 1, 12), (12, 1, 4), 'cable').line((8, 1, 12), (8, 1, 14), 'cable')
t.fill(6, 1, 15, 10, 1, 15, 'dark').fill(7, 2, 15, 9, 2, 15, 'dark').set(8, 2, 15, 'lamp').set(6, 2, 15, 'tape').set(10, 2, 15, 'tape')
t.fill(2, 1, 2, 2, 1, 3, 'crate').set(2, 2, 2, 'crate').set(14, 1, 2, 'crate')
t.fill(6, 1, 1, 10, 1, 1, 'tape').fill(8, 1, 1, 8, 1, 1, 'air')
t.litter(2, 2, 14, 14, 'moss', 0.12).litter(0, 0, 16, 16, 'slab', 0.04, seed=4).decay(0.12, keep=3)
for x in range(5, 12):
    for z in range(5, 12):
        for y in range(1, 7):
            t.set(x, y, z, 'air') if t.get(x, y, z) else None
t.zone('tunnel', 8, 1, 8, 8, 1, 8)
t.note(5, 1, 3, 'Site Notice', 'MFLUX\nTRANSIT SITE\n\nThis ring is CLOSED.\n\nDo not stand in the ring.\nDo not repair the ring.', 'If the ring is open, you did that.\n\nReport to Transfers.', facing='north')
