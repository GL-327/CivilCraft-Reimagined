"""Draws the faces of the eight void ore blocks and writes their block models and empty loot tables.

An ore block is rock with the element showing through it: a bed of grey stone drawn here, so nothing is read out of the game's
own files, and four or five knots of the element in its own ramp from tools/ores.py. Each element has its own layout of knots, so
two ores never look like the same block in another colour. The loot tables are empty because the mod decides what an ore gives
(VoidOres), and the tag lets pickaxes cut them. Same bytes every run.

    python tools/ore_blocks.py
"""

import json
import os
import sys

from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import flat  # noqa: E402
import ores  # noqa: E402,F401  (declares the element ramps)

ROOT = os.path.dirname(HERE)
RES = os.path.join(ROOT, 'src', 'main', 'resources')
TEXTURES = os.path.join(RES, 'assets', 'civilcraft', 'textures', 'block')
MODELS = os.path.join(RES, 'assets', 'civilcraft', 'models', 'block')
LOOT = os.path.join(RES, 'data', 'civilcraft', 'loot_table', 'blocks')
TAG = os.path.join(RES, 'data', 'minecraft', 'tags', 'block', 'mineable', 'pickaxe.json')

STONE = [(143, 143, 143), (127, 127, 127), (116, 116, 116), (104, 104, 104)]
# Element, its ramp and where its knots sit: (x, y, how big).
ORES = [
    ('kerrite', 'kerrite', [(3, 3, 2), (10, 2, 1), (12, 8, 2), (5, 11, 2), (9, 13, 1)]),
    ('sulphine', 'sulphine', [(2, 9, 2), (7, 3, 2), (12, 5, 1), (11, 12, 2), (5, 13, 1)]),
    ('vantite', 'vantite', [(4, 2, 1), (11, 3, 2), (3, 8, 2), (9, 9, 1), (12, 13, 2)]),
    ('orrel', 'orrel', [(2, 4, 2), (8, 6, 2), (13, 2, 1), (4, 12, 1), (11, 12, 2)]),
    ('lumenite', 'lumenite', [(6, 2, 2), (2, 7, 1), (12, 7, 2), (7, 11, 2), (2, 13, 1)]),
    ('marrowstone', 'marrow_stone', [(3, 3, 2), (9, 4, 1), (12, 10, 2), (6, 9, 2), (2, 12, 1)]),
    ('quarkite', 'quark_pink', [(5, 3, 1), (11, 2, 2), (2, 8, 2), (8, 8, 1), (10, 13, 2)]),
    ('nullium', 'null_rim', [(4, 4, 2), (12, 4, 1), (8, 9, 2), (3, 12, 1), (12, 12, 2)]),
]


def noise(x, y, salt):
    """A fixed scatter of small whole numbers, so the stone has grain and is the same every run."""
    n = (x * 374761393 + y * 668265263 + salt * 2246822519) & 0xFFFFFFFF
    n = (n ^ (n >> 13)) * 1274126177 & 0xFFFFFFFF
    return n ^ (n >> 16)


def face(index, ramp, knots):
    image = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            # Rows of rock run in short horizontal streaks, as stone does.
            image.putpixel((x, y), STONE[noise(x // 2, y, 7) % 4 if noise(x, y, 3) % 3 else noise(x, y, 5) % 4] + (255,))
    tones = flat.RAMPS[ramp]
    for kx, ky, size in knots:
        for dy in range(-1, size + 1):
            for dx in range(-1, size + 1):
                x, y = kx + dx, ky + dy
                if not (0 <= x < 16 and 0 <= y < 16):
                    continue
                inside = 0 <= dx < size and 0 <= dy < size
                rim = noise(x, y, index + 11) % 3 == 0
                if inside:
                    # Light at the upper left of a knot, dark at its lower right.
                    tone = tones[min(len(tones) - 2, max(0, dx + dy))]
                elif rim and (dx in (-1, size)) != (dy in (-1, size)):
                    tone = tones[-2]
                else:
                    continue
                image.putpixel((x, y), tone + (255,))
        image.putpixel((kx, ky), tones[0] + (255,))
    return image


def write_json(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8', newline='\n') as out:
        json.dump(data, out, indent='\t')
        out.write('\n')


def main():
    os.makedirs(TEXTURES, exist_ok=True)
    names = []
    for index, (ore, ramp, knots) in enumerate(ORES):
        name = ore + '_ore'
        names.append('civilcraft:' + name)
        face(index, ramp, knots).save(os.path.join(TEXTURES, name + '.png'), optimize=False)
        write_json(os.path.join(MODELS, name + '.json'), {'parent': 'minecraft:block/cube_all', 'textures': {'all': 'civilcraft:block/' + name}})
        write_json(os.path.join(LOOT, name + '.json'), {'type': 'minecraft:block', 'pools': []})
    write_json(TAG, {'replace': False, 'values': names})
    print('%d ore blocks' % len(names))


if __name__ == '__main__':
    main()
