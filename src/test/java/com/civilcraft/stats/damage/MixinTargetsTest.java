package com.civilcraft.stats.damage;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.mixin.MobAccessor;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Loads every class the damage pipeline injects into. With {@code defaultRequire: 1} a target that moved or changed
 * shape throws while the class loads, so a Minecraft update that breaks an injection point fails here, not on the
 * server. The handler check proves the mixins were really applied rather than silently skipped.
 */
class MixinTargetsTest {
	@BeforeAll
	static void bootstrap() {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
	}

	@Test
	void livingEntityHooks() {
		assertHandlers(LivingEntity.class, "resolve", "shield", "apply", "knockback", "armor", "magic", "nameplate", "customLoot");
	}

	@Test
	void playerSwingCapture() {
		assertHandlers(Player.class, "beginSwing", "endSwing");
	}

	@Test
	void serverPlayerPvpRule() {
		assertHandlers(ServerPlayer.class, "pvp");
	}

	@Test
	void mobHooks() {
		assertHandlers(Mob.class, "bossMelee", "keepCustomMobs");
		assertTrue(MobAccessor.class.isAssignableFrom(Mob.class), "MobAccessor was not applied to Mob");
	}

	private static void assertHandlers(Class<?> target, String... handlers) {
		List<String> methods = Arrays.stream(target.getDeclaredMethods()).map(Method::getName).toList();
		for (String handler : handlers) {
			assertTrue(methods.stream().anyMatch(name -> name.contains("civilcraft$" + handler)),
				"No civilcraft$" + handler + " handler in " + target.getSimpleName() + "; mixin not applied");
		}
	}
}
