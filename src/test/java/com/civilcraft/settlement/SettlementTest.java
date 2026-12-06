package com.civilcraft.settlement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.core.data.Json;
import com.civilcraft.core.data.JsonStore;
import com.civilcraft.settlement.scan.ChunkResult;
import com.civilcraft.settlement.scan.Room;
import com.civilcraft.settlement.scan.Spot;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SettlementTest {
	private static final UUID MAYOR = UUID.randomUUID();
	private static final UUID STEWARD = UUID.randomUUID();
	private static final UUID MEMBER = UUID.randomUUID();
	private static final UUID OTHER = UUID.randomUUID();

	@TempDir
	Path dir;

	@BeforeAll
	static void boot() throws ClassNotFoundException {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
		Class.forName(Settlements.class.getName());
	}

	@BeforeEach
	void start() {
		JsonStore.loadAll(dir);
	}

	@AfterEach
	void stop() {
		JsonStore.unloadAll();
	}

	private static Settlement town() {
		Settlement settlement = new Settlement();
		settlement.id = "abcd1234";
		settlement.name = "Oakfield";
		settlement.dimension = Level.OVERWORLD;
		settlement.center = new BlockPos(1_000, 70, -2_000);
		assertNull(settlement.join(MAYOR, 12, 0));
		settlement.members.get(MAYOR).role = Role.MAYOR;
		assertNull(settlement.join(STEWARD, 12, 0));
		settlement.members.get(STEWARD).role = Role.STEWARD;
		assertNull(settlement.join(MEMBER, 12, 0));
		return settlement;
	}

	@Test
	void theMemberCapIsEnforced() {
		Settlement settlement = town();
		assertNotNull(settlement.join(OTHER, 3, 0));
		assertNull(settlement.join(OTHER, 4, 0));
		assertNotNull(settlement.join(OTHER, 12, 0));
	}

	@Test
	void theMayorCannotLeaveButOthersCan() {
		Settlement settlement = town();
		assertNotNull(settlement.leave(MAYOR));
		assertNull(settlement.leave(MEMBER));
		assertFalse(settlement.isMember(MEMBER));
		assertNotNull(settlement.leave(MEMBER));
	}

	@Test
	void kickingFollowsRank() {
		Settlement settlement = town();
		assertNotNull(settlement.kick(MEMBER, STEWARD));
		assertNotNull(settlement.kick(STEWARD, MAYOR));
		assertNotNull(settlement.kick(STEWARD, STEWARD));
		assertNull(settlement.kick(STEWARD, MEMBER));
		assertNull(settlement.kick(MAYOR, STEWARD));
		assertTrue(settlement.isMember(MAYOR));
		assertFalse(settlement.isMember(STEWARD));
	}

	@Test
	void aStewardCannotKickAnotherSteward() {
		Settlement settlement = town();
		assertNull(settlement.join(OTHER, 12, 0));
		settlement.members.get(OTHER).role = Role.STEWARD;
		assertNotNull(settlement.kick(STEWARD, OTHER));
		assertNull(settlement.kick(MAYOR, OTHER));
	}

	@Test
	void onlyTheMayorChangesRanks() {
		Settlement settlement = town();
		assertNotNull(settlement.setSteward(STEWARD, MEMBER, true));
		assertNull(settlement.setSteward(MAYOR, MEMBER, true));
		assertEquals(Role.STEWARD, settlement.role(MEMBER));
		assertNull(settlement.setSteward(MAYOR, MEMBER, false));
		assertEquals(Role.MEMBER, settlement.role(MEMBER));
		assertNotNull(settlement.setSteward(MAYOR, MAYOR, false));
	}

	@Test
	void handingOverMakesTheOldMayorASteward() {
		Settlement settlement = town();
		assertNotNull(settlement.transfer(STEWARD, MEMBER));
		assertNotNull(settlement.transfer(MAYOR, OTHER));
		assertNotNull(settlement.transfer(MAYOR, MAYOR));
		assertNull(settlement.transfer(MAYOR, MEMBER));
		assertEquals(MEMBER, settlement.mayor());
		assertEquals(Role.STEWARD, settlement.role(MAYOR));
		assertEquals(1, settlement.members.values().stream().filter(m -> m.role == Role.MAYOR).count());
	}

	@Test
	void whoMayInviteFollowsTheSetting() {
		Settlement settlement = town();
		settlement.invites = Invites.MAYOR;
		assertTrue(settlement.canInvite(MAYOR));
		assertFalse(settlement.canInvite(STEWARD));
		settlement.invites = Invites.STEWARDS;
		assertTrue(settlement.canInvite(STEWARD));
		assertFalse(settlement.canInvite(MEMBER));
		settlement.invites = Invites.MEMBERS;
		assertTrue(settlement.canInvite(MEMBER));
		assertFalse(settlement.canInvite(OTHER));
	}

	@Test
	void membersWhoAreOfflineAreStillMembers() {
		Settlement settlement = town();
		assertEquals(Role.MEMBER, settlement.role(MEMBER));
		assertEquals(MAYOR, settlement.mayor());
	}

	@Test
	void foundingNeedsTheOverworldDistanceFromSpawnAndFromOtherSettlements() {
		assertNull(Settlements.foundingProblem(true, 400, 300, false));
		assertNotNull(Settlements.foundingProblem(false, 5_000, 5_000, false));
		assertNotNull(Settlements.foundingProblem(true, 399.9, 5_000, false));
		assertNotNull(Settlements.foundingProblem(true, 5_000, 299.9, false));
		assertNotNull(Settlements.foundingProblem(true, 5_000, 5_000, true));
		assertNull(Settlements.foundingProblem(true, 400, Double.POSITIVE_INFINITY, false));
	}

	@Test
	void namesAreShortPlainAndUnique() {
		assertNotNull(Settlements.nameProblem("ab"));
		assertNotNull(Settlements.nameProblem("This name is far too long"));
		assertNotNull(Settlements.nameProblem("<script>"));
		assertNotNull(Settlements.nameProblem(" Oak"));
		assertNull(Settlements.nameProblem("Oakfield"));
		assertNull(Settlements.nameProblem("St Mary's Rest"));
		Settlement settlement = Settlements.create(MAYOR, "Oakfield", Level.OVERWORLD, new BlockPos(1_000, 70, 1_000), 0);
		assertNotNull(Settlements.nameProblem("oakfield"));
		assertEquals(settlement, Settlements.byName("OAKFIELD"));
		assertEquals(settlement, Settlements.of(MAYOR));
		assertNull(Settlements.of(OTHER));
	}

	@Test
	void theNearestSettlementIsMeasuredAcrossTheMapNotUpAndDown() {
		Settlements.create(MAYOR, "Oakfield", Level.OVERWORLD, new BlockPos(1_000, 200, 1_000), 0);
		assertEquals(300, Settlements.nearestDistance(Level.OVERWORLD, new BlockPos(1_300, 5, 1_000)), 1e-6);
		assertEquals(Double.POSITIVE_INFINITY, Settlements.nearestDistance(Level.NETHER, new BlockPos(1_000, 5, 1_000)));
	}

	@Test
	void aClaimIsACircleAtEveryHeight() {
		Settlements.create(MAYOR, "Oakfield", Level.OVERWORLD, new BlockPos(1_000, 70, 1_000), 0);
		assertNotNull(Settlements.at(Level.OVERWORLD, 1_024, 1_000));
		assertNull(Settlements.at(Level.OVERWORLD, 1_025, 1_000));
		assertNull(Settlements.at(Level.OVERWORLD, 1_017, 1_017));
		assertNotNull(Settlements.at(Level.OVERWORLD, 1_016, 1_016));
		assertNull(Settlements.at(Level.NETHER, 1_000, 1_000));
	}

	@Test
	void aSettlementAndItsScanSurviveASaveAndLoad() {
		Settlement settlement = town();
		Room room = new Room(42, 1, 70, 2, 5, 72, 6, 60, 70, 7, "a|b|c", List.of(new Spot(7, "minecraft:red_bed")), List.of(), List.of(), List.of());
		ChunkResult result = new ChunkResult();
		result.rooms.add(room);
		result.roads = 9;
		result.rejects.put("DARK", 3);
		settlement.scan.chunks.put(123456789L, result);
		settlement.scan.pending.add(99L);
		settlement.scan.fullFinishedAt = 5;
		settlement.goods = 12.5;
		settlement.unpaidDays = 2;
		Citizen citizen = new Citizen();
		citizen.id = UUID.randomUUID();
		citizen.name = "Ada";
		citizen.job = Job.WEAVER;
		settlement.citizens.add(citizen);
		Settlements.Data data = new Settlements.Data();
		data.settlements.add(settlement);

		Settlements.Data back = Json.GSON.fromJson(Json.GSON.toJson(data), Settlements.Data.class);
		Settlement loaded = back.settlements.get(0);
		assertEquals(settlement.name, loaded.name);
		assertEquals(settlement.center, loaded.center);
		assertEquals(Level.OVERWORLD, loaded.dimension);
		assertEquals(Role.MAYOR, loaded.role(MAYOR));
		assertEquals(12.5, loaded.goods, 1e-9);
		assertEquals(2, loaded.unpaidDays);
		assertEquals(List.of(99L), loaded.scan.pending);
		assertEquals(room, loaded.scan.chunks.get(123456789L).rooms.get(0));
		assertEquals(9, loaded.scan.chunks.get(123456789L).roads);
		assertEquals(3, loaded.scan.chunks.get(123456789L).rejects.get("DARK"));
		assertEquals(5, loaded.scan.fullFinishedAt);
		assertEquals(Job.WEAVER, loaded.citizens.get(0).job);
	}
}
