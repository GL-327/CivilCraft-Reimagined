"""N-58-LR, the Lamp Room: the top of a lighthouse at the size of a person. Whitewashed tower with a red band, the brass of the
gallery and a lens that still turns. Its cape is the beam, stopped at the angle it had when the copy was taken."""

from armor import *  # noqa: F403


@armor('lamp_room')
def lamp_room(s):
    s.mat('lime', 0xEFEBDD, grit=0.25).mat('band', 0xA52F28, grit=0.25).mat('brass', 0xC89A3A, shine=0.65, grit=0.1)
    s.mat('patina', 0x4F9A7C, grit=0.35).mat('iron', 0x3A3F46, shine=0.3, grit=0.2).mat('lens', 0xFFD060, shine=0.8, grit=0.05)
    s.mat('glass', 0xFFF0B0, shine=0.9, grit=0.02).mat('stone', 0xB5B0A2, grit=0.4)
    amber = 0xFFC93C

    helm(s, 'brass', 'none')
    s.head.rows(0, 3, 'patina')
    plates(s.head, 'brass', [5], 'rlb')
    s.head.cutpoly('f', [(1.6, 3.4), (6.4, 3.4), (6.4, 4.8), (1.6, 4.8)])
    s.head.rect('f', 1.2, 5.2, 6.8, 6.0, 'iron')
    gem(s.head, 'f', 4, 4.1, amber, 1.0, 'brass', 'diamond', 1.0)
    rivets(s.head, 'brass', 'f', [(0.7, 1.0), (7.3, 1.0), (0.7, 2.4), (7.3, 2.4)], 0.45)
    trim(s.head, 'iron', 3.0, 'rlbf', 0.3)
    s.hat.top('patina', 0, 0, 8, 8)
    rivets(s.hat, 'brass', 'b', [(1.5, 1), (4, 1), (6.5, 1)], 0.5)

    torso(s, 'lime')
    s.body.rows(1.6, 3.4, 'band').rows(5.2, 7.0, 'band')
    s.body.rows(0, 1.6, 'brass')
    plates(s.body, 'lime', [4], 'rflb')
    engraving(s.body, 'lime', None, 0.45, 'border', 'fb', rows=(0, 8))
    trim(s.body, 'brass', 3.4, 'rflb', 0.3)
    trim(s.body, 'brass', 7.0, 'rflb', 0.3)
    s.body.rows(7.0, 12, 'stone')
    plates(s.body, 'stone', [9.5], 'rflb')
    tatters(s.body, 'stone', 10.8, 1.4, 'rflb')
    gem(s.body, 'f', 4, 4.4, amber, 2.6, 'brass', 'round', 1.0)
    s.body.disc('f', 4, 4.4, 1.0, 'glass')
    rivets(s.body, 'brass', 'f', [(0.9, 0.8), (7.1, 0.8), (0.9, 5.2), (7.1, 5.2)], 0.45)
    circuitry(s.body, 'lens', amber, 0.5, 'b', rows=(2, 7))
    s.body.rect('b', 3.2, 1.0, 4.8, 7.4, 'iron')
    gem(s.body, 'b', 4, 4.0, amber, 1.6, 'brass', 'round', 0.8)

    sleeves(s, 'lime', 0, 12)
    s.arm.rows(0, 4, 'brass').top('brass')
    plates(s.arm, 'brass', [2], 'rflb')
    rivets(s.arm, 'iron', 'f', [(1, 1), (3, 1)], 0.45)
    s.arm.rows(5, 6.4, 'band')
    trim(s.arm, 'brass', 6.4, 'rflb', 0.3)
    s.arm.rows(8, 12, 'iron')
    plates(s.arm, 'iron', [10], 'rflb')
    gem(s.arm, 'r', 2, 3.0, amber, 1.0, 'brass', 'diamond', 0.7)

    s.waist.rows(7, 8, 'brass').rows(8, 12, 'stone')
    plates(s.waist, 'stone', [9.5], 'rflb')
    rivets(s.waist, 'brass', 'f', [(1.5, 7.5), (4, 7.5), (6.5, 7.5)], 0.45)
    s.leg.rows(0, 10, 'lime').top('lime')
    s.leg.rows(2.2, 4.0, 'band')
    plates(s.leg, 'lime', [6], 'rflb')
    trim(s.leg, 'brass', 2.2, 'rflb', 0.3)
    trim(s.leg, 'brass', 4.0, 'rflb', 0.3)
    s.leg.rows(7, 10, 'stone')
    gem(s.leg, 'f', 2, 5.4, amber, 1.0, 'brass', 'diamond', 0.6)
    ribbed(s.leg, 'stone', 0.6, 'rflb')

    boots(s, 'stone', 6)
    s.foot.rows(0, 2.4, 'patina')
    s.foot.rows(6, 8, 'brass')
    plates(s.foot, 'stone', [3], 'rflb')
    trim(s.foot, 'brass', 8.0, 'rflb', 0.3)
    points(s.foot, 11.5, 1.0, 2.0)

    # the cape is the beam: a fan of rays across a lining of brass, caught at the angle it had
    wings(s, 'iron', 'cape', 'brass', 'brass')
    s.wing.rows(0, 20, 'iron')
    ribbed(s.wing, 'iron', 0.5, 'b')
    for x0, x1, x2, mat in ((0.8, 1.4, 3.2, 'lens'), (1.2, 4.2, 6.2, 'glass'), (1.6, 7.0, 9.4, 'lens')):
        s.wing.poly('b', [(x0, 0.4), (x1, 19.6), (x2, 19.6)], mat)
    s.wing.poly('b', [(1.4, 0.4), (4.4, 19.6), (5.2, 19.6)], 'glass')
    for x, y in ((1.2, 1.2), (2.4, 8.0), (4.6, 12.0), (7.4, 17.0), (3.0, 17.0), (8.4, 11.0)):
        s.wing.glow('b', x, y, amber, 1.3)
    s.wing.rows(0, 1.6, 'brass')
    s.wing.rows(18.6, 20, 'band')
    gem(s.wing, 'b', 1.4, 0.9, amber, 1.1, 'brass', 'round', 1.0)
    trim(s.wing, 'brass', 0.5, 'bf', 0.5)
