package com.civilcraft.items.content;

import static com.civilcraft.stats.Stat.CRIT_CHANCE;
import static com.civilcraft.stats.Stat.CRIT_DAMAGE;
import static com.civilcraft.stats.Stat.DAMAGE;
import static com.civilcraft.stats.Stat.DEFENSE;
import static com.civilcraft.stats.Stat.FARMING_FORTUNE;
import static com.civilcraft.stats.Stat.FISHING_SPEED;
import static com.civilcraft.stats.Stat.FORAGING_FORTUNE;
import static com.civilcraft.stats.Stat.HEALTH;
import static com.civilcraft.stats.Stat.HEALTH_REGEN;
import static com.civilcraft.stats.Stat.INTELLIGENCE;
import static com.civilcraft.stats.Stat.MINING_FORTUNE;
import static com.civilcraft.stats.Stat.MINING_SPEED;
import static com.civilcraft.stats.Stat.SPEED;
import static com.civilcraft.stats.Stat.STRENGTH;

import com.civilcraft.items.Ability;
import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.ArmorLook;
import com.civilcraft.items.ArmorSet;
import com.civilcraft.items.CustomItem;
import com.civilcraft.items.ItemKind;
import com.civilcraft.items.ItemTags;
import com.civilcraft.items.Look;
import com.civilcraft.items.Rarity;
import com.civilcraft.items.Recipe;
import com.civilcraft.items.Source;
import com.civilcraft.items.Trigger;
import com.civilcraft.items.ability.gather.Buffs;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.items.ability.slayer.PlayerState;
import com.civilcraft.stats.Stat;
import com.civilcraft.stats.StatMap;
import com.civilcraft.stats.Vitals;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.DamageEvents;
import com.civilcraft.stats.damage.Hit;
import java.util.function.Consumer;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * The first things people make from the plain blocks of the first copy, before there is anything better. Copied matter is close to
 * what it was and never quite the same, so obsidian, sandstone, copper, snow, moss, mushroom, straw, dripstone and amethyst each do
 * one small odd thing. Nine light sets, the blades, bows and tools cut from the same stuff, a few charms and the field supplies.
 */
final class GroundworkGear {
	static final String BLACKGLASS = "blackglass";
	static final String DUNECUT = "dunecut";
	static final String KETTLEPLATE = "kettleplate";
	static final String SNOWPACK = "snowpack";
	static final String MOSSBACK = "mossback";
	static final String SPORECAP = "sporecap";
	static final String THATCHWORK = "thatchwork";
	static final String DRIPSPIKE = "dripspike";
	static final String CHIME = "chime";

	private static final ItemKind[] KIND = {ItemKind.HELMET, ItemKind.CHESTPLATE, ItemKind.LEGGINGS, ItemKind.BOOTS};
	private static final Item[] LEATHER = {Items.LEATHER_HELMET, Items.LEATHER_CHESTPLATE, Items.LEATHER_LEGGINGS, Items.LEATHER_BOOTS};
	private static final String[] PIECE = {"helmet", "chestplate", "leggings", "boots"};
	/** Health and defense per piece. Slightly buffed so early crafted custom sets feel rewarding over vanilla iron. */
	private static final int[][] COMMON = {{12, 8}, {18, 12}, {15, 10}, {11, 7}};
	private static final int[][] UNCOMMON = {{18, 14}, {26, 20}, {22, 17}, {16, 13}};
	/** How much of the set's material each piece takes, and how much binding. */
	private static final int[] SHARE = {5, 8, 7, 4};
	private static final int[] BIND = {1, 2, 2, 1};
	private static final double THORNS = 0.25;

	private static final class Still {
		Vec3 at = Vec3.ZERO;
		int seconds;
	}

	private static final PlayerState<Still> STILL = PlayerState.of(Still::new);
	private static boolean hooked;

	private GroundworkGear() {
	}

	static void register() {
		Buffs.init();
		armour();
		weapons();
		tools();
		charms();
		supplies();
		hooks();
		ItemTags.file("Improvised kit | Made on site", BLACKGLASS, DUNECUT, KETTLEPLATE, SNOWPACK, MOSSBACK, SPORECAP, THATCHWORK, DRIPSPIKE, CHIME,
			"blackglass_edge", "dune_scimitar", "chime_blade", "kettle_axe", "moss_maul", "icicle_shiv", "dripstone_point", "copperline_bow", "floe_bow",
			"kettle_pick", "blackglass_pick", "dune_spade", "drift_shovel", "kettle_hatchet", "moss_hatchet", "thatchers_hook", "kettle_hoe");
		ItemTags.file("Field supplies | Made on site", "field_bread", "moss_poultice", "grit_salve", "pine_tea", "seam_candle", "glow_jar",
			"breathing_reed", "down_pouch");
	}

	private static void armour() {
		set(BLACKGLASS, "Blackglass", new String[] {"Helm", "Cuirass", "Greaves", "Sabatons"}, 0x2B2238, Rarity.UNCOMMON,
			"&7Obsidian here weighs half what it should. It chips like flint.", null, null,
			"minecraft:obsidian", 4, "enchanted_string",
			"Bracing: +25 Defense & brief Resistance while you sneak.",
			player -> {
				boolean sneaking = player.isShiftKeyDown();
				Buffs.set(player, "bracing", sneaking, StatMap.of(DEFENSE, 25), BLACKGLASS);
				if (sneaking) {
					player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 40, 0, true, false, false));
				}
			});
		set(DUNECUT, "Dunecut", new String[] {"Headwrap", "Vest", "Leggings", "Sandals"}, 0xD9C38A, Rarity.COMMON,
			"&7Sandstone cut thin. It bends a little before it breaks.", SPEED, new int[] {2, 3, 3, 2},
			"minecraft:sandstone", 3, "minecraft:string",
			"Sun on Stone: +18 Speed & +6 Crit Chance in daylight under open sky.",
			player -> {
				Level level = player.level();
				boolean sun = level.isBrightOutside() && level.canSeeSky(player.blockPosition().above());
				Buffs.set(player, "sun_on_stone", sun, StatMap.of(SPEED, 18, CRIT_CHANCE, 6), DUNECUT);
			});
		set(KETTLEPLATE, "Kettleplate", new String[] {"Helm", "Breastplate", "Greaves", "Boots"}, 0xC4683C, Rarity.UNCOMMON,
			"&7Beaten copper that will not go green. The kettles are the same.", MINING_SPEED, new int[] {7, 11, 9, 7},
			"minecraft:copper_ingot", 4, "enchanted_coal",
			"Seam Sense: +25 Mining Speed, +12 Mining Fortune & Haste I below sea level.",
			player -> {
				boolean low = player.getY() < player.level().getSeaLevel();
				Buffs.set(player, "seam_sense", low, StatMap.of(MINING_SPEED, 25, MINING_FORTUNE, 12), KETTLEPLATE);
				if (low) {
					player.addEffect(new MobEffectInstance(MobEffects.HASTE, 50, 0, true, false, false));
				}
			});
		set(SNOWPACK, "Snowpack", new String[] {"Hood", "Parka", "Leggings", "Boots"}, 0xE6EEF2, Rarity.COMMON,
			"&7Packed snow that stays packed. It is never cold to wear.", null, null,
			"minecraft:snow_block", 3, "minecraft:string",
			"Sure Footing: +22 Speed & +12 Defense on snow or ice.",
			player -> {
				BlockState under = player.getBlockStateOn();
				boolean cold = under.is(BlockTags.ICE) || under.is(BlockTags.SNOW) || player.level().getBlockState(player.blockPosition()).is(Blocks.SNOW);
				Buffs.set(player, "sure_footing", cold, StatMap.of(SPEED, 22, DEFENSE, 12), SNOWPACK);
			});
		set(MOSSBACK, "Mossback", new String[] {"Cap", "Mantle", "Leggings", "Boots"}, 0x5E7D2C, Rarity.COMMON,
			"&7The moss is still growing. Trim it now and then.", null, null,
			"minecraft:moss_block", 2, "minecraft:string",
			"Overgrowth: +8 Health Regen & +10 Defense once you have stood still for 3 seconds.",
			GroundworkGear::overgrowth);
		set(SPORECAP, "Sporecap", new String[] {"Cap", "Coat", "Breeches", "Boots"}, 0xB23A2E, Rarity.COMMON,
			"&7Mushroom flesh that set hard in the dark and stayed that way.", null, null,
			"minecraft:red_mushroom", 2, "minecraft:brown_mushroom",
			"Damp Dark: +16 Defense & +12 Strength where the light is 7 or lower.",
			player -> {
				boolean dark = player.level().getMaxLocalRawBrightness(player.blockPosition()) <= 7;
				Buffs.set(player, "damp_dark", dark, StatMap.of(DEFENSE, 16, STRENGTH, 12), SPORECAP);
			});
		set(THATCHWORK, "Thatchwork", new String[] {"Hat", "Smock", "Breeches", "Clogs"}, 0xD8B24C, Rarity.COMMON,
			"&7Woven from straw. The straw is still gold a year on.", FARMING_FORTUNE, new int[] {5, 7, 6, 5},
			"minecraft:hay_block", 1, "minecraft:string",
			"Field Hand: +25 Farming Fortune & +10 Speed while standing on farmland.",
			player -> Buffs.set(player, "field_hand", player.getBlockStateOn().is(Blocks.FARMLAND), StatMap.of(FARMING_FORTUNE, 25, SPEED, 10), THATCHWORK));
		set(DRIPSPIKE, "Dripspike", new String[] {"Helm", "Hauberk", "Greaves", "Boots"}, 0x8C6B55, Rarity.UNCOMMON,
			"&7Grown point down in a cave. The points stayed sharp.", null, null,
			"minecraft:pointed_dripstone", 3, "enchanted_cobblestone",
			"Points Out: Mobs that hit you take a quarter of the hit back.", null);
		set(CHIME, "Chime", new String[] {"Circlet", "Vest", "Greaves", "Boots"}, 0x9C6CD2, Rarity.UNCOMMON,
			"&7It rings when you move. The note is a little flat.", INTELLIGENCE, new int[] {10, 16, 13, 9},
			"minecraft:amethyst_shard", 3, "enchanted_string",
			"Clear Note: +45 Intelligence & +6 Ability Damage while above 75% health.",
			player -> Buffs.set(player, "clear_note", player.getHealth() >= player.getMaxHealth() * 0.75f,
				StatMap.of(INTELLIGENCE, 45, com.civilcraft.stats.Stat.ABILITY_DAMAGE, 6), CHIME));
	}

	/** One set of four. The material is taken by share per piece; the binding is one or two of something per piece. */
	private static void set(String id, String title, String[] parts, int dye, Rarity rarity, String lore, Stat extra, int[] extras,
			String material, int per, String binding, String bonus, Consumer<ServerPlayer> passive) {
		boolean common = rarity == Rarity.COMMON;
		int[][] stats = common ? COMMON : UNCOMMON;
		for (int i = 0; i < 4; i++) {
			String piece = id + "_" + PIECE[i];
			Object[] values = extra == null ? new Object[] {HEALTH, stats[i][0], DEFENSE, stats[i][1]}
				: new Object[] {HEALTH, stats[i][0], DEFENSE, stats[i][1], extra, extras[i]};
			CustomItem.of(piece, title + " " + parts[i], KIND[i], rarity)
				.look(Look.of(LEATHER[i]).armor(ArmorLook.LEATHER, dye).worn(id).model(piece))
				.stats(values)
				.set(id)
				.lore(lore)
				.tier(common ? 0 : 1).source(Source.CRAFTED).sell(common ? 60 : 300).register();
			Costs.of(Recipe.shapeless(piece, 1), material, per * SHARE[i], binding, BIND[i] * (binding.startsWith("minecraft:") ? 2 : 1)).register();
		}
		ArmorSet set = ArmorSet.of(id, title).bonus(Gear.FULL_SET, bonus);
		if (passive != null) {
			set.passive(Gear.FULL_SET, passive);
		}
		set.register();
	}

	/** Runs once a second with the full Mossback set on. */
	private static void overgrowth(ServerPlayer player) {
		Still still = STILL.get(player);
		Vec3 now = player.position();
		still.seconds = now.distanceToSqr(still.at) < 0.01 ? still.seconds + 1 : 0;
		still.at = now;
		Buffs.set(player, "overgrowth", still.seconds >= 3, StatMap.of(HEALTH_REGEN, 8, DEFENSE, 10), MOSSBACK);
	}

	/** Dripspike sends part of every mob's hit back to it. Players are left out, so two sets facing each other never echo. */
	private static void hooks() {
		if (hooked) {
			return;
		}
		hooked = true;
		DamageEvents.AFTER_HIT.register((victim, attacker, amount, crit, kind) -> {
			if (victim instanceof ServerPlayer player && attacker instanceof LivingEntity mob && !(attacker instanceof Player) && mob.isAlive()
				&& amount > 0 && Gear.setForm(player, DRIPSPIKE) > 0) {
				Damage.deal(mob, player, Hit.trueDamage(amount * THORNS).ignoringIFrames());
			}
		});
	}

	private static void weapons() {
		gear("blackglass_edge", "Blackglass Edge", ItemKind.SWORD, Rarity.UNCOMMON, Items.STONE_SWORD, "&7Knapped like flint. The edge is thinner than paper.",
			new Object[] {DAMAGE, 58, STRENGTH, 14, CRIT_DAMAGE, 24}, "minecraft:obsidian", 16, "minecraft:stick", 2, "enchanted_string", 1);
		gear("dune_scimitar", "Dune Scimitar", ItemKind.SWORD, Rarity.COMMON, Items.STONE_SWORD, "&7Sandstone should not hold an edge. This one does.",
			new Object[] {DAMAGE, 44, SPEED, 8}, "minecraft:sandstone", 24, "minecraft:stick", 2);
		gear("chime_blade", "Chime Blade", ItemKind.SWORD, Rarity.UNCOMMON, Items.IRON_SWORD, "&7It hums after every swing until you put it down.",
			new Object[] {DAMAGE, 42, INTELLIGENCE, 32}, "minecraft:amethyst_shard", 16, "minecraft:copper_ingot", 4, "minecraft:stick", 2);
		gear("kettle_axe", "Kettle Axe", ItemKind.AXE, Rarity.COMMON, Items.STONE_AXE, "&7Beaten copper on an oak haft. It dents and springs back.",
			new Object[] {DAMAGE, 54, STRENGTH, 16}, "minecraft:copper_ingot", 12, "minecraft:stick", 2).attackSpeed(0.9);
		gear("moss_maul", "Moss Maul", ItemKind.AXE, Rarity.COMMON, Items.WOODEN_AXE, "&7A mossy stone on a branch. The moss grows over every chip.",
			new Object[] {DAMAGE, 60, STRENGTH, 12}, "minecraft:mossy_cobblestone", 24, "minecraft:oak_log", 2, "minecraft:string", 2)
			.ability(Ability.of("Regrowth", Trigger.ON_KILL, "Kills heal you for 5% of your max health.", GroundworkGear::regrowth))
			.attackSpeed(0.8);
		gear("icicle_shiv", "Icicle Shiv", ItemKind.DAGGER, Rarity.COMMON, Items.STONE_SWORD, "&7Snow packed in a fist until it turned to ice. It has not melted.",
			new Object[] {DAMAGE, 34, CRIT_CHANCE, 7}, "minecraft:snowball", 16, "minecraft:string", 1)
			.ability(Ability.of("Numb", Trigger.ON_HIT, "Hits slow the target for 2 seconds.", GroundworkGear::numb));
		gear("dripstone_point", "Dripstone Point", ItemKind.DAGGER, Rarity.UNCOMMON, Items.STONE_SWORD, "&7Snapped off a cave roof. The tip is still wet.",
			new Object[] {DAMAGE, 42, CRIT_CHANCE, 8, CRIT_DAMAGE, 18}, "minecraft:pointed_dripstone", 8, "minecraft:stick", 1, "enchanted_cobblestone", 1);
		gear("copperline_bow", "Copperline Bow", ItemKind.BOW, Rarity.COMMON, Items.BOW, "&7Copper strips on a plain bow. They keep it from warping.",
			new Object[] {DAMAGE, 42, CRIT_DAMAGE, 14}, "minecraft:stick", 8, "minecraft:string", 6, "minecraft:copper_ingot", 4);
		gear("floe_bow", "Floe Bow", ItemKind.BOW, Rarity.COMMON, Items.BOW, "&7The limbs are faced with packed snow. It draws cold and smooth.",
			new Object[] {DAMAGE, 38, CRIT_CHANCE, 6}, "minecraft:stick", 8, "minecraft:string", 6, "minecraft:snow_block", 8);
	}

	private static boolean regrowth(AbilityUse use) {
		ServerPlayer player = use.player();
		Damage.heal(player, com.civilcraft.stats.Vitals.maxHp(player) * 0.05);
		return true;
	}

	private static boolean numb(AbilityUse use) {
		LivingEntity target = use.context().target();
		if (target == null || !target.isAlive()) {
			return false;
		}
		target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 1));
		return true;
	}

	private static void tools() {
		gear("kettle_pick", "Kettle Pick", ItemKind.PICKAXE, Rarity.COMMON, Items.STONE_PICKAXE, "&7Copper should be too soft for this. It is not.",
			new Object[] {MINING_SPEED, 40, MINING_FORTUNE, 5}, "minecraft:copper_ingot", 9, "minecraft:stick", 2);
		gear("blackglass_pick", "Blackglass Pick", ItemKind.PICKAXE, Rarity.UNCOMMON, Items.STONE_PICKAXE, "&7It chips with every block and never gets shorter.",
			new Object[] {MINING_SPEED, 35, MINING_FORTUNE, 15}, "minecraft:obsidian", 12, "minecraft:stick", 2, "enchanted_string", 1);
		gear("dune_spade", "Dune Spade", ItemKind.SHOVEL, Rarity.COMMON, Items.STONE_SHOVEL, "&7Sand slides off it clean every time.",
			new Object[] {MINING_SPEED, 35}, "minecraft:sandstone", 12, "minecraft:stick", 2);
		gear("drift_shovel", "Drift Shovel", ItemKind.SHOVEL, Rarity.COMMON, Items.WOODEN_SHOVEL, "&7A wide blade of packed snow. It clears a path quickly.",
			new Object[] {MINING_SPEED, 30, SPEED, 5}, "minecraft:snow_block", 8, "minecraft:stick", 2);
		gear("kettle_hatchet", "Kettle Hatchet", ItemKind.TOOL_AXE, Rarity.COMMON, Items.STONE_AXE, "&7Copper bites into the wood and lets go cleanly.",
			new Object[] {FORAGING_FORTUNE, 10, MINING_SPEED, 20}, "minecraft:copper_ingot", 6, "minecraft:stick", 2);
		gear("moss_hatchet", "Moss Hatchet", ItemKind.TOOL_AXE, Rarity.COMMON, Items.STONE_AXE, "&7Moss grows on the head. The bark comes away without a fight.",
			new Object[] {FORAGING_FORTUNE, 12}, "minecraft:mossy_cobblestone", 12, "minecraft:stick", 2, "minecraft:string", 1);
		gear("thatchers_hook", "Thatcher's Hook", ItemKind.HOE, Rarity.COMMON, Items.STONE_HOE, "&7Cuts straw for thatch and leaves the roots for next year.",
			new Object[] {FARMING_FORTUNE, 15}, "minecraft:copper_ingot", 3, "minecraft:stick", 2, "minecraft:wheat", 16);
		gear("kettle_hoe", "Kettle Hoe", ItemKind.HOE, Rarity.COMMON, Items.STONE_HOE, "&7The rows come out straight with it. Nobody knows why.",
			new Object[] {FARMING_FORTUNE, 12}, "minecraft:copper_ingot", 4, "minecraft:stick", 2);
	}

	/** One plain item: its model is named after its id, the base is the vanilla item a client without the pack sees, the cost is id and total pairs. */
	private static CustomItem gear(String id, String name, ItemKind kind, Rarity rarity, Item base, String lore, Object[] stats, Object... cost) {
		boolean common = rarity == Rarity.COMMON;
		CustomItem item = CustomItem.of(id, name, kind, rarity)
			.look(Look.of(base).model(id))
			.stats(stats)
			.lore(lore)
			.tier(common ? 0 : 1).source(Source.CRAFTED).sell(common ? 100 : 300).register();
		Costs.of(Recipe.shapeless(id, 1), cost).register();
		return item;
	}

	/** Small things kept for luck. They work from the relic bag. */
	private static void charms() {
		charm("whittled_charm", "Whittled Charm", Items.STICK, "&7Everyone carves one in the first week. Nobody can say why.",
			new Object[] {HEALTH, 8}, "minecraft:oak_log", 4, "minecraft:string", 1);
		charm("river_stone", "River Stone", Items.FLINT, "&7Picked out of a stream. It stays warm in a pocket.",
			new Object[] {DEFENSE, 4}, "minecraft:cobblestone", 16, "minecraft:clay_ball", 4);
		charm("copper_band", "Copper Band", Items.GOLD_NUGGET, "&7Worn on the wrist. It leaves no green mark.",
			new Object[] {STRENGTH, 3, CRIT_DAMAGE, 3}, "minecraft:copper_ingot", 6);
		charm("gull_feather", "Gull Feather", Items.FEATHER, "&7From a gull a long way from any sea.",
			new Object[] {SPEED, 3}, "minecraft:feather", 8, "minecraft:string", 1);
		charm("pocket_sandglass", "Pocket Sandglass", Items.GLASS_BOTTLE, "&7The sand runs slow. It never takes the same time twice.",
			new Object[] {INTELLIGENCE, 10}, "minecraft:glass", 4, "minecraft:sand", 8, "minecraft:copper_ingot", 2);
		charm("seed_tin", "Seed Tin", Items.BOWL, "&7Seed kept back for a bad year.",
			new Object[] {FARMING_FORTUNE, 5}, "minecraft:copper_ingot", 4, "minecraft:wheat_seeds", 32);
		charm("bark_tally", "Bark Tally", Items.PAPER, "&7A notch for every tree. It has more notches than you cut.",
			new Object[] {FORAGING_FORTUNE, 5}, "minecraft:oak_log", 8, "minecraft:flint", 1);
		charm("bobber_charm", "Bobber Charm", Items.SLIME_BALL, "&7A float off a lost line. It bobs in still air.",
			new Object[] {FISHING_SPEED, 4}, "minecraft:string", 4, "minecraft:feather", 2, "minecraft:stick", 1);
	}

	private static void charm(String id, String name, Item base, String lore, Object[] stats, Object... cost) {
		CustomItem.of(id, name, ItemKind.RELIC, Rarity.COMMON)
			.look(Look.of(base).model(id))
			.stats(stats)
			.lore(lore)
			.source(Source.CRAFTED).sell(80).register();
		Costs.of(Recipe.shapeless(id, 1), cost).register();
	}

	/** Used up on a right click. Each is one small help for the first days. */
	private static void supplies() {
		supply("field_bread", "Field Bread", Items.BREAD, "&7Baked on a flat stone. It never goes stale.",
			"Eat", "Heals 25% of your max health.", 10, player -> Damage.heal(player, Vitals.maxHp(player) * 0.25), "minecraft:wheat", 6);
		supply("moss_poultice", "Moss Poultice", Items.DRIED_KELP, "&7Moss wrapped in cloth. Hold it to the cut.",
			"Apply", "+5 Health Regen for 30 seconds.", 1, player -> Buffs.give(player, "moss_poultice", StatMap.of(HEALTH_REGEN, 5), 600),
			"minecraft:moss_block", 2, "minecraft:string", 1);
		supply("grit_salve", "Grit Salve", Items.CLAY_BALL, "&7Rubbed into the skin. Small knocks stop hurting.",
			"Apply", "+15 Defense for 60 seconds.", 1, player -> Buffs.give(player, "grit_salve", StatMap.of(DEFENSE, 15), 1_200),
			"minecraft:clay_ball", 4, "minecraft:sand", 4);
		supply("pine_tea", "Pine Tea", Items.HONEY_BOTTLE, "&7Needles steeped in hot water. Bitter and quick.",
			"Drink", "+15 Speed for 60 seconds.", 1, player -> Buffs.give(player, "pine_tea", StatMap.of(SPEED, 15), 1_200),
			"minecraft:spruce_log", 1, "minecraft:glass_bottle", 1);
		supply("seam_candle", "Seam Candle", Items.GLOWSTONE_DUST, "&7Beeswax and a long wick. It lights the rock face and not much else.",
			"Light", "+20 Mining Speed for 2 minutes.", 1, player -> Buffs.give(player, "seam_candle", StatMap.of(MINING_SPEED, 20), 2_400),
			"minecraft:honeycomb", 2, "minecraft:string", 1);
		supply("glow_jar", "Glow Jar", Items.GLASS_BOTTLE, "&7Lichen in a jar. Your eyes do the rest.",
			"Open", "Night Vision for 3 minutes.", 1, player -> effect(player, MobEffects.NIGHT_VISION, 3_600),
			"minecraft:glow_lichen", 4, "minecraft:glass_bottle", 1);
		supply("breathing_reed", "Breathing Reed", Items.STICK, "&7A hollow reed. Breathe through it and stay under.",
			"Use", "Water Breathing for 2 minutes.", 1, player -> effect(player, MobEffects.WATER_BREATHING, 2_400),
			"minecraft:sugar_cane", 4, "minecraft:string", 1);
		supply("down_pouch", "Down Pouch", Items.FEATHER, "&7Shake it out and you fall like the feathers do.",
			"Shake", "Slow Falling for 30 seconds.", 1, player -> effect(player, MobEffects.SLOW_FALLING, 600),
			"minecraft:feather", 8, "minecraft:leather", 1);
	}

	private static void effect(ServerPlayer player, Holder<MobEffect> effect, int ticks) {
		player.addEffect(new MobEffectInstance(effect, ticks, 0));
	}

	private static void supply(String id, String name, Item base, String lore, String verb, String text, double cooldown, Consumer<ServerPlayer> use,
			Object... cost) {
		CustomItem.of(id, name, ItemKind.CONSUMABLE, Rarity.COMMON)
			.look(Look.of(base).model(id))
			.ability(Ability.of(verb, Trigger.RIGHT_CLICK, text + " Uses one.", ctx -> {
				use.accept(ctx.player());
				if (!ctx.player().isCreative()) {
					ctx.stack().shrink(1);
				}
				return true;
			}).cooldown(cooldown))
			.lore(lore)
			.source(Source.CRAFTED).sell(20).register();
		Costs.of(Recipe.shapeless(id, 1), cost).register();
	}
}
