"""Sea and lava creatures from fishing, and the five hunt quarries."""

from mob_looks import *  # noqa: F403


@shell('brine_crawler', 'silverfish')
def brine_crawler(k):
    """A silverfish in a plated brine shell: segmented pale rings down its back and a fringe of salt crystals."""
    for i, z in enumerate((-5, -2.4, 0.2, 2.8, 5.2)):
        k.at(0, 4.6, z, 7.2 - abs(i - 2) * 0.8, 2.2, 2.4, 'C4D2D8' if i % 2 else 'E6EEF0')
    for x, z in ((-3.4, -3), (3.4, 0), (-3, 4), (3.2, -5)):
        k.spike(x, 5, z, 3.6, 1.6, 'F8FFFF')
    k.at(0, 3, 6.6, 3.6, 2.4, 1.6, '8AA0A8')


@shell('deepmaw', 'guardian')
def deepmaw(k):
    """An elder guardian with a jaw of angler teeth hung under the eye and a glowing lure over it. Drawn at guardian size."""
    k.at(0, 3.4, 7.6, 9, 1.4, 2.4, '2A3A44')
    for x in (-3.6, -1.8, 0, 1.8, 3.6):
        k.spike(x, 4, 8.4, 3, 1.2, 'F4F0E0', axis='y', sign=-1, steps=2)
        k.spike(x, 2.8, 8.4, 3, 1.2, 'F4F0E0', axis='y', sign=1, steps=2)
    k.at(0, 14, 1, 1, 8, 1, '2A3A44', rot=('x', -30))
    k.at(0, 19, 5, 3, 3, 3, '8CF0FF', glow=True)


@humanoid('drowned_leviathan')
def drowned_leviathan(s):
    """A drowned giant in a hull of rusted plates and rope, a rusted ship's wheel on its back and a harpoon-spiked crown."""
    s.ramp('hull', ['7A8E8A', '566A68', '3A4A4A', '222E30'], 'HhKk')
    s.ramp('rust', ['D88A4A', 'A8602A', '70401C'], 'Rrt')
    s.ramp('rope', ['D8C08A', 'A88C58', '6E5A34'], 'Pqo')
    s.ramp('skin', ['9EBEB8', '708E8A', '4A6664'], 'Sdn')
    s.dot('Y', 'FFF080')
    s.cover('hull')
    s.head.shade('skin')
    s.head.rect('f', 1, 3, 3, 4, 'Y').rect('f', 5, 3, 7, 4, 'Y').rect('f', 1, 5, 7, 7, 'K')
    s.head.dots('f', 'P', (2, 5), (3, 5), (4, 5), (5, 5))
    for part in (s.body, s.arm, s.leg, s.waist):
        part.tile(['HhhH', 'rRrH', 'HhhH', 'KkkK'], 0, part.h, 'rflb')
    s.body.rect('f', 0, 4, 8, 5, 'P').rect('f', 0, 8, 8, 9, 'P')
    s.arm.rect('f', 0, 9, 4, 12, 'S')
    s.foot.shade('rust', rows=(8, 12))
    k = s.kit
    k.at(0, 4.6, 0, 9.6, 1.6, 9.6, '566A68')
    for x in (-3, 0, 3):
        k.spike(x, 5.4, 0, 7 - abs(x) * 0.4, 2.2, 'A8602A')
    k.at(0, 3, -5.4, 9, 1.2, 1.2, 'A88C58')


@shell('hullbreaker', 'guardian')
def hullbreaker(k):
    """An elder guardian that wears a ship's prow like a ram: a splintered oak beam and iron cap thrust out the front. Guardian size."""
    k.at(0, 6, 12, 4, 4, 12, '6A4A2A')
    k.at(0, 6, 18, 3.2, 3.2, 3, '40454A')
    k.at(0, 6, 20.4, 1.6, 1.6, 2, '9AA0A4')
    k.at(0, 9.4, 12, 6, 1, 8, '8A5E36', rot=('z', 8))
    k.at(0, 2.6, 10, 6, 1, 6, '8A5E36')
    for sx in (-1, 1):
        k.at(sx * 6.6, 8, 4, 1.4, 6, 8, '40454A')
        k.at(sx * 6.7, 8, 4, 0.6, 1.4, 8.6, '9AA0A4')


@humanoid('kelp_strangler')
def kelp_strangler(s):
    """A drowned man wound in kelp: long green strands crossing the whole body, a kelp tangle for hair, pale eyes."""
    s.ramp('kelp', ['9CCB5A', '6A9A3A', '45682A', '283E1A'], 'LlKk')
    s.ramp('skin', ['B4D0C8', '84A8A0', '58786E'], 'Sdn')
    s.dot('W', 'F0FFFF')
    s.cover('kelp')
    s.head.shade('skin')
    s.head.rect('f', 0, 0, 8, 3, 'l').rect('f', 1, 3, 3, 4, 'W').rect('f', 5, 3, 7, 4, 'W')
    s.head.rect('f', 0, 3, 1, 8, 'K').rect('f', 7, 3, 8, 8, 'K')
    for part in (s.body, s.arm, s.leg, s.waist):
        part.tile(['L_l_K_', '_l_L_k', 'l_K_L_', '_K_l_L'], 0, part.h, 'rflb')
    s.arm.rect('f', 0, 10, 4, 12, 'S')
    s.foot.shade('skin', rows=(9, 12))
    k = s.kit
    for x, z, h in ((-4.4, 1, 7), (-4.2, -2.4, 5), (4.4, 0, 8), (4, 3, 5), (-3, 4.4, 4), (2, -4.4, 6)):
        k.at(x, 4 - h / 2 + 0.4, z, 1.4, h, 1.4, '45682A')
    k.at(0, 4.6, 0, 9.4, 1.6, 9.4, '6A9A3A')
    k.at(0, 6, 0, 7, 1.2, 7, '9CCB5A')


@shell('reef_snapper', 'guardian')
def reef_snapper(k):
    """A guardian with a reef-red dorsal sail and a row of pale spines along the sides."""
    k.at(0, 14.6, 0, 1.2, 5, 11, 'D8503A')
    k.at(0, 17.6, -1, 0.9, 2, 7, 'F2886A')
    k.at(0, 13.4, 5, 1.2, 3, 3, 'D8503A')
    for sx in (-1, 1):
        for z in (-4, -1, 2, 5):
            k.spike(sx * 6, 6, z, 3.4, 1.4, 'F4EEE0', axis='x', sign=sx, steps=2)
    k.at(0, 4, -8.4, 1.2, 6, 2.4, 'D8503A', rot=('x', 20))


@shell('saltspine_eel', 'guardian')
def saltspine_eel(k):
    """A long eel-like guardian with a spine of white salt crystals from head to tail and a pale belly stripe."""
    for i, z in enumerate((-8, -5, -2, 1, 4, 7)):
        k.spike(0, 12, z, 6 - abs(i - 2.5) * 0.9, 2.6, 'F4F8FA')
    k.at(0, 11.6, 0, 3, 1, 20, 'C4D2D8')
    k.at(0, 6, -9, 3, 5, 3, '6A8A9A')
    k.at(0, 4, -11.6, 5, 1, 3, '9AB4C0')
    k.at(0, 5, 8.6, 1.4, 6, 4, '4A6070')


@shell('tidal_wraith', 'vex', lift=0)
def tidal_wraith(k):
    """A vex of the tide: a flowing blue-green cloak trailing in a wave shape, bubbles drifting up beside it."""
    for i in range(5):
        k.at(0, 17 - i * 3, -i * 1.6, 7 - i * 0.7, 3, 2.4, ['5ABAD0', '3E98B8', '2C7898', '1E5878', '16405C'][i])
    k.at(0, 22, 0, 8.6, 1.2, 5, '9AE4F0', rot=('x', -10))
    for x, y, z in ((-5, 22, 3), (6, 15, -2), (-4, 10, -4), (5, 24, 4)):
        k.at(x, y, z, 1.8, 1.8, 1.8, 'D8F8FF')


@shell('ember_grub', 'slime2')
def ember_grub(k):
    """A magma cube grub: small ember-orange segment rings stacked like a larva along the top, with a glowing seam."""
    for i, y in enumerate((16.6, 18.4, 20.2)):
        k.at(0, y, 0, 14 - i * 3, 1.6, 14 - i * 3, ['3A2A28', '5A3A30', 'FF7A24'][i], glow=(i == 2))
    k.at(0, 22.4, 0, 3, 2, 3, 'FFC040', glow=True)
    k.at(0, 9, 8.6, 10, 0.8, 0.5, 'FF7A24', glow=True)


@shell('molten_wisp', 'blaze', lift=16)
def molten_wisp(k):
    """A blaze that has melted: dripping molten gold strands hanging from its head and a pool-bright ring."""
    for x, z, h in ((-4, 2, 8), (3.6, -3, 11), (0, 4.4, 6), (-2.4, -4.4, 9), (4.4, 3, 7)):
        k.at(x, 20 - h / 2, z, 1.6, h, 1.6, 'FFB030', glow=True)
        k.at(x, 20 - h - 0.8, z, 2.6, 1.6, 2.6, 'FFE070', glow=True)
    k.ring(21, 5.6, 2, 2, 'FF7A24', segs=8, glow=True)
    k.at(0, 28, 0, 5, 3, 5, 'FFE070', glow=True)


@shell('pyre_serpent', 'slime2', lift=0)
def pyre_serpent(k):
    """A great magma cube coiled in bands of black stone and fire, with a wedge of horns on its brow."""
    for i, y in enumerate((2, 6, 10, 14)):
        k.at(0, y, 0, 17.4 - (i % 2) * 0.6, 1.6, 17.4 - (i % 2) * 0.6, '1E181A' if i % 2 else 'FF5A1E', glow=(i % 2 == 0))
    k.mirrored(5, 16, 5, 7, 24, 7, '1E181A', rot=('z', -20))
    k.spike(0, 16, 8, 6, 4, '3A2A28', axis='y')
    k.at(0, 9, 8.8, 6, 3, 0.8, 'FFC040', glow=True)


@shell('slagjaw', 'ravager')
def slagjaw(k):
    """A strider with a jutting jaw of black slag and teeth of ember, a rock ridge behind."""
    k.at(0, 19, 10, 8, 3, 6, '2A2024')
    for x in (-3, -1, 1, 3):
        k.spike(x, 20.4, 12.6, 3, 1.2, 'FF9A30', axis='y', sign=1, steps=2, glow=True)
    for z in (-6, -2, 2):
        k.spike(0, 24, z, 5, 3.4, '3A2A28')
    k.at(0, 24, 0, 2.4, 1, 14, '1E181A')


@shell('slag_titan', 'golem', lift=16)
def slag_titan(k):
    """A titan of slag: heavy black crust plates on the shoulders and back with glowing orange cracks, a molten core in the chest."""
    for sx in (-1, 1):
        k.at(sx * 12, 31, 0, 6, 5, 11, '2A2024')
        k.at(sx * 12, 34, 0, 4, 2.4, 8, '3E3034')
        k.spike(sx * 12, 33, 0, 7, 4, '1E181A')
    k.at(0, 21, -7.6, 14, 14, 2.4, '2A2024')
    for y in (16, 21, 26):
        k.at(0, y, -8.9, 10, 0.8, 0.6, 'FF7A24', glow=True)
    k.at(0, 22, 7.4, 6, 6, 1.4, 'FF9A30', glow=True)
    k.at(0, 22, 7.9, 3, 3, 1, 'FFE070', glow=True)


@shell('cinderback', 'hoglin')
def cinderback(k):
    """A hoglin with a smouldering back: a ridge of coal lumps with orange cracks and a collar of ash fur."""
    for z in (-7, -3, 1, 5, 9):
        k.at(0, 24, z, 5.4, 3.4, 3.4, '2A2024')
        k.at(0, 26, z, 2.6, 0.8, 2.2, 'FF7A24', glow=True)
    k.at(0, 20.6, 10.6, 11, 2.4, 3.4, '6A6460')
    k.mirrored(5.6, 14, 13, 6.4, 18, 14, 'F0E8D0')


@shell('thunderhoof', 'ravager', lift=16)
def thunderhoof(k):
    """A ravager with a crest of storm iron: a short mane of blue-grey blades and a lightning-forked horn."""
    for z in (-8, -4, 0, 4):
        k.spike(0, 28, z, 6, 2.6, '5A6A8A')
    k.at(0, 30, 11, 2, 7, 2, 'D8E0F0', rot=('x', 30))
    k.at(0, 34, 13.6, 1.4, 3, 1.4, 'FFE86A', glow=True, rot=('x', 55))
    k.mirrored(7, 18, 8, 8, 24, 9, '5A6A8A')
    k.at(0, 12, 0, 16.4, 1, 1, 'FFE86A', glow=True)


@shell('bramblemaw', 'bear')
def bramblemaw(k):
    """A polar bear overgrown with brambles: thorny canes arching over the shoulders and a wreath of berries and leaves round the neck."""
    for sx in (-1, 1):
        for z, a in ((-6, 30), (0, 24), (6, 36)):
            k.at(sx * 4, 25, z, 1.2, 8, 1.2, '4A3A22', rot=('z', sx * a))
            k.spike(sx * 7, 28, z, 4, 1.6, '5E8434', axis='x', sign=sx, steps=2)
    k.ring(21, 7.4, 2, 3, '3E6A26', segs=8, cz=8)
    for x, y in ((-5, 24), (4, 24.4), (0, 24.6)):
        k.at(x, y, 8, 2, 2, 2, 'C8321E')


@shell('gloomstag', 'goat', lift=16)
def gloomstag(k):
    """A goat under a dark, wide rack of antlers hung with grey moss and glowing pale eyes in the tines."""
    for sx in (-1, 1):
        k.at(sx * 3, 23, 8, 1.8, 8, 1.8, '2A2430', rot=('z', sx * 10))
        k.at(sx * 6, 30, 8, 1.6, 9, 1.6, '2A2430', rot=('z', sx * 30))
        k.at(sx * 11, 35, 8, 1.4, 8, 1.4, '2A2430', rot=('z', sx * 55))
        k.at(sx * 8.4, 33, 8, 1.2, 6, 1.2, '2A2430', rot=('z', -sx * 18))
        k.at(sx * 9, 28, 8, 1.2, 8, 0.8, '8A9A9A')
        k.at(sx * 13.4, 38.6, 8, 1.4, 1.4, 1.4, 'C8F4FF', glow=True)
    k.at(0, 18.8, 0, 10.4, 1.6, 12, '5A6666')


@shell('ashback_boar', 'ravager', lift=16)
def ashback_boar(k):
    """A boar-ravager with a grey ash saddle of fur over the back and curved tusks of black glass."""
    k.at(0, 29.4, 0, 14, 2, 14, '8A8884')
    for z in (-6, -2, 2, 6):
        k.spike(0, 30, z, 4, 3, 'B4B2AC')
    k.mirrored(3.6, 19, 14, 4.8, 24, 15, '1E181A', rot=('x', -25))
    k.mirrored(3.6, 23, 16, 4.8, 28, 17, '3A2A30', rot=('x', -55))
    k.at(0, 24, 10, 9, 1, 1, 'FF7A24', glow=True)


@shell('skyreaver', 'vex', lift=0)
def skyreaver(k):
    """A phantom in bone armour: overlapping pale plates down the back and a long barbed tail blade."""
    for i, z in enumerate((-3, 0, 3, 6)):
        k.at(0, 3.6, z, 7 - i * 0.6, 1.6, 3.4, 'E8E2D0' if i % 2 else 'C8C2B0')
    k.spike(0, 1.6, 9, 12, 2.4, 'E8E2D0', axis='z', sign=1, steps=4)
    k.at(0, 4.4, -5.6, 4, 1.4, 4, '8A8470')
