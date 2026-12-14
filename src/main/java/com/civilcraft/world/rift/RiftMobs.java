package com.civilcraft.world.rift;

import com.civilcraft.mobs.Family;
import com.civilcraft.mobs.Loot;
import com.civilcraft.mobs.MobProfile;
import com.civilcraft.mobs.MobTiers;
import com.civilcraft.mobs.MobType;
import com.civilcraft.mobs.Mobs;
import com.civilcraft.mobs.Motes;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.cubemob.AbstractCubeMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.TeamColor;

/** Every mob a rift can field: the wave mobs of the six types, the guardians (one per type and tier) and the Crone's totem. */
final class RiftMobs {
	static final String PREFIX = "rift_";
	static final String TOTEM = "rift_curse_totem";
	private static final Map<String, MobType> TYPES = new HashMap<>();
	/** Things from outside that any wave mob may have on it. Each is rare, and one of each makes the Lost Property Box. */
	private static final String[] BELONGINGS = {"doorknob", "the_other_sock", "spare_button", "return_ticket", "key_to_here", "umbrella_handle",
		"wrong_change", "left_handed_teaspoon"};
	private static final double[] GUARDIAN_SCALE = {2.0, 2.5, 2.2, 2.5, 2.0, 2.0};

	static {
		wave("rift_stray", "Rime Stray", EntityTypes.STRAY, TeamColor.AQUA).equip(EquipmentSlot.MAINHAND, "minecraft:bow");
		wave("rift_rimebound", "Rimebound", EntityTypes.ZOMBIE, TeamColor.AQUA).equip(EquipmentSlot.HEAD, "minecraft:chainmail_helmet");
		wave("rift_polar_bear", "Frost Bear", EntityTypes.POLAR_BEAR, TeamColor.AQUA);
		wave("rift_leafbound", "Leafbound", EntityTypes.ZOMBIE, TeamColor.GREEN).equip(EquipmentSlot.HEAD, "minecraft:leather_helmet")
			.equip(EquipmentSlot.CHEST, "minecraft:leather_chestplate");
		wave("rift_thorn_spider", "Thorn Spider", EntityTypes.SPIDER, TeamColor.GREEN);
		wave("rift_wild_wolf", "Wild Wolf", EntityTypes.WOLF, TeamColor.GREEN).goal(2, mob -> new NearestAttackableTargetGoal<>(mob, Player.class, true));
		wave("rift_sand_husk", "Sand Husk", EntityTypes.HUSK, TeamColor.YELLOW);
		wave("rift_dune_archer", "Dune Archer", EntityTypes.SKELETON, TeamColor.YELLOW).equip(EquipmentSlot.MAINHAND, "minecraft:bow")
			.equip(EquipmentSlot.HEAD, "minecraft:golden_helmet");
		wave("rift_sand_vex", "Sand Vex", EntityTypes.VEX, TeamColor.YELLOW).equip(EquipmentSlot.MAINHAND, "minecraft:iron_sword");
		wave("rift_trident_drowned", "Wrack Drowned", EntityTypes.DROWNED, TeamColor.DARK_AQUA).equip(EquipmentSlot.MAINHAND, "minecraft:trident");
		wave("rift_tide_guardian", "Tide Guardian", EntityTypes.GUARDIAN, TeamColor.DARK_AQUA);
		wave("rift_wrack_crab", "Wrack Crab", EntityTypes.SILVERFISH, TeamColor.DARK_AQUA).scale(1.5);
		wave("rift_blaze", "Cinder Blaze", EntityTypes.BLAZE, TeamColor.GOLD);
		wave("rift_magma_cube", "Cinder Cube", EntityTypes.MAGMA_CUBE, TeamColor.GOLD);
		wave("rift_burning_husk", "Burning Husk", EntityTypes.HUSK, TeamColor.GOLD).every(20, mob -> {
			LivingEntity target = mob.getTarget();
			if (target != null && target.distanceToSqr(mob) < 9) {
				target.igniteForSeconds(3);
			}
		});
		wave("rift_witch", "Fen Witch", EntityTypes.WITCH, TeamColor.GREEN);
		wave("rift_bogged", "Fen Bogged", EntityTypes.BOGGED, TeamColor.GREEN).equip(EquipmentSlot.MAINHAND, "minecraft:bow");
		wave("rift_mire_slime", "Mire Slime", EntityTypes.SLIME, TeamColor.GREEN);
		for (RiftType type : RiftType.values()) {
			for (RiftTier tier : RiftTier.ALL) {
				guardianType(type, tier);
			}
		}
		MobType.define(TOTEM, EntityTypes.IRON_GOLEM).name("Curse Totem").scale(0.6).motes(Motes.DARK_PURPLE).family(Family.OTHER);

		spoils("rift_stray", "backward_fletching", "frozen_bowstring", "two_left_mittens");
		spoils("rift_rimebound", "rime_mail_link", "kept_breath", "two_left_mittens");
		spoils("rift_polar_bear", "wrong_way_pelt", "glass_claw", "two_left_mittens");
		spoils("rift_leafbound", "bound_leaf", "inside_out_bark", "trail_marker");
		spoils("rift_thorn_spider", "thorn_leg", "sap_silk", "trail_marker");
		spoils("rift_wild_wolf", "spare_fang", "swallowed_howl", "trail_marker");
		spoils("rift_sand_husk", "unwound_wrapping", "hourless_sand", "pocket_sundial");
		spoils("rift_dune_archer", "bleached_rib", "mirage_arrowhead", "pocket_sundial");
		spoils("rift_sand_vex", "vex_grit", "paper_wing", "pocket_sundial");
		spoils("rift_trident_drowned", "tide_knot", "fourth_tine", "bottle_with_a_reply");
		spoils("rift_tide_guardian", "soft_spine", "other_eye", "bottle_with_a_reply");
		spoils("rift_wrack_crab", "wrack_shell", "second_left_claw", "bottle_with_a_reply");
		spoils("rift_blaze", "cold_rod", "knot_of_smoke", "warm_matchbook");
		spoils("rift_magma_cube", "magma_rind", "square_ember", "warm_matchbook");
		spoils("rift_burning_husk", "ash_tooth", "unburnt_patch", "warm_matchbook");
		spoils("rift_witch", "mislabelled_phial", "brim_without_a_hat", "lantern_of_dusk");
		spoils("rift_bogged", "mossed_rib", "stopped_spore", "lantern_of_dusk");
		spoils("rift_mire_slime", "mire_curd", "fen_bubble", "lantern_of_dusk");
	}

	private RiftMobs() {
	}

	/** A mob of a rift's waves. It is outlined in its rift's colour so the last of a wave can be found. */
	private static MobType wave(String id, String name, EntityType<? extends Mob> entity, TeamColor colour) {
		MobType type = MobType.define(id, entity).name(name).motes(colour.rgb()).outline(colour);
		TYPES.put(id, type);
		return type;
	}

	/**
	 * What a wave mob leaves, on top of what its tier pays. Lint nearly every time, a part of its own half the time and a
	 * scarcer one now and then. Rarely it has on it the thing its kind of tunnel carries, or one of the belongings any of
	 * them may have. The items are in {@code RiftSpoils}.
	 */
	private static void spoils(String id, String part, String scarce, String carried) {
		List<Loot.Drop> drops = new ArrayList<>();
		drops.add(Loot.drop("tunnel_lint", 1, 3, 0.8));
		drops.add(Loot.scaled(part, 1, 2, 0.5));
		drops.add(Loot.scaled(scarce, 1, 1, 0.12));
		drops.add(Loot.rare(carried, 0.02));
		for (String belonging : BELONGINGS) {
			drops.add(Loot.rare(belonging, 0.005));
		}
		TYPES.get(id).drops(Loot.of(drops.toArray(Loot.Drop[]::new)));
	}

	private static void guardianType(RiftType type, RiftTier tier) {
		MobType def = MobType.define(guardianId(type, tier.number()), switch (type) {
			case RIMEFROST -> EntityTypes.STRAY;
			case THORNWILD -> EntityTypes.GOAT;
			case SANDGLASS -> EntityTypes.HUSK;
			case TIDEWRACK -> EntityTypes.DROWNED;
			case SCORCHLAND -> EntityTypes.BLAZE;
			case GLOOMFEN -> EntityTypes.WITCH;
		}).name(type.guardian).level(tier.mobLevel()).hp(tier.guardianHp()).damage(tier.raw(12)).scale(GUARDIAN_SCALE[type.ordinal()])
			.motes(Motes.LIGHT_PURPLE);
		TYPES.put(def.id(), def);
	}

	static String guardianId(RiftType type, int tier) {
		return PREFIX + "guardian_" + type.id + "_" + tier;
	}

	static MobType guardian(RiftType type, int tier) {
		return TYPES.get(guardianId(type, tier));
	}

	/** Spawns one wave mob for the rift's tier: HP and damage scale from the vanilla body, the way wild tiered mobs do. */
	static Mob spawnWave(String id, ServerLevel level, Vec3 pos, String owner, RiftTier tier) {
		MobType type = TYPES.get(id);
		Mob mob = Mobs.spawn(type, level, pos, owner);
		if (mob instanceof AbstractCubeMob slime) {
			// A size-1 slime deals no damage.
			slime.setSize(2, false);
		}
		double vanilla = DefaultAttributes.getSupplier(type.entityType()).getBaseValue(Attributes.MAX_HEALTH);
		Mobs.apply(mob, new MobProfile(id, Mobs.profile(mob).family(), tier.mobLevel(), tier.mobTier(),
			MobTiers.maxHp(vanilla, tier.mobLevel(), tier.mobTier()), 0, 0), type);
		return mob;
	}

	static boolean isRiftMob(MobProfile profile) {
		return profile.typeId() != null && profile.typeId().startsWith(PREFIX);
	}

	static boolean isRiftMob(LivingEntity entity) {
		return isRiftMob(Mobs.profile(entity));
	}

	static boolean isGuardian(MobProfile profile) {
		return profile.typeId() != null && profile.typeId().startsWith(PREFIX + "guardian_");
	}
}
