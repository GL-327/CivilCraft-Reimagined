package com.civilcraft.politics.crisis;

import com.civilcraft.core.Tasks;
import com.civilcraft.economy.MarketMakerService;
import com.civilcraft.economy.stocks.Stocks;
import com.civilcraft.mobs.Family;
import com.civilcraft.mobs.MobProfile;
import com.civilcraft.mobs.MobTiers;
import com.civilcraft.mobs.Mobs;
import com.civilcraft.settlement.Settlements;
import com.civilcraft.settlement.caravan.Caravans;
import com.civilcraft.settlement.siege.Sieges;
import com.civilcraft.stats.PlayerStats;
import com.civilcraft.stats.Stat;
import com.civilcraft.world.capitol.Capitol;
import com.civilcraft.world.rift.Rifts;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Hands the running crisis's {@link Effects} to the systems that carry them out, and runs the ones that need a clock. */
final class WorldEffects {
	/** Names of the traders whose bids hold the floor under raw goods. */
	private static final Set<String> FLOOR_TRADERS = Set.of("Bram Coldhammer", "Mother Pell", "Tamsin Reed");
	private static final String RESTLESS = "crisis:restless";
	private static final int RESTLESS_RANGE = 300;
	private static final int RESTLESS_CAP = 150;
	private static final int LAMP_RANGE = 48;

	private WorldEffects() {
	}

	static void init() {
		Rifts.addRewardMultiplier(() -> Crises.current() == null ? 1 : Crises.current().riftRewards);
		PlayerStats.addSource((player, out) -> {
			Effects effects = Crises.current();
			if (effects != null && effects.fishingSpeed != 0) {
				out.add(Stat.FISHING_SPEED, effects.fishingSpeed);
			}
		});
		Mobs.onWildRolled(WorldEffects::zombiesRolled);
	}

	/** Sets every system to what the running crisis wants, or back to normal when none runs. Safe to call at any time. */
	static void apply() {
		CrisisEngine engine = Crises.engine();
		Effects effects = engine == null || engine.active() == null ? null : engine.effects();
		Crises.setCurrent(effects);
		Effects fx = effects == null ? new Effects() : effects;
		Rifts.forceInterval(fx.riftMinutes);
		Rifts.setTierBonus(fx.riftTiers);
		Rifts.setMinRing(fx.riftMinRing);
		Caravans.setAmbushMultiplier(fx.ambush);
		Caravans.setGolemEscorts(fx.golemEscorts);
		Sieges.setRewardMultiplier(fx.siegeRewards);
		MarketMakerService.setSpreadMultiplier(fx.spread);
		MarketMakerService.pauseBids(fx.bidsPaused ? FLOOR_TRADERS : Set.of());
		Stocks.setHalted(fx.exchangeHalted);
		if (effects == null || effects.zombieSpawns <= 1) {
			Mobs.endOwner(RESTLESS);
		}
		for (ServerPlayer player : Tasks.server().getPlayerList().getPlayers()) {
			PlayerStats.invalidate(player);
		}
	}

	/** Back to normal without touching the server, for shutdown. */
	static void reset() {
		Rifts.forceInterval(0);
		Rifts.setTierBonus(0);
		Rifts.setMinRing(1);
		Caravans.setAmbushMultiplier(1);
		Caravans.setGolemEscorts(false);
		Sieges.setRewardMultiplier(1);
		MarketMakerService.setSpreadMultiplier(1);
		MarketMakerService.pauseBids(Set.of());
		Stocks.setHalted(false);
	}

	static void tick(int second) {
		Effects effects = Crises.current();
		if (effects == null) {
			return;
		}
		if (effects.sunFireEvery > 0 && second % effects.sunFireEvery == 0) {
			sunFire();
		}
		if (effects.holyLamps && second % 2 == 0) {
			holyLamps();
		}
	}

	/** The desert and badlands sun sets players alight for a second; it is the heat, so helmets do not help. */
	private static void sunFire() {
		for (ServerPlayer player : Tasks.server().getPlayerList().getPlayers()) {
			ServerLevel level = player.level();
			BlockPos pos = player.blockPosition();
			if (level.dimension() != Level.OVERWORLD || player.isCreative() || player.isSpectator() || !level.isBrightOutside() || !level.canSeeSky(pos)) {
				continue;
			}
			var biome = level.getBiome(pos);
			if (biome.is(Biomes.DESERT) || biome.is(BiomeTags.IS_BADLANDS)) {
				player.igniteForSeconds(1);
			}
		}
	}

	/** Undead near players burn at night while they stand inside the Capitol or a claim. */
	private static void holyLamps() {
		for (ServerPlayer player : Tasks.server().getPlayerList().getPlayers()) {
			ServerLevel level = player.level();
			if (level.dimension() != Level.OVERWORLD || !level.isDarkOutside()) {
				continue;
			}
			AABB box = player.getBoundingBox().inflate(LAMP_RANGE, 16, LAMP_RANGE);
			List<Mob> undead = level.getEntitiesOfClass(Mob.class, box, mob -> mob instanceof Enemy && mob.is(EntityTypeTags.UNDEAD) && mob.getRemainingFireTicks() <= 0);
			for (Mob mob : undead) {
				BlockPos at = mob.blockPosition();
				if (Capitol.contains(level, at) || Settlements.at(level, at) != null) {
					mob.igniteForSeconds(6);
					level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, mob.getX(), mob.getY() + 1, mob.getZ(), 6, 0.3, 0.5, 0.3, 0.02);
				}
			}
		}
	}

	/** A natural zombie near a settlement comes out stronger and with company: tiers and a swarm that vanishes with the crisis. */
	private static void zombiesRolled(Mob mob, ServerLevel level) {
		Effects effects = Crises.current();
		if (effects == null || effects.zombieSpawns <= 1 || mob.spawnReason() != EntitySpawnReason.NATURAL
				|| Family.of(mob.getType()) != Family.ZOMBIE || Settlements.nearestDistance(level.dimension(), mob.blockPosition()) > RESTLESS_RANGE) {
			return;
		}
		MobProfile profile = Mobs.profile(mob);
		int tier = Math.min(MobTiers.MAX, profile.tier() + effects.zombieTiers);
		double maxHp = profile.maxHp() * MobTiers.tier(tier).hp() / MobTiers.tier(profile.tier()).hp();
		Mobs.apply(mob, new MobProfile(null, profile.family(), profile.level(), tier, maxHp, 0, 0), null);
		ThreadLocalRandom random = ThreadLocalRandom.current();
		@SuppressWarnings("unchecked")
		EntityType<? extends Mob> type = (EntityType<? extends Mob>) mob.getType();
		for (int i = 1; i < effects.zombieSpawns && Mobs.ownedBy(RESTLESS).size() < RESTLESS_CAP; i++) {
			BlockPos at = BlockPos.containing(mob.getX() + random.nextInt(-3, 4), mob.getY(), mob.getZ() + random.nextInt(-3, 4));
			if (level.getBlockState(at).isAir() && level.getBlockState(at.above()).isAir()) {
				Mobs.spawnTiered(type, level, Vec3.atBottomCenterOf(at), profile.level(), tier, RESTLESS);
			}
		}
	}
}
