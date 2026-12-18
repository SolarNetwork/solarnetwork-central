/* ==================================================================
 * JdbcLockingOAuth2AuthorizedClientManager_DbTests.java - 12/12/2026 6:31:47 pm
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

import static net.solarnetwork.central.domain.UserIdentifiableSystem.userIdSystemIdentifier;
import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static net.solarnetwork.central.test.CommonTestUtils.randomString;
import static org.assertj.core.api.BDDAssertions.catchThrowable;
import static org.assertj.core.api.BDDAssertions.from;
import static org.assertj.core.api.BDDAssertions.then;
import static org.assertj.core.api.InstanceOfAssertFactories.type;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withBadRequest;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.PreparedStatementCallback;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.AuthorizedClientServiceOAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.ClientAuthorizationException;
import org.springframework.security.oauth2.client.OAuth2AuthorizeRequest;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientProviderBuilder;
import org.springframework.security.oauth2.client.endpoint.RestClientRefreshTokenTokenResponseClient;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.InMemoryClientRegistrationRepository;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.security.oauth2.core.OAuth2AccessToken.TokenType;
import org.springframework.security.oauth2.core.OAuth2ErrorCodes;
import org.springframework.security.oauth2.core.OAuth2RefreshToken;
import org.springframework.test.context.transaction.TestTransaction;
import org.springframework.transaction.PlatformTransactionManager;
import net.solarnetwork.central.common.http.OAuth2Utils;
import net.solarnetwork.central.security.PrefixedTextEncryptor;
import net.solarnetwork.central.security.jdbc.JdbcLockingOAuth2AuthorizedClientManager;
import net.solarnetwork.central.security.jdbc.JdbcOAuth2AuthorizedClientService;
import net.solarnetwork.central.security.service.RetryingOAuth2AuthorizedClientManager;
import net.solarnetwork.central.test.AbstractJUnit5JdbcDaoTestSupport;
import net.solarnetwork.central.test.MockRestClient;

/**
 * Database test cases for the {@link JdbcLockingOAuth2AuthorizedClientManager}
 * class, where each manager is configured the way an application does for a
 * client that can only be authorized with a stored refresh token.
 *
 * <p>
 * These tests commit their data so it is visible across database connections,
 * and delete it again afterwards.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
public class JdbcLockingOAuth2AuthorizedClientManager_DbTests extends AbstractJUnit5JdbcDaoTestSupport {

	private static final Duration LOCK_TIMEOUT = Duration.ofSeconds(10);

	@Autowired
	private PlatformTransactionManager txManager;

	private PrefixedTextEncryptor encryptor;
	private MockRestClient http;
	private Long userId;
	private ClientRegistration registration;
	private Authentication principal;
	private JdbcOAuth2AuthorizedClientService clientService;

	@BeforeEach
	public void setup() {
		encryptor = PrefixedTextEncryptor.aesTextEncryptor(randomString(), randomString());
		http = MockRestClient.create();
		userId = randomLong();

		// @formatter:off
		registration = ClientRegistration.withRegistrationId(userIdSystemIdentifier(userId, "sntest", 1, 2))
				.tokenUri("https://auth.example.com/oauth2/token")
				.clientId(randomString())
				.clientSecret(randomString())
				.clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_BASIC)
				.authorizationGrantType(AuthorizationGrantType.CLIENT_CREDENTIALS)
				.build();
		// @formatter:on
		principal = new UsernamePasswordAuthenticationToken(randomString(), randomString());

		clientService = new JdbcOAuth2AuthorizedClientService(encryptor, jdbcTemplate,
				new InMemoryClientRegistrationRepository(registration));
	}

	/**
	 * Create a manager with its own client service and providers, like each
	 * application has.
	 */
	private OAuth2AuthorizedClientManager appManager(Duration lockTimeout) {
		final var repo = new InMemoryClientRegistrationRepository(registration);
		final var service = new JdbcOAuth2AuthorizedClientService(encryptor, jdbcTemplate, repo);

		final var authRestClient = OAuth2Utils.tokenRestClient(http.client().mutate());
		final var provider = OAuth2AuthorizedClientProviderBuilder.builder().refreshToken(b -> {
			var client = new RestClientRefreshTokenTokenResponseClient();
			client.setRestClient(authRestClient);
			b.accessTokenResponseClient(client);
		}).build();

		final var manager = new AuthorizedClientServiceOAuth2AuthorizedClientManager(repo, service);
		manager.setAuthorizedClientProvider(provider);

		final var factory = new JdbcLockingOAuth2AuthorizedClientManager.Factory(txManager,
				jdbcTemplate);
		factory.setLockTimeout(lockTimeout);
		return factory.create(new RetryingOAuth2AuthorizedClientManager(manager, service), service);
	}

	/**
	 * End the test transaction and save a user with an expired authorized
	 * client, so they are committed.
	 */
	private OAuth2AuthorizedClient commitExpiredClient() {
		TestTransaction.end();
		setupTestUser(userId);

		final Instant now = Instant.now();
		final var accessToken = new OAuth2AccessToken(TokenType.BEARER, randomString(),
				now.minusSeconds(600), now.minusSeconds(300));
		final var refreshToken = new OAuth2RefreshToken(randomString(), now.minusSeconds(600));
		final var client = new OAuth2AuthorizedClient(registration, principal.getName(), accessToken,
				refreshToken);
		clientService.saveAuthorizedClient(client, principal);
		return client;
	}

	private void deleteCommittedData() {
		if ( TestTransaction.isActive() ) {
			TestTransaction.end();
		}
		jdbcTemplate.update("DELETE FROM solarnet.oauth2_authorized_client WHERE user_id = ?", userId);
		jdbcTemplate.update("DELETE FROM solaruser.user_user WHERE id = ?", userId);
	}

	private OAuth2AuthorizeRequest request() {
		return OAuth2AuthorizeRequest.withClientRegistrationId(registration.getRegistrationId())
				.principal(principal).build();
	}

	private String lockName() {
		return registration.getRegistrationId() + ' ' + principal.getName();
	}

	private OAuth2AuthorizedClient storedClient() {
		return clientService.loadAuthorizedClient(registration.getRegistrationId(), principal.getName());
	}

	private static String tokenJson(String accessToken, String refreshToken) {
		return """
				{"access_token":"%s","token_type":"Bearer","expires_in":300,"refresh_token":"%s"}
				""".formatted(accessToken, refreshToken);
	}

	private static String accessTokenValue(OAuth2AuthorizedClient client) {
		return client.getAccessToken().getTokenValue();
	}

	private static String refreshTokenValue(OAuth2AuthorizedClient client) {
		final OAuth2RefreshToken token = client.getRefreshToken();
		return (token != null ? token.getTokenValue() : null);
	}

	private int countSessionsWaitingForAdvisoryLock() {
		return jdbcTemplate.queryForObject("""
				SELECT COUNT(*)
				FROM pg_locks l
				INNER JOIN pg_database d ON d.oid = l.database
				WHERE d.datname = current_database()
					AND l.locktype = 'advisory'
					AND NOT l.granted
				""", Integer.class);
	}

	private void awaitSessionWaitingForAdvisoryLock() throws InterruptedException {
		final long expire = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
		while ( countSessionsWaitingForAdvisoryLock() < 1 ) {
			then(System.nanoTime()).as("Time to wait for a session waiting for lock").isLessThan(expire);
			Thread.sleep(20);
		}
	}

	@Test
	public void concurrentAuthorize_tokenRequestedOnce() throws Exception {
		final CountDownLatch tokenRequested = new CountDownLatch(1);
		final CountDownLatch tokenRelease = new CountDownLatch(1);
		final ExecutorService executor = Executors.newFixedThreadPool(2);
		try {
			// GIVEN
			commitExpiredClient();

			final OAuth2AuthorizedClientManager app1 = appManager(LOCK_TIMEOUT);
			final OAuth2AuthorizedClientManager app2 = appManager(LOCK_TIMEOUT);

			// hold the token response until released, so the first application
			// stays in its token request, with the lock
			final String newAccessToken = randomString();
			final String newRefreshToken = randomString();
			http.respond(request -> {
				tokenRequested.countDown();
				try {
					if ( !tokenRelease.await(30, TimeUnit.SECONDS) ) {
						throw new IOException("Token response not released");
					}
				} catch ( InterruptedException e ) {
					throw new IOException(e);
				}
				return withSuccess(tokenJson(newAccessToken, newRefreshToken),
						MediaType.APPLICATION_JSON).createResponse(request);
			});

			// WHEN
			final Future<OAuth2AuthorizedClient> future1 = executor
					.submit(() -> app1.authorize(request()));
			then(tokenRequested.await(10, TimeUnit.SECONDS)).as("First application made token request")
					.isTrue();

			final Future<OAuth2AuthorizedClient> future2 = executor
					.submit(() -> app2.authorize(request()));
			awaitSessionWaitingForAdvisoryLock();

			then(future2.isDone()).as("Second application waits while first holds lock").isFalse();

			tokenRelease.countDown();

			final OAuth2AuthorizedClient result1 = future1.get(10, TimeUnit.SECONDS);
			final OAuth2AuthorizedClient result2 = future2.get(10, TimeUnit.SECONDS);

			// THEN
			// @formatter:off
			then(http.requests())
				.as("Token requested once, by first application")
				.hasSize(1)
				;
			then(result1)
				.as("First application given refreshed tokens")
				.isNotNull()
				.returns(newAccessToken, from(c -> accessTokenValue(c)))
				.returns(newRefreshToken, from(c -> refreshTokenValue(c)))
				;
			then(result2)
				.as("Second application given tokens the first application refreshed")
				.isNotNull()
				.returns(newAccessToken, from(c -> accessTokenValue(c)))
				.returns(newRefreshToken, from(c -> refreshTokenValue(c)))
				;
			then(storedClient())
				.as("Refreshed tokens stored")
				.isNotNull()
				.returns(newAccessToken, from(c -> accessTokenValue(c)))
				.returns(newRefreshToken, from(c -> refreshTokenValue(c)))
				;
			// @formatter:on
		} finally {
			tokenRelease.countDown();
			executor.shutdownNow();
			executor.awaitTermination(10, TimeUnit.SECONDS);
			deleteCommittedData();
		}
	}

	@Test
	public void lockTimeout_tokenNotRequested() {
		try {
			// GIVEN
			final OAuth2AuthorizedClient expired = commitExpiredClient();
			final OAuth2AuthorizedClientManager app = appManager(Duration.ofSeconds(1));

			// hold the lock in this thread's transaction
			TestTransaction.start();
			jdbcTemplate.execute(JdbcLockingOAuth2AuthorizedClientManager.DEFAULT_LOCK_SQL,
					(PreparedStatementCallback<Void>) stmt -> {
						stmt.setString(1, lockName());
						stmt.execute();
						return null;
					});

			// WHEN
			final Throwable thrown = catchThrowable(() -> app.authorize(request()));

			// THEN
			// @formatter:off
			then(thrown)
				.as("Lock timeout reported")
				.isInstanceOf(CannotAcquireLockException.class)
				.hasMessageContaining(lockName())
				;
			then(http.requests())
				.as("Token not requested without lock")
				.isEmpty()
				;
			then(storedClient())
				.as("Stored client unchanged")
				.isNotNull()
				.returns(accessTokenValue(expired), from(c -> accessTokenValue(c)))
				.returns(refreshTokenValue(expired), from(c -> refreshTokenValue(c)))
				;
			// @formatter:on
		} finally {
			deleteCommittedData();
		}
	}

	@Test
	public void callerTransactionRolledBack_refreshedTokensKept() {
		try {
			// GIVEN
			commitExpiredClient();
			final OAuth2AuthorizedClientManager app = appManager(LOCK_TIMEOUT);

			final String newAccessToken = randomString();
			final String newRefreshToken = randomString();
			http.respondJson(tokenJson(newAccessToken, newRefreshToken));

			// WHEN
			TestTransaction.start();
			final OAuth2AuthorizedClient result = app.authorize(request());
			TestTransaction.flagForRollback();
			TestTransaction.end();

			// THEN
			// @formatter:off
			then(result)
				.as("Refreshed tokens returned")
				.isNotNull()
				.returns(newAccessToken, from(c -> accessTokenValue(c)))
				;
			then(storedClient())
				.as("Refreshed tokens stored, even though calling transaction rolled back")
				.isNotNull()
				.returns(newAccessToken, from(c -> accessTokenValue(c)))
				.returns(newRefreshToken, from(c -> refreshTokenValue(c)))
				;
			// @formatter:on
		} finally {
			deleteCommittedData();
		}
	}

	@Test
	public void invalidGrant_authorizedClientRemovalKept() {
		try {
			// GIVEN
			commitExpiredClient();
			final OAuth2AuthorizedClientManager app = appManager(Duration.ofSeconds(2));

			http.respond(withBadRequest().contentType(MediaType.APPLICATION_JSON).body("""
					{"error":"invalid_grant"}
					"""));

			// WHEN
			final Throwable thrown = catchThrowable(() -> app.authorize(request()));

			// THEN
			// @formatter:off
			then(thrown)
				.as("Invalid refresh token reported")
				.asInstanceOf(type(ClientAuthorizationException.class))
				.returns(OAuth2ErrorCodes.INVALID_GRANT, from(e -> e.getError().getErrorCode()))
				;
			then(storedClient())
				.as("Removal of authorized client with invalid refresh token committed")
				.isNull()
				;
			then(app.authorize(request()))
				.as("Lock released, so acquired again; no client as not authorized")
				.isNull()
				;
			then(http.requests())
				.as("No more token requests made")
				.hasSize(1)
				;
			// @formatter:on
		} finally {
			deleteCommittedData();
		}
	}

}
