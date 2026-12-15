package com.civilcraft.world.boss;

import com.civilcraft.core.config.Config;
import com.civilcraft.core.text.Txt;
import com.civilcraft.economy.Coins;
import com.civilcraft.economy.Reason;
import com.civilcraft.items.pet.PetPerks;
import com.civilcraft.mobs.Loot;
import com.civilcraft.mobs.MobType;
import com.civilcraft.mobs.Mobs;
import com.civilcraft.mobs.boss.BossFight;
import com.civilcraft.records.Records;
import com.civilcraft.skills.Skill;
import com.civilcraft.skills.Skills;
import com.civilcraft.skills.XpTable;
import com.civilcraft.stats.PlayerStats;
import com.civilcraft.stats.Stat;
import com.civilcraft.stats.Vitals;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.DamageEvents;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.stats.damage.Strike;
import com.civilcraft.vfx.Arena;
import com.civilcraft.vfx.Displays;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The shared half of the three world bosses: a 32-block arena, HP and cadence that grow with the crowd, the despawn
 * timer, mechanic credit, and loot rolled for every participant by damage share. A boss builds its moves from
 * {@link com.civilcraft.slayer.MoveSpec} rows and dresses its body in {@link #dress}.
 */
public abstract class WorldBossFight extends BossFight {
	public static final double ARENA_RADIUS = 32;
	/** Participants are counted this far from the centre, which is further than the arena so a crowd at the edge counts. */
	public static final double COUNT_RADIUS = 64;
	public static final int ARRIVAL_TICKS = 100;

	private static final int RECOUNT_TICKS = 30 * 20;
	private static final int ARENA_LINGER_TICKS = 100;
	private static final double CADENCE_PER_EXTRA = 0.04;
	private static final double CADENCE_FLOOR = 0.6;

	private static final List<WorldBossFight> LIVE = new ArrayList<>();

	private final MobType type;
	private final Rewards.Table table;
	private final Map<UUID, Integer> actions = new HashMap<>();
	private final int colour;
	private int counted;
	private int ticks;

	protected WorldBossFight(MobType type, Rewards.Table table, int colour, ServerLevel level, Vec3 centre, int participants) {
		super(type, level, centre, ARENA_RADIUS);
		this.type = type;
		this.table = table;
		this.colour = colour;
		this.counted = Math.clamp(participants, 1, Config.get().worldBossMaxParticipants);
		arenaLingers(ARENA_LINGER_TICKS);
		arenaStyle(this::ritualStyle);
	}

	static void hook() {
		DamageEvents.BEFORE_HIT.register(strike -> {
			for (WorldBossFight fight : LIVE) {
				if (fight.isBody(strike.victim())) {
					WorldBosses.lodge(strike);
				}
				fight.struck(strike);
			}
		});
		DamageEvents.AFTER_HIT.register((victim, attacker, amount, crit, kind) -> {
			for (WorldBossFight fight : List.copyOf(LIVE)) {
				fight.landed(victim, attacker, amount);
			}
		});
	}

	/** Starts the fight. A boss that needs something first answers with one plain line when it cannot, and nothing has started. */
	public @Nullable String launch() {
		start();
		return null;
	}

	/** Puts the boss's body displays on it, once it has spawned. */
	protected abstract void dress();

	/** True for the boss and any prop that counts as the boss's body for damage bonuses. */
	protected boolean isBody(LivingEntity victim) {
		return victim == boss();
	}

	/** Adjusts a hit before it lands, for rules like a weak point that only takes close hits. */
	protected void struck(Strike strike) {
	}

	/** Called after any hit; a segmented boss passes the damage on to its real hitbox here. */
	protected void landed(LivingEntity victim, @Nullable Entity attacker, double amount) {
	}

	/** The participant count the HP is currently scaled for. */
	public final int counted() {
		return counted;
	}

	@Override
	protected final void onStart() {
		LIVE.add(this);
		onCleanup(() -> LIVE.remove(this));
		Mobs.setMaxHp(boss(), bodyHp(counted) * Config.get().bossHealthMultiplier);
		after(Config.get().worldBossDespawnMinutes * 60 * 20, () -> stop("&7" + type.name() + " withdraws into the wilds."));
		dress();
	}

	@Override
	protected void onTick() {
		if (++ticks % RECOUNT_TICKS == 0) {
			recount();
		}
		tickBody();
	}

	/** Per-tick work of the concrete boss. */
	protected void tickBody() {
	}

	/** Players within {@link #COUNT_RADIUS}: HP only ever rises with them. */
	private void recount() {
		int near = 0;
		for (ServerPlayer player : level.players()) {
			if (player.isAlive() && !player.isSpectator() && !player.isCreative()
				&& Math.hypot(player.getX() - centre.x, player.getZ() - centre.z) <= COUNT_RADIUS) {
				near++;
			}
		}
		int cap = Config.get().worldBossMaxParticipants;
		if (Math.min(near, cap) > counted) {
			counted = Math.min(near, cap);
			Mobs.setMaxHp(boss(), bodyHp(counted) * Config.get().bossHealthMultiplier);
			for (ServerPlayer player : present()) {
				Txt.actionBar(player, "&c" + type.name() + " grows stronger: " + counted + " fighters");
			}
		}
	}

	/** Boss max HP for {@code participants}, capped by the config. */
	public static double hpFor(int participants) {
		return Rewards.hp(Math.min(participants, Config.get().worldBossMaxParticipants));
	}

	/** This boss's max HP for {@code participants}. A boss that is not one of the server world's own says its own. */
	protected double bodyHp(int participants) {
		return hpFor(participants);
	}

	@Override
	protected double healthScale(int participants) {
		return bodyHp(Math.max(participants, counted)) / type.maxHp();
	}

	@Override
	protected double cadenceScale(int participants) {
		return Math.max(CADENCE_FLOOR, 1 - CADENCE_PER_EXTRA * (participants - 1));
	}

	/** One mechanic action (a weak point broken, a totem grounded, a vent closed) for each of these players. */
	protected final void credit(Collection<ServerPlayer> players) {
		for (ServerPlayer player : players) {
			actions.merge(player.getUUID(), 1, Integer::sum);
			Txt.actionBar(player, "&a+1 mechanic credit");
		}
	}

	/** Raw damage that takes {@code percent} of a matched player's HP, at {@code rawPerPercent} raw per 1%. */
	protected static double raw(double rawPerPercent, double percent) {
		return rawPerPercent * percent;
	}

	/** Hits every present player in {@code radius} of {@code at} directly, with no line-of-sight test (storms, avalanches). */
	protected final void hitEveryone(double radius, double damage, double knockback, Vec3 from) {
		for (ServerPlayer player : present()) {
			if (Math.hypot(player.getX() - centre.x, player.getZ() - centre.z) <= radius && Damage.deal(player, boss(), Hit.mob(damage(damage)).knockback(0))
				&& knockback > 0) {
				Damage.knockback(player, from, knockback);
			}
		}
	}

	/** An invisible hitbox: the visible body is displays. */
	protected final void hideBody(Mob mob) {
		mob.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, MobEffectInstance.INFINITE_DURATION, 0, false, false, false));
		mob.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, MobEffectInstance.INFINITE_DURATION, 0, false, false, false));
	}

	@Override
	protected final void distributeLoot(Map<UUID, Double> shares, Vec3 where) {
		Map<UUID, Integer> tiers = Rewards.tiers(shares, actions);
		tiers.forEach((id, tier) -> {
			ServerPlayer player = level.getServer().getPlayerList().getPlayer(id);
			if (player != null && player.level() == level) {
				pay(player, tier, where);
			}
		});
	}

	private void pay(ServerPlayer player, int tier, Vec3 where) {
		double magicFind = PlayerStats.get(player, Stat.MAGIC_FIND);
		Rewards.Outcome outcome = Rewards.roll(table, tier, magicFind, PetPerks.bossRareChancePercent(player), player.getRandom()::nextDouble);
		List<Loot.Drop> drops = new ArrayList<>();
		outcome.items().forEach((item, count) -> drops.add(isRare(item) ? Loot.rare(item, 1) : Loot.drop(item, count, count, 1)));
		if (!drops.isEmpty()) {
			Loot.of(drops.toArray(Loot.Drop[]::new)).dropFor(player, level, where, 1, 1);
			if (drops.stream().anyMatch(Loot.Drop::rare)) {
				PetPerks.onRareDrop(player);
			}
		}
		Coins.give(player.getUUID(), outcome.coins(), Reason.MOB_KILL, type.name());
		double xp = XpTable.worldBoss(tier);
		Skills.addXp(player, Skill.COMBAT, xp);
		Records.worldBoss(player, type.id());
		Txt.send(player, "&6Tier " + tier + " reward &7- &e" + Txt.num(outcome.coins()) + " coins&7, &b" + Txt.num(xp) + " Combat XP");
	}

	private boolean isRare(String item) {
		return !item.equals(table.trophy());
	}

	/** Pillars of the terrain the fight stands on, with glyphs in the boss's colour. */
	private Arena.Options ritualStyle() {
		BlockPos floor = BlockPos.containing(centre).below();
		BlockState ground = level.getBlockState(floor);
		BlockState pillar = ground.isCollisionShapeFullBlock(level, floor) ? ground : Blocks.DEEPSLATE.defaultBlockState();
		return new Arena.Options(pillar, Displays.concrete(colour), 7);
	}

	/** Current HP as a fraction of max, 1 before the boss exists. */
	public final double healthFraction() {
		return Vitals.maxHp(boss()) <= 0 ? 1 : Vitals.hp(boss()) / Vitals.maxHp(boss());
	}
}
