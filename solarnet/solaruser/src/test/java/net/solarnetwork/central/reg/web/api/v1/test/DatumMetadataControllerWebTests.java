/* ==================================================================
 * DatumMetadataControllerWebTests.java - 24/12/2026 9:10:12 am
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
import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static net.solarnetwork.central.test.CommonTestUtils.randomString;
import static net.solarnetwork.security.AuthorizationUtils.AUTHORIZATION_DATE_HEADER_FORMATTER;
import static net.solarnetwork.security.AuthorizationUtils.SN_DATE_HEADER;
import static org.assertj.core.api.BDDAssertions.then;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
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
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import net.solarnetwork.central.reg.web.api.v1.DatumMetadataController;
import net.solarnetwork.central.test.AbstractJUnit5CentralTransactionalTest;
import net.solarnetwork.security.Snws2AuthorizationBuilder;

/**
 * Web API level integration tests for the {@link DatumMetadataController}
 * class.
 *
 * @author matt
 * @version 1.0
 */
@SpringBootTest
@AutoConfigureMockMvc
public class DatumMetadataControllerWebTests extends AbstractJUnit5CentralTransactionalTest {

	private static final String SEC_PATH = "/api/v1/sec/datum/meta/";
	private static final String PUB_PATH = "/api/v1/pub/datum/meta/";

	/** A source ID that a URL path can hold. */
	private static final String SOURCE_ID = "meter";

	/** A source ID that only a query parameter can hold. */
	private static final String SOURCE_ID_SLASHES = "/test/meter";

	private static final String META_JSON = """
			{"m":{"name":"Old","size":1},"t":["old"]}
			""";

	private static final String REQUEST_META_JSON = """
			{"m":{"name":"New"},"t":["new"]}
			""";

	private static final String MERGED_META_JSON = """
			{"m":{"name":"New","size":1},"t":["old","new"]}
			""";

	private static final List<HttpMethod> WRITE_METHODS = List.of(HttpMethod.POST, HttpMethod.PUT,
			HttpMethod.DELETE);

	@Autowired
	private MockMvc mvc;

	private String tokenId;
	private String tokenSecret;
	private Long nodeId;
	private Long otherNodeId;

	@BeforeEach
	public void setup() {
		setupTestLocation();

		final Long userId = randomLong();
		setupTestUser(userId, randomString() + "@localhost");
		tokenId = randomString(20);
		tokenSecret = randomString();
		insertSecurityToken(jdbcTemplate, tokenId, tokenSecret, userId, Active, User, null);
		nodeId = insertNodeWithMetadata(userId);

		final Long otherUserId = randomLong();
		setupTestUser(otherUserId, randomString() + "@localhost");
		otherNodeId = insertNodeWithMetadata(otherUserId);
	}

	/**
	 * Create a public node, with metadata on both source IDs.
	 */
	private Long insertNodeWithMetadata(Long userId) {
		final Long id = randomLong();
		setupTestNode(id);
		setupTestUserNode(userId, id);
		for ( String sourceId : List.of(SOURCE_ID, SOURCE_ID_SLASHES) ) {
			jdbcTemplate.update("""
					INSERT INTO solardatm.da_datm_meta (node_id, source_id, jdata)
					VALUES (?, ?, ?::jsonb)
					""", id, sourceId, META_JSON);
		}
		return id;
	}

	private List<String> datumMetadata(Long nodeId, String sourceId) {
		return jdbcTemplate.queryForList(
				"SELECT jdata::text FROM solardatm.da_datm_meta WHERE node_id = ? AND source_id = ?",
				String.class, nodeId, sourceId);
	}

	private List<String> sourceIds(Long nodeId) {
		return jdbcTemplate.queryForList(
				"SELECT source_id FROM solardatm.da_datm_meta WHERE node_id = ?", String.class, nodeId);
	}

	private static @Nullable String requestBody(HttpMethod method) {
		return (method == HttpMethod.DELETE ? null : REQUEST_META_JSON);
	}

	private ResultActions perform(HttpMethod method, String path, @Nullable String sourceId,
			boolean signed) throws Exception {
		final String body = (method == HttpMethod.GET ? null : requestBody(method));
		final Instant now = Instant.now();
		final Snws2AuthorizationBuilder auth = new Snws2AuthorizationBuilder(tokenId)
				.method(method.name()).host("localhost").path(path).useSnDate(true).date(now);
		final MockHttpServletRequestBuilder req = request(method, path)
				.accept(MediaType.APPLICATION_JSON);
		if ( sourceId != null ) {
			auth.queryParams(Map.of("sourceId", sourceId));
			req.queryParam("sourceId", sourceId);
		}
		if ( body != null ) {
			auth.contentType(MediaType.APPLICATION_JSON_VALUE + ";charset=UTF-8")
					.contentSha256(DigestUtils.sha256(body));
			req.content(body).contentType(MediaType.APPLICATION_JSON);
		}
		if ( signed ) {
			auth.saveSigningKey(tokenSecret);
			req.header(SN_DATE_HEADER, AUTHORIZATION_DATE_HEADER_FORMATTER.format(now))
					.header(HttpHeaders.AUTHORIZATION, auth.build());
		}
		return mvc.perform(req);
	}

	private void thenMetadataUnchanged(String msg, Long nodeId, String sourceId) {
		// @formatter:off
		then(datumMetadata(nodeId, sourceId))
			.as(msg)
			.singleElement()
			.asInstanceOf(JSON)
			.isEqualTo(META_JSON)
			;
		// @formatter:on
	}

	@Test
	public void addMetadata_sourceParameter() throws Exception {
		// WHEN
		perform(HttpMethod.POST, SEC_PATH + nodeId, SOURCE_ID_SLASHES, true).andExpect(status().isOk())
				.andExpect(jsonPath("$.success", is(true)));

		// THEN
		// @formatter:off
		then(datumMetadata(nodeId, SOURCE_ID_SLASHES))
			.as("Metadata merged into existing")
			.singleElement()
			.asInstanceOf(JSON)
			.isEqualTo(MERGED_META_JSON)
			;
		// @formatter:on
	}

	@Test
	public void addMetadata_sourcePath() throws Exception {
		// WHEN
		perform(HttpMethod.POST, SEC_PATH + nodeId + '/' + SOURCE_ID, null, true)
				.andExpect(status().isOk()).andExpect(jsonPath("$.success", is(true)));

		// THEN
		// @formatter:off
		then(datumMetadata(nodeId, SOURCE_ID))
			.as("Metadata merged into existing")
			.singleElement()
			.asInstanceOf(JSON)
			.isEqualTo(MERGED_META_JSON)
			;
		// @formatter:on
	}

	@Test
	public void replaceMetadata_sourceParameter() throws Exception {
		// WHEN
		perform(HttpMethod.PUT, SEC_PATH + nodeId, SOURCE_ID_SLASHES, true).andExpect(status().isOk())
				.andExpect(jsonPath("$.success", is(true)));

		// THEN
		// @formatter:off
		then(datumMetadata(nodeId, SOURCE_ID_SLASHES))
			.as("Metadata replaced")
			.singleElement()
			.asInstanceOf(JSON)
			.isEqualTo(REQUEST_META_JSON)
			;
		// @formatter:on
	}

	@Test
	public void replaceMetadata_sourcePath() throws Exception {
		// WHEN
		perform(HttpMethod.PUT, SEC_PATH + nodeId + '/' + SOURCE_ID, null, true)
				.andExpect(status().isOk()).andExpect(jsonPath("$.success", is(true)));

		// THEN
		// @formatter:off
		then(datumMetadata(nodeId, SOURCE_ID))
			.as("Metadata replaced")
			.singleElement()
			.asInstanceOf(JSON)
			.isEqualTo(REQUEST_META_JSON)
			;
		// @formatter:on
	}

	@Test
	public void deleteMetadata_sourceParameter() throws Exception {
		// WHEN
		perform(HttpMethod.DELETE, SEC_PATH + nodeId, SOURCE_ID_SLASHES, true).andExpect(status().isOk())
				.andExpect(jsonPath("$.success", is(true)));

		// THEN
		// @formatter:off
		then(datumMetadata(nodeId, SOURCE_ID_SLASHES))
			.as("Metadata removed, but stream kept")
			.singleElement()
			.isNull()
			;
		// @formatter:on
	}

	@Test
	public void deleteMetadata_sourcePath() throws Exception {
		// WHEN
		perform(HttpMethod.DELETE, SEC_PATH + nodeId + '/' + SOURCE_ID, null, true)
				.andExpect(status().isOk()).andExpect(jsonPath("$.success", is(true)));

		// THEN
		// @formatter:off
		then(datumMetadata(nodeId, SOURCE_ID))
			.as("Metadata removed, but stream kept")
			.singleElement()
			.isNull()
			;
		// @formatter:on
	}

	@Test
	public void deleteMetadata_sourceUnknown() throws Exception {
		// WHEN
		perform(HttpMethod.DELETE, SEC_PATH + nodeId, "not/a/source", true).andExpect(status().isOk())
				.andExpect(jsonPath("$.success", is(true)));

		// THEN
		// @formatter:off
		then(sourceIds(nodeId))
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
				perform(method, SEC_PATH + nodeId, sourceId, true)
					.andExpect(status().isUnprocessableContent())
					.andExpect(jsonPath("$.success", is(false)))
					.andExpect(jsonPath("$.code", is("VAL.00004")))
					.andExpect(jsonPath("$.errors[0].location", is("sourceId")))
					;
				// @formatter:on
			}
			// @formatter:off
			perform(method, SEC_PATH + nodeId + '/' + "x".repeat(65), null, true)
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.code", is("VAL.00004")))
				.andExpect(jsonPath("$.errors[0].location", is("sourceId")))
				;
			// @formatter:on
		}

		// THEN
		// @formatter:off
		then(sourceIds(nodeId))
			.as("No streams created for invalid source IDs")
			.containsExactlyInAnyOrder(SOURCE_ID, SOURCE_ID_SLASHES)
			;
		// @formatter:on
	}

	@Test
	public void replaceMetadata_sourceMaximumLength() throws Exception {
		// GIVEN
		final String sourceId = "x".repeat(64);

		// WHEN
		perform(HttpMethod.PUT, SEC_PATH + nodeId, sourceId, true).andExpect(status().isOk());

		// THEN
		// @formatter:off
		then(datumMetadata(nodeId, sourceId))
			.as("Metadata stored for new source")
			.singleElement()
			.asInstanceOf(JSON)
			.isEqualTo(REQUEST_META_JSON)
			;
		// @formatter:on
	}

	@Test
	public void writeMetadata_otherUserNode() throws Exception {
		for ( HttpMethod method : WRITE_METHODS ) {
			// WHEN
			perform(method, SEC_PATH + otherNodeId, SOURCE_ID, true).andExpect(status().isForbidden());

			// THEN
			thenMetadataUnchanged(method + " on another user's node refused", otherNodeId, SOURCE_ID);
		}
	}

	@Test
	public void writeMetadata_unsigned() throws Exception {
		for ( HttpMethod method : WRITE_METHODS ) {
			// WHEN
			perform(method, SEC_PATH + nodeId, SOURCE_ID, false).andExpect(status().isUnauthorized());

			// THEN
			thenMetadataUnchanged(method + " without a token refused", nodeId, SOURCE_ID);
		}
	}

	@Test
	public void writeMetadata_sourceMissing() throws Exception {
		for ( HttpMethod method : WRITE_METHODS ) {
			// @formatter:off
			perform(method, SEC_PATH + nodeId, null, true)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.success", is(false)))
				.andExpect(jsonPath("$.code", is("VAL.00008")))
				;
			// @formatter:on
		}
	}

	@Test
	public void writeMetadata_public_signed() throws Exception {
		for ( HttpMethod method : WRITE_METHODS ) {
			// WHEN
			perform(method, PUB_PATH + nodeId, SOURCE_ID, true).andExpect(status().isMethodNotAllowed());
			perform(method, PUB_PATH + nodeId + '/' + SOURCE_ID, null, true)
					.andExpect(status().isMethodNotAllowed());

			// THEN
			thenMetadataUnchanged(method + " not available on public path", nodeId, SOURCE_ID);
		}
	}

	@Test
	public void writeMetadata_public_unsigned() throws Exception {
		for ( HttpMethod method : WRITE_METHODS ) {
			// WHEN
			perform(method, PUB_PATH + nodeId, SOURCE_ID, false)
					.andExpect(status().isMethodNotAllowed());
			perform(method, PUB_PATH + nodeId + '/' + SOURCE_ID, null, false)
					.andExpect(status().isMethodNotAllowed());

			// THEN
			thenMetadataUnchanged(method + " not available on public path", nodeId, SOURCE_ID);
		}
	}

	@Test
	public void findMetadata_allSources() throws Exception {
		// WHEN
		// @formatter:off
		perform(HttpMethod.GET, SEC_PATH + nodeId, null, true)
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.returnedResultCount", is(2)))
			;
		// @formatter:on
	}

	@Test
	public void findMetadata_public() throws Exception {
		// WHEN
		// @formatter:off
		perform(HttpMethod.GET, PUB_PATH + nodeId, SOURCE_ID_SLASHES, false)
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.returnedResultCount", is(1)))
			.andExpect(jsonPath("$.data.results[0].sourceId", is(SOURCE_ID_SLASHES)))
			.andExpect(jsonPath("$.data.results[0].m.name", is("Old")))
			;
		perform(HttpMethod.GET, PUB_PATH + nodeId + '/' + SOURCE_ID, null, false)
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.returnedResultCount", is(1)))
			.andExpect(jsonPath("$.data.results[0].sourceId", is(SOURCE_ID)))
			;
		// @formatter:on
	}

}
