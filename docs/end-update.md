# The End update: design and build log

Config flag `endUpdate` (default on) switches every part of it. Package `world/end/`, gear in `items/content/EndGear.java` with abilities under `items/ability/end/`, art from `tools/models_end.py`, `tools/armor_end.py`, `tools/flat_end.py` and `tools/end_art.py`.

## 1. What the End is here

Lore section 1 item 5 says a copy that wore thin shows the void it took shape in, and that what the void held lies about. The End is the largest such place: where the pour of the first copy ran out of reach. What hangs there is the void itself, held in a few islands by a handful of anchors. It is not a copy of anything, which is why it is quiet, pale and wrong underfoot.

Everything below is a **proposal for the owner** because LORE.md says nothing about the End or the dragon:

| Name | Reason |
|---|---|
| The End (folk), "Unpoured void, edge survey" (records) | Where the pour did not fill. People kept the vanilla name. The records file it as a survey of ground that never took shape |
| Thinning | What the chip calls the loss of fidelity in a body that stays in unpoured ground. The copy holds a person loosely there. It builds with time and distance from the main island, like Heat does in the Nether |
| The dragon (folk), "the Plug" (records) | The copy rebuilt what the pour needed to stay shut: a lid over the hole. It is a creature because the copy only knows how to make creatures. It is one of the "five hard things" in lore section 3 |
| Pour anchors | The crystals on the pillars. They hold the lid on and mend it, which is why the dragon heals from them |
| Hollow Shard, Chorus Pith, Anchor Bolt, Seam Glass, Anchorsteel | What the void held or what the anchors are built from. Shard: void matter that settled with an edge. Pith: the dry core of chorus, the only thing the void grew. Bolt: what a shulker holds its shell shut with. Seam Glass: end stone fused where the pour thinned. Anchorsteel: bolts and pith worked together |
| Plug Scale, Plug Heart | The lid's own trophy and the thing it was built round |
| Gapwalker, Lampbearer, Threadmite | Marked End mobs: an enderman that steps through the gaps in a place, a shulker that carries an anchor lamp, an endermite that unpicks seams |
| The Voidwright | A called mini-boss, the thing that builds platforms in the void. Called with a Wright's Summons |
| Plugwarden, Chorusgrown, Voidcaller | Three sets: the people who held the lid, the people who lived off chorus and the ones who read the void |

Records lines: `Unpoured survey | Recovered matter` for drops, `Unpoured survey | Field-fabricated` for made items.

## 2. The place pushes back

**Thinning** (0 to 100, `world/end/Thinning.java`). Builds a second while a player is in the End. Rate per second by ground: main island 0.3, midlands 0.6, highlands 0.7, barrens 0.9, small islands 1.2. Over open void (nothing solid in 12 blocks below) +0.6. Falls 4 a second beside an End Rod (a lit anchor) and 2 a second inside a full Plugwarden. It cuts at 40 (Defense and Intelligence down), at 70 the player Skips (every 6 s they are moved up to 4 blocks sideways onto safe ground, with a flicker) and at 100 the Unmaking starts: 4% of max health a second, true damage. Gear: Plugwarden 15% a piece (full set stops it), Chorusgrown 8%, Voidcaller 8%, Tether Line 30%. A Tether Flask takes 60 off and halves the gain for 3 minutes.

**Hazards** (`EndHazards.java`), one every 15 to 30 s per player, each marked first:
- main island, Fold: a circle where gravity lets go. Throws players up and hits for 30% of max health.
- midlands and highlands, Chorus Bloom: the chorus under you buds. Hits for 15%, slows and flings 6 blocks.
- barrens, Shear: a lane of wind from the void, 20% and a hard shove.
- small islands, Pull: a ring that drags players toward the nearest edge, 15%.

**Mobs** (`EndMobs.java`). Every hostile mob that spawns in the End is stronger than above (level x1.7 + 6). One in eight is marked, with a name, motes and one move: Gapwalker (enderman: steps behind you, then a mark), Lampbearer (shulker: lays a lamp that pulls), Threadmite (endermite: unpicks, slowing and draining mana). Plain mobs drop Hollow Shard, Anchor Bolt (shulkers) and Chorus Pith. The Voidwright (called) has its own table.

**Finds on the outer islands** (`EndLoot.java`): End city chests carry the materials, end stone mined on the outer islands has a small chance of Seam Glass, chorus plants give Pith. No terrain is changed, so a built-in End is untouched.

## 3. The dragon fight (`DragonFight.java`, rules in `DragonRules.java`)

It runs on top of the vanilla dragon, so the exit portal, the egg, the gateways, respawning with four crystals and the vanilla flight all stay. The overlay finds any dragon in the End once a second, so one already alive on a running world is taken up at its current health. Phases come from health, not from stored state, so a restart resumes where it was.

Scaling: max HP 400,000 for one fighter plus 150,000 for each extra within 128 blocks (never lowered, capped by `worldBossMaxParticipants`). Cadence shortens 4% a head to a floor of 60%.

| Phase | Health | Name | What it adds |
|---|---|---|---|
| 1 | 100 to 70% | The Perch | Shardfall: marked circles under players, a shard comes down after 1.5 s. Anchor lines: each live crystal marks a line to the nearest player, then fires |
| 2 | 70 to 45% | The Low Pass | Breath Lance: a long lane from under the dragon to a player, 2 s of mark, then a beam. Hatch: Gapwalkers walk in from the rim, at most 6 |
| 3 | 45 to 25% | The Mending | At the start and again at 35% three crystals are drawn again on pillars, and each live crystal heals the dragon. Hollow Pulse: a marked ring runs out from the portal, hurts anyone on the ground when it passes and puts Thinning on them. Jump it |
| 4 | under 25% | The Unmaking | Everything 30% faster. Shardfall twice over. The island closes: outside a shrinking radius Thinning builds fast, and a marked ring shows the edge |

Cues: the vanilla bar is renamed at each phase and recoloured, a title and a sound at each change, one action bar line when a new move is first used. Credit (a mechanic action) is given for each crystal broken. Rewards by contribution through `Rewards.tiers` and the table `plug`: Plug Scale 3, 2, 1 by tier, coins 150,000, 90,000, 40,000, rares Plug Heart 8% and 3%, Seal Breaker 4%, Plug Seal 6%.

## 4. Gear (`EndGear.java`)

Materials: Hollow Shard, Chorus Pith, Anchor Bolt, Seam Glass, Wright's Nail, Plug Scale, Plug Heart, Anchorsteel. Sets of four: **Chorusgrown** (speed and sprout on kill), **Voidcaller** (Intelligence, mana in the End, echo), **Plugwarden** (Defense, holds Thinning off). Weapons: Chorus Thorn (dagger, Bloom Step), Hollow Lantern (staff, Pull Down), Anchor Pike (spear, Pin), Anchor Maul (hammer, Drop Anchor), Seal Breaker (greatsword, Unseam). Tool: Seamfinder's Pick. Relics: Tether Line, Plug Seal. Consumables: Tether Flask, Wright's Summons. Every weapon has a type in `WeaponType`.

## 5. Research

Three late nodes in the Combat branch after `combat_4` (which holds the Nether gear): `end_1` Edge Survey, `end_2` Anchor Work, `end_3` Plug Metallurgy. Each needs End materials and scans a piece from the step before. `ResearchMenu` lays out up to seven nodes in a branch.

## 6. Build order and state

1. Design (this file). DONE
2. The place: Thinning, hazards, mobs, loot. See state below.
3. The dragon fight.
4. Gear, nodes, tests.
5. Art: models, worn sheets, icons, mob looks, sheets in `docs/art-sheets/end_*.png`.

State is kept at the bottom of this file.

## State

All five stages are built and compile. Done:
- Place: `End`, `Thinning`, `EndHazards`, `EndMobs` (Gapwalker, Lampbearer, Threadmite, Voidwright), `EndLoot`.
- Dragon: `DragonFight` and `DragonRules` on top of the vanilla dragon.
- Gear: `EndGear`, `EndAbilities`; nodes `end_1` to `end_3` in `ResearchTree`; `WeaponType` overrides; `ResearchMenu` lays out up to seven nodes.
- Art: `models_end.py`, `armor_end.py`, `mob_looks_end.py`, `end_art.py`; sheets in `docs/art-sheets/end_models.png`, `end_sets.png`, `end_mobs.png`.
- Tests: `EndRulesTest`, `EndGearTest`; `MobLookTest` now loads `EndMobs`; the node count test is `>= 29`.

Seen in the game on 14 December 2026 (`-Ptests=tour-end`, `play-fights`): all four phases with their titles, shardfall, anchor lines, the lance, the pulse and the closing ring, Gapwalkers, the Pull, Bloom and Shear, the Voidwright called and beaten and the looks on real endermen, shulkers and endermites. The phase is carried by the dragon's own name, because the vanilla fight writes that name onto the bar all the time. Still not seen: the Fold on the main island, the Skip on thin ground and how the numbers feel with a real group. Tuning lives in `DragonRules` (HP, pace, rewards table, edge), the `*_SHARE` constants in `DragonFight`, `Thinning` and `EndHazards`, `EndMobs.LEVEL_FACTOR` and `MARKED_CHANCE`, and `EndLoot` chances.

Left: a block-built arena treatment is not needed (the vanilla island is used). A model for the Voidwright's called platform and a sound pass are not done.
