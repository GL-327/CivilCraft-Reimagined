"""The handmade batch: six humble sets, each from one thing a person with nothing could work by hand."""

from armor import *  # noqa: F403


def limb(p, f, r, b=None, l=None, y=0):
    """Paints the four sides of an arm, leg or boot; the back and the inner side repeat the front and the outer side unless given."""
    p.map('f', f, y=y).map('r', r, y=y).map('b', b or f, y=y).map('l', l or r, y=y)


@armor('bonework')
def bonework(s):
    """A rib cage worn over bare skin. Curved ribs wrap the chest and meet at a sternum, the spine runs down the back, a scapula caps each
    shoulder and long bones are lashed to the shins. Most of it is air, so the skin is the garment."""
    # B bone, C cord, S socket, E the ember left in the eyes
    s.ramp('bone', ['F6F0DA', 'DCD2B0', 'A99D7C', '5F5340'], 'BboD')
    s.ramp('cord', ['B07C45', '7A4D29', '452A19'], 'Ccd')
    s.dot('S', 0x1E150F).dot('E', 0xFFC24A)

    # Skull: two deep sockets with a hot pinprick in each, a nose pit and a row of teeth over a short jaw.
    h = s.head
    h.shade('bone')
    h.map('f', [
        'BBBBBBbo',
        'BbbbbbbD',
        'bSSbbSSD',
        'bSEbbESD',
        'bbbSSbbD',
        'obbSSbbD',
        '.BDBDBD.',
        '..bobo..',
    ])
    h.map('r', [
        'BBBBbbbo',
        'BbbbbbbD',
        'bbbbbbSD',
        'bbbSbbSD',
        'bbbbbbbD',
        'obbbbbbD',
        '.oBBbDbD',
        '..bbooD.',
    ])
    h.copy('r', 'l', flip=True)
    h.map('b', [
        'BBBBBBbo',
        'BbbbSbbD',
        'bbbSSbbD',
        'bbbSbbbD',
        'bbbbSbbD',
        'obbbSbbD',
        'obbbbbDD',
        '.oDDDDD.',
    ])
    h.map('t', [
        'BBBBBBBb',
        'BbbbSbbD',
        'BbbSSbbD',
        'BbSSbbbD',
        'BbbSSbbD',
        'BbbbSbbD',
        'bbbbbbbD',
        'bbDDDDDD',
    ])
    h.outline('bone', faces='rflb', borders='b')

    # Ribs: a collar bone, a sternum down the middle and four ribs that shorten towards the waist, bare skin between them.
    b = s.body
    b.map('f', [
        'oBBBBBBo',
        '.DbBbdD.',
        'BBBBbbbd',
        '.bbBbdd.',
        'BBBBbbbd',
        '.bbBbdd.',
        '.BBBbbd.',
        '..bBbd..',
        '..BBbb..',
        '...Bb...',
        '...bd...',
        '........',
    ])
    b.map('b', [
        'oBBBBBBo',
        '...BbD..',
        '.BBBbbd.',
        '...BbD..',
        '.BBBbbd.',
        '...BbD..',
        '..BBbd..',
        '...BbD..',
        '...Bbd..',
        '...bD...',
        '...bd...',
        '........',
    ])
    b.map('r', ['oBBo', 'bB.b', 'BBBb', 'B.b.', 'BBBb', 'b.b.', 'bBBo', '..b.', 'bBb.', '....', '....', '....'])
    b.copy('r', 'l', flip=True)
    b.map('t', ['BBBBBBBB', 'BbbbbbbD', 'bbbbbbbD', 'DDDDDDDD'])

    # Shoulder blade over the shoulder, a cord lashing and a forearm bone with a knob at each end.
    a = s.arm
    limb(a, [
        'BBBB', 'BbbD', 'oDDD', '.dd.', 'CcCc', '....', 'BBBo', '.bb.', '.bD.', '.bb.', 'BBBo', '....',
    ], [
        'BBBb', 'BbbD', 'bbDD', 'd.d.', 'CcCc', '....', 'BBBb', '.bo.', '.bD.', '.bo.', 'BBBb', '....',
    ])
    a.map('t', ['BBBB', 'BbbD', 'bbbD', 'DDDD'])
    a.outline('bone', faces='rflb', borders='b', rows=(0, 4))

    # Pelvis: a cord belt and two hip blades with the bare thigh showing in the gap, rib tips hanging from the belt.
    w = s.waist
    w.map('f', ['CcCcCcCd', 'BBBbbBBb', 'oBb..bBo', '.oB..Bo.', '..b..b..'], y=7)
    w.map('b', ['CcCcCcCd', 'BBBBBBBb', 'oBbBBbBo', '.oBbbBo.', '...bb...'], y=7)
    w.map('r', ['CcCd', 'BBBb', 'oBbD', '.oB.', '..b.'], y=7)
    w.copy('r', 'l', flip=True)

    # Kneecap above a lashed shin bone, the thigh bare.
    g = s.leg
    limb(g, [
        '....', '....', 'CcCc', '....', '.BB.', 'BBBo', 'obbD', '.bD.', 'CcCc', '.bD.', 'CcCc', '.bD.',
    ], [
        '....', '....', 'CcCc', '....', '.BB.', 'BBbo', 'obbD', '.bD.', 'CcCc', '.bD.', 'CcCc', '.bD.',
    ])
    g.outline('bone', faces='rflb', borders='b', rows=(4, 7))

    # Boots: cord wrapped round the foot in bands with a bone toe cap.
    f = s.foot
    limb(f, ['cCCc', 'dcdc', 'CCCC', 'dcdd', 'BBBo', 'dddd'], ['cCCc', 'dcdc', 'CCCC', 'dcdd', 'BBbo', 'dddd'], y=6)
    f.shade('cord', faces='u')


@armor('barkhide')
def barkhide(s):
    """A coat of split bark, shard over shard. The front is laced open over pale wood, moss grows where the rain runs off, a sap knot
    glows amber on the chest and the shoulders end in the cut face of a log with its rings showing."""
    # K bark, W pale wood, M moss, S and T the sap
    s.ramp('bark', ['B98A4E', '8A5E34', '5A3B21', '311F12'], 'KkxX')
    s.ramp('wood', ['F4D595', 'D4A864', '9A6C3C'], 'Wwv')
    s.ramp('moss', ['BCE266', '68A63A', '326A28'], 'Mmq')
    s.dot('S', 0xFFD24A).dot('T', 0xE5701A)

    # Helm: a bark mask with two eye slits cut clean through, a sap knot on the brow, a moss beard. The crown is a log end.
    h = s.head
    h.shade('bark')
    h.map('f', [
        'KKkkkkkx',
        'KkkSTkkX',
        'kkxTxxkX',
        'k..xx..x',
        'KkxkkxkX',
        'KkMMmmkx',
        '.kmMMmq.',
        '..qmmq..',
    ])
    h.map('r', [
        'KKkkkkkx',
        'Kkxkkxkx',
        'kkkxkkxx',
        'kxkkkxkx',
        'kkkxkkkx',
        'KkMMkkkx',
        '.kmMkxx.',
        '..qmmq..',
    ])
    h.copy('r', 'l', flip=True)
    h.map('b', [
        'KKkkkkkx',
        'Kkxkxkkx',
        'kkxkkxkx',
        'kxkkxkkx',
        'kkkxkkxx',
        'kxkkMMkx',
        'kkxkmMkx',
        '.xkkqqx.',
    ])
    h.map('t', [
        'KKKKKKKk',
        'KWWWWWWk',
        'kWwwwwWx',
        'kwvvvwwx',
        'kwvWvwwx',
        'kwvvvwwx',
        'kWwwwWwx',
        'kkxxxxxX',
    ])
    h.outline('bark', faces='rflb', borders='b')

    # Coat: bark shards both sides, a pale wood opening laced with cord, a lit sap knot on the left breast, moss low on the right.
    b = s.body
    b.shade('bark')
    b.map('f', [
        'KKKkWwxx',
        'KkkkWwxx',
        'xxxxWwXX',
        'KSTkWwxx',
        'kTTkWwxx',
        'xxxxWwXX',
        'KkkkWwxx',
        'kkkkWwxx',
        'xxxxWwXX',
        'kkkkWwmm',
        'kkkkvvmq',
        'kkkkkkqx',
    ])
    b.map('b', [
        'KKKkkkxx',
        'KkkkkkxX',
        'xxxxxxXX',
        'KkkkkkxX',
        'kkkkkkxX',
        'xxxxxxXX',
        'KkkkkkxX',
        'kkkkkkxX',
        'xxxxxxXX',
        'kkkkkMmX',
        'kkkkkmqX',
        'kkkkkkxx',
    ])
    b.notch('f', 'b', [2, 1, 3, 0, 0, 2, 1, 2])
    b.notch('b', 'b', [1, 3, 1, 2, 3, 1, 2, 1])
    b.map('r', ['KKkx', 'Kkxx', 'kkkx', 'kxkx', 'kkxX', 'kxkx', 'kkxx', 'xkkx', 'kkxX', 'kxMm', 'xkmq', 'kxxx'])
    b.copy('r', 'l', flip=True)
    b.notch('r', 'b', [2, 1, 2, 1])
    b.notch('l', 'b', [1, 2, 1, 2])
    b.map('t', ['KKKKKKKK', 'KkkkkkkX', 'kkkkkkkX', 'xxxxxxxX'])
    b.outline('bark', faces='fbrl', borders='b', rows=(8, 12))

    # Shoulders end in the cut face of a log: pale rings, a dark rim. Bark bracer low on the bare forearm.
    a = s.arm
    limb(a, [
        'KWWK', 'WwwW', 'WvvW', 'kwwk', 'KkxX', '....', '....', '....', '....', 'Kkxk', 'kxXx', 'xXXx',
    ], [
        'KWWK', 'WwvW', 'WvwW', 'kwwk', 'KkxX', '....', '....', '....', '....', 'Kkxk', 'kxXx', 'xXXx',
    ])
    a.map('t', ['KKKK', 'KWWk', 'kWwx', 'xxxx'])

    # Chaps of loose shards: the thigh stays bare behind them, a pale wooden knee and a moss tuft.
    w = s.waist
    w.map('f', ['XXXXXXXX', 'KkkxxkkK', 'kxk..kxk', 'kk....kk', 'xk....kx'], y=7)
    w.map('b', ['XXXXXXXX', 'KkkxkxkK', 'kxkkxkxk', 'kxkkkkxk', 'xkxkkxkx'], y=7)
    w.map('r', ['XXXX', 'Kkxx', 'kkxx', 'kxkx', 'xkxx'], y=7)
    w.copy('r', 'l', flip=True)
    g = s.leg
    limb(g, [
        'KkxK', 'kxkx', 'Kkxk', 'kxkx', 'WWww', 'wvvw', 'kxMm', 'xkmq', 'kkxx', 'xkkx', 'kxkx', 'xxxx',
    ], [
        'KkxK', 'kxkx', 'Kkxk', 'kxkx', 'WWww', 'wvvw', 'kxMm', 'xkmq', 'kkxx', 'xkkx', 'kxkx', 'xxxx',
    ])
    f = s.foot
    limb(f, ['KkkK', 'kxkx', 'Kkkx', 'XXXX', 'xXxX', 'XXXX'], ['KkkK', 'kxkx', 'kkkx', 'XXXX', 'xXxX', 'XXXX'], y=6)
    f.shade('bark', faces='u')


@armor('reedweave')
def reedweave(s):
    """River reed woven in two directions: a conical rain hat, a crossed-strap jerkin that leaves the arms bare and a long skirt of
    hanging reeds bound with cord. Pale yellow reed, green where it is still fresh."""
    # R dry reed, G fresh green reed, C cord
    s.ramp('reed', ['F1E39B', 'D5BF62', 'A28D3E', '62561F'], 'RrdD')
    s.ramp('green', ['B6D85E', '7FA83F', '49702C'], 'Ggq')
    s.ramp('cord', ['B8793C', '81502A', '482C17'], 'Ccx')

    # Hat: a cone seen from the side, woven courses stepping out from the apex to a wide brim that shades the open face.
    h = s.head
    h.shade('reed')
    h.map('f', [
        '...RR...',
        '..RrrD..',
        '.RrdrdD.',
        'RrGgrGgD',
        'RRRRRRRD',
        'dddddddd',
        '.c....c.',
        '.x....x.',
    ])
    h.map('r', [
        '...RRr..',
        '..RrrdD.',
        '.RrdrdrD',
        'RrGgrGgD',
        'RRRRRRRD',
        'dddddddd',
        '.c.....c',
        '.x.....x',
    ])
    h.copy('r', 'l', flip=True)
    h.map('b', [
        '...RR...',
        '..RrrD..',
        '.RrGrdD.',
        'RrrgGrrD',
        'RRRRRRRD',
        'dddddddd',
        '.r....d.',
        '........',
    ])
    h.map('t', [
        'dddddddd',
        'dRRRRRRD',
        'dRrrrrdD',
        'dRrddrdD',
        'dRrddrdD',
        'dRrrrrdD',
        'dRrrrrdD',
        'dddddddd',
    ])
    h.outline('reed', faces='rflb', borders='b', rows=(0, 5))

    # Jerkin: woven rows, two green cords crossed over the chest, a plunging neck, the reed ends hanging free at the hem.
    b = s.body
    b.shade('reed')
    b.checker('reed', 1, faces='fb')
    b.map('f', [
        '.RR..RR.',
        'RrrGgrrD',
        'RrGgGgrD',
        'rrrGGgrd',
        'rrGgrGgd',
        'rGgrrrGg',
        'rgrrrrgG',
        'drrrrrrd',
        'CCCCCCCC',
        'RrRrRrRd',
        'RrRrRrRd',
        'rdr.rdr.',
    ])
    b.map('b', [
        'RRRRRRRR',
        'RrrrrrrD',
        'rGgrrGgd',
        'rrGgGgrd',
        'rrrGgrrd',
        'rrGgGgrd',
        'rGgrrGgd',
        'drrrrrrd',
        'CCCCCCCC',
        'RrRrRrRd',
        'RrRrRrRd',
        'rdr.rdr.',
    ])
    b.map('r', ['RRRr', 'RrrD', 'rGgd', 'rrrd', 'rrgd', 'rrrd', 'rrrd', 'drrd', 'CCCC', 'RrRd', 'RrRd', 'rdr.'])
    b.copy('r', 'l', flip=True)
    b.map('t', ['RRRRRRRR', 'RrrrrrrD', 'rrrrrrrd', 'dddddddd'])
    b.outline('reed', faces='fb', borders='b', rows=(11, 12))

    # Arms bare. A reed strap over each shoulder and a woven cuff on the wrist.
    a = s.arm
    limb(a, [
        'RRrr', 'rGGd', 'dGgd', '....', '....', '....', '....', '....', '....', 'CCCC', 'rGgd', 'dddd',
    ], [
        'RRrr', 'rGgd', 'dGgd', '....', '....', '....', '....', '....', '....', 'CCCC', 'rGgd', 'dddd',
    ])
    a.map('t', ['RRRR', 'RrrD', 'rrrd', 'dddd'])

    # Skirt: long reeds hung from the cord belt, uneven in length and tipped green, a bound band half way down.
    w = s.waist
    w.map('f', ['CCcCCcCC', 'RrRrRrRd', 'RrRrRrRd', 'ccccccc.', 'RrGrRgRd'], y=7)
    w.map('b', ['CCcCCcCC', 'RrRrRrRd', 'RrRrRrRd', 'ccccccc.', 'RrRrRrRd'], y=7)
    w.map('r', ['CCcC', 'RrRd', 'RrRd', 'cccc', 'RrRd'], y=7)
    w.copy('r', 'l', flip=True)
    w.notch('f', 'b', [1, 0, 2, 0, 1, 0, 2, 1])
    w.notch('b', 'b', [0, 2, 1, 2, 0, 2, 1, 0])
    w.notch('r', 'b', [1, 0, 2, 0])
    w.notch('l', 'b', [0, 2, 0, 1])
    g = s.leg
    limb(g, [
        'RrRd', 'RrRd', 'RrGd', 'RrRd', 'rdrd', 'CCCC', 'rGgd', 'rGgd', 'CCCC', 'rrrd', 'dddd', 'dddd',
    ], [
        'RrRd', 'RrRd', 'RrGd', 'RrRd', 'rdrd', 'CCCC', 'rGgd', 'rGgd', 'CCCC', 'rrrd', 'dddd', 'dddd',
    ])
    g.notch('f', 'b', [0, 0, 0, 0])
    f = s.foot
    limb(f, ['CCCC', 'rGgd', 'RrrD', 'CCCC', 'rrrd', 'dddd'], ['CCCC', 'rGgd', 'RrrD', 'CCCC', 'rrrd', 'dddd'], y=6)
    f.shade('reed', faces='u')


@armor('rawhide')
def rawhide(s):
    """A hunter's jacket: one hide wrapped across the chest and laced down the side, a thick fur mantle on the shoulders, patched and
    stitched, with fur cuffs and a fur-lined hood that hangs in a point at the back."""
    # H hide, F fur, S stitch
    s.ramp('hide', ['E0A870', 'B07848', '7C4F2E', '482C1B'], 'HhrR')
    s.ramp('fur', ['FFF6E2', 'E6D2AA', 'B49A74', '7A6448'], 'FfgG')
    s.dot('S', 0x2A180D).dot('P', 0xCE9A62)

    # Hood: hide over the crown with a ring of shaggy fur round an open face, the stitched seam down the middle.
    h = s.head
    h.shade('hide')
    h.map('f', [
        'HHHhhHhr',
        'HhhShShr',
        'FFFFFFFg',
        'Ff....fg',
        'Fg....fg',
        'Ff....Gg',
        'FFf..fFg',
        'gGFFFFGG',
    ])
    h.map('r', [
        'HHHhhhhr',
        'HhhhhhhR',
        'FFFfhhhr',
        'FFFFfhFg',
        'FfgFFFFg',
        'FFgfFfGg',
        'FfgFFGgG',
        'gGgGGGGG',
    ])
    h.copy('r', 'l', flip=True)
    h.map('b', [
        'HHHhShhr',
        'HhhhShhr',
        'hhhhShhR',
        'hhhrShrR',
        'hhrrSrrR',
        '.hrrSrrR',
        '..rrSrR.',
        '...rSR..',
    ])
    h.map('t', [
        'HHHHHHHh',
        'HhhhShhr',
        'HhhhShhr',
        'HhhhShhr',
        'HhhhShhr',
        'hhhhShhr',
        'hhhrSrrR',
        'rrrrrrrR',
    ])
    h.outline('hide', faces='rflb', borders='b', rows=(0, 7))

    # Jacket: a hide that wraps from the left shoulder across to the right hip with a fur edge and lacing down the side.
    b = s.body
    b.shade('hide')
    b.map('f', [
        'FFFFhhHh',
        'FfFFFhhr',
        'hFfFFhrR',
        'hhFfFFrR',
        'hhhFfFFr',
        'hPPhFfFr',
        'hPShhFFr',
        'hhhhhFFR',
        'hhhhhhFF',
        'SrSrSrSr',
        'rrrhhrrR',
        'rRrrRrrR',
    ])
    b.map('b', [
        'HHHHHHHh',
        'HhhhShhr',
        'hhhhShhr',
        'hPPhShhr',
        'hPShSrhr',
        'hhhhSrhR',
        'hhhhSrrR',
        'hhhhSrrR',
        'hhrhSrrR',
        'SrSrSrSr',
        'rrrhShrR',
        'rRrrSrrR',
    ])
    b.map('r', ['FFfh', 'FfFh', 'hFFr', 'hhFF', 'SShr', 'hhhR', 'Shhr', 'hhhR', 'hhrR', 'SrSr', 'rrhR', 'rRrR'])
    b.copy('r', 'l', flip=True)
    b.notch('f', 'b', [1, 2, 0, 0, 1, 2, 3, 2])
    b.notch('b', 'b', [2, 1, 2, 1, 0, 1, 2, 3])
    b.map('t', ['FFFFFFFF', 'FffffffG', 'hhhhhhhr', 'rrrrrrrR'])
    b.outline('hide', faces='fb', borders='b', rows=(9, 12))

    # Fur mantle over each shoulder, a patch and a stitched cuff of fur; the forearm is bare between.
    a = s.arm
    limb(a, [
        'FFFF', 'FfgF', 'fgGg', 'GGgG', '....', '....', '....', '....', '....', 'FFFf', 'FfFg', 'gGgG',
    ], [
        'FFFF', 'FfFg', 'fFgG', 'GgGG', '....', '....', '....', '....', '....', 'FFFf', 'FfFg', 'gGgG',
    ])
    a.map('t', ['FFFF', 'FffG', 'fffG', 'GGGG'])
    a.outline('fur', faces='rflb', borders='b', rows=(0, 4), light=0, dark=3)

    # Kilt strip of fur front and back with the sides bare, thighs bare, lashed shins and fur-topped boots.
    w = s.waist
    w.map('f', ['SrSrSrSr', '..FFFF..', '..FfFg..', '...gG...', '........'], y=7)
    w.map('b', ['SrSrSrSr', '..FFFF..', '..FfFg..', '...gG...', '........'], y=7)
    w.map('r', ['SrSr', '....', '....', '....', '....'], y=7)
    w.copy('r', 'l', flip=True)
    g = s.leg
    limb(g, [
        'HhhR', 'HhSR', 'hhSr', 'hhSr', 'FFFf', 'FfgG', 'hhhr', 'SSSS', 'HhhR', 'hhhR', 'SSSS', 'rrrR',
    ], [
        'HhhR', 'hhSR', 'hhSr', 'hhhr', 'FFFf', 'FfgG', 'hhhr', 'SSSS', 'HhhR', 'hhhR', 'SSSS', 'rrrR',
    ])
    f = s.foot
    limb(f, ['FFFF', 'FfgG', 'HhhR', 'hhrR', 'hrrR', 'RRRR'], ['FFFF', 'FfgG', 'HhhR', 'hhrR', 'hrrR', 'RRRR'], y=6)
    f.shade('hide', faces='u')


@armor('kilnware')
def kilnware(s):
    """Fired clay worn as a set of pots. The cuirass is a round-bellied amphora with a lipped neck, the shoulders are bowls turned over,
    the glaze has run in drips from every rim and the fire still shows red in the cracks."""
    # C clay, G glaze, E the fire in the cracks
    s.ramp('clay', ['F0955C', 'C96B3C', '964A2B', '5C2C1A'], 'CcdD')
    s.ramp('glaze', ['FFF1C4', 'F0CC86', 'BE8E4A'], 'Ggz')
    s.dot('E', 0xFF4A1C).dot('K', 0x2B1810)

    # Helm: a bowl with a glazed lip, one wide visor slit that burns at its edge and a crack running down from the crown.
    h = s.head
    h.shade('clay')
    h.map('f', [
        'GGGGGGGz',
        'Gggggggz',
        'CCcEcCcd',
        'ccKKKKKd',
        'CcEKKKEd',
        'ccdcccdd',
        'ccccdcdd',
        '.dddddD.',
    ])
    h.dots('f', 'g', (1, 1)).dots('f', 'E', (3, 5))
    h.map('r', [
        'GGGGGGGz',
        'Gggggggz',
        'CCcCEcCd',
        'ccccKKKd',
        'CcEcKKKd',
        'ccdcccdd',
        'ccccdcdd',
        '.dddddD.',
    ])
    h.copy('r', 'l', flip=True)
    h.map('b', [
        'GGGGGGGz',
        'Gggggggz',
        'CCcCEcCd',
        'ccCcEccd',
        'CcCEEcdd',
        'ccdcEcdd',
        'ccccdcdd',
        '.dddddD.',
    ])
    h.map('t', [
        'GGGGGGGG',
        'Gggggggz',
        'GgCCCCgz',
        'GgCccCgz',
        'GgCccCgz',
        'GgCCCCgz',
        'Gggggggz',
        'zzzzzzzz',
    ])
    h.outline('clay', faces='rflb', borders='b')

    # Amphora: a lipped neck ring, a fat belly with the glaze run down it in drips, cracks that glow, a foot ring at the hem.
    b = s.body
    b.shade('clay')
    b.map('f', [
        '.GGGGGG.',
        'cGggggzc',
        'CCGgGgcd',
        'CcgGzgcd',
        'CGgcEczd',
        'CgzCcEcd',
        'CcCcdcdd',
        'CCcEcdcd',
        'CcdEcddd',
        'cCcdcdDd',
        'cdGGGGdD',
        '.dDDDDD.',
    ])
    b.map('b', [
        '.GGGGGG.',
        'cGggggzc',
        'CCcGgccd',
        'CcGgzgcd',
        'CCcgcEcd',
        'CcCcEccd',
        'CcCEcdcd',
        'CCcEcdcd',
        'CcdcddDd',
        'cCcdcdDd',
        'cdGGGGdD',
        '.dDDDDD.',
    ])
    b.map('r', ['GGGG', 'Gggz', 'CGgd', 'CgzD', 'CcEd', 'CcEd', 'CcDd', 'CEcd', 'CcdD', 'cdDD', 'GGGD', 'DDDD'])
    b.copy('r', 'l', flip=True)
    b.map('t', ['GGGGGGGG', 'GCCCCCCz', 'Gccccccz', 'zzzzzzzz'])
    b.notch('f', 'b', [2, 1, 0, 0, 0, 0, 1, 2])
    b.notch('b', 'b', [2, 1, 0, 0, 0, 0, 1, 2])
    b.notch('f', 't', [2, 0, 0, 0, 0, 0, 0, 2])
    b.outline('clay', faces='fb', borders='bt')

    # Bowls turned over for shoulders with glaze dripping from the rim, a banded forearm bare above the cuff.
    a = s.arm
    limb(a, [
        'GGGG', 'CcCd', 'CGgc', 'czgd', '....', '....', '....', '....', 'dDDd', 'GGGG', 'CcCd', 'dddd',
    ], [
        'GGGG', 'CcCd', 'CcGc', 'cGzd', '....', '....', '....', '....', 'dDDd', 'GGGG', 'CcCd', 'dddd',
    ])
    a.map('t', ['GGGG', 'Gggz', 'Gggz', 'zzzz'])
    a.outline('clay', faces='rflb', borders='b', rows=(1, 4))

    # Tassets cut from a broken jar, jagged, a pot for each knee, shins banded.
    w = s.waist
    w.map('f', ['dDDDDDDd', 'CcCcdcdd', 'CcEcdcdd', '.ccdcdD.', '..cd.dd.'], y=7)
    w.map('b', ['dDDDDDDd', 'CcCcdcdd', 'CcdEdcdd', '.ccdcdD.', '..cd.dd.'], y=7)
    w.map('r', ['dDDd', 'CcCd', 'CEcd', 'cdcd', '.cd.'], y=7)
    w.copy('r', 'l', flip=True)
    g = s.leg
    limb(g, [
        'GGGG', 'CcCd', 'CcEd', 'cdcd', 'GGGG', 'CcCd', 'CcEd', 'dDDd', 'cCcd', 'dddd', 'cCcd', 'dDDd',
    ], [
        'GGGG', 'CcCd', 'CcEd', 'cdcd', 'GGGG', 'CcCd', 'CcEd', 'dDDd', 'cCcd', 'dddd', 'cCcd', 'dDDd',
    ])
    f = s.foot
    limb(f, ['GGGG', 'CcCd', 'CcEd', 'cddd', 'dDDd', 'DDDD'], ['GGGG', 'CcCd', 'CcEd', 'cddd', 'dDDd', 'DDDD'], y=6)
    f.shade('clay', faces='u')


@armor('fieldstone')
def fieldstone(s):
    """Armour a farmer could build from the stones he pulled out of a field, laid dry with no cut or shaping: a boulder on each
    shoulder, a wall of cobbles on the chest, moss in the joints and twine holding it on."""
    # S stone, J joint, M moss, T twine
    s.ramp('stone', ['D2D4D6', 'A2A6AA', '70757B', '454A50'], 'SsnN')
    s.ramp('moss', ['A4D058', '5F9A36', '326228'], 'Mmq')
    s.ramp('twine', ['E0C080', 'B08C4C', '6E532A'], 'Ttu')
    s.dot('J', 0x23262A)

    # Helm: one slab brow over a dark slot with the stones laid above it and moss in the cracks.
    h = s.head
    h.shade('stone')
    h.map('f', [
        'SSsJSsSn',
        'SssJssJn',
        'SSSSSSSN',
        'nnnnnnnN',
        'JJJJJJJJ',
        'sJSSJsSn',
        'sJSsJssn',
        '.JnnJnN.',
    ])
    h.map('r', [
        'SSsJSssn',
        'SssJsJsn',
        'SSSSSSSN',
        'nnnnnnnN',
        'JJJJJJJJ',
        'sJSsJSsn',
        'sJssJssn',
        '.JnnJnN.',
    ])
    h.copy('r', 'l', flip=True)
    h.map('b', [
        'SSsJSsSn',
        'SssJssJn',
        'sJSSJsSn',
        'sJSsJssn',
        'MMJSSJsn',
        'mMJsnJnn',
        'sJnnJnnn',
        '.JnnJnN.',
    ])
    h.map('t', [
        'SSsJSssn',
        'SJsSJssn',
        'sSSJSsMm',
        'sJsSJMmq',
        'SSsJSsMm',
        'sJSsJsss',
        'sSsSJsnn',
        'nnnnnnnN',
    ])
    h.dots('f', 'M', (0, 4)).dots('f', 'm', (1, 4))
    h.outline('stone', faces='rflb', borders='b')

    # Cuirass: a dry wall with bigger stones low down, a diagonal of twine, one boulder in the middle of the chest, moss at the joints.
    b = s.body
    b.shade('stone')
    b.map('f', [
        'SSJSsJSs',
        'SsJSsJSn',
        'JJJJJJJJ',
        'SsSJSSsJ',
        'SssJSssJ',
        'JJJTJJJJ',
        'sSSStsSn',
        'SSsSSTnN',
        'JJJJJJtJ',
        'SSSsJSSn',
        'SsSsJSsn',
        'nnnNNnnN',
    ])
    b.map('f', ['_SSS_', '_SssN_'], x=1, y=3)
    b.map('f', ['MmmM', 'mMqm'], x=0, y=8)
    b.map('b', [
        'SSJSsJSs',
        'SsJSsJSn',
        'JJJJJJJJ',
        'sSSJSsSn',
        'sssJSssn',
        'JJJJJJJJ',
        'SSsJSSsn',
        'SssJSsnN',
        'JJJJJJJJ',
        'sSSJSsSn',
        'SssJSssn',
        'nnnNnnnN',
    ])
    b.map('r', ['SSJs', 'SsJn', 'JJJJ', 'SsJn', 'SsJn', 'JJJJ', 'SsJn', 'SsJn', 'JJJJ', 'SsJn', 'SsJn', 'nnnN'])
    b.copy('r', 'l', flip=True)
    b.map('t', ['SSSSSSSS', 'SJsSJssn', 'sSJssSJn', 'nnnnnnnN'])
    b.notch('f', 'b', [0, 1, 0, 1, 0, 1, 0, 1])
    b.outline('stone', faces='fb', borders='b', rows=(10, 12))

    # A boulder on each shoulder, bare forearm, a cobble cuff with twine lashing it.
    a = s.arm
    limb(a, [
        'SSSs', 'SsSn', 'SSsN', 'nNnN', 'TtTt', '....', '....', '....', '....', 'TtTt', 'SsJn', 'nNNN',
    ], [
        'SSSs', 'SssN', 'sSsN', 'nNnN', 'TtTt', '....', '....', '....', '....', 'TtTt', 'SsJn', 'nNNN',
    ])
    a.map('t', ['SSSS', 'SssN', 'sssN', 'NNNN'])
    a.outline('stone', faces='rflb', borders='b', rows=(0, 4))

    # Tassets of flat slabs with the thigh bare between them, greaves, a knee boulder and heavy boots.
    w = s.waist
    w.map('f', ['TtTtTtTt', 'SSJSSJSs', 'SsJ..JsN', '.sJ..JN.', '..N..N..'], y=7)
    w.map('b', ['TtTtTtTt', 'SSJSSJSs', 'SsJSsJsN', '.sJssJN.', '..NssN..'], y=7)
    w.map('r', ['TtTt', 'SSJs', 'SsJN', '.sN.', '..N.'], y=7)
    w.copy('r', 'l', flip=True)
    g = s.leg
    limb(g, [
        '....', '....', '....', '....', 'SSSs', 'SsSn', 'SssN', 'nNnN', 'SJSs', 'SsJn', 'JJJJ', 'nNNN',
    ], [
        '....', '....', '....', '....', 'SSSs', 'SsSn', 'SssN', 'nNnN', 'SJSs', 'SsJn', 'JJJJ', 'nNNN',
    ])
    f = s.foot
    limb(f, ['SSJs', 'SsJn', 'JJJJ', 'SSsn', 'nNnN', 'NNNN'], ['SSJs', 'SsJn', 'JJJJ', 'SSsn', 'nNnN', 'NNNN'], y=6)
    f.shade('stone', faces='u')
