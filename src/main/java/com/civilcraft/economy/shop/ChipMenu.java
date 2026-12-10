package com.civilcraft.economy.shop;

import com.civilcraft.core.gui.Confirm;
import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.Layout;
import com.civilcraft.core.gui.Menu;
import com.civilcraft.core.text.Txt;
import com.civilcraft.economy.Coins;
import com.civilcraft.economy.shop.ChipBuffs.Chip;
import com.civilcraft.vfx.Sfx;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Items;

/** The Buffs page of the shop. */
final class ChipMenu extends Menu {
	ChipMenu(ServerPlayer player) {
		super(player, "&8Buffs", Layout.height(ChipBuffs.visibleTo(player.getUUID()).size()) + 1);
		autoRefresh(40);
	}

	@Override
	protected void draw() {
		set(4, Icon.of(Items.REDSTONE_LAMP).name("&dM.I.C.A's chip tweaks")
			.lore("&7Small changes I can make to your chip.", "&7They last until you fall.", "", "&7Purse: &6" + Txt.num(Coins.purse(player.getUUID()))));
		List<Chip> chips = ChipBuffs.visibleTo(player.getUUID());
		int[] slots = Layout.grid(2, chips.size());
		for (int i = 0; i < chips.size(); i++) {
			Chip chip = chips.get(i);
			boolean held = ChipBuffs.holds(player.getUUID(), chip.id());
			List<String> lore = new ArrayList<>();
			lore.add("&8" + (chip.needsMark() ? "Specimen file" : "Chip tweak"));
			lore.add("&7" + chip.line());
			lore.add("");
			lore.add("&7Effect: &f" + chip.effect());
			lore.add("&7Price: &6" + Txt.num(chip.price()));
			lore.add("");
			lore.add(held ? "&aInstalled until you fall" : "&eClick to buy");
			Icon icon = Icon.of(chip.icon()).name((chip.needsMark() ? "&6" : "&d") + chip.name()).lore(lore);
			set(slots[i], held ? icon.glint() : icon, () -> ask(chip));
		}
	}

	private void ask(Chip chip) {
		if (ChipBuffs.holds(player.getUUID(), chip.id())) {
			Txt.send(player, "&cYou already have " + chip.name() + ". It lasts until you fall.");
			return;
		}
		Icon summary = Icon.of(chip.icon()).name("&d" + chip.name()).lore("&7" + chip.effect(), "&7Price: &6" + Txt.num(chip.price()), "&7Lasts until you fall.");
		Confirm.ask(player, "&8Buy " + chip.name() + "?", summary, () -> {
			String error = ChipBuffs.buy(player, chip);
			if (error != null) {
				Txt.send(player, "&c" + error);
				Sfx.play(player.level(), player.position(), SoundEvents.VILLAGER_NO, 1f, 1f);
			} else {
				Txt.send(player, "&a" + chip.name() + " is installed. It lasts until you fall.");
				Sfx.play(player.level(), player.position(), SoundEvents.PLAYER_LEVELUP, 1f, 1.2f);
			}
			new ChipMenu(player).open();
		});
	}
}
