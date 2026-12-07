package com.civilcraft.items.ability.gather;

import static com.civilcraft.stats.Stat.SEA_CREATURE_CHANCE;
import static com.civilcraft.stats.Stat.SPEED;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.text.Txt;
import com.civilcraft.fishing.Angler;
import com.civilcraft.gather.Fishing;
import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.CustomItems;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.items.ability.slayer.PlayerState;
import com.civilcraft.mixin.FishingTimersAccessor;
import com.civilcraft.mobs.Mobs;
import com.civilcraft.skills.Skill;
import com.civilcraft.skills.Skills;
import com.civilcraft.stats.StatMap;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.DamageEvents;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Displays;
import com.civilcraft.vfx.Erupt;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.SceneVfx;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Telegraph;
import com.civilcraft.vfx.Tether;
import com.civilcraft.vfx.Xf;
import eu.pb4.polymer.virtualentity.api.elements.DisplayElement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The fishing line: Clear Water, Call the Tide, Heatproof Line, Eruption, Double Hook and Undertow. */
public final class FishAbilities {
	/** What {@code Angler} tags a creature with when it hooks it; the tag names the angler. */
	private static final String HOOKER_TAG = "cc_hooker:";
	/** A tenth of the Fishing XP a normal catch or a treasure pays. */
	private static final int CLEAR_WATER_XP = 4;
	private static final int CLEAR_WATER_TREASURE_XP = 10;
	private static final int BITE_WARNING_TICKS = 20;
	private static final int TIDE_TICKS = 300;
	private static final int TIDE_CHANCE = 10;
	private static final double TIDE_RADIUS = 3;
	private static final int TIDE_PANELS = 14;
	private static final double ERUPTION_RADIUS = 4;
	private static final double ERUPTION_DAMAGE = 1_500;
	private static final double ERUPTION_SCALING = 0.5;
	private static final int ERUPTION_WINDUP = 16;
	private static final double DOUBLE_HOOK_CHANCE = 0.10;
	private static final int UNDERTOW_MARK_TICKS = 160;
	private static final double UNDERTOW_PERCENT = 20;
	private static final int UNDERTOW_PULL_TICKS = 4;
	private static final int UNDERTOW_SPEED = 50;
	private static final int FIREPROOF_TICKS = 600;

	private record Fireproof(UUID angler, long tick, Vec3 at) {
	}

	private static final PlayerState<int[]> WARNED = PlayerState.of(() -> new int[1]);
	private static final PlayerState<Map<UUID, Long>> MARKED = PlayerState.of(HashMap::new);
	private static final List<Fireproof> RECENT = new ArrayList<>();
	private static final Set<String> LAVA_RODS = Set.of("emberline_rod", "magmaweave_rod");
	private static boolean ready;

	private FishAbilities() {
	}

	public static void init() {
		if (ready) {
			return;
		}
		ready = true;
		Buffs.init();
		Angler.setLavaRod(stack -> LAVA_RODS.contains(CustomItems.idOf(stack)));
		Fishing.CATCH.register(FishAbilities::caught);
		DamageEvents.BEFORE_HIT.register(strike -> {
			ServerPlayer player = strike.player();
			Map<UUID, Long> marks = player == null ? null : MARKED.peek(player.getUUID());
			Long until = marks == null ? null : marks.get(strike.victim().getUUID());
			if (until != null && until > Tasks.tick()) {
				strike.addPercent(UNDERTOW_PERCENT);
			}
		});
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (!RECENT.isEmpty() && entity instanceof ItemEntity item) {
				keepFromFire(item);
			}
		});
		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			RECENT.clear();
			Tasks.every(4, () -> server.getPlayerList().getPlayers().forEach(FishAbilities::watchLine));
		});
	}

	private static boolean holdsRod(ServerPlayer player, String id) {
		return id.equals(CustomItems.idOf(player.getMainHandItem())) || id.equals(CustomItems.idOf(player.getOffhandItem()));
	}

	/** Clear Water: a second before a bite the bobber glows and a ripple spreads. */
	private static void watchLine(ServerPlayer player) {
		FishingHook hook = player.fishing;
		if (hook == null || !hook.isInWater() || !holdsRod(player, "riverglass_rod")) {
			return;
		}
		FishingTimersAccessor timers = (FishingTimersAccessor) hook;
		int coming = timers.civilcraft$timeUntilHooked();
		if (coming <= 0 || coming > BITE_WARNING_TICKS || timers.civilcraft$timeUntilLured() > 0 || WARNED.get(player)[0] == hook.getId()) {
			return;
		}
		WARNED.get(player)[0] = hook.getId();
		hook.setGlowingTag(true);
		ServerLevel level = player.level();
		Vec3 at = hook.position();
		for (int ring = 0; ring < 4; ring++) {
			double radius = 0.4 + ring * 0.45;
			Tasks.later(ring * 3, () -> Sfx.circle(level, at, radius, ParticleTypes.SPLASH, 16));
		}
		Sfx.play(level, at, SoundEvents.FISHING_BOBBER_SPLASH, 0.4f, 1.6f);
	}

	private static void caught(Fishing.Catch fish) {
		ServerPlayer player = fish.player();
		if (holdsRod(player, "riverglass_rod")) {
			Skills.addXp(player, Skill.FISHING, fish.treasure() ? CLEAR_WATER_TREASURE_XP : CLEAR_WATER_XP);
		}
		if (holdsRod(player, "emberline_rod") || holdsRod(player, "magmaweave_rod")) {
			Vec3 at = fish.hook() == null ? player.position() : fish.hook().position();
			RECENT.add(new Fireproof(player.getUUID(), Tasks.tick(), at));
			Tasks.later(2, () -> RECENT.removeIf(entry -> entry.tick < Tasks.tick() - 1));
		}
		if (Gear.setForm(player, "angler") > 0 && !fish.loot().isEmpty() && player.getRandom().nextDouble() < DOUBLE_HOOK_CHANCE) {
			doubleHook(player, fish);
		}
		if (Gear.setForm(player, "tideborn") > 0) {
			Tasks.later(3, () -> undertow(player));
		}
	}

	/** Items from a catch on a heatproof line cannot burn, for as long as they are likely to lie near the lava. */
	private static void keepFromFire(ItemEntity item) {
		for (Fireproof entry : RECENT) {
			if (entry.tick == Tasks.tick() && item.position().distanceToSqr(entry.at) < 100) {
				item.setPermanentlyInvulnerable(true);
				Tasks.later(FIREPROOF_TICKS, () -> item.setPermanentlyInvulnerable(false));
				return;
			}
		}
	}

	private static void doubleHook(ServerPlayer player, Fishing.Catch fish) {
		List<ItemStack> copies = fish.loot().stream().map(ItemStack::copy).toList();
		ItemStack shown = copies.get(0).copyWithCount(1);
		fish.loot().addAll(copies);
		ServerLevel level = player.level();
		Vec3 water = fish.hook() == null ? player.position() : fish.hook().position();
		Vec3 toward = player.position().subtract(water).scale(0.5);
		Scene scene = Scene.at(level, water).budget(SceneVfx.Kind.COSMETIC, 1).lifetime(14);
		DisplayElement leap = scene.add(Displays.fullBright(Displays.item(shown, Xf.identity().scale(0.6f))));
		scene.at(1, () -> scene.tween(leap, Xf.at(toward.x * 0.5, 1.6, toward.z * 0.5).rotZ(90).scale(0.6f), 5));
		scene.at(6, () -> scene.tween(leap, Xf.at(toward.x, 0.2, toward.z).rotZ(200).scale(0.6f), 5));
		scene.start();
		Sfx.play(level, water, SoundEvents.GENERIC_SPLASH, 0.8f, 1.4f);
	}

	/** Call the Tide: a ring of water stands around the bobber and sea creatures turn up more often. */
	public static boolean callTheTide(AbilityUse use) {
		ServerPlayer player = use.player();
		FishingHook hook = player.fishing;
		if (hook == null || !hook.isInWater()) {
			Txt.actionBar(player, "&cCast your line into water first.");
			return false;
		}
		ServerLevel level = use.level();
		Vec3 centre = hook.position();
		Buffs.give(player, "call_the_tide", StatMap.of(SEA_CREATURE_CHANCE, TIDE_CHANCE), TIDE_TICKS);
		Scene scene = Scene.at(level, centre).budget(SceneVfx.Kind.COSMETIC, TIDE_PANELS).lifetime(TIDE_TICKS);
		List<DisplayElement> panels = new ArrayList<>();
		for (int i = 0; i < TIDE_PANELS; i++) {
			double angle = Math.PI * 2 * i / TIDE_PANELS;
			DisplayElement water = scene.add(Displays.block(Displays.glass(0x2FA3C7), Xf.identity().scale(0.1f).centered()),
				Math.cos(angle) * TIDE_RADIUS, -0.3, Math.sin(angle) * TIDE_RADIUS);
			panels.add(water);
		}
		scene.at(1, () -> {
			for (int i = 0; i < panels.size(); i++) {
				double angle = Math.PI * 2 * i / TIDE_PANELS;
				scene.tween(panels.get(i), Xf.at(0, 0.9, 0).rotY((float) -Math.toDegrees(angle)).scale(1.1f, 1.8f, 0.5f).centered(), 12);
			}
		});
		scene.at(TIDE_TICKS - 14, () -> panels.forEach(panel -> scene.tween(panel, Xf.at(0, -0.3, 0).scale(0.1f).centered(), 12)));
		scene.every(10, () -> Sfx.circle(level, centre.add(0, 0.1, 0), TIDE_RADIUS, ParticleTypes.BUBBLE_POP, 18));
		scene.start();
		Sfx.play(level, centre, SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT, 1.2f, 0.7f);
		return true;
	}

	/** Eruption: magma spikes burst around a bobber that floats in lava. */
	public static boolean eruption(AbilityUse use) {
		ServerPlayer player = use.player();
		FishingHook hook = player.fishing;
		if (hook == null || !hook.isInLava()) {
			Txt.actionBar(player, "&cYour line has to be in lava.");
			return false;
		}
		ServerLevel level = use.level();
		Vec3 centre = hook.position();
		Telegraph.circle(level, centre, ERUPTION_RADIUS, ERUPTION_WINDUP, 0xFF4A10).onFire(() -> erupt(player, level, centre));
		return true;
	}

	private static void erupt(ServerPlayer player, ServerLevel level, Vec3 centre) {
		Erupt.spikes(level, centre, ERUPTION_RADIUS, 14, Blocks.MAGMA_BLOCK.defaultBlockState(), Erupt.Options.DEFAULT);
		Sfx.play(level, centre, SoundEvents.GENERIC_EXPLODE.value(), 1f, 0.7f);
		Damage.area(level, centre, ERUPTION_RADIUS, player, Hit.ability(ERUPTION_DAMAGE, ERUPTION_SCALING),
			who -> who instanceof Mob && (Gear.enemies(player).test(who) || Mobs.isTyped(who)));
		AABB around = AABB.ofSize(centre, 12, 12, 12);
		for (Mob mob : level.getEntitiesOfClass(Mob.class, around, mob -> mob.isAlive() && hookedBy(mob, player))) {
			Vec3 gap = player.position().subtract(mob.position());
			double flat = Math.sqrt(gap.x * gap.x + gap.z * gap.z);
			if (flat > 3) {
				double speed = (flat - 2) / 6.3 / flat;
				mob.setDeltaMovement(gap.x * speed, 0.5, gap.z * speed);
				mob.needsSync = true;
			}
		}
	}

	private static boolean hookedBy(LivingEntity mob, ServerPlayer player) {
		return mob.entityTags().contains(HOOKER_TAG + player.getUUID());
	}

	/** Undertow: the creature on the line is dragged four blocks closer by a water tether and takes more damage from the angler. */
	private static void undertow(ServerPlayer player) {
		ServerLevel level = player.level();
		Mob prey = null;
		double best = Double.MAX_VALUE;
		for (Mob mob : level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(32), mob -> mob.isAlive() && hookedBy(mob, player))) {
			if (mob.distanceToSqr(player) < best) {
				prey = mob;
				best = mob.distanceToSqr(player);
			}
		}
		if (prey == null) {
			return;
		}
		Mob target = prey;
		MARKED.get(player).put(target.getUUID(), Tasks.tick() + UNDERTOW_MARK_TICKS);
		Tether tether = Tether.link(player, target, Tether.Options.cord(0x3C8FA8));
		Sfx.play(level, target.position(), SoundEvents.GENERIC_SPLASH, 1f, 0.7f);
		for (int step = 1; step <= UNDERTOW_PULL_TICKS; step++) {
			Tasks.later(step, () -> drag(player, target));
		}
		Tasks.later(UNDERTOW_PULL_TICKS + 20, tether::stop);
	}

	/** One block toward the player, unless the way is blocked. */
	private static void drag(ServerPlayer player, Mob mob) {
		if (!mob.isAlive() || mob.level() != player.level()) {
			return;
		}
		Vec3 gap = player.position().subtract(mob.position());
		Vec3 flat = new Vec3(gap.x, 0, gap.z);
		if (flat.length() < 2) {
			return;
		}
		Vec3 step = flat.normalize();
		AABB moved = mob.getBoundingBox().move(step);
		if (mob.level().noCollision(mob, moved)) {
			mob.teleportTo(mob.getX() + step.x, mob.getY(), mob.getZ() + step.z);
		}
	}

	/** The Undertow set bonus, once a second: swim faster. */
	public static void swimmer(ServerPlayer player) {
		Buffs.set(player, "undertow_swim", player.isInWater(), StatMap.of(SPEED, UNDERTOW_SPEED), "tideborn");
	}
}
