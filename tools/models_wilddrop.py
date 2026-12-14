"""Own models for three wild drop weapons that used to share a hand made model: the Withered Claymore, the Riftstep Blade and
the Cinder Halberd. Point each item's model at its own id (WildDropGear.java)."""

from models import *  # noqa: F403

# A broad black claymore. The wither is in the stone: a blackstone blade with a bone crossguard and a soul light in the pommel.
sword('withered_greatsword', 'obsidian', 'blackstone', 'bone_block_side', accent='blackstone', glow='sea_lantern',
      length=26, width=7, style='broad', guard='wings')

# A straight light blade of amethyst with a gold disc guard: the blink is in the crystal.
sword('riftstep_blade', 'amethyst_block', 'stripped_dark_oak_log', 'gold_block', accent='purpur_block', glow='end_rod',
      length=25, width=2.6, style='straight', guard='disc')


@model('cinder_halberd', grip=(8, 3))
def cinder_halberd(m):
    # A banded dark oak haft, a leaf spear tip, a swept axe blade on one side with a glowing edge and a back spike on the other.
    haft(m, -10, 19, 1.8, 'dark_oak_log', 'brown_wool', [(-2, 4)], bands=(9, 15), band='iron_block')
    m.rod(8, 18.6, 20, 2.4, 'gold_block')
    m.blade(20, 31, 3.2, 0.8, 1.1, 'iron_block', steps=6, edge='gold_block')
    m.ribbon([(9, 20.5), (12.5, 22.5), (14.6, 26), (13, 30)], 3.4, 1.4, 1.2, 'iron_block', edge='magma', edge_width=0.7)
    m.spike(7.2, 22, 3, 24.5, 1.8, 'iron_block')
    m.gem(8, -11.4, 2.2, 1.8, 'brown_wool')


# The wild drop gear below used to wear models made for other items (a charm on a pike's picture and so on). Each has its own now.
@model('abyssal_trident_spear', grip=(8, 3))
def abyssal_trident_spear(m):
    # A three pronged deep water pike: a dark wet haft, scale blue prongs and a coral binding where they meet the haft.
    haft(m, -10, 18, 1.8, 'wood_dark_oak', 'wrap_cord', [(-2, 4)], bands=(9, 14), band='prismarine_dark')
    m.rod(8, 17.6, 19.8, 2.8, 'coral_blue')
    m.blade(19.8, 31, 2.6, 0.8, 1.0, 'scale_blue', steps=6, edge='prismarine')
    m.spike(6.8, 19.5, 4, 28, 1.3, 'scale_blue')
    m.spike(9.2, 19.5, 12, 28, 1.3, 'scale_blue')
    m.gem(8, -11.4, 2.2, 1.8, 'prismarine_dark')


@model('marrow_spear', grip=(8, 3))
def marrow_spear(m):
    # A spear of long bones lashed end to end with a cracked bone head and red cord.
    haft(m, -10, 18, 1.7, 'bone', 'wrap_red', [(-2, 4), (9, 10.5)])
    m.rod(8, 17.6, 19.2, 2.5, 'wrap_black')
    m.blade(19.2, 31, 3.4, 0.9, 1.1, 'bone', steps=6, edge='fossil')
    m.slab(6.4, 19.2, 9.6, 22, 1.4, 'bone')
    m.gem(8, -11.4, 2.2, 1.8, 'bone')


battleaxe('blast_hammer', 'steel', 'wood_charred', 'dark_iron', accent='rusted', glow='magma', length=24, size=1.1, style='hammer')
dagger('chitin_fang_dagger', 'chitin', 'leather_dark', 'brass', accent='scale_green', length=12, style='curved')
bow('frostbite_bow', 'ice_deep', 'wood_spruce', 'steel', accent='ice', glow='sea_lantern', length=34, style='recurve')
fishing_rod('grappling_hook', 'chitin', 'wood_bamboo', 'wrap_cord', length=30, style='plain')
fishing_rod('hookshot_launcher', 'copper', 'dark_iron', 'brass', glow='sea_lantern', length=34, style='reel')
staff('stormcaller_staff', 'crystal_blue', 'wood_dark_oak', 'steel', glow='sea_lantern', length=36, style='fork')
orb('abyssal_pearl_charm', 'prismarine_dark', trim='silver', glow='sea_lantern', size=7, style='ringed')
charm('apex_tooth_charm', 'bone', 'wrap_brown', accent='wrap_red', style='tooth')
charm('ember_heart_charm', 'magma', 'copper', glow='magma', style='tag')
charm('primal_crest_charm', 'gold', 'leather_dark', accent='crystal_ruby', style='disc')
charm('wayfarer_charm', 'copper_patina', 'wrap_cord', accent='leather_tan', style='knot')
orb('field_waystone', 'stone_polished', trim='dark_iron', glow='sea_lantern', size=10, style='stand')

# Their own inventory pictures (the worn textures stay the whitebird and hermes ones).
icons('skyglider', pieces=('chestplate',), names={'chestplate': 'skyglider_cloak'}, main='cloth_blue', trim='silver', dark='feather_white',
      accent='crystal_blue', lit='energy_blue', arms='straps', front='sash', back='pack')
icons('stride', pieces=('boots',), names={'boots': 'stride_boots'}, main='leather_tan', trim='brass', dark='leather_dark',
      accent='crystal_emerald', boots='tall')
