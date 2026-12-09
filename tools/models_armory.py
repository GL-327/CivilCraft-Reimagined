"""The armory batch: plain working weapons and tools for the racks that were thin."""

from models import battleaxe, bow, dagger, fishing_rod, haft, hoe, icons, model, shovel, staff, toolaxe  # noqa: F401

shovel('ditch_spade', 'iron_block', 'spruce_planks', 'iron_block', style='square')
dagger('boot_knife', 'iron_block', 'brown_wool', 'copper_block', length=10, style='straight')
hoe('reaping_hook', 'iron_block', 'stripped_birch_log', 'brown_wool', style='scythe')
bow('hedgerow_bow', 'stripped_oak_log', 'brown_wool', 'iron_block', accent='green_wool', length=34, style='long')
toolaxe('heartwood_axe', 'dark_oak_planks', 'stripped_oak_log', 'iron_block', style='felling')
shovel('quarry_spade', 'deepslate_bricks', 'dark_oak_planks', 'iron_block', accent='diamond_block', style='scoop')
hoe('threshing_hoe', 'gold_block', 'stripped_birch_log', 'iron_block', accent='hay_block_side', style='hoe')
dagger('sexton_dirk', 'polished_deepslate', 'black_wool', 'bone_block_side', length=14, style='leaf')
shovel('deepcut_spade', 'deepslate', 'dark_oak_planks', 'netherite_block', glow='sculk', style='spade')
fishing_rod('longdrift_rod', 'bamboo_block', 'brown_wool', 'copper_block', glow='sea_lantern', style='reel')
toolaxe('rootsplitter', 'iron_block', 'stripped_spruce_log', 'moss_block', accent='diamond_block', style='broad')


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
