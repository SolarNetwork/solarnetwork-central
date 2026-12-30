/* ==================================================================
 * UserCloudIntegrationsOAuthWebTests.java - 31/12/2026 9:00:00 am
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

package net.solarnetwork.central.reg.web.test;

import static net.solarnetwork.central.c2c.biz.CloudIntegrationService.AUTHORIZATION_CODE_PARAM;
import static net.solarnetwork.central.c2c.biz.CloudIntegrationService.AUTHORIZATION_STATE_PARAM;
import static net.solarnetwork.central.c2c.biz.CloudIntegrationService.OAUTH_ACCESS_TOKEN_SETTING;
import static net.solarnetwork.central.c2c.biz.CloudIntegrationService.OAUTH_CLIENT_ID_SETTING;
import static net.solarnetwork.central.c2c.biz.CloudIntegrationService.OAUTH_CLIENT_SECRET_SETTING;
import static net.solarnetwork.central.c2c.biz.CloudIntegrationService.OAUTH_REFRESH_TOKEN_SETTING;
import static net.solarnetwork.central.c2c.biz.impl.BaseCloudIntegrationService.OAUTH_ACCESS_TOKEN_SETTING_SPECIFIER;
import static net.solarnetwork.central.c2c.biz.impl.BaseCloudIntegrationService.OAUTH_CLIENT_ID_SETTING_SPECIFIER;
import static net.solarnetwork.central.c2c.biz.impl.BaseCloudIntegrationService.OAUTH_CLIENT_SECRET_SETTING_SPECIFIER;
import static net.solarnetwork.central.c2c.biz.impl.BaseCloudIntegrationService.OAUTH_REFRESH_TOKEN_SETTING_SPECIFIER;
import static net.solarnetwork.central.c2c.config.SolarNetCloudIntegrationsConfiguration.CLOUD_INTEGRATIONS;
import static net.solarnetwork.central.reg.config.WebSecurityConfig.CLOUD_INTEGRATIONS_AUTHORITY;
import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static net.solarnetwork.central.test.CommonTestUtils.randomString;
import static org.assertj.core.api.BDDAssertions.and;
import static org.assertj.core.api.InstanceOfAssertFactories.map;
import static org.hamcrest.Matchers.aMapWithSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.startsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willReturn;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.mock;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.crypto.encrypt.TextEncryptor;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import net.solarnetwork.central.c2c.biz.CloudIntegrationService;
import net.solarnetwork.central.c2c.dao.CloudIntegrationConfigurationDao;
import net.solarnetwork.central.c2c.domain.AuthorizationState;
import net.solarnetwork.central.c2c.domain.CloudIntegrationConfiguration;
import net.solarnetwork.central.domain.UserLongCompositePK;
import net.solarnetwork.central.reg.web.UserCloudIntegrationsOAuthController;
import net.solarnetwork.central.security.AuthenticatedUser;
import net.solarnetwork.central.test.AbstractJUnit5CentralTransactionalTest;

/**
 * Web tests for the last step of the OAuth authorization code flow of cloud
 * integrations, in the web application and in the API, with a mock cloud
 * integration service.
 *
 * @author matt
 * @version 1.0
 * @see UserCloudIntegrationsOAuthController
 * @see net.solarnetwork.central.reg.web.api.v1.UserCloudIntegrationsOAuthController
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles(CLOUD_INTEGRATIONS)
@Import(UserCloudIntegrationsOAuthWebTests.OAuthServiceConfig.class)
@ExtendWith(MockitoExtension.class)
@SuppressWarnings("static-access")
public class UserCloudIntegrationsOAuthWebTests extends AbstractJUnit5CentralTransactionalTest {

	private static final String SERVICE_ID = "test.oauth";

	private static final Set<String> SECURE_SETTINGS = Set.of(OAUTH_CLIENT_SECRET_SETTING,
			OAUTH_ACCESS_TOKEN_SETTING, OAUTH_REFRESH_TOKEN_SETTING);

	/** Configuration of a mock service. */
	@TestConfiguration
	public static class OAuthServiceConfig {

		/**
		 * A service that uses the OAuth authorization code flow.
		 *
		 * @return the service
		 */
		@Bean
		public CloudIntegrationService oauthTestService() {
			final CloudIntegrationService service = mock();
			given(service.getId()).willReturn(SERVICE_ID);
			given(service.getSettingUid()).willReturn(SERVICE_ID);
			given(service.getSettingSpecifiers()).willReturn(List.of(OAUTH_CLIENT_ID_SETTING_SPECIFIER,
					OAUTH_CLIENT_SECRET_SETTING_SPECIFIER, OAUTH_ACCESS_TOKEN_SETTING_SPECIFIER,
					OAUTH_REFRESH_TOKEN_SETTING_SPECIFIER));
			given(service.datumStreamServices()).willReturn(List.of());
			given(service.controlServices()).willReturn(List.of());
			return service;
		}

	}

	@Autowired
	private MockMvc mvc;

	@Autowired
	private CloudIntegrationConfigurationDao integrationDao;

	@Autowired
	@Qualifier("oauthTestService")
	private CloudIntegrationService service;

	@Autowired
	@Qualifier(CLOUD_INTEGRATIONS)
	private TextEncryptor encryptor;

	@Captor
	private ArgumentCaptor<CloudIntegrationConfiguration> integrationCaptor;

	@Captor
	private ArgumentCaptor<Map<String, ?>> parametersCaptor;

	private Long userId;
	private Authentication user;
	private String clientSecret;
	private UserLongCompositePK integrationId;
	private String accessToken;
	private String refreshToken;

	@BeforeEach
	public void setup() {
		userId = randomLong();
		final String email = randomString() + "@localhost";
		setupTestUser(userId, email);
		final var principal = new AuthenticatedUser(
				new User(email, "password",
						AuthorityUtils.createAuthorityList("ROLE_USER", CLOUD_INTEGRATIONS_AUTHORITY)),
				userId, "Tester", false);
		user = new UsernamePasswordAuthenticationToken(principal, "password",
				principal.getAuthorities());

		clientSecret = randomString();
		final var integration = new CloudIntegrationConfiguration(
				UserLongCompositePK.unassignedEntityIdKey(userId), Instant.now(), "Test", SERVICE_ID);
		integration.setModified(integration.getCreated());
		integration.setEnabled(true);
		integration.setServiceProps(Map.of(OAUTH_CLIENT_ID_SETTING, "client",
				OAUTH_CLIENT_SECRET_SETTING, encryptor.encrypt(clientSecret)));
		integrationId = integrationDao.save(integration);

		accessToken = randomString();
		refreshToken = randomString();
		clearInvocations(service);
		willReturn(Map.of(OAUTH_ACCESS_TOKEN_SETTING, accessToken, OAUTH_REFRESH_TOKEN_SETTING,
				refreshToken)).given(service).fetchAccessToken(any(), any(), any());
	}

	private String stateValue() {
		return new AuthorizationState(integrationId.getEntityId(), randomString()).stateValue();
	}

	private void thenTokenFetchedAndSaved(String code, String state) {
		// @formatter:off
		then(service).should().fetchAccessToken(integrationCaptor.capture(), parametersCaptor.capture(),
				any());

		final CloudIntegrationConfiguration integration = integrationCaptor.getValue()
				.copyWithId(integrationId);
		integration.unmaskSensitiveInformation(_ -> SECURE_SETTINGS, encryptor);
		and.then(integration.getServiceProperties())
			.asInstanceOf(map(String.class, Object.class))
			.as("Service can decrypt the client secret, to authenticate with the cloud service")
			.containsEntry(OAUTH_CLIENT_SECRET_SETTING, clientSecret)
			;

		and.then(parametersCaptor.getValue())
			.asInstanceOf(map(String.class, Object.class))
			.as("Authorization code provided to service")
			.containsEntry(AUTHORIZATION_CODE_PARAM, code)
			.as("State provided to service")
			.containsEntry(AUTHORIZATION_STATE_PARAM, state)
			;

		final CloudIntegrationConfiguration saved = integrationDao.get(integrationId);
		saved.unmaskSensitiveInformation(_ -> SECURE_SETTINGS, encryptor);
		and.then(saved.getServiceProperties())
			.asInstanceOf(map(String.class, Object.class))
			.as("Tokens saved in integration, and client secret kept")
			.containsOnly(
				Map.entry(OAUTH_CLIENT_ID_SETTING, "client"),
				Map.entry(OAUTH_CLIENT_SECRET_SETTING, clientSecret),
				Map.entry(OAUTH_ACCESS_TOKEN_SETTING, accessToken),
				Map.entry(OAUTH_REFRESH_TOKEN_SETTING, refreshToken))
			;

		and.then(jdbcTemplate.queryForList("""
				SELECT client_registration_id, principal_name
				FROM solarnet.oauth2_authorized_client
				WHERE user_id = ?
				""", userId))
			.as("Tokens saved for the integration, to refresh them later")
			.containsExactly(Map.of(
				"client_registration_id", saved.systemIdentifier(),
				"principal_name", "client"))
			;
		// @formatter:on
	}

	@Test
	public void page_authCode() throws Exception {
		// GIVEN
		final String code = randomString();
		final String state = stateValue();

		// WHEN
		// @formatter:off
		mvc.perform(get("/u/sec/c2c/oauth/integrations/auth-code")
				.queryParam("code", code)
				.queryParam("state", state)
				.with(authentication(user)))
			.andExpect(status().is3xxRedirection())
			.andExpect(redirectedUrl("/u/sec/c2c/oauth?integrationId=" + integrationId.getEntityId()))
			;
		// @formatter:on

		// THEN
		thenTokenFetchedAndSaved(code, state);
	}

	@Test
	public void api_authToken() throws Exception {
		// GIVEN
		final String code = randomString();
		final String state = stateValue();

		// WHEN
		// @formatter:off
		final String response = mvc.perform(
					post("/api/v1/sec/user/c2c/oauth/integrations/{id}/auth-token",
							integrationId.getEntityId())
				.queryParam("code", code)
				.queryParam("state", state)
				.with(authentication(user))
				.with(csrf()))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.success", is(true)))
			.andExpect(jsonPath("$.data", aMapWithSize(2)))
			.andExpect(jsonPath("$.data." + OAUTH_ACCESS_TOKEN_SETTING, startsWith("{SSHA-256}")))
			.andExpect(jsonPath("$.data." + OAUTH_REFRESH_TOKEN_SETTING, startsWith("{SSHA-256}")))
			.andReturn().getResponse().getContentAsString()
			;

		// THEN
		and.then(response)
			.as("Tokens and client secret not given")
			.doesNotContain(accessToken, refreshToken, clientSecret)
			;
		// @formatter:on

		thenTokenFetchedAndSaved(code, state);
	}

}
