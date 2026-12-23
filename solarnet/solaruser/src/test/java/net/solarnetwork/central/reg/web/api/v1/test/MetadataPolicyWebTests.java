/* ==================================================================
 * MetadataPolicyWebTests.java - 24/12/2026 9:10:00 am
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
import static net.solarnetwork.central.test.CommonDbTestUtils.insertUserNode;
import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static net.solarnetwork.central.test.CommonTestUtils.randomString;
import static net.solarnetwork.codec.jackson.JsonUtils.getJSONString;
import static net.solarnetwork.security.AuthorizationUtils.AUTHORIZATION_DATE_HEADER_FORMATTER;
import static net.solarnetwork.security.AuthorizationUtils.SN_DATE_HEADER;
import static org.assertj.core.api.BDDAssertions.then;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import java.time.Instant;
import java.util.Map;
import java.util.Set;
import org.apache.commons.codec.digest.DigestUtils;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import net.solarnetwork.central.test.AbstractJUnit5CentralTransactionalTest;
import net.solarnetwork.domain.BasicSecurityPolicy;
import net.solarnetwork.security.Snws2AuthorizationBuilder;

/**
 * Web API level integration tests for changing user, node, and datum metadata
 * with a security token whose policy limits the metadata it can access.
 *
 * @author matt
 * @version 1.0
 */
@SpringBootTest
@AutoConfigureMockMvc
public class MetadataPolicyWebTests extends AbstractJUnit5CentralTransactionalTest {

	private static final String POLICY_SOURCE_ID = "/ok/1";
	private static final String OTHER_SOURCE_ID = "/other/1";

	private static final String META_JSON = "{\"m\":{\"seen\":1, \"hidden\":2}}";
	private static final String POLICY_META_JSON = "{\"m\":{\"seen\":10}}";
	private static final String OTHER_META_JSON = "{\"m\":{\"seen\":10, \"hidden\":20}}";

	@Autowired
	private MockMvc mvc;

	private Long userId;
	private Long nodeId;
	private String tokenId;
	private String tokenSecret;

	@BeforeEach
	public void setup() {
		userId = randomLong();
		setupTestUser(userId, randomString() + "@localhost");
		setupTestLocation();
		nodeId = randomLong();
		setupTestNode(nodeId);
		insertUserNode(jdbcTemplate, userId, nodeId, true);

		tokenId = randomString(20);
		tokenSecret = randomString();
		// @formatter:off
		insertSecurityToken(jdbcTemplate, tokenId, tokenSecret, userId, Active, User,
				getJSONString(BasicSecurityPolicy.builder()
						.withNodeIds(Set.of(nodeId))
						.withSourceIds(Set.of("/ok/**"))
						.withNodeMetadataPaths(Set.of("/m/seen"))
						.withUserMetadataPaths(Set.of("/m/seen"))
						.build()));
		// @formatter:on

		jdbcTemplate.update("""
				INSERT INTO solaruser.user_meta (user_id, created, updated, jdata)
				VALUES (?, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, ?::jsonb)
				""", userId, META_JSON);
		jdbcTemplate.update("""
				INSERT INTO solarnet.sn_node_meta (node_id, created, updated, jdata)
				VALUES (?, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, ?::jsonb)
				""", nodeId, META_JSON);
		for ( String sourceId : new String[] { POLICY_SOURCE_ID, OTHER_SOURCE_ID } ) {
			jdbcTemplate.update("""
					INSERT INTO solardatm.da_datm_meta (node_id, source_id, jdata)
					VALUES (?, ?, ?::jsonb)
					""", nodeId, sourceId, META_JSON);
		}
	}

	private @Nullable String userMetadata() {
		return jdbcTemplate.queryForObject(
				"SELECT jdata::text FROM solaruser.user_meta WHERE user_id = ?", String.class, userId);
	}

	private @Nullable String nodeMetadata() {
		return jdbcTemplate.queryForObject(
				"SELECT jdata::text FROM solarnet.sn_node_meta WHERE node_id = ?", String.class, nodeId);
	}

	private @Nullable String datumMetadata(String sourceId) {
		return jdbcTemplate.queryForObject("""
				SELECT jdata::text FROM solardatm.da_datm_meta WHERE node_id = ? AND source_id = ?
				""", String.class, nodeId, sourceId);
	}

	/**
	 * Perform a request signed with the policy-limited token.
	 *
	 * @param method
	 *        the method
	 * @param path
	 *        the path
	 * @param params
	 *        the query parameters
	 * @param body
	 *        the JSON body, ignored for {@code DELETE} requests
	 * @return the result
	 */
	private ResultActions performSigned(HttpMethod method, String path, Map<String, String> params,
			String body) throws Exception {
		final Instant now = Instant.now();
		final Snws2AuthorizationBuilder auth = new Snws2AuthorizationBuilder(tokenId)
				.method(method.name()).host("localhost").path(path).queryParams(params).useSnDate(true)
				.date(now);
		final MockHttpServletRequestBuilder req = request(method, path)
				.header(SN_DATE_HEADER, AUTHORIZATION_DATE_HEADER_FORMATTER.format(now))
				.accept(MediaType.APPLICATION_JSON);
		params.forEach(req::queryParam);
		if ( method != HttpMethod.DELETE ) {
			auth.contentType(MediaType.APPLICATION_JSON_VALUE + ";charset=UTF-8")
					.contentSha256(DigestUtils.sha256(body));
			req.content(body).contentType(MediaType.APPLICATION_JSON);
		}
		auth.saveSigningKey(tokenSecret);
		return mvc.perform(req.header(HttpHeaders.AUTHORIZATION, auth.build()));
	}

	/**
	 * Get the expected metadata after changing only the values the policy
	 * allows.
	 *
	 * @param method
	 *        the request method
	 * @return the expected metadata
	 */
	private static String expectedPolicyPathsJson(HttpMethod method) {
		return (method == HttpMethod.DELETE ? "{\"m\":{\"hidden\":2}}"
				: "{\"m\":{\"seen\":10, \"hidden\":2}}");
	}

	@ParameterizedTest
	@ValueSource(strings = { "POST", "PUT", "DELETE" })
	public void userMetadata_policyPath(HttpMethod method) throws Exception {
		// WHEN
		performSigned(method, "/api/v1/sec/users/meta/" + userId, Map.of(), POLICY_META_JSON)
				.andExpect(status().isOk());

		// THEN
		// @formatter:off
		then(userMetadata())
			.as("Only metadata within the policy path is changed")
			.asInstanceOf(JSON)
			.isEqualTo(expectedPolicyPathsJson(method))
			;
		// @formatter:on
	}

	@ParameterizedTest
	@ValueSource(strings = { "POST", "PUT" })
	public void userMetadata_otherPath(HttpMethod method) throws Exception {
		// WHEN
		performSigned(method, "/api/v1/sec/users/meta/" + userId, Map.of(), OTHER_META_JSON)
				.andExpect(status().isForbidden());

		// THEN
		// @formatter:off
		then(userMetadata())
			.as("Metadata is not changed")
			.asInstanceOf(JSON)
			.isEqualTo(META_JSON)
			;
		// @formatter:on
	}

	@ParameterizedTest
	@ValueSource(strings = { "POST", "PUT", "DELETE" })
	public void nodeMetadata_policyPath(HttpMethod method) throws Exception {
		// WHEN
		performSigned(method, "/api/v1/sec/nodes/meta/" + nodeId, Map.of(), POLICY_META_JSON)
				.andExpect(status().isOk());

		// THEN
		// @formatter:off
		then(nodeMetadata())
			.as("Only metadata within the policy path is changed")
			.asInstanceOf(JSON)
			.isEqualTo(expectedPolicyPathsJson(method))
			;
		// @formatter:on
	}

	@ParameterizedTest
	@ValueSource(strings = { "POST", "PUT" })
	public void nodeMetadata_otherPath(HttpMethod method) throws Exception {
		// WHEN
		performSigned(method, "/api/v1/sec/nodes/meta/" + nodeId, Map.of(), OTHER_META_JSON)
				.andExpect(status().isForbidden());

		// THEN
		// @formatter:off
		then(nodeMetadata())
			.as("Metadata is not changed")
			.asInstanceOf(JSON)
			.isEqualTo(META_JSON)
			;
		// @formatter:on
	}

	@ParameterizedTest
	@ValueSource(strings = { "POST", "PUT", "DELETE" })
	public void datumMetadata_policySource(HttpMethod method) throws Exception {
		// WHEN
		performSigned(method, "/api/v1/sec/datum/meta/" + nodeId, Map.of("sourceId", POLICY_SOURCE_ID),
				OTHER_META_JSON).andExpect(status().isOk());

		// THEN
		final var saved = then(datumMetadata(POLICY_SOURCE_ID))
				.as("All metadata of the policy source is changed");
		if ( method == HttpMethod.DELETE ) {
			saved.isNull();
		} else {
			saved.asInstanceOf(JSON).isEqualTo(OTHER_META_JSON);
		}
	}

	@ParameterizedTest
	@ValueSource(strings = { "POST", "PUT", "DELETE" })
	public void datumMetadata_otherSource(HttpMethod method) throws Exception {
		// WHEN
		performSigned(method, "/api/v1/sec/datum/meta/" + nodeId, Map.of("sourceId", OTHER_SOURCE_ID),
				OTHER_META_JSON).andExpect(status().isForbidden());

		// THEN
		// @formatter:off
		then(datumMetadata(OTHER_SOURCE_ID))
			.as("Metadata of a source outside the policy is not changed")
			.asInstanceOf(JSON)
			.isEqualTo(META_JSON)
			;
		// @formatter:on
	}

}
