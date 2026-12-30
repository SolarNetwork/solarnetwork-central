/* ==================================================================
 * UserInstructionInputControllerApiWebTests.java - 30/12/2026 3:10:00 pm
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

import static net.solarnetwork.central.reg.config.WebSecurityConfig.INSTRUCTION_INPUT_AUTHORITY;
import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static net.solarnetwork.central.test.CommonTestUtils.randomString;
import static net.solarnetwork.codec.jackson.JsonUtils.getJSONString;
import static org.assertj.core.api.BDDAssertions.then;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.http.HttpMethod.PUT;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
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
import com.jayway.jsonpath.JsonPath;
import net.solarnetwork.central.inin.config.SolarNetInstructionInputConfiguration;
import net.solarnetwork.central.reg.web.api.v1.UserInstructionInputController;
import net.solarnetwork.central.security.AuthenticatedUser;
import net.solarnetwork.central.security.SecurityUtils;
import net.solarnetwork.central.test.AbstractJUnit5CentralTransactionalTest;
import net.solarnetwork.central.test.CommonDbTestUtils;
import net.solarnetwork.domain.datum.GeneralDatumMetadata;

/**
 * Web API level integration tests for the
 * {@link UserInstructionInputController} class, with the actual service.
 *
 * @author matt
 * @version 1.0
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles(SolarNetInstructionInputConfiguration.INSTRUCTION_INPUT)
public class UserInstructionInputControllerApiWebTests extends AbstractJUnit5CentralTransactionalTest {

	private static final String BASE_PATH = "/api/v1/sec/user/inin";
	private static final String CREDENTIALS_PATH = BASE_PATH + "/credentials";
	private static final String REQUEST_TRANSFORMS_PATH = BASE_PATH + "/request-transforms";
	private static final String RESPONSE_TRANSFORMS_PATH = BASE_PATH + "/response-transforms";
	private static final String ENDPOINTS_PATH = BASE_PATH + "/endpoints";

	/**
	 * A stylesheet that gives one instruction with a fixed node ID, and the
	 * {@code foo} and {@code user-meta} parameters.
	 */
	private static final String REQUEST_XSLT = """
			<xsl:stylesheet version="3.0" xmlns:xsl="http://www.w3.org/1999/XSL/Transform">
				<xsl:output method="text"/>
				<xsl:param name="input-json"/>
				<xsl:param name="foo" select="'none'"/>
				<xsl:param name="user-meta" select="'none'"/>
				<xsl:template match="/">
					<xsl:text>{"topic":"Test","nodeId":123,"params":{"length":"</xsl:text>
					<xsl:value-of select="string-length($input-json)"/>
					<xsl:text>","foo":"</xsl:text>
					<xsl:value-of select="$foo"/>
					<xsl:text>","meta":"</xsl:text>
					<xsl:value-of select="translate($user-meta, '&quot; ', '')"/>
					<xsl:text>"}}</xsl:text>
				</xsl:template>
			</xsl:stylesheet>
			""";

	/**
	 * A stylesheet that gives two instructions for the same node.
	 */
	private static final String SAME_NODE_REQUEST_XSLT = """
			<xsl:stylesheet version="3.0" xmlns:xsl="http://www.w3.org/1999/XSL/Transform">
				<xsl:output method="text"/>
				<xsl:template match="/">
					<xsl:text>[
						{"topic":"A","nodeId":123,"params":{"foo":"1"}},
						{"topic":"B","nodeId":123,"params":{"foo":"2"}}
					]</xsl:text>
				</xsl:template>
			</xsl:stylesheet>
			""";

	/**
	 * A stylesheet that gives the states of the instructions, and the
	 * {@code foo} and {@code user-meta} parameters.
	 */
	private static final String RESPONSE_XSLT = """
			<xsl:stylesheet version="3.0" xmlns:xsl="http://www.w3.org/1999/XSL/Transform"
					xpath-default-namespace="http://www.w3.org/2005/xpath-functions">
				<xsl:output method="text"/>
				<xsl:param name="input-json"/>
				<xsl:param name="foo"/>
				<xsl:param name="user-meta"/>
				<xsl:template match="/">
					<xsl:value-of select="json-to-xml($input-json)//string[@key='state']"/>
					<xsl:value-of select="$foo"/>
					<xsl:value-of select="translate($user-meta, '&quot; ', '')"/>
				</xsl:template>
			</xsl:stylesheet>
			""";

	@Autowired
	private MockMvc mvc;

	@Value("${app.inin.max-input-length}")
	private int maxInstructionInputLength;

	private Authentication user;

	@BeforeEach
	public void setup() {
		user = instructionInputUser(randomLong());
	}

	private Authentication instructionInputUser(Long userId) {
		final String email = randomString() + "@localhost";
		setupTestUser(userId, email);
		var principal = new AuthenticatedUser(
				new User(email, "password",
						AuthorityUtils.createAuthorityList("ROLE_USER", INSTRUCTION_INPUT_AUTHORITY)),
				userId, "Tester", false);
		return new UsernamePasswordAuthenticationToken(principal, "password",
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

	private <T> T create(String path, Map<String, ?> body, String idProperty) throws Exception {
		return JsonPath.read(perform(POST, path, body).andExpect(status().isCreated()).andReturn()
				.getResponse().getContentAsString(), "$.data." + idProperty);
	}

	private Map<String, Object> endpointInput() throws Exception {
		return endpointInput(REQUEST_XSLT);
	}

	private Map<String, Object> endpointInput(String requestXslt) throws Exception {
		final Number requestTransformId = create(REQUEST_TRANSFORMS_PATH,
				Map.of("name", "Test", "serviceIdentifier",
						"net.solarnetwork.central.inin.XsltRequestTransformService", "serviceProperties",
						Map.of("xslt", requestXslt)),
				"transformId");
		final Number responseTransformId = create(RESPONSE_TRANSFORMS_PATH,
				Map.of("name", "Test", "serviceIdentifier",
						"net.solarnetwork.central.inin.XsltResponseTransformService",
						"serviceProperties", Map.of("xslt", RESPONSE_XSLT)),
				"transformId");
		return new HashMap<>(Map.of("name", "Test", "requestTransformId", requestTransformId,
				"responseTransformId", responseTransformId));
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

	private int endpointCount() {
		return jdbcTemplate.queryForObject("SELECT COUNT(*) FROM solardin.inin_endpoint", Integer.class);
	}

	@Test
	public void updateEndpoint() throws Exception {
		// GIVEN
		final Map<String, Object> input = endpointInput();
		final String id = create(ENDPOINTS_PATH, input, "endpointId");
		input.put("name", "Changed");
		input.put("nodeIds", List.of(1, 2));

		// WHEN
		// @formatter:off
		perform(PUT, ENDPOINTS_PATH + "/" + id, input)

		// THEN
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.endpointId", is(id)))
			.andExpect(jsonPath("$.data.name", is("Changed")))
			.andExpect(jsonPath("$.data.nodeIds", containsInAnyOrder(1, 2)))
			;
		// @formatter:on
	}

	@Test
	public void updateEndpoint_unknown() throws Exception {
		// GIVEN
		final Map<String, Object> input = endpointInput();
		final int count = endpointCount();

		// WHEN
		final ResultActions result = perform(PUT, ENDPOINTS_PATH + "/" + UUID.randomUUID(), input);

		// THEN
		thenUnknownObject(result);
		// @formatter:off
		then(endpointCount())
			.as("No endpoint created")
			.isEqualTo(count)
			;
		// @formatter:on
	}

	@Test
	public void updateEndpoint_otherAccount() throws Exception {
		// GIVEN
		final String id = create(ENDPOINTS_PATH, endpointInput(), "endpointId");

		user = instructionInputUser(randomLong());
		final Map<String, Object> otherInput = endpointInput();
		final int count = endpointCount();

		// WHEN
		final ResultActions result = perform(PUT, ENDPOINTS_PATH + "/" + id, otherInput);

		// THEN
		thenUnknownObject(result);
		// @formatter:off
		then(endpointCount())
			.as("No endpoint with the same ID created in the other account")
			.isEqualTo(count)
			;
		// @formatter:on
	}

	@Test
	public void listEndpoints_otherAccount() throws Exception {
		// GIVEN
		create(ENDPOINTS_PATH, endpointInput(), "endpointId");
		user = instructionInputUser(randomLong());

		// WHEN
		// @formatter:off
		perform(GET, ENDPOINTS_PATH, null)

		// THEN
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.results", empty()))
			;
		// @formatter:on
	}

	@Test
	public void saveEndpoint_nodeIds_null() throws Exception {
		// GIVEN
		final Map<String, Object> input = endpointInput();
		input.put("nodeIds", new Long[] { 1L, null });

		// WHEN
		// @formatter:off
		perform(POST, ENDPOINTS_PATH, input)

		// THEN
			.andExpect(status().isUnprocessableContent())
			.andExpect(jsonPath("$.code", is("VAL.00004")))
			.andExpect(jsonPath("$.errors", hasSize(1)))
			.andExpect(jsonPath("$.message", is("The Endpoint node IDs must not be empty.")))
			;
		// @formatter:on
	}

	@Test
	public void saveEndpoint_contentTypes_empty() throws Exception {
		// GIVEN
		final Map<String, Object> input = endpointInput();
		input.put("requestContentType", "");
		input.put("responseContentType", "");

		// WHEN
		// @formatter:off
		perform(POST, ENDPOINTS_PATH, input)

		// THEN
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.data.requestContentType").doesNotExist())
			.andExpect(jsonPath("$.data.responseContentType").doesNotExist())
			;
		// @formatter:on
	}

	@Test
	public void saveEndpoint_contentTypes_notValid() throws Exception {
		// GIVEN
		final Map<String, Object> input = endpointInput();
		input.put("requestContentType", "json");
		input.put("responseContentType", "*/*");

		// WHEN
		// @formatter:off
		perform(POST, ENDPOINTS_PATH, input)

		// THEN
			.andExpect(status().isUnprocessableContent())
			.andExpect(jsonPath("$.code", is("VAL.00004")))
			.andExpect(jsonPath("$.errors[*].location",
					containsInAnyOrder("requestContentType", "responseContentType")))
			.andExpect(jsonPath("$.errors[*].message", containsInAnyOrder(
					"The Endpoint request content type is not a valid content type, such as application/json.",
					"The Endpoint response content type is not a valid content type, such as application/json.")))
			;
		// @formatter:on
	}

	@Test
	public void enableCredential() throws Exception {
		// GIVEN
		final Number id = create(CREDENTIALS_PATH, Map.of("username", "a", "password", "b"),
				"credentialId");
		final String path = CREDENTIALS_PATH + "/" + id;

		// WHEN
		perform(POST, path + "/enabled/true", null).andExpect(status().isOk());

		// THEN
		perform(GET, path, null).andExpect(jsonPath("$.data.enabled", is(true)));
	}

	@Test
	public void enableUnknown() throws Exception {
		// GIVEN
		final String endpointId = create(ENDPOINTS_PATH, endpointInput(), "endpointId");

		// THEN
		thenUnknownObject(perform(POST, CREDENTIALS_PATH + "/123/enabled/true", null));
		thenUnknownObject(
				perform(POST, ENDPOINTS_PATH + "/" + UUID.randomUUID() + "/enabled/true", null));
		thenUnknownObject(
				perform(POST, ENDPOINTS_PATH + "/" + endpointId + "/auths/123/enabled/true", null));
	}

	private String previewPath() throws Exception {
		return previewPath(endpointInput());
	}

	private String previewPath(Map<String, Object> endpoint) throws Exception {
		return ENDPOINTS_PATH + "/" + create(ENDPOINTS_PATH, endpoint, "endpointId") + "/preview";
	}

	/**
	 * Verify a preview gives an instruction with some parameters and a
	 * response.
	 */
	private void thenPreviewHas(String path, Object input, int nodeId, String foo, String meta,
			String response) throws Exception {
		// @formatter:off
		perform(POST, path, input)
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.message").doesNotExist())
			.andExpect(jsonPath("$.data.instructions[*].nodeId", contains(nodeId)))
			.andExpect(jsonPath("$.data.instructions[0].parameters[?(@.name == 'foo')].value",
					contains(foo)))
			.andExpect(jsonPath("$.data.instructions[0].parameters[?(@.name == 'meta')].value",
					contains(meta)))
			.andExpect(jsonPath("$.data.response", is(response)))
			;
		// @formatter:on
	}

	private static Map<String, Object> completed(int nodeId) {
		return Map.of("nodeId", nodeId, "state", "Completed");
	}

	@Test
	public void preview_query() throws Exception {
		thenPreviewHas(previewPath(),
				Map.of("contentType", "application/json", "data", "{}", "query", "foo=b%2Fr&foo=c",
						"instructionResults", List.of(completed(123))),
				123, "b/r", "none", "Completedb/r");
	}

	@Test
	public void preview_parameters() throws Exception {
		thenPreviewHas(previewPath(),
				Map.of("contentType", "application/json", "data", "{}", "query", "foo=query",
						"parameters", Map.of("foo", "bar"), "instructionResults",
						List.of(completed(123))),
				123, "bar", "none", "Completedbar");
	}

	@Test
	public void preview_nullParameter() throws Exception {
		thenPreviewHas(previewPath(), """
				{"contentType":"application/json", "data":"{}", "parameters":{"foo":null}}
				""", 123, "none", "none", "Unknown");
	}

	@Test
	public void preview_queryNodeIds() throws Exception {
		// GIVEN
		final Map<String, Object> endpoint = endpointInput();
		endpoint.put("nodeIds", List.of(101));

		// THEN
		thenPreviewHas(previewPath(endpoint),
				Map.of("contentType", "application/json", "data", "{}", "query", "nodeIds=102,103",
						"instructionResults", List.of(completed(101))),
				101, "none", "none", "Completed");
	}

	@Test
	public void preview_userMetadata() throws Exception {
		// GIVEN
		final var meta = new GeneralDatumMetadata();
		meta.putInfoValue("a", "x", 1);
		meta.putInfoValue("b", "y", 2);
		CommonDbTestUtils.insertUserMetadata(jdbcTemplate, SecurityUtils.getActorUserId(user), meta);

		final Map<String, Object> endpoint = endpointInput();
		endpoint.put("userMetadataPath", "/pm/a");

		// THEN
		thenPreviewHas(
				previewPath(endpoint), Map.of("contentType", "application/json", "data", "{}",
						"instructionResults", List.of(completed(123))),
				123, "none", "{x:1}", "Completed{x:1}");
	}

	@Test
	public void preview_contentTypeOfEndpoint() throws Exception {
		// GIVEN
		final Map<String, Object> endpoint = endpointInput();
		endpoint.put("requestContentType", "application/json");

		// WHEN
		// @formatter:off
		perform(POST, previewPath(endpoint), Map.of("contentType", "text/plain", "data", "{}"))

		// THEN
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.message").doesNotExist())
			.andExpect(jsonPath("$.data.instructions[0].parameters[?(@.name == 'length')].value",
					contains("2")))
			.andExpect(jsonPath("$.data.response", is("Unknown")))
			;
		// @formatter:on
	}

	@Test
	public void preview_contentTypeNotSupported() throws Exception {
		// GIVEN
		final String path = previewPath();

		// WHEN
		// @formatter:off
		perform(POST, path, Map.of("contentType", "text/plain", "data", "{}"))

		// THEN
			.andExpect(status().isUnprocessableContent())
			.andExpect(jsonPath("$.message", startsWith("Illegal argument: Request transform service "
					+ "net.solarnetwork.central.inin.XsltRequestTransformService does not support "
					+ "input type text/plain")))
			;
		// @formatter:on
	}

	@ParameterizedTest
	@ValueSource(strings = { "application/xml", "text/xml", "application/foo+xml" })
	public void preview_xml(String contentType) throws Exception {
		// GIVEN
		final String path = previewPath();

		// WHEN
		// @formatter:off
		perform(POST, path, Map.of("contentType", contentType, "data", "<foo/>"))

		// THEN
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.message").doesNotExist())
			.andExpect(jsonPath("$.data.response", is("Unknown")))
			;
		// @formatter:on
	}

	/**
	 * Get JSON data of a given length.
	 */
	private static String jsonOfLength(int length) {
		return "{\"a\":\"" + "x".repeat(length - 8) + "\"}";
	}

	@Test
	public void preview_maximumLength() throws Exception {
		// GIVEN
		final int length = maxInstructionInputLength - 1;
		final String path = previewPath();

		// WHEN
		// @formatter:off
		perform(POST, path, Map.of("contentType", "application/json", "data", jsonOfLength(length)))

		// THEN
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.message").doesNotExist())
			.andExpect(jsonPath("$.data.instructions[0].parameters[?(@.name == 'length')].value",
					contains(String.valueOf(length))))
			;
		// @formatter:on
	}

	@Test
	public void preview_tooLong() throws Exception {
		// GIVEN
		final String path = previewPath();

		// WHEN
		// @formatter:off
		perform(POST, path, Map.of("contentType", "application/json", "data",
				jsonOfLength(maxInstructionInputLength + 1)))

		// THEN
			.andExpect(status().isUnprocessableContent())
			.andExpect(jsonPath("$.success", is(false)))
			.andExpect(jsonPath("$.code", is("WEB.00100")))
			.andExpect(jsonPath("$.message", is("The size of your upload request is too large; "
					+ "it must be no more than 8.2 kB.")))
			;
		// @formatter:on
	}

	@Test
	public void preview() throws Exception {
		// GIVEN
		final String path = previewPath();

		// WHEN
		// @formatter:off
		perform(POST, path, Map.of("contentType", "application/json", "data", "{}", "instructionResults",
				List.of(Map.of("nodeId", 123, "state", "Completed", "resultParameters",
						Map.of("foo", "bar")))))

		// THEN
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.message").doesNotExist())
			.andExpect(jsonPath("$.data.instructions", hasSize(1)))
			.andExpect(jsonPath("$.data.instructions[0].nodeId", is(123)))
			.andExpect(jsonPath("$.data.instructions[0].topic", is("Test")))
			.andExpect(jsonPath("$.data.instructions[0].state", is("Completed")))
			.andExpect(jsonPath("$.data.instructions[0].parameters[0].name", is("length")))
			.andExpect(jsonPath("$.data.instructions[0].parameters[0].value", is("2")))
			.andExpect(jsonPath("$.data.instructions[0].resultParameters.foo", is("bar")))
			.andExpect(jsonPath("$.data.response", is("Completed")))
			;
		// @formatter:on
	}

	@Test
	public void preview_sameNode() throws Exception {
		// GIVEN
		final String path = previewPath(endpointInput(SAME_NODE_REQUEST_XSLT));

		// WHEN
		// @formatter:off
		perform(POST, path, """
				{"contentType":"application/json", "data":"{}", "instructionResults":[
					{"nodeId":123, "state":"Completed", "resultParameters":{"bar":1}},
					{"state":"Declined", "resultParameters":{"bar":2}}
				]}
				""")

		// THEN
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.message").doesNotExist())
			.andExpect(jsonPath("$.data.instructions[*].topic", contains("A", "B")))
			.andExpect(jsonPath("$.data.instructions[*].nodeId", contains(123, 123)))
			.andExpect(jsonPath("$.data.instructions[*].parameters[*].value", contains("1", "2")))
			.andExpect(jsonPath("$.data.instructions[*].state", contains("Completed", "Declined")))
			.andExpect(jsonPath("$.data.instructions[*].resultParameters.bar", contains(1, 2)))
			.andExpect(jsonPath("$.data.response", is("Completed Declined")))
			;
		// @formatter:on
	}

	@Test
	public void preview_noResultForFirst() throws Exception {
		// GIVEN
		final String path = previewPath(endpointInput(SAME_NODE_REQUEST_XSLT));

		// THEN
		for ( String none : List.of("null", "{}") ) {
			// @formatter:off
			perform(POST, path, """
					{"contentType":"application/json", "data":"{}", "instructionResults":[
						%s, {"state":"Completed"}
					]}
					""".formatted(none))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.message").doesNotExist())
				.andExpect(jsonPath("$.data.instructions[*].state", contains("Unknown", "Completed")))
				;
			// @formatter:on
		}
	}

	@Test
	public void preview_resultForOtherNode() throws Exception {
		// GIVEN
		final String path = previewPath(endpointInput(SAME_NODE_REQUEST_XSLT));

		// WHEN
		// @formatter:off
		perform(POST, path, Map.of("contentType", "application/json", "data", "{}",
				"instructionResults", List.of(completed(123), completed(124))))

		// THEN
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.message", is(
					"instructionResults[1] is for node 124, but instructions[1] is for node 123.")))
			.andExpect(jsonPath("$.data.instructions[*].topic", contains("A", "B")))
			.andExpect(jsonPath("$.data.instructions[*].state", contains("Unknown", "Unknown")))
			.andExpect(jsonPath("$.data.response").doesNotExist())
			;
		// @formatter:on
	}

	@Test
	public void preview_required() throws Exception {
		// GIVEN
		final String path = previewPath();

		// WHEN
		// @formatter:off
		perform(POST, path, Map.of())

		// THEN
			.andExpect(status().isUnprocessableContent())
			.andExpect(jsonPath("$.code", is("VAL.00004")))
			.andExpect(jsonPath("$.errors[*].location", containsInAnyOrder("contentType", "data")))
			.andExpect(jsonPath("$.errors[*].message", containsInAnyOrder(
					"The content type of the data to preview is required.",
					"The data to preview is required.")))
			;
		// @formatter:on
	}

	@Test
	public void preview_dataRequired() throws Exception {
		// GIVEN
		final String path = previewPath();

		// WHEN
		// @formatter:off
		perform(POST, path, Map.of("contentType", "application/json"))

		// THEN
			.andExpect(status().isUnprocessableContent())
			.andExpect(jsonPath("$.code", is("VAL.00004")))
			.andExpect(jsonPath("$.errors[*].location", contains("data")))
			.andExpect(jsonPath("$.message", is("The data to preview is required.")))
			;
		// @formatter:on
	}

	private @Nullable String savedPassword(Number credentialId) {
		return jdbcTemplate.queryForObject("SELECT password FROM solardin.inin_credential WHERE id = ?",
				String.class, credentialId);
	}

	private static void thenPasswordRequired(ResultActions result) throws Exception {
		// @formatter:off
		result
			.andExpect(status().isUnprocessableContent())
			.andExpect(jsonPath("$.success", is(false)))
			.andExpect(jsonPath("$.message", is("The Credential password is required.")))
			;
		// @formatter:on
	}

	private static void thenPasswordOnlyWhitespace(ResultActions result) throws Exception {
		// @formatter:off
		result
			.andExpect(status().isUnprocessableContent())
			.andExpect(jsonPath("$.code", is("VAL.00004")))
			.andExpect(jsonPath("$.errors[*].location", contains("password")))
			.andExpect(jsonPath("$.message",
					is("The Credential password must not be only white space.")))
			;
		// @formatter:on
	}

	@Test
	public void createCredential_noPassword() throws Exception {
		thenPasswordRequired(perform(POST, CREDENTIALS_PATH, Map.of("username", "a")));
		thenPasswordRequired(perform(POST, CREDENTIALS_PATH, Map.of("username", "a", "password", "")));
	}

	@Test
	public void saveCredential_passwordOnlyWhitespace() throws Exception {
		// GIVEN
		final Map<String, Object> input = new HashMap<>(Map.of("username", "a", "password", "b"));
		final Number id = create(CREDENTIALS_PATH, input, "credentialId");
		final String password = savedPassword(id);

		// WHEN
		input.put("password", " ");
		thenPasswordOnlyWhitespace(perform(PUT, CREDENTIALS_PATH + "/" + id, input));
		thenPasswordOnlyWhitespace(
				perform(POST, CREDENTIALS_PATH, Map.of("username", "c", "password", " ")));

		// THEN
		// @formatter:off
		then(savedPassword(id))
			.as("Password not changed")
			.isEqualTo(password)
			;
		// @formatter:on
	}

	@Test
	public void updateCredential_noPassword() throws Exception {
		// GIVEN
		final Map<String, Object> input = new HashMap<>(Map.of("username", "a", "password", "b"));
		final Number id = create(CREDENTIALS_PATH, input, "credentialId");
		final String path = CREDENTIALS_PATH + "/" + id;
		final String password = savedPassword(id);

		// WHEN
		input.put("username", "a2");
		input.remove("password");
		perform(PUT, path, input).andExpect(status().isOk())
				.andExpect(jsonPath("$.data.username", is("a2")));
		final String passwordAfterMissing = savedPassword(id);

		input.put("password", "");
		perform(PUT, path, input).andExpect(status().isOk());
		final String passwordAfterEmpty = savedPassword(id);

		input.put("password", "c");
		perform(PUT, path, input).andExpect(status().isOk());
		final String passwordAfterChange = savedPassword(id);

		// THEN
		// @formatter:off
		then(password)
			.as("Password saved")
			.isNotNull()
			.as("Saved password kept if not provided")
			.isEqualTo(passwordAfterMissing)
			.as("Saved password kept if empty")
			.isEqualTo(passwordAfterEmpty)
			.as("New password replaces the saved one")
			.isNotEqualTo(passwordAfterChange)
			;
		// @formatter:on
	}

	@Test
	public void updateCredential_noPassword_unknown() throws Exception {
		thenUnknownObject(perform(PUT, CREDENTIALS_PATH + "/" + randomLong(), Map.of("username", "a")));
	}

	@Test
	public void updateCredential_oauth() throws Exception {
		// GIVEN
		final Map<String, Object> input = new HashMap<>(Map.of("username", "a", "password", "b"));
		final Number id = create(CREDENTIALS_PATH, input, "credentialId");
		final String path = CREDENTIALS_PATH + "/" + id;

		// WHEN
		input.remove("password");
		input.put("oauth", true);
		perform(PUT, path, input).andExpect(status().isOk())
				.andExpect(jsonPath("$.data.oauth", is(true)));

		// THEN
		// @formatter:off
		then(savedPassword(id))
			.as("Saved password removed, as OAuth does not use it")
			.isNull()
			;
		// @formatter:on

		// a password is required again without OAuth
		input.put("oauth", false);
		thenPasswordRequired(perform(PUT, path, input));
	}

}
