package com.civilcraft.items.ability.signature;

import com.civilcraft.core.Tasks;
import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.items.ability.slayer.PlayerState;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Displays;
import com.civilcraft.vfx.Erupt;
import com.civilcraft.vfx.Sfx;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** The Venomous Dagger: poison stacks that tick as true damage and bloom into spikes at ten. */
public final class Venom {
	private static final int MAX_STACKS = 10;
	private static final int REFRESH_TICKS = 100;
	private static final double STACK_SHARE = 0.03;
	private static final double BLOOM_MULTIPLE = 4;
	private static final double BLOOM_RADIUS = 4;
	private static final int BLOOM_SPREAD = 5;
	private static final int BLOOM_COOLDOWN = 240;
	private static final int ENVENOM_HITS = 5;
	private static final int ENVENOM_STACKS = 2;
	private static final int TRACKED = 24;

	private static final class Poison {
		int stacks;
		long until;
		long bloomReady;
	}

	private static final class Venoms {
		final Map<UUID, Poison> targets = new HashMap<>();
		double lastHit;
		int envenomed;
	}

	private static final PlayerState<Venoms> STATE = PlayerState.of(Venoms::new);

	private Venom() {
	}

	public static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(server -> Tasks.every(20, Venom::tick));
	}

	/** Stacks after a hit that adds {@code add}, never above the cap. */
	public static int stacksAfter(int stacks, int add) {
		return Math.min(MAX_STACKS, stacks + add);
	}

	/** True damage a poisoned target takes each second. */
	public static double tickDamage(int stacks, double lastHit) {
		return stacks * STACK_SHARE * lastHit;
	}

	public static boolean toxin(AbilityUse use) {
		LivingEntity target = use.context().target();
		if (target == null) {
			return false;
		}
		ServerPlayer player = use.player();
		Venoms venoms = STATE.get(player);
		venoms.lastHit = use.context().amount();
		int add = 1;
		if (venoms.envenomed > 0) {
			venoms.envenomed--;
			add = ENVENOM_STACKS;
		}
		poison(venoms, target, add);
		Poison poison = venoms.targets.get(target.getUUID());
		// At the cap of tracked targets a new one is not poisoned at all, so there may be nothing to read here.
		if (poison != null && poison.stacks >= MAX_STACKS && Tasks.tick() >= poison.bloomReady) {
			poison.bloomReady = Tasks.tick() + BLOOM_COOLDOWN;
			bloom(player, venoms, target);
		}
		return true;
	}

	public static boolean envenom(AbilityUse use) {
		STATE.get(use.player()).envenomed = ENVENOM_HITS;
		Sfx.play(use.level(), use.player().position(), SoundEvents.BREWING_STAND_BREW, 1f, 0.7f);
		Sfx.burst(use.level(), use.player().position().add(0, 1.2, 0), ParticleTypes.ITEM_SLIME, 12, 0.15);
		return true;
	}

	private static void poison(Venoms venoms, LivingEntity target, int add) {
		long now = Tasks.tick();
		if (venoms.targets.size() >= TRACKED) {
			venoms.targets.values().removeIf(poison -> poison.until <= now);
		}
		if (venoms.targets.size() >= TRACKED && !venoms.targets.containsKey(target.getUUID())) {
			return;
		}
		Poison poison = venoms.targets.computeIfAbsent(target.getUUID(), id -> new Poison());
		poison.stacks = stacksAfter(poison.until > now ? poison.stacks : 0, add);
		poison.until = now + REFRESH_TICKS;
	}

	/** Green spikes burst out of the ground under the target and five stacks leap to everything close. */
	private static void bloom(ServerPlayer player, Venoms venoms, LivingEntity target) {
		ServerLevel level = player.level();
		Vec3 spot = target.position();
		Erupt.spikes(level, spot, 2.2, 10, Displays.concrete(0x6BE03A), Erupt.Options.DEFAULT);
		Sfx.play(level, spot, SoundEvents.SLIME_SQUISH, 1.2f, 0.6f);
		Sfx.sphere(level, spot.add(0, 1, 0), 1.5, ParticleTypes.ITEM_SLIME, 30);
		Damage.deal(target, player, Hit.trueDamage(venoms.lastHit * BLOOM_MULTIPLE).ignoringIFrames());
		for (LivingEntity near : Gear.nearby(level, spot, BLOOM_RADIUS, Gear.enemies(player))) {
			if (near != target) {
				poison(venoms, near, BLOOM_SPREAD);
				Sfx.burst(level, near.position().add(0, 0.8, 0), ParticleTypes.ITEM_SLIME, 8, 0.1);
			}
		}
	}

	private static void tick() {
		for (UUID id : STATE.ids()) {
			ServerPlayer player = Tasks.server().getPlayerList().getPlayer(id);
			Venoms venoms = STATE.peek(id);
			if (player == null || venoms == null) {
				STATE.remove(id);
				continue;
			}
			long now = Tasks.tick();
			Iterator<Map.Entry<UUID, Poison>> it = venoms.targets.entrySet().iterator();
			while (it.hasNext()) {
				Map.Entry<UUID, Poison> entry = it.next();
				Poison poison = entry.getValue();
				LivingEntity target = player.level().getEntity(entry.getKey()) instanceof LivingEntity living ? living : null;
				if (poison.until <= now || target == null || !target.isAlive()) {
					it.remove();
					continue;
				}
				Damage.deal(target, player, Hit.trueDamage(tickDamage(poison.stacks, venoms.lastHit)).ignoringIFrames());
				Sfx.burst(player.level(), target.position().add(0, target.getBbHeight() * 0.6, 0), ParticleTypes.ITEM_SLIME, 2 + poison.stacks / 3, 0.05);
			}
			if (venoms.targets.isEmpty() && venoms.envenomed == 0) {
				STATE.remove(id);
			}
		}
	}
}
