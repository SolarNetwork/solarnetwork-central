/* ==================================================================
 * SimpleSchedulerManagerTests.java - 1/01/2027 8:00:00 am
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
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.context.event.SimpleApplicationEventMulticaster;
import org.springframework.context.support.GenericApplicationContext;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;
import org.springframework.scheduling.support.PeriodicTrigger;
import net.solarnetwork.central.scheduler.JobSupport;
import net.solarnetwork.central.scheduler.SchedulerStatus;
import net.solarnetwork.central.scheduler.SimpleSchedulerManager;

/**
 * Test cases for the {@link SimpleSchedulerManager} class.
 *
 * @author matt
 * @version 1.0
 */
@Timeout(30)
public class SimpleSchedulerManagerTests {

	private static final String GROUP = "Test";

	private ThreadPoolTaskScheduler scheduler;
	private SimpleSchedulerManager manager;
	private GenericApplicationContext context;

	/** A job that runs until requested to stop. */
	private static class EndlessJob extends JobSupport {

		protected final CountDownLatch started = new CountDownLatch(1);
		private final AtomicInteger runCount = new AtomicInteger();
		private final AtomicBoolean interrupted = new AtomicBoolean();
		private volatile boolean completed;

		private EndlessJob() {
			super(GROUP, "Endless");
			setMaximumIterations(Integer.MAX_VALUE);
		}

		@Override
		public void run() {
			runCount.incrementAndGet();
			executeParallelJob("endless");
			completed = true;
		}

		@Override
		protected int executeJobTask(AtomicInteger remainingIterations) throws Exception {
			started.countDown();
			while ( remainingIterations.get() > 0 ) {
				try {
					Thread.sleep(5);
				} catch ( InterruptedException e ) {
					interrupted.set(true);
					break;
				}
			}
			return 1;
		}
	}

	@BeforeEach
	public void setup() {
		scheduler = new ThreadPoolTaskScheduler();
		scheduler.setPoolSize(2);
		scheduler.setRemoveOnCancelPolicy(true);

		manager = new SimpleSchedulerManager(scheduler);
		manager.setScheduleDelay(Duration.ZERO);

		// publish events in other threads, like the applications do
		final var multicaster = new SimpleApplicationEventMulticaster();
		multicaster.setTaskExecutor(Executors.newVirtualThreadPerTaskExecutor());

		context = new GenericApplicationContext();
		context.registerBean("applicationEventMulticaster", SimpleApplicationEventMulticaster.class,
				() -> multicaster);
		context.registerBean("scheduler", ThreadPoolTaskScheduler.class, () -> scheduler);
		context.registerBean("manager", SimpleSchedulerManager.class, () -> manager);
		context.refresh();
		manager.serviceDidStartup();
	}

	@AfterEach
	public void teardown() {
		context.close();
	}

	private static PeriodicTrigger every(Duration period, Duration initialDelay) {
		final var trigger = new PeriodicTrigger(period);
		trigger.setInitialDelay(initialDelay);
		return trigger;
	}

	@Test
	public void contextClose_executingJobStopsAndCompletes() throws Exception {
		// GIVEN
		final var job = new EndlessJob();
		var _ = manager.scheduleJob(GROUP, job.getId(), job, every(Duration.ofMillis(1), Duration.ZERO));
		then(job.started.await(10, SECONDS)).as("Job executing").isTrue();

		// WHEN
		context.close();

		// THEN
		then(job.completed).as("Job completed before context closed").isTrue();
		then(job.interrupted).as("Job not interrupted").isFalse();
		then(job.runCount).as("Job not executed again").hasValue(1);
		then(manager.currentStatus()).isEqualTo(SchedulerStatus.Destroyed);
	}

	@Test
	public void contextClose_waitingJobNotExecuted() throws Exception {
		// GIVEN
		final var count = new AtomicInteger();
		var _ = manager.scheduleJob(GROUP, "Waiting", count::incrementAndGet,
				every(Duration.ofMinutes(1), Duration.ofMillis(500)));

		// keep the context closing until after the waiting job is due
		final var job = new EndlessJob() {

			@Override
			public void run() {
				super.run();
				try {
					Thread.sleep(1000);
				} catch ( InterruptedException e ) {
					// ignore
				}
			}
		};
		var _ = manager.scheduleJob(GROUP, job.getId(), job,
				every(Duration.ofMinutes(1), Duration.ZERO));
		then(job.started.await(10, SECONDS)).as("Job executing").isTrue();

		// WHEN
		context.close();

		// THEN
		then(count).as("Job that became due while closing not executed").hasValue(0);
	}

	@Test
	public void childContextClose_ignored() throws Exception {
		// GIVEN
		final var executed = new CompletableFuture<Boolean>();
		final var child = new GenericApplicationContext(context);
		child.refresh();

		// WHEN
		child.close();
		var _ = manager.scheduleJob(GROUP, "Job", () -> executed.complete(true),
				every(Duration.ofMinutes(1), Duration.ZERO));

		// THEN
		then(manager.currentStatus()).isEqualTo(SchedulerStatus.Running);
		then(executed.get(10, SECONDS)).as("Job executed").isTrue();
	}

	@Test
	public void scheduleJob_afterStop() {
		// GIVEN
		manager.stopJobs();

		// WHEN
		final var result = manager.scheduleJob(GROUP, "Job", () -> {
		}, every(Duration.ofMinutes(1), Duration.ZERO));

		// THEN
		then((Object) result).as("Not scheduled").isNull();
		then(manager.allJobInfos()).isEmpty();
	}

}
