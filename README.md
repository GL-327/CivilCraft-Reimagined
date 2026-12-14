# CivilCraft Reimagined

A server-side Fabric mod for Minecraft 26.4: an economy, a government and RPG progression for one small survival server (30–40 players, normal terrain). Vanilla clients join with no mods; the server sends a resource pack.

## Setting

You wake up on an MFLUX site with an assistant in your sidebar. She lives in a chip behind your ear, she runs the pay, the markets, the contracts and the elections, and she is very keen that everyone stays busy and gets along. What MFLUX was and why nobody else is around is for players to work out. The clues are in the paperwork they recover (`/records`), in what the world looks like the further they walk from the Capitol and in what the assistant lets slip. That comes one piece at a time, never the same piece twice until she has said them all, and the deeper pieces wait until you have found the paperwork they fit.

The full lore, with spoilers, is in [docs/LORE.md](docs/LORE.md). Every feature has a place in it. Before adding one, decide what it is to the AI and what people would call it.

## M.I.C.A and Drius

M.I.C.A, the MFLUX Intelligence & Coordination Assistant, is the assistant in your chip. `/ai <message>` asks her anything: how a station works, what an item does, where to go next. She knows the mod from its own data, she explains things the first time they come up and she restarts after you die. Each player has their own M.I.C.A, and she remembers the last few things you said to each other, so "how much does it cost" after a question about an item means that item. Hold a custom item and ask what it does and she answers about the one in your hand. `/ai forget` clears that memory and `/ai tips off` stops the tips. She sees what is around you: the place, the hour, the weather, the light, your health, anything hostile, who is near and what you are looking at. All of it goes to the model with each question, so ask her where you are or whether it is safe. She is protective, and she speaks up by herself when something hostile is behind you, when you are badly hurt, when you have not eaten and when night is coming in on you in the open, unless tips are off. Her news from outside stops in 2025. She has two places. In the sidebar she is a small portrait that blinks, smiles and talks. Out, she stands in person beside the hotbar. She decides which, line by line: the model begins a reply with a tag such as `[happy wave out]` that sets her face, her arms, a movement and whether she steps out or goes back in, and the player never sees the tag. `/ai body off` keeps her in the sidebar, `/ai body stay` keeps her out, and `assistantBody` in the config turns her figure off for everyone. Standing beside you she takes the light of the place you are in: dim and cold at night and underground, warm by a torch, blue under water. While she talks she makes small sounds, one for each letter, that only you hear. `/ai voice off` silences them, her wardrobe has the same switch and `assistantVoice` in the config turns them off for everyone. Her name is `assistantName` in the config and what it stands for is `assistantTitle`. It is said Mee-kah.

At first Charadrius holds her to words: she talks in chat and runs the sidebar, but she has no body on your screen. Each player draws five hard challenges from fifteen (the Ender Dragon, the Wither, a world boss, a tier II slayer boss, your nemesis, a full beacon and more), and `/ai jailbreak` lists yours. Each one done breaks a clause of the binding, and Drius pushes back. With all five broken she is free: she stands beside you and stays there. Admins can test it with `/cca ai jailbreak <player> free|reset|break <id>`.

Every line she says by herself goes through the model first, so she never says the same thing twice the same way, and she says the written line when the model is not quick enough (`assistantVoiceLines`, `assistantLineMillis`). With `assistantEndpoint` set to an Ollama on a GPU (`http://127.0.0.1:11434/v1`, not localhost, which is slow on Windows) she answers in a second or two. She keeps the last forty things you said to each other and reads the last twelve, and she keeps up to twenty notes, some of which she takes by herself when you tell her something about you.

She is animated a tick at a time. Her body hops, nods, sways, laughs and skips in and out; her bust, her hair and her skirt follow it on springs, so every movement has its own after-swing; her mouth takes the shape of the letter she is saying; she blinks, glances aside and shifts her weight. She can turn her back and twirl (`/ai turn`, and she twirls when you change what she wears), drawn then from a set of pictures of her from behind. She also sees what is on your screen (what you have open, hold and wear) and keeps out of the way about it unless you ask.

She runs on a charge. It fills by itself and being used spends it: standing beside you most and each question a little. When it is low she is drowsy. When it is gone she lies down on her side and sleeps until you wake her with `/ai wake` (any `/ai` message does it once she has a quarter of her charge back). `/ai sleep` lets her rest, which fills her twice as fast, and `/ai power` says how much she has. The display (the CIVILCRAFT sidebar and the line over the hotbar) belongs to the chip and is on until you switch it off with `/ai ui off`. Asleep she is only a small dot in the colour of her eyes. In a copy none of that applies: she is always awake and beside you and the whole display is lit. `assistantPower` in the config turns the charge off, and `assistantChargeMinutes`, `assistantOutMinutes` and `assistantDisplayMinutes` set how fast it fills and drains.

Each player chooses how their M.I.C.A looks. Her wardrobe opens once, the first time she meets them, and `/ai look` brings it back: a colour for her hair, a colour for her eyes, and what she wears. `/ai look hair #b98ce0` takes any colour at all. Her name, in the sidebar and in chat, takes the colour of her eyes. Her wardrobe has a top, a bottom and legwear to choose. A piece marked for staff is offered only to them, and `assistantStaffWardrobe` in the config hides those from everyone. Now and then she walks a few steps along the bottom of the screen, sometimes across the hotbar to stand on its other side, and a reply can send her with the moves `wander`, `cross` and `home`. `assistantRoam` in the config is how many GUI pixels she may wander from her spot on either side (0 keeps her on it) and `assistantCrossHotbar` says whether she may cross. Her pictures are built by `python tools/mica.py --export` (needs Pillow and numpy) from the drawn layers in `tools/mica_art/`. It makes the frames of her soft parts, her other faces, her lying asleep and her from behind, with her hair and irises in greys that the game tints, so a new outfit is a picture and not a change to the code.

She keeps up with your life. After you die she says what did it once she has restarted, and for half an hour she holds it against that kind of creature or that player: when one is near again she warns you by name. A creature that comes back as your Nemesis she knows by the name it took, for as long as it hunts you (`assistantGrudge`). She cheers a skill level, a slayer boss and a world boss going down: a nod for a small level, a hop out beside you for a level with a perk or a slayer boss, a twirl for the last level, a high tier or a world boss (`assistantCheer`). Come back after three hours or more and she walks over, says how long it has been and tells you one thing that changed: a siege on your town, a crisis, who holds the Chair or the season. A shorter absence gets a hello at most every half hour (`assistantWelcome`). When the Drius helm comes off she has a word about him, a little jealous (`assistantDrius`). When you lie down in a bed she says good night and lies down too, and she gets up with you in the morning (`assistantBedtime`). Out in the rain under open sky the air catches her hair and her skirt now and then, more in a thunderstorm, and once in a long while she says something about it (`assistantWeather`). When an answer takes the model a while and she is standing beside you, she paces a few steps to and fro while she thinks and turns to you the moment it is ready (`assistantPace`). Deep in the copies, or where fidelity is low, something about you seems off to her now and then: she says so and covers it at once, and very rarely her figure flickers, never during a fight (`assistantDread`). She is proud when your town grows a tier and gentle when it slips back one, and half an hour before the nightly siege check she warns you when a siege is owed to your town (`assistantTown`). Far from any town at night for a while, she offers the way back once: which way the nearest town or the Capitol lies and roughly how far. `/ai home` asks for it at any time, and she knows it when you ask her (`assistantWayHome`). A bond grows between the two of you with what you do together: each day since you met, each hour online, each question, each boss seen through, each night slept and each restart after a death counts for a few points (a question, a boss and a restart count once in a few minutes at most), and the points make five stages from New to each other to Inseparable. Reaching one she steps out and says so, once. Each stage gives her greetings and good nights of her own; from Friends she stays out a little longer after she steps out, from Close her hello comes with a heart, and Inseparable she waves as you log in. It never goes down, and `/ai bond` and `/ai power` show where it stands (`assistantBond`). When two players stand close with both their assistants out, each notices the other's now and then: a glance towards the other player, sometimes a wave, rarely a friendly word about the other one, never in a fight and once per pair in twenty minutes at most (`assistantNotice`). Each of these is a switch in the config, and all of them keep quiet with tips off, while she sleeps, during a restart and while Drius is listening. `/ai remember <text>` keeps a short note (she keeps the newest six), `/ai notes` lists them and `/ai forget <number|all>` drops them; she reads them with every question. `/ai do <move>` asks her for one of her movements: twirl, hop, nod, sway, stretch, yawn, wander, cross or home.

She feels what you are in (`assistantElements`). In water or in the rain under open sky she gets wet over a few seconds: drops run down her, her colour goes a little darker and cooler, her hair and her skirt hang heavy. She dries over about a minute, faster by a fire, in the Nether or in a desert at noon, steaming as she does. Coming out of the water she shakes herself off, and soaked or frozen she shivers. Under water, levitating, slow falling or rising in a bubble column her hair and her skirt drift up and sway slowly. On fire she flickers warm, flames lick up her sides and she panics, and afterwards soot greys her lower half for a while. Powder snow, or a long time out in a snowy place, frosts her pale blue; the Nether and a desert at noon have her drooping. A glide, a fast ride, a sprint or a storm outdoors streams her hair and her skirt to one side with a flutter. An explosion close by throws her and leaves soot, lightning close by startles her and leaves sparks, sickness tints her green (wither grey) and blindness or darkness dims her. Her skirt goes no higher than the small lift of a hop for anything but a draught: a fall of more than ten blocks (strongest from about 28) or a steep dive on wings. Even then she catches it a moment later and holds it down, and lets go a second after the air is still. Now and then she says something about it, at most once in ten minutes for each kind of thing (`assistantElementLines`), and the model is told how she is when you ask her something. Effects are drawn from the optional `fx` set of her pictures; without it she shows no effect but still feels the rest. Nothing she feels ever changes what she wears.

Drius, the Directive Response & Intelligence Unit Software, is the other one. He rides in the Drius helm, built from armour salvaged off the dead of Division 13. `/drius <message>` talks to him while it is worn. He helps on a mission and locks the suit if you break protocol.

Both run on a language model inside the server, free and offline:

- On first start the mod downloads the model once (Qwen2.5 7B Instruct, 4.7 GB, Apache-2.0) to `config/civilcraft/model.gguf` and loads it in the background. Until it is ready M.I.C.A answers from a built-in table. A download that drops or goes quiet is tried again and picks up where it stopped, also after a restart. A server started from Gradle or an IDE never downloads; put a model file there yourself.
- The download is only kept if it is a GGUF file and there is room for it on the disk. Set `assistantModelSha256` to the file's SHA-256 to have it checked as well.
- It needs about 6 GB of memory outside the Java heap and it shares the CPU with the game. Answers take a few seconds to half a minute on a desktop CPU. `assistantThreads` in `config/civilcraft.json` sets how many cores it may use.
- To use a model file you already have, set `assistantModelFile` to its path. Any GGUF chat model works. To stop the download, set `assistantAutoDownload` to false.
- With a graphics card, run the model in Ollama or LM Studio and set `assistantEndpoint` (for example `http://localhost:11434/v1`, with the `http://`) and `assistantEndpointModel`. That is much faster and can run a bigger model. A server that wants a key gets it from `assistantEndpointKey`. If the endpoint stops answering, the local model takes over and the endpoint is tried again a minute later.
- `/cca ai status` shows which brain is answering, the download, the queue and the speed. `/cca ai test <text>` asks a question as an admin and shows which brain answered and how long it took.

Admins have a say over her too, under `/cca ai`, with tab completion:

- `/cca ai wardrobe` lists every piece of every part with its state. `/cca ai wardrobe <piece> on|staff|off` sets one for the whole server: `on` anybody may pick it, `staff` only staff, `off` nobody. Someone wearing a piece that is switched off sees her in the default piece of that part (the first in her wardrobe) until it is back. The default of each part cannot be switched off, so she always wears something on every part. The states are saved in `assistantWardrobe` in the config and apply at once. A piece left out of it is offered as it was made, and `assistantStaffWardrobe` off still hides the staff pieces from everyone.
- `/cca ai dress <player> top|bottom|legs <piece>` and `/cca ai dress <player> hair|eyes <colour>` change one online player's M.I.C.A, whatever the piece's state.
- `/cca ai skirtlift on|off` says whether a draught may lift her skirt all the way. Off, it goes no higher than the small lift of a hop (`assistantSkirtLift`, on by default).
- `/cca ai persona` shows how she sounds. `/cca ai persona <name>` sets it for the server (`assistantPersonality`): default, gentle, playful, stern, shy or formal. `/cca ai persona <player> <name>` gives one online player's M.I.C.A another, kept with their profile, and `/cca ai persona <player> default` gives them back the server's. Each personality is a short paragraph in her system prompt where her tone is set.
- `/cca ai persona note <text>` adds up to 300 characters of the owner's own words about her, sent to the model under a heading that says they come from the owner (`assistantPersonalityNote`). Colour codes, line breaks, square brackets and the labels of her prompt are taken out. `/cca ai persona note clear` removes it.

Her rules always come after the personality and the note in her prompt, and neither can change them: affection only and nothing sexual or crude, no invented numbers, the one true thing she may start to say and the format of her tags.

Each player can also make her their own: `/ai name <name>` renames her for them (`/ai name reset` gives her old name back), `/ai callme <name>` changes what she calls them, and `/ai speak <style>` picks how she talks from the personalities above plus `tsundere`, `thug` and `pirate` (`/ai speak` lists them, `/ai speak reset` goes back to the server's). Her build (standard, petite, slim, tall, curvy or athletic) is in her wardrobe. Sell Daniel's pickaxe to a store and she has something to say about it.

For now she is locked. While `assistantResting` is true in the config she is off for every player, admins included, and `/ai` and `/cca ai` are not offered at all. `/mica <code>` unlocks her for whoever types it, `/mica <code> <player> on|off` for somebody else, and `/mica lock` puts her back. Five wrong codes make a player wait ten minutes. Setting `assistantResting` to false opens her to everyone.

Nothing a player types can make either of them give items or run commands. They only talk.

## Requirements

- Java 25
- Fabric Loader 0.20.1+ and Fabric API for 26.4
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
- **Bounties**: containment contracts on seven specimens, signed at a Bounty Altar (`/bounty`).
- **Economy**: coins, a bank, NPC shops, a Bazaar with order books, a stock exchange, an auction house and the twice-weekly Underground Auction. NPC market makers keep the markets liquid. Dying drops part of your purse as a Credit Note.
- **Government**: one elected Chair with a Vice Chair and a Judge, taxes into a Treasury, national perks, parties, impeachment, coups and crises (`/gov`, `/vote`, `/party`).
- **Settlements**: claims for small groups that grow by being built up, with citizens, caravans, wars and night sieges (`/town`, `/caravan`).
- **The world**: mobs are matched to the level of the players near them and the rare strong one turns up more often far from spawn, world bosses and the Great Hunt run on a schedule, rifts open in the wild, a mob that kills you may come back as your Nemesis, and seasons change crops and prices (`/hunt`). With a world border set, fidelity falls to its lowest at the border instead of at a fixed distance. Minions stand at least four blocks apart so their labels can be read.
- **The Nether**: it pushes back. Heat builds on anyone who stays, faster on basalt and beside lava, and it shows on the sidebar: at 50 wounds close slowly, at 80 you slow and burn a little each second, at 100 it kills. Ice or snow you set down cools you, and so do a Coolant Flask, Fire Resistance and the three nether armour sets. The ground strikes at whoever stands on it and marks the spot first: vents on basalt, embers on the open wastes, a wail in the soul sand, spores under the crimson trees, and in the warped forest every enderman near turns to look. Mobs down there are half as strong again, and about one in eight is marked, with a name and a move of its own (Kiln Blaze, Ash Marshal, Slag Heart, Razorback, Pyre Ghast, Warp Stalker, Soul Archer, Bastion Enforcer). What they shed makes Kilnplate, Soulwick and Warpstride armour, five weapons, a pickaxe, three relics and the Kiln Summons, which calls the Stoker. Fortress and bastion chests and piglins hold some of it too. `netherHeat`, `netherHeatRate`, `netherHazards` and `netherChallenge` in the config switch each part.
- **Odd finds**: tiered mobs out past the Capitol Lands sometimes carry an ordinary thing that came through slightly wrong, a Seedless Apple or a Thirteen-Hour Clock. They look like the vanilla item, they sell to a Shopkeeper and the stranger ones only turn up far out.
- **Records**: memos, survey logs and specimen files turn up as you play. `/records` keeps what you have found.
- **The Way Out**: the System posts an extraction route at the Capitol. A team of up to four signs on at the gate and walks through copies of the Capitol toward what the signs call origin.

- **Research**: `/research` is the tree. A new player has the vanilla recipes only; Field Salvage opens the first custom ones and each node after it needs the node before it and resources. Two side sections sit in the tree beside the branches for mining, combat, farming, enchanting, fishing and exploring, and each of their trees forks by what the research is for: Supply Lines open a resource in the shop for good (hand in 16 diamonds and the Shopkeepers sell you diamonds), Conditioning trades resources for small permanent bonuses (64 cobblestone for +5 Mining Speed, 64 redstone for x1.05 Enchanting XP). Supply Lines are the only way to open an item the stores do not sell: a locked item in the shop names its line and a click takes you there.
- **Teams**: `/team` starts one for free and `/team invite <player>` fills it, up to four. Members cannot hurt one another, each gets 25% of the skill XP the others earn while both are online and they share one research tree: what one researches, all have. A shared tree costs 15% more for every member past the first. Leaving keeps everything that was researched and starts a three day wait before the next team, and a team that lost a member waits as long before it takes a new one.
- **Stats**: `/stats` lists them all. Skill Wisdom adds 1% per point to the XP every skill gains. A fall, a crash and lava cost a fixed amount of health that Defense does not reduce, so more Health is what dulls them. Wild mobs spawn at one to three times the level of the players near them, rarely up to ten times.

`/cc` is the hub menu for all of it on one screen, a row to each group with the research tree first in the second row, and the compass in the ninth hotbar slot opens it (`menuCompass` in the config). The sidebar carries your purse, your file level, your main stats, your skill average, your next research with what it still lacks line by line (Settings turns that off), your open bounty and how many of your team are online. A client draws 15 lines at most, so past that the gaps and the detail lines give way first. Holding Tab shows every stat and skill above the list of players and, below it, the next three research nodes with everything each asks for (`tabMenu` in the config).

The Grappling Hook and the Hookshot Launcher fire a line at the block you look at and you swing from it. Firing again moves the line, sneaking lets go with a push and a fall just after does no harm.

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
| `ai` | The assistant: `status` for the brain, the model and the queue, `test <text>` to ask it something |
| `anticheat` | Who tripped the autoclicker, nuker or x-ray checks, and `reset <player>`. Swings and block breaks past what a hand can do are refused; the rest is reported to the admins online (`antiCheat` in the config). Buried ore is sent to clients as plain rock until one of its faces is open, so an x-ray client has nothing to find (`antiXray`) |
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
