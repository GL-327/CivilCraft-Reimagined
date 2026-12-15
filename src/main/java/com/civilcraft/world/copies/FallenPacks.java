package com.civilcraft.world.copies;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.data.JsonStore;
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
 * Dying in a copy. The body is put back together at home with what it was wearing, and the pack stays where it fell for an hour.
 * Only its owner can pick it up. What is left after that fades with the body.
 */
public final class FallenPacks {
	static final long LASTS_MS = 60 * 60_000L;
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
		/** What each dead person was wearing, by slot name, until they wake. */
		Map<String, Map<String, String>> worn = new HashMap<>();
	}

	private static final JsonStore<Data> STORE = JsonStore.open("fallen_packs.json", Data.class, Data::new);
	private static final EquipmentSlot[] WORN = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
	private static final Map<String, Scene> SCENES = new HashMap<>();

	private FallenPacks() {
	}

	static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(server -> Tasks.every(20, FallenPacks::tick));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> SCENES.clear());
		ServerPlayerEvents.AFTER_RESPAWN.register((old, player, alive) -> {
			Map<String, String> worn = STORE.get().worn.remove(player.getStringUUID());
			if (worn == null) {
				return;
			}
			STORE.markDirty();
			worn.forEach((slot, text) -> {
				ItemStack stack = StackCodec.decode(text);
				EquipmentSlot to = EquipmentSlot.byName(slot);
				if (player.getItemBySlot(to).isEmpty()) {
					player.setItemSlot(to, stack);
				} else {
					player.getInventory().placeItemBackInInventory(stack, Prediction.SERVER_ONLY);
				}
			});
		});
	}

	/** Called as a player's things are about to fall out of them. In a copy they are taken out first, so nothing falls. */
	public static void dying(ServerPlayer player) {
		if (!(player.level() instanceof ServerLevel level) || Copies.of(level) == null || level.getGameRules().get(GameRules.KEEP_INVENTORY) || Runs.on(player)) {
			return;
		}
		Copy copy = Copies.of(level);
		Map<String, String> worn = new HashMap<>();
		for (EquipmentSlot slot : WORN) {
			ItemStack stack = player.getItemBySlot(slot);
			if (!stack.isEmpty()) {
				worn.put(slot.getName(), StackCodec.encode(stack));
				player.setItemSlot(slot, ItemStack.EMPTY);
			}
		}
		STORE.get().worn.put(player.getStringUUID(), worn);
		Pack pack = new Pack();
		for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
			ItemStack stack = player.getInventory().getItem(slot);
			if (!stack.isEmpty()) {
				pack.items.add(StackCodec.encode(stack));
				player.getInventory().setItem(slot, ItemStack.EMPTY);
			}
		}
		STORE.markDirty();
		if (pack.items.isEmpty()) {
			return;
		}
		pack.owner = player.getStringUUID();
		pack.name = player.getGameProfile().name();
		pack.copy = copy.number;
		BlockPos spot = Landing.around(level, player.blockPosition(), 12, pos -> true);
		if (spot == null) {
			// Over a drop with no bottom the pack would be out of reach for good, so it lands on the nearest ground, or by the tunnel when there is none.
			spot = Landing.near(level, player.getBlockX(), player.getBlockZ(), 48, pos -> true);
		}
		Vec3 at = Vec3.atBottomCenterOf(spot != null ? spot : CopyWorlds.stand(level, CopyWorlds.sites(copy).arrival().offset(0, 0, 4)));
		pack.x = at.x;
		pack.y = at.y;
		pack.z = at.z;
		pack.until = System.currentTimeMillis() + LASTS_MS;
		STORE.get().packs.put(pack.id, pack);
		Txt.send(player, "&7Your pack is still in copy " + copy.number + " at &f" + (int) pack.x + " " + (int) pack.y + " " + (int) pack.z + "&7. It fades in an hour.");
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
					Txt.send(owner, "&7Your pack in copy " + pack.copy + " has faded.");
				}
				continue;
			}
			ServerLevel level = CopyWorlds.isOpen(copy) ? CopyWorlds.level(copy) : null;
			boolean near = level != null && level.players().stream().anyMatch(player -> player.position().distanceToSqr(pack.x, pack.y, pack.z) < SHOW_RANGE * SHOW_RANGE);
			if (!near) {
				hide(pack.id);
			} else if (scene == null || scene.isEnded()) {
				Scene host = Scene.at(level, new Vec3(pack.x, pack.y, pack.z)).budget(SceneVfx.Kind.ESSENTIAL, 6);
				Dressing.floatingItem(host, new ItemStack(Items.BUNDLE), 0.9);
				Dressing.label(host, 1.7, Txt.of("&f" + pack.name + "'s pack"));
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
		if (!pack.owner.equals(player.getStringUUID())) {
			Txt.actionBar(player, "&7It belongs to " + pack.name + ".");
			return;
		}
		STORE.get().packs.remove(id);
		STORE.markDirty();
		hide(id);
		for (String text : pack.items) {
			player.getInventory().placeItemBackInInventory(StackCodec.decode(text), Prediction.SERVER_ONLY);
		}
		Sfx.play(player.level(), player.position(), SoundEvents.ARMOR_EQUIP_LEATHER.value(), 1f, 0.9f);
		Txt.actionBar(player, "&aYou have your pack back.");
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
