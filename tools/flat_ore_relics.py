"""The eight element relics (VoidOreRelics): one small piece per void element, made from its pure form.

MFLUX made implants and trinkets from what the other worlds held, and the chip still reads a piece of an element it was tuned to.
Each relic has its own silhouette so the eight read apart in a bag: locket, cage, whetstone, tuning fork, lens, feather, seed
and hollow. Light comes from the upper left.
"""

from flat import icon

icon('kerrite_locket', 'WLMD=kerrite cC=iron:2', [
    '................',
    '.......cCCc.....',
    '......c....C....',
    '......C....C....',
    '.......cCCc.....',
    '........cC......',
    '......WWWLL.....',
    '.....WLLLLLM....',
    '....WLLWLLLMM...',
    '....LLWLLLMMM...',
    '....LLLLLMMMD...',
    '....LLLLMMMDD...',
    '.....LMMMMDD....',
    '......MMDDD.....',
    '................',
    '................',
], outline=True)

icon('sulphine_cage', 'WLMD=sulphine cC=iron:2', [
    '................',
    '.......cC.......',
    '......c..C......',
    '....ccccccCC....',
    '....c..WL..C....',
    '....c.WLLM.C....',
    '....cWLLMMMC....',
    '....cLLWMMDC....',
    '....cLMMMDDC....',
    '....c.MMDD.C....',
    '....c..MD..C....',
    '....ccccCCCC....',
    '................',
    '................',
    '................',
    '................',
], outline=True)

icon('vantite_whetstone', 'LMD=vantite gG=vantite_gold', [
    '................',
    '................',
    '...........gG...',
    '..........gLM...',
    '.........gLMD...',
    '........gLMMD...',
    '.......gLMMD....',
    '......gLMMD.....',
    '.....gLMMD......',
    '....gLMMD.......',
    '...gLMMD........',
    '..gLMMD.........',
    '..LMMD..........',
    '...DD...........',
    '................',
    '................',
], outline=True)

icon('orrel_fork', 'WLMD=orrel aA=orrel_in', [
    '................',
    '...WL......WL...',
    '...LM......LM...',
    '...LM......LM...',
    '...LM......LM...',
    '...LM......MD...',
    '...LM......MD...',
    '...LMM....MMD...',
    '....LMMMMMMD....',
    '.....MMMMMD.....',
    '.......MD.......',
    '.......MD.......',
    '.......MD.......',
    '......aMDA......',
    '......aaAA......',
    '................',
], outline=True)

icon('lumenite_lens', 'WLMD=lumenite cC=iron:1', [
    '................',
    '.....cccc.......',
    '....cWWLLc......',
    '...cWWLLLMc.....',
    '..cWWLLLLMMc....',
    '..cWLLLLLMMc....',
    '..cLLLLLMMDc....',
    '..cLLLLMMMDc....',
    '...cLMMMMDc.....',
    '....cMMDDc......',
    '.....cccCCC.....',
    '..........CC....',
    '...........CC...',
    '............CC..',
    '................',
    '................',
], outline=True)

icon('marrowstone_feather', 'WLMD=marrow_stone a=marrow_red', [
    '................',
    '............WL..',
    '..........WLLM..',
    '.........WLaLM..',
    '........WLaLMM..',
    '.......WLaLMM...',
    '......WLaLMMD...',
    '.....WLaLMMD....',
    '....WLaMMMD.....',
    '....LaMMMD......',
    '...LaMMDD.......',
    '...aMDD.........',
    '..a.............',
    '.a..............',
    '................',
    '................',
], outline=True)

icon('quarkite_seed', 'WLMD=quarkite p=quark_pink cC=iron:2', [
    '................',
    '................',
    '.....c.cC.C.....',
    '.....cWLLMC.....',
    '....cWLpLMMC....',
    '...WLLLLMMpMD...',
    '...LLpLMMMMDD...',
    '...LLLMMpMDDD...',
    '...LMMMMMDDpD...',
    '...MMpMMDDDDD...',
    '....MMDDDpDD....',
    '....cMDDDDDC....',
    '.....cDDDDC.....',
    '.....c.cC.C.....',
    '................',
    '................',
], outline=True)

icon('nullium_hollow', 'WL=null_rim MD=nullium v=nullium:4', [
    '................',
    '.......WL.......',
    '......WLLM......',
    '.....WLvvMD.....',
    '....WLvvvvMD....',
    '...WLvvvvvvMD...',
    '..WLvvvWvvvvMD..',
    '..LMvvvvvvvvDD..',
    '...MDvvvvvvDD...',
    '....MDvvvvDD....',
    '.....MDvvDD.....',
    '......MDDD......',
    '.......DD.......',
    '................',
    '................',
    '................',
], outline=True)
