"""The sun kit: brass plate, smoked glass and a shadow with nothing to cast it. Materials, the Gnomon set, five weapons and
tools, the Kept Shadow and the Noon Glass.

Held things stand upright: X runs across the flat of the item, Y from pommel to tip, Z through it.
"""

from models import *  # noqa: F401,F403


icons('gnomon', main='brass', trim='gold', dark='leather_dark', accent='glass_smoke',
      helm='helm', face='slit', top='ridge', arms='pads', front='plate', legs='kilt', boots='sandals')

plate('noon_brass', 'brass', trim='gold', accent='energy_amber', style='ingot')
shard('smoked_glass', 'glass_smoke', count=2, style='crystal')
plate('second_shadow', 'blackstone', trim='wrap_black', accent='deepslate', style='sheet')
plate('dial_plate', 'copper', trim='brass', accent='stone_polished', style='disc')

staff('burning_glass', 'glass_amber', 'wood_oak', 'brass', accent='copper', glow='energy_amber', length=34, style='ring')
dagger('style_dagger', 'brass', 'wrap_black', 'gold', accent='copper', length=12, style='leaf')
sword('hour_hand', 'brass', 'wrap_black', 'gold', accent='enamel_white', length=26, width=2.4, style='straight', guard='disc')
bow('sunset_bow', 'copper', 'wood_spruce', 'gold', accent='energy_amber', length=34, style='long', string='wrap_cord')

orb('sun_compass', 'brass', trim='gold', accent='glass_smoke', size=8, style='stand')
charm('second_shadow_charm', 'brass', 'wrap_black', accent='blackstone', style='disc')
orb('noon_glass', 'glass_smoke', trim='brass', size=8, style='ringed')
