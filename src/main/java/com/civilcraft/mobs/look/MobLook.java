package com.civilcraft.mobs.look;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.config.Config;
import com.civilcraft.mobs.MobType;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * Gives each custom mob type its own look. The server has no custom entity models, so a look is built only from what a vanilla
 * 26.4 client draws for an entity when given a resource pack and data components. Read from the client jar:
 * <ul>
 * <li>Worn armour sheets (an item with an {@code equippable} component naming an equipment asset) are drawn on the zombie family
 * (zombie, husk, drowned, zombie villager, zombified piglin, giant), the skeleton family (skeleton, stray, bogged, wither
 * skeleton), piglins and brutes, and armour stands. Illagers, witches, villagers, endermen and every animal ignore them. The
 * asset gives a {@code humanoid} sheet for head, chest and feet and a {@code humanoid_leggings} sheet for the legs, both 64 by 32.</li>
 * <li>Body slot assets are drawn on wolves ({@code wolf_body}), horses, llamas, happy ghasts and nautiluses. Saddle slots are
 * drawn on pigs, striders, camels and horses. Of these the mod uses wolves.</li>
 * <li>A head item that is not an equippable asset is drawn as its item model on the head of the humanoid, illager, piglin,
 * villager, wandering trader and zombie villager models, and on copper golems and sulfur cubes. It turns with the head, so it can
 * change a silhouette. A head item that is an equippable asset is drawn as armour instead, never as a model: one slot, one choice.</li>
 * <li>Items in the hands are drawn on the humanoid models, illagers, vexes and allays, and a few animals hold one in the mouth
 * (foxes, pandas, dolphins). Endermen carry a block. This mod leaves hands alone.</li>
 * <li>The {@code scale} attribute scales every entity. Item displays riding on a mob are packets only and follow its position,
 * not its pose, so they suit rigid add-ons (horns, plates, lamps, crowns) and not limbs.</li>
 * <li>An invisible mob still draws its worn armour and head item, which is how a bare mannequin can be made. Not used here.</li>
 * </ul>
 * A suit and a head model can share a mob: the head slot holds the model and the other three hold the suit.
 *
 * <p>Looks are attached when a mob loads and let go when it unloads. Worn pieces never drop, give no armour and cannot be
 * taken. A piece in the head slot stops the vanilla daylight burn, so burners keep it by a copy of the vanilla roll here.
 * {@code Config.mobLooks} turns it all off.
 */
public final class MobLook {
	private static final Map<String, Look> EXACT = new HashMap<>();
	private static final List<Map.Entry<String, Look>> PREFIX = new ArrayList<>();
	private static final Map<String, String> KEEP = new HashMap<>();
	private static final List<Map.Entry<String, String>> KEEP_PREFIX = new ArrayList<>();
	private static final Set<Mob> BURNERS = new HashSet<>();
	private static final int BURN_PERIOD = 10;
	private static boolean loaded;
	private static boolean burning;

	private MobLook() {
	}

	/** The look of this type, or null when it keeps the vanilla one. */
	public static @Nullable Look of(MobType type) {
		return of(type.id());
	}

	public static synchronized @Nullable Look of(String typeId) {
		load();
		Look look = EXACT.get(typeId);
		if (look != null) {
			return look;
		}
		for (Map.Entry<String, Look> entry : PREFIX) {
			if (typeId.startsWith(entry.getKey())) {
				return entry.getValue();
			}
		}
		return null;
	}

	/** Why this type keeps the vanilla look on purpose, or null. */
	public static synchronized @Nullable String keepsVanilla(MobType type) {
		load();
		String reason = KEEP.get(type.id());
		if (reason != null) {
			return reason;
		}
		for (Map.Entry<String, String> entry : KEEP_PREFIX) {
			if (type.id().startsWith(entry.getKey())) {
				return entry.getValue();
			}
		}
		return null;
	}

	/** Gives a type its look. A copy's own creatures are given theirs in the copy's file. */
	public static void add(String typeId, Look look) {
		Look before = EXACT.put(typeId, look);
		if (before != null && !before.equals(look)) {
			throw new IllegalStateException("Two looks for " + typeId);
		}
	}

	static void addPrefix(String prefix, Look look) {
		PREFIX.add(Map.entry(prefix, look));
	}

	public static void keep(String typeId, String reason) {
		KEEP.put(typeId, reason);
	}

	static void keepPrefix(String prefix, String reason) {
		KEEP_PREFIX.add(Map.entry(prefix, reason));
	}

	/** Every id and prefix that has a look, for tests. */
	static synchronized Map<String, Look> all() {
		load();
		Map<String, Look> out = new HashMap<>(EXACT);
		PREFIX.forEach(entry -> out.put(entry.getKey() + "*", entry.getValue()));
		return out;
	}

	private static void load() {
		if (!loaded) {
			loaded = true;
			Looks.register();
		}
	}

	/** Dresses a mob that has just loaded as {@code type}. Safe to call again; it leaves the same pieces in place. */
	public static void dress(Mob mob, @Nullable MobType type) {
		Look look = type == null ? null : of(type);
		if (look == null) {
			return;
		}
		if (!Config.get().mobLooks) {
			undress(mob);
			return;
		}
		boolean ownHead = type.equipment().containsKey(EquipmentSlot.HEAD);
		boolean body = look.suit() != null && Config.get().mobBodies && MobBody.has(look);
		if (look.suit() != null) {
			String suit = look.suit();
			if (body) {
				// The mannequin wears the skin and carries the items, so the real mob keeps none of the suit and turns invisible.
				takeOff(mob, EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);
				MobBody.attach(mob, look);
			} else {
				MobBody.release(mob);
				MobBody.unhide(mob);
				wear(mob, EquipmentSlot.CHEST, LookItems.worn(EquipmentSlot.CHEST, suit));
				wear(mob, EquipmentSlot.LEGS, LookItems.worn(EquipmentSlot.LEGS, suit));
				wear(mob, EquipmentSlot.FEET, LookItems.worn(EquipmentSlot.FEET, suit));
				wear(mob, EquipmentSlot.HEAD, look.head() ? LookItems.headModel(suit) : LookItems.worn(EquipmentSlot.HEAD, suit));
				// A custom mob never burns in daylight (MobMixin), so only a plain one wearing a look is lit by hand.
				if (!ownHead && mob.is(EntityTypeTags.BURN_IN_DAYLIGHT) && !com.civilcraft.mobs.Mobs.isTyped(mob)) {
					BURNERS.add(mob);
					startBurning();
				}
			}
		}
		if (look.wolf() != null) {
			wear(mob, EquipmentSlot.BODY, LookItems.worn(EquipmentSlot.BODY, look.wolf()));
		}
		if (look.shell() != null && !body) {
			LookShell.attach(mob, look);
		}
	}

	/** Lets go of what a mob's look keeps running. Its worn pieces stay in its slots, where they are harmless. */
	public static void release(Mob mob) {
		BURNERS.remove(mob);
		LookShell.release(mob);
		MobBody.release(mob);
	}

	/** Takes the look off: the worn pieces and the shell. */
	public static void undress(Mob mob) {
		release(mob);
		MobBody.unhide(mob);
		takeOff(mob, EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.BODY);
	}

	/** Whether clients are kept from the gear of the mob with this entity id, because a mannequin shows it instead. */
	public static boolean hidesGear(int entityId) {
		return MobBody.hidesGear(entityId);
	}

	private static void takeOff(Mob mob, EquipmentSlot... slots) {
		for (EquipmentSlot slot : slots) {
			if (LookItems.isLook(mob.getItemBySlot(slot))) {
				mob.setItemSlot(slot, ItemStack.EMPTY);
			}
		}
	}

	/** Forgets every shell and burner, when the server stops or starts. */
	public static void reset() {
		LookShell.clear();
		MobBody.clear();
		BURNERS.clear();
		burning = false;
	}

	private static void wear(Mob mob, EquipmentSlot slot, ItemStack piece) {
		ItemStack now = mob.getItemBySlot(slot);
		if (!LookItems.isLook(now) || !ItemStack.isSameItemSameComponents(now, piece)) {
			mob.setItemSlot(slot, piece);
		}
		mob.setDropChance(slot, 0);
		mob.setCanPickUpLoot(false);
	}

	private static void startBurning() {
		if (burning) {
			return;
		}
		burning = true;
		Tasks.every(BURN_PERIOD, MobLook::burn);
	}

	/** The vanilla daylight burn stops at any helmet, so a looked burner is lit here with the same odds the game gives it. */
	private static void burn() {
		BURNERS.removeIf(mob -> mob.isRemoved() || !mob.isAlive());
		for (Mob mob : BURNERS) {
			if (mob.isOnFire() || !(mob.level() instanceof ServerLevel level)) {
				continue;
			}
			if (!level.environmentAttributes().getValue(EnvironmentAttributes.MONSTERS_BURN, mob.position())) {
				continue;
			}
			float light = mob.getLightLevelDependentMagicValue();
			boolean wet = mob.isInWaterOrRain() || mob.isInPowderSnow || mob.wasInPowderSnow;
			if (light <= 0.5F || wet || !level.canSeeSky(net.minecraft.core.BlockPos.containing(mob.getX(), mob.getEyeY(), mob.getZ()))) {
				continue;
			}
			double perTick = (light - 0.4) * 2 / 30;
			if (mob.getRandom().nextDouble() < 1 - Math.pow(1 - perTick, BURN_PERIOD)) {
				mob.igniteForSeconds(8);
			}
		}
	}
}
