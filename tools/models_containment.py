"""The containment batch: a weapon and a relic for each of the seven specimens.

Held things stand upright: X runs across the flat of the item, Y from pommel to tip, Z through it.
"""

from models import *  # noqa: F401,F403

# CRD-001
battleaxe('plot_hammer', 'cobblestone', 'stripped_spruce_log', 'iron_block', accent='moss_block', length=26, size=1.2, style='hammer')
charm('plot_marker', 'stone_bricks', 'iron_block', accent='moss_block', style='tag')

# CRD-004
sword('sump_gaff', 'slime_block', 'stripped_dark_oak_log', 'iron_block', accent='lime_concrete', length=24, width=2.4, style='rapier', guard='disc')


@model('specimen_jar', kind='block')
def specimen_jar(m):
    m.box(4.6, 2.6, 4.6, 11.4, 9.6, 11.4, 'lime_stained_glass')
    m.box(5.4, 3, 5.4, 7.4, 5, 7.4, 'green_concrete').box(8.6, 4, 8.6, 10.6, 6, 10.6, 'purple_concrete')
    m.box(8.6, 6.3, 5.4, 10.2, 7.9, 7, 'bone_block_side').box(5.4, 6.5, 8.8, 7, 8.1, 10.4, 'slime_block')
    m.box(4, 2, 4, 12, 12, 12, 'glass')
    m.box(3.6, 12, 3.6, 12.4, 13.6, 12.4, 'iron_block')
    m.box(6.8, 13.6, 6.8, 9.2, 14.6, 9.2, 'netherite_block')
    m.box(5.4, 5, 3.8, 10.6, 8.2, 4, 'white_concrete').box(5.4, 7.2, 3.7, 10.6, 7.7, 3.9, 'red_concrete')
    m.box(6, 5.8, 3.7, 9.2, 6.2, 3.9, 'gray_concrete')
    m.box(3.8, 1.2, 3.8, 12.2, 2, 12.2, 'iron_block')


# CRD-002
bow('drawthread_bow', 'stripped_dark_oak_log', 'white_wool', 'iron_block', accent='purple_concrete', length=34, style='long')
charm('cocoon_pin', 'white_wool', 'iron_block', accent='purple_concrete', style='knot')

# CRD-003
dagger('rib_shiv', 'bone_block_side', 'brown_wool', 'iron_block', accent='bone_block_top', length=12, style='curved')
plate('muster_roll', 'bone_block_top', trim='brown_wool', accent='black_concrete', style='sheet')

# CRD-005
staff('anchor_staff', 'purple_concrete', 'stripped_dark_oak_log', 'netherite_block', glow='crying_obsidian', length=36, style='ring')
orb('fixing_lens', 'purple_stained_glass', trim='netherite_block', glow='crying_obsidian', size=9, style='ringed')

# CRD-007
sword('collectors_sabre', 'gold_block', 'red_wool', 'netherite_block', accent='raw_gold_block', length=24, width=3, style='curved', guard='wings')
case('tithe_ledger', 'gold_block', 'netherite_block', accent='red_concrete', style='box')

# CRD-006
battleaxe('hush_maul', 'sculk', 'stripped_dark_oak_log', 'netherite_block', glow='sculk', length=30, size=1.4, style='hammer')
orb('tuning_fork', 'sculk', trim='netherite_block', glow='sculk', size=8, style='stand')
