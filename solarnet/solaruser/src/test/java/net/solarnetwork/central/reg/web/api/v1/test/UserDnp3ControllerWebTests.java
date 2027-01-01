/* ==================================================================
 * UserDnp3ControllerWebTests.java - 1/01/2027 11:00:00 am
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

import static net.solarnetwork.central.reg.config.WebSecurityConfig.DNP3_AUTHORITY;
import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static net.solarnetwork.central.test.CommonTestUtils.randomString;
import static org.assertj.core.api.BDDAssertions.then;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.userdetails.User;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import net.solarnetwork.central.dnp3.config.SolarNetDnp3Configuration;
import net.solarnetwork.central.reg.web.api.v1.UserDnp3Controller;
import net.solarnetwork.central.security.AuthenticatedUser;
import net.solarnetwork.central.test.AbstractJUnit5CentralTransactionalTest;
import net.solarnetwork.central.web.WebUtils;
import net.solarnetwork.pki.bc.BCCertificateService;

/**
 * Web API level integration tests for the {@link UserDnp3Controller} class.
 *
 * @author matt
 * @version 1.0
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles(SolarNetDnp3Configuration.DNP3)
public class UserDnp3ControllerWebTests extends AbstractJUnit5CentralTransactionalTest {

	private static final String DNP3_PATH = "/api/v1/sec/user/dnp3";

	private static final String CERTS_PATH = "/trusted-issuer-certs";

	private static final String CSV_HEADER = "Node ID,Source ID,Property,DNP3 Type,Enabled,Multiplier,Offset,Decimal Scale\r\n";

	private static final String AUTH_JSON = """
			{"identifier":"CN=%s,C=NZ", "name":"%s", "enabled":true}
			""";

	private static final String MEASUREMENT_JSON = """
			{"nodeId":123, "sourceId":"/power/1", "property":"watts", "type":"AnalogInput",
			"multiplier":0.001, "scale":3, "enabled":true}
			""";

	private static final String CONTROL_JSON = """
			{"nodeId":123, "controlId":"%s", "type":"Binary", "enabled":true}
			""";

	@Autowired
	private MockMvc mvc;

	private Long userId;
	private Long serverId;

	@BeforeEach
	public void setup() {
		userId = randomLong();
		setupTestUser(userId);
		serverId = insertServer(userId);
	}

	private Long insertServer(Long userId) {
		return jdbcTemplate.queryForObject("""
				INSERT INTO solardnp3.dnp3_server (user_id, enabled, cname) VALUES (?, TRUE, 'Server')
				RETURNING id
				""", Long.class, userId);
	}

	private Authentication dnp3User(Long userId) {
		var user = new User("test" + userId + "@localhost", "password",
				AuthorityUtils.createAuthorityList("ROLE_USER", DNP3_AUTHORITY));
		var principal = new AuthenticatedUser(user, userId, "Test", false);
		return new UsernamePasswordAuthenticationToken(principal, "password",
				principal.getAuthorities());
	}

	private URI uri(String path) {
		return URI.create(DNP3_PATH + path.replace("$server", serverId.toString()));
	}

	private ResultActions performRequest(HttpMethod method, String path, @Nullable String json)
			throws Exception {
		final var req = request(method, uri(path)).accept(MediaType.APPLICATION_JSON).with(csrf())
				.with(authentication(dnp3User(userId)));
		if ( json != null ) {
			req.contentType(MediaType.APPLICATION_JSON).content(json);
		}
		return mvc.perform(req);
	}

	private ResultActions performGet(String path, @Nullable String accept) throws Exception {
		final var req = request(HttpMethod.GET, uri(path)).with(authentication(dnp3User(userId)));
		if ( accept != null ) {
			req.header(HttpHeaders.ACCEPT, accept);
		}
		return mvc.perform(req);
	}

	private ResultActions performUpload(String path, String data) throws Exception {
		return mvc.perform(multipart(uri(path))
				.file(new MockMultipartFile("file", "file.txt", "text/plain",
						data.getBytes(StandardCharsets.UTF_8)))
				.accept(MediaType.APPLICATION_JSON).with(csrf()).with(authentication(dnp3User(userId))));
	}

	private static String pemCertificate(String subjectDn) {
		try {
			final KeyPairGenerator keyGen = KeyPairGenerator.getInstance("RSA");
			keyGen.initialize(2048);
			final KeyPair key = keyGen.generateKeyPair();
			final var cert = new BCCertificateService().generateCertificationAuthorityCertificate(
					subjectDn, key.getPublic(), key.getPrivate());
			return "-----BEGIN CERTIFICATE-----\n"
					+ Base64.getMimeEncoder(64, new byte[] { '\n' }).encodeToString(cert.getEncoded())
					+ "\n-----END CERTIFICATE-----\n";
		} catch ( NoSuchAlgorithmException | java.security.cert.CertificateEncodingException e ) {
			throw new IllegalStateException(e);
		}
	}

	@Test
	public void saveAuth_several() throws Exception {
		// GIVEN
		performRequest(HttpMethod.POST, "/servers/$server/auths", AUTH_JSON.formatted("aaa", "First"))
				.andExpect(status().isOk());

		// WHEN
		final ResultActions result = performRequest(HttpMethod.POST, "/servers/$server/auths",
				AUTH_JSON.formatted("zzz", "Second"));

		// THEN
		result.andExpect(status().isOk()).andExpect(jsonPath("$.data.identifier", is("CN=zzz,C=NZ")))
				.andExpect(jsonPath("$.data.name", is("Second")));
	}

	/**
	 * Requests can have a name in any form, and responses have that of a
	 * certificate.
	 */
	@Test
	public void auth_identifierForm() throws Exception {
		// GIVEN
		final String other = "cn=aaa%2C%20C%3DNZ";
		final String otherJson = "cn=aaa, C=NZ";

		// WHEN
		final ResultActions save = performRequest(HttpMethod.POST, "/servers/$server/auths",
				"{\"identifier\":\"%s\", \"name\":\"Test\", \"enabled\":true}".formatted(otherJson));
		final ResultActions view = performRequest(HttpMethod.GET,
				"/servers/$server/auths?identifier=" + other, null);
		final ResultActions enable = performRequest(HttpMethod.POST, "/servers/auths/enabled/false",
				"{\"identifiers\":[\"%s\"]}".formatted(otherJson));
		final long disabled = disabledCount();
		final ResultActions delete = performRequest(HttpMethod.DELETE,
				"/servers/$server/auths?identifier=" + other, null);

		// THEN
		save.andExpect(status().isOk()).andExpect(jsonPath("$.data.identifier", is("CN=aaa,C=NZ")));
		view.andExpect(status().isOk()).andExpect(jsonPath("$.data.identifier", is("CN=aaa,C=NZ")));
		enable.andExpect(status().isOk());
		then(disabled).as("Authorization disabled").isOne();
		delete.andExpect(status().isOk());
		performRequest(HttpMethod.GET, "/servers/auths", null)
				.andExpect(jsonPath("$.data.totalResults", is(0)));
	}

	/**
	 * The server of the test is enabled, which does not matter for the list.
	 */
	@Test
	public void listAuths_disabled() throws Exception {
		// GIVEN
		performRequest(HttpMethod.POST, "/servers/$server/auths", AUTH_JSON.formatted("aaa", "On"))
				.andExpect(status().isOk());
		performRequest(HttpMethod.POST, "/servers/$server/auths",
				AUTH_JSON.formatted("bbb", "Off").replace("true", "false")).andExpect(status().isOk());

		// WHEN
		final ResultActions result = performRequest(HttpMethod.GET, "/servers/auths?enabled=false",
				null);

		// THEN
		result.andExpect(status().isOk()).andExpect(jsonPath("$.data.results[*].name", contains("Off")));
	}

	@Test
	public void certificate_subjectDnForm() throws Exception {
		// GIVEN
		performUpload(CERTS_PATH, pemCertificate("CN=Test CA, O=Test Org")).andExpect(status().isOk());

		// WHEN
		final ResultActions update = performRequest(HttpMethod.POST, CERTS_PATH,
				"{\"subjectDn\":\"cn=Test CA, o=Test Org\",\"enabled\":false}");
		final ResultActions list = performRequest(HttpMethod.GET,
				CERTS_PATH + "?subjectDn=CN=Test%20CA%2C%20O%3DTest%20Org", null);

		// THEN
		update.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.subjectDn", is("CN=Test CA,O=Test Org")))
				.andExpect(jsonPath("$.data.enabled", is(false)));
		list.andExpect(status().isOk()).andExpect(jsonPath("$.data.totalResults", is(1)));
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|',
			textBlock = """
					POST   | /servers/$server/auths                       | {"identifier":"example.com","name":"Test"}
					GET    | /servers/$server/auths?identifier=example.com |
					DELETE | /servers/$server/auths?identifier=example.com |
					GET    | /servers/auths?identifier=example.com         |
					POST   | /servers/auths/enabled/false                  | {"identifier":"example.com"}
					POST   | /trusted-issuer-certs                         | {"subjectDn":"example.com","enabled":true}
					GET    | /trusted-issuer-certs?subjectDn=example.com   |
					DELETE | /trusted-issuer-certs?subjectDn=example.com   |
					POST   | /trusted-issuer-certs/enabled/false           | {"subjectDns":["example.com"]}
					""")
	public void notDistinguishedName(String method, String path, @Nullable String json)
			throws Exception {
		// WHEN
		final ResultActions result = performRequest(HttpMethod.valueOf(method), path, json);

		// THEN
		result.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.message", containsString("distinguished name")))
				.andExpect(jsonPath("$.message", containsString("example.com")));
	}

	@Test
	public void saveAuth_changeName() throws Exception {
		// GIVEN
		performRequest(HttpMethod.POST, "/servers/$server/auths", AUTH_JSON.formatted("aaa", "Before"))
				.andExpect(status().isOk());

		// WHEN
		final ResultActions result = performRequest(HttpMethod.POST, "/servers/$server/auths",
				AUTH_JSON.formatted("aaa", "After"));

		// THEN
		result.andExpect(status().isOk()).andExpect(jsonPath("$.data.name", is("After")));
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', textBlock = """
			sourceId=switch/2            | switch/2
			sourceIds=switch/1,switch/3  | switch/1,switch/3
			controlId=switch/2           | switch/2
			controlIds=switch/1,switch/3 | switch/1,switch/3
			""")
	public void listControls_controlIds(String query, String expected) throws Exception {
		// GIVEN
		for ( int i = 1; i <= 3; i++ ) {
			performRequest(HttpMethod.PUT, "/servers/$server/controls/" + i,
					CONTROL_JSON.formatted("switch/" + i)).andExpect(status().isOk());
		}

		// WHEN
		final ResultActions result = performRequest(HttpMethod.GET, "/servers/controls?" + query, null);

		// THEN
		result.andExpect(status().isOk()).andExpect(
				jsonPath("$.data.results[*].controlId", contains((Object[]) expected.split(","))));
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', textBlock = """
			{"sourceId":"switch/2"}                                 | switch/2
			{"sourceIds":["switch/1","switch/3"]}                   | switch/1,switch/3
			{"controlId":"switch/2"}                                | switch/2
			{"controlIds":["switch/1","switch/3"]}                  | switch/1,switch/3
			{"controlId":"switch/1","controlIds":["switch/3"]}      | switch/1,switch/3
			{"controlId":"switch/1","index":1,"enabled":true}       | switch/1
			{"indexes":[1,2],"nodeId":123,"serverId":$server}       | switch/1,switch/2
			{}                                                      | switch/1,switch/2,switch/3
			""")
	public void updateControlsEnabled(String json, String expected) throws Exception {
		// GIVEN
		insertControls();

		// WHEN
		final ResultActions result = performRequest(HttpMethod.POST, "/servers/controls/enabled/false",
				json.replace("$server", serverId.toString()));

		// THEN
		result.andExpect(status().isOk());
		performRequest(HttpMethod.GET, "/servers/controls?enabled=false", null).andExpect(
				jsonPath("$.data.results[*].controlId", contains((Object[]) expected.split(","))));
	}

	/** Without a request body everything is updated. */
	@Test
	public void updateControlsEnabled_noBody() throws Exception {
		// GIVEN
		insertControls();

		// WHEN
		final ResultActions result = mvc
				.perform(request(HttpMethod.POST, uri("/servers/controls/enabled/false"))
						.contentType(MediaType.APPLICATION_JSON).with(csrf())
						.with(authentication(dnp3User(userId))));

		// THEN
		result.andExpect(status().isOk());
		then(disabledCount()).as("All controls disabled").isEqualTo(3);
	}

	/** Insert three controls, which are enabled like the server of the test. */
	private void insertControls() throws Exception {
		for ( int i = 1; i <= 3; i++ ) {
			performRequest(HttpMethod.PUT, "/servers/$server/controls/" + i,
					CONTROL_JSON.formatted("switch/" + i)).andExpect(status().isOk());
		}
	}

	/** Count everything of the test user that is disabled. */
	private long disabledCount() {
		return jdbcTemplate.queryForObject("""
				SELECT (SELECT COUNT(*) FROM solardnp3.dnp3_ca_cert WHERE user_id = ? AND NOT enabled)
					+ (SELECT COUNT(*) FROM solardnp3.dnp3_server WHERE user_id = ? AND NOT enabled)
					+ (SELECT COUNT(*) FROM solardnp3.dnp3_server_auth WHERE user_id = ? AND NOT enabled)
					+ (SELECT COUNT(*) FROM solardnp3.dnp3_server_meas WHERE user_id = ? AND NOT enabled)
					+ (SELECT COUNT(*) FROM solardnp3.dnp3_server_ctrl WHERE user_id = ? AND NOT enabled)
				""", Long.class, userId, userId, userId, userId, userId);
	}

	/** A wrong criterion must not enable or disable everything. */
	@ParameterizedTest
	@CsvSource(delimiter = '|', textBlock = """
			/trusted-issuer-certs | {"subjectDN":"CN=Test"}                 | subjectDN
			/trusted-issuer-certs | {"serverId":1}                          | serverId
			/trusted-issuer-certs | {"subjectDns":[]}                       | subjectDns
			/trusted-issuer-certs | {"subjectDn":null}                      | subjectDn
			/servers              | {"serverID":1}                          | serverID
			/servers              | {"index":1}                             | index
			/servers              | {"identifier":"CN=Test"}                | identifier
			/servers              | {"serverId":1,"foo":null}               | foo
			/servers              | {"serverIds":[]}                        | serverIds
			/servers              | {"serverId":null}                       | serverId
			/servers              | {"enabled":null}                        | enabled
			/servers              | {"serverIds":[null]}                    | serverIds
			/servers              | {"serverIds":[1,null]}                  | serverIds
			/servers/auths        | {"index":1}                             | index
			/servers/auths        | {"name":"Test"}                         | name
			/servers/auths        | {"identifiers":[]}                      | identifiers
			/servers/auths        | {"serverIds":null}                      | serverIds
			/servers/measurements | {"controlId":"switch/1"}                | controlId
			/servers/measurements | {"identifier":"CN=Test"}                | identifier
			/servers/measurements | {"nodeIds":[]}                          | nodeIds
			/servers/measurements | {"sourceIds":[],"serverId":1}           | sourceIds
			/servers/controls     | {"controlID":"switch/1"}                | controlID
			/servers/controls     | {"identifier":"CN=Test"}                | identifier
			/servers/controls     | {"controlIds":[]}                       | controlIds
			/servers/controls     | {"indexes":[]}                          | indexes
			/servers/controls     | {"controlId":null}                      | controlId
			""")
	public void updateEnabled_wrongCriterion(String path, String json, String expected)
			throws Exception {
		// GIVEN
		performUpload(CERTS_PATH, pemCertificate("CN=Test CA, O=Test Org")).andExpect(status().isOk());
		performRequest(HttpMethod.POST, "/servers/$server/auths", AUTH_JSON.formatted("aaa", "Test"))
				.andExpect(status().isOk());
		performRequest(HttpMethod.PUT, "/servers/$server/measurements/0", MEASUREMENT_JSON)
				.andExpect(status().isOk());
		insertControls();

		// WHEN
		final ResultActions result = performRequest(HttpMethod.POST, path + "/enabled/false", json);

		// THEN
		result.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.message", containsString(expected)));
		then(disabledCount()).as("Nothing disabled").isZero();
	}

	@ParameterizedTest
	@ValueSource(strings = { "999999999", "$other" })
	public void unknownServer_denied(String id) throws Exception {
		// GIVEN
		final Long otherUserId = randomLong();
		setupTestUser(otherUserId);
		final String server = "/servers/" + id.replace("$other", insertServer(otherUserId).toString());

		// THEN
		for ( ResultActions result : new ResultActions[] { performRequest(HttpMethod.GET, server, null),
				performRequest(HttpMethod.PUT, server, "{\"name\":\"Test\"}"),
				performRequest(HttpMethod.POST, server + "/auths", AUTH_JSON.formatted("aaa", "Test")),
				performRequest(HttpMethod.PUT, server + "/measurements/0", MEASUREMENT_JSON),
				performRequest(HttpMethod.PUT, server + "/controls/0",
						CONTROL_JSON.formatted("switch/1")),
				performUpload(server + "/csv", CSV_HEADER),
				performUpload(server + "/csv", CSV_HEADER + "123,/power/1,watts,AnalogInput,TRUE\n"),
				performGet(server + "/csv", null) } ) {
			result.andExpect(status().isForbidden())
					.andExpect(jsonPath("$.message", is("UNKNOWN_OBJECT")))
					.andExpect(header().doesNotExist(HttpHeaders.CONTENT_DISPOSITION));
		}
	}

	@Test
	public void updateCertificate_unknown() throws Exception {
		// WHEN
		final ResultActions result = performRequest(HttpMethod.POST, CERTS_PATH,
				"{\"subjectDn\":\"CN=Unknown\",\"enabled\":true}");

		// THEN
		result.andExpect(status().isForbidden()).andExpect(jsonPath("$.message", is("UNKNOWN_OBJECT")));
	}

	@Test
	public void importCertificates_again() throws Exception {
		// GIVEN
		final String pem = pemCertificate("CN=Test CA, O=Test Org");
		performUpload(CERTS_PATH, pem).andExpect(status().isOk());
		jdbcTemplate.update("""
				UPDATE solardnp3.dnp3_ca_cert SET created = '2026-01-02 03:04:05Z', enabled = FALSE
				WHERE user_id = ?
				""", userId);

		// WHEN
		final ResultActions result = performUpload(CERTS_PATH, pem);

		// THEN
		result.andExpect(status().isOk())
				.andExpect(jsonPath("$.data[*].subjectDn", contains("CN=Test CA,O=Test Org")))
				.andExpect(jsonPath("$.data[0].created", is("2026-01-02 03:04:05Z")))
				.andExpect(jsonPath("$.data[0].enabled", is(true)));
	}

	@ParameterizedTest
	@ValueSource(strings = { "not a certificate",
			"-----BEGIN CERTIFICATE-----\nMIID\n-----END CERTIFICATE-----\n",
			"-----BEGIN PRIVATE KEY-----\nMIID\n-----END PRIVATE KEY-----\n" })
	public void importCertificates_notValid(String data) throws Exception {
		// WHEN
		final ResultActions result = performUpload(CERTS_PATH, data);

		// THEN
		result.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.message", containsString("PEM")));
	}

	@Test
	public void saveControl_notValid() throws Exception {
		// WHEN
		final ResultActions result = performRequest(HttpMethod.PUT, "/servers/$server/controls/0",
				"{\"controlId\":\"%s\"}".formatted("x".repeat(65)));

		// THEN
		result.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.errors[*].location",
						containsInAnyOrder("nodeId", "type", "controlId")))
				.andExpect(jsonPath("$.errors[*].message", hasItem(
						"The Server Control control ID must be no more than 64 characters long.")));
	}

	/** The DNP3 library cannot set the value of a frozen counter. */
	@Test
	public void saveMeasurement_frozenCounter() throws Exception {
		// WHEN
		final ResultActions result = performRequest(HttpMethod.PUT, "/servers/$server/measurements/0",
				MEASUREMENT_JSON.replace("AnalogInput", "FrozenCounter"));

		// THEN
		result.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.message", is("The 'type' value is not valid.")));
	}

	/** The source ID is another name of the control ID. */
	@Test
	public void saveControl_sourceId() throws Exception {
		// WHEN
		final ResultActions result = performRequest(HttpMethod.PUT, "/servers/$server/controls/0",
				CONTROL_JSON.formatted("switch/1").replace("controlId", "sourceId"));

		// THEN
		result.andExpect(status().isOk()).andExpect(jsonPath("$.data.controlId", is("switch/1")))
				.andExpect(jsonPath("$.data.sourceId").doesNotExist());
	}

	@ParameterizedTest
	@CsvSource(nullValues = "-", delimiter = '|',
			textBlock = """
					-        | text/csv
					*/*      | text/csv
					text/csv | text/csv
					application/vnd.openxmlformats-officedocument.spreadsheetml.sheet | application/vnd.openxmlformats-officedocument.spreadsheetml.sheet
					""")
	public void csvExample(@Nullable String accept, String expectedType) throws Exception {
		// WHEN
		final ResultActions result = performGet("/servers/csv-example", accept);

		// THEN
		result.andExpect(status().isOk()).andExpect(content().contentType(expectedType))
				.andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, startsWith("attachment; ")));
	}

	@Test
	public void csvExport() throws Exception {
		// GIVEN
		performRequest(HttpMethod.PUT, "/servers/$server/measurements/0",
				MEASUREMENT_JSON.replace("/power/1", "/énergie/1")).andExpect(status().isOk());
		performRequest(HttpMethod.PUT, "/servers/$server/controls/0", CONTROL_JSON.formatted("switch/1"))
				.andExpect(status().isOk());

		// WHEN
		final ResultActions result = performGet("/servers/$server/csv", null);

		// THEN
		final byte[] body = result.andExpect(status().isOk())
				.andExpect(content().contentType(
						new MediaType(WebUtils.TEXT_CSV_MEDIA_TYPE, StandardCharsets.UTF_8)))
				.andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION,
						"attachment; filename=\"solarnet-dnp3-server-%d.csv\"".formatted(serverId)))
				.andReturn().getResponse().getContentAsByteArray();
		then(new String(body, StandardCharsets.UTF_8)).as("Data points exported").isEqualTo(CSV_HEADER
				+ "123,/énergie/1,watts,AnalogInput,true,0.001,,3\r\n123,switch/1,,ControlBinary,true,,,\r\n");
	}

	/** An export that fails must not look like a server without data points. */
	@Test
	public void csvExport_queryFails() throws Exception {
		// GIVEN
		jdbcTemplate.execute("ALTER TABLE solardnp3.dnp3_server_ctrl RENAME TO dnp3_server_ctrl_gone");

		// WHEN
		final ResultActions result = performGet("/servers/$server/csv", "text/csv");

		// THEN
		result.andExpect(status().is5xxServerError())
				.andExpect(header().doesNotExist(HttpHeaders.CONTENT_DISPOSITION))
				.andExpect(content().string(not("")));
	}

	@Test
	public void csvImport() throws Exception {
		// WHEN
		final ResultActions result = performUpload("/servers/$server/csv", CSV_HEADER
				+ "123,/power/1,watts,AnalogInput,TRUE,0.001,,3\n234,switch/1,,ControlBinary,TRUE,,,\n");

		// THEN
		result.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.measurementConfigs[*].sourceId", contains("/power/1")))
				.andExpect(jsonPath("$.data.controlConfigs[*].controlId", contains("switch/1")));
	}

	/** Excel saves CSV files with semicolons in many countries. */
	@Test
	public void csvImport_semicolons() throws Exception {
		// GIVEN
		performRequest(HttpMethod.PUT, "/servers/$server/controls/0", CONTROL_JSON.formatted("switch/1"))
				.andExpect(status().isOk());

		// WHEN
		final ResultActions result = performUpload("/servers/$server/csv",
				(CSV_HEADER + "123,/power/1,watts,AnalogInput,TRUE,0.001,,3\n").replace(',', ';'));

		// THEN
		result.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.message", containsString("commas")));
		performRequest(HttpMethod.GET, "/servers/$server/controls/0", null).andExpect(status().isOk());
	}

	@Test
	public void csvImport_emptyFile() throws Exception {
		// GIVEN
		performRequest(HttpMethod.PUT, "/servers/$server/controls/0", CONTROL_JSON.formatted("switch/1"))
				.andExpect(status().isOk());

		// WHEN
		final ResultActions result = performUpload("/servers/$server/csv", "");

		// THEN
		result.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.message", containsString("empty")));
		performRequest(HttpMethod.GET, "/servers/$server/controls/0", null).andExpect(status().isOk());
	}

	@Test
	public void csvImport_notValid() throws Exception {
		// WHEN
		final ResultActions result = performUpload("/servers/$server/csv",
				CSV_HEADER + "234,%s,,ControlBinary,TRUE,,,\n".formatted("x".repeat(65)));

		// THEN
		result.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.errors[*].location", contains("controlConfigs[0].controlId")))
				.andExpect(jsonPath("$.errors[*].message", contains(
						"The Server Control control ID must be no more than 64 characters long.")));
	}

	@Test
	public void createServer_location() throws Exception {
		// WHEN
		final ResultActions result = performRequest(HttpMethod.POST, "/servers",
				"{\"name\":\"%s\",\"enabled\":true}".formatted(randomString()));

		// THEN
		result.andExpect(status().isCreated()).andExpect(
				header().string(HttpHeaders.LOCATION, containsString(DNP3_PATH + "/servers/")));
	}

}
