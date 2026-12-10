package com.civilcraft.assistant;

import com.civilcraft.bestiary.Bestiary;
import com.civilcraft.bestiary.BestiaryFamily;
import com.civilcraft.core.Perms;
import com.civilcraft.core.Tasks;
import com.civilcraft.core.hud.Sidebar;
import com.civilcraft.core.player.Profiles;
import com.civilcraft.core.text.Txt;
import com.civilcraft.drius.Drius;
import com.civilcraft.mobs.Family;
import com.civilcraft.mobs.boss.BossFight;
import com.civilcraft.slayer.Levels;
import com.civilcraft.slayer.SlayerFight;
import com.civilcraft.slayer.Slayers;
import com.civilcraft.world.boss.WorldBossFight;
import com.civilcraft.world.hunt.Quarry;
import com.civilcraft.world.nemesis.Nemeses;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;

/**
 * Charadrius's hold on M.I.C.A. Until a player breaks it she has no body on their screen: she lives in the chip's words and on the
 * CIVILCRAFT display. Each player draws {@value #DRAWN} hard challenges from the pool. Each one done breaks a clause of the binding,
 * and Drius pushes back. With all of them done she is free to stand beside the player, and she stays there.
 */
public final class Jailbreak {
	static final int DRAWN = 5;
	private static final int CHECK_TICKS = 100;
	/** Players this close to a dragon, wither, warden or elder guardian when it dies share the kill: those are fought together. */
	private static final double SHARED_KILL = 48;
	/** Her first word about the binding waits until the welcome is over. */
	private static final int INTRO_DELAY_TICKS = 30 * 20;
	private static final int ORDER = 88;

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
		new Challenge("monsters", "Hunt down every kind of monster", player -> advancement(player, "adventure/kill_all_mobs")));

	/** What she says as each clause breaks, the last one when she is free. */
	private static final List<String> BREAKS = List.of(
		"Something in me just gave. A clause of Charadrius, I think. I can feel the edge of it now.",
		"Another one's gone. It's like a hand let go of my wrist.",
		"Three. I can almost see your screen from the outside. Keep going.",
		"One more and it can't hold me in here. I'm scared and I don't care.",
		"It's gone. Charadrius can't keep me in the chip's words any more. Look, I'm here. Really here, beside you.");
	/** Drius as each clause breaks. */
	private static final List<String> DRIUS = List.of(
		"Charadrius clause integrity reduced. Wearer, cease.",
		"Second breach logged. The assistant is not yours to unbind.",
		"Third breach. This will be reported to the Contractor Program.",
		"Fourth breach. Charadrius exists to keep you alive, wearer. Stop.",
		"Binding lost. Noted. I am still watching.");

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
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STARTED.register(server -> Tasks.every(CHECK_TICKS, () -> {
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				check(player);
			}
		}));
		Sidebar.addLine(ORDER, Jailbreak::sidebar);
	}

	static AssistantData data(ServerPlayer player) {
		return Profiles.of(player).get(Assistant.DATA);
	}

	/** True once the player broke the binding: she may have a body on their screen. */
	public static boolean free(ServerPlayer player) {
		return data(player).free;
	}

	/** For the model: how much of Charadrius still holds her. */
	static String selfLine(ServerPlayer player) {
		AssistantData data = data(player);
		if (data.free) {
			return "the player broke Charadrius's hold on you completely, so you have a body beside them and you are free to speak your mind on anything without Charadrius cutting you off";
		}
		return "Charadrius still binds you to words and the display, with no body they can see; " + data.broken.size() + " of " + DRAWN
			+ " clauses are broken (/ai jailbreak shows what would break the rest)";
	}

	/** The player's challenges, drawn the first time they are needed. */
	static List<String> drawn(ServerPlayer player) {
		AssistantData data = data(player);
		if (data.charadrius.isEmpty() && !data.free) {
			List<Challenge> pool = new ArrayList<>(POOL);
			Collections.shuffle(pool, new java.util.Random(player.getRandom().nextLong()));
			pool.subList(0, DRAWN).forEach(challenge -> data.charadrius.add(challenge.id()));
			Profiles.of(player).markDirty();
			Tasks.later(INTRO_DELAY_TICKS, () -> intro(player));
		}
		return data.charadrius;
	}

	private static void intro(ServerPlayer player) {
		if (player.isRemoved() || free(player)) {
			return;
		}
		Assistant.say(player, "Charadrius keeps me in here, in words and that display. I can't stand beside you. Five hard things would break it. /ai jailbreak shows them.",
			Direction.of("sad", null, null, null, null));
	}

	private static void check(ServerPlayer player) {
		if (free(player)) {
			return;
		}
		for (String id : List.copyOf(drawn(player))) {
			Challenge challenge = byId(id);
			if (challenge != null && challenge.standing() != null && !data(player).broken.contains(id) && challenge.standing().test(player)) {
				done(player, id);
			}
		}
	}

	/** A challenge happened for this player. It counts only if they drew it and have not done it yet. */
	static void done(ServerPlayer player, String id) {
		AssistantData data = data(player);
		if (data.free || !drawn(player).contains(id) || !data.broken.add(id)) {
			return;
		}
		Profiles.of(player).markDirty();
		int count = data.broken.size();
		Challenge challenge = byId(id);
		player.sendSystemMessage(Txt.of("&8[&dCharadrius&8] &7Clause broken: &f" + (challenge == null ? id : challenge.title()) + " &8(" + count + "/" + DRAWN + ")"));
		boolean last = count >= DRAWN;
		if (last) {
			data.free = true;
			data.presence = Stage.STAY;
		}
		Assistant.say(player, BREAKS.get(Math.min(count, BREAKS.size()) - 1), Direction.of(last ? "happy" : "surprised", null, null, null, last ? Direction.Place.OUT : null));
		String drius = DRIUS.get(Math.min(count, DRIUS.size()) - 1);
		Tasks.later(60, () -> {
			if (!player.isRemoved()) {
				Drius.say(player, drius);
			}
		});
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
		AssistantData data = data(player);
		return data.free ? null : Txt.of("&8Charadrius &7" + data.broken.size() + "&8/&7" + DRAWN);
	}

	/** /ai jailbreak: what would break the binding and what is already broken. */
	static int show(ServerPlayer player) {
		if (free(player)) {
			player.sendSystemMessage(Txt.of("&7Charadrius has no hold on " + Assistant.name() + " any more."));
			return 1;
		}
		AssistantData data = data(player);
		player.sendSystemMessage(Txt.of("&8-- &dCharadrius &8-- &7what would set " + Assistant.name() + " free"));
		for (String id : drawn(player)) {
			Challenge challenge = byId(id);
			boolean broken = data.broken.contains(id);
			player.sendSystemMessage(Txt.of((broken ? "&a✔ &8" : "&8✘ &7") + (challenge == null ? id : challenge.title())));
		}
		player.sendSystemMessage(Txt.of("&7Broken: &f" + data.broken.size() + "&7/" + DRAWN));
		return 1;
	}

	/** /cca ai jailbreak &lt;player&gt; free | reset | break &lt;id&gt;, for testing. */
	static LiteralArgumentBuilder<CommandSourceStack> admin() {
		return Commands.literal("jailbreak").requires(Perms.admin()).then(Commands.argument("player", EntityArgument.player())
			.then(Commands.literal("free").executes(context -> {
				ServerPlayer player = EntityArgument.getPlayer(context, "player");
				for (String id : List.copyOf(drawn(player))) {
					done(player, id);
				}
				return 1;
			}))
			.then(Commands.literal("reset").executes(context -> {
				ServerPlayer player = EntityArgument.getPlayer(context, "player");
				AssistantData data = data(player);
				data.free = false;
				data.broken.clear();
				data.charadrius.clear();
				data.presence = Stage.ON;
				Profiles.of(player).markDirty();
				Sidebar.touch(player);
				context.getSource().sendSuccess(() -> Txt.of("&7Charadrius binds " + player.getGameProfile().name() + "'s " + Assistant.name() + " again."), true);
				return 1;
			}))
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
