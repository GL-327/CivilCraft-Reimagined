package com.civilcraft.mobs;

import com.civilcraft.stats.damage.CombatMath;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.scores.TeamColor;
import org.jspecify.annotations.Nullable;

/**
 * A custom mob, defined once as data:
 * <pre>{@code
 * static final MobType GHOUL = MobType.define("grave_ghoul", EntityTypes.ZOMBIE)
 *     .name("Grave Ghoul").family(Family.ZOMBIE).level(12).hp(2_400).damage(90).defense(40)
 *     .equip(EquipmentSlot.MAINHAND, "minecraft:iron_shovel").drops(Loot.of(Loot.drop("rotten_flesh", 1, 3, 1)))
 *     .xp(12);
 * }</pre>
 * Spawn it with {@link Mobs#spawn}. Ids are unique; defining one twice throws.
 */
public final class MobType {
	public record TickHook(int period, Consumer<Mob> action) {
	}

	public record GoalHook(int priority, Function<Mob, Goal> goal) {
	}

	private static final Map<String, MobType> BY_ID = new HashMap<>();

	private final String id;
	private final EntityType<? extends Mob> entityType;
	private String name;
	private Family family;
	private int level = 1;
	/** Explicit max HP override, or <= 0 to derive directly from the base mob's vanilla max health. */
	private double maxHp;
	private double damage;
	private double defense;
	private double speed = 1;
	private double scale = 1;
	private final Map<EquipmentSlot, String> equipment = new EnumMap<>(EquipmentSlot.class);
	private int motes = -1;
	private @Nullable TeamColor outline;
	private Loot drops = Loot.EMPTY;
	private int xp;
	private final List<TickHook> ticks = new ArrayList<>();
	private final List<GoalHook> goals = new ArrayList<>();

	private MobType(String id, EntityType<? extends Mob> entityType) {
		this.id = id;
		this.entityType = entityType;
		this.name = id;
		this.family = Family.of(entityType);
	}

	public static MobType define(String id, EntityType<? extends Mob> entityType) {
		MobType type = new MobType(id, entityType);
		if (BY_ID.putIfAbsent(id, type) != null) {
			throw new IllegalStateException("Mob type defined twice: " + id);
		}
		return type;
	}

	/** Forgets a type, so it can be defined again. Only tests register everything twice. */
	public static void forget(String id) {
		BY_ID.remove(id);
	}

	public static @Nullable MobType byId(@Nullable String id) {
		return id == null ? null : BY_ID.get(id);
	}

	/** Every custom CivilCraft mob type defined so far. */
	public static Collection<MobType> all() {
		return Collections.unmodifiableCollection(BY_ID.values());
	}

	public MobType name(String displayName) {
		this.name = displayName;
		return this;
	}

	public MobType family(Family mobFamily) {
		this.family = mobFamily;
		return this;
	}

	public MobType level(int mobLevel) {
		this.level = mobLevel;
		return this;
	}

	public MobType hp(double hp) {
		this.maxHp = hp;
		return this;
	}

	/** HP each attack deals before the victim's defense; 0 keeps the vanilla attack x5. */
	public MobType damage(double hp) {
		this.damage = hp;
		return this;
	}

	public MobType defense(double value) {
		this.defense = value;
		return this;
	}

	/** Multiplier on vanilla movement speed. */
	public MobType speed(double multiplier) {
		this.speed = multiplier;
		return this;
	}

	/** Size through the vanilla {@code scale} attribute (0.0625 to 16). */
	public MobType scale(double size) {
		this.scale = size;
		return this;
	}

	/** {@code itemId} as in loot tables: a vanilla id or a custom one. Never dropped. */
	public MobType equip(EquipmentSlot slot, String itemId) {
		equipment.put(slot, itemId);
		return this;
	}

	/**
	 * A few specks in this colour (see {@link Motes}) drift off the mob, so it reads as out of the ordinary.
	 * Unlike an outline they stop at a wall.
	 */
	public MobType motes(int rgb) {
		this.motes = rgb;
		return this;
	}

	/**
	 * Outlines the mob in this colour, through walls too. Only for a mob the players have to hunt down, such as one of
	 * a rift's wave: the next wave waits for the last of this one, and that one may be behind a hill.
	 */
	public MobType outline(TeamColor colour) {
		this.outline = colour;
		return this;
	}

	public MobType drops(Loot loot) {
		this.drops = loot;
		return this;
	}

	public MobType xp(int amount) {
		this.xp = amount;
		return this;
	}

	/** Runs {@code action} every {@code period} ticks while the mob is loaded. Keep it cheap. */
	public MobType every(int period, Consumer<Mob> action) {
		ticks.add(new TickHook(Math.max(1, period), action));
		return this;
	}

	/** Adds an AI goal, again each time the mob loads (goals are not saved). */
	public MobType goal(int priority, Function<Mob, Goal> goal) {
		goals.add(new GoalHook(priority, goal));
		return this;
	}

	public MobProfile profile() {
		return new MobProfile(id, family, level, 0, maxHp(), damage, defense);
	}

	public String id() {
		return id;
	}

	public EntityType<? extends Mob> entityType() {
		return entityType;
	}

	public String name() {
		return name;
	}

	public Family family() {
		return family;
	}

	public int level() {
		return level;
	}

	public double maxHp() {
		if (maxHp > 0) {
			return maxHp;
		}
		if (DefaultAttributes.hasSupplier(entityType)) {
			double vanilla = DefaultAttributes.getSupplier(entityType).getBaseValue(Attributes.MAX_HEALTH);
			if (vanilla > 0) {
				return vanilla * CombatMath.HP_PER_VANILLA;
			}
		}
		return 100;
	}

	public double damage() {
		return damage;
	}

	public double defense() {
		return defense;
	}

	public double speed() {
		return speed;
	}

	public double scale() {
		return scale;
	}

	public Map<EquipmentSlot, String> equipment() {
		return Collections.unmodifiableMap(equipment);
	}

	/** The colour of its motes, or -1 for none. */
	public int motes() {
		return motes;
	}

	/** The colour of its outline, or null for none. */
	public @Nullable TeamColor outline() {
		return outline;
	}

	public Loot drops() {
		return drops;
	}

	public int xp() {
		return xp;
	}

	public List<TickHook> ticks() {
		return ticks;
	}

	public List<GoalHook> goals() {
		return goals;
	}
}
