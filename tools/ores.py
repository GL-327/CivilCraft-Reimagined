"""The eight elements the old research company dug out of the void, raw and refined (OreElements).

Each element is something the empty space held before our universe's energy filled it, and the company's machines dig it up.
The raw drop is a rough chunk. The refined form has a clean shape of its own, so the eight read apart in a row:
bar, flask, heavy ingot, cut gem, crystal, brick, orb and shard. Light comes from the upper left.
Blocks are drawn small and placed on the 16 square by place(), which checks every row is as wide as the first.
"""

from flat import icon, ramp

ramp('kerrite', 'F4F8FC', 'C6D4E2', '9AACC2', '6C7E98', '3A465C')
ramp('sulphine', 'FFFFCC', 'FFEE3A', 'E6C010', 'AC8408', '584004')
ramp('vantite', '8E7CB0', '64548A', '3E3260', '261C40', '0C0714')
ramp('orrel', 'E4FFDC', '8CE8A0', '3CB870', '1C7C50', '0A3C2C')
ramp('lumenite', 'FFFFFF', 'C8F0FF', '78C8FF', '3C84E0', '16328C')
ramp('marrow_stone', 'FFFFF4', 'ECE4D0', 'C8BCA0', '9A8C70', '4C4034')
ramp('quarkite', '6A6484', '413B58', '282338', '16121F', '050309')
ramp('nullium', '5A4A80', '382A5C', '221840', '120C26', '030208')
# Accent ramps end in a dark tone so the outline next to them stays dark.
ramp('vantite_gold', 'FFEC9A', 'D8AC3C', '5A4410')
ramp('orrel_in', 'D4FFE8', '5CE0A0', '2C9468', '0A3C2C')
ramp('marrow_red', 'EE5A56', 'A02838', '4C4034')
ramp('quark_spark', 'E0B8FF', 'A058F4', '4A1E78')
ramp('quark_pink', 'FF80E4', 'C82CA8', '4A1E78')
ramp('null_rim', 'F6ECFF', 'B890FF', '030208')
ramp('flask_glass', 'F4FFFF', '5C8AA8', 'BCE4F0', '2C4458')
ramp('flask_cork', 'D8B078', 'A8803E', '3A2410')


def place(block, x, y):
    """A block of rows laid on the 16 square with its top left at x, y."""
    width = len(block[0])
    assert all(len(row) == width for row in block), block
    assert x + width <= 16 and y + len(block) <= 16, (x, y, width, len(block))
    rows = ['.' * 16 for _ in range(16)]
    for i, row in enumerate(block):
        rows[y + i] = '.' * x + row + '.' * (16 - x - width)
    return rows


# Raw drops: rough chunks, each with its own tell.

icon('raw_kerrite', 'WLMDO=kerrite', place([
    '..WWL.......',
    '.WWLLLLWW...',
    'WLLLLMLLLLM.',
    'WLLMLLLLLMMM',
    'LLLLLLLMMLMM',
    '.LLMLLMMMMMD',
    '.LLLMMMOMMDD',
    'LLMMMMMMOMDD',
    '.MMMDDDMDMD.',
    '....DDDDDD..',
], 2, 3), outline=True)

icon('raw_sulphine', 'WLMDO=sulphine', place([
    '.....W......',
    '....WL..W...',
    '....LM.WL...',
    '.W..LMDLLM..',
    'WL.WLMDLMM..',
    'LLWLLMDMMMD.',
    'LLLMMMMMMMDD',
    '.LMMMMMMMDDD',
    '.MMMMMDDDDDD',
    '..DDDDDDDDD.',
], 2, 3), outline=True)

icon('raw_vantite', 'WLMDO=vantite gG=vantite_gold', place([
    '....LLLL....',
    '..LLLMMMLL..',
    '.LMMMMMMMMLL',
    'LMMgMMMMMMMM',
    'LMMMMMDMMGMD',
    'MMMMMMDDMMMD',
    'MMDMMMMDDDDD',
    '.MDDDMMDDGDD',
    '..DDDDDDDDD.',
    '....DDDDDD..',
], 2, 3), outline=True)

icon('raw_orrel', 'WLMDO=orrel Ee=orrel_in', place([
    '..WWL.......',
    '.WLLLLLMM...',
    'WLLWWLLLLMM.',
    'WLWWEELLLMMM',
    'LLLEEELLLMMD',
    'LLLLEEELMMMD',
    '.LLLLLLMMMDD',
    '.LMMMMMMDDDD',
    '..MMMDDDDDD.',
    '....DDDDD...',
], 2, 3), outline=True)

icon('raw_lumenite', 'WLMDO=lumenite', place([
    '......W.....',
    '.....WLW....',
    '..W..WLM..W.',
    '.WLW.LLM.WLM',
    '.WLLWLMMWLLM',
    'WLLLLLLMLLMM',
    'LWWLLMMMMMMD',
    '.LLWMMMMMMDD',
    '..LMMMMMMDD.',
    '...MMMDDDD..',
], 2, 3), outline=True)

icon('raw_marrowstone', 'WLMDO=marrow_stone Rr=marrow_red', place([
    '...WWLL.....',
    '.WWLLLLLMM..',
    'WLLLRLLLLMM.',
    'WLLLLRLLLMMM',
    'LLrRLrRLMMMD',
    'LLLLRrLMMMMD',
    '.LLLMRMMMMDD',
    '.LMMMMMRMDDD',
    '..MMMDDrDDD.',
    '....DDDDDD..',
], 2, 3), outline=True)

icon('raw_quarkite', 'WLMDO=quarkite Pp=quark_spark Qq=quark_pink', place([
    '....LLLL....',
    '..LLLMMMLL..',
    '.LMMMMPMMLL.',
    'LMMQMMMMMMMM',
    'LMMMMMDMpMMD',
    'MMpMMMDDMMMD',
    'MMDMMMMDDQDD',
    '.MDDDMMDDDDD',
    '..DDDDDpDDD.',
    '....DDDDDD..',
], 2, 3), outline=True)

icon('raw_nullium', 'WLMDO=nullium Rr=null_rim', place([
    '...rRRr.....',
    '.rRMMMMMDD..',
    'rRMMMMMMMMD.',
    'RMMMrRRrMMDD',
    'RMMrOOOOrMMD',
    'rMMRODOOrMDD',
    '.MMrOOOORMDD',
    '.MDMrrRRMDDD',
    '..DDDMMDDDD.',
    '....DDDDDD..',
], 2, 3), outline=True)

# Refined forms: one clean shape each.

icon('pure_kerrite', 'WLMDO=kerrite', place([
    '.WWWWWWWWWWWW.',
    'WLLLLLLLLLLLLM',
    'LLLLLLLLLLLLMM',
    'LLLLLLLLLLLLMD',
    'LLMMMMMMMMMMMD',
    'MMMMMMMMMMMMDD',
    '.DDDDDDDDDDDD.',
], 1, 5), outline='square')

icon('pure_sulphine', 'WLMDO=sulphine gGa=flask_glass cC=flask_cork', place([
    '....cccc....',
    '....cCCc....',
    '...gggggG...',
    '....gaaG....',
    '....gaaG....',
    '...gaaaaG...',
    '..gaWLWLaG..',
    '.gaLWLMLLMG.',
    '.gLLWLMMLMG.',
    'gaLLMMLMMDMG',
    'gLMMMMMMMMDG',
    'gMMMMDMMDDDG',
    '.gMMDDDDDDG.',
    '..GGDDDDGG..',
], 2, 1), outline=True)

icon('pure_vantite', 'WLMDO=vantite gG=vantite_gold', place([
    '...WWWWWWWW...',
    '..WLLLLLLLLM..',
    '.WLLLgLLLLLLM.',
    'WWWWWWWWWWWWMD',
    'LLLLLLLLLLLMMD',
    'LgLLMMMMLLLMMD',
    'LLLMMMMMMMMMDD',
    'MMMMMMMMMMMMDD',
    'MMMMMMMMMMMDDD',
    'DDDDDDDDDDDDDD',
], 1, 3), outline='square')

icon('pure_orrel', 'WLMDO=orrel Ee=orrel_in', place([
    '..WWWWWWWW..',
    '.WLLLLLLLLM.',
    'WLLEEEEEEEMM',
    'WLEEWWWWWEMD',
    'WLEEWeeeWEMD',
    'LLEEWeeeWEDD',
    'LLEEWWWWWEDD',
    'LMEEEEEEEEDD',
    '.MMMMMMMMDD.',
    '..DDDDDDDD..',
], 2, 3), outline=True)

icon('pure_lumenite', 'WLMDO=lumenite', place([
    '....W....',
    '...WLM...',
    '...WLM...',
    '..WWLLM..',
    '..WLWLM..',
    '.WLLWLMM.',
    '.WLLWLMD.',
    '.LLLWMMD.',
    '.LLLWMMD.',
    '.LLMWMDD.',
    '..LMMMDD.',
    '..MMMDD..',
    '...DDD...',
], 3, 1), outline=True)

icon('pure_marrowstone', 'WLMDO=marrow_stone R=marrow_red', place([
    '...WWWWWWWWWW.',
    '..WLLRLLLLLLM.',
    '.WLLLRLLLLLMM.',
    'WLLLLLLLLLMMD.',
    'LLLRLLLLLLMMD.',
    'LLRRLLLRRLMMD.',
    'LLLRRLLRLLMMD.',
    'MMMMRRMMMMMD..',
    'MMMMMMMMMMD...',
    'DDDDDDDDDD....',
], 1, 3), outline=True)

icon('pure_quarkite', 'WLMDO=quarkite Pp=quark_spark Qq=quark_pink', place([
    '...LLLL...',
    '..LMMMMD..',
    '.LMMPMMMD.',
    'LMMMMMMQMD',
    'LMMMMMMMMD',
    'MMQMMMMMDD',
    'MMMMMpMMDD',
    '.MMMMMMDD.',
    '..DDDDDD..',
    '...DDDD...',
], 3, 3), outline=True)

icon('pure_nullium', 'WLMDO=nullium Rr=null_rim', place([
    '......R..',
    '.....RMr.',
    '....RMMDr',
    '...RMMMDr',
    '...RMMDDr',
    '..RMMDDDr',
    '..RMMODDr',
    '.RMMDDDDr',
    '.RMDDDODr',
    'RMMDDDDDr',
    'rRMDDDDr.',
    '.rRDDDr..',
    '..rrRr...',
], 3, 1), outline=True)
