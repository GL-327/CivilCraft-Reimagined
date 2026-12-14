package com.civilcraft.world.season;

import com.civilcraft.core.Perms;
import com.civilcraft.core.Tasks;
import com.civilcraft.core.data.JsonStore;
import com.civilcraft.core.config.Config;
import com.civilcraft.core.hud.Sidebar;
import com.civilcraft.core.text.Sys;
import com.civilcraft.core.text.Txt;
import com.civilcraft.economy.MarketMakerService;
import com.civilcraft.gather.Breeding;
import com.civilcraft.gather.Gathering;
import com.civilcraft.items.relic.Relics;
import com.civilcraft.mobs.Danger;
import com.civilcraft.mobs.Loot;
import com.civilcraft.skills.SkillData;
import com.civilcraft.stats.PlayerStats;
import com.civilcraft.stats.Stat;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.world.rift.Rifts;
import com.civilcraft.world.station.NoticeBoard;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.commands.suggestions.SuggestionProviders;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The year: four seasons of seven real days that start on Monday 00:00 server time. The season is a pure function of
 * the date, a stored shift (set by {@code /cca season set}) and the configured length, so a restart changes nothing.
 */
public final class Seasons {
	public static class State {
		public int shift;
		public @Nullable String announced;
	}

	private static final JsonStore<State> STORE = JsonStore.open("seasons.json", State.class, State::new);
	/** 1970-01-05, the first Monday after the epoch. */
	@FunctionalInterface
	public interface GrowthFactor {
		double at(ServerLevel level, BlockPos pos);
	}

	private static final List<GrowthFactor> GROWTH = new ArrayList<>();
	private static final long FIRST_MONDAY = 4;
	private static final double BEE_CHANCE = 0.0003;
	private static final int SKY_PULSES = 8;

	/** The clock the cycle reads; tests replace it. */
	static Clock clock = Clock.systemDefaultZone();
	private static @Nullable Season current;
	private static long currentStart;
	private static boolean extraRunning;

	private Seasons() {
	}

	/** The season on {@code epochDay}; seasons begin on the first Monday and last {@code lengthDays} each. */
	public static Season at(long epochDay, int lengthDays, int shift) {
		long period = Math.floorDiv(epochDay - FIRST_MONDAY, (long) Math.max(1, lengthDays));
		return Season.values()[(int) Math.floorMod(period + shift, (long) Season.values().length)];
	}

	/** The epoch day the season on {@code epochDay} began. */
	public static long startOf(long epochDay, int lengthDays) {
		int length = Math.max(1, lengthDays);
		return FIRST_MONDAY + Math.floorDiv(epochDay - FIRST_MONDAY, (long) length) * length;
	}

	/** The shift that makes {@code wanted} the season on {@code epochDay}. */
	public static int shiftFor(Season wanted, long epochDay, int lengthDays) {
		return Math.floorMod(wanted.ordinal() - at(epochDay, lengthDays, 0).ordinal(), Season.values().length);
	}

	/** The running season, or null before a server has started. */
	public static @Nullable Season current() {
		return current;
	}

	/** Whole days until the next season begins, counting today. */
	public static long daysLeft() {
		int length = Config.get().seasonLengthDays;
		return currentStart + Math.max(1, length) - today();
	}

	public static void set(Season season) {
		State state = STORE.get();
		state.shift = shiftFor(season, today(), Config.get().seasonLengthDays);
		STORE.markDirty();
		refresh();
	}

	public static void init() {
		Rifts.addTypeWeight(type -> current == null ? 1 : current.riftWeight(type.id));
		Gathering.addFortune(harvest -> current != null && harvest.kind().fortune == current.stat ? current.fortune : 0);
		PlayerStats.addSource((player, out) -> {
			Season season = current;
			if (season != null && season.stat == Stat.FISHING_SPEED) {
				out.add(Stat.FISHING_SPEED, season.fortune);
			}
			if (season != null) {
				out.add(Stat.SEA_CREATURE_CHANCE, season.extra(Stat.SEA_CREATURE_CHANCE));
			}
		});
		MarketMakerService.addPressure(id -> current == null ? 1.0 : current.price(id));
		Relics.setSeason(() -> current == null ? null : new Relics.Season(current.stat, current.activity));
		Danger.addTierBonus(() -> current == null ? 0 : current.tierBonus());
		Breeding.BRED.register(Seasons::quickenBreeding);
		Gathering.HARVEST.register(harvest -> {
			if (current == Season.BLOOMTIDE && harvest.kind() == Gathering.Kind.FARMING && ThreadLocalRandom.current().nextDouble() < BEE_CHANCE) {
				ItemStack bee = Loot.resolve("pet_hivekeeper_bee", 1);
				if (bee != null) {
					Gathering.give(harvest.player(), bee);
				}
			}
		});
		Sidebar.addLine(5, player -> current == null ? null : Txt.of("&7Season " + current.colour + current.title + " &8(" + daysLeft() + "d)"));
		NoticeBoard.addLine(5, () -> current == null ? Component.empty()
			: Txt.of("&7Season " + current.colour + current.title + " &8- " + daysLeft() + " days left"));
		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			refresh();
			Tasks.every(20, Seasons::tick);
		});
		CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) -> dispatcher.register(Commands.literal("cca")
			.then(Commands.literal("season").requires(Perms.admin())
				.then(Commands.literal("set").then(Commands.argument("season", StringArgument.word())
					.suggests(SuggestionProviders.serverOnly((server, c, b) -> {
						for (Season season : Season.values()) {
							b.suggest(season.name().toLowerCase(Locale.ROOT));
						}
						return b.buildFuture();
					}))
					.executes(c -> {
						String name = StringArgument.getString(c, "season").toUpperCase(Locale.ROOT);
						Season season;
						try {
							season = Season.valueOf(name);
						} catch (IllegalArgumentException e) {
							c.getSource().sendFailure(Component.literal("Seasons: bloomtide, highsun, emberfall, deepfrost."));
							return 0;
						}
						set(season);
						c.getSource().sendSuccess(() -> Component.literal("It is now " + season.title + "."), true);
						return 1;
					}))))));
	}

	/** Extra growth ticks (above 1) or skipped ones (below 1) for a crop block; asked by the crop mixins. */
	public static double growth(ServerLevel level, BlockPos pos, BlockState state) {
		if (level.dimension() != Level.OVERWORLD) {
			return 1;
		}
		double factor = 1;
		Season season = current;
		if (season != null) {
			Block block = state.getBlock();
			boolean fruit = block == Blocks.PUMPKIN_STEM || block == Blocks.MELON_STEM
				|| block == Blocks.ATTACHED_PUMPKIN_STEM || block == Blocks.ATTACHED_MELON_STEM;
			boolean sheltered = !level.canSeeSky(pos.above()) && level.getBrightness(LightLayer.BLOCK, pos) >= 9;
			factor = season.growth(sheltered, fruit);
		}
		for (GrowthFactor extra : GROWTH) {
			factor *= extra.at(level, pos);
		}
		return factor;
	}

	/** Crises and other events that slow or speed crops (0.5 is half as fast) everywhere or in places; multiplied with the season's. */
	public static void addGrowthFactor(GrowthFactor factor) {
		GROWTH.add(factor);
	}

	/** True when this random tick of a crop should be lost (Deepfrost, outside a roofed, lit space). */
	public static boolean skipsGrowth(ServerLevel level, BlockPos pos, BlockState state, RandomSource random) {
		return !extraRunning && growth(level, pos, state) < 1 && random.nextDouble() >= growth(level, pos, state);
	}

	/** True when a crop should grow once more right after this tick; the caller must end it with {@link #endExtraGrowth}. */
	public static boolean extraGrowth(ServerLevel level, BlockPos pos, BlockState state, RandomSource random) {
		double factor = extraRunning ? 1 : growth(level, pos, state);
		if (factor > 1 && random.nextDouble() < factor - 1) {
			extraRunning = true;
			return true;
		}
		return false;
	}

	public static void endExtraGrowth() {
		extraRunning = false;
	}

	private static void tick() {
		refresh();
		Season season = current;
		if (season == null) {
			return;
		}
		for (ServerPlayer player : Tasks.server().getPlayerList().getPlayers()) {
			ServerLevel level = player.level();
			if (level.dimension() != Level.OVERWORLD) {
				continue;
			}
			if (season.drainsDesertHunger() && level.getBiome(player.blockPosition()).is(Biomes.DESERT)) {
				// Vanilla keeps its exhaustion private; this is about half of what sprinting, walking and standing cost.
				player.getFoodData().addExhaustion(player.isSprinting() ? 0.28f : player.getDeltaMovement().horizontalDistanceSqr() > 0.0025 ? 0.05f : 0.02f);
			}
			if (season.snows() && level.canSeeSky(player.blockPosition()) && level.getBiome(player.blockPosition()).value().getBaseTemperature() <= 0.95f) {
				Vec3 at = player.position();
				level.sendParticles(ParticleTypes.SNOWFLAKE, at.x, at.y + 6, at.z, 18, 8, 3, 8, 0.02);
			}
		}
	}

	/** Recomputes the season; on a change it announces it, runs the sky effect and re-reads everyone's stats. */
	private static void refresh() {
		State state = STORE.get();
		int length = Config.get().seasonLengthDays;
		long today = today();
		Season now = at(today, length, state.shift);
		currentStart = startOf(today, length);
		SkillData.seasonStartDay = currentStart;
		current = now;
		if (now.name().equals(state.announced)) {
			return;
		}
		boolean first = state.announced == null;
		state.announced = now.name();
		STORE.markDirty();
		for (ServerPlayer player : Tasks.server().getPlayerList().getPlayers()) {
			PlayerStats.invalidate(player);
		}
		if (!first) {
			announce(now);
		}
	}

	private static void announce(Season season) {
		Sys.broadcast("The year has turned. " + season.title + ", day 1 of " + Config.get().seasonLengthDays + ".");
		int colour = season.stat == Stat.FARMING_FORTUNE ? 0x7BE06B : season.stat == Stat.FISHING_SPEED ? 0xFFE066
			: season.stat == Stat.FORAGING_FORTUNE ? 0xFF8A33 : 0x9BE3FF;
		for (ServerPlayer player : Tasks.server().getPlayerList().getPlayers()) {
			Txt.title(player, season.colour + season.title, "&7" + season.title + " has begun", 10, 50, 20);
			for (int i = 0; i < SKY_PULSES; i++) {
				Tasks.later(i * 10, () -> {
					ServerLevel level = player.level();
					Vec3 at = player.position();
					level.sendParticles(ColorParticleOption.create(ParticleTypes.ENTITY_EFFECT, colour), at.x, at.y + 14, at.z, 70, 14, 2, 14, 0);
				});
			}
			Sfx.play(player.level(), player.position(), SoundEvents.AMETHYST_BLOCK_RESONATE, 1.5f, 0.8f);
		}
	}

	/** Breeding leaves a 5-minute cooldown on the pair; this halves it for the parents that just bred. */
	private static void quickenBreeding(ServerPlayer player, Animal parent) {
		if (current == null || !current.breedsDouble()) {
			return;
		}
		Tasks.later(1, () -> {
			List<Animal> pair = parent.level().getEntitiesOfClass(Animal.class, new AABB(parent.blockPosition()).inflate(4), a -> a.getAge() > 5_990);
			for (Animal animal : pair) {
				animal.setAge(animal.getAge() / 2);
			}
		});
	}

	private static long today() {
		return LocalDate.now(clock).toEpochDay();
	}
}
