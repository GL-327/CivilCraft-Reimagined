"""Copy 10, Village Again: one village copied until it broke. Cream daub, slate roofs, door brass and a hearth that never goes out."""

from copykit import *  # noqa: F401,F403

c = Copy('10')
c.world(sky=0xA8C0D4, fog=0xE4D8C4, clouds=0xE4DCD4, cloud_height=230, sunlight=0xFFF0D8, particle='ash', chance=0.0015, mood='minecraft:ambient.cave')

c.ground('wattle_daub', 'weave', 0xDCCCA4, accent=0x8A6A40, second=0xF0E4C8)
c.ground('lanestone', 'brick', 0x8E8A82, accent=0x5C5852, second=0xA8A49A)
c.ground('eave_tile', 'scales', 0x4C5464, accent=0x6E7888, second=0x2E3440)
c.ore('hearthclay', 0xD0703E, 'clump', 'lump', 'cube')
c.ore('doorbrass', 0xE6BE4C, 'ring', 'curl', 'disc')
c.ore('roofslate', 0x56667A, 'bar', 'block', 'plate')
c.ore('bellmetal', 0xC89048, 'eye', 'crust', 'ingot')
c.icon('cracked_clapper', 0xC89048, ['', '.......kk', '.......kk', '.......kk', '.......kk', '.......kk', '......kkkk', '.....22222', '....2112223', '...21112.233', '...211.12334', '...2112.2334', '...22.223344', '....23.3344', '.....33344'], k=0x5A4A3A)
c.food('same_stew', 'bowl', 0x9A6A3A, a=0xD87A3A, b=0xE8C860, c=0x5A8A34)
c.food('doorstep_loaf', 'loaf', 0xD8A860, a=0xF4D8A0, b=0x9A6A34)

clay = c.mat('c10_hearthclay', 'clay', 0xC86A40)
brass = c.mat('c10_doorbrass', 'metal', 0xE0B848)
slate = c.mat('c10_roofslate', 'rock', 0x4C5868)
bell = c.mat('c10_bellmetal', 'metal', 0xC08448)
daub = c.mat('c10_daub', 'clay', 0xE0D0A8)
smock = c.mat('c10_smock', 'cloth', 0x5A6A4A)


@model('answering_clapper', grip=(8, 0), motion='hammer')
def answering_clapper(m):
    """A church bell on a handle, with its clapper swinging free underneath."""
    haft(m, -8, 14, 1.8, 'wood_dark_oak', 'wrap_cord', [(-7, -5), (2, 3), (11, 12)])
    m.cone(8, 14, 25, 6.4, 2.6, bell, steps=6)
    m.cone(8, 14, 15, 7.2, 7.0, brass, steps=1)
    m.box(6.4, 25, 6.4, 9.6, 27.4, 9.6, bell)
    m.ring(8, 28.6, 1.6, 0.8, 0.9, brass)
    m.box(3.6, 18, 7.5, 12.4, 19, 8.5, slate)
    m.box(4.2, 11.4, 6.2, 6.6, 13.8, 8.6, clay, glow=True)
    m.box(7.6, 10.6, 7.6, 8.4, 14, 8.4, 'dark_iron')


@model('next_of_kin', grip=(8, 3), motion='dagger')
def next_of_kin(m):
    """A front door key long enough to be a knife. The bit is the edge."""
    m.ring(8, 3, 3, 1.2, 1.1, brass, segs=12)
    m.box(7.3, 5.4, 7.4, 8.7, 18, 8.6, brass)
    m.box(8.7, 13, 7.5, 11.4, 14.4, 8.5, brass)
    m.box(8.7, 15.4, 7.5, 10.6, 16.8, 8.5, brass)
    m.spike(8, 18, 8, 22, 1.8, brass, depth=1.0)
    m.box(6.2, 6.4, 7.2, 9.8, 7.2, 8.8, 'dark_iron')
    m.box(7.4, 2.4, 7.3, 8.6, 3.6, 8.7, 'cloth_red', glow=False)
    m.box(7.5, 9, 7.3, 8.5, 12, 8.7, clay, glow=True)


@model('front_to_back', grip=(8, 1), motion='greatsword')
def front_to_back(m):
    """The guard is a door frame, open, and the blade goes straight through it."""
    haft(m, -5, 3, 2.0, 'wood_spruce', smock, [(-4, -3), (0, 1)])
    m.box(3.6, 3, 7, 4.8, 10, 9, 'wood_spruce')
    m.box(11.2, 3, 7, 12.4, 10, 9, 'wood_spruce')
    m.box(3.6, 10, 7, 12.4, 11.2, 9, 'wood_spruce')
    m.box(10, 3.4, 8.8, 11.2, 9.6, 9.4, 'wood_dark_oak')
    m.box(10.2, 6, 9.4, 10.8, 6.8, 9.8, brass)
    m.blade(11.2, 28, 3.2, 1.2, 1.1, slate, steps=6, edge=brass)
    m.box(6.8, 4, 7.4, 9.2, 11.2, 8.6, slate)
    m.box(7.5, 12, 7.3, 8.5, 22, 8.7, daub)
    m.box(7.3, -6.6, 7.3, 8.7, -5, 8.7, clay, glow=True)


bow('same_again', 'wood_spruce', smock, brass, accent=slate, glow=clay, length=36, style='long', string='white_wool')


@model('lamp_pole', grip=(8, 4), motion='polearm')
def lamp_pole(m):
    """A lamp post pulled up off a corner, lamp and all."""
    haft(m, -14, 18, 1.7, 'dark_iron', smock, [(-13, -12), (2, 4)], cap='dark_iron')
    m.box(5.8, -16, 5.8, 10.2, -13.6, 10.2, 'dark_iron')
    m.box(7.6, 18, 7.6, 8.4, 22, 8.4, 'dark_iron')
    m.box(8.4, 21.2, 7.6, 12.4, 22, 8.4, 'dark_iron')
    m.box(9.4, 13.4, 5.6, 15, 14.4, 10.4, brass)
    m.box(9.8, 14.4, 6, 14.6, 20.4, 10, 'dark_iron')
    m.box(10.2, 14.8, 5.8, 14.2, 20, 10.2, 'glowstone', glow=True)
    m.box(10.2, 14.4, 7.6, 14.2, 20.4, 8.4, 'dark_iron')
    m.cone(12.2, 20.4, 23, 3.4, 0.8, slate, steps=3)
    m.box(7, 21.2, 7, 9, 22.4, 9, brass)
    m.spike(8, 22, 8, 31, 2.2, 'dark_iron', depth=1.0)


pickaxe('hearth_pick', clay, 'wood_spruce', brass, accent=slate, length=22, style='mattock')
toolaxe('lintel_axe', slate, 'wood_spruce', brass, accent=clay, length=21, style='hatchet')
shovel('path_spade', slate, 'wood_spruce', clay, length=24, style='square')
hoe('allotment_hoe', brass, 'wood_oak', smock, length=24, style='scythe')
fishing_rod('well_rod', 'wood_oak', smock, brass, glow=clay, length=34, style='plain')


@model('door_knocker', kind='block')
def door_knocker(m):
    m.box(4, 1, 4, 12, 2, 12, 'wood_dark_oak')
    m.box(6, 2, 9, 10, 3, 12, brass)
    m.box(7, 3, 9.6, 9, 4.4, 11.6, brass)
    m.ring(8, 6.4, 2.8, 1.0, 1.0, brass, plane='xz')
    m.box(7.4, 2, 5.6, 8.6, 3.2, 6.8, clay, glow=True)


@model('party_wall', kind='block')
def party_wall(m):
    m.box(2, 1, 5, 8, 6, 11, clay)
    m.box(8, 1, 5, 14, 6, 11, 'c10_daub')
    m.box(7.6, 6, 4.6, 8.4, 6.4, 11.4, 'stone')
    m.box(2, 3.3, 4.8, 14, 3.7, 11.2, 'stone')
    m.box(3, 6, 7, 5, 7, 9, brass, glow=True)


@model('borrowed_name', kind='block')
def borrowed_name(m):
    m.box(3, 1, 4, 12, 1.8, 10, daub)
    m.box(12, 1, 5, 14, 1.8, 9, daub)
    m.box(4, 1.8, 5.6, 10, 2.1, 6.2, 'coal')
    m.box(4, 1.8, 7.2, 8, 2.1, 7.8, 'coal')
    m.box(4, 1.8, 8.6, 9, 2.1, 9.2, 'coal')
    m.ring(13, 7, 0.8, 0.5, 0.6, brass, plane='xz')
    m.bar(13.6, 7, 15, 13, 0.4, 0.4, 'cloth_white')


icons('tiled_coat', main=slate, trim=brass, dark='coal', accent=clay, lit=brass, helm='hood', face='tee', top='ridge', arms='pads', front='buttons', legs='full', boots='boots')


@armor('tiled_coat')
def tiled_coat(s):
    """A long coat of slate roof tiles overlapping like a roof does, a hood with a gable over the brow, brass buttons as big as door
    knobs and a bell hung between the shoulders on the tails of the coat."""
    s.ramp('slate', ['8A98AC', '5E6C80', '3E4858', '222834'], 'TtsS')
    s.ramp('brass', ['FFE490', 'E0B040', '9A6A20'], 'GgO')
    s.ramp('daub', ['F4E8C8', 'D8C8A0', 'A89670'], 'DdC')
    s.ramp('hearth', ['F08A50', 'C05A30', '7A2E18'], 'HhK')
    s.ramp('lane', ['A8A296', '7C766C', '4E4A44'], 'LlN')
    s.dot('E', 0xFFF0B0)
    h = s.head
    h.shade('slate')
    h.tile(['TtsT', 'tsSt'], 0, 8)
    h.map('f', ['SsTttTsS', 'sTtssTts', 'Ts....sT', 't......t', 's......s', 'S......S', 'SgG..GgS', 'SSs..sSS'])
    h.map('b', ['tTtTtTtT', 'sTtssTts', 'tsTttTst', 'sTtssTts', 'tsTttTst', 'sTtssTts', 'SsSssSsS', '.SSSSSS.'])
    h.outline('slate', faces='rflb')
    # The gable: a ridge standing up over the brow, front to back.
    s.hat.map('f', ['...TT...', '..TttT..', '.TtsstT.', 'TtsSSstT'] + ['........'] * 4)
    s.hat.map('b', ['...TT...', '..TttT..', '.TtsstT.', 'TtsSSstT'] + ['........'] * 4)
    s.hat.map('t', ['...Gg...'] * 8)
    s.hat.map('r', ['TTTTTTTT', 'tttttttt', 'ssssssss'] + ['........'] * 5)
    s.hat.copy('r', 'l', flip=True)
    b = s.body
    b.shade('slate')
    b.tile(['TtsS', 'sSTt'], 0, 12)
    b.map('f', ['STtGgtTS', 'tsSdDSst', 'TtsGgstT', 'sStddtSs', 'TtsGgstT', 'sStddtSs', 'TtsGgstT', 'OOOOOOOO', 'TtsGgstT', 'sStddtSs', 'TtSttStT', 'SsSssSsS'])
    b.map('b', ['STtttTtS', 'tsOggOst', 'TOgGGgOT', 'sOgGEgOs', 'tOgGGgOt', 'OgGGGGgO', 'OOOOOOOO', 'TtsKKstT', 'sStKKtSs', 'TtsttstT', 'sStttsSs', 'SsSssSsS'])
    b.notch('f', 'b', [0, 1, 0, 0, 0, 0, 1, 0])
    a = s.arm
    for face in 'frbl':
        a.map(face, ['TTtT', 'tsts', 'SsSs', 'TtTt', 'tsts', 'SsSs', 'TtTt', 'tsts', 'SSSS', 'dDdD', 'gGgG', 'dddC'])
    a.map('t', ['TTTT', 'TttT', 'tsst', 'sSSs'])
    w = s.waist
    w.shade('lane', rows=(6, 12), faces='rflb')
    w.map('f', ['OgGgGgGO', 'lLlLlLlL', 'LlNlLlNl', 'lLlLlLlL', 'NlLlNlLl', 'llNllNll'], y=6)
    g = s.leg
    g.shade('lane')
    for face in 'frbl':
        g.map(face, ['LLlL', 'lLll', 'lllN', 'LlHh', 'lLhK', 'llll', 'NlLl', 'lllN', 'LlLl', 'llNl', 'NNlN', 'NNNN'])
    f = s.foot
    for face in 'frbl':
        f.map(face, ['LlLl', 'lNlN', 'GgGO', 'LlLl', 'lllN', 'NNNN'], y=6)
    f.map('f', ['LlLl', 'lNlN', 'GgGO', 'gGGg', 'OggO', 'NNNN'], y=6)
    f.shade('lane', faces='u')
    wings(s, 'slate', 'cape', lining='daub', edge='brass')
    k = s.wing
    for y in range(0, 20, 2):
        k.map('b', ('TtsSTtsSTt' if (y // 2) % 2 == 0 else 'sSTtsSTtsS', 'SssSSssSSs'), y=y)
    k.map('b', ['___OO_____', '__OGgO____', '_OGgggO___', '_OgggOO___', 'OggggggO__', 'OOOOOOOO__', '___KK_____'], y=6)
    k.notch('b', 'b', [0, 1, 2, 1, 0, 1, 2, 1, 0, 1])


@humanoid('again_ennis')
def again_ennis(s):
    """Ennis. A smock, a name tag pinned on in case anybody forgets and the same face as the last one."""
    s.ramp('smock', ['8C9A70', '6A7A50', '4A5838', '2E3822'], 'SstT')
    s.ramp('skin', ['D8B898', 'B89270', '86664C'], 'Hhk')
    s.cover('smock')
    s.ramp('tag', ['FFFBEA', 'E8DCC0'], 'Ww')
    s.body.rect('f', 1, 1, 6, 4, 'W').hline('f', 2, 2, 5, 'k').hline('f', 3, 2, 4, 'w').rect('f', 0, 9, 8, 10, 'T')
    s.leg.shade('smock', tone=2)
    s.head.shade('skin')
    s.head.rect('f', 1, 3, 3, 4, 'k').rect('f', 5, 3, 7, 4, 'k').rect('f', 2, 6, 6, 7, 'k')
    k = s.kit
    k.at(0, 8.6, 0, 8.8, 1.2, 8.8, '6A5030')
    k.at(0, 9.4, 0, 6, 0.8, 6, '8A6A40')


@humanoid('again_upstairs')
def again_upstairs(s):
    """The Ennis who lives in the roof. Slate dust all over and a tile on its head like a hat."""
    s.ramp('dust', ['A8B0BC', '7C8494', '545C6A', '30363F'], 'DdeE')
    s.ramp('skin', ['C8B49C', 'A08A70', '6E5C48'], 'Hhk')
    s.cover('dust')
    s.body.rect('f', 0, 0, 8, 3, 'e').vline('f', 4, 3, 12, 'E')
    s.head.shade('skin')
    s.head.rect('f', 1, 2, 3, 4, 'E').rect('f', 5, 2, 7, 4, 'E').rect('f', 2, 6, 6, 7, 'k')
    s.leg.shade('dust', tone=2)
    k = s.kit
    k.at(0.6, 8.8, 0, 10.4, 0.8, 7, '4C5464', rot=('z', 12))
    k.at(0.6, 9.6, 0, 10.4, 0.6, 2.4, '6E7888', rot=('z', 12))


@humanoid('again_census')
def again_census(s):
    """The census taker, in a tall hat with a brass band, counting the same people again."""
    s.ramp('coat', ['5A4A6A', '3E3250', '2A2238', '181422'], 'CcdD')
    s.ramp('brass', ['FFE490', 'E0B040', '9A6A20'], 'GgO')
    s.ramp('skin', ['D8C0A8', 'B89A80', '866A54'], 'Hhk')
    s.cover('coat')
    s.body.rect('f', 3, 0, 5, 12, 'D').dots('f', 'G', (2, 3), (5, 3), (2, 6), (5, 6)).rect('f', 0, 1, 2, 3, 'H')
    s.head.shade('skin')
    s.head.rect('f', 1, 3, 3, 4, 'D').rect('f', 5, 3, 7, 4, 'D').rect('f', 1, 2, 3, 3, 'G').rect('f', 2, 6, 6, 7, 'k')
    s.leg.shade('coat', tone=2)
    k = s.kit
    k.at(0, 8.4, 0, 11, 0.6, 11, '181422')
    k.at(0, 11.4, 0, 7, 5.6, 7, '2A2238')
    k.at(0, 9.6, 0, 7.4, 1.2, 7.4, 'E0B040')
    k.at(3, 4, 4.6, 3, 4, 0.8, 'F4E8C8')


r = c.build('again_register_office', (19, 13, 15), 'the register office of the copied village; every birth, wedding and burial in it is in the name of Ennis',
            stone='stone_bricks', cracked='cracked_stone_bricks', daub='cc:wattle_daub', lane='cc:lanestone', tile='cc:eave_tile', log='stripped_spruce_log[axis=y]', beam='stripped_spruce_wood',
            floor='spruce_planks', desk='spruce_slab[type=top]', leg='spruce_fence', shelf='bookshelf', books='chiseled_bookshelf[facing=south]', paper='white_carpet', pane='glass_pane', lamp='lantern[hanging=true]', lamp2='lantern',
            crate='barrel[facing=up]', seat='spruce_stairs[facing=north]', bell='bell[attachment=floor,facing=south]', step='stone_brick_stairs[facing=north]', ink='black_candle[lit=true]', fire='campfire[lit=true]', brick='bricks')
r.fill(0, 0, 0, 18, 0, 14, ['lane', 'lane', 'stone']).fill(2, 0, 2, 16, 0, 12, ['stone', 'cracked', 'stone'])
r.fill(3, 1, 3, 15, 1, 11, 'floor').walls(2, 1, 2, 16, 6, 12, ['daub', 'daub', 'daub', 'stone'])
r.fill(2, 1, 2, 16, 1, 12, 'stone').fill(3, 1, 3, 15, 1, 11, 'floor')
for x in (2, 6, 9, 12, 16):
    r.fill(x, 1, 2, x, 6, 2, 'log').fill(x, 1, 12, x, 6, 12, 'log')
r.fill(2, 6, 2, 16, 6, 12, 'beam').fill(3, 2, 3, 15, 6, 11, 'air').fill(3, 6, 3, 15, 6, 11, 'air')
r.gable(2, 7, 2, 16, 12, 'deepslate_tile_stairs', ridge='tile', overhang=1, end='daub', axis='x')
for x in (4, 7, 11, 14):
    r.fill(x, 3, 2, x, 4, 2, 'pane').fill(x, 3, 12, x, 4, 12, 'pane')
r.fill(8, 2, 2, 10, 3, 2, 'air').fill(8, 1, 1, 10, 1, 1, 'step')
# The counter, the ledgers and a shelf of registers that all say the same.
r.fill(4, 2, 6, 14, 2, 6, 'desk').fill(4, 3, 6, 14, 3, 6, 'paper').set(6, 3, 6, 'ink').set(12, 3, 6, 'ink')
r.fill(3, 2, 11, 15, 5, 11, ['shelf', 'books', 'shelf']).fill(3, 2, 8, 3, 4, 10, 'books').set(15, 2, 8, 'crate').set(15, 2, 9, 'crate').set(15, 3, 9, 'crate')
r.set(9, 2, 4, 'seat').set(6, 2, 4, 'seat').set(9, 5, 7, 'lamp').set(5, 5, 9, 'lamp')
r.fill(16, 1, 6, 17, 10, 7, 'brick').set(17, 11, 6, 'fire').set(1, 1, 1, 'lamp2').set(17, 1, 13, 'lamp2')
r.loot(13, 2, 9, 'west').loot(4, 2, 4, 'south', kind='barrel').stand(13, 2, 4, yaw=180, look='tiled_coat')
r.note(10, 2, 8, 'Register of Births', 'Ennis, a boy.\nEnnis, a girl.\nEnnis, twins.\nEnnis.\nEnnis.',
       'Register of Deaths\n\nNone entered this year.\n\nWe could not be sure who it was.', facing='south')

g = c.build('again_village_green', (25, 11, 25), 'the green in the middle of the copied village, with its well, its board and a market that sells the same loaf on every stall',
            grass='grass_block', moss='moss_block', lane='cc:lanestone', path='dirt_path', stone='cobblestone', mossy='mossy_cobblestone', water='water', fence='spruce_fence', slab='spruce_slab[type=bottom]',
            roof='cc:eave_tile', log='stripped_spruce_log[axis=y]', board='spruce_planks', red='red_wool', white='white_wool', stall='spruce_slab[type=top]', hay='hay_block[axis=y]', crate='barrel[facing=up]',
            lamp='lantern', hang='lantern[hanging=true]', bench='spruce_stairs[facing=east]', bench2='spruce_stairs[facing=west]', flower='poppy', flower2='dandelion', bell='bell[attachment=floor,facing=north]', cake='cake', pot='decorated_pot')
g.fill(0, 0, 0, 24, 0, 24, ['grass', 'grass', 'grass', 'moss']).fill(0, 0, 11, 24, 0, 13, ['lane', 'path']).fill(11, 0, 0, 13, 0, 24, ['lane', 'path'])
g.litter(0, 0, 10, 10, 'flower', 0.06).litter(14, 14, 24, 24, 'flower2', 0.06)
# The well, the same well as every other well.
g.disc(12, 0, 12, 2.2, 'stone').fill(11, 1, 11, 13, 1, 13, ['stone', 'mossy']).set(12, 1, 12, 'water').set(12, 0, 12, 'water')
for x, z in ((11, 11), (13, 11), (11, 13), (13, 13)):
    g.fill(x, 2, z, x, 3, z, 'fence')
g.fill(10, 4, 10, 14, 4, 14, 'slab').fill(11, 5, 11, 13, 5, 13, 'roof').set(12, 3, 12, 'hang')
# Three stalls in a row, all selling the one loaf.
for i, x in enumerate((2, 8, 16)):
    g.fill(x, 1, 3, x + 4, 1, 3, 'stall').set(x, 1, 4, 'log').set(x + 4, 1, 4, 'log').fill(x, 2, 4, x, 3, 4, 'log').fill(x + 4, 2, 4, x + 4, 3, 4, 'log')
    g.fill(x, 4, 2, x + 4, 4, 5, ['red', 'white']).set(x + 2, 2, 3, 'cake').set(x + 1, 1, 5, 'crate' if i % 2 else 'hay')
# The notice board and benches round it.
g.fill(18, 1, 18, 18, 3, 18, 'log').fill(22, 1, 18, 22, 3, 18, 'log').fill(18, 2, 18, 22, 3, 18, 'board').fill(18, 4, 18, 22, 4, 18, 'slab')
g.set(16, 1, 20, 'bench').set(16, 1, 21, 'bench').set(8, 1, 20, 'bench2').set(8, 1, 21, 'bench2').set(5, 1, 20, 'pot').set(5, 1, 21, 'pot')
for x, z in ((10, 10), (14, 10), (10, 14), (14, 14)):
    g.set(x + (x - 12) // 2, 1, z + (z - 12) // 2, 'fence').set(x + (x - 12) // 2, 2, z + (z - 12) // 2, 'fence').set(x + (x - 12) // 2, 3, z + (z - 12) // 2, 'lamp')
g.set(2, 1, 22, 'bell')
g.loot(20, 1, 20, 'north').loot(4, 1, 6, 'north', kind='barrel')
g.note(20, 1, 17, 'Notice Board', 'LOST\nOne dog. Answers to Ennis.\n\nFOUND\nOne dog. Answers to Ennis.',
       'Please do not bring us any more dogs.\n\nThe market is on Thursday. It is always Thursday.', facing='north')

h = c.build('again_last_good_copy', (17, 14, 15), 'the first house, the one the rest were copied from; you can tell because it is lived in and the step creaks',
            grass='grass_block', path='dirt_path', stone='cobblestone', daub='cc:wattle_daub', log='stripped_oak_log[axis=y]', beam='stripped_oak_wood', floor='oak_planks', tile='cc:eave_tile', pane='glass_pane',
            door='oak_door[facing=south,half=lower]', door2='oak_door[facing=south,half=upper]', table='oak_slab[type=top]', leg='oak_fence', seat='oak_stairs[facing=east]', seat2='oak_stairs[facing=west]',
            bed='red_bed[facing=north,part=foot]', bed2='red_bed[facing=north,part=head]', shelf='bookshelf', crate='barrel[facing=up]', stove='furnace[facing=north]', brick='bricks', fire='campfire[lit=true]',
            lamp='lantern', hang='lantern[hanging=true]', fence='oak_fence', gate='oak_fence_gate[facing=south]', rose='rose_bush[half=lower]', rose2='rose_bush[half=upper]', pot='flower_pot', carpet='red_carpet', step='oak_stairs[facing=south]')
h.fill(0, 0, 0, 16, 0, 14, 'grass').fill(7, 0, 0, 9, 0, 3, 'path')
h.fill(0, 1, 0, 16, 1, 0, 'fence').fill(0, 1, 0, 0, 1, 14, 'fence').fill(16, 1, 0, 16, 1, 14, 'fence').fill(0, 1, 14, 16, 1, 14, 'fence').set(8, 1, 0, 'gate')
h.fill(3, 0, 4, 13, 0, 11, 'stone').fill(4, 1, 5, 12, 1, 10, 'floor').walls(3, 1, 4, 13, 5, 11, ['daub'])
h.fill(3, 1, 4, 13, 1, 11, 'stone').fill(4, 1, 5, 12, 1, 10, 'floor')
for x, z in ((3, 4), (13, 4), (3, 11), (13, 11), (8, 4), (8, 11)):
    h.fill(x, 1, z, x, 5, z, 'log')
h.fill(3, 5, 4, 13, 5, 11, 'beam').fill(4, 2, 5, 12, 5, 10, 'air')
h.gable(3, 6, 4, 13, 11, 'deepslate_tile_stairs', ridge='tile', overhang=1, end='daub', axis='x')
h.fill(5, 3, 4, 6, 4, 4, 'pane').fill(10, 3, 4, 11, 4, 4, 'pane').fill(3, 3, 7, 3, 4, 8, 'pane').fill(13, 3, 7, 13, 4, 8, 'pane')
h.set(8, 2, 4, 'door').set(8, 3, 4, 'door2').set(8, 1, 3, 'step')
# Lived in: a made bed, a laid table, the fire in.
h.set(11, 2, 9, 'bed').set(11, 2, 10, 'bed2').fill(5, 2, 7, 6, 2, 8, 'table').set(4, 2, 7, 'seat').set(7, 2, 8, 'seat2').fill(4, 2, 10, 7, 3, 10, 'shelf')
h.fill(12, 2, 5, 12, 2, 6, 'crate').set(10, 2, 5, 'stove').fill(13, 1, 9, 14, 11, 10, 'brick').set(14, 12, 9, 'fire').fill(6, 2, 6, 9, 2, 9, 'carpet').set(5, 2, 7, 'table')
h.set(8, 5, 7, 'hang').set(5, 3, 8, 'lamp')
for x in (4, 6, 10, 12):
    h.set(x, 1, 2, 'rose').set(x, 2, 2, 'rose2')
h.loot(6, 2, 5, 'south').note(9, 2, 9, 'Pinned by the Door', 'This one is the first.\n\nYou can tell because the step creaks. None of the others creak.',
                                'Do not let them copy it again.\n\nIf they do, the real one has the chip out of the blue cup.', facing='north')

b = c.build('again_bell_square', (49, 24, 49), 'the square where the bell is rung for Ennis; every front round it is the same front, and the way down is under the bell tower',
            lane='cc:lanestone', path='dirt_path', stone='stone_bricks', mossy='mossy_stone_bricks', daub='cc:wattle_daub', tile='cc:eave_tile', log='stripped_spruce_log[axis=y]', beam='stripped_spruce_wood',
            pane='glass_pane', brick='bricks', fence='spruce_fence', lamp='lantern', hang='lantern[hanging=true]', bell='bell[attachment=ceiling,facing=north]', bronze='waxed_copper_block', gold='gold_block',
            door='spruce_door[facing=south,half=lower]', door2='spruce_door[facing=south,half=upper]', step='stone_brick_stairs[facing=south]', crate='barrel[facing=up]', glow='shroomlight', rope='iron_chain[axis=y]', fire='campfire[lit=true]')
b.fill(0, 0, 0, 48, 0, 48, ['lane', 'lane', 'stone', 'path'])
b.disc(24, 0, 24, 14, ['stone', 'mossy', 'stone']).disc(24, 0, 24, 3, 'gold', inner=3)
# The same front, eight times round the square, and one of them on upside down.
for i, (x0, z0, face) in enumerate(((2, 2, 'x'), (14, 2, 'x'), (28, 2, 'x'), (2, 40, 'x'), (14, 40, 'x'), (28, 40, 'x'), (2, 15, 'z'), (40, 15, 'z'))):
    flip = i == 4
    for u in range(7):
        for v in range(8):
            y = 7 - v if flip else v + 1
            x, z = (x0 + u, z0 + 4) if face == 'x' else (x0 + 4, z0 + u)
            role = 'log' if u in (0, 6) else 'beam' if v in (0, 4) else 'pane' if u in (2, 4) and v in (2, 3) else 'door' if u == 3 and v == 1 else 'door2' if u == 3 and v == 2 else 'tile' if v >= 6 else 'daub'
            if flip and role in ('door', 'door2'):
                role = 'daub'
            b.set(x, y, z, role)
    if face == 'x':
        b.fill(x0, 1, z0, x0 + 6, 1, z0 + 3, 'daub').fill(x0, 2, z0, x0 + 6, 6, z0 + 3, 'tile')
# The bell tower, with the way down at its foot.
b.fill(40, 1, 38, 46, 20, 44, ['stone', 'mossy', 'stone', 'brick']).fill(41, 1, 39, 45, 19, 43, 'air').fill(40, 14, 38, 46, 17, 44, 'air')
for y in (5, 9, 13):
    b.fill(39, y, 37, 47, y, 45, 'lane').fill(40, y, 38, 46, y, 44, 'lane').fill(41, y, 39, 45, y, 43, 'air')
for y in (6, 10):
    b.fill(43, y, 38, 43, y + 1, 38, 'pane').fill(43, y, 44, 43, y + 1, 44, 'pane').fill(40, y, 41, 40, y + 1, 41, 'pane').fill(46, y, 41, 46, y + 1, 41, 'pane')
for x, z in ((40, 38), (46, 38), (40, 44), (46, 44)):
    b.fill(x, 1, z, x, 13, z, 'log')
b.disc(43, 11, 37, 1.6, 'gold').set(43, 11, 37, 'bronze')
for x, z in ((40, 38), (46, 38), (40, 44), (46, 44)):
    b.fill(x, 14, z, x, 17, z, 'stone')
b.fill(39, 18, 37, 47, 18, 45, 'tile').fill(40, 19, 38, 46, 19, 44, 'tile').fill(41, 20, 39, 45, 20, 43, 'tile').fill(42, 21, 40, 44, 21, 42, 'tile').set(43, 22, 41, 'gold')
b.fill(43, 16, 41, 43, 17, 41, 'rope').set(43, 15, 41, 'bell').fill(42, 13, 40, 44, 13, 42, 'bronze').set(43, 12, 41, 'glow')
b.fill(42, 1, 38, 44, 3, 38, 'air').fill(42, 1, 37, 44, 1, 37, 'step')
for a in range(0, 360, 45):
    x, z = int(round(24 + 11 * math.cos(math.radians(a)))), int(round(24 + 11 * math.sin(math.radians(a))))
    b.fill(x, 1, z, x, 3, z, 'fence').set(x, 4, z, 'lamp')
b.fill(1, 1, 20, 1, 9, 21, 'brick').set(1, 10, 20, 'fire')
b.loot(41, 1, 43, 'north').loot(45, 1, 43, 'north')
b.note(24, 1, 20, 'Ringing Order', 'First peal: Ennis.\nSecond peal: Ennis.\nThird peal: whoever is left.', 'Do not turn round when it rings. If you turn round it was for you.', facing='north')
b.lair((24, 1, 24), (43, 1, 41))
