package com.civilcraft.world.copies.kinds;

import static com.civilcraft.stats.Stat.*;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.text.Txt;
import com.civilcraft.items.CustomItems;
import com.civilcraft.items.ItemKind;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.mobs.Loot;
import com.civilcraft.mobs.MobType;
import com.civilcraft.mobs.boss.Move;
import com.civilcraft.mobs.look.Look;
import com.civilcraft.slayer.Body;
import com.civilcraft.stats.Vitals;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Telegraph;
import com.civilcraft.world.copies.Acts;
import com.civilcraft.world.copies.Blk;
import com.civilcraft.world.copies.Copies;
import com.civilcraft.world.copies.Copy;
import com.civilcraft.world.copies.CopyBoss;
import com.civilcraft.world.copies.DeepOre;
import com.civilcraft.world.copies.Kit;
import com.civilcraft.world.copies.Landing;
import com.civilcraft.world.copies.land.Column;
import com.civilcraft.world.copies.land.Dresser;
import com.civilcraft.world.copies.land.Ground;
import com.civilcraft.world.copies.land.Land;
import com.civilcraft.world.copies.land.Noise;
import com.civilcraft.world.ore.VoidOre;
import com.civilcraft.world.structure.SiteLoot;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.Filterable;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Copy 118, Almost Nothing. There is hardly any world left. What there is comes as islands the size of a room that each keep one
 * lamp and a little furniture, and light is what holds them together: a floor whose lamp is lit stays and grows back what it lost,
 * and a floor in the dark comes apart slowly at the edges. Somebody got this far and kept a diary. The islands sit close enough to
 * bridge, a step of light forms under anybody who walks off an edge slowly and a fall ends at the last lamp that person stood by.
 */
public final class AlmostNothing extends Copy {
	private static final int LIGHT = 0xFFE8A0;
	private static final int PALE = 0xF4EEDC;
	private static final int DIM = 0x20243C;
	private static final int LAMP_RANGE = 5;
	private static final String[][] DIARY = {
		{"The Lamp", "I lit the lamp. The edge of the floor stopped crumbling. I do not know why a lamp would do that and I have decided not to ask it."},
		{"What I Have", "One tree. One lamp. One chair. Half a kitchen. The other half is somewhere I cannot walk to. I use the half I have and I am polite about it."},
		{"The Tree", "I talk to the tree. It has one fruit. I do not pick it. We both like having something to look forward to."},
		{"Small Steps", "When I walk to an edge slowly something small and bright goes under my foot. It is gone when I have left. I would like to thank whoever is doing it."},
		{"Falling", "I fell today and the last lamp I stood by put me back on the floor. It was the same lamp. It did not mention it."},
		{"Dark Floors", "A floor with no light loses a little at its edges. It does not hurt anybody. There is just less of it each time I look. I take a lantern over when I can. The floor takes it back a block at a time. I call this gardening."},
		{"Counting", "I tried to count the floors. A lamp went out and I lost my place. There are a lot. Some are close. Some are only a rumour."},
		{"The Kitchen", "Half a kitchen is a stove and a kettle and no wall for the cups. I put the cups on the floor. I make tea for one and pour a little extra. The extra goes cold. That is fine."},
		{"The Chairs", "There is a chair on every floor that has anything on it. I sit in each one for a while. They are all warm. I have not decided which one is mine."},
		{"Small Writing", "My writing is getting smaller. There is less page than there was. I will start using fewer words."},
		{"Whoever", "If you are reading this somebody got here. That is more than I planned for. Sit down. The chair is safe. Take what is useful and leave the lamp lit."},
		{"What Holds", "I worked it out. Light is what holds things. A lit floor stays. A dark floor goes soft. I have never been so sure of anything or so tired of it."},
		{"Fruit", "I found fruit on a floor by itself. I ate half. The other half is for whoever is next. I hope the floor keeps it fresh."},
		{"Distance", "The floors are further apart toward the edges. I have stopped walking that way. I walk toward the lamps."},
		{"The Name", "I have no name for this place. I call it Almost. It is almost somewhere. It is almost kind."},
		{"Noise", "No wind. No birds. Sometimes a floor settles with a sound like a cup being put down."},
		{"Shapes", "There are shapes on the far floors. They stand and look at my lamp. They do not come over. I tell myself they are only looking."},
		{"Mending", "I carried a torch to a floor that had lost its edge. By evening most of the edge was back. I say most of it every time. It is true every time."},
		{"Hours", "There is no day here. I eat when I am hungry and sleep when the lamp gets low. This has worked out to about three of each."},
		{"Thanks", "To whoever makes the steps of light: it is a kindness. Please do not stop."},
		{"Lost Things", "Things that were lost end up on floors like this one. I have found a glove and a staircase and most of a Tuesday. I kept the glove."},
		{"Orders", "There are no orders here. I miss them a little. I wrote myself one. It says keep the lamp lit. I follow it well."},
		{"The Ledge", "I sat with my feet over the edge today. The light under them held. I swung them. It held that too."},
		{"Plan", "I mean to walk to the bright part. It is a long way. I will leave a lamp lit every few floors so the way back stays there."},
		{"The Collector", "Something goes about picking up what comes loose from the dark floors. It is made of all of it. I think it is lonely. I leave it a cup."},
		{"Last Page", "I am running out of page. So I will say the useful thing. The light is on. Keep it on."},
	};
	private static final Map<UUID, BlockPos> LAST = new ConcurrentHashMap<>();
	private static final Map<UUID, Vec3> SEEN = new ConcurrentHashMap<>();
	private static final Map<UUID, Vec3> PREV = new ConcurrentHashMap<>();
	private static boolean ticking;
	private static MobType dimmer;
	private static MobType glimmer;
	private static MobType gap;
	private static MobType body;

	public AlmostNothing() {
		super("118", "Almost Nothing", -98, 0xF4E7B8);
	}

	@Override
	public String arrival() {
		return "Reading: almost none. A floor the size of a room, a lamp and a lot of dark.";
	}

	@Override
	public List<String> biomes() {
		return List.of("kept_lawn", "spare_room", "the_dim", "first_light");
	}

	@Override
	public List<String> rock() {
		return List.of("cc:backing_stone", "cc:leftover_turf", "cc:dust_floor");
	}

	@Override
	public String bossPlace() {
		return "almost_the_wide_floor";
	}

	@Override
	public int siteSpacing() {
		return 150;
	}

	/** Everything stands on a floor that has its own root and nothing under it, so a structure may hang over the dark. */
	@Override
	public boolean floats() {
		return true;
	}

	/** The wide floor is one block thick and two under it, and it is set into the ground height so the floor is level with the islands. */
	@Override
	public int bossSink() {
		return 2;
	}

	@Override
	public @Nullable BlockPos arrivalHint() {
		return new BlockPos(2, 0, 1);
	}

	@Override
	public Land land(long seed, Ground original) {
		return Field.of(seed);
	}

	// ---------------------------------------------------------------- what the dark does and what the light does

	@Override
	public void breathe(ServerPlayer player, ServerLevel level) {
		Field field = Field.of(level.getSeed());
		rememberLamp(player, level, field);
		if (carryingLight(player)) {
			lightLamps(level, player.position(), LAMP_RANGE);
		}
		Vec3 before = PREV.put(player.getUUID(), player.position());
		boolean dropped = before != null && before.y - player.getY() > 4 && !player.onGround() && !player.getAbilities().flying;
		if (player.getY() < level.getMinY() + 6 && !player.getAbilities().flying || dropped && nothingBelow(level, player.blockPosition(), 40)) {
			rescue(player, level, field);
			return;
		}
		upkeep(level, field, player);
	}

	/** A person who is on a floor and near its lamp is somebody the lamp will remember. */
	private static void rememberLamp(ServerPlayer player, ServerLevel level, Field field) {
		if (!player.onGround()) {
			return;
		}
		for (Field.Island o : field.within(player.getX(), player.getZ(), 7)) {
			if (Math.hypot(player.getX() - o.x() - 0.5, player.getZ() - o.z() - 0.5) < 6 && Math.abs(player.getY() - (o.top() + 1)) < 4) {
				LAST.put(player.getUUID(), player.blockPosition());
				return;
			}
		}
	}

	private static boolean nothingBelow(ServerLevel level, BlockPos from, int depth) {
		for (int dy = 1; dy <= depth; dy++) {
			BlockPos pos = from.below(dy);
			if (pos.getY() <= level.getMinY()) {
				return true;
			}
			if (!level.getBlockState(pos).isAir()) {
				return false;
			}
		}
		return true;
	}

	/** Back to the last lamp the person stood by, or to the first floor when that one has gone. */
	private static void rescue(ServerPlayer player, ServerLevel level, Field field) {
		BlockPos spot = LAST.get(player.getUUID());
		BlockPos safe = null;
		if (spot != null) {
			level.getChunk(spot.getX() >> 4, spot.getZ() >> 4);
			safe = Landing.safe(level, spot) ? spot : Landing.near(level, spot.getX(), spot.getZ(), 8, at -> true);
		}
		if (safe == null) {
			level.getChunk(0, 0);
			safe = Landing.near(level, 2, 1, 8, at -> true);
		}
		if (safe == null) {
			return;
		}
		player.teleportTo(level, safe.getX() + 0.5, safe.getY(), safe.getZ() + 0.5, Set.of(), player.getYRot(), player.getXRot(), true);
		player.resetFallDistance();
		Acts.effect(player, MobEffects.SLOW_FALLING, 3, 0);
		PREV.remove(player.getUUID());
		Txt.actionBar(player, "&7The last lamp you stood by has you.");
		Acts.sound(player, "block.amethyst_block.chime", 1.0, 0.7);
		Sfx.burst(level, player.position().add(0, 1, 0), ParticleTypes.END_ROD, 16, 0.15);
	}

	private static boolean carryingLight(ServerPlayer player) {
		for (ItemStack stack : new ItemStack[] {player.getMainHandItem(), player.getOffhandItem()}) {
			if (stack.isEmpty()) {
				continue;
			}
			if (stack.getItem() instanceof BlockItem block && block.getBlock().defaultBlockState().getLightEmission() >= 7) {
				return true;
			}
			String id = CustomItems.idOf(stack);
			if (id != null && id.contains("lastlight")) {
				return true;
			}
		}
		return false;
	}

	private static boolean lit(ServerLevel level, BlockPos lamp) {
		return level.getBrightness(LightLayer.BLOCK, lamp) >= 8;
	}

	/** Lights every dark lamp within {@code radius} of a point. Returns how many it lit. */
	private static int lightLamps(ServerLevel level, Vec3 at, double radius) {
		int lit = 0;
		for (Field.Island o : Field.of(level.getSeed()).within(at.x, at.z, radius)) {
			BlockPos lamp = o.lamp();
			if (lamp.distToCenterSqr(at.x, at.y, at.z) > radius * radius || !level.hasChunkAt(lamp)) {
				continue;
			}
			BlockState state = level.getBlockState(lamp);
			if (state.is(Blocks.CANDLE) && !state.getValue(BlockStateProperties.LIT)) {
				level.setBlock(lamp, state.setValue(BlockStateProperties.LIT, true), 3);
				level.sendParticles(ParticleTypes.END_ROD, lamp.getX() + 0.5, lamp.getY() + 0.8, lamp.getZ() + 0.5, 12, 0.3, 0.3, 0.3, 0.02);
				Acts.sound(level, Vec3.atCenterOf(lamp), "item.flintandsteel.use", 1.0, 1.2);
				lit++;
			}
		}
		return lit;
	}

	/** A floor with a lit lamp grows back what it lost. A floor in the dark loses a block now and then, from its edge and never its middle. */
	private static void upkeep(ServerLevel level, Field field, ServerPlayer player) {
		RandomSource random = level.getRandom();
		BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
		for (Field.Island o : field.within(player.getX(), player.getZ(), 26)) {
			BlockPos lamp = o.lamp();
			if (!level.hasChunkAt(lamp)) {
				continue;
			}
			boolean lit = lit(level, lamp);
			for (int tries = 0; tries < (lit ? 4 : 1); tries++) {
				if (!lit && random.nextInt(3) != 0) {
					continue;
				}
				double angle = random.nextDouble() * Math.PI * 2, far = (lit ? random.nextDouble() : 0.5 + random.nextDouble() * 0.5) * o.r() * 1.1;
				int x = (int) Math.round(o.x() + Math.cos(angle) * far), z = (int) Math.round(o.z() + Math.sin(angle) * far);
				Field.Shape shape = field.shape(o, x, z);
				if (shape == null || !lit && shape.rho() < 0.45) {
					continue;
				}
				for (int y = shape.surface(); y >= shape.bottom(); y--) {
					BlockState was = field.original(o, x, y, z, shape);
					at.set(x, y, z);
					BlockState now = level.getBlockState(at);
					if (lit && now.isAir() && !was.isAir()) {
						level.setBlock(at, was, 3);
						level.sendParticles(ParticleTypes.END_ROD, x + 0.5, y + 1.0, z + 0.5, 4, 0.3, 0.2, 0.3, 0.01);
						break;
					}
					if (!lit && now.is(was.getBlock()) && !now.isAir()) {
						level.setBlock(at, Blocks.AIR.defaultBlockState(), 3);
						level.sendParticles(ParticleTypes.ASH, x + 0.5, y + 0.5, z + 0.5, 8, 0.4, 0.4, 0.4, 0.02);
						break;
					}
				}
			}
		}
	}

	/** Anybody who is walking slowly and has run out of floor under the middle of themselves is given one more step of light. */
	private static void steps() {
		for (ServerPlayer player : Tasks.server().getPlayerList().getPlayers()) {
			ServerLevel level = player.level();
			if (!(Copies.of(level) instanceof AlmostNothing) || !player.isAlive() || player.isSpectator()) {
				SEEN.remove(player.getUUID());
				continue;
			}
			Vec3 now = player.position(), before = SEEN.put(player.getUUID(), now);
			if (before == null || !player.onGround()) {
				continue;
			}
			double speed = Math.hypot(now.x - before.x, now.z - before.z) / 2.0;
			BlockPos under = BlockPos.containing(now.x, now.y - 0.5, now.z);
			if (speed > 0.15 || !level.getBlockState(under).isAir() || !level.hasChunkAt(under)) {
				continue;
			}
			level.setBlock(under, Blk.of("cc:light_step"), 3);
			level.sendParticles(ParticleTypes.END_ROD, under.getX() + 0.5, under.getY() + 1.0, under.getZ() + 0.5, 6, 0.3, 0.05, 0.3, 0.01);
			Acts.sound(level, Vec3.atCenterOf(under), "block.amethyst_block.step", 0.8, 1.6);
			fade(level, under, 90);
		}
	}

	/** A step goes after a few seconds, and later if somebody is still standing on it. */
	private static void fade(ServerLevel level, BlockPos pos, int ticks) {
		Tasks.later(ticks, () -> {
			if (!level.getBlockState(pos).is(Blk.of("cc:light_step").getBlock())) {
				return;
			}
			boolean held = level.players().stream().anyMatch(p -> p.isAlive() && Math.abs(p.getX() - pos.getX() - 0.5) < 1.1 && Math.abs(p.getZ() - pos.getZ() - 0.5) < 1.1
				&& p.getY() >= pos.getY() + 0.9 && p.getY() < pos.getY() + 1.6);
			if (held) {
				fade(level, pos, 40);
				return;
			}
			level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
			level.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 5, 0.3, 0.3, 0.3, 0.01);
		});
	}

	/** A diary page as a written book. */
	private static ItemStack book(String title, String text) {
		ItemStack stack = new ItemStack(Items.WRITTEN_BOOK);
		stack.set(DataComponents.WRITTEN_BOOK_CONTENT, new WrittenBookContent(Filterable.passThrough(title), "unsigned", 0,
			List.of(Filterable.passThrough((Component) Component.literal(text))), true));
		stack.set(DataComponents.CUSTOM_NAME, Txt.of("&f" + title));
		return stack;
	}

	// ---------------------------------------------------------------- the land

	/**
	 * A drift of small floors. Each cell of twelve blocks may hold one, a round slab 6 to 11 blocks across that runs down to a root
	 * and carries one lamp at its middle. The floors follow a slow height of their own, so they climb in a long way to a high place
	 * and fall to a low one, and a gap between two is never more than a long stride. Every floor has a biome's worth of furniture,
	 * one thing worth finding and a lamp that is lit or dark.
	 */
	private static final class Field extends Land {
		static final int CELL = 12;
		static final Island NONE = new Island(0, 0, 0, 0, 0, 0, false, 0, 0);
		private static final Map<Long, Field> ALL = new ConcurrentHashMap<>();

		record Island(long id, double x, double z, double r, int top, int kind, boolean lit, int find, int depth) {
			boolean real() {
				return r > 0;
			}

			int lampX() {
				return (int) Math.round(x);
			}

			int lampZ() {
				return (int) Math.round(z);
			}

			BlockPos lamp() {
				return new BlockPos(lampX(), top + 3, lampZ());
			}
		}

		record Shape(int surface, int bottom, double rho) {
		}

		private final Map<Long, Island> cells = new ConcurrentHashMap<>();
		private final BlockState turf = b("cc:leftover_turf"), back = b("cc:backing_stone"), dust = b("cc:dust_floor"), glow = b("cc:light_step"), oak = b("oak_planks"),
			spruce = b("spruce_planks"), wall = b("stone_brick_wall"), candleOn = b("candle[candles=4,lit=true]"), candleOff = b("candle[candles=4,lit=false]"),
			nullium = b("cc:nullium_ore"), lastlight = b("cc:lastlight_ore"), remnant = b("cc:remnant_ore"), hollowgold = b("cc:hollowgold_ore"), air = b("air");

		private Field(long seed) {
			super(seed);
		}

		static Field of(long seed) {
			return ALL.computeIfAbsent(seed, Field::new);
		}

		@Override
		public int seaLevel() {
			return -64;
		}

		/** The slow height every floor in a district is held at. */
		double height(double x, double z) {
			double n = Noise.at(seed ^ 0x6A, x, z, 560) * 74 + Noise.at(seed ^ 0x7B, x, z, 190) * 10 + 6;
			n += 38 * (1 - Noise.step(0, 400, Math.hypot(x, z)));
			return Math.clamp(n, -48, 150);
		}

		Island cell(int i, int j) {
			long key = (long) i << 32 | j & 0xFFFFFFFFL;
			Island found = cells.get(key);
			if (found != null) {
				return found;
			}
			Island made = make(i, j);
			if (cells.size() > 20000) {
				cells.clear();
			}
			cells.put(key, made);
			return made;
		}

		private double u(long h, int salt) {
			return Noise.unit(Noise.mix(h + salt));
		}

		private Island make(int i, int j) {
			long h = Noise.hash(seed ^ 0x118, i, j);
			boolean home = i == 0 && j == 0;
			double x = home ? 0 : i * CELL + (u(h, 1) - 0.5) * 7.5, z = home ? 0 : j * CELL + (u(h, 2) - 0.5) * 7.5;
			int kind = home ? 1 : biome((int) Math.floor(x), (int) Math.floor(z));
			double keep = switch (kind) {
				case 0 -> 0.8;
				case 1 -> 0.78;
				case 2 -> 0.6;
				default -> 0.9;
			};
			if (!home && u(h, 3) >= keep) {
				return NONE;
			}
			boolean great = !home && u(h, 4) < 0.07;
			double r = home ? 6.2 : great ? 6.4 + 2.2 * u(h, 5) : 3.1 + 2.5 * u(h, 5);
			int top = (int) Math.round(height(x, z)) + (home ? 0 : (int) (u(h, 6) * 3) - 1);
			double chance = switch (kind) {
				case 0 -> 0.55;
				case 1 -> 0.5;
				case 2 -> 0.12;
				default -> 0.92;
			};
			boolean lit = home || u(h, 7) < chance;
			int find = home ? 7 : (int) (u(h, 8) * 10);
			int depth = (int) Math.round(r * (1.15 + 0.9 * u(h, 9)));
			return new Island(h, x, z, r, top, kind, lit, find, depth);
		}

		/** The floors that can reach a column: its own cell and the eight round it. */
		List<Island> near(int x, int z) {
			List<Island> found = new ArrayList<>(9);
			int ci = Math.floorDiv(x + CELL / 2, CELL), cj = Math.floorDiv(z + CELL / 2, CELL);
			for (int i = ci - 1; i <= ci + 1; i++) {
				for (int j = cj - 1; j <= cj + 1; j++) {
					Island o = cell(i, j);
					if (o.real()) {
						found.add(o);
					}
				}
			}
			return found;
		}

		/** Every floor whose middle is within {@code radius} of a point. */
		List<Island> within(double px, double pz, double radius) {
			List<Island> found = new ArrayList<>();
			for (int i = Math.floorDiv((int) (px - radius) + CELL / 2, CELL); i <= Math.floorDiv((int) (px + radius) + CELL / 2, CELL); i++) {
				for (int j = Math.floorDiv((int) (pz - radius) + CELL / 2, CELL); j <= Math.floorDiv((int) (pz + radius) + CELL / 2, CELL); j++) {
					Island o = cell(i, j);
					if (o.real() && Math.hypot(o.x() - px, o.z() - pz) <= radius) {
						found.add(o);
					}
				}
			}
			return found;
		}

		@Nullable Shape shape(Island o, int x, int z) {
			double dx = x - o.x(), dz = z - o.z(), d = Math.sqrt(dx * dx + dz * dz);
			if (d > o.r() * 1.25) {
				return null;
			}
			double rho = d / (o.r() * (1 + 0.2 * Noise.at(seed ^ 0x55, x, z, 5.5)));
			if (rho >= 1) {
				return null;
			}
			int surface = o.top() - (int) Math.floor(rho * rho * 1.6);
			double rag = Noise.unit(Noise.hash(seed ^ 0x56, x, z)) * 1.6;
			int bottom = surface - Math.max(2, (int) Math.round(o.depth() * (1 - Math.pow(rho, 1.6)) + rag));
			return new Shape(surface, bottom, rho);
		}

		@Override
		public int surface(int x, int z) {
			int best = Integer.MIN_VALUE;
			for (Island o : near(x, z)) {
				Shape s = shape(o, x, z);
				if (s != null) {
					best = Math.max(best, s.surface());
				}
			}
			return best != Integer.MIN_VALUE ? best : (int) Math.round(height(x, z));
		}

		@Override
		public int biome(int x, int z) {
			return Math.hypot(x, z) < 90 ? 1 : (int) (Noise.cell(seed ^ 3, x, z, 230).roll(1) * 4);
		}

		private BlockState skin(Island o, int x, int z) {
			double n = Noise.unit(Noise.hash(seed ^ 0x21, x, z));
			return switch (o.kind()) {
				case 1 -> n < 0.5 ? oak : spruce;
				case 2 -> dust;
				case 3 -> n < 0.04 ? glow : turf;
				default -> turf;
			};
		}

		/** What the floor is made of at a spot, ore included. Air above its surface and below its root. */
		BlockState original(Island o, int x, int y, int z, Shape s) {
			if (y > s.surface() || y < s.bottom()) {
				return air;
			}
			int depth = s.surface() - y;
			if (depth == 0) {
				return skin(o, x, z);
			}
			if (depth <= 2) {
				return o.kind() == 2 ? dust : back;
			}
			double a = Noise.unit(Noise.hash(seed ^ 0x77, x, y, z)), b = Noise.unit(Noise.hash(seed ^ 0x78, x, y, z));
			if (y <= -32 && a < 0.02) {
				return nullium;
			}
			if (b < 0.016) {
				return lastlight;
			}
			if (b < 0.041) {
				return remnant;
			}
			if (b < 0.048 && o.r() >= 4.6 && depth >= 3) {
				return hollowgold;
			}
			return back;
		}

		@Override
		public void column(Column c) {
			int x = c.x, z = c.z;
			List<Island> here = near(x, z);
			for (Island o : here) {
				Shape s = shape(o, x, z);
				if (s != null) {
					for (int y = s.bottom(); y <= s.surface(); y++) {
						c.set(y, original(o, x, y, z, s));
					}
				}
			}
			for (Island o : here) {
				if (x == o.lampX() && z == o.lampZ() && shape(o, x, z) != null) {
					c.set(o.top() + 1, wall);
					c.set(o.top() + 2, wall);
					c.set(o.top() + 3, o.lit() ? candleOn : candleOff);
				}
			}
		}

		// ------------------------------------------------------------ what stands on a floor

		@Override
		public void dress(Dresser d) {
			for (int i = Math.floorDiv(d.x0 - 4 + CELL / 2, CELL); i <= Math.floorDiv(d.x0 + 19 + CELL / 2, CELL); i++) {
				for (int j = Math.floorDiv(d.z0 - 4 + CELL / 2, CELL); j <= Math.floorDiv(d.z0 + 19 + CELL / 2, CELL); j++) {
					Island o = cell(i, j);
					if (o.real() && Math.floor(o.x()) >= d.x0 && Math.floor(o.x()) < d.x0 + 16 && Math.floor(o.z()) >= d.z0 && Math.floor(o.z()) < d.z0 + 16) {
						furnish(d, o);
					}
				}
			}
		}

		/** A spot on a floor at an angle and a share of its radius, as the column on top of it. */
		private int[] spot(Island o, double angle, double share) {
			return new int[] {(int) Math.round(o.x() + Math.cos(angle) * o.r() * share), (int) Math.round(o.z() + Math.sin(angle) * o.r() * share)};
		}

		private static String toward(double dx, double dz) {
			return Math.abs(dx) > Math.abs(dz) ? dx > 0 ? "east" : "west" : dz > 0 ? "south" : "north";
		}

		private BlockState chair(int[] at, Island o, String wood) {
			return b(wood + "_stairs[facing=" + toward(at[0] - o.x(), at[1] - o.z()) + ",half=bottom]");
		}

		private void furnish(Dresser d, Island o) {
			RandomSource rnd = RandomSource.create(o.id());
			int y = o.top() + 1;
			double a0 = rnd.nextDouble() * Math.PI * 2;
			int[] one = spot(o, a0, 0.5), two = spot(o, a0 + 2.1, 0.55), three = spot(o, a0 + 4.2, 0.55);
			boolean roomy = o.r() >= 4.3;
			switch (o.kind()) {
				case 0 -> {
					if (roomy && rnd.nextInt(10) < 7) {
						d.tree(one[0], y, one[1], 3 + rnd.nextInt(3), 2.1, b("oak_log"), b("oak_leaves[persistent=true]"));
					} else {
						d.set(one[0], y, one[1], chair(one, o, "spruce"));
					}
					d.set(two[0], y, two[1], chair(two, o, "oak"));
					d.patch(three[0], y, three[1], 2, 5, b(rnd.nextBoolean() ? "azure_bluet" : "oxeye_daisy"));
				}
				case 1 -> {
					d.set(one[0], y, one[1], b("spruce_fence"));
					d.set(one[0], y + 1, one[1], b("spruce_pressure_plate"));
					d.set(two[0], y, two[1], chair(two, o, "spruce"));
					if (roomy) {
						d.set(three[0], y, three[1], b("furnace[facing=" + toward(o.x() - three[0], o.z() - three[1]) + ",lit=false]"));
						d.set(three[0], y + 1, three[1], b("smooth_stone_slab[type=bottom]"));
					} else {
						d.set(three[0], y, three[1], b("barrel[facing=up]"));
					}
				}
				case 2 -> {
					d.set(one[0], y, one[1], b("spruce_stairs[facing=" + (rnd.nextBoolean() ? "east" : "south") + ",half=top]"));
					d.set(two[0], y, two[1], b("cobweb"));
					d.set(three[0], y, three[1], b("dead_bush"));
					d.patch(one[0], y, one[1], 2, 4, b("gray_carpet"));
				}
				default -> {
					d.post(one[0], y, one[1], 2, b("end_rod[facing=up]"));
					d.set(two[0], y, two[1], b("candle[candles=3,lit=true]"));
					if (roomy) {
						d.tree(three[0], y, three[1], 3 + rnd.nextInt(2), 2.0, b("birch_log"), b("birch_leaves[persistent=true]"));
					} else {
						d.patch(three[0], y, three[1], 2, 5, b("white_tulip"));
					}
				}
			}
			find(d, o, rnd, a0 + 1.0);
		}

		/** The one thing worth finding on a floor: a chest, a lode of ore or a page of the diary. */
		private void find(Dresser d, Island o, RandomSource rnd, double angle) {
			int[] at = spot(o, angle, 0.58);
			int y = o.top() + 1;
			if (o.find() < 4) {
				BlockPos pos = new BlockPos(at[0], y, at[1]);
				d.set(at[0], y, at[1], b("chest[facing=" + toward(o.x() - at[0], o.z() - at[1]) + "]"));
				if (d.level.getBlockEntity(pos) instanceof Container container) {
					SiteLoot.fill(container, "almost_half_kitchen", "island", rnd);
				}
			} else if (o.find() < 7) {
				BlockState ore = o.top() <= -30 ? nullium : switch (rnd.nextInt(5)) {
					case 0, 1 -> remnant;
					case 2, 3 -> lastlight;
					default -> hollowgold;
				};
				d.set(at[0], o.top(), at[1], ore);
				d.set(at[0] + 1, o.top(), at[1], ore);
				d.set(at[0], o.top(), at[1] + 1, ore);
				d.set(at[0], y, at[1], ore);
			} else {
				BlockPos pos = new BlockPos(at[0], y, at[1]);
				int page = o.x() == 0 && o.z() == 0 ? 10 : rnd.nextInt(DIARY.length);
				d.set(at[0], y, at[1], b("lectern[facing=" + toward(o.x() - at[0], o.z() - at[1]) + ",has_book=true]"));
				if (d.level.getBlockEntity(pos) instanceof LecternBlockEntity lectern) {
					lectern.setBook(book(DIARY[page][0], DIARY[page][1]));
				}
			}
		}
	}

	// ---------------------------------------------------------------- content

	@Override
	protected void content(Kit kit) {
		Acts act = kit.acts();
		if (!ticking) {
			ticking = true;
			ServerLifecycleEvents.SERVER_STARTED.register(server -> Tasks.every(2, AlmostNothing::steps));
		}
		kit.block("leftover_turf", "Leftover Turf", 0.8, 0, "A thin green skin with nothing much under it. It is the last of a lawn and it still has the stripes.");
		kit.block("backing_stone", "Backing Stone", 1.5, 0, "Grey board of the sort a picture is hung on. There is a picture somewhere. This is the back of it.");
		kit.block("dust_floor", "Dust Floor", 0.7, 0, "What a floor becomes when nobody lights it. It is still a floor. It does not insist.");
		kit.block("light_step", "Step of Light", 0.6, 11, "A step that stayed. It does not mind being picked up and put down again.");
		DeepOre.take(this, VoidOre.NULLIUM, -64, 300);
		kit.ore("lastlight", "Lastlight", 1, -10, 300, 9, Items.GLOWSTONE_DUST, "The last of the light in a floor, gone solid in a lump. It keeps the dark off whatever is near it.");
		kit.ore("remnant", "Remnant", 2, -64, 300, 0, Items.QUARTZ, "Grey white stone that is what remains when you take away everything you can. There is always some.");
		kit.ore("hollowgold", "Hollowgold", 3, -64, 300, 2, Items.GOLD_NUGGET, "Gold that is a shell and no more. It rings when you tap it. Nobody ever finds what was inside.");
		kit.part("stray_button", "Stray Button", Items.PAPER, "It came off something. Nothing has been missing it.");

		kit.armour("gleamhold", "Gleamhold", new String[] {"Brow Arc", "Breast Shard", "Shin Shards", "Hover Soles"}, 0xF4E7B8, 1.0,
				"A few pieces of armour with nothing between them. They stay where they were put. Something lit is doing the holding.", DEFENSE, 20, HEALTH_REGEN, 8)
			.two("Held Up. +20 Speed and +15 Health Regen.", SPEED, 20, HEALTH_REGEN, 15)
			.four("Held by Light: while you stand in light you have 120 more Defense and 30 more Speed. In the dark you only have the plates.", STRENGTH, 30)
			.always(player -> {
				if (Gear.setForm(player, "gleamhold") > 0 && lit(player.level(), player.blockPosition().above())) {
					act.buff(player, "gleamhold_lit", 1.5, DEFENSE, 120, SPEED, 30);
					player.level().sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.0, player.getZ(), 3, 0.5, 0.7, 0.5, 0.01);
				}
			})
			.on(1, Kit.onHurt("Hold", 14, "With the whole set worn, a hit you take while you stand in light is held off: the one who struck you is shoved six blocks back and you have 150 more Defense for three seconds.", (player, from) -> {
				if (Gear.setForm(player, "gleamhold") <= 0 || !lit(player.level(), player.blockPosition().above())) {
					return;
				}
				act.buff(player, "gleamhold_hold", 3, DEFENSE, 150);
				if (!Gear.resistsControl(from)) {
					Vec3 away = from.position().subtract(player.position()).multiply(1, 0, 1).normalize();
					from.setDeltaMovement(away.x * 1.4, 0.4, away.z * 1.4);
					from.needsSync = true;
				}
				Sfx.circle(player.level(), player.position().add(0, 0.2, 0), 2.5, ParticleTypes.END_ROD, 24);
				Acts.sound(player, "block.amethyst_block.resonate", 1.0, 1.4);
			})).winged().make();

		kit.gear("last_candle", "Last Candle", ItemKind.SWORD, true, "A sword that burns down very slowly. It has been getting shorter since before anybody asked.",
			List.of(Kit.click("Strike a Light", 55, 9, "Throws a flame 16 blocks. Everything along it is cut for 230. Where it ends the light stays for six seconds: everything in it is cut for 70 twice a second and every dark lamp within eight blocks is lit.", player -> {
				ServerLevel level = player.level();
				Vec3 end = Acts.aim(player, 16);
				act.lance(player, LIGHT, 16, 1.2, 230);
				Acts.patch(player, end, LIGHT, 4, 120, each -> act.strike(player, each, 70));
				lightLamps(level, end, 8);
				Acts.sound(player, "item.firecharge.use", 1.0, 1.3);
			})), DAMAGE, 205, STRENGTH, 85, CRIT_DAMAGE, 45, SPEED, 8);
		kit.gear("wick_trimmer", "Wick Trimmer", ItemKind.DAGGER, false, "Small scissors that were never meant for anything but a wick. They are good at it.",
			List.of(Kit.onHit("Trim", 0, "A hit on something that stands in the dark cuts it again for 210.", (player, target) -> {
				if (player.level().getBrightness(LightLayer.BLOCK, target.blockPosition()) < 4) {
					act.strike(player, target, 210);
					Sfx.burst(player.level(), target.getEyePosition(), ParticleTypes.SMOKE, 8, 0.05);
					Acts.sound(player, "block.candle.extinguish", 1.0, 1.2);
				}
			})), DAMAGE, 120, CRIT_CHANCE, 18, CRIT_DAMAGE, 60);
		kit.gear("signal_bow", "Signal Bow", ItemKind.BOW, false, "Strung with lamp cord. It was for sending a light to a floor too far to walk to.",
			List.of(Kit.swing("Flare", 35, 14, "Sends a flare to where you look. A pool of light six blocks across stays for eight seconds: enemies in it are slowed by 40% and cut for 60 twice a second, and every dark lamp near it is lit.", player -> {
				Vec3 at = Acts.aim(player, 40);
				Acts.patch(player, at, LIGHT, 6, 160, each -> {
					act.strike(player, each, 60);
					Gear.slow(each, 40, 20);
				});
				lightLamps(player.level(), at, 9);
				Sfx.line(player.level(), player.getEyePosition(), at.add(0, 6, 0), ParticleTypes.END_ROD, 0.7);
				Acts.sound(player, "entity.firework_rocket.launch", 1.0, 1.1);
			})), DAMAGE, 170, STRENGTH, 70, CRIT_CHANCE, 12);
		kit.gear("lamplighters_pole", "Lamplighter's Pole", ItemKind.STAFF, false, "A long pole with a hook for reaching a lamp that is too high. It reaches other things too.",
			List.of(Kit.click("Raise", 60, 11, "Lifts the enemy you look at, within 16 blocks, on a column of light for three seconds. It is cut for 160 each second and everything within three blocks of it is slowed.", player -> {
				LivingEntity target = Gear.aimedEnemy(player, 16);
				if (target == null) {
					return;
				}
				Acts.effect(target, MobEffects.LEVITATION, 3, 1);
				for (int i = 1; i <= 3; i++) {
					Tasks.later(i * 20, () -> {
						if (target.isAlive()) {
							act.strike(player, target, 160);
							Gear.nearby(player.level(), target.position(), 3, Gear.enemies(player)).forEach(each -> Gear.slow(each, 40, 20));
							Sfx.line(player.level(), target.position(), target.position().add(0, 9, 0), ParticleTypes.END_ROD, 0.5);
						}
					});
				}
				Acts.sound(player, "block.beacon.activate", 1.0, 1.6);
			})), DAMAGE, 84, INTELLIGENCE, 224);
		kit.gear("tether_axe", "Tether Axe", ItemKind.AXE, false, "An axe on a line of light. The line is for hauling and the axe is for what comes on it.",
			List.of(Kit.click("Tether", 50, 12, "Hauls every enemy within ten blocks in to you and cuts each for 200. A ring goes off where you stand for 180.", player -> {
				ServerLevel level = player.level();
				Vec3 at = player.position();
				Gear.nearby(level, at, 10, Gear.enemies(player)).forEach(each -> {
					act.strike(player, each, 200);
					Sfx.line(level, each.position().add(0, 1, 0), at.add(0, 1, 0), ParticleTypes.END_ROD, 0.6);
				});
				Acts.pull(player, at, 10, 1.0);
				act.blast(player, at, LIGHT, 4, 10, 180, hit -> Acts.sound(level, at, "block.chain.break", 1.2, 0.8));
			})), DAMAGE, 230, STRENGTH, 110, DEFENSE, 20);

		kit.tool(ItemKind.PICKAXE, "glim_pick", "Glim Pick", "A pick with a glass bead in the head. The bead lights up near anything worth the trouble.",
			Kit.click("Glint", 30, 14, "Shows every ore of this world within 12 blocks as a point of light for five seconds.", player -> {
				ServerLevel level = player.level();
				BlockPos mid = player.blockPosition();
				for (BlockPos pos : BlockPos.betweenClosed(mid.offset(-12, -12, -12), mid.offset(12, 12, 12))) {
					BlockState state = level.getBlockState(pos);
					if (!state.isAir() && net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath().endsWith("_ore")
						&& net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(state.getBlock()).getNamespace().equals(com.civilcraft.CivilCraft.MOD_ID)) {
						Vec3 at = Vec3.atCenterOf(pos);
						for (int i = 0; i < 5; i++) {
							Tasks.later(i * 20, () -> level.sendParticles(ParticleTypes.END_ROD, at.x, at.y + 0.9, at.z, 2, 0.1, 0.1, 0.1, 0.0));
						}
					}
				}
				Acts.sound(player, "block.amethyst_cluster.hit", 1.0, 1.5);
			}));
		kit.tool(ItemKind.TOOL_AXE, "trim_hatchet", "Trim Hatchet", "For taking a little off the top. It will take the top.", null, STRENGTH, 12);
		kit.tool(ItemKind.SHOVEL, "floorboard_spade", "Floorboard Spade", "Digs only as far as there is floor.", null, DEFENSE, 14);
		kit.tool(ItemKind.HOE, "sill_hoe", "Sill Hoe", "For the one row of herbs on a windowsill. The row comes out very straight.", null, HEALTH, 22);
		kit.tool(ItemKind.FISHING_ROD, "lantern_line_rod", "Lantern Line Rod", "The line is lamp cord with a lantern for a float. Whatever bites does so from a long way down.", null, INTELLIGENCE, 20);

		kit.charm("spare_wick", "Spare Wick", Items.STRING, "A bit of wick kept in a pocket for a lamp that needs one. It is longer than it ought to be.",
			"While you are in the dark you have 45 more Speed.", player -> {
				if (!lit(player.level(), player.blockPosition().above())) {
					act.buff(player, "spare_wick", 1, SPEED, 45);
				}
			}, HEALTH, 30, SPEED, 5);
		kit.charm("last_match", "Last Match", Items.BLAZE_POWDER, "The last match from a box that was never full. It has never been struck. It lights whatever is near.",
			"Dark lamps within five blocks of you are lit.", player -> lightLamps(player.level(), player.position(), LAMP_RANGE), HEALTH, 40, DEFENSE, 15);
		kit.food("kitchen_toast", "Kitchen Toast", Items.BREAD, "Half a slice, toasted on one side. The other side is in the other half.", "Eat", "Heals 25% of your health and gives 40 more Speed for 20 seconds.", 25, player -> {
			Acts.heal(player, 0.25);
			act.buff(player, "kitchen_toast", 20, SPEED, 40);
		}, "minecraft:bread", 1, "minecraft:glowstone_dust", 1);
		kit.food("lamp_fruit", "Lamp Fruit", Items.GOLDEN_APPLE, "The one fruit off the one tree. It grows back. It is a little warm.", "Eat", "Heals 20% of your health. For 30 seconds every dark lamp within five blocks of you is lit.", 40, player -> {
			Acts.heal(player, 0.2);
			for (int i = 0; i < 30; i++) {
				Tasks.later(i * 20, () -> {
					if (player.isAlive()) {
						lightLamps(player.level(), player.position(), LAMP_RANGE);
					}
				});
			}
		}, "minecraft:apple", 1, "minecraft:glowstone_dust", 2);
		kit.odd("pocket_lamp", "Pocket Lamp", Items.CLOCK, "A lamp small enough for a pocket with a post small enough to go in after it. Both come out where you want them.",
			Kit.click("Set Down", 40, 30, "Sets a lamp down where you stand. It burns for a minute: dark lamps within eight blocks are lit and enemies within six blocks are slowed by half.", player -> {
				ServerLevel level = player.level();
				BlockPos at = player.blockPosition();
				if (level.getBlockState(at).isAir() && level.getBlockState(at.below()).isSolid()) {
					level.setBlock(at, Blocks.LANTERN.defaultBlockState(), 3);
					Tasks.later(1200, () -> {
						if (level.getBlockState(at).is(Blocks.LANTERN)) {
							level.setBlock(at, Blocks.AIR.defaultBlockState(), 3);
						}
					});
				}
				lightLamps(level, player.position(), 8);
				Acts.patch(player, player.position(), LIGHT, 6, 1200, each -> Gear.slow(each, 50, 40));
				Acts.sound(player, "block.lantern.place", 1.0, 0.8);
			}));

		creatures(kit);
		sunk("almost_half_kitchen", "The Half Kitchen", 4, 6, "almost_dimmer", "almost_dimmer", "almost_glimmer");
		sunk("almost_lamp_store", "The Lamp Store", 3, 6, "almost_glimmer", "almost_dimmer", "almost_dimmer");
		sunk("almost_window_seat", "The Window Seat", 3, 6, "almost_glimmer", "almost_glimmer", "almost_dimmer");
		kit.loot("almost_half_kitchen", Loot.drop("kitchen_toast", 1, 3, 0.7), Loot.drop("minecraft:candle", 2, 6, 0.6), Loot.drop("minecraft:paper", 2, 5, 0.5), Loot.rare("last_match", 0.02));
		kit.loot("almost_lamp_store", Loot.drop("minecraft:lantern", 1, 3, 0.7), Loot.drop("minecraft:candle", 3, 9, 0.7), Loot.drop("lamp_fruit", 1, 2, 0.4), Loot.rare("pocket_lamp", 0.02));
		kit.loot("almost_window_seat", Loot.drop("minecraft:string", 3, 9, 0.7), Loot.drop("kitchen_toast", 1, 2, 0.6), Loot.drop("minecraft:glowstone_dust", 2, 6, 0.5), Loot.rare("spare_wick", 0.02));
		kit.loot("almost_the_wide_floor", Loot.drop("minecraft:gold_ingot", 3, 9, 0.6), Loot.drop("lamp_fruit", 2, 4, 0.8));
	}

	private void creatures(Kit kit) {
		dimmer = kit.creature(MobType.define("almost_dimmer", EntityTypes.ZOMBIE).name("Dimmer").hp(30).speed(0.95).every(40, mob -> {
			// It goes round with a snuffer and puts out what it finds: candles go out and torches are knocked down.
			if (mob.getTarget() == null || !(mob.level() instanceof ServerLevel level)) {
				return;
			}
			BlockPos at = mob.blockPosition();
			for (BlockPos pos : BlockPos.betweenClosed(at.offset(-5, -2, -5), at.offset(5, 3, 5))) {
				BlockState state = level.getBlockState(pos);
				if (state.is(Blocks.CANDLE) && state.getValue(BlockStateProperties.LIT)) {
					level.setBlock(pos, state.setValue(BlockStateProperties.LIT, false), 3);
					Acts.sound(mob, "block.candle.extinguish", 1.0, 0.8);
					Sfx.burst(level, Vec3.atCenterOf(pos), ParticleTypes.SMOKE, 6, 0.02);
				} else if (state.is(Blocks.TORCH) || state.is(Blocks.WALL_TORCH) || state.is(Blocks.SOUL_TORCH) || state.is(Blocks.SOUL_WALL_TORCH)) {
					level.destroyBlock(pos, true);
				}
			}
		}), Look.suit("almost_dimmer").withHead());
		glimmer = kit.creature(MobType.define("almost_glimmer", EntityTypes.SKELETON).name("Glimmer").hp(22).equip(EquipmentSlot.MAINHAND, "minecraft:bow").every(60, mob -> {
			// It is never where the arrow lands. It steps four or five blocks off to somewhere else with a floor.
			if (mob.getTarget() == null || !(mob.level() instanceof ServerLevel level) || level.getRandom().nextInt(3) == 0) {
				return;
			}
			double angle = level.getRandom().nextDouble() * Math.PI * 2, far = 4 + level.getRandom().nextInt(2);
			BlockPos to = BlockPos.containing(mob.getX() + Math.cos(angle) * far, mob.getY(), mob.getZ() + Math.sin(angle) * far);
			if (level.getBlockState(to).isAir() && level.getBlockState(to.above()).isAir() && level.getBlockState(to.below()).isSolid()) {
				Sfx.burst(level, mob.position().add(0, 1, 0), ParticleTypes.END_ROD, 8, 0.1);
				mob.teleportTo(to.getX() + 0.5, to.getY(), to.getZ() + 0.5);
				Acts.sound(mob, "block.amethyst_block.chime", 1.0, 1.6);
			}
		}), Look.suit("almost_glimmer").withHead());
		gap = kit.creature(MobType.define("almost_gap", EntityTypes.VINDICATOR).name("The Gap").hp(46).speed(1.1).scale(1.1).equip(EquipmentSlot.MAINHAND, "minecraft:iron_axe").every(50, mob -> {
			// It opens a hole in the floor under whoever it has picked. The floor comes back when somebody lights it.
			if (mob.getTarget() instanceof ServerPlayer player && player.distanceToSqr(mob) < 144 && player.onGround() && mob.level() instanceof ServerLevel level) {
				Vec3 at = player.position();
				Telegraph.circle(level, at, 2.6, 24, DIM).onFire(() -> {
					if (player.isAlive() && player.position().distanceTo(at) <= 2.8) {
						Damage.deal(player, mob, Hit.mob(Vitals.maxHp(player) * 0.1).knockback(0));
					}
					BlockPos centre = BlockPos.containing(at.x, at.y - 1, at.z);
					for (BlockPos pos : BlockPos.betweenClosed(centre.offset(-2, -1, -2), centre.offset(2, 0, 2))) {
						if (pos.distSqr(centre) <= 5 && level.getBlockState(pos).getDestroySpeed(level, pos) >= 0 && !level.getBlockState(pos).is(Blocks.CANDLE)) {
							level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
						}
					}
					Sfx.burst(level, at, ParticleTypes.ASH, 24, 0.1);
					Acts.sound(mob, "block.sculk_shrieker.shriek", 0.8, 1.4);
				});
				Acts.sound(mob, "entity.warden.heartbeat", 1.0, 0.8);
			}
		}), Look.suit("almost_gap").withHead());
		local(dimmer, 6);
		local(glimmer, 4);
		hunter(gap);
		body = kit.creature(CopyBoss.body("almost_what_is_left", "What Is Left", EntityTypes.ZOMBIE, 2.8), null);
	}

	@Override
	public CopyBoss boss(ServerLevel level, Vec3 centre, int participants) {
		return new WhatIsLeft(this, level, centre, participants);
	}

	/**
	 * What Is Left: whatever came off the dark floors and was swept up, a chair and a cup and a door and a branch and a glove, held
	 * round one lamp. It fans pieces out across the floor in rings, puts one lit circle down and strikes everything outside it,
	 * throws what it carries along lanes, and flies apart to come back together on the spot it left. Each time it is hurt enough a
	 * piece comes off and it is smaller, and the floor feels the loss: dimmers and glimmers come out of the dark to take the piece.
	 */
	private static final class WhatIsLeft extends CopyBoss {
		private static final double SCALE = 2.8;
		private Body current;
		private int stage;

		WhatIsLeft(Copy copy, ServerLevel level, Vec3 centre, int participants) {
			super(copy, body, level, centre, participants, rare("lamp_fruit", 0.08), rare("pocket_lamp", 0.04));
			basicAttack(pct(11), 1.8);
			move(fray(), 1.6, 12);
			move(lamplight(), 1.8, 14);
			move(lanes("Thrown Pieces", 0xD8C8A0, 3, 16, target -> {
				List<Vec3> ends = new ArrayList<>();
				for (Vec3 each : everyone()) {
					Vec3 along = each.subtract(boss().position()).multiply(1, 0, 1).normalize();
					ends.add(boss().position());
					ends.add(boss().position().add(along.scale(30)));
				}
				return ends;
			}), 1.4, 9);
			move(comeApart().fromPhase(2), 1.8, 16);
			phase(0.7, () -> shrink(1, "&7A chair comes off it and goes out into the dark.", null, 0));
			phase(0.45, () -> shrink(2, "&7A cup and a door come off. It is quicker without them.", dimmer, 2));
			phase(0.2, () -> shrink(3, "&cThere is hardly anything left of it. It does not stop.", glimmer, 2));
		}

		/** Pieces fan out across the floor in rings, outermost first, with a gap in each ring that is a little further round. */
		private Move fray() {
			return Move.of("Fray", (fight, target, windup) -> {
				double turn = boss().getRandom().nextDouble() * Math.PI * 2;
				for (int ring = 0; ring < 3; ring++) {
					double radius = 20 - ring * 6.5;
					int count = 14 - ring * 3, gapAt = (int) (boss().getRandom().nextDouble() * count);
					List<Vec3> spots = round(centre(), count, radius, turn + ring * 0.6);
					for (int i = 0; i < spots.size(); i++) {
						if (Math.abs(i - gapAt) <= 1 || Math.abs(i - gapAt) >= count - 1) {
							continue;
						}
						Vec3 at = spots.get(i);
						Telegraph mark = Telegraph.circle(level(), at, 3.6, windup + ring * 12, 0xE8D8A8);
						fight.mark(mark, () -> {
							fight.hit(mark, pct(17), 0.7, at);
							Sfx.burst(level(), at.add(0, 0.3, 0), ParticleTypes.END_ROD, 8, 0.15);
						});
					}
				}
				Acts.sound(boss(), "block.amethyst_block.resonate", 2, 0.6);
			});
		}

		/** One circle is lit and everything outside it is struck. The circle is shown the whole time and it is not big. */
		private Move lamplight() {
			return Move.of("Lamplight", (fight, target, windup) -> {
				Vec3 near = target.position();
				double a = boss().getRandom().nextDouble() * Math.PI * 2;
				Vec3 safe = near.add(Math.cos(a) * 6, 0, Math.sin(a) * 6);
				double away = safe.distanceTo(centre());
				if (away > 20) {
					safe = centre().add(safe.subtract(centre()).scale(20 / away));
				}
				Vec3 spot = safe;
				double radius = 5.5 - stage * 0.5;
				for (int t = 0; t <= windup; t += 4) {
					fight.after(t, () -> Sfx.circle(level(), spot.add(0, 0.25, 0), radius, ParticleTypes.END_ROD, 30));
				}
				fight.after(windup, () -> {
					for (ServerPlayer each : fight.present()) {
						if (each.position().distanceTo(spot) > radius + 0.8) {
							Damage.deal(each, boss(), Hit.mob(pct(30)).knockback(0));
							Sfx.burst(level(), each.position().add(0, 1, 0), ParticleTypes.ASH, 16, 0.1);
						}
					}
					Acts.sound(boss(), "block.beacon.deactivate", 2, 0.7);
				});
				Acts.sound(boss(), "block.beacon.activate", 2, 1.2);
			});
		}

		/** It flies to pieces in six directions, the pieces land round the floor and then all of them go back to the place it was. */
		private Move comeApart() {
			return Move.of("Come Apart", (fight, target, windup) -> {
				Vec3 home = boss().position();
				for (Vec3 at : round(home, 6, 13, boss().getRandom().nextDouble() * 6)) {
					Telegraph mark = Telegraph.circle(level(), at, 3.2, windup, 0xE8D8A8);
					fight.mark(mark, () -> fight.hit(mark, pct(15), 0.5, at));
				}
				Telegraph back = Telegraph.circle(level(), home, 9, windup + 34, 0xC8B880);
				fight.mark(back, () -> {
					fight.hit(back, pct(30), 1.0, home);
					Sfx.burst(level(), home.add(0, 2, 0), ParticleTypes.END_ROD, 40, 0.4);
					Acts.sound(boss(), "entity.generic.explode", 2, 0.8);
				});
				Acts.sound(boss(), "block.chain.break", 2, 0.6);
			});
		}

		/** A piece comes off, the body is rebuilt smaller and the dark sends something to fetch what fell. */
		private void shrink(int next, String line, @Nullable MobType send, int count) {
			stage = next;
			say(line);
			AttributeInstance scale = boss().getAttribute(Attributes.SCALE);
			if (scale != null) {
				scale.setBaseValue(SCALE * (1 - 0.2 * stage));
			}
			Sfx.burst(level(), boss().position().add(0, 2, 0), ParticleTypes.POOF, 24, 0.2);
			Acts.sound(boss(), "block.chain.fall", 2, 0.7);
			assemble();
			if (send != null) {
				call(send, count, 9);
			}
		}

		@Override
		protected void dress() {
			hideBody(boss());
			assemble();
			onCleanup(() -> {
				if (current != null) {
					current.stop();
				}
			});
		}

		/** The pieces it carries, fewer and nearer the lamp at each stage. */
		private void assemble() {
			if (current != null) {
				current.stop();
			}
			double s = 1 - 0.2 * stage;
			BlockState lamp = Blk.of("sea_lantern"), seat = Blk.of("spruce_planks"), brick = Blk.of("stone_brick_stairs[facing=east,half=bottom]"), cup = Blk.of("white_concrete"),
				door = Blk.of("dark_oak_planks"), log = Blk.of("oak_log[axis=y]"), leaves = Blk.of("oak_leaves[persistent=true]"), shelf = Blk.of("bookshelf"), frame = Blk.of("dark_oak_log[axis=x]"),
				wool = Blk.of("white_wool"), ash = Blk.of("gray_concrete"), candle = Blk.of("candle[candles=4,lit=true]"), plate = Blk.of("smooth_quartz"), bed = Blk.of("red_wool"),
				post = Blk.of("stone_brick_wall"), iron = Blk.of("iron_block");
			Body b = Body.on(boss());
			b.block(lamp, 0, 3.4 * s, 0, (float) (1.5 * s), (float) (1.5 * s), (float) (1.5 * s), 45f);
			b.block(candle, 0, 4.6 * s, 0, (float) (0.8 * s), (float) (0.8 * s), (float) (0.8 * s));
			b.block(seat, -2.4 * s, 1.2 * s, 1.4 * s, (float) (2.2 * s), (float) (0.4 * s), (float) (2.2 * s), 12f);
			b.block(seat, -2.4 * s, 2.5 * s, 0.4 * s, (float) (2.2 * s), (float) (2.2 * s), (float) (0.4 * s), 12f);
			b.block(brick, 2.6 * s, 1.0 * s, -1.4 * s, (float) (1.8 * s), (float) (1.0 * s), (float) (1.8 * s), -25f);
			if (stage < 3) {
				b.block(cup, 2.2 * s, 4.2 * s, 1.6 * s, (float) (0.9 * s), (float) (1.1 * s), (float) (0.9 * s));
				b.block(door, 0.4 * s, 2.4 * s, -2.8 * s, (float) (1.7 * s), (float) (3.4 * s), (float) (0.3 * s), 20f);
			}
			if (stage < 2) {
				b.block(log, 3.0 * s, 4.0 * s, -0.6 * s, (float) (0.6 * s), (float) (3.2 * s), (float) (0.6 * s), 30f);
				b.block(leaves, 3.4 * s, 5.8 * s, -0.4 * s, (float) (1.7 * s), (float) (1.5 * s), (float) (1.7 * s), 10f);
				b.block(shelf, -1.2 * s, 5.2 * s, -1.6 * s, (float) (1.2 * s), (float) (1.2 * s), (float) (1.2 * s), 35f);
			}
			if (stage < 1) {
				b.block(frame, -3.0 * s, 4.6 * s, 2.2 * s, (float) (3.0 * s), (float) (0.3 * s), (float) (0.3 * s));
				b.block(frame, -3.0 * s, 7.0 * s, 2.2 * s, (float) (3.0 * s), (float) (0.3 * s), (float) (0.3 * s));
				b.block(frame, -4.4 * s, 5.8 * s, 2.2 * s, (float) (0.3 * s), (float) (2.7 * s), (float) (0.3 * s));
				b.block(frame, -1.6 * s, 5.8 * s, 2.2 * s, (float) (0.3 * s), (float) (2.7 * s), (float) (0.3 * s));
				b.block(bed, 1.6 * s, 6.2 * s, 1.0 * s, (float) (2.2 * s), (float) (0.7 * s), (float) (1.2 * s), -18f);
			}
			b.block(wool, -0.8 * s, 0.8 * s, -2.2 * s, (float) (1.0 * s), (float) (1.3 * s), (float) (0.6 * s), 60f);
			b.block(ash, 0.2 * s, 0.4 * s, 1.0 * s, (float) (1.6 * s), (float) (0.8 * s), (float) (1.6 * s), 25f);
			b.block(plate, 1.8 * s, 3.0 * s, 2.4 * s, (float) (1.8 * s), (float) (0.2 * s), (float) (1.8 * s), 45f);
			b.block(post, 0.0, 1.6 * s, -0.2 * s, (float) (0.6 * s), (float) (2.4 * s), (float) (0.6 * s));
			b.block(iron, 1.0 * s, 5.4 * s, -1.2 * s, (float) (0.9 * s), (float) (0.9 * s), (float) (0.9 * s), 40f);
			b.start();
			current = b;
		}
	}
}
