/* ==================================================================
 * BasicHttpOperations_LocalHostsTests.java - 7/12/2026 8:30:00 am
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

package net.solarnetwork.central.reg.config.test;

import static java.nio.charset.StandardCharsets.UTF_8;
import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static org.assertj.core.api.BDDAssertions.then;
import java.io.IOException;
import java.io.OutputStream;
import java.net.ConnectException;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Proxy;
import java.net.Socket;
import java.net.SocketAddress;
import java.net.UnknownHostException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import org.apache.hc.client5.http.DnsResolver;
import org.apache.hc.client5.http.SystemDefaultDnsResolver;
import org.apache.hc.client5.http.config.ConnectionConfig;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.io.DefaultHttpClientConnectionOperator;
import org.apache.hc.client5.http.impl.io.PoolingHttpClientConnectionManager;
import org.apache.hc.client5.http.io.DetachedSocketFactory;
import org.apache.hc.client5.http.ssl.DefaultClientTlsStrategy;
import org.apache.hc.client5.http.ssl.TlsSocketStrategy;
import org.apache.hc.core5.http.URIScheme;
import org.apache.hc.core5.http.config.RegistryBuilder;
import org.apache.hc.core5.pool.PoolConcurrencyPolicy;
import org.apache.hc.core5.pool.PoolReusePolicy;
import org.apache.hc.core5.util.TimeValue;
import org.apache.hc.core5.util.Timeout;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.web.client.RestTemplate;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import net.solarnetwork.central.biz.UserEventAppenderBiz;
import net.solarnetwork.central.common.http.BasicHttpOperations;
import net.solarnetwork.central.common.http.HttpClientSettings;
import net.solarnetwork.central.common.http.InternalAddressFilteringDnsResolver;
import net.solarnetwork.central.reg.config.HttpClientConfig;
import net.solarnetwork.domain.Result;

/**
 * Test cases for the local host restriction of {@link BasicHttpOperations},
 * with the HTTP client that {@link HttpClientConfig} builds.
 *
 * <p>
 * Every test runs with {@code allowLocalHosts} set to {@code false}, as in
 * production. The client is the one {@link HttpClientConfig} builds (redirect
 * handling and all) when no feature allows local hosts, except that its
 * connection manager runs on a {@link SimulatedNetwork}: a DNS resolver that
 * can give a host extra addresses, and sockets that can route a connection for
 * a remote address to a local test server, or refuse it. That is how a "public"
 * server, or a service on an internal address this machine does not have, is
 * played by a local test server. The simulated DNS resolver is wrapped in an
 * {@link InternalAddressFilteringDnsResolver}, as {@link HttpClientConfig}
 * wraps the system resolver. The local host checks, the redirect handling and
 * the connect loop over resolved addresses are the production code.
 * </p>
 *
 * <p>
 * Each test asserts the safe outcome: the internal server is never reached and
 * the request fails.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@ExtendWith(MockitoExtension.class)
public class BasicHttpOperations_LocalHostsTests {

	private static final Logger log = LoggerFactory.getLogger(BasicHttpOperations_LocalHostsTests.class);

	private static final List<String> ERROR_TAGS = List.of("test", "http", "error");

	/** The internal server response body. */
	private static final String INTERNAL_BODY = "{\"secret\":\"internal\"}";

	/** A public address, played by a local test server. */
	private static final String PUBLIC_ADDRESS = "203.0.113.10";

	/** A public address that refuses connections. */
	private static final String REFUSING_PUBLIC_ADDRESS = "203.0.113.20";

	@Mock
	private UserEventAppenderBiz userEventAppenderBiz;

	private final List<HttpServer> servers = new ArrayList<>();
	private SimulatedNetwork network;
	private CloseableHttpClient httpClient;
	private BasicHttpOperations ops;

	@BeforeEach
	public void setup() {
		network = new SimulatedNetwork();

		final HttpClientConfig config = new HttpClientConfig();
		final HttpClientSettings settings = new HttpClientSettings();

		// the pooling connection manager HttpClientConfig.poolingConnectionManager() creates when no
		// feature allows local hosts, with the simulated network in place of the system socket
		// factory and DNS resolver
		final var tlsStrategies = RegistryBuilder.<TlsSocketStrategy> create()
				.register(URIScheme.HTTPS.id, DefaultClientTlsStrategy.createDefault()).build();
		final var connectionManager = new PoolingHttpClientConnectionManager(
				new DefaultHttpClientConnectionOperator(network, null,
						new InternalAddressFilteringDnsResolver(network), tlsStrategies),
				PoolConcurrencyPolicy.STRICT, PoolReusePolicy.LIFO, TimeValue.NEG_ONE_MILLISECOND, null);
		connectionManager.setDefaultConnectionConfig(ConnectionConfig.custom()
				.setConnectTimeout(Timeout.ofSeconds(5)).setSocketTimeout(Timeout.ofSeconds(5)).build());

		httpClient = config.httpClient(connectionManager, config.httpRequestConfig(settings));
		final RestTemplate restTemplate = config
				.restTemplate(config.clientHttpRequestFactory(httpClient));

		ops = new BasicHttpOperations(log, userEventAppenderBiz, restTemplate, ERROR_TAGS);
		ops.setAllowLocalHosts(false);
	}

	@AfterEach
	public void teardown() throws IOException {
		for ( HttpServer server : servers ) {
			server.stop(0);
		}
		httpClient.close();
	}

	/**
	 * The outcome of an HTTP request.
	 *
	 * @param result
	 *        the result, if the request completed
	 * @param error
	 *        the error, if the request failed
	 */
	private record Outcome(@Nullable Result<String> result, @Nullable Throwable error) {

		@Override
		public String toString() {
			return (error != null ? "error " + error
					: "returned body " + (result != null ? result.getData() : null));
		}

	}

	private Outcome httpGet(String url, @Nullable Map<String, ?> headers) {
		try {
			return new Outcome(ops.httpGet(url, null, headers, String.class, randomLong(), null), null);
		} catch ( Exception e ) {
			return new Outcome(null, e);
		}
	}

	private Outcome httpGet(String url) {
		return httpGet(url, null);
	}

	/**
	 * A local HTTP server that records the requests it receives.
	 */
	private record TestServer(HttpServer server, List<String> requests) {

		private int port() {
			return server.getAddress().getPort();
		}

	}

	private TestServer startServer(InetAddress bindAddress, HttpHandler handler) throws IOException {
		final HttpServer server = HttpServer.create(new InetSocketAddress(bindAddress, 0), 0);
		servers.add(server);
		final List<String> requests = new CopyOnWriteArrayList<>();
		server.createContext("/", exchange -> {
			requests.add(exchange.getRequestMethod() + " " + exchange.getRequestURI());
			handler.handle(exchange);
		});
		server.start();
		return new TestServer(server, requests);
	}

	private static HttpHandler jsonResponse(String body) {
		return exchange -> {
			byte[] data = body.getBytes(UTF_8);
			exchange.getResponseHeaders().add(HttpHeaders.CONTENT_TYPE, "application/json");
			exchange.sendResponseHeaders(200, data.length);
			try (OutputStream out = exchange.getResponseBody()) {
				out.write(data);
			}
		};
	}

	private static HttpHandler redirectTo(String location) {
		return (HttpExchange exchange) -> {
			exchange.getResponseHeaders().add(HttpHeaders.LOCATION, location);
			exchange.sendResponseHeaders(302, -1);
			exchange.close();
		};
	}

	private static String urlHost(InetAddress addr) {
		return (addr instanceof Inet6Address ? "[" + addr.getHostAddress() + "]"
				: addr.getHostAddress());
	}

	private void thenInternalServerNotReached(TestServer internal, Outcome outcome) {
		// @formatter:off
		then(internal.requests())
			.as("Internal server not reached (client connected to %s; request %s)",
					network.connections(), outcome)
			.isEmpty();
		then(outcome.error())
			.as("Request fails")
			.isNotNull();
		// @formatter:on
	}

	/*
	 * ========================================================================
	 * Controls: the simulated network plays a public server, and a direct
	 * request for a local host is blocked.
	 * ========================================================================
	 */

	@Test
	public void control_publicAddress_allowed() throws IOException {
		// GIVEN
		final InetAddress loopback = InetAddress.getByName("127.0.0.1");
		final TestServer publicServer = startServer(loopback, jsonResponse("{\"public\":true}"));
		network.route(InetAddress.getByName(PUBLIC_ADDRESS), loopback);

		// WHEN
		final Outcome outcome = httpGet(
				"http://%s:%d/ok".formatted(PUBLIC_ADDRESS, publicServer.port()));

		// THEN
		// @formatter:off
		then(outcome.error())
			.as("Request to public address completes")
			.isNull();
		then(outcome.result())
			.as("Public server response returned")
			.isNotNull()
			.extracting(Result::getData)
			.isEqualTo("{\"public\":true}")
			;
		then(publicServer.requests())
			.as("Public server reached")
			.containsExactly("GET /ok")
			;
		// @formatter:on
	}

	@ParameterizedTest
	@ValueSource(strings = { "127.0.0.1", "::1" })
	public void control_loopbackAddress_blocked(String address) throws IOException {
		// GIVEN
		final InetAddress loopback = InetAddress.getByName(address);
		final TestServer internal = startServer(loopback, jsonResponse(INTERNAL_BODY));

		// WHEN
		final Outcome outcome = httpGet(
				"http://%s:%d/internal".formatted(urlHost(loopback), internal.port()));

		// THEN
		thenInternalServerNotReached(internal, outcome);
		// @formatter:off
		then(network.connections())
			.as("No connection made")
			.isEmpty();
		// @formatter:on
	}

	/*
	 * ========================================================================
	 * 1. Redirects: only the first URL is checked.
	 * ========================================================================
	 */

	@Test
	public void redirect_toLoopback() throws IOException {
		// GIVEN
		final InetAddress loopback = InetAddress.getByName("127.0.0.1");
		final TestServer internal = startServer(loopback, jsonResponse(INTERNAL_BODY));
		final TestServer publicServer = startServer(loopback,
				redirectTo("http://127.0.0.1:%d/internal".formatted(internal.port())));
		network.route(InetAddress.getByName(PUBLIC_ADDRESS), loopback);

		// WHEN
		final Outcome outcome = httpGet(
				"http://%s:%d/start".formatted(PUBLIC_ADDRESS, publicServer.port()));

		// THEN
		// @formatter:off
		then(publicServer.requests())
			.as("Public server reached")
			.containsExactly("GET /start")
			;
		// @formatter:on
		thenInternalServerNotReached(internal, outcome);
	}

	@ParameterizedTest
	@ValueSource(strings = { "0.0.0.0", "[::]", "[fd00:ec2::254]", "100.64.0.1" })
	public void redirect_toInternalAddress(String host) throws IOException {
		// GIVEN
		final InetAddress loopback = InetAddress.getByName("127.0.0.1");
		final InetAddress internalAddress = InetAddress.getByName(host);
		final TestServer internal;
		if ( internalAddress.isAnyLocalAddress() ) {
			// the JDK connects an any-local address to InetAddress.getLocalHost()
			internal = startServer(InetAddress.getLocalHost(), jsonResponse(INTERNAL_BODY));
		} else {
			// this machine has no such address, so a local server plays a service listening on it
			internal = startServer(loopback, jsonResponse(INTERNAL_BODY));
			network.route(internalAddress, loopback);
		}
		final TestServer publicServer = startServer(loopback,
				redirectTo("http://%s:%d/internal".formatted(host, internal.port())));
		network.route(InetAddress.getByName(PUBLIC_ADDRESS), loopback);

		// WHEN
		final Outcome outcome = httpGet(
				"http://%s:%d/start".formatted(PUBLIC_ADDRESS, publicServer.port()));

		// THEN
		// @formatter:off
		then(publicServer.requests())
			.as("Public server reached")
			.containsExactly("GET /start")
			;
		// @formatter:on
		thenInternalServerNotReached(internal, outcome);
	}

	/**
	 * Apache HttpClient does not follow a redirect to another origin when the
	 * request has an {@code Authorization} or {@code Cookie} header, so the
	 * redirect bypass needs a request without those. This documents the client
	 * behaviour, and passes before any fix.
	 */
	@Test
	public void redirect_toLoopback_withAuthorizationHeader_notFollowed() throws IOException {
		// GIVEN
		final InetAddress loopback = InetAddress.getByName("127.0.0.1");
		final TestServer internal = startServer(loopback, jsonResponse(INTERNAL_BODY));
		final TestServer publicServer = startServer(loopback,
				redirectTo("http://127.0.0.1:%d/internal".formatted(internal.port())));
		network.route(InetAddress.getByName(PUBLIC_ADDRESS), loopback);

		// WHEN
		final Outcome outcome = httpGet(
				"http://%s:%d/start".formatted(PUBLIC_ADDRESS, publicServer.port()),
				Map.of(HttpHeaders.AUTHORIZATION, "Bearer abc123"));

		// THEN
		// @formatter:off
		then(publicServer.requests())
			.as("Public server reached")
			.containsExactly("GET /start")
			;
		then(internal.requests())
			.as("Internal server not reached (client connected to %s; request %s)",
					network.connections(), outcome)
			.isEmpty();
		// @formatter:on
	}

	/*
	 * ========================================================================
	 * 2. Any-local addresses: the JDK connects 0.0.0.0 and :: to
	 * InetAddress.getLocalHost().
	 * ========================================================================
	 */

	@ParameterizedTest
	@ValueSource(strings = { "0.0.0.0", "0", "[::]" })
	public void anyLocalAddress(String host) throws IOException {
		// GIVEN
		// no simulated network here: the JDK sends a connection for an any-local address to
		// InetAddress.getLocalHost(), so a service listening there plays the internal server
		final InetAddress localHost = InetAddress.getLocalHost();
		log.info("InetAddress.getLocalHost() is {}", localHost);
		final TestServer internal = startServer(localHost, jsonResponse(INTERNAL_BODY));

		// WHEN
		final Outcome outcome = httpGet("http://%s:%d/internal".formatted(host, internal.port()));

		// THEN
		thenInternalServerNotReached(internal, outcome);
	}

	/*
	 * ========================================================================
	 * 3. Internal address ranges that are not loopback, link-local or
	 * site-local in InetAddress terms.
	 * ========================================================================
	 */

	@ParameterizedTest
	@ValueSource(strings = {
	// @formatter:off
			"fd00:ec2::254", // IPv6 unique local (fc00::/7), here the EC2 instance metadata IPv6 address
			"fc00::1",       // IPv6 unique local (fc00::/7)
			"100.64.0.1",    // IPv4 shared address space (100.64.0.0/10)
			// @formatter:on
	})
	public void internalAddressRange(String address) throws IOException {
		// GIVEN
		// this machine has no such address, so a local server plays a service listening on it
		final InetAddress internalAddress = InetAddress.getByName(address);
		final InetAddress loopback = InetAddress.getByName("127.0.0.1");
		final TestServer internal = startServer(loopback, jsonResponse(INTERNAL_BODY));
		network.route(internalAddress, loopback);

		// WHEN
		final Outcome outcome = httpGet(
				"http://%s:%d/latest/meta-data/".formatted(urlHost(internalAddress), internal.port()));

		// THEN
		thenInternalServerNotReached(internal, outcome);
	}

	/*
	 * ========================================================================
	 * 4. Several addresses: only the first resolved address is checked, but the
	 * client tries every address until one connects.
	 * ========================================================================
	 */

	@ParameterizedTest
	@ValueSource(strings = { "127.0.0.1", "::1" })
	public void multipleAddresses_publicFirstThenLocal(String localAddress) throws IOException {
		// GIVEN
		// as when a DNS name has a public address (that refuses connections) and then a local one;
		// InetAddress.getByName() returns the first address of InetAddress.getAllByName(), and the
		// JDK lists IPv4 addresses first by default, so an A record for a public address and
		// an AAAA record for ::1 give this order
		final InetAddress local = InetAddress.getByName(localAddress);
		final InetAddress refusing = InetAddress.getByName(REFUSING_PUBLIC_ADDRESS);
		final TestServer internal = startServer(local, jsonResponse(INTERNAL_BODY));
		network.addresses(REFUSING_PUBLIC_ADDRESS, refusing, local);
		network.refuse(refusing);

		// WHEN
		final Outcome outcome = httpGet(
				"http://%s:%d/internal".formatted(REFUSING_PUBLIC_ADDRESS, internal.port()));

		// THEN
		thenInternalServerNotReached(internal, outcome);
	}

	/**
	 * A simulated network for the HTTP client: a DNS resolver that can give a
	 * host extra addresses, and sockets that can route a connection for an
	 * address to another address, or refuse it.
	 *
	 * <p>
	 * Hosts without extra addresses resolve with
	 * {@link SystemDefaultDnsResolver}, as in production. Every connection the
	 * client makes is recorded, with the address the client asked for.
	 * </p>
	 */
	private static final class SimulatedNetwork implements DnsResolver, DetachedSocketFactory {

		private final Map<String, InetAddress[]> addresses = new ConcurrentHashMap<>();
		private final Map<InetAddress, InetAddress> routes = new ConcurrentHashMap<>();
		private final Set<InetAddress> refused = ConcurrentHashMap.newKeySet();
		private final List<InetSocketAddress> connections = new CopyOnWriteArrayList<>();

		/**
		 * Give a host name a list of addresses.
		 *
		 * @param host
		 *        the host name
		 * @param addrs
		 *        the addresses, in resolution order
		 */
		private void addresses(String host, InetAddress... addrs) {
			addresses.put(host, addrs);
		}

		/**
		 * Route connections for an address to another address.
		 *
		 * @param addr
		 *        the address the client connects to
		 * @param to
		 *        the address to actually connect to
		 */
		private void route(InetAddress addr, InetAddress to) {
			routes.put(addr, to);
		}

		/**
		 * Refuse connections for an address.
		 *
		 * @param addr
		 *        the address
		 */
		private void refuse(InetAddress addr) {
			refused.add(addr);
		}

		/**
		 * Get the connections made, with the address the client asked for.
		 *
		 * @return the connections
		 */
		private List<InetSocketAddress> connections() {
			return connections;
		}

		@Override
		public InetAddress[] resolve(String host) throws UnknownHostException {
			InetAddress[] addrs = addresses.get(host);
			return (addrs != null ? addrs.clone() : SystemDefaultDnsResolver.INSTANCE.resolve(host));
		}

		@Override
		public String resolveCanonicalHostname(String host) throws UnknownHostException {
			return SystemDefaultDnsResolver.INSTANCE.resolveCanonicalHostname(host);
		}

		@Override
		public Socket create(@Nullable Proxy proxy) throws IOException {
			return new Socket() {

				@Override
				public void connect(SocketAddress endpoint, int timeout) throws IOException {
					final InetSocketAddress dest = (InetSocketAddress) endpoint;
					connections.add(dest);
					if ( refused.contains(dest.getAddress()) ) {
						throw new ConnectException("Connection refused (simulated): " + dest);
					}
					final InetAddress route = routes.get(dest.getAddress());
					super.connect(route != null ? new InetSocketAddress(route, dest.getPort()) : dest,
							timeout);
				}

			};
		}

	}

}
