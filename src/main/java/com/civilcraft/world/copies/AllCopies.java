package com.civilcraft.world.copies;

import com.civilcraft.CivilCraft;
import com.civilcraft.items.CustomItems;
import com.civilcraft.core.Ids;
import com.civilcraft.economy.bazaar.Products;
import com.civilcraft.research.ResearchTree;
import com.civilcraft.stats.Stat;
import com.civilcraft.world.copies.kinds.AlmostNothing;
import com.civilcraft.world.copies.kinds.Between;
import com.civilcraft.world.copies.kinds.Blank;
import com.civilcraft.world.copies.kinds.Bonewood;
import com.civilcraft.world.copies.kinds.Bottom;
import com.civilcraft.world.copies.kinds.ColdFire;
import com.civilcraft.world.copies.kinds.Doors;
import com.civilcraft.world.copies.kinds.DrySea;
import com.civilcraft.world.copies.kinds.EverySeason;
import com.civilcraft.world.copies.kinds.Fairground;
import com.civilcraft.world.copies.kinds.Faller;
import com.civilcraft.world.copies.kinds.HangingSea;
import com.civilcraft.world.copies.kinds.Kiln;
import com.civilcraft.world.copies.kinds.LastReading;
import com.civilcraft.world.copies.kinds.LeftHand;
import com.civilcraft.world.copies.kinds.Lung;
import com.civilcraft.world.copies.kinds.Negative;
import com.civilcraft.world.copies.kinds.Nursery;
import com.civilcraft.world.copies.kinds.Orrery;
import com.civilcraft.world.copies.kinds.Overgrowth;
import com.civilcraft.world.copies.kinds.PaperDunes;
import com.civilcraft.world.copies.kinds.RustSea;
import com.civilcraft.world.copies.kinds.Saltglass;
import com.civilcraft.world.copies.kinds.Seam;
import com.civilcraft.world.copies.kinds.StaticCopy;
import com.civilcraft.world.copies.kinds.Steps;
import com.civilcraft.world.copies.kinds.StoppedStorm;
import com.civilcraft.world.copies.kinds.Surface;
import com.civilcraft.world.copies.kinds.TrueNorth;
import com.civilcraft.world.copies.kinds.Twin;
import com.civilcraft.world.copies.kinds.VillageAgain;
import com.civilcraft.world.copies.kinds.WornThrough;
import com.civilcraft.world.protect.Protection;
import com.civilcraft.skills.Skill;
import com.civilcraft.skills.Skills;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;

/** Puts every copy on the list, registers what they hold and starts everything that runs in them. */
public final class AllCopies {
	private static final Identifier EARLY = Ids.of("copy_ore_early");

	/** How many copies one step of research opens the recipes of. */
	private static final int GROUP = 3;
	private static final Item[] GROUP_ICONS = {Items.BELL, Items.SPYGLASS, Items.CLAY_BALL, Items.GLASS_BOTTLE, Items.LODESTONE, Items.BONE, Items.FIREWORK_ROCKET, Items.IRON_NUGGET, Items.CLOCK,
		Items.IRON_DOOR, Items.NETHER_STAR};

	private AllCopies() {
	}

	private static List<Copy> every() {
		return List.of(new Twin(), new LeftHand(), new Overgrowth(), new Steps(), new DrySea(), new EverySeason(),
			new VillageAgain(), new WornThrough(), new Blank(), new Saltglass(), new Lung(), new Kiln(), new HangingSea(), new TrueNorth(),
			new PaperDunes(), new Bonewood(), new Faller(), new ColdFire(), new Fairground(),
			new StoppedStorm(), new Surface(), new Nursery(), new RustSea(), new Negative(), new Orrery(),
			new LastReading(), new StaticCopy(), new Between(), new Seam(), new Doors(), new AlmostNothing(),
			new Bottom());
	}

	/** Called with the other item tables, as the game starts. */
	public static void register() {
		Copies.reset();
		Kit.reset();
		for (Copy copy : every()) {
			Copies.add(copy);
		}
		for (Copy copy : Copies.ALL) {
			Kit kit = new Kit(copy);
			copy.content(kit);
			kit.file();
		}
		research();
		market();
		Transit.register();
		Fragments.register();
	}

	/** The branch that is paid in what the copies hold: first how to mend a tunnel, then what can be made from every three of them. */
	private static void research() {
		ResearchTree.addCopies(Gates.KNOWS_HOW, "Ring Repair", 1, Items.ENDER_EYE, "Learn how the rings went together. Tunnels take half as much to mend and show on your map.",
			4_000, Stat.SPEED, 3, "Broken tunnels on the map, repairs for half", List.of(), "raw_kerrite", 24, "minecraft:redstone", 32);
		List<Copy> counted = Copies.ALL.stream().filter(copy -> !copy.uncounted()).toList();
		Stat[] stats = {Stat.HEALTH, Stat.STRENGTH, Stat.DEFENSE, Stat.INTELLIGENCE};
		for (int at = 0; at < counted.size(); at += GROUP) {
			List<Copy> group = counted.subList(at, Math.min(at + GROUP, counted.size()));
			int tier = 2 + at / GROUP;
			List<String> opens = new ArrayList<>();
			List<Object> asks = new ArrayList<>();
			for (Copy copy : group) {
				Kit.entries().stream().filter(entry -> entry.copy() == copy && !entry.ore()).forEach(entry -> opens.add(entry.id()));
				asks.add(copy.ores().get(0).rawId());
				asks.add(64);
				asks.add(copy.ores().get(2).rawId());
				asks.add(16);
			}
			String names = String.join(", ", group.stream().map(copy -> copy.name).toList());
			ResearchTree.addCopies("copies_" + tier, "Copies " + group.getFirst().number + " to " + group.getLast().number, tier, GROUP_ICONS[(tier - 2) % GROUP_ICONS.length],
				"Build with what " + names + " hold.", Math.round(15_000 * Math.pow(70, group.getFirst().depth()) / 1_000) * 1_000, stats[tier % stats.length], 12 + tier,
				"Everything made from the ore of " + names, opens, asks.toArray());
		}
		// Refining is what a tunnel down asks for, so it needs no research. The world nobody counted is in nobody's plans either.
		Kit.entries().stream().filter(entry -> entry.ore() || entry.copy().uncounted()).forEach(entry -> ResearchTree.free(entry.id()));
	}

	/** Every copy's ore can be bought and sold. The deeper it is from, the dearer it is and the less of it there is. */
	private static void market() {
		for (Copy copy : Copies.ALL) {
			for (int rank = 0; rank < copy.ores().size(); rank++) {
				String id = copy.ores().get(rank).rawId();
				Products.ore(id, Math.max(10, CustomItems.get(id).sellPrice() * 2), Math.max(4, 160 * Math.pow(0.45, rank) * (1.1 - copy.depth())));
			}
		}
	}

	public static void init() {
		CopyWorlds.init();
		Trips.init();
		Transit.init();
		Gates.init();
		BossPlaces.init();
		Notice.init();
		Packs.init();
		FallenPacks.init();
		CopyStorage.init();
		Runs.init();
		CopiesCommand.init();
		Fragments.init();
		drops();
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			String id = CustomItems.idOf(player.getItemInHand(hand));
			if (id == null || !(level instanceof ServerLevel world) || !(player instanceof ServerPlayer builder) || !CopyBlocks.isGround(id)) {
				return InteractionResult.PASS;
			}
			BlockPos at = world.getBlockState(hit.getBlockPos()).canBeReplaced() ? hit.getBlockPos() : hit.getBlockPos().relative(hit.getDirection());
			if (!world.getBlockState(at).canBeReplaced() || !Protection.allow(builder, Protection.Action.PLACE, at)
				|| !world.getEntitiesOfClass(LivingEntity.class, new AABB(at)).isEmpty()) {
				return InteractionResult.FAIL;
			}
			world.setBlockAndUpdate(at, Blk.of("cc:" + id));
			world.levelEvent(net.minecraft.world.level.block.LevelEvent.PARTICLES_DESTROY_BLOCK, at, net.minecraft.world.level.block.Block.getId(Blk.of("stone")));
			if (!builder.isCreative()) {
				player.getItemInHand(hand).shrink(1);
			}
			return InteractionResult.SUCCESS;
		});
	}

	/** Gives the copies' own blocks their drops. They go in before anything adds fortune or compacts, so they count like any other ore. */
	private static void drops() {
		LootTableEvents.MODIFY_DROPS.addPhaseOrdering(EARLY, Event.DEFAULT_PHASE);
		LootTableEvents.MODIFY_DROPS.register(EARLY, (table, context, drops) -> {
			BlockState state = context.getOptional(LootContextParams.BLOCK_STATE);
			if (state == null) {
				return;
			}
			Copy.Ore ore = CopyBlocks.isOurs(state.getBlock()) ? CopyBlocks.oreOf(state.getBlock()) : DeepOre.at(context.getLevel(), state);
			if (ore == null && !CopyBlocks.isOurs(state.getBlock())) {
				return;
			}
			drops.clear();
			String item = CopyBlocks.itemOf(state.getBlock());
			if (item != null) {
				drops.add(CustomItems.stack(item, 1));
				return;
			}
			ItemStack tool = context.getOptional(LootContextParams.TOOL) instanceof ItemStack stack ? stack : ItemStack.EMPTY;
			if (ore == null || !CopyBlocks.cuts(tool, ore.tier())) {
				return;
			}
			RandomSource random = context.getRandom();
			drops.add(CustomItems.stack(ore.rawId(), 1 + random.nextInt(ore.tier() >= 2 ? 2 : 3)));
			if (context.getOptional(LootContextParams.THIS_ENTITY) instanceof ServerPlayer player) {
				Skills.addXp(player, Skill.MINING, 12 + 18 * ore.tier());
			}
		});
		CivilCraft.LOGGER.info("{} copies can be visited", Copies.ALL.size());
	}
}
