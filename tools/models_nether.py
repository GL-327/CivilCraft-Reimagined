"""The nether batch: what comes off the things that live in the heat, and what is made from it.

Held things stand upright: X runs across the flat of the item, Y from pommel to tip, Z through it.
"""

from models import *  # noqa: F401,F403


icons('kilnplate', main='nether_brick', trim='blackstone', dark='coal', accent='brass', lit='magma',
      helm='helm', face='slit', top='ridge', arms='pads', front='core', legs='full', boots='tall')
icons('soulwick', main='cloth_black', trim='bone', dark='coal', accent='cloth_cyan', lit='energy_blue',
      helm='hood', face='open', top='lamp', arms='sleeves', front='sash', legs='kilt', boots='shoes')
icons('warpstride', main='chitin_teal', trim='wood_warped', dark='void_matter', accent='crystal_amethyst', lit='energy_magenta',
      helm='cap', face='tee', top='horns', arms='straps', front='ribs', legs='wraps', boots='boots')

shard('kiln_scale', 'scale_red', trim='blackstone', glow='magma', count=3, style='splinter')
plate('soul_ash', 'coal', trim='bone', accent='cloth_cyan', glow='energy_blue', style='scrap')
shard('warp_filament', 'chitin_teal', trim='void_matter', glow='energy_magenta', count=4, style='crystal')
charm('razor_tusk', 'bone', 'leather_dark', accent='rusted', style='tooth')
orb('furnace_core', 'basalt', trim='brass', glow='magma', size=8, style='ringed')
orb('kiln_heart', 'obsidian', trim='gold', glow='energy_red', size=10, style='stand')

sword('kiln_cleaver', 'nether_brick', 'wrap_black', 'brass', accent='scale_red', glow='magma', length=24, width=4.2, style='cleaver', guard='bar')
staff('soulwick_staff', 'bone', 'wood_charred', 'silver', glow='energy_blue', length=36, style='ring')
battleaxe('basalt_maul', 'basalt', 'wood_crimson', 'blackstone', glow='magma', length=30, size=1.35, style='hammer')
dagger('warp_fang', 'chitin_teal', 'wrap_black', 'void_matter', accent='crystal_amethyst', glow='energy_magenta', length=12, style='curved')
# A straight sword cut long and thin: the word lance in its name gives it the polearm hold and the stab.
sword('tusk_lance', 'bone', 'wood_crimson', 'dark_iron', accent='rusted', length=24, width=2.0, style='straight', guard='disc')
pickaxe('furnace_pick', 'netherite', 'wood_crimson', 'brass', accent='scale_red', glow='magma', length=24, style='mattock')

charm('coolant_coil', 'copper', 'wrap_cord', accent='ice', glow='energy_blue', style='knot')
charm('bastion_seal', 'gold', 'leather_red', accent='blackstone', style='disc')
charm('ash_veil', 'cloth_grey', 'wrap_cord', accent='coal', glow='energy_blue', style='tag')
vial('coolant_flask', 'ice', 'copper', accent='enamel_light_blue', style='flask')
case('kiln_summons', 'nether_brick', 'brass', accent='enamel_red', glow='magma', style='crate')
