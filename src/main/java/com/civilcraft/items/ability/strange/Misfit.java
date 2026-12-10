package com.civilcraft.items.ability.strange;

import com.civilcraft.core.Ids;
import com.civilcraft.core.Tasks;
import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Displays;
import com.civilcraft.vfx.Fx;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.SceneVfx;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Xf;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

/**
 * Misfit Horn: a ram's horn that came out the wrong size and makes everything near it the same. Enemies close by are set to the
 * wrong size, every second one huge and the others tiny. When the sizes snap back each one takes a hit for how far it had to go.
 * The size is a transient modifier on the scale attribute, so it is never saved with the mob, and it is taken off on a timer
 * that checks the mob is still there.
 */
public final class Misfit {
	public static final String HORN = "misfit_horn";

	static final double RADIUS = 9;
	static final int DURATION = 120;
	static final double BIG = 1.7;
	static final double SMALL = 0.5;
	static final int CLUMSY = 40;
	static final double SNAP_BIG = 1.3;
	static final double SNAP_SMALL = 0.8;
	private static final int WIND = 8;
	private static final Identifier SIZE_ID = Ids.of("misfit_horn");
	private static final Map<UUID, Long> UNTIL = new HashMap<>();
	private static boolean ready;

	private Misfit() {
	}

	public static void init() {
		if (!ready) {
			ready = true;
			ServerLifecycleEvents.SERVER_STOPPED.register(server -> UNTIL.clear());
		}
	}

	/** The scale an enemy is set to: the second, fourth and so on are huge and the rest are small. */
	public static double sizeFor(int index) {
		return index % 2 == 1 ? BIG : SMALL;
	}

	public static boolean blow(AbilityUse use) {
		ServerPlayer player = use.player();
		ServerLevel level = player.level();
		Vec3 origin = player.position();
		List<LivingEntity> crowd = Gear.nearby(level, origin, RADIUS, Gear.enemies(player)).stream()
			.sorted(Comparator.comparingDouble(e -> e.distanceToSqr(origin))).toList();
		if (crowd.isEmpty()) {
			Strange.tell(player, "Nothing near enough");
			return false;
		}
		double base = Damage.meleeBase(player);

		// Wind-up: the horn sounds, a ring of the wrong size spreads and every enemy in it is looked at.
		Fx.circle(level, origin, 3.2, Strange.VIOLET, WIND + 14);
		Fx.ring(level, origin, RADIUS, Strange.VIOLET, 16, "echo_ring");
		Sfx.play(level, origin, SoundEvents.NOTE_BLOCK_DIDGERIDOO.value(), 1.6f, 0.5f);
		Sfx.play(level, origin, SoundEvents.AMETHYST_BLOCK_RESONATE, 1.2f, 0.6f);

		// Strike: each enemy is set to the wrong size, and the arrows over it say which way.
		Tasks.later(WIND, () -> {
			long until = Tasks.tick() + DURATION;
			for (int i = 0; i < crowd.size(); i++) {
				LivingEntity enemy = crowd.get(i);
				boolean big = i % 2 == 1;
				if (!enemy.isAlive() || Gear.resistsControl(enemy)) {
					continue;
				}
				AttributeInstance scale = enemy.getAttribute(Attributes.SCALE);
				if (scale == null) {
					continue;
				}
				scale.addOrUpdateTransientModifier(new AttributeModifier(SIZE_ID, sizeFor(i) - 1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
				UNTIL.put(enemy.getUUID(), until);
				if (big) {
					Gear.slow(enemy, CLUMSY, DURATION);
				} else {
					enemy.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, DURATION, 1, false, false));
				}
				mark(enemy, big);
				Fx.burst(level, Strange.chest(enemy), 1.0, big ? Strange.VIOLET : Strange.AMBER, 5, 14, "size_arrows");
			}
			Fx.impact(level, origin, 1.0, Strange.VIOLET);
			Sfx.play(level, origin, SoundEvents.NOTE_BLOCK_BASEDRUM.value(), 1.2f, 0.5f);
		});

		// Follow-through: the horn keeps sounding every second while they stay the wrong size.
		Tasks.Handle hum = Tasks.every(20, () -> {
			Fx.ring(level, origin, RADIUS * 0.6, Strange.VIOLET, 14, "echo_ring");
			for (LivingEntity enemy : crowd) {
				if (enemy.isAlive()) {
					Fx.burst(level, Strange.chest(enemy), 0.7, Strange.AMBER, 2, 12, "size_arrows");
				}
			}
		});
		Tasks.later(WIND + DURATION, hum::cancel);

		// Aftermath: every size snaps back at once and the way back is paid for.
		Tasks.later(WIND + DURATION, () -> {
			Fx.ring(level, origin, RADIUS, Strange.AMBER, 12, "ring_double");
			for (int i = 0; i < crowd.size(); i++) {
				LivingEntity enemy = crowd.get(i);
				boolean big = i % 2 == 1;
				restore(enemy);
				if (enemy.isAlive() && Strange.live(player) && !Gear.resistsControl(enemy)) {
					Damage.deal(enemy, player, Hit.ability(base * (big ? SNAP_BIG : SNAP_SMALL), 0).ignoringIFrames());
					Fx.impact(level, enemy.position(), big ? 0.9 : 0.5, big ? Strange.VIOLET : Strange.AMBER);
				}
			}
			Sfx.play(level, origin, SoundEvents.NOTE_BLOCK_SNARE.value(), 1.3f, 0.6f);
		});
		return true;
	}

	/** Takes the horn's size off an enemy unless a later blast has set it again. Safe on a mob that is dead or gone. */
	private static void restore(LivingEntity enemy) {
		Long until = UNTIL.get(enemy.getUUID());
		if (until != null && until > Tasks.tick() + 1) {
			return;
		}
		UNTIL.remove(enemy.getUUID());
		AttributeInstance scale = enemy.getAttribute(Attributes.SCALE);
		if (scale != null) {
			scale.removeModifier(SIZE_ID);
		}
	}

	/** Arrows hang over the enemy for as long as it is the wrong size. */
	private static void mark(LivingEntity enemy, boolean big) {
		float top = enemy.getBbHeight() + 0.5f;
		int colour = big ? Strange.VIOLET : Strange.AMBER;
		Scene scene = Scene.on(enemy).budget(SceneVfx.Kind.COSMETIC, 1);
		var arrows = scene.add(Displays.billboard(Displays.fullBright(Displays.item(Fx.stack("size_arrows", colour), Xf.at(0, top, 0).scale(0.7f))),
			Display.BillboardConstraints.CENTER));
		scene.every(4, () -> {
			float pulse = (float) (0.65 + 0.15 * Math.sin(scene.age() / 2.0));
			scene.tween(arrows, Xf.at(0, top, 0).scale(big ? pulse * 1.2f : pulse * 0.8f), 4);
		});
		scene.lifetime(DURATION).start();
	}
}
