package com.civilcraft.items.ability.care;

import com.civilcraft.core.hud.ActionBar;
import com.civilcraft.core.text.Txt;
import com.civilcraft.items.Rarity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** Colours and small helpers the care package gear shares. */
final class Care {
	static final int PINK = 0xFFB6CF;
	static final int ROSE = 0xFF6FA3;
	static final int CREAM = 0xFFF1D6;
	static final int GOLD = 0xF2C66A;
	static final int WHITE = 0xFFFBF4;

	private Care() {
	}

	static Vec3 chest(Entity entity) {
		return entity.position().add(0, entity.getBbHeight() * 0.6, 0);
	}

	/** A short line on the action bar in the colour of the gear's rarity. */
	static void tell(ServerPlayer player, String text) {
		ActionBar.flash(player, Txt.of(String.format("&#%06x%s", Rarity.MYTHIC.color(), text)), 40);
	}
}
