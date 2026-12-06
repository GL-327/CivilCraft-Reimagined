package com.civilcraft.vfx;

import eu.pb4.polymer.virtualentity.api.elements.TextDisplayElement;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Locale;
import java.util.Map;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Display;
import net.minecraft.world.phys.Vec3;

/** Floating combat text: pops, drifts up and fades in about a second. */
public final class DamageNumbers {
	public enum Style {
		NORMAL(0xFFFFFF, 1.0f, ""),
		CRIT(0xFFAA00, 1.7f, "✦"),
		ABILITY(0x55FFFF, 1.1f, ""),
		TRUE(0xFFFFFF, 1.1f, ""),
		HEAL(0x55FF55, 1.0f, "+"),
		FIRE(0xFF8A2A, 1.1f, ""),
		POISON(0x7ACC3A, 1.0f, ""),
		FROST(0x9DE6FF, 1.1f, ""),
		VOID(0xB04CFF, 1.1f, ""),
		LIGHTNING(0xFFF04A, 1.2f, ""),
		/** Damage taken, so it reads differently from damage dealt. */
		HURT(0xFF3B3B, 0.9f, "-");

		private final int colour;
		private final float scale;
		private final String glyph;

		Style(int colour, float scale, String glyph) {
			this.colour = colour;
			this.scale = scale;
			this.glyph = glyph;
		}
	}

	private static final int LIFE = 25;
	private static final int WINDOW = 12;
	private static final int STACK_LIMIT = 4;
	private static final int MAX_BUCKETS = 64;
	/** Text pixels are 1/40 block at scale 1; this puts an ordinary number about 0.4 blocks tall. */
	private static final float SIZE = 1.8f;
	/** Pixels of drop shadow, in the number's own scale, kept behind the text. */
	private static final float SHADOW = 0.03f;

	/** Numbers landing in the same cell within a short window: fan the first few out, then merge into the last. */
	private record Cell(ServerLevel level, int x, int y, int z) {
	}

	private static final class Bucket {
		long lastTick;
		int count;
		long total;
		int side = 1;
		Scene scene;
		TextDisplayElement text;
		TextDisplayElement shadow;
		Style style;
	}

	private static final Map<Cell, Bucket> BUCKETS = new HashMap<>();

	private DamageNumbers() {
	}

	public static String format(long amount) {
		return String.format(Locale.ROOT, "%,d", amount);
	}

	public static Scene show(ServerLevel level, Vec3 pos, double amount, Style style) {
		long value = Math.round(amount);
		long now = level.getGameTime();
		Cell cell = new Cell(level, (int) Math.floor(pos.x / 1.5), (int) Math.floor(pos.y / 1.5), (int) Math.floor(pos.z / 1.5));
		Bucket bucket = BUCKETS.computeIfAbsent(cell, k -> new Bucket());
		if (now - bucket.lastTick > WINDOW || (bucket.scene != null && bucket.scene.isEnded())) {
			bucket.count = 0;
			bucket.total = 0;
			bucket.side = level.getRandom().nextBoolean() ? 1 : -1;
		}
		pruneIfLarge(now);
		bucket.lastTick = now;

		if (bucket.count >= STACK_LIMIT && bucket.scene != null && !bucket.scene.isEnded() && bucket.style == style) {
			bucket.total += value;
			bucket.text.setText(label(bucket.total, style));
			bucket.shadow.setText(shadowLabel(bucket.total, style));
			bucket.scene.touch();
			return bucket.scene;
		}

		int slot = bucket.count++;
		bucket.total = value;
		// Offsets are in the viewer's frame (billboard text), so "side" is always left or right on screen.
		double side = (slot % 2 == 0 ? 1 : -1) * bucket.side * (1.3 + 0.7 * slot);
		double rise = Math.min(slot, STACK_LIMIT) * 0.55;
		float s = style.scale * SIZE;
		float pop = style == Style.CRIT ? 1.9f : 1.45f;

		Scene scene = Scene.at(level, pos).budget(SceneVfx.Kind.NUMBER, 2).lifetime(LIFE);
		TextDisplayElement shadow = text(scene, shadowLabel(value, style), false, s * 0.3f);
		TextDisplayElement text = text(scene, label(value, style), true, s * 0.3f);

		scene.at(1, () -> move(scene, text, shadow, side * 0.4, 0.25, s * pop, 2));
		if (style == Style.CRIT) {
			scene.at(3, () -> move(scene, text, shadow, side * 0.5, 0.35, s * 0.95f, 1));
			scene.at(4, () -> move(scene, text, shadow, side * 0.6, 0.4, s * 1.12f, 1));
			scene.at(5, () -> move(scene, text, shadow, side * 0.65, 0.45, s, 1));
		} else {
			scene.at(3, () -> move(scene, text, shadow, side * 0.65, 0.4, s, 2));
		}
		scene.at(6, () -> move(scene, text, shadow, side * 0.8, 0.55 + rise * 0.4, s, 4));
		scene.at(10, () -> move(scene, text, shadow, side * 0.95, 0.85 + rise * 0.8, s, 8));
		scene.at(18, () -> {
			Displays.opacity(text, 150);
			Displays.opacity(shadow, 150);
			move(scene, text, shadow, side, 1.1 + rise, s * 0.8f, 4);
		});
		scene.at(22, () -> move(scene, text, shadow, side, 1.2 + rise, 0.01f, 2));

		bucket.scene = scene;
		bucket.text = text;
		bucket.shadow = shadow;
		bucket.style = style;
		return scene.start();
	}

	private static TextDisplayElement text(Scene scene, Component label, boolean bright, float scale) {
		TextDisplayElement e = Displays.billboard(Displays.text(label, Xf.identity().scale(scale)), Display.BillboardConstraints.CENTER);
		e.setBackground(0);
		e.setShadow(bright);
		e.setViewRange(0.5f);
		return scene.add(bright ? Displays.fullBright(e) : e);
	}

	/** Moves the number and its dark copy, which sits one text pixel down-right and just behind it. */
	private static void move(Scene scene, TextDisplayElement text, TextDisplayElement shadow, double x, double y, float scale, int ticks) {
		scene.tween(text, Xf.at(x, y, 0).scale(scale), ticks);
		scene.tween(shadow, Xf.at(x + SHADOW * scale, y - SHADOW * scale, -0.01).scale(scale), ticks);
	}

	private static Component label(long amount, Style style) {
		String body = body(amount, style);
		if (style == Style.CRIT) {
			return crit(body);
		}
		return Component.literal(body).withStyle(net.minecraft.network.chat.Style.EMPTY.withColor(style.colour).withBold(true));
	}

	private static Component shadowLabel(long amount, Style style) {
		return Component.literal(body(amount, style)).withStyle(net.minecraft.network.chat.Style.EMPTY.withColor(0x101018).withBold(true));
	}

	private static String body(long amount, Style style) {
		String digits = format(amount);
		if (style == Style.CRIT) {
			return style.glyph + " " + digits + " " + style.glyph;
		}
		return style.glyph.equals("+") || style.glyph.equals("-") ? style.glyph + digits : digits;
	}

	/** Gold at the left shading to red at the right, one colour per character. */
	private static Component crit(String text) {
		MutableComponent out = Component.empty();
		int n = text.length();
		for (int i = 0; i < n; i++) {
			double t = n == 1 ? 0 : (double) i / (n - 1);
			int g = (int) Geo.lerp(0xAA, 0x33, t);
			int rgb = 0xFF0000 | (g << 8);
			out.append(Component.literal(String.valueOf(text.charAt(i))).withStyle(net.minecraft.network.chat.Style.EMPTY.withColor(rgb).withBold(true)));
		}
		return out;
	}

	private static void pruneIfLarge(long now) {
		if (BUCKETS.size() <= MAX_BUCKETS) {
			return;
		}
		Iterator<Bucket> it = BUCKETS.values().iterator();
		while (it.hasNext()) {
			if (now - it.next().lastTick > WINDOW) {
				it.remove();
			}
		}
	}

	static void reset() {
		BUCKETS.clear();
	}
}
