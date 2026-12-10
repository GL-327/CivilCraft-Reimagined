"""Care packages: two sets of wrapped armour. Ribbonwrap is pink satin and quilting tied up in bows, with a pair of bow wings.
Postmark is a parcel worn as a coat: cream paper, gold thread round it both ways, stamps and a label with the wearer's name."""

from armor import *  # noqa: F403

BOW = ['.##.##.',
       '#%%#%%#',
       '#%#K#%#',
       '.##K##.',
       '..#.#..',
       '.##.##.']
BOW_KEY = {'#': 'satin', '%': ('satin', 0.35), 'K': 'gilt'}
HEART = ['.##.##.',
         '#######',
         '#######',
         '.#####.',
         '..###..',
         '...#...']
STAMP = ['#######',
         '#$$$$$#',
         '#$%%%$#',
         '#$%K%$#',
         '#$$$$$#',
         '#######']


@armor('ribbonwrap')
def ribbonwrap(s):
    """Satin the colour of the inside of a shell, quilted where it has to take a hit, tied with a bow wherever a bow fits and
    one more where it does not. The wings are two loops of ribbon on a hinge."""
    s.mat('satin', 0xF28CB2, shine=0.55, grit=0.08).mat('rose', 0xC9507C, shine=0.4, grit=0.12).mat('quilt', 0xFFB6CF, shine=0.15, grit=0.15)
    s.mat('cream', 0xFFF1D6, shine=0.25, grit=0.12).mat('lace', 0xFFF8E8, shine=0.1, grit=0.2).mat('gilt', 0xEBC25A, shine=0.7, grit=0.06)
    s.mat('plum', 0x6B2A4A, grit=0.2)
    glow = 0xFF9EC4

    # The bonnet: quilted crown, a lace brim and a bow on top.
    helm(s, 'quilt', 'none')
    s.head.cutpoly('f', [(1.2, 3.4), (6.8, 3.4), (6.2, 5.6), (1.8, 5.6)])
    folds(s.head, 'satin', 0.8, 'rlb')
    s.head.rows(0, 2.0, 'satin')
    trim(s.head, 'gilt', 2.0, 'rlbf', 0.3)
    s.head.rows(5.6, 6.2, 'lace')
    points(s.head, 6.2, 1.2, 1.0, 'f')
    gem(s.head, 'f', 4, 1.0, glow, 1.5, 'gilt', 'round', 0.9)
    s.hat.art('b', 0.5, 0, BOW, BOW_KEY)
    s.hat.top('satin', 0, 2.0, 0, 6.0, 8)
    s.hat.rect('r', 3, 0, 5, 3, 'satin').rect('l', 3, 0, 5, 3, 'satin')

    # The bodice: satin with a quilted underskirt, a lace edge and a big bow at the waist.
    torso(s, 'satin')
    folds(s.body, 'satin', 1.0, 'rflb')
    s.body.rows(7.2, 12, 'quilt')
    weave(s.body, 'quilt', 0.8, 'rflb')
    trim(s.body, 'gilt', 7.2, 'rflb', 0.35)
    tatters(s.body, 'lace', 10.0, 2.0, 'rflb')
    s.body.rows(0, 1.2, 'lace')
    filigree(s.body, 'gilt', None, 0.8, 'f', rows=(1.2, 7))
    s.body.art('f', 0.5, 4.8, BOW, BOW_KEY)
    gem(s.body, 'f', 4, 2.4, glow, 1.6, 'gilt', 'round', 1.0)
    rivets(s.body, 'gilt', 'f', [(0.8, 1.6), (7.2, 1.6)], 0.5)
    s.body.rect('b', 3.2, 0, 4.8, 8, 'gilt')
    s.body.art('b', 0.5, 2.0, BOW, BOW_KEY)
    stitches(s.body, 'gilt', 'f', 0.5, 11.2, 7.5, 11.2)

    # The sleeves: puffed and tied off at the wrist.
    sleeves(s, 'satin', 0, 12)
    folds(s.arm, 'satin', 1.0)
    s.arm.rows(0, 4.5, 'quilt').top('quilt')
    weave(s.arm, 'quilt', 0.8, 'rflb')
    trim(s.arm, 'gilt', 4.5, 'rflb', 0.5)
    s.arm.rows(9.5, 12, 'lace')
    points(s.arm, 11.0, 1.2, 1.5)
    trim(s.arm, 'gilt', 9.5, 'rflb', 0.5)
    s.arm.art('f', 0.5, 6.0, HEART, {'#': glow})
    s.arm.px('r', 2, 7, 'rose')

    # The leggings: a short quilted overskirt on satin, a bow at each knee.
    s.waist.rows(7, 8, 'gilt').rows(8, 12, 'quilt')
    weave(s.waist, 'quilt', 0.9, 'rflb')
    tatters(s.waist, 'lace', 10.0, 2.4, 'rflb')
    stitches(s.waist, 'gilt', 'f', 0.5, 9.0, 7.5, 9.0)
    s.leg.rows(0, 10, 'satin').top('satin')
    folds(s.leg, 'satin', 1.0, 'rflb')
    s.leg.rows(0, 3, 'quilt')
    trim(s.leg, 'gilt', 3.0, 'rflb', 0.3)
    s.leg.art('f', 0.5, 4.0, BOW, BOW_KEY)
    s.leg.rows(8.5, 10, 'lace')
    points(s.leg, 10.0, 1.0, 1.2)

    # The shoes: satin with a lace cuff and a bow on the ankle.
    boots(s, 'satin', 6)
    folds(s.foot, 'satin', 1.0)
    s.foot.rows(6, 7.6, 'lace')
    trim(s.foot, 'gilt', 7.6, 'rflb', 0.3)
    s.foot.art('f', 0.5, 8.2, BOW, BOW_KEY)
    s.foot.rect('f', 0, 11, 4, 12, 'quilt')
    points(s.foot, 11.6, 0.8, 2.0)

    # The wings: two big ribbon loops, lined with quilting and edged in gold thread.
    wings(s, 'satin', 'wing', 'quilt', 'gilt')
    folds(s.wing, 'satin', 1.0, 'b')
    for y0, y1 in ((2.0, 6.0), (7.5, 11.5), (13.0, 16.5)):
        s.wing.rect('b', 1.5, y0, 7.5, y0 + 0.5, 'gilt')
        s.wing.rect('b', 1.5, y1 - 0.5, 7.5, y1, 'gilt')
        s.wing.rect('b', 1.5, y0, 2.0, y1, 'gilt')
    filigree(s.wing, 'rose', 'gilt', 0.5, 'b', rows=(1, 17))
    s.wing.art('b', 0.0, 0.8, BOW, BOW_KEY)
    trim(s.wing, 'gilt', 0.5, 'bf', 0.5)
    gem(s.wing, 'b', 4.5, 9.2, glow, 1.2, 'gilt', 'diamond', 0.7)


@armor('postmark')
def postmark(s):
    """A parcel worn as a coat. Cream paper, gold thread round it both ways, stamps down the sleeves and a label on the back with
    the wearer's name on it. The name is spelled a little wrong."""
    s.mat('paper', 0xF4E6C6, shine=0.1, grit=0.22).mat('card', 0xE6D2A4, shine=0.05, grit=0.3).mat('white', 0xFFFBF0, shine=0.15, grit=0.12)
    s.mat('thread', 0xEBC25A, shine=0.75, grit=0.06).mat('rose', 0xF28CB2, shine=0.4, grit=0.1).mat('ink', 0x6B2A4A, grit=0.2)
    s.mat('wax', 0xD0405E, shine=0.55, grit=0.1)
    glow = 0xFF9EC4
    key = {'#': 'rose', '$': 'white', '%': ('white', 0.4), 'K': 'wax'}

    # The cap: a cream crown, a gold braid band, a stamp for a badge and an envelope flap over the brow.
    helm(s, 'paper', 'none')
    s.head.cutpoly('f', [(1.0, 3.6), (7.0, 3.6), (6.4, 5.4), (1.6, 5.4)])
    grain(s.head, 'paper', 0.8, 'rlb')
    s.head.rows(0, 2.4, 'card')
    trim(s.head, 'thread', 2.4, 'rlbf', 0.5)
    trim(s.head, 'thread', 1.2, 'rlb', 0.25)
    gem(s.head, 'f', 4, 6.8, 0xD0405E, 1.4, 'thread', 'round', 0.5)
    s.hat.rows(5.6, 7, 'white')
    points(s.hat, 7.0, 1.0, 1.4, 'f')
    s.hat.top('paper', 0, 2.0, 0, 6.0, 8)

    # The coat: paper wrapped both ways in thread, a seal where the strings cross.
    torso(s, 'paper')
    grain(s.body, 'paper', 0.9, 'rflb')
    folds(s.body, 'paper', 0.7, 'rflb')
    s.body.rect('f', 3.4, 0, 4.6, 12, 'thread').rect('f', 0, 5.0, 8, 6.0, 'thread')
    s.body.rect('b', 3.4, 0, 4.6, 12, 'thread').rect('b', 0, 5.0, 8, 6.0, 'thread')
    s.body.rows(10.6, 12, 'card')
    trim(s.body, 'thread', 10.6, 'rflb', 0.4)
    gem(s.body, 'f', 4, 5.5, 0xD0405E, 2.2, 'thread', 'round', 0.6)
    s.body.art('f', 0.4, 0.4, STAMP, key)
    s.body.rect('b', 0.6, 0.8, 3.2, 3.4, 'white')
    s.body.rect('b', 0.8, 1.2, 2.8, 1.4, 'ink').rect('b', 0.8, 1.9, 2.4, 2.1, 'ink').rect('b', 0.8, 2.6, 2.6, 2.8, 'ink')
    stitches(s.body, 'thread', 'f', 0.5, 9.6, 7.5, 9.6)
    rivets(s.body, 'thread', 'f', [(1.0, 10.0), (7.0, 10.0)], 0.5)

    # The sleeves: short cream cuffs with a row of stamps and thread wound round.
    sleeves(s, 'paper', 0, 12)
    grain(s.arm, 'paper', 0.9)
    s.arm.rows(0, 3, 'card').top('card')
    trim(s.arm, 'thread', 3.0, 'rflb', 0.4)
    s.arm.art('f', 0.5, 4.2, STAMP, key)
    s.arm.rows(8.6, 12, 'white')
    trim(s.arm, 'thread', 8.6, 'rflb', 0.4)
    points(s.arm, 11.0, 1.0, 1.4)

    # The trousers: paper with a pink stripe down the outside and a label at the knee.
    s.waist.rows(7, 8, 'thread').rows(8, 12, 'paper')
    grain(s.waist, 'paper', 0.8, 'rflb')
    stitches(s.waist, 'thread', 'f', 0.5, 7.5, 7.5, 7.5)
    tatters(s.waist, 'paper', 10.4, 1.8, 'rflb')
    s.leg.rows(0, 10, 'paper').top('paper')
    grain(s.leg, 'paper', 0.8, 'rflb')
    s.leg.rect('r', 2.0, 0, 3.0, 10, 'rose').rect('l', 1.0, 0, 2.0, 10, 'rose')
    s.leg.rows(0, 2.5, 'card')
    trim(s.leg, 'thread', 2.5, 'rflb', 0.3)
    s.leg.rect('f', 1.0, 4.5, 3.0, 6.5, 'white')
    s.leg.rect('f', 1.3, 5.1, 2.7, 5.3, 'ink').rect('f', 1.3, 5.7, 2.3, 5.9, 'ink')
    s.leg.rows(8.4, 10, 'card')
    points(s.leg, 10.0, 0.9, 1.2)

    # The boots: card with a gold toe and string laces.
    boots(s, 'card', 6)
    grain(s.foot, 'card', 0.8)
    s.foot.rows(6, 7.4, 'white')
    trim(s.foot, 'thread', 7.4, 'rflb', 0.3)
    s.foot.rect('f', 0, 10.8, 4, 12, 'thread')
    stitches(s.foot, 'thread', 'f', 0.8, 8.4, 3.2, 9.8)
    stitches(s.foot, 'thread', 'f', 3.2, 8.4, 0.8, 9.8)
    points(s.foot, 11.6, 0.8, 2.0)
