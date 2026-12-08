package com.civilcraft.assistant;

import java.util.HashSet;
import java.util.Set;

/** What the assistant has already explained to one player, saved with their profile. */
public final class AssistantData {
	public boolean tips = true;
	public Set<String> seen = new HashSet<>();
}
