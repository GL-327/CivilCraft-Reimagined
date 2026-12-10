package com.civilcraft.items.ability.deepcopy;

/** Registers the listeners of the deep copy batch. Called once from its content class. */
public final class DeepCopy {
	private static boolean ready;

	private DeepCopy() {
	}

	public static void init() {
		if (ready) {
			return;
		}
		ready = true;
		StaleFrame.init();
		Scanfault.init();
		DeepRelics.init();
	}
}
