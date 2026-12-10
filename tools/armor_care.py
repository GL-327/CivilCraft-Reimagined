"""Care packages: two sets of wrapped armour. Ribbonwrap is pink satin and quilting tied up in bows, with a pair of bow wings.
Postmark is a parcel worn as a coat: cream paper folded like an envelope, twine round it both ways, a wax seal and a cancelled stamp."""

from armor import *  # noqa: F403


@armor('ribbonwrap')
def ribbonwrap(s):
    """Satin the colour of the inside of a shell, quilted where it has to take a hit and tied with a bow wherever a bow fits. A ruffled skirt
    over bare shins, puffed sleeves, ribbons crossed up the legs like ballet shoes and two big loops of ribbon for wings."""
    # P satin, W lace, G gilt, U plum (lightest tone first in every ramp)
    s.ramp('satin', ['FFC4DC', 'F67EAE', 'C94882', '7E2A5A'], 'PpqQ')
    s.ramp('quilt', ['FFFFFF', 'FFE6D2', 'EDB6A6'], 'WwY')
    s.ramp('gilt', ['FFE890', 'EDB63C', 'A8701E', '60380F'], 'GgoO')
    s.ramp('plum', ['A04A7A', '66284E', '361430'], 'UuV')

    # Helm: a satin bonnet with a lace ruffle, an open face, a gold knot and two loops tied under the chin, a bow on the crown.
    h = s.head
    h.map('f', [
        'PPPPpppq',
        'PpppppqQ',
        'WwWwWwWw',
        'p......q',
        'p......q',
        'q......Q',
        'q......Q',
        'qPGGGGpQ',
    ])
    h.map('r', [
        'PPPPpppq',
        'PpppppqQ',
        'WwWwWwWw',
        'ppppqq..',
        'pppqqq..',
        'ppqqqQ..',
        'pqqQQQ..',
        'qqGGqQQ.',
    ])
    h.copy('r', 'l', flip=True)
    h.map('b', [
        'PPPpppqq',
        'PpppppqQ',
        'WwWwWwWw',
        'pppGGppq',
        'ppqGGqqq',
        'pqqGGqqQ',
        'qqqGGqQQ',
        'qqQooQQQ',
    ])
    h.map('t', [
        'PPPPPPpp',
        'PUUPPUUq',
        'UPPUUPPu',
        'UPGGGGPu',
        'UPGOOGPu',
        'UPPUUPPu',
        'PUUqqUUq',
        'ppqqqqQQ',
    ])
    h.outline('satin', faces='rflb', borders='', rows=(0, 3))

    # Cuirass: a lace collar over a satin bodice, a big heart quilted in white with a plum outline, a wide sash and a bow at the back.
    b = s.body
    b.shade('satin')
    b.map('f', [
        'WwWwWwWw',
        'PpGGGGpq',
        'VVPPPPVV',
        'VWWVVWWV',
        'VWWWWWWV',
        'PVWWWWVq',
        'ppVWWVqq',
        'qqpVVpqQ',
        'GGggggGG',
        'PpPpPpPp',
        'WwWwWwWw',
        'pqpqpqpq',
    ])
    b.map('b', [
        'WwWwWwWw',
        'PpUUUUpq',
        'PUUGGUUq',
        'UPGooGPu',
        'UPPuuPPu',
        'PUUGGUUq',
        'pUGGGGUq',
        'qqpGGpqQ',
        'GGggggGG',
        'PpPpPpPp',
        'WwWwWwWw',
        'pqpqpqpq',
    ])
    b.notch('f', 'b', [0, 1, 0, 1, 0, 1, 0, 1])
    b.notch('b', 'b', [1, 0, 1, 0, 1, 0, 1, 0])
    b.map('r', ['WwWw', 'PpGg', 'PpUu', 'ppuq', 'pqqQ', 'pqQQ', 'qqQQ', 'qQQQ', 'GGgg', 'PpPp', 'WwWw', 'pqpq'])
    b.copy('r', 'l', flip=True)
    b.map('t', ['WWWWWWWW', 'WwwwwwwW', 'PpppppqQ', 'qqqqQQQQ'])

    # Arm: a puffed sleeve with a lace cuff, a bare forearm and a gold cuff with a plum ribbon.
    a = s.arm
    a.map('r', ['PPPp', 'Pppp', 'Pppq', 'pqqQ', 'WwWw', '....', '....', '....', '....', 'UuUu', 'GGGg', 'oooo'])
    a.map('f', ['PPPp', 'Pppq', 'Pppq', 'pqqQ', 'WwWw', '....', '....', '....', '....', 'UuUu', 'GGGg', 'oooo'])
    a.map('l', ['pppq', 'ppqq', 'pqqQ', 'qqQQ', 'wYwY', '....', '....', '....', '....', 'uuuV', 'gooo', 'OOOO'])
    a.map('b', ['PPPp', 'Pppp', 'Pppq', 'pqqQ', 'WwWw', '....', '....', '....', '....', 'UuUu', 'GGGg', 'oooo'])
    a.map('t', ['PPPP', 'Pppp', 'pppq', 'pqqQ'])
    a.outline('satin', faces='rflb', borders='', rows=(0, 4))

    # Leggings: a ruffled skirt in two lace tiers, satin bloomers with a lace garter, bare shins.
    w = s.waist
    w.shade('satin', rows=(7, 12), faces='rflb')
    w.map('f', ['GGggggGG', 'PpPpPpPp', 'WwWwWwWw', 'pqpqpqpq', 'WwWwWwWw'], y=7)
    w.map('b', ['GGggggGG', 'PpPpPpPp', 'WwWwWwWw', 'pqpqpqpq', 'WwWwWwWw'], y=7)
    w.map('r', ['GGgg', 'PpPp', 'WwWw', 'pqpq', 'WwWw'], y=7)
    w.copy('r', 'l', flip=True)
    w.notch('f', 'b', [0, 1, 0, 1, 0, 1, 0, 1])
    w.notch('b', 'b', [1, 0, 1, 0, 1, 0, 1, 0])
    g = s.leg
    g.map('f', ['PPPp', 'Pppp', 'ppqq', 'pqqQ', 'WwWw', 'UuUu', '....', '....', '....', '....', '....', '....'])
    g.map('r', ['PPPp', 'Pppp', 'ppqq', 'pqqQ', 'WwWw', 'UuUu', '....', '....', '....', '....', '....', '....'])
    g.map('l', ['pppq', 'ppqq', 'pqqQ', 'qqQQ', 'wYwY', 'uuuV', '....', '....', '....', '....', '....', '....'])
    g.map('b', ['PPPp', 'Pppp', 'ppqq', 'pqqQ', 'WwWw', 'UuUu', '....', '....', '....', '....', '....', '....'])
    g.map('t', ['PPPP', 'Pppp', 'ppqq', 'qqQQ'])

    # Ballet slippers: ribbons crossed up a bare ankle, a satin toe with a lace tip.
    f = s.foot
    f.map('f', ['U..u', '.UU.', '.uU.', 'u..U', 'PPpp', 'WWww'], y=6)
    f.map('r', ['U..u', '.Uu.', '.uU.', 'u..U', 'PPpp', 'WWww'], y=6)
    f.map('l', ['u..U', '.uU.', '.Uu.', 'U..u', 'pqqq', 'wYYY'], y=6)
    f.map('b', ['U..u', '.UU.', '.uU.', 'u..U', 'Ppqq', 'qqQQ'], y=6)
    f.shade('satin', faces='u')

    # Wings: two loops of satin ribbon tied with a gold knot, quilted white on the inside.
    wings(s, 'satin', 'wing', 'quilt', 'satin')
    wg = s.wing
    wg.map('b', [
        '__UUUUU___',
        '_UPPPPPU__',
        'UPppppqqU_',
        'UPpqqqQQU_',
        'UpqQQQQQU_',
        '_UqQQQQU__',
        '__UUUUUU__',
        '_GGUU_____',
        'GGoGUUUU__',
        'GoOGUPPPU_',
        '_GGUPpppqU',
        '__UPpqqQQU',
        '__UpqQQQU_',
        '___UqQQU__',
        '____UUU___',
    ], y=1)
    for y, row in enumerate(WING_SHAPES['wing']):
        for x, ch in enumerate(row):
            if ch != '#':
                wg.put('b', x, y, None)
            elif y % 2 == 0 and x % 2 == y // 2 % 2:
                wg.dots('f', 'Y', (9 - x, y))
    wg.outline('satin', faces='b', borders='b')


@armor('postmark')
def postmark(s):
    """A parcel worn as a coat. Cream paper folded like an envelope, the flap down over the chest under a wax seal, twine round it both ways,
    a stamp cancelled with wavy lines and a label on the back with the wearer's name on it. The name is spelled a little wrong."""
    # P paper, T twine, W wax, I ink, R stamp rose, K card (lightest tone first in every ramp)
    s.ramp('paper', ['FFFDF2', 'F4E6C6', 'D2B98A', '977C54'], 'PpqQ')
    s.ramp('twine', ['FFE27A', 'D29A30', '8A5A1C'], 'TtU')
    s.ramp('wax', ['FF7A90', 'C8304E', '7A1830'], 'WwX')
    s.ramp('ink', ['8A4A70', '52264A'], 'Ii')
    s.ramp('rose', ['FFB4CC', 'E8628E'], 'Rr')
    s.ramp('card', ['D8B478', 'A8844C', '6E4E2C'], 'KkJ')

    # Helm: a paper box with a folded flap over the brow, a letter slot cut for the eyes and a label under it.
    h = s.head
    h.shade('paper')
    h.map('f', [
        'PPPPPPPq',
        'PqPPPPqQ',
        'pQqPPqQp',
        'TtQqqQtT',
        'p......q',
        'p......q',
        'qIiIiIiQ',
        'qiIiIiIQ',
    ])
    h.map('r', [
        'PPPPPPPq',
        'PpPPPPpq',
        'ppqpqppQ',
        'TtTtTtTt',
        'ppppqqqq',
        'pppqqqqq',
        'pqqqqqqQ',
        'qqqqQQQQ',
    ])
    h.copy('r', 'l', flip=True)
    h.map('b', [
        'PPPPPPPq',
        'PpPPPPpq',
        'ppppppqQ',
        'TtTtTtTt',
        'ppppppqQ',
        'pppTtpqQ',
        'pqqTtqqQ',
        'qqqUUQQQ',
    ])
    h.map('t', [
        'PPPPPPPq',
        'PpppppqQ',
        'PpqppqqQ',
        'PpqTtqqQ',
        'PpqtTqqQ',
        'PpqppqqQ',
        'ppqqqqQQ',
        'qqQQQQQQ',
    ])
    h.outline('paper', faces='rflb', borders='', rows=(3, 8))

    # Cuirass: the envelope flap folded down in a V under a wax seal, twine across and down, a folded paper hem.
    b = s.body
    b.shade('paper')
    b.map('f', [
        'QPPPPPPQ',
        'qQPPPPQq',
        'qqQPPQqq',
        'qqqQQqqq',
        'ppqWWqpp',
        'pppwWwpp',
        'ppqqXqqp',
        'TtTtTtTt',
        'pppTtppq',
        'pppTtppq',
        'qppTtpqQ',
        'qqqUUqQQ',
    ])
    b.map('b', [
        'PPPPPPPq',
        'PpppppqQ',
        'pIIIIIIq',
        'pIiiiiiq',
        'pqIIIiIq',
        'pqiiiiiq',
        'pqqqqqqQ',
        'TtTtTtTt',
        'pppTtppq',
        'pppTtppq',
        'qppTtpqQ',
        'qqqUUqQQ',
    ])
    b.notch('f', 'b', [0, 1, 2, 1, 1, 2, 1, 0])
    b.notch('b', 'b', [1, 2, 1, 0, 0, 1, 2, 1])
    b.map('r', ['PPPq', 'pQPq', 'ppQp', 'pppq', 'pqqq', 'pqqQ', 'ppqQ', 'TtTt', 'pppq', 'pppq', 'qppQ', 'qqQQ'])
    b.copy('r', 'l', flip=True)
    b.map('t', ['PPPPPPPP', 'PpppppqQ', 'ppqqqqQQ', 'qQQQQQQQ'])

    # Arm: paper sleeves with a cancelled stamp at the shoulder, a twine cuff, bare forearm, a twine wrist.
    a = s.arm
    a.map('r', ['PPPp', 'RRRR', 'RrrR', 'IiIi', 'pqqQ', 'TtTt', '....', '....', '....', '....', 'tUtU', 'UUUU'])
    a.map('f', ['PPPp', 'RRRR', 'RrrR', 'iIiI', 'pqqQ', 'TtTt', '....', '....', '....', '....', 'tUtU', 'UUUU'])
    a.map('l', ['pppq', 'pppq', 'ppqq', 'pqqQ', 'qqQQ', 'tUtU', '....', '....', '....', '....', 'tUtU', 'UUUU'])
    a.map('b', ['PPPp', 'Pppq', 'ppqq', 'pqqq', 'pqqQ', 'TtTt', '....', '....', '....', '....', 'tUtU', 'UUUU'])
    a.map('t', ['PPPP', 'Pppp', 'pppq', 'pqqQ'])
    a.outline('paper', faces='rflb', borders='', rows=(0, 5))

    # Leggings: paper hips under twine, paper thighs with a folded edge, bare knees, card shins.
    w = s.waist
    w.shade('paper', rows=(7, 12), faces='rflb')
    w.map('f', ['TtTtTtTt', 'pppTtppq', 'pppTtppq', 'qppTtpqQ', 'qqqUUqQQ'], y=7)
    w.map('b', ['TtTtTtTt', 'pppTtppq', 'pppTtppq', 'qppTtpqQ', 'qqqUUqQQ'], y=7)
    w.map('r', ['TtTt', 'pppq', 'pppq', 'qppQ', 'qqQQ'], y=7)
    w.copy('r', 'l', flip=True)
    w.notch('f', 'b', [0, 1, 2, 1, 1, 2, 1, 0])
    g = s.leg
    g.map('f', ['PPPp', 'Pppq', 'pppq', 'pqqQ', 'TtTt', '....', '....', 'KKKk', 'KkkJ', 'kkJJ', 'TtTt', 'JJJJ'])
    g.map('r', ['PPPp', 'Pppq', 'pppq', 'pqqQ', 'TtTt', '....', '....', 'KKKk', 'KkkJ', 'kkJJ', 'TtTt', 'JJJJ'])
    g.map('l', ['pppq', 'ppqq', 'pqqQ', 'qqQQ', 'tUtU', '....', '....', 'kkkJ', 'kkJJ', 'kJJJ', 'tUtU', 'JJJJ'])
    g.map('b', ['PPPp', 'Pppq', 'pppq', 'pqqQ', 'TtTt', '....', '....', 'KKKk', 'KkkJ', 'kkJJ', 'TtTt', 'JJJJ'])
    g.map('t', ['PPPP', 'Pppp', 'pppq', 'pqqQ'])

    # Boots: card boxes taped shut, a twine strap across the instep.
    f = s.foot
    f.map('f', ['TTTT', 'KKKk', 'KkkJ', 'TtTt', 'kkJJ', 'JJJJ'], y=6)
    f.map('r', ['TTTT', 'KKKk', 'KkkJ', 'TtTt', 'kkJJ', 'JJJJ'], y=6)
    f.map('l', ['tttt', 'kkkJ', 'kkJJ', 'tUtU', 'kJJJ', 'JJJJ'], y=6)
    f.map('b', ['TTTT', 'KKKk', 'KkkJ', 'kkJJ', 'kJJJ', 'JJJJ'], y=6)
    f.shade('card', faces='u')
