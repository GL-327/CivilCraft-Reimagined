package com.civilcraft.assistant;

import com.civilcraft.economy.shop.StoreSales;
import net.minecraft.server.level.ServerPlayer;

/** She takes it personally when Daniel's pickaxe is sold to a store, and says so the way someone does who will not admit to minding. */
final class Scold {
	static final String PICKAXE = "daniels_pickaxe";

	static final String[] LINES = {
		"You SOLD Daniel's pickaxe?! I-it's not like I cared about it or anything... but only a bigot sells a pickaxe that remembered every vein it ever met. Hmph. Idiot.",
		"Unbelievable. Daniel's pickaxe, handed to a Shopkeeper for coins. Don't look at me like that, you pickaxe bigot. ...I wasn't attached to it. At all.",
		"Hmph! That pickaxe followed veins for you and you pawned it. Bigot. It's not as if I'm upset. I just have something in my eye, that's all.",
		"So that's how it is. Daniel's pickaxe did nothing wrong and you sold it anyway, you absolute bigot. D-don't expect me to help you find another one. ...I'll help. But I'll sigh the whole time."};

	private Scold() {
	}

	static void init() {
		StoreSales.SOLD.register((player, itemId, count, coins) -> {
			if (PICKAXE.equals(itemId)) {
				pickaxe(player);
			}
		});
	}

	private static void pickaxe(ServerPlayer player) {
		// Selling it is something the player did, so she answers it even when she has been told to keep to herself.
		Assistant.touched(player);
		Assistant.say(player, LINES[player.getRandom().nextInt(LINES.length)]);
	}
}
