"""The nether batch: worn textures for the three sets made from what lives in the heat.
"""

from armor import *  # noqa: F403


@armor('kilnplate')
def kilnplate(s):
    """Brick-red plate banded in brass, built to stand in a furnace. The heat it has taken shows where the plates meet: two slits
    that burn in the visor, a core in the chest, a seam down the spine and a lit band at every joint."""
    # K brick, G brass, Y the heat in the seams
    s.ramp('brick', ['B4544A', '8A3A36', '5E2428', '34141C'], 'KkqQ')
    s.ramp('brass', ['F2D27A', 'C89A3C', '8A6420'], 'GgH')
    s.ramp('heat', ['FFE880', 'FF9A2A', 'E0480E'], 'YyR')

    # Helm: a brass ridge over the crown, a dark visor with two burning slits, vents in the chin.
    h = s.head
    h.shade('brick')
    h.map('f', [
        'KKkGGkkq',
        'KkkGGkkq',
        'kQQQQQQq',
        'kQYyQyYq',
        'kqQRQRQq',
        'kkqGGqkq',
        'kqyQQyQq',
        'kkQqqQkq',
    ])
    h.map('r', [
        'KKKkkkkk',
        'Kkkkkkkq',
        'kkkqQQQk',
        'kkqqQyYk',
        'kqqqQRQk',
        'kkGGGGqk',
        'kqqkkkqq',
        'kkQQQQQq',
    ])
    h.copy('r', 'l', flip=True)
    h.map('b', [
        'KKkGGkkQ',
        'KkkGgkkQ',
        'kkqGgqkQ',
        'kqqyRqkq',
        'kqqRyqkq',
        'kkqqqqkq',
        'kGGGGGGq',
        'kQQQQQQQ',
    ])
    h.map('t', [
        'KKkGGkqq',
        'KkkGGkqq',
        'KkkGgkqq',
        'KkkGgkqq',
        'kkkGgkqq',
        'kkkggkqq',
        'kkqgHqqq',
        'kqqHHqqq',
    ])
    h.outline('brick', faces='rflb', borders='b')

    # Cuirass: brass shoulders, a molten core, a brass belt, lames below it. The back carries the seam.
    b = s.body
    b.shade('brick')
    b.bands('brick', (8, 12), step=2)
    b.map('f', [
        'GGkqqkGG',
        'KgkqqkgQ',
        'kkqYYqkk',
        'kqYyyYqk',
        'kqyRRyqk',
        'kkqRRqkk',
        'GGGGGGGG',
        'gHgHgHgH',
    ])
    b.map('b', [
        'GGkqqkGG',
        'KkkYykkQ',
        'kkqyRqkk',
        'kkqRyqkk',
        'kkqyRqkk',
        'kkqRRqkk',
        'GGGGGGGG',
        'gHgHgHgH',
    ])
    b.map('r', ['GGkk', 'Kkkq', 'kkqq', 'kqqq', 'kqqq', 'kkqq', 'GGGG', 'gHgH'])
    b.copy('r', 'l', flip=True)
    b.notch('f', 'b', [0, 1, 0, 2, 2, 0, 1, 0])
    b.notch('b', 'b', [1, 0, 1, 0, 0, 1, 0, 1])
    b.map('t', ['GGGGGGGG', 'KkkkkkkQ', 'kkqqqqkq', 'qqqqQQQQ'])
    b.outline('brick', faces='rflb', borders='b')

    # A brass rimmed pauldron, a gap at the elbow, a vambrace with a lit band.
    a = s.arm
    plate = ['GGGG', 'KkkK', 'kkkq', 'kqqq', 'yRRy', 'qqqq', '....', 'GGGG', 'kkkq', 'yRRy', 'kqkq', 'qQqQ']
    a.map('r', plate)
    a.map('f', plate)
    a.map('b', plate)
    a.map('l', ['gggg', 'kqqk', 'qqqq', 'qQQq', 'RyyR', 'QQQQ', '....', 'gggg', 'qqqQ', 'RyyR', 'qQqQ', 'QQQQ'])
    a.map('t', ['GGGG', 'KkkK', 'kkkq', 'kqqq'])

    # Tassets under the belt, thigh plates, a lit knee, shins.
    w = s.waist
    w.shade('brick', rows=(7, 12), faces='rflb')
    w.map('f', ['GGGGGGGG', 'KKKKKKKK', 'kkkkkkkk', 'qqqqqqQQ', 'qQyqQyQq'], y=7)
    w.map('b', ['GGGGGGGG', 'KKKKKKKK', 'kkkkkkkk', 'qqqqqqQQ', 'qQyqQyQq'], y=7)
    w.map('r', ['GGGG', 'KKKK', 'kkkk', 'qqqq', 'qQqQ'], y=7)
    w.copy('r', 'l', flip=True)
    w.notch('f', 'b', [0, 1, 0, 0, 0, 0, 1, 0])
    g = s.leg
    shin = ['KKKK', 'kkkk', 'kqqk', 'qqqq', 'yYYy', 'KkkK', 'kqqk', 'qQQq', 'GGGG', 'kkkq', 'qqqq', 'QQQQ']
    g.map('f', shin)
    g.map('r', shin)
    g.map('b', ['KKKK', 'kkkk', 'kqqk', 'qqqq', 'RyyR', 'KkkK', 'kqqk', 'qQQq', 'GGGG', 'kkkq', 'qqqq', 'QQQQ'])
    g.map('l', ['kkkk', 'kqqk', 'qqqq', 'qQQq', 'RyyR', 'kqqk', 'qqqq', 'QQQQ', 'gggg', 'kqqq', 'qQQq', 'QQQQ'])

    # Tall boots: a brass cuff, plates over the instep, a lit toe seam.
    f = s.foot
    f.map('f', ['GGGG', 'kkkq', 'kqqq', 'yyyy', 'qqqq', 'QQQQ'], y=6)
    f.map('r', ['GGgg', 'kkkq', 'kqqq', 'yRRy', 'qqqq', 'QQQQ'], y=6)
    f.map('l', ['gggg', 'kqqq', 'qqqq', 'RyyR', 'qQQq', 'QQQQ'], y=6)
    f.map('b', ['GGGG', 'kkkq', 'kqqq', 'RyyR', 'qqqq', 'QQQQ'], y=6)
    f.shade('brick', faces='u')


@armor('soulwick')
def soulwick(s):
    """A dark hooded robe with a cold light sewn into it. The face is open under the hood and a flame sits at each temple. A lantern
    burns at the chest inside a bone clasp, a bone belt holds the skirt, and the same light runs round every cuff and hem."""
    # C cloth, W bone, S the soul light
    s.ramp('cloth', ['4A5A6E', '2E3A4C', '1C2432', '0E121C'], 'CcvV')
    s.ramp('bone', ['F2EAD0', 'C8BC98', '8E8262'], 'WwN')
    s.ramp('soul', ['C8FFFF', '5CE0F0', '1C8CB4'], 'SsT')

    # Hood: open face, a flame at each temple, a bone clasp under the chin, a light on the crown.
    h = s.head
    h.shade('cloth')
    h.map('f', [
        'CCccccvV',
        'CcccccvV',
        'Cc....vV',
        'cS....Sv',
        'cv....vV',
        'cv....vV',
        'ccW..Wvv',
        '.cvWWvv.',
    ])
    h.map('r', [
        'CCCccccc',
        'Cccccccv',
        'ccccvvvc',
        'cccvvsSc',
        'ccvvvTsc',
        'ccvvvvvc',
        'cvvccccv',
        '.cvvvvv.',
    ])
    h.copy('r', 'l', flip=True)
    h.map('b', [
        'CCccccvV',
        'CcccccvV',
        'ccvSsvcV',
        'cvvsTvcv',
        'cvvTsvcv',
        'ccvvvvcv',
        'ccvvvvcv',
        'cVVVVVVV',
    ])
    h.map('t', [
        'CCccccvv',
        'CccSsccv',
        'CcSsTscv',
        'CcsTTscv',
        'ccsTTscv',
        'ccvssvcv',
        'ccvvvvvv',
        'cvvvvvvV',
    ])
    h.outline('cloth', faces='rflb', borders='b')

    # Robe: the lantern in its clasp, the bone belt, folds below. The back carries one long flame.
    b = s.body
    b.shade('cloth')
    b.checker('cloth', 3)
    b.map('f', [
        'CcvWWvcV',
        'ccvWwvcV',
        'cvvSsvvc',
        'cvSsTsvc',
        'cvsTTsvc',
        'cvvssvvc',
        'WWWWWWWW',
        'wNwNwNwN',
        'ccvvvvcc',
        'cvvccvvc',
        'cvccccvc',
        'vvcvvcvv',
    ])
    b.map('b', [
        'CcvccvcV',
        'ccvccvcV',
        'cvvSsvvc',
        'cvvsTvvc',
        'cvvTsvvc',
        'cvvsTvvc',
        'WWWWWWWW',
        'wNwNwNwN',
        'ccvvvvcc',
        'cvvTsvvc',
        'cvccccvc',
        'vvcvvcvv',
    ])
    b.map('r', ['Ccvv', 'ccvv', 'cvvv', 'cvvV', 'cvvV', 'cvvv', 'WWWW', 'wNwN', 'ccvv', 'cvvc', 'cvcc', 'vvcv'])
    b.copy('r', 'l', flip=True)
    b.notch('f', 'b', [1, 0, 2, 0, 0, 2, 0, 1])
    b.notch('b', 'b', [0, 2, 0, 1, 1, 0, 2, 0])
    b.map('t', ['CCccccvv', 'CccccccV', 'ccvvvvcv', 'vvvvVVVV'])

    # Wide sleeves to a lit cuff bound in bone. The hand is left bare.
    a = s.arm
    sleeve = ['CCcc', 'Cccv', 'ccvv', 'cvvv', 'cvvv', 'ccvv', 'cvvv', 'cvvV', 'sTTs', 'WWWW', 'wNwN', '....']
    a.map('r', sleeve)
    a.map('f', sleeve)
    a.map('b', sleeve)
    a.map('l', ['cccc', 'cvvc', 'vvvv', 'vVVv', 'vVVv', 'vvvv', 'vVVv', 'vVVV', 'TssT', 'wwww', 'NNNN', '....'])
    a.map('t', ['CCcc', 'Cccv', 'ccvv', 'cvvv'])

    # The skirt of the robe under the belt, then wrapped legs with a lit band at the knee and a bone anklet.
    w = s.waist
    w.shade('cloth', rows=(7, 12), faces='rflb')
    w.map('f', ['WWWWWWWW', 'ccvvvvcc', 'cvvSsvvc', 'cvccccvc', 'vvcvvcvv'], y=7)
    w.map('b', ['WWWWWWWW', 'ccvvvvcc', 'cvvccvvc', 'cvccccvc', 'vvcvvcvv'], y=7)
    w.map('r', ['WWWW', 'ccvv', 'cvvc', 'cvcc', 'vvcv'], y=7)
    w.copy('r', 'l', flip=True)
    w.notch('f', 'b', [0, 1, 0, 2, 2, 0, 1, 0])
    g = s.leg
    wrap = ['Cccv', 'ccvv', 'cvvv', 'cvvV', 'ccvv', 'cvvv', 'sTTs', 'ccvv', 'cvvv', 'cvvV', 'WWWW', 'wNwN']
    g.map('f', wrap)
    g.map('r', wrap)
    g.map('b', ['Cccv', 'ccvv', 'cvvv', 'cvvV', 'ccvv', 'cvvv', 'TssT', 'ccvv', 'cvvv', 'cvvV', 'WWWW', 'wNwN'])
    g.map('l', ['cccv', 'cvvv', 'vvvV', 'vVVV', 'cvvv', 'vvvV', 'TssT', 'cvvv', 'vvvV', 'vVVV', 'wwww', 'NNNN'])

    # Soft shoes with a lit band over the instep.
    f = s.foot
    f.map('f', ['Cccv', 'ccvv', 'sTTs', 'cvvv', 'vvvV', 'VVVV'], y=6)
    f.map('r', ['Cccv', 'ccvv', 'sTTs', 'cvvv', 'vvvV', 'VVVV'], y=6)
    f.map('l', ['cccv', 'cvvv', 'TssT', 'vvvV', 'vVVV', 'VVVV'], y=6)
    f.map('b', ['Cccv', 'ccvv', 'TssT', 'cvvv', 'vvvV', 'VVVV'], y=6)
    f.shade('cloth', faces='u')


@armor('warpstride')
def warpstride(s):
    """Teal shell in close plates over a dark underlayer, cut light for running. The face is a narrow tee with an eye lit either side
    of it. Ribs cross the chest over a lit sternum, the spine is one lit line, and the arms and legs are bare between dark straps."""
    # E teal shell, U the dark under it, P the warp light
    s.ramp('teal', ['7CE8D0', '34B8A4', '1C7C78', '0E4450'], 'EetT')
    s.ramp('under', ['4A3A6A', '2E2244', '160E26'], 'UuX')
    s.ramp('warp', ['FFC8FF', 'F060F0', 'A020B0'], 'PpM')

    # Cap: a dark brow band, a tee opening, a lit eye either side, a lit crest over the crown.
    h = s.head
    h.shade('teal')
    h.map('f', [
        'EEeeeetT',
        'EeeeeetT',
        'eXXXXXXt',
        'eXP..PXt',
        'etX..Xtt',
        'eet..ttT',
        '.et..tT.',
        '..etTT..',
    ])
    h.map('r', [
        'EEEeeeee',
        'Eeeeeeet',
        'eeetXXXe',
        'eettXpPe',
        'etttXMXe',
        'eetttttT',
        '.ettttT.',
        '..eTTT..',
    ])
    h.copy('r', 'l', flip=True)
    h.map('b', [
        'EEeppetT',
        'EeepMetT',
        'eetpMteT',
        'ettMptet',
        'ettttteT',
        'eetttteT',
        '.ettttT.',
        '..eTTT..',
    ])
    h.map('t', [
        'EEeeeett',
        'EeePpett',
        'EepPMpet',
        'EepMMpet',
        'eepMMpet',
        'eeeppett',
        'eettttTT',
        'ettttTTT',
    ])
    h.outline('teal', faces='rflb', borders='b')

    # Chest: ribs over a lit sternum, a dark belt, a short plated skirt. The back is the spine.
    b = s.body
    b.shade('teal')
    b.map('f', [
        'EeXeeXeT',
        'eeXttXeT',
        'etXPpXtt',
        'eXXpMXXt',
        'etXMpXtT',
        'eetXXttT',
        'UUUUUUUU',
        'uXuXuXuX',
        'eetttteT',
        'etXttXtT',
        'ettXXttT',
        'tTtTtTtT',
    ])
    b.map('b', [
        'EeeppeeT',
        'eetpMteT',
        'ettMpttT',
        'etXpMXtT',
        'ettMpttT',
        'eetpMteT',
        'UUUUUUUU',
        'uXuXuXuX',
        'eetttteT',
        'etXttXtT',
        'ettXXttT',
        'tTtTtTtT',
    ])
    b.map('r', ['EeeT', 'eetT', 'ettT', 'eXtT', 'ettT', 'eetT', 'UUUU', 'uXuX', 'eetT', 'etXT', 'ettT', 'tTtT'])
    b.copy('r', 'l', flip=True)
    b.notch('f', 'b', [2, 0, 1, 0, 0, 1, 0, 2])
    b.notch('b', 'b', [0, 1, 0, 2, 2, 0, 1, 0])
    b.map('t', ['EEeeeetT', 'EeeeeetT', 'eettttTT', 'ttttTTTT'])

    # A shoulder cap with a lit rim, bare arm, two dark straps and a wrist plate.
    a = s.arm
    strap = ['EEee', 'EeeT', 'eetT', 'ettT', 'PMMP', '....', 'UUUU', '....', '....', 'UUUU', 'eetT', 'tTtT']
    a.map('r', strap)
    a.map('f', strap)
    a.map('b', strap)
    a.map('l', ['eeee', 'ettt', 'ttTT', 'tTTT', 'MppM', '....', 'uuuu', '....', '....', 'uuuu', 'ettT', 'TTTT'])
    a.map('t', ['EEee', 'EeeT', 'eetT', 'ettT'])

    # Hip plates under the belt, then plates and straps down the leg with a lit knee.
    w = s.waist
    w.shade('teal', rows=(7, 12), faces='rflb')
    w.map('f', ['UUUUUUUU', 'eetttteT', 'etXttXtT', 'ettXXttT', 'tTtTtTtT'], y=7)
    w.map('b', ['UUUUUUUU', 'eetttteT', 'etXttXtT', 'ettXXttT', 'tTtTtTtT'], y=7)
    w.map('r', ['UUUU', 'eetT', 'etXT', 'ettT', 'tTtT'], y=7)
    w.copy('r', 'l', flip=True)
    w.notch('f', 'b', [1, 0, 2, 0, 0, 2, 0, 1])
    g = s.leg
    greave = ['EeeT', 'eetT', 'UUUU', 'eetT', 'ettT', 'PMMP', 'EeeT', 'eetT', 'UUUU', 'eetT', 'ettT', 'tTtT']
    g.map('f', greave)
    g.map('r', greave)
    g.map('b', greave)
    g.map('l', ['eeeT', 'ettT', 'uuuu', 'ettT', 'tTTT', 'MppM', 'eeeT', 'ettT', 'uuuu', 'ettT', 'tTTT', 'TTTT'])

    # Light boots: a lit band over the instep and a dark sole.
    f = s.foot
    f.map('f', ['EeeT', 'eetT', 'PMMP', 'ettT', 'tTTT', 'XXXX'], y=6)
    f.map('r', ['EeeT', 'eetT', 'PMMP', 'ettT', 'tTTT', 'XXXX'], y=6)
    f.map('l', ['eeeT', 'ettT', 'MppM', 'tTTT', 'TTTT', 'XXXX'], y=6)
    f.map('b', ['EeeT', 'eetT', 'PMMP', 'ettT', 'tTTT', 'XXXX'], y=6)
    f.shade('teal', faces='u')
