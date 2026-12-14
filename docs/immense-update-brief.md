# Immense update: brief for Fable

Read this whole file, then `docs/LORE.md`, `docs/structure-quality.md` and `docs/port-26.4.md`, before you change anything. This is a large job, and you are expected to use your own judgement to add more than is listed here.

## 0. Ground rules

1. **Lore gate.** `docs/LORE.md` says nothing gets added without a place in the MFLUX story, and new facts need the owner's say-so. Every boss, structure, item, mob and drop needs a reason inside the copied-worlds lore. When you need a new fact (a boss's name, a faction, a backstory), write it into `docs/lore-proposals.md` with a one-line reason, and ask the owner. Do not invent lore and build on it.
2. **Port first.** Finish the 26.4 port (`docs/port-26.4.md`) on `port/26.4`, then build this on top of it. If the port is not finished, say so and stop.
3. **No commits, no pushes, no AI attribution.** The owner commits by hand. Leave the work in the working tree on a branch.
4. **Smoke test before you report done.** Start the dedicated server from `run/server` and load the client. Unit tests alone miss startup crashes.
5. **Own design.** Do not copy the layout of any other game's menus. Design the UI from first principles.
6. **Writing style.** Any player-facing text and any doc you write: no em dashes, no Oxford commas.
7. **Ask before paid services.** Meshy and CellCog use credits. Ask the owner before you call them.

## 1. What the owner asked for

**A. Three new bosses.** Each one needs:
- A unique mechanic, not a re-skin of `GaleTyrant`, `StoneColossus` or `AshenWyrm`.
- Phases mapped to zones in its arena (see `docs/structure-quality.md`, section 7).
- Its own boss bar, sound cue, death event and loot table.
- A spawn rule that uses the existing schedule in `world/boss/Schedule.java`.
- A reward path through `world/boss/Rewards.java`.
- Entry: how a player finds or summons it. Make this obvious (see item E).

**B. At least ten new structures.** Each one must be:
- Fully designed, with a lore reason, a palette and a footprint no other structure shares.
- Built as a spec in `structures/`, then passed through `review_structure` with a verdict of `pass`, or with each `warn` explained in the report.
- Given its four renders, which you have looked at.
- Random in spawn, placed through the existing systems: `world/tunnel/Copies.java`, `world/tunnel/CopyWorlds.java`, `world/tunnel/Anomalies.java`, `settlement/scan/RoomFinder.java` and `world/capitol` where it fits.
- Unique. Write a test that hashes each spec's ops and fails if two specs match.

**C. Many new tools, armour, weapons, unique mobs and item drops.** Follow the existing patterns:
- Gear lives in `items/content/*` (about 50 files, for example `BossGear.java`, `NetherGear.java`, `SlayerGear.java`).
- Drops live in `mobs/WildDrops.java`, `mobs/Loot.java`, `mobs/RareRolls.java` and `world/tunnel/AnomalyLoot.java`.
- Mob types live in `mobs/MobType.java`, `mobs/MobTiers.java` and `mobs/Family.java`.
- Every new item needs a name, a texture, a model, a recipe or drop source and a lore reason.
- Aim for a lot. The owner asked for "a LOT". A rough count to reach is at least 30 new items, 8 or more new mobs, and at least 3 armour sets.

**D. Research tree: take items out of the inventory.** In `research/ResearchMenu.java`, add a control that moves matching items from the player's inventory into a research need. Requirements:
- Works for a single slot, a full stack, and "all matching" through shift-click.
- Validated on the server. The client never decides what was consumed.
- No duplication, and nothing is lost if the player logs out mid-action.
- Shows what will be taken before it is taken.

**E. Make it much more obvious to players.** The owner says it is easy to miss. Add several layers:
- A first-join guide that opens `/cc` and points at the three things a new player should try.
- A sidebar hint that names the next useful step.
- A visible pulse or badge on the `/cc` entry in the sidebar when there is something new.
- Action bar and boss bar cues when a boss or structure spawns nearby.
- Map or compass markers for active spawn events.
- Mica (the assistant, `assistant/`) reminds players of unused features at sensible moments.

**F. No glow on custom mobs.** Custom nether mobs glow and show through walls. The cause is in `mobs/Mobs.java`:
- Line 137 and line 513 join glow teams.
- Line 375 sets `setGlowingTag`.
- `glowOf` at line 663 reads `MobType.glow()` and `MobTiers.tier(...).glow()`.
- `world/nemesis/Nemeses.java` line 430 also sets `setGlowingTag(true)`.

Remove glow from every custom mob. If a mob needs a visual cue, use the nameplate or particles instead. Test it in the client: a nether mob behind a wall must not show through it.

**G. The `/cc` menu, and every other menu too.** `/cc` is registered in `core/gui/MainMenu.java` (line 102), `core/hud/Sidebar.java` (line 251) and `core/gui/SettingsMenu.java` (`/cc settings`). Redesign it:
- Use custom textures for buttons. Make normal, hover, pressed and disabled states, plus icons, panel frames, tab headers and section dividers. Put them under `src/main/resources/assets/civilcraft/textures/gui/`. That folder does not exist yet, so create it. Use nine-slice textures so panels scale.
- A clear grid with sections, a breadcrumb, tooltips, a search box and a "recent" row.
- Apply the same look to the other menus: research, settings, war, caravan, slayer, and the rest. `/cc` comes first.
- Keep text readable. The owner's M.I.C.A font note says glyphs are capped at 256 texels, and the ascent cannot exceed the height cap. Check any custom font against that before you ship it.

## 2. Tools and skills available

Use these. Ask the owner before any that cost money.

**Already enabled in this Claude install:** SpriteCook (textures, sprites, UI kits, animated assets), Minecraft Modding (Fabric porting and debugging), Dep Upgrade, Design, audit-suite (accessibility and UX review), animation-studio.

**Offered as install cards, not yet enabled by the owner:**
- Spi3der: 3D modelling
- Meshy: AI 3D models and textures (paid)
- CellCog: 3D and game assets (paid)
- PlayCanvas: GLB inspection and shader helpers
- agentvfx: VFX previews
- Icon Creator: icon sets
- Architecture & Built Environment Academy: structure design
- GameGene: boss design precedents from shipped games
- agent-architecture-designer: review team for encounters
- Java Backend Skills: Java build and testing
- Prompt Design: writing and testing prompts and rubrics
- render-visual-skill: diagrams and schematic sheets as PNG
- parallax-threejs: visual regression for 3D previews
- Agent Design: specs for agents

**Install from a terminal (owner runs these):**
- Blockbench MCP (`jasonjgardner/blockbench-mcp-project`): modelling, texturing, PBR, animation. Needs the Blockbench desktop app.
- MCDxAI `minecraft-fabric-dev`: mixin validation and source lookup.
- chapmanjw's Minecraft plugin: structure builder agent.
- `ksoichiro` texture-creation: pulls vanilla textures for reference.

**Fabric mods to study or depend on** (check each for 26.4 first): GeckoLib (animated mobs and bosses), Blockbench Import Library, LumenFX (shader VFX), Cascade (particles and beams), VFX Weaver API, Fiw Bosses (multi-phase reference), Muchmoredungeons, Loquat, Worldgen Devtools (jigsaw), Mo' Structures 26.x port.

**Local tools in this repo:**
- The structure MCP, `tools/structure-mcp`: `list_specs`, `check_structure`, `render_structure`, `review_structure`, `export_structure`. Use it for every structure.
- Blender MCP, when Blender is open: for models and renders.
- The `skill-creator`, `mcp-server-dev`, `run`, `hookify`, `playground`, `code-review` and `simplify` skills.

## 3. Use your own intuition

The list above is the floor, not the ceiling. Look for gaps the owner did not name and fill them when they fit the lore: missing progression steps, dead-end items, empty biomes, unclaimed mob drops, UI states nobody designed, boss rewards that never get used. Write each extra idea into the report, with a reason, so the owner can cut it.

## 4. Order of work

Do the small safe items first, so the owner can see progress early:
1. Glow removal (F), and the research inventory option (D).
2. Discoverability (E).
3. The `/cc` menu and the other menus (G).
4. Items, weapons, armour and mobs (C).
5. Structures (B), each through the structure tool.
6. Bosses (A).
7. Your own additions.

After each step, run the smoke test and write a short checkpoint in `docs/immense-update-progress.md`: what changed, what was tested, what failed and what you did not check. Keep going until every step is done or blocked. If a step is blocked on lore, write the proposal and move on to the next step.

## 5. Your final report

Include:
- Every file you created or changed.
- Every spec in `structures/` with its verdict and its four renders.
- Every boss with its phases and loot.
- What you smoke-tested and how.
- Every open lore question.
- What you could not verify in the game, and why.
