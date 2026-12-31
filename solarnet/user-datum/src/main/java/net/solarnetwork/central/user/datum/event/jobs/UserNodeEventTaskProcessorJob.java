/* ==================================================================
 * UserNodeEventTaskCleanerJob.java - 8/06/2020 2:23:54 pm
 *
 * Copyright 2020 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.user.datum.event.jobs;

import static java.lang.String.format;
import static net.solarnetwork.util.ObjectUtils.requireNonNullArgument;
import java.io.IOException;
import java.io.Serial;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;
import org.jspecify.annotations.Nullable;
import org.springframework.core.task.AsyncTaskExecutor;
import org.springframework.transaction.support.TransactionTemplate;
import net.solarnetwork.central.RepeatableTaskException;
import net.solarnetwork.central.scheduler.JobSupport;
import net.solarnetwork.central.user.datum.event.biz.UserNodeEventHookService;
import net.solarnetwork.central.user.datum.event.dao.UserNodeEventTaskDao;
import net.solarnetwork.central.user.datum.event.domain.UserNodeEvent;
import net.solarnetwork.central.user.datum.event.domain.UserNodeEventHookConfiguration;
import net.solarnetwork.central.user.datum.event.domain.UserNodeEventTask;
import net.solarnetwork.central.user.datum.event.domain.UserNodeEventTaskState;

/**
 * Job to process queued {@link UserNodeEventTask} entities by passing them to
 * the {@link UserNodeEventHookService} instance they are configured for.
 *
 * @author matt
 * @version 2.1
 */
public class UserNodeEventTaskProcessorJob extends JobSupport {

	/** The default value for the {@code minimumAgeMinutes} property. */
	public static final int DEFAULT_MINIMUM_AGE_MINUTES = 720;

	public static final String DEFAULT_TOPIC = "datum/agg/update";

	/** The default {@code serviceTimeout} property value. */
	public static final long DEFAULT_SERVICE_TIMEOUT = 10000;

	/** The default {@code maximumClaimCount} property value. */
	public static final int DEFAULT_MAX_CLAIM_COUNT = 1000;

	/**
	 * Thrown when the executor did not start a task, most likely because it is
	 * shutting down.
	 */
	private static final class TaskNotStartedException extends RepeatableTaskException {

		@Serial
		private static final long serialVersionUID = -6188417526109327450L;

		private TaskNotStartedException(String msg, Throwable t) {
			super(msg, t);
		}

	}

	private final @Nullable TransactionTemplate transactionTemplate;
	private final UserNodeEventTaskDao taskDao;
	private final List<UserNodeEventHookService> hookServices;
	private String topic = DEFAULT_TOPIC;
	private long serviceTimeout = DEFAULT_SERVICE_TIMEOUT;

	/**
	 * Constructor.
	 *
	 * @param transactionTemplate
	 *        the transaction template to use, or {@code null}
	 * @param taskDao
	 *        the task DAO to use
	 * @param hookServices
	 *        the hook services
	 * @throws IllegalArgumentException
	 *         if {@code eventAdmin} or {@code taskDao} or {@code hookServices}
	 *         are {@code null}
	 */
	public UserNodeEventTaskProcessorJob(TransactionTemplate transactionTemplate,
			UserNodeEventTaskDao taskDao, List<UserNodeEventHookService> hookServices) {
		super("UserNodeEvent", "UserNodeEventTaskProcessor");
		this.transactionTemplate = transactionTemplate;
		this.taskDao = requireNonNullArgument(taskDao, "taskDao");
		this.hookServices = requireNonNullArgument(hookServices, "hookServices");
	}

	private @Nullable UserNodeEventHookService resolveService(@Nullable String serviceId) {
		UserNodeEventHookService result = null;
		if ( serviceId != null ) {
			for ( UserNodeEventHookService service : hookServices ) {
				if ( serviceId.equals(service.getId()) ) {
					result = service;
					break;
				}
			}
		}
		return result;
	}

	@Override
	public void run() {
		executeParallelJob("hook task");
	}

	@Override
	protected int executeJobTask(AtomicInteger remainingIterations) throws Exception {
		int processedCount = 0;
		boolean processed;
		do {
			try {
				if ( transactionTemplate != null ) {
					processed = transactionTemplate.execute(_ -> execute());
				} else {
					processed = execute();
				}
			} catch ( TaskNotStartedException e ) {
				// the task is back in the queue: do not claim any more, as that could be the same task
				log.debug(e.getMessage(), e);
				log.info("{}; returned to queue", e.getMessage());
				remainingIterations.set(0);
				break;
			} catch ( RepeatableTaskException e ) {
				log.debug(e.getMessage(), e);
				log.info("Error processing user node event task; will re-try later: {}", e.getMessage());
				processed = true;
			}
			if ( processed ) {
				remainingIterations.decrementAndGet();
				processedCount++;
			}
		} while ( processed && remainingIterations.get() > 0 );
		return processedCount;
	}

	/**
	 * Execute the hook task as a single transaction.
	 *
	 * <p>
	 * This method is designed to operate within a single transaction, as per
	 * the contract outlined in
	 * {@link UserNodeEventTaskDao#claimQueuedTask(String)}.
	 * </p>
	 *
	 * @return {@literal true} if the task has been processed
	 * @throws RepeatableTaskException
	 *         if the task should be re-tried in the future
	 */
	private boolean execute() {
		final UserNodeEvent event = taskDao.claimQueuedTask(topic);
		if ( event == null ) {
			return false;
		}
		final UserNodeEventTask task = event.getTask();
		if ( task == null ) {
			throw new RuntimeException("User node event has no task: " + event);
		}
		boolean success = false;
		boolean retry = false;
		try {
			final UserNodeEventHookConfiguration config = event.getConfig();
			if ( config == null ) {
				throw new UnsupportedOperationException(
						format("Event %s configuration is not available", event.getId()));
			}
			final String serviceId = config.getServiceIdentifier();
			final UserNodeEventHookService service = resolveService(serviceId);
			if ( service == null ) {
				throw new UnsupportedOperationException(
						format("Service %s is not available", serviceId));
			}
			final AsyncTaskExecutor executor = getParallelTaskExecutor();
			if ( executor != null ) {
				final Future<Boolean> future;
				try {
					future = executor.submit(() -> execute(config, task, service));
				} catch ( RejectedExecutionException e ) {
					throw new TaskNotStartedException(
							format("User node event task %s not accepted", event.getId()), e);
				}
				try {
					success = future.get(serviceTimeout, TimeUnit.MILLISECONDS);
				} catch ( ExecutionException e ) {
					throw e.getCause();
				} catch ( CancellationException e ) {
					// an executor cancels the tasks it has not started when it shuts down
					throw new TaskNotStartedException(
							format("User node event task %s cancelled before it started", event.getId()),
							e);
				}
			} else {
				success = execute(config, task, service);
			}
		} catch ( RepeatableTaskException e ) {
			retry = true;
			throw e;
		} catch ( TimeoutException | InterruptedException | IOException e ) {
			retry = true;
			throw new RepeatableTaskException(
					format("Transient exception handling user node event task %s: %s", event.getId(), e),
					e);
		} catch ( Throwable t ) {
			Throwable root = t;
			while ( root.getCause() != null ) {
				root = root.getCause();
			}
			task.setMessage(root.getMessage());
		} finally {
			if ( !retry ) {
				task.setStatus(UserNodeEventTaskState.Completed);
				task.setSuccess(success);
				task.setCompleted(Instant.now());
				taskDao.taskCompleted(task);
			}
		}
		return true;
	}

	private boolean execute(UserNodeEventHookConfiguration config, UserNodeEventTask task,
			UserNodeEventHookService service) {
		log.debug("Invoking user node event task {} for hook {} with service {}", task.getId(),
				task.getHookId(), service.getId());
		return service.processUserNodeEventHook(config, task);
	}

	/**
	 * Set the event topic to process.
	 *
	 * @param topic
	 *        the topic to set
	 * @throws IllegalArgumentException
	 *         if {@code topic} is {@code null}
	 */
	public void setTopic(String topic) {
		this.topic = requireNonNullArgument(topic, "topic");
	}

	/**
	 * Set the maximum amount of time to wait for a hook service to execute.
	 *
	 * @param serviceTimeout
	 *        the timeout to set, in milliseconds
	 */
	public void setServiceTimeout(long serviceTimeout) {
		if ( serviceTimeout < 0 ) {
			serviceTimeout = 0;
		}
		this.serviceTimeout = serviceTimeout;
	}

}
