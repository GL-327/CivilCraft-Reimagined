package com.civilcraft.world.tunnel.run;

import com.civilcraft.mobs.Mobs;
import com.civilcraft.slayer.Kit;
import com.civilcraft.stats.PlayerStats;
import com.civilcraft.stats.Stat;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The bad copies of the team: mobs wearing a contractor's head and the look of their armour, with a name that did not come through. */
final class Doubles {
	/** Marks a mob as one of a run's doubles: the tag is followed by the run's id. */
	static final String TAG = "tunnel_double_";

	private static final EquipmentSlot[] WORN = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
	private static final int PLACE_TRIES = 8;

	/** What a contractor looked like when the team stepped through. The stacks are copies and never given to anyone. */
	record Look(UUID id, String name, ItemStack head, ItemStack chest, ItemStack legs, ItemStack feet, double score) {
		ItemStack of(EquipmentSlot slot) {
			return switch (slot) {
				case HEAD -> head;
				case CHEST -> chest;
				case LEGS -> legs;
				default -> feet;
			};
		}
	}

	private Doubles() {
	}

	static Look look(ServerPlayer player) {
		ItemStack head = new ItemStack(Items.PLAYER_HEAD);
		head.set(DataComponents.PROFILE, ResolvableProfile.createResolved(player.getGameProfile()));
		return new Look(player.getUUID(), player.getGameProfile().name(), head, plain(player.getItemBySlot(EquipmentSlot.CHEST)),
			plain(player.getItemBySlot(EquipmentSlot.LEGS)), plain(player.getItemBySlot(EquipmentSlot.FEET)), score(player));
	}

	/** How well kitted out a contractor is; the keeper is the copy of whoever scores highest. */
	static double score(ServerPlayer player) {
		return score(PlayerStats.get(player, Stat.HEALTH), PlayerStats.get(player, Stat.DEFENSE), PlayerStats.get(player, Stat.DAMAGE),
			PlayerStats.get(player, Stat.STRENGTH));
	}

	static double score(double health, double defense, double damage, double strength) {
		return health + defense * 2 + damage * (1 + strength / 100) * 3;
	}

	/** The same item with its looks and none of its stats or tags, so a copy of a custom piece can not be mistaken for it. */
	private static ItemStack plain(ItemStack worn) {
		if (worn.isEmpty()) {
			return ItemStack.EMPTY;
		}
		ItemStack copy = worn.copy();
		copy.remove(DataComponents.CUSTOM_DATA);
		copy.set(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
		return copy;
	}

	/** Puts the contractor's head and armour on {@code mob}. Nothing it wears is ever dropped. */
	static void dress(Mob mob, Look look) {
		for (EquipmentSlot slot : WORN) {
			mob.setItemSlot(slot, look.of(slot).copy());
			mob.setDropChance(slot, 0);
		}
		mob.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
		mob.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
		mob.setCanPickUpLoot(false);
	}

	/** One bad copy of {@code look} somewhere near {@code around}, or null if no room was found in a few tries. */
	static Mob spawn(ServerLevel level, Vec3 around, Look look, int depth, long nameSeed, String owner, int runId, Random random) {
		for (int i = 0; i < PLACE_TRIES; i++) {
			double x = around.x + (random.nextDouble() - 0.5) * 8;
			double z = around.z + (random.nextDouble() - 0.5) * 8;
			Vec3 pos = Kit.ground(level, x, z, around.y);
			if (!level.noCollision(new AABB(pos.x - 0.4, pos.y + 0.05, pos.z - 0.4, pos.x + 0.4, pos.y + 2, pos.z + 0.4))) {
				continue;
			}
			Mob mob = Mobs.spawnTiered(EntityTypes.ZOMBIE, level, pos, Depths.mobLevel(depth), Depths.mobTier(depth), owner);
			// A zombie can come out a baby on a chicken: neither belongs here.
			if (mob instanceof Zombie zombie) {
				zombie.setBaby(false);
			}
			for (Entity rider : List.copyOf(mob.getPassengers())) {
				rider.discard();
			}
			dress(mob, look);
			mob.addTag(TAG + runId);
			Mobs.alias(mob, Names.name(look.name(), depth, nameSeed));
			return mob;
		}
		return null;
	}
}
