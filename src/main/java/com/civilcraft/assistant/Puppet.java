package com.civilcraft.assistant;

import com.civilcraft.assistant.StageSheet.Parts;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Puts her together. She is a paper doll: each part is a glyph of a font, drawn in the same place one over the other, tinted with
 * the player's colours where the part is hair or iris, and nudged a pixel or two to make her nod or hop. The parts that are soft
 * have several pictures each, and the pose says which. Pure: it turns a
 * look and a pose into glyphs and knows nothing of the game, so it can be tested.
 */
final class Puppet {
	/** A face she can make: her eyes, her mouth, her brows and whether she blushes. */
	record Face(String eyes, String mouth, String brows, boolean blush) {
	}

	/** Which frame each of her soft parts is in: her bust, her hair behind and in front, her skirt, and how her legs stand. */
	record Frames(String bust, String back, String front, String skirt, String legs) {
		/** The name of the frame every part is drawn in when it is not moving. */
		static final String AT_REST = "rest";
		static final Frames REST = new Frames(AT_REST, AT_REST, AT_REST, AT_REST, AT_REST);
	}

	/**
	 * Everything about how she holds herself at one moment. The four numbers move all of her, her upper body and her head.
	 * {@code gaze} is "l" or "r" when she looks aside and empty when she looks straight out.
	 */
	record Pose(Face face, String arms, String sign, int all, int upper, int headX, int headY, Frames frames, String gaze) {
		/** Standing still, looking straight out. */
		Pose(Face face, String arms, String sign, int all, int upper, int headX, int headY) {
			this(face, arms, sign, all, upper, headX, headY, Frames.REST, "");
		}
	}

	/** One part ready to draw: which picture, how far right and down of her place, and the colour to tint it. */
	record Glyph(int tile, int dx, int dy, int rgb) {
	}

	/** A stretch of glyphs that share a colour. */
	record Run(String glyphs, int rgb) {
	}

	static final int WHITE = 0xFFFFFF;
	/** The glyphs of the font: steps right, steps left, and the first picture at the first lift. */
	static final int RIGHT = 0xE000;
	static final int LEFT = 0xE010;
	static final int FIRST = 0xE100;
	static final int PER_LIFT = 0x100;
	private static final int STEP_SIZES = 10;

	/** The face she wears when nothing else is asked of her: heavy-lidded, flushed, a fang showing in a smirk. */
	static final String REST = "smug";
	private static final Map<String, Face> FACES = Map.ofEntries(
		Map.entry("smile", new Face("open", "smile", "neutral", false)),
		Map.entry("happy", new Face("happy", "open", "neutral", true)),
		Map.entry("laugh", new Face("happy", "grin", "raised", true)),
		Map.entry("soft", new Face("half", "smile", "neutral", true)),
		Map.entry("smug", new Face("half", "smug", "neutral", true)),
		Map.entry("worried", new Face("open", "wavy", "worried", false)),
		Map.entry("sad", new Face("half", "pout", "worried", false)),
		Map.entry("surprised", new Face("wide", "o", "raised", false)),
		Map.entry("shy", new Face("half", "wavy", "worried", true)),
		Map.entry("wink", new Face("wink", "open", "raised", true)),
		Map.entry("think", new Face("open", "flat", "raised", false)),
		Map.entry("serious", new Face("open", "flat", "stern", false)),
		Map.entry("sleepy", new Face("closed", "smile", "neutral", false)),
		Map.entry("glitch", new Face("wide", "flat", "stern", false)));

	private Puppet() {
	}

	/** The face of this name, or her resting face for a name she does not know. */
	static Face face(String name) {
		Face face = name == null ? null : FACES.get(name);
		return face != null ? face : FACES.get(REST);
	}

	static boolean knows(String face) {
		return FACES.containsKey(face);
	}

	/** Her parts for this look and pose, from the back to the front. A part nobody has drawn is left out. */
	static List<Glyph> glyphs(Parts parts, Look look, Pose pose, int shade) {
		return glyphs(parts, look, pose, shade, shade);
	}

	/** The same, with the parts of her lower half in a shade of their own: soot settles there. */
	static List<Glyph> glyphs(Parts parts, Look look, Pose pose, int shade, int lower) {
		return glyphs(parts, look, pose, shade, lower, WHITE);
	}

	/** Parts that are cloth: water soaks them darker and fire chars them, while her skin keeps its colour. */
	private static final java.util.Set<String> CLOTH = java.util.Set.of("top", "bust", "bottom", "flare", "collar", "rear", "under", "legs");

	/** The same, with what she wears in a tint of its own on top: soaked or scorched. */
	static List<Glyph> glyphs(Parts parts, Look look, Pose pose, int shade, int lower, int cloth) {
		List<Glyph> out = new ArrayList<>();
		Face face = pose.face();
		Frames frames = pose.frames();
		// Only a skirt lifts. Shorts stay as they are even when a fall gives a lift frame.
		boolean lifted = skirt(look.bottom) && Follow.lifted(frames.skirt());
		boolean tights = "tights".equals(look.legs) || "leggings".equals(look.legs);
		for (String part : parts.order) {
			String form = switch (part) {
				case "legs" -> framed(parts, part, first(parts, part, look.legs), frames.legs());
				case "bottom" -> {
					String base = first(parts, part, look.bottom);
					String frame = !frames.legs().isEmpty() && parts.has(part, base + "@" + frames.legs()) ? frames.legs() : frames.skirt();
					yield framed(parts, part, base, frame);
				}
				case "top", "arm" -> first(parts, part, look.top + "/" + pose.arms(), look.top + "/side");
				case "bust" -> framed(parts, part, first(parts, part, look.top), frames.bust());
				// Seen from behind, the seat of what she wears below is as soft as her bust and moves with it. With her skirt in the
				// air it is the seat of what she has on under it, once that shows, and until then it is left out.
				case "rear" -> !lifted ? framed(parts, part, first(parts, part, look.bottom), frames.bust())
					: Follow.bared(frames.skirt()) && parts.has(part, tights ? "under_tights" : "under")
						? framed(parts, part, tights ? "under_tights" : "under", frames.bust()) : "";
				// What she wears under a lifted skirt, at her waist and hips.
				case "under" -> !lifted ? "" : tights ? "tights" : "briefs";
				// From the front the cloth of a skirt that stands up from her waist is in front of her top and her arms.
				case "flare" -> lifted ? look.bottom + "@" + frames.skirt() : "";
				case "collar" -> first(parts, part, look.top);
				case "hair_back" -> framed(parts, part, "default", frames.back());
				case "hair_front" -> framed(parts, part, "default", frames.front());
				case "hand" -> first(parts, part, pose.arms(), "side");
				case "head" -> face.blush() ? "blush" : "plain";
				case "eyes", "iris", "glint" -> glancing(parts, part, face.eyes(), pose.gaze());
				case "mouth" -> face.mouth();
				case "brows" -> face.brows();
				case "emote" -> pose.sign();
				default -> "default";
			};
			int tile = parts.tile(part, form);
			if (tile < 0) {
				continue;
			}
			String group = parts.group.getOrDefault(part, "head");
			int dy = pose.all() + (group.equals("lower") ? 0 : pose.upper()) + (group.equals("head") ? pose.headY() : 0);
			int dx = group.equals("head") ? pose.headX() : 0;
			String tint = parts.tint.get(part);
			int rgb = tint == null ? WHITE : tint.equals("eyes") ? look.eyes : look.hair;
			int lit = times(rgb, group.equals("lower") ? lower : shade);
			boolean worn = CLOTH.contains(part) && !(part.equals("legs") && "bare".equals(look.legs));
			out.add(new Glyph(tile, dx, parts.lift(dy), worn && cloth != WHITE ? times(lit, cloth) : lit));
		}
		return out;
	}

	/** The picture of an effect over her, moving with all of her, or null when it was not drawn. */
	static Glyph effect(Parts fx, String frame, int all, int rgb) {
		int tile = fx.tile(Conditions.FX, frame);
		return tile < 0 ? null : new Glyph(tile, 0, fx.lift(all), rgb);
	}

	/** True for the bottoms that are skirts, the ones a draught can lift. */
	private static boolean skirt(String bottom) {
		return "skirt".equals(bottom) || "skirt_short".equals(bottom) || "skirt_long".equals(bottom);
	}

	/** The picture of this part in this frame, or the part at rest when nobody drew that frame of it. */
	private static String framed(Parts parts, String part, String base, String frame) {
		String moving = base + "@" + frame;
		return !Frames.AT_REST.equals(frame) && parts.has(part, moving) ? moving : base;
	}

	/** Her eyes looking to that side if they have been drawn so, else looking straight out. */
	private static String glancing(Parts parts, String part, String eyes, String gaze) {
		String aside = eyes + "_" + gaze;
		return gaze != null && !gaze.isEmpty() && parts.has(part, aside) ? aside : eyes;
	}

	/** The first of these forms that has a picture, or the last of them. */
	private static String first(Parts parts, String part, String... forms) {
		for (String form : forms) {
			if (parts.has(part, form)) {
				return form;
			}
		}
		Map<String, Integer> all = parts.parts.get(part);
		return all == null || all.isEmpty() ? forms[forms.length - 1] : all.keySet().iterator().next();
	}

	/** One colour times another, the way the client tints a glyph. A shade of white leaves the colour as it is. */
	static int times(int rgb, int shade) {
		if (shade == WHITE) {
			return rgb;
		}
		int r = (rgb >> 16 & 0xFF) * (shade >> 16 & 0xFF) / 255;
		int g = (rgb >> 8 & 0xFF) * (shade >> 8 & 0xFF) / 255;
		int b = (rgb & 0xFF) * (shade & 0xFF) / 255;
		return r << 16 | g << 8 | b;
	}

	/**
	 * The text that draws these glyphs. It starts with the cursor at 0, draws every part with its left edge at {@code origin} plus
	 * the part's own nudge, and leaves the cursor at {@code end}. Glyphs of one colour run together.
	 */
	static List<Run> runs(Parts parts, List<Glyph> glyphs, int origin, int end) {
		return runs(parts, glyphs, origin, end, parts.advance);
	}

	/** Her glyphs in pieces live in a private plane. Kept in step with tools/mica_pieces.py. */
	static final int PIECE_BASE = 0xF0000;

	/** Her size for the text shader: 0 is 50%, each step +25% up to 10 (300%). */
	static int sizeCode(double scale) {
		return (int) Math.clamp(Math.round((scale - 0.5) * 4.0), 0, 10);
	}

	/**
	 * Packs bob (0..6 -> -3..+3), size (0..10 -> 50%..300% in 25% steps), and build (0..5)
	 * into the low 3 bits of R, G and B (9 bits = 512 states; max packed code = 461).
	 */
	static int encoded(int rgb, int size, int bob) {
		return encoded(rgb, size, bob, 0);
	}

	static int encoded(int rgb, int size, int bob, int build) {
		int clampedBob = Math.clamp(bob, 0, 6);
		int clampedSize = Math.clamp(size, 0, 10);
		int clampedBuild = Math.clamp(build, 0, 5);
		int code = clampedBuild * 77 + clampedSize * 7 + clampedBob;
		int r = rgb >> 16 & 0xF8 | code & 7;
		int g = rgb >> 8 & 0xF8 | code >> 3 & 7;
		int b = rgb & 0xF8 | code >> 6 & 7;
		return r << 16 | g << 8 | b;
	}

	/**
	 * Her glyphs as runs of text for a set in pieces: each picture becomes its pieces, laid out along the line at her own size.
	 * The text shader lifts each piece to its place and scales her about her feet to {@code size} and {@code build}.
	 */
	static List<Run> pieces(Parts parts, List<Glyph> glyphs, int origin, int end, int size) {
		return pieces(parts, glyphs, origin, end, size, 0);
	}

	static List<Run> pieces(Parts parts, List<Glyph> glyphs, int origin, int end, int size, int build) {
		List<Run> out = new ArrayList<>();
		StringBuilder run = new StringBuilder();
		int colour = -1;
		int cursor = 0;
		for (Glyph glyph : glyphs) {
			if (glyph.tile() < 0 || glyph.tile() >= parts.pieces.size()) {
				continue;
			}
			int rgb = encoded(glyph.rgb(), size, glyph.dy() + 3, build);
			if (rgb != colour && !run.isEmpty()) {
				out.add(new Run(run.toString(), colour));
				run.setLength(0);
			}
			colour = rgb;
			for (int[] piece : parts.pieces.get(glyph.tile())) {
				int x = origin + glyph.dx() + (int) Math.round(piece[1] / parts.density);
				run.append(steps(x - cursor));
				run.appendCodePoint(PIECE_BASE + piece[0]);
				cursor = x + (int) Math.round(piece[2] / parts.density) + 1;
			}
		}
		run.append(steps(end - cursor));
		if (!run.isEmpty()) {
			out.add(new Run(run.toString(), colour < 0 ? WHITE : colour));
		}
		return out;
	}

	/** The same in a font of hers that is drawn smaller, where each tile moves the cursor this far. */
	static List<Run> runs(Parts parts, List<Glyph> glyphs, int origin, int end, int advance) {
		List<Run> out = new ArrayList<>();
		StringBuilder run = new StringBuilder();
		int colour = WHITE;
		int cursor = 0;
		for (Glyph glyph : glyphs) {
			if (glyph.rgb() != colour && !run.isEmpty()) {
				out.add(new Run(run.toString(), colour));
				run.setLength(0);
			}
			colour = glyph.rgb();
			int x = origin + glyph.dx();
			run.append(steps(x - cursor));
			run.append((char) (FIRST + parts.lifts.indexOf(glyph.dy()) * PER_LIFT + glyph.tile()));
			cursor = x + advance;
		}
		run.append(steps(end - cursor));
		if (!run.isEmpty()) {
			out.add(new Run(run.toString(), colour));
		}
		return out;
	}

	/** Glyphs that move the cursor by this many pixels and draw nothing. The font has one for each power of two, both ways. */
	static String steps(int pixels) {
		StringBuilder out = new StringBuilder();
		int size = Math.abs(pixels);
		for (int bit = 0; bit < STEP_SIZES; bit++) {
			if ((size & 1 << bit) != 0) {
				out.append((char) ((pixels > 0 ? RIGHT : LEFT) + bit));
			}
		}
		return out.toString();
	}
}
