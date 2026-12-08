package com.civilcraft.assistant;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

/** The model download against a small server on this machine: whole, resumed, refused and wrong. */
class DownloaderTest {
	private static final byte[] MODEL = model(200_000);

	@TempDir
	Path folder;
	private HttpServer server;
	private String base;
	private final List<String> ranges = new ArrayList<>();
	private final AtomicInteger missing = new AtomicInteger();
	private final AtomicInteger quiet = new AtomicInteger();
	private final AtomicInteger dropped = new AtomicInteger();
	private final CountDownLatch release = new CountDownLatch(1);
	private final ExecutorService pool = Executors.newCachedThreadPool();

	private static byte[] model(int size) {
		byte[] bytes = new byte[size];
		for (int i = 0; i < size; i++) {
			bytes[i] = (byte) (i * 31 + 7);
		}
		System.arraycopy("GGUF".getBytes(StandardCharsets.US_ASCII), 0, bytes, 0, 4);
		return bytes;
	}

	@BeforeEach
	void start() throws IOException {
		server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
		server.createContext("/model.gguf", exchange -> serve(exchange, MODEL));
		server.createContext("/page.gguf", exchange -> serve(exchange, "<html>Sign in to continue</html>".getBytes(StandardCharsets.UTF_8)));
		server.createContext("/gone.gguf", exchange -> {
			missing.incrementAndGet();
			exchange.sendResponseHeaders(404, -1);
			exchange.close();
		});
		// The first request gets part of the file and then silence. The ones after it are answered properly.
		server.createContext("/quiet.gguf", exchange -> {
			if (quiet.incrementAndGet() > 1) {
				serve(exchange, MODEL);
				return;
			}
			exchange.sendResponseHeaders(200, MODEL.length);
			exchange.getResponseBody().write(MODEL, 0, 60_000);
			exchange.getResponseBody().flush();
			try {
				release.await();
			} catch (InterruptedException stopped) {
				Thread.currentThread().interrupt();
			}
		});
		// The first request gets part of the file and then the connection goes.
		server.createContext("/drop.gguf", exchange -> {
			if (dropped.incrementAndGet() > 1) {
				serve(exchange, MODEL);
				return;
			}
			exchange.sendResponseHeaders(200, MODEL.length);
			exchange.getResponseBody().write(MODEL, 0, 60_000);
			exchange.getResponseBody().flush();
			throw new IOException("the line went dead");
		});
		// A handler that waits must not hold up the next request.
		server.setExecutor(pool);
		server.start();
		base = "http://127.0.0.1:" + server.getAddress().getPort();
	}

	@AfterEach
	void stop() {
		release.countDown();
		server.stop(0);
		pool.shutdownNow();
	}

	/** Answers the whole file, or the rest of it from a Range header, the way a real file server does. */
	private void serve(HttpExchange exchange, byte[] file) throws IOException {
		String range = exchange.getRequestHeaders().getFirst("Range");
		synchronized (ranges) {
			ranges.add(String.valueOf(range));
		}
		int from = range == null ? 0 : Integer.parseInt(range.substring("bytes=".length(), range.length() - 1));
		if (from >= file.length) {
			exchange.getResponseHeaders().add("Content-Range", "bytes */" + file.length);
			exchange.sendResponseHeaders(416, -1);
			exchange.close();
			return;
		}
		if (range != null) {
			exchange.getResponseHeaders().add("Content-Range", "bytes " + from + "-" + (file.length - 1) + "/" + file.length);
		}
		exchange.sendResponseHeaders(range == null ? 200 : 206, file.length - from);
		exchange.getResponseBody().write(file, from, file.length - from);
		exchange.close();
	}

	@Test
	void aWholeDownloadLandsUnderTheModelsNameAndLeavesNoPartFile() throws Exception {
		Path target = folder.resolve("sub/model.gguf");
		Downloader downloader = new Downloader();
		downloader.run(base + "/model.gguf", target, "");
		assertArrayEquals(MODEL, Files.readAllBytes(target));
		assertFalse(Files.exists(folder.resolve("sub/model.gguf.part")));
		assertFalse(downloader.running);
		assertEquals(MODEL.length, downloader.done);
		assertEquals(MODEL.length, downloader.total);
	}

	@Test
	void aPartFileIsResumedAndNotFetchedAgain() throws Exception {
		Path target = folder.resolve("model.gguf");
		Files.write(folder.resolve("model.gguf.part"), Arrays.copyOf(MODEL, 70_000));
		new Downloader().run(base + "/model.gguf", target, "");
		assertArrayEquals(MODEL, Files.readAllBytes(target));
		assertEquals(List.of("bytes=70000-"), ranges);
	}

	@Test
	void aPartFileThatIsAlreadyWholeIsJustRenamed() throws Exception {
		Path target = folder.resolve("model.gguf");
		Files.write(folder.resolve("model.gguf.part"), MODEL);
		new Downloader().run(base + "/model.gguf", target, "");
		assertArrayEquals(MODEL, Files.readAllBytes(target));
	}

	@Test
	void aPageInPlaceOfAModelIsRefusedAndThrownAway() {
		Path target = folder.resolve("model.gguf");
		Downloader.Rejected error = assertThrows(Downloader.Rejected.class, () -> new Downloader().run(base + "/page.gguf", target, ""));
		assertTrue(error.getMessage().contains("not a GGUF"), error.getMessage());
		assertFalse(Files.exists(target));
		assertFalse(Files.exists(folder.resolve("model.gguf.part")));
	}

	@Test
	void aMissingFileIsNotAskedForFiveTimes() {
		Path target = folder.resolve("model.gguf");
		assertThrows(Downloader.Rejected.class, () -> new Downloader().run(base + "/gone.gguf", target, ""));
		assertEquals(1, missing.get());
		assertFalse(Files.exists(target));
	}

	@Test
	void theChecksumDecidesWhenOneIsGiven() throws Exception {
		Path source = folder.resolve("source");
		Files.write(source, MODEL);
		String sha = Downloader.sha256(source);
		Path good = folder.resolve("good.gguf");
		new Downloader().run(base + "/model.gguf", good, sha.toUpperCase());
		assertArrayEquals(MODEL, Files.readAllBytes(good));
		Path bad = folder.resolve("bad.gguf");
		Downloader.Rejected error = assertThrows(Downloader.Rejected.class, () -> new Downloader().run(base + "/model.gguf", bad, "00".repeat(32)));
		assertTrue(error.getMessage().contains(sha), error.getMessage());
		assertFalse(Files.exists(bad));
		assertFalse(Files.exists(folder.resolve("bad.gguf.part")));
	}

	@Test
	void theSmallRulesOfTheDownload() throws Exception {
		Path abc = folder.resolve("abc");
		Files.writeString(abc, "abc");
		assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", Downloader.sha256(abc));
		assertFalse(Downloader.looksLikeModel(abc));
		assertTrue(Downloader.checksumMatches("", "anything"));
		assertTrue(Downloader.checksumMatches(" AB12 ", "ab12"));
		assertFalse(Downloader.checksumMatches("ab12", "ab13"));
		assertTrue(Downloader.refused(404));
		assertTrue(Downloader.refused(401));
		assertFalse(Downloader.refused(429));
		assertFalse(Downloader.refused(408));
		assertFalse(Downloader.refused(503));
	}

	@Test
	@Timeout(60)
	void aConnectionThatGoesQuietIsGivenUpOnAndTheDownloadResumes() throws Exception {
		Path target = folder.resolve("model.gguf");
		Downloader downloader = new Downloader();
		downloader.stallMillis = 500;
		downloader.retryStepMillis = 50;
		downloader.run(base + "/quiet.gguf", target, "");
		assertArrayEquals(MODEL, Files.readAllBytes(target));
		assertEquals(2, quiet.get());
		// The second request asked for the rest only.
		assertEquals(1, ranges.size());
		assertTrue(ranges.getFirst().startsWith("bytes="), ranges.toString());
		// The watcher's interrupt must not be left on the thread that loads the model next.
		assertFalse(Thread.currentThread().isInterrupted());
	}

	@Test
	@Timeout(60)
	void aDroppedConnectionIsTriedAgainFromWhereItStopped() throws Exception {
		Path target = folder.resolve("model.gguf");
		Downloader downloader = new Downloader();
		downloader.retryStepMillis = 50;
		downloader.run(base + "/drop.gguf", target, "");
		assertArrayEquals(MODEL, Files.readAllBytes(target));
		assertEquals(2, dropped.get());
		assertFalse(Files.exists(folder.resolve("model.gguf.part")));
	}
}
