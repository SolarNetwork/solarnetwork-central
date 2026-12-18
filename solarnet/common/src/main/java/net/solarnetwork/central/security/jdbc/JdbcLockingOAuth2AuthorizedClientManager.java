/* ==================================================================
 * JdbcLockingOAuth2AuthorizedClientManager.java - 12/12/2026 5:42:10 pm
 *
 * Copyright 2026 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.security.jdbc;

import static net.solarnetwork.util.ObjectUtils.requireNonNullArgument;
import java.time.Duration;
import java.time.Instant;
import java.time.InstantSource;
import java.util.concurrent.atomic.AtomicReference;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcOperations;
import org.springframework.jdbc.core.PreparedStatementCallback;
import org.springframework.security.oauth2.client.OAuth2AuthorizeRequest;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.security.oauth2.core.OAuth2AuthorizationException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionOperations;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * {@link OAuth2AuthorizedClientManager} that holds a database lock while a
 * delegate authorizes a client, so that across all the applications sharing the
 * database only one thread at a time obtains a new access token for a client.
 *
 * <p>
 * The reason for this implementation is that a token service might issue a new
 * refresh token each time one is used, and then reject the old one. If two
 * applications used the same stored refresh token at the same time, one of them
 * would fail and the client could lose its authorization.
 * </p>
 *
 * <p>
 * When the stored authorized client has an access token that has not expired,
 * it is returned without any lock. Otherwise a new read-committed transaction
 * is started, the lock is acquired, and then the delegate is invoked. The
 * delegate is expected to load the stored authorized client itself, so if
 * another thread or application obtained a new access token while this one
 * waited for the lock, that token is returned and no token request is made. The
 * lock is released when the transaction completes, which is also when a newly
 * stored token becomes visible to others.
 * </p>
 *
 * <p>
 * The lock is acquired by executing the configured lock SQL statement with a
 * single string parameter: the lock name, formed from the client registration
 * ID and principal name. The statement must wait until the lock is granted, and
 * the lock must be released when the transaction completes. The
 * {@link #DEFAULT_LOCK_SQL} uses a Postgres transaction-level advisory lock.
 * The lock timeout is applied to the statement as a JDBC query timeout. A
 * thread that fails to acquire the lock does not invoke the delegate, and
 * throws a {@link CannotAcquireLockException}.
 * </p>
 *
 * <p>
 * The transaction is independent of any transaction of the calling thread, so
 * changes made to the stored authorized client are committed even if the
 * calling thread later rolls back. They are also committed when the delegate
 * throws an {@link OAuth2AuthorizationException}, to keep the removal of a
 * stored authorized client whose refresh token is no longer valid. The
 * transaction, and its database connection, are held while the delegate makes
 * any token request, so the HTTP timeouts used for token requests should be
 * within any limit the database enforces on idle transactions.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
public class JdbcLockingOAuth2AuthorizedClientManager implements OAuth2AuthorizedClientManager {

	/**
	 * The default lock SQL, for Postgres.
	 *
	 * <p>
	 * A transaction-level advisory lock is acquired, on a key derived from the
	 * lock name.
	 * </p>
	 */
	public static final String DEFAULT_LOCK_SQL = "SELECT pg_advisory_xact_lock(hashtextextended(?, 0))";

	/** The default lock timeout. */
	public static final Duration DEFAULT_LOCK_TIMEOUT = Duration.ofSeconds(90);

	/**
	 * The default clock skew, matching the default used by the Spring Security
	 * authorized client providers.
	 */
	public static final Duration DEFAULT_CLOCK_SKEW = Duration.ofSeconds(60);

	private static final Logger log = LoggerFactory
			.getLogger(JdbcLockingOAuth2AuthorizedClientManager.class);

	private final OAuth2AuthorizedClientManager delegate;
	private final OAuth2AuthorizedClientService clientService;
	private final TransactionOperations txOps;
	private final JdbcOperations jdbcOps;
	private final InstantSource clock;
	private final String lockSql;
	private final Duration lockTimeout;
	private final Duration clockSkew;

	/**
	 * Constructor.
	 *
	 * <p>
	 * The system clock and the default lock SQL, lock timeout, and clock skew
	 * will be used.
	 * </p>
	 *
	 * @param delegate
	 *        the delegate manager
	 * @param clientService
	 *        the client service the delegate manager uses
	 * @param txManager
	 *        the transaction manager, for the same database connections the
	 *        {@code jdbcOps} and {@code clientService} use
	 * @param jdbcOps
	 *        the JDBC operations to acquire the lock with
	 * @throws IllegalArgumentException
	 *         if any argument is {@code null}
	 */
	public JdbcLockingOAuth2AuthorizedClientManager(OAuth2AuthorizedClientManager delegate,
			OAuth2AuthorizedClientService clientService, PlatformTransactionManager txManager,
			JdbcOperations jdbcOps) {
		this(delegate, clientService, txManager, jdbcOps, InstantSource.system(), DEFAULT_LOCK_SQL,
				DEFAULT_LOCK_TIMEOUT, DEFAULT_CLOCK_SKEW);
	}

	/**
	 * Constructor.
	 *
	 * @param delegate
	 *        the delegate manager
	 * @param clientService
	 *        the client service the delegate manager uses
	 * @param txManager
	 *        the transaction manager, for the same database connections the
	 *        {@code jdbcOps} and {@code clientService} use
	 * @param jdbcOps
	 *        the JDBC operations to acquire the lock with
	 * @param clock
	 *        the clock to use
	 * @param lockSql
	 *        the SQL statement to acquire the lock with, that accepts the lock
	 *        name as a single string parameter, waits until the lock is
	 *        granted, and whose lock is released when the transaction completes
	 * @param lockTimeout
	 *        the maximum time to wait for the lock, applied in whole seconds
	 *        with a minimum of one; zero or less means no limit
	 * @param clockSkew
	 *        how long before its expiration date an access token is treated as
	 *        expired
	 * @throws IllegalArgumentException
	 *         if any argument is {@code null}
	 */
	public JdbcLockingOAuth2AuthorizedClientManager(OAuth2AuthorizedClientManager delegate,
			OAuth2AuthorizedClientService clientService, PlatformTransactionManager txManager,
			JdbcOperations jdbcOps, InstantSource clock, String lockSql, Duration lockTimeout,
			Duration clockSkew) {
		super();
		this.delegate = requireNonNullArgument(delegate, "delegate");
		this.clientService = requireNonNullArgument(clientService, "clientService");
		this.jdbcOps = requireNonNullArgument(jdbcOps, "jdbcOps");
		this.clock = requireNonNullArgument(clock, "clock");
		this.lockSql = requireNonNullArgument(lockSql, "lockSql");
		this.lockTimeout = requireNonNullArgument(lockTimeout, "lockTimeout");
		this.clockSkew = requireNonNullArgument(clockSkew, "clockSkew");

		// use a new transaction, to be independent of the calling thread's own; read
		// committed so a token stored while waiting for the lock is seen afterwards
		final var tx = new TransactionTemplate(requireNonNullArgument(txManager, "txManager"));
		tx.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
		tx.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
		this.txOps = tx;
	}

	@Override
	public @Nullable OAuth2AuthorizedClient authorize(OAuth2AuthorizeRequest authorizeRequest) {
		final String registrationId = authorizeRequest.getClientRegistrationId();
		final String principalName = authorizeRequest.getPrincipal().getName();

		if ( authorizeRequest.getAuthorizedClient() == null ) {
			final OAuth2AuthorizedClient stored = clientService.loadAuthorizedClient(registrationId,
					principalName);
			if ( stored != null && !hasTokenExpired(stored.getAccessToken()) ) {
				// nothing to authorize: no lock needed
				return stored;
			}
		}

		final String lockName = registrationId + ' ' + principalName;
		final var failure = new AtomicReference<OAuth2AuthorizationException>();
		final OAuth2AuthorizedClient result = txOps.execute(_ -> {
			acquireLock(lockName);
			try {
				return delegate.authorize(authorizeRequest);
			} catch ( OAuth2AuthorizationException e ) {
				// let the transaction commit, to keep any change the delegate made to
				// the stored client (such as removing it because no longer valid)
				failure.set(e);
				return null;
			}
		});
		final OAuth2AuthorizationException e = failure.get();
		if ( e != null ) {
			throw e;
		}
		return result;
	}

	private boolean hasTokenExpired(OAuth2AccessToken token) {
		final Instant expiresAt = token.getExpiresAt();
		return (expiresAt == null || clock.instant().isAfter(expiresAt.minus(clockSkew)));
	}

	private void acquireLock(String lockName) {
		final long start = System.nanoTime();
		try {
			jdbcOps.execute(lockSql, (PreparedStatementCallback<@Nullable Void>) stmt -> {
				if ( lockTimeout.isPositive() ) {
					// JDBC timeouts are whole seconds, where 0 means no limit
					stmt.setQueryTimeout(Math.clamp(lockTimeout.toSeconds(), 1, Integer.MAX_VALUE));
				}
				stmt.setString(1, lockName);
				stmt.execute();
				return null;
			});
		} catch ( DataAccessException e ) {
			throw new CannotAcquireLockException(
					"Unable to acquire lock to authorize OAuth client [%s] within %ds: %s"
							.formatted(lockName, lockTimeout.toSeconds(), e.getMessage()),
					e);
		}
		if ( log.isDebugEnabled() ) {
			log.debug("Acquired lock to authorize OAuth client [{}] in {}ms", lockName,
					Duration.ofNanos(System.nanoTime() - start).toMillis());
		}
	}

	/**
	 * A factory for {@link JdbcLockingOAuth2AuthorizedClientManager} instances
	 * that share the same settings.
	 */
	public static class Factory {

		private final PlatformTransactionManager txManager;
		private final JdbcOperations jdbcOps;
		private InstantSource clock = InstantSource.system();
		private String lockSql = DEFAULT_LOCK_SQL;
		private Duration lockTimeout = DEFAULT_LOCK_TIMEOUT;
		private Duration clockSkew = DEFAULT_CLOCK_SKEW;

		/**
		 * Constructor.
		 *
		 * @param txManager
		 *        the transaction manager, for the same database connections the
		 *        {@code jdbcOps} use
		 * @param jdbcOps
		 *        the JDBC operations to acquire locks with
		 * @throws IllegalArgumentException
		 *         if any argument is {@code null}
		 */
		public Factory(PlatformTransactionManager txManager, JdbcOperations jdbcOps) {
			super();
			this.txManager = requireNonNullArgument(txManager, "txManager");
			this.jdbcOps = requireNonNullArgument(jdbcOps, "jdbcOps");
		}

		/**
		 * Create a manager.
		 *
		 * @param delegate
		 *        the delegate manager
		 * @param clientService
		 *        the client service the delegate manager uses; it must use the
		 *        same database connections as this factory's transaction
		 *        manager
		 * @return the new manager
		 * @throws IllegalArgumentException
		 *         if any argument is {@code null}
		 */
		public JdbcLockingOAuth2AuthorizedClientManager create(OAuth2AuthorizedClientManager delegate,
				OAuth2AuthorizedClientService clientService) {
			return new JdbcLockingOAuth2AuthorizedClientManager(delegate, clientService, txManager,
					jdbcOps, clock, lockSql, lockTimeout, clockSkew);
		}

		/**
		 * Get the clock.
		 *
		 * @return the clock; defaults to the system clock
		 */
		public final InstantSource getClock() {
			return clock;
		}

		/**
		 * Set the clock.
		 *
		 * @param clock
		 *        the clock to set
		 * @throws IllegalArgumentException
		 *         if {@code clock} is {@code null}
		 */
		public final void setClock(InstantSource clock) {
			this.clock = requireNonNullArgument(clock, "clock");
		}

		/**
		 * Get the lock SQL.
		 *
		 * @return the SQL; defaults to {@link #DEFAULT_LOCK_SQL}
		 */
		public final String getLockSql() {
			return lockSql;
		}

		/**
		 * Set the lock SQL.
		 *
		 * @param lockSql
		 *        the SQL statement to acquire the lock with, that accepts the
		 *        lock name as a single string parameter, waits until the lock
		 *        is granted, and whose lock is released when the transaction
		 *        completes
		 * @throws IllegalArgumentException
		 *         if {@code lockSql} is {@code null}
		 */
		public final void setLockSql(String lockSql) {
			this.lockSql = requireNonNullArgument(lockSql, "lockSql");
		}

		/**
		 * Get the lock timeout.
		 *
		 * @return the timeout; defaults to {@link #DEFAULT_LOCK_TIMEOUT}
		 */
		public final Duration getLockTimeout() {
			return lockTimeout;
		}

		/**
		 * Set the lock timeout.
		 *
		 * @param lockTimeout
		 *        the maximum time to wait for the lock, applied in whole
		 *        seconds with a minimum of one; zero or less means no limit
		 * @throws IllegalArgumentException
		 *         if {@code lockTimeout} is {@code null}
		 */
		public final void setLockTimeout(Duration lockTimeout) {
			this.lockTimeout = requireNonNullArgument(lockTimeout, "lockTimeout");
		}

		/**
		 * Get the clock skew.
		 *
		 * @return the clock skew; defaults to {@link #DEFAULT_CLOCK_SKEW}
		 */
		public final Duration getClockSkew() {
			return clockSkew;
		}

		/**
		 * Set the clock skew.
		 *
		 * @param clockSkew
		 *        how long before its expiration date an access token is treated
		 *        as expired; this should match the clock skew the delegate's
		 *        authorized client providers use
		 * @throws IllegalArgumentException
		 *         if {@code clockSkew} is {@code null}
		 */
		public final void setClockSkew(Duration clockSkew) {
			this.clockSkew = requireNonNullArgument(clockSkew, "clockSkew");
		}

	}

}
