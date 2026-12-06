package com.civilcraft.settlement;

import com.civilcraft.settlement.scan.ChunkResult;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** A settlement's saved scan: what each chunk last reported and which chunks are waiting, so a restart resumes where it stopped. */
public final class Scan {
	public Map<Long, ChunkResult> chunks = new HashMap<>();
	/** Chunks that must be scanned, in order. */
	public List<Long> pending = new ArrayList<>();
	public boolean full;
	public long fullStartedAt;
	public long fullFinishedAt;
}
