package com.civilcraft.mobs.look;

/**
 * Which look each custom mob type wears, and the types that keep the vanilla one on purpose. The art is made by
 * {@code tools/mob_looks.py} and {@code tools/mob_looks_*.py}; a name here is the name of a function there. A shell raised or
 * zoomed here must match the lift and zoom the shell was drawn with.
 */
final class Looks {
	private Looks() {
	}

	static void register() {
		miscopies();
		nether();
		end();
		rift();
		wild();
		hosts();
		keeps();
	}

	/** The eight miscopied creatures and the Shadow. */
	private static void miscopies() {
		MobLook.add("leveller", Look.shell("leveller").raised(1.0).forSize(3));
		MobLook.add("plumb", Look.shell("plumb"));
		MobLook.add("tidewalker", Look.suit("tidewalker").withHead().withShell("tidewalker"));
		MobLook.add("two_shadow", Look.suit("two_shadow").withHead().withShell("two_shadow"));
		MobLook.add("two_shadow_shadow", Look.suit("shadow"));
		MobLook.add("kept_light", Look.suit("kept_light").withHead());
		MobLook.add("stacked", Look.suit("stacked").withHead());
		MobLook.add("bellwether", Look.shell("bellwether"));
		MobLook.add("greyback", Look.wolf("greyback"));
	}

	/** The marked mobs of the End and the Voidwright. */
	private static void end() {
		MobLook.add("end_gapwalker", Look.shell("gapwalker").raised(1.0));
		MobLook.add("end_lampbearer", Look.shell("lampbearer").raised(0.5));
		MobLook.add("end_threadmite", Look.shell("threadmite"));
		MobLook.add("end_voidwright", Look.shell("voidwright").raised(1.25));
	}

	/** The marked mobs of the Nether and the Stoker. */
	private static void nether() {
		MobLook.add("nether_ash_marshal", Look.suit("ash_marshal").withHead());
		MobLook.add("nether_slag_heart", Look.shell("slag_heart").forSize(2));
		MobLook.add("nether_razorback", Look.shell("razorback"));
		MobLook.add("nether_pyre_ghast", Look.shell("pyre_ghast").raised(1.0).zoomed(2));
		MobLook.add("nether_warp_stalker", Look.shell("warp_stalker").raised(1.0));
		MobLook.add("nether_soul_archer", Look.suit("soul_archer").withHead());
		MobLook.add("nether_enforcer", Look.suit("enforcer").withHead());
		MobLook.add("nether_kiln_blaze", Look.shell("kiln_blaze").raised(1.0));
		MobLook.add("nether_stoker", Look.shell("stoker").raised(1.0));
	}

	/** Wave mobs, ground creatures, the guardians of every tier, the totem and the slayer's anchor and mirror. */
	private static void rift() {
		MobLook.add("rift_dune_archer", Look.suit("dune_archer").withHead());
		MobLook.add("rift_sand_vex", Look.shell("sand_vex").zoomed(0.6));
		MobLook.add("rift_trident_drowned", Look.suit("wrack_drowned").withHead());
		MobLook.add("rift_tide_guardian", Look.shell("tide_guardian"));
		MobLook.add("rift_wrack_crab", Look.shell("wrack_crab"));
		MobLook.add("rift_blaze", Look.shell("cinder_blaze").raised(1.0));
		MobLook.add("rift_magma_cube", Look.shell("cinder_cube").forSize(2));
		MobLook.add("rift_burning_husk", Look.suit("burning_husk").withHead());
		MobLook.add("rift_witch", Look.shell("fen_witch").raised(1.0));
		MobLook.add("rift_bogged", Look.suit("fen_bogged").withHead());
		MobLook.add("rift_mire_slime", Look.shell("mire_slime").forSize(2));
		MobLook.add("rift_leafbound", Look.suit("leafbound").withHead());
		MobLook.add("rift_rimebound", Look.suit("rimebound").withHead());
		MobLook.add("rift_sand_husk", Look.suit("sand_husk"));
		MobLook.add("rift_stray", Look.suit("rime_stray").withHead());
		MobLook.add("rift_thorn_spider", Look.shell("thorn_spider"));
		MobLook.add("rift_polar_bear", Look.shell("frost_bear"));
		MobLook.add("rift_wild_wolf", Look.wolf("wild_wolf"));
		MobLook.add("rift_curse_totem", Look.shell("curse_totem").raised(2.0));
		MobLook.add("rift_anchor", Look.suit("rift_anchor").withHead());
		MobLook.add("rift_mirror", Look.shell("rift_mirror").raised(1.0));
		MobLook.addPrefix("rift_guardian_rimefrost_", Look.suit("hoarfrost_matron").withHead());
		MobLook.addPrefix("rift_guardian_thornwild_", Look.shell("briar_stag").raised(1.0));
		MobLook.addPrefix("rift_guardian_sandglass_", Look.suit("hourkeeper").withHead());
		MobLook.addPrefix("rift_guardian_tidewrack_", Look.suit("brinehulk").withHead());
		MobLook.addPrefix("rift_guardian_scorchland_", Look.shell("cinder_matriarch").raised(1.0));
		MobLook.addPrefix("rift_guardian_gloomfen_", Look.shell("mirelight_crone").raised(1.5));
	}

	/** Sea and lava creatures from fishing and the five hunt quarries. Elder guardians wear shells drawn at the size of a plain guardian. */
	private static void wild() {
		MobLook.add("brine_crawler", Look.shell("brine_crawler"));
		MobLook.add("deepmaw", Look.shell("deepmaw").zoomed(2.35));
		MobLook.add("drowned_leviathan", Look.suit("drowned_leviathan").withHead());
		MobLook.add("hullbreaker", Look.shell("hullbreaker").zoomed(2.35));
		MobLook.add("kelp_strangler", Look.suit("kelp_strangler").withHead());
		MobLook.add("reef_snapper", Look.shell("reef_snapper"));
		MobLook.add("saltspine_eel", Look.shell("saltspine_eel"));
		MobLook.add("tidal_wraith", Look.shell("tidal_wraith").zoomed(0.6));
		MobLook.add("ember_grub", Look.shell("ember_grub").forSize(2));
		MobLook.add("molten_wisp", Look.shell("molten_wisp").raised(1.0));
		MobLook.add("pyre_serpent", Look.shell("pyre_serpent").forSize(2));
		MobLook.add("slagjaw", Look.shell("slagjaw"));
		MobLook.add("slag_titan", Look.shell("slag_titan").raised(1.0));
		MobLook.add("cinderback", Look.shell("cinderback"));
		MobLook.add("thunderhoof", Look.shell("thunderhoof").raised(1.0));
		MobLook.add("bramblemaw", Look.shell("bramblemaw"));
		MobLook.add("gloomstag", Look.shell("gloomstag").raised(1.0));
		MobLook.add("ashback_boar", Look.shell("ashback_boar").raised(1.0));
		MobLook.add("skyreaver", Look.shell("skyreaver"));
	}

	/** Slayer minions of every tier, siege and bandit raiders, the Understudy and the thralls of the Colossus. */
	private static void hosts() {
		MobLook.addPrefix("bone_archer", Look.suit("bone_archer").withHead());
		MobLook.addPrefix("bone_sergeant", Look.suit("bone_sergeant").withHead());
		MobLook.addPrefix("brood_spiderling", Look.shell("brood_spiderling"));
		MobLook.addPrefix("grave_thrall", Look.suit("grave_thrall"));
		MobLook.addPrefix("mire_prince", Look.shell("mire_prince").forSize(2));
		MobLook.addPrefix("piglin_guard", Look.suit("piglin_guard").withHead());
		MobLook.add("siege_captain", Look.suit("siege_captain").withHead());
		MobLook.addPrefix("bandit_captain_", Look.suit("bandit_captain").withHead());
		MobLook.add("siege_warlord", Look.shell("siege_warlord").raised(1.5));
		MobLook.add("battering_ram", Look.shell("battering_ram").raised(1.0));
		MobLook.add("the_understudy", Look.suit("understudy").withHead());
		MobLook.add("stone_thrall", Look.shell("stone_thrall"));
	}

	/** Types that wear nothing on purpose, each with the reason. */
	private static void keeps() {
		String body = "its body is invisible and drawn as displays by its fight";
		for (String id : new String[] {"ashen_wyrm", "wyrm_segment", "gale_tyrant", "storm_totem", "highwater", "second_sun", "stone_colossus",
			"colossus_weak_point", "benchmark"}) {
			MobLook.keep(id, body);
		}
		String bodies = "its fight builds its crown, shield or banner from block displays and the slayer's own props";
		for (String prefix : new String[] {"grave_tyrant", "bone_marshal", "marshal_banner", "gilded_warlord", "tribute_chest", "mire_king", "broodweaver",
			"deepsworn", "riftwalker"}) {
			MobLook.keepPrefix(prefix, bodies);
		}
		MobLook.keep("barrow_brute", "it is the reference test fight, deleted when the real bosses exist");
		MobLook.keepPrefix("tunnel_keeper_", "it is dressed as a copy of the team member with the best gear");
	}
}
