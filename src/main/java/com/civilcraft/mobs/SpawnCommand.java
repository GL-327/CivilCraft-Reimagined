package com.civilcraft.mobs;

import com.civilcraft.core.Perms;
import com.civilcraft.core.text.Txt;
import com.civilcraft.world.boss.WorldBosses;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.DoubleArgument;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.commands.suggestions.SuggestionProviders;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Admin {@code /spawnCC} (and {@code /spawncc}) command:
 * spawns any CivilCraft-only custom mob (bosses, slayers, sea creatures, rift mobs, quarries, keepers, siege mobs)
 * OR any vanilla mob with custom Level, Tier (0 to 10), Count, Max HP, Damage and Scale.
 */
public final class SpawnCommand {
	private static final String[] ALIASES = {"spawnCC", "spawncc"};
	private static final int MAX_COUNT = 25;
	/** Vanilla {@link Mob} entity types whose {@link MobCategory} is MISC but are still valid mobs to spawn. */
	private static final java.util.Set<String> EXTRA_VANILLA_MOBS = java.util.Set.of(
		"iron_golem", "snow_golem", "villager", "wandering_trader", "allay");
	private static final DynamicCommandExceptionType UNKNOWN_MOB = new DynamicCommandExceptionType(
		id -> Component.literal("Unknown CivilCraft or vanilla mob '" + id + "'. Use /spawnCC list to browse custom mobs."));

	/** Classes whose static initializers register CivilCraft-only {@link MobType} definitions. */
	private static final String[] MOB_CLASSES = {
		"com.civilcraft.fishing.SeaCreatures",
		"com.civilcraft.mobs.example.BarrowBrute",
		"com.civilcraft.politics.crisis.Bandits",
		"com.civilcraft.settlement.siege.SiegeMobs",
		"com.civilcraft.slayer.family.EndermanSlayer",
		"com.civilcraft.slayer.family.PiglinSlayer",
		"com.civilcraft.slayer.family.SkeletonSlayer",
		"com.civilcraft.slayer.family.SlimeSlayer",
		"com.civilcraft.slayer.family.SpiderSlayer",
		"com.civilcraft.slayer.family.WardenSlayer",
		"com.civilcraft.slayer.family.ZombieSlayer",
		"com.civilcraft.slayer.understudy.Understudy",
		"com.civilcraft.world.boss.AshenWyrm",
		"com.civilcraft.world.boss.Benchmark",
		"com.civilcraft.world.boss.GaleTyrant",
		"com.civilcraft.world.boss.Highwater",
		"com.civilcraft.world.boss.SecondSun",
		"com.civilcraft.world.boss.StoneColossus",
		"com.civilcraft.world.end.EndMobs",
		"com.civilcraft.world.hunt.Quarry",
		"com.civilcraft.world.miscopy.Miscopies",
		"com.civilcraft.world.nemesis.Nemeses",
		"com.civilcraft.world.nether.NetherMobs",
		"com.civilcraft.world.rift.RiftMobs",
		"com.civilcraft.world.tunnel.run.Keeper"
	};

	private static boolean warmed;

	private SpawnCommand() {
	}

	public static void init() {
		// Before any chunk loads. A saved mob whose type is not defined yet would come back as a plain one, without its look, moves and drops.
		ServerLifecycleEvents.SERVER_STARTING.register(server -> warmMobTypes());
		CommandRegistrationCallback.EVENT.register((dispatcher, buildContext, selection) -> {
			for (String alias : ALIASES) {
				register(dispatcher, alias);
			}
		});
	}

	/** Ensures all CivilCraft-only mob classes have run their static registrations so tab-complete and list are complete. */
	static synchronized void warmMobTypes() {
		if (warmed) {
			return;
		}
		warmed = true;
		for (String name : MOB_CLASSES) {
			try {
				Class.forName(name, true, SpawnCommand.class.getClassLoader());
			} catch (Throwable e) {
				com.civilcraft.CivilCraft.LOGGER.warn("The mobs of {} are not available: {}", name, e.toString());
				// Some modules may not be present in minimal unit test contexts; keep loading the rest.
			}
		}
	}

	private static void register(CommandDispatcher<CommandSourceStack> dispatcher, String rootName) {
		LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal(rootName)
			.requires(Perms.admin())
			.executes(ctx -> showUsage(ctx.getSource()))
			.then(Commands.literal("list")
				.executes(ctx -> listCustom(ctx.getSource(), null))
				.then(Commands.argument("filter", StringArgument.word())
					.executes(ctx -> listCustom(ctx.getSource(), StringArgument.getString(ctx, "filter")))))
			.then(Commands.literal("boss")
				.then(Commands.argument("bossId", StringArgument.word())
					.suggests(SuggestionProviders.serverOnly((server, ctx, builder) -> SuggestionContext.suggest(WorldBosses.ALL.stream().map(WorldBosses.Def::id), builder)))
					.executes(ctx -> spawnBossFight(ctx.getSource(), StringArgument.getString(ctx, "bossId")))))
			.then(Commands.argument("mob", StringArgument.word())
				.suggests(SuggestionProviders.serverOnly((server, ctx, builder) -> suggestMobs(ctx, builder)))
				.executes(ctx -> spawn(ctx.getSource(), StringArgument.getString(ctx, "mob"), null, null, 1, null, null, null))
				.then(Commands.argument("level", IntegerArgument.integer(1, 1000))
					.executes(ctx -> spawn(ctx.getSource(), StringArgument.getString(ctx, "mob"),
						IntegerArgument.getInteger(ctx, "level"), null, 1, null, null, null))
					.then(Commands.argument("tier", IntegerArgument.integer(0, MobTiers.MAX))
						.executes(ctx -> spawn(ctx.getSource(), StringArgument.getString(ctx, "mob"),
							IntegerArgument.getInteger(ctx, "level"), IntegerArgument.getInteger(ctx, "tier"), 1, null, null, null))
						.then(Commands.argument("count", IntegerArgument.integer(1, MAX_COUNT))
							.executes(ctx -> spawn(ctx.getSource(), StringArgument.getString(ctx, "mob"),
								IntegerArgument.getInteger(ctx, "level"), IntegerArgument.getInteger(ctx, "tier"),
								IntegerArgument.getInteger(ctx, "count"), null, null, null))
							.then(Commands.argument("hp", DoubleArgument.doubleArg(1))
								.executes(ctx -> spawn(ctx.getSource(), StringArgument.getString(ctx, "mob"),
									IntegerArgument.getInteger(ctx, "level"), IntegerArgument.getInteger(ctx, "tier"),
									IntegerArgument.getInteger(ctx, "count"), DoubleArgument.getDouble(ctx, "hp"), null, null))
								.then(Commands.argument("damage", DoubleArgument.doubleArg(0))
									.executes(ctx -> spawn(ctx.getSource(), StringArgument.getString(ctx, "mob"),
										IntegerArgument.getInteger(ctx, "level"), IntegerArgument.getInteger(ctx, "tier"),
										IntegerArgument.getInteger(ctx, "count"), DoubleArgument.getDouble(ctx, "hp"),
										DoubleArgument.getDouble(ctx, "damage"), null))
									.then(Commands.argument("scale", DoubleArgument.doubleArg(0.2, 8.0))
										.executes(ctx -> spawn(ctx.getSource(), StringArgument.getString(ctx, "mob"),
											IntegerArgument.getInteger(ctx, "level"), IntegerArgument.getInteger(ctx, "tier"),
											IntegerArgument.getInteger(ctx, "count"), DoubleArgument.getDouble(ctx, "hp"),
											DoubleArgument.getDouble(ctx, "damage"), DoubleArgument.getDouble(ctx, "scale"))))))))));
		dispatcher.register(root);
	}

	private static CompletableFuture<Suggestions> suggestMobs(com.mojang.brigadier.context.CommandContext<?> ctx, SuggestionsBuilder builder) {
		warmMobTypes();
		List<String> ids = new ArrayList<>();
		MobType.all().stream().map(MobType::id).sorted().forEach(ids::add);
		for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
			String path = BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath();
			if (type.getCategory() != MobCategory.MISC || EXTRA_VANILLA_MOBS.contains(path)) {
				ids.add(path);
			}
		}
		return SuggestionContext.suggest(ids, builder);
	}

	private static int showUsage(CommandSourceStack source) {
		warmMobTypes();
		source.sendSuccess(() -> Txt.of("&d&l/spawnCC &7- CivilCraft Mob Spawner (" + MobType.all().size() + " custom mobs)"), false);
		source.sendSuccess(() -> Txt.of("&f  /spawnCC <mob> [level] [tier 0-10] [count] [hp] [damage] [scale]"), false);
		source.sendSuccess(() -> Txt.of("&f  /spawnCC list [filter] &7- Browse all CivilCraft-only mobs with click-to-spawn"), false);
		source.sendSuccess(() -> Txt.of("&f  /spawnCC boss <stone_colossus|gale_tyrant|ashen_wyrm> &7- Start a full boss fight"), false);
		source.sendSuccess(() -> Txt.of("&7Tiers: &f0&7=Normal &a1&7=Enhanced &22&7=Hardened &e3&7=Vicious &64&7=Elite &c5&7=Champion &46&7=Warlord &d7&7=Mythic &68&7=Ancient &39&7=Primordial &510&7=Eternal"), false);
		return 1;
	}

	private static int listCustom(CommandSourceStack source, @Nullable String filter) {
		warmMobTypes();
		String clean = filter == null ? null : filter.toLowerCase(Locale.ROOT);
		List<MobType> matches = MobType.all().stream()
			.filter(t -> clean == null || t.id().toLowerCase(Locale.ROOT).contains(clean) || t.name().toLowerCase(Locale.ROOT).contains(clean))
			.sorted(Comparator.comparing(MobType::id))
			.toList();
		source.sendSuccess(() -> Txt.of("&d&lCivilCraft Mobs &8(" + matches.size() + (clean == null ? "" : " matching '" + filter + "'") + ")"), false);
		int shown = Math.min(matches.size(), 40);
		for (int i = 0; i < shown; i++) {
			MobType type = matches.get(i);
			MutableComponent line = Txt.of("&7- &f" + type.id() + " &8(" + type.name() + ", Lv " + type.level()
				+ ", HP " + Txt.compact(type.maxHp()) + ") ").copy();
			line.append(Txt.of("&a[Spawn]").copy().withStyle(s -> s
				.withClickEvent(new ClickEvent.RunCommand("/spawnCC " + type.id()))
				.withHoverEvent(new HoverEvent.ShowText(Txt.of("&7Click to spawn " + type.name())))));
			source.sendSuccess(() -> line, false);
		}
		if (matches.size() > shown) {
			source.sendSuccess(() -> Txt.of("&7...and " + (matches.size() - shown) + " more. Narrow with &f/spawnCC list <keyword>&7."), false);
		}
		return matches.size();
	}

	private static int spawnBossFight(CommandSourceStack source, String bossId) throws CommandSyntaxException {
		WorldBosses.Def def = WorldBosses.byId(bossId.toLowerCase(Locale.ROOT));
		if (def == null) {
			throw UNKNOWN_MOB.create(bossId);
		}
		ServerLevel level = source.getLevel();
		Vec3 at = targetPos(source);
		int participants = Math.max(1, level.players().size());
		def.factory().create(level, at, participants).start();
		source.sendSuccess(() -> Txt.of("&d&lSpawned World Boss: &f" + def.name() + " &7at your target!"), true);
		return 1;
	}

	private static int spawn(CommandSourceStack source, String rawMob, @Nullable Integer levelArg, @Nullable Integer tierArg,
		int count, @Nullable Double hpArg, @Nullable Double damageArg, @Nullable Double scaleArg) throws CommandSyntaxException {
		warmMobTypes();
		ServerLevel level = source.getLevel();
		Vec3 pos = targetPos(source);
		String key = rawMob.strip().toLowerCase(Locale.ROOT);
		if (key.startsWith("civilcraft:")) {
			key = key.substring("civilcraft:".length());
		}

		MobType custom = MobType.byId(key);
		if (custom != null) {
			int mobLevel = levelArg != null ? levelArg : custom.level();
			int tier = tierArg != null ? tierArg : 0;
			double maxHp = hpArg != null ? hpArg : scaledCustomHp(custom, mobLevel, tier);
			double damage = damageArg != null ? damageArg : scaledCustomDamage(custom, mobLevel);
			double scale = scaleArg != null ? scaleArg : custom.scale();
			for (int i = 0; i < count; i++) {
				Vec3 offset = count == 1 ? pos : pos.add((level.getRandom().nextDouble() - 0.5) * 2.5, 0, (level.getRandom().nextDouble() - 0.5) * 2.5);
				Mobs.spawnConfigured(custom, level, offset, mobLevel, tier, maxHp, damage, scale);
			}
			String tierLabel = tier > 0 ? MobTiers.tier(tier).colour() + MobTiers.tier(tier).name() + " " : "";
			source.sendSuccess(() -> Txt.of("&aSpawned &f" + count + "x &8[&7Lv " + mobLevel + "&8] " + tierLabel
				+ "&f" + custom.name() + " &7(HP: &f" + Txt.compact(maxHp) + "&7, Scale: &f" + Txt.num(scale) + "x&7)"), true);
			return count;
		}

		EntityType<? extends Mob> vanilla = resolveVanillaMob(key);
		if (vanilla == null) {
			throw UNKNOWN_MOB.create(rawMob);
		}
		int mobLevel = levelArg != null ? levelArg : 1;
		int tier = tierArg != null ? tierArg : 0;
		double hpOverride = hpArg != null ? hpArg : 0;
		double damageOverride = damageArg != null ? damageArg : 0;
		double scale = scaleArg != null ? scaleArg : 1.0;
		Mob last = null;
		for (int i = 0; i < count; i++) {
			Vec3 offset = count == 1 ? pos : pos.add((level.getRandom().nextDouble() - 0.5) * 2.5, 0, (level.getRandom().nextDouble() - 0.5) * 2.5);
			last = Mobs.spawnConfiguredVanilla(vanilla, level, offset, mobLevel, tier, hpOverride, damageOverride, scale);
		}
		double shownHp = last != null ? Mobs.maxHp(last) : hpOverride;
		String tierLabel = tier > 0 ? MobTiers.tier(tier).colour() + MobTiers.tier(tier).name() + " " : "";
		String mobName = vanilla.getDescription().getString();
		source.sendSuccess(() -> Txt.of("&aSpawned &f" + count + "x &8[&7Lv " + mobLevel + "&8] " + tierLabel
			+ "&f" + mobName + " &7(HP: &f" + Txt.compact(shownHp) + "&7, Scale: &f" + Txt.num(scale) + "x&7)"), true);
		return count;
	}

	/** Scales a CivilCraft custom mob's base HP smoothly when an admin overrides its level or tier. */
	static double scaledCustomHp(MobType type, int mobLevel, int tier) {
		double ratio = MobTiers.levelScale(mobLevel) / Math.max(1e-6, MobTiers.levelScale(type.level()));
		return Math.max(10, Math.round(type.maxHp() * ratio * MobTiers.tier(tier).hp()));
	}

	/** Scales a CivilCraft custom mob's base damage smoothly when an admin overrides its level. */
	static double scaledCustomDamage(MobType type, int mobLevel) {
		if (type.damage() <= 0) {
			return 0;
		}
		double ratio = MobTiers.levelDamage(mobLevel) / Math.max(1e-6, MobTiers.levelDamage(type.level()));
		return Math.max(1, Math.round(type.damage() * ratio));
	}

	@SuppressWarnings("unchecked")
	static @Nullable EntityType<? extends Mob> resolveVanillaMob(String key) {
		Identifier id = key.contains(":") ? Identifier.tryParse(key) : Identifier.tryParse("minecraft:" + key);
		if (id == null || !BuiltInRegistries.ENTITY_TYPE.containsKey(id)) {
			return null;
		}
		EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getValue(id);
		if (type == null || (type.getCategory() == MobCategory.MISC && !EXTRA_VANILLA_MOBS.contains(id.getPath()))) {
			return null;
		}
		// Every living mob category (MONSTER, CREATURE, AMBIENT, AXOLOTLS, UNDERGROUND_WATER_CREATURE, WATER_CREATURE, WATER_AMBIENT) extends Mob.
		return (EntityType<? extends Mob>) type;
	}

	private static Vec3 targetPos(CommandSourceStack source) {
		Entity entity = source.getEntity();
		if (entity instanceof ServerPlayer player) {
			Vec3 eye = player.getEyePosition();
			Vec3 far = eye.add(player.getLookAngle().scale(24));
			BlockHitResult hit = player.level().clip(new ClipContext(eye, far, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
			if (hit.getType() == HitResult.Type.BLOCK) {
				return Vec3.atBottomCenterOf(hit.getBlockPos().relative(hit.getDirection()));
			}
			return player.position().add(player.getLookAngle().scale(4));
		}
		return source.getPosition();
	}
}
