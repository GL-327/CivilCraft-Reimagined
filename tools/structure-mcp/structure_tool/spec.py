"""Load a structure spec and turn it into a block grid."""

from __future__ import annotations

import json
import re
from dataclasses import dataclass
from pathlib import Path

import numpy as np

MAX_AXIS = 128
NAME_PATTERN = re.compile(r"[A-Za-z0-9_-]{1,64}")
# An id, and after it the block state if one matters: minecraft:oak_stairs[facing=north,half=top].
BLOCK_ID_PATTERN = re.compile(r"[a-z0-9_.-]+(:[a-z0-9_./-]+)?(\[[a-z0-9_=,]+\])?")
MAX_CELLS = 2_000_000
AIR_ROLE = "air"
AIR_ID = "minecraft:air"

# Block light each light source emits. Anything not listed emits nothing.
LIGHT_LEVELS = {
    "minecraft:lantern": 15,
    "minecraft:glowstone": 15,
    "minecraft:sea_lantern": 15,
    "minecraft:shroomlight": 15,
    "minecraft:jack_o_lantern": 15,
    "minecraft:campfire": 15,
    "minecraft:torch": 14,
    "minecraft:redstone_torch": 14,
    "minecraft:soul_lantern": 10,
    "minecraft:soul_campfire": 10,
    "minecraft:soul_torch": 10,
}


@dataclass
class Spec:
    name: str
    size: tuple[int, int, int]
    origin: tuple[int, int, int]
    palette: dict[str, str]
    ops: list[dict]
    zones: dict[str, dict]
    boss: dict | None
    entrances: list[tuple[int, int, int]]
    rules: dict
    path: Path


@dataclass
class Grid:
    cells: np.ndarray  # shape (x, y, z); 0 is air, other values index into names
    names: list[str]  # names[i] is the block id stored as index i


def normalise_id(block_id: str) -> str:
    block_id = block_id.strip()
    if not BLOCK_ID_PATTERN.fullmatch(block_id):
        raise ValueError(f"block id {block_id!r} has characters a block id cannot have")
    return block_id if ":" in block_id.split("[", 1)[0] else f"minecraft:{block_id}"


def base_id(block_id: str) -> str:
    """The id without its block state."""
    return block_id.split("[", 1)[0]


# One material is a block with the shapes cut from it and its close variants. Stone bricks, their stairs and the
# mossy and cracked kinds are one material. A palette is counted in these, the way a builder thinks of it.
_VARIANTS = (
    "mossy_", "cracked_", "chiseled_", "polished_", "smooth_", "cut_", "stripped_", "waxed_", "exposed_", "weathered_",
    "oxidized_", "infested_", "cobbled_", "coarse_", "rooted_", "packed_",
)
_SHAPES = (
    "_stairs", "_slab", "_wall", "_fence_gate", "_fence", "_trapdoor", "_door", "_button", "_pressure_plate", "_pane",
    "_carpet", "_bars", "_chain", "_block", "_pillar",
)
_PARTS = ("_planks", "_log", "_wood", "_stem", "_hyphae", "_bricks", "_brick", "_tiles", "_tile")


def family(block_id: str) -> str:
    name = base_id(block_id).split(":", 1)[-1]
    stripped = True
    while stripped:
        stripped = False
        for prefix in _VARIANTS:
            if name.startswith(prefix) and len(name) > len(prefix):
                name = name[len(prefix):]
                stripped = True
    for group in (_SHAPES, _PARTS):
        for suffix in group:
            if name.endswith(suffix) and len(name) > len(suffix):
                name = name[: -len(suffix)]
                break
    return "bricks" if name == "brick" else name


def _triple(value, label: str) -> tuple[int, int, int]:
    if not isinstance(value, (list, tuple)) or len(value) != 3:
        raise ValueError(f"{label} needs three numbers, got {value!r}")
    return tuple(int(v) for v in value)


def load_spec(path: Path) -> Spec:
    data = json.loads(path.read_text(encoding="utf-8"))
    name = data.get("name", path.stem)
    if not isinstance(name, str) or not NAME_PATTERN.fullmatch(name):
        raise ValueError(f"structure name {name!r} must be 1 to 64 letters, digits, _ or -")
    size = _triple(data["size"], "size")
    if any(v < 1 or v > MAX_AXIS for v in size):
        raise ValueError(f"every size value must be 1 to {MAX_AXIS}, got {size}")
    if size[0] * size[1] * size[2] > MAX_CELLS:
        raise ValueError(f"size {size} is over {MAX_CELLS} blocks")
    palette = {role: normalise_id(block) for role, block in data["palette"].items()}
    palette[AIR_ROLE] = AIR_ID
    entrances = [_triple(e, "entrance") for e in data.get("entrances", [])]
    for e in entrances:
        if not all(0 <= e[a] < size[a] for a in range(3)):
            raise ValueError(f"entrance {list(e)} is outside the {list(size)} structure")
    return Spec(
        name=name,
        size=size,
        origin=_triple(data.get("origin", [0, 0, 0]), "origin"),
        palette=palette,
        ops=data.get("ops", []),
        zones=data.get("zones", {}),
        boss=data.get("boss"),
        entrances=entrances,
        rules=data.get("rules", {}),
        path=path,
    )


def region_of(box, size: tuple[int, int, int], index: int):
    """Return (slices, lo, hi) for an inclusive box, refusing anything outside the structure."""
    x1, y1, z1, x2, y2, z2 = (int(v) for v in box)
    lo = (min(x1, x2), min(y1, y2), min(z1, z2))
    hi = (max(x1, x2), max(y1, y2), max(z1, z2))
    for axis in range(3):
        if lo[axis] < 0 or hi[axis] >= size[axis]:
            raise ValueError(f"op {index}: box {list(box)} is outside the {list(size)} structure")
    slices = tuple(slice(lo[a], hi[a] + 1) for a in range(3))
    return slices, lo, hi


def _apply(cells: np.ndarray, roles: dict[str, int], size, op: dict, index: int) -> None:
    kind = op.get("op")
    if kind not in ("set", "fill", "hollow"):
        raise ValueError(f"op {index}: unknown op {kind!r}, use set, fill or hollow")
    if "block" not in op:
        raise ValueError(f"op {index}: no block role given")
    if op["block"] not in roles:
        raise ValueError(f"op {index}: block role {op['block']!r} is not in the palette")
    value = roles[op["block"]]
    if kind == "set":
        pos = _triple(op["pos"], f"op {index} pos")
        slices, _, _ = region_of(pos + pos, size, index)
        cells[slices] = value
        return
    slices, lo, hi = region_of(op["box"], size, index)
    cells[slices] = value
    if kind == "hollow":
        wall = int(op.get("wall", 1))
        if wall < 1:
            raise ValueError(f"op {index}: wall must be at least 1")
        inner_lo = [lo[a] + wall for a in range(3)]
        inner_hi = [hi[a] - wall for a in range(3)]
        if all(inner_lo[a] <= inner_hi[a] for a in range(3)):
            cells[tuple(slice(inner_lo[a], inner_hi[a] + 1) for a in range(3))] = 0


def build_grid(spec: Spec) -> Grid:
    names = [AIR_ID]
    roles: dict[str, int] = {AIR_ROLE: 0}
    for role, block_id in spec.palette.items():
        if role == AIR_ROLE:
            continue
        if block_id not in names:
            names.append(block_id)
        roles[role] = names.index(block_id)
    cells = np.zeros(spec.size, dtype=np.int16)
    for index, op in enumerate(spec.ops):
        _apply(cells, roles, spec.size, op, index)
    return Grid(cells=cells, names=names)
