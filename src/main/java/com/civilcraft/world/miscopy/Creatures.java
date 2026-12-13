package com.civilcraft.world.miscopy;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.config.Config;
import com.civilcraft.mixin.MobAccessor;
import com.civilcraft.mobs.Danger;
import com.civilcraft.mobs.Mobs;
import com.civilcraft.settlement.Settlements;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.fish.WaterAnimal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;

/** Wrong sizes and watchers: wild animals and monsters that came out of the copy a little off. */
final class Creatures {
	private static final String DONE_TAG = "cc_miscopied";
	private static final String WATCHER_TAG = "cc_watcher";
	private static final int LOOK_PERIOD = 4;
	private static final double SEE_RANGE = 24;
	private static final double WAKE_RANGE = 32;

	private static final Set<Mob> WATCHERS = new HashSet<>();

	private Creatures() {
	}

	static void init() {
		ServerEntityEvents.ENTITY_LOAD.register(Creatures::onLoad);
		ServerEntityEvents.ENTITY_UNLOAD.register((entity, level) -> {
			if (entity instanceof Mob mob) {
				WATCHERS.remove(mob);
			}
		});
		Tasks.every(LOOK_PERIOD, Creatures::tick);
	}

	private static void onLoad(Entity entity, ServerLevel level) {
		if (!(entity instanceof Mob mob) || level.dimension() != Level.OVERWORLD) {
			return;
		}
		if (mob.entityTags().contains(WATCHER_TAG)) {
			watch(mob);
			return;
		}
		if (mob.entityTags().contains(DONE_TAG) || !eligible(mob)) {
			return;
		}
		mob.addTag(DONE_TAG);
		int fidelity = Danger.fidelity(Danger.distance(level, mob.blockPosition()), Danger.borderRadius(level));
		if (fidelity >= 100 || Settlements.at(level, mob.blockPosition()) != null) {
			return;
		}
		Config config = Config.get();
		mob.getAttribute(Attributes.SCALE).setBaseValue(MiscopyRules.scale(fidelity, config.miscopyScaleSpread, mob.getRandom().nextDouble() * 2 - 1));
		if (mob instanceof Animal && mob.getRandom().nextDouble() < MiscopyRules.watcherChance(fidelity, config.miscopyWatcherChance)) {
			mob.addTag(WATCHER_TAG);
			watch(mob);
		}
	}

	/** Natural animals and monsters only: nothing with a profile of its own (bosses, slayer mobs, sea creatures), nothing tamed or herded. */
	private static boolean eligible(Mob mob) {
		EntitySpawnReason reason = mob.spawnReason();
		if (reason != EntitySpawnReason.NATURAL && reason != EntitySpawnReason.CHUNK_GENERATION) {
			return false;
		}
		if (!(mob instanceof Animal || mob instanceof Enemy) || mob instanceof WaterAnimal || Mobs.isTyped(mob)) {
			return false;
		}
		return !(mob instanceof TamableAnimal pet && (pet.isTame() || pet.getOwnerReference() != null)) && mob.getAttribute(Attributes.SCALE) != null;
	}

	/** The goal holds a watcher's feet still; breeding is let through. The look itself is done in {@link #tick}. */
	private static void watch(Mob mob) {
		WATCHERS.add(mob);
		((MobAccessor) mob).civilcraft$goals().addGoal(0, new Goal() {
			{
				setFlags(EnumSet.of(Flag.MOVE));
			}

			@Override
			public boolean canUse() {
				return !(mob instanceof Animal animal && animal.isInLove());
			}
		});
	}

	private static void tick() {
		if (WATCHERS.isEmpty()) {
			return;
		}
		for (Mob mob : WATCHERS) {
			if (!(mob.level() instanceof ServerLevel level) || !mob.isAlive()) {
				continue;
			}
			ServerPlayer player = nearestWithin(level, mob, WAKE_RANGE);
			if (player == null || player.distanceToSqr(mob) > SEE_RANGE * SEE_RANGE) {
				continue;
			}
			mob.getLookControl().setLookAt(player, 90, 90);
			double dx = player.getX() - mob.getX(), dz = player.getZ() - mob.getZ();
			float yaw = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90;
			mob.setYRot(yaw);
			mob.setYBodyRot(yaw);
			mob.setYHeadRot(yaw);
		}
	}

	private static ServerPlayer nearestWithin(ServerLevel level, Mob mob, double range) {
		return level.getNearestPlayer(mob.getX(), mob.getY(), mob.getZ(), range, player -> !player.isSpectator()) instanceof ServerPlayer p ? p : null;
	}
}
