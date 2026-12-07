package com.civilcraft.settlement.siege;

import com.civilcraft.core.text.Txt;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.Mob;
import org.jspecify.annotations.Nullable;

/** A siege that is running right now. Sieges are not saved: a restart sends the attackers home and the siege comes back the next night. */
final class Siege {
	final String settlementId;
	final String owner;
	final SiegeRules.Table table;
	final double baseAngle;
	final ServerBossEvent bar;
	/** Members who were at the claim at any point, and so share the reward if they are still online at the end. */
	final Set<UUID> defenders = new HashSet<>();
	final Set<UUID> bosses = new HashSet<>();
	/** Bosses that already reached the Cornerstone, so each counts once. */
	final Set<UUID> counted = new HashSet<>();
	@Nullable UUID ram;
	/** The attackers seen alive on the previous second, to notice the ones that left with their chunk. */
	List<Mob> seen = List.of();
	int seconds;
	int wave;
	int waveSeconds;
	int toSpawn;
	int nextPoint;
	int breaches;
	int nextStomp;
	boolean finaleSpawned;

	Siege(String settlementId, SiegeRules.Table table, double baseAngle) {
		this.settlementId = settlementId;
		this.owner = "siege:" + settlementId + ":" + UUID.randomUUID();
		this.table = table;
		this.baseAngle = baseAngle;
		this.bar = new ServerBossEvent(UUID.randomUUID(), Txt.of("&6Siege"), BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.NOTCHED_10);
	}
}
