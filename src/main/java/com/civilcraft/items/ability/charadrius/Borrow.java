package com.civilcraft.items.ability.charadrius;

import static com.civilcraft.stats.Stat.ATTACK_SPEED;
import static com.civilcraft.stats.Stat.CRIT_DAMAGE;
import static com.civilcraft.stats.Stat.DEFENSE;
import static com.civilcraft.stats.Stat.HEALTH;
import static com.civilcraft.stats.Stat.SPEED;
import static com.civilcraft.stats.Stat.STRENGTH;

import com.civilcraft.core.Tasks;
import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.ability.gather.Buffs;
import com.civilcraft.items.ability.slayer.PlayerState;
import com.civilcraft.stats.StatMap;
import com.civilcraft.vfx.Fx;
import com.civilcraft.vfx.Sfx;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Borrowed Cleaver: every hit takes a note of what it hit. Using the cleaver wears the one trait that creature had most of, for as
 * long as it lasts, as strong as the creature was.
 */
public final class Borrow {
	public static final String CLEAVER = "borrowed_cleaver";

	static final int TICKS = 240;
	private static final String KEY = "borrowed_trait";
	private static final int WIND = 12;

	public enum Trait {
		QUICK("Quick", 0xA8F0FF),
		HARDENED("Hardened", 0xE8D9A0),
		SAVAGE("Savage", 0xFF6A55);

		private final String label;
		private final int colour;

		Trait(String label, int colour) {
			this.label = label;
			this.colour = colour;
		}

		public String label() {
			return label;
		}
	}

	private record Note(String name, Trait trait, double power, Vec3 where) {
	}

	private static final PlayerState<Note[]> NOTES = PlayerState.of(() -> new Note[1]);

	private Borrow() {
	}

	/** The trait a creature has most of, comparing its speed, health and attack against what a common mob has. */
	public static Trait trait(double speed, double health, double attack) {
		double quick = speed / 0.25;
		double hardened = health / 40;
		double savage = attack / 4;
		if (quick >= hardened && quick >= savage) {
			return Trait.QUICK;
		}
		return hardened >= savage ? Trait.HARDENED : Trait.SAVAGE;
	}

	/** How strong a borrowed trait is: how many times a common mob's share the creature had, from half to three times. */
	public static double power(Trait trait, double speed, double health, double attack) {
		double share = switch (trait) {
			case QUICK -> speed / 0.25;
			case HARDENED -> health / 40;
			case SAVAGE -> attack / 4;
		};
		return Math.clamp(share, 0.5, 3);
	}

	static StatMap stats(Trait trait, double power) {
		return switch (trait) {
			case QUICK -> StatMap.of(SPEED, 12 * power, ATTACK_SPEED, 10 * power);
			case HARDENED -> StatMap.of(DEFENSE, 70 * power, HEALTH, 50 * power);
			case SAVAGE -> StatMap.of(STRENGTH, 60 * power, CRIT_DAMAGE, 30 * power);
		};
	}

	/** On every hit: writes down what was hit. It costs nothing and never fires on its own. */
	public static boolean note(AbilityUse use) {
		LivingEntity victim = use.context().target();
		if (victim == null) {
			return false;
		}
		double speed = victim.getAttributeValue(Attributes.MOVEMENT_SPEED);
		double health = victim.getMaxHealth();
		double attack = victim.getAttribute(Attributes.ATTACK_DAMAGE) == null ? 0 : victim.getAttributeValue(Attributes.ATTACK_DAMAGE);
		Trait trait = trait(speed, health, attack);
		NOTES.get(use.player())[0] = new Note(victim.getType().getDescription().getString(), trait, power(trait, speed, health, attack), victim.position());
		return false;
	}

	public static boolean wear(AbilityUse use) {
		ServerPlayer player = use.player();
		Note note = NOTES.get(player)[0];
		if (note == null) {
			Rite.tell(player, "&cHit something first");
			return false;
		}
		NOTES.get(player)[0] = null;
		ServerLevel level = player.level();
		int colour = note.trait().colour;

		// Wind-up: motes lift out of the ground ring where you stand, one wave after another.
		Fx.circle(level, player.position(), 2.2, colour, WIND + 14);
		Sfx.play(level, player.position(), SoundEvents.AMETHYST_BLOCK_RESONATE, 1.2f, 0.5f);
		for (int tick : new int[] {0, 5, 10}) {
			Tasks.later(tick, () -> Fx.afterimage(player, colour, 16));
		}
		Fx.burst(level, note.where().add(0, 1, 0), 0.5, colour, 1, 16, "sigil");

		// Strike: the trait lands on you.
		Tasks.later(WIND, () -> {
			if (player.isRemoved()) {
				return;
			}
			Buffs.give(player, KEY, stats(note.trait(), note.power()), TICKS);
			Fx.pillar(level, player.position(), 4, 0.9, colour, 16);
			Fx.impact(level, player.position(), 0.8, colour);
			Rite.tell(player, "&7Borrowed: &f" + note.trait().label() + " &7from " + note.name());
			// Aftermath: its mark circles you until the trait runs out.
			Fx.aura(player, colour, TICKS, "sigil");
		});
		return true;
	}

	static @Nullable Trait noted(ServerPlayer player) {
		Note note = NOTES.get(player)[0];
		return note == null ? null : note.trait();
	}
}
