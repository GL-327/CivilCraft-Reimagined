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
- Cloth: `cloth_` plus `white grey black red blue green yellow purple orange cyan pink`
- Enamel (painted, glossy, chipped): `enamel_` plus `white light_gray gray black brown red orange yellow lime green cyan light_blue blue purple magenta pink`
- Crystal and ice: `crystal_` plus `blue amethyst ruby emerald amber white`; `ice ice_deep`
- Dark: `obsidian void_matter`
- Glass (see through): `glass glass_blue glass_green glass_amber glass_purple glass_smoke`; `web`
- Hide and body: `scale_green scale_red scale_blue scale_black feather_white feather_dark feather_red chitin chitin_teal chitin_crimson coral_blue coral_red wart honey slime leaf`
- Tech and rune: `rune_metal rune_gold tech_panel circuit`
- Animated energy (16 frame strips with `.png.mcmeta`, bright): `energy_` plus `blue amber magenta void green white red`. Use these for `glow=` parts. `sea_lantern`, `glowstone`, `magma`, `end_rod` and the froglights already map to them.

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

Sheets are HD: 256x128, four times the 64x32 layout, written to the same paths. Coordinates stay in 16px units and may be fractions (`rect('f', 1, 3.5, 7, 4.25)`), the painter works in quarters of a unit. Every patch is bevelled and a material painted over another stands proud of it with a shadowed seam. Each part is lit as a rounded cylinder. `shine=` adds a specular streak and brushed grain. Glows bloom into their surroundings. Anything you cut or leave empty is the silhouette.

Surface ops, all `op(part, mat, ..., faces='rflb')`: `plates(p, m, seams)`, `scales`, `weave`, `grain`, `ribbed`, `mottled`, `cracks(p, m, count)`, `folds`, `speckle(p, m, count, amount)` and `leather` (pebbled). Each takes `strength=`.
Patterns on a surface, `ink=` is a material to draw them in (else the surface is raised or sunk) and `rows=(y0, y1)` limits them: `filigree(p, m, ink, strength, faces, rows)`, `engraving(p, m, ink, inset, pattern, faces, rows)` (pattern `border`, `hatch` or `waves`), `chevrons(p, m, ink, size, width, faces, rows)`, `hexmesh(p, m, ink, size, faces, rows)`, `circuitry(p, m, glow_colour, density, faces, rows)`.
Trims and edges: `fur(p, m, y0, y1, faces, tufts)` (tufted edge cut into the silhouette), `feathers(p, m, (y0, y1), size, faces, alt)` (rows laid from the lowest up, `alt` is every other row), `tatters(p, m, row, depth, faces)`, `torn(p, row, depth, faces)`, `points(p, row, depth, period, faces)` (pointed hem), `trim(p, m, y, faces, width)` (a one texel line across), `ragged`.
Placed things, face and units: `gem(p, face, x, y, colour, size, bezel, shape, glow)` (`round`, `diamond`, `square`), `rivets(p, m, face, [(x, y)], size)`, `stitches(p, m, face, x0, y0, x1, y1)`, and on a part `p.line(face, x0, y0, x1, y1, m, width)`, `p.disc`, `p.poly(face, points, m)`, `p.cutpoly(face, points)` (angled slits, notches, torn edges).

Wings: the client draws the equipment asset's `wings` layer with the elytra model for any chestplate that has an equipment asset, glider or not (`WingsLayer` has no glider check): folded behind the back while walking, spread while gliding. Paint it on `s.wing` (a 10 by 20 box, face `b` is seen from behind, `f` is the lining, the hinge is the left edge of `b`): `wings(s, 'feather', 'wing', lining='cloth', edge='gilt')` shapes it (`wing`, `bat` or `cape`), then use any op on `s.wing`. A set that paints it writes `wings/<name>.png`; the chestplate opts in with `Look...worn("name").wings()`. Hand-made capes are the same thing: shape `cape`.

## 4. Build, look, test
`python tools/models.py` (materials first, then every model) and `python tools/armor.py` write every model and sheet. `--only NAME` limits both to names containing NAME. `--preview DIR` renders them (inventory view, or a mannequin front and back). `python tools/models.py --gallery DIR` renders every archetype in every style once. Look once at what you made and fix only what is broken. Then `./gradlew test`: `ContentRulesTest` and `ModelFilesTest` walk every registered item, so a missing model, texture, recipe or stray dash fails there. Never launch the client. `models_drafts.py` and `armor_drafts.py` hold finished specs with no item yet (`gatewarden` in `armor_drafts.py` shows the newer armour ops and has wings). Move one into your own file to use it; they are only built with `--drafts`.

## What reads well
- Silhouette first. At inventory size only the outline and two or three colours survive. A big head on a short haft reads better than a long thin pole, so keep shafts 1.6 or thicker and heads wide.
- Three values: a dark, a mid and one light or glowing accent. Two blocks of the same brightness side by side merge into a blob. Layer it: a thinner, wider box over a thicker one (an edge on a blade, a band on a haft) gives depth for almost nothing.
- One glow is a focal point. Five are noise. Glass is nearly invisible unless it is stained.
- On armour, break the surface with seams and trim and leave some skin: gaps (short sleeves, an open face, a kilt) give the outline.

# Fx: sprite and mesh effects
`tools/fx.py` writes the sprites, models and item definitions (`python tools/fx.py`, same bytes every run). `com.civilcraft.vfx.Fx` plays them. Colour is 0xRRGGBB, durations are ticks, level or entity comes first, every call returns its `Scene` (already started, inside the cosmetic budget). Try any of them with `/cca vfx fx <name>`, `fx all`, or `fx gallery` for every sprite and mesh on a wall.

## Calls
| Call | What it does |
|---|---|
| `Fx.stack(name, rgb)` | Item showing any sprite or mesh name below, tinted. Use with `Displays.item` for your own pieces |
| `Fx.ring(level, pos, radius, rgb, ticks[, sprite])` | Flat ground ring that grows to `radius` and fades. Sprites: ring_clean ring_cracked ring_dotted ring_double |
| `Fx.circle(level, pos, radius, rgb, ticks)` | Four counter-rotating layers of ground marks that open, spin and fold away |
| `Fx.crack(level, pos, radius, rgb, ticks)` | Cracked ground decal that snaps in and darkens away |
| `Fx.slash(level, pos, yaw, roll, size, rgb, ticks[, sprite])` | Crescent in front of `yaw`, rolled about the facing axis, with a hot core and a jagged afterglow. `size` is its width in blocks. Sprites: slash_heavy slash_thin slash_jagged slash_cross |
| `Fx.bolt(level, from, to, rgb, ticks)` | Jagged lightning of crossed quads, at most 12 pieces, flickering |
| `Fx.beam(level, from, to, rgb, ticks)` | Sustained tube beam with a hot core, a wide sheath and scrolling light |
| `Fx.pillar(level, pos, height, radius, rgb, ticks)` | Spinning column of light that shoots up and narrows away |
| `Fx.orb(level, pos, radius, rgb, ticks)` | Pulsing orb with hard core, soft halo and a turning star. Always faces the viewer |
| `Fx.dome(level, pos, radius, rgb, ticks)` | Hemisphere shield of hex cells with a base ring. Opens, shivers, fades |
| `Fx.burst(level, pos, radius, rgb, count, ticks[, sprite])` | Up to 32 sprites thrown outward in a sphere, slowing and shrinking. Default `spark`; try shard ember feather snowflake |
| `Fx.shards(level, pos, radius, rgb, count, ticks)` | Shards rising from a ring on the ground, turning, shrinking at the top |
| `Fx.comet(level, target, height, rgb, ticks)` | Comet with tail falling on a slant onto `target`, ending in an `impact` |
| `Fx.impact(level, pos, power, rgb)` | Ring, pale ring, flash, rays, smoke, cracks and sparks. `power` 0.3 (tap) to 3 (slam) |
| `Fx.trail(entity, rgb, ticks[, sprite])` | Puffs left behind a moving entity every 2 ticks. Default `orb_soft` |
| `Fx.afterimage(entity, rgb, ticks)` | Pale silhouette in the entity's facing and pose (lying when gliding or swimming) that drifts and fades |
| `Fx.aura(entity, rgb, ticks[, sprite])` | Four sprites orbiting an entity. `ticks` of 0 or less lasts until `scene.stop()` or the entity goes. For armour sets. Default `spark` |
| `Fx.gallery(level, pos)` | Every sprite and mesh on a wall, for checking in game |

## Sprites
Flat, 64 or 128 px, white or grey with alpha. Names for `stack`, `burst`, `trail`, `aura`, `ring` and `slash`.
- Slashes: slash_thin slash_heavy slash_jagged slash_cross
- Rings: ring_clean ring_cracked ring_dotted ring_double halo
- Ground circles: circle_registration circle_ruler circle_dashes circle_sectors crack_decal footprint
- Lightning: bolt_a bolt_b bolt_fork
- Lights: orb_soft orb_core star4 spark ray_burst comet_head comet_tail wisp ember
- Matter: shard feather snowflake chain_link claw_marks bite_arc wing eye figure hex_cell
- Animated strips (2 ticks a frame): flame beam_core portal_swirl aurora glitch_blocks smoke_puff ember
- Screens: scanline_grid glitch_blocks aurora

Meshes, written `<shape>_<sprite>`, unit size 1 block at scale 1 and centred on the display. `cross` is two quads crossed (always readable from the side). `tube8` and `tube16` are open prisms 16 high. `cone` and `dome` are stepped rings. Scale in x and z for width, y for length.
- cross: beam_core flame aurora bolt_a bolt_b orb_soft wisp comet_tail shard figure
- tube8: beam_core aurora scanline_grid bolt_a flame glitch_blocks
- tube16: beam_core aurora flame
- cone: flame beam_core aurora scanline_grid
- dome: hex_cell scanline_grid aurora glitch_blocks

## How alpha behaves
Checked in the 26.3 client. A sprite with any partly transparent pixel is drawn on the blended item sheet: real alpha, ordinary blending (not additive), so soft glows work. A sprite whose pixels are only clear or solid is drawn cut out. The tint multiplies colour, never alpha, and displays have no opacity, so a fade is a darker tint (`FxMath.dim`) plus a shrink. A dark tint reads as smoke, not as glow, so make bright effects by shrinking and keep tints light. Flat quads lying near each other need 0.01 to 0.02 of height between them or they flicker.
