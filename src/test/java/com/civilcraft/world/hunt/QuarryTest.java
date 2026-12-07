package com.civilcraft.world.hunt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.mobs.boss.Move;
import com.civilcraft.slayer.Gear;
import com.civilcraft.slayer.MoveSpec;
import java.util.List;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The five Quarry beasts against the catalog's table. */
class QuarryTest {
	private record Row(String name, int windup, double percent) {
	}

	@BeforeAll
	static void bootstrap() {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
	}

	private static void check(Quarry.Def def, int ring, double hp, int points, List<Row> rows) {
		assertEquals(ring, def.ring(), def.name());
		assertEquals(hp, def.hp(), def.name());
		assertEquals(hp, def.type().profile().maxHp(), def.name());
		assertEquals(points, def.points(), def.name());
		assertEquals(rows.size(), def.moves().size(), def.name());
		for (int i = 0; i < rows.size(); i++) {
			MoveSpec spec = def.moves().get(i);
			assertEquals(rows.get(i).name(), spec.name());
			assertEquals(rows.get(i).windup(), spec.windupTicks(), spec.name());
			assertEquals(rows.get(i).percent(), spec.percent(), 1e-9, spec.name());
		}
		Quarry.Fight fight = new Quarry.Fight(def, Math.max(1, ring), null, Vec3.ZERO);
		List<Move> moves = fight.moves();
		assertEquals(rows.size(), moves.size(), def.name());
		for (int i = 0; i < rows.size(); i++) {
			assertEquals(rows.get(i).name(), moves.get(i).name());
			assertEquals(rows.get(i).windup(), moves.get(i).windupTicks(), moves.get(i).name());
			assertTrue(moves.get(i).windupTicks() >= Move.MIN_WINDUP_TICKS);
		}
	}

	@Test
	void thunderhoof() {
		check(Quarry.THUNDERHOOF, 1, 25_000, 200, List.of(new Row("Stampede", 24, 40), new Row("Hoof Quake", 20, 35)));
		assertEquals(EntityTypes.RAVAGER, Quarry.THUNDERHOOF.type().entityType());
		assertEquals(1.8, Quarry.THUNDERHOOF.type().scale());
	}

	@Test
	void bramblemaw() {
		check(Quarry.BRAMBLEMAW, 2, 80_000, 400, List.of(new Row("Maul", 16, 40), new Row("Thorn Roar", 24, 35)));
		assertEquals(EntityTypes.POLAR_BEAR, Quarry.BRAMBLEMAW.type().entityType());
		assertEquals(2.0, Quarry.BRAMBLEMAW.type().scale());
	}

	@Test
	void gloomstag() {
		check(Quarry.GLOOMSTAG, 3, 220_000, 700, List.of(new Row("Antler Rush", 20, 45), new Row("Shadow Bound", 24, 40)));
		assertEquals(EntityTypes.GOAT, Quarry.GLOOMSTAG.type().entityType());
		assertEquals(2.5, Quarry.GLOOMSTAG.type().scale());
	}

	@Test
	void ashbackBoar() {
		check(Quarry.ASHBACK_BOAR, 4, 600_000, 1_000, List.of(new Row("Ember Gore", 20, 50), new Row("Cinder Wallow", 30, 40)));
		assertEquals(2.2, Quarry.ASHBACK_BOAR.type().scale());
	}

	@Test
	void skyreaver() {
		// Reaver Dive: the circle follows for 24 ticks and locks for 16 more.
		check(Quarry.SKYREAVER, 0, 300_000, 800, List.of(new Row("Reaver Dive", 24 + 16, 50), new Row("Wing Gust", 20, 15)));
		assertEquals(EntityTypes.PHANTOM, Quarry.SKYREAVER.type().entityType());
		assertEquals(3.0, Quarry.SKYREAVER.type().scale());
	}

	@Test
	void ringsAndGearLineUp() {
		assertEquals(Gear.G1, Quarry.gearOf(1));
		assertEquals(Gear.G2, Quarry.gearOf(2));
		assertEquals(Gear.G3, Quarry.gearOf(3));
		assertEquals(Gear.G3_PLUS, Quarry.gearOf(4));
		assertEquals(Gear.G2, Quarry.SKYREAVER.gear(2));
		assertEquals(Gear.G1, Quarry.THUNDERHOOF.gear(4));
		assertEquals(5, Quarry.ALL.size());
		assertEquals(4, Quarry.ALL.stream().filter(def -> def.ring() > 0).map(Quarry.Def::ring).distinct().count());
	}
}
