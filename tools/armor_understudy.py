"""The Understudy's skin: graphite lacquer cut with brass filigree and engraving, joint pins at every hinge, paper specimen tags
at the waist and one vertical slit of light where a face should be."""

from armor import *  # noqa: F403


@armor('understudy')
def understudy(s):
    s.mat('lacquer', 0x1F2127, shine=0.7, grit=0.06).mat('plate', 0x30333B, shine=0.6, grit=0.08).mat('under', 0x121317, grit=0.1)
    s.mat('brass', 0xB8923A, shine=0.75, grit=0.08).mat('paper', 0xE6DFC8, grit=0.3).mat('ink', 0x2B2B30, grit=0.05)
    slit = 0xFFE9A0

    # The head is a blank oval of paper-white lacquer in a graphite shell, with one vertical slit of light. The mob wears the
    # faceplate model on its head; this keeps the set whole for anything that wears the helmet piece.
    helm(s, 'lacquer', 'none')
    engraving(s.head, 'lacquer', None, 0.5, 'border', 'rlb', rows=(0, 8))
    s.head.rect('f', 1.6, 1.0, 6.4, 7.6, 'paper')
    s.head.cutpoly('f', [(1.6, 1.0), (2.4, 1.0), (1.6, 1.8)])
    s.head.cutpoly('f', [(6.4, 1.0), (5.6, 1.0), (6.4, 1.8)])
    s.head.rect('f', 3.7, 1.6, 4.3, 6.4, 'under')
    for y in (1.8, 2.6, 3.4, 4.2, 5.0, 5.8):
        s.head.glow('f', 3.9, y, slit).glow('f', 4.1, y, slit)
    trim(s.head, 'brass', 0.5, 'rlb', 0.3)
    s.head.rect('r', 3.2, 3.0, 4.8, 5.0, 'brass')
    s.head.rect('l', 3.2, 3.0, 4.8, 5.0, 'brass')
    rivets(s.head, 'brass', 'r', [(4.0, 3.6), (4.0, 4.4)], 0.5)
    s.hat.rect('b', 3.6, 0, 4.4, 8, 'brass').top('brass', 0, 3.6, 0, 4.4, 8)

    # The torso: banded lacquer over dark under-suit, brass bands at the ribs and a seam down the spine.
    torso(s, 'lacquer')
    plates(s.body, 'lacquer', [3, 8])
    engraving(s.body, 'lacquer', None, 0.55, 'border', 'fb', rows=(0, 12))
    filigree(s.body, 'brass', None, 0.9, 'f', rows=(0, 3))
    s.body.rect('b', 3.6, 0, 4.4, 12, 'brass')
    for y in (3.0, 8.0, 11.4):
        trim(s.body, 'brass', y, 'rflb', 0.35)
    rivets(s.body, 'brass', 'f', [(1, 1), (7, 1), (1, 6), (7, 6)], 0.55)
    rivets(s.body, 'brass', 'b', [(1, 1), (7, 1), (1, 6), (7, 6)], 0.55)
    s.body.rect('f', 3.6, 4.0, 4.4, 7.4, 'under')
    for y in (4.6, 5.6, 6.6):
        s.body.glow('f', 4.0, y, slit)
    s.body.rows(8.2, 11.4, 'under')
    weave(s.body, 'under', 0.8, 'rflb')

    # The arms: plate over the shoulder, a brass elbow joint with a pin, dark forearm bands.
    sleeves(s, 'lacquer', 0, 12)
    s.arm.rows(0, 4, 'plate')
    engraving(s.arm, 'plate', None, 0.5, 'hatch', 'rlfb', rows=(0, 4))
    s.arm.rows(5.2, 6.8, 'brass')
    s.arm.rows(6.8, 11, 'plate')
    engraving(s.arm, 'plate', None, 0.5, 'border', 'rlfb', rows=(6.8, 11))
    trim(s.arm, 'brass', 11.3, 'rlfb', 0.4)
    gem(s.arm, 'r', 2.0, 6.0, 0xB8923A, 1.0, 'brass', 'round', 0.0)
    rivets(s.arm, 'brass', 'f', [(1.0, 1.0), (3.0, 1.0)], 0.5)

    # The hips: a brass belt, and the specimen tags hanging from it on cord.
    pants(s, 'lacquer', 6, 12)
    s.waist.rows(6, 7.2, 'brass')
    rivets(s.waist, 'brass', 'f', [(1.2, 6.6), (3.0, 6.6), (5.0, 6.6), (6.8, 6.6)], 0.45)
    s.waist.rect('f', 4.6, 7.2, 6.6, 10.2, 'paper')
    s.waist.rect('r', 1.0, 7.2, 3.0, 9.6, 'paper').rect('l', 1.0, 7.2, 3.0, 9.4, 'paper')
    s.waist.rect('b', 1.2, 7.2, 3.0, 9.8, 'paper')
    s.waist.rect('f', 5.2, 8.0, 6.0, 8.3, 'ink').rect('f', 5.2, 8.7, 6.0, 9.0, 'ink').rect('r', 1.4, 8.0, 2.6, 8.3, 'ink')
    s.waist.rect('f', 5.4, 7.4, 5.8, 7.8, 'brass')
    weave(s.waist, 'paper', 0.5, 'fbrl')
    engraving(s.waist, 'lacquer', None, 0.5, 'border', 'fb', rows=(10.2, 12))

    # The legs: knee joints in brass with pins, graphite plate above and below.
    s.leg.rows(0, 5, 'plate')
    engraving(s.leg, 'plate', None, 0.5, 'border', 'rlfb', rows=(0, 4.6))
    s.leg.rows(5, 6.6, 'brass')
    rivets(s.leg, 'brass', 'f', [(1.0, 5.8), (3.0, 5.8)], 0.5)
    s.leg.rows(6.6, 11, 'lacquer')
    trim(s.leg, 'brass', 11.2, 'rlfb', 0.4)
    filigree(s.leg, 'brass', None, 0.7, 'f', rows=(6.8, 10.4))

    # The feet: lacquer boots with a brass collar and a lit seam at the toe.
    boots(s, 'lacquer', 4)
    s.foot.rows(4, 5.4, 'brass')
    engraving(s.foot, 'lacquer', None, 0.5, 'border', 'rlfb', rows=(5.4, 10))
    trim(s.foot, 'brass', 10.4, 'rlfb', 0.35)
    s.foot.rows(11, 12, 'under')
