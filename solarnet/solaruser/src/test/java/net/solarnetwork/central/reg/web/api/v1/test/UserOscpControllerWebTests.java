/* ==================================================================
 * UserOscpControllerWebTests.java - 1/01/2027 11:00:00 am
 *
 * Copyright 2027 SolarNetwork.net Dev Team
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

import static net.solarnetwork.central.reg.config.WebSecurityConfig.OSCP_AUTHORITY;
import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static org.assertj.core.api.BDDAssertions.then;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.startsWith;
import static org.junit.jupiter.params.provider.Arguments.arguments;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import java.net.URI;
import java.util.List;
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
import net.solarnetwork.central.oscp.config.SolarNetOscpConfiguration;
import net.solarnetwork.central.reg.web.api.v1.UserOscpController;
import net.solarnetwork.central.security.AuthenticatedUser;
import net.solarnetwork.central.test.AbstractJUnit5CentralTransactionalTest;
import net.solarnetwork.codec.jackson.JsonUtils;
import tools.jackson.databind.JsonNode;

/**
 * Web API level integration tests for the {@link UserOscpController} class.
 *
 * @author matt
 * @version 1.0
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles(SolarNetOscpConfiguration.OSCP_V20)
public class UserOscpControllerWebTests extends AbstractJUnit5CentralTransactionalTest {

	private static final String OSCP_PATH = "/api/v1/sec/user/oscp";

	/** The JSON of a system on the wiki, without a registration status. */
	private static final String SYSTEM_JSON = """
			{"name":"Lines Co.", "baseUrl":"https://oscp.example.com/oscp/2.0", "oscpVersion":"2.0",
			"enabled":true, "serviceProps":{"oauth-token-url":"https://auth.example.com/oauth2/token",
			"oauth-client-id":"client-123"}}
			""";

	private static final String GROUP_JSON = """
			{"name":"My Group", "identifier":"my-group", "capacityProviderId":$cp,
			"capacityProviderMeasurementPeriod":"FifteenMinute", "capacityOptimizerId":$co,
			"capacityOptimizerMeasurementPeriod":"FiveMinute", "enabled":true}
			""";

	private static final String SETTINGS_JSON = """
			{"nodeId":$node, "publishToSolarIn":false, "publishToSolarFlux":false,
			"sourceIdTemplate":"/oscp/{role}/{action}"}
			""";

	private static final String ASSET_JSON = """
			{"name":"Charger 1", "capacityGroupId":$group, "identifier":"XYZ", "audience":"CapacityProvider",
			"enabled":true, "nodeId":$node, "sourceId":"charger/1", "category":"Charging", "phase":"All",
			"instantaneous":{"propertyNames":["watts"], "unit":"kW", "multiplier":0.001,
			"statisticType":"Maximum"}, "energy":{"propertyNames":["wattHours"], "unit":"Wh",
			"statisticType":"Difference", "type":"Total", "direction":"Import"}}
			""";

	@Autowired
	private MockMvc mvc;

	private Long userId;
	private Long nodeId;
	private Long providerId;
	private Long optimizerId;
	private Long groupId;

	@BeforeEach
	public void setup() {
		setupTestLocation();
		userId = randomLong();
		setupTestUser(userId);
		nodeId = randomLong();
		setupTestNode(nodeId);
		setupTestUserNode(userId, nodeId);
		providerId = insertSystem("cp");
		optimizerId = insertSystem("co");
		groupId = insertedId("""
				INSERT INTO solaroscp.oscp_cg_conf (user_id, enabled, cname, ident, cp_id, co_id,
					cp_meas_secs, co_meas_secs)
				VALUES (?, TRUE, 'Group', 'group', ?, ?, 300, 300) RETURNING id
				""", userId, providerId, optimizerId);
	}

	private Long insertedId(String sql, Object... params) {
		return jdbcTemplate.queryForObject(sql, Long.class, params);
	}

	private Long insertSystem(String type) {
		final Long tokenId = insertedId("""
				INSERT INTO solaroscp.oscp_fp_token (user_id, token) VALUES (?, gen_random_uuid()::text)
				RETURNING id
				""", userId);
		return insertedId("""
				INSERT INTO solaroscp.oscp_%s_conf (user_id, enabled, fp_id, reg_status, cname, url)
				VALUES (?, TRUE, ?, ascii('r'), 'System', 'https://system.example.com') RETURNING id
				""".formatted(type), userId, tokenId);
	}

	private Authentication oscpUser(Long userId) {
		var user = new User("test" + userId + "@localhost", "password",
				AuthorityUtils.createAuthorityList("ROLE_USER", OSCP_AUTHORITY));
		var principal = new AuthenticatedUser(user, userId, "Test", false);
		return new UsernamePasswordAuthenticationToken(principal, "password",
				principal.getAuthorities());
	}

	/** Replace the variables of paths and JSON with the IDs of this test. */
	private String resolve(String text) {
		return text.replace("$node", nodeId.toString()).replace("$cp", providerId.toString())
				.replace("$co", optimizerId.toString()).replace("$group", groupId.toString());
	}

	private ResultActions performRequest(Long actorId, HttpMethod method, String path,
			@Nullable String json) throws Exception {
		final MockHttpServletRequestBuilder req = request(method, URI.create(OSCP_PATH + resolve(path)))
				.accept(MediaType.APPLICATION_JSON).with(csrf()).with(authentication(oscpUser(actorId)));
		if ( json != null ) {
			req.contentType(MediaType.APPLICATION_JSON).content(resolve(json));
		}
		return mvc.perform(req);
	}

	private JsonNode performForData(HttpMethod method, String path, @Nullable String json, int status)
			throws Exception {
		final String result = performRequest(userId, method, path, json).andExpect(status().is(status))
				.andReturn().getResponse().getContentAsString();
		return JsonUtils.JSON_OBJECT_MAPPER.readTree(result).path("data");
	}

	/** The example of the wiki, which has no registration status, works. */
	@ParameterizedTest
	@ValueSource(strings = { "/capacity-providers", "/capacity-optimizers" })
	public void createSystem_withoutRegistrationStatus(String path) throws Exception {
		// WHEN
		final ResultActions result = performRequest(userId, HttpMethod.POST, path, SYSTEM_JSON);

		// THEN
		// @formatter:off
		result
			.andExpect(status().isCreated())
			.andExpect(header().string(HttpHeaders.LOCATION, startsWith(OSCP_PATH + path + "/")))
			.andExpect(jsonPath("$.data.registrationStatus", is("Pending")))
			.andExpect(jsonPath("$.data.token").isNotEmpty())
			;
		// @formatter:on
	}

	@ParameterizedTest
	@ValueSource(strings = { "/capacity-providers/$cp", "/capacity-optimizers/$co" })
	public void updateSystem_withoutRegistrationStatus(String path) throws Exception {
		// WHEN
		final JsonNode saved = performForData(HttpMethod.PUT, path, SYSTEM_JSON, 200);
		final JsonNode viewed = performForData(HttpMethod.GET, path, null, 200);

		// THEN
		// @formatter:off
		then(saved)
			.as("Saved system returned as it is viewed later")
			.isNotEmpty()
			.isEqualTo(viewed)
			;
		then(saved.path("registrationStatus").stringValue())
			.as("Status kept")
			.isEqualTo("Registered")
			;
		then(saved.path("name").stringValue())
			.as("Name saved")
			.isEqualTo("Lines Co.")
			;
		// @formatter:on
	}

	/** Each saved object is the same as the one that is viewed later. */
	@ParameterizedTest
	@CsvSource(delimiter = '|', textBlock = """
			POST | /capacity-groups                 | GROUP    | 201 | /capacity-groups/%s
			PUT  | /capacity-groups/$group          | GROUP    | 200 | /capacity-groups/$group
			PUT  | /capacity-groups/$group/settings | SETTINGS | 200 | /capacity-groups/$group/settings
			PUT  | /settings                        | SETTINGS | 200 | /settings
			POST | /assets                          | ASSET    | 201 | /assets/%s
			""")
	public void save(String method, String path, String type, int status, String viewPath)
			throws Exception {
		// GIVEN
		final String json = switch (type) {
			case "GROUP" -> GROUP_JSON;
			case "SETTINGS" -> SETTINGS_JSON;
			default -> ASSET_JSON;
		};

		// WHEN
		final JsonNode saved = performForData(HttpMethod.valueOf(method), path, json, status);
		final JsonNode viewed = performForData(HttpMethod.GET,
				viewPath.formatted(saved.path("configId").asString("")), null, 200);

		// THEN
		// @formatter:off
		then(saved)
			.as("Saved object returned as it is viewed later")
			.isNotEmpty()
			.isEqualTo(viewed)
			;
		JsonUtils.JSON_OBJECT_MAPPER.readTree(resolve(json)).forEachEntry((name, value) ->
			then(saved.path(name))
				.as("Property %s saved", name)
				.isEqualTo(value)
				);
		// @formatter:on
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', quoteCharacter = '`', nullValues = "-",
			textBlock = """
					GET | /capacity-providers/-1             | -
					GET | /capacity-optimizers/-1            | -
					GET | /capacity-groups/-1                | -
					GET | /capacity-groups/-1/settings       | -
					GET | /capacity-groups/$group/settings   | -
					GET | /assets/-1                         | -
					PUT | /capacity-providers/-1             | {"name":"a"}
					PUT | /capacity-optimizers/-1            | {"name":"a"}
					PUT | /capacity-groups/-1                | {"name":"a", "identifier":"a", "capacityProviderId":$cp, "capacityProviderMeasurementPeriod":"Hour", "capacityOptimizerId":$co, "capacityOptimizerMeasurementPeriod":"Hour"}
					PUT | /capacity-groups/-1/settings       | {"nodeId":$node}
					PUT | /assets/-1                         | {"name":"a", "capacityGroupId":$group, "identifier":"a", "audience":"CapacityProvider", "nodeId":$node, "sourceId":"a", "category":"Charging", "phase":"All"}
					""")
	public void unknown(String method, String path, @Nullable String json) throws Exception {
		// WHEN
		final ResultActions result = performRequest(userId, HttpMethod.valueOf(method), path, json);

		// THEN
		// @formatter:off
		result
			.andExpect(status().isForbidden())
			.andExpect(jsonPath("$.message", is("UNKNOWN_OBJECT")))
			;
		// @formatter:on
	}

	@ParameterizedTest
	@ValueSource(strings = { "/capacity-providers/-1", "/capacity-optimizers/-1", "/capacity-groups/-1",
			"/capacity-groups/-1/settings", "/assets/-1", "/settings" })
	public void delete_unknown(String path) throws Exception {
		performRequest(userId, HttpMethod.DELETE, path, null).andExpect(status().isOk());
	}

	/** One account can not see, change or delete what another one has. */
	@ParameterizedTest
	@CsvSource(delimiter = '|', textBlock = """
			/capacity-providers/$cp  | oscp_cp_conf
			/capacity-optimizers/$co | oscp_co_conf
			/capacity-groups/$group  | oscp_cg_conf
			""")
	public void otherAccount(String path, String table) throws Exception {
		// GIVEN
		final Long otherUserId = randomLong();
		setupTestUser(otherUserId);
		final String json = (path.startsWith("/capacity-groups") ? GROUP_JSON : SYSTEM_JSON);

		// WHEN
		performRequest(otherUserId, HttpMethod.GET, path, null).andExpect(status().isForbidden());
		performRequest(otherUserId, HttpMethod.PUT, path, json).andExpect(status().isForbidden());
		performRequest(otherUserId, HttpMethod.DELETE, path, null).andExpect(status().isOk());

		// THEN
		// @formatter:off
		then(jdbcTemplate.queryForList("SELECT cname FROM solaroscp." + table + " WHERE user_id = ?",
				String.class, userId))
			.as("Object not changed or deleted")
			.hasSize(1)
			.doesNotContain("Lines Co.", "My Group")
			;
		// @formatter:on
	}

	@Test
	public void viewSettings_none() throws Exception {
		performRequest(userId, HttpMethod.GET, "/settings", null).andExpect(status().isOk())
				.andExpect(jsonPath("$.success", is(true))).andExpect(jsonPath("$.data").doesNotExist());
	}

	private static String chars(int count) {
		return "x".repeat(count);
	}

	private static Stream<Arguments> invalidInputs() {
		final String longSystem = """
				{"name":"%s", "baseUrl":"https://example.com/%s", "oscpVersion":"%s"}
				""".formatted(chars(65), chars(237), chars(9));
		// @formatter:off
		return Stream.of(
				arguments(HttpMethod.POST, "/capacity-providers", longSystem, List.of(
						"The Capacity Provider name must be no more than 64 characters long.",
						"The Capacity Provider base URL must be no more than 256 characters long.",
						"The Capacity Provider OSCP version must be no more than 8 characters long.")),
				arguments(HttpMethod.PUT, "/capacity-optimizers/$co", longSystem, List.of(
						"The Capacity Optimizer name must be no more than 64 characters long.",
						"The Capacity Optimizer base URL must be no more than 256 characters long.",
						"The Capacity Optimizer OSCP version must be no more than 8 characters long.")),
				arguments(HttpMethod.PUT, "/settings", """
						{"sourceIdTemplate":"%s"}
						""".formatted(chars(256)), List.of(
						"The Default Settings node ID is required.",
						"The Default Settings source ID template must be no more than 255 characters long.")),
				arguments(HttpMethod.PUT, "/capacity-groups/$group/settings", """
						{"sourceIdTemplate":"%s"}
						""".formatted(chars(256)), List.of(
						"The Capacity Group Settings node ID is required.",
						"The Capacity Group Settings source ID template must be no more than 255 characters long.")),
				arguments(HttpMethod.POST, "/assets", ASSET_JSON.replace("XYZ", chars(65)), List.of(
						"The Asset identifier must be no more than 64 characters long."))
				);
		// @formatter:on
	}

	@ParameterizedTest
	@MethodSource("invalidInputs")
	public void save_invalid(HttpMethod method, String path, String json, List<String> messages)
			throws Exception {
		// WHEN
		final ResultActions result = performRequest(userId, method, path, json);

		// THEN
		// @formatter:off
		result
			.andExpect(status().isUnprocessableContent())
			.andExpect(jsonPath("$.code", is("VAL.00004")))
			.andExpect(jsonPath("$.errors[*].message", containsInAnyOrder(messages.toArray())))
			;
		// @formatter:on
	}

	@ParameterizedTest
	@ValueSource(strings = { "a b", "http://[" })
	public void saveSystem_invalidUrl(String url) throws Exception {
		// @formatter:off
		performRequest(userId, HttpMethod.POST, "/capacity-providers", """
				{"name":"a", "baseUrl":"%s"}
				""".formatted(url))
			.andExpect(status().isUnprocessableContent())
			.andExpect(jsonPath("$.message", is("The 'baseUrl' value is not valid.")))
			;
		// @formatter:on
	}

}
