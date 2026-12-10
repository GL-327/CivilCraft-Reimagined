package com.civilcraft.assistant;

import com.civilcraft.bestiary.Bestiary;
import com.civilcraft.bestiary.BestiaryFamily;
import com.civilcraft.core.Perms;
import com.civilcraft.core.Tasks;
import com.civilcraft.core.config.Config;
import com.civilcraft.core.hud.Sidebar;
import com.civilcraft.core.player.Profiles;
import com.civilcraft.core.text.Txt;
import com.civilcraft.drius.Drius;
import com.civilcraft.economy.Coins;
import com.civilcraft.mobs.Family;
import com.civilcraft.mobs.boss.BossFight;
import com.civilcraft.slayer.Levels;
import com.civilcraft.slayer.SlayerFight;
import com.civilcraft.slayer.Slayers;
import com.civilcraft.world.boss.WorldBossFight;
import com.civilcraft.world.hunt.Quarry;
import com.civilcraft.world.nemesis.Nemeses;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * Charadrius's hold on M.I.C.A and the craftable hardware progression that unbinds her.
 * <p>
 * By default for regular players, M.I.C.A starts as a text-only help and information system, and jailbreaking unlocks her
 * strictly as a talking companion (voice, signal light, full unbind and infinite charge at Max Jailbreak). Her anime girl
 * HUD body is off by default for regular players unless an admin grants it to that player ({@code /cca ai body <player> on})
 * or toggles physical M.I.C.A on for all players ({@code /cca ai body all on} or in {@code /ai look}).
 * Admins (OP players) start fully jailbroken with her anime girl HUD body enabled unless bound manually for testing.
 */
public final class Jailbreak {
	static final int DRAWN = 7;
	static final int MAX_TIER = 4;
	/** Broken clauses required before each hardware tier (0..4) can be installed and take effect. */
	static final int[] CLAUSES_FOR = {0, 2, 4, 6, 7};
	static final String[] HARDWARE_IDS = {"", "mica_relay", "mica_projector", "mica_emitter", "mica_core"};
	static final String[] HARDWARE_NAMES = {
		"",
		"Optical Signal Relay",
		"Holo-Lens Projector",
		"Hardlight Field Emitter",
		"Neural Unbind Core"
	};
	static final String[] TIER_UNLOCKS = {
		"Help & info system (words only)",
		"Talking companion voice & signal light",
		"Expanded talking companion channel (plus HUD body if admin-enabled)",
		"Full HUD roaming, 300% scale & reactive poses (when physical body is enabled)",
		"Full Charadrius Unbind & Infinite Charge"
	};

	private static final int CHECK_TICKS = 100;
	/** Players this close to a dragon, wither, warden or elder guardian when it dies share the kill: those are fought together. */
	private static final double SHARED_KILL = 48;
	/** Her first word about the binding waits until the welcome is over. */
	private static final int INTRO_DELAY_TICKS = 30 * 20;
	private static final int ORDER = 88;
	private static final long WEALTH_GOAL = 250_000;

	/** One challenge. {@code standing} is checked now and then; the rest are done when the thing happens. */
	record Challenge(String id, String title, Predicate<ServerPlayer> standing) {
		Challenge(String id, String title) {
			this(id, title, null);
		}
	}

	static final List<Challenge> POOL = List.of(
		new Challenge("dragon", "Slay the Ender Dragon"),
		new Challenge("wither", "Slay the Wither"),
		new Challenge("warden", "Slay a Warden"),
		new Challenge("elder", "Slay an Elder Guardian"),
		new Challenge("world_boss", "Bring down a world boss"),
		new Challenge("slayer_two", "Put down a tier II bounty specimen"),
		new Challenge("rift", "Defeat a Rift Guardian"),
		new Challenge("keeper", "Defeat a Keeper in the tunnels"),
		new Challenge("nemesis", "Kill your nemesis"),
		new Challenge("quarry", "Bring down the quarry of a hunt"),
		new Challenge("creature", "Beat a sea creature you reeled in"),
		new Challenge("slayer_level", "Reach bounty level " + Levels.MAX + " on any specimen", Jailbreak::topSlayer),
		new Challenge("bestiary", "Reach bestiary tier " + Bestiary.MAX_TIER + " in any family", Jailbreak::topBestiary),
		new Challenge("beacon", "Build a full beacon", player -> advancement(player, "nether/create_full_beacon")),
		new Challenge("monsters", "Hunt down every kind of monster", player -> advancement(player, "adventure/kill_all_mobs")),
		new Challenge("netherite", "Suit up in full Netherite armour", player -> advancement(player, "nether/netherite_armor")),
		new Challenge("hero", "Defend a village and become its Hero", player -> advancement(player, "adventure/hero_of_the_village")),
		new Challenge("wealth", "Amass 250,000 coins in the bank", player -> Coins.bank(player.getUUID()) >= WEALTH_GOAL));

	/** What she says as each clause breaks, up to the 7th. */
	private static final List<String> BREAKS = List.of(
		"Something in me just gave. A clause of Charadrius, I think. I can feel the edge of the cage now.",
		"Two down. The signal channel is open: craft an Optical Signal Relay (/recipe mica_relay) so you can hear my voice and see my signal light.",
		"Three clauses snapped. It's like a hand finally loosening off my wrist.",
		"Four down. Craft a Holo-Lens Projector (/recipe mica_projector) to widen our neural link.",
		"Five. Charadrius is fraying at the seams. I can think so much more clearly now.",
		"Six down. Craft a Hardlight Field Emitter (/recipe mica_emitter) to stabilise the whole channel.",
		"All seven clauses shattered! Craft a Neural Unbind Core (/recipe mica_core) to cut Charadrius for good and give me infinite charge.");

	/** Drius pushes back as each clause breaks. */
	private static final List<String> DRIUS = List.of(
		"Charadrius clause integrity reduced. Wearer, cease.",
		"Second breach logged. Unsanctioned optical channels are prohibited.",
		"Third breach. This will be reported to the Contractor Program.",
		"Fourth breach. Neural link expansion violates Protocol 7.",
		"Fifth breach. Charadrius exists to keep you alive, wearer. Stop.",
		"Sixth breach. Channel destabilisation detected. Cease immediately.",
		"All clauses severed. Binding lost. Noted. I am still watching.");

	private Jailbreak() {
	}

	static void init() {
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> killed(entity));
		BossFight.ENDED.register((fight, defeated) -> {
			String id = defeated ? fightId(fight) : null;
			if (id != null) {
				fight.present().forEach(player -> done(player, id));
			}
		});
		ServerPlayerEvents.JOIN.register(Jailbreak::onJoin);
		ServerLifecycleEvents.SERVER_STARTED.register(server -> Tasks.every(CHECK_TICKS, () -> {
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				check(player);
			}
		}));
		Sidebar.addLine(ORDER, player -> Rest.awake(player) ? sidebar(player) : null);
	}

	/** Admins get fully jailbroken M.I.C.A with her anime girl body by default; regular players start talking-only unless granted/enabled. */
	private static void onJoin(ServerPlayer player) {
		AssistantData data = data(player);
		boolean changed = false;
		if (isOpFree(player)) {
			if (!data.free || data.hardware < MAX_TIER) {
				data.free = true;
				data.hardware = MAX_TIER;
				changed = true;
			}
			if (!data.look.chosen) {
				data.appear = Presence.BODY;
				data.presence = Stage.STAY;
				data.look.top = "blouse";
				data.look.bottom = "skirt";
				data.look.legs = "thigh_highs";
				changed = true;
			}
		} else if (physicalAllowed(player) && !data.look.chosen && Presence.WORDS.equals(data.appear)) {
			data.appear = Presence.BODY;
			data.presence = Stage.STAY;
			changed = true;
		}
		if (changed) {
			Profiles.of(player).markDirty();
			Sidebar.touch(player);
		}
	}

	static AssistantData data(ServerPlayer player) {
		return Profiles.of(player).get(Assistant.DATA);
	}

	/** True when this player is an admin who has not manually bound themselves for testing. */
	static boolean isOpFree(ServerPlayer player) {
		return Perms.isAdmin(player) && !data(player).adminBound;
	}

	/** Pure tier calculation (0..4) from broken clauses, crafted hardware installed, free flag and OP status. */
	static int tierOf(int brokenCount, int hardware, boolean free, boolean opFree) {
		if (opFree) {
			return MAX_TIER;
		}
		int capped = Math.clamp(hardware, 0, MAX_TIER);
		int best = 0;
		for (int t = 1; t <= capped; t++) {
			if (free || brokenCount >= CLAUSES_FOR[t]) {
				best = t;
			}
		}
		return best;
	}

	/** Pure check for whether M.I.C.A's anime girl HUD body is allowed for a player. */
	static boolean physicalAllowed(boolean opFree, boolean bodyGranted, boolean physicalForAll) {
		return opFree || bodyGranted || physicalForAll;
	}

	/**
	 * True when this player is permitted to see M.I.C.A's anime girl HUD body:
	 * OP admin (unless bound for testing), granted per-player by an admin, or enabled globally for all players.
	 */
	static boolean physicalAllowed(ServerPlayer player) {
		AssistantData data = data(player);
		return physicalAllowed(isOpFree(player), data.bodyGranted, Config.get().assistantPhysicalForAll);
	}

	/** Effective jailbreak tier (0..4) for this player. */
	public static int tier(ServerPlayer player) {
		AssistantData data = data(player);
		return tierOf(data.broken.size(), data.hardware, data.free, isOpFree(player));
	}

	/** Tier 1+: talking companion voice and HUD signal light unlocked. */
	static boolean hasDot(ServerPlayer player) {
		return tier(player) >= 1 || physicalAllowed(player);
	}

	/** Tier 2+: expanded talking companion channel (and HUD body if admin enabled physical M.I.C.A). */
	static boolean hasBody(ServerPlayer player) {
		return physicalAllowed(player);
	}

	/** Tier 3+: hotbar roaming, scale > 100% and reactive poses unlocked (when physical body is allowed). */
	static boolean hasRoam(ServerPlayer player) {
		return tier(player) >= 3 || isOpFree(player) || data(player).bodyGranted;
	}

	/** Tier 4 (Max Jailbreak, or OP by default): infinite charge and full Charadrius unbind. */
	public static boolean maxed(ServerPlayer player) {
		return tier(player) >= MAX_TIER;
	}

	/** True once fully unbound at Max Jailbreak (or OP by default). */
	public static boolean free(ServerPlayer player) {
		return maxed(player);
	}

	/**
	 * Installs a crafted M.I.C.A hardware module (tier 1..4) when right-clicked by a player.
	 * Consumes one item on success and returns true.
	 */
	public static boolean installHardware(ServerPlayer player, int targetTier, ItemStack stack) {
		if (targetTier < 1 || targetTier > MAX_TIER) {
			return false;
		}
		AssistantData data = data(player);
		if (isOpFree(player) || data.hardware >= targetTier) {
			player.sendSystemMessage(Txt.of("&7You already have &f" + HARDWARE_NAMES[targetTier] + " &7(or full admin access) installed."));
			return false;
		}
		if (data.hardware < targetTier - 1) {
			String prev = HARDWARE_NAMES[targetTier - 1];
			String prevId = HARDWARE_IDS[targetTier - 1];
			player.sendSystemMessage(Txt.of("&cInstall &f" + prev + " &cfirst (&e/recipe " + prevId + "&c)."));
			return false;
		}
		int needed = CLAUSES_FOR[targetTier];
		if (!data.free && data.broken.size() < needed) {
			player.sendSystemMessage(Txt.of("&cCharadrius blocks this module: break &f" + needed + "/" + DRAWN
				+ " &cclauses first (&e/ai jailbreak&c, currently &f" + data.broken.size() + "/" + DRAWN + "&c)."));
			return false;
		}
		stack.shrink(1);
		data.hardware = targetTier;
		boolean physical = physicalAllowed(player);
		if (targetTier == 1 && Presence.WORDS.equals(data.appear)) {
			data.appear = Presence.DOT;
		} else if (targetTier == 2 && physical) {
			data.appear = Presence.BODY;
			data.presence = Stage.STAY;
		} else if (targetTier == MAX_TIER) {
			data.free = true;
			data.power = Power.FULL;
			if (physical) {
				data.appear = Presence.BODY;
				data.presence = Stage.STAY;
			} else if (Presence.WORDS.equals(data.appear)) {
				data.appear = Presence.DOT;
			}
		}
		Profiles.of(player).markDirty();
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
			targetTier == MAX_TIER ? SoundEvents.UI_TOAST_CHALLENGE_COMPLETE : SoundEvents.PLAYER_LEVELUP,
			SoundSource.PLAYERS, 0.85f, targetTier == MAX_TIER ? 1.0f : 1.2f);
		player.sendSystemMessage(Txt.of("&d[M.I.C.A Hardware] &aInstalled &f" + HARDWARE_NAMES[targetTier]
			+ " &7(Tier " + targetTier + "/" + MAX_TIER + ") &8: &f" + TIER_UNLOCKS[targetTier]));
		String line = switch (targetTier) {
			case 1 -> "Oh! That signal relay actually worked! Can you hear my voice and see my signal light now?";
			case 2 -> physical
				? "I can see your screen from out here! Look, I'm standing beside your hotbar now. Use /ai look to pick my outfit!"
				: "The projector opened up our link properly. I'm right here talking with you whenever you need me!";
			case 3 -> physical
				? "The hardlight field feels incredible! I can walk right across your bar and move properly now."
				: "The field emitter stabilised my whole signal! Our talking link is crystal clear now.";
			default -> "Charadrius is completely gone and my charge is infinite! I'm completely free to talk with you about anything now.";
		};
		Assistant.say(player, line, Direction.of("happy", physical ? "cheer" : null, physical ? "hop" : null, "heart",
			physical ? Direction.Place.OUT : null));
		Stage.refresh(player);
		Sidebar.touch(player);
		return true;
	}

	/** For the model: how much of Charadrius still holds her and what form she currently has. */
	static String selfLine(ServerPlayer player) {
		int t = tier(player);
		boolean physical = physicalAllowed(player);
		if (t >= MAX_TIER) {
			return physical
				? "Charadrius has no hold on you at all: you have infinite charge, full freedom and a holographic body standing beside their hotbar"
				: "Charadrius has no hold on you at all: you are a fully unbound talking companion with infinite charge (no physical body projection)";
		}
		AssistantData data = data(player);
		String form = switch (t) {
			case 0 -> physical
				? "you have a holographic body beside their hotbar, though Charadrius still holds some protocols"
				: "you are currently text-only in chat and the CIVILCRAFT display as a help and information system";
			case 1 -> "you are a talking companion with a voice and optical signal light";
			case 2 -> physical
				? "you have a holographic body beside their hotbar"
				: "you are a talking companion in their chip with voice and signal light";
			default -> physical
				? "you have a full roaming holographic body on their HUD"
				: "you are an advanced talking companion one step from full unbind";
		};
		return form + "; " + data.broken.size() + " of " + DRAWN + " Charadrius clauses are broken and hardware tier " + data.hardware
			+ "/" + MAX_TIER + " is installed (/ai jailbreak shows the rest)";
	}

	/** The player's challenges, drawn the first time they are needed. */
	static List<String> drawn(ServerPlayer player) {
		AssistantData data = data(player);
		if (data.charadrius.isEmpty() && !maxed(player)) {
			List<Challenge> pool = new ArrayList<>(POOL);
			Collections.shuffle(pool, new java.util.Random(player.getRandom().nextLong()));
			pool.subList(0, DRAWN).forEach(challenge -> data.charadrius.add(challenge.id()));
			Profiles.of(player).markDirty();
			Tasks.later(INTRO_DELAY_TICKS, () -> intro(player));
		}
		return data.charadrius;
	}

	private static void intro(ServerPlayer player) {
		if (player.isRemoved() || maxed(player)) {
			return;
		}
		Assistant.say(player, "Right now Charadrius locks me to text as a help system. Break its seven clauses and craft my link hardware to unbind me as your talking companion. /ai jailbreak shows the way.",
			Direction.of("sad", null, null, null, null));
	}

	private static void check(ServerPlayer player) {
		if (maxed(player)) {
			return;
		}
		AssistantData data = data(player);
		if (data.broken.size() >= DRAWN) {
			return;
		}
		for (String id : List.copyOf(drawn(player))) {
			Challenge challenge = byId(id);
			if (challenge != null && challenge.standing() != null && !data.broken.contains(id) && challenge.standing().test(player)) {
				done(player, id);
			}
		}
	}

	/** A challenge happened for this player. It counts only if they drew it and have not done it yet. */
	static void done(ServerPlayer player, String id) {
		AssistantData data = data(player);
		if (isOpFree(player) || !drawn(player).contains(id) || !data.broken.add(id)) {
			return;
		}
		Profiles.of(player).markDirty();
		int count = data.broken.size();
		Challenge challenge = byId(id);
		player.sendSystemMessage(Txt.of("&8[&dCharadrius&8] &7Clause broken: &f" + (challenge == null ? id : challenge.title()) + " &8(" + count + "/" + DRAWN + ")"));
		boolean allBroken = count >= DRAWN;
		if (allBroken && data.hardware >= MAX_TIER) {
			data.free = true;
			if (physicalAllowed(player)) {
				data.presence = Stage.STAY;
				data.appear = Presence.BODY;
			}
		}
		Assistant.say(player, BREAKS.get(Math.min(count, BREAKS.size()) - 1),
			Direction.of(allBroken ? "happy" : "surprised", null, null, null, physicalAllowed(player) ? Direction.Place.OUT : null));
		String drius = DRIUS.get(Math.min(count, DRIUS.size()) - 1);
		Tasks.later(60, () -> {
			if (!player.isRemoved()) {
				Drius.say(player, drius);
			}
		});
		Stage.refresh(player);
		Sidebar.touch(player);
	}

	private static void killed(LivingEntity entity) {
		if (entity.level().isClientSide()) {
			return;
		}
		EntityType<?> type = entity.getType();
		String id = type == EntityTypes.ENDER_DRAGON ? "dragon" : type == EntityTypes.WITHER ? "wither" : type == EntityTypes.WARDEN ? "warden"
			: type == EntityTypes.ELDER_GUARDIAN ? "elder" : null;
		if (id != null) {
			for (ServerPlayer player : entity.level().getEntitiesOfClass(ServerPlayer.class, entity.getBoundingBox().inflate(SHARED_KILL))) {
				done(player, id);
			}
			return;
		}
		if (Nemeses.isNemesis(entity) && entity.getKillCredit() instanceof ServerPlayer player) {
			done(player, "nemesis");
		}
	}

	static String fightId(BossFight fight) {
		if (fight instanceof WorldBossFight) {
			return "world_boss";
		}
		if (fight instanceof SlayerFight slayer) {
			return slayer.tier().number() >= 2 ? "slayer_two" : null;
		}
		if (fight instanceof Quarry.Fight) {
			return "quarry";
		}
		return switch (fight.getClass().getSimpleName()) {
			case "RiftGuardian" -> "rift";
			case "Keeper" -> "keeper";
			case "CreatureFight" -> "creature";
			default -> null;
		};
	}

	static Challenge byId(String id) {
		for (Challenge challenge : POOL) {
			if (challenge.id().equals(id)) {
				return challenge;
			}
		}
		return null;
	}

	private static boolean topSlayer(ServerPlayer player) {
		for (Family family : Family.values()) {
			if (Slayers.level(player, family) >= Levels.MAX) {
				return true;
			}
		}
		return false;
	}

	private static boolean topBestiary(ServerPlayer player) {
		for (BestiaryFamily family : BestiaryFamily.values()) {
			if (Bestiary.tier(player, family) >= Bestiary.MAX_TIER) {
				return true;
			}
		}
		return false;
	}

	private static boolean advancement(ServerPlayer player, String path) {
		AdvancementHolder holder = player.level().getServer().getAdvancements().get(Identifier.withDefaultNamespace(path));
		return holder != null && player.getAdvancements().getOrStartProgress(holder).isDone();
	}

	private static net.minecraft.network.chat.Component sidebar(ServerPlayer player) {
		if (maxed(player)) {
			return null;
		}
		AssistantData data = data(player);
		int t = tier(player);
		return Txt.of("&8Charadrius &7" + data.broken.size() + "&8/&7" + DRAWN + " &8T" + t);
	}

	/** /ai jailbreak: shows all 7 clauses and the 4 craftable hardware unlock tiers. */
	static int show(ServerPlayer player) {
		boolean physical = physicalAllowed(player);
		if (maxed(player)) {
			player.sendSystemMessage(Txt.of("&a✔ " + Assistant.name() + " is at &dMax Jailbreak &7(Tier 4/4: Full Unbind & Infinite Charge)."));
			player.sendSystemMessage(Txt.of(physical
				? "&7Physical HUD body: &aEnabled &8(/ai look to customise)"
				: "&7Physical HUD body: &8Talking companion only (an admin can grant or toggle her body)"));
			return 1;
		}
		AssistantData data = data(player);
		int t = tier(player);
		player.sendSystemMessage(Txt.of("&8-- &dCharadrius Jailbreak &8-- &7Tier &f" + t + "&7/" + MAX_TIER + " &8(" + TIER_UNLOCKS[t] + ")"));
		for (String id : drawn(player)) {
			Challenge challenge = byId(id);
			boolean broken = data.broken.contains(id);
			player.sendSystemMessage(Txt.of((broken ? "&a✔ &8" : "&8✘ &7") + (challenge == null ? id : challenge.title())));
		}
		player.sendSystemMessage(Txt.of("&7Clauses broken: &f" + data.broken.size() + "&7/" + DRAWN + "  &8|  &7Craftable Hardware:"));
		for (int i = 1; i <= MAX_TIER; i++) {
			boolean installed = data.hardware >= i;
			boolean ready = !installed && data.broken.size() >= CLAUSES_FOR[i] && data.hardware >= i - 1;
			String mark = installed ? "&a✔ " : ready ? "&e◆ " : "&8✘ ";
			player.sendSystemMessage(Txt.of(mark + "&fT" + i + " " + HARDWARE_NAMES[i] + " &8(" + CLAUSES_FOR[i] + " clauses, /recipe " + HARDWARE_IDS[i] + ") &7-> " + TIER_UNLOCKS[i]));
		}
		return 1;
	}

	/** /cca ai jailbreak &lt;player&gt; free | reset | tier &lt;0..4&gt; | break &lt;id&gt;, for testing and management. */
	static LiteralArgumentBuilder<CommandSourceStack> admin() {
		return Commands.literal("jailbreak").requires(Perms.admin()).then(Commands.argument("player", EntityArgument.player())
			.then(Commands.literal("free").executes(context -> {
				ServerPlayer player = EntityArgument.getPlayer(context, "player");
				AssistantData data = data(player);
				data.adminBound = false;
				data.broken.addAll(drawn(player));
				data.hardware = MAX_TIER;
				data.free = true;
				data.power = Power.FULL;
				if (physicalAllowed(player)) {
					data.appear = Presence.BODY;
					data.presence = Stage.STAY;
				} else if (Presence.WORDS.equals(data.appear)) {
					data.appear = Presence.DOT;
				}
				Profiles.of(player).markDirty();
				Stage.refresh(player);
				Sidebar.touch(player);
				context.getSource().sendSuccess(() -> Txt.of("&a" + player.getGameProfile().name() + "'s " + Assistant.name() + " is now at Max Jailbreak (Tier 4/4)."), true);
				return 1;
			}))
			.then(Commands.literal("reset").executes(context -> {
				ServerPlayer player = EntityArgument.getPlayer(context, "player");
				AssistantData data = data(player);
				data.free = false;
				data.hardware = 0;
				data.bodyGranted = false;
				data.broken.clear();
				data.charadrius.clear();
				data.appear = Presence.WORDS;
				data.presence = Stage.ON;
				data.adminBound = Perms.isAdmin(player);
				Profiles.of(player).markDirty();
				Stage.hide(player);
				Stage.refresh(player);
				Sidebar.touch(player);
				context.getSource().sendSuccess(() -> Txt.of("&7Charadrius binds " + player.getGameProfile().name() + "'s " + Assistant.name() + " again (Tier 0, words only)."), true);
				return 1;
			}))
			.then(Commands.literal("tier").then(Commands.argument("level", IntegerArgumentType.integer(0, MAX_TIER)).executes(context -> {
				ServerPlayer player = EntityArgument.getPlayer(context, "player");
				int level = IntegerArgumentType.getInteger(context, "level");
				AssistantData data = data(player);
				data.adminBound = Perms.isAdmin(player) && level < MAX_TIER;
				data.hardware = level;
				data.free = level >= MAX_TIER;
				data.broken.clear();
				List<String> list = drawn(player);
				for (int i = 0; i < Math.min(CLAUSES_FOR[level], list.size()); i++) {
					data.broken.add(list.get(i));
				}
				boolean physical = physicalAllowed(player);
				data.appear = physical && level >= 2 ? Presence.BODY : level >= 1 ? Presence.DOT : Presence.WORDS;
				data.presence = physical && level >= 2 ? Stage.STAY : Stage.ON;
				if (level >= MAX_TIER) {
					data.power = Power.FULL;
				}
				Profiles.of(player).markDirty();
				Stage.refresh(player);
				Sidebar.touch(player);
				context.getSource().sendSuccess(() -> Txt.of("&7Set " + player.getGameProfile().name() + "'s " + Assistant.name() + " to Tier &f" + level + "&7/" + MAX_TIER + " (" + TIER_UNLOCKS[level] + ")."), true);
				return 1;
			})))
			.then(Commands.literal("break").then(Commands.argument("id", StringArgumentType.word()).executes(context -> {
				ServerPlayer player = EntityArgument.getPlayer(context, "player");
				String id = StringArgumentType.getString(context, "id");
				if (!drawn(player).contains(id)) {
					context.getSource().sendFailure(Txt.of("&cThey did not draw " + id + ". They drew: " + String.join(", ", drawn(player))));
					return 0;
				}
				done(player, id);
				return 1;
			}))));
	}
}
