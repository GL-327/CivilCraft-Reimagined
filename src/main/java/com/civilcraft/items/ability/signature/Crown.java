package com.civilcraft.items.ability.signature;

import com.civilcraft.core.Tasks;
import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.CustomItems;
import com.civilcraft.items.ability.slayer.Casts;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.items.ability.slayer.PlayerState;
import com.civilcraft.stats.Mana;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Beam;
import com.civilcraft.vfx.Sfx;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/** Voidwalker's Crown: three pearls circle the head, and each big spell spends one to fire a homing bolt and give mana back. */
public final class Crown {
	public static final String ID = "voidwalkers_crown";

	private static final int PEARLS = 3;
	private static final int REGROW_TICKS = 120;
	private static final double MIN_COST = 30;
	private static final double REFUND = 0.25;
	private static final double BOLT_RANGE = 16;
	private static final double BOLT_BASE = 600;
	private static final int PURPLE = 0xA64DFF;

	private static final class Pearls {
		int count = PEARLS;
		long regrowAt;
	}

	private static final PlayerState<Pearls> PEARLS_LEFT = PlayerState.of(Pearls::new);
	private static final Ring RING = new Ring(Crown::wearing, PEARLS, new ItemStack(Items.ENDER_PEARL), 0.55, 2.0, 0.45f, 60);

	private Crown() {
	}

	public static void init() {
		Casts.onSpend((player, cost) -> {
			if (wearing(player) && cost >= MIN_COST) {
				cast(player, cost);
			}
		});
	}

	public static boolean wearing(ServerPlayer player) {
		return ID.equals(CustomItems.idOf(player.getItemBySlot(EquipmentSlot.HEAD)));
	}

	/** Once a second while worn: keeps the pearls circling and growing back, and the cast watcher running. */
	public static boolean orbit(AbilityUse use) {
		ServerPlayer player = use.player();
		Casts.watch(player);
		Pearls pearls = PEARLS_LEFT.get(player);
		if (pearls.count < PEARLS && Tasks.tick() >= pearls.regrowAt) {
			pearls.count++;
			pearls.regrowAt = Tasks.tick() + REGROW_TICKS;
			Sfx.play(use.level(), player.position(), SoundEvents.ENDER_EYE_LAUNCH, 0.6f, 1.6f);
		}
		RING.show(player, pearls.count);
		return false;
	}

	private static void cast(ServerPlayer player, double cost) {
		Pearls pearls = PEARLS_LEFT.get(player);
		if (pearls.count == 0) {
			return;
		}
		LivingEntity target = Gear.nearestEnemy(player, player.position(), BOLT_RANGE);
		if (target == null) {
			return;
		}
		if (pearls.count == PEARLS) {
			pearls.regrowAt = Tasks.tick() + REGROW_TICKS;
		}
		pearls.count--;
		RING.show(player, pearls.count);
		Mana.restore(player, cost * REFUND);
		Vec3 from = player.position().add(0, player.getBbHeight() + 0.1, 0);
		Vec3 to = target.position().add(0, target.getBbHeight() / 2, 0);
		Beam.fire(player.level(), from, to, new Beam.Options(PURPLE, 0.12f, 8, true));
		Sfx.burst(player.level(), to, ParticleTypes.REVERSE_PORTAL, 14, 0.3);
		Sfx.play(player.level(), from, SoundEvents.ENDERMAN_TELEPORT, 0.8f, 1.5f);
		Damage.deal(target, player, Hit.ability(BOLT_BASE, 1.0).ignoringIFrames().knockback(0));
	}
}
