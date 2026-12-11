"""Pattern gear: the copies press any block into the old gear pattern. One plain plated set per material, shaded in its colours."""

from armor import *  # noqa: F403
from pattern_mats import MATS, tones


def _set(name, base):
    @armor(name)
    def paint(s):
        s.ramp('m', tones(base, 4), 'ABCD')
        for part in (s.head, s.body, s.arm, s.foot, s.waist, s.leg):
            part.shade('m')
            part.outline('m')
        s.body.bands('m', (0, 12), step=4)
        s.waist.bands('m', (0, 12), step=4)
        s.head.clear('f', 2, 3, 5, 5)


for _name, _base in MATS.items():
    _set(_name, _base)
