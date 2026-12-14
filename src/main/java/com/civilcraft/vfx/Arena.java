package com.civilcraft.vfx;

import eu.pb4.polymer.virtualentity.api.elements.BlockDisplayElement;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Ritual arena: a ring of pillars and floor glyphs that rise from the terrain and stay until closed. Purely
 * visual, displays have no collision, so it can never trap or suffocate anyone.
 */
public final class Arena {
	public record Options(BlockState pillar, BlockState glyph, float height) {
		public static final Options DEFAULT = new Options(
			Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState(), Blocks.CRYING_OBSIDIAN.defaultBlockState(), 6f);
	}

	/** A part with its resting pose (relative to the scene origin), used both to rise and to sink; {@code base} is in world space. */
	private record Part(BlockDisplayElement element, Xf full, Xf hidden, Vec3 base) {
	}

	private final Scene scene;
	private final List<Part> pillars = new ArrayList<>();
	private final List<Part> glyphs = new ArrayList<>();
	private boolean closed;

	private Arena(Scene scene) {
		this.scene = scene;
	}

	public static Arena raise(ServerLevel level, Vec3 center, double radius, Options options) {
		int pillarCount = Math.max(6, Math.min(40, (int) Math.round(2 * Math.PI * radius / 3.2)));
		int outerCount = Math.max(12, Math.min(48, (int) Math.round(2 * Math.PI * radius * 0.9 / 2.2)));
		int innerCount = Math.max(8, Math.min(32, (int) Math.round(2 * Math.PI * radius * 0.6 / 2.2)));
		Scene scene = Scene.at(level, center).budget(SceneVfx.Kind.ESSENTIAL, pillarCount * 2 + outerCount + innerCount + 8);
		Arena arena = new Arena(scene);
		RandomSource random = level.getRandom();
		BlockPos.MutableBlockPos scratch = new BlockPos.MutableBlockPos();

		for (int i = 0; i < pillarCount; i++) {
			double a = Geo.ringAngle(i, pillarCount);
			double x = center.x + Math.cos(a) * radius, z = center.z + Math.sin(a) * radius;
			double surface = Terrain.surface(level, x, z, center.y, 4, 8, scratch);
			if (Double.isNaN(surface)) {
				continue;
			}
			double y = surface - center.y;
			x -= center.x;
			z -= center.z;
			float w = 0.9f + random.nextFloat() * 0.5f;
			float h = options.height() * (0.8f + random.nextFloat() * 0.5f);
			float yaw = random.nextFloat() * 90;
			float lean = (random.nextFloat() - 0.5f) * 6;
			// Embedded a block deep so uneven ground never shows a gap under the pillar.
			Xf full = Xf.at(x, y - 1, z).rotY(yaw).rotZ(lean).scale(w, h, w).pivot(0.5f, 0, 0.5f);
			Xf hidden = Xf.at(x, y - 1, z).rotY(yaw).rotZ(lean).scale(w, 0.02f, w).pivot(0.5f, 0, 0.5f);
			arena.pillars.add(new Part(scene.add(Displays.block(options.pillar(), hidden)), full, hidden, center.add(x, y, z)));
			// A lit crown on each pillar, riding up with it, so the ring still reads as a ring at night.
			Xf crownFull = Xf.at(x, y - 1 + h + 0.2, z).rotY(45).rotX(45).scale(w * 0.55f).centered();
			Xf crownHidden = Xf.at(x, y - 1, z).scale(0.001f).centered();
			arena.pillars.add(new Part(scene.add(Displays.fullBright(Displays.block(options.glyph(), crownHidden))), crownFull, crownHidden, center.add(x, y, z)));
		}
		arena.ring(level, center, radius * 0.9, outerCount, options.glyph(), scratch);
		arena.ring(level, center, radius * 0.6, innerCount, options.glyph(), scratch);

		for (int i = 0; i < arena.pillars.size(); i++) {
			Part p = arena.pillars.get(i);
			int at = 1 + i / 2;
			scene.at(at, () -> {
				scene.tween(p.element(), p.full(), 10);
				level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, options.pillar()), p.base().x, p.base().y + 0.2, p.base().z, 6, 0.4, 0.1, 0.4, 0.05);
			});
		}
		scene.at(1, () -> Sfx.play(level, center, SoundEvents.STONE.breakSound().orElseThrow().value(), 1.5f, 0.5f));
		for (int i = 0; i < arena.glyphs.size(); i++) {
			Part g = arena.glyphs.get(i);
			scene.at(8 + i / 2, () -> scene.tween(g.element(), g.full(), 5));
		}
		return arena.start();
	}

	private Arena start() {
		scene.start();
		return this;
	}

	public void close() {
		if (closed) {
			return;
		}
		closed = true;
		int age = scene.age();
		for (int i = 0; i < pillars.size(); i++) {
			Part p = pillars.get(i);
			scene.at(age + 1 + i / 3, () -> scene.tween(p.element(), p.hidden(), 12));
		}
		for (Part g : glyphs) {
			scene.at(age + 1, () -> scene.tween(g.element(), g.hidden(), 5));
		}
		scene.at(age + 2 + pillars.size() / 3 + 12, scene::stop);
		scene.touch();
	}

	public boolean isClosed() {
		return closed;
	}

	public Scene scene() {
		return scene;
	}

	/** Flat dashes laid end to end around a circle. */
	private void ring(ServerLevel level, Vec3 center, double r, int count, BlockState state, BlockPos.MutableBlockPos scratch) {
		double len = Math.min(2.4, 2 * Math.PI * r / count * 0.8);
		for (int i = 0; i < count; i++) {
			double a = Geo.ringAngle(i, count);
			double x = center.x + Math.cos(a) * r, z = center.z + Math.sin(a) * r;
			double surface = Terrain.surface(level, x, z, center.y, 4, 8, scratch);
			if (Double.isNaN(surface)) {
				continue;
			}
			double y = surface - center.y;
			x -= center.x;
			z -= center.z;
			// Tangent direction: local +X lies along the circle.
			float yaw = (float) Math.toDegrees(Math.atan2(-Math.cos(a), -Math.sin(a)));
			Xf full = Xf.at(x, y + 0.03, z).rotY(yaw).scale((float) len, 0.05f, 0.3f).pivot(0.5f, 0, 0.5f);
			Xf hidden = Xf.at(x, y + 0.03, z).rotY(yaw).scale(0.001f, 0.001f, 0.001f).pivot(0.5f, 0, 0.5f);
			glyphs.add(new Part(scene.add(Displays.fullBright(Displays.block(state, hidden))), full, hidden, center.add(x, y, z)));
		}
	}
}
