package com.civilcraft.core.combat;

import com.civilcraft.CivilCraft;
import com.civilcraft.core.Tasks;
import com.civilcraft.core.data.JsonStore;
import com.civilcraft.core.text.Txt;
import com.civilcraft.world.copies.Runs;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.Mannequin;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.Vec3;

/**
 * Leaving in a fight. A player who disconnects in combat leaves a body where they stood for a minute. If it is killed, what they
 * carried falls there and they die the moment they next log in. If it is not, it goes and they keep everything.
 */
public final class CombatLog {
	private static final int STAND_TICKS = 60 * 20;
	private static final int PIN_TICKS = 2;
	private static final int LINE_RANGE = 48;
	private static final String TAG = "civilcraft_combat_body";
	private static final EquipmentSlot[] WORN = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND};

	/** A body standing, and what its owner had on them when they left. */
	private static final class Body {
		final UUID owner;
		final String name;
		final Mannequin entity;
		final Vec3 origin;
		final float yaw;
		final long expires;
		final List<ItemStack> carried;
		boolean done;

		Body(UUID owner, String name, Mannequin entity, Vec3 origin, float yaw, long expires, List<ItemStack> carried) {
			this.owner = owner;
			this.name = name;
			this.entity = entity;
			this.origin = origin;
			this.yaw = yaw;
			this.expires = expires;
			this.carried = carried;
		}
	}

	private static final JsonStore<Away.State> STORE = JsonStore.open("combat_log.json", Away.State.class, Away.State::new);
	private static final Map<UUID, Body> BODIES = new HashMap<>();
	private static boolean stopping;

	private CombatLog() {
	}

	public static void init() {
		ServerPlayerEvents.LEAVE.register(CombatLog::left);
		ServerPlayerEvents.JOIN.register(CombatLog::joined);
		// A body is hit under the same rules as its owner: no player may hurt it where they could not fight its owner.
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
			Body body = bodyOf(entity);
			return body == null || !(source.getEntity() instanceof ServerPlayer attacker)
				|| com.civilcraft.world.protect.Protection.allowPvpAt(attacker, (ServerLevel) entity.level(), entity.blockPosition());
		});
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			Body body = bodyOf(entity);
			if (body != null && !body.done) {
				killed(body, source);
			}
		});
		// A body never goes into the world save. One that does anyway, through a crash or a chunk, is taken out when it loads.
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (entity.entityTags().contains(TAG) && bodyOf(entity) == null) {
				entity.discard();
			}
		});
		ServerEntityEvents.ENTITY_UNLOAD.register((entity, level) -> {
			Body body = bodyOf(entity);
			if (body != null && !body.done && entity.getRemovalReason() == Entity.RemovalReason.UNLOADED_TO_CHUNK) {
				gone(body);
			}
		});
		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			stopping = false;
			Tasks.every(PIN_TICKS, CombatLog::tick);
		});
		// Stopping takes the players off one by one, and none of them has left a fight. Whoever stands is gone before that.
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
			stopping = true;
			for (Body body : List.copyOf(BODIES.values())) {
				gone(body);
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> BODIES.clear());
	}

	private static Body bodyOf(Entity entity) {
		if (!(entity instanceof Mannequin) || !entity.entityTags().contains(TAG)) {
			return null;
		}
		for (Body body : BODIES.values()) {
			if (body.entity == entity) {
				return body;
			}
		}
		return null;
	}

	private static void left(ServerPlayer player) {
		if (!CombatTag.clear(player) || stopping || !player.isAlive() || player.isCreative() || player.isSpectator() || Runs.on(player)) {
			return;
		}
		ServerLevel level = player.level();
		String name = player.getPlainTextName();
		List<ItemStack> carried = new ArrayList<>();
		for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
			ItemStack stack = player.getInventory().getItem(slot);
			if (!stack.isEmpty()) {
				carried.add(stack.copy());
			}
		}
		Mannequin entity = spawn(level, player, name);
		if (entity == null) {
			return;
		}
		Body old = BODIES.put(player.getUUID(), new Body(player.getUUID(), name, entity, player.position(), player.getYRot(), Tasks.tick() + STAND_TICKS, carried));
		if (old != null) {
			old.done = true;
			old.entity.discard();
		}
		level.addFreshEntity(entity);
		for (ServerPlayer near : level.players()) {
			if (near != player && near.distanceToSqr(player) <= LINE_RANGE * LINE_RANGE) {
				Txt.send(near, "&7" + name + " dropped off the network. The chip is holding their body where it stood.");
			}
		}
	}

	private static Mannequin spawn(ServerLevel level, ServerPlayer player, String name) {
		CompoundTag tag = new CompoundTag();
		ListTag pos = new ListTag();
		pos.add(DoubleTag.valueOf(player.getX()));
		pos.add(DoubleTag.valueOf(player.getY()));
		pos.add(DoubleTag.valueOf(player.getZ()));
		tag.put("Pos", pos);
		ListTag rotation = new ListTag();
		rotation.add(FloatTag.valueOf(player.getYRot()));
		rotation.add(FloatTag.valueOf(player.getXRot()));
		tag.put("Rotation", rotation);
		tag.put("profile", ResolvableProfile.CODEC.encodeStart(NbtOps.INSTANCE, ResolvableProfile.createResolved(player.getGameProfile())).getOrThrow());
		tag.putBoolean("immovable", true);
		tag.putBoolean("hide_description", true);
		Entity made = EntityType.loadEntityRecursive(EntityTypes.MANNEQUIN, tag, level, EntitySpawnReason.COMMAND, entity -> entity);
		if (!(made instanceof Mannequin body)) {
			CivilCraft.LOGGER.error("The body of {} could not be made", name);
			return null;
		}
		body.setCustomName(Txt.of("&c" + name + "'s body"));
		body.setCustomNameVisible(true);
		body.addTag(TAG);
		body.setYHeadRot(player.getYHeadRot());
		body.setYBodyRot(player.getYRot());
		for (EquipmentSlot slot : WORN) {
			body.setItemSlot(slot, player.getItemBySlot(slot).copy());
		}
		body.getAttribute(Attributes.MAX_HEALTH).setBaseValue(player.getMaxHealth());
		body.setHealth(player.getHealth());
		return body;
	}

	private static void tick() {
		long now = Tasks.tick();
		for (Body body : List.copyOf(BODIES.values())) {
			if (body.done) {
				BODIES.remove(body.owner, body);
			} else if (body.entity.isRemoved() || now >= body.expires) {
				gone(body);
			} else if (body.entity.position().distanceToSqr(body.origin) > 0.0025) {
				body.entity.setPos(body.origin);
				body.entity.setDeltaMovement(Vec3.ZERO);
			}
		}
	}

	/** A body that stood its time or was lost to the world: it goes, and its owner keeps everything. */
	private static void gone(Body body) {
		body.done = true;
		BODIES.remove(body.owner, body);
		if (!body.entity.isRemoved()) {
			body.entity.discard();
		}
	}

	/**
	 * The body was killed. The death is written down and saved first, then what it carried falls. A crash between the two loses
	 * the things and never gives them twice, and the clear at login follows the record alone.
	 */
	private static void killed(Body body, DamageSource source) {
		body.done = true;
		BODIES.remove(body.owner, body);
		ServerLevel level = (ServerLevel) body.entity.level();
		boolean keep = level.getGameRules().get(GameRules.KEEP_INVENTORY);
		Entity by = source.getEntity();
		String killer = by == null ? "" : by.getName().getString();
		Away.Gone gone = Away.mark(STORE.get(), body.owner, body.name, killer, keep, System.currentTimeMillis());
		gone.byId = by instanceof ServerPlayer player ? player.getUUID().toString() : "";
		// What it wore was only for show: nothing of it may fall besides what it carried.
		for (EquipmentSlot slot : EquipmentSlot.values()) {
			body.entity.setItemSlot(slot, ItemStack.EMPTY);
		}
		STORE.markDirty();
		STORE.save();
		if (keep) {
			return;
		}
		Vec3 at = body.entity.position();
		for (ItemStack stack : body.carried) {
			ItemEntity drop = new ItemEntity(level, at.x, at.y + 0.5, at.z, stack.copy());
			drop.setDefaultPickUpDelay();
			level.addFreshEntity(drop);
		}
	}

	private static void joined(ServerPlayer player) {
		UUID id = player.getUUID();
		Body body = BODIES.remove(id);
		if (body != null) {
			body.done = true;
			if (!body.entity.isRemoved()) {
				// The body is still standing: they wake up in it, as hurt as it is.
				float health = body.entity.getHealth();
				player.teleportTo((ServerLevel) body.entity.level(), body.origin.x, body.origin.y, body.origin.z, Set.of(), body.yaw, player.getXRot(), true);
				player.setHealth(Math.clamp(health, 1f, player.getMaxHealth()));
				body.entity.discard();
			}
		}
		Away.Gone gone = Away.pending(STORE.get(), id);
		if (gone != null) {
			die(player, gone);
		}
	}

	/**
	 * Carries out a death that happened while the player was away. The pack is cleared and saved with the player before the
	 * record is let go, so a crash at any point leaves the record to clear it again and never leaves both.
	 */
	private static void die(ServerPlayer player, Away.Gone gone) {
		UUID id = player.getUUID();
		if (!gone.keep) {
			player.getInventory().clearContent();
			Tasks.server().getPlayerList().saveAll();
		}
		Away.settle(STORE.get(), id);
		STORE.markDirty();
		STORE.save();
		String by = gone.by == null || gone.by.isBlank() ? "something" : gone.by;
		Txt.send(player, "&cYour body was killed while you were gone. " + by + " did it.");
		Txt.send(player, "&7The chip held it as long as it could.");
		Tasks.later(10, () -> {
			ServerPlayer now = Tasks.server().getPlayerList().getPlayer(id);
			if (now != null && now.isAlive() && !now.hasDisconnected()) {
				LivingEntity killer = null;
				if (gone.byId != null && !gone.byId.isBlank()) {
					ServerPlayer other = Tasks.server().getPlayerList().getPlayer(UUID.fromString(gone.byId));
					killer = other != now ? other : null;
				}
				if (killer != null) {
					now.setLastHurtByMob(killer);
				}
				now.kill(now.level());
			}
		});
	}
}
