package com.civilcraft.echest;

import com.civilcraft.core.gui.Confirm;
import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.MainMenu;
import com.civilcraft.core.gui.Menu;
import com.civilcraft.core.player.ProfileKey;
import com.civilcraft.core.Tasks;
import com.civilcraft.core.admin.see.SeeViews;
import com.civilcraft.core.player.Profiles;
import com.civilcraft.core.text.Txt;
import com.civilcraft.economy.Coins;
import com.civilcraft.economy.Reason;
import com.civilcraft.economy.auction.StackCodec;
import com.civilcraft.vfx.Sfx;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * The backpack ({@code /backpack}, {@code /bp}): a locker indexed to the player's file, 9 pages of 45 slots kept in the
 * profile through {@link StackCodec}. Page 1 is free and pages 2 to 9 are bought from the top row. Its link to the file
 * holds through {@link BackpackCharges#MAX} deaths; past that the next death drops it (see {@link BackpackDrops}).
 */
public final class VirtualEchest {
	public static final int MAX_PAGES = 9;
	public static final int PAGE_SLOTS = 45;
	public static final long[] PAGE_COSTS = {0, 15_000, 40_000, 100_000, 250_000, 500_000, 1_000_000, 2_000_000, 4_000_000};

	public static final class Data {
		public int unlockedPages = 1;
		/** Page index (0..8) -> slot index (0..44) -> StackCodec JSON. */
		public Map<Integer, Map<Integer, String>> pages = new HashMap<>();
		public BackpackCharges.State charges = new BackpackCharges.State();
	}

	private static final ProfileKey<Data> KEY = ProfileKey.of("virtual_echest", Data.class, Data::new);

	/**
	 * The pages somebody has open, by owner. A page is loaded into one container however many people look at it, so the
	 * owner and an admin viewing the same page act on the same stacks and nothing can be copied between two views.
	 */
	private static final Map<UUID, Map<Integer, Live>> LIVE = new HashMap<>();

	private static final class Live {
		final SimpleContainer container = new SimpleContainer(PAGE_SLOTS);
		final List<EchestGui> guis = new ArrayList<>();
		boolean loaded;
		int viewers;
	}

	private VirtualEchest() {
	}

	private static Live acquire(UUID owner, int page) {
		Live live = LIVE.computeIfAbsent(owner, id -> new HashMap<>()).computeIfAbsent(page, p -> new Live());
		live.viewers++;
		return live;
	}

	public static BackpackCharges.State charges(UUID owner) {
		Data data = Profiles.of(owner).get(KEY);
		if (data.charges == null) {
			data.charges = new BackpackCharges.State();
		}
		return data.charges;
	}

	public static void markDirty(UUID owner) {
		Profiles.of(owner).markDirty();
	}

	/**
	 * Empties every page and returns what was on them, for the backpack that drops on a death. Every open window on
	 * the pages is closed first, which writes it back, so nothing is left in a window to be taken twice.
	 */
	public static List<ItemStack> takeAll(UUID owner) {
		Map<Integer, Live> open = LIVE.get(owner);
		if (open != null) {
			for (Live live : List.copyOf(open.values())) {
				for (EchestGui gui : List.copyOf(live.guis)) {
					gui.close();
				}
			}
		}
		Data data = Profiles.of(owner).get(KEY);
		List<ItemStack> out = new ArrayList<>();
		for (int page = 0; page < MAX_PAGES; page++) {
			Map<Integer, String> stored = data.pages.get(page);
			if (stored == null) {
				continue;
			}
			for (String encoded : stored.values()) {
				ItemStack stack = encoded == null || encoded.isEmpty() ? ItemStack.EMPTY : StackCodec.decode(encoded);
				if (!stack.isEmpty()) {
					out.add(stack);
				}
			}
		}
		data.pages.clear();
		Profiles.of(owner).markDirty();
		return out;
	}

	/** Closes the windows of admins that are looking at this player's pages, for when the player logs out. */
	public static void closeAdminViews(UUID owner) {
		Map<Integer, Live> pages = LIVE.get(owner);
		if (pages == null) {
			return;
		}
		for (Live live : List.copyOf(pages.values())) {
			for (EchestGui gui : List.copyOf(live.guis)) {
				if (!gui.own) {
					gui.close();
				}
			}
		}
	}

	private static void release(UUID owner, int page) {
		Map<Integer, Live> pages = LIVE.get(owner);
		Live live = pages == null ? null : pages.get(page);
		if (live != null && --live.viewers <= 0) {
			pages.remove(page);
			if (pages.isEmpty()) {
				LIVE.remove(owner);
			}
		}
	}

	public static void init() {
		SeeViews.init();
		BackpackDrops.init();
		MainMenu.add(13, Icon.of(Items.BUNDLE).name("&5Backpack &7(/backpack)")
			.lore("&7Up to 9 pages of storage, linked to", "&7your file. It holds through " + BackpackCharges.MAX + " deaths,", "&7then the next one drops it."),
			player -> open(player, 0));
		CommandRegistrationCallback.EVENT.register((dispatcher, buildContext, selection) -> {
			for (String cmd : new String[] {"backpack", "bp", "echest"}) {
				dispatcher.register(Commands.literal(cmd).executes(ctx -> {
					open(ctx.getSource().getPlayerOrException(), 0);
					return 1;
				}).then(SeeViews.echestSee()).then(SeeViews.vanillaSee()));
			}
		});
	}

	public static void open(ServerPlayer player, int page) {
		openFor(player, player, page);
	}

	/** Shows {@code owner}'s pages to {@code viewer}, who edits the same stacks the owner does. Admin tools use this. */
	public static void openFor(ServerPlayer viewer, ServerPlayer owner, int page) {
		if (viewer == owner && com.civilcraft.world.copies.CopyStorage.refuse(viewer)) {
			return;
		}
		Data data = Profiles.of(owner.getUUID()).get(KEY);
		int safePage = Math.clamp(page, 0, Math.max(0, data.unlockedPages - 1));
		new EchestGui(viewer, owner.getUUID(), owner.getPlainTextName(), safePage).open();
	}

	public static long pageCost(int pageIndex) {
		return pageIndex >= 0 && pageIndex < PAGE_COSTS.length ? PAGE_COSTS[pageIndex] : Long.MAX_VALUE;
	}

	private static final class EchestGui extends Menu {
		private final int page;
		private final UUID owner;
		private final boolean own;
		private Live live;
		private SimpleContainer container;
		private boolean saved;
		private boolean released;

		EchestGui(ServerPlayer viewer, UUID owner, String ownerName, int page) {
			super(viewer, owner.equals(viewer.getUUID()) ? "&8Backpack page " + (page + 1) + "/" + MAX_PAGES
				: "&8" + ownerName + "'s backpack " + (page + 1) + "/" + MAX_PAGES, 6);
			this.page = page;
			this.owner = owner;
			this.own = owner.equals(viewer.getUUID());
			attach();
		}

		private void attach() {
			live = acquire(owner, page);
			container = live.container;
			live.guis.add(this);
		}

		/** The back button of a question reopens this same window. By then the page is written and let go of, so it is taken up again. */
		@Override
		public boolean open() {
			if (released) {
				released = false;
				saved = false;
				attach();
			}
			return super.open();
		}

		/** Every slot below the page row is storage, so the panel is all slots. */
		@Override
		protected boolean framed() {
			return false;
		}

		private void loadOnce() {
			if (live.loaded) {
				return;
			}
			live.loaded = true;
			Data data = Profiles.of(owner).get(KEY);
			Map<Integer, String> stored = data.pages.get(page);
			if (stored == null) {
				return;
			}
			for (Map.Entry<Integer, String> e : stored.entrySet()) {
				int idx = e.getKey();
				if (idx >= 0 && idx < PAGE_SLOTS && e.getValue() != null && !e.getValue().isEmpty()) {
					ItemStack stack = StackCodec.decode(e.getValue());
					if (!stack.isEmpty()) {
						container.setItem(idx, stack);
					}
				}
			}
		}

		private void savePage() {
			if (saved) {
				return;
			}
			saved = true;
			Data data = Profiles.of(owner).get(KEY);
			Map<Integer, String> out = new HashMap<>();
			for (int i = 0; i < PAGE_SLOTS; i++) {
				ItemStack stack = container.getItem(i);
				if (!stack.isEmpty()) {
					out.put(i, StackCodec.encode(stack));
				}
			}
			if (out.isEmpty()) {
				data.pages.remove(page);
			} else {
				data.pages.put(page, out);
			}
			Profiles.of(owner).markDirty();
		}

		@Override
		protected void draw() {
			loadOnce();
			Data data = Profiles.of(owner).get(KEY);
			// Top row (0..8): Page selectors & unlock buttons
			for (int i = 0; i < MAX_PAGES; i++) {
				int idx = i;
				boolean unlocked = i < data.unlockedPages;
				if (unlocked) {
					int used = countUsed(data, i);
					Icon icon = Icon.of(i == page ? Items.BUNDLE : Items.CHEST)
						.name((i == page ? "&d&l" : "&a") + "Page " + (i + 1) + (i == page ? " &7(Open)" : ""))
						.lore("&7Stored: &f" + used + "&7/" + PAGE_SLOTS, chargeLine(), "", i == page ? "&7Currently open" : "&aClick to switch");
					if (i == page) {
						icon.glint();
					}
					set(i, icon, () -> {
						if (idx != page) {
							savePage();
							if (own) {
								VirtualEchest.open(player, idx);
							} else {
								ServerPlayer target = Tasks.server().getPlayerList().getPlayer(owner);
								if (target != null) {
									VirtualEchest.openFor(player, target, idx);
								}
							}
						}
					});
				} else if (i == data.unlockedPages && own) {
					long cost = pageCost(i);
					Icon icon = Icon.of(Items.GOLD_INGOT).name("&eUnlock Page " + (i + 1))
						.lore("&7Adds 45 backpack slots.", "&7Cost: &6" + Txt.num(cost) + " coins", "", "&aClick to unlock");
					set(i, icon, () -> {
						savePage();
						Confirm.ask(player, "&8Unlock backpack page " + (idx + 1) + "?",
							Icon.of(Items.BUNDLE).name("&dUnlock Page " + (idx + 1)).lore("&7Cost: &6" + Txt.num(cost) + " coins"),
							() -> {
								Data d = Profiles.of(player).get(KEY);
								if (d.unlockedPages != idx) {
									VirtualEchest.open(player, page);
									return;
								}
								if (!Coins.take(player.getUUID(), cost, Reason.SHOP_PURCHASE, "Backpack page " + (idx + 1))) {
									Txt.send(player, "&cYou need &6" + Txt.num(cost) + " coins &cin your purse.");
									VirtualEchest.open(player, page);
									return;
								}
								d.unlockedPages = idx + 1;
								Profiles.of(player).markDirty();
								Sfx.play(player.level(), player.position(), SoundEvents.PLAYER_LEVELUP, 0.8f, 1.3f);
								Txt.send(player, "&dUnlocked backpack page " + (idx + 1) + "!");
								VirtualEchest.open(player, idx);
							});
					});
				} else {
					set(i, Icon.gui("locked").name("&8Page " + (i + 1) + " (Locked)")
						.lore(own ? "&7Unlock Page " + (data.unlockedPages + 1) + " first." : "&7The owner has not unlocked it."));
				}
			}
			// Rows 1..5 (slots 9..53): Real interactive storage slots
			for (int i = 0; i < PAGE_SLOTS; i++) {
				setSlot(9 + i, new Slot(container, i, 0, 0, Slot.Section.CONTAINER));
			}
		}

		/** How many deaths the backpack still holds through, and when the next charge comes back. */
		private String chargeLine() {
			long now = System.currentTimeMillis();
			BackpackCharges.State state = charges(owner);
			int left = BackpackCharges.charges(state, now);
			long next = BackpackCharges.nextIn(state, now);
			return "&7Charges: " + (left > 0 ? "&f" : "&c") + left + "&7/" + BackpackCharges.MAX
				+ (next > 0 ? " &8(next in " + Txt.time(Math.max(1, next / 1000)) + ")" : "");
		}

		private int countUsed(Data data, int pageIdx) {
			if (pageIdx == page) {
				int n = 0;
				for (int i = 0; i < PAGE_SLOTS; i++) {
					if (!container.getItem(i).isEmpty()) {
						n++;
					}
				}
				return n;
			}
			Map<Integer, String> m = data.pages.get(pageIdx);
			return m == null ? 0 : m.size();
		}

		@Override
		public void onRemoved() {
			savePage();
			if (!released) {
				released = true;
				live.guis.remove(this);
				release(owner, page);
			}
			super.onRemoved();
		}
	}
}
