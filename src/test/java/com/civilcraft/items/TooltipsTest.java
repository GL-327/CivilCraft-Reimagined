package com.civilcraft.items;

import static com.civilcraft.stats.Stat.CRIT_CHANCE;
import static com.civilcraft.stats.Stat.DAMAGE;
import static com.civilcraft.stats.Stat.DEFENSE;
import static com.civilcraft.stats.Stat.STRENGTH;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.stats.StatMap;
import java.util.List;
import java.util.function.Function;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class TooltipsTest {
	@BeforeAll
	static void bootstrap() {
		TestItems.bootstrap();
	}

	@BeforeEach
	void declare() {
		TestItems.reset();
		CustomItem.of("test_blade", "Test Blade", ItemKind.SWORD, Rarity.EPIC)
			.look(Look.of(Items.IRON_SWORD))
			.stats(DAMAGE, 150, STRENGTH, 40)
			.upgraded("Ascended", StatMap.of(DAMAGE, 260, STRENGTH, 90))
			.ability(Ability.of("Venom Strike", Trigger.RIGHT_CLICK, "Lunge forward and poison everything in your path for a short while.", use -> true)
				.mana(40).cooldown(6))
			.lore("&7A flavour line.")
			.register();
		CustomItem.of("test_hood", "Test Hood", ItemKind.HELMET, Rarity.RARE)
			.look(Look.of(Items.LEATHER_HELMET).armor(ArmorLook.LEATHER, 0x112233))
			.stats(DEFENSE, 20).upgraded("Awakened", StatMap.of(DEFENSE, 30)).set("test_set").register();
		CustomItem.of("test_robe", "Test Robe", ItemKind.CHESTPLATE, Rarity.RARE)
			.look(Look.of(Items.LEATHER_CHESTPLATE).armor(ArmorLook.LEATHER, 0x112233))
			.stats(DEFENSE, 30).upgraded("Awakened", StatMap.of(DEFENSE, 45)).set("test_set").register();
		ArmorSet.of("test_set", "Test Set")
			.bonus(1, "One piece is enough.", DEFENSE, 5)
			.bonus(2, "Both pieces help.", STRENGTH, 10, CRIT_CHANCE, 2)
			.upgradedBonus(2, "Both pieces, upgraded.", STRENGTH, 20)
			.register();
	}

	private static List<String> text(List<Component> lines) {
		return lines.stream().map(Component::getString).toList();
	}

	private static boolean mentions(List<Component> lines, String text) {
		return text(lines).stream().anyMatch(line -> line.endsWith(text));
	}

	private static TextColor colorOf(Component line, String part) {
		return line.getSiblings().stream().filter(sibling -> sibling.getString().startsWith(part)).findFirst().orElseThrow().getStyle().getColor();
	}

	@Test
	void plainItemShowsStatsAbilityLoreAndFooter() {
		ItemStack stack = TestItems.stack("test_blade");
		assertEquals("Test Blade", Tooltips.name(stack).getString());
		assertEquals(TextColor.fromRgb(0x9B8AE0), Tooltips.name(stack).getSiblings().get(0).getStyle().getColor());

		List<String> lines = text(Tooltips.lines(stack, null));
		assertEquals(List.of(
			"⚔ Damage: +150",
			"✹ Strength: +40",
			"",
			"Ability: Venom Strike  RIGHT CLICK",
			"Lunge forward and poison everything in",
			"your path for a short while.",
			"Mana Cost: 40",
			"Cooldown: 6s",
			"",
			"A flavour line.",
			"",
			"Tier 0 | Longsword",
			"EPIC SWORD"), lines);
	}

	@Test
	void reforgedItemHasPrefixAndBlueBonus() {
		ItemStats.addModifier((stack, item, out) -> {
			if ("very_sharp".equals(ItemData.of(stack).reforge())) {
				out.add(DAMAGE, 12);
			}
		});
		ItemStack stack = TestItems.stack("test_blade");
		ItemData.setReforge(stack, "very_sharp");
		assertEquals("Very Sharp Test Blade", Tooltips.name(stack).getString());

		Component damage = Tooltips.lines(stack, null).get(0);
		assertEquals("⚔ Damage: +162 (+12)", damage.getString());
		assertEquals(TextColor.fromRgb(0x8C9EDA), colorOf(damage, "(+12)"));
		assertEquals("⚔ Damage: +150", Tooltips.lines(TestItems.stack("test_blade"), null).get(0).getString());
	}

	@Test
	void enchantsAndKillsAreListed() {
		ItemStack stack = TestItems.stack("test_blade");
		ItemData.setEnchant(stack, "sharpness", 5);
		ItemData.setEnchant(stack, "critical", 4);
		ItemData.addKills(stack, 1_234);
		List<String> lines = text(Tooltips.lines(stack, null));
		assertTrue(lines.contains("Critical IV, Sharpness V"));
		assertTrue(lines.contains("Kills: 1,234"));
	}

	@Test
	void setPieceCountsWhatTheViewerWears() {
		ItemStack hood = TestItems.stack("test_hood");
		Function<EquipmentSlot, ItemStack> nothing = slot -> ItemStack.EMPTY;
		List<Component> alone = Tooltips.lines(hood, null, nothing);
		assertEquals("Set Bonus: Test Set (0/2)", alone.get(2).getString());
		assertEquals(TextColor.fromRgb(0x555555), colorOf(alone.get(3), "(1)"));

		Function<EquipmentSlot, ItemStack> both = slot -> switch (slot) {
			case HEAD -> hood;
			case CHEST -> TestItems.stack("test_robe");
			default -> ItemStack.EMPTY;
		};
		List<Component> worn = Tooltips.lines(hood, null, both);
		assertEquals("Set Bonus: Test Set (2/2)", worn.get(2).getString());
		assertEquals(TextColor.fromRgb(0x8FB59A), colorOf(worn.get(3), "(1)"));
		assertTrue(mentions(worn, "Both pieces help."));
		assertEquals("RARE HELMET", text(worn).getLast());
	}

	@Test
	void upgradedFormChangesNameRarityStatsAndVariantBonus() {
		ItemStack blade = TestItems.stack("test_blade");
		ItemData.setUpgraded(blade, true);
		assertEquals("Ascended Test Blade", Tooltips.name(blade).getString());
		assertEquals(TextColor.fromRgb(0xE8B04A), Tooltips.name(blade).getSiblings().get(0).getStyle().getColor());
		List<String> lines = text(Tooltips.lines(blade, null));
		assertEquals("⚔ Damage: +260", lines.get(0));
		assertEquals("LEGENDARY SWORD", lines.getLast());

		ItemStack hood = TestItems.stack("test_hood");
		ItemStack robe = TestItems.stack("test_robe");
		ItemData.setUpgraded(hood, true);
		Function<EquipmentSlot, ItemStack> mixed = slot -> slot == EquipmentSlot.HEAD ? hood : slot == EquipmentSlot.CHEST ? robe : ItemStack.EMPTY;
		assertTrue(mentions(Tooltips.lines(hood, null, mixed), "Both pieces help."));
		ItemData.setUpgraded(robe, true);
		assertTrue(mentions(Tooltips.lines(hood, null, mixed), "Both pieces, upgraded."));
	}

	@Test
	void otherFeaturesAddSectionsInOrder() {
		Tooltips.addSection(Tooltips.ENCHANTS + 1, (stack, item, viewer, out) -> out.add(Component.literal("Extra for " + item.id())));
		List<String> lines = text(Tooltips.lines(TestItems.stack("test_blade"), null));
		int extra = lines.indexOf("Extra for test_blade");
		assertTrue(extra > lines.indexOf("✹ Strength: +40"));
		assertTrue(extra < lines.indexOf("Ability: Venom Strike  RIGHT CLICK"));
		assertEquals("", lines.get(extra - 1));
	}

	@Test
	void vanillaStacksHaveNoCustomTooltip() {
		assertTrue(Tooltips.lines(new ItemStack(Items.STICK), null).isEmpty());
		assertFalse(Tooltips.name(new ItemStack(Items.STICK)).getString().isEmpty());
	}
}
