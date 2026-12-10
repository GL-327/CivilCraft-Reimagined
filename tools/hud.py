"""Writes the stat line's font and hides the vanilla hearts, hunger and armour rows.

The stat line is the action bar drawn in the civilcraft:hud font. Every provider in it sits 25 GUI pixels lower than the
default font, which puts the line just above the experience level number. The font holds the vanilla ASCII sheet (moved down),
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

# The action bar's text starts 72 pixels above the bottom of the screen. 25 lower puts the line just above the experience level
# number (which starts 35 up), on the space the hearts and the armour row used to share. The default font's ascent is 7.
DROP = 25
ASCENT = 7 - DROP
# Icons are 9 tall and stand one pixel higher than the letters, so they sit centred on the digits.
ICON_SIZE = 9
ICON_ASCENT = ASCENT + 1

# Kept in step with com.civilcraft.core.hud.HudFont.
ICON_FIRST = 0xF200
SPACE_RIGHT = 0xF210
SPACE_LEFT = 0xF220
SPACE_BITS = 10

PALETTE = {
    'k': (0x1C, 0x10, 0x18),   # outline
    'W': (0xFF, 0xF6, 0xF0),   # glint
    'R': (0xFF, 0x86, 0x86), 'r': (0xE2, 0x3E, 0x52), 'd': (0x96, 0x1A, 0x3A),
    'S': (0xE2, 0xE8, 0xF0), 's': (0xA6, 0xB0, 0xC2), 'm': (0x5A, 0x62, 0x78),
    'G': (0x6C, 0xD8, 0xAE), 'g': (0x2C, 0x80, 0x6C),
    'C': (0xD8, 0xFF, 0xFF), 'c': (0x5C, 0xD6, 0xEC), 'b': (0x24, 0x86, 0xB8), 'v': (0x1C, 0x3C, 0x7C),
    'Y': (0xFF, 0xEE, 0x9A), 'y': (0xF0, 0xB0, 0x2C), 'o': (0xA4, 0x5E, 0x10),
}

# Nine by nine, '.' clear. Light from the upper left like everything else in the pack, a glint on each.
DRAWN = [
    ('health', [
        '.kkk.kkk.',
        'kRWrkrrrk',
        'kWRrrrrdk',
        'kRrrrrrdk',
        'kRrrrrddk',
        '.krrrrdk.',
        '..krrdk..',
        '...kdk...',
        '....k....',
    ]),
    ('defense', [
        'kkkkkkkkk',
        'kSSSsssmk',
        'kSgGGGgmk',
        'kSgGWGgmk',
        'kSgGGGgmk',
        '.kSgGgmk.',
        '..kSgmk..',
        '...kmk...',
        '....k....',
    ]),
    ('mana', [
        '....k....',
        '...kCk...',
        '..kCcbk..',
        '.kCccbbk.',
        'kCWccbbvk',
        '.kccbbvk.',
        '..kcbvk..',
        '...kvk...',
        '....k....',
    ]),
    ('overheal', [
        '.kkk.kkk.',
        'kYWykyyyk',
        'kWYyyyyok',
        'kYyyyyyok',
        'kYyyyyook',
        '.kyyyyok.',
        '..kyyok..',
        '...kok...',
        '....k....',
    ]),
]


def icons():
    sheet = Image.new('RGBA', (ICON_SIZE * len(DRAWN), ICON_SIZE), (0, 0, 0, 0))
    for n, (_, rows) in enumerate(DRAWN):
        for y, row in enumerate(rows):
            for x, ch in enumerate(row):
                if ch != '.':
                    sheet.putpixel((n * ICON_SIZE + x, y), PALETTE[ch] + (255,))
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
        {'type': 'bitmap', 'file': 'civilcraft:font/hud_icons.png', 'ascent': ICON_ASCENT, 'height': ICON_SIZE,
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
