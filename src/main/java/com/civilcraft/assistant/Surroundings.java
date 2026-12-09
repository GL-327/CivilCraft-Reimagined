package com.civilcraft.assistant;

import com.civilcraft.mobs.Mobs;
import com.civilcraft.settlement.Settlement;
import com.civilcraft.settlement.Settlements;
import com.civilcraft.stats.Vitals;
import eu.pb4.sgui.api.SguiUtils;
import eu.pb4.sgui.api.gui.SimpleGui;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * What is around a player right now, in a few plain words: the place, the hour, the weather, the light, how they are, what is
 * hostile and close, who else is near, what they are looking at and what is on their screen. It goes with every question, so she can speak of where they
 * are as someone who is there with them, and she watches it between questions to speak up by herself.
 */
final class Surroundings {
	static final int THREAT_RANGE = 16;
	static final int PEOPLE_RANGE = 32;
	/** A hostile thing this close that the player is not facing is behind them. */
	static final int BEHIND_RANGE = 6;
	/** More than this many blocks above or below the player, it is not behind them. */
	static final double BEHIND_RISE = 2.5;
	static final double REACH = 5.0;
	static final int DARK = 4;
	static final int DIM = 8;
	static final int STARVING = 6;
	static final int HUNGRY = 12;
	private static final int KINDS_SHOWN = 3;
	private static final int FULL_ARMOUR = 20;
	private static final int NAME_LENGTH = 28;
	private static final long DAY = 24_000;

	/** One kind of hostile thing near the player: what it is called, how many there are and how far off the nearest is, in blocks. */
	record Threat(String name, int count, int nearest) {
	}

	/**
	 * Everything she can see. {@code behind} is the nearest hostile thing the player has their back to, or nothing, and
	 * {@code screen} is what the player's own screen shows them: what they have open, what they hold and what they wear.
	 */
	record View(String town, String biome, String hour, String weather, int light, boolean sky, boolean underground, int health, int maxHealth,
				int food, List<String> state, List<Threat> threats, String behind, List<String> people, String lookingAt, List<String> screen) {
		/** All of it on one line, for the model to read and for her to say when she has nothing better. */
		String line() {
			List<String> parts = new ArrayList<>();
			if (!town.isEmpty()) {
				parts.add("in the town of " + town);
			}
			if (!biome.isEmpty()) {
				parts.add(biome);
			}
			if (!hour.isEmpty()) {
				parts.add(hour);
			}
			if (!weather.isEmpty()) {
				parts.add(weather);
			}
			if (light < DIM) {
				parts.add(light < DARK ? "dark" : "dim");
			}
			parts.add(underground ? "underground" : sky ? "under open sky" : "under cover");
			parts.add("health " + health + " of " + maxHealth);
			if (food <= HUNGRY) {
				parts.add(food <= STARVING ? "starving" : "hungry");
			}
			parts.addAll(state);
			if (threats.isEmpty()) {
				parts.add("nothing hostile close");
			} else {
				List<String> kinds = new ArrayList<>();
				for (Threat threat : threats) {
					kinds.add(counted(threat.name(), threat.count()));
				}
				parts.add("hostile close by: " + listed(kinds) + ", the nearest " + threats.getFirst().nearest() + " blocks off" + (behind.isEmpty() ? "" : " and behind them"));
			}
			if (!people.isEmpty()) {
				parts.add("people near: " + listed(people));
			}
			if (!lookingAt.isEmpty()) {
				parts.add("looking at " + lookingAt);
			}
			if (!screen.isEmpty()) {
				parts.add("on their screen: " + listed(screen));
			}
			return String.join(", ", parts);
		}
	}

	private Surroundings() {
	}

	static View of(ServerPlayer player) {
		ServerLevel level = player.level();
		BlockPos feet = player.blockPosition();
		BlockPos eyes = BlockPos.containing(player.getEyePosition());
		boolean open = level.dimensionType().hasSkyLight();
		boolean sky = open && level.canSeeSky(eyes);
		Settlement settlement = Settlements.at(level, feet);
		String biome = level.getBiome(feet).unwrapKey().map(key -> key.identifier().getPath().replace('_', ' ')).orElse("");
		String weather = !open ? "" : level.isThundering() ? "thunderstorm" : level.isRaining() ? "rain" : "clear sky";

		List<String> state = new ArrayList<>();
		if (player.isUnderWater()) {
			state.add("under water");
		} else if (player.isInWater()) {
			state.add("in water");
		}
		if (player.isOnFire()) {
			state.add("on fire");
		}
		if (player.isSleeping()) {
			state.add("asleep");
		}
		Entity ride = player.getVehicle();
		if (ride != null) {
			state.add("riding " + counted(plain(ride.getName().getString()), 1));
		}

		Vec3 from = player.getEyePosition();
		Vec3 facing = player.getLookAngle();
		Map<String, int[]> kinds = new LinkedHashMap<>();
		String behind = "";
		int behindAt = BEHIND_RANGE + 1;
		for (LivingEntity near : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(THREAT_RANGE), mob -> mob instanceof Enemy && mob.isAlive())) {
			// The kind of thing it is, not its name plate: level and health would end up in what she says, and two zombies would not be two.
			String name = plain(Mobs.plainName(near));
			int far = (int) Math.round(near.distanceTo(player));
			int[] seen = kinds.computeIfAbsent(name, key -> new int[] {0, Integer.MAX_VALUE});
			seen[0]++;
			seen[1] = Math.min(seen[1], far);
			Vec3 to = near.getEyePosition().subtract(from);
			if (far < behindAt && behind(to, facing, near.getY() - player.getY()) && player.hasLineOfSight(near)) {
				behind = name;
				behindAt = far;
			}
		}
		List<Threat> threats = new ArrayList<>();
		kinds.forEach((name, seen) -> threats.add(new Threat(name, seen[0], seen[1])));
		threats.sort(Comparator.comparingInt(Threat::nearest));

		List<String> people = new ArrayList<>();
		for (ServerPlayer other : level.players()) {
			if (other != player && !other.isSpectator() && other.distanceTo(player) <= PEOPLE_RANGE && people.size() < KINDS_SHOWN) {
				people.add(other.getPlainTextName());
			}
		}

		String lookingAt = "";
		HitResult hit = player.pick(REACH, 1.0f, false);
		if (hit.getType() == HitResult.Type.BLOCK && hit instanceof BlockHitResult block) {
			lookingAt = counted(plain(level.getBlockState(block.getBlockPos()).getBlock().getName().getString()), 1);
		}

		List<String> screen = new ArrayList<>();
		if (player.containerMenu != player.inventoryMenu) {
			String title = SguiUtils.getCurrentGui(player) instanceof SimpleGui menu && menu.getTitle() != null ? plain(menu.getTitle().getString()) : "";
			screen.add(title.isEmpty() ? "a container open" : "the menu " + title + " open");
		}
		ItemStack held = player.getMainHandItem();
		if (!held.isEmpty()) {
			boolean worn = held.isDamageableItem() && held.getDamageValue() * 10 >= held.getMaxDamage() * 9;
			screen.add("holding " + counted(plain(held.getHoverName().getString()), 1) + (worn ? " that is nearly broken" : ""));
		}
		int armour = player.getArmorValue();
		screen.add(armour == 0 ? "no armour" : "armour " + armour + " of " + FULL_ARMOUR);
		for (MobEffectInstance effect : player.getActiveEffects()) {
			if (screen.size() < KINDS_SHOWN + 3) {
				screen.add("under " + plain(effect.getEffect().value().getDisplayName().getString()));
			}
		}
		if (player.getAirSupply() < player.getMaxAirSupply() / 2) {
			screen.add("air running out");
		}

		return new View(settlement == null || settlement.name == null ? "" : settlement.name, biome, open ? hour(level.getOverworldClockTime()) : "", weather,
			Light.level(player), sky, !sky && feet.getY() < level.getSeaLevel(), (int) Math.ceil(Vitals.hp(player)), (int) Math.round(Vitals.maxHp(player)),
			player.getFoodData().getFoodLevel(), state, List.copyOf(threats.subList(0, Math.min(KINDS_SHOWN, threats.size()))), behind, people, lookingAt, screen);
	}

	/**
	 * True for something the player has their back to and could be reached by: {@code to} runs from their eyes to its eyes and
	 * {@code rise} is how far above their feet it stands. A thing on the floor above or in the cave below is not behind them.
	 */
	static boolean behind(Vec3 to, Vec3 facing, double rise) {
		return Math.abs(rise) <= BEHIND_RISE && to.lengthSqr() > 0.01 && to.normalize().dot(facing) < 0.2;
	}

	/** The hour in a word, from the ticks of the day's clock. */
	static String hour(long ticks) {
		long time = Math.floorMod(ticks, DAY);
		if (time < 1_000) {
			return "sunrise";
		}
		if (time < 11_000) {
			return "day";
		}
		if (time < 13_000) {
			return "sunset";
		}
		return time < 23_000 ? "night" : "dawn";
	}

	/** A name as she would say it in the middle of a sentence: lower case, no stray spaces, not too long. */
	static String plain(String name) {
		String out = name.strip().toLowerCase(Locale.ROOT);
		return out.length() <= NAME_LENGTH ? out : out.substring(0, NAME_LENGTH).strip();
	}

	/** "a creeper", "an enderman", "3 zombies". */
	static String counted(String name, int count) {
		if (name.isEmpty()) {
			return count == 1 ? "something" : count + " things";
		}
		if (count == 1) {
			return ("aeiou".indexOf(name.charAt(0)) >= 0 ? "an " : "a ") + name;
		}
		return count + " " + plural(name);
	}

	static String plural(String name) {
		if (name.endsWith("man")) {
			return name.substring(0, name.length() - 3) + "men";
		}
		if (name.endsWith("s") || name.endsWith("x") || name.endsWith("ch") || name.endsWith("sh")) {
			return name + "es";
		}
		if (name.length() > 1 && name.endsWith("y") && "aeiou".indexOf(name.charAt(name.length() - 2)) < 0) {
			return name.substring(0, name.length() - 1) + "ies";
		}
		return name + "s";
	}

	/** "a", "a and b", "a, b and c": never a comma before the and. */
	static String listed(List<String> items) {
		if (items.size() <= 1) {
			return items.isEmpty() ? "" : items.getFirst();
		}
		return String.join(", ", items.subList(0, items.size() - 1)) + " and " + items.getLast();
	}
}
