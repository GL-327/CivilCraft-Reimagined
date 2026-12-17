"""The grounds of the Capitol: forecourt, the two side buildings, gatehouse, boundary, road, garden and corner post.

Every spec has its own frame (x east, z south, y up, y 0 the ground course). Where it goes on the site, and where the
stations and seasonal pieces are, is written into each spec under "site" by build.py.
"""

from __future__ import annotations

import math

from lib import Canvas, ensure_light


# ============================================================================ forecourt

def forecourt() -> Canvas:
    W, D, H = 67, 60, 17
    pal = {
        "qs": "smooth_quartz",
        "q": "quartz_bricks",
        "qc": "chiseled_quartz_block",
        "qsl": "quartz_slab[type=bottom]",
        "bk": "polished_blackstone",
        "bb": "polished_blackstone_bricks",
        "bwp": "polished_blackstone_wall[east=none,west=none,north=none,south=none,up=true]",
        "wt": "water",
        "lv": "azalea_leaves[persistent=true]",
        "sl": "sea_lantern",
    }
    c = Canvas("capitol_forecourt", (W, H, D), pal)
    c.variants = {"qs": "q", "q": "qs", "bb": "bk", "bk": "bb"}
    cx, spawn_z = 33, 40

    # paving: tiles with dark joints every six and a light where the joints cross
    for x in range(W):
        for z in range(D):
            gx, gz = x % 6 == 3, z % 6 == 4
            c.set(x, 0, z, "sl" if gx and gz and x % 12 == 3 and z % 12 == 4 else "q" if gx or gz else "qs")
    for x in range(W):
        c.set(x, 0, 0, "bk" if x % 4 else "bb")
        c.set(x, 0, 1, "bb" if x % 2 else "qs")
    for z in range(D):
        c.set(0, 0, z, "bk" if z % 4 else "bb")
        c.set(W - 1, 0, z, "bk" if z % 4 else "bb")
    # the avenue from the spawn to the hall steps, 11 wide, dark edges and a pale lane
    for z in range(12, D):
        for x in range(28, 39):
            if x in (28, 38):
                role = "bk"
            elif x in (29, 37):
                role = "q"
            elif x in (31, 35) and z % 3:
                role = "bb"
            else:
                role = "qs"
            c.set(x, 0, z, role)
    for z in range(15, D, 6):
        c.set(cx, 0, z, "sl")
    # the spawn roundel: rings of dark and pale stone, a compass ring of eight sectors and the four points picked out
    for x in range(cx - 10, cx + 11):
        for z in range(spawn_z - 10, spawn_z + 11):
            d = math.hypot(x - cx, z - spawn_z)
            ang = int(((math.atan2(z - spawn_z, x - cx) + math.pi) / (2 * math.pi)) * 8) % 8
            if d <= 1.5:
                c.set(x, 0, z, "qc")
            elif d <= 3.5:
                c.set(x, 0, z, "q")
            elif d <= 4.5:
                c.set(x, 0, z, "bk")
            elif d <= 7.0:
                c.set(x, 0, z, "qs")
            elif d <= 8.0:
                c.set(x, 0, z, "bb")
            elif d <= 9.4:
                c.set(x, 0, z, "bk" if ang % 2 else "qc")
    for (dx, dz) in ((0, -6), (0, 6), (-6, 0), (6, 0)):
        c.set(cx + dx, 0, spawn_z + dz, "sl")
    # the monument bed north of the spawn: a round bed with a dark rim and four gaps
    mz = 22
    for x in range(cx - 6, cx + 7):
        for z in range(mz - 6, mz + 7):
            d = math.hypot(x - cx, z - mz)
            if 4.6 <= d <= 5.6:
                if abs(x - cx) <= 1 or abs(z - mz) <= 1:
                    c.set(x, 0, z, "qc")
                else:
                    c.set(x, 0, z, "bb")
                    c.set(x, 1, z, "bb" if (x + z) % 2 else "bk")
            elif d < 4.6:
                c.set(x, 0, z, "bk" if d > 2.2 else "q")
    for x in range(cx - 4, cx + 5):
        for z in range(mz - 4, mz + 5):
            d = math.hypot(x - cx, z - mz)
            if 2.6 <= d <= 4.2 and abs(x - cx) > 1 and abs(z - mz) > 1:
                c.set(x, 1, z, "lv")
                if (x + z) % 3 == 0:
                    c.set(x, 2, z, "lv")
    for dx in range(-1, 2):
        for dz in range(-1, 2):
            c.set(cx + dx, 0, mz + dz, "qc")
    # two fountain basins either side of the avenue, in front of the hall
    for (x1, x2) in ((12, 22), (44, 54)):
        for x in range(x1, x2 + 1):
            for z in range(4, 17):
                c.set(x, 0, z, "bk")
                if x in (x1, x2) or z in (4, 16):
                    c.set(x, 1, z, "qs" if (x + z) % 3 else "qc")
                else:
                    c.set(x, 1, z, "wt")
        mid = (x1 + x2) // 2
        c.set(mid, 1, 10, "bk")
        c.set(mid, 2, 10, "bk")
        c.set(mid, 3, 10, "sl")
        for (lx, lz) in ((x1, 4), (x1, 16), (x2, 4), (x2, 16)):
            c.set(lx, 2, lz, "bwp")
            c.set(lx, 3, lz, "bwp")
            c.set(lx, 4, lz, "sl")

    def standard(x, z):
        c.set(x, 0, z, "bb")
        for y in range(1, 6):
            c.set(x, y, z, "bwp")
        c.set(x, 6, z, "bk")
        c.set(x, 7, z, "sl")

    for z in range(16, D, 8):
        standard(26, z)
        standard(40, z)
    for x in range(8, W - 6, 12):
        if abs(x - cx) > 14:
            standard(x, 3)

    def mast(x, z):
        for dx in (0, 1):
            for dz in (0, 1):
                c.set(x + dx, 0, z + dz, "bk")
        c.set(x, 1, z, "bk")
        for y in range(2, 15):
            c.set(x, y, z, "bwp")
        c.set(x, 15, z, "bk")
        c.set(x, 16, z, "sl")

    for (x, z) in ((18, 34), (47, 34), (6, 28), (59, 28)):
        mast(x, z)
    # four beds in the corners of the plaza, a rim of dark stone and an empty soil slot in the middle of each
    beds = [(5, 10), (60, 10), (5, 52), (60, 52)]
    for (bx, bz) in beds:
        for dx in range(-2, 3):
            for dz in range(-2, 3):
                c.set(bx + dx, 0, bz + dz, "bb" if abs(dx) == 2 or abs(dz) == 2 else "bk")
                if abs(dx) == 2 or abs(dz) == 2:
                    c.set(bx + dx, 1, bz + dz, "bk" if (dx + dz) % 2 else "bb")
        for (dx, dz) in ((-1, -1), (1, -1), (-1, 1), (1, 1)):
            c.set(bx + dx, 1, bz + dz, "lv")
    # low hedges either side of the avenue with dark posts every six
    for z in range(26, 59):
        for x in (22, 23, 43, 44):
            if math.hypot(x - cx, z - spawn_z) > 11.5:
                c.set(x, 1, z, "bk" if z % 6 == 0 else "lv")
    # benches
    for (bx, bz) in ((20, 28), (46, 28), (20, 46), (46, 46)):
        for dz in range(0, 4):
            c.set(bx, 1, bz + dz, "qsl")
        c.set(bx, 1, bz - 1, "bb")
        c.set(bx, 1, bz + 4, "bb")
    c.zones = {"plaza": {"box": [1, 1, 2, 65, 1, 58], "lit": True}}
    c.entrances = [[cx, 1, 5], [1, 1, 49], [65, 1, 49]]
    ensure_light(c, floor_roles=("qs", "bb", "bk", "q"))
    c.break_runs()
    return c


# ============================================================================ contract office

def office() -> Canvas:
    W, D, H = 15, 37, 16
    pal = {
        "q": "quartz_bricks",
        "qs": "smooth_quartz",
        "bk": "polished_blackstone",
        "bb": "polished_blackstone_bricks",
        "sp": "spruce_planks",
        "sh": "spruce_slab[type=bottom]",
        "sy": "spruce_log[axis=y]",
        "sx": "spruce_log[axis=x]",
        "sz": "spruce_log[axis=z]",
        "ce": "cut_copper",
        "cw": "weathered_cut_copper",
        "ls": "weathered_cut_copper_stairs[facing=east,half=bottom]",
        "lw": "weathered_cut_copper_stairs[facing=west,half=bottom]",
        "lh": "lantern[hanging=true]",
        "lf": "lantern[hanging=false]",
    }
    c = Canvas("capitol_contract_office", (W, H, D), pal)
    c.variants = {"q": "qs", "qs": "q", "sp": "bb", "bb": "bk", "bk": "bb", "cw": "ce", "ce": "cw"}
    bays = (4, 11, 18, 25, 32)
    # floor: planks with a dark border and joints
    for x in range(W):
        for z in range(D):
            border = x in (0, W - 1) or z in (0, D - 1)
            c.set(x, 0, z, "bb" if border or (x + z) % 7 == 0 else "sp")
    # back wall (x 1) and end walls (z 1 and z D - 2): quartz between spruce posts, 7 high
    for y in range(1, 8):
        for z in range(1, D - 1):
            c.set(1, y, z, "q" if (z + y) % 9 else "qs")
        for x in range(1, 13):
            for z in (1, D - 2):
                c.set(x, y, z, "q" if (x + y) % 9 else "qs")
    # posts on the back wall every four, and slots high between them (no glass in this palette: open vents)
    for z in range(2, D - 2, 4):
        for y in range(1, 8):
            c.set(1, y, z, "sy")
    for z in range(1, D - 1):
        if (z - 2) % 4 in (1, 2):
            for y in (5, 6):
                c.set(1, y, z, "air")
    for x in (1, 4, 8, 12):
        for z in (1, D - 2):
            for y in range(1, 8):
                c.set(x, y, z, "sy")
    for z in (1, D - 2):
        for x in (5, 6, 7, 9, 10, 11):
            if x in (6, 10):
                for y in (4, 5, 6):
                    c.set(x, y, z, "air")
    # the front (east) is an open arcade: a low stone sill, posts every four and a log beam on top
    for z in range(1, D - 1):
        c.set(12, 1, z, "bb" if z % 3 else "bk")
    for z in range(1, D - 1, 4):
        for y in range(1, 8):
            c.set(12, y, z, "sy")
    # openings in the sill: three doors
    for z in (7, 14, 22, 30):
        c.set(12, 1, z, "air")
        c.set(12, 1, z + 1, "air")
    # beams: two long ones at the top of the walls and tie beams across every four
    for z in range(1, D - 1):
        c.set(1, 8, z, "sy" if (z - 2) % 4 == 0 else "sz")
        c.set(12, 8, z, "sy" if (z - 1) % 4 == 0 else "sz")
    for x in range(1, 13):
        for z in (1, D - 2):
            c.set(x, 8, z, "sy" if x in (4, 8) else "sx")
    for z in range(5, D - 2, 4):
        for x in range(2, 12):
            c.set(x, 8, z, "sy" if x in (4, 7, 10) else "sx")
    # the porch: posts two out from the front with a beam, and a stone step
    for z in range(1, D - 1, 4):
        for y in range(1, 8):
            c.set(14, y, z, "sy")
        c.set(13, 8, z, "sx")
        c.set(14, 8, z, "sx")
    for z in range(1, D - 1):
        c.set(14, 8, z, "sy" if (z - 1) % 4 == 0 else "sz")
        c.set(13, 0, z, "bk" if z % 2 else "bb")
        c.set(14, 0, z, "bb" if z % 3 else "bk")
    # roof: a gable with its ridge along z. Stairs rise to the east on the west slope and to the west on the east slope.
    for z in range(0, D):
        for k in range(0, 7):
            c.set(k, 9 + k, z, "ls")
            c.set(14 - k, 9 + k, z, "lw")
        c.set(7, 15, z, "ce" if z % 2 else "cw")
        if z % 6 == 0 and 0 < z < D - 1:
            for k in range(0, 7):
                c.set(k, 9 + k, z, "ce")
                c.set(14 - k, 9 + k, z, "ce")
    # the gable ends close the roof
    for z in (0, D - 1):
        for k in range(1, 7):
            for x in range(k + 1, 14 - k):
                c.set(x, 9 + k, z, "q" if (x + k) % 5 else "qs")
    # lanterns hang from the tie beams, stand on the counters and sit on the posts of the porch
    for z in range(5, D - 2, 4):
        for x in (4, 7, 10):
            c.set(x, 7, z, "lh")
    for z in bays:
        for dz in (-1, 0, 1):
            c.set(5, 1, z + dz, "sh")
        c.set(5, 2, z, "lf")
        # a dark plinth under each station spot
        for dz in (-1, 0, 1):
            for dx in (-1, 0, 1):
                c.set(3 + dx, 0, z + dz, "bk")
    for z in tuple(b - 1 for b in bays):
        c.set(11, 1, z, "lf")
    c.zones = {"office": {"box": [2, 1, 2, 11, 1, D - 3], "lit": True}}
    c.entrances = [[13, 1, 14], [13, 1, 30]]
    return c


# ============================================================================ shop row

def arcade() -> Canvas:
    W, D, H = 15, 44, 14
    pal = {
        "q": "quartz_bricks",
        "qs": "smooth_quartz",
        "qp": "quartz_pillar[axis=y]",
        "qc": "chiseled_quartz_block",
        "bk": "polished_blackstone",
        "bb": "polished_blackstone_bricks",
        "sp": "spruce_planks",
        "sh": "spruce_slab[type=bottom]",
        "st": "spruce_slab[type=top]",
        "ce": "cut_copper",
        "cw": "weathered_cut_copper",
        "co": "oxidized_cut_copper",
        "lh": "lantern[hanging=true]",
        "lf": "lantern[hanging=false]",
    }
    c = Canvas("capitol_shop_row", (W, H, D), pal)
    c.variants = {"q": "qs", "qs": "q", "bb": "bk", "bk": "bb", "cw": "co", "co": "cw", "sp": "bb"}
    # floor: stone tiles in the gallery, planks in the stalls
    for x in range(W):
        for z in range(D):
            if x >= 8:
                c.set(x, 0, z, "sp" if (x + z) % 5 else "bb")
            else:
                c.set(x, 0, z, "bk" if (x % 4 == 1 and z % 4 == 1) else "bb" if (x + z) % 2 else "qs")
    # the back wall (x 14) and the end walls, quartz with a dark base, 9 high
    for y in range(1, 10):
        for z in range(0, D):
            c.set(14, y, z, "q" if (z + y) % 7 else "qs")
        for x in range(2, 15):
            for z in (0, D - 1):
                c.set(x, y, z, "q" if (x + y) % 7 else "qs")
    for z in range(0, D):
        c.set(14, 1, z, "bb" if z % 3 else "bk")
        c.set(14, 2, z, "bb" if z % 3 else "bk")
    # partitions between the ten stalls: piers at z = 1 + 4k, going back from the column line to the back wall
    for k in range(0, 11):
        z = 1 + 4 * k
        for x in range(8, 14):
            for y in range(1, 8):
                c.set(x, y, z, "q" if (x + y) % 4 else "qc")
    # columns along the front, one per pier
    for k in range(0, 11):
        z = 1 + 4 * k
        c.set(1, 1, z, "qc")
        for y in range(2, 9):
            c.set(1, y, z, "qp")
        c.set(1, 9, z, "qc")
    # architrave on the columns: a dark beam carrying the roof
    for z in range(0, D):
        c.set(1, 9, z, "qc" if (z - 1) % 4 == 0 else "bb")
        c.set(0, 9, z, "bk" if z % 2 else "bb")
    # roof: flat, banded copper with an overhang to the front and a parapet
    for x in range(0, 15):
        for z in range(0, D):
            c.set(x, 10, z, "cw" if ((x // 3) + (z // 3)) % 2 else "co")
    for z in range(0, D):
        c.set(0, 11, z, "qs" if z % 4 else "qc")
        c.set(14, 11, z, "q" if z % 4 else "qc")
    for x in range(1, 14):
        for z in (0, D - 1):
            c.set(x, 11, z, "q" if x % 3 else "qc")
    for k in range(0, 11):
        c.set(1, 11, 1 + 4 * k, "ce")
    # the stalls: a counter across each, an awning over it, a lantern under the awning
    for k in range(0, 10):
        z0 = 2 + 4 * k
        for dz in range(0, 3):
            c.set(9, 1, z0 + dz, "sh")
            for y in (5,):
                c.set(8, y, z0 + dz, "sh" if dz != 1 else "st")
                c.set(9, y, z0 + dz, "st" if dz != 1 else "sh")
        c.set(9, 2, z0 + 1, "lf")
        c.set(8, 4, z0 + 1, "lh")
        # a dark plinth under the shopkeeper
        for dz in range(0, 3):
            for dx in (-1, 0, 1):
                c.set(11 + dx, 0, z0 + dz, "bk")
        # a pale lintel and a stripe over the stall opening
        for dz in range(0, 3):
            c.set(8, 8, z0 + dz, "qc" if dz == 1 else "bb")
            c.set(8, 7, z0 + dz, "bb")
    # standing lanterns on the gallery floor, between the columns
    for k in range(0, 11):
        z = 3 + 4 * k
        if z < D - 1:
            c.set(2, 1, z, "lf")
    for k in range(0, 10, 2):
        c.set(5, 1, 3 + 4 * k, "lf")
    c.set(12, 1, 42, "lf")
    c.zones = {"gallery": {"box": [2, 1, 1, 7, 1, 42], "lit": True}, "stalls": {"box": [8, 1, 1, 13, 1, 42], "lit": True}}
    c.entrances = [[1, 1, 2], [4, 1, 21]]
    return c


# ============================================================================ gatehouse

def gatehouse() -> Canvas:
    W, D, H = 25, 7, 23
    pal = {
        "q": "quartz_bricks",
        "qs": "smooth_quartz",
        "qp": "quartz_pillar[axis=y]",
        "qc": "chiseled_quartz_block",
        "bk": "polished_blackstone",
        "bb": "polished_blackstone_bricks",
        "cw": "weathered_cut_copper",
        "co": "oxidized_cut_copper",
        "ce": "cut_copper",
        "sl": "sea_lantern",
    }
    c = Canvas("capitol_gatehouse", (W, H, D), pal)
    c.variants = {"q": "qs", "qs": "q", "bb": "bk", "bk": "bb", "cw": "co", "co": "cw"}
    # the passage floor, 11 wide between the pylons
    for x in range(W):
        for z in range(D):
            c.set(x, 0, z, "bk" if (x + z) % 4 else "bb")
    for x in range(7, 18):
        for z in range(D):
            c.set(x, 0, z, "qs" if (x + z * 3) % 5 else "bb")
    for z in range(D):
        c.set(12, 0, z, "sl" if z in (1, 5) else "bk")
    # two pylons, 7 wide and 5 deep (z 1..5), 17 high, with a stepped base
    for (x1, x2) in ((0, 6), (18, 24)):
        for x in range(x1, x2 + 1):
            for z in range(1, 6):
                for y in range(1, 18):
                    c.set(x, y, z, "q" if (x + y + z) % 8 else "qs")
        for x in range(x1 + 1, x2):
            for z in (0, 6):
                for y in (1, 2):
                    c.set(x, y, z, "bb" if (x + y) % 3 else "bk")
        # pilaster strips on the faces, a dark band and a lit slot
        for z in (1, 5):
            for y in range(3, 17):
                c.set(x1 + 1, y, z, "qp")
                c.set(x2 - 1, y, z, "qp")
        for x in range(x1, x2 + 1):
            for z in (1, 5):
                c.set(x, 12, z, "bb" if (x - x1) % 2 else "bk")
        mid = (x1 + x2) // 2
        for z in (1, 5):
            for y in (5, 6, 7, 8, 9):
                c.set(mid, y, z, "sl")
        # cap: stepped copper pyramid on top
        for k in range(0, 3):
            for x in range(x1 + k, x2 + 1 - k):
                for z in range(1 + k, 6 - k):
                    c.set(x, 18 + k, z, "cw" if (x + z + k) % 2 else "co")
        c.set(mid, 21, 3, "ce")
        c.set(mid, 22, 3, "sl")
    # the ring across the passage: centre x 12, y 13, outer radius 5.5, inner 3.8, two thick (z 2 and 3)
    for x in range(7, 18):
        for y in range(1, 22):
            d = math.hypot(x - 12, y - 13)
            if 3.8 <= d <= 5.6:
                role = "ce" if int(round(math.atan2(y - 13, x - 12) * 6 / math.pi)) % 2 == 0 else "cw"
                for z in (2, 3, 4):
                    c.set(x, y, z, role)
    c.zones = {"passage": {"box": [7, 1, 0, 17, 1, 6], "lit": True}}
    c.entrances = [[12, 1, 0], [12, 1, 6]]
    ensure_light(c, floor_roles=("qs", "bb", "bk"))
    return c


# ============================================================================ boundary run, corner post, road, garden

def boundary() -> Canvas:
    W, D, H = 12, 3, 7
    pal = {
        "qs": "smooth_quartz",
        "qp": "quartz_pillar[axis=y]",
        "qc": "chiseled_quartz_block",
        "bk": "polished_blackstone",
        "bb": "polished_blackstone_bricks",
        "ib": "iron_bars[east=true,west=true,north=false,south=false]",
        "sl": "sea_lantern",
    }
    c = Canvas("capitol_boundary_run", (W, H, D), pal)
    # a pier 3 by 3 at the west end of each run, then a barred fence on a low dark sill
    for x in range(0, 3):
        for z in range(0, 3):
            c.set(x, 0, z, "bb")
            c.set(x, 1, z, "bk")
            for y in range(2, 5):
                c.set(x, y, z, "qs" if (x, z) == (1, 1) else "qp")
            c.set(x, 5, z, "qc")
    c.set(1, 6, 1, "sl")
    for x in range(3, 12):
        for z in range(0, 3):
            c.set(x, 0, z, "bb" if (x + z) % 3 else "bk")
        c.set(x, 0, 1, "bb")
        c.set(x, 1, 1, "bk" if x % 3 else "bb")
        c.set(x, 2, 1, "ib")
        c.set(x, 3, 1, "ib")
        c.set(x, 4, 1, "bk")
    c.entrances = [[5, 1, 0], [8, 1, 2]]
    return c


def corner_post() -> Canvas:
    W, D, H = 7, 7, 13
    pal = {
        "qs": "smooth_quartz",
        "q": "quartz_bricks",
        "qp": "quartz_pillar[axis=y]",
        "qc": "chiseled_quartz_block",
        "bk": "polished_blackstone",
        "bb": "polished_blackstone_bricks",
        "cw": "weathered_cut_copper",
        "co": "oxidized_cut_copper",
        "sl": "sea_lantern",
    }
    c = Canvas("capitol_corner_post", (W, H, D), pal)
    for x in range(W):
        for z in range(D):
            c.set(x, 0, z, "bb" if (x + z) % 2 else "bk")
    for x in range(1, 6):
        for z in range(1, 6):
            c.set(x, 1, z, "q" if (x + z) % 3 else "qc")
    for x in range(2, 5):
        for z in range(2, 5):
            c.set(x, 2, z, "bk")
    for x in range(2, 5):
        for z in range(2, 5):
            for y in range(3, 9):
                c.set(x, y, z, "qp")
    c.fill(2, 9, 2, 4, 9, 4, "qc")
    c.fill(3, 10, 3, 3, 10, 3, "cw")
    c.set(3, 11, 3, "co")
    c.set(3, 12, 3, "sl")
    for (x, z) in ((1, 1), (5, 1), (1, 5), (5, 5)):
        c.set(x, 2, z, "bk")
        c.set(x, 3, z, "sl")
    c.entrances = [[0, 1, 0], [6, 1, 6]]
    return c


def road() -> Canvas:
    W, D, H = 7, 16, 8
    pal = {
        "qs": "smooth_quartz",
        "bk": "polished_blackstone",
        "bb": "polished_blackstone_bricks",
        "bwp": "polished_blackstone_wall[east=none,west=none,north=none,south=none,up=true]",
        "sl": "sea_lantern",
    }
    c = Canvas("capitol_road", (W, H, D), pal)
    for z in range(D):
        for x in range(W):
            c.set(x, 0, z, "bb" if x in (0, 6) else "bk" if x in (1, 5) else "qs" if (x + z) % 7 else "bb")
    for z in (0, 8):
        for x in range(2, 5):
            c.set(x, 0, z, "bb")
    c.set(3, 0, 4, "sl")
    c.set(3, 0, 12, "sl")
    for (x, z) in ((0, 3), (6, 11)):
        c.set(x, 1, z, "bk")
        for y in range(2, 6):
            c.set(x, y, z, "bwp")
        c.set(x, 6, z, "bk")
        c.set(x, 7, z, "sl")
    c.entrances = [[3, 1, 0], [3, 1, 15]]
    return c


def garden() -> Canvas:
    W, D, H = 21, 44, 12
    pal = {
        "gr": "grass_block",
        "qs": "smooth_quartz",
        "qsl": "quartz_slab[type=bottom]",
        "lg": "oak_log[axis=y]",
        "fe": "oak_fence",
        "lv": "oak_leaves[persistent=true]",
        "sl": "sea_lantern",
    }
    c = Canvas("capitol_garden", (W, H, D), pal)
    for x in range(W):
        for z in range(D):
            c.set(x, 0, z, "gr")
    # paths of quartz: a loop with a cross
    for z in range(3, 41):
        for x in (3, 4):
            c.set(x, 0, z, "qs")
        for x in (16, 17):
            c.set(x, 0, z, "qs")
    for x in range(3, 18):
        for z in (3, 4, 39, 40):
            c.set(x, 0, z, "qs")
    for x in range(3, 18):
        for z in (21, 22):
            c.set(x, 0, z, "qs")
    # a round paved sitting place in the middle of the cross with a bench ring
    for x in range(W):
        for z in range(D):
            d = math.hypot(x - 10, z - 21.5)
            if d <= 3.6:
                c.set(x, 0, z, "qs")
            if 3.8 <= d <= 4.6 and not (abs(x - 10) < 1.6 or abs(z - 21.5) < 1.6):
                c.set(x, 1, z, "qsl")

    def tree(x, z, h):
        for y in range(1, h):
            c.set(x, y, z, "lg")
        for dx in range(-2, 3):
            for dz in range(-2, 3):
                for dy in range(0, 4):
                    r = dx * dx + dz * dz + (dy - 1) * (dy - 1) * 2
                    if r <= 7 and not (dx == 0 and dz == 0 and dy < 1):
                        yy = h - 2 + dy
                        if (dx, dz) == (0, 0) and yy < h:
                            continue
                        c.put(x + dx, yy, z + dz, "lv")

    for (x, z, h) in ((8, 8, 6), (13, 9, 7), (8, 15, 5), (14, 16, 6), (7, 29, 6), (14, 30, 7), (9, 35, 5), (13, 36, 6)):
        tree(x, z, h)
    # hedges along the outer edge with gaps every so often, and lamps on posts at the corners of the loop
    for z in range(6, 38):
        if z % 7 not in (0, 1):
            c.set(0, 1, z, "lv")
            c.set(W - 1, 1, z, "lv")
    for (x, z) in ((2, 2), (18, 2), (2, 41), (18, 41), (10, 12), (11, 31)):
        for y in range(1, 4):
            c.set(x, y, z, "fe")
        c.set(x, 4, z, "sl")
    c.entrances = [[3, 1, 3], [17, 1, 40]]
    c.break_runs()
    return c
