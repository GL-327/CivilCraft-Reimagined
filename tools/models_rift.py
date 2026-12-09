"""Rift gear: what comes through from copies further down, a little wrong in the shape, and what a Nemesis kept.

Held things stand upright: X runs across the flat of the item, Y from pommel to tip, Z through it.
"""

from models import bow, charm, fishing_rod, haft, icons, model, pickaxe, staff, sword, toolaxe  # noqa: F401


@model('grudgebearer', grip=(8, 0.5))
def grudgebearer(m):
    haft(m, -3, 4, 1.7, 'red_wool', 'black_wool', [(-2, -1.2), (0, 0.8), (2, 2.8)])
    m.gem(8, -4.2, 2.4, 1.8, 'netherite_block')
    m.slab(4, 4, 12, 5.3, 2.1, 'netherite_block')
    m.bar(4.2, 4.6, 2.8, 2.4, 1.2, 1.5, 'netherite_block').bar(11.8, 4.6, 13.2, 2.4, 1.2, 1.5, 'netherite_block')
    m.gem(8, 4.7, 1.9, 2.7, 'redstone_block', glow=True)
    m.slab(6.6, 5.3, 9.4, 10, 1.0, 'iron_block').slab(7.1, 10, 9.4, 14, 1.0, 'iron_block')
    m.slab(6.6, 14, 8.9, 19, 1.0, 'iron_block').slab(6.9, 19, 9.2, 23, 1.0, 'iron_block')
    m.slab(7.1, 23, 8.9, 25.2, 1.0, 'iron_block').slab(7.5, 25.2, 8.5, 26.8, 0.9, 'iron_block')
    m.slab(7.6, 6, 8.4, 22.4, 1.25, 'red_nether_bricks')
    for a, b in ((5.3, 10), (14, 19)):
        m.slab(6.3, a, 6.9, b, 0.6, 'netherite_block')
    m.slab(9.1, 10, 9.7, 14, 0.6, 'netherite_block').slab(8.9, 19, 9.5, 23, 0.6, 'netherite_block')
    m.bar(9.4, 3.2, 11.6, 0.6, 0.5, 0.5, 'red_wool', zc=9.2).bar(9.6, 3.2, 10.4, -0.6, 0.5, 0.5, 'red_wool', zc=9.2)


toolaxe('crooked_hatchet', 'polished_blackstone', 'warped_stem', 'purpur_block', accent='amethyst_block', style='hatchet', size=1.1)
sword('inside_sabre', 'end_stone', 'crimson_stem', 'purpur_block', accent='magenta_concrete', length=22, width=3, style='curved', guard='disc')
fishing_rod('dry_rod', 'warped_stem', 'purple_wool', 'purpur_block', glow='end_rod', style='reel')
pickaxe('overlong_pick', 'calcite', 'warped_stem', 'purpur_block', accent='amethyst_block', length=28, style='straight')
bow('fogged_bow', 'smooth_basalt', 'purple_wool', 'purpur_block', accent='magenta_concrete', length=34, style='recurve')
charm('kept_locket', 'gold_block', 'red_wool', accent='white_concrete', style='disc')
staff('hollow_staff', 'crying_obsidian', 'warped_stem', 'purpur_block', glow='pearlescent_froglight_side', length=34, style='crystal')

icons('farwalker', main='white_concrete', trim='gray_concrete', dark='black_concrete', accent='purple_concrete', lit='amethyst_block', helm='helm', face='none',
      top='ridge', arms='sleeves', front='core', back='pack', legs='full', boots='boots')
