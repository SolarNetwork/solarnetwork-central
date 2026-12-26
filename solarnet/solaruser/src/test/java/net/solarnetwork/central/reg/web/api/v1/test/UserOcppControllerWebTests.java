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
import static org.assertj.core.api.BDDAssertions.then;
import static org.assertj.core.api.BDDAssertions.tuple;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.userdetails.User;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import net.solarnetwork.central.ocpp.config.SolarNetOcppConfiguration;
import net.solarnetwork.central.reg.web.api.v1.UserOcppController;
import net.solarnetwork.central.security.AuthenticatedUser;
import net.solarnetwork.central.test.AbstractJUnit5CentralTransactionalTest;
import net.solarnetwork.codec.jackson.CborUtils;
import net.solarnetwork.codec.jackson.JsonUtils;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * Web API level integration tests for the {@link UserOcppController} class.
 *
 * @author matt
 * @version 1.0
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles(SolarNetOcppConfiguration.OCPP_V16)
public class UserOcppControllerWebTests extends AbstractJUnit5CentralTransactionalTest {

	private static final String CHARGERS_PATH = "/api/v1/sec/user/ocpp/chargers";

	@Autowired
	private MockMvc mvc;

	private Long userId;
	private Long chargePointId;

	@BeforeEach
	public void setup() {
		userId = randomLong();
		setupTestUser(userId);
		final Long nodeId = randomLong();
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
				VALUES (?, ?, 0, 1, 'Heartbeat', 'abc', CURRENT_TIMESTAMP)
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
			.extracting(n -> n.path("chargePointId").longValue(), n -> n.path("action").stringValue())
			.containsExactly(tuple(chargePointId, "Heartbeat"))
			;
		// @formatter:on
	}

}
