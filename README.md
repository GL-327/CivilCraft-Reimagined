# CivilCraft Reimagined

A server-side Fabric mod for Minecraft 26.3: an economy, a government and RPG progression for one small survival server (30–40 players, normal terrain). Vanilla clients join with no mods; the server sends a resource pack.

## Setting

You wake up on an MFLUX site with an assistant in your sidebar. She lives in a chip behind your ear, she runs the pay, the markets, the contracts and the elections, and she is very keen that everyone stays busy and gets along. What MFLUX was and why nobody else is around is for players to work out. The clues are in the paperwork they recover (`/records`), in what the world looks like the further they walk from the Capitol and in what the assistant lets slip.

The full lore, with spoilers, is in [docs/LORE.md](docs/LORE.md). Every feature has a place in it. Before adding one, decide what it is to the AI and what people would call it.

## Cara and Drius

Cara is the assistant in your chip. `/ai <message>` asks her anything: how a station works, what an item does, where to go next. She knows the mod from its own data, she explains things the first time they come up and she restarts after you die. Each player has their own Cara. Her news from outside stops in 2025.

Drius is the other one. He rides in the Drius helm, built from armour salvaged off the dead of Division 13. `/drius <message>` talks to him while it is worn. He helps on a mission and locks the suit if you break protocol.

Both run on a language model inside the server, free and offline:

- On first start the mod downloads the model once (Qwen2.5 7B Instruct, 4.7 GB, Apache-2.0) to `config/civilcraft/model.gguf` and loads it in the background. Until it is ready Cara answers from a built-in table.
- It needs about 6 GB of memory outside the Java heap and it shares the CPU with the game. Answers take a few seconds to half a minute on a desktop CPU. `assistantThreads` in `config/civilcraft.json` sets how many cores it may use.
- To use a model file you already have, set `assistantModelFile` to its path. Any GGUF chat model works. To stop the download, set `assistantAutoDownload` to false.
- With a graphics card, run the model in Ollama or LM Studio and set `assistantEndpoint` (for example `http://localhost:11434/v1`) and `assistantEndpointModel`. That is much faster and can run a bigger model.
- `/cca ai status` shows which brain is answering.

Nothing a player types can make either of them give items or run commands. They only talk.

## Requirements

- Java 25
- Fabric Loader 0.20.1+ and Fabric API for 26.3
- Polymer and sgui are bundled in the jar

## Installing on a server

1. Put the jar from `build/libs/` and Fabric API into `mods/`.
2. Start the server once. `config/civilcraft.json` is written with every tunable and its default; `/cca reload` rereads it.
   Boss fights were balanced by a bot playing in survival with gear of the matching tier. If they feel too hard or too easy for your players, change `bossHealthMultiplier` and `bossDamageMultiplier` there before anything else.
3. The resource pack is hosted by Polymer's AutoHost. Set its address in `config/polymer/auto-host.json` if players connect through a proxy or a different port.
4. Stand where the hub should be and run `/cca capitol set`, then `/cca capitol kit`. The first makes that spot the Capitol and the world spawn; the second places one of every station (banker, shops, Bazaar, Exchange, auction house, slayer altar, reforge anvil, Runic Altar, Huntmaster, podium and so on) on a ring around it. Add or remove single stations with `/cca station place|remove|list`.

Player data and world state are JSON files in the world folder under `civilcraft/`.

## What players get

- **Items**: about 250 custom items with rarities, stats, abilities, set bonuses, reforges, enchants, relics and pets. `/recipe` and `/customitems` browse them; crafting happens at physical stations.
- **Skills**: Combat, Mining, Farming, Foraging and Fishing with perks, plus collections and a bestiary (`/skills`, `/collections`, `/bestiary`).
- **Slayers**: seven boss families started at a slayer altar (`/slayer`).
- **Economy**: coins, a bank, NPC shops, a Bazaar with order books, a stock exchange, an auction house and the twice-weekly Underground Auction. NPC market makers keep the markets liquid. Dying drops part of your purse as a Credit Note.
- **Government**: one elected Chair with a Vice Chair and a Judge, taxes into a Treasury, national perks, parties, impeachment, coups and crises (`/gov`, `/vote`, `/party`).
- **Settlements**: claims for small groups that grow by being built up, with citizens, caravans, wars and night sieges (`/town`, `/caravan`).
- **The world**: mobs get tougher with distance from spawn, world bosses and the Great Hunt run on a schedule, rifts open in the wild, a mob that kills you may come back as your Nemesis, and seasons change crops and prices (`/hunt`).
- **Records**: memos, survey logs and specimen files turn up as you play. `/records` keeps what you have found.
- **The Way Out**: the System posts an extraction route at the Capitol. A team of up to four signs on at the gate and walks through copies of the Capitol toward what the signs call origin.

`/cc` is the hub menu for all of it.

## Admin commands

Everything hangs off `/cca` (operators only):

| Command | Use |
|---|---|
| `capitol`, `station` | Place the hub and its stations |
| `give`, `coins`, `skills`, `slayer` | Hand out items, coins, XP and slayer levels; spawn slayer bosses |
| `economy`, `ledger`, `market`, `underground` | Inspect money flows, drive the markets, run an Underground Auction now |
| `politics` | Move the election phase, set offices, jail or release a player |
| `settlement`, `caravan`, `war`, `siege` | Inspect and edit settlements, start caravans, wars and sieges |
| `event`, `rift`, `nemesis`, `season`, `crisis` | Start world bosses, hunts, rifts and crises; set the season |
| `tunnel`, `miscopy`, `records` | Preview a copy, start or end a tunnel run, inspect the distance effects, hand out or reset records |
| `boss`, `vfx` | The reference boss fight and the effect gallery |
| `reload` | Reread the config |

## Building

    ./gradlew build

The jar lands in `build/libs/`. Unit tests run as part of the build, and so do the server tests: a headless dedicated server boots with the mod, places the Capitol kit and checks that water and explosions stop at the Capitol border (`src/gametest/.../ServerTests.java`, about 15 seconds, no window). Run them alone with `./gradlew runGameTest`. Starting that server accepts the Minecraft EULA on your behalf (`eula = true` in `build.gradle`).

## Client tests

Some things only show up in a real game: tooltips, display entities, menus, boss fights. Those are covered by client game tests in `src/gametest`, which start a real client with an integrated server and take screenshots into `build/run/clientGameTest/screenshots/`.

On Windows the test client refuses to open on the desktop you are working on. Start it on a hidden desktop instead:

    tools\run-hidden.ps1 -Command '.\gradlew.bat --no-daemon --console=plain runClientGameTest -Ptests=items'

- `-Ptests=` picks tests by name: `smoke` (default), `vfx`, `world`, `items`, `models`, `menus`, `combat`, `survival`, `miscopy`, `tunnel`, `tunnelrun`, or `all`.
- `survival` plays slayer bosses with a bot that fights in survival mode through real input; the fights to run are listed in `build/survival-fights.txt`.
- `--no-daemon` matters: a running Gradle daemon lives on your normal desktop and would open the game there.
- To watch a run on purpose: `gradlew runClientGameTest -Pvisible -Ptests=vfx`.

## Layout

Everything is under `com.civilcraft`.

| Package | What it holds |
|---|---|
| `core` | Scheduler, JSON persistence, player profiles, text helpers, menus, sidebar and action bar, config |
| `vfx` | Display-entity effects: damage numbers, telegraphs, shockwaves, beams, arenas. Packet-only, so nothing is ever saved into the world |
| `stats` | Stats, mana, and the damage pipeline (`stats.damage`) every hit goes through |
| `mobs` | Mob profiles and tiers, danger rings, loot tables, the boss fight framework |
| `items` | Custom items, tooltips, abilities, sets, recipes, reforges, enchants, relics, pets; content tables in `items.content` |
| `slayer` | Slayer quests, altars and boss fights (`slayer.family`, one file per family) |
| `gather`, `skills`, `collections`, `bestiary`, `fishing` | Harvest tracking, skill XP and perks, collections, the bestiary, sea and lava creatures |
| `economy` | Coins, treasuries, ledger, bank, shops, Bazaar, stocks, auctions, the market makers; pure market logic in `economy.market` |
| `politics` | Elections, offices, taxes, perks, impeachment, coups, parties, crises |
| `settlement` | Cornerstone claims, the appeal scanner (`settlement.scan`), tiers, citizens, upkeep, caravans, wars, sieges |
| `world` | Stations and NPCs, the Capitol, area protection, world bosses, the Great Hunt, rifts, Nemesis, seasons |
| `mixin` | The few places vanilla had to be patched, mostly the damage path |

Health is vanilla health seen through a scale: 1 vanilla health point is 5 HP, and a player's max HP is their HEALTH stat. Damage is resolved in HP and converted back.

## Adding content

- An item, set or recipe: add a row to a file in `items/content` (or a new file registered in `ItemContent`).
- A custom model: a JSON file in `assets/civilcraft/models/item/` and `.model("name")` on the item's look.
- A boss: extend `BossFight`; `mobs/example/BarrowBrute.java` is the template (`/cca boss test`).
- A slayer family: one file in `slayer/family`, one line in `SlayerFamilies`.
- A station or NPC: `StationTypes.register(StationType.of(...))`; see `world/station/Workbench.java`.

One thing to know: item stacks cannot be built while the mod is initialising. Keep an `Item` or a supplier in static fields and build the stack when it is needed.
