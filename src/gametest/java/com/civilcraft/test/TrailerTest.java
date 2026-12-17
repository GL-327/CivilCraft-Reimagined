package com.civilcraft.test;

import com.civilcraft.items.CustomItems;
import com.civilcraft.mobs.MobTiers;
import com.civilcraft.mobs.MobType;
import com.civilcraft.mobs.Mobs;
import com.civilcraft.mobs.boss.BossFight;
import com.civilcraft.world.capitol.Capitol;
import com.civilcraft.world.copies.Copies;
import com.civilcraft.world.copies.Copy;
import com.civilcraft.world.copies.CopySites;
import com.civilcraft.world.copies.CopyWorlds;
import com.civilcraft.world.ore.VoidOre;
import com.mojang.blaze3d.platform.InputConstants;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.CameraType;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * Films the trailer: each shot is a camera path flown by the spectator one screenshot per frame at 1920x1080, into
 * trailer/frames/&lt;shot&gt;/0000.png. {@code -Ptests=trailer} films all of it, {@code trailer-capitol}, {@code trailer-ui} and the other
 * part names one part, and adding {@code trailer-scout} takes three stills a shot instead. CC_SHOTS picks shots by name (a trailing
 * star matches a prefix), CC_COPIES and CC_BOSSES pick copies by number and CC_TRAILER_OUT moves the frames.
 */
public class TrailerTest implements FabricClientGameTest {
	private static final int FPS = 24;
	private static final int WIDTH = 1920;
	private static final int HEIGHT = 1080;
	private static final List<String> COPIES = List.of("4", "16", "19", "27", "35", "40", "52", "63", "74", "79", "85", "91", "104", "124");
	private static final List<String> BOSSES = List.of("16", "40", "91");

	private static boolean stills;
	private static Path out;
	private static Set<String> onlyShots;
	private static final List<String> failures = new ArrayList<>();

	@Override
	public void runTest(ClientGameTestContext context) {
		List<String> parts = Stream.of("capitol", "ui", "mobs", "drill", "drift", "fish", "death", "end", "copies")
			.filter(part -> TestClient.selected("trailer") || TestClient.selected("trailer-" + part)).toList();
		if (parts.isEmpty()) return;
		stills = TestClient.selected("trailer-scout");
		String dir = System.getenv("CC_TRAILER_OUT");
		out = dir != null && !dir.isBlank() ? Path.of(dir) : Path.of(System.getProperty("user.dir")).resolve("../../../trailer/frames").normalize();
		String shots = System.getenv("CC_SHOTS");
		onlyShots = shots == null || shots.isBlank() ? null : Set.of(shots.split(","));
		System.out.println("[trailer] parts " + parts + " into " + out + (stills ? " as stills" : ""));
		TestClient.quiet(context);
		// Resizing the window on the hidden desktop loses the Vulkan device, so only the screenshots are drawn at 1920x1080.
		if (System.getenv("CC_RESIZE") != null) {
			context.getInput().resizeWindow(WIDTH, HEIGHT);
		}
		context.runOnClient(client -> {
			client.options.fov().set(70);
			client.options.bobView().set(false);
			client.options.damageTiltStrength().set(0.0);
		});

		try (TestSingleplayerContext world = context.worldBuilder().setUseConsistentSettings(false).adjustSettings(settings -> {
			settings.setSeed("civilcraft-bot");
			settings.setAllowCommands(true);
		}).create()) {
			TestServerContext server = world.getServer();
			settle(world);
			context.runOnClient(client -> client.options.renderDistance().set(10));
			for (String rule : new String[] {"spawn_mobs false", "advance_time false", "advance_weather false", "send_command_feedback false",
				"immediate_respawn true", "show_death_messages false"}) {
				server.runCommand("gamerule " + rule);
			}
			server.runCommand("time set noon");
			server.runCommand("execute as @a run tester off");
			Scene scene = new Scene(context, world, server);
			scene.hud(false);
			for (String part : parts) {
				try {
					switch (part) {
						case "capitol" -> capitol(scene);
						case "ui" -> ui(scene);
						case "mobs" -> mobs(scene);
						case "drill" -> drill(scene);
						case "drift" -> drift(scene);
						case "fish" -> fish(scene);
						case "death" -> death(scene);
						case "end" -> end(scene);
						case "copies" -> copies(scene);
						default -> throw new IllegalStateException(part);
					}
				} catch (RuntimeException | AssertionError error) {
					failures.add(part + ": " + error);
					error.printStackTrace();
				}
				scene.reset();
			}
		}
		System.out.println("[trailer] done, " + failures.size() + " failures");
		failures.forEach(each -> System.out.println("[trailer] FAILED " + each));
	}

	// ------------------------------------------------------------------ the camera

	/** Where the eye is and where it looks. */
	record Cam(double x, double y, double z, float yaw, float pitch) {
		static Cam look(double x, double y, double z, double tx, double ty, double tz) {
			double dx = tx - x;
			double dy = ty - y;
			double dz = tz - z;
			float yaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90);
			float pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
			return new Cam(x, y, z, yaw, pitch);
		}
	}

	/** A camera path over a shot, from t = 0 to t = 1. */
	interface Shot {
		Cam at(double t);
	}

	static double smooth(double t) {
		t = Math.clamp(t, 0, 1);
		return t * t * t * (t * (t * 6 - 15) + 10);
	}

	/** Gentler than smoothstep at the ends: mostly a steady glide that eases in and out. */
	static double glide(double t) {
		t = Math.clamp(t, 0, 1);
		double edge = 0.22;
		double v = 1 / (1 - edge);
		if (t < edge) {
			return v * t * t / (2 * edge);
		}
		if (t > 1 - edge) {
			double u = 1 - t;
			return 1 - v * u * u / (2 * edge);
		}
		return v * (t - edge / 2);
	}

	static double lerp(double a, double b, double t) {
		return a + (b - a) * t;
	}

	static float lerpYaw(float a, float b, double t) {
		float delta = ((b - a) % 360 + 540) % 360 - 180;
		return (float) (a + delta * t);
	}

	static Shot line(Cam a, Cam b) {
		return t -> {
			double e = glide(t);
			return new Cam(lerp(a.x, b.x, e), lerp(a.y, b.y, e), lerp(a.z, b.z, e), lerpYaw(a.yaw, b.yaw, e), (float) lerp(a.pitch, b.pitch, e));
		};
	}

	/** Moves from a to b while always looking at a point that itself slides from ta to tb. */
	static Shot track(Vec3 a, Vec3 b, Vec3 ta, Vec3 tb) {
		return t -> {
			double e = glide(t);
			Vec3 p = a.lerp(b, e);
			Vec3 l = ta.lerp(tb, e);
			return Cam.look(p.x, p.y, p.z, l.x, l.y, l.z);
		};
	}

	/** A Catmull-Rom curve through the points, looking at the target. */
	static Shot spline(Vec3 target, Vec3... points) {
		return t -> {
			Vec3 p = curve(points, glide(t));
			return Cam.look(p.x, p.y, p.z, target.x, target.y, target.z);
		};
	}

	static Vec3 curve(Vec3[] p, double t) {
		int segments = p.length - 1;
		double f = Math.clamp(t, 0, 1) * segments;
		int i = Math.min((int) f, segments - 1);
		double u = f - i;
		Vec3 p0 = p[Math.max(i - 1, 0)];
		Vec3 p1 = p[i];
		Vec3 p2 = p[i + 1];
		Vec3 p3 = p[Math.min(i + 2, segments)];
		double u2 = u * u;
		double u3 = u2 * u;
		return new Vec3(
			0.5 * (2 * p1.x + (-p0.x + p2.x) * u + (2 * p0.x - 5 * p1.x + 4 * p2.x - p3.x) * u2 + (-p0.x + 3 * p1.x - 3 * p2.x + p3.x) * u3),
			0.5 * (2 * p1.y + (-p0.y + p2.y) * u + (2 * p0.y - 5 * p1.y + 4 * p2.y - p3.y) * u2 + (-p0.y + 3 * p1.y - 3 * p2.y + p3.y) * u3),
			0.5 * (2 * p1.z + (-p0.z + p2.z) * u + (2 * p0.z - 5 * p1.z + 4 * p2.z - p3.z) * u2 + (-p0.z + 3 * p1.z - 3 * p2.z + p3.z) * u3));
	}

	/** Circles the target: radius r1 to r2, height above the target's y h1 to h2, from angle a1 to a2 in degrees. */
	static Shot orbit(Vec3 centre, Vec3 target, double r1, double r2, double h1, double h2, double a1, double a2) {
		return t -> {
			double e = glide(t);
			double angle = Math.toRadians(lerp(a1, a2, e));
			double r = lerp(r1, r2, e);
			double x = centre.x + Math.cos(angle) * r;
			double z = centre.z + Math.sin(angle) * r;
			return Cam.look(x, centre.y + lerp(h1, h2, e), z, target.x, target.y, target.z);
		};
	}

	static double angleTo(Vec3 from, Vec3 to) {
		return Math.toDegrees(Math.atan2(to.z - from.z, to.x - from.x));
	}

	/** What a shot needs: the test context, the world and a few helpers that move the camera and film. */
	static final class Scene {
		final ClientGameTestContext context;
		final TestSingleplayerContext world;
		final TestServerContext server;
		boolean hudShown;

		Scene(ClientGameTestContext context, TestSingleplayerContext world, TestServerContext server) {
			this.context = context;
			this.world = world;
			this.server = server;
		}

		void command(String command) {
			server.runCommand(command);
		}

		void as(String command) {
			server.runCommand("execute as @a run " + command);
		}

		void hud(boolean shown) {
			hudShown = shown;
			context.runOnClient(client -> {
				if (client.gui.hud.isHidden() == shown) {
					client.gui.hud.toggle();
				}
			});
		}

		void view(CameraType type) {
			context.runOnClient(client -> client.options.setCameraType(type));
		}

		void reset() {
			try {
				context.getInput().releaseMouse(InputConstants.MOUSE_BUTTON_RIGHT);
				context.getInput().pressKey(InputConstants.KEY_ESCAPE);
				context.waitTicks(3);
				context.runOnClient(client -> {
					if (client.gui.screen() != null) {
						client.gui.setScreen(null);
					}
				});
				view(CameraType.FIRST_PERSON);
				hud(false);
				command("weather clear");
			} catch (RuntimeException error) {
				failures.add("reset: " + error);
			}
		}

		/** Puts the eye exactly here with nothing to interpolate from, so every delta renders the same spot. */
		void place(Cam cam) {
			context.runOnClient(client -> {
				LocalPlayer player = client.player;
				if (player == null) {
					return;
				}
				double y = cam.y - player.getEyeHeight();
				player.snapTo(cam.x, y, cam.z, cam.yaw, cam.pitch);
				player.xo = player.xOld = cam.x;
				player.yo = player.yOld = y;
				player.zo = player.zOld = cam.z;
				player.yRotO = cam.yaw;
				player.xRotO = cam.pitch;
				player.setYHeadRot(cam.yaw);
				player.yHeadRotO = cam.yaw;
				player.setYBodyRot(cam.yaw);
				player.yBodyRotO = cam.yaw;
				player.setDeltaMovement(Vec3.ZERO);
			});
		}

		/** Makes every chunk within sight of the path on the server first, then flies it once so they are sent and drawn. */
		void warm(Shot shot) {
			Set<Long> chunks = new java.util.HashSet<>();
			int reach = 10;
			for (int i = 0; i <= 12; i++) {
				Cam cam = shot.at(i / 12.0);
				int cx = (int) Math.floor(cam.x) >> 4;
				int cz = (int) Math.floor(cam.z) >> 4;
				for (int dx = -reach; dx <= reach; dx++) {
					for (int dz = -reach; dz <= reach; dz++) {
						if (dx * dx + dz * dz <= reach * reach) {
							chunks.add((long) (cx + dx) << 32 | (cz + dz) & 0xFFFFFFFFL);
						}
					}
				}
			}
			long start = System.nanoTime();
			server.runOnServer(s -> {
				ServerLevel level = s.getPlayerList().getPlayers().getFirst().level();
				for (long packed : chunks) {
					level.getChunk((int) (packed >> 32), (int) packed);
				}
			});
			System.out.printf(Locale.ROOT, "[trailer] made %d chunks in %.1f s%n", chunks.size(), (System.nanoTime() - start) / 1e9);
			place(shot.at(0));
			context.waitTicks(30);
			settle(world);
			for (int i = 0; i <= 6; i++) {
				place(shot.at(i / 6.0));
				context.waitTicks(i == 0 ? 10 : 5);
			}
			place(shot.at(0));
			context.waitTicks(20);
			settle(world);
			place(shot.at(0));
			context.waitTicks(5);
		}

		/** The ground under each point of the path, so the camera can be lifted over hills it would cut through. */
		Shot lifted(Shot shot, double clearance) {
			int n = 40;
			double[][] points = new double[n + 1][];
			for (int i = 0; i <= n; i++) {
				Cam cam = shot.at(i / (double) n);
				points[i] = new double[] {cam.x, cam.y, cam.z};
			}
			int[] ground = server.computeOnServer(s -> {
				ServerLevel level = s.getPlayerList().getPlayers().getFirst().level();
				int[] heights = new int[n + 1];
				for (int i = 0; i <= n; i++) {
					int top = level.getMinY();
					for (int dx = -2; dx <= 2; dx += 2) {
						for (int dz = -2; dz <= 2; dz += 2) {
							top = Math.max(top, top(level, (int) Math.floor(points[i][0]) + dx, (int) Math.floor(points[i][2]) + dz));
						}
					}
					heights[i] = top;
				}
				return heights;
			});
			double[] lift = new double[n + 1];
			for (int i = 0; i <= n; i++) {
				lift[i] = Math.clamp(ground[i] + clearance - points[i][1], 0, 60);
			}
			double[] held = new double[n + 1];
			for (int i = 0; i <= n; i++) {
				for (int j = Math.max(0, i - 4); j <= Math.min(n, i + 4); j++) {
					held[i] = Math.max(held[i], lift[j]);
				}
			}
			double[] eased = new double[n + 1];
			for (int i = 0; i <= n; i++) {
				double sum = 0;
				int count = 0;
				for (int j = Math.max(0, i - 3); j <= Math.min(n, i + 3); j++) {
					sum += held[j];
					count++;
				}
				eased[i] = sum / count;
			}
			double most = Arrays.stream(eased).max().orElse(0);
			if (most > 0.5) {
				System.out.printf(Locale.ROOT, "[trailer] lifted up to %.1f blocks over the ground%n", most);
			}
			return t -> {
				Cam cam = shot.at(t);
				double f = Math.clamp(t, 0, 1) * n;
				int i = Math.min((int) f, n - 1);
				double up = lerp(eased[i], eased[i + 1], f - i);
				return new Cam(cam.x, cam.y + up, cam.z, cam.yaw, cam.pitch);
			};
		}

		boolean wants(String name) {
			return onlyShots == null || onlyShots.stream().anyMatch(each -> each.equals(name) || each.endsWith("*") && name.startsWith(each.substring(0, each.length() - 1)));
		}

		/**
		 * Films the shot: one frame per 1/24 s of world time times speed, the world ticking in between and the frames in
		 * between ticks drawn at their part of a tick. Each frame may run {@code each} first, with its number.
		 */
		void film(String name, double seconds, double speed, Shot shot, FrameHook each) {
			if (!wants(name)) {
				return;
			}
			Path dir = out.resolve(name);
			try {
				Files.createDirectories(dir);
				try (Stream<Path> old = Files.list(dir)) {
					for (Path file : old.toList()) {
						Files.delete(file);
					}
				}
			} catch (IOException e) {
				throw new UncheckedIOException(e);
			}
			if (!hudShown) {
				server.runOnServer(s -> s.getPlayerList().getPlayers().forEach(ServerPlayer::closeContainer));
				context.runOnClient(client -> {
					if (client.gui.screen() != null) {
						client.gui.setScreen(null);
					}
				});
			}
			warm(shot);
			int frames = (int) Math.round(seconds * FPS);
			long start = System.nanoTime();
			if (stills) {
				for (int i = 0; i < 3; i++) {
					place(shot.at(i / 2.0));
					context.waitTicks(i == 0 ? 2 : 12);
					settle(world);
					snap(dir, String.format(Locale.ROOT, "%04d", i), 1f);
				}
			} else {
				int ticked = 0;
				for (int f = 0; f < frames; f++) {
					double t = f / (double) (frames - 1);
					double worldTicks = f * speed * 20.0 / FPS;
					int whole = (int) Math.floor(worldTicks);
					while (ticked < whole) {
						place(shot.at(t));
						context.waitTick();
						ticked++;
					}
					if (each != null) {
						each.run(f, frames);
					}
					place(shot.at(t));
					snap(dir, String.format(Locale.ROOT, "%04d", f), (float) (worldTicks - whole));
				}
			}
			System.out.printf(Locale.ROOT, "[trailer] filmed %s: %d frames in %.0f s%n", name, stills ? 3 : frames, (System.nanoTime() - start) / 1e9);
		}

		void film(String name, double seconds, Shot shot) {
			film(name, seconds, 1, shot, null);
		}

		/** The HUD and menus are laid out for the window, so with them showing the frame is taken at window size. */
		void snap(Path dir, String name, float delta) {
			TestScreenshotOptions options = TestScreenshotOptions.of(name).withDestinationDir(dir).disableCounterPrefix().withDeltaTicks(delta);
			context.takeScreenshot(hudShown ? options : options.withSize(WIDTH, HEIGHT));
		}

		/** One still of whatever is on screen now. */
		void still(String name) {
			if (!wants(name)) {
				return;
			}
			Path dir = out.resolve(name);
			try {
				Files.createDirectories(dir);
			} catch (IOException e) {
				throw new UncheckedIOException(e);
			}
			snap(dir, "0000", 1f);
			System.out.println("[trailer] still " + name);
		}

		<T> T onServer(java.util.function.Function<ServerPlayer, T> what) {
			return server.computeOnServer(s -> what.apply(s.getPlayerList().getPlayers().getFirst()));
		}

		int groundAt(int x, int z) {
			return onServer(player -> top(player.level(), x, z));
		}

		void clearMobs() {
			server.runOnServer(s -> {
				for (ServerLevel level : s.getAllLevels()) {
					List<Entity> all = new ArrayList<>();
					level.getAllEntities().forEach(all::add);
					for (Entity entity : all) {
						if (entity instanceof Mob && !entity.isRemoved()) {
							entity.discard();
						}
					}
				}
			});
		}
	}

	interface FrameHook {
		void run(int frame, int frames);
	}

	static Mob spawn(ServerPlayer player, String id, Vec3 at, int tier, int level, boolean ai, float yaw) {
		MobType type = MobType.byId(id);
		Mob mob = Mobs.spawnConfigured(type, player.level(), at, level, tier, MobTiers.maxHp(type.maxHp(), level, tier), type.damage(), type.scale());
		mob.setNoAi(!ai);
		mob.setYRot(yaw);
		mob.setYHeadRot(yaw);
		mob.setYBodyRot(yaw);
		mob.setPersistenceRequired();
		return mob;
	}

	/** The middle of the flattest dry 32 by 32 patch within the radius, at least 24 blocks from the centre. */
	static BlockPos flattest(ServerLevel level, int cx, int cz, int radius) {
		BlockPos best = null;
		int bestRange = Integer.MAX_VALUE;
		for (int x = cx - radius; x <= cx + radius; x += 16) {
			for (int z = cz - radius; z <= cz + radius; z += 16) {
				if ((x - cx) * (x - cx) + (z - cz) * (z - cz) < 24 * 24) {
					continue;
				}
				int low = Integer.MAX_VALUE;
				int high = Integer.MIN_VALUE;
				boolean wet = false;
				for (int dx = -16; dx <= 16 && !wet; dx += 8) {
					for (int dz = -16; dz <= 24; dz += 8) {
						int h = top(level, x + dx, z + dz);
						low = Math.min(low, h);
						high = Math.max(high, h);
						wet |= !level.getFluidState(new BlockPos(x + dx, h - 1, z + dz)).isEmpty();
					}
				}
				// An empty column reads as the bottom of the world; a hole is no stage.
				if (!wet && low > level.getMinY() + 8 && high - low < bestRange) {
					bestRange = high - low;
					best = new BlockPos(x, top(level, x, z), z);
				}
			}
		}
		return best == null ? new BlockPos(cx, top(level, cx, cz), cz) : best;
	}

	/** The first free block over the ground, making the chunk if it is not there yet (the level's own lookup says the bottom of the world then). */
	static int top(ServerLevel level, int x, int z) {
		var chunk = level.getChunk(x >> 4, z >> 4);
		int mapped = chunk.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x & 15, z & 15) + 1;
		if (mapped > level.getMinY() + 1) {
			return mapped;
		}
		// Some copies make their ground without filling the heightmaps, so those columns are read block by block.
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, level.getMaxY(), z);
		for (; pos.getY() > level.getMinY(); pos.move(0, -1, 0)) {
			if (chunk.getBlockState(pos).isSolid()) {
				return pos.getY() + 1;
			}
		}
		return level.getMinY();
	}

	/** Waits for the chunks around the camera to be drawn, for up to half a minute, and goes on either way. */
	static void settle(TestSingleplayerContext world) {
		try {
			world.getConnection().waitForChunksRender(false, 600);
		} catch (AssertionError slow) {
			System.out.println("[trailer] chunks still drawing after half a minute");
		}
	}

	static Vec3 v(double x, double y, double z) {
		return new Vec3(x, y, z);
	}

	// ------------------------------------------------------------------ the Capitol, its people and the HUD

	private static void capitol(Scene scene) {
		scene.command("gamemode spectator @a");
		BlockPos centre = scene.onServer(player -> Capitol.isDesigned() ? Capitol.center() : null);
		if (centre == null) {
			scene.command("execute as @a at @s run cca capitol set");
			scene.command("execute as @a at @s run cca capitol build");
			waitForCapitol(scene);
			centre = scene.onServer(player -> Capitol.center());
		}
		double x = centre.getX() + 0.5;
		double g = centre.getY();
		double z = centre.getZ() + 0.5;
		System.out.println("[trailer] the Capitol stands at " + centre.toShortString());
		Vec3 hall = v(x, g + 16, z + 40);

		scene.command("time set 12350");
		scene.film("capitol_aerial", 6.5, scene.lifted(spline(hall, v(x + 50, g + 78, z - 105), v(x + 34, g + 60, z - 72), v(x + 12, g + 42, z - 42),
			v(x - 18, g + 31, z - 16)), 6));
		scene.command("time set 2500");
		scene.film("capitol_street", 5.5, track(v(x - 1.5, g + 2.0, z - 34), v(x + 0.5, g + 2.6, z + 14), v(x, g + 9, z + 40), v(x, g + 22, z + 48)));
		scene.film("capitol_hall", 4.5, line(new Cam(x, g + 6.0, z + 38.5, 0, 6), new Cam(x, g + 6.6, z + 46, 0, -4)));
		scene.command("time set 18000");
		scene.film("capitol_night", 6, scene.lifted(orbit(v(x, g, z + 10), v(x, g + 12, z + 14), 120, 95, 58, 44, 210, 280), 6));

		// The HUD: survival, a full hotbar and a purse, walking the forecourt.
		scene.command("time set 4000");
		scene.command("gamemode survival @a");
		scene.command("effect give @a resistance infinite 255 true");
		scene.server.runOnServer(s -> {
			ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
			com.civilcraft.economy.Coins.give(player.getUUID(), 48_250, com.civilcraft.economy.Reason.ADMIN, "trailer");
			String[] hotbar = {"hpebm_mk3", "laser_drill", "chime_blade", "tunnel_device", "chorus_thorn"};
			for (int i = 0; i < hotbar.length; i++) {
				player.getInventory().setItem(i, CustomItems.stack(hotbar[i], 1));
			}
			player.getInventory().setSelectedSlot(2);
		});
		scene.hud(true);
		scene.film("hud_walk", 5, line(new Cam(x - 3, g + 1.62, z - 30, -20, 4), new Cam(x + 1, g + 1.62, z - 8, 10, -6)));

		// M.I.C.A wakes and steps out in front.
		scene.command("tp @a " + x + " " + g + " " + (z - 20) + " 0 0");
		scene.as("mica");
		scene.context.waitTicks(200);
		scene.server.runOnServer(s -> s.getPlayerList().getPlayers().forEach(ServerPlayer::closeContainer));
		scene.context.waitTicks(20);
		scene.as("ai ui on");
		scene.context.waitTicks(30);
		scene.still("mica_ui");
		scene.as("ai how does the bank work");
		scene.context.waitTicks(60);
		Cam here = scene.context.computeOnClient(client -> new Cam(client.player.getX(), client.player.getEyeY(), client.player.getZ(), client.player.getYRot(),
			client.player.getXRot()));
		scene.film("mica", 4, line(here, new Cam(here.x, here.y + 0.1, here.z + 0.8 * Math.cos(Math.toRadians(here.yaw)), here.yaw + 4, here.pitch + 2)));
		scene.hud(false);
		scene.as("ai body off");
		scene.command("effect clear @a");
	}

	private static void waitForCapitol(Scene scene) {
		for (int waited = 0; waited < 12_000; waited += 40) {
			scene.context.waitTicks(40);
			boolean busy = scene.server.computeOnServer(s -> {
				try {
					var method = Class.forName("com.civilcraft.world.capitol.CapitolBuild").getDeclaredMethod("busy");
					method.setAccessible(true);
					return (Boolean) method.invoke(null);
				} catch (ReflectiveOperationException e) {
					throw new IllegalStateException(e);
				}
			});
			if (!busy) {
				System.out.println("[trailer] the Capitol was built in " + waited + " ticks");
				return;
			}
		}
		throw new AssertionError("the Capitol was still being built after ten minutes");
	}

	// ------------------------------------------------------------------ the menus

	private static void ui(Scene scene) {
		scene.command("gamemode survival @a");
		scene.command("time set 5000");
		BlockPos centre = scene.onServer(player -> Capitol.center());
		int standY = scene.groundAt(centre.getX(), centre.getZ() - 12);
		scene.command("tp @a " + (centre.getX() + 0.5) + " " + standY + " " + (centre.getZ() - 11.5) + " 0 -5");
		scene.server.runOnServer(s -> {
			ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
			com.civilcraft.economy.Coins.give(player.getUUID(), 48_250, com.civilcraft.economy.Reason.ADMIN, "trailer");
			for (String id : new String[] {"hpebm_mk3", "laser_drill", "chime_blade", "tunnel_device", "chorus_thorn"}) {
				player.getInventory().add(CustomItems.stack(id, 1));
			}
		});
		scene.hud(true);
		scene.context.waitTicks(40);
		world(scene);
		scene.still("ui_hud");
		for (String command : new String[] {"cc", "recipes", "craft", "pets", "research", "skills", "collections", "bank", "stocks", "bounty", "bestiary",
			"shop", "ah", "upgrades", "mastery", "profile", "wardrobe", "enchant", "gov", "minimap world"}) {
			scene.as(command);
			scene.context.waitTicks(14);
			scene.still("ui_" + command.replace(' ', '_'));
			scene.context.getInput().pressKey(InputConstants.KEY_ESCAPE);
			scene.context.waitTicks(6);
			if (command.equals("minimap world")) {
				scene.as("minimap world");
				scene.context.waitTicks(6);
			}
		}
		scene.hud(false);
	}

	private static void world(Scene scene) {
		settle(scene.world);
	}

	// ------------------------------------------------------------------ mobs, their tiers and the beam

	/** Open ground for the mobs and the drill, out past the Capitol. */
	private static BlockPos field(Scene scene) {
		return scene.onServer(player -> {
			BlockPos from = Capitol.center().offset(260, 0, 40);
			var found = player.level().findClosestBiome3d(holder -> holder.is(net.minecraft.world.level.biome.Biomes.PLAINS)
				|| holder.is(net.minecraft.world.level.biome.Biomes.SAVANNA) || holder.is(net.minecraft.world.level.biome.Biomes.MEADOW), from, 2400, 32, 64);
			BlockPos at = found == null ? from : found.getFirst();
			return new BlockPos(at.getX(), top(player.level(), at.getX(), at.getZ()), at.getZ());
		});
	}

	/** The mobs are filmed on the salt flats of a copy, which are flat and bright enough for the bodies to read. */
	private static void mobs(Scene scene) {
		String where = System.getenv().getOrDefault("CC_MOB_COPY", "16");
		scene.command("gamemode spectator @a");
		scene.command("time set 11000");
		scene.as("cca copy go \"" + where + "\"");
		scene.context.waitTicks(60);
		settle(scene.world);
		Vec3 arrival = scene.context.computeOnClient(client -> client.player.position());
		BlockPos flat = scene.onServer(player -> flattest(player.level(), (int) arrival.x, (int) arrival.z, 160));
		int fx = flat.getX();
		int fz = flat.getZ();
		int gy = flat.getY();
		System.out.println("[trailer] the field is at " + flat.toShortString() + " in copy " + where);
		// Spectators see through the mobs' own invisible bodies to the vanilla ones under them, so the mobs are filmed in creative.
		scene.command("gamemode creative @a");
		scene.command(String.format(Locale.ROOT, "execute as @a at @s run tp @s %d %d %d", fx, gy + 4, fz));
		scene.context.waitTicks(30);
		settle(scene.world);

		String[] line = {"doors_steward", "coldfire_stoker", "bonewood_searcher", "fairground_barker", "blank_corrector", "bottom_inspector", "faller_cutter"};
		int[] tiers = {3, 5, 6, 7, 8, 9, 10};
		scene.server.runOnServer(s -> {
			ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
			for (int i = 0; i < line.length; i++) {
				spawn(player, line[i], v(fx - 9 + i * 3 + 0.5, top(player.level(), fx - 9 + i * 3, fz), fz + 0.5), tiers[i], 20 + i * 12, false, 180);
			}
		});
		scene.context.waitTicks(20);
		scene.film("mob_lineup", 6, track(v(fx - 13, gy + 1.3, fz - 5.5), v(fx + 12, gy + 1.5, fz - 5.0), v(fx - 7, gy + 1.7, fz), v(fx + 13, gy + 1.7, fz)));
		scene.film("mob_heroes", 5, track(v(fx - 1, gy + 0.6, fz - 3.2), v(fx + 4, gy + 0.9, fz - 3.6), v(fx - 2.5, gy + 2.1, fz), v(fx + 6.5, gy + 1.9, fz)));
		scene.clearMobs();

		// A charge: the camera is the target and backs off as they come.
		scene.command("gamemode survival @a");
		scene.command("effect give @a resistance infinite 255 true");
		scene.command("time set 12300");
		scene.command(String.format(Locale.ROOT, "execute as @a at @s run tp @s %.1f %d %.1f 0 0", fx + 0.5, gy, fz - 12.5));
		scene.context.waitTicks(10);
		String[] chargers = {"coldfire_sweep", "thunderhoof", "faller_ropehand", "stone_colossus", "bottom_porter", "battering_ram", "drysea_netman"};
		scene.server.runOnServer(s -> {
			ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
			for (int i = 0; i < chargers.length; i++) {
				Mob mob = spawn(player, chargers[i], v(fx - 9 + i * 3 + 0.5, gy, fz + 18 + (i % 2) * 3), 4 + i, 40 + i * 6, true, 180);
				mob.setTarget(player);
			}
		});
		scene.film("mob_charge", 4.5, 0.7, line(new Cam(fx + 0.5, gy + 1.0, fz - 12.5, 0, -4), new Cam(fx + 0.5, gy + 1.3, fz - 16.5, 0, -2)), null);
		scene.clearMobs();

		// The HPEBM against a crowd, seen over the shoulder.
		scene.command("time set 11500");
		scene.as("tester on");
		scene.server.runOnServer(s -> {
			ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
			String[] armour = {"magmaweave_helmet", "magmaweave_chestplate", "magmaweave_leggings", "magmaweave_boots"};
			EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
			for (int i = 0; i < slots.length; i++) {
				player.setItemSlot(slots[i], CustomItems.stack(armour[i], 1));
			}
			player.getInventory().setItem(0, CustomItems.stack("hpebm_mk3", 1));
			player.getInventory().setSelectedSlot(0);
			player.teleportTo(fx + 0.5, gy, fz - 10.5);
			String[] crowd = {"drysea_netman", "coldfire_sweep", "faller_cutter", "doors_caller", "fairground_last_customer", "bone_sergeant", "bottom_porter",
				"coldfire_stoker"};
			for (int i = 0; i < crowd.length; i++) {
				Mob mob = spawn(player, crowd[i], v(fx - 10 + i * 3 + 0.5, gy, fz + 12 + (i % 3) * 3), 2 + i, 30 + i * 5, true, 180);
				mob.setTarget(player);
			}
		});
		scene.view(CameraType.THIRD_PERSON_BACK);
		scene.context.waitTicks(5);
		scene.context.getInput().holdMouse(InputConstants.MOUSE_BUTTON_RIGHT);
		scene.film("beam_fight", 5.5, 1, line(new Cam(fx + 0.5, gy + 1.62, fz - 10.5, -22, 6), new Cam(fx + 0.5, gy + 1.62, fz - 10.5, 24, 4)), null);
		scene.context.getInput().releaseMouse(InputConstants.MOUSE_BUTTON_RIGHT);
		scene.view(CameraType.FIRST_PERSON);
		scene.as("tester off");
		scene.clearMobs();
		scene.command("clear @a");
		scene.command("effect clear @a");
		BlockPos home = scene.onServer(player -> Capitol.center());
		scene.command("gamemode spectator @a");
		scene.command("execute in minecraft:overworld run tp @a " + home.getX() + " " + (home.getY() + 20) + " " + home.getZ());
		scene.context.waitTicks(40);
	}

	// ------------------------------------------------------------------ the Laser Drill

	private static void drill(Scene scene) {
		BlockPos field = field(scene).offset(0, 0, 90);
		int fx = field.getX();
		int fz = field.getZ();
		scene.command("gamemode spectator @a");
		scene.command("tp @a " + fx + " " + (field.getY() + 6) + " " + fz);
		scene.context.waitTicks(40);
		int gy = scene.groundAt(fx, fz);
		// A rock face to bore into, with ore through it, and a clear floor in front.
		scene.command(String.format(Locale.ROOT, "fill %d %d %d %d %d %d stone", fx - 16, gy - 2, fz - 10, fx + 16, gy - 1, fz + 22));
		scene.command(String.format(Locale.ROOT, "fill %d %d %d %d %d %d air", fx - 16, gy, fz - 10, fx + 16, gy + 16, fz + 1));
		scene.command(String.format(Locale.ROOT, "fill %d %d %d %d %d %d stone", fx - 16, gy, fz + 2, fx + 16, gy + 12, fz + 22));
		scene.command(String.format(Locale.ROOT, "fill %d %d %d %d %d %d deepslate", fx - 16, gy, fz + 8, fx + 16, gy + 6, fz + 22));
		scene.command(String.format(Locale.ROOT, "fill %d %d %d %d %d %d grass_block", fx - 16, gy + 13, fz + 2, fx + 16, gy + 13, fz + 22));
		scene.server.runOnServer(s -> {
			ServerLevel level = s.getPlayerList().getPlayers().getFirst().level();
			java.util.Random random = new java.util.Random(7);
			for (int i = 0; i < 40; i++) {
				VoidOre ore = VoidOre.values()[i % VoidOre.values().length];
				com.civilcraft.world.ore.OrePut.put(level, new BlockPos(fx - 6 + random.nextInt(13), gy + random.nextInt(6), fz + 3 + random.nextInt(14)), ore);
			}
			for (VoidOre ore : VoidOre.values()) {
				com.civilcraft.world.ore.OrePut.put(level, new BlockPos(fx - 7 + ore.ordinal() * 2, gy + 3 + ore.ordinal() % 3, fz + 2), ore);
			}
		});
		scene.command("gamemode survival @a");
		scene.command("time set 9000");
		scene.server.runOnServer(s -> {
			ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
			player.getInventory().clearContent();
			player.getInventory().setItem(0, CustomItems.stack("laser_drill", 1));
			player.getInventory().setItem(1, CustomItems.stack("hpebm_mk3", 1));
			player.getInventory().setItem(2, CustomItems.resolve("minecraft:coal_block", 64));
			player.getInventory().setSelectedSlot(0);
		});
		scene.command(String.format(Locale.ROOT, "tp @a %.1f %d %.1f 0 40", fx + 0.5, gy, fz - 1.5));
		scene.context.waitTicks(20);
		scene.context.getInput().lookAt(new BlockPos(fx, gy - 1, fz));
		scene.context.waitTicks(3);
		scene.context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
		scene.context.waitTicks(20);
		scene.context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
		scene.context.waitTicks(15);
		scene.hud(true);
		scene.still("ui_drill");
		for (int slot : new int[] {54 + 27 + 1, 54 + 27 + 2}) {
			scene.context.runOnClient(client -> client.gameMode.handleContainerInput(client.player.containerMenu.containerId, slot, 0,
				net.minecraft.world.inventory.ContainerInput.QUICK_MOVE, client.player));
			scene.context.waitTicks(10);
		}
		scene.context.runOnClient(client -> {
			if (client.player.containerMenu.slots.size() > 15) {
				client.gameMode.handleContainerInput(client.player.containerMenu.containerId, 15, 0, net.minecraft.world.inventory.ContainerInput.PICKUP, client.player);
			}
		});
		scene.context.waitTicks(10);
		scene.still("ui_drill_on");
		scene.context.getInput().pressKey(InputConstants.KEY_ESCAPE);
		scene.hud(false);
		scene.context.waitTicks(5);
		scene.command("gamemode spectator @a");
		scene.film("drill_side", 5, 5, track(v(fx - 4.5, gy + 1.1, fz - 3.2), v(fx - 2.8, gy + 1.9, fz - 4.6), v(fx + 0.5, gy + 0.5, fz + 1.5), v(fx + 0.5, gy + 0.8, fz + 2.5)), null);
		scene.film("drill_bore", 5, 6, line(new Cam(fx + 0.5, gy + 1.5, fz - 3.5, 0, 8), new Cam(fx + 0.5, gy + 1.3, fz - 1.8, 0, 4)), null);
		scene.command("clear @a");
	}

	// ------------------------------------------------------------------ drift ground, far out

	private static void drift(Scene scene) {
		scene.command("gamemode spectator @a");
		scene.command("time set 10500");
		// Fidelity falls under 30% past about 25,000 blocks from spawn, which is where the ground starts to drift.
		for (int[] spot : new int[][] {{42_000, 0}, {58_000, 6_000}}) {
			scene.command("execute in minecraft:overworld run tp @a " + spot[0] + " 160 " + spot[1]);
			scene.context.waitTicks(20);
			int gy = scene.groundAt(spot[0], spot[1]);
			double sx = spot[0];
			double sz = spot[1];
			scene.film("drift_" + spot[0] / 1000 + "k", 5.5, scene.lifted(line(new Cam(sx, gy + 30, sz, -70, 16), new Cam(sx + 100, gy + 26, sz + 36, -78, 12)), 12));
		}
	}

	// ------------------------------------------------------------------ a sea creature

	private static void fish(Scene scene) {
		scene.command("gamemode spectator @a");
		BlockPos sea = scene.onServer(player -> {
			var found = player.level().findClosestBiome3d(holder -> holder.is(BiomeTags.IS_OCEAN), Capitol.center(), 3200, 32, 64);
			return found == null ? null : found.getFirst();
		});
		if (sea == null) {
			throw new AssertionError("no sea within 3,200 blocks");
		}
		int sx = sea.getX();
		int sz = sea.getZ();
		scene.command("tp @a " + sx + " 80 " + sz);
		scene.context.waitTicks(60);
		settle(scene.world);
		int surface = scene.onServer(player -> player.level().getSeaLevel());
		scene.command("time set 12450");
		int[] id = new int[1];
		scene.server.runOnServer(s -> {
			ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
			Mob mob = spawn(player, "drowned_leviathan", v(sx + 0.5, surface - 7, sz + 12.5), 7, 60, false, 180);
			id[0] = mob.getId();
		});
		double base = surface - 7;
		scene.film("sea_creature", 5, 1, line(new Cam(sx + 0.5, surface + 1.2, sz - 4, 0, -4), new Cam(sx + 0.5, surface + 1.6, sz - 1, 0, -14)), (frame, frames) -> {
			double rise = smooth(Math.min(1, frame / (frames * 0.55))) * 8.5;
			scene.server.runOnServer(s -> {
				Entity mob = s.getPlayerList().getPlayers().getFirst().level().getEntity(id[0]);
				if (mob != null) {
					mob.setPos(sx + 0.5, base + rise, sz + 12.5);
				}
			});
		});
		scene.clearMobs();
	}

	// ------------------------------------------------------------------ the death choice and a grave

	private static void death(Scene scene) {
		scene.command("gamemode survival @a");
		BlockPos centre = scene.onServer(player -> Capitol.center());
		scene.command("tp @a " + (centre.getX() + 60) + " " + (scene.groundAt(centre.getX() + 60, centre.getZ() - 90) + 1) + " " + (centre.getZ() - 90));
		scene.context.waitTicks(40);
		scene.server.runOnServer(s -> {
			ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
			com.civilcraft.economy.Coins.give(player.getUUID(), 12_000, com.civilcraft.economy.Reason.ADMIN, "trailer");
			player.getInventory().add(CustomItems.stack("chime_blade", 1));
		});
		scene.command("kill @a");
		scene.context.waitTicks(80);
		scene.hud(true);
		scene.still("ui_death");
		scene.context.waitTicks(20);
		scene.still("ui_death_late");
		scene.context.runOnClient(client -> {
			if (client.player.containerMenu.slots.size() > 11) {
				client.gameMode.handleContainerInput(client.player.containerMenu.containerId, 11, 0, net.minecraft.world.inventory.ContainerInput.PICKUP, client.player);
			}
		});
		scene.context.waitTicks(20);
		scene.still("ui_death_after");
		scene.server.runOnServer(s -> s.getPlayerList().getPlayers().forEach(ServerPlayer::closeContainer));
		scene.context.waitTicks(10);
		scene.hud(false);
		scene.context.waitTicks(10);
	}

	// ------------------------------------------------------------------ the End

	private static void end(Scene scene) {
		scene.command("gamemode survival @a");
		scene.command("effect give @a resistance infinite 255 true");
		scene.command("effect give @a regeneration infinite 10 true");
		scene.command("execute in minecraft:the_end run tp @a 0 80 40 180 -5");
		scene.context.waitTicks(120);
		settle(scene.world);
		scene.film("end_dragon", 6, orbit(v(0, 70, 0), v(0, 78, 0), 78, 60, 32, 20, 60, 115));
		scene.server.runOnServer(s -> s.getLevel(Level.END).getDragons().forEach(dragon -> dragon.kill(s.getLevel(Level.END))));
		scene.context.waitTicks(220);
		scene.command("gamemode spectator @a");
		scene.command("execute in minecraft:the_end run tp @a 1400 90 0");
		scene.context.waitTicks(120);
		settle(scene.world);
		int gy = scene.groundAt(1400, 0);
		scene.film("end_outer", 6, scene.lifted(line(new Cam(1400, Math.max(gy, 50) + 30, 0, -60, 16), new Cam(1490, Math.max(gy, 50) + 26, 50, -75, 12)), 8));
		scene.command("effect clear @a");
	}

	// ------------------------------------------------------------------ the copies

	private static List<String> pick(String variable, List<String> fallback) {
		String chosen = System.getenv(variable);
		return chosen == null || chosen.isBlank() ? fallback : List.of(chosen.split(","));
	}

	private static void copies(Scene scene) {
		List<String> numbers = pick("CC_COPIES", COPIES);
		List<String> bosses = pick("CC_BOSSES", BOSSES);
		String grave = System.getenv().getOrDefault("CC_GRAVE", "8");
		// The grave comes last: dying opens the death choice, which must not sit over any other shot.
		for (int i = 0; i <= numbers.size(); i++) {
			boolean last = i == numbers.size();
			String number = last ? grave : numbers.get(i);
			Copy copy = Copies.byNumber(number);
			if (copy == null) {
				failures.add("no copy " + number);
				continue;
			}
			try {
				if (last) {
					grave(scene, copy, "copy" + copy.number.replace('.', '_'));
				} else {
					copy(scene, copy, true, bosses.contains(number), false);
				}
			} catch (RuntimeException | AssertionError error) {
				failures.add("copy " + number + ": " + error);
				error.printStackTrace();
			}
			scene.command("execute as @a run cca boss stop");
			scene.clearMobs();
			scene.command("gamemode spectator @a");
		}
	}

	private static void copy(Scene scene, Copy copy, boolean land, boolean boss, boolean grave) {
		String tag = "copy" + copy.number.replace('.', '_');
		scene.command("gamemode spectator @a");
		scene.as("cca copy go \"" + copy.number + "\"");
		scene.context.waitTicks(60);
		settle(scene.world);
		Vec3 eye = scene.context.computeOnClient(client -> client.player.getEyePosition());
		int[] layout = scene.server.computeOnServer(s -> {
			CopySites sites = CopyWorlds.sites(copy);
			BlockPos a = sites.arrival();
			CopySites.Placed lair = sites.bossPlace();
			CopySites.Placed site = sites.near(a.getX(), a.getZ(), 900).stream().filter(each -> each != lair).findFirst().orElse(null);
			int[] all = new int[10];
			Arrays.fill(all, Integer.MIN_VALUE);
			if (site != null) {
				all[0] = site.middleX();
				all[1] = site.y();
				all[2] = site.middleZ();
				all[3] = Math.max(site.width(), site.depth());
				all[4] = site.spec().sizeY();
			}
			if (lair != null) {
				all[5] = lair.middleX();
				all[6] = lair.y();
				all[7] = lair.middleZ();
				all[8] = Math.max(lair.width(), lair.depth());
				all[9] = lair.spec().sizeY();
			}
			return all;
		});
		System.out.printf(Locale.ROOT, "[trailer] copy %s %s: arrival %.0f %.0f %.0f, site %s, lair %s%n", copy.number, copy.name, eye.x, eye.y, eye.z,
			Arrays.toString(Arrays.copyOfRange(layout, 0, 5)), Arrays.toString(Arrays.copyOfRange(layout, 5, 10)));
		Vec3 toward = layout[0] != Integer.MIN_VALUE ? v(layout[0], eye.y, layout[2]) : layout[5] != Integer.MIN_VALUE ? v(layout[5], eye.y, layout[7]) : eye.add(0, 0, 50);
		Vec3 dir = toward.subtract(eye).multiply(1, 0, 1).normalize();

		if (land) {
			Vec3 k0 = eye.add(0, 3.5, 0);
			Vec3 k1 = eye.add(dir.scale(22)).add(0, 12, 0);
			Vec3 k2 = eye.add(dir.scale(70)).add(0, 32, 0);
			float yaw = (float) (Math.toDegrees(Math.atan2(dir.z, dir.x)) - 90);
			Shot rise = t -> {
				double e = glide(t);
				Vec3 p = curve(new Vec3[] {k0, k1, k2}, e);
				return new Cam(p.x, p.y, p.z, yaw + (float) (e * 10), (float) lerp(2, 20, e));
			};
			scene.film(tag + "_reveal", 5, scene.lifted(rise, 4));
			if (layout[0] != Integer.MIN_VALUE) {
				Vec3 centre = v(layout[0] + 0.5, layout[1], layout[2] + 0.5);
				double size = layout[3];
				double height = layout[4];
				double from = angleTo(centre, eye) - 35;
				Vec3 look = centre.add(0, height * 0.35, 0);
				scene.film(tag + "_site", 5, scene.lifted(orbit(centre, look, size * 0.8 + 14, size * 0.7 + 12, height * 0.65 + 9, height * 0.55 + 7, from, from + 70), 3));
			}
			if (layout[5] != Integer.MIN_VALUE) {
				Vec3 centre = v(layout[5] + 0.5, layout[6], layout[7] + 0.5);
				double size = layout[8];
				double height = layout[9];
				Vec3 look = centre.add(0, height * 0.3, 0);
				double from = angleTo(centre, eye) - 20;
				scene.command(String.format(Locale.ROOT, "execute as @a at @s run tp @s %.1f %.1f %.1f", centre.x, centre.y + height + 20, centre.z));
				scene.context.waitTicks(40);
				settle(scene.world);
				scene.film(tag + "_lair", 5, scene.lifted(orbit(centre, look, size * 1.1 + 24, size * 0.9 + 18, height + 22, height + 14, from, from + 45), 4));
			}
		}
		if (boss) {
			boss(scene, copy, tag);
		}
		if (grave) {
			grave(scene, copy, tag);
		}
	}

	private static void boss(Scene scene, Copy copy, String tag) {
		if (!scene.wants(tag + "_boss")) {
			return;
		}
		scene.command("gamemode survival @a");
		scene.command("effect give @a resistance infinite 255 true");
		scene.as("cca copy boss \"" + copy.number + "\"");
		int id = -1;
		for (int waited = 0; waited < 400 && id < 0; waited += 10) {
			scene.context.waitTicks(10);
			id = scene.server.computeOnServer(s -> BossFight.active().isEmpty() ? -1 : BossFight.active().getFirst().boss().getId());
		}
		if (id < 0) {
			throw new AssertionError("the boss of " + copy.number + " did not wake");
		}
		scene.context.waitTicks(60);
		int bossId = id;
		double[] body = scene.server.computeOnServer(s -> {
			Mob mob = BossFight.active().getFirst().boss();
			return new double[] {mob.getX(), mob.getY(), mob.getZ(), mob.getBbWidth(), mob.getBbHeight()};
		});
		Vec3 eye = scene.context.computeOnClient(client -> client.player.getEyePosition());
		scene.command("gamemode spectator @a");
		Vec3 centre = v(body[0], body[1], body[2]);
		double reach = Math.max(6, body[3] * 2.2 + body[4] * 1.3);
		double from = angleTo(centre, eye) - 25;
		Shot circle = orbit(centre, centre.add(0, body[4] * 0.75, 0), reach * 1.25, reach * 0.95, body[4] * 0.25 + 0.6, body[4] * 0.35 + 0.4, from, from + 40);
		// The look follows the boss as it moves, from the client's own copy of it.
		Shot follow = t -> {
			Cam cam = circle.at(t);
			Vec3 at = scene.context.computeOnClient(client -> {
				Entity seen = client.level.getEntity(bossId);
				return seen == null ? null : seen.position();
			});
			if (at == null) {
				return cam;
			}
			return Cam.look(cam.x, cam.y, cam.z, at.x, at.y + body[4] * 0.7, at.z);
		};
		scene.film(tag + "_boss", 5, follow);
		scene.command("effect clear @a");
	}

	private static void grave(Scene scene, Copy copy, String tag) {
		scene.as("cca copy go \"" + copy.number + "\"");
		scene.context.waitTicks(40);
		scene.command("gamemode survival @a");
		scene.command("execute as @a at @s run tp @s ~18 ~ ~12");
		scene.context.waitTicks(40);
		Vec3 fell = scene.context.computeOnClient(client -> client.player.position());
		scene.server.runOnServer(s -> {
			ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
			for (String id : new String[] {"chime_blade", "hpebm_mk3", "laser_drill"}) {
				player.getInventory().add(CustomItems.stack(id, 1));
			}
		});
		scene.command("kill @a");
		scene.context.waitTicks(80);
		scene.context.runOnClient(client -> {
			if (client.player.containerMenu.slots.size() > 11) {
				client.gameMode.handleContainerInput(client.player.containerMenu.containerId, 11, 0, net.minecraft.world.inventory.ContainerInput.PICKUP, client.player);
			}
		});
		scene.context.waitTicks(20);
		scene.command("gamemode spectator @a");
		scene.film(tag + "_grave", 4.5, scene.lifted(orbit(fell, fell.add(0, 0.9, 0), 5.5, 4.2, 2.2, 1.6, 200, 250), 1.5));
	}
}
