package com.civilcraft.test;

import com.civilcraft.core.anticheat.OreVeil;
import com.civilcraft.core.config.Config;
import com.civilcraft.core.gui.MainMenu;
import com.civilcraft.items.CustomItems;
import com.civilcraft.mobs.MobType;
import com.civilcraft.research.Research;
import com.civilcraft.research.ResearchTree;
import com.civilcraft.social.Teams;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.world.capitol.Capitol;
import com.civilcraft.world.station.Stations;
import com.civilcraft.world.tunnel.CopyWorlds;
import com.civilcraft.world.tunnel.Depth;
import com.civilcraft.world.tunnel.Tunnel;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.UUID;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.Fluids;

/**
 * Tests that run on a dedicated server with nobody online ({@code gradlew runGameTest}). Starting at all is half the
 * point: it proves the mod boots without a client. The rest checks the border rules that need a ticking world.
 */
public class ServerTests {
	/** High above the ground, so terrain and the stations of the hub are out of the way. */
	private static final int UP = 40;
	// The test server runs ticks flat out while chunks load on other threads, so a wait counted in ticks has to be generous.
	private static final int WAIT_TICKS = 12_000;
	/** Water moves one block every five ticks; this is several steps. */
	private static final int FLOW_TICKS = 30;

	@GameTest
	public void contentIsRegistered(GameTestHelper helper) {
		helper.assertTrue(CustomItems.all().size() > 200, "Only " + CustomItems.all().size() + " custom items are registered");
		helper.succeed();
	}

	/** Hitting a monster with a sword and killing it both count towards that kind of weapon. */
	@GameTest
	public void aKillGivesWeaponMastery(GameTestHelper helper) {
		ServerPlayer player = player(helper, "test-mastery");
		player.setPos(helper.absoluteVec(new net.minecraft.world.phys.Vec3(1, 1, 1)));
		player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_SWORD));
		var zombie = helper.spawn(net.minecraft.world.entity.EntityTypes.ZOMBIE, new BlockPos(2, 1, 2));
		zombie.setTarget(player);
		var type = com.civilcraft.items.mastery.WeaponType.of(player.getMainHandItem());
		helper.assertTrue(type != null, "An iron sword has no weapon type");
		Damage.deal(zombie, player, com.civilcraft.stats.damage.Hit.melee(20).ignoringIFrames());
		double afterHit = com.civilcraft.items.mastery.Mastery.xp(player, type);
		helper.assertTrue(afterHit > 0, "A hit gave no mastery");
		Damage.deal(zombie, player, com.civilcraft.stats.damage.Hit.melee(100_000).ignoringIFrames());
		helper.assertTrue(!zombie.isAlive(), "The zombie lives");
		double afterKill = com.civilcraft.items.mastery.Mastery.xp(player, type);
		helper.assertTrue(afterKill > afterHit + 1, "The kill only moved mastery from " + afterHit + " to " + afterKill);
		helper.succeed();
	}

	/** A mob saved with its chunk finds its type again when the server starts, even if nothing of its kind has been used yet. */
	@GameTest
	public void everyMobTypeIsDefinedAtStart(GameTestHelper helper) {
		for (String id : new String[] {"brine_crawler", "rift_stray", "ashback_boar", "stone_colossus", "second_sun", "end_gapwalker", "leveller"}) {
			helper.assertTrue(MobType.byId(id) != null, "No mob type " + id + " among " + MobType.all().size());
		}
		helper.succeed();
	}

	/** Ore with rock on every side goes to clients as rock, ore that touches air goes as itself, and the chunk packet still builds. */
	@GameTest
	public void buriedOreIsSentAsRock(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos origin = helper.absolutePos(BlockPos.ZERO);
		LevelChunk chunk = level.getChunkAt(origin);
		// The middle of the chunk, so every neighbour of the buried ore is in the chunk that is being looked at.
		BlockPos buried = new BlockPos(chunk.getPos().x() * 16 + 8, origin.getY() + UP, chunk.getPos().z() * 16 + 8);
		for (BlockPos pos : BlockPos.betweenClosed(buried.offset(-1, -1, -1), buried.offset(1, 1, 1))) {
			level.setBlockAndUpdate(pos.immutable(), Blocks.STONE.defaultBlockState());
		}
		level.setBlockAndUpdate(buried, Blocks.DIAMOND_ORE.defaultBlockState());
		BlockPos open = buried.above(6);
		level.setBlockAndUpdate(open, Blocks.DIAMOND_ORE.defaultBlockState());

		LevelChunkSection[] sent = OreVeil.veiled(chunk, false);
		helper.assertTrue(sentAt(chunk, sent, buried).is(Blocks.STONE), "Buried ore was sent as " + sentAt(chunk, sent, buried));
		helper.assertTrue(sentAt(chunk, sent, open).is(Blocks.DIAMOND_ORE), "Ore in the open was sent as " + sentAt(chunk, sent, open));
		helper.assertTrue(level.getBlockState(buried).is(Blocks.DIAMOND_ORE), "The world itself was changed");
		// A packet sizes its buffer from one read of the sections and fills it from the next. Both must be the very same sections.
		helper.assertTrue(OreVeil.veiled(chunk, true) == OreVeil.veiled(chunk, false), "The two reads of a chunk packet got different sections");

		level.setBlockAndUpdate(buried.above(), Blocks.AIR.defaultBlockState());
		sent = OreVeil.veiled(chunk, false);
		helper.assertTrue(sentAt(chunk, sent, buried).is(Blocks.DIAMOND_ORE), "Ore stayed hidden after the block over it was dug out");
		helper.succeed();
	}

	private static BlockState sentAt(LevelChunk chunk, LevelChunkSection[] sections, BlockPos pos) {
		return sections[chunk.getSectionIndex(pos.getY())].getBlockState(pos.getX() & 15, pos.getY() & 15, pos.getZ() & 15);
	}

	@GameTest
	public void aTeamSharesItsResearchAndKeepsItWhenSomeoneLeaves(GameTestHelper helper) {
		ServerPlayer first = player(helper, "TeamFirst");
		ServerPlayer second = player(helper, "TeamSecond");
		String node = ResearchTree.all().iterator().next().id();
		Research.data(first).unlocked.add(node);
		helper.assertTrue(!Research.unlocked(second, node), "The second player starts with the node");

		helper.assertTrue(Teams.invite(first, second), "The invite was refused");
		helper.assertTrue(Teams.accept(second), "The invite could not be accepted");
		helper.assertTrue(Teams.together(first.getUUID(), second.getUUID()), "They are not in one team");
		helper.assertTrue(!Damage.pvpAllowed(first, second) && !Damage.pvpAllowed(second, first), "Team members can hurt one another");
		helper.assertTrue(Research.unlocked(second, node), "Joining did not give the second player the team's research");
		helper.assertTrue(Math.abs(Research.costFactor(second) - 1.15) < 1e-9, "Two members should make research cost 15% more");

		helper.assertTrue(Teams.leave(second), "Leaving failed");
		helper.assertTrue(Research.unlocked(second, node), "Leaving took the research away");
		helper.assertTrue(Research.costFactor(second) == 1 && Research.costFactor(first) == 1, "Research still costs more after the team is gone");
		helper.assertTrue(Teams.of(first.getUUID()) == null, "A team of one is still a team");
		helper.assertTrue(Teams.create(second) == null, "Someone who just left a shared team could start another at once");
		helper.succeed();
	}

	@GameTest
	public void theHubHasASlotForEveryEntryAndSaysWhatResearchNeeds(GameTestHelper helper) {
		ServerPlayer player = player(helper, "HubReader");
		MainMenu.open(player);
		player.closeContainer();
		helper.assertTrue(MainMenu.unplaced(player) == 0, "The hub has " + MainMenu.unplaced(player) + " entries with no slot");
		helper.assertTrue(!Research.upNext(player).isEmpty(), "A new player has nothing to research next");
		helper.assertTrue(!Research.needs(player, Research.upNext(player).getFirst()).isEmpty(), "The first node asks for nothing");
		helper.succeed();
	}

	/** A player with a connection that leads nowhere, who is not put into the world or the list of players. */
	private static ServerPlayer player(GameTestHelper helper, String name) {
		MinecraftServer server = helper.getLevel().getServer();
		CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), name), false);
		ServerPlayer player = new ServerPlayer(server, helper.getLevel(), cookie.gameProfile(), cookie.clientInformation());
		Connection connection = new Connection(PacketFlow.SERVERBOUND);
		new EmbeddedChannel(connection);
		new ServerGamePacketListenerImpl(server, connection, player, cookie);
		return player;
	}

	@GameTest
	public void capitolKitPlacesTheStations(GameTestHelper helper) {
		var server = helper.getLevel().getServer();
		server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "cca capitol kit");
		helper.assertTrue(Stations.all().size() >= 25, "The kit placed only " + Stations.all().size() + " stations");
		helper.succeed();
	}

	/** Water poured just outside the Capitol runs along a channel toward it and must stop at the edge. */
	@GameTest(maxTicks = WAIT_TICKS)
	public void waterStopsAtTheCapitolEdge(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos edge = edge().above(UP);
		load(level, edge, true);
		boolean[] built = {false};
		boolean[] crossed = {false};
		int[] waited = {0};

		helper.succeedWhen(() -> {
			helper.assertTrue(!crossed[0], "Water flowed from outside into the Capitol");
			helper.assertTrue(level.isPositionEntityTicking(edge), "The chunks at the Capitol edge never started ticking");
			if (!built[0]) {
				built[0] = true;
				for (int dx = -4; dx <= 4; dx++) {
					BlockPos floor = edge.offset(dx, -1, 0);
					level.setBlockAndUpdate(floor, Blocks.STONE.defaultBlockState());
					level.setBlockAndUpdate(floor.offset(0, 1, 1), Blocks.GLASS.defaultBlockState());
					level.setBlockAndUpdate(floor.offset(0, 1, -1), Blocks.GLASS.defaultBlockState());
				}
				// Closed on the outer side: water heads for the nearest drop, and the open end of the channel must not be it.
				level.setBlockAndUpdate(edge.offset(3, 0, 0), Blocks.STONE.defaultBlockState());
				level.setBlockAndUpdate(edge.offset(2, 0, 0), Blocks.WATER.defaultBlockState());
			}
			helper.assertTrue(!level.getFluidState(edge.offset(1, 0, 0)).isEmpty() && !level.getFluidState(edge.offset(1, 0, 0)).isSource(), "The water never flowed, so this test proved nothing");
			// The water stands right at the border now. Give it time for several more steps before looking inside.
			helper.assertTrue(++waited[0] > FLOW_TICKS, "Waiting to see whether the water crosses the edge");
			crossed[0] = !level.getFluidState(edge).isEmpty();
			for (int dx = -4; dx <= 4; dx++) {
				for (int dy = -1; dy <= 0; dy++) {
					for (int dz = -1; dz <= 1; dz++) {
						level.setBlockAndUpdate(edge.offset(dx, dy, dz), Blocks.AIR.defaultBlockState());
					}
				}
			}
			load(level, edge, false);
			helper.assertTrue(!crossed[0], "Water flowed from outside into the Capitol");
		});
	}

	/** The same blast breaks an armor stand outside the Capitol and leaves one inside it standing. */
	@GameTest(maxTicks = WAIT_TICKS)
	public void explosionsSpareFurnitureInTheCapitol(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos inside = Capitol.center().above(UP);
		// West of the Capitol, well away from the water test on the east side: both force chunks and neither may release the other's.
		BlockPos outside = Capitol.center().offset(-(Config.get().capitolRadius + 24), UP, 0);
		load(level, inside, true);
		load(level, outside, true);
		String[] verdict = {null};

		helper.succeedWhen(() -> {
			helper.assertTrue(verdict[0] == null, String.valueOf(verdict[0]));
			helper.assertTrue(level.isPositionEntityTicking(inside) && level.isPositionEntityTicking(outside), "The test chunks never started ticking");
			ArmorStand kept = stand(level, inside);
			ArmorStand lost = stand(level, outside);
			level.explode(null, inside.getX() + 0.5, inside.getY() + 1.5, inside.getZ() + 0.5, 4f, Level.ExplosionInteraction.TNT);
			level.explode(null, outside.getX() + 0.5, outside.getY() + 1.5, outside.getZ() + 0.5, 4f, Level.ExplosionInteraction.TNT);
			if (lost.isAlive()) {
				verdict[0] = "The blast did not break the stand outside, so this test proved nothing";
			} else if (!kept.isAlive()) {
				verdict[0] = "A blast broke an armor stand inside the Capitol";
			}
			kept.discard();
			lost.discard();
			load(level, inside, false);
			load(level, outside, false);
			helper.assertTrue(verdict[0] == null, String.valueOf(verdict[0]));
		});
	}

	/** Copies open as worlds when asked for. The first is ordinary ground and the last still has ground at its point of entry. */
	@GameTest
	public void copiesOpenOnDemand(GameTestHelper helper) {
		BlockPos centre = Capitol.center();
		for (int copy : new int[] {1, Depth.COUNT}) {
			ServerLevel level = CopyWorlds.open(copy);
			helper.assertTrue(Tunnel.copyNumber(level) == copy, "Copy " + copy + " opened as " + level.dimension().identifier());
			int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, centre.getX(), centre.getZ());
			helper.assertTrue(y > level.getMinY() + 8, "Copy " + copy + " has no ground at its point of entry");
		}
		helper.assertTrue(CopyWorlds.isOpen(1) && !CopyWorlds.isOpen(2), "Only the copies asked for are open");
		helper.succeed();
	}

	/** The last block inside the Capitol going east from its centre. */
	private static BlockPos edge() {
		return Capitol.center().offset(Config.get().capitolRadius, 0, 0);
	}

	private static ArmorStand stand(ServerLevel level, BlockPos at) {
		ArmorStand stand = new ArmorStand(level, at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
		stand.setNoGravity(true);
		level.addFreshEntity(stand);
		return stand;
	}

	/** The test server does not wait for chunks, so they are loaded on the spot and then kept ticking with a forced ticket. */
	private static void load(ServerLevel level, BlockPos around, boolean on) {
		int cx = around.getX() >> 4;
		int cz = around.getZ() >> 4;
		for (int dx = -2; dx <= 2; dx++) {
			for (int dz = -2; dz <= 2; dz++) {
				if (on) {
					level.getChunk(cx + dx, cz + dz);
				}
				if (Math.abs(dx) <= 1 && dz == 0) {
					level.setChunkForced(cx + dx, cz, on);
				}
			}
		}
	}
}
