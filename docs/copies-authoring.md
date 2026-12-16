# Writing a copy

How one of the copies in `docs/copies-rework.md` is made. Two files each, and nothing else needs touching except one line in `AllCopies.every()`. The finished examples are `kinds/Twin.java` with `tools/copy_002.py`, and `kinds/LeftHand.java` with `tools/copy_003.py`. Read both pairs before writing one.

The owner's words: every copy has to be fully unique. If a piece of land, a structure, a weapon's effect or a boss move could be lifted into another copy with the colours changed, it is not done.

## What each copy has

- Its own land, with three or more biomes of its own once fidelity is below nought (copy 13 and on). Copies 4 to 12 start from the original world's ground and break it.
- Two to four blocks of its own ground and four ores.
- One armour set with a silhouette no other set has, five weapons of different kinds, five tools (pickaxe, axe, shovel, hoe and rod), two charms, two foods, one odd item and the boss's part.
- Two or three creatures, one hunter and one boss with at least five moves and two phases.
- Three structures people find and one boss's place, with something to read that tells what happened there.

Names, ores and the story are in the table in `docs/copies-rework.md`. Use them as they stand.

## The Java file: `src/main/java/com/civilcraft/world/copies/kinds/<Name>.java`

A `public final class X extends Copy`. The constructor passes number, name, fidelity and colour. It must answer `arrival`, `biomes`, `rock`, `bossPlace`, `land`, `content` and `boss`. Optional: `siteSpacing`, `floats` (structures may hang over nothing), `level` (snap a structure's height), `bossSink`, `breathe` (once a second for each person there), `biomePace`, `mirrored`, `originalStructures`.

### Land

- `Land` for a world of its own. `surface(x, z)` is the top solid block of open ground and `column(c)` lays it: both must be pure functions of position and seed, and they must agree, because structures stand on `surface`.
- `Echo` for copies made from the original's ground. `reshape(x, z, base)` says where the ground ends. `column(c)` starts as the original's column. `Echo.move` shifts the top of a column and keeps its skin. If the land does not need the original's own chunk, have `echo()` answer false, read heights with `smooth(x, z)` and dig with `caves(c, top, 0.11)`: that loads six times faster (see `LeftHand`). Never call `base` for every column.
- `Noise.at`, `layers`, `ridge`, `cell` (jittered points, for anything big that repeats), `step`, `mix`. Anything wider than 15 blocks goes in `column` as a function of the nearest `cell`. Never in `dress`.
- `dress(Dresser d)` is for what stands on the ground: `scatter(times, biome, spot)`, `tree`, `conifer`, `blob`, `beam`, `spike`, `arch`, `hang`, `patch`, `post`, `disc`. Nothing may reach more than 15 blocks past its chunk.
- `b("stone")`, `b("oak_log[axis=y]")` or `b("cc:my_block")` gives a block. Keep them in fields, never look one up per column.
- Use 26.4 block names. `chain` is `iron_chain` now. An unknown name in Java stops the copy from loading, and in a structure the whole structure is skipped with only a line in the log.
- Biomes are 100 to 300 blocks wide. Go to the trouble of making the ground dramatic: height range of 60 to 150 blocks, overhangs, arches, holes. Flat is a failure unless flat is the idea.
- Bedrock or something like it at the bottom unless the copy has no bottom.
- Speed matters. A chunk asks for 256 columns. Sample slow noise once a column and not once a block, and use a 3D field at most every fourth block.

### Content

`Kit kit` registers everything and `Acts act = kit.acts()` has the verbs abilities are written in. Damage and stats are written once at middle-of-the-game strength (a sword is about 190 to 210 DAMAGE) and scale with the copy's depth by themselves.

- `kit.block(id, name, hardness, light, lore)`, `kit.ore(id, name, rank 0-3, minY, maxY, light, base, lore)` four times in rank order, `kit.part(...)`.
- `kit.armour(set, name, names, colour, toughness, lore, lean...).two(text, stats...).four(text, stats...).always(hook).on(piece, ability).winged().make()`. Armour is only ever crafted, from the copy's first three pure ores (more the deeper the copy, never the boss's part). No chest, drop or stand hands it out: stands in a copy's structures stand bare.
- `kit.gear(id, name, kind, best, lore, abilities, stats...)`: exactly one weapon has `best = true`. `kit.tool(kind, id, name, lore, abilityOrNull, extra...)`.
- `Kit.click`, `swing` (left click, for bows), `sneak`, `onHit`, `onKill`, `onHurt`.
- `kit.charm`, `kit.food`, `kit.odd`, `kit.creature(MobType, Look)`, `kit.loot(structure, drops...)`.
- `local(type, weight)`, `hunter(type)`, `site(spec, name, weight, guards...)`, `sunk(...)`.
- Creature health is written as a vanilla mob's (20 to 45). Each does one odd thing in `.every(period, mob -> ...)`.
- Sounds go by name: `Acts.sound(player, "block.bell.use", 1, 0.8)`.

An ability must do what its text says. Effects on enemies go through `Gear.enemies` or a helper that uses it, so nobody hits a teammate.

### Boss

Extend `CopyBoss`. `pct(28)` is 28% of the health of somebody in this copy's armour. `circles`, `lanes`, `round`, `everyone`, `call` and the ready shapes in `Moves` cover most moves, and at least two moves should be written out by hand because they are this boss's idea. Wind-ups are 1.0 to 2.0 seconds. `dress()` builds the body out of 12 to 25 blocks with `Body` on a hidden mob: give it a shape that reads from 20 blocks away.

## The Python file: `tools/copy_<three digit number>.py`

`from copykit import *`, then `c = Copy('13')`. Run `python tools/copykit.py --only 13 --sheet DIR` and look at every sheet. 103.5 is `Copy('103.5')` in `copy_103h.py`.

- `c.world(...)` is the sky: colours, fog distances, a stopped sun, stars, particles, music. Make the light of the place part of what it is.
- `c.biome(name, ...)` for each name in `biomes()`, in any order.
- `c.ground(id, style, base, accent, second)` and `c.ore(id, colour, face, raw, pure, host)`. The styles and shapes are listed in `copykit.py`. No two ores in one copy share a face or a shape.
- `c.icon(id, colour, rows, **extras)` for the boss's part, drawn by hand. `c.food(id, shape, colour, a, b, c)`.
- `c.mat(name, kind, colour)` makes materials, named `c13_something`. Gear is made with the calls in `tools/models.py` (see `tools/README.md`). At least three of the five weapons are modelled by hand with `@model`. Coordinates stay between -16 and 32.
- `icons(set, ...)` for the armour in the pack and `@armor(set)` for it worn: hand placed pixels on every part. Chestplates with a cape or wings use `s.wing`, and then the Java needs `.winged()`.
- `@humanoid(name)` for creatures on zombie and skeleton bodies, with a head built in `s.kit`. `@shell` for anything else.
- `c.build(id, size, why, **blocks)` for structures. A floor is at y 0 and people stand at y 1. Vary every wall, put three layers of detail on it, furnish it, light it and make the outline good from outside. The boss's place is 41 to 63 across, has room to fight in and calls `lair((x, y, z) of the boss, (x, y, z) of the tunnel)`. It stands `bossRooms()` times (4 unless the copy says otherwise) round the arrival: the first 160 to 280 blocks out, the rest out to 400, each with the way down; the minimap points at the nearest until the boss is beaten. Structures use the copy's own blocks.

## Slips that have happened

- `d.range(a, b)` counts `b` too. For a list it is `d.range(0, list.length - 1)`.
- The generator writes over an older item's art without a word. Check an id against `models/item` and `structures` before the first run.
- `.winged()` without a painted `s.wing` stops every item in the mod from loading.
- An old void ore comes in with `DeepOre.take`. Give it heights when the copy's land is not where the ore lies at home.
- The owner tests in creative. Nothing a visitor should see may wait for survival.

## Words

Everything a player reads follows these and there are no exceptions: no em dashes, no comma before "and" or "or" at the end of a list, no "it is not X, it is Y". Short plain sentences. Dry, a little sad, sometimes funny. Nothing explains the joke. Nobody in a note knows they are in a copy unless the plan says so.

Never use anything from a real game, film or brand.

## Checks before it is done

1. `python tools/copykit.py --only N --sheet DIR` runs clean and every picture has been looked at and is good.
2. `tools/copies-check.sh compileJava` prints exit 0.
3. Every id is new: `grep -r '"the_id"' src/main/java` finds only your file.
4. No line breaks the rules under Words.
