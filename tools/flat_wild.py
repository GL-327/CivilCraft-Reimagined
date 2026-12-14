"""Own icons for the wild drops that used to borrow another item's picture (DropMaterials.java plainDrop and its look-alikes).
Each one is drawn from what the item is, so a sinew is a strand, a fang is a tooth and a core is a shell. Point the item's model at
flat/<its own id> (tools/check_dupes.py lists the ones still pointing elsewhere)."""

from flat import icon, ramp

ramp('chitin', 'F2B070', 'C47A42', '8E4A26', '5A2A16', '2C130A')
ramp('taint', 'D8F09A', '8EB84A', '587C2C', '324A1C', '16240C')
ramp('hide_bone', 'FFFFF2', 'EEE6CC', 'C8BC9A', '8E8266', '4A4332')
ramp('plate', 'E4E8EE', 'AEB6C2', '7A8494', '505A6C', '262C38')
ramp('spark', 'FFFFFF', 'DFF6FF', 'A8E4F0', '70B4D0')
ramp('abyss', 'A8F0E8', '3EB8B8', '1E7A8E', '124A62', '081E30')
ramp('goldblood', 'FFF6B8', 'F8D048', 'D89A1C', '9A5E10', '4A2A08')

# Void Sinew: a long stretched tendon, twisted, with the strands coming apart at both ends and one thread humming.
icon('void_sinew', 'WLMD=null G=glow_cyan:1', [
    '................',
    '.............W.G',
    '............WLW.',
    '...........WLMD.',
    '..........WLMD..',
    '.........WLLD...',
    '........WMLD....',
    '.......WLMD.....',
    '.......WLLD.....',
    '......WMLD......',
    '.....WLMD.......',
    '....WLMD........',
    '...WLLD.........',
    '.W.WMD.W........',
    '.G.W.D.G........',
    '................',
], outline=True)

# Tainted Marrow: a snapped bone end with the marrow gone black green and leaking.
icon('tainted_marrow', 'WLMD=tusk a=taint:0 b=taint:1 c=taint:2 d=taint:3', [
    '................',
    '..WW.WW.........',
    '.WLLWLLW........',
    '.WLLLLLLW.......',
    '..WLLLLLMW......',
    '...WLLLLMMW.....',
    '....WLLLMMMW....',
    '.....WLLMMMMW...',
    '......WLMMDDMW..',
    '.......WMaabcDW.',
    '.......WDabbccD.',
    '.......WDbbccdD.',
    '........WDccdD..',
    '.........DcdD...',
    '..........cd....',
    '..........d.....',
], outline=True)

# Chitin Plate: a curved, ridged carapace plate peeled whole off a crawler.
icon('chitin_plate', 'WLMDO=chitin', [
    '................',
    '...WWWWWWWWWW...',
    '..WLLLLLWLLLMM..',
    '..WLLLLLWLLLMD..',
    '..WDDDDDDDDDDD..',
    '..WLLLLLWLLMMD..',
    '..WLLLLLWLMMMD..',
    '...WLLLLWLMMMD..',
    '...WDDDDDDDDDD..',
    '....WLLLWMMMD...',
    '....WLLLWMMD....',
    '.....WLLWMD.....',
    '......WLWD......',
    '.......WD.......',
    '................',
    '................',
], outline=True)

# Spectral Dust: a ghostly handful thrown into the air, a few grains and one drifting curl.
icon('spectral_dust', 'WLMD=FFFFFF,C4ECF8,8CC0DC,5C88B0,1E2C50', [
    '................',
    '......W.........',
    '.....WLM........',
    '......LM..W.....',
    '.....WL..LM.....',
    '....LM....M.....',
    '....LLM.........',
    '.....LLM.W......',
    '......LMLLM.....',
    '.....WLMMM......',
    '..WLLLLMMMMLM...',
    '.WLLLLLLMMMMMM..',
    '.LLLLMMMMMMMMD..',
    '..DMMMMMMMMDD...',
    '................',
    '................',
], outline=True)

# Ember Cinder: a charred lump split open, glowing like the heart of a fire.
icon('ember_cinder', 'WLMD=char G=magma:0 g=magma:1 h=magma:2', [
    '................',
    '..........G.....',
    '.....WW...g.....',
    '....WLLLW.......',
    '...WLLMLLMW.....',
    '..WLLGLMLLMW....',
    '..WLLgGLMMMD....',
    '.WLMLhgGMMMMD...',
    '.WLMMLhgGLMMD...',
    '.WLMMMMhgGMMD...',
    '..WMMMMMhgMDD...',
    '..WDMMMMMMMDD...',
    '...WDMMMMMDD....',
    '....DDDDDDD.....',
    '................',
    '................',
], outline=True)

# Frost Shard: one long icicle splinter, snapped off at the thick end.
icon('frost_shard', 'WLMD=ice', [
    '................',
    '....WWLLLLM.....',
    '....WLLLLLMD....',
    '.....WLLWLMD....',
    '.....WLLWLMD....',
    '.....WLLLLMD....',
    '......WLLLMD....',
    '......WLLWMD....',
    '......WLLMMD....',
    '.......WLLMD....',
    '.......WLMD.....',
    '.......WLMD.....',
    '........LMD.....',
    '........LD......',
    '........D.......',
    '................',
], outline=True)

# Blast Core: a round volatile shell with a lit fuse stub on top and a glowing seam splitting it.
icon('blast_core', 'WLMD=rock G=ember:0 g=ember:1 h=ember:2', [
    '................',
    '.........Gg.....',
    '........hgG.....',
    '.......WDWL.....',
    '......WLLLLLM...',
    '....WWLLLLLLMM..',
    '...WLLLLLLLGMMD.',
    '...WLLLLLLGgMMD.',
    '..WLLLLLLGgMMMD.',
    '..WLLLLLGgMMMMD.',
    '..WLLLLgGMMMMDD.',
    '...WLMMhMMMMMDD.',
    '...WMMMMMMMMDD..',
    '....DMMMMMMDD...',
    '.....DDDDDDD....',
    '................',
], outline=True)

# Raider Steel: a rough forged plate with rivets, a bent corner and a raider's brand.
icon('raider_steel', 'WLMD=plate R=wax:1 r=wax:2', [
    '................',
    '..WWWWWWWWWW....',
    '.WLLLLLLLLLLWW..',
    '.WLWLLLLLLLWLMW.',
    '.WLLLLRLLLRLLMD.',
    '.WLLLLLRLRLLLMD.',
    '.WLLLLLLrLLLLMD.',
    '.WLLLLLRLRLLLMD.',
    '.WLLLLRLLLRLLMD.',
    '.WLWLLLLLLLWMMD.',
    '.WLLLLLLLLLLMMD.',
    '..WMMMMMMMMMMDD.',
    '...DDDDDDDDDDD..',
    '................',
    '................',
    '................',
], outline=True)

# Abyssal Scale: a long teardrop scale from the deep, ridged from the root and dotted with a cold light.
icon('abyssal_scale', 'WLMDO=abyss G=glow_cyan:1', [
    '................',
    '.WW.............',
    '.WLWWW..........',
    '.WLLLLWW........',
    '..WLGLLLWW......',
    '..WLLLLLLLW.....',
    '...WLLLLMLLW....',
    '...WLLMLLLMMW...',
    '....WLLLMLLMMW..',
    '....WLMLLMMMMD..',
    '.....WMMLMMMMD..',
    '.....WMMMMMMDD..',
    '......DMMMMDD...',
    '.......DMMDD....',
    '........DD......',
    '................',
], outline=True)

# Withered Heart: a shrunken, blackened heart gone leathery, split by a pale crack and trailing one dead vessel.
icon('withered_heart', 'WLMD=char P=ossein:1 p=ossein:2', [
    '................',
    '................',
    '..WWW..WWW......',
    '.WLLLWWLLLW.....',
    '.WLLLLLLLLMW....',
    '.WLLPLLLLMMD....',
    '.WLLLPPLLMMD....',
    '..WLLLpPLMMD....',
    '..WLLLLpPMD.....',
    '...WLLLLpPD.....',
    '....WLMMMpD.....',
    '.....WMMMDD.....',
    '......DMDD......',
    '.......DD.......',
    '................',
    '................',
], outline=True)

# Storm Core: a ball of caged air with a bolt of lightning running through it and sparks off its skin.
icon('storm_core', 'WLMD=gale G=glow_gold:0 g=glow_gold:2 S=glow_white:1', [
    '.S..............',
    '.......WW.......',
    '....WWLLLLWW..S.',
    '...WLLLLLLGLMW..',
    '..WLLLLLLGgLLMW.',
    '..WLLLLLGgLLLMD.',
    '.WLLLLLGgGGLLMMD',
    '.WLLLLLLgGgLLMMD',
    '.WLLLLLGGgLLMMMD',
    '..WLLLLLLGgMMMD.',
    '..WLLLLLGgMMMDD.',
    '...WMMMGgMMMDD..',
    '....DDMMMMDDD...',
    '.S....DDDD......',
    '................',
    '................',
], outline=True)

# Apex Fang: a long straight canine, hollow at the root and sharp as a nail, one chip out of its edge.
icon('apex_fang', 'WLMD=hide_bone r=wax:2 R=wax:3', [
    '................',
    '....WWWWWW......',
    '...WLLLLLLM.....',
    '...WLDDDDLM.....',
    '...WLDRRDLMD....',
    '....WLDDLMD.....',
    '....WLLLLMD.....',
    '....WLLLLMD.....',
    '.....WLLLMD.....',
    '.....WLLMMD.....',
    '.....WLLMD......',
    '......WLMD......',
    '......WLD.......',
    '.......Lr.......',
    '.......r........',
    '................',
], outline=True)

# Primal Ichor: a heavy drop of gold blood hanging in the air with a ripple under it.
icon('primal_ichor', 'WLMDO=goldblood', [
    '................',
    '.......WL.......',
    '.......WL.......',
    '......WLLM......',
    '......WLLM......',
    '.....WLLLLM.....',
    '....WLWLLLMD....',
    '....WLLLLLMD....',
    '...WLLLLLLMMD...',
    '...WLLLLLMMMD...',
    '...WLLLLMMMMD...',
    '....DMMMMMMD....',
    '.....DDMMDD.....',
    '.WDDDD.DD.DDDDW.',
    '..DDMMDDDDMMDD..',
    '....DDDDDDDD....',
], outline=True)

# Feral Crystal: a rough red crystal grown round the mark of a claw, with a small bud off one side.
icon('feral_crystal', 'WLMD=feral', [
    '................',
    '......WW........',
    '.....WLLM.......',
    '....WLLLLM......',
    '....WLWLLMM.....',
    '...WLLWLLMMD....',
    '...WLLLLLMMD....',
    '...WLLLLMMMD.WW.',
    '...WLLLLMMD.WLM.',
    '..WLLMLMMMD.WLMD',
    '..WLLLMMMDD.LMDD',
    '..WLLMMMMDD..DD.',
    '...WMMMMDD......',
    '....DMMDD.......',
    '.....DD.........',
    '................',
], outline=True)
