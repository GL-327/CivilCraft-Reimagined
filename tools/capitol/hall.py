"""The Capitol hall: a central Gate Hall under a tower, a colonnaded porch and two long pavilions.

Local frame: x west to east, z north (the front, facing the forecourt) to south (the back), y up. y 0 is the ground course.
The floor of the hall is the course at y 3, so a player stands in y 4.
"""

from __future__ import annotations

import math

from lib import Canvas

W, D, H = 69, 43, 61
CX = 34
F = 3  # floor course

PAL = {
    "q": "quartz_bricks",
    "qs": "smooth_quartz",
    "qp": "quartz_pillar[axis=y]",
    "qc": "chiseled_quartz_block",
    "qsl": "quartz_slab[type=bottom]",
    "qst": "quartz_slab[type=top]",
    "stS": "quartz_stairs[facing=south,half=bottom]",
    "stN": "quartz_stairs[facing=north,half=bottom]",
    "bb": "polished_blackstone_bricks",
    "bk": "polished_blackstone",
    "cw": "weathered_cut_copper",
    "co": "oxidized_cut_copper",
    "cc": "cut_copper",
    "gl": "glass",
    "sl": "sea_lantern",
}


def hall() -> Canvas:
    c = Canvas("capitol_hall", (W, H, D), PAL)
    c.variants = {"q": "qs", "qs": "q", "bb": "bk", "bk": "bb", "cw": "co", "co": "cw", "qp": "qc", "cc": "cw"}
    mx = lambda x: W - 1 - x  # noqa: E731

    def mfill(x1, y1, z1, x2, y2, z2, role):
        c.fill(x1, y1, z1, x2, y2, z2, role)
        c.fill(mx(x1), y1, z1, mx(x2), y2, z2, role)

    def mset(x, y, z, role):
        c.set(x, y, z, role)
        c.set(mx(x), y, z, role)

    # ---------------------------------------------------------------- podium, floor, steps
    for x in range(W):
        for z in range(6, 40):
            for y in range(0, 3):
                h = (x * 73 + y * 19 + z * 131 + (x * z) % 7) % 100
                c.set(x, y, z, "bk" if h < 24 else "bb")
    # The floor: smooth quartz tiles with dark joints every six blocks and a light where the joints cross.
    for x in range(W):
        for z in range(6, 40):
            gx, gz = x % 6 == 4, z % 6 == 3
            c.set(x, F, z, "sl" if gx and gz else "bb" if gx or gz else "qs")
    # Inlaid seal under the Gate: rings of copper and dark stone about the middle of the hall.
    for x in range(20, 49):
        for z in range(16, 36):
            d = math.hypot(x - CX, z - 26)
            if c.get(x, F, z) == "sl":
                continue
            if d <= 2.4:
                c.set(x, F, z, "cc")
            elif 5.0 <= d <= 5.9:
                c.set(x, F, z, "bk")
            elif 8.6 <= d <= 9.6:
                c.set(x, F, z, "cc")
            elif 12.2 <= d <= 12.9:
                c.set(x, F, z, "bk")
    # Front steps, three treads, each a stair and a block. Stairs rise to the south. A block stands in the stair row
    # every few places so the row is not one long line.
    gaps = (15, 21, 27, 34, 41, 47, 53)
    for k in range(3):
        z = 2 * k
        for x in range(10, 59):
            for y in range(1, k + 1):
                c.set(x, y, z, "bk" if (x * 3 + y + k) % 7 == 0 else "bb")
                c.set(x, y, z + 1, "bk" if (x * 5 + y + k) % 6 == 0 else "bb")
            c.set(x, k + 1, z, "qc" if x in gaps else "stS")
            c.set(x, k + 1, z + 1, "qs" if (x + k) % 5 else "qc")
    for x in range(10, 59):
        c.set(x, 0, 0, "bb")
        c.set(x, 0, 1, "bk" if x % 4 == 0 else "bb")
        for z in (2, 3, 4, 5):
            c.set(x, 0, z, "bk" if (x + z) % 4 == 0 else "bb")
    # Cheek walls beside the steps with a lit newel at the top.
    for x in (8, 9, 59, 60):
        for z in range(0, 6):
            top = 1 + z // 2
            for y in range(0, top + 1):
                c.set(x, y, z, "bk" if (y + z + x) % 3 else "bb")
    for x in (8, 60):
        c.set(x, 4, 5, "sl")
        c.set(x, 4, 4, "bb")
        c.set(x, 4, 3, "bb")
    for x in (9, 59):
        c.set(x, 4, 5, "cc")
    # Rear steps going down to the south.
    for k in range(3):
        z = 40 + k
        for x in range(26, 43):
            for y in range(0, 3 - k):
                c.set(x, y, z, "bb" if (x + y) % 3 else "bk")
            c.set(x, 3 - k, z, "qc" if x in (30, 38) else "stN")
    # Uplights set into the podium wall.
    for x in (3, 15, 61, 65):
        c.set(x, 1, 6, "sl")
    for z in (12, 18, 24, 30, 36):
        c.set(0, 1, z, "sl")
        c.set(68, 1, z, "sl")
    for x in (4, 10, 16, 22, 46, 52, 58, 64):
        c.set(x, 1, 39, "sl")
    # Podium edge band so the floor does not end in a bare line.
    for x in range(W):
        c.set(x, F, 6, "bk" if x % 4 else "cc")
        c.set(x, F, 39, "bk" if x % 4 else "cc")

    # ---------------------------------------------------------------- walls
    def wall_z(z_out, z_in, x1, x2, y1, y2, pilasters, windows, doors=()):
        """A wall two blocks thick running along x between z_out (the outer face) and z_in. Windows are (x1, x2, y1, y2)."""
        for x in range(x1, x2 + 1):
            for y in range(y1, y2 + 1):
                role = "q"
                if (y + x) % 11 == 0:
                    role = "qs"
                c.set(x, y, z_out, role)
                c.set(x, y, z_in, role)
        for x in pilasters:
            for y in range(y1, y2 + 1):
                c.set(x, y, z_out, "qp")
                c.set(x, y, z_in, "qp")
        for (a, b, ya, yb) in windows:
            for x in range(a, b + 1):
                for y in range(ya, yb + 1):
                    c.set(x, y, z_out, "air")
                    c.set(x, y, z_in, "gl")
        for (a, b, ya, yb) in doors:
            c.fill(a, ya, min(z_out, z_in), b, yb, max(z_out, z_in), "air")

    def wall_x(x_out, x_in, z1, z2, y1, y2, pilasters, windows, doors=()):
        for z in range(z1, z2 + 1):
            for y in range(y1, y2 + 1):
                role = "qs" if (y + z) % 11 == 0 else "q"
                c.set(x_out, y, z, role)
                c.set(x_in, y, z, role)
        for z in pilasters:
            for y in range(y1, y2 + 1):
                c.set(x_out, y, z, "qp")
                c.set(x_in, y, z, "qp")
        for (a, b, ya, yb) in windows:
            for z in range(a, b + 1):
                for y in range(ya, yb + 1):
                    c.set(x_out, y, z, "air")
                    c.set(x_in, y, z, "gl")
        for (a, b, ya, yb) in doors:
            c.fill(min(x_out, x_in), ya, a, max(x_out, x_in), yb, b, "air")

    # Central block: walls from y 4 to 25.
    cz_front = (14, 15)
    wall_z(14, 15, 18, 50, 4, 25,
           pilasters=[18, 19, 23, 24, 29, 30, 38, 39, 44, 45, 49, 50],
           windows=[(20, 22, 6, 13), (25, 28, 6, 13), (40, 43, 6, 13), (46, 48, 6, 13),
                    (20, 22, 21, 24), (25, 28, 21, 24), (40, 43, 21, 24), (46, 48, 21, 24),
                    (31, 37, 14, 17), (31, 37, 21, 24)],
           doors=[(31, 37, 4, 13)])
    # Dark frieze course along the whole front at y 18 to 19 above the porch.
    for x in range(18, 51):
        for z in (14, 15):
            c.set(x, 19, z, "bk" if x % 3 else "cc")
    # Door lintel
    for x in range(30, 39):
        c.set(x, 14, 14, "bb")
    c.fill(30, 4, 14, 30, 14, 15, "qp")
    c.fill(38, 4, 14, 38, 14, 15, "qp")
    c.fill(31, 18, 14, 37, 18, 15, "bk")
    # mullions on the great transom
    for x in (33, 35):
        for y in range(14, 18):
            c.set(x, y, 14, "q")
    wall_z(37, 38, 18, 50, 4, 25,
           pilasters=[18, 19, 21, 25, 30, 38, 43, 47, 49, 50],
           windows=[(26, 28, 17, 24), (40, 42, 17, 24), (31, 37, 17, 24), (22, 24, 17, 24), (44, 46, 17, 24)],
           doors=[])
    # the rear wall is three thick: z 36 to 38
    for x in range(20, 49):
        for y in range(4, 26):
            c.set(x, y, 36, "bb" if (x + y) % 5 else "bk")
    for (a, b) in ((22, 24), (44, 46)):
        c.fill(a, 4, 36, b, 9, 38, "air")
        c.fill(a - 1, 10, 36, b + 1, 10, 38, "bb")
        for y in range(4, 10):
            c.set(a - 1, y, 37, "qp")
            c.set(b + 1, y, 37, "qp")
    wall_x(18, 19, 16, 35, 4, 25, pilasters=[], windows=[], doors=[])
    wall_x(50, 49, 16, 35, 4, 25, pilasters=[], windows=[], doors=[])
    # corner piers at the four corners of the central block, taller than the walls
    for (x, z) in ((18, 14), (49, 14), (18, 37), (49, 37)):
        c.fill(x, 4, z, x + 1, 25, z + 1, "qp")

    # Pavilions (west x 0..17, east is the mirror). Front wall at z 10..11, rear wall at z 37..38.
    def pavilion(side: int) -> None:
        def X(x):
            return x if side == 0 else mx(x)

        def fillp(x1, y1, z1, x2, y2, z2, role):
            c.fill(X(x1), y1, z1, X(x2), y2, z2, role)

        def setp(x, y, z, role):
            c.set(X(x), y, z, role)

        # outer wall (west face x 0..1) with windows
        for z in range(10, 39):
            for y in range(4, 18):
                role = "qs" if (y + z) % 11 == 0 else "q"
                setp(0, y, z, role)
                setp(1, y, z, role)
        for z in (10, 11, 18, 24, 30, 37, 38):
            for y in range(4, 18):
                setp(0, y, z, "qp")
                setp(1, y, z, "qp")
        for (a, b) in ((13, 17), (19, 23), (25, 29), (31, 36)):
            for z in range(a, b + 1):
                for y in range(6, 16):
                    setp(0, y, z, "air")
                    setp(1, y, z, "gl")
        # window sills and heads
        for (a, b) in ((13, 17), (19, 23), (25, 29), (31, 36)):
            for z in range(a, b + 1):
                setp(0, 5, z, "bk")
                setp(0, 16, z, "bb")
        # front wall z 10..11 and rear z 37..38 across the pavilion
        for x in range(0, 18):
            for y in range(4, 18):
                role = "qs" if (x + y) % 11 == 0 else "q"
                for z in (10, 11, 37, 38):
                    setp(x, y, z, role)
        for x in (0, 1, 16, 17):
            for y in range(4, 18):
                for z in (10, 11, 37, 38):
                    setp(x, y, z, "qp")
        for z in (10, 11):
            for (a, b) in ((3, 5), (12, 14)):
                for x in range(a, b + 1):
                    for y in range(6, 14):
                        setp(x, y, z, "air" if z == 10 else "gl")
            # door, four wide
            for x in range(7, 11):
                for y in range(4, 11):
                    setp(x, y, z, "air")
        for x in range(7, 11):
            setp(x, 11, 10, "bb")
        fillp(6, 4, 10, 6, 11, 11, "qp")
        fillp(11, 4, 10, 11, 11, 11, "qp")
        # the rear windows
        for z in (37, 38):
            for (a, b) in ((3, 5), (12, 14)):
                for x in range(a, b + 1):
                    for y in range(6, 14):
                        setp(x, y, z, "air" if z == 38 else "gl")
        # dark string course round the pavilion at y 15 (above the windows)
        for z in range(10, 39):
            if z % 3:
                setp(0, 16, z, "bb") if c.get(X(0), 16, z) != "gl" else None
        # inner wall x 16..17 with the opening to the central hall
        for z in range(12, 37):
            for y in range(4, 18):
                role = "bb" if (y + z) % 5 else "bk"
                setp(16, y, z, role)
                setp(17, y, z, role)
        # arch into the hall: 6 wide, 8 high with square frame
        for z in range(23, 29):
            for y in range(4, 12):
                setp(16, y, z, "air")
                setp(17, y, z, "air")
        for z in range(22, 30):
            setp(16, 12, z, "qc")
            setp(17, 12, z, "qc")
        for z in (22, 29):
            for y in range(4, 12):
                setp(16, y, z, "qp")
                setp(17, y, z, "qp")
        # ceiling plate (y 18), quartz with a pattern
        for x in range(0, 18):
            for z in range(10, 39):
                setp(x, 18, z, "qs" if (x // 2 + z // 2) % 2 else "q")
        # hip roof of weathered copper, laid in bands
        for k in range(1, 9):
            for x in range(k, 18 - k):
                for z in range(10 + k, 39 - k):
                    band = ((x // 3) + (z // 3) + k) % 2
                    setp(x, 18 + k, z, "cw" if band else "co")
        for x in range(8, 10):
            for z in range(18, 31):
                setp(x, 26, z, "cc" if (z % 3) else "cw")
        # ridge lantern studs
        # inside: pilaster strips on the inner faces for rhythm
        for z in (18, 24, 30):
            for y in range(4, 15):
                setp(2, y, z, "qp")
        # a lit frieze round the inside of the ceiling
        for z in range(12, 37, 4):
            setp(2, 17, z, "sl")
            setp(15, 17, z, "sl")
        for x in range(2, 16, 4):
            setp(x, 17, 12, "sl")
            setp(x, 17, 36, "sl")
        # banded dado in the interior
        for z in range(12, 37):
            if z % 6 != 0:
                setp(2, 5, z, "bb")
                setp(15, 5, z, "bb")
        # window niches: sill inside
        # capitals and bases on the pilasters, a cornice over the front and rear, mullions in the tall windows
        for z in (10, 11, 18, 24, 30, 37, 38):
            setp(0, 17, z, "qc")
            setp(1, 17, z, "qc")
            setp(0, 4, z, "bk")
        for x in (0, 1, 6, 11, 16, 17):
            for z in (10, 37):
                setp(x, 17, z, "qc")
                setp(x, 4, z, "bk")
        for x in range(0, 18):
            setp(x, 17, 9, "qc" if x % 4 == 2 else "qst")
            setp(x, 17, 39, "qc" if x % 4 == 2 else "qst")
        for (a, b) in ((13, 17), (19, 23), (25, 29), (31, 36)):
            m = (a + b) // 2
            for y in range(6, 16):
                setp(0, y, m, "qp")
                setp(1, y, m, "qp")
        # counters and tiles under the station spots; the spots are rows at x 3 and x 14
        for z in (14, 18, 22, 30, 34):
            for (sx_, cx_) in ((3, 5), (14, 12)):
                for dz in (-1, 0, 1):
                    setp(cx_, 4, z + dz, "qsl")
                setp(sx_ - (1 if sx_ == 3 else -1), 7, z, "sl")
                for dz in (-1, 0, 1):
                    setp(sx_, F, z + dz, "cc")
        # planters on the terrace in front of the pavilion: a ring of dark stone round an empty soil cell
        for px in (4, 13):
            for dx in (-1, 0, 1):
                for dz in (-1, 0, 1):
                    if (dx, dz) != (0, 0):
                        setp(px + dx, 4, 8 + dz, "bb")
        # a small ring over the door: the mark of the tower again, with a lit core
        for (x, y, role) in ((8, 15, "cc"), (9, 15, "cc"), (7, 14, "cc"), (10, 14, "cc"), (7, 13, "cc"), (10, 13, "cc"),
                             (8, 12, "cc"), (9, 12, "cc"), (8, 14, "sl"), (9, 14, "sl"), (8, 13, "sl"), (9, 13, "sl")):
            setp(x, y, 10, role)
        # corner turrets, small, on the pavilion front corners
        for x0 in (0, 16):
            fillp(x0, 19, 10, x0 + 1, 21, 11, "qp")
            fillp(x0, 22, 10, x0 + 1, 22, 11, "cc")
            setp(x0, 23, 10, "sl")

    pavilion(0)
    pavilion(1)

    # ---------------------------------------------------------------- portico
    cols = [(17, 18), (23, 24), (29, 30), (38, 39), (44, 45), (50, 51)]
    for (a, b) in cols:
        c.fill(a, 4, 7, b, 4, 8, "qc")
        c.fill(a, 5, 7, b, 13, 8, "qp")
        c.fill(a, 14, 7, b, 14, 8, "qc")
    # architrave and frieze
    for x in range(16, 53):
        c.set(x, 15, 7, "bk")
        c.set(x, 15, 8, "bk")
        c.set(x, 16, 7, "bb" if x % 6 else "bk")
        c.set(x, 16, 8, "bb")
        c.set(x, 17, 6, "qc" if x % 3 else "q")
    for (a, b) in ((19, 22), (25, 28), (31, 37), (40, 43), (46, 49)):
        for x in range(a + (b - a) // 2 - 1 if b - a > 3 else a + 1, a + (b - a) // 2 + 2 if b - a > 3 else b):
            c.set(x, 16, 7, "sl")
    # roof plate of the porch: y 18, with a parapet
    for x in range(16, 53):
        for z in range(6, 14):
            c.set(x, 18, z, "qs" if (x // 2 + z) % 2 else "q")
    for x in range(16, 53):
        c.set(x, 19, 6, "qsl" if x % 2 else "q")
    for z in range(6, 14):
        c.set(16, 19, z, "qsl" if z % 2 else "q")
        c.set(52, 19, z, "qsl" if z % 2 else "q")
    # underside lights in the porch ceiling
    for x in (20, 26, 34, 42, 48):
        c.set(x, 18, 9, "sl")
        c.set(x, 18, 12, "sl")
    # the cheek of the porch: low walls at each end
    for z in range(6, 14):
        for y in range(4, 7):
            c.set(16, y, z, "bk" if z % 3 else "bb")
            c.set(52, y, z, "bk" if z % 3 else "bb")
    c.fill(16, 7, 6, 16, 7, 13, "qsl")
    c.fill(52, 7, 6, 52, 7, 13, "qsl")

    # ---------------------------------------------------------------- mezzanine and the void
    # slab at y 15 over the interior (x 20..48, z 16..35) with the void x 26..42 z 18..35 left open
    for x in range(20, 49):
        for z in range(16, 36):
            if 26 <= x <= 42 and z >= 18:
                continue
            gx, gz = x % 6 == 4, z % 6 == 3
            c.set(x, 15, z, "sl" if gx and gz else "bb" if gx or gz else "qs")
    # rails round the void on the slab
    for z in range(18, 36):
        for x in (25, 43):
            c.set(x, 16, z, "qc" if z % 4 == 0 else "q")
    for x in range(25, 44):
        c.set(x, 16, 17, "qc" if x % 4 == 0 else "q")
    # gaps for the stair landings are not needed: the stairs arrive from the aisle side.
    # columns under the slab edge
    for (x, z) in ((25, 17), (43, 17), (25, 22), (43, 22), (25, 28), (43, 28), (25, 34), (43, 34),
                   (30, 17), (38, 17), (34, 17)):
        c.fill(x, 4, z, x, 4, z, "qc")
        c.fill(x, 5, z, x, 13, z, "qp")
        c.set(x, 14, z, "qc")
    # the flights: x 20..21 (west) and 47..48 (east), rising to the north, from z 35 (y 4) to z 24 (y 15)
    for side in (0, 1):
        for k in range(12):
            y = 4 + k
            z = 35 - k
            for x in ((20, 21) if side == 0 else (47, 48)):
                c.set(x, y, z, "stN")
                # open the slab above the top steps
                if y + 1 >= 15 and y != 15:
                    c.set(x, 15, z, "air")
        # keep a rail on the inner edge of each flight above the slab line
    # ---------------------------------------------------------------- the ring of the Gate and the rear wall
    gx, gy = CX, 12
    for x in range(W):
        for y in range(4, 22):
            d = math.hypot(x - gx, y - gy)
            if 6.0 <= d <= 8.2:
                role = "cc" if (int(round(math.atan2(y - gy, x - gx) * 8 / math.pi)) % 2 == 0) else "cw"
                if 7.0 <= d <= 7.4:
                    role = "co"
                c.set(x, y, 34, role)
                c.set(x, y, 35, role)
            if d <= 6.4:
                c.set(x, y, 36, "sl" if d <= 5.6 else "bk")
    # the back of the hall behind the ring, dark with a lit disc
    for x in range(26, 43):
        for y in range(4, 26):
            if c.get(x, y, 36) == "air":
                c.set(x, y, 36, "bb" if (x + y) % 4 else "bk")
    # dais in front of the ring
    for x in range(27, 42):
        for z in range(29, 34):
            d = math.hypot(x - CX, z - 34)
            if d <= 6.4:
                c.set(x, 4, z, "qs" if d > 3 else "cc")
    for x in range(CX - 2, CX + 3):
        c.set(x, 4, 28, "qsl") if abs(x - CX) < 2 else None
    # the middle of the dais, where the gate stands, kept clear above

    # ---------------------------------------------------------------- roof plate of the central block, tower
    for x in range(18, 51):
        for z in range(14, 39):
            if 26 <= x <= 42 and 18 <= z <= 35:
                continue
            band = ((x // 3) + (z // 3)) % 2
            c.set(x, 26, z, "qs" if band else "q")
    # parapet of the central block roof
    for x in range(18, 51):
        for z in (14, 38):
            c.set(x, 27, z, "qsl" if x % 2 else "q")
    for z in range(14, 39):
        for x in (18, 50):
            c.set(x, 27, z, "qsl" if z % 2 else "q")
    for (x, z) in ((18, 14), (49, 14), (18, 37), (49, 37)):
        c.fill(x, 27, z, x + 1, 35, z + 1, "qp")
        c.fill(x, 36, z, x + 1, 36, z + 1, "qc")
        c.fill(x, 37, z, x + 1, 37, z + 1, "cc")
    # stepped copper shoulders on the roof beside the tower, rising toward it
    for x in range(20, 24):
        for z in range(16, 38):
            for y in range(27, 27 + (x - 19) + 1):
                band = ((x // 2) + (z // 3) + y) % 2
                c.set(x, y, z, "cw" if band else "co")
                c.set(W - 1 - x, y, z, "cw" if band else "co")
    # tower: x 24..44, z 16..38, walls two thick, y 26..39
    tx1, tx2, tz1, tz2 = 24, 44, 16, 38
    for y in range(26, 40):
        for x in range(tx1, tx2 + 1):
            for z in range(tz1, tz2 + 1):
                if tx1 + 2 <= x <= tx2 - 2 and tz1 + 2 <= z <= tz2 - 2:
                    continue
                role = "qs" if (x + y + z) % 11 == 0 else "q"
                c.set(x, y, z, role)
    # tower corner piers
    for (x, z) in ((tx1, tz1), (tx2 - 1, tz1), (tx1, tz2 - 1), (tx2 - 1, tz2 - 1)):
        c.fill(x, 26, z, x + 1, 39, z + 1, "qp")
    # pilasters on every face of the tower
    for x in (28, 31, 37, 40):
        for y in range(26, 40):
            c.set(x, y, tz1, "qp")
            c.set(x, y, tz1 + 1, "qp")
    for z in (20, 27, 34):
        for y in range(26, 40):
            for x in (tx1, tx1 + 1, tx2 - 1, tx2):
                c.set(x, y, z, "qp")
    # tower windows: front, sides
    for (a, b) in ((25, 27), (41, 43)):
        for x in range(a, b + 1):
            for y in range(28, 38):
                c.set(x, y, tz1, "air")
                c.set(x, y, tz1 + 1, "gl")
    for (a, b) in ((22, 25), (29, 32)):
        for z in range(a, b + 1):
            for y in range(28, 38):
                for x in (tx1, tx2):
                    c.set(x, y, z, "air")
                c.set(tx1 + 1, y, z, "gl")
                c.set(tx2 - 1, y, z, "gl")
    for (a, b) in ((27, 30), (38, 41)):
        pass
    for (a, b) in ((26, 29), (39, 42)):
        for x in range(a, b + 1):
            for y in range(28, 38):
                c.set(x, y, tz2, "air")
                c.set(x, y, tz2 - 1, "gl")
    # emblem on the tower front: a ring with a lit slit
    for x in range(W):
        for y in range(26, 40):
            d = math.hypot(x - CX, y - 33)
            if 4.0 <= d <= 5.4:
                c.set(x, y, tz1, "cc" if int(round(math.atan2(y - 33, x - CX) * 6 / math.pi)) % 2 == 0 else "cw")
            elif d <= 3.2 and (abs(x - CX) <= 0 or d <= 1.5):
                c.set(x, y, tz1, "sl")
            elif d <= 3.6:
                c.set(x, y, tz1, "bk")
    for x in range(26, 43):
        for y in range(26, 40):
            c.set(x, y, 36, "bb" if (x + y) % 4 else "bk")
    for x in range(27, 42, 2):
        c.set(x, 39, 36, "sl")
        c.set(x, 39, 18, "sl")
    for z in range(19, 36, 2):
        c.set(26, 39, z, "sl")
        c.set(42, 39, z, "sl")
    # emblem floor over the door: sill course
    for x in range(tx1, tx2 + 1):
        c.set(x, 26, tz1 - 0, "bk" if x % 3 else "cc")
    # string courses on the tower
    for x in range(tx1, tx2 + 1):
        c.set(x, 39, tz1, "bk" if x % 2 else "cc")
        c.set(x, 39, tz2, "bk" if x % 2 else "cc")
    for z in range(tz1, tz2 + 1):
        c.set(tx1, 39, z, "bk" if z % 2 else "cc")
        c.set(tx2, 39, z, "bk" if z % 2 else "cc")
    # tower ceiling plate at y 40 (the underside of the pyramid) with lanterns
    for x in range(tx1, tx2 + 1):
        for z in range(tz1, tz2 + 1):
            if (x % 4 == 0 and z % 4 == 2) and tx1 + 2 <= x <= tx2 - 2 and tz1 + 2 <= z <= tz2 - 2:
                c.set(x, 40, z, "sl")
            else:
                c.set(x, 40, z, "qs" if ((x // 2) + (z // 2)) % 2 else "q")
    # pyramid roof: plates y 41..51
    for k in range(0, 11):
        for x in range(tx1 + k, tx2 + 1 - k):
            for z in range(tz1 + k, tz2 + 1 - k):
                band = ((x // 3) + (z // 3) + k) % 2
                c.set(x, 41 + k, z, "cw" if band else "co")
    # ridge cap and the spire
    for z in range(tz1 + 10, tz2 + 1 - 10):
        c.set(CX, 51, z, "cc")
    c.fill(CX, 52, 27, CX, 57, 27, "bk")
    c.set(CX, 58, 27, "cc")
    c.set(CX, 59, 27, "sl")
    c.set(CX, 60, 27, "cc")
    # steps of cornice round the pyramid foot
    # ---------------------------------------------------------------- zones, entrances
    c.zones = {
        "hall": {"box": [20, 4, 16, 48, 4, 36], "lit": True},
        "porch": {"box": [16, 4, 6, 52, 4, 13], "lit": True},
        "west_pavilion": {"box": [2, 4, 12, 15, 4, 36], "lit": True},
        "east_pavilion": {"box": [53, 4, 12, 66, 4, 36], "lit": True},
        "mezzanine": {"box": [20, 16, 16, 48, 16, 35], "lit": True},
    }
    c.entrances = [[CX, 4, 7], [23, 4, 39]]
    # dark skirting on every outer face: two courses of blackstone under the white
    def skirt(fixed, axis, lo, hi):
        for v in range(lo, hi + 1):
            for y in (4, 5):
                x, z = (v, fixed) if axis == "z" else (fixed, v)
                if c.get(x, y, z) in ("q", "qs"):
                    c.set(x, y, z, "bb" if (v + y) % 4 else "bk")

    for xs in ((0, 17), (51, 68)):
        skirt(10, "z", *xs)
        skirt(38, "z", *xs)
    skirt(14, "z", 18, 50)
    skirt(38, "z", 18, 50)
    skirt(0, "x", 10, 38)
    skirt(68, "x", 10, 38)
    # a dark band with lit studs across the pavilion fronts, and string courses on the tower
    for xs in ((0, 17), (51, 68)):
        for x in range(xs[0], xs[1] + 1):
            for z in (10, 38):
                if c.get(x, 16, z) in ("q", "qs"):
                    c.set(x, 16, z, "sl" if (x % 6 == 2) else "bb")
    for z in range(10, 39):
        for x in (0, 68):
            if c.get(x, 16, z) in ("q", "qs"):
                c.set(x, 16, z, "sl" if z % 6 == 4 else "bb")
    for x in range(24, 45):
        for z in (16, 38):
            c.set(x, 27, z, "bb" if x % 3 else "cc")
            c.set(x, 32, z, "bk" if x % 2 else "cc") if c.get(x, 32, z) in ("q", "qs") else None
    for z in range(16, 39):
        for x in (24, 44):
            c.set(x, 27, z, "bb" if z % 3 else "cc")
            if c.get(x, 32, z) in ("q", "qs"):
                c.set(x, 32, z, "bk" if z % 2 else "cc")
    # pinnacles at the four corners of the tower roof
    for (x, z) in ((24, 16), (44, 16), (24, 38), (44, 38)):
        for y in range(42, 45):
            c.set(x, y, z, "qp")
        c.set(x, 45, z, "cc")
        c.set(x, 46, z, "sl")
    # copper pilasters flanking the ring on the back wall
    for x in (25, 43):
        for y in range(4, 26):
            c.set(x, y, 36, "cc" if y % 3 else "cw")
    # the podium cell in the middle of the seal gets a dark ring marked in the floor
    for dx in (-1, 0, 1):
        for dz in (-1, 0, 1):
            c.set(CX + dx, F, 24 + dz, "bk")
    from lib import ensure_light
    ensure_light(c)
    return c


if __name__ == "__main__":
    from lib import summary

    cv = hall()
    n = cv.break_runs()
    print("run swaps", n)
    cv.write()
    print(summary("capitol_hall"))
