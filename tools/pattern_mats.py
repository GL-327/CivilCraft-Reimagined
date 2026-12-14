"""The materials of MaterialGear.java, the copies' pattern gear: id -> base colour. Shared by armor_pattern.py and flat_pattern.py."""

MATS = {
    'andesite': '8A8A8E', 'diorite': 'D8D8D2', 'granite': '9A6A55', 'tuff': '6D6E65', 'calcite': 'E6E4DE', 'terracotta': '985E43',
    'mud': '8C6A4E', 'basalt': '4D4D52', 'blackstone': '2E2A30', 'deepslate': '4A4A50', 'bone': 'E3DDC4', 'hay': 'C9A63A',
    'kelp': '3B4A2A', 'cactus': '5D8A3A', 'pumpkin': 'D8822A', 'snow': 'F0F6F8', 'cherry': 'E8A6B8', 'bamboo': '9AB53A',
    'mangrove': '6A2A2A', 'pale_oak': 'D8D0C8', 'crimson': '8A2A3A', 'warped': '2A8A7A', 'prismarine': '5FA59A', 'quartz': 'EDE6DD',
    'purpur': 'A67BA6', 'end_stone': 'DCDD9F', 'magma': '8E3A1E', 'glowstone': 'D6B25A', 'sea_lantern': 'B8D8D0',
    'nether_brick': '452326', 'red_nether_brick': '6A1A1D', 'copper': 'C06B45', 'amethyst': '9A6FCF', 'lapis': '2F4FA8',
    'redstone': 'A51C10', 'coal': '303030', 'packed_ice': '8DB4F0', 'slime': '7EBF5E', 'honeycomb': 'E19A2A', 'resin': 'D8702A',
    'sculk': '0F2A33', 'crying_obsidian': '3A1260', 'obsidian': '1E1430', 'gilded_blackstone': '5B4B22', 'emerald': '2FBF5A',
    'blue_ice': '74A8F0', 'shroomlight': 'F0A050', 'honey': 'E8A030', 'dark_prismarine': '335B4F', 'echo': '0D4A5A',
    'ancient_debris': '6A4A3C', 'dragon': '9A3AB0',
}


def tones(base, count=5):
    """count tones round base, lightest first: lights warm and pale, shadows cool and deep."""
    import colorsys
    r, g, b = (int(base[i:i + 2], 16) / 255 for i in (0, 2, 4))
    h, s, v = colorsys.rgb_to_hsv(r, g, b)
    out = []
    for i in range(count):
        k = i - 1
        if k < 0:
            ss, vv = s * 0.75, v + (1 - v) * 0.45
        else:
            ss, vv = min(1.0, s * (1 + 0.1 * k) + 0.03 * k), v * (1 - 0.22 * k)
        if base == '303030' or v < 0.25:
            vv = min(1.0, vv + 0.12)
        rr, gg, bb = colorsys.hsv_to_rgb(h, max(0.0, min(1.0, ss)), max(0.0, min(1.0, vv)))
        out.append('%02X%02X%02X' % (round(rr * 255), round(gg * 255), round(bb * 255)))
    return out


# The vanilla block (or item) texture each material is drawn from, where its name alone does not find it.
TEXTURE = {
    'mud': 'block/packed_mud', 'basalt': 'block/basalt_side', 'deepslate': 'block/cobbled_deepslate', 'bone': 'block/bone_block_side',
    'hay': 'block/hay_block_side', 'kelp': 'block/dried_kelp_side', 'cactus': 'block/cactus_side', 'pumpkin': 'block/pumpkin_side',
    'snow': 'block/snow', 'cherry': 'block/cherry_planks', 'bamboo': 'block/bamboo_block', 'mangrove': 'block/mangrove_planks',
    'pale_oak': 'block/pale_oak_planks', 'crimson': 'block/crimson_stem', 'warped': 'block/warped_stem', 'quartz': 'block/quartz_block_side',
    'purpur': 'block/purpur_block', 'magma': 'block/magma', 'nether_brick': 'block/nether_bricks', 'red_nether_brick': 'block/red_nether_bricks',
    'copper': 'block/copper_block', 'amethyst': 'block/amethyst_block', 'lapis': 'block/lapis_block', 'redstone': 'block/redstone_block',
    'coal': 'block/coal_block', 'slime': 'block/slime_block', 'honeycomb': 'block/honeycomb_block', 'resin': 'block/resin_block',
    'emerald': 'block/emerald_block', 'honey': 'block/honey_block_side', 'echo': 'item/echo_shard',
    'ancient_debris': 'block/ancient_debris_side', 'dragon': 'block/dragon_egg',
}

_JAR = []


def vanilla(path):
    """A vanilla texture (path under textures/, no .png) as 16 wide RGBA, the first frame of an animated strip; None if missing."""
    import glob
    import io
    import os
    import zipfile
    from PIL import Image
    if not _JAR:
        root = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
        jars = [j for j in sorted(glob.glob(os.path.join(root, '.gradle', 'loom-cache', 'minecraftMaven', 'net', 'minecraft',
                                                         'minecraft-merged-*', '*', '*.jar'))) if 'sources' not in j]
        for jar in jars:
            z = zipfile.ZipFile(jar)
            if 'assets/minecraft/textures/item/iron_sword.png' in z.namelist():
                _JAR.append(z)
                break
        if not _JAR:
            raise SystemExit('no Minecraft jar with textures in .gradle/loom-cache; build once first')
    name = 'assets/minecraft/textures/%s.png' % path
    if name not in _JAR[0].namelist():
        return None
    img = Image.open(io.BytesIO(_JAR[0].read(name))).convert('RGBA')
    return img.crop((0, 0, img.width, img.width))


def block(name):
    """The material's own block texture, quantised: (tones lightest first as hex, 16 rows of tone indexes)."""
    from PIL import Image
    img = vanilla(TEXTURE.get(name, 'block/' + name))
    if img is None:
        return tones(MATS[name]), [[(x + y) % 3 + 1 for x in range(16)] for y in range(16)]
    # See-through pixels (slime, honey, an item texture) sit on the material's own colour.
    back = Image.new('RGBA', img.size, tuple(int(MATS[name][i:i + 2], 16) for i in (0, 2, 4)) + (255,))
    back.alpha_composite(img)
    img = back.resize((16, 16))
    px = [img.getpixel((x, y))[:3] for y in range(16) for x in range(16)]
    order = sorted(range(256), key=lambda i: -(0.3 * px[i][0] + 0.59 * px[i][1] + 0.11 * px[i][2]))
    groups = [order[i * 256 // 5:(i + 1) * 256 // 5] for i in range(5)]
    out, index = [], [0] * 256
    for g, members in enumerate(groups):
        out.append('%02X%02X%02X' % tuple(sum(px[i][c] for i in members) // len(members) for c in range(3)))
        for i in members:
            index[i] = g
    return out, [index[y * 16:(y + 1) * 16] for y in range(16)]


# Set stamps: every set has its own mark (a glyph or its negative in an accent colour) pressed into its icons and its worn
# textures, so two sets of a like colour never share a drawing.
GLYPHS = (
    '..#..|..#..|#####|..#..|..#..', '.###.|#...#|#...#|#...#|.###.', '##...|###..|.###.|..###|...##', '#...#|.#.#.|..#..|#...#|.#.#.',
    '#####|.....|#####|.....|#####', '#.#.#|#.#.#|#.#.#|#.#.#|#.#.#', '#.#.#|.#.#.|#.#.#|.#.#.|#.#.#', '..#..|.#.#.|#...#|.#.#.|..#..',
    '#####|#...#|#.#.#|#...#|#####', '#.#.#|.###.|#####|.###.|#.#.#', '##...|.##..|..##.|...##|....#', '..#..|.###.|#####|.....|.....',
    '#...#|.#.#.|..#..|.#.#.|#...#',
)


def lightness(name):
    r, g, b = (int(MATS[name][i:i + 2], 16) for i in (0, 2, 4))
    return 0.3 * r + 0.59 * g + 0.11 * b


# Each set gets its own stamp: sets of a like colour are given stamps that differ over most of the box.
def _cells(glyph, negative):
    """The stamp as a set of (x, y) in its 7 by 7 box: the 5 by 5 glyph stretched, or everything in the box it leaves out."""
    rows = glyph.split('|')
    return {(x, y) for y in range(7) for x in range(7) if (rows[y * 5 // 7][x * 5 // 7] == '#') != negative}


def _assign():
    """A glyph and a polarity for every set. Sets are taken in order of colour and each one gets the choice that differs most
    from the stamps already given to sets of a like colour, so two near twins never end up with similar stamps."""
    base = {n: [int(MATS[n][i:i + 2], 16) for i in (0, 2, 4)] for n in MATS}
    chosen = {}
    for name in sorted(MATS, key=lambda n: (lightness(n), n)):
        near = [m for m in chosen if sum((a - b) ** 2 for a, b in zip(base[name], base[m])) < 110 ** 2]
        best = None
        for g, glyph in enumerate(GLYPHS):
            for negative in (False, True):
                mine = _cells(glyph, negative)
                score = min([len(mine ^ _cells(*chosen[m])) for m in near] or [99])
                if best is None or score > best[0]:
                    best = (score, glyph, negative)
        chosen[name] = (best[1], best[2])
    return chosen


STAMP = _assign()


def accent(name):
    """The stamp colour as hex: the set's base colour pulled well away from its metal, toward white on dark sets and black on light ones."""
    base = [int(MATS[name][i:i + 2], 16) for i in (0, 2, 4)]
    toward = 255 if lightness(name) < 120 else 0
    return '%02X%02X%02X' % tuple(round(c + (toward - c) * 0.62) for c in base)


def stamp_cells(name):
    """The (x, y) cells, in a 7 by 7 box, of a set's stamp."""
    return sorted(_cells(*STAMP[name]))
