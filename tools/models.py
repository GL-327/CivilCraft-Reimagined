"""Builds the cuboid item models under assets/civilcraft/models/item from short specs.

A spec is a function that adds boxes to a Model: where each box sits, which vanilla block texture covers it
and how it is turned. This file holds the builder. The specs are in the tools/models_*.py files, one per batch
of content, and every one of them is picked up by name. See tools/README.md.

    python tools/models.py                 writes every model
    python tools/models.py --preview DIR   also renders them to DIR as the inventory shows them
    python tools/models.py --only NAME     limits either to names that contain NAME

Models only use textures the game ships, listed in src/test/resources/vanilla_model_textures.txt. The first
19 models were made by hand before this tool existed. They are listed in HAND_MADE and never overwritten.
"""

import argparse
import math
import os
import sys

import numpy as np

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'civilcraft', 'models', 'item')
ALLOWED = os.path.join(ROOT, 'src', 'test', 'resources', 'vanilla_model_textures.txt')

HAND_MADE = {
    'abyssal_longbow', 'cinderwake_greatsword', 'daniels_pickaxe', 'deepsworn_glaive', 'ender_phase_helmet', 'harveys_stick',
    'hpebm_mk1', 'hpebm_mk2', 'hpebm_mk3', 'hpebm_mk4', 'hpebm_mk5', 'rift_katana', 'riftbinder_staff', 'sovereign_edge',
    'the_gavel', 'ultra_overclocked_hpebm', 'venomous_dagger', 'voidwalkers_crown', 'warlord_halberd',
}

# Every vanilla block texture a spec may name, and the HD material that skins it. Specs keep their vanilla names,
# so a new batch is skinned for free and a spec can also name a material (see mats.py) directly.
REMAP = {
    'amethyst_block': 'crystal_amethyst', 'budding_amethyst': 'crystal_amethyst', 'andesite': 'stone', 'azalea_leaves': 'leaf',
    'flowering_azalea_leaves': 'leaf', 'bamboo_block': 'wood_bamboo', 'stripped_bamboo_block': 'wood_bamboo', 'basalt_side': 'basalt',
    'smooth_basalt': 'basalt', 'birch_planks': 'wood_birch', 'stripped_birch_log': 'wood_birch', 'black_concrete': 'enamel_black',
    'black_wool': 'wrap_black', 'blackstone': 'blackstone', 'polished_blackstone': 'blackstone', 'gilded_blackstone': 'blackstone',
    'blue_concrete': 'enamel_blue', 'blue_ice': 'ice_deep', 'ice': 'ice', 'packed_ice': 'ice', 'blue_wool': 'cloth_blue',
    'bone_block_side': 'bone', 'bone_block_top': 'bone', 'bricks': 'brick', 'brown_concrete': 'enamel_brown',
    'brown_terracotta': 'clay_brown', 'brown_wool': 'wrap_brown', 'cactus_side': 'moss', 'dried_kelp_side': 'moss', 'moss_block': 'moss',
    'calcite': 'marble', 'coal_block': 'coal', 'coarse_dirt': 'dirt', 'dirt': 'dirt', 'rooted_dirt': 'dirt', 'cobblestone': 'cobble',
    'mossy_cobblestone': 'cobble_mossy', 'cobweb': 'web', 'copper_block': 'copper', 'cut_copper': 'copper',
    'crimson_planks': 'wood_crimson', 'crimson_stem': 'wood_crimson', 'warped_stem': 'wood_warped', 'warped_planks': 'wood_warped',
    'crying_obsidian': 'obsidian', 'obsidian': 'obsidian', 'sculk': 'void_matter', 'cyan_concrete': 'enamel_cyan',
    'cyan_stained_glass': 'glass_blue', 'light_blue_stained_glass': 'glass_blue', 'cyan_terracotta': 'clay_cyan',
    'dark_oak_log': 'wood_dark_oak', 'dark_oak_planks': 'wood_dark_oak', 'stripped_dark_oak_log': 'wood_dark_oak',
    'dark_prismarine': 'prismarine_dark', 'prismarine': 'prismarine', 'prismarine_bricks': 'prismarine',
    'dead_brain_coral_block': 'fossil', 'dead_tube_coral_block': 'fossil', 'tube_coral_block': 'coral_blue', 'fire_coral_block': 'coral_red',
    'deepslate': 'deepslate', 'polished_deepslate': 'deepslate', 'deepslate_bricks': 'deepslate_tile', 'deepslate_tiles': 'deepslate_tile',
    'diamond_block': 'crystal_blue', 'emerald_block': 'crystal_emerald', 'redstone_block': 'crystal_ruby', 'lapis_block': 'lapis',
    'end_rod': 'energy_white', 'end_stone': 'end_stone', 'glass': 'glass', 'white_stained_glass': 'glass', 'light_gray_stained_glass': 'glass_smoke',
    'lime_stained_glass': 'glass_green', 'orange_stained_glass': 'glass_amber', 'yellow_stained_glass': 'glass_amber',
    'purple_stained_glass': 'glass_purple', 'glowstone': 'energy_amber', 'shroomlight': 'energy_amber', 'ochre_froglight_side': 'energy_amber',
    'redstone_lamp_on': 'energy_amber', 'magma': 'energy_red', 'sea_lantern': 'energy_blue', 'soul_lantern': 'energy_blue',
    'pearlescent_froglight_side': 'energy_magenta', 'gold_block': 'gold', 'raw_gold_block': 'brass', 'iron_block': 'steel',
    'raw_iron_block': 'rusted', 'lodestone_top': 'riveted_iron', 'netherite_block': 'netherite', 'gravel': 'gravel',
    'gray_concrete': 'enamel_gray', 'gray_wool': 'cloth_grey', 'green_concrete': 'enamel_green', 'green_terracotta': 'clay_green',
    'lime_terracotta': 'clay_green', 'green_wool': 'cloth_green', 'lime_wool': 'cloth_green', 'hay_block_side': 'hay',
    'honey_block_side': 'honey', 'honeycomb_block': 'honey', 'light_blue_concrete': 'enamel_light_blue', 'light_blue_wool': 'cloth_cyan',
    'light_gray_concrete': 'enamel_light_gray', 'light_gray_wool': 'cloth_white', 'lime_concrete': 'enamel_lime',
    'magenta_concrete': 'enamel_magenta', 'mud': 'mud', 'soul_sand': 'mud', 'mushroom_stem': 'bone', 'nether_bricks': 'nether_brick',
    'red_nether_bricks': 'brick_red', 'nether_wart_block': 'wart', 'warped_wart_block': 'chitin_teal', 'oak_log': 'wood_oak',
    'oak_planks': 'wood_oak', 'stripped_oak_log': 'wood_oak', 'stripped_jungle_log': 'wood_oak', 'spruce_log': 'wood_spruce',
    'spruce_planks': 'wood_spruce', 'stripped_spruce_log': 'wood_spruce', 'stripped_cherry_log': 'wood_cherry',
    'orange_concrete': 'enamel_orange', 'orange_terracotta': 'clay_orange', 'orange_wool': 'cloth_orange', 'pumpkin_side': 'enamel_orange',
    'pink_concrete': 'enamel_pink', 'polished_andesite': 'stone_polished', 'smooth_stone': 'stone_polished', 'stone': 'stone',
    'stone_bricks': 'stone_brick', 'purple_concrete': 'enamel_purple', 'purple_terracotta': 'clay_purple', 'purple_wool': 'cloth_purple',
    'purpur_block': 'purpur', 'quartz_block_side': 'quartz', 'red_concrete': 'enamel_red', 'red_wool': 'wrap_red', 'sand': 'sand',
    'sandstone': 'sandstone', 'sandstone_top': 'sandstone', 'slime_block': 'slime', 'snow': 'snow', 'terracotta': 'clay',
    'tuff': 'tuff', 'white_concrete': 'enamel_white', 'white_wool': 'cloth_white', 'yellow_concrete': 'enamel_yellow',
    'yellow_terracotta': 'clay_yellow', 'yellow_wool': 'cloth_yellow', 'calcite_top': 'marble',
}

# For a vanilla name that is not listed above: the first keyword found wins.
KEYWORDS = (
    ('glass', 'glass'), ('wool', 'cloth_white'), ('concrete', 'enamel_gray'), ('terracotta', 'clay'), ('log', 'wood_oak'),
    ('planks', 'wood_oak'), ('stem', 'wood_oak'), ('ice', 'ice'), ('lantern', 'energy_blue'), ('froglight', 'energy_amber'),
    ('copper', 'copper'), ('iron', 'steel'), ('gold', 'gold'), ('leaves', 'leaf'), ('brick', 'stone_brick'), ('coral', 'coral_blue'),
    ('sand', 'sand'), ('dirt', 'dirt'), ('slate', 'deepslate'), ('ore', 'stone'),
)


def skin(tex):
    """The material name for a texture a spec asked for: a material itself, a vanilla name or a keyword match."""
    import mats
    if tex in mats.NAMES:
        return tex
    if tex in REMAP:
        return REMAP[tex]
    for word, material in KEYWORDS:
        if word in tex:
            return material
    return 'stone'


# Where the hand is, in the numbers the hand-made models use: third person and first person.
HAND = (0.9, -1.3)
EYE = (-0.35, -0.87)
SLOT = 7.5
FRAME = 7.0

REGISTRY = {}

# In the hand -X is the under side: the game's own axe has its bit there. These were drawn with the cutting side on +X, so they were
# held upside down, and are turned over once built. Draw new ones with the edge on -X and the point of a blade towards +X.
TURNED_OVER = {
    'carver_for_twelve', 'plate_cutter', 'field_knife', 'walker_cleaver', 'next_of_kin', 'skeleton_key', 'clearing_axe', 'benching_axe',
    'windfall_axe', 'hoarfrost_cleaver', 'pinking_shears', 'ridgebreaker', 'n_46_ft', 'flint_hatchet', 'resin_adze', 'rigline_axe',
    'borrowed_cleaver', 'shieldwall_axe', 'jawbone_hoe', 'briarhook', 'growlamp_hoe', 'cinder_halberd',
}


def model(name, kind='held', **options):
    """Registers a spec. The function gets an empty Model and fills it."""
    def wrap(build):
        if name in REGISTRY:
            raise ValueError('two specs named ' + name)
        REGISTRY[name] = (kind, options, build)
        return build
    return wrap


def rot(axis, degrees):
    c, s = math.cos(math.radians(degrees)), math.sin(math.radians(degrees))
    if axis == 'x':
        return np.array([[1, 0, 0], [0, c, -s], [0, s, c]])
    if axis == 'y':
        return np.array([[c, 0, s], [0, 1, 0], [-s, 0, c]])
    return np.array([[c, -s, 0], [s, c, 0], [0, 0, 1]])


def display_matrix(rotation):
    return rot('x', rotation[0]) @ rot('y', rotation[1]) @ rot('z', rotation[2])


def euler(matrix):
    """The x, y and z angles of a display rotation. The client turns a model about z, then y, then x."""
    b = math.degrees(math.asin(max(-1.0, min(1.0, matrix[0, 2]))))
    if abs(matrix[0, 2]) > 0.99999:
        # Straight along x: the x and z turns are one turn, so all of it goes to z.
        return 0.0, b, math.degrees(math.atan2(matrix[1, 0], matrix[1, 1]))
    return math.degrees(math.atan2(-matrix[1, 2], matrix[2, 2])), b, math.degrees(math.atan2(-matrix[0, 1], matrix[0, 0]))


def turned(steps):
    """Turns about the display axes, done in order to the upright model."""
    matrix = np.eye(3)
    for axis, degrees in steps:
        matrix = rot(axis, degrees) @ matrix
    return matrix


# ------------------------------------------------------------------ motions
# How each class of held item sits in the hands and moves for a client with the pack. Every number for a class is in
# its row. The display axes are x right, y up and z toward the eye in first person, and x across the body, y forward
# and z up in third person, for the right hand; the left hand is the mirror.
#   swing   the attack animation: ('whack', 'stab' or 'none', ticks). A plain swing is ('whack', 6)
#   first, third   the hold. turn: turns done in order to the upright model. at: where the grip lands, in pixels.
#           slide: how far up the long axis the hand sits, as a part of the height. size: times the usual scale
#   active  a second model while a button is held. on: 'attack' (only for the player whose eyes these are) or 'use'.
#           first, third: holds that replace the ones above. move1, move3: pixels the item moves in first and third person.
#           spin: the part of the height above which every texture scrolls round the long axis. hum: lit textures pulse
#           twice as fast
#   use     the use animation of an item channelled by holding use
FIRST = [('z', -20), ('y', -65)]
THIRD = [('z', 10), ('y', -90)]
MOTIONS = {
    'drill': dict(swing=('none', 0),
                  first=dict(turn=[('x', -82), ('y', 16)], at=(-1.0, 1.5, -4.0), size=0.85),
                  third=dict(turn=[('y', -90), ('x', 4)]),
                  active=dict(on='attack', move1=(0, 0, -2.5), move3=(0, 1.5, 0), spin=0.6)),
    'emitter': dict(swing=('stab', 6), use='bow',
                    first=dict(turn=[('x', -82), ('y', 16)], at=(-1.0, 1.5, -4.0), size=0.9),
                    third=dict(turn=[('y', -90), ('x', 4)]),
                    active=dict(on='use', move1=(0, 0, 1.0), hum=True, third=dict(turn=[('y', -90), ('x', -90)]))),
    'hammer': dict(swing=('whack', 14),
                   first=dict(turn=[('y', -70), ('z', 16)], at=(0.0, 2.0, -8.0)),
                   # Past 90 the head hangs behind the shoulder and the weapon reads as held backwards. This leans it forward.
                   third=dict(turn=[('y', -90), ('x', 55)], slide=0.05, size=0.9)),
    'polearm': dict(swing=('stab', 12),
                    first=dict(turn=[('y', -60), ('x', -80), ('y', 12)], at=(-1.0, 3.0, -2.0), slide=0.1),
                    third=dict(turn=[('y', -90), ('x', -6)], slide=0.3)),
    'scythe': dict(swing=('whack', 10),
                   first=dict(turn=[('y', -75), ('z', 25), ('x', 5)], at=(-1.0, 0.0, -3.0), size=1.1),
                   third=dict(turn=[('y', -90), ('x', 80)], slide=0.3)),
    'staff': dict(swing=('stab', 8),
                  first=dict(turn=[('z', 10), ('y', -60)], at=(-3.0, -1.0, -4.0)),
                  third=dict(turn=[('y', -90), ('x', 80)], slide=0.3)),
    'greatsword': dict(swing=('whack', 10),
                       first=dict(turn=[('y', -70), ('z', 14), ('x', -8)], at=(-1.0, 0.5, -1.5), size=1.15),
                       # Blade forward and up, in front of the wielder. Over the shoulder (past 90) it reads as held backwards.
                       third=dict(turn=[('y', -90), ('x', 35)], slide=0.2)),
    'dagger': dict(swing=('stab', 5),
                   first=dict(turn=[('y', -75), ('x', -50)], at=(EYE[0], EYE[1] - 0.5, -2.0))),
    'rapier': dict(swing=('whack', 8),
                   first=dict(turn=[('y', -68), ('z', -14)], at=(0.2, 0.2, -1.5), size=1.12)),
    'axe': dict(swing=('whack', 9)),
    # Level and pointed at the crosshair, bow end forward. The client poses the arms itself: the base item is a crossbow.
    'crossbow': dict(swing=('whack', 6),
                     first=dict(turn=[('x', -82), ('y', 16)], at=(-1.0, 1.5, -4.0), size=0.9),
                     third=dict(turn=[('y', -90), ('x', 4)])),
    # The client slides a loaded crossbow toward the middle of the view. This hold starts further right, so it stays in sight.
    'crossbow_loaded': dict(swing=('whack', 6),
                            first=dict(turn=[('x', -82), ('y', 16)], at=(6.0, 1.5, -4.0), size=0.9),
                            # Loaded, both arms come up level, so it lies along them.
                            third=dict(turn=[('y', -90), ('x', -90)])),
}

# What a use animation does to the item in first person for the right hand, before its display transform: the turn and
# the move in blocks. Read from the 26.3 client. Only the bow draw is used by a motion; its shake and stretch are left out.
_BOW_TURN = rot('x', -13.935) @ rot('y', 35.3) @ rot('z', -9.785)
USE_POSES = {
    'bow': (_BOW_TURN @ rot('y', -45), np.array([-0.2785682, 0.18344387, 0.15731531]) + _BOW_TURN @ np.array([0, 0, 0.04])),
}

# Which motion a held model gets: a name here, then its archetype and style, then a word in its name.
MOTION_OF = {
    'hpebm_mk1': 'emitter', 'hpebm_mk2': 'emitter', 'hpebm_mk3': 'emitter', 'hpebm_mk4': 'emitter', 'hpebm_mk5': 'emitter',
    'ultra_overclocked_hpebm': 'emitter', 'core_lance': 'emitter', 'spindle_rail': 'emitter',
    'rejection_stamp': 'hammer', 'n_14_mh': 'hammer', 'stand_in_bear': 'hammer', 'ridgebreaker': 'axe', 'reclaim_axe': 'axe',
    'ring_cleaver': 'axe', 'shieldwall_axe': 'axe', 'n_40_sb': 'polearm', 'n_22_ns': 'scythe', 'n_51_lh': 'scythe',
    'harveys_stick': 'staff', 'n_31_mn': 'staff', 'twin_aperture': 'staff', 'return_coil': 'staff', 'examination_lamp': 'staff',
    'standing_order': 'staff', 'sovereign_edge': 'greatsword', 'signing_pen': 'rapier', 'letter_opener': 'dagger',
    'unpicking_shears': 'dagger', 'n_17_td': 'dagger',
}
ARCHETYPE_MOTION = {
    ('battleaxe', 'hammer'): 'hammer', ('battleaxe', None): 'axe', ('hoe', 'scythe'): 'scythe', ('staff', None): 'staff',
    ('dagger', None): 'dagger', ('sword', 'rapier'): 'rapier',
}
NAME_MOTION = (
    ('drill', 'drill'), ('auger', 'drill'), ('lancet', 'dagger'), ('gavel', 'hammer'), ('hammer', 'hammer'), ('maul', 'hammer'),
    ('mallet', 'hammer'), ('club', 'hammer'), ('mace', 'hammer'), ('glaive', 'polearm'), ('halberd', 'polearm'),
    ('spear', 'polearm'), ('pike', 'polearm'), ('lance', 'polearm'), ('trident', 'polearm'), ('scythe', 'scythe'),
    ('greatsword', 'greatsword'), ('staff', 'staff'), ('scepter', 'staff'), ('wand', 'staff'), ('dagger', 'dagger'),
    ('knife', 'dagger'), ('shiv', 'dagger'), ('dirk', 'dagger'),
)
HELD = os.path.join(OUT, 'held')
MOTIONS_FILE = os.path.join(os.path.dirname(OUT), '..', 'held_motions.json')
SPIN_FRAMES = 8


def motion_for(name):
    """The motion of a registered spec: motion= on the spec wins over the guess from its name and archetype."""
    kind, options, spec = REGISTRY[name]
    return options.get('motion') or motion_of(name, spec) if kind == 'held' else None


def motion_of(name, spec=None):
    """The motion of a held model, or None for the plain hold and swing."""
    if name in MOTION_OF:
        return MOTION_OF[name]
    if spec is not None and '.<locals>.' in spec.__qualname__:
        import inspect
        archetype = spec.__qualname__.split('.')[0]
        style = inspect.getclosurevars(spec).nonlocals.get('style')
        for key in ((archetype, style), (archetype, None)):
            if key in ARCHETYPE_MOTION:
                return ARCHETYPE_MOTION[key]
    for word, motion in NAME_MOTION:
        if word in name:
            return motion
    return None


def _face_uv(w, h, origin=None):
    """UVs for a face of w by h units: one unit is one unit of the 16 wide material, the same on both axes, so texels stay square.
    A face bigger than the material shrinks the whole mapping evenly. The top left starts at the material's bevel; a sliver
    starts in the middle so it never shows only the dark rim."""
    k = min(1.0, 16.0 / max(w, h, 1e-6))
    du, dv = w * k, h * k
    if origin:
        u0, v0 = origin
    else:
        u0 = 0.0 if du >= 2.4 else (16 - du) / 2
        v0 = 0.0 if dv >= 2.4 else (16 - dv) / 2
    u0, v0 = min(u0, 16 - du), min(v0, 16 - dv)
    return u0, v0, u0 + du, v0 + dv


def arcpts(cx, cy, r, a0, a1, count=6):
    """Points along a circle, for ribbon: a scimitar is a few of these through ribbon(...)."""
    return [(cx + r * math.cos(math.radians(a0 + (a1 - a0) * i / (count - 1))), cy + r * math.sin(math.radians(a0 + (a1 - a0) * i / (count - 1))))
            for i in range(count)]


def _spline(points, samples):
    """Catmull-Rom through the points, with the given number of samples between each pair."""
    p = [points[0]] + list(points) + [points[-1]]
    out = [tuple(points[0])]
    for i in range(1, len(p) - 2):
        for k in range(1, samples + 1):
            t = k / samples
            out.append(tuple(0.5 * (2 * p[i][j] + (-p[i - 1][j] + p[i + 1][j]) * t + (2 * p[i - 1][j] - 5 * p[i][j] + 4 * p[i + 1][j] - p[i + 2][j]) * t * t
                                    + (-p[i - 1][j] + 3 * p[i][j] - 3 * p[i + 1][j] + p[i + 2][j]) * t ** 3) for j in range(2)))
    return out


class Model:
    def __init__(self, name, kind, options):
        self.name = name
        self.kind = kind
        self.options = options
        self.textures = []
        self.elements = []

    # Boxes

    def mirror_x(self):
        """Flips the model across its middle, left for right. Axes and hoes are built with the head on +X; vanilla holds them
        with the head on -X, blade towards the crosshair, so their helpers flip them once built."""
        for element in self.elements:
            lo, hi = element['from'], element['to']
            lo[0], hi[0] = 16 - hi[0], 16 - lo[0]
            if element['turn']:
                axis, angle, origin = element['turn']
                origin = [16 - origin[0]] + list(origin[1:])
                element['turn'] = (axis, angle if axis == 'x' else -angle, origin)
        return self

    def box(self, x0, y0, z0, x1, y1, z1, tex, turn=None, glow=False, uv=None):
        """A box from one corner to the other. turn is (axis, degrees, origin); glow makes it shine in the dark."""
        lo = [min(x0, x1), min(y0, y1), min(z0, z1)]
        hi = [max(x0, x1), max(y0, y1), max(z0, z1)]
        if tex not in self.textures:
            self.textures.append(tex)
        self.elements.append({'from': lo, 'to': hi, 'tex': tex, 'turn': turn, 'glow': glow, 'uv': uv})
        return self

    def slab(self, x0, y0, x1, y1, depth, tex, zc=8.0, **more):
        """A box given by its outline in the flat of the item and its thickness."""
        return self.box(x0, y0, zc - depth / 2, x1, y1, zc + depth / 2, tex, **more)

    def rod(self, cx, y0, y1, width, tex, depth=None, zc=8.0, **more):
        """An upright square bar centred on cx."""
        depth = width if depth is None else depth
        return self.box(cx - width / 2, y0, zc - depth / 2, cx + width / 2, y1, zc + depth / 2, tex, **more)

    def gem(self, cx, cy, size, depth, tex, zc=8.0, axis='z', **more):
        """A square stood on its corner."""
        half = size / 2
        return self.box(cx - half, cy - half, zc - depth / 2, cx + half, cy + half, zc + depth / 2, tex, turn=(axis, 45, (cx, cy, zc)), **more)

    def bar(self, x0, y0, x1, y1, width, depth, tex, zc=8.0, over=0.0, **more):
        """A beam from one point to another in the flat of the item, turned about Z to lie along them."""
        length = math.hypot(x1 - x0, y1 - y0) + over * 2
        angle = math.degrees(math.atan2(y1 - y0, x1 - x0))
        while angle > 90:
            angle -= 180
        while angle <= -90:
            angle += 180
        cx, cy = (x0 + x1) / 2, (y0 + y1) / 2
        if -45 <= angle <= 45:
            sx, sy = length / 2, width / 2
        else:
            sx, sy = width / 2, length / 2
            angle = angle - 90 if angle > 0 else angle + 90
        turn = ('z', round(angle, 3), (cx, cy, zc)) if abs(angle) > 0.01 else None
        return self.box(cx - sx, cy - sy, zc - depth / 2, cx + sx, cy + sy, zc + depth / 2, tex, turn=turn, **more)

    def path(self, points, width, depth, tex, zc=8.0, taper=1.0, **more):
        """Beams joined end to end. taper is the width of the last beam as a share of the first."""
        steps = len(points) - 1
        for i in range(steps):
            share = 1 - (1 - taper) * (i / max(1, steps - 1))
            (x0, y0), (x1, y1) = points[i], points[i + 1]
            self.bar(x0, y0, x1, y1, width * share, depth * (0.6 + 0.4 * share), tex, zc=zc, over=width * share * 0.3, **more)
        return self

    def lean(self, y0, z0, y1, z1, x0, x1, width, tex, **more):
        """A beam in the upright plane that runs front to back, turned about X."""
        length = math.hypot(z1 - z0, y1 - y0)
        angle = math.degrees(math.atan2(z1 - z0, y1 - y0))
        cy, cz = (y0 + y1) / 2, (z0 + z1) / 2
        return self.box(x0, cy - length / 2, cz - width / 2, x1, cy + length / 2, cz + width / 2, tex,
                        turn=('x', round(angle, 3), ((x0 + x1) / 2, cy, cz)), **more)

    def blade(self, y0, y1, w0, w1, depth, tex, steps=5, cx=8.0, edge=None, fuller=None, zc=8.0, lean=0.0):
        """A blade that narrows from w0 at y0 to w1 at y1, in steps. lean pushes the tip sideways."""
        height = (y1 - y0) / steps
        for i in range(steps):
            width = w0 + (w1 - w0) * (i / max(1, steps - 1))
            shift = lean * (i / max(1, steps - 1))
            a, b = y0 + i * height, y0 + (i + 1) * height + 0.01
            self.slab(cx + shift - width / 2, a, cx + shift + width / 2, b, depth, tex, zc=zc)
            if edge:
                self.slab(cx + shift + width / 2 - 0.25, a, cx + shift + width / 2 + 0.3, b, depth * 0.55, edge, zc=zc)
                self.slab(cx + shift - width / 2 - 0.3, a, cx + shift - width / 2 + 0.25, b, depth * 0.55, edge, zc=zc)
            if fuller and width > 1.6:
                self.slab(cx + shift - width * 0.16, a, cx + shift + width * 0.16, b, depth + 0.3, fuller[0], zc=zc, glow=fuller[1])
        return self

    # Richer shapes. Element rotation in 26.3 takes any angle about one axis, so these turn boxes freely.

    def rbox(self, cx, cy, cz, sx, sy, sz, tex, axis='z', angle=0.0, **more):
        """A box by its centre and full sizes, turned about its own centre."""
        turn = (axis, round(angle, 3), (cx, cy, cz)) if abs(angle) > 0.01 else None
        return self.box(cx - sx / 2, cy - sy / 2, cz - sz / 2, cx + sx / 2, cy + sy / 2, cz + sz / 2, tex, turn=turn, **more)

    def beam(self, p0, p1, width, depth, tex, plane='xy', over=0.0, **more):
        """A beam between two points (x, y, z) lying in a plane: xy (face on, depth along z), xz (flat, depth is the height) or yz."""
        (x0, y0, z0), (x1, y1, z1) = p0, p1
        cx, cy, cz = (x0 + x1) / 2, (y0 + y1) / 2, (z0 + z1) / 2
        if plane == 'xy':
            return self.bar(x0, y0, x1, y1, width, depth, tex, zc=cz, over=over, **more)
        if plane == 'xz':
            length = math.hypot(x1 - x0, z1 - z0) + over * 2
            return self.rbox(cx, cy, cz, length, depth, width, tex, 'y', -math.degrees(math.atan2(z1 - z0, x1 - x0)), **more)
        length = math.hypot(y1 - y0, z1 - z0) + over * 2
        return self.rbox(cx, cy, cz, depth, length, width, tex, 'x', math.degrees(math.atan2(z1 - z0, y1 - y0)), **more)

    def arc(self, cx, cy, r, a0, a1, width, depth, tex, segs=None, zc=8.0, plane='xy', taper=1.0, **more):
        """A band along an arc of radius r from angle a0 to a1 (degrees, 0 is +x, 90 is +y, or +z in the xz and yz planes).
        width is the radial thickness, depth the thickness across the plane. taper is the width at the end as a share of the start."""
        segs = segs or max(3, int(abs(a1 - a0) / 360 * 4 * max(3, r)))
        pts = []
        for i in range(segs + 1):
            a = math.radians(a0 + (a1 - a0) * i / segs)
            c, s = r * math.cos(a), r * math.sin(a)
            pts.append((cx + c, cy + s, zc) if plane == 'xy' else (cx + c, cy, zc + s) if plane == 'xz' else (cx, cy + c, zc + s))
        for i in range(segs):
            w = width * (1 - (1 - taper) * (i + 0.5) / segs)
            self.beam(pts[i], pts[i + 1], w, depth, tex, plane, over=w * 0.25, **more)
        return self

    def ring(self, cx, cy, r, width, depth, tex, segs=12, zc=8.0, plane='xy', **more):
        """A closed band. plane xy faces the viewer, xz lies flat (a halo or a crossguard disc), yz faces sideways."""
        return self.arc(cx, cy, r, 0, 360, width, depth, tex, segs, zc, plane, **more)

    def spike(self, x0, y0, x1, y1, width, tex, depth=None, steps=4, zc=8.0, **more):
        """A tapering point in the flat of the item: base at (x0, y0) with the given width, tip at (x1, y1)."""
        depth = width if depth is None else depth
        for i in range(steps):
            t0, t1 = i / steps, (i + 1) / steps
            share = 1 - 0.93 * (i + 0.5) / steps
            self.bar(x0 + (x1 - x0) * t0, y0 + (y1 - y0) * t0, x0 + (x1 - x0) * t1, y0 + (y1 - y0) * t1,
                     width * share, depth * (0.45 + 0.55 * share), tex, zc=zc, over=0.12, **more)
        return self

    def cone(self, cx, y0, y1, r0, r1, tex, zc=8.0, steps=5, facets=8, lean=0.0, **more):
        """An upright round-ish taper from half width r0 at y0 to r1 at y1 (r1 may be bigger). facets 8 stacks two squares turned
        45 degrees; 4 or a lean (degrees about z, pivoting on the base) keeps plain squares."""
        h = (y1 - y0) / steps
        pivot = (cx, y0, zc)
        for i in range(steps):
            r = r0 + (r1 - r0) * (i + 0.5) / max(1, steps)
            a, b = y0 + i * h, y0 + (i + 1) * h + 0.02
            turn = ('z', lean, pivot) if abs(lean) > 0.01 else None
            self.box(cx - r, a, zc - r, cx + r, b, zc + r, tex, turn=turn, **more)
            if facets >= 8 and turn is None:
                self.box(cx - r, a, zc - r, cx + r, b, zc + r, tex, turn=('y', 45, (cx, (a + b) / 2, zc)), **more)
        return self

    def crystal(self, cx, y0, y1, r, tex, zc=8.0, tip=0.3, lean=0.0, facets=8, **more):
        """A pointed crystal: a faceted body between two cones. tip is the share of the height each point takes."""
        h = y1 - y0
        lo, hi = y0 + h * tip * 0.7, y1 - h * tip
        self.cone(cx, y0, lo, r * 0.18, r, tex, zc, steps=3, facets=facets, lean=lean, **more)
        self.cone(cx, lo, hi, r, r, tex, zc, steps=1, facets=facets, lean=lean, **more)
        self.cone(cx, hi, y1, r, r * 0.12, tex, zc, steps=4, facets=facets, lean=lean, **more)
        return self

    def chain(self, points, tex, link=2.6, thick=0.7, zc=8.0, hollow=True, **more):
        """Links along a path of (x, y) points, turned to follow it. Every second link is seen edge on."""
        length = [0.0]
        for a, b in zip(points, points[1:]):
            length.append(length[-1] + math.hypot(b[0] - a[0], b[1] - a[1]))
        pitch = link * 0.78
        for i in range(int((length[-1] - link * 0.4) / pitch) + 1):
            d = link / 2 + i * pitch
            k = max(j for j in range(len(points) - 1) if length[j] <= d + 1e-9)
            (x0, y0), (x1, y1) = points[k], points[k + 1]
            t = (d - length[k]) / max(1e-9, length[k + 1] - length[k])
            x, y = x0 + (x1 - x0) * min(1, t), y0 + (y1 - y0) * min(1, t)
            angle = math.degrees(math.atan2(y1 - y0, x1 - x0))
            if i % 2 or not hollow:
                self.rbox(x, y, zc, link, thick * 1.1, link * 0.55, tex, 'z', angle, **more)
                continue
            w = link * 0.5
            for off in (-w / 2, w / 2):                    # the two rails, turned about the link centre
                self.box(x - link / 2, y + off - thick / 2, zc - thick / 2, x + link / 2, y + off + thick / 2, zc + thick / 2, tex,
                         turn=('z', round(angle, 3), (x, y, zc)), **more)
            for off in (-link / 2 + thick / 2, link / 2 - thick / 2):
                self.box(x + off - thick / 2, y - w / 2, zc - thick / 2, x + off + thick / 2, y + w / 2, zc + thick / 2, tex,
                         turn=('z', round(angle, 3), (x, y, zc)), **more)
        return self

    def teeth(self, x0, y0, x1, y1, count, height, tex, side=1, depth=1.2, lean=0.0, zc=8.0, **more):
        """A row of points along a line, standing off one side of it (side 1 is the left of x0 to x1). lean sweeps the tips along the line."""
        length = math.hypot(x1 - x0, y1 - y0)
        ux, uy = (x1 - x0) / length, (y1 - y0) / length
        nx, ny = -uy * side, ux * side
        base = length / count
        for k in range(count):
            t = (k + 0.5) / count
            bx, by = x0 + (x1 - x0) * t, y0 + (y1 - y0) * t
            tx, ty = bx + nx * height + ux * lean * height, by + ny * height + uy * lean * height
            self.spike(bx, by, tx, ty, base * 0.95, tex, depth, 4, zc, **more)
        return self

    def fin(self, x0, y0, x1, y1, height, tex, depth=1.0, sweep=0.7, steps=7, side=1, zc=8.0, **more):
        """A swept fin or sail on the line from (x0, y0) to (x1, y1): tallest near the start, tips raked toward the end."""
        length = math.hypot(x1 - x0, y1 - y0)
        ux, uy = (x1 - x0) / length, (y1 - y0) / length
        nx, ny = -uy * side, ux * side
        for i in range(steps):
            t = (i + 0.5) / steps
            h = height * (1 - t ** 1.7) + 0.4
            bx, by = x0 + (x1 - x0) * t, y0 + (y1 - y0) * t
            self.bar(bx, by, bx + nx * h + ux * sweep * h, by + ny * h + uy * sweep * h, length / steps * 1.2, depth * (1 - 0.5 * t), tex, zc=zc, **more)
        return self

    def ribbon(self, points, w0, w1, depth, tex, edge=None, edge_width=0.5, samples=3, zc=8.0, **more):
        """A curved blade or horn: a smooth curve through points (x, y), width tapering from w0 to w1, built from many
        thin turned boxes. edge names a second material for a thin lit strip down the outer side."""
        pts = _spline(points, samples)
        count = len(pts) - 1
        for i in range(count):
            t = (i + 0.5) / count
            w = w0 + (w1 - w0) * t
            (x0, y0), (x1, y1) = pts[i], pts[i + 1]
            self.bar(x0, y0, x1, y1, w, depth * (1 - 0.35 * t), tex, zc=zc, over=0.18 + w * 0.06, **more)
            if edge:
                ux, uy = x1 - x0, y1 - y0
                length = math.hypot(ux, uy) or 1.0
                nx, ny = -uy / length, ux / length
                o = (w - edge_width) / 2
                self.bar(x0 + nx * o, y0 + ny * o, x1 + nx * o, y1 + ny * o, edge_width, depth * 0.7 * (1 - 0.35 * t), edge, zc=zc, over=0.18)
        return self

    def both(self, build):
        """Runs build(side) for the left (-1) and the right (+1) half. mirror() helps place things."""
        build(-1)
        build(1)
        return self

    # Output

    def points(self):
        every = []
        for element in self.elements:
            lo, hi = element['from'], element['to']
            corners = np.array([[x, y, z] for x in (lo[0], hi[0]) for y in (lo[1], hi[1]) for z in (lo[2], hi[2])], dtype=float)
            if element['turn']:
                axis, angle, origin = element['turn']
                origin = np.array(origin, dtype=float)
                corners = (rot(axis, angle) @ (corners - origin).T).T + origin
            every.append(corners)
        return np.concatenate(every)

    def _fit(self, rotation, extent):
        """Scale and shift that centre the turned model in a square of half width extent."""
        turned = (display_matrix(rotation) @ (self.points() - 8.0).T).T
        lo, hi = turned.min(axis=0), turned.max(axis=0)
        scale = extent * 2 / max(hi[0] - lo[0], hi[1] - lo[1])
        middle = (lo + hi) / 2
        return scale, [-middle[0] * scale, -middle[1] * scale, 0.0]

    def motion(self):
        return MOTIONS.get(self.options.get('motion')) if self.kind == 'held' else None

    def display(self, active=False):
        """The display transforms. With active, the held ones are moved the way the motion's active model is."""
        entries = {}

        def put(key, rotation, translation, scale):
            entries[key] = {'rotation': [round(float(v), 3) for v in rotation], 'translation': [round(float(v), 3) for v in translation],
                            'scale': [round(float(scale), 3)] * 3}

        if self.kind in ('held', 'bow'):
            tilt, eye_tilt = (0, -8) if self.kind == 'bow' else (10, -20)
            points = self.points()
            height = points[:, 1].max() - points[:, 1].min()
            scale = self.options.get('scale') or max(0.7, min(1.0, 30.5 / height))
            eye_scale = self.options.get('eye_scale') or max(0.55, 0.72 * scale ** 1.1)
            gx, gy = self.options.get('grip', (8.0, 3.0))
            motion = self.motion() or {}
            moves = motion.get('active', {}) if active else {}
            holds = (('thirdperson_', (0, -90, tilt), (HAND[0], HAND[1], 0.5), scale, moves.get('third') or motion.get('third'), moves.get('move3')),
                     ('firstperson_', (0, -65, eye_tilt), (EYE[0] + 0.5, EYE[1] + 0.8, -1.5), eye_scale, moves.get('first') or motion.get('first'), moves.get('move1')))

            def gripped(rotation, target, size, grip):
                # The grip is turned with the model, so the shift that brings it back to the hand is taken after the turn, on
                # all three axes. A grip off the middle of the model (a bow's stave) would otherwise end up beside the hand.
                g = display_matrix(rotation) @ np.array([grip[0] - 8.0, grip[1] - 8.0, 0.0])
                return (target[0] - size * g[0], target[1] - size * g[1], target[2] - size * g[2])

            def left(rotation):
                # The client negates the Y and Z turns and the X shift of a left hand transform. What is written here comes out as
                # the mirror image of the right hand: the same shift, and the turn that sends the flat of the item the other way.
                a, b, c = euler(np.diag([-1.0, 1.0, 1.0]) @ display_matrix(rotation) @ np.diag([1.0, 1.0, -1.0]))
                return a, -b, -c

            for side in ('right', 'left'):
                for key, (a, b, c), target, size, hold, move in holds:
                    grip = (gx, gy)
                    if hold:
                        a, b, c = euler(turned(hold['turn']))
                        target = hold.get('at') or target
                        size *= hold.get('size', 1.0)
                        grip = (gx, gy + hold.get('slide', 0.0) * height)
                    if move:
                        target = (target[0] + move[0], target[1] + move[1], target[2] + move[2])
                    pose = USE_POSES.get(motion.get('use')) if active and key == 'firstperson_' and moves.get('on') == 'use' else None
                    if pose:
                        # The client turns and moves the item for its use animation before the display transform. Undo
                        # that for the right hand and mirror the result for the left, so the hold is the same as when not in use.
                        turn_matrix, shift = pose
                        right = gripped((a, b, c), target, size, grip)
                        a, b, c = euler(turn_matrix.T @ display_matrix((a, b, c)))
                        right = turn_matrix.T @ (np.array(right) - 16 * np.array(shift))
                        put(key + side + 'hand', (a, b, c) if side == 'right' else left((a, b, c)), right, size)
                        continue
                    put(key + side + 'hand', (a, b, c) if side == 'right' else left((a, b, c)), gripped((a, b, c), target, size, grip), size)
            gui = self.options.get('gui', (10, -25, -45))
            scale, shift = self._fit(gui, SLOT)
            put('gui', gui, shift, scale)
            frame_scale, shift = self._fit((0, 180, -45), FRAME)
            put('ground', (0, 0, -45), (0, 2, 0), frame_scale / 1.4)
            put('fixed', (0, 180, -45), shift, frame_scale)
        else:
            hand = self.options.get('hand', 0.4)
            put('thirdperson_righthand', (75, 45, 0), (0, 2.5, 0), hand)
            put('thirdperson_lefthand', (75, 315, 0), (0, 2.5, 0), hand)
            put('firstperson_righthand', (0, 45, 0), (0, 2, -6) if self.kind == 'helmet' else (0, 1, -1), hand - 0.05)
            put('firstperson_lefthand', (0, 315, 0), (0, 2, -6) if self.kind == 'helmet' else (0, 1, -1), hand - 0.05)
            gui = self.options.get('gui', (30, 225, 0))
            scale, shift = self._fit(gui, SLOT)
            put('gui', gui, shift, scale)
            put('ground', (0, 0, 0), (0, 3, 0), hand)
            frame_scale, shift = self._fit((0, 180, 0), FRAME)
            put('fixed', (0, 180, 0), shift, min(frame_scale, 1.0))
            if self.kind in ('helmet', 'worn'):
                put('head', (0, 0, 0), (0, 0, 0), 1.0)
        return entries

    def spinning(self):
        """The boxes whose textures scroll in the active model: all above the motion's spin line except lit ones."""
        spin = (self.motion() or {}).get('active', {}).get('spin')
        if spin is None:
            return set()
        ys = self.points()[:, 1]
        line = ys.min() + spin * (ys.max() - ys.min())
        return {i for i, e in enumerate(self.elements) if e['from'][1] >= line and not e['glow'] and not skin(e['tex']).startswith('energy_')}

    def slots(self):
        """Texture slots by material, and the separate slots the spinning boxes use so the active model can swap only them."""
        slots, spun = {}, {}
        for tex in self.textures:
            slots.setdefault(skin(tex), 't' + str(len(slots)))
        for i in sorted(self.spinning()):
            spun.setdefault(skin(self.elements[i]['tex']), 's' + str(len(spun)))
        return slots, spun

    def active(self, parent):
        """The child model shown while the motion's button is held, or None when the motion has none."""
        active = (self.motion() or {}).get('active')
        if not active:
            return None
        slots, spun = self.slots()
        textures = {slot: spin_texture(material) for material, slot in spun.items()}
        if active.get('hum'):
            textures.update({slot: hum_texture(material) for material, slot in slots.items() if material.startswith('energy_')})
        return held_child(parent, self.display(True), textures)

    def json(self):
        import json
        slots, spun = self.slots()
        spinning = self.spinning()
        lines = ['{', '\t"textures": {']
        for name, slot in list(slots.items()) + list(spun.items()):
            lines.append('\t\t"%s": "civilcraft:item/mat/%s",' % (slot, name))
        lines.append('\t\t"particle": "civilcraft:item/mat/%s"' % next(iter(slots)))
        lines.append('\t},')
        lines.append('\t"elements": [')
        rows = []
        for index, element in enumerate(self.elements):
            lo = [round(v, 3) for v in element['from']]
            hi = [round(v, 3) for v in element['to']]
            for v in lo + hi:
                if v < -16 or v > 32:
                    raise ValueError(self.name + ': a box leaves the -16..32 range')
            dx, dy, dz = hi[0] - lo[0], hi[1] - lo[1], hi[2] - lo[2]
            sizes = {'north': (dx, dy), 'south': (dx, dy), 'east': (dz, dy), 'west': (dz, dy), 'up': (dx, dz), 'down': (dx, dz)}
            slot = '#' + (spun if index in spinning else slots)[skin(element['tex'])]
            faces = {}
            for face, (w, h) in sizes.items():
                faces[face] = {'uv': [round(v, 3) for v in _face_uv(w, h, element['uv'])], 'texture': slot}
            row = {'from': lo, 'to': hi}
            if element['turn']:
                axis, angle, origin = element['turn']
                row['rotation'] = {'origin': [round(v, 3) for v in origin], 'axis': axis, 'angle': round(angle, 3)}
            if element['glow']:
                row['light_emission'] = 15
            row['faces'] = faces
            rows.append('\t\t' + json.dumps(row))
        lines.append(',\n'.join(rows))
        lines.append('\t],')
        lines.append('\t"display": ' + json.dumps(self.display(), indent='\t').replace('\n', '\n\t'))
        lines.append('}')
        return '\n'.join(lines) + '\n'


def held_child(parent, display, textures=None):
    """A model that is its parent with other held transforms and, if given, some texture slots swapped."""
    child = {'parent': parent}
    if textures:
        child['textures'] = textures
    child['display'] = {key: value for key, value in display.items() if 'person' in key}
    return child


# Animated textures this run makes, by (folder under textures, name): the frames stacked and the ticks per frame.
ANIMATED = {}
TEXTURES = os.path.join(os.path.dirname(OUT), '..', 'textures')


def spin_texture(material):
    """A copy of the material that scrolls sideways a full turn every SPIN_FRAMES ticks, so a box seems to turn on its long axis."""
    import mats
    tile = mats.render(material)
    size = tile.shape[1]
    frames = [np.roll(tile, size * i // SPIN_FRAMES, axis=1) for i in range(SPIN_FRAMES)]
    ANIMATED[('item/mat', material + '_spin')] = (np.concatenate(frames, axis=0), 1)
    return 'civilcraft:item/mat/' + material + '_spin'


def hum_texture(material, folder='item/mat'):
    """A lit material running at twice its speed. A model on the block atlas (one with vanilla block textures) needs it
    under block/, since the client will not mix atlases in one model."""
    import mats
    ANIMATED[(folder, material + '_hum')] = (np.concatenate([mats.render(material, t) for t in range(mats.FRAMES)], axis=0), 1)
    return 'civilcraft:' + folder + '/' + material + '_hum'


def hand_made_model(name, motion):
    """A hand-made model's boxes and grip as a Model, enough to work out its display, and its JSON."""
    import json
    with open(os.path.join(OUT, name + '.json'), encoding='utf-8') as f:
        data = json.load(f)
    # These were laid out with the plain third person turn, so the grip height comes back out of that transform.
    third = data['display']['thirdperson_righthand']
    g = display_matrix(third['rotation']).T @ ((np.array([HAND[0], HAND[1], 0.5]) - np.array(third['translation'])) / third['scale'][0])
    result = Model(name, 'held', {'grip': (8.0, float(g[1]) + 8.0), 'motion': motion})
    for element in data['elements']:
        turn = element.get('rotation')
        result.elements.append({'from': element['from'], 'to': element['to'], 'glow': False, 'tex': None, 'uv': None,
                                'turn': (turn['axis'], turn['angle'], turn['origin']) if turn and 'axis' in turn else None})
    return result, data


def hand_made_held(name, motion):
    """A hand-made model's motion as child models: its hold (None if the motion keeps the plain one) and its active model."""
    result, data = hand_made_model(name, motion)
    row = MOTIONS[motion]
    hold = held_child('civilcraft:item/' + name, result.display()) if row.get('first') or row.get('third') else None
    active = row.get('active')
    if not active:
        return hold, None
    textures = {}
    if active.get('hum'):
        for slot, path in data['textures'].items():
            material = skin(path.split('/')[-1])
            if slot != 'particle' and material.startswith('energy_'):
                textures[slot] = hum_texture(material, 'block' if path.startswith('minecraft:block/') else 'item/mat')
    parent = 'civilcraft:item/' + ('held/' + name if hold else name)
    return hold, held_child(parent, result.display(True), textures)


def motion_entry(name, motion, hand_made):
    """What the server needs to know about a model's motion: the swing, the models and the button."""
    row = MOTIONS[motion]
    held = hand_made and (row.get('first') or row.get('third'))
    entry = {'motion': motion, 'swing': row['swing'][0], 'ticks': row['swing'][1], 'idle': 'civilcraft:item/' + ('held/' + name if held else name)}
    if row.get('active'):
        entry['active'] = 'civilcraft:item/held/' + name + '_active'
        entry['on'] = row['active']['on']
    if row.get('use'):
        entry['use'] = row['use']
    return entry


def write_motions(built, only=None):
    """Writes the child models under held/, the animated textures they use and held_motions.json for the server.
    built is the generated models of this run. Stale files only go on a run without only, which builds them all."""
    import json
    from PIL import Image
    import mats
    os.makedirs(HELD, exist_ok=True)
    written = set()

    def save(name, data):
        written.add(name + '.json')
        with open(os.path.join(HELD, name + '.json'), 'w', encoding='utf-8', newline='\n') as f:
            json.dump(data, f, indent='\t')
            f.write('\n')

    for result in built:
        active = result.active('civilcraft:item/' + result.name)
        if active:
            save(result.name + '_active', active)
    for name in sorted(HAND_MADE):
        motion = motion_of(name)
        if motion and (not only or only in name):
            hold, active = hand_made_held(name, motion)
            if hold:
                save(name, hold)
            if active:
                save(name + '_active', active)
    for (folder, name), (strip, frametime) in ANIMATED.items():
        os.makedirs(os.path.join(TEXTURES, folder), exist_ok=True)
        path = os.path.join(TEXTURES, folder, name + '.png')
        Image.fromarray(strip.astype(np.uint8), 'RGBA').save(path)
        with open(path + '.mcmeta', 'w', encoding='utf-8', newline='\n') as f:
            json.dump({'animation': {'frametime': frametime, 'interpolate': True}}, f)
            f.write('\n')
    if only:
        return len(written)
    for stale in set(os.listdir(HELD)) - written:
        os.remove(os.path.join(HELD, stale))
    for folder in ('item/mat', 'block'):
        if os.path.isdir(os.path.join(TEXTURES, folder)):
            for stale in os.listdir(os.path.join(TEXTURES, folder)):
                name = stale.split('.')[0]
                if name.endswith(('_spin', '_hum')) and (folder, name) not in ANIMATED:
                    os.remove(os.path.join(TEXTURES, folder, stale))
    entries = {}
    for name in sorted(REGISTRY):
        if motion_for(name):
            entries[name] = motion_entry(name, motion_for(name), False)
    for name in sorted(HAND_MADE):
        if motion_of(name):
            entries[name] = motion_entry(name, motion_of(name), True)
    with open(MOTIONS_FILE, 'w', encoding='utf-8', newline='\n') as f:
        json.dump(entries, f, indent='\t', sort_keys=True)
        f.write('\n')
    return len(entries)


def haft(m, y0, y1, width, tex, wrap=None, wraps=(), cap=None, bands=(), band=None, cx=8.0):
    """A shaft with an optional grip wrap (pairs of y), metal bands and an end cap."""
    m.rod(cx, y0, y1, width, tex)
    for a, b in wraps:
        m.rod(cx, a, b, width + 0.5, wrap)
    for y in bands:
        m.rod(cx, y, y + 0.9, width + 0.7, band)
    if cap:
        m.rod(cx, y0 - 1.3, y0 + 0.2, width + 0.9, cap)


# Armour icons. The four pieces of a set are cut from one pattern, so a set only names its blocks and a few choices.

ICON_VIEW = (22, 203, 0)


def _helmet(m, p):
    main, trim, dark = p['main'], p['trim'], p.get('dark', 'black_concrete')
    style = p.get('helm', 'helm')
    low = {'cap': 8.5, 'hat': 9.5}.get(style, 2.6)
    m.box(0.8, low, 0.8, 15.2, 14.6, 15.2, main)
    m.box(2.2, 14.6, 2.2, 13.8, 15.9, 13.8, main)
    if style in ('helm', 'hood'):
        face = p.get('face', 'open')
        if face == 'open':
            m.box(2.8, low, 0.6, 13.2, 10.2, 1, dark)
        elif face == 'tee':
            m.box(2.8, 7, 0.6, 13.2, 10.2, 1, dark).box(6.6, low, 0.6, 9.4, 7, 1, dark)
        elif face == 'slit':
            m.box(2.8, 7.4, 0.6, 13.2, 10, 1, p.get('lit', dark), glow='lit' in p)
        elif face == 'carved':
            m.box(3.2, 8, 0.5, 5.8, 10.2, 0.9, p['lit'], glow=True).box(10.2, 8, 0.5, 12.8, 10.2, 0.9, p['lit'], glow=True)
            m.box(4, 4.2, 0.5, 12, 5.8, 0.9, p['lit'], glow=True).box(6, 5.8, 0.5, 7.4, 6.8, 0.9, dark).box(8.8, 5.8, 0.5, 10.2, 6.8, 0.9, dark)
        m.box(0.5, 10.4, 0.5, 15.5, 11.8, 15.5, trim)
    if style == 'hood':
        m.box(2.6, 0.8, 9, 13.4, low, 15.4, main)
        m.box(0.5, low, 0.5, 2.6, 10.4, 1.6, trim).box(13.4, low, 0.5, 15.5, 10.4, 1.6, trim)
    if style == 'hat':
        m.box(-1.2, low - 0.9, -1.2, 17.2, low + 0.3, 17.2, trim)
    if style == 'cap':
        m.box(0.5, low, 0.5, 15.5, low + 1.4, 15.5, trim)
        m.box(2.4, low - 0.2, -1.6, 13.6, low + 0.8, 0.8, trim)
    top = p.get('top')
    if top == 'crest':
        m.box(7, 15.2, 1, 9, 17.6, 15, trim).box(7.2, 17.6, 3, 8.8, 18.8, 13, p.get('accent', trim))
    elif top == 'horns':
        for x0, x1 in ((0.2, 2.4), (13.6, 15.8)):
            m.box(x0, 12, 6.4, x1, 17.4, 9.6, p.get('accent', trim)).box(x0 + 0.3, 17.4, 7, x1 - 0.3, 19.6, 9, p.get('accent', trim))
    elif top == 'stem':
        m.box(6.8, 15.9, 6.8, 9.2, 18.4, 9.2, p['accent']).box(8.4, 17.4, 7.2, 11, 18.6, 8.8, p['accent'])
    elif top == 'tuft':
        m.box(5, 15.9, 5, 11, 17.4, 11, p['accent']).box(6.4, 17.4, 6.4, 9.6, 18.8, 9.6, p['accent'])
        m.box(1.6, 13.4, -0.4, 4.6, 15.2, 1.4, p['accent']).box(11.6, 12.2, 14.4, 14.6, 14.4, 16.2, p['accent'])
    elif top == 'lamp':
        m.box(6.2, 11.2, -0.6, 9.8, 14.4, 0.8, trim).box(6.9, 11.9, -1, 9.1, 13.7, -0.4, p['lit'], glow=True)
    elif top == 'ridge':
        m.box(7, 15.2, 0.4, 9, 16.6, 15.6, trim)
    if 'lit' in p and p.get('face') not in ('slit', 'carved') and top != 'lamp':
        m.box(3.6, 7.6, 0.3, 6, 9.2, 0.7, p['lit'], glow=True).box(10, 7.6, 0.3, 12.4, 9.2, 0.7, p['lit'], glow=True)


def _chestplate(m, p):
    main, trim, dark = p['main'], p['trim'], p.get('dark', 'black_concrete')
    arms = p.get('arms', 'pads')
    m.box(4, 2.6, 5.4, 12, 13, 10.6, main)
    m.box(5.4, 12.6, 5.2, 10.6, 14, 10.8, trim)
    m.box(3.8, 2.4, 5.2, 12.2, 3.9, 10.8, trim)
    for x0, x1 in ((1, 4.2), (11.8, 15)):
        if arms == 'pads':
            m.box(x0, 9.6, 4.8, x1, 14, 11.2, main).box(x0 - 0.2, 9.2, 4.6, x1 + 0.2, 10.4, 11.4, trim)
            m.box(x0 + 0.5, 5.6, 5.8, x1 - 0.5, 9.6, 10.2, dark)
        elif arms == 'sleeves':
            m.box(x0 + 0.2, 3.4, 5.6, x1 - 0.2, 13.4, 10.4, main).box(x0, 3, 5.4, x1, 4.4, 10.6, trim)
        elif arms == 'short':
            m.box(x0 + 0.2, 8.6, 5.4, x1 - 0.2, 13.4, 10.6, main)
        elif arms == 'straps':
            m.box(x0 + 0.6, 10.6, 5.6, x1 - 0.6, 13.4, 10.4, trim)
    front = p.get('front')
    if front == 'ribs':
        m.box(7.2, 4.4, 5, 8.8, 12.6, 5.5, trim)
        for y in (5, 7.2, 9.4):
            m.box(4.6, y, 5, 11.4, y + 1.1, 5.5, trim)
    elif front == 'core':
        m.box(6.2, 6.6, 5, 9.8, 10.2, 5.5, trim).box(6.9, 7.3, 4.7, 9.1, 9.5, 5.1, p['lit'], glow=True)
    elif front == 'sash':
        m.bar(4.4, 11.6, 11.6, 4.4, 1.4, 0.5, trim, zc=5.2)
    elif front == 'plate':
        m.box(5.2, 7.4, 4.9, 10.8, 12, 5.5, trim).box(5.8, 4.6, 5, 10.2, 6.8, 5.5, trim)
    elif front == 'buttons':
        for y in (5, 7.4, 9.8):
            m.box(7.5, y, 5, 8.5, y + 1, 5.5, p.get('accent', trim))
    elif front == 'face':
        m.box(5, 8.4, 5, 6.8, 10.2, 5.5, dark).box(9.2, 8.4, 5, 11, 10.2, 5.5, dark).box(5, 4.8, 5, 11, 6.2, 5.5, dark)
    if 'lit' in p and front != 'core':
        m.box(9.6, 10.2, 5, 11, 11, 5.5, p['lit'], glow=True)
    if p.get('back') == 'pack':
        m.box(5.4, 5.4, 10.6, 10.6, 12, 12.4, dark)


def _leggings(m, p):
    main, trim = p['main'], p['trim']
    cut = p.get('legs', 'full')
    m.box(3.2, 11, 5.4, 12.8, 14, 10.6, trim)
    m.box(7, 11.6, 5, 9, 13.4, 5.5, p.get('accent', main))
    low = 6 if cut == 'kilt' else 1
    for x0, x1 in ((3.4, 7.3), (8.7, 12.6)):
        m.box(x0, low, 5.8, x1, 11, 10.2, main)
        if cut == 'full':
            m.box(x0 - 0.3, 5, 5.4, x1 + 0.3, 7.4, 10.6, trim)
            m.box(x0 - 0.2, 0.8, 5.6, x1 + 0.2, 1.9, 10.4, trim)
        elif cut == 'kilt':
            m.box(x0 + 0.5, 2, 6.4, x1 - 0.5, 6, 9.6, p.get('dark', 'black_concrete'))
        elif cut == 'wraps':
            for y in (3, 6.2, 9):
                m.box(x0 - 0.25, y, 5.5, x1 + 0.25, y + 0.9, 10.5, trim)
    if 'lit' in p:
        m.box(3.1, 8.6, 6.8, 3.4, 9.6, 9.2, p['lit'], glow=True).box(12.6, 8.6, 6.8, 12.9, 9.6, 9.2, p['lit'], glow=True)


def _boots(m, p):
    main, trim, dark = p['main'], p['trim'], p.get('dark', 'black_concrete')
    cut = p.get('boots', 'boots')
    high = {'tall': 14, 'shoes': 6.4, 'sandals': 5.2}.get(cut, 11)
    for x0, x1 in ((2.2, 7), (9, 13.8)):
        m.box(x0 - 0.3, 0.6, 2.2, x1 + 0.3, 2, 12.3, trim if cut == 'sandals' else dark)
        if cut == 'sandals':
            m.box(x0, 2, 7.4, x1, high, 12, main)
            m.box(x0 - 0.2, 2, 3.6, x1 + 0.2, 3.2, 4.8, trim).box(x0 - 0.2, 2, 6, x1 + 0.2, 3.6, 7.2, trim)
            continue
        m.box(x0, 2, 2.6, x1, 5.6, 12, main)
        m.box(x0, 5.6, 6.4, x1, high, 12, main)
        m.box(x0 - 0.3, high - 1.4, 6.1, x1 + 0.3, high + 0.2, 12.3, trim)
        m.box(x0 - 0.2, 2, 2.3, x1 + 0.2, 4, 4.4, trim)
        if 'lit' in p:
            m.box(x0 + 1.4, 6.4, 6, x1 - 1.4, 8.2, 6.5, p['lit'], glow=True)


def icons(name, pieces=('helmet', 'chestplate', 'leggings', 'boots'), names=None, **parts):
    """
    Registers the inventory models of an armour set as <name>_helmet, <name>_chestplate, <name>_leggings and <name>_boots.

    parts names the blocks: main, trim, dark (what shows through gaps), accent, lit (anything that glows). And the cut:
    helm = helm, hood, cap or hat; face = open, tee, slit, carved or none; top = crest, horns, stem, tuft, lamp or ridge;
    arms = pads, sleeves, short or straps; front = ribs, core, sash, plate, buttons or face; back = pack;
    legs = full, kilt or wraps; boots = boots, tall, shoes or sandals.
    names maps a piece to its own model name when it is not <name>_<piece>, as in names={'boots': 'hermes_shoes'}.
    """
    builders = {'helmet': _helmet, 'chestplate': _chestplate, 'leggings': _leggings, 'boots': _boots}
    for piece in pieces:
        def spec(m, cut=builders[piece]):
            cut(m, parts)
        model((names or {}).get(piece, name + '_' + piece), kind='worn', gui=ICON_VIEW)(spec)


# Archetypes. One line names the blocks and picks a style, and the builder cuts a whole model. The blocks are always
# head (the blade or working end), shaft (the handle), trim (guard, bands, binding), then accent (an edge or inlay)
# and glow (a block that shines in the dark), both optional. STYLES lists what each builder can cut.

STYLES = {
    'sword': ('straight', 'broad', 'curved', 'cleaver', 'rapier'), 'dagger': ('straight', 'curved', 'leaf'),
    'battleaxe': ('single', 'double', 'crescent', 'hammer'), 'bow': ('curved', 'recurve', 'long'),
    'staff': ('orb', 'crook', 'fork', 'crystal', 'ring'), 'pickaxe': ('curved', 'straight', 'mattock'),
    'toolaxe': ('hatchet', 'felling', 'broad'), 'hoe': ('hoe', 'scythe', 'sickle'), 'shovel': ('spade', 'square', 'scoop'),
    'fishing_rod': ('plain', 'reel'), 'charm': ('disc', 'tooth', 'tag', 'knot'), 'vial': ('round', 'tall', 'flask'),
    'orb': ('plain', 'ringed', 'stand'), 'plate': ('ingot', 'sheet', 'disc', 'scrap'), 'case': ('box', 'crate', 'satchel'),
    'shard': ('crystal', 'splinter'),
}


def _style(kind, style):
    if style not in STYLES[kind]:
        raise ValueError('%s has no style %s, only %s' % (kind, style, ', '.join(STYLES[kind])))


def sword(name, head, shaft, trim, accent=None, glow=None, length=22, width=3.0, style='straight', guard='bar'):
    """guard is bar, wings, disc or none. With glow the pommel and the middle of the blade shine."""
    _style('sword', style)

    def spec(m):
        haft(m, -3, 4, 1.7, shaft, trim, [(-2.2, -1.4), (2.2, 3)])
        m.gem(8, -4.3, 2.3, 1.8, glow or trim, glow=bool(glow))
        reach = width / 2 + 2.2
        if guard == 'bar':
            m.slab(8 - reach, 4, 8 + reach, 5.3, 2.3, trim)
        elif guard == 'wings':
            m.slab(8 - reach + 1, 4, 8 + reach - 1, 5.3, 2.3, trim)
            for side in (-1, 1):
                m.bar(8 + side * (reach - 1.2), 4.6, 8 + side * (reach + 1.4), 7.4, 1.3, 1.6, trim)
        elif guard == 'disc':
            m.box(5.6, 4, 5.6, 10.4, 5.2, 10.4, trim)
        base = 4 if guard == 'none' else 5.3
        tip = base + length
        core = (glow, True) if glow else None
        if style == 'straight':
            m.blade(base, tip, width, width * 0.3, 1.0, head, steps=6, edge=accent, fuller=core)
        elif style == 'broad':
            m.blade(base, tip - 3, width * 1.5, width * 1.3, 1.2, head, steps=4, edge=accent, fuller=core)
            m.blade(tip - 3, tip, width * 1.3, width * 0.3, 1.1, head, steps=3)
        elif style == 'curved':
            points = [(8, base), (8.15, base + length * 0.3), (8.9, base + length * 0.58), (10.4, base + length * 0.82), (12.6, tip)]
            m.path(points, width * 0.85, 0.9, head, taper=0.4)
            if accent:
                m.path([(x - width * 0.4, y) for x, y in points[:4]], 0.7, 1.3, accent)
        elif style == 'cleaver':
            # A straight back on +X and a belly on -X that sweeps up to the point, with the edge following it.
            half = width * 0.8
            belly = ((base, tip - 6, -1.0), (tip - 6, tip - 4, -0.72), (tip - 4, tip - 2.2, -0.36), (tip - 2.2, tip - 0.9, 0.06), (tip - 0.9, tip, 0.5))
            for y0, y1, side in belly:
                m.slab(8 + half * side, y0, 8 + half, y1, 1.2, head)
                m.slab(8 + half * side - 0.55, y0, 8 + half * side + 0.35, y1, 0.8, accent or trim)
        elif style == 'rapier':
            m.blade(base, tip, width * 0.45, width * 0.2, 0.8, head, steps=4, edge=accent)
            m.box(5.8, 3, 5.8, 10.2, 4, 10.2, trim)
        if glow and style in ('curved', 'cleaver', 'rapier'):
            m.gem(8, base - 0.65, 1.7, 2.7, glow, glow=True)

    model(name, grip=(8, 0.5))(spec)


def dagger(name, head, shaft, trim, accent=None, glow=None, length=11, width=2.6, style='straight', guard='bar'):
    _style('dagger', style)

    def spec(m):
        haft(m, -1, 5, 1.7, shaft, trim, [(0, 0.8), (3.4, 4.2)])
        m.rod(8, -2.2, -1, 2.2, glow or trim, glow=bool(glow))
        if guard == 'bar':
            m.slab(8 - width / 2 - 1.5, 5, 8 + width / 2 + 1.5, 6.1, 2.2, trim)
        base = 5 if guard == 'none' else 6.1
        core = (glow, True) if glow else None
        if style == 'straight':
            m.blade(base, base + length, width, 0.7, 0.95, head, steps=5, edge=accent, fuller=core)
        elif style == 'curved':
            m.blade(base, base + length, width, 0.7, 0.95, head, steps=6, edge=accent, fuller=core, lean=width * 0.7)
        elif style == 'leaf':
            m.blade(base, base + length * 0.45, width * 0.7, width * 1.25, 0.95, head, steps=3, edge=accent, fuller=core)
            m.blade(base + length * 0.45, base + length, width * 1.25, 0.6, 0.95, head, steps=4, edge=accent)

    model(name, grip=(8, 2))(spec)


def battleaxe(name, head, shaft, trim, accent=None, glow=None, length=28, style='single', size=1.2):
    """size scales the head. With glow the eye of the head shines."""
    _style('battleaxe', style)

    def spec(m):
        top = length - 7
        haft(m, -6, top, 1.9, shaft, trim, [(-3.5, 3.5)], cap=trim, bands=(top - 12, top - 6), band=trim)
        cy, h = top - 4.5, 5.5 * size

        def bit(side):
            m.slab(8 + side * 0.8, cy - h * 0.75, 8 + side * 3, cy + h * 0.75, 1.9, head)
            m.slab(8 + side * 3, cy - h, 8 + side * (3 + 2.6 * size), cy + h, 1.4, head)
            m.slab(8 + side * (3 + 2.6 * size), cy - h * 0.92, 8 + side * (4.1 + 2.6 * size), cy + h * 0.92, 0.8, accent or head)

        if style == 'hammer':
            m.box(8 - 4.8 * size, cy - 3.2 * size, 8 - 3 * size, 8 + 4.8 * size, cy + 3.2 * size, 8 + 3 * size, head)
            for side in (-1, 1):
                m.box(8 + side * 4.8 * size, cy - 3.7 * size, 8 - 3.5 * size, 8 + side * (4.8 * size + 1.3), cy + 3.7 * size, 8 + 3.5 * size, trim)
            m.box(7, cy - 3.3 * size, 7.9 - 3 * size, 9, cy + 3.3 * size, 8.1 + 3 * size, accent or trim)
        else:
            bit(1)
            if style == 'double':
                bit(-1)
            else:
                m.bar(7.2, cy, 4.2, cy + 0.7, 1.9, 1.5, trim)
                m.gem(3.7, cy + 0.8, 1.3, 1.0, accent or trim)
            if style == 'crescent':
                out = 8 + 3 + 2.6 * size
                m.bar(out - 0.6, cy + h * 0.9, out + 2.2, cy + h + 3, 1.5, 1.0, head).bar(out - 0.6, cy - h * 0.9, out + 2.2, cy - h - 3, 1.5, 1.0, head)
            m.rod(8, top, top + 1.2, 2.5, trim)
            m.blade(top + 1.2, top + 4.6, 1.8, 0.6, 1.3, head, steps=3)
        if glow:
            m.gem(8, cy, 2.3, 2.7 if style != 'hammer' else 6.4 * size, glow, glow=True)
        m.mirror_x()

    model(name, grip=(8, 0.5))(spec)


def bow(name, head, shaft, trim, accent=None, glow=None, length=34, style='curved', string='white_wool'):
    """head is the limbs and shaft the grip. length up to 40."""
    _style('bow', style)

    def spec(m):
        h = min(length, 40) / 2
        shapes = {
            'curved': [(3.2, 2.4), (3.8, 0.38 * h), (5.3, 0.62 * h), (7.2, 0.83 * h), (8.9, h)],
            'recurve': [(3.2, 2.4), (4.8, 0.36 * h), (7, 0.6 * h), (8.4, 0.8 * h), (7.6, h)],
            'long': [(3.2, 2.4), (3.5, 0.4 * h), (4.3, 0.7 * h), (5.6, h)],
        }
        upper = [(x, 8 + y) for x, y in shapes[style]]
        for points in (upper, [(x, 16 - y) for x, y in upper]):
            m.path(points, 1.8, 1.8, head, taper=0.55)
            if accent:
                m.path([(x - 0.7, y) for x, y in points[:-1]], 0.6, 2.2, accent)
        m.slab(2.1, 5.4, 4.3, 10.6, 2.3, shaft)
        m.slab(1.8, 4.5, 4.6, 5.5, 2.0, trim).slab(1.8, 10.5, 4.6, 11.5, 2.0, trim)
        tx, ty = upper[-1]
        m.slab(tx - 0.35, 16 - ty + 0.2, tx, ty - 0.2, 0.35, string)
        m.gem(tx + 0.2, ty + 0.5, 1.5, 1.3, trim).gem(tx + 0.2, 16 - ty - 0.5, 1.5, 1.3, trim)
        if glow:
            mx, my = upper[2]
            m.gem(mx + 0.3, my, 1.5, 2.4, glow, glow=True).gem(mx + 0.3, 16 - my, 1.5, 2.4, glow, glow=True)

    model(name, kind='bow', grip=(3.2, 8))(spec)


def staff(name, head, shaft, trim, accent=None, glow=None, length=34, style='orb'):
    """head is what sits on top. With glow it is the part that shines."""
    _style('staff', style)
    bottom = 8 - length * 0.6
    top = bottom + length - 7

    def spec(m):
        third = (top - bottom) / 3
        m.path([(8, bottom), (8.4, bottom + third), (7.6, bottom + third * 2), (8, top)], 1.7, 1.7, shaft)
        m.rod(8, bottom - 1.2, bottom, 2.3, trim).rod(8, top - 1, top + 0.4, 2.5, trim)
        cy, core = top + 4, glow or head
        if style == 'orb':
            for dx, dy, dz in ((2.2, 2.9, 2.9), (2.9, 2.2, 2.9), (2.9, 2.9, 2.2)):
                m.box(8 - dx, cy - dy, 8 - dz, 8 + dx, cy + dy, 8 + dz, core, glow=bool(glow))
            for side in (-1, 1):
                m.bar(8 + side * 0.8, top, 8 + side * 3.7, cy - 0.6, 1.0, 1.0, trim).bar(8 + side * 3.7, cy - 0.6, 8 + side * 3.1, cy + 2.6, 0.9, 0.9, trim)
            if accent:
                m.box(7.2, cy + 2.9, 7.2, 8.8, cy + 4.1, 8.8, accent)
        elif style == 'crook':
            m.path([(8, top), (9.2, top + 3.6), (11.6, top + 5.2), (13.8, top + 4), (13.5, top + 1.4)], 1.6, 1.6, head, taper=0.6)
            m.slab(13.35, top - 2.6, 13.65, top + 1.2, 0.3, trim)
            m.gem(13.5, top - 3.6, 2.0, 1.4, glow or accent or trim, glow=bool(glow))
        elif style == 'fork':
            for side in (-1, 1):
                m.path([(8, top), (8 + side * 2.6, top + 2.4), (8 + side * 3, top + 6.6)], 1.4, 1.4, head, taper=0.7)
            m.gem(8, top + 4.4, 2.7, 2.3, glow or accent or trim, glow=bool(glow))
        elif style == 'crystal':
            m.box(6.5, top + 0.4, 6.5, 9.5, top + 1.7, 9.5, trim)
            m.gem(8, cy + 0.4, 4.3, 3.0, core, glow=bool(glow)).gem(8, cy + 3.8, 2.3, 1.9, head)
            m.bar(6.2, cy - 1, 4.4, cy + 2.2, 1.3, 1.3, accent or head).bar(9.8, cy - 1, 11.6, cy + 1.6, 1.3, 1.3, accent or head)
        elif style == 'ring':
            corners = [(8, cy - 3.6), (11.6, cy), (8, cy + 3.6), (4.4, cy), (8, cy - 3.6)]
            for (x0, y0), (x1, y1) in zip(corners, corners[1:]):
                m.bar(x0, y0, x1, y1, 1.2, 1.4, head, over=0.4)
            m.gem(8, cy, 2.3, 2.3, glow or accent or trim, glow=bool(glow))

    model(name, grip=(8, bottom + (top - bottom) * 0.42))(spec)


def pickaxe(name, head, shaft, trim, accent=None, glow=None, length=22, style='curved', size=1.0):
    """accent is the two tips. A mattock has a flat blade on one side."""
    _style('pickaxe', style)

    def spec(m):
        top = length - 6
        haft(m, -4, top, 1.8, shaft, trim, [(-2.2, 2.8)])
        m.box(6, top - 1.2, 6, 10, top + 2.6, 10, trim)
        reach, y = 7.2 * size, top + 0.9
        for side in (-1, 1):
            if style == 'mattock' and side == -1:
                m.slab(6 - 3.2 * size, top - 0.2, 6, top + 1.8, 1.8, head)
                m.slab(5 - 3.2 * size, top - 2.8, 6.4 - 3.2 * size, top + 2.2, 2.8, head)
                continue
            drop = 0.6 if style == 'straight' else 3.4
            m.bar(8 + side * 1.6, y, 8 + side * (1.6 + reach * 0.55), y - drop * 0.3, 2.2, 1.8, head, over=0.3)
            m.bar(8 + side * (1.6 + reach * 0.55), y - drop * 0.3, 8 + side * (1.6 + reach), y - drop, 1.5, 1.3, head, over=0.3)
            m.gem(8 + side * (1.9 + reach), y - drop - 0.2, 1.2, 1.0, accent or head)
        if glow:
            m.box(7, top + 0.1, 5.7, 9, top + 1.9, 10.3, glow, glow=True)
        m.rod(8, top + 2.6, top + 3.4, 1.4, shaft)

    model(name, grip=(8, 1))(spec)


def toolaxe(name, head, shaft, trim, accent=None, glow=None, length=22, style='hatchet', size=1.0):
    """accent is the cutting edge."""
    _style('toolaxe', style)

    def spec(m):
        top = length - 5
        haft(m, -4, top, 1.7, shaft, trim, [(-2.2, 2.8)])
        h = {'hatchet': 2.6, 'felling': 3.4, 'broad': 4.4}[style] * size
        w = {'hatchet': 5.2, 'felling': 6.6, 'broad': 5.6}[style] * size
        cy = top - 2.6
        m.slab(6.2, cy - h * 0.6, 8.8, cy + h * 0.6, 2.1, head)
        m.slab(8.8, cy - h * 0.8, 8.8 + w * 0.5, cy + h * 0.8, 1.7, head)
        m.slab(8.8 + w * 0.5, cy - h, 8.8 + w * 0.85, cy + h, 1.2, head)
        m.slab(8.8 + w * 0.85, cy - h * 1.05, 8.8 + w, cy + h * 1.05, 0.7, accent or head)
        if style == 'broad':
            m.slab(8.8 + w * 0.45, cy - h * 1.6, 8.8 + w * 0.85, cy - h, 1.2, head).slab(8.8 + w * 0.85, cy - h * 1.6, 8.8 + w, cy - h * 1.05, 0.7, accent or head)
        m.bar(6.2, cy - h * 0.7, 9.8, cy + h * 0.7, 0.7, 2.9, trim).bar(6.2, cy + h * 0.7, 9.8, cy - h * 0.7, 0.7, 2.9, trim)
        if glow:
            m.gem(8.8 + w * 0.3, cy, 1.6, 2.1, glow, glow=True)
        m.mirror_x()

    model(name, grip=(8, 1))(spec)


def hoe(name, head, shaft, trim, accent=None, glow=None, length=24, style='hoe'):
    _style('hoe', style)

    def spec(m):
        top = length - 5
        haft(m, -4, top, 1.6, shaft, trim, [(-2.2, 2.8)])
        m.rod(8, top - 2.2, top + 0.4, 2.5, trim)
        if style == 'hoe':
            m.bar(7.4, top - 0.4, 12.6, top - 1.4, 2.0, 1.6, head, over=0.3)
            m.bar(12.6, top - 1.4, 13.8, top - 5.2, 1.7, 2.8, head, over=0.3)
            m.slab(13.3, top - 6.4, 14.5, top - 5, 3.0, accent or head)
        else:
            points = [(8, top), (11, top + 1.6), (14.2, top + 0.6), (16.6, top - 2.4), (17.8, top - 6)]
            if style == 'sickle':
                points = [(8, top), (10.4, top + 2.6), (13.4, top + 2.2), (15, top - 0.4), (14.6, top - 3.4)]
            m.path(points, 2.2, 0.9, head, taper=0.35)
            if accent:
                m.path([(x, y + 0.9) for x, y in points[:4]], 0.6, 1.3, accent)
        if glow:
            m.gem(8, top - 0.9, 1.7, 2.9, glow, glow=True)
        m.mirror_x()

    model(name, grip=(8, 1))(spec)


def shovel(name, head, shaft, trim, accent=None, glow=None, length=26, style='spade'):
    """accent is the rib down the blade."""
    _style('shovel', style)

    def spec(m):
        top = length - 12
        haft(m, -4, top, 1.7, shaft, trim, [(-2.2, 2.8)])
        m.rod(8, top - 1.4, top + 1.2, 2.4, trim)
        m.slab(4.6, top + 0.6, 11.4, top + 1.7, 1.9, trim)
        y = top + 1.7
        if style == 'spade':
            m.slab(5, y, 11, y + 5.2, 1.0, head).slab(5.6, y + 5.2, 10.4, y + 7.2, 1.0, head)
            m.slab(6.6, y + 7.2, 9.4, y + 8.7, 1.0, head).slab(7.4, y + 8.7, 8.6, y + 9.9, 0.9, head)
        elif style == 'square':
            m.slab(4.8, y, 11.2, y + 8, 1.0, head).slab(4.8, y + 8, 11.2, y + 8.9, 0.6, accent or head)
            m.slab(4.4, y, 5.2, y + 7.4, 1.8, trim).slab(10.8, y, 11.6, y + 7.4, 1.8, trim)
        elif style == 'scoop':
            m.slab(4.6, y, 11.4, y + 6.8, 1.2, head).slab(5.6, y + 6.8, 10.4, y + 8.2, 1.2, head)
            m.slab(4.2, y, 5, y + 7.4, 2.5, trim).slab(11, y, 11.8, y + 7.4, 2.5, trim)
        m.slab(7.6, y, 8.4, y + 6.4, 1.5, accent or head)
        if glow:
            m.gem(8, top - 0.1, 1.5, 2.8, glow, glow=True)

    model(name, grip=(8, 1))(spec)


def fishing_rod(name, head, shaft, trim, accent=None, glow=None, length=36, style='plain'):
    """head is the pole and shaft the grip. accent is the float. With glow a lit lure hangs from the line instead."""
    _style('fishing_rod', style)

    def spec(m):
        tip = min(length, 38) - 6
        m.path([(8, -6), (8, tip * 0.2), (8.5, tip * 0.5), (9.8, tip * 0.77), (11.8, tip)], 1.6, 1.6, head, taper=0.5)
        m.rod(8, -4.6, 2, 2.1, shaft).rod(8, -6.6, -5.6, 2.4, trim)
        for y in (tip * 0.13, tip * 0.37):
            m.rod(8.05, y, y + 0.8, 2.2, trim)
        if style == 'reel':
            m.box(9, 3.6, 6.4, 12, 6.8, 9.6, trim).box(9.4, 4.2, 5.9, 11.6, 6.2, 10.1, accent or head)
            m.box(12, 4.7, 7.4, 13.4, 5.7, 8.6, trim).box(13, 3.4, 7.4, 14, 5.7, 8.6, trim)
        m.slab(11.7, tip - 8.4, 12.0, tip, 0.3, 'white_wool')
        if glow:
            m.gem(11.85, tip - 9.4, 1.9, 1.7, glow, glow=True)
        else:
            m.box(11.2, tip - 10.6, 7.3, 12.5, tip - 9.2, 8.7, accent or 'red_wool').box(11.2, tip - 9.2, 7.3, 12.5, tip - 8.3, 8.7, 'white_wool')

    model(name, grip=(8, -1), scale=0.75)(spec)


# Small things: materials, finds and relics. They sit inside the 16 unit cube and face north.

def charm(name, head, trim, accent=None, glow=None, style='disc'):
    """A pendant on a loop of cord. trim is the cord and the bail."""
    _style('charm', style)

    def spec(m):
        for x, y in ((8, 13.7), (6.9, 14.6), (6.2, 15.8), (6.7, 17), (8, 17.5), (9.3, 17), (9.8, 15.8), (9.1, 14.6)):
            m.box(x - 0.45, y - 0.45, 7.55, x + 0.45, y + 0.45, 8.45, trim)
        m.box(7.3, 12, 7.3, 8.7, 13.2, 8.7, trim)
        middle = glow or accent or trim
        if style == 'disc':
            m.box(4.4, 5, 7.1, 11.6, 11, 8.9, head).box(5.6, 3.8, 7.1, 10.4, 12.2, 8.9, head)
            m.box(6.5, 6.4, 6.8, 9.5, 9.6, 9.2, middle, glow=bool(glow))
        elif style == 'tooth':
            for x0, y0, x1, y1, depth in ((6.1, 9, 9.9, 12.2, 2.0), (6.6, 6.4, 9.4, 9, 1.7), (7.1, 4.2, 8.9, 6.4, 1.3), (7.6, 2.6, 8.4, 4.2, 0.9)):
                m.slab(x0, y0, x1, y1, depth, head)
            m.slab(5.8, 10.4, 10.2, 11.4, 2.4, middle, glow=bool(glow))
        elif style == 'tag':
            m.box(5, 3, 7.4, 11, 12, 8.6, head).box(5.8, 2, 7.4, 10.2, 3, 8.6, head)
            for y, x1 in ((9.6, 10), (7.9, 9), (6.2, 10)):
                m.box(6, y, 7.2, x1, y + 0.6, 8.8, accent or trim)
            if glow:
                m.box(6, 4.2, 7.2, 7.4, 5.2, 8.8, glow, glow=True)
        elif style == 'knot':
            for x0, y0, x1, y1 in ((4.6, 4, 11.4, 5.4), (4.6, 10.6, 11.4, 12), (4.6, 4, 6, 12), (10, 4, 11.4, 12)):
                m.slab(x0, y0, x1, y1, 1.5, head)
            m.bar(5, 4.6, 11, 11.4, 1.3, 1.9, accent or head).bar(5, 11.4, 11, 4.6, 1.3, 1.1, accent or head)
            m.gem(8, 8, 2.0, 2.3, middle, glow=bool(glow))

    model(name, kind='block')(spec)


def vial(name, head, trim, accent=None, glow=None, style='round', glass='white_stained_glass'):
    """head is what is inside and trim the stopper. accent is a label. glow=True makes the contents shine."""
    _style('vial', style)

    def spec(m):
        x0, y1 = {'round': (4.2, 10), 'tall': (5.4, 12.4), 'flask': (3.4, 7.6)}[style]
        x1 = 16 - x0
        m.box(x0 + 0.6, 2.6, x0 + 0.6, x1 - 0.6, 2 + (y1 - 2) * 0.72, x1 - 0.6, head, glow=bool(glow))
        m.box(x0, 2, x0, x1, y1, x1, glass)
        m.box(6.6, y1, 6.6, 9.4, y1 + 2, 9.4, glass)
        m.box(6.2, y1 + 2, 6.2, 9.8, y1 + 3.4, 9.8, trim)
        m.box(x0 - 0.2, 1.3, x0 - 0.2, x1 + 0.2, 2, x1 + 0.2, trim)
        if accent:
            m.box(x0 + 1.2, 4.4, x0 - 0.2, x1 - 1.2, 7.4, x0, accent)

    model(name, kind='block')(spec)


def orb(name, head, trim=None, accent=None, glow=None, size=9.0, style='plain'):
    """A ball. trim is the ring or the stand. glow=True makes the whole ball shine, a block name puts a lit core in it."""
    _style('orb', style)

    def spec(m):
        r = size / 2
        a = r * 0.5
        lit = glow is True
        m.box(8 - r * 0.72, 8 - r * 0.72, 8 - r * 0.72, 8 + r * 0.72, 8 + r * 0.72, 8 + r * 0.72, head, glow=lit)
        for dx, dy, dz in ((r, a, a), (a, r, a), (a, a, r)):
            m.box(8 - dx, 8 - dy, 8 - dz, 8 + dx, 8 + dy, 8 + dz, head, glow=lit)
        if glow and not lit:
            m.box(8 - a * 0.6, 8 - a * 0.6, 8 - r - 0.2, 8 + a * 0.6, 8 + a * 0.6, 8 + r + 0.2, glow, glow=True)
            m.box(8 - r - 0.2, 8 - a * 0.6, 8 - a * 0.6, 8 + r + 0.2, 8 + a * 0.6, 8 + a * 0.6, glow, glow=True)
        if style == 'ringed' and trim:
            m.box(8 - r - 1.2, 7.3, 8 - r - 1.2, 8 + r + 1.2, 8.7, 8 + r + 1.2, trim, turn=('z', 18, (8, 8, 8)))
        elif style == 'stand' and trim:
            m.box(5, 8 - r - 2.2, 5, 11, 8 - r - 1.2, 11, trim).box(6.6, 8 - r - 1.2, 6.6, 9.4, 8 - r + 0.4, 9.4, trim)
        if accent:
            m.box(7, 8 + r - 0.2, 7, 9, 8 + r + 0.9, 9, accent)

    model(name, kind='block')(spec)


def plate(name, head, trim=None, accent=None, glow=None, style='ingot'):
    """Flat stock: ingots, sheets, a disc or a piece of scrap. trim is rivets and edges, accent a stamp or a scorch."""
    _style('plate', style)

    def spec(m):
        if style == 'ingot':
            m.box(2.6, 3, 5, 13.4, 5.4, 11, head).box(3.4, 5.4, 5.7, 12.6, 6.7, 10.3, head)
            m.box(5, 6.7, 2.6, 11, 9.1, 13.4, head).box(5.7, 9.1, 3.4, 10.3, 10.4, 12.6, head)
            if accent or glow:
                m.box(6.6, 10.4, 6.4, 9.4, 10.8, 9.6, glow or accent, glow=bool(glow))
        elif style == 'sheet':
            for n, angle in enumerate((0, 13, -9)):
                m.box(2.6, 4 + n * 1.3, 3.2, 13.4, 5 + n * 1.3, 12.8, head, turn=('y', angle, (8, 4.5 + n * 1.3, 8)) if angle else None)
            for x, z in ((3.4, 4), (11.6, 4), (3.4, 11), (11.6, 11)):
                m.box(x, 7.4, z, x + 1, 8.1, z + 1, trim or head)
            if accent or glow:
                m.box(6.4, 7.5, 6.4, 9.6, 8, 9.6, glow or accent, glow=bool(glow))
        elif style == 'disc':
            m.box(2.8, 6.4, 5, 13.2, 8, 11, head).box(5, 6.4, 2.8, 11, 8, 13.2, head).box(3.8, 6.4, 3.8, 12.2, 8, 12.2, head)
            m.box(6.2, 8, 6.2, 9.8, 8.8, 9.8, glow or accent or trim or head, glow=bool(glow))
        elif style == 'scrap':
            m.box(3, 5.6, 4, 12.4, 6.9, 12, head, turn=('z', 9, (8, 6.2, 8)))
            m.box(9.6, 6, 5, 13.8, 7.2, 10.6, head, turn=('z', 34, (10, 6.4, 8)))
            m.box(2.4, 5, 6, 5.2, 6.1, 9.6, head, turn=('x', 20, (4, 5.6, 8)))
            for x, z in ((4.4, 5), (4.4, 10.2), (8.6, 7.6)):
                m.box(x, 6.9, z, x + 0.9, 7.7, z + 0.9, trim or head)
            if accent or glow:
                m.box(6, 6.95, 9.4, 9.6, 7.25, 11.2, glow or accent, glow=bool(glow), turn=('z', 9, (8, 6.2, 8)))

    model(name, kind='block')(spec)


def case(name, head, trim, accent=None, glow=None, style='box'):
    """Something that holds things. accent is a stripe or a flap, glow a small light on the front."""
    _style('case', style)

    def spec(m):
        if style == 'box':
            m.box(2.5, 3, 4.5, 13.5, 10, 11.5, head)
            m.box(2.3, 7.6, 4.3, 13.7, 8.3, 11.7, trim)
            for x in (4.4, 10.4):
                m.box(x, 6.6, 4, x + 1.2, 8.8, 4.5, trim)
            m.box(6, 10, 7.4, 6.8, 12, 8.6, trim).box(9.2, 10, 7.4, 10, 12, 8.6, trim).box(6, 12, 7.4, 10, 12.8, 8.6, trim)
            if accent:
                m.box(2.4, 4.2, 4.4, 13.6, 5.4, 11.6, accent)
            if glow:
                m.box(7.2, 5.9, 4.2, 8.8, 6.9, 4.5, glow, glow=True)
        elif style == 'crate':
            m.box(3, 2.6, 3, 13, 11.6, 13, head)
            for x in (2.6, 12.2):
                for z in (2.6, 12.2):
                    m.box(x, 2.2, z, x + 1.2, 12, z + 1.2, trim)
            m.box(2.6, 11.4, 2.6, 13.4, 12.4, 13.4, trim).box(2.6, 2.2, 2.6, 13.4, 3.2, 13.4, trim)
            if accent:
                m.box(5.2, 5.6, 2.7, 10.8, 9, 3, accent)
            if glow:
                m.box(7.2, 12.4, 7.2, 8.8, 12.9, 8.8, glow, glow=True)
        elif style == 'satchel':
            m.box(3, 2.6, 5.4, 13, 9.6, 10.8, head)
            m.box(2.8, 6.4, 5, 13.2, 10, 11, accent or trim)
            m.box(7.2, 5.2, 4.6, 8.8, 7, 5.1, glow or trim, glow=bool(glow))
            m.box(3.2, 9.6, 7.5, 4, 13.4, 8.5, trim).box(12, 9.6, 7.5, 12.8, 13.4, 8.5, trim).box(3.2, 13.4, 7.5, 12.8, 14.2, 8.5, trim)

    model(name, kind='block')(spec)


def shard(name, head, trim=None, accent=None, glow=None, count=3, style='crystal'):
    """Up to five leaning pieces on a base. trim is the base. With glow the tallest one shines."""
    _style('shard', style)

    def spec(m):
        if trim:
            m.box(4.4, 1, 4.4, 11.6, 2.4, 11.6, trim)
        pieces = [(8, 8, 11.5, 3.2, 'z', 0), (5.3, 9.4, 7.6, 2.4, 'z', 18), (10.9, 6.6, 6.8, 2.2, 'z', -20), (9.4, 10.8, 5.2, 1.8, 'x', 22), (6, 5.8, 4.4, 1.6, 'x', -20)]
        for n, (x, z, height, width, axis, angle) in enumerate(pieces[:max(1, count)]):
            if style == 'splinter':
                height, width = height * 1.2, width * 0.6
            tex = glow if glow and n == 0 else (accent if accent and n % 2 else head)
            turn = (axis, angle, (x, 2, z)) if angle else None
            m.box(x - width / 2, 2, z - width / 2, x + width / 2, 2 + height, z + width / 2, tex, turn=turn, glow=bool(glow) and n == 0)
            m.box(x - width * 0.28, 2 + height, z - width * 0.28, x + width * 0.28, 3.6 + height, z + width * 0.28, tex, turn=turn, glow=bool(glow) and n == 0)

    model(name, kind='block')(spec)


def gallery():
    """One of every archetype in every style, for looking at. Nothing here is written to the project."""
    held = dict(head='iron_block', shaft='spruce_planks', trim='gold_block')
    for style in STYLES['sword']:
        sword('demo_sword_' + style, accent='quartz_block_side', glow='sea_lantern' if style == 'broad' else None, style=style,
              guard={'broad': 'wings', 'rapier': 'none', 'curved': 'disc'}.get(style, 'bar'), **held)
    for style in STYLES['dagger']:
        dagger('demo_dagger_' + style, 'deepslate', 'stripped_oak_log', 'brown_wool', accent='tuff', style=style)
    for style in STYLES['battleaxe']:
        battleaxe('demo_battleaxe_' + style, 'polished_deepslate', 'dark_oak_log', 'copper_block', accent='quartz_block_side', glow='magma' if style == 'crescent' else None, style=style)
    for style in STYLES['bow']:
        bow('demo_bow_' + style, 'stripped_spruce_log', 'brown_wool', 'gold_block', accent='red_wool' if style == 'recurve' else None, style=style)
    for style in STYLES['staff']:
        staff('demo_staff_' + style, 'amethyst_block', 'stripped_dark_oak_log', 'gold_block', glow='sea_lantern' if style in ('orb', 'ring') else None, style=style)
    for style in STYLES['pickaxe']:
        pickaxe('demo_pickaxe_' + style, accent='diamond_block', style=style, **held)
    for style in STYLES['toolaxe']:
        toolaxe('demo_toolaxe_' + style, accent='quartz_block_side', style=style, **held)
    for style in STYLES['hoe']:
        hoe('demo_hoe_' + style, accent='quartz_block_side', style=style, **held)
    for style in STYLES['shovel']:
        shovel('demo_shovel_' + style, accent='light_gray_concrete', style=style, **held)
    for style in STYLES['fishing_rod']:
        fishing_rod('demo_rod_' + style, 'bamboo_block', 'brown_wool', 'copper_block', glow='sea_lantern' if style == 'reel' else None, style=style)
    for style in STYLES['charm']:
        charm('demo_charm_' + style, 'bone_block_side', 'brown_wool', accent='red_concrete', glow='glowstone' if style == 'disc' else None, style=style)
    for style in STYLES['vial']:
        vial('demo_vial_' + style, 'lime_concrete', 'oak_planks', accent='white_concrete' if style == 'tall' else None, style=style)
    for style in STYLES['orb']:
        orb('demo_orb_' + style, 'prismarine_bricks', trim='gold_block', glow='sea_lantern' if style == 'plain' else None, style=style)
    for style in STYLES['plate']:
        plate('demo_plate_' + style, 'copper_block', trim='iron_block', accent='black_concrete', style=style)
    for style in STYLES['case']:
        case('demo_case_' + style, 'light_gray_concrete' if style == 'box' else 'spruce_planks', 'iron_block', accent='yellow_concrete', glow='sea_lantern' if style == 'box' else None, style=style)
    for style in STYLES['shard']:
        shard('demo_shard_' + style, 'amethyst_block', trim='smooth_stone', glow='sea_lantern', count=5, style=style)
    showpieces()
    icons('demo', main='iron_block', trim='gold_block', dark='gray_concrete', lit='sea_lantern', face='tee', top='crest', front='plate')


def showpieces():
    """The new primitives in use: a curved blade, a chained flail, a crystal staff, a fanged halo and a finned lance."""
    @model('demo_scimitar', grip=(8, 2))
    def scimitar(m):
        haft(m, -2, 7, 1.8, 'leather_dark', 'wrap_black', [(-1, 5)], cap='brass')
        m.box(5, 7, 6.2, 11, 8.6, 9.8, 'brass')
        m.ribbon([(8, 8.5), (8.6, 14), (10.2, 19), (13, 23.5), (16.5, 26)], 3.4, 0.6, 1.2, 'damascus', edge='silver', edge_width=0.6)
        m.ribbon([(8, 8.5), (8.6, 14), (10.2, 19), (13, 23.5)], 0.7, 0.5, 1.5, 'energy_blue', glow=True)

    @model('demo_flail', grip=(8, 2))
    def flail(m):
        haft(m, -3, 9, 1.8, 'wood_dark_oak', 'leather_brown', [(-2, 3)], cap='steel', bands=(6,), band='steel')
        m.chain([(8, 9), (10, 14), (14, 17)], 'dark_iron', link=2.8, thick=0.8)
        m.cone(15.5, 15, 22, 1.6, 3.4, 'steel', steps=3)
        m.cone(15.5, 22, 27, 3.4, 0.4, 'steel', steps=3)
        for a in (0, 90, 180, 270):
            m.spike(15.5, 21.5, 15.5 + 6 * math.cos(math.radians(a)), 21.5 + 6 * math.sin(math.radians(a)), 1.8, 'dark_iron', 1.8, 3)

    @model('demo_crystal_staff', grip=(8, 0))
    def crystal_staff(m):
        haft(m, -4, 20, 1.8, 'wood_spruce', 'wrap_cord', [(2, 8)], cap='bronze')
        m.ring(8, 24, 5, 1.1, 1.4, 'gold', 10)
        m.ring(8, 24, 3.4, 0.9, 1.0, 'brass', 8, plane='xz')
        m.crystal(8, 19, 30, 2.1, 'crystal_blue')
        m.crystal(8, 15, 24, 1.0, 'crystal_amethyst', lean=35, facets=4)
        m.crystal(8, 15, 24, 1.0, 'crystal_amethyst', lean=-35, facets=4)

    @model('demo_fang_halo', kind='block')
    def fang_halo(m):
        m.ring(8, 8, 6.5, 1.8, 1.6, 'bone', 14)
        m.teeth(2, 8, 14, 8, 6, 4, 'bone', side=1)
        m.teeth(2, 8, 14, 8, 6, 4, 'bone', side=-1)
        m.arc(8, 8, 3.2, 20, 340, 1.0, 1.0, 'energy_red', 10, glow=True)

    @model('demo_finlance', grip=(8, 0))
    def finlance(m):
        haft(m, -4, 14, 1.8, 'wood_oak', 'wrap_red', [(-1, 5)], cap='copper')
        m.fin(8, 14, 8, 28, 5, 'blued_steel', side=1, sweep=0.5)
        m.fin(8, 14, 8, 28, 5, 'blued_steel', side=-1, sweep=0.5)
        m.spike(8, 24, 8, 30, 2.4, 'steel', 1.6, 4)



def build(name):
    kind, options, spec = REGISTRY[name]
    result = Model(name, kind, dict(options, motion=motion_for(name)))
    spec(result)
    if name in TURNED_OVER:
        result.mirror_x()
    if not result.elements:
        raise ValueError(name + ' has no boxes')
    return result


def main():
    import armor
    import mats
    parser = argparse.ArgumentParser(description=__doc__.split('\n')[0])
    parser.add_argument('--preview', metavar='DIR', help='render the models into this folder')
    parser.add_argument('--only', metavar='NAME', help='only names that contain this')
    parser.add_argument('--jar', help='the Minecraft client jar to read textures from')
    parser.add_argument('--dry', action='store_true', help='write nothing into the project')
    parser.add_argument('--drafts', action='store_true', help='also build the specs in models_drafts.py, which have no item yet')
    parser.add_argument('--gallery', metavar='DIR', help='render one of every archetype in every style into this folder and write nothing else')
    args = parser.parse_args()
    if not args.dry and not args.gallery:
        print('%d materials' % mats.write_all())
    if args.gallery:
        gallery()
        args.dry, args.preview = True, args.gallery
    else:
        armor.load('models', args.drafts)

    with open(ALLOWED, encoding='utf-8') as f:
        allowed = {line.strip() for line in f if line.strip()}
    names = sorted(name for name in REGISTRY if not args.only or args.only in name)
    built = []
    for name in names:
        if name in HAND_MADE:
            raise SystemExit(name + ' is one of the hand-made models and is never generated')
        result = build(name)
        for tex in result.textures:
            if tex not in mats.NAMES and 'block/' + tex not in allowed:
                raise SystemExit(name + ' uses a texture that is neither a material nor one the game ships: ' + tex)
        built.append(result)
        if not args.dry:
            with open(os.path.join(OUT, name + '.json'), 'w', encoding='utf-8', newline='\n') as f:
                f.write(result.json())
    print('%d models, %d boxes' % (len(built), sum(len(result.elements) for result in built)))
    if not args.dry:
        print('%d held motions' % write_motions(built, args.only))

    if args.preview:
        import json
        import preview
        textures = preview.Textures(args.jar)
        os.makedirs(args.preview, exist_ok=True)
        tiles, labels = [], []
        for result in built:
            data = json.loads(result.json())
            gui = data['display']['gui']
            quads = preview.model_quads(data, textures)
            tiles.append(preview.render(quads, preview.display_matrix(gui['rotation']), size=128, scale=128 / 16 * gui['scale'][0],
                                        shift=(gui['translation'][0] * 8, gui['translation'][1] * 8)))
            labels.append(result.name)
        page = 64
        for start in range(0, len(tiles), page):
            path = os.path.join(args.preview, '%s_%02d.png' % ('gallery' if args.gallery else 'models', start // page))
            preview.sheet(tiles[start:start + page], 8, labels[start:start + page]).save(path)
            print(path)


if __name__ == '__main__':
    # The specs import this file by name, so run it under that name and there is only one registry.
    sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
    import models
    models.main()
