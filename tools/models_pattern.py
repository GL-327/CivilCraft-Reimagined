"""Pattern gear: the copies press any block into the old gear patterns. Every material makes a sword, a battle axe, a pickaxe,
a shovel and a hoe, each cut from the block itself on a handle that suits it, with its own trim, accent and, for the bright
blocks, a glow. One line a material: head, handle, trim, accent, glow, then the sword's blade and guard and the axe, pickaxe,
shovel and hoe styles.

Held things stand upright: X runs across the flat of the item, Y from pommel to tip, Z through it.
"""

from models import battleaxe, hoe, pickaxe, shovel, sword

MATERIALS = (
    ('andesite', 'andesite', 'stripped_spruce_log', 'polished_andesite', None, None, 'broad', 'bar', 'single', 'straight', 'square', 'hoe'),
    ('diorite', 'marble', 'stripped_birch_log', 'quartz_block_side', None, None, 'straight', 'disc', 'crescent', 'curved', 'spade', 'sickle'),
    ('granite', 'orange_terracotta', 'stripped_oak_log', 'terracotta', None, None, 'cleaver', 'bar', 'single', 'mattock', 'square', 'hoe'),
    ('tuff', 'tuff', 'stripped_dark_oak_log', 'deepslate', None, None, 'broad', 'none', 'hammer', 'straight', 'square', 'hoe'),
    ('calcite', 'calcite', 'stripped_birch_log', 'bone_block_side', None, None, 'rapier', 'disc', 'crescent', 'curved', 'spade', 'scythe'),
    ('terracotta', 'terracotta', 'stripped_oak_log', 'brown_terracotta', 'orange_terracotta', None, 'curved', 'disc', 'single', 'curved', 'spade', 'hoe'),
    ('mud', 'mud', 'stripped_oak_log', 'dirt', None, None, 'cleaver', 'none', 'hammer', 'mattock', 'scoop', 'hoe'),
    ('basalt', 'basalt_side', 'stripped_dark_oak_log', 'blackstone', 'magma', None, 'broad', 'wings', 'double', 'straight', 'square', 'scythe'),
    ('blackstone', 'blackstone', 'crimson_stem', 'polished_blackstone', 'gold_block', None, 'broad', 'wings', 'double', 'mattock', 'square', 'sickle'),
    ('deepslate', 'deepslate', 'stripped_dark_oak_log', 'deepslate_tiles', None, None, 'straight', 'bar', 'single', 'straight', 'square', 'hoe'),
    ('bone', 'bone_block_side', 'bone_block_top', 'brown_wool', None, None, 'curved', 'none', 'crescent', 'curved', 'scoop', 'scythe'),
    ('hay', 'hay_block_side', 'stripped_oak_log', 'brown_wool', 'red_wool', None, 'straight', 'bar', 'single', 'curved', 'spade', 'sickle'),
    ('kelp', 'dried_kelp_side', 'stripped_jungle_log', 'green_wool', None, None, 'curved', 'none', 'crescent', 'curved', 'scoop', 'scythe'),
    ('cactus', 'cactus_side', 'stripped_jungle_log', 'green_wool', 'sand', None, 'straight', 'wings', 'single', 'straight', 'spade', 'sickle'),
    ('pumpkin', 'pumpkin_side', 'stripped_oak_log', 'green_wool', None, 'glowstone', 'cleaver', 'disc', 'single', 'mattock', 'scoop', 'scythe'),
    ('snow', 'snow', 'stripped_birch_log', 'gray_wool', 'ice', None, 'straight', 'disc', 'crescent', 'curved', 'scoop', 'sickle'),
    ('cherry', 'wood_cherry', 'stripped_cherry_log', 'pink_concrete', 'white_wool', None, 'rapier', 'wings', 'crescent', 'curved', 'spade', 'sickle'),
    ('bamboo', 'bamboo_block', 'stripped_bamboo_block', 'green_wool', 'lime_wool', None, 'straight', 'none', 'single', 'straight', 'spade', 'sickle'),
    ('mangrove', 'crimson_planks', 'oak_log', 'mud', 'moss_block', None, 'cleaver', 'bar', 'single', 'curved', 'spade', 'hoe'),
    ('pale_oak', 'wood_birch', 'stripped_birch_log', 'gray_wool', 'orange_concrete', None, 'straight', 'disc', 'crescent', 'straight', 'square', 'scythe'),
    ('crimson', 'crimson_stem', 'crimson_planks', 'nether_wart_block', None, 'shroomlight', 'curved', 'wings', 'double', 'curved', 'scoop', 'scythe'),
    ('warped', 'warped_stem', 'warped_planks', 'warped_wart_block', None, 'sea_lantern', 'curved', 'disc', 'crescent', 'curved', 'scoop', 'sickle'),
    ('prismarine', 'prismarine', 'stripped_spruce_log', 'dark_prismarine', None, 'sea_lantern', 'straight', 'wings', 'crescent', 'straight', 'spade', 'scythe'),
    ('quartz', 'quartz_block_side', 'stripped_birch_log', 'gold_block', None, None, 'rapier', 'bar', 'single', 'straight', 'square', 'hoe'),
    ('purpur', 'purpur_block', 'end_stone', 'end_stone', None, 'end_rod', 'straight', 'wings', 'crescent', 'curved', 'spade', 'scythe'),
    ('end_stone', 'end_stone', 'purpur_block', 'purpur_block', None, 'end_rod', 'broad', 'disc', 'hammer', 'mattock', 'square', 'hoe'),
    ('magma', 'magma', 'blackstone', 'nether_bricks', None, 'magma', 'broad', 'wings', 'double', 'mattock', 'square', 'scythe'),
    ('glowstone', 'glowstone', 'stripped_oak_log', 'gold_block', None, 'glowstone', 'straight', 'disc', 'single', 'curved', 'spade', 'sickle'),
    ('sea_lantern', 'sea_lantern', 'prismarine', 'prismarine_bricks', None, 'sea_lantern', 'rapier', 'disc', 'crescent', 'curved', 'scoop', 'scythe'),
    ('nether_brick', 'nether_bricks', 'crimson_stem', 'blackstone', None, None, 'broad', 'bar', 'hammer', 'mattock', 'square', 'hoe'),
    ('red_nether_brick', 'red_nether_bricks', 'crimson_stem', 'nether_wart_block', None, None, 'cleaver', 'wings', 'double', 'mattock', 'square', 'sickle'),
    ('copper', 'copper_block', 'stripped_oak_log', 'copper_patina', 'brass', None, 'straight', 'bar', 'single', 'curved', 'spade', 'hoe'),
    ('amethyst', 'amethyst_block', 'stripped_dark_oak_log', 'copper_block', 'calcite', 'end_rod', 'rapier', 'bar', 'crescent', 'straight', 'spade', 'sickle'),
    ('lapis', 'lapis_block', 'stripped_spruce_log', 'gold_block', None, None, 'straight', 'wings', 'single', 'curved', 'spade', 'hoe'),
    ('redstone', 'redstone_block', 'stripped_dark_oak_log', 'iron_block', None, 'magma', 'straight', 'bar', 'single', 'straight', 'square', 'hoe'),
    ('coal', 'coal_block', 'stripped_oak_log', 'iron_block', None, 'magma', 'broad', 'bar', 'hammer', 'mattock', 'square', 'hoe'),
    ('packed_ice', 'packed_ice', 'stripped_birch_log', 'snow', 'blue_ice', None, 'straight', 'disc', 'crescent', 'straight', 'spade', 'scythe'),
    ('slime', 'slime_block', 'stripped_jungle_log', 'lime_wool', None, None, 'broad', 'none', 'hammer', 'mattock', 'scoop', 'hoe'),
    ('honeycomb', 'honeycomb_block', 'stripped_oak_log', 'yellow_wool', None, None, 'straight', 'disc', 'single', 'curved', 'scoop', 'sickle'),
    ('resin', 'orange_concrete', 'stripped_birch_log', 'brown_terracotta', 'yellow_concrete', None, 'curved', 'disc', 'crescent', 'curved', 'spade', 'sickle'),
    ('sculk', 'sculk', 'deepslate', 'deepslate_tiles', None, 'sea_lantern', 'curved', 'wings', 'crescent', 'curved', 'scoop', 'scythe'),
    ('crying_obsidian', 'crying_obsidian', 'stripped_dark_oak_log', 'amethyst_block', None, 'pearlescent_froglight_side', 'broad', 'wings', 'double', 'straight', 'square', 'scythe'),
    ('obsidian', 'obsidian', 'blackstone', 'iron_block', None, None, 'broad', 'bar', 'hammer', 'mattock', 'square', 'hoe'),
    ('gilded_blackstone', 'gilded_blackstone', 'crimson_stem', 'gold_block', 'raw_gold_block', None, 'cleaver', 'wings', 'double', 'mattock', 'square', 'sickle'),
    ('emerald', 'emerald_block', 'stripped_spruce_log', 'gold_block', None, None, 'rapier', 'wings', 'single', 'straight', 'spade', 'hoe'),
    ('blue_ice', 'blue_ice', 'stripped_birch_log', 'packed_ice', 'snow', None, 'curved', 'disc', 'crescent', 'curved', 'scoop', 'scythe'),
    ('shroomlight', 'shroomlight', 'crimson_stem', 'nether_wart_block', None, 'shroomlight', 'straight', 'disc', 'single', 'curved', 'scoop', 'sickle'),
    ('honey', 'honey_block_side', 'stripped_oak_log', 'yellow_wool', None, None, 'curved', 'none', 'hammer', 'curved', 'scoop', 'hoe'),
    ('dark_prismarine', 'dark_prismarine', 'prismarine', 'prismarine_bricks', None, 'sea_lantern', 'broad', 'wings', 'double', 'mattock', 'square', 'scythe'),
    ('echo', 'sculk', 'deepslate_tiles', 'cyan_concrete', None, 'sea_lantern', 'rapier', 'wings', 'crescent', 'straight', 'spade', 'scythe'),
    ('ancient_debris', 'netherite_block', 'blackstone', 'gold_block', None, 'magma', 'broad', 'wings', 'double', 'mattock', 'square', 'scythe'),
    ('dragon', 'black_concrete', 'purpur_block', 'purple_concrete', None, 'pearlescent_froglight_side', 'curved', 'wings', 'crescent', 'curved', 'scoop', 'scythe'),
)

for name, head, shaft, trim, accent, glow, blade, guard, axe, pick, spade, hoe_style in MATERIALS:
    sword(name + '_sword', head, shaft, trim, accent=accent, glow=glow, style=blade, guard=guard,
          width=2.9 if blade in ('broad', 'cleaver') else 2.6 if blade == 'rapier' else 3.0)
    battleaxe(name + '_axe', head, shaft, trim, accent=accent, glow=glow, style=axe, length=26, size=1.1)
    pickaxe(name + '_pickaxe', head, shaft, trim, accent=accent, glow=glow, style=pick)
    shovel(name + '_shovel', head, shaft, trim, accent=accent, glow=glow, style=spade)
    hoe(name + '_hoe', head, shaft, trim, accent=accent, glow=glow, style=hoe_style)
