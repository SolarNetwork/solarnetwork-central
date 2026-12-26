/* ==================================================================
 * DatumStreamControllerWebTests.java - 27/12/2026 6:26:02 am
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

import static net.solarnetwork.central.test.CommonDbTestUtils.insertLocation;
import static net.solarnetwork.central.test.CommonDbTestUtils.insertNode;
import static net.solarnetwork.central.test.CommonDbTestUtils.insertUser;
import static net.solarnetwork.central.test.CommonDbTestUtils.insertUserNode;
import static net.solarnetwork.domain.datum.ObjectDatumStreamMetadataProvider.staticProvider;
import static org.assertj.core.api.BDDAssertions.then;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import net.solarnetwork.central.datum.test.dao.jdbc.DatumDbUtils;
import net.solarnetwork.central.datum.v2.domain.BasicObjectDatumStreamMetadata;
import net.solarnetwork.central.datum.v2.domain.Datum;
import net.solarnetwork.central.datum.v2.support.DatumCsvUtils;
import net.solarnetwork.central.query.SolarQueryApp;
import net.solarnetwork.central.query.web.api.DatumStreamController;
import net.solarnetwork.central.test.AbstractJUnit5CentralTransactionalTest;
import net.solarnetwork.codec.jackson.CborUtils;
import net.solarnetwork.codec.jackson.JsonUtils;
import net.solarnetwork.domain.datum.ObjectDatumKind;
import net.solarnetwork.domain.datum.ObjectDatumStreamMetadata;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * Web test cases for the {@link DatumStreamController}.
 *
 * @author matt
 * @version 1.0
 */
@SpringBootTest
@AutoConfigureMockMvc
public class DatumStreamControllerWebTests extends AbstractJUnit5CentralTransactionalTest {

	private static final Long TEST_NODE_ID = 1L;
	private static final String TEST_SOURCE_ID = "A";

	@Autowired
	private MockMvc mvc;

	private ObjectDatumStreamMetadata meta;
	private List<Datum> datum;

	@BeforeEach
	public void setup() throws Exception {
		insertNode(jdbcTemplate, TEST_NODE_ID, insertLocation(jdbcTemplate, TEST_LOC_COUNTRY, TEST_TZ));
		insertUserNode(jdbcTemplate, insertUser(jdbcTemplate), TEST_NODE_ID);

		meta = new BasicObjectDatumStreamMetadata(UUID.randomUUID(), "UTC", ObjectDatumKind.Node,
				TEST_NODE_ID, TEST_SOURCE_ID, new String[] { "watts" }, new String[] { "wattHours" },
				null);
		datum = DatumCsvUtils.datumResourceList(SolarQueryApp.class, "testdata/datum-raw-data-01.csv",
				staticProvider(List.of(meta)), DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm:ssX"));
		DatumDbUtils.insertObjectDatumStreamMetadata(log, jdbcTemplate, List.of(meta));
		DatumDbUtils.insertDatum(log, jdbcTemplate, datum);
	}

	/**
	 * Perform a request for the test datum stream, and verify the response is a
	 * complete result in the expected media type.
	 *
	 * @param request
	 *        the request
	 * @param accept
	 *        the {@code Accept} header value, or {@code null} for no header
	 * @param mediaType
	 *        the expected media type
	 * @param expectedCount
	 *        the expected number of results
	 */
	private void performAndVerify(MockHttpServletRequestBuilder request, @Nullable String accept,
			String mediaType, int expectedCount) throws Exception {
		// GIVEN
		// @formatter:off
		request
			.param("nodeId", TEST_NODE_ID.toString())
			.param("sourceId", TEST_SOURCE_ID)
			.param("startDate", "2019-01-01")
			.param("endDate", "2020-01-01")
			;
		if ( accept != null ) {
			request.header(HttpHeaders.ACCEPT, accept);
		}

		// WHEN
		final byte[] result = mvc.perform(request)
			.andExpect(status().isOk())
			.andExpect(content().contentTypeCompatibleWith(mediaType))
			.andReturn().getResponse().getContentAsByteArray()
			;

		// THEN
		if ( mediaType.equals("text/csv") ) {
			then(new String(result, StandardCharsets.UTF_8).lines())
				.as("Header row and a row for each result returned")
				.hasSize(expectedCount + 1)
				;
			return;
		}

		final ObjectMapper mapper = (mediaType.equals(MediaType.APPLICATION_CBOR_VALUE)
				? CborUtils.CBOR_OBJECT_MAPPER
				: JsonUtils.JSON_OBJECT_MAPPER);
		final JsonNode json = mapper.readTree(result);
		then(json.path("success").booleanValue())
			.as("Success returned")
			.isTrue()
			;
		then(json.path("meta"))
			.as("Stream metadata returned")
			.extracting(n -> n.path("streamId").stringValue())
			.containsExactly(meta.getStreamId().toString())
			;
		then(json.path("data"))
			.as("Every result returned")
			.hasSize(expectedCount)
			;
		// @formatter:on
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', textBlock = """
			# accept                 | response
			application/json         | application/json
			application/cbor         | application/cbor
			text/csv                 | text/csv
			*/*                      | application/json
			application/*            | application/json
			text/html, */*;q=0.8     | application/json
			application/cbor, */*    | application/cbor
			text/csv, */*            | text/csv
			                         | application/json
			""")
	public void listDatum_format(@Nullable String accept, String mediaType) throws Exception {
		performAndVerify(get("/api/v1/pub/datum/stream/datum"), accept, mediaType, datum.size());
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', textBlock = """
			# accept                 | response
			application/json         | application/json
			application/cbor         | application/cbor
			text/csv                 | text/csv
			*/*                      | application/json
			application/*            | application/json
			text/html, */*;q=0.8     | application/json
			application/cbor, */*    | application/cbor
			text/csv, */*            | text/csv
			                         | application/json
			""")
	public void listReadings_format(@Nullable String accept, String mediaType) throws Exception {
		performAndVerify(get("/api/v1/pub/datum/stream/reading").param("readingType", "Difference"),
				accept, mediaType, 1);
	}

}
