/* ==================================================================
 * UserInstructionsOAuthClientConfigTests.java - 26/12/2026 2:52:00 pm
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

package net.solarnetwork.central.jobs.config.test;

import static java.nio.charset.StandardCharsets.UTF_8;
import static net.solarnetwork.central.common.http.HttpConstants.OAUTH_AUTHENTICATION_METHOD_SETTING;
import static net.solarnetwork.central.common.http.HttpConstants.OAUTH_CLIENT_ID_SETTING;
import static net.solarnetwork.central.common.http.HttpConstants.OAUTH_CLIENT_SECRET_SETTING;
import static net.solarnetwork.central.common.http.HttpConstants.OAUTH_TOKEN_URL_SETTING;
import static net.solarnetwork.central.common.http.HttpConstants.PASSWORD_SETTING;
import static net.solarnetwork.central.common.http.HttpConstants.USERNAME_SETTING;
import static net.solarnetwork.central.common.http.OAuth2Utils.oauthBearerAuthorization;
import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static net.solarnetwork.central.test.CommonTestUtils.randomString;
import static net.solarnetwork.central.user.biz.InstructionsExpressionService.USER_SECRET_TOPIC_ID;
import static net.solarnetwork.central.user.domain.UserNodeInstructionTaskEntity.EXPRESSION_SECRETS_PROP;
import static net.solarnetwork.central.user.domain.UserNodeInstructionTaskEntity.EXPRESSION_SETTINGS_PROP;
import static org.assertj.core.api.BDDAssertions.then;
import static org.assertj.core.api.BDDAssertions.thenThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.util.ReflectionTestUtils.setField;
import java.net.URLDecoder;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Map.Entry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.jdbc.core.JdbcOperations;
import org.springframework.mock.http.client.MockClientHttpRequest;
import org.springframework.security.crypto.encrypt.BytesEncryptor;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.transaction.PlatformTransactionManager;
import net.solarnetwork.central.common.http.OAuth2ClientIdentity;
import net.solarnetwork.central.domain.UserStringStringCompositePK;
import net.solarnetwork.central.jobs.config.UserInstructionsOAuthClientConfig;
import net.solarnetwork.central.security.jdbc.JdbcLockingOAuth2AuthorizedClientManager;
import net.solarnetwork.central.test.MockRestClient;
import net.solarnetwork.central.user.dao.UserNodeInstructionTaskDao;
import net.solarnetwork.central.user.dao.UserSecretAccessDao;
import net.solarnetwork.central.user.domain.UserNodeInstructionTaskEntity;
import net.solarnetwork.central.user.domain.UserSecretEntity;

/**
 * Test cases for the {@link UserInstructionsOAuthClientConfig} class.
 *
 * <p>
 * The tests authorize a task the way the instruction task service does, with
 * the client managers the configuration provides.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@ExtendWith(MockitoExtension.class)
public class UserInstructionsOAuthClientConfigTests {

	private static final String TOKEN_URL = "https://example.com/oauth/token";

	@Mock
	private JdbcOperations jdbcOps;

	@Mock
	private PlatformTransactionManager txManager;

	@Mock
	private UserNodeInstructionTaskDao taskDao;

	@Mock
	private UserSecretAccessDao secretDao;

	@Mock
	private BytesEncryptor encryptor;

	private MockRestClient http;
	private UserInstructionsOAuthClientConfig config;

	@BeforeEach
	public void setup() {
		http = MockRestClient.create();
		config = new UserInstructionsOAuthClientConfig();
		setField(config, "restClient", http.client());
		setField(config, "jdbcOperations", jdbcOps);
		setField(config, "oauthLockingClientManagerFactory",
				new JdbcLockingOAuth2AuthorizedClientManager.Factory(txManager, jdbcOps));
		setField(config, "instructionTaskDao", taskDao);
		setField(config, "userSecretAccessDao", secretDao);
		setField(config, "bytesEncryptor", encryptor);
	}

	/**
	 * Create a task the DAO returns.
	 *
	 * @param settings
	 *        the task settings, other than the token URL
	 * @param secrets
	 *        the task secrets, as setting names with associated secret names
	 * @return the task
	 */
	private UserNodeInstructionTaskEntity task(Map<String, String> settings,
			Map<String, String> secrets) {
		final var task = new UserNodeInstructionTaskEntity(randomLong(), randomLong());
		task.setName(randomString());
		final Map<String, Object> allSettings = new LinkedHashMap<>(settings);
		allSettings.put(OAUTH_TOKEN_URL_SETTING, TOKEN_URL);
		task.setServiceProps(
				Map.of(EXPRESSION_SETTINGS_PROP, allSettings, EXPRESSION_SECRETS_PROP, secrets));
		given(taskDao.serviceConfiguration(eq(task.getId()), any())).willCallRealMethod();
		given(taskDao.get(task.getId())).willReturn(task);
		return task;
	}

	/**
	 * Configure a secret the DAO returns.
	 *
	 * @param task
	 *        the task whose owner has the secret
	 * @param name
	 *        the secret name
	 * @param value
	 *        the decrypted secret value
	 */
	private void secret(UserNodeInstructionTaskEntity task, String name, String value) {
		final var secret = new UserSecretEntity(
				new UserStringStringCompositePK(task.getUserId(), USER_SECRET_TOPIC_ID, name),
				new byte[0]);
		given(secretDao.getUserSecret(task.getUserId(), USER_SECRET_TOPIC_ID, name)).willReturn(secret);
		given(secretDao.decryptSecretValue(secret)).willReturn(value.getBytes(UTF_8));
	}

	private Entry<String, String> authorize(UserNodeInstructionTaskEntity task, boolean simulation) {
		final var provider = config.userInstructionsOauthAuthorizedClientProvider();
		final OAuth2AuthorizedClientManager manager = (simulation
				? config.userInstructionsOauthAuthorizedClientManagerProvider(provider).apply(taskDao)
				: config.userInstructionsOauthAuthorizedClientManager(provider, null));
		final OAuth2ClientIdentity ident = task.oauthClientIdentity();
		return oauthBearerAuthorization(ident.configId(), ident.registrationId(), ident.principal(),
				manager, null);
	}

	private static Map<String, String> formParameters(MockClientHttpRequest req) {
		final Map<String, String> result = new LinkedHashMap<>();
		for ( String pair : req.getBodyAsString().split("&") ) {
			int idx = pair.indexOf('=');
			result.put(URLDecoder.decode(pair.substring(0, idx), UTF_8),
					URLDecoder.decode(pair.substring(idx + 1), UTF_8));
		}
		return result;
	}

	private String respondWithToken() {
		final String token = randomString();
		http.respondJson(Map.of("access_token", token, "token_type", "Bearer", "expires_in", 3600));
		return token;
	}

	@ParameterizedTest
	@ValueSource(booleans = { false, true })
	public void password_settings(boolean simulation) {
		// GIVEN
		final String clientId = randomString();
		final String clientSecret = randomString();
		final String username = randomString();
		final String password = randomString();
		// @formatter:off
		final UserNodeInstructionTaskEntity task = task(Map.of(
				OAUTH_CLIENT_ID_SETTING, clientId,
				OAUTH_CLIENT_SECRET_SETTING, clientSecret,
				USERNAME_SETTING, username,
				PASSWORD_SETTING, password
				), Map.of());
		// @formatter:on
		final String token = respondWithToken();

		// WHEN
		final Entry<String, String> result = authorize(task, simulation);

		// THEN
		final MockClientHttpRequest req = http.request();
		// @formatter:off
		then(req.getURI())
			.as("Token requested from task token URL")
			.hasToString(TOKEN_URL)
			;
		then(req.getHeaders().getFirst(HttpHeaders.AUTHORIZATION))
			.as("Client authenticated with client ID and secret")
			.isEqualTo("Basic " + HttpHeaders.encodeBasicAuth(clientId, clientSecret, UTF_8))
			;
		then(formParameters(req))
			.as("Password grant requested with username and password from settings")
			.containsExactlyInAnyOrderEntriesOf(Map.of(
					"grant_type", "password",
					"username", username,
					"password", password))
			;
		then(result)
			.as("Authorization from token response")
			.isEqualTo(Map.entry("Authorization", "Bearer " + token))
			;
		// @formatter:on
	}

	@ParameterizedTest
	@ValueSource(booleans = { false, true })
	public void password_secrets(boolean simulation) {
		// GIVEN
		final String clientId = randomString();
		final String username = randomString();
		final String password = randomString();
		// @formatter:off
		final UserNodeInstructionTaskEntity task = task(Map.of(
				OAUTH_CLIENT_ID_SETTING, clientId,
				OAUTH_AUTHENTICATION_METHOD_SETTING, "ClientSecretForm"
				), Map.of(
				USERNAME_SETTING, "the-username",
				PASSWORD_SETTING, "the-password",
				OAUTH_CLIENT_SECRET_SETTING, "the-client-secret"
				));
		// @formatter:on
		final String clientSecret = randomString();
		secret(task, "the-username", username);
		secret(task, "the-password", password);
		secret(task, "the-client-secret", clientSecret);
		final String token = respondWithToken();

		// WHEN
		final Entry<String, String> result = authorize(task, simulation);

		// THEN
		// @formatter:off
		then(formParameters(http.request()))
			.as("Password grant requested with values of secrets")
			.containsExactlyInAnyOrderEntriesOf(Map.of(
					"grant_type", "password",
					"username", username,
					"password", password,
					"client_id", clientId,
					"client_secret", clientSecret))
			;
		then(result)
			.as("Authorization from token response")
			.isEqualTo(Map.entry("Authorization", "Bearer " + token))
			;
		// @formatter:on
	}

	@ParameterizedTest
	@ValueSource(booleans = { false, true })
	public void password_publicClient(boolean simulation) {
		// GIVEN
		final String clientId = randomString();
		final String username = randomString();
		final String password = randomString();
		// @formatter:off
		final UserNodeInstructionTaskEntity task = task(Map.of(
				OAUTH_CLIENT_ID_SETTING, clientId,
				OAUTH_AUTHENTICATION_METHOD_SETTING, "None",
				USERNAME_SETTING, username,
				PASSWORD_SETTING, password
				), Map.of());
		// @formatter:on
		respondWithToken();

		// WHEN
		authorize(task, simulation);

		// THEN
		final MockClientHttpRequest req = http.request();
		// @formatter:off
		then(req.getHeaders().containsHeader(HttpHeaders.AUTHORIZATION))
			.as("Client not authenticated")
			.isFalse()
			;
		then(formParameters(req))
			.as("Client ID included so the server knows which client asks")
			.containsExactlyInAnyOrderEntriesOf(Map.of(
					"grant_type", "password",
					"username", username,
					"password", password,
					"client_id", clientId))
			;
		// @formatter:on
	}

	@ParameterizedTest
	@ValueSource(booleans = { false, true })
	public void password_noClientId(boolean simulation) {
		// GIVEN
		final String username = randomString();
		final String password = randomString();
		// @formatter:off
		final UserNodeInstructionTaskEntity task = task(Map.of(
				USERNAME_SETTING, username,
				PASSWORD_SETTING, password
				), Map.of());
		// @formatter:on

		// WHEN
		// @formatter:off
		thenThrownBy(() -> authorize(task, simulation))
			.as("Client ID is required")
			.isInstanceOf(IllegalArgumentException.class)
			.hasMessageContaining("clientId")
			;

		// THEN
		then(http.requests())
			.as("No token requested")
			.isEmpty()
			;
		// @formatter:on
	}

	@ParameterizedTest
	@ValueSource(booleans = { false, true })
	public void clientCredentials(boolean simulation) {
		// GIVEN
		final String clientId = randomString();
		final String clientSecret = randomString();
		// @formatter:off
		final UserNodeInstructionTaskEntity task = task(Map.of(
				OAUTH_CLIENT_ID_SETTING, clientId
				), Map.of(
				OAUTH_CLIENT_SECRET_SETTING, "the-client-secret"
				));
		// @formatter:on
		secret(task, "the-client-secret", clientSecret);
		final String token = respondWithToken();

		// WHEN
		final Entry<String, String> result = authorize(task, simulation);

		// THEN
		final MockClientHttpRequest req = http.request();
		// @formatter:off
		then(req.getHeaders().getFirst(HttpHeaders.AUTHORIZATION))
			.as("Client authenticated with client ID and secret")
			.isEqualTo("Basic " + HttpHeaders.encodeBasicAuth(clientId, clientSecret, UTF_8))
			;
		then(formParameters(req))
			.as("Client credentials grant requested")
			.containsExactlyInAnyOrderEntriesOf(Map.of("grant_type", "client_credentials"))
			;
		then(result)
			.as("Authorization from token response")
			.isEqualTo(Map.entry("Authorization", "Bearer " + token))
			;
		// @formatter:on
	}

}
