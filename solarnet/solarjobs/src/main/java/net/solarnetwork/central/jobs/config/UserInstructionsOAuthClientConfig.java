/* ==================================================================
 * OAuthClientConfig.java - 2/12/2025 11:06:04 am
 *
 * Copyright 2025 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.jobs.config;

import static net.solarnetwork.central.user.config.SolarNetUserConfiguration.USER_INSTRUCTIONS;
import static net.solarnetwork.central.user.dao.UserSecretAccessDao.userSecretDecryptorFunction;
import java.time.Clock;
import java.util.function.Function;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcOperations;
import org.springframework.security.crypto.encrypt.BytesEncryptor;
import org.springframework.security.oauth2.client.AuthorizedClientServiceOAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.InMemoryOAuth2AuthorizedClientService;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientProvider;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientProviderBuilder;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
import org.springframework.security.oauth2.client.endpoint.RestClientClientCredentialsTokenResponseClient;
import org.springframework.security.oauth2.client.endpoint.RestClientRefreshTokenTokenResponseClient;
import org.springframework.security.oauth2.core.endpoint.DefaultMapOAuth2AccessTokenResponseConverter;
import org.springframework.security.oauth2.core.http.converter.OAuth2AccessTokenResponseHttpMessageConverter;
import org.springframework.web.client.RestClient;
import net.solarnetwork.central.common.dao.UserServiceConfigurationDao;
import net.solarnetwork.central.common.http.ClientCredentialsClientRegistrationRepository;
import net.solarnetwork.central.common.http.OAuth2Utils;
import net.solarnetwork.central.common.http.PasswordOAuth2AuthorizedClientProvider;
import net.solarnetwork.central.domain.UserLongCompositePK;
import net.solarnetwork.central.security.jdbc.JdbcLockingOAuth2AuthorizedClientManager;
import net.solarnetwork.central.security.jdbc.JdbcOAuth2AuthorizedClientService;
import net.solarnetwork.central.security.service.JwtOAuth2AccessTokenResponseConverter;
import net.solarnetwork.central.security.service.RetryingOAuth2AuthorizedClientManager;
import net.solarnetwork.central.user.biz.InstructionsExpressionService;
import net.solarnetwork.central.user.config.SolarNetUserConfiguration;
import net.solarnetwork.central.user.dao.UserNodeInstructionTaskDao;
import net.solarnetwork.central.user.dao.UserSecretAccessDao;

/**
 * OAuth support for user instructions.
 *
 * @author matt
 * @version 2.3
 */
@Profile(USER_INSTRUCTIONS)
@Configuration(proxyBeanMethods = false)
public class UserInstructionsOAuthClientConfig implements SolarNetUserConfiguration {

	@Autowired
	private RestClient restClient;

	@Autowired
	private JdbcOperations jdbcOperations;

	@Autowired
	private JdbcLockingOAuth2AuthorizedClientManager.Factory oauthLockingClientManagerFactory;

	@Autowired
	private UserNodeInstructionTaskDao instructionTaskDao;

	@Autowired(required = false)
	private UserSecretAccessDao userSecretAccessDao;

	@Autowired
	@Qualifier(USER_INSTRUCTIONS)
	private BytesEncryptor bytesEncryptor;

	@Qualifier(USER_INSTRUCTIONS_HTTP)
	@Bean
	public OAuth2AuthorizedClientProvider userInstructionsOauthAuthorizedClientProvider() {
		var tokenResponseConverter = new OAuth2AccessTokenResponseHttpMessageConverter();
		tokenResponseConverter.setAccessTokenResponseConverter(new JwtOAuth2AccessTokenResponseConverter(
				Clock.systemUTC(), new DefaultMapOAuth2AccessTokenResponseConverter()));

		var authRestClient = OAuth2Utils.tokenRestClient(restClient.mutate(), tokenResponseConverter);

		OAuth2AuthorizedClientProvider provider = OAuth2AuthorizedClientProviderBuilder.builder()
				.provider(PasswordOAuth2AuthorizedClientProvider.forRestClient(authRestClient))
				.clientCredentials(b -> {
					var client = new RestClientClientCredentialsTokenResponseClient();
					client.setRestClient(authRestClient);
					b.accessTokenResponseClient(client);
				}).refreshToken(b -> {
					var client = new RestClientRefreshTokenTokenResponseClient();
					client.setRestClient(authRestClient);
					b.accessTokenResponseClient(client);
				}).build();

		return provider;
	}

	/**
	 * The OAuth client manager for executing tasks.
	 *
	 * <p>
	 * The client registrations are not cached: the settings of a task can be
	 * changed by another application, and a login with outdated settings would
	 * be saved and then used until it expires.
	 * </p>
	 *
	 * @param provider
	 *        the client provider
	 * @return the manager
	 */
	@Qualifier(USER_INSTRUCTIONS_HTTP)
	@Bean
	public OAuth2AuthorizedClientManager userInstructionsOauthAuthorizedClientManager(
			@Qualifier(USER_INSTRUCTIONS_HTTP) OAuth2AuthorizedClientProvider provider) {
		var repo = clientRegistrationRepository(instructionTaskDao);
		var clientService = new JdbcOAuth2AuthorizedClientService(bytesEncryptor, jdbcOperations, repo);
		return oauthLockingClientManagerFactory.create(
				createOAuth2AuthorizedClientManager(repo, clientService, provider), clientService);
	}

	/**
	 * A provider of OAuth client managers for simulating tasks.
	 *
	 * <p>
	 * A manager keeps its logins to itself, and must be used for a single
	 * simulation only: a simulated task that is not saved has the same ID as
	 * any other, so a login could be mistaken for that of another task.
	 * </p>
	 *
	 * @param provider
	 *        the client provider
	 * @return the manager provider
	 */
	@Qualifier(USER_INSTRUCTIONS_HTTP)
	@Bean
	public Function<UserServiceConfigurationDao<UserLongCompositePK>, OAuth2AuthorizedClientManager> userInstructionsOauthAuthorizedClientManagerProvider(
			@Qualifier(USER_INSTRUCTIONS_HTTP) OAuth2AuthorizedClientProvider provider) {
		return (configurationDao) -> {
			var repo = clientRegistrationRepository(configurationDao);
			return createOAuth2AuthorizedClientManager(repo,
					new InMemoryOAuth2AuthorizedClientService(repo), provider);
		};
	}

	private ClientCredentialsClientRegistrationRepository clientRegistrationRepository(
			UserServiceConfigurationDao<UserLongCompositePK> configurationDao) {
		return new ClientCredentialsClientRegistrationRepository(configurationDao,
				userSecretDecryptorFunction(userSecretAccessDao,
						InstructionsExpressionService.USER_SECRET_TOPIC_ID));
	}

	private static OAuth2AuthorizedClientManager createOAuth2AuthorizedClientManager(
			ClientCredentialsClientRegistrationRepository repo,
			OAuth2AuthorizedClientService clientService, OAuth2AuthorizedClientProvider provider) {
		var manager = new AuthorizedClientServiceOAuth2AuthorizedClientManager(repo, clientService);
		manager.setAuthorizedClientProvider(provider);
		// a task identity has only a principal name, so get credentials from the task configuration
		manager.setContextAttributesMapper(repo::passwordContextAttributes);
		return new RetryingOAuth2AuthorizedClientManager(manager, clientService);
	}

}
