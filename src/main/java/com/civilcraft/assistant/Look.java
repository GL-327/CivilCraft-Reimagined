package com.civilcraft.assistant;

import com.civilcraft.core.config.Config;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.OptionalInt;

/**
 * How one player's M.I.C.A looks: the colour of her hair and of her eyes, and what she wears. Saved with the profile. Her pictures are
 * drawn in greys where the colours go, so any colour works without a new picture.
 */
public final class Look {
	/** A colour with a name, to pick from. */
	public record Swatch(String name, int rgb) {
	}

	/** A selectable body build for M.I.C.A's projected figure, applied smoothly by the text shader. */
	public record Build(String id, String label, String description, int code) {
	}

	/** Something she can wear: the form of the part it draws, what the menu calls it, how a sentence says it, and whether only staff may choose it. */
	public record Piece(String id, String label, String worn, boolean staff) {
		public Piece(String id, String label, String worn) {
			this(id, label, worn, false);
		}
	}

	public static final List<Build> BUILDS = List.of(
		new Build("default", "Standard", "Balanced classic proportions.", 0),
		new Build("petite", "Petite", "Shorter, delicate anime proportions.", 1),
		new Build("slim", "Slim", "Slender silhouette at standard height.", 2),
		new Build("tall", "Tall", "Tall, long-legged model silhouette.", 3),
		new Build("curvy", "Curvy", "Fuller hourglass curves.", 4),
		new Build("athletic", "Athletic", "Slightly taller with broader shoulders and a trim waist.", 5));

	/** Who may pick a piece for the whole server: anybody, only staff, or nobody. */
	enum Offer {
		ON, STAFF, OFF;

		String key() {
			return name().toLowerCase(Locale.ROOT);
		}

		/** The offer of this name, or null for a name that is none of them. */
		static Offer of(String name) {
			for (Offer offer : values()) {
				if (offer.key().equalsIgnoreCase(name == null ? "" : name.strip())) {
					return offer;
				}
			}
			return null;
		}
	}

	/** A part of her and the pieces she can wear on it. The first piece is the default, which she wears when the one chosen is switched off. */
	record Part(String name, List<Piece> pieces) {
		Piece fallback() {
			return pieces.getFirst();
		}

		/** The piece of this part with this id, or null. */
		Piece piece(String id) {
			for (Piece piece : pieces) {
				if (piece.id().equals(id)) {
					return piece;
				}
			}
			return null;
		}
	}

	public static final List<Swatch> HAIR = List.of(
		new Swatch("Lilac", 0xB98CE0), new Swatch("Orchid", 0xE79AD6), new Swatch("Rose", 0xE08AA6), new Swatch("Blossom", 0xF6B3CF),
		new Swatch("Plum", 0x8A5AA8), new Swatch("Silver", 0xD8DCEC), new Swatch("Snow", 0xF4F4FA), new Swatch("Honey", 0xE8C873),
		new Swatch("Copper", 0xD07A4A), new Swatch("Chestnut", 0x8A5A44), new Swatch("Raven", 0x4A4458), new Swatch("Mint", 0x9FE0C4),
		new Swatch("Sky", 0x8FC6F2), new Swatch("Scarlet", 0xD8454F));
	public static final List<Swatch> EYES = List.of(
		new Swatch("Pink", 0xFF5FB0), new Swatch("Red", 0xF0406E), new Swatch("Amber", 0xFFB347), new Swatch("Gold", 0xFFD24A),
		new Swatch("Green", 0x5FD38A), new Swatch("Teal", 0x3FC8C0), new Swatch("Blue", 0x5AA8FF), new Swatch("Violet", 0xB06AFF),
		new Swatch("Grey", 0xB8C0D0));
	public static final List<Piece> TOPS = List.of(
		new Piece("sweater", "Knit sweater", "a cosy knit sweater"),
		new Piece("hoodie", "Hoodie", "a soft hoodie"),
		new Piece("jacket", "Cropped jacket", "a smart jacket"),
		new Piece("turtleneck", "Turtleneck", "a warm turtleneck"),
		new Piece("cardigan", "Cardigan", "a knit cardigan"),
		new Piece("blouse", "Blouse", "a blouse", true),
		new Piece("tucked", "Tucked blouse", "a tucked-in blouse", true),
		new Piece("tube", "Tube top", "a tube top", true));
	public static final List<Piece> BOTTOMS = List.of(
		new Piece("pants", "Trousers", "tailored trousers"),
		new Piece("jeans", "Jeans", "fitted jeans"),
		new Piece("pleated", "Pleated midi skirt", "a pleated midi skirt"),
		new Piece("skirt_long", "Long skirt", "a long skirt"),
		new Piece("skirt", "Skirt", "a skirt", true),
		new Piece("skirt_short", "Short skirt", "a short skirt", true),
		new Piece("shorts", "Shorts", "shorts", true));
	public static final List<Piece> LEGS = List.of(
		new Piece("leggings", "Leggings", "full leggings"),
		new Piece("tights", "Tights", "tights"),
		new Piece("boots", "Ankle boots", "ankle boots"),
		new Piece("socks", "Knee socks", "knee socks"),
		new Piece("thigh_highs", "Thigh-high stockings", "thigh-high stockings", true),
		new Piece("bare", "Bare legs", "bare legs", true));
	/** Every part she wears something on, by the name a command gives it. */
	static final List<Part> PARTS = List.of(new Part("top", TOPS), new Part("bottom", BOTTOMS), new Part("legs", LEGS));
	/** A colour darker than this in every channel is lifted, or her hair would be a black shape. */
	static final int DARKEST = 0x58;

	public int hair = HAIR.getFirst().rgb();
	public int eyes = EYES.getFirst().rgb();
	public String top = TOPS.getFirst().id();
	public String bottom = BOTTOMS.getFirst().id();
	public String legs = LEGS.getFirst().id();
	/** Admin-selected body build id for this player's M.I.C.A, or empty to inherit the server default. */
	public String build = "";
	/** True once the player has been shown the choice. Nobody is asked twice. */
	public boolean chosen;

	/** Finds a build by id (case-insensitive), or null if unknown. */
	static Build findBuild(String id) {
		if (id == null || id.isBlank()) {
			return null;
		}
		String clean = id.strip();
		for (Build b : BUILDS) {
			if (b.id().equalsIgnoreCase(clean)) {
				return b;
			}
		}
		return null;
	}

	/** The build matching this id, falling back to Standard. */
	static Build buildOf(String id) {
		Build found = findBuild(id);
		return found != null ? found : BUILDS.getFirst();
	}

	/** The effective build for this look: per-player override if set, otherwise the server default build. */
	Build effectiveBuild(String serverDefault) {
		Build own = findBuild(build);
		return own != null ? own : buildOf(serverDefault);
	}

	/** The effective build using the server's live config default. */
	Build effectiveBuild() {
		return effectiveBuild(Config.get().assistantBuild);
	}

	static List<String> buildIds() {
		return BUILDS.stream().map(Build::id).toList();
	}

	/** A colour from what a player typed: a name from the list, or six hex digits with or without the hash. */
	static OptionalInt colour(String typed, List<Swatch> named) {
		String text = typed.strip();
		for (Swatch swatch : named) {
			if (swatch.name().equalsIgnoreCase(text)) {
				return OptionalInt.of(swatch.rgb());
			}
		}
		String digits = text.startsWith("#") ? text.substring(1) : text;
		if (digits.length() != 6) {
			return OptionalInt.empty();
		}
		try {
			return OptionalInt.of(readable(HexFormat.fromHexDigits(digits)));
		} catch (IllegalArgumentException notHex) {
			return OptionalInt.empty();
		}
	}

	/** The same colour, brightened if it is too dark to see her by. */
	static int readable(int rgb) {
		int r = rgb >> 16 & 0xFF;
		int g = rgb >> 8 & 0xFF;
		int b = rgb & 0xFF;
		int brightest = Math.max(r, Math.max(g, b));
		if (brightest >= DARKEST) {
			return rgb & 0xFFFFFF;
		}
		if (brightest == 0) {
			return DARKEST << 16 | DARKEST << 8 | DARKEST;
		}
		return r * DARKEST / brightest << 16 | g * DARKEST / brightest << 8 | b * DARKEST / brightest;
	}

	static String hex(int rgb) {
		return String.format(Locale.ROOT, "%06x", rgb & 0xFFFFFF);
	}

	/** The name of the listed colour nearest to this one, in lower case: what she would call it. */
	static String nameOf(int rgb, List<Swatch> named) {
		Swatch best = named.getFirst();
		long least = Long.MAX_VALUE;
		for (Swatch swatch : named) {
			long dr = (swatch.rgb() >> 16 & 0xFF) - (rgb >> 16 & 0xFF);
			long dg = (swatch.rgb() >> 8 & 0xFF) - (rgb >> 8 & 0xFF);
			long db = (swatch.rgb() & 0xFF) - (rgb & 0xFF);
			long far = dr * dr + dg * dg + db * db;
			if (far < least) {
				least = far;
				best = swatch;
			}
		}
		return best.name().toLowerCase(Locale.ROOT);
	}

	/** The part of this name, or null. */
	static Part part(String name) {
		for (Part part : PARTS) {
			if (part.name().equalsIgnoreCase(name)) {
				return part;
			}
		}
		return null;
	}

	/** The part a piece of this id is worn on, or null for a piece nobody made. */
	static Part partOf(String id) {
		for (Part part : PARTS) {
			if (part.piece(id) != null) {
				return part;
			}
		}
		return null;
	}

	/**
	 * Who may pick this piece, from what the server set. A piece the server said nothing of is offered as it was made: to staff
	 * if it is kept for them, else to anybody. The default of a part is never off, whatever the file says.
	 */
	static Offer offer(Piece piece, Map<String, String> set) {
		Offer chosen = set == null ? null : Offer.of(set.get(piece.id()));
		if (chosen == null) {
			chosen = piece.staff() ? Offer.STAFF : Offer.ON;
		}
		Part part = partOf(piece.id());
		return chosen == Offer.OFF && part != null && part.fallback().equals(piece) ? Offer.ON : chosen;
	}

	/** Sets who may pick a piece. Returns why it cannot be done, or null once it is done. */
	static String setOffer(Map<String, String> set, String id, Offer offer) {
		Part part = partOf(id);
		if (part == null) {
			return "There is no piece called " + id + ".";
		}
		if (offer == Offer.OFF && part.fallback().id().equals(id)) {
			return id + " is the default " + part.name() + " and cannot be switched off. She always wears something there.";
		}
		set.put(id, offer.key());
		return null;
	}

	/** The piece she wears on this part: the one chosen, or the default while the one chosen is switched off. */
	static String wearing(Part part, String id, Map<String, String> set) {
		Piece piece = part.piece(id);
		// A piece the code does not know yet may still have been drawn: it is left for the pictures to sort out.
		return piece != null && offer(piece, set) == Offer.OFF ? part.fallback().id() : id;
	}

	/** The piece she wears for this player: non-admins fall back to the modest default if a piece is staff-only or off. */
	static String wearing(Part part, String id, Map<String, String> set, boolean admin) {
		Piece piece = part.piece(id);
		if (piece == null) {
			return id;
		}
		Offer offer = offer(piece, set);
		if (offer == Offer.OFF || (offer == Offer.STAFF && !(Config.get().assistantStaffWardrobe && admin))) {
			return part.fallback().id();
		}
		return id;
	}

	/** How she looks with the server's switches applied. The look itself keeps what was chosen, for when a piece comes back. */
	Look shown(Map<String, String> set) {
		String wornTop = wearing(PARTS.get(0), top, set);
		String wornBottom = wearing(PARTS.get(1), bottom, set);
		String wornLegs = wearing(PARTS.get(2), legs, set);
		if (wornTop.equals(top) && wornBottom.equals(bottom) && wornLegs.equals(legs)) {
			return this;
		}
		Look out = new Look();
		out.hair = hair;
		out.eyes = eyes;
		out.top = wornTop;
		out.bottom = wornBottom;
		out.legs = wornLegs;
		out.build = build;
		out.chosen = chosen;
		return out;
	}

	/** How she looks for this player, applying both off switches and staff-only modest defaults. */
	Look shown(Map<String, String> set, boolean admin) {
		String wornTop = wearing(PARTS.get(0), top, set, admin);
		String wornBottom = wearing(PARTS.get(1), bottom, set, admin);
		String wornLegs = wearing(PARTS.get(2), legs, set, admin);
		if (wornTop.equals(top) && wornBottom.equals(bottom) && wornLegs.equals(legs)) {
			return this;
		}
		Look out = new Look();
		out.hair = hair;
		out.eyes = eyes;
		out.top = wornTop;
		out.bottom = wornBottom;
		out.legs = wornLegs;
		out.build = build;
		out.chosen = chosen;
		return out;
	}

	/** How she looks with the switches in the config applied. */
	Look shown() {
		return shown(Config.get().assistantWardrobe);
	}

	/** How she looks for this player with the config switches applied. */
	Look shown(boolean admin) {
		return shown(Config.get().assistantWardrobe, admin);
	}

	/** True when every classic/admin outfit piece is currently open to all players. */
	static boolean allClassicOpen(Map<String, String> set) {
		for (Part part : PARTS) {
			for (Piece piece : part.pieces()) {
				if (piece.staff() && offer(piece, set) != Offer.ON) {
					return false;
				}
			}
		}
		return true;
	}

	/** Opens all classic/admin outfit pieces to everyone ({@code open = true}) or restricts them back to admins ({@code false}). */
	static void setAllClassic(Map<String, String> set, boolean open) {
		Offer target = open ? Offer.ON : Offer.STAFF;
		for (Part part : PARTS) {
			for (Piece piece : part.pieces()) {
				if (piece.staff()) {
					set.put(piece.id(), target.key());
				}
			}
		}
	}

	/** What this part has on it now, by id. */
	String on(Part part) {
		return switch (part.name()) {
			case "top" -> top;
			case "bottom" -> bottom;
			default -> legs;
		};
	}

	/** Puts a piece on the part it belongs to. False for a piece nobody made. */
	boolean put(String id) {
		Part part = partOf(id);
		if (part == null) {
			return false;
		}
		switch (part.name()) {
			case "top" -> top = id;
			case "bottom" -> bottom = id;
			default -> legs = id;
		}
		return true;
	}

	private static String worn(List<Piece> pieces, String id) {
		for (Piece piece : pieces) {
			if (piece.id().equals(id)) {
				return piece.worn();
			}
		}
		return pieces.getFirst().worn();
	}

	/** Her look in words, for the model: "lilac hair and pink eyes, a blouse, a skirt and thigh-high stockings". */
	String describe() {
		Look look = shown();
		return look.describeAsIs();
	}

	private String describeAsIs() {
		return nameOf(hair, HAIR) + " hair and " + nameOf(eyes, EYES) + " eyes, " + worn(TOPS, top) + ", " + worn(BOTTOMS, bottom) + " and " + worn(LEGS, legs);
	}
}
