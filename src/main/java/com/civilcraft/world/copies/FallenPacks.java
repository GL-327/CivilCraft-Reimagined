package com.civilcraft.world.copies;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.data.JsonStore;
import com.civilcraft.core.Perms;
import com.civilcraft.core.text.Txt;
import com.civilcraft.economy.auction.StackCodec;
import com.civilcraft.vfx.Clickable;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.SceneVfx;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.world.station.Dressing;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Prediction;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.Vec3;

/**
 * Dying in a copy. The body wakes at the copy's way in with nothing on it and everything it carried, armour included, stays where it
 * fell as a grave. Only its owner and admins can open it. It lasts six hours, through restarts, and the map pins it until it is empty.
 */
public final class FallenPacks {
	static final long LASTS_MS = 6 * 60 * 60_000L;
	private static final int SHOW_RANGE = 90;

	static final class Pack {
		String id = UUID.randomUUID().toString();
		String owner;
		String name;
		String copy;
		double x;
		double y;
		double z;
		long until;
		List<String> items = new ArrayList<>();
	}

	static final class Data {
		Map<String, Pack> packs = new LinkedHashMap<>();
	}

	private static final JsonStore<Data> STORE = JsonStore.open("fallen_packs.json", Data.class, Data::new);
	private static final EquipmentSlot[] WORN = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.OFFHAND};
	private static final Map<String, Scene> SCENES = new HashMap<>();

	private FallenPacks() {
	}

	static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(server -> Tasks.every(20, FallenPacks::tick));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> SCENES.clear());
		ServerPlayerEvents.AFTER_RESPAWN.register((old, player, alive) -> {
			Copy copy = alive || !(old.level() instanceof ServerLevel level) ? null : Copies.of(level);
			if (copy == null) {
				return;
			}
			// Not at their bed or the world spawn: a death in a copy starts that copy over.
			Trips.restart(player, copy);
			Tasks.later(60, () -> remind(player, copy));
		});
	}

	private static void remind(ServerPlayer player, Copy copy) {
		Pack latest = null;
		for (Pack pack : STORE.get().packs.values()) {
			if (pack.owner.equals(player.getStringUUID()) && pack.copy.equals(copy.number)) {
				latest = pack;
			}
		}
		if (latest != null) {
			Txt.send(player, "&7Your grave is in copy " + copy.number + " at &f" + (int) latest.x + " " + (int) latest.y + " " + (int) latest.z
				+ "&7. It is pinned on your map. Only you can open it and it lasts six hours.");
		}
	}

	/** Called as a player's things are about to fall out of them. In a copy they are taken out first, so nothing falls. */
	public static void dying(ServerPlayer player) {
		if (!(player.level() instanceof ServerLevel level) || Copies.of(level) == null || level.getGameRules().get(GameRules.KEEP_INVENTORY) || Runs.on(player)) {
			return;
		}
		List<ItemStack> stacks = new ArrayList<>();
		for (EquipmentSlot slot : WORN) {
			ItemStack stack = player.getItemBySlot(slot);
			if (!stack.isEmpty()) {
				stacks.add(stack);
				player.setItemSlot(slot, ItemStack.EMPTY);
			}
		}
		for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
			ItemStack stack = player.getInventory().getItem(slot);
			if (!stack.isEmpty()) {
				stacks.add(stack);
				player.getInventory().setItem(slot, ItemStack.EMPTY);
			}
		}
		bury(player, level, player.position(), stacks);
	}

	/** Whether this player is on a run, whose deaths keep the run's own rules. */
	public static boolean onRun(ServerPlayer player) {
		return Runs.on(player);
	}

	/** Leaves these things in a grave in the copy near where the player fell. False when the world is not a copy or there is nothing. */
	public static boolean bury(ServerPlayer player, ServerLevel level, Vec3 fell, List<ItemStack> stacks) {
		Copy copy = Copies.of(level);
		if (copy == null || stacks.isEmpty()) {
			return false;
		}
		Pack pack = new Pack();
		stacks.forEach(stack -> pack.items.add(StackCodec.encode(stack)));
		pack.owner = player.getStringUUID();
		pack.name = player.getGameProfile().name();
		pack.copy = copy.number;
		BlockPos where = BlockPos.containing(fell);
		BlockPos spot = Landing.around(level, where, 12, pos -> true);
		if (spot == null) {
			// Over a drop with no bottom the pack would be out of reach for good, so it lands on the nearest ground, or by the tunnel when there is none.
			spot = Landing.near(level, where.getX(), where.getZ(), 48, pos -> true);
		}
		Vec3 at = Vec3.atBottomCenterOf(spot != null ? spot : CopyWorlds.stand(level, CopyWorlds.sites(copy).arrival().offset(0, 0, 4)));
		pack.x = at.x;
		pack.y = at.y;
		pack.z = at.z;
		pack.until = System.currentTimeMillis() + LASTS_MS;
		STORE.get().packs.put(pack.id, pack);
		STORE.markDirty();
		return true;
	}

	private static void tick() {
		long now = System.currentTimeMillis();
		for (Iterator<Pack> it = STORE.get().packs.values().iterator(); it.hasNext(); ) {
			Pack pack = it.next();
			Copy copy = Copies.byNumber(pack.copy);
			Scene scene = SCENES.get(pack.id);
			if (now > pack.until || copy == null) {
				it.remove();
				STORE.markDirty();
				hide(pack.id);
				ServerPlayer owner = Tasks.server().getPlayerList().getPlayer(UUID.fromString(pack.owner));
				if (owner != null) {
					Txt.send(owner, "&7Your grave in copy " + pack.copy + " has faded.");
				}
				continue;
			}
			ServerLevel level = CopyWorlds.isOpen(copy) ? CopyWorlds.level(copy) : null;
			boolean near = level != null && level.players().stream().anyMatch(player -> player.position().distanceToSqr(pack.x, pack.y, pack.z) < SHOW_RANGE * SHOW_RANGE);
			if (!near) {
				hide(pack.id);
			} else if (scene == null || scene.isEnded()) {
				Scene host = Scene.at(level, new Vec3(pack.x, pack.y, pack.z)).budget(SceneVfx.Kind.ESSENTIAL, 6);
				Dressing.floatingItem(host, new ItemStack(Items.SKELETON_SKULL), 0.9);
				Dressing.label(host, 1.7, Txt.of("&f" + pack.name + "'s grave"));
				Clickable.attach(host, 1.4f, 1.6f, (player, attack) -> open(player, pack.id));
				SCENES.put(pack.id, host.start());
			}
		}
	}

	private static void hide(String id) {
		Scene scene = SCENES.remove(id);
		if (scene != null) {
			scene.stop();
		}
	}

	private static void open(ServerPlayer player, String id) {
		Pack pack = STORE.get().packs.get(id);
		if (pack == null) {
			return;
		}
		if (!pack.owner.equals(player.getStringUUID()) && !Perms.isAdmin(player)) {
			Txt.actionBar(player, "&7This grave belongs to " + pack.name + ".");
			return;
		}
		STORE.get().packs.remove(id);
		STORE.markDirty();
		hide(id);
		for (String text : pack.items) {
			player.getInventory().placeItemBackInInventory(StackCodec.decode(text), Prediction.SERVER_ONLY);
		}
		Sfx.play(player.level(), player.position(), SoundEvents.ARMOR_EQUIP_LEATHER.value(), 1f, 0.9f);
		Txt.actionBar(player, "&aYou have taken what was in the grave.");
	}

	/** Picks up every pack of this person's in the copy they are in, wherever it lies. */
	static void openAll(ServerPlayer player) {
		Copy copy = Copies.of(player.level());
		STORE.get().packs.values().stream().filter(pack -> copy != null && pack.copy.equals(copy.number) && pack.owner.equals(player.getStringUUID())).map(pack -> pack.id).toList()
			.forEach(id -> open(player, id));
	}

	/** Where this person's packs lie in the copy they are in, for the map. */
	public static List<Vec3> of(ServerPlayer player) {
		Copy copy = Copies.of(player.level());
		return copy == null ? List.of() : STORE.get().packs.values().stream()
			.filter(pack -> pack.owner.equals(player.getStringUUID()) && pack.copy.equals(copy.number)).map(pack -> new Vec3(pack.x, pack.y, pack.z)).toList();
	}
}
