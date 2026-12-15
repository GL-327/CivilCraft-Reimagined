package com.civilcraft.assistant;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.player.Profiles;
import com.civilcraft.items.CustomItem;
import com.civilcraft.items.CustomItems;
import com.civilcraft.items.ItemKind;
import com.civilcraft.level.PlayerLevels;
import com.civilcraft.mobs.Danger;
import com.civilcraft.skills.Skill;
import com.civilcraft.skills.SkillAbility;
import com.civilcraft.skills.Skills;
import com.civilcraft.world.boss.WorldEvents;
import com.civilcraft.world.rift.Rifts;
import com.civilcraft.world.tunnel.Tunnel;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * M.I.C.A as a proactive passive guide. Without the player needing to ask her, she:
 * 1) Briefs them the first time they encounter each mob type (danger, fighting tips and wild drops).
 * 2) Points out notable nearby mobs in view (not only creepers) and runs to that side of the screen.
 * 3) Offers timely, one-time field guidance as the player naturally explores skills, gear, quests,
 *    the market, travel, events and automation.
 */
final class FieldGuide {
	private static final int MOB_SCAN_TICKS = 20;
	private static final int GUIDE_SCAN_TICKS = 80;
	private static final double SPOT_RANGE = 18.0;
	private static final double SPOT_COS = 0.45;
	/** Minimum gap between two first-encounter briefs so entering a room of new mobs introduces them calmly. */
	private static final long FIRST_MEET_GAP = 12 * 20;
	/** Gap between general threat callouts vs urgent threat callouts. */
	private static final long CALLOUT_GAP = 35 * 20;
	private static final long URGENT_CALLOUT_GAP = 22 * 20;
	/** Gap between passive guide tips so she feels attentive without nagging. */
	private static final long GUIDE_GAP = 75 * 20;

	private static final Set<String> WILD_DROP_IDS = Set.of(
		"tainted_marrow", "chitin_plate", "spectral_dust", "ember_cinder", "void_sinew",
		"frost_shard", "blast_core", "raider_steel", "abyssal_scale", "withered_heart",
		"storm_core", "apex_fang", "primal_ichor", "feral_crystal");

	private static final Map<UUID, Long> LAST_FIRST_MEET = new HashMap<>();
	private static final Map<UUID, Long> LAST_CALLOUT = new HashMap<>();
	private static final Map<UUID, Long> LAST_GUIDE = new HashMap<>();
	private static final Map<UUID, Long> JOINED_AT = new HashMap<>();

	private FieldGuide() {
	}

	static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			Tasks.every(MOB_SCAN_TICKS, FieldGuide::scanMobs);
			Tasks.every(GUIDE_SCAN_TICKS, FieldGuide::scanGuide);
		});
		ServerPlayerEvents.JOIN.register(player -> JOINED_AT.put(player.getUUID(), Tasks.tick()));
		ServerPlayerEvents.LEAVE.register(player -> JOINED_AT.remove(player.getUUID()));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			LAST_FIRST_MEET.clear();
			LAST_CALLOUT.clear();
			LAST_GUIDE.clear();
			JOINED_AT.clear();
		});
	}

	private static boolean canSpeak(ServerPlayer player) {
		return Rest.awake(player)
			&& player.isAlive()
			&& !player.isCreative()
			&& !player.isSpectator()
			&& Tips.enabled(player)
			&& !Reboot.active(player)
			&& !Assistant.silenced(player);
	}

	private static void scanMobs() {
		long now = Tasks.tick();
		for (ServerPlayer player : Tasks.server().getPlayerList().getPlayers()) {
			if (!canSpeak(player)) {
				continue;
			}
			spotMobs(player, now);
		}
	}

	private static void spotMobs(ServerPlayer player, long now) {
		UUID who = player.getUUID();
		AssistantData data = Profiles.of(player).get(Assistant.DATA);
		if (!data.chatty) {
			return;
		}
		Vec3 eye = player.getEyePosition();
		Vec3 look = player.getViewVector(1);
		LivingEntity firstNew = null;
		int bestNewPrio = Integer.MIN_VALUE;
		LivingEntity bestThreat = null;
		int bestThreatPrio = Integer.MIN_VALUE;
		double bestThreatDist = Double.MAX_VALUE;
		boolean sawPassive = false;

		for (LivingEntity mob : player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(SPOT_RANGE),
			LivingEntity::isAlive)) {
			if (mob == player || mob instanceof ServerPlayer) {
				continue;
			}
			Vec3 to = mob.getEyePosition().subtract(eye);
			double dist = to.length();
			if (dist < 0.5 || dist > SPOT_RANGE || to.normalize().dot(look) < SPOT_COS || !player.hasLineOfSight(mob)) {
				continue;
			}
			if (MobGuide.isSpotWorthy(mob)) {
				String typeId = MobGuide.typeId(mob);
				int prio = MobGuide.priority(mob);
				if (!data.seenMobs.contains(typeId) && prio > bestNewPrio) {
					bestNewPrio = prio;
					firstNew = mob;
				}
				if (prio > bestThreatPrio || (prio == bestThreatPrio && dist < bestThreatDist)) {
					bestThreatPrio = prio;
					bestThreatDist = dist;
					bestThreat = mob;
				}
			} else if (mob instanceof Animal && dist <= 10.0) {
				sawPassive = true;
			}
		}

		// 1. First-time encounter dossier takes top priority.
		if (firstNew != null && Worry.rested(now, LAST_FIRST_MEET.get(who), FIRST_MEET_GAP)) {
			String typeId = MobGuide.typeId(firstNew);
			data.seenMobs.add(typeId);
			Profiles.of(player).markDirty();
			LAST_FIRST_MEET.put(who, now);
			LAST_CALLOUT.put(who, now);
			boolean right = isRight(player, firstNew);
			Stage.pointToward(player, firstNew);
			String msg = MobGuide.firstMeetLine(firstNew, player.getPlainTextName(), right ? "right" : "left");
			Direction dir = MobGuide.isUrgent(firstNew)
				? Direction.of("surprised", "guard", null, "exclaim", Direction.Place.OUT)
				: Direction.of("smile", "cheek", null, "note", Direction.Place.OUT);
			Assistant.say(player, msg, dir);
			return;
		}

		// 2. First passive animal tip for brand-new players (so they know passives give Combat XP).
		if (sawPassive && !data.seenMobs.contains("passive_animal")
			&& Skills.level(player, Skill.COMBAT) <= 2
			&& Worry.rested(now, LAST_FIRST_MEET.get(who), FIRST_MEET_GAP)) {
			data.seenMobs.add("passive_animal");
			Profiles.of(player).markDirty();
			LAST_FIRST_MEET.put(who, now);
			Assistant.say(player, "Good to know, " + player.getPlainTextName()
				+ ": passive mobs like cows, pigs and sheep also give early Combat XP if you want safe starter levels.",
				Direction.of("smile", "wave", null, null, Direction.Place.OUT));
			return;
		}

		// 3. Active spotter callout for ANY notable mob in view (not only creepers!).
		if (bestThreat != null) {
			long gap = MobGuide.isUrgent(bestThreat) ? URGENT_CALLOUT_GAP : CALLOUT_GAP;
			if (Worry.rested(now, LAST_CALLOUT.get(who), gap)) {
				LAST_CALLOUT.put(who, now);
				boolean right = isRight(player, bestThreat);
				Stage.pointToward(player, bestThreat);
				int pick = Worry.fresh(who, "callout_" + MobGuide.typeId(bestThreat), 4);
				String msg = MobGuide.calloutLine(bestThreat, player.getPlainTextName(), right ? "right" : "left", pick);
				Direction dir = MobGuide.isUrgent(bestThreat)
					? Direction.of("surprised", "guard", null, "exclaim", Direction.Place.OUT)
					: Direction.of("worried", "chest", null, "exclaim", Direction.Place.OUT);
				Assistant.say(player, msg, dir);
			}
		}
	}

	private static void scanGuide() {
		long now = Tasks.tick();
		for (ServerPlayer player : Tasks.server().getPlayerList().getPlayers()) {
			if (!canSpeak(player) || Tunnel.isCopy(player.level())) {
				continue;
			}
			guideOne(player, now);
		}
	}

	private static void guideOne(ServerPlayer player, long now) {
		UUID who = player.getUUID();
		if (!Worry.rested(now, LAST_GUIDE.get(who), GUIDE_GAP)) {
			return;
		}
		AssistantData data = Profiles.of(player).get(Assistant.DATA);
		if (!data.chatty) {
			return;
		}
		long joined = JOINED_AT.getOrDefault(who, 0L);
		if (now - joined < 20 * 15) {
			return;
		}
		ServerLevel level = player.level();
		BlockPos pos = player.blockPosition();
		String name = player.getPlainTextName();

		// 1. Passive orientation note early on without needing /ai.
		if (!data.seen.contains("guide_start")) {
			deliver(player, data, "guide_start",
				"I'll keep an eye out for you automatically, " + name
					+ ". Start unlocking custom recipes in /research, inspect all custom & vanilla enchants in /ce and check /quests and /sidequests for extra progression.",
				Direction.of("happy", "wave", null, "note", Direction.Place.OUT));
			return;
		}

		// 2. Skill Tree Ability unlocked (Level 5+) and not chosen yet.
		if (!data.seen.contains("guide_skill_ability") && SkillAbility.chosen(player) == null) {
			for (Skill skill : Skill.values()) {
				SkillAbility ability = SkillAbility.forSkill(skill);
				if (ability != null && Skills.level(player, skill) >= ability.unlockLevel) {
					deliver(player, data, "guide_skill_ability",
						"You unlocked a Skill Tree Ability in " + skill.displayName + ", " + name
							+ "! Open /skills to pick your specialization. You can only carry one Skill Tree Ability at a time, so pick what fits your style.",
						Direction.of("happy", "cheer", "hop", "exclaim", Direction.Place.OUT));
					return;
				}
			}
		}

		// 3. Holding a Relic in normal inventory -> point out /bag.
		if (!data.seen.contains("guide_relic_bag")) {
			for (ItemStack stack : player.getInventory().getNonEquipmentItems()) {
				CustomItem ci = stack.isEmpty() ? null : CustomItems.of(stack);
				if (ci != null && ci.kind() == ItemKind.RELIC) {
					deliver(player, data, "guide_relic_bag",
						"That " + ci.name() + " is a Relic! Right-click it or open /bag to store it in your Accessory Bag so its stats stay active without using bag slots.",
						Direction.of("smile", "cheek", null, "note", Direction.Place.OUT));
					return;
				}
			}
		}

		// 4. Holding one of the wild mob drops -> explain crafting & armor specialties.
		if (!data.seen.contains("guide_wild_gear")) {
			for (ItemStack stack : player.getInventory().getNonEquipmentItems()) {
				String id = CustomItems.idOf(stack);
				if (id != null && WILD_DROP_IDS.contains(id)) {
					deliver(player, data, "guide_wild_gear",
						"Nice drop! Wild materials like that craft specialty armor, spears, Grappling Hooks, Stride Boots, Minions and Spawners. Check /recipes to see what you can make.",
						Direction.of("happy", "cheer", null, "note", Direction.Place.OUT));
					return;
				}
			}
		}

		// 5. Inventory nearly full -> introduce /backpack.
		if (!data.seen.contains("guide_echest")) {
			int empty = 0;
			for (ItemStack stack : player.getInventory().getNonEquipmentItems()) {
				if (stack.isEmpty()) {
					empty++;
				}
			}
			if (empty <= 3) {
				deliver(player, data, "guide_echest",
					"Your pockets are almost full, " + name + "! Your backpack holds up to 9 pages, open it anytime with /backpack.",
					Direction.of("smile", "hips", null, null, Direction.Place.OUT));
				return;
			}
		}

		// 6. Active World Boss or nearby Rift -> point out /minimap.
		if (!data.seen.contains("guide_minimap_event")
			&& (WorldEvents.currentActive() != null || Rifts.nearestTo(player) != null)) {
			deliver(player, data, "guide_minimap_event",
				"There is a live world event up right now! Open /minimap to see Bosses, Rifts, settlements and Waystones marked on the map.",
				Direction.of("surprised", "wave", null, "exclaim", Direction.Place.OUT));
			return;
		}

		// 7. Far from spawn -> introduce /spawn, /warp and Field Waystones.
		if (!data.seen.contains("guide_travel") && Danger.distance(level, pos) >= 350) {
			deliver(player, data, "guide_travel",
				"You've wandered a good ways out! Use /spawn to return to the Capitol, /warp for fast travel or craft a Field Waystone to anchor your own travel point.",
				Direction.of("smile", "wave", null, null, Direction.Place.OUT));
			return;
		}

		// 8. Entering Ring 1+ -> remind about unified /market discovery & stack unlock + enchants.
		int ring = Danger.ring(Danger.distance(level, pos)).index();
		if (!data.seen.contains("guide_enchants") && ring >= 1) {
			deliver(player, data, "guide_enchants",
				"Quick gear tip for Ring " + ring + ": vanilla items never lose durability here, and enchants like Sharpness and Protection directly buff your base stats. Even iron and stone gear carry unique passives.",
				Direction.of("smile", "cheek", null, "note", Direction.Place.OUT));
			return;
		}

		// 9. Daily Quests & Sidequests reminder once they start gaining XP.
		if (!data.seen.contains("guide_quests")) {
			boolean anyXp = false;
			for (Skill skill : Skill.values()) {
				if (Skills.xp(player, skill) >= 25) {
					anyXp = true;
					break;
				}
			}
			if (anyXp) {
				deliver(player, data, "guide_quests",
					"Want faster skill progress? Check /quests or visit the Quest NPCs in the Capitol for Skill XP tasks, and /sidequests for permanent stat buffs like Mining Speed and Health.",
					Direction.of("happy", "wave", null, "note", Direction.Place.OUT));
				return;
			}
		}

		// 10. Unified /market and Supply Lines tip.
		if (!data.seen.contains("guide_market") && PlayerLevels.level(player) >= 2) {
			deliver(player, data, "guide_market",
				"The Shop and Bazaar are combined under /market. You can buy an item once you've found or crafted one. What the stores only buy, a Supply Line in the research tree opens for good.",
				Direction.of("smile", "hips", null, null, Direction.Place.OUT));
			return;
		}

		// 11. Automation (Minions & Spawners) tip once File Level >= 5.
		if (!data.seen.contains("guide_automation") && PlayerLevels.level(player) >= 5) {
			deliver(player, data, "guide_automation",
				"Ready to automate some XP and materials? Look up Minions and Containment Spawners in /recipes. Minions even keep working while you're offline!",
				Direction.of("happy", "cheer", null, "note", Direction.Place.OUT));
		}
	}

	private static void deliver(ServerPlayer player, AssistantData data, String id, String text, Direction direction) {
		if (data.seen.add(id)) {
			Profiles.of(player).markDirty();
			LAST_GUIDE.put(player.getUUID(), Tasks.tick());
			Assistant.say(player, text, direction);
		}
	}

	static boolean isRight(ServerPlayer player, LivingEntity target) {
		double radians = Math.toRadians(player.getYRot());
		Vec3 to = target.position().subtract(player.position());
		return -to.x * Math.cos(radians) - to.z * Math.sin(radians) > 0;
	}
}
