"""
M.I.C.A as pieces, placed and sized by the game's text shader (src/main/resources/assets/minecraft/shaders/core/text.vsh).

A font can hold no glyph bigger than 256 by 256, and every glyph has to reach the line of text, which kept her small. So each
picture of her is cut to what it paints, then into pieces of at most 256 by 256, and every piece is one glyph standing on the line
of text. Two nearly see-through pixels at each corner of a piece tell the shader where that corner belongs in her picture; the
text colour tells it her size and how far her part bobs. The shader then puts every corner where it belongs, so she can be drawn
at any size from half to three times her own, from one set of pictures and one font.

    corner pixel          red 202, green: x of the corner in her picture / 4, blue: y of the corner / 4, alpha 1
    the pixel beside it   red 203, green: y of the piece's other edge / 4,   blue: texels to a GUI pixel, alpha 1
"""
import json
import os

from PIL import Image

PIECE = 256
BASE = 0xF0000          # her pieces live in a private plane
COLUMNS = 16
CORNER_RED = 202
EDGE_RED = 203


def grid(density):
    """Pieces start and end on this many texels: whole GUI pixels at her own size, and a multiple of 4 for the marks."""
    step = int(round(density))
    return step if step % 4 == 0 else step * 4


def marked(piece, left, top, density):
    """The piece with its marks: for each corner, where that corner is in her picture, and where the piece's other edge is."""
    out = piece.copy()
    w, h = out.size
    right, bottom = left + w, top + h
    for x, y, u, v, other, inward in ((0, 0, left, top, bottom, 1), (0, h - 1, left, bottom, top, 1),
                                      (w - 1, h - 1, right, bottom, top, -1), (w - 1, 0, right, top, bottom, -1)):
        out.putpixel((x, y), (CORNER_RED, u // 4, v // 4, 1))
        out.putpixel((x + inward, y), (EDGE_RED, other // 4, int(round(density)), 1))
    return out


def write_pieces(name, parts, order):
    """
    One set of her in pieces, in the font civilcraft:name. Returns its entry for mica_stage.json: for each form of each part the
    number of its picture, and for each picture its pieces as [glyph, x, width], x and width in texels from the left of her tile.
    """
    import mica as m
    wide, tall = next(iter(parts.values())).size
    density = tall / float(m.GUI_TALL)
    step = grid(density)
    if tall // 4 > 255 or wide // 4 > 255:
        raise ValueError('%s: a tile of %dx%d is too big for the marks' % (name, wide, tall))
    folder = os.path.join(m.ROOT, 'assets', 'civilcraft', 'textures', 'mica', m.sprites(name))
    os.makedirs(folder, exist_ok=True)
    for old in os.listdir(folder):
        os.remove(os.path.join(folder, old))
    fonts = os.path.join(m.ROOT, 'assets', 'civilcraft', 'font')
    for old in os.listdir(fonts):
        if old.startswith(name + '_s') or old.startswith(name + '_p'):
            os.remove(os.path.join(fonts, old))
    numbers = {}
    pictures = []
    keys = sorted(parts, key=lambda key: (order.index(key[0]), key[1]))
    groups = {}
    count = 0
    for key in keys:
        picture = parts[key]
        if id(picture) in numbers:
            continue
        numbers[id(picture)] = len(pictures)
        listed = []
        pictures.append(listed)
        box = picture.getbbox()
        if box is None:
            continue
        x0, y0 = box[0] // step * step, box[1] // step * step
        x1, y1 = min(wide, -(-box[2] // step) * step), min(tall, -(-box[3] // step) * step)
        for top in range(y0, y1, PIECE):
            for left in range(x0, x1, PIECE):
                w, h = min(PIECE, x1 - left), min(PIECE, y1 - top)
                piece = picture.crop((left, top, left + w, top + h))
                if piece.getbbox() is None:
                    continue
                groups.setdefault((w, h), []).append((count, marked(piece, left, top, density)))
                listed.append([count, left, w])
                count += 1
    if count > 0xFFFD:
        raise ValueError('%s has %d pieces' % (name, count))
    advances = {}
    for i in range(m.SPACES):
        advances[chr(0xE000 + i)] = 1 << i
        advances[chr(0xE010 + i)] = -(1 << i)
    providers = [{'type': 'space', 'advances': advances}]
    for (w, h), members in sorted(groups.items()):
        rows = -(-len(members) // COLUMNS)
        cols = min(COLUMNS, len(members))
        sheet = Image.new('RGBA', (w * cols, h * rows), (0, 0, 0, 0))
        for i, (_, piece) in enumerate(members):
            sheet.paste(piece, (i % cols * w, i // cols * h))
        file = 'sheet_%d.png' % (len(providers) - 1)
        sheet.save(os.path.join(folder, file), optimize=True)
        # Every piece stands on the line of text, as a font asks; the shader moves it to its place.
        chars = []
        for row in range(rows):
            line = members[row * cols:(row + 1) * cols]
            chars.append(''.join(chr(BASE + n) for n, _ in line) + '\u0000' * (cols - len(line)))
        providers.append({'type': 'bitmap', 'file': 'civilcraft:mica/%s/%s' % (m.sprites(name), file), 'ascent': int(h / density),
                          'height': int(h / density), 'chars': chars})
    with m.text_file(os.path.join(fonts, name + '.json')) as out:
        json.dump({'providers': providers}, out, indent=1)
        out.write('\n')
    listed = {}
    for part_name, form_name in keys:
        listed.setdefault(part_name, {})[form_name] = numbers[id(parts[(part_name, form_name)])]
    return {'advance': int(0.5 + wide / density) + 1, 'lifts': list(m.LIFTS), 'order': [n for n in order if n in listed], 'density': density,
            'pieces': pictures, 'tint': {n: m.TINT[n] for n in order if n in m.TINT and n in listed},
            'group': {n: m.GROUP.get(n, 'head') for n in listed}, 'parts': listed}
