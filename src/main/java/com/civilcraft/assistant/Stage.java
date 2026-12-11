package com.civilcraft.assistant;

import com.civilcraft.CivilCraft;
import com.civilcraft.assistant.Direction.Place;
import com.civilcraft.assistant.Motion.View;
import com.civilcraft.assistant.Puppet.Face;
import com.civilcraft.assistant.Puppet.Frames;
import com.civilcraft.assistant.Puppet.Pose;
import com.civilcraft.assistant.StageSheet.Parts;
import com.civilcraft.core.Ids;
import com.civilcraft.core.Perms;
import com.civilcraft.core.Tasks;
import com.civilcraft.core.config.Config;
import com.civilcraft.core.hud.ActionBar;
import com.civilcraft.core.hud.Glyphs;
import com.civilcraft.core.player.Profiles;
import com.civilcraft.core.text.Txt;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Where M.I.C.A is and what she is doing, for each player. She has three places. In the sidebar she is a small portrait that
 * still smiles, blinks and talks. Out, she stands in person beside the hotbar. Asleep, when her charge is gone, she lies there
 * on her side until she is woken. Each line she says comes with a {@link Direction} that sets her face, her arms, a movement
 * and whether she steps out or goes back in, so the model decides how she carries herself.
 * <p>
 * Out, she is drawn at the end of the line over the hotbar: that line is the one text the client anchors to the bottom middle of
 * the screen, so she stands on the bottom edge at every window size. There she takes the light of the place the player stands
 * in ({@link Light}), and wherever she is she makes small sounds while she talks ({@link Voice}).
 * <p>
 * She is animated a tick at a time. Her body follows a {@link Motion}; her bust, her hair and her skirt follow her body on
 * springs ({@link Follow}); her mouth takes the shape of the letter she is saying; she blinks, she glances aside, and standing
 * with nothing to do she shifts her weight. She can turn her back and twirl: then she is drawn from her pictures from behind,
 * which have her hair over everything and no face, or from the side. She can walk ({@link Walk}): a few steps along the bottom
 * of the screen, or across the hotbar to stand on its other side. Nothing is sent that has not changed.
 */
public final class Stage {
	/** GUI pixels from the middle of the screen to her left edge: just clear of the hotbar. */
	static final int OFFSET = 100;
	/** How wide she is, in GUI pixels. */
	static final int TILE = 60;
	/** Her spot on the other side of the hotbar, in GUI pixels right of her usual one: the mirror image of it. */
	static final int MIRROR = -(2 * OFFSET + TILE);
	/** The moves a reply can ask for that walk her somewhere: a few steps on her side, across the hotbar, and back to her spot. */
	static final Set<String> WALKS = Set.of("wander", "cross", "home");
	/** One time in this many, a walk she takes by herself takes her across the hotbar. */
	static final int ACROSS_ODDS = 5;
	/** A walk she takes by herself is at least this long, or it is not worth turning round for. */
	static final int LEAST_WALK = 12;
	/** While the model works on an answer she paces: only once it has taken this long, so a quick answer changes nothing. */
	static final int PACE_AFTER_TICKS = 30;
	/** She paces to and fro over this many GUI pixels, and stops at each end this long to turn. */
	static final int PACE_WIDTH = 28;
	static final int PACE_PAUSE_TICKS = 14;
	/** Less room than this to pace in and she stands still to think. */
	static final int LEAST_PACE = 8;
	/** Her offset from the middle of the screen for her lying down. She is twice as long that way, so she starts right at the end of the hotbar. */
	static final int LYING_OFFSET = 92;
	/** How far to the side she starts from and leaves to. */
	static final int SLIDE = 40;
	/** She skips in and out: two skips each way. */
	static final int ENTER_TICKS = 12;
	static final int EXIT_TICKS = 12;
	/** How long she stays out after her last word when she chose to step out, and when she was merely out already. */
	static final int OUT_TICKS = 30 * 20;
	static final int LINGER_TICKS = 60;
	/** A face, a pose or a sign lasts this long past the line that set it. */
	static final int HOLD_TICKS = 60;
	static final int SIGN_TICKS = 50;
	static final int MIN_TALK_TICKS = 40;
	static final int MAX_TALK_TICKS = 200;
	/** A blink is her lids half way down, shut for the ticks between, and half way up again. */
	static final int BLINK_TICKS = 4;
	/** Her arms take this many pictures to come out of one pose and as many to go into the next, a tick each. */
	static final int WAY_STEPS = 4;
	/** Lying down and getting up she dims away and comes back: this long down, this long up. */
	static final int FADE_TICKS = 8;
	/** A wave and a cheer have two beats, each this long, and she keeps them up for a while. */
	static final int BEAT_TICKS = 4;
	static final int BEATS_TICKS = 48;
	/** Her mouth holds a shape for this many ticks, or it would flutter. */
	static final int MOUTH_TICKS = 2;
	/** Half woken, her eyes are open a little for this long. */
	static final int STIR_TICKS = 40;
	/** She looks towards another assistant she noticed for this long. */
	static final int NOTICE_GAZE_TICKS = 50;
	static final int ZZZ_TICKS = 14;
	static final int SLEEP_BREATH_TICKS = 96;
	/** How often the sign of an empty cell shows over her head while her charge is low, and for how long. */
	static final int LOW_SIGN_EVERY = 200;
	static final int LOW_SIGN_TICKS = 40;
	static final String REST_ARMS = "clasp";
	/** The settings of {@code /ai body}: never out, out when she chooses, or always out. */
	/** At or under this much health, and still being hurt, she glitches. A heart and a half. */
	static final float LOW_HEALTH = 3;
	/** Hurt within this long counts as still being hurt. */
	static final int HURT_TICKS = 40;
	static final double GLITCH_RISE = 0.08;
	static final double GLITCH_FALL = 0.03;
	/** How fast fire chars her clothes, and how fast that fades once it is out. */
	static final double BURN_RISE = 0.01;
	static final double BURN_FADE = 0.002;
	private static final int[] GLITCH_TINTS = {0x55FFFF, 0xFF55FF, 0x303040, 0xFFFFFF};
	/** A full turn of the view in a tick, in degrees, and how far it swings her hair. */
	private static final double TURN_FULL = 25;
	private static final double TURN_SWAY = 1.2;
	private static final double STRAFE_SWAY = 4;
	private static final double MOVE_LIFT = 0.25;
	/** Further than this in a tick is a teleport, not a step. */
	private static final double TELEPORTED = 4;
	private static final double STEP_BOUNCE = 0.6;
	private static final double RUN_BOUNCE = 1.2;
	private static final double RUN_SPEED = 2.2;
	/** She looks for creepers this often, this far out, within this cone of the player's view, and runs to one at most this often. */
	private static final int POINT_CHECK_TICKS = 10;
	private static final double POINT_RANGE = 16;
	private static final double POINT_COS = 0.5;
	private static final int POINT_COOLDOWN_TICKS = 30 * 20;
	/** Asleep she is only this, in the colour of her eyes. */
	static final String SLEEP_DOT = "●";
	static final String OFF = "off";
	static final String ON = "on";
	static final String STAY = "stay";
	/** A dimmed tint for her figure. */
	static final int DIMMED = 0x6A6A78;
	/** Asleep she is a little dimmer than awake. */
	static final int ASLEEP = 0xB4B4C8;
	/** At the darkest point of lying down or getting up, this share of her light is left. */
	static final double FADE_FLOOR = 0.12;
	/** How hard a turn swings her hair and her skirt, in pixels of her picture a tick. */
	static final double TURN_KICK = 2.5;
	private static final List<String> MOUTHS_TALKING = List.of("small", "open", "small");
	private static final List<Motion> FIDGETS = List.of(Motion.SWAY, Motion.NOD, Motion.TILT, Motion.BOUNCE, Motion.STROLL, Motion.STROLL);
	private static final Style BODY = Style.EMPTY.withFont(new FontDescription.Resource(Ids.of("mica"))).withBold(false).withItalic(false);
	private static final Style FACE = Style.EMPTY.withFont(new FontDescription.Resource(Ids.of("mica_face"))).withBold(false).withItalic(false);
	private static final Style BACK = Style.EMPTY.withFont(new FontDescription.Resource(Ids.of("mica_back"))).withBold(false).withItalic(false);
	private static final Style LYING = Style.EMPTY.withFont(new FontDescription.Resource(Ids.of("mica_lying"))).withBold(false).withItalic(false);
	private static final Style LEFT = Style.EMPTY.withFont(new FontDescription.Resource(Ids.of("mica_left"))).withBold(false).withItalic(false);
	private static final Style RIGHT = Style.EMPTY.withFont(new FontDescription.Resource(Ids.of("mica_right"))).withBold(false).withItalic(false);
	private static final Style FX = Style.EMPTY.withFont(new FontDescription.Resource(Ids.of("mica_fx"))).withBold(false).withItalic(false);
	/** Effects that give off their own light are drawn in it, not in the light of the place. */
	private static final Set<String> GLOWING = Set.of("fire", "sparks");

	private static final class Actor {
		/** How glitched she is, 0 to 1: her player is nearly dead and still being hurt. */
		double glitch;
		long hurtAt = -1_000;
		/** Where the player was looking and standing last tick, so turning and moving can carry her hair and skirt. */
		float lastYaw = Float.NaN;
		double lastX;
		double lastZ;
		int lastRise;
		/** When she may next run to point something out. */
		long pointAt;
		/** How charred her clothes are, 0 to 1, and the tint water and fire give them now. */
		double burnt;
		int cloth = Puppet.WHITE;
		boolean out;
		long entered;
		long leaving = -1;
		long stayUntil;
		String face = Puppet.REST;
		long faceUntil;
		String arms = REST_ARMS;
		long armsUntil;
		long armsSince;
		/** What her arms hold now, what they held before, and when they changed: she is drawn moving from the one to the other. */
		String armsNow = REST_ARMS;
		String armsWas = REST_ARMS;
		long armsChanged = Long.MIN_VALUE / 2;
		String sign;
		long signUntil;
		Motion motion = Motion.IDLE;
		long motionSince;
		long talkUntil;
		/** The line she is saying and when she began it, for the sound of her voice and the shape of her mouth. */
		String speech = "";
		long talkFrom;
		/** The colour of the light where the player stands, with what the world does to her on top, and the same for her lower half. */
		int light = Puppet.WHITE;
		int lower = Puppet.WHITE;
		/** The light of the place alone, for an effect drawn over her. */
		int ambient = Puppet.WHITE;
		/** The picture of the effect over her this tick, or null. */
		String fx;
		long blinkAt;
		long blinkUntil;
		long fidgetAt;
		/** Where her eyes are: "l", "r" or straight out. */
		String gaze = "";
		long gazeUntil;
		long glanceAt;
		/** Her soft parts, where her body is this tick and the frames they are in. */
		final Follow follow = new Follow();
		Motion.Step step = Motion.STILL;
		Frames frames = Frames.REST;
		/** Which way she faces this tick. */
		View view = View.FRONT;
		/** Where she stands, in GUI pixels right of her usual spot, and the walk that is taking her somewhere else. */
		int place;
		Walk walk;
		long walkSince;
		/** Where the walk has her this tick, or null while she is not walking. */
		Walk.At pace;
		/** When the question she is thinking about came in, or -1. While she paces, where she started and when she next sets off. */
		long thinkSince = -1;
		boolean pacing;
		int paceFrom;
		long paceAt;
		/** Asleep on the ground. {@code turning} is the tick she began to lie down or to get up, and {@code toLying} which. */
		boolean lying;
		long turning = -1;
		boolean toLying;
		long stirUntil;
		/** What went out last, so nothing is sent twice. */
		Object sentBody;
	}

	private static final Map<UUID, Actor> ACTORS = new HashMap<>();
	private static volatile StageSheet sheet = StageSheet.EMPTY;

	private Stage() {
	}

	static void init() {
		try {
			sheet = StageSheet.load();
		} catch (Exception error) {
			CivilCraft.LOGGER.warn("The assistant's pictures could not be read, so she has no face to show: {}", error.toString());
		}
		ActionBar.setDresser(Stage::dress);
		ServerLifecycleEvents.SERVER_STARTED.register(server -> Tasks.every(1, Stage::tick));
		ServerPlayerEvents.LEAVE.register(player -> ACTORS.remove(player.getUUID()));
		ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, base, taken, blocked) -> {
			if (entity instanceof ServerPlayer player && taken > 0) {
				actor(player).hurtAt = Tasks.tick();
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> ACTORS.clear());
	}

	static StageSheet sheet() {
		return sheet;
	}

	private static AssistantData data(ServerPlayer player) {
		return Profiles.of(player).get(Assistant.DATA);
	}

	/** What she has on for this player, applying off switches and modest defaults for non-admins. */
	private static Look worn(ServerPlayer player) {
		return data(player).look.shown(Perms.isAdmin(player));
	}

	private static Actor actor(ServerPlayer player) {
		return ACTORS.computeIfAbsent(player.getUUID(), id -> {
			Actor fresh = new Actor();
			fresh.blinkAt = Tasks.tick() + 40 + ThreadLocalRandom.current().nextInt(80);
			fresh.fidgetAt = Tasks.tick() + 200 + ThreadLocalRandom.current().nextInt(300);
			fresh.glanceAt = Tasks.tick() + 100 + ThreadLocalRandom.current().nextInt(200);
			return fresh;
		});
	}

	/** True if her anime girl HUD body may be shown to this player: admin-granted, physical-for-all enabled, or OP admin. */
	static boolean allowed(ServerPlayer player) {
		return Config.get().assistantBody && !sheet.body.empty() && !OFF.equals(data(player).presence) && !Assistant.silenced(player)
			&& Jailbreak.physicalAllowed(player) && Presence.BODY.equals(data(player).appear);
	}

	/** True if she stays beside this player without being asked: they chose that, or they are in a copy, where she never leaves. */
	static boolean stays(ServerPlayer player) {
		return STAY.equals(data(player).presence) || Power.inTunnel(player);
	}

	/** True while she stands beside this player. */
	static boolean out(ServerPlayer player) {
		Actor actor = ACTORS.get(player.getUUID());
		return actor != null && actor.out;
	}

	/** Where she stands now, in GUI pixels right of her usual spot. In the sidebar, or on her way in or out, she is on her spot. */
	static int place(ServerPlayer player) {
		Actor actor = ACTORS.get(player.getUUID());
		return actor != null && actor.out && actor.leaving < 0 ? where(actor) : 0;
	}

	/** Where she is, in words the model can use. */
	static String whereabouts(ServerPlayer player) {
		if (out(player)) {
			return "you are standing beside them now";
		}
		return Power.display(player) ? "you are in the corner of their eye now" : "they cannot see you now and only read your words";
	}

	/** She says a line: her mouth moves for as long as it takes to read, and the direction sets the rest. Asleep she does nothing. */
	public static void perform(ServerPlayer player, String text, Direction direction) {
		if (Power.asleep(player)) {
			return;
		}
		Actor actor = actor(player);
		long now = Tasks.tick();
		int talk = talkTicks(text.length());
		if (direction.face() != null && Puppet.knows(direction.face())) {
			actor.face = direction.face();
			actor.faceUntil = now + talk + HOLD_TICKS;
		}
		boolean moved = false;
		if (direction.arms() != null) {
			moved = !direction.arms().equals(now < actor.armsUntil ? actor.arms : REST_ARMS);
			actor.arms = direction.arms();
			actor.armsUntil = now + talk + HOLD_TICKS;
			actor.armsSince = now;
		}
		if (direction.sign() != null) {
			actor.sign = direction.sign();
			actor.signUntil = now + SIGN_TICKS;
		}
		// Whatever she was walking to, she stops where she is to say this. Pacing while she thought is over too.
		halt(actor);
		actor.pacing = false;
		boolean walks = direction.move() != null && WALKS.contains(direction.move());
		// A movement she was told to make, or the one that goes with her face, or the small dip of her arms changing.
		Motion chosen = walks ? Motion.IDLE : direction.move() != null ? Motion.of(direction.move()) : Motion.forFace(direction.face());
		if (chosen == Motion.IDLE && !walks && moved && actor.out && actor.motion == Motion.IDLE) {
			chosen = Motion.DIP;
		}
		if (chosen != Motion.IDLE) {
			actor.motion = chosen;
			actor.motionSince = now;
		}
		actor.talkUntil = now + talk;
		actor.speech = text;
		actor.talkFrom = now;
		actor.gazeUntil = 0;
		if (!allowed(player)) {
			actor.out = false;
		} else if (direction.place() == Place.OUT || stays(player)) {
			// The closer the two of them are, the longer she stays out.
			stepOut(actor, now, talk + OUT_TICKS + Bond.linger(Bond.levelOf(player)));
		} else if (direction.place() == Place.IN) {
			stepIn(actor, now);
		} else if (actor.out && actor.leaving < 0) {
			actor.stayUntil = Math.max(actor.stayUntil, now + talk + LINGER_TICKS);
		}
		if (walks && actor.out && actor.leaving < 0) {
			Config config = Config.get();
			int roam = Math.max(0, config.assistantRoam);
			int target = switch (direction.move()) {
				case "cross" -> across(actor.place, roam, config.assistantCrossHotbar);
				case "home" -> 0;
				default -> wanderAway(actor.place, roam, config.assistantCrossHotbar, ThreadLocalRandom.current().nextDouble());
			};
			walk(actor, target, now);
		}
		show(player, actor, now);
	}

	/** She sets off for this place, once she has skipped in if she is still on her way. */
	private static void walk(Actor actor, int target, long now) {
		walk(actor, target, now, 1);
	}

	/** The same at a run when {@code speed} is more than 1. */
	private static void walk(Actor actor, int target, long now, double speed) {
		halt(actor);
		if (target == actor.place) {
			return;
		}
		View view = target < actor.place ? View.LEFT : View.RIGHT;
		Walk.Gait gait = Walk.Gait.of(parts(sheet, view));
		actor.walk = new Walk(actor.place, target, gait != null ? gait : Walk.FRONT, speed);
		actor.walkSince = Math.max(now, actor.leaving < 0 ? actor.entered + ENTER_TICKS : now);
		if (actor.motion != Motion.SKIP) {
			actor.motion = Motion.IDLE;
			actor.motionSince = now;
		}
	}

	/**
	 * She stops walking where she is. The next tick she faces the front again. Stopped in front of the hotbar, she walks on to the
	 * nearer of her two sides instead and faces the front once she is there.
	 */
	private static void halt(Actor actor) {
		if (actor.walk != null) {
			stop(actor);
			int rest = restAt(actor.place);
			if (rest != actor.place) {
				walk(actor, rest, Tasks.tick());
			}
		}
	}

	/** She stops walking where she is, wherever that is: for when she is leaving anyway. */
	private static void stop(Actor actor) {
		if (actor.walk != null) {
			actor.place = actor.pace != null ? actor.pace.x() : actor.place;
			actor.walk = null;
			actor.pace = null;
		}
	}

	/** Where she may come to rest from this place: the nearer of her two spots when it is between them, in the player's way, or the place itself. */
	static int restAt(int place) {
		if (place <= MIRROR || place >= 0) {
			return place;
		}
		return onLeft(place) ? MIRROR : 0;
	}

	/** Back on her usual spot at once, for when she appears there anew. */
	private static void home(Actor actor) {
		actor.walk = null;
		actor.pace = null;
		actor.place = 0;
	}

	private static void stepOut(Actor actor, long now, int ticks) {
		if (!actor.out || actor.leaving >= 0) {
			actor.out = true;
			actor.entered = now;
			actor.leaving = -1;
			actor.follow.still();
			home(actor);
			if (actor.motion == Motion.IDLE) {
				actor.motion = Motion.SKIP;
				actor.motionSince = now;
			} else {
				actor.motionSince = now + ENTER_TICKS;
			}
		}
		actor.stayUntil = Math.max(actor.stayUntil, now + ticks);
	}

	private static void stepIn(Actor actor, long now) {
		if (actor.out && actor.leaving < 0) {
			stop(actor);
			actor.leaving = now;
			actor.motion = Motion.SKIP;
			actor.motionSince = now;
		}
	}

	/** She steps out for a moment to be looked at: for the wardrobe, where every choice shows on her at once. */
	static void present(ServerPlayer player, int ticks) {
		Actor actor = actor(player);
		long now = Tasks.tick();
		if (allowed(player) && !Power.asleep(player)) {
			// Already out, she turns once on the spot, so that what was chosen is seen from every side.
			boolean there = actor.out && actor.leaving < 0 && now - actor.entered >= ENTER_TICKS;
			halt(actor);
			stepOut(actor, now, ticks);
			if (there) {
				actor.motion = Motion.TWIRL;
				actor.motionSince = now;
			}
		}
		actor.sentBody = null;
		show(player, actor, now);
	}

	/** She steps out and waves without a word: as her player logs in, once the two of them are inseparable. */
	static void wave(ServerPlayer player) {
		if (!allowed(player) || Power.asleep(player)) {
			return;
		}
		Actor actor = actor(player);
		long now = Tasks.tick();
		halt(actor);
		actor.face = "happy";
		actor.faceUntil = now + BEATS_TICKS + HOLD_TICKS;
		actor.arms = "wave";
		actor.armsUntil = now + BEATS_TICKS + HOLD_TICKS;
		actor.armsSince = now;
		stepOut(actor, now, BEATS_TICKS + LINGER_TICKS);
		show(player, actor, now);
	}

	/** She looks towards one side for a moment: {@code "l"} or {@code "r"}, as the player sees it. For another assistant she noticed. */
	static void look(ServerPlayer player, String side) {
		Actor actor = ACTORS.get(player.getUUID());
		long now = Tasks.tick();
		if (actor == null || !actor.out || actor.leaving >= 0 || now < actor.talkUntil || Power.asleep(player)) {
			return;
		}
		// Her gaze is kept as she sees it from her own side and turned round on the other, so it is turned round here first.
		actor.gaze = glance(side, onLeft(where(actor)));
		actor.gazeUntil = now + NOTICE_GAZE_TICKS;
		actor.glanceAt = Math.max(actor.glanceAt, actor.gazeUntil + 60);
		show(player, actor, now);
	}

	/** A question has come in: she leaves off whatever line she was on, so her thinking face and the dots show at once. */
	static void think(ServerPlayer player) {
		Actor actor = ACTORS.get(player.getUUID());
		if (actor == null || Power.asleep(player)) {
			return;
		}
		long now = Tasks.tick();
		actor.talkUntil = Math.min(actor.talkUntil, now);
		actor.thinkSince = now;
		actor.paceAt = now + PACE_AFTER_TICKS;
		show(player, actor, now);
	}

	/** She is back in the sidebar at once: for a death, where she restarts with the player, and for switching her off. */
	static void hide(ServerPlayer player) {
		Actor actor = ACTORS.get(player.getUUID());
		if (actor != null && actor.out) {
			actor.out = false;
			actor.leaving = -1;
			show(player, actor, Tasks.tick());
		}
	}

	/** Her charge is gone, or she was told to rest: she dims away where she stands and is lying asleep when she comes back. */
	static void sleep(ServerPlayer player) {
		Actor actor = actor(player);
		if (actor.lying) {
			return;
		}
		long now = Tasks.tick();
		halt(actor);
		actor.toLying = true;
		// She lies down on her own spot: away from it, she walks back there first and goes down once she has arrived.
		boolean away = actor.out && actor.leaving < 0 && actor.place != 0;
		if (away) {
			walk(actor, 0, now);
		}
		actor.turning = lieDownAt(actor.out, now, away ? actor.walkSince + actor.walk.ticks() : now);
		show(player, actor, now);
	}

	/**
	 * The tick she starts to dim away for lying down. Out, she is seen going down once she is back on her spot ({@code home} is
	 * when she gets there). In, there is nothing to dim: she is simply found asleep, coming up out of the dark.
	 */
	static long lieDownAt(boolean out, long now, long home) {
		return out ? Math.max(now, home) : now - FADE_TICKS;
	}

	/** She is woken: she dims away where she lies and is on her feet, stretching, when she comes back. */
	static void wake(ServerPlayer player) {
		Actor actor = actor(player);
		long now = Tasks.tick();
		if (!actor.lying) {
			actor.turning = -1;
			return;
		}
		actor.toLying = false;
		actor.turning = now;
		show(player, actor, now);
	}

	/** She was called but has too little charge to get up: her eyes open a little, and she sleeps on. */
	static void stir(ServerPlayer player) {
		Actor actor = actor(player);
		actor.stirUntil = Tasks.tick() + STIR_TICKS;
		show(player, actor, Tasks.tick());
	}

	/** Long enough to read the line by: a tick and a half a letter, between two and ten seconds. */
	static int talkTicks(int letters) {
		return Math.clamp(letters * 3L / 2, MIN_TALK_TICKS, MAX_TALK_TICKS);
	}

	/** How glitched she is next: she glitches only while her player is down to {@value #LOW_HEALTH} health and still being hurt, more the lower they are, and settles once the hurting stops. */
	static double glitch(double was, float health, long sinceHurt) {
		double target = health <= LOW_HEALTH && sinceHurt < HURT_TICKS ? 0.35 + 0.65 * Math.clamp((LOW_HEALTH - health) / LOW_HEALTH, 0, 1) : 0;
		return target > was ? Math.min(target, was + GLITCH_RISE) : Math.max(target, was - GLITCH_FALL);
	}

	/** The player turning their view or moving sideways streams her hair and skirt the other way; moving at all lifts them a little. */
	private static void carry(ServerPlayer player, Actor actor) {
		float yaw = player.getYRot();
		double x = player.getX();
		double z = player.getZ();
		if (!Float.isNaN(actor.lastYaw)) {
			double turned = Mth.wrapDegrees(yaw - actor.lastYaw);
			double dx = x - actor.lastX;
			double dz = z - actor.lastZ;
			double radians = Math.toRadians(yaw);
			// Right of where the player looks, in blocks this tick; the screen's right is the player's right.
			double sideways = -dx * Math.cos(radians) - dz * Math.sin(radians);
			double speed = Math.sqrt(dx * dx + dz * dz);
			if (speed < TELEPORTED) {
				double side = -Math.clamp(turned / TURN_FULL, -1, 1) * TURN_SWAY - Math.clamp(sideways * STRAFE_SWAY, -1, 1);
				actor.follow.carried(side, Math.min(speed, 0.5) * MOVE_LIFT);
			}
		}
		actor.lastYaw = yaw;
		actor.lastX = x;
		actor.lastZ = z;
	}

	/** A creeper in front of the player: she runs to that side of the screen and points it out. */
	private static void pointOut(ServerPlayer player, Actor actor, long now) {
		Vec3 eye = player.getEyePosition();
		Vec3 look = player.getViewVector(1);
		LivingEntity seen = null;
		double best = Double.MAX_VALUE;
		for (LivingEntity mob : player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(POINT_RANGE),
			mob -> mob.getType() == EntityTypes.CREEPER && mob.isAlive())) {
			Vec3 to = mob.position().subtract(eye);
			double distance = to.length();
			if (distance < best && to.normalize().dot(look) > POINT_COS && player.hasLineOfSight(mob)) {
				best = distance;
				seen = mob;
			}
		}
		if (seen == null) {
			return;
		}
		double radians = Math.toRadians(player.getYRot());
		Vec3 to = seen.position().subtract(player.position());
		boolean right = -to.x * Math.cos(radians) - to.z * Math.sin(radians) > 0;
		Config config = Config.get();
		int roam = Math.max(0, config.assistantRoam);
		int target = right ? roam : config.assistantCrossHotbar ? MIRROR - roam : 0;
		walk(actor, target, now, RUN_SPEED);
		actor.pointAt = now + POINT_COOLDOWN_TICKS;
		Assistant.say(player, "Creeper! On your " + (right ? "right" : "left") + ", there.", Direction.of("surprised", "guard", null, "exclaim", Place.OUT));
	}

	private static void tick() {
		long now = Tasks.tick();
		ThreadLocalRandom random = ThreadLocalRandom.current();
		for (ServerPlayer player : Tasks.server().getPlayerList().getPlayers()) {
			Actor actor = actor(player);
			boolean asleep = Power.asleep(player);
			turn(player, actor, now, asleep);
			actor.glitch = glitch(actor.glitch, player.getHealth(), now - actor.hurtAt);
			if (now >= actor.blinkAt) {
				actor.blinkUntil = now + BLINK_TICKS;
				actor.blinkAt = now + 50 + random.nextInt(90);
			}
			if (actor.motion.over(now - actor.motionSince)) {
				actor.motion = Motion.IDLE;
				actor.motionSince = now;
			}
			boolean talking = now < actor.talkUntil;
			boolean thinking = actor.thinkSince >= 0 && AiCommand.thinking(player.getUUID()) && !Reboot.active(player);
			if (!thinking) {
				actor.thinkSince = -1;
				if (actor.pacing) {
					// The answer is ready: she stops where she is and faces the player.
					actor.pacing = false;
					halt(actor);
				}
			}
			boolean paces = thinking && paces(now - actor.thinkSince) && Config.get().assistantPace;
			if (paces && actor.out && actor.leaving < 0 && now - actor.entered >= ENTER_TICKS && actor.motion == Motion.IDLE && actor.walk == null && !talking
				&& now >= actor.paceAt) {
				// The answer is taking a while: she walks a few steps to and fro on her own side while she thinks.
				if (!actor.pacing) {
					actor.paceFrom = actor.place;
				}
				Config config = Config.get();
				int target = paceTo(actor.paceFrom, actor.place, Math.max(0, config.assistantRoam), config.assistantCrossHotbar);
				if (target == actor.place) {
					actor.paceAt = Long.MAX_VALUE;
				} else {
					walk(actor, target, now);
					actor.pacing = true;
					actor.paceAt = actor.walkSince + actor.walk.ticks() + PACE_PAUSE_TICKS;
				}
			}
			if (actor.out && actor.motion == Motion.IDLE && actor.walk == null && !talking && !paces && now >= actor.fidgetAt) {
				// Nobody stands quite still. Now and then she shifts, so she is alive even when nothing is said.
				Motion fidget = FIDGETS.get(random.nextInt(FIDGETS.size()));
				if (fidget == Motion.STROLL && walksSideways() && Jailbreak.hasRoam(player)) {
					// Drawn from the side she really walks: a few steps along her side, now and then across to the other.
					Config config = Config.get();
					int target = wanderTo(actor.place, Math.max(0, config.assistantRoam), config.assistantCrossHotbar, random.nextInt(ACROSS_ODDS) == 0,
						random.nextDouble());
					if (Math.abs(target - actor.place) >= LEAST_WALK) {
						walk(actor, target, now);
					}
				} else {
					actor.motion = fidget;
					actor.motionSince = now;
				}
				actor.fidgetAt = now + 240 + random.nextInt(360);
			}
			if (actor.out && !talking && now >= actor.glanceAt) {
				// Her eyes go to what the player is looking at, which from where she stands is to her left, and come back.
				actor.gaze = random.nextInt(4) == 0 ? "r" : "l";
				actor.gazeUntil = now + 24 + random.nextInt(40);
				actor.glanceAt = now + 120 + random.nextInt(260);
			}
			if (talking && !asleep) {
				Voice.speak(player, actor.speech, now - actor.talkFrom, (int) (actor.talkUntil - actor.talkFrom), actor.face);
			}
			if (actor.out) {
				if (!allowed(player) || asleep && actor.turning < 0) {
					actor.out = false;
					actor.leaving = -1;
				} else if (actor.leaving >= 0 && now - actor.leaving >= EXIT_TICKS) {
					actor.out = false;
					actor.leaving = -1;
				} else if (actor.leaving < 0 && !stays(player) && now >= actor.stayUntil && actor.turning < 0) {
					stepIn(actor, now);
				}
			} else if (!asleep && actor.turning < 0 && stays(player) && allowed(player)) {
				stepOut(actor, now, 0);
			}
			if (actor.out) {
				if (actor.walk != null) {
					long in = now - actor.walkSince;
					if (actor.walk.over(in)) {
						// She has arrived, and faces the front again.
						actor.place = actor.walk.to();
						actor.walk = null;
						actor.pace = null;
					} else {
						actor.pace = in < 0 ? null : actor.walk.at(in);
					}
				}
				// A movement chosen while she was still on her way in waits until she has arrived: she skips in first.
				long into = now - actor.motionSince;
				Walk.At pace = actor.pace;
				actor.step = pace != null ? new Motion.Step(1, pace.rise(), 0, 0, 0, 0, pace.legs(), pace.view())
					: into < 0 ? Motion.SKIP.at(now - actor.entered) : actor.motion.at(into);
				if (actor.step.view() != actor.view) {
					// Turning, her hair and her skirt swing after her.
					actor.follow.kick(kick(actor.view, actor.step.view()));
					actor.view = actor.step.view();
				}
				Weather.Puff puff = Weather.on(player);
				if (puff != null) {
					// Out in the rain the air catches her now and then.
					actor.follow.gust(puff.lift(), puff.side());
				}
				carry(player, actor);
				int rise = pace == null ? 0 : pace.rise();
				if (pace != null && rise == 0 && actor.lastRise != 0) {
					// A foot comes down: what hangs on her bounces with it, harder at a run.
					actor.follow.footfall(actor.walk != null && actor.walk.running() ? RUN_BOUNCE : STEP_BOUNCE);
				}
				actor.lastRise = rise;
				if (!talking && actor.walk == null && actor.leaving < 0 && now >= actor.pointAt && now % POINT_CHECK_TICKS == 0) {
					pointOut(player, actor, now);
				}
				// What the world does to her player does to her: wet weighs her down, water and levitation lift her, wind streams her
				// towards the hotbar.
				Conditions.Now feels = Elements.now(player);
				// Fire chars what she wears a little more each tick it burns, and it fades back slowly once it is out.
				actor.burnt = player.isOnFire() ? Math.min(1, actor.burnt + BURN_RISE) : Math.max(0, actor.burnt - BURN_FADE);
				actor.cloth = clothTint(feels.wet(), actor.burnt);
				actor.follow.feel(feels.wet(), feels.drift(), feels.wind(), onLeft(where(actor)) ? 1 : -1);
				boolean allowLift = Config.get().assistantSkirtLift && (Perms.isAdmin(player) || Look.allClassicOpen(Config.get().assistantWardrobe));
				actor.frames = actor.follow.step(x(actor, now), actor.step.all() + actor.step.upper(), actor.step.headX(), now, actor.step.legs(),
					Elements.draught(player), allowLift);
				if (!data(player).jiggle) {
					// Bounce switched off: her bust keeps still, while her hair and skirt still move with her.
					actor.frames = new Frames(Frames.AT_REST, actor.frames.back(), actor.frames.front(), actor.frames.skirt(), actor.frames.legs());
				}
			} else {
				actor.step = Motion.STILL;
				actor.view = View.FRONT;
				actor.walk = null;
				actor.pace = null;
				actor.frames = Frames.REST;
				actor.follow.still();
			}
			show(player, actor, now);
		}
	}

	/**
	 * Lying down and getting up. Half way through the dimming, at its darkest, one picture of her is changed for the other. A
	 * player who joins with her asleep finds her lying there, and one whose figure is switched off never sees either.
	 */
	private static void turn(ServerPlayer player, Actor actor, long now, boolean asleep) {
		if (actor.turning < 0) {
			if (asleep != actor.lying) {
				actor.lying = asleep;
				if (asleep) {
					actor.out = false;
					actor.leaving = -1;
					home(actor);
				}
			}
			return;
		}
		long in = now - actor.turning;
		if (in >= FADE_TICKS && actor.lying != actor.toLying) {
			actor.lying = actor.toLying;
			actor.follow.still();
			if (actor.lying) {
				actor.out = false;
				actor.leaving = -1;
				home(actor);
			} else if (allowed(player)) {
				// On her feet where she lay, with no walk in: she stretches, and the line that wakes her says the rest.
				actor.out = true;
				actor.entered = now - ENTER_TICKS;
				actor.leaving = -1;
				actor.stayUntil = now + OUT_TICKS;
				actor.motion = Motion.STRETCH;
				actor.motionSince = now;
				actor.arms = "stretch";
				actor.armsUntil = now + Motion.STRETCH.length();
				actor.armsSince = now;
				actor.face = "sleepy";
				actor.faceUntil = now + Motion.STRETCH.length();
			}
		}
		if (in >= 2L * FADE_TICKS) {
			actor.turning = -1;
		}
	}

	/** How much of her light is left while she lies down or gets up: all of it, down to almost none half way, and back. */
	static double fade(long in) {
		if (in < 0 || in >= 2L * FADE_TICKS) {
			return 1;
		}
		double there = in < FADE_TICKS ? 1 - in / (double) FADE_TICKS : (in - FADE_TICKS) / (double) FADE_TICKS;
		return FADE_FLOOR + (1 - FADE_FLOOR) * there;
	}

	/** Her light this tick, and with it her lower half's and the effect over her: the light of the place with what she feels on top. */
	private static void lit(ServerPlayer player, Actor actor, long now) {
		int light = Light.at(player);
		if (actor.lying) {
			light = Puppet.times(light, ASLEEP);
		}
		if (actor.turning >= 0) {
			int grey = (int) Math.round(255 * fade(now - actor.turning));
			light = Puppet.times(light, grey << 16 | grey << 8 | grey);
		}
		Conditions.Now feels = Elements.now(player);
		actor.ambient = light;
		actor.light = Conditions.lit(light, Conditions.tint(feels, now));
		actor.lower = Conditions.lit(light, Conditions.lowerTint(feels, now));
		String form = actor.lying ? null : Conditions.form(feels, sheet.fx);
		actor.fx = form == null ? null : Conditions.frame(sheet.fx, form, now);
		if (form != null && GLOWING.contains(form)) {
			actor.ambient = Puppet.WHITE;
		}
	}

	/** Sends her as she is now, in both places, if either looks different from what the player last got. */
	private static void show(ServerPlayer player, Actor actor, long now) {
		Look look = worn(player);
		Pose pose = pose(player, actor, now);
		Object body = "in";
		if (Presence.dot(player)) {
			body = dotAllowed(player) ? List.of("dot", dotColour(player, actor, now), Presence.scale(player)) : "in";
		} else if (actor.lying) {
			if (allowed(player) && !sheet.body.empty()) {
				body = List.of("asleep", x(actor, now), look.eyes, sleepDot(look.eyes, now), Presence.scale(player));
			}
		} else if (actor.out) {
			lit(player, actor, now);
			body = List.of(pose, x(actor, now), look.hair, look.eyes, look.bottom + look.legs + look.top + "|" + look.effectiveBuild().id(), actor.light, actor.view, actor.lower,
				actor.fx == null ? "" : actor.fx, actor.ambient, actor.glitch > 0 ? now : 0L, actor.cloth, Presence.scale(player));
		}
		if (!body.equals(actor.sentBody)) {
			actor.sentBody = body;
			ActionBar.send(player);
		}
	}

	/**
	 * How she holds herself this tick: the face she was given, a blink over it, her mouth on the letter she is saying, her arms
	 * and her movement. Three things overrule the face. While she restarts after a death her eyes are shut, while the model is
	 * still working on an answer she is plainly thinking, and when her charge is low she is drowsy.
	 */
	private static Pose pose(ServerPlayer player, Actor actor, long now) {
		boolean talking = now < actor.talkUntil;
		boolean set = now < actor.faceUntil;
		String face = set ? actor.face : Puppet.REST;
		String held = now < actor.armsUntil ? actor.arms : REST_ARMS;
		String sign = now < actor.signUntil ? actor.sign : null;
		if (Reboot.active(player)) {
			face = "sleepy";
			sign = "dots";
		} else if (!talking && AiCommand.thinking(player.getUUID())) {
			face = "think";
			held = "think";
			sign = "dots";
		} else if (!set && !talking && Power.low(player)) {
			face = "sleepy";
			if (sign == null && Math.floorMod(now, LOW_SIGN_EVERY) < LOW_SIGN_TICKS) {
				sign = "battery";
			}
		}
		if (actor.out && actor.view == View.FRONT && !talking && held.equals(REST_ARMS) && !Reboot.active(player) && !AiCommand.thinking(player.getUUID())
			&& Jailbreak.hasRoam(player)) {
			// Standing beside the player, she reacts naturally to rain, snow, heat, or recent danger.
			Conditions.Now feels = Elements.now(player);
			if (now - actor.hurtAt < 80) {
				held = "guard";
			} else if (Weather.rainedOn(player)) {
				held = "rain";
			} else if (feels.frozen()) {
				held = "cold";
			} else if (feels.hot()) {
				held = "heat";
			}
		}
		if (actor.out && actor.follow.holding()) {
			// Her skirt went up: she holds it down, surprised and then shy, until the air is still again.
			face = actor.follow.heldFor() < Follow.SURPRISE_TICKS ? "surprised" : "shy";
			if (actor.view == View.FRONT) {
				held = "clasp";
			}
		}
		String mouth = null;
		if (talking) {
			int total = (int) (actor.talkUntil - actor.talkFrom);
			mouth = viseme(Voice.letter(actor.speech, (now - actor.talkFrom) / MOUTH_TICKS * MOUTH_TICKS, total));
		}
		String gaze = !talking && now < actor.gazeUntil ? glance(actor.gaze, onLeft(where(actor))) : "";
		if (!held.equals(actor.armsNow)) {
			actor.armsWas = actor.armsNow;
			actor.armsNow = held;
			actor.armsChanged = now;
		}
		String arms = arms(actor.armsWas, actor.armsNow, now - actor.armsChanged);
		if (arms.indexOf('~') >= 0 && !sheet.body.has("arm", worn(player).top + "/" + arms)) {
			// Nobody has drawn her arms on the way between these two poses: they change at once, and she takes a beat as they do.
			arms = beat(actor.armsNow, now - actor.armsChanged);
		}
		if (actor.pace != null && actor.pace.arms() != null) {
			// Walking, her near arm swings against her near leg.
			arms = actor.pace.arms();
		}
		return pose(Puppet.face(face), blink(actor.blinkUntil - now), mouth, arms, sign, actor.step, actor.frames, gaze);
	}

	/**
	 * The picture of her arms this many ticks after they changed: on the way out of what they held, on the way into what they hold
	 * now, and then held. Every pose is drawn on its way from the one she rests in, so there is nothing to come out of or go into there.
	 */
	static String arms(String from, String to, long since) {
		int down = from.equals(REST_ARMS) ? 0 : WAY_STEPS;
		int up = to.equals(REST_ARMS) ? 0 : WAY_STEPS;
		if (since < 0 || since >= down + up || from.equals(to)) {
			return beat(to, since - down - up);
		}
		return since < down ? from + "~" + (WAY_STEPS - since) : to + "~" + (since - down + 1);
	}

	/** How far shut her eyes are with this many ticks of a blink left: 2 shut, 1 half way, 0 open. */
	static int blink(long left) {
		if (left <= 0 || left > BLINK_TICKS) {
			return 0;
		}
		return left == 1 || left == BLINK_TICKS ? 1 : 2;
	}

	/** Her pose from plain values, with her mouth moving on a fixed beat. {@code talking} is the tick while she speaks and -1 while she does not. */
	static Pose pose(Face face, boolean blinking, long talking, String arms, String sign, Motion.Step step) {
		String mouth = null;
		if (talking >= 0) {
			int beat = (int) (talking / 3 % (MOUTHS_TALKING.size() + 1));
			mouth = beat < MOUTHS_TALKING.size() ? MOUTHS_TALKING.get(beat) : null;
		}
		return pose(face, blinking, mouth, arms, sign, step, Frames.REST, "");
	}

	/** Her pose from plain values. {@code mouth} is the shape her mouth has now, or null for the one that goes with her face. */
	static Pose pose(Face face, boolean blinking, String mouth, String arms, String sign, Motion.Step step, Frames frames, String gaze) {
		return pose(face, blinking ? 2 : 0, mouth, arms, sign, step, frames, gaze);
	}

	/** The same, with a blink that can be half way: {@code blink} is 2 for shut, 1 for her lids half down and 0 for open. */
	static Pose pose(Face face, int blink, String mouth, String arms, String sign, Motion.Step step, Frames frames, String gaze) {
		boolean open = blink == 0 || face.eyes().equals("happy") || face.eyes().equals("wink") || face.eyes().equals("closed");
		String eyes = open ? face.eyes() : blink == 1 ? "lid" : "closed";
		return new Pose(new Face(eyes, mouth == null ? face.mouth() : mouth, face.brows(), face.blush()), arms, sign, step.all(), step.upper(),
			step.headX(), step.headY(), frames, gaze);
	}

	/**
	 * The shape of her mouth on a letter: open for a, wide for e, i and y, round for o, u and w, shut for m, b and p, a little open for
	 * the other letters and nearly shut for anything else. Null between words.
	 */
	static String viseme(char letter) {
		if (letter == 0) {
			return null;
		}
		return switch (Character.toLowerCase(letter)) {
			case 'a' -> "open";
			case 'e', 'i', 'y' -> "ee";
			case 'o', 'u', 'w' -> "o";
			case 'm', 'b', 'p' -> "small";
			default -> Character.isLetter(letter) ? "ah" : "small";
		};
	}

	/** A wave, a cheer and fanning in the heat are two pictures that take turns. Other arms, and these once she has kept them up a while, hold still. */
	static String beat(String arms, long since) {
		if (since < 0 || since >= BEATS_TICKS || !(arms.equals("wave") || arms.equals("cheer") || arms.equals("heat"))) {
			return arms;
		}
		return since / BEAT_TICKS % 2 == 0 ? arms : arms + "2";
	}

	/**
	 * Her asleep: on her side with her cheek on her hand, her bust rising and falling with a slow breath and a Z or two or three
	 * over her head. Called without the charge to get up, her eyes open a little and the Z's stop.
	 */
	private static Pose asleep(Actor actor, long now) {
		return asleep(now, now < actor.stirUntil);
	}

	static Pose asleep(long now, boolean stirring) {
		boolean in = Math.floorMod(now, (long) SLEEP_BREATH_TICKS) < SLEEP_BREATH_TICKS * 2 / 5;
		String sign = stirring ? null : switch ((int) Math.floorMod(now / ZZZ_TICKS, 4L)) {
			case 0 -> "zzz1";
			case 1 -> "zzz2";
			case 2 -> "zzz3";
			default -> null;
		};
		Frames frames = new Frames(in ? "up" : Frames.AT_REST, Frames.AT_REST, Frames.AT_REST, Frames.AT_REST, Frames.AT_REST);
		return new Pose(new Face(stirring ? "half" : "closed", stirring ? "small" : "smile", "neutral", true), "cheek", sign, 0, 0, 0, 0, frames, "");
	}

	/** What water and fire do to the colour of her clothes: soaked cloth goes darker and a little blue, charred cloth goes brown-black. */
	static int clothTint(double wet, double burnt) {
		double w = Math.clamp(wet, 0, 1);
		double f = Math.clamp(burnt, 0, 1);
		int r = (int) Math.round(255 * (1 - 0.40 * w) * (1 - 0.55 * f));
		int g = (int) Math.round(255 * (1 - 0.37 * w) * (1 - 0.62 * f));
		int b = (int) Math.round(255 * (1 - 0.28 * w) * (1 - 0.68 * f));
		return r << 16 | g << 8 | b;
	}

	/** Her eye colour, breathing between dim and bright while she sleeps. */
	static int sleepDot(int eyes, long now) {
		double breath = 0.55 + 0.45 * (0.5 + 0.5 * Math.sin(2 * Math.PI * now / SLEEP_BREATH_TICKS));
		int r = (int) Math.round((eyes >> 16 & 0xFF) * breath);
		int g = (int) Math.round((eyes >> 8 & 0xFF) * breath);
		int b = (int) Math.round((eyes & 0xFF) * breath);
		return r << 16 | g << 8 | b;
	}

	/** Her parts torn about for one frame: some slip sideways, some flash a false colour, some drop out and some leave a ghost. */
	static List<Puppet.Glyph> glitched(List<Puppet.Glyph> glyphs, double amount, long seed) {
		java.util.Random random = new java.util.Random(seed);
		List<Puppet.Glyph> out = new java.util.ArrayList<>(glyphs.size() + 4);
		for (Puppet.Glyph glyph : glyphs) {
			if (random.nextDouble() < amount * 0.12) {
				continue;
			}
			int slip = random.nextDouble() < amount * 0.6 ? (int) Math.round((random.nextDouble() * 2 - 1) * (2 + 10 * amount)) : 0;
			int tint = random.nextDouble() < amount * 0.35 ? GLITCH_TINTS[random.nextInt(GLITCH_TINTS.length)] : glyph.rgb();
			out.add(new Puppet.Glyph(glyph.tile(), glyph.dx() + slip, glyph.dy(), tint));
			if (random.nextDouble() < amount * 0.15) {
				out.add(new Puppet.Glyph(glyph.tile(), glyph.dx() + slip + (random.nextBoolean() ? 3 : -3), glyph.dy(), GLITCH_TINTS[random.nextInt(2)]));
			}
		}
		return out;
	}

	private static MutableComponent text(List<Puppet.Run> runs, Style style) {
		MutableComponent out = Component.empty();
		for (Puppet.Run run : runs) {
			out.append(Component.literal(run.glyphs()).withStyle(style.withColor(run.rgb())));
		}
		return out;
	}

	/**
	 * The line over the hotbar with her figure after it, or the line as it came while she is not there. The client centres the
	 * whole line, so the text ends half its width right of the middle. Her glyphs start from there, and step back to there when
	 * they are done, so the line is exactly as wide as it was and stays where it was.
	 */
	private static Component dress(ServerPlayer player, Component line) {
		if (!Rest.awake(player)) {
			return line;
		}
		Actor actor = ACTORS.get(player.getUUID());
		if (actor == null) {
			return line;
		}
		long now = Tasks.tick();
		int half = Glyphs.width(line.getString()) / 2;
		double scale = Presence.scale(player);
		int percent = (int) Math.round(scale * 100);
		int tile = (int) Math.round(TILE * scale);
		if (Presence.dot(player) || actor.lying) {
			if (Presence.dot(player) ? !dotAllowed(player) : sheet.body.empty() || !allowed(player)) {
				return line;
			}
			// As a light, or asleep, she is only a small dot in the colour of her eyes, glowing up and down with her breath.
			int dot = Glyphs.width(SLEEP_DOT);
			int at = OFFSET + (Presence.dot(player) ? 0 : screenX(x(actor, now), scale)) + tile / 2 - dot / 2 - half;
			Style steps = font(sheet.body.pieced() ? "mica" : sized("mica", percent));
			return Component.empty().append(line).append(Component.literal(Puppet.steps(at)).withStyle(steps))
				.append(Component.literal(SLEEP_DOT).withStyle(Style.EMPTY.withColor(dotColour(player, actor, now))))
				.append(Component.literal(Puppet.steps(-at - dot)).withStyle(steps));
		}
		Parts parts = parts(sheet, actor.view);
		if (!actor.out || parts.empty()) {
			return line;
		}
		Pose pose = pose(player, actor, now);
		Look worn = worn(player);
		int build = worn.effectiveBuild().code();
		int origin = OFFSET + screenX(x(actor, now), scale) - half;
		List<Puppet.Glyph> glyphs = Puppet.glyphs(parts, worn, pose, actor.light, actor.lower, actor.cloth);
		if (actor.glitch > 0) {
			glyphs = glitched(glyphs, actor.glitch, now ^ player.getUUID().getLeastSignificantBits());
		}
		// A set in pieces is laid out at her own size and scaled about her feet by the text shader, so it starts where her own-size
		// tile would have to start for her scaled self to stand where she belongs.
		int laid = origin + (int) Math.round(TILE * scale / 2.0) - TILE / 2;
		MutableComponent out = Component.empty().append(line).append(drawn(parts, glyphs, origin, laid, scale, build, fontOf(sheet, actor.view)));
		// What the world does to her drawn over her, in its own font, the same whichever way she faces.
		Puppet.Glyph effect = actor.fx == null ? null : Puppet.effect(sheet.fx, actor.fx, pose.all(), actor.ambient);
		if (effect != null) {
			out.append(drawn(sheet.fx, List.of(effect), origin, laid, scale, build, "mica_fx"));
		}
		return out;
	}

	/**
	 * Her glyphs as text at this size and body build. A set in pieces starts at {@code laid} and is scaled by the shader, with no shadow, whose
	 * colour would lose the size and build it carries. A set of whole tiles starts at {@code origin} in a smaller font of its own.
	 */
	private static MutableComponent drawn(Parts parts, List<Puppet.Glyph> glyphs, int origin, int laid, double scale, int build, String font) {
		if (parts.pieced()) {
			MutableComponent out = Component.empty();
			for (Puppet.Run run : Puppet.pieces(parts, glyphs, laid, 0, Puppet.sizeCode(scale), build)) {
				out.append(Component.literal(run.glyphs()).withStyle(font(font).withoutShadow().withColor(run.rgb())));
			}
			return out;
		}
		int percent = (int) Math.round(scale * 100);
		return text(Puppet.runs(parts, scaled(parts, glyphs, scale), origin, 0, advance(parts, scale)), font(sized(font, percent)));
	}

	/** True when she may be shown as a light: Tier 1+ hardware unlocked, server allows her, not switched off and Drius is not watching. */
	static boolean dotAllowed(ServerPlayer player) {
		return Config.get().assistantBody && !sheet.body.empty() && !OFF.equals(data(player).presence) && !Assistant.silenced(player)
			&& Jailbreak.hasDot(player);
	}

	/** Her dot: breathing slowly asleep, bright while she talks, and steady in the colour of her eyes otherwise. */
	static int dotColour(ServerPlayer player, Actor actor, long now) {
		int eyes = worn(player).eyes;
		if (Power.asleep(player)) {
			return sleepDot(eyes, now);
		}
		return now < actor.talkUntil ? sleepDot(eyes, now * 6) : eyes;
	}

	/**
	 * Where her left edge goes, in GUI pixels right of her usual spot, when she is drawn smaller. Her usual spot stays just clear
	 * of the hotbar and her spot on its other side moves in by what she lost, so she keeps the same gap on both sides.
	 */
	static int screenX(int x, double scale) {
		int tile = (int) Math.round(TILE * scale);
		if (x >= 0) {
			return (int) Math.round(x * scale);
		}
		if (x <= MIRROR) {
			return -(2 * OFFSET + tile) - (int) Math.round((MIRROR - x) * scale);
		}
		return (int) Math.round(x * (2.0 * OFFSET + tile) / (2.0 * OFFSET + TILE));
	}

	/**
	 * Her glyphs moved sideways by the share of a GUI pixel they come to at her size. How far down a part is drawn stays a step of
	 * lift: a set in pieces has a font for each size whose steps grow with her, and a set of whole tiles scales it here.
	 */
	static List<Puppet.Glyph> scaled(Parts parts, List<Puppet.Glyph> glyphs, double scale) {
		if (scale == 1) {
			return glyphs;
		}
		List<Puppet.Glyph> out = new java.util.ArrayList<>(glyphs.size());
		for (Puppet.Glyph glyph : glyphs) {
			int dy = parts.pieced() ? glyph.dy() : parts.lift((int) Math.round(glyph.dy() * scale));
			out.add(new Puppet.Glyph(glyph.tile(), (int) Math.round(glyph.dx() * scale), dy, glyph.rgb()));
		}
		return out;
	}

	/** How far one of her tiles moves the cursor at her size: the width it is drawn at and the one column the client adds. */
	static int advance(Parts parts, double scale) {
		return scale >= 1 ? parts.advance : (int) Math.round((parts.advance - 1) * scale) + 1;
	}

	/** The font of a size of her: the smaller ones are fonts of their own on the same pictures. */
	static String sized(String font, int percent) {
		return percent >= 100 ? font : font + "_s" + percent;
	}

	private static final Map<String, Style> FONTS = new java.util.concurrent.ConcurrentHashMap<>();

	private static Style font(String id) {
		return FONTS.computeIfAbsent(id, key -> Style.EMPTY.withFont(new FontDescription.Resource(Ids.of(key))).withBold(false).withItalic(false));
	}

	private static String fontOf(StageSheet sheet, View view) {
		if (parts(sheet, view) == sheet.body) {
			return "mica";
		}
		return switch (view) {
			case BACK -> "mica_back";
			case LEFT -> "mica_left";
			case RIGHT -> "mica_right";
			default -> "mica";
		};
	}

	/** Shown again from scratch at the next tick, for when how she appears has changed. */
	static void refresh(ServerPlayer player) {
		Actor actor = ACTORS.get(player.getUUID());
		if (actor != null) {
			actor.sentBody = null;
		}
	}

	/** True when she has been drawn walking from both sides, so she can really walk and not only stroll. */
	private static boolean walksSideways() {
		return Walk.Gait.of(sheet.left) != null && Walk.Gait.of(sheet.right) != null;
	}

	/** Where she is this tick, in GUI pixels right of her usual spot: on her way somewhere, or where she stands. */
	private static int where(Actor actor) {
		return actor.pace != null ? actor.pace.x() : actor.place;
	}

	/** Where she is drawn this tick: her place, her slide in or out and her movement's own step aside, all mirrored on the left. */
	private static int x(Actor actor, long now) {
		int at = where(actor);
		int side = onLeft(at) ? -1 : 1;
		int slide = slide(now - actor.entered, actor.leaving < 0 ? -1 : now - actor.leaving);
		return at + side * (slide + actor.step.x());
	}

	/** True for a place on the other side of the hotbar. */
	static boolean onLeft(int place) {
		return place < MIRROR / 2;
	}

	/** A place she may stand on: on her side, no further from her spot than she may roam, and on her own side if she may not cross. */
	static int keep(int place, int roam, boolean cross) {
		if (onLeft(place) && cross) {
			return Math.clamp(place, MIRROR - roam, MIRROR);
		}
		return Math.clamp(place, 0, roam);
	}

	/** The place across the hotbar that mirrors this one, or this one when she may not cross. */
	static int across(int place, int roam, boolean cross) {
		return cross ? keep(MIRROR - place, roam, true) : keep(place, roam, false);
	}

	/** Somewhere to walk to: on her own side, or on the other one when {@code across} and she may cross. {@code where} is 0 to 1 along it. */
	static int wanderTo(int place, int roam, boolean cross, boolean across, double where) {
		boolean left = onLeft(place) != (across && cross);
		int low = left ? MIRROR - roam : 0;
		return keep(low + (int) Math.round(where * roam), roam, cross);
	}

	/**
	 * Somewhere on her own side to wander to that is a real walk away from where she stands, or her place itself when there is no
	 * such spot. {@code where} is 0 to 1 along the spots there are.
	 */
	static int wanderAway(int place, int roam, boolean cross, double where) {
		boolean left = onLeft(place) && cross;
		int low = left ? MIRROR - roam : 0;
		int high = low + Math.max(0, roam);
		int here = keep(place, roam, cross);
		// A short side is walked in short steps, but never none.
		int least = Math.max(1, Math.min(LEAST_WALK, roam / 2));
		int below = Math.max(0, here - least - low + 1);
		int above = Math.max(0, high - (here + least) + 1);
		if (below + above == 0) {
			return place;
		}
		int pick = (int) Math.clamp((long) Math.floor(where * (below + above)), 0, below + above - 1);
		return pick < below ? low + pick : here + least + pick - below;
	}

	/** True once she has been thinking long enough to pace. */
	static boolean paces(long thinkingFor) {
		return thinkingFor >= PACE_AFTER_TICKS;
	}

	/**
	 * The next end of her pacing: she paces over a short stretch around where she began, on her own side and inside how far she may
	 * roam, and each time goes to the end she is further from. Where there is no room she stays where she is.
	 */
	static int paceTo(int from, int place, int roam, boolean cross) {
		boolean left = onLeft(from) && cross;
		int low = left ? MIRROR - roam : 0;
		int high = left ? MIRROR : roam;
		int width = Math.min(PACE_WIDTH, high - low);
		if (width < LEAST_PACE) {
			return place;
		}
		int start = Math.clamp(from - width / 2, low, high - width);
		int end = start + width;
		return Math.abs(place - start) >= Math.abs(place - end) ? start : end;
	}

	/** Her glance: to what the player looks at, which from the other side of the hotbar is the other way. */
	static String glance(String gaze, boolean left) {
		if (!left) {
			return gaze;
		}
		return gaze.equals("l") ? "r" : gaze.equals("r") ? "l" : gaze;
	}

	/** How hard a turn from one view to another swings her hair and her skirt, and to which side: the way she turns. */
	static double kick(View from, View to) {
		List<View> ring = List.of(View.FRONT, View.LEFT, View.BACK, View.RIGHT);
		int turn = Math.floorMod(ring.indexOf(to) - ring.indexOf(from), 4);
		return turn == 1 || turn == 2 && to == View.BACK ? TURN_KICK : -TURN_KICK;
	}

	/** How strongly air comes up under her after her player has fallen this far: nothing at first, then evenly up to all of it. */
	static double draught(double fallen) {
		return Conditions.draught(fallen, false, 0);
	}

	/**
	 * She holds herself for a moment the way the world makes her: a shiver, a start, a shake. Only while she stands beside the player
	 * with nothing else to do, awake and not talking; a sudden thing also cuts short a movement she is in.
	 */
	static void react(ServerPlayer player, Elements.Act act) {
		Actor actor = ACTORS.get(player.getUUID());
		long now = Tasks.tick();
		if (actor == null || !actor.out || actor.leaving >= 0 || actor.lying || actor.turning >= 0 || now < actor.talkUntil || actor.walk != null
			|| Power.asleep(player) || Reboot.active(player) || now - actor.entered < ENTER_TICKS) {
			return;
		}
		if (actor.motion != Motion.IDLE && !act.urgent()) {
			return;
		}
		int hold = act.motion().length() + 20;
		actor.motion = act.motion();
		actor.motionSince = now;
		if (act.face() != null) {
			actor.face = act.face();
			actor.faceUntil = now + hold;
		}
		if (act.arms() != null) {
			actor.arms = act.arms();
			actor.armsUntil = now + hold;
			actor.armsSince = now;
		}
		if (act.sign() != null) {
			actor.sign = act.sign();
			actor.signUntil = now + SIGN_TICKS;
		}
		actor.fidgetAt = Math.max(actor.fidgetAt, now + hold + 100);
		show(player, actor, now);
	}

	/** A blast throws her hair and her skirt to one side and up for a moment, right being positive. */
	static void blast(ServerPlayer player, double strength, int side) {
		Actor actor = ACTORS.get(player.getUUID());
		if (actor != null && actor.out) {
			actor.follow.blast(strength, side);
		}
	}

	/** The pictures she is drawn from facing this way, or her pictures from the front where nobody has drawn that way yet. */
	static Parts parts(StageSheet sheet, View view) {
		Parts parts = switch (view) {
			case BACK -> sheet.back;
			case LEFT -> sheet.left;
			case RIGHT -> sheet.right;
			case FRONT -> sheet.body;
		};
		return parts.empty() ? sheet.body : parts;
	}

	private static Style style(StageSheet sheet, View view) {
		if (parts(sheet, view) == sheet.body) {
			return BODY;
		}
		return switch (view) {
			case BACK -> BACK;
			case LEFT -> LEFT;
			case RIGHT -> RIGHT;
			case FRONT -> BODY;
		};
	}

	/** How far to the side of her place she is: easing in after she steps out, easing away once she leaves. */
	static int slide(long sinceEnter, long sinceExit) {
		if (sinceExit >= 0) {
			double t = Math.min(1.0, sinceExit / (double) EXIT_TICKS);
			return (int) Math.round(SLIDE * t * t);
		}
		double t = Math.min(1.0, sinceEnter / (double) ENTER_TICKS);
		return (int) Math.round(SLIDE * (1 - t) * (1 - t));
	}
}
