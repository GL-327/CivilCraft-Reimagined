package com.civilcraft.items;

import java.util.function.Predicate;

/**
 * An active or passive power of an item. The handler returns false when it did not do anything, which
 * means no mana is spent and no cooldown starts.
 *
 * <pre>{@code
 * Ability.of("Blink", Trigger.RIGHT_CLICK, "Teleport 8 blocks ahead.", use -> { ... return true; }).mana(40).cooldown(6)
 * }</pre>
 */
public record Ability(String name, Trigger trigger, String description, Predicate<AbilityUse> handler, int mana, double cooldownSeconds) {
	public static Ability of(String name, Trigger trigger, String description, Predicate<AbilityUse> handler) {
		return new Ability(name, trigger, description, handler, 0, 0);
	}

	public Ability mana(int cost) {
		return new Ability(name, trigger, description, handler, cost, cooldownSeconds);
	}

	public Ability cooldown(double seconds) {
		return new Ability(name, trigger, description, handler, mana, seconds);
	}

	public int cooldownTicks() {
		return (int) Math.round(cooldownSeconds * 20);
	}
}
