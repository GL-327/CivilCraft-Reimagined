package com.civilcraft.items.ability.deepgather;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.text.Txt;
import com.civilcraft.gather.GatherBlocks;
import com.civilcraft.gather.Gathering;
import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.CustomItems;
import com.civilcraft.items.ItemData;
import com.civilcraft.items.ability.gather.Chain;
import com.civilcraft.vfx.Fx;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.world.protect.Protection;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/**
 * The farming pair. The Growlamp Hoe ripens a field in a wave you can watch cross it. The Vault Sickle keeps a seed from every crop
 * it cuts and sows them again, ring by ring, on request.
 */
public final class Fields {
	public static final String HOE = "growlamp_hoe";
	public static final String SICKLE = "vault_sickle";

	static final int RIPEN_RADIUS = 9;
	static final int SOW_RADIUS = 7;
	static final int VAULT_MAX = 192;
	private static final String PREFIX = "vault_";
	private static final Map<Item, Block> SEEDS = Map.of(Items.WHEAT_SEEDS, Blocks.WHEAT, Items.CARROT, Blocks.CARROTS, Items.POTATO, Blocks.POTATOES,
		Items.BEETROOT_SEEDS, Blocks.BEETROOTS);
	private static boolean ready;

	private Fields() {
	}

	public static void init() {
		if (ready) {
			return;
		}
		ready = true;
		Chain.init();
		Gathering.HARVEST.register(Fields::harvested);
	}

	private static String key(Item item) {
		return PREFIX + BuiltInRegistries.ITEM.getKey(item).getPath();
	}

	/** Seeds the sickle holds, in total. */
	public static int stored(ItemStack sickle) {
		int total = 0;
		for (Item item : SEEDS.keySet()) {
			total += ItemData.of(sickle).extra().getIntOr(key(item), 0);
		}
		return total;
	}

	private static void harvested(Gathering.Harvest harvest) {
		ServerPlayer player = harvest.player();
		String held = CustomItems.idOf(player.getMainHandItem());
		if (harvest.kind() != Gathering.Kind.FARMING || !GatherBlocks.isAgeCrop(harvest.state()) || Chain.active()) {
			return;
		}
		if (HOE.equals(held)) {
			for (ItemStack drop : harvest.drops()) {
				if (!drop.isEmpty() && Block.byItem(drop.getItem()) == harvest.state().getBlock()) {
					replant(player.level(), harvest.pos(), harvest.state(), drop);
					harvest.drops().removeIf(ItemStack::isEmpty);
					break;
				}
			}
		} else if (SICKLE.equals(held)) {
			store(player, harvest);
		}
	}

	/** One of the harvest's own seeds goes back in the soil. */
	private static void replant(ServerLevel level, BlockPos pos, BlockState old, ItemStack seed) {
		if (!(old.getBlock() instanceof CropBlock crop)) {
			return;
		}
		BlockState young = crop.getStateForAge(0);
		seed.shrink(1);
		Tasks.later(2, () -> {
			if (level.getBlockState(pos).isAir() && young.canSurvive(level, pos)) {
				level.setBlock(pos, young, Block.UPDATE_ALL);
			}
		});
	}

	/** The sickle takes one seed out of the drops and keeps it in the vault. */
	private static void store(ServerPlayer player, Gathering.Harvest harvest) {
		ItemStack sickle = player.getMainHandItem();
		if (stored(sickle) >= VAULT_MAX) {
			return;
		}
		for (ItemStack drop : harvest.drops()) {
			if (!drop.isEmpty() && SEEDS.containsKey(drop.getItem()) && SEEDS.get(drop.getItem()) == harvest.state().getBlock()) {
				Item item = drop.getItem();
				drop.shrink(1);
				ItemData.editExtra(sickle, extra -> extra.putInt(key(item), extra.getIntOr(key(item), 0) + 1));
				harvest.drops().removeIf(ItemStack::isEmpty);
				Fx.burst(player.level(), Vec3.atCenterOf(harvest.pos()), 0.5, 0xF2C66A, 2, 10, "spark");
				return;
			}
		}
	}

	private static boolean ripe(BlockState state) {
		return state.getBlock() instanceof CropBlock crop ? !crop.isMaxAge(state)
			: state.is(Blocks.NETHER_WART) && state.getValue(BlockStateProperties.AGE_3) < 3;
	}

	private static BlockState grown(BlockState state) {
		return state.getBlock() instanceof CropBlock crop ? crop.getStateForAge(crop.getMaxAge()) : state.setValue(BlockStateProperties.AGE_3, 3);
	}

	/** Ripen: the lamp wakes, a wave crosses the field and every young crop it reaches goes to full growth. Harvesting pays as usual. */
	public static boolean ripen(AbilityUse use) {
		ServerPlayer player = use.player();
		ServerLevel level = use.level();
		Vec3 base = player.position();
		BlockPos centre = player.blockPosition();
		List<BlockPos> crops = new ArrayList<>();
		for (BlockPos pos : BlockPos.betweenClosed(centre.offset(-RIPEN_RADIUS, -2, -RIPEN_RADIUS), centre.offset(RIPEN_RADIUS, 2, RIPEN_RADIUS))) {
			if (pos.distSqr(centre) <= RIPEN_RADIUS * RIPEN_RADIUS && ripe(level.getBlockState(pos)) && Protection.allow(player, Protection.Action.BREAK, pos)) {
				crops.add(pos.immutable());
			}
		}
		if (crops.isEmpty()) {
			Txt.actionBar(player, "&7Nothing young enough to ripen here.");
			return false;
		}
		crops.sort(Comparator.comparingDouble(pos -> pos.distSqr(centre)));
		// Wind-up: the lamp swells over the player.
		Fx.burst(level, base.add(0, 2.6, 0), 1.0, Deep.MAGENTA, 8, 14, "lamp_bloom");
		Fx.orb(level, base.add(0, 2.2, 0), 0.9, Deep.MAGENTA, 12);
		Sfx.play(level, base, SoundEvents.BEACON_ACTIVATE, 0.8f, 1.6f);
		// Strike: light drops and the first ring leaves.
		Tasks.later(10, () -> {
			Fx.pillar(level, base, 3.0, 0.6, Deep.MAGENTA, 16);
			Fx.circle(level, base.add(0, 0.05, 0), RIPEN_RADIUS * 0.4, Deep.GREEN, 24);
			Sfx.play(level, base, SoundEvents.BONE_MEAL_USE, 1.2f, 0.7f);
		});
		// Follow-through: the wave itself, one ring every two blocks and a sprout where each crop turns.
		for (int r = 2; r <= RIPEN_RADIUS; r += 2) {
			double radius = r;
			Tasks.later(10 + Deep.reach(radius, 0.8), () -> Fx.ring(level, base.add(0, 0.06, 0), radius, Deep.GREEN, 12, "ring_double"));
		}
		int shown = 0;
		for (BlockPos pos : crops) {
			boolean show = shown++ < 36;
			Tasks.later(10 + Deep.reach(Math.sqrt(pos.distSqr(centre)), 0.8), () -> {
				BlockState state = level.getBlockState(pos);
				if (!ripe(state)) {
					return;
				}
				level.setBlock(pos, grown(state), Block.UPDATE_CLIENTS);
				if (show) {
					Fx.burst(level, Vec3.atCenterOf(pos).add(0, 0.3, 0), 0.7, Deep.GREEN, 3, 12, "growth_sprig");
				}
			});
		}
		// Aftermath: the field keeps a faint glow.
		Tasks.later(14 + Deep.reach(RIPEN_RADIUS, 0.8), () -> {
			Fx.shards(level, base, RIPEN_RADIUS * 0.5, Deep.GREEN, 14, 30);
			Sfx.risingChime(level, base, 5, 2, 0.9f);
		});
		return true;
	}

	/** Sow the Vault: seeds from the vault go into bare farmland ring by ring, nearest first. */
	public static boolean sow(AbilityUse use) {
		ServerPlayer player = use.player();
		ServerLevel level = use.level();
		ItemStack sickle = player.getMainHandItem();
		if (stored(sickle) == 0) {
			Txt.actionBar(player, "&7The vault is empty. Cut some crops first.");
			return false;
		}
		BlockPos centre = player.blockPosition();
		List<BlockPos> beds = new ArrayList<>();
		for (BlockPos pos : BlockPos.betweenClosed(centre.offset(-SOW_RADIUS, -2, -SOW_RADIUS), centre.offset(SOW_RADIUS, 1, SOW_RADIUS))) {
			if (pos.distSqr(centre) <= SOW_RADIUS * SOW_RADIUS && level.getBlockState(pos).is(Blocks.FARMLAND) && level.getBlockState(pos.above()).isAir()
				&& Protection.allow(player, Protection.Action.PLACE, pos.above())) {
				beds.add(pos.above().immutable());
			}
		}
		if (beds.isEmpty()) {
			Txt.actionBar(player, "&7No bare farmland near you.");
			return false;
		}
		beds.sort(Comparator.comparingDouble(pos -> pos.distSqr(centre)));
		Vec3 base = player.position();
		// Wind-up: the vault door swings and seed lifts out of it.
		Fx.burst(level, base.add(0, 1.6, 0), 1.0, 0xF2C66A, 10, 14, "spark");
		Fx.ring(level, base.add(0, 0.06, 0), 1.2, 0xF2C66A, 10, "ring_dotted");
		Sfx.play(level, base, SoundEvents.IRON_DOOR_OPEN, 0.8f, 1.4f);
		// Strike and follow-through: rings of sowing spread outward, a seed falling into each bed.
		int placed = 0;
		for (BlockPos bed : beds) {
			Block crop = pick(sickle);
			if (crop == null) {
				break;
			}
			placed++;
			int delay = 8 + Deep.reach(Math.sqrt(bed.distSqr(centre)), 0.7);
			boolean show = placed <= 40;
			Tasks.later(delay, () -> {
				if (level.getBlockState(bed).isAir() && crop.defaultBlockState().canSurvive(level, bed)) {
					level.setBlock(bed, crop.defaultBlockState(), Block.UPDATE_ALL);
					if (show) {
						Fx.burst(level, Vec3.atCenterOf(bed), 0.5, Deep.GREEN, 2, 10, "growth_sprig");
					}
				}
			});
		}
		for (int r = 2; r <= SOW_RADIUS; r += 2) {
			double radius = r;
			Tasks.later(8 + Deep.reach(radius, 0.7), () -> Fx.ring(level, base.add(0, 0.06, 0), radius, 0xF2C66A, 12, "ring_dotted"));
		}
		// Aftermath: the dust of the work settles.
		int total = placed;
		Tasks.later(12 + Deep.reach(SOW_RADIUS, 0.7), () -> {
			Fx.shards(level, base, SOW_RADIUS * 0.4, 0xF2C66A, 10, 24);
			Sfx.play(level, base, SoundEvents.ITEM_PICKUP, 0.8f, 0.8f);
			Txt.actionBar(player, "&aSowed " + total + " &7seeds, " + stored(player.getMainHandItem()) + " left");
		});
		return true;
	}

	/** The crop of the seed with the biggest stock, spending one of them. */
	private static Block pick(ItemStack sickle) {
		Item best = null;
		int most = 0;
		for (Item item : SEEDS.keySet()) {
			int count = ItemData.of(sickle).extra().getIntOr(key(item), 0);
			if (count > most) {
				best = item;
				most = count;
			}
		}
		if (best == null) {
			return null;
		}
		Item spent = best;
		ItemData.editExtra(sickle, extra -> extra.putInt(key(spent), extra.getIntOr(key(spent), 0) - 1));
		return SEEDS.get(best);
	}
}
