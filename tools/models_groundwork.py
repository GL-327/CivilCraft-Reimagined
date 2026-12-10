"""The groundwork batch: armour, blades and tools cut from plain blocks, a few charms kept for luck and the field supplies.

Held things stand upright: X runs across the flat of the item, Y from pommel to tip, Z through it.
"""

from models import bow, case, charm, dagger, battleaxe, hoe, icons, pickaxe, plate, shard, shovel, sword, toolaxe, vial  # noqa: F401

# Armour icons, one line a set.
icons('blackglass', main='obsidian', trim='crying_obsidian', dark='blackstone', accent='amethyst_block', helm='helm', face='slit', top='ridge',
      arms='pads', front='plate', legs='full', boots='boots')
icons('dunecut', main='sandstone', trim='cut_sandstone', dark='clay_brown', accent='cloth_orange', helm='hood', face='open', top='tuft',
      arms='short', front='sash', legs='wraps', boots='sandals')
icons('kettleplate', main='copper_block', trim='brass', dark='dark_iron', accent='copper_patina', helm='cap', face='tee', top='stem',
      arms='pads', front='buttons', legs='full', boots='boots')
icons('snowpack', main='snow', trim='cloth_grey', dark='ice_deep', accent='ice', helm='hood', face='open', top='tuft', arms='sleeves',
      front='buttons', legs='full', boots='tall')
icons('mossback', main='moss_block', trim='mossy_cobblestone', dark='wood_dark_oak', accent='glow_lichen', helm='hood', face='open', top='tuft',
      arms='short', front='sash', legs='kilt', boots='shoes')
icons('sporecap', main='enamel_red', trim='bone', dark='clay_brown', accent='enamel_white', helm='hat',
      face='open', top='stem', arms='pads', front='buttons', legs='full', boots='shoes')
icons('thatchwork', main='hay_block_side', trim='wood_oak', dark='leather_brown', accent='cloth_red', helm='hat', face='open', top='tuft',
      arms='short', front='sash', legs='wraps', boots='shoes')
icons('dripspike', main='clay_brown', trim='tuff', dark='deepslate', accent='calcite', helm='helm', face='tee', top='horns',
      arms='pads', front='ribs', legs='full', boots='boots')
icons('chime', main='amethyst_block', trim='copper_block', dark='crystal_amethyst', accent='calcite', lit='end_rod', helm='cap', face='open',
      top='crest', arms='straps', front='core', legs='kilt', boots='shoes')

# Weapons.
sword('blackglass_edge', 'obsidian', 'wrap_black', 'crying_obsidian', accent='amethyst_block', length=22, width=3.2, style='broad', guard='wings')
sword('dune_scimitar', 'sandstone', 'leather_tan', 'cut_sandstone', accent='gold', length=22, width=3, style='curved', guard='disc')
sword('chime_blade', 'amethyst_block', 'wrap_brown', 'copper_block', accent='calcite', glow='end_rod', length=21, width=2.6, style='rapier', guard='bar')
battleaxe('kettle_axe', 'copper_block', 'stripped_oak_log', 'copper_patina', accent='brass', length=26, size=1.1, style='single')
battleaxe('moss_maul', 'mossy_cobblestone', 'oak_log', 'moss_block', accent='glow_lichen', length=26, size=1.2, style='hammer')
dagger('icicle_shiv', 'ice', 'cloth_grey', 'snow', accent='blue_ice', length=11, style='leaf')
dagger('dripstone_point', 'clay_brown', 'wrap_brown', 'tuff', accent='calcite', length=12, style='straight', guard='none')
bow('copperline_bow', 'stripped_spruce_log', 'leather_brown', 'copper_block', accent='copper_patina', length=34, style='recurve')
bow('floe_bow', 'stripped_birch_log', 'cloth_grey', 'snow', accent='ice', length=34, style='curved')

# Tools.
pickaxe('kettle_pick', 'copper_block', 'stripped_oak_log', 'brass', accent='copper_patina', length=22, style='curved')
pickaxe('blackglass_pick', 'obsidian', 'wood_dark_oak', 'crying_obsidian', accent='amethyst_block', length=22, style='straight')
shovel('dune_spade', 'sandstone', 'stripped_oak_log', 'cut_sandstone', style='spade')
shovel('drift_shovel', 'snow', 'stripped_birch_log', 'cloth_grey', accent='ice', style='scoop')
toolaxe('kettle_hatchet', 'copper_block', 'stripped_oak_log', 'leather_brown', accent='copper_patina', style='hatchet')
toolaxe('moss_hatchet', 'mossy_cobblestone', 'oak_log', 'moss_block', style='broad')
hoe('thatchers_hook', 'copper_block', 'stripped_birch_log', 'hay_block_side', accent='brass', style='sickle')
hoe('kettle_hoe', 'copper_block', 'stripped_oak_log', 'leather_brown', accent='copper_patina', style='hoe')

# Charms kept for luck.
charm('whittled_charm', 'stripped_oak_log', 'wrap_cord', accent='oak_log', style='knot')
charm('river_stone', 'stone_polished', 'wrap_cord', accent='slate', style='disc')
charm('copper_band', 'copper_block', 'copper_patina', accent='brass', style='disc')
charm('gull_feather', 'feather_white', 'wrap_cord', accent='cloth_grey', style='tooth')
vial('pocket_sandglass', 'sand', 'copper_block', accent='brass', style='tall', glass='glass')
case('seed_tin', 'copper_patina', 'copper_block', accent='hay_block_side', style='box')
plate('bark_tally', 'oak_log', trim='stripped_oak_log', accent='wood_dark_oak', style='sheet')
charm('bobber_charm', 'enamel_red', 'enamel_white', accent='wrap_cord', style='tag')

# Field supplies.
plate('field_bread', 'leather_tan', trim='clay_brown', accent='clay_yellow', style='ingot')
case('moss_poultice', 'moss_block', 'cloth_white', accent='wrap_cord', style='satchel')
vial('grit_salve', 'clay_brown', 'oak_planks', accent='sand', style='round')
vial('pine_tea', 'clay_green', 'spruce_planks', accent='spruce_leaves', style='flask')
shard('seam_candle', 'honeycomb_block', trim='brass', glow='shroomlight', count=1, style='splinter')
vial('glow_jar', 'glow_lichen', 'copper_block', glow='verdant_froglight', style='round', glass='glass')
dagger('breathing_reed', 'bamboo_block', 'wrap_cord', 'stripped_bamboo_block', length=10, style='straight', guard='none')
case('down_pouch', 'feather_white', 'leather_tan', accent='wrap_cord', style='satchel')
