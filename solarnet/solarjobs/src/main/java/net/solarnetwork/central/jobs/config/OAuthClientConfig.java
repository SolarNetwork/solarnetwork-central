/* ==================================================================
 * OAuthClientConfig.java - 14/10/2024 6:14:00 am
 *
 * Copyright 2024 SolarNetwork.net Dev Team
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

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcOperations;
import org.springframework.transaction.PlatformTransactionManager;
import net.solarnetwork.central.security.jdbc.JdbcLockingOAuth2AuthorizedClientManager;

/**
 * OAuth client configuration.
 *
 * @author matt
 * @version 1.2
 */
@Configuration(proxyBeanMethods = false)
public class OAuthClientConfig {

	/**
	 * A factory for OAuth client managers that hold a database lock while a
	 * client is authorized, so only one application at a time obtains a new
	 * access token for a client.
	 *
	 * @param txManager
	 *        the transaction manager
	 * @param jdbcOperations
	 *        the JDBC operations
	 * @return the factory
	 * @since 1.1
	 */
	@Bean
	@ConfigurationProperties(prefix = "app.oauth.client.authorization")
	public JdbcLockingOAuth2AuthorizedClientManager.Factory oauthLockingClientManagerFactory(
			PlatformTransactionManager txManager, JdbcOperations jdbcOperations) {
		return new JdbcLockingOAuth2AuthorizedClientManager.Factory(txManager, jdbcOperations);
	}

}
