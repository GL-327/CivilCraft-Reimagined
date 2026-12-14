package com.civilcraft.items.ability.catalogue2;

import com.civilcraft.core.Tasks;
import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.ability.catalogue.Cat;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.DamageEvents;
import com.civilcraft.vfx.Displays;
import com.civilcraft.vfx.Fx;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.SceneVfx;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Telegraph;
import com.civilcraft.vfx.Xf;
import eu.pb4.polymer.virtualentity.api.elements.ItemDisplayElement;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Last Harvest: the last day before the first frost, cut and left standing. What dies in the field sets off the stalks round it. */
public final class LastHarvest {
	public static final String ID = "n_51_lh";

	static final double REACH = 18;
	static final double RADIUS = 7;
	static final int WINDUP = 8;
	static final int LASTS = 120;
	static final int MOST_BURSTS = 12;
	static final double SWEEP_HITS = 1.5;
	static final double BURST_HITS = 2.5;
	static final double BURST_RADIUS = 3.5;
	static final int RIPE = 15;
	private static final int WHEAT = 0xFFC93C;
	private static final int STRAW = 0xF2DC8A;
	private static final int FROST = 0xDDF4FF;
	private static final int SHEAVES = 10;

	private static final class Field {
		final ServerPlayer owner;
		final ServerLevel level;
		final Vec3 centre;
		final long until;
		final double base;
		int bursts;

		Field(ServerPlayer owner, Vec3 centre, long until) {
			this.owner = owner;
			this.level = owner.level();
			this.centre = centre;
			this.until = until;
			this.base = Damage.meleeBase(owner);
		}
	}

	private static final List<Field> FIELDS = new ArrayList<>();
	private static boolean ready;

	private LastHarvest() {
	}

	public static void init() {
		if (ready) {
			return;
		}
		ready = true;
		Cat.init();
		DamageEvents.MOB_KILLED.register((killer, mob, profile, shares) -> {
			FIELDS.removeIf(field -> Tasks.tick() >= field.until);
			for (Field field : FIELDS) {
				if (field.level == mob.level() && field.bursts < MOST_BURSTS && mob.position().distanceTo(field.centre) <= RADIUS + 1) {
					field.bursts++;
					Vec3 at = mob.position();
					// The pop waits a beat so a chain reads as one stalk setting off the next.
					Tasks.later(3, () -> pop(field, at));
				}
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> FIELDS.clear());
	}

	public static boolean ripen(AbilityUse use) {
		ServerPlayer player = use.player();
		ServerLevel level = use.level();
		Vec3 at = Cat.aim(player, REACH);
		// Wind-up: the grass in the circle turns gold from the edge in.
		Telegraph.circle(level, at, RADIUS, WINDUP, WHEAT);
		Fx.ring(level, at, RADIUS, WHEAT, WINDUP + 4, "ring_dotted");
		Gear.slash(player, WHEAT, 4.5, 200);
		Sfx.play(level, at, SoundEvents.CROP_BREAK.value(), 1.4f, 0.6f);
		Cat.later(player, WINDUP, () -> start(player, level, at));
		return true;
	}

	private static void start(ServerPlayer player, ServerLevel level, Vec3 at) {
		// Strike: one sweep over the whole field marks every enemy in it as ripe.
		Field field = new Field(player, at, Tasks.tick() + LASTS);
		FIELDS.add(field);
		for (LivingEntity enemy : Cat.foes(player, at, RADIUS)) {
			Damage.deal(enemy, player, Shelf.hit(player, SWEEP_HITS).knockback(0));
			Cat.mark(enemy, RIPE, LASTS);
			Fx.burst(level, Shelf.chest(enemy), 1.2, STRAW, 6, 12, "chaff");
		}
		Fx.circle(level, at, RADIUS, WHEAT, LASTS);
		Fx.impact(level, at, 1.3, WHEAT);
		Sfx.play(level, at, SoundEvents.COMPOSTER_READY, 1.2f, 0.7f);
		stalks(level, at);
		// Follow-through: the field ripens on a pulse for as long as it stands.
		for (int t = 20; t < LASTS; t += 20) {
			Cat.later(player, t, () -> {
				Fx.ring(level, at, RADIUS * 0.6, STRAW, 14, "ring_clean");
				Fx.burst(level, at.add(0, 0.6, 0), RADIUS * 0.8, WHEAT, 6, 18, "chaff");
			});
		}
		// Aftermath: the first frost. What is still standing in the field goes slow.
		Cat.later(player, LASTS, () -> {
			Fx.circle(level, at, RADIUS, FROST, 30);
			Fx.burst(level, at.add(0, 0.8, 0), RADIUS * 0.9, FROST, 14, 20, "snowflake");
			Sfx.play(level, at, SoundEvents.GLASS.breakSound().orElseThrow().value(), 1.0f, 0.6f);
			for (LivingEntity enemy : Cat.foes(player, at, RADIUS)) {
				Gear.slow(enemy, 40, 60);
			}
		});
	}

	/** A ripe stalk goes off where something died in the field: a burst of grain that hurts what stands near it. */
	private static void pop(Field field, Vec3 at) {
		if (!Cat.on(field.owner)) {
			return;
		}
		Fx.impact(field.level, at, 0.9, WHEAT);
		Fx.burst(field.level, at.add(0, 0.6, 0), BURST_RADIUS, STRAW, 12, 16, "chaff");
		Fx.ring(field.level, at, BURST_RADIUS + 0.5, WHEAT, 12, "ring_dotted");
		Sfx.play(field.level, at, SoundEvents.CROP_BREAK.value(), 1.3f, 1.1f);
		Damage.area(field.level, at, BURST_RADIUS, field.owner, com.civilcraft.stats.damage.Hit.melee(field.base * BURST_HITS).knockback(0.2), Gear.enemies(field.owner));
	}

	/** Sheaves stand in a ring round the field and sway while it lasts. */
	private static void stalks(ServerLevel level, Vec3 at) {
		Scene scene = Scene.at(level, at).budget(SceneVfx.Kind.COSMETIC, SHEAVES);
		ItemDisplayElement[] ears = new ItemDisplayElement[SHEAVES];
		for (int i = 0; i < SHEAVES; i++) {
			double angle = i * Math.PI * 2 / SHEAVES;
			ears[i] = scene.add(Displays.billboard(Displays.fullBright(Displays.item(Fx.stack("chaff", i % 2 == 0 ? WHEAT : STRAW),
				Xf.at(Math.cos(angle) * RADIUS * 0.85, 0.9, Math.sin(angle) * RADIUS * 0.85).scale(1.8f))), Display.BillboardConstraints.VERTICAL));
		}
		scene.every(4, () -> {
			for (int i = 0; i < SHEAVES; i++) {
				double angle = i * Math.PI * 2 / SHEAVES;
				double sway = Math.sin(scene.age() / 5.0 + i) * 0.25;
				scene.tween(ears[i], Xf.at(Math.cos(angle) * RADIUS * 0.85 + sway, 0.9, Math.sin(angle) * RADIUS * 0.85).scale(1.8f).rotZ((float) (sway * 20)), 4);
			}
		});
		scene.lifetime(LASTS).start();
	}
}
