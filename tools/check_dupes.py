"""Finds item textures that look like each other, and items whose models share a texture.

    python tools/check_dupes.py                 list the groups and exit 1 if there are any
    python tools/check_dupes.py --sheet DIR     also draw a contact sheet per group into DIR (before and after a fix)
    python tools/check_dupes.py --dist 40       change how far a colour may sit from its twin (default 36)

A group is textures that are
  identical     the same bytes or the same pixels,
  twin          the same silhouette (alpha mask) with at least 90 percent of the opaque pixels within a small colour distance
                of the other once both are turned to the same hue (a recolour), or
  shared        different items whose models point at the same texture file.
Armour icons (armor_icon/) are a deliberate family: a piece may share a palette with another set but never its silhouette, so
they are checked only against their own kind and the check ignores the colour shift for them (silhouette plus pixels only).
The ui icons under gui/ and the materials under mat/ are not item art and are skipped.
"""

import colorsys
import glob
import hashlib
import json
import os
import sys

import numpy as np
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSETS = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'civilcraft')
TEX = os.path.join(ASSETS, 'textures', 'item')
MODELS = os.path.join(ASSETS, 'models', 'item')
FOLDERS = ('flat', 'armor_icon', 'head')
# Families drawn on purpose as one shape in several colours: each heartstone tier reads the same from one family to the next.
FAMILIES = ('heartstone',)


def load():
    out = {}
    for folder in FOLDERS:
        for path in sorted(glob.glob(os.path.join(TEX, folder, '*.png'))):
            image = Image.open(path).convert('RGBA')
            name = os.path.basename(path)[:-4]
            if folder == 'head' and not os.path.exists(os.path.join(MODELS, name + '_helmet.json')):
                continue  # a set without a helmet never shows its head model
            out[folder + '/' + name] = np.asarray(image)
    return out


def grey(a):
    """A copy with the hue taken out, keeping lightness and a little of the saturation, so a recolour compares equal."""
    rgb = a[:, :, :3].astype(float) / 255
    mx, mn = rgb.max(axis=2), rgb.min(axis=2)
    return np.dstack([(mx + mn) / 2 * 255, (mx - mn) * 255 * 0.5])


def twins(a, b, dist):
    if a.shape != b.shape:
        return False
    ma, mb = a[:, :, 3] > 0, b[:, :, 3] > 0
    if not np.array_equal(ma, mb) or ma.sum() < 12:
        return False
    ga, gb = grey(a)[ma], grey(b)[mb]
    near = (np.abs(ga - gb).max(axis=1) <= dist * 0.5) | (np.abs(a[ma][:, :3].astype(int) - b[mb][:, :3].astype(int)).max(axis=1) <= dist)
    return near.mean() >= 0.9


def groups(dist=36):
    tex = load()
    names = sorted(tex)
    found = []
    # Exact: the pixels, not the file bytes, so a re-saved copy counts.
    by_pixels = {}
    for n in names:
        by_pixels.setdefault(hashlib.md5(tex[n].tobytes() + str(tex[n].shape).encode()).hexdigest(), []).append(n)
    for g in by_pixels.values():
        g = [n for n in g if not any(word in n for word in FAMILIES)]
        if len(g) > 1 and tex[g[0]][:, :, 3].any():
            found.append(('identical', g))
    taken = {n for _, g in found for n in g}
    # Same silhouette, recoloured: union by pairs inside each silhouette bucket.
    by_mask = {}
    for n in names:
        if n in taken or not tex[n][:, :, 3].any() or any(word in n for word in FAMILIES):
            continue
        by_mask.setdefault(hashlib.md5((tex[n][:, :, 3] > 0).tobytes() + str(tex[n].shape).encode()).hexdigest(), []).append(n)
    for bucket in by_mask.values():
        left = list(bucket)
        while left:
            first = left.pop(0)
            same = [first] + [n for n in left if twins(tex[first], tex[n], dist)]
            left = [n for n in left if n not in same]
            if len(same) > 1:
                found.append(('twin', same))
    # Models that share a texture.
    users = {}
    for path in glob.glob(os.path.join(MODELS, '**', '*.json'), recursive=True):
        rel = os.path.relpath(path, MODELS).replace('\\', '/')[:-5]
        if rel.startswith(('gui/', 'armor_icon/', 'fx/')) or '/held/' in '/' + rel:
            continue
        data = json.load(open(path, encoding='utf-8'))
        for ref in set(data.get('textures', {}).values()):
            if ref.startswith('civilcraft:item/') and not ref.startswith('civilcraft:item/mat/'):
                users.setdefault(ref, set()).add(rel)
    for ref, who in sorted(users.items()):
        if len(who) > 1:
            found.append(('shared ' + ref.split('item/')[-1], sorted(who)))
    return found, tex


def borrowed():
    """(item id, the flat icon its model points at) for every item that shows another item's icon. Read from the Java sources."""
    import re
    out = []
    for path in glob.glob(os.path.join(ROOT, 'src', 'main', 'java', '**', '*.java'), recursive=True):
        for statement in open(path, encoding='utf-8').read().split(';'):
            m = re.search(r'(?:plainDrop|\bdrop|\blot|CustomItem\.of)\(\s*"([a-z0-9_]+)"', statement)
            model = re.search(r'\.model\("(?:flat/)?([a-z0-9_]+)"\)', statement)
            if m and model and m.group(1) != model.group(1):
                out.append((m.group(1), model.group(1), os.path.basename(path)))
    return sorted(set(out))


def icon_of(name, fallback):
    """The picture of an item: its flat icon, or its 3D model drawn the way the inventory shows it, or the fallback's."""
    path = os.path.join(TEX, 'flat', name + '.png')
    if os.path.exists(path):
        return Image.open(path).convert('RGBA')
    model = os.path.join(MODELS, name + '.json')
    if os.path.exists(model):
        import preview
        sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
        data = json.load(open(model, encoding='utf-8'))
        gui = data['display']['gui']
        quads = preview.model_quads(data, preview.Textures())
        return preview.render(quads, preview.display_matrix(gui['rotation']), size=128, scale=128 / 16 * gui['scale'][0],
                              shift=(gui['translation'][0] * 8, gui['translation'][1] * 8))
    return icon_of(fallback, fallback) if name != fallback else Image.new('RGBA', (16, 16))


def borrowed_sheet(folder):
    """One sheet of every borrowing pair: the icon the item points at, then what the item itself has (the same icon again while
    it has none of its own)."""
    from PIL import ImageDraw
    pairs = borrowed()
    tile = 96
    board = Image.new('RGBA', (2 * (tile + 10) + 150, len(pairs) * (tile + 6) + 6), (139, 139, 139, 255))
    draw = ImageDraw.Draw(board)
    for row, (item, icon, _) in enumerate(pairs):
        for col, name in enumerate((icon, item)):
            im = icon_of(name, icon).resize((tile, tile), Image.NEAREST)
            board.alpha_composite(im, (4 + col * (tile + 6), 4 + row * (tile + 6)))
        draw.text((2 * (tile + 6) + 10, row * (tile + 6) + tile // 2), '%s\nuses %s' % (item, icon), fill=(20, 20, 20, 255))
    os.makedirs(folder, exist_ok=True)
    board.save(os.path.join(folder, 'borrowed.png'))


def sheet(found, tex, folder, tag):
    os.makedirs(folder, exist_ok=True)
    for i, (kind, names) in enumerate(found):
        shown = [n for n in names if n in tex]
        if not shown:
            continue
        tile = 96
        board = Image.new('RGBA', (len(shown) * (tile + 8) + 8, tile + 8), (139, 139, 139, 255))
        for k, n in enumerate(shown):
            im = Image.fromarray(tex[n], 'RGBA')
            im = im.resize((tile, tile), Image.NEAREST)
            board.alpha_composite(im, (8 + k * (tile + 8), 4))
        board.save(os.path.join(folder, '%s_%02d_%s.png' % (tag, i, shown[0].split('/')[-1])))


if __name__ == '__main__':
    dist = 36
    if '--dist' in sys.argv:
        dist = int(sys.argv[sys.argv.index('--dist') + 1])
    found, tex = groups(dist)
    # Items that borrow another item's icon. With an icon of its own already drawn the item only needs its Java pointed at it.
    todo = []
    for item, icon, where in borrowed():
        if os.path.exists(os.path.join(TEX, 'flat', item + '.png')) or os.path.exists(os.path.join(MODELS, item + '.json')):
            todo.append((item, icon, where))
        else:
            found.append(('borrowed', ['flat/' + icon, item + ' (no icon of its own)']))
    for kind, names in found:
        print('%-10s %s' % (kind.split(' ')[0], ', '.join(names)))
    if '--sheet' in sys.argv:
        folder = sys.argv[sys.argv.index('--sheet') + 1]
        sheet([f for f in found if f[0] != 'borrowed'], tex, folder, 'group')
        borrowed_sheet(folder)
    for item, icon, where in todo:
        print('repoint    %s: model "%s" in %s should be "%s"' % (item, icon, where, item if os.path.exists(os.path.join(MODELS, item + '.json')) else 'flat/' + item))
    print('%d groups, %d items, %d models to repoint in Java' % (len(found), sum(len(n) for _, n in found), len(todo)))
    sys.exit(1 if found else 0)
