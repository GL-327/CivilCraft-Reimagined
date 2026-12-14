"""Pattern gear armour icons: vanilla's iron armour, with the iron recoloured from each material's own block texture.
The weapons and tools are 3D models (tools/models_pattern.py). The darkest iron tone becomes a dark outline in the material's colour."""

import colorsys

from flat import icon
from pattern_mats import MATS, STAMP, accent, block, vanilla

PIECES = ('helmet', 'chestplate', 'leggings', 'boots')
METAL = 'ABCDEF'
WOOD = 'abcdefghij'


def _hex(c):
    return '%02X%02X%02X' % c[:3]


def _template(piece):
    """The vanilla iron piece as rows: metal by brightness rank (A lightest, F the outline), wood by its own colours."""
    img = vanilla('item/iron_' + piece)
    px = [[img.getpixel((x, y)) for x in range(16)] for y in range(16)]

    def grey(c):
        return colorsys.rgb_to_hsv(*(v / 255 for v in c[:3]))[1] < 0.2

    greys = sorted({c[:3] for row in px for c in row if c[3] > 0 and grey(c)}, key=lambda c: -sum(c))
    woods = sorted({c[:3] for row in px for c in row if c[3] > 0 and not grey(c)}, key=lambda c: -sum(c))
    if len(woods) > len(WOOD):
        raise ValueError('iron_%s has %d handle colours' % (piece, len(woods)))
    rank = {}
    for k, c in enumerate(greys):
        rank[c] = 5 if k == len(greys) - 1 else round(k * 4 / max(1, len(greys) - 2))
    rows = []
    for row in px:
        line = ''
        for c in row:
            if c[3] == 0:
                line += '.'
            elif grey(c):
                line += METAL[rank[c[:3]]]
            else:
                line += WOOD[woods.index(c[:3])]
        rows.append(line)
    return rows, [_hex(c) for c in woods]


def _metal(name):
    tones, _ = block(name)
    dark = tuple(int(tones[-1][i:i + 2], 16) * 45 // 100 for i in (0, 2, 4))
    return tones + [_hex(dark)]


TEMPLATES = {piece: _template(piece) for piece in PIECES}


def _pieces(rows):
    """The separate drawn parts of an icon (a pair of boots is two), as lists of (x, y)."""
    seen, parts = set(), []
    for y0, row in enumerate(rows):
        for x0, char in enumerate(row):
            if char == '.' or (x0, y0) in seen:
                continue
            todo, part = [(x0, y0)], []
            seen.add((x0, y0))
            while todo:
                x, y = todo.pop()
                part.append((x, y))
                for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    a, b = x + dx, y + dy
                    if 0 <= a < 16 and 0 <= b < 16 and rows[b][a] != '.' and (a, b) not in seen:
                        seen.add((a, b))
                        todo.append((a, b))
            parts.append(part)
    return [part for part in parts if len(part) > 12]


def _stamped(rows, name):
    """The set's stamp pressed into the metal at the middle of each part, a glyph on one set and its negative on the next, in an accent colour that stands off the metal."""
    glyph, negative = STAMP[name]
    glyph = glyph.split('|')
    out = [list(row) for row in rows]
    for part in _pieces(rows):
        cx = round(sum(p[0] for p in part) / len(part))
        cy = round(sum(p[1] for p in part) / len(part))
        for gy in range(7):
            for gx in range(7):
                # The 5 by 5 glyph stretched to 7 by 7, so a stamp covers most of a chestplate.
                cell = glyph[gy * 5 // 7][gx * 5 // 7]
                x, y = cx + gx - 3, cy + gy - 3
                if (cell == '#') != negative and 0 <= x < 16 and 0 <= y < 16 and rows[y][x] in 'ABCDE':
                    out[y][x] = 'S'
    return [''.join(row) for row in out]


def _grained(rows, grid):
    """The piece with the material's own block grain pressed into its metal: each metal pixel moves up or down the ramp by how
    bright the block is at that spot, so bone shows streaks, hay straw and quartz a faint cloud, and no two sets share a drawing."""
    out = []
    for y, row in enumerate(rows):
        line = ''
        for x, char in enumerate(row):
            if char in 'ABCDE':
                line += METAL[max(0, min(4, 'ABCDE'.index(char) + grid[y][x] - 2))]
            else:
                line += char
        out.append(line)
    return out


for _name in MATS:
    _metal_tones = ','.join(_metal(_name))
    _grid = block(_name)[1]
    for _piece, (_rows, _woods) in TEMPLATES.items():
        _rows = _stamped(_grained(_rows, _grid), _name)
        _spec = METAL + '=' + _metal_tones + ' S=' + accent(_name)
        if _woods:
            _spec += ' ' + WOOD[:len(_woods)] + '=' + ','.join(_woods)
        icon(_name + '_' + _piece, _spec, _rows)
