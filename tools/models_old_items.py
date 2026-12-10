"""Models for the older items: materials, relics, tools and weapons that had only a vanilla look."""

from models import *  # noqa: F401,F403
from models import model


def _book(m, cover, page, band, mark=None, thick=3.0, w=9, h=12):
    x0, z0 = 8 - w / 2, 8 - h / 2
    m.box(x0, 0, z0, x0 + w, thick, z0 + h, cover)
    m.box(x0 + 0.8, 0.6, z0 + 0.5, x0 + w - 0.4, thick - 0.6, z0 + h - 0.5, page)
    m.box(x0 - 0.4, 0, z0, x0 + 1, thick, z0 + h, band)
    if mark:
        m.box(8 - 1.5, thick, 8 - 1.5, 8 + 1.5, thick + 0.4, 8 + 1.5, mark)


def _feather(m, vane, spine, tip, glow=False):
    m.box(7.4, 0.5, 2, 8.6, 1.5, 14, spine)
    for z0, z1, hw in ((3, 6, 2.2), (5.5, 9, 3.2), (8.5, 11.5, 2.8), (11, 13.5, 1.8)):
        m.box(8 - hw, 0.5, z0, 8 + hw, 1.2, z1, vane, glow=glow)
    m.box(7.2, 0.5, 13.5, 8.8, 1.5, 15, tip)


# ---- orbs: cores, pearls, eyes ----
orb('abyssal_heart', 'obsidian', trim='purple_concrete', glow='amethyst_block', size=10, style='ringed')
orb('painted_bobber', 'red_concrete', trim='white_concrete', accent='yellow_concrete', size=8, style='stand')

# ---- shards ----
shard('phase_prism', 'purple_stained_glass', trim='black_concrete', glow='amethyst_block', count=3, style='crystal')

# ---- vials and powders ----
vial('bog_jar', 'green_terracotta', 'oak_planks', accent='moss_block', style='flask')
vial('sap_vial', 'honey_block_side', 'birch_planks', accent='orange_concrete', style='tall')

# ---- pendants and keepsakes ----
charm('feral_tooth', 'bone_block_side', 'brown_wool', accent='red_concrete', style='tooth')
charm('grudge_fang', 'bone_block_top', 'black_wool', glow='magma', accent='red_concrete', style='tooth')
charm('gravewax_seal', 'brown_concrete', 'soul_sand', accent='honeycomb_block', style='disc')
charm('gilded_signet', 'gold_block', 'raw_gold_block', accent='red_concrete', glow='glowstone', style='disc')
charm('whetstone_charm', 'smooth_stone', 'brown_wool', accent='iron_block', style='tag')
charm('ember_locket', 'copper_block', 'black_wool', accent='orange_concrete', glow='magma', style='disc')
charm('tidal_locket', 'light_blue_concrete', 'white_wool', accent='prismarine_bricks', glow='sea_lantern', style='disc')
charm('wyrmscale_amulet', 'red_nether_bricks', 'netherite_block', accent='orange_terracotta', glow='glowstone', style='knot')
charm('hunters_band', 'brown_concrete', 'oak_planks', accent='orange_wool', style='knot')
charm('coin_clip', 'gold_block', 'iron_block', style='tag')
charm('iron_knuckle', 'iron_block', 'gray_concrete', accent='smooth_stone', style='knot')

# ---- weapons and tools ----
bow('ashwood_bow', 'stripped_birch_log', 'brown_wool', 'iron_block', length=30, style='curved')
bow('galeshear_bow', 'white_concrete', 'light_blue_concrete', 'quartz_block_side', accent='blue_ice', glow='sea_lantern', length=36, style='recurve')
bow('marshal_longbow', 'dark_oak_planks', 'brown_wool', 'gold_block', accent='red_wool', length=38, style='long')
hoe('bountiful_hoe', 'diamond_block', 'stripped_birch_log', 'gold_block', accent='lime_wool', style='hoe')
hoe('furrow_hoe', 'iron_block', 'spruce_planks', 'brown_wool', style='sickle')
dagger('brood_fang', 'purple_concrete', 'black_wool', 'netherite_block', glow='amethyst_block', length=12, style='curved')
sword('feral_blade', 'iron_block', 'brown_wool', 'copper_block', accent='red_concrete', length=22, width=3, style='cleaver', guard='wings')
staff('gale_staff', 'light_blue_concrete', 'stripped_birch_log', 'white_concrete', glow='blue_ice', length=34, style='ring')
staff('mire_scepter', 'green_terracotta', 'dark_oak_planks', 'moss_block', glow='slime_block', length=32, style='crook')
battleaxe('grave_cleaver', 'deepslate_bricks', 'dark_oak_planks', 'iron_block', accent='soul_sand', length=28, size=1.2, style='single')
fishing_rod('emberline_rod', 'copper_block', 'brown_wool', 'netherite_block', glow='magma', style='reel')
fishing_rod('magmaweave_rod', 'red_nether_bricks', 'black_wool', 'gold_block', glow='glowstone', style='reel')
fishing_rod('riverglass_rod', 'bamboo_block', 'brown_wool', 'iron_block', style='plain')
fishing_rod('tidecaller_rod', 'prismarine_bricks', 'white_wool', 'gold_block', glow='sea_lantern', style='reel')
pickaxe('seismic_pickaxe', 'diamond_block', 'dark_oak_planks', 'iron_block', accent='light_blue_concrete', length=22, style='mattock')
pickaxe('tempered_pickaxe', 'iron_block', 'spruce_planks', 'brown_wool', length=21, style='straight')
toolaxe('splitting_axe', 'iron_block', 'stripped_oak_log', 'brown_wool', style='felling')
toolaxe('timberfall_axe', 'diamond_block', 'dark_oak_planks', 'gold_block', style='broad')


# ---- hand models: things no archetype fits ----
@model('almanac_of_seasons', kind='block')
def almanac_of_seasons(m):
    _book(m, 'green_concrete', 'birch_planks', 'gold_block', mark='orange_concrete', thick=4)
    m.box(4.2, 4, 4, 5.2, 4.6, 12, 'red_concrete').box(10.6, 4, 4, 11.6, 4.6, 12, 'yellow_concrete')
    m.box(6.5, 4.4, 6.5, 9.5, 5, 9.5, 'light_blue_concrete', glow=True)


@model('credit_note', kind='block')
def credit_note(m):
    m.box(2, 0, 4, 14, 0.8, 12, 'sandstone_top').box(2.4, 0.8, 4.4, 13.6, 1.0, 11.6, 'birch_planks')
    m.box(4, 1.0, 5.6, 12, 1.2, 6.4, 'brown_wool').box(4, 1.0, 7.4, 10, 1.2, 8.2, 'brown_wool')
    m.box(10, 1.0, 9, 13, 1.4, 11, 'red_concrete').box(2.4, 1.0, 4.4, 4, 1.2, 6, 'green_concrete')


@model('galecrest_plume', kind='block')
def galecrest_plume(m):
    _feather(m, 'white_concrete', 'light_blue_concrete', 'gold_block')
    m.box(4, 1.2, 4, 12, 1.6, 8, 'light_blue_concrete').box(5.5, 1.6, 5, 10.5, 2.0, 7, 'blue_ice', glow=True)
    m.box(7, 1.6, 1, 9, 2.2, 3, 'sea_lantern', glow=True)


@model('wayfarers_compass', kind='block')
def wayfarers_compass(m):
    m.box(3.5, 0, 3.5, 12.5, 2.5, 12.5, 'copper_block').box(4.5, 2.5, 4.5, 11.5, 3, 11.5, 'white_stained_glass')
    m.box(7.4, 3, 4.8, 8.6, 3.4, 8, 'red_concrete').box(7.4, 3, 8, 8.6, 3.4, 11.2, 'white_concrete')
    m.box(7.2, 2.5, 12.5, 8.8, 2.9, 14.5, 'copper_block').box(7.4, 3, 7.4, 8.6, 3.8, 8.6, 'gold_block')


@model('rift_lodestar', kind='block')
def rift_lodestar(m):
    m.box(3.5, 0, 3.5, 12.5, 2, 12.5, 'deepslate_bricks').box(4.5, 2, 4.5, 11.5, 3, 11.5, 'purple_stained_glass')
    m.box(7.4, 3, 4, 8.6, 3.6, 8, 'amethyst_block', glow=True).box(7.4, 3, 8, 8.6, 3.6, 12, 'white_concrete')
    m.box(5.5, 3, 7.4, 10.5, 3.4, 8.6, 'iron_block').box(7.2, 3, 7.2, 8.8, 4.2, 8.8, 'crying_obsidian')


@model('null_astrolabe', kind='block')
def null_astrolabe(m):
    m.box(4, 0, 4, 12, 1.5, 12, 'netherite_block').box(7, 1.5, 7, 9, 5, 9, 'black_concrete')
    m.box(2.5, 5, 7.2, 13.5, 6, 8.8, 'crying_obsidian').box(7.2, 5, 2.5, 8.8, 6, 13.5, 'crying_obsidian')
    m.box(4, 6, 7.4, 12, 6.6, 8.6, 'purple_concrete').box(6.4, 6, 6.4, 9.6, 8.4, 9.6, 'amethyst_block', glow=True)
    m.box(3.5, 5.2, 3.5, 4.5, 5.8, 4.5, 'gold_block').box(11.5, 5.2, 11.5, 12.5, 5.8, 12.5, 'gold_block')


@model('marrow_flute', kind='block')
def marrow_flute(m):
    m.box(3, 0.5, 6.5, 13, 3, 9.5, 'bone_block_side').box(2.4, 0.5, 6, 3.4, 3.4, 10, 'bone_block_top')
    for x in (5.5, 7.5, 9.5, 11.5):
        m.box(x, 3, 7.4, x + 0.8, 3.3, 8.2, 'black_concrete')
    m.box(12.4, 0.5, 6, 13.4, 3.4, 10, 'calcite').box(7, 3, 6.3, 9, 3.2, 6.7, 'red_wool')


@model('tithe_crown', kind='block')
def tithe_crown(m):
    m.box(3.5, 0, 3.5, 12.5, 4, 12.5, 'gold_block').box(4.5, 1, 4.5, 11.5, 3.2, 11.5, 'black_concrete')
    for x, z in ((3.5, 3.5), (7, 3.5), (10.5, 3.5), (3.5, 10.5), (7, 10.5), (10.5, 10.5), (3.5, 7), (10.5, 7)):
        m.box(x, 4, z, x + 2, 7, z + 2, 'gold_block')
    m.box(7, 4, 3.5, 9, 8, 5.5, 'gold_block').box(7.4, 4, 3.2, 8.6, 6, 3.6, 'red_concrete', glow=True)
    m.box(7.2, 2, 3.2, 8.8, 3.4, 3.6, 'light_blue_concrete', glow=True)
