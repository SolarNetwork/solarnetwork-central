/* ==================================================================
 * MockRestClientTests.java - 7/12/2026 11:47:46 am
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

package net.solarnetwork.central.test.test;

import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static net.solarnetwork.central.test.CommonTestUtils.randomString;
import static net.solarnetwork.codec.jackson.JsonUtils.JSON_OBJECT_MAPPER;
import static org.assertj.core.api.BDDAssertions.from;
import static org.assertj.core.api.BDDAssertions.then;
import static org.assertj.core.api.BDDAssertions.thenThrownBy;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import java.io.IOException;
import java.net.URI;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.http.client.MockClientHttpRequest;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import net.solarnetwork.central.test.MockRestClient;
import tools.jackson.databind.JsonNode;

/**
 * Test cases for the {@link MockRestClient} class.
 *
 * @author matt
 * @version 1.0
 */
public class MockRestClientTests {

	/** A JSON object to send and receive. */
	public record Thing(String name, long value) {

	}

	private MockRestClient http;

	@BeforeEach
	public void setup() {
		http = MockRestClient.create();
	}

	private static URI randomUri() {
		return URI.create("http://example.com/" + randomString());
	}

	@Test
	public void respondJson_object() {
		// GIVEN
		final Thing thing = new Thing(randomString(), randomLong());
		http.respondJson(thing);

		final URI uri = randomUri();

		// WHEN
		Thing result = http.client().get().uri(uri).retrieve().body(Thing.class);

		// THEN
		// @formatter:off
		then(result)
			.as("Object body serialized as JSON and decoded")
			.isEqualTo(thing)
			;
		then(http.request())
			.as("Request method recorded")
			.returns(HttpMethod.GET, from(HttpRequest::getMethod))
			.as("Request URI recorded")
			.returns(uri, from(HttpRequest::getURI))
			;
		// @formatter:on
	}

	@Test
	public void respondJson_string() {
		// GIVEN
		final String json = """
				{"name":"%s","value":%d}""".formatted(randomString(), randomLong());
		http.respondJson(json);

		final URI uri1 = randomUri();
		final URI uri2 = randomUri();

		// WHEN
		JsonNode result1 = http.client().get().uri(uri1).retrieve().body(JsonNode.class);
		String result2 = http.client().get().uri(uri2).retrieve().body(String.class);

		// THEN
		// @formatter:off
		then(result1)
			.as("String body decoded as JSON")
			.isEqualTo(JSON_OBJECT_MAPPER.readTree(json))
			;
		then(result2)
			.as("String body returned as-is, and the only response repeated")
			.isEqualTo(json)
			;
		then(http.requests())
			.as("Both requests recorded in order")
			.extracting(HttpRequest::getURI)
			.containsExactly(uri1, uri2)
			;
		// @formatter:on
	}

	@Test
	public void respondJson_null() {
		// GIVEN
		http.respondJson(null);

		// WHEN
		ResponseEntity<String> result = http.client().get().uri(randomUri()).retrieve()
				.toEntity(String.class);

		// THEN
		// @formatter:off
		then(result)
			.as("Status is OK")
			.returns(HttpStatus.OK, from(ResponseEntity::getStatusCode))
			.as("No body")
			.returns(null, from(ResponseEntity::getBody))
			;
		// @formatter:on
	}

	@Test
	public void respond_sequence() {
		// GIVEN
		final String one = randomString();
		final String two = randomString();
		// @formatter:off
		http.respond(withSuccess(one, MediaType.TEXT_PLAIN))
			.respond(withSuccess(two, MediaType.TEXT_PLAIN))
			;
		// @formatter:on

		final URI uri = randomUri();

		// WHEN
		String result1 = http.client().get().uri(uri).retrieve().body(String.class);
		String result2 = http.client().get().uri(uri).retrieve().body(String.class);
		String result3 = http.client().get().uri(uri).retrieve().body(String.class);

		// THEN
		// @formatter:off
		then(List.of(result1, result2, result3))
			.as("Responses used in order, and the last one repeated")
			.containsExactly(one, two, two)
			;
		then(http.requests())
			.as("All requests recorded")
			.hasSize(3)
			;
		// @formatter:on
	}

	@Test
	public void request_postBodyAndHeaders() {
		// GIVEN
		http.respondJson(null);

		final URI uri = randomUri();
		final Thing thing = new Thing(randomString(), randomLong());
		final String headerValue = randomString();

		// WHEN
		// @formatter:off
		http.client().post()
			.uri(uri)
			.header("X-Test", headerValue)
			.contentType(MediaType.APPLICATION_JSON)
			.body(thing)
			.retrieve()
			.toBodilessEntity()
			;
		// @formatter:on

		// THEN
		MockClientHttpRequest req = http.request();
		// @formatter:off
		then(req)
			.as("Request method recorded")
			.returns(HttpMethod.POST, from(HttpRequest::getMethod))
			.as("Request URI recorded")
			.returns(uri, from(HttpRequest::getURI))
			;
		then(req.getHeaders())
			.as("Request header recorded")
			.returns(headerValue, from(h -> h.getFirst("X-Test")))
			.as("Content type recorded")
			.returns(MediaType.APPLICATION_JSON, from(h -> h.getContentType()))
			;
		then(JSON_OBJECT_MAPPER.readValue(req.getBodyAsString(), Thing.class))
			.as("Request body recorded")
			.isEqualTo(thing)
			;
		// @formatter:on
	}

	@Test
	public void respond_errorStatus() {
		// GIVEN
		http.respond(withStatus(HttpStatus.FORBIDDEN));

		final URI uri = randomUri();

		// WHEN
		// @formatter:off
		thenThrownBy(() -> http.client().get().uri(uri).retrieve().body(String.class))
			.as("Error status thrown by the client's status handling")
			.isInstanceOf(HttpClientErrorException.Forbidden.class)
			;
		then(http.request())
			.as("Request recorded")
			.returns(uri, from(HttpRequest::getURI))
			;
		// @formatter:on
	}

	@Test
	public void respond_ioException() {
		// GIVEN
		final IOException err = new IOException("Test connection failure");
		http.respond(withException(err));

		// WHEN
		// @formatter:off
		thenThrownBy(() -> http.client().get().uri(randomUri()).retrieve().body(String.class))
			.as("IOException wrapped by the client")
			.isInstanceOf(ResourceAccessException.class)
			.cause()
			.as("Cause is the response exception")
			.isSameAs(err)
			;
		then(http.requests())
			.as("Request recorded")
			.hasSize(1)
			;
		// @formatter:on
	}

	@Test
	public void respond_none() {
		// GIVEN
		final URI uri = randomUri();

		// WHEN
		// @formatter:off
		thenThrownBy(() -> http.client().get().uri(uri).retrieve().body(String.class))
			.as("Request without a response fails the test")
			.isInstanceOf(AssertionError.class)
			.hasMessageContaining("No response configured")
			.hasMessageContaining(uri.toString())
			;
		then(http.request())
			.as("Request recorded")
			.returns(uri, from(HttpRequest::getURI))
			;
		// @formatter:on
	}

	@Test
	public void request_none() {
		// @formatter:off
		thenThrownBy(() -> http.request())
			.as("No request made")
			.isInstanceOf(AssertionError.class)
			.hasMessage("Expected 1 request but 0 were made")
			;
		// @formatter:on
	}

	@Test
	public void request_many() {
		// GIVEN
		http.respondJson(null);

		// WHEN
		http.client().get().uri(randomUri()).retrieve().toBodilessEntity();
		http.client().get().uri(randomUri()).retrieve().toBodilessEntity();

		// THEN
		// @formatter:off
		thenThrownBy(() -> http.request())
			.as("More than one request made")
			.isInstanceOf(AssertionError.class)
			.hasMessage("Expected 1 request but 2 were made")
			;
		// @formatter:on
	}

	@Test
	public void request_index() {
		// GIVEN
		http.respondJson(null);

		final URI uri1 = randomUri();
		final URI uri2 = randomUri();

		// WHEN
		http.client().get().uri(uri1).retrieve().toBodilessEntity();
		http.client().get().uri(uri2).retrieve().toBodilessEntity();

		// THEN
		// @formatter:off
		then(http.request(0))
			.as("First request")
			.returns(uri1, from(HttpRequest::getURI))
			;
		then(http.request(1))
			.as("Second request")
			.returns(uri2, from(HttpRequest::getURI))
			;
		thenThrownBy(() -> http.request(2))
			.as("Request not made")
			.isInstanceOf(AssertionError.class)
			.hasMessage("Request 2 not available: 2 were made")
			;
		// @formatter:on
	}

	@Test
	public void create_builder() {
		// GIVEN
		final String headerValue = randomString();
		http = MockRestClient.create(RestClient.builder().defaultHeader("X-Default", headerValue));
		http.respondJson(null);

		// WHEN
		http.client().get().uri(randomUri()).retrieve().toBodilessEntity();

		// THEN
		// @formatter:off
		then(http.request().getHeaders())
			.as("Builder configuration used by the client")
			.returns(headerValue, from(h -> h.getFirst("X-Default")))
			;
		// @formatter:on
	}

	@Test
	public void mutate_interceptor() {
		// GIVEN
		http.respondJson(null);

		final String headerValue = randomString();
		// @formatter:off
		final RestClient client = http.client().mutate()
			.requestInterceptor((req, body, exec) -> {
				req.getHeaders().add("X-Intercepted", headerValue);
				return exec.execute(req, body);
			})
			.build();
		// @formatter:on

		final URI uri = randomUri();

		// WHEN
		client.get().uri(uri).retrieve().toBodilessEntity();

		// THEN
		// @formatter:off
		then(http.request())
			.as("Request from mutated client recorded")
			.returns(uri, from(HttpRequest::getURI))
			.extracting(MockClientHttpRequest::getHeaders)
			.as("Interceptor header recorded")
			.returns(headerValue, from(h -> h.getFirst("X-Intercepted")))
			;
		// @formatter:on
	}

}
