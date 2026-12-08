package com.civilcraft.world.rift;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.text.Sys;
import com.civilcraft.core.text.Txt;
import com.civilcraft.economy.Coins;
import com.civilcraft.economy.MarketMakerService;
import com.civilcraft.economy.Reason;
import com.civilcraft.gather.Gathering;
import com.civilcraft.items.enchant.Enchants;
import com.civilcraft.items.relic.Relics;
import com.civilcraft.mobs.Mobs;
import com.civilcraft.mobs.MobProfile;
import com.civilcraft.politics.Perk;
import com.civilcraft.politics.Perks;
import com.civilcraft.records.Records;
import com.civilcraft.skills.Skill;
import com.civilcraft.skills.Skills;
import com.civilcraft.skills.XpTable;
import com.civilcraft.slayer.Slayers;
import com.civilcraft.stats.PlayerStats;
import com.civilcraft.stats.Stat;
import com.civilcraft.mobs.Loot;
import com.civilcraft.vfx.Beam;
import com.civilcraft.vfx.Displays;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.SceneVfx;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Xf;
import com.civilcraft.world.boss.EventSites;
import com.civilcraft.world.hunt.Hunt;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * One open rift. It waits for a player to come near, fights its waves one after another, then lets its guardian
 * out. It ends by being cleared (rewards), failing the time limit or being ignored (it festers); either way
 * everything it spawned goes with it.
 */
public final class Rift {
	private enum Phase {
		OPEN, WAVES, GUARDIAN, DONE
	}

	private static final int WAVE_GAP_TICKS = 100;
	private static final int ABANDON_SECONDS = 120;
	private static final int STALL_SECONDS = 45;
	private static final double BAR_RANGE = 90;
	private static final double MIN_SHARE = 0.01;
	private static final int PURPLE = 0xB04CFF;

	public final int id;
	public final RiftType type;
	public final RiftTier tier;
	public final ServerLevel level;
	public final Vec3 centre;
	final String owner;
	private final ServerBossEvent bar;
	private final Map<UUID, Double> damage = new HashMap<>();
	private final long openedAt = Tasks.tick();
	private Phase phase = Phase.OPEN;
	private Scene portal;
	private Beam beam;
	private RiftGuardian guardian;
	private int wave;
	private int alive;
	private long startedAt;
	private long waveSpawnAt = -1;
	private long lastProgress;
	private int emptySeconds;
	private int players = 1;
	private boolean cleared;

	Rift(int id, RiftType type, RiftTier tier, ServerLevel level, Vec3 centre) {
		this.id = id;
		this.type = type;
		this.tier = tier;
		this.level = level;
		this.centre = centre;
		this.owner = "rift:" + id;
		this.bar = new ServerBossEvent(UUID.randomUUID(), Txt.of("&5" + type.title + " Tunnel"), BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.NOTCHED_6);
	}

	void open(int openMinutes) {
		buildPortal();
		beam = Beam.sky(level, centre, openMinutes * 1200, PURPLE);
		Sfx.play(level, centre, SoundEvents.END_PORTAL_SPAWN, 3f, 0.6f);
	}

	public boolean done() {
		return phase == Phase.DONE;
	}

	/** Whole seconds a rift has been open. */
	public long age() {
		return (Tasks.tick() - openedAt) / 20;
	}

	public boolean cleared() {
		return phase == Phase.DONE && cleared;
	}

	/** Seen by Rifts when a mob of this rift takes damage from a player. */
	void hurt(UUID player, double amount) {
		damage.merge(player, amount, Double::sum);
	}

	void mobDied(LivingEntity mob) {
		MobProfile profile = Mobs.profile(mob);
		if (RiftMobs.isGuardian(profile) || RiftMobs.TOTEM.equals(profile.typeId())) {
			return;
		}
		alive = Math.max(0, alive - 1);
		lastProgress = Tasks.tick();
	}

	void guardianDown(boolean defeated) {
		if (phase != Phase.GUARDIAN) {
			return;
		}
		if (defeated) {
			Hunt.riftGuardianKilled(tier.number(), shares());
			finish(true, false);
		} else {
			finish(false, false);
		}
	}

	/** One call a second from {@link Rifts}. */
	void tick(int openMinutes, double activationRadius) {
		if (phase == Phase.DONE) {
			return;
		}
		List<ServerPlayer> near = near(activationRadius);
		refreshBar();
		switch (phase) {
			case OPEN -> {
				if (!near.isEmpty()) {
					phase = Phase.WAVES;
					startedAt = Tasks.tick();
					lastProgress = startedAt;
					waveSpawnAt = startedAt + 60;
					say("&5The tunnel opens: " + type.title + ", depth " + Txt.roman(tier.number()) + ". Hold the line.");
				} else if (age() >= openMinutes * 60L) {
					finish(false, true);
				}
			}
			case WAVES -> wavesTick(near);
			case GUARDIAN -> {
				if (near.isEmpty() && ++emptySeconds > ABANDON_SECONDS) {
					fail("&7The guardian lost interest.");
				} else if (!near.isEmpty()) {
					emptySeconds = 0;
				}
			}
			default -> {
			}
		}
		if (phase != Phase.DONE && phase != Phase.OPEN && (Tasks.tick() - startedAt) / 20 > tier.minutes() * 60L) {
			fail("&7The tunnel collapsed before it was sealed.");
		}
	}

	private void wavesTick(List<ServerPlayer> near) {
		if (near.isEmpty()) {
			if (++emptySeconds > ABANDON_SECONDS) {
				fail("&7Nobody held the tunnel. It collapsed.");
			}
		} else {
			emptySeconds = 0;
			players = near.size();
		}
		long now = Tasks.tick();
		if (alive > 0 && now - lastProgress > STALL_SECONDS * 20L && Mobs.ownedBy(owner).isEmpty() && !near.isEmpty()) {
			alive = 0;
		}
		if (alive > 0 || near.isEmpty()) {
			return;
		}
		if (waveSpawnAt < 0) {
			waveSpawnAt = now + WAVE_GAP_TICKS;
		}
		if (now < waveSpawnAt) {
			return;
		}
		waveSpawnAt = -1;
		if (wave < tier.waves()) {
			spawnWave(near);
		} else {
			spawnGuardian();
		}
	}

	private void spawnWave(List<ServerPlayer> near) {
		wave++;
		int total = tier.mobsFor(players);
		int[] counts = type.counts(total);
		RandomSource random = level.getRandom();
		for (int i = 0; i < counts.length; i++) {
			for (int n = 0; n < counts[i]; n++) {
				double angle = random.nextDouble() * Math.PI * 2;
				double reach = 8 + random.nextDouble() * 6;
				Vec3 spot = EventSites.ground(level, (int) (centre.x + Math.cos(angle) * reach), (int) (centre.z + Math.sin(angle) * reach));
				if (spot == null) {
					continue;
				}
				Mob mob = RiftMobs.spawnWave(type.mix().get(i).mobId(), level, spot, owner, tier);
				mob.addTag(Rifts.TAG + id);
				mob.setTarget(near.get(random.nextInt(near.size())));
				alive++;
			}
		}
		lastProgress = Tasks.tick();
		Sfx.play(level, centre, SoundEvents.WITHER_SPAWN, 2f, 1.3f);
		say("&5Wave " + wave + "/" + tier.waves() + " &7- " + total + " mobs");
		if (alive == 0) {
			wave--;
		}
	}

	private void spawnGuardian() {
		phase = Phase.GUARDIAN;
		guardian = new RiftGuardian(type, tier, level, centre);
		guardian.start();
		guardian.boss().addTag(Rifts.TAG + id);
		say("&5" + type.guardian + " rises from the tunnel.");
	}

	private void fail(String message) {
		say(message);
		finish(false, true);
	}

	/** Ends the rift; {@code ignored} rifts fester unless the Rift Watch perk is on. */
	void finish(boolean won, boolean ignored) {
		if (phase == Phase.DONE) {
			return;
		}
		Phase before = phase;
		phase = Phase.DONE;
		cleared = won;
		if (guardian != null && before == Phase.GUARDIAN && !won) {
			guardian.stop("&7The tunnel closes.");
		}
		Mobs.endOwner(owner);
		bar.removeAllPlayers();
		if (portal != null) {
			portal.stop();
		}
		if (beam != null) {
			beam.stop();
		}
		Sfx.play(level, centre, SoundEvents.END_PORTAL_FRAME_FILL, 3f, 0.5f);
		Sfx.burst(level, centre.add(0, 3, 0), ParticleTypes.REVERSE_PORTAL, 120, 0.4);
		if (won) {
			pay();
			MarketMakerService.pulse("rift_balance", 0.05);
		} else if (ignored && !Perks.isActive(Perk.RIFT_WATCH)) {
			Rifts.fester(this);
			MarketMakerService.pulse("rift_balance", -0.05);
			Sys.broadcast("Tunnel left open. Fidelity falling nearby.");
		}
	}

	private Map<UUID, Double> shares() {
		double total = damage.values().stream().mapToDouble(Double::doubleValue).sum();
		Map<UUID, Double> shares = new HashMap<>();
		if (total > 0) {
			damage.forEach((id, amount) -> shares.put(id, amount / total));
		}
		return shares;
	}

	private void pay() {
		for (ServerPlayer player : near(BAR_RANGE)) {
			Sys.say(player, "Tunnel sealed.");
		}
		shares().forEach((id, share) -> {
			ServerPlayer player = level.getServer().getPlayerList().getPlayer(id);
			if (share >= MIN_SHARE && player != null) {
				reward(player);
			}
		});
	}

	private void reward(ServerPlayer player) {
		Records.riftClosed(player, tier.number());
		double mf = 1 + PlayerStats.get(player, Stat.MAGIC_FIND) / 100;
		double scale = Rifts.rewardScale(player);
		RandomSource random = level.getRandom();
		give(player, "rift_shard", (int) Math.round(tier.shards() * scale));
		if (random.nextDouble() < Math.min(1, tier.materialChance() * mf)) {
			give(player, type.material, tier.materials());
		}
		if (random.nextDouble() < tier.wispChance() * mf) {
			give(player, "pet_lantern_wisp", 1);
		}
		for (String book : books(type, tier.number(), random, mf, Rift::randomShopBook)) {
			give(player, book, 1);
		}
		long coins = Math.round(tier.coins() * scale);
		Coins.give(player.getUUID(), coins, Reason.MOB_KILL, "Tunnel " + type.title);
		Skills.addXp(player, Skill.COMBAT, XpTable.riftGuardian(tier.number()));
		MarketMakerService.pulse("rift_shards", tier.shards() * scale / 1000);
		Txt.send(player, "&5Tunnel reward: &d" + Math.round(tier.shards() * scale) + " shards&7, &6" + Txt.num(coins) + " coins");
	}

	private static void give(ServerPlayer player, String item, int count) {
		ItemStack stack = Loot.resolve(item, count);
		if (stack != null) {
			Gathering.give(player, stack);
		}
	}

	/**
	 * The enchant books a close rolls, by type and tier: Rimefrost frostbite and Thornwild brambleguard at IV 5% and V
	 * 1.5%, Sandglass splinter IV 5%, others a random shop book (III) at 8%; both tiers IV and V roll these (tier V also
	 * keeps the IV book). Tiers below IV roll none.
	 */
	static List<String> books(RiftType type, int tier, RandomSource random, double mf, Supplier<String> shopBook) {
		List<String> out = new ArrayList<>();
		if (tier < 4) {
			return out;
		}
		String named = switch (type) {
			case RIMEFROST -> "frostbite";
			case THORNWILD -> "brambleguard";
			case SANDGLASS -> "splinter";
			default -> null;
		};
		if (named == null) {
			if (random.nextDouble() < 0.08 * mf) {
				out.add(shopBook.get());
			}
			return out;
		}
		if (random.nextDouble() < 0.05 * mf) {
			out.add(Slayers.book(named, 4));
		}
		if (tier >= 5 && type != RiftType.SANDGLASS && random.nextDouble() < 0.015 * mf) {
			out.add(Slayers.book(named, 5));
		}
		return out;
	}

	private static String randomShopBook() {
		List<String> ids = Enchants.all().stream().filter(e -> e.shopMax() >= 3).map(e -> e.id()).toList();
		return Slayers.book(ids.get(ThreadLocalRandom.current().nextInt(ids.size())), 3);
	}

	private void say(String message) {
		for (ServerPlayer player : near(BAR_RANGE)) {
			Txt.send(player, message);
		}
	}

	private List<ServerPlayer> near(double radius) {
		List<ServerPlayer> out = new ArrayList<>();
		for (ServerPlayer player : level.getServer().getPlayerList().getPlayers()) {
			if (player.level() == level && !player.isSpectator() && player.position().distanceToSqr(centre) <= radius * radius) {
				out.add(player);
			}
		}
		return out;
	}

	private void refreshBar() {
		String title = switch (phase) {
			case OPEN -> "&5" + type.title + " Tunnel, depth " + Txt.roman(tier.number()) + " &7- step closer";
			case WAVES -> "&5" + type.title + " Tunnel, depth " + Txt.roman(tier.number()) + " &7- wave " + wave + "/" + tier.waves();
			default -> "&5" + type.guardian;
		};
		bar.setName(Txt.of(title));
		long limit = tier.minutes() * 60L;
		bar.setProgress((float) switch (phase) {
			case OPEN -> 1;
			case WAVES -> Math.clamp((double) wave / tier.waves(), 0, 1);
			default -> 1 - Math.clamp((Tasks.tick() - startedAt) / 20.0 / limit, 0, 1);
		});
		List<ServerPlayer> shown = new ArrayList<>(bar.getPlayers());
		for (ServerPlayer player : level.getServer().getPlayerList().getPlayers()) {
			boolean close = player.level() == level && player.position().distanceToSqr(centre) <= BAR_RANGE * BAR_RANGE;
			if (close && !shown.contains(player)) {
				bar.addPlayer(player);
			} else if (!close && shown.contains(player)) {
				bar.removePlayer(player);
			}
		}
	}

	/** A tall torn portal of tinted panes, a ground glyph and drifting shards, all packet-only displays. */
	private void buildPortal() {
		portal = Scene.at(level, centre).budget(SceneVfx.Kind.ESSENTIAL, 14);
		var pane = Displays.fullBright(Displays.block(Displays.glass(type.colour), Xf.at(0, 0, 0).scale(4.2f, 7f, 0.3f).centered().move(0, 3.6, 0)));
		portal.add(pane);
		for (int i = 0; i < 4; i++) {
			float lean = (i - 1.5f) * 9;
			portal.add(Displays.fullBright(Displays.block(Blocks.CRYING_OBSIDIAN.defaultBlockState(),
				Xf.at(0, 0, 0).scale(0.4f, 8f - i, 0.4f).rotZ(lean).centered().move((i - 1.5) * 1.6, 3.8, 0))));
		}
		portal.add(Displays.fullBright(Displays.block(Displays.concrete(type.colour), Xf.at(0, 0, 0).scale(10f, 0.05f, 10f).centered().move(0, 0.03, 0))));
		portal.add(Displays.fullBright(Displays.block(Blocks.OBSIDIAN.defaultBlockState(), Xf.at(0, 0, 0).scale(10.6f, 0.04f, 10.6f).centered().move(0, 0.01, 0))));
		portal.every(20, () -> {
			Sfx.circle(level, centre.add(0, 0.2, 0), 5, ParticleTypes.PORTAL, 24);
			Sfx.burst(level, centre.add(0, 4, 0), ParticleTypes.REVERSE_PORTAL, 8, 0.3);
		});
		portal.start();
	}

	public Map<UUID, Double> damageShares() {
		return shares();
	}

	public Component label() {
		return Txt.of("&5" + type.title + " Tunnel, depth " + Txt.roman(tier.number()));
	}
}
