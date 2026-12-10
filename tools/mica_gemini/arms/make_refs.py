"""Pictures of her in each bent arm pose at full art size, for Gemini to redraw the arms of, and the same without arms to cut them out against."""
import os
import sys
HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, '..', '..'))
import mica as m
import mica_side
from PIL import Image

POSES = ('chest', 'cheek', 'think', 'cheer', 'stretch', 'yawn')
SIZE = (480, 960)
parts = m.layers()
full = m.tiles(parts, size=SIZE)
tints = {'hair': mica_side.LILAC, 'eyes': mica_side.PINK}
rest = {'legs': 'thigh_highs', 'bottom': 'skirt', 'bust': 'blouse', 'head': 'plain', 'eyes': 'half', 'iris': 'half', 'glint': 'half',
        'mouth': 'smug', 'brows': 'neutral'}
for pose in POSES:
    forms = dict(rest, top='blouse/' + pose, arm='blouse/' + pose, hand=pose)
    figure = m.dressed(full, forms, tints, m.ORDER, size=SIZE)
    bare = m.dressed(full, dict(forms, arm='-', hand='-'), tints, m.ORDER, size=SIZE)
    bare.save(os.path.join(HERE, pose + '.bare.png'))
    green = Image.new('RGBA', (540, 960), (0, 255, 0, 255))
    green.alpha_composite(figure, (30, 0))
    green.convert('RGB').resize((1080, 1920), Image.LANCZOS).save(os.path.join(HERE, pose + '.upload.png'))
print('done')
