package com.civilcraft.mobs.example;

import com.civilcraft.core.Perms;
import com.civilcraft.mobs.Family;
import com.civilcraft.mobs.Loot;
import com.civilcraft.mobs.MobType;
import com.civilcraft.mobs.boss.BossFight;
import com.civilcraft.mobs.boss.Moves;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Reference fight, started with {@code /cca boss test}: a giant zombie tuned for one G1 player (300 HP, 160
 * defense, about 190 effective DPS with dodging), so roughly 50 s to kill. A G1 player survives 8 basic hits; the
 * heavy attacks take 40-50% of their HP and are always telegraphed. Delete this file and its init line when the real
 * bosses exist.
 */
public final class BarrowBrute extends BossFight {
	static final MobType TYPE = MobType.define("barrow_brute", EntityTypes.ZOMBIE)
		.name("Barrow Brute").family(Family.ZOMBIE).level(15)
		.hp(8_000).damage(100).defense(20)
		.scale(2.6).speed(0.85)
		// The helmet also keeps it from burning in daylight.
		.equip(EquipmentSlot.HEAD, "minecraft:chainmail_helmet")
		.equip(EquipmentSlot.MAINHAND, "minecraft:iron_axe");

	static final Loot LOOT = Loot.of(
		Loot.drop("minecraft:rotten_flesh", 4, 10, 1),
		Loot.drop("minecraft:bone", 2, 6, 0.8),
		Loot.drop("feral_essence", 2, 4, 1),
		Loot.rare("minecraft:diamond", 0.15),
		Loot.rare("minecraft:totem_of_undying", 0.03));

	private static final double ARENA_RADIUS = 16;

	BarrowBrute(ServerLevel level, Vec3 centre) {
		super(TYPE, level, centre, ARENA_RADIUS);
		basicAttack(100, 1.6);
		enrageAfter(150);
		loot(LOOT, 0.05);

		move(Moves.slam("Grave Slam", 5.5, 340).cooldown(8).windup(1.4));
		move(Moves.charge("Barrow Charge", 14, 3, 300).cooldown(11).windup(1.2));
		move(Moves.nova("Bone Nova", 3, 9, 400).fromPhase(2).cooldown(12).windup(1.6).weight(1.5));

		phase(0.5, () -> boss().addEffect(new MobEffectInstance(MobEffects.SPEED, MobEffectInstance.INFINITE_DURATION, 0)));
	}

	/** Each extra player adds 60% HP and speeds attacks up a little. */
	@Override
	protected double healthScale(int participants) {
		return 1 + 0.6 * (participants - 1);
	}

	@Override
	protected double cadenceScale(int participants) {
		return Math.max(0.7, 1 - 0.1 * (participants - 1));
	}

	public static void init() {
		CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) -> dispatcher.register(Commands.literal("cca")
			.then(Commands.literal("boss").requires(Perms.admin())
				.then(Commands.literal("test").executes(c -> {
					ServerPlayer player = c.getSource().getPlayerOrException();
					new BarrowBrute(player.level(), arenaCentre(player)).start();
					return 1;
				})))));
	}

	/** A spot a few blocks in front of the player, on the ground, so the boss does not rise on top of them. */
	private static Vec3 arenaCentre(ServerPlayer player) {
		HitResult hit = player.pick(12, 1f, false);
		if (hit instanceof BlockHitResult block && hit.getType() == HitResult.Type.BLOCK) {
			return Vec3.atBottomCenterOf(block.getBlockPos().above());
		}
		Vec3 ahead = player.getLookAngle().multiply(1, 0, 1).normalize().scale(8);
		return player.position().add(ahead);
	}
}
