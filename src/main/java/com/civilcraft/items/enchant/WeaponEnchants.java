package com.civilcraft.items.enchant;

import com.civilcraft.core.Ids;
import com.civilcraft.core.Tasks;
import com.civilcraft.core.text.Txt;
import com.civilcraft.items.ability.slayer.PlayerState;
import com.civilcraft.mobs.Mobs;
import com.civilcraft.stats.Vitals;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.DamageEvents;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.stats.damage.Strike;
import com.civilcraft.vfx.Beam;
import com.civilcraft.vfx.Billboard;
import com.civilcraft.vfx.DamageNumbers;
import com.civilcraft.vfx.Erupt;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Slash;
import com.civilcraft.vfx.Tether;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** The melee enchants: Ember Edge, Frostbite, Thunderclap, Executioner, Giant's Bane, Leeching and Crescent. */
final class WeaponEnchants {
	/** Frostbite and Thunderclap count hits per player: {frost, thunder}. */
	private static final PlayerState<int[]> HITS = PlayerState.of(() -> new int[2]);
	/** Leeching's one-second window: {window start tick, HP healed in it}. */
	private static final PlayerState<double[]> LEECH = PlayerState.of(() -> new double[2]);
	private static final PlayerState<Tether[]> THREAD = PlayerState.of(() -> new Tether[1], threads -> {
		if (threads[0] != null) {
			threads[0].stop();
		}
	});
	/** The last tick a player's Crescent fired, so a sweep that lands several hits cuts one arc. */
	private static final PlayerState<long[]> CRESCENT = PlayerState.of(() -> new long[1]);

	private record Burn(ServerPlayer owner, LivingEntity target, double damage, long until) {
	}

	private static final Map<UUID, Burn> BURNS = new HashMap<>();
	/** Victims whose last hit carried the Executioner bonus, with the tick, so a kill can show its number. */
	private static final Map<UUID, Long> EXECUTED = new HashMap<>();
	private static final Map<UUID, Long> CHILLED_UNTIL = new HashMap<>();
	private static final Identifier CHILL = Ids.of("frostbite");

	private WeaponEnchants() {
	}

	static void init() {
		DamageEvents.BEFORE_HIT.register(WeaponEnchants::strike);
		DamageEvents.AFTER_HIT.register(WeaponEnchants::hit);
		DamageEvents.MOB_KILLED.register((killer, mob, profile, shares) -> executed(mob));
		ServerLifecycleEvents.SERVER_STARTED.register(server -> Tasks.every(5, WeaponEnchants::burnTick));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			BURNS.clear();
			EXECUTED.clear();
			CHILLED_UNTIL.clear();
		});
	}

	private static void strike(Strike strike) {
		ServerPlayer player = strike.player();
		if (player == null || strike.kind() != Hit.Kind.MELEE && strike.kind() != Hit.Kind.RANGED) {
			return;
		}
		ItemStack weapon = player.getMainHandItem();
		LivingEntity victim = strike.victim();
		int executioner = StackEnchants.level(weapon, "executioner");
		if (executioner > 0 && Vitals.hp(victim) < 0.3 * Vitals.maxHp(victim)) {
			strike.addPercent(Enchants.get("executioner").value(executioner));
			if (EXECUTED.size() > 64) {
				EXECUTED.values().removeIf(tick -> Tasks.tick() - tick > 100);
			}
			EXECUTED.put(victim.getUUID(), Tasks.tick());
		}
		int giants = StackEnchants.level(weapon, "giants_bane");
		if (giants > 0 && Vitals.maxHp(victim) > Vitals.maxHp(player)) {
			strike.addPercent(Enchants.get("giants_bane").value(giants));
		}
	}

	private static void executed(LivingEntity mob) {
		Long tick = EXECUTED.remove(mob.getUUID());
		if (tick != null && Tasks.tick() - tick <= 5 && mob.level() instanceof ServerLevel level) {
			Billboard board = Billboard.create(level, mob.position().add(0, mob.getBbHeight() + 0.4, 0), 0, List.of(Txt.of("&c&lEXECUTED")));
			Tasks.later(30, board::stop);
		}
	}

	private static void hit(LivingEntity victim, Entity attacker, double amount, boolean crit, Hit.Kind kind) {
		if (!(attacker instanceof ServerPlayer player) || victim instanceof Player || !(victim.level() instanceof ServerLevel level)) {
			return;
		}
		ItemStack weapon = player.getMainHandItem();
		if (kind == Hit.Kind.MELEE) {
			ember(player, victim, weapon, amount);
			frostbite(player, victim, level, weapon, amount);
			leeching(player, victim, weapon, amount);
			crescent(player, victim, level, weapon, amount);
		}
		if (kind == Hit.Kind.MELEE || kind == Hit.Kind.RANGED) {
			thunderclap(player, victim, level, weapon, amount);
		}
	}

	private static void ember(ServerPlayer player, LivingEntity victim, ItemStack weapon, double amount) {
		int level = StackEnchants.level(weapon, "ember_edge");
		if (level > 0) {
			ignite(player, victim, amount * Enchants.get("ember_edge").value(level) / 100, 3);
		}
	}

	/** Burns {@code victim} for {@code seconds}; a victim already burning keeps one fire, the stronger of the two. */
	static void ignite(ServerPlayer owner, LivingEntity victim, double damagePerSecond, int seconds) {
		Burn current = BURNS.get(victim.getUUID());
		double strongest = current == null ? damagePerSecond : Math.max(current.damage(), damagePerSecond);
		BURNS.put(victim.getUUID(), new Burn(owner, victim, strongest, Tasks.tick() + seconds * 20L));
	}

	/** Every 5 ticks: flames on each burning target and, once a second, the burn's damage. */
	private static void burnTick() {
		if (BURNS.isEmpty()) {
			return;
		}
		boolean damageNow = Tasks.tick() % 20 < 5;
		for (Iterator<Burn> it = BURNS.values().iterator(); it.hasNext(); ) {
			Burn burn = it.next();
			LivingEntity target = burn.target();
			if (!target.isAlive() || Tasks.tick() > burn.until() || !(target.level() instanceof ServerLevel level)) {
				it.remove();
				continue;
			}
			Vec3 at = target.position().add(0, target.getBbHeight() / 2, 0);
			level.sendParticles(ParticleTypes.FLAME, at.x, at.y, at.z, 5, 0.25, target.getBbHeight() / 3, 0.25, 0.01);
			if (damageNow) {
				Damage.deal(target, burn.owner(), Hit.trueDamage(burn.damage()).ignoringIFrames().style(DamageNumbers.Style.FIRE));
			}
		}
	}

	private static void frostbite(ServerPlayer player, LivingEntity victim, ServerLevel level, ItemStack weapon, double amount) {
		int lvl = StackEnchants.level(weapon, "frostbite");
		if (lvl == 0) {
			return;
		}
		Enchant enchant = Enchants.get("frostbite");
		chill(victim, enchant.value(lvl));
		int[] hits = HITS.get(player);
		if (++hits[0] % 6 == 0) {
			Vec3 at = victim.position();
			Erupt.spikes(level, at, 1.8, 6, Blocks.PACKED_ICE.defaultBlockState(), Erupt.Options.DEFAULT);
			Sfx.play(level, at, SoundEvents.GLASS.breakSound().orElseThrow().value(), 0.8f, 0.8f);
			Damage.area(level, at, 2, player, Hit.trueDamage(amount * enchant.extra(lvl) / 100).ignoringIFrames().style(DamageNumbers.Style.FROST),
				e -> !(e instanceof Player));
		}
	}

	/** Slows a mob by {@code percent} for 3 seconds, half as much for a boss. The modifier is transient so a saved mob never keeps it. */
	private static void chill(LivingEntity victim, double percent) {
		AttributeInstance speed = victim.getAttribute(Attributes.MOVEMENT_SPEED);
		if (speed == null) {
			return;
		}
		double slow = Targets.boss(victim) ? percent / 2 : percent;
		speed.addOrUpdateTransientModifier(new AttributeModifier(CHILL, -slow / 100, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
		long until = Tasks.tick() + 60;
		CHILLED_UNTIL.put(victim.getUUID(), until);
		Tasks.later(60, () -> {
			Long latest = CHILLED_UNTIL.get(victim.getUUID());
			if (latest != null && latest <= Tasks.tick()) {
				CHILLED_UNTIL.remove(victim.getUUID());
				speed.removeModifier(CHILL);
			}
		});
		if (victim.level() instanceof ServerLevel level) {
			level.sendParticles(ParticleTypes.SNOWFLAKE, victim.getX(), victim.getY() + 0.8, victim.getZ(), 6, 0.3, 0.4, 0.3, 0.02);
		}
	}

	private static void thunderclap(ServerPlayer player, LivingEntity victim, ServerLevel level, ItemStack weapon, double amount) {
		int lvl = StackEnchants.level(weapon, "thunderclap");
		if (lvl == 0 || ++HITS.get(player)[1] % 10 != 0) {
			return;
		}
		double bolt = amount * Enchants.get("thunderclap").value(lvl) / 100;
		Vec3 at = victim.position();
		Beam.sky(level, at, 8, 0xFFF04A);
		Sfx.play(level, at, SoundEvents.LIGHTNING_BOLT_THUNDER, 0.7f, 1.4f);
		Hit lightning = Hit.trueDamage(bolt).ignoringIFrames().style(DamageNumbers.Style.LIGHTNING);
		Damage.deal(victim, player, lightning);
		Damage.area(level, at, 3, player, lightning.amount(bolt / 2), e -> e != victim && Targets.enemy(e));
	}

	private static void leeching(ServerPlayer player, LivingEntity victim, ItemStack weapon, double amount) {
		int lvl = StackEnchants.level(weapon, "leeching");
		if (lvl == 0) {
			return;
		}
		double[] window = LEECH.get(player);
		if (Tasks.tick() - window[0] >= 20) {
			window[0] = Tasks.tick();
			window[1] = 0;
		}
		double heal = Math.min(amount * Enchants.get("leeching").value(lvl) / 100, 0.02 * Vitals.maxHp(player) - window[1]);
		if (heal <= 0) {
			return;
		}
		window[1] += heal;
		Damage.heal(player, heal);
		Tether[] thread = THREAD.get(player);
		if (thread[0] == null) {
			Tether made = Tether.link(player, victim, Tether.Options.cord(0xB01020));
			thread[0] = made;
			Tasks.later(8, () -> {
				made.stop();
				if (thread[0] == made) {
					thread[0] = null;
				}
			});
		}
	}

	private static void crescent(ServerPlayer player, LivingEntity victim, ServerLevel level, ItemStack weapon, double amount) {
		int lvl = StackEnchants.level(weapon, "crescent");
		long[] last = CRESCENT.get(player);
		if (lvl == 0 || last[0] == Tasks.tick()) {
			return;
		}
		last[0] = Tasks.tick();
		Slash.arc(level, player.getEyePosition(), player.getYRot(), player.getXRot(), 3, 120, weapon, new Slash.Options(4, 0xE8F4FF, false));
		Vec3 look = player.getLookAngle().multiply(1, 0, 1).normalize();
		Damage.area(level, player.position(), 3, player, Hit.trueDamage(amount * Enchants.get("crescent").value(lvl) / 100).ignoringIFrames(), e -> {
			Vec3 to = e.position().subtract(player.position()).multiply(1, 0, 1);
			return e != victim && Targets.enemy(e) && to.lengthSqr() > 0 && look.dot(to.normalize()) >= 0.5;
		});
	}
}
