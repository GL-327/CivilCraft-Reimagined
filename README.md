# CivilCraft Reimagined

A server-side Fabric mod for Minecraft 26.3: an economy, a government and RPG progression for one small survival server (30–40 players, normal terrain). Vanilla clients join with no mods; the server sends a resource pack.

Work in progress. See "Status" at the bottom for what is in and what is not.

## Requirements

- Java 25
- Fabric Loader 0.20.1+ and Fabric API for 26.3
- Polymer and sgui are bundled in the jar

## Building

    ./gradlew build

The jar lands in `build/libs/`. Unit tests run as part of the build.

## Client tests

Some things only show up in a real game: tooltips, display entities, menus, boss fights. Those are covered by client game tests in `src/gametest`, which start a real client with an integrated server and take screenshots into `build/run/clientGameTest/screenshots/`.

On Windows the test client refuses to open on the desktop you are working on. Start it on a hidden desktop instead:

    tools\run-hidden.ps1 -Command '.\gradlew.bat --no-daemon --console=plain runClientGameTest -Ptests=items'

- `-Ptests=` picks tests by name: `smoke` (default), `vfx`, `world`, `items`, `combat`, or `all`.
- `--no-daemon` matters: a running Gradle daemon lives on your normal desktop and would open the game there.
- To watch a run on purpose: `gradlew runClientGameTest -Pvisible -Ptests=vfx`.

## Layout

Everything is under `com.civilcraft`.

| Package | What it holds |
|---|---|
| `core` | Scheduler, JSON persistence, player profiles, text helpers, menus, sidebar and action bar, config |
| `vfx` | Display-entity effects: damage numbers, telegraphs, shockwaves, beams, arenas. Packet-only, so nothing is ever saved into the world |
| `stats` | Stats, mana, and the damage pipeline (`stats.damage`) every hit goes through |
| `mobs` | Mob profiles and tiers, loot tables, the boss fight framework |
| `items` | Custom items, tooltips, abilities, armor sets, recipes, the crafting grid; content tables in `items.content` |
| `slayer` | Slayer quests, altars and boss fights (`slayer.family`, one file per family) |
| `economy` | Coins, treasuries, ledger; pure market logic in `economy.market` |
| `politics` | Elections, offices, taxes, perks, impeachment, coups, parties |
| `settlement` | Cornerstone claims, the appeal scanner (`settlement.scan`), tiers, citizens, upkeep |
| `world` | Physical stations and NPCs, the Capitol hub, area protection |
| `mixin` | The few places vanilla had to be patched, mostly the damage path |

Health is vanilla health seen through a scale: 1 vanilla health point is 5 HP, and a player's max HP is their HEALTH stat. Damage is resolved in HP and converted back.

## Adding content

- An item, set or recipe: add a row to a file in `items/content` (or a new file registered in `ItemContent`). `Weapons.java` and `Broodsilk.java` show every feature.
- A boss: extend `BossFight`; `mobs/example/BarrowBrute.java` is the template (`/cca boss test`).
- A slayer family: one file in `slayer/family`, one line in `SlayerFamilies`.
- A station or NPC: `StationTypes.register(StationType.of(...))`; see `world/station/Workbench.java`.

Admin and debug commands all hang off `/cca`.

## Status

In and tested in a real client: core, effects, stations and the Capitol, items and crafting, the damage pipeline.

In, with unit tests only so far: coins and ledger, market logic, materials, government, slayers (zombie and spider), settlements.

Not built yet: bank and shops, Bazaar and stocks, auctions, skills and collections, the full gear list, reforges, enchants, relics, pets, the remaining slayer families, world bosses, incursions, caravans and wars.
