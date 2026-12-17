"""The wards of the Capitol: everything between the core and the boundary fence.

MFLUX built the Capitol as a working town for the contractors it sent through the tunnel, so the ring round the core
holds what such a town needs: the houses they lived in, the mast that carries the AI to every chip, a yard to drill in,
a depot for the caravans, allotments, a green and a row of lodging houses. The chips killed everyone but Division 5,
so the town stands furnished and empty.

The boundary is an octagon: straight fences at 84..86 out on each axis and diagonal fences whose outer face is at
|x| + |z| = 126 (the rampart pieces). Every ward is drawn in its own canvas and told where its corner lies in the site
frame, and nothing of a ward lies past |x| + |z| = DIAG or AXIS out on either axis.
"""

from __future__ import annotations

import math
import random

from lib import Canvas

DIAG = 119
AXIS = 81


def fits(ox: int, oz: int, x1: int, z1: int, x2: int, z2: int) -> bool:
    """True when the rectangle (x1, z1)..(x2, z2) of a ward whose corner is at (ox, oz) lies inside the wards' area."""
    for x in (x1, x2):
        for z in (z1, z2):
            sx, sz = ox + x, oz + z
            if abs(sx) + abs(sz) > DIAG or max(abs(sx), abs(sz)) > AXIS:
                return False
    return True


def clip(c: Canvas, ox: int, oz: int) -> None:
    sx, _, sz = c.size
    for x in range(sx):
        for z in range(sz):
            if not fits(ox, oz, x, z, x, z):
                c.g[x, :, z] = 0


def soft(c: Canvas, x: int, y: int, z: int, role: str) -> None:
    """Set a cell only if nothing is there yet, so a roof never cuts into the wall of a taller neighbour."""
    if c.inside(x, y, z) and c.g[x, y, z] == 0:
        c.set(x, y, z, role)


def house(c: Canvas, x0: int, z0: int, w: int, d: int, floors: int, R: dict, front: str = "s", chimney: bool = False,
          sides: tuple = (), gate: int = 0, hollow: bool = False) -> None:
    """A house with its ridge along x. Floors are four high. `front` is the side with the door ("s" or "n"); `gate` makes
    the door a wide opening instead; `hollow` leaves out the upper floors (a shed or a warehouse)."""
    x1, z1 = x0 + w - 1, z0 + d - 1
    H = 4 * floors
    fz, bz = (z1, z0) if front == "s" else (z0, z1)
    c.fill(x0, 0, z0, x1, 0, z1, R["floor"])
    for y in range(1, H + 1):
        for x in range(x0, x1 + 1):
            c.set(x, y, z0, R["wall"])
            c.set(x, y, z1, R["wall"])
        for z in range(z0, z1 + 1):
            c.set(x0, y, z, R["wall"])
            c.set(x1, y, z, R["wall"])
        for x, z in ((x0, z0), (x1, z0), (x0, z1), (x1, z1)):
            c.set(x, y, z, R["post"])
    xm, zm = (x0 + x1) // 2, (z0 + z1) // 2
    for k in range(1, floors + 1):
        y = 4 * k
        if k == floors or not hollow:
            c.fill(x0 + 1, y, z0 + 1, x1 - 1, y, z1 - 1, R["floor"])
            c.set(xm, y - 1, zm, R["lamp"])
        for x in range(x0 + 1, x1):
            c.set(x, y, z0, R["beamx"])
            c.set(x, y, z1, R["beamx"])
        for z in range(z0 + 1, z1):
            c.set(x0, y, z, R["beamz"])
            c.set(x1, y, z, R["beamz"])
    if R.get("winx"):
        for k in range(floors):
            yb = 4 * k + 2
            cols = [xm - 2, xm + 2] if k == 0 else [xm - 2, xm, xm + 2]
            if w > 11:
                cols = [x for x in range(x0 + 2, x1 - 1, 3) if abs(x - xm) > gate // 2 + 1 or k > 0]
            for x in cols:
                if x0 < x < x1:
                    for y in (yb, yb + 1):
                        c.set(x, y, fz, R["winx"])
                        c.set(x, y, bz, R["winx"])
            for side in sides:
                xs = x0 if side == "w" else x1
                for z in (zm - 1, zm + 1):
                    if z0 < z < z1:
                        for y in (yb, yb + 1):
                            c.set(xs, y, z, R["winz"])
    if gate:
        for x in range(xm - gate // 2, xm - gate // 2 + gate):
            for y in range(1, 5):
                c.set(x, y, fz, "air")
        for x in range(xm - gate // 2, xm - gate // 2 + gate):
            c.set(x, 5, fz, R["beamx"])
    else:
        c.set(xm, 1, fz, R["dl"])
        c.set(xm, 2, fz, R["du"])
    # knee walls under the eaves, then the roof, then the gables
    for x in range(x0, x1 + 1):
        c.set(x, H + 1, z0, R["wall"])
        c.set(x, H + 1, z1, R["wall"])
    top = H
    for k in range(0, (d + 3) // 2):
        za, zb = z0 - 1 + k, z1 + 1 - k
        if za > zb:
            break
        y = H + 1 + k
        top = y
        for x in range(x0, x1 + 1):
            put = c.put if x0 < x < x1 else (lambda a, b, cc, r: soft(c, a, b, cc, r))
            if za == zb:
                put(x, y, za, R["ridge"])
            else:
                put(x, y, za, R["roofS"])
                put(x, y, zb, R["roofN"])
        for z in range(za + 1, zb):
            soft(c, x0, y, z, R["wall"])
            soft(c, x1, y, z, R["wall"])
    if chimney and R.get("chimney"):
        cz = bz + (1 if front == "s" else -1)
        for y in range(H + 1, top + 3):
            c.put(x0 + 1, y, cz, R["chimney"])


def terrace(c: Canvas, ox: int, oz: int, xa: int, xb: int, z0: int, d: int, R: dict, rng: random.Random,
            front: str = "s", widths=(7, 7, 9), floors=(2, 2, 3)) -> int:
    """A row of houses sharing their side walls between xa and xb. Returns how many it built."""
    placed = []
    x = xa
    while x + min(widths) - 1 <= xb:
        w = rng.choice(widths)
        if x + w - 1 > xb:
            w = min(widths)
        if not fits(ox, oz, x, max(0, z0 - 1), x + w - 1, min(c.size[2] - 1, z0 + d)):
            x += 1
            continue
        placed.append((x, w))
        x += w - 1
    for i, (x, w) in enumerate(placed):
        sides = []
        if i == 0 or placed[i - 1][0] + placed[i - 1][1] - 1 != x:
            sides.append("w")
        if i == len(placed) - 1 or placed[i + 1][0] != x + w - 1:
            sides.append("e")
        house(c, x, z0, w, d, rng.choice(floors), R, front=front, chimney=rng.random() < 0.5, sides=tuple(sides))
    return len(placed)


def pave(c: Canvas, ox: int, oz: int, x1: int, z1: int, x2: int, z2: int, R: dict) -> None:
    """A street: paving with a kerb along both long edges, only where the ward may build."""
    along_x = (x2 - x1) >= (z2 - z1)
    for x in range(x1, x2 + 1):
        for z in range(z1, z2 + 1):
            if not fits(ox, oz, x, z, x, z) or c.g[x, 0, z] != 0:
                continue
            edge = (z in (z1, z2)) if along_x else (x in (x1, x2))
            c.set(x, 0, z, R["kerb"] if edge else R["pave"])


def lamp(c: Canvas, x: int, z: int, R: dict, height: int = 3) -> None:
    for y in range(1, height + 1):
        c.set(x, y, z, R["post"])
    c.set(x, height + 1, z, R["lampf"])


# ============================================================================ the contractors' quarter (north west)

def quarter() -> Canvas:
    ox, oz, W, D = -80, -79, 75, 38
    pal = {
        "q": "quartz_bricks",
        "qs": "smooth_quartz",
        "sp": "spruce_planks",
        "sy": "spruce_log[axis=y]",
        "sx": "spruce_log[axis=x]",
        "sz": "spruce_log[axis=z]",
        "dl": "spruce_door[facing=south,half=lower,hinge=left,open=false]",
        "du": "spruce_door[facing=south,half=upper,hinge=left,open=false]",
        "rs": "exposed_cut_copper_stairs[facing=south,half=bottom]",
        "rn": "exposed_cut_copper_stairs[facing=north,half=bottom]",
        "rc": "exposed_cut_copper",
        "gx": "glass_pane[east=true,west=true]",
        "gz": "glass_pane[north=true,south=true]",
        "lh": "lantern[hanging=true]",
        "lf": "lantern[hanging=false]",
    }
    c = Canvas("capitol_quarter", (W, 24, D), pal)
    c.variants = {"q": "qs", "qs": "q"}
    R = {"floor": "sp", "wall": "q", "post": "sy", "beamx": "sx", "beamz": "sz", "roofS": "rs", "roofN": "rn", "ridge": "rc",
         "dl": "dl", "du": "du", "winx": "gx", "winz": "gz", "lamp": "lh", "chimney": "qs", "pave": "q", "kerb": "qs",
         "lampf": "lf"}
    rng = random.Random(51)
    # the houses first, then the streets round them: three rows facing south
    terrace(c, ox, oz, 0, 69, 1, 10, R, rng)
    terrace(c, ox, oz, 0, 29, 15, 10, R, rng)
    terrace(c, ox, oz, 45, 69, 15, 10, R, rng)
    terrace(c, ox, oz, 0, 69, 29, 8, R, rng, floors=(2, 2, 2, 3))
    pave(c, ox, oz, 0, 11, 74, 14, R)
    pave(c, ox, oz, 0, 25, 74, 28, R)
    pave(c, ox, oz, 0, 37, 74, 37, R)
    pave(c, ox, oz, 71, 0, 74, 36, R)
    # the square in the middle row: a white needle with a lantern on top and lamps at the corners
    for x in range(30, 45):
        for z in range(15, 25):
            c.set(x, 0, z, "qs" if (x + z) % 4 == 0 else "q")
    for x in range(36, 39):
        for z in range(19, 22):
            c.set(x, 1, z, "q")
    for y in range(2, 8):
        c.set(37, y, 20, "qs" if y % 3 else "q")
    c.set(37, 8, 20, "lf")
    for x, z in ((31, 16), (43, 16), (31, 23), (43, 23)):
        lamp(c, x, z, R)
    for x in range(3, 71, 8):
        for z in (12, 26):
            if fits(ox, oz, x, z, x, z) and c.get(x, 0, z) in ("q", "qs") and c.g[x, 1, z] == 0:
                lamp(c, x, z, R)
    clip(c, ox, oz)
    c.entrances = [[73, 1, 12], [73, 1, 26]]
    return c


# ============================================================================ the signal quarter and the mast (north east)

def signal_quarter() -> Canvas:
    ox, oz, W, D = 6, -79, 74, 38
    pal = {
        "bb": "polished_blackstone_bricks",
        "bk": "polished_blackstone",
        "sp": "spruce_planks",
        "sy": "spruce_log[axis=y]",
        "sx": "spruce_log[axis=x]",
        "sz": "spruce_log[axis=z]",
        "dl": "spruce_door[facing=south,half=lower,hinge=right,open=false]",
        "du": "spruce_door[facing=south,half=upper,hinge=right,open=false]",
        "rs": "oxidized_cut_copper_stairs[facing=south,half=bottom]",
        "rn": "oxidized_cut_copper_stairs[facing=north,half=bottom]",
        "rc": "oxidized_cut_copper",
        "ce": "cut_copper",
        "gx": "glass_pane[east=true,west=true]",
        "gz": "glass_pane[north=true,south=true]",
        "lh": "lantern[hanging=true]",
        "lf": "lantern[hanging=false]",
    }
    c = Canvas("capitol_signal_quarter", (W, 60, D), pal)
    c.variants = {"bb": "bk", "bk": "bb"}
    R = {"floor": "sp", "wall": "bb", "post": "sy", "beamx": "sx", "beamz": "sz", "roofS": "rs", "roofN": "rn", "ridge": "rc",
         "dl": "dl", "du": "du", "winx": "gx", "winz": "gz", "lamp": "lh", "chimney": "bk", "pave": "bk", "kerb": "bb",
         "lampf": "lf"}
    rng = random.Random(52)
    terrace(c, ox, oz, 4, 73, 26, 10, R, rng)
    terrace(c, ox, oz, 29, 73, 2, 9, R, rng, floors=(2, 3))
    terrace(c, ox, oz, 29, 73, 14, 9, R, rng)
    pave(c, ox, oz, 0, 0, 3, 37, R)
    pave(c, ox, oz, 4, 23, 73, 25, R)
    pave(c, ox, oz, 27, 11, 73, 13, R)
    pave(c, ox, oz, 4, 36, 73, 37, R)
    # the plaza and the mast: MFLUX's relay, which carries the AI to every chip in the Capitol
    for x in range(5, 27):
        for z in range(1, 23):
            ring = max(abs(x - 16), abs(z - 12))
            c.set(x, 0, z, "bb" if ring % 3 == 0 else "bk")
    for x in range(12, 21):
        for z in range(8, 17):
            c.set(x, 1, z, "bb")
            if 13 <= x <= 19 and 9 <= z <= 15:
                c.set(x, 2, z, "bk")
    legs = [(0, 11, 3), (12, 23, 2), (24, 35, 1)]
    for lo, hi, r in legs:
        for y in range(lo + 3, hi + 4):
            for dx in (-r, r):
                for dz in (-r, r):
                    c.set(16 + dx, y, 12 + dz, "ce")
    for y in range(39, 50):
        c.set(16, y, 12, "ce")
    # rings every four up the legs: where the legs step in the ring is two wide, so the new legs stand on it
    for y in range(7, 39, 4):
        r = 3 if y < 15 else 2 if y < 27 else 1
        outer = r + 1 if y in (15, 27) else r
        for x in range(16 - outer, 17 + outer):
            for z in range(12 - outer, 13 + outer):
                ring = max(abs(x - 16), abs(z - 12))
                if r <= ring <= outer:
                    c.set(x, y, z, "rc")
        for x, z in ((16, 12 - r), (16, 12 + r), (16 - r, 12), (16 + r, 12)):
            if r > 1:
                c.set(x, y - 1, z, "lh")
    for y in (39,):
        for x in range(15, 18):
            for z in range(11, 14):
                c.set(x, y, z, "rc")
    c.set(16, 50, 12, "lf")
    for x, z in ((6, 2), (25, 2), (6, 21), (25, 21)):
        lamp(c, x, z, R, 4)
    for x in range(8, 72, 9):
        if c.get(x, 0, 24) in ("bk", "bb") and c.g[x, 1, 24] == 0:
            lamp(c, x, 24, R)
    clip(c, ox, oz)
    c.entrances = [[1, 1, 30], [10, 1, 24]]
    return c


# ============================================================================ the drill yard (west)

def drill_yard() -> Canvas:
    ox, oz, W, D = -79, -38, 29, 42
    pal = {
        "bb": "polished_blackstone_bricks",
        "bk": "polished_blackstone",
        "sp": "spruce_planks",
        "sy": "spruce_log[axis=y]",
        "sx": "spruce_log[axis=x]",
        "sz": "spruce_log[axis=z]",
        "ss": "spruce_stairs[facing=south,half=bottom]",
        "sn": "spruce_stairs[facing=north,half=bottom]",
        "hy": "hay_block[axis=y]",
        "tg": "target",
        "dl": "spruce_door[facing=south,half=lower,hinge=left,open=false]",
        "du": "spruce_door[facing=south,half=upper,hinge=left,open=false]",
        "lh": "lantern[hanging=true]",
        "lf": "lantern[hanging=false]",
    }
    c = Canvas("capitol_drill_yard", (W, 16, D), pal)
    c.variants = {"bb": "bk", "bk": "bb"}
    R = {"floor": "sp", "wall": "sp", "post": "sy", "beamx": "sx", "beamz": "sz", "roofS": "ss", "roofN": "sn", "ridge": "sp",
         "dl": "dl", "du": "du", "lamp": "lh", "pave": "bk", "kerb": "bb", "lampf": "lf"}
    # the armoury shed in the north east corner, its door onto the yard
    house(c, 18, 2, 9, 9, 1, R, hollow=True)
    # a low wall all round with gates east (to the contract office) and south (to the west road)
    for x in range(W):
        for z in range(D):
            if x in (0, W - 1) or z in (0, D - 1):
                gate = (x == W - 1 and 18 <= z <= 21) or (z == D - 1 and 12 <= x <= 15)
                c.set(x, 0, z, "bb")
                if not gate:
                    c.set(x, 1, z, "bb" if (x + z) % 5 else "bk")
                    c.set(x, 2, z, "bk")
    for x, z in ((0, 0), (W - 1, 0), (0, D - 1), (W - 1, D - 1), (W - 1, 17), (W - 1, 22), (11, D - 1), (16, D - 1)):
        lamp(c, x, z, R, 2)
    # the running track: a paved ring two wide
    for x in range(2, W - 2):
        for z in range(13, D - 2):
            ring = min(x - 2, W - 3 - x, z - 13, D - 3 - z)
            if ring in (0, 1):
                c.set(x, 0, z, "bk" if (x + z) % 7 else "bb")
    for z in range(18, 22):
        for x in range(W - 3, W - 1):
            c.set(x, 0, z, "bk")
    for x in range(12, 16):
        for z in range(D - 3, D - 1):
            c.set(x, 0, z, "bk")
    # the target range: targets on bales against the west wall, a firing line of logs further east
    for z in range(2, 11, 3):
        c.set(2, 1, z, "hy")
        c.set(2, 2, z, "tg")
        c.set(2, 1, z + 1, "hy")
    for z in range(1, 12):
        c.set(14, 0, z, "sz")
    # dummies inside the track: a bale on a post
    for x in range(7, 22, 4):
        for z in range(18, 34, 5):
            c.set(x, 1, z, "sy")
            c.set(x, 2, z, "hy")
    c.entrances = [[W - 2, 1, 19], [13, 1, D - 2]]
    return c


# ============================================================================ the depot (east)

def depot() -> Canvas:
    ox, oz, W, D = 50, -38, 30, 42
    pal = {
        "bb": "polished_blackstone_bricks",
        "bk": "polished_blackstone",
        "sp": "spruce_planks",
        "sy": "spruce_log[axis=y]",
        "sx": "spruce_log[axis=x]",
        "sz": "spruce_log[axis=z]",
        "rs": "weathered_cut_copper_stairs[facing=south,half=bottom]",
        "rn": "weathered_cut_copper_stairs[facing=north,half=bottom]",
        "rc": "weathered_cut_copper",
        "bu": "barrel[facing=up]",
        "bw": "barrel[facing=west]",
        "lh": "lantern[hanging=true]",
        "lf": "lantern[hanging=false]",
    }
    c = Canvas("capitol_depot", (W, 20, D), pal)
    c.variants = {"bb": "bk", "bk": "bb", "sp": "sx"}
    R = {"floor": "bk", "wall": "sp", "post": "sy", "beamx": "sx", "beamz": "sz", "roofS": "rs", "roofN": "rn", "ridge": "rc",
         "lamp": "lh", "pave": "bk", "kerb": "bb", "lampf": "lf"}
    # two long warehouses, their wide doors to the south, where the caravans load
    house(c, 2, 2, 26, 10, 2, R, gate=5, hollow=True)
    house(c, 2, 15, 26, 10, 2, R, gate=5, hollow=True)
    for x in range(W):
        for z in range(D):
            if c.g[x, 0, z] == 0 and (z >= 27 or z in (12, 13, 14) or x in (0, 1, W - 2, W - 1)):
                c.set(x, 0, z, "bb" if (x * 3 + z) % 5 == 0 else "bk")
    # goods inside the warehouses and stacked in the yard
    for z0 in (2, 15):
        for x in range(4, 26, 3):
            if abs(x - 14) > 3:
                for y in (1, 2):
                    c.set(x, y, z0 + 2, "bu")
                c.set(x, 1, z0 + 3, "bw")
    for x0, z0, h in ((3, 29, 3), (9, 33, 2), (17, 29, 2), (23, 34, 3), (4, 37, 1), (14, 37, 2)):
        for x in range(x0, x0 + 3):
            for z in range(z0, z0 + 2):
                for y in range(1, h + 1):
                    c.set(x, y, z, "bu" if (x + y + z) % 3 else "bw")
    # a loading stage along the south edge
    for x in range(2, W - 2):
        c.set(x, 1, D - 1, "sp" if x % 4 else "sy")
    for x, z in ((1, 27), (W - 2, 27), (1, D - 3), (W - 2, D - 3), (14, 13)):
        lamp(c, x, z, R)
    c.entrances = [[0, 1, 30], [W - 1, 1, 13]]
    return c


# ============================================================================ the allotments (south west)

def allotments() -> Canvas:
    ox, oz, W, D = -79, 15, 22, 46
    pal = {
        "fl": "farmland[moisture=7]",
        "w7": "wheat[age=7]",
        "w5": "wheat[age=5]",
        "w3": "wheat[age=3]",
        "wt": "water",
        "sp": "spruce_planks",
        "sy": "spruce_log[axis=y]",
        "sx": "spruce_log[axis=x]",
        "sz": "spruce_log[axis=z]",
        "ss": "spruce_stairs[facing=south,half=bottom]",
        "sn": "spruce_stairs[facing=north,half=bottom]",
        "dl": "spruce_door[facing=east,half=lower,hinge=left,open=false]",
        "du": "spruce_door[facing=east,half=upper,hinge=left,open=false]",
        "lh": "lantern[hanging=true]",
        "lf": "lantern[hanging=false]",
    }
    c = Canvas("capitol_allotments", (W, 12, D), pal)
    R = {"floor": "sp", "wall": "sp", "post": "sy", "beamx": "sx", "beamz": "sz", "roofS": "ss", "roofN": "sn", "ridge": "sp",
         "dl": "dl", "du": "du", "lamp": "lh", "pave": "sp", "kerb": "sz", "lampf": "lf"}
    rng = random.Random(53)
    # the tool shed in the north west corner, door to the east
    house(c, 1, 1, 7, 7, 1, R, front="s", hollow=True)
    c.set(4, 1, 7, "sp")
    c.set(4, 2, 7, "sp")
    c.set(7, 1, 4, "dl")
    c.set(7, 2, 4, "du")
    # beds of five rows, the middle one a water channel, with plank paths between
    for z in range(0, D):
        for x in range(0, W):
            if not fits(ox, oz, x, z, x, z) or c.g[x, 0, z] != 0:
                continue
            row = (z - 9) % 6
            if z < 9 and x < 10:
                c.set(x, 0, z, "sp" if z in (0, 8) or x == 9 else "sz")
            elif x in (0, W - 1) or (z >= 9 and row == 5) or z == 8:
                c.set(x, 0, z, "sp")
            elif (z < 9 and z == 4) or (z >= 9 and row == 2):
                c.set(x, 0, z, "wt")
            else:
                c.set(x, 0, z, "fl")
                c.set(x, 1, z, rng.choice(("w7", "w7", "w5", "w3")))
    # a scarecrow with a lantern for a head
    for x, z in ((15, 18), (8, 30)):
        if c.get(x, 0, z) == "fl":
            c.set(x, 1, z, "sy")
            c.set(x, 2, z, "sy")
            c.set(x - 1, 2, z, "sx")
            c.set(x + 1, 2, z, "sx")
            c.set(x, 3, z, "lf")
    for x, z in ((9, 8), (W - 1, 2), (0, 20), (W - 1, 26)):
        if fits(ox, oz, x, z, x, z):
            lamp(c, x, z, R, 2)
    clip(c, ox, oz)
    c.entrances = [[W - 1, 1, 14], [0, 1, 14]]
    return c


# ============================================================================ the green (south east)

def green() -> Canvas:
    ox, oz, W, D = 58, 15, 21, 46
    pal = {
        "ol": "oak_log[axis=y]",
        "al": "azalea_leaves[persistent=true]",
        "af": "flowering_azalea_leaves[persistent=true]",
        "q": "quartz_bricks",
        "qs": "smooth_quartz",
        "oe": "oak_stairs[facing=east,half=bottom]",
        "ow": "oak_stairs[facing=west,half=bottom]",
        "lf": "lantern[hanging=false]",
    }
    c = Canvas("capitol_green", (W, 12, D), pal)
    c.variants = {"q": "qs"}
    # a path winding north to south, with a little round lawn in the middle
    path = set()
    for z in range(D):
        cx = 9 + int(3 * math.sin(z / 6.0))
        for x in range(cx - 1, cx + 2):
            path.add((x, z))
    for z in range(16, 27):
        for x in range(2, 18):
            if 4.0 <= ((x - 9.5) ** 2 + (z - 21) ** 2) ** 0.5 <= 5.5:
                path.add((x, z))
    for x, z in path:
        if 0 <= x < W and fits(ox, oz, x, z, x, z):
            c.set(x, 0, z, "qs" if (x + z) % 5 == 0 else "q")
    # benches facing the path
    for z in (6, 14, 30, 38):
        cx = 9 + int(3 * math.sin(z / 6.0))
        for dz in (0, 1):
            if fits(ox, oz, cx + 3, z + dz, cx + 3, z + dz):
                c.set(cx + 3, 1, z + dz, "oe")
            if fits(ox, oz, cx - 3, z + dz, cx - 3, z + dz):
                c.set(cx - 3, 1, z + dz, "ow")
    # trees: a short trunk and a crown of azalea, some in flower
    rng = random.Random(54)
    for tx, tz in ((3, 3), (16, 6), (4, 12), (15, 15), (3, 28), (16, 27), (5, 36), (14, 34), (9, 21), (4, 43), (12, 41)):
        if not fits(ox, oz, tx - 2, tz - 2, tx + 2, tz + 2) or (tx, tz) in path:
            continue
        h = rng.choice((3, 4))
        for y in range(1, h + 1):
            c.set(tx, y, tz, "ol")
        for dx in range(-2, 3):
            for dz in range(-2, 3):
                for dy in range(0, 3):
                    if abs(dx) + abs(dz) + dy <= 3 and not (dx == 0 and dz == 0 and dy == 0):
                        x, y, z = tx + dx, h + dy, tz + dz
                        if c.inside(x, y, z) and c.g[x, y, z] == 0 and fits(ox, oz, x, z, x, z):
                            c.set(x, y, z, "af" if rng.random() < 0.3 else "al")
    for z in (1, 21, 44):
        cx = 9 + int(3 * math.sin(z / 6.0))
        if fits(ox, oz, cx + 2, z, cx + 2, z):
            for y in (1, 2):
                c.set(cx + 2, y, z, "ol")
            c.set(cx + 2, 3, z, "lf")
    clip(c, ox, oz)
    c.entrances = [[9, 1, 0], [10, 1, 20]]
    return c


# ============================================================================ the south row (lodging houses)

def south_row() -> Canvas:
    ox, oz, W, D = -52, 67, 105, 13
    pal = {
        "br": "bricks",
        "sp": "spruce_planks",
        "sy": "spruce_log[axis=y]",
        "sx": "spruce_log[axis=x]",
        "sz": "spruce_log[axis=z]",
        "dl": "spruce_door[facing=north,half=lower,hinge=left,open=false]",
        "du": "spruce_door[facing=north,half=upper,hinge=left,open=false]",
        "rs": "deepslate_tile_stairs[facing=south,half=bottom]",
        "rn": "deepslate_tile_stairs[facing=north,half=bottom]",
        "dt": "deepslate_tiles",
        "pd": "polished_deepslate",
        "gx": "glass_pane[east=true,west=true]",
        "gz": "glass_pane[north=true,south=true]",
        "lh": "lantern[hanging=true]",
        "lf": "lantern[hanging=false]",
    }
    c = Canvas("capitol_south_row", (W, 20, D), pal)
    c.variants = {"br": "sp", "pd": "dt"}
    R = {"floor": "sp", "wall": "br", "post": "sy", "beamx": "sx", "beamz": "sz", "roofS": "rs", "roofN": "rn", "ridge": "dt",
         "dl": "dl", "du": "du", "winx": "gx", "winz": "gz", "lamp": "lh", "chimney": "br", "pave": "pd", "kerb": "dt",
         "lampf": "lf"}
    rng = random.Random(55)
    terrace(c, ox, oz, 0, 46, 3, 10, R, rng, front="n", floors=(2, 2, 3))
    terrace(c, ox, oz, 58, 104, 3, 10, R, rng, front="n", floors=(2, 2, 3))
    pave(c, ox, oz, 0, 0, 46, 2, R)
    pave(c, ox, oz, 58, 0, 104, 2, R)
    for x in list(range(4, 46, 8)) + list(range(61, 104, 8)):
        if fits(ox, oz, x, 1, x, 1) and c.g[x, 0, 1] != 0:
            lamp(c, x, 0, R)
    clip(c, ox, oz)
    c.entrances = [[46, 1, 1], [58, 1, 1]]
    return c


# ============================================================================ the diagonal boundary fence

def rampart() -> Canvas:
    """One diagonal side of the boundary octagon: the run of the straight fence (a dark sill under iron bars between
    quartz piers) stepped corner to corner. Placed four times, turned. The fence line steps (k, k), (k, k + 1)."""
    S = 46
    pal = {
        "qs": "smooth_quartz",
        "qp": "quartz_pillar[axis=y]",
        "qc": "chiseled_quartz_block",
        "bk": "polished_blackstone",
        "bb": "polished_blackstone_bricks",
        "ia": "iron_bars[south=true,west=true,north=false,east=false]",
        "ib": "iron_bars[north=true,east=true,south=false,west=false]",
        "sl": "sea_lantern",
    }
    c = Canvas("capitol_rampart", (S, 8, S), pal)
    for x in range(S):
        for z in range(S):
            if -2 <= x - z <= 1:
                c.set(x, 0, z, "bb" if (x + z) % 3 else "bk")
    for k in range(S):
        for x, z, bars in ((k, k, "ia"), (k, k + 1, "ib")):
            if z < S:
                c.set(x, 1, z, "bk" if (x + z) % 3 else "bb")
                c.set(x, 2, z, bars)
                c.set(x, 3, z, bars)
                c.set(x, 4, z, "bk")
    for k in (11, 34):
        for x in range(k - 1, k + 2):
            for z in range(k, k + 3):
                c.set(x, 1, z, "bk")
                for y in range(2, 5):
                    c.set(x, y, z, "qs" if (x, z) == (k, k + 1) else "qp")
                c.set(x, 5, z, "qc")
        c.set(k, 6, k + 1, "sl")
    # a bastion half way along: a wider pier with a lantern on a short column
    m = 22
    for x in range(m - 2, m + 3):
        for z in range(m - 1, m + 4):
            c.set(x, 0, z, "bb")
            c.set(x, 1, z, "bk")
            for y in range(2, 5):
                c.set(x, y, z, "qp")
            c.set(x, 5, z, "qc")
    for y in (6, 7):
        c.set(m, y, m + 1, "qs")
    c.set(m, 7, m + 1, "sl")
    c.entrances = [[6, 1, 5], [40, 1, 39]]
    return c


MAKERS = {
    "capitol_quarter": quarter,
    "capitol_signal_quarter": signal_quarter,
    "capitol_drill_yard": drill_yard,
    "capitol_depot": depot,
    "capitol_allotments": allotments,
    "capitol_green": green,
    "capitol_south_row": south_row,
    "capitol_rampart": rampart,
}
