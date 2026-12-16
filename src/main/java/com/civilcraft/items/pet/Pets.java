package com.civilcraft.items.pet;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.MainMenu;
import com.civilcraft.core.hud.ActionBar;
import com.civilcraft.core.player.Profile;
import com.civilcraft.core.player.ProfileKey;
import com.civilcraft.core.player.Profiles;
import com.civilcraft.core.text.Txt;
import com.civilcraft.items.Ability;
import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.CustomItem;
import com.civilcraft.items.CustomItems;
import com.civilcraft.items.ItemData;
import com.civilcraft.items.ItemKind;
import com.civilcraft.items.Look;
import com.civilcraft.items.Rarity;
import com.civilcraft.items.Recipe;
import com.civilcraft.items.Station;
import com.civilcraft.items.Tooltips;
import com.civilcraft.items.Trigger;
import com.civilcraft.items.content.Costs;
import com.civilcraft.items.relic.Relics;
import com.civilcraft.items.station.StationItems;
import com.civilcraft.records.Records;
import com.civilcraft.skills.Skill;
import com.civilcraft.skills.Skills;
import com.civilcraft.stats.PlayerStats;
import com.civilcraft.vfx.Companion;
import com.civilcraft.vfx.Displays;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Xf;
import eu.pb4.polymer.virtualentity.api.elements.TextDisplayElement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.commands.Commands;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Display;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Pets: items you right-click to move into your pets (kept in your profile with their XP), one of them active and shown as a
 * {@link Companion} with a name and level label. The active pet earns XP from your skill XP and gives its stats and perks.
 */
public final class Pets {
	public static final class Entry {
		public String id;
		public long xp;
		private transient long levelFor = -1;
		private transient int level = 1;

		public Entry(String id, long xp) {
			this.id = id;
			this.xp = xp;
		}

		public int level() {
			if (levelFor != xp) {
				level = PetMath.level(xp);
				levelFor = xp;
			}
			return level;
		}
	}

	public static final class Data {
		public List<Entry> pets = new ArrayList<>();
		public int active = -1;
		/** Crops harvested while the Hivekeeper Bee was out, for its pulse. */
		public int crops;
	}

	/** The pet that is out: its row, its level and its saved entry. */
	public record Active(Pet pet, int level, Entry entry) {
	}

	static final ProfileKey<Data> KEY = ProfileKey.of("pets", Data.class, Data::new);
	static final int ROSTER_LIMIT = 80;

	private static final String XP_TAG = "petxp";
	private static final int LABEL_PERIOD = 3;

	private static final class Shown {
		String key;
		Companion companion;
		Companion.Options options;
		TextDisplayElement label;
		Scene labelScene;
		String text = "";
	}

	private static final Map<UUID, Shown> SHOWN = new HashMap<>();
	/** The last skill XP totals seen, to turn what changed into pet XP. */
	private static final Map<UUID, double[]> LAST_XP = new HashMap<>();

	private Pets() {
	}

	/** Declares the pet items and their altar recipes; called from the item content list. */
	public static void register() {
		for (Pet pet : PetTable.all()) {
			Look look = pet.drawn() ? Look.of(pet.shown()).model("flat/" + pet.id()) : Look.of(pet.shown());
			if (pet.rarity().ordinal() >= Rarity.LEGENDARY.ordinal()) {
				look = look.glint();
			}
			CustomItem.of(pet.id(), pet.name(), ItemKind.PET, pet.rarity())
				.look(look)
				.ability(Ability.of("Summon", Trigger.RIGHT_CLICK, "Add the pet to your pets and call it out. Keeps its level when traded.", Pets::summon))
				.lore("&7Source: " + pet.sourceText() + ".")
				.stack(1)
				.source(pet.source())
				.register();
			Object[] cost = PetKennel.cost(pet.id());
			if (cost != null) {
				Costs.of(Recipe.shapeless(pet.id(), 1), cost).station(Station.ALTAR).register();
			}
		}
		Tooltips.addSection(Tooltips.STATS + 1, (stack, item, viewer, out) -> {
			Pet pet = item.kind() == ItemKind.PET ? PetTable.find(item.id()) : null;
			if (pet != null) {
				describe(pet, PetMath.level(ItemData.of(stack).extra().getLongOr(XP_TAG, 0)), -1).forEach(line -> out.add(Txt.of(line)));
			}
		});
	}

	public static void init() {
		PlayerStats.addSource((player, out) -> {
			Active active = active(player);
			if (active != null) {
				for (Pet.StatRow row : active.pet().stats()) {
					if (!row.lavaOnly()) {
						out.add(row.stat(), row.at(active.level()));
					}
				}
				PetPerks.stats(player, active, out);
			}
		});
		PetPerks.init();
		PetFinds.init();
		MainMenu.add(24, Icon.of(Items.LEAD).name("&dPets").lore("&7Your pets, their levels", "&7and perks"), PetMenu::open);
		CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) ->
			dispatcher.register(Commands.literal("pets").executes(c -> {
				PetMenu.open(c.getSource().getPlayerOrException());
				return 1;
			}).then(Commands.literal("add").executes(c -> addFromPack(c.getSource().getPlayerOrException())))));
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> Tasks.later(20, () -> refresh(handler.getPlayer())));
		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			Tasks.every(20, Pets::maintain);
			Tasks.every(LABEL_PERIOD, Pets::tickLabels);
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			SHOWN.clear();
			LAST_XP.clear();
		});
	}

	public static Data data(ServerPlayer player) {
		return Profiles.of(player).get(KEY);
	}

	public static @Nullable Active active(ServerPlayer player) {
		Data data = data(player);
		if (data.active < 0 || data.active >= data.pets.size()) {
			return null;
		}
		Entry entry = data.pets.get(data.active);
		Pet pet = PetTable.find(entry.id);
		return pet == null ? null : new Active(pet, entry.level(), entry);
	}

	/** Whether the player's active pet is this one and at least this level. */
	public static boolean has(ServerPlayer player, String petId, int minLevel) {
		Active active = active(player);
		return active != null && active.pet().id().equals(petId) && active.level() >= minLevel;
	}

	/** A pet item at the given XP, as it appears in an inventory. */
	public static ItemStack stack(String petId, long xp) {
		ItemStack stack = CustomItems.stack(petId, 1);
		if (xp > 0) {
			ItemData.editExtra(stack, tag -> tag.putLong(XP_TAG, xp));
		}
		return stack;
	}

	/** Gives the player a fresh level 1 pet item; for the systems that drop pets. */
	public static void give(ServerPlayer player, String petId) {
		StationItems.give(player, stack(petId, 0));
		Records.petFound(player);
		Txt.send(player, "&dPet &8| &7You found a &f" + PetTable.find(petId).name() + "&7! Right-click it to call it.");
	}

	/** Pet XP for the active pet from a source other than skill XP, such as caravan goods delivered. */
	public static void addXp(ServerPlayer player, double xp) {
		Active active = active(player);
		if (active == null || xp <= 0) {
			return;
		}
		int before = active.level();
		active.entry().xp = Math.min(PetMath.xpFor(PetMath.MAX_LEVEL), active.entry().xp + Math.round(xp));
		Profiles.of(player).markDirty();
		if (active.entry().level() > before) {
			PlayerStats.invalidate(player);
			ActionBar.flash(player, Txt.of("&d" + active.pet().name() + " &7reached level &f" + active.entry().level()), 60);
			if (player.level() instanceof ServerLevel level) {
				Sfx.play(level, player.position(), SoundEvents.PLAYER_LEVELUP, 0.5f, 1.6f);
				ping(player);
			}
		}
	}

	/** The right-click on a pet item: it joins the player's pets and comes out. */
	private static boolean summon(AbilityUse use) {
		ServerPlayer player = use.player();
		if (!join(player, use.item(), use.stack())) {
			return false;
		}
		activate(player, data(player).pets.size() - 1);
		return true;
	}

	/** Moves one pet item into the player's pets, keeping its XP. False, with the item untouched, when the pets are full. */
	private static boolean join(ServerPlayer player, CustomItem item, ItemStack stack) {
		Data data = data(player);
		if (data.pets.size() >= ROSTER_LIMIT) {
			Txt.actionBar(player, "&cYour pets are full");
			return false;
		}
		data.pets.add(new Entry(item.id(), ItemData.of(stack).extra().getLongOr(XP_TAG, 0)));
		stack.shrink(1);
		Profiles.of(player).markDirty();
		return true;
	}

	/** The menu's own way to add pets: every pet item in the pack joins the pets without being called out. Returns how many did. */
	static int addFromPack(ServerPlayer player) {
		int added = 0;
		for (ItemStack stack : player.getInventory()) {
			CustomItem item = CustomItems.of(stack);
			if (item != null && item.kind() == ItemKind.PET && PetTable.find(item.id()) != null) {
				while (!stack.isEmpty() && join(player, item, stack)) {
					added++;
				}
			}
		}
		Txt.actionBar(player, added == 0 ? "&7No pet items in your pack" : "&d" + added + (added == 1 ? " pet" : " pets") + " added");
		return added;
	}

	/** Makes the pet at this roster index the active one; -1 sends the active pet home. */
	static void activate(ServerPlayer player, int index) {
		Profile profile = Profiles.of(player);
		profile.get(KEY).active = index;
		profile.markDirty();
		PlayerStats.invalidate(player);
		refresh(player);
		Active active = active(player);
		Txt.actionBar(player, active == null ? "&7Pet sent home" : "&d" + active.pet().name() + " &7is out");
	}

	/** Takes a pet out of the roster and gives it back as an item. */
	static void withdraw(ServerPlayer player, int index) {
		Data data = data(player);
		if (index < 0 || index >= data.pets.size()) {
			return;
		}
		Entry entry = data.pets.remove(index);
		if (data.active == index) {
			data.active = -1;
		} else if (data.active > index) {
			data.active--;
		}
		StationItems.give(player, stack(entry.id, entry.xp));
		Profiles.of(player).markDirty();
		PlayerStats.invalidate(player);
		refresh(player);
	}

	/** Brings the visible companion in line with the player's active pet (or the Miner's Lantern when nothing else is out). */
	static void refresh(ServerPlayer player) {
		Active active = active(player);
		String key = active != null ? active.pet().id() : Relics.lanternShown(player) ? "lantern" : null;
		Shown shown = SHOWN.get(player.getUUID());
		if (key == null) {
			if (shown != null) {
				shown.companion.stop();
				SHOWN.remove(player.getUUID());
			}
			WispLight.clear(player);
			return;
		}
		if (shown != null && key.equals(shown.key) && !shown.companion.scene().isEnded()) {
			return;
		}
		if (shown == null) {
			shown = new Shown();
			SHOWN.put(player.getUUID(), shown);
		}
		shown.key = key;
		shown.options = active != null ? active.pet().options() : new Companion.Options(0.45f, Companion.Options.DEFAULT.side(), Companion.Options.DEFAULT.height(), Companion.Options.DEFAULT.behind());
		ItemStack look = new ItemStack(active != null ? active.pet().shown() : Items.LANTERN);
		shown.companion = Companion.follow(player, look, shown.options);
		shown.label = null;
		shown.labelScene = null;
	}

	/** Once a second for everyone: the right companion, pet XP from skill XP, and the perks that work on a timer. */
	private static void maintain() {
		for (ServerPlayer player : Tasks.server().getPlayerList().getPlayers()) {
			refresh(player);
			Active active = active(player);
			PetPerks.maintain(player, active);
			if (active == null) {
				LAST_XP.remove(player.getUUID());
				continue;
			}
			earn(player, active);
		}
	}

	/** Turns what the skills gained since the last look into pet XP, and pays the XP bonuses some perks give. */
	private static void earn(ServerPlayer player, Active active) {
		Skill[] skills = Skill.values();
		double[] last = LAST_XP.get(player.getUUID());
		double[] now = new double[skills.length];
		for (Skill skill : skills) {
			now[skill.ordinal()] = Skills.xp(player, skill);
		}
		LAST_XP.put(player.getUUID(), now);
		if (last == null) {
			return;
		}
		double pet = 0;
		for (Skill skill : skills) {
			double gained = now[skill.ordinal()] - last[skill.ordinal()];
			if (gained <= 0) {
				continue;
			}
			pet += PetMath.xpFrom(gained, skill == active.pet().skill());
			double bonus = PetPerks.xpBonusPercent(active, skill);
			if (bonus > 0) {
				double extra = gained * bonus / 100;
				Skills.giveXp(player, skill, extra);
				now[skill.ordinal()] += extra;
			}
		}
		addXp(player, pet);
	}

	/** Every few ticks: the label follows the companion, and comes back after the companion was rebuilt in a new world or body. */
	private static void tickLabels() {
		for (Map.Entry<UUID, Shown> each : SHOWN.entrySet()) {
			ServerPlayer player = Tasks.server().getPlayerList().getPlayer(each.getKey());
			Shown shown = each.getValue();
			Active active = player == null ? null : active(player);
			if (active == null || shown.companion.scene() == null) {
				continue;
			}
			if (shown.labelScene != shown.companion.scene()) {
				shown.label = Displays.billboard(Displays.text(Txt.of(label(active)), Xf.identity().scale(0.4f)), Display.BillboardConstraints.CENTER);
				Displays.fullBright(shown.label);
				shown.companion.scene().add(shown.label);
				shown.labelScene = shown.companion.scene();
				shown.text = label(active);
			}
			String text = label(active);
			if (!text.equals(shown.text)) {
				shown.text = text;
				shown.label.setText(Txt.of(text));
				shown.labelScene.touch();
			}
			shown.label.setOverridePos(position(player, shown.options).add(0, 0.4, 0));
			shown.label.setTeleportDuration(4);
			WispLight.update(player, has(player, "pet_lantern_wisp", 25));
		}
	}

	private static String label(Active active) {
		return "&e" + active.pet().name() + " &7Lv &f" + active.level();
	}

	/** Where the companion hovers, the same spot the companion itself aims for. */
	static Vec3 position(ServerPlayer player, Companion.Options options) {
		double yaw = Math.toRadians(player.getYRot());
		double rx = -Math.cos(yaw), rz = -Math.sin(yaw);
		double fx = -Math.sin(yaw), fz = Math.cos(yaw);
		return player.position().add(rx * options.side() - fx * options.behind(), options.height(), rz * options.side() - fz * options.behind());
	}

	/** A small sparkle at the pet, for when a perk fires. */
	static void ping(ServerPlayer player) {
		Shown shown = SHOWN.get(player.getUUID());
		if (shown != null && player.level() instanceof ServerLevel level) {
			Vec3 at = position(player, shown.options);
			level.sendParticles(ParticleTypes.HAPPY_VILLAGER, at.x, at.y, at.z, 5, 0.15, 0.15, 0.15, 0.02);
		}
	}

	/** Tooltip and menu text: level, XP, the stats at that level and the perks with the ones reached marked. {@code xp} below 0 hides the progress line. */
	static List<String> describe(Pet pet, int level, long xp) {
		List<String> out = new ArrayList<>();
		out.add("&7Role: &f" + pet.role() + " &8| &7Level &f" + level + (level < PetMath.MAX_LEVEL ? "" : " &6MAX"));
		if (xp >= 0 && level < PetMath.MAX_LEVEL) {
			out.add("&7XP: &f" + Txt.num(xp - PetMath.xpFor(level)) + "&7/&f" + Txt.num(PetMath.toNext(level)));
		}
		for (Pet.StatRow row : pet.stats()) {
			out.add("&7" + row.stat().symbol() + " " + row.stat().displayName() + ": &a+" + row.at(level) + (row.lavaOnly() ? " &8(lava fishing only)" : ""));
		}
		int[] thresholds = {25, 50, 100};
		for (int i = 0; i < pet.perks().length; i++) {
			boolean reached = level >= thresholds[i];
			out.add((reached ? "&a" : "&8") + "Lv " + thresholds[i] + " " + pet.perks()[i].name() + ": " + (reached ? "&7" : "&8") + pet.perks()[i].text());
		}
		return out;
	}
}
