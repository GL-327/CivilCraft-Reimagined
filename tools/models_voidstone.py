"""The voidstone batch: rock, scale and metal from before the copy took shape, and what is made from them.

Held things stand upright: X runs across the flat of the item, Y from pommel to tip, Z through it.
"""

from models import *  # noqa: F401,F403

shard('voidstone', 'deepslate', trim='blackstone', accent='smooth_basalt', glow='amethyst_block', count=3, style='splinter')
plate('slag_scale', 'basalt_side', trim='blackstone', accent='orange_concrete', glow='magma', style='scrap')
plate('lode_ingot', 'polished_deepslate', trim='iron_block', accent='light_blue_concrete', style='ingot')

icons('slagscale', main='smooth_basalt', trim='blackstone', dark='black_concrete', accent='orange_concrete', lit='magma',
      helm='helm', face='slit', top='ridge', arms='pads', front='plate', legs='full', boots='boots')

pickaxe('slag_pick', 'blackstone', 'spruce_planks', 'copper_block', accent='orange_concrete', length=22, style='curved')
shovel('lode_spade', 'polished_deepslate', 'dark_oak_planks', 'iron_block', accent='light_blue_concrete', style='square')
pickaxe('black_pick', 'smooth_basalt', 'stripped_dark_oak_log', 'netherite_block', accent='purple_concrete', glow='amethyst_block', length=24, style='mattock')

dagger('lode_knife', 'polished_deepslate', 'gray_wool', 'iron_block', accent='light_blue_concrete', length=11, style='leaf')
battleaxe('slag_maul', 'basalt_side', 'stripped_dark_oak_log', 'blackstone', glow='magma', length=28, size=1.3, style='hammer')
sword('hollow_blade', 'deepslate', 'black_wool', 'netherite_block', accent='purple_concrete', glow='amethyst_block', length=24, width=3.4, style='broad', guard='wings')
staff('seam_staff', 'amethyst_block', 'stripped_dark_oak_log', 'netherite_block', glow='crying_obsidian', length=36, style='crystal')
