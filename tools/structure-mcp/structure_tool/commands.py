"""Export a structure as a Minecraft .mcfunction file."""

from __future__ import annotations

from pathlib import Path

from .spec import Spec, region_of

FILL_LIMIT = 32_768  # /fill refuses to touch more blocks than this in one command


def _chunks(lo, hi):
    """Split an inclusive box along x so each piece stays under the /fill limit."""
    dy = hi[1] - lo[1] + 1
    dz = hi[2] - lo[2] + 1
    step = max(1, FILL_LIMIT // (dy * dz))
    x = lo[0]
    while x <= hi[0]:
        end = min(hi[0], x + step - 1)
        yield (x, lo[1], lo[2]), (end, hi[1], hi[2])
        x = end + 1


def _fill_lines(lo, hi, block: str, hollow: bool = False) -> list[str]:
    lines = []
    for c_lo, c_hi in _chunks(lo, hi):
        mode = " hollow" if hollow and c_lo == lo and c_hi == hi else ""
        lines.append(f"fill {c_lo[0]} {c_lo[1]} {c_lo[2]} {c_hi[0]} {c_hi[1]} {c_hi[2]} {block}{mode}")
    return lines


def export_commands(spec: Spec, out_path: Path) -> Path:
    ox, oy, oz = spec.origin
    lines = [
        f"# {spec.name}: generated from {spec.path.name} by the structure tool",
        f"# origin {ox} {oy} {oz}; do not edit by hand, edit the spec and export again",
    ]
    for index, op in enumerate(spec.ops):
        block = spec.palette[op["block"]]
        if op["op"] == "set":
            x, y, z = (int(v) for v in op["pos"])
            lines.append(f"setblock {x + ox} {y + oy} {z + oz} {block}")
            continue
        _, lo, hi = region_of(op["box"], spec.size, index)
        g_lo = tuple(v + o for v, o in zip(lo, (ox, oy, oz)))
        g_hi = tuple(v + o for v, o in zip(hi, (ox, oy, oz)))
        wall = int(op.get("wall", 1))
        if op["op"] == "fill":
            lines += _fill_lines(g_lo, g_hi, block)
        elif wall == 1:
            lines += _fill_lines(g_lo, g_hi, block, hollow=True)
        else:
            lines += _fill_lines(g_lo, g_hi, block)
            inner_lo = tuple(v + wall + o for v, o in zip(lo, (ox, oy, oz)))
            inner_hi = tuple(v - wall + o for v, o in zip(hi, (ox, oy, oz)))
            if all(inner_lo[a] <= inner_hi[a] for a in range(3)):
                lines += _fill_lines(inner_lo, inner_hi, "minecraft:air")
    out_path.parent.mkdir(parents=True, exist_ok=True)
    out_path.write_text("\n".join(lines) + "\n", encoding="utf-8")
    return out_path
