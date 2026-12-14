package com.civilcraft.world.boss;

import com.civilcraft.mobs.boss.BossFight;
import com.civilcraft.stats.Vitals;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.world.capitol.Capitol;
import com.civilcraft.world.structure.Arenas;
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
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Highwater's tide: water put in the basin and taken out again, the tenth it takes in water, and the ground left as it was. */
public class HighwaterTest {
	private static final int AWAY = 9000;
	private static final int HALF = 34;

	private static BlockPos away(int lane) {
		BlockPos capitol = Capitol.center();
		return new BlockPos(capitol.getX() + AWAY, 61, capitol.getZ() - AWAY - lane * 400);
	}

	@GameTest(maxTicks = 1400)
	public void theTideComesInByItselfAndTheGroundIsLeftAsItWas(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos at = away(10);
		pad(level, at, HALF);
		helper.runAfterDelay(10, () -> {
			int before = hash(level, at, 61);
			Highwater fight = new Highwater(level, centre(at), 1);
			helper.assertTrue(fight.launch() == null, "The fight did not start on flat ground: " + fight.refusal());
			int placed = hash(level, at, 61);
			helper.runAfterDelay(200, () -> {
				helper.assertTrue(fight.top() >= 1, "The tide did not start: it stands at " + fight.top());
				helper.assertTrue(water(level, at, 61 + fight.top() + 1, 90) == 0, "Water stands above the mark");
				helper.assertTrue(water(level, at, 61, 61 + fight.top()) > 100, "There is no water in the basin");
				fight.stop("&7Test over.");
				helper.assertTrue(water(level, at, 40, 110) == 0, "Water was left in the footprint when the fight ended");
				helper.assertTrue(hash(level, at, 61) == placed, "The harbour is not as it was placed");
				helper.runAfterDelay(ArenaFight.LINGER_TICKS + 60, () -> {
					helper.assertTrue(hash(level, at, 61) == before, "The ground was not put back as it was");
					helper.succeed();
				});
			});
		});
	}

	@GameTest(maxTicks = 400)
	public void theTideFillsAndEmptiesTheBasinALayerAtATime(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos at = away(11);
		pad(level, at, HALF);
		helper.runAfterDelay(10, () -> {
			Highwater fight = new Highwater(level, centre(at), 1);
			helper.assertTrue(fight.launch() == null, "The fight did not start on flat ground: " + fight.refusal());
			int ground = fight.arena().ground();
			int placed = hash(level, at, ground);
			fight.setTop(3);
			int shelf = water(level, at, ground, ground + 3);
			helper.assertTrue(shelf > 100 && water(level, at, ground + 4, ground + 12) == 0, "The floor mark holds " + shelf + " blocks and some above the shelf");
			fight.setTop(6);
			int quay = water(level, at, ground, ground + 12);
			helper.assertTrue(quay > shelf && water(level, at, ground + 7, ground + 12) == 0, "The shelf mark holds " + quay + " blocks or some above the quay");
			helper.runAfterDelay(30, () -> {
				helper.assertTrue(water(level, at, ground + 7, ground + 12) == 0, "The water spread above the quay");
				helper.assertTrue(outside(level, fight.arena(), ground) == 0, "Water ran out over the wall");
				fight.setTop(0);
				helper.assertTrue(water(level, at, ground - 4, ground + 12) == 0, "Water is left in the basin");
				helper.assertTrue(hash(level, at, ground) == placed, "The basin is not as it was placed");
				fight.stop("&7Test over.");
				Arenas.restore(fight.arena(), true);
				helper.succeed();
			});
		});
	}

	@GameTest(maxTicks = 300)
	public void theBossTakesATenthInWaterAndEverythingOnDryGround(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos at = away(12);
		pad(level, at, HALF);
		helper.runAfterDelay(10, () -> {
			Highwater fight = new Highwater(level, centre(at), 1);
			helper.assertTrue(fight.launch() == null, "The fight did not start on flat ground");
			Arenas.Arena arena = fight.arena();
			ServerPlayer hitter = player(helper, "Hitter");
			BlockPos floor = arena.cell(22, 1, 18);
			fight.setTop(6);
			fight.boss().setPos(floor.getX() + 0.5, arena.ground() + 6.89, floor.getZ() + 0.5);
			helper.assertTrue(fight.inWater(), "The boss is not in water at the shelf mark");
			double start = Vitals.hp(fight.boss());
			Damage.deal(fight.boss(), hitter, Hit.trueDamage(1000).ignoringIFrames());
			double wet = start - Vitals.hp(fight.boss());
			fight.setTop(0);
			fight.boss().setPos(floor.getX() + 0.5, floor.getY(), floor.getZ() + 0.5);
			helper.assertTrue(!fight.inWater(), "The boss is in water with the tide out");
			double mid = Vitals.hp(fight.boss());
			Damage.deal(fight.boss(), hitter, Hit.trueDamage(1000).ignoringIFrames());
			double dry = mid - Vitals.hp(fight.boss());
			helper.assertTrue(wet > 0 && Math.abs(dry - 10 * wet) < 1e-4 * dry, "In water it took " + wet + " and on dry ground " + dry);
			fight.stop("&7Test over.");
			Arenas.restore(arena, true);
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 300)
	public void enoughBollardsMakeItFastForTheCrowd(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos at = away(13);
		pad(level, at, HALF);
		helper.runAfterDelay(10, () -> {
			Highwater fight = new Highwater(level, centre(at), 9);
			helper.assertTrue(fight.launch() == null, "The fight did not start on flat ground");
			helper.assertTrue(Highwater.bollardsNeeded(fight.counted()) == 3, "Nine fighters need " + Highwater.bollardsNeeded(fight.counted()) + " bollards");
			fight.tie(0);
			fight.tie(1);
			helper.assertTrue(!fight.moored(), "Two bollards held nine fighters' boss");
			fight.tie(1);
			helper.assertTrue(!fight.moored(), "The same bollard counted twice");
			fight.tie(2);
			helper.assertTrue(fight.moored(), "Three bollards did not make it fast");
			fight.stop("&7Test over.");
			Arenas.restore(fight.arena(), true);
			helper.succeed();
		});
	}

	/** Water blocks in the footprint column range from y {@code low} to {@code high}. */
	private static int water(ServerLevel level, BlockPos centre, int low, int high) {
		int count = 0;
		for (int y = low; y <= high; y++) {
			for (int z = centre.getZ() - 20; z <= centre.getZ() + 20; z++) {
				for (int x = centre.getX() - 24; x <= centre.getX() + 24; x++) {
					count += level.getFluidState(new BlockPos(x, y, z)).is(FluidTags.WATER) ? 1 : 0;
				}
			}
		}
		return count;
	}

	/** Water in a margin of ten blocks round the footprint. */
	private static int outside(ServerLevel level, Arenas.Arena arena, int ground) {
		var box = arena.footprint();
		int count = 0;
		for (int y = ground - 3; y <= ground + 12; y++) {
			for (int z = (int) box.minZ - 10; z < box.maxZ + 10; z++) {
				for (int x = (int) box.minX - 10; x < box.maxX + 10; x++) {
					boolean in = x >= box.minX && x < box.maxX && z >= box.minZ && z < box.maxZ;
					count += !in && level.getFluidState(new BlockPos(x, y, z)).is(FluidTags.WATER) ? 1 : 0;
				}
			}
		}
		return count;
	}

	/** Every block of the footprint from eight under the ground course to sixteen over it. */
	private static int hash(ServerLevel level, BlockPos centre, int ground) {
		int hash = 17;
		for (int y = ground - 8; y <= ground + 16; y++) {
			for (int z = centre.getZ() - 20; z <= centre.getZ() + 20; z++) {
				for (int x = centre.getX() - 24; x <= centre.getX() + 24; x++) {
					hash = hash * 31 + level.getBlockState(new BlockPos(x, y, z)).hashCode();
				}
			}
		}
		return hash;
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
