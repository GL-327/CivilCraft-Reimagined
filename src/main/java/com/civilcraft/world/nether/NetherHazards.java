package com.civilcraft.world.nether;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.config.Config;
import com.civilcraft.core.text.Txt;
import com.civilcraft.items.relic.Relics;
import com.civilcraft.stats.Mana;
import com.civilcraft.stats.Vitals;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Erupt;
import com.civilcraft.vfx.Meteor;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Telegraph;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * What the ground of the Nether does to the people on it. Every so often something happens where a player stands, and what
 * it is depends on the ground: a vent on basalt, embers on the open wastes, a wail in the soul sand, spores under the
 * crimson trees, and in the warped forest every enderman near turns to look. All but the last mark the ground first, so
 * a player who is watching steps off the mark and is not hurt.
 *
 * <p>What a strike takes is a share of the player's own health before Defense, so it matters at every level and armour
 * still helps. The Ash Veil halves it. Two pieces of Kilnplate halve vents and embers, and two of Soulwick turn the wail.
 */
public final class NetherHazards {
	static final double VENT_SHARE = 0.45;
	static final double EMBER_SHARE = 0.30;
	static final double WAIL_SHARE = 0.20;
	static final double SPORE_SHARE = 0.15;
	/** Seconds between one hazard and the next for a player: this many at least, and up to as many again. */
	private static final int GAP_SECONDS = 15;
	private static final int FIRST_SECONDS = 20;
	private static final int STATIC_RANGE = 20;

	private static final Map<UUID, Long> NEXT = new HashMap<>();
	private static final Set<String> TOLD = new HashSet<>();

	private NetherHazards() {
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
		if (!Nether.in(player) || !Config.get().netherHazards || !Nether.exposed(player)) {
			NEXT.remove(id);
			return;
		}
		long now = Tasks.tick();
		Long due = NEXT.get(id);
		if (due == null) {
			NEXT.put(id, now + FIRST_SECONDS * 20L);
			return;
		}
		if (now < due || !player.onGround()) {
			return;
		}
		RandomSource random = player.getRandom();
		NEXT.put(id, now + (GAP_SECONDS + random.nextInt(GAP_SECONDS + 1)) * 20L);
		ServerLevel level = player.level();
		switch (Nether.zone(level, player.blockPosition())) {
			case DELTAS -> vent(player, level);
			case WASTES -> embers(player, level, random);
			case VALLEY -> wail(player, level);
			case CRIMSON -> spores(player, level);
			case WARPED -> staticSurge(player, level);
		}
	}

	private static void vent(ServerPlayer player, ServerLevel level) {
		Vec3 at = player.position();
		tell(player, "vent", "&6A vent. &7The basalt marks itself before it goes. Step off the mark.");
		Telegraph.circle(level, at, 3, 30, 0xFF6A1E).onFire(() -> {
			Erupt.spikes(level, at, 3, 9, Blocks.MAGMA_BLOCK.defaultBlockState(), new Erupt.Options(2.6f, 0.8f, 12, 6));
			Sfx.play(level, at, SoundEvents.GENERIC_EXPLODE.value(), 0.8f, 0.7f);
			Sfx.burst(level, at.add(0, 0.5, 0), ParticleTypes.LAVA, 24, 0.4);
			strike(level, at, 3, VENT_SHARE, true, hit -> {
				hit.igniteForSeconds(4);
				Heat.add(hit, 15);
			});
		});
	}

	private static void embers(ServerPlayer player, ServerLevel level, RandomSource random) {
		// Embers need a roof far enough up to fall from.
		if (!level.getBlockState(player.blockPosition().above(5)).isAir()) {
			return;
		}
		tell(player, "embers", "&6Emberfall. &7Each one marks where it will land.");
		Vec3 centre = player.position();
		for (int i = 0; i < 3; i++) {
			Vec3 spot = i == 0 ? centre : centre.add(random.nextDouble() * 8 - 4, 0, random.nextDouble() * 8 - 4);
			Tasks.later(i * 8, () -> {
				Telegraph.circle(level, spot, 2.2, 28, 0xFF8A2A);
				Meteor.fall(level, spot, new Meteor.Options(28, 18, 5, 1.1f, Blocks.MAGMA_BLOCK.defaultBlockState(), 0xFF7A1A), () -> {
					Sfx.burst(level, spot.add(0, 0.4, 0), ParticleTypes.FLAME, 20, 0.25);
					Sfx.play(level, spot, SoundEvents.GENERIC_EXPLODE.value(), 0.6f, 1.1f);
					strike(level, spot, 2.2, EMBER_SHARE, true, hit -> {
						hit.igniteForSeconds(3);
						Heat.add(hit, 8);
					});
				});
			});
		}
	}

	private static void wail(ServerPlayer player, ServerLevel level) {
		Vec3 at = player.position();
		tell(player, "wail", "&bA wail. &7Something in the sand has noticed you. Do not be standing there when it arrives.");
		Sfx.circle(level, at.add(0, 0.2, 0), 3.5, ParticleTypes.SOUL, 24);
		Telegraph.circle(level, at, 3.5, 35, 0x5CE0F0).onFire(() -> {
			Sfx.sphere(level, at.add(0, 1, 0), 3, ParticleTypes.SOUL, 40);
			Sfx.play(level, at, SoundEvents.WITHER_SHOOT, 0.6f, 0.5f);
			strike(level, at, 3.5, WAIL_SHARE, false, hit -> {
				Mana.spend(hit, Mana.current(hit) / 2);
				hit.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 80, 1));
				hit.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 80, 0));
			});
		});
	}

	private static void spores(ServerPlayer player, ServerLevel level) {
		Vec3 at = player.position();
		tell(player, "spores", "&cSpores. &7The fungus under you is about to shed. Move.");
		Telegraph.circle(level, at, 3.5, 30, 0xB03A3A).onFire(() -> {
			Sfx.sphere(level, at.add(0, 1, 0), 3, ParticleTypes.CRIMSON_SPORE, 60);
			Sfx.play(level, at, SoundEvents.FIRECHARGE_USE, 0.5f, 0.5f);
			strike(level, at, 3.5, SPORE_SHARE, false, hit -> {
				hit.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 1));
				hit.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 160, 0));
			});
		});
	}

	/** Nothing is marked and nothing lands. Every enderman close by simply takes an interest. */
	private static void staticSurge(ServerPlayer player, ServerLevel level) {
		List<Mob> endermen = level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(STATIC_RANGE),
			mob -> mob.getType() == EntityTypes.ENDERMAN && mob.getTarget() == null);
		if (endermen.isEmpty()) {
			return;
		}
		tell(player, "static", "&dStatic. &7The air in here carries. Everything tall and thin nearby just heard you.");
		for (Mob enderman : endermen) {
			enderman.setTarget(player);
		}
		Sfx.burst(level, player.position().add(0, 1, 0), ParticleTypes.PORTAL, 30, 0.6);
		Sfx.play(level, player.position(), SoundEvents.ENDERMAN_TELEPORT, 0.7f, 0.5f);
	}

	/** Hits every exposed player inside the circle. {@code fire} says whether it is a vent or an ember, which Kilnplate dulls. */
	private static void strike(ServerLevel level, Vec3 at, double radius, double share, boolean fire, Consumer<ServerPlayer> also) {
		for (ServerPlayer hit : level.players()) {
			if (!Nether.exposed(hit) || hit.position().distanceToSqr(at) > radius * radius) {
				continue;
			}
			if (!fire && Nether.pieces(hit, Nether.SOULWICK) >= 2) {
				continue;
			}
			double amount = Vitals.maxHp(hit) * share;
			if (Relics.has(hit, Nether.VEIL)) {
				amount /= 2;
			}
			if (fire && Nether.pieces(hit, Nether.KILNPLATE) >= 2) {
				amount /= 2;
			}
			Damage.deal(hit, null, Hit.mob(amount));
			also.accept(hit);
		}
	}

	/** Explains a hazard the first time a player meets it, once a session. */
	private static void tell(ServerPlayer player, String kind, String text) {
		if (TOLD.add(player.getUUID() + kind)) {
			Txt.send(player, text);
		}
	}
}
