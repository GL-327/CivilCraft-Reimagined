"""Write structure_tool/block_colours.json and block_ids.json from the game's own files.

The first is the average colour of every vanilla block texture, so a render shows a palette the way it will look in
the game. The second is every block the game has, so the checks can refuse one that does not exist. Run it once per
Minecraft version:

    python tools/structure-mcp/extract_colours.py <path to minecraft-client.jar>

Loom keeps the jar under ~/.gradle/caches/fabric-loom/<version>/minecraft-client.jar.
"""

from __future__ import annotations

import io
import json
import sys
import zipfile
from pathlib import Path

from PIL import Image

PREFIX = "assets/minecraft/textures/block/"


def average(data: bytes) -> list[int] | None:
    image = Image.open(io.BytesIO(data)).convert("RGBA")
    # An animated texture is a strip of square frames. The first frame is enough.
    width, height = image.size
    if height > width:
        image = image.crop((0, 0, width, width))
    total = [0.0, 0.0, 0.0]
    weight = 0.0
    for r, g, b, a in image.getdata():
        if a:
            total[0] += r * a
            total[1] += g * a
            total[2] += b * a
            weight += a
    if weight == 0:
        return None
    return [round(c / weight) for c in total]


def main() -> None:
    jar = Path(sys.argv[1])
    colours: dict[str, list[int]] = {}
    with zipfile.ZipFile(jar) as archive:
        for name in archive.namelist():
            if name.startswith(PREFIX) and name.endswith(".png") and "/" not in name[len(PREFIX):]:
                colour = average(archive.read(name))
                if colour is not None:
                    colours[name[len(PREFIX):-4]] = colour
        states = "assets/minecraft/blockstates/"
        ids = sorted(name[len(states):-5] for name in archive.namelist() if name.startswith(states) and name.endswith(".json"))
    out = Path(__file__).parent / "structure_tool" / "block_colours.json"
    out.write_text(json.dumps(colours, sort_keys=True, separators=(",", ":")), encoding="utf-8")
    print(f"{len(colours)} textures -> {out}")
    # Every block this version of the game has, so a spec cannot name one that was renamed or never existed.
    out = Path(__file__).parent / "structure_tool" / "block_ids.json"
    out.write_text(json.dumps(ids, separators=(",", ":")), encoding="utf-8")
    print(f"{len(ids)} block ids -> {out}")


if __name__ == "__main__":
    main()
