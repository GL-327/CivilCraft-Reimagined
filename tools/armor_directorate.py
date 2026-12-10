"""The top floor of the capital. The regalia of the one who signed, in deep green with gold leaf and a long black cape lined in
red, and the harness of the guard who stood outside the door, in black lacquer with gold chevrons and a green tabard."""

from armor import *  # noqa: F403


@armor('signatory')
def signatory(s):
    """A long green tailcoat that splits at the back, gold lapels over a white shirt, a red sash of office from shoulder to hip, gold
    epaulettes with a fringe, pinstriped trousers, polished oxfords and a floor length cape of black silk lined in red with a seal on every fold."""
    # C coat, G gilt, K black silk, R wine, S shirt, P pinstripe, X wax seal (lightest tone first in every ramp)
    s.ramp('coat', ['5FAE82', '2F7050', '1A4A34', '0D2B1F'], 'CcdD')
    s.ramp('gilt', ['FFE27A', 'E8B03C', 'B07A24', '643C14'], 'GgoO')
    s.ramp('black', ['484862', '2C2C42', '1A1A28', '0A0A12'], 'KkzZ')
    s.ramp('wine', ['EF5A64', 'B02A36', '70162A'], 'RrU')
    s.ramp('shirt', ['FFFCF0', 'E8DEC8', 'B4A890'], 'SsT')
    s.ramp('stripe', ['5C8E78', '31553F', '1B3326'], 'PpQ')
    s.dot('X', 0xFF5A5A)

    # Helm: a tall black hat with a gold band and a wax seal on the crown, an open face with a gold monocle, a white cravat at the chin.
    h = s.head
    h.map('f', [
        'KKKKKKkk',
        'KKKKKkkz',
        'GGgGGgGo',
        '........',
        '........',
        '........',
        '........',
        'SSsTTsSS',
    ])
    h.map('r', [
        'KKKKKKkk',
        'KKKKKkkz',
        'GGGGGGGo',
        '....kkkk',
        '........',
        '........',
        '........',
        'sSSsTSSs',
    ])
    h.copy('r', 'l', flip=True)
    h.map('b', [
        'KKKKKKkk',
        'KKKKKkkz',
        'GGGGGGGo',
        'kkkkkkkz',
        '.kkzzkz.',
        '........',
        '........',
        'cCcCcCcC',
    ])
    h.map('t', [
        'KKKKKKKk',
        'KKkkkkkz',
        'Kkkgggkz',
        'KkkgXgkz',
        'KkkgggkZ',
        'kkkkkkzZ',
        'kkkkkzzZ',
        'kzzzzzZZ',
    ])

    # Cuirass: a green tailcoat with gold lapels over a white shirt, a red sash from the right shoulder to the left hip, the coat tails split at the back.
    b = s.body
    b.shade('coat')
    b.map('f', [
        'CGGSSGGC',
        'CcGSSGcd',
        'CcgSsgcd',
        'CcggGgcd',
        'CGGoOoGd',
        'cccgGgcd',
        'cccccccd',
        'ooGGGGoo',
        'ccccccdd',
        'ccccccdd',
        'cccccddd',
        'ccddddDD',
    ])
    b.map('f', ['rr', '_rr', '__rr', '___rr', '____rr', '_____rr', '______rr'], x=0, y=1)
    b.map('f', ['RrUU'], x=3, y=7)
    b.map('b', [
        'CCccccdD',
        'CcccccdD',
        'CcccGcdD',
        'CcccgcdD',
        'CcccGcdD',
        'CcccgcdD',
        'CcccGcdD',
        'GGGGGGGG',
        'cccdDcdd',
        'cccdDcdd',
        'ccdDDDdd',
        'cddDDDDD',
    ])
    b.notch('f', 'b', [0, 1, 2, 3, 3, 2, 1, 0])
    b.notch('b', 'b', [0, 1, 4, 5, 5, 4, 1, 0])
    b.map('r', ['CCcc', 'CGGg', 'CgGg', 'Cccd', 'CcRd', 'cRRd', 'ccRd', 'GGGG', 'cccd', 'cccd', 'cddD', 'cdDD'])
    b.copy('r', 'l', flip=True)
    b.map('t', ['CCCCCCCC', 'CGGGGGGd', 'CcccccdD', 'ddddDDDD'])
    b.outline('coat', faces='rflb', borders='b', rows=(7, 12))

    # Arm: a gold epaulette with a fringe, a green sleeve with a gold cuff, a bare forearm and a white glove.
    a = s.arm
    a.map('r', ['GGGG', 'GgGg', 'GoGo', 'CCcc', 'Cccd', 'cccd', 'GgGo', '....', '....', '....', 'SSsS', 'sTsT'])
    a.map('f', ['GGGG', 'GgGg', 'GoGo', 'Cccc', 'Cccd', 'cccd', 'GgGo', '....', '....', '....', 'SSSs', 'sTsT'])
    a.map('l', ['gGgg', 'gogo', 'oooo', 'cccd', 'ccdd', 'cddd', 'gooo', '....', '....', '....', 'sssT', 'TTTT'])
    a.map('b', ['GGGG', 'GgGg', 'GoGo', 'CCcc', 'Cccd', 'cccd', 'GgGo', '....', '....', '....', 'SSsS', 'sTsT'])
    a.map('t', ['GGGG', 'GggG', 'CCcc', 'cccd'])
    a.outline('coat', faces='rflb', borders='b', rows=(3, 6))

    # Leggings: a gold belt buckle, pinstriped trousers with a turn-up, a gold stripe down the outside.
    w = s.waist
    w.shade('stripe', rows=(7, 12), faces='rflb')
    w.map('f', ['GGGGGGGG', 'gGGoOGGg', 'PpPpPpPp', 'PpPpPpPp', 'pQpQpQpQ'], y=7)
    w.map('b', ['GGGGGGGG', 'goooooog', 'PpPpPpPp', 'PpPpPpPp', 'pQpQpQpQ'], y=7)
    w.map('r', ['GGGG', 'gogo', 'GgGg', 'PpPp', 'pQpQ'], y=7)
    w.copy('r', 'l', flip=True)
    g = s.leg
    g.shade('stripe')
    for face in 'fb':
        g.map(face, ['PpPp', 'PpPp', 'PpPp', 'PpPp', 'PpPp', 'PpPp', 'PpPp', 'pQpQ', 'GgGo', 'KKkk', 'KkzZ', 'ZZZZ'])
    g.map('r', ['PGpp', 'PGpp', 'PGpp', 'PGpp', 'PGpp', 'PGpp', 'PGpp', 'pGQQ', 'GgGo', 'KKkk', 'KkzZ', 'ZZZZ'])
    g.map('l', ['pppP', 'pppP', 'pppp', 'pppp', 'pppp', 'pppp', 'pppp', 'pQQQ', 'goog', 'kkkz', 'kzZZ', 'ZZZZ'])
    g.map('t', ['PPPP', 'PppP', 'pppp', 'pQQp'])

    # Oxfords: polished black with a gold toe cap.
    f = s.foot
    f.map('f', ['KKkk', 'Kkzz', 'kzzZ', 'GggG', 'zZZZ', 'ZZZZ'], y=6)
    f.map('r', ['KKkk', 'Kkzz', 'kzzZ', 'GggG', 'zZZZ', 'ZZZZ'], y=6)
    f.map('l', ['kkkz', 'kzzz', 'zzZZ', 'goog', 'ZZZZ', 'ZZZZ'], y=6)
    f.map('b', ['KKkk', 'Kkzz', 'kzzZ', 'kzzZ', 'zZZZ', 'ZZZZ'], y=6)
    f.shade('black', faces='u')

    # Cape: black silk folded in long pleats with a gold hem line at the top, a wax seal on every fold, lined in red.
    wings(s, 'black', 'cape', 'wine', 'gilt')
    cape = s.wing
    cape.vline('b', 3, 2, 20, ('black', 3))
    cape.vline('b', 2, 2, 20, ('black', 0))
    cape.vline('b', 7, 2, 20, ('black', 3))
    cape.vline('b', 6, 2, 20, ('black', 0))
    cape.map('b', ['GGGGGGGGGG', 'gggggggggg'], y=0)
    for (x, y) in ((2, 5), (6, 10), (2, 15)):
        cape.map('b', ['Xr', 'rU'], x=x, y=y)
    cape.map('f', ['RRRRRRRRRR', 'rrrrrrrrrr'])
    for x in (3, 7):
        cape.vline('f', x, 2, 20, ('wine', 2))
    cape.notch('b', 'b', [0, 1, 2, 3, 2, 1, 3, 2, 1, 0])
    cape.notch('f', 'b', [0, 1, 2, 3, 1, 2, 3, 2, 1, 0])
    cape.outline('black', faces='b', borders='b')
    cape.outline('wine', faces='f', borders='b')


@armor('doorguard')
def doorguard(s):
    """Plate lacquered black and edged in gold leaf. Gold chevrons climb the breast, a green tabard hangs front and back to a point, the
    shoulders are broad plated shells and red jewels sit where a mark of rank would go. It is the harness of someone paid to stand in one place."""
    # L lacquer, G gilt, B baize tabard, S steel, J red jewel
    s.ramp('lacquer', ['7678A0', '4C4E70', '34364E', '1E1F32', '0A0A14'], 'LlkzZ')
    s.dot('K', 0x14152A)
    s.ramp('gilt', ['FFE27A', 'E8B03C', 'B07A24', '643C14'], 'GgoO')
    s.ramp('baize', ['5AAE80', '2C7050', '184A36'], 'BbN')
    s.ramp('steel', ['D4DCE8', '8E9AAE', '505A70'], 'SsT')
    s.dot('J', 0xFF4040).dot('j', 0x8A1424)

    # Helm: a closed sallet with a gold comb, a brass brow, one long red slit and a vented chin guard.
    h = s.head
    h.shade('lacquer')
    h.streak('lacquer', (0,), period=7)
    h.map('f', [
        'LLLGgLkk',
        'LlLGgLkK',
        'GGGGGGGo',
        'lzzzzzzk',
        'zJJJJJJz',
        'LlzzzzkK',
        'LlKzKzkk',
        'lkkzzkkk',
    ])
    h.map('r', [
        'LLLGgLLl',
        'LlLGgLll',
        'GGGGGGGo',
        'lllzzzzz',
        'lllzJJJJ',
        'LllzzzkK',
        'LllKzKkk',
        'lkkkzzkk',
    ])
    h.copy('r', 'l', flip=True)
    h.map('b', [
        'LLLGgLkk',
        'LlLGgLkK',
        'GGGGGGGo',
        'lllzzlkk',
        'lllzzlkk',
        'LllzzlkK',
        'LllzzlkK',
        'lkkzzkkk',
    ])
    h.map('t', [
        'LLLGgLkk',
        'LlLGgLkk',
        'LlLGgLkk',
        'LllGglkk',
        'LllGglkk',
        'LllGglkk',
        'lllGgkkk',
        'lkkogkkk',
    ])
    h.outline('lacquer', faces='rflb', borders='b')

    # Cuirass: two gold chevrons that end in a red jewel, a gold belt, a green tabard cut to a point.
    b = s.body
    b.shade('lacquer')
    b.streak('lacquer', (0,), period=6)
    b.map('f', [
        'LGLLLLGl',
        'LlGLLGlk',
        'LllGGlkk',
        'LGlllLGk',
        'LlGlkGlk',
        'LllJJlkk',
        'GGGGGGGg',
        'BBBBBBBb',
        'BbBBBBbN',
        'BbbBBbbN',
        'bbbbbbNN',
        'bbbNNbNN',
    ])
    b.map('b', [
        'LLLLLLkk',
        'LlGGGGlk',
        'LlLGGLkk',
        'LlLLLLkk',
        'LlllllkK',
        'LllJJlkK',
        'GGGGGGGg',
        'BBBBBBBb',
        'BbBGGBbN',
        'BbbBBbbN',
        'bbbbbbNN',
        'bbbNNbNN',
    ])
    b.notch('f', 'b', [4, 3, 2, 0, 0, 2, 3, 4])
    b.notch('b', 'b', [4, 3, 2, 0, 0, 2, 3, 4])
    b.map('r', ['LLll', 'LGGl', 'LlGl', 'LlGk', 'Lllk', 'LlJk', 'GGGg', 'BBBb', 'BbBb', 'bbbN', 'bbNN', 'bNNN'])
    b.copy('r', 'l', flip=True)
    b.map('t', ['LLLLLLLL', 'LGGGGGGl', 'LlllllkK', 'zzzzzzzz'])
    b.outline('lacquer', faces='fb', borders='b', rows=(0, 7))
    b.outline('baize', faces='fb', borders='b', rows=(7, 12))

    # Arm: a broad shell with gold edges and a jewel, a bare elbow, a plated gauntlet with two gold bands.
    a = s.arm
    a.map('r', ['LLLL', 'LGGl', 'LlJl', 'Llll', 'GGGg', '....', '....', 'LLlk', 'GGGg', 'lzzk', 'GggG', 'zZZZ'])
    a.map('f', ['LLLL', 'LGGl', 'LlJl', 'Llll', 'GGGg', '....', '....', 'LLlk', 'GGGg', 'lzzk', 'GggG', 'zZZZ'])
    a.map('l', ['llll', 'lGGk', 'llkk', 'lkkk', 'gooo', '....', '....', 'lllk', 'gooo', 'lzzk', 'gooo', 'ZZZZ'])
    a.map('b', ['LLLL', 'LlGl', 'Llll', 'Llkk', 'GGGg', '....', '....', 'LLlk', 'GGGg', 'lzzk', 'GggG', 'zZZZ'])
    a.map('t', ['LLLL', 'LGGl', 'Llll', 'lkkk'])
    a.outline('lacquer', faces='rflb', borders='b', rows=(0, 5))

    # Leggings: gold belt, black faulds in two plates, cuisses with a gold edge, a gold knee cop with a jewel, plain greaves.
    w = s.waist
    w.shade('lacquer', rows=(7, 12), faces='rflb')
    w.map('f', ['GGGGGGGG', 'LLLLLLLl', 'LlllllkK', 'GGGGGGGg', 'lzzzzzkk'], y=7)
    w.map('b', ['GGGGGGGG', 'LLLLLLLl', 'LlllllkK', 'GGGGGGGg', 'lzzzzzkk'], y=7)
    w.map('r', ['GGGG', 'LLLl', 'Lllk', 'GGGg', 'lzkk'], y=7)
    w.copy('r', 'l', flip=True)
    w.notch('f', 'b', [0, 1, 0, 0, 0, 0, 1, 0])
    g = s.leg
    g.shade('lacquer')
    g.map('f', ['LLLl', 'Llll', 'Lllk', 'Lllk', 'GGGg', 'GJJg', 'goog', 'LLlk', 'Lllk', 'lzzk', 'zZZZ', 'ZZZZ'])
    g.map('r', ['LLll', 'Llll', 'Lllk', 'Lllk', 'GGGg', 'GJJg', 'goog', 'LLlk', 'Lllk', 'lzzk', 'zZZZ', 'ZZZZ'])
    g.map('l', ['llll', 'lllk', 'llkk', 'llkk', 'gooo', 'gjoo', 'oooo', 'lllk', 'llkk', 'lzzk', 'zZZZ', 'ZZZZ'])
    g.map('b', ['LLll', 'Llll', 'Lllk', 'Lllk', 'GGGg', 'gooo', 'oooo', 'LLlk', 'Lllk', 'lzzk', 'zZZZ', 'ZZZZ'])
    g.map('t', ['LLLL', 'Llll', 'lllk', 'zzzz'])

    # Sabatons: a gold cuff, black plates and a toe that comes to a point.
    f = s.foot
    f.map('f', ['GGGG', 'LLlk', 'Lllk', 'GgoG', 'lzzk', 'ZZZZ'], y=6)
    f.map('r', ['GGGg', 'LLlk', 'Lllk', 'GgoG', 'lzzk', 'ZZZZ'], y=6)
    f.map('l', ['gooo', 'lllk', 'llkk', 'gooo', 'zzzk', 'ZZZZ'], y=6)
    f.map('b', ['GGGG', 'LLlk', 'Lllk', 'lzzk', 'zzZZ', 'ZZZZ'], y=6)
    f.shade('lacquer', faces='u')
