"""What a rebuild leaves behind. Ashcast is the grey cast lifted off the floor, cracked, with a smoulder in every crack. Emberbuilt is a
rebuild that finished: clean white plate with copper coils and a pair of wings of ember on the back."""

from armor import *  # noqa: F403


@armor('ashcast')
def ashcast(s):
    """A death mask for a whole body: ash plate that kept the shape it was pressed in and then broke. The wearer's right side is still
    whole, the left has fallen away to burnt cloth, a hole at the breastbone shows the light behind it and every crack still smoulders."""
    # C cast, X char, T burnt cloth, H e R the smoulder (lightest tone first in every ramp)
    s.ramp('cast', ['EDE6D8', 'C0B8A9', '8B847B', '4F4A46'], 'CcdD')
    s.ramp('char', ['5A524E', '332E2C', '1B1817'], 'XxZ')
    s.ramp('cloth', ['8E5F4A', '5A3A30', '30201D'], 'TtU')
    s.ramp('ember', ['FFE59A', 'FF9A3C', 'C8430F'], 'HeR')

    # Helm: a long death mask split down the middle, two hollow sockets lit from deep inside, a crack that smoulders and a chipped crown.
    h = s.head
    h.shade('cast')
    h.map('f', [
        'CCCcecdd',
        'CCcXeddd',
        'ccdXedDd',
        'cXXceXXd',
        'cXHceXHd',
        'cccceddd',
        'cdXXXXdD',
        'dcdXRdD.',
    ])
    h.map('r', [
        'CCCccccc',
        'Cccccccd',
        'ccccXecd',
        'ccXXcXec',
        'ccXHcdXd',
        'cccdcced',
        'cdddXXdd',
        'dcddXedD',
    ])
    h.map('l', [
        'cccdddd.',
        'ccddddD.',
        'cdddXeDD',
        'dTTtddDD',
        'dtUtdddD',
        'dddddDDD',
        'ddddDDDD',
        'ddDDDDD.',
    ])
    h.map('b', [
        'CCcccddd',
        'CcccXedD',
        'cccXedcD',
        'ccdXXcdd',
        'cccdeXdd',
        'ccdXedDD',
        'cdddXdDD',
        'dddddDDD',
    ])
    h.map('t', [
        'CCCcccdd',
        'CcccXedd',
        'CccXedcd',
        'cccXcdcd',
        'ccdXedcd',
        'ccdcXddd',
        'cdddddDD',
        'dddddDDD',
    ])
    h.outline('cast', faces='rflb', borders='b')

    # Cuirass: whole plate on the right, burnt cloth on the left under a torn edge, a hole at the breastbone with light behind it.
    b = s.body
    b.shade('cast')
    b.streak('cast', (0,), period=7)
    b.map('f', [
        'CCCCcTTt',
        'CcccdTtT',
        'ccXXdtTt',
        'cXHeXttT',
        'cXeRXtTt',
        'ccXXdtTT',
        'cddddTtT',
        'XXXXXXXX',
        'xxxxxxxx',
        'ctTtTtUt',
        'dtTtUtUU',
        'tTUtUUtU',
    ])
    b.map('b', [
        'CCCCcccd',
        'CcceccdD',
        'cceeccdD',
        'ccdeccdD',
        'ccdeeccd',
        'cccdeccd',
        'cdddReDd',
        'XXXXXXXX',
        'xxxxxxxx',
        'ctTtTtUt',
        'dtUtUtUU',
        'tUtUUtUU',
    ])
    b.notch('f', 'b', [0, 2, 1, 0, 2, 0, 3, 1])
    b.notch('b', 'b', [1, 0, 2, 3, 0, 2, 0, 1])
    b.map('r', ['CCcc', 'Cccd', 'ccXe', 'cdXd', 'cddd', 'cccd', 'cddd', 'XXXX', 'xxxx', 'ctTt', 'dtTt', 'tUtU'])
    b.map('l', ['tTtT', 'TtTt', 'tTtT', 'ttUt', 'tUtU', 'UtUt', 'tUUt', 'XXXX', 'xxxx', 'tTtT', 'tUtU', 'UtUU'])
    b.map('t', ['CCCcTtTt', 'CcccTtTt', 'cccdTttt', 'cddxxxxx'])
    b.outline('cast', faces='fb', borders='b', rows=(11, 12))

    # Arm: a cracked pauldron, a torn sleeve over a bare forearm, a char wrist wrap with one live coal.
    a = s.arm
    a.map('r', ['CCCc', 'Cccd', 'cXed', 'cddD', 'TtTt', 'Tt.T', '....', '....', '....', '....', 'XxXx', 'ZeZZ'])
    a.map('f', ['CCCc', 'Cccd', 'cdXe', 'cddD', 'tTtT', 'tT.t', '....', '....', '....', '....', 'XxxX', 'ZZeZ'])
    a.map('l', ['cccd', 'ccdd', 'cdXd', 'dddD', 'tTtT', 'tU.t', '....', '....', '....', '....', 'xxxx', 'ZZZZ'])
    a.map('b', ['CCCc', 'CcXd', 'cced', 'cddD', 'TtTt', 'Tt.T', '....', '....', '....', '....', 'XxXx', 'ZZZZ'])
    a.map('t', ['CCCc', 'Cccd', 'ccdd', 'cddD'])
    a.outline('cast', faces='rflb', borders='b', rows=(0, 4))

    # Leggings: a char and cloth skirt that hangs ragged, plate on the thigh, bare knee, a greave that glows at its lip.
    w = s.waist
    w.shade('cast', rows=(7, 12), faces='rflb')
    w.map('f', ['XXXXXXXX', 'xxxcdxxx', 'ccdtTtTt', 'dtTtUtUU', 'tTUtUUtU'], y=7)
    w.map('b', ['XXXXXXXX', 'xxxxxxxx', 'tTtTcctT', 'tUtUtUUt', 'UtUUtUUU'], y=7)
    w.map('r', ['XXXX', 'xxxx', 'ctTt', 'dtUt', 'tUtU'], y=7)
    w.map('l', ['XXXX', 'xxxx', 'tTtT', 'tUtU', 'UtUU'], y=7)
    w.notch('f', 'b', [2, 0, 1, 2, 0, 3, 1, 0])
    w.notch('b', 'b', [0, 2, 1, 0, 3, 0, 2, 1])
    g = s.leg
    g.map('f', ['CCCc', 'Ccdd', 'cXed', 'cddD', 'dddD', '....', '....', 'XeeX', 'Cccd', 'cXed', 'cddD', 'ZZZZ'])
    g.map('r', ['CCcc', 'Cccd', 'ccXe', 'cddD', 'dddD', '....', '....', 'XeeX', 'Cccd', 'ccdd', 'cddD', 'ZZZZ'])
    g.map('l', ['cccd', 'ccdd', 'cdXd', 'dddD', 'dDDD', '....', '....', 'xxxx', 'cddd', 'dddD', 'dDDD', 'ZZZZ'])
    g.map('b', ['CCcc', 'CcXd', 'cedD', 'cddD', 'dddD', '....', '....', 'XxxX', 'Cccd', 'cdXd', 'cddD', 'ZZZZ'])
    g.map('t', ['CCCc', 'Cccd', 'ccdd', 'cddD'])
    g.outline('cast', faces='rflb', borders='b', rows=(0, 5))

    # Boots: char cuff, a plate toe cap, a coal in the seam.
    f = s.foot
    f.map('f', ['XXXX', 'xxxx', 'Cccd', 'cdDd', 'XeeX', 'ZZZZ'], y=6)
    f.map('r', ['XXXX', 'xxxx', 'Cccd', 'cddd', 'XeeX', 'ZZZZ'], y=6)
    f.map('l', ['xxxx', 'xxxx', 'cddd', 'dDDd', 'xxxx', 'ZZZZ'], y=6)
    f.map('b', ['XXXX', 'xxxx', 'Cccd', 'cddD', 'XxxX', 'ZZZZ'], y=6)
    f.shade('char', faces='u')


@armor('emberbuilt')
def emberbuilt(s):
    """A rebuild that finished: lacquered white plate, a copper coil wound round every limb and a ring of lit coil over the heart, a swept
    collar and a tabard that ends in tongues of smoke. Wings the colour of the last of the fire."""
    # W plate, G copper, X char, S smoke, H e R ember
    s.ramp('plate', ['FFFFFF', 'EBE4D8', 'BDB3AC', '7E7289'], 'WwvV')
    s.ramp('copper', ['FFC77E', 'E58C48', 'A8512B', '5E2A1F'], 'GgoO')
    s.ramp('char', ['5A4C54', '362C34', '1C161C'], 'XxZ')
    s.ramp('smoke', ['C9C1BC', '918A8C', '5E575E'], 'SsU')
    s.ramp('ember', ['FFEBA8', 'FF9A3C', 'E2521A'], 'HeR')

    # Helm: smooth white with a copper crest, a V of dark glass and two lit eyes, a coil collar under the chin.
    h = s.head
    h.shade('plate')
    h.streak('plate', (0,), period=7)
    h.map('f', [
        'WWWGgWvv',
        'WwWGgwvV',
        'wXXXXXXv',
        'wHeXXeHv',
        'wvXXXXvv',
        'wvvXXvvV',
        'wvvvvvvV',
        'oGgGgGgo',
    ])
    h.map('r', [
        'WWWGgwww',
        'WwWGgwwv',
        'wwXXXXXX',
        'wwXHeXeH',
        'wwvXXXvv',
        'wwvvXvvv',
        'wvvvvvvV',
        'oGgGgGgo',
    ])
    h.copy('r', 'l', flip=True)
    h.map('b', [
        'WWWGgWvv',
        'WwWGgwvV',
        'wwwogwvv',
        'wwwogwvv',
        'wwvoOvvv',
        'wvvoOvvV',
        'wvvvvvvV',
        'oGgGgGgo',
    ])
    h.map('t', [
        'WWWGgWww',
        'WwwGgwwv',
        'WwwGgwwv',
        'wwwGgwwv',
        'wwwogwvv',
        'wvvogvvv',
        'vvvoOvvV',
        'vvvOOvVV',
    ])
    h.outline('plate', faces='rflb', borders='b')

    # Cuirass: a swept copper collar, a ring of lit coil over the heart, a belt coil and a tabard that ends in tongues of smoke.
    b = s.body
    b.shade('plate')
    b.streak('plate', (0,), period=6)
    b.map('f', [
        'GGgWWgGG',
        'oGGgggGo',
        'wvGGGGvw',
        'wGeHHeGw',
        'wGeHHeGw',
        'wvoGGovw',
        'wwvvvvww',
        'GoGoGoGo',
        'SSssssSS',
        'SssssssS',
        'sssUUsss',
        'sUUUUUUs',
    ])
    b.map('b', [
        'GGgWWgGG',
        'oGGgggGo',
        'wwwoOwww',
        'wwvoOvww',
        'wwvoOvwv',
        'wwvoOvwv',
        'wvvooovv',
        'GoGoGoGo',
        'SSssssSS',
        'SssssssS',
        'sssUUsss',
        'sUUUUUUs',
    ])
    b.notch('f', 'b', [1, 3, 1, 3, 3, 1, 3, 1])
    b.notch('b', 'b', [2, 1, 3, 1, 1, 3, 1, 2])
    b.map('r', ['GGgW', 'oGGg', 'wwwv', 'GgGg', 'wvvv', 'GgGg', 'wvvv', 'GoGo', 'SSss', 'SsSs', 'sUsU', 'UUUU'])
    b.copy('r', 'l', flip=True)
    b.map('t', ['GGGGGGGG', 'GgWWWWgG', 'wwwwwwww', 'oooooooo'])
    b.outline('plate', faces='fb', borders='b', rows=(11, 12))

    # Arm: a copper cap on the shoulder, bare forearm wound with two turns of coil, a char glove.
    a = s.arm
    a.map('r', ['GGGg', 'GgWw', 'wwvv', 'wvvV', '....', '....', '....', '....', 'GgGg', 'oOoO', 'XXXX', 'xZZx'])
    a.map('f', ['GGGg', 'GgWw', 'wwvv', 'wvvV', '....', '....', '....', '....', 'gGgG', 'OoOo', 'XXXX', 'xZZx'])
    a.map('l', ['gGgg', 'gwvv', 'wvvV', 'vVVV', '....', '....', '....', '....', 'ogog', 'OOOO', 'xxxx', 'ZZZZ'])
    a.map('b', ['GGGg', 'GgWw', 'wwvv', 'wvvV', '....', '....', '....', '....', 'GgGg', 'oOoO', 'XXXX', 'xZZx'])
    a.map('t', ['GGGG', 'GWWg', 'wwvv', 'vvVV'])

    # Leggings: a coiled belt, plate thighs with a lit coil turn, copper knee caps, white shins that taper to a point at the heel.
    w = s.waist
    w.shade('plate', rows=(7, 12), faces='rflb')
    w.map('f', ['GoGoGoGo', 'GgGgGgGg', 'wwWwwWww', 'wvvvvvvw', 'vvVvvVvv'], y=7)
    w.map('b', ['GoGoGoGo', 'GgGgGgGg', 'wwwwwwww', 'wvvvvvvw', 'vvVvvVvv'], y=7)
    w.map('r', ['GoGo', 'GgGg', 'wwWw', 'wvvw', 'vvVv'], y=7)
    w.copy('r', 'l', flip=True)
    w.notch('f', 'b', [0, 2, 1, 0, 0, 1, 2, 0])
    g = s.leg
    g.shade('plate')
    g.streak('plate', (0,), period=6)
    g.map('f', ['WWWw', 'wwwv', 'wwwv', 'wvvV', 'wwvv', 'GGGG', 'gHHg', 'oooo', 'WWww', 'wwvv', 'wvvv', 'vVVV'])
    g.map('r', ['WWww', 'wwwv', 'wwwv', 'wvvV', 'wwvv', 'GGGg', 'gHHg', 'oooo', 'WWww', 'wwvv', 'wvvv', 'vVVV'])
    g.map('l', ['wwww', 'wvvv', 'wvvV', 'vvVV', 'vvvv', 'gggo', 'oeeo', 'OOOO', 'wvvv', 'vvvV', 'vVVV', 'VVVV'])
    g.map('b', ['WWWw', 'wwwv', 'wwwv', 'wvvV', 'wwvv', 'GGGG', 'gooG', 'oooo', 'WWww', 'wwvv', 'wvvv', 'vVVV'])
    g.map('t', ['WWWW', 'WwwW', 'wwww', 'vvvv'])

    # Boots: copper cuff, white toe and a dark sole with an ember line.
    f = s.foot
    f.map('f', ['GGGG', 'oooo', 'WWww', 'wvvv', 'XeeX', 'ZZZZ'], y=6)
    f.map('r', ['GGGg', 'oooo', 'WWww', 'wvvv', 'XeeX', 'ZZZZ'], y=6)
    f.map('l', ['gggg', 'oooo', 'wvvv', 'vvvV', 'xxxx', 'ZZZZ'], y=6)
    f.map('b', ['GGGG', 'oooo', 'WWww', 'wvvv', 'XeeX', 'ZZZZ'], y=6)
    f.shade('char', faces='u')

    # Wings of ember: a char root, vanes that catch fire towards the tips, copper ribs, a smoke lining.
    wings(s, 'char', 'wing', 'smoke', 'copper')
    for (x0, y0, x1, y1) in ((1, 1, 8, 8), (1, 5, 7, 11), (1, 9, 5, 13), (1, 13, 3, 15)):
        s.wing.line('b', x0, y0 + 1, x1, y1 + 1, 'R')
        s.wing.line('b', x0, y0, x1, y1, 'e')
        s.wing.dots('b', 'H', (x1 - 1, y1 - 1), (x1 - 4, y1 - 4) if x1 > 5 else (x1, y1))
    s.wing.map('b', ['GGGGgo....'])
    s.wing.map('f', [
        'sssSSoGg..',
        'sSSsssSo..',
        'sSsUsssSo.',
        'sSsUUssSSo',
        'sSsUUUsssS',
        'sSssUUUsSS',
        'sSsUUUUUsS',
        'sSssUUUUUS',
        'sssUUUUUU.',
        'sssUUUUU..',
        'ssUUUUUU..',
        'sUUUUUU...',
        'sUUUUU....',
        'sUUUU.....',
        'sUUU......',
        'sUU.......',
        'sU........',
        '..........',
        '..........',
        '..........',
    ])
