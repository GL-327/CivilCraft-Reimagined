# New gear and mobs: design note

Approved in outline by the owner on 13 December 2026 (`docs/lore-proposals.md`, sections C and D). This is the list to build from and the list to cut from. Numbers follow the gear that already exists: each set sits where `items/content/BossGear.java` puts a world boss set, and the weapons a step under it.

Three families, one for each new boss. Each has four materials, a set of four pieces, five weapons or tools, one charm and the item that calls its boss. 48 items with the bell. Eight mobs.

Every item gets a model and texture from the existing generators (`tools/models_*.py`, `tools/armor_*.py`), a recipe or a drop, and one grey line in the records' words.

## 1. Survey kit (the Benchmark)

Records line for the family: `Survey desk | Field issue` for the made items, `Survey desk | Recovered` for the drops.

| Id | Name | Kind | How you get it | What it does |
|---|---|---|---|---|
| datum_pin | Datum Pin | material, epic | Benchmark trophy | A brass pin that is always exactly upright |
| peg_brass | Peg Brass | material, uncommon | Leveller drop | The cap of a survey peg |
| plumb_line | Plumb Line | material, uncommon | Plumb drop | Cord that hangs straight whichever way you hold it |
| survey_chain | Survey Chain | material, rare | 4 peg brass, 2 plumb line | Twenty-two links. It never tangles |
| chainman_helmet, _chestplate, _leggings, _boots | Chainman Cap, Vest, Breeches, Boots | armour, epic | datum pins, survey chain, peg brass | Canvas and brass in survey orange |
| sighting_rod | Sighting Rod | staff, epic | crafted | Sight Line: draws a line to where you look. For 6 s anything that crosses it is slowed and marked, and marked targets take more from you |
| gunters_chain | Gunter's Chain | sword kind, epic | crafted, or 4% from the Benchmark | Full Chain: every third hit whips out 8 blocks in a line and hits all on it |
| plumb_bob | Plumb Bob | dagger kind, rare | crafted | Dead Drop: drops a weight on the target from above. It hits harder the further you stand above them |
| ranging_pole | Ranging Pole | spear, rare | crafted | On the Mark: the first hit on a target at full health is a certain critical |
| peg_mallet | Peg Mallet | axe kind, rare | crafted | Stake: pins the target where it stands for 2 s. Bosses are slowed instead |
| theodolite | Theodolite | charm, epic | crafted, or 6% from the Benchmark | You deal more to anything standing within one block of your own height |
| bench_stone | Bench Stone | consumable, rare | 6 peg brass, 2 plumb line, 1 stone | Set on open ground in Ring II or beyond. The Levelling Ground rises round it |

Set of four, On the Level: while you have stood still for 2 s you are set up. Set up, you take less damage and your next hit after you move deals more.

## 2. Tide kit (Highwater)

Records line: `Harbour stores | Field issue` and `Harbour stores | Recovered`.

| Id | Name | Kind | How you get it | What it does |
|---|---|---|---|---|
| tide_glass | Tide Glass | material, epic | Highwater trophy | Glass with a tide line that moves inside it |
| slack_water | Slack Water | material, uncommon | Tidewalker drop | Water that will not ripple |
| wrack_line | Wrack Line | material, uncommon | Tidewalker drop | Dried weed twisted into cord |
| harbour_rope | Harbour Rope | material, rare | 4 wrack line, 2 slack water | It is always a little wet |
| cracked_bell | Cracked Bell | material, uncommon | Bellwether drop | It rings a quarter tone flat |
| slackwater_helmet, _chestplate, _leggings, _boots | Slackwater Sou'wester, Oilskin, Waders, Sea Boots | armour, epic | tide glass, harbour rope, slack water | Oilskin yellow over dark blue |
| boat_hook | Boat Hook | spear, epic | crafted | Make Fast: hooks a target up to 10 blocks off and hauls it to you |
| bollard_maul | Bollard Maul | axe kind, epic | crafted | Moor: a slam that roots everything in 4 blocks for 2 s |
| lead_line | Lead Line | bow kind, rare | crafted | Sounding: throws a weight on a line. It comes back, and hits again on the way |
| breaker_cutlass | Breaker Cutlass | sword, epic | crafted, or 4% from Highwater | Breaker: every fourth hit sends a wave 6 blocks ahead that pushes things back |
| bilge_pump | Bilge Pump | tool, rare | crafted | Pump Out: clears water in a 5 block ball for 10 s and puts out any fire on you |
| tide_table | Tide Table | charm, epic | crafted, or 6% from Highwater | Your damage rises for 6 s and falls for 6 s. The damage you take does the opposite |
| tide_bell | Tide Bell | consumable, rare | 1 cracked bell, 4 wrack line, 2 slack water | Rung on open ground in Ring II or III. The Dry Harbour comes in round it |

Set of four, Ebb and Flow: you are never slowed by water, and every 20 s you have 4 s of slack, when abilities cost no mana.

## 3. Sun kit (the Second Sun)

Records line: `Non-conforming | Held for collection` for the drops, `Field-made | Unlisted` for the made items.

| Id | Name | Kind | How you get it | What it does |
|---|---|---|---|---|
| noon_brass | Noon Brass | material, epic | Second Sun trophy | Brass that is warm on one side whatever the hour |
| smoked_glass | Smoked Glass | material, uncommon | Kept Light drop | Dark glass. Things look further off through it |
| second_shadow | Second Shadow | material, rare | Two-Shadow drop | A shadow with nothing to cast it, folded small |
| dial_plate | Dial Plate | material, rare | 4 smoked glass, 1 second shadow, 2 copper | An hour plate off a sundial. The hour on it changes |
| gnomon_helmet, _chestplate, _leggings, _boots | Gnomon Visor, Cuirass, Greaves, Sandals | armour, epic | noon brass, dial plate, smoked glass | Brass plate and a smoked visor |
| burning_glass | Burning Glass | staff, epic | crafted | Focus: a beam that does more the longer it stays on one target |
| style_dagger | The Style | dagger, epic | crafted | Shadow Side: a hit from behind the target is a certain critical and blinds it for 1 s |
| hour_hand | Hour Hand | sword, epic | crafted, or 4% from the Second Sun | Sweep: a wide arc that hits everything round you one after another, clockwise |
| sunset_bow | Sunset Bow | bow, epic | crafted | Last Light: an arrow leaves a line of light for 3 s that burns what stands in it |
| sun_compass | Sun Compass | tool, rare | crafted | Bearing: points at the nearest site, boss or thin spot and says how far |
| second_shadow_charm | Kept Shadow | charm, epic | crafted, or 6% from the Second Sun | Once a minute a hit that would have landed lands on your shadow instead |
| noon_glass | Noon Glass | consumable, rare | 4 smoked glass, 1 second shadow | Held up under open sky in Ring III. The Sundial Court comes down round it |

Set of four, Long Shadow: every 10 s your shadow repeats your last melee hit at 40%.

## 4. Mobs

All are miscopies. Each turns up in place of an ordinary wild mob, by ring, and as guards at the structure named. None adds a bestiary family: kills count for the animal it is made from.

| Id | Name | Made from | Where | What it does | Drops |
|---|---|---|---|---|---|
| leveller | Leveller | slime, shown as a cube of turf | Ring II and out, on grass. Survey Station | It lands flat. Anyone within 3 blocks when it comes down is slowed and knocked off a sprint | peg brass |
| plumb | Plumb | spider | Ring II and out, at night. Survey Station | It goes straight up and comes straight down on its target. The landing spot is marked first | plumb line |
| tidewalker | Tidewalker | drowned, with water round it | Ring II and out, near water or in rain. Standing Well | Inside its water you are slowed and fire goes out. Now and then it throws the water outward and shoves you back | slack water, wrack line |
| two_shadow | Two-Shadow | husk | Ring III and out, by day. Bridge Over Nothing | Its shadow gets up and fights beside it. Kill the shadow first for a certain drop | second shadow |
| kept_light | Kept Light | skeleton with a lamp for a head | Ring II and out, at night. Inland Lighthouse | Look straight at it and you are blinded for 3 s. Look away and it is only a skeleton | smoked glass |
| stacked | Stacked | zombie | Copy 10 and deeper, and the Frontier. Doubled Barn | Hit it hard and it comes apart into two, each with half of what was left | what the deep copies already give |
| bellwether | Bellwether | goat | Ring II and out, in hills. Doubled Barn | Its bell makes every hostile thing within 12 blocks faster and stronger for 6 s | cracked bell |
| greyback | Greyback | wolf | Ring II and out, in forest at night. Rebuild Floor | The first time it falls it stands up again at half health, in a puff of ash | memory ash |

## 5. Rows for section 7 of docs/LORE.md

To be added when each part is built. The owner approved what they say. The wording is mine and can be changed.

- **Miscopied places (the Inland Lighthouse, the Bridge Over Nothing, the Standing Well, the Doubled Barn, the Stair to Nowhere)** | Buildings and landmarks the copy got wrong: in the wrong place, the wrong way up or twice. People loot them. The records file them as non-conforming sites.
- **Sites from the rows above (the Fallen Ring Segment, the Closure Post, the Survey Station, the Last Position, the Containment Annex, the Rebuild Floor, the Worn Patch)** | Places the rows above already describe, where a player can walk into one: a piece of the ring, the crew's staging camp, a survey desk outpost, a redoubt of a later Division, a vault of the Catalogue, a floor where rebuilds settle and the mark a thin spot leaves. The records log each one when it is found.
- **The Benchmark, Highwater and the Second Sun, with the Levelling Ground, the Dry Harbour and the Sundial Court** | Three more miscopies at the scale of landscape, each with the ground it came through on. A survey mark the size of a hill that keeps levelling its own grid. A tidal flat that kept its tide and lost its sea. The second sunrise, come down to the ground.
- **Survey kit, tide kit and sun kit (the Chainman, Slackwater and Gnomon sets and what goes with them)** | What those three and the creatures near them shed, and what people make of it. Each piece does what the thing it came from does: the survey kit holds a level and a line, the tide kit rises and falls, the sun kit throws light and shadow. The records file the survey and harbour pieces as field issue and the sun pieces as non-conforming.
- **The Leveller, the Plumb, the Tidewalker, the Two-Shadow, the Kept Light, the Stacked, the Bellwether and the Greyback** | Miscopied creatures with one thing each that came through with them: a plot of ground that hops, a plumb line with its weight still on, a drowned man who kept his water, a husk with a shadow to spare, a lamp with legs, two of a thing in one place, a ram that kept the herd's obedience and a wolf that came through as ash.
