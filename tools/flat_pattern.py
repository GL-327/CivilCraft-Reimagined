"""Pattern gear icons: vanilla's iron sword, tools and armour, with the iron recoloured from each material's own block texture.
The wooden handles stay as vanilla drew them; the darkest iron tone becomes a dark outline in the material's colour."""

import colorsys

from flat import icon
from pattern_mats import MATS, block, vanilla

PIECES = ('helmet', 'chestplate', 'leggings', 'boots', 'sword', 'axe', 'pickaxe', 'shovel', 'hoe')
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

for _name in MATS:
    _metal_tones = ','.join(_metal(_name))
    for _piece, (_rows, _woods) in TEMPLATES.items():
        _spec = METAL + '=' + _metal_tones
        if _woods:
            _spec += ' ' + WOOD[:len(_woods)] + '=' + ','.join(_woods)
        icon(_name + '_' + _piece, _spec, _rows)
