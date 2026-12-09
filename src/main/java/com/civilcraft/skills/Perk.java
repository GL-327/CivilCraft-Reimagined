package com.civilcraft.skills;

import static com.civilcraft.skills.Skill.ALCHEMY;
import static com.civilcraft.skills.Skill.COMBAT;
import static com.civilcraft.skills.Skill.ENCHANTING;
import static com.civilcraft.skills.Skill.FARMING;
import static com.civilcraft.skills.Skill.FISHING;
import static com.civilcraft.skills.Skill.FORAGING;
import static com.civilcraft.skills.Skill.MINING;
import static com.civilcraft.stats.Stat.ABILITY_DAMAGE;
import static com.civilcraft.stats.Stat.ATTACK_SPEED;
import static com.civilcraft.stats.Stat.DEFENSE;
import static com.civilcraft.stats.Stat.FARMING_FORTUNE;
import static com.civilcraft.stats.Stat.FISHING_SPEED;
import static com.civilcraft.stats.Stat.FORAGING_FORTUNE;
import static com.civilcraft.stats.Stat.HEALTH;
import static com.civilcraft.stats.Stat.HEALTH_REGEN;
import static com.civilcraft.stats.Stat.INTELLIGENCE;
import static com.civilcraft.stats.Stat.MAGIC_FIND;
import static com.civilcraft.stats.Stat.MINING_FORTUNE;
import static com.civilcraft.stats.Stat.MINING_SPEED;
import static com.civilcraft.stats.Stat.SEA_CREATURE_CHANCE;
import static com.civilcraft.stats.Stat.SPEED;
import static com.civilcraft.stats.Stat.STRENGTH;

import com.civilcraft.gather.GatherBlocks;
import com.civilcraft.gather.Gathering;
import com.civilcraft.gather.Gathering.Harvest;
import com.civilcraft.stats.Stat;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalBlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.jspecify.annotations.Nullable;

/**
 * One perk choice. The table at the bottom is the whole catalog: a row says who unlocks it and what it does. Rows that
 * are a plain stat, an XP bonus, extra fortune, a chance to drop twice or a timed buff are fully described by their
 * row; every other perk is a value that {@link Perks} and the handlers in this package act on, and perks whose feature
 * does not exist yet are read by that feature through {@link Perks#has} and {@link Perks#value}.
 *
 * <p>Each milestone has two rows; the first one declared is option A.
 */
public final class Perk {
	private static final List<Perk> ALL = new ArrayList<>();

	public final String id;
	public final Skill skill;
	public final int level;
	/** 0 for option A, 1 for option B. */
	public final int option;
	public final String name;
	public final String text;

	private double value;
	private @Nullable Stat stat;
	private boolean percentOfStat;
	private int buffSeconds;
	private When when = When.ALWAYS;
	private @Nullable When xpWhen;
	private @Nullable Predicate<Harvest> fortuneOn;
	private @Nullable Predicate<Harvest> twiceOn;

	private Perk(Skill skill, int level, String name, String text) {
		this.id = name.toLowerCase().replace("'", "").replace(' ', '_');
		this.skill = skill;
		this.level = level;
		this.name = name;
		this.text = text;
		int sameMilestone = 0;
		for (Perk other : ALL) {
			if (other.skill == skill && other.level == level) {
				sameMilestone++;
			}
		}
		this.option = sameMilestone;
		ALL.add(this);
	}

	private static Perk of(Skill skill, int level, String name, String text) {
		return new Perk(skill, level, name, text);
	}

	/** The perk's number: a percent, a point count or a number of seconds, as its text says. */
	private Perk value(double amount) {
		value = amount;
		return this;
	}

	/** Adds {@code value} points of a stat while {@code condition} holds. */
	private Perk stat(Stat target, double amount, When condition) {
		stat = target;
		value = amount;
		when = condition;
		return this;
	}

	private Perk stat(Stat target, double amount) {
		return stat(target, amount, When.ALWAYS);
	}

	/** Adds {@code value} percent of the stat's current total while {@code condition} holds. */
	private Perk statPercent(Stat target, double percent, When condition) {
		percentOfStat = true;
		return stat(target, percent, condition);
	}

	/** The stat lasts this many seconds after the perk's trigger (a kill, an ore, a felled tree) instead of holding all the time. */
	private Perk buff(int seconds) {
		buffSeconds = seconds;
		return this;
	}

	/** {@code value} percent more XP in this perk's skill while {@code condition} holds. */
	private Perk xp(double percent, When condition) {
		value = percent;
		xpWhen = condition;
		return this;
	}

	/** {@code value} extra fortune points on the harvests that match. */
	private Perk fortune(double points, Predicate<Harvest> harvests) {
		value = points;
		fortuneOn = harvests;
		return this;
	}

	/** {@code value} percent chance that the harvests that match drop twice. */
	private Perk twice(double chance, Predicate<Harvest> harvests) {
		value = chance;
		twiceOn = harvests;
		return this;
	}

	public double value() {
		return value;
	}

	public @Nullable Stat stat() {
		return stat;
	}

	int buffSeconds() {
		return buffSeconds;
	}

	boolean percentOfStat() {
		return percentOfStat;
	}

	When when() {
		return when;
	}

	@Nullable When xpWhen() {
		return xpWhen;
	}

	@Nullable Predicate<Harvest> fortuneOn() {
		return fortuneOn;
	}

	@Nullable Predicate<Harvest> twiceOn() {
		return twiceOn;
	}

	public static List<Perk> all() {
		return List.copyOf(ALL);
	}

	public static @Nullable Perk byId(String id) {
		for (Perk perk : ALL) {
			if (perk.id.equals(id)) {
				return perk;
			}
		}
		return null;
	}

	/** The two options of a skill's milestone, A first. */
	public static List<Perk> at(Skill skill, int level) {
		return ALL.stream().filter(perk -> perk.skill == skill && perk.level == level).toList();
	}

	/** The levels that bring a perk choice. Kept in {@link SkillMath} so that what only needs the levels does not load this table. */
	public static final int[] MILESTONES = SkillMath.PERK_LEVELS;

	private static Predicate<Harvest> block(Block... blocks) {
		return harvest -> {
			for (Block block : blocks) {
				if (harvest.state().is(block)) {
					return true;
				}
			}
			return false;
		};
	}

	private static boolean wood(Harvest harvest, String first, String second) {
		String type = GatherBlocks.woodType(harvest.state());
		return type.equals(first) || type.equals(second);
	}

	private static Predicate<Harvest> kind(Gathering.Kind kind) {
		return harvest -> harvest.kind() == kind;
	}

	public static final Perk SECOND_BREATH = of(COMBAT, 5, "Second Breath", "+20 Health Regen after 5 s without taking damage").stat(HEALTH_REGEN, 20, When.RESTED);
	public static final Perk SCAVENGER = of(COMBAT, 5, "Scavenger", "+5% coins from mob kills").value(5);
	public static final Perk BATTLE_SENSE = of(COMBAT, 10, "Battle Sense", "Tiered-mob nameplates visible from 24 blocks (default 12)").value(24);
	public static final Perk STEADY_HANDS = of(COMBAT, 10, "Steady Hands", "Full attack cooldown reached 10% sooner").stat(ATTACK_SPEED, 10);
	public static final Perk MERCY_STROKE = of(COMBAT, 15, "Mercy Stroke", "+3% damage to targets below 25% HP").value(3);
	public static final Perk FIRM_FOOTING = of(COMBAT, 15, "Firm Footing", "-10% knockback taken").value(10);
	public static final Perk BLOODRUSH = of(COMBAT, 20, "Bloodrush", "+10 Speed for 3 s on kill").stat(SPEED, 10, When.BUFF).buff(3);
	public static final Perk FIELD_MEDIC = of(COMBAT, 20, "Field Medic", "Your thrown healing potions heal +10%").value(10);
	public static final Perk SCHOLAR_OF_BEASTS = of(COMBAT, 25, "Scholar of Beasts", "+10% Bestiary kill progress").value(10);
	public static final Perk ALTAR_PATIENCE = of(COMBAT, 25, "Altar Patience", "+5% Slayer Altar charge per kill").value(5);
	public static final Perk IRON_STOMACH = of(COMBAT, 30, "Iron Stomach", "Food restores +20% hunger").value(20);
	public static final Perk TROPHY_HUNTER = of(COMBAT, 30, "Trophy Hunter", "+2 Magic Find against bosses").stat(MAGIC_FIND, 2, When.BOSS_FIGHT);
	public static final Perk DUELIST = of(COMBAT, 35, "Duelist", "+3% damage when only one hostile is within 10 blocks").value(3);
	public static final Perk BRAWLER = of(COMBAT, 35, "Brawler", "+3% damage when 3+ hostiles are within 6 blocks").value(3);
	public static final Perk LAST_STAND = of(COMBAT, 40, "Last Stand", "+5% Defense below 20% HP").statPercent(DEFENSE, 5, When.LOW_HP);
	public static final Perk MOMENTUM = of(COMBAT, 40, "Momentum", "+0.5% damage per hit landed within 1 s of the last, max +5%").value(0.5);
	public static final Perk RALLY = of(COMBAT, 45, "Rally", "Killing a boss heals allies within 12 blocks for 10% max HP").value(10);
	public static final Perk VETERAN = of(COMBAT, 45, "Veteran", "+5% Combat XP").xp(5, When.ALWAYS);
	public static final Perk WARBORN = of(COMBAT, 50, "Warborn", "+2% damage").value(2);
	public static final Perk UNBOWED = of(COMBAT, 50, "Unbowed", "+2% Defense").statPercent(DEFENSE, 2, When.ALWAYS);

	public static final Perk POCKET_TORCH = of(MINING, 5, "Pocket Torch", "Sneak and right-click an empty hand on a wall to place a torch, 120 s cooldown").value(120);
	public static final Perk ORE_CHIME = of(MINING, 5, "Ore Chime", "Ores within 3 blocks make a faint chime").value(3);
	public static final Perk PEBBLE_POCKETS = of(MINING, 10, "Pebble Pockets", "Mined cobblestone auto-compacts into Enchanted Cobblestone at 160");
	public static final Perk LIGHT_STEP = of(MINING, 10, "Light Step", "No fall damage under 6 blocks while holding a pickaxe").value(6);
	public static final Perk DEEP_LUNGS = of(MINING, 15, "Deep Lungs", "+50% breath underwater and underground").value(50);
	public static final Perk STRIKE_SPARK = of(MINING, 15, "Strike Spark", "+20 Mining Speed for 3 s after breaking an ore").stat(MINING_SPEED, 20, When.BUFF).buff(3);
	public static final Perk GEM_SENSE = of(MINING, 20, "Gem Sense", "+5 Mining Fortune on diamond and emerald ore").fortune(5, harvest -> harvest.state().is(ConventionalBlockTags.DIAMOND_ORES) || harvest.state().is(ConventionalBlockTags.EMERALD_ORES));
	public static final Perk OBSIDIAN_HANDS = of(MINING, 20, "Obsidian Hands", "Obsidian breaks 30% faster").value(30);
	public static final Perk SEAMFINDER = of(MINING, 25, "Seamfinder", "+3 Mining Fortune").stat(MINING_FORTUNE, 3);
	public static final Perk CAVE_LEGS = of(MINING, 25, "Cave Legs", "+10 Speed below Y 0").stat(SPEED, 10, When.BELOW_Y0);
	public static final Perk MAGMA_GRIP = of(MINING, 30, "Magma Grip", "No damage from magma blocks");
	public static final Perk PROSPECT = of(MINING, 30, "Prospect", "+5% Mining collection progress").value(5);
	public static final Perk ROCK_STEADY = of(MINING, 35, "Rock Steady", "-20% knockback below Y 0").value(20);
	public static final Perk LAMP_EYES = of(MINING, 35, "Lamp Eyes", "Night Vision below Y 0");
	public static final Perk VEIN_ECHO = of(MINING, 40, "Vein Echo", "1% chance an ore drops twice").twice(1, harvest -> GatherBlocks.isOre(harvest.state()));
	public static final Perk QUICK_PICK = of(MINING, 40, "Quick Pick", "Pickaxe ability cooldowns -10%").value(10);
	public static final Perk DEEP_DELVER = of(MINING, 45, "Deep Delver", "+5 Mining Fortune below Y -30").stat(MINING_FORTUNE, 5, When.BELOW_Y30);
	public static final Perk HARDENED = of(MINING, 45, "Hardened", "+1 Defense per 10 levels of Mining (5 at 50)").stat(DEFENSE, 1, When.PER_TEN_LEVELS);
	public static final Perk MASTER_MINER = of(MINING, 50, "Master Miner", "+15 Mining Speed").stat(MINING_SPEED, 15);
	public static final Perk GEOLOGIST = of(MINING, 50, "Geologist", "+5% Mining XP").xp(5, When.ALWAYS);

	public static final Perk SOFT_SOIL = of(FARMING, 5, "Soft Soil", "Farmland never tramples");
	public static final Perk SEED_SAVER = of(FARMING, 5, "Seed Saver", "+10% seed drops").value(10);
	public static final Perk WHEAT_POCKETS = of(FARMING, 10, "Wheat Pockets", "Harvested wheat auto-compacts into Enchanted Wheat at 160");
	public static final Perk GREEN_STRIDE = of(FARMING, 10, "Green Stride", "+10 Speed on farmland").stat(SPEED, 10, When.ON_FARMLAND);
	public static final Perk RAIN_SONG = of(FARMING, 15, "Rain Song", "+5 Farming Fortune while it rains").stat(FARMING_FORTUNE, 5, When.RAIN);
	public static final Perk SUN_SONG = of(FARMING, 15, "Sun Song", "+5 Farming Fortune in clear daylight").stat(FARMING_FORTUNE, 5, When.CLEAR_DAY);
	public static final Perk HERDSMAN = of(FARMING, 20, "Herdsman", "Breeding gives 2x Farming XP").value(2);
	public static final Perk PUMPKIN_PATCH = of(FARMING, 20, "Pumpkin Patch", "+5 Farming Fortune on pumpkins and melons").fortune(5, block(Blocks.PUMPKIN, Blocks.MELON));
	public static final Perk PLENTIFUL = of(FARMING, 25, "Plentiful", "+3 Farming Fortune").stat(FARMING_FORTUNE, 3);
	public static final Perk MARKET_EYE = of(FARMING, 25, "Market Eye", "+3% NPC sell price on raw crops").value(3);
	public static final Perk STEADY_HARVEST = of(FARMING, 30, "Steady Harvest", "Hoe abilities ignore 1 s of cooldown").value(1);
	public static final Perk SCARECROW = of(FARMING, 30, "Scarecrow", "Crows and bee perks trigger 10% more often").value(10);
	public static final Perk NIGHT_SHIFT = of(FARMING, 35, "Night Shift", "+5 Farming Fortune at night").stat(FARMING_FORTUNE, 5, When.NIGHT);
	public static final Perk HARVEST_SONG = of(FARMING, 35, "Harvest Song", "Harvesting plays a soft note scale and gives +2% Farming XP").xp(2, When.ALWAYS);
	public static final Perk BOUNTIFUL_HANDS = of(FARMING, 40, "Bountiful Hands", "1% chance a crop drops twice").twice(1, kind(Gathering.Kind.FARMING));
	public static final Perk CANE_CUTTER = of(FARMING, 40, "Cane Cutter", "Sugar cane and cactus break their whole column");
	public static final Perk SEASONED_FARMER = of(FARMING, 45, "Seasoned Farmer", "+5 Farming Fortune during Bloomtide and Emberfall").value(5);
	public static final Perk FIELD_HAND = of(FARMING, 45, "Field Hand", "+1 Health per 10 Farming levels").stat(HEALTH, 1, When.PER_TEN_LEVELS);
	public static final Perk MASTER_FARMER = of(FARMING, 50, "Master Farmer", "+10 Farming Fortune").stat(FARMING_FORTUNE, 10);
	public static final Perk AGRONOMIST = of(FARMING, 50, "Agronomist", "+5% Farming XP").xp(5, When.ALWAYS);

	public static final Perk SAPLING_SENSE = of(FORAGING, 5, "Sapling Sense", "+20% sapling drops").value(20);
	public static final Perk BARK_GRIP = of(FORAGING, 5, "Bark Grip", "No fall damage under 6 blocks while holding an axe").value(6);
	public static final Perk LOG_POCKETS = of(FORAGING, 10, "Log Pockets", "Oak and spruce logs auto-compact at 160");
	public static final Perk LEAF_WALKER = of(FORAGING, 10, "Leaf Walker", "+10 Speed on leaves").stat(SPEED, 10, When.ON_LEAVES);
	public static final Perk CLEAN_CUT = of(FORAGING, 15, "Clean Cut", "Fell abilities clear leaves within 2 blocks").value(2);
	public static final Perk WOODSONG = of(FORAGING, 15, "Woodsong", "+5% Foraging XP in forests").xp(5, When.IN_FOREST);
	public static final Perk HARDWOOD = of(FORAGING, 20, "Hardwood", "+5 Foraging Fortune on spruce and dark oak").fortune(5, harvest -> wood(harvest, "spruce", "dark_oak"));
	public static final Perk SOFTWOOD = of(FORAGING, 20, "Softwood", "+5 Foraging Fortune on oak and birch").fortune(5, harvest -> wood(harvest, "oak", "birch"));
	public static final Perk TIMBERWISE = of(FORAGING, 25, "Timberwise", "+3 Foraging Fortune").stat(FORAGING_FORTUNE, 3);
	public static final Perk SAP_TASTER = of(FORAGING, 25, "Sap Taster", "Sap Rush lasts +3 s").value(3);
	public static final Perk SWING_STRENGTH = of(FORAGING, 30, "Swing Strength", "+2 Strength").stat(STRENGTH, 2);
	public static final Perk LUMBER_LEGS = of(FORAGING, 30, "Lumber Legs", "+10 Speed for 2 s after felling a tree").stat(SPEED, 10, When.BUFF).buff(2);
	public static final Perk ROOTED = of(FORAGING, 35, "Rooted", "-10% knockback in forests").value(10);
	public static final Perk CANOPY_EYES = of(FORAGING, 35, "Canopy Eyes", "Night Vision in forests at night");
	public static final Perk DOUBLE_RING = of(FORAGING, 40, "Double Ring", "1% chance a log drops twice").twice(1, kind(Gathering.Kind.FORAGING));
	public static final Perk QUICK_AXE = of(FORAGING, 40, "Quick Axe", "Axe ability cooldowns -10%").value(10);
	public static final Perk OLD_GROWTH = of(FORAGING, 45, "Old Growth", "+5 Foraging Fortune on trees taller than 10 logs").fortune(5, harvest -> GatherBlocks.treeHeight(harvest.player().level(), harvest.pos()) > 10);
	public static final Perk WOODSMANS_GRIT = of(FORAGING, 45, "Woodsman's Grit", "+1 Strength per 10 Foraging levels").stat(STRENGTH, 1, When.PER_TEN_LEVELS);
	public static final Perk MASTER_FORESTER = of(FORAGING, 50, "Master Forester", "+10 Foraging Fortune").stat(FORAGING_FORTUNE, 10);
	public static final Perk ARBORIST = of(FORAGING, 50, "Arborist", "+5% Foraging XP").xp(5, When.ALWAYS);

	public static final Perk PATIENT_CAST = of(FISHING, 5, "Patient Cast", "A bite warning ripple shows 0.5 s early");
	public static final Perk BAIT_SAVER = of(FISHING, 5, "Bait Saver", "10% chance treasure catches add a second roll").value(10);
	public static final Perk FISH_POCKETS = of(FISHING, 10, "Fish Pockets", "Cod and salmon auto-compact at 160");
	public static final Perk SEA_LEGS = of(FISHING, 10, "Sea Legs", "+20 Speed while swimming").stat(SPEED, 20, When.SWIMMING);
	public static final Perk RAIN_CALLER = of(FISHING, 15, "Rain Caller", "+2 Sea Creature Chance while raining").stat(SEA_CREATURE_CHANCE, 2, When.RAIN);
	public static final Perk CALM_WATERS = of(FISHING, 15, "Calm Waters", "+10 Fishing Speed in clear weather").stat(FISHING_SPEED, 10, When.CLEAR_WEATHER);
	public static final Perk HOOK_SET = of(FISHING, 20, "Hook Set", "Sea creatures spawn 1 block closer and stunned 0.5 s").value(1);
	public static final Perk TREASURE_NOSE = of(FISHING, 20, "Treasure Nose", "+1 treasure chance point while holding a rod").value(1);
	public static final Perk DEEP_CASTER = of(FISHING, 25, "Deep Caster", "+1 Sea Creature Chance").stat(SEA_CREATURE_CHANCE, 1);
	public static final Perk LINE_SPEED = of(FISHING, 25, "Line Speed", "+5 Fishing Speed").stat(FISHING_SPEED, 5);
	public static final Perk HEAT_HAZE = of(FISHING, 30, "Heat Haze", "+1 Sea Creature Chance in lava").stat(SEA_CREATURE_CHANCE, 1, When.LAVA_HOOK);
	public static final Perk GILL_TONIC = of(FISHING, 30, "Gill Tonic", "Water Breathing while holding a rod");
	public static final Perk HARPOONER = of(FISHING, 35, "Harpooner", "+5% damage to sea creatures").value(5);
	public static final Perk FLAMEWALKER = of(FISHING, 35, "Flamewalker", "+5% damage to lava creatures").value(5);
	public static final Perk LUCKY_LINE = of(FISHING, 40, "Lucky Line", "1% chance a fish catch drops twice").value(1);
	public static final Perk REEL_BACK = of(FISHING, 40, "Reel Back", "Rod ability cooldowns -10%").value(10);
	public static final Perk LEVIATHAN_LORE = of(FISHING, 45, "Leviathan Lore", "Rare sea creatures (Drowned Leviathan, Deepmaw, Hullbreaker) weight +10%").value(10);
	public static final Perk MAGMA_LORE = of(FISHING, 45, "Magma Lore", "Rare lava creatures (Cinderback, Pyre Serpent, Slag Titan) weight +10%").value(10);
	public static final Perk MASTER_ANGLER = of(FISHING, 50, "Master Angler", "+2 Sea Creature Chance").stat(SEA_CREATURE_CHANCE, 2);
	public static final Perk ICHTHYOLOGIST = of(FISHING, 50, "Ichthyologist", "+5% Fishing XP").xp(5, When.ALWAYS);

	public static final Perk QUICK_BREW = of(ALCHEMY, 5, "Quick Brew", "Brewing stands you use brew 10% faster").value(10);
	public static final Perk CAREFUL_POUR = of(ALCHEMY, 5, "Careful Pour", "10% chance a brew does not consume blaze powder").value(10);
	public static final Perk INGREDIENT_SENSE = of(ALCHEMY, 10, "Ingredient Sense", "Brewing ingredients in your hand show which potion they make");
	public static final Perk BOTTLE_BANDOLIER = of(ALCHEMY, 10, "Bottle Bandolier", "Drinking a potion is 20% faster").value(20);
	public static final Perk LONG_BREW = of(ALCHEMY, 15, "Long Brew", "+5% potion duration").value(5);
	public static final Perk STRONG_BREW = of(ALCHEMY, 15, "Strong Brew", "Healing potions heal +5%").value(5);
	public static final Perk SPLASH_MASTERY = of(ALCHEMY, 20, "Splash Mastery", "Splash radius +1").value(1);
	public static final Perk LINGERING_MASTERY = of(ALCHEMY, 20, "Lingering Mastery", "Lingering clouds last +20%").value(20);
	public static final Perk MIXER = of(ALCHEMY, 25, "Mixer", "+3 Intelligence").stat(INTELLIGENCE, 3);
	public static final Perk FIELD_KIT = of(ALCHEMY, 25, "Field Kit", "Potions in your hotbar do not drop on death");
	public static final Perk ANTIDOTE = of(ALCHEMY, 30, "Antidote", "Poison and wither durations on you -20%").value(20);
	public static final Perk FIRE_TONIC = of(ALCHEMY, 30, "Fire Tonic", "Fire-resistance potions last +30%").value(30);
	public static final Perk DOUBLE_BATCH = of(ALCHEMY, 35, "Double Batch", "5% chance a brew makes an extra bottle").value(5);
	public static final Perk BREWMASTERS_EYE = of(ALCHEMY, 35, "Brewmaster's Eye", "Brewing shows the remaining time on the action bar and gives +3% Alchemy XP").xp(3, When.ALWAYS);
	public static final Perk RESTORATIVE = of(ALCHEMY, 40, "Restorative", "+10 Health Regen while any potion effect is active").stat(HEALTH_REGEN, 10, When.EFFECT_ACTIVE);
	public static final Perk VOLATILE = of(ALCHEMY, 40, "Volatile", "Splash potions on hostiles deal 100 true damage").value(100);
	public static final Perk ELIXIR_LORE = of(ALCHEMY, 45, "Elixir Lore", "+5% potion duration").value(5);
	public static final Perk TONIC_LORE = of(ALCHEMY, 45, "Tonic Lore", "+3 Intelligence").stat(INTELLIGENCE, 3);
	public static final Perk MASTER_ALCHEMIST = of(ALCHEMY, 50, "Master Alchemist", "+5 Intelligence").stat(INTELLIGENCE, 5);
	public static final Perk APOTHECARY = of(ALCHEMY, 50, "Apothecary", "+5% Alchemy XP").xp(5, When.ALWAYS);

	public static final Perk LAPIS_SAVER = of(ENCHANTING, 5, "Lapis Saver", "10% chance an enchant costs no lapis").value(10);
	public static final Perk BOOKWORM = of(ENCHANTING, 5, "Bookworm", "+10% Enchanting XP from the table").value(10);
	public static final Perk DISCOUNT_ANVIL = of(ENCHANTING, 10, "Discount Anvil", "Custom enchant coin fee -5%").value(5);
	public static final Perk SHELF_SENSE = of(ENCHANTING, 10, "Shelf Sense", "Bookshelf count shown on the table");
	public static final Perk ARCANE_RESERVE = of(ENCHANTING, 15, "Arcane Reserve", "+10 max mana").value(10);
	public static final Perk ARCANE_FLOW = of(ENCHANTING, 15, "Arcane Flow", "+5% mana regeneration").value(5);
	public static final Perk GRINDSTONE_GAINS = of(ENCHANTING, 20, "Grindstone Gains", "Grindstone returns 20% more XP").value(20);
	public static final Perk BOOK_BINDER = of(ENCHANTING, 20, "Book Binder", "Combining books costs 10% fewer levels").value(10);
	public static final Perk SPELLWRIGHT = of(ENCHANTING, 25, "Spellwright", "+3 Intelligence").stat(INTELLIGENCE, 3);
	public static final Perk RUNEWISE = of(ENCHANTING, 25, "Runewise", "+1 Ability Damage").stat(ABILITY_DAMAGE, 1);
	public static final Perk STEADY_FOCUS = of(ENCHANTING, 30, "Steady Focus", "Channelled abilities build Heat 5% slower").value(5);
	public static final Perk QUICK_SIGIL = of(ENCHANTING, 30, "Quick Sigil", "Staff ability cooldowns -5%").value(5);
	public static final Perk LORE_KEEPER = of(ENCHANTING, 35, "Lore Keeper", "Enchanted book shop prices -5%").value(5);
	public static final Perk REFORGERS_FRIEND = of(ENCHANTING, 35, "Reforger's Friend", "Reforge fees -5%").value(5);
	public static final Perk MANA_SHELL = of(ENCHANTING, 40, "Mana Shell", "When mana is full, take -3% damage").value(3);
	public static final Perk OVERFLOW = of(ENCHANTING, 40, "Overflow", "Abilities cast at full mana deal +3%").value(3);
	public static final Perk DEEP_STUDY = of(ENCHANTING, 45, "Deep Study", "+3 Intelligence").stat(INTELLIGENCE, 3);
	public static final Perk FOCUSED_MIND = of(ENCHANTING, 45, "Focused Mind", "+1 Ability Damage").stat(ABILITY_DAMAGE, 1);
	public static final Perk MASTER_ENCHANTER = of(ENCHANTING, 50, "Master Enchanter", "+5 Intelligence").stat(INTELLIGENCE, 5);
	public static final Perk ARCHIVIST = of(ENCHANTING, 50, "Archivist", "+5% Enchanting XP").xp(5, When.ALWAYS);
}
