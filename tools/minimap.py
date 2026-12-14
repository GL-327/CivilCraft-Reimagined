"""Writes the tiles the corner minimap is drawn with: the civilcraft:minimap font and its sheet.

The minimap is text. Each of its squares is one character of this font, coloured by the text colour, and the text shader
(assets/minecraft/shaders/core/text.vsh) moves every one of them to its place in the top left corner of the screen, wherever the
text they came in was drawn. A tile's glyph is six texels square: a white middle of four, which is the square that shows, inside
a clear rim of one. The four corner texels are nearly see-through marks, red 204 with the tile's column in green and its row in
blue, which is how the shader knows a tile when it sees one and where it goes. The rim hangs over the tiles beside it, so the
marks never show. Same bytes every run.

    python tools/minimap.py
"""

import json
import os

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSETS = os.path.join(ROOT, 'src', 'main', 'resources', 'assets')
SHEET = os.path.join(ASSETS, 'civilcraft', 'textures', 'font', 'minimap.png')
FONT = os.path.join(ASSETS, 'civilcraft', 'font', 'minimap.json')
BAR = os.path.join(ASSETS, 'minecraft', 'textures', 'gui', 'sprites', 'boss_bar')

# Kept in step with Minimap.java (TILES, FIRST) and text.vsh (the mark's red).
TILES = 48
CELL = 6
FIRST = 0xE000
MARK = 204


def sheet():
    image = Image.new('RGBA', (TILES * CELL, TILES * CELL), (0, 0, 0, 0))
    for row in range(TILES):
        for column in range(TILES):
            x, y = column * CELL, row * CELL
            for py in range(1, CELL - 1):
                for px in range(1, CELL - 1):
                    image.putpixel((x + px, y + py), (255, 255, 255, 255))
            for px, py in ((0, 0), (CELL - 1, 0), (0, CELL - 1), (CELL - 1, CELL - 1)):
                image.putpixel((x + px, y + py), (MARK, column, row, 1))
    return image


def font():
    rows = [''.join(chr(FIRST + row * TILES + column) for column in range(TILES)) for row in range(TILES)]
    return {'providers': [{'type': 'bitmap', 'file': 'civilcraft:font/minimap.png', 'ascent': 2, 'height': 2, 'chars': rows}]}


def main():
    os.makedirs(os.path.dirname(SHEET), exist_ok=True)
    sheet().save(SHEET, optimize=False)
    with open(FONT, 'w', encoding='utf-8', newline='\n') as out:
        json.dump(font(), out, indent='\t', ensure_ascii=True)
        out.write('\n')
    # The minimap rides in the title of a pink boss bar with nothing in it. The bar's own strip is blanked so only the map shows.
    os.makedirs(BAR, exist_ok=True)
    Image.new('RGBA', (182, 5), (0, 0, 0, 0)).save(os.path.join(BAR, 'pink_background.png'), optimize=False)
    print('%d tiles, %dx%d sheet' % (TILES * TILES, TILES * CELL, TILES * CELL))


if __name__ == '__main__':
    main()
