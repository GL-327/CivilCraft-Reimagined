package com.civilcraft.slayer.family;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.mobs.Loot;
import com.civilcraft.mobs.boss.Move;
import com.civilcraft.slayer.Gear;
import com.civilcraft.slayer.SlayerFight;
import com.civilcraft.slayer.SlayerTier;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Holds each fight's moves, summary row and drops against the catalog, number for number. */
class FamilyFightsTest {
	/** A row of a catalog move table: wind-up in ticks, percent of a matched player's HP, cooldown in seconds. */
	private record Row(String name, int windup, double percent, double cooldown) {
	}

	private record Drop(String item, int min, int max, double chance) {
	}

	private static final double EPS = 1e-6;

	@BeforeAll
	static void bootstrap() {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
	}

	@Test
	void graveTyrantMovesMatchTheCatalog() {
		List<Row> t1 = List.of(
			new Row("Grave Slam", 24, 40, 10), new Row("Grave Slam", 24, 40, 7), new Row("Rot Breath", 20, 6, 12),
			new Row("Raise the Dead", 30, 0, 25), new Row("Gravecharge", 20, 35, 14));
		List<Row> t2 = new ArrayList<>(t1);
		t2.add(new Row("Tomb Ring", 30, 50, 18));
		t2.add(new Row("Last Rites", 16, 30, 20));
		checkMoves(new ZombieSlayer.GraveTyrant(ZombieSlayer.T1, null, Vec3.ZERO), Gear.G1, t1);
		checkMoves(new ZombieSlayer.GraveTyrant(ZombieSlayer.T2, null, Vec3.ZERO), Gear.G2, t2);
	}

	@Test
	void broodweaverMovesMatchTheCatalog() {
		List<Row> t1 = List.of(
			new Row("Web Volley", 16, 25, 9), new Row("Pounce", 20, 40, 11), new Row("Brood Hatch", 40, 0, 30),
			new Row("Silk Snare", 20, 15, 16), new Row("Canopy Rain", 20, 20, 0));
		List<Row> t2 = new ArrayList<>(t1);
		t2.add(new Row("Venom Nova", 16, 35, 15));
		t2.add(new Row("Brood Mother", 20, 0, 0));
		checkMoves(new SpiderSlayer.Broodweaver(SpiderSlayer.T1, null, Vec3.ZERO), Gear.G1, t1);
		checkMoves(new SpiderSlayer.Broodweaver(SpiderSlayer.T2, null, Vec3.ZERO), Gear.G2, t2);
	}

	@Test
	void everyDeclaredSpecIsBuilt() {
		assertEquals(ZombieSlayer.specs(2).size(), new ZombieSlayer.GraveTyrant(ZombieSlayer.T2, null, Vec3.ZERO).builtMoves().size());
		assertEquals(ZombieSlayer.specs(1).size(), new ZombieSlayer.GraveTyrant(ZombieSlayer.T1, null, Vec3.ZERO).builtMoves().size());
		assertEquals(SpiderSlayer.specs(2).size(), new SpiderSlayer.Broodweaver(SpiderSlayer.T2, null, Vec3.ZERO).builtMoves().size());
		assertEquals(SpiderSlayer.specs(1).size(), new SpiderSlayer.Broodweaver(SpiderSlayer.T1, null, Vec3.ZERO).builtMoves().size());
	}

	@Test
	void summaryRowsMatchTheCatalog() {
		checkTier(ZombieSlayer.T1, Gear.G1, 2_000, 80, 8_000, 10, 12, 25, 500);
		checkTier(ZombieSlayer.T2, Gear.G2, 15_000, 120, 32_000, 20, 12, 150, 4_000);
		checkTier(SpiderSlayer.T1, Gear.G1, 2_000, 80, 10_000, 5, 11, 25, 500);
		checkTier(SpiderSlayer.T2, Gear.G2, 15_000, 120, 38_000, 15, 11, 150, 4_000);
	}

	@Test
	void dropTablesMatchTheCatalog() {
		checkDrops(ZombieSlayer.T1_LOOT, List.of(
			new Drop("grave_silt", 8, 16, 1), new Drop("enchanted_rotten_flesh", 1, 2, 1), new Drop("rot_tusk", 1, 1, 0.35),
			new Drop("grave_core", 1, 1, 0.04), new Drop("pet_ashen_pup", 1, 1, 0.004)));
		checkDrops(ZombieSlayer.T2_LOOT, List.of(
			new Drop("grave_silt", 24, 40, 1), new Drop("rot_tusk", 2, 3, 1), new Drop("grave_core", 1, 1, 0.30),
			new Drop("tyrant_heartstone", 1, 1, 0.03), new Drop("enchant_book:leeching:3", 1, 1, 0.02), new Drop("pet_ashen_pup", 1, 1, 0.01)));
		checkDrops(SpiderSlayer.T1_LOOT, List.of(
			new Drop("brood_silk", 8, 16, 1), new Drop("enchanted_string", 1, 2, 1), new Drop("venom_gland", 1, 1, 0.35),
			new Drop("brood_core", 1, 1, 0.04)));
		checkDrops(SpiderSlayer.T2_LOOT, List.of(
			new Drop("brood_silk", 24, 40, 1), new Drop("venom_gland", 2, 3, 1), new Drop("brood_core", 1, 1, 0.30),
			new Drop("weaver_heartstone", 1, 1, 0.03), new Drop("pet_bramble_mantis", 1, 1, 0.01)));
	}

	@Test
	void minionsHitForTheCatalogShareOfTheirTier() {
		assertEquals(300, ZombieSlayer.T1_THRALL.profile().maxHp(), EPS);
		assertEquals(1_200, ZombieSlayer.T2_THRALL.profile().maxHp(), EPS);
		assertEquals(Gear.G1.raw(8), ZombieSlayer.T1_THRALL.profile().damage(), EPS);
		assertEquals(Gear.G2.raw(8), ZombieSlayer.T2_THRALL.profile().damage(), EPS);
		assertEquals(Gear.G1.raw(6), SpiderSlayer.T1_SPIDERLING.profile().damage(), EPS);
		assertEquals(Gear.G2.raw(6), SpiderSlayer.T2_SPIDERLING.profile().damage(), EPS);
	}

	private static void checkMoves(SlayerFight fight, Gear gear, List<Row> catalog) {
		assertEquals(gear, fight.tier().gear());
		List<Row> unmatched = new ArrayList<>(catalog);
		for (Map.Entry<Move, Double> built : fight.builtMoves().entrySet()) {
			Move move = built.getKey();
			assertTrue(move.windupTicks() >= Move.MIN_WINDUP_TICKS, move.name() + " is telegraphed for under 16 ticks");
			Row row = unmatched.stream()
				.filter(r -> r.name().equals(move.name()) && r.windup() == move.windupTicks()
					&& r.cooldown() * 20 == move.cooldownTicks() && Math.abs(gear.raw(r.percent()) - built.getValue()) < EPS)
				.findFirst().orElse(null);
			assertTrue(row != null, move.name() + " (windup " + move.windupTicks() + ", cooldown " + move.cooldownTicks() + ", raw " + built.getValue() + ") is not in the catalog");
			unmatched.remove(row);
		}
		assertTrue(unmatched.isEmpty(), "catalog moves not built: " + unmatched);
	}

	private static void checkTier(SlayerTier tier, Gear gear, long fee, int kills, double hp, double defense, double contact, int xp, long coins) {
		assertEquals(gear, tier.gear());
		assertEquals(fee, tier.fee());
		assertEquals(kills, tier.kills());
		assertEquals(xp, tier.xp());
		assertEquals(coins, tier.coins());
		assertEquals(hp, tier.boss().profile().maxHp(), EPS);
		assertEquals(defense, tier.boss().profile().defense(), EPS);
		assertEquals(gear.raw(contact), tier.boss().profile().damage(), EPS);
	}

	private static void checkDrops(Loot loot, List<Drop> expected) {
		List<Drop> actual = loot.drops().stream().map(d -> new Drop(d.item(), d.min(), d.max(), d.chance())).toList();
		assertEquals(expected, actual);
	}
}
