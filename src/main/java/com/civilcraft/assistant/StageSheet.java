package com.civilcraft.assistant;

import com.google.gson.Gson;
import com.google.gson.annotations.SerializedName;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

/**
 * The parts she is drawn from and where each one sits in the font. {@code tools/mica.py} builds the parts from her drawn layers and writes this list
 * beside them, so a new outfit or a new face is a picture and a line here, not a change to the code.
 */
final class StageSheet {
	/** One set of parts: her whole figure, her face for the sidebar, her lying asleep, or her seen from behind or from the side. */
	static final class Parts {
		static final int STRIDE = 70;
		/** How far one part moves the text cursor, in GUI pixels. */
		int advance = 1;
		/** The heights a part can be drawn at, in GUI pixels down from its place. Each has its own block of glyphs. */
		List<Integer> lifts = List.of(0);
		/** The parts from the back to the front. */
		List<String> order = List.of();
		/** Parts drawn in greys, and which of the player's colours tints each: "hair" or "eyes". */
		Map<String, String> tint = Map.of();
		/** Which parts move together: "lower", "upper" or "head". */
		Map<String, String> group = Map.of();
		/** part, then form, then the number of its picture. */
		Map<String, Map<String, Integer>> parts = Map.of();
		/** Seen from the side: how many GUI pixels one whole walk cycle carries her, so her feet do not slide. */
		int stride = STRIDE;
		/** Texels of her pictures to one GUI pixel at her full size. */
		double density = 4;
		/**
		 * For a set in pieces: for each picture, its pieces as {glyph, x, width}, x and width in texels from the left of her tile.
		 * The text shader lifts each piece into place, so the set can be drawn at every size she has. Empty for a set of whole tiles.
		 */
		List<int[][]> pieces = List.of();

		boolean pieced() {
			return !pieces.isEmpty();
		}

		/** Seen from the side: true when her near leg is the one forward in the first picture of the walk. */
		@SerializedName("near_first")
		boolean nearFirst = true;

		boolean empty() {
			return parts.isEmpty();
		}

		boolean has(String part, String form) {
			return tile(part, form) >= 0;
		}

		/** The number of the picture for this form of this part, or -1 when nobody has drawn it. */
		int tile(String part, String form) {
			Map<String, Integer> forms = parts.get(part);
			Integer tile = forms == null || form == null ? null : forms.get(form);
			return tile == null ? -1 : tile;
		}

		/** The lift nearest to the one asked for that the font can draw. */
		int lift(int wanted) {
			int best = lifts.getFirst();
			for (int lift : lifts) {
				if (Math.abs(lift - wanted) < Math.abs(best - wanted)) {
					best = lift;
				}
			}
			return best;
		}
	}

	private static final class File {
		Parts body;
		Parts face;
		Parts lying;
		Parts back;
		Parts left;
		Parts right;
		Parts fx;
	}

	static final StageSheet EMPTY = new StageSheet(new Parts(), new Parts(), new Parts(), new Parts(), new Parts(), new Parts(), new Parts());

	final Parts body;
	final Parts face;
	/** Her asleep on her side. Empty in a list of parts from before she could sleep. */
	final Parts lying;
	/** Her whole figure from behind, for when she turns round. Empty in a list of parts from before she could. */
	final Parts back;
	/** Her whole figure facing the left edge of the screen and facing the right, for turning and walking. Empty until drawn. */
	final Parts left;
	final Parts right;
	/** What the world does to her drawn over her, wet, fire, frost and the rest, the same whichever way she faces. Empty until drawn. */
	final Parts fx;

	private StageSheet(Parts body, Parts face, Parts lying, Parts back, Parts left, Parts right, Parts fx) {
		this.body = body;
		this.face = face;
		this.lying = lying;
		this.back = back;
		this.left = left;
		this.right = right;
		this.fx = fx;
	}

	static StageSheet load() throws IOException {
		try (InputStream in = StageSheet.class.getResourceAsStream("/civilcraft/mica_stage.json")) {
			if (in == null) {
				throw new IOException("mica_stage.json is missing from the jar");
			}
			return parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
		}
	}

	static StageSheet parse(String json) {
		File file = new Gson().fromJson(json, File.class);
		if (file == null || file.body == null || file.face == null) {
			throw new IllegalArgumentException("The list of parts needs a body and a face");
		}
		if (file.lying == null) {
			file.lying = new Parts();
			file.lying.order = List.of();
		}
		if (file.back == null) {
			file.back = new Parts();
		}
		if (file.left == null) {
			file.left = new Parts();
		}
		if (file.right == null) {
			file.right = new Parts();
		}
		if (file.fx == null) {
			file.fx = new Parts();
		}
		for (Parts parts : new Parts[] {file.body, file.face, file.lying, file.back, file.left, file.right, file.fx}) {
			if (parts.advance < 1 || parts.lifts == null || parts.lifts.isEmpty() || parts.order == null || parts.parts == null) {
				throw new IllegalArgumentException("The list of parts is incomplete");
			}
			if (parts.tint == null) {
				parts.tint = Map.of();
			}
			if (parts.group == null) {
				parts.group = Map.of();
			}
			if (parts.pieces == null) {
				parts.pieces = List.of();
			}
			if (parts.density <= 0) {
				parts.density = 4;
			}
			if (parts.stride < 1) {
				parts.stride = Parts.STRIDE;
			}
		}
		return new StageSheet(file.body, file.face, file.lying, file.back, file.left, file.right, file.fx);
	}
}
