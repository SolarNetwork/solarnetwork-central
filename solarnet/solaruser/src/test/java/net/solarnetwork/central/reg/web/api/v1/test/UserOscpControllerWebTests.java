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
import static net.solarnetwork.central.test.CommonTestUtils.randomString;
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
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Set;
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
import net.solarnetwork.central.security.AuthenticatedToken;
import net.solarnetwork.central.security.AuthenticatedUser;
import net.solarnetwork.central.security.SecurityTokenType;
import net.solarnetwork.central.test.AbstractJUnit5CentralTransactionalTest;
import net.solarnetwork.codec.jackson.JsonUtils;
import net.solarnetwork.domain.BasicSecurityPolicy;
import net.solarnetwork.domain.SecurityPolicy;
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

	/** Get an authentication for a token of the test user. */
	private Authentication oscpToken(SecurityPolicy policy) {
		final var authorities = AuthorityUtils.createAuthorityList("ROLE_USER", OSCP_AUTHORITY);
		final var principal = new AuthenticatedToken(new User(randomString(20), "", authorities),
				SecurityTokenType.User, userId, policy);
		return new UsernamePasswordAuthenticationToken(principal, "", authorities);
	}

	/** Replace the variables of paths and JSON with the IDs of this test. */
	private String resolve(String text) {
		return text.replace("$node", nodeId.toString()).replace("$cp", providerId.toString())
				.replace("$co", optimizerId.toString()).replace("$group", groupId.toString());
	}

	private ResultActions performRequest(Long actorId, HttpMethod method, String path,
			@Nullable String json) throws Exception {
		return performRequest(oscpUser(actorId), method, path, json);
	}

	private ResultActions performRequest(Authentication actor, HttpMethod method, String path,
			@Nullable String json) throws Exception {
		final MockHttpServletRequestBuilder req = request(method, URI.create(OSCP_PATH + resolve(path)))
				.accept(MediaType.APPLICATION_JSON).with(csrf()).with(authentication(actor));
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

	/** A token whose policy allows the node and source is denied, too. */
	@ParameterizedTest
	@CsvSource(delimiter = '|', textBlock = """
			GET    | /capacity-providers            |
			GET    | /capacity-providers/$cp        |
			GET    | /capacity-groups/$group/assets |
			POST   | /assets                        | ASSET
			PUT    | /settings                      | SETTINGS
			DELETE | /capacity-groups/$group        |
			""")
	public void limitedToken_denied(String method, String path, @Nullable String body) throws Exception {
		// GIVEN
		final Authentication token = oscpToken(BasicSecurityPolicy.builder().withNodeIds(Set.of(nodeId))
				.withSourceIds(Set.of("charger/**")).build());
		final String json = (body == null ? null : "ASSET".equals(body) ? ASSET_JSON : SETTINGS_JSON);

		// WHEN
		final ResultActions result = performRequest(token, HttpMethod.valueOf(method), path, json);

		// THEN
		result.andExpect(status().isForbidden());
	}

	/** An expiry date is not a limit to what a token can access. */
	@Test
	public void expiringToken_allowed() throws Exception {
		// GIVEN
		final Authentication token = oscpToken(BasicSecurityPolicy.builder()
				.withNotAfter(Instant.now().plus(1, ChronoUnit.DAYS)).withRefreshAllowed(true).build());

		// WHEN
		final ResultActions viewed = performRequest(token, HttpMethod.GET, "/capacity-providers/$cp",
				null);
		final ResultActions saved = performRequest(token, HttpMethod.POST, "/assets", ASSET_JSON);

		// THEN
		viewed.andExpect(status().isOk());
		saved.andExpect(status().isCreated());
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
			.andExpect(jsonPath("$.data.oscpVersion", is("2.0")))
			.andExpect(jsonPath("$.data.modified").isNotEmpty())
			;
		// @formatter:on
	}

	@ParameterizedTest
	@ValueSource(strings = { "/capacity-providers/$cp", "/capacity-optimizers/$co" })
	public void updateSystem_withoutRegistrationStatus(String path) throws Exception {
		// WHEN
		final JsonNode saved = performForData(HttpMethod.PUT, path, """
				{"name":"Lines Co.", "baseUrl":"https://oscp.example.com/oscp/2.0", "enabled":true}
				""", 200);
		final JsonNode viewed = performForData(HttpMethod.GET, path, null, 200);

		// THEN
		// @formatter:off
		then(saved)
			.as("Saved system returned as it is viewed later")
			.isNotEmpty()
			.isEqualTo(viewed)
			;
		then(saved.path("modified").asString(""))
			.as("Modification date is after the creation date")
			.isGreaterThan(saved.path("created").stringValue())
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

	@ParameterizedTest
	@CsvSource({ "/capacity-providers/$cp,cp", "/capacity-optimizers/$co,co" })
	public void deleteSystem(String path, String type) throws Exception {
		// GIVEN
		final Long tokenId = insertedId(
				"SELECT fp_id FROM solaroscp.oscp_%s_conf WHERE user_id = ?".formatted(type), userId);

		// WHEN
		performRequest(userId, HttpMethod.DELETE, path, null).andExpect(status().isOk());

		// THEN
		// @formatter:off
		then(insertedId("SELECT count(*) FROM solaroscp.oscp_%s_conf WHERE user_id = ?".formatted(type), userId))
			.as("System deleted")
			.isZero()
			;
		then(jdbcTemplate.queryForList("SELECT id FROM solaroscp.oscp_fp_token WHERE user_id = ?",
				Long.class, userId))
			.as("Token of the system deleted, and that of the other system kept")
			.hasSize(1)
			.doesNotContain(tokenId)
			;
		// @formatter:on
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

	private static String urlJson(String baseUrl) {
		return "{\"name\":\"a\", \"baseUrl\":\"" + baseUrl + "\"}";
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
						"The Asset identifier must be no more than 64 characters long.")),
				arguments(HttpMethod.POST, "/assets",
						ASSET_JSON.replace("\"watts\"", "\"watts\", \"\"").replace("\"wattHours\"", "null"),
						List.of("The Asset instantaneous property names must not have an empty name.",
								"The Asset energy property names must not have an empty name.")),
				arguments(HttpMethod.POST, "/capacity-providers", urlJson("foo"), List.of(
						"The Capacity Provider base URL must be an http or https URL.")),
				arguments(HttpMethod.POST, "/capacity-providers", urlJson(""), List.of(
						"The Capacity Provider base URL must be an http or https URL.")),
				arguments(HttpMethod.PUT, "/capacity-providers/$cp", urlJson("http:///oscp"), List.of(
						"The Capacity Provider base URL must be an http or https URL.")),
				arguments(HttpMethod.PUT, "/capacity-optimizers/$co", urlJson("ftp://example.com"), List.of(
						"The Capacity Optimizer base URL must be an http or https URL."))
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

	/** An update keeps the values that a system sets when it registers. */
	@ParameterizedTest
	@CsvSource({ "/capacity-providers/$cp,cp", "/capacity-optimizers/$co,co" })
	public void updateSystem_registeredValuesKept(String path, String type) throws Exception {
		// GIVEN
		final Long id = ("cp".equals(type) ? providerId : optimizerId);
		jdbcTemplate.update(
				"UPDATE solaroscp.oscp_%s_conf SET oscp_ver = '2.0' WHERE id = ?".formatted(type), id);
		jdbcTemplate.update("INSERT INTO solaroscp.oscp_%s_token (user_id, id, token) VALUES (?, ?, 't')"
				.formatted(type), userId, id);

		// WHEN
		final JsonNode saved = performForData(HttpMethod.PUT, path, """
				{"name":"New name", "enabled":true}
				""", 200);

		// THEN
		// @formatter:off
		then(List.of(saved.path("name").asString(""), saved.path("baseUrl").asString(""),
				saved.path("oscpVersion").asString(""), saved.path("registrationStatus").asString("")))
			.as("Name saved, and the other values kept")
			.containsExactly("New name", "https://system.example.com", "2.0", "Registered")
			;
		then(insertedId("SELECT count(*) FROM solaroscp.oscp_%s_token WHERE id = ?".formatted(type), id))
			.as("Token kept")
			.isEqualTo(1L)
			;
		// @formatter:on
	}

	/**
	 * The token that a system gave when it registered is only for the server of
	 * its base URL.
	 */
	@ParameterizedTest
	@CsvSource(textBlock = """
			/capacity-providers/$cp,  cp, https://system.example.com, 1
			/capacity-providers/$cp,  cp, https://other.example.com,  0
			/capacity-optimizers/$co, co, https://system.example.com, 1
			/capacity-optimizers/$co, co, https://other.example.com,  0
			""")
	public void updateSystem_registrationToken(String path, String type, String baseUrl,
			int expectedCount) throws Exception {
		// GIVEN
		final Long otherProviderId = insertedId("""
				INSERT INTO solaroscp.oscp_cp_conf (user_id, enabled, fp_id, reg_status, cname, url)
				SELECT user_id, TRUE, fp_id, ascii('r'), 'Other', 'https://x.example.com'
				FROM solaroscp.oscp_cp_conf WHERE id = ? RETURNING id
				""", providerId);
		final String insertToken = "INSERT INTO solaroscp.oscp_%s_token (user_id, id, token) VALUES (?, ?, 't')";
		jdbcTemplate.update(insertToken.formatted("cp"), userId, providerId);
		jdbcTemplate.update(insertToken.formatted("co"), userId, optimizerId);
		jdbcTemplate.update(insertToken.formatted("cp"), userId, otherProviderId);

		// WHEN
		performForData(HttpMethod.PUT, path, """
				{"name":"New name", "baseUrl":"%s", "enabled":true}
				""".formatted(baseUrl), 200);

		// THEN
		final Long id = ("cp".equals(type) ? providerId : optimizerId);
		// @formatter:off
		then(insertedId("SELECT count(*) FROM solaroscp.oscp_%s_token WHERE id = ?".formatted(type), id))
			.as("Token removed only if the base URL is changed")
			.isEqualTo(expectedCount)
			;
		then(insertedId("""
				SELECT (SELECT count(*) FROM solaroscp.oscp_cp_token WHERE user_id = ?)
					+ (SELECT count(*) FROM solaroscp.oscp_co_token WHERE user_id = ?)
				""", userId, userId))
			.as("Tokens of other systems kept")
			.isEqualTo(2 + expectedCount)
			;
		// @formatter:on
	}

	/** Datum can not be aggregated into these periods. */
	@ParameterizedTest
	@ValueSource(strings = { "Minute", "TwentyMinute" })
	public void saveGroup_unsupportedPeriod(String period) throws Exception {
		// @formatter:off
		performRequest(userId, HttpMethod.POST, "/capacity-groups",
					GROUP_JSON.replace("FifteenMinute", period))
			.andExpect(status().isUnprocessableContent())
			.andExpect(jsonPath("$.message",
					is("The 'capacityProviderMeasurementPeriod' value is not valid.")))
			;
		// @formatter:on
	}

	/** OSCP does not support other units for energy. */
	@ParameterizedTest
	@ValueSource(strings = { "A", "W", "kW" })
	public void saveAsset_energyUnit(String unit) throws Exception {
		// @formatter:off
		performRequest(userId, HttpMethod.POST, "/assets",
					ASSET_JSON.replace("\"Wh\"", "\"" + unit + "\""))
			.andExpect(status().isUnprocessableContent())
			.andExpect(jsonPath("$.message", is("The Asset energy unit must be Wh or kWh.")))
			;
		// @formatter:on
	}

	/** Datum can only be saved for a node of the account. */
	@ParameterizedTest
	@ValueSource(strings = { "/settings", "/capacity-groups/$group/settings" })
	public void saveSettings_otherNode(String path) throws Exception {
		// GIVEN
		final Long otherUserId = randomLong();
		setupTestUser(otherUserId);
		final Long otherNodeId = randomLong();
		setupTestNode(otherNodeId);
		setupTestUserNode(otherUserId, otherNodeId);

		// WHEN, THEN
		for ( Long id : List.of(otherNodeId, randomLong()) ) {
			performRequest(userId, HttpMethod.PUT, path, "{\"nodeId\":" + id + "}")
					.andExpect(status().isForbidden());
		}
		then(insertedId("""
				SELECT (SELECT count(*) FROM solaroscp.oscp_user_settings WHERE user_id = ?)
					+ (SELECT count(*) FROM solaroscp.oscp_cg_settings WHERE user_id = ?)
				""", userId, userId)).as("Nothing saved").isZero();
	}

	/** An empty template is the same as none. */
	@ParameterizedTest
	@CsvSource({ "/settings,''", "/settings,' '", "/capacity-groups/$group/settings,''" })
	public void saveSettings_emptyTemplate(String path, String template) throws Exception {
		// WHEN
		final JsonNode saved = performForData(HttpMethod.PUT, path,
				"{\"nodeId\":$node, \"sourceIdTemplate\":\"" + template + "\"}", 200);

		// THEN
		then(saved.has("sourceIdTemplate")).as("No template saved, so the default is used").isFalse();
	}

	private static Stream<Arguments> refusedOauthSettings() {
		final String otherUrl = SYSTEM_JSON.replace("https://auth.", "https://other.");
		final String secretAlone = """
				{"name":"Lines Co.", "baseUrl":"https://system.example.com",
				"serviceProps":{"oauth-client-secret":"secret"}}
				""";
		final String required = "The oauth-client-secret setting must be given, because the server it is sent to is changed.";
		final String incomplete = "The oauth-client-secret setting needs the oauth-token-url and oauth-client-id settings.";
		final String invalidUrl = SYSTEM_JSON.replace("https://auth.example.com/", "foo/");
		final String notUrl = "The oauth-token-url setting must be an http or https URL.";
		return Stream.of(arguments(HttpMethod.POST, "/capacity-providers", invalidUrl, notUrl),
				arguments(HttpMethod.PUT, "/capacity-optimizers/$co", invalidUrl, notUrl),
				arguments(HttpMethod.PUT, "/capacity-providers/$cp", otherUrl, required),
				arguments(HttpMethod.PUT, "/capacity-optimizers/$co", otherUrl, required),
				arguments(HttpMethod.POST, "/capacity-providers", secretAlone, incomplete),
				arguments(HttpMethod.PUT, "/capacity-providers/$cp", secretAlone, incomplete),
				arguments(HttpMethod.POST, "/capacity-optimizers", secretAlone, incomplete),
				arguments(HttpMethod.PUT, "/capacity-optimizers/$co", secretAlone, incomplete));
	}

	@ParameterizedTest
	@MethodSource("refusedOauthSettings")
	public void saveSystem_refusedOauthSettings(HttpMethod method, String path, String json,
			String message) throws Exception {
		// GIVEN
		for ( String type : List.of("cp", "co") ) {
			jdbcTemplate.update("""
					UPDATE solaroscp.oscp_%s_conf SET sprops = '{"oauth-client-id":"client-123",
						"oauth-token-url":"https://auth.example.com/oauth2/token"}'::jsonb
					WHERE user_id = ?
					""".formatted(type), userId);
		}
		final String listPath = path.replaceAll("/\\$.*", "");
		final JsonNode before = performForData(HttpMethod.GET, listPath, null, 200);

		// WHEN
		final ResultActions result = performRequest(userId, method, path, json);

		// THEN
		// @formatter:off
		result
			.andExpect(status().isUnprocessableContent())
			.andExpect(jsonPath("$.message", is(message)))
			;
		then(performForData(HttpMethod.GET, listPath, null, 200))
			.as("Nothing is changed")
			.isNotEmpty()
			.isEqualTo(before)
			;
		// @formatter:on
	}

}
