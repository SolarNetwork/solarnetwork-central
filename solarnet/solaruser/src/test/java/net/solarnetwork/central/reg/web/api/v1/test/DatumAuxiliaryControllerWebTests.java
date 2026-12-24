/* ==================================================================
 * DatumAuxiliaryControllerWebTests.java - 24/12/2026 8:05:33 pm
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

package net.solarnetwork.central.reg.web.api.v1.test;

import static net.solarnetwork.central.datum.test.dao.jdbc.DatumDbUtils.insertDatumAuxiliary;
import static net.solarnetwork.central.datum.test.dao.jdbc.DatumDbUtils.listDatumAuxiliary;
import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static net.solarnetwork.central.test.CommonTestUtils.randomString;
import static net.solarnetwork.central.test.security.WithMockSecurityUser.DEFAULT_USER_ID;
import static net.solarnetwork.domain.datum.DatumAuxiliaryType.Mark;
import static net.solarnetwork.domain.datum.DatumAuxiliaryType.Reset;
import static org.assertj.core.api.BDDAssertions.from;
import static org.assertj.core.api.BDDAssertions.then;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import java.net.URI;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import net.solarnetwork.central.datum.v2.dao.DatumAuxiliaryEntity;
import net.solarnetwork.central.datum.v2.domain.DatumAuxiliary;
import net.solarnetwork.central.datum.v2.domain.DatumAuxiliaryPK;
import net.solarnetwork.central.reg.web.api.v1.DatumAuxiliaryController;
import net.solarnetwork.central.test.AbstractJUnit5CentralTransactionalTest;
import net.solarnetwork.central.test.security.WithMockSecurityUser;
import net.solarnetwork.domain.datum.DatumAuxiliaryType;
import net.solarnetwork.domain.datum.DatumSamples;

/**
 * Web API level integration tests for the {@link DatumAuxiliaryController}
 * class.
 *
 * @author matt
 * @version 1.0
 */
@SpringBootTest
@AutoConfigureMockMvc
@WithMockSecurityUser
public class DatumAuxiliaryControllerWebTests extends AbstractJUnit5CentralTransactionalTest {

	private static final String PATH = "/api/v1/sec/datum/auxiliary";

	private static final String SOURCE_ID = "/test/meter";
	private static final String NEW_SOURCE_ID = "/test/meter/new";

	private static final Instant DATE = Instant.parse("2026-12-01T10:15:00Z");
	private static final Instant NEW_DATE = Instant.parse("2026-12-02T11:30:00Z");

	@Autowired
	private MockMvc mvc;

	private Long nodeId;
	private UUID streamId;
	private UUID newStreamId;
	private Long otherNodeId;
	private UUID otherStreamId;

	@BeforeEach
	public void setup() {
		setupTestLocation();

		setupTestUser(DEFAULT_USER_ID, randomString() + "@localhost");
		nodeId = insertNode(DEFAULT_USER_ID);
		streamId = insertStream(nodeId, SOURCE_ID);
		newStreamId = insertStream(nodeId, NEW_SOURCE_ID);

		final Long otherUserId = randomLong();
		setupTestUser(otherUserId, randomString() + "@localhost");
		otherNodeId = insertNode(otherUserId);
		otherStreamId = insertStream(otherNodeId, SOURCE_ID);
	}

	private Long insertNode(Long userId) {
		final Long id = randomLong();
		setupTestNode(id);
		setupTestUserNode(userId, id);
		return id;
	}

	private UUID insertStream(Long nodeId, String sourceId) {
		final UUID id = UUID.randomUUID();
		jdbcTemplate.update("""
				INSERT INTO solardatm.da_datm_meta (stream_id, node_id, source_id, names_a)
				VALUES (?, ?, ?, '{wattHours}')
				""", id, nodeId, sourceId);
		return id;
	}

	private static DatumSamples wattHours(long value) {
		final DatumSamples s = new DatumSamples();
		s.putAccumulatingSampleValue("wattHours", value);
		return s;
	}

	private DatumAuxiliary insertRecord(UUID streamId) {
		return insertRecord(streamId, Reset);
	}

	private DatumAuxiliary insertRecord(UUID streamId, DatumAuxiliaryType type) {
		final DatumAuxiliary record = new DatumAuxiliaryEntity(streamId, DATE, type, DATE,
				wattHours(1000), wattHours(1), null, null);
		insertDatumAuxiliary(log, jdbcTemplate, List.of(record));
		return record;
	}

	private ResultActions performJson(MockHttpServletRequestBuilder request, String json)
			throws Exception {
		return mvc.perform(request.contentType(MediaType.APPLICATION_JSON).content(json)
				.accept(MediaType.APPLICATION_JSON));
	}

	private ResultActions performForm(String path, Map<String, Object> form) throws Exception {
		final MockHttpServletRequestBuilder request = post(path)
				.contentType(MediaType.APPLICATION_FORM_URLENCODED).accept(MediaType.APPLICATION_JSON);
		form.forEach((name, value) -> request.param(name, value.toString()));
		return mvc.perform(request);
	}

	private String moveJson(Long fromNodeId, Long toNodeId) {
		// like the example in the API documentation, with numbers as strings
		return """
				{
				  "from": {
				    "created": %d,
				    "nodeId": "%d",
				    "sourceId": "%s",
				    "type": "Reset"
				  },
				  "to": {
				    "created": %d,
				    "nodeId": "%d",
				    "sourceId": "%s",
				    "type": "Reset",
				    "notes": "Changed.",
				    "final": {
				      "a": {
				        "wattHours": 12345
				      }
				    },
				    "start": {
				      "a": {
				        "wattHours": "123"
				      }
				    }
				  }
				}
				""".formatted(DATE.toEpochMilli(), fromNodeId, SOURCE_ID, NEW_DATE.toEpochMilli(),
				toNodeId, NEW_SOURCE_ID);
	}

	private static List<String> sourcePatterns() {
		// all match SOURCE_ID
		return List.of("/test/mete?", "/test/*", "/**");
	}

	private void thenOnlyRecord(String msg, UUID streamId, Instant date, long wattHoursFinal,
			long wattHoursStart, String notes) {
		// @formatter:off
		then(listDatumAuxiliary(jdbcTemplate))
			.as(msg)
			.singleElement()
			.returns(new DatumAuxiliaryPK(streamId, date, Reset), from(DatumAuxiliary::getId))
			.returns(wattHoursFinal, from(d -> d.getSamplesFinal().getAccumulatingSampleLong("wattHours")))
			.returns(wattHoursStart, from(d -> d.getSamplesStart().getAccumulatingSampleLong("wattHours")))
			.returns(notes, from(DatumAuxiliary::getNotes))
			;
		// @formatter:on
	}

	@Test
	public void store_json() throws Exception {
		// WHEN
		// @formatter:off
		performJson(post(PATH), """
				{
				  "created": "2026-12-01 10:15:00.000Z",
				  "nodeId": %d,
				  "sourceId": "%s",
				  "type": "Reset",
				  "notes": "Meter replaced.",
				  "final": {"a": {"wattHours": 12345}},
				  "start": {"a": {"wattHours": 123}}
				}
				""".formatted(nodeId, SOURCE_ID))
			// THEN
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.success", is(true)))
			;
		// @formatter:on
		thenOnlyRecord("Record stored", streamId, DATE, 12345, 123, "Meter replaced.");
	}

	@Test
	public void store_json_defaultType() throws Exception {
		// WHEN
		// @formatter:off
		performJson(post(PATH), """
				{"created":%d,"nodeId":%d,"sourceId":"%s"}
				""".formatted(DATE.toEpochMilli(), nodeId, SOURCE_ID))
			// THEN
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.success", is(true)))
			;
		then(listDatumAuxiliary(jdbcTemplate))
			.as("Record without a type stored as a reset")
			.singleElement()
			.returns(new DatumAuxiliaryPK(streamId, DATE, Reset), from(DatumAuxiliary::getId))
			;
		// @formatter:on
	}

	@Test
	public void store_json_viewedRecord() throws Exception {
		// GIVEN
		insertRecord(streamId);

		// WHEN
		// a client can view a record, change it, and store it again with its other properties
		// @formatter:off
		performJson(post(PATH), """
				{
				  "created": "2026-12-01 10:15:00Z",
				  "nodeId": %d,
				  "sourceId": "%s",
				  "type": "Reset",
				  "localDate": "2026-12-01",
				  "localTime": "23:15:00",
				  "updated": "2026-12-01 10:16:00Z",
				  "notes": "Changed.",
				  "final": {"a": {"wattHours": 1000}},
				  "start": {"a": {"wattHours": 2}}
				}
				""".formatted(nodeId, SOURCE_ID))
			// THEN
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.success", is(true)))
			;
		// @formatter:on
		thenOnlyRecord("Record updated", streamId, DATE, 1000, 2, "Changed.");
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', quoteCharacter = '`', textBlock = """
			{}              | created  | The event date is required.
			{}              | nodeId   | The node ID is required.
			{}              | sourceId | The source ID must not be empty.
			{"sourceId":""} | sourceId | The source ID must not be empty.
			""")
	public void store_json_invalid(String json, String location, String message) throws Exception {
		// WHEN
		// @formatter:off
		performJson(post(PATH), json)
			// THEN
			.andExpect(status().isUnprocessableContent())
			.andExpect(jsonPath("$.success", is(false)))
			.andExpect(jsonPath("$.errors[?(@.location == '" + location + "')].message",
					contains(message)))
			;
		// @formatter:on
	}

	@Test
	public void store_json_sourceIdTooLong() throws Exception {
		// WHEN
		// @formatter:off
		performJson(post(PATH), """
				{"created":%d,"nodeId":%d,"sourceId":"%s"}
				""".formatted(DATE.toEpochMilli(), nodeId, "x".repeat(65)))
			// THEN
			.andExpect(status().isUnprocessableContent())
			.andExpect(jsonPath("$.success", is(false)))
			.andExpect(jsonPath("$.message",
					is("The source ID must be no more than 64 characters long.")))
			;
		// @formatter:on
	}

	@Test
	public void store_form() throws Exception {
		// WHEN
		// @formatter:off
		performForm(PATH, Map.of(
				"created", "2026-12-01 10:15:00.000Z",
				"nodeId", nodeId,
				"sourceId", SOURCE_ID,
				"type", Reset,
				"notes", "Meter replaced.",
				"sampleJsonFinal", "{\"a\":{\"wattHours\":12345}}",
				"sampleJsonStart", "{\"a\":{\"wattHours\":123}}",
				"metaJson", "{\"m\":{\"foo\":\"bar\"}}"))
			// THEN
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.success", is(true)))
			;
		// @formatter:on
		thenOnlyRecord("Record stored", streamId, DATE, 12345, 123, "Meter replaced.");
		// @formatter:off
		then(listDatumAuxiliary(jdbcTemplate).getFirst().getMetadata())
			.as("Metadata stored")
			.returns("bar", from(m -> m.getInfoString("foo")))
			;
		// @formatter:on
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', quoteCharacter = '`', textBlock = """
			created         | ``           | The event date is required.
			nodeId          | ``           | The node ID is required.
			sourceId        | ``           | The source ID must not be empty.
			created         | x            | The 'created' value is not valid.
			type            | x            | The 'type' value is not valid.
			sampleJsonFinal | {"a":        | The 'sampleJsonFinal' value is not valid.
			sampleJsonStart | {"a":{"w":x} | The 'sampleJsonStart' value is not valid.
			metaJson        | x            | The 'metaJson' value is not valid.
			""")
	public void store_form_invalid(String name, String value, String message) throws Exception {
		// GIVEN
		final Map<String, Object> form = new HashMap<>(
				Map.of("created", "2026-12-01 10:15:00.000Z", "nodeId", nodeId, "sourceId", SOURCE_ID));
		form.put(name, value);

		// WHEN
		// @formatter:off
		performForm(PATH, form)
			// THEN
			.andExpect(status().isUnprocessableContent())
			.andExpect(jsonPath("$.success", is(false)))
			.andExpect(jsonPath("$.errors", hasSize(1)))
			.andExpect(jsonPath("$.errors[0].location", endsWith(name)))
			.andExpect(jsonPath("$.errors[0].message", is(message)))
			;
		then(listDatumAuxiliary(jdbcTemplate))
			.as("Record not stored without the invalid value")
			.isEmpty()
			;
		// @formatter:on
	}

	@ParameterizedTest
	@MethodSource("sourcePatterns")
	public void store_sourcePattern(String sourceId) throws Exception {
		// WHEN
		// @formatter:off
		performJson(post(PATH), """
				{"created":%d,"nodeId":%d,"sourceId":"%s","type":"Reset"}
				""".formatted(DATE.toEpochMilli(), nodeId, sourceId))
			// THEN
			.andExpect(status().isForbidden())
			.andExpect(jsonPath("$.success", is(false)))
			;
		then(listDatumAuxiliary(jdbcTemplate))
			.as("Record not stored on a stream that matches the pattern")
			.isEmpty()
			;
		// @formatter:on
	}

	@Test
	public void view() throws Exception {
		// GIVEN
		insertRecord(streamId);

		// WHEN
		// @formatter:off
		mvc.perform(get(PATH)
				.param("nodeId", nodeId.toString())
				.param("sourceId", SOURCE_ID)
				.param("date", DATE.toString())
				.accept(MediaType.APPLICATION_JSON))
			// THEN
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.success", is(true)))
			.andExpect(jsonPath("$.data.created", is("2026-12-01 10:15:00Z")))
			.andExpect(jsonPath("$.data.nodeId", is(nodeId)))
			.andExpect(jsonPath("$.data.sourceId", is(SOURCE_ID)))
			.andExpect(jsonPath("$.data.type", is(Reset.name())))
			.andExpect(jsonPath("$.data.final.a.wattHours", is(1000)))
			.andExpect(jsonPath("$.data.start.a.wattHours", is(1)))
			;
		// @formatter:on
	}

	@ParameterizedTest
	@MethodSource("sourcePatterns")
	public void view_sourcePattern(String sourceId) throws Exception {
		// GIVEN
		insertRecord(streamId);

		// WHEN
		// @formatter:off
		mvc.perform(get(PATH)
				.param("nodeId", nodeId.toString())
				.param("sourceId", sourceId)
				.param("date", DATE.toString())
				.accept(MediaType.APPLICATION_JSON))
			// THEN
			.andExpect(status().isForbidden())
			.andExpect(jsonPath("$.success", is(false)))
			;
		// @formatter:on
	}

	@ParameterizedTest
	@ValueSource(strings = { "startDate=2026-12-01&endDate=2026-12-03",
			"localStartDate=2026-12-01&localEndDate=2026-12-03" })
	public void list(String dates) throws Exception {
		// GIVEN
		insertRecord(streamId);
		insertRecord(newStreamId);
		insertRecord(otherStreamId);

		for ( String path : List.of(PATH, PATH + '/') ) {
			// WHEN
			// @formatter:off
			mvc.perform(get(URI.create(path + "?nodeId=" + nodeId + '&' + dates))
					.accept(MediaType.APPLICATION_JSON))
				// THEN
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.success", is(true)))
				.andExpect(jsonPath("$.data.results", hasSize(2)))
				.andExpect(jsonPath("$.data.results[*].sourceId",
						containsInAnyOrder(SOURCE_ID, NEW_SOURCE_ID)))
				;
			// @formatter:on
		}
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', quoteCharacter = '`', textBlock = """
			``                                  | Reset
			&type=                              | Reset
			&type=Reset                         | Reset
			&type=Mark                          | Mark
			&datumAuxiliaryType=Mark            | Mark
			&datumAuxiliaryType=Mark&type=Reset | Mark
			&datumAuxiliaryType=Reset&type=Mark | Reset
			""")
	public void list_type(String params, String expectedType) throws Exception {
		// GIVEN
		insertRecord(streamId, Reset);
		insertRecord(streamId, Mark);

		// WHEN
		// @formatter:off
		mvc.perform(get(URI.create(PATH + "?nodeId=" + nodeId
						+ "&startDate=2026-12-01&endDate=2026-12-03" + params))
				.accept(MediaType.APPLICATION_JSON))
			// THEN
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.success", is(true)))
			.andExpect(jsonPath("$.data.results[*].type", contains(expectedType)))
			;
		// @formatter:on
	}

	@ParameterizedTest
	@ValueSource(strings = { "x", "reset", "Reset,Mark" })
	public void list_invalidType(String type) throws Exception {
		// WHEN
		// @formatter:off
		mvc.perform(get(URI.create(PATH + "?nodeId=" + nodeId
						+ "&startDate=2026-12-01&endDate=2026-12-03&type=" + type))
				.accept(MediaType.APPLICATION_JSON))
			// THEN
			.andExpect(status().isUnprocessableContent())
			.andExpect(jsonPath("$.success", is(false)))
			.andExpect(jsonPath("$.message", is("The 'type' value is not valid.")))
			;
		// @formatter:on
	}

	@ParameterizedTest
	@ValueSource(strings = { "", "&type=Mark", "&startDate=2026-12-01", "&endDate=2026-12-03",
			"&localStartDate=2026-12-01", "&localEndDate=2026-12-03",
			"&startDate=2026-12-01&localEndDate=2026-12-03" })
	public void list_dateRangeRequired(String params) throws Exception {
		// WHEN
		// @formatter:off
		mvc.perform(get(URI.create(PATH + "?nodeId=" + nodeId + "&sourceId=" + SOURCE_ID + params))
				.accept(MediaType.APPLICATION_JSON))
			// THEN
			.andExpect(status().isUnprocessableContent())
			.andExpect(jsonPath("$.success", is(false)))
			.andExpect(jsonPath("$.message", is("A date range is required.")))
			;
		// @formatter:on
	}

	@Test
	public void move_json() throws Exception {
		// GIVEN
		insertRecord(streamId);

		// WHEN
		// @formatter:off
		performJson(post(PATH + "/move"), moveJson(nodeId, nodeId))
			// THEN
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.success", is(true)))
			.andExpect(jsonPath("$.data", is(true)))
			;
		// @formatter:on
		thenOnlyRecord("Record moved and changed", newStreamId, NEW_DATE, 12345, 123, "Changed.");
	}

	@Test
	public void move_form() throws Exception {
		// GIVEN
		insertRecord(streamId);

		// WHEN
		// @formatter:off
		performForm(PATH + "/move", Map.of(
				"from.created", "2026-12-01 10:15:00.000Z",
				"from.nodeId", nodeId,
				"from.sourceId", SOURCE_ID,
				"to.created", "2026-12-02 11:30:00.000Z",
				"to.nodeId", nodeId,
				"to.sourceId", NEW_SOURCE_ID,
				"to.notes", "Changed.",
				"to.sampleJsonFinal", "{\"a\":{\"wattHours\":12345}}",
				"to.sampleJsonStart", "{\"a\":{\"wattHours\":123}}"))
			// THEN
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.success", is(true)))
			.andExpect(jsonPath("$.data", is(true)))
			;
		// @formatter:on
		thenOnlyRecord("Record moved and changed", newStreamId, NEW_DATE, 12345, 123, "Changed.");
	}

	@Test
	public void move_noRecord() throws Exception {
		// WHEN
		// @formatter:off
		performJson(post(PATH + "/move"), moveJson(nodeId, nodeId))
			// THEN
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.success", is(true)))
			.andExpect(jsonPath("$.data", is(false)))
			;
		then(listDatumAuxiliary(jdbcTemplate))
			.as("No record created")
			.isEmpty()
			;
		// @formatter:on
	}

	@Test
	public void move_otherUserNode() throws Exception {
		// GIVEN
		insertRecord(streamId);

		// WHEN
		for ( String json : List.of(moveJson(otherNodeId, nodeId), moveJson(nodeId, otherNodeId)) ) {
			// @formatter:off
			performJson(post(PATH + "/move"), json)
				// THEN
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.success", is(false)))
				;
			// @formatter:on
		}
		thenOnlyRecord("Record not changed", streamId, DATE, 1000, 1, null);
	}

	@ParameterizedTest
	@MethodSource("sourcePatterns")
	public void move_sourcePattern(String sourceId) throws Exception {
		// GIVEN
		insertRecord(streamId);

		final String json = moveJson(nodeId, nodeId);

		// WHEN
		for ( String known : List.of(SOURCE_ID, NEW_SOURCE_ID) ) {
			// @formatter:off
			performJson(post(PATH + "/move"), json.replace('"' + known + '"', '"' + sourceId + '"'))
				// THEN
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.success", is(false)))
				;
			// @formatter:on
		}
		thenOnlyRecord("Record not changed", streamId, DATE, 1000, 1, null);
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', quoteCharacter = '`',
			textBlock = """
					{}                     | from          | The ID of the record to move is required.
					{}                     | to            | The new record is required.
					{"from":{}}            | from.created  | The event date of the record to move is required.
					{"from":{}}            | from.nodeId   | The node ID of the record to move is required.
					{"from":{}}            | from.sourceId | The source ID of the record to move must not be empty.
					{"to":{}}              | to.created    | The event date of the new record is required.
					{"to":{}}              | to.nodeId     | The node ID of the new record is required.
					{"to":{"sourceId":""}} | to.sourceId   | The source ID of the new record must not be empty.
					""")
	public void move_json_invalid(String json, String location, String message) throws Exception {
		// WHEN
		// @formatter:off
		performJson(post(PATH + "/move"), json)
			// THEN
			.andExpect(status().isUnprocessableContent())
			.andExpect(jsonPath("$.success", is(false)))
			.andExpect(jsonPath("$.errors[?(@.location == '" + location + "')].message",
					contains(message)))
			;
		// @formatter:on
	}

	@Test
	public void move_json_sourceIdTooLong() throws Exception {
		// WHEN
		// @formatter:off
		performJson(post(PATH + "/move"),
				moveJson(nodeId, nodeId).replace(NEW_SOURCE_ID, "x".repeat(65)))
			// THEN
			.andExpect(status().isUnprocessableContent())
			.andExpect(jsonPath("$.success", is(false)))
			.andExpect(jsonPath("$.message",
					is("The source ID of the new record must be no more than 64 characters long.")))
			;
		// @formatter:on
	}

	@ParameterizedTest
	@ValueSource(strings = { "Reset", "" })
	public void delete_json(String type) throws Exception {
		// GIVEN
		insertRecord(streamId);

		// WHEN
		// @formatter:off
		performJson(delete(PATH), """
				{"created":%d,"nodeId":%d,"sourceId":"%s"%s}
				""".formatted(DATE.toEpochMilli(), nodeId, SOURCE_ID,
						type.isEmpty() ? "" : ",\"type\":\"" + type + '"'))
			// THEN
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.success", is(true)))
			;
		then(listDatumAuxiliary(jdbcTemplate))
			.as("Record deleted")
			.isEmpty()
			;
		// @formatter:on
	}

	@Test
	public void delete_json_otherType() throws Exception {
		// GIVEN
		insertRecord(streamId);

		// WHEN
		// @formatter:off
		performJson(delete(PATH), """
				{"created":%d,"nodeId":%d,"sourceId":"%s","type":"%s"}
				""".formatted(DATE.toEpochMilli(), nodeId, SOURCE_ID, Mark))
			// THEN
			.andExpect(status().isForbidden())
			.andExpect(jsonPath("$.success", is(false)))
			;
		// @formatter:on
		thenOnlyRecord("Record of another type not deleted", streamId, DATE, 1000, 1, null);
	}

	@ParameterizedTest
	@MethodSource("sourcePatterns")
	public void delete_sourcePattern(String sourceId) throws Exception {
		// GIVEN
		insertRecord(streamId);

		// WHEN
		// @formatter:off
		performJson(delete(PATH), """
				{"created":%d,"nodeId":%d,"sourceId":"%s"}
				""".formatted(DATE.toEpochMilli(), nodeId, sourceId))
			// THEN
			.andExpect(status().isForbidden())
			.andExpect(jsonPath("$.success", is(false)))
			;
		mvc.perform(delete(PATH)
				.queryParam("nodeId", nodeId.toString())
				.queryParam("sourceId", sourceId)
				.queryParam("date", DATE.toString())
				.accept(MediaType.APPLICATION_JSON))
			.andExpect(status().isForbidden())
			.andExpect(jsonPath("$.success", is(false)))
			;
		// @formatter:on
		thenOnlyRecord("Record not deleted", streamId, DATE, 1000, 1, null);
	}

	@Test
	public void delete_parameters() throws Exception {
		// GIVEN
		insertRecord(streamId);

		// WHEN
		// @formatter:off
		mvc.perform(delete(PATH)
				.queryParam("nodeId", nodeId.toString())
				.queryParam("sourceId", SOURCE_ID)
				.queryParam("date", DATE.toString())
				.accept(MediaType.APPLICATION_JSON))
			// THEN
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.success", is(true)))
			;
		then(listDatumAuxiliary(jdbcTemplate))
			.as("Record deleted")
			.isEmpty()
			;
		// @formatter:on
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', textBlock = """
			nodeId,date           | sourceId
			nodeId,date,sourceIds | sourceId
			nodeId,sourceId       | date
			date,sourceId         | nodeId
			nodeId                | date
			date                  | nodeId
			sourceId              | nodeId
			""")
	public void delete_parameters_missing(String names, String missing) throws Exception {
		// GIVEN
		insertRecord(streamId);

		final Map<String, String> values = Map.of("nodeId", nodeId.toString(), "date", DATE.toString(),
				"sourceId", SOURCE_ID, "sourceIds", SOURCE_ID);
		final MockHttpServletRequestBuilder request = delete(PATH).accept(MediaType.APPLICATION_JSON);
		for ( String name : names.split(",") ) {
			request.queryParam(name, values.get(name));
		}

		// WHEN
		// @formatter:off
		mvc.perform(request)
			// THEN
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.success", is(false)))
			.andExpect(jsonPath("$.message", is("Missing required parameter [" + missing + "].")))
			;
		// @formatter:on
		thenOnlyRecord("Record not deleted", streamId, DATE, 1000, 1, null);
	}

	@Test
	public void delete_json_incompleteParameters() throws Exception {
		// GIVEN
		insertRecord(streamId);

		// WHEN
		// @formatter:off
		performJson(delete(PATH).queryParam("nodeId", nodeId.toString()), """
				{"created":%d,"nodeId":%d,"sourceId":"%s"}
				""".formatted(DATE.toEpochMilli(), nodeId, SOURCE_ID))
			// THEN
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.success", is(false)))
			.andExpect(jsonPath("$.message", is("Missing required parameter [date].")))
			;
		// @formatter:on
		thenOnlyRecord("Record in body not deleted", streamId, DATE, 1000, 1, null);
	}

}
