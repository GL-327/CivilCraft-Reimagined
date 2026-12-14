"""Slayer minions, the siege and bandit raiders, the Stone Colossus's thralls and the Understudy."""

from mob_looks import *  # noqa: F403


@humanoid('bone_archer')
def bone_archer(s):
    """A skeleton archer in a worn green-grey hooded cloak with a quiver of bone arrows on its back."""
    s.ramp('cloak', ['7C8C70', '5C6C52', '404E3A', '28322A'], 'CcKk')
    s.ramp('bone', ['F0EAD6', 'CFC7AA', '9A9378'], 'Bbn')
    s.ramp('leather', ['9A6A3A', '70481F', '482C12'], 'Ltr')
    s.cover('cloak')
    s.head.shade('bone')
    s.head.rect('f', 1, 3, 3, 4, 'k').rect('f', 5, 3, 7, 4, 'k').rect('f', 3, 5, 5, 6, 'n')
    s.head.rect('f', 0, 0, 8, 2, 'c').rect('f', 0, 2, 1, 8, 'c').rect('f', 7, 2, 8, 8, 'c')
    s.arm.shade('bone', rows=(8, 12))
    s.body.rect('f', 0, 0, 8, 1, 'L').line('f', 0, 0, 7, 11, 't')
    s.leg.shade('bone', rows=(7, 12))
    s.foot.shade('leather', rows=(8, 12))
    k = s.kit
    k.at(0, 3.6, -0.6, 9.8, 6, 9.6, '404E3A')
    k.at(0, 7, -1.2, 8.4, 1.6, 7.6, '5C6C52')
    k.at(0, 2.8, 5, 6, 3.4, 0.8, '28322A')


@humanoid('bone_sergeant')
def bone_sergeant(s):
    """A skeleton sergeant: a studded leather jerkin, one big bone pauldron and a plain iron skullcap with a nose guard."""
    s.ramp('jerkin', ['A8764A', '7E522E', '563818', '382210'], 'JjKk')
    s.ramp('bone', ['F4EEDA', 'D6CEB0', 'A29B80'], 'Bbn')
    s.ramp('iron', ['B4B8BE', '848890', '565A62'], 'Iim')
    s.cover('bone')
    s.body.shade('jerkin')
    s.body.dots('f', 'I', (1, 2), (6, 2), (1, 6), (6, 6), (1, 10), (6, 10))
    s.waist.shade('jerkin')
    s.arm.shade('bone')
    s.arm.rect('f', 0, 0, 4, 4, 'I').rect('r', 0, 0, 4, 4, 'i').rect('l', 0, 0, 4, 4, 'i').rect('b', 0, 0, 4, 4, 'i')
    s.head.rect('f', 1, 3, 3, 4, 'k').rect('f', 5, 3, 7, 4, 'k')
    k = s.kit
    k.at(0, 4.2, 0, 8.8, 3, 8.8, '848890')
    k.at(0, 5.8, 0, 7.4, 0.8, 7.4, 'B4B8BE')
    k.at(0, 2.6, 4.6, 1.2, 4.6, 0.8, '565A62')
    k.at(0, 4.6, 0, 0.8, 0.8, 9.6, '565A62')


@shell('brood_spiderling', 'spider')
def brood_spiderling(k):
    """A cave spider with a lump of white web silk on its back and a row of small pale spines."""
    k.at(0, 10, -3, 7, 4.6, 6, 'E8ECEE')
    k.at(0, 12.6, -3, 4.6, 1.4, 4, 'C8D0D4')
    for z in (-6, -3, 0):
        k.spike(0, 12, z, 3, 1.4, 'F6F8F8', steps=2)
    k.at(0, 7, 3.6, 0.8, 4, 0.8, 'E8ECEE', rot=('x', 20))


@humanoid('grave_thrall')
def grave_thrall(s):
    """A thrall wrapped in a grave shroud: grey-white cloth tied at the neck and waist, dark earth stains up from the hem."""
    s.ramp('shroud', ['D8D4C8', 'B0AC9E', '827E70', '58554A'], 'SsKk')
    s.ramp('earth', ['6A4E34', '4A3622', '2E2014'], 'Eed')
    s.ramp('skin', ['94AA7C', '6E8458', '4C6038'], 'Gnm')
    s.dot('Y', 'D8F07A')
    s.cover('shroud')
    s.head.shade('skin')
    s.head.rect('f', 1, 3, 3, 4, 'Y').rect('f', 5, 3, 7, 4, 'Y').rect('f', 2, 6, 6, 7, 'm')
    s.head.rect('f', 0, 0, 8, 1, 'S').rect('r', 0, 0, 8, 2, 'S').rect('l', 0, 0, 8, 2, 'S')
    s.body.bands('shroud', (0, 12), step=3)
    s.body.rect('f', 0, 7, 8, 8, 'E').rect('b', 0, 7, 8, 8, 'e')
    s.arm.rect('f', 0, 8, 4, 12, 'G')
    for part in (s.leg, s.waist, s.foot):
        part.rect('f', 0, part.h - 4, part.size('f')[0], part.h, 'E')
        part.rect('b', 0, part.h - 4, part.size('b')[0], part.h, 'e')
    s.body.notch('f', 'b', [2, 0, 3, 0, 0, 2, 0, 3])


@shell('mire_prince', 'slime2')
def mire_prince(k):
    """A slime prince: a small gold circlet with three points and a green gem, sitting on its brow."""
    k.at(0, 16.8, 0, 12.4, 2.2, 12.4, 'D9A441')
    k.at(0, 17.2, 0, 11, 1.2, 11, 'F2D36B')
    for x in (-4, 0, 4):
        k.spike(x, 17.6, 6.2, 4, 3, 'F2D36B', steps=2)
    k.at(0, 17, 6.4, 2.2, 2.2, 0.8, '3AD08A', glow=True)


@humanoid('piglin_guard')
def piglin_guard(s):
    """A piglin guard in gold-trimmed leather with a round gold-rimmed helmet and a short crimson tabard."""
    s.ramp('leather', ['A87848', '7C5430', '583A1E', '382412'], 'LlKk')
    s.ramp('gold', ['FFE680', 'E6B830', 'A87C1A', '6A4C10'], 'GgHh')
    s.ramp('skin', ['E3A184', 'C27E64', '8F5744'], 'Sdn')
    s.dot('R', 'B02828')
    s.cover('leather')
    s.head.shade('skin')
    s.head.rect('f', 1, 3, 2, 4, 'k').rect('f', 6, 3, 7, 4, 'k').rect('f', 2, 5, 3, 7, 'G').rect('f', 5, 5, 6, 7, 'G')
    s.body.rect('f', 2, 1, 6, 12, 'R')
    s.body.trim('G', 't', ['f', 'b'])
    s.body.rect('f', 2, 11, 6, 12, 'G')
    s.arm.rect('f', 0, 0, 4, 2, 'G').rect('r', 0, 0, 4, 2, 'g').rect('l', 0, 0, 4, 2, 'g').rect('b', 0, 0, 4, 2, 'g')
    s.waist.rect('f', 0, 0, 8, 1, 'G')
    s.waist.rect('f', 2, 1, 6, 6, 'R').rect('f', 2, 6, 6, 7, 'G')
    s.leg.rect('f', 0, 0, 1, 12, 'G').rect('f', 3, 0, 4, 12, 'g').rect('f', 0, 7, 4, 8, 'H')
    s.foot.rect('f', 0, 10, 4, 12, 'G')
    k = s.kit
    k.at(0, 4.4, 0, 9.4, 3, 9.4, 'E6B830')
    k.at(0, 6.2, 0, 8, 1, 8, 'FFE680')
    k.at(0, 3, 0, 9.8, 0.8, 9.8, 'A87C1A')
    k.at(0, 7.2, 0, 1.6, 1.6, 1.6, 'B02828')


@humanoid('siege_captain')
def siege_captain(s):
    """A siege captain: a plain iron helm with a red horsehair crest and cheek plates. Illagers show only the head."""
    s.ramp('cloth', ['8A8E96', '686C74', '484C54', '2E3036'], 'CcKk')
    s.cover('cloth')
    k = s.kit
    k.at(0, 4.2, 0, 9.4, 3.4, 9.4, '686C74')
    k.at(0, 6.2, 0, 9, 0.8, 9, '9AA0A8')
    k.at(0, 3, 4.8, 1.4, 5, 0.8, '484C54')
    k.mirrored(4.8, 1.6, 1.6, 5.4, 5, 4, '686C74')
    k.at(0, 8, -0.4, 1.8, 3.4, 7, 'B02828', rot=('x', 6))
    k.at(0, 9.6, -3.4, 1.6, 2, 2.4, 'B02828')


@humanoid('bandit_captain')
def bandit_captain(s):
    """A bandit captain: a black wide-brimmed hat with a red band and a red mask drawn up over the nose. Illagers show only the head."""
    s.ramp('cloth', ['5A5258', '403A40', '2A2630', '18141C'], 'CcKk')
    s.cover('cloth')
    k = s.kit
    k.at(0, 6.4, 0, 14, 0.8, 14, '18141C')
    k.at(0, 8, 0, 8.4, 3, 8.4, '2A2630')
    k.at(0, 6.8, 0, 8.8, 1, 8.8, 'B02828')
    k.at(0, 0.2, 4.2, 8.4, 3.4, 0.9, 'B02828')
    k.at(5.2, -0.6, 4, 2, 4, 0.8, 'B02828', rot=('z', 14))


@shell('siege_warlord', 'ravager', lift=24)
def siege_warlord(k):
    """A siege warlord: a heavy iron war-saddle with a red banner on a pole and spiked pauldrons on the ravager's shoulders."""
    k.at(0, 29, 0, 11, 2, 12, '484C54')
    k.at(0, 30.6, 0, 9, 1.2, 10, '686C74')
    k.at(0, 40, -4, 0.9, 20, 0.9, '40342A')
    k.at(2.6, 44, -4, 4.4, 8, 0.4, 'B02828')
    k.at(0, 50.4, -4, 1.4, 1.4, 1.4, 'C8A838')
    k.mirrored(8.4, 27, 8, 11, 29, 14, '484C54')
    k.mirrored(9.6, 29, 10, 10.4, 33, 11, '9AA0A8')


@shell('battering_ram', 'ravager', lift=16)
def battering_ram(k):
    """A ravager hauling a ram: an iron-capped oak log slung under its chest and pointing forward, bound with chain."""
    k.at(0, 10, 4, 6, 6, 24, '6A4A2A')
    k.at(0, 10, 17, 7.4, 7.4, 4, '484C54')
    k.at(0, 10, 19.4, 4, 4, 1.4, '9AA0A8')
    for z in (-4, 2, 8):
        k.at(0, 10, z, 7, 7, 1.2, '484C54')
        k.at(0, 14.4, z, 0.8, 3, 0.8, '686C74')
    k.at(0, 20, 4, 9, 1, 9, '484C54')


@humanoid('understudy')
def understudy(s):
    """The Understudy: a white clinical gown over a body stitched from borrowed parts, one patch of each creature's hide, a red indicator light on the chest."""
    s.ramp('gown', ['F4F2EC', 'D8D4CA', 'AAA69C', '78746C'], 'GgKk')
    s.ramp('zom', ['8CB070', '648850', '466438'], 'Zzy')
    s.ramp('bone', ['EFE8D0', 'C8C0A4', '948C74'], 'Bbn')
    s.ramp('husk', ['C8A874', '9C7C4C', '70552E'], 'Hhj')
    s.ramp('end', ['6A4A98', '482C74', '2C1A4A'], 'Eep')
    s.dot('R', 'FF3030')
    s.dot('T', 'F8F4E8')
    s.cover('gown')
    s.arm.shade('zom', rows=(5, 12))
    s.leg.shade('bone')
    s.foot.shade('husk')
    s.waist.shade('gown')
    s.body.map('f', ['________', '________', '____RR__', '________'], 0, 2)
    s.body.rect('f', 0, 7, 3, 12, 'H').rect('f', 5, 5, 8, 9, 'E').rect('f', 1, 4, 3, 7, 'Z')
    s.body.line('f', 3, 0, 3, 11, 'K').line('f', 5, 0, 5, 11, 'K')
    s.leg.rect('f', 0, 0, 4, 4, 'G')
    s.head.shade('zom')
    s.head.rect('f', 0, 0, 4, 8, 'B').rect('f', 4, 0, 5, 8, 'K')
    s.head.rect('f', 1, 3, 3, 4, 'R').rect('f', 5, 2, 7, 4, 'T').rect('f', 6, 3, 7, 4, 'K')
    s.head.line('f', 2, 6, 6, 6, 'K')
    k = s.kit
    k.at(0, 4.2, -2, 8.8, 3.2, 5.2, 'D8D4CA')
    k.at(0, 3, 3.4, 8.8, 1.6, 2, 'F4F2EC')
    k.at(1.4, 8, -1, 1, 4.6, 0.6, 'F4F2EC', rot=('z', -20))
    k.at(2.6, 10, -1, 0.8, 2.6, 0.5, 'F4F2EC', rot=('z', -34))


@shell('stone_thrall', 'silverfish')
def stone_thrall(k):
    """A thrall of the Colossus: an endermite carrying a slab of broken terrain stone on its back, a moss cap and a crack of light."""
    k.at(0, 6, -0.4, 8, 5.6, 9, '8C8478')
    k.at(0, 9.4, 0, 6, 1.8, 7, '6E675C')
    k.at(0, 10.6, 0.6, 5, 1, 4, '5E8A3E')
    k.at(2.6, 6.4, 0, 0.5, 4, 5, 'FFD27A', glow=True)
    k.at(0, 4, 5.4, 6, 3.4, 2, '6E675C')
