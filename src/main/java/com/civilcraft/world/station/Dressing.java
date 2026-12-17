package com.civilcraft.world.station;

import com.civilcraft.vfx.Billboard;
import com.civilcraft.vfx.FloatingItem;
import com.civilcraft.vfx.Scene;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Ready-made pieces for {@link StationType#dress}. Each one ends together with the host scene. */
public final class Dressing {
	/** Station labels stand a few blocks apart in a row, so they are kept small enough not to run into each other. */
	private static final float LABEL_SCALE = 1.3f;

	private Dressing() {
	}

	/** An item that hovers and spins {@code height} blocks above the anchor. */
	public static FloatingItem floatingItem(Scene host, ItemStack stack, double height) {
		FloatingItem item = FloatingItem.levitate(host.level(), host.pos(), stack,
			new FloatingItem.Options(height, 0.08, 0.7f, 120, 10));
		host.onEnd(item::stop);
		return item;
	}

	/** Text hanging {@code height} blocks above the anchor that turns to face whoever looks at it, without a backing. */
	public static Billboard label(Scene host, double height, List<Component> lines) {
		Billboard label = Billboard.create(host.level(), host.pos().add(0, height, 0), 0, lines).facesViewer(true).background(0).scale(LABEL_SCALE);
		host.onEnd(label::stop);
		return label;
	}

	public static Billboard label(Scene host, double height, Component line) {
		return label(host, height, List.of(line));
	}
}
