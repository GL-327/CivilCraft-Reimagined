"""MCP server for building and reviewing CivilCraft structures.

Claude Code starts it from the project's .mcp.json. Specs live under structures/.
"""

from __future__ import annotations

import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))

from mcp.server.fastmcp import FastMCP  # noqa: E402

from structure_tool.checks import run_checks  # noqa: E402
from structure_tool.commands import export_commands  # noqa: E402
from structure_tool.render import render_views  # noqa: E402
from structure_tool.spec import build_grid, load_spec  # noqa: E402

REPO = HERE.parents[1]
STRUCTURES = REPO / "structures"
RENDERS = STRUCTURES / "renders"
EXPORTS = STRUCTURES / "exports"

mcp = FastMCP("civilcraft-structures")


def _spec_path(spec: str) -> Path:
    path = (STRUCTURES / spec).resolve()
    if STRUCTURES.resolve() not in path.parents or not path.is_file():
        raise ValueError(f"'{spec}' is not a spec file under structures/")
    return path


def _relative(path: Path) -> str:
    return path.resolve().relative_to(REPO.resolve()).as_posix()


def _contained(folder: Path, name: str, suffix: str = "") -> Path:
    """Build folder/name+suffix and refuse any path that leaves the folder."""
    path = (folder / f"{name}{suffix}").resolve()
    if folder.resolve() not in path.parents:
        raise ValueError(f"'{name}' would write outside {folder.name}/")
    return path


@mcp.tool()
def list_specs() -> list[str]:
    """List the structure spec JSON files under structures/."""
    skip = {RENDERS.resolve(), EXPORTS.resolve()}
    found = [
        _relative(p)
        for p in STRUCTURES.rglob("*.json")
        if not any(parent in skip for parent in p.resolve().parents)
    ]
    return sorted(found)


@mcp.tool()
def check_structure(spec: str) -> dict:
    """Run the rubric checks on a spec and return the report. Does not render."""
    loaded = load_spec(_spec_path(spec))
    return run_checks(loaded, build_grid(loaded))


@mcp.tool()
def render_structure(spec: str, section_y: int | None = None, cut_y: int | None = None) -> dict:
    """Render top, iso, section and elevation PNGs under structures/renders/<name>/.

    section_y sets the horizontal slice (default: one block above the boss feet).
    cut_y removes everything above that height in the top and iso views (default: boss feet + 6).
    """
    loaded = load_spec(_spec_path(spec))
    out = _contained(RENDERS, loaded.name)
    images = render_views(loaded, build_grid(loaded), out, section_y, cut_y)
    return {"images": {k: _relative(Path(v)) for k, v in images.items()}}


@mcp.tool()
def review_structure(spec: str, section_y: int | None = None, cut_y: int | None = None) -> dict:
    """Check and render a spec in one call. Open the PNGs afterwards to judge the build."""
    loaded = load_spec(_spec_path(spec))
    grid = build_grid(loaded)
    report = run_checks(loaded, grid)
    out = _contained(RENDERS, loaded.name)
    images = render_views(loaded, grid, out, section_y, cut_y)
    return {"report": report, "images": {k: _relative(Path(v)) for k, v in images.items()}}


@mcp.tool()
def export_structure(spec: str) -> dict:
    """Write the spec as a .mcfunction file under structures/exports/ for /function."""
    loaded = load_spec(_spec_path(spec))
    path = export_commands(loaded, _contained(EXPORTS, loaded.name, ".mcfunction"))
    return {"file": _relative(path)}


if __name__ == "__main__":
    mcp.run()
