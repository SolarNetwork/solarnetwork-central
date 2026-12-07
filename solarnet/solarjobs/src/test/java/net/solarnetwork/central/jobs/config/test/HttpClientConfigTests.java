/* ==================================================================
 * HttpClientConfigTests.java - 7/12/2026 10:15:00 am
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
import static org.assertj.core.api.BDDAssertions.then;
import static org.assertj.core.api.BDDAssertions.thenThrownBy;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.UnknownHostException;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import com.sun.net.httpserver.HttpServer;
import net.solarnetwork.central.common.http.HttpClientSettings;
import net.solarnetwork.central.jobs.config.HttpClientConfig;

/**
 * Test cases for the {@link HttpClientConfig} class.
 *
 * @author matt
 * @version 1.1
 */
public class HttpClientConfigTests {

	private HttpServer server;
	private List<String> requests;
	private CloseableHttpClient httpClient;

	@BeforeEach
	public void setup() throws IOException {
		requests = new CopyOnWriteArrayList<>();
		server = HttpServer.create(new InetSocketAddress(InetAddress.getByName("127.0.0.1"), 0), 0);
		server.createContext("/", exchange -> {
			requests.add(exchange.getRequestMethod() + " " + exchange.getRequestURI());
			byte[] data = "ok".getBytes(UTF_8);
			exchange.sendResponseHeaders(200, data.length);
			try (OutputStream out = exchange.getResponseBody()) {
				out.write(data);
			}
		});
		server.start();
	}

	@AfterEach
	public void teardown() throws IOException {
		server.stop(0);
		if ( httpClient != null ) {
			httpClient.close();
		}
	}

	private RestClient restClient(boolean c2cAllowLocalHosts, boolean userInstrAllowLocalHosts,
			boolean httpTrace) {
		final HttpClientConfig config = new HttpClientConfig();
		final HttpClientSettings settings = new HttpClientSettings();
		final var connectionManager = config.poolingConnectionManager(settings, c2cAllowLocalHosts,
				userInstrAllowLocalHosts);
		httpClient = config.httpClient(connectionManager, config.httpRequestConfig(settings));
		final var reqFactory = config.clientHttpRequestFactory(httpClient);
		return (httpTrace ? config.testingRestClient(reqFactory) : config.restClient(reqFactory));
	}

	private String url() {
		return "http://127.0.0.1:%d/foo".formatted(server.getAddress().getPort());
	}

	@ParameterizedTest
	@ValueSource(booleans = { false, true })
	public void localHost_notAllowed(boolean httpTrace) {
		// GIVEN
		final RestClient restClient = restClient(false, false, httpTrace);

		// THEN
		// @formatter:off
		thenThrownBy(() -> restClient.get().uri(url()).retrieve().body(String.class))
			.as("Connection to local host refused")
			.isInstanceOf(ResourceAccessException.class)
			.hasRootCauseInstanceOf(UnknownHostException.class)
			.hasRootCauseMessage("Host [127.0.0.1] is not allowed")
			;
		then(requests)
			.as("Server not reached")
			.isEmpty()
			;
		// @formatter:on
	}

	@ParameterizedTest
	@CsvSource({ "true,false,false", "false,true,false", "true,true,false", "true,false,true" })
	public void localHost_allowed(boolean c2cAllowLocalHosts, boolean userInstrAllowLocalHosts,
			boolean httpTrace) {
		// GIVEN
		final RestClient restClient = restClient(c2cAllowLocalHosts, userInstrAllowLocalHosts,
				httpTrace);

		// WHEN
		String result = restClient.get().uri(url()).retrieve().body(String.class);

		// THEN
		// @formatter:off
		then(result)
			.as("Response from local host returned")
			.isEqualTo("ok")
			;
		then(requests)
			.as("Server reached")
			.containsExactly("GET /foo")
			;
		// @formatter:on
	}

}
