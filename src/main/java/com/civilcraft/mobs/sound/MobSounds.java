package com.civilcraft.mobs.sound;

import com.civilcraft.core.Ids;
import com.civilcraft.mobs.MobType;
import com.civilcraft.mobs.Mobs;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;

/**
 * The voice of a custom mob. Each type has its own ambient, hurt, death and step events, named
 * {@code civilcraft:mob.<id>.<kind>}. The pack defines them in assets/civilcraft/sounds.json (written by tools/mob_sounds.py)
 * out of the game's own sound files, so a mob stops sounding like the zombie or skeleton under it.
 */
public final class MobSounds {
	public enum Kind {
		AMBIENT, HURT, DEATH, STEP;

		private final String suffix = name().toLowerCase(java.util.Locale.ROOT);
	}

	private static final Map<String, SoundEvent> EVENTS = new ConcurrentHashMap<>();

	private MobSounds() {
	}

	/** The mob's own sound of that kind, or null for a vanilla mob (or a type the pack has no sounds for), which keeps its own. */
	public static @Nullable SoundEvent of(Entity entity, Kind kind) {
		if (!(entity instanceof LivingEntity living)) {
			return null;
		}
		var profile = Mobs.storedProfile(living);
		if (profile == null || profile.typeId() == null || MobType.byId(profile.typeId()) == null) {
			return null;
		}
		String path = "mob." + profile.typeId() + "." + kind.suffix;
		return EVENTS.computeIfAbsent(path, key -> SoundEvent.createVariableRangeEvent(Ids.of(key)));
	}
}
