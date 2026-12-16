"""
Carries the custom mobs' texture sheets to Gemini and brings what it paints back onto the right body parts.

A mob's look is up to three sheets of 64x32: body (head, body, arms, boots), legs (waist, legs) and, for a mob with a modelled
head, head (one 8x8 square for each face of each box of the head). Gemini gets a sheet 16 times larger on flat green padded to
16:9, with a labelled guide of where every face is. What comes back is shrunk onto the same grid, keeps the old sheet's
see-through parts exactly and is saved in tools/mob_art, which tools/mob_looks.py uses in place of the painted sheet from then on.

    python tools/mob_gemini.py list [WORD]                    the mobs that have sheets, optionally only names with WORD
    python tools/mob_gemini.py refs NAME [NAME ...]|--all     pictures to upload and about.txt, in tools/mob_gemini/refs/NAME, and the guides
    python tools/mob_gemini.py notes                          what each mob is, as told to Gemini
    python tools/mob_gemini.py take SAVED.png NAME PART       PART is body, legs or head. --scale 1 (default, the game's own
                                                              size), 2 or 4. --colours N (default 24, about what the game's
                                                              own mobs use; 0 for all)
    python tools/mob_gemini.py undo NAME PART                 goes back to the painted sheet
    python tools/mob_gemini.py watch JOB                      takes in every sheet that lands in JOB/out, until stopped
    python tools/mob_gemini.py batch JOB [--workers 4]        paints the rest of JOB/queue.txt through the Gemini API (GEMINI_API_KEY)

See tools/mob_gemini/PROMPTS.md for what to ask.
"""
import glob
import os
import shutil
import sys
import time

import numpy as np
from PIL import Image, ImageDraw, ImageFont

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(HERE)
ASSETS = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'civilcraft')
ART = os.path.join(HERE, 'mob_art')
OUT = os.path.join(HERE, 'mob_gemini')
SHEET = (64, 32)
ZOOM = 16
CANVAS = (1024, 576)
TOP = (CANVAS[1] - SHEET[1] * ZOOM) // 2
GREEN = (0, 255, 0)
PARTS = {
    'body': ('textures', 'entity', 'equipment', 'humanoid', 'mob', '{}.png'),
    'legs': ('textures', 'entity', 'equipment', 'humanoid_leggings', 'mob', '{}.png'),
    'head': ('textures', 'item', 'mob', '{}_head.png'),
}

# The faces of the armour layout, (u, v, w, h) in sheet pixels, named the way the game draws them.
def _box(label, u, v, w, h, d):
    return [(label + ' top', u + d, v, w, d), (label + ' bottom', u + d + w, v, w, d), (label + ' right', u, v + d, d, h),
            (label + ' front', u + d, v + d, w, h), (label + ' left', u + d + w, v + d, d, h), (label + ' back', u + d + w + d, v + d, w, h)]


GUIDES = {
    'body': _box('HEAD', 0, 0, 8, 8, 8) + _box('HAT', 32, 0, 8, 8, 8) + _box('BOOT', 0, 16, 4, 12, 4) + _box('BODY', 16, 16, 8, 12, 4)
    + _box('ARM', 40, 16, 4, 12, 4),
    'legs': _box('LEG', 0, 16, 4, 12, 4) + _box('WAIST', 16, 16, 8, 12, 4),
}


def asset(name, part):
    return os.path.join(ASSETS, *[p.format(name) for p in PARTS[part]])


def override(name, part):
    return os.path.join(ART, *[p.format(name) for p in PARTS[part]])


def relpath(path):
    return os.path.relpath(path, ASSETS)


def names():
    found = sorted(os.path.basename(p)[:-4] for p in glob.glob(os.path.dirname(asset('x', 'body')) + '/*.png'))
    return [n for n in found if os.path.isfile(asset(n, 'legs'))]


def original(name, part):
    """The sheet as tools/mob_looks.py paints it, never Gemini's: the kept first copy when there is one."""
    kept = os.path.join(OUT, 'kept', relpath(asset(name, part)))
    first = sorted(glob.glob(kept[:-4] + '__*.png'))
    return Image.open(first[0] if first else asset(name, part)).convert('RGBA')


def big(sheet):
    """A sheet 16 times larger on green, padded at top and bottom to 16:9."""
    small = sheet.resize(SHEET, Image.NEAREST) if sheet.size != SHEET else sheet
    canvas = Image.new('RGBA', CANVAS, GREEN + (255,))
    canvas.alpha_composite(small.resize((SHEET[0] * ZOOM, SHEET[1] * ZOOM), Image.NEAREST), (0, TOP))
    return canvas.convert('RGB')


def font(size):
    for face in ('arialbd.ttf', 'arial.ttf', 'DejaVuSans-Bold.ttf'):
        try:
            return ImageFont.truetype(face, size)
        except OSError:
            continue
    return ImageFont.load_default()


def guide(part):
    canvas = Image.new('RGB', CANVAS, GREEN)
    draw = ImageDraw.Draw(canvas)
    small, large = font(13), font(17)
    for label, u, v, w, h in GUIDES[part]:
        x0, y0, x1, y1 = u * ZOOM, TOP + v * ZOOM, (u + w) * ZOOM - 1, TOP + (v + h) * ZOOM - 1
        draw.rectangle((x0, y0, x1, y1), fill=(235, 235, 235) if 'front' not in label else (255, 236, 160), outline=(20, 20, 20), width=2)
        where, face = label.rsplit(' ', 1)
        f = large if w * ZOOM >= 100 else small
        draw.text(((x0 + x1) / 2, (y0 + y1) / 2 - 9), where, fill=(20, 20, 20), font=f, anchor='mm')
        draw.text(((x0 + x1) / 2, (y0 + y1) / 2 + 9), face, fill=(90, 90, 90), font=f, anchor='mm')
    return canvas


def refs(wanted):
    os.makedirs(os.path.join(OUT, 'refs'), exist_ok=True)
    for part in GUIDES:
        guide(part).save(os.path.join(OUT, 'refs', 'guide_' + part + '.png'))
    for name in wanted:
        if not os.path.isfile(asset(name, 'body')):
            raise SystemExit('no mob sheet called ' + name + ': python tools/mob_gemini.py list')
        folder = os.path.join(OUT, 'refs', name)
        os.makedirs(folder, exist_ok=True)
        for part in PARTS:
            if os.path.isfile(asset(name, part)):
                big(Image.open(asset(name, part)).convert('RGBA')).save(os.path.join(folder, part + '.png'))
        print('wrote', folder)
    print('guides in', os.path.join(OUT, 'refs'))


def take(source, name, part, scale=1, colours=24):
    if part not in PARTS or not os.path.isfile(asset(name, part)):
        raise SystemExit('no %s sheet for %s' % (part, name))
    before = original(name, part)
    size = (SHEET[0] * scale, SHEET[1] * scale)
    painted = Image.open(source).convert('RGB').resize(CANVAS, Image.LANCZOS).crop((0, TOP, SHEET[0] * ZOOM, TOP + SHEET[1] * ZOOM))
    rgb = np.asarray(painted.resize(size, Image.BOX), np.float32)
    old = np.asarray(before.resize(SHEET, Image.NEAREST).resize(size, Image.NEAREST), np.float32)
    shown = old[..., 3] > 0
    # Green that crept inside a face is the old colour again, never the key colour.
    greenish = (rgb[..., 1] > 150) & (rgb[..., 1] - np.maximum(rgb[..., 0], rgb[..., 2]) > 90)
    rgb[greenish] = old[greenish][:, :3]
    out = np.dstack([rgb, old[..., 3]]).round().clip(0, 255).astype(np.uint8)
    out[~shown] = 0
    image = Image.fromarray(out, 'RGBA')
    if colours:
        flat = Image.fromarray(out[..., :3], 'RGB').quantize(colors=colours, method=Image.Quantize.MEDIANCUT, dither=Image.Dither.NONE).convert('RGB')
        image = Image.fromarray(np.dstack([np.asarray(flat), out[..., 3]]), 'RGBA')
    kept = os.path.join(OUT, 'kept', relpath(asset(name, part)))
    os.makedirs(os.path.dirname(kept), exist_ok=True)
    shutil.copy2(asset(name, part), kept[:-4] + time.strftime('__%Y%m%d-%H%M%S') + '.png')
    for path in (override(name, part), asset(name, part)):
        os.makedirs(os.path.dirname(path), exist_ok=True)
        image.save(path)
    compare = os.path.join(OUT, 'compare', name + '_' + part + '.png')
    os.makedirs(os.path.dirname(compare), exist_ok=True)
    side = Image.new('RGBA', (SHEET[0] * 8 * 2 + 16, SHEET[1] * 8), (40, 40, 48, 255))
    side.alpha_composite(before.resize((SHEET[0] * 8, SHEET[1] * 8), Image.NEAREST), (0, 0))
    side.alpha_composite(image.resize((SHEET[0] * 8, SHEET[1] * 8), Image.NEAREST), (SHEET[0] * 8 + 16, 0))
    side.save(compare)
    print('wrote', asset(name, part), size, 'and', override(name, part))
    print('before and after:', compare)


def undo(name, part):
    path = override(name, part)
    if not os.path.isfile(path):
        raise SystemExit('%s %s has no Gemini sheet' % (name, part))
    os.remove(path)
    original(name, part).save(asset(name, part))
    print('back to the painted sheet for', name, part)


def notes():
    """One line for each mob saying what it is: its name in the game, the copy it lives in and what its painter says it wears."""
    import re
    java = {}
    for path in glob.glob(os.path.join(ROOT, 'src', 'main', 'java', '**', '*.java'), recursive=True):
        java[path] = open(path, encoding='utf-8').read()
    painters = ''.join(open(p, encoding='utf-8').read() + '\n' for p in glob.glob(os.path.join(HERE, '*.py')))
    plan = open(os.path.join(ROOT, 'docs', 'copies-rework.md'), encoding='utf-8').read()
    rows = {m.group(1): m.group(0) for m in re.finditer(r'^\| \*\*([0-9.]+)[^|]*\|[^|]*\|[^|]*\|.*$', plan, re.M)}
    out = {}
    for name in names():
        bits = []
        for path, text in java.items():
            at = text.find('Look.suit("%s")' % name)
            if at < 0:
                continue
            before = text[max(0, at - 600):at]
            called = re.findall(r'\.name\("([^"]+)"\)', before)
            body = re.findall(r'EntityTypes\.([A-Z_]+)', before)
            if called:
                bits.append('In the game it is called %s%s.' % (called[-1], ' and wears this over a %s body' % body[-1].lower().replace('_', ' ') if body else ''))
            copy = re.search(r'super\("([0-9.]+)", "([^"]+)"', text)
            if copy and '/copies/kinds/' in path.replace('\\', '/'):
                row = rows.get(copy.group(1), '')
                cells = [c.strip(' *') for c in row.split('|')[1:-1]]
                land = (' %s. %s.' % (cells[1], cells[2])) if len(cells) > 2 else ''
                bits.append('It lives in copy %s, %s, a copied world in decay.%s' % (copy.group(1), copy.group(2), land))
            break
        doc = re.search(r"@humanoid\('%s'\)\s*\ndef \w+\([^)]*\):\s*\n\s*\"\"\"(.*?)\"\"\"" % re.escape(name), painters, re.S)
        if doc:
            bits.append('What it wears: ' + ' '.join(doc.group(1).split()))
        out[name] = ' '.join(bits) or 'A creature of a copied world that is slowly coming apart.'
    return out


def prompts(path):
    """The three prompts of PROMPTS.md as text, with the legs one put together from the body one the way the file says."""
    import re
    text = open(path, encoding='utf-8').read()

    def quoted(title):
        part = text.split('## ' + title, 1)[1].split('\n## ', 1)[0]
        return [line[2:] if line.startswith('> ') else '' for line in part.splitlines() if line.startswith('>')]

    body = quoted('Body sheet')
    legs_swap = '\n'.join(quoted('Legs sheet'))
    paragraphs = '\n'.join(body).split('\n\n')
    legs = '\n\n'.join(paragraphs[:1] + [legs_swap] + paragraphs[2:])
    legs = re.sub(r'- HEAD front is the only face.*?(?=\n- Things line up)', '', legs, flags=re.S)
    head = '\n'.join(quoted('Head model')).replace('Then the same five rules and the same idea of better as for the body, with cells 16 image pixels wide. The creature: {ABOUT}', '')
    rules = '\n'.join(body).split('Rules that make the picture unusable if broken:', 1)[1]
    head = head.rstrip() + '\n\nRules that make the picture unusable if broken:' + rules
    return {'body': '\n'.join(body), 'legs': legs, 'head': head}


def gemini(key, model, prompt, images):
    """One picture from the Gemini API: the prompt and the pictures in, the first picture out, as PNG bytes."""
    import base64
    import json as js
    import urllib.request
    parts = [{'text': prompt}] + [{'inline_data': {'mime_type': 'image/png', 'data': base64.b64encode(open(p, 'rb').read()).decode()}} for p in images]
    body = js.dumps({'contents': [{'parts': parts}], 'generationConfig': {'responseModalities': ['IMAGE'], 'imageConfig': {'aspectRatio': '16:9'}}}).encode()
    request = urllib.request.Request('https://generativelanguage.googleapis.com/v1beta/models/%s:generateContent' % model, body,
                                     {'Content-Type': 'application/json', 'x-goog-api-key': key})
    with urllib.request.urlopen(request, timeout=300) as response:
        answer = js.loads(response.read())
    for candidate in answer.get('candidates', []):
        for part in candidate.get('content', {}).get('parts', []):
            data = part.get('inline_data') or part.get('inlineData')
            if data:
                return base64.b64decode(data['data'])
    raise RuntimeError('no picture in the answer: ' + str(answer)[:300])


def image_model(key):
    """The newest image model the key can use, unless GEMINI_IMAGE_MODEL names one."""
    import json as js
    import urllib.request
    if os.environ.get('GEMINI_IMAGE_MODEL'):
        return os.environ['GEMINI_IMAGE_MODEL']
    request = urllib.request.Request('https://generativelanguage.googleapis.com/v1beta/models?pageSize=200', headers={'x-goog-api-key': key})
    with urllib.request.urlopen(request, timeout=60) as response:
        found = [m['name'].split('/', 1)[1] for m in js.loads(response.read()).get('models', []) if 'image' in m['name'] and 'generateContent' in m.get('supportedGenerationMethods', [])]
    if not found:
        raise SystemExit('the key can use no image model')
    found.sort(key=lambda n: ('pro' in n, n))
    return found[-1]


def batch(job, workers=4):
    """Paints every sheet of the queue that is not done yet through the Gemini API, several at once, and takes each one in.
    The key is read from GEMINI_API_KEY, which only its owner sets."""
    import concurrent.futures
    import threading
    key = os.environ.get('GEMINI_API_KEY')
    if not key:
        raise SystemExit('set GEMINI_API_KEY first')
    model = image_model(key)
    print('painting with', model)
    texts = prompts(os.path.join(job, 'PROMPTS.md'))
    lock = threading.Lock()
    done = set()
    for name in ('progress.txt', 'skipped.txt'):
        path = os.path.join(job, 'out', name)
        if os.path.isfile(path):
            done |= {' '.join(line.split()[:2]) for line in open(path, encoding='utf-8') if line.strip()}
    work = []
    for name in open(os.path.join(job, 'queue.txt'), encoding='utf-8').read().split():
        for part in PARTS:
            if os.path.isfile(os.path.join(job, 'refs', name, part + '.png')) and name + ' ' + part not in done:
                work.append((name, part))
    print(len(work), 'sheets to paint')

    def one(item):
        name, part = item
        about = open(os.path.join(job, 'refs', name, 'about.txt'), encoding='utf-8').read().strip()
        images = [os.path.join(job, 'refs', name, part + '.png')] + ([os.path.join(job, 'refs', 'guide_' + part + '.png')] if part != 'head' else [])
        for attempt in range(6):
            try:
                png = gemini(key, model, texts[part].replace('{ABOUT}', about), images)
                break
            except Exception as error:
                if attempt == 5:
                    with lock, open(os.path.join(job, 'out', 'skipped.txt'), 'a', encoding='utf-8') as f:
                        f.write('%s %s skipped: %s\n' % (name, part, str(error)[:200].replace('\n', ' ')))
                    return
                time.sleep(20 * (attempt + 1))
        target = os.path.join(job, 'out', name, part + '.png')
        os.makedirs(os.path.dirname(target), exist_ok=True)
        import io
        Image.open(io.BytesIO(png)).convert('RGB').save(target)
        with lock:
            take(target, name, part)
            with open(os.path.join(job, 'out', 'progress.txt'), 'a', encoding='utf-8') as f:
                f.write('%s %s done\n' % (name, part))

    with concurrent.futures.ThreadPoolExecutor(workers) as pool:
        list(pool.map(one, work))


def watch(job):
    """Takes in every sheet in the job's out folder that is newer than what is in the game, until stopped."""
    while True:
        for path in sorted(glob.glob(os.path.join(job, 'out', '*', '*.png'))):
            name, part = os.path.basename(os.path.dirname(path)), os.path.basename(path)[:-4]
            if part in PARTS and os.path.isfile(asset(name, part)) and (not os.path.isfile(override(name, part)) or os.path.getmtime(path) > os.path.getmtime(override(name, part))):
                try:
                    take(path, name, part)
                except Exception as error:
                    print('could not take', path, error)
        time.sleep(20)


def option(args, flag, default):
    if flag in args:
        i = args.index(flag)
        value = int(args[i + 1])
        del args[i:i + 2]
        return value
    return default


if __name__ == '__main__':
    args = sys.argv[1:]
    scale, colours = option(args, '--scale', 1), option(args, '--colours', 24)
    if args[:1] == ['list']:
        print('\n'.join(n for n in names() if len(args) < 2 or args[1] in n))
    elif args[:1] == ['refs'] and len(args) > 1:
        wanted = names() if args[1:] == ['--all'] else args[1:]
        refs(wanted)
        about = notes()
        for name in wanted:
            with open(os.path.join(OUT, 'refs', name, 'about.txt'), 'w', encoding='utf-8', newline='\n') as f:
                f.write(about[name] + '\n')
    elif args[:1] == ['batch'] and len(args) == 2:
        batch(args[1], option(args, '--workers', 4))
    elif args[:1] == ['watch'] and len(args) == 2:
        watch(args[1])
    elif args[:1] == ['notes']:
        for name, line in notes().items():
            print(name + ': ' + line)
    elif args[:1] == ['take'] and len(args) == 4 and scale in (1, 2, 4):
        take(args[1], args[2], args[3], scale, colours)
    elif args[:1] == ['undo'] and len(args) == 3:
        undo(args[1], args[2])
    else:
        print(__doc__)
        sys.exit(2)
