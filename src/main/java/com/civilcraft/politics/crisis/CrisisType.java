package com.civilcraft.politics.crisis;

import java.util.List;
import java.util.Locale;
import org.jspecify.annotations.Nullable;

/** The six crises: how long they run and what the Chair can pay for. The last response of every crisis is "Do nothing". */
public enum CrisisType {
	BLIGHT("Blight", 72, "&2", "Crops in the outer lands grow slowly and some wither on harvest.",
		new Response("Quarantine Fields", 300_000, "Ends after 24 hours, crops sell 15% higher for 2 days"),
		new Response("Import Seed Stock", 150_000, "Halves the effects for the 3 days"),
		new Response("Do nothing", 0, "Full effect, Greenfield Granary falls 20%")),
	RIFT_SURGE("Tunnel Surge", 48, "&5", "A tunnel opens every 20 minutes, one depth deeper.",
		new Response("Mobilize Militia", 400_000, "Tunnel sealing rewards +50% during the surge"),
		new Response("Seal the Heartland", 200_000, "No tunnels in the calm lands or Ring I"),
		new Response("Do nothing", 0, "Full effect, Riftward Security falls 25%")),
	MARKET_PANIC("Market Panic", 72, "&c", "Market makers double their spreads and Bram, Pell and Tamsin stop bidding.",
		new Response("Treasury Backstop", 500_000, "The Treasury buys stocks for that amount and holds them; spreads return to normal"),
		new Response("Trading Halt", 100_000, "The Exchange closes for 24 hours, then everything is normal"),
		new Response("Do nothing", 0, "Full effect")),
	NIGHT_OF_THE_RESTLESS("Night of the Restless", 72, "&8", "Zombies swarm three times as thick near settlements, two tiers stronger; every Hamlet or bigger is besieged the first night.",
		new Response("Watch Patrols", 250_000, "Only one tier stronger, siege rewards +50%"),
		new Response("Holy Lamps", 350_000, "Undead burn at night inside the Capitol and every claim"),
		new Response("Do nothing", 0, "Full effect")),
	HEATWAVE("Heatwave", 48, "&6", "Fishing speed -30, crops grow 25% slower and the desert and badlands sun sets players alight.",
		new Response("Aqueduct Works", 300_000, "Removes the crop penalty"),
		new Response("Rain Rite", 150_000, "Rain for 24 hours, all effects halved"),
		new Response("Do nothing", 0, "Full effect")),
	BANDIT_KINGS("Bandit Kings", 72, "&4", "Caravan ambushes twice as likely and three named Bandit Captains roam the busiest roads.",
		new Response("Bounty Board", 200_000, "20,000 per captain killed, paid to the killer; captains are marked by sky beams"),
		new Response("Armed Escorts", 350_000, "Every caravan gets 2 iron golem guards"),
		new Response("Do nothing", 0, "Full effect, Long Road Caravans falls 20%"));

	/** What a response costs the Treasury and what it says on the menu. */
	public record Response(String name, long cost, String about) {
	}

	public final String title;
	public final int hours;
	public final String colour;
	public final String about;
	public final List<Response> responses;

	CrisisType(String title, int hours, String colour, String about, Response... responses) {
		this.title = title;
		this.hours = hours;
		this.colour = colour;
		this.about = about;
		this.responses = List.of(responses);
	}

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	/** The index of "Do nothing". */
	public int doNothing() {
		return responses.size() - 1;
	}

	public static @Nullable CrisisType byId(String id) {
		for (CrisisType type : values()) {
			if (type.id().equals(id)) {
				return type;
			}
		}
		return null;
	}
}
