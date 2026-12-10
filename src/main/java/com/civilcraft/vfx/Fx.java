package com.civilcraft.vfx;

import com.civilcraft.core.Ids;
import eu.pb4.polymer.virtualentity.api.elements.ItemDisplayElement;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.phys.Vec3;

/**
 * Sprite and mesh effects drawn with item displays whose models and textures ship in the resource pack (see tools/fx.py).
 * Colours are 0xRRGGBB tints, durations are ticks, and every effect is a {@link Scene} inside the cosmetic budget.
 * Displays have no opacity: the textures carry their own alpha, and a fade is a darker tint plus a shrink.
 * Effects that anchor to a level take a position; effects that follow something take the entity.
 */
public final class Fx {
	/** Flat sprites. Each is also an item model, so {@code stack(name, rgb)} works for any of these. */
	public static final List<String> SPRITES = List.of(
		"slash_thin", "slash_heavy", "slash_jagged", "slash_cross",
		"ring_clean", "ring_cracked", "ring_dotted", "ring_double", "halo", "echo_ring", "seismic_wave", "ring_segment",
		"care_lace", "net_knot",
		"circle_runes", "circle_ticks", "circle_dashes", "circle_sectors", "crack_decal", "frame_corners", "size_arrows",
		"hazard_chevron", "hex_cell", "rime_lattice", "scanline_grid",
		"bolt_a", "bolt_b", "bolt_fork", "bolt_seg_a", "bolt_seg_b",
		"orb_soft", "orb_core", "star4", "spark", "ember", "snowflake", "mote", "fleck", "spore", "wisp", "comet_head",
		"comet_tail", "sigil", "ray_burst", "prism_rays", "lamp_bloom", "weld_flash", "motes",
		"shard", "chain_link", "claw_marks", "bite_arc", "resin_drop", "chaff", "stitch_knot", "crest_curl",
		"flame", "smoke_puff", "plume", "beam_core", "aurora", "glitch_blocks", "rain_streak", "portal_swirl", "sonar_sweep",
		"iris_aperture", "lens_fan", "care_curl");

	/** Mesh items: a shape (cross, tube8, tube16, cone, dome) wearing one sprite. */
	public static final List<String> MESHES = List.of(
		"cross_beam_core", "cross_flame", "cross_aurora", "cross_bolt_a", "cross_bolt_b", "cross_orb_soft", "cross_wisp",
		"cross_comet_tail", "cross_shard", "cross_glitch_blocks", "cross_motes",
		"tube8_beam_core", "tube8_aurora", "tube8_scanline_grid", "tube8_bolt_a", "tube8_flame", "tube8_glitch_blocks",
		"tube16_beam_core", "tube16_aurora", "tube16_flame",
		"cone_flame", "cone_beam_core", "cone_aurora", "cone_scanline_grid",
		"dome_hex_cell", "dome_scanline_grid", "dome_aurora", "dome_glitch_blocks");

	/**
	 * Names retired when the sprites were redrawn as pixel art, and what stands in for them now. Effects written against an old
	 * name still draw something that fits. The people, eyes, hearts, notes, bows and footprints are gone for good.
	 */
	public static final Map<String, String> RETIRED = Map.ofEntries(
		Map.entry("figure", "plume"), Map.entry("cross_figure", "cross_motes"), Map.entry("eye", "sigil"),
		Map.entry("care_heart", "mote"), Map.entry("care_note", "wisp"), Map.entry("care_bow", "stitch_knot"),
		Map.entry("footprint", "crack_decal"), Map.entry("wing", "fleck"), Map.entry("feather", "fleck"),
		Map.entry("growth_sprig", "spore"), Map.entry("sheaf", "chaff"), Map.entry("step_stair", "shard"),
		Map.entry("circle_registration", "circle_runes"), Map.entry("circle_ruler", "circle_ticks"));

	private static final double GROUND = 0.06;
	private static final int MAX_BURST = 32;

	private Fx() {
	}

	/** An item that shows the named sprite or mesh model tinted by {@code rgb}; the pack maps colour 0 of custom model data to the tint. */
	public static ItemStack stack(String name, int rgb) {
		ItemStack stack = new ItemStack(Items.PAPER);
		stack.set(DataComponents.ITEM_MODEL, Ids.of("fx/" + RETIRED.getOrDefault(name, name)));
		stack.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(List.of(), List.of(), List.of(), List.of(rgb & 0xFFFFFF)));
		return stack;
	}

	// ------------------------------------------------------------------ ground effects

	/** Flat ring on the ground that expands to {@code radius} and fades. */
	public static Scene ring(ServerLevel level, Vec3 pos, double radius, int rgb, int ticks) {
		return ring(level, pos, radius, rgb, ticks, "ring_clean");
	}

	/** As above with another ring sprite: ring_clean, ring_cracked, ring_dotted or ring_double. */
	public static Scene ring(ServerLevel level, Vec3 pos, double radius, int rgb, int ticks, String sprite) {
		int t = Math.max(4, ticks);
		float d = (float) (radius * 2);
		Scene sc = Scene.at(level, pos).budget(SceneVfx.Kind.COSMETIC, 1);
		ItemDisplayElement e = put(sc, sprite, rgb, flat(d * 0.05f));
		int first = Math.max(2, (int) (t * 0.35));
		sc.at(1, () -> sc.tween(e, flat(d * 0.8f), first));
		sc.at(1 + first, () -> sc.tween(e, flat(d), t - first));
		fade(sc, e, sprite, rgb, t / 2, t, flat(d * 1.1f));
		return sc.lifetime(t + 1).start();
	}

	/** A ground circle: an outer ring of runes and an inner ring of dashes that snap open, turn against each other and fold away. */
	public static Scene circle(ServerLevel level, Vec3 pos, double radius, int rgb, int ticks) {
		String[] layers = {"circle_runes", "circle_dashes"};
		float[] scale = {1f, 0.62f};
		float[] rate = {4f, -6f};
		int[] shade = {rgb, FxMath.lighten(rgb, 0.35)};
		int t = Math.max(12, ticks);
		float d = (float) (radius * 2);
		Scene sc = Scene.at(level, pos).budget(SceneVfx.Kind.COSMETIC, layers.length);
		ItemDisplayElement[] els = new ItemDisplayElement[layers.length];
		for (int i = 0; i < layers.length; i++) {
			els[i] = put(sc, layers[i], shade[i], spun(0, 0, d * scale[i] * 0.3f, GROUND + i * 0.015));
		}
		int open = 3;
		for (int i = 0; i < layers.length; i++) {
			int k = i;
			sc.at(1, () -> sc.tween(els[k], spun(rate[k] * open, 0, d * scale[k], GROUND + k * 0.015), open));
		}
		sc.every(4, () -> {
			if (sc.age() > open && sc.age() < t - 6) {
				for (int i = 0; i < layers.length; i++) {
					sc.tween(els[i], spun(rate[i] * (sc.age() + 4), 0, d * scale[i], GROUND + i * 0.015), 4);
				}
			}
		});
		for (int i = 0; i < layers.length; i++) {
			int k = i;
			fade(sc, els[i], layers[i], shade[i], t - 6, t, spun(rate[k] * t, 0, d * scale[k] * 0.2f, GROUND + k * 0.015));
		}
		return sc.lifetime(t + 1).start();
	}

	/** A web of cracks that appears with a snap and darkens away. */
	public static Scene crack(ServerLevel level, Vec3 pos, double radius, int rgb, int ticks) {
		int t = Math.max(6, ticks);
		float d = (float) (radius * 2);
		Scene sc = Scene.at(level, pos).budget(SceneVfx.Kind.COSMETIC, 1);
		ItemDisplayElement e = put(sc, "crack_decal", rgb, spun(0, 0, d * 0.5f, GROUND - 0.02));
		sc.at(1, () -> sc.tween(e, spun(0, 0, d, GROUND - 0.02), 2));
		fade(sc, e, "crack_decal", rgb, t / 2, t, spun(0, 0, d, GROUND - 0.02));
		return sc.lifetime(t + 1).start();
	}

	// ------------------------------------------------------------------ blades and bolts

	/**
	 * A crescent slash in front of {@code yaw} (degrees, as {@code entity.getYRot()}), rolled by {@code roll} degrees about the
	 * facing axis. {@code size} is the sprite width in blocks. It snaps across in two ticks with a thin hot core, holds, then thins out.
	 */
	public static Scene slash(ServerLevel level, Vec3 pos, float yaw, float roll, double size, int rgb, int ticks) {
		return slash(level, pos, yaw, roll, size, rgb, ticks, "slash_heavy");
	}

	/** As above with another crescent: slash_thin, slash_heavy, slash_jagged or slash_cross. */
	public static Scene slash(ServerLevel level, Vec3 pos, float yaw, float roll, double size, int rgb, int ticks, String sprite) {
		int t = Math.max(5, ticks);
		float s = (float) size;
		double fx = -Math.sin(Math.toRadians(yaw)) * size * 0.55;
		double fz = Math.cos(Math.toRadians(yaw)) * size * 0.55;
		boolean thin = "slash_thin".equals(sprite);
		Scene sc = Scene.at(level, pos).budget(SceneVfx.Kind.COSMETIC, thin ? 1 : 2);
		int hot = FxMath.lighten(rgb, 0.75);
		int tint = thin ? hot : rgb;
		ItemDisplayElement body = put(sc, sprite, tint, facing(fx, fz, yaw, roll - 50, s * 0.6f, s * 0.6f));
		ItemDisplayElement core = thin ? null : put(sc, "slash_thin", hot, facing(fx, fz, yaw, roll - 50, s * 0.6f, s * 0.6f));
		sc.at(1, () -> {
			sc.tween(body, facing(fx, fz, yaw, roll, s, s), 2);
			if (core != null) {
				sc.tween(core, facing(fx, fz, yaw, roll, s * 0.96f, s * 0.96f), 2);
			}
		});
		int start = Math.max(3, t / 2);
		fade(sc, body, sprite, tint, start, t, facing(fx, fz, yaw, roll + 10, s * 1.08f, s * 0.04f));
		if (core != null) {
			fade(sc, core, "slash_thin", hot, start - 1, t - 1, facing(fx, fz, yaw, roll + 10, s * 1.04f, s * 0.02f));
		}
		return sc.lifetime(t + 1).start();
	}

	/** Jagged lightning between two points; the pieces flicker between two bolt sprites and thin out at the end. */
	public static Scene bolt(ServerLevel level, Vec3 from, Vec3 to, int rgb, int ticks) {
		int t = Math.max(4, ticks);
		List<Vec3> pts = FxMath.bolt(from, to, FxMath.boltPieces(from.distanceTo(to)), 0.45, level.getRandom().nextLong());
		Scene sc = Scene.at(level, from).budget(SceneVfx.Kind.COSMETIC, pts.size() - 1);
		List<ItemDisplayElement> els = new ArrayList<>();
		List<Xf> full = new ArrayList<>();
		List<Xf> gone = new ArrayList<>();
		int hot = FxMath.lighten(rgb, 0.55);
		for (int i = 0; i < pts.size() - 1; i++) {
			Vec3 a = pts.get(i).subtract(from);
			Vec3 b = pts.get(i + 1).subtract(from);
			Vec3 d = b.subtract(a);
			float len = (float) d.length();
			Vec3 mid = a.add(d.scale(0.5));
			float w = Math.max(0.9f, len * 0.9f);
			full.add(Xf.at(mid).rotate(FxMath.alongY(d.x, d.y, d.z)).scale(w, len * 1.08f, w));
			gone.add(Xf.at(mid).rotate(FxMath.alongY(d.x, d.y, d.z)).scale(0.01f, len, 0.01f));
			els.add(put(sc, (i % 2 == 0) ? "cross_bolt_a" : "cross_bolt_b", hot, full.get(i)));
		}
		sc.every(2, () -> {
			boolean flip = (sc.age() / 2) % 2 == 0;
			for (int i = 0; i < els.size(); i++) {
				els.get(i).setItem(stack(((i % 2 == 0) == flip) ? "cross_bolt_a" : "cross_bolt_b", sc.age() >= t - 3 ? rgb : hot));
			}
		});
		sc.at(t - 1, () -> {
			for (int i = 0; i < els.size(); i++) {
				sc.tween(els.get(i), gone.get(i), 1);
			}
		});
		return sc.lifetime(t).start();
	}

	/** A tube of light between two points that holds for {@code ticks}, with a hot core and a wide faint sheath. */
	public static Scene beam(ServerLevel level, Vec3 from, Vec3 to, int rgb, int ticks) {
		int t = Math.max(6, ticks);
		Vec3 d = to.subtract(from);
		float len = (float) d.length();
		Vec3 mid = d.scale(0.5);
		var q = FxMath.alongY(d.x, d.y, d.z);
		Scene sc = Scene.at(level, from).budget(SceneVfx.Kind.COSMETIC, 2);
		ItemDisplayElement sheath = put(sc, "tube8_aurora", FxMath.dim(rgb, 0.8), Xf.at(mid).rotate(q).scale(0.02f, len, 0.02f));
		ItemDisplayElement core = put(sc, "tube8_beam_core", FxMath.lighten(rgb, 0.5), Xf.at(mid).rotate(q).scale(0.02f, len, 0.02f));
		sc.at(1, () -> {
			sc.tween(sheath, Xf.at(mid).rotate(q).scale(1.1f, len, 1.1f), 2);
			sc.tween(core, Xf.at(mid).rotate(q).scale(0.5f, len, 0.5f), 2);
		});
		sc.every(3, () -> {
			float breathe = (float) FxMath.pulse(sc.age(), 9, 0.9, 1.15);
			sc.tween(sheath, Xf.at(mid).rotate(q).scale(1.1f * breathe, len, 1.1f * breathe), 3);
			sc.tween(core, Xf.at(mid).rotate(q).scale(0.5f / breathe, len, 0.5f / breathe), 3);
		});
		sc.at(t - 3, () -> {
			sc.tween(sheath, Xf.at(mid).rotate(q).scale(0.02f, len, 0.02f), 3);
			sc.tween(core, Xf.at(mid).rotate(q).scale(0.02f, len, 0.02f), 3);
		});
		return sc.lifetime(t).start();
	}

	// ------------------------------------------------------------------ columns, orbs, domes

	/** A vertical column of light, {@code radius} wide each side, that shoots up, spins and narrows away. */
	public static Scene pillar(ServerLevel level, Vec3 pos, double height, double radius, int rgb, int ticks) {
		int t = Math.max(8, ticks);
		float h = (float) height;
		float w = (float) (radius * 2);
		Scene sc = Scene.at(level, pos).budget(SceneVfx.Kind.COSMETIC, 2);
		int hot = FxMath.lighten(rgb, 0.6);
		ItemDisplayElement outer = put(sc, "cross_aurora", rgb, column(0, w, 0.01f));
		ItemDisplayElement inner = put(sc, "cross_beam_core", hot, column(0, w * 0.7f, 0.01f));
		sc.at(1, () -> {
			sc.tween(outer, column(0, w, h), 3);
			sc.tween(inner, column(0, w * 0.7f, h), 3);
		});
		sc.every(2, () -> {
			if (sc.age() < t - 8) {
				sc.tween(outer, column(sc.age() * 14, w, h), 2);
				sc.tween(inner, column(-sc.age() * 22, w * 0.7f, h), 2);
			}
		});
		fade(sc, outer, "cross_aurora", rgb, t - 8, t, column(0, 0.02f, h));
		fade(sc, inner, "cross_beam_core", hot, t - 8, t, column(0, 0.02f, h));
		return sc.lifetime(t + 1).start();
	}

	/** A glowing orb, a hard core inside a halo, that pulses for {@code ticks} and then collapses. */
	public static Scene orb(ServerLevel level, Vec3 pos, double radius, int rgb, int ticks) {
		int t = Math.max(8, ticks);
		float r = (float) radius;
		Scene sc = Scene.at(level, pos).budget(SceneVfx.Kind.COSMETIC, 2);
		int hot = FxMath.lighten(rgb, 0.7);
		ItemDisplayElement halo = billboard(sc, "orb_soft", rgb, Xf.at(0, 0, 0).scale(0.01f));
		ItemDisplayElement core = billboard(sc, "orb_core", hot, Xf.at(0, 0, 0).scale(0.01f));
		sc.at(1, () -> {
			sc.tween(halo, Xf.at(0, 0, 0).scale(r * 2.6f), 2);
			sc.tween(core, Xf.at(0, 0, 0).scale(r), 2);
		});
		sc.every(4, () -> {
			float k = (float) FxMath.pulse(sc.age(), 16, 0.9, 1.1);
			sc.tween(halo, Xf.at(0, 0, 0).scale(r * 2.6f * k), 4);
		});
		sc.at(t - 3, () -> {
			sc.tween(halo, Xf.at(0, 0, 0).scale(r * 0.4f), 3);
			sc.tween(core, Xf.at(0, 0, 0).scale(r * 0.2f), 3);
		});
		return sc.lifetime(t).start();
	}

	/** A hemispherical shield of hex cells on a base ring over {@code pos} that snaps open, shivers and fades. */
	public static Scene dome(ServerLevel level, Vec3 pos, double radius, int rgb, int ticks) {
		int t = Math.max(10, ticks);
		float d = (float) (radius * 2);
		Scene sc = Scene.at(level, pos).budget(SceneVfx.Kind.COSMETIC, 2);
		ItemDisplayElement hex = put(sc, "dome_hex_cell", rgb, hemi(0.01f, 0));
		ItemDisplayElement base = put(sc, "ring_double", FxMath.lighten(rgb, 0.4), flat(0.01f));
		sc.at(1, () -> {
			sc.tween(hex, hemi(d, 0), 3);
			sc.tween(base, flat(d), 3);
		});
		sc.every(4, () -> {
			float k = (float) FxMath.pulse(sc.age(), 16, 1.0, 1.03);
			sc.tween(hex, hemi(d * k, 0), 4);
		});
		fade(sc, hex, "dome_hex_cell", rgb, t - 6, t, hemi(d * 1.08f, 0));
		fade(sc, base, "ring_double", FxMath.lighten(rgb, 0.4), t - 6, t, flat(d * 1.08f));
		return sc.lifetime(t + 1).start();
	}

	// ------------------------------------------------------------------ bursts and falling things

	/**
	 * Sprites ({@code spark}) thrown outward from a point, slowing as they go and shrinking away. They are particle sized and only
	 * ever turn in quarter turns, so their pixels stay square like vanilla particles.
	 */
	public static Scene burst(ServerLevel level, Vec3 pos, double radius, int rgb, int count, int ticks) {
		return burst(level, pos, radius, rgb, count, ticks, "spark");
	}

	/** As above with any flat sprite, e.g. shard, ember, fleck, mote or snowflake. */
	public static Scene burst(ServerLevel level, Vec3 pos, double radius, int rgb, int count, int ticks, String sprite) {
		int n = Math.max(1, Math.min(MAX_BURST, count));
		int t = Math.max(4, ticks);
		Scene sc = Scene.at(level, pos).budget(SceneVfx.Kind.COSMETIC, n);
		List<ItemDisplayElement> els = new ArrayList<>(n);
		List<Vec3> dirs = new ArrayList<>(n);
		float size = (float) Math.max(0.25, Math.min(0.6, radius * 0.2));
		for (int i = 0; i < n; i++) {
			dirs.add(FxMath.fan(i, n, false));
			els.add(billboard(sc, sprite, rgb, Xf.at(0, 0, 0).scale(size * 0.3f)));
		}
		int first = Math.max(1, (int) (t * 0.4));
		sc.at(1, () -> {
			for (int i = 0; i < n; i++) {
				Vec3 d = dirs.get(i).scale(radius * 0.75);
				sc.tween(els.get(i), Xf.at(d).rotZ((i % 4) * 90).scale(size), first);
			}
		});
		sc.at(1 + first, () -> {
			for (int i = 0; i < n; i++) {
				Vec3 d = dirs.get(i).scale(radius).add(0, -radius * 0.15, 0);
				sc.tween(els.get(i), Xf.at(d).rotZ((i % 4) * 90).scale(size * 0.05f), t - first);
			}
		});
		return sc.lifetime(t + 1).start();
	}

	/** Shards that rise from a ring on the ground, turning, and shrink at the top. */
	public static Scene shards(ServerLevel level, Vec3 pos, double radius, int rgb, int count, int ticks) {
		int n = Math.max(1, Math.min(MAX_BURST, count));
		int t = Math.max(8, ticks);
		Scene sc = Scene.at(level, pos).budget(SceneVfx.Kind.COSMETIC, n);
		int rise = Math.max(4, t * 2 / 3);
		for (int i = 0; i < n; i++) {
			double a = Math.toRadians(FxMath.spread(i, n, 0));
			double x = Math.cos(a) * radius;
			double z = Math.sin(a) * radius;
			float size = 0.5f + 0.35f * (i % 3);
			double top = 1.6 + 0.9 * (i % 4);
			ItemDisplayElement e = put(sc, "cross_shard", FxMath.lighten(rgb, (i % 2) * 0.3), Xf.at(x, 0, z).scale(0.01f));
			int begin = FxMath.stagger(i, n, t - rise);
			sc.at(begin, () -> sc.tween(e, Xf.at(x, size * 0.5, z).rotY(40).scale(size * 0.7f, size * 1.3f, size * 0.7f), 2));
			sc.at(begin + 2, () -> sc.tween(e, Xf.at(x * 0.8, top, z * 0.8).rotY(260).scale(size * 0.2f, size * 0.4f, size * 0.2f), rise));
		}
		return sc.lifetime(t + 1).start();
	}

	/** A comet that drops from {@code height} blocks up onto {@code target} over {@code ticks} and lands with an impact. */
	public static Scene comet(ServerLevel level, Vec3 target, double height, int rgb, int ticks) {
		int t = Math.max(6, ticks);
		Vec3 slant = new Vec3(height * 0.35, height, height * 0.2);
		Vec3 up = slant.normalize();
		var q = FxMath.alongY(up.x, up.y, up.z);
		Scene sc = Scene.at(level, target).budget(SceneVfx.Kind.COSMETIC, 2);
		int hot = FxMath.lighten(rgb, 0.7);
		ItemDisplayElement head = billboard(sc, "comet_head", hot, Xf.at(slant).scale(2.4f));
		ItemDisplayElement tail = put(sc, "cross_comet_tail", rgb, Xf.at(slant.add(up.scale(3.4))).rotate(q).scale(1.6f, 7f, 1.6f));
		sc.at(1, () -> {
			sc.tween(head, Xf.at(0, 0.4, 0).scale(1.8f), t);
			sc.tween(tail, Xf.at(up.scale(3.4)).rotate(q).scale(1.2f, 7f, 1.2f), t);
		});
		sc.at(t, () -> {
			head.setItem(stack("comet_head", FxMath.dim(hot, 0.3)));
			sc.tween(head, Xf.at(0, 0.4, 0).scale(0.01f), 1);
			sc.tween(tail, Xf.at(up.scale(3.4)).rotate(q).scale(0.01f, 7f, 0.01f), 1);
			impact(level, target, 1.5, rgb);
		});
		return sc.lifetime(t + 2).start();
	}

	/**
	 * Everything an ability hit needs in one call: a three tick flash, a puff of dust, a cracked shock ring, ground cracks and a
	 * spray of sparks. {@code power} runs from 0.3 (a tap) to 3 (a slam) and scales size and count.
	 */
	public static Scene impact(ServerLevel level, Vec3 pos, double power, int rgb) {
		double p = Math.max(0.3, Math.min(3, power));
		double r = 1.2 + 2.2 * p;
		Scene sc = Scene.at(level, pos).budget(SceneVfx.Kind.COSMETIC, 2);
		ItemDisplayElement flash = billboard(sc, "ray_burst", FxMath.lighten(rgb, 0.7), Xf.at(0, 0.6, 0).scale(0.01f));
		ItemDisplayElement puff = billboard(sc, "smoke_puff", FxMath.dim(rgb, 0.5), Xf.at(0, 0.4, 0).scale(0.01f));
		float big = (float) (r * 0.9);
		sc.at(1, () -> {
			sc.tween(flash, Xf.at(0, 0.6, 0).scale(big), 1);
			sc.tween(puff, Xf.at(0, 0.9, 0).scale(big * 0.7f), 8);
		});
		sc.at(3, () -> sc.tween(flash, Xf.at(0, 0.6, 0).scale(0.01f), 2));
		sc.at(8, () -> sc.tween(puff, Xf.at(0, 1.3, 0).scale(0.01f), 4));
		sc.lifetime(13).start();
		ring(level, pos, r, rgb, 10 + (int) (4 * p), "ring_cracked");
		crack(level, pos, r * 0.8, FxMath.dim(rgb, 0.6), 20 + (int) (8 * p));
		burst(level, pos.add(0, 0.3, 0), r, rgb, (int) (4 + 4 * p), 8 + (int) (2 * p));
		return sc;
	}

	// ------------------------------------------------------------------ following effects

	/** Soft puffs dropped behind a moving entity every two ticks for {@code ticks}; each lives six ticks. */
	public static Scene trail(Entity entity, int rgb, int ticks) {
		return trail(entity, rgb, ticks, "orb_soft");
	}

	/** As above with another flat sprite: ember, spark, wisp, mote, smoke_puff and so on. */
	public static Scene trail(Entity entity, int rgb, int ticks, String sprite) {
		ServerLevel level = (ServerLevel) entity.level();
		float size = Math.max(0.35f, entity.getBbWidth() * 0.8f);
		Scene driver = Scene.at(level, entity.position()).budget(SceneVfx.Kind.COSMETIC, 0);
		driver.every(2, () -> {
			Vec3 at = entity.position().add(0, entity.getBbHeight() * 0.45, 0);
			Scene puff = Scene.at(level, at).budget(SceneVfx.Kind.COSMETIC, 1);
			ItemDisplayElement e = billboard(puff, sprite, rgb, Xf.at(0, 0, 0).scale(size));
			puff.at(1, () -> puff.tween(e, Xf.at(0, 0.15, 0).scale(0.02f), 6));
			puff.at(3, () -> e.setItem(stack(sprite, FxMath.dim(rgb, 0.55))));
			puff.lifetime(7).start();
		});
		return driver.lifetime(Math.max(2, ticks)).start();
	}

	/**
	 * A column of motes where the entity stood, at its height and facing (lying down when gliding or swimming), that rises a little
	 * and thins away. It marks where something was without drawing it.
	 */
	public static Scene afterimage(Entity entity, int rgb, int ticks) {
		int t = Math.max(4, ticks);
		ServerLevel level = (ServerLevel) entity.level();
		boolean lying = entity.isSwimming() || (entity instanceof net.minecraft.world.entity.LivingEntity living && living.isFallFlying());
		float h = entity.getBbHeight() * 1.05f;
		float w = entity.getBbWidth() * 1.8f;
		float yaw = entity.getYRot();
		Scene sc = Scene.at(level, entity.position()).budget(SceneVfx.Kind.COSMETIC, 1);
		Xf start = ghost(yaw, w, h, lying, 0);
		ItemDisplayElement e = put(sc, "cross_motes", rgb, start);
		sc.at(1, () -> sc.tween(e, ghost(yaw, w * 1.1f, h, lying, 0.2), t));
		fade(sc, e, "cross_motes", rgb, t / 3, t, ghost(yaw, w * 0.4f, h * 0.8f, lying, 0.4));
		return sc.lifetime(t + 1).start();
	}

	/**
	 * Sprites orbiting an entity, for armour sets. Pass {@code ticks} of 0 or less for an aura that lasts until {@code stop()} or
	 * the entity goes away.
	 */
	public static Scene aura(Entity entity, int rgb, int ticks, String sprite) {
		int n = 4;
		float radius = entity.getBbWidth() * 0.9f + 0.35f;
		float mid = entity.getBbHeight() * 0.55f;
		float size = 0.35f;
		Scene sc = Scene.on(entity).budget(SceneVfx.Kind.COSMETIC, n);
		ItemDisplayElement[] els = new ItemDisplayElement[n];
		for (int i = 0; i < n; i++) {
			els[i] = billboard(sc, sprite, i % 2 == 0 ? rgb : FxMath.lighten(rgb, 0.45), orbit(i, n, 0, radius, mid, size));
		}
		sc.every(2, () -> {
			for (int i = 0; i < n; i++) {
				sc.tween(els[i], orbit(i, n, sc.age() * 12.0, radius, mid, size), 2);
			}
		});
		if (ticks > 0) {
			sc.lifetime(ticks);
		}
		return sc.start();
	}

	/** An aura with the default sprite, {@code spark}. */
	public static Scene aura(Entity entity, int rgb, int ticks) {
		return aura(entity, rgb, ticks, "spark");
	}

	/** Every sprite and mesh in two rows facing north, for checking textures in game. */
	public static Scene gallery(ServerLevel level, Vec3 pos) {
		int perRow = 11;
		Scene sc = Scene.at(level, pos).budget(SceneVfx.Kind.COSMETIC, SPRITES.size() + MESHES.size());
		for (int i = 0; i < SPRITES.size(); i++) {
			double x = (i % perRow - perRow / 2.0) * 1.7;
			double y = 5.0 - (i / perRow) * 1.7;
			ItemDisplayElement e = put(sc, SPRITES.get(i), 0xFFFFFF, Xf.at(x, y, 0).scale(1.5f));
			Displays.billboard(e, Display.BillboardConstraints.VERTICAL);
		}
		for (int i = 0; i < MESHES.size(); i++) {
			double x = (i % perRow - perRow / 2.0) * 1.7;
			put(sc, MESHES.get(i), 0xFFFFFF, Xf.at(x, 1.2, 3 + (i / perRow) * 1.8).scale(1.4f));
		}
		return sc.lifetime(600).start();
	}

	// ------------------------------------------------------------------ poses and plumbing

	private static ItemDisplayElement put(Scene sc, String name, int rgb, Xf xf) {
		return sc.add(Displays.fullBright(Displays.item(stack(name, rgb), xf)));
	}

	private static ItemDisplayElement billboard(Scene sc, String name, int rgb, Xf xf) {
		ItemDisplayElement e = put(sc, name, rgb, xf);
		Displays.billboard(e, Display.BillboardConstraints.CENTER);
		return e;
	}

	/** Lying on the ground, one block of sprite per unit of {@code size}. */
	private static Xf flat(float size) {
		return spun(0, 0, size, GROUND);
	}

	private static Xf spun(float spinDegrees, float tilt, float size, double y) {
		return Xf.at(0, y, 0).rotY(spinDegrees).rotX(90 + tilt).scale(size);
	}

	/** A cross-quad column standing on the origin: model height scales to {@code h}, centred half way up. */
	private static Xf column(float spinDegrees, float width, float h) {
		return Xf.at(0, h / 2, 0).rotY(spinDegrees).scale(width, h, width);
	}

	/** The dome model is a tall ogive 16 high; half the scale in y makes a hemisphere whose base sits on the ground. */
	private static Xf hemi(float diameter, float spinDegrees) {
		return Xf.at(0, diameter / 4, 0).rotY(spinDegrees).scale(diameter, diameter / 2, diameter);
	}

	private static Xf facing(double x, double z, float yaw, float roll, float w, float h) {
		return Xf.at(x, 0, z).rotY(-yaw).rotZ(roll).scale(w, h, 1);
	}

	private static Xf orbit(int i, int n, double turn, float radius, float mid, float size) {
		double a = Math.toRadians(FxMath.spread(i, n, turn));
		double bob = Math.sin(a * 2 + i) * 0.25;
		return Xf.at(Math.cos(a) * radius, mid + bob, Math.sin(a) * radius).scale(size);
	}

	private static Xf ghost(float yaw, float width, float height, boolean lying, double drift) {
		Xf xf = Xf.at(0, lying ? height * 0.3 : height * 0.5, 0).move(0, drift, 0).rotY(-yaw);
		if (lying) {
			xf.rotX(90);
		}
		return xf.scale(width, height, width);
	}

	/**
	 * Fade by darkening the tint in three steps and shrinking to {@code gone} for the last two thirds: blending is plain alpha, so
	 * a darker tint reads as dimming and the shrink finishes the job.
	 */
	private static void fade(Scene sc, ItemDisplayElement e, String name, int rgb, int start, int end, Xf gone) {
		int from = Math.max(1, start);
		int span = Math.max(3, end - from);
		double[] k = {0.75, 0.5, 0.3};
		for (int i = 0; i < 3; i++) {
			double shade = k[i];
			sc.at(from + span * i / 3, () -> e.setItem(stack(name, FxMath.dim(rgb, shade))));
		}
		int shrink = from + span / 3;
		sc.at(shrink, () -> sc.tween(e, gone, Math.max(1, end - shrink)));
	}
}
