package com.civilcraft.assistant;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.config.Config;
import com.civilcraft.core.player.Profiles;
import com.civilcraft.mobs.Mobs;
import com.civilcraft.world.nemesis.Grudge;
import com.civilcraft.world.nemesis.NemesisData;
import com.civilcraft.world.nemesis.Nemeses;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

/**
 * She remembers what killed her player. Back from the restart she says so in her own way, and for a while she holds it against
 * that kind of creature or that player: when one is near again she warns them by name. A creature that took its kill and came
 * back as the player's Nemesis she knows by the name it took, and she watches for it for as long as it hunts them.
 */
final class Grudges {
	/** How long she holds a death against what did it. */
	static final long HELD_MILLIS = 30 * 60_000L;
	/** A death this recent is the one the restart is for. */
	static final long FRESH_MILLIS = 2 * 60_000L;
	/** She speaks of it this long after the restart is done, once the player has their bearings. */
	static final int BACK_DELAY_TICKS = 40;
	/** At most one warning of this kind in this long. */
	static final long GAP_TICKS = 120 * 20;
	/** How far she looks for it, in blocks. */
	static final int RANGE = 20;
	/** A Nemesis this much younger than the death was born of it. */
	private static final long BORN_MILLIS = 10_000;

	/** What she holds against them and how it is named: a creature's kind, a player's name or a Nemesis's own name. */
	enum Kind {
		CREATURE, PLAYER, NEMESIS, CAUSE
	}

	static final List<String> BACK_CREATURE = List.of(
		"That was {killer}. I saw it, {name}. I'm not going to forget it.",
		"{Killer} did that to you. I'll be watching for the next one.",
		"I remember {killer}. Next time I'll see it coming, and so will you.");
	static final List<String> BACK_PLAYER = List.of(
		"{killer} did that, {name}. I saw it. I won't forget it.",
		"That was {killer}. I don't care who they are. I'm watching them now.",
		"{killer}. Noted. If they come near you again you'll hear it from me first.");
	static final List<String> BACK_NEMESIS = List.of(
		"It has a name now, {name}. {killer}. I'll know it when it comes back.",
		"{killer}. That's what it calls itself now. I'll be listening for it, {name}.");
	static final List<String> BACK_CAUSE = List.of(
		"It was {killer} this time. Please be more careful, {name}. For me.",
		"{Killer}. Really, {name}? Let's never do that again.",
		"{Killer}, {name}. I felt that. Slowly from now on, please.");
	static final List<String> NEAR_CREATURE = List.of(
		"{name}, there's {killer} close. That's what got you last time.",
		"Careful. {Killer}. I remember what the last one did.",
		"{Killer}, {name}. Not again. Finish it or keep away from it.");
	static final List<String> NEAR_PLAYER = List.of(
		"{killer} is close, {name}. I haven't forgotten.",
		"Look who it is. {killer}. Stay sharp, {name}. I am.");
	static final List<String> NEAR_NEMESIS = List.of(
		"{killer} is here, {name}. I told you I'd know it.",
		"That's {killer}. It came back for you. I'm right here.");

	private Grudges() {
	}

	/** True while a death is still held against what did it. A time of 0 means they never died. */
	static boolean held(long diedAt, long now) {
		return diedAt > 0 && now - diedAt >= 0 && now - diedAt < HELD_MILLIS;
	}

	/** True when this name is what she holds a grudge against. Names are compared the way she says them. */
	static boolean matches(String grudge, String seen) {
		return !grudge.isBlank() && Surroundings.plain(grudge).equals(Surroundings.plain(seen));
	}

	/** What she says after the restart about what did it. {@code killer} is said as it stands. */
	static List<String> backLines(Kind kind) {
		return switch (kind) {
			case CREATURE -> BACK_CREATURE;
			case PLAYER -> BACK_PLAYER;
			case NEMESIS -> BACK_NEMESIS;
			case CAUSE -> BACK_CAUSE;
		};
	}

	/** What she says when it is near again. */
	static List<String> nearLines(Kind kind) {
		return switch (kind) {
			case PLAYER -> NEAR_PLAYER;
			case NEMESIS -> NEAR_NEMESIS;
			default -> NEAR_CREATURE;
		};
	}

	/** One of the lines with the player's name and what did it filled in. */
	static String line(List<String> lines, int pick, String name, String killer) {
		return Lines.fill(lines.get(Math.floorMod(pick, lines.size())), "name", name, "killer", killer);
	}

	private static AssistantData data(ServerPlayer player) {
		return Profiles.of(player).get(Assistant.DATA);
	}

	private static boolean on() {
		return Config.get().assistantGrudge;
	}

	/** The Nemesis this player's last death made or fed, or null. */
	private static Grudge nemesis(ServerPlayer player, AssistantData data) {
		for (Grudge grudge : Profiles.of(player).get(NemesisData.KEY).grudges) {
			if (grudge.name != null && (matches(data.grudge, grudge.name) || grudge.created >= data.diedAt - BORN_MILLIS)) {
				return grudge;
			}
		}
		return null;
	}

	/**
	 * True when the restart is for a death she has not spoken of yet. A restart after a death in a copy records no new death, so
	 * without {@code spokenOf} the last one would be told again.
	 */
	static boolean speaksOf(long diedAt, long spokenOf, long now, String killedBy) {
		return diedAt > 0 && now - diedAt <= FRESH_MILLIS && !killedBy.isBlank() && spokenOf != diedAt;
	}

	/** Once the restart is done she says what did it, if it was something worth naming. */
	static void back(UUID who) {
		ServerPlayer player = Tasks.server().getPlayerList().getPlayer(who);
		if (player == null || !on() || !Tips.enabled(player) || Reboot.active(player) || Assistant.silenced(player)) {
			return;
		}
		AssistantData data = data(player);
		if (!speaksOf(data.diedAt, data.spokenOf, System.currentTimeMillis(), data.killedBy)) {
			return;
		}
		data.spokenOf = data.diedAt;
		Kind kind;
		String killer;
		Grudge made = data.grudgePlayer ? null : nemesis(player, data);
		if (made != null) {
			kind = Kind.NEMESIS;
			killer = made.name;
			// It hunts them under its new name now, so that is the name she listens for.
			data.grudge = Surroundings.plain(made.name);
		} else if (data.grudgePlayer) {
			kind = Kind.PLAYER;
			killer = data.killedBy;
		} else {
			kind = data.grudge.isBlank() ? Kind.CAUSE : Kind.CREATURE;
			killer = data.killedBy;
		}
		Profiles.of(player).markDirty();
		Direction direction = kind == Kind.CAUSE ? Direction.of("worried", "chest", null, "sweat", Direction.Place.OUT)
			: Direction.of("serious", "hips", "nod", null, Direction.Place.OUT);
		Assistant.say(player, line(backLines(kind), Worry.fresh(who, backLines(kind), backLines(kind).size()), player.getPlainTextName(), killer), direction);
	}

	/**
	 * What she would warn of near this player, as she would name it, or null. A Nemesis of theirs counts for as long as it hunts
	 * them; the thing that killed them counts while the death is held.
	 */
	static Sighting near(ServerPlayer player) {
		if (!on()) {
			return null;
		}
		AssistantData data = data(player);
		boolean fresh = held(data.diedAt, System.currentTimeMillis()) && !data.grudge.isBlank();
		List<Grudge> nemeses = Profiles.of(player).get(NemesisData.KEY).grudges;
		if (!fresh && nemeses.isEmpty()) {
			return null;
		}
		if (fresh && data.grudgePlayer) {
			for (ServerPlayer other : player.level().players()) {
				if (other != player && !other.isSpectator() && other.distanceTo(player) <= RANGE && matches(data.grudge, other.getPlainTextName())) {
					return new Sighting(Kind.PLAYER, other.getPlainTextName());
				}
			}
		}
		// A player killed them, but their Nemeses still hunt them.
		boolean creature = fresh && !data.grudgePlayer;
		List<String> names = new ArrayList<>();
		for (Grudge grudge : nemeses) {
			if (grudge.name != null) {
				names.add(grudge.name);
			}
		}
		if (!creature && names.isEmpty()) {
			return null;
		}
		// Only what she could name is gathered: a Nemesis, or the kind of creature that did it.
		for (LivingEntity near : player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(RANGE),
			mob -> mob.isAlive() && !(mob instanceof ServerPlayer) && (!names.isEmpty() && Nemeses.isNemesis(mob) || creature && matches(data.grudge, Mobs.plainName(mob))))) {
			Sighting sighting = sighting(Nemeses.isNemesis(near), Mobs.plainName(near), names, creature ? data.grudge : "");
			if (sighting != null) {
				return sighting;
			}
		}
		return null;
	}

	/**
	 * What she would warn of in a creature she sees, or null. {@code nemeses} are the names of the player's Nemeses and
	 * {@code grudge} the kind of creature she holds their death against, or nothing.
	 */
	static Sighting sighting(boolean nemesis, String seen, List<String> nemeses, String grudge) {
		if (nemesis) {
			for (String name : nemeses) {
				if (matches(name, seen)) {
					return new Sighting(Kind.NEMESIS, name);
				}
			}
		}
		return matches(grudge, seen) ? new Sighting(Kind.CREATURE, Surroundings.counted(Surroundings.plain(seen), 1)) : null;
	}

	/** Something she holds a grudge against, near the player, and how she names it. */
	record Sighting(Kind kind, String name) {
		String line(int pick, String player) {
			return Grudges.line(nearLines(kind), pick, player, name);
		}
	}
}
