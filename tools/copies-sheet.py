"""Lays the pictures of the last tools/copies-test.sh on one page: a row for each copy, a column for each shot.

    python tools/copies-sheet.py OUT.png [shots, such as 1,2,5]
"""

import glob
import os
import re
import sys

from PIL import Image, ImageDraw

shots = [int(n) for n in (sys.argv[2] if len(sys.argv) > 2 else '1,2,3,4,5,6').split(',')]
found = {}
for path in glob.glob('build/run/clientGameTest/screenshots/*copy-*.png'):
    copy, shot = re.search(r'copy-([\d_]+)-(\d)-', path).groups()
    found.setdefault(float(copy.replace('_', '.')), {})[int(shot)] = path
W, H = 427, 240
page = Image.new('RGB', (W * len(shots), (H + 2) * len(found)), (20, 20, 24))
draw = ImageDraw.Draw(page)
for row, copy in enumerate(sorted(found)):
    for column, shot in enumerate(shots):
        if shot in found[copy]:
            page.paste(Image.open(found[copy][shot]).convert('RGB').resize((W, H)), (column * W, row * (H + 2)))
    draw.rectangle((0, row * (H + 2), 46, row * (H + 2) + 14), fill=(0, 0, 0))
    draw.text((4, row * (H + 2) + 2), '%g' % copy, fill=(255, 255, 255))
page.save(sys.argv[1])
print(os.path.abspath(sys.argv[1]), page.size)
