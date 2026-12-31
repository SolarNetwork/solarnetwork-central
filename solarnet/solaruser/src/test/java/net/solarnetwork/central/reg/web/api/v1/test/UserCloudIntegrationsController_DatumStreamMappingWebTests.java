/* ==================================================================
 * UserCloudIntegrationsController_DatumStreamWebTests.java - 17/12/2025 1:26:41 pm
 *
 * Copyright 2025 SolarNetwork.net Dev Team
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

import static java.util.Map.entry;
import static net.javacrumbs.jsonunit.assertj.JsonAssertions.JSON;
import static net.solarnetwork.central.domain.UserLongCompositePK.unassignedEntityIdKey;
import static net.solarnetwork.central.reg.config.WebSecurityConfig.CLOUD_INTEGRATIONS_AUTHORITY;
import static net.solarnetwork.central.security.SecurityTokenStatus.Active;
import static net.solarnetwork.central.security.SecurityTokenType.User;
import static net.solarnetwork.central.test.CommonDbTestUtils.insertSecurityToken;
import static net.solarnetwork.central.test.CommonDbTestUtils.insertUserNode;
import static net.solarnetwork.central.test.CommonDbTestUtils.insertUserRoles;
import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static net.solarnetwork.central.test.CommonTestUtils.randomString;
import static net.solarnetwork.security.AuthorizationUtils.AUTHORIZATION_DATE_HEADER_FORMATTER;
import static net.solarnetwork.security.AuthorizationUtils.SN_DATE_HEADER;
import static org.assertj.core.api.BDDAssertions.then;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.apache.commons.codec.digest.DigestUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import net.solarnetwork.central.c2c.config.SolarNetCloudIntegrationsConfiguration;
import net.solarnetwork.central.c2c.dao.CloudDatumStreamConfigurationDao;
import net.solarnetwork.central.c2c.dao.CloudDatumStreamMappingConfigurationDao;
import net.solarnetwork.central.c2c.dao.CloudIntegrationConfigurationDao;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamConfiguration;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamMappingConfiguration;
import net.solarnetwork.central.c2c.domain.CloudIntegrationConfiguration;
import net.solarnetwork.central.dao.ModifiableServicePropertiesDao.MergeMode;
import net.solarnetwork.central.reg.web.api.v1.UserCloudIntegrationsControlsController;
import net.solarnetwork.central.test.AbstractJUnit5CentralTransactionalTest;
import net.solarnetwork.central.user.c2c.domain.CloudDatumStreamMappingConfigurationInput;
import net.solarnetwork.domain.BasicSecurityPolicy;
import net.solarnetwork.domain.datum.ObjectDatumKind;
import net.solarnetwork.security.Snws2AuthorizationBuilder;
import tools.jackson.databind.ObjectMapper;

/**
 * Web API level integration tests for the
 * {@link UserCloudIntegrationsControlsController} datum stream mapping actions.
 *
 * @author matt
 * @version 1.1
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles(SolarNetCloudIntegrationsConfiguration.CLOUD_INTEGRATIONS)
public class UserCloudIntegrationsController_DatumStreamMappingWebTests
		extends AbstractJUnit5CentralTransactionalTest {

	private static final Clock clock = Clock.tickMillis(ZoneOffset.UTC);

	@Autowired
	private MockMvc mvc;

	@Autowired
	private CloudIntegrationConfigurationDao integrationDao;

	@Autowired
	private CloudDatumStreamConfigurationDao datumStreamDao;

	@Autowired
	private CloudDatumStreamMappingConfigurationDao datumStreamMappingDao;

	@Autowired
	private ObjectMapper objectMapper;

	private Long userId;

	@BeforeEach
	public void setup() {
		userId = randomLong();
		setupTestUser(userId, userId + "@localhost");
		insertUserRoles(jdbcTemplate, userId, "ROLE_USER", CLOUD_INTEGRATIONS_AUTHORITY);
		setupTestLocation();
	}

	private List<Long> createUserNodes(final int count) {
		List<Long> result = new ArrayList<>(count);
		for ( int i = 0; i < count; i++ ) {
			Long nodeId = randomLong();
			setupTestNode(nodeId);
			insertUserNode(jdbcTemplate, userId, nodeId, true);
			result.add(nodeId);
		}
		return result;
	}

	private CloudIntegrationConfiguration createIntegration(Long userId) {
		CloudIntegrationConfiguration conf = new CloudIntegrationConfiguration(
				unassignedEntityIdKey(userId), clock.instant(), randomString(), randomString());
		conf.setModified(conf.getCreated());
		conf.setEnabled(true);

		return integrationDao.get(integrationDao.save(conf));
	}

	/**
	 * Save a token with the datum streams of the user, as if it had saved them
	 * last.
	 */
	private void saveTokenWithDatumStreams(String tokenId) {
		jdbcTemplate.update("UPDATE solardin.cin_datum_stream SET auth_token = ? WHERE user_id = ?",
				tokenId, userId);
	}

	private CloudDatumStreamConfiguration createDatumStream(Long userId, Long nodeId, Long mappingId) {
		CloudDatumStreamConfiguration conf = new CloudDatumStreamConfiguration(
				unassignedEntityIdKey(userId), clock.instant(), randomString(), randomString(),
				ObjectDatumKind.Node);
		conf.setModified(conf.getCreated());
		conf.setEnabled(true);
		conf.setObjectId(nodeId);
		conf.setSchedule("600");
		conf.setSourceId(randomString());
		conf.setDatumStreamMappingId(mappingId);

		return datumStreamDao.get(datumStreamDao.save(conf));
	}

	private CloudDatumStreamMappingConfiguration createDatumStreamMapping(Long userId,
			Long integrationId) {
		return createDatumStreamMapping(userId, integrationId, null);
	}

	private CloudDatumStreamMappingConfiguration createDatumStreamMapping(Long userId,
			Long integrationId, Map<String, Object> serviceProps) {
		CloudDatumStreamMappingConfiguration conf = new CloudDatumStreamMappingConfiguration(
				unassignedEntityIdKey(userId), clock.instant(), randomString(), integrationId);
		conf.setModified(conf.getCreated());
		conf.setEnabled(true);
		conf.setServiceProps(serviceProps);
		return datumStreamMappingDao.get(datumStreamMappingDao.save(conf));
	}

	@Test
	public void createDatumStreamMapping_asUnrestrictedToken() throws Exception {
		// GIVEN
		final String tokenId = randomString(20);
		final String tokenSecret = randomString();
		insertSecurityToken(jdbcTemplate, tokenId, tokenSecret, userId, Active, User, null);

		final CloudIntegrationConfiguration integration = createIntegration(userId);

		final CloudDatumStreamMappingConfigurationInput input = new CloudDatumStreamMappingConfigurationInput();
		input.setEnabled(true);
		input.setName(randomString());
		input.setIntegrationId(integration.getConfigId());

		final String reqJson = objectMapper.writeValueAsString(input);

		// WHEN
		final Instant now = Instant.now();

		// WHEN
		// @formatter:off
		final Snws2AuthorizationBuilder auth = new Snws2AuthorizationBuilder(tokenId)
				.method(HttpMethod.POST.name())
				.host("localhost")
				.path("/api/v1/sec/user/c2c/datum-stream-mappings")
				.contentType(MediaType.APPLICATION_JSON_VALUE + ";charset=UTF-8")
				.contentSha256(DigestUtils.sha256(reqJson))
				.useSnDate(true).date(now)
				.saveSigningKey(tokenSecret);
		final String authHeader = auth.build();

		final String result = mvc.perform(
				post("/api/v1/sec/user/c2c/datum-stream-mappings")
				.header(HttpHeaders.AUTHORIZATION, authHeader)
				.header(SN_DATE_HEADER, AUTHORIZATION_DATE_HEADER_FORMATTER.format(now))
				.accept(MediaType.APPLICATION_JSON)
				.content(reqJson)
				.contentType(MediaType.APPLICATION_JSON)
			)
			.andExpect(status().isCreated())
			.andExpect(header().exists(HttpHeaders.LOCATION))
			.andExpect(content().contentType(MediaType.APPLICATION_JSON))
			.andReturn()
			.getResponse()
			.getContentAsString()
			;

		then(result)
			.asInstanceOf(JSON)
			.isObject()
			.as("Success result")
			.containsEntry("success", true)
			.node("data")
			.isObject()
			.as("ID assigned")
			.containsKey("configId")
			.as("Datum stream created for given node ID")
			.contains(
				entry("userId", userId),
				entry("integrationId", integration.getConfigId())
			)
			;
		// @formatter:on
	}

	@Test
	public void createDatumStreamMapping_asRestrictedToken_allowed() throws Exception {
		// GIVEN
		final List<Long> nodeIds = createUserNodes(3);

		final String tokenId = randomString(20);
		final String tokenSecret = randomString();
		insertSecurityToken(jdbcTemplate, tokenId, tokenSecret, userId, Active, User,
				objectMapper.writeValueAsString(BasicSecurityPolicy.builder()
						.withNodeIds(Set.of(nodeIds.get(0), nodeIds.get(2))).build()));

		final CloudIntegrationConfiguration integration = createIntegration(userId);

		final CloudDatumStreamMappingConfigurationInput input = new CloudDatumStreamMappingConfigurationInput();
		input.setEnabled(true);
		input.setName(randomString());
		input.setIntegrationId(integration.getConfigId());

		final String reqJson = objectMapper.writeValueAsString(input);

		// WHEN
		final Instant now = Instant.now();

		// WHEN
		// @formatter:off
		final Snws2AuthorizationBuilder auth = new Snws2AuthorizationBuilder(tokenId)
				.method(HttpMethod.POST.name())
				.host("localhost")
				.path("/api/v1/sec/user/c2c/datum-stream-mappings")
				.contentType(MediaType.APPLICATION_JSON_VALUE + ";charset=UTF-8")
				.contentSha256(DigestUtils.sha256(reqJson))
				.useSnDate(true).date(now)
				.saveSigningKey(tokenSecret);
		final String authHeader = auth.build();

		final String result = mvc.perform(
				post("/api/v1/sec/user/c2c/datum-stream-mappings")
				.header(HttpHeaders.AUTHORIZATION, authHeader)
				.header(SN_DATE_HEADER, AUTHORIZATION_DATE_HEADER_FORMATTER.format(now))
				.accept(MediaType.APPLICATION_JSON)
				.content(reqJson)
				.contentType(MediaType.APPLICATION_JSON)
			)
			.andExpect(status().isCreated())
			.andExpect(header().exists(HttpHeaders.LOCATION))
			.andExpect(content().contentType(MediaType.APPLICATION_JSON))
			.andReturn()
			.getResponse()
			.getContentAsString()
			;

		then(result)
			.asInstanceOf(JSON)
			.isObject()
			.as("Success result")
			.containsEntry("success", true)
			.node("data")
			.isObject()
			.as("ID assigned")
			.containsKey("configId")
			.as("Datum stream created for given node ID")
			.contains(
				entry("userId", userId),
				entry("integrationId", integration.getConfigId())
			)
			;
		// @formatter:on
	}

	@Test
	public void updateDatumStreamMapping_asRestrictedToken_allowed_datumStreamNodeIdsAllInPolicy()
			throws Exception {
		// GIVEN
		final List<Long> nodeIds = createUserNodes(3);
		final Set<Long> allowedNodeIds = Set.of(nodeIds.get(0), nodeIds.get(2));

		final String tokenId = randomString(20);
		final String tokenSecret = randomString();
		insertSecurityToken(jdbcTemplate, tokenId, tokenSecret, userId, Active, User, objectMapper
				.writeValueAsString(BasicSecurityPolicy.builder().withNodeIds(allowedNodeIds).build()));

		final CloudIntegrationConfiguration integration = createIntegration(userId);
		final CloudDatumStreamMappingConfiguration mapping = createDatumStreamMapping(userId,
				integration.getConfigId());

		// associate mapping with datum streams using allowed node IDs
		for ( Long nodeId : allowedNodeIds ) {
			createDatumStream(userId, nodeId, mapping.getConfigId());
		}

		final CloudDatumStreamMappingConfigurationInput input = new CloudDatumStreamMappingConfigurationInput();
		input.setEnabled(true);
		input.setName(randomString());
		input.setIntegrationId(integration.getConfigId());

		final String reqJson = objectMapper.writeValueAsString(input);

		saveTokenWithDatumStreams(tokenId);

		// WHEN
		final Instant now = Instant.now();

		// WHEN
		// @formatter:off
		final Snws2AuthorizationBuilder auth = new Snws2AuthorizationBuilder(tokenId)
				.method(HttpMethod.PUT.name())
				.host("localhost")
				.path("/api/v1/sec/user/c2c/datum-stream-mappings/%d".formatted(mapping.getConfigId()))
				.contentType(MediaType.APPLICATION_JSON_VALUE + ";charset=UTF-8")
				.contentSha256(DigestUtils.sha256(reqJson))
				.useSnDate(true).date(now)
				.saveSigningKey(tokenSecret);
		final String authHeader = auth.build();

		final String result = mvc.perform(
				put("/api/v1/sec/user/c2c/datum-stream-mappings/%d".formatted(mapping.getConfigId()))
				.header(HttpHeaders.AUTHORIZATION, authHeader)
				.header(SN_DATE_HEADER, AUTHORIZATION_DATE_HEADER_FORMATTER.format(now))
				.accept(MediaType.APPLICATION_JSON)
				.content(reqJson)
				.contentType(MediaType.APPLICATION_JSON)
			)
			.andExpect(status().isOk())
			.andExpect(content().contentType(MediaType.APPLICATION_JSON))
			.andReturn()
			.getResponse()
			.getContentAsString()
			;

		then(result)
			.asInstanceOf(JSON)
			.isObject()
			.as("Success result")
			.containsEntry("success", true)
			.node("data")
			.isObject()
			.as("ID assigned")
			.containsKey("configId")
			.as("Datum stream created for given node ID")
			.contains(
				entry("userId", userId),
				entry("integrationId", integration.getConfigId())
			)
			;
		// @formatter:on
	}

	@Test
	public void updateDatumStreamMapping_asRestrictedToken_denied_datumStreamNodeIdsNotAllInPolicy()
			throws Exception {
		// GIVEN
		final List<Long> nodeIds = createUserNodes(3);
		final Set<Long> allowedNodeIds = Set.of(nodeIds.get(0), nodeIds.get(2));

		final String tokenId = randomString(20);
		final String tokenSecret = randomString();
		insertSecurityToken(jdbcTemplate, tokenId, tokenSecret, userId, Active, User, objectMapper
				.writeValueAsString(BasicSecurityPolicy.builder().withNodeIds(allowedNodeIds).build()));

		final CloudIntegrationConfiguration integration = createIntegration(userId);
		final CloudDatumStreamMappingConfiguration mapping = createDatumStreamMapping(userId,
				integration.getConfigId());

		// associate mapping with datum streams using allowed node IDs
		for ( Long nodeId : allowedNodeIds ) {
			createDatumStream(userId, nodeId, mapping.getConfigId());
		}

		// add mapping to datum stream with NOT allowed node ID
		createDatumStream(userId, nodeIds.get(1), mapping.getConfigId());

		final CloudDatumStreamMappingConfigurationInput input = new CloudDatumStreamMappingConfigurationInput();
		input.setEnabled(false);
		input.setName(randomString());
		input.setIntegrationId(integration.getConfigId());

		final String reqJson = objectMapper.writeValueAsString(input);

		saveTokenWithDatumStreams(tokenId);

		// WHEN
		final Instant now = Instant.now();

		// WHEN
		// @formatter:off
		final Snws2AuthorizationBuilder auth = new Snws2AuthorizationBuilder(tokenId)
				.method(HttpMethod.PUT.name())
				.host("localhost")
				.path("/api/v1/sec/user/c2c/datum-stream-mappings/%d".formatted(mapping.getConfigId()))
				.contentType(MediaType.APPLICATION_JSON_VALUE + ";charset=UTF-8")
				.contentSha256(DigestUtils.sha256(reqJson))
				.useSnDate(true).date(now)
				.saveSigningKey(tokenSecret);
		final String authHeader = auth.build();

		final String result = mvc.perform(
				put("/api/v1/sec/user/c2c/datum-stream-mappings/%d".formatted(mapping.getConfigId()))
				.header(HttpHeaders.AUTHORIZATION, authHeader)
				.header(SN_DATE_HEADER, AUTHORIZATION_DATE_HEADER_FORMATTER.format(now))
				.accept(MediaType.APPLICATION_JSON)
				.content(reqJson)
				.contentType(MediaType.APPLICATION_JSON)
			)
			.andExpect(status().isForbidden())
			.andExpect(content().contentType(MediaType.APPLICATION_JSON))
			.andReturn()
			.getResponse()
			.getContentAsString()
			;

		then(result)
			.asInstanceOf(JSON)
			.isObject()
			.as("Success result")
			.containsEntry("success", false)
			.node("data")
			.as("No data returned on forbidden response")
			.isAbsent()
			;
		// @formatter:on
	}

	@Test
	public void deleteDatumStreamMapping_asRestrictedToken_allowed_datumStreamNodeIdsAllInPolicy()
			throws Exception {
		// GIVEN
		final List<Long> nodeIds = createUserNodes(3);
		final Set<Long> allowedNodeIds = Set.of(nodeIds.get(0), nodeIds.get(2));

		final String tokenId = randomString(20);
		final String tokenSecret = randomString();
		insertSecurityToken(jdbcTemplate, tokenId, tokenSecret, userId, Active, User, objectMapper
				.writeValueAsString(BasicSecurityPolicy.builder().withNodeIds(allowedNodeIds).build()));

		final CloudIntegrationConfiguration integration = createIntegration(userId);
		final CloudDatumStreamMappingConfiguration mapping = createDatumStreamMapping(userId,
				integration.getConfigId());

		// associate mapping with datum streams using allowed node IDs
		for ( Long nodeId : allowedNodeIds ) {
			createDatumStream(userId, nodeId, mapping.getConfigId());
		}

		saveTokenWithDatumStreams(tokenId);

		// WHEN
		final Instant now = Instant.now();

		// WHEN
		// @formatter:off
		final Snws2AuthorizationBuilder auth = new Snws2AuthorizationBuilder(tokenId)
				.method(HttpMethod.DELETE.name())
				.host("localhost")
				.path("/api/v1/sec/user/c2c/datum-stream-mappings/%d".formatted(mapping.getConfigId()))
				.useSnDate(true).date(now)
				.saveSigningKey(tokenSecret);
		final String authHeader = auth.build();

		final String result = mvc.perform(
				delete("/api/v1/sec/user/c2c/datum-stream-mappings/%d".formatted(mapping.getConfigId()))
				.header(HttpHeaders.AUTHORIZATION, authHeader)
				.header(SN_DATE_HEADER, AUTHORIZATION_DATE_HEADER_FORMATTER.format(now))
				.accept(MediaType.APPLICATION_JSON)
			)
			.andExpect(status().isOk())
			.andExpect(content().contentType(MediaType.APPLICATION_JSON))
			.andReturn()
			.getResponse()
			.getContentAsString()
			;

		then(result)
			.asInstanceOf(JSON)
			.isObject()
			.as("Success result")
			.containsEntry("success", true)
			.node("data")
			.as("No data returned on delete")
			.isAbsent()
			;
		// @formatter:on
	}

	@Test
	public void deleteDatumStreamMapping_asRestrictedToken_denied_datumStreamNodeIdsNotAllInPolicy()
			throws Exception {
		// GIVEN
		final List<Long> nodeIds = createUserNodes(3);
		final Set<Long> allowedNodeIds = Set.of(nodeIds.get(0), nodeIds.get(2));

		final String tokenId = randomString(20);
		final String tokenSecret = randomString();
		insertSecurityToken(jdbcTemplate, tokenId, tokenSecret, userId, Active, User, objectMapper
				.writeValueAsString(BasicSecurityPolicy.builder().withNodeIds(allowedNodeIds).build()));

		final CloudIntegrationConfiguration integration = createIntegration(userId);
		final CloudDatumStreamMappingConfiguration mapping = createDatumStreamMapping(userId,
				integration.getConfigId());

		// associate mapping with datum streams using allowed node IDs
		for ( Long nodeId : allowedNodeIds ) {
			createDatumStream(userId, nodeId, mapping.getConfigId());
		}

		// add mapping to datum stream with NOT allowed node ID
		createDatumStream(userId, nodeIds.get(1), mapping.getConfigId());

		saveTokenWithDatumStreams(tokenId);

		// WHEN
		final Instant now = Instant.now();

		// WHEN
		// @formatter:off
		final Snws2AuthorizationBuilder auth = new Snws2AuthorizationBuilder(tokenId)
				.method(HttpMethod.DELETE.name())
				.host("localhost")
				.path("/api/v1/sec/user/c2c/datum-stream-mappings/%d".formatted(mapping.getConfigId()))
				.useSnDate(true).date(now)
				.saveSigningKey(tokenSecret);
		final String authHeader = auth.build();

		final String result = mvc.perform(
				delete("/api/v1/sec/user/c2c/datum-stream-mappings/%d".formatted(mapping.getConfigId()))
				.header(HttpHeaders.AUTHORIZATION, authHeader)
				.header(SN_DATE_HEADER, AUTHORIZATION_DATE_HEADER_FORMATTER.format(now))
				.accept(MediaType.APPLICATION_JSON)
			)
			.andExpect(status().isForbidden())
			.andExpect(content().contentType(MediaType.APPLICATION_JSON))
			.andReturn()
			.getResponse()
			.getContentAsString()
			;

		then(result)
			.asInstanceOf(JSON)
			.isObject()
			.as("Success result")
			.containsEntry("success", false)
			.node("data")
			.as("No data returned on forbidden response")
			.isAbsent()
			;
		// @formatter:on
	}

	@Test
	public void mergeServiceProperties_simple() throws Exception {
		// GIVEN
		final String tokenId = randomString(20);
		final String tokenSecret = randomString();
		insertSecurityToken(jdbcTemplate, tokenId, tokenSecret, userId, Active, User, null);

		// @formatter:off
		final Map<String, Object> initialProps = Map.of(
				"foo", "f",
				"bar", "b",
				"obj", Map.of(
						"n1", 1
					),
				"ary", List.of("a1")
			);
		// @formatter:on

		final CloudIntegrationConfiguration integration = createIntegration(userId);

		final CloudDatumStreamMappingConfiguration mapping = createDatumStreamMapping(userId,
				integration.getConfigId(), initialProps);

		// @formatter:off
		final Map<String, Object> input = Map.of(
				"bar", "B",
				"baz", "Z",
				"obj", Map.of(
						"N1", 1
					),
				"ary", List.of("A1")
			);
		// @formatter:on

		final String reqJson = objectMapper.writeValueAsString(input);

		// WHEN
		final Instant now = Instant.now();

		// THEN
		final String uriPath = "/api/v1/sec/user/c2c/datum-stream-mappings/%d/serviceProperties"
				.formatted(mapping.getConfigId());
		// @formatter:off
		final Snws2AuthorizationBuilder auth = new Snws2AuthorizationBuilder(tokenId)
				.method(HttpMethod.PATCH.name())
				.host("localhost")
				.path(uriPath)
				.contentType(MediaType.APPLICATION_JSON_VALUE + ";charset=UTF-8")
				.contentSha256(DigestUtils.sha256(reqJson))
				.useSnDate(true).date(now)
				.saveSigningKey(tokenSecret);
		final String authHeader = auth.build();

		final String result = mvc.perform(
				patch(uriPath)
				.header(HttpHeaders.AUTHORIZATION, authHeader)
				.header(SN_DATE_HEADER, AUTHORIZATION_DATE_HEADER_FORMATTER.format(now))
				.accept(MediaType.APPLICATION_JSON)
				.content(reqJson)
				.contentType(MediaType.APPLICATION_JSON)
			)
			.andExpect(status().isOk())
			.andExpect(content().contentType(MediaType.APPLICATION_JSON))
			.andReturn()
			.getResponse()
			.getContentAsString()
			;

		then(result)
			.asInstanceOf(JSON)
			.isObject()
			.as("Success result")
			.containsEntry("success", true)
			.node("data")
			.isObject()
			.hasSize(5)
			.contains(
				entry("foo", "f"),
				entry("bar", "B"),
				entry("baz", "Z")
			)
			.hasEntrySatisfying("obj", obj -> {
				then(obj)
					.asInstanceOf(JSON)
					.isObject()
					.hasSize(1)
					.containsEntry("N1", 1)
					;
			})
			.hasEntrySatisfying("ary", obj -> {
				then(obj)
					.asInstanceOf(JSON)
					.isArray()
					.hasSize(1)
					.containsExactly("A1")
					;
			})
			;
		// @formatter:on
	}

	@Test
	public void mergeServiceProperties_recursive() throws Exception {
		// GIVEN
		final MergeMode mode = MergeMode.RecursiveObjects;
		final String tokenId = randomString(20);
		final String tokenSecret = randomString();
		insertSecurityToken(jdbcTemplate, tokenId, tokenSecret, userId, Active, User, null);

		// @formatter:off
		final Map<String, Object> initialProps = Map.of(
				"foo", "f",
				"bar", "b",
				"obj", Map.of(
						"n1", 1
					),
				"ary", List.of("a1")
			);
		// @formatter:on

		final CloudIntegrationConfiguration integration = createIntegration(userId);

		final CloudDatumStreamMappingConfiguration mapping = createDatumStreamMapping(userId,
				integration.getConfigId(), initialProps);

		// @formatter:off
		final Map<String, Object> input = Map.of(
				"bar", "B",
				"baz", "Z",
				"obj", Map.of(
						"N1", 1
					),
				"ary", List.of("A1")
			);
		// @formatter:on

		final String reqJson = objectMapper.writeValueAsString(input);

		// WHEN
		final Instant now = Instant.now();

		// THEN
		final String uriPath = "/api/v1/sec/user/c2c/datum-stream-mappings/%d/serviceProperties"
				.formatted(mapping.getConfigId());
		// @formatter:off
		final Snws2AuthorizationBuilder auth = new Snws2AuthorizationBuilder(tokenId)
				.method(HttpMethod.PATCH.name())
				.host("localhost")
				.path(uriPath)
				.queryParams(Map.of("mode", mode.name()))
				.contentType(MediaType.APPLICATION_JSON_VALUE + ";charset=UTF-8")
				.contentSha256(DigestUtils.sha256(reqJson))
				.useSnDate(true).date(now)
				.saveSigningKey(tokenSecret);
		final String authHeader = auth.build();

		final String result = mvc.perform(
				patch(uriPath)
				.queryParam("mode", mode.name())
				.header(HttpHeaders.AUTHORIZATION, authHeader)
				.header(SN_DATE_HEADER, AUTHORIZATION_DATE_HEADER_FORMATTER.format(now))
				.accept(MediaType.APPLICATION_JSON)
				.content(reqJson)
				.contentType(MediaType.APPLICATION_JSON)
			)
			.andExpect(status().isOk())
			.andExpect(content().contentType(MediaType.APPLICATION_JSON))
			.andReturn()
			.getResponse()
			.getContentAsString()
			;

		then(result)
			.asInstanceOf(JSON)
			.isObject()
			.as("Success result")
			.containsEntry("success", true)
			.node("data")
			.isObject()
			.hasSize(5)
			.contains(
				entry("foo", "f"),
				entry("bar", "B"),
				entry("baz", "Z")
			)
			.hasEntrySatisfying("obj", obj -> {
				then(obj)
					.asInstanceOf(JSON)
					.isObject()
					.hasSize(2)
					.as("Object is recursively merged")
					.containsOnly(
						entry("n1", 1),
						entry("N1", 1)
					)
					;
			})
			.hasEntrySatisfying("ary", obj -> {
				then(obj)
					.asInstanceOf(JSON)
					.isArray()
					.hasSize(1)
					.as("Array is replaced")
					.containsExactly("A1")
					;
			})
			;
		// @formatter:on
	}

	@Test
	public void mergeServiceProperties_recursiveArrays() throws Exception {
		// GIVEN
		final MergeMode mode = MergeMode.RecursiveObjectsAndArrays;
		final String tokenId = randomString(20);
		final String tokenSecret = randomString();
		insertSecurityToken(jdbcTemplate, tokenId, tokenSecret, userId, Active, User, null);

		// @formatter:off
		final Map<String, Object> initialProps = Map.of(
				"foo", "f",
				"bar", "b",
				"obj", Map.of(
						"n1", 1
					),
				"ary", List.of("a1")
			);
		// @formatter:on

		final CloudIntegrationConfiguration integration = createIntegration(userId);

		final CloudDatumStreamMappingConfiguration mapping = createDatumStreamMapping(userId,
				integration.getConfigId(), initialProps);

		// @formatter:off
		final Map<String, Object> input = Map.of(
				"bar", "B",
				"baz", "Z",
				"obj", Map.of(
						"N1", 1
					),
				"ary", List.of("A1")
			);
		// @formatter:on

		final String reqJson = objectMapper.writeValueAsString(input);

		// WHEN
		final Instant now = Instant.now();

		// THEN
		final String uriPath = "/api/v1/sec/user/c2c/datum-stream-mappings/%s/serviceProperties"
				.formatted(mapping.getConfigId());
		// @formatter:off
		final Snws2AuthorizationBuilder auth = new Snws2AuthorizationBuilder(tokenId)
				.method(HttpMethod.PATCH.name())
				.host("localhost")
				.path(uriPath)
				.queryParams(Map.of("mode", mode.name()))
				.contentType(MediaType.APPLICATION_JSON_VALUE + ";charset=UTF-8")
				.contentSha256(DigestUtils.sha256(reqJson))
				.useSnDate(true).date(now)
				.saveSigningKey(tokenSecret);
		final String authHeader = auth.build();

		final String result = mvc.perform(
				patch(uriPath)
				.queryParam("mode", mode.name())
				.header(HttpHeaders.AUTHORIZATION, authHeader)
				.header(SN_DATE_HEADER, AUTHORIZATION_DATE_HEADER_FORMATTER.format(now))
				.accept(MediaType.APPLICATION_JSON)
				.content(reqJson)
				.contentType(MediaType.APPLICATION_JSON)
			)
			.andExpect(status().isOk())
			.andExpect(content().contentType(MediaType.APPLICATION_JSON))
			.andReturn()
			.getResponse()
			.getContentAsString()
			;

		then(result)
			.asInstanceOf(JSON)
			.isObject()
			.as("Success result")
			.containsEntry("success", true)
			.node("data")
			.isObject()
			.hasSize(5)
			.contains(
				entry("foo", "f"),
				entry("bar", "B"),
				entry("baz", "Z")
			)
			.hasEntrySatisfying("obj", obj -> {
				then(obj)
					.asInstanceOf(JSON)
					.isObject()
					.hasSize(2)
					.as("Object is recursively merged")
					.containsOnly(
						entry("n1", 1),
						entry("N1", 1)
					)
					;
			})
			.hasEntrySatisfying("ary", obj -> {
				then(obj)
					.asInstanceOf(JSON)
					.isArray()
					.hasSize(2)
					.as("Array is recursively merged")
					.containsExactly("a1", "A1")
					;
			})
			;
		// @formatter:on
	}

}
