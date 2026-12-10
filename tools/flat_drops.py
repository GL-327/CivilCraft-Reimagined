"""Drop materials (DropMaterials.java): wild mobs, slayer families, boss trophies, incursions, sea and lava creatures,
event tokens and Underground Auction lots. Each slayer family has its own colours. Its core is an orb in a band and its
heartstone a cut heart, so the tiers read the same from one family to the next."""

from flat import icon, ramp

ramp('feral', 'FFD8B0', 'FF7A3C', 'D8341E', '8E1418', '460A10')
ramp('heart_red', 'F2847A', 'C8323A', '96182C', '5E0E1E', '2E0610')
ramp('vein', 'B04A8A', '6A1E52')
ramp('silt', 'B8A890', '8E7E68', '6A5C4C', '4A3E34', '241E1A')
ramp('tusk', 'FFF6D0', 'E2D6A0', 'B8A872', '7E7048', '423A24')
ramp('silk', 'FFFFFF', 'EEEEF8', 'C8C8DC', '9494B0', '4C4C66')
ramp('venom', 'E8FFA0', 'A8E84A', '6CB42C', '3E7A20', '1C3C12')
ramp('brood', 'C88AB8', '8A4A8A', '5C2A66', '3A1844', '1A0A22')
ramp('marrow', 'FFB4A4', 'E06A6A')
ramp('ribbon', 'FF6A5A', 'C8283A', '86142A', '420A18')
ramp('mire', 'C8F07A', '86C440', '58922E', '386224', '1A3214')
ramp('bog', 'D8E0A0', 'A0AE62', '6E7C3E', '485428', '222A14')
ramp('null', 'B892E8', '7A50B4', '4E2C80', '2E1850', '140A26')
ramp('deep', '7AE0D8', '2E9AA0', '146470', '0C3E4A', '051E26')
ramp('sculk', '5A7A88', '2A4450', '163038', '0C1E24', '040C10')
ramp('ossein', 'FFFFF8', 'ECE6D4', 'C8BEA2', '948A6E', '4E483A')
ramp('rock', 'C8C0B4', '9C948A', '746C64', '4E4844', '262220')
ramp('gale', 'FFFFFF', 'DFF6FF', 'A8DCF4', '6AA8D0', '2E5A80')
ramp('magma', 'FFE07A', 'FF9A2E', 'E0521A', '9A2614', '4A0E0A')
ramp('char', '6A5050', '4A3434', '2E2020', '1C1214', '0A0606')
ramp('rift', 'F4D8FF', 'D098FF', 'A65AF0', '6C2EB4', '34145E')
ramp('ice', 'FFFFFF', 'E0F8FF', 'A8E0F4', '6AAED4', '2E6890')
ramp('thorn', 'FF8AA8', 'D23A6A', '921C4A', '560C2C', '280616')
ramp('dark_leaf', '7AA05A', '4A7436', '2E5024', '1C3216', '0C180A')
ramp('sand', 'FFF4C8', 'F2D88A', 'D4B060', 'A08040', '5A4420')
ramp('wrack', 'A89A5A', '7A6E38', '524820', '342C12', '1A1608')
ramp('teal_pearl', 'E0FFF8', '8EEADA', '3EB8A8', '1E7A78', '0C3E44')
ramp('scorch', 'FFF0B0', 'FFB650', 'F07A22', 'B04416', '5A1E0A')
ramp('gloom', 'C8A0D8', '8A5AA8', '5A3478', '3A1E50', '1A0C26')
ramp('spore', 'E8F8B0', 'B8D86A')
ramp('brine', 'D8F8FF', '7ACCE8', '3C8FB4', '22587A', '0E2C42')
ramp('oak', 'E2C48A', 'B8955A', '8E6E3E', '644A26', '322410')
ramp('nemesis', 'E86A6A', 'B0242E', '780E1E', '480814', '200408')


# A round glass in a rim.
LENS = [
    '................',
    '................',
    '.....aabbbb.....',
    '....abWWLLMbc...',
    '...abWLLLLMMbc..',
    '...aWLLGLLLMMc..',
    '..abWLGLLLLMMbc.',
    '..abLLLLLLMMMbc.',
    '..abLLLLLLMMDbc.',
    '..abLLLLLMMMDbc.',
    '...aMLLLMMMDDc..',
    '...abMMMMMDDbc..',
    '....abMMMDDbc...',
    '.....bbbbccc....',
    '................',
    '................',
]


def core(name, spec):
    icon(name, spec, [
        '................',
        '................',
        '......WWLM......',
        '....WWLLLLMM....',
        '...WLLLLLLLMM...',
        '..WLLLGGGLLLMD..',
        '..LLLGgHgGLMMD..',
        '..LLLGgggGMMMD..',
        '.aabbbGGGbbbbcc.',
        '.abbbbbbbbbbbcc.',
        '..LLLMMMMMMMDD..',
        '...MMMMMMMDDD...',
        '....MMMMDDDD....',
        '......DDDD......',
        '................',
        '................',
    ], outline=True)


def heartstone(name, spec):
    icon(name, spec, [
        '................',
        '................',
        '...WWLL..WLLM...',
        '..WLLLLMWLLLMD..',
        '.WLLLLLLLLLLMMD.',
        '.LLLGLLLLLLMMMD.',
        '.LLLLGLLLLMMMMD.',
        '.LLLLLGLLMMMMDD.',
        '..LLLLGGMMMMMD..',
        '...LLMMgGMMMD...',
        '....LMMMGMMD....',
        '.....MMMgMD.....',
        '......MMDD......',
        '.......MD.......',
        '................',
        '................',
    ], outline=True)


def dust(name, spec):
    icon(name, spec, [
        '................',
        '................',
        '................',
        '..G.............',
        '.............G..',
        '.......G........',
        '.......LL.......',
        '.....WLLLMM.....',
        '....WLLMLLMM....',
        '...WLLLLMLMMD...',
        '..WLLMLLLLMMMD..',
        '.WLLLLLMLLMMMDD.',
        '.LLMLLLLLMMDMDD.',
        '.DDDDDDDDDDDDDD.',
        '................',
        '................',
    ], outline=True)


def pearl(name, spec):
    icon(name, spec, [
        '................',
        '................',
        '................',
        '................',
        '......WWLM......',
        '....WWWLLLMM....',
        '...WWLLLLLLMM...',
        '...WLLLLLLLMM...',
        '...LLLLLLLMMD...',
        '...LLLLLLMMMD...',
        '...MLLLLMMMDD...',
        '....MMMMMMDD....',
        '......MMDD......',
        '................',
        '................',
        '................',
    ], outline=True)


# Wild
icon('feral_essence', 'WLMD=feral G=glow_red qp=glass:1 kd=leather:1', [
    '................',
    '......kkkd......',
    '......kkdd......',
    '.......qp.......',
    '......qqpp......',
    '.....qqqqpp.....',
    '....qWLLLLMp....',
    '...qWLLGLLLMp...',
    '...qLLGGGLLMp...',
    '...qLLLGLLMMp...',
    '...qLLLLLMMDp...',
    '....qMMMMMDp....',
    '.....pppppp.....',
    '................',
    '................',
    '................',
], outline=True)
icon('feral_heart', 'WLMD=heart_red ab=vein', [
    '................',
    '......ab..ab....',
    '......ab.aab....',
    '....WLab.abL....',
    '...WLLLLLLLLM...',
    '..WLLLLLLLLLMM..',
    '..LLLaLLLLLMMD..',
    '..LLLLaLLLMMMD..',
    '..LLLLLaLMMMDD..',
    '...LLLLLaMMMD...',
    '...LLLLMMbMDD...',
    '....LMMMMMDD....',
    '.....MMMMDD.....',
    '.......MD.......',
    '................',
    '................',
], outline=True)

# Slayer: the rotting family
dust('grave_silt', 'WLMD=silt G=silt:0')
icon('rot_tusk', 'WLMD=tusk r=rot:2', [
    '................',
    '............WL..',
    '...........WLM..',
    '...........LLM..',
    '..........WLMD..',
    '..........LLMD..',
    '.........WLMD...',
    '........WLLMD...',
    '.......WLLMD....',
    '.....WWLLMMD....',
    '...WWLLLMMD.....',
    '.rrrLLMMMD......',
    '.rrrrMMDD.......',
    '..rrrDD.........',
    '................',
    '................',
], outline=True)
core('grave_core', 'WLMD=rot GgH=glow_green:1 abc=silt:1')
heartstone('tyrant_heartstone', 'WLMD=rot Gg=glow_red:1')

# Slayer: the brood
icon('brood_silk', 'WLMD=silk l=silk:2', [
    '................',
    '.............l..',
    '.........WWL.l..',
    '.......WLLLLMl..',
    '......WLMLLMMD..',
    '.....WLLLMLLMD..',
    '....WLMLLLMLMD..',
    '....LLLMLLLMDD..',
    '...WLLLLMLLMD...',
    '...LLMLLLMLMD...',
    '..WLLLMLLLMD....',
    '..LLLLLMLMD.....',
    '..LMLLLLMD......',
    '...MMMDD........',
    '................',
    '................',
], outline=True)
icon('venom_gland', 'WLMD=venom d=flesh:3 G=glow_green:1', [
    '................',
    '.......dd.......',
    '.......dd.......',
    '......WLLM......',
    '.....WLLLLM.....',
    '....WLLWLLMM....',
    '...WLLWWLLLMD...',
    '...LLLLLLLMMD...',
    '...LLLLLLMMMD...',
    '...LLLLLMMMDD...',
    '....LLMMMMDD....',
    '.....MMMDDD.....',
    '.......G........',
    '.......G........',
    '................',
    '................',
], outline=True)
core('brood_core', 'WLMD=brood GgH=glow_red:1 abc=netherite:1')
heartstone('weaver_heartstone', 'WLMD=brood Gg=glow_red:1')

# Slayer: the marshal's bones
icon('marrow_shard', 'WLMD=bone r=marrow:1', [
    '................',
    '..........WL....',
    '.........WLM....',
    '........WLLM....',
    '.......WLLMD....',
    '......WLLrMD....',
    '.....WLLrrMD....',
    '....WLLrrMD.....',
    '....LLrrMMD.....',
    '...WLLrMMD......',
    '...LLLLMMD......',
    '..WLLMMDD.......',
    '..LMLMDD........',
    '..MD.MD.........',
    '................',
    '................',
], outline=True)
icon('marshal_insignia', 'WLMD=gold rRk=ribbon:1', [
    '................',
    '.....rRrRrR.....',
    '.....rRrRrR.....',
    '.....rRrRrR.....',
    '......kkkk......',
    '.......WL.......',
    '......WLLM......',
    '.WWLLLLLLLLLMMD.',
    '..WLLLLLLLLLMD..',
    '...WLLLLLLLMD...',
    '...WLLLLLLLMD...',
    '..WLLLMDWLLLMD..',
    '..WLMD....WLMD..',
    '..LD........MD..',
    '................',
    '................',
], outline=True)
core('ossein_core', 'WLMD=ossein GgH=glow_cyan:1 abc=gold:1')
heartstone('marshal_heartstone', 'WLMD=ossein Gg=glow_cyan:1')

# Slayer: the mire
icon('mire_gel', 'WLMD=mire', [
    '................',
    '................',
    '................',
    '.....WLLLM......',
    '...WLLLLLLMM....',
    '..WLLWLLLLLMM...',
    '..LLWWLLLLLMMD..',
    '.WLLLLLLLLMMMD..',
    '.LLLLLLLLMMMMDD.',
    '.LLLLLLLMMMMMDD.',
    '..LLLMMMMMMDDD..',
    '..LM.MMMD.MDD...',
    '..M...MD...D....',
    '......D.........',
    '................',
    '................',
], outline=True)
pearl('bog_pearl', 'WLMD=bog')
core('mire_core', 'WLMD=mire GgH=glow_green abc=bog:1')
heartstone('mire_heartstone', 'WLMD=mire Gg=glow_green')

# Slayer: the riftwalkers
dust('null_dust', 'WLMD=null G=glow_violet:1')
icon('phase_lens', 'WLMD=null G=glow_violet abc=gunmetal', LENS, outline=True)
core('null_core', 'WLMD=null GgH=glow_violet:1 abc=gunmetal')
heartstone('riftwalker_heartstone', 'WLMD=null Gg=glow_violet:1')

# Slayer: the warlord's gilt
icon('gilt_scrap', 'WLMD=gold r=gold:0 i=iron:2', [
    '................',
    '................',
    '................',
    '..WWLLLLLLLM....',
    '..WrLLLLLLrLM...',
    '..LLLLLLLLLLLM..',
    '..WWWWWWWWWWWW..',
    '..LMMMMMMMMMMD..',
    '..LMMMMMMMMMMi..',
    '..LMMMMMMMMMii..',
    '..iMMMMMMiMMi...',
    '...iiMMMiiiii...',
    '....ii.ii..i....',
    '................',
    '................',
    '................',
], outline=True)
icon('warlord_seal', 'WLMD=gold rR=ribbon:1 k=gold:4', [
    '................',
    '................',
    '.....WWLLLM.....',
    '...WWLLLLLLMM...',
    '..WLLMMMMMMLMD..',
    '..WLMLLkkLLDMD..',
    '.WLMLkLLLLkLDMD.',
    '.LLMLLkLLkLLDMD.',
    '.LLMLLLkkLLLDMD.',
    '.LLMLLkLLkLLDMD.',
    '..LMLkLLLLkDMD..',
    '..LMDDDDDDDDMD..',
    '...MMMMMMMMDD...',
    '....rR.rR.DD....',
    '....rR..rR......',
    '................',
], outline=True)
core('gilded_core', 'WLMD=gold GgH=glow_red:1 abc=netherite:1')
heartstone('warlord_heartstone', 'WLMD=gold Gg=glow_red:1')

# Slayer: the deepsworn
icon('deep_residue', 'WLMD=deep G=glow_cyan', [
    '................',
    '................',
    '................',
    '................',
    '......WLLM......',
    '.....WLLLLMM....',
    '....WLLGLLLMD...',
    '...WLLLLLLLMD...',
    '..WLLLLLLGLMMD..',
    '.WLLGLLLLLLMMMD.',
    '.LLLLLLLLLMMMDD.',
    '.LLLLLMMLMMMMDD.',
    '..MMMMMMMMMDDD..',
    '...DDDDDDDDDD...',
    '................',
    '................',
], outline=True)
icon('sculk_tendon', 'WLMD=sculk G=glow_cyan:1', [
    '................',
    '...........WLM..',
    '..........WLGD..',
    '..........LMMD..',
    '.........WLMD...',
    '........WLMD....',
    '.......WLGMD....',
    '......WLMMD.....',
    '.....WLMMD......',
    '....WLMMD.......',
    '....LMGMD.......',
    '...WLMMD........',
    '..WLMDD.........',
    '..LMGD..........',
    '..MDD...........',
    '................',
], outline=True)
core('deepsworn_core', 'WLMD=deep GgH=glow_cyan abc=sculk:1')
heartstone('deepsworn_heartstone', 'WLMD=sculk Gg=glow_cyan')

# Boss trophies
icon('colossus_heartrock', 'WLMD=rock Gg=ember:1', [
    '................',
    '................',
    '.....WWLLM......',
    '...WWLLLLLMM....',
    '..WLLLLMLLLLMD..',
    '..LLLLMDLLLLMD..',
    '.WLLLMDGGDGGMMD.',
    '.LLLLMDGggggMMD.',
    '.LLLLLMDggggDMD.',
    '.LLLMLLMDggDMMD.',
    '..LLLMLLMDDMMDD.',
    '..LLMMMLLMMMDD..',
    '...MMMMMMMMDD...',
    '....DDDDDDDD....',
    '................',
    '................',
], outline=True)
icon('gale_eye', 'WLMD=gale abc=ice:2 k=ink:3', [
    '................',
    '................',
    '.....WWLLLM.....',
    '...WWLLLLLLMM...',
    '..WLLLaaabLLMM..',
    '..WLLabbbbbLMD..',
    '.WLLabbaaabbMMD.',
    '.LLLabakkcabMMD.',
    '.LLLabakkcabMMD.',
    '.LLLLbbcccbMMDD.',
    '..LLLLbbbbMMMD..',
    '..LMLLLMMMMMDD..',
    '...MMMMMMMDDD...',
    '.....DDDDDD.....',
    '................',
    '................',
], outline=True)
icon('wyrm_cinder_heart', 'WL=magma kcn=char:0 Gg=ember:0', [
    '................',
    '....G......G....',
    '...GWG....GWG...',
    '..kcLcc..kcLcn..',
    '.kcccLckkcLcccn.',
    '.kccccLLLLcccnn.',
    '.kcLccLWWLccLcn.',
    '.kccLcLWWLcLccn.',
    '..kccLLLLLLccn..',
    '...kcccLLcccn...',
    '....kccLLccn....',
    '.....kcLLcn.....',
    '......kLLn......',
    '.......nn.......',
    '................',
    '................',
], outline=True)

# Incursions
icon('rift_shard', 'WLMD=rift G=glow_violet', [
    '................',
    '..........WL....',
    '.........WLM....',
    '........WLLMD...',
    '.......WLGLMD...',
    '......WLLGMMD...',
    '.....WLLGLMMD...',
    '....WLLLGLMD....',
    '....LLLGLMMD....',
    '...WLLLLMMD.....',
    '...LLLLMMD......',
    '..WLLMMMD.......',
    '..LMMMDD........',
    '..MDD...........',
    '................',
    '................',
], outline=True)
icon('rime_crystal', 'WLMD=ice', [
    '................',
    '.......W........',
    '......WLM.......',
    '......WLM.......',
    '..W...WLMD..W...',
    '..WL..WLMD.WLM..',
    '..WLM.WLMD.WLM..',
    '..LLM.LLMD.LMD..',
    '...LMDLLMDLLMD..',
    '...LLMLLMDLMD...',
    '....LLLLMMMD....',
    '....WLLLMMMD....',
    '...WLLLLMMMDD...',
    '...DDDDDDDDDD...',
    '................',
    '................',
], outline=True)
icon('thorn_bloom', 'WLMD=thorn lmd=dark_leaf:1 G=glow_red:0', [
    '................',
    '.....W...W......',
    '....WLM.WLM.....',
    '...WLLLMLLMD....',
    '...LLMGGMMMD....',
    '..WLLMGGMLMMD...',
    '...LLLMMLMMD....',
    '....LMDMMDD.....',
    '.....MDlDD......',
    '.......lm..l....',
    '.....l.lm.lm....',
    '.....mllmlm.....',
    '.......lmm......',
    '.......lm.......',
    '.......lm.......',
    '................',
], outline=True)
icon('sandglass_grain', 'WLMD=sand abc=oak:1 G=glow_gold', [
    '................',
    '...aaaaaaaaab...',
    '...abbbbbbbbc...',
    '....WLLLLLLM....',
    '....LGGGGGGM....',
    '.....LGGGGM.....',
    '......LGGM......',
    '.......GM.......',
    '.......GM.......',
    '......LGLM......',
    '.....LLGLLM.....',
    '....WLGGGLMM....',
    '....LGGGGGGM....',
    '...aaaaaaaaab...',
    '...abbbbbbbbc...',
    '................',
], outline=True)
icon('wrack_pearl', 'WLMD=teal_pearl lm=wrack:1', [
    '................',
    '................',
    '..........l.....',
    '..l.......lm....',
    '..lm..WWLMlm....',
    '...lmWWLLLMM....',
    '...lWWLLLLLMM...',
    '....WLLLLLLMM...',
    '....LLLLLLMMD...',
    '...lLLLLLMMMDl..',
    '..lmlMLLMMMDlml.',
    '.lmllmMMMMDlmlm.',
    '.mlmlmlmlmlmlm..',
    '..mmmmmmmmmmm...',
    '................',
    '................',
], outline=True)
icon('scorch_glass', 'WLMD=scorch G=glow_gold:0', [
    '................',
    '................',
    '.......WWL......',
    '......WLLLM.....',
    '.....WLGLLMM....',
    '....WLLLLLLMD...',
    '...WLLLLGLLMD...',
    '...LLGLLLLMMD...',
    '..WLLLLLLLMMMD..',
    '..LLLLLGLMMMMD..',
    '..LLLLLLMMMMDD..',
    '...LLMMMMMMDD...',
    '....MMMMMDDD....',
    '......DDDD......',
    '................',
    '................',
], outline=True)
icon('gloom_spore', 'WLMD=gloom sS=spore lm=dark_leaf:2', [
    '................',
    '................',
    '......WWLM......',
    '....WWLLLLMM....',
    '...WLLsLLLLMM...',
    '..WLLLLLLsLLMD..',
    '..LLsLLLLLLMMD..',
    '..LLLLLLsLMMMD..',
    '..LLLsLLLLMMDD..',
    '...LLLLMMMMDD...',
    '....MMMMMDDD....',
    '......lmm.......',
    '......lm........',
    '.....lmm........',
    '................',
    '................',
], outline=True)

# Sea and lava creatures
icon('brine_scale', 'WLMD=brine', [
    '................',
    '................',
    '....WWLLLLMM....',
    '...WLLLLLLLLM...',
    '..WLLMMMMMMLLM..',
    '..WLMLLLLLLMLMD.',
    '..LLMLLLLLLMLMD.',
    '..LLLMMMMMMLLMD.',
    '..LLMLLLLLLMMMD.',
    '...LMLLLLLLMMD..',
    '...LLMMMMMMMMD..',
    '....LMLLLLMMD...',
    '.....MMMMMMD....',
    '.......MDD......',
    '................',
    '................',
], outline=True)
icon('abyssal_ink', 'WLMD=ink G=glow_violet:1 qp=glass:1 kd=leather:2', [
    '................',
    '................',
    '......kkkd......',
    '......kkdd......',
    '......qqpp......',
    '.....qqqppp.....',
    '....qWLLLLMp....',
    '...qWLLLLLLMp...',
    '...qLLGLLLLMp...',
    '...qLGGLLLMMp...',
    '...qLLLLLMMDp...',
    '....qMMMMMDp....',
    '.....pppppp.....',
    '................',
    '................',
    '................',
], outline=True)
icon('magma_scale', 'WLMD=magma k=char:1', [
    '................',
    '................',
    '....WWLLLLMM....',
    '...WLLLkLLLLM...',
    '..WLLLkLLLkLLM..',
    '..WLkkLLLkkLLMD.',
    '..LLLLkLLkLLLMD.',
    '..LLLLLkkLLLMMD.',
    '..LLkLLkLLLkMMD.',
    '...LLkkLLkkLMD..',
    '...LLLLkkLLMMD..',
    '....LLLkLLMMD...',
    '.....MMkMMMD....',
    '.......MDD......',
    '................',
    '................',
], outline=True)
icon('molten_fin', 'WLMD=magma k=char:1', [
    '................',
    '..W.............',
    '..WL............',
    '..WLL...........',
    '..LkLL..........',
    '..LLkLL.........',
    '..LLLkLM........',
    '..LkLLkLM.......',
    '..LLkLLkLM......',
    '..LLLkLLkMM.....',
    '..LLLLkLLkMM....',
    '..LLLLLkLLkMD...',
    '..MMMMMMkMMMMD..',
    '..DDDDDDDDDDDDD.',
    '................',
    '................',
], outline=True)

# Tokens
icon('hunt_token', 'WLMD=oak s=string:2 k=leather:3', [
    '................',
    '.......s........',
    '......s.s.......',
    '.....s...s......',
    '......WLM.......',
    '....WWLLLMM.....',
    '...WLLLkLLLM....',
    '...WLLkkkLLMD...',
    '...LLkLkLkLMD...',
    '...LLLLkLLMMD...',
    '...LLLLkLLMMD...',
    '....LLkLkMMD....',
    '.....LLMMMD.....',
    '.......DD.......',
    '................',
    '................',
], outline=True)
icon('nemesis_sigil', 'WLMD=nemesis k=char:2 G=glow_red:1', [
    '................',
    '................',
    '.....WWLLLM.....',
    '...WWLLkLLLMM...',
    '..WLLLLkLLLLMM..',
    '..WLkkLkLkkLMD..',
    '.WLLLkkkkkLLMMD.',
    '.LLLkkGkGkkLMMD.',
    '.LkkkkkkkkkkkMD.',
    '.LLLkkkkkkkLMMD.',
    '..LLLkLkLkLMMD..',
    '..LMLLLkLLMMDD..',
    '...MMMMkMMMDD...',
    '.....DDDDDD.....',
    '................',
    '................',
], outline=True)

# Underground Auction lots
icon('overclock_coil', 'WLMD=copper abc=gunmetal G=glow_cyan', [
    '................',
    '.........G......',
    '........GG......',
    '......aabG......',
    '......abbc......',
    '....WWLLLLMM....',
    '....DDDDDDDD....',
    '....WWLLLLMM....',
    '....DDDDDDDD....',
    '....WWLLLLMM....',
    '....DDDDDDDD....',
    '....WWLLLLMM....',
    '....DDDDDDDD....',
    '......abbc......',
    '.....aabbcc.....',
    '................',
], outline=True)
icon('wyrmsoul_prism', 'WLMD=scorch Gg=ember:0', [
    '................',
    '.......WL.......',
    '.......WLM......',
    '......WLLM......',
    '......WLLMD.....',
    '.....WLLGMD.....',
    '.....WLGgMD.....',
    '....WLLGgMMD....',
    '....WLGggGMD....',
    '...WLLGggGMMD...',
    '...WLLLGGMMMD...',
    '..WLLLLLMMMMMD..',
    '..LLLLLMMMMMDD..',
    '..DDDDDDDDDDDD..',
    '................',
    '................',
], outline=True)
icon('crownwire_filament', 'WLMD=gold G=glow_gold:0', [
    '................',
    '................',
    '...W...W...W....',
    '...LM.WLM.WM....',
    '...LMWLLMWLM....',
    '...LLLMLLLMD....',
    '...WMMMMMMMD....',
    '..WLDDDDDDDDM...',
    '..LM........LM..',
    '..WLLLLLLLLLMD..',
    '...DDDDDDDDDD...',
    '...WLLLLLLLLM...',
    '..LMDDDDDDDDLM..',
    '...WLLLLLLLMD...',
    '....DDDDDDDD....',
    '................',
], outline=True)
icon('drowned_lodestone', 'WLMD=rock abc=iron:1 lm=dark_leaf:1 G=glow_cyan', [
    '................',
    '................',
    '..l.............',
    '..lm.WWLLLLMM...',
    '...lWLLLLLLLMM..',
    '..WLLLLLLLLLMMD.',
    '..aaaaabbbbbbcc.',
    '..LLLLLGGLMMMMD.',
    '..LLLLGllGMMMMD.',
    '..LLlmLGGLMMlMD.',
    '..LlmLLLLMMMlmD.',
    '..aaaaabbbbbbcc.',
    '..LmLMMMMMMMmDD.',
    '...lDDDDDDDDmD..',
    '................',
    '................',
], outline=True)
icon('runic_keystone', 'WLMD=stone G=glow_violet', [
    '................',
    '................',
    '..WWLLLLLLLLMM..',
    '..WLLLLLLLLLLM..',
    '..WLLGGLLGGLMD..',
    '...LLGLLLLGLMD..',
    '...WLLLGGLLMD...',
    '...LLLGLLGLMD...',
    '....LLLLLLMD....',
    '....WLGGGLMD....',
    '....LLLGLLMD....',
    '.....LLLLMD.....',
    '.....MMMMDD.....',
    '................',
    '................',
    '................',
], outline=True)
