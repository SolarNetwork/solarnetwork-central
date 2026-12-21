/* ==================================================================
 * MockRestClient.java - 7/12/2026 11:47:46 am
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

package net.solarnetwork.central.test;

import static net.solarnetwork.codec.jackson.JsonUtils.JSON_OBJECT_MAPPER;
import static net.solarnetwork.util.ObjectUtils.requireNonNullArgument;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import java.io.IOException;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.jspecify.annotations.Nullable;
import org.springframework.http.MediaType;
import org.springframework.http.client.ClientHttpRequest;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.mock.http.client.MockClientHttpRequest;
import org.springframework.test.web.client.ExpectedCount;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.client.ResponseCreator;
import org.springframework.test.web.client.response.MockRestResponseCreators;
import org.springframework.web.client.RestClient;

/**
 * A {@link RestClient} bound to a {@link MockRestServiceServer} that records
 * every request it makes.
 *
 * <p>
 * This is meant to replace a mocked {@code RestOperations} in tests: the
 * responses configured with {@link #respondJson(Object)} or
 * {@link #respond(ResponseCreator)} take the place of stubbing
 * {@code exchange()}, and {@link #requests()} or {@link #request()} take the
 * place of capturing its arguments. Because the requests go through a real
 * {@code RestClient}, the message conversion, status handling and error
 * handling all run as they do in production.
 * </p>
 *
 * <p>
 * Responses are used in the order they are configured, and the last one is
 * repeated for any further requests, like a Mockito stub configured with
 * several {@code willReturn()} values. A request made when no response is
 * configured is still recorded, and then fails with an {@link AssertionError}.
 * </p>
 *
 * <pre>{@code
 * MockRestClient http = MockRestClient.create();
 * var service = new MyService(http.client());
 * http.respondJson(dataJson);
 *
 * service.doSomething();
 *
 * then(http.request()).returns(HttpMethod.GET, from(HttpRequest::getMethod)).returns(expectedUri,
 * 		from(HttpRequest::getURI));
 * }</pre>
 *
 * <p>
 * A client derived from {@link #client()} with {@link RestClient#mutate()}
 * keeps using the mock server, so code that adds its own interceptors is
 * covered as well.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
public final class MockRestClient {

	private final RestClient client;
	private final List<MockClientHttpRequest> requests = new CopyOnWriteArrayList<>();
	private final Deque<ResponseCreator> responses = new ArrayDeque<>(4);

	private MockRestClient(RestClient.Builder builder) {
		super();
		MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
		this.client = builder.build();
		server.expect(ExpectedCount.manyTimes(), this::record).andRespond(this::nextResponse);
	}

	/**
	 * Create a new instance with a default {@link RestClient} builder.
	 *
	 * @return the new instance
	 */
	public static MockRestClient create() {
		return create(RestClient.builder());
	}

	/**
	 * Create a new instance from a {@link RestClient} builder.
	 *
	 * <p>
	 * Use this to test with a client configured like a production one, for
	 * example with extra message converters. The builder's request factory is
	 * replaced by the mock server's.
	 * </p>
	 *
	 * @param builder
	 *        the builder to create the client with
	 * @return the new instance
	 * @throws IllegalArgumentException
	 *         if {@code builder} is {@code null}
	 */
	public static MockRestClient create(RestClient.Builder builder) {
		return new MockRestClient(requireNonNullArgument(builder, "builder"));
	}

	private void record(ClientHttpRequest request) {
		if ( !(request instanceof MockClientHttpRequest req) ) {
			throw new AssertionError("Unexpected request type: " + request.getClass().getName());
		}
		requests.add(req);
	}

	private ClientHttpResponse nextResponse(@Nullable ClientHttpRequest request) throws IOException {
		final ResponseCreator creator;
		synchronized ( responses ) {
			creator = (responses.size() > 1 ? responses.poll() : responses.peek());
		}
		if ( creator == null ) {
			throw new AssertionError("No response configured for request %s"
					.formatted(request != null ? request.getMethod() + " " + request.getURI() : null));
		}
		return creator.createResponse(request);
	}

	/**
	 * Get the client.
	 *
	 * @return the client, bound to the mock server
	 */
	public RestClient client() {
		return client;
	}

	/**
	 * Add a response.
	 *
	 * <p>
	 * Use the {@link MockRestResponseCreators} methods to create responses, for
	 * example {@code withStatus(HttpStatus.FORBIDDEN)} for an error status or
	 * {@code withException(new IOException())} for a communication error.
	 * </p>
	 *
	 * @param response
	 *        the response to add
	 * @return this instance, for chaining
	 * @throws IllegalArgumentException
	 *         if {@code response} is {@code null}
	 */
	public MockRestClient respond(ResponseCreator response) {
		requireNonNullArgument(response, "response");
		synchronized ( responses ) {
			responses.add(response);
		}
		return this;
	}

	/**
	 * Add a successful JSON response.
	 *
	 * <p>
	 * The response has a {@code 200} status and an {@code application/json}
	 * content type. A {@code String} body is used as-is, so it can hold JSON
	 * loaded from a resource, or plain text for a client asking for a
	 * {@code String}. Any other body, such as a {@code JsonNode} or a
	 * {@code Map}, is serialized as JSON. A {@code null} body gives a response
	 * without content.
	 * </p>
	 *
	 * @param body
	 *        the response body
	 * @return this instance, for chaining
	 */
	public MockRestClient respondJson(@Nullable Object body) {
		if ( body == null ) {
			return respond(withSuccess());
		}
		String json = (body instanceof String s ? s : JSON_OBJECT_MAPPER.writeValueAsString(body));
		return respond(withSuccess(json, MediaType.APPLICATION_JSON));
	}

	/**
	 * Get all the requests made so far.
	 *
	 * @return the requests, in the order they were made
	 */
	public List<MockClientHttpRequest> requests() {
		return List.copyOf(requests);
	}

	/**
	 * Get the only request made so far.
	 *
	 * @return the request
	 * @throws AssertionError
	 *         if not exactly one request was made
	 */
	public MockClientHttpRequest request() {
		List<MockClientHttpRequest> all = requests();
		if ( all.size() != 1 ) {
			throw new AssertionError("Expected 1 request but %d were made".formatted(all.size()));
		}
		return all.getFirst();
	}

	/**
	 * Get a request by its position.
	 *
	 * @param index
	 *        the position of the request, starting from {@code 0}
	 * @return the request
	 * @throws AssertionError
	 *         if fewer than {@code index + 1} requests were made
	 */
	public MockClientHttpRequest request(int index) {
		List<MockClientHttpRequest> all = requests();
		if ( index < 0 || index >= all.size() ) {
			throw new AssertionError(
					"Request %d not available: %d were made".formatted(index, all.size()));
		}
		return all.get(index);
	}

}
