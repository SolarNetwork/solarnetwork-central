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
import static org.assertj.core.api.BDDAssertions.and;
import static org.assertj.core.api.BDDAssertions.thenThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.springframework.test.util.ReflectionTestUtils.setField;
import java.net.URLDecoder;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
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
@SuppressWarnings("static-access")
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

	private OAuth2AuthorizedClientManager manager(boolean simulation) {
		final var provider = config.userInstructionsOauthAuthorizedClientProvider();
		return (simulation
				? config.userInstructionsOauthAuthorizedClientManagerProvider(provider).apply(taskDao)
				: config.userInstructionsOauthAuthorizedClientManager(provider));
	}

	private Entry<String, String> authorize(UserNodeInstructionTaskEntity task, boolean simulation) {
		return authorize(task, manager(simulation));
	}

	private Entry<String, String> authorize(UserNodeInstructionTaskEntity task,
			OAuth2AuthorizedClientManager manager) {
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
		and.then(req.getURI())
			.as("Token requested from task token URL")
			.hasToString(TOKEN_URL)
			;
		and.then(req.getHeaders().getFirst(HttpHeaders.AUTHORIZATION))
			.as("Client authenticated with client ID and secret")
			.isEqualTo("Basic " + HttpHeaders.encodeBasicAuth(clientId, clientSecret, UTF_8))
			;
		and.then(formParameters(req))
			.as("Password grant requested with username and password from settings")
			.containsExactlyInAnyOrderEntriesOf(Map.of(
					"grant_type", "password",
					"username", username,
					"password", password))
			;
		and.then(result)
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
		and.then(formParameters(http.request()))
			.as("Password grant requested with values of secrets")
			.containsExactlyInAnyOrderEntriesOf(Map.of(
					"grant_type", "password",
					"username", username,
					"password", password,
					"client_id", clientId,
					"client_secret", clientSecret))
			;
		and.then(result)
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
		and.then(req.getHeaders().containsHeader(HttpHeaders.AUTHORIZATION))
			.as("Client not authenticated")
			.isFalse()
			;
		and.then(formParameters(req))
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
		and.then(http.requests())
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
		and.then(req.getHeaders().getFirst(HttpHeaders.AUTHORIZATION))
			.as("Client authenticated with client ID and secret")
			.isEqualTo("Basic " + HttpHeaders.encodeBasicAuth(clientId, clientSecret, UTF_8))
			;
		and.then(formParameters(req))
			.as("Client credentials grant requested")
			.containsExactlyInAnyOrderEntriesOf(Map.of("grant_type", "client_credentials"))
			;
		and.then(result)
			.as("Authorization from token response")
			.isEqualTo(Map.entry("Authorization", "Bearer " + token))
			;
		// @formatter:on
	}

	private static Map<String, String> passwordSettings(String username, String password) {
		// @formatter:off
		return Map.of(
				OAUTH_TOKEN_URL_SETTING, TOKEN_URL,
				OAUTH_CLIENT_ID_SETTING, "client",
				OAUTH_CLIENT_SECRET_SETTING, "client-secret",
				USERNAME_SETTING, username,
				PASSWORD_SETTING, password);
		// @formatter:on
	}

	@Test
	public void simulation_loginNotSaved() {
		// GIVEN
		final UserNodeInstructionTaskEntity task = task(passwordSettings("user", "password-1"),
				Map.of());
		final String token1 = respondWithToken();
		final String token2 = respondWithToken();

		// WHEN
		final Entry<String, String> result1 = authorize(task, true);

		// same login name, and so the same identity, with another password
		task.setServiceProps(Map.of(EXPRESSION_SETTINGS_PROP, passwordSettings("user", "password-2")));
		final Entry<String, String> result2 = authorize(task, true);

		// THEN
		// @formatter:off
		and.then(List.of(result1.getValue(), result2.getValue()))
			.as("Each simulation logs in")
			.containsExactly("Bearer " + token1, "Bearer " + token2)
			;
		and.then(formParameters(http.requests().getLast()))
			.as("Second simulation used its own password")
			.containsEntry("password", "password-2")
			;
		// @formatter:on
		then(jdbcOps).shouldHaveNoInteractions();
		then(txManager).shouldHaveNoInteractions();
	}

	@Test
	public void simulation_loginReused() {
		// GIVEN
		final UserNodeInstructionTaskEntity task = task(passwordSettings("user", "password-1"),
				Map.of());
		final String token = respondWithToken();
		final OAuth2AuthorizedClientManager manager = manager(true);

		// WHEN
		final Entry<String, String> result1 = authorize(task, manager);
		final Entry<String, String> result2 = authorize(task, manager);

		// THEN
		// @formatter:off
		and.then(List.of(result1.getValue(), result2.getValue()))
			.as("HTTP requests of one simulation share a login")
			.containsExactly("Bearer " + token, "Bearer " + token)
			;
		and.then(http.requests())
			.as("One token requested")
			.hasSize(1)
			;
		// @formatter:on
	}

	@Test
	public void settingsChanged() {
		// GIVEN
		final UserNodeInstructionTaskEntity task = task(passwordSettings("user", "password-1"),
				Map.of());
		respondWithToken();
		final String token = respondWithToken();

		// tasks share one manager, that is used before the settings are changed
		final OAuth2AuthorizedClientManager manager = manager(false);
		authorize(task, manager);

		// the DAO has no saved login, as the task service deletes those of a changed task
		final Map<String, Object> settings = new LinkedHashMap<>(
				passwordSettings("user-2", "password-2"));
		settings.put(OAUTH_TOKEN_URL_SETTING, "https://example.com/another/token");
		settings.put(OAUTH_CLIENT_SECRET_SETTING, "another-secret");
		task.setServiceProps(Map.of(EXPRESSION_SETTINGS_PROP, settings));

		// WHEN
		final Entry<String, String> result = authorize(task, manager);

		// THEN
		final MockClientHttpRequest req = http.requests().getLast();
		// @formatter:off
		and.then(req.getURI())
			.as("Token requested from changed token URL")
			.hasToString("https://example.com/another/token")
			;
		and.then(req.getHeaders().getFirst(HttpHeaders.AUTHORIZATION))
			.as("Client authenticated with changed client secret")
			.isEqualTo("Basic " + HttpHeaders.encodeBasicAuth("client", "another-secret", UTF_8))
			;
		and.then(formParameters(req))
			.as("Changed username and password used")
			.containsExactlyInAnyOrderEntriesOf(Map.of(
					"grant_type", "password",
					"username", "user-2",
					"password", "password-2"))
			;
		and.then(result)
			.as("Authorization from new token response")
			.isEqualTo(Map.entry("Authorization", "Bearer " + token))
			;
		// @formatter:on
	}

}
