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

/** The Second Sun's shadow drawn on the dial and moved, Glare in light and shade, and the floor left as it was. */
public class SecondSunTest {
	private static final int AWAY = 12000;
	private static final int HALF = 30;

	private static BlockPos away(int lane) {
		BlockPos capitol = Capitol.center();
		return new BlockPos(capitol.getX() + AWAY, 61, capitol.getZ() - AWAY - lane * 400);
	}

	@GameTest(maxTicks = 900)
	public void theShadowIsDrawnMovesAndTheFloorComesBack(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos at = away(20);
		pad(level, at, HALF);
		helper.runAfterDelay(10, () -> {
			int before = hash(level, at, 61);
			SecondSun fight = new SecondSun(level, centre(at), 1);
			helper.assertTrue(fight.launch() == null, "The fight did not start on flat ground: " + fight.refusal());
			Arenas.Arena arena = fight.arena();
			int placed = hash(level, at, arena.ground());
			BlockPos middle = arena.dialCentre();
			double cx = middle.getX() + 0.5;
			double cz = middle.getZ() + 0.5;
			helper.assertTrue(arena.hours().size() == 12 && arena.dial().rings().size() == 3, "The dial anchors were not read");
			int written = fight.redraw(0);
			int wedge = fight.darkCells();
			helper.assertTrue(wedge > 100 && written == wedge, "The wedge has " + wedge + " cells and " + written + " were written");
			helper.assertTrue(dark(level, arena, cx - 10, cz) && !dark(level, arena, cx + 10, cz), "The shadow is not on the far side of the sun");
			double perimeter = Math.PI * 19.5 * 19.5 / 3;
			helper.assertTrue(wedge < perimeter * 0.9, "The wedge is too wide: " + wedge + " cells");
			int moved = fight.redraw(Math.PI / 2);
			helper.assertTrue(moved > 0 && moved <= wedge + fight.darkCells(), "Moving the shadow wrote " + moved + " cells from " + wedge);
			helper.assertTrue(dark(level, arena, cx, cz - 10) && !dark(level, arena, cx - 10, cz), "The shadow did not follow the sun");
			int nudge = fight.redraw(Math.PI / 2 + 0.17);
			helper.assertTrue(nudge > 0 && nudge < wedge / 2, "A small turn of the sun wrote " + nudge + " cells");
			helper.assertTrue(fight.redraw(Math.PI / 2 + 0.17) == 0, "Drawing the same shadow again wrote cells");
			fight.stop("&7Test over.");
			helper.assertTrue(hash(level, at, arena.ground()) == placed, "The floor is not as it was when the fight ended");
			helper.runAfterDelay(ArenaFight.LINGER_TICKS + 60, () -> {
				helper.assertTrue(hash(level, at, 61) == before, "The ground was not put back as it was");
				helper.succeed();
			});
		});
	}

	@GameTest(maxTicks = 300)
	public void lightBuildsGlareAndShadowDoesNot(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos at = away(21);
		pad(level, at, HALF);
		helper.runAfterDelay(10, () -> {
			SecondSun fight = new SecondSun(level, centre(at), 1);
			helper.assertTrue(fight.launch() == null, "The fight did not start on flat ground");
			Arenas.Arena arena = fight.arena();
			BlockPos middle = arena.dialCentre();
			double cx = middle.getX() + 0.5;
			double cz = middle.getZ() + 0.5;
			fight.redraw(0);
			helper.assertTrue(!fight.shaded(cx + 8, cz) && fight.shaded(cx - 8, cz), "Light and shade are the wrong way round");
			ServerPlayer lit = player(helper, "InLight");
			ServerPlayer shaded = player(helper, "InShadow");
			lit.setPos(cx + 8, arena.ground() + 1, cz);
			shaded.setPos(cx - 8, arena.ground() + 1, cz);
			for (int i = 0; i < 3; i++) {
				fight.glareTick(lit);
				fight.glareTick(shaded);
			}
			helper.assertTrue(fight.glare(lit) == 3 && fight.glare(shaded) == 0, "Glare is " + fight.glare(lit) + " in light and " + fight.glare(shaded) + " in shadow");
			double start = Vitals.hp(fight.boss());
			Damage.deal(fight.boss(), shaded, Hit.trueDamage(1000).ignoringIFrames());
			double clear = start - Vitals.hp(fight.boss());
			double mid = Vitals.hp(fight.boss());
			Damage.deal(fight.boss(), lit, Hit.trueDamage(1000).ignoringIFrames());
			double dazzled = mid - Vitals.hp(fight.boss());
			helper.assertTrue(clear > 0 && Math.abs(dazzled - clear * 0.85) < 1e-4 * clear, "A fighter in shadow did " + clear + " and one with Glare 3 did " + dazzled);
			fight.glareTick(lit);
			lit.setPos(cx - 8, arena.ground() + 1, cz);
			fight.glareTick(lit);
			helper.assertTrue(fight.glare(lit) == 2, "Shadow drained Glare to " + fight.glare(lit));
			fight.stop("&7Test over.");
			Arenas.restore(arena, true);
			helper.succeed();
		});
	}

	private static boolean dark(ServerLevel level, Arenas.Arena arena, double x, double z) {
		return level.getBlockState(new BlockPos((int) Math.floor(x), arena.ground() + arena.dial().floorY(), (int) Math.floor(z))).is(Blocks.BLACKSTONE);
	}

	/** Every block of the footprint from eight under the ground course to sixteen over it. */
	private static int hash(ServerLevel level, BlockPos centre, int ground) {
		int hash = 17;
		for (int y = ground - 8; y <= ground + 16; y++) {
			for (int z = centre.getZ() - 22; z <= centre.getZ() + 22; z++) {
				for (int x = centre.getX() - 22; x <= centre.getX() + 22; x++) {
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
