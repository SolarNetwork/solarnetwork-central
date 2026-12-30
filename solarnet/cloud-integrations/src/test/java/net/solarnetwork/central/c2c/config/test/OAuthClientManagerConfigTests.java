/* ==================================================================
 * OAuthClientManagerConfigTests.java - 31/12/2026 2:30:00 pm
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

package net.solarnetwork.central.c2c.config.test;

import static java.nio.charset.StandardCharsets.UTF_8;
import static java.time.Instant.EPOCH;
import static net.solarnetwork.central.c2c.biz.CloudIntegrationService.OAUTH_CLIENT_ID_SETTING;
import static net.solarnetwork.central.c2c.biz.CloudIntegrationService.OAUTH_CLIENT_SECRET_SETTING;
import static net.solarnetwork.central.c2c.biz.CloudIntegrationService.PASSWORD_SETTING;
import static net.solarnetwork.central.c2c.biz.CloudIntegrationService.USERNAME_SETTING;
import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static net.solarnetwork.central.test.CommonTestUtils.randomString;
import static org.assertj.core.api.BDDAssertions.and;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.util.ReflectionTestUtils.setField;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Stream;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.jdbc.core.JdbcOperations;
import org.springframework.security.crypto.encrypt.BytesEncryptor;
import org.springframework.security.crypto.encrypt.Encryptors;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.transaction.PlatformTransactionManager;
import net.solarnetwork.central.biz.UserEventAppenderBiz;
import net.solarnetwork.central.c2c.config.AlsoEnergyConfig;
import net.solarnetwork.central.c2c.config.LocusEnergyConfig;
import net.solarnetwork.central.c2c.dao.CloudIntegrationConfigurationDao;
import net.solarnetwork.central.c2c.domain.CloudIntegrationConfiguration;
import net.solarnetwork.central.c2c.http.OAuth2Utils;
import net.solarnetwork.central.domain.UserLongCompositePK;
import net.solarnetwork.central.security.jdbc.JdbcLockingOAuth2AuthorizedClientManager;
import net.solarnetwork.central.test.MockRestClient;

/**
 * Test cases for the OAuth client managers of cloud integrations that log in
 * with a username and password.
 *
 * @author matt
 * @version 1.0
 */
@SuppressWarnings("static-access")
@ExtendWith(MockitoExtension.class)
public class OAuthClientManagerConfigTests {

	@Mock
	private JdbcOperations jdbcOps;

	@Mock
	private PlatformTransactionManager txManager;

	@Mock
	private CloudIntegrationConfigurationDao integrationDao;

	@Mock
	private BytesEncryptor bytesEncryptor;

	@Mock
	private UserEventAppenderBiz userEventAppenderBiz;

	private final MockRestClient http = MockRestClient.create();

	private static Stream<Named<Function<OAuthClientManagerConfigTests, OAuth2AuthorizedClientManager>>> managers() {
		// @formatter:off
		return Stream.of(
				Named.of("Locus Energy", t -> t.configure(new LocusEnergyConfig())
						.locusEnergyOauthAuthorizedClientManager()),
				Named.of("AlsoEnergy", t -> t.configure(new AlsoEnergyConfig())
						.alsoEnergyOauthAuthorizedClientManager())
				);
		// @formatter:on
	}

	private <T> T configure(T config) {
		setField(config, "restClient", http.client());
		setField(config, "jdbcOperations", jdbcOps);
		setField(config, "integrationConfigurationDao", integrationDao);
		setField(config, "encryptor", Encryptors.noOpText());
		setField(config, "bytesEncryptor", bytesEncryptor);
		setField(config, "oauthLockingClientManagerFactory",
				new JdbcLockingOAuth2AuthorizedClientManager.Factory(txManager, jdbcOps));
		return config;
	}

	private static CloudIntegrationConfiguration integration(UserLongCompositePK id, String clientSecret,
			String password) {
		final var result = new CloudIntegrationConfiguration(id, EPOCH, "Test", "test");
		result.setServiceProps(Map.of(OAUTH_CLIENT_ID_SETTING, "client", OAUTH_CLIENT_SECRET_SETTING,
				clientSecret, USERNAME_SETTING, "user", PASSWORD_SETTING, password));
		return result;
	}

	private String authorize(OAuth2AuthorizedClientManager manager,
			CloudIntegrationConfiguration integration) {
		given(integrationDao.get(integration.getId())).willReturn(integration);
		http.respondJson(
				Map.of("access_token", randomString(), "token_type", "Bearer", "expires_in", 3600));
		OAuth2Utils.addOAuthBearerAuthorization(integration, new HttpHeaders(), manager,
				userEventAppenderBiz, null);
		return http.requests().getLast().getBodyAsString(UTF_8);
	}

	@ParameterizedTest
	@MethodSource("managers")
	public void newCredentialsUsedAtOnce(
			Function<OAuthClientManagerConfigTests, OAuth2AuthorizedClientManager> factory) {
		// GIVEN
		final OAuth2AuthorizedClientManager manager = factory.apply(this);
		final UserLongCompositePK id = new UserLongCompositePK(randomLong(), randomLong());

		// WHEN
		final String before = authorize(manager, integration(id, "secret1", "password1"));
		final String after = authorize(manager, integration(id, "secret2", "password2"));

		// THEN
		// @formatter:off
		and.then(before)
			.as("Logged in with first credentials")
			.contains("client_secret=secret1", "password=password1")
			;
		and.then(after)
			.as("Logged in with changed credentials")
			.contains("client_secret=secret2", "password=password2")
			;
		// @formatter:on
	}

}
