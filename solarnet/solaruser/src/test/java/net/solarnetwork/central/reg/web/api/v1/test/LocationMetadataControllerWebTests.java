/* ==================================================================
 * LocationMetadataControllerWebTests.java - 24/12/2026 2:05:31 pm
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

import static net.javacrumbs.jsonunit.assertj.JsonAssertions.JSON;
import static net.solarnetwork.central.security.SecurityTokenStatus.Active;
import static net.solarnetwork.central.security.SecurityTokenType.User;
import static net.solarnetwork.central.test.CommonDbTestUtils.insertSecurityToken;
import static net.solarnetwork.central.test.CommonDbTestUtils.insertUserRoles;
import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static net.solarnetwork.central.test.CommonTestUtils.randomString;
import static net.solarnetwork.security.AuthorizationUtils.AUTHORIZATION_DATE_HEADER_FORMATTER;
import static net.solarnetwork.security.AuthorizationUtils.SN_DATE_HEADER;
import static org.assertj.core.api.BDDAssertions.then;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.xpath;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.apache.commons.codec.digest.DigestUtils;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mail.MailMessage;
import org.springframework.mail.javamail.MimeMailMessage;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import net.solarnetwork.central.mail.mock.MockMailSender;
import net.solarnetwork.central.reg.web.api.v1.LocationMetadataController;
import net.solarnetwork.central.test.AbstractJUnit5CentralTransactionalTest;
import net.solarnetwork.security.Snws2AuthorizationBuilder;
import tools.jackson.databind.JsonNode;
import tools.jackson.dataformat.cbor.CBORMapper;

/**
 * Web API level integration tests for the {@link LocationMetadataController}
 * class.
 *
 * @author matt
 * @version 1.0
 */
@SpringBootTest
@AutoConfigureMockMvc
public class LocationMetadataControllerWebTests extends AbstractJUnit5CentralTransactionalTest {

	private static final String SEC_PATH = "/api/v1/sec/location/meta";
	private static final String PUB_PATH = "/api/v1/pub/location/meta";

	/** A source ID that a URL path can hold. */
	private static final String SOURCE_ID = "weather";

	/** A source ID that only a query parameter can hold. */
	private static final String SOURCE_ID_SLASHES = "/test/weather";

	private static final String META_JSON = """
			{"m":{"name":"Old","size":1},"t":["old"]}
			""";

	private static final String REQUEST_META_JSON = """
			{"m":{"name":"New"},"t":["new"]}
			""";

	private static final String MERGED_META_JSON = """
			{"m":{"name":"New","size":1},"t":["old","new"]}
			""";

	private static final String LOCATION_REQUEST_JSON = """
			{"sourceId":"OpenWeatherMap","features":["weather"],"location":{"name":"Wellington",\
			"country":"NZ","stateOrProvince":"Wellington","locality":"Wellington City",\
			"zone":"Pacific/Auckland"}}
			""";

	private static final String LOCATION_REQUEST_UPDATE_JSON = """
			{"sourceId":"OpenWeatherMap","features":["day"],"location":{"name":"Auckland",\
			"country":"NZ","stateOrProvince":"Auckland","locality":"Auckland City",\
			"zone":"Pacific/Auckland"}}
			""";

	private static final List<HttpMethod> WRITE_METHODS = List.of(HttpMethod.POST, HttpMethod.PUT,
			HttpMethod.DELETE);

	private record Token(String id, String secret) {
	}

	@Autowired
	private MockMvc mvc;

	@Autowired
	private MockMailSender mailSender;

	private Long userId;
	private Token token;
	private Token adminToken;
	private Long locationId;

	@BeforeEach
	public void setup() {
		setupTestLocation();
		locationId = TEST_LOC_ID;
		for ( String sourceId : List.of(SOURCE_ID, SOURCE_ID_SLASHES) ) {
			jdbcTemplate.update("""
					INSERT INTO solardatm.da_loc_datm_meta (loc_id, source_id, jdata)
					VALUES (?, ?, ?::jsonb)
					""", locationId, sourceId, META_JSON);
		}

		userId = randomLong();
		token = insertUserWithToken(userId);

		final Long adminUserId = randomLong();
		adminToken = insertUserWithToken(adminUserId);
		insertUserRoles(jdbcTemplate, adminUserId, "ROLE_LOC_META_ADMIN");
	}

	private Token insertUserWithToken(Long userId) {
		setupTestUser(userId, randomString() + "@localhost");
		final Token result = new Token(randomString(20), randomString());
		insertSecurityToken(jdbcTemplate, result.id, result.secret, userId, Active, User, null);
		return result;
	}

	private Long insertLocationRequest(Long userId, char status) {
		return jdbcTemplate.queryForObject("""
				INSERT INTO solarnet.sn_loc_req (user_id, status, jdata)
				VALUES (?, ?, ?::jsonb)
				RETURNING id
				""", Long.class, userId, String.valueOf(status), LOCATION_REQUEST_JSON);
	}

	private List<String> locationRequestData(Long id) {
		return jdbcTemplate.queryForList("SELECT jdata::text FROM solarnet.sn_loc_req WHERE id = ?",
				String.class, id);
	}

	private @Nullable Long locationRequestLocationId(Long id) {
		return jdbcTemplate.queryForObject("SELECT loc_id FROM solarnet.sn_loc_req WHERE id = ?",
				Long.class, id);
	}

	private String withLocationId(String requestJson) {
		return requestJson.replaceFirst("\\{", "{\"locationId\":" + randomLong() + ",");
	}

	private int locationRequestCount(Long userId) {
		return jdbcTemplate
				.queryForList("SELECT id FROM solarnet.sn_loc_req WHERE user_id = ?", Long.class, userId)
				.size();
	}

	/**
	 * Wait for the email that tells administrators about a new location
	 * request, and remove it.
	 *
	 * <p>
	 * The email is sent from another thread. Other test classes share the mail
	 * sender, and expect to find only their own messages in it.
	 * </p>
	 *
	 * @param requestId
	 *        the ID of the location request
	 * @return the email content, or {@code null} if it was not sent in time
	 */
	private @Nullable String takeLocationRequestAlert(Long requestId) throws Exception {
		final Instant deadline = Instant.now().plusSeconds(10);
		while ( Instant.now().isBefore(deadline) ) {
			for ( MailMessage msg : mailSender.getSent() ) {
				if ( !(msg instanceof MimeMailMessage mime) ) {
					continue;
				}
				final String content = MockMailSender.extractContent(mime.getMimeMessage().getContent());
				if ( content.contains("location request")
						&& content.matches("(?s).*Request ID:\\s+" + requestId + "\\s.*") ) {
					mailSender.getSent().remove(msg);
					return content;
				}
			}
			Thread.sleep(20);
		}
		return null;
	}

	private List<String> datumMetadata(String sourceId) {
		return jdbcTemplate.queryForList(
				"SELECT jdata::text FROM solardatm.da_loc_datm_meta WHERE loc_id = ? AND source_id = ?",
				String.class, locationId, sourceId);
	}

	private List<String> sourceIds() {
		return jdbcTemplate.queryForList(
				"SELECT source_id FROM solardatm.da_loc_datm_meta WHERE loc_id = ?", String.class,
				locationId);
	}

	private JsonNode cborResponse(ResultActions actions) throws Exception {
		return new CBORMapper().readTree(actions.andExpect(status().isOk())
				.andExpect(content().contentType(MediaType.APPLICATION_CBOR)).andReturn().getResponse()
				.getContentAsByteArray());
	}

	private ResultActions perform(HttpMethod method, String path, Map<String, String> params,
			@Nullable String body, @Nullable Token token) throws Exception {
		return perform(method, path, params, body, token, MediaType.APPLICATION_JSON);
	}

	private ResultActions perform(HttpMethod method, String path, Map<String, String> params,
			@Nullable String body, @Nullable Token token, MediaType accept) throws Exception {
		final MockHttpServletRequestBuilder req = request(method, path).accept(accept);
		params.forEach(req::queryParam);
		if ( body != null ) {
			req.content(body).contentType(MediaType.APPLICATION_JSON);
		}
		if ( token != null ) {
			final Instant now = Instant.now();
			final Snws2AuthorizationBuilder auth = new Snws2AuthorizationBuilder(token.id)
					.method(method.name()).host("localhost").path(path).useSnDate(true).date(now);
			if ( !params.isEmpty() ) {
				auth.queryParams(params);
			}
			if ( body != null ) {
				auth.contentType(MediaType.APPLICATION_JSON_VALUE + ";charset=UTF-8")
						.contentSha256(DigestUtils.sha256(body));
			}
			auth.saveSigningKey(token.secret);
			req.header(SN_DATE_HEADER, AUTHORIZATION_DATE_HEADER_FORMATTER.format(now))
					.header(HttpHeaders.AUTHORIZATION, auth.build());
		}
		return mvc.perform(req);
	}

	private ResultActions performMetadata(HttpMethod method, String path, @Nullable String sourceId,
			@Nullable Token token) throws Exception {
		return perform(method, path, (sourceId != null ? Map.of("sourceId", sourceId) : Map.of()),
				(method == HttpMethod.POST || method == HttpMethod.PUT ? REQUEST_META_JSON : null),
				token);
	}

	private void thenMetadataUnchanged(String msg, String sourceId) {
		// @formatter:off
		then(datumMetadata(sourceId))
			.as(msg)
			.singleElement()
			.asInstanceOf(JSON)
			.isEqualTo(META_JSON)
			;
		// @formatter:on
	}

	private void thenLocationRequestUnchanged(String msg, Long id) {
		// @formatter:off
		then(locationRequestData(id))
			.as(msg)
			.singleElement()
			.asInstanceOf(JSON)
			.isEqualTo(LOCATION_REQUEST_JSON)
			;
		// @formatter:on
	}

	@Test
	public void addMetadata() throws Exception {
		// WHEN
		performMetadata(HttpMethod.POST, SEC_PATH + '/' + locationId, SOURCE_ID_SLASHES, adminToken)
				.andExpect(status().isOk()).andExpect(jsonPath("$.success", is(true)));
		performMetadata(HttpMethod.POST, SEC_PATH + '/' + locationId + '/' + SOURCE_ID, null, adminToken)
				.andExpect(status().isOk()).andExpect(jsonPath("$.success", is(true)));

		// THEN
		for ( String sourceId : List.of(SOURCE_ID, SOURCE_ID_SLASHES) ) {
			// @formatter:off
			then(datumMetadata(sourceId))
				.as("Metadata of %s merged into existing", sourceId)
				.singleElement()
				.asInstanceOf(JSON)
				.isEqualTo(MERGED_META_JSON)
				;
			// @formatter:on
		}
	}

	@Test
	public void replaceMetadata() throws Exception {
		// WHEN
		performMetadata(HttpMethod.PUT, SEC_PATH + '/' + locationId, SOURCE_ID_SLASHES, adminToken)
				.andExpect(status().isOk()).andExpect(jsonPath("$.success", is(true)));
		performMetadata(HttpMethod.PUT, SEC_PATH + '/' + locationId + '/' + SOURCE_ID, null, adminToken)
				.andExpect(status().isOk()).andExpect(jsonPath("$.success", is(true)));

		// THEN
		for ( String sourceId : List.of(SOURCE_ID, SOURCE_ID_SLASHES) ) {
			// @formatter:off
			then(datumMetadata(sourceId))
				.as("Metadata of %s replaced", sourceId)
				.singleElement()
				.asInstanceOf(JSON)
				.isEqualTo(REQUEST_META_JSON)
				;
			// @formatter:on
		}
	}

	@Test
	public void deleteMetadata() throws Exception {
		// WHEN
		performMetadata(HttpMethod.DELETE, SEC_PATH + '/' + locationId, SOURCE_ID_SLASHES, adminToken)
				.andExpect(status().isOk()).andExpect(jsonPath("$.success", is(true)));
		performMetadata(HttpMethod.DELETE, SEC_PATH + '/' + locationId + '/' + SOURCE_ID, null,
				adminToken).andExpect(status().isOk()).andExpect(jsonPath("$.success", is(true)));

		// THEN
		for ( String sourceId : List.of(SOURCE_ID, SOURCE_ID_SLASHES) ) {
			// @formatter:off
			then(datumMetadata(sourceId))
				.as("Metadata of %s removed, but stream kept", sourceId)
				.singleElement()
				.isNull()
				;
			// @formatter:on
		}
	}

	@Test
	public void deleteMetadata_sourceUnknown() throws Exception {
		// WHEN
		performMetadata(HttpMethod.DELETE, SEC_PATH + '/' + locationId, "not/a/source", adminToken)
				.andExpect(status().isOk()).andExpect(jsonPath("$.success", is(true)));

		// THEN
		// @formatter:off
		then(sourceIds())
			.as("Stream not created for unknown source")
			.containsExactlyInAnyOrder(SOURCE_ID, SOURCE_ID_SLASHES)
			;
		// @formatter:on
	}

	@Test
	public void writeMetadata_sourceInvalid() throws Exception {
		for ( HttpMethod method : WRITE_METHODS ) {
			for ( String sourceId : List.of("", " ", "x".repeat(65)) ) {
				// WHEN
				// @formatter:off
				performMetadata(method, SEC_PATH + '/' + locationId, sourceId, adminToken)
					.andExpect(status().isUnprocessableContent())
					.andExpect(jsonPath("$.success", is(false)))
					.andExpect(jsonPath("$.code", is("VAL.00004")))
					.andExpect(jsonPath("$.errors[0].location", is("sourceId")))
					;
				// @formatter:on
			}
			// @formatter:off
			performMetadata(method, SEC_PATH + '/' + locationId + '/' + "x".repeat(65), null, adminToken)
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.code", is("VAL.00004")))
				.andExpect(jsonPath("$.errors[0].location", is("sourceId")))
				;
			// @formatter:on
		}

		// THEN
		// @formatter:off
		then(sourceIds())
			.as("No streams created for invalid source IDs")
			.containsExactlyInAnyOrder(SOURCE_ID, SOURCE_ID_SLASHES)
			;
		// @formatter:on
	}

	@Test
	public void writeMetadata_sourceMissing() throws Exception {
		for ( HttpMethod method : WRITE_METHODS ) {
			// @formatter:off
			performMetadata(method, SEC_PATH + '/' + locationId, null, adminToken)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.success", is(false)))
				.andExpect(jsonPath("$.code", is("VAL.00008")))
				;
			// @formatter:on
		}
	}

	@Test
	public void writeMetadata_notAdmin() throws Exception {
		for ( HttpMethod method : WRITE_METHODS ) {
			// WHEN
			performMetadata(method, SEC_PATH + '/' + locationId, SOURCE_ID, token)
					.andExpect(status().isForbidden());

			// THEN
			thenMetadataUnchanged(method + " without the admin role refused", SOURCE_ID);
		}
	}

	@Test
	public void writeMetadata_public() throws Exception {
		for ( HttpMethod method : WRITE_METHODS ) {
			for ( Token t : new Token[] { adminToken, null } ) {
				// WHEN
				performMetadata(method, PUB_PATH + '/' + locationId, SOURCE_ID, t)
						.andExpect(status().isMethodNotAllowed());
				performMetadata(method, PUB_PATH + '/' + locationId + '/' + SOURCE_ID, null, t)
						.andExpect(status().isMethodNotAllowed());

				// THEN
				thenMetadataUnchanged(method + " not available on public path", SOURCE_ID);
			}
		}
	}

	@Test
	public void findMetadata() throws Exception {
		for ( String path : List.of(PUB_PATH, SEC_PATH) ) {
			final Token t = (path == SEC_PATH ? token : null);
			// @formatter:off
			performMetadata(HttpMethod.GET, path + '/' + locationId, null, t)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.results[*].sourceId", contains(SOURCE_ID_SLASHES, SOURCE_ID)))
				;
			performMetadata(HttpMethod.GET, path + '/' + locationId, SOURCE_ID_SLASHES, t)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.results[*].sourceId", contains(SOURCE_ID_SLASHES)))
				.andExpect(jsonPath("$.data.results[0].m.name", is("Old")))
				;
			performMetadata(HttpMethod.GET, path + '/' + locationId + '/' + SOURCE_ID, null, t)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.results[*].sourceId", contains(SOURCE_ID)))
				;
			for ( String searchPath : List.of(path, path + "/query") ) {
				performMetadata(HttpMethod.GET, searchPath, SOURCE_ID, t)
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.data.results[*].sourceId", contains(SOURCE_ID)))
					;
			}
			// @formatter:on
		}
	}

	@Test
	public void findLocationRequests() throws Exception {
		// GIVEN
		final Long id = insertLocationRequest(userId, 's');
		final Long doneId = insertLocationRequest(userId, 'c');
		insertLocationRequest(randomLong(), 's');

		// WHEN
		// @formatter:off
		perform(HttpMethod.GET, SEC_PATH + "/request", Map.of(), null, token)
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.results[*].id",
					contains(is(id.intValue()), is(doneId.intValue()))))
			.andExpect(jsonPath("$.data.results[0].status", is("Submitted")))
			.andExpect(jsonPath("$.data.results[0].data.location.zone", is("Pacific/Auckland")))
			;
		perform(HttpMethod.GET, SEC_PATH + "/request", Map.of("requestStatuses", "Created"), null, token)
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.results[*].id", contains(is(doneId.intValue()))))
			;
		// @formatter:on
	}

	@Test
	public void submitLocationRequest() throws Exception {
		// WHEN
		// @formatter:off
		perform(HttpMethod.POST, SEC_PATH + "/request", Map.of(), LOCATION_REQUEST_JSON, token)
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.userId", is(userId)))
			.andExpect(jsonPath("$.data.status", is("Submitted")))
			.andExpect(jsonPath("$.data.data.sourceId", is("OpenWeatherMap")))
			;

		// THEN
		final List<Long> ids = jdbcTemplate.queryForList(
				"SELECT id FROM solarnet.sn_loc_req WHERE user_id = ?", Long.class, userId);
		then(ids)
			.as("One request saved")
			.hasSize(1)
			;
		then(takeLocationRequestAlert(ids.getFirst()))
			.as("Administrators sent an email with the request")
			.contains("OpenWeatherMap", "Wellington City")
			;
		// @formatter:on
	}

	@Test
	public void submitLocationRequest_invalid() throws Exception {
		// WHEN
		// @formatter:off
		perform(HttpMethod.POST, SEC_PATH + "/request", Map.of(), "{}", token)
			.andExpect(status().isUnprocessableContent())
			.andExpect(jsonPath("$.success", is(false)))
			.andExpect(jsonPath("$.errors[*].location", contains("locationRequestInfo.sourceId",
					"locationRequestInfo.features", "locationRequestInfo.location")))
			;
		// @formatter:on
	}

	@Test
	public void viewLocationRequest() throws Exception {
		// GIVEN
		final Long id = insertLocationRequest(userId, 's');

		// WHEN
		// @formatter:off
		perform(HttpMethod.GET, SEC_PATH + "/request/" + id, Map.of(), null, token)
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.id", is(id.intValue())))
			.andExpect(jsonPath("$.data.data.sourceId", is("OpenWeatherMap")))
			;
		// @formatter:on
	}

	@Test
	public void viewLocationRequest_unknown() throws Exception {
		// GIVEN
		final Long otherUserRequestId = insertLocationRequest(randomLong(), 's');

		// WHEN
		for ( Long id : List.of(randomLong(), otherUserRequestId) ) {
			// @formatter:off
			perform(HttpMethod.GET, SEC_PATH + "/request/" + id, Map.of(), null, token)
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.success", is(false)))
				;
			// @formatter:on
		}
	}

	@Test
	public void updateLocationRequest() throws Exception {
		// GIVEN
		final Long id = insertLocationRequest(userId, 's');

		// WHEN
		// @formatter:off
		perform(HttpMethod.POST, SEC_PATH + "/request/" + id, Map.of(), LOCATION_REQUEST_UPDATE_JSON, token)
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.id", is(id.intValue())))
			.andExpect(jsonPath("$.data.data.location.name", is("Auckland")))
			;

		// THEN
		then(locationRequestData(id))
			.as("Request data replaced")
			.singleElement()
			.asInstanceOf(JSON)
			.isEqualTo(LOCATION_REQUEST_UPDATE_JSON)
			;
		// @formatter:on
	}

	@Test
	public void updateLocationRequest_processed() throws Exception {
		// GIVEN
		final Long id = insertLocationRequest(userId, 'c');

		// WHEN
		perform(HttpMethod.POST, SEC_PATH + "/request/" + id, Map.of(), LOCATION_REQUEST_UPDATE_JSON,
				token).andExpect(status().isUnprocessableContent());

		// THEN
		thenLocationRequestUnchanged("Processed request cannot be updated", id);
	}

	@Test
	public void updateLocationRequest_unknown() throws Exception {
		// GIVEN
		final Long otherUserRequestId = insertLocationRequest(randomLong(), 's');

		// WHEN
		for ( Long id : List.of(randomLong(), otherUserRequestId) ) {
			perform(HttpMethod.POST, SEC_PATH + "/request/" + id, Map.of(), LOCATION_REQUEST_UPDATE_JSON,
					token).andExpect(status().isForbidden());
		}

		// THEN
		thenLocationRequestUnchanged("Another user's request cannot be updated", otherUserRequestId);
	}

	@Test
	public void deleteLocationRequest() throws Exception {
		// GIVEN
		final Long id = insertLocationRequest(userId, 's');

		// WHEN
		perform(HttpMethod.DELETE, SEC_PATH + "/request/" + id, Map.of(), null, token)
				.andExpect(status().isOk()).andExpect(jsonPath("$.success", is(true)));

		// THEN
		// @formatter:off
		then(locationRequestData(id))
			.as("Request deleted")
			.isEmpty()
			;
		// @formatter:on
	}

	@Test
	public void deleteLocationRequest_processed() throws Exception {
		for ( char status : new char[] { 'c', 'd', 'r' } ) {
			// GIVEN
			final Long id = insertLocationRequest(userId, status);

			// WHEN
			// @formatter:off
			perform(HttpMethod.DELETE, SEC_PATH + "/request/" + id, Map.of(), null, token)
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.success", is(false)))
				.andExpect(jsonPath("$.code", is("DAO.00100")))
				;
			// @formatter:on

			// THEN
			thenLocationRequestUnchanged("Processed request cannot be deleted", id);
		}
	}

	@Test
	public void deleteLocationRequest_unknown() throws Exception {
		// GIVEN
		final Long otherUserRequestId = insertLocationRequest(randomLong(), 's');

		// WHEN
		for ( Long id : List.of(randomLong(), otherUserRequestId) ) {
			perform(HttpMethod.DELETE, SEC_PATH + "/request/" + id, Map.of(), null, token)
					.andExpect(status().isForbidden()).andExpect(jsonPath("$.success", is(false)));
		}

		// THEN
		thenLocationRequestUnchanged("Another user's request cannot be deleted", otherUserRequestId);
	}

	@Test
	public void submitLocationRequest_locationId() throws Exception {
		// WHEN
		// @formatter:off
		perform(HttpMethod.POST, SEC_PATH + "/request", Map.of(), withLocationId(LOCATION_REQUEST_JSON), token)
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.locationId").doesNotExist())
			.andExpect(jsonPath("$.data.data.locationId").doesNotExist())
			.andExpect(jsonPath("$.data.data.location.name", is("Wellington")))
			;

		// THEN
		final List<Long> ids = jdbcTemplate.queryForList(
				"SELECT id FROM solarnet.sn_loc_req WHERE user_id = ?", Long.class, userId);
		then(ids)
			.as("One request saved")
			.hasSize(1)
			;
		thenLocationRequestUnchanged("Location ID ignored, location saved", ids.getFirst());
		then(locationRequestLocationId(ids.getFirst()))
			.as("Location ID not assigned, as that is for administrators to do")
			.isNull()
			;
		then(takeLocationRequestAlert(ids.getFirst()))
			.as("Administrators sent an email with the location")
			.contains("Wellington City")
			;
		// @formatter:on
	}

	@Test
	public void submitLocationRequest_locationIdOnly() throws Exception {
		// WHEN
		// @formatter:off
		perform(HttpMethod.POST, SEC_PATH + "/request", Map.of(), """
				{"locationId":1,"sourceId":"OpenWeatherMap","features":["weather"]}
				""", token)
			.andExpect(status().isUnprocessableContent())
			.andExpect(jsonPath("$.errors[*].location", contains("locationRequestInfo.location")))
			;

		// THEN
		then(locationRequestCount(userId))
			.as("Location ID does not replace the location")
			.isZero()
			;
		// @formatter:on
	}

	@Test
	public void updateLocationRequest_locationId() throws Exception {
		// GIVEN
		final Long id = insertLocationRequest(userId, 's');
		final Long assignedId = insertLocationRequest(userId, 's');
		jdbcTemplate.update("UPDATE solarnet.sn_loc_req SET loc_id = ? WHERE id = ?", locationId,
				assignedId);

		for ( Long requestId : List.of(id, assignedId) ) {
			// WHEN
			// @formatter:off
			perform(HttpMethod.POST, SEC_PATH + "/request/" + requestId, Map.of(),
					withLocationId(LOCATION_REQUEST_UPDATE_JSON), token)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.data.locationId").doesNotExist())
				;

			// THEN
			then(locationRequestData(requestId))
				.as("Location ID ignored, location saved")
				.singleElement()
				.asInstanceOf(JSON)
				.isEqualTo(LOCATION_REQUEST_UPDATE_JSON)
				;
			then(locationRequestLocationId(requestId))
				.as("Assigned location ID, if any, not changed")
				.isEqualTo(requestId.equals(assignedId) ? locationId : null)
				;
			// @formatter:on
		}
	}

	@Test
	public void locationRequests_cbor() throws Exception {
		// GIVEN
		final Long id = insertLocationRequest(userId, 's');
		final String path = SEC_PATH + "/request";
		final MediaType cbor = MediaType.APPLICATION_CBOR;

		// WHEN
		final JsonNode list = cborResponse(perform(HttpMethod.GET, path, Map.of(), null, token, cbor));
		final JsonNode view = cborResponse(
				perform(HttpMethod.GET, path + '/' + id, Map.of(), null, token, cbor));
		final JsonNode update = cborResponse(perform(HttpMethod.POST, path + '/' + id, Map.of(),
				LOCATION_REQUEST_UPDATE_JSON, token, cbor));
		final JsonNode submit = cborResponse(
				perform(HttpMethod.POST, path, Map.of(), LOCATION_REQUEST_JSON, token, cbor));

		// THEN
		// @formatter:off
		then(list.at("/data/results/0/data").toString())
			.as("List includes request details")
			.asInstanceOf(JSON)
			.isEqualTo(LOCATION_REQUEST_JSON)
			;
		then(view.at("/data/data").toString())
			.as("View includes request details")
			.asInstanceOf(JSON)
			.isEqualTo(LOCATION_REQUEST_JSON)
			;
		then(update.at("/data/data").toString())
			.as("Update returns updated request details")
			.asInstanceOf(JSON)
			.isEqualTo(LOCATION_REQUEST_UPDATE_JSON)
			;
		then(submit.at("/data/data").toString())
			.as("Submission returns request details")
			.asInstanceOf(JSON)
			.isEqualTo(LOCATION_REQUEST_JSON)
			;
		then(takeLocationRequestAlert(submit.at("/data/id").longValue()))
			.as("Administrators sent an email with the request")
			.isNotNull()
			;
		// @formatter:on
	}

	@Test
	public void viewLocationRequest_xml() throws Exception {
		// GIVEN
		final Long id = insertLocationRequest(userId, 's');

		// WHEN
		// @formatter:off
		perform(HttpMethod.GET, SEC_PATH + "/request/" + id, Map.of(), null, token, MediaType.TEXT_XML)
			.andExpect(status().isOk())
			.andExpect(xpath("//LocationRequest/@jsonData").doesNotExist())
			.andExpect(xpath("//LocationRequest/data/entry[@key='sourceId']/value/@value")
					.string("OpenWeatherMap"))
			.andExpect(xpath("//LocationRequest/data/entry[@key='features']/value/@value")
					.string("weather"))
			.andExpect(xpath("//LocationRequest/data/entry[@key='location']//entry[@key='zone']/value/@value")
					.string("Pacific/Auckland"))
			;
		// @formatter:on
	}

	@Test
	public void locationRequests_public() throws Exception {
		// GIVEN
		final Long id = insertLocationRequest(userId, 's');
		final String path = PUB_PATH + "/request";

		for ( Token t : new Token[] { token, null } ) {
			// WHEN
			// the read paths match the location ID paths, which are public
			perform(HttpMethod.GET, path, Map.of(), null, t)
					.andExpect(status().isUnprocessableContent());
			perform(HttpMethod.GET, path + '/' + id, Map.of(), null, t)
					.andExpect(status().isUnprocessableContent());

			perform(HttpMethod.POST, path, Map.of(), LOCATION_REQUEST_JSON, t)
					.andExpect(status().isMethodNotAllowed());
			perform(HttpMethod.POST, path + '/' + id, Map.of(), LOCATION_REQUEST_UPDATE_JSON, t)
					.andExpect(status().isMethodNotAllowed());
			perform(HttpMethod.DELETE, path + '/' + id, Map.of(), null, t)
					.andExpect(status().isMethodNotAllowed());
		}

		// THEN
		thenLocationRequestUnchanged("Location request not available on public path", id);
		// @formatter:off
		then(locationRequestCount(userId))
			.as("No location request submitted on public path")
			.isOne()
			;
		// @formatter:on
	}

	@Test
	public void locationRequests_unsigned() throws Exception {
		// GIVEN
		final Long id = insertLocationRequest(userId, 's');
		final String path = SEC_PATH + "/request";

		// WHEN
		perform(HttpMethod.GET, path, Map.of(), null, null).andExpect(status().isUnauthorized());
		perform(HttpMethod.GET, path + '/' + id, Map.of(), null, null)
				.andExpect(status().isUnauthorized());
		perform(HttpMethod.POST, path, Map.of(), LOCATION_REQUEST_JSON, null)
				.andExpect(status().isUnauthorized());
		perform(HttpMethod.POST, path + '/' + id, Map.of(), LOCATION_REQUEST_UPDATE_JSON, null)
				.andExpect(status().isUnauthorized());
		perform(HttpMethod.DELETE, path + '/' + id, Map.of(), null, null)
				.andExpect(status().isUnauthorized());

		// THEN
		thenLocationRequestUnchanged("Location request needs a token", id);
	}

}
