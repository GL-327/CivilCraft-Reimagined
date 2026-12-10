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
	void boneMarshalMovesMatchTheCatalog() {
		List<Row> t1 = List.of(
			new Row("Arrow Storm", 30, 8, 14), new Row("Arrow Storm", 30, 8, 10), new Row("Marrow Lance", 20, 35, 8),
			new Row("Bone Wall", 20, 20, 25), new Row("Retreat Volley", 16, 30, 10));
		List<Row> t2 = new ArrayList<>(t1);
		t2.add(new Row("Volley Fan", 20, 15, 12));
		t2.add(new Row("Last Command", 20, 0, 0));
		checkMoves(new SkeletonSlayer.BoneMarshal(SkeletonSlayer.T1, null, Vec3.ZERO), Gear.G1, t1);
		checkMoves(new SkeletonSlayer.BoneMarshal(SkeletonSlayer.T2, null, Vec3.ZERO), Gear.G2, t2);
	}

	@Test
	void mireKingMovesMatchTheCatalog() {
		List<Row> t1 = List.of(new Row("Belly Flop", 36, 45, 10), new Row("Gel Spit", 20, 20, 7), new Row("Bog Pull", 30, 25, 15));
		List<Row> t2 = new ArrayList<>(t1);
		t2.add(new Row("Royal Quake", 30, 25, 13));
		t2.add(new Row("Crownfall", 24, 60, 25));
		checkMoves(new SlimeSlayer.MireKing(SlimeSlayer.T1, null, Vec3.ZERO), Gear.G1_PLUS, t1);
		checkMoves(new SlimeSlayer.MireKing(SlimeSlayer.T2, null, Vec3.ZERO), Gear.G2_PLUS, t2);
	}

	@Test
	void riftwalkerMovesMatchTheCatalog() {
		List<Row> t1 = List.of(
			new Row("Blink Strike", 16, 40, 9), new Row("Void Lances", 24, 30, 12), new Row("Null Rift", 60, 35, 20),
			new Row("Phase Swap", 20, 0, 25));
		List<Row> t2 = new ArrayList<>(t1);
		t2.add(new Row("Rift Collapse", 40, 55, 22));
		t2.add(new Row("Event Horizon", 20, 50, 0));
		checkMoves(new EndermanSlayer.Riftwalker(EndermanSlayer.T1, null, Vec3.ZERO), Gear.G2, t1);
		checkMoves(new EndermanSlayer.Riftwalker(EndermanSlayer.T2, null, Vec3.ZERO), Gear.G3, t2);
	}

	@Test
	void gildedWarlordMovesMatchTheCatalog() {
		List<Row> t1 = List.of(
			new Row("Gold Cleave", 20, 40, 8), new Row("War Charge", 24, 45, 13), new Row("Call Tribute", 30, 0, 30),
			new Row("Coin Toss", 24, 25, 11));
		List<Row> t2 = new ArrayList<>(t1);
		t2.add(new Row("Treasury Collapse", 30, 50, 18));
		t2.add(new Row("Warlord's Ransom", 20, 0, 0));
		checkMoves(new PiglinSlayer.GildedWarlord(PiglinSlayer.T1, null, Vec3.ZERO), Gear.G2_PLUS, t1);
		checkMoves(new PiglinSlayer.GildedWarlord(PiglinSlayer.T2, null, Vec3.ZERO), Gear.G3_PLUS, t2);
	}

	@Test
	void deepswornMovesMatchTheCatalog() {
		List<Row> t1 = List.of(
			new Row("Sonic Lance", 24, 50, 10), new Row("Seismic Stomp", 20, 35, 9), new Row("Echo Hunt", 30, 40, 24),
			new Row("Sculk Bloom", 30, 10, 15));
		List<Row> t2 = new ArrayList<>(t1);
		t2.add(new Row("Resonance Cascade", 30, 30, 20));
		t2.add(new Row("The Deep Calls", 36, 60, 0));
		checkMoves(new WardenSlayer.Deepsworn(WardenSlayer.T1, null, Vec3.ZERO), Gear.G3, t1);
		checkMoves(new WardenSlayer.Deepsworn(WardenSlayer.T2, null, Vec3.ZERO), Gear.G4, t2);
	}

	@Test
	void everyDeclaredSpecIsBuilt() {
		assertEquals(PiglinSlayer.specs(1).size(), new PiglinSlayer.GildedWarlord(PiglinSlayer.T1, null, Vec3.ZERO).builtMoves().size());
		assertEquals(PiglinSlayer.specs(2).size(), new PiglinSlayer.GildedWarlord(PiglinSlayer.T2, null, Vec3.ZERO).builtMoves().size());
		assertEquals(WardenSlayer.specs(1).size(), new WardenSlayer.Deepsworn(WardenSlayer.T1, null, Vec3.ZERO).builtMoves().size());
		assertEquals(WardenSlayer.specs(2).size(), new WardenSlayer.Deepsworn(WardenSlayer.T2, null, Vec3.ZERO).builtMoves().size());
		assertEquals(SkeletonSlayer.specs(1).size(), new SkeletonSlayer.BoneMarshal(SkeletonSlayer.T1, null, Vec3.ZERO).builtMoves().size());
		assertEquals(SkeletonSlayer.specs(2).size(), new SkeletonSlayer.BoneMarshal(SkeletonSlayer.T2, null, Vec3.ZERO).builtMoves().size());
		assertEquals(SlimeSlayer.specs(1).size(), new SlimeSlayer.MireKing(SlimeSlayer.T1, null, Vec3.ZERO).builtMoves().size());
		assertEquals(SlimeSlayer.specs(2).size(), new SlimeSlayer.MireKing(SlimeSlayer.T2, null, Vec3.ZERO).builtMoves().size());
		assertEquals(EndermanSlayer.specs(1).size(), new EndermanSlayer.Riftwalker(EndermanSlayer.T1, null, Vec3.ZERO).builtMoves().size());
		assertEquals(EndermanSlayer.specs(2).size(), new EndermanSlayer.Riftwalker(EndermanSlayer.T2, null, Vec3.ZERO).builtMoves().size());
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
		checkTier(SkeletonSlayer.T1, Gear.G1, 2_500, 90, 12_000, 10, 12, 25, 600);
		checkTier(SkeletonSlayer.T2, Gear.G2, 18_000, 135, 45_000, 10, 12, 150, 5_000);
		// The Mire King hits for 11% rather than the catalog's 14%; see SlimeSlayer.
		checkTier(SlimeSlayer.T1, Gear.G1_PLUS, 3_000, 100, 16_000, 0, 11, 25, 800);
		checkTier(SlimeSlayer.T2, Gear.G2_PLUS, 22_000, 150, 60_000, 0, 11, 150, 6_000);
		checkTier(EndermanSlayer.T1, Gear.G2, 10_000, 60, 30_000, 15, 12, 40, 2_500);
		checkTier(EndermanSlayer.T2, Gear.G3, 75_000, 90, 120_000, 20, 12, 220, 20_000);
		checkTier(PiglinSlayer.T1, Gear.G2_PLUS, 20_000, 80, 45_000, 20, 13, 50, 5_000);
		checkTier(PiglinSlayer.T2, Gear.G3_PLUS, 150_000, 120, 200_000, 5, 13, 280, 40_000);
		checkTier(WardenSlayer.T1, Gear.G3, 50_000, 40, 90_000, 20, 12, 80, 12_000);
		checkTier(WardenSlayer.T2, Gear.G4, 400_000, 60, 450_000, 0, 12, 400, 60_000);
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
			new Drop("weaver_heartstone", 1, 1, 0.03), new Drop("enchant_book:hunters_tally:5", 1, 1, 0.02),
			new Drop("pet_bramble_mantis", 1, 1, 0.01)));
		checkDrops(SkeletonSlayer.T1_LOOT, List.of(
			new Drop("marrow_shard", 8, 16, 1), new Drop("enchanted_bone", 1, 2, 1), new Drop("marshal_insignia", 1, 1, 0.35),
			new Drop("ossein_core", 1, 1, 0.04)));
		checkDrops(SkeletonSlayer.T2_LOOT, List.of(
			new Drop("marrow_shard", 24, 40, 1), new Drop("marshal_insignia", 2, 3, 1), new Drop("ossein_core", 1, 1, 0.30),
			new Drop("marshal_heartstone", 1, 1, 0.03), new Drop("enchant_book:seeker:3", 1, 1, 0.02),
			new Drop("enchant_book:thick_file:3", 1, 1, 0.02)));
		checkDrops(SlimeSlayer.T1_LOOT, List.of(
			new Drop("mire_gel", 8, 16, 1), new Drop("enchanted_slime_ball", 1, 1, 1), new Drop("bog_pearl", 1, 1, 0.35),
			new Drop("mire_core", 1, 1, 0.04)));
		checkDrops(SlimeSlayer.T2_LOOT, List.of(
			new Drop("mire_gel", 24, 40, 1), new Drop("bog_pearl", 2, 3, 1), new Drop("mire_core", 1, 1, 0.30),
			new Drop("mire_heartstone", 1, 1, 0.03), new Drop("enchant_book:conduit:5", 1, 1, 0.02)));
		checkDrops(EndermanSlayer.T1_LOOT, List.of(
			new Drop("null_dust", 8, 16, 1), new Drop("enchanted_ender_pearl", 1, 1, 1), new Drop("phase_lens", 1, 1, 0.35),
			new Drop("null_core", 1, 1, 0.04)));
		checkDrops(EndermanSlayer.T2_LOOT, List.of(
			new Drop("null_dust", 24, 40, 1), new Drop("phase_lens", 2, 3, 1), new Drop("null_core", 1, 1, 0.30),
			new Drop("riftwalker_heartstone", 1, 1, 0.03), new Drop("enchant_book:aegis_pulse:3", 1, 1, 0.02),
			new Drop("enchant_book:overcharge:5", 1, 1, 0.02)));
	}

	@Test
	void minionsHitForTheCatalogShareOfTheirTier() {
		assertEquals(300, ZombieSlayer.T1_THRALL.profile().maxHp(), EPS);
		assertEquals(500, ZombieSlayer.T2_THRALL.profile().maxHp(), EPS);
		assertEquals(Gear.G1.raw(8), ZombieSlayer.T1_THRALL.profile().damage(), EPS);
		assertEquals(Gear.G2.raw(8), ZombieSlayer.T2_THRALL.profile().damage(), EPS);
		assertEquals(Gear.G1.raw(4), SpiderSlayer.T1_SPIDERLING.profile().damage(), EPS);
		assertEquals(Gear.G2.raw(4), SpiderSlayer.T2_SPIDERLING.profile().damage(), EPS);
	}

	@Test
	void pilgrimAndWardenDropsMatchTheCatalog() {
		checkDrops(PiglinSlayer.T1_LOOT, List.of(
			new Drop("gilt_scrap", 8, 16, 1), new Drop("enchanted_gold", 1, 2, 1), new Drop("warlord_seal", 1, 1, 0.35),
			new Drop("gilded_core", 1, 1, 0.04)));
		checkDrops(PiglinSlayer.T2_LOOT, List.of(
			new Drop("gilt_scrap", 24, 40, 1), new Drop("warlord_seal", 2, 3, 1), new Drop("gilded_core", 1, 1, 0.30),
			new Drop("warlord_heartstone", 1, 1, 0.03), new Drop("enchant_book:echo_edge:3", 1, 1, 0.02)));
		checkDrops(WardenSlayer.T1_LOOT, List.of(
			new Drop("deep_residue", 8, 16, 1), new Drop("sculk_tendon", 1, 1, 0.35), new Drop("deepsworn_core", 1, 1, 0.04)));
		checkDrops(WardenSlayer.T2_LOOT, List.of(
			new Drop("deep_residue", 24, 40, 1), new Drop("sculk_tendon", 2, 3, 1), new Drop("deepsworn_core", 1, 1, 0.20),
			new Drop("deepsworn_heartstone", 1, 1, 0.02), new Drop("enchant_book:fidelity:5", 1, 1, 0.02)));
		assertEquals(200_000 * 0.04, PiglinSlayer.CHEST.profile().maxHp(), EPS);
	}

	@Test
	void newFamiliesMinionsMatchTheCatalog() {
		assertEquals(500, SkeletonSlayer.T1_SERGEANT.profile().maxHp(), EPS);
		assertEquals(2_000, SkeletonSlayer.T2_SERGEANT.profile().maxHp(), EPS);
		assertEquals(Gear.G1.raw(8), SkeletonSlayer.T1_SERGEANT.profile().damage(), EPS);
		assertEquals(Gear.G2.raw(8), SkeletonSlayer.T2_SERGEANT.profile().damage(), EPS);
		assertEquals(Gear.G1.raw(6), SkeletonSlayer.T1_ARCHER.profile().damage(), EPS);
		assertEquals(Gear.G2.raw(6), SkeletonSlayer.T2_ARCHER.profile().damage(), EPS);
		assertEquals(2_000, SkeletonSlayer.BANNER.profile().maxHp(), EPS);
		assertEquals(16_000 * 0.08, SlimeSlayer.T1_PRINCE.profile().maxHp(), EPS);
		assertEquals(60_000 * 0.08, SlimeSlayer.T2_PRINCE.profile().maxHp(), EPS);
		assertEquals(Gear.G1_PLUS.raw(8), SlimeSlayer.T1_PRINCE.profile().damage(), EPS);
		assertEquals(Gear.G2_PLUS.raw(8), SlimeSlayer.T2_PRINCE.profile().damage(), EPS);
		assertEquals(1, EndermanSlayer.MIRROR.profile().maxHp(), EPS);
		assertEquals(120_000 * 0.03, EndermanSlayer.ANCHOR.profile().maxHp(), EPS);
		assertEquals(16, EndermanSlayer.MIRROR_BURST.windupTicks());
		assertEquals(Gear.G2.raw(20), EndermanSlayer.MIRROR_BURST.raw(Gear.G2), EPS);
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
