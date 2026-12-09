"""The season batch: Feltcoat and Gourd for the cold and the woods, two things for the fields, a bow of scorched glass and a frozen cleaver."""

from models import case, haft, hoe, icons, model  # noqa: F401


@model('hoarfrost_cleaver', grip=(8, 0))
def hoarfrost_cleaver(m):
    haft(m, -6, 23, 1.7, 'stripped_dark_oak_log', 'light_blue_wool', [(-3, 3)], bands=(8, 14), band='packed_ice')
    m.gem(8, -7.2, 2.6, 1.8, 'packed_ice')
    m.slab(8.8, 13, 11.2, 23, 1.7, 'packed_ice')
    m.slab(11.2, 11.4, 13.6, 24.6, 1.3, 'blue_ice')
    m.slab(13.6, 12.6, 14.9, 23.4, 0.8, 'ice')
    m.bar(13, 24.4, 15.8, 27.6, 1.5, 1.0, 'blue_ice').bar(13, 11.6, 15.8, 8.4, 1.5, 1.0, 'blue_ice')
    m.gem(16.1, 28, 1.2, 0.7, 'ice').gem(16.1, 8, 1.2, 0.7, 'ice')
    m.path([(7.2, 18), (4.6, 18.8), (2.2, 20.4)], 2.2, 1.3, 'packed_ice', taper=0.45)
    m.gem(10.2, 18, 2.4, 2.1, 'sea_lantern', glow=True)
    m.rod(8, 23, 24.4, 2.3, 'packed_ice')
    m.blade(24.4, 28, 1.6, 0.6, 1.2, 'ice', steps=3)
    m.slab(9, 23, 12.8, 23.7, 1.9, 'snow').slab(11.4, 24.6, 13.4, 25.2, 1.5, 'snow')
    for y in (14.4, 20.8):
        m.gem(12.4, y, 1.0, 1.6, 'ice')


@model('scorchglass_bow', kind='bow', grip=(3.2, 8))
def scorchglass_bow(m):
    upper = [(3.2, 10.6), (4.2, 15), (6.2, 19), (8.4, 22.6), (9.6, 26.6)]
    for points in (upper, [(x, 16 - y) for x, y in upper]):
        m.path(points, 2.0, 1.8, 'blackstone', taper=0.6)
        m.path([(x - 0.75, y) for x, y in points[:4]], 0.7, 2.3, 'orange_stained_glass')
    m.slab(1.9, 5.2, 4.5, 10.8, 2.4, 'black_wool')
    m.slab(1.5, 4.4, 4.9, 5.4, 2.1, 'gilded_blackstone').slab(1.5, 10.6, 4.9, 11.6, 2.1, 'gilded_blackstone')
    m.slab(9.25, -10.4, 9.55, 26.4, 0.3, 'orange_concrete')
    for x, y in ((4.2, 15), (6.2, 19), (4.2, 1), (6.2, -3)):
        m.gem(x + 0.4, y, 1.5, 2.5, 'magma', glow=True)
    m.gem(9.8, 27.4, 1.6, 1.3, 'gilded_blackstone').gem(9.8, -11.4, 1.6, 1.3, 'gilded_blackstone')
    m.gem(9.4, 8, 1.1, 0.9, 'shroomlight', glow=True)


hoe('bloom_scythe', 'iron_block', 'stripped_birch_log', 'brown_wool', accent='flowering_azalea_leaves', length=26, style='scythe')
case('pollen_pouch', 'yellow_wool', 'brown_wool', accent='white_wool', style='satchel')

icons('feltcoat', main='light_gray_wool', trim='white_wool', dark='gray_wool', accent='red_concrete', helm='cap', arms='sleeves', front='buttons', legs='full', boots='boots')
icons('gourd', main='pumpkin_side', trim='moss_block', dark='black_concrete', accent='stripped_oak_log', lit='shroomlight', face='carved', top='stem',
      arms='short', front='face')
