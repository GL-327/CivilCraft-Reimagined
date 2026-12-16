"""Checks that every held item model points its far end forward in third person, the way a vanilla sword does.

    python tools/check_holds.py            list the flagged models and exit 1 if there are any
    python tools/check_holds.py --all      list every long model with its numbers

For each model under models/item that has geometry and a held style thirdperson_righthand (and its child under held/, which
replaces the hold), the script finds the grip (the point the transform puts on the hand) and the point of the model farthest
from it, turns that offset with the display rotation and looks at it in the third person frame: x across the body, y forward,
z up. Flagged when the far end points behind (y below -0.1) or across (more than 0.75 of the length sideways). Flat textures are checked too: a weapon or tool drawn with the grip at the top or on the right.
"""

import glob
import json
import math
import os
import re
import sys

import numpy as np

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from models import display_matrix  # noqa: E402

ASSETS = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), 'src', 'main', 'resources', 'assets', 'civilcraft')
MODELS = os.path.join(ASSETS, 'models', 'item')


def rot(axis, degrees):
    c, s = math.cos(math.radians(degrees)), math.sin(math.radians(degrees))
    if axis == 'x':
        return np.array([[1, 0, 0], [0, c, -s], [0, s, c]])
    if axis == 'y':
        return np.array([[c, 0, s], [0, 1, 0], [-s, 0, c]])
    return np.array([[c, -s, 0], [s, c, 0], [0, 0, 1]])


def points(data):
    every = []
    for e in data['elements']:
        lo, hi = e['from'], e['to']
        c = np.array([[x, y, z] for x in (lo[0], hi[0]) for y in (lo[1], hi[1]) for z in (lo[2], hi[2])], dtype=float)
        r = e.get('rotation')
        if r and 'axis' in r:
            o = np.array(r['origin'], dtype=float)
            c = (rot(r['axis'], r['angle']) @ (c - o).T).T + o
        every.append(c)
    return np.concatenate(every)


def far_end(pts, rotation):
    """Direction the working end points in the display frame, as a unit vector. Models are built upright with the grip at
    the bottom, so the working end is the point farthest from the middle of the bottom. For a sword that is the tip, for a
    hoe or a scythe it is the tip of the blade, so a blade that sweeps backward shows up. A model whose longest run is not y
    (a pickaxe lying on its side) counts from the middle of its lower end along y all the same."""
    r = display_matrix(rotation)
    base = np.array([pts[:, 0].mean(), pts[:, 1].min(), pts[:, 2].mean()])
    base[0] = 8.0
    base[2] = 8.0
    far = pts[np.argmax(np.linalg.norm(pts - base, axis=1))]
    d = r @ (far - base)
    return d / np.linalg.norm(d)


def models():
    """(name, points, third person display dict) for every model with geometry and a held hold."""
    out = []
    for path in sorted(glob.glob(os.path.join(MODELS, '*.json'))):
        name = os.path.basename(path)[:-5]
        data = json.load(open(path, encoding='utf-8'))
        if 'elements' not in data or 'thirdperson_righthand' not in data.get('display', {}):
            continue
        display = dict(data['display'])
        held = os.path.join(MODELS, 'held', name + '.json')
        if os.path.exists(held):
            display.update(json.load(open(held, encoding='utf-8')).get('display', {}))
        out.append((name, points(data), display))
    return out


def check_models(show_all):
    bad = []
    for name, pts, display in models():
        if display['thirdperson_righthand']['rotation'][1] != -90:
            continue  # a small thing carried like a block has no front
        extent = pts.max(axis=0) - pts.min(axis=0)
        if extent.max() < 12 or extent.max() < 1.5 * np.sort(extent)[1]:
            continue  # not elongated: a held orb or a case has no front
        rows = []
        for side in ('right',):  # the client mirrors the left hand from the same numbers
            t = display['thirdperson_' + side + 'hand']
            d = far_end(pts, t['rotation'])
            rows.append((side, d))
        flag = any(d[1] < -0.1 or abs(d[0]) > 0.75 for _, d in rows)
        if flag:
            bad.append(name)
        if flag or show_all:
            d = rows[0][1]
            print('%-6s %-34s far end x %+.2f y %+.2f z %+.2f' % ('FLAG' if flag else 'ok', name, d[0], d[1], d[2]))
    return bad


HANDLE_MATS = ('wrap_', 'leather_', 'wood_', 'cloth_', 'enamel_', 'hay', 'wrap')


def check_grips(show_all):
    """The semantic test: which end of the model is the grip, and is the hand on it?
    A stretch of the long axis is handle-like where an element covers it that is thin (under 3 across) or made of a wrapped,
    leather, wood or cloth material. The grip end is the end of the model with more handle-like cover in its outer 30 percent.
    The hand is the point of the model the third person transform puts on the hand. A model is flagged when the hand is not on
    a handle-like stretch, or sits in the half of the model nearer its non-grip end while that half has none, which is what
    holding a blade by its plain wide end looks like. Things carried like blocks (no turn of -90) and short ones are skipped."""
    from models import HAND
    bad = []
    for name, pts, display in models():
        t = display['thirdperson_righthand']
        if t['rotation'][1] != -90:
            continue
        data = json.load(open(os.path.join(MODELS, name + '.json'), encoding='utf-8'))
        extent = pts.max(axis=0) - pts.min(axis=0)
        axis = int(np.argmax(extent))
        lo, hi = pts[:, axis].min(), pts[:, axis].max()
        if hi - lo < 14:
            continue
        slots = data.get('textures', {})
        spans = []
        for e in data['elements']:
            face = next(iter(e['faces'].values()))['texture'].lstrip('#')
            material = slots.get(face, '').split('/')[-1]
            across = max(e['to'][k] - e['from'][k] for k in range(3) if k != axis)
            handle = across < 3.0 or material.startswith(HANDLE_MATS)
            spans.append((e['from'][axis], e['to'][axis], handle))

        def cover(a, b):
            return sum(max(0.0, min(y, b) - max(x, a)) for x, y, h in spans if h) / max(b - a, 1e-6)
        reach = 0.3 * (hi - lo)
        low, high = cover(lo, lo + reach), cover(hi - reach, hi)
        r = display_matrix(t['rotation'])
        hand = r.T @ ((np.array([HAND[0], HAND[1], 0.5]) - np.array(t['translation'])) / t['scale'][0]) + 8.0
        pos = hand[axis]
        on_handle = any(x - 0.5 <= pos <= y + 0.5 for x, y, h in spans if h)
        grip_low = low >= high
        near_grip_end = (pos - lo) / (hi - lo) < 0.5 if grip_low else (pos - lo) / (hi - lo) >= 0.5
        flag = name not in HELD_LIKE_STAFFS and (not on_handle or (not near_grip_end and abs(low - high) > 0.25 and not on_handle))
        if flag:
            bad.append(name)
        if flag or show_all:
            print('%-6s %-30s grip end %s (cover low %.2f high %.2f), hand at %.2f along, on handle %s' % (
                'GRIP' if flag else 'ok', name, 'low' if grip_low else 'high', low, high, (pos - lo) / (hi - lo), on_handle))
    return bad


# Long things with something on top on purpose: no cutting side to them, or the same on both.
EITHER_WAY = {'ring_cleaver', 'reclaim_axe', 'door_cutter', 'ticket_punch', 'rollback_shiv', 'bedside_lancet', 'n_41_wv', 'weightless_greatsword', 'n_19_ck',
              'grafting_knife', 'shieldwall_axe', 'border_edger'}
# Held by the middle like a staff, so the hand is not on anything made of handle material.
HELD_LIKE_STAFFS = {'black_marker', 'closing_order', 'cupping_glass', 'ear_trumpet', 'forecast_rod', 'red_pencil'}
BLADES = re.compile(r'sword|sabre|saber|cutlass|katana|scimitar|knife|blade|cleaver|carver|cutter|edge|dirk|shiv|fang|sherd|falchion')
HEADS = re.compile(r'axe$|hatchet|cleaver$|halberd|hoe$|adze|briarhook|n_46_ft|shears$')


def check_edges(show_all):
    """Which way up a weapon with one cutting side is held. The game's own axe hangs its bit under the haft. So the head of an axe or a
    hoe must lie below the line of the grip, and the point of a one sided blade above it, with the belly and the edge underneath."""
    bad = []
    for name, pts, display in models():
        if name in EITHER_WAY or 'pickaxe' in name or not (BLADES.search(name) or HEADS.search(name)):
            continue
        up = (display_matrix(display['thirdperson_righthand']['rotation']) @ np.array([1.0, 0, 0]))[2]
        lo, hi = pts[:, 1].min(), pts[:, 1].max()
        if abs(up) < 0.35 or hi - lo < 12:
            continue
        data = json.load(open(os.path.join(MODELS, name + '.json'), encoding='utf-8'))
        spans = []
        for e in data['elements']:
            c = points({'elements': [e]})
            spans.append((c.min(axis=0), c.max(axis=0)))

        def middle(a, b):
            """Middle of the outline between two heights, and how much lies to each side of the grip there."""
            part = [(p, q, min(q[1], b) - max(p[1], a)) for p, q in spans if min(q[1], b) > max(p[1], a)]
            if not part:
                return 8.0, 0.0
            area = sum((q[0] - p[0]) * h for p, q, h in part)
            return (min(p[0] for p, q, h in part) + max(q[0] for p, q, h in part)) / 2, sum((q[0] - p[0]) * h * ((p[0] + q[0]) / 2 - 8) for p, q, h in part) / area
        long = hi - lo
        if HEADS.search(name):
            lean = middle(lo + 0.4 * long, hi)[1] * np.sign(up)
            flag = lean > 0.25
        else:
            lean = (middle(hi - 0.06 * long, hi)[0] - middle(lo + 0.45 * long, lo + 0.62 * long)[0]) * np.sign(up)
            flag = lean < -0.35
        if flag:
            bad.append(name)
        if flag or show_all:
            print('%-6s %-30s %s %+.2f' % ('EDGE' if flag else 'ok', name, 'head' if HEADS.search(name) else 'point', lean))
    return bad


# Words in a texture name that make it a weapon or a tool, which a vanilla handheld model draws grip bottom left, tip top right.
HELD_WORDS = ('sword', 'blade', 'axe', 'pickaxe', 'shovel', 'hoe', 'dagger', 'knife', 'spear', 'staff', 'wand', 'mace', 'hammer', 'rod')


def check_flat(show_all):
    """Flat items that are weapons or tools: the heavy end of the drawing should be top right."""
    from PIL import Image
    bad = []
    for path in sorted(glob.glob(os.path.join(MODELS, '*', '*.json'))):
        name = os.path.basename(path)[:-5]
        if os.path.basename(os.path.dirname(path)) not in ('flat', 'gui') or not name.endswith(HELD_WORDS):
            continue
        data = json.load(open(path, encoding='utf-8'))
        tex = data.get('textures', {}).get('layer0', '')
        file = os.path.join(ASSETS, 'textures', tex.split(':')[-1] + '.png')
        if not os.path.exists(file):
            continue
        a = np.asarray(Image.open(file).convert('RGBA'))[:, :, 3] > 0
        ys, xs = np.nonzero(a)
        if len(xs) == 0:
            continue
        # The tip end is the one with the thin run of pixels: compare the mean position of the far diagonal.
        score = (xs.mean() - xs.min()) - (ys.mean() - ys.min())
        diag = np.corrcoef(xs, -ys)[0, 1] if len(xs) > 2 else 0
        if diag < 0:
            bad.append(name)
            print('FLAG   flat %-30s runs top left to bottom right' % name)
        elif show_all:
            print('ok     flat %-30s' % name)
    return bad


def view(names, path, first=False, size=256, columns=4):
    """Side views of the third person hold, one tile per name on one sheet. The wielder faces right, the dot is the hand and
    the vertical line is the body: a sword should rise to the right from the dot."""
    import preview
    from PIL import ImageDraw
    textures = preview.Textures()
    seen = {n: (p, d) for n, p, d in models()}
    tiles = []
    v = np.eye(3) if first else np.array([[0, 1, 0], [0, 0, 1], [1, 0, 0]], dtype=float)
    for name in names:
        data = json.load(open(os.path.join(MODELS, name + '.json'), encoding='utf-8'))
        display = dict(data['display'])
        held = os.path.join(MODELS, 'held', name + '.json')
        if os.path.exists(held):
            display.update(json.load(open(held, encoding='utf-8')).get('display', {}))
        t = display['firstperson_righthand' if first else 'thirdperson_righthand']
        r = display_matrix(t['rotation'])
        px = 3.2 * size / 256
        quads = preview.model_quads(data, textures)
        shift = v @ np.array(t['translation'], dtype=float)
        image = preview.render(quads, v @ r, size=size, scale=px * t['scale'][0], shift=(shift[0] * px, shift[1] * px), background=(0, 0, 0, 0))
        draw = ImageDraw.Draw(image)
        if not first:
            draw.line([(size // 2, size // 12), (size // 2, size - size // 12)], fill=(120, 160, 255, 255))
            draw.text((size // 2 + 8, 2), 'forward ->', fill=(120, 160, 255, 255))
        draw.ellipse([size // 2 - 3, size // 2 - 3, size // 2 + 3, size // 2 + 3], fill=(255, 80, 80, 255))
        tiles.append(image)
    preview.sheet(tiles, min(columns, len(tiles)), names).save(path)


if __name__ == '__main__':
    if '--view' in sys.argv:
        i = sys.argv.index('--view')
        names = [a for a in sys.argv[i + 2:] if not a.startswith('--')]
        if names == ['all']:
            # Every long held model, 42 to a sheet: path is a folder.
            names = [n for n, p, d in models() if d['thirdperson_righthand']['rotation'][1] == -90 and (p.max(0) - p.min(0)).max() >= 14]
            os.makedirs(sys.argv[i + 1], exist_ok=True)
            for k in range(0, len(names), 42):
                view(names[k:k + 42], os.path.join(sys.argv[i + 1], 'holds_%02d.png' % (k // 42)), '--first' in sys.argv, 140, 7)
        else:
            view(names, sys.argv[i + 1], '--first' in sys.argv)
        sys.exit(0)
    show = '--all' in sys.argv
    flagged = check_models(show) + check_grips(show) + check_edges(show) + check_flat(show)
    print('%d flagged' % len(flagged))
    sys.exit(1 if flagged else 0)
