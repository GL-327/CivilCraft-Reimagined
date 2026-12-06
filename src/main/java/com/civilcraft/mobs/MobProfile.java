package com.civilcraft.mobs;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import org.jspecify.annotations.Nullable;

/**
 * What makes an entity one of ours. {@code typeId} names its {@link MobType}, or is null for a vanilla mob that only
 * rolled a level and tier. {@code damage} 0 means "vanilla attack x5, scaled by level and tier"; anything above is
 * the exact HP its attacks deal before the victim's defense.
 */
public record MobProfile(@Nullable String typeId, Family family, int level, int tier, double maxHp, double damage, double defense) {
	public static final Codec<MobProfile> CODEC = RecordCodecBuilder.create(i -> i.group(
		Codec.STRING.optionalFieldOf("type").forGetter(p -> Optional.ofNullable(p.typeId())),
		Codec.STRING.xmap(Family::valueOf, Family::name).fieldOf("family").forGetter(MobProfile::family),
		Codec.INT.fieldOf("level").forGetter(MobProfile::level),
		Codec.INT.fieldOf("tier").forGetter(MobProfile::tier),
		Codec.DOUBLE.fieldOf("max_hp").forGetter(MobProfile::maxHp),
		Codec.DOUBLE.fieldOf("damage").forGetter(MobProfile::damage),
		Codec.DOUBLE.fieldOf("defense").forGetter(MobProfile::defense)
	).apply(i, (type, family, level, tier, maxHp, damage, defense) -> new MobProfile(type.orElse(null), family, level, tier, maxHp, damage, defense)));

	public MobProfile withMaxHp(double newMaxHp) {
		return new MobProfile(typeId, family, level, tier, newMaxHp, damage, defense);
	}
}
