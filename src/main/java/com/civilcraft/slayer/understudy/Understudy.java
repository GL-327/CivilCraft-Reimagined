package com.civilcraft.slayer.understudy;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.config.Config;
import com.civilcraft.core.gui.Confirm;
import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.player.ProfileKey;
import com.civilcraft.core.player.Profiles;
import com.civilcraft.core.text.Txt;
import com.civilcraft.economy.Coins;
import com.civilcraft.economy.Reason;
import com.civilcraft.items.Abilities;
import com.civilcraft.items.Ability;
import com.civilcraft.mobs.Family;
import com.civilcraft.mobs.MobType;
import com.civilcraft.mobs.boss.BossFight;
import com.civilcraft.slayer.Gear;
import com.civilcraft.slayer.Rituals;
import com.civilcraft.stats.damage.DamageEvents;
import com.civilcraft.vfx.Sfx;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The Understudy: a Project Charadrius subject from 1986 that took on any trait it was shown. It is summoned at the Slayer Altar
 * for coins alone, outside the seven families, and it is the only boss that gets better at whatever is used against it.
 */
public final class Understudy {
	/** What the summoner last cast, for the move that plays it back. */
	public record Cast(String name, int mana, double cooldownSeconds) {
	}

	/** Saved per player. A kill is a permanent mark. */
	public static final class Mark {
		public int kills;
		public long firstKill;
	}

	public static final ProfileKey<Mark> KEY = ProfileKey.of("understudy", Mark.class, Mark::new);

	public static final String NAME = "The Understudy";
	public static final double HP = 1_350_000;

	static final MobType BOSS = MobType.define("the_understudy", EntityTypes.ZOMBIE)
		.name(NAME).family(Family.OTHER).level(70).hp(HP).damage(Gear.G4.raw(18)).defense(30).scale(2.8)
		.equip(EquipmentSlot.HEAD, "understudy_faceplate")
		.equip(EquipmentSlot.CHEST, "understudy_carapace")
		.equip(EquipmentSlot.LEGS, "understudy_greaves")
		.equip(EquipmentSlot.FEET, "understudy_treads");

	private static final int COUNTDOWN_SECONDS = 5;
	private static final double WANDER_LIMIT = 16;

	private static final Map<UUID, UnderstudyFight> FIGHTS = new HashMap<>();
	private static final Map<UUID, Cast> LAST = new HashMap<>();
	private static final Set<UUID> SUMMONING = new HashSet<>();

	private Understudy() {
	}

	public static void init() {
		ServerLifecycleEvents.SERVER_STARTING.register(server -> {
			FIGHTS.clear();
			LAST.clear();
			SUMMONING.clear();
		});
		Abilities.onCast(use -> {
			Ability ability = use.ability();
			LAST.put(use.player().getUUID(), new Cast(ability.name(), ability.mana(), ability.cooldownSeconds()));
		});
		ServerPlayerEvents.LEAVE.register(player -> LAST.remove(player.getUUID()));
		BossFight.ENDED.register((fight, defeated) -> {
			if (fight instanceof UnderstudyFight own) {
				FIGHTS.values().remove(own);
			}
		});
		DamageEvents.PLAYER_KILLED.register((victim, killer, cause) -> {
			UnderstudyFight fight = FIGHTS.get(victim.getUUID());
			if (fight != null) {
				fight.stop("&8The Understudy has seen enough. It is gone.");
			}
		});
		UnderstudyFight.listen();
	}

	/** Whether this player has recontained The Understudy at least once. */
	public static boolean killed(UUID player) {
		return Profiles.of(player).get(KEY).kills > 0;
	}

	static @Nullable Cast lastCast(UUID player) {
		return LAST.get(player);
	}

	static void register(UUID summoner, UnderstudyFight fight) {
		FIGHTS.put(summoner, fight);
	}

	/** Records the kill on the profile. */
	static void mark(UUID player) {
		Mark mark = Profiles.of(player).get(KEY);
		if (mark.kills++ == 0) {
			mark.firstKill = System.currentTimeMillis();
		}
		Profiles.of(player).markDirty();
	}

	// The altar's entry.

	/** The altar's icon for it, whoever looks. */
	public static Icon icon(ServerPlayer player) {
		long price = Config.get().understudyPrice;
		int kills = Profiles.of(player).get(KEY).kills;
		return Icon.of(Items.ECHO_SHARD).name("&6The Understudy").glint().lore(List.of(
			"&7Specimen file: Project Charadrius, 1986",
			"&7No slayer level or charge needed.",
			"&7It learns from everything you use on it.",
			"",
			"&7Price: &e" + Txt.num(price) + " coins",
			"&7Recontained: &f" + (kills == 0 ? "never" : kills + (kills == 1 ? " time" : " times")),
			"&cThe price is not refunded if you fall.",
			"",
			"&eClick to summon"));
	}

	public static void ask(ServerPlayer player) {
		long price = Config.get().understudyPrice;
		Icon summary = Icon.of(Items.ECHO_SHARD).name("&6" + NAME).lore("&7Price: &e" + Txt.num(price) + " coins", "&7No refund if it wins.");
		Confirm.ask(player, "&8Pay " + Txt.num(price) + " coins?", summary, () -> summon(player));
	}

	private static void summon(ServerPlayer player) {
		UUID id = player.getUUID();
		if (FIGHTS.containsKey(id) || SUMMONING.contains(id)) {
			Txt.send(player, "&cIt is already here.");
			return;
		}
		BlockPos spot = Rituals.findSpot(player);
		if (spot == null) {
			Txt.send(player, "&cNot enough open ground here. Find a clearing.");
			return;
		}
		long price = Config.get().understudyPrice;
		if (!Coins.take(id, price, Reason.SLAYER_FEE, NAME)) {
			Txt.send(player, "&cYou need " + Txt.num(price) + " coins in your purse.");
			return;
		}
		player.closeContainer();
		SUMMONING.add(id);
		countdown(id, Vec3.atBottomCenterOf(spot), player.level(), COUNTDOWN_SECONDS);
	}

	/** An admin fight: no fee, no mark and no rewards beyond the drops. */
	public static void spawn(ServerPlayer admin) {
		BlockPos spot = Rituals.findSpot(admin);
		Vec3 centre = spot == null ? admin.position() : Vec3.atBottomCenterOf(spot);
		begin(admin, centre, false);
	}

	private static void countdown(UUID id, Vec3 spot, ServerLevel level, int seconds) {
		ServerPlayer player = Tasks.server().getPlayerList().getPlayer(id);
		if (player == null || !player.isAlive() || player.level() != level || player.position().distanceTo(spot) > WANDER_LIMIT) {
			// Nothing has been seen yet, so the fee goes back.
			SUMMONING.remove(id);
			Coins.give(id, Config.get().understudyPrice, Reason.SLAYER_REWARD, NAME + " refund");
			if (player != null) {
				Txt.send(player, "&7You left the circle. The fee was returned.");
			}
			return;
		}
		if (seconds <= 0) {
			SUMMONING.remove(id);
			begin(player, spot, true);
			return;
		}
		Sfx.circle(level, spot.add(0, 0.3, 0), UnderstudyFight.ARENA_RADIUS, new DustParticleOptions(UnderstudyFx.BRASS, 2f), 72);
		Sfx.circle(level, spot.add(0, 0.3, 0), UnderstudyFight.ARENA_RADIUS * (seconds / (double) COUNTDOWN_SECONDS), ParticleTypes.END_ROD, 36);
		Sfx.play(level, spot, SoundEvents.BEACON_AMBIENT, 2f, 0.5f + 0.1f * (COUNTDOWN_SECONDS - seconds));
		Txt.title(player, "&6" + seconds, "&7Something is being measured", 0, 24, 0);
		Tasks.later(20, () -> countdown(id, spot, level, seconds - 1));
	}

	private static void begin(ServerPlayer player, Vec3 centre, boolean paid) {
		UnderstudyFight fight = new UnderstudyFight(player.level(), centre, player.getUUID(), paid);
		register(player.getUUID(), fight);
		fight.start();
		player.sendSystemMessage(Txt.of("&8[Charadrius Protocol engaged]"));
	}
}
