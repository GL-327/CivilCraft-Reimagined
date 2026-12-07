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
	Source source, String sourceText) {
	public record StatRow(Stat stat, int at1, int at25, int at50, int at100, boolean lavaOnly) {
		public int at(int level) {
			return PetMath.stat(level, at1, at25, at50, at100);
		}
	}

	public record Perk(String name, String text) {
	}

	public Companion.Options options() {
		return new Companion.Options(scale, Companion.Options.DEFAULT.side(), Companion.Options.DEFAULT.height(), Companion.Options.DEFAULT.behind());
	}
}
