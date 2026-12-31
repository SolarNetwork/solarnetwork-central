/* ==================================================================
 * ShutdownOrderTests.java - 1/01/2027 8:00:00 am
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

package net.solarnetwork.central.jobs.config.test;

import static java.util.concurrent.TimeUnit.SECONDS;
import static org.assertj.core.api.BDDAssertions.then;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.autoconfigure.context.LifecycleAutoConfiguration;
import org.springframework.boot.autoconfigure.context.LifecycleProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;
import net.solarnetwork.central.jobs.config.SchedulerConfig;
import net.solarnetwork.central.jobs.config.TaskConfig;
import net.solarnetwork.central.scheduler.JobSupport;
import net.solarnetwork.central.scheduler.ManagedJob;

/**
 * Test that jobs, and the tasks they start, complete before other services are
 * stopped, using the settings of the application.
 *
 * @author matt
 * @version 1.0
 */
@Timeout(60)
public class ShutdownOrderTests {

	/** Stands in for a service like the SolarFlux connection. */
	private static class Connection implements DisposableBean {

		private final List<String> published = new CopyOnWriteArrayList<>();
		private final List<String> lost = new CopyOnWriteArrayList<>();
		private volatile boolean closed;

		private void publish(String message) {
			(closed ? lost : published).add(message);
		}

		@Override
		public void destroy() {
			closed = true;
		}
	}

	/** A job that starts a slow task on each iteration. */
	private static class TestJob extends JobSupport {

		private final CountDownLatch started = new CountDownLatch(1);
		private final AtomicInteger submitted = new AtomicInteger();
		private final Connection connection;

		private TestJob(ThreadPoolTaskExecutor executor, Connection connection) {
			super("Test", "Job");
			this.connection = connection;
			setParallelTaskExecutor(executor);
			setMaximumIterations(Integer.MAX_VALUE);
			setSchedule("100");
		}

		@Override
		public void run() {
			executeParallelJob("test");
		}

		@Override
		protected int executeJobTask(AtomicInteger remainingIterations) throws Exception {
			while ( remainingIterations.get() > 0 ) {
				final String message = "task " + submitted.incrementAndGet();
				getParallelTaskExecutor().execute(() -> {
					sleep(500);
					connection.publish(message);
				});
				started.countDown();
				sleep(100);
			}
			return submitted.get();
		}

		private static void sleep(long ms) {
			try {
				Thread.sleep(ms);
			} catch ( InterruptedException e ) {
				Thread.currentThread().interrupt();
			}
		}
	}

	@Configuration(proxyBeanMethods = false)
	@EnableConfigurationProperties
	public static class TestConfig {
	}

	private ApplicationContextRunner runner() {
		return new ApplicationContextRunner()
				.withInitializer(new ConfigDataApplicationContextInitializer())
				.withConfiguration(AutoConfigurations.of(LifecycleAutoConfiguration.class))
				.withPropertyValues("app.scheduler-manager.schedule-delay=0s")
				.withBean(Connection.class, Connection::new)
				.withUserConfiguration(TestConfig.class, TaskConfig.class, SchedulerConfig.class);
	}

	@Test
	public void schedulerStopsBeforeExecutor() {
		runner().withBean(ManagedJob.class, () -> new JobSupport("Test", "Nothing") {

			@Override
			public void run() {
				// nothing
			}
		}).run(ctx -> {
			// @formatter:off
			then(ctx.getBean(ThreadPoolTaskScheduler.class).getPhase())
				.as("Beans in higher phases are stopped first")
				.isGreaterThan(ctx.getBean(ThreadPoolTaskExecutor.class).getPhase())
				;
			then(ctx.getBean(LifecycleProperties.class).getTimeoutPerShutdownPhase())
				.as("Shutdown phase timeout")
				.isEqualTo(Duration.ofMinutes(2))
				;
			// @formatter:on
		});
	}

	@Test
	public void executingWorkCompletesBeforeServicesStop() {
		runner().withBean("testJob", TestJob.class).run(ctx -> {
			// GIVEN
			final TestJob job = ctx.getBean(TestJob.class);
			final Connection connection = ctx.getBean(Connection.class);
			final AtomicInteger late = new AtomicInteger();
			then(job.started.await(10, SECONDS)).as("Job executing").isTrue();

			// something other than a managed job, that becomes due while closing
			var _ = ctx.getBean(ThreadPoolTaskScheduler.class).schedule(late::incrementAndGet,
					Instant.now().plusMillis(300));

			// WHEN
			ctx.getSourceApplicationContext().close();

			// THEN
			// @formatter:off
			then(connection.closed).as("Connection closed").isTrue();
			then(connection.lost).as("Nothing published after connection closed").isEmpty();
			then(connection.published)
				.as("Every task the job started was able to publish")
				.hasSize(job.submitted.get())
				;
			then(late).as("Waiting task discarded").hasValue(0);
			// @formatter:on
		});
	}

}
