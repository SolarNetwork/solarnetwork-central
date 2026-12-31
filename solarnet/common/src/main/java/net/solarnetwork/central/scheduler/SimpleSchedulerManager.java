/* ==================================================================
 * SimpleSchedulerManager.java - 7/11/2021 11:19:29 AM
 *
 * Copyright 2021 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.scheduler;

import static net.solarnetwork.central.scheduler.SchedulerUtils.extractExecutionScheduleDescription;
import static net.solarnetwork.util.ObjectUtils.requireNonNullArgument;
import java.time.Duration;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map.Entry;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentNavigableMap;
import java.util.concurrent.ConcurrentSkipListMap;
import java.util.concurrent.Delayed;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.context.ApplicationListener;
import org.springframework.context.event.ContextClosedEvent;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.scheduling.Trigger;
import net.solarnetwork.service.PingTest;
import net.solarnetwork.service.PingTestResult;
import net.solarnetwork.service.ServiceLifecycleObserver;

/**
 * Implementation of {@link SchedulerManager} using a {@link TaskScheduler}.
 *
 * <p>
 * When the application context starts to close, all jobs are unscheduled and
 * any executing jobs are requested to stop, before any other service is
 * stopped.
 * </p>
 *
 * @author matt
 * @version 1.3
 */
public class SimpleSchedulerManager implements SchedulerManager, PingTest, ServiceLifecycleObserver,
		ApplicationContextAware, ApplicationListener<ContextClosedEvent> {

	/**
	 * The {@code pingTestMaximumExecutionMilliseconds} property default value.
	 */
	public static final long DEFAULT_PING_TEST_MAX_EXECUTION = 2000;

	/** The {@code blockedJobMaxSeconds} property default value. */
	public static final long DEFAULT_BLOCKED_JOB_MAX_SECONDS = 1800;

	/**
	 * The {@code scheduleDelay} property default value.
	 * 
	 * @since 1.1
	 */
	public static final Duration DEFAULT_SCHEDULE_DELAY = Duration.ofSeconds(90);

	private static final Logger log = LoggerFactory.getLogger(SimpleSchedulerManager.class);

	private final ConcurrentNavigableMap<JobKey, ScheduledJob> jobs = new ConcurrentSkipListMap<>();
	private final TaskScheduler taskScheduler;
	private long blockedJobMaxSeconds = DEFAULT_BLOCKED_JOB_MAX_SECONDS;
	private long pingTestMaximumExecutionMilliseconds = DEFAULT_PING_TEST_MAX_EXECUTION;
	private Duration scheduleDelay = DEFAULT_SCHEDULE_DELAY;

	private volatile SchedulerStatus status = SchedulerStatus.Starting;

	private @Nullable List<StartupScheduledFuture> startupFutures;
	private @Nullable ApplicationContext applicationContext;

	/**
	 * Constructor.
	 *
	 * @param taskScheduler
	 *        the scheduler
	 * @throws IllegalArgumentException
	 *         if any argument is {@code null}
	 */
	public SimpleSchedulerManager(TaskScheduler taskScheduler) {
		super();
		this.taskScheduler = requireNonNullArgument(taskScheduler, "taskScheduler");
	}

	@Override
	public synchronized void serviceDidStartup() {
		status = SchedulerStatus.Running;
		if ( startupFutures != null ) {
			for ( StartupScheduledFuture f : startupFutures ) {
				f.schedule();
			}
			startupFutures = null;
		}
	}

	@Override
	public void serviceDidShutdown() {
		stopJobs();
	}

	@Override
	public void setApplicationContext(ApplicationContext applicationContext) {
		this.applicationContext = applicationContext;
	}

	@SuppressWarnings("ReferenceEquality")
	@Override
	public void onApplicationEvent(ContextClosedEvent event) {
		// ignore events from child contexts
		if ( event.getApplicationContext() == applicationContext ) {
			stopJobs();
		}
	}

	@Override
	public boolean supportsAsyncExecution() {
		// jobs must be stopped before the context starts to stop other services
		return false;
	}

	/**
	 * Unschedule all jobs, and request any executing jobs to stop.
	 *
	 * <p>
	 * This method does not wait for executing jobs to complete. No more jobs
	 * can be scheduled after calling this method.
	 * </p>
	 *
	 * @since 1.3
	 */
	public synchronized void stopJobs() {
		if ( status == SchedulerStatus.Destroyed ) {
			return;
		}
		status = SchedulerStatus.Destroyed;
		startupFutures = null;
		log.info("Stopping {} scheduled jobs", jobs.size());
		for ( ScheduledJob job : jobs.values() ) {
			try {
				job.requestStop();
				ScheduledFuture<?> f = job.getFuture();
				if ( f != null ) {
					// let the job complete if it is executing
					f.cancel(false);
				}
				if ( job.isExecuting() ) {
					log.info("Requested executing job {} to stop", job.getKey().getDescription());
				}
			} catch ( RuntimeException e ) {
				log.warn("Error stopping job {}: {}", job.getKey().getDescription(), e.toString(), e);
			}
		}
	}

	@Override
	public SchedulerStatus currentStatus() {
		return status;
	}

	@Override
	public void updateStatus(SchedulerStatus desiredStatus) {
		this.status = requireNonNullArgument(desiredStatus, "desiredStatus");
	}

	@Override
	public Collection<JobInfo> allJobInfos() {
		return new ArrayList<>(jobs.values());
	}

	@Override
	public void pauseJob(String groupId, String id) {
		ScheduledJob job = jobs.get(new JobKey(groupId, id));
		if ( job != null ) {
			job.setPaused(true);
		}
	}

	@Override
	public void resumeJob(String groupId, String id) {
		ScheduledJob job = jobs.get(new JobKey(groupId, id));
		if ( job != null ) {
			job.setPaused(false);
		}
	}

	@Override
	public synchronized @Nullable ScheduledFuture<?> scheduleJob(String groupId, String id,
			Runnable task, Trigger trigger) {
		final JobKey key = new JobKey(groupId, id);
		return scheduleJob(key, task, trigger);
	}

	private synchronized @Nullable ScheduledFuture<?> scheduleJob(JobKey key, Runnable task,
			Trigger trigger) {
		if ( this.status == SchedulerStatus.Destroyed ) {
			log.info("Not scheduling job {} because the scheduler is shut down", key.getDescription());
			return null;
		}
		if ( this.status == SchedulerStatus.Starting ) {
			if ( startupFutures == null ) {
				startupFutures = new ArrayList<>();
			}
			StartupScheduledFuture f = new StartupScheduledFuture(key, task, trigger);
			startupFutures.add(f);
			return f;
		}
		final Duration delay = getScheduleDelay();
		if ( delay != null && delay.isPositive() ) {
			log.info("Will schedule job {} after delay of {}", key.getDescription(), delay);
			return taskScheduler.schedule(() -> {
				ScheduledFuture<?> _ = scheduleJobInternal(key, task, trigger);
			}, Instant.now().truncatedTo(ChronoUnit.SECONDS).plus(delay));
		}
		return scheduleJobInternal(key, task, trigger);
	}

	private synchronized @Nullable ScheduledFuture<?> scheduleJobInternal(final JobKey key,
			final Runnable task, final Trigger trigger) {
		if ( status == SchedulerStatus.Destroyed ) {
			// shut down during the schedule delay
			return null;
		}
		try {
			unscheduleJob(key);
			log.info("Scheduling job {} @ {}", key.getDescription(),
					extractExecutionScheduleDescription(trigger));
			ScheduledJob job = new ScheduledJob(key, task, trigger);
			ScheduledFuture<?> f = taskScheduler.schedule(job, trigger);
			job.setFuture(f);
			jobs.put(key, job);
			return f;
		} catch ( Exception e ) {
			log.error("Error scheduling job [{}]: {}", key.getDescription(), e, e);
			throw e;
		}
	}

	private class StartupScheduledFuture extends CompletableFuture<Void>
			implements ScheduledFuture<Void> {

		private final JobKey key;
		private final Runnable task;
		private final Trigger trigger;

		private StartupScheduledFuture(JobKey key, Runnable task, Trigger trigger) {
			super();
			this.key = key;
			this.task = task;
			this.trigger = trigger;
		}

		@Override
		public long getDelay(TimeUnit unit) {
			return 0;
		}

		@Override
		public int compareTo(Delayed o) {
			return 0;
		}

		private void schedule() {
			ScheduledFuture<?> _ = scheduleJob(key, task, trigger);
			complete(null);
		}
	}

	@Override
	public synchronized boolean unscheduleJob(String groupId, String id) {
		final JobKey key = new JobKey(groupId, id);
		return unscheduleJob(key);
	}

	private synchronized boolean unscheduleJob(final JobKey key) {
		ScheduledJob job = jobs.get(key);
		if ( job != null ) {
			log.info("Unscheduling job {}", key.getDescription());
			job.setPaused(true);
			ScheduledFuture<?> f = job.getFuture();
			if ( f != null ) {
				f.cancel(false);
				job.setFuture(null);
			}
		}
		return job != null;
	}

	// PingTest support

	@Override
	public String getPingTestId() {
		return getClass().getName();
	}

	@Override
	public String getPingTestName() {
		return "Job Scheduler";
	}

	@Override
	public long getPingTestMaximumExecutionMilliseconds() {
		return pingTestMaximumExecutionMilliseconds;
	}

	@Override
	public PingTest.Result performPingTest() throws Exception {
		if ( status == SchedulerStatus.Paused ) {
			return new PingTestResult(false, "Scheduler is paused");
		} else if ( status == SchedulerStatus.Destroyed ) {
			return new PingTestResult(false, "Scheduler is shut down");
		}

		int triggerCount = 0;
		final String stateErrorTemplate = "Trigger %s.%s is in the %s state, since %s.";
		for ( Entry<JobKey, ScheduledJob> entry : jobs.entrySet() ) {
			JobKey key = entry.getKey();
			ScheduledJob job = entry.getValue();
			triggerCount += 1;
			JobStatus triggerState = job.getJobStatus();
			Instant lastFireTime = job.getPreviousExecutionTime();
			String sinceTime = (lastFireTime != null ? DateTimeFormatter.ISO_INSTANT.format(lastFireTime)
					: "");
			if ( triggerState == JobStatus.Error ) {
				return new PingTestResult(false, String.format(stateErrorTemplate, key.getGroupId(),
						key.getId(), "ERROR", sinceTime));
			} else if ( lastFireTime != null && job.isExecuting() && (System.currentTimeMillis()
					- lastFireTime.toEpochMilli()) > (blockedJobMaxSeconds * 1000L) ) {
				return new PingTestResult(false, String.format(stateErrorTemplate, key.getGroupId(),
						key.getId(), "BLOCKED", sinceTime));
			}
		}

		String msg = String.format("Scheduler is running as expected; %d triggers configured.",
				triggerCount);
		return new PingTestResult(true, msg);
	}

	public final long getBlockedJobMaxSeconds() {
		return blockedJobMaxSeconds;
	}

	/**
	 * A minimum amount of seconds before a blocked job results in an error.
	 *
	 * @param blockedJobMaxSeconds
	 *        The number of seconds.
	 */
	public final void setBlockedJobMaxSeconds(long blockedJobMaxSeconds) {
		this.blockedJobMaxSeconds = blockedJobMaxSeconds;
	}

	/**
	 * Set the maximum ping test execution time.
	 *
	 * @param pingTestMaximumExecutionMilliseconds
	 *        the maximum execution time, in milliseconds; defaults to
	 *        {@link #DEFAULT_PING_TEST_MAX_EXECUTION}
	 * @since 1.7
	 */
	public final void setPingTestMaximumExecutionMilliseconds(
			long pingTestMaximumExecutionMilliseconds) {
		this.pingTestMaximumExecutionMilliseconds = pingTestMaximumExecutionMilliseconds;
	}

	/**
	 * Get the schedule delay.
	 * 
	 * @return the delay; defaults to {@link #DEFAULT_SCHEDULE_DELAY}
	 */
	public final Duration getScheduleDelay() {
		return scheduleDelay;
	}

	/**
	 * Set the schedule delay.
	 * 
	 * @param scheduleDelay
	 *        the delay to set
	 */
	public final void setScheduleDelay(Duration scheduleDelay) {
		this.scheduleDelay = scheduleDelay;
	}

}
