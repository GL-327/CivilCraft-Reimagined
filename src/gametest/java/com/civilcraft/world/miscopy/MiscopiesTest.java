package com.civilcraft.world.miscopy;

import com.civilcraft.mobs.MobProfile;
import com.civilcraft.mobs.MobType;
import com.civilcraft.mobs.Mobs;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.Hit;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The eight miscopied creatures: each has a profile and a drops table and is never outlined, and the Stacked and the Greyback do their one thing. */
public class MiscopiesTest {
	private static final List<String> KINDS = List.of(Miscopies.LEVELLER, Miscopies.PLUMB, Miscopies.TIDEWALKER, Miscopies.TWO_SHADOW,
		Miscopies.KEPT_LIGHT, Miscopies.STACKED, Miscopies.BELLWETHER, Miscopies.GREYBACK);

	@GameTest
	public void everyKindHasAProfileAndDropsAndIsNotOutlined(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		Vec3 at = helper.absoluteVec(new Vec3(1.5, 2, 1.5));
		for (String id : KINDS) {
			MobType type = MobType.byId(id);
			helper.assertTrue(type != null, id + " is not defined");
			helper.assertTrue(!type.drops().drops().isEmpty(), id + " has no drops table");
			helper.assertTrue(type.motes() >= 0, id + " sheds no motes");
			Mob mob = Mobs.spawn(type, level, at);
			MobProfile profile = Mobs.storedProfile(mob);
			helper.assertTrue(profile != null && id.equals(profile.typeId()), id + " has no profile");
			helper.assertTrue(Miscopies.is(mob), id + " is not known as a miscopy");
			helper.assertTrue(!mob.isCurrentlyGlowing() && mob.getTeam() == null, id + " is outlined");
			mob.discard();
		}
		// The Two-Shadow's shadow is a second husk, silent, and it goes when its owner does.
		Mob owner = Mobs.spawn(MobType.byId(Miscopies.TWO_SHADOW), level, at);
		helper.runAfterDelay(8, () -> {
			AABB around = new AABB(at, at).inflate(6);
			List<Mob> shadows = level.getEntitiesOfClass(Mob.class, around, mob -> Miscopies.SHADOW.equals(typeId(mob)));
			helper.assertTrue(shadows.size() == 1, "The Two-Shadow has " + shadows.size() + " shadows");
			helper.assertTrue(shadows.getFirst().isSilent() && !shadows.getFirst().isCurrentlyGlowing(), "The shadow is loud or outlined");
			helper.assertTrue(!MobType.byId(Miscopies.SHADOW).drops().drops().isEmpty(), "The shadow has no drops table");
			shadows.getFirst().discard();
			owner.discard();
			helper.succeed();
		});
	}

	/** A Stacked comes apart into two, each with half of what was left, and the pieces do not come apart again. */
	@GameTest
	public void stackedSplitsOnce(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		Vec3 at = helper.absoluteVec(new Vec3(1.5, 2, 1.5));
		Mob mob = Mobs.spawn(MobType.byId(Miscopies.STACKED), level, at);
		mob.setHealth(mob.getMaxHealth() * 0.6f);
		float left = mob.getHealth();
		helper.assertTrue(Miscopies.split(mob), "A Stacked did not split");
		List<Mob> pieces = level.getEntitiesOfClass(Mob.class, new AABB(at, at).inflate(4), other -> Miscopies.STACKED.equals(typeId(other)));
		helper.assertTrue(pieces.size() == 2, "A split gave " + pieces.size() + " pieces");
		for (Mob piece : pieces) {
			helper.assertTrue(Math.abs(piece.getHealth() - left / 2) < 0.01, "A piece has " + piece.getHealth() + " of " + left);
			helper.assertTrue(!Miscopies.split(piece), "A piece split again");
			piece.discard();
		}
		helper.succeed();
	}

	/** A Greyback that would fall gets up once at half health, and the second time it stays down. */
	@GameTest
	public void greybackGetsUpOnce(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		Mob mob = Mobs.spawn(MobType.byId(Miscopies.GREYBACK), level, helper.absoluteVec(new Vec3(1.5, 2, 1.5)));
		Damage.deal(mob, null, Hit.trueDamage(1e9).ignoringIFrames());
		helper.assertTrue(mob.isAlive(), "A Greyback fell the first time");
		helper.assertTrue(Math.abs(mob.getHealth() - mob.getMaxHealth() / 2) < 0.01, "It got up at " + mob.getHealth() + " of " + mob.getMaxHealth());
		helper.assertTrue(!Miscopies.rise(mob), "It could get up twice");
		Damage.deal(mob, null, Hit.trueDamage(1e9).ignoringIFrames());
		helper.assertTrue(!mob.isAlive(), "A Greyback did not fall the second time");
		helper.succeed();
	}

	private static String typeId(Mob mob) {
		MobProfile profile = Mobs.storedProfile(mob);
		return profile == null ? null : profile.typeId();
	}
}
