# Immense update: final report

13 December 2026, branch `port/26.4`. Nothing is committed. The step by step record, with what was tested at each step, is `docs/immense-update-progress.md`.

## 1. The brief, item by item

| Item | State | Seen in the game |
|---|---|---|
| 26.4 port | Finished. Two fixes on the way: the Capitol kit looks up to 3 blocks round a blocked ring spot, and the tunnel run test no longer takes the run step for the copy number | Yes: every client game test, a dedicated server boot and a client join |
| F. No glow on custom mobs | Done. Marked mobs and Warlord tiers and up shed coloured motes | Yes, against a control shot with the vanilla glow |
| D. Research hand-in | Done. A tray in the node screen. A click on a pack stack plans it, a shift click plans every stack of that item, nothing moves until Hand in | Yes |
| E. Make it obvious | Done. First-join hub with three marked steps, a sidebar "Next" line, a "New" mark on `/cc`, cues and map pins for a boss or a site nearby, reminders of features never opened | Yes for the first join, the sidebar and the cue line. Reminders not waited for |
| G. `/cc` and every other menu | Done. Custom panels, button art with a pressed flash, a padlock for what is locked, a hover frame, a nine-slice tooltip frame, breadcrumbs, search, a Last opened row and a Ready now row. 30 other menu classes moved onto the same look | Yes for the hub, research, skills, shop, settings, crafting, bank and every menu `MenusTest` opens. Some not looked at one by one, see section 7 |
| C. Items, armour, mobs | Done. 48 items in three families, three armour sets, eight mobs | No. Tests only |
| B. Structures | Done. 12 sites and 3 arenas as specs, all `pass`, and the system that places them | Three sites and all three arenas seen placed in a real world |
| A. Three bosses | Done. The Benchmark, Highwater, the Second Sun | Each seen risen on its ground. No full fight has been played |

## 2. The three bosses

Design and phase tables: `docs/boss-designs.md`. All three are in the rotation in `world/boss/WorldBosses.java`, so six bosses now take turns at the two daily times. Each has 150,000 health before the crowd scaling the old three use. Each is fought on its own arena, which is placed when the fight starts and put back 30 seconds after it ends. `/bosses` lists all six.

| Boss | Arena | The one mechanic | Phases | Loot table |
|---|---|---|---|---|
| The Benchmark, ring II, called with a Bench Stone | Levelling Ground, 41x41 | Plots sit at three heights. Full damage only from a plot at the datum height, a quarter from anywhere else. Moves: Level, Re-survey, Chain, Levellers | 4. A quarter of the grid is condemned at 75%, 50% and 25% | `benchmark`: Datum Pin 3, 2, 1 by tier. Coins 40,000, 25,000, 10,000. Theodolite 6%, Gunter's Chain 4%, Chainman Cap 5% |
| Highwater, rings II to III, called with a Tide Bell | Dry Harbour, 45x37 | Real water rises and falls in the basin. It takes a tenth in the water and everything on ground the tide has left. Bollards make it fast. Moves: Breaker, Undertow, Tidewalkers | 3. The quay, then the shelf, then the harbour floor with a spring tide | `highwater`: Tide Glass 3, 2, 1. Coins the same. Tide Table 6%, Breaker Cutlass 4%, Slackwater Oilskin 5% |
| The Second Sun, ring III, called with a Noon Glass | Sundial Court, 43x43 | The gnomon's shadow is drawn on the floor and moves with the sun. Light builds Glare, Flare burns what is outside the shadow, at Noon it sets at an hour stone and can be hit in full. Moves: Flare, Noon, Rays, Two-Shadows | 3. The whole dial, then the outer ring is lost, then the middle ring heats in pulses | `second_sun`: Noon Brass 3, 2, 1. Coins the same. Kept Shadow 6%, Hour Hand 4%, Gnomon Visor 5% |

Weaker than the design: the boat hulls only block the Breaker by line of sight and are not swept away, and the Second Sun's death is a line of particles to the gnomon's tip and not the orb sinking.

## 3. Structures

All fifteen specs have the verdict `pass` with no warning. Each has its four renders and a sheet of them at `structures/renders/<id>/sheet.png`, and I looked at every sheet.

| Spec | Footprint | Height | What it is |
|---|---|---|---|
| fallen_ring_segment | 31x11 | 15 | A copper arc of the ring on dirt mounds with one line of light and a torn end |
| closure_post | 23x19 | 11 | The closure crew's staging camp. The weakest of the set, low and sparse |
| survey_station | 17x13 | 12 | A hut, a stone pad and a mast with pegs |
| last_position | 29x21 | 9 | An earth rampart with a sandbag parapet, a dugout and armour at its posts |
| inland_lighthouse | 21x15 | 28 | A banded lighthouse with a lit lamp, a jetty stub and a rowboat on dry ground. The best of the set |
| bridge_over_nothing | 41x11 | 10 | Three arches across dry ground with a second arcade a block off |
| standing_well | 12x12 | 21 | A well-head with its shaft climbing out of the roof to water at the top |
| doubled_barn | 16x20 | 14 | A gabled barn with a second ridge and gable cut through it |
| stair_to_nowhere | 20x14 | 21 | A brick wall and a stair to a doorway into air |
| containment_annex | 20x18 | 11 | A pale vault with a skylight and a broken corner |
| rebuild_floor | 28x20 | 10 | A stone floor with six coils and ash casts |
| worn_patch | 24x24 | 8 | A dark glassy ring with shards |
| levelling_ground | 41x41 | 14 | The Benchmark's grid of 25 plots |
| dry_harbour | 45x37 | 14 | Highwater's walled basin with three terraces |
| sundial_court | 43x43 | 16 | The Second Sun's dial with twelve hour stones and a gnomon |

`SpecsAreDistinctTest` fails if two specs share their ops and palette, a footprint or a set of palette blocks.

Placement (`com.civilcraft.world.structure`): one new site per world about every 25 minutes, 96 to 144 blocks from a player, by ring, capped at 48 in the first copy and 4 a copy. Chests are filled from `SiteLoot`, six structures have guards and the armour cannot be stripped. Admins have `cca site place <spec> [0-3]`, `cca site list` and `cca site remove`.

## 4. Items and mobs

The full list with what each does is `docs/content-designs.md`. As built: `items/content/SurveyGear.java`, `TideGear.java`, `SunGear.java` with their abilities under `items/ability/survey`, `tide` and `sun`, and the mobs in `world/miscopy/Miscopies.java`. Mobs turn up in place of a wild hostile mob at a chance of 6% shared between the kinds that fit the spot (`miscopyMobChance`).

## 5. What was smoke-tested and how

- Unit tests: 1,560 pass.
- Server game tests: 38 pass, three runs in a row on a clean test world.
- Client game tests on the hidden desktop, run with nothing else running: `smoke`, `update`, `menus`, `tunnelrun`, and before them OpenCode's runs of the rest. `UpdateTest` is new and photographs this update: the glow behind a wall, the hand-in tray, the first-join hub, the sidebar, three placed sites and the three bosses on their arenas. Pictures in `build/update-shots`.
- Dedicated server from `run/server` with a client joining as GL327: done at 20:55, with no error on either side. The second try at 23:55 did not start a server, see section 8.

## 6. Open lore questions

1. Run stops. `docs/LORE.md` says copies 31, 62, 93 and 124. The code stops at 25, 50, 75 and 100.
2. Name plates of custom mobs still show through walls, as vanilla name tags do. Hide them when the mob is out of sight?
3. Placed sites are permanent and capped. `structureRecycle` (off) puts the oldest looted one back when the cap is reached. A place that vanishes says something the lore does not.
4. Hand-ins are kept per player. A team shares its research tree, so a shared file per team would let members pool.
5. The wording of the five new rows in section 7 of `docs/LORE.md` is mine. What they say was approved.
6. Still open from before this run: "empty" voids against "none was quite empty", and "employees" against "contractors".

## 7. Not verified in the game

- A whole fight with any of the three bosses: the phases, the sounds, the rewards being paid, the calling items.
- Any of the 48 items in a hand, any of the three armour sets worn, any of the eight mobs alive. Their art came from the generators and nobody has looked at it.
- The site scheduler finding a place by itself, its cue and map pin, the guards, recycling.
- Reminders of unused features over real play time, and M.I.C.A's voice for them.
- Menus not looked at one by one: the ender chest pages, the trade screen, the bazaar and stock charts, the wardrobe, the relic bag, the slayer tier menu.
- A real logout between two clicks of a hand-in.

## 8. Things the owner should know

- The PC crashed at about 22:30 while a hidden client test ran beside two subagents. Nothing on disk was damaged. After that a game client was only ever run with nothing else running.
- At 23:55 the last join test found a server already listening on port 25565: the live one, started at 23:10, with GLSxyz and Glorb_8000 on it. The test client joined it as GL327 for about 70 seconds and was closed by its own timeout. The second server the test tried to start on `run/server` was refused by the world lock and changed nothing. No more builds or clients were run after that was noticed.
- That live server was started before the tide kit, the sun kit and the three bosses were built, so it does not have them, and its resource pack does not have their art. It needs a restart to get them. Builds made while it was running changed class files under it. Its log shows no error from that.
- A scheduled boss is skipped, with a line to everyone, when the ground at the chosen spot is more than 5 blocks off flat or is protected. The site picker does not look for flat ground yet.
- No coins in site chests yet: there is no coin item and no fitting reason code.
- `closure_post` is the weakest structure and would gain from another pass.
- OpenCode was working on the port in this checkout when the run began and stopped by 20:35.

## 9. Added beyond the list

Each can be cut.
- Motes in place of the outline, so a marked mob still reads as marked.
- Hand-ins take only an item as it was issued or found, the rule the site stores already follow. It also stops a worn tool being handed in and taken back new.
- A nemesis type gained one more trait tick hook each time the same grudge came back. Fixed.
- `/bosses`: one screen for all six world bosses with when, where, what each does and how to call it.
- The Sun Compass, which points at the nearest site or live boss.
- Guards at six of the structures.
- `firstJoinGuide` in the config for an owner who wants the hub left shut.
- The work orders entry is named Work Orders in the hub and in what players read, as the lore calls them.
- Structure tool: the 3D view fixed, true vanilla colours, materials counted as families so stairs and slabs can be used, a check that every block exists in this version of the game, and a sheet script.

## Every file created or changed in this run

From `git status`, kept to files written since the run began at 20:12 on 13 December 2026. The 26.4 port had already changed about 120 files before that and they are not listed unless this run touched them again. (new) marks a file that did not exist before.

**build.gradle** (1)

- `build.gradle`

**docs** (5)

- `docs/LORE.md`
- `docs/boss-designs.md` (new)
- `docs/content-designs.md` (new)
- `docs/immense-update-progress.md` (new)
- `docs/lore-proposals.md` (new)

**src/gametest/java** (11)

- `src/gametest/java/com/civilcraft/core/admin/AdminMenuTest.java`
- `src/gametest/java/com/civilcraft/core/guide/GuideTest.java` (new)
- `src/gametest/java/com/civilcraft/research/HandInsTest.java` (new)
- `src/gametest/java/com/civilcraft/test/TestClient.java`
- `src/gametest/java/com/civilcraft/test/TunnelRunTest.java`
- `src/gametest/java/com/civilcraft/test/UpdateTest.java` (new)
- `src/gametest/java/com/civilcraft/world/boss/BenchmarkTest.java` (new)
- `src/gametest/java/com/civilcraft/world/boss/HighwaterTest.java` (new)
- `src/gametest/java/com/civilcraft/world/boss/SecondSunTest.java` (new)
- `src/gametest/java/com/civilcraft/world/miscopy/MiscopiesTest.java` (new)
- `src/gametest/java/com/civilcraft/world/structure/StructureSitesTest.java` (new)

**src/gametest/resources** (1)

- `src/gametest/resources/fabric.mod.json`

**src/main/java** (84)

- `src/main/java/com/civilcraft/CivilCraft.java`
- `src/main/java/com/civilcraft/achievements/Achievements.java`
- `src/main/java/com/civilcraft/assistant/Presence.java`
- `src/main/java/com/civilcraft/core/admin/Board.java`
- `src/main/java/com/civilcraft/core/config/Config.java`
- `src/main/java/com/civilcraft/core/gui/Confirm.java`
- `src/main/java/com/civilcraft/core/gui/Icon.java`
- `src/main/java/com/civilcraft/core/gui/MainMenu.java`
- `src/main/java/com/civilcraft/core/gui/Menu.java`
- `src/main/java/com/civilcraft/core/gui/PagedMenu.java`
- `src/main/java/com/civilcraft/core/gui/Panel.java` (new)
- `src/main/java/com/civilcraft/core/gui/PlayerPicker.java`
- `src/main/java/com/civilcraft/core/gui/TextInput.java`
- `src/main/java/com/civilcraft/core/guide/Cues.java` (new)
- `src/main/java/com/civilcraft/core/guide/Guide.java` (new)
- `src/main/java/com/civilcraft/core/guide/Hints.java` (new)
- `src/main/java/com/civilcraft/echest/VirtualEchest.java`
- `src/main/java/com/civilcraft/economy/auction/AuctionMenu.java`
- `src/main/java/com/civilcraft/economy/bank/BankMenu.java`
- `src/main/java/com/civilcraft/economy/bazaar/BazaarMenu.java`
- `src/main/java/com/civilcraft/economy/bazaar/ProductMenu.java`
- `src/main/java/com/civilcraft/economy/shop/MarketMenu.java`
- `src/main/java/com/civilcraft/economy/shop/ShopMenu.java`
- `src/main/java/com/civilcraft/economy/shop/StoresMenu.java`
- `src/main/java/com/civilcraft/economy/stocks/StockMenus.java`
- `src/main/java/com/civilcraft/items/CheckRecipeMenu.java`
- `src/main/java/com/civilcraft/items/CraftMenu.java`
- `src/main/java/com/civilcraft/items/ItemBrowser.java`
- `src/main/java/com/civilcraft/items/ItemCommands.java`
- `src/main/java/com/civilcraft/items/ItemPage.java`
- `src/main/java/com/civilcraft/items/ability/sun/Sun.java` (new)
- `src/main/java/com/civilcraft/items/ability/survey/Survey.java` (new)
- `src/main/java/com/civilcraft/items/ability/tide/Tide.java` (new)
- `src/main/java/com/civilcraft/items/content/ItemContent.java`
- `src/main/java/com/civilcraft/items/content/SunGear.java` (new)
- `src/main/java/com/civilcraft/items/content/SurveyGear.java` (new)
- `src/main/java/com/civilcraft/items/content/TideGear.java` (new)
- `src/main/java/com/civilcraft/items/enchant/CustomEnchantsMenu.java`
- `src/main/java/com/civilcraft/items/relic/RelicCurator.java`
- `src/main/java/com/civilcraft/minimap/Minimap.java`
- `src/main/java/com/civilcraft/mobs/MobTiers.java`
- `src/main/java/com/civilcraft/mobs/MobType.java`
- `src/main/java/com/civilcraft/mobs/Mobs.java`
- `src/main/java/com/civilcraft/mobs/Motes.java` (new)
- `src/main/java/com/civilcraft/orders/Orders.java`
- `src/main/java/com/civilcraft/politics/PartyMenu.java`
- `src/main/java/com/civilcraft/records/RecordsMenu.java`
- `src/main/java/com/civilcraft/research/HandIns.java` (new)
- `src/main/java/com/civilcraft/research/PerkMenu.java`
- `src/main/java/com/civilcraft/research/Research.java`
- `src/main/java/com/civilcraft/research/ResearchData.java`
- `src/main/java/com/civilcraft/research/ResearchMenu.java`
- `src/main/java/com/civilcraft/settlement/StationsMenu.java`
- `src/main/java/com/civilcraft/settlement/TownMenu.java`
- `src/main/java/com/civilcraft/settlement/caravan/CaravanMenu.java`
- `src/main/java/com/civilcraft/skills/SkillPage.java`
- `src/main/java/com/civilcraft/slayer/TierMenu.java`
- `src/main/java/com/civilcraft/social/TradeMenu.java`
- `src/main/java/com/civilcraft/world/boss/ArenaFight.java` (new)
- `src/main/java/com/civilcraft/world/boss/Benchmark.java` (new)
- `src/main/java/com/civilcraft/world/boss/BossHub.java` (new)
- `src/main/java/com/civilcraft/world/boss/Calls.java` (new)
- `src/main/java/com/civilcraft/world/boss/Highwater.java` (new)
- `src/main/java/com/civilcraft/world/boss/SecondSun.java` (new)
- `src/main/java/com/civilcraft/world/boss/WorldBossFight.java`
- `src/main/java/com/civilcraft/world/boss/WorldBosses.java`
- `src/main/java/com/civilcraft/world/boss/WorldEvents.java`
- `src/main/java/com/civilcraft/world/capitol/CapitolCommand.java`
- `src/main/java/com/civilcraft/world/hunt/HuntMenu.java`
- `src/main/java/com/civilcraft/world/miscopy/Miscopies.java` (new)
- `src/main/java/com/civilcraft/world/nemesis/Nemeses.java`
- `src/main/java/com/civilcraft/world/nether/NetherMobs.java`
- `src/main/java/com/civilcraft/world/rift/RiftMobs.java`
- `src/main/java/com/civilcraft/world/structure/Arenas.java` (new)
- `src/main/java/com/civilcraft/world/structure/Guards.java` (new)
- `src/main/java/com/civilcraft/world/structure/PlacedSite.java` (new)
- `src/main/java/com/civilcraft/world/structure/Placer.java` (new)
- `src/main/java/com/civilcraft/world/structure/SiteLoot.java` (new)
- `src/main/java/com/civilcraft/world/structure/Sites.java` (new)
- `src/main/java/com/civilcraft/world/structure/StructureCommand.java` (new)
- `src/main/java/com/civilcraft/world/structure/StructureSpec.java` (new)
- `src/main/java/com/civilcraft/world/structure/Structures.java` (new)
- `src/main/java/com/civilcraft/world/travel/FastTravel.java`
- `src/main/java/com/civilcraft/world/tunnel/CopyGateMenu.java`

**src/test/java** (5)

- `src/test/java/com/civilcraft/mobs/MobTiersTest.java`
- `src/test/java/com/civilcraft/world/boss/BossMovesTest.java`
- `src/test/java/com/civilcraft/world/boss/RewardsTest.java`
- `src/test/java/com/civilcraft/world/boss/ScheduleTest.java`
- `src/test/java/com/civilcraft/world/structure/SpecsAreDistinctTest.java` (new)

**tools** (16)

- `tools/armor_sun.py` (new)
- `tools/armor_survey.py` (new)
- `tools/armor_tide.py` (new)
- `tools/gui.py` (new)
- `tools/models_sun.py` (new)
- `tools/models_survey.py` (new)
- `tools/models_tide.py` (new)
- `tools/structure-mcp/README.md` (new)
- `tools/structure-mcp/extract_colours.py` (new)
- `tools/structure-mcp/sheets.py` (new)
- `tools/structure-mcp/structure_tool/block_colours.json` (new)
- `tools/structure-mcp/structure_tool/block_ids.json` (new)
- `tools/structure-mcp/structure_tool/checks.py` (new)
- `tools/structure-mcp/structure_tool/render.py` (new)
- `tools/structure-mcp/structure_tool/spec.py` (new)
- `tools/structure-mcp/tests/test_structure_tool.py` (new)

**structures/** (15 specs, each with four renders and a sheet under `structures/renders/<id>/`)

- `structures/bridge_over_nothing.json` (new)
- `structures/closure_post.json` (new)
- `structures/containment_annex.json` (new)
- `structures/doubled_barn.json` (new)
- `structures/dry_harbour.json` (new)
- `structures/fallen_ring_segment.json` (new)
- `structures/inland_lighthouse.json` (new)
- `structures/last_position.json` (new)
- `structures/levelling_ground.json` (new)
- `structures/rebuild_floor.json` (new)
- `structures/stair_to_nowhere.json` (new)
- `structures/standing_well.json` (new)
- `structures/sundial_court.json` (new)
- `structures/survey_station.json` (new)
- `structures/worn_patch.json` (new)

**Generated resources** under `src/main/resources`, written by the tools and the recipe test, counted by folder:

- `assets/civilcraft/armor_colours.json`: 1 files
- `assets/civilcraft/font/gui.json`: 1 files
- `assets/civilcraft/items/gui`: 23 files
- `assets/civilcraft/models/item`: 72 files
- `assets/civilcraft/textures/entity`: 6 files
- `assets/civilcraft/textures/gui`: 17 files
- `assets/civilcraft/textures/item`: 26 files
- `assets/minecraft/textures/gui`: 4 files
- `data/civilcraft/recipe/bench_stone.json`: 1 files
- `data/civilcraft/recipe/bilge_pump.json`: 1 files
- `data/civilcraft/recipe/boat_hook.json`: 1 files
- `data/civilcraft/recipe/bollard_maul.json`: 1 files
- `data/civilcraft/recipe/breaker_cutlass.json`: 1 files
- `data/civilcraft/recipe/burning_glass.json`: 1 files
- `data/civilcraft/recipe/chainman_boots.json`: 1 files
- `data/civilcraft/recipe/chainman_chestplate.json`: 1 files
- `data/civilcraft/recipe/chainman_helmet.json`: 1 files
- `data/civilcraft/recipe/chainman_leggings.json`: 1 files
- `data/civilcraft/recipe/dial_plate.json`: 1 files
- `data/civilcraft/recipe/gnomon_boots.json`: 1 files
- `data/civilcraft/recipe/gnomon_chestplate.json`: 1 files
- `data/civilcraft/recipe/gnomon_helmet.json`: 1 files
- `data/civilcraft/recipe/gnomon_leggings.json`: 1 files
- `data/civilcraft/recipe/gunters_chain.json`: 1 files
- `data/civilcraft/recipe/harbour_rope.json`: 1 files
- `data/civilcraft/recipe/hour_hand.json`: 1 files
- `data/civilcraft/recipe/lead_line.json`: 1 files
- `data/civilcraft/recipe/noon_glass.json`: 1 files
- `data/civilcraft/recipe/peg_mallet.json`: 1 files
- `data/civilcraft/recipe/plumb_bob.json`: 1 files
- `data/civilcraft/recipe/ranging_pole.json`: 1 files
- `data/civilcraft/recipe/second_shadow_charm.json`: 1 files
- `data/civilcraft/recipe/sighting_rod.json`: 1 files
- `data/civilcraft/recipe/slackwater_boots.json`: 1 files
- `data/civilcraft/recipe/slackwater_chestplate.json`: 1 files
- `data/civilcraft/recipe/slackwater_helmet.json`: 1 files
- `data/civilcraft/recipe/slackwater_leggings.json`: 1 files
- `data/civilcraft/recipe/style_dagger.json`: 1 files
- `data/civilcraft/recipe/sun_compass.json`: 1 files
- `data/civilcraft/recipe/sunset_bow.json`: 1 files
- `data/civilcraft/recipe/survey_chain.json`: 1 files
- `data/civilcraft/recipe/theodolite.json`: 1 files
- `data/civilcraft/recipe/tide_bell.json`: 1 files
- `data/civilcraft/recipe/tide_table.json`: 1 files
