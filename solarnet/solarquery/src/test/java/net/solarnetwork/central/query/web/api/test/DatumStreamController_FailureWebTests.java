/* ==================================================================
 * DatumStreamController_FailureWebTests.java - 29/12/2026 3:10:00 pm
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

package net.solarnetwork.central.query.web.api.test;

import static java.util.Collections.singletonMap;
import static net.solarnetwork.dao.StreamDatumFilteredResultsProcessor.METADATA_PROVIDER_ATTR;
import static net.solarnetwork.domain.datum.DatumProperties.propertiesOf;
import static net.solarnetwork.domain.datum.ObjectDatumStreamMetadataProvider.staticProvider;
import static org.assertj.core.api.BDDAssertions.then;
import static org.assertj.core.api.BDDAssertions.thenExceptionOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.willAnswer;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import java.util.stream.Stream;
import java.util.zip.GZIPInputStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.stubbing.Answer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import net.solarnetwork.central.datum.v2.domain.BasicObjectDatumStreamMetadata;
import net.solarnetwork.central.query.biz.QueryBiz;
import net.solarnetwork.central.query.web.api.DatumStreamController;
import net.solarnetwork.codec.jackson.CborUtils;
import net.solarnetwork.codec.jackson.JsonUtils;
import net.solarnetwork.dao.StreamDatumFilteredResultsProcessor;
import net.solarnetwork.domain.datum.BasicStreamDatum;
import net.solarnetwork.domain.datum.ObjectDatumKind;
import net.solarnetwork.domain.datum.ObjectDatumStreamMetadata;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * Test cases for the {@link DatumStreamController} when a query fails after
 * some results have been streamed.
 *
 * <p>
 * These tests run the complete web stack in the embedded Tomcat container, as
 * the way a response ends is up to the container. A client must be able to tell
 * that an incomplete response is not complete.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
// use a separate persistent cache directory, as other test contexts lock the default one
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT,
		properties = "app.cache.persistence.path=build/tmp/DatumStreamController_FailureWebTests/cache")
public class DatumStreamController_FailureWebTests {

	private static final Duration TIMEOUT = Duration.ofSeconds(10);

	/** A number of results that fit in the response buffers. */
	private static final int FEW = 1;

	/**
	 * A number of results that fit in the response buffers, but overflow the
	 * JSON output buffer so the output stream of the response has been opened.
	 */
	private static final int SOME = 250;

	/** A number of results that overflow all buffers, compressed as well. */
	private static final int MANY = 20_000;

	@Value("${local.server.port}")
	private int port;

	@Value("${server.servlet.context-path:}")
	private String contextPath;

	@MockitoBean
	private QueryBiz queryBiz;

	private HttpClient client;

	@BeforeEach
	public void setup() {
		client = HttpClient.newBuilder().connectTimeout(TIMEOUT).build();
	}

	@AfterEach
	public void teardown() {
		client.close();
	}

	/**
	 * Stream datum like a query does.
	 *
	 * @param processorIndex
	 *        the index of the processor argument
	 * @param count
	 *        the number of datum to stream
	 * @param fail
	 *        {@code true} to fail after that, like when the database connection
	 *        is lost
	 * @return the answer
	 */
	private static Answer<Void> streamDatum(int processorIndex, int count, boolean fail) {
		final ObjectDatumStreamMetadata meta = new BasicObjectDatumStreamMetadata(UUID.randomUUID(),
				"UTC", ObjectDatumKind.Node, 1L, "A", new String[] { "watts" },
				new String[] { "wattHours" }, null);
		final Instant start = Instant.parse("2026-01-01T00:00:00Z");
		final Random rng = new Random(1);
		return invocation -> {
			final StreamDatumFilteredResultsProcessor processor = invocation.getArgument(processorIndex);
			processor.start(null, null, null,
					singletonMap(METADATA_PROVIDER_ATTR, staticProvider(List.of(meta))));
			for ( int i = 0; i < count; i++ ) {
				processor.handleResultItem(new BasicStreamDatum(meta.getStreamId(), start.plusSeconds(i),
						propertiesOf(new BigDecimal[] { BigDecimal.valueOf(rng.nextInt()) },
								new BigDecimal[] { BigDecimal.valueOf(rng.nextLong()) }, null, null)));
			}
			if ( fail ) {
				throw new DataAccessResourceFailureException("Test connection lost");
			}
			return null;
		};
	}

	private void givenQuery(int count, boolean fail) throws Exception {
		willAnswer(streamDatum(1, count, fail)).given(queryBiz).findFilteredStreamDatum(any(), any(),
				any(), any(), any());
		willAnswer(streamDatum(3, count, fail)).given(queryBiz).findFilteredStreamReadings(any(), any(),
				any(), any(), any(), any(), any());
	}

	private HttpResponse<InputStream> request(String path, String accept, boolean gzip)
			throws Exception {
		final var req = HttpRequest
				.newBuilder(URI.create(
						"http://localhost:" + port + contextPath + "/api/v1/pub/datum/stream" + path
								+ "nodeId=1&sourceId=A" + "&startDate=2026-01-01&endDate=2026-01-02"))
				.timeout(TIMEOUT).header(HttpHeaders.ACCEPT, accept);
		if ( gzip ) {
			req.header(HttpHeaders.ACCEPT_ENCODING, "gzip");
		}
		return client.send(req.build(), BodyHandlers.ofInputStream());
	}

	private static ObjectMapper mapper(String mediaType) {
		return (mediaType.startsWith(MediaType.APPLICATION_CBOR_VALUE) ? CborUtils.CBOR_OBJECT_MAPPER
				: JsonUtils.JSON_OBJECT_MAPPER);
	}

	private static Stream<Arguments> cases(int... counts) {
		return Stream.of("/datum?", "/reading?readingType=Difference&")
				.flatMap(path -> Stream
						.of(MediaType.APPLICATION_JSON_VALUE, MediaType.APPLICATION_CBOR_VALUE,
								"text/csv")
						.flatMap(accept -> Stream.of(false, true).flatMap(gzip -> Arrays.stream(counts)
								.mapToObj(count -> Arguments.of(path, accept, gzip, count)))));
	}

	private static Stream<Arguments> completeCases() {
		return cases(FEW, SOME, MANY);
	}

	private static Stream<Arguments> notCommittedCases() {
		return cases(0, FEW, SOME);
	}

	private static Stream<Arguments> committedCases() {
		return cases(MANY);
	}

	@ParameterizedTest
	@MethodSource("completeCases")
	public void complete(String path, String accept, boolean gzip, int count) throws Exception {
		// GIVEN
		givenQuery(count, false);

		// WHEN
		final HttpResponse<InputStream> res = request(path, accept, gzip);
		byte[] body = res.body().readAllBytes();

		// THEN
		then(res.statusCode()).as("Results returned").isEqualTo(200);
		if ( gzip ) {
			then(res.headers().firstValue(HttpHeaders.CONTENT_ENCODING)).as("Results compressed")
					.hasValue("gzip");
			body = new GZIPInputStream(new ByteArrayInputStream(body)).readAllBytes();
		}
		if ( accept.equals("text/csv") ) {
			then(new String(body, StandardCharsets.UTF_8).lines())
					.as("Header row and a row for each result returned").hasSize(count + 1);
		} else {
			then(mapper(accept).readTree(body).path("data")).as("All results returned").hasSize(count);
		}
	}

	/**
	 * A query that fails before any of the response has been sent, returns an
	 * error response, without the results that were written so far.
	 */
	@ParameterizedTest
	@MethodSource("notCommittedCases")
	public void queryFails_notCommitted(String path, String accept, boolean gzip, int count)
			throws Exception {
		// GIVEN
		givenQuery(count, true);

		// WHEN
		final HttpResponse<InputStream> res = request(path, accept, gzip);
		final byte[] body = res.body().readAllBytes();

		// THEN
		// @formatter:off
		then(res.statusCode())
			.as("Error status returned")
			.isEqualTo(429)
			;
		then(res.headers().firstValue(HttpHeaders.CONTENT_ENCODING))
			.as("Error is not compressed, as it is small")
			.isEmpty()
			;
		if ( accept.equals("text/csv") ) {
			then(new String(body, StandardCharsets.UTF_8))
				.as("No results returned")
				.doesNotContain("wattHours")
				;
			return;
		}
		final JsonNode json = mapper(accept).readTree(body);
		then(json.path("success").booleanValue(true))
			.as("Not successful")
			.isFalse()
			;
		then(json.path("code").stringValue())
			.as("Error code returned")
			.isEqualTo("DAO.00206")
			;
		// @formatter:on
	}

	/**
	 * Once some of the response has been sent, the status can not be changed
	 * any more, so the connection must be broken off.
	 */
	@ParameterizedTest
	@MethodSource("committedCases")
	public void queryFails_committed(String path, String accept, boolean gzip, int count)
			throws Exception {
		// GIVEN
		givenQuery(count, true);

		// WHEN
		final HttpResponse<InputStream> res = request(path, accept, gzip);

		final var received = new ByteArrayOutputStream();

		// THEN
		// @formatter:off
		then(res.statusCode())
			.as("Response started before the query failed")
			.isEqualTo(200)
			;
		thenExceptionOfType(IOException.class)
			.as("Connection broken off, so client can tell the response is not complete")
			.isThrownBy(() -> {
				res.body().transferTo(received);
			})
			;
		then(received.toString(StandardCharsets.ISO_8859_1))
			.as("Results received before the connection was broken off")
			.isNotEmpty()
			.as("Error page of the servlet container not mixed with the results")
			.doesNotContain("timestamp")
			;
		// @formatter:on
	}

}
