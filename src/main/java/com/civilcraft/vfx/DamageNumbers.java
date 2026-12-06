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
		NORMAL(0xFFFFFF, 1.0f, false, ""),
		CRIT(0xFFAA00, 1.5f, true, "✦"),
		ABILITY(0x55FFFF, 1.1f, false, ""),
		TRUE(0xFFFFFF, 1.1f, true, ""),
		HEAL(0x55FF55, 1.0f, false, "+"),
		FIRE(0xFF8A2A, 1.1f, false, ""),
		POISON(0x7ACC3A, 1.0f, false, ""),
		FROST(0x9DE6FF, 1.1f, false, ""),
		VOID(0xB04CFF, 1.1f, false, ""),
		LIGHTNING(0xFFF04A, 1.2f, false, "");

		private final int colour;
		private final float scale;
		private final boolean bold;
		private final String glyph;

		Style(int colour, float scale, boolean bold, String glyph) {
			this.colour = colour;
			this.scale = scale;
			this.bold = bold;
			this.glyph = glyph;
		}
	}

	private static final int LIFE = 20;
	private static final int WINDOW = 12;
	private static final int STACK_LIMIT = 4;
	private static final int MAX_BUCKETS = 64;

	/** Numbers landing in the same cell within a short window: offset the first few, then merge into the last. */
	private record Cell(ServerLevel level, int x, int y, int z) {
	}

	private static final class Bucket {
		long lastTick;
		int count;
		long total;
		Scene scene;
		TextDisplayElement text;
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
		}
		pruneIfLarge(now);
		bucket.lastTick = now;

		if (bucket.count >= STACK_LIMIT && bucket.scene != null && !bucket.scene.isEnded() && bucket.style == style) {
			bucket.total += value;
			bucket.text.setText(label(bucket.total, style));
			bucket.scene.touch();
			return bucket.scene;
		}

		int slot = bucket.count++;
		bucket.total = value;
		var random = level.getRandom();
		double dx = (random.nextDouble() - 0.5) * 0.9;
		double dz = (random.nextDouble() - 0.5) * 0.9;
		double lift = Math.min(slot, STACK_LIMIT) * 0.32;
		float s = style.scale;

		Scene scene = Scene.at(level, pos.add(dx * 0.3, lift, dz * 0.3)).budget(SceneVfx.Kind.NUMBER, 1).lifetime(LIFE);
		TextDisplayElement text = Displays.fullBright(Displays.billboard(
			Displays.text(label(value, style), Xf.identity().scale(s * 0.3f)), Display.BillboardConstraints.CENTER));
		text.setBackground(0);
		text.setShadow(true);
		text.setViewRange(0.5f);
		scene.add(text);

		scene.at(1, () -> scene.tween(text, Xf.at(0, 0.12, 0).scale(s * 1.3f), 2));
		if (style == Style.CRIT) {
			scene.at(3, () -> scene.tween(text, Xf.at(0.08, 0.2, 0).scale(s * 1.2f), 1));
			scene.at(4, () -> scene.tween(text, Xf.at(-0.08, 0.26, 0).scale(s * 1.15f), 1));
		}
		scene.at(5, () -> scene.tween(text, Xf.at(dx * 0.4, 0.4, dz * 0.4).scale(s), 3));
		scene.at(8, () -> scene.tween(text, Xf.at(dx * 0.8, 0.85, dz * 0.8).scale(s), 8));
		scene.at(14, () -> {
			Displays.opacity(text, 150);
			scene.tween(text, Xf.at(dx, 1.2, dz).scale(s * 0.75f), 5);
		});
		scene.at(18, () -> scene.tween(text, Xf.at(dx, 1.3, dz).scale(0.01f), 2));

		bucket.scene = scene;
		bucket.text = text;
		bucket.style = style;
		return scene.start();
	}

	private static Component label(long amount, Style style) {
		String digits = format(amount);
		String body = style.glyph.equals("+") ? "+" + digits : digits;
		if (style == Style.CRIT) {
			return crit(style.glyph + " " + body + " " + style.glyph);
		}
		return Component.literal(body).withStyle(net.minecraft.network.chat.Style.EMPTY.withColor(style.colour).withBold(style.bold));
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
