package com.civilcraft.vfx;

import eu.pb4.polymer.virtualentity.api.elements.ItemDisplayElement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Display;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * A small display floating at the owner's shoulder. It is rebuilt whenever the owner's entity is replaced
 * (respawn, dimension change) and dropped when the owner logs out, so it needs no persistence.
 */
public final class Companion {
	public record Options(float scale, double side, double height, double behind) {
		// Over the shoulder and a little behind, below the eyes: others see it beside the player and it never sits in their own view.
		public static final Options DEFAULT = new Options(0.6f, 0.85, 1.35, 0.85);
	}

	private static final Map<UUID, Companion> ACTIVE = new HashMap<>();
	private static final List<Companion> ORDER = new ArrayList<>();
	/** The follow position is refreshed this often; the client glides between refreshes. */
	private static final int PERIOD = 3;
	private static final int GLIDE = 4;
	private static final double JUMP = 6;

	private final UUID owner;
	private final Options options;
	private ItemStack stack;
	private Scene scene;
	private ItemDisplayElement element;
	private ServerPlayer bound;
	private ServerLevel level;
	private Vec3 last = Vec3.ZERO;
	private int phase;
	private boolean stopped;

	private Companion(UUID owner, ItemStack stack, Options options) {
		this.owner = owner;
		this.stack = stack;
		this.options = options;
	}

	public static Companion follow(ServerPlayer player, ItemStack stack, Options options) {
		Companion old = ACTIVE.get(player.getUUID());
		if (old != null) {
			old.stop();
		}
		Companion c = new Companion(player.getUUID(), stack, options);
		ACTIVE.put(player.getUUID(), c);
		ORDER.add(c);
		c.rebuild(player);
		return c;
	}

	public static Companion follow(ServerPlayer player, ItemStack stack) {
		return follow(player, stack, Options.DEFAULT);
	}

	public void setItem(ItemStack stack) {
		this.stack = stack;
		if (element != null) {
			element.setItem(stack);
			scene.touch();
		}
	}

	public void stop() {
		stopped = true;
		if (scene != null) {
			scene.stop();
		}
		ACTIVE.remove(owner, this);
	}

	public Scene scene() {
		return scene;
	}

	static void remove(ServerPlayer player) {
		Companion c = ACTIVE.get(player.getUUID());
		if (c != null) {
			c.stop();
		}
	}

	static void tickAll(MinecraftServer server) {
		if (ORDER.isEmpty()) {
			return;
		}
		for (int i = ORDER.size() - 1; i >= 0; i--) {
			Companion c = ORDER.get(i);
			if (c.stopped) {
				ORDER.remove(i);
			} else {
				c.tick(server);
			}
		}
	}

	static void reset() {
		ACTIVE.clear();
		ORDER.clear();
	}

	private void tick(MinecraftServer server) {
		ServerPlayer player = server.getPlayerList().getPlayer(owner);
		if (player == null) {
			stop();
			return;
		}
		if (player != bound || player.level() != level || scene.isEnded()) {
			rebuild(player);
			return;
		}
		if (++phase % PERIOD == 0) {
			Vec3 target = target(player);
			boolean jump = target.distanceToSqr(last) > JUMP * JUMP;
			element.setTeleportDuration(jump ? 0 : GLIDE);
			element.setOverridePos(target);
			last = target;
			if (phase % (PERIOD * 4) == 0) {
				level.sendParticles(ParticleTypes.END_ROD, target.x, target.y, target.z, 1, 0.12, 0.12, 0.12, 0.005);
			}
		}
	}

	private void rebuild(ServerPlayer player) {
		if (scene != null) {
			scene.stop();
		}
		bound = player;
		level = player.level();
		last = target(player);
		scene = Scene.on(player).budget(SceneVfx.Kind.ESSENTIAL, 1);
		element = Displays.billboard(Displays.item(stack, Xf.identity().scale(options.scale())), Display.BillboardConstraints.VERTICAL);
		Displays.fullBright(element);
		element.setOverridePos(last);
		element.setTeleportDuration(GLIDE);
		scene.add(element);
		scene.start();
	}

	private Vec3 target(ServerPlayer player) {
		double yaw = Math.toRadians(player.getYRot());
		double bob = Math.sin(phase * 0.12) * 0.06;
		double rx = -Math.cos(yaw), rz = -Math.sin(yaw);
		double fx = -Math.sin(yaw), fz = Math.cos(yaw);
		return player.position().add(rx * options.side() - fx * options.behind(), options.height() + bob, rz * options.side() - fz * options.behind());
	}
}
