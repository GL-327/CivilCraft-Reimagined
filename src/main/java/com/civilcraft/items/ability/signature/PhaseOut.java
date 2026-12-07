package com.civilcraft.items.ability.signature;

import com.civilcraft.core.Ids;
import com.civilcraft.core.Tasks;
import com.civilcraft.core.hud.ActionBar;
import com.civilcraft.core.text.Txt;
import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.CustomItems;
import com.civilcraft.items.ability.slayer.PlayerState;
import com.civilcraft.stats.Mana;
import com.civilcraft.stats.PlayerStats;
import com.civilcraft.stats.Stat;
import com.civilcraft.stats.Vitals;
import com.civilcraft.stats.damage.CombatMath;
import com.civilcraft.stats.damage.DamageEvents;
import com.civilcraft.vfx.Displays;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Xf;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** The Ender Phase Helmet: a hit that would leave you near death is negated and you blink away, leaving an afterimage. */
public final class PhaseOut {
	public static final String ID = "ender_phase_helmet";

	private static final double THRESHOLD = 0.30;
	private static final int COOLDOWN_TICKS = 800;
	private static final int INTANGIBLE_TICKS = 24;
	private static final int AFTERIMAGE_TICKS = 40;
	private static final double BLINK = 6;
	private static final double STEP_RANGE = 12;
	private static final double LURE_RADIUS = 16;
	private static final double STEP_MANA = 50;
	private static final int STEP_COOLDOWN_TICKS = 240;

	private static final class Phase {
		long ready;
		long intangibleUntil;
		long stepReady;
	}

	private static final PlayerState<Phase> PHASES = PlayerState.of(Phase::new);

	private PhaseOut() {
	}

	/** Whether a hit of {@code damage} would take a player at {@code hp} of {@code maxHp} below the line. */
	public static boolean wouldDrop(double hp, double maxHp, double damage) {
		return hp - damage < maxHp * THRESHOLD;
	}

	public static void init() {
		initStep();
		DamageEvents.BEFORE_HIT.register(strike -> {
			if (!(strike.victim() instanceof ServerPlayer player) || !wearing(player)) {
				return;
			}
			Phase phase = PHASES.get(player);
			long now = Tasks.tick();
			if (now < phase.intangibleUntil) {
				strike.multiply(0);
				return;
			}
			double expected = CombatMath.afterDefense(strike.base(), PlayerStats.get(player, Stat.DEFENSE));
			if (now >= phase.ready && wouldDrop(Vitals.hp(player), Vitals.maxHp(player), expected)) {
				strike.multiply(0);
				phase.ready = now + COOLDOWN_TICKS;
				phase.intangibleUntil = now + INTANGIBLE_TICKS;
				Tasks.later(0, () -> blinkBack(player));
			}
		});
	}

	/** A helmet cannot take clicks through the ability framework, so Phase Step listens for the sneak click itself, ahead of the held item. */
	public static void initStep() {
		Identifier early = Ids.of("phase_step");
		UseItemCallback.EVENT.addPhaseOrdering(early, Event.DEFAULT_PHASE);
		UseItemCallback.EVENT.register(early, (player, level, hand) ->
			player instanceof ServerPlayer sp && hand == InteractionHand.MAIN_HAND && sp.isShiftKeyDown() && wearing(sp) && step(sp)
				? InteractionResult.SUCCESS_SERVER : InteractionResult.PASS);
	}

	private static boolean wearing(ServerPlayer player) {
		return ID.equals(CustomItems.idOf(player.getItemBySlot(EquipmentSlot.HEAD)));
	}

	/** The handler of the ability entry: the work is done in the damage event, this exists for the tooltip. */
	public static boolean onEvents(AbilityUse use) {
		return false;
	}

	private static void blinkBack(ServerPlayer player) {
		if (!player.isAlive()) {
			return;
		}
		ServerLevel level = player.level();
		Vec3 start = player.position();
		Vec3 look = player.getLookAngle();
		Vec3 back = new Vec3(-look.x, 0, -look.z).normalize();
		Vec3 end = start;
		for (double d = 0.5; d <= BLINK; d += 0.5) {
			Vec3 offset = back.scale(d);
			if (!level.noCollision(player, player.getBoundingBox().move(offset))) {
				break;
			}
			end = start.add(offset);
		}
		afterimage(player, start);
		trail(level, start, end);
		player.teleportTo(end.x, end.y, end.z);
		player.resetFallDistance();
		ActionBar.flash(player, Txt.of("&5Phase Out"), 30);
	}

	/** The wearer's armor standing where they were, which every mob nearby goes for. */
	private static void afterimage(ServerPlayer player, Vec3 spot) {
		ServerLevel level = player.level();
		Scene scene = Scene.at(level, spot);
		EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
		double[] heights = {1.72, 1.2, 0.7, 0.15};
		for (int i = 0; i < slots.length; i++) {
			ItemStack piece = player.getItemBySlot(slots[i]).copy();
			if (!piece.isEmpty()) {
				scene.add(Displays.glow(Displays.fullBright(Displays.item(piece, Xf.at(0, heights[i], 0).scale(i == 0 ? 0.9f : 0.8f), i == 0 ? ItemDisplayContext.HEAD : ItemDisplayContext.FIXED)), 0x9C6BFF));
			}
		}
		scene.lifetime(AFTERIMAGE_TICKS).start();
		Tasks.Handle lure = Tasks.every(5, () -> {
			for (Mob mob : level.getEntitiesOfClass(Mob.class, net.minecraft.world.phys.AABB.ofSize(spot, LURE_RADIUS * 2, LURE_RADIUS * 2, LURE_RADIUS * 2), m -> m instanceof Enemy || m.getTarget() == player)) {
				mob.setTarget(null);
				mob.getNavigation().moveTo(spot.x, spot.y, spot.z, 1.3);
			}
		});
		Tasks.later(AFTERIMAGE_TICKS, lure::cancel);
	}

	private static void trail(ServerLevel level, Vec3 from, Vec3 to) {
		Sfx.line(level, from.add(0, 1, 0), to.add(0, 1, 0), ParticleTypes.REVERSE_PORTAL, 0.3);
		Sfx.sphere(level, from.add(0, 1, 0), 0.8, ParticleTypes.PORTAL, 24);
		Sfx.play(level, from, SoundEvents.ENDERMAN_TELEPORT, 1f, 0.8f);
	}

	/** Phase Step: blink to the block in sight, if two blocks of air are free there. */
	private static boolean step(ServerPlayer player) {
		ServerLevel level = player.level();
		Phase phase = PHASES.get(player);
		if (Tasks.tick() < phase.stepReady) {
			ActionBar.flash(player, Txt.of("&cPhase Step ready in &c" + Txt.num(Math.ceil((phase.stepReady - Tasks.tick()) / 2.0) / 10) + "s"), 30);
			return false;
		}
		if (!(player.pick(STEP_RANGE, 1f, false) instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) {
			return false;
		}
		BlockPos stand = hit.getBlockPos().relative(hit.getDirection());
		Vec3 end = Vec3.atBottomCenterOf(stand);
		if (!level.noCollision(player, player.getBoundingBox().move(end.subtract(player.position())))) {
			ActionBar.flash(player, Txt.of("&cNo room to step there"), 30);
			return false;
		}
		if (!Mana.spend(player, STEP_MANA)) {
			ActionBar.flash(player, Txt.of("&cNot enough mana"), 30);
			return false;
		}
		phase.stepReady = Tasks.tick() + STEP_COOLDOWN_TICKS;
		trail(level, player.position(), end);
		player.teleportTo(end.x, end.y, end.z);
		player.resetFallDistance();
		Sfx.play(level, end, SoundEvents.ENDERMAN_TELEPORT, 1f, 1.2f);
		return true;
	}
}
