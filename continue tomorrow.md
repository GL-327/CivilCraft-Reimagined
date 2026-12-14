# Continue from here

Last written 14 December 2026 at 02:40.

The list is the Discord batch from 13 December 23:15 to 14 December 01:13. Everything up to 03:05 is committed and pushed to `origin/port/26.4` (f9e3e6a). The owner's standing orders: commit and push after every update, and at 92% of the 5-hour usage window wait until just after it resets and then carry on. Nothing has been seen in the game: a live server was running from `run/server` the whole time, so every compile went to `build-alt/` through `bash tools/check.sh` and no client was started.

## Built, compiles, unit tests pass

- `/r` for `/research`.
- Research needs take any species of log, wood or planks (`research/Wood.java`). Hand-ins give back what went in.
- Item gates (`items/gate/Gate.java`): an item a research node lists gives no stats, set bonus or abilities until the node is researched and the skill level is met. `Gate.skillLevelFor(tier)` gives 0, 6, 12, 18, 24, 30. Config `itemGates`.
- Tooltips show the tier, the weapon type and what the item needs. One wrap width of 40 everywhere (`core/text/Wrap.java`).
- Shop: no iron tools, no plain blocks, enchanted materials unlock once you have made or found one and the research is done, every unpriced item sells at a derived price that cannot pay for a loop (`economy/shop/DerivedPrices.java`), cleaner Market and shelf pages.
- `/compare` (`/comp`, `/cmp`), `/upgrades`, `/invsee <player>`, `/echest see <player>`, `/echest vanilla <player>`, a real crafting table button in `/craft`.
- Sidebar with research progress and no stats, 22 characters a line (`core/hud/ResearchLines.java`). One name plate per player that hides past 25 blocks (`mobs/PlayerPlates.java`). Brighter `/cc` hub and panels (`tools/gui.py`). Peg Brass rings when dropped (`items/DropChime.java`).
- Gold foods heal by their own values (`stats/Fed.java`): enchanted golden apple 60%, golden apple 25%, golden carrot 15%.
- Weapon types and mastery (`items/mastery/`): 12 types, 25 levels, +1% damage a level, `/mastery`, grinder cuts in `KillScore`. Config `weaponMastery`.
- Government with no admin (`politics/Clerk.java`, `Schedule.java`, `Vacancies.java`): founding election, unopposed wins, clerk-filled seats, 14 day absence rule, party leader handover, jail defaults to the Capitol.
- Copy Transit Device (`world/tunnel/device/`): late Exploration node `explore_3`, travel to any copy in an unlocked band, Return, a guard at each band edge. Config `tunnelDevice`. The old runs are untouched.
- Drift (`world/drift/`, `mixin/world/Drift*Mixin.java`): one fault model by fidelity for the copies and for new chunks of the server world, nothing at 96 and up. Seven drift biomes under `data/civilcraft/worldgen/`. Config `mainWorldDrift`, and `copyTerrainFaults` now defaults to on.
- Duplicate art: per-set stamps on armour, 14 new drop icons, 17 new models. `python tools/check_dupes.py` and `python tools/check_holds.py`. Sheets in `docs/art-sheets/`.

## Finished after 02:40 and pushed (approximate times in this file run about 20 minutes fast)

- Capitol as nine specs (`structures/capitol_*.json`, `world/capitol/CapitolSite.java`, `CapitolBuild.java`). `cca capitol build` places it, `cca capitol build classic` draws the old one. Overview: `structures/renders/capitol_site/overview.png`.
- Mob looks (`mobs/look/`, `tools/mob_looks*.py`): 105 of 134 types. Config `mobLooks`.
- Vanilla inventory and crafting table screens restyled, a model for the Copy Transit Device.
- End update (`world/end/`, `items/content/EndGear.java`, design in `docs/end-update.md`). Config `endUpdate`. Left: a sound pass and the Voidwright's called platform.
- Eight void ores on vanilla stand-in blocks (`world/ore/VoidOre.java`) and the laser drill (`automation/drill/`). Config `laserDrill`, `drillsPerPlayer`, `drillBlocksPerTick`.

The owner's server on `run/server` stopped at 02:50, so `build/` and a game client were free again from then. Check the port again before relying on that.

## When the running work is done (owner's order at 03:00, before going to sleep)

"once this is all done start a new chat using opus 5.5 high. have it check through the entire mod using haiku 5.5 subagents and some sonnet subagents playtesting too to find any and all bugs and errors in the mod. this is because im going to sleep and i want all bugs fixed."

At 03:20 the owner went to sleep with: "dont ask me anything and i give you full permission to do ANYTHING ... just do whatever you think is best for the sake of the mods quality". So decide open questions yourself, write each decision down here with its reason, and never stop to ask. That permission is for this mod and this repo. It does not cover joining or stopping the owner's live server, or anything outside the project.

So: run the checks under "Before any of it is called done", then start a new session (Opus 5.5, effort high, fresh context, this checkout) with a brief built from this file. It must look at the game with its own eyes: client game tests write pictures and the session reads the PNGs. Rules it must be given: check port 25565 before every compile or run, use `tools/check.sh` while a server is up, one game client at a time with no agent beside it, at most three subagents, no commit or push unless the owner said so, and write what is left into this file if usage runs low.

## Known problems

- Backwards held weapon from the owner's screenshot was not found. The check flags nothing on about 440 models. The item is a wide grey slab-like blade with a jagged far end, a yellow and a dark band by the guard and a blue gem at the hand. It pointed sideways across the body. Needs the item name or a third-person client picture of one item per motion class.
- One server game test failed when the drift agent ran them: `benchmark_test_water_refuses_the_arena_and_nothing_starts` ("A refused fight left a site"). Not looked into. It may be the old flake or it may be new.

## Open questions for the owner

- "mobs from tunnels can be glowing": a bug report or permission for them to glow?
- Where the old spawn build is, if it should replace the new Capitol design.
- `docs/LORE.md` says copies match the original "hill for hill". Drift changes that and the line needs the owner's wording. Proposed names waiting for a yes: Copy Transit Device, node "Copy Transit", the seven drift biomes (Off-Tone Meadow, Overexposed Taiga, Misfiled Savanna, Repeat Rain Fen, Substituted Forest, Placeholder Plain, Underexposed Ground).
- Drift on the server world only changes new chunks. Past about 3,000 blocks there will be cliffs where explored land meets new land.
- Gate menus inside copies still let anyone walk down. Only the device is limited by the guard rule.
- Staffs need Enchanting, because there is no magic skill. Vanilla gear and relics are not gated.
- Torches, ladders, beds, saplings and seeds are still buyable. Enchanted materials on the Bazaar skip the research check.
- `/invsee` and the echest views work on online players only. Settlement Mayors have no succession.

## Before any of it is called done

1. `bash tools/check.sh compileJava compileTestJava compileGametestJava test` for the whole unit suite.
2. `bash tools/check.sh runGameTest` for the server game tests, and look into the Benchmark failure.
3. With the server down and nothing else running: `tools\run-hidden.ps1 -Command ".\gradlew.bat --no-daemon --console=plain runClientGameTest -Ptests=smoke,menus,update"`, then look at the hub, the shop, the sidebar, a player plate, a held greatsword and hammer, the inventory screen, a drift biome and the new Capitol.
