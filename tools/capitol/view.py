"""Extra views of a Capitol spec for the look-and-fix rounds: two corner isometrics, a floor plan and a long section.

    python tools/capitol/view.py capitol_hall [plan_y] [section_x]
"""

from __future__ import annotations

import sys
from pathlib import Path

import numpy as np

sys.path.insert(0, str(Path(__file__).resolve().parent))
from lib import STRUCTURES  # noqa: E402,F401
from structure_tool.render import _lookup  # noqa: E402
from structure_tool.spec import build_grid, load_spec  # noqa: E402

import matplotlib.pyplot as plt  # noqa: E402
from PIL import Image  # noqa: E402


def iso(cells, table, path, azim, elev=28, size=9):
    solid = cells != 0
    padded = np.pad(solid, 1)
    hidden = (padded[:-2, 1:-1, 1:-1] & padded[2:, 1:-1, 1:-1] & padded[1:-1, :-2, 1:-1]
              & padded[1:-1, 2:, 1:-1] & padded[1:-1, 1:-1, :-2] & padded[1:-1, 1:-1, 2:])
    exposed = (solid & ~hidden).transpose(0, 2, 1)
    colours = np.zeros(cells.shape + (4,))
    colours[..., :3] = table[cells]
    colours[..., 3] = 1.0
    colours = colours.transpose(0, 2, 1, 3)
    colours[..., :3] *= np.linspace(0.78, 1.0, exposed.shape[2])[None, None, :, None]
    fig = plt.figure(figsize=(size, size), dpi=110)
    ax = fig.add_subplot(projection="3d")
    ax.voxels(exposed, facecolors=colours, edgecolors=(0, 0, 0, 0.10), linewidth=0.15, shade=False)
    ax.set_box_aspect(exposed.shape)
    ax.view_init(elev=elev, azim=azim)
    ax.set_axis_off()
    fig.savefig(path, bbox_inches="tight")
    plt.close(fig)


def flat(image, title, path, scale=1.0):
    fig, ax = plt.subplots(figsize=(8 * scale, 8 * scale), dpi=110)
    ax.imshow(image, interpolation="nearest")
    ax.set_title(title)
    ax.set_xticks([])
    ax.set_yticks([])
    fig.savefig(path, bbox_inches="tight")
    plt.close(fig)


def main():
    name = sys.argv[1]
    plan_y = int(sys.argv[2]) if len(sys.argv) > 2 else 5
    sec_x = int(sys.argv[3]) if len(sys.argv) > 3 else None
    spec = load_spec(STRUCTURES / f"{name}.json")
    grid = build_grid(spec)
    cells = grid.cells
    table = _lookup(grid)
    out = STRUCTURES / "renders" / name
    out.mkdir(parents=True, exist_ok=True)
    views = sys.argv[4].split(",") if len(sys.argv) > 4 else ["left", "right", "rear", "plan", "long"]
    cut_z = int(sys.argv[5]) if len(sys.argv) > 5 else 22
    if "left" in views:
        iso(cells, table, out / "x_iso_left.png", -58)
    if "right" in views:
        iso(cells, table, out / "x_iso_right.png", -122)
    if "rear" in views:
        iso(cells, table, out / "x_iso_rear.png", 38, 24)
    if "cut" in views:
        cut = cells.copy()
        cut[:, :, :cut_z] = 0
        iso(cut, table, out / "x_cut.png", -58, 34)
    if "plan" in views:
        flat(table[cells[:, plan_y, :]].transpose(1, 0, 2), f"plan at y={plan_y}", out / "x_plan.png")
    if sec_x is None:
        sec_x = cells.shape[0] // 2
    if "long" in views:
        flat(table[cells[sec_x, :, :]][::-1], f"long section at x={sec_x} (z across, y up)", out / "x_long.png")
    # a sheet of the extras
    names = [n for n in ("x_iso_left", "x_iso_right", "x_iso_rear", "x_cut", "x_plan", "x_long") if (out / f"{n}.png").exists()]
    imgs = [Image.open(out / f"{n}.png").convert("RGB") for n in names]
    cell = (700, 700)
    page = Image.new("RGB", (cell[0] * 3, cell[1] * 2), (20, 20, 23))
    for i, im in enumerate(imgs):
        im.thumbnail(cell)
        page.paste(im, (i % 3 * cell[0], i // 3 * cell[1]))
    page.save(out / "extra.png")
    print(out / "extra.png")


if __name__ == "__main__":
    main()
