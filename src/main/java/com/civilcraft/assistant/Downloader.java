package com.civilcraft.assistant;

import com.civilcraft.CivilCraft;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.HexFormat;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Fetches the model file: to {@code <file>.part} first, resuming after an interruption, and renamed only when the size is right, the
 * file really is a model and its checksum matches when one is given. A connection that drops or goes quiet is tried again.
 */
final class Downloader {
	static final int ATTEMPTS = 5;
	/** No bytes for this long means the connection is dead, whatever the socket says. */
	static final long STALL_MILLIS = 90_000;
	private static final Duration HEADERS_TIMEOUT = Duration.ofSeconds(60);
	private static final long RETRY_STEP_MILLIS = 5_000;
	/** Room left on the disk after the model is on it. */
	private static final long SPARE_BYTES = 256L << 20;
	private static final byte[] MAGIC = {'G', 'G', 'U', 'F'};
	private static final Pattern RANGE_TOTAL = Pattern.compile("/(\\d+)\\s*$");

	/** A failure that trying again cannot mend: a refused request, a file that is not a model, a full disk. */
	static final class Rejected extends IOException {
		Rejected(String message) {
			super(message);
		}
	}

	/** How far along, for the status command. */
	volatile long done;
	volatile long total;
	volatile boolean running;

	/** The waits, as fields so a test does not have to sit through them. */
	long stallMillis = STALL_MILLIS;
	long retryStepMillis = RETRY_STEP_MILLIS;

	private final Object watchLock = new Object();
	private boolean copying;
	private volatile boolean stalled;

	/** Where to resume: the bytes already in the part file, or 0 when it is empty, too big or the size is unknown. */
	static long resumeFrom(long partSize, long total) {
		if (partSize <= 0 || (total > 0 && partSize > total)) {
			return 0;
		}
		return partSize;
	}

	static String rangeHeader(long from) {
		return "bytes=" + from + "-";
	}

	/** The total size from a Content-Range header like "bytes 100-199/200", or -1. */
	static long totalFromRange(String header) {
		if (header == null) {
			return -1;
		}
		Matcher match = RANGE_TOTAL.matcher(header);
		return match.find() ? Long.parseLong(match.group(1)) : -1;
	}

	/** The last multiple of {@code step} percent reached, so progress logs once per step. */
	static int milestone(long done, long total, int step) {
		return total <= 0 ? 0 : (int) (Math.min(done, total) * 100 / total) / step * step;
	}

	/** True for an answer that will be the same next time, so asking again is pointless. Too many requests and timeouts pass. */
	static boolean refused(int status) {
		return status >= 400 && status < 500 && status != 408 && status != 429;
	}

	/** Every GGUF file starts with the letters GGUF. An error page saved under the model's name does not. */
	static boolean looksLikeModel(Path file) throws IOException {
		try (InputStream in = Files.newInputStream(file)) {
			return java.util.Arrays.equals(in.readNBytes(MAGIC.length), MAGIC);
		}
	}

	static String sha256(Path file) throws IOException {
		try (InputStream in = Files.newInputStream(file)) {
			MessageDigest digest = MessageDigest.getInstance("SHA-256");
			byte[] buffer = new byte[1 << 16];
			int read;
			while ((read = in.read(buffer)) >= 0) {
				digest.update(buffer, 0, read);
			}
			return HexFormat.of().formatHex(digest.digest());
		} catch (NoSuchAlgorithmException impossible) {
			throw new IOException(impossible);
		}
	}

	/** No expected checksum matches anything. */
	static boolean checksumMatches(String expected, String actual) {
		return expected == null || expected.isBlank() || expected.strip().equalsIgnoreCase(actual);
	}

	void run(String url, Path target, String sha256) throws IOException, InterruptedException {
		running = true;
		try {
			for (int attempt = 1; ; attempt++) {
				try {
					fetch(url, target, sha256);
					return;
				} catch (Rejected rejected) {
					throw rejected;
				} catch (IOException error) {
					if (Thread.currentThread().isInterrupted()) {
						throw new InterruptedException();
					}
					if (attempt >= ATTEMPTS) {
						throw error;
					}
					CivilCraft.LOGGER.warn("The assistant's model download stopped ({}). Attempt {} of {} follows in {} seconds.", error.getMessage(), attempt + 1, ATTEMPTS,
						attempt * retryStepMillis / 1000);
					Thread.sleep(attempt * retryStepMillis);
				}
			}
		} finally {
			running = false;
		}
	}

	private void fetch(String url, Path target, String sha256) throws IOException, InterruptedException {
		Path part = target.resolveSibling(target.getFileName() + ".part");
		Path folder = target.toAbsolutePath().getParent();
		Files.createDirectories(folder);
		HttpClient client = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).connectTimeout(Duration.ofSeconds(30)).build();
		long have = resumeFrom(Files.exists(part) ? Files.size(part) : 0, -1);
		for (int pass = 0; pass < 2; pass++) {
			// The timeout runs until the headers are in. The body is watched by copy().
			HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(url)).GET().timeout(HEADERS_TIMEOUT).header("User-Agent", "civilcraft-reimagined");
			if (have > 0) {
				request.header("Range", rangeHeader(have));
			}
			HttpResponse<InputStream> response = client.send(request.build(), HttpResponse.BodyHandlers.ofInputStream());
			int status = response.statusCode();
			if (status == 416) {
				// The part file is already the whole file, or it is nonsense.
				long size = totalFromRange(response.headers().firstValue("Content-Range").orElse(null));
				response.body().close();
				if (size > 0 && size == have) {
					finish(part, target, sha256);
					return;
				}
				Files.deleteIfExists(part);
				have = 0;
				continue;
			}
			if (status != 200 && status != 206) {
				response.body().close();
				String problem = "The model server answered " + status;
				throw refused(status) ? new Rejected(problem + ". Check assistantModelUrl.") : new IOException(problem);
			}
			boolean resumed = status == 206;
			long length = response.headers().firstValueAsLong("Content-Length").orElse(-1);
			long ranged = resumed ? totalFromRange(response.headers().firstValue("Content-Range").orElse(null)) : -1;
			long expected = !resumed ? length : ranged > 0 ? ranged : length >= 0 ? have + length : -1;
			if (!resumed) {
				have = 0;
			}
			long room = roomIn(folder);
			if (expected > 0 && room >= 0 && room < expected - have + SPARE_BYTES) {
				response.body().close();
				throw new Rejected(String.format("The model needs %.1f GB more on the disk and %s has %.1f GB free", (expected - have) / 1e9, folder, room / 1e9));
			}
			total = expected;
			done = have;
			CivilCraft.LOGGER.info("Downloading the assistant's model from {} ({} bytes, {} GB) to {}{}", url, expected, String.format("%.2f", expected / 1e9), target,
				resumed ? ", resuming at " + have : "");
			copy(response.body(), part, resumed);
			long size = Files.size(part);
			if (expected > 0 && size != expected) {
				throw new IOException("the download is incomplete, " + size + " of " + expected + " bytes");
			}
			finish(part, target, sha256);
			return;
		}
		throw new IOException("Could not download the model");
	}

	/** Free bytes where the model goes, or -1 when the disk will not say. */
	private static long roomIn(Path folder) {
		try {
			return Files.getFileStore(folder).getUsableSpace();
		} catch (IOException | RuntimeException unknown) {
			return -1;
		}
	}

	/** The last checks, then the rename. A file that fails them is deleted, so the next start begins clean. */
	private static void finish(Path part, Path target, String sha256) throws IOException {
		if (!looksLikeModel(part)) {
			Files.deleteIfExists(part);
			throw new Rejected("What came down is not a GGUF model file. Check assistantModelUrl.");
		}
		if (sha256 != null && !sha256.isBlank()) {
			String actual = sha256(part);
			if (!checksumMatches(sha256, actual)) {
				Files.deleteIfExists(part);
				throw new Rejected("The model's SHA-256 is " + actual + " and assistantModelSha256 says " + sha256.strip());
			}
		}
		long size = Files.size(part);
		Files.move(part, target, StandardCopyOption.REPLACE_EXISTING);
		CivilCraft.LOGGER.info("The assistant's model is downloaded ({} bytes).", size);
	}

	private void copy(InputStream in, Path part, boolean append) throws IOException {
		int logged = milestone(done, total, 5);
		byte[] buffer = new byte[1 << 16];
		stalled = false;
		synchronized (watchLock) {
			copying = true;
		}
		Thread reader = Thread.currentThread();
		Thread watch = new Thread(() -> watch(reader), "civilcraft-assistant-download-watch");
		watch.setDaemon(true);
		watch.start();
		try (in; OutputStream out = Files.newOutputStream(part, StandardOpenOption.CREATE, append ? StandardOpenOption.APPEND : StandardOpenOption.TRUNCATE_EXISTING,
			StandardOpenOption.WRITE)) {
			int read;
			while ((read = in.read(buffer)) >= 0) {
				out.write(buffer, 0, read);
				done += read;
				int now = milestone(done, total, 5);
				if (now > logged) {
					logged = now;
					CivilCraft.LOGGER.info("Downloading the assistant's model: {}%", now);
				}
			}
		} catch (IOException error) {
			if (stalled) {
				throw new IOException("no data for " + stallMillis / 1000 + " seconds", error);
			}
			throw error;
		} finally {
			synchronized (watchLock) {
				copying = false;
			}
			watch.interrupt();
			if (stalled) {
				// The interrupt was the watcher's, not a server stop. Clear it so the retry can sleep.
				Thread.interrupted();
			}
		}
	}

	/** Wakes the reader when no byte has arrived for a whole interval. A read on a dead connection would otherwise wait for ever. */
	private void watch(Thread reader) {
		long seen = done;
		try {
			while (true) {
				Thread.sleep(stallMillis);
				synchronized (watchLock) {
					if (!copying) {
						return;
					}
					if (done == seen) {
						stalled = true;
						reader.interrupt();
						return;
					}
				}
				seen = done;
			}
		} catch (InterruptedException finished) {
			// The copy ended.
		}
	}
}
