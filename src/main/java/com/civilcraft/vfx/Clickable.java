package com.civilcraft.vfx;

import eu.pb4.polymer.virtualentity.api.ElementHolder;
import eu.pb4.polymer.virtualentity.api.elements.InteractionElement;
import eu.pb4.polymer.virtualentity.api.elements.VirtualElement;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.Vec3;

/** An invisible interaction box on a scene or holder; the box stands on the anchor point. */
public final class Clickable {
	@FunctionalInterface
	public interface Handler {
		void click(ServerPlayer player, boolean isAttack);
	}

	private Clickable() {
	}

	public static InteractionElement attach(Scene scene, float width, float height, Handler handler) {
		return attach(scene, Vec3.ZERO, width, height, handler);
	}

	public static InteractionElement attach(Scene scene, Vec3 offset, float width, float height, Handler handler) {
		InteractionElement box = create(offset, width, height, handler);
		scene.add(box);
		return box;
	}

	public static InteractionElement attach(ElementHolder holder, float width, float height, Handler handler) {
		return holder.addElement(create(Vec3.ZERO, width, height, handler));
	}

	private static InteractionElement create(Vec3 offset, float width, float height, Handler handler) {
		InteractionElement box = new InteractionElement(new VirtualElement.InteractionHandler() {
			@Override
			public void interact(ServerPlayer player, InteractionHand hand, Vec3 pos, boolean usingSecondaryAction) {
				// The client sends one packet per hand; only the main hand counts so a click fires once.
				if (hand == InteractionHand.MAIN_HAND) {
					handler.click(player, false);
				}
			}

			@Override
			public void attack(ServerPlayer player) {
				handler.click(player, true);
			}
		});
		box.setSize(width, height);
		box.setOffset(offset);
		return box;
	}
}
