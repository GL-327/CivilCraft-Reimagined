package com.civilcraft.world.station;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.SharedConstants;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundRotateHeadPacket;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.npc.villager.VillagerData;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class NpcBodyTest {
	@BeforeAll
	static void bootstrap() {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
	}

	@Test
	void villagerGetsItsProfessionAndNameInTheSpawnData() {
		NpcBody body = new NpcBody(EntityTypes.VILLAGER, VillagerProfession.LIBRARIAN, Component.literal("Banker"), 180f, (p, attack) -> {
		});
		VillagerData data = null;
		boolean named = false;
		for (SynchedEntityData.DataValue<?> value : body.getSyncedData().getChangedEntries()) {
			if (value.value() instanceof VillagerData villager) {
				data = villager;
			}
			named |= value.value() instanceof java.util.Optional<?> optional && optional.isPresent();
		}
		assertNotNull(data, "profession accessor not found");
		assertTrue(data.profession().is(VillagerProfession.LIBRARIAN));
		assertTrue(named);
		assertEquals(180f, body.getYaw());
	}

	@Test
	void nonVillagersNeedNoProfession() {
		NpcBody body = new NpcBody(EntityTypes.PIGLIN, null, Component.literal("Broker"), 0f, (p, attack) -> {
		});
		assertTrue(body.isCustomNameVisible());
	}

	@Test
	void headPacketCarriesTheEntityAndTheFacing() {
		NpcBody body = new NpcBody(EntityTypes.WANDERING_TRADER, null, Component.literal("Trader"), 90f, (p, attack) -> {
		});
		ClientboundRotateHeadPacket packet = (ClientboundRotateHeadPacket) body.headPacket();
		assertEquals(90f, packet.getYHeadRot(), 1.5f);
	}
}
