package com.civilcraft.settlement.caravan;

import com.civilcraft.core.gui.Confirm;
import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.Menu;
import com.civilcraft.core.gui.TextInput;
import com.civilcraft.items.pet.PetPerks;
import com.civilcraft.core.text.Txt;
import com.civilcraft.politics.Taxes;
import com.civilcraft.settlement.Settlement;
import com.civilcraft.settlement.Settlements;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;

/** The caravan page of the Town Board: load goods, pick where they go, set off; or see the train that is already out. */
public final class CaravanMenu extends Menu {
	private final Settlement settlement;
	private String destination = Caravan.FACTOR;
	private int goods;

	private CaravanMenu(ServerPlayer player, Settlement settlement) {
		super(player, "&8Caravan", 5);
		this.settlement = settlement;
		this.goods = Math.min(settlement.goods(), CaravanRules.maxGoods(settlement.tier, PetPerks.caravanCartCapacityBonus(player)));
	}

	public static void open(ServerPlayer player, Settlement settlement) {
		new CaravanMenu(player, settlement).open();
	}

	@Override
	protected void draw() {
		border(Icon.filler());
		backButton(36);
		Caravan out = Caravans.of(player.getUUID());
		if (out != null) {
			onTheRoad(out);
			return;
		}
		List<String> options = destinations();
		if (!options.contains(destination)) {
			destination = options.getFirst();
		}
		double blocks = distanceTo(destination);
		// The only destination on offer may be one this settlement cannot reach. Say so here, not after "Set off".
		String blocked = Caravans.destinationProblem(settlement, destination);
		int stock = settlement.goods();
		int max = CaravanRules.maxGoods(settlement.tier, PetPerks.caravanCartCapacityBonus(player));
		goods = Math.clamp(goods, 0, Math.min(stock, max));

		set(11, Icon.of(Items.FILLED_MAP).name("&eDestination: &f" + nameOf(destination)).lore(
			"&7About &f" + Txt.num(Math.round(blocks)) + " &7blocks away",
			"&7Pays &6" + Txt.num(CaravanRules.perGood(blocks)) + " &7a good before bonuses",
			"&7A settlement gets 10% on top, paid by Morrow's purse",
			"", blocked != null ? "&c" + blocked : "&aClick for the next destination"), () -> {
			destination = options.get((options.indexOf(destination) + 1) % options.size());
			refresh();
		});
		set(13, Icon.of(Items.BUNDLE).name("&eGoods: &f" + goods).lore(
			"&7Stockpile &f" + Txt.num(stock) + "&7, up to &f" + max + " &7on the road",
			"&7" + CaravanRules.llamasFor(Math.max(1, goods), PetPerks.caravanCartCapacityBonus(player)) + " llama" + (CaravanRules.llamasFor(Math.max(1, goods), PetPerks.caravanCartCapacityBonus(player)) == 1 ? "" : "s") + ", " + (CaravanRules.GOODS_PER_LLAMA + PetPerks.caravanCartCapacityBonus(player)) + " goods each",
			"", "&aClick to type an amount"), () -> TextInput.askAmount(player, "&8Goods to load", String.valueOf(goods), amount -> {
			goods = (int) Math.min(amount, max);
			new CaravanMenu(player, settlement).withChoice(destination, goods).open();
		}));
		long pay = Caravans.estimate(settlement, goods, blocks);
		set(15, Icon.of(Items.LLAMA_SPAWN_EGG).name("&aSet off").lore(
			"&7" + goods + " goods to &f" + nameOf(destination),
			"&7About &6" + Txt.num(pay) + " &7(" + Taxes.rate(Taxes.Kind.CARAVAN) / 100.0 + "% toll), more with Cartographers",
			"&7and +10% for each escort (up to 3) within " + (int) CaravanRules.DELIVERY_RANGE + " blocks at the end.",
			"&7The llamas follow you and anyone who escorts.",
			"", goods < 1 ? "&cLoad at least one good" : "&aClick to start"), () -> {
			if (goods < 1) {
				return;
			}
			String problem = Caravans.start(player, settlement, destination, goods, true);
			if (problem != null) {
				Txt.send(player, "&c" + problem);
				refresh();
			} else {
				close();
			}
		});
		set(31, Icon.of(Items.SADDLE).name("&eEscorts").lore("&7Anyone can escort: stand near the caravan and type &f/caravan escort&7.",
			"&7Members of " + settlement.name + " already count."));
	}

	private CaravanMenu withChoice(String chosen, int amount) {
		this.destination = chosen;
		this.goods = amount;
		return this;
	}

	private void onTheRoad(Caravan out) {
		set(13, Icon.of(Items.LLAMA_SPAWN_EGG).name("&eYour caravan").lore(
			"&7To &f" + Caravans.destinationName(out),
			"&7" + out.goods + " goods, " + out.llamas + " llamas, " + out.escorts.size() + " escorts",
			"&7Walked &f" + Txt.num(Math.round(out.walked)) + " &7blocks",
			"&7At &f" + (int) out.x + " " + (int) out.y + " " + (int) out.z,
			"&8Use this board, or Morrow, with the llamas close by."));
		set(31, Icon.of(Items.BARRIER).name("&cCall it off").lore("&7The goods go back to the stockpile."), () ->
			Confirm.ask(player, "&4Call off the caravan?", Icon.of(Items.BARRIER).name("&cCall it off"), () -> {
				Caravans.abandon(out);
				open(player, settlement);
			}));
	}

	/** Morrow first, then every other settlement in the same dimension, nearest first. */
	private List<String> destinations() {
		List<String> list = new ArrayList<>();
		if (Caravans.destinationProblem(settlement, Caravan.FACTOR) == null) {
			list.add(Caravan.FACTOR);
		}
		Settlements.all().stream()
			.filter(other -> other != settlement && other.dimension.equals(settlement.dimension))
			.sorted(Comparator.comparingDouble(other -> other.center.distSqr(settlement.center)))
			.forEach(other -> list.add(other.id));
		if (list.isEmpty()) {
			list.add(Caravan.FACTOR);
		}
		return list;
	}

	private String nameOf(String id) {
		Settlement other = Settlements.byId(id);
		return other != null ? other.name : "Morrow, the Capitol Factor";
	}

	private double distanceTo(String id) {
		Settlement other = Settlements.byId(id);
		double x = other != null ? other.center.getX() : Caravans.capitolPoint().x;
		double z = other != null ? other.center.getZ() : Caravans.capitolPoint().z;
		return Math.hypot(x - settlement.center.getX(), z - settlement.center.getZ());
	}
}
