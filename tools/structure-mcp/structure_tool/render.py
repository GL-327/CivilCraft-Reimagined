"""Render a structure as four block-diagram views, one PNG each."""

from __future__ import annotations

import hashlib
import json
from pathlib import Path

import matplotlib

matplotlib.use("Agg")
import matplotlib.pyplot as plt  # noqa: E402
import numpy as np  # noqa: E402

from .spec import Grid, Spec  # noqa: E402

BACKGROUND = (0.08, 0.08, 0.09)

KNOWN_COLOURS = {
    "minecraft:stone_bricks": (118, 118, 122),
    "minecraft:polished_deepslate": (60, 60, 66),
    "minecraft:deepslate_tiles": (52, 52, 58),
    "minecraft:chiseled_deepslate": (84, 84, 92),
    "minecraft:moss_block": (84, 118, 52),
    "minecraft:lantern": (255, 196, 96),
    "minecraft:soul_lantern": (96, 220, 230),
    "minecraft:glowstone": (240, 200, 110),
    "minecraft:obsidian": (30, 20, 40),
    "minecraft:netherrack": (110, 40, 40),
}


# What a block looks like when its own name is not a texture: a part of it, or the block it is cut from.
_SIDES = ("", "_top", "_side", "_front", "_block")
_SHAPES = ("_stairs", "_slab", "_wall", "_fence_gate", "_fence", "_trapdoor", "_door", "_button", "_pressure_plate", "_pane", "_carpet")
# Textures the game tints or leaves mostly clear, so an average of the file is the wrong colour.
_TINTED = {
    "grass_block": (112, 160, 76),
    "glass": (196, 224, 232),
    "glass_pane": (196, 224, 232),
    "water": (56, 96, 200),
    "vine": (70, 120, 50),
    "short_grass": (112, 160, 76),
    "tall_grass": (112, 160, 76),
    "fern": (96, 140, 70),
}


# Blocks whose texture goes by another name.
_ALIASES = {
    "quartz_block": "quartz_block_side",
    "quartz": "quartz_block_side",
    "smooth_quartz": "quartz_block_bottom",
    "smooth_sandstone": "sandstone_top",
    "smooth_red_sandstone": "red_sandstone_top",
    "magma_block": "magma",
    "snow_block": "snow",
    "chain": "iron_chain",
}


def _textures() -> dict[str, list[int]]:
    path = Path(__file__).parent / "block_colours.json"
    return json.loads(path.read_text(encoding="utf-8")) if path.exists() else {}


_TEXTURES = _textures()


def _texture_colour(name: str) -> tuple[int, int, int] | None:
    if name in _TINTED:
        return _TINTED[name]
    if name.endswith("_leaves"):
        return (64, 110, 44)
    name = _ALIASES.get(name, name)
    for side in _SIDES:
        if name + side in _TEXTURES:
            return tuple(_TEXTURES[name + side])
    return None


def colour_of(block_id: str) -> tuple[int, int, int]:
    """The colour a block is drawn in: its vanilla texture's average, so a palette reads as it will in the game."""
    if block_id in KNOWN_COLOURS:
        return KNOWN_COLOURS[block_id]
    name = block_id.split(":", 1)[-1].split("[", 1)[0]
    if name.startswith("waxed_"):
        name = name[len("waxed_"):]
    found = _texture_colour(name)
    for shape in _SHAPES:
        if found is None and name.endswith(shape):
            base = name[: -len(shape)]
            for whole in (base, base + "s", base + "_planks", base + "_block"):
                found = found or _texture_colour(whole)
    if found is not None:
        return found
    digest = hashlib.md5(block_id.encode()).digest()
    return tuple(90 + digest[i] % 140 for i in range(3))


def _lookup(grid: Grid) -> np.ndarray:
    table = np.array([colour_of(n) for n in grid.names], dtype=float) / 255
    table[0] = BACKGROUND
    return table


def _top_index(cells: np.ndarray) -> np.ndarray:
    solid = cells != 0
    sx, sy, sz = cells.shape
    top_y = sy - 1 - np.argmax(solid[:, ::-1, :], axis=1)
    xs, zs = np.indices((sx, sz))
    top = cells[xs, top_y, zs]
    top[~solid.any(axis=1)] = 0
    return top


def _front_index(cells: np.ndarray) -> np.ndarray:
    solid = cells != 0
    sx, sy, _ = cells.shape
    front_z = np.argmax(solid, axis=2)
    xs, ys = np.indices((sx, sy))
    front = cells[xs, ys, front_z]
    front[~solid.any(axis=2)] = 0
    return front


def _save_image(image: np.ndarray, title: str, path: Path) -> None:
    fig, ax = plt.subplots(figsize=(8, 8), dpi=110)
    ax.imshow(image, interpolation="nearest")
    ax.set_title(title)
    ax.set_xticks([])
    ax.set_yticks([])
    fig.savefig(path, bbox_inches="tight")
    plt.close(fig)


def _save_iso(cells: np.ndarray, table: np.ndarray, path: Path) -> None:
    solid = cells != 0
    padded = np.pad(solid, 1)
    hidden = (
        padded[:-2, 1:-1, 1:-1]
        & padded[2:, 1:-1, 1:-1]
        & padded[1:-1, :-2, 1:-1]
        & padded[1:-1, 2:, 1:-1]
        & padded[1:-1, 1:-1, :-2]
        & padded[1:-1, 1:-1, 2:]
    )
    exposed = solid & ~hidden  # only the outer faces are drawn, which keeps big arenas fast
    colours = np.zeros(cells.shape + (4,))
    colours[..., :3] = table[cells]
    colours[..., 3] = 1.0
    # Cells are indexed x, y, z with y up. The plot wants up last, so y and z change places.
    exposed = exposed.transpose(0, 2, 1)
    colours = colours.transpose(0, 2, 1, 3)
    # A little shade by height, or a wall of one block reads as a flat patch.
    heights = np.linspace(0.78, 1.0, exposed.shape[2])
    colours[..., :3] *= heights[None, None, :, None]
    fig = plt.figure(figsize=(9, 9), dpi=110)
    ax = fig.add_subplot(projection="3d")
    ax.voxels(exposed, facecolors=colours, edgecolors=(0, 0, 0, 0.12), linewidth=0.2, shade=False)
    ax.set_box_aspect(exposed.shape)
    # From the front (low z) and a little to the right, the side the elevation is drawn from.
    ax.view_init(elev=28, azim=-58)
    ax.set_axis_off()
    fig.savefig(path, bbox_inches="tight")
    plt.close(fig)


def render_views(
    spec: Spec,
    grid: Grid,
    out_dir: Path,
    section_y: int | None = None,
    cut_y: int | None = None,
) -> dict[str, str]:
    out_dir.mkdir(parents=True, exist_ok=True)
    cells = grid.cells
    table = _lookup(grid)
    if section_y is None:
        section_y = int(spec.boss["spawn"][1]) + 1 if spec.boss else cells.shape[1] // 2
    section_y = max(0, min(cells.shape[1] - 1, section_y))
    # The top and iso views are cut away above cut_y, or a closed roof hides the whole room.
    if cut_y is None:
        cut_y = int(spec.boss["spawn"][1]) + 6 if spec.boss else cells.shape[1] - 1
    cut_y = max(0, min(cells.shape[1] - 1, cut_y))
    visible = cells[:, : cut_y + 1, :]

    paths = {
        "top": out_dir / "top.png",
        "iso": out_dir / "iso.png",
        "section": out_dir / f"section_y{section_y}.png",
        "elevation": out_dir / "elevation.png",
    }
    _save_image(
        table[_top_index(visible)].transpose(1, 0, 2),
        f"top, cut away above y={cut_y} (x across, z down)",
        paths["top"],
    )
    _save_iso(visible, table, paths["iso"])
    _save_image(
        table[cells[:, section_y, :]].transpose(1, 0, 2),
        f"section at y={section_y} (x across, z down)",
        paths["section"],
    )
    _save_image(
        table[_front_index(cells)].transpose(1, 0, 2)[::-1],
        "elevation from the front (x across, y up)",
        paths["elevation"],
    )
    return {name: path.as_posix() for name, path in paths.items()}
