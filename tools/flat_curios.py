"""Curios (Curios.java): everyday things from the copies that came out a little wrong. Each one is drawn as the ordinary
thing first, with the one detail that is off."""

from flat import icon, ramp

ramp('apple', 'FF8A7A', 'E8343A', 'B21A2E', '700E1E', '380610')
ramp('flesh_apple', 'FFFDEA', 'F6EAC0', 'DCC890', 'A89058')
ramp('stem', 'A07A4A', '6A4A2A', '3E2A16')
ramp('crust', 'F0D4A0', 'D8AA68', 'B48048', '7E5A34', '403020')
ramp('feather_white', 'FFFFFF', 'EEF2F8', 'C8D0DC', '8E98AA', '4A5060')
ramp('wick', '3A3A3A', '1A1A1A')
ramp('frost_flame', 'FFFFFF', 'C8F0FF', '7ACCF4')
ramp('candle', 'FFFFFF', 'F0F2F8', 'CED4E0', '9AA2B4', '50566A')
ramp('egg', 'FFFFFF', 'F8F0E0', 'E2D4BA', 'B0A084', '5E5444')
ramp('bell', 'FFF4C0', 'E8CC6A', 'C09A3A', '86641E', '42300C')
ramp('hollow', '2A2018', '140E0A')
ramp('key', 'FFF0B0', 'DCB45A', 'A88030', '6E5018', '36260A')
ramp('glass_feather', 'FFFFFF', 'E4F8FF', 'B4E4F8', '78B8DC', '3A6E90')
ramp('clock_face', 'FFFFFF', 'F2EEE0', 'D8D0B8', 'A89E84')
ramp('map_sea', 'B8E0F4', '7AB8E0')
ramp('map_land', 'C8E08A', '8AB458')
ramp('cover', 'D87A5A', 'A8483A', '7A2C26', '4E1A18', '260C0C')
ramp('frame', 'FFE8A0', 'E0B44A', 'A87C24', '6E4E12', '362408')
ramp('canvas', '5A6A5A', '3A4A40', '243028')
ramp('sitter', 'C89070', '8A4A3A', '5A2E26')

icon('seedless_apple', 'Rr=apple:1 o=apple:3 fF=flesh_apple:1 k=stem:1 lm=leaf:1', [
    '................',
    '........k.......',
    '........klm.....',
    '...RRRR.kRRRr...',
    '..RRfffRRfffrr..',
    '..RfffffffffFr..',
    '.RffffffffffFFr.',
    '.RfffffffffFFFr.',
    '.RfffffffffFFFr.',
    '.RffffffffFFFFr.',
    '..RffffffFFFFr..',
    '..rRfffFFFFFrr..',
    '...rrRRRRrrrr...',
    '.....oooooo.....',
    '................',
    '................',
], outline=True)
icon('almost_bread', 'WLMD=crust', [
    '................',
    '................',
    '................',
    '................',
    '.....WWWLLLL....',
    '...WWLLLLLLLLM..',
    '..WLLDLLLDLLLMD.',
    '.WLLLLDLLLDLLMD.',
    '.LLLLLLDLLLDLMD.',
    '.LLLLLLLLLLLMMD.',
    '.MLLLLLLLLLMMDD.',
    '..MMMMMMMMMMDD..',
    '...DDDDDDDDDD...',
    '................',
    '................',
    '................',
], outline=True)
icon('twice_fletched_arrow', 'WLM=feather_white s=stem:0 S=stem:1 r=apple:1', [
    '................',
    '..........W.W...',
    '..........WLWL..',
    '...........LrMW.',
    '..........WsrLM.',
    '.........sS..M..',
    '........sS......',
    '.......sS.......',
    '......sS........',
    '.....sS.........',
    '..W.sS..........',
    '.WLrsW..........',
    'WLrLM...........',
    '.WLMW...........',
    '..M.M...........',
    '................',
], outline=True)
icon('cold_candle', 'WLMD=candle Ff=frost_flame k=wick', [
    '................',
    '.......F........',
    '......FFf.......',
    '......FFf.......',
    '.......f........',
    '.......k........',
    '.....WLLLM......',
    '.....WLLMM......',
    '.....WLLMD......',
    '.....LLLMD......',
    '.....WLLMD......',
    '.....LLMMD......',
    '.....LLMMD......',
    '....WLLLMMD.....',
    '....DDDDDDD.....',
    '................',
], outline=True)
icon('egg_within_an_egg', 'WLMD=egg wlm=tawny:0 k=hollow', [
    '................',
    '.......wwl......',
    '......wwwll.....',
    '......wwwwl.....',
    '..WL..wwwwl.LM..',
    '..WLkwwwwwlkLM..',
    '..WLkwwwwllkLMD.',
    '..LLkkwwllkkLMD.',
    '..LLLkkkkkkLMMD.',
    '..LLLLLLLLLLMMD.',
    '...LLLLLLLLMMD..',
    '...MLLLLLLMMDD..',
    '....MMMMMMMDD...',
    '......DDDDD.....',
    '................',
    '................',
], outline=True)
icon('quiet_bell', 'WLMD=bell k=hollow', [
    '................',
    '.......WL.......',
    '......WL.M......',
    '......LMMD......',
    '.....WLLMMD.....',
    '....WLLLLMMD....',
    '....WLLLLMMD....',
    '....LLLLLMMD....',
    '...WLLLLLLMMD...',
    '...LLLLLLMMMD...',
    '..WLLLLLLLMMMD..',
    '.WLLLLLLLLMMMMD.',
    '.DkkkkkkkkkkkkD.',
    '..DDDDDDDDDDDD..',
    '................',
    '................',
], outline=True)
icon('doorless_key', 'WLMD=key', [
    '................',
    '..WLLM..........',
    '.WL..LM.........',
    '.L.WL.MD........',
    '.L.LM.MD........',
    '.WM..MD.........',
    '..MMMDLM........',
    '......WLM.......',
    '.......WLM......',
    '........WLM.....',
    '.........WLM....',
    '..........WLMD..',
    '.........WLMLD..',
    '..........MDLM..',
    '...........MD...',
    '................',
], outline=True)
FEATHER = [
    '................',
    '............WL..',
    '..........WWLsM.',
    '.........WLLsMD.',
    '........WLLsMMD.',
    '.......WLLsMMD..',
    '......WLLsMMD...',
    '.....WLLsMMD....',
    '....WL.sMMD.....',
    '...WLLsMMD......',
    '...LLsM.D.......',
    '...LsMMD........',
    '..sMMDD.........',
    '.s..............',
    's...............',
    '................',
]
icon('glass_feather', 'WLMD=glass_feather s=glass:3', FEATHER, outline=True)
icon('thirteen_hour_clock', 'WLMD=gold fFk=clock_face:1 h=ink:2 r=apple:2', [
    '................',
    '................',
    '.....WWLLLM.....',
    '...WWfhffhfMM...',
    '..WLhffhfffhMM..',
    '..WffffhfffffMD.',
    '.WLhffffhffffhD.',
    '.LffffffhhhfffD.',
    '.LhfffffrffffhD.',
    '.LffffffffffhMD.',
    '..LhffffffffMD..',
    '..LMfhfffhfFMD..',
    '...MMffhffMDD...',
    '.....DDDDDD.....',
    '................',
    '................',
], outline=True)
icon('mirrored_map', 'WLMD=paper sS=map_sea gG=map_land r=apple:1', [
    '................',
    '................',
    '..WLLLLLLLLLLM..',
    '..LssssggGsssM..',
    '..LsssgggGssSM..',
    '..LssggGGssSSM..',
    '..LsggGGsssSSM..',
    '..LsgGGssrsSSM..',
    '..LsgGsssSSSSM..',
    '..LssGGsssSSSM..',
    '..LsssggGssSSM..',
    '..LssssgGsSSSM..',
    '..LMMMMMMMMMMD..',
    '................',
    '................',
    '................',
], outline=True)
icon('one_page_book', 'WLMD=cover pP=paper:1 r=ribbon:0 g=gold:1', [
    '................',
    '................',
    '................',
    '....WWLLLLLLM...',
    '...WLLLLLLLLMp..',
    '..WLLLgggLLMDp..',
    '..LLLLgLgLLMDp..',
    '..LLLLgggLLMDp..',
    '..LLLLLLLLLMDp..',
    '..LLLLLLLLLMDP..',
    '..LLLLLLLLLMDP..',
    '..LLLLLLLLMMDP..',
    '..MMMMMMMMMMDP..',
    '.......rr.......',
    '.......r........',
    '................',
], outline=True)
icon('faceless_portrait', 'WLMD=frame c=canvas:0 h=pelt_mark:0 f=paper:1 sS=sitter:1 k=oak:3', [
    '................',
    '................',
    '..WWLLLLLLLLLM..',
    '..LccccccccccD..',
    '..LhhcchhcchhD..',
    '..LffccffccffD..',
    '..LffccffccffD..',
    '..LsScsSScssSD..',
    '..LsSssSSssSSD..',
    '..LkkkkkkkkkkD..',
    '..LkkkkkkkkkkD..',
    '..LMMMMMMMMMMD..',
    '..DDDDDDDDDDDD..',
    '................',
    '................',
    '................',
], outline=True)
