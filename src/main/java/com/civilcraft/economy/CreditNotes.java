package com.civilcraft.economy;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.config.Config;
import com.civilcraft.core.data.JsonStore;
import com.civilcraft.core.gui.Confirm;
import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.text.Txt;
import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.CustomItems;
import com.civilcraft.items.ItemData;
import com.civilcraft.items.Tooltips;
import com.civilcraft.vfx.Beam;
import com.civilcraft.vfx.Billboard;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Coins in item form. A note is only a claim ticket: the amount, the issuer and the expiry live in the live-notes
 * store under the note's id, and the stack carries nothing but that id. Redeeming deletes the id first, so a copy of
 * the stack (creative, a dupe glitch, a stale item frame) is worthless after the first redemption.
 *
 * <p>The coins of every live note sit in the {@code credit_notes} treasury account. They stay inside
 * {@link Ledger#supply()}, and only an expired note or the fee of a stranger's redemption destroys any.
 */
public final class CreditNotes {
	public static final String ID = "credit_note";

	private static final String TAG = "note";
	private static final int SWEEP_TICKS = 100;
	private static final int BEAM_TICKS = 200;
	private static final int GOLD = 0xFFD24A;

	public static class Note {
		public long amount;
		public UUID issuer;
		public String issuerName;
		/** Millisecond time the note stops being worth anything, or 0 for a note that never expires. */
		public long expires;
		/** The dropped item entity of a death note, so it can be removed when the note expires. */
		public @Nullable String entity;
	}

	static class State {
		Map<String, Note> live = new HashMap<>();
	}

	public enum Status {
		PAID, WORTHLESS, PURSE_FULL
	}

	public record Redemption(Status status, long paid, long fee) {
	}

	private static final JsonStore<State> STORE = JsonStore.open("credit_notes.json", State.class, State::new);
	private static final Treasury ESCROW = Treasury.account("credit_notes");

	private CreditNotes() {
	}

	public static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(server -> Tasks.every(SWEEP_TICKS, CreditNotes::sweep));
		// A note that expired while its chunk was unloaded could not be removed then; it goes when the chunk next loads.
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (entity instanceof ItemEntity item) {
				String id = idOf(item.getItem());
				if (id != null && !STORE.get().live.containsKey(id)) {
					item.discard();
				}
			}
		});
		Tooltips.addSection(50, (stack, item, viewer, out) -> {
			if (!item.id().equals(ID)) {
				return;
			}
			String id = idOf(stack);
			Note note = id == null ? null : find(id);
			if (note == null || isExpired(note, System.currentTimeMillis())) {
				out.add(Txt.of("&cWorthless: already redeemed or expired"));
				return;
			}
			out.add(Txt.of("&7Value &6" + Txt.num(note.amount) + " coins"));
			out.add(Txt.of("&7Issued by &f" + note.issuerName));
			if (note.expires > 0) {
				out.add(Txt.of("&7Expires in &f" + Txt.time(Math.max(0, (note.expires - System.currentTimeMillis()) / 1000))));
			}
		});
	}

	/** Moves coins from the issuer's purse into escrow and returns the new note's id; null if the purse is short. */
	public static @Nullable String issue(UUID issuer, String issuerName, long amount, Reason reason, String memo, long expires) {
		if (amount <= 0 || !ESCROW.collectFrom(issuer, amount, reason, memo)) {
			return null;
		}
		Note note = new Note();
		note.amount = amount;
		note.issuer = issuer;
		note.issuerName = issuerName;
		note.expires = expires;
		String id = UUID.randomUUID().toString();
		STORE.get().live.put(id, note);
		STORE.markDirty();
		return id;
	}

	public static @Nullable Note find(String id) {
		return STORE.get().live.get(id);
	}

	/** The fee a redeemer pays: nothing on their own note. */
	public static long fee(Note note, UUID redeemer) {
		return note.issuer.equals(redeemer) ? 0 : note.amount * Config.get().noteFeePercent / 100;
	}

	/** Deletes the note and pays the redeemer. A worthless id pays nothing; a purse that cannot hold the coins leaves the note alive. */
	public static Redemption redeem(String id, UUID redeemer, long now) {
		Note note = find(id);
		if (note == null || isExpired(note, now)) {
			return new Redemption(Status.WORTHLESS, 0, 0);
		}
		long fee = fee(note, redeemer);
		// Gone before the coins move, so nothing that happens after this line can pay the same note twice.
		STORE.get().live.remove(id);
		if (!ESCROW.payTo(redeemer, note.amount - fee, Reason.OTHER, "credit note")) {
			STORE.get().live.put(id, note);
			return new Redemption(Status.PURSE_FULL, 0, 0);
		}
		if (fee > 0) {
			ESCROW.take(fee, Reason.DEATH, "credit note fee");
		}
		STORE.markDirty();
		return new Redemption(Status.PAID, note.amount - fee, fee);
	}

	/** Destroys the coins of every note past its expiry and returns those notes. */
	public static List<Note> expire(long now) {
		List<Note> gone = new ArrayList<>();
		Iterator<Note> it = STORE.get().live.values().iterator();
		while (it.hasNext()) {
			Note note = it.next();
			if (isExpired(note, now) && ESCROW.take(note.amount, Reason.DEATH, "credit note expired")) {
				it.remove();
				gone.add(note);
			}
		}
		if (!gone.isEmpty()) {
			STORE.markDirty();
		}
		return gone;
	}

	/** Coins held by live notes; always equal to the escrow account. */
	public static long held() {
		return ESCROW.balance();
	}

	public static long liveTotal() {
		return STORE.get().live.values().stream().mapToLong(note -> note.amount).sum();
	}

	public static ItemStack stack(String id) {
		ItemStack stack = CustomItems.stack(ID, 1);
		ItemData.editExtra(stack, tag -> tag.putString(TAG, id));
		return stack;
	}

	public static @Nullable String idOf(ItemStack stack) {
		return ID.equals(CustomItems.idOf(stack)) ? ItemData.of(stack).extra().getString(TAG).orElse(null) : null;
	}

	/** Puts a note on the ground that survives fire, lava and blasts, marked with a short beam and a label. */
	public static void drop(ServerLevel level, Vec3 pos, String id) {
		Note note = find(id);
		if (note == null) {
			return;
		}
		ItemEntity item = new ItemEntity(level, pos.x, pos.y, pos.z, stack(id));
		item.setPermanentlyInvulnerable(true);
		item.setUnlimitedLifetime();
		item.setGlowingTag(true);
		level.addFreshEntity(item);
		note.entity = item.getStringUUID();
		STORE.markDirty();

		Beam.sky(level, pos, BEAM_TICKS, GOLD);
		Billboard label = Billboard.create(level, pos.add(0, 1.1, 0), 0, List.of(Txt.of("&6" + Txt.num(note.amount) + " coins"), Txt.of("&7" + note.issuerName + "'s Credit Note")))
			.facesViewer(true);
		label.scene().every(20, () -> {
			if (item.isRemoved() || find(id) == null) {
				label.stop();
			}
		});
	}

	/** The right-click of a note: ask first, redeem on yes. */
	public static boolean use(AbilityUse use) {
		ServerPlayer player = use.player();
		String id = idOf(use.stack());
		Note note = id == null ? null : find(id);
		if (note == null || isExpired(note, System.currentTimeMillis())) {
			Txt.send(player, "&cThis Credit Note is worthless: it was already redeemed or has expired.");
			return false;
		}
		long fee = fee(note, player.getUUID());
		Confirm.ask(player, "&8Redeem Credit Note", Icon.of(Items.PAPER).name("&6" + Txt.num(note.amount) + " coins")
			.lore("&7Issued by &f" + note.issuerName, fee > 0 ? "&7Fee for a stranger's note: &c" + Txt.num(fee) : "&aYour own note: no fee"),
			() -> redeemHeld(player, id));
		return true;
	}

	private static void redeemHeld(ServerPlayer player, String id) {
		ItemStack held = player.getMainHandItem();
		if (!id.equals(idOf(held))) {
			Txt.send(player, "&cHold the note to redeem it.");
			return;
		}
		Redemption result = redeem(id, player.getUUID(), System.currentTimeMillis());
		switch (result.status()) {
			case PAID -> {
				held.shrink(1);
				Txt.send(player, "&aRedeemed &6" + Txt.num(result.paid()) + " &acoins" + (result.fee() > 0 ? " &7(fee " + Txt.num(result.fee()) + ")" : "") + ".");
			}
			case PURSE_FULL -> Txt.send(player, "&cYour purse cannot hold that many coins. Deposit some first.");
			case WORTHLESS -> Txt.send(player, "&cThis Credit Note is worthless: it was already redeemed or has expired.");
		}
	}

	private static void sweep() {
		for (Note note : expire(System.currentTimeMillis())) {
			if (note.entity == null) {
				continue;
			}
			UUID entity = UUID.fromString(note.entity);
			for (ServerLevel level : Tasks.server().getAllLevels()) {
				Entity found = level.getEntity(entity);
				if (found != null) {
					found.discard();
				}
			}
		}
	}

	private static boolean isExpired(Note note, long now) {
		return note.expires > 0 && now >= note.expires;
	}
}
