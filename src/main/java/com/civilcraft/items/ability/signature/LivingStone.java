package com.civilcraft.items.ability.signature;

import com.civilcraft.core.Ids;
import com.civilcraft.core.Tasks;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.items.ability.slayer.PlayerState;
import com.civilcraft.stats.PlayerStats;
import com.civilcraft.stats.Stat;
import com.civilcraft.vfx.Displays;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.Xf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** The Colossus Bulwark set: a second of standing still roots you in a shell of stone that hardens you and your allies. */
public final class LivingStone {
	public static final String SET = "colossus";

	private static final double SELF_DEFENSE = 0.25;
	private static final double ALLY_DEFENSE = 0.10;
	private static final double ALLY_RADIUS = 6;
	private static final double BREAK_DISTANCE = 0.3;
	private static final int WATCH_TICKS = 5;
	private static final int SHELL_PIECES = 8;
	private static final net.minecraft.resources.Identifier KNOCKBACK_ID = Ids.of("living_stone");

	private static final class Root {
		@Nullable Vec3 last;
		@Nullable Vec3 anchor;
		@Nullable Scene shell;
		Tasks.@Nullable Handle watcher;
	}

	private static final PlayerState<Root> ROOTS = PlayerState.of(Root::new, LivingStone::release);

	private LivingStone() {
	}

	public static void init() {
		PlayerStats.addSource((player, out) -> {
			if (isRooted(player)) {
				out.add(Stat.DEFENSE, out.get(Stat.DEFENSE) * SELF_DEFENSE);
			} else if (rootedAllyNear(player)) {
				out.add(Stat.DEFENSE, out.get(Stat.DEFENSE) * ALLY_DEFENSE);
			}
		});
	}

	/** Runs once a second for wearers: two samples in the same spot mean they stood still for a second. */
	public static void passive(ServerPlayer player) {
		Root root = ROOTS.get(player);
		if (root.anchor != null) {
			return;
		}
		Vec3 here = player.position();
		if (root.last != null && root.last.distanceToSqr(here) < 0.01 && player.onGround()) {
			take(player, root, here);
		}
		root.last = here;
	}

	public static boolean isRooted(ServerPlayer player) {
		Root root = ROOTS.peek(player.getUUID());
		return root != null && root.anchor != null;
	}

	private static boolean rootedAllyNear(ServerPlayer player) {
		for (var id : ROOTS.ids()) {
			Root root = ROOTS.peek(id);
			ServerPlayer other = Tasks.server().getPlayerList().getPlayer(id);
			if (root != null && root.anchor != null && other != null && other != player && Gear.friendly(other, player) && other.level() == player.level()
				&& other.position().distanceToSqr(player.position()) <= ALLY_RADIUS * ALLY_RADIUS) {
				return true;
			}
		}
		return false;
	}

	private static void take(ServerPlayer player, Root root, Vec3 here) {
		root.anchor = here;
		AttributeInstance resist = player.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
		if (resist != null) {
			resist.addOrUpdateTransientModifier(new AttributeModifier(KNOCKBACK_ID, 1.0, AttributeModifier.Operation.ADD_VALUE));
		}
		BlockState ground = player.level().getBlockState(player.blockPosition().below());
		if (!ground.isAir()) {
			root.shell = shell(player, ground);
		}
		root.watcher = Tasks.every(WATCH_TICKS, () -> {
			if (!player.isAlive() || player.hasDisconnected() || player.position().distanceToSqr(root.anchor) > BREAK_DISTANCE * BREAK_DISTANCE
				|| Gear.setForm(player, SET) == 0) {
				// The root is over, so the knockback immunity that came with it goes too.
				AttributeInstance held = player.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
				if (held != null) {
					held.removeModifier(KNOCKBACK_ID);
				}
				ROOTS.remove(player.getUUID());
			}
		});
	}

	/** Chunks of the terrain under the wearer's feet climb around their legs. */
	private static Scene shell(ServerPlayer player, BlockState ground) {
		Scene scene = Scene.on(player);
		for (int i = 0; i < SHELL_PIECES; i++) {
			double angle = Math.PI * 2 * i / SHELL_PIECES;
			boolean high = i % 2 == 0;
			scene.add(Displays.block(ground, Xf.at(Math.cos(angle) * 0.55, high ? 0.45 : 0.1, Math.sin(angle) * 0.55).scale(high ? 0.4f : 0.5f).rotY((float) Math.toDegrees(-angle) + 20 * i).centered()));
		}
		return scene.start();
	}

	private static void release(Root root) {
		if (root.watcher != null) {
			root.watcher.cancel();
		}
		if (root.shell != null) {
			root.shell.stop();
		}
		root.anchor = null;
	}
}
