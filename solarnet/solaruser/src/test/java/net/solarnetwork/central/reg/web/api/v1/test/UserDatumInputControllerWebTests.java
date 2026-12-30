/* ==================================================================
 * UserDatumInputControllerWebTests.java - 30/12/2026 1:10:00 pm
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

import static java.nio.charset.StandardCharsets.UTF_8;
import static net.solarnetwork.central.reg.config.WebSecurityConfig.DATUM_INPUT_AUTHORITY;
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
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.zip.GZIPOutputStream;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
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
import com.jayway.jsonpath.JsonPath;
import net.solarnetwork.central.din.config.SolarNetDatumInputConfiguration;
import net.solarnetwork.central.reg.web.api.v1.UserDatumInputController;
import net.solarnetwork.central.security.AuthenticatedUser;
import net.solarnetwork.central.test.AbstractJUnit5CentralTransactionalTest;

/**
 * Web API level integration tests for the {@link UserDatumInputController}
 * class.
 *
 * @author matt
 * @version 1.0
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles(SolarNetDatumInputConfiguration.DATUM_INPUT)
public class UserDatumInputControllerWebTests extends AbstractJUnit5CentralTransactionalTest {

	private static final String BASE_PATH = "/api/v1/sec/user/din";
	private static final String CREDENTIALS_PATH = BASE_PATH + "/credentials";
	private static final String TRANSFORMS_PATH = BASE_PATH + "/transforms";
	private static final String ENDPOINTS_PATH = BASE_PATH + "/endpoints";

	/** A stylesheet that gives one datum with a fixed node and source ID. */
	private static final String XSLT = """
			<xsl:stylesheet version="3.0" xmlns:xsl="http://www.w3.org/1999/XSL/Transform">
				<xsl:output method="text"/>
				<xsl:param name="input-json"/>
				<xsl:param name="foo"/>
				<xsl:template match="/">
					<xsl:text>{"created":"2026-12-30T00:00:00Z","nodeId":123,"sourceId":"test","i":{</xsl:text>
					<xsl:text>"length":</xsl:text><xsl:value-of select="string-length($input-json)"/>
					<xsl:text>,"foo":</xsl:text><xsl:value-of select="string-length($foo)"/>
					<xsl:text>}}</xsl:text>
				</xsl:template>
			</xsl:stylesheet>
			""";

	@Autowired
	private MockMvc mvc;

	@Value("${app.din.max-datum-input-length}")
	private int maxDatumInputLength;

	private Long userId;
	private Authentication user;

	@BeforeEach
	public void setup() {
		userId = randomLong();
		user = datumInputUser(userId);
	}

	private Authentication datumInputUser(Long userId) {
		final String email = randomString() + "@localhost";
		setupTestUser(userId, email);
		var principal = new AuthenticatedUser(
				new User(email, "password",
						AuthorityUtils.createAuthorityList("ROLE_USER", DATUM_INPUT_AUTHORITY)),
				userId, "Tester", false);
		return new UsernamePasswordAuthenticationToken(principal, "password",
				principal.getAuthorities());
	}

	private ResultActions perform(HttpMethod method, String path, @Nullable Object body)
			throws Exception {
		return perform(user, method, path, body);
	}

	private ResultActions perform(Authentication user, HttpMethod method, String path,
			@Nullable Object body) throws Exception {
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

	private Number createTransform() throws Exception {
		return create(TRANSFORMS_PATH,
				Map.of("name", "Test", "serviceIdentifier",
						"net.solarnetwork.central.din.XsltTransformService", "serviceProperties",
						Map.of("xslt", XSLT)),
				"transformId");
	}

	private Map<String, Object> endpointInput() throws Exception {
		return new HashMap<>(Map.of("name", "Test", "transformId", createTransform()));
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
		return jdbcTemplate.queryForObject("SELECT COUNT(*) FROM solardin.din_endpoint", Integer.class);
	}

	@Test
	public void updateEndpoint() throws Exception {
		// GIVEN
		final Map<String, Object> input = endpointInput();
		final String id = create(ENDPOINTS_PATH, input, "endpointId");
		input.put("name", "Changed");

		// WHEN
		// @formatter:off
		perform(PUT, ENDPOINTS_PATH + "/" + id, input)

		// THEN
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.endpointId", is(id)))
			.andExpect(jsonPath("$.data.name", is("Changed")))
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
		final Map<String, Object> input = endpointInput();
		final String id = create(ENDPOINTS_PATH, input, "endpointId");

		user = datumInputUser(randomLong());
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
	public void updateCredential_expiresFromResponse() throws Exception {
		// GIVEN
		final Map<String, Object> input = new HashMap<>(
				Map.of("username", "a", "password", "b", "expires", "2027-12-31T10:30:00Z"));
		final Number id = create(CREDENTIALS_PATH, input, "credentialId");
		final String path = CREDENTIALS_PATH + "/" + id;
		final String expires = JsonPath.read(
				perform(GET, path, null).andReturn().getResponse().getContentAsString(),
				"$.data.expires");
		input.put("expires", expires);

		// WHEN
		// @formatter:off
		perform(PUT, path, input)

		// THEN
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.expires", is("2027-12-31 10:30:00Z")))
			;
		// @formatter:on
	}

	@Test
	public void createCredential_expiresNotValid() throws Exception {
		// WHEN
		// @formatter:off
		perform(POST, CREDENTIALS_PATH, Map.of("username", "a", "password", "b", "expires", "soon"))

		// THEN
			.andExpect(status().isUnprocessableContent())
			.andExpect(jsonPath("$.code", is("VAL.00004")))
			.andExpect(jsonPath("$.errors[*].location", contains("expires")))
			.andExpect(jsonPath("$.message", is("The Credential expiration date is not a valid date, "
					+ "such as 2027-12-31 or 2027-12-31 10:30:00Z.")))
			;
		// @formatter:on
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

	@Test
	public void saveEndpoint_sourceId() throws Exception {
		// GIVEN
		final Map<String, Object> input = endpointInput();
		final String sourceId = "s".repeat(64);
		input.put("sourceId", sourceId);

		// WHEN
		// @formatter:off
		perform(POST, ENDPOINTS_PATH, input)

		// THEN
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.data.sourceId", is(sourceId)))
			;
		// @formatter:on
	}

	@Test
	public void saveEndpoint_sourceId_blank() throws Exception {
		// GIVEN
		final Map<String, Object> input = endpointInput();
		input.put("sourceId", "");

		// WHEN
		// @formatter:off
		perform(POST, ENDPOINTS_PATH, input)

		// THEN
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.data.sourceId").doesNotExist())
			;
		// @formatter:on
	}

	@Test
	public void saveEndpoint_sourceId_tooLong() throws Exception {
		// GIVEN
		final Map<String, Object> input = endpointInput();
		input.put("sourceId", "s".repeat(65));

		// WHEN
		// @formatter:off
		perform(POST, ENDPOINTS_PATH, input)

		// THEN
			.andExpect(status().isUnprocessableContent())
			.andExpect(jsonPath("$.code", is("VAL.00004")))
			.andExpect(jsonPath("$.errors[*].location", contains("sourceId")))
			.andExpect(jsonPath("$.message",
					is("The Endpoint source ID must be no more than 64 characters long.")))
			;
		// @formatter:on
	}

	private String previewPath(Map<String, Object> endpoint) throws Exception {
		return TRANSFORMS_PATH + "/" + endpoint.get("transformId") + "/preview/"
				+ create(ENDPOINTS_PATH, endpoint, "endpointId") + "/params";
	}

	@Test
	public void previewWithParameters() throws Exception {
		// GIVEN
		final String path = previewPath(endpointInput());

		// WHEN
		// @formatter:off
		perform(POST, path, Map.of("contentType", "application/json", "data", "{}", "parameters",
				Map.of("foo", "bar")))

		// THEN
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.message").doesNotExist())
			.andExpect(jsonPath("$.data.datum", hasSize(1)))
			.andExpect(jsonPath("$.data.datum[0].nodeId", is(123)))
			.andExpect(jsonPath("$.data.datum[0].sourceId", is("test")))
			.andExpect(jsonPath("$.data.datum[0].i.length", is(2)))
			.andExpect(jsonPath("$.data.datum[0].i.foo", is(3)))
			;
		// @formatter:on
	}

	private void thenPreviewHasNodeAndSource(String path, Integer nodeId, String sourceId)
			throws Exception {
		// @formatter:off
		perform(POST, path, Map.of("contentType", "application/json", "data", "{}", "query",
				"nodeId=101&sourceId=query%2F1"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.message").doesNotExist())
			.andExpect(jsonPath("$.data.datum[*].nodeId", contains(nodeId)))
			.andExpect(jsonPath("$.data.datum[*].sourceId", contains(sourceId)))
			;
		// @formatter:on
	}

	@Test
	public void previewWithParameters_queryNodeAndSource() throws Exception {
		thenPreviewHasNodeAndSource(previewPath(endpointInput()), 101, "query/1");
	}

	@Test
	public void previewWithParameters_queryNodeAndSource_endpointHasOwn() throws Exception {
		// GIVEN
		final Map<String, Object> input = endpointInput();
		input.put("nodeId", 102);
		input.put("sourceId", "endpoint/1");

		// THEN
		thenPreviewHasNodeAndSource(previewPath(input), 102, "endpoint/1");
	}

	@Test
	public void previewWithParameters_required() throws Exception {
		// GIVEN
		final String path = previewPath(endpointInput());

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

	@ParameterizedTest
	@ValueSource(strings = { "nodeId", "sourceId", "foo", "previous-input" })
	public void previewWithParameters_nullParameter(String name) throws Exception {
		// GIVEN
		final String path = previewPath(endpointInput());

		// WHEN
		// @formatter:off
		perform(POST, path, """
				{"contentType":"application/json", "data":"{}", "parameters":{"%s":null}}
				""".formatted(name))

		// THEN
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.message").doesNotExist())
			.andExpect(jsonPath("$.data.datum[0].nodeId", is(123)))
			.andExpect(jsonPath("$.data.datum[0].sourceId", is("test")))
			.andExpect(jsonPath("$.data.datum[0].i.foo", is(0)))
			;
		// @formatter:on
	}

	@Test
	public void listEndpoints_otherAccount() throws Exception {
		// GIVEN
		create(ENDPOINTS_PATH, endpointInput(), "endpointId");
		user = datumInputUser(randomLong());

		// WHEN
		// @formatter:off
		perform(GET, ENDPOINTS_PATH, null)

		// THEN
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.results", empty()))
			;
		// @formatter:on
	}

	private ResultActions postPreview(String path, String contentType) throws Exception {
		// @formatter:off
		return mvc.perform(request(POST, path)
				.content("{}".getBytes(UTF_8))
				.header(HttpHeaders.CONTENT_TYPE, contentType)
				.accept(MediaType.APPLICATION_JSON)
				.with(authentication(user))
				.with(csrf())
			);
		// @formatter:on
	}

	@ParameterizedTest
	@ValueSource(strings = { "application/json", "application/foo+json" })
	public void preview_contentType(String contentType) throws Exception {
		// GIVEN
		final Map<String, Object> endpoint = endpointInput();
		final String path = TRANSFORMS_PATH + "/" + endpoint.get("transformId") + "/preview";
		final String endpointId = create(ENDPOINTS_PATH, endpoint, "endpointId");

		for ( String p : new String[] { path, path + "/" + endpointId } ) {
			// WHEN
			// @formatter:off
			postPreview(p, contentType)

			// THEN
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.message").doesNotExist())
				.andExpect(jsonPath("$.data.datum[0].i.length", is(2)))
				;
			// @formatter:on
		}
	}

	@Test
	public void preview_contentTypeNotSupported() throws Exception {
		// GIVEN
		final String path = TRANSFORMS_PATH + "/" + createTransform() + "/preview";

		// WHEN
		// @formatter:off
		postPreview(path, "text/plain")

		// THEN
			.andExpect(status().isUnprocessableContent())
			.andExpect(jsonPath("$.message", startsWith("Illegal argument: Transform service "
					+ "net.solarnetwork.central.din.XsltTransformService does not support input type "
					+ "text/plain")))
			;
		// @formatter:on
	}

	@Test
	public void preview_contentTypeOfEndpoint() throws Exception {
		// GIVEN
		final Map<String, Object> endpoint = endpointInput();
		endpoint.put("requestContentType", "application/json");

		// WHEN
		// @formatter:off
		postPreview(TRANSFORMS_PATH + "/" + endpoint.get("transformId") + "/preview/"
				+ create(ENDPOINTS_PATH, endpoint, "endpointId"), "text/plain")

		// THEN
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.message").doesNotExist())
			.andExpect(jsonPath("$.data.datum[0].i.length", is(2)))
			;
		// @formatter:on
	}

	/**
	 * Get JSON data of a given length.
	 */
	private static String jsonOfLength(int length) {
		return "{\"a\":\"" + "x".repeat(length - 8) + "\"}";
	}

	private static byte[] gzip(String data) throws IOException {
		final ByteArrayOutputStream out = new ByteArrayOutputStream();
		try (GZIPOutputStream gzip = new GZIPOutputStream(out)) {
			gzip.write(data.getBytes(UTF_8));
		}
		return out.toByteArray();
	}

	/**
	 * Preview data in all the ways there are.
	 *
	 * @param data
	 *        the data to preview
	 * @return the results, by a description of the way
	 */
	private Map<String, ResultActions> previewData(String data) throws Exception {
		final Map<String, Object> endpoint = endpointInput();
		final String path = TRANSFORMS_PATH + "/" + endpoint.get("transformId") + "/preview";
		final String endpointPath = path + "/" + create(ENDPOINTS_PATH, endpoint, "endpointId");
		final Map<String, ResultActions> result = new LinkedHashMap<>(8);
		for ( String p : new String[] { path, endpointPath } ) {
			for ( boolean compress : new boolean[] { false, true } ) {
				// @formatter:off
				final MockHttpServletRequestBuilder req = request(POST, p)
						.content(compress ? gzip(data) : data.getBytes(UTF_8))
						.contentType(MediaType.APPLICATION_JSON)
						.accept(MediaType.APPLICATION_JSON)
						.with(authentication(user))
						.with(csrf())
						;
				// @formatter:on
				if ( compress ) {
					req.header(HttpHeaders.CONTENT_ENCODING, "gzip");
				}
				result.put(p + (compress ? " with gzip" : ""), mvc.perform(req));
			}
		}
		result.put(endpointPath + "/params", perform(POST, endpointPath + "/params",
				Map.of("contentType", "application/json", "data", data)));
		return result;
	}

	@Test
	public void preview_maximumLength() throws Exception {
		// GIVEN
		final int length = maxDatumInputLength - 1;

		// WHEN
		final Map<String, ResultActions> results = previewData(jsonOfLength(length));

		// THEN
		for ( ResultActions result : results.values() ) {
			// @formatter:off
			result
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.message").doesNotExist())
				.andExpect(jsonPath("$.data.datum[0].i.length", is(length)))
				;
			// @formatter:on
		}
	}

	@Test
	public void preview_tooLong() throws Exception {
		// WHEN
		final Map<String, ResultActions> results = previewData(jsonOfLength(maxDatumInputLength + 1));

		// THEN
		for ( ResultActions result : results.values() ) {
			// @formatter:off
			result
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.success", is(false)))
				.andExpect(jsonPath("$.code", is("WEB.00100")))
				.andExpect(jsonPath("$.message", is("The size of your upload request is too large; "
						+ "it must be no more than 8.2 kB.")))
				;
			// @formatter:on
		}
	}

	private @Nullable String savedPassword(Number credentialId) {
		return jdbcTemplate.queryForObject("SELECT password FROM solardin.din_credential WHERE id = ?",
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

}
