"""Pattern gear: the copies press any block into the old gear patterns. Every material makes a sword, a battle axe, a pickaxe,
a shovel and a hoe, each cut from the block itself on a handle that suits it, with its own trim, accent and, for the bright
blocks, a glow. One line a material: head, handle, trim, accent, glow, then the sword's blade and guard and the axe, pickaxe,
shovel and hoe styles. On top of that each material has a motif of its own, grown on every piece where it fits: crystals,
thorns and spikes, drips, bands, teeth, set gems or blossoms. Lengths and head sizes vary by material, seeded by its name.

Held things stand upright: X runs across the flat of the item, Y from pommel to tip, Z through it.
"""

import random

from models import REGISTRY, battleaxe, hoe, motion_for, pickaxe, shovel, sword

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

# Motif, its material, and whether it shines.
MOTIFS = {
    'andesite': ('teeth', 'polished_andesite', False), 'diorite': ('gem', 'quartz_block_side', False), 'granite': ('teeth', 'terracotta', False),
    'tuff': ('teeth', 'tuff', False), 'calcite': ('gem', 'amethyst_block', False), 'terracotta': ('band', 'brown_terracotta', False),
    'mud': ('drip', 'mud', False), 'basalt': ('spike', 'basalt_side', False), 'blackstone': ('spike', 'polished_blackstone', False),
    'deepslate': ('teeth', 'deepslate_tiles', False), 'bone': ('teeth', 'bone_block_side', False), 'hay': ('band', 'brown_wool', False),
    'kelp': ('band', 'green_wool', False), 'cactus': ('spike', 'sand', False), 'pumpkin': ('gem', 'glowstone', True),
    'snow': ('drip', 'ice', False), 'cherry': ('blossom', 'pink_concrete', False), 'bamboo': ('band', 'stripped_bamboo_block', False),
    'mangrove': ('band', 'mud', False), 'pale_oak': ('band', 'gray_wool', False), 'crimson': ('spike', 'nether_wart_block', False),
    'warped': ('spike', 'warped_wart_block', False), 'prismarine': ('spike', 'dark_prismarine', False), 'quartz': ('crystal', 'quartz_block_side', False),
    'purpur': ('gem', 'end_rod', True), 'end_stone': ('spike', 'purpur_block', False), 'magma': ('spike', 'magma', True),
    'glowstone': ('crystal', 'glowstone', True), 'sea_lantern': ('crystal', 'sea_lantern', True), 'nether_brick': ('spike', 'nether_bricks', False),
    'red_nether_brick': ('spike', 'nether_wart_block', False), 'copper': ('band', 'copper_patina', False), 'amethyst': ('crystal', 'amethyst_block', False),
    'lapis': ('band', 'gold_block', False), 'redstone': ('gem', 'magma', True), 'coal': ('teeth', 'iron_block', False),
    'packed_ice': ('crystal', 'ice', False), 'slime': ('drip', 'slime_block', False), 'honeycomb': ('drip', 'honey_block_side', False),
    'resin': ('drip', 'orange_concrete', False), 'sculk': ('drip', 'sea_lantern', True), 'crying_obsidian': ('drip', 'pearlescent_froglight_side', True),
    'obsidian': ('spike', 'obsidian', False), 'gilded_blackstone': ('gem', 'gold_block', False), 'emerald': ('crystal', 'emerald_block', False),
    'blue_ice': ('crystal', 'blue_ice', False), 'shroomlight': ('gem', 'shroomlight', True), 'honey': ('drip', 'honey_block_side', False),
    'dark_prismarine': ('spike', 'prismarine', False), 'echo': ('crystal', 'sea_lantern', True), 'ancient_debris': ('spike', 'netherite_block', False),
    'dragon': ('spike', 'purple_concrete', False),
}


def spots(kind, length, size=1.0, width=3.0, style=None, guard='bar'):
    """Where a motif grows on each kind, in the finished model: up (things that rise), down (things that hang), out (x, y and a
    direction to point), edge (a line for teeth and which way they face), haft (heights for bands) and gems."""
    if kind == 'sword':
        g = 8 + width / 2 + {'bar': 2.2, 'wings': 1.2, 'disc': 1.6, 'none': 0.1}[guard]
        return dict(up=[(16 - g, 5.3), (g, 5.3)], down=[(16 - g, 4.0), (g, 4.0)], out=[(16 - g, 4.6, -1.8, 1.2), (g, 4.6, 1.8, 1.2), (8, -4.6, 0, -1.8)],
                    edge=(8 + width / 2, 8, 8 + width / 2, length - 4, 1), haft=[-1.6, 1.4], blade=[9.5, 13.5, 17.5], gems=[(8, 4.65), (8, -4.3)])
    if kind == 'axe':
        top = length - 7
        cy, h = top - 4.5, 5.5 * size
        bx, ex = 8 - (3 + 1.3 * size), 8 - (4.1 + 2.6 * size)
        return dict(up=[(bx, cy + h)], down=[(bx, cy - h)], out=[(ex, cy + h * 0.6, -1.5, 0.8), (12.3, cy + 0.8, 1.8, 0.4), (8, top + 4.6, 0, 1.6)],
                    edge=(ex, cy - h + 1, ex, cy + h - 1, -1), haft=[top - 11, top - 7], blade=[], gems=[(bx, cy)])
    if kind == 'pickaxe':
        top = length - 6
        reach = 7.2 * size
        tip = top + 0.9 - (0.6 if style == 'straight' else 3.4) - 0.2
        left = (5 - 3.2 * size + 0.7, top - 2.8) if style == 'mattock' else (8 - (1.9 + reach), tip)
        right = (8 + 1.9 + reach, tip)
        return dict(up=[(8, top + 3.4)], down=[(left[0], left[1] - 0.8), (right[0], right[1] - 0.8)],
                    out=[(left[0], left[1], -1.4, -0.9), (right[0], right[1], 1.4, -0.9)], edge=None, haft=[top - 9, top - 5], blade=[],
                    gems=[(8, top + 0.7)])
    if kind == 'shovel':
        top = length - 12
        y = top + 1.7
        return dict(up=[(8, y + 9.9)], down=[(4.8, y), (11.2, y)], out=[(4.4, y + 4, -1.4, 0.6), (11.6, y + 4, 1.4, 0.6)], edge=None,
                    haft=[top - 8, top - 4], blade=[], gems=[(8, y + 3)])
    top = length - 5
    # The hook ends where its style puts it: the hoe's blade drops short, the scythe sweeps out and down, the sickle curls back.
    up, tip, bend = {'hoe': ((5.5, top + 0.2), (2.0, top - 6.4), (2.2, top - 1.4)), 'scythe': ((5.0, top + 1.6), (-1.8, top - 6.0), (-0.6, top - 2.4)),
                     'sickle': ((5.6, top + 2.6), (1.4, top - 3.4), (1.0, top - 0.4))}[style or 'hoe']
    return dict(up=[up], down=[(tip[0], tip[1] - 0.2)], out=[(bend[0], bend[1], -1.6, 0.4), (8, top + 0.6, 0, 1.6)], edge=None,
                haft=[top - 10, top - 6], blade=[], gems=[(8, top - 0.9)])


def grow(m, motif, tex, glow, where, width):
    if motif == 'crystal':
        for x, y in where['up']:
            m.crystal(x, y, y + 3.8, 1.2, tex, lean=0.3 if x > 8 else -0.3 if x < 8 else 0.0, glow=glow)
        for x, y in where['gems']:
            m.gem(x, y, 1.3, 2.4, tex, glow=glow)
    elif motif == 'spike':
        for x, y, dx, dy in where['out']:
            m.spike(x, y, x + dx, y + dy, 1.1, tex, glow=glow)
    elif motif == 'drip':
        for x, y in where['down']:
            m.slab(x - 0.45, y - 2.4, x + 0.45, y, 0.9, tex, glow=glow)
            m.gem(x, y - 2.6, 1.1, 1.1, tex, glow=glow)
    elif motif == 'band':
        for y in where['haft']:
            m.rod(8, y, y + 0.7, 2.6, tex)
        for y in where['blade']:
            m.slab(8 - width / 2 - 0.25, y, 8 + width / 2 + 0.25, y + 0.6, 1.5, tex)
    elif motif == 'teeth':
        if where['edge']:
            x0, y0, x1, y1, side = where['edge']
            m.teeth(x0, y0, x1, y1, 4, 1.0, tex, side=side)
        else:
            for x, y, dx, dy in where['out']:
                m.spike(x, y, x + dx * 0.8, y + dy * 0.8, 0.9, tex)
    elif motif == 'gem':
        for x, y in where['gems']:
            m.gem(x, y, 1.6, 2.6, tex, glow=glow)
    elif motif == 'blossom':
        for x, y in where['up'] + where['down'] + [(x, y) for x, y, _, _ in where['out']]:
            m.gem(x, y, 1.2, 1.6, tex)


def decorate(name, motif, tex, glow, where, width=3.0):
    kind, options, build = REGISTRY[name]
    # The swing is guessed from the builder it came from, which the wrapper hides, so it is kept by name.
    motion = motion_for(name)
    if motion:
        options = dict(options, motion=motion)

    def full(m):
        build(m)
        grow(m, motif, tex, glow, where, width)

    REGISTRY[name] = (kind, options, full)


for name, head, shaft, trim, accent, glow, blade, guard, axe, pick, spade, hoe_style in MATERIALS:
    r = random.Random(name)
    motif, tex, shine = MOTIFS[name]
    width = 2.9 if blade in ('broad', 'cleaver') else 2.6 if blade == 'rapier' else 3.0
    lengths = dict(sword=r.randint(20, 25), axe=r.randint(24, 29), pickaxe=r.randint(21, 24), shovel=r.randint(24, 28), hoe=r.randint(22, 26))
    axe_size, pick_size = round(r.uniform(0.95, 1.3), 2), round(r.uniform(0.85, 1.2), 2)
    sword(name + '_sword', head, shaft, trim, accent=accent, glow=glow, style=blade, guard=guard, width=width, length=lengths['sword'])
    battleaxe(name + '_axe', head, shaft, trim, accent=accent, glow=glow, style=axe, length=lengths['axe'], size=axe_size)
    pickaxe(name + '_pickaxe', head, shaft, trim, accent=accent, glow=glow, style=pick, length=lengths['pickaxe'], size=pick_size)
    shovel(name + '_shovel', head, shaft, trim, accent=accent, glow=glow, style=spade, length=lengths['shovel'])
    hoe(name + '_hoe', head, shaft, trim, accent=accent, glow=glow, style=hoe_style, length=lengths['hoe'])
    decorate(name + '_sword', motif, tex, shine, spots('sword', lengths['sword'], width=width, guard=guard), width)
    decorate(name + '_axe', motif, tex, shine, spots('axe', lengths['axe'], axe_size))
    decorate(name + '_pickaxe', motif, tex, shine, spots('pickaxe', lengths['pickaxe'], pick_size, style=pick))
    decorate(name + '_shovel', motif, tex, shine, spots('shovel', lengths['shovel']))
    decorate(name + '_hoe', motif, tex, shine, spots('hoe', lengths['hoe'], style=hoe_style))
