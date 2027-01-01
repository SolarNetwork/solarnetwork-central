/* ==================================================================
 * UserCloudIntegrationsControllerApiWebTests.java - 31/12/2026 7:30:00 am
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

import static net.solarnetwork.central.reg.config.WebSecurityConfig.CLOUD_INTEGRATIONS_AUTHORITY;
import static net.solarnetwork.central.test.CommonDbTestUtils.insertUserNode;
import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static net.solarnetwork.central.test.CommonTestUtils.randomString;
import static net.solarnetwork.codec.jackson.JsonUtils.getJSONString;
import static org.apache.commons.codec.digest.DigestUtils.sha256Hex;
import static org.assertj.core.api.BDDAssertions.entry;
import static org.assertj.core.api.BDDAssertions.then;
import static org.hamcrest.Matchers.aMapWithSize;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.hasEntry;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.startsWith;
import static org.junit.jupiter.params.provider.Arguments.arguments;
import static org.springframework.http.HttpMethod.DELETE;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.PATCH;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.http.HttpMethod.PUT;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.hamcrest.Matcher;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.crypto.encrypt.TextEncryptor;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import com.jayway.jsonpath.JsonPath;
import net.solarnetwork.central.c2c.biz.impl.EgaugeCloudDatumStreamService;
import net.solarnetwork.central.c2c.biz.impl.EgaugeCloudIntegrationService;
import net.solarnetwork.central.c2c.config.SolarNetCloudIntegrationsConfiguration;
import net.solarnetwork.central.c2c.dao.CloudDatumStreamConfigurationDao;
import net.solarnetwork.central.c2c.dao.CloudIntegrationConfigurationDao;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamConfiguration;
import net.solarnetwork.central.c2c.domain.CloudIntegrationConfiguration;
import net.solarnetwork.central.common.config.SolarNetCommonConfiguration;
import net.solarnetwork.central.domain.UserLongCompositePK;
import net.solarnetwork.central.reg.web.api.v1.UserCloudIntegrationsController;
import net.solarnetwork.central.reg.web.api.v1.UserCloudIntegrationsControlsController;
import net.solarnetwork.central.security.AuthenticatedUser;
import net.solarnetwork.central.test.AbstractJUnit5CentralTransactionalTest;
import tools.jackson.databind.json.JsonMapper;

/**
 * Web API level tests for the {@link UserCloudIntegrationsController} and
 * {@link UserCloudIntegrationsControlsController} classes, for what applies to
 * all types of cloud integration configurations.
 *
 * @author matt
 * @version 1.0
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles({ SolarNetCloudIntegrationsConfiguration.CLOUD_INTEGRATIONS,
		SolarNetCommonConfiguration.DEVMODE })
public class UserCloudIntegrationsControllerApiWebTests extends AbstractJUnit5CentralTransactionalTest {

	private static final String BASE_PATH = "/api/v1/sec/user/c2c";
	private static final String INTEGRATIONS_PATH = BASE_PATH + "/integrations";
	private static final String MAPPINGS_PATH = BASE_PATH + "/datum-stream-mappings";
	private static final String DATUM_STREAMS_PATH = BASE_PATH + "/datum-streams";
	private static final String POLL_TASKS_PATH = BASE_PATH + "/datum-stream-poll-tasks";
	private static final String RAKE_TASKS_PATH = BASE_PATH + "/datum-stream-rake-tasks";
	private static final String CONTROLS_PATH = BASE_PATH + "/controls";

	private static final String INTEGRATION_SERVICE = "s10k.c2c.i9n.fixed";
	private static final String DATUM_STREAM_SERVICE = "s10k.c2c.ds.fixed.interval";

	/** A service with secret settings. */
	private static final String SECRETS_INTEGRATION_SERVICE = "s10k.c2c.i9n.locus";

	@Autowired
	private MockMvc mvc;

	@Autowired
	private CloudIntegrationConfigurationDao integrationDao;

	@Autowired
	private CloudDatumStreamConfigurationDao datumStreamDao;

	@Autowired
	@Qualifier(SolarNetCloudIntegrationsConfiguration.CLOUD_INTEGRATIONS)
	private TextEncryptor encryptor;

	private Long userId;
	private Long nodeId;
	private Authentication user;

	@BeforeEach
	public void setup() {
		setupTestLocation();
		useNewAccount();
	}

	private void useNewAccount() {
		userId = randomLong();
		nodeId = randomLong();
		final String email = randomString() + "@localhost";
		setupTestUser(userId, email);
		setupTestNode(nodeId);
		insertUserNode(jdbcTemplate, userId, nodeId, true);
		var principal = new AuthenticatedUser(
				new User(email, "password",
						AuthorityUtils.createAuthorityList("ROLE_USER", CLOUD_INTEGRATIONS_AUTHORITY)),
				userId, "Tester", false);
		user = new UsernamePasswordAuthenticationToken(principal, "password",
				principal.getAuthorities());
	}

	private ResultActions perform(HttpMethod method, String path, @Nullable Object body)
			throws Exception {
		// @formatter:off
		final MockHttpServletRequestBuilder req = request(method, path)
				.accept(MediaType.APPLICATION_JSON)
				.with(authentication(user))
				.with(csrf())
				;
		// @formatter:on
		if ( body != null ) {
			req.contentType(MediaType.APPLICATION_JSON)
					.content(body instanceof String s ? s : getJSONString(body, null));
		}
		return mvc.perform(req);
	}

	/**
	 * Get JSON with {@code null} values, which
	 * {@code JsonUtils.getJSONString()} leaves out.
	 */
	private static String jsonWithNulls(Object body) {
		return JsonMapper.builder().build().writeValueAsString(body);
	}

	private String create(String path, Map<String, ?> body) throws Exception {
		final Number id = JsonPath.read(perform(POST, path, body).andExpect(status().isCreated())
				.andReturn().getResponse().getContentAsString(), "$.data.configId");
		return id.toString();
	}

	private String createIntegration() throws Exception {
		return create(INTEGRATIONS_PATH,
				Map.of("name", "Test", "serviceIdentifier", INTEGRATION_SERVICE, "enabled", true));
	}

	private String createMapping() throws Exception {
		return create(MAPPINGS_PATH, Map.of("name", "Test", "integrationId", createIntegration()));
	}

	private Map<String, Object> datumStreamInput() throws Exception {
		return new HashMap<>(Map.of("name", "Test", "serviceIdentifier", DATUM_STREAM_SERVICE, "enabled",
				true, "datumStreamMappingId", createMapping(), "kind", "n", "objectId", nodeId,
				"sourceId", "test/1"));
	}

	private Map<String, Object> controlInput(String controlId) throws Exception {
		return Map.of("name", controlId, "serviceIdentifier", "test", "enabled", true, "integrationId",
				createIntegration(), "nodeId", nodeId, "controlId", controlId, "controlReference",
				"/a/b");
	}

	private static Map<String, Object> propertyInput(String name) {
		return new HashMap<>(Map.of("enabled", true, "propertyType", "i", "propertyName", name,
				"valueReference", "1"));
	}

	private static Map<String, Object> rakeTaskInput() {
		return new HashMap<>(Map.of("state", "q", "executeAt", "2030-01-01 00:00:00Z", "offset", "P1D"));
	}

	private static void thenSuccess(ResultActions result) throws Exception {
		// @formatter:off
		result
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.success", is(true)))
			;
		// @formatter:on
	}

	private static void thenUnknownObject(ResultActions result) throws Exception {
		// @formatter:off
		result
			.andExpect(status().isForbidden())
			.andExpect(jsonPath("$.success", is(false)))
			.andExpect(jsonPath("$.message", is("UNKNOWN_OBJECT")))
			;
		// @formatter:on
	}

	private static void thenInvalid(ResultActions result, String location, String message)
			throws Exception {
		// @formatter:off
		result
			.andExpect(status().isUnprocessableContent())
			.andExpect(jsonPath("$.success", is(false)))
			.andExpect(jsonPath("$.code", is("VAL.00004")))
			.andExpect(jsonPath("$.message", is(message)))
			.andExpect(jsonPath("$.errors.length()", is(1)))
			.andExpect(jsonPath("$.errors[0].location", is(location)))
			.andExpect(jsonPath("$.errors[0].message", is(message)))
			;
		// @formatter:on
	}

	@ParameterizedTest
	@CsvSource(textBlock = """
			POST, /integrations/{id}/enabled/true
			POST, /datum-streams/{id}/enabled/true
			POST, /datum-stream-mappings/{id}/properties/0/enabled/true
			POST, /controls/{id}/enabled/true
			GET,  /datum-stream-rake-tasks/{id}
			""")
	public void unknown(HttpMethod method, String path) throws Exception {
		// WHEN
		final ResultActions result = perform(method,
				BASE_PATH + path.replace("{id}", randomLong().toString()), null);

		// THEN
		thenUnknownObject(result);
	}

	@ParameterizedTest
	@ValueSource(strings = { POLL_TASKS_PATH, RAKE_TASKS_PATH })
	public void updateTaskState_unknown(String path) throws Exception {
		// WHEN
		final ResultActions result = perform(POST, path + "/" + randomLong() + "/state",
				Map.of("state", "q"));

		// THEN
		thenUnknownObject(result);
	}

	@Test
	public void enableIntegration_otherAccount() throws Exception {
		// GIVEN
		final String id = createIntegration();
		useNewAccount();

		// WHEN
		final ResultActions result = perform(POST, INTEGRATIONS_PATH + "/" + id + "/enabled/false",
				null);

		// THEN
		thenUnknownObject(result);
		// @formatter:off
		then(jdbcTemplate.queryForObject("SELECT enabled FROM solardin.cin_integration WHERE id = ?",
				Boolean.class, Long.valueOf(id)))
			.as("Integration of the other account not changed")
			.isTrue()
			;
		// @formatter:on
	}

	@ParameterizedTest
	@ValueSource(booleans = { true, false })
	public void enableIntegration(boolean enabled) throws Exception {
		// GIVEN
		final String path = INTEGRATIONS_PATH + "/" + createIntegration();

		// WHEN
		thenSuccess(perform(POST, path + "/enabled/" + enabled, null));

		// THEN
		perform(GET, path, null).andExpect(jsonPath("$.data.enabled", is(enabled)));
	}

	@ParameterizedTest
	@ValueSource(booleans = { true, false })
	public void enableDatumStream(boolean enabled) throws Exception {
		// GIVEN
		final String path = DATUM_STREAMS_PATH + "/" + create(DATUM_STREAMS_PATH, datumStreamInput());

		// WHEN
		thenSuccess(perform(POST, path + "/enabled/" + enabled, null));

		// THEN
		perform(GET, path, null).andExpect(jsonPath("$.data.enabled", is(enabled)));
	}

	@ParameterizedTest
	@ValueSource(booleans = { true, false })
	public void updateIntegration_secretsKept(boolean secretsGivenAsDigest) throws Exception {
		// GIVEN
		final String password = randomString();
		final String clientSecret = randomString();
		final String id = create(INTEGRATIONS_PATH,
				Map.of("name", "Test", "serviceIdentifier", SECRETS_INTEGRATION_SERVICE,
						"serviceProperties",
						Map.of("username", "user", "password", password, "partnerId", "123",
								"oauthClientId", "client", "oauthClientSecret", clientSecret)));
		final String path = INTEGRATIONS_PATH + "/" + id;

		// WHEN
		final Map<String, Object> props = JsonPath.read(
				perform(GET, path, null).andReturn().getResponse().getContentAsString(),
				"$.data.serviceProperties");
		if ( !secretsGivenAsDigest ) {
			props.keySet().removeAll(Set.of("password", "oauthClientSecret"));
		}
		props.put("username", "other");
		final ResultActions result = perform(PUT, path, Map.of("name", "New name", "serviceIdentifier",
				SECRETS_INTEGRATION_SERVICE, "serviceProperties", props));

		// THEN
		// @formatter:off
		result
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.name", is("New name")))
			.andExpect(jsonPath("$.data.serviceProperties.username", is("other")))
			.andExpect(jsonPath("$.data.serviceProperties.password", startsWith("{SSHA-256}")))
			.andExpect(jsonPath("$.data.serviceProperties.oauthClientSecret", startsWith("{SSHA-256}")))
			;

		final CloudIntegrationConfiguration saved = integrationDao
				.get(new UserLongCompositePK(userId, Long.valueOf(id)));
		saved.unmaskSensitiveInformation(_ -> Set.of("password", "oauthClientSecret"), encryptor);
		then(saved.getServiceProps())
			.as("Settings replaced, and secrets kept")
			.containsOnly(
				Map.entry("username", "other"),
				Map.entry("password", password),
				Map.entry("partnerId", "123"),
				Map.entry("oauthClientId", "client"),
				Map.entry("oauthClientSecret", clientSecret))
			;
		// @formatter:on
	}

	@ParameterizedTest
	@ValueSource(strings = { "serviceIdentifier", "serviceIdentifiers" })
	public void listIntegrations_forService(String parameter) throws Exception {
		// GIVEN
		createIntegration();
		final String id = create(INTEGRATIONS_PATH,
				Map.of("name", "Test", "serviceIdentifier", SECRETS_INTEGRATION_SERVICE));

		// WHEN
		final ResultActions result = perform(GET,
				INTEGRATIONS_PATH + "?" + parameter + "=" + SECRETS_INTEGRATION_SERVICE, null);

		// THEN
		// @formatter:off
		result
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.returnedResultCount", is(1)))
			.andExpect(jsonPath("$.data.results[0].configId", is(Integer.valueOf(id))))
			;
		// @formatter:on
	}

	@ParameterizedTest
	@CsvSource({ "serviceIdentifier,s10k.c2c.ds.fixed.interval,1",
			"serviceIdentifier,s10k.c2c.ds.locus,0", "serviceIdentifiers,s10k.c2c.ds.fixed.interval,1",
			"serviceIdentifiers,s10k.c2c.ds.locus,0" })
	public void listDatumStreams_forService(String parameter, String service, int count)
			throws Exception {
		// GIVEN
		create(DATUM_STREAMS_PATH, datumStreamInput());

		// WHEN
		final ResultActions result = perform(GET, DATUM_STREAMS_PATH + "?" + parameter + "=" + service,
				null);

		// THEN
		// @formatter:off
		result
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.returnedResultCount", is(count)))
			;
		// @formatter:on
	}

	@Test
	public void listIntegrations_forDatumStreams_onceEach() throws Exception {
		// GIVEN
		final Map<String, Object> input = datumStreamInput();
		final String id1 = create(DATUM_STREAMS_PATH, input);
		input.put("sourceId", "test/2");
		final String id2 = create(DATUM_STREAMS_PATH, input);

		// WHEN
		final ResultActions result = perform(GET,
				INTEGRATIONS_PATH + "?datumStreamIds=" + id1 + "," + id2, null);

		// THEN
		// @formatter:off
		result
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.returnedResultCount", is(1)))
			.andExpect(jsonPath("$.data.totalResults", is(1)))
			;
		// @formatter:on
	}

	@ParameterizedTest
	@CsvSource({ "integrationId,{id},1", "integrationIds,{id},1", "integrationId,0,0",
			"serviceIdentifier,test,2", "serviceIdentifiers,test,2", "serviceIdentifier,other,0",
			"name,TEST/1,1", "names,'test/1,test/2',2", "enabled,true,2", "enabled,false,0" })
	public void listControls_forCriteria(String parameter, String value, int count) throws Exception {
		// GIVEN
		final Map<String, Object> input = controlInput("test/1");
		create(CONTROLS_PATH, input);
		create(CONTROLS_PATH, controlInput("test/2"));

		// WHEN
		final ResultActions result = perform(GET, CONTROLS_PATH + "?" + parameter + "="
				+ value.replace("{id}", input.get("integrationId").toString()), null);

		// THEN
		// @formatter:off
		result
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.returnedResultCount", is(count)))
			;
		// @formatter:on
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', textBlock = """
			''                                                               | S1
			controlServiceIdentifier=s10k.c2c.ctrl.mock                      | S1
			systemId=S1                                                      | D1
			controlServiceIdentifier=s10k.c2c.ctrl.mock&systemId=S1          | D1
			systemId=S1&deviceId=D1                                          | Switch
			controlServiceIdentifier=s10k.c2c.ctrl.mock&systemId=S1&deviceId=D1 | Switch
			""")
	public void listControlDataValues(String query, String name) throws Exception {
		// GIVEN
		final String id = create(INTEGRATIONS_PATH,
				Map.of("name", "Test", "serviceIdentifier", "s10k.c2c.i9n.mock"));

		// WHEN
		final ResultActions result = perform(GET,
				INTEGRATIONS_PATH + "/" + id + "/control-data-values?" + query, null);

		// THEN
		// @formatter:off
		result
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data[0].name", is(name)))
			;
		// @formatter:on
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', textBlock = """
			endDate=2026-12-02   | The start date is required.
			startDate=2026-12-01 | The end date is required.
			''                   | The start date is required. The end date is required.
			""")
	public void listDatum_datesRequired(String query, String message) throws Exception {
		// GIVEN
		final String id = create(DATUM_STREAMS_PATH, datumStreamInput());

		// WHEN
		final ResultActions result = perform(GET, DATUM_STREAMS_PATH + "/" + id + "/datum?" + query,
				null);

		// THEN
		// @formatter:off
		result
			.andExpect(status().isUnprocessableContent())
			.andExpect(jsonPath("$.success", is(false)))
			.andExpect(jsonPath("$.message", is(message)))
			;
		// @formatter:on
	}

	@Test
	public void datumStreamSettings_properties() throws Exception {
		// GIVEN
		final String id = create(DATUM_STREAMS_PATH, datumStreamInput());
		final String path = DATUM_STREAMS_PATH + "/" + id + "/settings";
		final Matcher<Map<? extends String, ?>> onlyDocumentedProperties = allOf(aMapWithSize(6),
				hasEntry("userId", (Object) userId),
				hasEntry("datumStreamId", (Object) Integer.valueOf(id)), hasKey("created"),
				hasKey("modified"), hasEntry("publishToSolarIn", (Object) true),
				hasEntry("publishToSolarFlux", (Object) true));

		// WHEN
		final ResultActions saved = perform(PUT, path,
				Map.of("publishToSolarIn", true, "publishToSolarFlux", true));
		final ResultActions viewed = perform(GET, path, null);
		final ResultActions listed = perform(GET, DATUM_STREAMS_PATH + "/settings", null);

		// THEN
		saved.andExpect(status().isOk()).andExpect(jsonPath("$.data", onlyDocumentedProperties));
		viewed.andExpect(status().isOk()).andExpect(jsonPath("$.data", onlyDocumentedProperties));
		listed.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.results[0]", onlyDocumentedProperties));
	}

	private static String secretRequiredMessage(String setting) {
		return "The %s setting must be given again, because the server it is sent to is changed."
				.formatted(setting);
	}

	private static void thenRefused(ResultActions result, String message) throws Exception {
		// @formatter:off
		result
			.andExpect(status().isUnprocessableContent())
			.andExpect(jsonPath("$.success", is(false)))
			.andExpect(jsonPath("$.message", is(message)))
			;
		// @formatter:on
	}

	@ParameterizedTest
	@CsvSource(nullValues = "-", textBlock = """
			true,  secret, password
			false, secret, password
			true,  -,      oauthClientSecret password
			false, -,      oauthClientSecret password
			""")
	public void updateIntegration_otherUrl(boolean merge, @Nullable String clientSecret, String missing)
			throws Exception {
		// GIVEN
		final Map<String, Object> props = Map.of("username", "user", "password", "password",
				"oauthClientId", "client", "oauthClientSecret", "secret");
		final Map<String, Object> input = new HashMap<>(Map.of("name", "Test", "serviceIdentifier",
				SECRETS_INTEGRATION_SERVICE, "serviceProperties", props));
		final String id = create(INTEGRATIONS_PATH, input);
		final String path = INTEGRATIONS_PATH + "/" + id;
		saveLogin(userId + ":c2c-i9n:" + id, "user");
		final Map<String, Object> saved = JsonPath.read(
				perform(GET, path, null).andReturn().getResponse().getContentAsString(),
				"$.data.serviceProperties");

		// WHEN
		// give a new URL, and the password as its digest only
		final Map<String, Object> changes = new HashMap<>(
				Map.of("baseUrl", "https://example.com", "password", saved.get("password")));
		if ( clientSecret != null ) {
			changes.put("oauthClientSecret", clientSecret);
		}
		final ResultActions result;
		if ( merge ) {
			result = perform(PATCH, path + "/serviceProperties", changes);
		} else {
			changes.putAll(Map.of("username", "user", "oauthClientId", "client"));
			input.put("serviceProperties", changes);
			result = perform(PUT, path, input);
		}

		// THEN
		thenRefused(result,
				Arrays.stream(missing.split(" "))
						.map(UserCloudIntegrationsControllerApiWebTests::secretRequiredMessage)
						.collect(Collectors.joining(" ")));
		// @formatter:off
		then(integrationProperties(id))
			.as("Nothing changed")
			.containsExactlyInAnyOrderEntriesOf(props)
			;
		then(savedLogins())
			.as("Saved login kept")
			.hasSize(1)
			;
		// @formatter:on
	}

	/**
	 * The same URL as the saved one is not a change, so nothing is required or
	 * removed.
	 */
	@ParameterizedTest
	@CsvSource({ "true,baseUrl", "false,baseUrl", "true,authBaseUrl", "false,authBaseUrl" })
	public void updateIntegration_sameUrl(boolean merge, String urlSetting) throws Exception {
		// GIVEN
		final Map<String, Object> props = new HashMap<>(
				Map.of(urlSetting, "https://example.com", "username", "user", "password", "password",
						"oauthClientId", "client", "oauthClientSecret", "secret"));
		final Map<String, Object> input = new HashMap<>(Map.of("name", "Test", "serviceIdentifier",
				SECRETS_INTEGRATION_SERVICE, "serviceProperties", props));
		final String id = create(INTEGRATIONS_PATH, input);
		final String path = INTEGRATIONS_PATH + "/" + id;
		saveLogin(userId + ":c2c-i9n:" + id, "user");

		// WHEN
		final Map<String, Object> changes = Map.of(urlSetting, "https://example.com", "partnerId", "1");
		final ResultActions result;
		if ( merge ) {
			result = perform(PATCH, path + "/serviceProperties", changes);
		} else {
			final Map<String, Object> given = new HashMap<>(changes);
			given.putAll(Map.of("username", "user", "oauthClientId", "client"));
			input.put("serviceProperties", given);
			result = perform(PUT, path, input);
		}

		// THEN
		props.putAll(changes);
		// @formatter:off
		result.andExpect(status().isOk());
		then(integrationProperties(id))
			.as("Other setting saved, and secrets kept")
			.containsExactlyInAnyOrderEntriesOf(props)
			;
		then(savedLogins())
			.as("Saved login kept")
			.hasSize(1)
			;
		// @formatter:on
	}

	private Map<String, Object> integrationProperties(String id) {
		final CloudIntegrationConfiguration saved = integrationDao
				.get(new UserLongCompositePK(userId, Long.valueOf(id)));
		saved.unmaskSensitiveInformation(_ -> Set.of("password", "oauthClientSecret"), encryptor);
		return saved.getServiceProps();
	}

	/**
	 * A secret can be removed along with a change of the URL, by giving it as
	 * {@code null}.
	 */
	@ParameterizedTest
	@ValueSource(booleans = { true, false })
	public void updateIntegration_otherUrl_secretRemoved(boolean merge) throws Exception {
		// GIVEN
		final Map<String, Object> props = new HashMap<>(
				Map.of("username", "user", "password", "password"));
		final Map<String, Object> input = new HashMap<>(Map.of("name", "Test", "serviceIdentifier",
				SECRETS_INTEGRATION_SERVICE, "serviceProperties", props));
		final String id = create(INTEGRATIONS_PATH, input);
		final String path = INTEGRATIONS_PATH + "/" + id;
		saveLogin(userId + ":c2c-i9n:" + id, "user");

		// WHEN
		final Map<String, Object> changes = new HashMap<>();
		changes.put("baseUrl", "https://example.com");
		changes.put("password", null);
		props.putAll(changes);
		final ResultActions result = (merge
				? perform(PATCH, path + "/serviceProperties", jsonWithNulls(changes))
				: perform(PUT, path, jsonWithNulls(input)));

		// THEN
		// @formatter:off
		result.andExpect(status().isOk());
		perform(GET, path, null)
			.andExpect(jsonPath("$.data.serviceProperties.password").doesNotHaveJsonPath())
			;
		then(integrationProperties(id))
			.as("URL changed, and password removed")
			.containsOnly(entry("username", "user"), entry("baseUrl", "https://example.com"))
			;
		then(savedLogins())
			.as("Saved login deleted, so it can not be sent to the new URL")
			.isEmpty()
			;
		// @formatter:on
	}

	/**
	 * A merge ignores {@code null} for other settings, so the URL is not
	 * changed.
	 */
	@Test
	public void updateIntegration_mergeNullUrl() throws Exception {
		// GIVEN
		final Map<String, Object> props = Map.of("baseUrl", "https://example.com", "username", "user",
				"password", "password");
		final String id = create(INTEGRATIONS_PATH, Map.of("name", "Test", "serviceIdentifier",
				SECRETS_INTEGRATION_SERVICE, "serviceProperties", props));

		// WHEN
		final ResultActions result = perform(PATCH, INTEGRATIONS_PATH + "/" + id + "/serviceProperties",
				"{\"baseUrl\":null}");

		// THEN
		result.andExpect(status().isOk());
		then(integrationProperties(id)).as("Nothing changed").containsExactlyInAnyOrderEntriesOf(props);
	}

	@ParameterizedTest
	@ValueSource(booleans = { true, false })
	public void updateIntegration_otherUrlAndSecrets(boolean merge) throws Exception {
		// GIVEN
		final Map<String, Object> props = new HashMap<>(Map.of("username", "user", "password",
				"password", "oauthClientId", "client", "oauthClientSecret", "secret"));
		final Map<String, Object> input = new HashMap<>(Map.of("name", "Test", "serviceIdentifier",
				SECRETS_INTEGRATION_SERVICE, "serviceProperties", props));
		final String id = create(INTEGRATIONS_PATH, input);
		final String path = INTEGRATIONS_PATH + "/" + id;

		// WHEN
		// the same password as before, and a new client secret
		final Map<String, Object> changes = Map.of("baseUrl", "https://example.com", "password",
				"password", "oauthClientSecret", "new secret");
		props.putAll(changes);
		final ResultActions result = (merge ? perform(PATCH, path + "/serviceProperties", changes)
				: perform(PUT, path, input));

		// THEN
		// @formatter:off
		result.andExpect(status().isOk());
		then(integrationProperties(id))
			.as("URL and secrets given in the same request are all saved")
			.containsExactlyInAnyOrderEntriesOf(props)
			;
		// @formatter:on
	}

	/** The types of change that give a datum stream another server. */
	private enum ServerChange {

		IntegrationUrl,
		IntegrationUrlMerge,
		MappingIntegration,
		DatumStreamMapping,
		DatumStreamDevice,
		DatumStreamDeviceMerge;

		/**
		 * Test if the request is for the datum stream, so it can have a
		 * password.
		 */
		private boolean isDatumStreamChange() {
			return name().startsWith("DatumStream");
		}
	}

	private String createEgaugeMapping(@Nullable String baseUrl) throws Exception {
		final String integrationId = create(INTEGRATIONS_PATH,
				Map.of("name", "Test", "serviceIdentifier",
						EgaugeCloudIntegrationService.SERVICE_IDENTIFIER, "serviceProperties",
						baseUrl != null ? Map.of("baseUrl", baseUrl) : Map.of()));
		return create(MAPPINGS_PATH, Map.of("name", "Test", "integrationId", integrationId));
	}

	private String integrationIdForMapping(String mappingId) throws Exception {
		return JsonPath.read(perform(GET, MAPPINGS_PATH + "/" + mappingId, null).andReturn()
				.getResponse().getContentAsString(), "$.data.integrationId").toString();
	}

	private @Nullable String datumStreamPassword(String id) {
		final CloudDatumStreamConfiguration saved = datumStreamDao
				.get(new UserLongCompositePK(userId, Long.valueOf(id)));
		saved.unmaskSensitiveInformation(_ -> Set.of("password"), encryptor);
		return saved.serviceProperty("password", String.class);
	}

	/**
	 * Perform a change that can give a datum stream another server.
	 *
	 * @param change
	 *        the type of change
	 * @param integrationProps
	 *        the service properties for a change of the integration
	 * @param deviceId
	 *        the device ID for a change of the datum stream
	 * @param mappingId
	 *        the ID of the mapping of the datum stream
	 * @param otherMappingId
	 *        the ID of the mapping to change to, whose integration is the one
	 *        to change the mapping to
	 * @param path
	 *        the path of the datum stream
	 * @param input
	 *        the datum stream input, without the password
	 */
	private ResultActions performServerChange(ServerChange change, Map<String, Object> integrationProps,
			String deviceId, String mappingId, String otherMappingId, String path,
			Map<String, Object> input) throws Exception {
		final String integrationPath = INTEGRATIONS_PATH + "/" + integrationIdForMapping(mappingId);
		return switch (change) {
			case IntegrationUrl -> perform(PUT, integrationPath,
					Map.of("name", "Test", "serviceIdentifier",
							EgaugeCloudIntegrationService.SERVICE_IDENTIFIER, "serviceProperties",
							integrationProps));
			case IntegrationUrlMerge -> perform(PATCH, integrationPath + "/serviceProperties",
					integrationProps);
			case MappingIntegration -> perform(PUT, MAPPINGS_PATH + "/" + mappingId,
					Map.of("name", "Test", "integrationId", integrationIdForMapping(otherMappingId)));
			case DatumStreamMapping -> {
				input.put("datumStreamMappingId", otherMappingId);
				yield perform(PUT, path, input);
			}
			case DatumStreamDevice -> {
				input.put("serviceProperties", Map.of("deviceId", deviceId, "username", "user"));
				yield perform(PUT, path, input);
			}
			case DatumStreamDeviceMerge -> perform(PATCH, path + "/serviceProperties",
					Map.of("deviceId", deviceId));
		};
	}

	private static Stream<Arguments> sameServerChanges() {
		return Stream.of(ServerChange.values())
				.flatMap(c -> Stream.of(arguments(c, null), arguments(c, "https://example.com")));
	}

	/**
	 * The password and login of an eGauge datum stream are kept if the same
	 * values are given again, or if it gets another mapping or integration for
	 * the same server.
	 */
	@ParameterizedTest
	@MethodSource("sameServerChanges")
	public void datumStreamPassword_sameServer(ServerChange change, @Nullable String baseUrl)
			throws Exception {
		// GIVEN
		final String mappingId = createEgaugeMapping(baseUrl);
		final String otherMappingId = createEgaugeMapping(baseUrl);
		final Map<String, Object> props = new HashMap<>(
				Map.of("deviceId", "egauge123", "username", "user", "password", "secret"));
		final Map<String, Object> input = datumStreamInput();
		input.putAll(Map.of("serviceIdentifier", EgaugeCloudDatumStreamService.SERVICE_IDENTIFIER,
				"datumStreamMappingId", mappingId, "serviceProperties", props));
		final String id = create(DATUM_STREAMS_PATH, input);
		saveLogin(userId + ":c2c-ds-egauge:egauge123"
				+ (baseUrl != null ? ":" + sha256Hex(baseUrl).substring(0, 32) : ""), "user");
		props.remove("password");

		// WHEN
		final ResultActions result = performServerChange(change,
				baseUrl != null ? Map.of("baseUrl", baseUrl) : Map.of(), "egauge123", mappingId,
				otherMappingId, DATUM_STREAMS_PATH + "/" + id, input);

		// THEN
		// @formatter:off
		result.andExpect(status().isOk());
		then(datumStreamPassword(id))
			.as("Password kept")
			.isEqualTo("secret")
			;
		then(savedLogins())
			.as("Saved login kept")
			.hasSize(1)
			;
		// @formatter:on
	}

	/**
	 * The password and login of an eGauge datum stream are not used with
	 * another server. A change of the datum stream is refused without the
	 * password, while a change of its mapping or integration removes it.
	 */
	@ParameterizedTest
	@EnumSource(ServerChange.class)
	public void datumStreamPassword_otherServer(ServerChange change) throws Exception {
		// GIVEN
		final String mappingId = createEgaugeMapping(null);
		final String otherMappingId = createEgaugeMapping("https://example.com");

		final Map<String, Object> props = new HashMap<>(
				Map.of("deviceId", "egauge123", "username", "user", "password", "secret"));
		final Map<String, Object> input = datumStreamInput();
		input.putAll(Map.of("serviceIdentifier", EgaugeCloudDatumStreamService.SERVICE_IDENTIFIER,
				"datumStreamMappingId", mappingId, "serviceProperties", props));
		final String id = create(DATUM_STREAMS_PATH, input);
		final String path = DATUM_STREAMS_PATH + "/" + id;

		// a datum stream of another integration
		input.put("datumStreamMappingId", createEgaugeMapping(null));
		final String otherId = create(DATUM_STREAMS_PATH, input);
		input.put("datumStreamMappingId", mappingId);

		saveLogin(userId + ":c2c-ds-egauge:egauge123", "user");
		props.remove("password");

		// WHEN
		final ResultActions result = performServerChange(change,
				Map.of("baseUrl", "https://example.com"), "example.com/", mappingId, otherMappingId,
				path, input);

		// THEN
		if ( change.isDatumStreamChange() ) {
			thenRefused(result, secretRequiredMessage("password"));
			then(datumStreamPassword(id)).as("Password kept").isEqualTo("secret");
			then(savedLogins()).as("Saved login kept").hasSize(1);
			perform(GET, path, null)
					.andExpect(jsonPath("$.data.serviceProperties.deviceId", is("egauge123")));
			return;
		}
		// @formatter:off
		result.andExpect(status().isOk());
		perform(GET, path, null)
			.andExpect(jsonPath("$.data.serviceProperties.username", is("user")))
			.andExpect(jsonPath("$.data.serviceProperties.password").doesNotHaveJsonPath())
			;
		then(datumStreamPassword(id))
			.as("Password removed, so it can not be sent to the new server")
			.isNull()
			;
		then(datumStreamPassword(otherId))
			.as("Password of a datum stream that is not changed is kept")
			.isEqualTo("secret")
			;
		then(savedLogins())
			.as("Saved login deleted")
			.isEmpty()
			;
		// @formatter:on
	}

	@ParameterizedTest
	@CsvSource(nullValues = "-", textBlock = """
			true,  other secret
			false, other secret
			true,  -
			false, -
			""")
	public void datumStreamPassword_otherServer_passwordGiven(boolean merge, @Nullable String password)
			throws Exception {
		// GIVEN
		final Map<String, Object> props = new HashMap<>(
				Map.of("deviceId", "egauge123", "username", "user", "password", "secret"));
		final Map<String, Object> input = datumStreamInput();
		input.putAll(Map.of("serviceIdentifier", EgaugeCloudDatumStreamService.SERVICE_IDENTIFIER,
				"datumStreamMappingId", createEgaugeMapping(null), "serviceProperties", props));
		final String id = create(DATUM_STREAMS_PATH, input);
		final String path = DATUM_STREAMS_PATH + "/" + id;

		// WHEN
		final Map<String, Object> changes = new HashMap<>(Map.of("deviceId", "egauge456"));
		changes.put("password", password);
		props.putAll(changes);
		final ResultActions result = (merge
				? perform(PATCH, path + "/serviceProperties", jsonWithNulls(changes))
				: perform(PUT, path, jsonWithNulls(input)));

		// THEN
		// @formatter:off
		result.andExpect(status().isOk());
		then(datumStreamPassword(id))
			.as("Password given in the same request is saved, or removed if it is null")
			.isEqualTo(password)
			;
		// @formatter:on
	}

	private void saveLogin(String registrationId, String principalName) {
		jdbcTemplate.update("""
				INSERT INTO solarnet.oauth2_authorized_client (user_id, client_registration_id
					, principal_name, access_token_type, access_token_value, access_token_issued_at
					, access_token_expires_at)
				VALUES (?, ?, ?, 'Bearer', '\\x00', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
				""", userId, registrationId, principalName);
	}

	private List<String> savedLogins() {
		return jdbcTemplate.queryForList("""
				SELECT principal_name FROM solarnet.oauth2_authorized_client WHERE user_id = ?
				""", String.class, userId);
	}

	@Test
	public void integrationLogin_deleted() throws Exception {
		// GIVEN
		final Map<String, Object> input = Map.of("name", "Test", "serviceIdentifier",
				SECRETS_INTEGRATION_SERVICE, "serviceProperties", Map.of("username", "user", "password",
						"password", "oauthClientId", "client", "oauthClientSecret", "secret"));
		final String id = create(INTEGRATIONS_PATH, input);
		final String otherId = create(INTEGRATIONS_PATH, input);
		final String path = INTEGRATIONS_PATH + "/" + id;
		final String registrationId = userId + ":c2c-i9n:" + id;
		saveLogin(registrationId, "user");
		saveLogin(userId + ":c2c-i9n:" + otherId, "other integration");

		// WHEN
		perform(PATCH, path + "/serviceProperties", Map.of("partnerId", "1")).andExpect(status().isOk());
		final List<String> afterOtherChange = savedLogins();

		perform(PATCH, path + "/serviceProperties", Map.of("password", "new"))
				.andExpect(status().isOk());
		final List<String> afterPasswordChange = savedLogins();

		saveLogin(registrationId, "user");
		perform(DELETE, path, null).andExpect(status().isOk());
		final List<String> afterDelete = savedLogins();

		// THEN
		// @formatter:off
		then(afterOtherChange)
			.as("Login kept after change that is not about credentials")
			.containsExactlyInAnyOrder("user", "other integration")
			;
		then(afterPasswordChange)
			.as("Login deleted after password change")
			.containsExactly("other integration")
			;
		then(afterDelete)
			.as("Login deleted with integration")
			.containsExactly("other integration")
			;
		// @formatter:on
	}

	@ParameterizedTest
	@CsvSource({ "true,true,Completed", "false,true,Queued", "true,false,Queued" })
	public void controlInstruction(boolean controlEnabled, boolean integrationEnabled, String state)
			throws Exception {
		// GIVEN
		final String integrationId = create(INTEGRATIONS_PATH, Map.of("name", "Test",
				"serviceIdentifier", "s10k.c2c.i9n.mock", "enabled", integrationEnabled));
		create(CONTROLS_PATH,
				Map.of("name", "Switch", "serviceIdentifier", "s10k.c2c.ctrl.mock", "enabled",
						controlEnabled, "integrationId", integrationId, "nodeId", nodeId, "controlId",
						"switch/1", "controlReference", "/S1/D1/SetControlParameter"));

		// WHEN
		// @formatter:off
		mvc.perform(request(POST, "/api/v1/sec/instr/add/SetControlParameter")
				.contentType(MediaType.APPLICATION_FORM_URLENCODED)
				.param("nodeId", nodeId.toString())
				.param("parameters[0].name", "switch/1")
				.param("parameters[0].value", "1")
				.accept(MediaType.APPLICATION_JSON)
				.with(authentication(user))
				.with(csrf()))
			.andExpect(status().isOk())
			;

		// THEN
		then(jdbcTemplate.queryForList("""
				SELECT deliver_state::text FROM solarnet.sn_node_instruction WHERE node_id = ?
				""", String.class, nodeId))
			.as("Mock service completes instruction, unless disabled: then it is left for the node")
			.containsExactly(state)
			;
		// @formatter:on
	}

	@Test
	public void enableControl_onlyOne() throws Exception {
		// GIVEN
		final String id = create(CONTROLS_PATH, controlInput("test/1"));
		final String otherId = create(CONTROLS_PATH, controlInput("test/2"));

		// WHEN
		thenSuccess(perform(POST, CONTROLS_PATH + "/" + id + "/enabled/false", null));

		// THEN
		perform(GET, CONTROLS_PATH + "/" + id, null).andExpect(jsonPath("$.data.enabled", is(false)));
		perform(GET, CONTROLS_PATH + "/" + otherId, null)
				.andExpect(jsonPath("$.data.enabled", is(true)));
	}

	@Test
	public void enableProperty_onlyOne() throws Exception {
		// GIVEN
		final String path = MAPPINGS_PATH + "/" + createMapping() + "/properties";
		perform(POST, path, List.of(propertyInput("a"), propertyInput("b"))).andExpect(status().isOk());

		final String otherPath = MAPPINGS_PATH + "/" + createMapping() + "/properties";
		perform(POST, otherPath, List.of(propertyInput("a"), propertyInput("b")))
				.andExpect(status().isOk());

		// WHEN
		thenSuccess(perform(POST, path + "/1/enabled/false", null));

		// THEN
		perform(GET, path + "/0", null).andExpect(jsonPath("$.data.enabled", is(true)));
		perform(GET, path + "/1", null).andExpect(jsonPath("$.data.enabled", is(false)));
		perform(GET, otherPath + "/1", null).andExpect(jsonPath("$.data.enabled", is(true)));
	}

	@Test
	public void replaceProperties_resultAsSaved() throws Exception {
		// GIVEN
		final String path = MAPPINGS_PATH + "/" + createMapping() + "/properties";

		// WHEN
		final String result = perform(POST, path, List.of(propertyInput("a"), propertyInput("b")))
				.andExpect(status().isOk()).andReturn().getResponse().getContentAsString();

		// THEN
		final String saved = perform(GET, path, null).andReturn().getResponse().getContentAsString();
		// @formatter:off
		then(JsonPath.<List<?>>read(result, "$.data"))
			.as("Saved properties returned as they are when read back")
			.hasSize(2)
			.isEqualTo(JsonPath.<List<?>>read(saved, "$.data.results"))
			;
		// @formatter:on
	}

	@Test
	public void replaceProperties_nullItem() throws Exception {
		// WHEN
		final ResultActions result = perform(POST, MAPPINGS_PATH + "/" + createMapping() + "/properties",
				Arrays.asList(propertyInput("a"), null));

		// THEN
		thenInvalid(result, "[1]", "Datum Stream Properties must not be empty.");
	}

	@Test
	public void replaceProperties_invalidItem() throws Exception {
		// GIVEN
		final Map<String, Object> input = propertyInput("b");
		input.remove("propertyType");

		// WHEN
		final ResultActions result = perform(POST, MAPPINGS_PATH + "/" + createMapping() + "/properties",
				List.of(propertyInput("a"), input));

		// THEN
		thenInvalid(result, "[1].propertyType", "The Datum Stream Property property type is required.");
	}

	@Test
	public void replaceRakeTasks_nullItem() throws Exception {
		// GIVEN
		final String id = create(DATUM_STREAMS_PATH, datumStreamInput());

		// WHEN
		final ResultActions result = perform(POST, RAKE_TASKS_PATH + "/" + id + "/tasks",
				Arrays.asList(rakeTaskInput(), null));

		// THEN
		thenInvalid(result, "[1]", "Rake Tasks must not be empty.");
	}

	@Test
	public void replaceRakeTasks_invalidItem() throws Exception {
		// GIVEN
		final String id = create(DATUM_STREAMS_PATH, datumStreamInput());
		final Map<String, Object> input = rakeTaskInput();
		input.remove("state");

		// WHEN
		final ResultActions result = perform(POST, RAKE_TASKS_PATH + "/" + id + "/tasks",
				List.of(rakeTaskInput(), input));

		// THEN
		thenInvalid(result, "[1].state", "The Rake Task state is required.");
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', textBlock = """
			-1    | The Datum Stream Property index must be at least 0.
			32768 | The Datum Stream Property index must be no more than 32,767.
			""")
	public void saveProperty_indexOutOfRange(int index, String message) throws Exception {
		// WHEN
		final ResultActions result = perform(PUT,
				MAPPINGS_PATH + "/" + createMapping() + "/properties/" + index, propertyInput("a"));

		// THEN
		thenInvalid(result, "index", message);
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', textBlock = """
			-32769 | The Datum Stream Property scale must be at least -32,768.
			32768  | The Datum Stream Property scale must be no more than 32,767.
			""")
	public void saveProperty_scaleOutOfRange(int scale, String message) throws Exception {
		// GIVEN
		final Map<String, Object> input = propertyInput("a");
		input.put("scale", scale);

		// WHEN
		final ResultActions result = perform(PUT,
				MAPPINGS_PATH + "/" + createMapping() + "/properties/0", input);

		// THEN
		thenInvalid(result, "scale", message);
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', textBlock = """
			0     | -32768
			32767 | 32767
			""")
	public void saveProperty_rangeLimits(int index, int scale) throws Exception {
		// GIVEN
		final Map<String, Object> input = propertyInput("a");
		input.put("scale", scale);

		// WHEN
		perform(PUT, MAPPINGS_PATH + "/" + createMapping() + "/properties/" + index, input)

				// THEN
				.andExpect(status().isOk()).andExpect(jsonPath("$.data.index", is(index)))
				.andExpect(jsonPath("$.data.scale", is(scale)));
	}

	@Test
	public void saveDatumStream_scheduleTooLong() throws Exception {
		// GIVEN
		final Map<String, Object> input = datumStreamInput();
		// valid, but longer than what can be stored
		input.put("schedule", "0 0,2,4,6,8,10,12,14,16,18,20,22,24,26,28,30,32,34,36,38,40,42 * * * *");

		// WHEN
		final ResultActions result = perform(POST, DATUM_STREAMS_PATH, input);

		// THEN
		thenInvalid(result, "schedule",
				"The Datum Stream schedule must be no more than 64 characters long.");
	}

	@Test
	public void saveMapping_enabledIgnored() throws Exception {
		// WHEN
		// @formatter:off
		perform(POST, MAPPINGS_PATH,
				Map.of("name", "Test", "integrationId", createIntegration(), "enabled", true))

		// THEN
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.data.name", is("Test")))
			.andExpect(jsonPath("$.data", not(hasKey("enabled"))))
			;
		// @formatter:on
	}

}
