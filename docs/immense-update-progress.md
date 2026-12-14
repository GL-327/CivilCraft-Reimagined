# Immense update: progress

One checkpoint per step of `docs/immense-update-brief.md`. Newest at the bottom.

## Port check (13 December 2026)

The 26.4 pins are in `gradle.properties` and the tree compiles. It was not finished when this run started.

- Passed: `compileJava`, `compileTestJava`, `compileGametestJava`, the unit tests, the 17 server game tests and a boot of the dedicated server from `run/server` with no mixin failure.
- Failed: the full client test run that OpenCode started at 19:55 (`runClientGameTest -Ptests=all`) ended at 20:28 after 33 minutes with `AssertionError: The Capitol kit did not place the gate` in `TunnelRunTest.java:68`. Everything before the tunnel run test had passed. Nothing in its log points at the changes below.
- OpenCode was still running client tests in this checkout (`-Ptests=hud,anims` from 20:31, which passed). The owner was asked who finishes the port and answered that this run takes it over.
- Cause of the failure: `cca capitol kit` gives each station one position on a ring and skipped the tunnel gate because that one position was blocked ("no standing room for tunnel_gate"). The port did not touch this code. `world/capitol/CapitolCommand.java` now looks up to 3 blocks around a blocked position for ground a station fits on, clear of other stations.
- In progress at 20:36: `tools\run-hidden.ps1 ... runClientGameTest -Ptests=smoke,update,menus,tunnelrun`, log in `build\update-client.log`. Do not compile while a client run is going: the dev client loads classes from `build/classes` as it needs them.
- 20:36 run: smoke, update and menus passed and the gate was placed. The tunnel run test then failed at "Never managed to arrive in the first copy". Not a port bug: the test compared the world name with the run step (`copy_1`) and a step 1 run has gone to copy 25 since commit 641dc87. `TunnelRunTest.inCopy` now uses `Depth.runStop`. Rerun started at 20:45, log in `build\tunnelrun-client.log`.
- Open lore question: `docs/LORE.md` says a run stops at copies 31, 62, 93 and 124. The code stops at 25, 50, 75 and 100 (`Depth.RUN_STOPS`).
- 20:48 rerun: through the whole first stop and into copy 50, then "The tunnel opened no menu". The test's own comment says the click can miss on broken ground and it tries four spots. `TunnelRunTest.useTunnel` now reports the player, the tunnel prop, the entities near it and what the client was aiming at when that happens.
- 20:50 rerun: passed. The whole run: copy 25, copy 50, signing on, the last run to copy 100 and back. So that miss is a flake in the test and it is still there.
- 20:55 join: the dedicated server started from `run/server`, a client on the hidden desktop joined as GL327 and stayed 80 seconds. No mixin failure and no exception on either side.

**The port is finished as far as it can be checked here.** On 26.4: compile, unit tests, 17 server game tests, every client game test (OpenCode's runs for all but the tunnel run, plus `hud`, `anims` and `assistant`, and this run's `smoke`, `update`, `menus` and `tunnelrun`), a dedicated server boot and a client join.

Not checked: a long play session, a second player, and the M.I.C.A model path, which stays off while she rests.

## Step 1a: no glow on custom mobs (F)

What changed:
- `mobs/Mobs.java`: no mob joins a glow team and none is given the glowing tag. The tag is cleared whenever a profile is applied and again as each mob loads, so mobs an older build saved with it lose it. The old `cc_glow_*` scoreboard teams are removed when the server starts.
- `mobs/MobType.java`, `mobs/MobTiers.java`: `glow` is gone. A type or a tier from Warlord up has `motes`, a colour.
- `mobs/Motes.java` (new): the colours. A mob with motes sheds two dust particles every half second. Particles stop at a wall, an outline does not.
- `world/nether/NetherMobs.java`, `world/rift/RiftMobs.java`: every `.glow(...)` is now `.motes(...)` in the same colour.
- `world/nemesis/Nemeses.java`: no glowing tag. A nemesis sheds dark red motes.

Fixed on the way: a nemesis type gained one more trait tick hook every time the same grudge came back, so its trait ran twice, then three times. The hook is now added once.

Left alone on purpose, for the owner to rule on: glows that an item or a piece of kit puts on a target for a few seconds (`Gaze`, `GearPerks`, `PetPerks`, `RelicEffects`), the per-player highlight Drius gives the wearer of his armour (`drius/Assist.java`), and the outlines on display props such as the spider's egg sacs. None of them is a custom mob that always glows.

Tested:
- Unit test `MobTiersTest.motesStartAtWarlord`.
- Server game test `HandInsTest.customMobsAreNeverOutlined`: a Kiln Blaze and a tier 8 mob are not glowing and are in no team, and a glowing tag set by hand is cleared.
- Dedicated server on the playtest world: the saved scoreboard held `cc_glow` teams before the start and none after it.

Checked in the client at 20:36: `UpdateTest` (run with `-Ptests=update`) puts a Kiln Blaze behind a stone wall and photographs it. `build/update-shots/0001_update-glow-wall.png` shows the wall and no outline. The control shot `0002_update-glow-wall-control.png`, the same view with the vanilla glowing effect, shows the outline through the wall, so the first picture would have caught one. The client also reports the mob as not glowing.

Still visible through a wall: the name plate, as in vanilla. Open question for the owner: should name plates of custom mobs be hidden when the mob is out of sight?

## Step 1b: hand items in to a research need (D)

What changed:
- `research/HandIns.java` (new): the whole feature, all of it on the server. What is handed in is a count on the player's file (`ResearchData.handedIn`, keyed by node and item).
- `research/ResearchMenu.java`: the node screen has a column for each need. Top is what it asks for, middle is what is on file, bottom is the tray. A click on a stack in the pack puts that slot on the tray. A shift click puts every stack of that item on it. A click on a tray cell adds one full stack and a shift click adds all. The tray shows the exact stacks and the Hand in button lists them. Nothing leaves the pack until that button is clicked.
- `research/Research.java`: a need is met by what is on file plus what is carried. Researching uses the file first and the pack for the rest.

Rules it keeps:
- The tray is only a plan. On confirm the server reads the pack again and takes no more than is there, and no more than the need still wants.
- An item leaves the pack and goes on file in the same step, so it is never in both places or in neither. Logging out before confirming loses nothing because nothing has moved. After confirming, the count is in the profile, which is saved on logout.
- Only an item as it was issued or found can be handed in. A renamed, enchanted or worn stack is refused, because the file keeps a count and would hand back a new one. It still counts from the pack. This matches the rule the site stores already follow in `docs/LORE.md`.
- What is on file can be taken back until the node is researched. If a teammate researches the node, or a need shrinks, the surplus comes back on join or when the tree is opened. A full pack keeps it on file. Nothing is dropped on the ground.

Tested:
- Server game test `HandInsTest.handingInMovesEachItemOnceAndGivesItBack`: planning moves nothing, a renamed stack is refused, a slot emptied after planning is not taken, pack plus file stays the same number throughout, a confirmed tray cannot be confirmed twice, a full pack loses nothing and a researched node returns everything.
- All 17 server game tests pass.

Checked in the client at 20:36: `UpdateTest` opens the first node, clicks a pack stack onto the tray, confirms it and takes it back, and checks the count on file after each step. Pictures `0004` to `0007` in `build/update-shots`.

Not checked: a real logout between two clicks, and the screen on a node with five needs.

Open design question for the owner: hand-ins are kept per player. A team shares its tree, so a shared file per team would let members pool towards one need. It was left out because joining and leaving a team would need rules for who keeps what.

## Step 2 plan: make it obvious (E)

Not built yet. This is the design, so the work can be picked up from here.

- New package `core/guide`. `Guide` keeps a small profile record per player: whether they were welcomed, which first steps they have tried, which hub entries they have ever opened and which reminders they have had.
- First join: three seconds after a first join the hub opens with three entries marked "Start here" and numbered: work orders, the research tree and crafting. Chat says the same in three lines. A step is ticked when its entry is opened. It works while M.I.C.A rests, because the chip's own display carries it.
- `MainMenu` gets two small hooks: one to decorate an entry's icon for a viewer (badge, glint, extra lore) and one that is told which entry a player opened.
- Sidebar: one line that names the next useful step, from a list of providers in priority order (first steps, research ready, an event nearby, a reward waiting). A second line shows `/cc` and pulses a "new" mark while any hub entry has news the player has not looked at.
- Cues: when a world boss arrives or a structure event starts, players near it get an action bar line with an arrow and the distance, and a short boss bar. `Cues` is the one place that does this. Thin spots already have their own.
- Markers: `Minimap.buildPins` reads a list of marker sources, so thin spots and structure events get pins next to the boss and the rifts.
- Reminders: the hub hook records what a player has used. At quiet moments (back at the Capitol, a few minutes after joining) one unused feature is named, once each and at most one every ten minutes. M.I.C.A says it when she is awake. The system voice says it when she rests.

Hooks found for this: `MainMenu.add` and `addSummary` (core/gui/MainMenu.java:114 to 124), `Sidebar.addLine` and `addDetail` (core/hud/Sidebar.java:107 to 117), `ActionBar.flash` (core/hud/ActionBar.java:88), `AnomalyLoot.arrow` (world/tunnel/AnomalyLoot.java:118), `WorldEvents.arrive` and `currentActive` (world/boss/WorldEvents.java:253 and 88), `Minimap.buildPins` (minimap/Minimap.java:195), `Tips.want` (assistant/Tips.java:98), `Rest.awake` (assistant/Rest.java:59), `Sys.say` (core/text/Sys.java:18), the seen set in `AssistantData` (assistant/AssistantData.java:115).

## In flight at 20:50

- Tunnel run client test, third rerun, after fixing the last two places where the test used the run step as the copy number (`TunnelRunTest` lines 267 and 279). Log in `build\tunnelrun-client.log`.
- A Sonnet subagent is writing step 2 (E). It may not run Gradle until `build/agent-go.txt` exists, so it cannot change classes under a running client. Create that file once no client run is going.
- Two Sonnet subagents are writing the twelve structure specs: one has `fallen_ring_segment`, `closure_post`, `survey_station`, `last_position`, `inland_lighthouse` and `bridge_over_nothing` with odd footprints, the other has `standing_well`, `doubled_barn`, `stair_to_nowhere`, `containment_annex`, `rebuild_floor` and `worn_patch` with even ones. Each writes a contact sheet to `structures/renders/<id>/sheet.png` to be looked at before it counts as done.
- Still owed after these: the join of a hidden client to the dedicated server, the uniqueness test that hashes each spec's ops, placing the structures through `Copies`, `CopyWorlds`, `Anomalies` and `RoomFinder`, then steps G, C and A, with their rows in section 7 of `docs/LORE.md`.

## At 21:00

- Port verified, see above. `build/agent-go.txt` was created at 21:00, so the step 2 subagent may now compile and run the unit and server game tests. Its first-join guide already showed in the join test: three `[MFLUX] Step n of 3` lines in chat.
- Seen in the server log and not chased: `Skipping invalid attachments: Found unknown attachment type civilcraft:place`. No such attachment is registered in this tree or at HEAD, so it is old data in the playtest world.
- The other tool (OpenCode) has started nothing since 20:35.

## Step 2: make it obvious (E), checkpoint at 21:20

What changed:
- `core/guide/Guide.java` (new): a small record per player in the profile. Three seconds after a first join the hub opens, chat names the three first steps in the system voice and the three hub entries carry a "Start here" line and a glint until each is opened. It also keeps which hub entries a player has ever opened. About once a minute, for someone five minutes in and standing in the Capitol, it names one feature they never opened: M.I.C.A says it when she is awake and the system voice says it when she rests. Eight features, once each, ten minutes apart.
- `core/guide/Hints.java` (new): the sidebar line "Next: ...". First steps, then research that is ready, then an active world boss with its distance.
- `core/guide/Cues.java` (new): `Cues.nearby(level, at, radius, label, seconds)` gives everyone in range an action bar arrow with the distance and a boss bar, and lists itself as a minimap marker. A world boss that arrives calls it.
- `core/gui/MainMenu.java`: a decorator hook for entry icons and a listener for the entry a player opens. `minimap/Minimap.java`: marker sources. `world/boss/WorldEvents.java`: one call to `Cues.nearby`. `orders/Orders.java`, `research/Research.java`, `items/ItemCommands.java`: one line each so the command ticks its step.
- `core/config/Config.java`: `firstJoinGuide`, on by default, for an owner who wants the hub left shut.
- A second sidebar line shows `/cc` with a "New" mark that changes colour each second while a hub entry has news. The only news so far is research that is ready.

Fixed after review: none of it marked the profile as changed, so a welcome could repeat after a quick logout. The steps now have a short form for the sidebar. Client tests turn the automatic opening off (`TestClient.quiet`) because a hub that opens by itself swallows the next click of whatever test is running.

Tested:
- 22 server game tests pass, five of them in `GuideTest`: welcomed once, a step ticks when its entry is opened, the hint moves on, a reminder comes once, a cue is listed.
- Client: `UpdateTest` welcomes a new player and photographs the hub and the sidebar (`build/update-shots/0008` and `0009`). In the join test on the dedicated server the three step lines arrived in chat.

Not checked: a real world boss arriving with its cue and map pin, the reminders over real play time, and M.I.C.A's voice for them (she rests by default).

Notes for the owner:
- Players saved before this update have not been welcomed, so each gets the welcome once on their next join.
- The hub entry for work orders is still named "Daily Quests (/quests)". The lore calls them work orders. The menu step renames it.
- Structure events will call `Cues.nearby` when they exist. "A reward is waiting" is not a hint yet.

## Step 3: menus (G), in progress at 21:55

The owner saw the old hub in a test picture and said it does not look good. That was the hub before any redesign. The redesign is what follows.

How it works:
- `tools/gui.py` (new) draws everything and writes it under `assets/civilcraft/textures/gui/`: a panel for every menu size (`panel_1` to `panel_6` with tool bars at top and bottom, `plain_1` to `plain_6` all slots, `hub` for the whole window), 23 button icons with their models, a nine-slice tooltip frame (`sprites/tooltip/panel_*`) and a hover frame that replaces the vanilla slot highlight. One frame is drawn at every size, so panels scale.
- `core/gui/Panel.java` (new) puts a panel behind a window: the panel is one glyph of the `civilcraft:gui` font in the window title, moved left to cover the window. Glyphs are 176 wide and at most 222 tall, inside the 256 texel limit, with ascent 13.
- `core/gui/Icon.java`: `Icon.gui(name)` for art buttons, `Icon.blank()` for an empty slot that lets the panel show, a custom tooltip frame on every menu button. `filler()` and `spacer()` are now blank, so every menu that used the grey panes shows the panel.
- `core/gui/Menu.java`: every menu takes its panel from its row count, `button()` shows a pushed-in well for two ticks before it acts, `locked()` shows a padlock with the reason, Back and Close use the art.
- `core/gui/MainMenu.java`: the hub fills the whole window. Six rows (You, Work, Make, Shop, Site, More), each named on a tab engraved in the panel. Under them, where the pack normally shows: Last opened, Ready now (first steps and anything with news), Your file, then Search and Close. The work orders entry is now named "Work Orders (/orders)".

Still to do: look at it in the client, show the owner, then go through the menus that draw their own pane backgrounds (research, node screen, settings, war, caravan, slayer and the rest) and the titles that were written for a pale window.

## Notes for placing structures (step B)

From a read of the existing systems:
- Site picking: `EventSites.choose(level, random, band, high, minClaimDistance)` and `EventSites.ground(level, x, z)` (world/boss/EventSites.java:82 and 120), bands `RING_I` to `RING_IV`. It does not test the Capitol itself. `Anomalies.site` (world/tunnel/Anomalies.java:195) is the pattern for copies: reject unloaded chunks, within 64 of the Capitol, `Copies.inPlot`, `Protection.allowsSpawn` and `allowsExplosion` false, a player within 24.
- Free of settlements: `Settlements.at(level, pos) == null` and `EventSites.clearOfClaims`.
- Nothing in the mod saves a volume and puts it back, fills a chest with rolled loot or dresses an armour stand. Those have to be written.
- World state is kept with `JsonStore.open(file, type, fresh)` (core/data/JsonStore.java:44), as `Capitol` does.
- Rings: `Danger.ring(distance)` (mobs/Danger.java:52), from 400, 1500, 3000 and 6000 blocks.
- `CopyWorlds.open(copy)` has no hook for "a copy opened". `RoomFinder` has no caller today.
- Spec format: ops are `set`, `fill` and `hollow`. Extra keys the game must place: `loot`, `stands`, `spawns`.

## Step 5: structures (B), specs done at 22:20

Twelve specs in `structures/`, each passed through the tool and each looked at as a sheet of its four renders (`structures/renders/<id>/sheet.png`). All twelve have the verdict `pass` with no warning.

| Spec | Footprint | Height | Verdict | What I saw |
|---|---|---|---|---|
| fallen_ring_segment | 31x11 | 15 | pass | A curved copper arc on dirt mounds with one line of light along its edge and a torn end. Reads well |
| closure_post | 23x19 | 11 | pass | A tarp shelter, crates and a mast. Low and sparse. The weakest of the twelve |
| survey_station | 17x13 | 12 | pass | A hut, a stone pad and a birch mast with pegs. Fair |
| last_position | 29x21 | 9 | pass | An earth rampart with a sandbag parapet, a roofed dugout and a lookout. Fair to good |
| inland_lighthouse | 21x15 | 28 | pass | Banded tower, lit lamp room, a jetty stub and a rowboat on dry ground. The best of the twelve |
| bridge_over_nothing | 41x11 | 10 | pass | Three arches with ramps and a second arcade a block off. Good, the doubling is subtle |
| standing_well | 12x12 | 21 | pass | A well-head with its roof at the bottom and the shaft climbing out of it to water at the top. Good |
| doubled_barn | 16x20 | 14 | pass | A gabled barn with a second ridge and gable cut through it. Good from the front, less from above |
| stair_to_nowhere | 20x14 | 21 | pass | A brick wall with windows and a stair to a doorway into air. Good |
| containment_annex | 20x18 | 11 | pass | A pale vault with a parapet, a skylight and a broken corner. Good |
| rebuild_floor | 28x20 | 10 | pass | A stone floor with six coils and grey casts. Fair until the armour stands are in |
| worn_patch | 24x24 | 8 | pass | A dark glassy ring with shards. Fair, very dark |

Tool changes made on the way, all in `tools/structure-mcp`:
- The 3D view plotted height as depth, so every structure lay on its side. Fixed.
- Renders now use the average colour of each block's vanilla texture (`extract_colours.py`, `block_colours.json`). Before, most blocks had a colour made from a hash of their name.
- The five-material limit counted every block id, which ruled out stairs, slabs and variants and made every build blocky. It now counts materials: a block, the shapes cut from it and its close variants are one. At most 16 block ids.
- A palette entry may carry a block state. A block with something above it counts as hanging from it.
- New check `blocks`: a spec may only name blocks that exist in this version of the game (`block_ids.json`). It caught `chain`, which 26.4 calls `iron_chain`, in two specs.
- `sheets.py` renders every spec and lays the four views on one page.

Not done yet: the three boss arenas, placing the structures in the world (a subagent is writing `com.civilcraft.world.structure`), the uniqueness test and a look at each one in the game.

## In flight at 22:45

- Menu sweep (subagent): every menu that still draws vanilla panes or vanilla arrow and barrier buttons moves onto the new panel, long titles are shortened, "Daily Quests" becomes "Work Orders" in what players read. Not yet looked at in the client.
- Structure placement (subagent): `com.civilcraft.world.structure`, with the uniqueness unit test and the `cca site` admin commands.
- Three boss arenas (subagent): `levelling_ground`, `dry_harbour`, `sundial_court`, to the phases in `docs/boss-designs.md`.
- Designs written and waiting for a build slot: `docs/boss-designs.md` (three bosses, phases, zones, loot) and `docs/content-designs.md` (48 items in three families, eight mobs, and the rows for section 7 of the lore).
- Waiting on the owner: a verdict on the new hub (`build/update-shots/0007` and `0008`), whether name plates of custom mobs should be hidden behind walls, and the run stops (25, 50, 75, 100 in code against 31, 62, 93, 124 in the lore).
- One more open question: placed sites are permanent and capped (48 in the first copy, 4 a copy). `structureRecycle` puts the oldest looted one back when the cap is reached, and is off, because a place that vanishes says something about the world the lore does not say.

## The PC crashed at about 22:30

A hidden client test was running (placing three structures and photographing every menu) with two subagents working beside it. All three were lost. The times written above after 21:00 were guesses and run about half an hour fast.

Checked after the restart: no file touched today is empty or zero-filled, all thirteen files in `structures/` parse and the project compiles.

What the crash cost:
- The survey kit and mobs subagent had only been reading. Nothing of it is in the tree.
- The arena subagent had written `structures/levelling_ground.json` and nothing else. That spec has not been looked at.
- The client run did not finish, so the menu sweep and the structure placement still have not been seen in the game.

Rule from here on: a game client runs alone. No subagent, build or render runs beside it.

## After the restart: checkpoints at 23:05

Step 3, menus (G). Checked in the client, alone: `MenusTest` opened every required menu and `UpdateTest` photographed the hub, research, skills, shop and settings. Pictures in `build/update-shots`. Research now shows padlocks for locked nodes and keeps its link panes. Crafting, Bank and the rest sit on the panel with the art buttons. The sweep changed 30 menu classes and shortened eight titles. Not checked by eye: the ender chest pages, the trade screen with two players, the bazaar and stock charts, the wardrobe and the relic bag.

Step 5, structures (B). `com.civilcraft.world.structure` places a spec with any of four rotations, fills containers from `SiteLoot`, stands armour stands that cannot be stripped, keeps what was there so a site can be put back, and stores every site in `structure_sites.json`. A scheduler tries one new site per world every 25 minutes within 96 to 144 blocks of a player, under a cap. `cca site place <spec> [0-3]`, `cca site list`, `cca site remove` for admins. Tests: `SpecsAreDistinctTest` (no two specs share ops and palette, a footprint or a set of palette blocks) and three server game tests. Checked in the client: the lighthouse, the barn and the ring segment were placed by the command in a real world and stand as drawn (`0010` to `0012` in `build/update-shots`). The pictures have the HUD over them and need retaking with it hidden.
Not checked: the scheduler finding a site by itself, the cue and map pin of a site, recycling, a site of more than 4000 blocks placed over several ticks.
No coins in the chests yet: there is no coin item and no fitting reason code.

Step 4, items and mobs (C), first part. `items/content/SurveyGear.java` and `items/ability/survey/Survey.java`: the survey kit, 13 items with the Chainman set. `world/miscopy/Miscopies.java`: all eight mobs, turning up in place of a wild hostile mob at a chance of 6% shared between the kinds that fit the spot (`miscopyMobChance`). `world/structure/Guards.java`: guards at six of the structures, once. `world/boss/Calls.java`: lets an item call a boss. Four rows added to section 7 of `docs/LORE.md`. Tests: 1,557 unit tests and 28 server game tests pass, three of them new in `MiscopiesTest`.
Not checked: any of it in the client. The art came from the generators and nobody has looked at it.

Running now: the tide kit and sun kit (one subagent, Java) and the three arenas (one subagent, specs only). No game client until both are done.

## Checkpoint at 23:35

Step 4, items and mobs (C), second part. `items/content/TideGear.java` with `items/ability/tide/Tide.java` and `items/content/SunGear.java` with `items/ability/sun/Sun.java`: 27 more items, so 40 with the survey kit, plus the three calling items and the bell make the 48 of `docs/content-designs.md`. Three armour sets (Chainman, Slackwater, Gnomon). Every drop the eight mobs name now exists. Tests: 1,557 unit tests and 28 server game tests pass.
Not checked: anything in the client. The Sun Compass points at sites and the live boss and not at thin spots. The Pump and the Compass are filed as staffs with no damage because there is no tool kind for them.

Step 5, the three arenas. All pass the tool with no warning, and I looked at each sheet.

| Spec | Footprint | Height | Verdict | What I saw |
|---|---|---|---|---|
| levelling_ground | 41x41 | 14 | pass | Twenty-five turf plots in a stone grid, lit pegs at the crossings, a plinth in the middle and a broken bank with four gaps. Reads as a survey grid |
| dry_harbour | 45x37 | 14 | pass | A walled stone basin standing proud of the ground, three terraces down to a sand floor with boat hulls, bollards on each terrace, ramps up through two gaps. Reads well. The terraces are close in colour |
| sundial_court | 43x43 | 16 | pass | A round dial in pale stone with copper hour lines, twelve hour stones and a copper blade in the middle. The best of the three |

Fifteen specs in all. Running now: the Benchmark, with the shared arena base and the `/bosses` menu.

## Checkpoint at 23:45: the Benchmark (A, first of three)

What changed:
- `world/boss/ArenaFight.java` (new): a world boss fought on its own ground. It places the arena spec where the fight is, lifts anyone caught in a block, gives the spec's anchors and zones in world coordinates and puts the ground back 30 seconds after the fight ends. The saved ground is kept in `structure_sites.json`, and an arena left by a run that ended badly is put back when the server starts.
- `world/boss/Benchmark.java` (new): 150,000 health, a pillar that does not walk. Full damage only from a plot at the datum height, a quarter from anywhere else. Moves: Level, Re-survey, Chain and Levellers. A quarter of the grid is condemned at 75%, 50% and 25%. Bar, cues, the "LEVEL" title and the ripple back to level on death are as `docs/boss-designs.md` says.
- `world/boss/BossHub.java` (new): `/bosses`, in the hub's Site row, one entry for each of the bosses.
- `world/structure/Arenas.java` (new), `Placer.checkArena`, `StructureSpec.anchors` and `zone`.
- `world/boss/WorldBosses.java`, `WorldBossFight.java`, `WorldEvents.java`: the new boss is in the rotation and fights start through `launch()`, which can refuse with a reason. The Bench Stone calls it.
- Loot table `benchmark`: Datum Pin 3, 2, 1 by tier, coins 40,000, 25,000, 10,000, Theodolite 6%, Gunter's Chain 4%, Chainman Cap 5%.

Tested: 1,560 unit tests and 32 server game tests pass, four of them in `BenchmarkTest` (the arena goes down, a plot rises, sinks and returns, a hit from the datum does four times one from elsewhere, the ground is as it was afterwards). In the client: `cca event boss benchmark` raised the Levelling Ground and the pillar in a real world (`build/update-shots/0013_update-boss-benchmark.png`).

Not checked: a whole fight with a player in it, the phases in the client, the sounds, the Bench Stone, the rewards being paid.

Known limit: a scheduled fight is skipped, with a line to everyone, when the ground at the chosen spot is more than 5 blocks off flat or is protected. The site picker does not look for flat ground yet.

Also retaken in the client with the HUD hidden: the lighthouse, the barn and the ring segment (`0010` to `0012`).

Running now: Highwater and the Second Sun, one subagent, with nothing beside it.

## Final checkpoint at 00:00

Highwater and the Second Sun are built (`world/boss/Highwater.java`, `SecondSun.java`, with `HighwaterTest` and `SecondSunTest`). The three boss test classes had been fighting on the same patch of far-off test ground, which made the server game tests fail one run in three. Each class now has its own ground and all 38 pass three runs in a row. 1,560 unit tests pass.

In the client, alone: `cca event boss` raised each of the three on its arena in a real world (`build/update-shots/0014`, `0016` and `0018`). Highwater's basin holds its water inside the wall. The Second Sun flies over the dial and the shadow wedge is drawn on the far side.

The last join test went wrong: a live server was already running on `run/server` with two people on it, and the test client joined it for about 70 seconds. The second server start was refused by the world lock. Nothing was built or run after that. See section 8 of `docs/immense-update-report.md`, which is the final report.
