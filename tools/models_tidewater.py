"""The tidewater batch: a coat of sea cactus, two rods, a knife and three things a fisher keeps."""

from models import case, dagger, fishing_rod, icons, model, orb, vial  # noqa: F401


@model('wrackline_rod', grip=(8, -1), scale=0.75)
def wrackline_rod(m):
    m.path([(8, -6), (8, 8), (8.5, 17), (9.8, 24.5), (11.6, 31)], 1.6, 1.6, 'dark_prismarine', taper=0.45)
    m.rod(8, -5, 2, 2.1, 'dried_kelp_side')
    m.rod(8, -6.6, -5.6, 2.4, 'prismarine_bricks')
    for y in (3.4, 11, 18):
        m.rod(8.1 + (y - 3.4) * 0.03, y, y + 0.8, 2.2, 'prismarine_bricks')
    m.box(9, 3.6, 6.4, 12, 6.8, 9.6, 'copper_block').box(9.4, 4.2, 5.9, 11.6, 6.2, 10.1, 'cut_copper')
    m.box(12, 4.7, 7.4, 13.4, 5.7, 8.6, 'iron_block').box(13, 3.4, 7.4, 14, 5.7, 8.6, 'iron_block')
    m.slab(11.55, 26, 11.85, 31, 0.3, 'white_wool')
    m.gem(11.7, 25, 1.9, 1.7, 'sea_lantern', glow=True)
    m.box(7, 13.2, 7, 7.7, 14.2, 8, 'dead_tube_coral_block').box(8.7, 8.4, 8, 9.5, 9.4, 9, 'dead_tube_coral_block')
    m.bar(11.7, 24, 12.6, 22.4, 0.5, 0.5, 'iron_block')


fishing_rod('deadwater_rod', 'blackstone', 'dark_oak_log', 'gray_concrete', accent='dead_brain_coral_block', glow='soul_lantern', style='reel')
dagger('gutting_knife', 'iron_block', 'stripped_spruce_log', 'copper_block', accent='quartz_block_side', length=12, style='curved')
case('bait_tin', 'iron_block', 'light_gray_concrete', accent='dirt', style='box')
vial('brine_flask', 'prismarine_bricks', 'cut_copper', accent='sea_lantern', style='flask', glass='light_blue_stained_glass')
orb('wrack_lantern', 'light_blue_stained_glass', trim='dark_prismarine', glow='sea_lantern', size=9, style='stand')

icons('spinecoat', main='cactus_side', trim='sand', dark='green_concrete', accent='pink_concrete', helm='cap', top='stem', arms='short', front='buttons', legs='kilt', boots='shoes')
