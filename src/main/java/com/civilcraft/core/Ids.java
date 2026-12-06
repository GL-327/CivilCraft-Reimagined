package com.civilcraft.core;

import com.civilcraft.CivilCraft;
import net.minecraft.resources.Identifier;

public final class Ids {
	private Ids() {
	}

	public static Identifier of(String path) {
		return Identifier.fromNamespaceAndPath(CivilCraft.MOD_ID, path);
	}
}
