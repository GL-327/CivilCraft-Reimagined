# Three world bosses: design note

Written before anything is built, as `docs/structure-quality.md` section 7 asks. The owner approved the three on 13 December 2026 (`docs/lore-proposals.md`, section A). Each is a miscopy at the scale of landscape, so each comes with its own piece of ground: the arena is placed when the fight starts and the ground is put back when it ends.

All three join the rotation in `world/boss/WorldBosses.java`, are timed by `world/boss/Schedule.java` and pay through `world/boss/Rewards.java`, like the three that exist. None is a re-skin: the Colossus is about weak points, the Tyrant about grounding totems and the Wyrm about its breath. These three are about the floor, the water and the light.

Shared rules:
- Entry. The rotation announces each one five minutes ahead with a beacon, a map pin and the nearby cue, as today. Each can also be called with an item made from what its creatures drop, used on open ground in its ring. `/bosses` (new, in the hub under Site) lists all six: when the next one rises, where, what it does in plain words, what it drops and how its calling item is made.
- Bar. Each has its own bar colour and renames the bar at each phase.
- Death. A title, a sound, the arena's own ending and the system line the others already get. The arena stays for the linger time so loot can be picked up, then the ground is put back.
- Loot. One `Rewards.Table` each: a trophy material that its gear is made from, coins by tier and three rare drops.

## 1. The Benchmark

What it is: a survey mark copied at the size of a hill, with the grid it was measuring. It keeps levelling the ground it stands on.

Arena: the Levelling Ground, 41 by 41. A grid of 25 plots, each 7 by 7, with one-block gutters between them. Survey pegs with lamps at the gutter crossings. The Benchmark is a stone pillar with a brass cap on the centre plot and does not walk. Four gaps in the low bank round the edge, one a side.

The one mechanic: height. Every plot sits at one of three heights: sunk (2 down), level or raised (2 up). The pillar shows a band of light at one of the three. That is the datum.
- A player standing on a plot at the datum hurts it in full. Anyone else does a quarter.
- Level: after three seconds, every plot that is not at the datum jolts and hurts whoever is on it. Plots at the datum glow first, so the safe ground is plain.
- Re-survey: it changes the height of three to five plots. The pegs round each one rise first. A plot that rises carries people up. A plot that sinks drops them.
- Chain: a line down one gutter, end to end, after a marked windup.
- Levellers hop out of sunk plots.

Phases and zones. The grid has four quarters. Each phase costs one.
| Phase | Health | Zone | What changes |
|---|---|---|---|
| 1 | 100 to 75% | Whole grid | Two heights only, level and raised. Slow |
| 2 | 75 to 50% | North-east quarter condemned | That quarter sinks for good and hurts to stand in. Sunk plots come into play |
| 3 | 50 to 25% | South-west quarter condemned | Two quarters left. Level comes twice in a row at different heights |
| 4 | under 25% | North-west quarter condemned | One quarter and the centre cross. Re-survey and Level overlap |

Cover: the pegs block the Chain and can be broken by it. Nothing else is cover. Falls are two blocks, never more.

Bar: amber. "The Benchmark", then "The Benchmark: three quarters", "two quarters", "last quarter".
Sound cue: an anvil ring when the datum moves, a bell at each Level.
Death: every plot comes back to level in a ripple from the centre, the cap falls off the pillar, title "LEVEL".
Loot table `benchmark`: trophy Datum Pin (3, 2, 1 by tier). Coins 40,000, 25,000, 10,000. Rares: Theodolite charm 6%, Gunter's Chain 4%, Chainman Cap 5%.
Ring: II. Calling item: Bench Stone.

## 2. Highwater

What it is: a tidal flat that came through with its tide and no sea. The water still comes in.

Arena: the Dry Harbour, 45 by 37. A harbour basin with three terraces: the quay at the top, the shelf three blocks down and the harbour floor three below that. Boat hulls on the floor, bollards on every terrace, steps and ladders between them, a harbour wall with two gaps to the land side.

The one mechanic: the tide. Real water fills the basin to one of four marks: dry, floor, shelf or quay. A bell rings before each change.
- In the water it shrugs off nine tenths of what hits it. On ground the tide has left it takes everything.
- It follows the water out. Players make it fast: using a bollard throws a line on it and holds it on that terrace while the water drops. One bollard holds it for a small group, up to three for a big one.
- Breaker: a wave along one terrace that knocks people into the basin.
- Undertow: pulls one player towards the water.
- Tidewalkers climb out at each rise.

Phases and zones. Each phase is fought one terrace lower.
| Phase | Health | Zone | What changes |
|---|---|---|---|
| 1 | 100 to 66% | The quay | Tide starts at the shelf mark and comes up to the quay. Fight from the top, moor it on the first ebb |
| 2 | 66 to 33% | The shelf | Tide moves between floor and shelf. Undertow starts. The quay is safe ground and too far to hit from |
| 3 | under 33% | The harbour floor | The tide goes right out and it is cornered. Then a spring tide comes through all three marks in twelve seconds and everyone climbs |

Cover: the boat hulls break the Breaker and are swept away by the spring tide. The harbour wall is permanent. Deep water is the hazard and it is always in plain sight.

Bar: blue. "Highwater", then "Highwater: the shelf", "Highwater: the floor".
Sound cue: a bell before every tide change, two bells for the spring tide.
Death: the water drains to the middle and is gone, title "SLACK WATER".
Loot table `highwater`: trophy Tide Glass (3, 2, 1). Coins 40,000, 25,000, 10,000. Rares: Tide Table charm 6%, Breaker Cutlass 4%, Slackwater Oilskin 5%.
Ring: II and III. Calling item: Tide Bell.

## 3. The Second Sun

What it is: the second sunrise that players already see past the outer rings, come down to the ground.

Arena: the Sundial Court, 43 by 43. A round paved dial with a tall slanted gnomon in the middle, twelve hour stones round the rim and a low wall with four gaps. The dial has three rings: the outer ring with the hours, the middle ring and the inner disc at the gnomon's foot.

The one mechanic: light and shadow. The Second Sun circles above the rim. The gnomon throws a wedge of shadow across the dial on the far side, drawn on the floor in dark stone that moves as the sun moves.
- Light wears people down: standing in it builds Glare, which cuts the damage they deal.
- Flare: after a marked windup everyone outside the shadow is burned.
- Noon: the sun climbs straight overhead and the shadow shrinks to a small disc at the gnomon's foot. Everyone crowds in. Then it sets: it comes down to the rim at one hour stone and can be hit for ten seconds. To reach it a player has to leave the shadow.
- Rays: lines of light across the dial, marked first.
- Two-Shadows walk in from the hours.

Phases and zones. The dial is lost from the outside in.
| Phase | Health | Zone | What changes |
|---|---|---|---|
| 1 | 100 to 66% | Whole dial | Slow sun, wide shadow |
| 2 | 66 to 33% | Middle ring and inner disc | The outer ring stays hot even in shadow. The sun turns back on itself now and then. The shadow narrows |
| 3 | under 33% | Inner disc, and the hour stones | Fast sun, thin shadow. The middle ring heats in pulses. Hour stones fall inward and each throws a small shadow of its own |

Cover: fallen hour stones give a patch of shade each and are burned away by a Flare. The gnomon is permanent. Hot ground is marked on the floor before it burns.

Bar: yellow. "The Second Sun", then "The Second Sun: afternoon", "The Second Sun: last light".
Sound cue: a rising tone into each Noon, a low horn when it sets.
Death: it sinks into the tip of the gnomon and the shadow sweeps once all the way round, title "DUSK".
Loot table `second_sun`: trophy Noon Brass (3, 2, 1). Coins 40,000, 25,000, 10,000. Rares: Second Shadow charm 6%, Hour Hand 4%, Gnomon Visor 5%.
Ring: III. Calling item: Noon Glass.

## Not decided here

- Numbers. Damage, cooldowns and health follow the existing three and their tests.
- What the arenas look like in block terms. Each is a spec in `structures/`, built and reviewed like the other twelve, with the boss spawn, the two or more ways out and the zones written into it.
