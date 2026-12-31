/* ==================================================================
 * CloudDatumStreamTokenPolicyWebTests.java - 31/12/2026 5:00:00 pm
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
import static net.solarnetwork.central.test.CommonDbTestUtils.insertSecurityToken;
import static net.solarnetwork.central.test.CommonDbTestUtils.insertUserNode;
import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static net.solarnetwork.central.test.CommonTestUtils.randomString;
import static net.solarnetwork.codec.jackson.JsonUtils.getJSONString;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasEntry;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.springframework.http.HttpMethod.DELETE;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.http.HttpMethod.PUT;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.hamcrest.Matcher;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.userdetails.User;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import com.jayway.jsonpath.JsonPath;
import net.solarnetwork.central.c2c.config.SolarNetCloudIntegrationsConfiguration;
import net.solarnetwork.central.common.config.SolarNetCommonConfiguration;
import net.solarnetwork.central.datum.v2.dao.DatumEntityDao;
import net.solarnetwork.central.security.AuthenticatedToken;
import net.solarnetwork.central.security.AuthenticatedUser;
import net.solarnetwork.central.security.SecurityTokenStatus;
import net.solarnetwork.central.security.SecurityTokenType;
import net.solarnetwork.central.test.AbstractJUnit5CentralTransactionalTest;
import net.solarnetwork.domain.BasicSecurityPolicy;
import net.solarnetwork.domain.SecurityPolicy;
import net.solarnetwork.domain.datum.DatumSamples;
import net.solarnetwork.domain.datum.GeneralDatum;

/**
 * Web API level tests for the security policy of the tokens that cloud datum
 * streams are saved with.
 *
 * <p>
 * The datum streams use the "fixed" service, which does not need any cloud
 * service. Each has a fixed property, and one with an expression that reads
 * another source of the node.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles({ SolarNetCloudIntegrationsConfiguration.CLOUD_INTEGRATIONS,
		SolarNetCommonConfiguration.DEVMODE })
public class CloudDatumStreamTokenPolicyWebTests extends AbstractJUnit5CentralTransactionalTest {

	private static final String BASE_PATH = "/api/v1/sec/user/c2c";
	private static final String INTEGRATIONS_PATH = BASE_PATH + "/integrations";
	private static final String MAPPINGS_PATH = BASE_PATH + "/datum-stream-mappings";
	private static final String DATUM_STREAMS_PATH = BASE_PATH + "/datum-streams";

	private static final String OTHER_SOURCE_ID = "/B/private";

	@Autowired
	private MockMvc mvc;

	@Autowired
	private DatumEntityDao datumDao;

	private Long userId;
	private Long nodeId;
	private Authentication user;
	private String tokenId;
	private Authentication token;

	@BeforeEach
	public void setup() {
		setupTestLocation();
		userId = randomLong();
		nodeId = randomLong();
		final String email = randomString() + "@localhost";
		setupTestUser(userId, email);
		setupTestNode(nodeId);
		insertUserNode(jdbcTemplate, userId, nodeId, true);
		final var principal = new AuthenticatedUser(
				new User(email, "",
						AuthorityUtils.createAuthorityList("ROLE_USER", CLOUD_INTEGRATIONS_AUTHORITY)),
				userId, "Tester", false);
		user = new UsernamePasswordAuthenticationToken(principal, "", principal.getAuthorities());

		tokenId = randomString(20);
		token = token(tokenId, BasicSecurityPolicy.builder().withSourceIds(Set.of("/A/**")).build());

		final var samples = new DatumSamples();
		samples.putInstantaneousSampleValue("watts", 42);
		datumDao.store(GeneralDatum.nodeDatum(nodeId, OTHER_SOURCE_ID, Instant.now().minusSeconds(60),
				samples));
	}

	private Authentication token(String tokenId, @Nullable SecurityPolicy policy) {
		insertSecurityToken(jdbcTemplate, tokenId, randomString(), userId, SecurityTokenStatus.Active,
				SecurityTokenType.User, policy != null ? getJSONString(policy, null) : null);
		final List<GrantedAuthority> authorities = AuthorityUtils.createAuthorityList("ROLE_USER",
				CLOUD_INTEGRATIONS_AUTHORITY);
		final var principal = new AuthenticatedToken(new User(tokenId, "", authorities),
				SecurityTokenType.User, userId, policy);
		return new UsernamePasswordAuthenticationToken(principal, "", authorities);
	}

	private ResultActions perform(Authentication actor, HttpMethod method, String path,
			@Nullable Object body) throws Exception {
		// @formatter:off
		final MockHttpServletRequestBuilder req = request(method, path)
				.accept(MediaType.APPLICATION_JSON)
				.with(authentication(actor))
				.with(csrf())
				;
		// @formatter:on
		if ( body != null ) {
			req.contentType(MediaType.APPLICATION_JSON).content(getJSONString(body, null));
		}
		return mvc.perform(req);
	}

	private String create(Authentication actor, String path, Map<String, ?> body) throws Exception {
		final Number id = JsonPath.read(perform(actor, POST, path, body).andExpect(status().isCreated())
				.andReturn().getResponse().getContentAsString(), "$.data.configId");
		return id.toString();
	}

	private static Map<String, Object> propertyInput(String name, String valueType,
			String valueReference) {
		return Map.of("enabled", true, "propertyType", "i", "propertyName", name, "valueType", valueType,
				"valueReference", valueReference);
	}

	/** Create a mapping with an expression that reads another source. */
	private String createMapping(Authentication actor) throws Exception {
		final String integrationId = create(user, INTEGRATIONS_PATH,
				Map.of("name", "Test", "serviceIdentifier", "s10k.c2c.i9n.fixed", "enabled", true));
		final String result = create(actor, MAPPINGS_PATH,
				Map.of("name", "Test", "integrationId", integrationId));
		thenSaved(actor, PUT, MAPPINGS_PATH + "/" + result + "/properties/0",
				propertyInput("fixed", "r", "1"));
		thenSaved(actor, PUT, MAPPINGS_PATH + "/" + result + "/properties/1",
				propertyInput("other", "s", "latestProp('%s', 'watts')".formatted(OTHER_SOURCE_ID)));
		return result;
	}

	private void thenSaved(Authentication actor, HttpMethod method, String path, Object body)
			throws Exception {
		perform(actor, method, path, body).andExpect(status().is2xxSuccessful())
				.andExpect(jsonPath("$.success", is(true)));
	}

	private Map<String, Object> datumStreamInput(String mappingId, String sourceId) {
		return Map.of("name", "Test", "serviceIdentifier", "s10k.c2c.ds.fixed.interval", "enabled", true,
				"datumStreamMappingId", mappingId, "kind", "n", "objectId", nodeId, "sourceId", sourceId,
				"serviceProperties", Map.of("granularity", "Hour"));
	}

	private ResultActions listDatum(Authentication actor, String datumStreamId) throws Exception {
		return perform(actor, GET, DATUM_STREAMS_PATH + "/" + datumStreamId
				+ "/datum?startDate=2026-12-01T00:00:00Z&endDate=2026-12-01T03:00:00Z", null);
	}

	private void thenDatum(Authentication actor, String datumStreamId,
			Matcher<Map<? extends String, ?>> datumMatcher) throws Exception {
		// @formatter:off
		listDatum(actor, datumStreamId)
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.results", hasSize(3)))
			.andExpect(jsonPath("$.data.results[*].i", everyItem(hasEntry("fixed", 1))))
			.andExpect(jsonPath("$.data.results[*].i", everyItem(datumMatcher)))
			;
		// @formatter:on
	}

	private static void thenDenied(ResultActions result) throws Exception {
		// @formatter:off
		result
			.andExpect(status().isForbidden())
			.andExpect(jsonPath("$.success", is(false)))
			;
		// @formatter:on
	}

	/**
	 * An expression can not read what the token of the datum stream does not
	 * allow, whoever saved the expression, and whoever lists the datum.
	 */
	@Test
	public void expression_limitedByTokenOfDatumStream() throws Exception {
		// GIVEN
		final String mappingId = createMapping(user);
		final String limitedId = create(token, DATUM_STREAMS_PATH, datumStreamInput(mappingId, "/A/1"));
		final String unlimitedId = create(user, DATUM_STREAMS_PATH, datumStreamInput(mappingId, "/A/2"));

		// THEN
		thenDatum(token, limitedId, not(hasKey("other")));
		thenDatum(user, limitedId, not(hasKey("other")));
		thenDatum(user, unlimitedId, hasEntry("other", 42));

		// @formatter:off
		perform(user, GET, DATUM_STREAMS_PATH + "/" + limitedId, null)
			.andExpect(jsonPath("$.data.tokenId", is(tokenId)))
			;
		perform(user, GET, DATUM_STREAMS_PATH + "/" + unlimitedId, null)
			.andExpect(jsonPath("$.data.tokenId").doesNotExist())
			;
		// @formatter:on
	}

	/**
	 * A limited token can not use a datum stream without limits to read other
	 * sources, by changing the expressions of its mapping.
	 */
	@Test
	public void mapping_ofOtherDatumStream_changeDenied() throws Exception {
		// GIVEN
		final String mappingId = createMapping(token);
		final String datumStreamId = create(user, DATUM_STREAMS_PATH,
				datumStreamInput(mappingId, "/A/1"));

		// THEN
		thenDenied(perform(token, PUT, MAPPINGS_PATH + "/" + mappingId + "/properties/1",
				propertyInput("other", "s", "latestProp('/B/private', 'watts')")));
		thenDenied(perform(token, PUT, DATUM_STREAMS_PATH + "/" + datumStreamId,
				datumStreamInput(mappingId, "/A/1")));
		thenDenied(perform(token, DELETE, DATUM_STREAMS_PATH + "/" + datumStreamId, null));
	}

	/** The token must still be active when a datum stream is used. */
	@Test
	public void token_disabled() throws Exception {
		// GIVEN
		final String mappingId = createMapping(token);
		final String datumStreamId = create(token, DATUM_STREAMS_PATH,
				datumStreamInput(mappingId, "/A/1"));

		// WHEN
		jdbcTemplate.update(
				"UPDATE solaruser.user_auth_token SET status = 'Disabled' WHERE auth_token = ?",
				tokenId);

		// THEN
		thenDenied(listDatum(user, datumStreamId));

		// save again to remove the token
		thenSaved(user, PUT, DATUM_STREAMS_PATH + "/" + datumStreamId,
				datumStreamInput(mappingId, "/A/1"));
		thenDatum(user, datumStreamId, hasEntry("other", 42));
	}

	/** The policy of a token can change after a datum stream is saved. */
	@Test
	public void token_policyChanged() throws Exception {
		// GIVEN
		final String mappingId = createMapping(token);
		final String datumStreamId = create(token, DATUM_STREAMS_PATH,
				datumStreamInput(mappingId, "/A/1"));

		// WHEN
		jdbcTemplate.update(
				"UPDATE solaruser.user_auth_token SET jpolicy = ?::json WHERE auth_token = ?",
				"{\"sourceIds\":[\"/C/**\"]}", tokenId);

		// THEN
		thenDenied(listDatum(user, datumStreamId));
	}

}
