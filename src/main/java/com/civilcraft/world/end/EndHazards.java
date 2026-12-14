package com.civilcraft.world.end;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.text.Txt;
import com.civilcraft.items.relic.Relics;
import com.civilcraft.stats.Vitals;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Shockwave;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Telegraph;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.Vec3;

/**
 * What the ground of the End does to the people on it. Every so often something happens where a player stands, and what it
 * is depends on the ground: a fold on the main island, a bloom of chorus on the midlands and highlands, a shear of wind on
 * the barrens and a pull toward the edge on the small islands. Each one marks the ground first, so a player who is watching
 * steps off the mark and is not hurt. What a strike takes is a share of the player's own health before Defense.
 */
public final class EndHazards {
	static final double FOLD_SHARE = 0.30;
	static final double BLOOM_SHARE = 0.15;
	static final double SHEAR_SHARE = 0.20;
	static final double PULL_SHARE = 0.15;
	private static final int GAP_SECONDS = 15;
	private static final int FIRST_SECONDS = 20;

	private static final Map<UUID, Long> NEXT = new HashMap<>();
	private static final Set<String> TOLD = new HashSet<>();

	private EndHazards() {
	}

	static void init() {
		ServerPlayerEvents.LEAVE.register(player -> NEXT.remove(player.getUUID()));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			NEXT.clear();
			TOLD.clear();
		});
	}

	static void tick(ServerPlayer player) {
		UUID id = player.getUUID();
		if (!End.in(player) || !End.enabled() || !End.exposed(player)) {
			NEXT.remove(id);
			return;
		}
		long now = Tasks.tick();
		Long due = NEXT.get(id);
		if (due == null) {
			NEXT.put(id, now + FIRST_SECONDS * 20L);
			return;
		}
		if (now < due || !player.onGround() || DragonFight.fighting(player)) {
			return;
		}
		NEXT.put(id, now + (GAP_SECONDS + player.getRandom().nextInt(GAP_SECONDS + 1)) * 20L);
		ServerLevel level = player.level();
		switch (End.zone(level, player.blockPosition())) {
			case MAIN -> fold(player, level);
			case MIDLANDS, HIGHLANDS -> bloom(player, level);
			case BARRENS -> shear(player, level);
			case SMALL -> pull(player, level);
		}
	}

	private static void fold(ServerPlayer player, ServerLevel level) {
		Vec3 at = player.position();
		tell(player, "fold", "&dA fold. &7The ground marks itself where gravity is about to let go. Step off the mark.");
		Telegraph.circle(level, at, 3, 30, 0xB060FF).onFire(() -> {
			Shockwave.ring(level, at, 3, Shockwave.Options.DEFAULT);
			Sfx.play(level, at, SoundEvents.ENDER_DRAGON_FLAP, 1f, 0.6f);
			strike(level, at, 3, FOLD_SHARE, hit -> {
				fling(hit, 0, 0.95, 0);
				Thinning.add(hit, 10);
			});
		});
	}

	private static void bloom(ServerPlayer player, ServerLevel level) {
		Vec3 at = player.position();
		tell(player, "bloom", "&5A bloom. &7The chorus under you is about to bud. It throws what stands on it.");
		Sfx.circle(level, at.add(0, 0.2, 0), 3, ParticleTypes.PORTAL, 24);
		Telegraph.circle(level, at, 3, 30, 0xD070E0).onFire(() -> {
			Sfx.sphere(level, at.add(0, 1, 0), 3, ParticleTypes.PORTAL, 60);
			Sfx.play(level, at, SoundEvents.CHORUS_FLOWER_GROW, 1f, 0.7f);
			strike(level, at, 3, BLOOM_SHARE, hit -> {
				hit.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 80, 1));
				Vec3 away = hit.position().subtract(at).multiply(1, 0, 1);
				Vec3 dir = away.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : away.normalize();
				fling(hit, dir.x * 1.2, 0.5, dir.z * 1.2);
				Thinning.add(hit, 6);
			});
		});
	}

	private static void shear(ServerPlayer player, ServerLevel level) {
		Vec3 at = player.position();
		Vec3 from = at.add(Math.cos(player.getYRot()) * 14, 0, Math.sin(player.getYRot()) * 14);
		Vec3 along = at.subtract(from).multiply(1, 0, 1).normalize();
		Vec3 end = from.add(along.scale(28));
		tell(player, "shear", "&bA shear. &7A lane of wind from the void is marked across the ground. Get out of the lane.");
		Telegraph lane = Telegraph.line(level, from, end, 3, 30, 0x9A9AFF);
		lane.onFire(() -> {
			Sfx.line(level, from.add(0, 0.5, 0), end.add(0, 0.5, 0), ParticleTypes.CLOUD, 0.6);
			Sfx.play(level, at, SoundEvents.ENDER_DRAGON_FLAP, 1f, 1.4f);
			for (ServerPlayer hit : level.players()) {
				if (End.exposed(hit) && lane.contains(hit.position())) {
					damage(hit, SHEAR_SHARE);
					fling(hit, along.x * 1.6, 0.4, along.z * 1.6);
					Thinning.add(hit, 6);
				}
			}
		});
	}

	private static void pull(ServerPlayer player, ServerLevel level) {
		Vec3 at = player.position();
		tell(player, "pull", "&8A pull. &7The void tugs at a ring of ground. It drags whatever is in it toward the edge.");
		Telegraph.circle(level, at, 4, 32, 0x6A4AA0).onFire(() -> {
			Sfx.sphere(level, at.add(0, 1, 0), 3.5, ParticleTypes.REVERSE_PORTAL, 50);
			Sfx.play(level, at, SoundEvents.ENDERMAN_STARE, 0.6f, 0.5f);
			Vec3 edge = nearestEdge(level, at);
			strike(level, at, 4, PULL_SHARE, hit -> {
				fling(hit, edge.x * 0.9, 0.3, edge.z * 0.9);
				Thinning.add(hit, 8);
			});
		});
	}

	/** The way toward the closest open void from here, flat and unit length, or an arbitrary direction when it is all land. */
	static Vec3 nearestEdge(ServerLevel level, Vec3 at) {
		Vec3 best = new Vec3(1, 0, 0);
		double bestDistance = Double.MAX_VALUE;
		for (int i = 0; i < 8; i++) {
			double angle = i * Math.PI / 4;
			Vec3 dir = new Vec3(Math.cos(angle), 0, Math.sin(angle));
			for (int reach = 2; reach <= 24; reach += 2) {
				BlockPos probe = BlockPos.containing(at.add(dir.scale(reach)));
				if (level.getBlockState(probe.below()).isAir() && level.getBlockState(probe.below(2)).isAir() && level.getBlockState(probe.below(3)).isAir()) {
					if (reach < bestDistance) {
						bestDistance = reach;
						best = dir;
					}
					break;
				}
			}
		}
		return best;
	}

	private static void fling(ServerPlayer player, double x, double y, double z) {
		player.setDeltaMovement(player.getDeltaMovement().add(x, y, z));
		player.connection.send(new ClientboundSetEntityMotionPacket(player));
	}

	private static void damage(ServerPlayer player, double share) {
		double amount = Vitals.maxHp(player) * share;
		if (Relics.has(player, End.TETHER)) {
			amount *= 0.75;
		}
		Damage.deal(player, null, Hit.mob(amount));
	}

	/** Hits every exposed player inside the circle. */
	private static void strike(ServerLevel level, Vec3 at, double radius, double share, Consumer<ServerPlayer> also) {
		for (ServerPlayer hit : level.players()) {
			if (End.exposed(hit) && hit.position().distanceToSqr(at) <= radius * radius) {
				damage(hit, share);
				also.accept(hit);
			}
		}
	}

	private static void tell(ServerPlayer player, String kind, String text) {
		if (TOLD.add(player.getUUID() + kind)) {
			Txt.send(player, text);
		}
	}
}
