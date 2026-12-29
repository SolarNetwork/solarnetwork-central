/* ==================================================================
 * WebUtilsTests.java - 28/05/2024 10:43:38 am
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

package net.solarnetwork.central.web.test;

import static org.assertj.core.api.BDDAssertions.and;
import static org.assertj.core.api.BDDAssertions.thenThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.internal.verification.VerificationModeFactory.times;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;
import org.apache.catalina.connector.ClientAbortException;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.slf4j.Logger;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.TransientDataAccessResourceException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.context.request.async.AsyncRequestNotUsableException;
import net.solarnetwork.central.support.OutputSerializationSupportContext;
import net.solarnetwork.central.web.IncompleteResponseException;
import net.solarnetwork.central.web.WebUtils;
import net.solarnetwork.codec.PropertySerializerRegistrar;
import net.solarnetwork.codec.jackson.CborUtils;
import net.solarnetwork.codec.jackson.JsonUtils;
import net.solarnetwork.dao.FilteredResultsProcessor;
import tools.jackson.databind.ValueSerializer;

/**
 * Test cases for the {@link WebUtils} class.
 * 
 * @author matt
 * @version 1.2
 */
@SuppressWarnings("static-access")
@ExtendWith(MockitoExtension.class)
public class WebUtilsTests {

	@Mock
	private Logger log;

	@Mock
	private ValueSerializer<Object> serializer;

	@Mock
	private FilteredResultsProcessor<Object> processor;

	@Captor
	private ArgumentCaptor<String> msgCaptor;

	@Test
	public void requestUriWithQueryParameters_params() {
		// GIVEN
		MockHttpServletRequest req = MockMvcRequestBuilders.get("http://example.com/foo/bar?a=1&b=2")
				.buildRequest(null);

		// WHEN
		String uri = WebUtils.requestUriWithQueryParameters(req);

		// THEN
		and.then(uri).as("Result includes query parameters").isEqualTo("/foo/bar?a=1&b=2");
	}

	@Test
	public void requestUriWithQueryParameters_noParams() {
		// GIVEN
		MockHttpServletRequest req = MockMvcRequestBuilders.get("http://example.com/foo/bar")
				.buildRequest(null);

		// WHEN
		String uri = WebUtils.requestUriWithQueryParameters(req);

		// THEN
		and.then(uri).as("Result just path without any query parameters").isEqualTo("/foo/bar");
	}

	@Test
	public void doWithTransientDataAccessExceptionRetry_ok() {
		// GIVEN
		var req = MockMvcRequestBuilders.get("http://example.com/foo/bar").buildRequest(null);
		var actionResult = "ok";

		// WHEN

		String result = WebUtils.doWithTransientDataAccessExceptionRetry(() -> {
			return actionResult;
		}, req, 3, 100L, log);

		// THEN
		then(log).shouldHaveNoInteractions();
		and.then(result).as("Action result returned").isEqualTo(actionResult);
	}

	@Test
	public void doWithTransientDataAccessExceptionRetry_failThenOk() {
		// GIVEN
		var req = MockMvcRequestBuilders.get("http://example.com/foo/bar").buildRequest(null);
		var actionResult = "ok";

		// WHEN
		var count = new AtomicInteger(0);
		String result = WebUtils.doWithTransientDataAccessExceptionRetry(() -> {
			if ( count.getAndIncrement() == 0 ) {
				throw new TransientDataAccessResourceException("429");
			}
			return actionResult;
		}, req, 3, 100L, log);

		// THEN
		then(log).should().warn(msgCaptor.capture(), any(Object[].class));
		and.then(result).as("Action result returned").isEqualTo(actionResult);
		and.then(count.intValue()).as("Action called twice").isEqualTo(2);
	}

	@Test
	public void doWithTransientDataAccessExceptionRetry_fail() {
		// GIVEN
		var req = MockMvcRequestBuilders.get("http://example.com/foo/bar").buildRequest(null);

		// WHEN
		var count = new AtomicInteger(0);
		thenThrownBy(() -> {
			WebUtils.doWithTransientDataAccessExceptionRetry(() -> {
				count.incrementAndGet();
				throw new TransientDataAccessResourceException("429");
			}, req, 3, 100L, log);
		}, "TransientDataAccessResourceException thrown after retries exhausted")
				.isInstanceOf(TransientDataAccessResourceException.class);

		// THEN
		then(log).should(times(2)).warn(msgCaptor.capture(), any(Object[].class));
		and.then(count.intValue()).as("Action called 3 times").isEqualTo(3);
	}

	@Test
	public void isClientAbortException_clientAbort() {
		// GIVEN
		final var e = new ClientAbortException(new IOException("Connection reset by peer"));

		// WHEN
		boolean result = WebUtils.isClientAbortException(e);

		// THEN
		and.then(result).as("Client abort detected").isTrue();
	}

	@Test
	public void isClientAbortException_wrappedAsyncRequestNotUsable() {
		// GIVEN
		final var e = new UncheckedIOException(new AsyncRequestNotUsableException(
				"ServletOutputStream failed to write", new ClientAbortException()));

		// WHEN
		boolean result = WebUtils.isClientAbortException(e);

		// THEN
		and.then(result).as("Client abort detected in cause").isTrue();
	}

	@Test
	public void isClientAbortException_otherIOException() {
		// GIVEN
		final var e = new UncheckedIOException(new IOException("Connection reset by peer"));

		// WHEN
		boolean result = WebUtils.isClientAbortException(e);

		// THEN
		and.then(result).as("Other IO exception not a client abort").isFalse();
	}

	@Test
	public void isClientAbortException_null() {
		// WHEN
		boolean result = WebUtils.isClientAbortException(null);

		// THEN
		and.then(result).as("Null not a client abort").isFalse();
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', textBlock = """
			# accept                          | response
			                                  | application/json
			application/json                  | application/json
			application/cbor                  | application/cbor
			text/csv                          | text/csv
			*/*                               | application/json
			application/*                     | application/json
			text/*                            | text/csv
			text/html, */*;q=0.8              | application/json
			application/cbor, */*             | application/cbor
			text/csv, */*                     | text/csv
			""")
	public void filteredResultsProcessorForType(@Nullable String accept, String expected)
			throws IOException {
		// GIVEN
		final var response = new MockHttpServletResponse();
		final var context = new OutputSerializationSupportContext<Object>(JsonUtils.JSON_OBJECT_MAPPER,
				CborUtils.CBOR_OBJECT_MAPPER, serializer, new PropertySerializerRegistrar());

		// WHEN
		try (FilteredResultsProcessor<Object> result = WebUtils
				.filteredResultsProcessorForType(MediaType.parseMediaTypes(accept), response, context)) {
			result.start(null, null, null, null);

			// THEN
			// @formatter:off
			and.then(result.getMimeType().toString())
				.as("First supported type used, and JSON when any type is accepted")
				.startsWith(expected)
				;
			and.then(response.getContentType())
				.as("Response has the type of the processor")
				.startsWith(expected)
				;
			// @formatter:on
		}
	}

	@Test
	public void filteredResultsProcessorForType_notSupported() {
		// GIVEN
		final var response = new MockHttpServletResponse();
		final var context = new OutputSerializationSupportContext<Object>(JsonUtils.JSON_OBJECT_MAPPER,
				CborUtils.CBOR_OBJECT_MAPPER, serializer, new PropertySerializerRegistrar());

		// THEN
		// @formatter:off
		thenThrownBy(() -> WebUtils.filteredResultsProcessorForType(List.of(MediaType.TEXT_HTML),
				response, context))
			.as("Type that is not supported refused")
			.isInstanceOf(IllegalArgumentException.class)
			;
		// @formatter:on
	}

	private static WebRequest request() {
		return new ServletWebRequest(MockMvcRequestBuilders.get("/foo").buildRequest(null));
	}

	/**
	 * Throw any exception, without declaring it.
	 */
	@SuppressWarnings({ "unchecked", "TypeParameterUnusedInFormals" })
	private static <E extends Throwable> void sneakyThrow(Throwable t) throws E {
		throw (E) t;
	}

	@Test
	public void streamResults() throws IOException {
		// GIVEN
		final var response = new MockHttpServletResponse();

		// WHEN
		WebUtils.streamResults(processor, request(), response, p -> p.handleResultItem("a"));

		// THEN
		final InOrder order = inOrder(processor);
		then(processor).should(order).handleResultItem("a");
		then(processor).should(order).close();
	}

	private static Stream<Throwable> serverExceptions() {
		return Stream.of(new DataAccessResourceFailureException("Test"),
				new TransientDataAccessResourceException("Test"), new IOException("Test"),
				new OutOfMemoryError("Test"));
	}

	private static Stream<Exception> clientAbortExceptions() {
		return Stream.of(new ClientAbortException(), new UncheckedIOException(
				new AsyncRequestNotUsableException("Test", new ClientAbortException())));
	}

	@ParameterizedTest
	@MethodSource("serverExceptions")
	public void streamResults_fails_notCommitted(Throwable e) throws IOException {
		// GIVEN
		final var response = new MockHttpServletResponse();
		response.setHeader(HttpHeaders.VARY, "Origin");

		// WHEN
		// @formatter:off
		thenThrownBy(() -> WebUtils.streamResults(processor, request(), response, _ -> {
			response.setHeader(HttpHeaders.CONTENT_ENCODING, "gzip");
			response.getOutputStream().write(1);
			sneakyThrow(e);
		}))
			.as("Exception thrown for an exception handler")
			.isSameAs(e)
			;

		// THEN
		then(processor).should(never()).close();
		and.then(response.isCommitted())
			.as("Response can still be written")
			.isFalse()
			;
		and.then(response.getContentAsByteArray())
			.as("Content written before the error discarded")
			.isEmpty()
			;
		and.then(response.getHeaderNames())
			.as("Content encoding discarded, but other headers kept")
			.containsExactly(HttpHeaders.VARY)
			;
		// @formatter:on
	}

	@ParameterizedTest
	@MethodSource("serverExceptions")
	public void streamResults_fails_committed(Throwable e) throws IOException {
		// GIVEN
		final var response = new MockHttpServletResponse();

		// WHEN
		// @formatter:off
		thenThrownBy(() -> WebUtils.streamResults(processor, request(), response, _ -> {
			response.getOutputStream().write(1);
			response.flushBuffer();
			sneakyThrow(e);
		}))
			.as("Exception thrown for the servlet container")
			.isInstanceOf(IncompleteResponseException.class)
			.hasCause(e)
			;
		// @formatter:on

		// THEN
		// closing would make the response look complete
		then(processor).should(never()).close();
	}

	@ParameterizedTest
	@MethodSource("clientAbortExceptions")
	public void streamResults_clientAbort(Exception e) throws IOException {
		// GIVEN
		final var response = new MockHttpServletResponse();

		// WHEN
		WebUtils.streamResults(processor, request(), response, _ -> {
			response.getOutputStream().write(1);
			response.flushBuffer();
			sneakyThrow(e);
		});

		// THEN
		then(processor).should(never()).close();
	}

}
