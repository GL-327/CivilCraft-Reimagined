"""Copy 12, Worn Through: a skin of worn felt over nothing, held shut with red thread. Faded lilac light, patch colours and pins."""

from copykit import *  # noqa: F401,F403

c = Copy('12')
c.world(sky=0xC4B4D4, fog=0xE8DCE8, clouds=0xF4ECF4, cloud_height=300, sunlight=0xFFF0F4, light=0x141018, music='minecraft:music.game', particle='white_ash', chance=0.003)
c.biome('threadbare', grass=0xA4AC78, foliage=0x8C9A64, water=0x6A7A9A, sky=0xC4B4D4, fog=0xE8DCE8, particle='white_ash', chance=0.004)
c.biome('sandcloth', grass=0xD8C07A, foliage=0xB8A060, water=0x5A8AB0, sky=0xE4C8A8, fog=0xF4E4CC, particle='white_ash', chance=0.002, temp=1.4)
c.biome('frostcloth', grass=0x9CB8C0, foliage=0x7C9CA4, water=0x4A6A9C, sky=0xB8C8E4, fog=0xEEF4FC, particle='snowflake', chance=0.01, temp=-0.4)
c.biome('mosscloth', grass=0x5AA048, foliage=0x4A8A38, water=0x3A6A5A, sky=0xA8C4B0, fog=0xD4E4D4, particle='spore_blossom_air', chance=0.004)
c.biome('embercloth', grass=0xA04838, foliage=0x8A3428, water=0x8A4A4A, sky=0xD49C94, fog=0xE8B8B0, particle='crimson_spore', chance=0.01)

c.ground('worn_felt', 'weave', 0xA89880, accent=0x7A6A58, second=0xC8B8A0)
c.ground('seam_thread', 'lines', 0xC04A5A, accent=0x8A2A3A, second=0xE87888)
c.ground('lint', 'bubbles', 0xE8E2EA, accent=0xC4BCCC)
c.ore('threadiron', 0xA8B0BC, 'wire', 'curl', 'coil', host='worn_felt')
c.ore('patchstone', 0x9A72A8, 'cube', 'block', 'plate', host='worn_felt')
c.ore('needlelight', 0xE8F8FF, 'shard', 'shards', 'rod')
c.ore('frayed_gold', 0xE8C050, 'flake', 'flakes', 'star')
c.icon('pattern_piece', 0xE8DCC0, ['', '...2222222222', '..21111111112', '..21k1k1k1k13', '..2k1111111k3', '..21111111113', '..2k11rr111k3', '..2111rr11113', '..2k1111111k3', '..21111111113', '..21k1k1k1k3', '..2111111113', '...33333333', '..s.s', '.s...s'],
       k=0x5A4A6A, r=0xC04A5A, s=0x9AA4B0)
c.food('pin_money_bun', 'loaf', 0xE0B070, a=0xF8E0A8, b=0x9A6A34)
c.food('spool_soup', 'bowl', 0xE8D8A8, a=0xF4E8C0, b=0xC04A5A, c=0x7A9A4A)

iron = c.mat('c12_threadiron', 'metal', 0xA8B0BC)
patch = c.mat('c12_patch', 'cloth', 0x9A72A8)
light = c.mat('c12_needlelight', 'crystal', 0xE8F8FF)
gold = c.mat('c12_frayed_gold', 'metal', 0xE8C050)
thread = c.mat('c12_thread', 'cloth', 0xC04A5A)
felt = c.mat('c12_felt', 'cloth', 0xA89880)


@model('last_needle', grip=(8, 3), motion='polearm')
def last_needle(m):
    """A sewing needle as long as a man, the eye at the bottom with the thread still through it and wound up the shaft."""
    m.box(6.9, -9, 6.9, 9.1, 24, 9.1, iron)
    m.spike(8, 24, 8, 31.5, 2.2, iron, depth=2.0)
    m.ring(8, -12, 2.2, 1.1, 1.8, iron, segs=10)
    m.box(7.5, -13.4, 7.5, 8.5, -10.6, 8.5, light, glow=True)
    m.ribbon([(7.6, -12.4), (3, -10), (4, -4), (10.6, 2), (11.4, 8), (5.6, 12), (7.6, 16)], 0.9, 0.7, 1.4, thread)
    for y in (-6, -3, 0, 3):
        m.box(6.8, y, 6.8, 9.2, y + 0.8, 9.2, thread)
    m.box(7.5, 18, 6.9, 8.5, 22, 9.1, gold)


@model('seam_ripper', grip=(8, 2), motion='dagger')
def seam_ripper(m):
    """A seam ripper: a fork with one long prong and one short one with a red ball on it, made big enough to fight with."""
    haft(m, -4, 6, 2.0, patch, gold, [(-3, -2), (3, 4)])
    m.box(7.3, 6, 7.4, 8.7, 10, 8.6, gold)
    m.ribbon([(8, 10), (8.6, 14), (9.8, 18), (9.2, 21)], 1.6, 0.6, 1.0, iron)
    m.ribbon([(7.6, 10), (6.4, 13), (5.4, 15)], 1.4, 0.8, 1.0, iron)
    m.box(4.2, 14.6, 7.0, 6.4, 16.8, 9.0, thread)
    m.box(7.4, 7, 7.3, 8.6, 9, 8.7, light, glow=True)


@model('thimble_mace', grip=(8, 0), motion='hammer')
def thimble_mace(m):
    """A thimble as big as a bucket, on a handle. It is dented all over in neat rows."""
    haft(m, -8, 12, 1.8, 'wood_dark_oak', thread, [(-7, -5), (4, 5)])
    m.cone(8, 12, 24, 5.4, 4.2, gold, steps=5)
    m.cone(8, 24, 26, 4.2, 3.2, gold, steps=2)
    for y in (14.5, 17.5, 20.5):
        for x in (4.2, 6.6, 9.4, 11.8):
            m.box(x - 0.5, y - 0.5, 2.2, x + 0.5, y + 0.5, 2.8, 'brass')
    m.box(2.4, 12, 2.4, 13.6, 13.2, 13.6, iron)
    m.box(7, 26, 7, 9, 27, 9, light, glow=True)


@model('pinking_shears', grip=(8, 0), motion='axe')
def pinking_shears(m):
    """One blade of a pair of pinking shears, with its zigzag edge for an axe's edge and the ring of the handle for a grip."""
    haft(m, -8, 16, 1.7, 'dark_iron', patch, [(-7, -5), (6, 7)])
    m.ring(8, -10, 2.6, 1.2, 1.2, thread)
    m.box(6.6, 15, 6.6, 9.4, 18, 9.4, 'dark_iron')
    m.box(9.4, 13, 7.4, 14.4, 25, 8.6, iron)
    m.teeth(14.4, 13, 14.4, 25, 6, 1.8, iron, side=1, depth=1.2)
    m.box(9.4, 14.6, 7.2, 10.8, 23.4, 8.8, gold)
    m.box(7.4, 16, 6.4, 8.6, 17.2, 9.6, light, glow=True)


@model('spool_staff', grip=(8, 2), motion='staff')
def spool_staff(m):
    """An empty cotton reel on a long pin. The thread that came off it is wound round the shaft to the hand."""
    haft(m, -9, 18, 1.5, 'wood_birch', thread, [(-8, -6), (0, 1), (6, 7), (12, 13)])
    m.cone(8, 18, 19.4, 5.2, 5.2, 'wood_birch', steps=1)
    m.cone(8, 19.4, 26, 3, 3, thread, steps=1)
    m.cone(8, 21, 23, 3.4, 3.4, patch, steps=1)
    m.cone(8, 26, 27.4, 5.2, 5.2, 'wood_birch', steps=1)
    m.box(7.2, 27.4, 7.2, 8.8, 31, 8.8, iron)
    m.box(7.4, 22.6, 4.4, 8.6, 23.8, 5, light, glow=True)


pickaxe('unpicking_pick', iron, 'wood_birch', thread, accent=light, length=22, style='curved')
toolaxe('bias_axe', gold, 'wood_dark_oak', patch, accent=thread, length=21, style='broad')
shovel('lint_scoop', 'white_wool', 'wood_birch', thread, length=24, style='scoop')
hoe('hemming_hoe', iron, 'wood_birch', patch, length=24, style='sickle')
fishing_rod('spool_rod', 'wood_birch', thread, gold, glow=light, length=34, style='reel')


@model('loose_thread', kind='block')
def loose_thread(m):
    m.cone(8, 1, 2, 3.6, 3.6, 'wood_birch', steps=1)
    m.cone(8, 2, 6, 2.6, 2.6, thread, steps=1)
    m.cone(8, 6, 7, 3.6, 3.6, 'wood_birch', steps=1)
    m.ribbon([(10.4, 4), (13, 3), (14, 1.4)], 0.7, 0.6, 0.7, thread)
    m.box(13, 1, 4, 14, 1.6, 13, thread)
    m.box(7.4, 6.6, 7.4, 8.6, 7.4, 8.6, light, glow=True)


@model('lucky_pin', kind='block')
def lucky_pin(m):
    m.bar(3, 2, 12, 11, 0.6, 0.6, iron)
    m.box(10.6, 9.6, 6.6, 13.4, 12.4, 9.4, thread)
    m.box(11.4, 10.4, 6.4, 12.6, 11.6, 6.8, light, glow=True)
    m.box(2, 1, 6, 5, 1.4, 10, felt)


@model('last_reel', kind='block')
def last_reel(m):
    m.cone(8, 1, 2.4, 5.6, 5.6, 'wood_spruce', steps=1)
    m.cone(8, 2.4, 9, 2.4, 2.4, 'wood_spruce', steps=1)
    m.cone(8, 4, 5.4, 2.9, 2.9, thread, steps=1)
    m.cone(8, 9, 10.4, 5.6, 5.6, 'wood_spruce', steps=1)
    m.box(7.4, 10.4, 7.4, 8.6, 11, 8.6, light, glow=True)
    m.ribbon([(10.8, 4.6), (13.2, 3.4), (14.4, 1.2)], 0.6, 0.5, 0.6, thread)


icons('patchwork', main=patch, trim=thread, dark='coal', accent=gold, lit=light, helm='cap', face='open', top='crest', arms='sleeves', front='face', legs='kilt', boots='shoes')


@armor('patchwork')
def patchwork(s):
    """A robe cut from a dozen other garments, every square a different cloth and every seam sewn in red, long skirts with a
    hem that has come down, darned slippers and round the neck a stiff collar stuck all over with pins."""
    s.ramp('lilac', ['D8B8E8', 'A884BC', '765488', '4A3058'], 'PpqQ')
    s.ramp('ochre', ['F4D488', 'D8A848', '9A7020'], 'OoU')
    s.ramp('teal', ['8AD0C8', '4C9A94', '2A5C5A'], 'TtV')
    s.ramp('rose', ['F4A8A8', 'D06A6A', '8A3A3A'], 'RrX')
    s.ramp('thread', ['F07888', 'C04A5A', '7A2232'], 'SsZ')
    s.ramp('felt', ['D8C8B0', 'A89880', '6E604E'], 'FfN')
    s.ramp('steel', ['FFFFFF', 'C8D0DC', '7C8494'], 'WwI')
    s.dot('G', 0xFFE070)
    s.dot('B', 0x4A7AE0)
    h = s.head
    # A kerchief of two patches tied over the hair, and the face left open.
    h.map('t', ['PPPpOOOo', 'PppqOooU', 'pppqoooU', 'qqqQUUUU', 'TTTtRRRr', 'TttVRrrX', 'tttVrrrX', 'VVVVXXXX'])
    h.map('f', ['PpPpOoOo', 'sSsSsSsS', '........', '........', '........', '........', '........', '........'])
    h.map('r', ['pqpqoUoU', 'qSqSUsUs', 'Tt......', 'tV......', 'V.......', '........', '........', '........'])
    h.map('l', ['oUoUpqpq', 'sUsUqSqS', '......tT', '......Vt', '.......V', '........', '........', '........'])
    h.map('b', ['RrRrTtTt', 'rXrXtVtV', 'RrRrTtTt', 'XXSsVV..', '..sS....', '........', '........', '........'])
    # The collar of pins, standing out round the neck.
    for face in 'frlb':
        pins = ('G......B', 'W......W') if face == 'f' else ('G.B.G.B.', 'W.W.W.W.') if face == 'b' else ('.G.B.G.B', '.W.W.W.W')
        s.hat.map(face, ['........'] * 4 + list(pins) + ['FfFfFfFf', 'NFNFNFNF'])
    b = s.body
    b.map('f', ['PpqsOoUs', 'pPqsoOUs', 'qqqsUUUs', 'ssssssss', 'TtVsRrXs', 'tTVsrRXs', 'VVVsXXXs', 'ssSSssSS', 'OoUsPpqs', 'oOUsqpPs', 'UUUsqqQs', 'ZsZsZsZs'])
    b.map('b', ['RrXsTtVs', 'rRXstTVs', 'XXXsVVVs', 'ssssssss', 'FfNZZZfN', 'fFZfFfZN', 'NZfFFfFZ', 'fZNfFNZf', 'PpqZZZqs', 'pPqqpPqs', 'qqqsQQQs', 'ZsZsZsZs'])
    b.notch('f', 'b', [0, 1, 0, 0, 1, 0, 0, 1])
    a = s.arm
    for face in 'frbl':
        a.map(face, ['TtTV', 'tTtV', 'VVVV', 'ssss', 'OoOU', 'oOoU', 'UUUU', 'ssss', 'RrRX', 'rRrX', 'XsXs', '.s..'])
    a.map('t', ['TTtt', 'TttV', 'tttV', 'VVVV'])
    w = s.waist
    w.map('f', ['ssssssss', 'PpqsTtVs', 'pPqstTVs', 'qqqsVVVs', 'ssssssss', 'OoUsRrXs'], y=6)
    w.map('b', ['ssssssss', 'RrXsOoUs', 'rRXsoOUs', 'XXXsUUUs', 'ssssssss', 'TtVsPpqs'], y=6)
    w.map('r', ['ssss', 'TtVs', 'tTVs', 'VVVs', 'ssss', 'PpqS'], y=6)
    w.copy('r', 'l', flip=True)
    g = s.leg
    for face in 'frbl':
        g.map(face, ['OoUs', 'oOUs', 'UUUs', 'ssss', 'PpqS', 'pPqs', 'qqqs', 'ssss', 'RrXs', 'rRXs', 'XsXs', 'X.Z.'])
    g.notch('f', 'b', [1, 0, 2, 0])
    g.notch('r', 'b', [0, 2, 0, 1])
    f = s.foot
    for face in 'frbl':
        f.map(face, ['FfFf', 'fSfS', 'SfSf', 'FfFf', 'fNfN', 'NNNN'], y=6)
    f.shade('felt', faces='u')
    wings(s, 'lilac', 'cape', lining='felt', edge='thread')
    k = s.wing
    quilt = ['PpqsOoUsTt', 'pPqsoOUstT', 'qqqsUUUsVV', 'ssssssssss', 'RrXsTtVsPp', 'rRXstTVspP', 'XXXsVVVsqq', 'ssssssssss']
    for y in range(0, 20):
        k.map('b', [quilt[y % 8]], y=y)
    k.map('b', ['__FfNFf___', '_fZfZfZf__', '__FZfZf___'], y=9)
    k.notch('b', 'b', [1, 0, 2, 0, 1, 3, 0, 1, 0, 2])


@humanoid('worn_ragdoll')
def worn_ragdoll(s):
    """A rag doll the size of a man. Two buttons for eyes, a mouth sewn shut and stuffing coming out at the elbows."""
    s.ramp('calico', ['F4C8A8', 'D8A080', 'A87058', '6E4434'], 'CcdD')
    s.ramp('gingham', ['E8E8F4', 'C04A5A', '8A2A3A'], 'GgH')
    s.cover('gingham')
    s.body.map('f', ['GgGgGgGg', 'gGgGgGgG', 'GgGgGgGg', 'gGgGgGgG', 'GgGgGgGg', 'HHHHHHHH', 'gGgGgGgG', 'GgGgGgGg', 'gGgGgGgG', 'GgGgGgGg', 'gGgGgGgG', 'HgHgHgHg'])
    s.head.shade('calico')
    s.head.rect('f', 1, 2, 3, 4, 'D').rect('f', 5, 2, 7, 4, 'D').hline('f', 6, 2, 6, 'H').dots('f', 'H', (2, 5), (3, 7), (4, 5), (5, 7))
    s.leg.shade('calico', tone=1)
    k = s.kit
    for x, z in ((-3, -3), (-1, -3.6), (1, -3.6), (3, -3), (-3.6, -1), (3.6, -1)):
        k.at(x, 7.6, z, 1.2, 3.6, 1.2, 'C87830')
    k.at(0, 8.6, 0, 8.6, 1.4, 8.6, 'D88830')
    k.at(-5.2, -1, 0, 1.6, 1.6, 1.6, 'F4F0EA')


@humanoid('worn_unpicker')
def worn_unpicker(s):
    """It is made of the threads it has pulled out, wound round and round, and the ends hang off it."""
    s.ramp('thread', ['F07888', 'C04A5A', '7A2232', '481420'], 'SsZY')
    s.ramp('grey', ['C8C0CC', '948C9C', '625A6A'], 'Aab')
    s.cover('grey')
    for part in (s.body, s.leg):
        for face in 'frbl':
            for y in range(1, 12, 3):
                part.hline(face, y, 0, 8 if part is s.body and face in 'fb' else 4, 's')
    s.head.shade('grey')
    s.head.rect('f', 1, 3, 3, 4, 'Y').rect('f', 5, 3, 7, 4, 'Y').hline('f', 1, 0, 8, 's').hline('f', 6, 2, 6, 'b')
    k = s.kit
    for x, l in ((-3, 4), (0, 6), (2.6, 3)):
        k.at(x, -0.4 - l / 2, 4.3, 0.6, l, 0.6, 'C04A5A')
    k.at(0, 8.6, 0, 8.6, 1, 8.6, 'C04A5A')


@humanoid('worn_baster')
def worn_baster(s):
    """The tailor who stayed. A measuring tape round the neck, spectacles and a mouth full of pins."""
    s.ramp('suit', ['5A5A6E', '3E3E50', '282836', '16161E'], 'MmnN')
    s.ramp('tape', ['FFF0A0', 'E8C850', 'A88A2A'], 'TtV')
    s.ramp('skin', ['C8B8B0', 'A09088', '6E605A'], 'Hhk')
    s.cover('suit')
    s.body.vline('f', 2, 0, 12, 'T').vline('f', 5, 0, 12, 'T').dots('f', 'V', (2, 2), (2, 4), (2, 6), (2, 8), (5, 3), (5, 5), (5, 7), (5, 9))
    s.head.shade('skin')
    s.head.rect('f', 0, 3, 8, 4, 'N').rect('f', 1, 3, 3, 4, 'T').rect('f', 5, 3, 7, 4, 'T').hline('f', 6, 2, 6, 'k')
    s.leg.shade('suit', tone=2)
    k = s.kit
    for x in (-1.6, -0.6, 0.4, 1.4):
        k.at(x, 1.6, 4.6, 0.3, 0.3, 1.8, 'E8ECF4')
    k.at(0, 8.4, 0, 9, 0.8, 9, '16161E')
    k.at(0, 8.4, 0, 9.4, 0.4, 9.4, 'E8C850')


t = c.build('worn_repair_tent', (21, 10, 17), 'the last repair crew\'s tent, sewn from whatever they cut off the world to mend it with; the spools are empty',
            felt='cc:worn_felt', thread='cc:seam_thread', lint='cc:lint', grass='grass_block', pole='stripped_birch_log[axis=y]', beam='stripped_birch_log[axis=x]',
            red='red_wool', blue='blue_wool', yellow='yellow_wool', lilac='magenta_wool', green='green_wool', white='white_wool', loom='loom[facing=south]', table='birch_slab[type=top]', leg='birch_fence',
            spool='stripped_oak_log[axis=y]', crate='barrel[facing=up]', lamp='lantern[hanging=true]', lamp2='lantern', carpet='white_carpet', carpet2='red_carpet', iron='iron_bars', anvil='anvil[facing=north]', chest_seat='birch_stairs[facing=north]')
t.fill(0, 0, 0, 20, 0, 16, ['grass', 'grass', 'felt', 'lint']).fill(2, 0, 2, 18, 0, 14, ['felt', 'felt', 'lint'])
for x in (2, 10, 18):
    t.fill(x, 1, 2, x, 6, 2, 'pole').fill(x, 1, 14, x, 6, 14, 'pole')
t.fill(2, 7, 8, 18, 7, 8, 'beam').fill(10, 1, 8, 10, 7, 8, 'pole')
colours = ['red', 'blue', 'yellow', 'lilac', 'green', 'white']
for i in range(7):
    y = 7 - (i * 6) // 7
    for x in range(1, 20):
        role = colours[(x // 3 + i) % len(colours)]
        if (x % 3 == 0):
            role = 'thread'
        t.set(x, y, 8 - i, role).set(x, y, 8 + i, role)
t.fill(1, 1, 1, 19, 1, 1, 'thread').fill(1, 1, 15, 19, 1, 15, 'thread')
t.fill(9, 1, 1, 11, 2, 1, 'air')
# Work inside: the loom, the cutting table, the empty spools.
t.set(4, 1, 4, 'loom').fill(12, 1, 5, 16, 1, 6, 'table').fill(12, 2, 5, 16, 2, 6, ['carpet', 'carpet2', 'carpet'])
for x, z in ((4, 11), (5, 12), (6, 11), (4, 13)):
    t.set(x, 1, z, 'spool')
t.set(16, 1, 12, 'crate').set(16, 1, 13, 'crate').set(16, 2, 12, 'crate').set(14, 1, 11, 'anvil').set(12, 1, 11, 'chest_seat')
t.set(6, 6, 8, 'lamp').set(14, 6, 8, 'lamp').set(0, 1, 0, 'lamp2').set(20, 1, 16, 'lamp2')
t.loot(15, 1, 4, 'south').loot(7, 1, 13, 'north', kind='barrel').stand(8, 1, 5, yaw=170, look='patchwork')
t.note(13, 1, 9, 'Crew Log', 'Day 40.\nThread: two spools.\nHoles: more than yesterday.',
       'Day 52.\nThread: none.\nWe are using our own sleeves now. Marta says it holds better than you would think.', 'Day 60.\nWe sewed the last one shut from the inside.', facing='south')

y = c.build('worn_spool_yard', (25, 15, 21), 'where the crew kept the thread; two hundred spools, the last of the cloth and not one spool with anything left on it',
            felt='cc:worn_felt', thread='cc:seam_thread', lint='cc:lint', grass='grass_block', coarse='coarse_dirt', wood='stripped_oak_log[axis=y]', end='oak_planks', end2='spruce_planks',
            red='red_wool', white='white_wool', blue='blue_wool', carpet='magenta_carpet', carpet2='yellow_carpet', carpet3='light_blue_carpet', cart='spruce_slab[type=top]', wheel='spruce_trapdoor[facing=north,open=true]',
            fence='birch_fence', lamp='lantern', crate='barrel[facing=up]')
y.fill(0, 0, 0, 24, 0, 20, ['grass', 'coarse', 'felt', 'lint'])
spools = ((4, 4, 3, 9, 'red'), (11, 4, 2.4, 6, None), (18, 5, 3.4, 11, 'blue'), (6, 14, 2.6, 7, None), (16, 15, 3, 8, 'white'))
for cx, cz, r, tall, wound in spools:
    y.disc(cx, 1, cz, r + 1, 'end').disc(cx, tall, cz, r + 1, 'end2')
    for yy in range(2, tall):
        y.disc(cx, yy, cz, r - 1, 'wood')
        if wound and yy < tall - 1 and yy > 2:
            y.disc(cx, yy, cz, r, wound, inner=r)
# One lying on its side and a loose end run out across the yard.
for x in range(9, 15):
    for dz in range(-2, 3):
        for dy in range(-2, 3):
            if dz * dz + dy * dy <= 4:
                y.set(x, 3 + dy, 11 + dz, 'end' if x in (9, 14) else 'wood')
y.line((14, 1, 12), (23, 1, 19), 'thread').line((4, 9, 4), (4, 1, 9), 'thread')
y.litter(0, 0, 24, 20, 'carpet', 0.04).litter(0, 0, 24, 20, 'carpet2', 0.03, seed=2).litter(0, 0, 24, 20, 'carpet3', 0.03, seed=3)
y.fill(20, 1, 1, 23, 1, 2, 'cart').set(20, 1, 0, 'wheel').set(23, 1, 0, 'wheel').fill(21, 2, 1, 22, 2, 2, 'crate')
y.fill(0, 1, 0, 24, 1, 0, 'fence').fill(0, 1, 20, 24, 1, 20, 'fence').set(0, 2, 0, 'lamp').set(24, 2, 20, 'lamp')
y.loot(22, 1, 4, 'west').note(12, 1, 17, 'Stock Book', 'Spools: 214.\nThread on them: none.\n\nCloth: one sail, two tents, my coat.',
                                  'The coat is going on the big rip by the needle tomorrow. I would like it back after. I do not expect it.', facing='north')

h = c.build('worn_thimble_house', (17, 16, 17), 'a family lived in a thimble that fell off somebody\'s finger; it is the only thing here that has not worn through',
            steel='iron_block', dimple='smooth_stone', gold='gold_block', felt='cc:worn_felt', lint='cc:lint', grass='grass_block', floor='birch_planks', carpet='red_carpet', table='birch_slab[type=top]',
            leg='birch_fence', seat='birch_stairs[facing=east]', shelf='bookshelf', crate='barrel[facing=up]', lamp='lantern[hanging=true]', lamp2='lantern', stove='furnace[facing=west]', glass='light_blue_stained_glass',
            bed='light_blue_bed[facing=north,part=foot]', bed2='light_blue_bed[facing=north,part=head]', pot='flower_pot', ladder='ladder[facing=north]')
h.fill(0, 0, 0, 16, 0, 16, ['grass', 'grass', 'felt'])
for yy in range(1, 13):
    r = 7 if yy < 10 else 7 - (yy - 9) * 1.4
    h.disc(8, yy, 8, r, 'steel', inner=r)
    for a in range(0, 360, 30):
        if yy % 3 == 1 and yy < 10:
            h.set(8 + r * math.cos(math.radians(a + yy * 15)), yy, 8 + r * math.sin(math.radians(a + yy * 15)), 'dimple')
h.disc(8, 13, 8, 2.6, 'steel').disc(8, 1, 8, 7.4, 'gold', inner=7.4).disc(8, 0, 8, 6.5, 'floor')
h.fill(7, 1, 1, 9, 3, 1, 'air').fill(1, 4, 7, 1, 5, 9, 'glass').fill(15, 4, 7, 15, 5, 9, 'glass')
h.fill(4, 1, 4, 12, 1, 12, 'carpet').disc(8, 1, 8, 1.4, 'table').set(6, 1, 8, 'seat').set(10, 1, 10, 'crate').set(12, 1, 8, 'stove')
h.set(6, 1, 12, 'bed').set(6, 1, 13, 'bed2').fill(9, 1, 13, 11, 2, 13, 'shelf').set(8, 2, 8, 'pot').set(8, 8, 8, 'lamp').set(3, 1, 5, 'lamp2')
h.fill(8, 1, 14, 8, 6, 14, 'ladder').disc(8, 7, 8, 5.5, 'floor').fill(7, 7, 13, 9, 7, 14, 'air')
h.loot(10, 1, 5, 'west').loot(8, 8, 10, 'north', kind='barrel')
h.note(5, 1, 9, 'Written Inside the Rim', 'We moved in when the ground went thin. It is cold in here and it rings when it rains.',
       'Nothing gets through it. Nothing has worn it through. We stay in.\n\nIt was somebody\'s. One day they will want it back.', facing='east')

f = c.build('worn_cutting_floor', (51, 18, 51), 'the Seamstress\'s cutting table, big enough to lay a world out on; the pattern is pinned to it and the way down is under the great spool',
            top='spruce_planks', top2='stripped_spruce_log[axis=x]', felt='cc:worn_felt', thread='cc:seam_thread', lint='cc:lint', tape='yellow_concrete', tick='black_concrete', paper='white_carpet',
            pin='end_rod[facing=up]', head='red_wool', head2='blue_wool', head3='lime_wool', steel='iron_block', bolt='gold_block', cushion='red_wool', wood='stripped_oak_log[axis=y]', end='oak_planks', glow='shroomlight', lamp='lantern')
f.fill(0, 0, 0, 50, 0, 50, ['top', 'top', 'top2']).fill(0, 0, 0, 50, 0, 0, 'thread').fill(0, 0, 50, 50, 0, 50, 'thread').fill(0, 0, 0, 0, 0, 50, 'thread').fill(50, 0, 0, 50, 0, 50, 'thread')
# The tape measure along two edges, ticked every block and numbered every fifth.
f.fill(2, 0, 2, 48, 0, 3, 'tape').fill(2, 0, 2, 3, 0, 48, 'tape')
for i in range(4, 49, 2):
    f.set(i, 0, 2, 'tick').set(2, 0, i, 'tick')
    if i % 10 == 0:
        f.set(i, 0, 3, 'tick').set(3, 0, i, 'tick')
# Pattern pieces pinned out, each a different shape, and the pins standing in them.
for cx, cz, w, d in ((14, 14, 7, 5), (35, 12, 5, 8), (12, 35, 8, 6), (36, 36, 6, 6)):
    f.fill(cx - w, 1, cz - d, cx + w, 1, cz + d, 'paper')
    for px, pz, role in ((cx - w, cz - d, 'head'), (cx + w, cz + d, 'head2'), (cx + w, cz - d, 'head3')):
        f.fill(px, 1, pz, px, 4, pz, 'pin').set(px, 5, pz, role)
# The shears lying open across the middle.
f.line((10, 1, 40), (30, 1, 22), 'steel', thick=0.8).line((10, 1, 24), (30, 1, 30), 'steel', thick=0.8).set(25, 2, 26, 'bolt')
f.ball(6, 2, 44, 2.4, 'steel').ball(6, 2, 20, 2.4, 'steel')
f.ball(44, 3, 8, 3.6, ['cushion', 'cushion', 'head'], squash=0.7)
for dx, dz in ((-1, 0), (1, 1), (0, -2), (2, -1)):
    f.fill(44 + dx, 5, 8 + dz, 44 + dx, 8, 8 + dz, 'pin')
# The great spool over the way down.
f.disc(25, 1, 45, 5.5, 'end').disc(25, 9, 45, 5.5, 'end')
for yy in range(2, 9):
    f.disc(25, yy, 45, 3.5, 'thread', inner=3.5)
f.fill(24, 2, 40, 26, 4, 45, 'air').fill(24, 1, 44, 26, 1, 45, 'felt').set(25, 8, 45, 'glow')
for x, z in ((6, 6), (44, 44), (6, 44), (44, 20)):
    f.set(x, 1, z, 'lamp')
f.loot(22, 1, 44, 'east').loot(28, 1, 44, 'west')
f.note(25, 1, 22, 'Pinned to the Pattern', 'Cut on the fold.\nAllow for shrinkage.\n\nThere is not enough cloth for the whole pattern. Cut the middle. Let the edges go.', facing='north')
f.lair((25, 1, 25), (25, 2, 44))
