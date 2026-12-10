"""Writes the stat line's font and hides the vanilla hearts, hunger and armour rows.

The stat line is the action bar drawn in the civilcraft:hud font. Every provider in it sits 33 GUI pixels lower than the
default font, which puts the line on the row where the hearts were. The font holds the vanilla ASCII sheet (moved down),
the stat icons below and a set of blank advances for placing text. Same bytes every run.

    python tools/hud.py
"""

import json
import os
import zipfile

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSETS = os.path.join(ROOT, 'src', 'main', 'resources', 'assets')
SPRITES = os.path.join(ASSETS, 'minecraft', 'textures', 'gui', 'sprites', 'hud')
FONT = os.path.join(ASSETS, 'civilcraft', 'font', 'hud.json')
ICONS = os.path.join(ASSETS, 'civilcraft', 'textures', 'font', 'hud_icons.png')

# The action bar's text starts 72 pixels above the bottom of the screen and the hearts 39: 33 lower. The default font's ascent is 7.
DROP = 33
ASCENT = 7 - DROP

# Kept in step with com.civilcraft.core.hud.HudFont.
ICON_FIRST = 0xF200
SPACE_RIGHT = 0xF210
SPACE_LEFT = 0xF220
SPACE_BITS = 10

PALETTE = {
    'k': (0x1A, 0x10, 0x16),   # outline
    'R': (0xFF, 0x8A, 0x8A), 'r': (0xE8, 0x45, 0x55), 'd': (0x9C, 0x1F, 0x3A),
    'G': (0xFF, 0xE6, 0x8A), 'g': (0xF2, 0xB2, 0x2E), 'o': (0xA8, 0x62, 0x12),
    'S': (0xD8, 0xF2, 0xE4), 's': (0x7F, 0xC4, 0xA4), 'm': (0x3E, 0x7E, 0x6E), 'n': (0x24, 0x4A, 0x46),
    'C': (0xE0, 0xFF, 0xFF), 'c': (0x5C, 0xD8, 0xE8), 'b': (0x22, 0x84, 0xB0), 'v': (0x1E, 0x40, 0x7A),
    'A': (0xF6, 0xD2, 0x8E), 'a': (0xD8, 0x8A, 0x3E), 'w': (0x8A, 0x4E, 0x22), 'l': (0x6C, 0xB8, 0x4A),
}

# Eight by eight, '.' clear. Light from the upper left like everything else in the pack.
DRAWN = [
    ('health', [
        '.kk..kk.',
        'kRrkkrrk',
        'kRrrrrdk',
        'krrrrrdk',
        '.krrrdk.',
        '..krdk..',
        '...kk...',
        '........',
    ]),
    ('defense', [
        'kkkkkkk.',
        'kSssssmk',
        'kSsmssmk',
        'kssmmsnk',
        'ksssmsnk',
        '.ksssnk.',
        '..kmnk..',
        '...kk...',
    ]),
    ('mana', [
        '...kk...',
        '..kCck..',
        '.kCccbk.',
        'kCcccbvk',
        'kccbbbvk',
        '.kcbbvk.',
        '..kbvk..',
        '...kk...',
    ]),
    ('food', [
        '....kk..',
        '...klk..',
        '.kkkkkk.',
        'kAAaaaak',
        'kAaaaawk',
        'kaaaawwk',
        '.kwwwwk.',
        '..kkkk..',
    ]),
    ('overheal', [
        '.kk..kk.',
        'kGgkkggk',
        'kGgggggk',
        'kgggggok',
        '.kgggok.',
        '..kgok..',
        '...kk...',
        '........',
    ]),
]


def icons():
    sheet = Image.new('RGBA', (8 * len(DRAWN), 8), (0, 0, 0, 0))
    for n, (_, rows) in enumerate(DRAWN):
        for y, row in enumerate(rows):
            for x, ch in enumerate(row):
                if ch != '.':
                    sheet.putpixel((n * 8 + x, y), PALETTE[ch] + (255,))
    return sheet


def ascii_chars():
    """The rows of the vanilla ASCII sheet, read from the client jar Loom keeps."""
    jar = os.path.join(os.path.expanduser('~'), '.gradle', 'caches', 'fabric-loom', '26.3', 'minecraft-client.jar')
    with zipfile.ZipFile(jar) as z:
        default = json.loads(z.read('assets/minecraft/font/include/default.json'))
    for provider in default['providers']:
        if provider.get('file') == 'minecraft:font/ascii.png':
            return provider['chars']
    raise SystemExit('no ascii provider in the vanilla default font')


def font():
    advances = {}
    for bit in range(SPACE_BITS):
        advances[chr(SPACE_RIGHT + bit)] = 1 << bit
        advances[chr(SPACE_LEFT + bit)] = -(1 << bit)
    return {'providers': [
        {'type': 'space', 'advances': advances},
        {'type': 'bitmap', 'file': 'civilcraft:font/hud_icons.png', 'ascent': ASCENT, 'height': 8,
         'chars': [''.join(chr(ICON_FIRST + n) for n in range(len(DRAWN)))]},
        {'type': 'bitmap', 'file': 'minecraft:font/ascii.png', 'ascent': ASCENT, 'chars': ascii_chars()},
    ]}


def hidden_sprites():
    """Every heart of the player's own row, the hunger row and the armour row. The mount's hearts stay."""
    names = ['armor_empty', 'armor_full', 'armor_half']
    names += ['food_' + a + b for a in ('empty', 'full', 'half') for b in ('', '_hunger')]
    kinds = ['', 'absorbing_', 'frozen_', 'poisoned_', 'withered_']
    hearts = ['container', 'container_blinking', 'container_hardcore', 'container_hardcore_blinking']
    for kind in kinds:
        for core in ('full', 'half', 'hardcore_full', 'hardcore_half'):
            hearts += [kind + core, kind + core + '_blinking']
    return names + ['heart/' + h for h in hearts]


def main():
    os.makedirs(os.path.dirname(ICONS), exist_ok=True)
    icons().save(ICONS, optimize=True)
    os.makedirs(os.path.dirname(FONT), exist_ok=True)
    with open(FONT, 'w', encoding='utf-8', newline='\n') as f:
        json.dump(font(), f, indent=2, ensure_ascii=True)
        f.write('\n')
    blank = Image.new('RGBA', (9, 9), (0, 0, 0, 0))
    for name in hidden_sprites():
        path = os.path.join(SPRITES, name + '.png')
        os.makedirs(os.path.dirname(path), exist_ok=True)
        blank.save(path, optimize=True)
    print('hud: font, %d icons and %d hidden sprites' % (len(DRAWN), len(hidden_sprites())))


if __name__ == '__main__':
    main()
