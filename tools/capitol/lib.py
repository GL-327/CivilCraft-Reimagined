"""A small drawing library for the Capitol specs.

A Canvas is a block grid (x, y, z) of palette roles. Draw on it with fill, set and the shape helpers, then call
write() to turn it into a structure spec: the grid is cut into as few fill ops as it will go. The ops never overlap,
so their order does not matter.
"""

from __future__ import annotations

import json
import math
import sys
from pathlib import Path

import numpy as np

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / "tools" / "structure-mcp"))

from structure_tool.checks import run_checks  # noqa: E402
from structure_tool.spec import build_grid, load_spec  # noqa: E402

STRUCTURES = ROOT / "structures"


class Canvas:
    def __init__(self, name: str, size: tuple[int, int, int], palette: dict[str, str]):
        self.name = name
        self.size = size
        self.palette = dict(palette)
        self.index = {role: i + 1 for i, role in enumerate(self.palette)}
        self.names = {i + 1: role for i, role in enumerate(self.palette)}
        self.g = np.zeros(size, dtype=np.int16)
        self.extra: dict = {}
        self.zones: dict = {}
        self.entrances: list = []
        self.variants: dict[str, str] = {}

    # ------------------------------------------------------------------ drawing

    def _v(self, role: str) -> int:
        if role in ("air", None):
            return 0
        return self.index[role]

    def inside(self, x: int, y: int, z: int) -> bool:
        sx, sy, sz = self.size
        return 0 <= x < sx and 0 <= y < sy and 0 <= z < sz

    def set(self, x: int, y: int, z: int, role: str) -> None:
        if not self.inside(x, y, z):
            raise ValueError(f"{self.name}: set outside at {(x, y, z)}")
        self.g[x, y, z] = self._v(role)

    def put(self, x: int, y: int, z: int, role: str) -> None:
        """Like set, but quietly ignores cells outside the canvas."""
        if self.inside(x, y, z):
            self.g[x, y, z] = self._v(role)

    def get(self, x: int, y: int, z: int) -> str:
        return "air" if self.g[x, y, z] == 0 else self.names[int(self.g[x, y, z])]

    def fill(self, x1, y1, z1, x2, y2, z2, role: str) -> None:
        lo = (min(x1, x2), min(y1, y2), min(z1, z2))
        hi = (max(x1, x2), max(y1, y2), max(z1, z2))
        for a, (l, h, s) in enumerate(zip(lo, hi, self.size)):
            if l < 0 or h >= s:
                raise ValueError(f"{self.name}: fill {lo}-{hi} outside {self.size} on axis {a}")
        self.g[lo[0]:hi[0] + 1, lo[1]:hi[1] + 1, lo[2]:hi[2] + 1] = self._v(role)

    def clear(self, x1, y1, z1, x2, y2, z2) -> None:
        self.fill(x1, y1, z1, x2, y2, z2, "air")

    def shell(self, x1, y1, z1, x2, y2, z2, role: str, t: int = 1, top: bool = True, bottom: bool = True) -> None:
        """The walls (and the lid and floor if asked) of a box, hollow inside."""
        self.fill(x1, y1, z1, x2, y2, z2, role)
        ix1, ix2, iz1, iz2 = x1 + t, x2 - t, z1 + t, z2 - t
        iy1 = y1 + (t if bottom else 0)
        iy2 = y2 - (t if top else 0)
        if ix1 <= ix2 and iz1 <= iz2 and iy1 <= iy2:
            self.clear(ix1, iy1, iz1, ix2, iy2, iz2)

    def mirror_x(self) -> None:
        """Make the grid symmetric by copying the west half over the east half."""
        sx = self.size[0]
        half = sx // 2
        self.g[sx - half:, :, :] = self.g[:half, :, :][::-1]

    def region(self, x1, y1, z1, x2, y2, z2):
        return self.g[x1:x2 + 1, y1:y2 + 1, z1:z2 + 1]

    # ------------------------------------------------------------------ safety net

    def break_runs(self, limit: int = 12) -> int:
        """Swap one block of any straight run of `limit` or more identical blocks for its variant. Returns the swaps."""
        swaps = 0
        sx, sy, sz = self.size
        var = {self.index[a]: self.index[b] for a, b in self.variants.items() if a in self.index and b in self.index}
        for _ in range(6):
            changed = False
            for y in range(1, sy - 1):
                for axis in (0, 2):
                    n = sx if axis == 0 else sz
                    m = sz if axis == 0 else sx
                    for other in range(m):
                        line = self.g[:, y, other] if axis == 0 else self.g[other, y, :]
                        run_start = 0
                        for i in range(1, n + 1):
                            if i == n or line[i] != line[run_start]:
                                length = i - run_start
                                if line[run_start] != 0 and length >= limit and int(line[run_start]) in var:
                                    mid = run_start + length // 2
                                    if axis == 0:
                                        self.g[mid, y, other] = var[int(line[run_start])]
                                    else:
                                        self.g[other, y, mid] = var[int(line[run_start])]
                                    swaps += 1
                                    changed = True
                                run_start = i
            if not changed:
                break
        return swaps

    # ------------------------------------------------------------------ output

    def _boxes(self):
        """Cut the grid into boxes: per layer greedy rectangles, then equal rectangles of neighbouring layers joined."""
        sx, sy, sz = self.size
        open_boxes: dict[tuple, list] = {}
        done = []
        for y in range(sy):
            layer = self.g[:, y, :].copy()
            rects = []
            used = np.zeros((sx, sz), dtype=bool)
            for x in range(sx):
                for z in range(sz):
                    v = layer[x, z]
                    if v == 0 or used[x, z]:
                        continue
                    z2 = z
                    while z2 + 1 < sz and layer[x, z2 + 1] == v and not used[x, z2 + 1]:
                        z2 += 1
                    x2 = x
                    while x2 + 1 < sx and all(layer[x2 + 1, zz] == v and not used[x2 + 1, zz] for zz in range(z, z2 + 1)):
                        x2 += 1
                    used[x:x2 + 1, z:z2 + 1] = True
                    rects.append((int(v), x, z, x2, z2))
            keys = set(rects)
            for key in list(open_boxes):
                if key not in keys:
                    done.append((key, open_boxes.pop(key)))
            for key in rects:
                if key in open_boxes:
                    open_boxes[key][1] = y
                else:
                    open_boxes[key] = [y, y]
        for key, span in open_boxes.items():
            done.append((key, span))
        return done

    def write(self, extra: dict | None = None, rules: dict | None = None) -> Path:
        sx, sy, sz = self.size
        top = int(np.argwhere(self.g != 0)[:, 1].max()) + 1
        if top < sy:
            self.g = self.g[:, :top, :]
            self.size = (sx, top, sz)
            sy = top
        ops = []
        for (v, x1, z1, x2, z2), (y1, y2) in sorted(self._boxes(), key=lambda b: (b[1][0], b[0][1], b[0][2])):
            role = self.names[v]
            if (x1, y1, z1) == (x2, y2, z2):
                ops.append({"op": "set", "pos": [x1, y1, z1], "block": role})
            else:
                ops.append({"op": "fill", "box": [x1, y1, z1, x2, y2, z2], "block": role})
        doc: dict = {"name": self.name, "size": list(self.size), "palette": self.palette}
        doc["ops"] = ops
        if self.zones:
            doc["zones"] = self.zones
        doc["entrances"] = self.entrances
        if rules:
            doc["rules"] = rules
        doc.update(self.extra)
        if extra:
            doc.update(extra)
        path = STRUCTURES / f"{self.name}.json"
        lines = ['{']
        keys = list(doc)
        for i, key in enumerate(keys):
            if key == "ops":
                body = "[\n" + ",\n".join(" " + json.dumps(op, separators=(",", ":")) for op in doc[key]) + "\n]"
            else:
                body = json.dumps(doc[key], separators=(",", ":"))
            lines.append(f' "{key}": {body}' + ("," if i < len(keys) - 1 else ""))
        lines.append("}")
        path.write_text("\n".join(lines) + "\n", encoding="utf-8")
        return path


def check(name: str) -> dict:
    spec = load_spec(STRUCTURES / f"{name}.json")
    grid = build_grid(spec)
    return run_checks(spec, grid)


def summary(name: str) -> str:
    report = check(name)
    lines = [f"{name}: {report['size']} {report['verdict']}"]
    for c in report["checks"]:
        if c["status"] != "pass":
            lines.append(f"   {c['name']}: {c['status']}. {c['detail']}")
        elif c["name"] == "materials":
            lines.append(f"   materials: {c['detail']}")
    return "\n".join(lines)


def disc(cx: float, cy: float, r_in: float, r_out: float, w: int, h: int):
    """Cells (x, y) of an annulus centred at (cx, cy), r_in <= distance <= r_out, inside a w by h window."""
    out = []
    for x in range(w):
        for y in range(h):
            d = math.hypot(x - cx, y - cy)
            if r_in <= d <= r_out:
                out.append((x, y))
    return out


def diag(name: str, limit: int = 12) -> None:
    """Print where the long runs and the dark floor cells are, so they can be fixed."""
    import numpy as np
    from structure_tool.checks import _light_levels, _walkable

    spec = load_spec(STRUCTURES / f"{name}.json")
    grid = build_grid(spec)
    cells = grid.cells
    sx, sy, sz = cells.shape
    found = []
    for y in range(1, sy - 1):
        for axis in (0, 2):
            n = sx if axis == 0 else sz
            m = sz if axis == 0 else sx
            for other in range(m):
                line = cells[:, y, other] if axis == 0 else cells[other, y, :]
                s = 0
                for i in range(1, n + 1):
                    if i == n or line[i] != line[s]:
                        if line[s] != 0 and i - s >= limit:
                            found.append((y, "x" if axis == 0 else "z", other, s, i - 1, grid.names[int(line[s])]))
                        s = i
    for f in found[:40]:
        print("run y=%d along %s at other=%d from %d to %d: %s" % f)
    solid = cells != 0
    walk = _walkable(solid)
    light = _light_levels(grid, solid)
    for zname, zone in spec.zones.items():
        b = zone["box"]
        sl = (slice(b[0], b[3] + 1), slice(b[1], b[4] + 1), slice(b[2], b[5] + 1))
        dark = np.argwhere(walk[sl] & (light[sl] <= 7))
        pts = [(int(p[0]) + b[0], int(p[1]) + b[1], int(p[2]) + b[2]) for p in dark]
        if pts:
            print("dark in", zname, pts[:30])


def ensure_light(c: "Canvas", floor_roles=("qs", "bb", "bk", "q", "cc"), light_role: str = "sl", passes: int = 12) -> int:
    """Put a light into the floor under any lit-zone cell that is still dark, until the zones are lit. Returns the lights added."""
    from structure_tool.checks import _light_levels, _walkable
    from structure_tool.spec import AIR_ID, Grid, normalise_id

    added = 0
    names = [AIR_ID] + [normalise_id(c.palette[role]) for role in c.palette]
    for _ in range(passes):
        grid = Grid(cells=c.g.copy(), names=names)
        solid = c.g != 0
        walk = _walkable(solid)
        light = _light_levels(grid, solid)
        dark_total = 0
        for zone in c.zones.values():
            if not zone.get("lit"):
                continue
            b = zone["box"]
            sl = (slice(b[0], b[3] + 1), slice(b[1], b[4] + 1), slice(b[2], b[5] + 1))
            pts = np.argwhere(walk[sl] & (light[sl] <= 7))
            dark_total += len(pts)
            # light the darkest first, then recheck: one light often fixes its neighbours
            for p in pts[:: 3]:
                x, y, z = int(p[0]) + b[0], int(p[1]) + b[1], int(p[2]) + b[2]
                if y > 0 and c.get(x, y - 1, z) in floor_roles:
                    c.set(x, y - 1, z, light_role)
                    added += 1
        if dark_total == 0:
            break
    return added
