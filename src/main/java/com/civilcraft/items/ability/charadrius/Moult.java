package com.civilcraft.items.ability.charadrius;

import com.civilcraft.core.Tasks;
import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.ability.BowShots;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.stats.Vitals;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Displays;
import com.civilcraft.vfx.Fx;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.SceneVfx;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Xf;
import eu.pb4.polymer.virtualentity.api.elements.ItemDisplayElement;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Moult Bow: a fully drawn arrow that hits sheds feathers over the target. They fall and stay where they land as a field.
 * Enemies in it are slowed and cut, friends in it mend.
 */
public final class Moult {
	public static final String BOW = "moult_bow";

	static final double RADIUS = 4.5;
	static final int FIELD_TICKS = 180;
	static final int PULSE = 10;
	static final int SLOW = 35;
	static final double CUT = 0.3;
	static final double MEND = 0.02;
	private static final int FEATHERS = 14;
	private static final int FALL = 16;

	private Moult() {
	}

	public static void init() {
		BowShots.init();
	}

	/** Weapon hits dealt to each enemy standing in the field, every half second. */
	public static double cutPerPulse() {
		return CUT;
	}

	public static boolean moult(AbilityUse use) {
		ServerPlayer player = use.player();
		LivingEntity target = use.context().target();
		if (target == null || !BowShots.lastShotWasFull(player)) {
			return false;
		}
		ServerLevel level = player.level();
		Vec3 pos = target.position();
		double base = Damage.meleeBase(player) * CUT;

		// Wind-up: the arrow bursts the target's plumage.
		Fx.burst(level, Rite.chest(target), 1.2, Rite.WHITE, 10, 12, "fleck");
		Sfx.play(level, pos, SoundEvents.PHANTOM_FLAP, 1.2f, 1.4f);

		// Strike: the feathers come down over the whole circle.
		Tasks.later(6, () -> {
			rain(level, pos);
			Sfx.play(level, pos, SoundEvents.WOOL.placeSound().orElseThrow().value(), 1.4f, 0.8f);
		});

		// Aftermath: the field lies there and works until its feathers go dim.
		Tasks.Handle pulse = Tasks.every(PULSE, () -> {
			for (LivingEntity enemy : Gear.nearby(level, pos, RADIUS, Gear.enemies(player))) {
				Gear.slow(enemy, SLOW, PULSE + 15);
				Damage.deal(enemy, player, Hit.ability(base, 0).ignoringIFrames());
			}
			for (ServerPlayer friend : level.players()) {
				if (friend.isAlive() && Gear.friendly(player, friend) && friend.distanceToSqr(pos) <= RADIUS * RADIUS) {
					Damage.heal(friend, Vitals.maxHp(friend) * MEND);
				}
			}
		});
		Tasks.Handle drift = Tasks.every(40, () -> Fx.burst(level, pos.add(0, 1.8, 0), RADIUS * 0.6, Rite.WHITE, 6, 20, "fleck"));
		Tasks.later(6 + FIELD_TICKS, () -> {
			pulse.cancel();
			drift.cancel();
		});
		return true;
	}

	/** Feathers fall from above and lie flat on the ground inside a dotted ring until the field ends. */
	private static void rain(ServerLevel level, Vec3 pos) {
		Scene scene = Scene.at(level, pos).budget(SceneVfx.Kind.COSMETIC, FEATHERS + 1);
		RandomSource random = level.getRandom();
		float diameter = (float) (RADIUS * 2);
		ItemDisplayElement ring = scene.add(Displays.fullBright(Displays.item(Fx.stack("ring_dotted", Rite.GOLD), Xf.at(0, 0.05, 0).rotX(90).scale(diameter * 0.2f))));
		scene.at(1, () -> scene.tween(ring, Xf.at(0, 0.05, 0).rotX(90).scale(diameter), 10));
		ItemDisplayElement[] feathers = new ItemDisplayElement[FEATHERS];
		int[] tints = new int[FEATHERS];
		Xf[] lying = new Xf[FEATHERS];
		for (int i = 0; i < FEATHERS; i++) {
			double angle = i * Math.PI * (3 - Math.sqrt(5));
			double r = RADIUS * 0.92 * Math.sqrt((i + 0.5) / FEATHERS);
			double x = Math.cos(angle) * r;
			double z = Math.sin(angle) * r;
			float turn = random.nextFloat() * 360;
			tints[i] = i % 3 == 0 ? Rite.GOLD : Rite.WHITE;
			lying[i] = Xf.at(x, 0.08 + 0.004 * i, z).rotY(turn).rotX(90).scale(0.85f);
			feathers[i] = scene.add(Displays.fullBright(Displays.item(Fx.stack("fleck", tints[i]), Xf.at(x, 6 + random.nextFloat() * 2, z).rotY(turn).rotX(65).scale(0.9f))));
			int k = i;
			scene.at(1 + i, () -> scene.tween(feathers[k], lying[k], FALL + random.nextInt(8)));
		}
		scene.at(FIELD_TICKS - 20, () -> {
			scene.tween(ring, Xf.at(0, 0.05, 0).rotX(90).scale(diameter * 1.1f), 18);
			for (int i = 0; i < FEATHERS; i++) {
				feathers[i].setItem(Fx.stack("fleck", Rite.dim(tints[i], 0.5)));
			}
		});
		scene.lifetime(FIELD_TICKS).start();
	}
}
