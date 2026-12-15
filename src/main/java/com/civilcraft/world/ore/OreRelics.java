package com.civilcraft.world.ore;

import static com.civilcraft.stats.Stat.CRIT_CHANCE;
import static com.civilcraft.stats.Stat.DEFENSE;
import static com.civilcraft.stats.Stat.MINING_FORTUNE;
import static com.civilcraft.stats.Stat.MINING_SPEED;

import com.civilcraft.core.Tasks;
import com.civilcraft.items.CustomItem;
import com.civilcraft.items.CustomItems;
import com.civilcraft.items.ItemKind;
import com.civilcraft.items.ability.gather.Buffs;
import com.civilcraft.items.relic.Relics;
import com.civilcraft.stats.StatMap;
import com.civilcraft.vfx.Sfx;
import java.util.List;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

/**
 * What the element relics do past their stats. Each one lends the carrier a little of its element's nature, read from the
 * relic bag by the chip: Kerrite is at home in rock, Sulphine burns clean, Vantite keeps an edge, Orrel rings back at more of
 * itself, Lumenite gives light, Marrowstone is light, Quarkite only holds together deep and Nullium is almost nothing.
 */
public final class OreRelics {
	public static final String KERRITE = "kerrite_locket";
	public static final String SULPHINE = "sulphine_cage";
	public static final String VANTITE = "vantite_whetstone";
	public static final String ORREL = "orrel_fork";
	public static final String LUMENITE = "lumenite_lens";
	public static final String MARROWSTONE = "marrowstone_feather";
	public static final String QUARKITE = "quarkite_seed";
	public static final String NULLIUM = "nullium_hollow";
	public static final List<String> ALL = List.of(KERRITE, SULPHINE, VANTITE, ORREL, LUMENITE, MARROWSTONE, QUARKITE, NULLIUM);

	/** Ticks between checks. Short, so a fall is caught before it lands. */
	private static final int PERIOD = 5;
	/** How far the tuning fork hears ore. */
	static final int FORK_REACH = 6;
	/** Checks between two rings of the fork, so it is a chime and not a drone. */
	private static final int FORK_EVERY = 16;
	static final int LENS_BELOW = 50;
	static final int SEED_BELOW = 0;
	static final double FEATHER_FALL = 5;

	private static boolean ready;
	private static int beat;

	private OreRelics() {
	}

	public static void init() {
		if (ready) {
			return;
		}
		ready = true;
		Buffs.init();
		ServerLifecycleEvents.SERVER_STARTED.register(server -> Tasks.every(PERIOD, OreRelics::tick));
	}

	private static void tick() {
		beat++;
		for (ServerPlayer player : Tasks.server().getPlayerList().getPlayers()) {
			if (player.isAlive() && !player.isSpectator()) {
				tick(player);
			}
		}
	}

	private static void tick(ServerPlayer player) {
		int y = player.blockPosition().getY();
		int hold = PERIOD + 5;
		if (Relics.has(player, KERRITE) && underground(player)) {
			Buffs.give(player, KERRITE, StatMap.of(DEFENSE, 20), hold);
		}
		if (Relics.has(player, SULPHINE) && player.isOnFire() && !player.isInLava()) {
			player.clearFire();
		}
		if (Relics.has(player, VANTITE) && holdsBlade(player)) {
			Buffs.give(player, VANTITE, StatMap.of(CRIT_CHANCE, 10), hold);
		}
		if (beat % FORK_EVERY == 0 && Relics.has(player, ORREL)) {
			int near = nearestOre(player);
			if (near >= 0) {
				float pitch = 0.6f + 1.2f * (1f - near / (float) (FORK_REACH + 1));
				Sfx.playTo(player, SoundEvents.AMETHYST_BLOCK_CHIME, 1.0f, pitch);
			}
		}
		if (Relics.has(player, LUMENITE) && y < LENS_BELOW) {
			pulse(player, MobEffects.NIGHT_VISION, 260);
		}
		if (Relics.has(player, MARROWSTONE) && !player.onGround() && player.fallDistance > FEATHER_FALL) {
			pulse(player, MobEffects.SLOW_FALLING, 40);
		}
		if (Relics.has(player, QUARKITE) && y < SEED_BELOW) {
			Buffs.give(player, QUARKITE, StatMap.of(MINING_SPEED, 50, MINING_FORTUNE, 15), hold);
		}
		if (Relics.has(player, NULLIUM) && player.isShiftKeyDown()) {
			pulse(player, MobEffects.INVISIBILITY, 30);
		}
	}

	/** Under a roof of rock: below sea level and out of the sky. */
	static boolean underground(ServerPlayer player) {
		return player.blockPosition().getY() < player.level().getSeaLevel() && !player.level().canSeeSky(player.blockPosition());
	}

	private static boolean holdsBlade(ServerPlayer player) {
		CustomItem held = CustomItems.of(player.getMainHandItem());
		return held != null && (held.kind() == ItemKind.SWORD || held.kind() == ItemKind.DAGGER || held.kind() == ItemKind.AXE);
	}

	/** The distance in whole blocks to the nearest void ore within reach, or -1 for none. */
	private static int nearestOre(ServerPlayer player) {
		BlockPos centre = player.blockPosition();
		int best = -1;
		BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
		for (int dx = -FORK_REACH; dx <= FORK_REACH; dx++) {
			for (int dy = -FORK_REACH; dy <= FORK_REACH; dy++) {
				for (int dz = -FORK_REACH; dz <= FORK_REACH; dz++) {
					int d = Math.max(Math.abs(dx), Math.max(Math.abs(dy), Math.abs(dz)));
					if (best >= 0 && d >= best) {
						continue;
					}
					at.set(centre.getX() + dx, centre.getY() + dy, centre.getZ() + dz);
					if (VoidOres.at(player.level(), at) != null) {
						best = d;
					}
				}
			}
		}
		return best;
	}

	private static void pulse(ServerPlayer player, Holder<MobEffect> effect, int ticks) {
		MobEffectInstance existing = player.getEffect(effect);
		if (existing == null || existing.getDuration() < ticks / 2) {
			player.addEffect(new MobEffectInstance(effect, ticks, 0, true, false, false));
		}
	}
}
