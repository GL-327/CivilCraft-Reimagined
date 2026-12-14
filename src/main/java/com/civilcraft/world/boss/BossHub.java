package com.civilcraft.world.boss;

import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.Layout;
import com.civilcraft.core.gui.Lore;
import com.civilcraft.core.gui.MainMenu;
import com.civilcraft.core.gui.Menu;
import com.civilcraft.core.text.Txt;
import com.civilcraft.mobs.Danger;
import java.time.Instant;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/**
 * {@code /bosses}: one icon for every world boss, with when it next rises, its ring, what it does, what it drops and how
 * its calling item is made. The words are in {@link #TEXT}, one row a boss, so a new boss adds one row and nothing else.
 */
public final class BossHub extends Menu {
	/** What the hub says about one boss. {@code does} is two or three plain sentences, {@code call} is how its calling item is made. */
	record Text(Item icon, String does, String drops, String call) {
	}

	private static final Map<String, Text> TEXT = Map.of(
		"stone_colossus", new Text(Items.COBBLED_DEEPSLATE,
			"A giant of stone. It stamps, hurls boulders and raises thralls. At 75, 50 and 25% it hardens and four weak points must be broken in time.",
			"Colossus heartrock. Rare: a pebble golem pet, Giant's Bane V.",
			"Nothing calls it. It rises on the schedule."),
		"gale_tyrant", new Text(Items.PHANTOM_MEMBRANE,
			"A storm eagle that dives and sweeps the arena. At 66 and 33% it climbs into a vortex and five totems must be grounded before the storm breaks.",
			"Gale eye. Rare: Thunderclap III and IV, Second Wind III.",
			"Nothing calls it. It rises on the schedule."),
		"ashen_wyrm", new Text(Items.MAGMA_BLOCK,
			"A wyrm that burrows and breathes fire. At 70, 40 and 15% it coils round the arena and three ash vents must be closed by standing on them.",
			"Wyrm cinder heart. Rare: a cinder drakeling pet, Ember Edge IV and V.",
			"Nothing calls it. It rises on the schedule."),
		"benchmark", new Text(Items.SMOOTH_STONE,
			"A survey pillar on a grid of plots that rise and sink. A fighter on a plot at the datum hurts it in full. Anyone else does a quarter. Each phase condemns a quarter of the grid.",
			"Datum pin. Rare: Theodolite, Gunter's Chain, Chainman Cap.",
			"Bench Stone: 6 peg brass, 2 plumb line and a stone."),
		"highwater", new Text(Items.PRISMARINE_BRICKS,
			"A tide with no sea. Real water rises and falls in the harbour basin and the bell rings before each change. In the water it takes a tenth. Make it fast at a bollard and wait for the ebb.",
			"Tide glass. Rare: Tide Table, Breaker Cutlass, Slackwater Oilskin.",
			"Tide Bell: 1 cracked bell, 4 wrack line and 2 slack water."),
		"second_sun", new Text(Items.GLOWSTONE,
			"A sun that circles the dial. Stand in light and Glare cuts your damage, so fight from the shadow. Flare burns everything outside it. At Noon it climbs overhead, then sets for ten seconds.",
			"Noon brass. Rare: Second Shadow charm, Hour Hand, Gnomon Visor.",
			"Noon Glass: 4 smoked glass and 1 second shadow."));

	private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm");

	private BossHub(ServerPlayer player) {
		super(player, "&6World Bosses", Layout.height(WorldBosses.ALL.size()));
	}

	public static void init() {
		MainMenu.add(33, Icon.of(Items.DRAGON_HEAD).name("&6World Bosses &7(/bosses)").lore("&7When each one rises,", "&7what it does and what it drops"), BossHub::open);
		CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) -> dispatcher.register(Commands.literal("bosses").executes(c -> {
			open(c.getSource().getPlayerOrException());
			return 1;
		})));
	}

	public static void open(ServerPlayer player) {
		new BossHub(player).open();
	}

	@Override
	protected void draw() {
		int[] slots = Layout.grid(1, WorldBosses.ALL.size());
		for (int i = 0; i < slots.length; i++) {
			set(slots[i], icon(WorldBosses.ALL.get(i)));
		}
	}

	private Icon icon(WorldBosses.Def def) {
		Text text = TEXT.get(def.id());
		List<String> lore = new ArrayList<>();
		String when = when(def);
		if (when != null) {
			lore.add(when);
		}
		lore.add("&7Ring: &f" + Danger.ring(def.band().min()).name());
		if (text != null) {
			lore.add("");
			lore.addAll(Lore.wrap("&7", text.does()));
			lore.add("");
			lore.add("&6Drops");
			lore.addAll(Lore.wrap("&7", text.drops()));
			lore.add("");
			lore.add("&6Calling item");
			lore.addAll(Lore.wrap("&7", text.call()));
		}
		return Icon.of(text == null ? Items.DRAGON_HEAD : text.icon()).name("&6" + def.name()).lore(lore);
	}

	/** Its place in the rotation: being fought, counting down or next in turn. Null for the others. */
	private static @Nullable String when(WorldBosses.Def def) {
		WorldEvents.Active active = WorldEvents.currentActive();
		if (active != null && active.boss.equals(def.id())) {
			return active.fighting ? "&cBeing fought at &f" + Txt.num(active.x) + ", " + Txt.num(active.z)
				: "&eRises at &f" + at(active.start) + " &7at " + Txt.num(active.x) + ", " + Txt.num(active.z);
		}
		Schedule.Slot next = WorldEvents.upcoming();
		return WorldBosses.rotation(next.ordinal()) == def ? "&aRises next at &f" + at(next.start()) : null;
	}

	private static String at(long millis) {
		return ZonedDateTime.ofInstant(Instant.ofEpochMilli(millis), WorldEvents.zone).format(CLOCK);
	}
}
