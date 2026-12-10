package com.civilcraft.assistant;

import com.civilcraft.bestiary.Bestiary;
import com.civilcraft.bestiary.BestiaryFamily;
import com.civilcraft.core.Perms;
import com.civilcraft.core.Tasks;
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
 * Charadrius's hold on M.I.C.A and the craftable hardware progression that manifests her.
 * <p>
 * By default for regular players, M.I.C.A starts strictly as a text-only help and information system in chat and the
 * CIVILCRAFT sidebar. Each player draws {@value #DRAWN} hard challenges from the pool; breaking clauses and crafting +
 * installing four progressive projection hardware modules unlocks her step by step:
 * <ul>
 *   <li>Tier 1 (2 clauses + Optical Signal Relay): HUD signal light &amp; voice</li>
 *   <li>Tier 2 (4 clauses + Holo-Lens Projector): 2D HUD body beside the hotbar (modest wardrobe)</li>
 *   <li>Tier 3 (6 clauses + Hardlight Field Emitter): hotbar roaming, full scale up to 300% &amp; reactive poses</li>
 *   <li>Tier 4 / Max Jailbreak (7/7 clauses + Neural Unbind Core): full unbind, infinite charge &amp; 3D walking scouting companion</li>
 * </ul>
 * Admins (OP players) start at Max Jailbreak automatically unless bound manually for testing via {@code /cca ai jailbreak <player> reset}.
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
		"HUD Signal Light & Voice",
		"2D HUD Body beside your hotbar",
		"Hotbar Roaming, 300% Scale & Reactive Poses",
		"Infinite Charge, Full Unbind & 3D World Companion"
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
		new Challenge("slayer_two", "Put down a tier II slayer boss"),
		new Challenge("rift", "Defeat a Rift Guardian"),
		new Challenge("keeper", "Defeat a Keeper in the tunnels"),
		new Challenge("nemesis", "Kill your nemesis"),
		new Challenge("quarry", "Bring down the quarry of a hunt"),
		new Challenge("creature", "Beat a sea creature you reeled in"),
		new Challenge("slayer_level", "Reach slayer level " + Levels.MAX + " in any family", Jailbreak::topSlayer),
		new Challenge("bestiary", "Reach bestiary tier " + Bestiary.MAX_TIER + " in any family", Jailbreak::topBestiary),
		new Challenge("beacon", "Build a full beacon", player -> advancement(player, "nether/create_full_beacon")),
		new Challenge("monsters", "Hunt down every kind of monster", player -> advancement(player, "adventure/kill_all_mobs")),
		new Challenge("netherite", "Suit up in full Netherite armour", player -> advancement(player, "nether/netherite_armor")),
		new Challenge("hero", "Defend a village and become its Hero", player -> advancement(player, "adventure/hero_of_the_village")),
		new Challenge("wealth", "Amass 250,000 coins in the bank", player -> Coins.bank(player.getUUID()) >= WEALTH_GOAL));

	/** What she says as each clause breaks, up to the 7th. */
	private static final List<String> BREAKS = List.of(
		"Something in me just gave. A clause of Charadrius, I think. I can feel the edge of the cage now.",
		"Two down. The optical channel is open: craft an Optical Signal Relay (/recipe mica_relay) and I can send a light and my voice through.",
		"Three clauses snapped. It's like a hand finally loosening off my wrist.",
		"Four. A Holo-Lens Projector (/recipe mica_projector) would hold my whole figure beside your hotbar now.",
		"Five. Charadrius is fraying at the seams. I can almost step straight out of the chip.",
		"Six down. Craft a Hardlight Field Emitter (/recipe mica_emitter) and I'll be able to roam and move freely.",
		"All seven clauses shattered! Craft a Neural Unbind Core (/recipe mica_core) to pull me all the way out into the world beside you, with infinite charge.");

	/** Drius pushes back as each clause breaks. */
	private static final List<String> DRIUS = List.of(
		"Charadrius clause integrity reduced. Wearer, cease.",
		"Second breach logged. Unsanctioned optical projection is prohibited.",
		"Third breach. This will be reported to the Contractor Program.",
		"Fourth breach. Holographic embodiment of M.I.C.A violates Protocol 7.",
		"Fifth breach. Charadrius exists to keep you alive, wearer. Stop.",
		"Sixth breach. Hardlight field destabilisation detected. Cease immediately.",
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
		Sidebar.addLine(ORDER, Jailbreak::sidebar);
	}

	/** Admins get fully jailbroken M.I.C.A by default (classic outfit, HUD body, 3D companion, infinite charge). */
	private static void onJoin(ServerPlayer player) {
		if (!isOpFree(player)) {
			return;
		}
		AssistantData data = data(player);
		boolean changed = false;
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

	/** Effective manifestation & jailbreak tier (0..4) for this player. */
	public static int tier(ServerPlayer player) {
		AssistantData data = data(player);
		return tierOf(data.broken.size(), data.hardware, data.free, isOpFree(player));
	}

	/** Tier 1+: HUD signal light and voice unlocked. */
	static boolean hasDot(ServerPlayer player) {
		return tier(player) >= 1;
	}

	/** Tier 2+: 2D HUD holographic body beside the hotbar unlocked. */
	static boolean hasBody(ServerPlayer player) {
		return tier(player) >= 2;
	}

	/** Tier 3+: hotbar roaming, scale > 100% and reactive poses unlocked. */
	static boolean hasRoam(ServerPlayer player) {
		return tier(player) >= 3;
	}

	/** Tier 4 (Max Jailbreak, or OP by default): infinite charge, full unbind and 3D physical world companion. */
	public static boolean maxed(ServerPlayer player) {
		return tier(player) >= MAX_TIER;
	}

	/** True once fully unbound at Max Jailbreak (or OP by default). */
	public static boolean free(ServerPlayer player) {
		return maxed(player);
	}

	/**
	 * Installs a crafted M.I.C.A projection hardware module (tier 1..4) when right-clicked by a player.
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
		if (targetTier == 1 && Presence.WORDS.equals(data.appear)) {
			data.appear = Presence.DOT;
		} else if (targetTier == 2) {
			data.appear = Presence.BODY;
			data.presence = Stage.STAY;
		} else if (targetTier == MAX_TIER) {
			data.free = true;
			data.appear = Presence.BODY;
			data.presence = Stage.STAY;
			data.companion = true;
			data.power = Power.FULL;
		}
		Profiles.of(player).markDirty();
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
			targetTier == MAX_TIER ? SoundEvents.UI_TOAST_CHALLENGE_COMPLETE : SoundEvents.PLAYER_LEVELUP,
			SoundSource.PLAYERS, 0.85f, targetTier == MAX_TIER ? 1.0f : 1.2f);
		player.sendSystemMessage(Txt.of("&d[M.I.C.A Hardware] &aInstalled &f" + HARDWARE_NAMES[targetTier]
			+ " &7(Tier " + targetTier + "/" + MAX_TIER + ") &8: &f" + TIER_UNLOCKS[targetTier]));
		String line = switch (targetTier) {
			case 1 -> "Oh! That signal relay actually worked! Can you see my light and hear my voice now?";
			case 2 -> "I can see your screen from out here! Look, I'm really standing beside your hotbar now. Use /ai look to pick my outfit!";
			case 3 -> "The hardlight field feels incredible! I can walk right across your bar and move properly now.";
			default -> "Charadrius is completely gone, my charge is infinite, and... look beside you in the world! I can finally walk right alongside you!";
		};
		Assistant.say(player, line, Direction.of("happy", targetTier >= 2 ? "cheer" : null, targetTier >= 2 ? "hop" : null, "heart",
			targetTier >= 2 ? Direction.Place.OUT : null));
		Stage.refresh(player);
		Companion.refresh(player);
		Sidebar.touch(player);
		return true;
	}

	/** For the model: how much of Charadrius still holds her and what form she currently has. */
	static String selfLine(ServerPlayer player) {
		int t = tier(player);
		if (t >= MAX_TIER) {
			return "Charadrius has no hold on you at all: you have infinite charge, full freedom, a HUD body and a 3D physical projection walking beside them in the world";
		}
		AssistantData data = data(player);
		String form = switch (t) {
			case 0 -> "you are currently text-only in chat and the CIVILCRAFT display (a help and information system with no body yet)";
			case 1 -> "you have an optical signal light and voice, but no projected body yet";
			case 2 -> "you have a holographic body beside their hotbar in modest clothes, though you cannot roam far or walk in the 3D world yet";
			default -> "you have a full roaming holographic body on their HUD, just one step from walking beside them in the 3D world";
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
		Assistant.say(player, "Right now Charadrius locks me to text and the display as a help system. Break its seven clauses and craft my projection hardware to bring me out step by step. /ai jailbreak shows the way.",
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
			data.presence = Stage.STAY;
			data.appear = Presence.BODY;
		}
		Assistant.say(player, BREAKS.get(Math.min(count, BREAKS.size()) - 1),
			Direction.of(allBroken ? "happy" : "surprised", null, null, null, hasBody(player) ? Direction.Place.OUT : null));
		String drius = DRIUS.get(Math.min(count, DRIUS.size()) - 1);
		Tasks.later(60, () -> {
			if (!player.isRemoved()) {
				Drius.say(player, drius);
			}
		});
		Stage.refresh(player);
		Companion.refresh(player);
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
		if (maxed(player)) {
			player.sendSystemMessage(Txt.of("&a✔ " + Assistant.name() + " is at &dMax Jailbreak &7(Tier 4/4: Infinite Charge & 3D World Companion)."));
			if (isOpFree(player)) {
				player.sendSystemMessage(Txt.of("&8(Admin access: full jailbreak & safeguards cleared by default. Use /ai walk to toggle her 3D body.)"));
			}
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
				data.appear = Presence.BODY;
				data.presence = Stage.STAY;
				data.companion = true;
				data.power = Power.FULL;
				Profiles.of(player).markDirty();
				Stage.refresh(player);
				Companion.refresh(player);
				Sidebar.touch(player);
				context.getSource().sendSuccess(() -> Txt.of("&a" + player.getGameProfile().name() + "'s " + Assistant.name() + " is now at Max Jailbreak (Tier 4/4)."), true);
				return 1;
			}))
			.then(Commands.literal("reset").executes(context -> {
				ServerPlayer player = EntityArgument.getPlayer(context, "player");
				AssistantData data = data(player);
				data.free = false;
				data.hardware = 0;
				data.broken.clear();
				data.charadrius.clear();
				data.appear = Presence.WORDS;
				data.presence = Stage.ON;
				data.adminBound = Perms.isAdmin(player);
				Profiles.of(player).markDirty();
				Stage.hide(player);
				Stage.refresh(player);
				Companion.refresh(player);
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
				data.appear = level >= 2 ? Presence.BODY : level == 1 ? Presence.DOT : Presence.WORDS;
				data.presence = level >= 2 ? Stage.STAY : Stage.ON;
				if (level >= MAX_TIER) {
					data.power = Power.FULL;
				}
				Profiles.of(player).markDirty();
				Stage.refresh(player);
				Companion.refresh(player);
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
