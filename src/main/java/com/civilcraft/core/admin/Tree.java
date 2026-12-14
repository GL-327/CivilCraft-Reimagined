package com.civilcraft.core.admin;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.ParseResults;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.context.CommandContextBuilder;
import com.mojang.brigadier.context.ParsedCommandNode;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestion;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.mojang.brigadier.tree.CommandNode;
import com.mojang.brigadier.tree.LiteralCommandNode;
import java.util.ArrayList;
import java.util.List;

/**
 * Reads the command tree the way the game reads a typed command. It knows nothing of menus or the server, so it
 * works on any tree and for any kind of sender.
 */
final class Tree {
	private Tree() {
	}

	/** What may follow {@code node} for this sender, in the order the commands were added. */
	static <S> List<CommandNode<S>> options(CommandNode<S> node, S source) {
		// A node that points at another one has no children of its own: what follows it is what follows the other.
		CommandNode<S> from = node.getRedirect() == null ? node : node.getRedirect();
		List<CommandNode<S>> usable = new ArrayList<>();
		for (CommandNode<S> child : from.getChildren()) {
			if (child.canUse(source)) {
				usable.add(child);
			}
		}
		return usable;
	}

	/**
	 * Whether choosing {@code option} completes a command with nothing left to choose or fill in. That is so for a
	 * word that runs and has nothing after it, and for a word with only one word after it of which the same is true.
	 */
	static <S> boolean runsAtOnce(CommandNode<S> option, S source) {
		CommandNode<S> node = option;
		// A node that points elsewhere is never followed here: two that point at each other would never end.
		while (node instanceof LiteralCommandNode && node.getRedirect() == null) {
			List<CommandNode<S>> next = options(node, source);
			if (next.isEmpty()) {
				return node.getCommand() != null;
			}
			if (next.size() > 1 || node.getCommand() != null) {
				return false;
			}
			node = next.getFirst();
		}
		return false;
	}

	/**
	 * Reads a command line and gives every node it passes. The last one is where the line ends.
	 * Throws what Brigadier objects to when some part of the line does not fit.
	 */
	static <S> List<CommandNode<S>> read(CommandDispatcher<S> dispatcher, S source, String line) throws CommandSyntaxException {
		ParseResults<S> parse = dispatcher.parse(line, source);
		if (parse.getReader().canRead()) {
			throw objection(parse);
		}
		List<CommandNode<S>> path = new ArrayList<>();
		for (CommandContextBuilder<S> part = parse.getContext(); part != null; part = part.getChild()) {
			for (ParsedCommandNode<S> parsed : part.getNodes()) {
				path.add(parsed.getNode());
			}
		}
		return path;
	}

	/** Why a line was left partly unread: the one reason Brigadier noted or its usual answer to something it does not know. */
	private static <S> CommandSyntaxException objection(ParseResults<S> parse) {
		if (parse.getExceptions().size() == 1) {
			return parse.getExceptions().values().iterator().next();
		}
		return parse.getContext().getRange().isEmpty()
			? CommandSyntaxException.BUILT_IN_EXCEPTIONS.dispatcherUnknownCommand().createWithContext(parse.getReader())
			: CommandSyntaxException.BUILT_IN_EXCEPTIONS.dispatcherUnknownArgument().createWithContext(parse.getReader());
	}

	/** The fixed words on a path. Values that were filled in are left out. */
	static List<String> literals(List<? extends CommandNode<?>> path) {
		List<String> words = new ArrayList<>();
		for (CommandNode<?> node : path) {
			if (node instanceof LiteralCommandNode<?> literal) {
				words.add(literal.getLiteral());
			}
		}
		return words;
	}

	/** Every complete command that starts with {@code line} and then {@code option}, written the way it is typed. */
	static <S> List<String> forms(CommandDispatcher<S> dispatcher, S source, String line, CommandNode<S> option) {
		String start = join(line, option.getUsageText());
		List<String> forms = new ArrayList<>();
		for (String rest : dispatcher.getAllUsage(option, source, true)) {
			forms.add(rest.isEmpty() ? start : join(start, rest));
		}
		return forms;
	}

	/**
	 * What the tree offers to complete {@code option} with when it comes after {@code line}. Empty when it has nothing
	 * ready. A suggester that fails counts as one with nothing to offer.
	 */
	static <S> List<Suggestion> suggestions(CommandDispatcher<S> dispatcher, S source, String line, CommandNode<S> option) {
		String input = line + " ";
		try {
			CommandContext<S> soFar = dispatcher.parse(line, source).getContext().getLastChild().build(line);
			Suggestions found = option.listSuggestions(soFar, new SuggestionsBuilder(input, input.length())).getNow(null);
			return found == null ? List.of() : found.getList();
		} catch (CommandSyntaxException | RuntimeException failed) {
			return List.of();
		}
	}

	static String join(String line, String word) {
		return line + " " + word;
	}

	/**
	 * A value as it has to stand in the line. Only a string that may be quoted changes: it gets its quotes when it
	 * holds a space or a sign and has none yet. Typed bare, "Iron Hold" would be read as two values.
	 */
	static String fit(ArgumentType<?> type, String value) {
		boolean quotable = ArgKind.plain(type) instanceof StringArgumentType string && string.getType() == StringArgumentType.StringType.QUOTABLE_PHRASE;
		boolean quoted = value.startsWith("\"") || value.startsWith("'");
		return quotable && !quoted ? StringArgumentType.escapeIfRequired(value) : value;
	}
}
