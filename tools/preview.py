"""A small software renderer for looking at generated assets without starting the game.

It draws textured quads with an orthographic camera and a depth buffer. models.py uses it to render item
models the way the inventory shows them, armor.py to dress a mannequin in a worn texture. Textures are read
straight from the Minecraft client jar in the Loom cache, so nothing from the game is copied into the project.
"""

import io
import math
import os
import re
import zipfile

import numpy as np
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
LIGHT = np.array([-0.38, 0.72, 0.58])
LIGHT = LIGHT / np.linalg.norm(LIGHT)


def find_jar():
    """The client jar Loom downloaded for the Minecraft version in gradle.properties."""
    with open(os.path.join(ROOT, 'gradle.properties'), encoding='utf-8') as f:
        version = re.search(r'^minecraft_version=(\S+)', f.read(), re.M).group(1)
    path = os.path.join(os.path.expanduser('~'), '.gradle', 'caches', 'fabric-loom', version, 'minecraft-client.jar')
    if not os.path.exists(path):
        raise SystemExit('No client jar at ' + path + '. Run a Gradle build once, or pass --jar.')
    return path


class Textures:
    """Textures by reference ("minecraft:block/magma", "civilcraft:item/mat/steel"). Animated ones give their first frame."""

    def __init__(self, jar=None):
        self.zip = zipfile.ZipFile(jar or find_jar())
        self.cache = {}

    def get(self, ref):
        space, _, ref = ref.rpartition(':')
        key = space + ':' + ref
        if key not in self.cache:
            if space == 'civilcraft':
                # Project textures (the material library). Animated strips give their first frame.
                image = Image.open(os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'civilcraft', 'textures', ref + '.png')).convert('RGBA')
            else:
                image = Image.open(io.BytesIO(self.zip.read('assets/minecraft/textures/' + ref + '.png'))).convert('RGBA')
            width = image.size[0]
            self.cache[key] = np.asarray(image.crop((0, 0, width, width)), dtype=np.float32)
        return self.cache[key]


def rot(axis, degrees):
    c, s = math.cos(math.radians(degrees)), math.sin(math.radians(degrees))
    if axis == 'x':
        return np.array([[1, 0, 0], [0, c, -s], [0, s, c]])
    if axis == 'y':
        return np.array([[c, 0, s], [0, 1, 0], [-s, 0, c]])
    return np.array([[c, -s, 0], [s, c, 0], [0, 0, 1]])


def display_matrix(rotation):
    """The rotation of a display transform. The game turns about Z first, then Y, then X."""
    return rot('x', rotation[0]) @ rot('y', rotation[1]) @ rot('z', rotation[2])


# For each face: the four corners as (x, y, z) picks from (from, to), in the order top-left, top-right,
# bottom-right, bottom-left as seen from outside. 0 picks "from", 1 picks "to".
FACES = {
    'north': ([(1, 1, 0), (0, 1, 0), (0, 0, 0), (1, 0, 0)], (0, 0, -1)),
    'south': ([(0, 1, 1), (1, 1, 1), (1, 0, 1), (0, 0, 1)], (0, 0, 1)),
    'east': ([(1, 1, 1), (1, 1, 0), (1, 0, 0), (1, 0, 1)], (1, 0, 0)),
    'west': ([(0, 1, 0), (0, 1, 1), (0, 0, 1), (0, 0, 0)], (-1, 0, 0)),
    'up': ([(0, 1, 0), (1, 1, 0), (1, 1, 1), (0, 1, 1)], (0, 1, 0)),
    'down': ([(0, 0, 1), (1, 0, 1), (1, 0, 0), (0, 0, 0)], (0, -1, 0)),
}


def element_quads(element, texture_of):
    """The quads of one model element: corners in model space, UVs in texture pixels, texture and normal."""
    lo, hi = np.array(element['from'], dtype=float), np.array(element['to'], dtype=float)
    pick = (lo, hi)
    turn, origin = np.eye(3), np.zeros(3)
    rotation = element.get('rotation')
    if rotation:
        turn = rot(rotation['axis'], rotation['angle'])
        origin = np.array(rotation['origin'], dtype=float)
    quads = []
    for name, face in element['faces'].items():
        corners, normal = FACES[name]
        points = np.array([[pick[c[i]][i] for i in range(3)] for c in corners])
        points = (turn @ (points - origin).T).T + origin
        texture = texture_of(face['texture'])
        u1, v1, u2, v2 = [value / 16.0 * texture.shape[0] for value in face['uv']]
        uv = np.array([[u1, v1], [u2, v1], [u2, v2], [u1, v2]])
        quads.append((points, uv, texture, turn @ np.array(normal, dtype=float)))
    return quads


def model_quads(model, textures):
    names = model['textures']
    quads = []
    for element in model['elements']:
        quads.extend(element_quads(element, lambda ref: textures.get(names[ref[1:]])))
    return quads


def render(quads, matrix, size=256, scale=None, center=(8, 8, 8), shift=(0, 0), samples=2, background=(0, 0, 0, 0), dim=0.46):
    """Draws the quads seen along -Z after turning them with the matrix. Returns an RGBA image."""
    center = np.array(center, dtype=float)
    turned = [((matrix @ (points - center).T).T, uv, texture, matrix @ normal) for points, uv, texture, normal in quads]
    if scale is None:
        every = np.concatenate([points[:, :2] for points, _, _, _ in turned])
        span = max(every[:, 0].max() - every[:, 0].min(), every[:, 1].max() - every[:, 1].min())
        middle = (every.max(axis=0) + every.min(axis=0)) / 2
        scale = size * 0.9 / span
        shift = (-middle[0] * scale, -middle[1] * scale)
    side = size * samples
    colour = np.zeros((side, side, 4), dtype=np.float32)
    colour[:] = background
    depth = np.full((side, side), -1e9, dtype=np.float32)
    # Solid pixels first, then see-through ones from the back to the front.
    solid = [quad for quad in turned if quad[2][..., 3].min() >= 250]
    glass = sorted((quad for quad in turned if quad[2][..., 3].min() < 250), key=lambda quad: quad[0][:, 2].mean())
    for group, writes_depth in ((solid, True), (glass, False)):
        for points, uv, texture, normal in group:
            if normal[2] <= 1e-6:
                continue
            light = dim + (1 - dim) * max(0.0, float(normal @ LIGHT) / (np.linalg.norm(normal) + 1e-9))
            sx = side / 2 + (points[:, 0] * scale + shift[0]) * samples
            sy = side / 2 - (points[:, 1] * scale + shift[1]) * samples
            for a, b, c in ((0, 1, 2), (0, 2, 3)):
                _triangle(colour, depth, sx[[a, b, c]], sy[[a, b, c]], points[[a, b, c], 2], uv[[a, b, c]], texture, light, writes_depth)
    image = Image.fromarray(np.clip(colour, 0, 255).astype(np.uint8), 'RGBA')
    return image.resize((size, size), Image.BOX) if samples > 1 else image


def _triangle(colour, depth, xs, ys, zs, uv, texture, light, writes_depth):
    side = colour.shape[0]
    x0, x1 = max(0, int(math.floor(xs.min()))), min(side - 1, int(math.ceil(xs.max())))
    y0, y1 = max(0, int(math.floor(ys.min()))), min(side - 1, int(math.ceil(ys.max())))
    if x0 > x1 or y0 > y1:
        return
    area = (xs[1] - xs[0]) * (ys[2] - ys[0]) - (xs[2] - xs[0]) * (ys[1] - ys[0])
    if abs(area) < 1e-9:
        return
    px, py = np.meshgrid(np.arange(x0, x1 + 1) + 0.5, np.arange(y0, y1 + 1) + 0.5)
    w0 = ((xs[1] - px) * (ys[2] - py) - (xs[2] - px) * (ys[1] - py)) / area
    w1 = ((xs[2] - px) * (ys[0] - py) - (xs[0] - px) * (ys[2] - py)) / area
    w2 = 1 - w0 - w1
    inside = (w0 >= -1e-6) & (w1 >= -1e-6) & (w2 >= -1e-6)
    z = w0 * zs[0] + w1 * zs[1] + w2 * zs[2]
    region = depth[y0:y1 + 1, x0:x1 + 1]
    inside &= z > region
    if not inside.any():
        return
    u = np.clip((w0 * uv[0, 0] + w1 * uv[1, 0] + w2 * uv[2, 0]).astype(int), 0, texture.shape[1] - 1)
    v = np.clip((w0 * uv[0, 1] + w1 * uv[1, 1] + w2 * uv[2, 1]).astype(int), 0, texture.shape[0] - 1)
    texel = texture[v, u]
    inside &= texel[..., 3] > 8
    alpha = (texel[..., 3:4] / 255.0)
    target = colour[y0:y1 + 1, x0:x1 + 1]
    lit = texel.copy()
    lit[..., :3] *= light
    blended = target.copy()
    blended[..., :3] = lit[..., :3] * alpha + target[..., :3] * (1 - alpha) * (target[..., 3:4] > 0) + lit[..., :3] * (1 - alpha) * (target[..., 3:4] <= 0)
    blended[..., 3:4] = np.maximum(target[..., 3:4], texel[..., 3:4])
    target[inside] = blended[inside]
    if writes_depth:
        region[inside] = z[inside]


def sheet(images, columns, labels=None, background=(46, 48, 56, 255), pad=6):
    """Lays images out in a grid on a dark board, with an optional label under each."""
    from PIL import ImageDraw
    width, height = images[0].size
    label_height = 12 if labels else 0
    rows = (len(images) + columns - 1) // columns
    board = Image.new('RGBA', (columns * (width + pad) + pad, rows * (height + label_height + pad) + pad), background)
    draw = ImageDraw.Draw(board)
    for index, image in enumerate(images):
        x = pad + (index % columns) * (width + pad)
        y = pad + (index // columns) * (height + label_height + pad)
        tile = Image.new('RGBA', (width, height), (62, 65, 76, 255))
        tile.alpha_composite(image)
        board.paste(tile, (x, y))
        if labels:
            draw.text((x + 2, y + height), labels[index][:int(width / 6)], fill=(210, 210, 220, 255))
    return board
