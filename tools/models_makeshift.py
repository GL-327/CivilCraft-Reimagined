"""The makeshift batch: sticks, bone, flint and twine, a suit of leaves and one thing kept in the bag.

Held things stand upright: X runs across the flat of the item, Y from pommel to tip, Z through it.
"""

from models import haft, icons, model  # noqa: F401


@model('bone_club', grip=(8, 1))
def bone_club(m):
    haft(m, -4, 10, 1.8, 'bone_block_side', 'brown_wool', [(-2.5, -1.5), (-0.5, 0.5), (1.5, 2.5)])
    m.box(5, 10, 5.5, 11, 13, 10.5, 'bone_block_side')
    m.box(4, 13, 5, 12, 18.5, 11, 'bone_block_top')
    m.box(5, 18.5, 5.8, 11, 20, 10.2, 'bone_block_side')
    m.box(3, 14, 6.5, 4, 17, 9.5, 'bone_block_side').box(12, 14, 6.5, 13, 17, 9.5, 'bone_block_side')
    m.box(6.5, 14, 4.2, 9.5, 17, 5, 'bone_block_side').box(6.5, 14, 11, 9.5, 17, 11.8, 'bone_block_side')
    m.bar(12.4, 17.6, 14.8, 20.4, 1.5, 1.3, 'deepslate').gem(14.9, 20.5, 1.1, 0.9, 'tuff')
    m.bar(3.6, 17.6, 1.6, 19.6, 1.3, 1.1, 'deepslate')
    m.rod(8, 9.2, 10.4, 2.6, 'brown_wool')


@model('flint_knife', grip=(8, 2.5))
def flint_knife(m):
    haft(m, -1, 6, 1.7, 'stripped_oak_log', 'brown_wool', [(0.2, 1.1), (2.2, 3.1), (4.2, 5.1)])
    m.rod(8, 5.6, 6.8, 2.5, 'brown_wool')
    m.blade(6.8, 17.5, 3.4, 0.8, 1.1, 'deepslate', steps=6, edge='tuff', lean=1.3)
    m.gem(8, -1.6, 1.8, 1.6, 'stripped_oak_log')


@model('reed_spear', grip=(8, 3))
def reed_spear(m):
    m.rod(8, -11, 21, 1.6, 'bamboo_block')
    for y in (-7.5, -1.5, 4.5, 10.5, 16.5):
        m.rod(8, y, y + 0.7, 2.1, 'stripped_bamboo_block')
    m.rod(8, 20.4, 22.6, 2.1, 'brown_wool')
    m.blade(22.6, 31, 3.8, 0.8, 1.1, 'bone_block_side', steps=5)
    m.slab(7.2, 22.6, 8.8, 25, 1.5, 'bone_block_top')
    m.bar(8.8, 20.2, 11.2, 16.8, 1.2, 0.5, 'white_wool').bar(8.9, 19.6, 10.2, 15.6, 0.9, 0.5, 'red_wool', zc=8.6)
    m.rod(8, -12, -11, 1.7, 'brown_wool')


@model('greenwood_bow', kind='bow', grip=(3.2, 8), scale=0.66)
def greenwood_bow(m):
    upper = [(3.2, 10.4), (3.8, 14.4), (5.3, 18.4), (7.2, 21.9), (8.9, 24.6)]
    m.path(upper, 1.7, 1.7, 'stripped_oak_log', taper=0.55)
    m.path([(x, 16 - y) for x, y in upper], 1.7, 1.7, 'stripped_oak_log', taper=0.55)
    m.slab(2.1, 5.4, 4.3, 10.6, 2.2, 'brown_wool')
    m.slab(1.9, 4.6, 4.5, 5.5, 1.9, 'oak_log').slab(1.9, 10.5, 4.5, 11.4, 1.9, 'oak_log')
    m.slab(8.55, -8.4, 8.9, 24.4, 0.35, 'white_wool')
    m.box(8.2, 23.6, 7.1, 10.4, 25.8, 8.9, 'azalea_leaves').box(9.6, 22.2, 7.5, 11, 23.6, 8.5, 'flowering_azalea_leaves')
    m.box(8.2, -9.6, 7.3, 9.8, -8.2, 8.7, 'oak_log')


@model('fieldstone_hammer', grip=(8, 1))
def fieldstone_hammer(m):
    haft(m, -5, 15, 1.9, 'oak_log', 'brown_wool', [(-3, 3)])
    m.box(3, 14.5, 5, 13, 21, 11, 'cobblestone')
    m.box(4, 21, 5.8, 12, 22.3, 10.2, 'mossy_cobblestone')
    m.box(2.2, 15.6, 6, 3, 20, 10, 'stone').box(13, 15.6, 6, 13.8, 20, 10, 'stone')
    m.box(6.8, 14.1, 4.7, 9.2, 22.6, 11.3, 'brown_wool')
    m.box(2.8, 17, 4.8, 13.2, 18.3, 11.2, 'brown_wool')
    m.rod(8, 22.6, 24, 1.6, 'oak_log')


@model('knotted_staff', grip=(8, 3))
def knotted_staff(m):
    m.path([(8, -11), (7.5, -3), (8.5, 5), (7.6, 13), (8.2, 20)], 1.8, 1.8, 'stripped_spruce_log')
    m.path([(8.2, 20), (9.4, 23.6), (11.8, 25.2), (13.9, 24), (13.6, 21.4)], 1.6, 1.6, 'stripped_spruce_log', taper=0.6)
    for x, y in ((7.5, -3), (8.5, 5), (7.6, 13)):
        m.rod(x, y - 0.7, y + 0.7, 2.5, 'spruce_log')
    m.slab(13.45, 16.4, 13.75, 21.2, 0.3, 'white_wool')
    m.gem(13.6, 15.4, 1.8, 1.1, 'bone_block_side')
    m.bar(13.6, 14.2, 15.2, 11.4, 1.0, 0.4, 'light_gray_wool')
    m.box(6.6, 8, 7.2, 7.4, 10.5, 8.8, 'moss_block').box(8.8, -1, 7.3, 9.5, 1.5, 8.7, 'moss_block')
    m.rod(8, -12.2, -11, 2.3, 'spruce_log')


@model('flint_pick', grip=(8, 1))
def flint_pick(m):
    haft(m, -4, 15.5, 1.7, 'oak_log', 'brown_wool', [(-2, 2.5)])
    m.rod(8, 13, 16.4, 2.7, 'brown_wool')
    m.slab(5.8, 14.2, 10.2, 16.6, 1.9, 'deepslate')
    for side in (-1, 1):
        m.bar(8 + side * 2, 15.6, 8 + side * 5.2, 14.2, 2.0, 1.6, 'deepslate', over=0.3)
        m.bar(8 + side * 5.2, 14.2, 8 + side * 7.4, 11.6, 1.4, 1.2, 'deepslate', over=0.3)
        m.gem(8 + side * 7.7, 11.2, 1.1, 0.9, 'tuff')
    m.bar(6.4, 13.2, 9.6, 16.6, 0.6, 2.9, 'white_wool')


@model('jawbone_hoe', grip=(8, 1))
def jawbone_hoe(m):
    haft(m, -4, 17, 1.6, 'stripped_birch_log', 'brown_wool', [(-2, 2.5)])
    m.rod(8, 14.6, 17.4, 2.5, 'brown_wool')
    m.bar(7.2, 16.6, 13.4, 15.2, 2.2, 1.7, 'bone_block_side', over=0.3)
    m.bar(13.4, 15.2, 14.8, 11.4, 1.8, 1.5, 'bone_block_side', over=0.3)
    for x in (9, 10.6, 12.2):
        m.slab(x, 13.2, x + 0.9, 14.9, 1.0, 'quartz_block_side')
    m.gem(14.9, 10.6, 1.4, 1.0, 'bone_block_top')
    m.rod(8, 17.4, 18.4, 1.3, 'stripped_birch_log')


@model('flint_hatchet', grip=(8, 1))
def flint_hatchet(m):
    haft(m, -4, 16, 1.7, 'stripped_oak_log', 'brown_wool', [(-2, 2.5)])
    m.slab(6.2, 12.4, 8.6, 16.2, 2.0, 'deepslate')
    m.slab(8.6, 11.6, 11.2, 17, 1.7, 'deepslate')
    m.slab(11.2, 11, 13.2, 17.6, 1.2, 'deepslate')
    m.slab(13.2, 10.6, 14.3, 18, 0.7, 'tuff')
    m.bar(6.2, 12.2, 9.8, 16.4, 0.7, 2.8, 'brown_wool').bar(6.2, 16.4, 9.8, 12.2, 0.7, 2.8, 'brown_wool')


@model('reed_pole', grip=(8, -1), scale=0.75)
def reed_pole(m):
    m.path([(8, -6), (8, 6), (8.5, 15), (9.8, 23), (11.8, 30)], 1.6, 1.6, 'bamboo_block', taper=0.5)
    m.rod(8, -4.5, 2, 1.8, 'brown_wool')
    for y in (4, 10):
        m.rod(8.1, y, y + 0.6, 1.8, 'stripped_bamboo_block')
    m.slab(11.7, 21.6, 12.0, 30, 0.3, 'white_wool')
    m.box(11.2, 19.2, 7.3, 12.6, 20.6, 8.7, 'red_wool').box(11.2, 20.6, 7.3, 12.6, 21.6, 8.7, 'white_wool')
    m.bar(11.85, 19.2, 12.9, 17.6, 0.5, 0.5, 'bone_block_side')


@model('bark_scoop', grip=(8, 1))
def bark_scoop(m):
    haft(m, -4, 14, 1.7, 'oak_log', 'brown_wool', [(-2, 2.5)])
    m.rod(8, 12.4, 14.6, 2.5, 'brown_wool')
    m.slab(5, 14, 11, 21, 1.3, 'oak_log')
    m.slab(4.5, 14, 5.4, 21.6, 2.4, 'stripped_oak_log').slab(10.6, 14, 11.5, 21.6, 2.4, 'stripped_oak_log')
    m.slab(5.6, 21, 10.4, 22.5, 1.3, 'oak_log').slab(6.6, 22.5, 9.4, 23.5, 1.1, 'stripped_oak_log')
    m.box(6, 16, 7.2, 7.4, 17.4, 7.4, 'moss_block')


@model('fidelity_gauge', kind='block')
def fidelity_gauge(m):
    m.box(4, 4, 6.4, 12, 12, 9.6, 'iron_block')
    m.box(4.3, 4.3, 6.5, 11.7, 11.7, 9.5, 'iron_block', turn=('z', 45, (8, 8, 8)))
    m.box(5, 5, 6.1, 11, 11, 6.4, 'white_concrete')
    m.box(5.4, 9.6, 5.95, 6.8, 10.4, 6.15, 'lime_concrete').box(7.3, 10, 5.95, 8.7, 10.8, 6.15, 'yellow_concrete')
    m.box(9.2, 9.6, 5.95, 10.6, 10.4, 6.15, 'red_concrete')
    m.bar(8, 7.4, 6.6, 9.8, 0.55, 0.3, 'black_concrete', zc=5.9)
    m.box(7.5, 6.9, 5.7, 8.5, 7.9, 6.1, 'netherite_block')
    for x in (5.4, 10):
        m.box(x, 5.5, 5.95, x + 0.6, 6.1, 6.15, 'gray_concrete')
    m.box(7, 12, 7, 9, 13.2, 9, 'netherite_block')
    m.box(6.2, 13.2, 7.5, 9.8, 14, 8.5, 'iron_block').box(6.2, 14, 7.5, 7, 15.4, 8.5, 'iron_block')
    m.box(9, 14, 7.5, 9.8, 15.4, 8.5, 'iron_block').box(6.2, 15.4, 7.5, 9.8, 16.2, 8.5, 'iron_block')
    m.box(6.6, 3.4, 9.6, 9.4, 4.6, 10.2, 'copper_block')
    m.box(7.4, 3.5, 6.1, 8.6, 4.4, 6.35, 'sea_lantern', glow=True)


icons('leafwrap', main='azalea_leaves', trim='stripped_oak_log', dark='moss_block', accent='flowering_azalea_leaves', helm='hood', top='tuft',
      arms='short', front='sash', legs='kilt', boots='sandals')
