"""
A finish over a mob's painted sheets in the manner of the game's own mob skins, so a look reads as worn cloth, leather and skin
instead of flat blocks. Every mob keeps its own design and colours: the finish only adds what the game's own skins have.

  - Flat runs of one colour get a sparse speckle a shade lighter or darker, the grain every texture in the game has.
  - A tall face is lit from above: its top row a touch lighter, its two bottom rows darker, as cloth gathers shadow at a hem.
  - Tops of boxes a touch lighter, bottoms and backs darker.

Details are left as they are: a pixel is only speckled when it and its four neighbours are the same colour, so eyes, buttons,
stripes and outlines never change. Everything is worked out from where a pixel is and the mob's name, so painting a look again
gives the same pixels.

    python tools/mob_finish.py --preview DIR      before and after of every mob on contact sheets, writes nothing
    python tools/mob_finish.py                    finishes every mob sheet in the resource pack once (already finished ones are skipped)
"""
import colorsys
import glob
import os
import sys
import zlib

import numpy as np
from PIL import Image, PngImagePlugin

HERE = os.path.dirname(os.path.abspath(__file__))
ASSETS = os.path.join(os.path.dirname(HERE), 'src', 'main', 'resources', 'assets', 'civilcraft')
MARK = 'civilcraft-finish'
SPECKLE = 0.34


def _box(label, u, v, w, h, d):
    return [(label, 'top', u + d, v, w, d), (label, 'bottom', u + d + w, v, w, d), (label, 'right', u, v + d, d, h),
            (label, 'front', u + d, v + d, w, h), (label, 'left', u + d + w, v + d, d, h), (label, 'back', u + d + w + d, v + d, w, h)]


FACES = {
    'body': _box('head', 0, 0, 8, 8, 8) + _box('hat', 32, 0, 8, 8, 8) + _box('boot', 0, 16, 4, 12, 4) + _box('body', 16, 16, 8, 12, 4)
    + _box('arm', 40, 16, 4, 12, 4),
    'legs': _box('leg', 0, 16, 4, 12, 4) + _box('waist', 16, 16, 8, 12, 4),
}
SIDE = {'top': 1.06, 'bottom': 0.84, 'back': 0.94, 'right': 1.0, 'left': 1.0, 'front': 1.0}


def _noise(seed, x, y):
    return (zlib.crc32(b'%d:%d:%d' % (seed, x, y)) & 0xFFFF) / 65535.0


def _shade(rgb, factor):
    """The same colour lighter or darker the way paint is: hue held, a little cooler going dark and warmer going light."""
    h, l, s = colorsys.rgb_to_hls(*(rgb / 255.0))
    l = min(1.0, max(0.0, l * factor))
    if factor < 1:
        s = min(1.0, s * 1.06)
    return np.array(colorsys.hls_to_rgb(h, l, s)) * 255.0


def _speckle(px, mask, seed, strength):
    """Flat interiors only: a pixel the same colour as its four neighbours may turn a shade lighter or darker."""
    h, w = mask.shape
    out = px.copy()
    for y in range(1, h - 1):
        for x in range(1, w - 1):
            if not mask[y, x] or not (mask[y - 1, x] and mask[y + 1, x] and mask[y, x - 1] and mask[y, x + 1]):
                continue
            c = px[y, x, :3]
            if any((px[yy, xx, :3] != c).any() for yy, xx in ((y - 1, x), (y + 1, x), (y, x - 1), (y, x + 1))):
                continue
            n = _noise(seed, x, y)
            if n < strength * 0.6:
                out[y, x, :3] = _shade(c.astype(float), 0.86)
            elif n < strength:
                out[y, x, :3] = _shade(c.astype(float), 1.1)
    return out


def _folds(face, seen, seed, u, v):
    """Cloth hangs in folds: a few short darker runs down a tall face, on its plain parts only."""
    h, w = seen.shape
    for x in range(1, w - 1):
        if _noise(seed + 7, u + x, v) > 0.34:
            continue
        top = int(_noise(seed + 11, u + x, v) * max(1, h - 4))
        for y in range(top, min(h - 1, top + 3 + int(_noise(seed + 13, u + x, v) * 4))):
            if seen[y, x] and (face[y, x, :3] == face[y, x - 1, :3]).all() or seen[y, x] and (face[y, x, :3] == face[y, x + 1, :3]).all():
                face[y, x, :3] *= 0.9


def finish(image, kind, name):
    """kind is body, legs or head. Returns a new image; one already finished comes back unchanged."""
    if image.info.get(MARK):
        return image
    px = np.asarray(image.convert('RGBA')).astype(np.float64)
    scale = px.shape[1] // 64 or 1
    seed = zlib.crc32(name.encode())
    shown = px[..., 3] > 0
    out = _speckle(px, shown, seed, SPECKLE if kind != 'head' else SPECKLE * 0.75)
    for label, side, u, v, w, h in FACES.get(kind, []):
        u, v, w, h = u * scale, v * scale, w * scale, h * scale
        face = out[v:v + h, u:u + w]
        seen = shown[v:v + h, u:u + w]
        if not seen.any():
            continue
        if label in ('body', 'arm', 'leg', 'waist', 'boot') and side in ('front', 'back', 'right', 'left') and h >= 8 * scale:
            _folds(face, seen, seed, u, v)
        face[..., :3] *= SIDE[side]
        if side in ('front', 'back', 'right', 'left') and h >= 8 * scale:
            if label != 'head':
                face[:scale, :, :3] *= 1.05
            face[-scale:, :, :3] *= 0.86 if label != 'head' else 0.92
            if label != 'head':
                face[-2 * scale:-scale, :, :3] *= 0.94
    out[..., :3] = out[..., :3].clip(0, 255)
    out[~shown] = px[~shown]
    result = Image.fromarray(out.round().astype(np.uint8), 'RGBA')
    result.info[MARK] = '1'
    return result


def save(image, path):
    info = PngImagePlugin.PngInfo()
    info.add_text(MARK, '1')
    image.save(path, pnginfo=info, optimize=True)


def kind_of(path):
    p = path.replace('\\', '/')
    if '/equipment/humanoid/mob/' in p:
        return 'body'
    if '/equipment/humanoid_leggings/mob/' in p:
        return 'legs'
    if '/item/mob/' in p and p.endswith('_head.png'):
        return 'head'
    return None


def sheets():
    found = []
    for pattern in ('textures/entity/equipment/humanoid/mob/*.png', 'textures/entity/equipment/humanoid_leggings/mob/*.png', 'textures/item/mob/*_head.png'):
        found += sorted(glob.glob(os.path.join(ASSETS, pattern)))
    return found


def name_of(path):
    return os.path.basename(path)[:-4].removesuffix('_head')


def preview(folder):
    sys.path.insert(0, HERE)
    import armor
    os.makedirs(folder, exist_ok=True)
    tiles, labels = [], []
    for path in sheets():
        if kind_of(path) != 'body':
            continue
        name = name_of(path)
        legs = path.replace('/humanoid/', '/humanoid_leggings/').replace('\\humanoid\\', '\\humanoid_leggings\\')
        first, second = Image.open(path).convert('RGBA'), Image.open(legs).convert('RGBA')
        for a, b in ((first, second), (finish(Image.open(path), 'body', name), finish(Image.open(legs), 'legs', name))):
            tiles.append(armor.portrait(a, b, 300))
        labels += [name, 'finished']
    import preview as pv
    for start in range(0, len(tiles), 24):
        pv.sheet(tiles[start:start + 24], 6, labels[start:start + 24]).save(os.path.join(folder, 'finish_%02d.png' % (start // 24)))
    print(len(labels) // 2, 'mobs on', (len(tiles) + 23) // 24, 'sheets in', folder)


if __name__ == '__main__':
    if len(sys.argv) == 3 and sys.argv[1] == '--preview':
        preview(sys.argv[2])
    elif len(sys.argv) == 1:
        count = 0
        for path in sheets():
            image = Image.open(path)
            if not image.info.get(MARK):
                save(finish(image, kind_of(path), name_of(path)), path)
                count += 1
        print('finished', count, 'sheets')
    else:
        print(__doc__)
