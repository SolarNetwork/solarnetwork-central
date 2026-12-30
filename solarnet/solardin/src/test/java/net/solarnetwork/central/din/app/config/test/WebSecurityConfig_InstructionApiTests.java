/* ==================================================================
 * WebSecurityConfig_InstructionApiTests.java - 30/12/2026 5:10:00 pm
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

package net.solarnetwork.central.din.app.config.test;

import static net.solarnetwork.central.common.config.SolarNetCommonConfiguration.CACHING;
import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static net.solarnetwork.central.test.CommonTestUtils.randomString;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.jdbc.core.JdbcOperations;
import org.springframework.security.authentication.AuthenticationEventPublisher;
import org.springframework.security.authentication.DefaultAuthenticationEventPublisher;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.authentication.Http403ForbiddenEntryPoint;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import net.solarnetwork.central.din.app.config.WebSecurityConfig;
import net.solarnetwork.central.inin.dao.EndpointConfigurationDao;
import net.solarnetwork.central.inin.security.AuthenticatedEndpointCredentials;
import net.solarnetwork.central.inin.security.CredentialAuthorizationDao;
import net.solarnetwork.central.inin.security.EndpointUserDetails;
import net.solarnetwork.central.inin.security.JwtScopeGrantedAuthoritiesConverter;
import net.solarnetwork.central.inin.security.SecurityUtils;

/**
 * Test cases for the instruction API security rules of the
 * {@link WebSecurityConfig} class.
 *
 * @author matt
 * @version 1.0
 */
@SpringJUnitWebConfig
public class WebSecurityConfig_InstructionApiTests {

	private static final String ISSUER = "https://id.example.com/test";

	@Configuration
	@EnableWebMvc
	@EnableWebSecurity
	@Import(WebSecurityConfig.InstructionApiWebSecurityConfig.class)
	static class TestConfig {

		@Bean
		public JdbcOperations jdbcOperations() {
			return mock(JdbcOperations.class);
		}

		@Bean
		@Qualifier(CACHING)
		public EndpointConfigurationDao endpointConfigurationDao() {
			return mock(EndpointConfigurationDao.class);
		}

		@Bean
		public PasswordEncoder passwordEncoder() {
			return new BCryptPasswordEncoder(4);
		}

		@Bean
		public AuthenticationEntryPoint unauthorizedEntryPoint() {
			return new Http403ForbiddenEntryPoint();
		}

		@Bean
		public AuthenticationEventPublisher authenticationEventPublisher() {
			return new DefaultAuthenticationEventPublisher();
		}

		@Bean
		public TestController testController() {
			return new TestController();
		}

	}

	/** A controller that responds with the authenticated credential. */
	@RestController
	static class TestController {

		@PostMapping("/api/v1/instr/endpoint/{endpointId}")
		public String post(@PathVariable UUID endpointId) {
			final var actor = SecurityUtils.getCurrentEndpointCredential();
			return "%d %s %s".formatted(actor.getUserId(), actor.getEndpointId(), actor.getUsername());
		}

	}

	@MockitoBean(name = "instructionCredentialAuthorizationDao")
	private CredentialAuthorizationDao authDao;

	@MockitoBean
	private JwtDecoder jwtDecoder;

	@Autowired
	private PasswordEncoder passwordEncoder;

	private MockMvc mvc;
	private Long userId;
	private UUID endpointId;

	@BeforeEach
	public void setup(WebApplicationContext context) {
		mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
		userId = randomLong();
		endpointId = UUID.randomUUID();
	}

	private EndpointUserDetails user(UUID endpointId, String username, String password, boolean enabled,
			boolean expired, boolean oauth) {
		return new AuthenticatedEndpointCredentials(userId, endpointId, username, password, enabled,
				expired, oauth);
	}

	private MockHttpServletRequestBuilder postRequest() {
		final String path = "/api/v1/instr/endpoint/" + endpointId;
		return post(path).servletPath(path);
	}

	private ResultActions postWithPassword(String username, String password) throws Exception {
		return mvc.perform(postRequest().with(httpBasic(username, password)));
	}

	private ResultActions postWithToken(String token) throws Exception {
		return mvc.perform(postRequest().header(HttpHeaders.AUTHORIZATION, "Bearer " + token));
	}

	/**
	 * Create a token that the decoder accepts.
	 *
	 * @param clientId
	 *        the client ID
	 * @return the token
	 */
	private String givenToken(String clientId) {
		final String token = randomString();
		// @formatter:off
		given(jwtDecoder.decode(token)).willReturn(Jwt.withTokenValue(token)
				.header("alg", "none")
				.issuer(ISSUER)
				.subject(clientId)
				.claim("scope", JwtScopeGrantedAuthoritiesConverter.SCOPE_INSTRUCTION_INPUT)
				.build());
		// @formatter:on
		return token;
	}

	@Test
	public void password() throws Exception {
		// GIVEN
		final String username = randomString();
		final String password = randomString();
		given(authDao.credentialsForEndpoint(endpointId, username, false)).willReturn(
				user(endpointId, username, passwordEncoder.encode(password), true, false, false));

		// WHEN
		// @formatter:off
		postWithPassword(username, password)

		// THEN
			.andExpect(status().isOk())
			.andExpect(content().string("%d %s %s".formatted(userId, endpointId, username)))
			;
		// @formatter:on
	}

	@ParameterizedTest
	@CsvSource({ "false,false", "true,true", "false,true" })
	public void password_status(boolean enabled, boolean expired) throws Exception {
		// GIVEN
		final String username = randomString();
		final String password = randomString();
		given(authDao.credentialsForEndpoint(endpointId, username, false)).willReturn(
				user(endpointId, username, passwordEncoder.encode(password), enabled, expired, false));

		// WHEN
		postWithPassword(username, password)

				// THEN
				.andExpect(status().isUnauthorized());
	}

	@Test
	public void token() throws Exception {
		// GIVEN
		final String clientId = randomString();
		final String username = ISSUER + "/" + clientId;
		final String token = givenToken(clientId);

		// the credential is authorized for another endpoint as well
		given(authDao.oAuthCredentials(username))
				.willReturn(user(UUID.randomUUID(), username, "", true, false, true));
		given(authDao.credentialsForEndpoint(endpointId, username, true))
				.willReturn(user(endpointId, username, "", true, false, true));

		// WHEN
		// @formatter:off
		postWithToken(token)

		// THEN
			.andExpect(status().isOk())
			.andExpect(content().string("%d %s %s".formatted(userId, endpointId, username)))
			;
		// @formatter:on
	}

	@Test
	public void token_otherEndpoint() throws Exception {
		// GIVEN
		final String clientId = randomString();
		final String username = ISSUER + "/" + clientId;
		final String token = givenToken(clientId);

		// the credential is authorized for another endpoint only
		given(authDao.oAuthCredentials(username))
				.willReturn(user(UUID.randomUUID(), username, "", true, false, true));

		// WHEN
		postWithToken(token)

				// THEN
				.andExpect(status().isForbidden());
	}

	@ParameterizedTest
	@CsvSource({ "false,false", "true,true", "false,true" })
	public void token_status(boolean enabled, boolean expired) throws Exception {
		// GIVEN
		final String clientId = randomString();
		final String username = ISSUER + "/" + clientId;
		final String token = givenToken(clientId);

		final EndpointUserDetails user = user(endpointId, username, "", enabled, expired, true);
		given(authDao.oAuthCredentials(username)).willReturn(user);
		given(authDao.credentialsForEndpoint(endpointId, username, true)).willReturn(user);

		// WHEN
		postWithToken(token)

				// THEN
				.andExpect(status().isForbidden());
	}

	@Test
	public void token_notValid() throws Exception {
		// GIVEN
		final String token = randomString();
		given(jwtDecoder.decode(token)).willThrow(new BadJwtException("Not valid"));

		// WHEN
		postWithToken(token)

				// THEN
				.andExpect(status().isForbidden());
	}

	@Test
	public void noCredentials() throws Exception {
		// WHEN
		mvc.perform(postRequest())

				// THEN
				.andExpect(status().is4xxClientError());
	}

}
