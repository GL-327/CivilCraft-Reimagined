package com.civilcraft.items.ability.signature;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.hud.ActionBar;
import com.civilcraft.core.text.Txt;
import com.civilcraft.items.Abilities;
import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.CustomItems;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.items.ability.slayer.PlayerState;
import com.civilcraft.items.relic.Relics;
import com.civilcraft.politics.Government;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.DamageEvents;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Displays;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.Shockwave;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Telegraph;
import com.civilcraft.vfx.Xf;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** The Gavel: hits build Verdict on the target, Sentence brings the hammer down and spends it. */
public final class Gavel {
	public static final String ID = "the_gavel";

	private static final int MAX_VERDICT = 5;
	private static final int VERDICT_TICKS = 200;
	private static final int TRACKED = 24;
	private static final double SENTENCE_RANGE = 24;
	private static final double SENTENCE_RADIUS = 3;
	private static final int WINDUP = 20;
	private static final int STUN_TICKS = 20;
	private static final float GAVEL_SCALE = 6f;
	private static final double JUDGE_COOLDOWN = 6;

	private static final class Verdict {
		int stacks;
		long until;
		@Nullable Scene bars;
	}

	private static final PlayerState<Map<UUID, Verdict>> VERDICTS = PlayerState.of(HashMap::new, map -> map.values().forEach(verdict -> {
		if (verdict.bars != null) {
			verdict.bars.stop();
		}
	}));

	private Gavel() {
	}

	/** One weapon hit plus 0.6 per Verdict stack, at most 4. */
	public static double sentenceMultiplier(int verdict) {
		return Math.min(4.0, 1.0 + 0.6 * verdict);
	}

	public static void init() {
		DamageEvents.BEFORE_HIT.register(strike -> {
			ServerPlayer player = strike.player();
			if (player == null || Gear.weaponForm(player, ID) == 0) {
				return;
			}
			if (Relics.isNemesis(strike.victim())) {
				strike.addPercent(25);
			}
			if (sittingJudge(player)) {
				strike.addPercent(10);
			}
		});
	}

	private static boolean sittingJudge(ServerPlayer player) {
		return player.isPassenger() && Government.isJudge(player.getUUID());
	}

	public static boolean objection(AbilityUse use) {
		LivingEntity target = use.context().target();
		if (target == null) {
			return false;
		}
		Map<UUID, Verdict> map = VERDICTS.get(use.player());
		long now = Tasks.tick();
		map.values().removeIf(verdict -> verdict.until <= now && stop(verdict));
		if (map.size() >= TRACKED && !map.containsKey(target.getUUID())) {
			return false;
		}
		Verdict verdict = map.computeIfAbsent(target.getUUID(), id -> new Verdict());
		verdict.stacks = Math.min(MAX_VERDICT, verdict.until > now ? verdict.stacks + 1 : 1);
		verdict.until = now + VERDICT_TICKS;
		bars(target, verdict);
		return true;
	}

	private static boolean stop(Verdict verdict) {
		if (verdict.bars != null) {
			verdict.bars.stop();
		}
		return true;
	}

	/** Small gold bars stacked above the target's head, one per Verdict. */
	private static void bars(LivingEntity target, Verdict verdict) {
		if (verdict.bars != null) {
			verdict.bars.stop();
		}
		Scene scene = Scene.on(target);
		for (int i = 0; i < verdict.stacks; i++) {
			scene.add(Displays.fullBright(Displays.item(new ItemStack(Items.GOLD_INGOT), Xf.at(0, target.getBbHeight() + 0.35 + i * 0.16, 0).scale(0.4f))));
		}
		verdict.bars = scene.lifetime(VERDICT_TICKS).start();
	}

	public static boolean sentence(AbilityUse use) {
		ServerPlayer player = use.player();
		LivingEntity target = Gear.aimedEnemy(player, SENTENCE_RANGE);
		if (target == null) {
			ActionBar.flash(player, Txt.of("&cNo target in sight"), 30);
			return false;
		}
		ServerLevel level = player.level();
		Map<UUID, Verdict> map = VERDICTS.get(player);
		Verdict verdict = map.remove(target.getUUID());
		int stacks = verdict != null && verdict.until > Tasks.tick() ? verdict.stacks : 0;
		if (verdict != null) {
			stop(verdict);
		}
		Vec3 spot = target.position();
		double hit = Damage.meleeBase(player) * sentenceMultiplier(stacks);
		ItemStack model = CustomItems.stack(ID, 1);
		Telegraph.circle(level, spot, SENTENCE_RADIUS, WINDUP, 0xFF2222).onFire(() -> slam(player, level, spot, hit));
		descend(level, spot, model);
		if (sittingJudge(player)) {
			Tasks.later(1, () -> Abilities.capCooldown(player, use.stack(), use.item(), use.ability(), JUDGE_COOLDOWN));
		}
		return true;
	}

	/** The giant gavel rises over the ring and falls with the telegraph's last ticks. */
	private static void descend(ServerLevel level, Vec3 spot, ItemStack model) {
		Scene scene = Scene.at(level, spot);
		var gavel = scene.add(Displays.fullBright(Displays.item(model, Xf.at(0, 9, 0).scale(GAVEL_SCALE).rotX(-70))));
		scene.at(1, () -> scene.tween(gavel, Xf.at(0, 11, 0).scale(GAVEL_SCALE).rotX(-110), WINDUP - 6));
		scene.at(WINDUP - 4, () -> scene.tween(gavel, Xf.at(0, GAVEL_SCALE * 0.6, 0).scale(GAVEL_SCALE).rotX(0), 4));
		scene.lifetime(WINDUP + 12).start();
	}

	private static void slam(ServerPlayer player, ServerLevel level, Vec3 spot, double hit) {
		Shockwave.ring(level, spot, SENTENCE_RADIUS + 1, Shockwave.Options.DEFAULT);
		Sfx.impactStack(level, spot, 1.6f);
		Sfx.play(level, spot, SoundEvents.ANVIL_LAND, 1.4f, 0.5f);
		if (!player.isAlive()) {
			return;
		}
		for (LivingEntity enemy : Damage.area(level, spot, SENTENCE_RADIUS, player, Hit.melee(hit).knockback(0.5).ignoringIFrames(), Gear.enemies(player))) {
			Gear.slow(enemy, 100, STUN_TICKS);
		}
	}
}
