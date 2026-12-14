package com.civilcraft.world.boss;

import com.civilcraft.mobs.boss.BossFight;
import com.civilcraft.stats.Vitals;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.world.capitol.Capitol;
import com.civilcraft.world.structure.Arenas;
import com.civilcraft.world.structure.StructureSpec;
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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** The Benchmark's arena going up and coming back, its plots moving, and the datum rule on the damage it takes. */
public class BenchmarkTest {
	/** Far enough from the Capitol and from the other tests' ground that nothing about them gets in the way. */
	private static final int AWAY = 6000;
	private static final int HALF = 30;

	@GameTest(maxTicks = 900)
	public void theArenaRisesWithTheFightAndTheGroundComesBack(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos at = away(0);
		pad(level, at, HALF);
		helper.runAfterDelay(10, () -> {
			int before = hash(level, at, 60);
			Benchmark fight = new Benchmark(level, centre(at), 1);
			fight.turned(1);
			helper.assertTrue(fight.launch() == null, "The fight did not start on flat ground: " + fight.refusal());
			Arenas.Arena arena = fight.arena();
			helper.assertTrue(hash(level, at, 60) != before, "The arena changed nothing");
			helper.assertTrue(level.getBlockState(arena.plinth()).is(Blocks.CHISELED_STONE_BRICKS), "The plinth is " + level.getBlockState(arena.plinth()));
			helper.assertTrue(arena.plot(2, 2).contains(arena.plinth().getX() + 0.5, arena.plinth().getZ() + 0.5), "The middle plot is not under the plinth");
			helper.assertTrue(arena.plots() == 5, "The grid has " + arena.plots() + " plots a side");
			helper.assertTrue(arena.zone("north_east_quarter") != null && arena.zone("grid") != null, "A zone of the spec is missing");
			helper.assertTrue(fight.plots().size() == 25, "The fight tracks " + fight.plots().size() + " plots");
			helper.assertTrue(BossFight.active().contains(fight), "The fight is not running");
			StructureSpec spec = arena.spec();
			helper.assertTrue(spec.anchors().plot() == 7 && spec.anchors().gutter() == 1, "The anchors were not read");

			fight.stop("&7Test over.");
			helper.assertTrue(hash(level, at, 60) != before, "The ground was put back before the linger time");
			helper.runAfterDelay(ArenaFight.LINGER_TICKS + 60, () -> {
				helper.assertTrue(hash(level, at, 60) == before, "The ground was not put back as it was");
				helper.assertTrue(!siteAt(at), "The record was left behind");
				helper.succeed();
			});
		});
	}

	@GameTest(maxTicks = 400)
	public void aPlotIsRaisedSunkAndBroughtBackWithItsOwnBlocks(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos at = away(1);
		pad(level, at, HALF);
		helper.runAfterDelay(10, () -> {
			Benchmark fight = new Benchmark(level, centre(at), 1);
			helper.assertTrue(fight.launch() == null, "The fight did not start on flat ground");
			Benchmark.Plot plot = fight.plots().stream().filter(each -> each.box.minX() != fight.arena().plot(2, 2).minX() || each.box.minZ() != fight.arena().plot(2, 2).minZ()).findFirst().orElseThrow();
			int ground = fight.arena().ground();
			int x = plot.box.minX() + 3;
			int z = plot.box.minZ() + 3;
			int i = plot.index(x, z);
			BlockPos surface = new BlockPos(x, ground, z);
			int level0 = hash(level, at, ground);
			fight.shift(plot, 1, 1);
			helper.runAfterDelay(6, () -> {
				helper.assertTrue(plot.level == 1 && plot.offset == 2 && !plot.moving, "The plot is at " + plot.offset);
				helper.assertTrue(level.getBlockState(surface.above(2)) == plot.top[i], "The surface did not move up two blocks");
				helper.assertTrue(level.getBlockState(surface.above(3)).isAir(), "Something stands above the raised surface");
				fight.shift(plot, -1, 1);
				helper.runAfterDelay(10, () -> {
					helper.assertTrue(plot.level == -1 && plot.offset == -2 && !plot.moving, "The plot is at " + plot.offset);
					helper.assertTrue(level.getBlockState(surface.below(2)) == plot.top[i], "The surface did not move down two blocks");
					helper.assertTrue(level.getBlockState(surface).isAir() && level.getBlockState(surface.below()).isAir(), "The sunk plot has no pit");
					fight.shift(plot, 0, 1);
					helper.runAfterDelay(8, () -> {
						helper.assertTrue(plot.level == 0 && plot.offset == 0, "The plot is at " + plot.offset);
						helper.assertTrue(hash(level, at, ground) == level0, "The plot did not come back with the blocks it had");
						fight.stop("&7Test over.");
						Arenas.restore(fight.arena(), true);
						helper.succeed();
					});
				});
			});
		});
	}

	@GameTest(maxTicks = 400)
	public void aHitFromAPlotAtTheDatumDoesFourTimesTheDamage(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos at = away(2);
		pad(level, at, HALF);
		helper.runAfterDelay(10, () -> {
			Benchmark fight = new Benchmark(level, centre(at), 1);
			helper.assertTrue(fight.launch() == null, "The fight did not start on flat ground");
			Arenas.Arena arena = fight.arena();
			int ground = arena.ground();
			Benchmark.Plot raised = fight.plots().get(0);
			fight.shift(raised, 1, 1);
			helper.runAfterDelay(6, () -> {
				helper.assertTrue(fight.datum() == 0 && raised.level == 1, "The datum is " + fight.datum() + " and the plot is at " + raised.level);
				ServerPlayer right = player(helper, "OnDatum");
				ServerPlayer wrong = player(helper, "OffDatum");
				Benchmark.Plot level0 = fight.plots().get(1);
				right.setPos(level0.centreX(), ground + 1, level0.centreZ());
				wrong.setPos(raised.centreX(), ground + 3, raised.centreZ());
				helper.assertTrue(fight.onDatum(right) && !fight.onDatum(wrong), "The plots were not told apart");
				double start = Vitals.hp(fight.boss());
				Damage.deal(fight.boss(), right, Hit.trueDamage(1000).ignoringIFrames());
				double full = start - Vitals.hp(fight.boss());
				double mid = Vitals.hp(fight.boss());
				Damage.deal(fight.boss(), wrong, Hit.trueDamage(1000).ignoringIFrames());
				double quarter = mid - Vitals.hp(fight.boss());
				helper.assertTrue(full > 0 && Math.abs(full - 4 * quarter) < 1e-6 * Math.max(1, full), "A hit from the datum did " + full + " and one from another plot did " + quarter);
				fight.stop("&7Test over.");
				Arenas.restore(arena, true);
				helper.succeed();
			});
		});
	}

	@GameTest(maxTicks = 200)
	public void waterRefusesTheArenaAndNothingStarts(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos at = away(3);
		pad(level, at, HALF);
		for (int x = at.getX() - 10; x <= at.getX() + 10; x++) {
			for (int z = at.getZ() - 10; z <= at.getZ() + 10; z++) {
				level.setBlock(new BlockPos(x, 60, z), Blocks.WATER.defaultBlockState(), Block.UPDATE_CLIENTS);
			}
		}
		helper.runAfterDelay(10, () -> {
			Benchmark fight = new Benchmark(level, centre(at), 1);
			String why = fight.launch();
			helper.assertTrue(why != null && why.contains("water"), "The refusal was " + why);
			helper.assertTrue(!BossFight.active().contains(fight), "A refused fight is running");
			helper.assertTrue(!siteAt(at), "A refused fight left a site");
			helper.succeed();
		});
	}

	/** Whether an arena is on record in this test's own lane. The tests run side by side, so the others may have one standing. */
	private static boolean siteAt(BlockPos at) {
		return com.civilcraft.world.structure.Structures.sites().stream().anyMatch(site -> site.spec.equals(Benchmark.SPEC)
			&& Math.abs(site.centreX() - at.getX()) < 100 && Math.abs(site.centreZ() - at.getZ()) < 100);
	}

	private static BlockPos away(int lane) {
		BlockPos capitol = Capitol.center();
		return new BlockPos(capitol.getX() + AWAY, 61, capitol.getZ() - AWAY - lane * 400);
	}

	private static Vec3 centre(BlockPos at) {
		return new Vec3(at.getX() + 0.5, 61, at.getZ() + 0.5);
	}

	/** Loads the chunks round {@code centre} and makes the ground there flat: stone to y 60 and air above. */
	private static void pad(ServerLevel level, BlockPos centre, int half) {
		for (int x = centre.getX() - half; x <= centre.getX() + half; x++) {
			for (int z = centre.getZ() - half; z <= centre.getZ() + half; z++) {
				level.setChunkForced(x >> 4, z >> 4, true);
				level.getChunk(x >> 4, z >> 4);
				for (int y = 50; y <= 120; y++) {
					level.setBlock(new BlockPos(x, y, z), y <= 60 ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
				}
			}
		}
	}

	/** Every block of the arena's footprint from eight under the ground course to sixteen over it. */
	private static int hash(ServerLevel level, BlockPos centre, int ground) {
		int hash = 17;
		for (int y = ground - 8; y <= ground + 16; y++) {
			for (int z = centre.getZ() - 21; z <= centre.getZ() + 21; z++) {
				for (int x = centre.getX() - 21; x <= centre.getX() + 21; x++) {
					net.minecraft.world.level.block.state.BlockState state = level.getBlockState(new BlockPos(x, y, z));
					// The game itself turns grass to dirt and back while a test waits, which is nothing the arena did.
					hash = hash * 31 + (state.is(Blocks.GRASS_BLOCK) ? Blocks.DIRT.defaultBlockState() : state).hashCode();
				}
			}
		}
		return hash;
	}

	private static ServerPlayer player(GameTestHelper helper, String name) {
		MinecraftServer server = helper.getLevel().getServer();
		CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), name), false);
		ServerPlayer player = new ServerPlayer(server, helper.getLevel(), cookie.gameProfile(), cookie.clientInformation());
		Connection connection = new Connection(PacketFlow.SERVERBOUND);
		new EmbeddedChannel(connection);
		new ServerGamePacketListenerImpl(server, connection, player, cookie);
		return player;
	}
}
