/* ==================================================================
 * BasicHttpOperationsTests.java - 19/11/2025 10:51:26 am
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

package net.solarnetwork.central.common.http.test;

import static java.nio.charset.StandardCharsets.UTF_8;
import static net.solarnetwork.central.common.http.HttpOperations.uri;
import static net.solarnetwork.central.domain.CommonUserEvents.DURATION_DATA_KEY;
import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static net.solarnetwork.central.test.CommonTestUtils.randomString;
import static net.solarnetwork.codec.jackson.JsonUtils.JSON_OBJECT_MAPPER;
import static org.assertj.core.api.BDDAssertions.and;
import static org.assertj.core.api.BDDAssertions.from;
import static org.assertj.core.api.InstanceOfAssertFactories.map;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.times;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import java.io.IOException;
import java.net.URI;
import java.net.UnknownHostException;
import java.util.List;
import javax.xml.transform.dom.DOMSource;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.converter.StringHttpMessageConverter;
import org.springframework.http.converter.xml.SourceHttpMessageConverter;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.http.client.MockClientHttpRequest;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.UnknownContentTypeException;
import net.solarnetwork.central.biz.UserEventAppenderBiz;
import net.solarnetwork.central.biz.UserServiceAuditor;
import net.solarnetwork.central.common.http.BasicHttpOperations;
import net.solarnetwork.central.common.http.CachableRequestEntity;
import net.solarnetwork.central.common.http.HttpExchange;
import net.solarnetwork.central.common.http.HttpUserEvents;
import net.solarnetwork.central.domain.LogEventInfo;
import net.solarnetwork.central.support.SimpleCache;
import net.solarnetwork.central.test.MockRestClient;
import net.solarnetwork.codec.jackson.JsonUtils;
import net.solarnetwork.domain.Result;
import net.solarnetwork.service.RemoteServiceException;
import tools.jackson.databind.JsonNode;

/**
 * Test cases for the {@link BasicHttpOperations} class.
 * 
 * @author matt
 * @version 1.2
 */
@SuppressWarnings("static-access")
@ExtendWith(MockitoExtension.class)
public class BasicHttpOperationsTests implements HttpUserEvents {

	private static final Logger log = LoggerFactory.getLogger(BasicHttpOperationsTests.class);

	private static final List<String> ERROR_TAGS = List.of("test", "error", "http");
	private static final List<String> OK_TAGS = List.of("test", "http");
	private static final String SERVICE_KEY = "test";

	/**
	 * The {@code Accept} header {@code RestTemplate} sent for a
	 * {@code JsonNode} response, with this module's message converters.
	 */
	private static final String JSON_NODE_ACCEPT = "application/json, application/cbor, application/yaml, application/*+json";

	/**
	 * The {@code Accept} header {@code RestTemplate} sent for a {@code String}
	 * response, with this module's message converters.
	 */
	private static final String STRING_ACCEPT = "text/plain, application/json, application/cbor, application/yaml, application/*+json, */*";

	@Mock
	private UserEventAppenderBiz userEventAppenderBiz;

	@Mock
	private UserServiceAuditor userServiceAuditor;

	@Captor
	private ArgumentCaptor<LogEventInfo> logEventInfoCaptor;

	private MockRestClient http;
	private ConcurrentMap<CachableRequestEntity, SimpleCache<CachableRequestEntity, Result<?>>.CachedValue> cacheStore;
	private BasicHttpOperations ops;

	@BeforeEach
	public void setup() {
		http = MockRestClient.create();
		ops = new BasicHttpOperations(log, userEventAppenderBiz, http.client(), ERROR_TAGS);
		ops.setUserServiceAuditor(userServiceAuditor);
		ops.setUserServiceKey(SERVICE_KEY);

		cacheStore = new ConcurrentHashMap<>(8);
	}

	private static int length(String s) {
		return s.getBytes(UTF_8).length;
	}

	private static Map<String, Object> eventData(LogEventInfo event) {
		return JsonUtils.getStringMap(event.getData());
	}

	@Test
	public void httpGet() {
		// GIVEN
		final Long userId = randomLong();
		final String url = "http://example.com/foo";

		final String resBody = randomString();
		http.respond(withSuccess(resBody, MediaType.TEXT_PLAIN));

		// WHEN
		Result<String> result = ops.httpGet(url, null, null, String.class, userId, null);

		// THEN
		// @formatter:off
		and.then(http.request())
			.as("Request method is GET")
			.returns(HttpMethod.GET, from(HttpRequest::getMethod))
			.as("Request URL as provided")
			.returns(uri(url, null), from(HttpRequest::getURI))
			.extracting(r -> r.getHeaders().getFirst(HttpHeaders.ACCEPT))
			.as("Accept header from the response type, as RestTemplate sent")
			.isEqualTo(STRING_ACCEPT)
			;

		then(userServiceAuditor).should().auditUserService(userId, SERVICE_KEY, length(resBody));

		then(userEventAppenderBiz).should().addEvent(eq(userId), logEventInfoCaptor.capture());
		and.then(logEventInfoCaptor.getValue())
			.as("Event tags from ERROR_TAGS minus 'error'")
			.returns(OK_TAGS.toArray(String[]::new), from(LogEventInfo::getTags))
			.as("Event data is JSON object")
			.extracting(BasicHttpOperationsTests::eventData, map(String.class, Object.class))
			.as("Has expected number of properties")
			.hasSize(6)
			.as("Event data values")
			.containsAllEntriesOf(Map.of(
						HTTP_METHOD_DATA_KEY, HttpMethod.GET.toString(),
						HTTP_URI_DATA_KEY, url,
						HTTP_STATUS_CODE_DATA_KEY, 200,
						HTTP_RESPONSE_BODY_DATA_KEY, resBody,
						HTTP_RESPONSE_BODY_LENGTH_DATA_KEY, length(resBody)
					))
			.as("Duration populated")
			.hasEntrySatisfying(DURATION_DATA_KEY, o -> {
				and.then(o)
					.asInstanceOf(InstanceOfAssertFactories.type(Number.class))
					.satisfies(n -> {
						and.then(n.longValue())
							.as("Duration is >= 0")
							.isGreaterThanOrEqualTo(0L)
							;
					})
					;
			})
			;
		then(userEventAppenderBiz).shouldHaveNoMoreInteractions();

		and.then(result)
			.as("Result provided")
			.isNotNull()
			.as("Result data from HTTP response body")
			.returns(resBody, from(Result::getData))
			;
		// @formatter:on
	}

	@Test
	public void httpGet_noUser() {
		// GIVEN
		final String url = "http://example.com/foo";

		final String resBody = randomString();
		http.respond(withSuccess(resBody, MediaType.TEXT_PLAIN));

		// WHEN
		Result<String> result = ops.httpGet(url, null, null, String.class, null, null);

		// THEN
		// @formatter:off
		and.then(http.requests())
			.as("Request made")
			.hasSize(1)
			;

		then(userServiceAuditor).shouldHaveNoInteractions();
		then(userEventAppenderBiz).shouldHaveNoInteractions();

		and.then(result)
			.as("Result data from HTTP response body")
			.returns(resBody, from(Result::getData))
			;
		// @formatter:on
	}

	@Test
	public void httpGet_lengthTrackedPerRequest() {
		// GIVEN
		final Long userId = randomLong();
		final String url = "http://example.com/foo";

		final String resBody1 = randomString();
		final String resBody2 = randomString() + randomString();
		// @formatter:off
		http.respond(withSuccess(resBody1, MediaType.TEXT_PLAIN))
			.respond(withSuccess(resBody2, MediaType.TEXT_PLAIN))
			;
		// @formatter:on

		// WHEN
		ops.httpGet(url, null, null, String.class, userId, null);
		ops.httpGet(url, null, null, String.class, userId, null);

		// THEN
		// @formatter:off
		then(userServiceAuditor).should().auditUserService(userId, SERVICE_KEY, length(resBody1));
		then(userServiceAuditor).should().auditUserService(userId, SERVICE_KEY, length(resBody2));
		then(userServiceAuditor).shouldHaveNoMoreInteractions();

		then(userEventAppenderBiz).should(times(2)).addEvent(eq(userId),
				logEventInfoCaptor.capture());
		and.then(logEventInfoCaptor.getAllValues())
			.as("Each event has the length of its own response")
			.extracting(e -> eventData(e).get(HTTP_RESPONSE_BODY_LENGTH_DATA_KEY))
			.containsExactly(length(resBody1), length(resBody2))
			;
		// @formatter:on
	}

	@Test
	public void httpGet_cacheMiss() {
		// GIVEN
		ops.setHttpCache(new SimpleCache<>("test", cacheStore));

		final Long userId = randomLong();
		final String url = "http://example.com/foo";

		final String resBody = randomString();
		http.respond(withSuccess(resBody, MediaType.TEXT_PLAIN));

		// WHEN
		Result<String> result = ops.httpGet(url, null, null, String.class, userId, null);

		// THEN
		// @formatter:off
		and.then(http.request())
			.as("Request URL as provided")
			.returns(uri(url, null), from(HttpRequest::getURI))
			;

		and.then(result)
			.as("Result provided")
			.isNotNull()
			.as("Result data from HTTP response body")
			.returns(resBody, from(Result::getData))
			;
		
		and.then(cacheStore)
			.as("Response was cached")
			.hasSize(1)
			;
		// @formatter:on
	}

	@Test
	public void httpGet_cacheHit() {
		// GIVEN
		ops.setHttpCache(new SimpleCache<>("test", cacheStore));

		final Long userId = randomLong();
		final String url = "http://example.com/foo";

		final String resBody = randomString();
		http.respond(withSuccess(resBody, MediaType.TEXT_PLAIN));

		// WHEN
		Result<String> result = ops.httpGet(url, null, null, String.class, userId, null); // cache miss
		Result<String> result2 = ops.httpGet(url, null, null, String.class, userId, null); // should be cache hit

		// THEN
		// @formatter:off
		and.then(http.request())
			.as("Only one request made, because of cache hit")
			.returns(uri(url, null), from(HttpRequest::getURI))
			;

		and.then(result)
			.as("Result provided")
			.isNotNull()
			.as("Result data from HTTP response body")
			.returns(resBody, from(Result::getData))
			;
		
		and.then(result2)
			.as("2nd result returned from cache")
			.isSameAs(result)
			;
		
		and.then(cacheStore)
			.as("Response was cached")
			.hasSize(1)
			;
		// @formatter:on
	}

	@Test
	public void http_jsonResponse() {
		// GIVEN
		final Long userId = randomLong();
		final URI uri = URI.create("http://example.com/foo");

		final JsonNode resBody = JSON_OBJECT_MAPPER.createObjectNode().put("name", randomString());
		http.respondJson(resBody);

		// WHEN
		HttpExchange<Object, JsonNode> result = ops.http(HttpMethod.GET, uri, null, null, JsonNode.class,
				userId, null);

		// THEN
		// @formatter:off
		and.then(http.request())
			.as("Request URL as provided")
			.returns(uri, from(HttpRequest::getURI))
			.extracting(r -> r.getHeaders().getFirst(HttpHeaders.ACCEPT))
			.as("Accept header from the response type, as RestTemplate sent")
			.isEqualTo(JSON_NODE_ACCEPT)
			;

		and.then(result.response())
			.as("Response status")
			.returns(HttpStatus.OK, from(ResponseEntity::getStatusCode))
			.as("Response body decoded from JSON")
			.returns(resBody, from(ResponseEntity::getBody))
			;
		// @formatter:on
	}

	@Test
	public void http_acceptProvided() {
		// GIVEN
		final Long userId = randomLong();
		final URI uri = URI.create("http://example.com/foo");

		final HttpHeaders headers = new HttpHeaders();
		headers.setAccept(List.of(MediaType.parseMediaType("text/csv")));

		http.respond(withSuccess(randomString(), MediaType.parseMediaType("text/csv")));

		// WHEN
		ops.http(HttpMethod.GET, uri, headers, null, String.class, userId, null);

		// THEN
		// @formatter:off
		and.then(http.request().getHeaders().get(HttpHeaders.ACCEPT))
			.as("Accept header as provided")
			.containsExactly("text/csv")
			;
		// @formatter:on
	}

	@Test
	public void acceptMediaTypes_converters() {
		// GIVEN
		final var converters = List.of(new SourceHttpMessageConverter<>(),
				new StringHttpMessageConverter());

		// WHEN
		List<MediaType> xml = BasicHttpOperations.acceptMediaTypes(DOMSource.class, converters);
		List<MediaType> string = BasicHttpOperations.acceptMediaTypes(String.class, converters);
		List<MediaType> other = BasicHttpOperations.acceptMediaTypes(Long.class, converters);

		// THEN
		// @formatter:off
		and.then(xml)
			.as("Media types of the converters that read the type, without charset, most specific first")
			.containsExactly(MediaType.APPLICATION_XML, MediaType.TEXT_XML,
					MediaType.parseMediaType("application/*+xml"))
			;
		and.then(string)
			.as("Media types of the one converter that reads the type")
			.containsExactly(MediaType.TEXT_PLAIN, MediaType.ALL)
			;
		and.then(other)
			.as("No media types when no converter reads the type")
			.isEmpty()
			;
		// @formatter:on
	}

	@Test
	public void http_postJson_noResponseBody() {
		// GIVEN
		final Long userId = randomLong();
		final URI uri = URI.create("http://example.com/foo");

		final String headerValue = randomString();
		final HttpHeaders headers = new HttpHeaders();
		headers.setContentType(MediaType.APPLICATION_JSON);
		headers.add("X-Test", headerValue);

		final Map<String, Object> body = Map.of("name", randomString());

		http.respondJson(null);

		// WHEN
		HttpExchange<Map<String, Object>, Void> result = ops.http(HttpMethod.POST, uri, headers, body,
				Void.class, userId, null);

		// THEN
		final MockClientHttpRequest req = http.request();
		// @formatter:off
		and.then(req)
			.as("Request method is POST")
			.returns(HttpMethod.POST, from(HttpRequest::getMethod))
			.as("Request URL as provided")
			.returns(uri, from(HttpRequest::getURI))
			;
		and.then(req.getHeaders())
			.as("Content type as provided")
			.returns(MediaType.APPLICATION_JSON, from(HttpHeaders::getContentType))
			.as("Header as provided")
			.returns(headerValue, from(h -> h.getFirst("X-Test")))
			;
		and.then(JsonUtils.getStringMap(req.getBodyAsString()))
			.as("Request body encoded as JSON")
			.isEqualTo(body)
			;

		then(userEventAppenderBiz).should().addEvent(eq(userId), logEventInfoCaptor.capture());
		and.then(logEventInfoCaptor.getValue())
			.as("Event tags from ERROR_TAGS minus 'error'")
			.returns(OK_TAGS.toArray(String[]::new), from(LogEventInfo::getTags))
			.extracting(BasicHttpOperationsTests::eventData, map(String.class, Object.class))
			.as("Event data values")
			.containsAllEntriesOf(Map.of(
						HTTP_METHOD_DATA_KEY, HttpMethod.POST.toString(),
						HTTP_URI_DATA_KEY, uri.toString(),
						HTTP_BODY_DATA_KEY, body,
						HTTP_STATUS_CODE_DATA_KEY, 200,
						HTTP_RESPONSE_BODY_LENGTH_DATA_KEY, 0
					))
			.as("No response body")
			.doesNotContainKey(HTTP_RESPONSE_BODY_DATA_KEY)
			;

		and.then(result.response())
			.as("Response status")
			.returns(HttpStatus.OK, from(ResponseEntity::getStatusCode))
			.as("No response body")
			.returns(false, from(ResponseEntity::hasBody))
			;
		// @formatter:on
	}

	@Test
	public void http_errorStatus() {
		// GIVEN
		final Long userId = randomLong();
		final URI uri = URI.create("http://example.com/foo");

		final String resBody = """
				{"error":"%s"}""".formatted(randomString());
		http.respond(
				withStatus(HttpStatus.FORBIDDEN).contentType(MediaType.APPLICATION_JSON).body(resBody));

		// WHEN
		// @formatter:off
		and.thenThrownBy(() -> ops.http(HttpMethod.GET, uri, null, null, JsonNode.class, userId, null))
			.as("Error status thrown as remote service exception")
			.isInstanceOf(RemoteServiceException.class)
			.hasMessageContaining("403")
			.cause()
			.as("Cause is the client's status exception")
			.isInstanceOf(HttpClientErrorException.Forbidden.class)
			;

		// THEN
		then(userServiceAuditor).should().auditUserService(userId, SERVICE_KEY, length(resBody));

		then(userEventAppenderBiz).should().addEvent(eq(userId), logEventInfoCaptor.capture());
		and.then(logEventInfoCaptor.getValue())
			.as("Error event tags")
			.returns(ERROR_TAGS.toArray(String[]::new), from(LogEventInfo::getTags))
			.as("Error event message")
			.returns("Invalid HTTP status returned: 403 FORBIDDEN", from(LogEventInfo::getMessage))
			.extracting(BasicHttpOperationsTests::eventData, map(String.class, Object.class))
			.as("Event data values")
			.containsAllEntriesOf(Map.of(
						HTTP_STATUS_CODE_DATA_KEY, 403,
						HTTP_RESPONSE_BODY_DATA_KEY, resBody,
						HTTP_RESPONSE_BODY_LENGTH_DATA_KEY, length(resBody)
					))
			;
		// @formatter:on
	}

	@Test
	public void http_ioException() {
		// GIVEN
		final Long userId = randomLong();
		final URI uri = URI.create("http://example.com/foo");

		http.respond(withException(new IOException("Test connection failure")));

		// WHEN
		// @formatter:off
		and.thenThrownBy(() -> ops.http(HttpMethod.GET, uri, null, null, JsonNode.class, userId, null))
			.as("Communication error thrown as remote service exception")
			.isInstanceOf(RemoteServiceException.class)
			.hasMessageContaining("communication error")
			.cause()
			.as("Cause is the client's communication exception")
			.isInstanceOf(ResourceAccessException.class)
			;

		// THEN
		then(userServiceAuditor).should().auditUserService(userId, SERVICE_KEY, 0);

		then(userEventAppenderBiz).should().addEvent(eq(userId), logEventInfoCaptor.capture());
		and.then(logEventInfoCaptor.getValue())
			.as("Error event tags")
			.returns(ERROR_TAGS.toArray(String[]::new), from(LogEventInfo::getTags))
			.as("Error event message")
			.satisfies(e -> {
				and.then(e.getMessage())
					.startsWith("Communication error:")
					.contains("Test connection failure")
					;
			})
			.extracting(BasicHttpOperationsTests::eventData, map(String.class, Object.class))
			.as("No status code")
			.doesNotContainKey(HTTP_STATUS_CODE_DATA_KEY)
			.as("No response body")
			.containsEntry(HTTP_RESPONSE_BODY_LENGTH_DATA_KEY, 0)
			;
		// @formatter:on
	}

	@Test
	public void http_unknownContentType() {
		// GIVEN
		final Long userId = randomLong();
		final URI uri = URI.create("http://example.com/foo");

		final String resBody = "<html><body>%s</body></html>".formatted(randomString());
		http.respond(withSuccess(resBody, MediaType.TEXT_HTML));

		// WHEN
		// @formatter:off
		and.thenThrownBy(() -> ops.http(HttpMethod.GET, uri, null, null, JsonNode.class, userId, null))
			.as("Unsupported content type thrown as remote service exception")
			.isInstanceOf(RemoteServiceException.class)
			.hasMessageContaining("text/html")
			.cause()
			.as("Cause is the client's content type exception")
			.isInstanceOf(UnknownContentTypeException.class)
			;

		// THEN
		then(userEventAppenderBiz).should().addEvent(eq(userId), logEventInfoCaptor.capture());
		and.then(logEventInfoCaptor.getValue())
			.as("Error event tags")
			.returns(ERROR_TAGS.toArray(String[]::new), from(LogEventInfo::getTags))
			.as("Error event message")
			.returns("Invalid HTTP Content-Type returned: text/html", from(LogEventInfo::getMessage))
			.extracting(BasicHttpOperationsTests::eventData, map(String.class, Object.class))
			.as("Status code")
			.containsEntry(HTTP_STATUS_CODE_DATA_KEY, 200)
			;
		// @formatter:on
	}

	@ParameterizedTest
	@ValueSource(strings = {
	// @formatter:off
			"127.0.0.1",
			"localhost",
			"[::1]",
			"169.254.169.254",
			"10.0.0.1",
			"192.168.1.1",
			"0.0.0.0",          // any-local
			"0",                // any-local
			"[::]",             // any-local
			"[fd00:ec2::254]",  // IPv6 unique local
			"[fc00::1]",        // IPv6 unique local
			"100.64.0.1",       // shared address space
			"198.18.0.1",       // benchmarking
			"[::7f00:1]",       // IPv4-compatible IPv6 of 127.0.0.1
			"[64:ff9b::a00:1]", // NAT64 of 10.0.0.1
			// @formatter:on
	})
	public void httpGet_internalHost_notAllowed(String host) {
		// GIVEN
		final Long userId = randomLong();
		final String url = "http://%s/foo".formatted(host);

		// WHEN
		// @formatter:off
		and.thenThrownBy(() -> ops.httpGet(url, null, null, String.class, userId, null))
			.as("Request to internal host rejected")
			.isInstanceOf(IllegalArgumentException.class)
			.hasMessageContaining("is not allowed")
			;

		// THEN
		and.then(http.requests())
			.as("No request made")
			.isEmpty()
			;
		// @formatter:on
	}

	@ParameterizedTest
	@ValueSource(strings = { "203.0.113.10", "100.128.0.1", "[2606:4700:4700::1111]" })
	public void httpGet_publicHost_allowed(String host) {
		// GIVEN
		final Long userId = randomLong();
		final String url = "http://%s/foo".formatted(host);

		final String resBody = randomString();
		http.respond(withSuccess(resBody, MediaType.TEXT_PLAIN));

		// WHEN
		Result<String> result = ops.httpGet(url, null, null, String.class, userId, null);

		// THEN
		// @formatter:off
		and.then(result)
			.as("Result data from HTTP response body")
			.returns(resBody, from(Result::getData))
			;
		// @formatter:on
	}

	@Test
	public void httpGet_unknownHost() {
		// GIVEN
		final Long userId = randomLong();

		// a label of a DNS name is limited to 63 characters, so this fails without a DNS query
		final String host = "x".repeat(64) + ".invalid";
		final String url = "http://%s/foo".formatted(host);

		// WHEN
		// @formatter:off
		and.thenThrownBy(() -> ops.httpGet(url, null, null, String.class, userId, null))
			.as("Unknown host thrown as remote service exception, like other communication errors")
			.isInstanceOf(RemoteServiceException.class)
			.hasMessage("HTTP request failed because of a communication error: Unknown host [%s]", host)
			.as("Root cause is an IO exception, so callers can tell the request can be tried again")
			.hasRootCauseInstanceOf(UnknownHostException.class)
			;

		// THEN
		and.then(http.requests())
			.as("No request made")
			.isEmpty()
			;

		then(userEventAppenderBiz).should().addEvent(eq(userId), logEventInfoCaptor.capture());
		and.then(logEventInfoCaptor.getValue())
			.as("Error event tags")
			.returns(ERROR_TAGS.toArray(String[]::new), from(LogEventInfo::getTags))
			.as("Error event message")
			.returns("Communication error: Unknown host [%s]".formatted(host), from(LogEventInfo::getMessage))
			.extracting(BasicHttpOperationsTests::eventData, map(String.class, Object.class))
			.as("Has the URL")
			.containsEntry(HTTP_URI_DATA_KEY, url)
			;
		// @formatter:on
	}

}
