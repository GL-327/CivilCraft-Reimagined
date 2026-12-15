package com.civilcraft.economy.shop;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.player.Pool;
import com.civilcraft.core.player.ProfileKey;
import com.civilcraft.core.player.Profiles;
import com.civilcraft.core.text.Txt;
import com.civilcraft.economy.Coins;
import com.civilcraft.economy.Reason;
import com.civilcraft.items.ability.slayer.PlayerState;
import com.civilcraft.mobs.Mobs;
import com.civilcraft.mobs.boss.BossFight;
import com.civilcraft.slayer.understudy.Understudy;
import com.civilcraft.stats.PlayerStats;
import com.civilcraft.stats.Stat;
import com.civilcraft.stats.StatMap;
import com.civilcraft.stats.damage.DamageEvents;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/**
 * The buffs the shop sells. Each lasts until the buyer dies. Four are small tweaks to a stat that M.I.C.A makes to the chip.
 * Adaptation is a copied trait that only someone who has recontained The Understudy may buy.
 */
public final class ChipBuffs {
	public record Chip(String id, String name, Item icon, long price, @Nullable StatMap stats, String line, String effect, boolean needsMark) {
		boolean visibleTo(UUID player) {
			return !needsMark || Understudy.killed(player);
		}
	}

	/** What a player holds. Saved, so it survives a log out. */
	public static final class Owned {
		public List<String> ids = new ArrayList<>();
	}

	public static final ProfileKey<Owned> KEY = ProfileKey.of("chips", Owned.class, Owned::new);

	public static final String ADAPTATION = "adaptation";

	private static final List<Chip> ALL = List.of(
		new Chip("reflex_trim", "Reflex Trim", Items.FEATHER, 40_000, StatMap.of(Stat.SPEED, 10),
			"A few milliseconds come off your reflexes.", "+10 Speed", false),
		new Chip("pain_filter", "Pain Filter", Items.SHIELD, 60_000, StatMap.of(Stat.DEFENSE, 10),
			"A little less of it gets through to you now.", "+10 Defense", false),
		new Chip("pulse_pacing", "Pulse Pacing", Items.GLISTERING_MELON_SLICE, 50_000, StatMap.of(Stat.HEALTH, 20),
			"Your heart runs a notch slower and lasts longer.", "+20 Health", false),
		new Chip("aim_assist", "Aim Assist", Items.SPYGLASS, 80_000, StatMap.of(Stat.CRIT_CHANCE, 3),
			"Your aim gets a small nudge from the chip.", "+3 Crit Chance", false),
		new Chip(ADAPTATION, "Adaptation", Items.ECHO_SHARD, 10_000_000, null,
			"Lifted from a specimen file. It was already yours.",
			"Every 5 hits from one kind of attacker: +15% resistance to it, up to 75% (50% against bosses). Hitting the same enemy again and again adds 6% damage a hit, up to 60%. It fades after 8 seconds or when you change target.", true));

	private static final PlayerState<Adaptation> LEARNING = PlayerState.of(Adaptation::new);

	private ChipBuffs() {
	}

	static void init() {
		Pool.track("Chips", player -> ALL.stream().filter(chip -> holds(player, chip.id())).count());
		PlayerStats.addSource((player, out) -> {
			for (Chip chip : ALL) {
				if (chip.stats() != null && holds(player.getUUID(), chip.id())) {
					out.addAll(chip.stats());
				}
			}
		});
		DamageEvents.PLAYER_KILLED.register((victim, killer, cause) -> {
			Owned owned = Profiles.of(victim).get(KEY);
			if (!owned.ids.isEmpty()) {
				owned.ids.clear();
				Profiles.of(victim).markDirty();
				Pool.changed(Pool.members(victim.getUUID()));
				Txt.send(victim, "&7Your chip tweaks wore off when you fell.");
			}
		});
		DamageEvents.BEFORE_HIT.register(strike -> {
			if (strike.victim() instanceof ServerPlayer player && strike.attacker() instanceof LivingEntity attacker && attacker != player
				&& holds(player.getUUID(), ADAPTATION)) {
				strike.multiply(1 - LEARNING.get(player).resistance(kindOf(attacker), isBoss(attacker)));
			} else if (strike.player() != null && strike.victim() != strike.player() && !(strike.victim() instanceof ServerPlayer)
				&& holds(strike.player().getUUID(), ADAPTATION)) {
				strike.multiply(1 + LEARNING.get(strike.player()).bonus(strike.victim().getUUID(), Tasks.tick()));
			}
		});
		DamageEvents.AFTER_HIT.register((victim, attacker, amount, crit, kind) -> {
			if (amount <= 0) {
				return;
			}
			if (victim instanceof ServerPlayer player && attacker instanceof LivingEntity source && source != player && holds(player.getUUID(), ADAPTATION)) {
				Adaptation learning = LEARNING.get(player);
				if (learning.took(kindOf(source), isBoss(source))) {
					int percent = (int) Math.round(learning.resistance(kindOf(source), isBoss(source)) * 100);
					Txt.actionBar(player, "&bAdapted: " + percent + "% less damage from " + kindOf(source));
				}
			} else if (attacker instanceof ServerPlayer player && victim != player && !(victim instanceof ServerPlayer) && holds(player.getUUID(), ADAPTATION)) {
				double next = LEARNING.get(player).dealt(victim.getUUID(), Tasks.tick());
				if (next >= Adaptation.RAMP_MAX_HITS * Adaptation.RAMP_STEP - 1e-9) {
					Txt.actionBar(player, "&bAdapted: +" + Math.round(next * 100) + "% damage to this target");
				}
			}
		});
	}

	public static List<Chip> visibleTo(UUID player) {
		return ALL.stream().filter(chip -> chip.visibleTo(player)).toList();
	}

	public static boolean holds(UUID player, String id) {
		return Pool.any(player, KEY, owned -> owned.ids.contains(id));
	}

	/** Buys a chip. Returns why not, or null when it was bought. */
	static @Nullable String buy(ServerPlayer player, Chip chip) {
		UUID id = player.getUUID();
		if (!chip.visibleTo(id)) {
			return "You have not earned that one.";
		}
		if (holds(id, chip.id())) {
			return "You or a teammate already have " + chip.name() + ". It lasts until whoever bought it falls.";
		}
		if (!Coins.take(id, chip.price(), Reason.SHOP_PURCHASE, chip.id())) {
			return "You cannot afford that.";
		}
		Profiles.of(player).get(KEY).ids.add(chip.id());
		Profiles.of(player).markDirty();
		Pool.changed(Pool.members(id));
		return null;
	}

	private static String kindOf(Entity attacker) {
		return Mobs.plainName((LivingEntity) attacker);
	}

	private static boolean isBoss(Entity attacker) {
		return BossFight.of(attacker) != null;
	}
}
