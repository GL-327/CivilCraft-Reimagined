package com.civilcraft.slayer;

import com.civilcraft.core.text.Txt;
import com.civilcraft.vfx.Beam;
import com.civilcraft.vfx.Burst;
import com.civilcraft.vfx.Displays;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Xf;
import com.civilcraft.world.station.Dressing;
import com.civilcraft.world.station.Station;
import com.civilcraft.world.station.StationType;
import com.civilcraft.world.station.StationTypes;
import eu.pb4.polymer.virtualentity.api.elements.BlockDisplayElement;
import java.util.List;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * The Bounty Altar: a cauldron brazier whose flame turns the family colour while someone nearby holds a contract. Two
 * station types share one look: the admin one that fills the Capitol kit and the fixed ring altars, and the one
 * settlements may place.
 */
final class SlayerAltar {
	private static final int IDLE_COLOUR = 0xFF8A2A;
	private static final double COLOUR_RANGE = 12;
	private static final int PULSE_TICKS = 10;
	private static final int TETHER_TICKS = 40;
	private static final double FLAME_DEPTH = 0.5;

	private SlayerAltar() {
	}

	static void register() {
		StationTypes.register(altar("slayer_altar").prompt("Hunt"));
		StationTypes.register(altar("settlement_slayer_altar").prompt("Hunt").settlements());
	}

	private static StationType altar(String id) {
		return StationType.of(id, SlayerText.HOUSE + "Bounty Altar")
			.block(Blocks.CAULDRON)
			.dress((host, station) -> {
				Vec3 at = host.pos();
				BlockDisplayElement outer = host.add(Displays.fullBright(Displays.block(Displays.glass(IDLE_COLOUR), flame(0.55f))), 0, -FLAME_DEPTH, 0);
				BlockDisplayElement inner = host.add(Displays.fullBright(Displays.block(Displays.concrete(IDLE_COLOUR), flame(0.3f))), 0, -FLAME_DEPTH, 0);
				Dressing.label(host, 1.7, List.of(Txt.of(SlayerText.HOUSE + "&lBounty Altar"), Txt.of("&8Containment Desk")));
				int[] shown = {IDLE_COLOUR};
				int[] beat = {0};
				host.every(PULSE_TICKS, () -> {
					int colour = colourNear(host.level(), at);
					if (colour != shown[0]) {
						shown[0] = colour;
						outer.setBlockState(Displays.glass(colour));
						inner.setBlockState(Displays.concrete(colour));
					}
					float swell = ++beat[0] % 2 == 0 ? 0.55f : 0.65f;
					host.tween(outer, flame(swell), PULSE_TICKS);
					host.tween(inner, flame(swell * 0.55f), PULSE_TICKS);
					host.level().sendParticles(new DustParticleOptions(colour, 1.2f), at.x, at.y - 0.1, at.z, 3, 0.15, 0.2, 0.15, 0);
					host.level().sendParticles(ParticleTypes.SMALL_FLAME, at.x, at.y - 0.2, at.z, 1, 0.1, 0.1, 0.1, 0.01);
				});
			})
			.onUse((player, station) -> SlayerMenu.open(player, station));
	}

	/** The flame's colour: that of the nearest contract holder in reach, else a plain ember. */
	private static int colourNear(ServerLevel level, Vec3 at) {
		int colour = IDLE_COLOUR;
		double best = COLOUR_RANGE * COLOUR_RANGE;
		for (ServerPlayer player : level.players()) {
			double distance = player.position().distanceToSqr(at);
			Quest quest = distance < best ? Slayers.quest(player) : null;
			SlayerFamily family = quest == null ? null : Slayers.family(quest.family);
			if (family != null) {
				best = distance;
				colour = family.colour();
			}
		}
		return colour;
	}

	/** A diamond-cut cube, turned so it reads as a flame rather than a block. */
	private static Xf flame(float size) {
		return Xf.at(0, 0, 0).rotY(45).rotX(45).scale(size).centered();
	}

	/** Seen by everyone around when a contract is signed: the flame flares and a thread of light runs to the player. */
	static void flare(Station station, ServerPlayer player, SlayerFamily family) {
		ServerLevel level = player.level();
		Vec3 top = station.anchor().add(0, 0.3, 0);
		int colour = family.colour();
		Burst.sphere(level, top.add(0, 0.4, 0), 1.2, Displays.concrete(colour), Burst.Options.DEFAULT);
		Sfx.helix(level, station.anchor(), 0.6, 3, 2, new DustParticleOptions(colour, 1.6f), 40);
		Sfx.play(level, top, SoundEvents.BLAZE_SHOOT.value(), 1.5f, 0.6f);
		Sfx.play(level, top, SoundEvents.BEACON_POWER_SELECT, 1.5f, 1.2f);
		Beam thread = Beam.sustain(level, top, chest(player), new Beam.Options(colour, 0.1f, 0, true));
		thread.scene().every(2, () -> thread.aim(top, chest(player)));
		thread.scene().at(TETHER_TICKS, thread::stop);
	}

	private static Vec3 chest(ServerPlayer player) {
		return player.position().add(0, player.getBbHeight() * 0.65, 0);
	}
}
