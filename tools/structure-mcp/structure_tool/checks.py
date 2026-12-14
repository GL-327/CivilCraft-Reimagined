"""Rubric checks that run on the block grid, no game needed."""

from __future__ import annotations

import heapq
import json
from collections import deque
from pathlib import Path

import numpy as np

from .spec import LIGHT_LEVELS, Grid, Spec, base_id, family, region_of

DEFAULT_RULES = {
    "max_materials": 5,  # materials: a block, the shapes cut from it and its close variants count once
    "max_blocks": 16,  # distinct block ids and states in all, so variants do not turn into noise
    "min_headroom": 6,  # air blocks above a boss's feet
    "flat_run": 12,  # identical blocks in a straight line before it reads as a flat wall
    "min_entrances": 2,
    "dark_light": 7,  # block light at or below this lets hostile mobs spawn
}


def run_checks(spec: Spec, grid: Grid) -> dict:
    rules = {**DEFAULT_RULES, **spec.rules}
    cells = grid.cells
    solid = cells != 0
    walk = _walkable(solid)
    light = _light_levels(grid, solid)
    checks = [
        _blocks(grid.names),
        _materials(cells, grid.names, rules),
        _floating(solid),
        _flat_runs(cells, rules),
        _boss(spec, walk, solid, rules),
        _entrances(spec, walk, solid, rules),
        _zones(spec, walk, light, rules),
    ]
    statuses = {c["status"] for c in checks}
    verdict = "fail" if "fail" in statuses else "warn" if "warn" in statuses else "pass"
    return {
        "structure": spec.name,
        "size": list(spec.size),
        "verdict": verdict,
        "rules": rules,
        "checks": checks,
    }


def _walkable(solid: np.ndarray) -> np.ndarray:
    """A cell is walkable when a player fits in it, and the ground is under it."""
    air = ~solid
    headroom = np.zeros_like(air)
    headroom[:, :-1, :] = air[:, :-1, :] & air[:, 1:, :]
    floor = np.ones_like(solid)  # the bottom layer stands on the ground
    floor[:, 1:, :] = solid[:, :-1, :]
    return air & headroom & floor


def _known_blocks() -> set[str]:
    path = Path(__file__).parent / "block_ids.json"
    return set(json.loads(path.read_text(encoding="utf-8"))) if path.exists() else set()


_KNOWN_BLOCKS = _known_blocks()


def _blocks(names: list[str]) -> dict:
    """Every vanilla block a spec names has to exist in this version of the game. Blocks do get renamed."""
    if not _KNOWN_BLOCKS:
        return {"name": "blocks", "status": "skip", "detail": "no block list, run extract_colours.py"}
    unknown = sorted(
        name for name in names[1:] if name.startswith("minecraft:") and base_id(name).split(":", 1)[1] not in _KNOWN_BLOCKS
    )
    if unknown:
        return {"name": "blocks", "status": "fail", "detail": "not in this version of the game: " + ", ".join(unknown)}
    return {"name": "blocks", "status": "pass", "detail": "every block exists"}


def _materials(cells: np.ndarray, names: list[str], rules: dict) -> dict:
    used = [int(i) for i in np.unique(cells) if i != 0]
    families: dict[str, set[str]] = {}
    for i in used:
        families.setdefault(family(names[i]), set()).add(base_id(names[i]).split(":", 1)[-1])
    over = len(families) > rules["max_materials"] or len(used) > rules["max_blocks"]
    listed = "; ".join(f"{name}: {', '.join(sorted(blocks))}" for name, blocks in sorted(families.items()))
    return {
        "name": "materials",
        "status": "fail" if over else "pass",
        "detail": f"{len(families)} materials in {len(used)} blocks, limits {rules['max_materials']} and {rules['max_blocks']}. {listed}",
    }


def _floating(solid: np.ndarray) -> dict:
    below = np.zeros_like(solid)
    below[:, 1:, :] = solid[:, :-1, :]
    side = np.zeros_like(solid)
    side[1:, :, :] |= solid[:-1, :, :]
    side[:-1, :, :] |= solid[1:, :, :]
    side[:, :, 1:] |= solid[:, :, :-1]
    side[:, :, :-1] |= solid[:, :, 1:]
    # A lantern on a chain or a beam under a ceiling hangs from what is above it, and that is support too.
    above = np.zeros_like(solid)
    above[:, :-1, :] = solid[:, 1:, :]
    loose = solid & ~below & ~side & ~above
    loose[:, 0, :] = False
    found = np.argwhere(loose)
    examples = [tuple(int(v) for v in p) for p in found[:5]]
    detail = f"{len(found)} unsupported blocks"
    if examples:
        detail += f", for example {examples}"
    return {"name": "floating", "status": "fail" if len(found) else "pass", "detail": detail}


def _runs(line: np.ndarray) -> list[int]:
    """Lengths of runs of one identical non-air block along a line."""
    if len(line) == 0:
        return []
    breaks = np.flatnonzero(np.diff(line)) + 1
    starts = np.concatenate(([0], breaks))
    ends = np.concatenate((breaks, [len(line)]))
    return [int(e - s) for s, e in zip(starts, ends) if line[s] != 0]


def _flat_runs(cells: np.ndarray, rules: dict) -> dict:
    limit = rules["flat_run"]
    sx, sy, sz = cells.shape
    count, longest = 0, 0
    # Skip the ground and roof layers: they are flat by design.
    for y in range(1, sy - 1):
        lines = [cells[:, y, z] for z in range(sz)] + [cells[x, y, :] for x in range(sx)]
        for line in lines:
            for run in _runs(line):
                if run >= limit:
                    count += 1
                    longest = max(longest, run)
    detail = f"{count} flat runs of {limit}+ identical blocks"
    if count:
        detail += f" (longest {longest})"
    return {"name": "flat walls", "status": "warn" if count else "pass", "detail": detail}


def _boss(spec: Spec, walk: np.ndarray, solid: np.ndarray, rules: dict) -> dict:
    if not spec.boss:
        return {"name": "boss", "status": "skip", "detail": "no boss defined"}
    sx, _, sz = solid.shape
    x, y, z = _triple_of(spec.boss["spawn"])
    radius = int(spec.boss.get("radius", 1))
    need = int(spec.boss.get("min_headroom", rules["min_headroom"]))
    if not walk[x, y, z]:
        return {"name": "boss", "status": "fail", "detail": f"spawn {[x, y, z]} is not standable"}
    headroom = []
    for dx in range(-radius, radius + 1):
        for dz in range(-radius, radius + 1):
            cx, cz = x + dx, z + dz
            if 0 <= cx < sx and 0 <= cz < sz:
                column = solid[cx, y + 1 :, cz]
                headroom.append(int(np.argmax(column)) if column.any() else len(column))
    least = min(headroom)
    status = "pass" if least >= need else "fail"
    return {
        "name": "boss headroom",
        "status": status,
        "detail": f"least headroom {least} air blocks over a radius {radius} footprint, need {need}",
    }


def _triple_of(value) -> tuple[int, int, int]:
    return tuple(int(v) for v in value)


def _reaches(walk: np.ndarray, solid: np.ndarray, start, goal) -> bool:
    """Walk from start to goal, allowing one-block steps up and down."""
    sx, sy, sz = walk.shape
    seen = np.zeros(walk.shape, dtype=bool)
    seen[start] = True
    queue = deque([start])
    while queue:
        cell = queue.popleft()
        if cell == goal:
            return True
        x, y, z = cell
        for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            nx, nz = x + dx, z + dz
            if not (0 <= nx < sx and 0 <= nz < sz):
                continue
            options = []
            if walk[nx, y, nz]:
                options.append((nx, y, nz))
            if y + 1 < sy and solid[nx, y, nz] and walk[nx, y + 1, nz]:
                options.append((nx, y + 1, nz))
            if y > 0 and walk[nx, y - 1, nz]:
                options.append((nx, y - 1, nz))
            for nxt in options:
                if not seen[nxt]:
                    seen[nxt] = True
                    queue.append(nxt)
    return False


def _entrances(spec: Spec, walk: np.ndarray, solid: np.ndarray, rules: dict) -> dict:
    problems = []
    if len(spec.entrances) < rules["min_entrances"]:
        problems.append(f"{len(spec.entrances)} entrances, need {rules['min_entrances']}")
    goal = _triple_of(spec.boss["spawn"]) if spec.boss else None
    for entrance in spec.entrances:
        if not walk[entrance]:
            problems.append(f"entrance {list(entrance)} is not walkable")
            continue
        if goal is not None and not _reaches(walk, solid, entrance, goal):
            problems.append(f"entrance {list(entrance)} cannot reach the boss spawn")
    if problems:
        return {"name": "routes", "status": "fail", "detail": "; ".join(problems)}
    return {
        "name": "routes",
        "status": "pass",
        "detail": f"{len(spec.entrances)} entrances, all connected",
    }


def _light_levels(grid: Grid, solid: np.ndarray) -> np.ndarray:
    """Block light per cell, spreading one level per block through air."""
    best = np.zeros(solid.shape, dtype=np.int16)
    heap: list[tuple[int, tuple[int, int, int]]] = []
    for index, name in enumerate(grid.names):
        level = LIGHT_LEVELS.get(base_id(name), 0)
        if not level:
            continue
        for cell in np.argwhere(grid.cells == index):
            cell = tuple(int(v) for v in cell)
            best[cell] = max(int(best[cell]), level)
            heapq.heappush(heap, (-level, cell))
    sx, sy, sz = solid.shape
    while heap:
        neg, cell = heapq.heappop(heap)
        level = -neg
        if level != best[cell] or level <= 1:
            continue
        x, y, z = cell
        for nb in ((x + 1, y, z), (x - 1, y, z), (x, y + 1, z), (x, y - 1, z), (x, y, z + 1), (x, y, z - 1)):
            if not (0 <= nb[0] < sx and 0 <= nb[1] < sy and 0 <= nb[2] < sz):
                continue
            if solid[nb] or best[nb] >= level - 1:
                continue
            best[nb] = level - 1
            heapq.heappush(heap, (-(level - 1), nb))
    return best


def _zones(spec: Spec, walk: np.ndarray, light: np.ndarray, rules: dict) -> dict:
    if not spec.zones:
        return {"name": "zones", "status": "skip", "detail": "no zones defined"}
    lines = []
    status = "pass"
    for name, zone in spec.zones.items():
        slices, _, _ = region_of(zone["box"], spec.size, index=f"zone {name}")
        floor_cells = walk[slices]
        total = int(floor_cells.sum())
        if total == 0:
            lines.append(f"{name}: no walkable floor")
            continue
        dark = int((floor_cells & (light[slices] <= rules["dark_light"])).sum())
        lines.append(f"{name}: {dark}/{total} floor cells at light {rules['dark_light']} or below")
        if zone.get("lit") and dark:
            status = "warn"
    return {"name": "zones", "status": status, "detail": "; ".join(lines)}
