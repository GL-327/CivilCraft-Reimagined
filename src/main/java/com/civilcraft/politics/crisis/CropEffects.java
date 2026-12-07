package com.civilcraft.politics.crisis;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.text.Txt;
import com.civilcraft.economy.MarketMakerService;
import com.civilcraft.economy.bazaar.Products;
import com.civilcraft.gather.Gathering;
import com.civilcraft.mobs.Danger;
import com.civilcraft.vfx.Displays;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.SceneVfx;
import com.civilcraft.vfx.Xf;
import com.civilcraft.world.season.Seasons;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** What crises do to farming: slower growth, withering harvests with dead bushes on the fields, and the Bazaar price of crops. */
final class CropEffects {
	private static final int MARK_SECONDS = 60;
	private static final int MARK_CAP = 60;
	private static final int MARK_RADIUS = 12;
	private static final int MARKS_PER_PLAYER = 8;
	private static final double CROP_PRICE = 1.15;

	/** Positions showing a dead bush right now, so a field is not marked twice. */
	private static final Set<Long> MARKED = new HashSet<>();
	private static Set<String> cropProducts;

	private CropEffects() {
	}

	static void init() {
		Seasons.addGrowthFactor((level, pos) -> {
			Effects effects = Crises.current();
			if (effects == null || effects.cropGrowth == 1 || effects.outerRingsOnly && !outer(level, pos)) {
				return 1;
			}
			return effects.cropGrowth;
		});
		// Late, after collection trackers have counted the crop: a withered one gives nothing.
		Gathering.HARVEST.register(Gathering.LATE, harvest -> {
			Effects effects = Crises.current();
			ServerLevel level = harvest.player().level();
			if (effects == null || effects.wither <= 0 || harvest.kind() != Gathering.Kind.FARMING || !outer(level, harvest.pos())
					|| ThreadLocalRandom.current().nextDouble() >= effects.wither) {
				return;
			}
			harvest.drops().clear();
			Txt.actionBar(harvest.player(), "&2The crop withered in the blight.");
			mark(level, harvest.pos());
		});
		MarketMakerService.addPressure(product -> {
			CrisisEngine engine = Crises.engine();
			return engine != null && System.currentTimeMillis() < engine.state().cropPriceUntil && isCrop(product) ? CROP_PRICE : 1.0;
		});
	}

	static void reset() {
		MARKED.clear();
	}

	/** Rings I and II, where the Blight bites. */
	private static boolean outer(ServerLevel level, BlockPos pos) {
		if (level.dimension() != Level.OVERWORLD) {
			return false;
		}
		int ring = Danger.ring(Danger.distance(level, pos)).index();
		return ring == 1 || ring == 2;
	}

	private static boolean isCrop(String product) {
		if (cropProducts == null) {
			Set<String> ids = new HashSet<>();
			for (Products.Product candidate : Products.all()) {
				if (candidate.category() == Products.Category.FARMING) {
					ids.add(candidate.id());
				}
			}
			cropProducts = ids;
		}
		return cropProducts.contains(product);
	}

	/** Every couple of seconds, a few ripe crops near each player in the blighted rings get a dead bush on top. */
	static void tick(int second) {
		Effects effects = Crises.current();
		if (effects == null || effects.wither <= 0 || second % 2 != 0) {
			return;
		}
		ThreadLocalRandom random = ThreadLocalRandom.current();
		for (ServerPlayer player : Tasks.server().getPlayerList().getPlayers()) {
			ServerLevel level = player.level();
			if (!outer(level, player.blockPosition())) {
				continue;
			}
			BlockPos centre = player.blockPosition();
			for (int i = 0; i < MARKS_PER_PLAYER && MARKED.size() < MARK_CAP; i++) {
				BlockPos pos = centre.offset(random.nextInt(-MARK_RADIUS, MARK_RADIUS + 1), random.nextInt(-3, 4), random.nextInt(-MARK_RADIUS, MARK_RADIUS + 1));
				if (!level.isLoaded(pos)) {
					continue;
				}
				BlockState state = level.getBlockState(pos);
				if (state.getBlock() instanceof CropBlock crop && crop.isMaxAge(state)) {
					mark(level, pos);
				}
			}
		}
	}

	private static void mark(ServerLevel level, BlockPos pos) {
		long key = pos.asLong();
		if (!MARKED.add(key)) {
			return;
		}
		Scene scene = Scene.at(level, Vec3.atBottomCenterOf(pos)).budget(SceneVfx.Kind.COSMETIC, 1);
		scene.add(Displays.block(Blocks.DEAD_BUSH.defaultBlockState(), Xf.at(-0.4, 0.05, -0.4).scale(0.8f)));
		scene.lifetime(MARK_SECONDS * 20).onEnd(() -> MARKED.remove(key)).start();
	}
}
