"""The mobs of the six rifts: wave mobs, the ground creatures of each type and the guardians."""

import math

from mob_looks import *  # noqa: F403


def sides(part, face_rows, ref, x0=0, x1=None):
    """Paints the same band on every side of a part."""
    for face in 'rflb':
        w = part.size(face)[0]
        part.rect(face, x0, face_rows[0], w if x1 is None else min(w, x1), face_rows[1], ref)
    return part


@humanoid('dune_archer')
def dune_archer(s):
    """A skeleton of the dunes: sand-coloured wrappings, an ochre sash, bleached bone and a turban with a red stone."""
    s.ramp('wrap', ['E8D3A0', 'C9AE72', '9C8048', '6B552C'], 'WwKk')
    s.ramp('bone', ['F2EAD2', 'D2C7A4', '9D9274'], 'Bbn')
    s.ramp('ochre', ['E89A3C', 'BC6E22', '844A14'], 'Ooc')
    s.dot('R', 'D63A3A')
    s.cover('bone')
    s.body.shade('wrap')
    s.body.bands('wrap', (0, 12), step=3, offsets=(-1, 0, 1))
    s.arm.shade('wrap', rows=(0, 5))
    s.waist.shade('ochre')
    s.body.rect('f', 0, 8, 8, 10, 'O').rect('f', 0, 10, 8, 11, 'c')
    s.leg.shade('wrap', rows=(0, 7))
    s.foot.shade('wrap', rows=(8, 12))
    s.head.rect('f', 1, 3, 3, 5, 'k').rect('f', 5, 3, 7, 5, 'k').rect('f', 3, 5, 5, 7, 'n')
    k = s.kit
    k.at(0, 4.6, 0, 9.8, 2.2, 9.8, 'C9AE72')
    k.at(0, 6.6, 0, 8.8, 2, 8.8, 'E8D3A0')
    k.at(0, 8.2, 0, 6.4, 1.6, 6.4, 'C9AE72')
    k.at(0, 4.6, 5.1, 9.8, 0.8, 0.5, 'BC6E22')
    k.at(0, 5.6, 5.3, 1.6, 1.6, 0.6, 'D63A3A', glow=True)
    k.at(0, 3.2, -4.6, 9, 4.6, 1.6, 'E8D3A0')
    k.at(-5, 2, 0.4, 1.4, 5, 3, 'E8D3A0')


@shell('sand_vex', 'vex', lift=0)
def sand_vex(k):
    """A vex trailing a sand shroud: a tapering cone of ochre sand under it and a ring of grains round the body."""
    k.cone(0, 9, 0, 0, 1.2, 6.2, 'D9B26A', steps=5)
    k.cone(0, 9, 3, 0, 0.8, 4.2, 'B4863C', steps=2)
    k.ring(15, 6, 1.4, 1.6, 'E8D3A0', segs=6)
    for x, y, z in ((-7, 20, 2), (6, 11, -5), (4, 23, 4), (-5, 6, -3)):
        k.at(x, y, z, 1.4, 1.4, 1.4, 'F2E2B0')
    k.at(0, 24.2, 0, 4, 1, 4, 'B4863C')


@humanoid('wrack_drowned')
def wrack_drowned(s):
    """A drowned fisher in a net of dark weed and shell plates, with a fish-bone necklace and a bared jaw."""
    s.ramp('weed', ['5E8A5A', '3E6446', '2A4634', '172A21'], 'WwKk')
    s.ramp('shell', ['F6E2D4', 'DDB8A4', 'A8806C'], 'Shl')
    s.ramp('skin', ['9CC2BE', '6E9A98', '466E70'], 'Jdt')
    s.dot('Y', 'F4E888')
    s.cover('weed')
    s.head.shade('skin')
    s.head.rect('f', 0, 0, 8, 2, 'w').rect('f', 1, 3, 3, 4, 'Y').rect('f', 5, 3, 7, 4, 'Y').rect('f', 2, 5, 6, 7, 'l')
    s.head.dots('f', 'h', (2, 5), (3, 5), (4, 5), (5, 5))
    s.body.tile(['_ShS', '_hlh', '____', 'ShS_', 'hlh_'][:4], 0, 8, 'rflb')
    s.body.rect('f', 3, 0, 5, 5, 'S')
    s.arm.rect('f', 0, 0, 4, 3, 'h').rect('r', 0, 0, 4, 3, 'l').rect('l', 0, 0, 4, 3, 'l').rect('b', 0, 0, 4, 3, 'l')
    s.arm.shade('skin', rows=(8, 12))
    s.leg.tile(['W_w_', '____'], 0, 12, 'rflb')
    s.waist.rect('f', 0, 6, 8, 7, 'h').rect('f', 0, 7, 8, 8, 'S')
    s.leg.rect('f', 0, 5, 4, 6, 'h')
    s.foot.shade('skin', rows=(8, 12))
    k = s.kit
    for x, z, h in ((-4.4, 0, 5), (-4, -3, 4), (-4, 3, 6), (4.4, 1, 5), (4, -2, 6)):
        k.at(x, 4 - h / 2, z, 1.4, h, 1.4, '3E6446')
    k.at(0, 4.4, 0, 9, 1.4, 9, '2A4634')
    k.at(0, 6, 1, 3.2, 1.6, 3.2, 'DDB8A4', rot=('y', 45))
    k.at(0, 7.4, 1.6, 2, 1.2, 2, 'F6E2D4', rot=('y', 45))


@shell('tide_guardian', 'guardian')
def tide_guardian(k):
    """A guardian grown over with coral: branching pink and orange fans on its back, a barnacle crust on the sides."""
    for i, (x, z, h, t) in enumerate(((-3, -2, 10, 'E8607A'), (2.4, 1, 8, 'F28A3C'), (0, -5, 7, 'E8607A'), (-4, 3, 6, 'F28A3C'), (4, -3, 9, 'F5A0B0'))):
        k.at(x, 12 + h / 2, z, 1.8, h, 1.8, t)
        k.at(x - 1.6, 12 + h * 0.7, z, 3, 1.4, 1.4, t, rot=('z', 25))
        k.at(x + 1.6, 12 + h * 0.8, z, 3, 1.4, 1.4, t, rot=('z', -25))
    for sx in (-1, 1):
        for y, z in ((3, -3), (7, 1), (4, 4)):
            k.at(sx * 6.6, y, z, 1.4, 2.4, 2.4, 'D8D2C4')
    k.at(0, 12.4, 0, 9, 1, 11, '4E8A6A')


@shell('wrack_crab', 'silverfish')
def wrack_crab(k):
    """A silverfish in a crab's shell: a domed red-brown carapace and two big claws held up in front."""
    k.at(0, 4.8, 0, 8, 2.6, 11, 'B8503A')
    k.at(0, 6.8, 0, 6.2, 1.8, 8.6, 'D8664A')
    k.at(0, 8, 0, 3.6, 1, 5.2, 'E8866A')
    for sx in (-1, 1):
        k.at(sx * 5.6, 4, 6.4, 1.8, 2, 6, 'B8503A')
        k.at(sx * 6.2, 5.2, 10.6, 3.6, 3, 3.6, 'D8664A')
        k.at(sx * 7.2, 5.2, 13.2, 1.2, 2, 3, 'E8866A', rot=('y', sx * 18))
        k.at(sx * 5.2, 5.2, 13.2, 1.2, 2, 3, 'E8866A', rot=('y', -sx * 18))
        k.at(sx * 2.6, 6.8, 5.6, 1, 2.4, 1, '2A1E1A')
        k.at(sx * 2.6, 8.2, 5.6, 1.8, 1.8, 1.8, '2A1E1A')


@shell('cinder_blaze', 'blaze', lift=16)
def cinder_blaze(k):
    """A blaze circled by a ring of black ash stones and a crown of cinder spikes, glowing in the cracks."""
    k.ring(21, 9, 2, 3.2, '2A2428', segs=7)
    k.ring(21, 9, 0.8, 3.4, 'FF7A24', segs=7, glow=True)
    for i in range(6):
        a = math.radians(i * 60)
        k.spike(5.6 * math.cos(a), 26, 5.6 * math.sin(a), 7, 2.6, '2A2428')
    k.at(0, 31, 0, 3, 3, 3, 'FF9A30', glow=True)
    for x, y, z in ((-9, 28, 4), (9, 17, -3), (3, 14, 9)):
        k.at(x, y, z, 2.4, 2.4, 2.4, '3A2F34')


@shell('cinder_cube', 'slime2')
def cinder_cube(k):
    """A magma cube under a lid of black crust: cracked basalt plates, ember seams and two short horns."""
    k.at(0, 16.8, 0, 17.6, 3, 17.6, '241E22')
    k.at(0, 18.8, 0, 12, 1.6, 12, '332A2E')
    for x, z in ((-4, -4), (4, 3), (-3, 4), (5, -5)):
        k.at(x, 19.4, z, 3, 0.6, 3, 'FF7A24', glow=True)
    k.at(0, 17.2, 8.9, 14, 1, 0.5, 'FF5A1E', glow=True)
    k.mirrored(6, 19, 0, 8, 25, 2, '241E22', rot=('z', -16))
    k.mirrored(7.6, 24, 0.2, 8.6, 27, 1.6, 'FF9A30', rot=('z', -16), glow=True)
    k.at(0, 9, 8.8, 15, 1.2, 0.8, '241E22')


@humanoid('burning_husk')
def burning_husk(s):
    """A husk that never stopped burning: charred cloth split open on ember, a crown of live flame."""
    s.ramp('char', ['5C4A40', '3E322C', '2A211E', '17110F'], 'CcKk')
    s.ramp('ember', ['FFD060', 'FF8A24', 'C8381A'], 'Eef')
    s.dot('W', 'FFF0B0')
    s.cover('char')
    for part, cuts in ((s.body, [(1, 2, 3, 3), (4, 5, 6, 3), (2, 7, 4, 2)]), (s.arm, [(0, 2, 3, 4)]), (s.leg, [(1, 3, 2, 3), (0, 8, 3, 2)]), (s.waist, [(2, 1, 4, 3)])):
        for x, y, w, h in cuts:
            for face in 'fb':
                if x + w <= part.size(face)[0]:
                    part.rect(face, x, y, x + w, y + h, 'f').rect(face, x, y, x + w, y + 1, 'e')
    s.head.rect('f', 1, 3, 3, 4, 'W').rect('f', 5, 3, 7, 4, 'W').rect('f', 2, 5, 6, 6, 'f')
    s.head.rect('t', 0, 0, 8, 8, 'f')
    k = s.kit
    for x, z, h in ((-2.4, 0, 6), (0, -1.6, 8), (2.4, 0.8, 6.4), (0, 2.4, 4.6), (-2.6, 2.6, 3.6)):
        k.spike(x, 4.4, z, h, 2.8, 'FF8A24', glow=True)
    k.spike(0, 4.4, 0, 5, 1.4, 'FFD060', glow=True)


@shell('fen_witch', 'biped', lift=16)
def fen_witch(k):
    """A fen witch hung with the bog: red-capped mushrooms on the hat brim and shoulders, trailing moss and a green wisp lantern at the hip."""
    k.at(0, 35.6, 0, 12, 1, 12, '3A4A2A')
    for x, z, h in ((-4, 3, 4), (3.6, -2, 3), (2, 4.4, 5)):
        k.at(x, 36 + h / 2, z, 1.2, h, 1.2, 'E8E0C8')
        k.at(x, 36 + h, z, 3.4, 1.4, 3.4, 'C8321E')
        k.at(x, 37.2 + h, z, 1.2, 0.4, 1.2, 'F4EEDC')
    for x, z, h in ((-5.6, 0, 6), (5.6, 2, 8), (0, -5.6, 5), (3, 5.6, 4)):
        k.at(x, 35.4 - h / 2, z, 1.2, h, 1.2, '4F6B34')
    for sx in (-1, 1):
        k.at(sx * 7, 23, 0, 4, 1.6, 5, '3A4A2A')
        k.at(sx * 7, 24.8, 0, 2.4, 2, 2.4, 'C8321E')
    k.at(8.4, 12, 1, 0.8, 5, 0.8, '4A3A2A')
    k.at(8.4, 8.4, 1, 3.4, 4, 3.4, '3A3A40')
    k.at(8.4, 8.4, 1, 2.2, 2.8, 2.2, '8CF05A', glow=True)


@humanoid('fen_bogged')
def fen_bogged(s):
    """A bogged in rotted reed matting and mud, with a woven reed hat and fungus on the shoulders."""
    s.ramp('mud', ['7A6A48', '584A32', '3E3322', '261F15'], 'MmKk')
    s.ramp('reed', ['D8C47A', 'B09A4C', '7C6A2E'], 'Rre')
    s.ramp('moss', ['8CB04A', '5E8434', '3A5A24'], 'Ggj')
    s.dot('Y', 'E8F08A')
    s.cover('mud')
    s.body.tile(['R_r_', '_r_R', 'r_R_', '_R_r'], 0, 12, 'rflb')
    s.waist.shade('reed')
    s.arm.shade('moss', rows=(0, 4))
    s.leg.shade('moss', rows=(7, 12))
    s.foot.shade('mud')
    s.head.shade('moss')
    s.head.rect('f', 1, 3, 3, 4, 'Y').rect('f', 5, 3, 7, 4, 'Y').rect('f', 2, 5, 6, 6, 'e').rect('f', 0, 0, 8, 2, 'e')
    k = s.kit
    k.cone(0, 4.8, 9.6, 0, 8.4, 0.6, 'D8C47A', steps=6)
    k.at(0, 4.4, 0, 11.4, 0.8, 11.4, 'B09A4C')
    k.at(0, 5.6, 0, 8.2, 0.7, 8.2, '7C6A2E')
    k.at(-5, 2.4, 2, 2, 2, 2, '8CB04A')
    k.at(4.6, 2.6, -1, 2.4, 2.4, 2.4, '5E8434')


@shell('mire_slime', 'slime2')
def mire_slime(k):
    """A slime wearing a lily pad: a flat green disc on top with a cattail and a drip of weed over one side."""
    k.at(0, 16.6, 0, 15, 1.2, 15, '4E8A3A')
    k.at(0, 17.4, 0, 11, 0.6, 11, '6AAE48')
    k.at(5.5, 16.6, 5.5, 4, 1.4, 4, '3A6A2A')
    k.at(-3, 24, -2, 1.2, 14, 1.2, '4E8A3A')
    k.at(-3, 22.6, -2, 2.4, 5, 2.4, '6B4528')
    k.at(-3, 26, -2, 1, 3, 1, '4E8A3A')
    k.at(4, 19, -3, 1, 6, 1, '4E8A3A', rot=('z', 8))
    for x in (-5, -2, 2, 5):
        k.at(x, 12, 8.4, 1.4, 8 + (x % 3), 0.8, '3A6A2A')


@humanoid('leafbound')
def leafbound(s):
    """A zombie bound in leaves with twine: layered leaf armour in two greens, brown twine crossing the chest, a twig crown."""
    s.ramp('leaf', ['A8D24C', '72AA38', '48782A', '2C4E1E'], 'LlKk')
    s.ramp('twine', ['C9A468', '9A7840', '6A4E26'], 'Ttw')
    s.ramp('skin', ['9CBC74', '789850', '566E38'], 'Sdn')
    s.dot('Y', 'F4F08A')
    s.cover('leaf')
    s.head.shade('skin')
    s.head.rect('f', 0, 0, 8, 2, 'l').rect('f', 1, 3, 3, 4, 'Y').rect('f', 5, 3, 7, 4, 'Y').rect('f', 2, 5, 6, 6, 'n')
    for part in (s.body, s.arm, s.leg, s.waist):
        part.tile(['lLlK', 'LlKl', 'lKlL', 'KlLl'], 0, part.h, 'rflb')
    s.body.line('f', 0, 0, 7, 11, 't').line('f', 7, 0, 0, 11, 't')
    s.arm.rect('f', 0, 9, 4, 12, 'S')
    s.arm.rect('f', 0, 6, 4, 7, 't')
    s.foot.shade('skin', rows=(8, 12))
    s.leg.rect('f', 0, 6, 4, 7, 't')
    k = s.kit
    k.at(0, 4.6, 0, 8.8, 1.2, 8.8, '48782A')
    for x, y, rz in ((-4.4, 6.4, 40), (4.4, 6.4, -40), (-2.6, 7.6, 20), (2.6, 7.6, -20)):
        k.at(x, y, 0, 1, 4.4, 1, '6A4E26', rot=('z', rz))
    for x, z in ((-3, 3.4), (3, 3.4), (0, -3.6)):
        k.at(x, 5.8, z, 2.4, 1, 3, '72AA38', rot=('z', 14))


@humanoid('rimebound')
def rimebound(s):
    """A zombie rimed in ice: frosted blue-grey cloth under plates of white frost, icicles from the hem and a mask of ice."""
    s.ramp('cloth', ['7C93AE', '5C7490', '405770', '2A3C50'], 'CcKk')
    s.ramp('ice', ['F2FBFF', 'C4E6F4', '8CBEDC'], 'Iib')
    s.ramp('skin', ['B8D0DC', '8AA8BA', '5E7C90'], 'Sdn')
    s.dot('B', '5AD0FF')
    s.cover('cloth')
    s.head.shade('skin')
    s.head.rect('f', 0, 0, 8, 2, 'I').rect('f', 1, 3, 3, 4, 'B').rect('f', 5, 3, 7, 4, 'B').rect('f', 2, 5, 6, 7, 'i')
    for part in (s.body, s.arm, s.waist, s.leg):
        part.tile(['I_i_', '_i__', '____', 'i__I'], 0, part.h, 'rflb')
    s.body.rect('f', 0, 0, 8, 3, 'I').rect('f', 0, 3, 8, 4, 'i')
    s.arm.rect('f', 0, 0, 4, 3, 'I').rect('f', 0, 3, 4, 4, 'i')
    s.body.notch('f', 'b', [3, 0, 2, 0, 0, 3, 0, 2])
    s.foot.shade('ice', rows=(9, 12))
    k = s.kit
    k.at(0, 4.4, 0, 9.4, 1.4, 9.4, 'C4E6F4')
    for x, h, rz in ((-3.6, 5, 14), (-1.2, 7, 5), (1.4, 6, -6), (3.8, 4.4, -14)):
        k.spike(x, 5, -0.4, h, 2, 'F2FBFF')
    k.at(0, 2.8, 4.9, 6, 3.6, 0.8, 'C4E6F4')


@humanoid('sand_husk')
def sand_husk(s):
    """A husk in dusty burial linen: tan bandage wraps crossing in different directions, grey skin showing at the face and hands."""
    s.ramp('wrap', ['E2CFA0', 'C2AC78', '968254', '6A5A38'], 'WwKk')
    s.ramp('skin', ['B6A488', '8E7E64', '66584A'], 'Sdn')
    s.dot('R', 'C4452A')
    s.cover('wrap')
    s.head.shade('skin')
    s.head.rect('f', 0, 0, 8, 3, 'W').rect('f', 0, 3, 1, 5, 'w').rect('f', 1, 3, 3, 4, 'R').rect('f', 5, 3, 7, 4, 'R')
    s.head.line('f', 0, 7, 7, 4, 'K')
    for part in (s.body, s.arm, s.leg, s.waist):
        part.bands('wrap', (0, part.h), step=3, offsets=(-1, 0, 1, 0))
    s.body.line('f', 0, 1, 7, 10, 'K').line('f', 7, 1, 0, 10, 'w')
    s.arm.rect('f', 0, 9, 4, 12, 'S')
    s.arm.rect('r', 0, 9, 4, 12, 'd').rect('l', 0, 9, 4, 12, 'd').rect('b', 0, 9, 4, 12, 'd')
    s.foot.shade('wrap', rows=(8, 12))
    s.leg.notch('f', 'b', [1, 0, 2, 0])


@humanoid('rime_stray')
def rime_stray(s):
    """A stray in a fur-trimmed ice-blue cloak with a frozen bow-string scarf; hood edged in white fur."""
    s.ramp('cloak', ['8FB8D8', '6890B8', '466C94', '2C4668'], 'CcKk')
    s.ramp('fur', ['FFFFFF', 'E4EEF6', 'B8CAD8'], 'Ffg')
    s.ramp('bone', ['E6F2F8', 'B8D2E0', '7C9CB4'], 'Bbn')
    s.dot('E', '9CF4FF')
    s.cover('cloak')
    s.head.shade('bone')
    s.head.rect('f', 1, 3, 3, 4, 'E').rect('f', 5, 3, 7, 4, 'E').rect('f', 3, 5, 5, 6, 'n')
    s.head.rect('f', 0, 0, 8, 1, 'F').rect('f', 0, 1, 1, 8, 'F').rect('f', 7, 1, 8, 8, 'F')
    s.body.rect('f', 0, 0, 8, 2, 'F').rect('b', 0, 0, 8, 2, 'F').rect('r', 0, 0, 4, 2, 'F').rect('l', 0, 0, 4, 2, 'F')
    s.body.notch('f', 'b', [2, 0, 3, 0, 0, 3, 0, 2])
    s.arm.shade('bone', rows=(8, 12))
    s.arm.rect('f', 0, 7, 4, 8, 'F')
    s.waist.rect('f', 0, 0, 8, 1, 'g')
    s.leg.shade('bone', rows=(5, 12))
    s.foot.shade('fur', rows=(8, 12))
    k = s.kit
    k.at(0, 3.2, -1.4, 10.2, 7.4, 10.2, '466C94')
    k.at(0, 6.8, 0.2, 10.4, 1.6, 9.6, '6890B8')
    k.at(-0, 8.2, -1.2, 8, 1.2, 6.8, '466C94')
    k.at(0, 2.8, 5.2, 7, 3.4, 0.8, 'E4EEF6')
    k.at(0, 4.6, 5.2, 9.4, 1.2, 0.8, 'FFFFFF')
    k.at(0, 3.8, -5.6, 8, 1.6, 0.8, 'E4EEF6')


@shell('thorn_spider', 'spider')
def thorn_spider(k):
    """A spider armoured in brambles: two rows of long thorns down the back, a green thorn crown on the head and red berries."""
    for i, z in enumerate((-9, -6, -3, 0, 3, 6)):
        h = 7 - abs(i - 2) * 0.8
        for x in (-3, 3):
            k.spike(x, 13, z, h, 2.2, '4E7A2C')
        k.at(0, 13.4, z, 1.2, 1, 2.4, '2E4C1C')
    k.at(0, 13.4, 0, 2, 1, 22, '2E4C1C')
    for x, z in ((-2, 9), (2, 10), (0, 7)):
        k.spike(x, 13, z, 5, 1.8, '6AA03A')
    for x, y, z in ((-4, 14, -5), (4, 14.4, -1), (0, 15, -8), (-3, 14.5, 3)):
        k.at(x, y, z, 1.6, 1.6, 1.6, 'D83A3A')
    for sx in (-1, 1):
        k.at(sx * 6, 8, 3, 0.9, 5, 0.9, '4E7A2C', rot=('z', sx * 20))


@shell('frost_bear', 'bear')
def frost_bear(k):
    """A polar bear grown over with frost: blue ice crystals along the spine and shoulders and an icicle mane at the neck."""
    for i, z in enumerate((-6, -2, 2, 6)):
        h = 8 - abs(i - 1.5) * 1.6
        k.spike(0, 22, z, h, 4, 'A8DCF2')
        k.spike(0, 22, z, h * 0.6, 2.4, 'E8FAFF')
    for sx in (-1, 1):
        k.spike(sx * 5, 21, 8, 7, 3, 'A8DCF2')
        k.spike(sx * 3.4, 21, 11, 5, 2.4, 'E8FAFF')
        k.at(sx * 4.4, 19.6, -10, 2, 4, 2, 'C4E6F4')
    k.at(0, 21.4, 8.4, 11, 2, 4.4, 'E8FAFF')


@wolf('wild_wolf')
def wild_wolf(s):
    """A rift wolf with moss and leaves growing in its coat: dark green-brown fur, a lighter belly, a leaf collar."""
    s.ramp('fur', ['7C7A58', '5C5A3E', '403E2C', '262619'], 'FfKk')
    s.ramp('leaf', ['B8DC5A', '78AE3A', '4A7A28'], 'Lgm')
    s.dot('E', 'F2E070')
    s.cover('fur')
    s.mane.shade('leaf')
    s.mane.tile(['gL_m', '_Lm_', 'mL_g', '_mL_'], 0, 6, 'rflb')
    s.body.shade('fur', 1)
    s.head.rect('f', 1, 2, 2, 3, 'E').rect('f', 4, 2, 5, 3, 'E')
    s.leg.rect('f', 0, 5, 2, 8, 'K')
    s.tail.shade('leaf', rows=(4, 8))


@shell('curse_totem', 'golem', lift=32)
def curse_totem(k):
    """A totem the Crone planted: a plum-dark pole of three stacked carved faces over the golem, glyphs glowing violet."""
    k.at(0, 38, 0, 8, 6, 8, '4A2A5A')
    for i, y in enumerate((44, 50, 56)):
        k.at(0, y, 0, 9 - i, 6, 9 - i, ['5C3470', '4A2A5A', '6E4086'][i])
        k.at(-1.8, y + 0.6, 4.6 - i / 2, 1.8, 1.4, 0.8, 'D88CFF', glow=True)
        k.at(1.8, y + 0.6, 4.6 - i / 2, 1.8, 1.4, 0.8, 'D88CFF', glow=True)
        k.at(0, y - 1.4, 4.6 - i / 2, 3.4, 1, 0.8, '1E1026')
    k.at(0, 60.6, 0, 6, 3, 6, '7A52A0')
    k.mirrored(4, 58, 0, 9, 60.6, 1.6, '7A52A0', rot=('z', -30))
    k.spike(0, 61, 0, 3, 3.4, 'D88CFF', glow=True)


@humanoid('hoarfrost_matron')
def hoarfrost_matron(s):
    """The Hoarfrost Matron: a stray queen in a white fur robe over deep blue, hung with ice, under a tall crown of icicles."""
    s.ramp('robe', ['5A86C0', '3C62A0', '284682', '182C58'], 'CcKk')
    s.ramp('fur', ['FFFFFF', 'E4F0FA', 'B4CCE0'], 'Ffg')
    s.ramp('bone', ['F0F8FC', 'C4DCE8', '84A4BC'], 'Bbn')
    s.dot('E', '7FF4FF')
    s.dot('G', 'FFE890')
    s.cover('robe')
    s.head.shade('bone')
    s.head.rect('f', 1, 3, 3, 4, 'E').rect('f', 5, 3, 7, 4, 'E').rect('f', 3, 5, 5, 6, 'n')
    s.body.rect('f', 0, 0, 8, 4, 'F').rect('b', 0, 0, 8, 4, 'F').rect('r', 0, 0, 4, 4, 'F').rect('l', 0, 0, 4, 4, 'F')
    s.body.notch('f', 't', [0, 1, 0, 0, 0, 0, 1, 0])
    s.body.rect('f', 3, 4, 5, 12, 'F')
    s.body.dots('f', 'G', (4, 6), (4, 9))
    s.arm.rect('f', 0, 0, 4, 2, 'F').rect('r', 0, 0, 4, 2, 'F').rect('l', 0, 0, 4, 2, 'F').rect('b', 0, 0, 4, 2, 'F')
    s.arm.rect('f', 0, 9, 4, 12, 'F').rect('r', 0, 9, 4, 12, 'F').rect('l', 0, 9, 4, 12, 'F').rect('b', 0, 9, 4, 12, 'F')
    s.waist.rect('f', 0, 0, 8, 2, 'F')
    s.waist.notch('f', 'b', [3, 0, 2, 0, 0, 2, 0, 3])
    s.leg.rect('f', 0, 10, 4, 12, 'F')
    s.foot.shade('fur', rows=(7, 12))
    k = s.kit
    k.at(0, 4.4, 0, 9.4, 1.4, 9.4, 'C4DCE8')
    for x, h in ((-3.6, 4), (-1.8, 6.4), (0, 9), (1.8, 6.4), (3.6, 4)):
        k.spike(x, 5, 0, h, 1.8, 'F0F8FC', steps=4)
    k.at(0, 5.4, 4.6, 2, 2, 0.8, '7FF4FF', glow=True)
    for sx in (-1, 1):
        k.at(sx * 5.2, 1.4, 0, 1.4, 5.6, 6, 'E4F0FA')


def limb(k, x, y, z, parts, side=1, glow=False):
    """A branch as a chain of beams in the x and y plane. Each part is (length, lean, thickness, tone): lean is degrees out from
    upright, away from the middle on the given side. Returns the joints, the start first, so tines can grow from them."""
    joints = [(x, y)]
    for length, lean, thick, tone in parts:
        a = math.radians(lean)
        dx, dy = math.sin(a) * side, math.cos(a)
        k.at(x + dx * length / 2, y + dy * length / 2, z, thick, length + thick * 0.4, thick, tone, glow, rot=('z', side * lean))
        x, y = x + dx * length, y + dy * length
        joints.append((x, y))
    return joints


@shell('briar_stag', 'goat', lift=16)
def briar_stag(k):
    """The Briar Stag: a goat under a mantle of moss with a ridge of thorns, bearing a great rack of briar that grows out of a
    hump on its shoulders. The canes thin and pale towards the tips, fork forward and back, and carry thorns, leaves and blossom
    with a lit heart. Nothing sits on the head or the legs, which move under a shell that does not."""
    dark, bark, pale, tip = '33200F', '4A3220', '6B4A2E', '8A6A44'
    moss_d, moss, leaf, bright = '2F4A1E', '4E7A2C', '6AA03A', '94CC58'
    thorn, petal, heart, sap = '24160A', 'F8F0F0', 'F2B8C6', 'B6FF6A'

    # The mantle: three layers of moss over the back, lighter on top, ragged at the edges
    k.at(0, 18.5, 0, 11.6, 1.2, 19.6, moss_d)
    k.at(0, 19.3, 0.4, 9.6, 1, 16.4, moss)
    k.at(0, 19.9, 1, 6.4, 0.8, 11.6, leaf)
    for x, z, w, d in ((-3.4, -6.6, 2.2, 2.6), (3, -3, 2.6, 2.2), (-2.6, 3.6, 2, 3), (3.6, 5.6, 1.8, 2.4), (0.4, -8.4, 2.4, 1.6)):
        k.at(x, 20.3, z, w, 0.6, d, bright)
    # Vines hanging down the flanks, each its own length
    for side in (-1, 1):
        for i, (z, drop) in enumerate(((-8, 5), (-5.6, 8), (-3, 4.4), (-0.6, 7), (2, 5.4), (4.6, 8.6), (7.2, 4.8))):
            tone = (moss_d, moss, leaf)[i % 3]
            k.at(side * 5.7, 18.4 - drop / 2, z, 1, drop, 1.6, tone)
            k.at(side * 5.9, 18.4 - drop, z, 1.3, 1.3, 1.3, bright if i % 2 else leaf)
        k.at(side * 5.9, 12.4, -5.6, 1.5, 1.5, 1.5, petal)
        k.at(side * 6.2, 12.4, -5.6, 1, 0.8, 0.8, heart, glow=True)
    # A ridge of thorns along the spine, taller towards the shoulders, with sap alight between them
    for i, z in enumerate((-8, -5, -2, 1, 4)):
        height = 3 + i * 0.7
        k.spike(0, 20.2, z, height, 2, dark, axis='y', steps=3)
        k.at(0, 20.2 + height, z, 0.5, 0.9, 0.5, tip)
        if i < 4:
            k.at(0, 20.7, z + 1.5, 0.9, 0.9, 0.9, sap, glow=True)
    # A trailing cane off the rump
    k.at(0, 18, -11, 1.6, 1.6, 4, bark, rot=('x', 20))
    k.at(0, 16.4, -14, 1.2, 1.2, 4, pale, rot=('x', 38))
    k.at(0, 14.6, -16.2, 1.8, 1.8, 1.8, petal)
    k.at(0, 14.6, -17, 0.9, 0.9, 0.6, heart, glow=True)
    # Moss hanging at the chest
    for x, drop in ((-2.4, 4), (-0.8, 6.4), (0.9, 5), (2.5, 3.6)):
        k.at(x, 12 - drop / 2, 9.6, 1.3, drop, 1, moss if x < 0 else moss_d)
    k.at(0, 12.4, 9.5, 7, 1.4, 1.4, leaf)

    # The hump the rack grows from, with the heartwood showing through it
    k.at(0, 20.6, 7, 8.4, 2.6, 5.4, moss_d)
    k.at(0, 21.9, 7, 6.2, 1.6, 4.2, moss)
    k.at(0, 22.9, 7, 3.4, 1.2, 2.8, bark)
    k.at(0, 22.4, 9.4, 2, 1.6, 0.8, sap, glow=True)

    for side in (-1, 1):
        # The main beam: thick and dark at the root, thin and pale at the tip, sweeping up and out
        beam = limb(k, side * 1.6, 22.6, 7, ((6, 12, 2.6, dark), (6, 26, 2.2, bark), (6, 44, 1.8, bark), (5.4, 62, 1.5, pale), (4.6, 78, 1.2, tip)), side)
        # Tines off the beam, standing nearer upright than it does
        ends = []
        for joint, parts, z in ((1, ((5, 2, 1.5, bark), (3.6, -8, 1.1, pale)), 7), (2, ((5.6, 14, 1.4, bark), (3.6, 4, 1, tip)), 7),
                                (3, ((5, 30, 1.2, pale), (3, 16, 0.9, tip)), 7), (4, ((4, 44, 1, tip),), 7)):
            x, y = beam[joint]
            ends.append(limb(k, x, y, z, parts, side)[-1])
        ends.append(beam[-1])
        # Two brow tines that reach forward over the head, and one that sweeps back
        x, y = beam[1]
        k.at(x, y + 1.4, 10, 1.3, 1.3, 6.4, bark, rot=('x', -24))
        k.at(x, y + 3.2, 13.4, 1, 1, 3.6, tip, rot=('x', -44))
        x, y = beam[2]
        k.at(x, y + 1, 4, 1.2, 1.2, 5.6, pale, rot=('x', 26))
        ends.append((x, y + 2.6))
        # Thorns down the beam, leaves at the forks and blossom at the tips
        for i, (x, y) in enumerate(beam[1:-1]):
            k.spike(x, y - 0.4, 7, 2.4, 1.1, thorn, axis='z', sign=1, steps=2)
            k.spike(x, y - 0.4, 7, 2.4, 1.1, thorn, axis='z', sign=-1, steps=2)
            k.at(x + side * 0.9, y + 0.9, 7.9, 1.7, 1.1, 1.7, (leaf, bright, moss)[i % 3])
            k.at(x - side * 0.7, y + 1.3, 6.1, 1.3, 0.9, 1.5, (moss, leaf, bright)[i % 3])
        for i, (x, y) in enumerate(ends):
            if i % 2 == 0:
                k.at(x, y + 0.6, 7, 2.2, 2.2, 2.2, petal)
                k.at(x, y + 0.6, 8.2, 1, 1, 0.5, heart, glow=True)
                k.at(x - side * 1.3, y - 0.3, 7, 1.2, 0.8, 1.4, bright)
            else:
                k.at(x, y + 0.4, 7, 1.5, 1.5, 1.5, bright)
                k.at(x + side * 0.9, y + 0.2, 7.6, 1.1, 0.9, 1.1, leaf)


@humanoid('hourkeeper')
def hourkeeper(s):
    """The Hourkeeper: a husk in the robe of a clockmaker, linen with a brass hourglass over the heart and a ring of brass for a halo."""
    s.ramp('linen', ['EDE0BC', 'CDBB8C', 'A08C5C', '70603A'], 'LlKk')
    s.ramp('brass', ['FFE890', 'E0B038', 'A07820', '684C10'], 'PpQq')
    s.ramp('sand', ['F4D88A', 'D8A850', 'A87428'], 'Ttu')
    s.ramp('skin', ['C4B090', '988462', '6A5A40'], 'Sdn')
    s.dot('B', '78E8FF')
    s.cover('linen')
    s.head.shade('skin')
    s.head.rect('f', 0, 0, 8, 2, 'P').rect('f', 1, 3, 3, 4, 'B').rect('f', 5, 3, 7, 4, 'B').rect('f', 3, 5, 5, 6, 'd')
    s.body.rect('f', 0, 0, 1, 12, 'P').rect('f', 7, 0, 8, 12, 'P')
    s.body.map('f', ['__PPPP__', '___pp___', '____P___', '___TT___', '__TttT__', '_TTttTT_', '_PPPPPP_'], 0, 2)
    s.arm.rect('f', 0, 0, 4, 2, 'P').rect('r', 0, 0, 4, 2, 'P').rect('l', 0, 0, 4, 2, 'P').rect('b', 0, 0, 4, 2, 'P')
    s.arm.rect('f', 0, 9, 4, 12, 'S')
    s.waist.rect('f', 0, 0, 8, 2, 'p')
    s.leg.bands('linen', (0, 12), step=4)
    s.foot.shade('brass', rows=(9, 12))
    k = s.kit
    k.ring(8.4, 5.2, 1, 1.2, 'FFE890', segs=8, glow=True)
    k.ring(8.4, 5.2, 0.6, 1.8, 'A07820', segs=8)
    k.at(0, 4.4, 0, 9.4, 1.2, 9.4, 'E0B038')
    for x in (-4, 4):
        k.at(x, 5.4, 0, 1, 1.6, 1, 'A07820')
    k.at(0, 7.4, -5.2, 2, 5, 0.8, 'D8A850')
    k.at(0, 7.4, -5.6, 3.6, 0.8, 0.8, 'A07820')


@humanoid('brinehulk')
def brinehulk(s):
    """The Brinehulk: a drowned giant crusted in barnacles and sea-green rust, an anchor chain across the chest, and a crown of barnacle shell."""
    s.ramp('hull', ['6E8C7A', '4C6A5E', '344C44', '1E2E2A'], 'HhKk')
    s.ramp('barn', ['F0EAD8', 'C8C0A8', '8E8670'], 'Bbn')
    s.ramp('iron', ['9AA0A4', '6A7074', '40454A'], 'Iim')
    s.ramp('rust', ['C8743A', '965226', '63361A'], 'Rrt')
    s.dot('Y', 'FFF080')
    s.cover('hull')
    s.head.shade('hull')
    s.head.rect('f', 1, 3, 3, 4, 'Y').rect('f', 5, 3, 7, 4, 'Y').rect('f', 2, 5, 6, 7, 'K')
    for part in (s.body, s.arm, s.leg, s.waist, s.head):
        for face in 'rflb':
            fw, fh = part.size(face)
            for (x, y) in ((1, 1), (5, 2), (3, 5), (6, 7), (2, 9), (0, 3), (4, 10)):
                if x < fw and y < fh and not (part is s.head and face == 'f' and y in (3, 4, 5, 6)):
                    part.put(face, x, y, 'B' if (x + y) % 2 else 'b')
    s.body.line('f', 0, 1, 7, 8, 'I').line('f', 0, 2, 7, 9, 'i')
    s.body.dots('f', 'R', (2, 3), (4, 5), (6, 7))
    s.arm.rect('f', 0, 8, 4, 10, 'I').rect('r', 0, 8, 4, 10, 'i').rect('l', 0, 8, 4, 10, 'i').rect('b', 0, 8, 4, 10, 'i')
    s.foot.shade('rust', rows=(8, 12))
    k = s.kit
    k.at(0, 4.4, 0, 9.4, 1.6, 9.4, '4C6A5E')
    for x, z, h in ((-3, 3, 3.6), (0, 0, 5), (3, -2, 3.4), (-2.4, -3, 2.6), (3.4, 3, 2.8)):
        k.at(x, 5.2 + h / 2, z, 2.6, h, 2.6, 'F0EAD8')
        k.at(x, 5.4 + h, z, 1.4, 0.8, 1.4, 'C8C0A8')
    k.at(0, 3, 5, 5, 1.4, 0.8, '9AA0A4')


@shell('cinder_matriarch', 'blaze', lift=16)
def cinder_matriarch(k):
    """The Cinder Matriarch: a blaze with a crown of seven tall flame horns round a bright core, and a skirt of ember plates below."""
    for i in range(7):
        a = math.radians(i * 360 / 7)
        x, z = 6 * math.cos(a), 6 * math.sin(a)
        k.spike(x, 26, z, 10 + (i % 2) * 3, 3.2, 'C8381A', steps=4)
        k.spike(x, 31, z, 6 + (i % 2) * 3, 2, 'FFC040', steps=3, glow=True)
    k.ring(25, 6.6, 2, 3.2, '2A2428', segs=8)
    k.at(0, 28, 0, 5, 5, 5, 'FFE890', glow=True)
    k.ring(10, 10, 1.6, 4, 'FF7A24', segs=8, glow=True)
    k.ring(7, 8, 1.6, 4, '8A2410', segs=8)
    for sx in (-1, 1):
        k.at(sx * 9, 20, 0, 1.6, 8, 1.6, '2A2428', rot=('z', sx * 20))


@shell('mirelight_crone', 'biped', lift=24)
def mirelight_crone(k):
    """The Mirelight Crone: a witch under a wide brim of bog moss, crowned with a crooked rack of black branches that carry
    caged lanterns of green marsh fire and shelves of fungus. A veil of moss hangs all round the brim, a shawl of it lies on
    her shoulders and three marsh lights drift about her."""
    black, branch, twig = '1A120E', '2B1F18', '4A3A2A'
    moss_d, moss, moss_l, pale = '2E3A24', '4F6B34', '6E8F44', '9DB86A'
    cage, fire, core, cap, gill = '2A2A30', '8CF05A', 'D8FFB0', 'B0603A', 'E8D2B0'

    # The brim: two layers, ragged, lighter on top
    k.at(0, 35.8, 0, 15, 1.2, 15, moss_d)
    k.at(0, 36.7, 0, 12, 0.9, 12, moss)
    k.at(0, 37.4, 0, 6, 1.4, 6, moss_l)
    for x, z in ((-5, 4), (4.6, -4.6), (-3.6, -5), (5, 3.6)):
        k.at(x, 37.3, z, 2.2, 0.6, 2.2, pale)
    # The veil: strands all round the brim, none the same length
    drops = (7, 11, 5, 9, 12.5, 6, 10, 8, 13, 5.5, 9.5, 7.5)
    for i, drop in enumerate(drops):
        a = 2 * math.pi * i / len(drops)
        x, z = 6.9 * math.cos(a), 6.9 * math.sin(a)
        if z > 4.5:
            # Open at the front, where her face is: these are cut short.
            drop = min(drop, 3)
        tone = (moss_d, moss, moss_l)[i % 3]
        k.at(x, 35.2 - drop / 2, z, 1.4, drop, 1.4, tone)
        k.at(x, 35.2 - drop, z, 1.7, 1.2, 1.7, pale if i % 4 == 0 else moss_l)

    # The rack: a tall crooked side and a short broken one
    tall = limb(k, 2.4, 37.6, 0, ((6, 10, 2, black), (5.2, 30, 1.7, branch), (5, 54, 1.4, branch), (4, 74, 1.1, twig)), 1)
    limb(k, tall[1][0], tall[1][1], 0, ((4.2, -18, 1.3, branch), (2.8, 6, 1, twig)), 1)
    limb(k, tall[2][0], tall[2][1], 0, ((3.6, 12, 1.2, branch), (2.4, 34, 0.9, twig)), 1)
    limb(k, tall[3][0], tall[3][1], 0, ((3.4, 30, 0.9, twig),), 1)
    short = limb(k, -2.4, 37.6, 0, ((6, 16, 1.9, black), (5, 44, 1.5, branch), (3.6, 70, 1.1, twig)), -1)
    limb(k, short[1][0], short[1][1], 0, ((4.4, -6, 1.2, branch), (2.6, 20, 0.9, twig)), -1)
    k.at(short[1][0], short[1][1] + 1, -2.6, 1.1, 1.1, 4.6, branch, rot=('x', 26))
    k.at(tall[1][0], tall[1][1] + 1, 2.8, 1.1, 1.1, 5, branch, rot=('x', -22))
    # Shelves of fungus on the tall side
    for (x, y), w in ((tall[1], 3.4), (tall[2], 2.8)):
        k.at(x + 1.4, y - 1.2, 0.8, w, 0.7, w, cap)
        k.at(x + 1.4, y - 1.7, 0.8, w - 0.8, 0.4, w - 0.8, gill)
    # Lanterns of marsh fire hung from the rack on cords, each at its own height
    for (x, y), cord in ((tall[2], 5), (tall[4], 8.5), (short[2], 4), (short[3], 7.5)):
        k.at(x, y - cord / 2, 0, 0.5, cord, 0.5, twig)
        top = y - cord
        k.at(x, top - 0.3, 0, 2.6, 0.6, 2.6, cage)
        k.at(x, top - 3.3, 0, 2.6, 0.6, 2.6, cage)
        for cx, cz in ((-1.1, -1.1), (1.1, -1.1), (-1.1, 1.1), (1.1, 1.1)):
            k.at(x + cx, top - 1.8, cz, 0.4, 2.6, 0.4, cage)
        k.at(x, top - 1.8, 0, 1.7, 2.2, 1.7, fire, glow=True)
        k.at(x, top - 1.8, 0, 0.9, 1.2, 0.9, core, glow=True)

    # A shawl of moss over the shoulders, a string of lit spores at the throat
    k.at(0, 24.4, 0, 17.4, 1.6, 6.4, moss_d)
    k.at(0, 23.2, -1.6, 15, 2.2, 3.2, moss)
    for x, drop in ((-7.6, 5), (-5, 3.4), (5.2, 4.2), (7.8, 6)):
        k.at(x, 22.6 - drop / 2, -2.6, 1.6, drop, 1.2, moss_l if x < 0 else moss)
    for x in (-2.6, -0.9, 0.9, 2.6):
        k.at(x, 23.4 - abs(x) * 0.25, 2.5, 1, 1, 0.7, fire, glow=True)
    # Three marsh lights adrift about her
    for x, y, z, r in ((-11.5, 29, 5, 2), (12.5, 20, -3, 1.6), (-9, 14, -6, 1.3)):
        k.at(x, y, z, r, r, r, fire, glow=True)
        k.at(x, y, z, r * 0.5, r * 0.5, r * 0.5, core, glow=True)
        k.at(x, y - r * 0.9, z, r * 0.5, r * 0.7, r * 0.5, pale, glow=True)


@humanoid('rift_anchor')
def rift_anchor(s):
    """A Rift Anchor: a zombie fused to a stone of the rift, dark obsidian plate with violet glyph lines and a floating crystal spire."""
    s.ramp('stone', ['5A4A78', '3E2F5C', '2A2042', '181228'], 'SsKk')
    s.ramp('glow', ['F0D8FF', 'C088FF', '8A4AE0'], 'Ggh')
    s.cover('stone')
    s.head.rect('f', 1, 3, 3, 4, 'G').rect('f', 5, 3, 7, 4, 'G').rect('f', 2, 5, 6, 6, 'h')
    s.body.map('f', ['___gg___', '__g__g__', '_g_GG_g_', '__g__g__', '___gg___', '__g__g__', '___gg___'], 0, 2)
    s.arm.line('f', 0, 0, 3, 11, 'g').line('r', 0, 1, 3, 9, 'h')
    s.leg.line('f', 3, 0, 0, 11, 'g')
    s.waist.rect('f', 3, 0, 5, 12, 'g')
    s.waist.map('f', ['g______g', '_g____g_', '__g__g__'], 0, 1)
    s.leg.map('f', ['_h__', 'hgh_', '_h__'], 0, 6)
    s.foot.shade('glow', rows=(10, 12))
    k = s.kit
    k.spike(0, 6, 0, 8.6, 4.4, 'C088FF', steps=4, glow=True)
    for sx in (-1, 1):
        k.spike(sx * 3.4, 4.6, 1, 7, 2.6, '8A4AE0', steps=3, glow=True)
        k.spike(sx * 3.4, 4.6, -2.4, 5, 2.2, '8A4AE0', steps=3, glow=True)
    k.at(0, 3.4, 0, 9.4, 2.6, 9.4, '2A2042')


@shell('rift_mirror', 'enderman', lift=16)
def rift_mirror(k):
    """The Riftwalker's mirror: pale violet glass panes hanging round an enderman, set at angles, with a bright edge."""
    for i in range(6):
        a = math.radians(i * 60 + 20)
        x, z = 11 * math.cos(a), 11 * math.sin(a)
        h = 12 + (i % 3) * 4
        k.at(x, 18 + (i % 2) * 6, z, 0.8, h, 7, 'D8C8F8', rot=('y', -math.degrees(a)), glow=(i % 2 == 0))
        k.at(x, 18 + (i % 2) * 6 + h / 2 + 0.4, z, 1.2, 0.8, 7.4, 'FFFFFF', rot=('y', -math.degrees(a)))
    k.at(0, 36, 0, 6, 1, 6, 'B090F0', glow=True)
    k.ring(3, 9, 1, 1.6, 'B090F0', segs=8, glow=True)
