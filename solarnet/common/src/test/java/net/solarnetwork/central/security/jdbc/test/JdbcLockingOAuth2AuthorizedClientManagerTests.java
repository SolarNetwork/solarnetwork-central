/* ==================================================================
 * JdbcLockingOAuth2AuthorizedClientManagerTests.java - 12/12/2026 6:05:33 pm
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

package net.solarnetwork.central.security.jdbc.test;

import static net.solarnetwork.central.test.CommonTestUtils.randomString;
import static org.assertj.core.api.BDDAssertions.and;
import static org.assertj.core.api.BDDAssertions.catchThrowable;
import static org.assertj.core.api.BDDAssertions.from;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import java.sql.PreparedStatement;
import java.time.Duration;
import java.time.Instant;
import java.time.InstantSource;
import java.time.temporal.ChronoUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.dao.QueryTimeoutException;
import org.springframework.jdbc.core.JdbcOperations;
import org.springframework.jdbc.core.PreparedStatementCallback;
import org.springframework.security.oauth2.client.ClientAuthorizationException;
import org.springframework.security.oauth2.client.OAuth2AuthorizeRequest;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.security.oauth2.core.OAuth2AccessToken.TokenType;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2ErrorCodes;
import org.springframework.security.oauth2.core.OAuth2RefreshToken;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.SimpleTransactionStatus;
import net.solarnetwork.central.security.jdbc.JdbcLockingOAuth2AuthorizedClientManager;

/**
 * Test cases for the {@link JdbcLockingOAuth2AuthorizedClientManager} class.
 *
 * @author matt
 * @version 1.0
 */
@SuppressWarnings("static-access")
@ExtendWith(MockitoExtension.class)
public class JdbcLockingOAuth2AuthorizedClientManagerTests {

	private static final String LOCK_SQL = JdbcLockingOAuth2AuthorizedClientManager.DEFAULT_LOCK_SQL;

	@Mock
	private OAuth2AuthorizedClientManager delegate;

	@Mock
	private OAuth2AuthorizedClientService clientService;

	@Mock
	private PlatformTransactionManager txManager;

	@Mock
	private JdbcOperations jdbcOps;

	@Mock
	private PreparedStatement stmt;

	@Captor
	private ArgumentCaptor<TransactionDefinition> txDefinitionCaptor;

	private final Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
	private final TransactionStatus txStatus = new SimpleTransactionStatus();

	private ClientRegistration registration;
	private String principalName;
	private String lockName;
	private JdbcLockingOAuth2AuthorizedClientManager manager;

	@BeforeEach
	public void setup() {
		// @formatter:off
		registration = ClientRegistration.withRegistrationId(randomString())
				.tokenUri("https://auth.example.com/oauth2/token")
				.clientId(randomString())
				.clientSecret(randomString())
				.authorizationGrantType(AuthorizationGrantType.CLIENT_CREDENTIALS)
				.build();
		// @formatter:on
		principalName = randomString();
		lockName = registration.getRegistrationId() + ' ' + principalName;

		manager = createManager(JdbcLockingOAuth2AuthorizedClientManager.DEFAULT_LOCK_TIMEOUT);
	}

	private JdbcLockingOAuth2AuthorizedClientManager createManager(Duration lockTimeout) {
		return new JdbcLockingOAuth2AuthorizedClientManager(delegate, clientService, txManager, jdbcOps,
				InstantSource.fixed(now), LOCK_SQL, lockTimeout,
				JdbcLockingOAuth2AuthorizedClientManager.DEFAULT_CLOCK_SKEW);
	}

	private OAuth2AuthorizedClient client(Instant accessTokenExpiresAt) {
		final var accessToken = new OAuth2AccessToken(TokenType.BEARER, randomString(),
				accessTokenExpiresAt.minusSeconds(300), accessTokenExpiresAt);
		final var refreshToken = new OAuth2RefreshToken(randomString(),
				accessTokenExpiresAt.minusSeconds(300));
		return new OAuth2AuthorizedClient(registration, principalName, accessToken, refreshToken);
	}

	private OAuth2AuthorizeRequest request() {
		return OAuth2AuthorizeRequest.withClientRegistrationId(registration.getRegistrationId())
				.principal(principalName).build();
	}

	private void givenStoredClient(OAuth2AuthorizedClient stored) {
		given(clientService.loadAuthorizedClient(registration.getRegistrationId(), principalName))
				.willReturn(stored);
	}

	private void givenTransaction() {
		given(txManager.getTransaction(any())).willReturn(txStatus);
	}

	@SuppressWarnings("unchecked")
	private void givenLock(String lockSql) {
		given(jdbcOps.execute(eq(lockSql), any(PreparedStatementCallback.class))).willAnswer(
				inv -> inv.getArgument(1, PreparedStatementCallback.class).doInPreparedStatement(stmt));
	}

	private void thenLockedAndDelegated(OAuth2AuthorizeRequest request, int expectedLockTimeoutSecs)
			throws Exception {
		final InOrder order = inOrder(txManager, stmt, delegate);
		then(txManager).should(order).getTransaction(txDefinitionCaptor.capture());
		then(stmt).should(order).setQueryTimeout(expectedLockTimeoutSecs);
		then(stmt).should(order).setString(1, lockName);
		then(stmt).should(order).execute();
		then(delegate).should(order).authorize(request);
		then(txManager).should(order).commit(txStatus);
		then(txManager).should(never()).rollback(any());

		// @formatter:off
		and.then(txDefinitionCaptor.getValue())
			.as("New transaction used, independent of the calling thread")
			.returns(TransactionDefinition.PROPAGATION_REQUIRES_NEW,
					from(TransactionDefinition::getPropagationBehavior))
			.as("Read committed, to see a token stored while waiting for the lock")
			.returns(TransactionDefinition.ISOLATION_READ_COMMITTED,
					from(TransactionDefinition::getIsolationLevel))
			;
		// @formatter:on
	}

	@Test
	public void storedTokenNotExpired_returnedWithoutLock() {
		// GIVEN
		final OAuth2AuthorizedClient stored = client(now.plusSeconds(61));
		givenStoredClient(stored);

		// WHEN
		final OAuth2AuthorizedClient result = manager.authorize(request());

		// THEN
		and.then(result).as("Stored client returned").isSameAs(stored);
		then(txManager).shouldHaveNoInteractions();
		then(jdbcOps).shouldHaveNoInteractions();
		then(delegate).shouldHaveNoInteractions();
	}

	@Test
	public void storedTokenExpired_lockedAndDelegated() throws Exception {
		// GIVEN
		givenStoredClient(client(now.minusSeconds(1)));
		givenTransaction();
		givenLock(LOCK_SQL);

		final OAuth2AuthorizeRequest request = request();
		final OAuth2AuthorizedClient refreshed = client(now.plusSeconds(300));
		given(delegate.authorize(request)).willReturn(refreshed);

		// WHEN
		final OAuth2AuthorizedClient result = manager.authorize(request);

		// THEN
		and.then(result).as("Client from delegate returned").isSameAs(refreshed);
		thenLockedAndDelegated(request, 90);
	}

	@Test
	public void storedTokenExpiresWithinClockSkew_lockedAndDelegated() throws Exception {
		// GIVEN
		givenStoredClient(client(now.plusSeconds(59)));
		givenTransaction();
		givenLock(LOCK_SQL);

		final OAuth2AuthorizeRequest request = request();
		final OAuth2AuthorizedClient refreshed = client(now.plusSeconds(300));
		given(delegate.authorize(request)).willReturn(refreshed);

		// WHEN
		final OAuth2AuthorizedClient result = manager.authorize(request);

		// THEN
		and.then(result).as("Client from delegate returned").isSameAs(refreshed);
		thenLockedAndDelegated(request, 90);
	}

	@Test
	public void storedTokenWithoutExpiration_lockedAndDelegated() throws Exception {
		// GIVEN
		final var accessToken = new OAuth2AccessToken(TokenType.BEARER, randomString(), null, null);
		final var stored = new OAuth2AuthorizedClient(registration, principalName, accessToken);
		givenStoredClient(stored);
		givenTransaction();
		givenLock(LOCK_SQL);

		final OAuth2AuthorizeRequest request = request();
		given(delegate.authorize(request)).willReturn(stored);

		// WHEN
		final OAuth2AuthorizedClient result = manager.authorize(request);

		// THEN
		and.then(result).as("Client from delegate returned").isSameAs(stored);
		thenLockedAndDelegated(request, 90);
	}

	@Test
	public void notStored_lockedAndDelegated() throws Exception {
		// GIVEN
		givenStoredClient(null);
		givenTransaction();
		givenLock(LOCK_SQL);

		final OAuth2AuthorizeRequest request = request();
		final OAuth2AuthorizedClient authorized = client(now.plusSeconds(300));
		given(delegate.authorize(request)).willReturn(authorized);

		// WHEN
		final OAuth2AuthorizedClient result = manager.authorize(request);

		// THEN
		and.then(result).as("Client from delegate returned").isSameAs(authorized);
		thenLockedAndDelegated(request, 90);
	}

	@Test
	public void requestWithAuthorizedClient_lockedAndDelegated() throws Exception {
		// GIVEN
		givenTransaction();
		givenLock(LOCK_SQL);

		final OAuth2AuthorizeRequest request = OAuth2AuthorizeRequest
				.withAuthorizedClient(client(now.plusSeconds(300))).principal(principalName).build();
		final OAuth2AuthorizedClient authorized = client(now.plusSeconds(300));
		given(delegate.authorize(request)).willReturn(authorized);

		// WHEN
		final OAuth2AuthorizedClient result = manager.authorize(request);

		// THEN
		and.then(result).as("Client from delegate returned").isSameAs(authorized);
		then(clientService).shouldHaveNoInteractions();
		thenLockedAndDelegated(request, 90);
	}

	@Test
	public void delegateAuthorizationFailure_committedAndThrown() {
		// GIVEN
		givenStoredClient(client(now.minusSeconds(1)));
		givenTransaction();
		givenLock(LOCK_SQL);

		final OAuth2AuthorizeRequest request = request();
		final var failure = new ClientAuthorizationException(
				new OAuth2Error(OAuth2ErrorCodes.INVALID_GRANT), registration.getRegistrationId());
		given(delegate.authorize(request)).willThrow(failure);

		// WHEN
		final Throwable thrown = catchThrowable(() -> manager.authorize(request));

		// THEN
		and.then(thrown).as("Authorization failure from delegate thrown").isSameAs(failure);
		then(txManager).should().commit(txStatus);
		then(txManager).should(never()).rollback(any());
	}

	@Test
	public void delegateFailure_rolledBack() {
		// GIVEN
		givenStoredClient(client(now.minusSeconds(1)));
		givenTransaction();
		givenLock(LOCK_SQL);

		final OAuth2AuthorizeRequest request = request();
		final var failure = new IllegalStateException("Boom");
		given(delegate.authorize(request)).willThrow(failure);

		// WHEN
		final Throwable thrown = catchThrowable(() -> manager.authorize(request));

		// THEN
		and.then(thrown).as("Failure from delegate thrown").isSameAs(failure);
		then(txManager).should().rollback(txStatus);
		then(txManager).should(never()).commit(any());
	}

	@SuppressWarnings("unchecked")
	@Test
	public void lockNotAcquired_delegateNotInvoked() {
		// GIVEN
		givenStoredClient(client(now.minusSeconds(1)));
		givenTransaction();

		final var failure = new QueryTimeoutException("Timeout");
		given(jdbcOps.execute(eq(LOCK_SQL), any(PreparedStatementCallback.class))).willThrow(failure);

		// WHEN
		final Throwable thrown = catchThrowable(() -> manager.authorize(request()));

		// THEN
		// @formatter:off
		and.then(thrown)
			.as("Lock failure thrown")
			.isInstanceOf(CannotAcquireLockException.class)
			.hasMessageContaining(lockName)
			.hasCause(failure)
			;
		// @formatter:on
		then(delegate).shouldHaveNoInteractions();
		then(txManager).should().rollback(txStatus);
		then(txManager).should(never()).commit(any());
	}

	@Test
	public void noLockTimeout() throws Exception {
		// GIVEN
		manager = createManager(Duration.ZERO);

		givenStoredClient(client(now.minusSeconds(1)));
		givenTransaction();
		givenLock(LOCK_SQL);

		final OAuth2AuthorizeRequest request = request();
		final OAuth2AuthorizedClient refreshed = client(now.plusSeconds(300));
		given(delegate.authorize(request)).willReturn(refreshed);

		// WHEN
		final OAuth2AuthorizedClient result = manager.authorize(request);

		// THEN
		and.then(result).as("Client from delegate returned").isSameAs(refreshed);
		then(stmt).should(never()).setQueryTimeout(anyInt());
		then(stmt).should().setString(1, lockName);
		then(stmt).should().execute();
		then(txManager).should().commit(txStatus);
	}

	@Test
	public void lockTimeoutLessThanOneSecond_oneSecondUsed() throws Exception {
		// GIVEN
		manager = createManager(Duration.ofMillis(500));

		givenStoredClient(client(now.minusSeconds(1)));
		givenTransaction();
		givenLock(LOCK_SQL);

		final OAuth2AuthorizeRequest request = request();
		final OAuth2AuthorizedClient refreshed = client(now.plusSeconds(300));
		given(delegate.authorize(request)).willReturn(refreshed);

		// WHEN
		final OAuth2AuthorizedClient result = manager.authorize(request);

		// THEN
		and.then(result).as("Client from delegate returned").isSameAs(refreshed);
		thenLockedAndDelegated(request, 1);
	}

	@Test
	public void factory_settingsApplied() throws Exception {
		// GIVEN
		final String lockSql = "SELECT test_lock(?)";
		final var factory = new JdbcLockingOAuth2AuthorizedClientManager.Factory(txManager, jdbcOps);
		factory.setClock(InstantSource.fixed(now));
		factory.setLockSql(lockSql);
		factory.setLockTimeout(Duration.ofSeconds(5));
		factory.setClockSkew(Duration.ofSeconds(10));
		manager = factory.create(delegate, clientService);

		// expires outside the configured clock skew, then inside it
		final OAuth2AuthorizedClient stored = client(now.plusSeconds(11));
		final OAuth2AuthorizedClient expiring = client(now.plusSeconds(9));
		given(clientService.loadAuthorizedClient(registration.getRegistrationId(), principalName))
				.willReturn(stored, expiring);
		givenTransaction();
		givenLock(lockSql);

		final OAuth2AuthorizeRequest request = request();
		final OAuth2AuthorizedClient refreshed = client(now.plusSeconds(300));
		given(delegate.authorize(request)).willReturn(refreshed);

		// WHEN
		final OAuth2AuthorizedClient result1 = manager.authorize(request);
		final OAuth2AuthorizedClient result2 = manager.authorize(request);

		// THEN
		and.then(result1).as("Stored client returned when not expired").isSameAs(stored);
		and.then(result2).as("Client from delegate returned when expired").isSameAs(refreshed);
		thenLockedAndDelegated(request, 5);
	}

}
