package com.civilcraft.world.copies;

import com.civilcraft.core.text.Txt;
import com.civilcraft.mobs.MobType;
import com.civilcraft.mobs.boss.Move;
import com.civilcraft.world.boss.Rewards;
import com.civilcraft.world.boss.WorldBossFight;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * What stands at a copy's way down. It is a world boss with its strength read from the copy's depth: {@link #pct} says what a
 * hit takes out of somebody in that copy's own armour. Beating it opens the next copy to everyone who was in the fight.
 */
public abstract class CopyBoss extends WorldBossFight {
	private static final double HP_FIRST = 16_000;
	private static final double HP_LAST = 1_900_000;
	private static final double HP_PER_EXTRA = 0.65;

	protected final Copy copy;

	protected CopyBoss(Copy copy, MobType type, ServerLevel level, Vec3 centre, int participants, Rewards.Rare... rares) {
		super(type, new Rewards.Table(copy.part(), new int[] {3, 2, 1}, new double[] {1, 1, 1}, coins(copy), List.of(rares)), copy.colour, level, centre, participants);
		this.copy = copy;
		withoutArena();
		emerge(60);
	}

	private static long[] coins(Copy copy) {
		long best = Math.round(8_000 * Math.pow(40, copy.depth()));
		return new long[] {best, best * 6 / 10, best / 4};
	}

	/** A boss's creature. Its health is set by the copy's depth, so only its shape and speed are given here. */
	public static MobType body(String id, String name, net.minecraft.world.entity.EntityType<? extends net.minecraft.world.entity.Mob> entity, double scale) {
		return MobType.define(id, entity).name(name).family(com.civilcraft.mobs.Family.OTHER).hp(100).scale(scale);
	}

	/** Something it leaves now and then, likelier the more of the fight somebody did. */
	public static Rewards.Rare rare(String item, double chance) {
		return new Rewards.Rare(item, chance, chance / 3);
	}

	/** Raw damage that takes this share of the health of somebody dressed for the copy. */
	protected final double pct(double percent) {
		double hp = 100 + 615 * copy.power(), defense = 433 * copy.power();
		return percent * hp * (1 + defense / 100) / 100;
	}

	@Override
	protected double bodyHp(int participants) {
		return HP_FIRST * Math.pow(HP_LAST / HP_FIRST, copy.depth()) * (1 + HP_PER_EXTRA * (Math.max(1, participants) - 1));
	}

	/** Adds a move with its wind-up and rest in seconds. */
	protected final void move(Move move, double windup, double cooldown) {
		move(move.windup(windup).cooldown(cooldown));
	}

	@Override
	protected void onDefeat() {
		BossPlaces.beaten(this);
	}

	/** Everyone who should have the win: in the place, or with damage on the boss. */
	final List<ServerPlayer> winners() {
		var shares = com.civilcraft.stats.damage.Damage.shares(boss());
		return level().players().stream().filter(player -> shares.containsKey(player.getUUID())
			|| !player.isSpectator() && player.position().distanceTo(centre()) < COUNT_RADIUS).toList();
	}

	/** Where a move lands, worked out as it starts. */
	@FunctionalInterface
	public interface Spots {
		List<Vec3> of(net.minecraft.world.entity.LivingEntity target);
	}

	/** Marks circles and strikes whoever is still in one. {@code block} breaks out of each as it lands, or nothing when it is null. */
	protected final Move circles(String name, int colour, double radius, double percent, net.minecraft.world.level.block.state.@org.jspecify.annotations.Nullable BlockState block, Spots spots) {
		return Move.of(name, (fight, target, windup) -> {
			fight.cue(net.minecraft.sounds.SoundEvents.EVOKER_PREPARE_ATTACK, 0.8f);
			for (Vec3 at : spots.of(target)) {
				com.civilcraft.vfx.Telegraph mark = com.civilcraft.vfx.Telegraph.circle(level(), at, radius, windup, colour);
				fight.mark(mark, () -> {
					fight.hit(mark, pct(percent), 0.6, at);
					if (block != null) {
						com.civilcraft.vfx.Erupt.spikes(level(), at, radius, Math.max(3, (int) (radius * 1.6)), block, new com.civilcraft.vfx.Erupt.Options(2.4f, 0.9f, 12, 6));
					}
				});
			}
		});
	}

	/** Marks lanes, each given as its two ends one after the other, and strikes whoever is in one. */
	protected final Move lanes(String name, int colour, double width, double percent, Spots ends) {
		return Move.of(name, (fight, target, windup) -> {
			fight.cue(net.minecraft.sounds.SoundEvents.EVOKER_PREPARE_SUMMON, 1.1f);
			List<Vec3> points = ends.of(target);
			for (int i = 0; i + 1 < points.size(); i += 2) {
				Vec3 from = points.get(i), to = points.get(i + 1);
				com.civilcraft.vfx.Telegraph mark = com.civilcraft.vfx.Telegraph.line(level(), from, to, width, windup, colour);
				fight.mark(mark, () -> {
					fight.hit(mark, pct(percent), 0.5, from);
					com.civilcraft.vfx.Beam.fire(level(), from.add(0, 0.6, 0), to.add(0, 0.6, 0), new com.civilcraft.vfx.Beam.Options(colour, (float) width * 0.3f, 8, true));
				});
			}
		});
	}

	/** Every player in the fight, where they stand. */
	protected final List<Vec3> everyone() {
		return present().stream().map(player -> new Vec3(player.getX(), player.getY(), player.getZ())).toList();
	}

	/** {@code count} spots round a middle. */
	protected static List<Vec3> round(Vec3 middle, int count, double radius, double turn) {
		List<Vec3> spots = new java.util.ArrayList<>();
		for (int i = 0; i < count; i++) {
			double a = turn + Math.PI * 2 * i / count;
			spots.add(middle.add(Math.cos(a) * radius, 0, Math.sin(a) * radius));
		}
		return spots;
	}

	/** Puts some of the copy's creatures into the fight. They go when it ends. */
	protected final void call(MobType type, int count, double radius) {
		for (Vec3 at : round(boss().position(), count, radius, boss().getRandom().nextDouble() * 6)) {
			net.minecraft.world.entity.Mob mob = com.civilcraft.mobs.Mobs.spawn(type, level(), at.add(0, 0.5, 0), owner());
			com.civilcraft.mobs.Mobs.setMaxHp(mob, com.civilcraft.mobs.MobTiers.maxHp(type.maxHp(), copy.mobLevel(), 1));
		}
	}

	protected final void say(String line) {
		for (ServerPlayer player : present()) {
			Txt.actionBar(player, line);
		}
	}

	public final Copy copy() {
		return copy;
	}
}
