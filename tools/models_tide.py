"""The tide kit: oilskin, rope and brass that has been wet for years. Materials, the Slackwater set, five weapons and tools,
the Tide Table and the Tide Bell.

Held things stand upright: X runs across the flat of the item, Y from pommel to tip, Z through it.
"""

from models import *  # noqa: F401,F403


icons('slackwater', main='cloth_yellow', trim='cloth_blue', dark='cloth_blue', accent='brass',
      helm='hat', face='open', top='tuft', arms='sleeves', front='sash', legs='full', boots='tall')

shard('tide_glass', 'glass_blue', trim='enamel_white', glow='energy_blue', count=1, style='crystal')
vial('slack_water', 'prismarine', trim='wrap_cord', accent='glass_blue', style='flask')
charm('wrack_line', 'moss', 'wrap_cord', accent='leaf', style='knot')
charm('harbour_rope', 'wrap_cord', 'wrap_brown', accent='wood_oak', style='tag')
plate('cracked_bell', 'bronze', trim='copper', accent='brass', style='scrap')

sword('boat_hook', 'steel', 'wood_oak', 'riveted_iron', accent='steel', length=26, width=1.6, style='curved', guard='none')
battleaxe('bollard_maul', 'wood_dark_oak', 'wrap_cord', 'riveted_iron', accent='steel', length=24, size=1.2, style='hammer')
bow('lead_line', 'wood_oak', 'wrap_cord', 'steel', accent='riveted_iron', length=32, style='recurve', string='wrap_cord')
sword('breaker_cutlass', 'steel', 'wood_dark_oak', 'brass', accent='glass_blue', length=22, width=3.2, style='curved', guard='disc')
staff('bilge_pump', 'brass', 'wood_oak', 'riveted_iron', accent='copper', length=26, style='crook')

charm('tide_table', 'glass_blue', 'wrap_cord', accent='enamel_white', glow='energy_blue', style='tag')
orb('tide_bell', 'brass', trim='bronze', accent='copper', size=6, style='ringed')
