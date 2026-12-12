/* ==================================================================
 * RetryingOAuth2AuthorizedClientManagerTests.java - 12/12/2026 9:14:21 am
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

package net.solarnetwork.central.security.service.test;

import static net.solarnetwork.central.test.CommonTestUtils.randomString;
import static org.assertj.core.api.BDDAssertions.catchThrowable;
import static org.assertj.core.api.BDDAssertions.from;
import static org.assertj.core.api.BDDAssertions.then;
import static org.assertj.core.api.InstanceOfAssertFactories.type;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withBadRequest;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import java.io.IOException;
import java.time.Instant;
import java.util.function.Consumer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.mock.http.client.MockClientHttpRequest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.AuthorizedClientServiceOAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.ClientAuthorizationException;
import org.springframework.security.oauth2.client.InMemoryOAuth2AuthorizedClientService;
import org.springframework.security.oauth2.client.OAuth2AuthorizeRequest;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientProviderBuilder;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
import org.springframework.security.oauth2.client.endpoint.RestClientClientCredentialsTokenResponseClient;
import org.springframework.security.oauth2.client.endpoint.RestClientRefreshTokenTokenResponseClient;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.InMemoryClientRegistrationRepository;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.security.oauth2.core.OAuth2AccessToken.TokenType;
import org.springframework.security.oauth2.core.OAuth2ErrorCodes;
import org.springframework.security.oauth2.core.OAuth2RefreshToken;
import org.springframework.test.web.client.ResponseCreator;
import org.springframework.web.client.RestClient;
import net.solarnetwork.central.common.http.OAuth2Utils;
import net.solarnetwork.central.common.http.PasswordOAuth2AuthorizedClientProvider;
import net.solarnetwork.central.security.service.RetryingOAuth2AuthorizedClientManager;
import net.solarnetwork.central.test.MockRestClient;

/**
 * Test cases for the {@link RetryingOAuth2AuthorizedClientManager} class.
 *
 * <p>
 * The manager is tested with the provider combinations the application
 * configures: the refresh token grant alone, for a token first obtained from an
 * authorization code, and the refresh token grant along with the client
 * credentials or password grants.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
public class RetryingOAuth2AuthorizedClientManagerTests {

	private static final String REFRESH_TOKEN_GRANT = "grant_type=refresh_token";
	private static final String CLIENT_CREDENTIALS_GRANT = "grant_type=client_credentials";
	private static final String PASSWORD_GRANT = "grant_type=password";

	private MockRestClient http;
	private RestClient authRestClient;
	private ClientRegistration registration;
	private Authentication principal;
	private OAuth2AuthorizedClientService clientService;
	private OAuth2AuthorizedClientManager manager;

	@BeforeEach
	public void setup() {
		http = MockRestClient.create();
		authRestClient = OAuth2Utils.tokenRestClient(http.client().mutate());
	}

	private void setupManager(AuthorizationGrantType grantType,
			Consumer<OAuth2AuthorizedClientProviderBuilder> otherProviders) {
		// @formatter:off
		registration = ClientRegistration.withRegistrationId(randomString())
				.tokenUri("https://auth.example.com/oauth2/token")
				.clientId(randomString())
				.clientSecret(randomString())
				.clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_BASIC)
				.authorizationGrantType(grantType)
				.build();
		// @formatter:on
		principal = new UsernamePasswordAuthenticationToken(randomString(), randomString());

		final var repo = new InMemoryClientRegistrationRepository(registration);
		clientService = new InMemoryOAuth2AuthorizedClientService(repo);

		final var providers = OAuth2AuthorizedClientProviderBuilder.builder();
		otherProviders.accept(providers);
		providers.refreshToken(b -> {
			var client = new RestClientRefreshTokenTokenResponseClient();
			client.setRestClient(authRestClient);
			b.accessTokenResponseClient(client);
		});

		final var delegate = new AuthorizedClientServiceOAuth2AuthorizedClientManager(repo,
				clientService);
		delegate.setAuthorizedClientProvider(providers.build());
		delegate.setContextAttributesMapper(OAuth2Utils::principalCredentialsContextAttributes);
		manager = new RetryingOAuth2AuthorizedClientManager(delegate, clientService);
	}

	/**
	 * Setup with only the refresh token grant, so a stored refresh token is the
	 * only way to get a new access token.
	 */
	private void setupRefreshOnlyManager() {
		setupManager(AuthorizationGrantType.CLIENT_CREDENTIALS, _ -> {
		});
	}

	private void setupClientCredentialsManager() {
		setupManager(AuthorizationGrantType.CLIENT_CREDENTIALS, this::clientCredentials);
	}

	private void setupPasswordManager() {
		setupManager(OAuth2Utils.PASSWORD_GRANT_TYPE, providers -> {
			providers.provider(PasswordOAuth2AuthorizedClientProvider.forRestClient(authRestClient));
			clientCredentials(providers);
		});
	}

	private void clientCredentials(OAuth2AuthorizedClientProviderBuilder providers) {
		providers.clientCredentials(b -> {
			var client = new RestClientClientCredentialsTokenResponseClient();
			client.setRestClient(authRestClient);
			b.accessTokenResponseClient(client);
		});
	}

	private OAuth2AuthorizedClient saveExpiredClient() {
		final Instant now = Instant.now();
		final var accessToken = new OAuth2AccessToken(TokenType.BEARER, randomString(),
				now.minusSeconds(600), now.minusSeconds(300));
		final var refreshToken = new OAuth2RefreshToken(randomString(), now.minusSeconds(600));
		final var client = new OAuth2AuthorizedClient(registration, principal.getName(), accessToken,
				refreshToken);
		clientService.saveAuthorizedClient(client, principal);
		return client;
	}

	private OAuth2AuthorizeRequest request() {
		return OAuth2AuthorizeRequest.withClientRegistrationId(registration.getRegistrationId())
				.principal(principal).build();
	}

	private OAuth2AuthorizedClient storedClient() {
		return clientService.loadAuthorizedClient(registration.getRegistrationId(), principal.getName());
	}

	private static String tokenJson(String accessToken) {
		return """
				{"access_token":"%s","token_type":"Bearer","expires_in":300}
				""".formatted(accessToken);
	}

	private static String tokenJson(String accessToken, String refreshToken) {
		return """
				{"access_token":"%s","token_type":"Bearer","expires_in":300,"refresh_token":"%s"}
				""".formatted(accessToken, refreshToken);
	}

	private static ResponseCreator withOAuthError(String errorCode) {
		return withBadRequest().contentType(MediaType.APPLICATION_JSON).body("""
				{"error":"%s"}
				""".formatted(errorCode));
	}

	private static String accessTokenValue(OAuth2AuthorizedClient client) {
		return client.getAccessToken().getTokenValue();
	}

	private static String refreshTokenValue(OAuth2AuthorizedClient client) {
		final OAuth2RefreshToken token = client.getRefreshToken();
		return (token != null ? token.getTokenValue() : null);
	}

	private void thenTokenRequests(String... grants) {
		// @formatter:off
		then(http.requests())
			.as("Token requests made")
			.hasSize(grants.length)
			;
		// @formatter:on
		for ( int i = 0; i < grants.length; i++ ) {
			// @formatter:off
			then(http.request(i))
				.as("Token request %d grant", i + 1)
				.extracting(MockClientHttpRequest::getBodyAsString)
				.asString()
				.contains(grants[i])
				;
			// @formatter:on
		}
	}

	@Test
	public void refreshOnly_ok() {
		// GIVEN
		setupRefreshOnlyManager();
		saveExpiredClient();

		final String newAccessToken = randomString();
		final String newRefreshToken = randomString();
		http.respondJson(tokenJson(newAccessToken, newRefreshToken));

		// WHEN
		final OAuth2AuthorizedClient result = manager.authorize(request());

		// THEN
		thenTokenRequests(REFRESH_TOKEN_GRANT);
		// @formatter:off
		then(result)
			.as("Refreshed client returned")
			.isNotNull()
			.returns(newAccessToken, from(c -> accessTokenValue(c)))
			.returns(newRefreshToken, from(c -> refreshTokenValue(c)))
			;
		then(storedClient())
			.as("Refreshed client stored")
			.isNotNull()
			.returns(newAccessToken, from(c -> accessTokenValue(c)))
			.returns(newRefreshToken, from(c -> refreshTokenValue(c)))
			;
		// @formatter:on
	}

	private void thenFailedRefreshKeepsAuthorizedClient(ResponseCreator response,
			String expectedErrorCode) {
		// GIVEN
		setupRefreshOnlyManager();
		final OAuth2AuthorizedClient expired = saveExpiredClient();
		http.respond(response);

		// WHEN
		final Throwable thrown = catchThrowable(() -> manager.authorize(request()));

		// THEN
		// @formatter:off
		then(storedClient())
			.as("Authorized client kept after failed refresh, so the refresh can be tried again")
			.isNotNull()
			.as("Tokens unchanged")
			.returns(accessTokenValue(expired), from(c -> accessTokenValue(c)))
			.returns(refreshTokenValue(expired), from(c -> refreshTokenValue(c)))
			;
		then(thrown)
			.as("Failed refresh reported to caller")
			.asInstanceOf(type(ClientAuthorizationException.class))
			.returns(registration.getRegistrationId(),
					from(ClientAuthorizationException::getClientRegistrationId))
			.returns(expectedErrorCode, from(e -> e.getError().getErrorCode()))
			;
		// @formatter:on
		thenTokenRequests(REFRESH_TOKEN_GRANT);
	}

	@ParameterizedTest
	@ValueSource(ints = { 401, 403, 429, 500, 502, 503, 504 })
	public void refreshOnly_errorStatus_authorizedClientKept(int status) {
		thenFailedRefreshKeepsAuthorizedClient(withStatus(HttpStatusCode.valueOf(status)),
				"invalid_token_response");
	}

	@Test
	public void refreshOnly_ioError_authorizedClientKept() {
		thenFailedRefreshKeepsAuthorizedClient(withException(new IOException("Connection reset")),
				"invalid_token_response");
	}

	@Test
	public void refreshOnly_errorResponse_authorizedClientKept() {
		thenFailedRefreshKeepsAuthorizedClient(withOAuthError(OAuth2ErrorCodes.INVALID_REQUEST),
				OAuth2ErrorCodes.INVALID_REQUEST);
	}

	@Test
	public void refreshOnly_invalidGrant_authorizedClientRemoved() {
		// GIVEN
		setupRefreshOnlyManager();
		saveExpiredClient();
		http.respond(withOAuthError(OAuth2ErrorCodes.INVALID_GRANT));

		// WHEN
		final Throwable thrown = catchThrowable(() -> manager.authorize(request()));

		// THEN
		// @formatter:off
		then(storedClient())
			.as("Authorized client removed by delegate when refresh token is reported invalid")
			.isNull()
			;
		then(thrown)
			.as("Invalid refresh token reported to caller")
			.asInstanceOf(type(ClientAuthorizationException.class))
			.returns(OAuth2ErrorCodes.INVALID_GRANT, from(e -> e.getError().getErrorCode()))
			;
		// @formatter:on
		thenTokenRequests(REFRESH_TOKEN_GRANT);
	}

	private void thenFailedRefreshRequestsNewToken(ResponseCreator refreshResponse, String grant) {
		// GIVEN
		saveExpiredClient();

		final String newAccessToken = randomString();
		http.respond(refreshResponse).respondJson(tokenJson(newAccessToken));

		// WHEN
		final OAuth2AuthorizedClient result = manager.authorize(request());

		// THEN
		thenTokenRequests(REFRESH_TOKEN_GRANT, grant);
		// @formatter:off
		then(result)
			.as("Newly authorized client returned")
			.isNotNull()
			.returns(newAccessToken, from(c -> accessTokenValue(c)))
			;
		then(storedClient())
			.as("Newly authorized client stored")
			.isNotNull()
			.returns(newAccessToken, from(c -> accessTokenValue(c)))
			.as("Failed refresh token replaced")
			.returns(null, from(c -> refreshTokenValue(c)))
			;
		// @formatter:on
	}

	@ParameterizedTest
	@ValueSource(ints = { 401, 429, 500 })
	public void password_refreshErrorStatus_newTokenRequested(int status) {
		// GIVEN
		setupPasswordManager();

		// WHEN
		thenFailedRefreshRequestsNewToken(withStatus(HttpStatusCode.valueOf(status)), PASSWORD_GRANT);

		// THEN
		// @formatter:off
		then(http.request(1))
			.as("Principal credentials used for password grant")
			.extracting(MockClientHttpRequest::getBodyAsString)
			.asString()
			.contains("username=" + principal.getName())
			.contains("password=" + principal.getCredentials())
			;
		// @formatter:on
	}

	@Test
	public void password_refreshInvalidGrant_newTokenRequested() {
		setupPasswordManager();
		thenFailedRefreshRequestsNewToken(withOAuthError(OAuth2ErrorCodes.INVALID_GRANT),
				PASSWORD_GRANT);
	}

	@Test
	public void password_refreshAndRetryFail_authorizedClientKept() {
		// GIVEN
		setupPasswordManager();
		final OAuth2AuthorizedClient expired = saveExpiredClient();
		http.respond(withStatus(HttpStatus.SERVICE_UNAVAILABLE));

		// WHEN
		final Throwable thrown = catchThrowable(() -> manager.authorize(request()));

		// THEN
		thenTokenRequests(REFRESH_TOKEN_GRANT, PASSWORD_GRANT);
		// @formatter:off
		then(thrown)
			.as("Failed retry reported to caller")
			.isInstanceOf(ClientAuthorizationException.class)
			;
		then(thrown.getSuppressed())
			.as("Failed refresh attached to failed retry")
			.singleElement()
			.isInstanceOf(ClientAuthorizationException.class)
			;
		then(storedClient())
			.as("Authorized client kept")
			.isNotNull()
			.returns(accessTokenValue(expired), from(c -> accessTokenValue(c)))
			.returns(refreshTokenValue(expired), from(c -> refreshTokenValue(c)))
			;
		// @formatter:on
	}

	private void thenFailedClientCredentialsGrantRetried() {
		// GIVEN
		final String newAccessToken = randomString();
		http.respond(withStatus(HttpStatus.SERVICE_UNAVAILABLE)).respondJson(tokenJson(newAccessToken));

		// WHEN
		final OAuth2AuthorizedClient result = manager.authorize(request());

		// THEN
		thenTokenRequests(CLIENT_CREDENTIALS_GRANT, CLIENT_CREDENTIALS_GRANT);
		// @formatter:off
		then(result)
			.as("Authorized client returned from retry")
			.isNotNull()
			.returns(newAccessToken, from(c -> accessTokenValue(c)))
			;
		then(storedClient())
			.as("Authorized client stored")
			.isNotNull()
			.returns(newAccessToken, from(c -> accessTokenValue(c)))
			;
		// @formatter:on
	}

	@Test
	public void clientCredentials_notAuthorized_errorStatus_retried() {
		setupClientCredentialsManager();
		thenFailedClientCredentialsGrantRetried();
	}

	@Test
	public void clientCredentials_expired_errorStatus_retried() {
		// an expired access token is replaced with the client credentials grant, not refreshed
		setupClientCredentialsManager();
		saveExpiredClient();
		thenFailedClientCredentialsGrantRetried();
	}

}
