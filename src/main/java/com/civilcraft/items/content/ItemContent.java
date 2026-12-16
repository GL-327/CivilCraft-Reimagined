package com.civilcraft.items.content;

import com.civilcraft.items.Recipes;
import com.civilcraft.items.enchant.EnchantBooks;
import com.civilcraft.items.pet.Pets;
import com.civilcraft.items.relic.Relics;
import com.civilcraft.world.copies.AllCopies;

/** Every content table, in the order they register. Add a line here for each new theme file. */
public final class ItemContent {
	private ItemContent() {
	}

	public static void registerAll() {
		Materials.register();
		DropMaterials.register();
		Curios.register();
		Weapons.register();
		MiningGear.register();
		FarmingGear.register();
		ForagingGear.register();
		FishingGear.register();
		StarterGear.register();
		SlayerGear.register();
		DivisionGear.register();
		BossGear.register();
		SignatureGear.register();
		Hpebm.register();
		VoidOreGear.register();
		DrillGear.register();
		DeathGear.register();
		ChaseGear.register();
		MakeshiftGear.register();
		HandmadeGear.register();
		ArmoryGear.register();
		OddFinds.register();
		TidewaterGear.register();
		SeasonGear.register();
		VoidstoneGear.register();
		ContainmentGear.register();
		FieldIssue.register();
		RiftGear.register();
		RiftSpoils.register();
		Marvels.register();
		ThirteenSalvage.register();
		CatalogueN.register();
		CatalogueTwo.register();
		DeepCopyGear.register();
		AllCopies.register();
		SettlementItems.register();
		EconomyItems.register();
		MicaHardware.register();
		EnchantBooks.register();
		Relics.register();
		Pets.register();
		UnderstudyItems.register();
		CharadriusGear.register();
		DeepGathering.register();
		TunnelWreckage.register();
		CarePackages.register();
		DirectorateGear.register();
		ReatomGear.register();
		StrangeGame.register();
		GroundworkGear.register();
		WildDropGear.register();
		NetherGear.register();
		ComplementGear.register();
		EndGear.register();
		SurveyGear.register();
		TideGear.register();
		SunGear.register();
		MaterialGear.register();
		EnchantBookRecipes.register();
		Recipes.shapeGear();
	}
}
