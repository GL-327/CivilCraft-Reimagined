package com.civilcraft.items.content;

import static com.civilcraft.stats.Stat.DAMAGE;
import static com.civilcraft.stats.Stat.INTELLIGENCE;

import com.civilcraft.items.Ability;
import com.civilcraft.items.CustomItem;
import com.civilcraft.items.ItemKind;
import com.civilcraft.items.Look;
import com.civilcraft.items.Rarity;
import com.civilcraft.items.Recipe;
import com.civilcraft.items.Source;
import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.Trigger;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Shockwave;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/** The Gale Staff, a G1 staff with a movement ability. */
final class Weapons {
	private static final double DASH_SPEED = 1.5;
	private static final double DASH_LIFT = 0.25;

	private Weapons() {
	}

	static void register() {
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
