/* ==================================================================
 * OAuthClientConfigTests.java - 1/01/2027 7:00:00 pm
 *
 * Copyright 2027 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.oscp.fp.config.test;

import static java.nio.charset.StandardCharsets.UTF_8;
import static net.solarnetwork.central.oscp.domain.ExternalSystemServiceProperties.OAUTH_CLIENT_ID;
import static net.solarnetwork.central.oscp.domain.ExternalSystemServiceProperties.OAUTH_CLIENT_SECRET;
import static net.solarnetwork.central.oscp.domain.ExternalSystemServiceProperties.OAUTH_TOKEN_URL;
import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static org.assertj.core.api.BDDAssertions.and;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.lenient;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicReference;
import javax.cache.Cache;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpMethod;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestClient;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import net.solarnetwork.central.biz.SecretsBiz;
import net.solarnetwork.central.biz.UserEventAppenderBiz;
import net.solarnetwork.central.cloud.domain.CloudAccessSettings;
import net.solarnetwork.central.oscp.dao.CapacityProviderConfigurationDao;
import net.solarnetwork.central.oscp.dao.ExternalSystemSupportDao;
import net.solarnetwork.central.oscp.domain.CapacityProviderConfiguration;
import net.solarnetwork.central.oscp.domain.OscpRole;
import net.solarnetwork.central.oscp.domain.RegistrationStatus;
import net.solarnetwork.central.oscp.fp.config.OAuthClientConfig;
import net.solarnetwork.central.oscp.fp.config.SecretsConfig;
import net.solarnetwork.central.oscp.http.RestClientExternalSystemClient;
import net.solarnetwork.central.oscp.util.SystemTaskContext;

/**
 * Test cases for the {@link OAuthClientConfig} class, with a local HTTP server.
 *
 * @author matt
 * @version 1.0
 */
@SuppressWarnings("static-access")
@ExtendWith(MockitoExtension.class)
public class OAuthClientConfigTests {

	/** A request, with its path, decoded authorization, and body. */
	private record Request(String path, String authorization, String body) {
	}

	@Mock
	private ExternalSystemSupportDao systemSupportDao;

	@Mock
	private SecretsBiz secretsBiz;

	@Mock
	private Cache<String, ClientRegistration> cache;

	@Mock
	private UserEventAppenderBiz userEventAppenderBiz;

	@Mock
	private CapacityProviderConfigurationDao dao;

	private final List<Request> requests = new CopyOnWriteArrayList<>();
	private final AtomicReference<CapacityProviderConfiguration> savedConf = new AtomicReference<>();
	private final AtomicReference<String> savedSecret = new AtomicReference<>();
	private final Long userId = randomLong();
	private final Long configId = randomLong();

	private HttpServer server;
	private RestClientExternalSystemClient client;

	@BeforeEach
	public void setup() throws IOException {
		server = HttpServer.create(new InetSocketAddress(InetAddress.getByName("127.0.0.1"), 0), 0);
		server.createContext("/", this::handle);
		server.start();

		// keep registrations like the real cache does
		final Map<String, ClientRegistration> cached = new ConcurrentHashMap<>();
		lenient().when(cache.get(any())).thenAnswer(i -> cached.get(i.getArgument(0)));
		lenient().doAnswer(i -> cached.put(i.getArgument(0), i.getArgument(1))).when(cache).put(any(),
				any());

		final var config = new OAuthClientConfig();
		ReflectionTestUtils.setField(config, "systemSupportDao", systemSupportDao);
		ReflectionTestUtils.setField(config, "secretsBiz", secretsBiz);
		final var repo = config.oauthClientRegistrationRepository(cache);
		client = new RestClientExternalSystemClient(RestClient.create(), userEventAppenderBiz);
		client.setOauthClientManager(
				config.oauthAuthorizedClientManager(repo, config.oauthAuthorizedClientService(repo)));
	}

	@AfterEach
	public void teardown() {
		server.stop(0);
	}

	/** Issue an access token that names the token URL it is from. */
	private void handle(HttpExchange exchange) throws IOException {
		try (exchange) {
			final String path = exchange.getRequestURI().getPath();
			String auth = exchange.getRequestHeaders().getFirst("Authorization");
			if ( auth != null && auth.startsWith("Basic ") ) {
				auth = new String(Base64.getDecoder().decode(auth.substring(6)), UTF_8);
			}
			requests.add(new Request(path, auth,
					new String(exchange.getRequestBody().readAllBytes(), UTF_8)));
			if ( path.endsWith("/token") ) {
				final byte[] body = """
						{"access_token":"login-of-%s","token_type":"bearer","expires_in":3600}
						""".formatted(path.substring(1, path.indexOf('/', 1))).getBytes(UTF_8);
				exchange.getResponseHeaders().set("Content-Type", "application/json");
				exchange.sendResponseHeaders(200, body.length);
				exchange.getResponseBody().write(body);
			} else {
				exchange.sendResponseHeaders(204, -1);
			}
		}
	}

	private void saveSystem(String baseUrlPath, String tokenUrlPath, String secret) {
		final String serverUrl = "http://127.0.0.1:" + server.getAddress().getPort();
		final var conf = new CapacityProviderConfiguration(userId, configId, Instant.now(), "Test",
				randomLong(), RegistrationStatus.Registered);
		conf.setBaseUrl(serverUrl + baseUrlPath);
		conf.putServiceProp(OAUTH_TOKEN_URL, serverUrl + tokenUrlPath);
		conf.putServiceProp(OAUTH_CLIENT_ID, "client");
		savedConf.set(conf);
		savedSecret.set(secret);
	}

	private List<Request> sendHeartbeat() {
		requests.clear();
		final var context = new SystemTaskContext<>("Test", OscpRole.CapacityProvider, savedConf.get(),
				null, null, dao, null);
		client.systemExchange(context, HttpMethod.POST, () -> "/heartbeat", "{}");
		return List.copyOf(requests);
	}

	private void givenSavedSystem() {
		given(systemSupportDao.externalSystemConfiguration(any(), any()))
				.willAnswer(_ -> savedConf.get());
		given(secretsBiz.getSecretMap(any()))
				.willAnswer(_ -> Map.of(OAUTH_CLIENT_SECRET, savedSecret.get()));
	}

	@Test
	public void login() {
		// GIVEN
		givenSavedSystem();
		saveSystem("/old/api", "/old/token", "real");

		// WHEN
		final List<Request> first = sendHeartbeat();
		final List<Request> second = sendHeartbeat();

		// THEN
		// @formatter:off
		and.then(first)
			.as("Logged in, then message sent")
			.extracting(Request::path, Request::authorization)
			.containsExactly(
				and.tuple("/old/token", "client:real"),
				and.tuple("/old/api/heartbeat", "Bearer login-of-old"))
			;
		and.then(second)
			.as("Login used again")
			.extracting(Request::path, Request::authorization)
			.containsExactly(and.tuple("/old/api/heartbeat", "Bearer login-of-old"))
			;
		// @formatter:on
	}

	/**
	 * After a URL is changed, which needs a secret, neither the former secret
	 * nor a login that was made with it can be used.
	 */
	@ParameterizedTest
	@CsvSource(textBlock = """
			/new/api, /new/token, login-of-new
			/new/api, /old/token, login-of-old
			/old/api, /new/token, login-of-new
			""")
	public void urlChanged(String baseUrlPath, String tokenUrlPath, String login) {
		// GIVEN
		givenSavedSystem();
		saveSystem("/old/api", "/old/token", "real");
		sendHeartbeat();

		// WHEN
		saveSystem(baseUrlPath, tokenUrlPath, "other");
		final List<Request> result = sendHeartbeat();

		// THEN
		// @formatter:off
		and.then(result)
			.as("Logged in again with the secret given for the new URL")
			.extracting(Request::path, Request::authorization)
			.containsExactly(
				and.tuple(tokenUrlPath, "client:other"),
				and.tuple(baseUrlPath + "/heartbeat", "Bearer " + login))
			;
		// @formatter:on
	}

	/**
	 * A changed secret must be used at once, as its URL can be changed, too.
	 */
	@Test
	public void awsSecrets_notCached() {
		// GIVEN
		final var settings = new CloudAccessSettings();
		settings.setRegion("us-west-2");
		settings.setAccessToken("test");
		settings.setAccessSecret("test");

		// WHEN
		final SecretsBiz result = new SecretsConfig.AwsSecretsConfig().awsSecretsBiz(settings);

		// THEN
		// @formatter:off
		and.then(ReflectionTestUtils.getField(result, "secretCache"))
			.as("Secrets are not cached")
			.isNull()
			;
		// @formatter:on
	}

}
