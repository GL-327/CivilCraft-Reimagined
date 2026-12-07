package com.civilcraft.test;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import com.civilcraft.items.CustomItems;
import com.civilcraft.mobs.Mobs;
import com.civilcraft.mobs.boss.BossFight;
import com.civilcraft.mobs.boss.Move;
import com.civilcraft.stats.Mana;
import com.civilcraft.stats.Vitals;
import com.civilcraft.vfx.Telegraph;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.TestInput;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.minecraft.client.KeyMapping;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Plays a boss fight like a person in survival mode. It looks at the world through the server objects, which is
 * what a player sees on the ground and on the boss bar, but acts only through the client's input: movement keys,
 * mouse look, left and right click and hotbar keys.
 *
 * <p>The loop is {@link #think} on the server thread (one decision per tick) and {@link #act} on the test thread.
 * A dodging bot keeps just outside the boss's melee reach, strafes, runs out of telegraphed areas and eats when
 * low; a trading bot stands toe to toe and swings, which is what a player who ignores the markers does.
 */
final class SurvivalBot {
	/** What the bot wants to do this tick. Directions are world space on the ground plane. */
	record Plan(double moveX, double moveZ, boolean sprint, boolean jump, boolean swing, boolean ability, boolean eating,
		float yaw, float pitch, boolean dodging) {
	}

	private static final double ADD_RANGE = 3.2;
	/** With the boss out of reach a player shoots or cuts down the guards and archers that are picking at them. */
	private static final double SNIPE_RANGE = 14;
	private static final double FAR_BOSS = 4.5;
	private static final double NOVA_BLOCKS_PER_TICK = 0.4;
	private static final int GHOST_TICKS = 36;
	private static final int REACTION_TICKS = 4;
	private static final int WARNING_TICKS = 45;
	private static final int EAT_TICKS = 36;
	private static final double LOW_HP = 0.4;
	private static final double SWING_GAP = 2.8;
	private static final double CLOSE_GAP = 2.0;
	private static final double FAR_GAP = 2.7;
	private static final int ESCAPE_ANGLES = 24;
	private static final double[] ESCAPE_STEPS = {1.5, 3, 4.5, 6, 8};

	private final ClientGameTestContext context;
	private final TestServerContext server;
	private final boolean dodges;
	private final String lungeWeapon;
	private final Map<Telegraph, Integer> seen = new IdentityHashMap<>();
	private final boolean[] held = new boolean[6];
	private final KeyMapping[] keys;
	private final KeyMapping[] hotbar;

	private int tick;
	private int strafeSign = 1;
	private int strafeUntil;
	private int eatUntil;
	private int nextEat;
	private int lastLunge = -1000;
	private int selected;
	private int novaStart = -1;
	private int lastJump = -100;
	private int blocked;
	private boolean wantedBefore;
	private Vec3 lastPos2;
	private final Map<Telegraph, Integer> ghosts = new IdentityHashMap<>();
	private List<Telegraph> lastMarkers = new ArrayList<>();
	private Vec3 escapeSpot;

	private String hpText = "";
	private double lastGap;
	private String lastPos = "";
	private String lastBossPos = "";
	private String lastNote = "";
	private String lastTarget = "";
	/** What the bot was doing on its last decision, for the hit log. */
	static volatile String state = "";

	int swings;
	int dodged;
	int ateApples;
	int lunges;
	private boolean wasThreatened;

	SurvivalBot(ClientGameTestContext context, TestServerContext server, boolean dodges, String lungeWeapon) {
		this.context = context;
		this.server = server;
		this.dodges = dodges;
		this.lungeWeapon = lungeWeapon;
		this.keys = context.computeOnClient(client -> new KeyMapping[] {
			client.options.keyUp, client.options.keyDown, client.options.keyLeft, client.options.keyRight,
			client.options.keyJump, client.options.keySprint});
		this.hotbar = context.computeOnClient(client -> new KeyMapping[] {client.options.keyHotbarSlots[0], client.options.keyHotbarSlots[1]});
	}

	/** One tick of the fight: decide, then press the keys. False once the fight is over or the player is dead. */
	boolean step(BossFight fight) {
		Plan plan = server.computeOnServer(s -> think(s, fight));
		if (plan == null) {
			release();
			return false;
		}
		if (tick % 40 == 0) {
			System.out.println(String.format("[bot] t=%d hp=%s gap=%.1f target=%s dodging=%s eating=%s swing=%s swings=%d pos=%s boss=%s %s", tick, hpText, lastGap, lastTarget, plan.dodging(), plan.eating(), plan.swing(), swings, lastPos, lastBossPos, lastNote));
		}
		act(plan);
		context.waitTick();
		return true;
	}

	/** One tick of picking up the drops. Returns false when nothing is left to walk to. */
	boolean collect() {
		Plan plan = server.computeOnServer(this::walkToDrop);
		if (plan == null) {
			act(new Plan(0, 0, false, false, false, false, false, 0, 0, false));
			return false;
		}
		act(plan);
		context.waitTick();
		return true;
	}

	/** One tick of fighting whatever hostile mob is near, for the waves before a rift guardian. False when none is near. */
	boolean brawl() {
		Plan plan = server.computeOnServer(s -> {
			ServerPlayer me = player(s);
			if (!me.isAlive()) {
				return null;
			}
			Mob nearest = null;
			for (Mob mob : me.level().getEntitiesOfClass(Mob.class, me.getBoundingBox().inflate(24, 8, 24))) {
				if (mob.isAlive() && mob.getTarget() == me && (nearest == null || mob.distanceToSqr(me) < nearest.distanceToSqr(me))) {
					nearest = mob;
				}
			}
			if (nearest == null) {
				return null;
			}
			double dx = nearest.getX() - me.getX();
			double dz = nearest.getZ() - me.getZ();
			double flat = Math.max(0.01, Math.hypot(dx, dz));
			double gap = flat - nearest.getBbWidth() / 2;
			Vec3 eye = me.getEyePosition();
			float pitch = (float) -Math.toDegrees(Math.atan2(nearest.getY() + nearest.getBbHeight() * 0.5 - eye.y, flat));
			double move = gap > 2.2 ? 1 : 0;
			return new Plan(dx / flat * move, dz / flat * move, gap > 5, false, gap <= SWING_GAP && ready(me), false, false,
				(float) Math.toDegrees(Math.atan2(-dx, dz)), pitch, false);
		});
		if (plan == null) {
			release();
			return false;
		}
		act(plan);
		context.waitTick();
		return true;
	}

	void release() {
		TestInput input = context.getInput();
		for (int i = 0; i < keys.length; i++) {
			if (held[i]) {
				input.releaseKey(keys[i]);
				held[i] = false;
			}
		}
		input.releaseMouse(InputConstants.MOUSE_BUTTON_RIGHT);
	}

	private ServerPlayer player(MinecraftServer s) {
		return s.getPlayerList().getPlayers().getFirst();
	}

	/** Decides, then adds a jump when the last tick asked for movement and the bot did not move: a one block step needs the jump key. */
	private Plan think(MinecraftServer s, BossFight fight) {
		Plan plan = decide(s, fight);
		if (plan == null) {
			return null;
		}
		Vec3 now = player(s).position();
		boolean wanted = Math.hypot(plan.moveX(), plan.moveZ()) > 0.5;
		blocked = wanted && wantedBefore && lastPos2 != null && now.distanceTo(lastPos2) < 0.03 ? blocked + 1 : 0;
		wantedBefore = wanted;
		lastPos2 = now;
		boolean hop = novaJump(fight, now);
		if ((hop || blocked >= 3) && !plan.jump()) {
			return new Plan(plan.moveX(), plan.moveZ(), plan.sprint(), true, plan.swing(), plan.ability(), plan.eating(), plan.yaw(), plan.pitch(), plan.dodging());
		}
		return plan;
	}

	private Plan decide(MinecraftServer s, BossFight fight) {
		tick++;
		ServerPlayer me = player(s);
		Mob boss = fight.boss();
		if (!BossFight.active().contains(fight) || !me.isAlive()) {
			return null;
		}
		if (boss.noPhysics) {
			// Still climbing out of the ground: nothing to hit yet.
			return new Plan(0, 0, false, false, false, false, false, me.getYRot(), me.getXRot(), false);
		}
		Vec3 pos = me.position();
		Mob target = boss;
		double bossGap = Math.hypot(boss.getX() - pos.x, boss.getZ() - pos.z) - boss.getBbWidth() / 2;
		double addRange = bossGap > FAR_BOSS ? SNIPE_RANGE : ADD_RANGE;
		for (Mob mob : Mobs.ownedBy(fight.owner())) {
			if (mob != boss && mob.isAlive() && mob.distanceToSqr(me) < addRange * addRange
				&& (target == boss || mob.distanceToSqr(me) < target.distanceToSqr(me))) {
				target = mob;
			}
		}
		double dx = target.getX() - pos.x;
		double dz = target.getZ() - pos.z;
		double centreDistance = Math.max(0.01, Math.hypot(dx, dz));
		double gap = centreDistance - target.getBbWidth() / 2;
		hpText = String.format("%.0f%%", Vitals.hp(me) / Vitals.maxHp(me) * 100);
		lastGap = gap;
		lastPos = String.format("%.0f,%.0f,%.0f", pos.x, pos.y, pos.z);
		lastBossPos = String.format("%.0f,%.0f,%.0f", boss.getX(), boss.getY(), boss.getZ());
		lastNote = String.format("los=%s wall=%s nav=%s tgt=%s", boss.hasLineOfSight(me), boss.isInWall(), boss.getNavigation().isDone(), boss.getTarget() != null);
		lastTarget = target == boss ? "boss" : "add";
		double ux = dx / centreDistance;
		double uz = dz / centreDistance;
		Vec3 eye = me.getEyePosition();
		double aimY = Math.clamp(eye.y, target.getY() + target.getBbHeight() * 0.2, target.getY() + target.getBbHeight() * 0.8);
		float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
		float pitch = (float) -Math.toDegrees(Math.atan2(aimY - eye.y, centreDistance));

		List<Telegraph> markers = new ArrayList<>(Telegraph.active(me.level()));
		// A breath cone keeps hurting for a second or two after its marker fires, and the particles still show where.
		for (Telegraph old : lastMarkers) {
			if (!markers.contains(old) && old.shape().getClass().getSimpleName().contains("Cone")) {
				ghosts.put(old, tick);
			}
		}
		ghosts.values().removeIf(since -> tick - since > GHOST_TICKS);
		lastMarkers = new ArrayList<>(markers);
		markers.addAll(ghosts.keySet());
		seen.keySet().retainAll(markers);
		for (Telegraph marker : markers) {
			seen.putIfAbsent(marker, ghosts.containsKey(marker) ? 0 : tick);
		}

		Move running = fight.casting();
		if (dodges && running != null && running.name().equals("Belly Flop")) {
			// The flop shadow follows you and locks where you are: keep sprinting sideways and it lands behind you.
			double rx = -uz * strafeSign + -ux * 0.4;
			double rz = ux * strafeSign + -uz * 0.4;
			state = "run";
			return new Plan(rx, rz, true, false, false, false, false, (float) Math.toDegrees(Math.atan2(-rx, rz)), 0, true);
		}
		if (dodges) {
			Vec3 escape = escape(me, fight, markers);
			if (escape != null) {
				double ex = escape.x - pos.x;
				double ez = escape.z - pos.z;
				double length = Math.max(0.01, Math.hypot(ex, ez));
				if (!wasThreatened) {
					dodged++;
				}
				wasThreatened = true;
				state = "dodge";
				// Turn and run: a player sprints out of a marker, they do not back-pedal with the crosshair on the boss.
				float runYaw = (float) Math.toDegrees(Math.atan2(-ex, ez));
				return new Plan(ex / length, ez / length, true, false, false, false, false, runYaw, 0, true);
			}
		}
		wasThreatened = false;

		boolean eating = tick < eatUntil;
		double hp = Vitals.hp(me) / Vitals.maxHp(me);
		if (!eating && dodges && hp < LOW_HP && tick >= nextEat && apples(me) > 0) {
			eatUntil = tick + EAT_TICKS;
			nextEat = tick + 140;
			eating = true;
			ateApples++;
		}

		double move = 0;
		double side = 0;
		boolean sprint = false;
		if (eating) {
			move = -1;
		} else if (dodges) {
			if (gap > FAR_GAP) {
				move = 1;
				sprint = gap > 5;
			} else if (gap < CLOSE_GAP) {
				move = -1;
			}
			if (tick >= strafeUntil) {
				strafeSign = -strafeSign;
				strafeUntil = tick + 40 + s.overworld().getRandom().nextInt(40);
			}
			side = 0.8 * strafeSign;
			if (Math.hypot(pos.x - fight.centre().x, pos.z - fight.centre().z) > fight.radius() * 0.7) {
				double cx = fight.centre().x - pos.x;
				double cz = fight.centre().z - pos.z;
				double cl = Math.max(0.01, Math.hypot(cx, cz));
				return new Plan(cx / cl, cz / cl, false, false, gap <= SWING_GAP && ready(me), false, false, yaw, pitch, false);
			}
		} else if (gap > 1.4) {
			move = 1;
			sprint = gap > 5;
		}
		double mx = ux * move - uz * side;
		double mz = uz * move + ux * side;
		if (dodges && (mx != 0 || mz != 0) && !clear(pos.add(mx * 1.2, 0, mz * 1.2), markers, pos)) {
			// A marker is about to fire just ahead: hold the safe spot rather than walk into it.
			mx = 0;
			mz = 0;
			sprint = false;
		}

		boolean swing = !eating && gap <= SWING_GAP && ready(me);
		boolean ability = !eating && !lungeWeapon.isEmpty() && tick - lastLunge >= 90 && gap >= 3.2 && gap <= 5.5
			&& Mana.current(me) >= 30 && lungeWeapon.equals(CustomItems.idOf(me.getMainHandItem()));
		if (ability) {
			lastLunge = tick;
			lunges++;
		}
		state = eating ? "eat" : "engage";
		return new Plan(mx, mz, sprint, false, swing, ability, eating, yaw, pitch, false);
	}

	private boolean ready(ServerPlayer me) {
		return me.getAttackStrengthScale(0) >= 0.92f;
	}

	private int apples(ServerPlayer me) {
		ItemStack stack = me.getInventory().getItem(1);
		return stack.isEmpty() ? 0 : stack.getCount();
	}

	/** The venom ring rolls out at a steady speed and clears a jump: leap when it is about to reach the bot. */
	private boolean novaJump(BossFight fight, Vec3 pos) {
		Move cast = fight.casting();
		boolean quake = cast != null && cast.name().equals("Royal Quake");
		if (cast == null || !quake && !cast.name().equals("Venom Nova")) {
			novaStart = -1;
			return false;
		}
		if (novaStart < 0) {
			novaStart = tick;
		}
		double distance = Math.hypot(pos.x - fight.boss().getX(), pos.z - fight.boss().getZ());
		int sinceFire = tick - (novaStart + cast.windupTicks());
		// The quake sends three rings sixteen ticks apart; jump as each one comes within about two and a half blocks.
		for (int ring = 0; ring < (quake ? 3 : 1); ring++) {
			int age = sinceFire - ring * 16;
			double gap = distance - NOVA_BLOCKS_PER_TICK * age;
			if (age >= 0 && gap > 1.8 && gap <= 2.8 && tick - lastJump > 8) {
				lastJump = tick;
				return true;
			}
		}
		return false;
	}

	/** The nearest spot clear of every marker about to fire, or null when standing here is fine. */
	private Vec3 escape(ServerPlayer me, BossFight fight, List<Telegraph> markers) {
		Vec3 pos = me.position();
		boolean threatened = false;
		for (Telegraph marker : markers) {
			if (marker.ticksLeft() <= WARNING_TICKS && tick - seen.get(marker) >= REACTION_TICKS && marker.contains(pos)) {
				threatened = true;
				break;
			}
		}
		if (!threatened) {
			escapeSpot = null;
			return null;
		}
		// Keep running to the chosen spot instead of re-picking every tick, which makes the bot dither.
		if (escapeSpot != null && clear(escapeSpot, markers, null) && pos.distanceToSqr(escapeSpot) > 0.1) {
			return escapeSpot;
		}
		Vec3 best = null;
		double bestCost = Double.MAX_VALUE;
		for (double step : ESCAPE_STEPS) {
			for (int i = 0; i < ESCAPE_ANGLES; i++) {
				double angle = Math.PI * 2 * i / ESCAPE_ANGLES;
				Vec3 spot = pos.add(Math.cos(angle) * step, 0, Math.sin(angle) * step);
				if (!clear(spot, markers, null) || Math.hypot(spot.x - fight.centre().x, spot.z - fight.centre().z) > fight.radius() - 1) {
					continue;
				}
				Vec3 bossAt = fight.boss().position();
				double cost = step + (spot.distanceTo(bossAt) < fight.boss().getBbWidth() ? 6 : 0) + (spot.distanceTo(bossAt) < pos.distanceTo(bossAt) ? 0.8 : 0);
				if (escapeSpot != null && spot.distanceToSqr(escapeSpot) < 1) {
					cost -= 1.5;
				}
				if (cost < bestCost) {
					bestCost = cost;
					best = spot;
				}
			}
			if (best != null) {
				escapeSpot = best;
				return best;
			}
		}
		Vec3 away = pos.subtract(fight.boss().position());
		return pos.add(away.x, 0, away.z);
	}

	private boolean clear(Vec3 spot, List<Telegraph> markers, Vec3 from) {
		for (Telegraph marker : markers) {
			if (marker.ticksLeft() > WARNING_TICKS + 15 || from != null && marker.contains(from)) {
				continue;
			}
			if (marker.contains(spot) || marker.contains(spot.add(0.7, 0, 0)) || marker.contains(spot.add(-0.7, 0, 0))
				|| marker.contains(spot.add(0, 0, 0.7)) || marker.contains(spot.add(0, 0, -0.7))) {
				return false;
			}
		}
		return true;
	}

	private Plan walkToDrop(MinecraftServer s) {
		ServerPlayer me = player(s);
		ItemEntity nearest = null;
		for (ItemEntity item : me.level().getEntitiesOfClass(ItemEntity.class, me.getBoundingBox().inflate(30, 10, 30))) {
			if (nearest == null || item.distanceToSqr(me) < nearest.distanceToSqr(me)) {
				nearest = item;
			}
		}
		if (nearest == null || nearest.distanceToSqr(me) < 0.6) {
			return null;
		}
		double dx = nearest.getX() - me.getX();
		double dz = nearest.getZ() - me.getZ();
		double length = Math.max(0.01, Math.hypot(dx, dz));
		float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
		return new Plan(dx / length, dz / length, true, nearest.getY() > me.getY() + 0.8, false, false, false, yaw, 0, false);
	}

	private void act(Plan plan) {
		TestInput input = context.getInput();
		input.lookAt(plan.yaw(), plan.pitch());

		double yawRadians = Math.toRadians(plan.yaw());
		double forward = plan.moveX() * -Math.sin(yawRadians) + plan.moveZ() * Math.cos(yawRadians);
		double right = plan.moveX() * -Math.cos(yawRadians) + plan.moveZ() * -Math.sin(yawRadians);
		set(input, 0, forward > 0.3);
		set(input, 1, forward < -0.3);
		set(input, 2, right < -0.3);
		set(input, 3, right > 0.3);
		set(input, 4, plan.jump());
		set(input, 5, plan.sprint() && forward > 0.3);

		int slot = plan.eating() ? 1 : 0;
		if (slot != selected) {
			input.pressKey(hotbar[slot]);
			selected = slot;
		}
		if (plan.eating()) {
			input.holdMouse(InputConstants.MOUSE_BUTTON_RIGHT);
		} else {
			input.releaseMouse(InputConstants.MOUSE_BUTTON_RIGHT);
		}

		if (plan.ability()) {
			input.pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
		}
		if (plan.swing() && onTarget()) {
			input.pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
			swings++;
		}
	}

	/** Whether the crosshair is on something hittable, the way a player checks before a swing. */
	private boolean onTarget() {
		return context.computeOnClient(client -> client.hitResult != null && client.hitResult.getType() == HitResult.Type.ENTITY);
	}

	private void set(TestInput input, int index, boolean down) {
		if (held[index] != down) {
			if (down) {
				input.holdKey(keys[index]);
			} else {
				input.releaseKey(keys[index]);
			}
			held[index] = down;
		}
	}
}
