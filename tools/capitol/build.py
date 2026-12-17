"""Builds every Capitol spec, writes where each goes on the site, and draws the plan of the whole site.

    python tools/capitol/build.py            write all specs and the plan
    python tools/capitol/build.py plan       only redraw the plan from the specs on disk

The site frame has the spawn at (0, 0), x east, z south. A placement is [dx, dz, turns]: the north-west corner of the
placed footprint relative to the spawn, and the quarter turns clockwise. "mode" is "level" for pieces set on the levelled
ground inside the boundary and "skin" for roads that follow the ground they cross.
"""

from __future__ import annotations

import json
import sys
from pathlib import Path

import numpy as np

sys.path.insert(0, str(Path(__file__).resolve().parent))
import city  # noqa: E402
import grounds  # noqa: E402
import hall as hall_mod  # noqa: E402
from lib import STRUCTURES, summary  # noqa: E402

# ---------------------------------------------------------------------------- where things go

# The boundary is an octagon round the protected radius: straight fences 84..86 out on each axis and diagonal fences (the
# rampart) whose outer face is at |x| + |z| = 126, with a tower at each of the eight corners and a gatehouse on each road.
BOUNDARY_NORTH = [[-33, -86, 0], [-24, -86, 0], [13, -86, 2], [22, -86, 2]]
BOUNDARY_SOUTH = [[-33, 84, 0], [-24, 84, 0], [13, 84, 2], [22, 84, 2]]
BOUNDARY_WEST = [[-86, -33, 1], [-86, -21, 1], [-86, -15, 1], [-86, 22, 3]]
BOUNDARY_EAST = [[84, -33, 1], [84, -21, 1], [84, -15, 1], [84, 22, 3]]

PLACE = {
    "capitol_forecourt": ("level", [[-33, -40, 0]]),
    "capitol_hall": ("level", [[-34, 20, 0]]),
    "capitol_contract_office": ("level", [[-48, -36, 0]]),
    "capitol_shop_row": ("level", [[34, -40, 0]]),
    "capitol_gatehouse": ("level", [[-12, -88, 0], [-12, 82, 0], [-88, -3, 1], [82, -3, 1]]),
    "capitol_corner_post": ("level", [[-40, -86, 0], [34, -86, 0], [-40, 80, 0], [34, 80, 0],
                                      [-86, -40, 0], [80, -40, 0], [-86, 34, 0], [80, 34, 0]]),
    "capitol_boundary_run": ("level", BOUNDARY_NORTH + BOUNDARY_SOUTH + BOUNDARY_WEST + BOUNDARY_EAST),
    "capitol_rampart": ("level", [[40, -86, 0], [41, 40, 1], [-85, 41, 2], [-86, -85, 3]]),
    "capitol_garden": ("level", [[35, 22, 0], [-55, 22, 2]]),
    "capitol_quarter": ("level", [[-80, -79, 0]]),
    "capitol_signal_quarter": ("level", [[6, -79, 0]]),
    "capitol_drill_yard": ("level", [[-79, -38, 0]]),
    "capitol_depot": ("level", [[50, -38, 0]]),
    "capitol_allotments": ("level", [[-79, 15, 0]]),
    "capitol_green": ("level", [[58, 15, 0]]),
    "capitol_south_row": ("level", [[-52, 67, 0]]),
    "capitol_road": ("skin", [[-3, dz, 0] for dz in (-56, -72, -88)] + [[-3, 63, 0], [-3, 73, 0]]
                     + [[dx, 6, 1] for dx in (-49, -65, -81, -88)] + [[dx, 6, 1] for dx in (34, 50, 66, 73)]),
}

# Pieces are laid in this order, so the later ones sit over the earlier ones where they overlap.
ORDER = ["capitol_road", "capitol_garden", "capitol_quarter", "capitol_signal_quarter", "capitol_drill_yard", "capitol_depot",
         "capitol_allotments", "capitol_green", "capitol_south_row", "capitol_rampart", "capitol_boundary_run",
         "capitol_corner_post", "capitol_forecourt", "capitol_contract_office", "capitol_shop_row", "capitol_hall",
         "capitol_gatehouse"]

# The level ground reaches this far out from the spawn (a box cut to a circle of ROUND), and a skirt blends it into the land.
LEVEL_BOX = [-89, -89, 89, 89]
ROUND = 94
SKIRT = 8

HALL_STATIONS = {
    "tunnel_gate": [34, 5, 32, "north"],
    "election_podium": [34, 4, 24, "north"],
    "notice_board": [28, 4, 20, "north"],
    "settlement_cornerstone": [40, 4, 20, "north"],
    # Works, in the west pavilion
    "workbench": [3, 4, 14, "east"],
    "capitol_reforge_anvil": [3, 4, 18, "east"],
    "enchanting_lectern": [3, 4, 22, "east"],
    "runic_altar": [3, 4, 30, "east"],
    "librarian": [3, 4, 34, "east"],
    "relic_curator": [14, 4, 14, "west"],
    "skill_minion": [14, 4, 18, "west"],
    "containment_spawner": [14, 4, 22, "west"],
    # Market, in the east pavilion
    "bazaar_clerk": [65, 4, 14, "west"],
    "auction_master": [65, 4, 18, "west"],
    "banker": [65, 4, 22, "west"],
    "stock_broker": [65, 4, 30, "west"],
    "crypto_broker": [65, 4, 34, "west"],
    "ticker_board": [54, 4, 14, "east"],
    "caravan_factor": [54, 4, 18, "east"],
}
FORECOURT_STATIONS = {
    "capitol_monument": [33, 1, 22, "south"],
    "field_waystone": [40, 1, 50, "west"],
}
OFFICE_STATIONS = {
    "quest_master": [3, 1, 4, "east"],
    "mining_foreman": [3, 1, 11, "east"],
    "combat_instructor": [3, 1, 18, "east"],
    "huntmaster": [3, 1, 25, "east"],
    "slayer_altar": [3, 1, 32, "east"],
}
SHOPS = ["shop_mining", "shop_farming", "shop_foraging", "shop_fishing", "shop_mob_drops", "shop_brewing",
         "shop_building", "shop_food", "shop_tools", "shop_stations"]
ARCADE_STATIONS = {name: [11, 1, 2 + 4 * k + 1, "west"] for k, name in enumerate(SHOPS)}

SEASON = {
    "capitol_hall": {
        "planters": [[4, 4, 8], [13, 4, 8], [64, 4, 8], [55, 4, 8]],
        "accents": [[18, 38, 14], [49, 38, 14], [18, 38, 37], [49, 38, 37]],
        "lights": [[18, 39, 14], [49, 39, 14], [18, 39, 37], [49, 39, 37]],
        "runners": [[32, 4, 7, 36, 31]],
    },
    "capitol_forecourt": {
        "planters": [[5, 1, 10], [60, 1, 10], [5, 1, 52], [60, 1, 52]],
        "accents": [[18, 17, 34], [47, 17, 34], [6, 17, 28], [59, 17, 28]],
        "lights": [[18, 18, 34], [47, 18, 34], [6, 18, 28], [59, 18, 28]],
    },
}

SPAWN = [33, 1, 40]


def site_block(name: str) -> dict:
    mode, places = PLACE[name]
    block: dict = {"mode": mode, "place": places}
    stations = {"capitol_hall": HALL_STATIONS, "capitol_forecourt": FORECOURT_STATIONS,
                "capitol_contract_office": OFFICE_STATIONS, "capitol_shop_row": ARCADE_STATIONS}.get(name)
    if stations:
        block["stations"] = stations
    if name == "capitol_forecourt":
        block["spawn"] = SPAWN
        block["level"] = LEVEL_BOX
        block["skirt"] = SKIRT
        block["round"] = ROUND
    if name in SEASON:
        block["season"] = SEASON[name]
    return block


def build_all() -> None:
    makers = {
        "capitol_hall": hall_mod.hall,
        "capitol_forecourt": grounds.forecourt,
        "capitol_contract_office": grounds.office,
        "capitol_shop_row": grounds.arcade,
        "capitol_gatehouse": grounds.gatehouse,
        "capitol_boundary_run": grounds.boundary,
        "capitol_corner_post": grounds.corner_post,
        "capitol_road": grounds.road,
        "capitol_garden": grounds.garden,
        **city.MAKERS,
    }
    for name, make in makers.items():
        cv = make()
        cv.break_runs()
        cv.extra["site"] = site_block(name)
        cv.write()
        print(summary(name))


# ---------------------------------------------------------------------------- the plan of the whole site

def turned(a: np.ndarray, turns: int) -> np.ndarray:
    """Quarter turns clockwise seen from above, the same turns Placer.turn makes."""
    t = turns & 3
    if t == 1:
        return a.transpose(2, 1, 0)[::-1]
    if t == 2:
        return a[::-1, :, ::-1]
    if t == 3:
        return a.transpose(2, 1, 0)[:, :, ::-1]
    return a


def compose():
    from structure_tool.render import colour_of
    from structure_tool.spec import build_grid, load_spec

    half = 96
    size = 2 * half + 1
    height = 62
    world = np.zeros((size, height, size), dtype=np.int32)
    names = ["air"]
    colours = [(0.08, 0.09, 0.08)]
    index: dict[str, int] = {}
    for name in ORDER:
        spec = load_spec(STRUCTURES / f"{name}.json")
        grid = build_grid(spec)
        mode, places = PLACE[name]
        for dx, dz, turns in places:
            cells = turned(grid.cells, turns)
            sx, sy, sz = cells.shape
            for local, block in enumerate(grid.names):
                if local == 0:
                    continue
                if block not in index:
                    index[block] = len(names)
                    names.append(block)
                    colours.append(tuple(v / 255 for v in colour_of(block)))
            remap = np.array([0] + [index[b] for b in grid.names[1:]], dtype=np.int32)
            mapped = remap[cells]
            x0, z0 = dx + half, dz + half
            region = world[x0:x0 + sx, :sy, z0:z0 + sz]
            region[mapped != 0] = mapped[mapped != 0]
    return world, np.array(colours)


def draw_plan() -> Path:
    import matplotlib

    matplotlib.use("Agg")
    import matplotlib.pyplot as plt

    world, table = compose()
    size = world.shape[0]
    half = size // 2
    solid = world != 0
    top_y = world.shape[1] - 1 - np.argmax(solid[:, ::-1, :], axis=1)
    xs, zs = np.indices((size, size))
    top = world[xs, top_y, zs]
    present = solid.any(axis=1)
    top[~present] = 0
    img = table[top].copy()
    shade = (0.82 + 0.18 * np.clip(top_y / 40.0, 0, 1))[..., None]
    img = np.where(present[..., None], img * shade, img)
    # the grass the terrain pass lays inside the level box
    x1, z1, x2, z2 = LEVEL_BOX
    for x in range(x1, x2 + 1):
        for z in range(z1, z2 + 1):
            if not present[x + half, z + half] and x * x + z * z <= ROUND * ROUND:
                img[x + half, z + half] = (0.30, 0.45, 0.24)
    # stations
    marks = []
    for name in ORDER:
        for dx, dz, turns in PLACE[name][1]:
            data = json.loads((STRUCTURES / f"{name}.json").read_text(encoding="utf-8"))
            for sid, (ax, ay, az, _f) in data.get("site", {}).get("stations", {}).items():
                marks.append((dx + ax + half, dz + az + half, sid))
    fig, ax = plt.subplots(figsize=(11, 11), dpi=110)
    ax.imshow(img.transpose(1, 0, 2), interpolation="nearest", extent=(-half - 0.5, half + 0.5, half + 0.5, -half - 0.5))
    ax.scatter([m[0] - half for m in marks], [m[1] - half for m in marks], s=14, c="#ffd23f", edgecolors="black", linewidths=0.4, zorder=5)
    ax.scatter([0], [0], s=80, marker="*", c="white", edgecolors="black", zorder=6)
    circle = plt.Circle((0, 0), 96, fill=False, ec="#ff6b6b", lw=1, ls="--")
    ax.add_patch(circle)
    ax.set_title("Capitol site plan: north up, spawn star, stations dots, protected radius dashed")
    ax.set_xlabel("x east of spawn")
    ax.set_ylabel("z south of spawn")
    out = STRUCTURES / "renders" / "capitol_site"
    out.mkdir(parents=True, exist_ok=True)
    path = out / "plan.png"
    fig.savefig(path, bbox_inches="tight")
    plt.close(fig)
    # a front elevation of the whole site: the highest block in each column, seen from the north
    front_y = world.shape[1] - 1 - np.argmax(solid[:, ::-1, :], axis=1)
    elev = np.zeros((size, world.shape[1], 3))
    elev[:] = table[0]
    for x in range(size):
        for y in range(world.shape[1]):
            col = world[x, y, :]
            nz = np.flatnonzero(col)
            if len(nz):
                elev[x, y] = table[col[nz[0]]]
    fig, ax = plt.subplots(figsize=(11, 4), dpi=110)
    ax.imshow(elev.transpose(1, 0, 2)[::-1], interpolation="nearest")
    ax.set_title("Capitol site from the north (x across, y up)")
    ax.set_xticks([])
    ax.set_yticks([])
    fig.savefig(out / "elevation.png", bbox_inches="tight")
    plt.close(fig)
    return path


if __name__ == "__main__":
    if sys.argv[1:] != ["plan"]:
        build_all()
    print(draw_plan())


def overview() -> Path:
    """One page to open first: the plan of the site, the hall and the other pieces."""
    from PIL import Image

    out = STRUCTURES / "renders" / "capitol_site"
    plan = Image.open(out / "plan.png").convert("RGB")
    plan.thumbnail((1500, 1500))
    others = ["capitol_forecourt", "capitol_contract_office", "capitol_shop_row", "capitol_gatehouse", "capitol_garden",
              "capitol_boundary_run", "capitol_corner_post", "capitol_road"]
    hall = Image.open(STRUCTURES / "renders" / "capitol_hall" / "sheet.png").convert("RGB")
    hall.thumbnail((1500, 1500))
    thumbs = []
    for name in others:
        im = Image.open(STRUCTURES / "renders" / name / "sheet.png").convert("RGB")
        im.thumbnail((500, 500))
        thumbs.append(im)
    width = plan.width + 1500
    height = max(plan.height, hall.height + 1000 + 20)
    page = Image.new("RGB", (width, height), (20, 20, 23))
    page.paste(plan, (0, 0))
    page.paste(hall, (plan.width, 0))
    for i, im in enumerate(thumbs):
        page.paste(im, (plan.width + (i % 3) * 500, hall.height + 10 + (i // 3) * 500))
    path = out / "overview.png"
    page.save(path)
    return path


if __name__ == "__main__" and sys.argv[1:] == ["overview"]:
    print(overview())
