package com.civilcraft.items.ability;

import com.civilcraft.core.text.Txt;
import com.civilcraft.vfx.Beam;
import com.civilcraft.vfx.Sfx;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * A line a player fires at what they look at and swings from. The line is a length of rope fixed at its far end.
 * Slack, it does nothing. Taut, it stops the player moving further off and pulls them back by what it was
 * stretched. It starts shorter than the distance, which is the tug that lifts them off the ground, and from there
 * the swing is the game's own gravity. Firing again moves the line to a new point. Sneaking lets go with a push
 * along the way the player was moving.
 *
 * <p>A server cannot move a player. It can only tell their client how fast to go, so each tick it works out the
 * speed the line allows and sends that.
 */
public final class WebSwing {
	/** How a hook swings: how far it reaches, how hard its line pulls for each block it is stretched and what letting go multiplies the speed by. */
	public record Hook(double range, double pull, double fling) {
	}

	private static final class Line {
		final ServerLevel level;
		final Vec3 anchor;
		final double length;
		final Hook hook;
		final Beam beam;
		Vec3 last;
		int age;
		int still;
		boolean airborne;

		Line(ServerLevel level, Vec3 anchor, double length, Hook hook, Beam beam, Vec3 last) {
			this.level = level;
			this.anchor = anchor;
			this.length = length;
			this.hook = hook;
			this.beam = beam;
			this.last = last;
		}
	}

	/** The line starts at this share of the distance to its anchor. */
	private static final double SLACK = 0.8;
	private static final double SHORTEST = 2.5;
	/** The most a line adds to a player's speed in one tick, in blocks a tick. */
	private static final double MAX_PULL = 0.3;
	/** The push along the swing a player gets from looking where they want to go. */
	private static final double PUSH = 0.035;
	private static final double MAX_SPEED = 1.9;
	private static final int MAX_TICKS = 400;
	/** Hanging still this long lets go. The game takes someone who hangs in the air for a flyer and kicks them. */
	private static final int STILL_TICKS = 40;
	/** How long after letting go a fall does no harm. */
	private static final int SAFE_TICKS = 100;

	private static final Map<UUID, Line> LINES = new HashMap<>();
	private static final Map<UUID, Integer> SAFE = new HashMap<>();

	private WebSwing() {
	}

	public static void init() {
		ServerTickEvents.END_SERVER_TICK.register(WebSwing::tick);
		ServerPlayerEvents.LEAVE.register(player -> {
			Line line = LINES.remove(player.getUUID());
			if (line != null) {
				line.beam.stop();
			}
			SAFE.remove(player.getUUID());
		});
	}

	/** Fires a line at the block the player looks at, in place of any they hang from. False when nothing was in reach and they had no line to let go of. */
	public static boolean fire(ServerPlayer player, Hook hook) {
		if (!(player.level() instanceof ServerLevel level)) {
			return false;
		}
		Vec3 eye = player.getEyePosition();
		Vec3 end = eye.add(player.getLookAngle().scale(hook.range()));
		BlockHitResult hit = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
		Line old = LINES.remove(player.getUUID());
		if (old != null) {
			old.beam.stop();
		}
		if (hit.getType() != HitResult.Type.BLOCK) {
			if (old != null) {
				letGo(player, player.position().subtract(old.last), old.hook);
				return true;
			}
			Txt.actionBar(player, "&7Nothing in reach to catch");
			return false;
		}
		Vec3 anchor = hit.getLocation();
		double length = Math.max(SHORTEST, anchor.distanceTo(body(player)) * SLACK);
		Beam beam = Beam.sustain(level, hand(player), anchor, new Beam.Options(0xF4F4F4, 0.05f, 0, false));
		LINES.put(player.getUUID(), new Line(level, anchor, length, hook, beam, player.position()));
		Sfx.play(level, player.position(), SoundEvents.FISHING_BOBBER_THROW, 1.0f, 1.5f);
		Sfx.burst(level, anchor, ParticleTypes.CLOUD, 5, 0.08);
		return true;
	}

	private static void tick(MinecraftServer server) {
		Iterator<Map.Entry<UUID, Line>> lines = LINES.entrySet().iterator();
		while (lines.hasNext()) {
			Map.Entry<UUID, Line> entry = lines.next();
			Line line = entry.getValue();
			ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
			if (player == null || !player.isAlive() || player.level() != line.level || !swing(player, line)) {
				line.beam.stop();
				lines.remove();
				if (player != null) {
					SAFE.put(player.getUUID(), SAFE_TICKS);
				}
			}
		}
		SAFE.entrySet().removeIf(entry -> {
			ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
			if (player == null || player.onGround() || entry.getValue() <= 0) {
				return true;
			}
			player.resetFallDistance();
			entry.setValue(entry.getValue() - 1);
			return false;
		});
	}

	/** One tick on the line. False when the player has let go of it or it has let go of them. */
	private static boolean swing(ServerPlayer player, Line line) {
		line.age++;
		Vec3 speed = player.position().subtract(line.last);
		line.last = player.position();
		player.resetFallDistance();
		if (player.isShiftKeyDown()) {
			letGo(player, speed, line.hook);
			return false;
		}
		Vec3 to = line.anchor.subtract(body(player));
		if (line.age > MAX_TICKS || to.length() > line.hook.range() * 1.5) {
			return false;
		}
		if (!player.onGround()) {
			line.airborne = true;
		} else if (line.airborne && line.age > 10) {
			return false;
		}
		line.still = speed.lengthSqr() < 0.0025 ? line.still + 1 : 0;
		if (line.still > STILL_TICKS) {
			return false;
		}
		Vec3 next = taut(speed, to, line.length, line.hook.pull(), player.getLookAngle());
		if (next != null) {
			send(player, next);
		}
		line.beam.aim(hand(player), line.anchor);
		return true;
	}

	/**
	 * The speed a taut line leaves a player with, or null while it is slack. What carried them away from the anchor
	 * is taken off, the line pulls them in by what it is stretched and they get a small push across it the way they
	 * look, which is how a swing is kept going.
	 */
	static Vec3 taut(Vec3 speed, Vec3 toAnchor, double length, double pull, Vec3 look) {
		double distance = toAnchor.length();
		if (distance <= length || distance < 0.01) {
			return null;
		}
		Vec3 along = toAnchor.scale(1 / distance);
		double away = -speed.dot(along);
		Vec3 next = away > 0 ? speed.add(along.scale(away)) : speed;
		next = next.add(along.scale(Math.min(MAX_PULL, (distance - length) * pull)));
		Vec3 across = look.subtract(along.scale(look.dot(along)));
		if (across.lengthSqr() > 1.0e-4) {
			next = next.add(across.normalize().scale(PUSH));
		}
		return capped(next);
	}

	private static Vec3 capped(Vec3 speed) {
		double length = speed.length();
		return length > MAX_SPEED ? speed.scale(MAX_SPEED / length) : speed;
	}

	private static void letGo(ServerPlayer player, Vec3 speed, Hook hook) {
		send(player, capped(speed.scale(hook.fling()).add(0, 0.25, 0)));
		SAFE.put(player.getUUID(), SAFE_TICKS);
		Sfx.play(player.level(), player.position(), SoundEvents.FISHING_BOBBER_RETRIEVE, 1.0f, 1.3f);
	}

	private static void send(ServerPlayer player, Vec3 speed) {
		player.setDeltaMovement(speed);
		player.connection.send(new ClientboundSetEntityMotionPacket(player));
	}

	private static Vec3 body(ServerPlayer player) {
		return player.position().add(0, player.getBbHeight() * 0.6, 0);
	}

	/** Where the line leaves the player: a little below the eyes and to their right. */
	private static Vec3 hand(ServerPlayer player) {
		double yaw = Math.toRadians(player.getYRot());
		return player.getEyePosition().add(-Math.cos(yaw) * 0.3, -0.4, -Math.sin(yaw) * 0.3);
	}
}
