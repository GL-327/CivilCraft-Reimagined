package com.civilcraft.items.ability.slayer;

import com.civilcraft.core.Tasks;
import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.ability.BowShots;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.DamageEvents;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Displays;
import com.civilcraft.vfx.Erupt;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.Xf;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Ossuary armor and Marshal's Longbow. */
public final class SkeletonGear {
	public static final String SET = "ossuary";
	public static final String BOW = "marshal_longbow";

	private static final int SHARDS = 5;
	private static final double SHARD_SPREAD = 20;
	private static final double SHARD_RANGE = 16;
	private static final int BANNER_TICKS = 200;
	private static final double BANNER_RADIUS = 8;

	private record Banner(ServerPlayer owner, ServerLevel level, Vec3 pos, long until) {
		boolean covers(ServerPlayer player) {
			return Gear.friendly(owner, player) && player.level() == level && Tasks.tick() < until && player.position().distanceToSqr(pos) <= BANNER_RADIUS * BANNER_RADIUS;
		}
	}

	private static final List<Banner> BANNERS = new ArrayList<>();
	private static final PlayerState<Gear.Streak> VOLLEYS = PlayerState.of(Gear.Streak::new);

	private SkeletonGear() {
	}

	public static void init() {
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> BANNERS.clear());
		BowShots.FULL_DRAW.register((shooter, arrow) -> {
			if (Gear.setForm(shooter, SET) > 0 && VOLLEYS.get(shooter).advance(null, 3)) {
				shards(shooter, arrow);
			}
		});
		DamageEvents.BEFORE_HIT.register(strike -> {
			ServerPlayer player = strike.player();
			if (player != null && strike.kind() == Hit.Kind.RANGED && underBanner(player)) {
				strike.addPercent(15);
			}
		});
		DamageEvents.AFTER_HIT.register((victim, attacker, amount, crit, kind) -> {
			if (kind == Hit.Kind.RANGED && attacker instanceof ServerPlayer player && underBanner(player)) {
				pierce(player, victim, amount);
			}
		});
	}

	private static boolean underBanner(ServerPlayer player) {
		BANNERS.removeIf(banner -> Tasks.tick() >= banner.until());
		for (Banner banner : BANNERS) {
			if (banner.covers(player)) {
				return true;
			}
		}
		return false;
	}

	/** Five bone shards fly out of the arrow's line, each carrying 30% of one arrow hit. */
	private static void shards(ServerPlayer player, AbstractArrow arrow) {
		ServerLevel level = player.level();
		Vec3 from = arrow.position();
		Vec3 aim = arrow.getDeltaMovement().normalize();
		double damage = Damage.meleeBase(player) * 0.3;
		for (double angle : BowShots.fan(SHARDS, SHARD_SPREAD)) {
			Vec3 direction = aim.yRot((float) -Math.toRadians(angle));
			Vec3 end = from.add(direction.scale(SHARD_RANGE));
			LivingEntity hit = null;
			for (LivingEntity candidate : Gear.along(player, from, end, 0.3)) {
				if (hit == null || candidate.distanceToSqr(from) < hit.distanceToSqr(from)) {
					hit = candidate;
				}
			}
			Vec3 stop = hit == null ? end : hit.getBoundingBox().getCenter();
			Scene scene = Scene.at(level, from);
			var bone = scene.add(Displays.fullBright(Displays.item(new ItemStack(Items.BONE), Xf.identity().scale(0.5f))));
			scene.at(1, () -> scene.tween(bone, Xf.at(stop.subtract(from)).scale(0.5f).rotY((float) -Math.toDegrees(Math.atan2(direction.x, direction.z))), 5));
			scene.lifetime(8).start();
			if (hit != null) {
				// An ability hit, so the shards neither trigger the bow's own on-hit effects nor pierce again.
				Damage.deal(hit, player, Hit.ability(damage, 0).ignoringIFrames());
			}
		}
	}

	/** An arrow that passes through the first target and strikes one more behind it, for the same damage. */
	private static void pierce(ServerPlayer player, LivingEntity victim, double amount) {
		Vec3 behind = victim.position().subtract(player.position()).normalize();
		LivingEntity next = null;
		double best = Double.MAX_VALUE;
		for (LivingEntity candidate : Gear.nearby(player.level(), victim.position(), 4, Gear.enemies(player))) {
			Vec3 offset = candidate.position().subtract(victim.position());
			if (candidate != victim && offset.dot(behind) > 0 && offset.lengthSqr() < best) {
				next = candidate;
				best = offset.lengthSqr();
			}
		}
		if (next != null) {
			Damage.deal(next, player, Hit.trueDamage(amount).ignoringIFrames());
		}
	}

	public static boolean marshalsCommand(AbilityUse use) {
		ServerPlayer player = use.player();
		ServerLevel level = player.level();
		Vec3 pos = player.position();
		BANNERS.add(new Banner(player, level, pos, Tasks.tick() + BANNER_TICKS));
		Scene scene = Scene.at(level, pos);
		scene.add(Displays.block(Blocks.BONE_BLOCK.defaultBlockState(), Xf.at(-0.08, 0, -0.08).scale(0.16f, 2.6f, 0.16f)));
		scene.add(Displays.block(Blocks.WOOL.pick(DyeColor.WHITE).defaultBlockState(), Xf.at(0.08, 1.5, -0.04).scale(1.1f, 0.9f, 0.08f)));
		scene.add(Displays.block(Blocks.BONE_BLOCK.defaultBlockState(), Xf.at(-0.2, 2.6, -0.2).scale(0.4f)));
		scene.lifetime(BANNER_TICKS).start();
		Erupt.spikes(level, pos, 1.5, 6, Blocks.BONE_BLOCK.defaultBlockState(), new Erupt.Options(0.8f, 0.3f, 20, 4));
		return true;
	}

	/** A fully drawn arrow that lands next to the ground pins the target's surroundings with bone spikes. */
	public static boolean pinningShot(AbilityUse use) {
		ServerPlayer player = use.player();
		LivingEntity target = use.context().target();
		if (target == null || !BowShots.lastShotWasFull(player) || target.level().noCollision(target, target.getBoundingBox().expandTowards(0, -1.5, 0))) {
			return false;
		}
		boolean up = Gear.upgraded(use);
		ServerLevel level = player.level();
		Erupt.spikes(level, target.position(), 2, 9, Blocks.BONE_BLOCK.defaultBlockState(), new Erupt.Options(1.8f, 0.5f, 14, 5));
		Hit splash = Hit.trueDamage(use.context().amount() * (up ? 0.6 : 0.4)).ignoringIFrames();
		for (LivingEntity near : Gear.nearby(level, target.position(), 2, Gear.enemies(player))) {
			if (near != target && Damage.deal(near, player, splash) && up) {
				Gear.slow(near, 100, 10);
			}
		}
		return true;
	}
}
