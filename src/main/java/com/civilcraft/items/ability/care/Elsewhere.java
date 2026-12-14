package com.civilcraft.items.ability.care;

import com.civilcraft.core.Tasks;
import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.items.ability.slayer.PlayerState;
import com.civilcraft.stats.Vitals;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Fx;
import com.civilcraft.vfx.Sfx;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Elsewhere Globe: it is thrown to the ground and a dome opens with weather from somewhere else under it. Each throw is the
 * next weather in turn: snow slows what is under it, a sun shower mends friends and soaks enemies and a star fall drops stars.
 */
public final class Elsewhere {
	public static final String GLOBE = "elsewhere_globe";

	static final double RADIUS = 7;
	static final int TICKS = 200;
	static final int PULSE = 10;
	private static final int WIND = 12;

	private enum Weather {
		SNOW("Snow", 0xDDF3FF, "snowflake"),
		SHOWER("Sun shower", 0xFFE3A0, "spark"),
		STARS("Star fall", 0xFFB6CF, "star4");

		private final String label;
		private final int colour;
		private final String sprite;

		Weather(String label, int colour, String sprite) {
			this.label = label;
			this.colour = colour;
			this.sprite = sprite;
		}
	}

	private static final PlayerState<int[]> TURN = PlayerState.of(() -> new int[1]);

	private Elsewhere() {
	}

	public static boolean open(AbilityUse use) {
		ServerPlayer player = use.player();
		ServerLevel level = player.level();
		HitResult hit = player.pick(24, 0f, false);
		Vec3 centre = hit.getType() == HitResult.Type.MISS ? player.position().add(player.getLookAngle().multiply(1, 0, 1).normalize().scale(8)) : hit.getLocation();
		int[] turn = TURN.get(player);
		Weather weather = Weather.values()[turn[0] % Weather.values().length];
		turn[0]++;
		double base = Damage.meleeBase(player);
		Care.tell(player, weather.label);

		// Wind-up: the globe lifts, glows and shakes loose a little of its weather.
		Vec3 eye = player.getEyePosition().add(player.getLookAngle().scale(1.2));
		Fx.orb(level, eye, 0.7, weather.colour, WIND + 6);
		Fx.burst(level, eye, 0.9, weather.colour, 8, 18, weather.sprite);
		Sfx.risingChime(level, player.position(), 3, 3, 1.0f);

		// Strike: it goes to the ground in a beam and the dome opens.
		Tasks.later(WIND, () -> {
			Fx.beam(level, eye, centre.add(0, 0.2, 0), weather.colour, 8);
			Fx.comet(level, centre, 8, weather.colour, 10);
			Tasks.later(10, () -> {
				Fx.dome(level, centre, RADIUS, weather.colour, TICKS);
				Fx.circle(level, centre, RADIUS * 0.7, weather.colour, TICKS);
				Sfx.play(level, centre, SoundEvents.AMETHYST_CLUSTER.breakSound().orElseThrow().value(), 1.4f, 0.7f);
			});
		});

		// Follow-through: the weather works on whatever is under the dome.
		int[] age = {0};
		Tasks.Handle work = Tasks.every(PULSE, () -> {
			if (player.isRemoved()) {
				return;
			}
			age[0]++;
			List<LivingEntity> enemies = Gear.nearby(level, centre, RADIUS, Gear.enemies(player));
			Fx.burst(level, centre.add(0, RADIUS * 0.8, 0), RADIUS * 0.7, weather.colour, 8, 28, weather.sprite);
			switch (weather) {
				case SNOW -> enemies.forEach(enemy -> {
					Gear.slow(enemy, 40, PULSE + 15);
					Damage.deal(enemy, player, Hit.ability(base * 0.22, 0).ignoringIFrames());
				});
				case SHOWER -> {
					enemies.forEach(enemy -> {
						Gear.slow(enemy, 20, PULSE + 15);
						Damage.deal(enemy, player, Hit.ability(base * 0.12, 0).ignoringIFrames());
					});
					for (ServerPlayer friend : level.players()) {
						if (friend.isAlive() && Gear.friendly(player, friend) && friend.distanceToSqr(centre) <= RADIUS * RADIUS) {
							Damage.heal(friend, Vitals.maxHp(friend) * 0.025);
							Fx.burst(level, Care.chest(friend), 0.5, Care.GOLD, 2, 12, "mote");
						}
					}
				}
				case STARS -> {
					for (int i = 0; i < Math.min(2, enemies.size()); i++) {
						LivingEntity star = enemies.get((age[0] + i) % enemies.size());
						Fx.comet(level, star.position(), 7, weather.colour, 8);
						Tasks.later(8, () -> {
							if (star.isAlive() && !player.isRemoved()) {
								Damage.deal(star, player, Hit.ability(base * 0.8, 0).ignoringIFrames());
							}
						});
					}
				}
			}
		});

		// Aftermath: the dome folds down into a ring of what it was made of.
		Tasks.later(WIND + 10 + TICKS, () -> {
			work.cancel();
			Fx.ring(level, centre, RADIUS, weather.colour, 20, "care_lace");
			Fx.burst(level, centre.add(0, 1, 0), RADIUS * 0.6, weather.colour, 14, 24, weather.sprite);
			Sfx.play(level, centre, SoundEvents.AMETHYST_BLOCK_RESONATE, 1.2f, 1.2f);
		});
		return true;
	}
}
