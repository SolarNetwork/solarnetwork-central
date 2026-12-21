/* ==================================================================
 * HttpClientConfig.java - 18/08/2022 10:55:37 am
 *
 * Copyright 2022 SolarNetwork.net Dev Team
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

package net.solarnetwork.oscp.sim.cp.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.http.client.BufferingClientHttpRequestFactory;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import net.solarnetwork.web.jakarta.support.LoggingHttpRequestInterceptor;

/**
 * HTTP client configuration.
 *
 * @author matt
 * @version 1.1
 */
@Configuration(proxyBeanMethods = false)
public class HttpClientConfig {

	/**
	 * Get a REST client for production.
	 *
	 * <p>
	 * This uses {@link SimpleClientHttpRequestFactory}, which
	 * {@code RestTemplate} used by default; {@code RestClient} would otherwise
	 * pick an HTTP client library from the classpath.
	 * </p>
	 *
	 * @return the client
	 */
	@Profile("production")
	@Bean
	public RestClient restClient() {
		return RestClient.builder().requestFactory(new SimpleClientHttpRequestFactory()).build();
	}

	/**
	 * Get a REST client for non-production use, with logging enabled.
	 *
	 * @return the non-production client
	 */
	@Profile("!production")
	@Bean
	public RestClient testingRestClient() {
		// @formatter:off
		return RestClient.builder()
				.requestFactory(new BufferingClientHttpRequestFactory(new SimpleClientHttpRequestFactory()))
				.requestInterceptor(new LoggingHttpRequestInterceptor())
				.build();
		// @formatter:on
	}

}
