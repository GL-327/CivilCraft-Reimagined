"""The End batch: what the unpoured ground and its anchors shed, and what is made from it.

Held things stand upright: X runs across the flat of the item, Y from pommel to tip, Z through it. Colours are end stone and
purpur for the ground, amethyst and magenta light for what leaks through, dark iron and brass for the anchors.
"""

from models import *  # noqa: F401,F403


icons('chorusgrown', main='cloth_purple', trim='purpur', dark='cloth_black', accent='cloth_pink', lit='energy_magenta',
      helm='hood', face='open', top='tuft', arms='sleeves', front='sash', legs='kilt', boots='shoes')
icons('voidcaller', main='cloth_black', trim='crystal_amethyst', dark='void_matter', accent='cloth_blue', lit='energy_white',
      helm='hat', face='slit', top='lamp', arms='straps', front='core', legs='wraps', boots='tall')
icons('plugwarden', main='scale_black', trim='brass', dark='obsidian', accent='crystal_amethyst', lit='energy_magenta',
      helm='helm', face='tee', top='horns', arms='pads', front='plate', legs='full', boots='boots')

shard('hollow_shard', 'glass_purple', trim='void_matter', glow='energy_magenta', count=3, style='crystal')
shard('chorus_pith', 'purpur', trim='wrap_cord', glow='energy_magenta', count=4, style='splinter')
plate('anchor_bolt', 'dark_iron', trim='silver', accent='brass', style='ingot')
plate('seam_glass', 'glass', trim='end_stone', accent='glass_purple', glow='energy_white', style='sheet')
plate('plug_scale', 'scale_black', trim='brass', accent='crystal_amethyst', glow='energy_magenta', style='disc')
orb('plug_heart', 'obsidian', trim='crystal_amethyst', glow='energy_magenta', size=10, style='stand')
plate('anchorsteel', 'blued_steel', trim='silver', accent='crystal_amethyst', style='ingot')

dagger('chorus_thorn', 'purpur', 'wrap_black', 'crystal_amethyst', accent='cloth_pink', glow='energy_magenta', length=13, style='curved')
battleaxe('anchor_maul', 'purpur', 'wood_charred', 'dark_iron', glow='energy_magenta', length=30, size=1.35, style='hammer')
pickaxe('seamfinders_pick', 'glass_purple', 'wood_dark_oak', 'brass', accent='end_stone', glow='energy_white', length=24, style='curved')

charm('tether_line', 'wrap_cord', 'leather_dark', accent='brass', glow='energy_magenta', style='knot')
charm('plug_seal', 'scale_black', 'leather_dark', accent='brass', glow='energy_magenta', style='disc')
vial('tether_flask', 'glass_purple', 'brass', accent='enamel_purple', style='flask')
orb('wrights_summons', 'end_stone', trim='brass', glow='energy_magenta', size=7, style='ringed')


@model('seal_breaker', grip=(8, 2))
def seal_breaker(m):
    """A greatsword that is mostly a gap: two plates of dark blade with a lit seam between them and a brass cross."""
    haft(m, -3, 8, 1.9, 'leather_dark', 'wrap_black', [(-1, 6)], cap='brass')
    m.box(4.2, 8, 6.6, 11.8, 9.6, 9.4, 'brass')
    m.box(6.4, 9.6, 7, 9.6, 12, 9, 'dark_iron')
    m.blade(12, 27, 2.4, 0.6, 1.4, 'blued_steel', steps=6, cx=6.6, edge='silver')
    m.blade(12, 27, 2.4, 0.6, 1.4, 'blued_steel', steps=6, cx=9.4, edge='silver')
    m.box(7.6, 12, 7.3, 8.4, 26, 8.7, 'energy_magenta', glow=True)
    m.crystal(8, 27, 30, 0.9, 'crystal_amethyst', tip=0.2)


@model('hollow_lantern', grip=(8, 0))
def hollow_lantern(m):
    """A staff topped with a cage of anchor bolts round a light that is not there."""
    haft(m, -4, 17, 1.8, 'wood_charred', 'wrap_black', [(2, 8)], cap='brass')
    m.ring(8, 22, 5, 1.1, 1.4, 'dark_iron', 10)
    m.ring(8, 22, 5, 1.1, 1.4, 'dark_iron', 10, plane='yz')
    m.ring(8, 22, 3.6, 0.9, 1.0, 'brass', 8, plane='xz')
    m.crystal(8, 19, 25, 1.5, 'energy_white', facets=4, glow=True)
    m.spike(8, 27, 8, 31, 2.0, 'dark_iron', 1.6, 4)


@model('anchor_pike', grip=(8, 0))
def anchor_pike(m):
    """A long haft with a bolt for a head: a broad dark leaf, a brass collar and two short barbs that hold what it enters."""
    haft(m, -6, 22, 1.8, 'wood_warped', 'wrap_black', [(-2, 4), (12, 16)], cap='brass')
    m.box(6.2, 22, 6.6, 9.8, 23.6, 9.4, 'brass')
    m.blade(23.6, 31, 2.6, 0.5, 1.6, 'dark_iron', steps=5, edge='silver')
    m.box(7.6, 24, 7.3, 8.4, 29, 8.7, 'energy_magenta', glow=True)
    m.spike(8, 24, 4.6, 21.5, 1.4, 'dark_iron', 1.6, 3)
    m.spike(8, 24, 11.4, 21.5, 1.4, 'dark_iron', 1.6, 3)


@model('wrights_nail', kind='block')
def wrights_nail(m):
    """A long nail lying across the cube, with a flat head and a lit point."""
    m.bar(3, 3, 11, 11, 1.6, 1.6, 'dark_iron')
    m.bar(11, 11, 13.5, 13.5, 1.2, 1.2, 'energy_magenta', glow=True)
    m.bar(1.5, 1.5, 3.5, 3.5, 3.6, 1.8, 'brass')
    m.box(2.8, 2.8, 7.4, 4.4, 4.4, 8.6, 'crystal_amethyst')
