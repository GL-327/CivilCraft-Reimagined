package com.civilcraft.skills;

import com.civilcraft.core.Ids;
import com.civilcraft.core.Tasks;
import com.civilcraft.gather.GatherBlocks;
import com.civilcraft.mixin.gather.FishingHookAccessor;
import com.civilcraft.mixin.gather.LivingUseAccessor;
import com.civilcraft.vfx.Sfx;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/** Perks that change how the player's body behaves: resistances, vision, breath, hunger, bite warnings and potion drinking. */
final class BodyPerks {
	private static final Identifier KNOCKBACK = Ids.of("perk_knockback");
	private static final Identifier OXYGEN = Ids.of("perk_oxygen");
	private static final Identifier LUCK = Ids.of("perk_luck");
	private static final Identifier DIG = Ids.of("perk_dig");

	private static final int EFFECT_TICKS = 260;
	private static final int EFFECT_REFRESH_BELOW = 120;
	private static final int BITE_WARNING_TICKS = 10;
	private static final int CHIME_RADIUS = 3;

	private static final Map<UUID, Integer> FOOD = new HashMap<>();
	private static final Map<UUID, Integer> WARNED_HOOK = new HashMap<>();

	private BodyPerks() {
	}

	static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			Tasks.every(1, BodyPerks::everyTick);
			Tasks.every(10, BodyPerks::slow);
			Tasks.every(40, BodyPerks::chime);
		});
		ServerPlayerEvents.LEAVE.register(player -> {
			FOOD.remove(player.getUUID());
			WARNED_HOOK.remove(player.getUUID());
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			FOOD.clear();
			WARNED_HOOK.clear();
		});
	}

	private static void everyTick() {
		for (ServerPlayer player : Tasks.server().getPlayerList().getPlayers()) {
			SkillData data = Skills.data(player);
			if (data.has(Perk.PATIENT_CAST)) {
				biteWarning(player);
			}
			if (data.has(Perk.BOTTLE_BANDOLIER) && player.isUsingItem() && player.getUseItem().is(Items.POTION)) {
				drinkFaster(player);
			}
			if (data.has(Perk.OBSIDIAN_HANDS) && Tasks.tick() % 4 == 0) {
				obsidianHands(player);
			}
		}
	}

	private static void slow() {
		for (ServerPlayer player : Tasks.server().getPlayerList().getPlayers()) {
			SkillData data = Skills.data(player);
			ServerLevel level = player.level();
			boolean underground = player.getY() < 0;
			boolean forest = (data.has(Perk.ROOTED) || data.has(Perk.CANOPY_EYES)) && When.inForest(player, level);
			double knockback = 0;
			if (data.has(Perk.FIRM_FOOTING)) {
				knockback += Perk.FIRM_FOOTING.value();
			}
			if (data.has(Perk.ROCK_STEADY) && underground) {
				knockback += Perk.ROCK_STEADY.value();
			}
			if (data.has(Perk.ROOTED) && forest) {
				knockback += Perk.ROOTED.value();
			}
			if (!data.has(Perk.OBSIDIAN_HANDS)) {
				modify(player, Attributes.BLOCK_BREAK_SPEED, DIG, 0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
			}
			modify(player, Attributes.KNOCKBACK_RESISTANCE, KNOCKBACK, knockback / 100, AttributeModifier.Operation.ADD_VALUE);
			modify(player, Attributes.OXYGEN_BONUS, OXYGEN, data.has(Perk.DEEP_LUNGS) ? Perk.DEEP_LUNGS.value() / 100 : 0, AttributeModifier.Operation.ADD_VALUE);
			boolean rod = player.getMainHandItem().is(Items.FISHING_ROD) || player.getOffhandItem().is(Items.FISHING_ROD);
			modify(player, Attributes.LUCK, LUCK, rod && data.has(Perk.TREASURE_NOSE) ? Perk.TREASURE_NOSE.value() : 0, AttributeModifier.Operation.ADD_VALUE);

			if (data.has(Perk.LAMP_EYES) && underground || data.has(Perk.CANOPY_EYES) && forest && level.isDarkOutside()) {
				quietEffect(player, MobEffects.NIGHT_VISION);
			}
			if (rod && data.has(Perk.GILL_TONIC)) {
				quietEffect(player, MobEffects.WATER_BREATHING);
			}
			if (data.has(Perk.IRON_STOMACH)) {
				ironStomach(player);
			}
		}
	}

	/** Hunger only goes up by eating, so a rise between two looks is a meal; a fifth more of it is added. */
	private static void ironStomach(ServerPlayer player) {
		int food = player.getFoodData().getFoodLevel();
		Integer before = FOOD.put(player.getUUID(), food);
		if (before == null || food <= before) {
			return;
		}
		double extra = (food - before) * Perk.IRON_STOMACH.value() / 100;
		int bonus = (int) extra + (player.getRandom().nextDouble() < extra - (int) extra ? 1 : 0);
		if (bonus > 0) {
			int total = Math.min(20, food + bonus);
			player.getFoodData().setFoodLevel(total);
			FOOD.put(player.getUUID(), total);
		}
	}

	private static void biteWarning(ServerPlayer player) {
		FishingHook hook = player.fishing;
		if (hook == null) {
			WARNED_HOOK.remove(player.getUUID());
			return;
		}
		int left = ((FishingHookAccessor) hook).civilcraft$timeUntilHooked();
		if (left > 0 && left <= BITE_WARNING_TICKS && !Integer.valueOf(hook.getId()).equals(WARNED_HOOK.get(player.getUUID()))) {
			WARNED_HOOK.put(player.getUUID(), hook.getId());
			ServerLevel level = player.level();
			level.sendParticles(ParticleTypes.FISHING, hook.getX(), hook.getY(), hook.getZ(), 10, 0.25, 0, 0.25, 0.02);
			whisper(player, Holder.direct(SoundEvents.FISHING_BOBBER_SPLASH), 0.25f, 1.4f);
		}
	}

	/** Drinking takes 32 ticks; a one in five chance each tick of counting an extra one makes it 20% shorter on average. */
	private static void drinkFaster(ServerPlayer player) {
		LivingUseAccessor use = (LivingUseAccessor) (LivingEntity) player;
		if (use.civilcraft$useItemRemaining() > 2 && player.getRandom().nextDouble() < Perk.BOTTLE_BANDOLIER.value() / 100) {
			use.civilcraft$setUseItemRemaining(use.civilcraft$useItemRemaining() - 1);
		}
	}

	/** The client predicts breaking from its own copy of the attribute, so the bonus is switched on while the player looks at obsidian. */
	private static void obsidianHands(ServerPlayer player) {
		boolean onObsidian = player.pick(player.blockInteractionRange(), 0f, false) instanceof BlockHitResult hit
			&& hit.getType() == HitResult.Type.BLOCK && player.level().getBlockState(hit.getBlockPos()).is(Blocks.OBSIDIAN);
		modify(player, Attributes.BLOCK_BREAK_SPEED, DIG, onObsidian ? Perk.OBSIDIAN_HANDS.value() / 100 : 0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
	}

	private static void chime() {
		for (ServerPlayer player : Tasks.server().getPlayerList().getPlayers()) {
			if (Perks.has(player, Perk.ORE_CHIME) && oreNearby(player)) {
				whisper(player, SoundEvents.NOTE_BLOCK_CHIME, 0.2f, 1.7f);
				Sfx.burst(player.level(), player.getEyePosition(), ParticleTypes.END_ROD, 1, 0.01);
			}
		}
	}

	private static boolean oreNearby(ServerPlayer player) {
		ServerLevel level = player.level();
		BlockPos center = player.blockPosition();
		for (BlockPos pos : BlockPos.betweenClosed(center.offset(-CHIME_RADIUS, -CHIME_RADIUS, -CHIME_RADIUS), center.offset(CHIME_RADIUS, CHIME_RADIUS, CHIME_RADIUS))) {
			BlockState state = level.getBlockState(pos);
			if (!state.isAir() && GatherBlocks.isOre(state)) {
				return true;
			}
		}
		return false;
	}

	/** A sound only this player hears. */
	private static void whisper(ServerPlayer player, Holder<SoundEvent> sound, float volume, float pitch) {
		player.connection.send(new ClientboundSoundPacket(sound, SoundSource.PLAYERS, player.getX(), player.getY(), player.getZ(), volume, pitch, player.getRandom().nextLong()));
	}

	/** Long enough to bridge the check interval, short enough that the icon and the glow fade soon after the condition ends. */
	private static void quietEffect(ServerPlayer player, Holder<MobEffect> effect) {
		MobEffectInstance current = player.getEffect(effect);
		if (current == null || current.getDuration() < EFFECT_REFRESH_BELOW) {
			player.addEffect(new MobEffectInstance(effect, EFFECT_TICKS, 0, true, false, false));
		}
	}

	/** Sets or clears one modifier of ours; an unchanged value is left alone so the attribute is not resent every check. */
	private static void modify(ServerPlayer player, Holder<Attribute> attribute, Identifier id, double amount, AttributeModifier.Operation operation) {
		AttributeInstance instance = player.getAttribute(attribute);
		if (instance == null) {
			return;
		}
		AttributeModifier current = instance.getModifier(id);
		if (amount == 0) {
			if (current != null) {
				instance.removeModifier(id);
			}
		} else if (current == null || current.amount() != amount) {
			instance.addOrUpdateTransientModifier(new AttributeModifier(id, amount, operation));
		}
	}
}
