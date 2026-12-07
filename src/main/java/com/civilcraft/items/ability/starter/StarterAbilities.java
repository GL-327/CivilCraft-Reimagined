package com.civilcraft.items.ability.starter;

import com.civilcraft.core.Tasks;
import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.ability.BowShots;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.items.ability.slayer.PlayerState;
import com.civilcraft.stats.PlayerStats;
import com.civilcraft.stats.Stat;
import com.civilcraft.stats.Vitals;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.DamageEvents;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Displays;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.Slash;
import com.civilcraft.vfx.Xf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

/** The Wildstalker and Ironbark set bonuses, Feral Blade and Ashwood Bow. */
public final class StarterAbilities {
	public static final String WILDSTALKER = "wildstalker";
	public static final String IRONBARK = "ironbark";

	private static final int PREY_MAX = 5;
	private static final double PREY_STRENGTH = 3;
	private static final int PREY_TICKS = 400;
	private static final double BARK_REDUCTION = 0.7;
	private static final double SHELL_THRESHOLD = 0.1;
	private static final int CLAW = 0xFF3322;

	private static final class Prey {
		int stacks;
		long until;
	}

	private static final PlayerState<Prey> PREY = PlayerState.of(Prey::new);
	private static final PlayerState<Gear.Streak> RENDS = PlayerState.of(Gear.Streak::new);

	private StarterAbilities() {
	}

	public static void init() {
		PlayerStats.addSource((player, out) -> {
			Prey prey = PREY.peek(player.getUUID());
			if (prey != null && prey.stacks > 0) {
				out.add(Stat.STRENGTH, PREY_STRENGTH * prey.stacks);
			}
		});
		DamageEvents.MOB_KILLED.register((killer, mob, profile, shares) -> {
			if (killer != null && profile.tier() > 0 && Gear.setForm(killer, WILDSTALKER) > 0) {
				scentOfPrey(killer);
			}
		});
		DamageEvents.BEFORE_HIT.register(strike -> {
			if (strike.victim() instanceof ServerPlayer player && strike.attacker() != null && barkSkinActive(player)) {
				strike.multiply(BARK_REDUCTION);
			}
		});
		DamageEvents.AFTER_HIT.register((victim, attacker, amount, crit, kind) -> {
			if (victim instanceof ServerPlayer player && attacker != null && barkSkinActive(player)
				&& amount / BARK_REDUCTION >= Vitals.maxHp(player) * SHELL_THRESHOLD) {
				shell(player);
			}
		});
		BowShots.FULL_DRAW.register((shooter, arrow) -> {
			if (Gear.weaponForm(shooter, "ashwood_bow") > 0) {
				for (double angle : BowShots.fan(2, 10)) {
					BowShots.extraArrow(shooter, arrow, angle, 0.6);
				}
			}
		});
	}

	private static void scentOfPrey(ServerPlayer player) {
		Prey prey = PREY.get(player);
		prey.stacks = Math.min(PREY_MAX, prey.stacks + 1);
		long until = Tasks.tick() + PREY_TICKS;
		prey.until = until;
		PlayerStats.invalidate(player);
		Slash.arc(player.level(), player.getEyePosition(), player.getYRot() + (prey.stacks % 2 == 0 ? 25 : -25), -10 + prey.stacks * 5,
			2.6, 100, new ItemStack(Items.IRON_SWORD), new Slash.Options(4, CLAW, true));
		Tasks.later(PREY_TICKS, () -> {
			if (prey.until == until && prey.stacks > 0) {
				prey.stacks = 0;
				PlayerStats.invalidate(player);
			}
		});
	}

	private static boolean barkSkinActive(ServerPlayer player) {
		return player.isShiftKeyDown() && Gear.setForm(player, IRONBARK) > 0;
	}

	/** Oak logs snap in around the player for half a second. */
	private static void shell(ServerPlayer player) {
		ServerLevel level = player.level();
		Scene scene = Scene.at(level, player.position());
		for (int i = 0; i < 8; i++) {
			double angle = Math.PI * 2 * i / 8;
			var log = scene.add(Displays.block(Blocks.OAK_LOG.defaultBlockState(), Xf.at(Math.cos(angle) * 2.2 - 0.2, 0.6, Math.sin(angle) * 2.2 - 0.2).scale(0.4f, 1.2f, 0.4f)));
			scene.at(1, () -> scene.tween(log, Xf.at(Math.cos(angle) * 0.85 - 0.2, 0.3, Math.sin(angle) * 0.85 - 0.2).scale(0.4f, 1.5f, 0.4f), 3));
		}
		scene.lifetime(10).start();
	}

	/** Every fourth hit on the same target lands half again as hard. */
	public static boolean feralRend(AbilityUse use) {
		ServerPlayer player = use.player();
		LivingEntity target = use.context().target();
		if (target == null || !RENDS.get(player).advance(target.getUUID(), 4)) {
			return false;
		}
		for (int i = -1; i <= 1; i++) {
			Slash.arc(player.level(), player.getEyePosition().add(0, 0.25 * i, 0), player.getYRot(), -12 * i, 3, 110,
				player.getMainHandItem(), new Slash.Options(4, CLAW, i == 0));
		}
		Damage.deal(target, player, Hit.trueDamage(use.context().amount() * 0.5).ignoringIFrames());
		return true;
	}
}
