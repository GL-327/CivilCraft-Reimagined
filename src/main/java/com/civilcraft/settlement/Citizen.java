package com.civilcraft.settlement;

import java.util.UUID;

/** A citizen: a bed they live at and a workstation they work at. Saved with the settlement. */
public final class Citizen {
	public UUID id;
	public String name;
	public Job job;
	/** Packed cells, see {@code scan.Cells}. */
	public long home;
	public long work;
}
