# Adding a batch of items
A batch is one Java class, one `tools/models_<batch>.py` and, if it has armour, one `tools/armor_<batch>.py`. Nothing else needs editing except one line in `ItemContent.registerAll()`, so batches never touch the same file. `MakeshiftGear.java`, `models_makeshift.py` and `armor_makeshift.py` are a finished batch to copy.

## 1. The Java class
`src/main/java/com/civilcraft/items/content/<Batch>Gear.java`, package-private, with `static void register()`.
- Item: `CustomItem.of(id, name, kind, rarity).look(Look.of(base).model(id)).stats(DAMAGE, 45).lore("&7One dry line.").tier(0).source(Source.CRAFTED).sell(120).register();` `base` is the vanilla item a client without the pack sees. Use the same type (a bow for a bow, a rod for a rod, a sword for a sword) and never a block.
- Recipe: `Costs.of(Recipe.shapeless(id, 1), "minecraft:bone", 16, "enchanted_iron", 2).station(Station.ALTAR).gate("collection", "iron:3").register();` Station and gate are optional. Gates are `collection` (`iron:3`) and `slayer` (`zombie:2`).
- Armour: `Look.of(Items.LEATHER_HELMET).armor(ArmorLook.LEATHER, 0x4C9A34).worn("leafwrap").model("leafwrap_helmet")`, `.set("leafwrap")` on each piece, then `ArmorSet.of("leafwrap", "Leafwrap").bonus(4, "Text.", STRENGTH, 6).register()`. `.passive(4, hook)` runs once a second; see `MakeshiftGear.greenCover`.
- A relic is any item of `ItemKind.RELIC`. Every item needs its records line: `ItemTags.file("Improvised kit | Made on site", "leafwrap", "bone_club")` (item ids or set ids).
- Do not add to `Materials`, `DropMaterials`, `Curios`, `RelicTable` or another batch's class. Their tests pin them. If an item needs a drop table, say so in your report. Every item needs a reason in `docs/LORE.md` and follows its writing rules: no em dashes, no Oxford comma, short plain sentences.

## 2. Models: `tools/models_<batch>.py`
Every item needs a model. A crafting material (`ItemKind.MATERIAL`) is the exception: it gets a flat icon from `tools/flat_<batch>.py` (see Flat icons). Start the file with `from models import *`. One line per item from an archetype:

| Call | Styles |
|---|---|
| `sword('rust_sabre', 'iron_block', 'spruce_planks', 'gold_block', accent='quartz_block_side', length=22, width=3, style='curved', guard='disc')` | straight, broad, curved, cleaver, rapier. guard: bar, wings, disc, none |
| `dagger('bone_shiv', 'bone_block_side', 'brown_wool', 'copper_block', length=11, style='leaf')` | straight, curved, leaf |
| `battleaxe('ridge_axe', 'stone', 'dark_oak_log', 'iron_block', glow='magma', length=28, size=1.2, style='crescent')` | single, double, crescent, hammer |
| `bow('ash_bow', 'stripped_birch_log', 'brown_wool', 'iron_block', accent='red_wool', length=34, style='recurve')` | curved, recurve, long |
| `staff('tide_staff', 'prismarine_bricks', 'stripped_dark_oak_log', 'gold_block', glow='sea_lantern', length=34, style='orb')` | orb, crook, fork, crystal, ring |
| `pickaxe('ore_pick', 'iron_block', 'spruce_planks', 'copper_block', accent='diamond_block', length=22, style='mattock')` | curved, straight, mattock |
| `toolaxe('camp_axe', 'iron_block', 'stripped_oak_log', 'brown_wool', style='felling')` | hatchet, felling, broad |
| `hoe('reap_hook', 'iron_block', 'stripped_birch_log', 'brown_wool', style='scythe')` | hoe, scythe, sickle |
| `shovel('ditch_spade', 'iron_block', 'spruce_planks', 'iron_block', style='square')` | spade, square, scoop |
| `fishing_rod('pier_rod', 'bamboo_block', 'brown_wool', 'copper_block', glow='sea_lantern', style='reel')` | plain, reel |
| `icons('leafwrap', main='azalea_leaves', trim='stripped_oak_log', helm='hood', top='tuft', arms='short', front='sash', legs='kilt', boots='sandals')` | makes `<set>_helmet`, `_chestplate`, `_leggings`, `_boots`. Options are in its docstring. `pieces=('boots',)` for one piece |
| `charm('wolf_tooth', 'bone_block_side', 'brown_wool', accent='red_concrete', style='tooth')` | disc, tooth, tag, knot |
| `vial('bog_water', 'lime_concrete', 'oak_planks', accent='white_concrete', style='tall')` | round, tall, flask |
| `orb('storm_eye', 'prismarine_bricks', trim='gold_block', glow='sea_lantern', size=9, style='ringed')` | plain, ringed, stand |
| `plate('copper_stock', 'copper_block', trim='iron_block', accent='black_concrete', style='sheet')` | ingot, sheet, disc, scrap |
| `case('field_kit', 'light_gray_concrete', 'iron_block', accent='yellow_concrete', glow='sea_lantern', style='box')` | box, crate, satchel |
| `shard('rime_cluster', 'packed_ice', trim='smooth_stone', glow='sea_lantern', count=4, style='crystal')` | crystal, splinter |

The three blocks are always the working end, the handle and the trim. `accent` (an edge or inlay) and `glow` (a block that shines in the dark) are optional. Blocks are vanilla block texture names from `src/test/resources/vanilla_model_textures.txt` or an HD material name (see Materials). A vanilla name is swapped for its material through `REMAP` in `tools/models.py`, so `iron_block` comes out as `steel`. Leaf textures other than azalea are grey in vanilla, but `azalea_leaves` maps to the green `leaf` material.

A showpiece is written by hand. Boxes are `x0, y0, z0, x1, y1, z1, block`; held items stand upright with the middle at x 8, z 8:
```python
@model('bone_club', grip=(8, 1))                      # grip: where the hand closes. The held transforms come from it
def bone_club(m):
    haft(m, -4, 10, 1.8, 'bone_block_side', 'brown_wool', [(-2.5, -1.5), (1.5, 2.5)])   # shaft from y -4 to 10 with two wraps
    m.box(4, 13, 5, 12, 18.5, 11, 'bone_block_top')    # the knob
    m.bar(12.4, 17.6, 14.8, 20.4, 1.5, 1.3, 'deepslate')   # a beam between two points, turned to lie along them
```
Also `m.gem` (a square on its corner; `glow=True` on any box makes it shine in the dark), `m.slab` (outline and thickness), `m.rod` (upright bar), `m.path` (joined beams, with taper) and `m.blade` (a tapering stack). Coordinates stay inside -16 to 32.

Richer shapes. Minecraft 26.3 element rotation takes any angle about one axis (the client also parses an `x`, `y`, `z` Euler form, not used here), so these turn boxes freely. Every one takes `**more` (`glow=True`, `uv=`). `plane` is `xy` (faces the viewer, depth along z), `xz` (lies flat) or `yz` (faces sideways).

| Call | What it makes |
|---|---|
| `m.rbox(cx, cy, cz, sx, sy, sz, tex, axis='z', angle=0)` | a box by its centre and sizes, turned about its own centre |
| `m.beam(p0, p1, width, depth, tex, plane='xy')` | a beam between two (x, y, z) points in a plane |
| `m.arc(cx, cy, r, a0, a1, width, depth, tex, segs=None, plane='xy', taper=1.0)` | a curved band, angles in degrees, many short beams. `taper` thins the far end |
| `m.ring(cx, cy, r, width, depth, tex, segs=12, plane='xy')` | a closed band: halos, hoops, guards, ring staffs |
| `m.spike(x0, y0, x1, y1, width, tex, depth=None, steps=4)` | a thorn or fang from a wide base to a point |
| `m.cone(cx, y0, y1, r0, r1, tex, steps=5, facets=8, lean=0)` | an upright round taper, either way up. `lean` tilts it about z and forces square slices |
| `m.crystal(cx, y0, y1, r, tex, tip=0.3, lean=0, facets=8)` | a faceted body between two points. `lean=35, facets=4` for a tilted cluster |
| `m.chain(points, tex, link=2.6, thick=0.7, hollow=True)` | links along an (x, y) path, every second one edge on |
| `m.teeth(x0, y0, x1, y1, count, height, tex, side=1, lean=0)` | a row of points off one side of a line: fangs, saw edges, crowns |
| `m.fin(x0, y0, x1, y1, height, tex, sweep=0.7, side=1)` | a swept fin or sail, tall at the start and raked back |
| `m.ribbon(points, w0, w1, depth, tex, edge=None, edge_width=0.5)` | a smooth curve through (x, y) points, width tapering w0 to w1, with an optional lit edge strip. Curved blades, horns, scythes |
| `arcpts(cx, cy, r, a0, a1, count=6)` | points on a circle to feed `ribbon` |

`python tools/models.py --gallery DIR` also renders five showpieces built from these (`demo_scimitar`, `demo_flail`, `demo_crystal_staff`, `demo_fang_halo`, `demo_finlance`); `showpieces()` in `tools/models.py` is the place to copy from. Every element costs a face of geometry, so keep a showpiece under about 80 boxes.

## Materials: `tools/mats.py`
`python tools/mats.py` writes the HD library to `assets/civilcraft/textures/item/mat` (32px, 64px for `damascus`, `rune_*`, `tech_panel`, `circuit`); `python tools/models.py` does it first. It is deterministic. Each tile wraps inside, then gets a soft highlight band, a dark rim and a light top left, dark bottom right bevel so a box face reads as a plate. UVs are 1 unit of model to 1 unit of the 16 unit material on both axes, so texels are square; a face over 16 units shrinks evenly. Name one in any box call (`m.box(..., 'blued_steel')`) or let a vanilla name map to it. `--sheet FILE` draws all of them.

- Metals: `steel dark_iron blued_steel gold brass bronze copper copper_patina silver damascus rusted netherite mithril riveted_iron riveted_brass`
- Stone and earth: `stone slate stone_polished cobble cobble_mossy stone_brick deepslate deepslate_tile basalt blackstone tuff sandstone end_stone marble quartz purpur coal gravel sand snow dirt mud moss lapis fossil bone brick brick_red nether_brick prismarine prismarine_dark hay`
- Clay: `clay clay_orange clay_brown clay_yellow clay_green clay_cyan clay_purple`
- Wood: `wood_oak wood_dark_oak wood_birch wood_spruce wood_cherry wood_bamboo wood_charred wood_crimson wood_warped`
- Leather, grip wraps, cord: `leather_brown leather_dark leather_tan leather_red wrap_brown wrap_black wrap_red wrap_cord`
- Cloth: `cloth_` plus `white grey black red blue green yellow purple orange cyan pink`; felt: `felt_lilac felt_plum`
- Enamel (painted, glossy, chipped): `enamel_` plus `white light_gray gray black brown red orange yellow lime green cyan light_blue blue purple magenta pink`
- Crystal and ice: `crystal_` plus `blue amethyst ruby emerald amber white`; `ice ice_deep`
- Dark: `obsidian void_matter`
- Glass (see through): `glass glass_blue glass_green glass_amber glass_purple glass_smoke`; `web`
- Hide and body: `scale_green scale_red scale_blue scale_black feather_white feather_dark feather_red chitin chitin_teal chitin_crimson coral_blue coral_red wart honey slime leaf`
- Tech and rune: `rune_metal rune_gold tech_panel circuit`
- Animated energy (16 frame strips with `.png.mcmeta`, bright): `energy_` plus `blue amber magenta void green white red`. Use these for `glow=` parts. `sea_lantern`, `glowstone`, `magma`, `end_rod` and the froglights already map to them.

Display classes, set with `kind=`: `held` (default: swords, staffs, tools, rods, upright, needs `grip`), `bow` (grip on the stave at x 3.2, string at higher x), `block` (small things inside the 16 cube, seen from above like a block), `worn` (armour icons, front faces north), `helmet` (drawn on the head as a model: the head is the cube 1.6 to 14.4).

### Held motions
A held model can belong to a motion class that changes how it sits in the hands and how it moves. `MOTIONS` in `tools/models.py` holds every number for every class; nothing is edited per model. A model gets its class from `motion=` on its spec, then `MOTION_OF` (by name), then `ARCHETYPE_MOTION` (archetype and style, so `battleaxe(..., style='hammer')` is a hammer) and last a word in its name (`NAME_MOTION`: drill, maul, glaive, spear, scythe, staff, knife and so on). Anything else keeps the plain hold and swing.

| Class | Swing | Hold | While held |
|---|---|---|---|
| drill | none | level and pointed at the crosshair | attack: pushes in and the bit spins |
| emitter | quick stab | level and pointed at the crosshair | use: bow pose with both arms up and the item along them, lit parts hum |
| hammer | slow heavy whack | raised and cocked back, on the shoulder in third person | |
| polearm | stab | low and level | |
| scythe | wide whack | leaning across, blade up in third person | |
| staff | short stab | upright and planted | |
| greatsword | heavy whack | up the middle, on the shoulder in third person | |
| dagger, rapier | quick stab | point forward | |
| axe | heavy whack | plain | |
| crossbow | plain | level and pointed at the crosshair | the client poses the arms itself, because the base item is a crossbow. A second model named `<name>_charged` is shown while it is loaded |

The columns: `swing` is the client's attack animation (`whack`, `stab` or `none` and its length in ticks; a plain swing is 6). `first` and `third` are the holds: `turn` is a list of turns about the display axes done in order to the upright model (first person: x right, y up, z toward the eye; third person: x across the body, y forward, z up), `at` is where the grip lands in pixels, `slide` moves the hand up the long axis by that part of the height and `size` scales. `active` is a second model shown in the hands while a button is held: `on` is `attack` (only for the player whose eyes these are) or `use`, `first` and `third` replace the holds, `move1` and `move3` shift it, `spin` makes every texture above that part of the height scroll round the long axis (`<material>_spin`, 8 frames) and `hum` runs lit materials twice as fast (`<material>_hum`). `use` is the use animation of a channelled item.

`python tools/models.py` writes the hold into each model, the active models and the hold of a hand-made model under `models/item/held/`, the scrolling textures and `assets/civilcraft/held_motions.json`. `com.civilcraft.items.Motion` reads that file: the pack switches models with `keybind_down` or `using_item`, and the swing is the `attack_animation` component. The server item carries it because the server tells everyone else how a player swings. A client without the pack gets its own copy of the item without it, so it swings the base item the way it always does. `gradlew runClientGameTest -Ptests=anims` screenshots one item of every class idle and with its button held.

## 3. Armour textures: `tools/armor_<batch>.py`
Worn armour is pixel art on the same 64x32 sheets a player skin uses (wings: the 64x32 elytra sheet). Every pixel is placed on purpose: no blur, no noise, no random speckle, fully opaque or fully clear. A set is a function that declares colour ramps, lays a shaded base on each part with helpers and then places the motif by hand with character maps.
```python
from armor import *

@armor('cinderhelm')                                   # the name given to Look.worn(...)
def cinderhelm(s):
    s.ramp('iron', ['B8BCC8', '7C8192', '4A4E60', '262836'], 'IiaA')   # lightest first, one map character per tone
    s.ramp('ember', ['FFE070', 'FF9422', 'D9460F'], 'EeR')
    h = s.head
    h.shade('iron')                                    # lit base on every face of the head
    h.streak('iron', (0, 1), period=6)                 # diagonal shine
    h.map('f', [                                       # the front face, 8x8: '.' clears, '_' keeps what is there
        'IIiiiiaA',
        'IiaaaaaA',
        'iaEeaEea',                                    # two glowing eyes
        'iaRRaRRa',
        'iia..aaA',                                    # the mouth is open
        '.iA..Aa.',
        '..iaaa..',
        '........',
    ])
    h.copy('f', 'b')                                   # whatever the front says, the back says too
    h.map('t', ['IIIIIIII', 'IiiiiiiA'] + ['iaaaaaaA'] * 6)
    h.outline('iron', faces='rflb')                    # light on cut edges facing the light, dark on the others
    b = s.body
    b.shade('iron'); b.bands('iron', (6, 12), step=3)  # plates: light edge, mid, dark lip, repeated
    b.map('f', ['_EEEEEE_', '_eRRRRe_'], y=3)          # a stamp laid over the base, '_' leaves the base alone
    b.notch('f', 'b', [0, 1, 0, 2, 2, 0, 1, 0])        # a hem cut to a profile
    # arm, leg and foot the same way: shade, then map
```
The ramp characters must be unused elsewhere in the set and not `.`, `_` or a space. A char that is a single colour (glows, gems) is `s.dot('g', 0xFF00FF)`. A tone can also be named without a character as `('iron', 2)` or `'iron:2'` wherever a colour is wanted.

### Parts and faces
`s.head`, `s.hat` (the second skin layer of the head, drawn half a pixel further out: crests, brims, horns), `s.body`, `s.arm`, `s.foot` (boots) on the helmet sheet and `s.waist`, `s.leg` on the leggings sheet. `s.wing` is the wing sheet (see below). Paint all of the parts a piece needs: helmet = head, chestplate = body and arm, leggings = waist and leg, boots = foot. Pixel (0, 0) of a face is its top left and y grows down.
| Part | f and b | r and l | t and u |
|---|---|---|---|
| head, hat | 8x8 | 8x8 | 8x8 |
| body, waist | 8x12 | 4x12 | 8x4 |
| arm, leg, foot | 4x12 | 4x12 | 4x4 |
`f` front, `b` back, `r` the outer side (the wearer's right), `l` the inner side, `t` top, `u` underside. On `r` the front is the right edge, on `l` the left edge. The arms, legs and boots are one texture drawn on both sides with the left mirrored, so left and right cannot differ and `r` is always the outer side. Head, hat and body are single boxes and can be fully asymmetric. The waist covers the hips from row 7 down (rows 0 to 6 sit under the chestplate) and the boots show from row 6 down.
**Skin shows through every clear pixel, and a pixel you never paint is clear.** The armour box stands 1 pixel off the body, so a whole clear region is bare skin: a short sleeve is `shade(..., rows=(0, 6))` and nothing below it, an open face is a block of `.` in the front of the head.

### Colour
`s.ramp(name, tones, chars)` takes two to five tones, lightest first, as `'RRGGBB'`, `0xRRGGBB` or a base colour (`s.ramp('moss', 0x4C9A34, 'MmnN')` builds the tones for you). `s.dot(char, colour)` binds one colour. `rgb(...)` and `make_ramp(base, count)` are exported too.

### Placing by hand (all on a part: `p.method(face, ...)`)
| Call | Does |
|---|---|
| `p.map(face, rows, x=0, y=0, mirror=False)` | Stamps a picture. `.` clears, `_` keeps, any ramp or dot character paints. `mirror=True` also stamps the reflection across the middle of the face. A row longer than the face raises |
| `p.rect(face, x0, y0, x1, y1, ref)`, `p.clear(...)` | Fills or clears a box (`x1` and `y1` are exclusive) |
| `p.dots(face, ref, (x, y), ..., mirror=False)`, `hline`, `vline`, `line(face, x0, y0, x1, y1, ref)` | Single pixels and gap free lines. `ref` is a character, `('ramp', tone)`, `'ramp:tone'` or a number |
| `p.notch(face, side, depths)` | Cuts an edge to a profile: `side` `b t l r`, `depths` the pixels cleared at each position. `[0, 2, 0, 1]` on `b` is a hem with teeth |
| `p.mirror(face)`, `p.copy(src, dst, flip=False)` | Left half over right half, or one face onto another of the same size |

### Laying a base (the helpers shade, then you add the motif)
All take `faces='rflb'` (add `t` and `u` for tops and undersides) and `rows=(y0, y1)` to limit the side faces. Tones are indexes into the ramp, 0 lightest.
| Call | Does |
|---|---|
| `p.shade(ramp, tone=None, faces='rflbtu', rows=None, rim='tlbr')` | The lit base coat: one tone per face (top lightest, `l` and `b` darker), a step lighter on the top and left edges, a step darker on the bottom and right. `tone` is the middle tone. Always the first call on a part |
| `p.bands(ramp, rows, step=3, offsets=(-1, 0, 1))` | Overlapping plates: every `step` rows lighter at the top edge and darker at the bottom. Lames, rings, tiers |
| `p.streak(ramp, tones=(0,), period=6, phase=0)` | Diagonal `/` shine streaks over painted pixels, continuous round the part. Metal only |
| `p.checker(ramp, tone, sparse=True)` | A sparse checker (one pixel in four) over painted pixels. Cloth only |
| `p.tile(rows, y0=0, y1=None, x0=0)` | Repeats a small character picture round the strip: scales, leaves, weave. Shift `x0` by half a tile on alternate rows to stagger |
| `p.trim(ref, edges='b', rows=None, width=1)` | A 1 pixel line along the `t l b r` edges of the faces (or of the rows): hems, collars, cuffs |
| `p.outline(ramp, light=0, dark=None, faces='rflb', borders='b', rows=None)` | Recolours painted pixels beside a cut: light tone where the clear neighbour is above or left, dark where below or right. `borders` names face edges that count as clear. Call it after the cuts |
| `p.fill(ref, faces, rows)` | Flat colour, no shading |
Order inside a part: shade, bands or tile, streak or checker, the hand drawn motif, `notch` cuts, `outline`.

### Wings and capes
`wings(s, ramp, shape='wing', lining=None, edge=None)` shades `s.wing`, cuts the shape (`wing`, `bat` or `cape`, 10x20) and outlines it. `ramp` is the outside, `lining` the ramp of the side facing the body, `edge` the thin sides. Then draw on `s.wing` face `b` (the outside, hinge on its left edge) and `f` (the lining, hinge on its right edge) with `map` as on any part. Faces `r`, `l` are 2x20 edges and `t`, `u` are 10x2.

### Style
- **Pixel density, not paint.** Hard edges, flat tones, clusters of 3 to 12 pixels, no gradients, no dithering, no stray single pixels (the only lone pixels are eyes, gems and rivets, and they are placed).
- **Ramps of three to five tones** per colour, hue shifted: shadows darker and cooler, lights brighter and warmer. Neighbouring clusters differ a lot in value, so the set reads at a distance.
- **One light direction, upper left.** Tops and left edges are the light tone, bottoms and right edges the dark one. `shade` does this for you, so do not fight it by hand: a lit pixel never sits on the dark side of a cluster.
- **Bold, readable shapes.** The helmet has a clear face or mask (distinct eyes, a visor, a beak, an open face), the chest one emblem or one pattern, trim that frames each piece, an accent on shoulders, knees and boots. Say what the set is in the first look.
- **Glow is bright and saturated on a darker base**: two to six pixels in a light, hot colour (`E`, `Y`, a gem), never a whole piece.
- **Plates over padding.** The finishing pass fills every gap with the quilted under-layer, so a cut-out now shows padding, not skin. Use cuts to shape the plates: a hem is never straight, and no two sets share a profile.
- **Metal** gets diagonal streaks and a dark lip under every plate; **cloth** a sparse checker and soft folds; **leaf, scale, feather** a staggered tile. Never random speckle.
- **Design the back**, it is half of what is seen: a tail, a core, a spine, a cloak line. Do not copy the front.
- Keep your own theme and motif. Colours and shapes come from the set's lore, never from another game's armour.

### The finishing pass
`tools/armorfinish.py` runs on every set after its spec and needs nothing from it. It fills whatever the spec left clear on the chestplate (torso and sleeves to the wrist), leggings (hips and legs to the boot top) and boots (the foot) with a quilted under-layer in the set's darkest tones, so every piece keeps the vanilla outline and the spec's cut-outs read as plates over padding. It writes the helmet as a head (`models/item/head/<set>.json` and its texture): the sheet's head and hat on two cubes a little bigger than the wearer's head, openings filled with shadow and the eyes lit in the set's brightest colour. And it picks the set's colour (`armor_colours.json`): in the inventory the chestplate, leggings and boots show as the vanilla leather pieces dyed that colour. The pack picks all of this up by the worn name, so a set's Java needs nothing new: a helmet with worn textures is worn as its head and the other pieces show as dyed leather. `--preview` shows the head as worn.

## 4. Build, look, test
`python tools/models.py` (materials first, then every model) and `python tools/armor.py` write every model and sheet. `--only NAME` limits both to names containing NAME. A spec that raises is skipped with a one line warning naming the set and its existing sheets stay as they are, so a half migrated tree still builds; specs written for the old painted style (`s.mat`, `shingles`, `lames` and so on) are in that state until rewritten. `python tools/armor.py --preview DIR` dresses a plain player skin (bare skin shows) in each set, front, three quarters and back with hard pixels, writes `NAME.png` and the flat sheets `NAME_flat.png` for each set and `armor_NN.png` contact sheets; `--size` sets the height, default 560; add `--dry` to write nothing into the project. `python tools/models.py --gallery DIR` renders every archetype in every style once. Look once at what you made and fix only what is broken. Then `./gradlew test`: `ContentRulesTest` and `ModelFilesTest` walk every registered item, so a missing model, texture, recipe or stray dash fails there. Never launch the client. `models_drafts.py` and `armor_drafts.py` hold finished specs with no item yet; they are only built with `--drafts`.

## What reads well
- Silhouette first. At inventory size only the outline and two or three colours survive. A big head on a short haft reads better than a long thin pole, so keep shafts 1.6 or thicker and heads wide.
- Three values: a dark, a mid and one light or glowing accent. Two blocks of the same brightness side by side merge into a blob. Layer it: a thinner, wider box over a thicker one (an edge on a blade, a band on a haft) gives depth for almost nothing.
- One glow is a focal point. Five are noise. Glass is nearly invisible unless it is stained.
- On armour, cut-outs and overlaps do the work: pointed hems, open faces, bare forearms and layered plates beat patterns.

# Flat icons: `tools/flat.py`
Crafting materials, drops, curios and parts are flat item art, not models. `python tools/flat.py` draws every icon in the `tools/flat_*.py` files into `assets/civilcraft/textures/item/flat/<id>.png` and writes `models/item/flat/<id>.json` with the parent `minecraft:item/generated`. It is deterministic. The item points at its icon with `Look.of(base).model("flat/" + id)`. A flat icon is drawn in its own colours, so it takes no tint. `base` is only what a client without the pack sees and cannot be a block item.
```python
from flat import icon, over, ramp

ramp('lode', 'DCE2F4', '9CA4C4', '6C7494', '464C68', '20222E')   # lightest first. The last tone is the outline

icon('lode_ingot', 'WLMD=lode', [        # W, L, M and D are the first four tones of lode
    '................',
    '.....WWLLLM.....',                   # 16 rows of 16 characters. '.' is clear
    # ...
], outline='square')
```
- A spec binds characters to ramps. `'WLMD=gold Gg=glow_gold:1'` binds G and g from the second tone of `glow_gold` on. `k=1A1A1A` gives a colour in place.
- `outline=True` rings the drawing with the darkest tone of the ramp it touches, so draw one pixel in from the edge. Corners stay round. `outline='square'` takes the corners too, for cut metal like ingots.
- Shared ramps are at the top of `tools/flat.py`. A file adds its own with `ramp(...)`. A family shares a template: `STACK`, `BOUND` and `MOUNT` in `flat_materials.py`, `core()` and `heartstone()` in `flat_drops.py`. `over(rows, top, y)` lays a few rows over a template.
- Draw like vanilla item art. 16x16 unless the detail truly needs 32x32. Light from the upper left. Three to five tones a ramp, with lights warmer and shadows cooler. No blur, no noise and no half clear pixels.
- An Enchanted item is the raw item packed tight and lit by a bright seam. A Refined item goes one step further: a bar bound in straps or a stone set in a mount. Both keep `.glint()`. A drop or a curio is one plain object that matches its name and lore.

`python tools/flat.py --sheet DIR` also draws contact sheets on the slot grey at 4x (`--scale N` to change it) and `flat_gui2.png` at inventory size. Keep DIR outside the project. `--only a,b` limits the run to names that contain any of them and `--dry` writes nothing. Look at the sheet and fix whatever does not read at 16x16. `ModelFilesTest` checks every flat model: the generated parent, one layer and a 16 or 32 square texture with only fully opaque or fully clear pixels.

# The stat line
`python tools/hud.py` writes the `civilcraft:hud` font (the vanilla letters moved down 25 pixels to just above the experience level, the 9x9 stat icons and blank advances) and blank sprites that hide the vanilla hearts, hunger and armour rows. `ActionBar` draws health on the left, defense in the middle and mana on the right, lined up with the hotbar. There is no hunger: `Fed` keeps the food bar full and adds Health Regen to vanilla's slow healing. `HudFont` holds the code points; keep it in step with the script.

# Copy 101
`python tools/heaven.py` writes copy 101's dimension type (`data/civilcraft/dimension_type/heaven.json`: fog, clouds, water fog, blossom on the wind and its music), a twin of every overworld biome under `data/civilcraft/worldgen/biome/heaven/` in its own grass, leaf, water and sky colours with no monsters, and the richer ore and flower features they add (`placed_feature/heaven_*`). It reads the vanilla biomes from the client jar Loom keeps and writes the same bytes every run. `HeavenBiomes` swaps each overworld biome for its twin. The other copies use the overworld exactly unless `copyTerrainFaults` is on.

# Fx: sprite and mesh effects
`tools/fx.py` writes the sprites, models and item definitions (`python tools/fx.py`, same bytes every run, and it removes files it no longer makes). `python tools/fx.py --sheet F` also writes a contact sheet of every frame to `F`, which belongs in a temp folder and not the repo. `com.civilcraft.vfx.Fx` plays them. Colour is 0xRRGGBB, durations are ticks, level or entity comes first, every call returns its `Scene` (already started, inside the cosmetic budget). Try any of them with `/cca vfx fx <name>`, `fx all`, or `fx gallery` for every sprite and mesh on a wall.

## Calls
| Call | What it does |
|---|---|
| `Fx.stack(name, rgb)` | Item showing any sprite or mesh name below, tinted. Use with `Displays.item` for your own pieces |
| `Fx.ring(level, pos, radius, rgb, ticks[, sprite])` | Flat ground ring that grows to `radius` and fades. Sprites: ring_clean ring_cracked ring_dotted ring_double, or any ring below |
| `Fx.circle(level, pos, radius, rgb, ticks)` | Two ground rings, runes outside and dashes inside, that snap open, turn against each other and fold away |
| `Fx.crack(level, pos, radius, rgb, ticks)` | Cracked ground decal that snaps in and darkens away |
| `Fx.slash(level, pos, yaw, roll, size, rgb, ticks[, sprite])` | Crescent in front of `yaw`, rolled about the facing axis, snapping across in two ticks with a thin hot core. `size` is its width in blocks. Sprites: slash_heavy slash_thin slash_jagged slash_cross |
| `Fx.bolt(level, from, to, rgb, ticks)` | Jagged lightning of crossed quads, at most 12 pieces, flickering |
| `Fx.beam(level, from, to, rgb, ticks)` | Sustained tube beam with a hot core and a wide sheath |
| `Fx.pillar(level, pos, height, radius, rgb, ticks)` | Spinning column of light that shoots up and narrows away |
| `Fx.orb(level, pos, radius, rgb, ticks)` | Hard core inside a pulsing halo. Always faces the viewer |
| `Fx.dome(level, pos, radius, rgb, ticks)` | Hemisphere shield of hex cells on a base ring. Opens, shivers, fades |
| `Fx.burst(level, pos, radius, rgb, count, ticks[, sprite])` | Up to 32 particle sized sprites thrown outward, slowing and shrinking. They only turn in quarter turns. Default `spark`; try shard ember fleck mote snowflake |
| `Fx.shards(level, pos, radius, rgb, count, ticks)` | Shards rising from a ring on the ground, turning, shrinking at the top |
| `Fx.comet(level, target, height, rgb, ticks)` | Comet with tail falling on a slant onto `target`, ending in an `impact` |
| `Fx.impact(level, pos, power, rgb)` | Three tick flash, dust puff, cracked ring, ground cracks and sparks. `power` 0.3 (tap) to 3 (slam) |
| `Fx.trail(entity, rgb, ticks[, sprite])` | Puffs left behind a moving entity every 2 ticks. Default `orb_soft` |
| `Fx.afterimage(entity, rgb, ticks)` | Column of motes where the entity stood, in its height and facing (lying when gliding or swimming), that rises and thins away |
| `Fx.aura(entity, rgb, ticks[, sprite])` | Four upright sprites orbiting an entity. `ticks` of 0 or less lasts until `scene.stop()` or the entity goes. For armour sets. Default `spark` |
| `Fx.gallery(level, pos)` | Every sprite and mesh on a wall, for checking in game |

## Sprites
Pixel art at native size: 8 px for particles, 16 px for most things, 32 px for big rings, circles and slashes. White and grey so the tint colours them, five tones lit from the upper left, every pixel solid or clear apart from three fixed glow steps (alpha 176, 104 and 48). Shapes are energy, matter and geometry. No people, faces, eyes, hearts, notes, bows or footprints: `Fx.RETIRED` maps those old names to stand-ins so older calls still draw something, but new code should not use them.
- Slashes: slash_thin slash_heavy slash_jagged slash_cross
- Rings: ring_clean ring_cracked ring_dotted ring_double halo echo_ring seismic_wave ring_segment care_lace net_knot
- Ground: circle_runes circle_ticks circle_dashes circle_sectors crack_decal frame_corners size_arrows hazard_chevron hex_cell rime_lattice scanline_grid
- Lightning: bolt_a bolt_b bolt_fork (bolt_seg_a and bolt_seg_b are the 3D bolt's strokes)
- Lights: orb_soft orb_core star4 spark ember wisp comet_head comet_tail ray_burst prism_rays lamp_bloom weld_flash sigil
- Motes: mote fleck spore snowflake motes
- Matter: shard chain_link claw_marks bite_arc resin_drop chaff stitch_knot crest_curl
- Animated strips (2 ticks a frame, every loop seamless): flame smoke_puff plume beam_core aurora glitch_blocks rain_streak portal_swirl sonar_sweep iris_aperture lens_fan care_curl lamp_bloom weld_flash ember motes

A sprite is drawn at whatever size its display is scaled to, so keep particles small: a burst sprite is a quarter to two thirds of a block, an aura sprite about a third. Big pixels on a small sprite look like a mistake.

Meshes, written `<shape>_<sprite>`, unit size 1 block at scale 1 and centred on the display. `cross` is two quads crossed (always readable from the side). `tube8` and `tube16` are open prisms 16 high. `cone` and `dome` are stepped rings. Scale in x and z for width, y for length.
- cross: beam_core flame aurora bolt_a bolt_b orb_soft wisp comet_tail shard glitch_blocks motes
- tube8: beam_core aurora scanline_grid bolt_a flame glitch_blocks
- tube16: beam_core aurora flame
- cone: flame beam_core aurora scanline_grid
- dome: hex_cell scanline_grid aurora glitch_blocks

## How alpha behaves
Checked in the 26.3 client. A sprite with any partly transparent pixel is drawn on the blended item sheet: real alpha, ordinary blending (not additive), so soft glows work. A sprite whose pixels are only clear or solid is drawn cut out. The tint multiplies colour, never alpha, and displays have no opacity, so a fade is a darker tint (`FxMath.dim`) plus a shrink. A dark tint reads as smoke, not as glow, so make bright effects by shrinking and keep tints light. Flat quads lying near each other need 0.01 to 0.02 of height between them or they flicker.

## Checks
`python tools/check_holds.py` flags held models whose far end points behind or across the body in third person (`--view FILE names...` and `--view DIR all` draw side views, add `--first` for first person). `python tools/check_dupes.py` lists item textures that are identical, recolours of one silhouette, or borrowed by another item's model; `--sheet DIR` draws contact sheets. Each pattern gear set has its own stamp (`pattern_mats.py`), pressed into its icons and worn textures.
