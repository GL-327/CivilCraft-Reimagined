"""Two sets for lines that had none, made to look like nothing else in the wardrobe and nothing like each other.

Magmaweave is hard and dark: plates of cooled crust with the cracks still lit, red scale showing at every joint, brass where it
is bolted together and two molten fins folded on the back. Its helmet is a model (tools/models_complement.py), a diver's helm.
Lintwoven is soft and pale: two felts that were never one coat, sewn down a wandering seam, with one thing on every piece that
is plainly from somewhere else and a scarf of six tunnels for a cape. Its helmet is a model too, a hood with buttons for eyes."""

from armor import *  # noqa: F403


def recut(s, shape):
    """Clears whatever was painted outside the wing shape, on both faces."""
    for y, row in enumerate(WING_SHAPES[shape]):
        for x, ch in enumerate(row):
            if ch != '#':
                s.wing.put('b', x, y, None)
                s.wing.put('f', 9 - x, y, None)


@armor('magmaweave')
def magmaweave(s):
    """Crust over scale. One crack runs from the left shoulder to the right hip through a brass ring, and the spine is open all the
    way down where the fins are hung."""
    # C crust, S scale, B brass, M m the heat, h where the heat is going out, F the fins
    s.ramp('crust', ['5E5670', '362E48', '1E182C', '0E0A16'], 'CcxX')
    s.ramp('scale', ['FFA548', 'E65A1E', 'AE2E16', '621612'], 'SsrR')
    s.ramp('brass', ['FFE28C', 'DBA640', '8F6520'], 'BbY')
    s.ramp('fin', ['FFE066', 'FFA548', 'E65A1E', 'AE2E16'], 'FfeE')
    s.dot('M', 0xFFE066).dot('m', 0xFF8A24).dot('h', 0xC2381A)

    # The head sheet is not worn (the helm is a model) but the icon painter and the finishing pass read it.
    h = s.head
    h.shade('crust')
    h.map('f', ['CCccccxX', 'CcchcxxX', 'cBBBBBBx', 'cBMmmMBX', 'cBmxxmBX', 'xBBBBBBX', 'xchxxmxX', '.xXXXXX.'])
    h.copy('f', 'b')
    h.outline('crust', faces='rflb', borders='b')

    # Cuirass: the crack and the ring it runs through, scale at the waist, a tasset under it.
    b = s.body
    b.shade('crust')
    b.map('f', [
        'CCccccxX',
        'CcchcxxX',
        'ccxmhcxX',
        'cxhMmxxX',
        'cxmhBBxX',
        'xhcBMmBX',
        'xccxBBhX',
        'SsrcxhmR',
        'RsSsrmhR',
        'CcxccxhX',
        'cxXcxxXX',
        'xXxXxXxX',
    ])
    b.map('b', [
        'CCcmMcxX',
        'CccMmcxX',
        'ccxmMxxX',
        'cxhMmhxX',
        'cxxmMxxX',
        'xcchmcxX',
        'xcxhhccX',
        'SsrhrsSR',
        'RsSrsSrR',
        'CcxccxxX',
        'cxXhxxXX',
        'xXxXxXxX',
    ])
    b.map('r', ['CcxX', 'ccxX', 'cxhX', 'cxmX', 'xhxX', 'xcxX', 'xcxX', 'SsrR', 'RsSR', 'CcxX', 'cxXX', 'xXXX'])
    b.map('l', ['CcxX', 'ccxX', 'cxxX', 'cxxX', 'xcxX', 'xchX', 'xcmX', 'SshR', 'RsSR', 'CcxX', 'cxXX', 'xXXX'])
    b.map('t', ['CCccccxX', 'CcchmcxX', 'ccxxxxxX', 'xxXXXXXX'])
    b.notch('f', 'b', [0, 2, 1, 0, 0, 1, 2, 0])
    b.notch('b', 'b', [2, 0, 1, 0, 0, 1, 0, 2])
    b.outline('crust', faces='rflb', borders='')

    # Arms: a slab of crust on the shoulder with its own crack and a brass rim, then a bracer bolted on.
    a = s.arm
    plate = ['CCcx', 'CcmX', 'chxX', 'cxxX', 'bBBY', '....', '....', '....', 'bBBY', 'cmxX', 'cxXX', '....']
    a.map('r', plate)
    a.map('f', plate)
    a.map('b', ['CCcx', 'CcxX', 'cxxX', 'cxXX', 'bBBY', '....', '....', '....', 'bBBY', 'cxxX', 'cxXX', '....'])
    a.map('l', ['ccxX', 'cxXX', 'xxXX', 'xXXX', 'bbYY', '....', '....', '....', 'bbYY', 'xxXX', 'xXXX', '....'])
    a.map('t', ['CCcx', 'CcmX', 'chxX', 'xxXX'])

    # Legs: hip plates either side of the scale, a kneecap of crust with a crack in it, a brass ankle.
    w = s.waist
    w.shade('scale', rows=(7, 12), faces='rflb')
    w.map('f', ['bBBxXBBY', 'CxSsrSxX', 'cxsSRsxX', 'xXrsSrXX', 'XXRrrRXX'], y=7)
    w.map('b', ['bBBBBBBY', 'CxxccxxX', 'cxhmxxXX', 'xXxhXXXX', 'XXRrrRXX'], y=7)
    w.map('r', ['bBBY', 'CcxX', 'cxxX', 'xxXX', 'xXXX'], y=7)
    w.copy('r', 'l', flip=True)
    g = s.leg
    shin = ['sSSr', 'RsrR', 'SrsS', 'CcxX', 'cmhX', 'chxX', 'xxXX', 'rRRs', 'sSSr', 'RsrR', 'bBBY', 'CcxX']
    g.map('f', shin)
    g.map('r', shin)
    g.map('b', ['sSSr', 'RsrR', 'SrsS', 'rRRs', 'sSSr', 'RsrR', 'CcxX', 'cxxX', 'xxXX', 'xXXX', 'bBBY', 'CcxX'])
    g.map('l', ['srrR', 'RrRR', 'rrRR', 'cxXX', 'xhXX', 'xxXX', 'xXXX', 'RRRR', 'srrR', 'RrRR', 'bbYY', 'xxXX'])

    # Boots: crust to a sole that is still hot all the way round.
    f = s.foot
    f.map('f', ['CcxX', 'ccxX', 'cxhX', 'mMmh', 'XXXX'], y=7)
    f.map('r', ['CcxX', 'cxxX', 'xhxX', 'hmMm', 'XXXX'], y=7)
    f.map('b', ['CcxX', 'cxxX', 'xxXX', 'hmhx', 'XXXX'], y=7)
    f.map('l', ['cxXX', 'xxXX', 'xXXX', 'hmhX', 'XXXX'], y=7)
    f.shade('crust', faces='u')

    # Fins: a web of heat between dark rays that fan from the shoulder, hot at the root and cooling to the ragged edge.
    wings(s, 'fin', 'bat', 'scale', 'crust')
    c = s.wing
    hot, cool = 'FFFFffffffeeeeeeEEEE', 'ssssssrrrrrrrrRRRRRR'
    for y in range(20):
        lean = y // 5
        c.map('b', [''.join('x' if (x - lean) % 3 == 0 else hot[y] for x in range(10))], y=y)
        c.map('f', [''.join('x' if (9 - x - lean) % 3 == 0 else cool[y] for x in range(10))], y=y)
    for face in 'bf':
        c.hline(face, 0, 0, 10, 'c')
    c.dots('b', 'M', (1, 1), (4, 2), (7, 1), (2, 3))
    recut(s, 'bat')
    c.outline('fin', faces='b', borders='b')
    c.outline('scale', faces='f', borders='b')


@armor('lintwoven')
def lintwoven(s):
    """Two felts down a seam that will not run straight. The wearer's right is the pale one. Every piece carries a part from a
    different tunnel: rime mail, sand wrapping, bound leaf, a tide knot, a patch that would not burn."""
    # L pale felt, Z plum felt, I rime mail, W sand wrapping, F bound leaf, U the patch that would not burn, T tunnel thread
    s.ramp('lint', ['C9C2DA', '9A92B2', '6A6288', '3E3858'], 'LlnN')
    s.ramp('plum', ['B6A0C8', '8A6E9E', '5E4674', '382848'], 'ZzqQ')
    s.ramp('ice', ['E6F6FF', '9CCDE8', '5A8FB8'], 'IiJ')
    s.ramp('sand', ['F2DFA8', 'CBAA66', '8C6E3A'], 'WwX')
    s.ramp('leaf', ['9EDB7A', '4F9E4A', '2A6038'], 'FfE')
    s.ramp('ember', ['FFB458', 'D9642A', '7E3018'], 'UuV')
    s.dot('T', 0x7CF0E0).dot('P', 0xFFE9A8).dot('t', 0x3E9C96)

    # The head sheet is not worn (the hood is a model) but the icon painter and the finishing pass read it.
    h = s.head
    h.shade('lint')
    h.map('f', ['LLllzZqQ', 'LllTzzqQ', 'IiIiIiIi', 'l......Q', 'l.P..I.Q', 'l......Q', 'lnt..tqQ', '.nntTqQ.'])
    h.copy('f', 'b')
    h.outline('lint', faces='rflb', borders='b')

    # Coat: the seam, three buttons off three other coats, a leaf patch on the chest, a cord for a belt with the sash end hanging.
    b = s.body
    b.shade('lint')
    b.map('f', [
        'LLllzZqQ',
        'LllTzzPQ',
        'llnltzqQ',
        'lFFTzzUQ',
        'lFfntzqQ',
        'llnTzzIQ',
        'lnnntqqQ',
        'XwXwXwXw',
        'WwlnzzqQ',
        'wXlntqPQ',
        'lXnnzqqQ',
        'nnnNqqQQ',
    ])
    b.map('b', [
        'ZZzzllnN',
        'ZzzzlnnN',
        'zzqTIlnN',
        'zqIqlTnN',
        'zqTqnInN',
        'zqqITnnN',
        'qqqqnnnN',
        'XwXwXwXw',
        'zqqtlUuN',
        'qqqqnuVN',
        'qqqtnnNN',
        'qQQQnNNN',
    ])
    b.map('r', ['LlnN', 'llnN', 'lnnN', 'lnnN', 'lnnN', 'lnnN', 'nnNN', 'XwXw', 'WwnN', 'wXnN', 'lnNN', 'nnNN'])
    b.map('l', ['ZzqQ', 'zzqQ', 'zqqQ', 'zqqQ', 'zqqQ', 'zqqQ', 'qqQQ', 'XwXw', 'zqqQ', 'zqqQ', 'qqQQ', 'qQQQ'])
    b.map('t', ['LLllzZqQ', 'LllnzzqQ', 'llnnzqqQ', 'nnNNqqQQ'])
    b.notch('f', 'b', [0, 0, 1, 0, 2, 0, 0, 1])
    b.notch('b', 'b', [1, 0, 0, 2, 0, 1, 0, 0])
    b.outline('lint', faces='rf', borders='')
    b.outline('plum', faces='l', borders='')

    # Arms: felt on the shoulder with the unburnt patch sewn over it, and a bracer wound from sand wrapping.
    a = s.arm
    sleeve = ['LlnN', 'lUun', 'luVn', 'lnnN', 'tnTn', '....', '....', '....', 'WwWw', 'wXwX', 'WwXw', '....']
    a.map('r', sleeve)
    a.map('f', sleeve)
    a.map('b', ['LlnN', 'llnN', 'lnnN', 'lnnN', 'tnTn', '....', '....', '....', 'WwWw', 'wXwX', 'WwXw', '....'])
    a.map('l', ['lnnN', 'nnNN', 'nnNN', 'nNNN', 'ntnt', '....', '....', '....', 'wXwX', 'XwXX', 'wXXw', '....'])
    a.map('t', ['LLln', 'LlnN', 'lnnN', 'nnNN'])

    # Leggings: felt to the knee, the knee bound in leaf, a tide knot of cord at the shin.
    w = s.waist
    w.shade('lint', rows=(7, 12), faces='rflb')
    w.map('f', ['XwXwXwXw', 'llntzzqQ', 'lnnTzqqQ', 'lnnntqqQ', 'nnnNqqQQ'], y=7)
    w.map('b', ['XwXwXwXw', 'zzqtlnnN', 'zqqTnnnN', 'zqqtnnNN', 'qqQQnNNN'], y=7)
    w.map('r', ['XwXw', 'llnN', 'lnnN', 'lnnN', 'nnNN'], y=7)
    w.map('l', ['XwXw', 'zzqQ', 'zqqQ', 'zqqQ', 'qqQQ'], y=7)
    g = s.leg
    wrap = ['LlnN', 'llnN', 'lnnN', 'lnnN', 'FfFf', 'fEfE', 'FfEE', 'llnN', 'lXwN', 'XwXw', 'lwXN', 'nnNN']
    g.map('f', wrap)
    g.map('r', wrap)
    g.map('b', ['LlnN', 'llnN', 'lnnN', 'lnnN', 'FfFf', 'fEfE', 'FfEE', 'llnN', 'lnnN', 'XwXw', 'lnnN', 'nnNN'])
    g.map('l', ['lnnN', 'nnNN', 'nnNN', 'nNNN', 'fEfE', 'EfEE', 'fEEE', 'nnNN', 'nNNN', 'wXwX', 'nNNN', 'NNNN'])

    # Boots: felt with a toe cap cut from the patch that would not burn, and tunnel thread up the heel.
    f = s.foot
    f.map('f', ['LlnN', 'UuuV', 'uUVV', 'uVVV', 'NNNN'], y=7)
    f.map('r', ['LlnN', 'lnUu', 'lnuV', 'nnVV', 'NNNN'], y=7)
    f.map('b', ['LltN', 'lnTN', 'lntN', 'nnNN', 'NNNN'], y=7)
    f.map('l', ['lnnN', 'nnNN', 'nnNN', 'nNNN', 'NNNN'], y=7)
    f.shade('lint', faces='u')

    # The scarf: a length from each of the six tunnels knitted end to end, the mark of a tunnel in thread on the plum, and a fringe.
    wings(s, 'lint', 'cape', 'plum', 'lint')
    c = s.wing
    bands = (('IIi', 'iiJ', 'JiJ'), ('ZZz', 'zzq', 'qzq'), ('WWw', 'wwX', 'XwX'), ('FFf', 'ffE', 'EfE'), ('LLl', 'lln', 'nln'), ('UUu', 'uuV', 'VuV'))
    for n, tones in enumerate(bands):
        for k, tone in enumerate(tones):
            y = n * 3 + k
            c.map('b', [''.join(tone[(x + n) % 3] if k == 2 else tone[min(2, x * 3 // 10)] for x in range(10))], y=y)
    c.map('b', ['IiIiIiIiIi', 'iJiJiJiJiJ'], y=18)
    c.map('b', ['_tT_', 'T__t', 't__T', '_Tt_'], x=3, y=3)
    c.dots('b', 'P', (2, 13), (7, 7))
    c.notch('b', 'b', [0, 2, 0, 3, 0, 2, 0, 3, 0, 2])
    c.notch('f', 'b', [2, 0, 3, 0, 2, 0, 3, 0, 2, 0])
    c.outline('lint', faces='b', borders='b')
    c.outline('plum', faces='f', borders='b')
