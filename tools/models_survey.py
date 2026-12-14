"""The survey kit: brass and cord, a level and a line. Materials, the Chainman set, five weapons and tools, the Theodolite and the Bench Stone.

Held things stand upright: X runs across the flat of the item, Y from pommel to tip, Z through it.
"""

from models import *  # noqa: F401,F403


icons('chainman', main='cloth_orange', trim='brass', dark='leather_dark', accent='steel',
      helm='cap', face='open', top='ridge', arms='sleeves', front='buttons', legs='full', boots='boots')

shard('datum_pin', 'brass', trim='gold', glow='energy_amber', count=1, style='splinter')
plate('peg_brass', 'brass', trim='copper', accent='steel', style='disc')
charm('plumb_line', 'brass', 'wrap_cord', accent='copper', style='tag')
charm('survey_chain', 'steel', 'brass', accent='riveted_iron', style='knot')

staff('sighting_rod', 'brass', 'wood_oak', 'steel', accent='enamel_red', length=36, style='fork')
sword('gunters_chain', 'steel', 'wrap_cord', 'brass', accent='copper', length=24, width=2.4, style='rapier', guard='disc')
dagger('plumb_bob', 'brass', 'wrap_cord', 'steel', accent='copper', length=11, style='leaf')
# A long thin sword banded red and white: the word pole in its name is enough for the polearm hold.
sword('ranging_pole', 'enamel_red', 'enamel_white', 'steel', accent='enamel_white', length=24, width=1.8, style='straight', guard='none')
battleaxe('peg_mallet', 'steel', 'wood_oak', 'brass', accent='copper', length=26, size=1.1, style='hammer')

orb('theodolite', 'brass', trim='steel', accent='glass_blue', size=8, style='stand')
plate('bench_stone', 'stone', trim='brass', accent='stone_polished', style='sheet')
