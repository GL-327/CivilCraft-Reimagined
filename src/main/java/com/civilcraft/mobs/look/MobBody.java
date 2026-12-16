package com.civilcraft.mobs.look;

import com.civilcraft.CivilCraft;
import com.civilcraft.core.Ids;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.SceneVfx;
import com.google.gson.JsonObject;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.JsonOps;
import eu.pb4.polymer.virtualentity.api.elements.SimpleEntityElement;
import io.netty.buffer.Unpooled;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAnimatePacket;
import net.minecraft.network.protocol.game.ClientboundHurtAnimationPacket;
import net.minecraft.network.protocol.game.ClientboundRotateHeadPacket;
import net.minecraft.network.protocol.game.ClientboundSetEquipmentPacket;
import net.minecraft.network.protocol.game.ClientboundUpdateAttributesPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.Mannequin;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ResolvableProfile;
import org.jspecify.annotations.Nullable;

/**
 * A player shaped body for a looked mob. The real mob turns invisible and a mannequin that exists only in packets takes its
 * place, drawn with a full skin from the resource pack ({@code textures/entity/mob_skin/<suit>.png}). The client animates the
 * walk from the movement. A suit with no skin file keeps the worn pieces. {@code Config.mobBodies} turns bodies off.
 */
final class MobBody {
	private static final String SKIN_DIR = "textures/entity/mob_skin/";
	private static final int SHOWN_LAYERS = 0x7F;
	private static final int SYNC_PERIOD = 10;
	private static final EquipmentSlot[] SLOTS = EquipmentSlot.values();
	private static final Map<Mob, MobBody> ACTIVE = new HashMap<>();
	private static final @Nullable EntityDataAccessor<ResolvableProfile> PROFILE = accessor(Mannequin.class, "DATA_PROFILE");
	private static final @Nullable EntityDataAccessor<Optional<Component>> DESCRIPTION = accessor(Mannequin.class, "DATA_DESCRIPTION");
	private static final @Nullable EntityDataAccessor<Byte> LAYERS = accessor(Avatar.class, "DATA_PLAYER_MODE_CUSTOMISATION");

	private final Mob mob;
	private final Look look;
	private final Scene scene;
	private final Body body;
	private float headYaw = Float.NaN;
	private boolean lastSwing;
	private int lastHurt;
	private double lastScale = 1;
	private final Map<EquipmentSlot, ItemStack> shown = new HashMap<>();

	private MobBody(Mob mob, Look look) {
		this.mob = mob;
		this.look = look;
		this.scene = Scene.on(mob).budget(SceneVfx.Kind.COSMETIC, 1);
		this.body = scene.add(new Body(mob, look.suit()));
	}

	/** Whether this look has a skin file in the mod, so it can have a body. */
	static boolean has(Look look) {
		return look.suit() != null && PROFILE != null && MobBody.class.getResource("/assets/civilcraft/" + SKIN_DIR + look.suit() + ".png") != null;
	}

	static boolean active(Mob mob) {
		return ACTIVE.containsKey(mob);
	}

	static void attach(Mob mob, Look look) {
		release(mob);
		MobBody mannequin = new MobBody(mob, look);
		ACTIVE.put(mob, mannequin);
		mannequin.hide();
		mannequin.sync();
		mannequin.scene.every(1, mannequin::tick);
		mannequin.scene.start();
	}

	static void release(Mob mob) {
		MobBody mannequin = ACTIVE.remove(mob);
		if (mannequin != null) {
			mannequin.scene.stop();
		}
	}

	static void clear() {
		ACTIVE.values().forEach(mannequin -> mannequin.scene.stop());
		ACTIVE.clear();
	}

	static int count() {
		return ACTIVE.size();
	}

	/** Takes back the invisibility a body gave, for a mob that goes back to a worn suit. */
	static void unhide(Mob mob) {
		MobEffectInstance effect = mob.getEffect(MobEffects.INVISIBILITY);
		if (effect != null && effect.isInfiniteDuration() && effect.isAmbient() && !effect.isVisible()) {
			mob.removeEffect(MobEffects.INVISIBILITY);
		}
	}

	private void hide() {
		mob.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, MobEffectInstance.INFINITE_DURATION, 0, true, false, false));
	}

	private void tick() {
		if (mob.isRemoved() || !mob.isAlive()) {
			release(mob);
			return;
		}
		if (body.getHolder() == null || body.getHolder().getWatchingPlayers().isEmpty()) {
			return;
		}
		body.setYaw(mob.getYRot());
		body.setPitch(mob.getXRot());
		if (Math.abs(Mth.wrapDegrees(mob.yHeadRot - headYaw)) > 1 || Float.isNaN(headYaw)) {
			headYaw = mob.yHeadRot;
			body.sendPacket(headPacket(body.getEntityId(), headYaw));
		}
		boolean swing = mob.isSwinging();
		if (swing && !lastSwing) {
			body.sendPacket(animatePacket(body.getEntityId(), 0));
		}
		lastSwing = swing;
		if (mob.hurtTime > lastHurt) {
			body.sendPacket(hurtPacket(body.getEntityId()));
		}
		lastHurt = mob.hurtTime;
		body.setSneaking(mob.isCrouching());
		body.setOnFire(mob.isOnFire());
		if (scene.age() % SYNC_PERIOD == 0) {
			sync();
		}
	}

	/** Name, the invisibility, the scale and what it holds and wears, checked now and then. */
	private void sync() {
		if (!mob.hasEffect(MobEffects.INVISIBILITY)) {
			hide();
		}
		body.setCustomName(mob.getCustomName());
		boolean named = mob.getCustomName() != null;
		body.setCustomNameVisible(named);
		if (named && mob.isCustomNameVisible()) {
			mob.setCustomNameVisible(false);
		}
		double scale = mob.getAttributeValue(Attributes.SCALE);
		if (scale != lastScale) {
			lastScale = scale;
			body.sendPacket(scalePacket(body.getEntityId(), scale));
		}
		List<Pair<EquipmentSlot, ItemStack>> changed = new ArrayList<>();
		for (EquipmentSlot slot : SLOTS) {
			if (slot == EquipmentSlot.BODY || slot == EquipmentSlot.SADDLE) {
				continue;
			}
			ItemStack now = carried(slot);
			ItemStack before = shown.get(slot);
			if (before == null ? !now.isEmpty() : !ItemStack.matches(before, now)) {
				shown.put(slot, now.copy());
				changed.add(Pair.of(slot, now.copy()));
			}
		}
		if (!changed.isEmpty()) {
			body.sendPacket(new ClientboundSetEquipmentPacket(body.getEntityId(), changed));
		}
	}

	/** What the mannequin shows in a slot: the mob's own item, its head model, and none of the worn suit pieces. */
	private ItemStack carried(EquipmentSlot slot) {
		if (slot == EquipmentSlot.HEAD && look.head()) {
			return LookItems.headModel(look.suit());
		}
		ItemStack stack = mob.getItemBySlot(slot);
		return LookItems.isLook(stack) ? ItemStack.EMPTY : stack;
	}

	/** Gives a late viewer everything the spawn packet leaves out. */
	private void catchUp(Consumer<Packet<ClientGamePacketListener>> out) {
		out.accept(headPacket(body.getEntityId(), Float.isNaN(headYaw) ? mob.yHeadRot : headYaw));
		if (lastScale != 1) {
			out.accept(scalePacket(body.getEntityId(), lastScale));
		}
		List<Pair<EquipmentSlot, ItemStack>> all = new ArrayList<>();
		shown.forEach((slot, stack) -> all.add(Pair.of(slot, stack.copy())));
		if (!all.isEmpty()) {
			out.accept(new ClientboundSetEquipmentPacket(body.getEntityId(), all));
		}
	}

	private static Packet<ClientGamePacketListener> headPacket(int id, float yaw) {
		FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer(6));
		try {
			buf.writeVarInt(id);
			buf.writeByte(Mth.packDegrees(yaw));
			return ClientboundRotateHeadPacket.STREAM_CODEC.decode(buf);
		} finally {
			buf.release();
		}
	}

	private static Packet<ClientGamePacketListener> animatePacket(int id, int action) {
		FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer(6));
		try {
			buf.writeVarInt(id);
			buf.writeByte(action);
			return ClientboundAnimatePacket.STREAM_CODEC.decode(buf);
		} finally {
			buf.release();
		}
	}

	private static Packet<ClientGamePacketListener> hurtPacket(int id) {
		FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer(8));
		try {
			buf.writeVarInt(id);
			buf.writeFloat(0);
			return ClientboundHurtAnimationPacket.STREAM_CODEC.decode(buf);
		} finally {
			buf.release();
		}
	}

	private static Packet<ClientGamePacketListener> scalePacket(int id, double scale) {
		AttributeInstance instance = new AttributeInstance(Attributes.SCALE, changed -> { });
		instance.setBaseValue(scale);
		return new ClientboundUpdateAttributesPacket(id, List.of(instance));
	}

	private final class Body extends SimpleEntityElement {
		Body(Mob mob, String suit) {
			super(EntityTypes.MANNEQUIN);
			setSilent(true);
			setYaw(mob.getYRot());
			setPitch(mob.getXRot());
			syncedData.set(PROFILE, profile(suit));
			if (DESCRIPTION != null) {
				syncedData.set(DESCRIPTION, Optional.empty());
			}
			if (LAYERS != null) {
				syncedData.set(LAYERS, (byte) SHOWN_LAYERS);
			}
		}

		@Override
		public void startWatching(ServerPlayer player, Consumer<Packet<ClientGamePacketListener>> packetConsumer) {
			super.startWatching(player, packetConsumer);
			catchUp(packetConsumer);
		}
	}

	/** A profile with no player in it and a skin that names a texture of the resource pack. */
	private static ResolvableProfile profile(String suit) {
		JsonObject json = new JsonObject();
		json.addProperty("texture", Ids.of("entity/mob_skin/" + suit).toString());
		json.addProperty("model", "wide");
		return ResolvableProfile.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow();
	}

	@SuppressWarnings("unchecked")
	private static <T> @Nullable EntityDataAccessor<T> accessor(Class<?> owner, String name) {
		try {
			Field field = owner.getDeclaredField(name);
			field.setAccessible(true);
			return (EntityDataAccessor<T>) field.get(null);
		} catch (ReflectiveOperationException | RuntimeException e) {
			CivilCraft.LOGGER.warn("Mob bodies are off, no {}.{}: {}", owner.getSimpleName(), name, e.toString());
			return null;
		}
	}
}
