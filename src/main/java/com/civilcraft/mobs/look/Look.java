package com.civilcraft.mobs.look;

import java.util.ArrayList;
import java.util.List;
import org.jspecify.annotations.Nullable;

/**
 * What one custom mob wears, as names of art made by {@code tools/mob_looks.py}. A name {@code n} stands for these files under
 * {@code assets/civilcraft}:
 * <ul>
 * <li>suit: {@code equipment/mob/n.json} and the sheets {@code textures/entity/equipment/humanoid/mob/n.png} and
 * {@code humanoid_leggings/mob/n.png}, worn on the head, chest, legs and feet;</li>
 * <li>head: the model {@code models/item/mob/n_head.json}, worn on the head in place of the suit's helmet;</li>
 * <li>wolf: {@code equipment/mob/n.json} with a {@code wolf_body} layer and {@code textures/entity/equipment/wolf_body/mob/n.png};</li>
 * <li>shell: the model {@code models/item/mob/n_shell.json}, a display riding on the mob.</li>
 * </ul>
 *
 * @param suit name of the worn sheets, or null
 * @param head whether the suit's name also has a head model
 * @param wolf name of the wolf body sheet, or null
 * @param shell name of the shell model, or null
 * @param lift how far up the shell sits, in blocks at scale 1; the model reaches from -1 to 2 blocks about its anchor
 * @param zoom how many pixels of the mob one pixel of the shell model stands for, so a ghast can wear a model of half its size
 * @param size the slime size the shell was drawn for, or 0: a slime of another size gets the shell scaled to match
 */
public record Look(@Nullable String suit, boolean head, @Nullable String wolf, @Nullable String shell, double lift, double zoom, int size) {
	/** A full suit of worn sheets. */
	public static Look suit(String name) {
		return new Look(name, false, null, null, 0, 1, 0);
	}

	/** Armour for a wolf's body slot. */
	public static Look wolf(String name) {
		return new Look(null, false, name, null, 0, 1, 0);
	}

	/** Display geometry only. */
	public static Look shell(String name) {
		return new Look(null, false, null, name, 0, 1, 0);
	}

	/** The suit's helmet is replaced by a head model of the same name. */
	public Look withHead() {
		return new Look(suit, true, wolf, shell, lift, zoom, size);
	}

	public Look withShell(String name) {
		return new Look(suit, head, wolf, name, lift, zoom, size);
	}

	public Look raised(double blocks) {
		return new Look(suit, head, wolf, shell, blocks, zoom, size);
	}

	public Look zoomed(double factor) {
		return new Look(suit, head, wolf, shell, lift, factor, size);
	}

	/** The shell was drawn for a slime of this size. */
	public Look forSize(int slimeSize) {
		return new Look(suit, head, wolf, shell, lift, zoom, slimeSize);
	}

	/** Every resource this look needs, relative to {@code assets/civilcraft}. */
	public List<String> files() {
		List<String> out = new ArrayList<>();
		if (suit != null) {
			out.add("equipment/mob/" + suit + ".json");
			out.add("textures/entity/equipment/humanoid/mob/" + suit + ".png");
			out.add("textures/entity/equipment/humanoid_leggings/mob/" + suit + ".png");
		}
		if (head) {
			out.addAll(model(suit + "_head"));
		}
		if (wolf != null) {
			out.add("equipment/mob/" + wolf + ".json");
			out.add("textures/entity/equipment/wolf_body/mob/" + wolf + ".png");
		}
		if (shell != null) {
			out.addAll(model(shell + "_shell"));
		}
		return out;
	}

	private static List<String> model(String name) {
		return List.of("items/mob/" + name + ".json", "models/item/mob/" + name + ".json", "textures/item/mob/" + name + ".png");
	}
}
