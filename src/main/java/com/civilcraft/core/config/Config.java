package com.civilcraft.core.config;

import com.civilcraft.CivilCraft;
import com.civilcraft.core.Perms;
import com.civilcraft.core.data.Json;
import com.google.gson.JsonParseException;
import com.mojang.brigadier.CommandDispatcher;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

/** {@code config/civilcraft.json}. Features add public fields with their defaults; the file is rewritten on load so new fields show up. */
public final class Config {
	public int capitolRadius = 96;
	/** Tunnel copies: half-width of the area taken around the Capitol, and the work done per tick while taking and writing one. */
	public int tunnelRadius = 48;
	public int tunnelReadPerTick = 80_000;
	public int tunnelWritePerTick = 2_000;
	public int tunnelChunksPerTick = 3;
	/** Tunnel runs: the fee to sign on, minutes each copy stays open and minutes between route announcements. */
	public long transferFee = 2_500;
	public int tunnelWindowMinutes = 12;
	public int tunnelAnnounceMinutes = 40;
	/** Prebuilt structures that appear in the wild while people play. Off stops new ones; placed ones stay. */
	public boolean structureSites = true;
	/** Most structures standing in the overworld at once. */
	public int structureSitesOverworld = 48;
	/** Minutes between two new structures in the same world. */
	public int structureCooldownMinutes = 25;
	/** When a world is full, put back the oldest opened structure that nobody is near to make room. */
	public boolean structureRecycle = false;
	public int autosaveMinutes = 5;
	public long startingPurse = 2_000;
	public long payConfirmAbove = 10_000;
	public int payCooldownSeconds = 3;
	public int electionNominationHours = 48;
	public int electionVotingHours = 48;
	/** Nomination and voting sit at the end of the cycle, so the quiet part of a term is this minus both. */
	public int electionCycleDays = 14;
	public int jailMaxMinutes = 60;
	public int exileMaxHours = 24;
	public long impeachPetitionCost = 5_000;
	public int impeachPetitionDays = 7;
	public int impeachCooldownDays = 14;

	/** Share of the purse that drops on death, before perks. */
	public int deathPercent = 25;
	public int deathNoteMinutes = 15;
	/** Fee when a Credit Note is redeemed by someone other than the player it was issued to. */
	public int noteFeePercent = 5;
	/** How close a player must stand to a Banker for /withdraw. */
	public int serviceRadius = 8;
	public int shopDailyCap = 3_200;
	public int shopOverCapPercent = 50;

	public int slayerChargeRadius = 96;
	public int slayerCountdownSeconds = 5;
	public int slayerTimeLimitSeconds = 240;
	public int slayerAwayBlocks = 40;
	public int slayerAwaySeconds = 15;
	public int slayerHelperXpPercent = 25;
	/** What the altar charges to summon The Understudy. */
	public long understudyPrice = 2_500_000;
	public int understudyTimeLimitSeconds = 1_500;
	public long settlementFoundingFee = 50_000;
	public long settlementCornerstonePrice = 25_000;
	public long settlementRenameFee = 10_000;
	public int settlementMinSpawnDistance = 400;
	public int settlementMinSpacing = 300;
	public int settlementMaxMembers = 12;
	/** The founder and one more member must be in place this many days after founding, or the claim lapses. */
	public int settlementLapseDays = 7;
	public long settlementStewardDailyWithdraw = 50_000;
	/** Block reads the appeal scanner may spend per server tick, over all settlements. */
	public int settlementScanBlocksPerTick = 1000;
	public long caravanDailyBudget = 2_000_000;
	/** Chance each 250 blocks of travel that bandits wait on the road, before Safe Roads. */
	public double caravanAmbushChance = 0.08;
	public int warDeathPercent = 10;
	public int siegeOneInDays = 14;
	public int siegeHour = 21;
	/** Total appeal that makes the HSB stock signal read 1 (normal). */
	public int appealSignalBaseline = 2_000;
	public long skillRespecCost = 50_000;
	public int skillFreeRespecDays = 30;
	public double skillXpMultiplier = 1;
	/** Dials for every boss fight (slayers, world bosses, sea creatures, sieges): raise or lower these before touching single bosses. */
	public double bossHealthMultiplier = 1;
	/** Whether the Laser Drill can be placed and runs. Off, placed drills keep their contents and wait. */
	public boolean laserDrill = true;
	/** How many Laser Drills one player may have placed at once. */
	public int drillsPerPlayer = 3;
	/** The most blocks one Laser Drill, Quarrier or Siphon may cut in one server tick. */
	public int drillBlocksPerTick = 32;
	/** Whether an HPEBM beam held on a block breaks it, where the wielder may break blocks. */
	public boolean beamsBreakBlocks = true;
	/** Whether every player carries the menu compass in the ninth hotbar slot. A right click with it opens /cc. */
	public boolean menuCompass = true;
	/** Whether someone who joins for the first time has the hub opened for them with the three first steps marked. */
	public boolean firstJoinGuide = true;
	/** Whether autoclickers, nukers and the mining of someone who sees through stone are refused or reported to the admins online. */
	public boolean antiCheat = true;
	/** Whether ore with solid rock on every side is sent to clients as that rock, so an x-ray client has nothing to find. */
	public boolean antiXray = true;
	/** Whether holding Tab shows each player their stats above the list of players and what their next research needs below it. */
	public boolean tabMenu = true;
	/** Whether using a weapon raises the mastery of its type, which adds a little damage with that type. */
	public boolean weaponMastery = true;
	/** Whether mobs in the Nether are stronger than above ground and some of them are marked, with a move of their own. */
	public boolean netherChallenge = true;
	/** Whether custom mobs wear their own look: painted skins, head models and the shells that ride on them. Off leaves the vanilla look. */
	public boolean mobLooks = true;
	/** Whether a looked mob with a skin in the resource pack gets a player shaped body drawn with it, instead of worn suit pieces. */
	public boolean mobBodies = true;
	/** Whether heat builds on players in the Nether, and how fast against the usual: 0.5 is half as fast. */
	public boolean netherHeat = true;
	public double netherHeatRate = 1;
	/** Whether the ground of the Nether strikes at the players on it: vents, embers, wails, spores and static. */
	public boolean netherHazards = true;
	/** Whether the End pushes back: thinning, its hazards, stronger and marked mobs, the rebuilt dragon fight and the outer island finds. */
	public boolean endUpdate = true;
	/** Whether custom gear gives nothing, and its abilities stay quiet, until its research node is done and the skill level for its tier is reached. Admins and creative players are never held back. */
	public boolean itemGates = true;
	public double bossDamageMultiplier = 1;

	public int auctionMaxListings = 14;
	/** Listing fee on the asking price, paid up front and never refunded. */
	public int auctionListingFeeBps = 100;
	public long auctionMinListingFee = 100;
	/** Cut of the final price the house keeps, on top of the sales tax. */
	public int auctionSaleFeeBps = 300;
	/** Days and times (server time zone) the Underground Auction opens, e.g. "WED 20:00". */
	public List<String> undergroundSchedule = new ArrayList<>(List.of("WED 20:00", "SUN 20:00"));
	public int undergroundMinutes = 45;
	/** Chat announcements this many minutes before an event. */
	public List<Integer> undergroundAnnounceMinutes = new ArrayList<>(List.of(60, 10));
	/** How close to the stage a bidder has to stand. */
	public int undergroundRadius = 24;
	public long undergroundBudgetVarra = 30_000_000;
	public long undergroundBudgetOstrin = 20_000_000;
	public long undergroundBudgetPellMoreau = 10_000_000;

	public int riftIntervalMinutes = 45;
	public int riftMinDistance = 120;
	public int riftMaxDistance = 300;
	public int riftCapitolBuffer = 200;
	public int riftOpenMinutes = 20;
	public int riftFesterMinutes = 30;
	public int riftFesterRadius = 200;
	public int riftActivationRadius = 40;
	public int nemesisCap = 12;
	public int nemesisFirstHuntMinutes = 4;
	public int nemesisHuntMinutes = 20;
	public int seasonLengthDays = 7;

	/** Server-time clock times of the world boss events; the three bosses rotate through them in order. */
	public List<String> worldBossTimes = new ArrayList<>(List.of("14:00", "21:00"));
	/** The beacon rises and the coordinates are announced this long before. */
	public int worldBossCountdownMinutes = 5;
	public int worldBossDespawnMinutes = 10;
	public int worldBossMaxParticipants = 15;
	public int worldBossMinClaimDistance = 200;
	/** An event whose start is missed by more than this (the server was down) is skipped, not run late. */
	public int eventLateStartMinutes = 3;
	/** Weekly start of the Great Hunt, e.g. "SAT 19:00", and how long it lasts. */
	public String greatHuntStart = "SAT 19:00";
	public int greatHuntMinutes = 90;
	public List<Integer> greatHuntAnnounceMinutes = new ArrayList<>(List.of(1440, 60, 5));

	/** Miscopy effects, all scaled by how far fidelity has fallen: size spread, watcher chance and floater chance at zero fidelity. */
	public double miscopyScaleSpread = 0.6;
	public double miscopyWatcherChance = 0.15;
	public double miscopyFloaterChance = 0.25;
	/** Chance that a freshly rolled wild hostile mob becomes one of the miscopied creatures, shared out between the kinds that fit the spot. */
	public double miscopyMobChance = 0.06;
	public int miscopyFloaterChunks = 5;
	public int miscopyFloaterCapPerPlayer = 12;
	/** Fallen contractors in the home world: one chunk in this many, only where fidelity is under the second number. */
	public int driusCorpseOdds = 80;
	public int driusCorpseFidelity = 60;
	/** How long the suit stays locked after a protocol breach, and the quiet minutes before a no-mission reminder. */
	public int driusLockSeconds = 6;
	public int driusNudgeMinutes = 10;
	public int miscopySunriseSeconds = 12;

	/** The assistant in every player's head: her name, what it is short for, and the model that answers /ai. */
	public String assistantName = "M.I.C.A";
	/** What her name stands for. She gives it when she is asked. Leave it empty for a name that stands for nothing. */
	public String assistantTitle = "MFLUX Intelligence & Coordination Assistant";
	/** The model file; a relative path starts at the game directory. */
	public String assistantModelFile = "config/civilcraft/model.gguf";
	/** Fetch the model by itself when the file is missing. */
	public boolean assistantAutoDownload = true;
	public String assistantModelUrl = "https://huggingface.co/bartowski/Qwen2.5-7B-Instruct-GGUF/resolve/main/Qwen2.5-7B-Instruct-Q4_K_M.gguf";
	/** Threads for the model; 0 means half the cores, at least 2. */
	public int assistantThreads = 0;
	/** Layers to run on a GPU; 0 keeps everything on the CPU. */
	public int assistantGpuLayers = 0;
	/** An OpenAI compatible base URL such as http://127.0.0.1:11434/v1 (a local Ollama; on Windows "localhost" costs seconds a call). When set and answering it is used first. */
	public String assistantEndpoint = "";
	public String assistantEndpointModel = "";
	/** False asks the endpoint's model not to think before it answers (Qwen3 and the like), which makes her much quicker. */
	public boolean assistantEndpointThink = true;
	/** The lines she says by herself are put in her own words by the endpoint's model first, and said as written when it is not quick enough. */
	public boolean assistantVoiceLines = true;
	/** How long a line she says by herself may wait for the model before she says it as written. */
	public int assistantLineMillis = 2500;
	/** Show the assistant in person beside the hotbar while she speaks. A player can still switch her off with /ai body off. */
	public boolean assistantBody = true;
	/**
	 * Whether regular players may see M.I.C.A's anime girl HUD body. Off by default: regular players only unlock her as a
	 * talking companion via jailbreaking unless an admin grants them her body (/cca ai body &lt;player&gt; on) or toggles this on.
	 */
	public boolean assistantPhysicalForAll = false;
	/** Default body build for M.I.C.A's projected figure ("default", "petite", "slim", "tall", "curvy", "athletic"). */
	public String assistantBuild = "default";
	/** The small sounds she makes while she speaks. A player can still switch them off with /ai voice off. */
	public boolean assistantVoice = true;
	/** Whether staff see the pieces of her wardrobe that are kept for them. Off, nobody is offered those. */
	public boolean assistantStaffWardrobe = true;
	/**
	 * Who may pick each piece of her wardrobe, by the piece's id: "on" anybody, "staff" only staff, "off" nobody. A piece left out
	 * is offered as it was made. Set with /cca ai wardrobe. The default piece of each part is never off.
	 */
	public Map<String, String> assistantWardrobe = new LinkedHashMap<>();
	/** Whether a draught may lift her skirt all the way (applies only to admins or when classic outfits are unlocked). */
	public boolean assistantSkirtLift = true;
	/** The personality she has on this server, by name. A player can be given another with /cca ai persona. */
	public String assistantPersonality = "default";
	/** The owner's own words about her, sent to the model ahead of her rules. Empty for none. */
	public String assistantPersonalityNote = "";
	/** How far she may wander, in GUI pixels, from her spot beside the hotbar along the bottom of the screen. 0 keeps her on her spot. */
	public int assistantRoam = 60;
	/** Whether she may walk across the hotbar to stand on its other side. */
	public boolean assistantCrossHotbar = true;
	/** Whether she runs on a charge that being used drains. Off, she never tires and never sleeps. */
	public boolean assistantPower = true;
	/** Minutes for her charge to fill from empty while she is left alone. Asleep it takes half as long. */
	public int assistantChargeMinutes = 10;
	/** Minutes she can stand beside a player on a full charge. */
	public int assistantOutMinutes = 6;
	/** Minutes a full charge keeps a player's display lit. */
	public int assistantDisplayMinutes = 30;
	/** Whether she remembers what killed a player, says so after the restart and warns them when it is near again. */
	public boolean assistantGrudge = true;
	/** Whether she cheers a skill level, a slayer boss and a world boss going down. */
	public boolean assistantCheer = true;
	/** Whether she greets a player who comes back after a while and tells them what changed. */
	public boolean assistantWelcome = true;
	/** Whether she has something to say when the Drius helm comes off. */
	public boolean assistantDrius = true;
	/** Whether she says good night and lies down when her player goes to bed. */
	public boolean assistantBedtime = true;
	/** Whether rain and storms move her hair and her skirt under open sky, with a word about it now and then. */
	public boolean assistantWeather = true;
	/**
	 * Whether she feels what her player is in: wet, under water, burning, frozen, hot, wind, a heavy fall, floating, a blast,
	 * lightning, sickness and the dark move her, tint her, show over her and change how she holds herself.
	 */
	public boolean assistantElements = true;
	/** Whether she says something about those now and then. Off, she still feels them but keeps quiet about it. */
	public boolean assistantElementLines = true;
	/** Whether she paces to and fro beside the hotbar while the model takes its time over an answer. */
	public boolean assistantPace = true;
	/** M.I.C.A and Drius are locked by default: off for every player, admins included, until one unlocks her with /mica <code>. False opens her to everyone. See Rest. */
	public boolean assistantResting = true;
	/** Whether the copies' ground is warped and worn with depth. Off, every copy is the original world's ground and only what lives there goes wrong. */
	public boolean copyTerrainFaults = true;
	/** Whether newly made ground in the server world drifts as fidelity falls: untouched near the Capitol, wild far out. Ground already made never changes. */
	public boolean mainWorldDrift = true;
	/** For testing. While true every copy counts as open to every player, 103.5 too. Nothing is written to anybody's record, so turning it off gives everyone back what they had earned. */
	public boolean copiesOpenToAll = false;
	/** Whether the Copy Transit Device works. Off, it stays a dormant item and the tunnel runs are the only way down. */
	public boolean tunnelDevice = true;
	/** The file level a player needs before the system lets them through to copy 101. */
	public int heavenLevel = 40;
	/** Whether she grows uneasy about her player deep in the copies or where fidelity is low, and now and then flickers. */
	public boolean assistantDread = true;
	/** Whether she has a word when her player's town changes tier, and warns them of a siege owed to it before the night it comes. */
	public boolean assistantTown = true;
	/** Whether she offers the way to the nearest town or the Capitol to a player lost far out at night. /ai home works either way. */
	public boolean assistantWayHome = true;
	/** Whether a bond grows between her and her player, with a small moment at each stage and lines of its own. */
	public boolean assistantBond = true;
	/** Whether assistants out beside two players standing close notice each other now and then. */
	public boolean assistantNotice = true;
	/** Sent as a Bearer token when the endpoint wants a key. Leave empty for Ollama or LM Studio. */
	public String assistantEndpointKey = "";
	/** The SHA-256 of the model file, in hex. When set, a download that does not match is thrown away. */
	public String assistantModelSha256 = "";

	/** What she was called before she was renamed. A file that still has it is brought up to her new name. */
	private static final String OLD_ASSISTANT_NAME = "Cara";
	/** The furthest she may roam, in GUI pixels. */
	static final int MAX_ROAM = 120;

	private static Config current = new Config();

	public static Config get() {
		return current;
	}

	public static void init() {
		load(FabricLoader.getInstance().getConfigDir().resolve("civilcraft.json"), true);
		CommandRegistrationCallback.EVENT.register((dispatcher, buildContext, selection) -> registerCommand(dispatcher));
	}

	/** Reads the file and makes it current. A broken file is set aside at startup; on a reload it is left alone and the old values stay. */
	static boolean load(Path file, boolean setAsideIfBroken) {
		Config loaded = null;
		if (Files.exists(file)) {
			try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
				loaded = Json.GSON.fromJson(reader, Config.class);
				if (loaded != null && OLD_ASSISTANT_NAME.equals(loaded.assistantName)) {
					loaded.assistantName = new Config().assistantName;
				}
				if (loaded != null) {
					// Further than this and she walks off the screen.
					loaded.assistantRoam = Math.clamp(loaded.assistantRoam, 0, MAX_ROAM);
					// Shorter and the model never makes it; longer and her lines lag what made her say them.
					loaded.assistantLineMillis = Math.clamp(loaded.assistantLineMillis, 300, 10_000);
					// A file that wrote null for these reads as having none.
					loaded.assistantWardrobe = loaded.assistantWardrobe == null ? new LinkedHashMap<>() : new LinkedHashMap<>(loaded.assistantWardrobe);
					loaded.assistantPersonality = loaded.assistantPersonality == null ? "default" : loaded.assistantPersonality;
					loaded.assistantPersonalityNote = loaded.assistantPersonalityNote == null ? "" : loaded.assistantPersonalityNote;
				}
			} catch (JsonParseException | IOException e) {
				CivilCraft.LOGGER.error("Could not read {}: {}", file, e.getMessage());
			}
			if (loaded == null) {
				if (!setAsideIfBroken) {
					return false;
				}
				Json.quarantine(file);
			}
		}
		// A reload with no file keeps what is running and writes it back. Only a start without a file begins from the defaults.
		current = loaded != null ? loaded : setAsideIfBroken ? new Config() : current;
		save(file);
		return true;
	}

	/** Writes the running values to the file, after a command changed one. True if it was written. */
	public static boolean save() {
		return save(FabricLoader.getInstance().getConfigDir().resolve("civilcraft.json"));
	}

	static boolean save(Path file) {
		try {
			Json.writeAtomically(file, Json.GSON.toJson(current));
			return true;
		} catch (IOException e) {
			CivilCraft.LOGGER.error("Could not write {}", file, e);
			return false;
		}
	}

	private static void registerCommand(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(Commands.literal("cca")
			.then(Commands.literal("reload").requires(Perms.admin()).executes(context -> {
				Path file = FabricLoader.getInstance().getConfigDir().resolve("civilcraft.json");
				boolean missing = !Files.exists(file);
				boolean ok = load(file, false);
				context.getSource().sendSystemMessage(Component.literal(!ok ? "Config is unreadable, keeping the old values. See the log."
					: missing ? "civilcraft.json was missing. The running values are kept and written back to it." : "Config reloaded."));
				return ok ? 1 : 0;
			})));
	}
}
