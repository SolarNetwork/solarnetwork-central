/* ==================================================================
 * DefaultPasswordTokenResponseClientTests.java - 7/12/2026 1:55:35 pm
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
import static net.solarnetwork.central.common.http.test.OAuth2UtilsTests.formParameters;
import static net.solarnetwork.central.common.http.test.OAuth2UtilsTests.tokenResponse;
import static net.solarnetwork.central.test.CommonTestUtils.randomString;
import static org.assertj.core.api.BDDAssertions.from;
import static org.assertj.core.api.BDDAssertions.then;
import static org.assertj.core.api.BDDAssertions.thenThrownBy;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import java.net.URI;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.http.client.MockClientHttpRequest;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.security.oauth2.core.OAuth2AuthorizationException;
import org.springframework.security.oauth2.core.endpoint.OAuth2AccessTokenResponse;
import net.solarnetwork.central.common.http.DefaultPasswordTokenResponseClient;
import net.solarnetwork.central.common.http.OAuth2PasswordGrantRequest;
import net.solarnetwork.central.common.http.OAuth2Utils;
import net.solarnetwork.central.test.MockRestClient;

/**
 * Test cases for the {@link DefaultPasswordTokenResponseClient} class.
 *
 * @author matt
 * @version 1.1
 */
public class DefaultPasswordTokenResponseClientTests {

	private static final URI TOKEN_URI = URI.create("https://example.com/oauth/token");

	private MockRestClient http;
	private DefaultPasswordTokenResponseClient client;
	private ClientRegistration reg;

	@BeforeEach
	public void setup() {
		http = MockRestClient.create();
		client = new DefaultPasswordTokenResponseClient();
		client.setRestClient(OAuth2Utils.tokenRestClient(http.client().mutate()));

		// @formatter:off
		reg = ClientRegistration.withRegistrationId(randomString())
				.clientId(randomString())
				.clientSecret(randomString())
				.authorizationGrantType(OAuth2Utils.PASSWORD_GRANT_TYPE)
				.clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_POST)
				.scope("a", "b")
				.tokenUri(TOKEN_URI.toString())
				.build();
		// @formatter:on
	}

	@Test
	public void getTokenResponse() {
		// GIVEN
		final String username = randomString();
		final String password = randomString();

		final String tokenValue = randomString();
		http.respondJson(tokenResponse(tokenValue));

		// WHEN
		OAuth2AccessTokenResponse result = client
				.getTokenResponse(new OAuth2PasswordGrantRequest(reg, username, password));

		// THEN
		final MockClientHttpRequest req = http.request();
		// @formatter:off
		then(req)
			.as("Token request method is POST")
			.returns(HttpMethod.POST, from(HttpRequest::getMethod))
			.as("Token request URI from registration")
			.returns(TOKEN_URI, from(HttpRequest::getURI))
			;
		then(req.getHeaders().getContentType().isCompatibleWith(MediaType.APPLICATION_FORM_URLENCODED))
			.as("Form content")
			.isTrue()
			;
		then(formParameters(req.getBodyAsString()))
			.as("Form parameters for password grant, with client credentials")
			.containsExactlyInAnyOrderEntriesOf(Map.of(
					"grant_type", "password",
					"username", username,
					"password", password,
					"scope", "a b",
					"client_id", reg.getClientId(),
					"client_secret", reg.getClientSecret()))
			;

		then(result.getAccessToken())
			.as("Access token value from response")
			.returns(tokenValue, from(OAuth2AccessToken::getTokenValue))
			;
		// @formatter:on
	}

	@Test
	public void getTokenResponse_basic() {
		// GIVEN
		reg = ClientRegistration.withClientRegistration(reg)
				.clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_BASIC).build();
		final String username = randomString();
		final String password = randomString();
		http.respondJson(tokenResponse(randomString()));

		// WHEN
		client.getTokenResponse(new OAuth2PasswordGrantRequest(reg, username, password));

		// THEN
		final MockClientHttpRequest req = http.request();
		// @formatter:off
		then(req.getHeaders().getFirst(HttpHeaders.AUTHORIZATION))
			.as("Client credentials in basic authorization header")
			.isEqualTo("Basic " + HttpHeaders.encodeBasicAuth(reg.getClientId(), reg.getClientSecret(), UTF_8))
			;
		then(formParameters(req.getBodyAsString()))
			.as("Form parameters for password grant, without client credentials")
			.containsExactlyInAnyOrderEntriesOf(Map.of(
					"grant_type", "password",
					"username", username,
					"password", password,
					"scope", "a b"))
			;
		// @formatter:on
	}

	@Test
	public void getTokenResponse_publicClient() {
		// GIVEN
		reg = ClientRegistration.withClientRegistration(reg)
				.clientAuthenticationMethod(ClientAuthenticationMethod.NONE).build();
		final String username = randomString();
		final String password = randomString();
		http.respondJson(tokenResponse(randomString()));

		// WHEN
		client.getTokenResponse(new OAuth2PasswordGrantRequest(reg, username, password));

		// THEN
		final MockClientHttpRequest req = http.request();
		// @formatter:off
		then(req.getHeaders().containsHeader(HttpHeaders.AUTHORIZATION))
			.as("No client authentication")
			.isFalse()
			;
		then(formParameters(req.getBodyAsString()))
			.as("Form parameters for password grant, with client ID but not the secret")
			.containsExactlyInAnyOrderEntriesOf(Map.of(
					"grant_type", "password",
					"username", username,
					"password", password,
					"scope", "a b",
					"client_id", reg.getClientId()))
			;
		// @formatter:on
	}

	@Test
	public void getTokenResponse_oauthError() {
		// GIVEN
		http.respond(withStatus(HttpStatus.BAD_REQUEST).contentType(MediaType.APPLICATION_JSON).body("""
				{"error":"invalid_grant"}"""));

		// WHEN
		// @formatter:off
		thenThrownBy(() -> client.getTokenResponse(
					new OAuth2PasswordGrantRequest(reg, randomString(), randomString())))
			.as("OAuth error response thrown as OAuth exception")
			.isInstanceOf(OAuth2AuthorizationException.class)
			.satisfies(e -> {
				then(((OAuth2AuthorizationException) e).getError().getErrorCode())
					.as("Error code from response")
					.isEqualTo("invalid_grant")
					;
			})
			;
		// @formatter:on
	}

}
