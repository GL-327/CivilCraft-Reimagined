package com.civilcraft.items.ability.signature;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.Tester;
import com.civilcraft.core.config.Config;
import com.civilcraft.core.hud.ActionBar;
import com.civilcraft.core.text.Txt;
import com.civilcraft.items.Abilities;
import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.CustomItem;
import com.civilcraft.items.CustomItems;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.items.ability.slayer.PlayerState;
import com.civilcraft.records.Records;
import com.civilcraft.stats.Mana;
import com.civilcraft.stats.Vitals;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Beam;
import com.civilcraft.vfx.Burst;
import com.civilcraft.vfx.Displays;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Shockwave;
import com.civilcraft.world.protect.Protection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The HPEBM channel: hold the use button and the beam ticks five times a second on the first enemy in line, drains mana
 * and builds Heat. Only players who started a channel (or are still cooling) have an entry, and the ticker only walks those.
 */
public final class Beams {
	/** One Mk's beam: range, base damage per tick (ability scaling 1.0), mana and Heat per second, and its look. */
	public record Spec(int range, double tick, double manaPerSecond, double heatPerSecond, int colour, float width, int pierce, boolean focus, int prongs,
		double prongShare, boolean overclock) {
	}

	private static final int PULSE_TICKS = 4;
	private static final double PULSES_PER_SECOND = 20.0 / PULSE_TICKS;
	private static final double MAX_HEAT = 100;
	private static final double COOL_PER_SECOND = 25;
	private static final int LOCKOUT_TICKS = 60;
	private static final int OVERCLOCK_TICKS = 120;
	private static final int OVERCLOCK_LOCKOUT_TICKS = 80;
	private static final double OVERCLOCK_DAMAGE = 1.5;
	private static final double OVERCLOCK_HP_PER_SECOND = 0.03;
	private static final double FOCUS_PER_SECOND = 0.10;
	private static final double FOCUS_MAX = 0.5;
	private static final double PRONG_REACH = 4;
	private static final double VENT_RADIUS = 6;
	private static final double VENT_TICKS = 20;
	private static final double OVERHEAT_BURST_RADIUS = 3;
	private static final int OVERCLOCK_COLOUR = 0xFF9BFF;
	/** Beam damage a block soaks up for each point of its hardness before it breaks. */
	private static final double BURN_PER_HARDNESS = 40;

	public static final Map<String, Spec> SPECS = new HashMap<>();

	static {
		SPECS.put("hpebm_mk1", new Spec(64, 30, 10, 10, 0xFF8A2A, 0.14f, 0, false, 0, 0, false));
		SPECS.put("hpebm_mk2", new Spec(80, 38, 16, 9, 0xFFE23A, 0.18f, 1, false, 0, 0, false));
		SPECS.put("hpebm_mk3", new Spec(100, 55, 24, 8, 0x3AF0FF, 0.22f, 0, true, 0, 0, false));
		SPECS.put("hpebm_mk4", new Spec(128, 105, 36, 8, 0xFFFFFF, 0.26f, 0, true, 2, 0.5, false));
		SPECS.put("hpebm_mk5", new Spec(160, 120, 40, 7, 0xB04CFF, 0.3f, 0, true, 2, 0.7, false));
		SPECS.put("ultra_overclocked_hpebm", new Spec(200, 200, 55, 6, 0xFF4DFF, 0.4f, 0, true, 4, 0.75, true));
	}

	private static final class State {
		double heat;
		long lockUntil;
		long overclockUntil;
		boolean active;
		@Nullable Beam beam;
		boolean beamOverclocked;
		@Nullable UUID focus;
		int focusTicks;
		@Nullable BlockPos burning;
		double burn;
	}

	private static final PlayerState<State> STATES = PlayerState.of(State::new, state -> {
		if (state.beam != null) {
			state.beam.stop();
		}
	});

	private Beams() {
	}

	public static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(server -> Tasks.every(PULSE_TICKS, Beams::tick));
		Tester.onEnable(player -> {
			State state = STATES.peek(player.getUUID());
			if (state != null) {
				state.heat = 0;
				state.lockUntil = 0;
				state.overclockUntil = 0;
			}
		});
	}

	/** Damage multiplier after channelling the same target for {@code seconds}: +10% per second, at most +50%. */
	public static double focusMultiplier(double seconds) {
		return 1 + Math.min(FOCUS_MAX, FOCUS_PER_SECOND * seconds);
	}

	/** The damage of a Mk5 Vent: 20 beam ticks scaled by how much Heat was stored. */
	public static double ventDamage(double tick, double heat) {
		return VENT_TICKS * tick * Math.clamp(heat / MAX_HEAT, 0, 1);
	}

	public static double heat(ServerPlayer player) {
		State state = STATES.peek(player.getUUID());
		return state == null ? 0 : state.heat;
	}

	public static boolean start(AbilityUse use) {
		ServerPlayer player = use.player();
		Spec spec = SPECS.get(use.item().id());
		State state = STATES.get(player);
		boolean tester = Tester.isActive(player);
		if (!tester && Tasks.tick() < state.lockUntil) {
			ActionBar.flash(player, Txt.of("&cOverheated &7" + Txt.num(Math.ceil((state.lockUntil - Tasks.tick()) / 2.0) / 10) + "s"), 20);
			return false;
		}
		if (!tester && Mana.current(player) < spec.manaPerSecond() / PULSES_PER_SECOND) {
			ActionBar.flash(player, Txt.of("&cNot enough mana"), 20);
			return false;
		}
		player.startUsingItem(InteractionHand.MAIN_HAND);
		Records.hpebmFired(player);
		state.active = true;
		Sfx.play(player.level(), player.position(), SoundEvents.BEACON_ACTIVATE, 0.5f, 1.8f);
		return true;
	}

	/** Mk5: dumps all stored Heat as a shockwave around the wielder. */
	public static boolean vent(AbilityUse use) {
		ServerPlayer player = use.player();
		State state = STATES.peek(player.getUUID());
		if (state == null || state.heat < 5) {
			ActionBar.flash(player, Txt.of("&cNo heat to vent"), 20);
			return false;
		}
		Spec spec = SPECS.get(use.item().id());
		double damage = ventDamage(spec.tick(), state.heat);
		state.heat = 0;
		ServerLevel level = player.level();
		Vec3 centre = player.position();
		Shockwave.ring(level, centre, VENT_RADIUS, Shockwave.Options.DEFAULT);
		Burst.sphere(level, centre.add(0, 1, 0), VENT_RADIUS * 0.7, Displays.glass(0xA64DFF), Burst.Options.DEFAULT);
		Sfx.sphere(level, centre.add(0, 1, 0), VENT_RADIUS * 0.6, ParticleTypes.WITCH, 60);
		Sfx.play(level, centre, SoundEvents.GENERIC_EXPLODE.value(), 1f, 0.6f);
		Damage.area(level, centre, VENT_RADIUS, player, Hit.ability(damage, 1.0).ignoringIFrames().knockback(0.8), Gear.enemies(player));
		return true;
	}

	private static void tick() {
		for (UUID id : STATES.ids()) {
			ServerPlayer player = Tasks.server().getPlayerList().getPlayer(id);
			State state = STATES.peek(id);
			if (player == null || state == null) {
				STATES.remove(id);
				continue;
			}
			ItemStack held = player.getMainHandItem();
			CustomItem item = CustomItems.of(held);
			Spec spec = item == null ? null : SPECS.get(item.id());
			if (state.active && spec != null && Abilities.holding(player)) {
				pulse(player, state, spec);
			} else {
				if (state.active) {
					end(state);
				}
				cool(player, state);
				state.heat = Math.max(0, state.heat - COOL_PER_SECOND / PULSES_PER_SECOND);
				if (state.heat <= 0 && Tasks.tick() >= state.lockUntil) {
					STATES.remove(id);
				}
			}
		}
	}

	private static void pulse(ServerPlayer player, State state, Spec spec) {
		long now = Tasks.tick();
		boolean tester = Tester.isActive(player);
		if (!tester && now < state.lockUntil) {
			end(state);
			player.stopUsingItem();
			return;
		}
		boolean over = state.overclockUntil > now;
		if (!tester && state.overclockUntil != 0 && !over) {
			state.overclockUntil = 0;
			lockOut(player, state, OVERCLOCK_LOCKOUT_TICKS);
			return;
		}
		if (!tester && !Mana.spend(player, spec.manaPerSecond() / PULSES_PER_SECOND)) {
			ActionBar.flash(player, Txt.of("&cOut of mana"), 20);
			end(state);
			player.stopUsingItem();
			return;
		}
		fire(player, state, spec, over);
		if (tester) {
			state.heat = 0;
			ActionBar.flash(player, Txt.of("&d&lTESTER BEAM &7(∞ Mana / 0% Heat)"), 10);
			return;
		}
		if (over) {
			drain(player);
		} else {
			state.heat += spec.heatPerSecond() / PULSES_PER_SECOND;
			if (state.heat >= MAX_HEAT) {
				state.heat = MAX_HEAT;
				overheat(player, state, spec);
				return;
			}
		}
		ActionBar.flash(player, Txt.of(over ? "&dOVERCLOCK " : "&6Heat ").copy().append(Txt.bar(state.heat / MAX_HEAT, 20, over ? 0xFF4DFF : 0xFF5522, 0x553322))
			.append(Txt.of(" &7" + (int) state.heat + "%")), 10);
	}

	private static void fire(ServerPlayer player, State state, Spec spec, boolean over) {
		ServerLevel level = player.level();
		Vec3 eye = player.getEyePosition();
		Vec3 look = player.getLookAngle();
		Vec3 far = eye.add(look.scale(spec.range()));
		BlockHitResult clip = level.clip(new ClipContext(eye, far, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
		Vec3 end = clip.getLocation();
		List<LivingEntity> line = Gear.along(player, eye, end, 0.45);
		line.sort(Comparator.comparingDouble(entity -> entity.distanceToSqr(eye)));
		int count = Math.min(line.size(), 1 + spec.pierce());
		Vec3 impact = end;
		if (count == 0) {
			state.focus = null;
			state.focusTicks = 0;
			burn(player, state, clip, spec.tick() * (over ? OVERCLOCK_DAMAGE : 1));
		} else {
			cool(player, state);
			LivingEntity main = line.get(0);
			if (main.getUUID().equals(state.focus)) {
				state.focusTicks += PULSE_TICKS;
			} else {
				state.focus = main.getUUID();
				state.focusTicks = 0;
			}
			double multiplier = (over ? OVERCLOCK_DAMAGE : 1) * (spec.focus() ? focusMultiplier(state.focusTicks / 20.0) : 1);
			Hit hit = Hit.ability(spec.tick() * multiplier, 1.0).ignoringIFrames().knockback(0);
			for (int i = 0; i < count; i++) {
				LivingEntity target = line.get(i);
				Damage.deal(target, player, hit);
				impact = target.getBoundingBox().inflate(0.4).clip(eye, end).orElse(target.position().add(0, target.getBbHeight() / 2, 0));
			}
			prongs(player, spec, over, line.subList(0, count), main.getBoundingBox().inflate(0.4).clip(eye, end).orElse(main.position()), spec.tick() * multiplier);
		}
		Vec3 tip = eye.add(look.scale(0.9)).add(look.cross(new Vec3(0, 1, 0)).normalize().scale(0.3)).add(0, -0.25, 0);
		if (state.beam != null && state.beamOverclocked != over) {
			state.beam.stop();
			state.beam = null;
		}
		if (state.beam == null) {
			state.beamOverclocked = over;
			state.beam = Beam.sustain(level, tip, impact, new Beam.Options(over ? OVERCLOCK_COLOUR : spec.colour(), spec.width(), 10, true));
		} else {
			state.beam.aim(tip, impact);
		}
		if (count > 0) {
			Sfx.burst(level, impact, ParticleTypes.ELECTRIC_SPARK, 4, 0.2);
		}
	}

	/**
	 * With nothing alive in the way the beam works on the block it lands on: each pulse adds its damage, and the block gives
	 * once that passes {@link #BURN_PER_HARDNESS} times its hardness. Stone goes in a pulse or two and obsidian takes a while.
	 * Blocks that cannot be mined, blocks that hold something and blocks the wielder may not break are left alone.
	 */
	private static void burn(ServerPlayer player, State state, BlockHitResult clip, double damage) {
		ServerLevel level = player.level();
		BlockPos pos = clip.getBlockPos();
		BlockState block = level.getBlockState(pos);
		float hardness = block.getDestroySpeed(level, pos);
		if (!Config.get().beamsBreakBlocks || clip.getType() != HitResult.Type.BLOCK || block.isAir() || hardness < 0 || block.hasBlockEntity()
			|| !Protection.allow(player, Protection.Action.BREAK, pos)) {
			cool(player, state);
			return;
		}
		if (!pos.equals(state.burning)) {
			cool(player, state);
			state.burning = pos.immutable();
		}
		state.burn += damage;
		double needed = Math.max(1, hardness * BURN_PER_HARDNESS);
		if (state.burn < needed) {
			level.destroyBlockProgress(crackId(player), pos, (int) (state.burn / needed * 10));
			return;
		}
		cool(player, state);
		level.destroyBlock(pos, true, player);
		Sfx.burst(level, Vec3.atCenterOf(pos), ParticleTypes.LAVA, 6, 0.3);
	}

	/** Forgets the block the beam was working on and takes its cracks away. */
	private static void cool(ServerPlayer player, State state) {
		if (state.burning != null) {
			player.level().destroyBlockProgress(crackId(player), state.burning, -1);
			state.burning = null;
		}
		state.burn = 0;
	}

	/** Cracks are kept per id, and a player's own id is taken by the block they are mining by hand. */
	private static int crackId(ServerPlayer player) {
		return -1_000_000 - player.getId();
	}

	/** The beam splits where it lands and reaches the nearest other enemies. */
	private static void prongs(ServerPlayer player, Spec spec, boolean over, List<LivingEntity> hit, Vec3 at, double tickDamage) {
		if (spec.prongs() == 0) {
			return;
		}
		List<LivingEntity> near = Gear.nearby(player.level(), at, PRONG_REACH, Gear.enemies(player));
		near.removeAll(hit);
		near.sort(Comparator.comparingDouble(entity -> entity.distanceToSqr(at)));
		Beam.Options options = new Beam.Options(over ? OVERCLOCK_COLOUR : spec.colour(), spec.width() * 0.45f, 6, false);
		for (int i = 0; i < Math.min(spec.prongs(), near.size()); i++) {
			LivingEntity target = near.get(i);
			Damage.deal(target, player, Hit.ability(tickDamage * spec.prongShare(), 1.0).ignoringIFrames().knockback(0));
			Beam.fire(player.level(), at, target.position().add(0, target.getBbHeight() / 2, 0), options);
		}
	}

	private static void overheat(ServerPlayer player, State state, Spec spec) {
		ServerLevel level = player.level();
		if (spec.overclock()) {
			state.overclockUntil = Tasks.tick() + OVERCLOCK_TICKS;
			Sfx.play(level, player.position(), SoundEvents.BEACON_POWER_SELECT, 1f, 0.6f);
			Sfx.sphere(level, player.position().add(0, 1, 0), 1.6, ParticleTypes.END_ROD, 40);
			ActionBar.flash(player, Txt.of("&d&lOVERCLOCK"), 30);
			return;
		}
		ventBurst(player, spec.tick() * 2);
		lockOut(player, state, LOCKOUT_TICKS);
	}

	/** Overheat: an expanding steam shell hurts everything close, and the staff stays dead for a while. */
	private static void ventBurst(ServerPlayer player, double damage) {
		ServerLevel level = player.level();
		Vec3 centre = player.position().add(0, 1, 0);
		Burst.sphere(level, centre, OVERHEAT_BURST_RADIUS, Displays.glass(0xFFFFFF), Burst.Options.DEFAULT);
		Sfx.burst(level, centre, ParticleTypes.CLOUD, 30, 0.3);
		Sfx.play(level, centre, SoundEvents.GENERIC_EXTINGUISH_FIRE, 1f, 0.7f);
		Damage.area(level, centre, OVERHEAT_BURST_RADIUS, player, Hit.ability(damage, 1.0).ignoringIFrames().knockback(0.6), Gear.enemies(player));
	}

	private static void lockOut(ServerPlayer player, State state, int ticks) {
		state.lockUntil = Tasks.tick() + ticks;
		end(state);
		player.stopUsingItem();
		ActionBar.flash(player, Txt.of("&c&lOVERHEATED"), 40);
	}

	private static void end(State state) {
		state.active = false;
		state.focus = null;
		state.focusTicks = 0;
		if (state.beam != null) {
			state.beam.stop();
			state.beam = null;
		}
	}

	/** Overclock burns the wielder: 3% of max HP per second, never enough to kill. */
	private static void drain(ServerPlayer player) {
		double loss = Vitals.maxHp(player) * OVERCLOCK_HP_PER_SECOND / PULSES_PER_SECOND;
		if (Vitals.hp(player) > loss * 2) {
			Damage.deal(player, null, Hit.trueDamage(loss).ignoringIFrames());
		}
	}
}
