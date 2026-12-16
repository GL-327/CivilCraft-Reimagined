package com.civilcraft.items.pet;

import com.civilcraft.items.Rarity;
import com.civilcraft.items.Source;
import com.civilcraft.skills.Skill;
import com.civilcraft.stats.Stat;
import com.civilcraft.vfx.Companion;
import net.minecraft.world.item.Item;
import org.jspecify.annotations.Nullable;

/**
 * One pet row. {@code stats} give each stat at levels 1, 25, 50 and 100; {@code lavaOnly} stats do not join the player's stat
 * map (they count only while lava fishing). {@code perks} are the names and texts at levels 25, 50 and 100.
 */
public record Pet(String id, String name, Rarity rarity, Item shown, float scale, String role, @Nullable Skill skill, StatRow[] stats, Perk[] perks,
	Source source, String sourceText, Boon[] boons) {
	/** Perk levels, one for each perk and each boon. */
	public static final int[] PERK_LEVELS = {25, 50, 100};

	public Pet(String id, String name, Rarity rarity, Item shown, float scale, String role, @Nullable Skill skill, StatRow[] stats, Perk[] perks,
		Source source, String sourceText) {
		this(id, name, rarity, shown, scale, role, skill, stats, perks, source, sourceText, new Boon[0]);
	}

	public record StatRow(Stat stat, int at1, int at25, int at50, int at100, boolean lavaOnly) {
		public int at(int level) {
			return PetMath.stat(level, at1, at25, at50, at100);
		}
	}

	public record Perk(String name, String text) {
	}

	/** Whether the pet has an icon of its own: the ones made at the altar do, the first twelve borrow their item. */
	public boolean drawn() {
		return boons.length > 0;
	}

	/** The boons of this kind the pet has earned at this level. */
	public java.util.List<Boon> boons(int level, Boon.Kind kind) {
		java.util.List<Boon> out = new java.util.ArrayList<>();
		for (int i = 0; i < boons.length && i < PERK_LEVELS.length; i++) {
			if (boons[i] != null && boons[i].kind() == kind && level >= PERK_LEVELS[i]) {
				out.add(boons[i]);
			}
		}
		return out;
	}

	public Companion.Options options() {
		return new Companion.Options(scale, Companion.Options.DEFAULT.side(), Companion.Options.DEFAULT.height(), Companion.Options.DEFAULT.behind());
	}
}
