package com.civilcraft.assistant;

import com.civilcraft.mobs.MobProfile;
import com.civilcraft.mobs.MobTiers;
import com.civilcraft.mobs.Mobs;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;

/**
 * M.I.C.A's field dossier and spotter lines for mobs. She points out any real threat in front of the player,
 * not only creepers, and gives a brief field report the first time a player encounters each mob type.
 */
final class MobGuide {
	record Entry(String id, String name, int priority, boolean urgent, List<String> callouts, String firstMeet) {
	}

	private static final Map<String, Entry> ENTRIES = new LinkedHashMap<>();

	static {
		add("creeper", "Creeper", 95, true,
			List.of("Creeper! On your {side}, right there.", "{name}, creeper on your {side}! Keep distance."),
			"First Creeper sighting! They rush quietly and their blast punches right through armor. Hit, step back and keep the Blast Cores they drop.");
		add("warden", "Warden", 100, true,
			List.of("Warden on your {side}! Crouch and stay quiet, {name}!", "Do not make a sound! Warden ahead on your {side}."),
			"That is a Warden! It tracks sound and vibrations and hits harder than almost anything alive. Crouch, stay silent or slip away until you have top-tier gear.");
		add("wither", "Wither", 100, true,
			List.of("Wither ahead on your {side}! Stay moving, {name}."),
			"A Wither! Its skulls inflict Wither and shred cover. Bring ranged damage, strong healing and plenty of room to dodge.");
		add("ender_dragon", "Ender Dragon", 100, true,
			List.of("The Dragon is banking on your {side}!"),
			"The Ender Dragon! Break the crystals on the obsidian towers first so it stops healing, then punish it when it perches.");
		add("ravager", "Ravager", 92, true,
			List.of("Ravager on your {side}! Don't take that charge head on.", "Heavy Ravager coming from your {side}, {name}!"),
			"First Ravager! Massive health, fierce knockback and a roar that punishes shields. Kite it with range or strafe its charge. Drops Raider Steel.");
		add("evoker", "Evoker", 90, true,
			List.of("Evoker on your {side}! Watch the floor for fangs.", "Evoker casting on your {side}, {name}! Focus it down."),
			"That's an Evoker! It snaps ground fangs under your feet and summons flying Vexes. Rush it first before it fills the air. Drops Spectral Dust and Raider Steel.");
		add("vindicator", "Vindicator", 88, true,
			List.of("Vindicator with an axe on your {side}! Don't let it close in.", "Watch out, {name}! Vindicator rushing from your {side}."),
			"First Vindicator! Fast sprint speed and its axe cleaves right through defense. Keep it slowed or knocked back. Drops Raider Steel for Bulwark armor.");
		add("witch", "Witch", 86, true,
			List.of("Witch on your {side}! Expect poison potions.", "{name}, a Witch on your {side}. Burst her down before she heals."),
			"A Witch! She throws slowness, poison and harming potions and drinks healing when low. Close in and burst her down fast. Drops Spectral Dust.");
		add("piglin_brute", "Piglin Brute", 92, true,
			List.of("Piglin Brute on your {side}! Gold armor won't calm that one.", "Careful, {name}! Piglin Brute coming from your {side}."),
			"First Piglin Brute! Unlike regular Piglins, gold will not stop it and its axe hits through heavy armor. Fight it with range or strong crowd control. Drops Raider Steel.");
		add("elder_guardian", "Elder Guardian", 92, true,
			List.of("Elder Guardian on your {side}! Break line of sight when the beam charges."),
			"An Elder Guardian! It curses your mining speed and fires a heavy laser beam. Break line of sight behind pillars to cancel its beam. Drops Abyssal Scales.");
		add("guardian", "Guardian", 82, true,
			List.of("Guardian on your {side}! Break its beam behind cover."),
			"First Guardian! Its spikes hurt when extended and its laser locks on if you stay in sight. Duck behind a block to reset the beam. Drops Abyssal Scales.");
		add("blaze", "Blaze", 84, true,
			List.of("Blaze hovering on your {side}! Watch the fireballs.", "{name}, Blaze on your {side}. Duck behind cover between bursts."),
			"First Blaze! It hovers and fires triple flame bursts that ignite you. Strafe or use cover between volleys. Drops Ember Cinder for Cinder Halberds and charms.");
		add("ghast", "Ghast", 84, true,
			List.of("Ghast up on your {side}! Knock the fireball right back.", "Eyes up, {name}! Ghast drifting on your {side}."),
			"A Ghast! Listen for its cry and bat its fireballs straight back or drop it with a bow. Drops Ember Cinder and Blast Cores.");
		add("wither_skeleton", "Wither Skeleton", 86, true,
			List.of("Wither Skeleton on your {side}! Don't let it tag you.", "Tall one on your {side}, {name}! Wither Skeleton."),
			"First Wither Skeleton! Fast melee swings that inflict Wither and pierce armor. Watch your health bar closely. Drops Withered Hearts and Tainted Marrow.");
		add("breeze", "Breeze", 82, true,
			List.of("Breeze leaping on your {side}! Arrows bounce off it, go melee."),
			"A Breeze! It bounces around firing wind charges and deflects arrows. Close in with melee or a spear. Drops Storm Cores for Stormcaller Staves and Hookshots.");
		add("phantom", "Phantom", 80, true,
			List.of("Phantom diving from your {side}! Eyes up, {name}.", "Something in the sky on your {side}! Phantom coming down."),
			"First Phantom! They swoop down at night when you skip sleep. Time a hit as it dives or shoot it mid-climb. Drops Spectral Dust and membranes for Skyglider Cloaks.");
		add("enderman", "Enderman", 78, true,
			List.of("Enderman on your {side}. Keep your eyes down unless you want a fight.", "{name}, Enderman on your {side}. Don't stare straight at it."),
			"First Enderman! Tall, fast and teleports behind you if you lock eyes. Stand under a two-block ceiling if it rushes you. Drops Void Sinew for Riftstep Blades.");
		add("cave_spider", "Cave Spider", 80, true,
			List.of("Cave Spider on your {side}! Tiny and venomous.", "Watch your ankles, {name}! Cave Spider on your {side}."),
			"A Cave Spider! Small enough to slip through one-block gaps and its bite poisons you. Keep torches down and clear webs. Drops Chitin Plate and Apex Fangs.");
		add("skeleton", "Skeleton", 72, false,
			List.of("Skeleton drawing a bow on your {side}!", "{name}, Skeleton on your {side}. Strafe the arrows."),
			"First Skeleton! Keeps its distance and chips you with arrows. Strafe sideways to dodge or rush it with a shield or spear. Drops Tainted Marrow and Spectral Dust.");
		add("stray", "Stray", 76, false,
			List.of("Stray archer on your {side}! Those arrows slow you down."),
			"A Stray! Like a Skeleton, except its arrows inflict Slowness so it can kite you. Close the gap fast. Drops Frost Shards and Tainted Marrow.");
		add("bogged", "Bogged", 76, false,
			List.of("Bogged archer on your {side}! Watch out for poison arrows."),
			"A Bogged! A swamp skeleton that fires poison arrows. Rush it down or use cover while closing in. Drops Tainted Marrow and Frost Shards.");
		add("pillager", "Pillager", 75, false,
			List.of("Pillager with a crossbow on your {side}!", "{name}, Pillager lining up a shot on your {side}."),
			"First Pillager! Fires fast crossbow bolts and often patrols in groups. Sidestep the bolt and punish the reload. Drops Raider Steel.");
		add("drowned", "Drowned", 70, false,
			List.of("Drowned on your {side}! Check if it's carrying a trident."),
			"First Drowned! Much quicker in water than on land, and trident carriers hit hard from range. Fight them on dry ground when you can. Drops Frost Shards and Tainted Marrow.");
		add("spider", "Spider", 66, false,
			List.of("Spider on your {side}! Watch for the lunge.", "{name}, Spider climbing in on your {side}."),
			"First Spider! Fast leaper that climbs walls and turns hostile in the dark. Drops Chitin Plate for Grappling Hooks, Stride Boots and Chitin Brawler armor.");
		add("zombie", "Zombie", 60, false,
			List.of("Zombie shambling in on your {side}.", "{name}, Zombie ahead on your {side}."),
			"First Zombie! Slow alone and dangerous in packs. Higher-level ones hit harder than you expect. Drops Tainted Marrow for Marrow Spears.");
		add("husk", "Husk", 64, false,
			List.of("Husk on your {side}! Those don't burn in sunlight."),
			"A Husk! Desert undead that ignore sunlight and hit heavy. Drops Tainted Marrow and Ember Cinder.");
		add("zombie_villager", "Zombie Villager", 60, false,
			List.of("Zombie Villager on your {side}."),
			"A Zombie Villager! Fights like a regular Zombie, or can be cured with Weakness and a Golden Apple if you want a villager. Drops Tainted Marrow.");
		add("slime", "Slime", 58, false,
			List.of("Slime bouncing in on your {side}!"),
			"First Slime! Large ones split into smaller slimes when killed. Great for early Combat XP and crafting Slime gear or Slime Spawners.");
		add("magma_cube", "Magma Cube", 72, false,
			List.of("Magma Cube jumping on your {side}! Hits harder than a Slime."),
			"A Magma Cube! Jumps high, shrugs off fire and splits on death with heavy contact damage. Drops Ember Cinder.");
		add("hoglin", "Hoglin", 78, true,
			List.of("Hoglin charging from your {side}! Watch the toss."),
			"First Hoglin! Launches you skyward if it connects. Keep knockback handy or drop warped fungus to scare it off. Drops Apex Fangs.");
		add("zoglin", "Zoglin", 80, true,
			List.of("Zoglin on your {side}! It attacks everything in sight."),
			"A Zoglin! Relentless undead hog that charges anything nearby with heavy knockback. Drops Tainted Marrow and Apex Fangs.");
		add("piglin", "Piglin", 68, false,
			List.of("Piglin on your {side}. Wearing a piece of gold keeps them calm."),
			"First Piglin! Hostile unless you wear at least one piece of gold armor, and willing to barter gold ingots. Drops Raider Steel when fought.");
		add("zombified_piglin", "Zombified Piglin", 64, false,
			List.of("Zombified Piglin on your {side}. Leave it be unless you want the whole pack."),
			"A Zombified Piglin! Peaceful until provoked, then every nearby one rushes you at once. Drops Tainted Marrow and Raider Steel.");
		add("shulker", "Shulker", 80, true,
			List.of("Shulker peeking on your {side}! Bat the glowing bullet away."),
			"First Shulker! Fires homing bullets that float you into the air. Strike the bullet mid-air or hit the Shulker when its shell opens. Drops Void Sinew.");
		add("silverfish", "Silverfish", 55, false,
			List.of("Silverfish underfoot on your {side}! Don't let it wake the stone."),
			"First Silverfish! Tiny, quick and injuring one without killing it fast can wake nearby infested stone. Drops Chitin Plate.");
		add("vex", "Vex", 84, true,
			List.of("Vex swooping through the wall on your {side}!"),
			"A Vex! Summoned by Evokers, phases straight through solid blocks and swings an iron sword. Clear the Evoker first or cut the Vex down mid-charge.");
		add("creaking", "Creaking", 82, true,
			List.of("Creaking on your {side}! Keep eyes on it and look for its heart in the trees."),
			"A Creaking! Freezes when you look directly at it and shrugs off normal hits. Follow its particles to break the Creaking Heart hidden in the pale oak.");
		add("endermite", "Endermite", 54, false,
			List.of("Endermite skittering on your {side}!"),
			"An Endermite! Small void pest that sometimes pops out of Ender Pearls. Quick to squash and drops Void Sinew.");
	}

	private MobGuide() {
	}

	private static void add(String id, String name, int priority, boolean urgent, List<String> callouts, String firstMeet) {
		ENTRIES.put(id, new Entry(id, name, priority, urgent, callouts, firstMeet));
	}

	static String typeId(LivingEntity mob) {
		return BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).getPath();
	}

	static Entry entry(String id) {
		return ENTRIES.get(id);
	}

	/** True when M.I.C.A should spot or introduce this mob. Covers all hostile mobs plus neutral threats and tiered/custom mobs. */
	static boolean isSpotWorthy(LivingEntity mob) {
		if (!mob.isAlive() || mob.isRemoved()) {
			return false;
		}
		MobProfile profile = Mobs.storedProfile(mob);
		if (profile != null && (profile.tier() > 0 || profile.typeId() != null)) {
			return true;
		}
		EntityType<?> type = mob.getType();
		return mob instanceof Enemy
			|| type == EntityTypes.ENDERMAN
			|| type == EntityTypes.WARDEN
			|| type == EntityTypes.PIGLIN
			|| type == EntityTypes.ZOMBIFIED_PIGLIN;
	}

	/** Threat priority for picking which mob in view M.I.C.A calls out first. */
	static int priority(LivingEntity mob) {
		Entry entry = ENTRIES.get(typeId(mob));
		int base = entry != null ? entry.priority : 55;
		MobProfile profile = Mobs.storedProfile(mob);
		if (profile != null) {
			if (profile.typeId() != null) {
				base += 45;
			} else if (profile.tier() > 0) {
				base += 12 + profile.tier() * 4;
			}
			if (profile.level() >= 15) {
				base += 6;
			}
		}
		return base;
	}

	static boolean isUrgent(LivingEntity mob) {
		MobProfile profile = Mobs.storedProfile(mob);
		if (profile != null && (profile.tier() > 0 || profile.typeId() != null)) {
			return true;
		}
		Entry entry = ENTRIES.get(typeId(mob));
		return entry != null && entry.urgent;
	}

	/** First-time encounter field info for this mob type. */
	static String firstMeetLine(LivingEntity mob, String playerName, String side) {
		String id = typeId(mob);
		Entry entry = ENTRIES.get(id);
		MobProfile profile = Mobs.storedProfile(mob);
		String tierNote = "";
		if (profile != null && profile.typeId() != null) {
			tierNote = " And this one is a special specimen, so stay sharp!";
		} else if (profile != null && profile.tier() > 0) {
			tierNote = " Heads up: this one is " + MobTiers.tier(profile.tier()).name() + " (Tier " + profile.tier() + "), so it hits harder and drops Feral Crystals too.";
		}
		if (entry != null) {
			return entry.firstMeet + tierNote;
		}
		String label = Mobs.plainName(mob);
		int level = profile != null ? profile.level() : 1;
		return "New sighting on your " + side + ", " + playerName + ": " + Surroundings.counted(label.toLowerCase(Locale.ROOT), 1)
			+ " (Lv." + level + "). Watch its attack pattern and grab any wild drops it leaves behind." + tierNote;
	}

	/** Ongoing directional spotter callout for any notable mob. */
	static String calloutLine(LivingEntity mob, String playerName, String side, int pick) {
		MobProfile profile = Mobs.storedProfile(mob);
		String label = Mobs.plainName(mob);
		if (profile != null && profile.typeId() != null) {
			return "Heavy specimen ahead on your " + side + ", " + playerName + "! " + label + " is right there.";
		}
		if (profile != null && profile.tier() > 0) {
			String tierName = MobTiers.tier(profile.tier()).name();
			return tierName + " " + label + " (Tier " + profile.tier() + ") on your " + side + ", " + playerName + "! Watch the heavy hits.";
		}
		Entry entry = ENTRIES.get(typeId(mob));
		if (entry != null && !entry.callouts.isEmpty()) {
			String raw = entry.callouts.get(Math.floorMod(pick, entry.callouts.size()));
			return raw.replace("{name}", playerName).replace("{side}", side);
		}
		return label + " on your " + side + ", " + playerName + "!";
	}
}
