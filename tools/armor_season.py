"""The season batch: the Feltcoat of Deepfrost and the Gourd of Emberfall."""

from armor import *  # noqa: F403


def limb(p, f, r, b=None, l=None, y=0):
    """Paints the four sides of an arm, leg or boot; the back and the inner side repeat the front and the outer side unless given."""
    p.map('f', f, y=y).map('r', r, y=y).map('b', b or f, y=y).map('l', l or r, y=y)


@armor('feltcoat')
def feltcoat(s):
    """A long double-breasted winter coat in grey felt: a deep collar and a wound scarf, two columns of red buttons, a flared skirt that
    parts at the front and hems in rime, and a woollen cap with ear flaps and a red bobble."""
    # F felt, R scarf, C cream thread, I rime, U a button
    s.ramp('felt', ['C4CEDA', '929DAD', '646F82', '3A4354'], 'FfdD')
    s.ramp('scarf', ['F26A4E', 'BC3A25', '6E1D16'], 'RrQ')
    s.ramp('cream', ['FFF6DC', 'E3D2AA', 'B09C78'], 'Ccy')
    s.ramp('rime', ['FFFFFF', 'D2EAF6', '93BDD8'], 'Iiz')
    s.dot('U', 0xFF4B33)

    # Helm: a knit cap rolled at the brim, two ear flaps hanging in tabs, an open face and a scarf wound over the chin.
    h = s.head
    h.shade('felt')
    h.map('f', [
        'FfFfFfFd',
        'FfFfFfFd',
        'CcCcCcCy',
        'Fd....dD',
        'Fd....dD',
        'fd....dD',
        'RrRrRrRQ',
        '.RrRRrQ.',
    ])
    h.map('r', [
        'FfFfFfFd',
        'FfFfFfFd',
        'CcCcCcCy',
        'FFFFFd..',
        'FFFFfd..',
        '.FFfd...',
        'RrRrRrRQ',
        '.RrRrRQ.',
    ])
    h.copy('r', 'l', flip=True)
    h.map('b', [
        'FfFfFfFd',
        'FfFfFfFd',
        'CcCcCcCy',
        'FfFfFfFd',
        'FfFfFfdD',
        'RrRrRrRQ',
        'RrQRrQRr',
        '.RrRrRr.',
    ])
    h.map('t', [
        'FfFfFfFd',
        'FfFRRfFd',
        'FfRRrFfd',
        'FfFrQfFd',
        'FfFfFfFd',
        'FfFfFfFd',
        'FfFfFfdd',
        'dddddddd',
    ])
    h.outline('felt', faces='rflb', borders='b', rows=(0, 6))

    # Coat: a scarf at the neck with a tail down the left, a lapped front with two columns of buttons and a flared skirt that parts.
    b = s.body
    b.shade('felt')
    b.checker('felt', 0, faces='fb')
    b.map('f', [
        'FFRRRRFd',
        'FRrRrRQd',
        'FfRrQdFd',
        'FURrdUFD',
        'FfRQdfFD',
        'FURrdUFD',
        'FfQrdfFD',
        'FUFfdUFD',
        'FfffdfFD',
        'FUffdUFD',
        'dFfFfdFD',
        'IiIiziIi',
    ])
    b.map('b', [
        'FFRRRRFd',
        'FRrRrRQd',
        'FfRrQQFd',
        'FfRrQdfD',
        'FfFfdfFD',
        'FfFddfFD',
        'FfDDDfFD',
        'FfFfdfFD',
        'FfFfdfFD',
        'FfFfdfFD',
        'dFfFfdFD',
        'IiIiziIi',
    ])
    b.map('r', ['FRrd', 'FRrd', 'FfFd', 'FfdD', 'FfdD', 'FfdD', 'FfdD', 'FfdD', 'FfdD', 'FfdD', 'dFfD', 'IiIz'])
    b.copy('r', 'l', flip=True)
    b.map('t', ['FFFFFFFF', 'RrRrRrRQ', 'FfFfFfFd', 'dddddddd'])
    b.notch('f', 'b', [0, 0, 1, 2, 2, 1, 0, 0])
    b.notch('b', 'b', [0, 0, 0, 1, 1, 0, 0, 0])
    b.outline('felt', faces='fb', borders='b', rows=(9, 12))

    # Sleeves: a yoke seam, long felt to the elbow, a turned cuff with a button and a rime edge. The hand stays bare.
    a = s.arm
    limb(a, [
        'FFFF', 'dfFd', 'FfFd', 'FfFd', 'FfFd', 'FfFd', 'FfFd', 'CcCc', 'CUcy', 'IiIz', '....', '....',
    ], [
        'FFFf', 'dfFd', 'FfFd', 'FfFd', 'FfFd', 'FfFd', 'FfFd', 'CcCc', 'CcUy', 'IiIz', '....', '....',
    ])
    a.map('t', ['FFFF', 'FffD', 'FffD', 'dddd'])
    a.checker('felt', 0, faces='rflb', rows=(1, 7))

    # Skirt: the coat flares to the knee and parts in a vee, rime along the hem. A dark seam where the panels meet.
    w = s.waist
    w.map('f', ['dFfFfdFD', 'FfFfdFfD', 'FfFd.FfD', 'FfF..FfD', 'IiI..zIz'], y=7)
    w.map('b', ['dFfFfdFD', 'FfFfdFfD', 'FfFfdFfD', 'FfFfdFfD', 'IiIiziIz'], y=7)
    w.map('r', ['dFfD', 'FfFD', 'FfFD', 'FfdD', 'IiIz'], y=7)
    w.copy('r', 'l', flip=True)
    g = s.leg
    limb(g, [
        'FfFd', 'FfFd', 'FfFd', 'FfdD', 'FfdD', 'IiIz', 'DdDD', 'dDdD', 'DdDD', 'dDdD', 'DdDD', 'dDdD',
    ], [
        'FfFd', 'FfFd', 'FfFd', 'FfdD', 'FfdD', 'IiIz', 'DdDD', 'dDdD', 'DdDD', 'dDdD', 'DdDD', 'dDdD',
    ])
    g.notch('f', 't', [0, 0, 0, 0])
    f = s.foot
    limb(f, ['IiIz', 'CcCy', 'dDdD', 'DdDD', 'dDdD', 'DDDD'], ['IiIz', 'CcCy', 'dDdD', 'DdDD', 'dDdD', 'DDDD'], y=6)
    f.shade('felt', faces='u')


@armor('gourd')
def gourd(s):
    """A harvest pumpkin worn whole: the chest is one fat ribbed gourd with a lit crescent mouth, a curled stem rises at the neck, vines
    wind down the arms and the skirt is a ring of smaller gourds."""
    # P rind, G stem and vine, Y and E the light inside
    s.ramp('rind', ['FFBA4C', 'F28A1E', 'C45A10', '7B3209'], 'PpqQ')
    s.ramp('vine', ['A6DA52', '62A02C', '2F6120'], 'Ggn')
    s.dot('Y', 0xFFF07A).dot('E', 0xFF9A14)

    # Helm: a small pumpkin, a stem curling up at the crown, two slanted eyes and a jagged grin all lit from inside.
    h = s.head
    h.shade('rind')
    h.map('f', [
        'PPpGgpPq',
        'PpppppqQ',
        'PQYQQYQq',
        'PYYQQYYq',
        'PQQEEQQq',
        'PYQYYQYq',
        'pQYYYYQq',
        '.qqqqqQ.',
    ])
    h.map('r', [
        'PPpppGgp',
        'PpppppqQ',
        'PpppppEq',
        'ppqpppqq',
        'PppqpppQ',
        'pqpqppEq',
        'pqpqpqqQ',
        '.qqqqqQ.',
    ])
    h.copy('r', 'l', flip=True)
    h.map('b', [
        'PPpGgpPq',
        'PpppGqqQ',
        'PpqpppqQ',
        'pqppqppq',
        'PppqpqpQ',
        'pqpqpqpq',
        'pqqpqqqQ',
        '.qqqqqQ.',
    ])
    h.map('t', [
        'PPPPPPPp',
        'PpppGGpq',
        'PppGgGpq',
        'PppGggpq',
        'PpppGgpq',
        'PppppgGq',
        'pppppgGq',
        'qqqqqqqq',
    ])
    h.outline('rind', faces='rflb', borders='b')

    # Cuirass: five fat lobes round a belly with seams between them, a ring of leaves at the neck, a lit crescent mouth, a scalloped hem.
    b = s.body
    b.shade('rind')
    b.map('f', [
        'GggGgGgG',
        'PGnGGnGq',
        'PpqppqpQ',
        'PpqpppqQ',
        'PQYQQYQQ',
        'PqQYYQqQ',
        'PpqQQqpQ',
        'PpqppqpQ',
        'PpqppqpQ',
        'PpqppqpQ',
        'pqQpqQpq',
        '.qQ.qQ..',
    ])
    b.map('b', [
        'GggGgGgG',
        'PGnGGnGq',
        'PpqppqpQ',
        'PpqppqpQ',
        'PpqppqpQ',
        'PpqppqpQ',
        'PpqppqpQ',
        'PpqppqpQ',
        'PpqppqpQ',
        'PpqppqpQ',
        'pqQpqQpq',
        '.qQ.qQ..',
    ])
    b.map('r', ['GgGg', 'PGnq', 'PqpQ', 'PqpQ', 'PqpQ', 'PqpQ', 'PqpQ', 'PqpQ', 'PqpQ', 'PqpQ', 'pqQp', '.qQ.'])
    b.copy('r', 'l', flip=True)
    b.map('t', ['GGGGGGGG', 'GgGgGgGn', 'PpppppqQ', 'qqqqqqqq'])
    b.outline('rind', faces='fb', borders='b', rows=(9, 12))

    # A small pumpkin on each shoulder with its own stem, a vine wound down the bare forearm.
    a = s.arm
    limb(a, [
        'PGgP', 'PpqQ', 'pqpQ', 'qQQq', 'G...', '.gG.', '..gG', '.gG.', 'gG..', '.gG.', '..gn', '....',
    ], [
        'PGgp', 'PpqQ', 'pqpQ', 'qQQq', 'G...', '.gG.', '..gG', '.gG.', 'gG..', '.gG.', '..gn', '....',
    ])
    a.map('t', ['PGGP', 'PpgQ', 'PpqQ', 'qqqq'])
    a.outline('rind', faces='rflb', borders='b', rows=(0, 4))

    # Skirt of little gourds: each hip a pumpkin, thighs bare, shins wrapped in a vine, boots that are pumpkins too.
    w = s.waist
    w.map('f', ['GgGgGgGg', 'PpqPpqPp', 'pqQpqQpq', 'qQ.qQ.qQ', '.....q..'], y=7)
    w.map('b', ['GgGgGgGg', 'PpqPpqPp', 'pqQpqQpq', 'qQ.qQ.qQ', '.....q..'], y=7)
    w.map('r', ['GgGg', 'PpqP', 'pqQp', 'qQ.q', '....'], y=7)
    w.copy('r', 'l', flip=True)
    g = s.leg
    limb(g, [
        'PpqP', 'pqQp', 'qQqQ', '....', '....', 'Gg..', '.gG.', '..gG', '.gG.', 'gG..', '.gG.', '..gn',
    ], [
        'PpqP', 'pqQp', 'qQqQ', '....', '....', 'Gg..', '.gG.', '..gG', '.gG.', 'gG..', '.gG.', '..gn',
    ])
    f = s.foot
    limb(f, ['PpqP', 'PpqQ', 'pqpQ', 'qpQQ', 'qQQq', 'GgQG'], ['PpqP', 'PpqQ', 'pqpQ', 'qpQQ', 'qQQq', 'GgQG'], y=6)
    f.shade('rind', faces='u')
