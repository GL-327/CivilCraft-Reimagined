"""Paints a set's pattern over its inventory icons. A chestplate, leggings or boots of a set shows as the vanilla leather piece in
the set's colour; this adds a third layer on top with the set's own marks, picked from the front of its worn textures (the chest
for the chestplate, the legs for the leggings, the feet for the boots). Only pixels well off the face's main colour are kept,
so the dyed leather still shows between them, and the outline of the piece stays as vanilla drew it.

    python tools/armor_icons.py     writes textures/item/armor_icon/<set>_<piece>.png and models/item/armor_icon/<set>_<piece>.json
Run it after tools/armor.py. It reads the vanilla leather icons from the Minecraft jar in the Loom cache.
"""

import glob
import io
import json
import os
import zipfile

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSETS = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'civilcraft')
WORN = os.path.join(ASSETS, 'textures', 'entity', 'equipment')
TEXTURES = os.path.join(ASSETS, 'textures', 'item', 'armor_icon')
MODELS = os.path.join(ASSETS, 'models', 'item', 'armor_icon')
PIECES = ('chestplate', 'leggings', 'boots')
FAR = 48


def leather(piece):
    for jar in sorted(glob.glob(os.path.join(ROOT, '.gradle', 'loom-cache', 'minecraftMaven', 'net', 'minecraft', 'minecraft-merged-*', '*', '*.jar'))):
        with zipfile.ZipFile(jar) as z:
            name = 'assets/minecraft/textures/item/leather_%s.png' % piece
            if name in z.namelist():
                return Image.open(io.BytesIO(z.read(name))).convert('RGBA')
    raise SystemExit('no Minecraft jar with leather textures in .gradle/loom-cache; build once first')


def face(sheet, x, y, w, h):
    return sheet.crop((x, y, x + w, y + h))


def pair(part):
    """A leg or foot front beside its mirror, the way both stand on the icon."""
    out = Image.new('RGBA', (part.width * 2, part.height))
    out.paste(part, (0, 0))
    out.paste(part.transpose(Image.FLIP_LEFT_RIGHT), (part.width, 0))
    return out


def sample(name, piece):
    first = Image.open(os.path.join(WORN, 'humanoid', name + '.png')).convert('RGBA')
    if piece == 'chestplate':
        return face(first, 20, 20, 8, 12)
    if piece == 'boots':
        return pair(face(first, 4, 27, 4, 5))
    second = os.path.join(WORN, 'humanoid_leggings', name + '.png')
    return pair(face(Image.open(second).convert('RGBA'), 4, 20, 4, 12)) if os.path.exists(second) else None


def median(img):
    pixels = [p[:3] for p in getattr(img, 'get_flattened_data', img.getdata)() if p[3] > 0]
    if not pixels:
        return None
    return tuple(sorted(c[i] for c in pixels)[len(pixels) // 2] for i in range(3))


def paint(base, src):
    w, h = base.size
    mask = [[base.getpixel((x, y))[3] > 0 for x in range(w)] for y in range(h)]
    inner = [(x, y) for y in range(1, h - 1) for x in range(1, w - 1)
             if mask[y][x] and mask[y - 1][x] and mask[y + 1][x] and mask[y][x - 1] and mask[y][x + 1]]
    mid = median(src)
    if not inner or mid is None:
        return None
    x0, x1 = min(p[0] for p in inner), max(p[0] for p in inner)
    y0, y1 = min(p[1] for p in inner), max(p[1] for p in inner)
    for far in (FAR, FAR // 2, FAR // 4):
        out = Image.new('RGBA', (w, h))
        kept = 0
        for x, y in inner:
            u = min(src.width - 1, (x - x0) * src.width // (x1 - x0 + 1))
            v = min(src.height - 1, (y - y0) * src.height // (y1 - y0 + 1))
            c = src.getpixel((u, v))
            if c[3] > 0 and sum((c[i] - mid[i]) ** 2 for i in range(3)) > far * far:
                out.putpixel((x, y), c[:3] + (255,))
                kept += 1
        if kept >= 6:
            return out
    return out


def main():
    os.makedirs(TEXTURES, exist_ok=True)
    os.makedirs(MODELS, exist_ok=True)
    bases = {piece: leather(piece) for piece in PIECES}
    count = 0
    for path in sorted(glob.glob(os.path.join(WORN, 'humanoid', '*.png'))):
        name = os.path.splitext(os.path.basename(path))[0]
        for piece in PIECES:
            src = sample(name, piece)
            icon = None if src is None else paint(bases[piece], src)
            if icon is None:
                continue
            key = '%s_%s' % (name, piece)
            icon.save(os.path.join(TEXTURES, key + '.png'))
            model = {'parent': 'minecraft:item/generated', 'textures': {
                'layer0': 'minecraft:item/leather_' + piece, 'layer1': 'minecraft:item/leather_%s_overlay' % piece,
                'layer2': 'civilcraft:item/armor_icon/' + key}}
            with open(os.path.join(MODELS, key + '.json'), 'w', newline='\n') as f:
                f.write(json.dumps(model, indent=2) + '\n')
            count += 1
    print('%d icons' % count)


if __name__ == '__main__':
    main()
