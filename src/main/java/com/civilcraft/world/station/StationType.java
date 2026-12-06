package com.civilcraft.world.station;

import com.civilcraft.vfx.Scene;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.level.block.Block;
import org.jspecify.annotations.Nullable;

/**
 * Declares a kind of station. Chain the settings, then hand it to {@link StationTypes#register}:
 * <pre>{@code
 * StationTypes.register(StationType.of("reforge_anvil", "&6Reforge Anvil")
 *     .block(Blocks.SMITHING_TABLE)
 *     .prompt("Reforge")
 *     .dress((host, station) -> Dressing.floatingItem(host, new ItemStack(Items.ANVIL), 0.9))
 *     .onUse((player, station) -> ReforgeAnvil.open(player, station)));
 * }</pre>
 * A type is either a block station ({@link #block}) or an NPC ({@link #npc}).
 */
public final class StationType {
	private final String id;
	private final String name;
	private @Nullable Block block;
	private @Nullable EntityType<?> body;
	private @Nullable ResourceKey<VillagerProfession> profession;
	private String prompt = "Use";
	private BiConsumer<Scene, Station> dress = (host, station) -> {
	};
	private BiConsumer<ServerPlayer, Station> use;
	private @Nullable Consumer<Station> tick;
	private @Nullable BiConsumer<ServerPlayer, Station> pickUp;
	private boolean settlements;

	private StationType(String id, String name) {
		this.id = id;
		this.name = name;
	}

	/** {@code name} is shown to players and may use {@code &} colour codes. */
	public static StationType of(String id, String name) {
		return new StationType(id, name);
	}

	/** The vanilla block the station stands on. */
	public StationType block(Block block) {
		this.block = block;
		return this;
	}

	/** A packet-only mob stands in the world instead of a block. */
	public StationType npc(EntityType<?> body) {
		this.body = body;
		return this;
	}

	/** A villager NPC with a profession. */
	public StationType npc(ResourceKey<VillagerProfession> profession) {
		this.body = EntityTypes.VILLAGER;
		this.profession = profession;
		return this;
	}

	/** The verb on the "Right-click: ..." action bar hint. */
	public StationType prompt(String verb) {
		this.prompt = verb;
		return this;
	}

	/**
	 * Builds the displays. {@code host} is a fresh scene at the station's anchor that is started once this returns; add elements
	 * to it and schedule live updates with {@code host.every(...)}. It is rebuilt each time the chunk loads, so keep
	 * no references to it. Use {@link Dressing} for the common pieces.
	 */
	public StationType dress(BiConsumer<Scene, Station> dress) {
		this.dress = dress;
		return this;
	}

	/** Runs when a player right-clicks the block, its displays, or the NPC. */
	public StationType onUse(BiConsumer<ServerPlayer, Station> use) {
		this.use = use;
		return this;
	}

	/** Runs once a second for every station of this type whose chunk is loaded. */
	public StationType tick(Consumer<Station> tick) {
		this.tick = tick;
		return this;
	}

	/** Runs when the owner or an admin picks the station up (sneak + break, or sneak + hit); a place to give an item back. */
	public StationType onPickUp(BiConsumer<ServerPlayer, Station> pickUp) {
		this.pickUp = pickUp;
		return this;
	}

	/** Lets settlements place this type; by default only admins can. */
	public StationType settlements() {
		this.settlements = true;
		return this;
	}

	public String id() {
		return id;
	}

	public String name() {
		return name;
	}

	public @Nullable Block block() {
		return block;
	}

	public @Nullable EntityType<?> body() {
		return body;
	}

	public @Nullable ResourceKey<VillagerProfession> profession() {
		return profession;
	}

	public boolean isNpc() {
		return body != null;
	}

	public String prompt() {
		return prompt;
	}

	public BiConsumer<Scene, Station> dress() {
		return dress;
	}

	public BiConsumer<ServerPlayer, Station> use() {
		return use;
	}

	public @Nullable Consumer<Station> tick() {
		return tick;
	}

	public @Nullable BiConsumer<ServerPlayer, Station> pickUp() {
		return pickUp;
	}

	public boolean settlementsMayPlace() {
		return settlements;
	}
}
