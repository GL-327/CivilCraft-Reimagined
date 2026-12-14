"""The eight miscopied creatures and the Shadow that the Two-Shadow throws."""

from mob_looks import *  # noqa: F403


@humanoid('kept_light')
def kept_light(s):
    """A skeleton in a keeper's brown coat with a lamp where the head should be: brass frame, a glowing glass."""
    s.ramp('coat', ['A9774A', '85582F', '5E3C20', '3A2413'], 'CcKk')
    s.ramp('bone', ['EFE6C8', 'CFC5A3', '9C9276'], 'Bbn')
    s.ramp('brass', ['F2D36B', 'C99A2E', '8A6420'], 'Pps')
    s.dot('G', 'FFF2A8')
    s.dot('g', 'FFC94A')
    for part in (s.body, s.arm, s.waist, s.leg, s.foot):
        part.shade('coat')
    s.arm.shade('bone', rows=(8, 12))
    s.body.trim('P', 't', ['f', 'b'])
    s.body.rect('f', 3, 2, 5, 9, 'p')
    s.body.dots('f', 'P', (3, 4), (4, 6), (3, 8))
    s.foot.shade('bone', rows=(9, 12))
    s.leg.shade('bone', rows=(9, 12))
    s.head.shade('brass')
    s.head.rect('f', 1, 1, 7, 7, 'G').rect('f', 2, 2, 6, 6, 'g').rect('f', 3, 3, 5, 5, 'G')
    s.head.line('f', 4, 0, 4, 7, 'p')
    k = s.kit
    k.box(-4.4, -4, -4.4, 4.4, -2.6, 4.4, 'C99A2E')
    k.box(-3.6, -2.6, -3.6, 3.6, 3, 3.6, 'FFF2A8', glow=True)
    for x in (-3.8, 3.8):
        for z in (-3.8, 3.8):
            k.box(x - 0.5, -2.6, z - 0.5, x + 0.5, 3.4, z + 0.5, '8A6420')
    k.box(-4.2, 3, -4.2, 4.2, 4.2, 4.2, 'C99A2E')
    k.box(-1.5, 4.2, -1.5, 1.5, 5.4, 1.5, '8A6420')
    k.box(-0.5, 5.4, -3, 0.5, 6.4, 3, 'C99A2E')
    k.box(-2, -2.6, -2, 2, 1.5, 2, 'FFC94A', glow=True)


@shell('leveller', 'slime', lift=16)
def leveller(k):
    """A cube of turf: grass on top with a lip, dirt shoulders, a brass survey peg with a flag."""
    k.box(-13, 21, -13, 13, 25, 13, '5FA83C')
    k.box(-12, 25, -12, 12, 26, 12, '78C44A')
    k.box(-13.5, 17, -13.5, 13.5, 21, 13.5, '7A5230')
    k.box(-9, 25, 3, -4, 26.6, 9, '4C8A2E')
    k.box(6, 25, -8, 10, 26.4, -3, '4C8A2E')
    k.box(-0.8, 26, -0.8, 0.8, 38, 0.8, 'D9A441')
    k.box(0.8, 33, -0.4, 7, 38, 0.4, 'E8602C')
    k.box(-1.6, 38, -1.6, 1.6, 40, 1.6, 'F2D36B')
    for x, z in ((-13.8, -4), (13.8, 6)):
        k.box(x - 0.6, 12, z - 3, x + 0.6, 19, z + 3, '5A3B22')
