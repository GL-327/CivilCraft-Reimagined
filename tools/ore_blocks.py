"""Draws the faces of the eight void ore blocks and writes their block models and empty loot tables.

An ore block is rock with the element showing through it: a bed of stone or deepslate drawn here, so nothing is read out of
the game's own files, and three or four clumps of the element in its own ramp from tools/ores.py, each in a pool of shadow so it
reads from across a cave. Each element has clumps of its own shape, so two ores never look like the same block in another colour. The loot tables are empty because the mod decides what an ore gives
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

# The rock an ore sits in. The four that live mostly under the deepslate line are drawn in deepslate, the rest in stone.
STONE = [(138, 138, 138), (128, 128, 128), (120, 120, 120), (110, 110, 110)]
DEEP = [(88, 88, 94), (78, 78, 84), (68, 68, 74), (58, 58, 64)]

# Each face is drawn by hand. '.' is rock, 's' is rock in the ore's shadow, '1' to '5' run the element's ramp from light to
# dark and 'a' to 'c' are its second colour (flecks, veins, rims). The shapes follow the raw item, so a block and what it
# drops read as the same thing: Kerrite nuggets, Sulphine spikes, Vantite lumps with gold, Orrel rings, Lumenite shards,
# Marrowstone with red veins, Quarkite orbs with sparks and Nullium hollows.
ORES = [
    ('kerrite', STONE, 'kerrite', None, [
        '................',
        '..sss...........',
        '.s122s.....sss..',
        '.s1223s...s122s.',
        '.s2334s..s12234s',
        '..s445s..s23345s',
        '...sss....s455s.',
        '...........sss..',
        '.....sss........',
        '....s1223s......',
        '....s22334s.....',
        '.....s3445s..ss.',
        '..ss..ssss..s12s',
        '.s12s.......s34s',
        '.s345s.......ss.',
        '..sss...........',
    ]),
    ('sulphine', STONE, 'sulphine', None, [
        '................',
        '....1...........',
        '...s1s......1...',
        '...s21s....s1s..',
        '..s2121s...s21s.',
        '..s3232s..s2321s',
        '..s4343s..s3432s',
        '...s555s...s545s',
        '....sss.....sss.',
        '.......1........',
        '..1...s1s.......',
        '.s1s..s21s...1..',
        '.s21ss2321s.s2s.',
        '.s343ss3432ss43s',
        '..s5s..s55s..s5s',
        '...s....ss....s.',
    ]),
    ('vantite', STONE, 'vantite', 'vantite_gold', [
        '................',
        '..s333s.........',
        '.s32233s....ss..',
        '.s2a234s..s3223s',
        '.s33445s.s32a34s',
        '..s455s..s23345s',
        '...sss....s4b5s.',
        '...........sss..',
        '......ss........',
        '.....s3223s.....',
        '....s32b234s....',
        '....s334a45s....',
        '..s..s4455s..ss.',
        '.s23s.sss...s32s',
        '.s3b4s.....s2a4s',
        '..sss.......sss.',
    ]),
    ('orrel', STONE, 'orrel', 'orrel_in', [
        '................',
        '...ssss.........',
        '..s3223s....ss..',
        '.s32bb23s..s32s.',
        '.s2baab2s.s3bb3s',
        '.s32bb24s.s2ab4s',
        '..s4334s..s34b4s',
        '...ssss....s44s.',
        '............ss..',
        '.....ssss.......',
        '....s3223s......',
        '....s2bab3s.....',
        '....s3bb34s.ss..',
        '..ss.s444s.s32s.',
        '.s3b3s.ss..s4b4s',
        '..s44s......sss.',
    ]),
    ('lumenite', DEEP, 'lumenite', None, [
        '................',
        '..........ss....',
        '.ss......s12s...',
        's12s....s124s...',
        '.s123s..s23s....',
        '..s234s..s4s....',
        '...s45s...s.....',
        '....ss......ss..',
        '...........s12s.',
        '.....ss...s124s.',
        '....s12s.s234s..',
        '...s1124s.s45s..',
        '...s2234s..ss...',
        '....s345s.......',
        '.....sss........',
        '................',
    ]),
    ('marrowstone', DEEP, 'marrow_stone', 'marrow_red', [
        '................',
        '..ssss..........',
        '.s1223s....sss..',
        '.s2a23s...s122s.',
        '.s22b3s..s12a3s.',
        '..s345s..s2ab4s.',
        '...sss...s3345s.',
        '..........ssss..',
        '.....ssss.......',
        '....s1222s......',
        '....s2ab23s.....',
        '....s22a34s.....',
        '.ss..s3445s..ss.',
        's12s..ssss..s12s',
        's2b4s.......s34s',
        '.sss.........ss.',
    ]),
    ('quarkite', DEEP, 'quarkite', 'quark_pink', [
        '................',
        '...ccc..........',
        '..c233c.....cc..',
        '.c23a34c...c23c.',
        '.c3344b4..c2a34.',
        '.c34b445..c3445.',
        '..c4455....455..',
        '...555..........',
        '.......ccc......',
        '......c2334.....',
        '.....c23a344....',
        '.....c3b4a45....',
        '..cc..c34455....',
        '.c2a4..5555..cc.',
        '.c3445......c2b4',
        '..555........55.',
    ]),
    ('nullium', DEEP, 'nullium', 'null_rim', [
        '................',
        '..sbbbs.........',
        '.sbaab5s.....ss.',
        '.ba5544b....sbbs',
        '.b54455b...sba5b',
        '.b55555b...sb55b',
        '.sb555bs....sbbs',
        '..sbbbs......ss.',
        '.........sbbbs..',
        '.sbbs...sba555b.',
        'sba5bs..sb5455b.',
        'sb55bs..sb5555b.',
        '.sbbs...sbb55bs.',
        '.........sbbbs..',
        '................',
        '................',
    ]),
]


def noise(x, y, salt):
    """A fixed scatter of small whole numbers, so the rock has grain and is the same every run."""
    n = (x * 374761393 + y * 668265263 + salt * 2246822519) & 0xFFFFFFFF
    n = (n ^ (n >> 13)) * 1274126177 & 0xFFFFFFFF
    return n ^ (n >> 16)


def rock(rock_tones, x, y, salt):
    # Soft patches two pixels wide, with the odd lone grain, so the ore and not the rock is what the eye lands on.
    if rock_tones is DEEP:
        tone = noise(x // 3, y, salt) % 4 if noise(x, y, salt + 1) % 4 else noise(x, y, salt + 2) % 4
    else:
        tone = noise(x // 2, y // 2, salt) % 3 + (1 if noise(x, y, salt + 1) % 9 == 0 else 0)
    return rock_tones[min(3, tone)]


def face(index, rock_tones, ramp, accent, rows):
    if len(rows) != 16 or any(len(row) != 16 for row in rows):
        raise ValueError('ore face %d is not 16 by 16' % index)
    tones = flat.RAMPS[ramp]
    second = flat.RAMPS[accent] if accent else tones
    image = Image.new('RGBA', (16, 16))
    for y, row in enumerate(rows):
        for x, mark in enumerate(row):
            base = rock(rock_tones, x, y, index * 7 + 3)
            if mark == '.':
                colour = base
            elif mark == 's':
                colour = tuple(int(c * 0.6) for c in base)
            elif mark in '12345':
                colour = tones[min(len(tones) - 1, int(mark) - 1)]
            else:
                colour = second[min(len(second) - 1, 'abc'.index(mark))]
            image.putpixel((x, y), colour + (255,))
    return image


def write_json(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8', newline='\n') as out:
        json.dump(data, out, indent='\t')
        out.write('\n')


def main():
    os.makedirs(TEXTURES, exist_ok=True)
    names = []
    for index, (ore, rock_tones, ramp, accent, rows) in enumerate(ORES):
        name = ore + '_ore'
        names.append('civilcraft:' + name)
        face(index, rock_tones, ramp, accent, rows).save(os.path.join(TEXTURES, name + '.png'), optimize=False)
        write_json(os.path.join(MODELS, name + '.json'), {'parent': 'minecraft:block/cube_all', 'textures': {'all': 'civilcraft:block/' + name}})
        write_json(os.path.join(LOOT, name + '.json'), {'type': 'minecraft:block', 'pools': []})
    write_json(TAG, {'replace': False, 'values': names})
    print('%d ore blocks' % len(names))


if __name__ == '__main__':
    main()
