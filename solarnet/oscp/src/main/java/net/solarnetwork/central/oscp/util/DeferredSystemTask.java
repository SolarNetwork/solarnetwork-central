/* ==================================================================
 * DeferredTask.java - 19/08/2022 9:27:30 pm
 *
 * Copyright 2022 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.oscp.util;

import static net.solarnetwork.central.oscp.domain.OscpUserEvents.eventForConfiguration;
import static net.solarnetwork.util.ObjectUtils.requireNonNullArgument;
import java.io.IOException;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Executor;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpMethod;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.client.RestClientException;
import net.solarnetwork.central.biz.UserEventAppenderBiz;
import net.solarnetwork.central.domain.LogEventInfo;
import net.solarnetwork.central.domain.UserLongCompositePK;
import net.solarnetwork.central.oscp.dao.ExternalSystemConfigurationDao;
import net.solarnetwork.central.oscp.domain.BaseOscpExternalSystemConfiguration;
import net.solarnetwork.central.oscp.domain.ExternalSystemConfigurationException;
import net.solarnetwork.central.oscp.domain.OscpRole;
import net.solarnetwork.central.oscp.domain.RegistrationStatus;
import net.solarnetwork.central.oscp.http.ExternalSystemClient;

/**
 * Abstract {@link Runnable} to help with OSCP system related task execution.
 *
 * @author matt
 * @version 1.2
 */
public abstract class DeferredSystemTask<C extends BaseOscpExternalSystemConfiguration<C>>
		implements Runnable {

	/** The {@code conditionTimeout} property default value. */
	public static final long DEFAULT_CONDITION_TIMEOUT = 60_000L;

	/** The {@code startDelay} property default value. */
	public static final long DEFAULT_START_DELAY = 1_000L;

	/** The {@code startDelayRandomness} property default value. */
	public static final long DEFAULT_START_DELAY_RANDOMNESS = 1_000L;

	/** The {@code retryDelay} property default value. */
	public static final long DEFAULT_RETRY_DELAY = 5_000L;

	/** The {@code remainingTries} property default value. */
	public static final int DEFAULT_TRIES = 3;

	/** A random number generator to use. */
	private static final SecureRandom RNG;

	static {
		SecureRandom r;
		try {
			r = SecureRandom.getInstance("SHA1PRNG");
		} catch ( NoSuchAlgorithmException e ) {
			r = new SecureRandom();
		}
		RNG = r;
	}

	protected final Logger log = LoggerFactory.getLogger(getClass());

	protected final Future<?> condition;
	protected final String name;
	protected final OscpRole role;
	protected final UserLongCompositePK configId;
	protected final ExternalSystemConfigurationDao<C> dao;
	protected final ExternalSystemClient client;
	protected final @Nullable UserEventAppenderBiz userEventAppenderBiz;
	protected final @Nullable Executor executor;
	protected final @Nullable TaskScheduler taskScheduler;
	protected final @Nullable TransactionTemplate txTemplate;

	private @Nullable List<String> errorTags;
	private @Nullable List<String> successTags;
	private long conditionTimeout = DEFAULT_CONDITION_TIMEOUT;
	private long startDelay = DEFAULT_START_DELAY;
	private long startDelayRandomness = DEFAULT_START_DELAY_RANDOMNESS;
	private long retryDelay = DEFAULT_RETRY_DELAY;
	private int remainingTries = DEFAULT_TRIES;
	private int tries = 0;
	private @Nullable C configuration;
	private @Nullable Map<String, ?> parameters;
	private @Nullable SystemTaskContext<C> context;

	/**
	 * Constructor.
	 *
	 * @param name
	 *        a display name for events and logs
	 * @param condition
	 *        the starting condition, that must complete before the task work
	 *        begins
	 * @param role
	 *        the OSCP role
	 * @param configId
	 *        the system configuration ID
	 * @param dao
	 *        the DAO
	 * @param systemBiz
	 *        the system service
	 * @param userEventAppenderBiz
	 *        the optional user event service
	 * @param executor
	 *        an optional executor, required for re-trying
	 * @param taskScheduler
	 *        an optional task scheduler for delaying retries with
	 * @param txTemplate
	 *        an optional transaction template to run the task in
	 */
	public DeferredSystemTask(String name, Future<?> condition, OscpRole role,
			UserLongCompositePK configId, ExternalSystemConfigurationDao<C> dao,
			ExternalSystemClient systemBiz, @Nullable UserEventAppenderBiz userEventAppenderBiz,
			@Nullable Executor executor, @Nullable TaskScheduler taskScheduler,
			@Nullable TransactionTemplate txTemplate) {
		super();
		this.name = requireNonNullArgument(name, "name");
		this.condition = requireNonNullArgument(condition, "condition");
		this.role = requireNonNullArgument(role, "role");
		this.configId = requireNonNullArgument(configId, "configId");
		this.dao = requireNonNullArgument(dao, "dao");
		this.client = requireNonNullArgument(systemBiz, "systemBiz");
		this.userEventAppenderBiz = userEventAppenderBiz;
		this.executor = executor;
		this.taskScheduler = taskScheduler;
		this.txTemplate = txTemplate;
	}

	/**
	 * Set the remaining tries count.
	 *
	 * @param tries
	 *        the number of tries remaining
	 * @return this instance, for method chaining
	 */
	public DeferredSystemTask<C> withRemainingTries(int tries) {
		this.remainingTries = tries;
		return this;
	}

	/**
	 * Set the condition timeout.
	 *
	 * @param ms
	 *        the millisecond condition timeout, or {@code 0} to wait forever
	 * @return this instance, for method chaining
	 */
	public DeferredSystemTask<C> withConditionTimeout(long ms) {
		this.conditionTimeout = ms;
		return this;
	}

	/**
	 * Set the start delay.
	 *
	 * @param ms
	 *        the millisecond start delay (after the condition completes)
	 * @return this instance, for method chaining
	 */
	public DeferredSystemTask<C> withStartDelay(long ms) {
		this.startDelay = ms;
		return this;
	}

	/**
	 * Set the start delay randomness.
	 *
	 * @param ms
	 *        a maximum random millisecond start delay added to the configured
	 *        {@code startDelay},
	 * @return this instance, for method chaining
	 */
	public DeferredSystemTask<C> withStartDelayRandomness(long ms) {
		this.startDelayRandomness = ms;
		return this;
	}

	/**
	 * Set the retry delay.
	 *
	 * @param ms
	 *        the millisecond retry delay
	 * @return this instance, for method chaining
	 */
	public DeferredSystemTask<C> withRetryDelay(long ms) {
		this.retryDelay = ms;
		return this;
	}

	/**
	 * Set the user event error tags.
	 *
	 * @param errorTags
	 *        the user event tags to use for an error event
	 * @return this instance, for method chaining
	 */
	public DeferredSystemTask<C> withErrorEventTags(List<String> errorTags) {
		this.errorTags = errorTags;
		return this;
	}

	/**
	 * Set the user event success tags.
	 *
	 * @param successTags
	 *        the user event tags to use for a success event
	 * @return this instance, for method chaining
	 */
	public DeferredSystemTask<C> withSuccessEventTags(List<String> successTags) {
		this.successTags = successTags;
		return this;
	}

	/**
	 * Set the parameters.
	 *
	 * @param parameters
	 *        the parameters, provided to the {@link SystemTaskContext} returned
	 *        from {@link #context()}
	 * @return this instance, for method chaining
	 */
	public DeferredSystemTask<C> withParameters(Map<String, ?> parameters) {
		this.parameters = parameters;
		return this;
	}

	@Override
	public final void run() {
		tries++;
		final TransactionTemplate tt = this.txTemplate;
		try {
			log.debug("Waiting for external system ready signal");
			try {
				if ( conditionTimeout > 0 ) {
					condition.get(conditionTimeout, TimeUnit.MILLISECONDS);
				} else {
					condition.get();
				}
				if ( startDelay > 0 || startDelayRandomness > 0 ) {
					long delay = startDelay;
					if ( startDelayRandomness > 0 ) {
						delay += (RNG.nextLong(startDelayRandomness) - startDelayRandomness / 2);
						if ( delay < 0 ) {
							delay = -delay;
						}
					}
					log.debug("[{}] task sleeping for {}ms before start...", name, delay);
					Thread.sleep(delay);
				}
			} catch ( InterruptedException e ) {
				// ignore
			}
			if ( tt != null ) {
				tt.executeWithoutResult(_ -> {
					try {
						doWork();
					} catch ( Exception e ) {
						if ( e instanceof RuntimeException r ) {
							throw r;
						}
						throw new RuntimeException(e);
					}
				});
			} else {
				doWork();
			}
		} catch ( ExternalSystemConfigurationException e ) {
			handleConfigurationError(e);
		} catch ( Exception e ) {
			if ( --remainingTries > 0 && executor != null ) {
				var msg = "[%s] task with %s %s failed; will re-try up to %d more times: %s"
						.formatted(name, role, configId.ident(), remainingTries, e.getMessage());
				log.warn(msg);
				if ( userEventAppenderBiz != null ) {
					LogEventInfo event;
					if ( configuration != null ) {
						event = eventForConfiguration(configuration, errorTags, msg);
					} else {
						event = eventForConfiguration(configId, errorTags, msg);
					}
					userEventAppenderBiz.addEvent(configId.getUserId(), event);
				}
				if ( taskScheduler != null && retryDelay > 0 ) {
					var _ = taskScheduler.schedule(() -> executor.execute(DeferredSystemTask.this),
							Instant.now().plusMillis(tries * retryDelay));
				} else {
					executor.execute(this);
				}
			} else {
				var msg = "[%s] task with %s %s failed; tried %d times: %s".formatted(name, role,
						configId.ident(), tries, e.getMessage());
				if ( (e instanceof RestClientException) || (e instanceof IOException)
						|| (e.getCause() instanceof IOException) ) {
					log.warn(msg);
				} else {
					log.error(msg, e);
				}
				if ( userEventAppenderBiz != null ) {
					LogEventInfo event = eventForConfiguration(configId, errorTags, msg);
					userEventAppenderBiz.addEvent(configId.getUserId(), event);
				}
				try {
					handleLastTryFailed();
				} catch ( RuntimeException e2 ) {
					log.error("[{}] task with {} {} could not handle the failure of its last try: {}",
							name, role, configId.ident(), e2.getMessage(), e2);
				}
			}
		}
	}

	/**
	 * Log a configuration error, and add a user event for it.
	 *
	 * <p>
	 * This is done for any {@link ExternalSystemConfigurationException} that
	 * {@link #doWork()} throws, which also rolls back its transaction. An
	 * implementation that has to save something because of the error can catch
	 * the exception and call this method in place of throwing it.
	 * </p>
	 *
	 * @param e
	 *        the error
	 * @since 1.2
	 */
	protected final void handleConfigurationError(ExternalSystemConfigurationException e) {
		log.warn(e.getMessage());
		if ( userEventAppenderBiz != null ) {
			userEventAppenderBiz.addEvent(e.getConfigId().getUserId(), e.getEvent());
		}
	}

	/**
	 * Handle the failure of the last try to perform the task.
	 *
	 * <p>
	 * This is called after the transaction of the last try was rolled back, so
	 * an implementation must use a transaction of its own. It is not called for
	 * an {@link ExternalSystemConfigurationException}, which is never tried
	 * again. This implementation does nothing.
	 * </p>
	 *
	 * @since 1.2
	 */
	protected void handleLastTryFailed() {
		// extending classes can override
	}

	/**
	 * Perform the task.
	 *
	 * @throws Exception
	 *         if an error occurs
	 */
	protected abstract void doWork() throws Exception;

	/**
	 * Load the configuration entity.
	 *
	 * @param lock
	 *        {@literal true} to lock the configuration in the current
	 *        transaction
	 * @return the configuration
	 * @throws ExternalSystemConfigurationException
	 *         if the configuration is not found
	 */
	protected C configuration(boolean lock) {
		if ( this.configuration != null ) {
			return this.configuration;
		}
		C config = (lock ? dao.getForUpdate(configId) : dao.get(configId));
		if ( config == null ) {
			var msg = "[%s] task with %s %s failed because the configuration does not exist; perhaps it was deleted."
					.formatted(name, role, configId.ident());
			LogEventInfo event = eventForConfiguration(configId, errorTags, "Configuration not found");
			if ( userEventAppenderBiz != null ) {
				userEventAppenderBiz.addEvent(configId.getUserId(), event);
			}
			throw new ExternalSystemConfigurationException(role, configId, event, msg, null);
		}
		this.configuration = config;
		return config;
	}

	/**
	 * Load the configuration entity and verify its registration status is
	 * {@code Registered} and has a supported OSCP version.
	 *
	 * @param lock
	 *        {@literal true} to lock the configuration in the current
	 *        transaction
	 * @param supportedOscpVersions
	 *        if provided, verify the system supports one of the given versions
	 * @return the configuration
	 * @throws ExternalSystemConfigurationException
	 *         if the configuration is not found or does not support a given
	 *         OSCP version
	 */
	protected C registeredConfiguration(boolean lock, Set<String> supportedOscpVersions) {
		return registeredConfiguration(lock, EnumSet.of(RegistrationStatus.Registered),
				supportedOscpVersions);
	}

	/**
	 * Load the configuration entity and verify its registration status and
	 * supported OSCP version.
	 *
	 * @param lock
	 *        {@literal true} to lock the configuration in the current
	 *        transaction
	 * @param supportedStatuses
	 *        the supported registration status
	 * @param supportedOscpVersions
	 *        if provided, verify the system supports one of the given versions
	 * @return the configuration
	 * @throws ExternalSystemConfigurationException
	 *         if the configuration is not found or does not support a given
	 *         OSCP version
	 */
	protected C registeredConfiguration(boolean lock, Set<RegistrationStatus> supportedStatuses,
			Set<String> supportedOscpVersions) {
		C config = configuration(lock);
		if ( !supportedStatuses.contains(config.getRegistrationStatus()) ) {
			String statusList = supportedStatuses.stream().map(Object::toString)
					.collect(Collectors.joining(" or "));
			var msg = "[%s] task with %s %s failed because the registration status is not %s."
					.formatted(name, role, configId.ident(), statusList);
			log.info(msg);
			LogEventInfo event = eventForConfiguration(config, errorTags,
					"Status not %s".formatted(statusList));
			if ( userEventAppenderBiz != null ) {
				userEventAppenderBiz.addEvent(config.getUserId(), event);
			}
			throw new ExternalSystemConfigurationException(role, config, event, msg);
		}
		if ( supportedOscpVersions != null && !supportedOscpVersions.isEmpty() ) {
			context().verifySystemOscpVersion(supportedOscpVersions);
		}
		return config;
	}

	/**
	 * Get the task context.
	 *
	 * @return the context
	 * @throws ExternalSystemConfigurationException
	 *         if the configuration is not found
	 */
	protected SystemTaskContext<C> context() {
		if ( this.context != null ) {
			return context;
		}
		SystemTaskContext<C> ctx = new SystemTaskContext<>(name, role, configuration(true), errorTags,
				successTags, dao, parameters);
		this.context = ctx;
		return ctx;
	}

	/**
	 * Make an HTTP post to the external system.
	 *
	 * @param path
	 *        the URL path
	 * @param body
	 *        the HTTP post body
	 */
	protected void post(String path, Object body) {
		SystemTaskContext<C> ctx = context();
		client.systemExchange(ctx, HttpMethod.POST, () -> ctx.config().customUrlPath(name, path), body);
	}

}
