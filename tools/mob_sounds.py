"""Writes assets/civilcraft/sounds.json: civilcraft:mob.<id>.ambient/hurt/death/step for every custom mob.

No audio is added. Each event mixes two to four of the game's own sound files at pitches of its own.
Inputs: tools/mob_ids.tsv (id, name, entity, family; dumped from MobType.all() by a one-off test run)
and src/test/resources/vanilla_sound_files.txt (the game's sound files; every name used is checked against it).
Run: python tools/mob_sounds.py     When a mob is added, re-dump mob_ids.tsv and run it again (MobSoundsTest fails until then).
"""
import hashlib, json, os, random, re

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
VANILLA = set(open(os.path.join(ROOT, 'src/test/resources/vanilla_sound_files.txt')).read().split())
OUT = os.path.join(ROOT, 'src/main/resources/assets/civilcraft/sounds.json')
KINDS = ['ambient', 'hurt', 'death', 'step']


def fam(ambient, hurt, death, step):
    return {'ambient': ambient, 'hurt': hurt, 'death': death, 'step': step}


# A base is "folder/name" (every numbered variant is used) with an optional @pitch and ~volume.
F = {
    'person': fam(['mob/villager/idle@1.0', 'mob/wandering_trader/idle@0.9', 'mob/villager/haggle@0.85', 'mob/wandering_trader/no@0.95'],
                  ['mob/villager/hit', 'mob/wandering_trader/hurt@0.9', 'mob/villager/no@1.1'],
                  ['mob/villager/death', 'mob/wandering_trader/death@0.9', 'mob/zombie_villager/death@1.3'],
                  ['step/cloth@1.0~0.6', 'step/wood@1.2~0.5', 'step/stone@1.4~0.5']),
    'illager': fam(['mob/vindication_illager/idle', 'mob/pillager/idle@0.9', 'mob/evocation_illager/idle@0.8'],
                   ['mob/vindication_illager/hurt', 'mob/pillager/hurt@0.9', 'mob/evocation_illager/hurt@0.85'],
                   ['mob/vindication_illager/death', 'mob/pillager/death@0.9', 'mob/evocation_illager/death@0.8'],
                   ['step/cloth@0.8~0.6', 'step/stone@1.1~0.5', 'step/gravel@1.3~0.5']),
    'paper': fam(['item/book/open_flip@0.9', 'entity/itemframe/rotate_item@1.1', 'item/bundle/insert@1.2', 'step/scaffold@1.5~0.5'],
                 ['entity/itemframe/remove_item@1.0', 'item/book/close_put@1.1', 'item/bundle/remove_one@1.3'],
                 ['entity/itemframe/break@0.9', 'entity/painting/break@1.0', 'item/book/close_put@0.7'],
                 ['step/cloth@1.5~0.5', 'step/scaffold@1.6~0.4', 'item/bundle/insert@1.7~0.4']),
    'glass': fam(['block/amethyst/resonate@1.1', 'block/amethyst/shimmer@1.0', 'block/bell/resonate@1.6~0.6', 'block/amethyst_cluster/place@1.2'],
                 ['block/amethyst/break@1.1', 'random/glass@1.0', 'block/decorated_pot/shatter@1.3'],
                 ['random/glass@0.8', 'block/decorated_pot/shatter@0.9', 'block/amethyst/break@0.7'],
                 ['block/amethyst/step@1.2~0.6', 'block/decorated_pot/step@1.4~0.5', 'step/stone@1.8~0.4']),
    'bell': fam(['block/bell/resonate@0.9', 'block/bell/bell_use@0.8', 'block/amethyst/resonate@0.6'],
                ['block/bell/bell_use@1.2', 'random/anvil_land@1.5~0.6', 'block/chain/break@1.0'],
                ['block/bell/bell_use@0.6', 'random/anvil_break@1.2~0.7', 'block/bell/resonate@0.5'],
                ['block/chain/step@0.9~0.6', 'step/stone@1.0~0.5', 'block/bell/resonate@1.8~0.2']),
    'machine': fam(['mob/irongolem/walk@0.6~0.6', 'block/chain/step@0.7', 'block/lodestone/lock@0.8', 'block/copper_door/toggle@0.7'],
                   ['mob/irongolem/hit@1.0', 'mob/irongolem/damage@1.1', 'random/anvil_land@1.2~0.6', 'block/iron/break@1.2'],
                   ['mob/irongolem/death@0.9', 'random/anvil_break@1.0~0.8', 'block/iron/break@0.7'],
                   ['mob/irongolem/walk@0.9~0.7', 'block/iron/step@1.0', 'block/chain/step@1.1', 'block/copper/step@0.9']),
    'clockwork': fam(['block/copper_bulb/toggle@1.2', 'block/lodestone/lock@1.3', 'block/chain/step@1.5', 'block/copper_door/toggle@1.4'],
                     ['block/copper_statue/hit@1.2', 'block/chain/break@1.2', 'block/copper/break@1.3'],
                     ['block/copper_statue/break@1.0', 'block/copper_bulb/break@0.9', 'block/chain/break@0.8'],
                     ['block/copper/step@1.4~0.6', 'block/chain/step@1.6~0.5', 'block/copper_grate/step@1.3~0.5']),
    'bone': fam(['mob/skeleton/say', 'mob/stray/idle@1.1', 'mob/bogged/ambient@0.9', 'block/bone_block/step@0.7'],
                ['mob/skeleton/hurt', 'mob/stray/hurt@1.1', 'block/bone_block/break@1.0'],
                ['mob/skeleton/death', 'mob/stray/death@0.9', 'block/bone_block/break@0.7'],
                ['mob/skeleton/step', 'mob/stray/step@1.1', 'block/bone_block/step@1.0']),
    'frost': fam(['mob/stray/idle@0.9', 'mob/frostbite/ambient@1.0', 'block/amethyst/resonate@0.7~0.5'],
                 ['mob/stray/hurt@0.9', 'mob/frostbite/hurt@1.0', 'entity/ice_ball/hit@1.1'],
                 ['mob/stray/death@0.8', 'mob/frostbite/death@1.0', 'block/amethyst/break@0.6'],
                 ['mob/stray/step@1.0', 'mob/frostbite/step@0.9', 'step/snow@1.0~0.6']),
    'witherbone': fam(['mob/wither_skeleton/idle', 'mob/wither/idle@1.2~0.6', 'mob/skeleton/say@0.7'],
                      ['mob/wither_skeleton/hurt', 'mob/wither/hurt@1.2~0.6', 'mob/skeleton/hurt@0.8'],
                      ['mob/wither_skeleton/death', 'mob/wither/death@1.3~0.6', 'mob/skeleton/death@0.7'],
                      ['mob/wither_skeleton/step', 'mob/skeleton/step@0.8', 'block/soul_sand/step@0.9~0.6']),
    'zombie': fam(['mob/zombie/say', 'mob/zombie_villager/say@0.9', 'mob/husk/idle@0.9'],
                  ['mob/zombie/hurt', 'mob/zombie_villager/hurt@0.9', 'mob/husk/hurt@0.9'],
                  ['mob/zombie/death', 'mob/zombie_villager/death@0.9', 'mob/husk/death@0.9'],
                  ['mob/zombie/step', 'mob/husk/step@0.9', 'step/gravel@0.8~0.5']),
    'husk': fam(['mob/husk/idle', 'mob/camel_husk/ambient@1.3~0.6', 'mob/zombie/say@0.8'],
                ['mob/husk/hurt', 'mob/camel_husk/hurt@1.3~0.6', 'mob/zombie/hurt@0.8'],
                ['mob/husk/death', 'mob/camel_husk/death@1.3~0.6', 'mob/zombie/death@0.8'],
                ['mob/husk/step', 'step/sand@1.0~0.6', 'mob/zombie/step@0.9']),
    'drowned': fam(['mob/drowned/idle', 'mob/drowned/water/idle@0.9', 'liquid/water@1.0~0.4'],
                   ['mob/drowned/hurt', 'mob/drowned/water/hurt@0.9', 'liquid/splash@1.0~0.5'],
                   ['mob/drowned/death', 'mob/drowned/water/death@0.9', 'liquid/heavy_splash@1.2~0.5'],
                   ['mob/drowned/step', 'liquid/swim@1.0~0.3', 'step/wet_grass@1.0~0.5']),
    'spider': fam(['mob/spider/say', 'mob/silverfish/say@0.9', 'block/cobweb/step@1.0~0.6'],
                  ['mob/spider/say@1.2', 'mob/silverfish/hit@1.0', 'block/cobweb/break@1.0'],
                  ['mob/spider/death', 'mob/silverfish/kill@0.9', 'block/cobweb/break@0.8'],
                  ['mob/spider/step', 'mob/silverfish/step@0.9', 'block/cobweb/step@1.1~0.5']),
    'slime': fam(['mob/slime/big@1.0', 'mob/slime/small@0.9', 'block/honeyblock/step@0.8'],
                 ['mob/slime/attack@1.0', 'mob/slime/small@1.1', 'block/honeyblock/break@1.0'],
                 ['mob/slime/big@0.7', 'mob/slime/attack@0.7', 'block/honeyblock/break@0.7'],
                 ['mob/slime/small@1.0~0.7', 'block/honeyblock/step@1.0', 'block/mud/step@1.0']),
    'magma': fam(['mob/magmacube/big', 'mob/magmacube/small@0.9', 'block/furnace/fire_crackle@0.8~0.6'],
                 ['mob/magmacube/small@1.1', 'mob/magmacube/big@1.1', 'liquid/lavapop@1.0'],
                 ['mob/magmacube/big@0.7', 'liquid/lavapop@0.7', 'mob/blaze/death@0.7~0.6'],
                 ['mob/magmacube/jump@1.0~0.7', 'block/netherrack/step@1.0', 'block/nether_bricks/step@0.9']),
    'fire': fam(['mob/blaze/breathe', 'block/furnace/fire_crackle@1.0', 'block/candle/ambient@0.8~0.6'],
                ['mob/blaze/hit', 'random/fizz@1.2~0.6', 'block/candle/extinguish@1.0'],
                ['mob/blaze/death', 'random/fizz@0.8~0.7', 'liquid/lavapop@0.9'],
                ['block/netherrack/step@1.0~0.6', 'block/nether_bricks/step@1.1~0.5', 'block/basalt/step@1.0~0.5']),
    'void': fam(['mob/endermen/idle', 'mob/endermen/stare@1.3~0.5', 'block/end_portal/endportal@1.2~0.4', 'mob/endermen/portal@1.0~0.6'],
                ['mob/endermen/hit', 'mob/endermen/scream@1.4~0.6'],
                ['mob/endermen/death', 'mob/endermen/scream@0.6~0.7'],
                ['step/stone@0.8~0.5', 'step/sand@0.8~0.5', 'mob/endermen/portal@1.8~0.2']),
    'shulker': fam(['entity/shulker/ambient', 'entity/shulker/open@0.9~0.5', 'block/amethyst/resonate@0.6~0.5'],
                   ['entity/shulker/hurt', 'entity/shulker/hurt_closed@1.0', 'block/chest/close@0.8'],
                   ['entity/shulker/death', 'entity/shulker/close@0.7', 'block/chest/close@0.6'],
                   ['entity/shulker/close@1.2~0.4', 'step/stone@1.0~0.5', 'block/chest/open@1.4~0.3']),
    'witch': fam(['entity/witch/ambient', 'block/brewing_stand/brew@1.0~0.6', 'item/bottle/fill@0.9~0.6'],
                 ['entity/witch/hurt', 'item/bottle/empty@1.0', 'mob/villager/no@0.7'],
                 ['entity/witch/death', 'item/bottle/fill_dragonbreath@0.9', 'mob/evocation_illager/death@1.0'],
                 ['step/cloth@0.9~0.6', 'step/wet_grass@1.0~0.5', 'step/gravel@1.0~0.4']),
    'ghast': fam(['mob/ghast/moan', 'mob/happy_ghast/ambient@0.8', 'mob/ghastling/ghastling@0.7'],
                 ['mob/ghast/scream@1.0', 'mob/happy_ghast/hurt@0.8', 'mob/ghastling/hurt@0.7'],
                 ['mob/ghast/death', 'mob/happy_ghast/death@0.8', 'mob/ghastling/death@0.8'],
                 ['step/cloth@0.6~0.4', 'mob/phantom/flap@0.7~0.5']),
    'phantom': fam(['mob/phantom/idle', 'mob/phantom/flap@0.8~0.7', 'mob/breeze/idle_air@0.8'],
                   ['mob/phantom/hurt', 'mob/breeze/hurt@0.9', 'mob/vex/hurt@0.7'],
                   ['mob/phantom/death', 'mob/breeze/death@0.9', 'mob/vex/death@0.7'],
                   ['mob/phantom/flap@1.0~0.4', 'mob/breeze/slide@1.0~0.3']),
    'ghost': fam(['mob/vex/idle', 'mob/allay/idle_without_item@0.7', 'mob/breeze/idle@0.7', 'block/sculk_sensor/sculk_clicking@0.6~0.5'],
                 ['mob/vex/hurt', 'mob/allay/hurt@0.7', 'block/sculk_sensor/break@1.0~0.6'],
                 ['mob/vex/death', 'mob/allay/death@0.7', 'block/sculk/break@0.9'],
                 ['step/cloth@0.7~0.4', 'block/pale_hanging_moss/pale_hanging_moss@0.9~0.3', 'block/sculk_sensor/sculk_clicking@0.5~0.2']),
    'allay': fam(['mob/allay/idle_without_item', 'mob/allay/idle_with_item@1.1', 'block/amethyst/shimmer@1.2~0.5'],
                 ['mob/allay/hurt', 'block/amethyst/break@1.4~0.6'],
                 ['mob/allay/death', 'block/amethyst/break@1.0~0.6'],
                 ['step/cloth@1.4~0.3', 'mob/bat/takeoff@1.4~0.3']),
    'hoglin': fam(['mob/hoglin/idle', 'mob/zoglin/idle@0.9', 'mob/hoglin/angry@0.8'],
                  ['mob/hoglin/hurt', 'mob/zoglin/hurt@0.9', 'mob/hoglin/attack@1.0'],
                  ['mob/hoglin/death', 'mob/zoglin/death@0.9'],
                  ['mob/hoglin/step', 'mob/zoglin/step@0.9', 'block/netherrack/step@0.8~0.5']),
    'ravager': fam(['mob/ravager/idle', 'mob/ravager/roar@0.8~0.6', 'mob/hoglin/idle@0.6'],
                   ['mob/ravager/hurt', 'mob/ravager/stun@1.0', 'mob/hoglin/hurt@0.6'],
                   ['mob/ravager/death', 'mob/hoglin/death@0.6'],
                   ['mob/ravager/step', 'mob/hoglin/step@0.7', 'step/stone@0.6~0.6']),
    'goat': fam(['mob/goat/idle', 'mob/goat/scream@0.9~0.7', 'mob/llama/idle@0.9'],
                ['mob/goat/hurt', 'mob/goat/screaming_hurt@1.0', 'mob/llama/hurt@1.0'],
                ['mob/goat/death', 'mob/goat/screaming_death@1.0', 'mob/llama/death@1.0'],
                ['mob/goat/step', 'mob/llama/step@1.0', 'step/stone@1.0~0.4']),
    'wolf': fam(['mob/wolf/classic/growl', 'mob/wolf/grumpy/growl@0.9', 'mob/wolf/big/panting@1.0~0.6', 'mob/wolf/angry/growl@0.8'],
                ['mob/wolf/classic/hurt', 'mob/wolf/grumpy/hurt@0.9', 'mob/wolf/big/hurt@0.8'],
                ['mob/wolf/classic/death', 'mob/wolf/grumpy/death@0.9', 'mob/wolf/big/death@0.8'],
                ['mob/wolf/step', 'step/grass@1.0~0.5', 'step/gravel@1.0~0.4']),
    'bear': fam(['mob/polarbear/idle', 'mob/polarbear/warning@0.9~0.6', 'mob/panda/idle@0.7'],
                ['mob/polarbear/hurt', 'mob/panda/hurt@0.7'],
                ['mob/polarbear/death', 'mob/panda/death@0.7'],
                ['mob/polarbear/step', 'mob/panda/step@0.9', 'step/snow@0.8~0.6']),
    'piglin': fam(['mob/piglin/idle', 'mob/piglin/jealous@0.9', 'mob/piglin_brute/idle@0.9', 'mob/piglin/admire@1.0'],
                  ['mob/piglin/hurt', 'mob/piglin_brute/hurt@0.9', 'mob/piglin/angry@1.1'],
                  ['mob/piglin/death', 'mob/piglin_brute/death@0.9'],
                  ['mob/piglin/step', 'mob/piglin_brute/step@0.9', 'step/stone@0.9~0.4']),
    'strider': fam(['mob/strider/idle', 'mob/strider/happy@0.8', 'liquid/lava@1.0~0.3'],
                   ['mob/strider/hurt', 'mob/strider/retreat@0.9'],
                   ['mob/strider/death', 'liquid/lavapop@0.8'],
                   ['mob/strider/step', 'mob/strider/step_lava@0.9~0.7']),
    'guardian': fam(['mob/guardian/guardian_idle', 'mob/guardian/elder_idle@0.9', 'mob/guardian/land_idle@1.0', 'liquid/water@0.8~0.3'],
                    ['mob/guardian/guardian_hit', 'mob/guardian/elder_hit@0.9', 'mob/guardian/land_hit@1.0'],
                    ['mob/guardian/guardian_death', 'mob/guardian/elder_death@0.9', 'mob/guardian/land_death@1.0'],
                    ['mob/guardian/flop@1.0~0.6', 'liquid/swim@1.0~0.3', 'step/wet_grass@0.9~0.5']),
    'warden': fam(['mob/warden/ambient_@1.0', 'mob/warden/nearby_close_@0.9', 'mob/warden/heartbeat_@1.0~0.6'],
                  ['mob/warden/hurt_@1.0', 'mob/warden/agitated_@0.8~0.7'],
                  ['mob/warden/death_@1.0', 'mob/warden/roar_@0.8~0.7'],
                  ['mob/warden/step_@1.0', 'block/sculk/step@0.8~0.6']),
    'golem': fam(['mob/irongolem/walk@0.5~0.6', 'mob/irongolem/repair@0.7~0.6', 'block/deepslate/step@0.6'],
                 ['mob/irongolem/hit@0.8', 'mob/irongolem/damage@0.8', 'block/deepslate/break@0.7'],
                 ['mob/irongolem/death@0.7', 'block/deepslate/break@0.5', 'random/anvil_break@0.6~0.7'],
                 ['mob/irongolem/walk@0.7~0.7', 'block/deepslate/step@0.7', 'block/tuff/step@0.7']),
    'stone': fam(['block/deepslate/step@0.5~0.7', 'block/tuff/break@0.6~0.7', 'block/calcite/step@0.6~0.6'],
                 ['block/deepslate/break@1.0', 'block/tuff/break@1.0', 'block/calcite/break@1.0'],
                 ['block/deepslate/break@0.6', 'block/tuff/break@0.6', 'block/calcite/break@0.7'],
                 ['block/deepslate/step@0.8', 'block/tuff/step@0.9', 'step/stone@0.8']),
    'bird': fam(['mob/parrot/idle', 'mob/parrot/fly@0.9~0.5', 'mob/bat/idle@1.3~0.5'],
                ['mob/parrot/hurt', 'mob/bat/hurt@1.2'],
                ['mob/parrot/death', 'mob/bat/death@1.2'],
                ['mob/parrot/step@1.0~0.6', 'mob/chicken/step@1.1~0.6']),
    'sheep': fam(['mob/sheep/say', 'mob/cow/say@1.3', 'mob/goat/idle@1.3~0.5'],
                 ['mob/sheep/say@1.2', 'mob/cow/hurt@1.2'],
                 ['mob/sheep/say@0.7', 'mob/cow/hurt@0.8'],
                 ['mob/sheep/step', 'step/grass@1.0~0.5']),
    'cloth': fam(['entity/cushion/sit@0.9~0.7', 'mob/sheep/say@0.7~0.6', 'step/cloth@0.8~0.7', 'item/bundle/insert@0.8~0.7'],
                 ['entity/cushion/place@1.0', 'mob/sheep/say@1.3~0.6', 'item/bundle/remove_one@1.0'],
                 ['entity/cushion/break@0.9', 'mob/sheep/say@0.6~0.7', 'item/bundle/drop_contents@0.9'],
                 ['step/cloth@1.0~0.7', 'entity/cushion/place@1.2~0.5', 'step/cloth@1.4~0.5']),
    'doorwood': fam(['block/wooden_door/open@0.9', 'block/wooden_door/close@0.9', 'block/wooden_trapdoor/open@0.8', 'mob/creaking/creaking_idle@1.2~0.5'],
                    ['block/wooden_door/close@1.2', 'block/wooden_trapdoor/close@1.1', 'entity/armorstand/hit@1.0'],
                    ['block/wooden_door/close@0.6', 'entity/armorstand/break@0.8', 'block/wooden_trapdoor/open@0.6'],
                    ['step/wood@1.0~0.7', 'block/wooden_trapdoor/close@1.4~0.3', 'step/ladder@1.0~0.5']),
    'creaking': fam(['mob/creaking/creaking_idle', 'mob/creaking/creaking_sway@0.9~0.6', 'block/cherry_wood/step@0.7~0.5'],
                    ['mob/creaking/creaking_twitch', 'mob/creaking/creaking_attack@0.9', 'block/cherry_wood/break@0.9'],
                    ['mob/creaking/creaking_death', 'block/cherry_wood/break@0.6'],
                    ['mob/creaking/creaking_step', 'block/cherry_wood/step@0.8~0.7']),
    'plant': fam(['block/moss/step@0.8~0.7', 'block/cherry_leaves/step@0.7~0.7', 'block/bamboo/step@0.8~0.6', 'block/pale_hanging_moss/pale_hanging_moss@0.8~0.5'],
                 ['block/moss/break@1.0', 'block/cherry_leaves/break@1.0', 'block/bamboo_wood/break@1.0'],
                 ['block/moss/break@0.7', 'block/cherry_leaves/break@0.7', 'block/bamboo_wood/break@0.6'],
                 ['step/grass@1.0~0.6', 'block/moss/step@1.0~0.6', 'step/wet_grass@0.9~0.5']),
    'pottery': fam(['block/decorated_pot/step@0.7~0.7', 'block/decorated_pot/insert@0.8', 'block/decorated_pot/insert_fail@0.7', 'block/furnace/fire_crackle@0.7~0.4'],
                   ['block/decorated_pot/break@1.0', 'block/decorated_pot/insert_fail@1.1', 'block/mud_bricks/break@1.0'],
                   ['block/decorated_pot/shatter@0.8', 'block/decorated_pot/break@0.7', 'block/mud_bricks/break@0.7'],
                   ['block/decorated_pot/step@1.0~0.7', 'block/mud_bricks/step@1.0~0.6', 'step/gravel@0.8~0.4']),
    'breath': fam(['random/breath@0.8', 'mob/horse/breathe@0.8', 'mob/panda/pant@0.8', 'mob/wolf/classic/panting@0.7~0.6'],
                  ['mob/horse/breathe@1.2', 'mob/panda/sneeze@1.0~0.6', 'random/breath@1.2'],
                  ['mob/horse/death@0.7~0.6', 'random/breath@0.5', 'mob/panda/death@0.7'],
                  ['step/cloth@0.8~0.5', 'mob/horse/soft@0.9~0.5', 'random/breath@1.0~0.3']),
    'static': fam(['block/sculk_sensor/sculk_clicking@1.4', 'random/fizz@1.6~0.5', 'block/conduit/short@1.5~0.6', 'block/copper_bulb/toggle@1.6~0.5'],
                  ['random/fizz@1.8', 'block/sculk_sensor/sculk_clicking_stop@1.6', 'block/conduit/attack@1.4~0.6'],
                  ['random/fizz@0.8', 'block/conduit/deactivate@1.3', 'block/sculk_sensor/break@1.0'],
                  ['block/sculk_sensor/sculk_clicking@1.8~0.4', 'step/stone@1.3~0.4', 'random/click@1.5~0.4']),
    'drip': fam(['block/pointed_dripstone/drip_water@1.0~0.6', 'liquid/water@1.2~0.4', 'block/pointed_dripstone/land@1.0~0.5'],
                ['block/pointed_dripstone/land@1.2', 'liquid/splash@1.2~0.6', 'block/pointed_dripstone/drip_water@1.4'],
                ['liquid/heavy_splash@1.0~0.6', 'block/pointed_dripstone/land@0.7', 'liquid/splash@0.8'],
                ['block/pointed_dripstone/drip_water@0.8~0.6', 'step/wet_grass@1.0~0.5', 'liquid/splash@1.5~0.3']),
    'rope': fam(['entity/leashknot/leash@0.9', 'block/chain/step@0.8~0.6', 'entity/leashknot/unleash@0.8', 'step/ladder@0.8~0.5'],
                ['entity/leashknot/break@1.0', 'block/chain/break@1.0', 'step/ladder@1.2'],
                ['entity/leashknot/break@0.7', 'block/chain/break@0.7', 'step/scaffold@0.8'],
                ['step/ladder@1.0~0.6', 'block/chain/step@1.0~0.5', 'step/scaffold@1.1~0.5']),
    'chest': fam(['block/chest/open@0.9~0.6', 'block/chest/close@0.9~0.6', 'block/enderchest/open@0.8~0.5', 'block/vault/ambient@0.9~0.6'],
                 ['block/chest/close@1.2', 'block/vault/insert_fail@1.0', 'block/chest/close_locked@1.0'],
                 ['block/chest/open@0.7', 'block/vault/break@0.9', 'block/enderchest/close@0.7'],
                 ['step/wood@0.8~0.6', 'block/vault/step@0.8~0.5', 'block/chest/close@1.5~0.3']),
    'toy': fam(['block/chain/step@1.6~0.6', 'block/copper/step@1.7~0.6', 'block/lantern/place@1.5~0.6', 'entity/armorstand/hit@1.6~0.5'],
               ['block/lantern/break@1.3', 'entity/armorstand/hit@1.4', 'block/chain/break@1.5'],
               ['block/lantern/break@1.0', 'entity/armorstand/break@1.2', 'block/copper/break@1.2'],
               ['block/copper/step@1.6~0.6', 'block/chain/step@1.8~0.5', 'step/wood@1.6~0.4']),
    'sea': fam(['mob/squid/ambient', 'mob/dolphin/idle_water@0.8~0.6', 'liquid/water@0.8~0.4', 'mob/glow_squid/ambient@0.8'],
               ['mob/squid/hurt', 'mob/glow_squid/hurt@0.9', 'entity/fish/hurt@0.8'],
               ['mob/squid/death', 'mob/glow_squid/death@0.9', 'mob/dolphin/death@0.8'],
               ['entity/fish/flop@0.9~0.6', 'liquid/swim@0.9~0.3', 'step/wet_grass@0.8~0.5']),
    'shell': fam(['mob/turtle/idle', 'mob/armadillo/ambient@0.8', 'mob/nautilus/ambient@0.9'],
                 ['mob/turtle/hurt', 'mob/armadillo/hurt@0.9', 'mob/nautilus/hurt@0.9'],
                 ['mob/turtle/death', 'mob/armadillo/death@0.9', 'mob/nautilus/death@0.9'],
                 ['mob/turtle/walk', 'mob/armadillo/step@0.9', 'mob/nautilus/swim@1.0~0.3']),
    'banner': fam(['step/cloth@0.7~0.7', 'item/shield/block@0.6~0.5', 'mob/horse/armor@0.8', 'entity/armorstand/hit@0.7~0.6'],
                  ['item/shield/block@1.0', 'entity/armorstand/hit@0.9'],
                  ['entity/armorstand/break@0.8', 'item/shield/block@0.7'],
                  ['step/cloth@0.9~0.6', 'step/wood@0.9~0.5']),
}

# First matching rule wins. Matched against the id.
RULES = [
    (r'^again_bellringer', 'bell'), (r'^saltglass_low_note', 'bell'),
    (r'^again_ennis|^again_upstairs|^again_census', 'person'),
    (r'^blank_|^paper_dunes_|^season_almanac|^truenorth_filing', 'paper'),
    (r'^almost_', 'ghost'), (r'^kept_light', 'glass'), (r'^negative_strobe|^negative_afterimage', 'glass'),
    (r'^negative_sitter', 'person'), (r'^negative_undeveloped', 'paper'),
    (r'^bonewood_|^bone_|^left_surveyor', 'bone'),
    (r'^bottom_inspector', 'clockwork'), (r'^bottom_', 'machine'),
    (r'^coldfire_stoker', 'fire'), (r'^coldfire_cold_stove', 'machine'), (r'^coldfire_sweep', 'person'), (r'^coldfire_', 'frost'),
    (r'^doors_', 'doorwood'),
    (r'^drysea_shellback', 'shell'), (r'^drysea_netman', 'rope'), (r'^drysea_', 'drowned'),
    (r'^end_lampbearer', 'shulker'), (r'^end_threadmite', 'spider'), (r'^end_', 'void'),
    (r'^fairground_ringmasters_coat', 'cloth'), (r'^fairground_', 'person'),
    (r'^faller_ropehand|^faller_man', 'rope'), (r'^faller_cutter', 'illager'), (r'^faller_', 'person'),
    (r'^hangingsea_hookjaw', 'sea'), (r'^hangingsea_glimmer', 'glass'), (r'^hangingsea_', 'drowned'),
    (r'^kilnworld_fireman', 'fire'), (r'^kilnworld_stoker', 'fire'), (r'^kilnworld_', 'pottery'),
    (r'^lastreading_counter', 'clockwork'), (r'^lastreading_', 'person'),
    (r'^left_hander|^left_backwalker', 'person'), (r'^left_your_left', 'illager'),
    (r'^lung_', 'breath'),
    (r'^nursery_tidier', 'person'), (r'^nursery_drummer', 'toy'), (r'^nursery_', 'cloth'),
    (r'^orrery_moon', 'glass'), (r'^orrery_remainder', 'person'), (r'^orrery_', 'clockwork'),
    (r'^overgrowth_pruner', 'person'), (r'^overgrowth_double_oak', 'creaking'), (r'^overgrowth_', 'plant'),
    (r'^rustsea_pilot', 'person'), (r'^rustsea_', 'machine'),
    (r'^saltglass_', 'glass'),
    (r'^seamline_', 'cloth'),
    (r'^season_leaf_heap', 'plant'), (r'^season_snowcomer', 'frost'), (r'^season_sunstruck', 'husk'), (r'^season_observer', 'illager'),
    (r'^static_', 'static'),
    (r'^steps_', 'stone'),
    (r'^stoppedstorm_dripper', 'drip'), (r'^stoppedstorm_last_bolt', 'static'), (r'^stoppedstorm_', 'person'),
    (r'^surface_glint', 'glass'), (r'^surface_underhand', 'illager'), (r'^surface_', 'drowned'),
    (r'^truenorth_', 'clockwork'),
    (r'^twin_', 'person'),
    (r'^worn_', 'cloth'),
    (r'^tribute_chest', 'chest'), (r'^marshal_banner', 'banner'), (r'^storm_totem', 'static'),
    (r'^rift_curse_totem|^stone_colossus|^colossus_|^stone_thrall|^benchmark', 'golem'),
    (r'^rift_anchor|^stacked', 'stone'),
    (r'^rift_wrack_crab|^brine_crawler', 'shell'),
    (r'^rift_sand_vex|^tidal_wraith', 'ghost'),
]
BY_ENTITY = {
    'zombie': 'zombie', 'zombie_villager': 'person', 'husk': 'husk', 'drowned': 'drowned', 'skeleton': 'bone', 'stray': 'frost', 'bogged': 'bone',
    'wither_skeleton': 'witherbone', 'spider': 'spider', 'cave_spider': 'spider', 'silverfish': 'spider', 'endermite': 'spider',
    'slime': 'slime', 'magma_cube': 'magma', 'enderman': 'void', 'shulker': 'shulker', 'witch': 'witch', 'ghast': 'ghast', 'blaze': 'fire',
    'phantom': 'phantom', 'vex': 'ghost', 'allay': 'allay', 'hoglin': 'hoglin', 'ravager': 'ravager', 'goat': 'goat', 'wolf': 'wolf',
    'polar_bear': 'bear', 'piglin': 'piglin', 'piglin_brute': 'piglin', 'strider': 'strider', 'guardian': 'guardian', 'elder_guardian': 'guardian',
    'warden': 'warden', 'iron_golem': 'golem', 'parrot': 'bird', 'sheep': 'sheep', 'vindicator': 'illager', 'pillager': 'illager',
}
BIG = {'ii', 'titan', 'colossus', 'king', 'tyrant', 'marshal', 'warlord', 'wyrm', 'leviathan', 'machine', 'matron', 'matriarch', 'crone', 'hulk'}
SMALL = {'spiderling', 'wisp', 'lark', 'grub', 'mite', 'ewe', 'crab', 'glimmer', 'glint', 'ghost'}


def rng(*parts):
    return random.Random(int(hashlib.sha256('|'.join(parts).encode()).hexdigest()[:12], 16))


def family_of(mob_id, entity):
    for pattern, name in RULES:
        if re.search(pattern, mob_id):
            return name
    if entity in BY_ENTITY:
        return BY_ENTITY[entity]
    raise SystemExit('no family for %s (%s)' % (mob_id, entity))


def expand(base):
    """(files, pitch, volume) of one base: the named file or every numbered variant of it."""
    volume, pitch = 1.0, 1.0
    if '~' in base:
        base, v = base.split('~')
        volume = float(v)
    if '@' in base:
        base, p = base.split('@')
        pitch = float(p)
    files = sorted(n for n in VANILLA if n == base or (n.startswith(base) and re.fullmatch(r'_?\d+', n[len(base):])))
    if not files:
        raise SystemExit('no sound file for base %s' % base)
    return files, pitch, volume


def mob_pitch(mob_id):
    mul = 0.86 + rng('pitch', mob_id).random() * 0.3
    words = set(mob_id.split('_'))
    if words & BIG:
        mul *= 0.8
    elif words & SMALL:
        mul *= 1.2
    return mul


def event(mob_id, family, kind, salt):
    r = rng(mob_id, kind, str(salt))
    bases = list(F[family][kind])
    r.shuffle(bases)
    mul = mob_pitch(mob_id)
    sounds = []
    for base in bases[:min(len(bases), 2 + r.randint(0, 2))]:
        files, pitch, volume = expand(base)
        entry = {'name': 'minecraft:' + r.choice(files), 'pitch': min(2.0, max(0.5, round(pitch * mul * (0.95 + r.random() * 0.1), 2)))}
        if volume != 1.0:
            entry['volume'] = volume
        sounds.append(entry)
    if len(sounds) < 2:
        files = expand(bases[0])[0]
        sounds.append({'name': 'minecraft:' + r.choice(files), 'pitch': round(max(0.5, sounds[0]['pitch'] * 0.93), 2)})
    return {'sounds': sounds}


def main():
    rows = [line.rstrip('\n').split('\t') for line in open(os.path.join(ROOT, 'tools/mob_ids.tsv'), encoding='utf-8') if line.strip()]
    out, seen, count = {}, set(), {}
    for mob_id, _name, entity, _family in rows:
        family = family_of(mob_id, entity)
        count[family] = count.get(family, 0) + 1
        for kind in KINDS:
            salt = 0
            while True:
                ev = event(mob_id, family, kind, salt)
                key = (kind, json.dumps(ev, sort_keys=True))
                if key not in seen:
                    seen.add(key)
                    break
                salt += 1
            for s in ev['sounds']:
                assert s['name'][len('minecraft:'):] in VANILLA, s
            out['mob.%s.%s' % (mob_id, kind)] = ev
    with open(OUT, 'w', encoding='utf-8', newline='\n') as f:
        json.dump(out, f, indent='\t')
        f.write('\n')
    print(len(rows), 'mobs,', len(out), 'events;', dict(sorted(count.items())))


if __name__ == '__main__':
    main()
