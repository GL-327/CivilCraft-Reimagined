"""Marvels: a suit of feathers from something that never came down.
"""

from armor import *  # noqa: F403


@armor('galecrest')
def galecrest(s):
    """A raptor in feathers that run white at the throat to slate at the talons. A slate cap and mask with two lit eyes and a hooked gold
    beak make the helm, folded wings sit on the shoulders over bare arms, the tail hangs long at the back and the talons are gold."""
    # W white down, S sky, L slate, G gold, e and E the eyes (lightest tone first in every ramp)
    s.ramp('feather', ['F8FCFF', 'D2E7F4', '98B9D3', '5A7899'], 'WwvV')
    s.ramp('sky', ['C6F0FF', '55BDF5', '2E7BD0', '183F8C'], 'SszZ')
    s.ramp('slate', ['8294AE', '4E5E7B', '2D384F', '171D2C'], 'LlkK')
    s.ramp('gold', ['FFE763', 'FBB91F', 'C8791A', '7A4417'], 'GgoO')
    s.dot('e', 0xFFFFFF).dot('E', 0x35E6FF)

    # Helm: slate cap, a dark mask band with two glowing eyes, a gold beak hooking down between them, white cheeks, open chin.
    h = s.head
    h.shade('feather')
    h.map('f', [
        'LLllllkk',
        'LllllllK',
        'wkkGgkkw',
        'wEeGgeEw',
        'vkkGgkkv',
        'vwwGgwwv',
        '.vwoOwv.',
        '...O....',
    ])
    h.map('r', [
        'LlllllkK',
        'lllllllk',
        'wwwkkkkw',
        'wwwkkkkw',
        'vwwvkkkv',
        'vvwwvwww',
        'VvvvwwV.',
        '.VVVVV..',
    ])
    h.copy('r', 'l', flip=True)
    h.map('b', [
        'LLlllllK',
        'LllllllK',
        'wlllllwv',
        'wwwwwwwv',
        'vwwwwwvv',
        'vvwwwvvV',
        'VvvvvvvV',
        'VVVVVVV.',
    ])
    h.map('t', [
        'LLlllllk',
        'LllSSllk',
        'LlSssSlk',
        'lllzzllk',
        'lllzzllk',
        'llSssSlk',
        'lllSSlkk',
        'lllllkkk',
    ])
    h.outline('slate', faces='rlb', borders='b')

    # Cuirass: white breast under a gold wing chevron, sky belly, gold belt, long slate tail feathers.
    b = s.body
    b.shade('feather')
    b.map('f', [
        'lLWWWWLl',
        'llwWWwll',
        'GGwWWwGG',
        'gGGwwGGg',
        'vogGGgov',
        'vwoGGowv',
        'vwwoowwv',
        'SSSSSSSS',
        'ssssssss',
        'zzzzzzzz',
        'GgGgGgGg',
        'lklklklk',
    ])
    b.map('b', [
        'lLllllLl',
        'llwWWwll',
        'wWwllwWw',
        'wwlLLlww',
        'vwlSSlwv',
        'vwlkklwv',
        'vvlSSlvv',
        'vvlkklvv',
        'VvlSslvV',
        'GgGgGgGg',
        'lklkklkl',
        'lkllllkl',
    ])
    b.notch('f', 'b', [1, 2, 1, 0, 0, 1, 2, 1])
    b.notch('b', 'b', [2, 3, 3, 1, 1, 3, 3, 2])
    b.map('r', ['llWw', 'lwWw', 'GgGg', 'vwvw', 'vVvV', 'vVvV', 'SSSS', 'sszs', 'zzzz', 'GgGg', 'klkl', 'klkl'])
    b.copy('r', 'l', flip=True)
    b.notch('r', 'b', [2, 1, 2, 0])
    b.notch('l', 'b', [0, 2, 1, 2])
    b.map('t', ['LLLLLLLL', 'llllllll', 'llllllll', 'kkkkkkkk'])
    b.outline('slate', faces='fb', borders='b', rows=(11, 12))

    # Folded wing on each shoulder in three tiers of white, sky and slate. Bare forearm, gold bracer.
    a = s.arm
    a.map('r', ['WWWW', 'WwwW', 'wwvv', 'vvvV', 'SsSs', '.z.z', '....', '....', '....', '....', 'GGGG', 'oOOo'])
    a.map('f', ['WWWW', 'WwwW', 'wwvv', 'vvvV', 'sSsS', 'z.z.', '....', '....', '....', '....', 'GGGG', 'oOOo'])
    a.map('l', ['wwww', 'wvvw', 'vvVV', 'VVVV', 'szsz', '.z.z', '....', '....', '....', '....', 'goog', 'OOOO'])
    a.map('b', ['WWWW', 'WwwW', 'wwvv', 'vvvV', 'SsSs', '.z.z', '....', '....', '....', '....', 'GGGG', 'oOOo'])
    a.map('t', ['WWWW', 'WwwW', 'wvvw', 'vVVv'])

    # Leggings: gold belt, a slate tail skirt that ends in points, white thighs, bare knees, slate shins.
    w = s.waist
    w.shade('slate', rows=(7, 12), faces='rflb')
    w.rect('f', 0, 7, 8, 8, ('gold', 1)).rect('b', 0, 7, 8, 8, ('gold', 1)).rect('r', 0, 7, 4, 8, ('gold', 1)).rect('l', 0, 7, 4, 8, ('gold', 1))
    w.rect('f', 0, 8, 8, 9, ('gold', 2)).rect('b', 0, 8, 8, 9, ('gold', 2))
    w.map('f', ['GgGGGGgG', 'oOooooOo'], y=7)
    w.map('f', ['SSSSSSSS', 'sszzzzss', 'zzZZZZzz'], y=9)
    w.notch('f', 'b', [2, 1, 2, 0, 0, 2, 1, 2])
    w.notch('b', 'b', [1, 2, 3, 2, 2, 3, 2, 1])
    w.notch('r', 'b', [1, 2, 1, 2])
    w.notch('l', 'b', [2, 1, 2, 1])
    g = s.leg
    g.shade('feather', rows=(0, 5), faces='rflbt')
    g.map('f', ['WWWW', 'wwww', 'vwwv', 'vVVv', '....', '....', '....', 'GGGG', 'lLLl', 'lkkl', 'kKKk', 'KKKK'])
    g.map('r', ['WWWW', 'wwww', 'vwwv', 'vVVv', '....', '....', '....', 'GggG', 'LlLl', 'lkkl', 'kKKk', 'KKKK'])
    g.map('l', ['wwww', 'vvvv', 'vvvv', 'VVVV', '....', '....', '....', 'goog', 'lkkl', 'kkkk', 'kKKk', 'KKKK'])
    g.map('b', ['WWWW', 'wwww', 'vwwv', 'vVVv', '....', '....', '....', 'GGGG', 'lLLl', 'lkkl', 'kKKk', 'KKKK'])

    # Boots: slate with a gold toe talon.
    f = s.foot
    f.map('f', ['LLLL', 'lllk', 'lkkk', 'GGGG', 'oOOo', 'kkkk'], y=6)
    f.map('r', ['LlLl', 'lllk', 'lkkk', 'GggG', 'oOOo', 'kkkk'], y=6)
    f.map('l', ['lllk', 'lkkk', 'kkkk', 'goog', 'OOOO', 'KKKK'], y=6)
    f.map('b', ['LLLL', 'lllk', 'lkkk', 'GGGG', 'oOOo', 'kkkk'], y=6)
    f.shade('slate', faces='u')
