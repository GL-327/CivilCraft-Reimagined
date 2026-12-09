"""Finished models with no item yet. Move one into your own models_<batch>.py to use it. Nothing here is built
unless models.py is run with --drafts.
"""

from models import haft, icons, model  # noqa: F401


@model('field_knife', grip=(8, 1.5))
def field_knife(m):
    haft(m, -2, 5, 1.8, 'black_wool', 'gray_wool', [(-1, -0.3), (0.7, 1.4), (2.4, 3.1)])
    m.rod(8, -3.3, -2, 2.1, 'iron_block')
    m.slab(7.6, -1.7, 8.4, -0.9, 2.2, 'orange_concrete')
    m.slab(5.6, 5, 10.4, 6.1, 2.3, 'iron_block').slab(5.2, 4.4, 6, 5.4, 1.6, 'iron_block')
    m.slab(6.9, 6.1, 9.1, 15, 0.9, 'iron_block')
    m.slab(6.9, 15, 8.6, 16.8, 0.9, 'iron_block').slab(6.9, 16.8, 7.9, 18.3, 0.9, 'iron_block')
    m.slab(8.9, 6.1, 9.5, 15, 0.45, 'quartz_block_side').slab(8.4, 15, 8.9, 16.8, 0.45, 'quartz_block_side')
    m.slab(7.4, 7, 8.1, 14, 1.15, 'light_gray_concrete')
    for y in (7, 8.2, 9.4):
        m.slab(6.5, y, 7, y + 0.6, 1.0, 'gray_concrete')


@model('pry_bar', grip=(8, 2))
def pry_bar(m):
    m.rod(8, -5, 19, 1.5, 'orange_concrete')
    m.rod(8, -1, 5.5, 1.9, 'black_wool')
    m.rod(8, -6.6, -5, 1.5, 'iron_block')
    m.slab(7, -8.4, 9, -6.6, 1.0, 'iron_block').slab(6.3, -9.8, 9.7, -8.4, 0.7, 'iron_block')
    m.rod(8, 19, 20.4, 1.5, 'iron_block')
    m.path([(8, 20), (8.7, 22.6), (10.6, 24.2), (12.8, 23.6), (13.7, 21.4)], 1.6, 1.4, 'iron_block', taper=0.75)
    m.bar(13.7, 21.4, 14.3, 19.4, 0.9, 0.5, 'iron_block', zc=7.4).bar(13.7, 21.4, 14.3, 19.4, 0.9, 0.5, 'iron_block', zc=8.6)
    m.rod(8, 12, 12.8, 1.7, 'white_concrete').rod(8, 14, 14.8, 1.7, 'white_concrete')


@model('trenching_spade', grip=(8, 1))
def trenching_spade(m):
    m.slab(5.8, -6.2, 10.2, -5, 1.5, 'spruce_planks')
    m.bar(6.3, -5.4, 7.5, -2.2, 1.1, 1.3, 'spruce_planks').bar(9.7, -5.4, 8.5, -2.2, 1.1, 1.3, 'spruce_planks')
    m.rod(8, -2.8, 12, 1.6, 'stripped_spruce_log')
    m.rod(8, 7.6, 8.6, 1.9, 'orange_concrete')
    m.rod(8, 11, 14.6, 2.3, 'iron_block')
    m.slab(4.6, 13.6, 11.4, 14.7, 1.9, 'iron_block')
    m.slab(5, 14.7, 11, 20, 1.0, 'iron_block').slab(5.6, 20, 10.4, 22, 1.0, 'iron_block')
    m.slab(6.6, 22, 9.4, 23.5, 1.0, 'iron_block').slab(7.4, 23.5, 8.6, 24.7, 0.9, 'iron_block')
    m.slab(7.6, 14.7, 8.4, 22, 1.5, 'light_gray_concrete')
    m.slab(4.7, 14.7, 5.2, 20, 0.6, 'quartz_block_side').slab(10.8, 14.7, 11.3, 20, 0.6, 'quartz_block_side')


@model('plate_cutter', grip=(8, 0.5))
def plate_cutter(m):
    haft(m, -3, 4, 1.7, 'black_wool', 'gray_wool', [(-1.8, -1), (0.2, 1), (2.2, 3)])
    m.rod(8, -4.5, -3, 2.3, 'netherite_block')
    m.slab(4.4, 4, 11.6, 5.5, 2.7, 'netherite_block')
    m.slab(3.8, 3.2, 5, 4.4, 1.9, 'iron_block').slab(11, 4.6, 12.2, 5.8, 1.9, 'iron_block')
    m.slab(7.3, 4.2, 8.7, 5.3, 3.1, 'sea_lantern', glow=True)
    m.slab(5.4, 5.5, 10.4, 22, 1.2, 'iron_block')
    m.slab(5.4, 22, 9.4, 24.4, 1.2, 'iron_block').slab(5.4, 24.4, 8.2, 26.4, 1.2, 'iron_block').slab(5.4, 26.4, 6.9, 28, 1.1, 'iron_block')
    m.slab(4.6, 5.5, 5.7, 27.4, 1.9, 'netherite_block')
    m.slab(10.2, 5.7, 11, 22, 0.55, 'quartz_block_side').slab(9.2, 22, 9.9, 24.4, 0.55, 'quartz_block_side').slab(8, 24.4, 8.7, 26.4, 0.55, 'quartz_block_side')
    m.slab(6.3, 7.4, 9.6, 9.6, 1.5, 'light_gray_concrete')
    m.slab(6.6, 8.1, 9.3, 8.5, 1.6, 'gray_concrete')
    m.bar(6.2, 11.2, 9.8, 13.4, 0.8, 1.35, 'yellow_concrete').bar(6.2, 13, 9.8, 15.2, 0.8, 1.35, 'black_concrete')
    for y in (17, 19.5, 22.6):
        m.slab(6.4, y, 7.2, y + 0.8, 1.6, 'netherite_block')


@model('servo_maul', grip=(8, 0.5))
def servo_maul(m):
    haft(m, -5, 17.5, 1.9, 'netherite_block', 'black_wool', [(-3.4, 3.6)], cap='iron_block', bands=(6, 12), band='iron_block')
    m.box(4.5, 17.5, 5.4, 11.5, 24.5, 10.6, 'iron_block')
    m.box(11.5, 19, 6.4, 13.6, 23, 9.6, 'copper_block')
    m.box(13.6, 16.8, 4.6, 15.6, 25.2, 11.4, 'polished_deepslate')
    m.box(15.6, 18, 5.6, 16.1, 24, 10.4, 'iron_block')
    m.box(1.6, 18.5, 6, 4.5, 23.5, 10, 'netherite_block')
    m.box(0.9, 19.8, 7, 1.6, 22.2, 9, 'sea_lantern', glow=True)
    m.box(4.4, 22.9, 5.3, 11.6, 23.8, 10.7, 'yellow_concrete')
    m.box(5.6, 24.5, 6.8, 10.4, 25.7, 9.2, 'black_wool')
    m.box(2.4, 23.5, 7.2, 3.6, 25.2, 8.8, 'black_wool').box(2.4, 24.3, 7.2, 6, 25.5, 8.8, 'black_wool')
    for y in (18.6, 21.4):
        m.box(6, y, 5.1, 7, y + 1, 5.5, 'netherite_block').box(9, y, 5.1, 10, y + 1, 5.5, 'netherite_block')
        m.box(6, y, 10.5, 7, y + 1, 10.9, 'netherite_block').box(9, y, 10.5, 10, y + 1, 10.9, 'netherite_block')


@model('breaching_pick', grip=(8, 1))
def breaching_pick(m):
    haft(m, -4, 16, 1.8, 'netherite_block', 'black_wool', [(-2.4, 3.4)], cap='iron_block')
    m.rod(8, 8.6, 9.8, 2.1, 'orange_concrete')
    m.box(6, 15, 6, 10, 19.2, 10, 'iron_block')
    m.path([(10, 17.4), (13.6, 17.2), (16.8, 15.4), (19, 12.4)], 2.6, 1.9, 'iron_block', taper=0.45)
    m.gem(19.4, 11.7, 1.2, 0.9, 'quartz_block_side')
    m.box(1.6, 15.3, 6.2, 6, 18.9, 9.8, 'netherite_block')
    m.box(0.9, 16.1, 7.1, 1.6, 18.1, 8.9, 'sea_lantern', glow=True)
    for x in (2.4, 3.6, 4.8):
        m.box(x, 18.9, 6.6, x + 0.6, 20, 9.4, 'iron_block')
    m.box(7, 19.2, 7, 9, 20.2, 9, 'netherite_block')
    m.box(5.9, 16.4, 5.7, 10.1, 17.3, 10.3, 'yellow_concrete')


@model('hoarfrost_cleaver', grip=(8, 0))
def hoarfrost_cleaver(m):
    haft(m, -6, 23, 1.7, 'stripped_dark_oak_log', 'light_blue_wool', [(-3, 3)], bands=(8, 14), band='packed_ice')
    m.gem(8, -7.2, 2.6, 1.8, 'packed_ice')
    m.slab(8.8, 13, 11.2, 23, 1.7, 'packed_ice')
    m.slab(11.2, 11.4, 13.6, 24.6, 1.3, 'blue_ice')
    m.slab(13.6, 12.6, 14.9, 23.4, 0.8, 'ice')
    m.bar(13, 24.4, 15.8, 27.6, 1.5, 1.0, 'blue_ice').bar(13, 11.6, 15.8, 8.4, 1.5, 1.0, 'blue_ice')
    m.gem(16.1, 28, 1.2, 0.7, 'ice').gem(16.1, 8, 1.2, 0.7, 'ice')
    m.path([(7.2, 18), (4.6, 18.8), (2.2, 20.4)], 2.2, 1.3, 'packed_ice', taper=0.45)
    m.gem(10.2, 18, 2.4, 2.1, 'sea_lantern', glow=True)
    m.rod(8, 23, 24.4, 2.3, 'packed_ice')
    m.blade(24.4, 28, 1.6, 0.6, 1.2, 'ice', steps=3)
    m.slab(9, 23, 12.8, 23.7, 1.9, 'snow').slab(11.4, 24.6, 13.4, 25.2, 1.5, 'snow')
    for y in (14.4, 20.8):
        m.gem(12.4, y, 1.0, 1.6, 'ice')


@model('briarhook', grip=(8, 1), scale=0.74)
def briarhook(m):
    m.path([(8, -10), (7.4, -1), (8.6, 8), (7.6, 17), (8.2, 24)], 1.6, 1.6, 'dark_oak_log')
    m.path([(8.2, 24), (11.4, 26), (14.6, 25.2), (17, 22.2), (18.2, 18.4)], 2.3, 0.9, 'bone_block_side', taper=0.35)
    m.gem(18.4, 17.6, 0.9, 0.6, 'quartz_block_side')
    for x, y, side in ((7.4, -1, -1), (8.6, 8, 1), (7.6, 17, -1), (8.1, 4, -1), (8, 12.5, 1), (7.8, 21, 1)):
        m.bar(x, y, x + side * 1.9, y + 1.5, 0.8, 0.8, 'spruce_log')
    m.box(6.2, 22.6, 6.2, 9.8, 25.4, 9.8, 'nether_wart_block')
    m.box(5.4, 23.4, 7, 6.2, 24.8, 9, 'nether_wart_block').box(7, 25.4, 7, 9, 26.2, 9, 'nether_wart_block')
    m.box(7.2, 23.2, 5.7, 8.8, 24.8, 6.2, 'shroomlight', glow=True).box(7.2, 23.2, 9.8, 8.8, 24.8, 10.3, 'shroomlight', glow=True)
    m.box(8.6, 13.4, 7.2, 10.6, 14.8, 8.8, 'azalea_leaves').box(5.6, 5.4, 7.2, 7.4, 6.8, 8.8, 'azalea_leaves')
    m.rod(8, -3.5, 2.5, 2.0, 'moss_block')


@model('hourglass_sabre', grip=(8, 0))
def hourglass_sabre(m):
    haft(m, -3, 4, 1.5, 'brown_wool', 'gold_block', [(-3.2, -2.4), (3.2, 4)])
    m.gem(8, -4.2, 2.0, 1.6, 'gold_block')
    m.box(5.6, 4, 5.6, 10.4, 5, 10.4, 'gold_block').box(5.6, 10, 5.6, 10.4, 11, 10.4, 'gold_block')
    m.box(6.2, 5, 6.2, 9.8, 7.1, 9.8, 'yellow_stained_glass').box(6.2, 7.9, 6.2, 9.8, 10, 9.8, 'yellow_stained_glass')
    m.box(7.3, 7.1, 7.3, 8.7, 7.9, 8.7, 'gold_block')
    m.box(6.7, 5, 6.7, 9.3, 6.3, 9.3, 'sand').box(7.5, 8.2, 7.5, 8.5, 9.2, 8.5, 'glowstone', glow=True)
    for x in (5.6, 9.8):
        for z in (5.6, 9.8):
            m.box(x, 5, z, x + 0.6, 10, z + 0.6, 'gold_block')
    m.path([(8, 11), (8.2, 16), (9, 21), (10.6, 25.6), (13, 29.4)], 2.5, 0.9, 'sandstone_top', taper=0.4)
    m.path([(7.1, 11), (7.3, 16), (8.1, 21), (9.7, 25.4)], 0.7, 1.3, 'gold_block')
    for x, y in ((8.5, 14), (9.1, 18.6), (10.3, 23.2)):
        m.gem(x, y, 0.9, 1.2, 'glowstone', glow=True)


@model('wrackline_rod', grip=(8, -1), scale=0.75)
def wrackline_rod(m):
    m.path([(8, -6), (8, 8), (8.5, 17), (9.8, 24.5), (11.6, 31)], 1.6, 1.6, 'dark_prismarine', taper=0.45)
    m.rod(8, -5, 2, 2.1, 'dried_kelp_side')
    m.rod(8, -6.6, -5.6, 2.4, 'prismarine_bricks')
    for y in (3.4, 11, 18):
        m.rod(8.1 + (y - 3.4) * 0.03, y, y + 0.8, 2.2, 'prismarine_bricks')
    m.box(9, 3.6, 6.4, 12, 6.8, 9.6, 'copper_block').box(9.4, 4.2, 5.9, 11.6, 6.2, 10.1, 'cut_copper')
    m.box(12, 4.7, 7.4, 13.4, 5.7, 8.6, 'iron_block').box(13, 3.4, 7.4, 14, 5.7, 8.6, 'iron_block')
    m.slab(11.55, 26, 11.85, 31, 0.3, 'white_wool')
    m.gem(11.7, 25, 1.9, 1.7, 'sea_lantern', glow=True)
    m.box(7, 13.2, 7, 7.7, 14.2, 8, 'dead_tube_coral_block').box(8.7, 8.4, 8, 9.5, 9.4, 9, 'dead_tube_coral_block')
    m.bar(11.7, 24, 12.6, 22.4, 0.5, 0.5, 'iron_block')


@model('scorchglass_bow', kind='bow', grip=(3.2, 8))
def scorchglass_bow(m):
    upper = [(3.2, 10.6), (4.2, 15), (6.2, 19), (8.4, 22.6), (9.6, 26.6)]
    for points in (upper, [(x, 16 - y) for x, y in upper]):
        m.path(points, 2.0, 1.8, 'blackstone', taper=0.6)
        m.path([(x - 0.75, y) for x, y in points[:4]], 0.7, 2.3, 'orange_stained_glass')
    m.slab(1.9, 5.2, 4.5, 10.8, 2.4, 'black_wool')
    m.slab(1.5, 4.4, 4.9, 5.4, 2.1, 'gilded_blackstone').slab(1.5, 10.6, 4.9, 11.6, 2.1, 'gilded_blackstone')
    m.slab(9.25, -10.4, 9.55, 26.4, 0.3, 'orange_concrete')
    for x, y in ((4.2, 15), (6.2, 19), (4.2, 1), (6.2, -3)):
        m.gem(x + 0.4, y, 1.5, 2.5, 'magma', glow=True)
    m.gem(9.8, 27.4, 1.6, 1.3, 'gilded_blackstone').gem(9.8, -11.4, 1.6, 1.3, 'gilded_blackstone')
    m.gem(9.4, 8, 1.1, 0.9, 'shroomlight', glow=True)


@model('gloomcap_staff', grip=(8, 1))
def gloomcap_staff(m):
    m.path([(8, -12), (8.5, -3), (7.5, 6), (8.4, 14), (8, 19.4)], 1.8, 1.8, 'crimson_stem')
    m.box(7, 19, 7, 9, 22, 9, 'mushroom_stem')
    m.box(4.4, 21.4, 4.4, 11.6, 22.1, 11.6, 'crimson_planks')
    m.box(3.4, 22.1, 3.4, 12.6, 24.5, 12.6, 'nether_wart_block')
    m.box(4.8, 24.5, 4.8, 11.2, 26.4, 11.2, 'nether_wart_block')
    m.box(6.4, 26.4, 6.4, 9.6, 27.6, 9.6, 'nether_wart_block')
    for x, y, z in ((3.2, 22.8, 5), (11.8, 23, 9.4), (5.4, 24.4, 4.6), (9.2, 26, 10.4), (7.4, 27.4, 7.4), (9.6, 22.6, 3.2), (5, 23, 12)):
        m.box(x, y, z, x + 1.2, y + 1.2, z + 1.2, 'shroomlight', glow=True)
    m.box(8.8, 8.6, 7.3, 10.6, 9.8, 8.7, 'nether_wart_block').box(9.3, 7.4, 7.6, 10.1, 8.6, 8.4, 'mushroom_stem')
    m.box(5.6, 0.2, 7.3, 7.2, 1.4, 8.7, 'nether_wart_block').box(6.1, -1, 7.6, 6.9, 0.2, 8.4, 'mushroom_stem')
    m.slab(4.3, 18.4, 4.6, 21.4, 0.3, 'red_wool').gem(4.45, 17.6, 1.4, 1.2, 'shroomlight', glow=True)
    m.rod(8, -13.2, -12, 2.4, 'crimson_planks')


@model('ridgebreaker', grip=(8, 0), scale=0.7)
def ridgebreaker(m):
    haft(m, -9, 24, 2.0, 'stripped_dark_oak_log', 'black_wool', [(-4, 4)], cap='iron_block', bands=(8, 13), band='iron_block')
    m.slab(9, 12, 12, 25, 2.8, 'stone')
    m.slab(12, 10.4, 14.6, 26.6, 2.1, 'andesite')
    m.slab(14.6, 12, 16, 25, 1.2, 'polished_andesite')
    m.bar(14.2, 26.4, 16.4, 28.6, 1.4, 1.2, 'andesite').bar(14.2, 10.6, 16.4, 8.4, 1.4, 1.2, 'andesite')
    m.box(3.4, 15, 5.8, 7, 22, 10.2, 'cobblestone').box(3.8, 22, 6.2, 6.6, 23, 9.8, 'mossy_cobblestone')
    m.box(2.6, 16.6, 6.6, 3.4, 20.4, 9.4, 'stone')
    m.gem(10.6, 18.5, 2.6, 3.3, 'lodestone_top')
    for a, b in (((11.6, 19.6), (13.8, 22.2)), ((11.6, 17.4), (13.6, 14.2)), ((12.4, 18.5), (15.2, 18.7))):
        m.bar(a[0], a[1], b[0], b[1], 0.5, 2.5, 'shroomlight', glow=True)
    m.rod(8, 24, 25.4, 2.6, 'iron_block')
    m.blade(25.4, 30, 2.4, 0.8, 1.7, 'stone', steps=3)
    m.box(9.4, 24.8, 6.9, 11.6, 25.6, 9.1, 'moss_block')


@model('grudgebearer', grip=(8, 0.5))
def grudgebearer(m):
    haft(m, -3, 4, 1.7, 'red_wool', 'black_wool', [(-2, -1.2), (0, 0.8), (2, 2.8)])
    m.gem(8, -4.2, 2.4, 1.8, 'netherite_block')
    m.slab(4, 4, 12, 5.3, 2.1, 'netherite_block')
    m.bar(4.2, 4.6, 2.8, 2.4, 1.2, 1.5, 'netherite_block').bar(11.8, 4.6, 13.2, 2.4, 1.2, 1.5, 'netherite_block')
    m.gem(8, 4.7, 1.9, 2.7, 'redstone_block', glow=True)
    m.slab(6.6, 5.3, 9.4, 10, 1.0, 'iron_block').slab(7.1, 10, 9.4, 14, 1.0, 'iron_block')
    m.slab(6.6, 14, 8.9, 19, 1.0, 'iron_block').slab(6.9, 19, 9.2, 23, 1.0, 'iron_block')
    m.slab(7.1, 23, 8.9, 25.2, 1.0, 'iron_block').slab(7.5, 25.2, 8.5, 26.8, 0.9, 'iron_block')
    m.slab(7.6, 6, 8.4, 22.4, 1.25, 'red_nether_bricks')
    for a, b in ((5.3, 10), (14, 19)):
        m.slab(6.3, a, 6.9, b, 0.6, 'netherite_block')
    m.slab(9.1, 10, 9.7, 14, 0.6, 'netherite_block').slab(8.9, 19, 9.5, 23, 0.6, 'netherite_block')
    m.bar(9.4, 3.2, 11.6, 0.6, 0.5, 0.5, 'red_wool', zc=9.2).bar(9.6, 3.2, 10.4, -0.6, 0.5, 0.5, 'red_wool', zc=9.2)


@model('service_tag', kind='block')
def service_tag(m):
    m.box(5, 3, 7.4, 11, 12, 8.6, 'iron_block')
    m.box(5.8, 12, 7.4, 10.2, 13, 8.6, 'iron_block').box(5.8, 2, 7.4, 10.2, 3, 8.6, 'iron_block')
    for y, x1 in ((9.6, 10), (7.9, 9), (6.2, 10), (4.5, 8)):
        m.box(6, y, 7.2, x1, y + 0.6, 8.8, 'gray_concrete')
    m.box(7.4, 11.6, 7.2, 8.6, 12.5, 8.8, 'black_concrete')
    for x, y in ((8, 13.7), (6.9, 14.6), (6.2, 15.8), (6.7, 17), (8, 17.5), (9.3, 17), (9.8, 15.8), (9.1, 14.6)):
        m.box(x - 0.45, y - 0.45, 7.55, x + 0.45, y + 0.45, 8.45, 'light_gray_concrete')


@model('reworked_servo', kind='block')
def reworked_servo(m):
    m.box(4, 4, 5, 12, 12, 11, 'iron_block')
    m.box(3, 5, 6, 4, 11, 10, 'netherite_block').box(12, 5, 6, 13, 11, 10, 'netherite_block')
    m.box(7, 7, 2.4, 9, 9, 13.6, 'copper_block')
    m.box(5.4, 5.4, 2.6, 10.6, 10.6, 3.7, 'cut_copper')
    m.box(5.4, 5.4, 2.7, 10.6, 10.6, 3.6, 'cut_copper', turn=('z', 45, (8, 8, 3.15)))
    m.box(6.4, 12, 6.4, 9.6, 12.7, 9.6, 'netherite_block')
    m.box(4.8, 12, 6.8, 6, 12.7, 9.2, 'sea_lantern', glow=True)
    m.box(10.2, 12, 7.3, 11.4, 14.2, 8.7, 'black_wool').box(11.4, 13, 7.3, 14.4, 14.2, 8.7, 'black_wool')
    m.box(3.9, 7.4, 4.8, 12.1, 8.6, 5.1, 'yellow_concrete')
    for x in (4.6, 10.6):
        for y in (4.6, 10.6):
            m.box(x, y, 4.7, x + 0.8, y + 0.8, 5, 'netherite_block')


@model('traffic_cone', kind='block')
def traffic_cone(m):
    m.box(3, 1, 3, 13, 2.4, 13, 'orange_concrete')
    m.box(5, 2.4, 5, 11, 5.4, 11, 'orange_concrete')
    m.box(5.7, 5.4, 5.7, 10.3, 8.2, 10.3, 'white_concrete')
    m.box(6.4, 8.2, 6.4, 9.6, 11, 9.6, 'orange_concrete')
    m.box(6.9, 11, 6.9, 9.1, 13, 9.1, 'white_concrete')
    m.box(7.3, 13, 7.3, 8.7, 15, 8.7, 'orange_concrete')
    m.box(2, 0.2, 2, 14, 1, 14, 'moss_block')
    m.box(2.4, 1, 11.4, 4, 3.2, 13.6, 'azalea_leaves').box(11.6, 1, 2.6, 13.4, 2.6, 4.4, 'azalea_leaves')


@model('street_sign', kind='block')
def street_sign(m):
    m.box(7.3, 1, 7.3, 8.7, 15, 8.7, 'iron_block')
    m.box(7.1, 15, 7.1, 8.9, 15.8, 8.9, 'light_gray_concrete')
    m.box(2.2, 11.6, 7.5, 13.8, 14.2, 8.5, 'green_concrete')
    m.box(2.2, 14.2, 7.4, 13.8, 14.6, 8.6, 'white_concrete').box(2.2, 11.2, 7.4, 13.8, 11.6, 8.6, 'white_concrete')
    for z in (7.3, 8.5):
        m.box(3.4, 12.5, z, 9.4, 13.3, z + 0.2, 'white_concrete').box(10.2, 12.5, z, 12.6, 13.3, z + 0.2, 'white_concrete')
    m.box(7.5, 8.2, 2.2, 8.5, 10.8, 13.8, 'green_concrete')
    m.box(7.4, 10.8, 2.2, 8.6, 11.2, 13.8, 'white_concrete').box(7.4, 7.8, 2.2, 8.6, 8.2, 13.8, 'white_concrete')
    for x in (7.3, 8.5):
        m.box(x, 9.1, 3.4, x + 0.2, 9.9, 8.6, 'white_concrete')
    m.box(5.4, 0, 5.4, 10.6, 2, 10.6, 'coarse_dirt').box(6, 2, 6, 10, 2.8, 10, 'moss_block')
    m.box(4.4, 0, 6.4, 5.4, 1.2, 8.4, 'cobblestone')


@model('hollow_brick', kind='block')
def hollow_brick(m):
    m.box(2, 9.2, 5, 14, 10.8, 11, 'bricks').box(2, 5.2, 5, 14, 6.8, 11, 'bricks')
    m.box(2, 6.8, 5, 3.6, 9.2, 11, 'bricks').box(12.4, 6.8, 5, 14, 9.2, 11, 'bricks')
    m.box(7.2, 6.8, 5, 8.8, 9.2, 11, 'bricks')
    m.box(3.6, 6.8, 5.8, 7.2, 9.2, 10.2, 'black_concrete').box(8.8, 6.8, 5.8, 12.4, 9.2, 10.2, 'black_concrete')
    m.box(12.6, 10.8, 5.6, 13.6, 11.3, 7, 'terracotta')


@model('specimen_jar', kind='block')
def specimen_jar(m):
    m.box(4.6, 2.6, 4.6, 11.4, 9.6, 11.4, 'lime_stained_glass')
    m.box(5.4, 3, 5.4, 7.4, 5, 7.4, 'green_concrete').box(8.6, 4, 8.6, 10.6, 6, 10.6, 'purple_concrete')
    m.box(8.6, 6.3, 5.4, 10.2, 7.9, 7, 'bone_block_side').box(5.4, 6.5, 8.8, 7, 8.1, 10.4, 'slime_block')
    m.box(4, 2, 4, 12, 12, 12, 'glass')
    m.box(3.6, 12, 3.6, 12.4, 13.6, 12.4, 'iron_block')
    m.box(6.8, 13.6, 6.8, 9.2, 14.6, 9.2, 'netherite_block')
    m.box(5.4, 5, 3.8, 10.6, 8.2, 4, 'white_concrete').box(5.4, 7.2, 3.7, 10.6, 7.7, 3.9, 'red_concrete')
    m.box(6, 5.8, 3.7, 9.2, 6.2, 3.9, 'gray_concrete')
    m.box(3.8, 1.2, 3.8, 12.2, 2, 12.2, 'iron_block')


icons('division', main='iron_block', trim='netherite_block', dark='gray_concrete', lit='sea_lantern', face='slit', top='ridge', front='plate', back='pack')


icons('bonework', main='bone_block_side', trim='bone_block_top', dark='brown_wool', helm='cap', arms='straps', front='ribs', legs='wraps', boots='shoes')


icons('gourd', main='pumpkin_side', trim='moss_block', dark='black_concrete', accent='stripped_oak_log', lit='shroomlight', face='carved', top='stem',
      arms='short', front='face')
