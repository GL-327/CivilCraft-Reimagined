package com.civilcraft.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class TasksTest {
	@AfterEach
	void clear() {
		Tasks.clear();
	}

	private static void advance(int ticks) {
		for (int i = 0; i < ticks; i++) {
			Tasks.advance();
		}
	}

	@Test
	void laterRunsOnceAfterTheDelay() {
		List<Long> ran = new ArrayList<>();
		long scheduledAt = Tasks.tick();
		Tasks.later(3, () -> ran.add(Tasks.tick()));
		advance(2);
		assertEquals(0, ran.size());
		advance(5);
		assertEquals(List.of(scheduledAt + 3), ran);
	}

	@Test
	void everyRepeatsUntilCancelled() {
		int[] runs = {0};
		Tasks.Handle handle = Tasks.every(2, () -> runs[0]++);
		advance(6);
		assertEquals(3, runs[0]);
		handle.cancel();
		advance(6);
		assertEquals(3, runs[0]);
	}

	@Test
	void cancelledTaskNeverRuns() {
		int[] runs = {0};
		Tasks.later(2, () -> runs[0]++).cancel();
		advance(4);
		assertEquals(0, runs[0]);
	}

	@Test
	void aThrowingTaskDoesNotStopOthers() {
		int[] runs = {0};
		Tasks.later(1, () -> {
			throw new IllegalStateException("boom");
		});
		Tasks.later(1, () -> runs[0]++);
		Tasks.every(1, () -> runs[0]++);
		advance(3);
		assertEquals(4, runs[0]);
	}

	@Test
	void tasksMayScheduleMoreTasks() {
		List<String> order = new ArrayList<>();
		Tasks.later(1, () -> {
			order.add("first");
			Tasks.later(1, () -> order.add("second"));
		});
		advance(1);
		assertEquals(List.of("first"), order);
		advance(1);
		assertEquals(List.of("first", "second"), order);
	}

	@Test
	void sameTickTasksRunInTheOrderTheyWereScheduled() {
		List<Integer> order = new ArrayList<>();
		for (int i = 0; i < 5; i++) {
			int n = i;
			Tasks.later(2, () -> order.add(n));
		}
		advance(2);
		assertEquals(List.of(0, 1, 2, 3, 4), order);
	}

	@Test
	void serverIsUnavailableWithoutOne() {
		assertThrows(IllegalStateException.class, Tasks::server);
	}
}
