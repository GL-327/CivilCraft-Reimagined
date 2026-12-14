package com.civilcraft.items.ability.end;

import static com.civilcraft.stats.Stat.DEFENSE;
import static com.civilcraft.stats.Stat.INTELLIGENCE;
import static com.civilcraft.stats.Stat.MINING_FORTUNE;
import static com.civilcraft.stats.Stat.SPEED;

import com.civilcraft.core.Tasks;
import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.ability.gather.Buffs;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.items.relic.Relics;
import com.civilcraft.mobs.Mobs;
import com.civilcraft.stats.Mana;
import com.civilcraft.stats.StatMap;
import com.civilcraft.stats.Vitals;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.DamageEvents;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.stats.damage.Strike;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Shockwave;
import com.civilcraft.vfx.Telegraph;
import com.civilcraft.world.end.End;
import com.civilcraft.world.end.Thinning;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;

/** What the End gear does. The sets, the weapons and the tool read from here, and a few of them share the Gapped mark. */
public final class EndAbilities {
	public static final String SEAL = "plug_seal";
	/** What a Gapped target takes extra from anyone, and for how long. */
	static final double GAPPED_BONUS = 15;
	static final double SEAL_BONUS = 12;
	private static final int GAPPED_TICKS = 100;

	private static final Map<UUID, Long> GAPPED = new HashMap<>();
	private static boolean ready;

	private EndAbilities() {
	}

	public static void init() {
		if (ready) {
			return;
		}
		ready = true;
		DamageEvents.BEFORE_HIT.register(EndAbilities::modify);
		ServerLifecycleEvents.SERVER_STARTED.register(server -> Tasks.every(1200, () -> GAPPED.values().removeIf(until -> until < Tasks.tick())));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> GAPPED.clear());
	}

	private static void modify(Strike strike) {
		ServerPlayer player = strike.player();
		if (player == null) {
			return;
		}
		LivingEntity victim = strike.victim();
		Long until = GAPPED.get(victim.getUUID());
		if (until != null && until > Tasks.tick()) {
			strike.addPercent(GAPPED_BONUS);
		}
		if (Relics.has(player, SEAL) && isPlug(victim)) {
			strike.addPercent(SEAL_BONUS);
		}
	}

	/** The dragon and the Voidwright: what the Plug Seal was made against. */
	private static boolean isPlug(LivingEntity victim) {
		if (victim instanceof EnderDragon) {
			return true;
		}
		var profile = Mobs.storedProfile(victim);
		return profile != null && "end_voidwright".equals(profile.typeId());
	}

	private static void gap(LivingEntity target) {
		GAPPED.put(target.getUUID(), Tasks.tick() + GAPPED_TICKS);
	}

	/** Chorus Thorn, Bloom Step: steps to where you look, up to 10 blocks, and leaves a bloom that goes off a moment later. */
	public static boolean bloomStep(AbilityUse use) {
		ServerPlayer player = use.player();
		ServerLevel level = player.level();
		Vec3 eye = player.getEyePosition();
		Vec3 end = level.clip(new ClipContext(eye, eye.add(player.getLookAngle().scale(10)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getLocation();
		Vec3 to = end.subtract(player.getLookAngle().scale(0.6));
		BlockPos spot = BlockPos.containing(to);
		if (!level.getBlockState(spot).isAir() || !level.getBlockState(spot.above()).isAir()) {
			return false;
		}
		Vec3 from = player.position();
		Sfx.burst(level, from.add(0, 1, 0), ParticleTypes.PORTAL, 20, 0.3);
		player.teleportTo(to.x, to.y, to.z);
		player.resetFallDistance();
		Sfx.play(level, to, SoundEvents.CHORUS_FRUIT_TELEPORT, 1f, 1f);
		Telegraph.circle(level, from, 3, 14, 0xD070E0).onFire(() -> {
			Sfx.sphere(level, from.add(0, 1, 0), 2.8, ParticleTypes.PORTAL, 40);
			Sfx.play(level, from, SoundEvents.CHORUS_FLOWER_GROW, 1f, 1.2f);
			Damage.area(level, from, 3, player, Hit.ability(300, 0.6), Gear.enemies(player));
		});
		return true;
	}

	/** Hollow Lantern, Pull Down: the ground where you look opens and everything near it falls toward the middle. */
	public static boolean pullDown(AbilityUse use) {
		ServerPlayer player = use.player();
		ServerLevel level = player.level();
		Vec3 eye = player.getEyePosition();
		Vec3 at = level.clip(new ClipContext(eye, eye.add(player.getLookAngle().scale(16)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getLocation();
		Telegraph.circle(level, at, 5, 16, 0x8A4AD0).onFire(() -> {
			Sfx.sphere(level, at.add(0, 1, 0), 4.5, ParticleTypes.REVERSE_PORTAL, 60);
			Sfx.play(level, at, SoundEvents.ENDERMAN_STARE, 0.9f, 0.5f);
			for (LivingEntity hit : Damage.area(level, at, 5, player, Hit.ability(480, 1.0), Gear.enemies(player))) {
				Vec3 in = at.subtract(hit.position()).multiply(1, 0, 1);
				if (in.lengthSqr() > 0.04) {
					Vec3 dir = in.normalize().scale(Math.min(1.4, in.length() * 0.4));
					hit.setDeltaMovement(hit.getDeltaMovement().add(dir.x, 0.2, dir.z));
				}
				gap(hit);
			}
		});
		return true;
	}

	/** Anchor Pike, Pin: holds a target where it stands. Bosses are slowed instead. */
	public static boolean pin(AbilityUse use) {
		LivingEntity target = use.context().target();
		if (target == null) {
			return false;
		}
		if (Gear.resistsControl(target)) {
			Gear.slow(target, 40, 40);
		} else {
			Gear.slow(target, 90, 30);
		}
		Sfx.burst(use.player().level(), target.position().add(0, 1, 0), ParticleTypes.END_ROD, 8, 0.05);
		return true;
	}

	/** Anchor Maul, Drop Anchor: a slam that pulls everything within 5 blocks in and holds it for two seconds. */
	public static boolean dropAnchor(AbilityUse use) {
		ServerPlayer player = use.player();
		ServerLevel level = player.level();
		Vec3 at = player.position();
		Telegraph.circle(level, at, 5, 10, 0xE0C040).onFire(() -> {
			Shockwave.ring(level, at, 5, Shockwave.Options.DEFAULT);
			Sfx.play(level, at, SoundEvents.ANVIL_LAND, 1f, 0.5f);
			for (LivingEntity hit : Damage.area(level, at, 5, player, Hit.ability(560, 0.6), Gear.enemies(player))) {
				Vec3 in = at.subtract(hit.position()).multiply(1, 0, 1);
				if (in.lengthSqr() > 0.04) {
					Vec3 dir = in.normalize().scale(Math.min(1.2, in.length() * 0.35));
					hit.setDeltaMovement(hit.getDeltaMovement().add(dir.x, 0, dir.z));
				}
				if (Gear.resistsControl(hit)) {
					Gear.slow(hit, 40, 40);
				} else {
					Gear.slow(hit, 90, 40);
				}
			}
		});
		return true;
	}

	/** Seal Breaker, Unseam: a wide cut that leaves everything it touches Gapped, taking 15% more from anyone. */
	public static boolean unseam(AbilityUse use) {
		ServerPlayer player = use.player();
		Gear.slash(player, 0xC080FF, 7, 130);
		for (LivingEntity hit : Gear.coneHit(player, 7, 65, 2.2, 0.5, null)) {
			gap(hit);
			Sfx.burst(player.level(), hit.position().add(0, 1, 0), ParticleTypes.REVERSE_PORTAL, 12, 0.2);
		}
		Sfx.play(player.level(), player.position(), SoundEvents.ENDER_DRAGON_FLAP, 1f, 0.7f);
		return true;
	}

	/** Chorusgrown, Sprout: a kill heals 6% of your health and gives +25 Speed for 5 s. */
	public static boolean sprout(AbilityUse use) {
		ServerPlayer player = use.player();
		if (Gear.setForm(player, End.CHORUSGROWN) == 0) {
			return false;
		}
		Damage.heal(player, Vitals.maxHp(player) * 0.06);
		Buffs.give(player, "chorus_sprout", StatMap.of(SPEED, 25), 100);
		Sfx.burst(player.level(), player.position().add(0, 1, 0), ParticleTypes.HAPPY_VILLAGER, 8, 0.1);
		return true;
	}

	/** Voidcaller, Hollow Weave: once a second in the End a little mana comes back, and Intelligence rises. */
	public static void hollowWeave(ServerPlayer player) {
		boolean in = End.in(player);
		Buffs.set(player, "hollow_weave", in, StatMap.of(INTELLIGENCE, 120), End.VOIDCALLER);
		if (in) {
			Mana.restore(player, Mana.max(player) * 0.015);
		}
	}

	/** Plugwarden, Held Fast: in the End +150 Defense. Thinning cannot build on the whole set at all. */
	public static void heldFast(ServerPlayer player) {
		Buffs.set(player, "held_fast", End.in(player), StatMap.of(DEFENSE, 150), End.PLUGWARDEN);
		player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 60, 0, true, false, false));
	}

	/** Seamfinder's Pick, Edge Sense: +100 Mining Fortune while it is held in the End. */
	public static boolean edgeSense(AbilityUse use) {
		if (!End.in(use.player())) {
			return false;
		}
		Buffs.give(use.player(), "edge_sense", StatMap.of(MINING_FORTUNE, 100), 30);
		return true;
	}

	/** Tether Flask: 60 thinning off and half the gain for three minutes. */
	public static boolean drinkTether(AbilityUse use) {
		ServerPlayer player = use.player();
		Thinning.tether(player, 60, 3_600);
		Sfx.play(player.level(), player.position(), SoundEvents.AMETHYST_BLOCK_CHIME, 0.8f, 1.2f);
		if (!player.isCreative()) {
			use.stack().shrink(1);
		}
		return true;
	}


}
