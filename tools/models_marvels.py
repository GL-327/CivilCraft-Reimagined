"""Marvels: the few pieces people talk about. Each is drawn by hand.

Held things stand upright: X runs across the flat of the item, Y from pommel to tip, Z through it.
"""

from models import haft, icons, model  # noqa: F401


@model('weightless_greatsword', grip=(8, 1))
def weightless_greatsword(m):
    haft(m, -4, 4, 1.8, 'polished_blackstone', 'purple_wool', [(-2.5, -1.5), (0, 1), (2.5, 3.5)])
    m.gem(8, -5, 2.2, 1.8, 'crying_obsidian')
    m.slab(3, 4, 13, 5.6, 2.4, 'polished_blackstone')
    m.gem(2.6, 4.8, 1.5, 1.6, 'amethyst_block').gem(13.4, 4.8, 1.5, 1.6, 'amethyst_block')
    m.slab(5.2, 5.6, 10.8, 26, 1.0, 'calcite')
    m.slab(5.8, 26, 10.2, 28.5, 1.0, 'calcite').slab(6.6, 28.5, 9.4, 30.5, 0.9, 'calcite').slab(7.4, 30.5, 8.6, 31.8, 0.8, 'calcite')
    m.slab(4.6, 5.6, 5.3, 26, 0.5, 'white_concrete').slab(10.7, 5.6, 11.4, 26, 0.5, 'white_concrete')
    m.slab(7.3, 8, 8.7, 25, 1.3, 'crying_obsidian')
    m.gem(8, 6.8, 1.3, 1.6, 'pearlescent_froglight_side', glow=True)
    # Chips of the blade drift loose beside it. Nothing holds them there.
    m.gem(13.6, 23.5, 0.9, 0.8, 'calcite').gem(2.4, 18.5, 0.8, 0.8, 'calcite').gem(13, 14, 0.6, 0.6, 'crying_obsidian')


@model('hillfold_maul', grip=(8, 1))
def hillfold_maul(m):
    haft(m, -5, 15, 1.9, 'stripped_dark_oak_log', 'brown_wool', [(-3, 3)], bands=(10,), band='iron_block')
    m.box(6.6, 14, 6.6, 9.4, 15.6, 9.4, 'iron_block')
    m.box(3, 15, 4.5, 13, 22, 11.5, 'rooted_dirt')
    m.box(2.8, 22, 4.3, 13.2, 23.2, 11.7, 'moss_block')
    m.box(2.2, 15.6, 5.2, 3, 19.4, 10.8, 'dirt').box(13, 15.6, 5.2, 13.8, 19.4, 10.8, 'dirt')
    m.box(13, 16.4, 6, 15.4, 21, 10, 'mossy_cobblestone')
    m.box(0.8, 17, 6.6, 3, 20.6, 9.4, 'stone')
    m.box(4.4, 20.4, 4.2, 7, 22, 4.5, 'stone')
    m.rod(10.2, 23.2, 25.6, 0.8, 'stripped_spruce_log')
    m.box(8.8, 25.2, 7, 11.6, 27.4, 9, 'azalea_leaves').box(9.4, 27.4, 7.4, 11, 28.4, 8.6, 'flowering_azalea_leaves')
    m.box(4.6, 23.2, 6, 6.4, 23.8, 7.8, 'gravel')


@model('threefold_bow', kind='bow', grip=(3.2, 8), scale=0.66)
def threefold_bow(m):
    staves = ((0.0, 8.0, 'warped_stem'), (3.0, 6.9, 'purpur_block'), (-2.6, 9.1, 'stripped_cherry_log'))
    for dx, z, tex in staves:
        upper = [(3.2, 10.4), (3.8 + dx * 0.3, 14.4), (5.3 + dx * 0.6, 18.4), (7.2 + dx, 21.9), (8.9 + dx, 24.6)]
        m.path(upper, 1.4, 1.2, tex, zc=z, taper=0.55)
        m.path([(x, 16 - y) for x, y in upper], 1.4, 1.2, tex, zc=z, taper=0.55)
        m.slab(8.75 + dx, -8.4, 9.05 + dx, 24.4, 0.3, 'white_wool', zc=z)
    m.slab(1.9, 5.2, 4.5, 10.8, 3.6, 'purple_wool')
    m.slab(1.7, 4.4, 4.7, 5.3, 3.4, 'polished_blackstone').slab(1.7, 10.7, 4.7, 11.6, 3.4, 'polished_blackstone')
    m.gem(3.2, 8, 1.2, 3.8, 'amethyst_block')


@model('core_lance', grip=(8, 2))
def core_lance(m):
    haft(m, -8, 14, 1.8, 'light_gray_concrete', 'black_wool', [(-1, 5)], cap='iron_block', bands=(9.5,), band='orange_concrete')
    m.box(5, 14, 5, 11, 19, 11, 'iron_block')
    m.box(4.6, 15, 4.6, 11.4, 16, 11.4, 'yellow_concrete')
    m.box(3, 15.5, 6.8, 5, 18.5, 9.2, 'black_concrete').box(11, 15.5, 6.8, 13, 18.5, 9.2, 'black_concrete')
    m.box(6, 19, 6, 10, 24, 10, 'netherite_block')
    for y in (20, 22):
        m.box(5.4, y, 5.4, 10.6, y + 0.7, 10.6, 'iron_block')
    m.box(6.6, 24, 6.6, 9.4, 26.5, 9.4, 'copper_block')
    m.box(7.2, 26.5, 7.2, 8.8, 27.4, 8.8, 'ochre_froglight_side', glow=True)
    m.bar(12, 15.5, 9.4, 7.5, 0.7, 0.7, 'black_wool', zc=9.8)


icons('galecrest', main='white_wool', trim='light_blue_wool', dark='gray_concrete', accent='gold_block', lit='light_blue_concrete', helm='hood', face='open',
      top='crest', arms='short', front='sash', legs='full', boots='tall')
