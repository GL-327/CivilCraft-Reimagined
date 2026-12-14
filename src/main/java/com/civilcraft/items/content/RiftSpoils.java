package com.civilcraft.items.content;

import static com.civilcraft.stats.Stat.ABILITY_DAMAGE;
import static com.civilcraft.stats.Stat.CRIT_CHANCE;
import static com.civilcraft.stats.Stat.CRIT_DAMAGE;
import static com.civilcraft.stats.Stat.DAMAGE;
import static com.civilcraft.stats.Stat.DEFENSE;
import static com.civilcraft.stats.Stat.FARMING_FORTUNE;
import static com.civilcraft.stats.Stat.FEROCITY;
import static com.civilcraft.stats.Stat.FISHING_SPEED;
import static com.civilcraft.stats.Stat.FORAGING_FORTUNE;
import static com.civilcraft.stats.Stat.HEALTH;
import static com.civilcraft.stats.Stat.HEALTH_REGEN;
import static com.civilcraft.stats.Stat.INTELLIGENCE;
import static com.civilcraft.stats.Stat.MAGIC_FIND;
import static com.civilcraft.stats.Stat.MINING_FORTUNE;
import static com.civilcraft.stats.Stat.MINING_SPEED;
import static com.civilcraft.stats.Stat.SEA_CREATURE_CHANCE;
import static com.civilcraft.stats.Stat.SPEED;
import static com.civilcraft.stats.Stat.STRENGTH;

import com.civilcraft.items.CustomItem;
import com.civilcraft.items.ItemKind;
import com.civilcraft.items.ItemTags;
import com.civilcraft.items.Look;
import com.civilcraft.items.Rarity;
import com.civilcraft.items.Recipe;
import com.civilcraft.items.Source;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * What the waves of a tunnel leave on the ground, and what is built from it. A tunnel between copies opens by itself and what
 * comes through is from further down, where fidelity is lower. So the parts of a wave mob are a little wrong, the things they
 * carried are ordinary things that came through wrong, and the gear made from both works in spite of its shape.
 *
 * <p>Every wave mob sheds lint and has two parts of its own. Each kind of tunnel has one thing its mobs carry, and any of them
 * may have one of eight belongings nobody on site will claim. {@code RiftMobs} holds the drop tables and the Tunnel Salvage
 * branch of the research tree opens the recipes. Every look is a flat icon from tools/flat_rift.py; the base item is only
 * what a client without the pack would see.
 */
final class RiftSpoils {
	static final String LINT = "tunnel_lint";

	/** Two parts for each wave mob, in the order of the tunnels: the common one, then the scarce one. */
	private static final String[] PARTS = {
		"backward_fletching", "frozen_bowstring", "rime_mail_link", "kept_breath", "wrong_way_pelt", "glass_claw",
		"bound_leaf", "inside_out_bark", "thorn_leg", "sap_silk", "spare_fang", "swallowed_howl",
		"unwound_wrapping", "hourless_sand", "bleached_rib", "mirage_arrowhead", "vex_grit", "paper_wing",
		"tide_knot", "fourth_tine", "soft_spine", "other_eye", "wrack_shell", "second_left_claw",
		"cold_rod", "knot_of_smoke", "magma_rind", "square_ember", "ash_tooth", "unburnt_patch",
		"mislabelled_phial", "brim_without_a_hat", "mossed_rib", "stopped_spore", "mire_curd", "fen_bubble"};
	/** What the mobs of one kind of tunnel carry, in the order of the tunnels. */
	private static final String[] CARRIED = {"two_left_mittens", "trail_marker", "pocket_sundial", "bottle_with_a_reply", "warm_matchbook", "lantern_of_dusk"};
	/** What any wave mob may have on it. */
	private static final String[] BELONGINGS = {"doorknob", "the_other_sock", "spare_button", "return_ticket", "key_to_here", "umbrella_handle",
		"wrong_change", "left_handed_teaspoon"};
	private static final String[] MADE = {"seamless_ring", "backfletch_bow", "glass_claw_pick", "far_howl", "thornleg_spear", "ringbark_axe",
		"hourless_glass", "mirage_dirk", "gritwind_staff", "second_look", "fourth_tine_rod", "two_lefts", "pocket_hearth", "cold_brand",
		"ashtooth_spade", "dry_spot", "mossrib_hoe", "bubble_pipe", "mended_pocket", "matched_pair", "sun_and_shade", "tea_for_none", "door_kit",
		"fare_home", "long_night_kit", "lost_property_box"};

	private RiftSpoils() {
	}

	static void register() {
		parts();
		carried();
		belongings();
		rimefrost();
		thornwild();
		sandglass();
		tidewrack();
		scorchland();
		gloomfen();
		lostProperty();
		ItemTags.file("Tunnel wave remains | Low fidelity", PARTS);
		ItemTags.file("Tunnel wave remains | Low fidelity", LINT);
		ItemTags.file("Unclaimed property | Owner not on site", CARRIED);
		ItemTags.file("Unclaimed property | Owner not on site", BELONGINGS);
		ItemTags.file("Built from tunnel salvage | Made on site", MADE);
	}

	private static void parts() {
		drop(LINT, "Tunnel Lint", Rarity.COMMON, 5, Look.of(Items.GUNPOWDER), "&7It gathers wherever a tunnel has stood open. Some of it is from here.");

		// Rimefrost: Rime Stray, Rimebound, Frost Bear
		drop("backward_fletching", "Backward Fletching", Rarity.COMMON, 30, Look.of(Items.FEATHER), "&7The vanes point at the nock. The arrows flew straight anyway.");
		drop("frozen_bowstring", "Frozen Bowstring", Rarity.UNCOMMON, 280, Look.of(Items.LEAD).glint(), "&7Stiff as wire. It still sings when you flick it.");
		drop("rime_mail_link", "Rime Mail Link", Rarity.COMMON, 30, Look.of(Items.IRON_NUGGET), "&7One ring of mail, closed, with no seam anywhere on it.");
		drop("kept_breath", "Kept Breath", Rarity.UNCOMMON, 300, Look.of(Items.GLASS_BOTTLE).glint(), "&7A breath that froze on the way out and has not thawed.");
		drop("wrong_way_pelt", "Wrong-Way Pelt", Rarity.COMMON, 35, Look.of(Items.RABBIT_HIDE), "&7The fur lies against your hand whichever way you stroke it.");
		drop("glass_claw", "Glass Claw", Rarity.UNCOMMON, 320, Look.of(Items.PRISMARINE_SHARD).glint(), "&7Clear all the way through. It does not melt.");

		// Thornwild: Leafbound, Thorn Spider, Wild Wolf
		drop("bound_leaf", "Bound Leaf", Rarity.COMMON, 30, Look.of(Items.DRIED_KELP), "&7Green on both sides. It never had a stem.");
		drop("inside_out_bark", "Inside-Out Bark", Rarity.UNCOMMON, 280, Look.of(Items.STICK).glint(), "&7The rings are on the outside.");
		drop("thorn_leg", "Thorn Leg", Rarity.COMMON, 30, Look.of(Items.BLAZE_ROD), "&7Jointed like a leg and barbed like a briar. It was both.");
		drop("sap_silk", "Sap Silk", Rarity.UNCOMMON, 300, Look.of(Items.HONEYCOMB).glint(), "&7Spun wet and set hard, like resin.");
		drop("spare_fang", "Spare Fang", Rarity.COMMON, 35, Look.of(Items.GHAST_TEAR), "&7Wolves from further down have a few too many.");
		drop("swallowed_howl", "Swallowed Howl", Rarity.UNCOMMON, 320, Look.of(Items.ECHO_SHARD).glint(), "&7Hold it to your ear. It is a long way off.");

		// Sandglass: Sand Husk, Dune Archer, Sand Vex
		drop("unwound_wrapping", "Unwound Wrapping", Rarity.COMMON, 30, Look.of(Items.PAPER), "&7A bandage with one end. Nobody has found the other.");
		drop("hourless_sand", "Hourless Sand", Rarity.UNCOMMON, 280, Look.of(Items.GLOWSTONE_DUST).glint(), "&7Pour it and it takes as long as it likes.");
		drop("bleached_rib", "Bleached Rib", Rarity.COMMON, 30, Look.of(Items.BONE), "&7It curves the wrong way for a chest.");
		drop("mirage_arrowhead", "Mirage Arrowhead", Rarity.UNCOMMON, 300, Look.of(Items.FLINT).glint(), "&7It is a little to the left of where you see it.");
		drop("vex_grit", "Vex Grit", Rarity.COMMON, 35, Look.of(Items.GUNPOWDER), "&7What a vex leaves when it goes into a wall and does not come out.");
		drop("paper_wing", "Paper Wing", Rarity.UNCOMMON, 320, Look.of(Items.PHANTOM_MEMBRANE).glint(), "&7Thin enough to read through. Nothing is written on it.");

		// Tidewrack: Wrack Drowned, Tide Guardian, Wrack Crab
		drop("tide_knot", "Tide Knot", Rarity.COMMON, 30, Look.of(Items.LEAD), "&7Tied by something with more fingers. It will not come undone.");
		drop("fourth_tine", "Fourth Tine", Rarity.UNCOMMON, 280, Look.of(Items.IRON_NUGGET).glint(), "&7Broken off a trident. The trident still had three.");
		drop("soft_spine", "Soft Spine", Rarity.COMMON, 30, Look.of(Items.PRISMARINE_SHARD), "&7A guardian's spine that bends. It was never sharp.");
		drop("other_eye", "Other Eye", Rarity.UNCOMMON, 300, Look.of(Items.ENDER_PEARL).glint(), "&7A guardian has one. This is the other.");
		drop("wrack_shell", "Wrack Shell", Rarity.COMMON, 35, Look.of(Items.NAUTILUS_SHELL), "&7It winds the way shells here do not.");
		drop("second_left_claw", "Second Left Claw", Rarity.UNCOMMON, 320, Look.of(Items.ARMADILLO_SCUTE).glint(), "&7The crab had two lefts. It managed.");

		// Scorchland: Blaze, Magma Cube, Burning Husk
		drop("cold_rod", "Cold Rod", Rarity.COMMON, 30, Look.of(Items.BLAZE_ROD), "&7A blaze rod that went out. It is cold enough to mist.");
		drop("knot_of_smoke", "Knot of Smoke", Rarity.UNCOMMON, 280, Look.of(Items.FIRE_CHARGE).glint(), "&7Smoke that tied itself and stayed.");
		drop("magma_rind", "Magma Rind", Rarity.COMMON, 30, Look.of(Items.MAGMA_CREAM), "&7The skin of a magma cube, cooled square at the corners.");
		drop("square_ember", "Square Ember", Rarity.UNCOMMON, 300, Look.of(Items.COAL).glint(), "&7It burns down to a cube and stops.");
		drop("ash_tooth", "Ash Tooth", Rarity.COMMON, 35, Look.of(Items.FLINT), "&7Pressed ash in the shape of a tooth. It holds an edge.");
		drop("unburnt_patch", "Unburnt Patch", Rarity.UNCOMMON, 320, Look.of(Items.LEATHER).glint(), "&7The one piece of it that was never on fire.");

		// Gloomfen: Witch, Bogged, Mire Slime
		drop("mislabelled_phial", "Mislabelled Phial", Rarity.COMMON, 30, Look.of(Items.GLASS_BOTTLE), "&7The label says what is in it. The label is wrong.");
		drop("brim_without_a_hat", "Brim Without a Hat", Rarity.UNCOMMON, 280, Look.of(Items.LEATHER).glint(), "&7It keeps the rain off all the same.");
		drop("mossed_rib", "Mossed Rib", Rarity.COMMON, 30, Look.of(Items.BONE), "&7The moss grows on the inside of the bone.");
		drop("stopped_spore", "Stopped Spore", Rarity.UNCOMMON, 300, Look.of(Items.SNOWBALL).glint(), "&7A spore that was about to open and thought better of it.");
		drop("mire_curd", "Mire Curd", Rarity.COMMON, 35, Look.of(Items.SLIME_BALL), "&7Slime that set. It keeps its shape and one fingerprint.");
		drop("fen_bubble", "Fen Bubble", Rarity.UNCOMMON, 320, Look.of(Items.SNOWBALL).glint(), "&7It came up through a slime and has not burst.");
	}

	private static void carried() {
		drop("two_left_mittens", "Two Left Mittens", Rarity.RARE, 1_500, Look.of(Items.RABBIT_HIDE).glint(), "&7A pair. Both are for the left hand and both fit.");
		drop("trail_marker", "Trail Marker", Rarity.RARE, 1_500, Look.of(Items.STICK).glint(), "&7It points at you wherever you stand.");
		drop("pocket_sundial", "Pocket Sundial", Rarity.RARE, 1_500, Look.of(Items.CLOCK).glint(), "&7It reads the hour in the dark and is wrong in the sun.");
		drop("bottle_with_a_reply", "Bottle With a Reply", Rarity.RARE, 1_500, Look.of(Items.GLASS_BOTTLE).glint(), "&7The note inside answers one you have not written yet.");
		drop("warm_matchbook", "Warm Matchbook", Rarity.RARE, 1_500, Look.of(Items.PAPER).glint(), "&7Every match in it has been struck. They are all still there.");
		drop("lantern_of_dusk", "Lantern of Dusk", Rarity.RARE, 1_500, Look.of(Items.GLOWSTONE_DUST).glint(), "&7It gives off a little dark. Enough to read nothing by.");
	}

	private static void belongings() {
		drop("doorknob", "Doorknob", Rarity.RARE, 2_500, Look.of(Items.GOLD_NUGGET).glint(), "&7It turns. Somewhere a door you have never seen comes open.");
		drop("the_other_sock", "The Other Sock", Rarity.RARE, 2_500, Look.of(Items.RABBIT_HIDE).glint(), "&7This is where they go.");
		drop("spare_button", "Spare Button", Rarity.RARE, 2_500, Look.of(Items.IRON_NUGGET).glint(), "&7Four holes, and thread through a fifth.");
		drop("return_ticket", "Return Ticket", Rarity.RARE, 2_500, Look.of(Items.PAPER).glint(), "&7Good for one journey back. The gate it names is on no board.");
		drop("key_to_here", "Key to Here", Rarity.RARE, 2_500, Look.of(Items.IRON_NUGGET).glint(), "&7It fits every lock on site. None of them open.");
		drop("umbrella_handle", "Umbrella Handle", Rarity.RARE, 2_500, Look.of(Items.STICK).glint(), "&7Hold it up and the rain misses you. There is no umbrella.");
		drop("wrong_change", "Wrong Change", Rarity.RARE, 2_500, Look.of(Items.COPPER_INGOT).glint(), "&7Three coins. They come to more than you paid.");
		drop("left_handed_teaspoon", "Left-Handed Teaspoon", Rarity.RARE, 2_500, Look.of(Items.IRON_NUGGET).glint(), "&7It stirs the other way round and the tea goes along with it.");
	}

	private static void rimefrost() {
		relic("seamless_ring", "Seamless Ring", Rarity.RARE, 2, 6_000, Items.IRON_NUGGET, "&7Mail with no seam in any link. Nobody can say how it was first put on.",
			DEFENSE, 10, HEALTH, 12);
		Costs.of(Recipe.shapeless("seamless_ring", 1), "rime_mail_link", 32, "kept_breath", 2, LINT, 16).register();

		gear("backfletch_bow", "Backfletch Bow", ItemKind.BOW, Rarity.RARE, Items.BOW, 2, 12_000, "&7Fletched backwards and strung with ice. It pulls the arrow more than it pushes.",
			DAMAGE, 130, STRENGTH, 40, CRIT_CHANCE, 8);
		Costs.of(Recipe.shapeless("backfletch_bow", 1), "backward_fletching", 24, "frozen_bowstring", 4, LINT, 32).register();

		gear("glass_claw_pick", "Glass Claw Pick", ItemKind.PICKAXE, Rarity.EPIC, Items.IRON_PICKAXE, 3, 55_000, "&7Three clear claws on a haft. Stone gives before they do.",
			MINING_SPEED, 180, MINING_FORTUNE, 70);
		Costs.of(Recipe.shapeless("glass_claw_pick", 1), "glass_claw", 6, "wrong_way_pelt", 16, "rime_crystal", 2, LINT, 48).register();
	}

	private static void thornwild() {
		relic("far_howl", "Far Howl", Rarity.EPIC, 3, 20_000, Items.ECHO_SHARD, "&7Blow it and nothing sounds. Something a long way off looks up.",
			STRENGTH, 8, SPEED, 3, FEROCITY, 2);
		Costs.of(Recipe.shapeless("far_howl", 1), "swallowed_howl", 3, "spare_fang", 24, "thorn_bloom", 2, LINT, 48).register();

		gear("thornleg_spear", "Thornleg Spear", ItemKind.SPEAR, Rarity.RARE, Items.IRON_SWORD, 2, 12_000, "&7The leg of a thorn spider on a pole. It still tries to hold on.",
			DAMAGE, 125, STRENGTH, 45, CRIT_DAMAGE, 20);
		Costs.of(Recipe.shapeless("thornleg_spear", 1), "thorn_leg", 24, "sap_silk", 4, LINT, 32).register();

		gear("ringbark_axe", "Ringbark Axe", ItemKind.TOOL_AXE, Rarity.RARE, Items.IRON_AXE, 2, 12_000, "&7The rings are on the outside of the handle. You can count how old it will get.",
			FORAGING_FORTUNE, 70, MINING_SPEED, 120);
		Costs.of(Recipe.shapeless("ringbark_axe", 1), "inside_out_bark", 6, "bound_leaf", 24, LINT, 32).register();
	}

	private static void sandglass() {
		relic("hourless_glass", "Hourless Glass", Rarity.RARE, 2, 6_000, Items.GLASS_BOTTLE, "&7Turn it over and it runs until it feels like stopping.",
			INTELLIGENCE, 14, ABILITY_DAMAGE, 1);
		Costs.of(Recipe.shapeless("hourless_glass", 1), "hourless_sand", 4, "unwound_wrapping", 24, LINT, 16).register();

		gear("mirage_dirk", "Mirage Dirk", ItemKind.DAGGER, Rarity.RARE, Items.IRON_SWORD, 2, 12_000, "&7It lands a little to the left of where it was seen to.",
			DAMAGE, 110, STRENGTH, 35, CRIT_CHANCE, 12);
		Costs.of(Recipe.shapeless("mirage_dirk", 1), "mirage_arrowhead", 6, "bleached_rib", 24, LINT, 32).register();

		gear("gritwind_staff", "Gritwind Staff", ItemKind.STAFF, Rarity.EPIC, Items.BLAZE_ROD, 3, 55_000, "&7A vex went into the wood and the wood kept it.",
			DAMAGE, 70, INTELLIGENCE, 160, ABILITY_DAMAGE, 4);
		Costs.of(Recipe.shapeless("gritwind_staff", 1), "vex_grit", 32, "paper_wing", 6, "sandglass_grain", 2, LINT, 48).register();
	}

	private static void tidewrack() {
		relic("second_look", "Second Look", Rarity.RARE, 2, 6_000, Items.ENDER_PEARL, "&7A guardian's other eye in a ring of soft spine. It watches behind you.",
			CRIT_CHANCE, 3, MAGIC_FIND, 1);
		Costs.of(Recipe.shapeless("second_look", 1), "other_eye", 2, "soft_spine", 24, LINT, 16).register();

		gear("fourth_tine_rod", "Fourth Tine Rod", ItemKind.FISHING_ROD, Rarity.RARE, Items.FISHING_ROD, 2, 12_000, "&7The spare tine is the hook. Fish that know better take it.",
			FISHING_SPEED, 35, SEA_CREATURE_CHANCE, 4);
		Costs.of(Recipe.shapeless("fourth_tine_rod", 1), "fourth_tine", 4, "tide_knot", 24, LINT, 32).register();

		gear("two_lefts", "Two Lefts", ItemKind.AXE, Rarity.EPIC, Items.IRON_AXE, 3, 55_000, "&7Both claws of a crab that had two lefts. They close the same way.",
			DAMAGE, 190, STRENGTH, 90, CRIT_DAMAGE, 30);
		Costs.of(Recipe.shapeless("two_lefts", 1), "second_left_claw", 6, "wrack_shell", 32, "wrack_pearl", 2, LINT, 48).register();
	}

	private static void scorchland() {
		relic("pocket_hearth", "Pocket Hearth", Rarity.RARE, 2, 6_000, Items.MAGMA_CREAM, "&7A square ember in a rind of magma. Warm, and it never burns the pocket.",
			HEALTH, 20, HEALTH_REGEN, 2);
		Costs.of(Recipe.shapeless("pocket_hearth", 1), "square_ember", 3, "magma_rind", 24, LINT, 16).register();

		gear("cold_brand", "Cold Brand", ItemKind.SWORD, Rarity.RARE, Items.IRON_SWORD, 2, 12_000, "&7Forged from blaze rods that went out. It leaves frost in the cut.",
			DAMAGE, 135, STRENGTH, 50, CRIT_DAMAGE, 15);
		Costs.of(Recipe.shapeless("cold_brand", 1), "cold_rod", 24, "knot_of_smoke", 4, LINT, 32).register();

		gear("ashtooth_spade", "Ashtooth Spade", ItemKind.SHOVEL, Rarity.EPIC, Items.IRON_SHOVEL, 3, 55_000, "&7A row of ash teeth for an edge. It bites the ground and the ground lets go.",
			MINING_SPEED, 170, MINING_FORTUNE, 60);
		Costs.of(Recipe.shapeless("ashtooth_spade", 1), "ash_tooth", 32, "unburnt_patch", 6, "scorch_glass", 2, LINT, 48).register();
	}

	private static void gloomfen() {
		relic("dry_spot", "Dry Spot", Rarity.RARE, 2, 6_000, Items.LEATHER, "&7A brim with no hat, worn anyway. The rain goes round.",
			DEFENSE, 8, SPEED, 3);
		Costs.of(Recipe.shapeless("dry_spot", 1), "brim_without_a_hat", 2, "mislabelled_phial", 24, LINT, 16).register();

		gear("mossrib_hoe", "Mossrib Hoe", ItemKind.HOE, Rarity.RARE, Items.IRON_HOE, 2, 12_000, "&7The moss inside the bone keeps growing. So does whatever it turns over.",
			FARMING_FORTUNE, 70);
		Costs.of(Recipe.shapeless("mossrib_hoe", 1), "mossed_rib", 24, "stopped_spore", 4, LINT, 32).register();

		gear("bubble_pipe", "Bubble Pipe", ItemKind.STAFF, Rarity.EPIC, Items.STICK, 3, 55_000, "&7Blow through it and the bubbles come out already full of something.",
			DAMAGE, 65, INTELLIGENCE, 150, HEALTH, 30);
		Costs.of(Recipe.shapeless("bubble_pipe", 1), "fen_bubble", 6, "mire_curd", 32, "gloom_spore", 2, LINT, 48).register();
	}

	/** Belongings put together with whatever they seem to go with. None of it was meant to, and all of it does something. */
	private static void lostProperty() {
		relic("mended_pocket", "Mended Pocket", Rarity.UNCOMMON, 1, 3_000, Items.LEATHER, "&7Sewn shut with a spare button through its fifth hole. Things stay in it.",
			DEFENSE, 4, MAGIC_FIND, 1);
		Costs.of(Recipe.shapeless("mended_pocket", 1), "spare_button", 1, LINT, 24).register();

		relic("matched_pair", "Matched Pair", Rarity.RARE, 2, 8_000, Items.RABBIT_HIDE, "&7The other sock and one of two left mittens. Close enough.",
			HEALTH, 18, DEFENSE, 6);
		Costs.of(Recipe.shapeless("matched_pair", 1), "the_other_sock", 1, "two_left_mittens", 1, LINT, 32).register();

		relic("sun_and_shade", "Sun and Shade", Rarity.RARE, 2, 8_000, Items.CLOCK, "&7An umbrella handle and a sundial that reads in the dark. The weather is always the other one.",
			SPEED, 4, HEALTH_REGEN, 2);
		Costs.of(Recipe.shapeless("sun_and_shade", 1), "umbrella_handle", 1, "pocket_sundial", 1, LINT, 32).register();

		relic("tea_for_none", "Tea for None", Rarity.RARE, 2, 8_000, Items.GLASS_BOTTLE, "&7A left-handed teaspoon and a bottle with a reply in it. The reply is about the tea.",
			INTELLIGENCE, 12, HEALTH_REGEN, 2);
		Costs.of(Recipe.shapeless("tea_for_none", 1), "left_handed_teaspoon", 1, "bottle_with_a_reply", 1, LINT, 32).register();

		relic("door_kit", "Door Kit", Rarity.EPIC, 3, 22_000, Items.GOLD_NUGGET, "&7A doorknob and a key that fits it. All it lacks is the door.",
			SPEED, 2, MAGIC_FIND, 2);
		Costs.of(Recipe.shapeless("door_kit", 1), "doorknob", 1, "key_to_here", 1, LINT, 64).register();

		relic("fare_home", "Fare Home", Rarity.EPIC, 3, 22_000, Items.PAPER, "&7A return ticket and the wrong change to pay for it. No machine on site takes either.",
			INTELLIGENCE, 20, MAGIC_FIND, 2);
		Costs.of(Recipe.shapeless("fare_home", 1), "return_ticket", 1, "wrong_change", 1, LINT, 64).register();

		relic("long_night_kit", "Long Night Kit", Rarity.EPIC, 3, 22_000, Items.GLOWSTONE_DUST, "&7A warm matchbook, a marker that points at you and a lantern of dusk. For being found by.",
			STRENGTH, 10, CRIT_DAMAGE, 10);
		Costs.of(Recipe.shapeless("long_night_kit", 1), "warm_matchbook", 1, "trail_marker", 1, "lantern_of_dusk", 1, LINT, 64).register();

		relic("lost_property_box", "Lost Property Box", Rarity.LEGENDARY, 4, 150_000, Items.BUNDLE,
			"&7One of everything that came through and was never claimed. The label has your name on it, in a hand you do not know.",
			HEALTH, 30, DEFENSE, 12, STRENGTH, 10, INTELLIGENCE, 15, MAGIC_FIND, 4);
		Costs.of(Recipe.shapeless("lost_property_box", 1), "doorknob", 1, "the_other_sock", 1, "spare_button", 1, "return_ticket", 1, "key_to_here", 1,
			"umbrella_handle", 1, "wrong_change", 1, "left_handed_teaspoon", 1, LINT, 64).register();
	}

	private static void drop(String id, String name, Rarity rarity, long sell, Look look, String lore) {
		CustomItem.of(id, name, ItemKind.MATERIAL, rarity)
			.look(look.model("flat/" + id))
			.lore(lore)
			.source(Source.MOB_DROP).sell(sell).register();
	}

	private static void relic(String id, String name, Rarity rarity, int tier, long sell, Item base, String lore, Object... stats) {
		CustomItem.of(id, name, ItemKind.RELIC, rarity)
			.look(Look.of(base).glint().model("flat/" + id))
			.stats(stats)
			.lore(lore)
			.tier(tier).source(Source.CRAFTED).sell(sell).register();
	}

	private static void gear(String id, String name, ItemKind kind, Rarity rarity, Item base, int tier, long sell, String lore, Object... stats) {
		CustomItem.of(id, name, kind, rarity)
			.look(Look.of(base).model("flat/" + id))
			.stats(stats)
			.lore(lore)
			.tier(tier).source(Source.CRAFTED).sell(sell).register();
	}
}
