package com.civilcraft.items.ability.chase;

import com.civilcraft.core.Tasks;
import com.civilcraft.items.ability.gather.Worn;
import com.civilcraft.items.ability.signature.Ring;
import com.civilcraft.items.ability.slayer.Casts;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.items.ability.slayer.PlayerState;
import com.civilcraft.stats.Mana;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.DamageEvents;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Beam;
import com.civilcraft.vfx.Displays;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.SceneVfx;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Xf;
import eu.pb4.polymer.virtualentity.api.elements.BlockDisplayElement;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/** Stormwing Dragon armor: spent mana charges Static, a full charge turns the next ability hit into chain lightning, and sneaking in the air glides. */
public final class Stormwing {
	public static final String SET = "stormwing";

	private static final int MAX_STATIC = 10;
	private static final double MANA_PER_STATIC = 50;
	private static final double CHAIN_REACH = 6;
	private static final double REGEN_SHARE = 0.002;
	private static final int PERIOD = 4;
	private static final int SKY = 0xAEE8FF;

	private static final class Charge {
		int stored;
		double spent;
	}

	private static final PlayerState<Charge> CHARGES = PlayerState.of(Charge::new);
	private static final PlayerState<boolean[]> GLIDERS = PlayerState.of(() -> new boolean[1]);
	private static final Ring SPARKS = new Ring(player -> Gear.setForm(player, SET) > 0, MAX_STATIC, new ItemStack(Items.PRISMARINE_CRYSTALS), 0.8, 1.0, 0.3f, 50);
	private static final Worn WINGS = new Worn(player -> Gear.setForm(player, SET) > 0);
	private static boolean chaining;

	private Stormwing() {
	}

	/** Static gained and the mana left over after spending {@code spent} on top of {@code carried}. */
	public static double[] charge(double carried, double spent) {
		double total = carried + spent;
		return new double[] {Math.floor(total / MANA_PER_STATIC), total % MANA_PER_STATIC};
	}

	public static void init() {
		Casts.onSpend((player, cost) -> {
			if (Gear.setForm(player, SET) > 0) {
				Charge charge = CHARGES.get(player);
				double[] result = charge(charge.spent, cost);
				charge.spent = result[1];
				charge.stored = (int) Math.min(MAX_STATIC, charge.stored + result[0]);
				SPARKS.show(player, charge.stored);
			}
		});
		DamageEvents.AFTER_HIT.register((victim, attacker, amount, crit, kind) -> {
			if (chaining || kind != Hit.Kind.ABILITY || !(attacker instanceof ServerPlayer player) || victim == player) {
				return;
			}
			int form = Gear.setForm(player, SET);
			Charge charge = form == 0 ? null : CHARGES.peek(player.getUUID());
			if (charge != null && charge.stored >= MAX_STATIC) {
				charge.stored = 0;
				SPARKS.show(player, 0);
				chain(player, victim, form == 2 ? 8 : 5, form == 2 ? 6_000 : 4_000);
			}
		});
		ServerLifecycleEvents.SERVER_STARTED.register(server -> Tasks.every(PERIOD, Stormwing::glide));
	}

	/** Once a second while worn: keeps the Static sparks, the cast watcher and the glide ticker going; awakened pieces also regenerate mana. */
	public static void passive(ServerPlayer player) {
		Casts.watch(player);
		SPARKS.show(player, CHARGES.get(player).stored);
		GLIDERS.get(player);
		if (Gear.setForm(player, SET) == 2) {
			Mana.restore(player, Mana.max(player) * REGEN_SHARE);
		}
	}

	private static void chain(ServerPlayer player, LivingEntity first, int links, double base) {
		ServerLevel level = player.level();
		List<LivingEntity> struck = new ArrayList<>();
		LivingEntity current = first;
		chaining = true;
		try {
			while (current != null && struck.size() < links) {
				struck.add(current);
				Vec3 at = current.position();
				Beam.sky(level, at, 8, SKY);
				Sfx.play(level, at, SoundEvents.LIGHTNING_BOLT_THUNDER, 0.9f, 1.3f);
				Sfx.burst(level, at.add(0, 1, 0), ParticleTypes.ELECTRIC_SPARK, 16, 0.4);
				Damage.deal(current, player, Hit.ability(base, 1.0).ignoringIFrames().knockback(0));
				LivingEntity next = null;
				for (LivingEntity candidate : Gear.nearby(level, at, CHAIN_REACH, Gear.enemies(player))) {
					if (!struck.contains(candidate) && (next == null || candidate.distanceToSqr(current) < next.distanceToSqr(current))) {
						next = candidate;
					}
				}
				if (next != null) {
					Beam.fire(level, at.add(0, 1, 0), next.position().add(0, 1, 0), new Beam.Options(SKY, 0.1f, 8, true));
				}
				current = next;
			}
		} finally {
			chaining = false;
		}
	}

	/** Sneaking in mid-air slows the fall and unfolds glass wings. */
	private static void glide() {
		for (UUID id : GLIDERS.ids()) {
			ServerPlayer player = Tasks.server().getPlayerList().getPlayer(id);
			if (player == null || Gear.setForm(player, SET) == 0) {
				GLIDERS.remove(id);
				continue;
			}
			boolean gliding = player.isShiftKeyDown() && !player.onGround() && !player.isInWater() && player.getDeltaMovement().y < -0.05;
			if (gliding) {
				player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, PERIOD * 3, 0, false, false));
				player.resetFallDistance();
			}
			WINGS.show(player, gliding, Stormwing::wings);
		}
	}

	private static Scene wings(ServerPlayer player) {
		Scene scene = Scene.on(player).budget(SceneVfx.Kind.COSMETIC, 6);
		BlockDisplayElement[] panels = new BlockDisplayElement[6];
		for (int i = 0; i < panels.length; i++) {
			panels[i] = scene.add(Displays.fullBright(Displays.block(Displays.glass(0x7FD8FF), wing(player, i))));
		}
		scene.every(2, () -> {
			for (int i = 0; i < panels.length; i++) {
				scene.tween(panels[i], wing(player, i), 2);
			}
		});
		return scene.start();
	}

	private static Xf wing(ServerPlayer player, int i) {
		float side = i < 3 ? 1 : -1;
		int segment = i % 3;
		double yaw = Math.toRadians(player.getYRot());
		double right = side * (0.3 + segment * 0.55);
		double back = 0.3;
		Vec3 offset = new Vec3(-Math.cos(yaw) * right + Math.sin(yaw) * back, 1.5 - segment * 0.2, -Math.sin(yaw) * right - Math.cos(yaw) * back);
		return Xf.at(offset).rotY(-player.getYRot()).rotZ(side * (-12 - segment * 8)).scale(0.6f, 0.04f, 1.0f - segment * 0.2f).centered();
	}
}
