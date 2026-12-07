package com.civilcraft.settlement.siege;

import com.civilcraft.mobs.Family;
import com.civilcraft.mobs.Loot;
import com.civilcraft.mobs.MobProfile;
import com.civilcraft.mobs.MobTiers;
import com.civilcraft.mobs.MobType;
import com.civilcraft.mobs.Mobs;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

/** The three finale bosses. They are ordinary tiered mobs with a name and a better drop, so the damage pipeline and loot treat them like any other. */
final class SiegeMobs {
	static final int RAM_HP = 200_000;
	private static final double RAM_DAMAGE = 800;
	private static final double VINDICATOR_HEALTH = 24;
	private static final double RAVAGER_HEALTH = 100;

	static final MobType CAPTAIN = MobType.define("siege_captain", EntityTypes.VINDICATOR).name("Siege Captain").family(Family.ILLAGER)
		.equip(EquipmentSlot.MAINHAND, "minecraft:iron_axe")
		.drops(Loot.of(Loot.drop("feral_essence", 20, 40, 1)));
	static final MobType WARLORD = MobType.define("siege_warlord", EntityTypes.RAVAGER).name("Warlord").family(Family.ILLAGER)
		.drops(Loot.of(Loot.drop("feral_essence", 60, 100, 1)));
	static final MobType RAM = MobType.define("battering_ram", EntityTypes.RAVAGER).name("Battering Ram").family(Family.ILLAGER).scale(2);

	private SiegeMobs() {
	}

	/** Forces the class to load, which defines the types; they must exist before a world does. */
	static void register() {
	}

	static Mob captain(ServerLevel level, Vec3 at, int mobLevel, int tier, String owner) {
		return spawn(CAPTAIN, VINDICATOR_HEALTH, level, at, mobLevel, tier, owner);
	}

	static Mob warlord(ServerLevel level, Vec3 at, int mobLevel, int tier, String owner) {
		return spawn(WARLORD, RAVAGER_HEALTH, level, at, mobLevel, tier, owner);
	}

	static Mob ram(ServerLevel level, Vec3 at, int mobLevel, String owner) {
		Mob mob = Mobs.spawn(RAM, level, at, owner);
		Mobs.apply(mob, new MobProfile(RAM.id(), Family.ILLAGER, mobLevel, 0, RAM_HP, RAM_DAMAGE, 0), RAM);
		return mob;
	}

	private static Mob spawn(MobType type, double vanillaHealth, ServerLevel level, Vec3 at, int mobLevel, int tier, String owner) {
		Mob mob = Mobs.spawn(type, level, at, owner);
		Mobs.apply(mob, new MobProfile(type.id(), Family.ILLAGER, mobLevel, tier, MobTiers.maxHp(vanillaHealth, mobLevel, tier), 0, 0), type);
		return mob;
	}
}
