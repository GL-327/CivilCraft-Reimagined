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
Every item needs a model. Start the file with `from models import *`. One line per item from an archetype:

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

The three blocks are always the working end, the handle and the trim. `accent` (an edge or inlay) and `glow` (a block that shines in the dark) are optional. Blocks are vanilla block texture names from `src/test/resources/vanilla_model_textures.txt`. Leaf textures other than azalea are grey, so avoid them.

A showpiece is written by hand. Boxes are `x0, y0, z0, x1, y1, z1, block`; held items stand upright with the middle at x 8, z 8:
```python
@model('bone_club', grip=(8, 1))                      # grip: where the hand closes. The held transforms come from it
def bone_club(m):
    haft(m, -4, 10, 1.8, 'bone_block_side', 'brown_wool', [(-2.5, -1.5), (1.5, 2.5)])   # shaft from y -4 to 10 with two wraps
    m.box(4, 13, 5, 12, 18.5, 11, 'bone_block_top')    # the knob
    m.bar(12.4, 17.6, 14.8, 20.4, 1.5, 1.3, 'deepslate')   # a beam between two points, turned to lie along them
```
Also `m.gem` (a square on its corner; `glow=True` on any box makes it shine in the dark), `m.slab` (outline and thickness), `m.rod` (upright bar), `m.path` (joined beams, with taper) and `m.blade` (a tapering stack). Coordinates stay inside -16 to 32.

Display classes, set with `kind=`: `held` (default: swords, staffs, tools, rods, upright, needs `grip`), `bow` (grip on the stave at x 3.2, string at higher x), `block` (small things inside the 16 cube, seen from above like a block), `worn` (armour icons, front faces north), `helmet` (drawn on the head as a model: the head is the cube 1.6 to 14.4).

## 3. Armour textures: `tools/armor_<batch>.py`
```python
from armor import *

@armor('leafwrap')                                     # the name given to Look.worn(...)
def leafwrap(s):
    s.mat('leaf', 0x4C9A34, grit=0.45).mat('twig', 0x6E4B2A)      # materials: a colour becomes a seven tone ramp. shine= for metal
    hood(s, 'leaf'); torso(s, 'leaf'); sleeves(s, 'leaf', 0, 4)     # cover parts: helm, hood, cap, torso, sleeves, pants, boots
    scales(s.body, 'leaf')                                           # surface: plates, scales, weave, grain, ribbed, mottled, cracks, folds
    s.body.rect('f', 3, 2, 5, 4, 'twig').glow('f', 4, 6, 0xFFD54A)  # then draw: rect, rows, px, cut, art (small pictures), glow, stencil
```
Parts are `s.head`, `s.hat` (stands half a pixel off the head: brims, horns, crests), `s.body`, `s.arm`, `s.foot` (boots), and for the leggings `s.waist` and `s.leg`. Faces are `f` front, `b` back, `r` outer side, `l` inner side. Paint all four pieces even if the set has fewer.

## 4. Build, look, test
`python tools/models.py` and `python tools/armor.py` write every model and sheet. `--only NAME` limits both to names containing NAME. `--preview DIR` renders them (inventory view, or a mannequin front and back). `python tools/models.py --gallery DIR` renders every archetype in every style once. Look once at what you made and fix only what is broken. Then `./gradlew test`: `ContentRulesTest` and `ModelFilesTest` walk every registered item, so a missing model, texture, recipe or stray dash fails there. Never launch the client. `models_drafts.py` and `armor_drafts.py` hold finished specs with no item yet (weapons, small objects, thirteen sets). Move one into your own file to use it; they are only built with `--drafts`.

## What reads well
- Silhouette first. At inventory size only the outline and two or three colours survive. A big head on a short haft reads better than a long thin pole, so keep shafts 1.6 or thicker and heads wide.
- Three values: a dark, a mid and one light or glowing accent. Two blocks of the same brightness side by side merge into a blob. Layer it: a thinner, wider box over a thicker one (an edge on a blade, a band on a haft) gives depth for almost nothing.
- One glow is a focal point. Five are noise. Glass is nearly invisible unless it is stained.
- On armour, break the surface with seams and trim and leave some skin: gaps (short sleeves, an open face, a kilt) give the outline.
