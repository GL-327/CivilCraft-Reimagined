package com.civilcraft.assistant;

import com.civilcraft.CivilCraft;
import com.civilcraft.core.config.Config;
import de.kherud.llama.InferenceParameters;
import de.kherud.llama.LlamaIterator;
import de.kherud.llama.LlamaModel;
import de.kherud.llama.LlamaOutput;
import de.kherud.llama.ModelParameters;
import de.kherud.llama.Pair;
import de.kherud.llama.args.LogFormat;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeoutException;
import net.fabricmc.loader.api.FabricLoader;

/**
 * The free model that runs inside the server process. It loads on its own thread after the server starts, answers one question at a time
 * and never takes the server down: any failure leaves the scripted brain in charge.
 */
final class LocalBrain implements Brain {
	static final int CONTEXT = 4096;
	static final int MAX_TOKENS = 160;
	static final float TEMPERATURE = 0.7f;
	static final float TOP_P = 0.9f;
	/** Just enough to stop a small model from circling back over its own words. */
	static final float REPEAT_PENALTY = 1.05f;
	private static final int TPS_WINDOW = 20;
	/** How long a stop waits for the answer in progress before it gives up on freeing the model. */
	private static final long JOIN_MILLIS = 10_000;

	private record Job(Request request, CompletableFuture<String> result) {
	}

	private final ReplyQueue<Job> queue = new ReplyQueue<>();
	private final Downloader downloader = new Downloader();
	private final List<Double> speeds = new ArrayList<>();
	private volatile LlamaModel model;
	private volatile String state = "not started";
	private volatile Thread loader;
	private volatile Thread worker;
	private volatile boolean closing;

	/** The model file: an absolute path as given, or a path from the game directory. */
	static Path file() {
		Path path = Path.of(Config.get().assistantModelFile);
		return path.isAbsolute() ? path : FabricLoader.getInstance().getGameDir().resolve(path).normalize();
	}

	/** Half the cores, at least 2, unless the config says otherwise. */
	static int threads(int configured, int cores) {
		return configured > 0 ? configured : Math.max(2, cores / 2);
	}

	boolean ready() {
		return model != null;
	}

	String state() {
		return state;
	}

	int waiting() {
		return queue.waiting();
	}

	Downloader download() {
		return downloader;
	}

	double tokensPerSecond() {
		synchronized (speeds) {
			return speeds.stream().mapToDouble(Double::doubleValue).average().orElse(0);
		}
	}

	/** Starts the background work at boot: skipped while M.I.C.A rests until an admin enables her for someone. */
	synchronized void start() {
		if (Config.get().assistantResting) {
			state = "resting";
			return;
		}
		startNow();
	}

	/** Starts loading the local GGUF model immediately (called when M.I.C.A is enabled for any player). */
	synchronized void startNow() {
		if (loader != null) {
			return;
		}
		closing = false;
		loader = new Thread(this::load, "civilcraft-assistant-load");
		loader.setDaemon(true);
		loader.start();
	}

	/**
	 * Stops the worker and frees the model. Call when the server stops. A model that is still inside an answer is not freed: llama.cpp
	 * would be reading memory that is gone, and a leak at shutdown is better than a crash.
	 */
	synchronized void close() {
		closing = true;
		for (ReplyQueue.Entry<Job> entry : queue.drain()) {
			entry.job().result().completeExceptionally(new IllegalStateException("The server is stopping"));
		}
		Thread busy = worker;
		for (Thread thread : new Thread[] {loader, busy}) {
			if (thread != null) {
				thread.interrupt();
			}
		}
		LlamaModel old = model;
		model = null;
		boolean idle = true;
		if (busy != null && busy != Thread.currentThread()) {
			try {
				busy.join(JOIN_MILLIS);
			} catch (InterruptedException interrupted) {
				Thread.currentThread().interrupt();
			}
			idle = !busy.isAlive();
		}
		if (old != null) {
			if (idle) {
				release(old);
			} else {
				CivilCraft.LOGGER.warn("The assistant was still inside an answer after {} seconds, so its model is left for the process to free.", JOIN_MILLIS / 1000);
			}
		}
		loader = null;
		worker = null;
		state = "stopped";
	}

	private static void release(LlamaModel model) {
		try {
			model.close();
		} catch (Throwable error) {
			CivilCraft.LOGGER.warn("The assistant's model did not close cleanly: {}", error.toString());
		}
	}

	private void load() {
		try {
			Path file = file();
			if (!Files.isRegularFile(file)) {
				Config config = Config.get();
				// A development or test run must never start a download of several gigabytes by itself.
				if (!config.assistantAutoDownload || config.assistantModelUrl.isBlank() || FabricLoader.getInstance().isDevelopmentEnvironment()) {
					state = "no model file at " + file;
					CivilCraft.LOGGER.info("The assistant has no model file at {} and downloading is off, so it uses the scripted answers.", file);
					return;
				}
				state = "downloading";
				downloader.run(config.assistantModelUrl, file, config.assistantModelSha256);
			}
			if (closing) {
				return;
			}
			loadFrom(file);
		} catch (InterruptedException interrupted) {
			Thread.currentThread().interrupt();
		} catch (Throwable error) {
			state = "failed: " + error;
			CivilCraft.LOGGER.warn("The assistant could not start its model, using the scripted answers: {}", error.toString());
		}
	}

	/** Loads the file and starts answering. Runs on the loader thread; the real-model test calls it directly. */
	void loadFrom(Path file) {
		state = "loading";
		LlamaModel loaded = open(file);
		synchronized (this) {
			// The server may have stopped while the file was being read. Nobody would ever free this model, so do it here.
			if (closing) {
				release(loaded);
				return;
			}
			model = loaded;
			state = "ready";
			startWorker();
		}
		CivilCraft.LOGGER.info("The assistant's model is loaded from {}", file);
	}

	/** Loads a model file with the settings the game uses. */
	static LlamaModel open(Path file) {
		LlamaModel.setLogger(LogFormat.TEXT, (level, text) -> {
			String line = text.stripTrailing();
			if (!line.isEmpty()) {
				CivilCraft.LOGGER.debug("llama: {}", line);
			}
		});
		int threads = threads(Config.get().assistantThreads, Runtime.getRuntime().availableProcessors());
		return new LlamaModel(new ModelParameters().setModel(file.toString()).setCtxSize(CONTEXT).setThreads(threads).setThreadsBatch(threads)
			.setGpuLayers(Config.get().assistantGpuLayers).setParallel(1).disableLog());
	}

	/** Reads M.I.C.A's system prompt once, so the first player does not wait for it. The cache keeps it for the questions that follow. */
	private void warmUp() {
		try {
			LlamaModel active = model;
			if (active == null) {
				return;
			}
			Context context = new Context(new UUID(0, 0), "Player", "Capitol Lands", 100, 0, "none", false);
			LlamaIterator iterator = active.generate(params(active, new Request(Persona.MICA, context, "", List.of(), "", "hello"))).iterator();
			try {
				if (iterator.hasNext()) {
					iterator.next();
				}
			} finally {
				iterator.cancel();
			}
		} catch (Throwable error) {
			CivilCraft.LOGGER.debug("The assistant's warm-up failed: {}", error.toString());
		}
	}

	private void startWorker() {
		worker = new Thread(() -> {
			warmUp();
			work();
		}, "civilcraft-assistant");
		worker.setDaemon(true);
		worker.start();
	}

	@Override
	public CompletableFuture<String> reply(Request request) {
		if (closing || model == null) {
			return CompletableFuture.failedFuture(new IllegalStateException("The model is not loaded"));
		}
		CompletableFuture<String> result = new CompletableFuture<>();
		UUID who = request.context().playerId();
		switch (queue.offer(who, new Job(request, result), System.currentTimeMillis())) {
			case FULL -> result.completeExceptionally(new IllegalStateException("The assistant's queue is full"));
			case BUSY -> result.completeExceptionally(new IllegalStateException("That player already has a question waiting"));
			case ACCEPTED -> {
			}
		}
		return result;
	}

	/** A player left: their question goes away. */
	void forget(UUID player) {
		ReplyQueue.Entry<Job> dropped = queue.drop(player);
		if (dropped != null) {
			dropped.job().result().completeExceptionally(new IllegalStateException("The player left"));
		}
	}

	boolean has(UUID player) {
		return queue.has(player);
	}

	private void work() {
		// A worker that outlived a stop must not go on beside the one a later start made.
		while (!closing && worker == Thread.currentThread() && !Thread.currentThread().isInterrupted()) {
			List<ReplyQueue.Entry<Job>> expired = new ArrayList<>();
			ReplyQueue.Entry<Job> next = queue.poll(System.currentTimeMillis(), expired);
			for (ReplyQueue.Entry<Job> entry : expired) {
				entry.job().result().completeExceptionally(new TimeoutException("Waited too long in the queue"));
			}
			if (next == null) {
				try {
					queue.await(500);
				} catch (InterruptedException interrupted) {
					return;
				}
				continue;
			}
			try {
				next.job().result().complete(generate(next));
			} catch (Throwable error) {
				next.job().result().completeExceptionally(error);
			} finally {
				queue.finish(next.player());
			}
		}
	}

	private String generate(ReplyQueue.Entry<Job> entry) throws TimeoutException {
		LlamaModel active = model;
		if (active == null) {
			throw new IllegalStateException("The model is not loaded");
		}
		StringBuilder text = new StringBuilder();
		int tokens = 0;
		long first = 0;
		LlamaIterator iterator = active.generate(params(active, entry.job().request())).iterator();
		try {
			while (iterator.hasNext()) {
				if (queue.abandoned(entry.player()) || closing) {
					throw new IllegalStateException("The question was dropped");
				}
				if (System.currentTimeMillis() - entry.queuedAt() > ReplyQueue.TIMEOUT_MILLIS) {
					throw new TimeoutException("The answer took too long");
				}
				LlamaOutput out = iterator.next();
				text.append(out.text);
				if (tokens++ == 0) {
					first = System.nanoTime();
				}
			}
		} finally {
			iterator.cancel();
		}
		// Speed counts from the first token, so reading the prompt does not make the model look slow.
		double seconds = (System.nanoTime() - first) / 1e9;
		if (tokens > 2 && seconds > 0) {
			synchronized (speeds) {
				speeds.add((tokens - 1) / seconds);
				if (speeds.size() > TPS_WINDOW) {
					speeds.removeFirst();
				}
			}
		}
		String reply = text.toString().strip();
		// Out of tokens means the last sentence is half written. A reply she cuts off herself is left as it is.
		return tokens >= MAX_TOKENS && CutOff.markerAt(reply) < 0 ? Replies.wholeSentences(reply) : reply;
	}

	/** The model's own chat template turns system, history and the new turn into its prompt; the prompt cache keeps the shared system part. */
	static InferenceParameters params(LlamaModel model, Request request) {
		List<Prompt.Message> all = Prompt.messages(request);
		List<Pair<String, String>> rest = new ArrayList<>();
		for (Prompt.Message message : all.subList(1, all.size())) {
			rest.add(new Pair<>(message.role(), message.content()));
		}
		String prompt = model.applyTemplate(new InferenceParameters("").setMessages(all.getFirst().content(), rest));
		lastPrompt = prompt;
		return new InferenceParameters(prompt).setNPredict(MAX_TOKENS).setTemperature(TEMPERATURE).setTopP(TOP_P).setRepeatPenalty(REPEAT_PENALTY)
			.setStopStrings(Prompt.STOPS.toArray(String[]::new)).setCachePrompt(true);
	}

	/** The last prompt the template produced, for the real-model test and for debugging. */
	static volatile String lastPrompt = "";
}
