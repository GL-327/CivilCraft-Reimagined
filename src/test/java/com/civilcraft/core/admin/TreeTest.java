package com.civilcraft.core.admin;

import static com.mojang.brigadier.arguments.BoolArgumentType.bool;
import static com.mojang.brigadier.arguments.IntegerArgumentType.integer;
import static com.mojang.brigadier.arguments.StringArgumentType.greedyString;
import static com.mojang.brigadier.arguments.StringArgumentType.string;
import static com.mojang.brigadier.arguments.StringArgumentType.word;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestion;
import com.mojang.brigadier.tree.CommandNode;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** The tree here has the shapes the real one has under /cca. The sender is just a name: "admin" may use everything. */
class TreeTest {
	private static final String ADMIN = "admin";
	private static final String GUEST = "guest";

	private CommandDispatcher<String> dispatcher;

	private static LiteralArgumentBuilder<String> literal(String word) {
		return LiteralArgumentBuilder.literal(word);
	}

	private static <T> RequiredArgumentBuilder<String, T> argument(String name, ArgumentType<T> type) {
		return RequiredArgumentBuilder.argument(name, type);
	}

	private static LiteralArgumentBuilder<String> admin(String word) {
		return literal(word).requires(ADMIN::equals);
	}

	@BeforeEach
	void build() {
		dispatcher = new CommandDispatcher<>();
		// Each feature registers the root again with its own group. The hub adds the bare command last.
		dispatcher.register(literal("cca").then(admin("coins")
			.then(literal("give").then(argument("player", word()).then(argument("amount", integer(1, 100)).executes(c -> 1))))
			.then(literal("take").then(argument("player", word()).then(argument("amount", integer(1, 100)).executes(c -> 1))))));
		dispatcher.register(literal("cca").then(admin("ledger")
			.then(argument("player", word()).executes(c -> 1).then(argument("page", integer(1)).executes(c -> 1)))));
		dispatcher.register(literal("cca").then(admin("settlement")
			.then(literal("list").executes(c -> 1))
			.then(literal("settier").then(argument("name", string())
				.suggests((context, builder) -> builder.suggest("Ashford").suggest("\"Iron Hold\"").buildFuture())
				.then(argument("tier", integer(1, 5)).executes(c -> 1))))));
		dispatcher.register(literal("cca").then(admin("skills")
			.then(argument("player", word()).then(argument("skill", word())
				.suggests((context, builder) -> builder.suggest("for-" + StringArgumentType.getString(context, "player")).buildFuture())
				.executes(c -> 1)))));
		dispatcher.register(literal("cca").then(admin("notes")
			.then(literal("forget").then(literal("all").executes(c -> 1)).then(argument("number", integer(1)).executes(c -> 1)))
			.then(literal("say").then(argument("text", greedyString()).executes(c -> 1)))
			.then(literal("quiet").then(argument("on", bool()).executes(c -> 1)))));
		dispatcher.register(literal("cca").then(admin("politics")
			.then(literal("jail").then(literal("set").executes(c -> 1)))));
		dispatcher.register(literal("cca").then(literal("help").executes(c -> 1)));
		dispatcher.register(literal("cca").then(admin("town").redirect(node("cca", "settlement"))));
		dispatcher.register(literal("cca").executes(c -> 1));
	}

	private CommandNode<String> node(String... path) {
		CommandNode<String> found = dispatcher.findNode(List.of(path));
		assertNotNull(found, "No node at " + String.join(" ", path));
		return found;
	}

	private static List<String> names(List<CommandNode<String>> nodes) {
		return nodes.stream().map(CommandNode::getName).toList();
	}

	@Test
	void theBareCommandRunsBesideTheGroupsOfEveryFeature() {
		assertNotNull(node("cca").getCommand());
		assertEquals(List.of("coins", "ledger", "settlement", "skills", "notes", "politics", "help", "town"), names(Tree.options(node("cca"), ADMIN)));
	}

	@Test
	void optionsLeaveOutWhatTheSenderMayNotUse() {
		assertEquals(List.of("help"), names(Tree.options(node("cca"), GUEST)));
		assertEquals(List.of("give", "take"), names(Tree.options(node("cca", "coins"), ADMIN)));
	}

	@Test
	void optionsOfANodeThatPointsElsewhereAreThoseOfItsTarget() {
		assertEquals(List.of("list", "settier"), names(Tree.options(node("cca", "town"), ADMIN)));
	}

	@Test
	void aLeafHasNoOptions() {
		assertTrue(Tree.options(node("cca", "settlement", "list"), ADMIN).isEmpty());
	}

	@Test
	void aWordThatLeadsStraightToACommandRunsAtOnce() {
		assertTrue(Tree.runsAtOnce(node("cca", "settlement", "list"), ADMIN));
		assertTrue(Tree.runsAtOnce(node("cca", "politics", "jail"), ADMIN));
		assertTrue(Tree.runsAtOnce(node("cca", "help"), ADMIN));
	}

	@Test
	void aWordWithSomethingToFillInOrChooseDoesNotRunAtOnce() {
		assertFalse(Tree.runsAtOnce(node("cca", "coins", "give"), ADMIN));
		assertFalse(Tree.runsAtOnce(node("cca", "notes", "forget"), ADMIN));
		assertFalse(Tree.runsAtOnce(node("cca", "ledger", "player"), ADMIN));
		assertFalse(Tree.runsAtOnce(node("cca", "town"), ADMIN));
	}

	@Test
	void readFollowsALineToWhereItEnds() throws CommandSyntaxException {
		List<CommandNode<String>> path = Tree.read(dispatcher, ADMIN, "cca coins give GL327 50");
		assertEquals(List.of("cca", "coins", "give", "player", "amount"), names(path));
		assertNotNull(path.getLast().getCommand());
		assertEquals(node("cca", "coins", "give", "player"), Tree.read(dispatcher, ADMIN, "cca coins give GL327").getLast());
	}

	@Test
	void readCrossesANodeThatPointsElsewhere() throws CommandSyntaxException {
		assertEquals(List.of("cca", "town", "list"), names(Tree.read(dispatcher, ADMIN, "cca town list")));
	}

	@Test
	void readTurnsDownWhatBrigadierWould() {
		assertThrows(CommandSyntaxException.class, () -> Tree.read(dispatcher, ADMIN, "cca coins give GL327 500"));
		assertThrows(CommandSyntaxException.class, () -> Tree.read(dispatcher, ADMIN, "cca coins give GL327 many"));
		assertThrows(CommandSyntaxException.class, () -> Tree.read(dispatcher, ADMIN, "cca coins lend GL327"));
		assertThrows(CommandSyntaxException.class, () -> Tree.read(dispatcher, ADMIN, "cca coins give GL327 50 more"));
		assertThrows(CommandSyntaxException.class, () -> Tree.read(dispatcher, ADMIN, "cca coins give "));
		assertThrows(CommandSyntaxException.class, () -> Tree.read(dispatcher, ADMIN, "nonsense"));
	}

	@Test
	void readTurnsDownWhatTheSenderMayNotUse() {
		assertThrows(CommandSyntaxException.class, () -> Tree.read(dispatcher, GUEST, "cca coins give GL327 50"));
	}

	@Test
	void aWordOfTheCommandWinsOverAValue() throws CommandSyntaxException {
		assertEquals(node("cca", "notes", "forget", "all"), Tree.read(dispatcher, ADMIN, "cca notes forget all").getLast());
		assertEquals(node("cca", "notes", "forget", "number"), Tree.read(dispatcher, ADMIN, "cca notes forget 3").getLast());
	}

	@Test
	void literalsLeaveTheValuesOut() throws CommandSyntaxException {
		assertEquals(List.of("cca", "coins", "give"), Tree.literals(Tree.read(dispatcher, ADMIN, "cca coins give reset 50")));
		assertEquals(List.of("cca", "settlement", "settier"), Tree.literals(Tree.read(dispatcher, ADMIN, "cca settlement settier \"Iron Hold\" 3")));
	}

	@Test
	void formsListEveryCompleteCommandAnOptionLeadsTo() {
		assertEquals(List.of("cca ledger <player>", "cca ledger <player> <page>"),
			Tree.forms(dispatcher, ADMIN, "cca ledger", node("cca", "ledger", "player")));
		assertEquals(List.of("cca settlement list"), Tree.forms(dispatcher, ADMIN, "cca settlement", node("cca", "settlement", "list")));
		assertEquals(List.of("cca politics jail set"), Tree.forms(dispatcher, ADMIN, "cca politics", node("cca", "politics", "jail")));
		assertEquals(List.of("cca notes forget all", "cca notes forget <number>"),
			Tree.forms(dispatcher, ADMIN, "cca notes", node("cca", "notes", "forget")));
	}

	@Test
	void formsLeaveOutWhatTheSenderMayNotUse() {
		assertTrue(Tree.forms(dispatcher, GUEST, "cca", node("cca", "coins")).isEmpty());
	}

	@Test
	void suggestionsComeFromTheCommandItself() {
		List<Suggestion> offered = Tree.suggestions(dispatcher, ADMIN, "cca settlement settier", node("cca", "settlement", "settier", "name"));
		assertEquals(List.of("\"Iron Hold\"", "Ashford"), offered.stream().map(Suggestion::getText).toList());
	}

	@Test
	void aSuggesterSeesTheValuesBeforeIt() {
		List<Suggestion> offered = Tree.suggestions(dispatcher, ADMIN, "cca skills GL327", node("cca", "skills", "player", "skill"));
		assertEquals(List.of("for-GL327"), offered.stream().map(Suggestion::getText).toList());
	}

	@Test
	void noSuggestionsWhereTheCommandOffersNone() {
		assertTrue(Tree.suggestions(dispatcher, ADMIN, "cca coins give", node("cca", "coins", "give", "player")).isEmpty());
		assertTrue(Tree.suggestions(dispatcher, ADMIN, "cca notes say", node("cca", "notes", "say", "text")).isEmpty());
	}

	@Test
	void aSuggesterThatFailsOffersNothing() {
		dispatcher.register(literal("broken").then(argument("value", word()).suggests((context, builder) -> {
			throw new IllegalStateException("no list today");
		}).executes(c -> 1)));
		assertTrue(Tree.suggestions(dispatcher, ADMIN, "broken", node("broken", "value")).isEmpty());
	}

	@Test
	void aQuotableStringGetsItsQuotes() throws CommandSyntaxException {
		assertEquals("\"Iron Hold\"", Tree.fit(string(), "Iron Hold"));
		assertEquals("Ashford", Tree.fit(string(), "Ashford"));
		assertEquals("\"Iron Hold\"", Tree.fit(string(), "\"Iron Hold\""));
		assertEquals("\"The \\\"Old\\\" Mill\"", Tree.fit(string(), "The \"Old\" Mill"));
		// With the quotes the whole name is one value. The tier after it is still to come.
		String line = Tree.join("cca settlement settier", Tree.fit(string(), "Iron 3"));
		assertEquals(node("cca", "settlement", "settier", "name"), Tree.read(dispatcher, ADMIN, line).getLast());
	}

	@Test
	void otherValuesStandAsTyped() {
		assertEquals("Iron Hold", Tree.fit(word(), "Iron Hold"));
		assertEquals("hello there, all", Tree.fit(greedyString(), "hello there, all"));
		assertEquals("12", Tree.fit(integer(), "12"));
		assertEquals("true", Tree.fit(bool(), "true"));
	}

	@Test
	void aLineOfTextRunsToTheEnd() throws CommandSyntaxException {
		assertEquals(node("cca", "notes", "say", "text"), Tree.read(dispatcher, ADMIN, "cca notes say hello there, all").getLast());
		assertFalse(Tree.read(dispatcher, ADMIN, "cca notes quiet true").isEmpty());
	}

	@Test
	void joinPutsOneSpaceBetween() {
		assertEquals("cca coins", Tree.join("cca", "coins"));
	}
}
