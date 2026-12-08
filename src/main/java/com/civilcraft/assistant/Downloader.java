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
import java.time.Duration;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Fetches the model file: to {@code <file>.part} first, resuming after an interruption, and renamed only when the size is right. */
final class Downloader {
	private static final Pattern RANGE_TOTAL = Pattern.compile("/(\\d+)\\s*$");

	/** How far along, for the status command. */
	volatile long done;
	volatile long total;
	volatile boolean running;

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

	void run(String url, Path target) throws IOException, InterruptedException {
		running = true;
		try {
			fetch(url, target);
		} finally {
			running = false;
		}
	}

	private void fetch(String url, Path target) throws IOException, InterruptedException {
		Path part = target.resolveSibling(target.getFileName() + ".part");
		Files.createDirectories(target.toAbsolutePath().getParent());
		HttpClient client = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).connectTimeout(Duration.ofSeconds(30)).build();
		long have = resumeFrom(Files.exists(part) ? Files.size(part) : 0, -1);
		for (int attempt = 0; attempt < 2; attempt++) {
			HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(url)).GET().header("User-Agent", "civilcraft-reimagined");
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
					Files.move(part, target, StandardCopyOption.REPLACE_EXISTING);
					return;
				}
				Files.deleteIfExists(part);
				have = 0;
				continue;
			}
			if (status != 200 && status != 206) {
				response.body().close();
				throw new IOException("The model server answered " + status);
			}
			boolean resumed = status == 206;
			long length = response.headers().firstValueAsLong("Content-Length").orElse(-1);
			long expected = resumed ? (totalFromRange(response.headers().firstValue("Content-Range").orElse(null)) > 0
				? totalFromRange(response.headers().firstValue("Content-Range").orElse(null)) : have + length) : length;
			if (!resumed) {
				have = 0;
			}
			total = expected;
			done = have;
			CivilCraft.LOGGER.info("Downloading the assistant's model from {} ({} bytes, {} GB) to {}{}", url, expected, String.format("%.2f", expected / 1e9), target,
				resumed ? ", resuming at " + have : "");
			copy(response.body(), part, resumed);
			long size = Files.size(part);
			if (expected > 0 && size != expected) {
				throw new IOException("The model download is incomplete: " + size + " of " + expected + " bytes. It will resume next time.");
			}
			Files.move(part, target, StandardCopyOption.REPLACE_EXISTING);
			CivilCraft.LOGGER.info("The assistant's model is downloaded ({} bytes).", size);
			return;
		}
		throw new IOException("Could not download the model");
	}

	private void copy(InputStream in, Path part, boolean append) throws IOException {
		int logged = milestone(done, total, 5);
		byte[] buffer = new byte[1 << 16];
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
		}
	}
}
