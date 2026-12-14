"""Pattern gear: the copies press any block into the old gear pattern. Each set is the block itself, its own texture laid over every
face of the armour, tiled by sheet position so it runs on across the edges, with an open face on the helm."""

from armor import *  # noqa: F403
from pattern_mats import MATS, STAMP, accent, block

CHARS = 'ABCDE'


def _stamp(s, part, face, name, x0, y0):
    """The set's stamp (see pattern_mats) pressed into one face with its top left at (x0, y0); cells off the face are dropped."""
    from pattern_mats import stamp_cells
    width, height = part.size(face)
    for x, y in stamp_cells(name):
        if 0 <= x + x0 < width and 0 <= y + y0 < height:
            part.put(face, x + x0, y + y0, 'S')


def _set(name):
    tones, grid = block(name)

    @armor(name)
    def paint(s):
        s.ramp('m', tones, CHARS)
        for part in (s.head, s.body, s.arm, s.foot, s.waist, s.leg):
            for face, (ox, oy, w, h) in part.faces.items():
                part.map(face, [''.join(CHARS[grid[(oy + y) % 16][(ox + x) % 16]] for x in range(w)) for y in range(h)])
            part.outline('m')
        # The set's own stamp on the cheek plates, the chest, the thighs and the boots, so no two sets share a look.
        s.dot('S', accent(name))
        for face in 'rl':
            _stamp(s, s.head, face, name, 0, 1)
        _stamp(s, s.body, 'f', name, 0, 2)
        _stamp(s, s.leg, 'f', name, -2, 2)
        _stamp(s, s.foot, 'f', name, -2, 5)
        # An open face under a brow, like a vanilla helmet.
        for y in range(3, 7):
            for x in range(1, 7):
                s.head.put('f', x, y, None)


for _name in MATS:
    _set(_name)
