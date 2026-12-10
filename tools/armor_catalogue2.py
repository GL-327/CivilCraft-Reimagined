"""N-58-LR, the Lamp Room: the top of a lighthouse at the size of a person. Whitewashed tower with a red band, the brass of the
gallery and a lens that still turns. Its cape is the beam, stopped at the angle it had when the copy was taken."""

from armor import *  # noqa: F403


@armor('lamp_room')
def lamp_room(s):
    """The tower as a person: a copper dome with lantern windows for a head, a whitewashed shaft that narrows towards the top with a red
    spiral round it, a lens as wide as the chest ringed in brass, a gallery rail at the hip and a stone base with a door. The cape is the beam."""
    # L lime, R band, B brass, P patina, I iron, T stone, D door, Y lens (lightest tone first in every ramp)
    s.ramp('lime', ['FFFFFF', 'F0ECDE', 'C6BEAA', '8C8674'], 'LlmM')
    s.ramp('band', ['EE6050', 'B03430', '701C20'], 'RrZ')
    s.ramp('brass', ['FFE49A', 'DCA84C', '9E6A2A', '5E3A16'], 'BbnN')
    s.ramp('patina', ['B4F4D8', '55A084', '2E6A54', '173C34'], 'PpqQ')
    s.ramp('iron', ['6A7480', '404650', '24282E'], 'IiJ')
    s.ramp('stone', ['D8D3C4', 'B8B3A4', '8A8572', '58543F'], 'TtuU')
    s.ramp('wood', ['94622F', '5E3C1E', '30200E'], 'DdV')
    s.dot('Y', 0xFFC83A).dot('y', 0xFFEE96).dot('W', 0xFFFFE0)

    # Helm: a verdigris copper dome with a brass finial, a ring of lantern windows lit amber between iron frames, a brass sill, whitewashed neck.
    h = s.head
    h.shade('patina')
    h.streak('patina', (0,), period=7)
    h.map('f', [
        'PPPPPPpq',
        'PpppppqQ',
        'BBBBBBBb',
        'IYyIIyYI',
        'IYYIIYYI',
        'IYyIIyYI',
        'BBBBBBbn',
        'LlLlLlmM',
    ])
    h.map('r', [
        'PPPPPPpp',
        'PpppppqQ',
        'BBBBBBBb',
        'IIIIIYyI',
        'IIIIIYYI',
        'IIIIIYyI',
        'BBBBBBbn',
        'LlLlLlmM',
    ])
    h.copy('r', 'l', flip=True)
    h.map('b', [
        'PPPPPPpq',
        'PpppppqQ',
        'BBBBBBBb',
        'IYyIIyYI',
        'IYYIIYYI',
        'IYyIIyYI',
        'BBBBBBbn',
        'LlLlLlmM',
    ])
    h.map('t', [
        'PPPpppqq',
        'PpBBBBpq',
        'PBBByBBq',
        'PBByWyBq',
        'PBByyyBq',
        'PBBByBBq',
        'ppBBBBqQ',
        'ppqqqqQQ',
    ])
    h.outline('patina', faces='rflb', borders='', rows=(0, 3))

    # Cuirass: a whitewashed shaft that tapers towards the shoulders with a red spiral round it, the lens ringed in brass, a gallery rail below.
    b = s.body
    b.shade('lime')
    for face in 'fb':
        for y in range(0, 8):
            for x in range(8):
                if (x + y + (4 if face == 'b' else 0)) % 6 in (0, 1):
                    b.dots(face, 'R' if (x + y) % 6 == 0 else 'r', (x, y))
    b.map('f', [
        '__BBBB__',
        '_BYyyYB_',
        'BYWyYYnB',
        'BYyYYYnB',
        'BYYYYYnB',
        '_BYYYnN_',
        '__BNNN__',
    ], y=1)
    b.map('f', ['BBBBBBBB', 'BnBnBnBn', 'BBBBBBBB', 'LlLlLlmM'], y=8)
    b.map('b', ['BBBBBBBB', 'BnBnBnBn', 'BBBBBBBB', 'LlLlLlmM'], y=8)
    b.notch('f', 't', [3, 2, 1, 0, 0, 1, 2, 3])
    b.notch('b', 't', [3, 2, 1, 0, 0, 1, 2, 3])
    b.map('r', ['LlLl', 'LRlm', 'rRlm', 'Llmm', 'LRlm', 'rrlm', 'Llmm', 'LlRm', 'BBBb', 'BnBn', 'BBBb', 'LlLm'])
    b.copy('r', 'l', flip=True)
    b.map('t', ['LLLLLLLL', 'LllllllM', 'LlmmmmmM', 'BBBBBBBB'])
    b.outline('lime', faces='fb', borders='', rows=(0, 4))

    # Arm: whitewashed sleeves with a red band, a brass ring at the wrist, an iron cuff.
    a = s.arm
    a.shade('lime')
    for face in 'rflb':
        a.hline(face, 3, 0, 4, 'r')
        a.hline(face, 4, 0, 4, 'R')
        a.hline(face, 5, 0, 4, 'r')
        a.map(face, ['BBBb', 'BnBn', 'IIIi', 'iIIi'], y=8)
    a.map('t', ['LLLL', 'Llll', 'lmmm', 'BBBB'])

    # Leggings: a stone base laid in courses, an iron door with a brass lintel at the front, bare knees, stone shins with brass feet.
    w = s.waist
    w.shade('stone', rows=(7, 12), faces='rflb')
    w.map('f', ['BBBBBBBB', 'TtTttTtu', 'tTuDDtTu', 'TtDddDtu', 'tuDddDut'], y=7)
    w.map('b', ['BBBBBBBB', 'TtTttTtu', 'tTuttTtu', 'TtuTtuTu', 'tuTtuTut'], y=7)
    w.map('r', ['BBBb', 'TtTu', 'tTut', 'TtuT', 'tuTt'], y=7)
    w.copy('r', 'l', flip=True)
    g = s.leg
    g.shade('stone', rows=(0, 4), faces='rflbt')
    g.map('f', ['TTtt', 'tTut', 'TtuT', 'tuTt', '....', '....', '....', 'TTtt', 'tTut', 'TtuT', 'BBBb', 'nnNN'])
    g.map('r', ['TTtt', 'tTut', 'TtuT', 'tuTt', '....', '....', '....', 'TTtt', 'tTut', 'TtuT', 'BBBb', 'nnNN'])
    g.map('l', ['ttuu', 'tuuU', 'tuUu', 'uUuU', '....', '....', '....', 'ttuu', 'tuuU', 'uUuU', 'bbbn', 'nnNN'])
    g.map('b', ['TTtt', 'tTut', 'TtuT', 'tuTt', '....', '....', '....', 'TTtt', 'tTut', 'TtuT', 'BBBb', 'nnNN'])

    # Boots: iron with a brass edge.
    f = s.foot
    f.map('f', ['BBBb', 'IIIi', 'IiiJ', 'BBBb', 'iiJJ', 'JJJJ'], y=6)
    f.map('r', ['BBBb', 'IIIi', 'IiiJ', 'BBBb', 'iiJJ', 'JJJJ'], y=6)
    f.map('l', ['bbbn', 'iiiJ', 'iiJJ', 'bbbn', 'JJJJ', 'JJJJ'], y=6)
    f.map('b', ['BBBb', 'IIIi', 'IiiJ', 'iiJJ', 'iJJJ', 'JJJJ'], y=6)
    f.shade('iron', faces='u')

    # Cape: the beam, a hot wedge of light that widens away from the hinge, frozen at a slant, over a dark iron sky with a brass lining.
    wings(s, 'iron', 'cape', 'brass', 'brass')
    c = s.wing
    for y in range(0, 20):
        half = 1 + y // 3
        for x in range(10):
            d = abs(x - (4 + y // 6))
            if d <= half // 2:
                c.dots('b', 'W' if d == 0 and y > 4 else 'y', (x, y))
            elif d <= half:
                c.dots('b', 'Y', (x, y))
    c.map('b', ['BBBBBBBBBB', 'bbbbbbbbbb'], y=0)
    c.map('f', ['BBBBBBBBBB', 'bbbbbbbbbb'], y=0)
    for y in (6, 12):
        c.hline('f', y, 0, 10, ('brass', 2))
    c.notch('b', 'b', [9, 7, 6, 4, 3, 2, 1, 0, 0, 0])
    c.notch('f', 'b', [0, 0, 0, 1, 2, 3, 4, 6, 7, 9])
    c.outline('iron', faces='b', borders='b')
    c.outline('brass', faces='f', borders='b')
