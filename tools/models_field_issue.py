"""Field issue: the kit MFLUX handed out, and what was pulled off the powered armour of the later Divisions.

Held things stand upright: X runs across the flat of the item, Y from pommel to tip, Z through it.
"""

from models import haft, icons, model, staff, sword  # noqa: F401


@model('field_knife', grip=(8, 1.5))
def field_knife(m):
    haft(m, -2, 5, 1.8, 'black_wool', 'gray_wool', [(-1, -0.3), (0.7, 1.4), (2.4, 3.1)])
    m.rod(8, -3.3, -2, 2.1, 'iron_block')
    m.slab(7.6, -1.7, 8.4, -0.9, 2.2, 'orange_concrete')
    m.slab(5.6, 5, 10.4, 6.1, 2.3, 'iron_block').slab(5.2, 4.4, 6, 5.4, 1.6, 'iron_block')
    m.slab(6.9, 6.1, 9.1, 15, 0.9, 'iron_block')
    m.slab(6.9, 15, 8.6, 16.8, 0.9, 'iron_block').slab(6.9, 16.8, 7.9, 18.3, 0.9, 'iron_block')
    m.slab(8.9, 6.1, 9.5, 15, 0.45, 'quartz_block_side').slab(8.4, 15, 8.9, 16.8, 0.45, 'quartz_block_side')
    m.slab(7.4, 7, 8.1, 14, 1.15, 'light_gray_concrete')
    for y in (7, 8.2, 9.4):
        m.slab(6.5, y, 7, y + 0.6, 1.0, 'gray_concrete')


@model('pry_bar', grip=(8, 2))
def pry_bar(m):
    m.rod(8, -5, 19, 1.5, 'orange_concrete')
    m.rod(8, -1, 5.5, 1.9, 'black_wool')
    m.rod(8, -6.6, -5, 1.5, 'iron_block')
    m.slab(7, -8.4, 9, -6.6, 1.0, 'iron_block').slab(6.3, -9.8, 9.7, -8.4, 0.7, 'iron_block')
    m.rod(8, 19, 20.4, 1.5, 'iron_block')
    m.path([(8, 20), (8.7, 22.6), (10.6, 24.2), (12.8, 23.6), (13.7, 21.4)], 1.6, 1.4, 'iron_block', taper=0.75)
    m.bar(13.7, 21.4, 14.3, 19.4, 0.9, 0.5, 'iron_block', zc=7.4).bar(13.7, 21.4, 14.3, 19.4, 0.9, 0.5, 'iron_block', zc=8.6)
    m.rod(8, 12, 12.8, 1.7, 'white_concrete').rod(8, 14, 14.8, 1.7, 'white_concrete')


@model('trenching_spade', grip=(8, 1))
def trenching_spade(m):
    m.slab(5.8, -6.2, 10.2, -5, 1.5, 'spruce_planks')
    m.bar(6.3, -5.4, 7.5, -2.2, 1.1, 1.3, 'spruce_planks').bar(9.7, -5.4, 8.5, -2.2, 1.1, 1.3, 'spruce_planks')
    m.rod(8, -2.8, 12, 1.6, 'stripped_spruce_log')
    m.rod(8, 7.6, 8.6, 1.9, 'orange_concrete')
    m.rod(8, 11, 14.6, 2.3, 'iron_block')
    m.slab(4.6, 13.6, 11.4, 14.7, 1.9, 'iron_block')
    m.slab(5, 14.7, 11, 20, 1.0, 'iron_block').slab(5.6, 20, 10.4, 22, 1.0, 'iron_block')
    m.slab(6.6, 22, 9.4, 23.5, 1.0, 'iron_block').slab(7.4, 23.5, 8.6, 24.7, 0.9, 'iron_block')
    m.slab(7.6, 14.7, 8.4, 22, 1.5, 'light_gray_concrete')
    m.slab(4.7, 14.7, 5.2, 20, 0.6, 'quartz_block_side').slab(10.8, 14.7, 11.3, 20, 0.6, 'quartz_block_side')


@model('plate_cutter', grip=(8, 0.5))
def plate_cutter(m):
    haft(m, -3, 4, 1.7, 'black_wool', 'gray_wool', [(-1.8, -1), (0.2, 1), (2.2, 3)])
    m.rod(8, -4.5, -3, 2.3, 'netherite_block')
    m.slab(4.4, 4, 11.6, 5.5, 2.7, 'netherite_block')
    m.slab(3.8, 3.2, 5, 4.4, 1.9, 'iron_block').slab(11, 4.6, 12.2, 5.8, 1.9, 'iron_block')
    m.slab(7.3, 4.2, 8.7, 5.3, 3.1, 'sea_lantern', glow=True)
    m.slab(5.4, 5.5, 10.4, 22, 1.2, 'iron_block')
    m.slab(5.4, 22, 9.4, 24.4, 1.2, 'iron_block').slab(5.4, 24.4, 8.2, 26.4, 1.2, 'iron_block').slab(5.4, 26.4, 6.9, 28, 1.1, 'iron_block')
    m.slab(4.6, 5.5, 5.7, 27.4, 1.9, 'netherite_block')
    m.slab(10.2, 5.7, 11, 22, 0.55, 'quartz_block_side').slab(9.2, 22, 9.9, 24.4, 0.55, 'quartz_block_side').slab(8, 24.4, 8.7, 26.4, 0.55, 'quartz_block_side')
    m.slab(6.3, 7.4, 9.6, 9.6, 1.5, 'light_gray_concrete')
    m.slab(6.6, 8.1, 9.3, 8.5, 1.6, 'gray_concrete')
    m.bar(6.2, 11.2, 9.8, 13.4, 0.8, 1.35, 'yellow_concrete').bar(6.2, 13, 9.8, 15.2, 0.8, 1.35, 'black_concrete')
    for y in (17, 19.5, 22.6):
        m.slab(6.4, y, 7.2, y + 0.8, 1.6, 'netherite_block')


@model('servo_maul', grip=(8, 0.5))
def servo_maul(m):
    haft(m, -5, 17.5, 1.9, 'netherite_block', 'black_wool', [(-3.4, 3.6)], cap='iron_block', bands=(6, 12), band='iron_block')
    m.box(4.5, 17.5, 5.4, 11.5, 24.5, 10.6, 'iron_block')
    m.box(11.5, 19, 6.4, 13.6, 23, 9.6, 'copper_block')
    m.box(13.6, 16.8, 4.6, 15.6, 25.2, 11.4, 'polished_deepslate')
    m.box(15.6, 18, 5.6, 16.1, 24, 10.4, 'iron_block')
    m.box(1.6, 18.5, 6, 4.5, 23.5, 10, 'netherite_block')
    m.box(0.9, 19.8, 7, 1.6, 22.2, 9, 'sea_lantern', glow=True)
    m.box(4.4, 22.9, 5.3, 11.6, 23.8, 10.7, 'yellow_concrete')
    m.box(5.6, 24.5, 6.8, 10.4, 25.7, 9.2, 'black_wool')
    m.box(2.4, 23.5, 7.2, 3.6, 25.2, 8.8, 'black_wool').box(2.4, 24.3, 7.2, 6, 25.5, 8.8, 'black_wool')
    for y in (18.6, 21.4):
        m.box(6, y, 5.1, 7, y + 1, 5.5, 'netherite_block').box(9, y, 5.1, 10, y + 1, 5.5, 'netherite_block')
        m.box(6, y, 10.5, 7, y + 1, 10.9, 'netherite_block').box(9, y, 10.5, 10, y + 1, 10.9, 'netherite_block')


@model('breaching_pick', grip=(8, 1))
def breaching_pick(m):
    haft(m, -4, 16, 1.8, 'netherite_block', 'black_wool', [(-2.4, 3.4)], cap='iron_block')
    m.rod(8, 8.6, 9.8, 2.1, 'orange_concrete')
    m.box(6, 15, 6, 10, 19.2, 10, 'iron_block')
    m.path([(10, 17.4), (13.6, 17.2), (16.8, 15.4), (19, 12.4)], 2.6, 1.9, 'iron_block', taper=0.45)
    m.gem(19.4, 11.7, 1.2, 0.9, 'quartz_block_side')
    m.box(1.6, 15.3, 6.2, 6, 18.9, 9.8, 'netherite_block')
    m.box(0.9, 16.1, 7.1, 1.6, 18.1, 8.9, 'sea_lantern', glow=True)
    for x in (2.4, 3.6, 4.8):
        m.box(x, 18.9, 6.6, x + 0.6, 20, 9.4, 'iron_block')
    m.box(7, 19.2, 7, 9, 20.2, 9, 'netherite_block')
    m.box(5.9, 16.4, 5.7, 10.1, 17.3, 10.3, 'yellow_concrete')


@model('service_tag', kind='block')
def service_tag(m):
    m.box(5, 3, 7.4, 11, 12, 8.6, 'iron_block')
    m.box(5.8, 12, 7.4, 10.2, 13, 8.6, 'iron_block').box(5.8, 2, 7.4, 10.2, 3, 8.6, 'iron_block')
    for y, x1 in ((9.6, 10), (7.9, 9), (6.2, 10), (4.5, 8)):
        m.box(6, y, 7.2, x1, y + 0.6, 8.8, 'gray_concrete')
    m.box(7.4, 11.6, 7.2, 8.6, 12.5, 8.8, 'black_concrete')
    for x, y in ((8, 13.7), (6.9, 14.6), (6.2, 15.8), (6.7, 17), (8, 17.5), (9.3, 17), (9.8, 15.8), (9.1, 14.6)):
        m.box(x - 0.45, y - 0.45, 7.55, x + 0.45, y + 0.45, 8.45, 'light_gray_concrete')


@model('reworked_servo', kind='block')
def reworked_servo(m):
    m.box(4, 4, 5, 12, 12, 11, 'iron_block')
    m.box(3, 5, 6, 4, 11, 10, 'netherite_block').box(12, 5, 6, 13, 11, 10, 'netherite_block')
    m.box(7, 7, 2.4, 9, 9, 13.6, 'copper_block')
    m.box(5.4, 5.4, 2.6, 10.6, 10.6, 3.7, 'cut_copper')
    m.box(5.4, 5.4, 2.7, 10.6, 10.6, 3.6, 'cut_copper', turn=('z', 45, (8, 8, 3.15)))
    m.box(6.4, 12, 6.4, 9.6, 12.7, 9.6, 'netherite_block')
    m.box(4.8, 12, 6.8, 6, 12.7, 9.2, 'sea_lantern', glow=True)
    m.box(10.2, 12, 7.3, 11.4, 14.2, 8.7, 'black_wool').box(11.4, 13, 7.3, 14.4, 14.2, 8.7, 'black_wool')
    m.box(3.9, 7.4, 4.8, 12.1, 8.6, 5.1, 'yellow_concrete')
    for x in (4.6, 10.6):
        for y in (4.6, 10.6):
            m.box(x, y, 4.7, x + 0.8, y + 0.8, 5, 'netherite_block')


staff('survey_pole', 'white_concrete', 'orange_concrete', 'iron_block', accent='black_concrete', glow='redstone_lamp_on', length=32, style='ring')
sword('breaker_blade', 'netherite_block', 'black_wool', 'iron_block', accent='quartz_block_side', glow='sea_lantern', length=26, width=4, style='cleaver', guard='bar')

icons('salvager', main='stripped_oak_log', trim='iron_block', dark='black_wool', accent='yellow_concrete', lit='orange_concrete', helm='hood', face='slit',
      arms='pads', front='plate', back='pack', legs='full', boots='boots')
