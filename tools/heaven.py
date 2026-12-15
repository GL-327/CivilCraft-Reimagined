"""Writes copy 101: its dimension type, a twin of every overworld biome in its own colours and the richer ore and flower
features its biomes add.

Copy 101 came from a universe that had its own big bang. The ground is the original world's, shape for shape, but everything
that grows on it, the water, the sky and the light are its own: mint grass, rose and lavender leaves, turquoise water, a lilac
sky and warm pink fog. Nothing hostile comes through, ore runs richer and the fields are thick with flowers.

    python tools/heaven.py

It reads the vanilla biomes from the client jar Loom keeps and writes the same bytes every run.
"""

import json
import os
import zipfile

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
DATA = os.path.join(ROOT, 'src', 'main', 'resources', 'data', 'civilcraft')
JAR = os.path.join(os.path.expanduser('~'), '.gradle', 'caches', 'fabric-loom', '26.3', 'minecraft-common.jar')

NOT_OVERWORLD = {'nether_wastes', 'soul_sand_valley', 'crimson_forest', 'warped_forest', 'basalt_deltas', 'the_end', 'end_highlands',
                 'end_midlands', 'end_barrens', 'small_end_islands', 'the_void'}

# Three palettes blended by a biome's temperature: frost, mild and warm. Grass, leaves, water and sky.
COLD = {'grass': (0x9C, 0xEE, 0xE4), 'foliage': (0xC2, 0xAE, 0xFF), 'water': (0x8E, 0xDA, 0xFF), 'sky': (0xC8, 0xB4, 0xFF)}
MILD = {'grass': (0x6E, 0xE2, 0xB2), 'foliage': (0xF4, 0x9C, 0xD4), 'water': (0x56, 0xF0, 0xE0), 'sky': (0xAE, 0xB6, 0xFF)}
WARM = {'grass': (0xF2, 0xD2, 0x72), 'foliage': (0xFF, 0xAC, 0x84), 'water': (0x5C, 0xE8, 0xCC), 'sky': (0xFF, 0xC4, 0xB0)}

# Appended to every heaven biome, in this order, so no two biomes disagree on the order of features.
ORES = ['heaven_ore_diamond', 'heaven_ore_emerald', 'heaven_ore_gold', 'heaven_ore_lapis']
GROWTH = ['heaven_flowers', 'heaven_blossom']
UNDERGROUND_ORES = 6
VEGETAL_DECORATION = 9


def _hex(c):
    return '#%02x%02x%02x' % c


def _blend(a, b, t):
    return tuple(int(round(a[i] + (b[i] - a[i]) * t)) for i in range(3))


def palette(temperature):
    if temperature <= 0.5:
        t = max(0.0, min(1.0, (temperature + 0.5) / 1.0))
        return {k: _blend(COLD[k], MILD[k], t) for k in MILD}
    t = max(0.0, min(1.0, (temperature - 0.5) / 1.5))
    return {k: _blend(MILD[k], WARM[k], t) for k in MILD}


# The animals every part of copy 101 has, on top of its own: type, weight and the size of a group.
GENTLE = [
    ('minecraft:sheep', 10, 3, 5), ('minecraft:cow', 8, 3, 5), ('minecraft:chicken', 8, 3, 5), ('minecraft:pig', 8, 2, 4),
    ('minecraft:horse', 6, 2, 5), ('minecraft:rabbit', 8, 2, 4), ('minecraft:cat', 4, 1, 2), ('minecraft:parrot', 5, 1, 3),
    ('minecraft:panda', 2, 1, 2), ('minecraft:llama', 3, 2, 4), ('minecraft:donkey', 2, 1, 3), ('minecraft:goat', 3, 1, 3),
    ('minecraft:armadillo', 3, 1, 2), ('minecraft:camel', 1, 1, 2),
]


def biome(vanilla):
    out = json.loads(json.dumps(vanilla))
    colours = palette(out.get('temperature', 0.8))
    effects = out.setdefault('effects', {})
    effects['grass_color'] = _hex(colours['grass'])
    effects['foliage_color'] = _hex(colours['foliage'])
    effects['dry_foliage_color'] = _hex(_blend(colours['foliage'], (255, 255, 255), 0.2))
    effects['water_color'] = _hex(colours['water'])
    effects.pop('grass_color_modifier', None)
    attributes = out.setdefault('attributes', {})
    attributes['minecraft:visual/sky_color'] = _hex(colours['sky'])
    for key in ('minecraft:visual/fog_color', 'minecraft:visual/water_fog_color'):
        attributes.pop(key, None)
    attributes.pop('minecraft:audio/music_volume', None)
    spawns = attributes.get('minecraft:gameplay/natural_mob_spawns')
    if spawns is not None:
        table = spawns['argument'] if isinstance(spawns, dict) and 'argument' in spawns else spawns
        table.get('spawns_by_category', {})['monster'] = []
        table.get('spawn_costs', {}).clear()
        # Nothing hostile, and a great many gentle things: whatever the biome had, and these as well.
        creatures = table.setdefault('spawns_by_category', {}).setdefault('creature', [])
        have = {entry.get('type') for entry in creatures}
        for kind, weight, low, high in GENTLE:
            if kind not in have:
                creatures.append({'count': {'max_inclusive': high, 'min_inclusive': low, 'type': 'minecraft:uniform'}, 'type': kind, 'weight': weight})
    features = out['features']
    while len(features) < 11:
        features.append([])
    features[UNDERGROUND_ORES] = features[UNDERGROUND_ORES] + ['civilcraft:' + f for f in ORES]
    features[VEGETAL_DECORATION] = features[VEGETAL_DECORATION] + ['civilcraft:' + f for f in GROWTH]
    return out


def _count(n):
    return {'type': 'minecraft:count', 'count': n}


def _range(low, high):
    return {'type': 'minecraft:height_range', 'height': {'type': 'minecraft:trapezoid', 'min_inclusive': low, 'max_inclusive': high}}


SQUARE = {'type': 'minecraft:in_square'}
BIOME = {'type': 'minecraft:biome'}
SURFACE = {'type': 'minecraft:heightmap', 'heightmap': 'MOTION_BLOCKING'}

PLACED = {
    'heaven_ore_diamond': {'feature': 'minecraft:ore_diamond_large', 'placement': [_count(2), SQUARE, _range({'above_bottom': -80}, {'above_bottom': 80}), BIOME]},
    'heaven_ore_emerald': {'feature': 'minecraft:ore_emerald', 'placement': [_count(40), SQUARE, _range({'absolute': -16}, {'absolute': 320}), BIOME]},
    'heaven_ore_gold': {'feature': 'minecraft:ore_gold', 'placement': [_count(8), SQUARE, _range({'absolute': -64}, {'absolute': 96}), BIOME]},
    'heaven_ore_lapis': {'feature': 'minecraft:ore_lapis', 'placement': [_count(4), SQUARE, _range({'absolute': -32}, {'absolute': 64}), BIOME]},
    'heaven_flowers': {'feature': 'minecraft:flower_meadow', 'placement': [_count(6), SQUARE, SURFACE, BIOME]},
    'heaven_blossom': {'feature': 'minecraft:flower_cherry', 'placement': [_count(3), SQUARE, SURFACE, BIOME]},
}

DIMENSION = {
    'ambient_light': 0.05,
    'attributes': {
        'minecraft:gameplay/bed_rule': {'can_set_spawn': 'never', 'can_sleep': 'when_dark',
                                        'error_message': {'translate': 'block.minecraft.bed.no_sleep'}},
        'minecraft:gameplay/respawn_anchor_works': False,
        'minecraft:visual/ambient_light_color': '#1a1020',
        'minecraft:visual/cloud_color': '#e6fff0e0',
        'minecraft:visual/cloud_height': 192.33,
        'minecraft:visual/fog_color': '#ffdcec',
        'minecraft:visual/water_fog_color': '#7ee6ff',
        'minecraft:visual/ambient_particles': [{'particle': {'type': 'minecraft:cherry_leaves'}, 'probability': 0.0025}],
        'minecraft:audio/background_music': {'default': {'max_delay': 12000, 'min_delay': 3000, 'sound': 'minecraft:music.overworld.cherry_grove'}},
    },
    'coordinate_scale': 1.0,
    'default_clock': 'minecraft:overworld',
    'has_ceiling': False,
    'has_ender_dragon_fight': False,
    'has_skylight': True,
    'height': 384,
    'infiniburn': '#minecraft:infiniburn_overworld',
    'logical_height': 384,
    'min_y': -64,
    'monster_spawn_block_light_limit': 0,
    'monster_spawn_light_level': 0,
    'timelines': '#minecraft:in_overworld',
}


def _write(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8', newline='\n') as f:
        json.dump(data, f, indent=2, sort_keys=True)
        f.write('\n')


def main():
    written = 0
    with zipfile.ZipFile(JAR) as jar:
        prefix = 'data/minecraft/worldgen/biome/'
        for entry in sorted(jar.namelist()):
            if not entry.startswith(prefix) or not entry.endswith('.json'):
                continue
            name = entry[len(prefix):-5]
            if name in NOT_OVERWORLD or '/' in name:
                continue
            _write(os.path.join(DATA, 'worldgen', 'biome', 'heaven', name + '.json'), biome(json.loads(jar.read(entry))))
            written += 1
    for name, data in PLACED.items():
        _write(os.path.join(DATA, 'worldgen', 'placed_feature', name + '.json'), data)
    _write(os.path.join(DATA, 'dimension_type', 'heaven.json'), DIMENSION)
    print('heaven: %d biomes, %d features and the dimension type' % (written, len(PLACED)))


if __name__ == '__main__':
    main()
