package com.civilcraft.echest;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.data.JsonStore;
import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.Menu;
import com.civilcraft.core.text.Txt;
import com.civilcraft.economy.auction.StackCodec;
import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.CustomItems;
import com.civilcraft.items.ItemData;
import com.civilcraft.items.Tooltips;
import com.civilcraft.stats.damage.DamageEvents;
import com.civilcraft.vfx.Beam;
import com.civilcraft.vfx.Billboard;
import com.civilcraft.world.capitol.Capitol;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A backpack that dropped on a death with no charges left. Its contents are kept here and the item on the ground only
 * points at them, so a pack of nine full pages costs one small item to send. Anyone may pick it up and right-click it to
 * take things out. Once it is empty it is used up.
 */
public final class BackpackDrops {
	public static final String ID = "dropped_backpack";

	private static final String TAG = "pack";
	private static final int BEAM_TICKS = 200;
	private static final int PURPLE = 0xB05CFF;
	private static final int PAGE = VirtualEchest.PAGE_SLOTS;

	public static class Pack {
		public UUID owner;
		public String ownerName = "";
		public List<String> items = new ArrayList<>();
		public @Nullable String entity;
	}

	static class State {
		Map<String, Pack> live = new HashMap<>();
	}

	private static final JsonStore<State> STORE = JsonStore.open("backpack_drops.json", State.class, State::new);
	/** The window each pack is open in. One at a time, so two people can never take the same things. */
	private static final Map<String, LootGui> OPEN = new HashMap<>();

	private BackpackDrops() {
	}

	static void init() {
		DamageEvents.PLAYER_KILLED.register((victim, killer, cause) -> died(victim, killer instanceof ServerPlayer by && by != victim));
		// A pack emptied while its item lay in an unloaded chunk goes when the chunk next loads.
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (entity instanceof ItemEntity item) {
				String id = idOf(item.getItem());
				if (id != null && !STORE.get().live.containsKey(id)) {
					item.discard();
				}
			}
		});
		Tooltips.addSection(51, (stack, item, viewer, out) -> {
			if (!item.id().equals(ID)) {
				return;
			}
			String id = idOf(stack);
			Pack pack = id == null ? null : STORE.get().live.get(id);
			if (pack == null) {
				out.add(Txt.of("&8Empty, already looted"));
				return;
			}
			out.add(Txt.of("&7Dropped by &f" + pack.ownerName));
			out.add(Txt.of("&7Holds &f" + pack.items.size() + " &7stacks"));
		});
	}

	public static ItemStack stack(String id) {
		ItemStack stack = CustomItems.stack(ID, 1);
		ItemData.editExtra(stack, tag -> tag.putString(TAG, id));
		return stack;
	}

	public static @Nullable String idOf(ItemStack stack) {
		return ID.equals(CustomItems.idOf(stack)) ? ItemData.of(stack).extra().getString(TAG).orElse(null) : null;
	}

	private static void died(ServerPlayer victim, boolean byPlayer) {
		ServerLevel level = victim.level();
		if (Capitol.contains(level, victim.blockPosition())) {
			return;
		}
		UUID owner = victim.getUUID();
		long now = System.currentTimeMillis();
		BackpackCharges.State charges = VirtualEchest.charges(owner);
		int spent = BackpackCharges.die(charges, byPlayer, now);
		VirtualEchest.markDirty(owner);
		if (spent > 0) {
			int left = BackpackCharges.charges(charges, now);
			String back = byPlayer ? "a player kill costs " + spent + ", back in " + Txt.time(BackpackCharges.CHARGE_MILLIS / 2000) + " each"
				: "one comes back every " + Txt.time(BackpackCharges.CHARGE_MILLIS / 1000);
			Txt.send(victim, "&5Backpack &7held. Charges " + (left > 0 ? "&f" : "&c") + left + "&7/" + BackpackCharges.MAX + ", " + back + ".");
			if (left == 0) {
				Txt.send(victim, "&cNo charges left: &7if you die again before one comes back, your backpack drops.");
			}
			return;
		}
		List<ItemStack> items = VirtualEchest.takeAll(owner);
		if (items.isEmpty()) {
			Txt.send(victim, "&5Backpack &7had no charges left, but it was empty, so nothing dropped.");
			return;
		}
		Pack pack = new Pack();
		pack.owner = owner;
		pack.ownerName = victim.getPlainTextName();
		for (ItemStack item : items) {
			pack.items.add(StackCodec.encode(item));
		}
		String id = UUID.randomUUID().toString();
		STORE.get().live.put(id, pack);
		STORE.markDirty();
		Vec3 at = victim.position();
		if (at.y < level.getMinY()) {
			level = Tasks.server().overworld();
			BlockPos centre = Capitol.center();
			at = new Vec3(centre.getX() + 0.5, level.getHeight(Heightmap.Types.MOTION_BLOCKING, centre.getX(), centre.getZ()) + 1, centre.getZ() + 0.5);
		}
		drop(level, at, id, pack);
		Txt.send(victim, "&5Backpack &cdropped. &7With no charges left its link to your file broke. It lies where you died with &f"
			+ items.size() + " &7stacks, for anyone to loot.");
	}

	private static void drop(ServerLevel level, Vec3 at, String id, Pack pack) {
		ItemEntity item = new ItemEntity(level, at.x, at.y, at.z, stack(id));
		item.setPermanentlyInvulnerable(true);
		item.setUnlimitedLifetime();
		item.setGlowingTag(true);
		level.addFreshEntity(item);
		pack.entity = item.getStringUUID();
		STORE.markDirty();
		Beam.sky(level, at, BEAM_TICKS, PURPLE);
		Billboard label = Billboard.create(level, at.add(0, 1.1, 0), 0, List.of(Txt.of("&5" + pack.ownerName + "'s Backpack"),
			Txt.of("&7" + pack.items.size() + " stacks"))).facesViewer(true);
		label.scene().every(20, () -> {
			if (item.isRemoved() || !STORE.get().live.containsKey(id)) {
				label.stop();
			}
		});
	}

	/** The right-click of a dropped backpack: opens it to take things out. */
	public static boolean use(AbilityUse use) {
		ServerPlayer player = use.player();
		String id = idOf(use.stack());
		if (id == null || !STORE.get().live.containsKey(id)) {
			Txt.send(player, "&7This backpack is empty. Someone already looted it.");
			use.stack().shrink(1);
			return false;
		}
		LootGui open = OPEN.get(id);
		if (open != null && open.viewer() != player) {
			Txt.send(player, "&cSomeone else has this backpack open.");
			return false;
		}
		new LootGui(player, id, 0).open();
		return true;
	}

	private static final class LootGui extends Menu {
		private final String id;
		private final int page;
		private final List<ItemStack> items = new ArrayList<>();
		private final SimpleContainer container = new SimpleContainer(PAGE);
		private boolean saved;

		LootGui(ServerPlayer viewer, String id, int page) {
			super(viewer, "&8" + STORE.get().live.get(id).ownerName + "'s backpack", 6);
			this.id = id;
			for (String encoded : STORE.get().live.get(id).items) {
				ItemStack stack = StackCodec.decode(encoded);
				if (!stack.isEmpty()) {
					items.add(stack);
				}
			}
			this.page = Math.clamp(page, 0, Math.max(0, pages() - 1));
			for (int i = 0; i < PAGE && this.page * PAGE + i < items.size(); i++) {
				container.setItem(i, items.get(this.page * PAGE + i));
			}
			OPEN.put(id, this);
		}

		ServerPlayer viewer() {
			return player;
		}

		private int pages() {
			return Math.max(1, (items.size() + PAGE - 1) / PAGE);
		}

		@Override
		protected boolean framed() {
			return false;
		}

		@Override
		protected void draw() {
			int pages = pages();
			if (page > 0) {
				set(3, Icon.of(Items.ARROW).name("&aPage " + page), () -> turn(page - 1));
			}
			set(4, Icon.of(Items.BUNDLE).name("&5Page " + (page + 1) + "/" + pages).lore("&7Take what you want.", "&7Nothing can be put back in."));
			if (page + 1 < pages) {
				set(5, Icon.of(Items.ARROW).name("&aPage " + (page + 2)), () -> turn(page + 1));
			}
			for (int i = 0; i < PAGE; i++) {
				setSlot(9 + i, new Slot(container, i, 0, 0, Slot.Section.CONTAINER) {
					@Override
					public boolean mayPlace(ItemStack stack) {
						return false;
					}
				});
			}
		}

		private void turn(int to) {
			save();
			if (STORE.get().live.containsKey(id)) {
				new LootGui(player, id, to).open();
			}
		}

		/** Writes back what is left. An emptied pack is gone, and so is the item the looter holds for it. */
		private void save() {
			if (saved) {
				return;
			}
			saved = true;
			for (int i = 0; i < PAGE; i++) {
				int at = page * PAGE + i;
				if (at < items.size()) {
					items.set(at, container.getItem(i));
				}
			}
			Pack pack = STORE.get().live.get(id);
			if (pack == null) {
				return;
			}
			pack.items.clear();
			for (ItemStack stack : items) {
				if (!stack.isEmpty()) {
					pack.items.add(StackCodec.encode(stack));
				}
			}
			if (pack.items.isEmpty()) {
				STORE.get().live.remove(id);
				for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
					if (id.equals(idOf(player.getInventory().getItem(slot)))) {
						player.getInventory().setItem(slot, ItemStack.EMPTY);
					}
				}
				Txt.send(player, "&7The backpack is empty and falls apart.");
			}
			STORE.markDirty();
		}

		@Override
		public void onRemoved() {
			save();
			OPEN.remove(id, this);
			super.onRemoved();
		}
	}
}
