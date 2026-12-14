"""Render every spec in structures/ and lay its four views out on one sheet.

    python tools/structure-mcp/sheets.py [id ...]

Writes structures/renders/<id>/sheet.png and prints one line per spec: size, how many blocks its palette has and
the verdict of the checks. With no ids it does every spec in the folder.
"""

from __future__ import annotations

import sys
from pathlib import Path

from PIL import Image

sys.path.insert(0, str(Path(__file__).parent))

from structure_tool.checks import run_checks  # noqa: E402
from structure_tool.render import render_views  # noqa: E402
from structure_tool.spec import build_grid, load_spec  # noqa: E402

ROOT = Path(__file__).resolve().parents[2] / "structures"
CELL = (640, 640)


def sheet(spec_id: str) -> str:
    spec = load_spec(ROOT / f"{spec_id}.json")
    grid = build_grid(spec)
    out = ROOT / "renders" / spec_id
    for old in out.glob("section_y*.png"):
        old.unlink()
    images = render_views(spec, grid, out)
    page = Image.new("RGB", (CELL[0] * 2, CELL[1] * 2), (20, 20, 23))
    for index, view in enumerate(("iso", "top", "elevation", "section")):
        image = Image.open(images[view]).convert("RGB")
        image.thumbnail(CELL)
        page.paste(image, (index % 2 * CELL[0] + (CELL[0] - image.width) // 2, index // 2 * CELL[1] + (CELL[1] - image.height) // 2))
    page.save(out / "sheet.png")
    report = run_checks(spec, grid)
    sx, sy, sz = grid.cells.shape
    line = f"{spec_id}: {sx}x{sz} height {sy}, {len(grid.names) - 1} blocks, {report.get('verdict', '?')}"
    # Anything short of a pass is listed, and so is the palette as the checks count it.
    for check in report["checks"]:
        if check["status"] != "pass" or check["name"] == "materials":
            line += f"\n    {check['name']}: {check['status']}. {check['detail']}"
    return line


def main() -> None:
    ids = sys.argv[1:] or sorted(path.stem for path in ROOT.glob("*.json"))
    for spec_id in ids:
        print(sheet(spec_id))


if __name__ == "__main__":
    main()
