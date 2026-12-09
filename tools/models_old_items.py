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
orb('brood_core', 'purple_concrete', trim='netherite_block', glow='glowstone', size=9, style='stand')
orb('deepsworn_core', 'cyan_concrete', trim='prismarine_bricks', glow='sea_lantern', size=9, style='ringed')
orb('drius_core', 'blue_concrete', trim='iron_block', glow='sea_lantern', size=10, style='ringed')
orb('gilded_core', 'gold_block', trim='raw_gold_block', glow='glowstone', size=9, style='stand')
orb('grave_core', 'green_terracotta', trim='soul_sand', accent='moss_block', glow='sculk', size=9, style='stand')
orb('mire_core', 'lime_concrete', trim='moss_block', glow='slime_block', size=9, style='plain')
orb('null_core', 'black_concrete', trim='crying_obsidian', glow='amethyst_block', size=10, style='ringed')
orb('ossein_core', 'bone_block_side', trim='calcite', glow='quartz_block_side', size=9, style='stand')
orb('wrack_pearl', 'prismarine_bricks', trim='dark_prismarine', accent='sea_lantern', size=8, style='plain')
orb('bog_pearl', 'lime_terracotta', trim='moss_block', size=7, style='plain')
orb('enchanted_ender_pearl', 'warped_wart_block', trim='black_concrete', glow='amethyst_block', size=8, style='plain')
orb('refined_ender_pearl', 'cyan_stained_glass', trim='gold_block', glow='sea_lantern', size=9, style='ringed')
orb('gale_eye', 'white_concrete', trim='light_blue_concrete', glow='blue_ice', size=11, style='stand')
orb('phase_lens', 'purple_stained_glass', trim='iron_block', glow='amethyst_block', size=9, style='ringed')
orb('wyrm_cinder_heart', 'magma', trim='netherite_block', glow='glowstone', size=11, style='stand')
orb('enchanted_slime_ball', 'slime_block', trim='moss_block', glow='lime_wool', size=8, style='plain')
orb('painted_bobber', 'red_concrete', trim='white_concrete', accent='yellow_concrete', size=8, style='stand')

# ---- shards ----
shard('brine_scale', 'prismarine_bricks', trim='dark_prismarine', accent='sea_lantern', count=3, style='splinter')
shard('drius_core_fragment', 'blue_concrete', trim='iron_block', glow='sea_lantern', count=2, style='crystal')
shard('rift_shard', 'amethyst_block', trim='purple_concrete', glow='budding_amethyst', count=4, style='crystal')
shard('rime_crystal', 'packed_ice', trim='smooth_stone', glow='blue_ice', count=5, style='crystal')
shard('phase_prism', 'purple_stained_glass', trim='black_concrete', glow='amethyst_block', count=3, style='crystal')
shard('marrow_shard', 'bone_block_side', trim='calcite', count=3, style='splinter')
shard('rot_tusk', 'sandstone', trim='moss_block', accent='bone_block_side', count=2, style='splinter')
shard('enchanted_bone', 'bone_block_top', trim='purple_concrete', glow='amethyst_block', count=2, style='splinter')
shard('enchanted_diamond', 'diamond_block', trim='light_blue_concrete', glow='sea_lantern', count=3, style='crystal')
shard('wyrmsoul_prism', 'orange_stained_glass', trim='netherite_block', glow='glowstone', count=5, style='crystal')
shard('molten_fin', 'orange_terracotta', trim='netherite_block', glow='magma', count=3, style='splinter')

# ---- vials and powders ----
vial('abyssal_ink', 'black_concrete', 'dark_oak_planks', accent='purple_concrete', style='round')
vial('bog_jar', 'green_terracotta', 'oak_planks', accent='moss_block', style='flask')
vial('mire_gel', 'lime_concrete', 'spruce_planks', accent='slime_block', style='round')
vial('sap_vial', 'honey_block_side', 'birch_planks', accent='orange_concrete', style='tall')
vial('feral_essence', 'red_concrete', 'iron_block', glow='magma', style='flask')
vial('null_dust', 'purple_concrete', 'netherite_block', accent='black_concrete', glow='amethyst_block', style='tall')
vial('sandglass_grain', 'sandstone_top', 'gold_block', accent='yellow_concrete', glow='glowstone', style='tall')
vial('venom_gland', 'lime_wool', 'dark_oak_planks', accent='green_concrete', style='flask')
vial('deep_residue', 'cyan_concrete', 'deepslate_bricks', accent='black_concrete', glow='sea_lantern', style='round')
vial('grave_silt', 'soul_sand', 'brown_wool', accent='brown_concrete', style='round')
vial('enchanted_cod', 'tube_coral_block', 'oak_planks', accent='white_concrete', style='flask')

# ---- ingots, plates and scraps ----
plate('division_scrap', 'gray_concrete', trim='iron_block', accent='black_concrete', style='scrap')
plate('gilt_scrap', 'raw_gold_block', trim='gold_block', style='scrap')
plate('enchanted_gold', 'gold_block', trim='raw_gold_block', glow='glowstone', style='ingot')
plate('enchanted_iron', 'iron_block', trim='smooth_stone', glow='sea_lantern', style='ingot')
plate('enchanted_coal', 'coal_block', trim='blackstone', glow='magma', style='scrap')
plate('magma_scale', 'red_nether_bricks', trim='netherite_block', glow='magma', style='disc')
plate('marshal_insignia', 'sandstone', trim='gold_block', accent='red_concrete', style='disc')
plate('nemesis_sigil', 'red_concrete', trim='netherite_block', accent='black_concrete', glow='magma', style='disc')

# ---- pendants and keepsakes ----
charm('feral_tooth', 'bone_block_side', 'brown_wool', accent='red_concrete', style='tooth')
charm('grudge_fang', 'bone_block_top', 'black_wool', glow='magma', accent='red_concrete', style='tooth')
charm('hunt_token', 'oak_planks', 'brown_wool', accent='orange_concrete', style='tag')
charm('gravewax_seal', 'brown_concrete', 'soul_sand', accent='honeycomb_block', style='disc')
charm('gilded_signet', 'gold_block', 'raw_gold_block', accent='red_concrete', glow='glowstone', style='disc')
charm('whetstone_charm', 'smooth_stone', 'brown_wool', accent='iron_block', style='tag')
charm('ember_locket', 'copper_block', 'black_wool', accent='orange_concrete', glow='magma', style='disc')
charm('tidal_locket', 'light_blue_concrete', 'white_wool', accent='prismarine_bricks', glow='sea_lantern', style='disc')
charm('wyrmscale_amulet', 'red_nether_bricks', 'netherite_block', accent='orange_terracotta', glow='glowstone', style='knot')
charm('hunters_band', 'brown_concrete', 'oak_planks', accent='orange_wool', style='knot')
charm('coin_clip', 'gold_block', 'iron_block', style='tag')
charm('iron_knuckle', 'iron_block', 'gray_concrete', accent='smooth_stone', style='knot')

# ---- bundles ----
case('trade_goods', 'brown_concrete', 'oak_planks', accent='orange_wool', style='crate')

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


@model('one_page_book', kind='block')
def one_page_book(m):
    _book(m, 'brown_concrete', 'white_wool', 'oak_planks', thick=2.4, w=8, h=11)
    m.box(5, 2.4, 4, 11, 2.7, 11.5, 'white_wool').box(6, 2.7, 5.5, 10, 2.9, 6, 'black_wool')


@model('almost_bread', kind='block')
def almost_bread(m):
    m.box(3, 0, 5, 13, 4, 11, 'hay_block_side').box(4, 4, 5.5, 12, 5.4, 10.5, 'sandstone_top')
    m.box(3, 0, 5, 13, 1, 11, 'brown_concrete').box(8, 1, 4.6, 10, 3.2, 11.4, 'white_wool')


@model('seedless_apple', kind='block')
def seedless_apple(m):
    m.box(4, 0, 4, 12, 7, 12, 'red_concrete').box(5, 7, 5, 11, 8.4, 11, 'red_concrete')
    m.box(7.4, 8.4, 7.4, 8.6, 10.4, 8.6, 'dark_oak_planks').box(8.6, 8.8, 7, 11, 9.4, 9, 'lime_concrete')
    m.box(4.4, 3, 4.4, 5.4, 5, 5.4, 'pink_concrete')


@model('egg_within_an_egg', kind='block')
def egg_within_an_egg(m):
    m.box(4, 0, 4, 12, 3, 12, 'white_concrete').box(3.5, 3, 3.5, 12.5, 8, 12.5, 'white_concrete')
    m.box(4.5, 8, 4.5, 11.5, 11, 11.5, 'white_concrete').box(6, 11, 6, 10, 12, 10, 'white_concrete')
    m.box(6, 4, 3.2, 10, 7, 4, 'orange_terracotta').box(6.5, 4.5, 3.0, 9.5, 6.5, 3.4, 'yellow_concrete', glow=True)


@model('credit_note', kind='block')
def credit_note(m):
    m.box(2, 0, 4, 14, 0.8, 12, 'sandstone_top').box(2.4, 0.8, 4.4, 13.6, 1.0, 11.6, 'birch_planks')
    m.box(4, 1.0, 5.6, 12, 1.2, 6.4, 'brown_wool').box(4, 1.0, 7.4, 10, 1.2, 8.2, 'brown_wool')
    m.box(10, 1.0, 9, 13, 1.4, 11, 'red_concrete').box(2.4, 1.0, 4.4, 4, 1.2, 6, 'green_concrete')


@model('glass_feather', kind='block')
def glass_feather(m):
    _feather(m, 'light_blue_stained_glass', 'white_stained_glass', 'light_blue_concrete')


@model('galecrest_plume', kind='block')
def galecrest_plume(m):
    _feather(m, 'white_concrete', 'light_blue_concrete', 'gold_block')
    m.box(4, 1.2, 4, 12, 1.6, 8, 'light_blue_concrete').box(5.5, 1.6, 5, 10.5, 2.0, 7, 'blue_ice', glow=True)
    m.box(7, 1.6, 1, 9, 2.2, 3, 'sea_lantern', glow=True)


@model('feral_heart', kind='block')
def feral_heart(m):
    m.box(3, 0, 5, 8, 6, 11, 'red_concrete').box(8, 0, 5, 13, 6, 11, 'red_concrete')
    m.box(4, 6, 5.5, 7.5, 8, 10.5, 'red_nether_bricks').box(8.5, 6, 5.5, 12, 8, 10.5, 'red_nether_bricks')
    m.box(5, 0, 5, 11, 1.4, 11, 'netherite_block').box(7.4, 8, 6.5, 8.6, 11, 7.8, 'brown_concrete')
    m.box(3, 2, 7.5, 13, 2.8, 8.5, 'orange_concrete', glow=True)


@model('faceless_portrait', kind='block')
def faceless_portrait(m):
    m.box(2, 0, 6.5, 14, 14, 9.5, 'dark_oak_planks').box(3.5, 1.5, 6.2, 12.5, 12.5, 6.8, 'white_wool')
    m.box(5, 3, 5.9, 11, 11, 6.3, 'gray_concrete').box(6, 8, 5.8, 10, 10, 6.0, 'black_concrete')
    m.box(2, 13, 6.5, 14, 14, 9.5, 'gold_block')


@model('mirrored_map', kind='block')
def mirrored_map(m):
    m.box(2, 0, 4, 14, 1, 12, 'birch_planks').box(2.5, 1, 4.5, 8, 1.3, 11.5, 'sandstone_top')
    m.box(8, 1, 4.5, 13.5, 1.3, 11.5, 'sandstone_top').box(7.7, 1, 4, 8.3, 1.5, 12, 'black_wool')
    m.box(3.5, 1.3, 6, 6, 1.6, 8, 'green_concrete').box(10, 1.3, 6, 12.5, 1.6, 8, 'green_concrete')
    m.box(4, 1.3, 9, 7, 1.6, 10, 'light_blue_concrete').box(9, 1.3, 9, 12, 1.6, 10, 'light_blue_concrete')


@model('thirteen_hour_clock', kind='block')
def thirteen_hour_clock(m):
    m.box(3, 0, 3, 13, 2, 13, 'dark_oak_planks').box(4, 2, 4, 12, 3.5, 12, 'gold_block')
    m.box(5, 3.5, 5, 11, 4, 11, 'white_concrete').box(7.6, 4, 5.2, 8.4, 4.4, 8.4, 'black_concrete')
    m.box(8, 4, 7.6, 10.4, 4.4, 8.4, 'black_concrete').box(7.4, 4, 7.4, 8.6, 4.6, 8.6, 'red_concrete')
    m.box(7.6, 3.5, 11, 8.4, 4.4, 11.6, 'red_concrete')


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


@model('twice_fletched_arrow', kind='block')
def twice_fletched_arrow(m):
    m.box(7.2, 0.5, 1, 8.8, 1.6, 15, 'oak_planks').box(6.8, 0.5, 14, 9.2, 1.8, 15.5, 'iron_block')
    m.box(5.5, 0.5, 1, 10.5, 0.9, 4, 'white_wool').box(5.5, 0.5, 4.4, 10.5, 0.9, 7, 'red_wool')
    m.box(7.4, 1.6, 1, 8.6, 2.8, 4, 'white_wool').box(7.4, 1.6, 4.4, 8.6, 2.8, 7, 'red_wool')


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


@model('doorless_key', kind='block')
def doorless_key(m):
    m.box(2.5, 0.5, 5.5, 7.5, 2, 10.5, 'iron_block').box(4, 0.5, 7, 6, 2, 9, 'black_concrete')
    m.box(7.5, 0.5, 7, 14, 2, 9, 'iron_block').box(11, 0.5, 9, 12.4, 2, 11.6, 'iron_block')
    m.box(13, 0.5, 9, 14, 2, 10.6, 'iron_block').box(9, 0.5, 6, 10, 2, 7, 'smooth_stone')
    m.box(2.5, 2, 5.5, 3.5, 2.5, 10.5, 'light_gray_concrete')


@model('runic_keystone', kind='block')
def runic_keystone(m):
    m.box(3, 0, 3, 13, 3, 13, 'purpur_block').box(4.5, 3, 4.5, 11.5, 8, 11.5, 'purpur_block')
    m.box(6, 8, 6, 10, 10.5, 10, 'amethyst_block').box(7, 10.5, 7, 9, 12.5, 9, 'white_concrete', glow=True)
    m.box(6.8, 3.5, 4.2, 9.2, 7.5, 4.6, 'amethyst_block', glow=True).box(4.2, 5, 6.8, 4.6, 7.5, 9.2, 'amethyst_block', glow=True)
    m.box(11.4, 5, 6.8, 11.8, 7.5, 9.2, 'amethyst_block', glow=True)


@model('enchanted_rotten_flesh', kind='block')
def enchanted_rotten_flesh(m):
    m.box(3, 0, 4, 13, 2.5, 12, 'brown_concrete').box(4, 2.5, 5, 12, 3.5, 11, 'red_nether_bricks')
    m.box(5, 3.5, 6, 8, 4.2, 9, 'green_terracotta').box(9, 3.5, 7, 11.5, 4, 10, 'moss_block')
    m.box(6.5, 3.5, 9, 9.5, 4.4, 10.4, 'amethyst_block', glow=True).box(2.4, 0.5, 6, 3.4, 2, 9, 'brown_wool')


@model('enchanted_salmon', kind='block')
def enchanted_salmon(m):
    m.box(3, 0, 5.5, 11, 4, 10.5, 'fire_coral_block').box(4, 4, 6, 10, 4.8, 10, 'orange_concrete')
    m.box(11, 0.5, 6.5, 14, 3.5, 9.5, 'red_concrete').box(13.4, 0, 5.5, 14.6, 4, 10.5, 'red_concrete')
    m.box(4, 1.5, 5.2, 5, 3.2, 5.6, 'black_concrete').box(6.5, 4.8, 7, 8.5, 5.2, 9, 'amethyst_block', glow=True)
    m.box(7, 4, 4.5, 8.5, 5.4, 6, 'red_concrete')


@model('enchanted_wheat', kind='block')
def enchanted_wheat(m):
    m.box(6.8, 0, 5, 9.2, 6, 11, 'hay_block_side').box(6.4, 5.5, 4.5, 9.6, 6.5, 11.5, 'yellow_terracotta')
    m.box(7.4, 6, 7.4, 8.6, 12, 8.6, 'yellow_concrete')
    m.box(6.5, 8, 7.2, 7.5, 14, 8.8, 'sandstone_top').box(8.5, 8, 7.2, 9.5, 14, 8.8, 'sandstone_top')
    m.box(7.2, 12, 7.2, 8.8, 15, 8.8, 'gold_block', glow=True)
