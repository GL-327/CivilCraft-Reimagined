# Structure tool

An MCP server that lets Claude build, check, render and export CivilCraft structures from JSON specs. It doesn't need Minecraft running.

## Tools

| Tool | What it does |
| --- | --- |
| `list_specs` | Lists the spec files under `structures/`. |
| `check_structure` | Runs the rubric checks and returns a report. |
| `render_structure` | Writes top, iso, section and elevation PNGs to `structures/renders/<name>/`. |
| `review_structure` | Checks and renders in one call. Read the PNGs afterwards. |
| `export_structure` | Writes a `.mcfunction` file to `structures/exports/`. |

## Spec format

```json
{
  "name": "bone_arena",
  "size": [41, 13, 41],
  "palette": {"main": "minecraft:stone_bricks", "air": "minecraft:air"},
  "ops": [
    {"op": "hollow", "box": [0, 0, 0, 40, 12, 40], "block": "main", "wall": 1},
    {"op": "fill", "box": [1, 0, 1, 39, 0, 39], "block": "floor"},
    {"op": "set", "pos": [5, 11, 5], "block": "light"}
  ],
  "zones": {"arena": {"box": [1, 0, 1, 39, 11, 39], "lit": true}},
  "boss": {"spawn": [20, 2, 20], "radius": 2, "min_headroom": 6},
  "entrances": [[0, 1, 20], [40, 1, 20]],
  "rules": {}
}
```

- Boxes are inclusive: `[x1, y1, z1, x2, y2, z2]`.
- `ops` run in order, so later ops overwrite earlier ones.
- `fill` sets a box, `hollow` sets only its shell (`wall` thickness, default 1) and clears the inside, `set` places one block.
- Use the role `air` to clear space, for example a doorway.
- Coordinates are relative to `origin`, which defaults to `[0, 0, 0]`.

## Rubric checks

| Check | Fails or warns when |
| --- | --- |
| materials | More than `max_materials` (5) materials are used, or more than `max_blocks` (16) block ids. A material is a block with the shapes cut from it and its close variants, so stone bricks, their stairs and the mossy kind count once. |
| floating | A block has nothing under it or beside it. |
| flat walls | A straight line of one block is `flat_run` (12) or longer. Warns. |
| boss headroom | Fewer than `min_headroom` (6) air blocks sit above the boss footprint. |
| routes | Fewer than `min_entrances` (2) entrances, or an entrance can't reach the boss. |
| zones | A zone marked `lit` has walkable floor at block light 7 or below. Warns. |

Set any threshold per structure in `rules`.

## Limits

- Renders are block diagrams, not Minecraft screenshots. They show layout, scale and silhouette, not textures or lighting.
- Stairs and slabs are full blocks here. Walking is approximated with one-block steps.
- Light uses a simple spread of one level per block through air. It isn't the game's exact rule.
- The `.mcfunction` export needs a datapack or a `/function` call in the game. Nothing here runs the game for you.
- Always test a fight in the real game too.

## Running the tests

```powershell
cd tools/structure-mcp
python -m pytest
```

## Block states, colours and sheets

A palette entry may carry a block state: `minecraft:spruce_stairs[facing=north,half=top]`. The checks and the renders treat it as a full block. The export writes it out as it is.

A block that has nothing under it and nothing beside it is floating unless something is above it. A lantern under a beam hangs from the beam.

Renders use the average colour of each block's vanilla texture, from `structure_tool/block_colours.json`. Rebuild that file after a Minecraft update:

    python tools/structure-mcp/extract_colours.py <path to minecraft-client.jar>

Loom keeps the jar under `~/.gradle/caches/fabric-loom/<version>/`.

To render every spec and lay its four views out on one page, `structures/renders/<id>/sheet.png`:

    python tools/structure-mcp/sheets.py [id ...]

The MCP server loads the tool when it starts. After a change to `structure_tool`, restart the server or use the scripts above.
