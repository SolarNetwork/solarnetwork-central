/* ==================================================================
 * DatumStreamMetadataControllerWebTests.java - 24/12/2026 11:40:12 am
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

import static java.util.Map.entry;
import static net.solarnetwork.central.security.SecurityTokenStatus.Active;
import static net.solarnetwork.central.security.SecurityTokenType.User;
import static net.solarnetwork.central.test.CommonDbTestUtils.insertSecurityToken;
import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static net.solarnetwork.central.test.CommonTestUtils.randomString;
import static net.solarnetwork.security.AuthorizationUtils.AUTHORIZATION_DATE_HEADER_FORMATTER;
import static net.solarnetwork.security.AuthorizationUtils.SN_DATE_HEADER;
import static org.assertj.core.api.BDDAssertions.then;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import net.solarnetwork.central.reg.web.api.v1.DatumStreamMetadataController;
import net.solarnetwork.central.test.AbstractJUnit5CentralTransactionalTest;
import net.solarnetwork.security.Snws2AuthorizationBuilder;

/**
 * Web API level integration tests for the {@link DatumStreamMetadataController}
 * class.
 *
 * @author matt
 * @version 1.0
 */
@SpringBootTest
@AutoConfigureMockMvc
public class DatumStreamMetadataControllerWebTests extends AbstractJUnit5CentralTransactionalTest {

	private static final String PATH = "/api/v1/sec/datum/stream/meta/node";

	private static final String SOURCE_ID = "/test/meter";

	private static final String ALIAS_SOURCE_ID = "/test/alias";

	private static final List<HttpMethod> WRITE_METHODS = List.of(HttpMethod.PATCH, HttpMethod.POST);

	private static final List<String> INVALID_SOURCE_IDS = List.of("", " ", "x".repeat(65));

	@Autowired
	private MockMvc mvc;

	private Long userId;
	private String tokenId;
	private String tokenSecret;
	private Long nodeId;
	private UUID streamId;
	private UUID otherStreamId;

	@BeforeEach
	public void setup() {
		setupTestLocation();

		userId = randomLong();
		setupTestUser(userId, randomString() + "@localhost");
		tokenId = randomString(20);
		tokenSecret = randomString();
		insertSecurityToken(jdbcTemplate, tokenId, tokenSecret, userId, Active, User, null);
		nodeId = insertNode(userId);
		streamId = insertStream(nodeId);

		final Long otherUserId = randomLong();
		setupTestUser(otherUserId, randomString() + "@localhost");
		otherStreamId = insertStream(insertNode(otherUserId));
	}

	private Long insertNode(Long userId) {
		final Long id = randomLong();
		setupTestNode(id);
		setupTestUserNode(userId, id);
		return id;
	}

	private UUID insertStream(Long nodeId) {
		final UUID id = UUID.randomUUID();
		jdbcTemplate.update("""
				INSERT INTO solardatm.da_datm_meta (stream_id, node_id, source_id, names_i, names_a)
				VALUES (?, ?, ?, '{watts,volts}', '{wattHours}')
				""", id, nodeId, SOURCE_ID);
		return id;
	}

	private UUID insertAlias() {
		final UUID id = UUID.randomUUID();
		jdbcTemplate.update("""
				INSERT INTO solardatm.da_datm_alias (stream_id, node_id, source_id, alias_node_id
					, alias_source_id)
				VALUES (?, ?, ?, ?, ?)
				""", id, nodeId, SOURCE_ID, nodeId, ALIAS_SOURCE_ID);
		return id;
	}

	private Map<String, Object> alias(UUID id) {
		return jdbcTemplate.queryForMap("""
				SELECT node_id, source_id, alias_node_id, alias_source_id
				FROM solardatm.da_datm_alias
				WHERE stream_id = ?
				""", id);
	}

	private Map<String, Object> stream(UUID id) {
		return jdbcTemplate.queryForMap("""
				SELECT node_id, source_id, array_to_string(names_i, ',') AS names_i
					, array_to_string(names_a, ',') AS names_a
					, array_to_string(names_s, ',') AS names_s
				FROM solardatm.da_datm_meta
				WHERE stream_id = ?
				""", id);
	}

	/**
	 * Perform a signed request.
	 *
	 * @param method
	 *        the HTTP method
	 * @param path
	 *        the path
	 * @param query
	 *        the query parameters
	 * @param form
	 *        the form fields, to send in the request body
	 * @return the result
	 */
	private ResultActions perform(HttpMethod method, String path, Map<String, String> query,
			Map<String, String> form) throws Exception {
		final Instant now = Instant.now();
		final Map<String, String> signed = new LinkedHashMap<>(query);
		signed.putAll(form);
		final Snws2AuthorizationBuilder auth = new Snws2AuthorizationBuilder(tokenId)
				.method(method.name()).host("localhost").path(path).useSnDate(true).date(now)
				.queryParams(signed);
		final MockHttpServletRequestBuilder req = request(method, path)
				.accept(MediaType.APPLICATION_JSON);
		query.forEach(req::queryParam);
		if ( !form.isEmpty() ) {
			auth.contentType(MediaType.APPLICATION_FORM_URLENCODED_VALUE + ";charset=UTF-8");
			req.contentType(MediaType.APPLICATION_FORM_URLENCODED);
			// the servlet container turns only a POST form into parameters
			form.forEach(method == HttpMethod.POST ? req::param : req::formField);
		}
		auth.saveSigningKey(tokenSecret);
		req.header(SN_DATE_HEADER, AUTHORIZATION_DATE_HEADER_FORMATTER.format(now))
				.header(HttpHeaders.AUTHORIZATION, auth.build());
		return mvc.perform(req);
	}

	private ResultActions perform(HttpMethod method, UUID streamId, Map<String, String> query)
			throws Exception {
		return perform(method, PATH + '/' + streamId, query, Map.of());
	}

	private void thenStreamUnchanged(String msg, UUID id) {
		// @formatter:off
		then(stream(id))
			.as(msg)
			.contains(entry("source_id", SOURCE_ID), entry("names_i", "watts,volts"),
					entry("names_a", "wattHours"))
			.containsEntry("names_s", null)
			;
		// @formatter:on
	}

	@Test
	public void view() throws Exception {
		// WHEN
		// @formatter:off
		perform(HttpMethod.GET, streamId, Map.of())
			// THEN
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.success", is(true)))
			.andExpect(jsonPath("$.data.streamId", is(streamId.toString())))
			.andExpect(jsonPath("$.data.kind", is("n")))
			.andExpect(jsonPath("$.data.objectId", is(nodeId)))
			.andExpect(jsonPath("$.data.sourceId", is(SOURCE_ID)))
			.andExpect(jsonPath("$.data.i", contains("watts", "volts")))
			.andExpect(jsonPath("$.data.a", contains("wattHours")))
			.andExpect(jsonPath("$.data.s").doesNotExist())
			;
		// @formatter:on
	}

	@Test
	public void view_unknownOrOtherUser() throws Exception {
		for ( UUID id : List.of(UUID.randomUUID(), otherStreamId) ) {
			// WHEN
			// @formatter:off
			perform(HttpMethod.GET, id, Map.of())
				// THEN
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.success", is(false)))
				;
			// @formatter:on
		}
	}

	@Test
	public void view_alias() throws Exception {
		// WHEN
		// @formatter:off
		perform(HttpMethod.GET, insertAlias(), Map.of())
			// THEN
			.andExpect(status().isForbidden())
			.andExpect(jsonPath("$.success", is(false)))
			;
		// @formatter:on
	}

	@Test
	public void view_deniedByPolicy() throws Exception {
		// GIVEN
		tokenId = randomString(20);
		insertSecurityToken(jdbcTemplate, tokenId, tokenSecret, userId, Active, User, """
				{"sourceIds":["/other/**"]}""");

		// WHEN
		// @formatter:off
		perform(HttpMethod.GET, streamId, Map.of())
			// THEN
			.andExpect(status().isForbidden())
			.andExpect(jsonPath("$.success", is(false)))
			;
		// @formatter:on
	}

	@Test
	public void updateIds_query() throws Exception {
		// GIVEN
		final Long newNodeId = insertNode(userId);

		// WHEN
		// @formatter:off
		perform(HttpMethod.PATCH, streamId,
				Map.of("nodeId", newNodeId.toString(), "sourceId", "/test/new"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.streamId", is(streamId.toString())))
			.andExpect(jsonPath("$.data.objectId", is(newNodeId)))
			.andExpect(jsonPath("$.data.sourceId", is("/test/new")))
			;

		// THEN
		then(stream(streamId))
			.as("Stream IDs updated")
			.contains(entry("node_id", newNodeId), entry("source_id", "/test/new"))
			;
		// @formatter:on
	}

	@Test
	public void updateIds_form() throws Exception {
		// WHEN
		// @formatter:off
		perform(HttpMethod.PATCH, PATH + '/' + streamId, Map.of(), Map.of("sourceId", "/test/new"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.objectId", is(nodeId)))
			.andExpect(jsonPath("$.data.sourceId", is("/test/new")))
			;

		// THEN
		then(stream(streamId))
			.as("Only source ID updated")
			.contains(entry("node_id", nodeId), entry("source_id", "/test/new"))
			;
		// @formatter:on
	}

	@Test
	public void updateIds_streamParameter() throws Exception {
		// WHEN
		perform(HttpMethod.PATCH, PATH, Map.of("streamId", streamId.toString(), "sourceId", "/test/new"),
				Map.of()).andExpect(status().isOk())
						.andExpect(jsonPath("$.data.sourceId", is("/test/new")));

		// THEN
		// @formatter:off
		then(stream(streamId))
			.as("Source ID updated")
			.containsEntry("source_id", "/test/new")
			;
		// @formatter:on
	}

	@Test
	public void updateIds_noIds() throws Exception {
		// WHEN
		perform(HttpMethod.PATCH, streamId, Map.of()).andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.success", is(false)));

		// THEN
		thenStreamUnchanged("Stream unchanged without IDs", streamId);
	}

	@Test
	public void updateIds_sourceMaximumLength() throws Exception {
		// GIVEN
		final String sourceId = "x".repeat(64);

		// WHEN
		perform(HttpMethod.PATCH, streamId, Map.of("sourceId", sourceId)).andExpect(status().isOk());

		// THEN
		// @formatter:off
		then(stream(streamId))
			.as("Longest source ID saved")
			.containsEntry("source_id", sourceId)
			;
		// @formatter:on
	}

	@Test
	public void update_sourceInvalid() throws Exception {
		for ( HttpMethod method : WRITE_METHODS ) {
			for ( String sourceId : INVALID_SOURCE_IDS ) {
				// WHEN
				// @formatter:off
				perform(method, streamId, Map.of("sourceId", sourceId))
					.andExpect(status().isUnprocessableContent())
					.andExpect(jsonPath("$.success", is(false)))
					.andExpect(jsonPath("$.code", is("VAL.00004")))
					.andExpect(jsonPath("$.errors[0].location", is("sourceId")))
					;
				perform(method, PATH, Map.of("streamId", streamId.toString(), "sourceId", sourceId),
						Map.of())
					.andExpect(status().isUnprocessableContent())
					.andExpect(jsonPath("$.code", is("VAL.00004")))
					.andExpect(jsonPath("$.errors[0].location", is("sourceId")))
					;
				// @formatter:on
			}
		}

		// THEN
		thenStreamUnchanged("Stream unchanged by invalid source IDs", streamId);
	}

	@Test
	public void update_unknownOrOtherUser() throws Exception {
		for ( HttpMethod method : WRITE_METHODS ) {
			for ( UUID id : List.of(UUID.randomUUID(), otherStreamId) ) {
				// WHEN
				// @formatter:off
				perform(method, id, Map.of("sourceId", "/test/new"))
					.andExpect(status().isForbidden())
					.andExpect(jsonPath("$.success", is(false)))
					;
				// @formatter:on
			}
		}

		// THEN
		thenStreamUnchanged("Other user's stream unchanged", otherStreamId);
	}

	@ParameterizedTest
	@CsvSource(textBlock = """
			# method, field, value
			PATCH, sourceId, /test/new
			POST,  sourceId, /test/new
			POST,  i,        'power,volts'
			""")
	public void update_alias(HttpMethod method, String field, String value) throws Exception {
		// GIVEN
		final UUID aliasId = insertAlias();

		// WHEN
		// @formatter:off
		for ( ResultActions result : List.of(
				perform(method, aliasId, Map.of(field, value)),
				perform(method, PATH, Map.of("streamId", aliasId.toString(), field, value), Map.of())) ) {
			result
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.success", is(false)))
				;
		}

		// THEN
		then(alias(aliasId))
			.as("Alias unchanged")
			.contains(entry("node_id", nodeId), entry("source_id", SOURCE_ID),
					entry("alias_node_id", nodeId), entry("alias_source_id", ALIAS_SOURCE_ID))
			;
		// @formatter:on
		thenStreamUnchanged("Original stream of the alias unchanged", streamId);
	}

	@Test
	public void updateAttributes_query() throws Exception {
		// WHEN
		// @formatter:off
		perform(HttpMethod.POST, streamId, Map.of("i", "power,volts,amps", "a", "energy"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.streamId", is(streamId.toString())))
			.andExpect(jsonPath("$.data.i", contains("power", "volts", "amps")))
			.andExpect(jsonPath("$.data.a", contains("energy")))
			;

		// THEN
		then(stream(streamId))
			.as("Property names replaced, IDs unchanged")
			.contains(entry("node_id", nodeId), entry("source_id", SOURCE_ID),
					entry("names_i", "power,volts,amps"), entry("names_a", "energy"))
			;
		// @formatter:on
	}

	@Test
	public void updateAttributes_form() throws Exception {
		// WHEN
		// @formatter:off
		perform(HttpMethod.POST, PATH + '/' + streamId, Map.of(),
				Map.of("i", "power,volts", "sourceId", "/test/new"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.sourceId", is("/test/new")))
			.andExpect(jsonPath("$.data.i", contains("power", "volts")))
			;

		// THEN
		then(stream(streamId))
			.as("Source ID and instantaneous names replaced, others unchanged")
			.contains(entry("node_id", nodeId), entry("source_id", "/test/new"),
					entry("names_i", "power,volts"), entry("names_a", "wattHours"))
			;
		// @formatter:on
	}

	@Test
	public void updateAttributes_namesForMissingList() throws Exception {
		// WHEN
		// @formatter:off
		perform(HttpMethod.POST, streamId, Map.of("s", "phase,state"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.i", contains("watts", "volts")))
			.andExpect(jsonPath("$.data.a", contains("wattHours")))
			.andExpect(jsonPath("$.data.s", contains("phase", "state")))
			;

		// THEN
		then(stream(streamId))
			.as("Status names added to stream that had none, others unchanged")
			.contains(entry("names_i", "watts,volts"), entry("names_a", "wattHours"),
					entry("names_s", "phase,state"))
			;
		// @formatter:on
	}

	@Test
	public void updateAttributes_emptyListForMissingList() throws Exception {
		// WHEN
		// @formatter:off
		perform(HttpMethod.POST, PATH + '/' + streamId, Map.of(), Map.of("i", "power,volts", "s", ""))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.i", contains("power", "volts")))
			.andExpect(jsonPath("$.data.s").doesNotExist())
			;

		// THEN
		then(stream(streamId))
			.as("Instantaneous names replaced when empty status list given for stream that has none")
			.containsEntry("names_i", "power,volts")
			;
		// @formatter:on
	}

	@ParameterizedTest
	@CsvSource(textBlock = """
			# field, names, error location, error code, error message
			i, 'x,,y',  i[1].<list element>, NotBlank, Instantaneous property names must not be empty.
			i, 'x, ,y', i[1].<list element>, NotBlank, Instantaneous property names must not be empty.
			i, 'x,y,',  i[2].<list element>, NotBlank, Instantaneous property names must not be empty.
			a, ',x',    a[0].<list element>, NotBlank, Accumulating property names must not be empty.
			s, 'x,',    s[1].<list element>, NotBlank, Status property names must not be empty.
			i, 'x,y,x', i, UniqueElements, Instantaneous property names must be unique.
			a, 'x,x',   a, UniqueElements, Accumulating property names must be unique.
			s, 'x, x',  s, UniqueElements, Status property names must be unique.
			""")
	public void updateAttributes_blankOrRepeatedNames(String field, String names, String location,
			String code, String message) throws Exception {
		// WHEN
		// @formatter:off
		for ( ResultActions result : List.of(
				perform(HttpMethod.POST, PATH + '/' + streamId, Map.of(), Map.of(field, names)),
				perform(HttpMethod.POST, PATH, Map.of("streamId", streamId.toString(), field, names),
						Map.of())) ) {
			result
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.success", is(false)))
				.andExpect(jsonPath("$.code", is("VAL.00004")))
				.andExpect(jsonPath("$.message", is(message)))
				.andExpect(jsonPath("$.errors", hasSize(1)))
				.andExpect(jsonPath("$.errors[0].location", is(location)))
				.andExpect(jsonPath("$.errors[0].code", is(code)))
				.andExpect(jsonPath("$.errors[0].message", is(message)))
				;
		}
		// @formatter:on

		// THEN
		thenStreamUnchanged("Stream unchanged by blank or repeated names", streamId);
	}

	@Test
	public void updateAttributes_sameNameInTwoLists() throws Exception {
		// WHEN
		perform(HttpMethod.POST, streamId, Map.of("i", "x, X", "a", "x")).andExpect(status().isOk());

		// THEN
		// @formatter:off
		then(stream(streamId))
			.as("A name can be in two lists, and letter case makes a different name")
			.contains(entry("names_i", "x,X"), entry("names_a", "x"))
			;
		// @formatter:on
	}

	@Test
	public void updateAttributes_tooFewNames() throws Exception {
		// WHEN
		perform(HttpMethod.POST, streamId, Map.of("i", "power")).andExpect(status().isOk())
				.andExpect(jsonPath("$.success", is(true))).andExpect(jsonPath("$.data").doesNotExist());

		// THEN
		thenStreamUnchanged("Stream unchanged by a list with fewer names", streamId);
	}

	@Test
	public void updateAttributes_noAttributes() throws Exception {
		// WHEN
		perform(HttpMethod.POST, streamId, Map.of()).andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.success", is(false)));

		// THEN
		thenStreamUnchanged("Stream unchanged without attributes", streamId);
	}

}
