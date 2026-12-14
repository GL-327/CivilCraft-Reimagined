package com.civilcraft.world.capitol;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.config.Config;
import com.civilcraft.core.data.JsonStore;
import com.civilcraft.world.protect.Protection;
import com.civilcraft.world.protect.Protection.Query;
import com.civilcraft.world.protect.Protection.Verdict;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.LevelData;
import org.jspecify.annotations.Nullable;

/**
 * The neutral hub at world spawn: nobody but admins edits blocks, there is no fighting, explosions spare the
 * blocks and hostile mobs stay away. It follows the world spawn until an admin sets it somewhere else.
 */
public final class Capitol {
	static final class State {
		/** Null until an admin sets it; then the Capitol simply follows the world spawn. */
		@Nullable BlockPos center;
		/** True once the environment-adaptive Capitol building has been built. */
		boolean built;
		/** {@code designed} or {@code classic}. Null on a Capitol built before the designed one existed, which is classic. */
		@Nullable String layout;
		/** Where the designed site was laid: its spawn column and the height of its ground course. */
		int siteX;
		int siteZ;
		int datum;
	}

	static final String DESIGNED = "designed";
	static final String CLASSIC = "classic";

	private static final JsonStore<State> STORE = JsonStore.open("capitol.json", State.class, State::new);

	private Capitol() {
	}

	public static void init() {
		Protection.addRule(Capitol::rule);
		CapitolCommand.init();
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STARTED.register(server ->
			Tasks.every(1200, () -> {
				if (STORE.get().built && isDesigned()) {
					CapitolBuild.refreshSeason(server.overworld(), STORE.get().siteX, STORE.get().siteZ, STORE.get().datum);
				} else if (STORE.get().built) {
					CapitolBuilder.refreshSeason(server.overworld(), center());
				}
			}));
	}

	public static boolean isBuilt() {
		return STORE.get().built;
	}

	/** The old rotunda was built. */
	static void markBuilt() {
		STORE.get().built = true;
		STORE.get().layout = CLASSIC;
		STORE.markDirty();
	}

	/** The designed site was built with its spawn in the column ({@code x}, {@code z}) and its ground course at {@code datum}. */
	static void markBuilt(String layout, int x, int z, int datum) {
		State state = STORE.get();
		state.built = true;
		state.layout = layout;
		state.siteX = x;
		state.siteZ = z;
		state.datum = datum;
		STORE.markDirty();
	}

	public static boolean isDesigned() {
		State state = STORE.get();
		return state.built && DESIGNED.equals(state.layout);
	}

	/** The block position of a spot of the designed site, from its place in the site frame. */
	static BlockPos siteBlock(int x, int y, int z) {
		State state = STORE.get();
		return CapitolBuild.world(state.siteX, state.siteZ, state.datum, x, y, z);
	}

	public static BlockPos center() {
		BlockPos set = STORE.get().center;
		return set != null ? set : Tasks.server().overworld().getRespawnData().pos();
	}

	public static int radius() {
		return Config.get().capitolRadius;
	}

	/** Only the overworld has a Capitol. Height does not matter: the zone is a cylinder. */
	public static boolean contains(ServerLevel level, BlockPos pos) {
		return level.dimension() == Level.OVERWORLD && within(center(), radius(), pos);
	}

	static boolean within(BlockPos center, int radius, BlockPos pos) {
		long dx = pos.getX() - center.getX();
		long dz = pos.getZ() - center.getZ();
		return dx * dx + dz * dz <= (long) radius * radius;
	}

	/** Moves the Capitol, and the world spawn with it. */
	static void setCenter(ServerLevel level, BlockPos pos, float yaw) {
		STORE.get().center = pos.immutable();
		STORE.markDirty();
		level.setRespawnData(LevelData.RespawnData.of(level.dimension(), pos, yaw, 0));
	}

	private static Verdict rule(Query query) {
		return switch (query.action()) {
			case BREAK, PLACE, CONTAINER -> contains(query.level(), query.pos()) ? Verdict.deny("&cThe Capitol is protected.") : Verdict.PASS;
			case PVP -> contains(query.level(), query.pos()) || contains(query.level(), query.player().blockPosition())
				? Verdict.deny("&cNo fighting in the Capitol.") : Verdict.PASS;
			case EXPLOSION, SPAWN -> contains(query.level(), query.pos()) ? Verdict.DENY : Verdict.PASS;
			// Machinery built inside keeps working; only a piston reaching in from outside is refused.
			case MACHINE -> contains(query.level(), query.pos()) && !contains(query.level(), query.origin())
				? Verdict.DENY : Verdict.PASS;
		};
	}
}
