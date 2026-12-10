"""
Carries M.I.C.A's layers to Gemini's image model (Nano Banana 3, in the Gemini app) and brings what it draws back as layers.

Gemini cannot draw on a transparent canvas or at 1:2, so a layer goes out padded to 9:16 on flat green and comes back the
same way: scaled to the padded size, cropped to the layer and keyed. Ask it to edit the picture you upload and keep everything
where it is, and what comes back lines up with her rig.

    python tools/mica_gemini.py refs                          pictures to upload, in tools/mica_gemini/refs
    python tools/mica_gemini.py take out.png front/bottom.skirt   a picture from Gemini as that layer (the old one is kept)

Then look at her with python tools/mica.py --sheet sheet.png, and export with --export once she looks right.
See tools/mica_gemini/PROMPTS.md for what to ask.
"""
import os
import shutil
import subprocess
import sys

import numpy as np
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
ART = os.path.join(HERE, 'mica_art')
OUT = os.path.join(HERE, 'mica_gemini')
GREEN = np.array([0, 255, 0], np.float32)
LAYER = (480, 960)


def padded_width(size):
    w, h = size
    return max(w, round(h * 9 / 16))


def on_green(img):
    """A layer flattened on green and padded at its sides to 9:16."""
    w, h = img.size
    pad = padded_width(img.size)
    canvas = Image.new('RGBA', (pad, h), (0, 255, 0, 255))
    canvas.alpha_composite(img.convert('RGBA'), ((pad - w) // 2, 0))
    return canvas.convert('RGB')


def keyed(img):
    """Green turned to see-through, and the green that bled into her edges taken back out."""
    rgb = np.asarray(img.convert('RGB'), np.float32)
    r, g, b = rgb[..., 0], rgb[..., 1], rgb[..., 2]
    greenness = g - np.maximum(r, b)
    alpha = np.clip(1.0 - (greenness - 40.0) / 120.0, 0.0, 1.0)
    rgb[..., 1] = np.minimum(g, np.maximum(r, b) + 8.0)
    out = np.dstack([rgb, alpha * 255.0]).round().clip(0, 255).astype(np.uint8)
    return Image.fromarray(out, 'RGBA')


def refs():
    target = os.path.join(OUT, 'refs')
    os.makedirs(target, exist_ok=True)
    count = 0
    for view in ('front', 'back', 'side'):
        folder = os.path.join(ART, view)
        if not os.path.isdir(folder):
            continue
        for name in sorted(os.listdir(folder)):
            if name.endswith('.png'):
                on_green(Image.open(os.path.join(folder, name))).save(os.path.join(target, view + '__' + name))
                count += 1
    for script, sheet in (('mica.py', 'sheet.png'), ('mica_side.py', 'sheet_side.png'), ('mica_fx.py', 'sheet_fx.png')):
        subprocess.run([sys.executable, os.path.join(HERE, script), '--sheet', os.path.join(target, sheet)], check=True)
    print('wrote', count, 'layers and the sheet to', target)


def take(source, layer):
    view, name = layer.replace('\\', '/').split('/', 1)
    dest = os.path.join(ART, view, name + '.png')
    size = Image.open(dest).size if os.path.isfile(dest) else LAYER
    pad = padded_width(size)
    img = Image.open(source).convert('RGB').resize((pad, size[1]), Image.LANCZOS)
    left = (pad - size[0]) // 2
    layer_img = keyed(img.crop((left, 0, left + size[0], size[1])))
    if os.path.isfile(dest):
        kept = os.path.join(OUT, 'kept', view)
        os.makedirs(kept, exist_ok=True)
        shutil.copy2(dest, os.path.join(kept, name + '.png'))
    os.makedirs(os.path.dirname(dest), exist_ok=True)
    layer_img.save(dest)
    print('wrote', dest)


if __name__ == '__main__':
    if len(sys.argv) == 2 and sys.argv[1] == 'refs':
        refs()
    elif len(sys.argv) == 4 and sys.argv[1] == 'take':
        take(sys.argv[2], sys.argv[3])
    else:
        print(__doc__)
        sys.exit(2)
