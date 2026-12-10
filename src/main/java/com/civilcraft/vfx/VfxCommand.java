package com.civilcraft.vfx;

import com.civilcraft.core.Perms;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** {@code /cca vfx <effect>} plays an effect at the block you look at; {@code all} lays them out in a row. */
final class VfxCommand {
	@FunctionalInterface
	private interface Demo {
		void play(ServerLevel level, Vec3 at, ServerPlayer player);
	}

	private static final Map<String, Demo> DEMOS = new LinkedHashMap<>();
	/** The sprite and mesh effects of {@link Fx}, run with {@code /cca vfx fx <name>}. */
	private static final Map<String, Demo> FX = new LinkedHashMap<>();

	static {
		DEMOS.put("numbers", (l, p, who) -> {
			// One of each style in a staggered row, then a rapid combo on a single spot to show the fan.
			for (DamageNumbers.Style s : DamageNumbers.Style.values()) {
				DamageNumbers.show(l, p.add((s.ordinal() - 5) * 2.0, 1.5 + (s.ordinal() % 2) * 0.8, 0), 12_345 + s.ordinal() * 1_111, s);
			}
			Scene combo = Scene.at(l, p.add(0, 0.3, -3.5));
			for (int i = 1; i <= 5; i++) {
				double dmg = 800 * i;
				DamageNumbers.Style style = i == 4 ? DamageNumbers.Style.CRIT : DamageNumbers.Style.NORMAL;
				combo.at(i * 3, () -> DamageNumbers.show(l, p.add(0, 0.3, -3.5), dmg, style));
			}
			combo.lifetime(20).start();
		});
		DEMOS.put("swing", (l, p, who) -> {
			// From the caster's own eyes, as the wielder and bystanders see it.
			ItemStack blade = new ItemStack(Items.DIAMOND_SWORD);
			Vec3 eye = who.getEyePosition().add(0, -0.3, 0);
			Slash.arc(l, eye, who.getYRot(), 0, 3.2, 140, blade, Slash.Options.DEFAULT);
			Scene.at(l, eye).at(14, () -> Slash.overhead(l, eye, who.getYRot(), 0, 3.2, 170, blade, Slash.Options.DEFAULT)).lifetime(15).start();
		});
		DEMOS.put("shockwave", (l, p, who) -> Shockwave.ring(l, p, 9, Shockwave.Options.DEFAULT));
		DEMOS.put("telegraph", (l, p, who) -> {
			Telegraph.circle(l, p.add(-8, 0, 0), 4, 60, 0xFF3322);
			Telegraph.ring(l, p.add(0, 0, 0), 2, 5, 60, 0xFFAA22);
			Telegraph.line(l, p.add(6, 0, -4), p.add(6, 0, 6), 2.5, 60, 0xFF3322);
			Telegraph.cone(l, p.add(14, 0, 0), new Vec3(1, 0, 0), 70, 9, 60, 0xFF22AA);
		});
		DEMOS.put("inside", (l, p, who) -> {
			Telegraph.circle(l, who.position(), 4, 60, 0xFF3322);
			Telegraph.ring(l, who.position(), 5, 7, 60, 0xFFAA22);
		});
		DEMOS.put("beam", (l, p, who) -> {
			Beam.fire(l, p.add(-4, 1.5, 0), p.add(6, 3.5, 3), Beam.Options.DEFAULT);
			Beam.sky(l, p.add(0, 0, 6), 200, 0x55AAFF);
		});
		DEMOS.put("tether", (l, p, who) -> {
			Entity other = l.getEntities((Entity) null, who.getBoundingBox().inflate(24), e -> e != who && e instanceof LivingEntity).stream().findFirst().orElse(null);
			if (other == null) {
				who.sendSystemMessage(Component.literal("Needs another living entity within 24 blocks"));
				return;
			}
			Tether tether = Tether.link(who, other, Tether.Options.CHAIN);
			Scene.at(l, p).at(300, tether::stop).lifetime(301).start();
		});
		DEMOS.put("slash", (l, p, who) -> {
			ItemStack blade = new ItemStack(Items.DIAMOND_SWORD);
			Slash.arc(l, p.add(-2, 1.2, 0), 0, 0, 3.2, 140, blade, Slash.Options.DEFAULT);
			Slash.overhead(l, p.add(3, 1.2, 0), 0, 0, 3.2, 170, blade, Slash.Options.DEFAULT);
		});
		DEMOS.put("orbit", (l, p, who) -> Orbit.items(who, List.of(new ItemStack(Items.DIAMOND), new ItemStack(Items.EMERALD), new ItemStack(Items.AMETHYST_SHARD), new ItemStack(Items.GOLD_INGOT)), 1.3, 60, 200));
		DEMOS.put("erupt", (l, p, who) -> Erupt.spikes(l, p, 7, 42, Blocks.POINTED_DRIPSTONE.defaultBlockState(), Erupt.Options.DEFAULT));
		DEMOS.put("arena", (l, p, who) -> {
			Arena arena = Arena.raise(l, p, 10, Arena.Options.DEFAULT);
			arena.scene().at(160, arena::close);
		});
		DEMOS.put("meteor", (l, p, who) -> Meteor.fall(l, p, Meteor.Options.DEFAULT, () -> who.sendSystemMessage(Component.literal("Impact"))));
		DEMOS.put("burst", (l, p, who) -> {
			Burst.sphere(l, p.add(-3, 2, 0), 3, Blocks.AMETHYST_BLOCK.defaultBlockState(), Burst.Options.DEFAULT);
			Burst.sphere(l, p.add(3, 2, 0), 3, new ItemStack(Items.NETHER_STAR), Burst.Options.DEFAULT);
		});
		DEMOS.put("item", (l, p, who) -> {
			FloatingItem item = FloatingItem.levitate(l, p.add(0, 1, 0), new ItemStack(Items.NETHERITE_SWORD), FloatingItem.Options.DEFAULT);
			item.scene().at(60, () -> {
				item.flash(0xFFD24A);
				item.burst();
			}).at(120, item::stop);
		});
		DEMOS.put("board", (l, p, who) -> {
			Billboard board = Billboard.create(l, p.add(0, 1.5, 0), who.getYRot() + 180,
				List.of(Component.literal("Reforge Anvil"), Component.literal("Place a weapon to begin")));
			board.scene().at(200, board::stop);
		});
		DEMOS.put("companion", (l, p, who) -> Companion.follow(who, new ItemStack(Items.ALLAY_SPAWN_EGG)));
		DEMOS.put("sfx", (l, p, who) -> {
			Sfx.risingChime(l, p, 5, 3, 0.8f);
			Sfx.circle(l, p.add(0, 0.2, 0), 3, net.minecraft.core.particles.ParticleTypes.END_ROD, 24);
			Sfx.helix(l, p, 1, 4, 3, net.minecraft.core.particles.ParticleTypes.END_ROD, 48);
			Sfx.sphere(l, p.add(0, 2, 5), 1.5, net.minecraft.core.particles.ParticleTypes.END_ROD, 40);
		});
	}

	static {
		int red = 0xFF4A3A;
		int blue = 0x55B8FF;
		int gold = 0xFFC23A;
		int violet = 0xB06CFF;
		FX.put("ring", (l, p, who) -> {
			Fx.ring(l, p.add(-6, 0, 0), 3, blue, 24, "ring_clean");
			Fx.ring(l, p.add(-2, 0, 0), 3, gold, 24, "ring_cracked");
			Fx.ring(l, p.add(2, 0, 0), 3, red, 24, "ring_dotted");
			Fx.ring(l, p.add(6, 0, 0), 3, violet, 24, "ring_double");
		});
		FX.put("slash", (l, p, who) -> {
			Vec3 eye = who.getEyePosition();
			Fx.slash(l, eye, who.getYRot(), 20, 4, blue, 14);
			Fx.slash(l, eye.add(0, 0, 0), who.getYRot(), -60, 3, red, 14, "slash_jagged");
			Fx.slash(l, p.add(0, 1.5, 0), 0, 0, 3, gold, 14, "slash_thin");
			Fx.slash(l, p.add(4, 1.5, 0), 0, 0, 3, violet, 14, "slash_cross");
		});
		FX.put("pillar", (l, p, who) -> Fx.pillar(l, p, 12, 1.4, blue, 60));
		FX.put("orb", (l, p, who) -> Fx.orb(l, p.add(0, 2, 0), 0.6, violet, 80));
		FX.put("bolt", (l, p, who) -> {
			Fx.bolt(l, p.add(-4, 6, 0), p.add(2, 0.2, 3), blue, 10);
			Scene.at(l, p).at(14, () -> Fx.bolt(l, p.add(4, 7, -2), p.add(-3, 0.2, 2), gold, 10)).lifetime(15).start();
		});
		FX.put("circle", (l, p, who) -> Fx.circle(l, p, 5, gold, 120));
		FX.put("crack", (l, p, who) -> Fx.crack(l, p, 4, 0xFFFFFF, 60));
		FX.put("burst", (l, p, who) -> {
			Fx.burst(l, p.add(-3, 2, 0), 3, gold, 20, 14);
			Fx.burst(l, p.add(3, 2, 0), 3, blue, 14, 18, "shard");
			Fx.burst(l, p.add(0, 2, 3), 3, red, 14, 18, "ember");
		});
		FX.put("trail", (l, p, who) -> Fx.trail(who, blue, 100));
		FX.put("afterimage", (l, p, who) -> {
			for (int i = 0; i < 4; i++) {
				Scene.at(l, p).at(1 + i * 8, () -> Fx.afterimage(who, violet, 16)).lifetime(2 + i * 8).start();
			}
		});
		FX.put("dome", (l, p, who) -> Fx.dome(l, p, 4, blue, 120));
		FX.put("beam", (l, p, who) -> Fx.beam(l, p.add(-4, 1.5, 0), p.add(6, 3.5, 3), red, 80));
		FX.put("comet", (l, p, who) -> Fx.comet(l, p, 24, gold, 22));
		FX.put("shards", (l, p, who) -> Fx.shards(l, p, 2.5, violet, 14, 40));
		FX.put("impact", (l, p, who) -> {
			Fx.impact(l, p.add(-8, 0, 0), 0.5, blue);
			Fx.impact(l, p, 1.5, gold);
			Fx.impact(l, p.add(10, 0, 0), 3, red);
		});
		FX.put("aura", (l, p, who) -> Fx.aura(who, gold, 400, "feather"));
		FX.put("gallery", (l, p, who) -> Fx.gallery(l, p));
	}

	private VfxCommand() {
	}

	static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		LiteralArgumentBuilder<CommandSourceStack> vfx = Commands.literal("vfx").requires(Perms.admin());
		for (String name : DEMOS.keySet()) {
			vfx.then(Commands.literal(name).executes(c -> {
				ServerPlayer player = c.getSource().getPlayerOrException();
				DEMOS.get(name).play(player.level(), target(player), player);
				return 1;
			}));
		}
		vfx.then(Commands.literal("all").executes(c -> {
			ServerPlayer player = c.getSource().getPlayerOrException();
			Vec3 origin = target(player);
			int i = 0;
			for (Demo demo : DEMOS.values()) {
				// Laid out along the world X axis, 24 blocks apart, so each effect has its own space.
				demo.play(player.level(), origin.add(i++ * 24, 0, 0), player);
			}
			return DEMOS.size();
		}));
		vfx.then(Commands.literal("stats").executes(c -> {
			c.getSource().sendSuccess(() -> Component.literal(
				SceneVfx.liveScenes() + " scenes, " + SceneVfx.liveElements() + " of " + SceneVfx.ELEMENT_BUDGET + " elements"), false);
			return SceneVfx.liveScenes();
		}));
		LiteralArgumentBuilder<CommandSourceStack> fx = Commands.literal("fx");
		for (String name : FX.keySet()) {
			fx.then(Commands.literal(name).executes(c -> {
				ServerPlayer player = c.getSource().getPlayerOrException();
				FX.get(name).play(player.level(), target(player), player);
				return 1;
			}));
		}
		fx.then(Commands.literal("all").executes(c -> {
			ServerPlayer player = c.getSource().getPlayerOrException();
			Vec3 origin = target(player);
			int i = 0;
			for (Map.Entry<String, Demo> demo : FX.entrySet()) {
				if (!demo.getKey().equals("gallery")) {
					demo.getValue().play(player.level(), origin.add(i++ * 16, 0, 0), player);
				}
			}
			return FX.size() - 1;
		}));
		vfx.then(fx);
		dispatcher.register(Commands.literal("cca").then(vfx));
	}

	private static Vec3 target(ServerPlayer player) {
		HitResult hit = player.pick(48, 1f, false);
		if (hit instanceof BlockHitResult block && hit.getType() == HitResult.Type.BLOCK) {
			return Vec3.atBottomCenterOf(block.getBlockPos().above());
		}
		return player.position();
	}
}
