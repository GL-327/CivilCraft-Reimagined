package com.civilcraft.items.mastery;

import com.civilcraft.core.Ids;
import com.civilcraft.core.Tasks;
import com.civilcraft.core.config.Config;
import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.MainMenu;
import com.civilcraft.core.player.Pool;
import com.civilcraft.core.player.ProfileKey;
import com.civilcraft.core.player.Profiles;
import com.civilcraft.core.text.Txt;
import com.civilcraft.items.gate.Gate;
import com.civilcraft.mobs.MobProfile;
import com.civilcraft.mobs.Mobs;
import com.civilcraft.skills.XpSources;
import com.civilcraft.stats.PlayerStats;
import com.civilcraft.stats.damage.DamageEvents;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.stats.damage.Strike;
import com.civilcraft.vfx.Sfx;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Weapon type mastery: using a weapon raises the handling record the player's chip keeps for its type. Nothing to click.
 * Experience comes from damage to hostile mobs (up to each mob's health), a bonus per kill and a large one for the first
 * kill of each mob kind; {@link KillScore} cuts all of it for grinders. Each level adds a little damage with that type
 * only, and every fifth level a little of a stat that suits the type.
 */
public final class Mastery {
	static final ProfileKey<MasteryData> DATA = ProfileKey.of("weapon_mastery", MasteryData.class, MasteryData::new);

	/** Experience per HP of damage, before the grinder cuts. */
	static final double XP_PER_HP = 0.1;
	/** A kill pays {@code KILL_BASE + KILL_PER_LEVEL x mob level}, times {@code 1 + KILL_PER_TIER x tier}. */
	static final double KILL_BASE = 8;
	static final double KILL_PER_LEVEL = 2;
	static final double KILL_PER_TIER = 0.5;
	/** The first kill of a mob kind with a type pays {@code FIRST_BASE + FIRST_PER_LEVEL x mob level}. */
	static final double FIRST_BASE = 250;
	static final double FIRST_PER_LEVEL = 15;

	private static final int TRACK_CAP = 4096;
	/** A mob that is still within {@code IDLE_BLOCKS} of where it was first hit this long after is counted as standing still. */
	private static final int IDLE_TICKS = 60;
	private static final double IDLE_BLOCKS = 1.5;
	private static final AttachmentType<String> SHOT_TYPE = AttachmentRegistry.create(Ids.of("mastery_shot"));

	/** What the first hit on a mob and the hits after it have shown: who has hurt it with what, and whether it ever turned on anyone. */
	private static final class Track {
		final Map<UUID, Double> dealt = new HashMap<>();
		final Map<UUID, WeaponType> last = new HashMap<>();
		boolean targeted;
		long firstTick = Tasks.tick();
		@Nullable Vec3 firstPos;
	}

	private record Kill(long tick, String kind, String dimension, Vec3 pos) {
	}

	private record Landed(LivingEntity victim, WeaponType type) {
	}

	private static final Map<UUID, Track> TRACKS = new LinkedHashMap<>() {
		@Override
		protected boolean removeEldestEntry(Map.Entry<UUID, Track> eldest) {
			return size() > TRACK_CAP;
		}
	};
	private static final Map<UUID, ArrayDeque<Kill>> KILLS = new HashMap<>();
	private static @Nullable Landed landed;

	private Mastery() {
	}

	public static void init() {
		Pool.track("Weapon mastery XP", player -> Pool.sum(player, DATA, data -> Math.round(data.types.values().stream().mapToDouble(record -> record.xp).sum())));
		DamageEvents.BEFORE_HIT.register(Mastery::beforeHit);
		DamageEvents.AFTER_HIT.register(Mastery::afterHit);
		DamageEvents.MOB_KILLED.register(Mastery::killed);
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (entity instanceof AbstractArrow arrow && !arrow.isLoadedFromDisk() && arrow.getOwner() instanceof ServerPlayer shooter && enabled()) {
				WeaponType type = heldRanged(shooter);
				if (type != null && !Gate.blocked(shooter, heldStack(shooter, type))) {
					arrow.setAttached(SHOT_TYPE, type.id());
				}
			}
		});
		PlayerStats.addSource((player, out) -> {
			WeaponType type = held(player);
			if (type != null && enabled()) {
				int milestones = MasteryCurve.milestones(level(player, type));
				if (milestones > 0) {
					out.add(type.milestoneStat, type.milestoneAmount * milestones);
				}
			}
		});
		MainMenu.add(42, Icon.of(Items.IRON_SWORD).name("&6Weapon Mastery &7(/mastery)")
			.lore("&7How well your chip knows each", "&7class of weapon"), MasteryMenu::open);
		CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) -> dispatcher.register(Commands.literal("mastery")
			.executes(c -> {
				MasteryMenu.open(c.getSource().getPlayerOrException());
				return 1;
			})));
	}

	static boolean enabled() {
		return Config.get().weaponMastery;
	}

	public static double xp(ServerPlayer player, WeaponType type) {
		return Pool.sumDouble(player.getUUID(), member -> Profiles.of(member).get(DATA).peek(type).xp);
	}

	public static int level(ServerPlayer player, WeaponType type) {
		return MasteryCurve.levelFor(xp(player, type));
	}

	static MasteryData.Record record(ServerPlayer player, WeaponType type) {
		return Profiles.of(player).get(DATA).peek(type);
	}

	private static @Nullable WeaponType held(ServerPlayer player) {
		ItemStack stack = player.getMainHandItem();
		WeaponType type = WeaponType.of(stack);
		return type == null || Gate.blocked(player, stack) ? null : type;
	}

	private static @Nullable WeaponType heldRanged(ServerPlayer player) {
		for (InteractionHand hand : InteractionHand.values()) {
			WeaponType type = WeaponType.of(player.getItemInHand(hand));
			if (type != null && type.ranged()) {
				return type;
			}
		}
		return null;
	}

	private static ItemStack heldStack(ServerPlayer player, WeaponType type) {
		for (InteractionHand hand : InteractionHand.values()) {
			if (WeaponType.of(player.getItemInHand(hand)) == type) {
				return player.getItemInHand(hand);
			}
		}
		return ItemStack.EMPTY;
	}

	private static boolean bow(WeaponType type) {
		return type == WeaponType.SHORTBOW || type == WeaponType.LONGBOW || type == WeaponType.CROSSBOW;
	}

	/** The type this hit is made with, or null when it earns and gives nothing. */
	private static @Nullable WeaponType typeOf(Strike strike, ServerPlayer player) {
		Hit.Kind kind = strike.kind();
		if (kind == Hit.Kind.RANGED) {
			var source = strike.source();
			String tagged = source == null || source.getDirectEntity() == null ? null : source.getDirectEntity().getAttached(SHOT_TYPE);
			if (tagged != null) {
				for (WeaponType type : WeaponType.values()) {
					if (type.id().equals(tagged)) {
						return type;
					}
				}
			}
			return null;
		}
		if (kind == Hit.Kind.MELEE || kind == Hit.Kind.ABILITY) {
			WeaponType type = held(player);
			return type == null || kind == Hit.Kind.MELEE && bow(type) ? null : type;
		}
		return null;
	}

	private static boolean hostile(LivingEntity victim) {
		return !(victim instanceof Player) && (victim instanceof Enemy || Mobs.profile(victim).typeId() != null);
	}

	private static void beforeHit(Strike strike) {
		ServerPlayer player = strike.player();
		if (player == null || !enabled() || !hostile(strike.victim())) {
			return;
		}
		WeaponType type = typeOf(strike, player);
		if (type == null) {
			return;
		}
		strike.addPercent(MasteryCurve.DAMAGE_PERCENT_PER_LEVEL * level(player, type));
		LivingEntity victim = strike.victim();
		strike.onLand(() -> landed = new Landed(victim, type));
	}

	private static void afterHit(LivingEntity victim, net.minecraft.world.entity.@Nullable Entity attacker, double amount, boolean crit, Hit.Kind kind) {
		Landed hit = landed;
		landed = null;
		if (hit == null || hit.victim() != victim || !(attacker instanceof ServerPlayer player) || !enabled()) {
			return;
		}
		MobProfile profile = Mobs.profile(victim);
		Track track = TRACKS.computeIfAbsent(victim.getUUID(), id -> new Track());
		if (track.firstPos == null) {
			track.firstPos = victim.position();
		}
		if (victim instanceof Mob mob && mob.getTarget() != null) {
			track.targeted = true;
		}
		double dealt = track.dealt.getOrDefault(player.getUUID(), 0.0);
		double credited = Math.max(0, Math.min(amount, profile.maxHp() - dealt));
		track.dealt.put(player.getUUID(), dealt + credited);
		track.last.put(player.getUUID(), hit.type());
		double share = KillScore.multiplier(context(player, victim, profile, track, false));
		gain(player, hit.type(), credited * XP_PER_HP * share, amount);
	}

	private static KillScore.Context context(ServerPlayer player, LivingEntity mob, MobProfile profile, Track track, boolean atKill) {
		boolean idle = Tasks.tick() - track.firstTick >= IDLE_TICKS && track.firstPos != null && track.firstPos.distanceTo(mob.position()) < IDLE_BLOCKS;
		boolean unprovoked = atKill && !track.targeted && !(mob instanceof Mob m && m.getTarget() != null);
		long now = Tasks.tick();
		String kind = kindOf(mob, profile);
		int same = 0;
		int near = 0;
		ArrayDeque<Kill> kills = KILLS.get(player.getUUID());
		if (kills != null) {
			while (!kills.isEmpty() && now - kills.peekFirst().tick() > KillScore.WINDOW_TICKS) {
				kills.pollFirst();
			}
			String dimension = mob.level().dimension().identifier().toString();
			for (Kill kill : kills) {
				same += kill.kind().equals(kind) ? 1 : 0;
				near += kill.dimension().equals(dimension) && kill.pos().distanceTo(mob.position()) <= KillScore.CROWD_RADIUS ? 1 : 0;
			}
		}
		return new KillScore.Context(XpSources.farmed(mob, profile), idle, unprovoked, same, near);
	}

	static String kindOf(LivingEntity mob, MobProfile profile) {
		return profile.typeId() != null ? profile.typeId() : BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).toString();
	}

	private static void killed(@Nullable ServerPlayer killer, LivingEntity mob, MobProfile profile, Map<UUID, Double> shares) {
		Track track = TRACKS.remove(mob.getUUID());
		if (killer == null || track == null || !enabled() || !hostile(mob)) {
			return;
		}
		WeaponType type = track.last.get(killer.getUUID());
		if (type == null) {
			return;
		}
		KillScore.Context context = context(killer, mob, profile, track, true);
		double share = KillScore.multiplier(context);
		String kind = kindOf(mob, profile);
		double xp = (KILL_BASE + KILL_PER_LEVEL * profile.level()) * (1 + KILL_PER_TIER * profile.tier()) * share;
		MasteryData.Record record = Profiles.of(killer).get(DATA).of(type);
		if (share >= KillScore.COUNTS_AS_NEW && record.kinds.add(kind)) {
			xp += (FIRST_BASE + FIRST_PER_LEVEL * profile.level()) * share;
		}
		KILLS.computeIfAbsent(killer.getUUID(), id -> new ArrayDeque<>())
			.addLast(new Kill(Tasks.tick(), kind, mob.level().dimension().identifier().toString(), mob.position()));
		gain(killer, type, xp, 0);
	}

	private static void gain(ServerPlayer player, WeaponType type, double xp, double damage) {
		if (xp <= 0 && damage <= 0) {
			return;
		}
		int before = level(player, type);
		MasteryData.Record record = Profiles.of(player).get(DATA).of(type);
		record.xp += xp;
		record.damage += damage;
		Profiles.of(player).markDirty();
		int after = level(player, type);
		if (after > before) {
			Pool.changed(Pool.members(player.getUUID()));
			Txt.send(player, "&7Your chip has a better handling record for the &f" + type.displayName + "&7: level &f" + after + "&7.");
			Txt.actionBar(player, "&6" + type.displayName + " mastery &f" + after);
			Sfx.playTo(player, SoundEvents.PLAYER_LEVELUP, 0.6f, 1.4f);
		}
	}
}
