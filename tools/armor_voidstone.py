"""The voidstone batch: worn textures for the set made from what was in the void.
"""

from armor import *  # noqa: F403


@armor('slagscale')
def slagscale(s):
    """Basalt plate cooled in layers. Every overlap is a seam the heat still shows through, so the plates glow at their edges: a visor
    that burns in two slanted eyes, a molten core ringed in the chest, cracks that run down the spine."""
    # B basalt, Y lava, a and A the ember glow in the vents
    s.ramp('basalt', ['A4A6C0', '686A86', '41435B', '1E1F2E'], 'BbdD')
    s.ramp('lava', ['FFE770', 'FF9A1E', 'E64F0E', '8A1C0B'], 'YyrR')

    # Helm: a ridge down the crown, a brow shelf, two slanted slits that burn, a vented chin guard.
    h = s.head
    h.shade('basalt')
    h.map('f', [
        'BBbyybbd',
        'BbbyYbbd',
        'bDDDDDDd',
        'bDYyDyYd',
        'bdDrDrDd',
        'bbdddbdd',
        'bdyddyDd',
        'bbDddDbd',
    ])
    h.map('r', [
        'BBBbbbbb',
        'Bbbbbbbd',
        'bbbdDDDb',
        'bbddDyYb',
        'bdddDrDb',
        'bbdddddb',
        'bddbbbdd',
        'bbDDDDDd',
    ])
    h.copy('r', 'l', flip=True)
    h.map('b', [
        'BBbyybbD',
        'BbbydbbD',
        'bbdyydbD',
        'bddrydbd',
        'bddrrdbd',
        'bbddrdbd',
        'bbddddbd',
        'bDDDDDDD',
    ])
    h.map('t', [
        'BBbbbbdd',
        'BbbyYbdd',
        'BbbYybdd',
        'BbbYybdd',
        'bbbYybdd',
        'bbbyrbdd',
        'bbdyrddd',
        'bddrrddd',
    ])
    h.outline('basalt', faces='rflb', borders='b')

    # Cuirass: a molten core in a ring, basalt lames below it with the heat in the seams, a belt, tassets.
    b = s.body
    b.shade('basalt')
    b.map('f', [
        'BBbddbbd',
        'BbbddbbD',
        'bbddddbb',
        'bdyYYydb',
        'bdyYYydb',
        'bbddddbb',
        'BBBBBBBB',
        'bbbbbbbb',
        'ddddddDD',
        'rRyyyyRr',
        'bdbdbdbd',
        'dDdDdDdD',
    ])
    b.map('b', [
        'BBbddbbD',
        'BbbdybbD',
        'bbdyydbb',
        'bbdryDbb',
        'bbbdrybb',
        'bbdyrdbb',
        'BBBBBBBB',
        'bbbbbbbb',
        'ddddddDD',
        'rRyyyyRr',
        'bdbdbdbd',
        'dDdDdDdD',
    ])
    b.map('r', ['BBbb', 'Bbbd', 'bbdd', 'bddd', 'bddd', 'bbdd', 'BBBB', 'bbbb', 'dddD', 'yrry', 'bdbd', 'dDdD'])
    b.copy('r', 'l', flip=True)
    b.notch('f', 'b', [0, 1, 0, 2, 2, 0, 1, 0])
    b.notch('b', 'b', [1, 0, 2, 0, 0, 2, 0, 1])
    b.map('t', ['BBBBBBBB', 'BbbbbbbD', 'bbddddbd', 'ddddDDDD'])

    # Pauldron with a glowing rim, a gap at the elbow, a vambrace with a molten band.
    a = s.arm
    a.map('r', ['BBBB', 'BbbB', 'bbbd', 'bddd', 'rrrr', 'dddd', '....', 'bbbb', 'bddd', 'yrry', 'bdbd', 'dDdD'])
    a.map('f', ['BBBB', 'BbbB', 'bbbd', 'bddd', 'rrrr', 'dddd', '....', 'bbbb', 'bddd', 'yrry', 'bdbd', 'dDdD'])
    a.map('l', ['bbbb', 'bddb', 'dddd', 'dDDd', 'RrrR', 'DDDD', '....', 'dddd', 'dDDD', 'RrrR', 'dDdD', 'DDDD'])
    a.map('b', ['BBBB', 'BbbB', 'bbbd', 'bddd', 'rrrr', 'dddd', '....', 'bbbb', 'bddd', 'yrry', 'bdbd', 'dDdD'])
    a.map('t', ['BBBB', 'BbbB', 'bbbd', 'bddd'])

    # Leggings: tasset plates with a lava seam, thigh plates, a knee cop, shins.
    w = s.waist
    w.shade('basalt', rows=(7, 12), faces='rflb')
    w.map('f', ['rRyyyyRr', 'BBBBBBBB', 'bbbbbbbb', 'ddddddDD', 'dDrdDrDd'], y=7)
    w.map('b', ['rRyyyyRr', 'BBBBBBBB', 'bbbbbbbb', 'ddddddDD', 'dDrdDrDd'], y=7)
    w.map('r', ['yrry', 'BBBB', 'bbbb', 'dddd', 'dDdD'], y=7)
    w.copy('r', 'l', flip=True)
    w.notch('f', 'b', [0, 1, 0, 0, 0, 0, 1, 0])
    g = s.leg
    g.map('f', ['BBBB', 'bbbb', 'bddb', 'dddd', 'yYYy', 'BbbB', 'bddb', 'dDDd', 'BBBB', 'bbbd', 'dddd', 'DDDD'])
    g.map('r', ['BBBB', 'bbbb', 'bddb', 'dddd', 'yrry', 'BbbB', 'bddb', 'dDDd', 'BBBB', 'bbbd', 'dddd', 'DDDD'])
    g.map('l', ['bbbb', 'bddb', 'dddd', 'dDDd', 'RrrR', 'bddb', 'dddd', 'DDDD', 'bbbb', 'bddd', 'dDDd', 'DDDD'])
    g.map('b', ['BBBB', 'bbbb', 'bddb', 'dddd', 'rRRr', 'BbbB', 'bddb', 'dDDd', 'BBBB', 'bbbd', 'dddd', 'DDDD'])

    # Sabatons: plates over the instep, a molten toe seam.
    f = s.foot
    f.map('f', ['BBBB', 'bbbd', 'bddd', 'yyyy', 'dddd', 'DDDD'], y=6)
    f.map('r', ['BBbb', 'bbbd', 'bddd', 'yrry', 'dddd', 'DDDD'], y=6)
    f.map('l', ['bbbb', 'bddd', 'dddd', 'RrrR', 'dDDd', 'DDDD'], y=6)
    f.map('b', ['BBBB', 'bbbd', 'bddd', 'rRRr', 'dddd', 'DDDD'], y=6)
    f.shade('basalt', faces='u')
