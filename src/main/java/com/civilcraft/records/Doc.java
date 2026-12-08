package com.civilcraft.records;

import java.util.List;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/** One page of paperwork from records.txt. The body keeps its blank lines and its {@code --} page breaks. */
public record Doc(String id, Kind kind, String title, String source, boolean hidden, List<String> body) {
	public enum Kind {
		SPECIMEN("Specimen files", Items.SPIDER_EYE),
		SURVEY("Survey logs", Items.FILLED_MAP),
		MEMO("Memos", Items.PAPER),
		INCIDENT("Incident reports", Items.DYE.red()),
		SYSTEM("System notices", Items.COMPARATOR);

		public final String label;
		public final Item icon;

		Kind(String label, Item icon) {
			this.label = label;
			this.icon = icon;
		}
	}
}
