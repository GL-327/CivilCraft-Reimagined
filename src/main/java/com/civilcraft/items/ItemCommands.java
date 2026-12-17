package com.civilcraft.items;

import com.civilcraft.core.Perms;
import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.MainMenu;
import com.civilcraft.core.text.Txt;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.commands.suggestions.SuggestionProviders;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** {@code /craft}, {@code /recipe [search]}, {@code /checkrecipe} ({@code /checkrecipes}, {@code /cr}), {@code /customitems} and {@code /cca give}, plus their main menu entries. */
final class ItemCommands {
	private static final DynamicCommandExceptionType UNKNOWN_ITEM = new DynamicCommandExceptionType(id -> Component.literal("Unknown item '" + id + "'"));
	private static final String[] CHECK_RECIPE_ALIASES = {"checkrecipe", "checkrecipes", "checkrecipies", "cr"};

	private ItemCommands() {
	}

	static void init() {
		MainMenu.add(20, Icon.of(Items.CRAFTING_TABLE).name("&6Crafting").lore("&7Craft custom items"), CraftMenu::open);
		MainMenu.add(21, Icon.of(Items.KNOWLEDGE_BOOK).name("&6Recipes").lore("&7Everything you can craft"), player -> ItemBrowser.open(player, true, null));
		MainMenu.add(22, player -> Perms.isAdmin(player) ? Icon.of(Items.ENDER_CHEST).name("&6Item Catalog").lore("&7Every custom item") : null, player -> ItemBrowser.open(player, false, null));
		MainMenu.add(23, Icon.of(Items.SPYGLASS).name("&bCheck Recipe (/cr)").lore("&7Click any item you hold to see", "&7its recipe & every recipe using it"), CheckRecipeMenu::open);
		CommandRegistrationCallback.EVENT.register((dispatcher, buildContext, selection) -> register(dispatcher));
		com.civilcraft.items.compare.Compare.init();
	}

	private static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(Commands.literal("craft").executes(context -> {
			com.civilcraft.core.guide.Guide.used(context.getSource().getPlayerOrException(), "crafting");
			CraftMenu.open(context.getSource().getPlayerOrException());
			return 1;
		}));
		for (String alias : new String[] {"recipe", "recipes"}) {
			dispatcher.register(Commands.literal(alias)
				.executes(context -> browse(context.getSource(), true, null))
				.then(Commands.argument("search", StringArgument.greedyString())
					.executes(context -> browse(context.getSource(), true, StringArgument.getString(context, "search")))));
		}
		for (String alias : CHECK_RECIPE_ALIASES) {
			dispatcher.register(Commands.literal(alias)
				.executes(context -> {
					CheckRecipeMenu.open(context.getSource().getPlayerOrException());
					return 1;
				})
				.then(Commands.argument("item", StringArgument.greedyString())
					.executes(context -> CheckRecipeMenu.openQuery(context.getSource().getPlayerOrException(),
						StringArgument.getString(context, "item")) ? 1 : 0)));
		}
		dispatcher.register(Commands.literal("customitems").requires(Perms.admin()).executes(context -> browse(context.getSource(), false, null)));
		dispatcher.register(Commands.literal("cca")
			.then(Commands.literal("give").requires(Perms.admin())
				.then(Commands.argument("player", EntityArgument.player())
					.then(Commands.argument("item", StringArgument.word())
						.suggests(SuggestionProviders.serverOnly((server, context, builder) -> SuggestionContext.suggest(CustomItems.all().stream().map(CustomItem::id), builder)))
						.executes(context -> give(context.getSource(), EntityArgument.getPlayer(context, "player"), StringArgument.getString(context, "item"), 1))
						.then(Commands.argument("count", IntegerArgument.integer(1, 2304))
							.executes(context -> give(context.getSource(), EntityArgument.getPlayer(context, "player"),
								StringArgument.getString(context, "item"), IntegerArgument.getInteger(context, "count"))))))));
	}

	private static int browse(CommandSourceStack source, boolean recipesOnly, String search) throws CommandSyntaxException {
		ItemBrowser.open(source.getPlayerOrException(), recipesOnly, search);
		return 1;
	}

	private static int give(CommandSourceStack source, ServerPlayer target, String id, int count) throws CommandSyntaxException {
		CustomItem item = CustomItems.find(id);
		if (item == null) {
			throw UNKNOWN_ITEM.create(id);
		}
		int left = count;
		while (left > 0) {
			ItemStack stack = CustomItems.stack(id, Math.min(left, item.item().getDefaultMaxStackSize()));
			left -= stack.getCount();
			target.getInventory().placeItemBackInInventory(stack, Prediction.SERVER_ONLY);
		}
		source.sendSuccess(() -> Component.literal("Gave " + count + " x " + item.name() + " to " + target.getPlainTextName()), true);
		Txt.actionBar(target, "&aReceived " + count + " x " + item.name());
		return count;
	}
}
