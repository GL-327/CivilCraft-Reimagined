package com.civilcraft.drius;

import com.civilcraft.assistant.Rest;

import com.civilcraft.core.hud.ActionBar;
import com.civilcraft.core.text.Txt;
import com.civilcraft.mobs.Mobs;
import com.civilcraft.slayer.Quest;
import com.civilcraft.slayer.SlayerFamily;
import com.civilcraft.slayer.Slayers;
import com.civilcraft.vfx.Telegraph;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;

/** What Drius does for a wearer on a mission: calls a telegraphed hit a second early and lights the targets for them alone. */
final class Assist {
	private static final int WARN_TICKS = 20;
	private static final double RANGE = 24;
	private static final int GLOW_CAP = 24;
	/** Tag the tunnel run puts on the copies of players it spawns. */
	private static final String DOUBLE_TAG = "tunnel_double_";
	private static final int FLAGS_ID = 0;
	private static final int GLOWING = 1 << 6;

	private final Set<Telegraph> warned = new HashSet<>();
	private final Set<Integer> lit = new HashSet<>();

	/** One short call for each telegraph that will land on the wearer within a second. */
	void warnBoss(ServerPlayer player) {
		List<Telegraph> active = Telegraph.active(player.level());
		warned.retainAll(active);
		for (Telegraph telegraph : active) {
			int left = telegraph.ticksLeft();
			if (left <= 0 || left > WARN_TICKS || warned.contains(telegraph) || !telegraph.contains(player.position())) {
				continue;
			}
			warned.add(telegraph);
			String call = SafeSide.call(telegraph.shape(), player.getX(), player.getZ(), player.getYRot());
			if (call != null && Rest.awake(player)) {
				ActionBar.flash(player, Txt.of("&9Drius &8» &f" + call), 25);
			}
		}
	}

	/** Lights contract targets and run copies near the wearer. Only this player's client is told. */
	void glow(ServerPlayer player, boolean inRun) {
		Quest quest = Slayers.quest(player);
		SlayerFamily family = quest == null ? null : Slayers.family(quest.family);
		Set<Integer> now = new HashSet<>();
		List<Mob> targets = new ArrayList<>();
		if (family != null || inRun) {
			AABB box = player.getBoundingBox().inflate(RANGE);
			for (Mob mob : player.level().getEntitiesOfClass(Mob.class, box)) {
				boolean target = family != null && family.kill(mob, Mobs.profile(mob)) != null;
				boolean copy = inRun && mob.entityTags().stream().anyMatch(tag -> tag.startsWith(DOUBLE_TAG));
				if ((target || copy) && now.size() < GLOW_CAP) {
					now.add(mob.getId());
					targets.add(mob);
				}
			}
		}
		for (Mob mob : targets) {
			send(player, mob, true);
		}
		for (int id : lit) {
			if (!now.contains(id) && player.level().getEntity(id) instanceof Entity gone) {
				send(player, gone, false);
			}
		}
		lit.clear();
		lit.addAll(now);
	}

	/** Puts every entity back the way the server has it. */
	void clear(ServerPlayer player) {
		warned.clear();
		for (int id : lit) {
			if (player.level().getEntity(id) instanceof Entity gone) {
				send(player, gone, false);
			}
		}
		lit.clear();
	}

	/** Sends the shared flags byte of this entity with the glow bit set or not. The server's own copy is untouched. */
	private static void send(ServerPlayer player, Entity entity, boolean glow) {
		int flags = 0;
		flags |= entity.getRemainingFireTicks() > 0 ? 1 : 0;
		flags |= entity.isCrouching() ? 1 << 1 : 0;
		flags |= entity.isSprinting() ? 1 << 3 : 0;
		flags |= entity.isSwimming() ? 1 << 4 : 0;
		flags |= entity.isInvisible() ? 1 << 5 : 0;
		flags |= entity instanceof LivingEntity living && living.isFallFlying() ? 1 << 7 : 0;
		flags |= glow ? GLOWING : 0;
		player.connection.send(new ClientboundSetEntityDataPacket(entity.getId(), List.of(new SynchedEntityData.DataValue<>(FLAGS_ID, EntityDataSerializers.BYTE, (byte) flags))));
	}
}
