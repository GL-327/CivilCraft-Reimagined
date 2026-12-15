"""Writes the tiles the corner minimap is drawn with: the civilcraft:minimap and civilcraft:minimap_big fonts and their sheets.

The minimap is text. Each of its squares is one character of one of these fonts, coloured by the text colour, and the text shader
(assets/minecraft/shaders/core/text.vsh) moves every one of them to its place in the top left corner of the screen, wherever the
text they came in was drawn. A tile's glyph is three texels square: white in the middle and nearly see-through marks at the four
corners, which hold the tile's column in green and its row in blue. The red of the mark says how big the tile is drawn: 204 is
one GUI pixel to a tile and 205 is two. The shader draws the whole tile from the white texel, so no edge of it ever falls
between two texels. Same bytes every run.

    python tools/minimap.py
"""

import json
import os

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSETS = os.path.join(ROOT, 'src', 'main', 'resources', 'assets')
TEXTURES = os.path.join(ASSETS, 'civilcraft', 'textures', 'font')
FONTS = os.path.join(ASSETS, 'civilcraft', 'font')
BAR = os.path.join(ASSETS, 'minecraft', 'textures', 'gui', 'sprites', 'boss_bar')

# Kept in step with Minimap.java (TILES, FIRST_TILE) and text.vsh (the reds of the marks).
TILES = 80
CELL = 3
FIRST = 0xE000
SIZES = {'minimap': 204, 'minimap_big': 205}


def sheet(mark):
    image = Image.new('RGBA', (TILES * CELL, TILES * CELL), (0, 0, 0, 0))
    for row in range(TILES):
        for column in range(TILES):
            x, y = column * CELL, row * CELL
            image.putpixel((x + 1, y + 1), (255, 255, 255, 255))
            for px, py in ((0, 0), (CELL - 1, 0), (0, CELL - 1), (CELL - 1, CELL - 1)):
                image.putpixel((x + px, y + py), (mark, column, row, 1))
    return image


def font(name):
    rows = [''.join(chr(FIRST + row * TILES + column) for column in range(TILES)) for row in range(TILES)]
    return {'providers': [{'type': 'bitmap', 'file': 'civilcraft:font/%s.png' % name, 'ascent': 1, 'height': 1, 'chars': rows}]}


def main():
    os.makedirs(TEXTURES, exist_ok=True)
    for name, mark in SIZES.items():
        sheet(mark).save(os.path.join(TEXTURES, name + '.png'), optimize=False)
        with open(os.path.join(FONTS, name + '.json'), 'w', encoding='utf-8', newline='\n') as out:
            json.dump(font(name), out, indent='\t', ensure_ascii=True)
            out.write('\n')
    # The minimap rides in the titles of pink boss bars with nothing in them. The bar's own strip is blanked so only the map shows.
    os.makedirs(BAR, exist_ok=True)
    Image.new('RGBA', (182, 5), (0, 0, 0, 0)).save(os.path.join(BAR, 'pink_background.png'), optimize=False)
    print('%d tiles a sheet, %dx%d, %d sheets' % (TILES * TILES, TILES * CELL, TILES * CELL, len(SIZES)))


if __name__ == '__main__':
    main()
