package com.civilcraft;

import com.civilcraft.assistant.Assistant;
import com.civilcraft.bestiary.Bestiary;
import com.civilcraft.collections.Collecting;
import com.civilcraft.core.Core;
import com.civilcraft.core.admin.Admin;
import com.civilcraft.drius.Drius;
import com.civilcraft.fishing.Angler;
import com.civilcraft.gather.Gathering;
import com.civilcraft.economy.Economy;
import com.civilcraft.economy.bank.Bank;
import com.civilcraft.items.CustomItems;
import com.civilcraft.items.pet.PetFinds;
import com.civilcraft.level.PlayerLevels;
import com.civilcraft.mobs.Mobs;
import com.civilcraft.mobs.Nameplates;
import com.civilcraft.mobs.boss.BossFight;
import com.civilcraft.mobs.example.BarrowBrute;
import com.civilcraft.politics.Politics;
import com.civilcraft.records.Records;
import com.civilcraft.slayer.Slayers;
import com.civilcraft.skills.Skill;
import com.civilcraft.skills.Skills;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.settlement.Conflicts;
import com.civilcraft.settlement.Settlements;
import com.civilcraft.vfx.SceneVfx;
import com.civilcraft.world.capitol.Capitol;
import com.civilcraft.world.boss.WorldEvents;
import com.civilcraft.world.hunt.Hunt;
import com.civilcraft.world.miscopy.Miscopy;
import com.civilcraft.world.protect.Protection;
import com.civilcraft.mobs.RareRolls;
import com.civilcraft.world.nemesis.Nemeses;
import com.civilcraft.world.rift.Rifts;
import com.civilcraft.world.season.Season;
import com.civilcraft.world.season.Seasons;
import com.civilcraft.world.station.Stations;
import com.civilcraft.world.tunnel.Tunnel;
import com.civilcraft.world.tunnel.run.TunnelRuns;
import java.util.Arrays;
import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class CivilCraft implements ModInitializer {
	public static final String MOD_ID = "civilcraft";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		Core.init();
		Admin.init();
		SceneVfx.init();
		Economy.init();
		Damage.init();
		Mobs.init();
		Nameplates.init();
		BossFight.init();
		BarrowBrute.init();
		CustomItems.init();
		Protection.init();
		Stations.init();
		Capitol.init();
		Politics.init();
		Slayers.init();
		Settlements.init();
		Conflicts.init();
		Gathering.init();
		Skills.init();
		Collecting.init();
		Bestiary.init();
		PlayerLevels.init();
		Angler.init();
		WorldEvents.init();
		Hunt.init();
		Rifts.init();
		Seasons.init();
		Nemeses.init();
		RareRolls.init();
		Records.init();
		Miscopy.init();
		Drius.init();
		// While Drius is listening M.I.C.A keeps quiet, and he can be spoken to.
		Assistant.setDriusAvailable(Drius::active);
		Assistant.setSilencer(Drius::active);
		Tunnel.init();
		TunnelRuns.init();
		Assistant.init();
		PetFinds.setBeeSeason(() -> Seasons.current() == Season.BLOOMTIDE);
		Slayers.setCombatLevel(player -> Skills.level(player, Skill.COMBAT));
		Bank.setSkillLevel(player -> Arrays.stream(Skill.values()).mapToInt(skill -> Skills.level(player, skill)).max().orElse(0));
		LOGGER.info("CivilCraft Reimagined loaded");
	}
}
