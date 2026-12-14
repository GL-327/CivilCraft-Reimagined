package com.civilcraft.items.ability.chase;

import com.civilcraft.core.Tasks;
import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.ability.signature.Ring;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.items.ability.slayer.PlayerState;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.DamageEvents;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Displays;
import com.civilcraft.vfx.Meteor;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Telegraph;
import com.civilcraft.vfx.Xf;
import eu.pb4.polymer.virtualentity.api.elements.ItemDisplayElement;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** The Sovereign Edge: a crown of eight blades that lend their strength, fly at what you hit and fall as meteors when it ends. */
public final class Coronation {
	public static final String ID = "sovereign_edge";

	private static final int BLADES = 8;
	private static final int CROWN_TICKS = 160;
	private static final double BLADE_SHARE = 0.3;
	private static final double METEOR_HITS = 4;
	private static final double METEOR_REACH = 8;
	private static final double METEOR_RADIUS = 2.5;
	private static final int METEOR_TICKS = 16;
	private static final double AURA_RADIUS = 10;
	private static final int GOLD = 0xFFD24A;

	private static final class Crown {
		int blades;
		long until;
		int generation;
	}

	private static final PlayerState<Crown> CROWNS = PlayerState.of(Crown::new);
	private static final Ring RING = new Ring(player -> Gear.weaponForm(player, ID) > 0 || CROWNS.peek(player.getUUID()) != null, BLADES, Items.GOLDEN_SWORD, 0.9, 2.5, 0.6f, 80);

	private Coronation() {
	}

	/** The meteor damage when {@code blades} blades are left: 4 weapon hits each. */
	public static double meteorHits(int blades) {
		return blades * METEOR_HITS;
	}

	public static void init() {
		DamageEvents.BEFORE_HIT.register(strike -> {
			ServerPlayer player = strike.player();
			if (player == null) {
				return;
			}
			Crown crown = CROWNS.peek(player.getUUID());
			if (crown != null && crown.blades > 0 && Tasks.tick() < crown.until) {
				strike.addPercent(15);
			}
			if (auraNear(player)) {
				strike.addPercent(5);
			}
		});
		DamageEvents.AFTER_HIT.register((victim, attacker, amount, crit, kind) -> {
			if (!(attacker instanceof ServerPlayer player) || victim == player || kind != Hit.Kind.MELEE) {
				return;
			}
			Crown crown = CROWNS.peek(player.getUUID());
			if (crown != null && crown.blades > 0 && Tasks.tick() < crown.until) {
				launch(player, crown, victim, amount * BLADE_SHARE);
			}
		});
	}

	/** One aura at a time: it does not matter how many Sovereign wielders stand near, allies get +5% once. */
	private static boolean auraNear(ServerPlayer player) {
		for (ServerPlayer other : Tasks.server().getPlayerList().getPlayers()) {
			if (other != player && other.level() == player.level() && Gear.friendly(other, player) && Gear.weaponForm(other, ID) > 0
				&& other.position().distanceToSqr(player.position()) <= AURA_RADIUS * AURA_RADIUS) {
				return true;
			}
		}
		return false;
	}

	public static boolean crown(AbilityUse use) {
		ServerPlayer player = use.player();
		Crown crown = CROWNS.get(player);
		if (crown.blades > 0) {
			fall(player, crown);
		}
		crown.blades = BLADES;
		crown.until = Tasks.tick() + CROWN_TICKS;
		int generation = ++crown.generation;
		RING.show(player, BLADES);
		Sfx.play(use.level(), player.position(), SoundEvents.BEACON_ACTIVATE, 1.2f, 1.5f);
		Sfx.burst(use.level(), player.position().add(0, 2.5, 0), ParticleTypes.END_ROD, 24, 0.3);
		Tasks.later(CROWN_TICKS, () -> {
			if (crown.generation == generation && crown.blades > 0) {
				fall(player, crown);
			}
		});
		return true;
	}

	private static void launch(ServerPlayer player, Crown crown, LivingEntity victim, double damage) {
		crown.blades--;
		RING.show(player, crown.blades);
		ServerLevel level = player.level();
		Vec3 from = player.position().add(0, 2.5, 0);
		Vec3 to = victim.position().add(0, victim.getBbHeight() / 2, 0);
		Scene scene = Scene.at(level, from);
		ItemDisplayElement blade = scene.add(Displays.fullBright(Displays.item(new ItemStack(Items.GOLDEN_SWORD), Xf.at(0, 0, 0).aim(to.x - from.x, to.y - from.y, to.z - from.z).rotX(-45).scale(0.8f))));
		scene.at(1, () -> scene.tween(blade, Xf.at(to.subtract(from)).aim(to.x - from.x, to.y - from.y, to.z - from.z).rotX(-45).scale(0.8f), 3));
		scene.lifetime(6).start();
		Tasks.later(4, () -> {
			if (victim.isAlive() && player.isAlive()) {
				Damage.deal(victim, player, Hit.trueDamage(damage).ignoringIFrames());
				Sfx.burst(level, to, ParticleTypes.CRIT, 8, 0.3);
			}
		});
	}

	/** The blades left over drop on the enemies around, one meteor each, after a short ground warning. */
	private static void fall(ServerPlayer player, Crown crown) {
		int remaining = crown.blades;
		crown.blades = 0;
		crown.until = 0;
		RING.show(player, 0);
		if (!player.isAlive() || remaining == 0) {
			return;
		}
		ServerLevel level = player.level();
		double hit = Damage.meleeBase(player) * METEOR_HITS;
		List<LivingEntity> enemies = Gear.nearby(level, player.position(), METEOR_REACH, Gear.enemies(player));
		for (int i = 0; i < remaining && !enemies.isEmpty(); i++) {
			Vec3 spot = enemies.get(i % enemies.size()).position();
			Telegraph.circle(level, spot, METEOR_RADIUS, METEOR_TICKS, GOLD);
			Meteor.fall(level, spot, new Meteor.Options(METEOR_TICKS, 30, 8, 2.2f, Blocks.GOLD_BLOCK.defaultBlockState(), GOLD), () -> {
				Sfx.impactStack(level, spot, 1.4f);
				if (player.isAlive()) {
					Damage.area(level, spot, METEOR_RADIUS, player, Hit.melee(hit).ignoringIFrames().knockback(0.6), Gear.enemies(player));
				}
			});
		}
	}
}
