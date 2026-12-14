"""Contact sheets of the End batch: the models and the worn sets, and the mob looks when they exist.

    python tools/end_art.py DIR            writes end_models.png and end_sets.png into DIR
    python tools/end_art.py DIR --docs     also copies them into docs/art-sheets as end_*.png
"""

import json
import os
import shutil
import subprocess
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import armor  # noqa: E402
import models  # noqa: E402
import preview  # noqa: E402
from PIL import Image  # noqa: E402

ROOT = os.path.dirname(HERE)
SETS = ('chorusgrown', 'voidcaller', 'plugwarden')
MODELS = ('hollow_shard', 'chorus_pith', 'anchor_bolt', 'seam_glass', 'wrights_nail', 'plug_scale', 'plug_heart', 'anchorsteel',
          'chorus_thorn', 'hollow_lantern', 'anchor_pike', 'anchor_maul', 'seal_breaker', 'seamfinders_pick',
          'tether_line', 'plug_seal', 'tether_flask', 'wrights_summons')


def model_sheet(out):
    armor.load('models', False)
    textures = preview.Textures(None)
    tiles, labels = [], []
    names = list(MODELS) + [s + '_' + p for s in SETS for p in ('helmet', 'chestplate', 'leggings', 'boots')]
    for name in names:
        data = json.loads(models.build(name).json())
        gui = data['display']['gui']
        quads = preview.model_quads(data, textures)
        tiles.append(preview.render(quads, preview.display_matrix(gui['rotation']), size=160, scale=160 / 16 * gui['scale'][0],
                                    shift=(gui['translation'][0] * 8, gui['translation'][1] * 8)))
        labels.append(name)
    path = os.path.join(out, 'end_models.png')
    preview.sheet(tiles, 6, labels).save(path)
    return path


def set_sheet(out):
    pieces = []
    for name in SETS:
        folder = os.path.join(out, 'sets_' + name)
        os.makedirs(folder, exist_ok=True)
        subprocess.run([sys.executable, os.path.join(HERE, 'armor.py'), '--dry', '--preview', folder, '--only', name, '--size', '420'], check=True)
        image = Image.open(os.path.join(folder, 'armor_00.png')).convert('RGBA')
        # Keep the mannequins on the left and drop the flat sheets.
        pieces.append(image.crop((0, 0, min(image.width, 1300), image.height)))
    sheet_image = Image.new('RGBA', (max(p.width for p in pieces), sum(p.height for p in pieces)), (46, 48, 56, 255))
    y = 0
    for p in pieces:
        sheet_image.paste(p, (0, y), p)
        y += p.height
    path = os.path.join(out, 'end_sets.png')
    sheet_image.save(path)
    return path


def main():
    out = sys.argv[1]
    os.makedirs(out, exist_ok=True)
    made = [model_sheet(out), set_sheet(out)]
    if '--docs' in sys.argv:
        docs = os.path.join(ROOT, 'docs', 'art-sheets')
        os.makedirs(docs, exist_ok=True)
        for path in made:
            if path:
                shutil.copy(path, os.path.join(docs, os.path.basename(path)))
    print(*[m for m in made if m], sep='\n')


if __name__ == '__main__':
    main()
