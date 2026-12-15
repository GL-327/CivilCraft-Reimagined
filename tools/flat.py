"""Draws the flat item icons under assets/civilcraft/textures/item/flat, pixel by pixel, and their item models.

Crafting materials, drops and curios are vanilla style item art: 16x16 (32x32 only where the detail needs it), a clear silhouette,
a 1 pixel outline, hand-shifted colour ramps and light from the upper left. Every icon is a character map in a tools/flat_*.py
file. Nothing is blurred, nothing is random and every pixel is fully opaque or fully clear. See the flat icons part of
tools/README.md.

    python tools/flat.py               writes every icon and its model (models/item/flat/<id>.json, parent item/generated,
                                       or the vanilla hold given with hold() for gear)
    python tools/flat.py --sheet DIR   also draws contact sheets on the inventory slot grey, scaled with hard pixels
    python tools/flat.py --only NAME   limits either to names that contain NAME
"""

import argparse
import glob
import importlib
import json
import os
import sys

from PIL import Image, ImageDraw

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSETS = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'civilcraft')
TEXTURES = os.path.join(ASSETS, 'textures', 'item', 'flat')
MODELS = os.path.join(ASSETS, 'models', 'item', 'flat')
CLEAR = '.'
SIZES = (16, 32)
SLOT = (139, 139, 139)

RAMPS = {}
REGISTRY = {}
# Gear drawn flat and the vanilla model it is held like. On item/generated a weapon or tool lies flat in the hand like an apple
# and points out to the side, so every one is listed here. Drawn grip bottom left, working end top right, as vanilla tools are.
HELD = {}


def rgb(value):
    """A colour as (r, g, b) from 'RRGGBB' or '#RRGGBB'."""
    value = value.lstrip('#')
    return (int(value[0:2], 16), int(value[2:4], 16), int(value[4:6], 16))


def ramp(name, *tones):
    """Declares a colour ramp, lightest first. The last tone is the outline the auto outline uses next to this ramp."""
    if name in RAMPS:
        raise ValueError('two ramps named ' + name)
    RAMPS[name] = [rgb(tone) for tone in tones]


# The shared library. Lights lean warm and pale, shadows cool and rich, so no ramp just goes grey. Spec files add their own.
ramp('iron', 'F7F7F2', 'D6D8DA', 'AEB2B8', '7A7F8B', '41444F')
ramp('gold', 'FFFBD0', 'FDE35A', 'EDB12C', 'B26F1A', '5E300C')
ramp('copper', 'FFD9B8', 'F09A5E', 'C8653A', '8A3E28', '4A1E18')
ramp('brass', 'FFF1B8', 'E8C25A', 'BF8F2E', '85591C', '45290E')
ramp('gunmetal', 'A4AAB8', '6C7282', '4A4F5E', '30333F', '17181F')
ramp('steel', 'D8E4F0', '9AAAC4', '68789A', '434E6A', '22283A')
ramp('netherite', '9A8E96', '6A6070', '4A4150', '302A36', '151118')
ramp('stone', 'D4D1CA', 'ABA8A2', '83817C', '5C5A57', '302F2E')
ramp('coal', '8E93A0', '5E626E', '3C3E48', '25262E', '0E0E12')
ramp('obsidian', '8A74C4', '563F8E', '33255C', '1E1538', '0A0714')
ramp('diamond', 'F0FFFD', '9AF7EC', '45D4C8', '23939B', '0F4D58')
ramp('redstone', 'FFC2B0', 'FF5034', 'D0161E', '86091E', '400514')
ramp('emerald', 'E2FFE8', '7EF0A0', '2EC064', '168A44', '0A4626')
ramp('amethyst', 'F8E8FF', 'D4A4FF', 'A462E8', '6E34B0', '381A62')
ramp('ender', 'C6FFEE', '5CD8B8', '23907E', '0F5452', '07282C')
ramp('glow_white', 'FFFFFF', 'E4F4FF', '9CC8E8')
ramp('glow_cyan', 'F4FFFF', 'A8FFF6', '5EE8E0', '1E9A9A')
ramp('glow_gold', 'FFFFEC', 'FFF08A', 'FFD23A', 'B88A10')
ramp('glow_red', 'FFF0E0', 'FFB08A', 'FF6A4A', 'A8281E')
ramp('glow_violet', 'FBEFFF', 'E2B8FF', 'B678FF', '6A30B0')
ramp('glow_green', 'F4FFE0', 'C8FF8A', '8AE84A', '3C8A22')
ramp('ember', 'FFF4B8', 'FFBC4A', 'F06A1E', 'A8320E', '5A1408')
ramp('wheat', 'FFF6B0', 'EED063', 'CBA23A', '8E6A22', '4A3410')
ramp('leaf', 'D4F59A', '8CCB4E', '5A9A34', '366424', '1A3414')
ramp('carrot', 'FFD09A', 'FF9634', 'E86A1C', 'A84214', '5A200A')
ramp('pumpkin', 'FFD894', 'F7A733', 'D8781A', '9A4C0E', '4E2408')
ramp('cane', 'DCF7A6', 'A4D964', '6FAC40', '467A2C', '22401A')
ramp('oak_bark', 'B89462', '8F6E44', '6C5030', '4B361E', '26190C')
ramp('oak_wood', 'F2DCA2', 'D2B276', 'AE8C52', '846636', '4A3418')
ramp('spruce_bark', '8A6440', '674828', '4A321C', '301F10', '170E06')
ramp('spruce_wood', 'D4A872', 'B4884E', '8E6A3C', '664A28', '3A2614')
ramp('cod', 'F0E2BC', 'CFB384', 'A88A5E', '765C3E', '3C2C1E')
ramp('salmon', 'FFC2B0', 'F48266', 'CC4E40', '8E2C2C', '481416')
ramp('flesh', 'E8BC90', 'C88460', '9C5A40', '663822', '341A10')
ramp('rot', 'D2E080', '9AB44C', '688434', '405422', '1E2810')
ramp('bone', 'FFFFF6', 'EEE8D2', 'CEC4A4', '978C6E', '554E3C')
ramp('string', 'FFFFFF', 'E8EAF0', 'C0C4D0', '8A8E9E', '484A58')
ramp('slime', 'E2FFBA', '9CEE66', '62C440', '3A8C2C', '1C4A18')
ramp('leather', 'E8B07A', 'BC7E4A', '925C32', '623C1E', '30190C')
ramp('paper', 'FFFFFF', 'F4EEDC', 'DCD2B4', 'ACA084', '5E5644')
ramp('wax', 'FF9A8A', 'E8383A', 'B01E2C', '70101E', '380810')
ramp('ink', '7A6C9A', '4A3E66', '2A2240', '17121F', '08060C')
ramp('glass', 'F4FFFF', 'C8ECF4', '94C8DC', '5C8AA8', '2C4458')


def _bind(spec):
    """'WLMDO=iron Gg=glow:1' binds W, L, M, D and O to the first five tones of iron and G, g to glow from its second tone on.
    A ramp can also be written in place: 'k=1A1A1A'. Returns char -> (colour, outline colour)."""
    palette = {}
    for token in spec.split():
        chars, _, source = token.partition('=')
        offset = 0
        if ':' in source:
            source, start = source.split(':')
            offset = int(start)
        if source in RAMPS:
            tones = RAMPS[source]
        else:
            tones = [rgb(tone) for tone in source.split(',')]
        if offset + len(chars) > len(tones):
            raise ValueError('%s binds %d chars past the end of %s' % (token, len(chars), source))
        for i, char in enumerate(chars):
            if char in palette or char == CLEAR:
                raise ValueError('char %r bound twice in %r' % (char, spec))
            palette[char] = (tones[offset + i], tones[-1])
    return palette


def icon(name, spec, rows, outline=False):
    """Registers an icon. rows is a list of strings, one per pixel row, every one as long as there are rows.
    With outline=True every clear pixel that touches a drawn one on a side gets the darkest tone of that pixel's ramp,
    so the art inside is drawn one pixel in from where the silhouette ends and corners stay round. outline='square' also
    takes the corners, for cut metal such as ingots."""
    if name in REGISTRY:
        raise ValueError('two icons named ' + name)
    REGISTRY[name] = (spec, list(rows), outline)


def hold(name, parent='minecraft:item/handheld'):
    """Holds an icon's item like a vanilla tool: handheld, handheld_rod for a rod or bow for a bow."""
    if name not in REGISTRY:
        raise ValueError('no icon named ' + name)
    HELD[name] = parent


def over(base, top, y):
    """Lays rows on a template from row y on. A clear pixel in the top rows keeps what is under it."""
    rows = list(base)
    for i, row in enumerate(top):
        under = rows[y + i]
        rows[y + i] = ''.join(u if t == '.' else t for t, u in zip(row, under))
    return rows


def render(name):
    spec, rows, outline = REGISTRY[name]
    size = len(rows)
    if size not in SIZES or any(len(row) != size for row in rows):
        raise ValueError('%s: rows must be %s square, got %d rows of %s' % (name, SIZES, size, sorted({len(r) for r in rows})))
    palette = _bind(spec)
    image = Image.new('RGBA', (size, size), (0, 0, 0, 0))
    edge = {}
    for y, row in enumerate(rows):
        for x, char in enumerate(row):
            if char == CLEAR:
                continue
            if char not in palette:
                raise ValueError('%s: char %r at %d,%d is not bound in %r' % (name, char, x, y, spec))
            image.putpixel((x, y), palette[char][0] + (255,))
            edge[(x, y)] = palette[char][1]
    sides = ((-1, 0), (1, 0), (0, -1), (0, 1))
    if outline == 'square':
        sides += ((-1, -1), (1, -1), (-1, 1), (1, 1))
    if outline:
        for y in range(size):
            for x in range(size):
                if (x, y) in edge:
                    continue
                touching = [edge[(x + dx, y + dy)] for dx, dy in sides if (x + dx, y + dy) in edge]
                if touching:
                    image.putpixel((x, y), min(touching, key=_lum) + (255,))
    return image


def _lum(colour):
    return colour[0] * 299 + colour[1] * 587 + colour[2] * 114


def model(name):
    return json.dumps({'parent': HELD.get(name, 'minecraft:item/generated'), 'textures': {'layer0': 'civilcraft:item/flat/' + name}}, indent='\t') + '\n'


def sheet(images, path, scale=4, columns=12):
    """Icons on the slot grey, scaled with hard pixels, each with its name under it."""
    cell_w, cell_h = 16 * scale + 24, 16 * scale + 30
    rows = (len(images) + columns - 1) // columns
    out = Image.new('RGB', (columns * cell_w, rows * cell_h), (55, 55, 55))
    draw = ImageDraw.Draw(out)
    for i, (name, image) in enumerate(images):
        x, y = (i % columns) * cell_w + 12, (i // columns) * cell_h + 6
        draw.rectangle((x - 4, y - 4, x + 16 * scale + 3, y + 16 * scale + 3), fill=SLOT)
        big = image.resize((16 * scale, 16 * scale), Image.NEAREST)
        out.paste(big, (x, y), big)
        draw.text((x - 6, y + 16 * scale + 6), name[:18], fill=(230, 230, 230))
    out.save(path)


def load():
    here = os.path.dirname(os.path.abspath(__file__))
    for path in sorted(glob.glob(os.path.join(here, 'flat_*.py'))):
        importlib.import_module(os.path.splitext(os.path.basename(path))[0])


def main():
    parser = argparse.ArgumentParser(description=__doc__.split('\n')[0])
    parser.add_argument('--sheet', metavar='DIR', help='draw contact sheets into this folder')
    parser.add_argument('--only', metavar='NAME', help='only names that contain this (or any of several, comma separated)')
    parser.add_argument('--dry', action='store_true', help='write nothing into the project')
    parser.add_argument('--scale', type=int, default=4, help='how many screen pixels a texel takes on the sheets, default 4')
    args = parser.parse_args()
    load()
    names = sorted(name for name in REGISTRY if not args.only or any(part in name for part in args.only.split(',')))
    images = [(name, render(name)) for name in names]
    if not args.dry:
        os.makedirs(TEXTURES, exist_ok=True)
        os.makedirs(MODELS, exist_ok=True)
        for name, image in images:
            image.save(os.path.join(TEXTURES, name + '.png'))
            with open(os.path.join(MODELS, name + '.json'), 'w', encoding='utf-8', newline='\n') as f:
                f.write(model(name))
    print('%d icons' % len(images))
    if args.sheet:
        os.makedirs(args.sheet, exist_ok=True)
        order = {name: i for i, name in enumerate(REGISTRY)}
        images.sort(key=lambda pair: order[pair[0]])
        for start in range(0, len(images), 48):
            sheet(images[start:start + 48], os.path.join(args.sheet, 'flat_%02d.png' % (start // 48)), args.scale, max(3, 48 // args.scale))
        per_row = 24
        actual = Image.new('RGB', (per_row * 18 + 2, (len(images) + per_row - 1) // per_row * 18 + 2), SLOT)
        for i, (_, image) in enumerate(images):
            actual.paste(image, (2 + i % per_row * 18, 2 + i // per_row * 18), image)
        actual.resize((actual.width * 2, actual.height * 2), Image.NEAREST).save(os.path.join(args.sheet, 'flat_gui2.png'))


if __name__ == '__main__':
    sys.modules.setdefault('flat', sys.modules[__name__])
    main()
