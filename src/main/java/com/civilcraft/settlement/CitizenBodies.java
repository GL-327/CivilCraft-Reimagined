package com.civilcraft.settlement;

import com.civilcraft.CivilCraft;
import com.civilcraft.core.Tasks;
import com.civilcraft.core.text.Txt;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.SceneVfx;
import com.civilcraft.vfx.WorldProps;
import eu.pb4.polymer.virtualentity.api.elements.SimpleEntityElement;
import eu.pb4.polymer.virtualentity.api.elements.VirtualElement;
import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerData;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.entity.npc.villager.VillagerType;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Citizens as villagers that exist only in packets, standing next to their workstation. They are props of the chunk they
 * stand in: built when it loads, gone when it unloads, so a town far from every player costs nothing.
 */
final class CitizenBodies {
	private static final @Nullable EntityDataAccessor<VillagerData> VILLAGER_DATA = villagerData();
	private static final int REFRESH_TICKS = 200;
	/** Where each settlement's citizens are registered, so those that left can be taken away. */
	private static final Map<String, Map<UUID, BlockPos>> PLACED = new HashMap<>();

	private CitizenBodies() {
	}

	static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			PLACED.clear();
			Settlements.all().forEach(CitizenBodies::sync);
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> PLACED.clear());
	}

	/** Makes the world match the settlement's citizens: new ones appear, changed ones move, departed ones vanish. */
	static void sync(Settlement settlement) {
		ServerLevel level = Tasks.server().getLevel(settlement.dimension);
		if (level == null) {
			return;
		}
		Map<UUID, BlockPos> placed = PLACED.computeIfAbsent(settlement.id, id -> new HashMap<>());
		Map<UUID, BlockPos> wanted = new HashMap<>();
		for (Citizen citizen : settlement.citizens) {
			wanted.put(citizen.id, Settlements.pos(citizen.work));
		}
		placed.entrySet().removeIf(entry -> {
			if (wanted.get(entry.getKey()) == null || !wanted.get(entry.getKey()).equals(entry.getValue())) {
				WorldProps.remove(level, entry.getValue(), key(entry.getKey()));
				return true;
			}
			return false;
		});
		for (Citizen citizen : settlement.citizens) {
			BlockPos work = wanted.get(citizen.id);
			if (placed.put(citizen.id, work) == null) {
				UUID id = citizen.id;
				WorldProps.put(level, work, key(id), () -> build(level, settlement, id, work));
			}
		}
	}

	static void clear(Settlement settlement) {
		ServerLevel level = Tasks.server().getLevel(settlement.dimension);
		Map<UUID, BlockPos> placed = PLACED.remove(settlement.id);
		if (level != null && placed != null) {
			placed.forEach((id, pos) -> WorldProps.remove(level, pos, key(id)));
		}
	}

	private static String key(UUID citizen) {
		return "citizen:" + citizen;
	}

	private static Scene build(ServerLevel level, Settlement settlement, UUID id, BlockPos work) {
		Citizen citizen = settlement.citizens.stream().filter(c -> c.id.equals(id)).findFirst().orElse(null);
		if (citizen == null) {
			return Scene.at(level, Vec3.atBottomCenterOf(work)).budget(SceneVfx.Kind.COSMETIC, 0).start();
		}
		BlockPos stand = standingSpot(level, work);
		Vec3 feet = Vec3.atBottomCenterOf(stand);
		float yaw = (float) (Mth.atan2(-(work.getX() - stand.getX()), work.getZ() - stand.getZ()) * Mth.RAD_TO_DEG);
		Scene scene = Scene.at(level, feet).budget(SceneVfx.Kind.COSMETIC, 1);
		Body body = new Body(citizen.job, label(settlement, citizen), yaw, player -> greet(player, settlement, id));
		scene.add(body);
		scene.every(REFRESH_TICKS, () -> body.setCustomName(label(settlement, citizen)));
		return scene.start();
	}

	private static Component label(Settlement settlement, Citizen citizen) {
		return Txt.of("&e" + citizen.name + " &7" + citizen.job.label + (settlement.producing() ? "" : " &8(not working)"));
	}

	private static void greet(ServerPlayer player, Settlement settlement, UUID id) {
		for (Citizen citizen : settlement.citizens) {
			if (citizen.id.equals(id)) {
				Txt.actionBar(player, "&e" + citizen.name + " &7the " + citizen.job.label + " &8| &7" + citizen.job.perkText(citizen.job.perCitizen));
			}
		}
	}

	/** A free spot beside the workstation, at floor level; the top of the block when it is boxed in. */
	private static BlockPos standingSpot(ServerLevel level, BlockPos work) {
		for (Direction direction : Direction.Plane.HORIZONTAL) {
			BlockPos side = work.relative(direction);
			// Only chunks that are already loaded: asking the level for a block in another would load it.
			if (level.hasChunk(side.getX() >> 4, side.getZ() >> 4) && level.getBlockState(side).getCollisionShape(level, side).isEmpty()
				&& level.getBlockState(side.above()).getCollisionShape(level, side.above()).isEmpty()
				&& !level.getBlockState(side.below()).getCollisionShape(level, side.below()).isEmpty()) {
				return side;
			}
		}
		return work.above();
	}

	private static final class Body extends SimpleEntityElement {
		Body(Job job, Component name, float yaw, Consumer<ServerPlayer> click) {
			super(EntityTypes.VILLAGER);
			setYaw(yaw);
			setSilent(true);
			setCustomName(name);
			setCustomNameVisible(true);
			if (VILLAGER_DATA != null) {
				syncedData.set(VILLAGER_DATA, new VillagerData(
					BuiltInRegistries.VILLAGER_TYPE.getOrThrow(VillagerType.PLAINS),
					BuiltInRegistries.VILLAGER_PROFESSION.getOrThrow(profession(job)),
					VillagerData.MAX_VILLAGER_LEVEL));
			}
			setInteractionHandler(new VirtualElement.InteractionHandler() {
				@Override
				public void interact(ServerPlayer player, InteractionHand hand, Vec3 pos, boolean usingSecondaryAction) {
					if (hand == InteractionHand.MAIN_HAND) {
						click.accept(player);
					}
				}
			});
		}
	}

	private static ResourceKey<VillagerProfession> profession(Job job) {
		return switch (job) {
			case FARMER -> VillagerProfession.FARMER;
			case SMITH -> VillagerProfession.TOOLSMITH;
			case APOTHECARY -> VillagerProfession.CLERIC;
			case SCRIBE -> VillagerProfession.LIBRARIAN;
			case CARTOGRAPHER -> VillagerProfession.CARTOGRAPHER;
			case FISHER -> VillagerProfession.FISHERMAN;
			case SMELTER -> VillagerProfession.ARMORER;
			case COOK -> VillagerProfession.BUTCHER;
			case MASON -> VillagerProfession.MASON;
			case FLETCHER -> VillagerProfession.FLETCHER;
			case WEAVER -> VillagerProfession.SHEPHERD;
			case ARMORER -> VillagerProfession.WEAPONSMITH;
		};
	}

	/** The villager data accessor is private in vanilla; without it citizens keep the plain look. */
	private static @Nullable EntityDataAccessor<VillagerData> villagerData() {
		try {
			Field field = Villager.class.getDeclaredField("DATA_VILLAGER_DATA");
			field.setAccessible(true);
			@SuppressWarnings("unchecked")
			EntityDataAccessor<VillagerData> accessor = (EntityDataAccessor<VillagerData>) field.get(null);
			return accessor;
		} catch (ReflectiveOperationException | RuntimeException e) {
			CivilCraft.LOGGER.warn("Citizens will have no profession look: {}", e.toString());
			return null;
		}
	}
}
