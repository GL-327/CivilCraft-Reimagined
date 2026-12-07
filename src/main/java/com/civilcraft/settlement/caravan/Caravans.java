package com.civilcraft.settlement.caravan;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.config.Config;
import com.civilcraft.core.data.JsonStore;
import com.civilcraft.core.text.Txt;
import com.civilcraft.economy.Coins;
import com.civilcraft.economy.Reason;
import com.civilcraft.items.pet.PetPerks;
import com.civilcraft.politics.PartyPerk;
import com.civilcraft.politics.Parties;
import com.civilcraft.politics.Taxes;
import com.civilcraft.settlement.Job;
import com.civilcraft.settlement.Perks;
import com.civilcraft.settlement.Role;
import com.civilcraft.settlement.Settlement;
import com.civilcraft.settlement.Settlements;
import com.civilcraft.world.capitol.Capitol;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Caravans: a settlement's Trade Goods, loaded onto a llama train and walked to Morrow at the Capitol market or to
 * another settlement's Town Board, where they turn into coins. This class is the saved state, the start and the
 * delivery; {@link Trains} is everything that happens in the world.
 */
public final class Caravans {
	static final class State {
		Map<String, Caravan> trains = new LinkedHashMap<>();
		long budgetDay;
		long budgetSpent;
		List<Long> ambushes = new ArrayList<>();
	}

	private static final long DAY_MS = 24 * 60 * 60 * 1000L;
	private static final JsonStore<State> STORE = JsonStore.open("caravans.json", State.class, State::new);

	private static double ambushMultiplier = 1;
	private static boolean golemEscorts;

	private Caravans() {
	}

	public static void init() {
		Factor.register();
		CaravanCommand.init();
		StockSignals.init();
		ServerLifecycleEvents.SERVER_STARTED.register(server -> Tasks.every(Trains.PERIOD, Trains::tick));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> Trains.clear());
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> Trains.onDeath(entity));
		// A caravan llama is cargo: no leads (that would be a boat ride), no saddles and nobody's weapon practice.
		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> Trains.isLlama(entity) ? InteractionResult.FAIL : InteractionResult.PASS);
		AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> Trains.isLlama(entity) ? InteractionResult.FAIL : InteractionResult.PASS);
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> Tasks.later(80, () -> remind(handler.getPlayer())));
	}

	// Crisis hooks: the crises task flips these while a crisis lasts.

	/** Scales the ambush chance of every roll; Bandit Kings sets 2. */
	public static void setAmbushMultiplier(double multiplier) {
		ambushMultiplier = Math.max(0, multiplier);
	}

	/** While on, every train on the road is escorted by two iron golems. */
	public static void setGolemEscorts(boolean on) {
		golemEscorts = on;
	}

	/** Ambushes sprung on caravans in the last 24 hours, for the crises that watch the roads. */
	public static int ambushesLastDay() {
		long cutoff = System.currentTimeMillis() - DAY_MS;
		List<Long> ambushes = STORE.get().ambushes;
		ambushes.removeIf(time -> time < cutoff);
		return ambushes.size();
	}

	static double ambushMultiplier() {
		return ambushMultiplier;
	}

	static boolean golemEscorts() {
		return golemEscorts;
	}

	static void ambushed() {
		STORE.get().ambushes.add(System.currentTimeMillis());
		STORE.markDirty();
	}

	static void changed() {
		STORE.markDirty();
	}

	public static List<Caravan> all() {
		return List.copyOf(STORE.get().trains.values());
	}

	public static @Nullable Caravan of(UUID owner) {
		return STORE.get().trains.get(owner.toString());
	}

	/** Whether this player can lead the train: its owner, a member of the settlement it left from, or anyone who opted in. */
	static boolean leads(Caravan caravan, ServerPlayer player) {
		if (player.getUUID().equals(caravan.owner) || caravan.escorts.contains(player.getUUID())) {
			return true;
		}
		Settlement origin = Settlements.byId(caravan.origin);
		return origin != null && origin.isMember(player.getUUID());
	}

	// Budget: Morrow has a fixed purse each real day and what is left lapses at midnight.

	public static long budgetLeft() {
		State state = STORE.get();
		long today = LocalDate.now().toEpochDay();
		if (state.budgetDay != today) {
			state.budgetDay = today;
			state.budgetSpent = 0;
			STORE.markDirty();
		}
		return Math.max(0, Config.get().caravanDailyBudget - state.budgetSpent);
	}

	// Starting and ending

	/** Null when the train set off, otherwise what to tell the player. {@code fromStock} false is for admin test trains. */
	public static @Nullable String start(ServerPlayer owner, Settlement origin, String destination, int goods, boolean fromStock) {
		if (origin.tier < 2) {
			return "Caravans start at Hamlet.";
		}
		if (of(owner.getUUID()) != null) {
			return "You already have a caravan on the road.";
		}
		if (goods < 1 || goods > CaravanRules.maxGoods(origin.tier, PetPerks.caravanCartCapacityBonus(owner))) {
			return "A caravan carries 1 to " + CaravanRules.maxGoods(origin.tier, PetPerks.caravanCartCapacityBonus(owner)) + " Trade Goods.";
		}
		if (fromStock && origin.goods() < goods) {
			return "The stockpile holds only " + origin.goods() + " Trade Goods.";
		}
		ServerLevel level = owner.level();
		if (!origin.dimension.equals(level.dimension()) || !origin.claim().contains(owner.getBlockX(), owner.getBlockZ())) {
			return "Load the caravan inside the claim.";
		}
		String problem = destinationProblem(origin, destination);
		if (problem != null) {
			return problem;
		}
		if (fromStock) {
			Settlements.takeGoods(origin, goods);
		}
		Caravan caravan = new Caravan();
		caravan.owner = owner.getUUID();
		caravan.ownerName = owner.getPlainTextName();
		caravan.origin = origin.id;
		caravan.destination = destination;
		caravan.dimension = level.dimension();
		caravan.startX = owner.getX();
		caravan.startZ = owner.getZ();
		caravan.goods = goods;
		caravan.llamas = CaravanRules.llamasFor(goods, PetPerks.caravanCartCapacityBonus(owner));
		caravan.x = owner.getX();
		caravan.y = owner.getY();
		caravan.z = owner.getZ();
		caravan.startedAt = System.currentTimeMillis();
		STORE.get().trains.put(owner.getUUID().toString(), caravan);
		STORE.markDirty();
		Trains.spawn(caravan, level, owner);
		Txt.send(owner, "&6The caravan sets off for &f" + destinationName(caravan) + "&6. Lead the way; the llamas follow you and your escorts.");
		return null;
	}

	/** Why a train from {@code origin} cannot go to {@code destination}, or null when it can. */
	public static @Nullable String destinationProblem(Settlement origin, String destination) {
		if (Caravan.FACTOR.equals(destination)) {
			return origin.dimension.equals(net.minecraft.world.level.Level.OVERWORLD) ? null : "Morrow trades in the overworld.";
		}
		Settlement target = Settlements.byId(destination);
		if (target == null) {
			return "That settlement no longer exists.";
		}
		if (target == origin) {
			return "Pick a destination other than your own settlement.";
		}
		return target.dimension.equals(origin.dimension) ? null : "That settlement is in another dimension.";
	}

	public static String destinationName(Caravan caravan) {
		Settlement target = Settlements.byId(caravan.destination);
		return target != null ? target.name : "Morrow at the Capitol";
	}

	/** Gives the goods back to the stockpile and takes the train off the road. */
	public static void abandon(Caravan caravan) {
		Settlement origin = Settlements.byId(caravan.origin);
		if (origin != null && caravan.goods > 0) {
			Settlements.addGoods(origin, caravan.goods);
		}
		end(caravan);
	}

	public static void end(Caravan caravan) {
		Trains.release(caravan);
		STORE.get().trains.remove(caravan.owner.toString());
		STORE.markDirty();
	}

	static void llamaLost(Caravan caravan, int dropped) {
		STORE.markDirty();
		if (caravan.llamas <= 0) {
			tellOwner(caravan, "&cYour last llama fell. The caravan is lost.");
			end(caravan);
			return;
		}
		tellOwner(caravan, "&cA llama was killed" + (dropped > 0 ? ": " + dropped + " Trade Goods lie on the road." : "."));
	}

	static void tellOwner(Caravan caravan, String message) {
		ServerPlayer owner = Tasks.server().getPlayerList().getPlayer(caravan.owner);
		if (owner != null) {
			Txt.send(owner, message);
		}
	}

	private static void remind(ServerPlayer player) {
		Caravan caravan = of(player.getUUID());
		if (caravan != null && !player.hasDisconnected()) {
			Txt.send(player, "&7Your caravan for &f" + destinationName(caravan) + " &7stands at &f" + (int) caravan.x + " " + (int) caravan.y + " " + (int) caravan.z
				+ "&7 with " + caravan.goods + " Trade Goods.");
		}
	}

	// Delivery

	/** The estimate shown before setting off: pay for these goods over this distance, with the origin's Cartographers. */
	public static long estimate(Settlement origin, int goods, double blocks) {
		return CaravanRules.payout(goods, blocks, Perks.total(origin, Job.CARTOGRAPHER), 0);
	}

	/** Called when the owner uses a Town Board: true when it was a delivery attempt, so the menu stays closed. */
	public static boolean deliverTo(ServerPlayer player, Settlement destination) {
		Caravan caravan = of(player.getUUID());
		if (caravan == null || !destination.id.equals(caravan.destination)) {
			return false;
		}
		Vec3 board = Vec3.atCenterOf(destination.center);
		deliver(player, caravan, board, destination);
		return true;
	}

	/** Called when the owner uses Morrow. */
	static boolean deliverToFactor(ServerPlayer player, Vec3 factor) {
		Caravan caravan = of(player.getUUID());
		if (caravan == null || !Caravan.FACTOR.equals(caravan.destination)) {
			return false;
		}
		deliver(player, caravan, factor, null);
		return true;
	}

	private static void deliver(ServerPlayer owner, Caravan caravan, Vec3 at, @Nullable Settlement destination) {
		ServerLevel level = owner.level();
		if (!level.dimension().equals(caravan.dimension) || Trains.near(caravan, level, at, CaravanRules.DELIVERY_RANGE) == 0) {
			Txt.send(owner, "&cBring the llamas within " + (int) CaravanRules.DELIVERY_RANGE + " blocks to hand over the goods.");
			return;
		}
		long left = budgetLeft();
		if (left <= 0) {
			Txt.send(owner, "&cMorrow's purse is empty for today. Come back after midnight; the goods keep.");
			return;
		}
		Settlement origin = Settlements.byId(caravan.origin);
		int escorts = 0;
		for (ServerPlayer other : level.players()) {
			if (other != owner && other.position().distanceToSqr(at) <= CaravanRules.DELIVERY_RANGE * CaravanRules.DELIVERY_RANGE && leads(caravan, other)) {
				escorts++;
			}
		}
		double bonus = (origin == null ? 0 : Perks.total(origin, Job.CARTOGRAPHER)) + Parties.percent(owner.getUUID(), PartyPerk.PATHFINDERS)
			+ PetPerks.caravanPayoutPercent(owner);
		double blocks = Math.hypot(at.x - caravan.startX, at.z - caravan.startZ);
		long full = CaravanRules.payout(caravan.goods, blocks, bonus, escorts);
		long paid = CaravanRules.affordable(full, Config.get().caravanDailyBudget, STORE.get().budgetSpent);
		long share = destination == null ? 0 : CaravanRules.affordable(CaravanRules.settlementShare(full), Config.get().caravanDailyBudget, STORE.get().budgetSpent + paid);

		Coins.give(owner.getUUID(), paid, Reason.CARAVAN, "Caravan to " + destinationName(caravan));
		long toll = Taxes.onSale(owner.getUUID(), paid, Taxes.Kind.CARAVAN);
		if (destination != null && share > 0) {
			Settlements.treasury(destination).give(share, Reason.CARAVAN, "Caravan from " + (origin == null ? "a settlement" : origin.name));
			Settlements.tell(destination, "&6" + caravan.ownerName + "'s caravan arrived with " + caravan.goods + " Trade Goods. The treasury received &f" + Txt.num(share) + "&6.");
		}
		STORE.get().budgetSpent += paid + share;
		Txt.send(owner, "&aDelivered &f" + caravan.goods + " &aTrade Goods over &f" + Txt.num(Math.round(blocks)) + " &ablocks"
			+ (escorts > 0 ? " with " + escorts + " escort" + (escorts == 1 ? "" : "s") : "") + ". You earned &6" + Txt.num(paid - toll) + "&a" + (toll > 0 ? " &7(toll " + Txt.num(toll) + ")" : "")
			+ (paid < full ? " &7(Morrow's purse ran short today)" : "") + ".");
		PetPerks.onTradeGoodsDelivered(owner, caravan.goods);
		StockSignals.delivered(paid);
		end(caravan);
	}

	/** Lets a player escort the nearest train within reach; false when there is none. */
	public static boolean escort(ServerPlayer player) {
		for (Caravan caravan : all()) {
			if (player.level().dimension().equals(caravan.dimension) && player.position().distanceToSqr(caravan.x, caravan.y, caravan.z) <= 24 * 24) {
				if (!caravan.escorts.add(player.getUUID())) {
					return true;
				}
				STORE.markDirty();
				tellOwner(caravan, "&6" + player.getPlainTextName() + " now escorts your caravan.");
				return true;
			}
		}
		return false;
	}

	public static void stopEscorting(UUID player) {
		for (Caravan caravan : all()) {
			if (caravan.escorts.remove(player)) {
				STORE.markDirty();
			}
		}
	}

	/** Where Morrow stands, for the distance estimate before a train sets off. */
	public static Vec3 capitolPoint() {
		return Vec3.atCenterOf(Capitol.center());
	}

	public static boolean mayStart(Settlement settlement, ServerPlayer player) {
		Role role = settlement.role(player.getUUID());
		return role != null && role.atLeast(Role.STEWARD) && settlement.tier >= 2;
	}
}
