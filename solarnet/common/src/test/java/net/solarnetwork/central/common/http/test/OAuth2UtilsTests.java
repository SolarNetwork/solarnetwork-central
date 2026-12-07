/* ==================================================================
 * OAuth2UtilsTests.java - 7/12/2026 1:55:35 pm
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

package net.solarnetwork.central.common.http.test;

import static java.nio.charset.StandardCharsets.UTF_8;
import static net.solarnetwork.central.test.CommonTestUtils.randomString;
import static org.assertj.core.api.BDDAssertions.from;
import static org.assertj.core.api.BDDAssertions.then;
import static org.assertj.core.api.BDDAssertions.thenThrownBy;
import static org.assertj.core.api.InstanceOfAssertFactories.type;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import java.net.URI;
import java.net.URLDecoder;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.http.client.MockClientHttpRequest;
import org.springframework.security.oauth2.client.endpoint.OAuth2ClientCredentialsGrantRequest;
import org.springframework.security.oauth2.client.endpoint.RestClientClientCredentialsTokenResponseClient;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.security.oauth2.core.OAuth2AuthorizationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.endpoint.OAuth2AccessTokenResponse;
import org.springframework.security.oauth2.core.http.converter.OAuth2AccessTokenResponseHttpMessageConverter;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestClient;
import net.solarnetwork.central.common.http.OAuth2Utils;
import net.solarnetwork.central.test.MockRestClient;

/**
 * Test cases for the {@link OAuth2Utils} class.
 *
 * @author matt
 * @version 1.0
 */
public class OAuth2UtilsTests {

	private static final URI TOKEN_URI = URI.create("https://example.com/oauth/token");

	/**
	 * Decode a form body.
	 *
	 * @param body
	 *        the body
	 * @return the decoded parameters
	 */
	public static Map<String, String> formParameters(String body) {
		Map<String, String> result = new LinkedHashMap<>();
		for ( String pair : body.split("&") ) {
			int idx = pair.indexOf('=');
			result.put(URLDecoder.decode(pair.substring(0, idx), UTF_8),
					URLDecoder.decode(pair.substring(idx + 1), UTF_8));
		}
		return result;
	}

	/**
	 * Create a token response body.
	 *
	 * @param tokenValue
	 *        the access token value
	 * @return the body
	 */
	public static Map<String, Object> tokenResponse(String tokenValue) {
		return Map.of("access_token", tokenValue, "token_type", "Bearer", "expires_in", 3600, "scope",
				"a b");
	}

	private static ClientRegistration clientCredentialsRegistration() {
		// @formatter:off
		return ClientRegistration.withRegistrationId(randomString())
				.clientId(randomString())
				.clientSecret(randomString())
				.authorizationGrantType(AuthorizationGrantType.CLIENT_CREDENTIALS)
				.clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_BASIC)
				.scope("a", "b")
				.tokenUri(TOKEN_URI.toString())
				.build();
		// @formatter:on
	}

	private static RestClientClientCredentialsTokenResponseClient clientCredentialsClient(
			RestClient restClient) {
		var client = new RestClientClientCredentialsTokenResponseClient();
		client.setRestClient(restClient);
		return client;
	}

	@Test
	public void tokenRestClient_clientCredentials() {
		// GIVEN
		final String headerValue = randomString();
		// @formatter:off
		final MockRestClient http = MockRestClient.create(RestClient.builder()
				.requestInterceptor((req, body, exec) -> {
					req.getHeaders().add("X-Test", headerValue);
					return exec.execute(req, body);
				}));
		// @formatter:on
		final var client = clientCredentialsClient(OAuth2Utils.tokenRestClient(http.client().mutate()));

		final String tokenValue = randomString();
		http.respondJson(tokenResponse(tokenValue));

		final ClientRegistration reg = clientCredentialsRegistration();

		// WHEN
		OAuth2AccessTokenResponse result = client
				.getTokenResponse(new OAuth2ClientCredentialsGrantRequest(reg));

		// THEN
		final MockClientHttpRequest req = http.request();
		// @formatter:off
		then(req)
			.as("Token request method is POST")
			.returns(HttpMethod.POST, from(HttpRequest::getMethod))
			.as("Token request URI from registration")
			.returns(TOKEN_URI, from(HttpRequest::getURI))
			;
		then(req.getHeaders())
			.as("Form content")
			.satisfies(h -> then(h.getContentType().isCompatibleWith(MediaType.APPLICATION_FORM_URLENCODED))
					.isTrue())
			.as("JSON accepted")
			.returns(MediaType.APPLICATION_JSON.toString(), from(h -> h.getFirst(HttpHeaders.ACCEPT)))
			.as("Client credentials in basic authorization header")
			.satisfies(h -> then(h.getFirst(HttpHeaders.AUTHORIZATION)).startsWith("Basic "))
			.as("Interceptor of the base client applied")
			.returns(headerValue, from(h -> h.getFirst("X-Test")))
			;
		then(formParameters(req.getBodyAsString()))
			.as("Form parameters for client credentials grant")
			.containsExactlyInAnyOrderEntriesOf(Map.of(
					"grant_type", "client_credentials",
					"scope", "a b"))
			;

		then(result.getAccessToken())
			.as("Access token value from response")
			.returns(tokenValue, from(OAuth2AccessToken::getTokenValue))
			.as("Access token type from response")
			.returns(OAuth2AccessToken.TokenType.BEARER, from(OAuth2AccessToken::getTokenType))
			.as("Scopes from response")
			.returns(Set.of("a", "b"), from(OAuth2AccessToken::getScopes))
			.as("Expiry from response")
			.returns(Duration.ofHours(1), from(t -> Duration.between(t.getIssuedAt(), t.getExpiresAt())))
			;
		// @formatter:on
	}

	@Test
	public void tokenRestClient_tokenResponseConverter() {
		// GIVEN
		final String customTokenValue = randomString();
		final var converter = new OAuth2AccessTokenResponseHttpMessageConverter();
		// @formatter:off
		converter.setAccessTokenResponseConverter(_ -> OAuth2AccessTokenResponse
				.withToken(customTokenValue)
				.tokenType(OAuth2AccessToken.TokenType.BEARER)
				.build());
		// @formatter:on

		final MockRestClient http = MockRestClient.create();
		final var client = clientCredentialsClient(
				OAuth2Utils.tokenRestClient(http.client().mutate(), converter));

		http.respondJson(tokenResponse(randomString()));

		// WHEN
		OAuth2AccessTokenResponse result = client.getTokenResponse(
				new OAuth2ClientCredentialsGrantRequest(clientCredentialsRegistration()));

		// THEN
		// @formatter:off
		then(result.getAccessToken())
			.as("Given token response converter used")
			.returns(customTokenValue, from(OAuth2AccessToken::getTokenValue))
			;
		// @formatter:on
	}

	@Test
	public void tokenRestClient_oauthError() {
		// GIVEN
		final MockRestClient http = MockRestClient.create();
		final var client = clientCredentialsClient(OAuth2Utils.tokenRestClient(http.client().mutate()));

		final String errorDescription = randomString();
		http.respond(withStatus(HttpStatus.BAD_REQUEST).contentType(MediaType.APPLICATION_JSON).body("""
				{"error":"invalid_client","error_description":"%s"}""".formatted(errorDescription)));

		// WHEN
		// @formatter:off
		thenThrownBy(() -> client.getTokenResponse(
					new OAuth2ClientCredentialsGrantRequest(clientCredentialsRegistration())))
			.as("OAuth error response thrown as OAuth exception")
			.isInstanceOf(OAuth2AuthorizationException.class)
			.asInstanceOf(type(OAuth2AuthorizationException.class))
			.extracting(OAuth2AuthorizationException::getError)
			.as("Error code from response")
			.returns("invalid_client", from(OAuth2Error::getErrorCode))
			.as("Error description from response")
			.returns(errorDescription, from(OAuth2Error::getDescription))
			;
		// @formatter:on
	}

	@Test
	public void tokenRestClient_serverError() {
		// GIVEN
		final MockRestClient http = MockRestClient.create();
		final var client = clientCredentialsClient(OAuth2Utils.tokenRestClient(http.client().mutate()));

		http.respond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR));

		// WHEN
		// @formatter:off
		thenThrownBy(() -> client.getTokenResponse(
					new OAuth2ClientCredentialsGrantRequest(clientCredentialsRegistration())))
			.as("Server error thrown as OAuth exception")
			.isInstanceOf(OAuth2AuthorizationException.class)
			.satisfies(e -> {
				then(((OAuth2AuthorizationException) e).getError().getErrorCode())
					.as("Invalid token response error code")
					.isEqualTo("invalid_token_response")
					;
			})
			.cause()
			.as("Cause is the client's status exception")
			.isInstanceOf(HttpServerErrorException.InternalServerError.class)
			;
		// @formatter:on
	}

}
