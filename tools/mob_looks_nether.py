"""The marked mobs of the Nether and the Stoker."""

from mob_looks import *  # noqa: F403


@humanoid('ash_marshal')
def ash_marshal(s):
    """A wither skeleton in a marshal's burnt black coat with an ash-white sash, brass buttons and a peaked cap."""
    s.ramp('coat', ['4A4A52', '33333A', '222228', '141418'], 'CcKk')
    s.ramp('ash', ['F2F0EA', 'CFCBC2', '9A968E'], 'Aab')
    s.ramp('brass', ['E8C65A', 'B89030', '7A5E1C'], 'Pps')
    s.dot('R', 'FF5A2A')
    s.cover('coat')
    s.body.shade('ash', faces='rflb', rows=(0, 3))
    for i in range(5):
        s.body.dots('f', 'A' if i % 2 else 'a', (2 + i // 2 if False else 5 - i // 2, 3 + i), (4 - i // 2, 3 + i))
    s.body.line('f', 0, 0, 7, 8, 'A').line('f', 0, 1, 7, 9, 'a')
    s.body.dots('f', 'P', (5, 3), (5, 5), (5, 7))
    s.arm.rect('f', 0, 0, 4, 3, 'P').rect('r', 0, 0, 4, 3, 'p').rect('l', 0, 0, 4, 3, 'p').rect('b', 0, 0, 4, 3, 'p')
    s.arm.trim('a', 'b', rows=(9, 12))
    s.waist.rect('f', 0, 0, 8, 2, 'a')
    s.foot.trim('a', 't', rows=(7, 12))
    s.head.shade('coat')
    s.head.rect('f', 1, 3, 3, 4, 'R').rect('f', 5, 3, 7, 4, 'R')
    s.head.dots('f', 'k', (3, 5), (4, 5), (3, 6), (4, 6))
    k = s.kit
    k.at(0, 4.2, 0, 9.4, 3, 9.4, '222228')
    k.at(0, 3.0, 0.4, 9.6, 1.2, 9.6, '141418')
    k.at(0, 5.8, 0.3, 10.4, 0.8, 10.6, '33333A')
    k.at(0, 4.4, 4.9, 3, 1.8, 0.5, 'E8C65A')
    k.at(0, 6.4, -3.6, 1.6, 4.2, 1.6, 'CFCBC2', rot=('x', -25))
    k.at(0, 8.6, -5.6, 1.2, 3, 1.2, 'F2F0EA', rot=('x', -45))


@humanoid('soul_archer')
def soul_archer(s):
    """A skeleton in a tattered soul-blue cloak: bone showing through, blue fire in the eye sockets, a hood with a flame tip."""
    s.ramp('cloak', ['4C7BA8', '35597F', '23405E', '142739'], 'CcKk')
    s.ramp('bone', ['D5EAF2', 'A7C6D4', '6F91A6'], 'Bbn')
    s.dot('F', '7FF0FF')
    s.dot('W', 'FFFFFF')
    s.cover('cloak')
    s.head.shade('bone')
    s.head.rect('f', 1, 2, 3, 4, 'k').rect('f', 5, 2, 7, 4, 'k').dots('f', 'F', (2, 3), (6, 3))
    s.head.rect('f', 3, 5, 5, 7, 'n').rect('f', 2, 6, 6, 7, 'b')
    for part in (s.arm,):
        part.shade('bone', rows=(7, 12))
    for part in (s.body, s.waist, s.arm):
        part.tile(['_c__', '____', '__K_', '____'], 0, part.h, 'rflb')
    s.body.notch('f', 'b', [3, 0, 2, 0, 0, 2, 0, 3])
    s.body.map('f', ['_F____F_', '_F_FF_F_', '__F__F__'], 0, 0)
    s.waist.notch('f', 'b', [2, 0, 3, 0, 1, 0, 2, 1])
    s.leg.shade('bone', rows=(3, 12))
    s.foot.shade('bone', rows=(5, 12))
    k = s.kit
    k.at(0, 4.0, -0.6, 9.6, 5, 9.8, '23405E')
    k.at(0, 6.8, -1, 9.6, 1.6, 9.2, '35597F')
    k.at(0, 8.2, -2.4, 6, 2.6, 5.6, '23405E')
    k.cone(0, 9.2, 14, -4, 2.6, 0.4, '7FF0FF', steps=4, glow=True)
    k.at(0, 2.4, 4.8, 6.4, 3.2, 0.8, '142739')
    k.at(0, 3, 4.9, 4.4, 1.4, 0.4, 'A7C6D4')


@humanoid('enforcer')
def enforcer(s):
    """A bastion brute in blackstone plate trimmed in gold, with a gold-horned helm."""
    s.ramp('plate', ['62606A', '46444E', '2E2D36', '1A1920'], 'PpQq')
    s.ramp('gold', ['FFE680', 'E6B830', 'A87C1A', '6A4C10'], 'GgHh')
    s.ramp('skin', ['E3A184', 'C27E64', '8F5744'], 'Sks')
    s.dot('R', 'C8321E')
    s.cover('plate')
    s.head.shade('skin')
    s.head.rect('f', 0, 0, 8, 2, 'q').rect('f', 1, 3, 2, 4, 'R').rect('f', 6, 3, 7, 4, 'R')
    s.head.rect('f', 2, 5, 3, 7, 'G').rect('f', 5, 5, 6, 7, 'G')
    s.head.rect('f', 3, 6, 5, 7, 's')
    s.body.trim('G', 't', ['f', 'b'], width=2)
    s.body.rect('f', 3, 2, 5, 11, 'g').rect('f', 3, 2, 5, 3, 'G')
    s.body.map('f', ['_G____G_', '_g____g_', '__gGGg__'], 0, 5)
    s.arm.rect('f', 0, 0, 4, 4, 'g').rect('r', 0, 0, 4, 4, 'h').rect('l', 0, 0, 4, 4, 'h').rect('b', 0, 0, 4, 4, 'h')
    s.arm.trim('G', 'b', rows=(0, 4))
    s.waist.rect('f', 0, 0, 8, 2, 'g')
    s.leg.rect('f', 0, 4, 4, 7, 'G').rect('f', 1, 5, 3, 6, 'g').rect('r', 0, 4, 4, 7, 'h').rect('l', 0, 4, 4, 7, 'h')
    s.waist.map('f', ['__GG__GG', '__gg__gg'], 0, 4)
    s.foot.rect('f', 0, 9, 4, 12, 'g').rect('r', 0, 9, 4, 12, 'h').rect('l', 0, 9, 4, 12, 'h').rect('b', 0, 9, 4, 12, 'h')
    k = s.kit
    k.at(0, 3.2, 0, 9.6, 3.6, 9.6, '46444E')
    k.at(0, 5.4, 0, 10, 1, 10, 'A87C1A')
    k.at(0, 3.0, 4.9, 6, 1.2, 0.5, 'E6B830')
    k.mirrored(3.6, 5, 0, 5.2, 8, 1.6, 'E6B830', rot=('z', -22))
    k.mirrored(6.0, 7.6, 0.2, 7.2, 10.4, 1.4, 'FFE680', rot=('z', -38))
    k.at(0, 5.6, -2.6, 1.8, 2.4, 4.6, '2E2D36')


@shell('slag_heart', 'slime2')
def slag_heart(k):
    """A magma cube with its heart showing: dark slag plates and a hot red-orange lump through a gap in the crust."""
    k.at(0, 17.2, 0, 17, 2.4, 17, '2A2024')
    k.at(0, 10, 9.1, 12, 10, 2.2, '33282C')
    k.at(0, 10, -9.1, 12, 10, 2.2, '33282C')
    k.at(9.1, 10, 0, 2.2, 10, 12, '33282C')
    k.at(-9.1, 10, 0, 2.2, 10, 12, '33282C')
    k.at(0, 19.8, 0, 9, 4, 9, 'FF5A1E', glow=True)
    k.at(0, 22.4, 0, 6, 2.4, 6, 'FF9A30', glow=True)
    k.at(0, 24.2, 0, 3, 1.4, 3, 'FFD060', glow=True)
    for x, z in ((-6.5, -6.5), (6.5, 6.5), (-6.5, 6.5), (6.5, -6.5)):
        k.spike(x, 18.4, z, 5, 3, '2A2024')
    k.at(0, 9, 9.3, 1.4, 9, 0.6, 'FF7A24', glow=True)


@shell('razorback', 'hoglin')
def razorback(k):
    """A hoglin with a spine of blades: a ridge of upright black-iron razors from the neck to the rump and tusks swept long."""
    for i, z in enumerate((-7, -4, -1, 2, 5, 8)):
        h = 9 - abs(i - 2.5) * 1.2
        k.at(0, 22 + h / 2, z, 1.1, h, 2.2, '2E2D36', rot=('x', 14))
        k.at(0, 22 + h / 2 + 0.3, z, 0.5, h - 1, 2.4, 'C9CED6', rot=('x', 14))
    k.at(0, 21.6, 0, 3, 1, 19, '1A1920')
    k.mirrored(3.6, 13, 14.5, 4.8, 21, 15.5, 'E8E0C8', rot=('x', -20))
    k.mirrored(3.6, 17, 17, 4.8, 22, 18, 'F4EEDC', rot=('x', -35))
    k.mirrored(6.4, 20, 11, 7.2, 24, 12, 'C9CED6', rot=('z', -20))
    k.at(0, 17, -9.4, 9, 2.4, 1.6, '7A2418')


@shell('pyre_ghast', 'ghast', lift=16, zoom=2)
def pyre_ghast(k):
    """A ghast crowned with fire: five black spikes holding up flames, an ember belt round the middle. Drawn at half size."""
    k.at(0, 33, 0, 4, 2, 4, '1A1920')
    for i in range(5):
        a = i * 72 + 18
        x, z = 11 * math.cos(math.radians(a)), 11 * math.sin(math.radians(a))
        k.spike(x, 32, z, 8, 3, '1A1920')
        k.spike(x, 39, z, 5, 3.6, 'FF7A24', glow=True)
    k.at(0, 36, 0, 5, 5, 5, 'FFB040', glow=True)
    k.ring(18, 17.6, 2.2, 2.4, 'FF5A1E', segs=10, glow=True)
    for x, z in ((-12, -17), (12, -17), (0, -17.4)):
        k.at(x, 12, z, 3.4, 8, 1.2, '2E2D36')
        k.at(x, 8.4, z, 1.6, 1.6, 1.4, 'FF7A24', glow=True)


@shell('warp_stalker', 'enderman', lift=16)
def warp_stalker(k):
    """An enderman grown over with warped fungus: teal caps on the shoulders, wart blobs down the back, cyan crystal on the neck."""
    for sx in (-1, 1):
        k.at(sx * 7.5, 25, 0, 6, 2, 6, '1F9E8E')
        k.at(sx * 7.5, 27, 0, 4.4, 2.2, 4.4, '2BC4AE')
        k.at(sx * 7.5, 23.6, 0, 1.4, 2.4, 1.4, '147A74')
        k.at(sx * 7.5, 28.4, 0, 1.6, 1.2, 1.6, 'FF5A5A', glow=True)
    k.at(0, 24, -3, 9, 9, 1.6, '147A74')
    for x, y in ((-2.5, 27), (2.4, 24), (-1, 20.5), (3, 19), (-3, 22)):
        k.at(x, y, -4.2, 2.4, 2.4, 2, '2BC4AE')
    k.spike(0, 34, -1, 9, 3, '55F0E0', glow=True)
    k.spike(-2.4, 34, -0.6, 6, 2.2, '55F0E0', glow=True)
    k.spike(2.4, 34, -0.6, 6.6, 2.2, '55F0E0', glow=True)
    k.at(0, 14, 2.4, 8, 1.4, 1.2, '147A74')


@shell('kiln_blaze', 'blaze', lift=16)
def kiln_blaze(k):
    """A blaze in a firebrick collar, with a stubby chimney on its crown and a glowing mouth in the brick."""
    k.ring(22, 7.8, 4, 2.4, 'B4553A', segs=8)
    k.ring(22.4, 7.8, 1, 2.8, '7A3624', segs=8)
    k.ring(25.4, 6.4, 2, 2, '8E402A', segs=8)
    k.at(0, 28.4, 0, 6, 2.6, 6, 'B4553A')
    k.at(0, 31.6, 0, 4.4, 4, 4.4, '8E402A')
    k.at(0, 34, 0, 5.6, 1.2, 5.6, '3A2A26')
    k.at(0, 36, 0, 2.4, 2.4, 2.4, '6B6B70')
    k.at(1.4, 39, 0.4, 3, 2.6, 3, '9C9CA0')
    k.at(0, 22, 7.2, 3.4, 2.6, 1, 'FF9A30', glow=True)


@shell('stoker', 'blaze', lift=16)
def stoker(k):
    """The Stoker: a blaze built into a furnace. A riveted iron grate on its front with a white-hot core, two stacks on the back, an iron pauldron on each side."""
    k.at(0, 14, 5.4, 10, 12, 2.2, '3A3A44')
    k.at(0, 14, 6.6, 7.4, 8, 0.8, 'FFB040', glow=True)
    for x in (-2.4, -0.8, 0.8, 2.4):
        k.at(x, 14, 7.2, 0.7, 8.6, 0.6, '1A1920')
    k.at(0, 14, 7.3, 7.8, 0.7, 0.6, '1A1920')
    for x in (-4.4, 4.4):
        for y in (9, 19):
            k.at(x, y, 6.6, 1, 1, 0.6, '9C9CA0')
    for x in (-3.2, 3.2):
        k.at(x, 28, -5.4, 3.6, 14, 3.6, '4A4A54')
        k.at(x, 35.6, -5.4, 4.6, 1.6, 4.6, '2A2A32')
        k.at(x, 37.4, -5.4, 2.4, 2.4, 2.4, '8A8A90')
    for sx in (-1, 1):
        k.at(sx * 8.4, 22, 0, 4, 5, 8, '4A4A54')
        k.at(sx * 8.4, 24.8, 0, 4.6, 1, 8.6, '2A2A32')
        k.spike(sx * 9, 24.8, 0, 4, 2.4, '2A2A32', axis='y')
    k.ring(20.6, 6.4, 1.2, 1.6, 'FF7A24', segs=8, glow=True)
