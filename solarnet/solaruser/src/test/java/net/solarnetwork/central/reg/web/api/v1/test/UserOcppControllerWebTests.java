/* ==================================================================
 * UserOcppControllerWebTests.java - 27/12/2026 6:26:02 am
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

import static net.solarnetwork.central.reg.config.WebSecurityConfig.OCPP_AUTHORITY;
import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static net.solarnetwork.central.test.CommonTestUtils.randomString;
import static org.assertj.core.api.BDDAssertions.from;
import static org.assertj.core.api.BDDAssertions.then;
import static org.assertj.core.api.BDDAssertions.thenObject;
import static org.assertj.core.api.BDDAssertions.tuple;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.params.provider.Arguments.arguments;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.userdetails.User;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.util.StringUtils;
import net.solarnetwork.central.ocpp.config.SolarNetOcppConfiguration;
import net.solarnetwork.central.reg.web.api.v1.UserOcppController;
import net.solarnetwork.central.security.AuthenticatedToken;
import net.solarnetwork.central.security.AuthenticatedUser;
import net.solarnetwork.central.security.SecurityTokenType;
import net.solarnetwork.central.test.AbstractJUnit5CentralTransactionalTest;
import net.solarnetwork.codec.jackson.CborUtils;
import net.solarnetwork.codec.jackson.JsonUtils;
import net.solarnetwork.domain.BasicSecurityPolicy;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * Web API level integration tests for the {@link UserOcppController} class.
 *
 * @author matt
 * @version 1.1
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles(SolarNetOcppConfiguration.OCPP_V16)
public class UserOcppControllerWebTests extends AbstractJUnit5CentralTransactionalTest {

	private static final String CHARGERS_PATH = "/api/v1/sec/user/ocpp/chargers";

	@Autowired
	private MockMvc mvc;

	private Long userId;
	private Long nodeId;
	private Long chargePointId;

	@BeforeEach
	public void setup() {
		userId = randomLong();
		setupTestUser(userId);
		nodeId = randomLong();
		setupTestLocation();
		setupTestNode(nodeId);
		setupTestUserNode(userId, nodeId);

		chargePointId = randomLong();
		jdbcTemplate.update("""
				INSERT INTO solarev.ocpp_charge_point (id, user_id, node_id, ident, vendor, model)
				VALUES (?, ?, ?, ?, 'Test', 'Charger')
				""", chargePointId, userId, nodeId, randomString());
	}

	/**
	 * Get an authentication for the test user, with the authority required by
	 * the OCPP endpoints.
	 *
	 * @return the authentication
	 */
	private Authentication ocppUser() {
		var user = new User("test" + userId + "@localhost", "password",
				AuthorityUtils.createAuthorityList("ROLE_USER", OCPP_AUTHORITY));
		var principal = new AuthenticatedUser(user, userId, "Test", false);
		return new UsernamePasswordAuthenticationToken(principal, "password",
				principal.getAuthorities());
	}

	/**
	 * Perform a list request, and verify the media type of the response.
	 *
	 * @param path
	 *        the path to request, relative to the chargers path
	 * @param accept
	 *        the {@code Accept} header value, or {@code null} for no header
	 * @param mediaType
	 *        the expected media type
	 * @return the response body
	 */
	private JsonNode performList(String path, @Nullable String accept, String mediaType)
			throws Exception {
		final MockHttpServletRequestBuilder request = get(CHARGERS_PATH + path)
				.with(authentication(ocppUser()));
		if ( accept != null ) {
			request.header(HttpHeaders.ACCEPT, accept);
		}
		// @formatter:off
		final byte[] result = mvc.perform(request)
			.andExpect(status().isOk())
			.andExpect(content().contentTypeCompatibleWith(mediaType))
			.andReturn().getResponse().getContentAsByteArray()
			;
		// @formatter:on
		final ObjectMapper mapper = (mediaType.equals(MediaType.APPLICATION_CBOR_VALUE)
				? CborUtils.CBOR_OBJECT_MAPPER
				: JsonUtils.JSON_OBJECT_MAPPER);
		return mapper.readTree(result);
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', textBlock = """
			# accept                 | response
			application/json         | application/json
			application/cbor         | application/cbor
			*/*                      | application/json
			application/cbor, */*    | application/cbor
			                         | application/json
			""")
	public void listChargePointStatus_format(@Nullable String accept, String mediaType)
			throws Exception {
		// GIVEN
		jdbcTemplate.update("""
				INSERT INTO solarev.ocpp_charge_point_status
					(user_id, cp_id, connected_to, session_id, connected_date)
				VALUES (?, ?, 'test', 'abc', CURRENT_TIMESTAMP)
				""", userId, chargePointId);

		// WHEN
		final JsonNode result = performList("/status", accept, mediaType);

		// THEN
		// @formatter:off
		then(result.path("success").booleanValue())
			.as("Success returned")
			.isTrue()
			;
		then(result.path("data"))
			.as("Status of the user's charger returned")
			.extracting(n -> n.path("chargePointId").longValue())
			.containsExactly(chargePointId)
			;
		// @formatter:on
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', textBlock = """
			# accept                 | response
			application/json         | application/json
			application/cbor         | application/cbor
			*/*                      | application/json
			application/cbor, */*    | application/cbor
			                         | application/json
			""")
	public void listChargePointActionStatus_format(@Nullable String accept, String mediaType)
			throws Exception {
		// GIVEN
		jdbcTemplate.update("""
				INSERT INTO solarev.ocpp_charge_point_action_status
					(user_id, cp_id, evse_id, conn_id, action, msg_id, ts)
				VALUES (?, ?, 2, 1, 'Heartbeat', 'abc', CURRENT_TIMESTAMP)
				""", userId, chargePointId);

		// WHEN
		final JsonNode result = performList("/action-status", accept, mediaType);

		// THEN
		// @formatter:off
		then(result.path("success").booleanValue())
			.as("Success returned")
			.isTrue()
			;
		then(result.path("data"))
			.as("Action status of the user's charger returned")
			.extracting(n -> n.path("chargePointId").longValue(), n -> n.path("evseId").intValue(),
					n -> n.path("connectorId").intValue(), n -> n.path("action").stringValue())
			.containsExactly(tuple(chargePointId, 2, 1, "Heartbeat"))
			;
		// @formatter:on
	}

	private static final String OCPP_PATH = "/api/v1/sec/user/ocpp";

	private static String chars(int count) {
		return "x".repeat(count);
	}

	/**
	 * Replace the {@code $user}, {@code $node}, and {@code $charger} variables
	 * with the IDs of this test.
	 */
	private String resolve(String text) {
		return text.replace("$user", userId.toString()).replace("$node", nodeId.toString())
				.replace("$charger", chargePointId.toString());
	}

	private ResultActions performRequest(HttpMethod method, String path, @Nullable String json)
			throws Exception {
		return performRequest(ocppUser(), method, path, json);
	}

	private ResultActions performRequest(Authentication actor, HttpMethod method, String path,
			@Nullable String json) throws Exception {
		final MockHttpServletRequestBuilder req = request(method, URI.create(OCPP_PATH + resolve(path)))
				.accept(MediaType.APPLICATION_JSON).with(csrf()).with(authentication(actor));
		if ( json != null ) {
			req.contentType(MediaType.APPLICATION_JSON).content(resolve(json));
		}
		return mvc.perform(req);
	}

	private JsonNode performForData(HttpMethod method, String path, @Nullable String json, int status)
			throws Exception {
		final String result = performRequest(method, path, json).andExpect(status().is(status))
				.andReturn().getResponse().getContentAsString();
		return JsonUtils.JSON_OBJECT_MAPPER.readTree(result).path("data");
	}

	private UUID insertSession(Long chargePointId) {
		return insertSession(chargePointId, "1");
	}

	private UUID insertSession(Long chargePointId, String transactionId) {
		final UUID id = UUID.randomUUID();
		jdbcTemplate.update("""
				INSERT INTO solarev.ocpp_charge_sess (id, auth_id, cp_id, conn_id, tx_id)
				VALUES (?, 'abc', ?, 1, ?)
				""", id, chargePointId, transactionId);
		return id;
	}

	/** Transaction IDs are numbers for OCPP 1.6, and any text for OCPP 2. */
	@ParameterizedTest
	@CsvSource(delimiter = '|', textBlock = """
			transactionId=1       | 1
			transactionId=abc     | abc
			transactionIds=1,abc  | 1,abc
			transactionIds=abc,1  | 1,abc
			transactionId=def     | ''
			transactionId=-1      | ''
			""")
	public void listSessions_transactionId(String query, String expected) throws Exception {
		// GIVEN
		for ( String transactionId : List.of("1", "2", "abc") ) {
			insertSession(chargePointId, transactionId);
		}

		// WHEN
		final JsonNode result = performForData(HttpMethod.GET, "/sessions?" + query, null, 200);

		// THEN
		// @formatter:off
		then(result.path("results"))
			.as("Sessions returned for the transaction IDs")
			.extracting(n -> n.path("transactionId").stringValue())
			.containsExactlyInAnyOrder(StringUtils.commaDelimitedListToStringArray(expected))
			;
		// @formatter:on
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', textBlock = """
			orderBy=charger&max=2           | 0 | 2
			orderBy=DATE~&max=2&offset=2    | 2 | 1
			orderBy=foo,date&max=2&offset=2 | 2 | 1
			""")
	public void listSessions_page(String query, long offset, int count) throws Exception {
		// GIVEN
		for ( String transactionId : List.of("1", "2", "3") ) {
			insertSession(chargePointId, transactionId);
		}

		// WHEN
		final JsonNode result = performForData(HttpMethod.GET, "/sessions?" + query, null, 200);

		// THEN
		// @formatter:off
		thenObject(result)
			.as("Offset of the page returned")
			.returns(offset, from(n -> n.path("startingOffset").asLong()))
			.as("Count of the page returned")
			.returns(count, from(n -> n.path("returnedResultCount").asInt()))
			;
		// @formatter:on
	}

	/** The example of the API documentation has no EVSE ID. */
	@Test
	public void saveConnector_withoutEvseId() throws Exception {
		// WHEN
		final JsonNode result = performForData(HttpMethod.POST, "/connectors", """
				{"chargePointId":$charger, "connectorId":1, "userId":$user,
				"info":{"status":"Available", "errorCode":"NoError"}}
				""", 200);

		// THEN
		// @formatter:off
		thenObject(result)
			.as("Saved for the first EVSE")
			.returns(0, from(n -> n.path("evseId").intValue()))
			.returns(1, from(n -> n.path("connectorId").intValue()))
			.returns("Available", from(n -> n.path("info").path("status").stringValue()))
			.returns("NoError", from(n -> n.path("info").path("errorCode").stringValue()))
			;
		// @formatter:on
	}

	/**
	 * Get an authentication for a token of the test user that is limited to
	 * some nodes.
	 */
	private Authentication ocppToken(Long... nodeIds) {
		final var authorities = AuthorityUtils.createAuthorityList("ROLE_USER", OCPP_AUTHORITY);
		final var principal = new AuthenticatedToken(new User(randomString(20), "", authorities),
				SecurityTokenType.User, userId,
				BasicSecurityPolicy.builder().withNodeIds(Set.of(nodeIds)).build());
		return new UsernamePasswordAuthenticationToken(principal, "", authorities);
	}

	/**
	 * A token that is limited to some nodes can change the chargers of those
	 * nodes only, and move them between those nodes only.
	 */
	@Test
	public void saveCharger_nodeLimitedToken() throws Exception {
		// GIVEN
		final Long nodeId2 = randomLong();
		final Long nodeId3 = randomLong();
		for ( Long id : List.of(nodeId2, nodeId3) ) {
			setupTestNode(id);
			setupTestUserNode(userId, id);
		}
		final Authentication token = ocppToken(nodeId, nodeId2);
		final String json = """
				{"id":%s, "userId":$user, "nodeId":%s,
				"info":{"id":"%s", "chargePointVendor":"V", "chargePointModel":"M"}}
				""";

		// WHEN
		final ResultActions created = performRequest(token, HttpMethod.POST, "/chargers",
				json.formatted(null, nodeId2, "new"));
		final ResultActions createdDenied = performRequest(token, HttpMethod.POST, "/chargers",
				json.formatted(null, nodeId3, "denied"));
		final ResultActions moved = performRequest(token, HttpMethod.POST, "/chargers",
				json.formatted(chargePointId, nodeId2, "moved"));
		final ResultActions movedDenied = performRequest(token, HttpMethod.POST, "/chargers",
				json.formatted(chargePointId, nodeId3, "denied"));
		// the owner moves the charger to a node the token is not allowed to use
		final ResultActions movedByUser = performRequest(HttpMethod.POST, "/chargers",
				json.formatted(chargePointId, nodeId3, "user"));
		final ResultActions takenBack = performRequest(token, HttpMethod.POST, "/chargers",
				json.formatted(chargePointId, nodeId2, "denied"));

		// THEN
		// @formatter:off
		created.andExpect(status().isCreated())
			.andExpect(jsonPath("$.data.nodeId", is(nodeId2)))
			;
		moved.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.nodeId", is(nodeId2)))
			;
		movedByUser.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.nodeId", is(nodeId3)))
			;
		for ( ResultActions denied : List.of(createdDenied, movedDenied, takenBack) ) {
			denied.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.message", is("ACCESS_DENIED")))
				;
		}
		then(jdbcTemplate.queryForList(
				"SELECT node_id, ident FROM solarev.ocpp_charge_point WHERE user_id = ? ORDER BY ident",
				userId))
			.as("Nothing saved by the requests that were denied")
			.extracting(row -> row.get("node_id"), row -> row.get("ident"))
			.containsExactly(tuple(nodeId2, "new"), tuple(nodeId3, "user"))
			;
		// @formatter:on
	}

	/**
	 * A token that is limited to some nodes can change the settings and
	 * connectors of the chargers of those nodes only, and delete those chargers
	 * only.
	 */
	@ParameterizedTest
	@CsvSource(delimiter = '|', quoteCharacter = '`', nullValues = "-",
			textBlock = """
					POST   | /chargers/settings           | {"chargePointId":$charger, "userId":$user, "sourceIdTemplate":"/new"}
					DELETE | /chargers/$charger/settings  | -
					POST   | /connectors                  | {"chargePointId":$charger, "connectorId":1, "userId":$user, "info":{"info":"new"}}
					POST   | /connectors                  | {"chargePointId":$charger, "connectorId":2, "userId":$user, "info":{"info":"new"}}
					DELETE | /connectors/$charger/1       | -
					DELETE | /connectors/$charger/0/1     | -
					DELETE | /chargers/$charger           | -
					""")
	public void changeCharger_nodeLimitedToken(String method, String path, @Nullable String json)
			throws Exception {
		// GIVEN
		final Long otherNodeId = randomLong();
		setupTestNode(otherNodeId);
		setupTestUserNode(userId, otherNodeId);
		performForData(HttpMethod.POST, "/chargers/settings", """
				{"chargePointId":$charger, "userId":$user, "sourceIdTemplate":"/old"}
				""", 200);
		performForData(HttpMethod.POST, "/connectors", """
				{"chargePointId":$charger, "connectorId":1, "userId":$user, "info":{"info":"old"}}
				""", 200);
		final List<Map<String, Object>> before = chargerRows();

		// WHEN
		final ResultActions denied = performRequest(ocppToken(otherNodeId), HttpMethod.valueOf(method),
				path, json);
		final List<Map<String, Object>> afterDenied = chargerRows();
		final ResultActions allowed = performRequest(ocppToken(otherNodeId, nodeId),
				HttpMethod.valueOf(method), path, json);
		final List<Map<String, Object>> afterAllowed = chargerRows();

		// THEN
		// @formatter:off
		denied.andExpect(status().isForbidden())
			.andExpect(jsonPath("$.message", is("ACCESS_DENIED")))
			;
		then(afterDenied)
			.as("Charger of another node not changed")
			.isEqualTo(before)
			;
		allowed.andExpect(status().isOk());
		then(afterAllowed)
			.as("Charger of an allowed node changed")
			.isNotEqualTo(before)
			;
		// @formatter:on
	}

	/** Get the chargers of the test user with their settings and connectors. */
	private List<Map<String, Object>> chargerRows() {
		return jdbcTemplate.queryForList("""
				SELECT cp.id, cps.source_id_tmpl, cc.conn_id, cc.info
				FROM solarev.ocpp_charge_point cp
				LEFT OUTER JOIN solarev.ocpp_charge_point_settings cps ON cps.cp_id = cp.id
				LEFT OUTER JOIN solarev.ocpp_charge_point_conn cc ON cc.cp_id = cp.id
				WHERE cp.user_id = ?
				ORDER BY cp.id, cc.conn_id
				""", userId);
	}

	private List<Map<String, Object>> connectorRows() {
		return jdbcTemplate.queryForList("""
				SELECT cp_id, evse_id, conn_id, status, info
				FROM solarev.ocpp_charge_point_conn
				ORDER BY cp_id, evse_id, conn_id
				""");
	}

	/**
	 * A connector can only be saved for a charger of the account: neither
	 * updated nor created for a charger of another account.
	 *
	 * @param connectorId
	 *        the connector ID; connector 1 exists already
	 */
	@ParameterizedTest
	@ValueSource(ints = { 1, 2 })
	public void saveConnector_otherAccount(int connectorId) throws Exception {
		// GIVEN
		performForData(HttpMethod.POST, "/connectors", """
				{"chargePointId":$charger, "connectorId":1, "userId":$user,
				"info":{"status":"Available", "info":"a"}}
				""", 200);
		final List<Map<String, Object>> rows = connectorRows();

		userId = randomLong();
		setupTestUser(userId);

		// WHEN
		final ResultActions result = performRequest(HttpMethod.POST, "/connectors", """
				{"chargePointId":$charger, "connectorId":%d, "userId":$user,
				"info":{"status":"Faulted", "info":"b"}}
				""".formatted(connectorId));

		// THEN
		// @formatter:off
		result
			.andExpect(status().isForbidden())
			.andExpect(jsonPath("$.success", is(false)))
			.andExpect(jsonPath("$.message", is("UNKNOWN_OBJECT")))
			;
		then(connectorRows())
			.as("Connectors of the other account not changed")
			.isNotEmpty()
			.isEqualTo(rows)
			;
		// @formatter:on
	}

	@Test
	public void saveConnector_unknownCharger() throws Exception {
		// WHEN
		final ResultActions result = performRequest(HttpMethod.POST, "/connectors", """
				{"chargePointId":-1, "connectorId":1, "userId":$user, "info":{}}
				""");

		// THEN
		// @formatter:off
		result
			.andExpect(status().isForbidden())
			.andExpect(jsonPath("$.success", is(false)))
			.andExpect(jsonPath("$.message", is("UNKNOWN_OBJECT")))
			;
		// @formatter:on
	}

	/** Each saved object is the same as the one that is viewed later. */
	@ParameterizedTest
	@CsvSource(delimiter = '|', quoteCharacter = '`',
			textBlock = """
					/authorizations    | {"userId":$user, "token":"abc", "enabled":true, "expiryDate":"2030-01-01T00:00:00Z", "parentId":"p"} | 201 | /authorizations/%s
					/chargers          | {"userId":$user, "nodeId":$node, "enabled":true, "registrationStatus":"Accepted", "connectorCount":2, "info":{"id":"CP1", "chargePointVendor":"V", "chargePointModel":"M", "chargePointSerialNumber":"a", "chargeBoxSerialNumber":"b", "firmwareVersion":"c", "iccid":"d", "imsi":"e", "meterType":"f", "meterSerialNumber":"g"}} | 201 | /chargers/%s
					/chargers/settings | {"chargePointId":$charger, "userId":$user, "publishToSolarIn":false, "publishToSolarFlux":false, "sourceIdTemplate":"/a/{connectorId}"} | 200 | /chargers/$charger/settings
					/connectors        | {"chargePointId":$charger, "evseId":1, "connectorId":2, "userId":$user, "info":{"status":"Faulted", "errorCode":"OtherError", "info":"a", "timestamp":"2026-01-01T00:00:00Z", "vendorId":"b", "vendorErrorCode":"c"}} | 200 | /connectors/$charger/1/2
					/credentials       | {"userId":$user, "username":"$user", "password":"Secret.1", "allowedChargePoints":["CP1","CP2"]} | 201 | /credentials/%s
					/settings          | {"userId":$user, "publishToSolarIn":false, "publishToSolarFlux":false, "sourceIdTemplate":"/b/{connectorId}"} | 200 | /settings
					""")
	public void save(String path, String json, int status, String viewPath) throws Exception {
		// WHEN
		final JsonNode saved = performForData(HttpMethod.POST, path, json, status);
		final JsonNode viewed = performForData(HttpMethod.GET,
				viewPath.formatted(saved.path("id").asString("")), null, 200);

		// THEN
		// @formatter:off
		then(saved)
			.as("Saved object returned as it is viewed later")
			.isNotEmpty()
			.isEqualTo(viewed)
			;
		JsonUtils.JSON_OBJECT_MAPPER.readTree(resolve(json)).forEachEntry((name, value) -> {
			if ( value.isObject() ) {
				value.forEachEntry(
						(infoName, infoValue) -> then(dateForm(saved.path(name).path(infoName)))
					.as("Property %s of %s saved", infoName, name)
					.isEqualTo(dateForm(infoValue)));
			} else if ( name.equals("password") ) {
				then(saved.has(name))
					.as("Given password not returned")
					.isFalse()
					;
			} else {
				then(dateForm(saved.path(name)))
					.as("Property %s saved", name)
					.isEqualTo(dateForm(value))
					;
			}
		});
		// @formatter:on
	}

	/** Dates are accepted with a T, and returned with a space. */
	private static String dateForm(JsonNode value) {
		return value.toString().replaceFirst("(\\d{4}-\\d{2}-\\d{2})T", "$1 ");
	}

	@Test
	public void saveCredential_generatedPassword() throws Exception {
		// WHEN
		final JsonNode created = performForData(HttpMethod.POST, "/credentials", """
				{"userId":$user, "username":"$user"}
				""", 201);
		final JsonNode updated = performForData(HttpMethod.POST, "/credentials", """
				{"id":%s, "userId":$user, "username":"$user"}
				""".formatted(created.path("id")), 200);

		// THEN
		// @formatter:off
		then(created.path("password").stringValue())
			.as("Password generated for a new credential")
			.isNotEmpty()
			;
		then(updated.has("password"))
			.as("No password generated for an update")
			.isFalse()
			;
		// @formatter:on
	}

	/** An empty password is the same as one that is left out. */
	@Test
	public void saveCredential_emptyPassword() throws Exception {
		// WHEN
		final JsonNode created = performForData(HttpMethod.POST, "/credentials", """
				{"userId":$user, "username":"$user", "password":""}
				""", 201);
		final Long id = created.path("id").asLong();
		final String createdHash = storedPassword(id);
		final JsonNode updated = performForData(HttpMethod.POST, "/credentials", """
				{"id":%d, "userId":$user, "username":"$user", "password":""}
				""".formatted(id), 200);

		// THEN
		// @formatter:off
		then(created.path("password").asString(""))
			.as("Password generated for a new credential")
			.isNotEmpty()
			;
		then(updated.has("password"))
			.as("No password generated for an update")
			.isFalse()
			;
		then(storedPassword(id))
			.as("Existing password kept in an update")
			.isEqualTo(createdHash)
			;
		// @formatter:on
	}

	private @Nullable String storedPassword(Long credentialId) {
		return jdbcTemplate.queryForObject("SELECT password FROM solarev.ocpp_system_user WHERE id = ?",
				String.class, credentialId);
	}

	/** Clients may not know the vendor and model of a charger. */
	@Test
	public void saveCharger_emptyVendorAndModel() throws Exception {
		// WHEN
		final JsonNode saved = performForData(HttpMethod.POST, "/chargers", """
				{"userId":$user, "nodeId":$node, "connectorCount":0, "info":{"id":"CP1",
				"chargePointVendor":"", "chargePointModel":""}}
				""", 201);

		// THEN
		// @formatter:off
		then(saved.path("info").path("id").asString())
			.as("Charger saved")
			.isEqualTo("CP1")
			;
		// @formatter:on
	}

	@ParameterizedTest
	@ValueSource(strings = { "/authorizations/-1", "/chargers/-1", "/chargers/-1/settings",
			"/chargers/$charger/settings", "/connectors/$charger/1", "/connectors/$charger/0/1",
			"/credentials/-1", "/credentials?username=does-not-exist",
			"/sessions/00000000-0000-4000-8000-000000000000" })
	public void view_unknown(String path) throws Exception {
		// WHEN
		final ResultActions result = performRequest(HttpMethod.GET, path, null);

		// THEN
		// @formatter:off
		result
			.andExpect(status().isForbidden())
			.andExpect(jsonPath("$.success", is(false)))
			.andExpect(jsonPath("$.message", is("UNKNOWN_OBJECT")))
			;
		// @formatter:on
	}

	/** The same connector number can exist for each EVSE of a charger. */
	@Test
	public void viewConnector_evse() throws Exception {
		// GIVEN
		for ( int evseId : new int[] { 1, 2 } ) {
			performForData(HttpMethod.POST, "/connectors", """
					{"chargePointId":$charger, "evseId":%d, "connectorId":1, "userId":$user,
					"info":{"info":"EVSE %1$d"}}
					""".formatted(evseId), 200);
		}

		// WHEN
		final JsonNode evse1 = performForData(HttpMethod.GET, "/connectors/$charger/1/1", null, 200);
		final JsonNode evse2 = performForData(HttpMethod.GET, "/connectors/$charger/2/1", null, 200);
		final List<ResultActions> unknown = new ArrayList<>();
		for ( String path : List.of("3/1", "1", "1/2", "-1", "1/-1", "-1/1") ) {
			unknown.add(performRequest(HttpMethod.GET, "/connectors/$charger/" + path, null));
		}

		// THEN
		// @formatter:off
		then(List.of(evse1, evse2))
			.as("Connector of each EVSE returned")
			.extracting(n -> n.path("evseId").intValue(),
					n -> n.path("info").path("info").stringValue())
			.containsExactly(tuple(1, "EVSE 1"), tuple(2, "EVSE 2"))
			;
		for ( ResultActions result : unknown ) {
			result.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.message", is("UNKNOWN_OBJECT")))
				;
		}
		// @formatter:on
	}

	/** An object of another account is like one that does not exist. */
	@Test
	public void view_otherAccount() throws Exception {
		// GIVEN
		final JsonNode auth = performForData(HttpMethod.POST, "/authorizations", """
				{"userId":$user, "token":"abc"}
				""", 201);
		final JsonNode cred = performForData(HttpMethod.POST, "/credentials", """
				{"userId":$user, "username":"$user"}
				""", 201);
		performForData(HttpMethod.POST, "/chargers/settings", """
				{"chargePointId":$charger, "userId":$user, "sourceIdTemplate":"/a"}
				""", 200);
		performForData(HttpMethod.POST, "/connectors", """
				{"chargePointId":$charger, "evseId":0, "connectorId":1, "userId":$user, "info":{}}
				""", 200);
		final UUID sessionId = insertSession(chargePointId);
		final List<String> paths = List.of("/authorizations/" + auth.path("id"), "/chargers/$charger",
				"/chargers/$charger/settings", "/connectors/$charger/1",
				"/credentials/" + cred.path("id"), "/credentials?username=" + userId,
				"/sessions/" + sessionId);
		for ( String path : paths ) {
			performRequest(HttpMethod.GET, path, null).andExpect(status().isOk());
		}
		final List<String> resolvedPaths = paths.stream().map(this::resolve).toList();

		// WHEN
		userId = randomLong();
		setupTestUser(userId);

		// THEN
		for ( String path : resolvedPaths ) {
			// @formatter:off
			performRequest(HttpMethod.GET, path, null)
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.message", is("UNKNOWN_OBJECT")))
				;
			// @formatter:on
		}
	}

	@ParameterizedTest
	@ValueSource(strings = { "/authorizations/-1", "/chargers/-1", "/chargers/-1/settings",
			"/connectors/$charger/1", "/connectors/$charger/0/1", "/credentials/-1", "/settings" })
	public void delete_unknown(String path) throws Exception {
		// WHEN
		final ResultActions result = performRequest(HttpMethod.DELETE, path, null);
		final ResultActions tokenResult = performRequest(ocppToken(nodeId), HttpMethod.DELETE, path,
				null);

		// THEN
		// @formatter:off
		tokenResult
			.andExpect(status().isNotFound())
			.andExpect(content().json(result.andReturn().getResponse().getContentAsString()))
			;
		result
			.andExpect(status().isNotFound())
			.andExpect(jsonPath("$.code", is("DAO.00102")))
			;
		// @formatter:on
	}

	private static Stream<Arguments> invalidInputs() {
		// @formatter:off
		return Stream.of(
				arguments("/authorizations", "{}", List.of(
						"The authorization user ID is required.",
						"The authorization token is required.")),
				arguments("/authorizations", """
						{"userId":$user, "token":"%s", "parentId":"%1$s"}
						""".formatted(chars(21)), List.of(
						"The authorization token must be no more than 20 characters long.",
						"The authorization parent ID must be no more than 20 characters long.")),
				arguments("/authorizations", """
						{"userId":$user, "token":""}
						""", List.of(
						"The authorization token is required.")),
				arguments("/authorizations", """
						{"userId":$user, "token":" "}
						""", List.of(
						"The authorization token is required.")),
				arguments("/chargers", "{}", List.of(
						"The charger user ID is required.",
						"The charger node ID is required.",
						"The charger info ID is required.",
						"The charger info charge point vendor is required.",
						"The charger info charge point model is required.")),
				arguments("/chargers", """
						{"userId":$user, "nodeId":$node, "registrationStatus":null, "connectorCount":32768,
						"info":null}
						""", List.of(
						"The charger registration status is required.",
						"The charger connector count must be no more than 32,767.",
						"The charger info is required.")),
				arguments("/chargers", """
						{"userId":$user, "nodeId":$node, "info":{"id":"%s", "chargePointVendor":"%s",
						"chargePointModel":"%2$s", "chargePointSerialNumber":"%s", "chargeBoxSerialNumber":"%3$s",
						"firmwareVersion":"%s", "iccid":"%2$s", "imsi":"%2$s", "meterType":"%3$s",
						"meterSerialNumber":"%3$s"}}
						""".formatted(chars(49), chars(21), chars(26), chars(51)), List.of(
						"The charger info ID must be no more than 48 characters long.",
						"The charger info charge point vendor must be no more than 20 characters long.",
						"The charger info charge point model must be no more than 20 characters long.",
						"The charger info charge point serial number must be no more than 25 characters long.",
						"The charger info charge box serial number must be no more than 25 characters long.",
						"The charger info firmware version must be no more than 50 characters long.",
						"The charger info ICCID must be no more than 20 characters long.",
						"The charger info IMSI must be no more than 20 characters long.",
						"The charger info meter type must be no more than 25 characters long.",
						"The charger info meter serial number must be no more than 25 characters long.")),
				arguments("/chargers", """
						{"userId":$user, "nodeId":$node, "connectorCount":-1, "info":{"id":"",
						"chargePointVendor":"", "chargePointModel":""}}
						""", List.of(
						"The charger connector count must be at least 0.",
						"The charger info ID is required.")),
				arguments("/chargers/settings", "{}", List.of(
						"The settings charger ID is required.",
						"The settings user ID is required.",
						"The settings source ID template is required.")),
				arguments("/chargers/settings", """
						{"chargePointId":$charger, "userId":$user, "sourceIdTemplate":"%s"}
						""".formatted(chars(256)), List.of(
						"The settings source ID template must be no more than 255 characters long.")),
				arguments("/chargers/settings", """
						{"chargePointId":$charger, "userId":$user, "sourceIdTemplate":""}
						""", List.of(
						"The settings source ID template is required.")),
				arguments("/connectors", "{}", List.of(
						"The connector charger ID is required.",
						"The connector ID is required.",
						"The connector user ID is required.",
						"The connector info is required.")),
				arguments("/connectors", """
						{"chargePointId":$charger, "evseId":-1, "connectorId":-1, "userId":$user,
						"info":{"info":"%s", "vendorId":"%s", "vendorErrorCode":"%1$s"}}
						""".formatted(chars(51), chars(256)), List.of(
						"The connector EVSE ID must be at least 0.",
						"The connector ID must be at least 0.",
						"The connector info text must be no more than 50 characters long.",
						"The connector info vendor ID must be no more than 255 characters long.",
						"The connector info vendor error code must be no more than 50 characters long.")),
				arguments("/credentials", "{}", List.of(
						"The credentials user ID is required.",
						"The credentials username is required.")),
				arguments("/credentials", """
						{"userId":$user, "username":"%s", "password":"%s", "allowedChargePoints":["%s"]}
						""".formatted(chars(65), "p".repeat(73), chars(49)), List.of(
						"The credentials username must be no more than 64 characters long.",
						"The credentials password must be no more than 72 characters long.",
						"The credentials allowed charger identifiers must be no more than 48 characters long.")),
				arguments("/credentials", """
						{"userId":$user, "username":"", "password":"Secret.1"}
						""", List.of(
						"The credentials username is required.")),
				arguments("/settings", "{}", List.of(
						"The settings user ID is required.",
						"The settings source ID template is required.")),
				arguments("/settings", """
						{"userId":$user, "sourceIdTemplate":"%s"}
						""".formatted(chars(256)), List.of(
						"The settings source ID template must be no more than 255 characters long.")),
				arguments("/settings", """
						{"userId":$user, "sourceIdTemplate":""}
						""", List.of(
						"The settings source ID template is required.")),
				arguments("/sessions/end", null, List.of(
						"The session ID is required.",
						"The session end reason is required.")),
				arguments("/sessions/end?id=00000000-0000-4000-8000-000000000000&endReason=Local&endAuthId="
						+ chars(21), null, List.of(
						"The session end authorization ID must be no more than 20 characters long.")),
				arguments("/sessions/end?id=x&endReason=x", null, List.of(
						"The 'id' value is not valid.",
						"The 'endReason' value is not valid."))
				);
		// @formatter:on
	}

	@ParameterizedTest
	@MethodSource("invalidInputs")
	public void save_invalid(String path, @Nullable String json, List<String> messages)
			throws Exception {
		// WHEN
		final ResultActions result = performRequest(HttpMethod.POST, path, json);

		// THEN
		// @formatter:off
		result
			.andExpect(status().isUnprocessableContent())
			.andExpect(jsonPath("$.code", is("VAL.00004")))
			.andExpect(jsonPath("$.errors[*].message", containsInAnyOrder(messages.toArray())))
			.andExpect(content().string(not(containsString("pppp"))))
			;
		// @formatter:on
	}

	@ParameterizedTest
	@ValueSource(booleans = { true, false })
	public void endSession(boolean query) throws Exception {
		// GIVEN
		final UUID id = insertSession(chargePointId);
		final String params = "id=" + id + "&endReason=Remote&endAuthId=def";
		final MockHttpServletRequestBuilder req = request(HttpMethod.POST,
				URI.create(OCPP_PATH + "/sessions/end" + (query ? "?" + params : "")))
						.accept(MediaType.APPLICATION_JSON).with(csrf())
						.with(authentication(ocppUser()));
		if ( !query ) {
			req.contentType(MediaType.APPLICATION_FORM_URLENCODED).content(params);
		}

		// WHEN
		final ResultActions result = mvc.perform(req);

		// THEN
		// @formatter:off
		result
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data", is(true)))
			;
		thenObject(performForData(HttpMethod.GET, "/sessions/" + id, null, 200))
			.as("Session ended")
			.returns("Remote", from(n -> n.path("endReason").stringValue()))
			.returns("def", from(n -> n.path("endAuthId").stringValue()))
			.returns(true, from(n -> n.has("ended")))
			;
		// @formatter:on
	}

}
