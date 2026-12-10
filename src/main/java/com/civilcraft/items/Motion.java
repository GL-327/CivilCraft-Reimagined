package com.civilcraft.items;

import com.google.common.base.Suppliers;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.SwingAnimationType;
import net.minecraft.world.item.component.SwingAnimation;
import org.jspecify.annotations.Nullable;

/**
 * How a held model moves for a client with the pack: its attack swing, the model it is held as and the model it switches
 * to while a button is held. {@code tools/models.py} sorts every held model into a class (drill, hammer, polearm and so on)
 * and writes the result to {@code held_motions.json}; the numbers for each class are in its {@code MOTIONS} table.
 *
 * @param name the class
 * @param swing the attack animation
 * @param idle the model shown most of the time
 * @param active the model shown while the button is held, or null
 * @param onUse whether that button is use (the item is being used) rather than attack
 * @param use the use animation of an item channelled by holding use, or null for the usual one
 */
public record Motion(String name, SwingAnimation swing, Identifier idle, @Nullable Identifier active, boolean onUse, @Nullable ItemUseAnimation use) {
	private static final Supplier<Map<String, Motion>> ALL = Suppliers.memoize(Motion::read);

	/** The motion of a model, or null when it keeps the plain hold and swing. */
	public static @Nullable Motion of(@Nullable String model) {
		return model == null ? null : ALL.get().get(model);
	}

	private static Map<String, Motion> read() {
		Map<String, Motion> out = new HashMap<>();
		try (var in = Motion.class.getResourceAsStream("/assets/civilcraft/held_motions.json")) {
			if (in == null) {
				return out;
			}
			JsonObject json = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
			for (var entry : json.entrySet()) {
				out.put(entry.getKey(), parse(entry.getValue().getAsJsonObject()));
			}
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
		return Map.copyOf(out);
	}

	static Motion parse(JsonObject json) {
		SwingAnimation swing = new SwingAnimation(SwingAnimationType.byName(json.get("swing").getAsString(), SwingAnimationType.WHACK),
			json.get("ticks").getAsInt());
		Identifier active = json.has("active") ? Identifier.parse(json.get("active").getAsString()) : null;
		ItemUseAnimation use = json.has("use") ? ItemUseAnimation.valueOf(json.get("use").getAsString().toUpperCase(Locale.ROOT)) : null;
		return new Motion(json.get("motion").getAsString(), swing, Identifier.parse(json.get("idle").getAsString()), active,
			json.has("on") && json.get("on").getAsString().equals("use"), use);
	}
}
