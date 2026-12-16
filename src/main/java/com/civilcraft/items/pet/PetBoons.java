package com.civilcraft.items.pet;

import com.civilcraft.items.CooldownMath;
import com.civilcraft.items.pet.Boon.Kind;
import com.civilcraft.items.pet.Pets.Active;
import com.civilcraft.mobs.Family;
import com.civilcraft.mobs.MobProfile;
import com.civilcraft.mobs.Mobs;
import com.civilcraft.skills.Skill;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import org.jspecify.annotations.Nullable;

/** What the active pet's boons add up to for one mob, skill or cast. Every sum is capped, so no table can run away. */
final class PetBoons {
	private PetBoons() {
	}

	/** The boons of one kind that reach this mob, added up and held to that kind's cap. */
	static double against(@Nullable Active active, Kind kind, LivingEntity mob) {
		if (active == null || active.pet().boons().length == 0) {
			return 0;
		}
		MobProfile profile = Mobs.profile(mob);
		return against(active, kind, profile.family(), profile.typeId());
	}

	static double against(@Nullable Active active, Kind kind, Family family, @Nullable String typeId) {
		if (active == null) {
			return 0;
		}
		double sum = 0;
		for (Boon boon : active.pet().boons(active.level(), kind)) {
			if (boon.matches(family, typeId)) {
				sum += boon.value();
			}
		}
		return cap(kind, sum);
	}

	/** Percent more XP in {@code skill} from the active pet's boons. */
	static double skillXp(@Nullable Active active, Skill skill) {
		if (active == null) {
			return 0;
		}
		double sum = 0;
		for (Boon boon : active.pet().boons(active.level(), Kind.SKILL_XP)) {
			if (boon.skill() == skill) {
				sum += boon.value();
			}
		}
		return cap(Kind.SKILL_XP, sum);
	}

	/** Percent shorter item ability cooldowns. */
	static double cooldownPercent(@Nullable Active active) {
		if (active == null) {
			return 0;
		}
		double sum = 0;
		for (Boon boon : active.pet().boons(active.level(), Kind.COOLDOWN)) {
			sum += boon.value();
		}
		return cap(Kind.COOLDOWN, sum);
	}

	static double cap(Kind kind, double sum) {
		double most = switch (kind) {
			case DAMAGE_VS -> Boon.MAX_DAMAGE;
			case DEFENSE_VS -> Boon.MAX_DEFENSE;
			case FIND_VS -> Boon.MAX_FIND;
			case COINS_VS -> Boon.MAX_COINS;
			case SKILL_XP -> Boon.MAX_XP;
			case COOLDOWN -> Boon.MAX_COOLDOWN;
			case LOSE_TRACK -> 64;
		};
		return Math.clamp(sum, 0, most);
	}

	static double cooldownFactor(@Nullable Active active) {
		return CooldownMath.factorFor(cooldownPercent(active));
	}

	/** Once a second: mobs the pet's boon is about let go of a player who is further off than the boon says. */
	static void loseTrack(ServerPlayer player, ServerLevel level, Active active) {
		for (Boon boon : active.pet().boons(active.level(), Kind.LOSE_TRACK)) {
			double range = boon.value();
			for (Mob mob : level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(range + 24))) {
				if (mob.getTarget() == player && mob.distanceTo(player) > range) {
					MobProfile profile = Mobs.profile(mob);
					if (boon.matches(profile.family(), profile.typeId())) {
						mob.setTarget(null);
					}
				}
			}
		}
	}
}
