package com.civilcraft.gather;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.mixin.gather.BrewingStandAccessor;
import com.civilcraft.mixin.gather.FishingHookAccessor;
import com.civilcraft.mixin.gather.LivingUseAccessor;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownSplashPotion;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Loads every class the gathering hooks inject into: a Minecraft update that moves an injection point fails here, not on the server. */
class GatherMixinTargetsTest {
	@BeforeAll
	static void bootstrap() {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
	}

	@Test
	void placedBlockTracking() {
		assertHandlers(LevelChunk.class, "trackPlaced");
		assertHandlers(BlockItem.class, "markPlaced");
	}

	@Test
	void brewing() throws ClassNotFoundException {
		assertHandlers(BrewingStandBlockEntity.class, "markBrewed", "tickStart", "tickEnd");
		assertHandlers(Class.forName("net.minecraft.world.inventory.BrewingStandMenu$PotionSlot"), "taken");
		assertTrue(BrewingStandAccessor.class.isAssignableFrom(BrewingStandBlockEntity.class));
	}

	@Test
	void enchantingAnvilAndGrindstone() throws ClassNotFoundException {
		assertHandlers(Player.class, "enchanted");
		assertHandlers(AnvilMenu.class, "bookCost", "bookApplied");
		assertHandlers(Class.forName("net.minecraft.world.inventory.GrindstoneMenu$4"), "begin", "experience", "end");
	}

	@Test
	void potionsAndEffects() throws ClassNotFoundException {
		assertHandlers(LivingEntity.class, "scaleEffect");
		assertHandlers(Class.forName("net.minecraft.world.effect.HealOrHarmMobEffect"), "heal");
		assertHandlers(ThrownSplashPotion.class, "boxX", "boxZ", "reachSquared", "fade", "volatile");
		assertTrue(LivingUseAccessor.class.isAssignableFrom(LivingEntity.class));
	}

	@Test
	void farmAndFishing() {
		assertHandlers(FarmlandBlock.class, "softSoil");
		assertHandlers(Animal.class, "bred");
		assertTrue(FishingHookAccessor.class.isAssignableFrom(FishingHook.class));
	}

	private static void assertHandlers(Class<?> target, String... handlers) {
		List<String> methods = Arrays.stream(target.getDeclaredMethods()).map(Method::getName).toList();
		for (String handler : handlers) {
			assertTrue(methods.stream().anyMatch(name -> name.contains("civilcraft$" + handler)),
				"No civilcraft$" + handler + " handler in " + target.getSimpleName() + "; mixin not applied");
		}
	}
}
