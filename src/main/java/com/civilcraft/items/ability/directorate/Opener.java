package com.civilcraft.items.ability.directorate;

import com.civilcraft.core.Tasks;
import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.mobs.Family;
import com.civilcraft.mobs.Mobs;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.DamageEvents;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Fx;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.Sfx;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Letter Opener: it slits the enemy open and reads what it is weakest to: blows, arrows or abilities. For a while your hits of that
 * kind land harder on it. What it finds is read out on the action bar and shown over the enemy as a mark.
 */
public final class Opener {
	public static final String DAGGER = "letter_opener";

	static final double REACH = 20;
	static final int TICKS = 200;
	static final double MORE = 75;
	static final double POINT = 1.5;
	private static final int WIND = 10;

	/** The three things an enemy can be weak to, with the words, colour and mark the opener reads them out in. */
	public enum Weak {
		MELEE(Hit.Kind.MELEE, "blows", Dais.RED, "claw_marks"),
		RANGED(Hit.Kind.RANGED, "arrows", Dais.GREEN, "bolt_a"),
		ABILITY(Hit.Kind.ABILITY, "abilities", Dais.INK, "star4");

		private final Hit.Kind kind;
		private final String word;
		private final int colour;
		private final String mark;

		Weak(Hit.Kind kind, String word, int colour, String mark) {
			this.kind = kind;
			this.word = word;
			this.colour = colour;
			this.mark = mark;
		}

		public Hit.Kind kind() {
			return kind;
		}
	}

	private record Found(UUID owner, Weak weak, long until, List<Scene> scenes) {
	}

	private static final Map<UUID, Found> FOUND = new HashMap<>();
	private static boolean ready;

	private Opener() {
	}

	/** What a family of creature is weakest to. */
	public static Weak weakness(Family family) {
		return switch (family) {
			case ZOMBIE, PIGLIN, BEAST, ILLAGER, WARDEN -> Weak.MELEE;
			case SPIDER, ARTHROPOD, AQUATIC, UNDEAD -> Weak.RANGED;
			case SKELETON, SLIME, ENDERMAN, NETHER, OTHER -> Weak.ABILITY;
		};
	}

	public static void init() {
		if (ready) {
			return;
		}
		ready = true;
		DamageEvents.BEFORE_HIT.register(strike -> {
			ServerPlayer player = strike.player();
			Found found = FOUND.get(strike.victim().getUUID());
			if (player != null && found != null && found.owner().equals(player.getUUID()) && found.until() > Tasks.tick() && strike.kind() == found.weak().kind()) {
				strike.addPercent(MORE);
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> FOUND.clear());
	}

	public static boolean read(AbilityUse use) {
		ServerPlayer player = use.player();
		ServerLevel level = player.level();
		LivingEntity enemy = Gear.aimedEnemy(player, REACH);
		if (enemy == null) {
			Dais.tell(player, "&cNothing in sight to open");
			return false;
		}
		Weak weak = weakness(Mobs.profile(enemy).family());
		Vec3 pos = enemy.position();

		// Wind-up: a pale line climbs the enemy from its feet to its head, one ring at a time.
		Sfx.play(level, pos, SoundEvents.AMETHYST_BLOCK_CHIME, 1.2f, 0.6f);
		for (int i = 0; i < 5; i++) {
			int k = i;
			Tasks.later(i * 2, () -> {
				if (!enemy.isRemoved()) {
					Fx.ring(level, enemy.position().add(0, 0.2 + k * enemy.getBbHeight() * 0.22, 0), 0.8 + 0.1 * k, Dais.PAPER, 8, "ring_clean");
				}
			});
		}

		// Strike: three thin cuts open it up and the point goes in.
		Tasks.later(WIND, () -> {
			if (!enemy.isAlive() || player.isRemoved()) {
				return;
			}
			Vec3 chest = Dais.chest(enemy);
			float yaw = player.getYRot();
			Fx.slash(level, chest, yaw, 20, 2.2, Dais.PAPER, 8, "slash_thin");
			Fx.slash(level, chest, yaw, -35, 2.2, Dais.PAPER, 8, "slash_thin");
			Fx.slash(level, chest, yaw, 80, 1.8, weak.colour, 8, "slash_thin");
			Fx.bolt(level, Dais.chest(player), chest, Dais.PAPER, 6);
			Sfx.play(level, chest, SoundEvents.ANVIL.placeSound().orElseThrow().value(), 0.6f, 2.0f);
			Damage.deal(enemy, player, Hit.trueDamage(Damage.meleeBase(player) * POINT).ignoringIFrames());
			if (!enemy.isAlive()) {
				return;
			}
			// Aftermath: what it found is pinned to the enemy for as long as it holds.
			Found old = FOUND.remove(enemy.getUUID());
			if (old != null) {
				old.scenes().forEach(Scene::stop);
			}
			List<Scene> scenes = List.of(
				Fx.aura(enemy, weak.colour, TICKS, weak.mark),
				Dais.flatOn(enemy, "circle_runes", weak.colour, 0.5f, 2.4f, 8, TICKS, 3));
			Found found = new Found(player.getUUID(), weak, Tasks.tick() + TICKS, scenes);
			FOUND.put(enemy.getUUID(), found);
			Fx.pillar(level, enemy.position(), 5, 0.5, weak.colour, 14);
			Fx.burst(level, chest, 1.2, weak.colour, 8, 16, "star4");
			Dais.tell(player, "&7Weak to &f" + weak.word);
			Tasks.later(TICKS + 1, () -> {
				if (FOUND.remove(enemy.getUUID(), found)) {
					scenes.forEach(Scene::stop);
				}
			});
		});
		return true;
	}
}
