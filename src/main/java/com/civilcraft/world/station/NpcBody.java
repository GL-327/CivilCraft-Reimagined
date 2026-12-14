package com.civilcraft.world.station;

import com.civilcraft.CivilCraft;
import com.civilcraft.vfx.Clickable;
import eu.pb4.polymer.virtualentity.api.elements.SimpleEntityElement;
import eu.pb4.polymer.virtualentity.api.elements.VirtualElement;
import io.netty.buffer.Unpooled;
import java.lang.reflect.Field;
import java.util.function.Consumer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundRotateHeadPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerData;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.entity.npc.villager.VillagerType;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The body of an NPC station: a mob that exists only in packets, so it cannot be hurt, pushed, lost or left behind
 * by a crash. Its head follows the nearest player; the body never leaves the station's facing.
 */
final class NpcBody extends SimpleEntityElement {
	/** Past this the client would turn the whole body to keep up, and it would drift off its facing. */
	private static final float MAX_HEAD_TURN = 75f;
	private static final float EYE_HEIGHT = 1.62f;
	private static final double WATCH_RANGE = 8;
	private static final float LOOK_STEP = 3f;
	private static final @Nullable EntityDataAccessor<VillagerData> VILLAGER_DATA = villagerData();

	private final float facing;
	private float headYaw;

	NpcBody(EntityType<?> type, @Nullable ResourceKey<VillagerProfession> profession, Component name, float facing, Clickable.Handler click) {
		super(type);
		this.facing = facing;
		this.headYaw = facing;
		setYaw(facing);
		setSilent(true);
		setCustomName(name);
		setCustomNameVisible(true);
		if (profession != null && VILLAGER_DATA != null) {
			syncedData.set(VILLAGER_DATA, new VillagerData(
				BuiltInRegistries.VILLAGER_TYPE.getOrThrow(VillagerType.PLAINS),
				BuiltInRegistries.VILLAGER_PROFESSION.getOrThrow(profession),
				VillagerData.MAX_VILLAGER_LEVEL));
		}
		setInteractionHandler(new VirtualElement.InteractionHandler() {
			@Override
			public void interact(ServerPlayer player, InteractionHand hand, Vec3 pos, boolean usingSecondaryAction) {
				if (hand == InteractionHand.MAIN_HAND) {
					click.click(player, false);
				}
			}

			@Override
			public void attack(ServerPlayer player) {
				click.click(player, true);
			}
		});
	}

	@Override
	public void startWatching(ServerPlayer player, Consumer<Packet<ClientGamePacketListener>> packetConsumer) {
		super.startWatching(player, packetConsumer);
		if (headYaw != facing) {
			// The spawn packet starts the head along the body; a late viewer needs to be told where it points now.
			packetConsumer.accept(headPacket());
		}
	}

	/** Turns the head toward the closest player in range, or back to the front when nobody is near. */
	void watch(ServerLevel level, Vec3 feet) {
		Player nearest = level.getNearestPlayer(feet.x, feet.y + EYE_HEIGHT, feet.z, WATCH_RANGE, false);
		float yaw = facing;
		float pitch = 0;
		if (nearest != null) {
			double dx = nearest.getX() - feet.x;
			double dz = nearest.getZ() - feet.z;
			double dy = nearest.getEyeY() - (feet.y + EYE_HEIGHT);
			float toPlayer = (float) (Mth.atan2(-dx, dz) * Mth.RAD_TO_DEG);
			yaw = facing + Math.clamp(Mth.wrapDegrees(toPlayer - facing), -MAX_HEAD_TURN, MAX_HEAD_TURN);
			pitch = (float) -(Mth.atan2(dy, Math.sqrt(dx * dx + dz * dz)) * Mth.RAD_TO_DEG);
		}
		if (Math.abs(Mth.wrapDegrees(yaw - headYaw)) > LOOK_STEP) {
			headYaw = yaw;
			sendPacket(headPacket());
		}
		if (Math.abs(pitch - getPitch()) > LOOK_STEP) {
			setPitch(pitch);
		}
	}

	Packet<ClientGamePacketListener> headPacket() {
		// The packet only has a constructor taking a real entity, and there is none; the wire format is just an id and an angle.
		FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer(6));
		try {
			buf.writeVarInt(getEntityId());
			buf.writeByte(Mth.packDegrees(headYaw));
			return ClientboundRotateHeadPacket.STREAM_CODEC.decode(buf);
		} finally {
			buf.release();
		}
	}

	/** The villager data accessor is private in vanilla; without it NPCs simply keep the default look. */
	private static @Nullable EntityDataAccessor<VillagerData> villagerData() {
		try {
			Field field = Villager.class.getDeclaredField("DATA_VILLAGER_DATA");
			field.setAccessible(true);
			@SuppressWarnings("unchecked")
			EntityDataAccessor<VillagerData> accessor = (EntityDataAccessor<VillagerData>) field.get(null);
			return accessor;
		} catch (ReflectiveOperationException | RuntimeException e) {
			CivilCraft.LOGGER.warn("Villager NPCs will have no profession: {}", e.toString());
			return null;
		}
	}
}
