/* ==================================================================
 * BaseExternalSystemJob.java - 1/01/2027 2:30:00 pm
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

package net.solarnetwork.central.oscp.jobs;

import static net.solarnetwork.util.ObjectUtils.requireNonNullArgument;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import org.jspecify.annotations.Nullable;
import org.springframework.transaction.support.TransactionTemplate;
import net.solarnetwork.central.domain.UserLongCompositePK;
import net.solarnetwork.central.oscp.dao.ExternalSystemConfigurationDao;
import net.solarnetwork.central.oscp.http.ExternalSystemClient;
import net.solarnetwork.central.scheduler.JobSupport;

/**
 * Base class for jobs that post OSCP messages to external systems.
 *
 * <p>
 * The job claims and processes one task at a time, until none remain or the
 * maximum iteration count is reached. The systems belong to different accounts,
 * so one that fails must not keep the others from being processed: a task that
 * fails is postponed, and the job goes on with the next one. The longer a task
 * is overdue, the longer it is postponed, between the
 * {@link #setMinimumRetryDelay(Duration) minimum} and
 * {@link #setMaximumRetryDelay(Duration) maximum} retry delay.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
public abstract class BaseExternalSystemJob extends JobSupport {

	/** The {@code minimumRetryDelay} property default value. */
	public static final Duration DEFAULT_MINIMUM_RETRY_DELAY = Duration.ofMinutes(1);

	/** The {@code maximumRetryDelay} property default value. */
	public static final Duration DEFAULT_MAXIMUM_RETRY_DELAY = Duration.ofMinutes(10);

	/** The configuration DAO. */
	protected final ExternalSystemConfigurationDao<?> dao;

	/** The client to post messages with. */
	protected final ExternalSystemClient client;

	private @Nullable TransactionTemplate txTemplate;
	private Duration minimumRetryDelay = DEFAULT_MINIMUM_RETRY_DELAY;
	private Duration maximumRetryDelay = DEFAULT_MAXIMUM_RETRY_DELAY;

	/**
	 * Constructor.
	 *
	 * @param id
	 *        the job ID
	 * @param dao
	 *        the DAO to use
	 * @param client
	 *        the client to use
	 * @throws IllegalArgumentException
	 *         if any argument is {@code null}
	 */
	protected BaseExternalSystemJob(String id, ExternalSystemConfigurationDao<?> dao,
			ExternalSystemClient client) {
		super("OSCP", id);
		this.dao = requireNonNullArgument(dao, "dao");
		this.client = requireNonNullArgument(client, "client");
		setMaximumWaitMs(1800000L);
	}

	/**
	 * Set the transaction template to process each task with.
	 *
	 * @param txTemplate
	 *        the template
	 * @throws IllegalArgumentException
	 *         if any argument is {@code null}
	 */
	protected final void setTxTemplate(TransactionTemplate txTemplate) {
		this.txTemplate = requireNonNullArgument(txTemplate, "txTemplate");
	}

	@Override
	public void run() {
		executeParallelJob(getId());
	}

	@Override
	protected int executeJobTask(AtomicInteger remainingIterations) {
		int totalProcessedCount = 0;
		while ( remainingIterations.get() > 0 ) {
			final AtomicReference<@Nullable UserLongCompositePK> claimed = new AtomicReference<>();
			boolean processed = false;
			try {
				processed = inTransaction(() -> processTask(id -> {
					claimed.set(id);
					remainingIterations.decrementAndGet();
				}));
			} catch ( RuntimeException e ) {
				if ( claimed.get() == null ) {
					// not the fault of a task
					throw e;
				}
				log.error("[{}] failed for {}: {}", getId(), claimed.get().ident(), e.toString(), e);
			}
			final UserLongCompositePK id = claimed.get();
			if ( id == null ) {
				// no more tasks
				break;
			}
			if ( processed ) {
				totalProcessedCount += 1;
			} else {
				// the transaction of the task can be rolled back, so this needs its own
				inTransaction(() -> {
					postponeTask(id, minimumRetryDelay, maximumRetryDelay);
					return true;
				});
			}
		}
		return totalProcessedCount;
	}

	private boolean inTransaction(BooleanSupplier action) {
		final TransactionTemplate tt = this.txTemplate;
		if ( tt == null ) {
			return action.getAsBoolean();
		}
		return Boolean.TRUE.equals(tt.execute(_ -> action.getAsBoolean()));
	}

	/**
	 * Claim and process one task.
	 *
	 * @param claimed
	 *        a consumer that must be given the ID of the task that is claimed,
	 *        before it is processed
	 * @return {@code true} if a task was claimed and processed, or
	 *         {@code false} if there is no task or it failed
	 */
	protected abstract boolean processTask(Consumer<UserLongCompositePK> claimed);

	/**
	 * Postpone a task that failed, so that it is not claimed again before that.
	 *
	 * @param id
	 *        the ID of the task, as given to the consumer of
	 *        {@link #processTask(Consumer)}
	 * @param minimumDelay
	 *        the minimum time to postpone it
	 * @param maximumDelay
	 *        the maximum time to postpone it
	 */
	protected abstract void postponeTask(UserLongCompositePK id, Duration minimumDelay,
			Duration maximumDelay);

	private static Duration requirePositive(Duration value, String name) {
		if ( !requireNonNullArgument(value, name).isPositive() ) {
			throw new IllegalArgumentException("The %s must be positive.".formatted(name));
		}
		return value;
	}

	/**
	 * Get the minimum time to postpone a task that failed.
	 *
	 * @return the delay; defaults to {@link #DEFAULT_MINIMUM_RETRY_DELAY}
	 */
	public final Duration getMinimumRetryDelay() {
		return minimumRetryDelay;
	}

	/**
	 * Set the minimum time to postpone a task that failed.
	 *
	 * @param minimumRetryDelay
	 *        the delay to set
	 * @throws IllegalArgumentException
	 *         if the argument is {@code null} or not positive
	 */
	public final void setMinimumRetryDelay(Duration minimumRetryDelay) {
		this.minimumRetryDelay = requirePositive(minimumRetryDelay, "minimumRetryDelay");
	}

	/**
	 * Get the maximum time to postpone a task that failed.
	 *
	 * @return the delay; defaults to {@link #DEFAULT_MAXIMUM_RETRY_DELAY}
	 */
	public final Duration getMaximumRetryDelay() {
		return maximumRetryDelay;
	}

	/**
	 * Set the maximum time to postpone a task that failed.
	 *
	 * @param maximumRetryDelay
	 *        the delay to set
	 * @throws IllegalArgumentException
	 *         if the argument is {@code null} or not positive
	 */
	public final void setMaximumRetryDelay(Duration maximumRetryDelay) {
		this.maximumRetryDelay = requirePositive(maximumRetryDelay, "maximumRetryDelay");
	}

}
