"""The wreckage of the tunnel, worn. The closure crew's sealed suit in hazard orange, and a frame cut from ring plating with a
heat blanket for a cape and a thin rim of light along every seam."""

from armor import *  # noqa: F403


@armor('crewseal')
def crewseal(s):
    """The coverall the crew wore to go and shut the tunnel: orange enamel scuffed to steel, a black harness crossed over the chest, a tool
    belt with pouches, rubber pads at shoulder, elbow and knee, hazard bands at the cuffs, a respirator with a hose to the canisters on the back."""
    # E enamel, S steel, K rubber, H hazard, V amber lens (lightest tone first in every ramp)
    s.ramp('enamel', ['FFA64A', 'EC6A1C', 'B8460F', '6E2610'], 'EeRr')
    s.ramp('steel', ['E0E6EE', '94A0B0', '566072'], 'SsT')
    s.ramp('rubber', ['5A5C68', '2E2F38', '16161C'], 'KkZ')
    s.ramp('hazard', ['FFE860', 'E8B41C', '8C6A10'], 'HhY')
    s.dot('V', 0xFFC23C).dot('v', 0xFFF4B8)

    # Helm: an orange hard hat, black goggle strap with two amber lenses, a rubber respirator with two steel filters and a grille.
    h = s.head
    h.shade('enamel')
    h.streak('enamel', (0,), period=6)
    h.map('f', [
        'EEEEEEee',
        'EeeeeeeR',
        'eKKKKKKr',
        'KvVKKvVK',
        'KVVKKVVK',
        'ZSsKKsSZ',
        'ZsTkkTsZ',
        'kKkSSkKk',
    ])
    h.map('r', [
        'EEEEEEee',
        'EeeeeeeR',
        'eKKKKKKK',
        'KKKKKKvV',
        'KKKKKKVV',
        'KKZSsKKZ',
        'ZZZsTKkk',
        'kkkkkkkk',
    ])
    h.copy('r', 'l', flip=True)
    h.map('b', [
        'EEEEEEee',
        'EeeeeeeR',
        'eKKKKKKr',
        'KKKKKKKK',
        'KkkkkkkK',
        'ZkSSSSkZ',
        'ZkkSSkkZ',
        'kKkkkkKk',
    ])
    h.map('t', [
        'EEEEEEEe',
        'EeeeeeeR',
        'EeeHHeeR',
        'EeeHHeeR',
        'EeeHHeeR',
        'EeeHHeeR',
        'EeeeeeeR',
        'ReeeeeRr',
    ])
    h.outline('enamel', faces='rflb', borders='b', rows=(0, 2))

    # Cuirass: a black harness crossed over orange, a steel buckle at the crossing, a tool belt with pouches and a hazard hem.
    b = s.body
    b.shade('enamel')
    b.streak('enamel', (0,), period=7)
    b.map('f', [
        'KKeeeeKK',
        'eKKeeKKe',
        'eeKKKKee',
        'eeKSsKee',
        'eKKKKKKe',
        'KKeeeeKK',
        'KeeeeeeK',
        'KkKSSKkK',
        'KkReerKk',
        'KkReerKk',
        'rrrrrrrr',
        'HYHYHYHY',
    ])
    b.map('b', [
        'KKeeeeKK',
        'eKSsSsKe',
        'eKSsSsKe',
        'eKSsSsKe',
        'eKSsSsKe',
        'eKTTTTKe',
        'KeKKKKeK',
        'KkKKKKkK',
        'KkReerKk',
        'KkReerKk',
        'rrrrrrrr',
        'HYHYHYHY',
    ])
    b.notch('f', 'b', [0, 0, 1, 0, 0, 1, 0, 0])
    b.map('r', ['KKee', 'eKee', 'eeKe', 'eeee', 'eeKe', 'eeee', 'eeee', 'kKkk', 'KkRe', 'KkRe', 'rrrr', 'HYHY'])
    b.copy('r', 'l', flip=True)
    b.map('t', ['KKKKKKKK', 'KeeeeeeK', 'eeeeeeee', 'rrrrrrrr'])
    b.outline('enamel', faces='fb', borders='b', rows=(10, 12))

    # Arm: a rubber shoulder pad, orange sleeves rolled to the elbow with a hazard cuff, bare forearm, a black glove.
    a = s.arm
    a.map('r', ['KKKK', 'KkkK', 'EeeR', 'eeeR', 'eeRr', 'KKKk', 'HYHY', '....', '....', '....', 'KKKk', 'kZZk'])
    a.map('f', ['KKKK', 'KkkK', 'EeeR', 'eeeR', 'eeRr', 'KKKk', 'YHYH', '....', '....', '....', 'KKKk', 'kZZk'])
    a.map('l', ['kkkk', 'kZZk', 'eeRr', 'eRRr', 'eRrr', 'kkkZ', 'HYHY', '....', '....', '....', 'kkkZ', 'ZZZZ'])
    a.map('b', ['KKKK', 'KkkK', 'EeeR', 'eeeR', 'eeRr', 'KKKk', 'HYHY', '....', '....', '....', 'KKKk', 'kZZk'])
    a.map('t', ['KKKK', 'KkkK', 'kkkk', 'ZZZZ'])
    a.outline('enamel', faces='rflb', borders='', rows=(2, 5))

    # Leggings: a tool belt with pouches, orange legs, a rubber knee pad and a hazard cuff.
    w = s.waist
    w.shade('enamel', rows=(7, 12), faces='rflb')
    w.map('f', ['KkKSSKkK', 'KkeeeeKk', 'KkReerKk', 'ReeeeerR', 'rrrrrrrr'], y=7)
    w.map('b', ['KkKKKKkK', 'KkeeeeKk', 'KkReerKk', 'ReeeeerR', 'rrrrrrrr'], y=7)
    w.map('r', ['kKkk', 'KkRe', 'KkRe', 'eeee', 'rrrr'], y=7)
    w.copy('r', 'l', flip=True)
    g = s.leg
    g.shade('enamel')
    g.streak('enamel', (0,), period=6)
    g.map('f', ['EEEe', 'EeeR', 'eeeR', 'eeRr', 'eeRr', 'KKKk', 'KkkZ', 'KKkZ', 'EeeR', 'eeRr', 'HYHY', 'YHYH'])
    g.map('r', ['EEee', 'EeeR', 'eeeR', 'eeRr', 'eeRr', 'KKKk', 'KkkZ', 'KKkZ', 'EeeR', 'eeRr', 'HYHY', 'YHYH'])
    g.map('l', ['eeRr', 'eeRr', 'eRRr', 'eRrr', 'eRrr', 'kkkZ', 'kZZZ', 'kkkZ', 'eeRr', 'eRrr', 'HYHY', 'YHYH'])
    g.map('b', ['EEEe', 'EeeR', 'eeeR', 'eeRr', 'eeRr', 'KKKk', 'KkkZ', 'KKkZ', 'EeeR', 'eeRr', 'HYHY', 'YHYH'])
    g.map('t', ['EEEE', 'EeeR', 'eeRr', 'rrrr'])

    # Boots: black rubber with a steel toe cap and a hazard stripe at the ankle.
    f = s.foot
    f.map('f', ['HYHY', 'KKKk', 'KkkZ', 'SSsT', 'ZZZZ', 'ZZZZ'], y=6)
    f.map('r', ['HYHY', 'KKKk', 'KkkZ', 'SSsT', 'ZZZZ', 'ZZZZ'], y=6)
    f.map('l', ['HYHY', 'kkkZ', 'kkZZ', 'sTTT', 'ZZZZ', 'ZZZZ'], y=6)
    f.map('b', ['HYHY', 'KKKk', 'KkkZ', 'kkZZ', 'ZZZZ', 'ZZZZ'], y=6)
    f.shade('rubber', faces='u')


@armor('ringplate')
def ringplate(s):
    """A frame cut from the great ring: curved plates that follow the ring's own arc, bolted to a dark frame with gaps between them that
    show the body and a thin line of light in every seam, where a part still thinks it is holding something open. A scorched heat blanket hangs from the shoulders."""
    # P ring plate, Z frame, L light seam, M violet core, B blanket, F foil (lightest tone first in every ramp)
    s.ramp('ring', ['B4C4D8', '748AA6', '48607E', '24344C'], 'PpqQ')
    s.ramp('seam', ['3A4658', '1A2230', '0A0E16'], 'ZzY')
    s.ramp('blanket', ['D49A52', 'A8682E', '70401C', '3A200E'], 'BbnN')
    s.ramp('foil', ['F6F8FA', 'C4CCD4', '8892A0'], 'FfT')
    s.dot('L', 0x8CF2FF).dot('l', 0x3AB4D8).dot('M', 0xD2B0FF).dot('m', 0x8A52E0)

    # Helm: two curved halves parted down the middle, a strip of face showing in the gap, light along both seams and a pair of cyan eyes.
    h = s.head
    h.shade('ring')
    h.streak('ring', (0,), period=6)
    h.map('f', [
        'PPPPPPPq',
        'PpppppqQ',
        'PpLzzLqQ',
        'PqL..LqQ',
        'PLm..mLQ',
        'PqL..LqQ',
        'qqL..LQQ',
        'qQZ..ZQQ',
    ])
    h.map('r', [
        'PPPPPPPp',
        'PpppppqQ',
        'ppqqqqqQ',
        'pqqqqqLQ',
        'pqqqqqmL',
        'pqqqqqLQ',
        'qqqqQQLQ',
        'qQQQQQZZ',
    ])
    h.copy('r', 'l', flip=True)
    h.map('b', [
        'PPPPPPPq',
        'PpppppqQ',
        'PpqLLqqQ',
        'PqqLZqqQ',
        'PqqLZqqQ',
        'PqqLZqqQ',
        'qqqLZQQQ',
        'qQQLZQQQ',
    ])
    h.map('t', [
        'PPPPPPPq',
        'PppLLppq',
        'PpqLLqqQ',
        'PpqLLqqQ',
        'PpqLLqqQ',
        'PpqLLqqQ',
        'ppqqqqQQ',
        'qqQQQQQQ',
    ])
    h.outline('ring', faces='rflb', borders='b', rows=(2, 8))

    # Cuirass: two curved chest plates with a gap down the middle for the frame, a violet core on the crossbar, light in every seam.
    b = s.body
    b.shade('ring')
    b.streak('ring', (0,), period=7)
    b.map('f', [
        'PPPPPPPP',
        'PpppqqqQ',
        'PpL..LqQ',
        'PpL..LqQ',
        'PqLmmLqQ',
        'PqLMMLQQ',
        'PqL..LQQ',
        'qQL..LQQ',
        'PPPPPPPq',
        'PpqqqqQQ',
        'qqQQQQQQ',
        'ZzZzZzZz',
    ])
    b.map('b', [
        'PPPPPPPP',
        'PpppqqqQ',
        'PpLZZLqQ',
        'PpLZZLqQ',
        'PqLZZLqQ',
        'PqLZZLQQ',
        'PqLZZLQQ',
        'qQLZZLQQ',
        'PPPPPPPq',
        'PpqqqqQQ',
        'qqQQQQQQ',
        'ZzZzZzZz',
    ])
    b.notch('f', 'b', [0, 1, 0, 2, 2, 0, 1, 0])
    b.map('r', ['PPPp', 'Pppq', 'PLLq', 'PqqQ', 'PqqQ', 'qqqQ', 'qqQQ', 'qQQQ', 'PPPq', 'Ppqq', 'qqQQ', 'ZzZz'])
    b.copy('r', 'l', flip=True)
    b.map('t', ['PPPPPPPP', 'PpppppqQ', 'qqqqqQQQ', 'ZzZzZzZz'])
    b.outline('ring', faces='fb', borders='b', rows=(8, 12))

    # Arm: a curved shoulder plate, a bare elbow with a light line, a forearm plate with a cuff.
    a = s.arm
    a.map('r', ['PPPP', 'PppQ', 'PpqQ', 'pqQQ', 'LLLL', '....', '....', 'PPPq', 'PqqQ', 'LLLL', 'qQQQ', 'ZzzZ'])
    a.map('f', ['PPPP', 'PppQ', 'PpqQ', 'pqQQ', 'LLLL', '....', '....', 'PPPq', 'PqqQ', 'LLLL', 'qQQQ', 'ZzzZ'])
    a.map('l', ['pppq', 'ppqQ', 'pqQQ', 'qQQQ', 'llll', '....', '....', 'pppq', 'pqQQ', 'llll', 'QQQQ', 'ZzzZ'])
    a.map('b', ['PPPP', 'PppQ', 'PpqQ', 'pqQQ', 'LLLL', '....', '....', 'PPPq', 'PqqQ', 'LLLL', 'qQQQ', 'ZzzZ'])
    a.map('t', ['PPPP', 'PppQ', 'pqqQ', 'qQQQ'])
    a.outline('ring', faces='rflb', borders='', rows=(0, 4))

    # Leggings: a frame belt with plate hip guards, a thigh plate, a lit gap at the knee, a shin plate.
    w = s.waist
    w.shade('ring', rows=(7, 12), faces='rflb')
    w.map('f', ['ZzZLLZzZ', 'PpL..LqQ', 'PpL..LqQ', 'PqL..LQQ', 'qQZ..ZQQ'], y=7)
    w.map('b', ['ZzZLLZzZ', 'PpLZZLqQ', 'PpLZZLqQ', 'PqLZZLQQ', 'qQZZZZQQ'], y=7)
    w.map('r', ['ZzZz', 'Ppqq', 'Ppqq', 'PqqQ', 'qQQQ'], y=7)
    w.copy('r', 'l', flip=True)
    g = s.leg
    g.map('f', ['PPPp', 'Pppq', 'PpqQ', 'pqQQ', 'qQQQ', '....', 'LLLL', 'PPPq', 'Pppq', 'PpqQ', 'pqQQ', 'ZzzZ'])
    g.map('r', ['PPPp', 'Pppq', 'PpqQ', 'pqQQ', 'qQQQ', '....', 'LLLL', 'PPPq', 'Pppq', 'PpqQ', 'pqQQ', 'ZzzZ'])
    g.map('l', ['pppq', 'ppqq', 'pqQQ', 'qqQQ', 'QQQQ', '....', 'llll', 'pppq', 'ppqq', 'pqQQ', 'qQQQ', 'ZzzZ'])
    g.map('b', ['PPPp', 'Pppq', 'PpqQ', 'pqQQ', 'qQQQ', '....', 'LLLL', 'PPPq', 'Pppq', 'PpqQ', 'pqQQ', 'ZzzZ'])
    g.map('t', ['PPPP', 'PppQ', 'pqqQ', 'qQQQ'])
    g.outline('ring', faces='rflb', borders='', rows=(0, 5))

    # Boots: a plate over the instep with a light seam, a dark sole.
    f = s.foot
    f.map('f', ['LLLL', 'PPPq', 'Pppq', 'pqQQ', 'qQQQ', 'ZzzZ'], y=6)
    f.map('r', ['LLLL', 'PPPq', 'Pppq', 'pqQQ', 'qQQQ', 'ZzzZ'], y=6)
    f.map('l', ['llll', 'pppq', 'ppqq', 'qQQQ', 'QQQQ', 'ZzzZ'], y=6)
    f.map('b', ['LLLL', 'PPPq', 'Pppq', 'pqQQ', 'qQQQ', 'ZzzZ'], y=6)
    f.shade('seam', faces='u')

    # Heat blanket: a scorched brown cape with one burnt patch and a dark hem, foil on the inside, a light line where a plate holds it.
    wings(s, 'blanket', 'cape', 'foil', 'seam')
    c = s.wing
    c.rect('b', 0, 2, 10, 20, ('blanket', 1))
    c.map('b', ['ZzZLLZzZZL'], y=0)
    c.rect('b', 0, 13, 10, 20, ('blanket', 2))
    c.map('b', [
        'nnNnnNNnnN',
        'NNNNNNNNNN',
        'NNNNNNNNNN',
        'NNNNNNNNNN',
    ], y=16)
    c.map('b', ['_nnN_', 'nNNNN', '_NNN_'], x=4, y=7)
    c.notch('b', 'b', [1, 2, 0, 3, 1, 0, 2, 3, 1, 2])
    c.notch('f', 'b', [2, 1, 3, 2, 0, 1, 3, 0, 2, 1])
    c.map('f', ['ZzZLLZzZZL', 'FFfffTTTTT'], y=0)
    c.outline('blanket', faces='b', borders='b')
    c.outline('foil', faces='f', borders='b')
