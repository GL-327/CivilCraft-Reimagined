package com.civilcraft.items;

import com.civilcraft.stats.StatMap;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.server.level.ServerPlayer;
import org.jspecify.annotations.Nullable;

/**
 * A set of armor pieces with bonuses at piece counts. Pieces are the items declared with {@code .set(id)}.
 *
 * <pre>{@code
 * ArmorSet.of("broodsilk", "Broodsilk")
 *     .bonus(2, "Webs slow nearby mobs.", Stat.DEFENSE, 40)
 *     .bonus(4, "Move faster.", Stat.SPEED, 20, Stat.CRIT_DAMAGE, 25)
 *     .upgradedBonus(4, "Move much faster.", Stat.SPEED, 35, Stat.CRIT_DAMAGE, 40)
 *     .register();
 * }</pre>
 */
public final class ArmorSet {
	/** What a bonus becomes when every worn piece is upgraded. */
	public record Variant(String description, StatMap stats) {
	}

	/**
	 * @param passive runs once a second for a player who wears at least this many pieces, or null
	 * @param upgraded the variant used when every worn piece is upgraded, or null to keep the normal bonus
	 */
	public record Bonus(int pieces, String description, StatMap stats, @Nullable Consumer<ServerPlayer> passive, @Nullable Variant upgraded) {
		public String description(boolean allUpgraded) {
			return allUpgraded && upgraded != null ? upgraded.description : description;
		}

		public StatMap stats(boolean allUpgraded) {
			return allUpgraded && upgraded != null ? upgraded.stats : stats;
		}
	}

	private final String id;
	private final String name;
	private final List<Bonus> bonuses = new ArrayList<>();

	private ArmorSet(String id, String name) {
		this.id = id;
		this.name = name;
	}

	public static ArmorSet of(String id, String name) {
		return new ArmorSet(id, name);
	}

	/** Stats granted from {@code pieces} worn pieces on, as stat and value pairs. */
	public ArmorSet bonus(int pieces, String description, Object... statValuePairs) {
		bonuses.add(new Bonus(pieces, description, StatMap.of(statValuePairs), null, null));
		bonuses.sort(Comparator.comparingInt(Bonus::pieces));
		return this;
	}

	/** Also runs this once a second while that bonus is active. The bonus has to be declared first. */
	public ArmorSet passive(int pieces, Consumer<ServerPlayer> hook) {
		int index = indexOf(pieces);
		Bonus bonus = bonuses.get(index);
		bonuses.set(index, new Bonus(pieces, bonus.description, bonus.stats, hook, bonus.upgraded));
		return this;
	}

	/** Replaces that bonus when every worn piece is upgraded: the lowest form among the worn pieces wins. */
	public ArmorSet upgradedBonus(int pieces, String description, Object... statValuePairs) {
		int index = indexOf(pieces);
		Bonus bonus = bonuses.get(index);
		bonuses.set(index, new Bonus(pieces, bonus.description, bonus.stats, bonus.passive,
			new Variant(description, StatMap.of(statValuePairs))));
		return this;
	}

	private int indexOf(int pieces) {
		for (int i = 0; i < bonuses.size(); i++) {
			if (bonuses.get(i).pieces == pieces) {
				return i;
			}
		}
		throw new IllegalStateException(id + ": declare the " + pieces + "-piece bonus first");
	}

	public ArmorSet register() {
		Sets.register(this);
		return this;
	}

	public String id() {
		return id;
	}

	public String name() {
		return name;
	}

	public List<Bonus> bonuses() {
		return List.copyOf(bonuses);
	}

	/** The registered items that belong to this set, helmet first. */
	public List<CustomItem> pieces() {
		return CustomItems.all().stream()
			.filter(item -> id.equals(item.set()))
			.sorted(Comparator.comparingInt(item -> item.kind().ordinal()))
			.toList();
	}
}
