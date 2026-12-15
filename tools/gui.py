"""Writes the menu art: the panels drawn behind chest menus, the button icons, the hover frame and the tooltip frame.

A chest menu is a vanilla window, so its look comes from three places. The panel is one glyph of the civilcraft:gui font,
put in the window's title and moved left so it covers the whole window. A window is 176 wide and 114 + 18 x rows tall,
which keeps every glyph inside the 256 texel limit, and its ascent (13) is well under its height. Buttons are items with
their own flat models. The hover frame and the tooltip frame are GUI sprites with nine-slice scaling, so they fit any size.

Panels are drawn from one frame at every size a menu can have. Same bytes every run.

    python tools/gui.py            write everything
    python tools/gui.py --sheet DIR  also write a preview of every piece to DIR/gui-sheet.png

Kept in step with com.civilcraft.core.gui.Panel.
"""

import argparse
import json
import os

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSETS = os.path.join(ROOT, 'src', 'main', 'resources', 'assets')
MOD = os.path.join(ASSETS, 'civilcraft')
PANELS = os.path.join(MOD, 'textures', 'gui')
ICONS = os.path.join(MOD, 'textures', 'item', 'gui')
MODELS = os.path.join(MOD, 'models', 'item', 'gui')
ITEMS = os.path.join(MOD, 'items', 'gui')
TOOLTIP = os.path.join(MOD, 'textures', 'gui', 'sprites', 'tooltip')
HOVER = os.path.join(ASSETS, 'minecraft', 'textures', 'gui', 'sprites', 'container')
FONT = os.path.join(MOD, 'font', 'gui.json')

WIDTH = 176
# The window's title is drawn 8 in and 6 down. A glyph with this ascent has its top on the window's top edge.
ASCENT = 13
TITLE_X = 8

CLEAR = (0, 0, 0, 0)
OUTLINE = (14, 15, 19, 255)
EDGE_LIGHT = (78, 85, 102, 255)
EDGE_DARK = (20, 22, 27, 255)
BODY = (37, 41, 50, 255)
BAND = (48, 53, 66, 255)
# A slot's face is clearly lighter than the panel body so an icon, dark ones too, stands out of it, and its edge is cut deep.
WELL = (58, 64, 80, 255)
WELL_DARK = (16, 18, 23, 255)
WELL_LIGHT = (104, 113, 135, 255)
BAR = (44, 49, 61, 255)
AMBER = (242, 178, 51, 255)
AMBER_DIM = (146, 108, 38, 255)
TEAL = (63, 183, 168, 255)
RED = (214, 88, 66, 255)
PALE = (206, 212, 226, 255)
MUTED = (128, 136, 156, 255)
PLATE = (142, 150, 170, 255)
# The colour vanilla draws the word "Inventory" in. A plate of exactly this colour swallows it.
LABEL_INK = (64, 64, 64, 255)

# One colour for each row of the hub, top to bottom, then the three rows of the lower block.
# Each caption is engraved on its row's tab. Four letters is all a tab holds.
SECTIONS = [
    ('YOU', (102, 170, 226, 255)),
    ('WORK', (242, 178, 51, 255)),
    ('MAKE', (63, 183, 168, 255)),
    ('SHOP', (156, 196, 86, 255)),
    ('SITE', (168, 128, 228, 255)),
    ('MORE', (134, 142, 160, 255)),
]
LOWER = [('LAST', (206, 212, 226, 255)), ('NOW', TEAL), ('FILE', (102, 170, 226, 255))]
# One colour for each rail of the research tree, in the order of ResearchBranch: the trunk, then the seven branches.
RAILS = [
    (206, 212, 226, 255), (242, 178, 51, 255), (214, 88, 66, 255), (156, 196, 86, 255),
    (204, 120, 220, 255), (86, 196, 214, 255), (226, 208, 96, 255), (148, 96, 208, 255),
]

# Capital letters three wide and five tall, for the captions engraved on a panel.
LETTERS = {
    'A': '010101111101101', 'B': '110101110101110', 'C': '011100100100011', 'D': '110101101101110',
    'E': '111100110100111', 'F': '111100110100100', 'G': '011100101101011', 'H': '101101111101101',
    'I': '111010010010111', 'K': '101101110101101', 'L': '100100100100111', 'M': '101111111101101',
    'N': '110101101101101', 'O': '010101101101010', 'P': '110101110100100', 'R': '110101110101101',
    'S': '011100010001110', 'T': '111010010010010', 'U': '101101101101111', 'V': '101101101101010',
    'W': '101101111111101', 'Y': '101101010010010', ' ': '000000000000000',
}

ICON_ART = {
    'close': (RED, '''
................
................
..##........##..
..###......###..
...###....###...
....###..###....
.....######.....
......####......
......####......
.....######.....
....###..###....
...###....###...
..###......###..
..##........##..
................
................'''),
    'back': (PALE, '''
................
................
.......##.......
......###.......
.....###........
....###.........
...############.
..#############.
..#############.
...############.
....###.........
.....###........
......###.......
.......##.......
................
................'''),
    'next': (PALE, '''
................
................
.....##.........
.....###........
......###.......
.......###......
........###.....
.........###....
.........###....
........###.....
.......###......
......###.......
.....###........
.....##.........
................
................'''),
    'search': (AMBER, '''
................
....#####.......
...##...##......
..##.....##.....
..#.......#.....
..#.......#.....
..#.......#.....
..##.....##.....
...##...###.....
....########....
.........####...
..........####..
...........###..
............#...
................
................'''),
    'confirm': (TEAL, '''
................
................
................
.............##.
............###.
...........###..
..........###...
.##......###....
.###....###.....
..###..###......
...######.......
....####........
.....##.........
................
................
................'''),
    'settings': (PALE, '''
................
......####......
..##..####..##..
..############..
...##########...
..####....####..
.####......####.
.###........###.
.###........###.
.####......####.
..####....####..
...##########...
..############..
..##..####..##..
......####......
................'''),
    'info': ((102, 170, 226, 255), '''
................
.....######.....
...##########...
..####....####..
..###..##..###..
.####..##..####.
.####......####.
.####..##..####.
.####..##..####.
.####..##..####.
..###..##..###..
..####....####..
...##########...
.....######.....
................
................'''),
    'recent': (MUTED, '''
................
.....######.....
...##......##...
..#....##....#..
..#....##....#..
.#.....##.....#.
.#.....##.....#.
.#.....#####..#.
.#.....#####..#.
.#............#.
.#............#.
..#..........#..
..#..........#..
...##......##...
.....######.....
................'''),
    'ready': (TEAL, '''
................
.......##.......
.......##.......
......####......
......####......
.....######.....
..############..
.##############.
.##############.
..############..
.....######.....
......####......
......####......
.......##.......
.......##.......
................'''),
    'locked': (MUTED, '''
................
.....######.....
....##....##....
....#......#....
....#......#....
....#......#....
..############..
..############..
..#####..#####..
..#####..#####..
..############..
..############..
..############..
..############..
................
................'''),
    'home': (PALE, '''
................
.......##.......
......####......
.....######.....
....########....
...##########...
..############..
.##############.
...##########...
...##########...
...####..####...
...####..####...
...####..####...
...####..####...
................
................'''),
    'filter': (PALE, '''
................
.##############.
.##############.
..############..
...##########...
....########....
.....######.....
......####......
......####......
......####......
......####......
......####......
......##........
................
................
................'''),
    'you': (SECTIONS[0][1], '''
................
......####......
.....######.....
.....######.....
.....######.....
......####......
................
....########....
...##########...
..############..
..############..
..############..
..############..
................
................
................'''),
    'progress': (SECTIONS[1][1], '''
................
............##..
............##..
............##..
........##..##..
........##..##..
........##..##..
....##..##..##..
....##..##..##..
....##..##..##..
.##.##..##..##..
.##.##..##..##..
.##.##..##..##..
.##############.
................
................'''),
    'make': (SECTIONS[2][1], '''
................
...########.....
..##########....
..##########....
...########.....
......##........
......##........
......##........
......##........
......##........
......##........
......##........
......##........
......##........
................
................'''),
    'trade': (SECTIONS[3][1], '''
................
.....######.....
...##########...
..####....####..
..###..##..###..
.###..####..###.
.###..##....###.
.###...##...###.
.###....##..###.
.###..####..###.
..###..##..###..
..####....####..
...##########...
.....######.....
................
................'''),
    'world': (SECTIONS[4][1], '''
................
.....######.....
...##..##..##...
..#....##....#..
..#....##....#..
.#.....##.....#.
.##############.
.##############.
.#.....##.....#.
..#....##....#..
..#....##....#..
...##..##..##...
.....######.....
................
................
................'''),
    'more': (SECTIONS[5][1], '''
................
................
................
................
................
................
.###..###..###..
.###..###..###..
.###..###..###..
................
................
................
................
................
................
................'''),
    'file': ((102, 170, 226, 255), '''
................
...#######......
...########.....
...##...####....
...##...#####...
...##########...
...##########...
...##......##...
...##########...
...##......##...
...##########...
...##......##...
...##########...
...##########...
................
................'''),
}
# The same shapes in other colours.
ICON_ART['prev'] = (PALE, '\n' + '\n'.join(row[::-1] for row in ICON_ART['next'][1].strip('\n').split('\n')))
ICON_ART['cancel'] = (MUTED, ICON_ART['close'][1])


def shade(colour, by):
    return tuple(max(0, min(255, round(c * by))) for c in colour[:3]) + (255,)


def icon(colour, art):
    """A flat icon from its mask: lit along its top edges, darker along the bottom, with a shadow down and right."""
    rows = art.strip('\n').split('\n')
    assert len(rows) == 16 and all(len(row) == 16 for row in rows), 'an icon is 16 by 16'
    image = Image.new('RGBA', (16, 16), CLEAR)
    filled = lambda x, y: 0 <= x < 16 and 0 <= y < 16 and rows[y][x] == '#'
    for y in range(16):
        for x in range(16):
            if filled(x, y) and not filled(x + 1, y + 1) and x < 15 and y < 15:
                image.putpixel((x + 1, y + 1), (8, 9, 12, 150))
    for y in range(16):
        for x in range(16):
            if filled(x, y):
                image.putpixel((x, y), shade(colour, 1.18) if not filled(x, y - 1) else shade(colour, 0.74) if not filled(x, y + 1) else colour)
    return image


def pressed():
    """What a button shows for a moment after it is clicked: its well pushed in, with a lit rim."""
    image = Image.new('RGBA', (16, 16), WELL_DARK)
    for i in range(16):
        for x, y in ((i, 0), (i, 15), (0, i), (15, i)):
            image.putpixel((x, y), AMBER_DIM)
    for x, y in ((0, 0), (15, 0), (0, 15), (15, 15)):
        image.putpixel((x, y), AMBER)
    for y in range(6, 10):
        for x in range(6, 10):
            image.putpixel((x, y), AMBER)
    return image


def rect(image, x0, y0, x1, y1, colour):
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            image.putpixel((x, y), colour)


def mix(a, b, t):
    return tuple(round(a[i] + (b[i] - a[i]) * t) for i in range(3)) + (255,)


def well(image, x, y, fill=WELL):
    """One slot: an 18 by 18 cell sunk into the panel, dark along the top and left where the light does not reach and lit along the bottom and right."""
    rect(image, x, y, x + 17, y + 17, fill)
    rect(image, x, y, x + 17, y, WELL_DARK)
    rect(image, x, y, x, y + 17, WELL_DARK)
    rect(image, x, y + 17, x + 17, y + 17, WELL_LIGHT)
    rect(image, x + 17, y, x + 17, y + 17, WELL_LIGHT)


def caption(image, x, y, text, colour):
    for letter in text:
        bits = LETTERS[letter]
        for i, bit in enumerate(bits):
            if bit == '1':
                image.putpixel((x + i % 3, y + i // 3), colour)
        x += 4


def frame(height):
    """The outer frame at any height: an outline with its corners cut, lit from the top left, and the header band."""
    image = Image.new('RGBA', (WIDTH, height), BODY)
    rect(image, 0, 0, WIDTH - 1, 0, OUTLINE)
    rect(image, 0, height - 1, WIDTH - 1, height - 1, OUTLINE)
    rect(image, 0, 0, 0, height - 1, OUTLINE)
    rect(image, WIDTH - 1, 0, WIDTH - 1, height - 1, OUTLINE)
    rect(image, 1, 1, WIDTH - 2, 1, EDGE_LIGHT)
    rect(image, 1, 1, 1, height - 2, EDGE_LIGHT)
    rect(image, 1, height - 2, WIDTH - 2, height - 2, EDGE_DARK)
    rect(image, WIDTH - 2, 1, WIDTH - 2, height - 2, EDGE_DARK)
    for cx, cy, dx, dy in ((0, 0, 1, 1), (WIDTH - 1, 0, -1, 1), (0, height - 1, 1, -1), (WIDTH - 1, height - 1, -1, -1)):
        # Two pixels off each corner, and the outline carried round the cut.
        for ox, oy in ((0, 0), (1, 0), (0, 1)):
            image.putpixel((cx + ox * dx, cy + oy * dy), CLEAR)
        for ox, oy in ((2, 0), (1, 1), (0, 2)):
            image.putpixel((cx + ox * dx, cy + oy * dy), OUTLINE)
    rect(image, 4, 4, WIDTH - 5, 14, BAND)
    rect(image, 4, 15, WIDTH - 5, 15, AMBER_DIM)
    rect(image, 4, 15, 27, 15, AMBER)
    return image


def label_bar(image, top):
    """For a menu that uses the player's rows itself: the word "Inventory" is swallowed by a bar of its own colour."""
    # A firmer gap between the rows above and below: a dark rule above the bar and a lit one under it.
    rect(image, 4, top, WIDTH - 5, top, OUTLINE)
    rect(image, 4, top + 12, WIDTH - 5, top + 12, EDGE_LIGHT)
    rect(image, 6, top + 1, WIDTH - 7, top + 11, LABEL_INK)


def lower_half(image, rows, tabs):
    """The player's own rows under the menu: a plate where vanilla writes its label, then three rows and the hotbar."""
    top = 17 + 18 * rows
    rect(image, 4, top + 13, WIDTH - 5, top + 13, EDGE_DARK)
    if tabs:
        label_bar(image, top)
    else:
        # A pale plate, so the game's dark "Inventory" reads on a dark panel.
        rect(image, 6, top + 1, 62, top + 11, PLATE)
        rect(image, 6, top + 11, 62, top + 11, EDGE_DARK)
    for row in range(3):
        for column in range(9):
            if tabs and column == 0:
                tab(image, 7, top + 14 + 18 * row, LOWER[row][1], LOWER[row][0])
            else:
                well(image, 7 + 18 * column, top + 14 + 18 * row, mix(WELL, LOWER[row][1], 0.16) if tabs else WELL)
    for column in range(9):
        well(image, 7 + 18 * column, top + 72, BAR)


def tab(image, x, y, colour, text):
    """The first cell of a row: the row's colour as a dark tint with a bright stripe on top and its name in a light tint of the colour, shadowed so it reads."""
    rect(image, x, y, x + 17, y + 17, shade(colour, 0.36))
    rect(image, x, y, x + 17, y + 1, colour)
    rect(image, x, y + 17, x + 17, y + 17, EDGE_DARK)
    rect(image, x + 17, y, x + 17, y + 17, EDGE_DARK)
    rect(image, x, y + 2, x, y + 16, shade(colour, 0.7))
    caption(image, x + 2, y + 7, text, OUTLINE)
    caption(image, x + 1, y + 6, text, mix(colour, (255, 255, 255, 255), 0.72))


def panel(rows, bars):
    """A menu of this many rows. With bars, the top and bottom rows are tool bars and the rows between are slots."""
    height = 114 + 18 * rows
    image = frame(height)
    for row in range(rows):
        bar = bars and rows >= 3 and row in (0, rows - 1)
        for column in range(9):
            well(image, 7 + 18 * column, 17 + 18 * row, BAR if bar else WELL)
    lower_half(image, rows, False)
    return image


def hub():
    """The hub fills the whole window: six rows, each led by its tab, and below them the shortcuts and the tools."""
    image = frame(222)
    for row, (text, colour) in enumerate(SECTIONS):
        tab(image, 7, 17 + 18 * row, colour, text)
        for column in range(1, 9):
            well(image, 7 + 18 * column, 17 + 18 * row, mix(WELL, colour, 0.16))
    lower_half(image, 6, True)
    text = 'SHORTCUTS'
    caption(image, WIDTH - 9 - (4 * len(text) - 1), 129, text, PALE)
    return image


def row_y(row):
    """Where a row of the whole window starts: six rows of the menu, the label, three rows of the pack, then the hotbar."""
    return 17 + 18 * row + (14 if row >= 6 else 0) + (4 if row == 9 else 0)


def rail(image, y, colour):
    """One branch of the research tree: its tab, then one long track for its nodes, so a branch can grow without new art."""
    tab(image, 7, y, colour, '')
    left, right = 7 + 18, 7 + 18 * 9 - 1
    rect(image, left, y, right, y + 17, mix(WELL, colour, 0.16))
    rect(image, left, y, right, y, WELL_DARK)
    rect(image, left, y, left, y + 17, WELL_DARK)
    rect(image, left, y + 17, right, y + 17, WELL_LIGHT)
    rect(image, right, y, right, y + 17, WELL_LIGHT)
    # The line the nodes sit on, faint enough to sit behind an icon.
    rect(image, left + 3, y + 8, right - 3, y + 9, mix(WELL, colour, 0.34))


def research():
    """The research tree fills the whole window: a rail for each branch, read left to right, then the tools and a bar."""
    image = frame(222)
    for row, colour in enumerate(RAILS):
        rail(image, row_y(row), colour)
    label_bar(image, 17 + 18 * 6)
    rect(image, 4, 17 + 18 * 6 + 13, WIDTH - 5, 17 + 18 * 6 + 13, EDGE_DARK)
    for column in range(0, 9, 2):
        well(image, 7 + 18 * column, row_y(8))
    for column in range(9):
        well(image, 7 + 18 * column, row_y(9), BAR)
    return image


def craft():
    """The crafting grid, five rows. A stock panel sinks a well under every slot, and nine wells among forty five are hard to find.
    Here the rows between the bars are bare but for the grid, the result and the way to the game's own screen."""
    rows = 5
    image = frame(114 + 18 * rows)
    for row in (0, rows - 1):
        for column in range(9):
            well(image, 7 + 18 * column, 17 + 18 * row, BAR)
    left, top = 7 + 18, 17 + 18
    # A dark tray under the grid with an amber rule down each side, then the nine wells in the tint the crafting table has.
    rect(image, left - 3, top, left + 56, top + 53, EDGE_DARK)
    rect(image, left - 3, top, left - 3, top + 53, AMBER)
    rect(image, left + 56, top, left + 56, top + 53, AMBER)
    for row in range(3):
        for column in range(3):
            well(image, left + 18 * column, top + 18 * row, mix(WELL, TEAL, 0.14))
    # The arrow fits inside its slot, so the pane that says ready or locked covers all of it.
    arrow(image, (7 + 18 * 5 + 1, 17 + 18 * 2 + 2, 16, 13), AMBER_DIM, AMBER)
    ringed(image, (7 + 18 * 7 + 1, 17 + 18 * 2 + 1), mix(WELL, AMBER, 0.2), AMBER)
    well(image, 7 + 18 * 7, 17 + 18 * 3, BAR)
    lower_half(image, rows, False)
    return image


def tooltip():
    """The tooltip of a menu button, as two sprites the game stretches by their middles."""
    background = Image.new('RGBA', (100, 100), (22, 24, 30, 244))
    frame_image = Image.new('RGBA', (100, 100), CLEAR)
    for image in (background, frame_image):
        for x, y in ((0, 0), (99, 0), (0, 99), (99, 99)):
            image.putpixel((x, y), CLEAR)
    for i in range(1, 99):
        for x, y in ((i, 0), (i, 99), (0, i), (99, i)):
            frame_image.putpixel((x, y), AMBER_DIM)
    for i in range(1, 7):
        for x, y in ((i, 0), (0, i), (99 - i, 0), (99, i), (i, 99), (0, 99 - i), (99 - i, 99), (99, 99 - i)):
            frame_image.putpixel((x, y), AMBER)
    return background, frame_image


def hover():
    """The frame round the slot under the pointer: a faint wash behind the item and four lit corners in front of it."""
    back = Image.new('RGBA', (24, 24), CLEAR)
    rect(back, 4, 4, 19, 19, (242, 178, 51, 34))
    front = Image.new('RGBA', (24, 24), CLEAR)
    for cx, cy, dx, dy in ((3, 3, 1, 1), (20, 3, -1, 1), (3, 20, 1, -1), (20, 20, -1, -1)):
        for i in range(5):
            front.putpixel((cx + i * dx, cy), AMBER)
            front.putpixel((cx, cy + i * dy), AMBER)
    return back, front


# ---- The vanilla screens the player opens without a menu: the inventory and the crafting table. ----
# The client puts every slot, so each well below sits on a measured vanilla position (the top left texel of the 16 by 16 slot).
# Measured from the 26.4 client jar by finding every 16 by 16 block of the slot grey (139) in inventory.png and crafting_table.png.
CONTAINER = os.path.join(ASSETS, 'minecraft', 'textures', 'gui', 'container')
SPRITES = os.path.join(ASSETS, 'minecraft', 'textures', 'gui', 'sprites')

PACK = [(8 + 18 * c, 84 + 18 * r) for r in range(3) for c in range(9)]
HOTBAR = [(8 + 18 * c, 142) for c in range(9)]
INVENTORY_SLOTS = {
    'armour': [(8, 8), (8, 26), (8, 44), (8, 62)],
    'offhand': [(77, 62)],
    'craft': [(98, 18), (116, 18), (98, 36), (116, 36)],
    'result': [(154, 28)],
    'pack': PACK,
    'hotbar': HOTBAR,
}
TABLE_SLOTS = {
    'craft': [(30 + 18 * c, 17 + 18 * r) for r in range(3) for c in range(3)],
    'pack': PACK,
    'hotbar': HOTBAR,
}
# The big result well of the table is 24 square, with its slot centred inside it.
TABLE_RESULT = (120, 31, 24)
# Where the client draws the player: the 49 by 70 block that vanilla paints black.
WINDOW = (26, 8, 49, 70)
# The arrows are painted into the vanilla textures: x, y, width, height.
INVENTORY_ARROW = (135, 29, 16, 13)
TABLE_ARROW = (90, 35, 22, 15)

WINDOW_BASE = (17, 19, 26, 255)
WINDOW_GRID = (24, 27, 36, 255)
WINDOW_SCAN = (14, 16, 21, 255)


def plate(image, x0, y0, x1, y1):
    """A pale strip behind a label the game draws in dark grey, so the grey reads on the dark panel."""
    rect(image, x0, y0, x1, y1, PLATE)
    rect(image, x0, y1, x1, y1, EDGE_DARK)


def slot_well(image, slot, fill=WELL):
    well(image, slot[0] - 1, slot[1] - 1, fill)


def ringed(image, slot, fill, ring):
    """A well with a coloured rim all the way round, for a slot that gives something out."""
    x, y = slot[0] - 1, slot[1] - 1
    rect(image, x, y, x + 17, y + 17, fill)
    for i in range(18):
        for px, py in ((x + i, y), (x + i, y + 17), (x, y + i), (x + 17, y + i)):
            image.putpixel((px, py), ring)


def arrow(image, box, body, edge):
    """A right pointing arrow filling box: a shaft, a head that narrows to a point, lit along the top and dark along the bottom."""
    x0, y0, w, h = box
    mid = (h - 1) // 2
    thick = 1 + 2 * max(1, h // 6)
    head = w - (h + 1) // 2 - 1
    mask = set()
    for c in range(w):
        half = thick // 2 if c < head else round(mid * (w - 1 - c) / (w - 1 - head))
        for r in range(mid - half, mid + half + 1):
            mask.add((c, r))
    # A soft shadow down and to the right, drawn first so the arrow covers it.
    for c, r in mask:
        if (c + 1, r + 1) not in mask:
            image.putpixel((x0 + c + 1, y0 + r + 1), (8, 9, 12, 255))
    for c, r in sorted(mask):
        colour = shade(body, 1.25) if (c, r - 1) not in mask else shade(body, 0.7) if (c, r + 1) not in mask else body
        image.putpixel((x0 + c, y0 + r), colour)
    # A thin amber glint down the middle of the shaft.
    for c in range(1, head):
        image.putpixel((x0 + c, y0 + mid), edge)


def window(image):
    """The block the game draws the player into, as a dark inset with a faint grid, scan lines, a glow on the floor and lit corners."""
    x0, y0, w, h = WINDOW
    for y in range(h):
        for x in range(w):
            colour = WINDOW_BASE
            if y % 2 == 1:
                colour = WINDOW_SCAN
            if x % 8 == 0 or y % 8 == 0:
                colour = WINDOW_GRID
            if y >= h - 12:
                colour = mix(colour, TEAL, 0.16 * (y - (h - 12)) / 11)
            image.putpixel((x0 + x, y0 + y), colour)
    rect(image, x0 - 1, y0 - 1, x0 + w, y0 - 1, OUTLINE)
    rect(image, x0 - 1, y0 - 1, x0 - 1, y0 + h, OUTLINE)
    rect(image, x0 - 1, y0 + h, x0 + w, y0 + h, EDGE_LIGHT)
    rect(image, x0 + w, y0 - 1, x0 + w, y0 + h, EDGE_LIGHT)
    for cx, cy, dx, dy in ((x0 + 1, y0 + 1, 1, 1), (x0 + w - 2, y0 + 1, -1, 1), (x0 + 1, y0 + h - 2, 1, -1), (x0 + w - 2, y0 + h - 2, -1, -1)):
        for i in range(4):
            image.putpixel((cx + i * dx, cy), AMBER_DIM)
            image.putpixel((cx, cy + i * dy), AMBER_DIM)


def player_rows(image, pack_tint=WELL):
    """The pack and the hotbar, the same on both screens: the hotbar is a darker well, with a rule between them."""
    for slot in PACK:
        slot_well(image, slot, pack_tint)
    rect(image, 6, 138, WIDTH - 7, 138, EDGE_DARK)
    rect(image, 6, 139, WIDTH - 7, 139, EDGE_LIGHT)
    for slot in HOTBAR:
        slot_well(image, slot, BAR)


def inventory_screen():
    """The player's own screen: armour column, the player window, off hand, the 2 by 2 grid with its arrow and result, then the pack and the hotbar."""
    image = frame(166)
    # No header band here: the window and the armour column use that space.
    rect(image, 4, 4, WIDTH - 5, 15, BODY)
    # The amber accent line runs between the top half and the pack.
    rect(image, 4, 80, WIDTH - 5, 80, AMBER_DIM)
    rect(image, 4, 80, 27, 80, AMBER)
    # The armour column sits on a darker rail.
    rect(image, 5, 5, 26, 79, shade(BODY, 0.8))
    rect(image, 5, 5, 26, 5, EDGE_DARK)
    rect(image, 5, 5, 5, 79, EDGE_DARK)
    rect(image, 5, 79, 26, 79, EDGE_LIGHT)
    window(image)
    for slot in INVENTORY_SLOTS['armour']:
        slot_well(image, slot, mix(WELL, PALE, 0.06))
    slot_well(image, INVENTORY_SLOTS['offhand'][0], mix(WELL, AMBER, 0.14))
    for slot in INVENTORY_SLOTS['craft']:
        slot_well(image, slot, mix(WELL, TEAL, 0.14))
    arrow(image, INVENTORY_ARROW, AMBER_DIM, AMBER)
    ringed(image, INVENTORY_SLOTS['result'][0], mix(WELL, AMBER, 0.2), AMBER_DIM)
    # "Crafting" is drawn by the game at 97, 8 in dark grey.
    plate(image, 95, 6, 139, 16)
    player_rows(image)
    return image


def table_screen():
    """The crafting table: the mod's header band with the title on a plate, the 3 by 3 grid, a big result well, the pack and the hotbar."""
    image = frame(166)
    # "Crafting" is drawn at 29, 6 and "Inventory" at 8, 72.
    plate(image, 27, 5, 71, 14)
    plate(image, 6, 71, 62, 81)
    for slot in TABLE_SLOTS['craft']:
        slot_well(image, slot, mix(WELL, TEAL, 0.14))
    arrow(image, TABLE_ARROW, AMBER_DIM, AMBER)
    x, y, size = TABLE_RESULT
    rect(image, x - 1, y - 1, x + size, y + size, mix(WELL, AMBER, 0.2))
    for i in range(size + 2):
        for px, py in ((x - 1 + i, y - 1), (x - 1 + i, y + size), (x - 1, y - 1 + i), (x + size, y - 1 + i)):
            image.putpixel((px, py), AMBER_DIM)
    # A lit lip inside the well, so the slot reads as set into it.
    rect(image, x, y, x + size - 1, y, WELL_DARK)
    rect(image, x, y, x, y + size - 1, WELL_DARK)
    player_rows(image)
    return image


def boxed(width, height, light, dark):
    """A small frame for sprites: outline, corners cut, a lit top left edge and a dark bottom right edge, body inside."""
    image = Image.new('RGBA', (width, height), BODY)
    rect(image, 0, 0, width - 1, 0, OUTLINE)
    rect(image, 0, height - 1, width - 1, height - 1, OUTLINE)
    rect(image, 0, 0, 0, height - 1, OUTLINE)
    rect(image, width - 1, 0, width - 1, height - 1, OUTLINE)
    rect(image, 1, 1, width - 2, 1, light)
    rect(image, 1, 1, 1, height - 2, light)
    rect(image, 1, height - 2, width - 2, height - 2, dark)
    rect(image, width - 2, 1, width - 2, height - 2, dark)
    for cx, cy, dx, dy in ((0, 0, 1, 1), (width - 1, 0, -1, 1), (0, height - 1, 1, -1), (width - 1, height - 1, -1, -1)):
        image.putpixel((cx, cy), CLEAR)
        image.putpixel((cx + dx, cy + dy), OUTLINE)
    return image


def effect_tile(ambient):
    """The tile behind an active effect in the inventory; ambient ones (from beacons) get an amber edge."""
    return boxed(32, 32, AMBER_DIM if ambient else EDGE_LIGHT, EDGE_DARK)


BOOK = [
    '..########..',
    '.#llllllllb.',
    '.#lLLLLLLlb.',
    '.#lLLLLLLlb.',
    '.#lLLLLLLlb.',
    '.#lLLLLLLlb.',
    '.#lLLLLLLlb.',
    '.#lllllllbb.',
    '.#ppppppppp.',
    '..########..',
]


def recipe_button(lit):
    """The recipe book button: a dark plate with a closed book, amber when the pointer is over it."""
    image = boxed(20, 18, AMBER if lit else EDGE_LIGHT, EDGE_DARK)
    cover = AMBER if lit else AMBER_DIM
    colours = {'#': OUTLINE, 'l': shade(cover, 1.15), 'L': cover, 'b': shade(cover, 0.6), 'p': PALE}
    for r, row in enumerate(BOOK):
        for c, ch in enumerate(row):
            if ch in colours:
                image.putpixel((4 + c, 4 + r), colours[ch])
    return image


# Empty slot hints: the ghost shown in an armour or off hand slot with nothing in it. Drawn lighter than vanilla's, which would vanish on a dark well.
GHOSTS = {
    'helmet': [
        '....########....', '...##########...', '..############..', '..############..', '..############..',
        '..###......###..', '..###......###..', '..###......###..',
    ],
    'chestplate': [
        '.####......####.', '.####......####.', '.##############.', '.##############.', '..############..', '..############..',
        '..############..', '..############..', '..############..', '...##########...',
    ],
    'leggings': [
        '..############..', '..############..', '..############..', '..############..', '..####....####..', '..####....####..',
        '..####....####..', '..####....####..', '..####....####..', '..####....####..',
    ],
    'boots': [
        '..####....####..', '..####....####..', '..####....####..', '..####....####..', '.#####....#####.', '.######..######.',
        '.######..######.',
    ],
    'shield': [
        '..############..', '..############..', '..############..', '..############..', '..############..', '...##########...',
        '...##########...', '....########....', '.....######.....', '......####......', '.......##.......',
    ],
}
GHOST = (122, 132, 158, 255)


def ghost(art):
    top = (16 - len(art)) // 2
    rows = ['.' * 16] * top + art + ['.' * 16] * (16 - top - len(art))
    return icon(GHOST, '\n'.join(rows))


def screen_sheet(image):
    """A vanilla screen texture is read from a 256 square sheet, with the window in its top left corner."""
    sheet_image = Image.new('RGBA', (256, 256), CLEAR)
    sheet_image.paste(image, (0, 0))
    return sheet_image


def write(path, image):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    image.save(path, optimize=False)


def write_json(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8', newline='\n') as out:
        json.dump(data, out, indent='\t', ensure_ascii=True)
        out.write('\n')


def nine_slice(width, height, border, stretch=False):
    scaling = {'type': 'nine_slice', 'width': width, 'height': height, 'border': border}
    if stretch:
        scaling['stretch_inner'] = True
    return {'gui': {'scaling': scaling}}


def glyphs():
    """Every panel and the character it is in the font. Framed menus, plain ones, the hub, the crafting grid and the research tree."""
    out = []
    for rows in range(1, 7):
        out.append((f'panel_{rows}', chr(0xE900 + rows), panel(rows, True)))
        out.append((f'plain_{rows}', chr(0xE910 + rows), panel(rows, False)))
    out.append(('hub', chr(0xE920), hub()))
    out.append(('craft', chr(0xE921), craft()))
    out.append(('research', chr(0xE922), research()))
    return out


def font(panels):
    advances = {}
    for bit in range(10):
        advances[chr(0xF210 + bit)] = 1 << bit
        advances[chr(0xF220 + bit)] = -(1 << bit)
    providers = [{'type': 'space', 'advances': advances}]
    for name, char, image in panels:
        assert image.width <= 256 and image.height <= 256, f'{name} is over the 256 texel limit'
        assert ASCENT <= image.height, f'{name} has an ascent over its height'
        providers.append({'type': 'bitmap', 'file': f'civilcraft:gui/{name}.png', 'ascent': ASCENT, 'height': image.height, 'chars': [char]})
    return {'providers': providers}


def sheet(folder, panels, icons):
    scale = 3
    wide = sum(image.width for _, _, image in panels[::2]) + 8 * len(panels)
    page = Image.new('RGBA', (max(wide, 17 * len(icons) + 8) * scale // 2, (230 + 230 + 40) * scale // 2), (60, 62, 70, 255))
    x = 4
    for name, _, image in panels:
        if name.startswith('panel_') or name in ('hub', 'craft', 'research'):
            page.paste(image, (x, 4), image)
            x += image.width + 6
    x = 4
    for name, image in icons:
        page.paste(image, (x, 236), image)
        x += 18
    page = page.resize((page.width * 2, page.height * 2), Image.NEAREST)
    os.makedirs(folder, exist_ok=True)
    page.save(os.path.join(folder, 'gui-sheet.png'))


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('--sheet', metavar='DIR')
    args = parser.parse_args()

    panels = glyphs()
    for name, _, image in panels:
        write(os.path.join(PANELS, f'{name}.png'), image)
    write_json(FONT, font(panels))

    icons = [(name, icon(colour, art)) for name, (colour, art) in sorted(ICON_ART.items())]
    icons.append(('pressed', pressed()))
    icons.append(('blank', Image.new('RGBA', (16, 16), CLEAR)))
    for name, image in icons:
        write(os.path.join(ICONS, f'{name}.png'), image)
        write_json(os.path.join(MODELS, f'{name}.json'), {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'civilcraft:item/gui/{name}'}})
        write_json(os.path.join(ITEMS, f'{name}.json'), {'model': {'type': 'minecraft:model', 'model': f'civilcraft:item/gui/{name}'}})

    background, frame_image = tooltip()
    write(os.path.join(TOOLTIP, 'panel_background.png'), background)
    write_json(os.path.join(TOOLTIP, 'panel_background.png.mcmeta'), nine_slice(100, 100, 9))
    write(os.path.join(TOOLTIP, 'panel_frame.png'), frame_image)
    write_json(os.path.join(TOOLTIP, 'panel_frame.png.mcmeta'), nine_slice(100, 100, 10, True))

    back, front = hover()
    write(os.path.join(HOVER, 'slot_highlight_back.png'), back)
    write_json(os.path.join(HOVER, 'slot_highlight_back.png.mcmeta'), nine_slice(24, 24, 4))
    write(os.path.join(HOVER, 'slot_highlight_front.png'), front)
    write_json(os.path.join(HOVER, 'slot_highlight_front.png.mcmeta'), nine_slice(24, 24, 4))

    write(os.path.join(CONTAINER, 'inventory.png'), screen_sheet(inventory_screen()))
    write(os.path.join(CONTAINER, 'crafting_table.png'), screen_sheet(table_screen()))
    write(os.path.join(SPRITES, 'container', 'inventory', 'effect_background.png'), effect_tile(False))
    write(os.path.join(SPRITES, 'container', 'inventory', 'effect_background_ambient.png'), effect_tile(True))
    for name in ('effect_background', 'effect_background_ambient'):
        write_json(os.path.join(SPRITES, 'container', 'inventory', f'{name}.png.mcmeta'), nine_slice(32, 32, 4))
    write(os.path.join(SPRITES, 'recipe_book', 'button.png'), recipe_button(False))
    write(os.path.join(SPRITES, 'recipe_book', 'button_highlighted.png'), recipe_button(True))
    for name, art in GHOSTS.items():
        write(os.path.join(SPRITES, 'container', 'slot', f'{name}.png'), ghost(art))

    if args.sheet:
        sheet(args.sheet, panels, icons)
    print(f'{len(panels)} panels, {len(icons)} icons, tooltip and hover frames')


if __name__ == '__main__':
    main()
