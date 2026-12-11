"""Pattern gear: the copies press any block into the old gear pattern. Each set is the block itself, its own texture laid over every
face of the armour, tiled by sheet position so it runs on across the edges, with an open face on the helm."""

from armor import *  # noqa: F403
from pattern_mats import MATS, block

CHARS = 'ABCDE'


def _set(name):
    tones, grid = block(name)

    @armor(name)
    def paint(s):
        s.ramp('m', tones, CHARS)
        for part in (s.head, s.body, s.arm, s.foot, s.waist, s.leg):
            for face, (ox, oy, w, h) in part.faces.items():
                part.map(face, [''.join(CHARS[grid[(oy + y) % 16][(ox + x) % 16]] for x in range(w)) for y in range(h)])
            part.outline('m')
        # An open face under a brow, like a vanilla helmet.
        for y in range(3, 7):
            for x in range(1, 7):
                s.head.put('f', x, y, None)


for _name in MATS:
    _set(_name)
