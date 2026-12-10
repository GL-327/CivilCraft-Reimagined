"""Finished armour specs with no item yet. Move one into a batch file to use it. They are only built with --drafts."""

from armor import *  # noqa: F403


def limb(p, f, r, b=None, l=None, y=0):
    """Paints the four sides of an arm, leg or boot; the back and the inner side repeat the front and the outer side unless given."""
    p.map('f', f, y=y).map('r', r, y=y).map('b', b or f, y=y).map('l', l or r, y=y)


def over(p, face, rows, x=0, y=0):
    """Paints a picture only where the face is already solid, so a wing keeps its cut shape."""
    for dy, row in enumerate(rows):
        for dx, ch in enumerate(row):
            if ch not in '._' and p.solid(face, x + dx, y + dy):
                p.put(face, x + dx, y + dy, ch)


@armor('gatewarden')
def gatewarden(s):
    """The plate of the keepers who stand at a tunnel mouth, where the copied world touches the real one. A lit doorway is drawn on
    the chest and repeated on the tabard, so the keeper wears the gate they hold; the traces are the seam between the two worlds,
    lit where they meet; the feathered mantle and the wings are for the keepers who walk the drop shafts, since a fall is the only
    way out of a tunnel that has closed."""
    # P plate, G gilt, N tabard cloth, W feather and fur, L the light through the door, K the dark under the arch
    s.ramp('plate', ['EEE8DA', 'BDB6A8', '827C71', '4C4841'], 'PpqQ')
    s.ramp('gilt', ['FFEE94', 'E4B444', 'AB7B22', '5E3E12'], 'GgoO')
    s.ramp('cloth', ['5B76A0', '364660', '1C2536'], 'Nnm')
    s.ramp('feather', ['FFFFFF', 'F3EEDE', 'CBC2AA', '968C76'], 'WwvV')
    s.dot('L', 0xFFF4B4).dot('K', 0x141926)

    # Helm: a gilt crest swept back like a lintel, an arched visor in the shape of a gate with the light showing through, cheek guards etched with the seam.
    h = s.head
    h.shade('plate')
    h.map('f', [
        'GGGGGGGg',
        'GgoooogO',
        'PpqKKqpq',
        'PqKKKKqq',
        'PqKLLKqq',
        'PqKLLKqq',
        'qpKLLKqq',
        '.qpppqq.',
    ])
    h.map('r', [
        'GGGGGGGg',
        'GgooooOO',
        'PppppqKq',
        'PpqppKKq',
        'PpqqpKLq',
        'PpqqqKLq',
        'qppqpKKq',
        '.qpppqq.',
    ])
    h.copy('r', 'l', flip=True)
    h.map('b', [
        'GGGGGGGg',
        'GgoooogO',
        'PpqqqqpQ',
        'PpqLLqpQ',
        'PpqLLqpQ',
        'PpqLLqpQ',
        'qpqqqqpQ',
        '.qpppqQ.',
    ])
    h.map('t', [
        'GGGGGGGg',
        'GgggggoO',
        'PGgggGoQ',
        'PGgggGoQ',
        'PGgggGoQ',
        'PGgggGoQ',
        'PGgggGoQ',
        'qoooooOQ',
    ])
    h.outline('plate', faces='rflb', borders='b')

    # Cuirass: a doorway in gilt on the breast with its arch lit from the other side, a fur mantle at the neck, a tabard below the belt
    # with the same doorway smaller and a long hem in points.
    b = s.body
    b.shade('plate')
    b.map('f', [
        'WWWWWWWw',
        'WwWwWwWv',
        'PppGGppq',
        'PpGLLGpq',
        'PpGLLGpq',
        'PpGLLGpq',
        'PpGLLGpq',
        'GgGGGGGo',
        'NnnGGnnm',
        'NnGLLGnm',
        'NnGLLGnm',
        'nmGGGGmn',
    ])
    b.map('b', [
        'WWWWWWWw',
        'WwWwWwWv',
        'PpqqqqpQ',
        'PpqGGqpQ',
        'PpqGGqpQ',
        'PpqqqqpQ',
        'PpqGGqpQ',
        'GgGGGGGo',
        'Nnnnnnnm',
        'NnnGGnnm',
        'NnnGGnnm',
        'nmnGGnmn',
    ])
    b.map('r', ['WWWw', 'WwWv', 'PppQ', 'PpqQ', 'PpqQ', 'PpqQ', 'PpqQ', 'GggO', 'Nnnm', 'Nnnm', 'Nnnm', 'nmmn'])
    b.copy('r', 'l', flip=True)
    b.map('t', ['WWWWWWWW', 'WwwwwwwV', 'PpppppqQ', 'qqqqqqqQ'])
    b.notch('f', 'b', [3, 1, 3, 0, 0, 3, 1, 3])
    b.notch('b', 'b', [3, 1, 3, 0, 0, 3, 1, 3])
    b.outline('plate', faces='fb', borders='b', rows=(0, 8))

    # Sleeves: a mantle of feathers over each shoulder, a cloth sleeve, a plate vambrace with a gilt cuff that ends in a point.
    a = s.arm
    limb(a, [
        'WWWW', 'WwwW', 'wvwv', 'vVvV', 'NnNm', 'Nnnm', 'Nnnm', 'Nnnm', 'nmmm', 'GggO', 'PpqQ', '.qQ.',
    ], [
        'WWWw', 'WwwW', 'wvwv', 'vVvV', 'NnNm', 'Nnnm', 'Nnnm', 'Nnnm', 'nmmm', 'GggO', 'PpqQ', '.qQ.',
    ])
    a.map('t', ['WWWW', 'WwwV', 'wwwV', 'vvvV'])

    # Leggings: the tabard continues as a split apron over plate greaves with a lit seam down the outside.
    w = s.waist
    w.map('f', ['GgGGGGGo', 'NnnGGnnm', 'Nnn..nnm', 'Nn....nm', 'n......m'], y=7)
    w.map('b', ['GgGGGGGo', 'Nnnnnnnm', 'NnnGGnnm', 'NnnGGnnm', 'nmnGGnmn'], y=7)
    w.map('r', ['GggO', 'Nnnm', 'Nnnm', 'Nnnm', 'nmmn'], y=7)
    w.copy('r', 'l', flip=True)
    g = s.leg
    limb(g, [
        'PpqQ', 'PpqQ', 'PqqQ', '....', 'GGgO', 'GgoO', 'PpqQ', 'PpqQ', 'PqqQ', 'PpqQ', 'qpqQ', 'QQQQ',
    ], [
        'PpLQ', 'PpLQ', 'PqLQ', 'PqLQ', 'GGgO', 'GgoO', 'PpLQ', 'PpLQ', 'PqLQ', 'PpLQ', 'qpLQ', 'QQQQ',
    ])
    f = s.foot
    limb(f, ['PpqQ', 'PpqQ', 'PqqQ', 'GGgO', 'GgoO', 'QQQQ'], ['PpLQ', 'PpLQ', 'PqLQ', 'GGgO', 'GgoO', 'QQQQ'], y=6)
    f.shade('plate', faces='u')

    # Wings: a feathered span lined in cloth with the seam running down the leading edge.
    wings(s, 'feather', 'wing', 'cloth', 'gilt')
    for y in range(2, 20):
        k = (y - 2) % 3
        shift = ((y - 2) // 3) % 2 * 2
        over(s.wing, 'b', [''.join(('WwV'[k] if (x + shift) % 4 < 3 else 'v') for x in range(10))], y=y)
    over(s.wing, 'b', ['GGGGGGGGGG', 'GgLLLLLLLo'])
    over(s.wing, 'f', ['NnNnNnNnNn', 'nNnNnNnNnN'] * 10)
    over(s.wing, 'f', ['GGGGGGGGGG', 'oooooooooO'])
    s.wing.outline('feather', faces='b', borders='b')
