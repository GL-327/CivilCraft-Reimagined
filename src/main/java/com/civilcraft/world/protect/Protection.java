package com.civilcraft.world.protect;

import com.civilcraft.core.Ids;
import com.civilcraft.core.Perms;
import com.civilcraft.core.Tasks;
import com.civilcraft.core.hud.ActionBar;
import com.civilcraft.mobs.Mobs;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.core.text.Txt;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import org.jspecify.annotations.Nullable;

/**
 * The one place that answers "may this happen here?". Rules are asked in priority order (lowest first) and the
 * first one that does not pass decides; if every rule passes the answer is yes. Settlements add their own rules.
 */
public final class Protection {
	public enum Action {
		BREAK, PLACE, CONTAINER, PVP,
		/** A block about to be destroyed by an explosion. */
		EXPLOSION,
		/** A block about to be moved by a piston. */
		MACHINE,
		/** A hostile mob about to spawn naturally. */
		SPAWN
	}

	/** {@code player} is the actor; {@code victim} is only set for PVP; {@code origin} is only set for MACHINE (the piston). */
	public record Query(Action action, ServerLevel level, BlockPos pos, @Nullable ServerPlayer player, @Nullable ServerPlayer victim, @Nullable BlockPos origin) {
		public static Query block(Action action, ServerPlayer player, BlockPos pos) {
			return new Query(action, player.level(), pos, player, null, null);
		}

		public static Query pvp(ServerPlayer attacker, ServerPlayer victim) {
			return new Query(Action.PVP, victim.level(), victim.blockPosition(), attacker, victim, null);
		}

		public static Query world(Action action, ServerLevel level, BlockPos pos) {
			return new Query(action, level, pos, null, null, null);
		}

		public static Query machine(ServerLevel level, BlockPos pos, BlockPos piston) {
			return new Query(Action.MACHINE, level, pos, null, null, piston);
		}
	}

	public record Verdict(Kind kind, @Nullable String reason) {
		public enum Kind {
			ALLOW, DENY, PASS
		}

		public static final Verdict ALLOW = new Verdict(Kind.ALLOW, null);
		public static final Verdict PASS = new Verdict(Kind.PASS, null);
		/** A refusal without a message, for things no player is told about. */
		public static final Verdict DENY = new Verdict(Kind.DENY, null);

		public static Verdict deny(String reason) {
			return new Verdict(Kind.DENY, reason);
		}

		public boolean denied() {
			return kind == Kind.DENY;
		}
	}

	@FunctionalInterface
	public interface Rule {
		Verdict check(Query query);
	}

	/** Rules that must beat everything else (an owner's own permission, station blocks). */
	public static final int FIRST = -100;
	public static final int DEFAULT = 0;
	/** The fabric phase protection listens in, so handlers in the default phase see an event first. */
	public static final Identifier PHASE = Ids.of("protection");

	private static final String DEFAULT_REASON = "&cYou can't do that here.";
	private static final int MESSAGE_GAP_TICKS = 20;

	private record Entry(int priority, Rule rule) {
	}

	private static final List<Entry> RULES = new ArrayList<>();
	private static final Map<UUID, Long> LAST_MESSAGE = new HashMap<>();
	/** Admins who explicitly turned on claim bypass via {@code /cca bypass}. Off by default so OPs in survival obey claims. */
	private static final Set<UUID> BYPASS = new HashSet<>();

	private Protection() {
	}

	public static void init() {
		// Admins only bypass claims in Creative/Spectator or when /cca bypass is explicitly toggled on.
		addRule(FIRST, query -> query.player() != null && query.action() != Action.PVP && Perms.isAdmin(query.player())
			&& (query.player().isCreative() || query.player().isSpectator() || isBypassing(query.player()))
			? Verdict.ALLOW : Verdict.PASS);
		ProtectionEvents.init();
		// Abilities and boss-style hits never pass through the vanilla attack event, so the damage pipeline asks too.
		Damage.restrictPvp(Protection::allowPvp);
		CommandRegistrationCallback.EVENT.register((dispatcher, buildContext, selection) ->
			dispatcher.register(Commands.literal("cca").then(Commands.literal("bypass").requires(Perms.admin()).executes(ctx -> {
				ServerPlayer sp = ctx.getSource().getPlayerOrException();
				boolean on = toggleBypass(sp);
				Txt.send(sp, on ? "&eClaim protection bypass &aON&e. You can edit any claim in survival."
					: "&eClaim protection bypass &cOFF&e. Claims protect blocks normally.");
				return 1;
			}))));
		ServerPlayerEvents.LEAVE.register(player -> {
			LAST_MESSAGE.remove(player.getUUID());
			BYPASS.remove(player.getUUID());
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			LAST_MESSAGE.clear();
			BYPASS.clear();
		});
	}

	public static boolean isBypassing(ServerPlayer player) {
		return BYPASS.contains(player.getUUID());
	}

	public static boolean toggleBypass(ServerPlayer player) {
		if (!BYPASS.remove(player.getUUID())) {
			BYPASS.add(player.getUUID());
			return true;
		}
		return false;
	}

	/** Lower priority is asked first; rules with the same priority are asked in the order they were added. */
	public static void addRule(int priority, Rule rule) {
		int at = RULES.size();
		while (at > 0 && RULES.get(at - 1).priority() > priority) {
			at--;
		}
		RULES.add(at, new Entry(priority, rule));
	}

	public static void addRule(Rule rule) {
		addRule(DEFAULT, rule);
	}

	public static Verdict evaluate(Query query) {
		for (Entry entry : RULES) {
			Verdict verdict = entry.rule().check(query);
			if (verdict.kind() != Verdict.Kind.PASS) {
				return verdict;
			}
		}
		return Verdict.ALLOW;
	}

	/** For a player action: a refusal tells the player on the action bar, at most once a second. */
	public static boolean allow(ServerPlayer player, Action action, BlockPos pos) {
		return tell(player, evaluate(Query.block(action, player, pos)));
	}

	public static boolean allowPvp(ServerPlayer attacker, ServerPlayer victim) {
		return tell(attacker, evaluate(Query.pvp(attacker, victim)));
	}

	/** A fight with somebody who is not there, judged at a spot: the body a player left behind when they logged out. */
	public static boolean allowPvpAt(ServerPlayer attacker, ServerLevel level, BlockPos pos) {
		return tell(attacker, evaluate(new Query(Action.PVP, level, pos, attacker, null, null)));
	}

	public static boolean allowsExplosion(ServerLevel level, BlockPos pos) {
		return !evaluate(Query.world(Action.EXPLOSION, level, pos)).denied();
	}

	public static boolean allowsMachine(ServerLevel level, BlockPos pos, BlockPos piston) {
		return !evaluate(Query.machine(level, pos, piston)).denied();
	}

	public static boolean allowsSpawn(ServerLevel level, BlockPos pos) {
		return !evaluate(Query.world(Action.SPAWN, level, pos)).denied();
	}

	/**
	 * Damage to something that is furniture rather than a creature (frames, paintings, armor stands, boats, minecarts) or to a
	 * kept animal. A player needs the right to break blocks there; blasts and stray projectiles count as an explosion.
	 */
	public static boolean allowsEntityDamage(Entity entity, DamageSource source) {
		if (!(entity.level() instanceof ServerLevel level)) {
			return true;
		}
		if (source.getEntity() instanceof ServerPlayer player) {
			return allow(player, Action.BREAK, entity.blockPosition());
		}
		boolean indirect = source.is(DamageTypeTags.IS_EXPLOSION) || source.is(DamageTypeTags.IS_PROJECTILE);
		return !indirect || allowsExplosion(level, entity.blockPosition());
	}

	/** Villagers, animals, golems and pets: any mob that is neither a monster nor one of our own. */
	public static boolean isKept(Entity entity) {
		return entity instanceof Mob mob && !(mob instanceof Enemy) && Mobs.storedProfile(mob) == null;
	}

	/** Takes protected blocks out of an explosion's target list. */
	public static void sparedFromExplosion(ServerLevel level, List<BlockPos> targets) {
		targets.removeIf(pos -> !allowsExplosion(level, pos));
	}

	/** A piston may move nothing protected, neither the blocks it pushes nor the spaces they move into. */
	public static boolean allowsPush(ServerLevel level, BlockPos piston, Direction direction, List<BlockPos> pushed, List<BlockPos> destroyed) {
		for (BlockPos pos : pushed) {
			if (!allowsMachine(level, pos, piston) || !allowsMachine(level, pos.relative(direction), piston)) {
				return false;
			}
		}
		for (BlockPos pos : destroyed) {
			if (!allowsMachine(level, pos, piston)) {
				return false;
			}
		}
		return true;
	}

	/** Forgets every rule; tests start from a clean list. */
	static void clearRules() {
		RULES.clear();
	}

	private static boolean tell(ServerPlayer player, Verdict verdict) {
		if (!verdict.denied()) {
			return true;
		}
		long now = Tasks.tick();
		Long last = LAST_MESSAGE.get(player.getUUID());
		if (last == null || now - last >= MESSAGE_GAP_TICKS) {
			LAST_MESSAGE.put(player.getUUID(), now);
			ActionBar.flash(player, Txt.of(verdict.reason() != null ? verdict.reason() : DEFAULT_REASON), 30);
		}
		return false;
	}
}
