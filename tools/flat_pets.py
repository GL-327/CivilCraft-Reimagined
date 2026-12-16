"""Pets made at the Runic Altar (PetKennel.java) and the copy fragment. Each pet is one plush body with its own ears, one
extra (wings, a tail, a shell or claws) and its own two colour ramps, laid out from the small parts below."""

from flat import icon, ramp

ramp('shard_rose', 'FFF0FF', 'E8C4FF', 'B47AF0', '7A3EB8', '3A1A66')

BODY = [
    '................',
    '................',
    '................',
    '....LLLLLLLL....',
    '...LLLLLLLLLL...',
    '...LLkLLLLkLL...',
    '...LLLLAALLLL...',
    '...WLLLaaLLLM...',
    '....LLLLLLLM....',
    '...MLLLLLLLLM...',
    '..MLLWWWWLLLMM..',
    '..MLWWWWWWLLMD..',
    '..MLWWWWWWLLMD..',
    '..MMLWWWWLLMDD..',
    '...DMMMMMMMDD...',
    '................',
]

EARS = {
    'none': [],
    'pointy': [(1, '....M......M....'), (2, '...MLM....MLM...')],
    'round': [(1, '...MM......MM...'), (2, '..MLLM....MLLM..')],
    'long': [(0, '....ML....LM....'), (1, '....ML....LM....'), (2, '....MLM..MLM....')],
    'horns': [(1, '..Aa........aA..'), (2, '...Aa......aA...')],
    'antenna': [(0, '..a..........a..'), (1, '...a........a...'), (2, '....a......a....')],
    'crest': [(1, '......AA........'), (2, '.....AAAA.......')],
}

EXTRAS = {
    'none': [],
    'wings': [(9, 'Aa............aA'), (10, 'AAa..........aAA'), (11, 'AAa..........aAA'), (12, '.Aa..........aA.')],
    'tail': [(11, '..............Aa'), (12, '..............AA'), (13, '...............a')],
    'shell': [(10, '....AAAAAAAA....'), (11, '....AaAAAAaA....'), (12, '....AAaAAaAA....'), (13, '.....aAAAAa.....')],
    'claws': [(8, '.AA..........AA.'), (9, 'AAa..........aAA'), (10, '.Aa..........aA.')],
}


def lay(rows, parts):
    rows = list(rows)
    for y, line in parts:
        rows[y] = ''.join(under if over == '.' else over for over, under in zip(line, rows[y]))
    return rows


def pet(name, ears, extra, body, accent):
    rows = lay(lay(BODY, EARS[ears]), EXTRAS[extra])
    icon(name, 'WLMD=%s Aa=%s:1 k=1A1626' % (body, accent), rows, outline=True)


PETS = [
    ('pet_tick_mouse', 'round', 'tail', 'brass', 'iron'),
    ('pet_hourglass_beetle', 'antenna', 'shell', 'wheat', 'obsidian'),
    ('pet_bellwether_lamb', 'round', 'none', 'paper', 'gold'),
    ('pet_pendulum_bat', 'pointy', 'wings', 'ink', 'amethyst'),
    ('pet_sundial_cat', 'pointy', 'tail', 'gold', 'copper'),
    ('pet_metronome_heron', 'crest', 'wings', 'steel', 'ember'),
    ('pet_orrery_moth', 'antenna', 'wings', 'amethyst', 'glow_gold'),
    ('pet_shroud_hound', 'pointy', 'tail', 'rot', 'bone'),
    ('pet_silkstep_jumper', 'antenna', 'claws', 'coal', 'redstone'),
    ('pet_rattle_magpie', 'crest', 'wings', 'ink', 'bone'),
    ('pet_gelatin_frog', 'none', 'none', 'slime', 'leaf'),
    ('pet_veilstep_fox', 'pointy', 'tail', 'obsidian', 'ender'),
    ('pet_tithe_boar', 'round', 'claws', 'copper', 'gold'),
    ('pet_hush_axolotl', 'horns', 'none', 'salmon', 'wax'),
    ('pet_bramble_fawn', 'horns', 'tail', 'leather', 'oak_wood'),
    ('pet_mourner_crow', 'crest', 'wings', 'coal', 'obsidian'),
    ('pet_tidepool_crab', 'none', 'claws', 'redstone', 'copper'),
    ('pet_ashwing_imp', 'horns', 'wings', 'ember', 'coal'),
    ('pet_parley_parrot', 'crest', 'wings', 'emerald', 'redstone'),
    ('pet_plated_ant', 'antenna', 'shell', 'oak_bark', 'iron'),
    ('pet_mirror_terrier', 'pointy', 'tail', 'iron', 'steel'),
    ('pet_left_hare', 'long', 'tail', 'string', 'wax'),
    ('pet_seedpod_wren', 'crest', 'wings', 'leather', 'leaf'),
    ('pet_salt_gull', 'crest', 'wings', 'glass', 'steel'),
    ('pet_kiln_gecko', 'none', 'tail', 'copper', 'wheat'),
    ('pet_cold_ember_fox', 'pointy', 'tail', 'steel', 'glow_cyan'),
    ('pet_folio_skink', 'none', 'tail', 'paper', 'ink'),
    ('pet_sapwood_owlet', 'horns', 'none', 'oak_wood', 'wheat'),
    ('pet_rustback_crab', 'none', 'claws', 'salmon', 'stone'),
    ('pet_slack_gull', 'crest', 'wings', 'cod', 'steel'),
    ('pet_fleetfoot_hare', 'long', 'tail', 'wheat', 'paper'),
    ('pet_hearth_hedgehog', 'round', 'shell', 'leather', 'ember'),
    ('pet_seam_badger', 'round', 'none', 'coal', 'iron'),
    ('pet_fourleaf_rabbit', 'long', 'tail', 'emerald', 'gold'),
    ('pet_lectern_toad', 'none', 'none', 'leaf', 'ink'),
    ('pet_granary_vole', 'round', 'tail', 'oak_wood', 'wheat'),
    ('pet_heartwood_squirrel', 'pointy', 'tail', 'carrot', 'oak_bark'),
    ('pet_kingfisher', 'crest', 'wings', 'diamond', 'carrot'),
]

for entry in PETS:
    pet(*entry)

icon('copy_fragment', 'WLMD=shard_rose Gg=glow_cyan', [
    '................',
    '.......WW.......',
    '......WLLM......',
    '.....WLLGLM.....',
    '.....WLGLMM.....',
    '....WLLGLMDM....',
    '....WLGgLMDD....',
    '...WLLGLMMMD....',
    '...LLGgLMMDD....',
    '...LLGLMMMDD....',
    '....LGLMMMD.....',
    '....LLMMMDD.....',
    '.....MMDDD......',
    '......MDD.......',
    '.......D........',
    '................',
], outline=True)
