"""
Player skins for the custom mobs, built from their painted sheets, for the mannequin bodies (com.civilcraft.mobs.look.MobBody).

A skin is the game's 64x64 player skin: an opaque base and an outer layer that stands a little off the body. The base comes from
the mob's sheets (head, body and arms from the body sheet, legs from the legs sheet, the left limbs mirrored from the right).
The outer layer gives it depth: the hat, the boots, and the hems, cuffs, collars and belts doubled out from the base. Then it is
lit the way the game's own skins are drawn: tops light, bottoms and backs dark, a shadow down the outer edges of each face, a
little more colour and the grain of cloth.

    python tools/mob_skins.py                 writes textures/entity/mob_skin/NAME.png for every mob with sheets
    python tools/mob_skins.py --preview DIR   also draws every skin on a figure, front and back, on contact sheets
"""
import colorsys
import glob
import os
import sys
import zlib

import numpy as np
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
ASSETS = os.path.join(os.path.dirname(HERE), 'src', 'main', 'resources', 'assets', 'civilcraft')
OUT = os.path.join(ASSETS, 'textures', 'entity', 'mob_skin')


def faces(u, v, w, h, d):
    """The six faces of a box laid out the game's way, name -> (x, y, width, height)."""
    return {'top': (u + d, v, w, d), 'bottom': (u + d + w, v, w, d), 'right': (u, v + d, d, h), 'front': (u + d, v + d, w, h),
            'left': (u + d + w, v + d, d, h), 'back': (u + d + w + d, v + d, w, h)}


# (base, outer) corners of each part in the skin, and its box size.
PARTS = {
    'head': ((0, 0), (32, 0), (8, 8, 8)),
    'body': ((16, 16), (16, 32), (8, 12, 4)),
    'arm_r': ((40, 16), (40, 32), (4, 12, 4)),
    'arm_l': ((32, 48), (48, 48), (4, 12, 4)),
    'leg_r': ((0, 16), (0, 32), (4, 12, 4)),
    'leg_l': ((16, 48), (0, 48), (4, 12, 4)),
}
LIGHT = {'top': 1.04, 'bottom': 0.78, 'front': 1.0, 'right': 0.9, 'left': 0.9, 'back': 0.84}


def box(img, corner, size):
    w, h, d = size
    return {k: img[y:y + hh, x:x + ww].copy() for k, (x, y, ww, hh) in faces(corner[0], corner[1], w, h, d).items()}


def put(img, corner, size, parts):
    w, h, d = size
    for k, (x, y, ww, hh) in faces(corner[0], corner[1], w, h, d).items():
        img[y:y + hh, x:x + ww] = parts[k]


def mirror(parts):
    """The other side of the body: right and left swap and every face is flipped."""
    f = {k: v[:, ::-1].copy() for k, v in parts.items()}
    f['right'], f['left'] = f['left'], f['right']
    return f


def solid(face, fallback):
    """A base face has no holes: a clear pixel takes the colour of the nearest painted one in its row or column."""
    out = face.copy()
    shown = out[..., 3] > 0
    if not shown.any():
        out[...] = fallback
        return out
    h, w = shown.shape
    ys, xs = np.nonzero(shown)
    for y in range(h):
        for x in range(w):
            if not shown[y, x]:
                i = np.argmin((ys - y) ** 2 + (xs - x) ** 2)
                out[y, x] = out[ys[i], xs[i]]
    out[..., 3] = 255
    return out


def _noise(seed, x, y):
    return (zlib.crc32(b'%d:%d:%d' % (seed, x, y)) & 0xFFFF) / 65535.0


def lit(face, side, seed, ox, oy, outer=False):
    """Light, rounded edges, colour and grain on one face."""
    out = face.astype(np.float64)
    h, w = out.shape[:2]
    rgb = out[..., :3] / 255.0
    for y in range(h):
        for x in range(w):
            if out[y, x, 3] == 0:
                continue
            r, g, b = rgb[y, x]
            hh, l, s = colorsys.rgb_to_hls(r, g, b)
            k = LIGHT[side] * (1.05 if outer else 1.0)
            if side in ('front', 'back', 'right', 'left') and h >= 8:
                k *= 1.08 if y == 0 else 1.03 if y == 1 else 0.82 if y == h - 1 else 0.9 if y == h - 2 else 1.0
                if w >= 4 and x in (0, w - 1):
                    k *= 0.9
            n = _noise(seed, ox + x, oy + y)
            # Grain only where the colour runs on, so eyes, buttons and lines stay clean.
            same = sum(1 for dy, dx in ((0, 1), (0, -1), (1, 0), (-1, 0))
                       if 0 <= y + dy < h and 0 <= x + dx < w and (face[y + dy, x + dx, :3] == face[y, x, :3]).all())
            if same == 4:
                k *= 0.88 if n < 0.18 else 1.1 if n < 0.3 else 1.0
            # Light colours are lifted less, so nothing washes out to white.
            l = min(0.94, l * k) if k > 1 else l * k
            l = max(l, 0.0)
            s = min(1.0, s * 1.14 + (0.03 if k < 1 else 0))
            hh = (hh + (0.012 if k < 0.95 else -0.008 if k > 1.05 else 0)) % 1.0
            out[y, x, :3] = np.array(colorsys.hls_to_rgb(hh, l, s)) * 255.0
    return out.round().clip(0, 255).astype(np.uint8)


def band(parts, rows_top, rows_bottom):
    """The outer layer: the top and bottom rows of the four sides doubled out, the rest clear."""
    out = {k: np.zeros_like(v) for k, v in parts.items()}
    for k in ('front', 'back', 'right', 'left'):
        v = parts[k]
        if rows_top:
            out[k][:rows_top] = v[:rows_top]
        if rows_bottom:
            out[k][-rows_bottom:] = v[-rows_bottom:]
    return out


def over(base, top):
    """top laid over base where top is painted."""
    out = base.copy()
    m = top[..., 3] > 0
    out[m] = top[m]
    return out


def skin(name):
    body = np.asarray(Image.open(os.path.join(ASSETS, 'textures', 'entity', 'equipment', 'humanoid', 'mob', name + '.png')).convert('RGBA').resize((64, 32), Image.NEAREST))
    legs = np.asarray(Image.open(os.path.join(ASSETS, 'textures', 'entity', 'equipment', 'humanoid_leggings', 'mob', name + '.png')).convert('RGBA').resize((64, 32), Image.NEAREST))
    seed = zlib.crc32(name.encode())
    shown = np.concatenate([body[body[..., 3] > 0][:, :4], legs[legs[..., 3] > 0][:, :4]])
    fallback = np.median(shown, axis=0).astype(np.uint8) if len(shown) else np.array([90, 90, 90, 255], np.uint8)
    fallback[3] = 255
    out = np.zeros((64, 64, 4), np.uint8)
    head = box(body, (0, 0), (8, 8, 8))
    hat = box(body, (32, 0), (8, 8, 8))
    torso = box(body, (16, 16), (8, 12, 4))
    waist = box(legs, (16, 16), (8, 12, 4))
    arm = box(body, (40, 16), (4, 12, 4))
    leg = box(legs, (0, 16), (4, 12, 4))
    boot = box(body, (0, 16), (4, 12, 4))
    base = {
        'head': {k: solid(v, fallback) for k, v in head.items()},
        'body': {k: solid(over(waist[k], torso[k]), fallback) for k in torso},
        'arm_r': {k: solid(v, fallback) for k, v in arm.items()},
        'leg_r': {k: solid(over(leg[k], boot[k]) if not leg[k][..., 3].any() else leg[k], fallback) for k in leg},
    }
    outer = {
        'head': hat,
        'body': band(base['body'], 1, 2),
        'arm_r': band(base['arm_r'], 0, 2),
        'leg_r': {k: over(np.zeros_like(boot[k]), boot[k]) if boot[k][..., 3].any() and leg[k][..., 3].any() else band(base['leg_r'], 0, 2)[k] for k in boot},
    }
    base['arm_l'], outer['arm_l'] = mirror(base['arm_r']), mirror(outer['arm_r'])
    base['leg_l'], outer['leg_l'] = mirror(base['leg_r']), mirror(outer['leg_r'])
    for part, (b, o, size) in PARTS.items():
        w, h, d = size
        lay = faces(0, 0, w, h, d)
        put(out, b, size, {k: lit(base[part][k], k, seed, b[0] + lay[k][0], b[1] + lay[k][1]) for k in lay})
        put(out, o, size, {k: lit(outer[part][k], k, seed + 1, o[0] + lay[k][0], o[1] + lay[k][1], True) for k in lay})
    return Image.fromarray(out, 'RGBA')


def names():
    return sorted(os.path.basename(p)[:-4] for p in glob.glob(os.path.join(ASSETS, 'textures', 'entity', 'equipment', 'humanoid', 'mob', '*.png'))
                  if os.path.isfile(os.path.join(ASSETS, 'textures', 'entity', 'equipment', 'humanoid_leggings', 'mob', os.path.basename(p))))


def figure(img, size=300):
    """A rough look at a skin on a body, front and back, outer layer included, for the contact sheets."""
    sys.path.insert(0, HERE)
    import armor
    s = np.asarray(img)
    first = s[:32].copy()
    # The outer layer drawn over the base so the sheets show it.
    for part, (b, o, sz) in PARTS.items():
        if part in ('head',):
            continue
        w, h, d = sz
        if b[1] >= 32:
            continue
        ob = box(s, o, sz)
        bb = box(s, b, sz)
        put(first, b, sz, {k: over(bb[k], ob[k]) for k in bb})
    second = np.zeros((32, 64, 4), np.uint8)
    return armor.portrait(Image.fromarray(first, 'RGBA'), Image.fromarray(second, 'RGBA'), size)


if __name__ == '__main__':
    os.makedirs(OUT, exist_ok=True)
    made = []
    for name in names():
        img = skin(name)
        img.save(os.path.join(OUT, name + '.png'), optimize=True)
        made.append((name, img))
    print('wrote', len(made), 'skins to', OUT)
    if len(sys.argv) == 3 and sys.argv[1] == '--preview':
        import preview as pv
        os.makedirs(sys.argv[2], exist_ok=True)
        for start in range(0, len(made), 20):
            part = made[start:start + 20]
            pv.sheet([figure(img) for _, img in part], 5, [n for n, _ in part]).save(os.path.join(sys.argv[2], 'skins_%02d.png' % (start // 20)))
        print('sheets in', sys.argv[2])
