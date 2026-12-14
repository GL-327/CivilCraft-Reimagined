package com.civilcraft.slayer;

import com.civilcraft.assistant.Assistant;
import com.civilcraft.assistant.Cheer;
import com.civilcraft.CivilCraft;
import com.civilcraft.core.Tasks;
import com.civilcraft.core.config.Config;
import com.civilcraft.core.player.Profiles;
import com.civilcraft.core.text.Txt;
import com.civilcraft.economy.MarketMakerService;
import com.civilcraft.mobs.boss.BossFight;
import com.civilcraft.records.Records;
import com.civilcraft.skills.Skill;
import com.civilcraft.skills.Skills;
import com.civilcraft.skills.XpTable;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.DamageEvents;
import com.civilcraft.vfx.Sfx;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The summoning: once a quest is charged, find open ground near the player, count down, raise the arena and start the
 * boss, then settle the quest when the fight ends. One ritual per player at a time.
 */
public final class Rituals {
	private static final int SEARCH_RETRY_TICKS = 20;
	private static final int RESPAWN_DELAY_TICKS = 100;
	private static final int SWEEP_TICKS = 100;
	private static final double WANDER_LIMIT = 16;
	/** A helper has to have done at least this share of the damage to earn XP. */
	private static final double HELPER_MIN_SHARE = 0.01;

	private static final Map<UUID, Ritual> RITUALS = new HashMap<>();
	private static final Map<BossFight, Ritual> FIGHTS = new HashMap<>();

	private Rituals() {
	}

	/** One player's summoning, from searching for ground to the end of the fight. */
	private static final class Ritual {
		final UUID owner;
		final SlayerFamily family;
		final SlayerTier tier;
		Tasks.Handle task;
		SlayerFight fight;

		Ritual(UUID owner, SlayerFamily family, SlayerTier tier) {
			this.owner = owner;
			this.family = family;
			this.tier = tier;
		}
	}

	static void init() {
		ServerLifecycleEvents.SERVER_STARTING.register(server -> {
			RITUALS.clear();
			FIGHTS.clear();
		});
		ServerLifecycleEvents.SERVER_STARTED.register(server -> Tasks.every(SWEEP_TICKS, Rituals::sweep));
		BossFight.ENDED.register(Rituals::ended);
		// Dying to the boss voids the contract; the fee stays spent.
		DamageEvents.PLAYER_KILLED.register((victim, killer, cause) -> {
			Ritual ritual = RITUALS.get(victim.getUUID());
			if (ritual != null && ritual.fight != null) {
				ritual.fight.stop("&7" + victim.getPlainTextName() + " is down. " + ritual.tier.boss().name() + " went to ground and the contract is void.");
			}
		});
		ServerPlayerEvents.AFTER_RESPAWN.register((old, player, alive) -> {
			Quest quest = Slayers.quest(player);
			if (quest != null && quest.isFull() && !quest.fighting) {
				Tasks.later(RESPAWN_DELAY_TICKS, () -> begin(player));
			}
		});
		ServerPlayerEvents.LEAVE.register(player -> {
			Ritual ritual = RITUALS.get(player.getUUID());
			if (ritual != null && ritual.fight == null) {
				cancel(player.getUUID());
			}
		});
	}

	/** A fight that crashed is stopped by the framework without an end event; its quest must not stay stuck in the fight. */
	private static void sweep() {
		if (FIGHTS.isEmpty()) {
			return;
		}
		List<BossFight> running = BossFight.active();
		for (BossFight fight : List.copyOf(FIGHTS.keySet())) {
			if (!running.contains(fight)) {
				ended(fight, false);
			}
		}
	}

	static boolean isFighting(UUID owner) {
		Ritual ritual = RITUALS.get(owner);
		return ritual != null && ritual.fight != null;
	}

	/** Stops a search or countdown that has not started its fight yet. */
	static void cancel(UUID owner) {
		Ritual ritual = RITUALS.get(owner);
		if (ritual != null && ritual.fight == null) {
			RITUALS.remove(owner);
			if (ritual.task != null) {
				ritual.task.cancel();
			}
		}
	}

	/** Starts the ritual for a fully charged quest; does nothing if one is already under way. */
	static void begin(ServerPlayer player) {
		Quest quest = Slayers.quest(player);
		if (quest == null || !quest.isFull() || quest.fighting || RITUALS.containsKey(player.getUUID())) {
			return;
		}
		SlayerFamily family = Slayers.family(quest.family);
		SlayerTier tier = family == null ? null : family.tier(quest.tier);
		if (tier == null) {
			return;
		}
		Ritual ritual = new Ritual(player.getUUID(), family, tier);
		RITUALS.put(player.getUUID(), ritual);
		Txt.send(player, "&fContract charged. &7Stand on open ground and it will come to you.");
		search(ritual);
	}

	/** An admin fight: the boss without a quest, fee, XP or coins. The admin still gets the loot. */
	public static void spawn(ServerPlayer admin, SlayerFamily family, SlayerTier tier) {
		BlockPos spot = findSpot(admin);
		Vec3 centre = spot == null ? admin.position() : Vec3.atBottomCenterOf(spot);
		create(family, tier, admin.level(), centre, admin.getUUID()).start();
	}

	private static void search(Ritual ritual) {
		ServerPlayer player = player(ritual);
		if (player == null || !stillCharged(player)) {
			RITUALS.remove(ritual.owner);
			return;
		}
		BlockPos spot = findSpot(player);
		if (spot == null) {
			Txt.actionBar(player, "&cToo cramped here. It needs a clearing.");
			ritual.task = Tasks.later(SEARCH_RETRY_TICKS, () -> search(ritual));
			return;
		}
		countdown(ritual, Vec3.atBottomCenterOf(spot), player.level(), Config.get().slayerCountdownSeconds);
	}

	private static void countdown(Ritual ritual, Vec3 spot, ServerLevel level, int seconds) {
		ServerPlayer player = player(ritual);
		if (player == null || !stillCharged(player)) {
			RITUALS.remove(ritual.owner);
			return;
		}
		if (player.level() != level || player.position().distanceTo(spot) > WANDER_LIMIT) {
			Txt.actionBar(player, "&cYou left the circle. Find open ground again.");
			search(ritual);
			return;
		}
		if (seconds <= 0) {
			summon(ritual, spot, level, player);
			return;
		}
		int colour = ritual.family.colour();
		DustParticleOptions dust = new DustParticleOptions(colour, 2f);
		Sfx.circle(level, spot.add(0, 0.3, 0), SlayerFight.ARENA_RADIUS, dust, 72);
		Sfx.circle(level, spot.add(0, 0.3, 0), SlayerFight.ARENA_RADIUS * (seconds / 5.0), ParticleTypes.SOUL_FIRE_FLAME, 36);
		Sfx.helix(level, spot, 2, 5, 3, dust, 48);
		Sfx.play(level, spot, SoundEvents.BEACON_AMBIENT, 2f, 0.5f + 0.1f * (5 - seconds));
		Txt.title(player, SlayerText.colour(ritual.family) + seconds, "&7The copy is building it", 0, 24, 0);
		ritual.task = Tasks.later(20, () -> countdown(ritual, spot, level, seconds - 1));
	}

	private static void summon(Ritual ritual, Vec3 spot, ServerLevel level, ServerPlayer player) {
		Quest quest = Slayers.quest(player);
		quest.beginFight();
		Profiles.of(player).markDirty();
		Quests.refreshBar(player);
		try {
			SlayerFight fight = create(ritual.family, ritual.tier, level, spot, ritual.owner);
			ritual.fight = fight;
			FIGHTS.put(fight, ritual);
			fight.start();
			player.sendSystemMessage(Txt.of("&8[Charadrius Protocol engaged]"));
		} catch (RuntimeException e) {
			CivilCraft.LOGGER.error("Could not start the {} ritual", ritual.family.id(), e);
			FIGHTS.values().remove(ritual);
			RITUALS.remove(ritual.owner);
			quest.restore();
			Quests.refreshBar(player);
		}
	}

	private static SlayerFight create(SlayerFamily family, SlayerTier tier, ServerLevel level, Vec3 centre, UUID owner) {
		return tier.fight().create(tier, level, centre).ritual(family, owner);
	}

	public static @Nullable BlockPos findSpot(ServerPlayer player) {
		ServerLevel level = player.level();
		BlockPos.MutableBlockPos probe = new BlockPos.MutableBlockPos();
		return Spot.find(new Spot.Voxels() {
			@Override
			public boolean solid(int x, int y, int z) {
				probe.set(x, y, z);
				if (!level.isLoaded(probe)) {
					return true;
				}
				BlockState state = level.getBlockState(probe);
				return !state.is(BlockTags.LEAVES) && !state.getCollisionShape(level, probe).isEmpty();
			}

			@Override
			public boolean fluid(int x, int y, int z) {
				probe.set(x, y, z);
				return level.isLoaded(probe) && !level.getFluidState(probe).isEmpty();
			}
		}, player.getBlockX(), player.getBlockY(), player.getBlockZ());
	}

	private static boolean stillCharged(ServerPlayer player) {
		Quest quest = Slayers.quest(player);
		return player.isAlive() && quest != null && quest.isFull() && !quest.fighting;
	}

	private static @Nullable ServerPlayer player(Ritual ritual) {
		return Tasks.server().getPlayerList().getPlayer(ritual.owner);
	}

	private static void ended(BossFight fight, boolean defeated) {
		Ritual ritual = FIGHTS.remove(fight);
		if (ritual == null) {
			return;
		}
		RITUALS.remove(ritual.owner);
		ServerPlayer owner = player(ritual);
		Quests.finish(ritual.owner);
		if (owner != null) {
			Quests.refreshBar(owner);
		}
		if (!defeated) {
			if (owner != null) {
				Assistant.say(owner, "It got away. That happens. We can go again whenever you like.");
			}
			return;
		}
		complete(ritual, fight, owner);
	}

	/**
	 * The owner's pay is booked to the board for them to collect; everyone else who really fought gets their share of
	 * the XP straight away.
	 */
	private static void complete(Ritual ritual, BossFight fight, @Nullable ServerPlayer owner) {
		SlayerTier tier = ritual.tier;
		Quests.book(ritual.owner, ritual.family, tier);
		MarketMakerService.pulse("slayer_kills", 1);
		// The holder may have dropped out while helpers finished it. The contract is closed either way, so the pay waits for them.
		if (owner != null) {
			Skills.addXp(owner, Skill.COMBAT, XpTable.slayerBoss(ritual.family.mobs(), tier.number()));
			Records.slayer(owner, ritual.family.id());
			Cheer.slayer(owner, ritual.family.boss(), tier.number());
			Txt.send(owner, SlayerText.colour(ritual.family) + ritual.family.designation() + " &7is back in containment. Your pay is waiting on the board: &f/bounty");
		}
		int helperXp = Math.max(1, tier.xp() * Config.get().slayerHelperXpPercent / 100);
		for (Map.Entry<UUID, Double> share : Damage.shares(fight.boss()).entrySet()) {
			if (!share.getKey().equals(ritual.owner) && share.getValue() >= HELPER_MIN_SHARE) {
				Slayers.addXp(share.getKey(), ritual.family, helperXp);
			}
		}
	}
}
