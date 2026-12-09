"""The odd finds: ordinary things from outside that came through wrong. Small objects, seen from above like a block."""

from models import (case, charm, haft, model, orb, plate, shard, vial)  # noqa: F401


@model('traffic_cone', kind='block')
def traffic_cone(m):
    m.box(3, 1, 3, 13, 2.4, 13, 'orange_concrete')
    m.box(5, 2.4, 5, 11, 5.4, 11, 'orange_concrete')
    m.box(5.7, 5.4, 5.7, 10.3, 8.2, 10.3, 'white_concrete')
    m.box(6.4, 8.2, 6.4, 9.6, 11, 9.6, 'orange_concrete')
    m.box(6.9, 11, 6.9, 9.1, 13, 9.1, 'white_concrete')
    m.box(7.3, 13, 7.3, 8.7, 15, 8.7, 'orange_concrete')
    m.box(2, 0.2, 2, 14, 1, 14, 'moss_block')
    m.box(2.4, 1, 11.4, 4, 3.2, 13.6, 'azalea_leaves').box(11.6, 1, 2.6, 13.4, 2.6, 4.4, 'azalea_leaves')


@model('street_sign', kind='block')
def street_sign(m):
    m.box(7.3, 1, 7.3, 8.7, 15, 8.7, 'iron_block')
    m.box(7.1, 15, 7.1, 8.9, 15.8, 8.9, 'light_gray_concrete')
    m.box(2.2, 11.6, 7.5, 13.8, 14.2, 8.5, 'green_concrete')
    m.box(2.2, 14.2, 7.4, 13.8, 14.6, 8.6, 'white_concrete').box(2.2, 11.2, 7.4, 13.8, 11.6, 8.6, 'white_concrete')
    for z in (7.3, 8.5):
        m.box(3.4, 12.5, z, 9.4, 13.3, z + 0.2, 'white_concrete').box(10.2, 12.5, z, 12.6, 13.3, z + 0.2, 'white_concrete')
    m.box(7.5, 8.2, 2.2, 8.5, 10.8, 13.8, 'green_concrete')
    m.box(7.4, 10.8, 2.2, 8.6, 11.2, 13.8, 'white_concrete').box(7.4, 7.8, 2.2, 8.6, 8.2, 13.8, 'white_concrete')
    for x in (7.3, 8.5):
        m.box(x, 9.1, 3.4, x + 0.2, 9.9, 8.6, 'white_concrete')
    m.box(5.4, 0, 5.4, 10.6, 2, 10.6, 'coarse_dirt').box(6, 2, 6, 10, 2.8, 10, 'moss_block')
    m.box(4.4, 0, 6.4, 5.4, 1.2, 8.4, 'cobblestone')


@model('hollow_brick', kind='block')
def hollow_brick(m):
    m.box(2, 9.2, 5, 14, 10.8, 11, 'bricks').box(2, 5.2, 5, 14, 6.8, 11, 'bricks')
    m.box(2, 6.8, 5, 3.6, 9.2, 11, 'bricks').box(12.4, 6.8, 5, 14, 9.2, 11, 'bricks')
    m.box(7.2, 6.8, 5, 8.8, 9.2, 11, 'bricks')
    m.box(3.6, 6.8, 5.8, 7.2, 9.2, 10.2, 'black_concrete').box(8.8, 6.8, 5.8, 12.4, 9.2, 10.2, 'black_concrete')
    m.box(12.6, 10.8, 5.6, 13.6, 11.3, 7, 'terracotta')


@model('hourglass_sabre', grip=(8, 0))
def hourglass_sabre(m):
    haft(m, -3, 4, 1.5, 'brown_wool', 'gold_block', [(-3.2, -2.4), (3.2, 4)])
    m.gem(8, -4.2, 2.0, 1.6, 'gold_block')
    m.box(5.6, 4, 5.6, 10.4, 5, 10.4, 'gold_block').box(5.6, 10, 5.6, 10.4, 11, 10.4, 'gold_block')
    m.box(6.2, 5, 6.2, 9.8, 7.1, 9.8, 'yellow_stained_glass').box(6.2, 7.9, 6.2, 9.8, 10, 9.8, 'yellow_stained_glass')
    m.box(7.3, 7.1, 7.3, 8.7, 7.9, 8.7, 'gold_block')
    m.box(6.7, 5, 6.7, 9.3, 6.3, 9.3, 'sand').box(7.5, 8.2, 7.5, 8.5, 9.2, 8.5, 'glowstone', glow=True)
    for x in (5.6, 9.8):
        for z in (5.6, 9.8):
            m.box(x, 5, z, x + 0.6, 10, z + 0.6, 'gold_block')
    m.path([(8, 11), (8.2, 16), (9, 21), (10.6, 25.6), (13, 29.4)], 2.5, 0.9, 'sandstone_top', taper=0.4)
    m.path([(7.1, 11), (7.3, 16), (8.1, 21), (9.7, 25.4)], 0.7, 1.3, 'gold_block')
    for x, y in ((8.5, 14), (9.1, 18.6), (10.3, 23.2)):
        m.gem(x, y, 0.9, 1.2, 'glowstone', glow=True)


charm('two_headed_coin', 'gold_block', 'yellow_concrete', accent='raw_gold_block', style='disc')
vial('rain_jar', 'light_blue_stained_glass', 'oak_planks', accent='blue_ice', style='round')
charm('lost_property_tag', 'white_wool', 'brown_wool', accent='red_concrete', style='tag')
orb('snow_globe', 'light_blue_stained_glass', trim='spruce_planks', glow='snow', size=9, style='stand')
plate('licence_plate', 'white_concrete', trim='iron_block', accent='blue_concrete', style='sheet')
case('lunchbox', 'red_concrete', 'iron_block', accent='white_concrete', style='box')
shard('other_window_pane', 'light_blue_stained_glass', trim='spruce_planks', glow='sea_lantern', count=2, style='splinter')
vial('tomorrows_milk', 'white_stained_glass', 'white_concrete', accent='white_wool', style='tall')
orb('bowling_ball', 'blue_concrete', trim='black_concrete', size=9, style='plain')
case('undelivered_mailbag', 'brown_wool', 'dark_oak_planks', accent='white_wool', style='satchel')
shard('broken_mirror', 'light_gray_stained_glass', trim='iron_block', glow='white_concrete', count=4, style='crystal')
plate('receipt_for_everything', 'white_wool', trim='light_gray_wool', accent='black_concrete', style='scrap')
