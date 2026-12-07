package com.civilcraft.items.ability.signature;

import com.civilcraft.items.ability.gather.Worn;
import com.civilcraft.items.ability.slayer.PlayerState;
import com.civilcraft.vfx.Displays;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.SceneVfx;
import com.civilcraft.vfx.Xf;
import eu.pb4.polymer.virtualentity.api.elements.ItemDisplayElement;
import java.util.function.Predicate;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * A ring of item displays around a player of which the first {@code count} show: pearls around the head, embers at the feet,
 * sparks around the body. Slots past the count are shrunk to nothing rather than rebuilt, so counting up and down is cheap.
 */
public final class Ring {
	private static final int STEP = 2;

	private final int slots;
	// An item, not a stack: rings are declared in static fields, before the game lets stacks exist.
	private final Item item;
	private final double radius;
	private final double height;
	private final float size;
	private final int turnTicks;
	private final Worn worn;
	private final PlayerState<int[]> counts = PlayerState.of(() -> new int[1]);

	/** {@code turnTicks} is the time of one full turn, or 0 for a ring that stands still. */
	public Ring(Predicate<ServerPlayer> stillWorn, int slots, Item item, double radius, double height, float size, int turnTicks) {
		this.slots = slots;
		this.item = item;
		this.radius = radius;
		this.height = height;
		this.size = size;
		this.turnTicks = turnTicks;
		this.worn = new Worn(stillWorn);
	}

	/** Shows the ring with {@code count} items, creating it when it is not there yet. */
	public void show(ServerPlayer player, int count) {
		counts.get(player)[0] = count;
		worn.show(player, true, this::build);
	}

	public void hide(ServerPlayer player) {
		worn.show(player, false, this::build);
	}

	private Scene build(ServerPlayer player) {
		Scene scene = Scene.on(player).budget(SceneVfx.Kind.COSMETIC, slots);
		ItemDisplayElement[] elements = new ItemDisplayElement[slots];
		for (int i = 0; i < slots; i++) {
			elements[i] = scene.add(Displays.fullBright(Displays.item(new ItemStack(item), place(player, i, 0))));
		}
		int[] frame = {0};
		scene.every(STEP, () -> {
			frame[0]++;
			double degrees = turnTicks > 0 ? 360.0 * STEP * frame[0] / turnTicks : 0;
			for (int i = 0; i < slots; i++) {
				scene.tween(elements[i], place(player, i, degrees), STEP);
			}
		});
		return scene.start();
	}

	private Xf place(ServerPlayer player, int slot, double degrees) {
		int[] count = counts.peek(player.getUUID());
		boolean shown = count != null && slot < count[0];
		double angle = Math.toRadians(degrees + 360.0 * slot / slots);
		return Xf.at(Math.cos(angle) * radius, height, Math.sin(angle) * radius).rotY((float) -Math.toDegrees(angle)).scale(shown ? size : 0.01f);
	}
}
