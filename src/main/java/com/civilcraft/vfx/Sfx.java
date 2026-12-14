package com.civilcraft.vfx;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/** Particle shapes and pitched sound sequences built from vanilla particles and sounds. */
public final class Sfx {
	/** Semitone offsets of a major pentatonic run, so any rising chime sounds consonant. */
	private static final int[] PENTATONIC = {0, 2, 4, 7, 9, 12, 14, 16};

	private Sfx() {
	}

	public static void play(ServerLevel level, Vec3 pos, SoundEvent sound, float volume, float pitch) {
		level.playSound(null, pos.x, pos.y, pos.z, sound, SoundSource.PLAYERS, volume, pitch);
	}

	/** A sound only this player hears: a menu click, a purchase, a level, anything that is news for them and noise for everyone else. */
	public static void playTo(ServerPlayer player, SoundEvent sound, float volume, float pitch) {
		player.connection.send(new ClientboundSoundPacket(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(sound), SoundSource.PLAYERS,
			player.getX(), player.getY(), player.getZ(), volume, pitch, player.getRandom().nextLong()));
	}

	public static void circle(ServerLevel level, Vec3 center, double radius, ParticleOptions particle, int points) {
		for (int i = 0; i < points; i++) {
			double a = Math.PI * 2 * i / points;
			level.sendParticles(particle, center.x + Math.cos(a) * radius, center.y, center.z + Math.sin(a) * radius, 1, 0, 0, 0, 0);
		}
	}

	public static void line(ServerLevel level, Vec3 from, Vec3 to, ParticleOptions particle, double spacing) {
		Vec3 d = to.subtract(from);
		double len = d.length();
		int points = Math.max(2, (int) Math.min(120, len / Math.max(0.1, spacing)));
		for (int i = 0; i <= points; i++) {
			Vec3 p = from.add(d.scale((double) i / points));
			level.sendParticles(particle, p.x, p.y, p.z, 1, 0, 0, 0, 0);
		}
	}

	public static void helix(ServerLevel level, Vec3 base, double radius, double height, double turns, ParticleOptions particle, int points) {
		for (int i = 0; i < points; i++) {
			double t = (double) i / (points - 1);
			double a = Math.PI * 2 * turns * t;
			level.sendParticles(particle, base.x + Math.cos(a) * radius, base.y + height * t, base.z + Math.sin(a) * radius, 1, 0, 0, 0, 0);
		}
	}

	public static void sphere(ServerLevel level, Vec3 center, double radius, ParticleOptions particle, int points) {
		for (int i = 0; i < points; i++) {
			double[] p = Geo.spherePoint(i, points);
			level.sendParticles(particle, center.x + p[0] * radius, center.y + p[1] * radius, center.z + p[2] * radius, 1, 0, 0, 0, 0);
		}
	}

	public static void burst(ServerLevel level, Vec3 center, ParticleOptions particle, int count, double speed) {
		level.sendParticles(particle, center.x, center.y, center.z, count, 0, 0, 0, speed);
	}

	/** A run of chimes climbing the pentatonic scale; {@code startPitch} is the first note's pitch. */
	public static void risingChime(ServerLevel level, Vec3 pos, int notes, int gapTicks, float startPitch) {
		Scene timer = Scene.at(level, pos);
		int n = Math.min(notes, PENTATONIC.length);
		for (int i = 0; i < n; i++) {
			float pitch = Math.min(2f, startPitch * (float) Math.pow(2, PENTATONIC[i] / 12.0));
			timer.at(i * gapTicks, () -> play(level, pos, SoundEvents.NOTE_BLOCK_CHIME.value(), 0.8f, pitch));
		}
		timer.lifetime(n * gapTicks + 1).start();
	}

	/** Layered thud: a low boom, an anvil body and a trailing crack, scaled by {@code power} (1 is a mid-size slam). */
	public static void impactStack(ServerLevel level, Vec3 pos, float power) {
		float vol = Math.min(2f, 0.6f + power * 0.4f);
		play(level, pos, SoundEvents.GENERIC_EXPLODE.value(), vol, 0.6f);
		play(level, pos, SoundEvents.ANVIL_LAND, vol * 0.6f, 0.5f);
		Scene timer = Scene.at(level, pos);
		timer.at(2, () -> play(level, pos, SoundEvents.STONE.breakSound().orElseThrow().value(), vol, 0.7f));
		timer.lifetime(3).start();
	}
}
