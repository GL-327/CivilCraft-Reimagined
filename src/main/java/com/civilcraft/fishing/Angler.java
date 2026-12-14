package com.civilcraft.fishing;

import com.civilcraft.core.Ids;
import com.civilcraft.core.Tasks;
import com.civilcraft.core.text.Txt;
import com.civilcraft.economy.MarketMakerService;
import com.civilcraft.gather.Fishing;
import com.civilcraft.gather.Gathering;
import com.civilcraft.items.Abilities;
import com.civilcraft.items.CustomItems;
import com.civilcraft.items.ItemKind;
import com.civilcraft.items.enchant.ToolEnchants;
import com.civilcraft.items.pet.PetPerks;
import com.civilcraft.mixin.FishingTimersAccessor;
import com.civilcraft.mobs.Loot;
import com.civilcraft.mobs.MobProfile;
import com.civilcraft.mobs.Mobs;
import com.civilcraft.skills.Perk;
import com.civilcraft.skills.Perks;
import com.civilcraft.skills.Skill;
import com.civilcraft.skills.Skills;
import com.civilcraft.stats.PlayerStats;
import com.civilcraft.stats.Stat;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.DamageEvents;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Sfx;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Everything that happens when a line is cast: the extra bite speed from Fishing Speed, creatures hooked when reeling in
 * from water, and the whole bite-and-reel cycle for lava rods (vanilla bobbers never bite in lava).
 */
public final class Angler {
	/** Fishing level needed to cast into lava. */
	public static final int LAVA_LEVEL = 15;

	private static final String HOOKER_TAG = "cc_hooker:";
	private static final String CREATURE_OWNER = "sea_creatures";
	private static final int LIFETIME_TICKS = CreatureFight.LIFETIME_TICKS;
	private static final double HOME_RADIUS = CreatureFight.LEASH;
	private static final int MIN_WATER_DEPTH = 2;
	private static final double CATCH_PULSE = 0.0004;
	private static final Set<String> DEFAULT_LAVA_RODS = Set.of("emberline_rod", "magmaweave_rod");
	/** Where a lava catch comes from when nothing bigger bites. */
	private static final Loot LAVA_LOOT = Loot.of(
		Loot.drop("minecraft:magma_cream", 1, 2, 0.5), Loot.drop("minecraft:blaze_powder", 1, 3, 0.35),
		Loot.drop("minecraft:gold_nugget", 2, 6, 0.3), Loot.scaled("minecraft:blaze_rod", 1, 1, 0.08),
		Loot.scaled("minecraft:quartz", 1, 3, 0.1));

	/** A lava line: ticks until it bites, and until a bite is missed. */
	private static final class LavaLine {
		int wait = -1;
		int biteUntil;
	}

	/** A basic creature still in the world, with the spot it may not stray from. */
	private record Wild(Mob mob, Vec3 home, long expiresAt) {
	}

	private static final Identifier FIRST = Ids.of("creatures_first");
	private static final Map<UUID, LavaLine> LINES = new HashMap<>();
	private static final List<Wild> WILD = new ArrayList<>();

	private static Predicate<ItemStack> lavaRod = stack -> {
		String id = CustomItems.idOf(stack);
		return id != null && DEFAULT_LAVA_RODS.contains(id);
	};

	private Angler() {
	}

	/** The rod engineer's flag: which stacks cast into lava and roll the lava table. */
	public static void setLavaRod(Predicate<ItemStack> predicate) {
		lavaRod = predicate;
	}

	public static boolean isLavaRod(ItemStack stack) {
		return lavaRod.test(stack);
	}

	/** Multiplier for a rod ability's cooldown with the Reel Back perk (0.9 at Fishing 40). */
	public static double rodCooldownFactor(ServerPlayer player) {
		return 1 - (Perks.has(player, Perk.REEL_BACK) ? Perks.value(player, Perk.REEL_BACK) / 100 : 0);
	}

	public static void init() {
		Fishing.CATCH.addPhaseOrdering(FIRST, Event.DEFAULT_PHASE);
		Fishing.CATCH.register(FIRST, Angler::onCatch);
		LootTableEvents.MODIFY_DROPS.addPhaseOrdering(FIRST, Event.DEFAULT_PHASE);
		// Their stand-in mobs have vanilla loot tables (drowned copper, guardian shards) that must not reach collections or players.
		LootTableEvents.MODIFY_DROPS.register(FIRST, (table, context, drops) -> {
			if (context.getOptional(LootContextParams.THIS_ENTITY) instanceof LivingEntity victim && hooker(victim) != null) {
				drops.clear();
			}
		});
		UseItemCallback.EVENT.register(Angler::onUse);
		Abilities.setCooldownFactor((player, item) -> item.kind() == ItemKind.FISHING_ROD ? rodCooldownFactor(player) : 1);
		DamageEvents.BEFORE_HIT.register(strike -> {
			if (strike.player() != null && strike.victim() instanceof LivingEntity victim && Mobs.storedProfile(victim) != null
				&& SeaCreatures.isCreature(Mobs.storedProfile(victim).typeId())) {
				boolean lava = SeaCreatures.byId(Mobs.storedProfile(victim).typeId()).lava();
				strike.addPercent(lava ? Perks.value(strike.player(), Perk.FLAMEWALKER) + PetPerks.lavaCreatureDamagePercent(strike.player())
					: Perks.value(strike.player(), Perk.HARPOONER) + PetPerks.seaCreatureDamagePercent(strike.player()));
			}
		});
		DamageEvents.MOB_KILLED.register((killer, mob, profile, shares) -> {
			if (SeaCreatures.isCreature(profile.typeId())) {
				reward(mob, SeaCreatures.byId(profile.typeId()));
			}
		});
		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			LINES.clear();
			WILD.clear();
			Tasks.every(1, () -> tick(server.getPlayerList().getPlayers()));
			Tasks.every(20, Angler::keepWild);
		});
	}

	private static void onCatch(Fishing.Catch fish) {
		MarketMakerService.pulse("fish_caught", CATCH_PULSE);
		FishingHook hook = fish.hook();
		if (hook == null || fish.lava()) {
			return;
		}
		ServerPlayer player = fish.player();
		if (deepEnough(player.level(), hook.blockPosition()) && roll(player, false)) {
			Creature creature = pick(player, false);
			if (creature != null) {
				fish.loot().clear();
				hooked(player, creature, hook.position());
			}
		}
	}

	private static boolean roll(ServerPlayer player, boolean lava) {
		double chance = PlayerStats.get(player, Stat.SEA_CREATURE_CHANCE) + (lava ? PetPerks.lavaSeaCreatureChance(player) : 0);
		return player.getRandom().nextDouble() * 100 < chance;
	}

	private static @Nullable Creature pick(ServerPlayer player, boolean lava) {
		List<Creature> options = SeaCreatures.available(Skills.level(player, Skill.FISHING), lava);
		return SeaCreatures.pick(options, creature -> SeaCreatures.weight(player, creature), player.getRandom().nextDouble());
	}

	private static boolean deepEnough(ServerLevel level, BlockPos pos) {
		for (int i = 0; i < MIN_WATER_DEPTH; i++) {
			if (!level.getFluidState(pos.below(i)).is(FluidTags.WATER)) {
				return false;
			}
		}
		return true;
	}

	/** Reeling in from lava with a lava rod: if the line was biting, the catch is a creature or lava loot. */
	private static InteractionResult onUse(net.minecraft.world.entity.player.Player user, net.minecraft.world.level.Level world, InteractionHand hand) {
		if (!(user instanceof ServerPlayer player) || player.fishing == null || !player.fishing.isInLava() || !lavaRod.test(player.getItemInHand(hand))) {
			return InteractionResult.PASS;
		}
		LavaLine line = LINES.remove(player.getUUID());
		if (line != null && line.biteUntil > Tasks.tick()) {
			lavaCatch(player, player.fishing);
		}
		return InteractionResult.PASS;
	}

	private static void lavaCatch(ServerPlayer player, FishingHook hook) {
		Creature creature = roll(player, true) ? pick(player, true) : null;
		List<ItemStack> loot = new ArrayList<>();
		if (creature == null) {
			for (Loot.Rolled rolled : LAVA_LOOT.roll(player.getRandom(), PlayerStats.get(player, Stat.MAGIC_FIND), 1)) {
				ItemStack stack = Loot.resolve(rolled.drop().item(), rolled.count());
				if (stack != null) {
					loot.add(stack);
				}
			}
		}
		Fishing.caught(player, loot, true, false);
		for (ItemStack stack : loot) {
			Gathering.give(player, stack);
		}
		if (creature != null) {
			hooked(player, creature, hook.position());
		}
	}

	/** Raises {@code creature} at {@code at} in a burst and throws it toward the angler. */
	public static void hooked(ServerPlayer player, Creature creature, Vec3 at) {
		ServerLevel level = player.level();
		Vec3 toPlayer = player.position().subtract(at);
		Vec3 flat = new Vec3(toPlayer.x, 0, toPlayer.z);
		Vec3 spawn = Perks.has(player, Perk.HOOK_SET) && flat.length() > 1 ? at.add(flat.normalize().scale(Perks.value(player, Perk.HOOK_SET))) : at;
		burst(level, at, creature.lava());
		Mob mob;
		if (creature.signature() == null) {
			mob = Mobs.spawn(creature.type(), level, spawn, CREATURE_OWNER);
			WILD.add(new Wild(mob, at, Tasks.tick() + LIFETIME_TICKS));
			mob.setTarget(player);
			if (Perks.has(player, Perk.HOOK_SET)) {
				mob.setNoAi(true);
				Tasks.later(10, () -> mob.setNoAi(false));
			}
		} else {
			CreatureFight fight = new CreatureFight(creature, level, at);
			fight.start();
			mob = fight.boss();
			mob.teleportTo(spawn.x, spawn.y, spawn.z);
			if (Perks.has(player, Perk.HOOK_SET)) {
				fight.stun(10);
			}
		}
		mob.addTag(HOOKER_TAG + player.getUUID());
		Txt.actionBar(player, "&b" + creature.type().name() + " &7takes the line!");
		Tasks.later(2, () -> pull(mob, player));
	}

	/** An arc that ends a couple of blocks short of the angler. */
	private static void pull(Mob mob, ServerPlayer player) {
		if (!mob.isAlive() || player.level() != mob.level()) {
			return;
		}
		Vec3 gap = player.position().subtract(mob.position());
		double flat = Math.sqrt(gap.x * gap.x + gap.z * gap.z);
		if (flat < 3) {
			return;
		}
		double speed = (flat - 2) / 6.3 / flat;
		mob.setDeltaMovement(gap.x * speed, 0.45, gap.z * speed);
		mob.needsSync = true;
	}

	private static void burst(ServerLevel level, Vec3 at, boolean lava) {
		ParticleOptions spray = lava ? ParticleTypes.LAVA : ParticleTypes.SPLASH;
		ParticleOptions column = lava ? ParticleTypes.FLAME : ParticleTypes.BUBBLE;
		Sfx.play(level, at, lava ? SoundEvents.LAVA_POP : SoundEvents.GENERIC_SPLASH, 1.4f, lava ? 0.6f : 0.8f);
		for (int i = 0; i < 8; i++) {
			double height = i * 0.5;
			Tasks.later(i, () -> {
				level.sendParticles(spray, at.x, at.y + height, at.z, 12, 0.3, 0.1, 0.3, 0.1);
				level.sendParticles(column, at.x, at.y + height, at.z, 4, 0.2, 0.1, 0.2, 0.02);
			});
		}
	}

	/** Per-tick work for everyone with a line out; cheap for everyone else. */
	private static void tick(List<ServerPlayer> players) {
		for (ServerPlayer player : players) {
			FishingHook hook = player.fishing;
			if (hook == null) {
				if (!LINES.isEmpty()) {
					LINES.remove(player.getUUID());
				}
				continue;
			}
			if (hook.isInLava() && lavaRod.test(player.getMainHandItem()) && Skills.level(player, Skill.FISHING) >= LAVA_LEVEL) {
				lavaBite(player, hook);
			} else {
				LINES.remove(player.getUUID());
				if (hook.isInWater()) {
					speedUp(player, (FishingTimersAccessor) hook);
				}
			}
		}
	}

	/** Fishing Speed is a percentage of extra countdown per tick, so 50 means a bite in two thirds of the time. */
	private static void speedUp(ServerPlayer player, FishingTimersAccessor timers) {
		int steps = steps(player);
		if (steps == 0) {
			return;
		}
		int hooked = timers.civilcraft$timeUntilHooked();
		if (hooked > 1) {
			timers.civilcraft$setTimeUntilHooked(Math.max(1, hooked - steps));
			return;
		}
		int lured = timers.civilcraft$timeUntilLured();
		if (lured > 1) {
			timers.civilcraft$setTimeUntilLured(Math.max(1, lured - steps));
		}
	}

	private static int steps(ServerPlayer player) {
		double extra = PlayerStats.get(player, Stat.FISHING_SPEED) / 100;
		int whole = (int) extra;
		return extra <= 0 ? 0 : whole + (player.getRandom().nextDouble() < extra - whole ? 1 : 0);
	}

	private static void lavaBite(ServerPlayer player, FishingHook hook) {
		LavaLine line = LINES.computeIfAbsent(player.getUUID(), id -> new LavaLine());
		long now = Tasks.tick();
		if (line.wait < 0) {
			line.wait = 100 + player.getRandom().nextInt(500);
			line.biteUntil = 0;
		}
		if (line.wait > 0) {
			int lead = PetPerks.biteWarningLeadTicks(player);
			boolean early = line.wait > lead;
			line.wait -= 1 + steps(player);
			if (early && line.wait <= lead && line.wait > 0) {
				Sfx.play(player.level(), hook.position(), SoundEvents.FISHING_BOBBER_SPLASH, 0.3f, 1.4f);
			}
			if (line.wait <= 0) {
				line.wait = 0;
				line.biteUntil = (int) now + 20 + player.getRandom().nextInt(20);
				Vec3 at = hook.position();
				Sfx.play(player.level(), at, SoundEvents.LAVA_POP, 1f, 0.8f);
				player.level().sendParticles(ParticleTypes.LAVA, at.x, at.y + 0.2, at.z, 10, 0.2, 0.1, 0.2, 0.1);
				Txt.actionBar(player, "&c&l!");
			}
		} else if (line.biteUntil <= now) {
			// A bite that was missed: the line starts over.
			line.wait = -1;
		}
	}

	private static @Nullable UUID hooker(LivingEntity mob) {
		for (String tag : mob.entityTags()) {
			if (tag.startsWith(HOOKER_TAG)) {
				return UUID.fromString(tag.substring(HOOKER_TAG.length()));
			}
		}
		return null;
	}

	/** The angler gets the drops and the Fishing XP, whoever lands the killing blow. */
	private static void reward(LivingEntity mob, Creature creature) {
		UUID id = hooker(mob);
		ServerPlayer angler = id == null ? null : Tasks.server().getPlayerList().getPlayer(id);
		if (angler == null || !(mob.level() instanceof ServerLevel level)) {
			return;
		}
		scaled(creature.loot(), ToolEnchants.creatureDropPercent(angler)).dropFor(angler, level, mob.position(), 1, 1);
		Skills.addXp(angler, Skill.FISHING, creature.xp());
	}

	/** The loot with every chance raised by {@code percent} (the rod's Treasure Lure). */
	static Loot scaled(Loot loot, double percent) {
		Loot.Drop[] drops = loot.drops().stream()
			.map(d -> new Loot.Drop(d.item(), d.min(), d.max(), Math.min(1, d.chance() * (1 + percent / 100)), d.rare(), d.announced()))
			.toArray(Loot.Drop[]::new);
		return Loot.of(drops);
	}

	/** Despawns creatures after three minutes and pulls strays back to where they were hooked. */
	private static void keepWild() {
		long now = Tasks.tick();
		for (Iterator<Wild> it = WILD.iterator(); it.hasNext(); ) {
			Wild wild = it.next();
			Mob mob = wild.mob();
			if (!mob.isAlive() || mob.isRemoved()) {
				it.remove();
			} else if (now >= wild.expiresAt()) {
				mob.discard();
				it.remove();
			} else if (mob.position().distanceToSqr(wild.home()) > HOME_RADIUS * HOME_RADIUS) {
				mob.teleportTo(wild.home().x, wild.home().y, wild.home().z);
			}
		}
	}

	/** A biting walk for creatures whose vanilla body cannot attack. */
	static void bite(Mob mob) {
		LivingEntity target = mob.getTarget();
		if (target == null) {
			return;
		}
		mob.getNavigation().moveTo(target, 1.3);
		if (mob.distanceToSqr(target) < 9) {
			Damage.deal(target, mob, Hit.mob(Mobs.attackDamage(mob, 0, false)));
		}
	}
}
