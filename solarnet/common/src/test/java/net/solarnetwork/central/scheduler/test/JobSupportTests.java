/* ==================================================================
 * JobSupportTests.java - 1/01/2027 8:00:00 am
 *
 * Copyright 2027 SolarNetwork.net Dev Team
 *
 * This program is free software; you can redistribute it and/or
 * modify it under the terms of the GNU General Public License as
 * published by the Free Software Foundation; either version 2 of
 * the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU
 * General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program; if not, write to the Free Software
 * Foundation, Inc., 59 Temple Place, Suite 330, Boston, MA
 * 02111-1307 USA
 * ==================================================================
 */

package net.solarnetwork.central.scheduler.test;

import static java.util.concurrent.TimeUnit.SECONDS;
import static org.assertj.core.api.BDDAssertions.then;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.core.task.SimpleAsyncTaskExecutor;
import net.solarnetwork.central.scheduler.JobSupport;

/**
 * Test cases for the {@link JobSupport} class.
 *
 * @author matt
 * @version 1.0
 */
@Timeout(30)
public class JobSupportTests {

	private static final int MAX_ITERATIONS = 1000;

	/** A job that blocks within its first iterations. */
	private static class TestJob extends JobSupport {

		private final CountDownLatch started;
		private final CountDownLatch proceed = new CountDownLatch(1);
		private final AtomicInteger processed = new AtomicInteger();

		private TestJob(int parallelism) {
			super("Test", "Job");
			started = new CountDownLatch(parallelism);
			setParallelism(parallelism);
			setParallelTaskExecutor(new SimpleAsyncTaskExecutor("JobSupportTests-"));
			setMaximumIterations(MAX_ITERATIONS);
			setJitter(0);
		}

		@Override
		public void run() {
			executeParallelJob("test");
		}

		@Override
		protected int executeJobTask(AtomicInteger remainingIterations) throws Exception {
			int count = 0;
			do {
				started.countDown();
				proceed.await();
				processed.incrementAndGet();
				remainingIterations.decrementAndGet();
				count++;
			} while ( remainingIterations.get() > 0 );
			return count;
		}
	}

	@ParameterizedTest
	@ValueSource(ints = { 1, 3 })
	public void run_all(int parallelism) {
		// GIVEN
		final var job = new TestJob(parallelism);
		job.proceed.countDown();

		// WHEN
		job.run();

		// THEN
		then(job.processed.get()).as("All iterations processed").isGreaterThanOrEqualTo(MAX_ITERATIONS);
	}

	@ParameterizedTest
	@ValueSource(ints = { 1, 3 })
	public void requestStop_executing(int parallelism) throws Exception {
		// GIVEN
		final var job = new TestJob(parallelism);
		final var execution = CompletableFuture.runAsync(job);
		then(job.started.await(10, SECONDS)).as("All tasks started").isTrue();

		// WHEN
		job.requestStop();
		job.proceed.countDown();
		execution.get(10, SECONDS);

		// THEN
		then(job.processed.get()).as("Only the iterations already started are completed")
				.isEqualTo(parallelism);
	}

	@ParameterizedTest
	@ValueSource(ints = { 1, 3 })
	public void requestStop_beforeRun(int parallelism) {
		// GIVEN
		final var job = new TestJob(parallelism);
		job.proceed.countDown();

		// WHEN
		job.requestStop();
		job.run();

		// THEN
		then(job.processed.get()).as("Nothing processed").isZero();
	}

	/**
	 * Tasks still waiting in the executor when a stop is requested do nothing.
	 */
	@Test
	public void requestStop_taskNotStarted() throws Exception {
		// GIVEN
		final var job = new TestJob(3);
		final var executor = new SimpleAsyncTaskExecutor("JobSupportTests-");
		executor.setConcurrencyLimit(1);
		job.setParallelTaskExecutor(executor);
		final var execution = CompletableFuture.runAsync(job);
		while ( job.started.getCount() > 2 ) {
			Thread.sleep(5);
		}

		// WHEN
		job.requestStop();
		job.proceed.countDown();
		execution.get(10, SECONDS);

		// THEN
		then(job.processed.get()).as("Only the started task completed its iteration").isEqualTo(1);
	}

}
