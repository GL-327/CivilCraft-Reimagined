package com.civilcraft.world.rift;

import com.civilcraft.mobs.Family;
import com.civilcraft.mobs.MobProfile;
import com.civilcraft.mobs.MobTiers;
import com.civilcraft.mobs.MobType;
import com.civilcraft.mobs.Mobs;
import java.util.HashMap;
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
import net.minecraft.world.entity.monster.cubemob.Slime;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.TeamColor;

/** Every mob a rift can field: the wave mobs of the six types, the guardians (one per type and tier) and the Crone's totem. */
final class RiftMobs {
	static final String PREFIX = "rift_";
	static final String TOTEM = "rift_curse_totem";
	private static final Map<String, MobType> TYPES = new HashMap<>();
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
		MobType.define(TOTEM, EntityTypes.IRON_GOLEM).name("Curse Totem").scale(0.6).glow(TeamColor.DARK_PURPLE).family(Family.OTHER);
	}

	private RiftMobs() {
	}

	private static MobType wave(String id, String name, EntityType<? extends Mob> entity, TeamColor glow) {
		MobType type = MobType.define(id, entity).name(name).glow(glow);
		TYPES.put(id, type);
		return type;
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
			.glow(TeamColor.LIGHT_PURPLE);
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
		if (mob instanceof Slime slime) {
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
