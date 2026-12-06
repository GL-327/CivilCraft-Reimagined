package com.civilcraft.items.content;

import static com.civilcraft.stats.Stat.CRIT_DAMAGE;
import static com.civilcraft.stats.Stat.DAMAGE;
import static com.civilcraft.stats.Stat.INTELLIGENCE;
import static com.civilcraft.stats.Stat.STRENGTH;

import com.civilcraft.items.Ability;
import com.civilcraft.items.CustomItem;
import com.civilcraft.items.ItemKind;
import com.civilcraft.items.Look;
import com.civilcraft.items.Rarity;
import com.civilcraft.items.Recipe;
import com.civilcraft.items.Source;
import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.Trigger;
import com.civilcraft.stats.StatMap;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Shockwave;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/** G1 weapons: a sword with an altar upgrade, a bow and a staff with a movement ability. */
final class Weapons {
	private static final double DASH_SPEED = 1.5;
	private static final double DASH_LIFT = 0.25;

	private Weapons() {
	}

	static void register() {
		CustomItem.of("ironclad_blade", "Ironclad Blade", ItemKind.SWORD, Rarity.RARE)
			.look(Look.of(Items.IRON_SWORD).tint(0xA9BDD6))
			.stats(DAMAGE, 70, STRENGTH, 35, CRIT_DAMAGE, 15)
			.upgraded("Ascended", StatMap.of(DAMAGE, 130, STRENGTH, 60, CRIT_DAMAGE, 30))
			.upgradedLore("&7The edge has been taught to remember.")
			.lore("&7Forged from iron that was never", "&7allowed to rust.")
			.tier(1).source(Source.CRAFTED).sell(9_000).register();
		Recipe.shapeless("ironclad_blade", 1)
			.with("enchanted_iron", 4).with("brood_silk", 24).with("minecraft:stick", 8)
			.gate("collection", "iron:3").register();
		Recipe.upgrade("ironclad_blade").with("enchanted_diamond", 6).with("enchanted_iron", 8).with("brood_silk", 64).register();

		CustomItem.of("huntsman_longbow", "Huntsman's Longbow", ItemKind.BOW, Rarity.RARE)
			.look(Look.of(Items.BOW).tint(0xC7D9A5))
			.stats(DAMAGE, 65, CRIT_DAMAGE, 20)
			.lore("&7Strung with silk that never goes slack.")
			.tier(1).source(Source.CRAFTED).sell(8_500).register();
		Recipe.shapeless("huntsman_longbow", 1)
			.with("enchanted_iron", 3).with("brood_silk", 48, 2).with("minecraft:stick", 16).register();

		CustomItem.of("gale_staff", "Gale Staff", ItemKind.STAFF, Rarity.RARE)
			.look(Look.of(Items.BLAZE_ROD).tint(0xBFEFFF))
			.stats(DAMAGE, 25, INTELLIGENCE, 70)
			.ability(Ability.of("Gust Step", Trigger.RIGHT_CLICK, "Throw yourself forward on a gust of wind. You take no fall damage from the jump.", Weapons::gustStep)
				.mana(30).cooldown(4))
			.lore("&7It was never meant to be a weapon.")
			.tier(1).source(Source.CRAFTED).sell(8_000).register();
		Recipe.shapeless("gale_staff", 1)
			.with("enchanted_iron", 2).with("enchanted_diamond", 1).with("minecraft:blaze_rod", 8).register();
	}

	private static boolean gustStep(AbilityUse use) {
		ServerPlayer player = use.player();
		Vec3 look = player.getLookAngle();
		Vec3 start = player.position();
		if (player.onGround()) {
			Shockwave.ring(use.level(), start, 2.5, Shockwave.Options.DEFAULT);
		}
		player.setDeltaMovement(look.x * DASH_SPEED, look.y * DASH_SPEED + DASH_LIFT, look.z * DASH_SPEED);
		player.connection.send(new ClientboundSetEntityMotionPacket(player));
		player.resetFallDistance();
		Sfx.play(use.level(), start, SoundEvents.ENDER_DRAGON_FLAP, 0.8F, 1.4F);
		Sfx.helix(use.level(), start, 0.8, 2, 2, ParticleTypes.CLOUD, 32);
		return true;
	}
}
