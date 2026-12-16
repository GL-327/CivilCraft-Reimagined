package com.civilcraft.world.copies;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.text.Txt;
import com.civilcraft.mobs.Mobs;
import com.civilcraft.stats.damage.DamageEvents;
import com.civilcraft.vfx.Sfx;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * How aware a copy is of somebody in it. It rises with time, digging and killing and falls beside a tunnel. First stranger
 * things come, then what hunts there, then whatever holds the way down goes looking for them itself.
 */
public final class Notice {
	enum Stage {
		UNSEEN("&7Unseen", 0), WATCHED("&eWatched", 35), HUNTED("&6Hunted", 70), FOUND("&cFound", 100);

		final String word;
		final int from;

		Stage(String word, int from) {
			this.word = word;
			this.from = from;
		}
	}

	private static final class Mark {
		Copy copy;
		double level;
		Stage stage = Stage.UNSEEN;
		long nextHunt;
	}

	private static final double MINUTES_FIRST = 60;
	private static final double MINUTES_LAST = 15;
	private static final double FOR_KILL = 0.35;
	private static final double FOR_BLOCK = 0.05;
	private static final double EASED = 0.6;
	private static final int BESIDE_TUNNEL = 40;
	private static final int HUNT_EVERY = 20 * 100;
	private static final double AFTER_FOUND = 45;

	private static final Map<UUID, Mark> MARKS = new HashMap<>();

	private Notice() {
	}

	static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(server -> Tasks.every(20, Notice::tick));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> MARKS.clear());
		DamageEvents.MOB_KILLED.register((killer, mob, profile, shares) -> {
			if (killer != null) {
				add(killer, FOR_KILL);
			}
		});
		PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, entity) -> {
			if (player instanceof ServerPlayer digger) {
				add(digger, FOR_BLOCK);
			}
		});
	}

	private static void add(ServerPlayer player, double amount) {
		Mark mark = MARKS.get(player.getUUID());
		if (mark != null && Copies.of(player.level()) == mark.copy && !player.isCreative()) {
			mark.level = Math.min(100, mark.level + amount);
		}
	}

	static void forget(ServerPlayer player) {
		MARKS.remove(player.getUUID());
	}

	/** Seconds until a copy has found somebody who only stands about. */
	static double seconds(Copy copy) {
		return 60 * (MINUTES_FIRST + (MINUTES_LAST - MINUTES_FIRST) * copy.depth());
	}

	private static void tick() {
		for (ServerPlayer player : Tasks.server().getPlayerList().getPlayers()) {
			Copy copy = Copies.of(player.level());
			Mark mark = MARKS.get(player.getUUID());
			if (copy == null || copy.hunter() == null) {
				if (mark != null && (mark.level -= EASED) <= 0) {
					MARKS.remove(player.getUUID());
				}
				continue;
			}
			if (player.isSpectator() || player.isCreative() || !player.isAlive()) {
				continue;
			}
			if (mark == null || mark.copy != copy) {
				double carried = mark == null ? 0 : mark.level / 2;
				mark = new Mark();
				mark.copy = copy;
				mark.level = carried;
				MARKS.put(player.getUUID(), mark);
			}
			boolean sheltered = besideTunnel(player, copy);
			mark.level = Math.clamp(mark.level + (sheltered ? -EASED : 100 / seconds(copy)), 0, 100);
			react(player, (ServerLevel) player.level(), copy, mark);
		}
	}

	private static boolean besideTunnel(ServerPlayer player, Copy copy) {
		if (!CopyWorlds.isOpen(copy)) {
			return false;
		}
		CopySites sites = CopyWorlds.sites(copy);
		BlockPos at = player.blockPosition();
		return sites.arrival().closerThan(at, BESIDE_TUNNEL)
			|| CopyState.world(copy).downRepaired && sites.bossPlaces().stream().anyMatch(place -> place.zone("tunnel").closerThan(at, 20));
	}

	private static void react(ServerPlayer player, ServerLevel level, Copy copy, Mark mark) {
		Stage stage = Stage.UNSEEN;
		for (Stage each : Stage.values()) {
			if (mark.level >= each.from) {
				stage = each;
			}
		}
		if (stage.ordinal() > mark.stage.ordinal()) {
			switch (stage) {
				case WATCHED -> Txt.send(player, "&7Something in this copy has started to pay attention to you.");
				case HUNTED -> Txt.send(player, "&6It is sending something after you.");
				default -> {
				}
			}
			Sfx.playTo(player, SoundEvents.AMBIENT_CAVE.value(), 1f, 0.7f);
			mark.nextHunt = Tasks.tick() + 60;
		}
		mark.stage = stage;
		if (stage == Stage.HUNTED && Tasks.tick() >= mark.nextHunt) {
			mark.nextHunt = Tasks.tick() + HUNT_EVERY;
			hunt(player, level, copy, 1);
		} else if (stage == Stage.FOUND) {
			mark.level = AFTER_FOUND;
			mark.stage = Stage.WATCHED;
			found(player, level, copy);
		}
	}

	private static void found(ServerPlayer player, ServerLevel level, Copy copy) {
		if (BossPlaces.ready(copy) && player.onGround()) {
			Txt.title(player, "&4Found", "&7It has come for you itself", 5, 50, 15);
			Tasks.later(60, () -> {
				if (player.isAlive() && player.level() == level && BossPlaces.ready(copy)) {
					BossPlaces.start(copy, level, player.position());
				}
			});
			return;
		}
		Txt.title(player, "&4Found", "&7They all know where you are", 5, 50, 15);
		hunt(player, level, copy, 3);
	}

	/**
	 * Puts the copy's hunter somewhere behind its prey, or as near to behind as the ground allows: it looks straight back first and
	 * then further and further round, closer in each time, so a cliff or a wall never saves anybody.
	 */
	static void hunt(ServerPlayer player, ServerLevel level, Copy copy, int count) {
		if (copy.hunter() == null) {
			return;
		}
		for (int i = 0; i < count; i++) {
			BlockPos spot = null;
			for (int attempt = 0; attempt < 14 && spot == null; attempt++) {
				double turn = (attempt + 1) / 2 * 26 * (attempt % 2 == 0 ? 1 : -1) + (player.getRandom().nextDouble() - 0.5) * 20;
				double angle = Math.toRadians(player.getYRot() - 90 + turn), far = 22 - attempt;
				spot = Packs.standable(level, (int) Math.floor(player.getX() + Math.cos(angle) * far), player.getBlockY(), (int) Math.floor(player.getZ() + Math.sin(angle) * far));
			}
			if (spot == null) {
				spot = Landing.near(level, player.getBlockX(), player.getBlockZ(), 24, pos -> !pos.closerThan(player.blockPosition(), 5));
			}
			if (spot == null) {
				// Nothing to stand on round somebody in a net or in the air. It comes from where the nearest of the others stands.
				spot = level.getEntitiesOfClass(Mob.class, new AABB(player.blockPosition()).inflate(72), mob -> mob.entityTags().contains(Packs.TAG)).stream()
					.min(Comparator.comparingDouble(player::distanceToSqr)).map(Mob::blockPosition).orElse(null);
			}
			if (spot == null) {
				continue;
			}
			Mob mob = Packs.spawn(copy, copy.hunter(), level, Vec3.atBottomCenterOf(spot), 4, 4);
			mob.setTarget(player);
			mob.addTag(Packs.HUNTER_TAG);
			Sfx.play(level, mob.position(), SoundEvents.WARDEN_AGITATED, 1.2f, 1.3f);
		}
	}

	/** The word for the sidebar, or an empty line where nothing is looking. */
	public static String word(ServerPlayer player) {
		Mark mark = MARKS.get(player.getUUID());
		return mark == null || Copies.of(player.level()) != mark.copy ? "" : mark.stage.word;
	}

	static void set(ServerPlayer player, double level) {
		Copy copy = Copies.of(player.level());
		if (copy != null) {
			Mark mark = MARKS.computeIfAbsent(player.getUUID(), id -> new Mark());
			mark.copy = copy;
			mark.level = Math.clamp(level, 0, 100);
		}
	}

	/** True once the copy is paying attention, so what comes through is worse. */
	static boolean watched(ServerPlayer player) {
		Mark mark = MARKS.get(player.getUUID());
		return mark != null && mark.stage != Stage.UNSEEN;
	}
}
