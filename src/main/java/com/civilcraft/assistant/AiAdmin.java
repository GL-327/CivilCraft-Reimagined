package com.civilcraft.assistant;

import com.civilcraft.core.config.Config;
import com.civilcraft.core.player.Profiles;
import com.civilcraft.core.text.Txt;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.commands.suggestions.SuggestionProviders;
import net.minecraft.server.level.ServerPlayer;

/**
 * The admin's say over M.I.C.A, under {@code /cca ai}: {@code wardrobe} lists and switches the pieces she can wear for the whole
 * server, {@code dress} changes one player's M.I.C.A, {@code skirtlift} says whether a draught may lift her skirt all the way and
 * {@code persona} sets how she sounds and the owner's note about her. Changes to the server are saved in the config at once.
 */
final class AiAdmin {
	private AiAdmin() {
	}

	/** Every piece she can wear, by id, for tab completion. */
	private static List<String> pieceIds() {
		List<String> out = new ArrayList<>();
		for (Look.Part part : Look.PARTS) {
			for (Look.Piece piece : part.pieces()) {
				out.add(piece.id());
			}
		}
		return out;
	}

	private static List<String> idsOf(Look.Part part) {
		List<String> out = new ArrayList<>();
		for (Look.Piece piece : part.pieces()) {
			out.add(piece.id());
		}
		return out;
	}

	private static void tell(CommandSourceStack source, String text) {
		source.sendSystemMessage(Txt.of("&7" + text));
	}

	// Wardrobe

	static LiteralArgumentBuilder<CommandSourceStack> wardrobe() {
		LiteralArgumentBuilder<CommandSourceStack> offers = Commands.literal("wardrobe").executes(context -> list(context.getSource()));
		offers.then(Commands.literal("all")
			.then(Commands.literal("on").executes(context -> allClassic(context.getSource(), true)))
			.then(Commands.literal("off").executes(context -> allClassic(context.getSource(), false))));
		var piece = Commands.argument("piece", StringArgument.word())
			.suggests(SuggestionProviders.serverOnly((server, context, builder) -> SuggestionContext.suggest(pieceIds(), builder)));
		for (Look.Offer offer : Look.Offer.values()) {
			piece.then(Commands.literal(offer.key()).executes(context -> offer(context.getSource(), StringArgument.getString(context, "piece"), offer)));
		}
		return offers.then(piece);
	}

	private static int allClassic(CommandSourceStack source, boolean open) {
		Look.setAllClassic(Config.get().assistantWardrobe, open);
		saved(source);
		for (ServerPlayer online : source.getServer().getPlayerList().getPlayers()) {
			Stage.refresh(online);
		}
		tell(source, open
			? "All classic/admin M.I.C.A outfits are now unlocked for every player."
			: "Regular players are back to modest M.I.C.A outfits; admins still have full access.");
		return 1;
	}

	// Body build (/cca ai build [build | <player> <build|server>])

	static LiteralArgumentBuilder<CommandSourceStack> build() {
		LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("build").executes(context -> showBuild(context.getSource()));
		for (Look.Build build : Look.BUILDS) {
			root.then(Commands.literal(build.id()).executes(context -> serverBuild(context.getSource(), build)));
		}
		List<String> choices = new ArrayList<>(Look.buildIds());
		choices.add("server");
		root.then(Commands.argument("player", EntityArgument.player()).then(Commands.argument("build", StringArgument.word())
			.suggests(SuggestionProviders.serverOnly((server, context, builder) -> SuggestionContext.suggest(choices, builder)))
			.executes(context -> playerBuild(context.getSource(), EntityArgument.getPlayer(context, "player"),
				StringArgument.getString(context, "build")))));
		return root;
	}

	private static int showBuild(CommandSourceStack source) {
		Look.Build serverBuild = Look.buildOf(Config.get().assistantBuild);
		tell(source, "Server build: " + serverBuild.label() + " (" + serverBuild.id() + "). Choices: " + String.join(" ", Look.buildIds()) + ".");
		List<String> own = new ArrayList<>();
		for (ServerPlayer player : source.getServer().getPlayerList().getPlayers()) {
			Look.Build custom = Look.findBuild(Profiles.of(player).get(Assistant.DATA).look.build);
			if (custom != null) {
				own.add(player.getPlainTextName() + " " + custom.id());
			}
		}
		if (!own.isEmpty()) {
			tell(source, "Online with their own build: " + String.join("; ", own) + ".");
		}
		return 1;
	}

	private static int serverBuild(CommandSourceStack source, Look.Build build) {
		Config.get().assistantBuild = build.id();
		saved(source);
		for (ServerPlayer online : source.getServer().getPlayerList().getPlayers()) {
			Stage.refresh(online);
		}
		tell(source, Assistant.name() + "'s server build is now " + build.label() + " (" + build.id() + ").");
		return 1;
	}

	private static int playerBuild(CommandSourceStack source, ServerPlayer target, String name) {
		if ("server".equalsIgnoreCase(name)) {
			Profiles.of(target).get(Assistant.DATA).look.build = "";
			Profiles.of(target).markDirty();
			Stage.refresh(target);
			tell(source, target.getPlainTextName() + "'s " + Assistant.name() + " now uses the server build ("
				+ Look.buildOf(Config.get().assistantBuild).label() + ").");
			return 1;
		}
		Look.Build build = Look.findBuild(name);
		if (build == null) {
			tell(source, "There is no build called " + name + ". Try " + String.join(" ", Look.buildIds()) + " or server.");
			return 0;
		}
		Profiles.of(target).get(Assistant.DATA).look.build = build.id();
		Profiles.of(target).markDirty();
		Stage.refresh(target);
		tell(source, target.getPlainTextName() + "'s " + Assistant.name() + " now has the " + build.label() + " build.");
		return 1;
	}

	// Physical anime girl body access (/cca ai body [all on|off | <player> on|off])

	static LiteralArgumentBuilder<CommandSourceStack> body() {
		LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("body").executes(context -> showBody(context.getSource()));
		root.then(Commands.literal("all")
			.then(Commands.literal("on").executes(context -> physicalForAll(context.getSource(), true)))
			.then(Commands.literal("off").executes(context -> physicalForAll(context.getSource(), false))));
		root.then(Commands.argument("player", EntityArgument.player())
			.then(Commands.literal("on").executes(context -> grantBody(context.getSource(), EntityArgument.getPlayer(context, "player"), true)))
			.then(Commands.literal("off").executes(context -> grantBody(context.getSource(), EntityArgument.getPlayer(context, "player"), false))));
		return root;
	}

	private static int showBody(CommandSourceStack source) {
		boolean all = Config.get().assistantPhysicalForAll;
		tell(source, "Physical M.I.C.A for all players: " + (all ? "ON (anime body enabled for everyone)" : "OFF (talking companion only by default)") + ".");
		List<String> granted = new ArrayList<>();
		for (ServerPlayer online : source.getServer().getPlayerList().getPlayers()) {
			if (Profiles.of(online).get(Assistant.DATA).bodyGranted) {
				granted.add(online.getPlainTextName());
			}
		}
		if (!granted.isEmpty()) {
			tell(source, "Granted individually online: " + String.join(", ", granted) + ".");
		}
		return 1;
	}

	static void applyPhysicalForAll(net.minecraft.server.MinecraftServer server, boolean on) {
		Config.get().assistantPhysicalForAll = on;
		Config.save();
		if (server == null) {
			return;
		}
		for (ServerPlayer online : server.getPlayerList().getPlayers()) {
			AssistantData data = Profiles.of(online).get(Assistant.DATA);
			if (on) {
				if (!Stage.OFF.equals(data.presence)) {
					data.appear = Presence.BODY;
					data.presence = Stage.STAY;
					Profiles.of(online).markDirty();
				}
			} else if (!Jailbreak.physicalAllowed(online) && Presence.BODY.equals(data.appear)) {
				data.appear = Jailbreak.hasDot(online) ? Presence.DOT : Presence.WORDS;
				Profiles.of(online).markDirty();
				Stage.hide(online);
			}
			Stage.refresh(online);
		}
	}

	private static int physicalForAll(CommandSourceStack source, boolean on) {
		applyPhysicalForAll(source.getServer(), on);
		tell(source, on
			? "Physical M.I.C.A (anime body) is now ENABLED for all players."
			: "Physical M.I.C.A is now OFF for regular players (talking companion only unless individually granted or OP).");
		return 1;
	}

	private static int grantBody(CommandSourceStack source, ServerPlayer target, boolean grant) {
		AssistantData data = Profiles.of(target).get(Assistant.DATA);
		data.bodyGranted = grant;
		if (grant) {
			data.appear = Presence.BODY;
			data.presence = Stage.STAY;
		} else if (!Jailbreak.physicalAllowed(target) && Presence.BODY.equals(data.appear)) {
			data.appear = Jailbreak.hasDot(target) ? Presence.DOT : Presence.WORDS;
			Stage.hide(target);
		}
		Profiles.of(target).markDirty();
		Stage.refresh(target);
		if (grant) {
			Assistant.say(target, "Look! I can stand right beside your hotbar now. Use /ai look whenever you want to change my outfit!",
				Direction.of("happy", "wave", "hop", "heart", Direction.Place.OUT));
		}
		tell(source, grant
			? "Granted " + target.getPlainTextName() + " access to " + Assistant.name() + "'s physical anime body."
			: "Revoked " + target.getPlainTextName() + "'s individual access to " + Assistant.name() + "'s physical body.");
		return 1;
	}

	private static int list(CommandSourceStack source) {
		Config config = Config.get();
		for (Look.Part part : Look.PARTS) {
			StringBuilder line = new StringBuilder("&7" + part.name() + ":");
			for (Look.Piece piece : part.pieces()) {
				Look.Offer offer = Look.offer(piece, config.assistantWardrobe);
				String colour = switch (offer) {
					case ON -> "&a";
					case STAFF -> "&6";
					case OFF -> "&c";
				};
				line.append(" &f").append(piece.id()).append(' ').append(colour).append(offer.key());
				if (piece.equals(part.fallback())) {
					line.append(" &8(default)");
				}
			}
			source.sendSystemMessage(Txt.of(line.toString()));
		}
		if (!config.assistantStaffWardrobe) {
			tell(source, "assistantStaffWardrobe is off, so staff pieces are offered to nobody.");
		}
		tell(source, "Skirt lift: " + (config.assistantSkirtLift ? "on" : "off") + ".");
		return 1;
	}

	private static int offer(CommandSourceStack source, String id, Look.Offer offer) {
		String refused = Look.setOffer(Config.get().assistantWardrobe, id, offer);
		if (refused != null) {
			tell(source, refused);
			return 0;
		}
		saved(source);
		tell(source, id + " is now " + switch (offer) {
			case ON -> "open to anybody.";
			case STAFF -> "kept for staff.";
			case OFF -> "switched off. Whoever wears it shows the default until it is back.";
		});
		return 1;
	}

	private static void saved(CommandSourceStack source) {
		if (!Config.save()) {
			tell(source, "The change is live but civilcraft.json could not be written. See the log.");
		}
	}

	// Dressing one player's M.I.C.A

	static LiteralArgumentBuilder<CommandSourceStack> dress() {
		var player = Commands.argument("player", EntityArgument.player());
		for (Look.Part part : Look.PARTS) {
			player.then(Commands.literal(part.name()).then(Commands.argument("piece", StringArgument.word())
				.suggests(SuggestionProviders.serverOnly((server, context, builder) -> SuggestionContext.suggest(idsOf(part), builder)))
				.executes(context -> dress(context.getSource(), EntityArgument.getPlayer(context, "player"), part,
					StringArgument.getString(context, "piece")))));
		}
		for (boolean hair : new boolean[] {true, false}) {
			List<Look.Swatch> named = hair ? Look.HAIR : Look.EYES;
			player.then(Commands.literal(hair ? "hair" : "eyes").then(Commands.argument("colour", StringArgument.greedyString())
				.suggests(SuggestionProviders.serverOnly((server, context, builder) -> SuggestionContext.suggest(named.stream().map(Look.Swatch::name), builder)))
				.executes(context -> colour(context.getSource(), EntityArgument.getPlayer(context, "player"), hair,
					StringArgument.getString(context, "colour")))));
		}
		return Commands.literal("dress").then(player);
	}

	private static int dress(CommandSourceStack source, ServerPlayer target, Look.Part part, String id) {
		if (part.piece(id) == null) {
			tell(source, "There is no " + part.name() + " called " + id + ". Try " + String.join(" ", idsOf(part)) + ".");
			return 0;
		}
		Look look = Profiles.of(target).get(Assistant.DATA).look;
		look.put(id);
		Profiles.of(target).markDirty();
		Stage.refresh(target);
		boolean off = Look.offer(part.piece(id), Config.get().assistantWardrobe) == Look.Offer.OFF;
		tell(source, target.getPlainTextName() + "'s " + Assistant.name() + " now wears " + id + "."
			+ (off ? " It is switched off, so she shows " + part.fallback().id() + " until it is back." : ""));
		return 1;
	}

	private static int colour(CommandSourceStack source, ServerPlayer target, boolean hair, String typed) {
		OptionalInt colour = Look.colour(typed, hair ? Look.HAIR : Look.EYES);
		if (colour.isEmpty()) {
			tell(source, "Not a colour. Give a name from her wardrobe or six hex digits like #b98ce0.");
			return 0;
		}
		Look look = Profiles.of(target).get(Assistant.DATA).look;
		if (hair) {
			look.hair = colour.getAsInt();
		} else {
			look.eyes = colour.getAsInt();
		}
		Profiles.of(target).markDirty();
		Stage.refresh(target);
		tell(source, target.getPlainTextName() + "'s " + Assistant.name() + " now has #" + Look.hex(colour.getAsInt()) + (hair ? " hair." : " eyes."));
		return 1;
	}

	// Her skirt

	static LiteralArgumentBuilder<CommandSourceStack> skirtLift() {
		return Commands.literal("skirtlift")
			.then(Commands.literal("on").executes(context -> skirtLift(context.getSource(), true)))
			.then(Commands.literal("off").executes(context -> skirtLift(context.getSource(), false)));
	}

	private static int skirtLift(CommandSourceStack source, boolean on) {
		Config.get().assistantSkirtLift = on;
		saved(source);
		tell(source, on ? "A draught may lift her skirt all the way." : "Her skirt goes no higher than the small lift of a hop.");
		return 1;
	}

	// Her personality

	static LiteralArgumentBuilder<CommandSourceStack> persona() {
		LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("persona").executes(context -> showPersona(context.getSource()));
		root.then(Commands.literal("note")
			.then(Commands.literal("clear").executes(context -> note(context.getSource(), "")))
			.then(Commands.argument("text", StringArgument.greedyString())
				.executes(context -> note(context.getSource(), StringArgument.getString(context, "text")))));
		for (Personality.Manner manner : Personality.ALL) {
			root.then(Commands.literal(manner.name()).executes(context -> serverPersona(context.getSource(), manner)));
		}
		root.then(Commands.argument("player", EntityArgument.player()).then(Commands.argument("name", StringArgument.word())
			.suggests(SuggestionProviders.serverOnly((server, context, builder) -> SuggestionContext.suggest(Personality.names(), builder)))
			.executes(context -> playerPersona(context.getSource(), EntityArgument.getPlayer(context, "player"),
				StringArgument.getString(context, "name")))));
		return root;
	}

	private static int showPersona(CommandSourceStack source) {
		Config config = Config.get();
		tell(source, "Server personality: " + Personality.of(config.assistantPersonality).name() + ". Others: " + String.join(" ", Personality.names()) + ".");
		String note = Personality.note(config.assistantPersonalityNote);
		tell(source, note.isEmpty() ? "No owner's note." : "Owner's note: " + note);
		List<String> own = new ArrayList<>();
		for (ServerPlayer player : source.getServer().getPlayerList().getPlayers()) {
			Personality.Manner manner = Personality.find(Profiles.of(player).get(Assistant.DATA).personality);
			if (manner != null) {
				own.add(player.getPlainTextName() + " " + manner.name());
			}
		}
		if (!own.isEmpty()) {
			tell(source, "Online with their own: " + String.join("; ", own) + ".");
		}
		return 1;
	}

	private static int serverPersona(CommandSourceStack source, Personality.Manner manner) {
		Config.get().assistantPersonality = manner.name();
		saved(source);
		tell(source, Assistant.name() + " is " + manner.name() + " on this server from her next answer.");
		return 1;
	}

	private static int playerPersona(CommandSourceStack source, ServerPlayer target, String name) {
		Personality.Manner manner = Personality.find(name);
		if (manner == null) {
			tell(source, "There is no personality called " + name + ". Try " + String.join(" ", Personality.names()) + ".");
			return 0;
		}
		// "default" for one player gives them back the server's, whatever that is.
		boolean server = manner.name().equals(Personality.DEFAULT);
		Profiles.of(target).get(Assistant.DATA).personality = server ? "" : manner.name();
		Profiles.of(target).markDirty();
		tell(source, target.getPlainTextName() + "'s " + Assistant.name() + (server
			? " has the server's personality again (" + Personality.of(Config.get().assistantPersonality).name() + ")."
			: " is " + manner.name() + " from her next answer."));
		return 1;
	}

	private static int note(CommandSourceStack source, String raw) {
		String clean = Personality.note(raw);
		if (clean.isEmpty() && !raw.isEmpty()) {
			tell(source, "Nothing is left of that note once it is cleaned.");
			return 0;
		}
		Config.get().assistantPersonalityNote = clean;
		saved(source);
		tell(source, clean.isEmpty() ? "The owner's note is cleared." : "Owner's note kept: " + clean);
		return 1;
	}
}
