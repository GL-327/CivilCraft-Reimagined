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


def _eyes(part, ch, y=3, left=1, right=5, size=2):
    for x in (left, right):
        part.rect('f', x, y, x + size, y + 1, ch)
    return part


@humanoid('tidewalker')
def tidewalker(s):
    """A drowned man in a sailcloth coat that never dries: teal cloth with long drips, kelp over the shoulders, a rope belt."""
    s.ramp('cloth', ['6FA9A6', '4B8588', '33606A', '1F3E48'], 'CcKk')
    s.ramp('kelp', ['9CCB5A', '5E9A3A', '35682B'], 'Lle')
    s.ramp('skin', ['B8D6D2', '8FB4B4', '5F8788'], 'Sdt')
    s.ramp('rope', ['D8C08A', 'A88C58', '6E5A34'], 'Rro')
    s.dot('W', 'E8FFFF')
    s.cover('cloth')
    s.head.shade('skin')
    s.head.rect('f', 0, 0, 8, 2, 'l').rect('f', 1, 2, 2, 4, 'e')
    s.head.dots('f', 'e', (6, 2), (6, 3), (0, 2))
    _eyes(s.head, 'W', 3, 1, 5)
    s.head.rect('f', 2, 6, 6, 7, 't')
    s.head.rect('t', 0, 0, 8, 8, 'e').rect('t', 1, 1, 7, 7, 'l')
    for face in 'rlb':
        s.head.rect(face, 0, 0, 8, 2, 'l')
    for part in (s.body, s.arm, s.waist, s.leg):
        part.tile(['_C__', '_c__', '____', '_C__'], 0, part.h, 'rflb')
    s.body.rect('f', 0, 5, 8, 6, 'R').rect('f', 0, 6, 8, 7, 'o')
    s.body.rect('b', 0, 5, 8, 6, 'R')
    s.body.notch('f', 'b', [2, 0, 1, 0, 0, 2, 0, 1])
    s.body.map('f', ['_L_____L', '_LL___LL', '__Le__eL', '___e__e_'], 0, 0)
    s.arm.rect('f', 0, 9, 4, 12, 'S').rect('r', 0, 9, 4, 12, 'd').rect('l', 0, 9, 4, 12, 'd').rect('b', 0, 9, 4, 12, 'd')
    s.waist.rect('f', 0, 0, 8, 1, 'o')
    s.leg.rect('f', 0, 8, 4, 12, 'd')
    s.foot.rect('f', 0, 9, 4, 12, 'd').rect('r', 0, 9, 4, 12, 'd').rect('l', 0, 9, 4, 12, 'd').rect('b', 0, 9, 4, 12, 'd')
    s.kit.at(0, 3.6, 0, 8.6, 1.2, 8.6, '5E9A3A')
    for x, z, h in ((-3, 3, 4), (3, 2, 5), (0, 4.4, 3), (-3.5, -2, 4), (3.5, -3, 3)):
        s.kit.at(x, 3.6 - h / 2 - 0.4, z, 1.3, h, 1.3, '35682B')
    s.kit.at(0, 4.8, 0, 6, 1, 6, '9CCB5A')


@shell('tidewalker', 'biped')
def tidewalker_water(k):
    """The water it kept: a thick ring at the waist and a few drops hanging in the air."""
    k.ring(13, 11, 4, 3, '4FA3D9', segs=10)
    k.ring(13, 11, 1, 3.4, 'BFE9FF', segs=10, cx=0, cz=0)
    k.ring(23, 9, 2.4, 2, '6EC1EC', segs=8)
    for x, y, z in ((-11, 22, 4), (11, 18, -5), (7, 28, 9), (-8, 5, -10), (10, 6, 8)):
        k.at(x, y, z, 2.4, 3.2, 2.4, 'BFE9FF')


@humanoid('two_shadow')
def two_shadow(s):
    """A husk bleached by a sun that came through with it: pale linen, a black band down one side where the shadow was cut away."""
    s.ramp('linen', ['F0E2B6', 'D2BF8A', 'A8935E', '75623A'], 'LlKk')
    s.ramp('night', ['4B3E63', '32294A', '1F1832'], 'Nnm')
    s.dot('Y', 'FFE27A')
    s.dot('O', 'FF9F3A')
    s.cover('linen')
    for part in (s.head, s.body, s.arm, s.waist, s.leg, s.foot):
        part.shade('night', faces='l', rim='')
    s.body.rect('f', 4, 0, 8, 12, 'n').rect('f', 4, 0, 5, 12, 'N')
    s.arm.rect('f', 2, 0, 4, 12, 'n')
    s.head.rect('f', 4, 0, 8, 8, 'n').rect('f', 4, 0, 5, 8, 'N')
    s.leg.rect('f', 2, 0, 4, 12, 'n')
    s.foot.rect('f', 2, 0, 4, 12, 'n')
    s.waist.rect('f', 4, 0, 8, 12, 'n')
    s.head.rect('f', 1, 3, 3, 4, 'Y').rect('f', 5, 3, 7, 4, 'm')
    s.body.map('f', ['__YY____', '_YOOY___', '_YOOY___', '__YY____'], 0, 3)
    s.kit.at(0, 5.4, 0, 9.2, 1.6, 9.2, 'D2BF8A')
    s.kit.at(-4.2, 3.4, 0, 1.4, 4, 9.2, 'A8935E')
    s.kit.at(4.2, 3.4, 0, 1.4, 4, 9.2, 'A8935E')
    s.kit.at(0, 6.6, 0, 3, 1.6, 3, 'FFE27A', glow=True)


@shell('two_shadow', 'biped')
def two_shadow_cut(k):
    """The shadow it spared: a flat dark figure lying beside it on the ground, long as it is at four in the afternoon."""
    k.box(12, 0.05, -4, 18, 0.9, 4, '241C38')
    k.box(12.5, 0.05, 4, 17.5, 0.9, 14, '241C38')
    k.box(12, 0.05, -14, 14.5, 0.9, -4, '241C38')
    k.box(15.5, 0.05, -14, 18, 0.9, -4, '241C38')
    k.box(11, 0.05, -4, 12, 0.9, 6, '241C38')
    k.box(18, 0.05, -4, 19, 0.9, 6, '241C38')
    k.at(15, 0.05, 18, 6.4, 0.9, 6.4, '241C38')
    k.at(13.5, 0.95, 18.8, 1.2, 0.2, 1.2, 'FFE27A', glow=True)
    k.at(16.5, 0.95, 18.8, 1.2, 0.2, 1.2, 'FFE27A', glow=True)


@humanoid('shadow')
def shadow(s):
    """The Shadow: the same husk with the colour poured out. Black cloth, violet edges, two white pinpricks."""
    s.ramp('ink', ['5A4A78', '3A2D56', '241B3A', '120D20'], 'IiNn')
    s.dot('W', 'F4F0FF')
    s.dot('V', 'B08CFF')
    s.cover('ink')
    for part in (s.head, s.body, s.arm, s.waist, s.leg, s.foot):
        part.trim('V', 'l', ['f'])
    s.head.rect('f', 1, 3, 3, 4, 'W').rect('f', 5, 3, 7, 4, 'W')
    s.body.map('f', ['V______V', '_V____V_', '________', '__V__V__'], 0, 0)
    for part in (s.body, s.waist, s.leg, s.foot):
        part.notch('f', 'b', [0, 1, 0, 2, 0, 1, 2, 0][:part.size('f')[0]])
    s.arm.notch('f', 'b', [1, 0, 2, 0])


@humanoid('stacked')
def stacked(s):
    """A zombie with a second one standing in the same place: a paler echo painted over the first, and a second head on top."""
    s.ramp('rag', ['86A06A', '627C4C', '455D37', '2B3B24'], 'GgRr')
    s.ramp('echo', ['C7E3B4', '9FC08C', '749868'], 'Eef')
    s.ramp('cloth', ['5B6E9C', '3E4F7A', '2A375A', '1A233D'], 'BbCc')
    s.dot('D', '10161A')
    s.dot('Y', 'D6F27A')
    s.cover('rag')
    s.body.shade('cloth', rows=(0, 12))
    s.arm.shade('cloth', rows=(0, 8))
    s.leg.shade('cloth')
    s.waist.shade('cloth')
    s.leg.rect('f', 1, 4, 3, 7, 'g').rect('r', 0, 7, 4, 9, 'g').rect('f', 0, 10, 4, 11, 'r')
    s.waist.notch('f', 'b', [0, 1, 0, 0, 0, 0, 1, 0])
    s.waist.dots('f', 'E', (1, 2), (2, 3), (6, 5))
    s.foot.shade('rag', rows=(8, 12))
    # The echo: the same coat drawn again two pixels over and one lighter.
    s.body.map('f', ['__eeeeee', '_ef_____', '_e______', '_e______', '__e__ee_', '__eeee__'], 0, 3)
    s.arm.map('f', ['e___', 'e___', 'e___'], 0, 2)
    s.head.rect('f', 1, 3, 3, 4, 'D').rect('f', 5, 3, 7, 4, 'D').dots('f', 'Y', (1, 3), (5, 3))
    s.head.rect('f', 2, 6, 6, 7, 'r')
    k = s.kit
    k.at(0, 6.8, 0, 6.4, 5.4, 6.4, '8FB07A')
    k.at(0, 4.6, 0, 8.8, 0.8, 8.8, '3E4F7A')
    k.at(-1.6, 7.2, 3.3, 1.2, 1.2, 0.5, '10161A')
    k.at(1.6, 7.2, 3.3, 1.2, 1.2, 0.5, '10161A')
    k.at(0, 5.6, 3.3, 2.6, 0.7, 0.4, '455D37')
    k.at(-0.8, 9.9, -0.6, 1.2, 1.2, 1.2, '627C4C')


@shell('plumb', 'spider')
def plumb(k):
    """A spider that came through with its plumb line still on: a reel of cord on the back and the brass bob hanging on the end."""
    k.at(0, 15.5, -7, 7, 5, 7, '7A5230')
    k.at(0, 15.5, -7, 8.4, 1.4, 8.4, 'D9A441')
    k.at(0, 18.6, -7, 4, 1.8, 4, 'C99A2E')
    k.at(0, 16, -2.6, 1.2, 1.2, 4, 'D8C08A')
    k.at(8.6, 16, -7, 3.4, 1.2, 1.2, 'D8C08A')
    k.at(10.2, 8, -7, 0.9, 16, 0.9, 'D8C08A')
    k.cone(10.2, 8.5, 3, -7, 0.4, 2.6, 'D9A441', steps=4)
    k.at(10.2, 8.8, -7, 2.4, 1.2, 2.4, '8A6420')
    k.at(10.2, 1.4, -7, 1.4, 2.4, 1.4, 'F2D36B')
    k.at(0, 14, 1.5, 2, 1.8, 7, 'E8602C')
    k.at(0, 14.9, 4.6, 3, 0.8, 1.2, 'FFE0A0')


@shell('bellwether', 'goat')
def bellwether(k):
    """A cracked brass bell hung from the neck on a leather strap, a crack down its side and a dull clapper."""
    k.at(0, 20, 6.5, 6.8, 1.2, 7.4, '5A3B22')
    k.at(0, 17.5, 9, 1.2, 5, 1.2, '5A3B22')
    k.at(0, 15.4, 9.6, 3.6, 1.6, 3.6, '8A6420')
    k.cone(0, 15, 8, 9.6, 2.2, 5.2, 'D9A441', steps=5)
    k.at(0, 7.2, 9.6, 8, 1, 8, 'F2D36B')
    k.at(0.2, 11, 12.9, 0.6, 7, 0.4, '3A2413')
    k.at(0.6, 9.4, 12.8, 0.6, 2.6, 0.4, '3A2413')
    k.at(0, 5.6, 9.6, 1.8, 3, 1.8, '6E5A34')
    k.at(0, 3.8, 9.6, 2.8, 1.4, 2.8, '8A6420')
    k.at(-5.5, 25.6, 0, 1.2, 1.2, 1.2, '8A6420')


@wolf('greyback')
def greyback(s):
    """The Greyback: a wolf the colour of old ash, a pale mane gone to white, scars and a muzzle burned black."""
    s.ramp('ash', ['C8C6C0', '9C9A96', '706E6C', '464442'], 'AaKk')
    s.ramp('mane', ['F8F6F0', 'DAD8D2', 'AEACA6'], 'Mmn')
    s.dot('E', 'FFB040')
    s.dot('S', '8A3A2A')
    s.cover('ash')
    s.mane.shade('mane')
    s.mane.tile(['M_m_', '_m_M', 'm_M_', '_M_m'], 0, 6, 'rflb')
    s.head.rect('f', 1, 2, 2, 3, 'E').rect('f', 4, 2, 5, 3, 'E')
    s.nose.shade('ash', 3)
    s.nose.rect('f', 0, 0, 3, 2, 'K')
    s.head.line('f', 5, 0, 3, 3, 'S')
    s.body.line('r', 1, 1, 4, 7, 'S').line('l', 4, 1, 1, 7, 'S')
    s.leg.rect('f', 0, 5, 2, 8, 'K')
    s.tail.shade('mane', rows=(5, 8))
    s.ear.shade('ash', 3)
