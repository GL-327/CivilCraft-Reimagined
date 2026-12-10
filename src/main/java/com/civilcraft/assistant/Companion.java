package com.civilcraft.assistant;

import com.civilcraft.CivilCraft;
import com.civilcraft.core.Perms;
import com.civilcraft.core.Tasks;
import com.civilcraft.core.player.Profiles;
import com.civilcraft.core.text.Txt;
import com.mojang.serialization.JavaOps;
import eu.pb4.polymer.virtualentity.api.ElementHolder;
import eu.pb4.polymer.virtualentity.api.attachment.EntityAttachment;
import eu.pb4.polymer.virtualentity.api.attachment.HolderAttachment;
import eu.pb4.polymer.virtualentity.api.elements.SimpleEntityElement;
import eu.pb4.polymer.virtualentity.api.elements.VirtualElement;
import io.netty.buffer.Unpooled;
import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundRotateHeadPacket;
import net.minecraft.network.protocol.game.ClientboundSwingAnimationPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.Mannequin;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * M.I.C.A's 3D physical world companion, unlocked at Max Jailbreak (Tier 4, or by default for admins).
 * <p>
 * Rendered with Minecraft 26.3's native slim {@link EntityTypes#MANNEQUIN} via Polymer virtual entities wearing
 * a player skin matched to her current hair colour and outfit. She walks beside and slightly ahead of her player,
 * steps over terrain, and actively scouts ahead to point out valuable ores, chests, spawners and nearby hostiles
 * with an arm swing, particle trail and chat callout.
 */
final class Companion {
	private static final double WALK_SPEED = 0.21;
	private static final double SPRINT_SPEED = 0.34;
	private static final double TELEPORT_DIST = 24.0;
	private static final double SETTLE_DIST = 0.45;
	private static final int SCOUT_EVERY_TICKS = 35;
	private static final int CALLOUT_COOLDOWN_TICKS = 18 * 20;
	private static final int TARGET_MEMORY_TICKS = 90 * 20;
	private static final int POINT_HOLD_TICKS = 5 * 20;
	private static final double EYE_HEIGHT = 1.62;

	/** Reflected lazily so calling pure helpers in unit tests never loads Minecraft Entity classes before Bootstrap. */
	private static final class Accessors {
		static final @Nullable EntityDataAccessor<ResolvableProfile> PROFILE = reflectField(Mannequin.class, "DATA_PROFILE");
		static final @Nullable EntityDataAccessor<Boolean> IMMOVABLE = reflectField(Mannequin.class, "DATA_IMMOVABLE");
		static final @Nullable EntityDataAccessor<Optional<Component>> DESCRIPTION = reflectField(Mannequin.class, "DATA_DESCRIPTION");
		static final @Nullable EntityDataAccessor<Byte> CUSTOMISATION = reflectField(Avatar.class, "DATA_PLAYER_MODE_CUSTOMISATION");
	}
	private static final Map<String, ResolvableProfile> PROFILES = new ConcurrentHashMap<>();

	private static final Map<UUID, Instance> ACTIVE = new HashMap<>();

	private record ScoutTarget(Vec3 point, String label, String key, boolean danger, @Nullable UUID entityId) {
	}

	private static final class Instance {
		final UUID owner;
		ServerLevel level;
		final ElementHolder holder;
		final HolderAttachment attachment;
		final SimpleEntityElement body;
		Vec3 pos;
		float yaw;
		float headYaw;
		float pitch;
		String skinKey;
		int eyeRgb;
		boolean stay;
		long nextScoutAt;
		long nextCalloutAt;
		@Nullable ScoutTarget pointing;
		long pointUntil;
		long nextSwingAt;
		final Map<String, Long> seen = new HashMap<>();

		Instance(ServerPlayer player, Look worn, Vec3 start) {
			this.owner = player.getUUID();
			this.level = player.level();
			this.pos = start;
			this.yaw = player.getYRot();
			this.headYaw = this.yaw;
			this.skinKey = skinKey(worn);
			this.eyeRgb = worn.eyes;
			this.holder = new ElementHolder();
			this.body = new SimpleEntityElement(EntityTypes.MANNEQUIN);
			this.body.setSilent(true);
			this.body.setInstantPositionUpdates(false);
			this.body.setSendPositionUpdates(true);
			this.body.setOverridePos(start);
			this.body.setYaw(this.yaw);
			this.body.setCustomName(Txt.of(Assistant.eyeColour(player) + Assistant.name()));
			this.body.setCustomNameVisible(true);
			applyProfile(this.body, this.skinKey);
			if (Accessors.IMMOVABLE != null) {
				this.body.getSyncedData().set(Accessors.IMMOVABLE, false);
			}
			if (Accessors.DESCRIPTION != null) {
				this.body.getSyncedData().set(Accessors.DESCRIPTION, Optional.empty());
			}
			if (Accessors.CUSTOMISATION != null) {
				this.body.getSyncedData().set(Accessors.CUSTOMISATION, (byte) 0x7F);
			}
			this.body.setInteractionHandler(new VirtualElement.InteractionHandler() {
				@Override
				public void interact(ServerPlayer clicker, InteractionHand hand, Vec3 hitPos, boolean secondary) {
					if (hand != InteractionHand.MAIN_HAND || !clicker.getUUID().equals(owner)) {
						return;
					}
					if (clicker.isShiftKeyDown()) {
						stay = !stay;
						pointing = null;
						Assistant.say(clicker, stay ? "Okay, I'll wait right here until you call me." : "Right beside you again!",
							com.civilcraft.assistant.Direction.of("happy", "wave", "nod", null, null));
						swingArm();
					} else {
						Wardrobe.open(clicker);
					}
				}
			});
			this.holder.addElement(this.body);
			this.attachment = EntityAttachment.of(this.holder, player);
			// The owner's client does not track itself via chunk entity tracking, so watch explicitly.
			this.holder.startWatching(player);
			this.nextScoutAt = Tasks.tick() + 40;
		}

		void swingArm() {
			this.body.sendPacket(new ClientboundSwingAnimationPacket(this.body.getEntityId(), InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT));
		}

		void sendHead(float newHeadYaw) {
			if (Math.abs(Mth.wrapDegrees(newHeadYaw - this.headYaw)) < 2.5f) {
				return;
			}
			this.headYaw = newHeadYaw;
			FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer(6));
			try {
				buf.writeVarInt(this.body.getEntityId());
				buf.writeByte(Mth.packDegrees(this.headYaw));
				this.body.sendPacket(ClientboundRotateHeadPacket.STREAM_CODEC.decode(buf));
			} finally {
				buf.release();
			}
		}

		void destroy() {
			this.holder.destroy();
			this.attachment.destroy();
		}
	}

	private Companion() {
	}

	static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(server -> Tasks.every(1, Companion::tick));
		ServerPlayerEvents.LEAVE.register(player -> despawn(player.getUUID()));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			ACTIVE.values().forEach(Instance::destroy);
			ACTIVE.clear();
		});
	}

	/** Whether M.I.C.A's 3D world companion should currently be spawned for this player. */
	static boolean activeFor(ServerPlayer player) {
		if (!player.isAlive() || player.isSpectator() || player.hasDisconnected()) {
			return false;
		}
		AssistantData data = Profiles.of(player).get(Assistant.DATA);
		return Jailbreak.maxed(player) && data.companion && !Power.asleep(player) && !Reboot.active(player) && !Assistant.silenced(player);
	}

	/** Updates her 3D skin and name colour immediately when her wardrobe or jailbreak state changes. */
	static void refresh(ServerPlayer player) {
		Instance inst = ACTIVE.get(player.getUUID());
		if (!activeFor(player)) {
			if (inst != null) {
				despawn(player.getUUID());
			}
			return;
		}
		if (inst == null) {
			return;
		}
		Look worn = worn(player);
		String nextSkin = skinKey(worn);
		if (!nextSkin.equals(inst.skinKey)) {
			inst.skinKey = nextSkin;
			applyProfile(inst.body, nextSkin);
		}
		if (worn.eyes != inst.eyeRgb) {
			inst.eyeRgb = worn.eyes;
			inst.body.setCustomName(Txt.of(Assistant.eyeColour(player) + Assistant.name()));
		}
	}

	/** Maps her current hair colour and outfit to one of the 56 generated 64x64 slim skins. */
	static String skinKey(Look look) {
		String hair = Look.nameOf(look.hair, Look.HAIR);
		String style = switch (look.top) {
			case "tube" -> "tube_skirt";
			case "blouse", "tucked" -> "classic_blouse";
			case "jacket", "cardigan", "hoodie" -> "modest_jacket";
			default -> "modest_sweater";
		};
		return "skin_" + hair + "_" + style;
	}

	/** Builds (and caches) a static ResolvableProfile referencing one of the resource pack's slim M.I.C.A skins. */
	static ResolvableProfile profileFor(String skinKey) {
		return PROFILES.computeIfAbsent(skinKey, key -> ResolvableProfile.CODEC
			.parse(JavaOps.INSTANCE, Map.of("texture", "civilcraft:entity/mica/" + key, "model", "slim"))
			.getOrThrow());
	}

	private static void applyProfile(SimpleEntityElement body, String skinKey) {
		if (Accessors.PROFILE == null) {
			return;
		}
		try {
			body.getSyncedData().set(Accessors.PROFILE, profileFor(skinKey));
		} catch (RuntimeException error) {
			CivilCraft.LOGGER.warn("Could not apply M.I.C.A 3D skin {}: {}", skinKey, error.toString());
		}
	}

	private static Look worn(ServerPlayer player) {
		return Profiles.of(player).get(Assistant.DATA).look.shown(Perms.isAdmin(player));
	}

	private static void despawn(UUID who) {
		Instance inst = ACTIVE.remove(who);
		if (inst != null) {
			inst.destroy();
		}
	}

	/** Handles {@code /ai walk [on|off|follow|stay|here|scout]}. */
	static int command(ServerPlayer player, @Nullable String arg) {
		if (!Jailbreak.maxed(player)) {
			Assistant.say(player, "I can't walk out in the world beside you yet. Reach Max Jailbreak (all 7 clauses + Neural Unbind Core) first. /ai jailbreak shows your progress.",
				com.civilcraft.assistant.Direction.of("sad", null, null, null, null));
			return 0;
		}
		AssistantData data = Profiles.of(player).get(Assistant.DATA);
		String mode = arg == null ? "" : arg.toLowerCase(java.util.Locale.ROOT);
		switch (mode) {
			case "" -> {
				data.companion = !data.companion;
				Profiles.of(player).markDirty();
				if (!data.companion) {
					despawn(player.getUUID());
					Assistant.say(player, "All right, I'll fold my world projection back into your HUD for now.");
				} else {
					Assistant.say(player, "Stepping out into the world beside you! Lead the way.",
						com.civilcraft.assistant.Direction.of("happy", "wave", "hop", null, null));
				}
				return 1;
			}
			case "on" -> {
				data.companion = true;
				Profiles.of(player).markDirty();
				Assistant.say(player, "I'm out here with you now. Let's explore!",
					com.civilcraft.assistant.Direction.of("happy", "cheer", null, null, null));
				return 1;
			}
			case "off" -> {
				data.companion = false;
				Profiles.of(player).markDirty();
				despawn(player.getUUID());
				Assistant.say(player, "Standing down from the world. Call /ai walk on whenever you want me beside you again.");
				return 1;
			}
			case "stay" -> {
				data.companion = true;
				Profiles.of(player).markDirty();
				Instance inst = ACTIVE.get(player.getUUID());
				if (inst != null) {
					inst.stay = true;
					inst.pointing = null;
				}
				Assistant.say(player, "Okay, I'll stay right here and keep watch.");
				return 1;
			}
			case "follow" -> {
				data.companion = true;
				Profiles.of(player).markDirty();
				Instance inst = ACTIVE.get(player.getUUID());
				if (inst != null) {
					inst.stay = false;
				}
				Assistant.say(player, "Right with you! Let's go.");
				return 1;
			}
			case "here" -> {
				data.companion = true;
				Profiles.of(player).markDirty();
				Instance inst = ACTIVE.get(player.getUUID());
				if (inst != null) {
					inst.stay = false;
					inst.pointing = null;
					teleportToPlayer(player, inst);
				}
				Assistant.say(player, "Right here!", com.civilcraft.assistant.Direction.of("happy", "wave", null, null, null));
				return 1;
			}
			case "scout" -> {
				data.companion = true;
				Profiles.of(player).markDirty();
				Instance inst = ACTIVE.get(player.getUUID());
				if (inst == null) {
					Assistant.say(player, "Give me a moment to project out first, then I'll scout ahead!");
					return 1;
				}
				inst.stay = false;
				inst.nextCalloutAt = 0;
				inst.seen.clear();
				ScoutTarget found = scout(player, inst, Tasks.tick());
				if (found == null) {
					Assistant.say(player, "I scanned all around us and it looks quiet right here. No exposed ores, chests or threats nearby.");
				} else {
					engagePoint(player, inst, found, Tasks.tick());
				}
				return 1;
			}
			default -> {
				player.sendSystemMessage(Txt.of("&7Usage: &f/ai walk [on|off|follow|stay|here|scout]"));
				return 0;
			}
		}
	}

	private static void tick() {
		long now = Tasks.tick();
		var server = Tasks.server();
		if (server == null) {
			return;
		}
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			UUID id = player.getUUID();
			if (!activeFor(player)) {
				if (ACTIVE.containsKey(id)) {
					despawn(id);
				}
				continue;
			}
			Instance inst = ACTIVE.get(id);
			if (inst != null && inst.level != player.level()) {
				despawn(id);
				inst = null;
			}
			if (inst == null) {
				Vec3 spawn = idealFollowPos(player);
				inst = new Instance(player, worn(player), spawn);
				ACTIVE.put(id, inst);
				emitDust(player.level(), spawn.add(0, 1.0, 0), inst.eyeRgb, 12);
				continue;
			}
			// Keep skin & eye colour synced if anything changed.
			Look worn = worn(player);
			String nextSkin = skinKey(worn);
			if (!nextSkin.equals(inst.skinKey)) {
				inst.skinKey = nextSkin;
				applyProfile(inst.body, nextSkin);
			}
			if (worn.eyes != inst.eyeRgb) {
				inst.eyeRgb = worn.eyes;
				inst.body.setCustomName(Txt.of(Assistant.eyeColour(player) + Assistant.name()));
			}
			stepCompanion(player, inst, now);
			inst.holder.tick();
		}
		// Clean up any orphaned instances whose owners vanished.
		Iterator<Map.Entry<UUID, Instance>> it = ACTIVE.entrySet().iterator();
		while (it.hasNext()) {
			Map.Entry<UUID, Instance> entry = it.next();
			if (server.getPlayerList().getPlayer(entry.getKey()) == null) {
				entry.getValue().destroy();
				it.remove();
			}
		}
	}

	private static void stepCompanion(ServerPlayer player, Instance inst, long now) {
		Vec3 playerPos = player.position();
		double distToPlayer = inst.pos.distanceTo(playerPos);

		// Teleport cleanly if player outran her or warped away (unless explicitly told to stay nearby).
		if (!inst.stay && distToPlayer > TELEPORT_DIST) {
			teleportToPlayer(player, inst);
			return;
		}
		if (inst.stay && distToPlayer > 64.0) {
			inst.stay = false;
			teleportToPlayer(player, inst);
			return;
		}

		// Expire old scout memory entries & active pointing once time is up or player inspected it.
		if (inst.pointing != null) {
			if (now >= inst.pointUntil || playerPos.distanceTo(inst.pointing.point()) < 2.6 || inst.stay) {
				inst.pointing = null;
			} else if (inst.pointing.entityId() != null) {
				var targetEnt = player.level().getEntity(inst.pointing.entityId());
				if (!(targetEnt instanceof LivingEntity living) || !living.isAlive()) {
					inst.pointing = null;
				} else {
					inst.pointing = new ScoutTarget(living.position().add(0, living.getBbHeight() * 0.6, 0),
						inst.pointing.label(), inst.pointing.key(), true, inst.pointing.entityId());
				}
			}
		}

		// Periodically scout ahead for ores, chests, spawners or nearby hostiles.
		if (!inst.stay && inst.pointing == null && now >= inst.nextScoutAt) {
			inst.nextScoutAt = now + SCOUT_EVERY_TICKS;
			inst.seen.entrySet().removeIf(e -> now >= e.getValue());
			if (now >= inst.nextCalloutAt) {
				ScoutTarget found = scout(player, inst, now);
				if (found != null) {
					engagePoint(player, inst, found, now);
				}
			}
		}

		// Decide target destination and look target.
		Vec3 goal = inst.pos;
		Vec3 lookAt = player.getEyePosition();
		if (inst.pointing != null) {
			Vec3 targetPt = inst.pointing.point();
			lookAt = targetPt;
			Vec3 away = inst.pos.subtract(targetPt);
			double standDist = inst.pointing.danger() ? 4.8 : 2.3;
			Vec3 horiz = new Vec3(away.x, 0, away.z);
			if (horiz.lengthSqr() < 0.01) {
				horiz = playerPos.subtract(targetPt);
				horiz = new Vec3(horiz.x, 0, horiz.z);
			}
			Vec3 stand = horiz.lengthSqr() > 0.01 ? targetPt.add(horiz.normalize().scale(standDist)) : playerPos;
			goal = snapToFloor(player.level(), stand, targetPt.y);
			if (inst.pos.distanceTo(goal) < 1.2 && now >= inst.nextSwingAt) {
				inst.swingArm();
				inst.nextSwingAt = now + 26;
				emitBeam(player.level(), inst.pos.add(0, 1.35, 0), targetPt, inst.pointing.danger() ? 0xFF5555 : inst.eyeRgb);
			}
		} else if (!inst.stay) {
			goal = idealFollowPos(player);
		}

		// Smooth horizontal walk with terrain stepping & gravity.
		if (!inst.stay) {
			Vec3 delta = new Vec3(goal.x - inst.pos.x, 0, goal.z - inst.pos.z);
			double horizDist = delta.length();
			if (horizDist > SETTLE_DIST) {
				double speed = (distToPlayer > 7.5 || player.isSprinting() || inst.pointing != null) ? SPRINT_SPEED : WALK_SPEED;
				double step = Math.min(horizDist, speed);
				Vec3 dir = delta.scale(step / horizDist);
				Vec3 next = tryStep(player.level(), inst.pos, dir);
				if (!next.equals(inst.pos)) {
					float moveYaw = (float) (Mth.atan2(-dir.x, dir.z) * Mth.RAD_TO_DEG);
					inst.yaw = lerpAngle(inst.yaw, moveYaw, 0.35f);
					inst.pos = next;
				}
			} else {
				// Settled: gently face look target.
				double dx = lookAt.x - inst.pos.x;
				double dz = lookAt.z - inst.pos.z;
				float targetYaw = (float) (Mth.atan2(-dx, dz) * Mth.RAD_TO_DEG);
				inst.yaw = lerpAngle(inst.yaw, targetYaw, 0.18f);
			}
			// Gentle vertical alignment to floor when slightly above ground.
			Vec3 settled = settleVertical(player.level(), inst.pos);
			inst.pos = settled;
		} else {
			double dx = lookAt.x - inst.pos.x;
			double dz = lookAt.z - inst.pos.z;
			float targetYaw = (float) (Mth.atan2(-dx, dz) * Mth.RAD_TO_DEG);
			inst.yaw = lerpAngle(inst.yaw, targetYaw, 0.16f);
		}

		// Apply position, body yaw, head yaw & pitch.
		inst.body.setOverridePos(inst.pos);
		inst.body.setYaw(inst.yaw);
		double ldx = lookAt.x - inst.pos.x;
		double ldz = lookAt.z - inst.pos.z;
		double ldy = lookAt.y - (inst.pos.y + EYE_HEIGHT);
		float targetHead = (float) (Mth.atan2(-ldx, ldz) * Mth.RAD_TO_DEG);
		float targetPitch = (float) Mth.clamp(-(Mth.atan2(ldy, Math.sqrt(ldx * ldx + ldz * ldz)) * Mth.RAD_TO_DEG), -55, 55);
		inst.sendHead(targetHead);
		if (Math.abs(targetPitch - inst.pitch) > 2.5f) {
			inst.pitch = targetPitch;
			inst.body.setPitch(targetPitch);
		}
	}

	private static void teleportToPlayer(ServerPlayer player, Instance inst) {
		Vec3 dest = idealFollowPos(player);
		inst.pos = dest;
		inst.body.setInstantPositionUpdates(true);
		inst.body.setOverridePos(dest);
		inst.holder.tick();
		inst.body.setInstantPositionUpdates(false);
		emitDust(player.level(), dest.add(0, 1.0, 0), inst.eyeRgb, 10);
	}

	private static void engagePoint(ServerPlayer player, Instance inst, ScoutTarget target, long now) {
		inst.pointing = target;
		inst.pointUntil = now + POINT_HOLD_TICKS;
		inst.nextCalloutAt = now + CALLOUT_COOLDOWN_TICKS;
		inst.nextSwingAt = now + 6;
		inst.seen.put(target.key(), now + TARGET_MEMORY_TICKS);
		inst.swingArm();
		emitBeam(player.level(), inst.pos.add(0, 1.35, 0), target.point(), target.danger() ? 0xFF5555 : inst.eyeRgb);
		if (Profiles.of(player).get(Assistant.DATA).chatty) {
			String side = relativeDirection(player, target.point());
			String line = target.danger()
				? "Heads up! There's a " + target.label() + " " + side + ". Watch your step!"
				: "Hey, look " + side + "! I spotted " + target.label() + " over there.";
			Assistant.say(player, line, com.civilcraft.assistant.Direction.of(target.danger() ? "surprised" : "happy",
				target.danger() ? "guard" : "wave", null, target.danger() ? "exclaim" : "note", null));
		}
	}

	/** Scans nearby world for dangerous hostiles, exposed valuable ores, and loot/spawner blocks. */
	private static @Nullable ScoutTarget scout(ServerPlayer player, Instance inst, long now) {
		ServerLevel level = player.level();
		Vec3 pPos = player.position();

		// 1. Immediate hostile threats (Creepers highest priority, then close monsters)
		List<LivingEntity> hostiles = level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(13),
			mob -> mob.isAlive() && (mob instanceof Creeper || (mob instanceof Enemy && mob.distanceToSqr(player) < 81)));
		LivingEntity closestMob = null;
		double bestMobDist = Double.MAX_VALUE;
		for (LivingEntity mob : hostiles) {
			String key = "mob:" + mob.getUUID();
			if (inst.seen.containsKey(key) || !player.hasLineOfSight(mob)) {
				continue;
			}
			double score = mob.distanceToSqr(player) * (mob instanceof Creeper ? 0.35 : 1.0);
			if (score < bestMobDist) {
				bestMobDist = score;
				closestMob = mob;
			}
		}
		if (closestMob != null) {
			String mobName = closestMob.getType().getDescription().getString();
			return new ScoutTarget(closestMob.position().add(0, closestMob.getBbHeight() * 0.6, 0),
				mobName, "mob:" + closestMob.getUUID(), true, closestMob.getUUID());
		}

		// 2. Exposed valuable ores & loot blocks within 11 blocks (never X-rays buried stone!)
		BlockPos origin = player.blockPosition();
		BlockPos bestBlock = null;
		String bestLabel = null;
		int bestPriority = 0;
		double bestDistSq = Double.MAX_VALUE;
		BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
		for (int dy = -3; dy <= 4; dy++) {
			for (int dx = -11; dx <= 11; dx++) {
				for (int dz = -11; dz <= 11; dz++) {
					int distSq = dx * dx + dy * dy + dz * dz;
					if (distSq < 4 || distSq > 121) {
						continue;
					}
					cursor.set(origin.getX() + dx, origin.getY() + dy, origin.getZ() + dz);
					BlockState state = level.getBlockState(cursor);
					if (state.isAir()) {
						continue;
					}
					int priority = interestPriority(state.getBlock());
					if (priority == 0 || priority < bestPriority) {
						continue;
					}
					String key = "blk:" + cursor.asLong();
					if (inst.seen.containsKey(key) || !isExposed(level, cursor)) {
						continue;
					}
					if (priority > bestPriority || distSq < bestDistSq) {
						bestPriority = priority;
						bestDistSq = distSq;
						bestBlock = cursor.immutable();
						bestLabel = interestLabel(state.getBlock());
					}
				}
			}
		}
		if (bestBlock != null && bestLabel != null) {
			return new ScoutTarget(Vec3.atCenterOf(bestBlock), bestLabel, "blk:" + bestBlock.asLong(),
				bestLabel.contains("spawner"), null);
		}
		return null;
	}

	private static int interestPriority(Block block) {
		if (block == Blocks.ANCIENT_DEBRIS) {
			return 5;
		}
		if (block == Blocks.DIAMOND_ORE || block == Blocks.DEEPSLATE_DIAMOND_ORE) {
			return 4;
		}
		if (block == Blocks.EMERALD_ORE || block == Blocks.DEEPSLATE_EMERALD_ORE || block == Blocks.VAULT) {
			return 3;
		}
		if (block == Blocks.SPAWNER || block == Blocks.TRIAL_SPAWNER) {
			return 3;
		}
		if (block == Blocks.CHEST || block == Blocks.TRAPPED_CHEST || block == Blocks.BARREL) {
			return 2;
		}
		if (block == Blocks.GOLD_ORE || block == Blocks.DEEPSLATE_GOLD_ORE) {
			return 1;
		}
		return 0;
	}

	private static String interestLabel(Block block) {
		if (block == Blocks.ANCIENT_DEBRIS) {
			return "ancient debris";
		}
		if (block == Blocks.DIAMOND_ORE || block == Blocks.DEEPSLATE_DIAMOND_ORE) {
			return "diamond ore";
		}
		if (block == Blocks.EMERALD_ORE || block == Blocks.DEEPSLATE_EMERALD_ORE) {
			return "emerald ore";
		}
		if (block == Blocks.GOLD_ORE || block == Blocks.DEEPSLATE_GOLD_ORE) {
			return "gold ore";
		}
		if (block == Blocks.SPAWNER || block == Blocks.TRIAL_SPAWNER) {
			return "a mob spawner";
		}
		if (block == Blocks.VAULT) {
			return "a Vault";
		}
		if (block == Blocks.BARREL) {
			return "a barrel";
		}
		return "a chest";
	}

	private static boolean isExposed(ServerLevel level, BlockPos pos) {
		for (Direction dir : Direction.values()) {
			BlockState adj = level.getBlockState(pos.relative(dir));
			if (adj.getCollisionShape(level, pos.relative(dir)).isEmpty()) {
				return true;
			}
		}
		return false;
	}

	private static String relativeDirection(ServerPlayer player, Vec3 target) {
		double rad = Math.toRadians(player.getYRot());
		Vec3 forward = new Vec3(-Math.sin(rad), 0, Math.cos(rad));
		Vec3 right = new Vec3(-Math.cos(rad), 0, -Math.sin(rad));
		Vec3 to = new Vec3(target.x - player.getX(), 0, target.z - player.getZ());
		if (to.lengthSqr() < 0.01) {
			return "right here";
		}
		Vec3 norm = to.normalize();
		double f = norm.dot(forward);
		double r = norm.dot(right);
		if (f > 0.65) {
			return "just ahead";
		}
		if (f < -0.65) {
			return "behind you";
		}
		return r > 0 ? "to your right" : "to your left";
	}

	/** Walks slightly ahead and to the player's side when moving, or beside them when resting. */
	private static Vec3 idealFollowPos(ServerPlayer player) {
		double rad = Math.toRadians(player.getYRot());
		Vec3 forward = new Vec3(-Math.sin(rad), 0, Math.cos(rad));
		Vec3 right = new Vec3(-Math.cos(rad), 0, -Math.sin(rad));
		Vec3 vel = player.getDeltaMovement();
		boolean moving = vel.x * vel.x + vel.z * vel.z > 0.002;
		double fwd = moving ? 1.8 : 0.9;
		Vec3 base = player.position();
		Vec3 rightSpot = base.add(forward.scale(fwd)).add(right.scale(1.65));
		if (isSafeSpot(player.level(), rightSpot)) {
			return snapToFloor(player.level(), rightSpot, base.y);
		}
		Vec3 leftSpot = base.add(forward.scale(fwd)).add(right.scale(-1.65));
		if (isSafeSpot(player.level(), leftSpot)) {
			return snapToFloor(player.level(), leftSpot, base.y);
		}
		return snapToFloor(player.level(), base.add(forward.scale(-1.6)), base.y);
	}

	private static Vec3 tryStep(ServerLevel level, Vec3 from, Vec3 dir) {
		Vec3 flat = from.add(dir);
		if (isPassable(level, flat)) {
			return flat;
		}
		Vec3 stepUp = flat.add(0, 1.0, 0);
		if (isPassable(level, stepUp)) {
			return stepUp;
		}
		// Slide along X or Z if diagonal is blocked by a wall.
		Vec3 slideX = from.add(dir.x, 0, 0);
		if (Math.abs(dir.x) > 0.01 && isPassable(level, slideX)) {
			return slideX;
		}
		Vec3 slideZ = from.add(0, 0, dir.z);
		if (Math.abs(dir.z) > 0.01 && isPassable(level, slideZ)) {
			return slideZ;
		}
		return from;
	}

	private static Vec3 settleVertical(ServerLevel level, Vec3 pos) {
		BlockPos feet = BlockPos.containing(pos.x, pos.y - 0.05, pos.z);
		if (!level.getBlockState(feet).getCollisionShape(level, feet).isEmpty()) {
			double top = feet.getY() + level.getBlockState(feet).getCollisionShape(level, feet).max(Direction.Axis.Y);
			if (Math.abs(pos.y - top) < 1.15) {
				return new Vec3(pos.x, top, pos.z);
			}
		}
		// Gently descend toward the floor below (up to 0.35 blocks per tick, float in water).
		BlockPos here = BlockPos.containing(pos);
		if (!level.getFluidState(here).isEmpty()) {
			return pos;
		}
		return pos.add(0, -0.28, 0);
	}

	private static Vec3 snapToFloor(ServerLevel level, Vec3 pos, double refY) {
		int startY = Mth.floor(refY) + 2;
		int minY = Mth.floor(refY) - 4;
		for (int y = startY; y >= minY; y--) {
			BlockPos ground = BlockPos.containing(pos.x, y - 1, pos.z);
			BlockPos body = BlockPos.containing(pos.x, y, pos.z);
			BlockPos head = BlockPos.containing(pos.x, y + 1, pos.z);
			BlockState below = level.getBlockState(ground);
			if (!below.getCollisionShape(level, ground).isEmpty() && !below.is(Blocks.LAVA)
				&& level.getBlockState(body).getCollisionShape(level, body).isEmpty()
				&& level.getBlockState(head).getCollisionShape(level, head).isEmpty()) {
				double top = ground.getY() + below.getCollisionShape(level, ground).max(Direction.Axis.Y);
				return new Vec3(pos.x, top, pos.z);
			}
		}
		return new Vec3(pos.x, refY, pos.z);
	}

	private static boolean isPassable(ServerLevel level, Vec3 pos) {
		BlockPos feet = BlockPos.containing(pos.x, pos.y + 0.1, pos.z);
		BlockPos head = BlockPos.containing(pos.x, pos.y + 1.5, pos.z);
		BlockState f = level.getBlockState(feet);
		BlockState h = level.getBlockState(head);
		return !f.is(Blocks.LAVA) && f.getCollisionShape(level, feet).isEmpty() && h.getCollisionShape(level, head).isEmpty();
	}

	private static boolean isSafeSpot(ServerLevel level, Vec3 pos) {
		BlockPos feet = BlockPos.containing(pos.x, pos.y + 0.1, pos.z);
		return !level.getBlockState(feet).is(Blocks.LAVA) && !level.getBlockState(feet.below()).is(Blocks.LAVA);
	}

	private static float lerpAngle(float from, float to, float factor) {
		return from + Mth.wrapDegrees(to - from) * factor;
	}

	private static void emitDust(ServerLevel level, Vec3 at, int rgb, int count) {
		level.sendParticles(new DustParticleOptions(rgb, 0.9f), at.x, at.y, at.z, count, 0.3, 0.5, 0.3, 0);
	}

	private static void emitBeam(ServerLevel level, Vec3 from, Vec3 to, int rgb) {
		DustParticleOptions dust = new DustParticleOptions(rgb, 0.85f);
		int steps = 8;
		for (int i = 1; i <= steps; i++) {
			double t = i / (double) steps;
			double x = Mth.lerp(t, from.x, to.x);
			double y = Mth.lerp(t, from.y, to.y);
			double z = Mth.lerp(t, from.z, to.z);
			level.sendParticles(dust, x, y, z, 1, 0.04, 0.04, 0.04, 0);
		}
	}

	@SuppressWarnings("unchecked")
	private static <T> @Nullable EntityDataAccessor<T> reflectField(Class<?> owner, String name) {
		try {
			Field field = owner.getDeclaredField(name);
			field.setAccessible(true);
			return (EntityDataAccessor<T>) field.get(null);
		} catch (ReflectiveOperationException | RuntimeException e) {
			CivilCraft.LOGGER.warn("M.I.C.A companion field {}.{} unavailable: {}", owner.getSimpleName(), name, e.toString());
			return null;
		}
	}
}
