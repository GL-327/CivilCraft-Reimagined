package com.civilcraft.vfx;

import com.civilcraft.core.text.DyeRgb;
import com.mojang.math.Transformation;
import eu.pb4.polymer.virtualentity.api.elements.BlockDisplayElement;
import eu.pb4.polymer.virtualentity.api.elements.DisplayElement;
import eu.pb4.polymer.virtualentity.api.elements.ItemDisplayElement;
import eu.pb4.polymer.virtualentity.api.elements.TextDisplayElement;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Brightness;
import net.minecraft.world.entity.Display;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Factories and one-line modifiers for display elements. */
public final class Displays {
	private static BlockState[] concrete;
	private static BlockState[] glass;

	private Displays() {
	}

	public static BlockDisplayElement block(BlockState state, Xf xf) {
		BlockDisplayElement e = new BlockDisplayElement(state);
		e.setTransformation(xf.build());
		return e;
	}

	public static ItemDisplayElement item(ItemStack stack, Xf xf) {
		return item(stack, xf, ItemDisplayContext.FIXED);
	}

	public static ItemDisplayElement item(ItemStack stack, Xf xf, ItemDisplayContext context) {
		ItemDisplayElement e = new ItemDisplayElement(stack);
		e.setItemDisplayContext(context);
		e.setTransformation(xf.build());
		return e;
	}

	/** Text is centred horizontally and sits on top of the element's origin; one pixel is 1/40 block at scale 1. */
	public static TextDisplayElement text(Component text, Xf xf) {
		TextDisplayElement e = new TextDisplayElement(text);
		e.setTransformation(xf.build());
		return e;
	}

	/**
	 * Lit by the open sky only, so it dims at night like the ground around it. A display takes its light from the block its
	 * anchor sits in, which for props anchored in the ground is none at all.
	 */
	public static <T extends DisplayElement> T skyLit(T e) {
		e.setBrightness(new Brightness(0, 15));
		return e;
	}

	public static <T extends DisplayElement> T fullBright(T e) {
		e.setBrightness(Brightness.FULL_BRIGHT);
		return e;
	}

	public static <T extends DisplayElement> T glow(T e, int rgb) {
		e.setGlowing(true);
		e.setGlowColorOverride(rgb);
		return e;
	}

	public static <T extends DisplayElement> T billboard(T e, Display.BillboardConstraints mode) {
		e.setBillboardMode(mode);
		return e;
	}

	public static <T extends DisplayElement> T viewRange(T e, float range) {
		e.setViewRange(range);
		return e;
	}

	public static <T extends DisplayElement> T shadow(T e, float radius, float strength) {
		e.setShadowRadius(radius);
		e.setShadowStrength(strength);
		return e;
	}

	/** Packet-level glide: the client interpolates from what it shows now to this transform over {@code ticks}. */
	public static void tween(DisplayElement e, Xf xf, int ticks) {
		tween(e, xf.build(), ticks);
	}

	public static void tween(DisplayElement e, Transformation t, int ticks) {
		e.setTransformation(t);
		e.setInterpolationDuration(ticks);
		e.startInterpolation();
	}

	/**
	 * The client lerps text opacity as a signed byte and treats alpha below 4 as opaque, so a fade must stay in
	 * 128..255 (negative bytes) to be monotonic; effects finish a fade by shrinking the text instead.
	 */
	public static void opacity(TextDisplayElement e, int alpha128to255) {
		e.setTextOpacity((byte) Math.max(128, Math.min(255, alpha128to255)));
	}

	/** Opaque block in the dye colour closest to {@code rgb}. */
	public static BlockState concrete(int rgb) {
		init();
		return concrete[nearestDye(rgb)];
	}

	/** Translucent block in the dye colour closest to {@code rgb}. */
	public static BlockState glass(int rgb) {
		init();
		return glass[nearestDye(rgb)];
	}

	private static void init() {
		if (concrete != null) {
			return;
		}
		DyeColor[] dyes = DyeColor.values();
		BlockState[] c = new BlockState[dyes.length];
		BlockState[] g = new BlockState[dyes.length];
		for (int i = 0; i < dyes.length; i++) {
			c[i] = Blocks.CONCRETE.pick(dyes[i]).defaultBlockState();
			g[i] = Blocks.STAINED_GLASS.pick(dyes[i]).defaultBlockState();
		}
		glass = g;
		concrete = c;
	}

	private static int nearestDye(int rgb) {
		DyeColor[] dyes = DyeColor.values();
		int best = 0;
		long bestDist = Long.MAX_VALUE;
		for (int i = 0; i < dyes.length; i++) {
			int c = DyeRgb.diffuse(dyes[i]);
			long dr = ((rgb >> 16) & 255) - ((c >> 16) & 255);
			long dg = ((rgb >> 8) & 255) - ((c >> 8) & 255);
			long db = (rgb & 255) - (c & 255);
			long d = dr * dr + dg * dg + db * db;
			if (d < bestDist) {
				bestDist = d;
				best = i;
			}
		}
		return best;
	}
}
