package com.civilcraft.slayer.understudy;

import com.civilcraft.vfx.Displays;
import com.civilcraft.vfx.Fx;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.SceneVfx;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Xf;
import eu.pb4.polymer.virtualentity.api.elements.BlockDisplayElement;
import eu.pb4.polymer.virtualentity.api.elements.ItemDisplayElement;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Everything The Understudy shows that is not a telegraph: the gantry that sweeps down its body when it learns something, the
 * row of lamps that records what it has learned, and the effects of its moves, its death and its leaving. The fight only calls
 * these, so the look can be changed here without touching the rules. Sprite effects come from {@link Fx}, which keeps them
 * inside the cosmetic budget; the gantry is one entity-bound scene of at most 20 elements.
 */
final class UnderstudyFx {
	static final int BRASS = 0xB8923A;
	static final int PAPER = 0xE6DFC8;
	static final int SLIT = 0xFFE9A0;

	/** Lamp colours: the four damage kinds, then lunge, slam, wound and true damage. */
	private static final int[] LAMP = {0xFF4433, 0xFFD23A, 0xB04CFF, 0xF2F2F2, 0xFF8A2A, 0x35D6C4, 0x6BE04A, 0x4A86FF};
	private static final String[] BURST = {"ember", "spark", "star4", "fleck"};
	private static final float LAMP_BASE = 0.14f;
	private static final float LAMP_STEP = 0.05f;
	private static final double HALF = 1.9;
	private static final float ROD = 0.12f;
	private static final double REST = 6.7;
	private static final double HEADER = 9.4;
	private static final double LAMP_GAP = 0.44;
	private static final double BODY = 5.4;
	private static final int RETURN_TICKS = 20;

	private final Mob boss;
	private final ServerLevel level;
	private final Scene scene;
	private final List<BlockDisplayElement> rails = new ArrayList<>();
	private final List<BlockDisplayElement> lamps = new ArrayList<>();
	private ItemDisplayElement ring;
	private ItemDisplayElement field;
	private boolean sweeping;
	private double railHeight = REST;

	UnderstudyFx(Mob boss) {
		this.boss = boss;
		this.level = (ServerLevel) boss.level();
		this.scene = Scene.on(boss).budget(SceneVfx.Kind.ESSENTIAL, 20);
	}

	void start() {
		BlockState brass = Blocks.GOLD_BLOCK.defaultBlockState();
		for (double[] side : sides()) {
			rails.add(scene.add(Displays.fullBright(Displays.block(brass, rail(side, REST)))));
		}
		ring = scene.add(Displays.fullBright(Displays.item(Fx.stack("ring_double", SLIT), hidden())));
		field = scene.add(Displays.fullBright(Displays.item(Fx.stack("tube8_scanline_grid", SLIT), hidden())));
		// The posts stand on the middle of the side rails so the header bar, which runs through the middle, rests on both.
		scene.add(Displays.fullBright(Displays.block(brass, Xf.at(-HALF, (HEADER + REST) / 2, 0).scale(ROD, (float) (HEADER - REST), ROD).centered())));
		scene.add(Displays.fullBright(Displays.block(brass, Xf.at(HALF, (HEADER + REST) / 2, 0).scale(ROD, (float) (HEADER - REST), ROD).centered())));
		scene.add(Displays.fullBright(Displays.block(Blocks.POLISHED_BLACKSTONE.defaultBlockState(),
			Xf.at(0, HEADER, 0).scale((float) (LAMP.length * LAMP_GAP + 0.2), 0.34f, 0.3f).centered())));
		for (int i = 0; i < LAMP.length; i++) {
			lamps.add(scene.add(Displays.fullBright(Displays.block(dark(), lamp(position(i), LAMP_BASE)))));
		}
		// While it reads, a pale ring of light slides with the frame and sparks fall off the edge of the scan.
		scene.every(3, () -> {
			if (sweeping) {
				Vec3 at = boss.position().add(0, railHeight, 0);
				Fx.burst(level, at, HALF * 0.8, SLIT, 4, 10, "spark");
			}
		});
		scene.start();
	}

	void stop() {
		scene.stop();
	}

	/** The gantry comes down the body over {@code ticks} with a scanline over it, lit in the colour of what it is reading. */
	void sweep(int ticks, int colour) {
		sweeping = true;
		ring.setItem(Fx.stack("ring_double", colour));
		field.setItem(Fx.stack("tube8_scanline_grid", colour));
		move(0.15, ticks);
		scene.tween(ring, flat((float) (HALF * 2.4), 0.15), ticks);
		scene.tween(field, Xf.at(0, BODY / 2, 0).scale((float) (HALF * 1.9), (float) BODY, (float) (HALF * 1.9)), 6);
		Fx.circle(level, boss.position(), HALF * 1.6, colour, ticks);
		play(SoundEvents.BEACON_ACTIVATE, 0.8f, 1.7f);
		play(SoundEvents.IRON_GOLEM_REPAIR, 1f, 0.6f);
	}

	/** The scan is broken: the frame jerks back up, the field tears into blocks and sparks fly off the body. */
	void abort() {
		sweeping = false;
		release();
		Vec3 chest = boss.position().add(0, BODY * 0.55, 0);
		Fx.burst(level, chest, 3, 0xFF5544, 20, 14, "glitch_blocks");
		Fx.bolt(level, boss.position().add(-1.2, 0.3, 0), boss.position().add(1.2, BODY, 0.4), SLIT, 8);
		Fx.bolt(level, boss.position().add(1.2, 0.3, -0.4), boss.position().add(-1.2, BODY, 0), SLIT, 8);
		play(SoundEvents.ANVIL_LAND, 1f, 1.5f);
		play(SoundEvents.GLASS.breakSound().orElseThrow().value(), 1.2f, 0.8f);
	}

	/** The lesson lands: a pillar of light in the colour of the kind, a burst that suits it and a ring across the floor. */
	void learned(int colour, int kind, int rank) {
		sweeping = false;
		release();
		Vec3 feet = boss.position();
		Vec3 chest = feet.add(0, BODY * 0.5, 0);
		Fx.pillar(level, feet, 14, 1.4 + 0.2 * rank, colour, 30);
		Fx.burst(level, chest, 3.2 + 0.3 * rank, colour, 12 + rank * 5, 22, BURST[kind]);
		Fx.ring(level, feet, 5 + rank, colour, 22);
		switch (kind) {
			case 0 -> Fx.slash(level, chest, boss.getYRot(), 0, 4.5, colour, 14, "slash_cross");
			case 1 -> Fx.bolt(level, feet.add(0, BODY + 2, 0), chest, colour, 10);
			case 2 -> Fx.orb(level, chest, 1.4, colour, 18);
			default -> Fx.shards(level, feet, 2.2, colour, 10, 22);
		}
		Sfx.risingChime(level, chest, Math.max(2, rank + 1), 3, 0.8f);
		Sfx.sphere(level, chest, 2.4, new DustParticleOptions(colour, 1.4f), 40);
	}

	/** Lamp {@code index} shows {@code steps} steps of its colour; 0 is dark. */
	void lamp(int index, int steps) {
		BlockDisplayElement lamp = lamps.get(index);
		lamp.setBlockState(steps > 0 ? Displays.concrete(LAMP[index]) : dark());
		scene.tween(lamp, lamp(position(index), LAMP_BASE + LAMP_STEP * steps), 4);
		if (steps > 0) {
			Fx.orb(level, boss.position().add(position(index), HEADER, 0), 0.45, LAMP[index], 12);
		}
	}

	static int colour(Lessons.Kind kind) {
		return LAMP[kind.ordinal()];
	}

	static int traitColour(int trait) {
		return LAMP[4 + trait];
	}

	// Moves.

	/** The wind-up: a ring of brass sprites orbits the body for as long as the telegraph fills, and the floor under it turns. */
	void gather(int ticks) {
		Fx.aura(boss, BRASS, ticks, "spark");
		Fx.ring(level, boss.position(), 2.4, BRASS, Math.min(ticks, 16), "ring_dotted");
	}

	/** A ground strike at {@code at}: the impact, a crack in the floor and a ring that spreads to {@code radius}. */
	void strike(Vec3 at, double radius, int colour) {
		Fx.impact(level, at, Math.clamp(radius / 5, 0.6, 2.6), colour);
		Fx.crack(level, at, Math.min(radius, 8), colour, 40);
		Fx.ring(level, at, radius, colour, 18, "ring_cracked");
		Sfx.impactStack(level, at, 2.2f);
	}

	/** The dash: a trail of puffs and pale copies of the body behind it. */
	void dash(int ticks, int colour) {
		Fx.trail(boss, colour, ticks);
		Fx.afterimage(boss, colour, 14);
		play(SoundEvents.RAVAGER_ROAR, 1.2f, 1.4f);
	}

	void lunge(int ticks) {
		Fx.trail(boss, traitColour(0), ticks, "wisp");
		Fx.afterimage(boss, traitColour(0), 16);
		Fx.aura(boss, traitColour(0), ticks);
		play(SoundEvents.RAVAGER_ROAR, 1.4f, 1.8f);
	}

	void beam(Vec3 from, Vec3 to, int colour) {
		Fx.beam(level, from, to, colour, 12);
		Fx.burst(level, to, 1.2, colour, 8, 12, "spark");
	}

	/** The summoner's own ability coming back: a registration circle on the floor, an orb and a burst in its colour. */
	void echo(Vec3 at, double radius, int colour) {
		Fx.circle(level, at, radius, colour, 26);
		Fx.dome(level, at, radius * 0.7, colour, 20);
		Fx.orb(level, at.add(0, 1.2, 0), radius * 0.25, colour, 14);
		Fx.burst(level, at.add(0, 1, 0), radius * 0.6, colour, 18, 16, "star4");
		Sfx.play(level, at, SoundEvents.NOTE_BLOCK_BIT.value(), 1.5f, 0.5f);
		Sfx.play(level, at, SoundEvents.BEACON_DEACTIVATE, 1.5f, 1.4f);
	}

	/** The pull-down slam: a comet of light drives into the floor and everything above it is dragged down. */
	void slamImpact(Vec3 at, double radius) {
		int colour = traitColour(1);
		Fx.comet(level, at, 9, colour, 8);
		Fx.impact(level, at, 2.4, colour);
		Fx.crack(level, at, radius, colour, 50);
		Fx.shards(level, at, radius * 0.6, colour, 14, 24);
	}

	void pull(Vec3 at) {
		Fx.burst(level, at, 1.6, traitColour(1), 10, 12, "chain_link");
		Sfx.helix(level, at, 1.2, 5, 2, new DustParticleOptions(traitColour(1), 1f), 30);
		Sfx.play(level, at, SoundEvents.ANVIL_LAND, 1.5f, 0.5f);
	}

	/** It is recontained: the gantry falls, a pillar of light stands where it was and paper tags scatter. */
	void death() {
		Vec3 feet = boss.position();
		Vec3 chest = feet.add(0, BODY * 0.5, 0);
		release();
		Fx.pillar(level, feet, 24, 2.6, SLIT, 60);
		Fx.impact(level, feet, 3, BRASS);
		Fx.burst(level, chest, 5, PAPER, 32, 40, "shard");
		Fx.burst(level, chest, 6, SLIT, 24, 34, "spark");
		Fx.ring(level, feet, 14, BRASS, 30, "ring_double");
		Sfx.risingChime(level, chest, 5, 3, 0.7f);
	}

	/** It leaves, having what it came for: it folds away in a column of pale light with no blast. */
	void despawn() {
		Vec3 feet = boss.position();
		Fx.pillar(level, feet, 12, 1.4, PAPER, 30);
		Fx.burst(level, feet.add(0, BODY * 0.5, 0), 3, PAPER, 20, 28, "fleck");
		Fx.ring(level, feet, 4, PAPER, 20, "ring_clean");
		play(SoundEvents.BEACON_DEACTIVATE, 1.4f, 0.7f);
	}

	void play(SoundEvent sound, float volume, float pitch) {
		Sfx.play(level, boss.position().add(0, 2, 0), sound, volume, pitch);
	}

	// Gantry geometry.

	private void release() {
		move(REST, RETURN_TICKS);
		scene.tween(ring, hidden(), RETURN_TICKS);
		scene.tween(field, hidden(), 8);
	}

	private void move(double y, int ticks) {
		railHeight = y;
		double[][] sides = sides();
		for (int i = 0; i < rails.size(); i++) {
			scene.tween(rails.get(i), rail(sides[i], y), ticks);
		}
	}

	private static double[][] sides() {
		return new double[][] {{0, -HALF, 1}, {0, HALF, 1}, {-HALF, 0, 0}, {HALF, 0, 0}};
	}

	private static Xf rail(double[] side, double y) {
		float length = (float) (HALF * 2 + ROD);
		return side[2] == 1
			? Xf.at(side[0], y, side[1]).scale(length, ROD, ROD).centered()
			: Xf.at(side[0], y, side[1]).scale(ROD, ROD, length).centered();
	}

	/** A sprite quad lying flat: turned a quarter about X so it faces up. */
	private static Xf flat(float size, double y) {
		return Xf.at(0, y, 0).rotX(-90).scale(size);
	}

	private static Xf hidden() {
		return Xf.at(0, REST, 0).scale(0.01f);
	}

	private static double position(int lamp) {
		return (lamp - (LAMP.length - 1) / 2.0) * LAMP_GAP;
	}

	private static Xf lamp(double x, float size) {
		return Xf.at(x, HEADER - 0.02, -0.17).scale(size, size, 0.12f).centered();
	}

	private static BlockState dark() {
		return Displays.concrete(0x3A3B40);
	}
}
