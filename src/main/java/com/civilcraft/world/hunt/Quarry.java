package com.civilcraft.world.hunt;

import com.civilcraft.mobs.MobType;
import com.civilcraft.mobs.boss.BossFight;
import com.civilcraft.mobs.boss.Move;
import com.civilcraft.mobs.boss.Moves;
import com.civilcraft.slayer.Body;
import com.civilcraft.slayer.Gear;
import com.civilcraft.slayer.Kit;
import com.civilcraft.slayer.MoveSpec;
import com.civilcraft.vfx.Shockwave;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Telegraph;
import com.civilcraft.world.boss.Flight;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** The five Quarry beasts of the Great Hunt: what they are, how hard they hit, and what they are worth. */
public final class Quarry {
	/** {@code ring} is 1 to 4, or 0 for a beast that may turn up in any of them. */
	public record Def(String id, String name, MobType type, int ring, double hp, int points, List<MoveSpec> moves) {
		public Gear gear(int ringOfSpawn) {
			return gearOf(ring == 0 ? ringOfSpawn : ring);
		}
	}

	static final double BASIC_PERCENT = 10;
	static final double LEASH = 24;

	static final MoveSpec STAMPEDE = new MoveSpec("Stampede", 24, 40, 10);
	static final MoveSpec HOOF_QUAKE = new MoveSpec("Hoof Quake", 20, 35, 8);
	static final MoveSpec MAUL = new MoveSpec("Maul", 16, 40, 7);
	static final MoveSpec THORN_ROAR = new MoveSpec("Thorn Roar", 24, 35, 12);
	static final MoveSpec ANTLER_RUSH = new MoveSpec("Antler Rush", 20, 45, 9);
	static final MoveSpec SHADOW_BOUND = new MoveSpec("Shadow Bound", 24, 40, 12);
	static final MoveSpec EMBER_GORE = new MoveSpec("Ember Gore", 20, 50, 10);
	static final MoveSpec CINDER_WALLOW = new MoveSpec("Cinder Wallow", 30, 40, 12);
	/** 24 ticks of the circle following, then 16 locked. */
	static final int DIVE_FOLLOW_TICKS = 24;
	static final int DIVE_LOCK_TICKS = 16;
	static final MoveSpec REAVER_DIVE = new MoveSpec("Reaver Dive", DIVE_FOLLOW_TICKS + DIVE_LOCK_TICKS, 50, 12);
	static final MoveSpec WING_GUST = new MoveSpec("Wing Gust", 20, 15, 10);

	private static final double ROAR_ROOT_SECONDS = 1;
	private static final double GUST_PUSH_BLOCKS = 6;
	private static final int WALLOW_FIRE_TICKS = 60;
	private static final int DIVE_LAND_TICKS = 40;

	public static final Def THUNDERHOOF = new Def("thunderhoof", "Thunderhoof",
		MobType.define("thunderhoof", EntityTypes.RAVAGER).name("Thunderhoof").level(8).hp(25_000).damage(Gear.G1.raw(BASIC_PERCENT)).defense(20).scale(1.8),
		1, 25_000, 200, List.of(STAMPEDE, HOOF_QUAKE));
	public static final Def BRAMBLEMAW = new Def("bramblemaw", "Bramblemaw",
		MobType.define("bramblemaw", EntityTypes.POLAR_BEAR).name("Bramblemaw").level(18).hp(80_000).damage(Gear.G2.raw(BASIC_PERCENT)).defense(20).scale(2.0),
		2, 80_000, 400, List.of(MAUL, THORN_ROAR));
	public static final Def GLOOMSTAG = new Def("gloomstag", "Gloomstag",
		MobType.define("gloomstag", EntityTypes.GOAT).name("Gloomstag").level(35).hp(220_000).damage(Gear.G3.raw(BASIC_PERCENT)).defense(20).scale(2.5)
			.goal(2, mob -> new MeleeAttackGoal((PathfinderMob) mob, 1.3, true)),
		3, 220_000, 700, List.of(ANTLER_RUSH, SHADOW_BOUND));
	/** A ravager under magma displays: a hoglin keeps its vanilla melee, which the damage pipeline cannot scale. */
	public static final Def ASHBACK_BOAR = new Def("ashback_boar", "Ashback Boar",
		MobType.define("ashback_boar", EntityTypes.RAVAGER).name("Ashback Boar").level(52).hp(600_000).damage(Gear.G3_PLUS.raw(BASIC_PERCENT)).defense(20).scale(2.2),
		4, 600_000, 1_000, List.of(EMBER_GORE, CINDER_WALLOW));
	public static final Def SKYREAVER = new Def("skyreaver", "Skyreaver",
		MobType.define("skyreaver", EntityTypes.PHANTOM).name("Skyreaver").level(30).hp(300_000).damage(1).defense(20).scale(3),
		0, 300_000, 800, List.of(REAVER_DIVE, WING_GUST));

	public static final List<Def> ALL = List.of(THUNDERHOOF, BRAMBLEMAW, GLOOMSTAG, ASHBACK_BOAR, SKYREAVER);

	private Quarry() {
	}

	public static Def byId(String id) {
		return ALL.stream().filter(def -> def.id().equals(id)).findFirst().orElse(null);
	}

	/** The gear a ring's hunters are expected to wear. */
	public static Gear gearOf(int ring) {
		return switch (ring) {
			case 1 -> Gear.G1;
			case 2 -> Gear.G2;
			case 3 -> Gear.G3;
			default -> Gear.G3_PLUS;
		};
	}

	/** A Quarry in the field. Roams its leash while nobody is near, and fights with its two moves. */
	public static final class Fight extends BossFight {
		private final Def def;
		private final Gear gear;
		private Flight flight;

		public Fight(Def def, int ringOfSpawn, ServerLevel level, Vec3 centre) {
			super(def.type(), level, centre, LEASH);
			this.def = def;
			this.gear = def.gear(ringOfSpawn);
			withoutArena();
			basicAttack(gear.raw(BASIC_PERCENT), 1.8);
			switch (def.id()) {
				case "thunderhoof" -> {
					move(STAMPEDE.tune(Moves.charge(STAMPEDE.name(), 14, 3, raw(STAMPEDE))));
					move(HOOF_QUAKE.tune(Moves.slam(HOOF_QUAKE.name(), 4, raw(HOOF_QUAKE))));
				}
				case "bramblemaw" -> {
					move(MAUL.tune(Moves.breath(MAUL.name(), 90, 4, raw(MAUL))));
					move(THORN_ROAR.tune(thornRoar()));
				}
				case "gloomstag" -> {
					move(ANTLER_RUSH.tune(Moves.charge(ANTLER_RUSH.name(), 16, 2, raw(ANTLER_RUSH))));
					move(SHADOW_BOUND.tune(Moves.leap(SHADOW_BOUND.name(), 3, raw(SHADOW_BOUND))));
				}
				case "ashback_boar" -> {
					move(EMBER_GORE.tune(Moves.charge(EMBER_GORE.name(), 12, 2, raw(EMBER_GORE))));
					move(CINDER_WALLOW.tune(cinderWallow()));
				}
				default -> {
					selfMoving();
					move(REAVER_DIVE.tune(reaverDive()).range(0, 60));
					move(WING_GUST.tune(wingGust()).range(0, 60));
				}
			}
		}

		public Def def() {
			return def;
		}

		private double raw(MoveSpec spec) {
			return spec.raw(gear);
		}

		@Override
		protected void onStart() {
			Body body = dressing(boss());
			if (body != null) {
				body.start();
				onCleanup(body::stop);
			}
			if (def == SKYREAVER) {
				flight = new Flight(boss(), level, centre, 8, 4);
			}
		}

		/** The displays a beast wears: moss, antlers, magma. */
		private @Nullable Body dressing(Mob mob) {
			return switch (def.id()) {
				case "bramblemaw" -> Body.on(mob)
					.block(Blocks.MOSS_BLOCK.defaultBlockState(), 0, 2.7, -0.4, 1.6f, 0.4f, 1.8f)
					.block(Blocks.MOSS_BLOCK.defaultBlockState(), 0.7, 2.5, 0.9, 0.8f, 0.3f, 0.8f)
					.block(Blocks.MOSS_CARPET.defaultBlockState(), -0.8, 2.6, -1.2, 1.0f, 0.3f, 1.0f);
				case "gloomstag" -> Body.on(mob)
					.block(Blocks.DEEPSLATE.defaultBlockState(), 0.5, 4.2, 1.3, 0.25f, 1.6f, 0.25f)
					.block(Blocks.DEEPSLATE.defaultBlockState(), -0.5, 4.2, 1.3, 0.25f, 1.6f, 0.25f)
					.block(Blocks.DEEPSLATE.defaultBlockState(), 0.9, 4.8, 1.2, 0.6f, 0.2f, 0.2f)
					.block(Blocks.DEEPSLATE.defaultBlockState(), -0.9, 4.8, 1.2, 0.6f, 0.2f, 0.2f);
				case "ashback_boar" -> Body.on(mob)
					.block(Blocks.MAGMA_BLOCK.defaultBlockState(), 0, 3.0, -0.2, 1.4f, 0.5f, 2.2f)
					.block(Blocks.MAGMA_BLOCK.defaultBlockState(), 0, 3.4, -1.0, 0.8f, 0.4f, 0.8f)
					.block(Blocks.BLACKSTONE.defaultBlockState(), 0.9, 2.9, 0.4, 0.5f, 0.5f, 0.9f)
					.block(Blocks.BLACKSTONE.defaultBlockState(), -0.9, 2.9, 0.4, 0.5f, 0.5f, 0.9f);
				default -> null;
			};
		}

		@Override
		protected void onTick() {
			if (flight != null) {
				ServerPlayer watched = Kit.nearest(present(), boss().position());
				flight.speed(casting() != null && !flight.down() ? 0 : 0.045);
				flight.tick(watched == null ? null : watched.position());
			}
		}

		/** A ring around the beast: root and hurt whoever stands in the band between two and six blocks. */
		private Move thornRoar() {
			double raw = raw(THORN_ROAR);
			return Move.of(THORN_ROAR.name(), (fight, target, windup) -> {
				Vec3 at = boss().position();
				fight.cue(SoundEvents.POLAR_BEAR_WARNING, 0.6f);
				Telegraph marker = Telegraph.ring(level, at, 2, 6, windup, Moves.ORANGE);
				fight.mark(marker, () -> {
					for (ServerPlayer player : fight.hit(marker, raw, 0.6, at)) {
						Kit.root(player, (int) (ROAR_ROOT_SECONDS * 20));
					}
					Shockwave.ring(level, at, 6, Shockwave.Options.DEFAULT);
				});
			});
		}

		/** A circle around the beast; whoever it catches burns for three seconds. */
		private Move cinderWallow() {
			double raw = raw(CINDER_WALLOW);
			return Move.of(CINDER_WALLOW.name(), (fight, target, windup) -> {
				Vec3 at = boss().position();
				fight.cue(SoundEvents.LAVA_POP, 0.5f);
				fight.after(windup - 6, () -> boss().setDeltaMovement(0, 0.4, 0));
				Telegraph marker = Telegraph.circle(level, at, 5, windup, Moves.RED);
				fight.mark(marker, () -> {
					for (ServerPlayer player : fight.hit(marker, raw, 0.8, at)) {
						player.setRemainingFireTicks(WALLOW_FIRE_TICKS);
					}
					Shockwave.ring(level, at, 6, Shockwave.Options.DEFAULT);
					level.sendParticles(ParticleTypes.LAVA, at.x, at.y + 0.5, at.z, 30, 2.5, 0.5, 2.5, 0.2);
				});
			});
		}

		/** The shadow follows its prey for 24 ticks, locks for 16, and the Skyreaver drops on it. */
		private Move reaverDive() {
			double raw = raw(REAVER_DIVE);
			return Move.of(REAVER_DIVE.name(), (fight, target, windup) -> {
				fight.cue(SoundEvents.PHANTOM_SWOOP, 0.7f);
				for (int i = 0; i < DIVE_FOLLOW_TICKS; i += 4) {
					fight.after(i, () -> fight.mark(Telegraph.circle(level, target.position(), 3, 6, Moves.ORANGE), () -> {
					}));
				}
				fight.after(DIVE_FOLLOW_TICKS, () -> {
					Vec3 spot = target.position();
					Telegraph lock = Telegraph.circle(level, spot, 3, DIVE_LOCK_TICKS, Moves.RED);
					fight.after(DIVE_LOCK_TICKS - 8, () -> flight.dive(spot, DIVE_LAND_TICKS));
					fight.mark(lock, () -> {
						fight.hit(lock, raw, 0.9, spot);
						Shockwave.ring(level, spot, 4, Shockwave.Options.DEFAULT);
					});
				});
			}).recovery(2);
		}

		private Move wingGust() {
			double raw = raw(WING_GUST);
			return Move.of(WING_GUST.name(), (fight, target, windup) -> {
				Vec3 from = boss().position();
				Vec3 ground = new Vec3(from.x, Flight.ground(level, from.x, from.z, from.y), from.z);
				Vec3 direction = Kit.flat(target.position().subtract(from));
				fight.face(from.add(direction));
				fight.cue(SoundEvents.PHANTOM_FLAP, 0.5f);
				Telegraph marker = Telegraph.cone(level, ground, direction, 90, 8, windup, Moves.ORANGE);
				fight.mark(marker, () -> {
					fight.hit(marker, raw, Kit.blocks(GUST_PUSH_BLOCKS), from);
					Sfx.line(level, ground.add(0, 1.5, 0), ground.add(direction.scale(8)).add(0, 1.5, 0), ParticleTypes.CLOUD, 1.0);
				});
			}).recovery(1);
		}
	}
}
