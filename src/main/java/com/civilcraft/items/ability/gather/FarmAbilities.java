package com.civilcraft.items.ability.gather;

import static com.civilcraft.stats.Stat.FARMING_FORTUNE;

import com.civilcraft.core.Tasks;
import com.civilcraft.gather.GatherBlocks;
import com.civilcraft.gather.Gathering;
import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.CustomItems;
import com.civilcraft.items.ItemData;
import com.civilcraft.items.ItemStats;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.items.ability.slayer.PlayerState;
import com.civilcraft.stats.PlayerStats;
import com.civilcraft.stats.StatMap;
import com.civilcraft.vfx.Burst;
import com.civilcraft.vfx.Displays;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.SceneVfx;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Xf;
import com.civilcraft.world.protect.Protection;
import eu.pb4.polymer.virtualentity.api.elements.DisplayElement;
import eu.pb4.polymer.virtualentity.api.elements.ItemDisplayElement;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.Vec3;

/** The farming line: Replant, Furrow Sweep, Tally, Heartbeat Bloom, Harvest Combo, Murmuration and Harvest Moon. */
public final class FarmAbilities {
	private static final String CROPS_KEY = "crops";
	private static final int TALLY_STEP = 2_000;
	private static final int TALLY_MAX = 25;
	private static final int COMBO_MAX = 40;
	private static final int COMBO_CHAIN_TICKS = 20;
	private static final int COMBO_IDLE_TICKS = 40;
	private static final int BLOOM_WINDOW = 160;
	private static final int BLOOM_COOLDOWN = 160;
	private static final int BLOOM_RADIUS = 5;
	private static final int MURMURATION_EVERY = 200;
	private static final int CROWS = 6;
	private static final int MOON_FORTUNE = 40;
	private static final int NIGHT_START = 13_000;
	private static final int NIGHT_END = 23_000;

	private static final PlayerState<long[]> COMBO = PlayerState.of(() -> new long[3]);
	private static final PlayerState<int[]> CROP_COUNT = PlayerState.of(() -> new int[1]);
	private static final Worn HEART = new Worn(player -> wearing(player, "garden_heart_overalls"));
	private static final Worn MOON = new Worn(player -> Gear.setForm(player, "harvestwarden") > 0);
	private static boolean ready;

	private FarmAbilities() {
	}

	public static void init() {
		if (ready) {
			return;
		}
		ready = true;
		Chain.init();
		Buffs.init();
		Gathering.addFortune(FarmAbilities::comboFortune);
		Gathering.HARVEST.register(FarmAbilities::harvested);
		ItemStats.addModifier((stack, item, stats) -> {
			if (item.id().equals("bountiful_hoe")) {
				stats.add(FARMING_FORTUNE, tally(ItemData.of(stack).extra().getIntOr(CROPS_KEY, 0)));
			}
		});
	}

	/** +1 Farming Fortune per 2,000 crops, up to 25. */
	public static int tally(int crops) {
		return Math.min(TALLY_MAX, crops / TALLY_STEP);
	}

	/** The combo after a crop is harvested {@code sinceLast} ticks after the one before: it grows inside a second, holds for two, then is lost. */
	public static int nextCombo(long sinceLast, int combo) {
		if (sinceLast <= COMBO_CHAIN_TICKS) {
			return Math.min(COMBO_MAX, combo + 1);
		}
		return sinceLast <= COMBO_IDLE_TICKS ? combo : 0;
	}

	/** Ticks between heartbeats: the faster the combo, the faster the heart. */
	public static int beatPeriod(int combo) {
		return Math.max(6, 24 - combo / 2);
	}

	public static boolean isNight(long dayTime) {
		long time = dayTime % 24_000;
		return time >= NIGHT_START && time < NIGHT_END;
	}

	private static boolean wearing(ServerPlayer player, String id) {
		return id.equals(CustomItems.idOf(player.getItemBySlot(EquipmentSlot.LEGS)));
	}

	private static double comboFortune(Gathering.Harvest harvest) {
		long[] combo = COMBO.peek(harvest.player().getUUID()) == null ? null : COMBO.peek(harvest.player().getUUID());
		if (combo == null || harvest.kind() != Gathering.Kind.FARMING || !wearing(harvest.player(), "garden_heart_overalls")) {
			return 0;
		}
		return Tasks.tick() - combo[0] > COMBO_IDLE_TICKS ? 0 : combo[1];
	}

	private static void harvested(Gathering.Harvest harvest) {
		if (harvest.kind() != Gathering.Kind.FARMING) {
			return;
		}
		ServerPlayer player = harvest.player();
		String held = CustomItems.idOf(player.getMainHandItem());
		boolean crop = GatherBlocks.isAgeCrop(harvest.state());
		if (crop && ("furrow_hoe".equals(held) || "bountiful_hoe".equals(held) || Chain.active())) {
			replant(harvest);
		}
		if ("bountiful_hoe".equals(held)) {
			countCrop(player);
			if (crop && !Chain.active()) {
				sweep(harvest);
			}
		}
		if (wearing(player, "garden_heart_overalls")) {
			long[] combo = COMBO.get(player);
			long now = Tasks.tick();
			combo[1] = nextCombo(now - combo[0], (int) combo[1]);
			combo[0] = now;
		}
		if (Gear.setForm(player, "tiller") > 0 && ++CROP_COUNT.get(player)[0] >= MURMURATION_EVERY) {
			CROP_COUNT.get(player)[0] = 0;
			murmuration(player);
		}
	}

	private static void countCrop(ServerPlayer player) {
		ItemStack hoe = player.getMainHandItem();
		int crops = ItemData.of(hoe).extra().getIntOr(CROPS_KEY, 0) + 1;
		ItemData.editExtra(hoe, extra -> extra.putInt(CROPS_KEY, crops));
		if (crops % TALLY_STEP == 0) {
			PlayerStats.invalidate(player);
		}
	}

	/** Puts one of the harvest's own seeds back into the soil; without a seed among the drops nothing is replanted. */
	private static void replant(Gathering.Harvest harvest) {
		for (ItemStack drop : harvest.drops()) {
			if (drop.isEmpty() || Block.byItem(drop.getItem()) != harvest.state().getBlock()) {
				continue;
			}
			ServerLevel level = harvest.player().level();
			BlockPos pos = harvest.pos();
			BlockState young = youngest(harvest.state());
			seedFall(level, pos, new ItemStack(drop.getItem()));
			drop.shrink(1);
			harvest.drops().removeIf(ItemStack::isEmpty);
			Tasks.later(2, () -> {
				if (level.getBlockState(pos).isAir() && young.canSurvive(level, pos)) {
					level.setBlock(pos, young, Block.UPDATE_ALL);
				}
			});
			return;
		}
	}

	private static BlockState youngest(BlockState state) {
		if (state.getBlock() instanceof CropBlock crop) {
			return crop.getStateForAge(0);
		}
		for (IntegerProperty age : List.of(BlockStateProperties.AGE_3, BlockStateProperties.AGE_2)) {
			if (state.hasProperty(age)) {
				return state.setValue(age, 0);
			}
		}
		return state;
	}

	private static void seedFall(ServerLevel level, BlockPos pos, ItemStack seed) {
		Scene scene = Scene.at(level, Vec3.atCenterOf(pos)).budget(SceneVfx.Kind.COSMETIC, 1).lifetime(14);
		DisplayElement element = scene.add(Displays.fullBright(Displays.item(seed, Xf.at(0, 0.9, 0).scale(0.4f))));
		scene.at(1, () -> scene.tween(element, Xf.at(0, -0.35, 0).scale(0.4f), 5));
		scene.start();
	}

	/** Harvests the ripe crops of the same kind in the 3x3 around the one just broken; they replant like it did. */
	private static void sweep(Gathering.Harvest harvest) {
		ServerPlayer player = harvest.player();
		ServerLevel level = player.level();
		Block block = harvest.state().getBlock();
		List<BlockPos> ripe = new ArrayList<>();
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				BlockPos pos = harvest.pos().offset(dx, 0, dz);
				BlockState state = level.getBlockState(pos);
				if ((dx != 0 || dz != 0) && state.getBlock() == block && GatherBlocks.mature(state)) {
					ripe.add(pos);
				}
			}
		}
		if (ripe.isEmpty()) {
			return;
		}
		Gear.slash(player, 0x55DD55, 2.6, 150);
		Chain.breakAll(player, "bountiful_hoe", ripe, 1, true, state -> state.getBlock() == block && GatherBlocks.mature(state), pos -> { });
	}

	/** Six crows swoop over the 5x5 around the player and take every ripe crop in it. */
	private static void murmuration(ServerPlayer player) {
		ServerLevel level = player.level();
		BlockPos centre = player.blockPosition();
		List<BlockPos> ripe = new ArrayList<>();
		for (BlockPos pos : BlockPos.betweenClosed(centre.offset(-2, -1, -2), centre.offset(2, 1, 2))) {
			BlockState state = level.getBlockState(pos);
			if (GatherBlocks.isAgeCrop(state) && GatherBlocks.mature(state)) {
				ripe.add(pos.immutable());
			}
		}
		crows(level, centre, ripe);
		if (!ripe.isEmpty()) {
			// The crows arrive first.
			Tasks.later(10, () -> Chain.breakAll(player, null, ripe, 1, true, state -> GatherBlocks.isAgeCrop(state) && GatherBlocks.mature(state), pos -> { }));
		}
	}

	private static void crows(ServerLevel level, BlockPos centre, List<BlockPos> ripe) {
		Vec3 anchor = Vec3.atBottomCenterOf(centre);
		Scene scene = Scene.at(level, anchor).budget(SceneVfx.Kind.COSMETIC, CROWS).lifetime(44);
		List<DisplayElement> birds = new ArrayList<>();
		for (int i = 0; i < CROWS; i++) {
			birds.add(scene.add(Displays.item(new ItemStack(Items.DYE.black()), Xf.at(crowPath(i, ripe, anchor, 0)).scale(0.6f))));
		}
		int[] frame = {0};
		scene.every(4, () -> {
			frame[0]++;
			for (int i = 0; i < CROWS; i++) {
				float flap = frame[0] % 2 == 0 ? 35 : -35;
				scene.tween(birds.get(i), Xf.at(crowPath(i, ripe, anchor, frame[0])).rotZ(flap).scale(0.6f), 4);
			}
		});
		Sfx.play(level, anchor, SoundEvents.PARROT_FLY, 1f, 0.6f);
		scene.start();
	}

	/** Where crow {@code i} is on a given wingbeat, relative to the scene: in from the sky, over two crops, then away. */
	private static Vec3 crowPath(int i, List<BlockPos> ripe, Vec3 anchor, int frame) {
		double angle = Math.PI * 2 * i / CROWS;
		Vec3 sky = new Vec3(Math.cos(angle) * 7, 6, Math.sin(angle) * 7);
		if (ripe.isEmpty()) {
			return sky;
		}
		Vec3 first = Vec3.atBottomCenterOf(ripe.get(i % ripe.size())).subtract(anchor).add(0, 0.8, 0);
		Vec3 second = Vec3.atBottomCenterOf(ripe.get((i + CROWS) % ripe.size())).subtract(anchor).add(0, 0.8, 0);
		if (frame <= 3) {
			return sky.lerp(first, frame / 3.0);
		}
		if (frame <= 5) {
			return first.lerp(second, (frame - 3) / 2.0);
		}
		return second.lerp(sky.scale(1.3), Math.min(1, (frame - 5) / 3.0));
	}

	/** Every crop within 5 blocks grows one stage while the wearer has been harvesting. */
	public static boolean heartbeat(AbilityUse use) {
		ServerPlayer player = use.player();
		long[] combo = COMBO.get(player);
		HEART.show(player, true, FarmAbilities::heartScene);
		long now = Tasks.tick();
		if (combo[0] > 0 && now - combo[0] <= BLOOM_WINDOW && now >= combo[2]) {
			combo[2] = now + BLOOM_COOLDOWN;
			bloom(player);
		}
		return false;
	}

	private static void bloom(ServerPlayer player) {
		ServerLevel level = player.level();
		BlockPos centre = player.blockPosition();
		List<Vec3> grown = new ArrayList<>();
		for (BlockPos pos : BlockPos.betweenClosed(centre.offset(-BLOOM_RADIUS, -2, -BLOOM_RADIUS), centre.offset(BLOOM_RADIUS, 2, BLOOM_RADIUS))) {
			if (pos.distSqr(centre) <= BLOOM_RADIUS * BLOOM_RADIUS && mayChange(player, pos) && grow(level, pos)) {
				grown.add(Vec3.atBottomCenterOf(pos));
			}
		}
		Vec3 base = player.position();
		Burst.sphere(level, base.add(0, 0.5, 0), BLOOM_RADIUS, Displays.glass(0x55CC55), new Burst.Options(48, 8, 3, 8, 0.45f));
		Sfx.play(level, base, SoundEvents.BONE_MEAL_USE, 1f, 0.8f);
		for (int i = 0; i < Math.min(8, grown.size()); i++) {
			flower(level, grown.get(i), (i % 2 == 0 ? Blocks.POPPY : Blocks.DANDELION).defaultBlockState());
		}
	}

	/** Asked for many blocks at once, so a claim that says no is passed over without a word. */
	private static boolean mayChange(ServerPlayer player, BlockPos pos) {
		return !Protection.evaluate(Protection.Query.block(Protection.Action.BREAK, player, pos.immutable())).denied();
	}

	/** One growth stage, or false when the block is not a crop or is already ripe. */
	private static boolean grow(ServerLevel level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		if (state.getBlock() instanceof CropBlock crop && !crop.isMaxAge(state)) {
			level.setBlock(pos, crop.getStateForAge(crop.getAge(state) + 1), Block.UPDATE_CLIENTS);
			return true;
		}
		if (state.is(Blocks.NETHER_WART) && state.getValue(BlockStateProperties.AGE_3) < 3) {
			level.setBlock(pos, state.setValue(BlockStateProperties.AGE_3, state.getValue(BlockStateProperties.AGE_3) + 1), Block.UPDATE_CLIENTS);
			return true;
		}
		return false;
	}

	private static void flower(ServerLevel level, Vec3 at, BlockState bloom) {
		Scene scene = Scene.at(level, at).budget(SceneVfx.Kind.COSMETIC, 1).lifetime(26);
		DisplayElement element = scene.add(Displays.fullBright(Displays.block(bloom, Xf.at(0, -0.5, 0).scale(0.5f).centered())));
		scene.at(1, () -> scene.tween(element, Xf.at(0, 0.3, 0).scale(0.5f).centered(), 6));
		scene.at(18, () -> scene.tween(element, Xf.at(0, -0.5, 0).scale(0.1f).centered(), 6));
		scene.start();
	}

	/** A heart at the hip. It beats faster as the combo climbs. */
	private static Scene heartScene(ServerPlayer player) {
		Scene scene = Scene.on(player).budget(SceneVfx.Kind.COSMETIC, 1);
		ItemDisplayElement heart = Displays.fullBright(Displays.item(new ItemStack(Items.APPLE), Xf.identity().scale(0.4f)));
		heart.setOverridePos(hip(player));
		heart.setTeleportDuration(3);
		scene.add(heart);
		int[] beat = {0};
		scene.every(3, () -> {
			long[] combo = COMBO.peek(player.getUUID());
			long now = Tasks.tick();
			int level = combo == null || now - combo[0] > COMBO_IDLE_TICKS ? 0 : (int) combo[1];
			beat[0]++;
			boolean pulse = beat[0] % Math.max(1, beatPeriod(level) / 3) == 0;
			Vec3 at = hip(player);
			heart.setOverridePos(at);
			scene.tween(heart, Xf.identity().scale(pulse ? 0.58f : 0.4f), 3);
			if (pulse && level > 0) {
				player.level().sendParticles(ParticleTypes.HEART, at.x, at.y + 0.3, at.z, 1, 0.1, 0.1, 0.1, 0);
			}
		});
		return scene.start();
	}

	private static Vec3 hip(ServerPlayer player) {
		double yaw = Math.toRadians(player.getYRot());
		return player.position().add(-Math.cos(yaw) * 0.6, 0.95, -Math.sin(yaw) * 0.6);
	}

	/** The Harvest Moon set bonus, once a second: the extra fortune at night and the pale moon over the wearer. */
	public static void harvestMoon(ServerPlayer player) {
		boolean night = player.level().dimension() == net.minecraft.world.level.Level.OVERWORLD && isNight(player.level().getOverworldClockTime());
		Buffs.set(player, "harvest_moon", night, StatMap.of(FARMING_FORTUNE, MOON_FORTUNE), "harvestwarden");
		MOON.show(player, night, FarmAbilities::moonScene);
	}

	private static Scene moonScene(ServerPlayer player) {
		ItemStack moon = new ItemStack(Items.CONCRETE.white());
		moon.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
		Scene scene = Scene.on(player).budget(SceneVfx.Kind.COSMETIC, 1);
		DisplayElement orb = scene.add(Displays.glow(Displays.fullBright(Displays.item(moon, Xf.identity().scale(0.5f))), 0xDDE6FF), 0, 2.4, 0);
		boolean[] high = {false};
		scene.every(20, () -> {
			high[0] = !high[0];
			scene.tween(orb, Xf.at(0, high[0] ? 0.15 : 0, 0).scale(0.5f), 20);
		});
		return scene.start();
	}
}
