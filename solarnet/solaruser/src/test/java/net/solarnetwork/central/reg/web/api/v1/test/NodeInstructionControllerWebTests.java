/* ==================================================================
 * NodeInstructionControllerTests.java - 31/05/2025 2:23:16 pm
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
import static net.solarnetwork.central.test.CommonDbTestUtils.insertSecurityToken;
import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static net.solarnetwork.central.test.CommonTestUtils.randomString;
import static net.solarnetwork.codec.jackson.JsonUtils.getJSONString;
import static net.solarnetwork.security.AuthorizationUtils.AUTHORIZATION_DATE_HEADER_FORMATTER;
import static net.solarnetwork.security.AuthorizationUtils.SN_DATE_HEADER;
import static org.assertj.core.api.BDDAssertions.from;
import static org.assertj.core.api.BDDAssertions.then;
import static org.assertj.core.api.BDDAssertions.thenObject;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.asyncDispatch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import java.net.URI;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.apache.commons.codec.digest.DigestUtils;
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
import org.springframework.mock.web.MockAsyncContext;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.userdetails.User;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import jakarta.servlet.AsyncEvent;
import jakarta.servlet.AsyncListener;
import net.solarnetwork.central.domain.UserLongCompositePK;
import net.solarnetwork.central.instructor.dao.NodeInstructionDao;
import net.solarnetwork.central.instructor.domain.NodeInstruction;
import net.solarnetwork.central.reg.web.api.v1.NodeInstructionController;
import net.solarnetwork.central.security.AuthenticatedToken;
import net.solarnetwork.central.security.SecurityTokenStatus;
import net.solarnetwork.central.security.SecurityTokenType;
import net.solarnetwork.central.test.AbstractJUnit5CentralTransactionalTest;
import net.solarnetwork.central.test.security.WithMockSecurityUser;
import net.solarnetwork.codec.jackson.CborUtils;
import net.solarnetwork.domain.BasicSecurityPolicy;
import net.solarnetwork.domain.InstructionStatus.InstructionState;
import net.solarnetwork.security.Snws2AuthorizationBuilder;
import net.solarnetwork.util.DateUtils;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * Web API level integration tests for the {@link NodeInstructionController}
 * class.
 *
 * @author matt
 * @version 1.2
 */
@SpringBootTest
@AutoConfigureMockMvc
public class NodeInstructionControllerWebTests extends AbstractJUnit5CentralTransactionalTest {

	private static final Long TEST_USER_ID = 1L;
	private static final String TEST_EMAIL = "test1@localhost";
	private static final String TEST_TOKEN_SECRET = randomString();

	private static final Clock clock = Clock.tickMillis(ZoneOffset.UTC);

	@Autowired
	private NodeInstructionDao nodeInstructionDao;

	@Autowired
	private ObjectMapper objectMapper;

	@Autowired
	private MockMvc mvc;

	private Long nodeId;

	@BeforeEach
	public void setup() {
		setupTestUser(TEST_USER_ID, TEST_EMAIL);
		nodeId = randomLong();
		setupTestLocation();
		setupTestNode(nodeId);
		setupTestUserNode(TEST_USER_ID, nodeId);
	}

	private Long setupTestUserNode(final Long userId) {
		final Long nodeId = randomLong();
		setupTestNode(nodeId);
		setupTestUserNode(userId, nodeId);
		return nodeId;
	}

	private UserLongCompositePK setupTestUserAndNode() {
		final Long userId = randomLong();
		setupTestUser(userId, userId + "@localhost");
		final Long nodeId = setupTestUserNode(userId);
		return new UserLongCompositePK(userId, nodeId);
	}

	/**
	 * Get an authentication for a token that is limited to the test node.
	 */
	private Authentication limitedToken() {
		final var authorities = AuthorityUtils.createAuthorityList("ROLE_USER");
		final var principal = new AuthenticatedToken(new User(randomString(20), "", authorities),
				SecurityTokenType.User, TEST_USER_ID,
				BasicSecurityPolicy.builder().withNodeIds(Set.of(nodeId)).build());
		return new UsernamePasswordAuthenticationToken(principal, "", authorities);
	}

	private int instructionCount() {
		return jdbcTemplate.queryForObject(
				"SELECT count(*) FROM solarnet.sn_node_instruction WHERE node_id = ?", Integer.class,
				nodeId);
	}

	/**
	 * An OSCP instruction sends a message about any group of the account, so a
	 * token whose policy has the node is denied, too.
	 */
	@ParameterizedTest
	@CsvSource(delimiter = '|', textBlock = """
			/add?nodeId=$node&topic=OSCP_v20        |
			/add/OSCP_v20?nodeId=$node              |
			/add?nodeIds=$node&topic=OSCP_v20       |
			/add/OSCP_v20?nodeIds=$node             |
			/add                                    | {"nodeId":$node,"topic":"OSCP_v20"}
			/exec?nodeId=$node&topic=OSCP_v20       |
			/exec/OSCP_v20?nodeIds=$node            |
			/exec                                   | {"nodeId":$node,"topic":"OSCP_v20"}
			""")
	public void queue_oscp_limitedToken_denied(String path, @Nullable String json) throws Exception {
		// GIVEN
		final MockHttpServletRequestBuilder req = post(
				URI.create("/api/v1/sec/instr" + path.replace("$node", nodeId.toString())))
						.contentType(json != null ? MediaType.APPLICATION_JSON
								: MediaType.APPLICATION_FORM_URLENCODED)
						.accept(MediaType.APPLICATION_JSON).with(csrf())
						.with(authentication(limitedToken()));
		if ( json != null ) {
			req.content(json.replace("$node", nodeId.toString()));
		}

		// WHEN
		mvc.perform(req).andExpect(status().isForbidden());

		// THEN
		then(instructionCount()).as("No instruction saved").isZero();
	}

	@Test
	public void queue_otherTopic_limitedToken_allowed() throws Exception {
		// WHEN
		mvc.perform(post("/api/v1/sec/instr/add/SetControlParameter").param("nodeId", nodeId.toString())
				.contentType(MediaType.APPLICATION_FORM_URLENCODED).accept(MediaType.APPLICATION_JSON)
				.with(csrf()).with(authentication(limitedToken()))).andExpect(status().isOk());

		// THEN
		then(instructionCount()).as("Instruction saved").isOne();
	}

	@Test
	@WithMockSecurityUser
	public void viewInstruction() throws Exception {
		// GIVEN
		NodeInstruction ni = new NodeInstruction(randomString(), clock.instant(), nodeId);
		ni.setCreated(ni.getInstruction().getInstructionDate());
		ni.getInstruction().setParams(Map.of("a", "one"));
		ni = nodeInstructionDao.get(nodeInstructionDao.save(ni));

		// WHEN
		// @formatter:off
		mvc.perform(get("/api/v1/sec/instr/view")
				.param("id", ni.getId().toString())
				.accept(MediaType.APPLICATION_JSON)
			)
			.andExpect(status().isOk())
			.andExpect(content().contentType(MediaType.APPLICATION_JSON))
			.andExpect(content().json("""
					{"success":true, "data":%s}
					""".formatted(objectMapper.writeValueAsString(ni)), JsonCompareMode.STRICT))
			;
		// @formatter:on
	}

	@Test
	public void view_asUnrestrictedToken_allowed_nodeIdInAccount() throws Exception {
		// GIVEN
		final String tokenId = randomString(20);
		insertSecurityToken(jdbcTemplate, tokenId, TEST_TOKEN_SECRET, TEST_USER_ID,
				SecurityTokenStatus.Active.name(), SecurityTokenType.User.name(), null);

		NodeInstruction ni = new NodeInstruction(randomString(), clock.instant(), nodeId);
		ni.setCreated(ni.getInstruction().getInstructionDate());
		ni.getInstruction().setParams(Map.of("a", "one"));
		ni = nodeInstructionDao.get(nodeInstructionDao.save(ni));

		// WHEN
		final Instant now = Instant.now();

		// WHEN
		// @formatter:off
		final Snws2AuthorizationBuilder auth = new Snws2AuthorizationBuilder(tokenId)
				.method(HttpMethod.GET.name())
				.host("localhost")
				.path("/api/v1/sec/instr/view")
				.queryParams(Map.of("id", ni.getId().toString()))
				.useSnDate(true).date(now)
				.saveSigningKey(TEST_TOKEN_SECRET);
		final String authHeader = auth.build();

		final String result = mvc.perform(
				get("/api/v1/sec/instr/view")
				.param("id", ni.getId().toString())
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
			.as("Data is entity object")
			.isObject()
			.as("ID assigned")
			.as("Instruction returned for given ID")
			.contains(
				entry("id", ni.getId())
			)
			;
		// @formatter:on
	}

	@Test
	public void view_asUnrestrictedToken_deined_nodeIdNotInAccount() throws Exception {
		// GIVEN
		final UserLongCompositePK otherUserNode = setupTestUserAndNode();

		final String tokenId = randomString(20);
		insertSecurityToken(jdbcTemplate, tokenId, TEST_TOKEN_SECRET, TEST_USER_ID,
				SecurityTokenStatus.Active.name(), SecurityTokenType.User.name(), null);

		NodeInstruction ni = new NodeInstruction(randomString(), clock.instant(),
				otherUserNode.getEntityId());
		ni.setCreated(ni.getInstruction().getInstructionDate());
		ni.getInstruction().setParams(Map.of("a", "one"));
		ni = nodeInstructionDao.get(nodeInstructionDao.save(ni));

		// WHEN
		final Instant now = Instant.now();

		// WHEN
		// @formatter:off
		final Snws2AuthorizationBuilder auth = new Snws2AuthorizationBuilder(tokenId)
				.method(HttpMethod.GET.name())
				.host("localhost")
				.path("/api/v1/sec/instr/view")
				.queryParams(Map.of("id", ni.getId().toString()))
				.useSnDate(true).date(now)
				.saveSigningKey(TEST_TOKEN_SECRET);
		final String authHeader = auth.build();

		final String result = mvc.perform(
				get("/api/v1/sec/instr/view")
				.param("id", ni.getId().toString())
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
			.as("No data on forbidden response")
			.isAbsent()
			;
		// @formatter:on
	}

	@Test
	public void view_asRestrictedToken_allowed_nodeIdInPolicy() throws Exception {
		// GIVEN
		final String tokenId = randomString(20);
		insertSecurityToken(jdbcTemplate, tokenId, TEST_TOKEN_SECRET, TEST_USER_ID,
				SecurityTokenStatus.Active.name(), SecurityTokenType.User.name(),
				getJSONString(BasicSecurityPolicy.builder().withNodeIds(Set.of(nodeId)).build()));

		NodeInstruction ni = new NodeInstruction(randomString(), clock.instant(), nodeId);
		ni.setCreated(ni.getInstruction().getInstructionDate());
		ni.getInstruction().setParams(Map.of("a", "one"));
		ni = nodeInstructionDao.get(nodeInstructionDao.save(ni));

		final Long nodeId2 = randomLong();
		setupTestNode(nodeId2);
		setupTestUserNode(TEST_USER_ID, nodeId2);

		NodeInstruction ni2 = new NodeInstruction(randomString(), clock.instant(), nodeId2);
		ni2.setCreated(ni2.getInstruction().getInstructionDate());
		ni2.getInstruction().setParams(Map.of("a", "one"));
		ni2 = nodeInstructionDao.get(nodeInstructionDao.save(ni2));

		// WHEN
		final Instant now = Instant.now();

		// WHEN
		// @formatter:off
		final Snws2AuthorizationBuilder auth = new Snws2AuthorizationBuilder(tokenId)
				.method(HttpMethod.GET.name())
				.host("localhost")
				.path("/api/v1/sec/instr/view")
				.queryParams(Map.of("id", ni.getId().toString()))
				.useSnDate(true).date(now)
				.saveSigningKey(TEST_TOKEN_SECRET);
		final String authHeader = auth.build();

		final String result = mvc.perform(
				get("/api/v1/sec/instr/view")
				.param("id", ni.getId().toString())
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
			.as("Data is entity object")
			.isObject()
			.as("Instruction returned for given ID")
			.contains(
				entry("id", ni.getId())
			)
			;
	}

	@Test
	public void view_asRestrictedToken_deined_nodeIdNotInPolicy() throws Exception {
		// GIVEN
		final String tokenId = randomString(20);
		insertSecurityToken(jdbcTemplate, tokenId, TEST_TOKEN_SECRET, TEST_USER_ID,
				SecurityTokenStatus.Active.name(), SecurityTokenType.User.name(),
				getJSONString(BasicSecurityPolicy.builder().withNodeIds(Set.of(nodeId)).build()));

		NodeInstruction ni = new NodeInstruction(randomString(), clock.instant(), nodeId);
		ni.setCreated(ni.getInstruction().getInstructionDate());
		ni.getInstruction().setParams(Map.of("a", "one"));
		ni = nodeInstructionDao.get(nodeInstructionDao.save(ni));

		final Long nodeId2 = setupTestUserNode(TEST_USER_ID);

		NodeInstruction ni2 = new NodeInstruction(randomString(), clock.instant(), nodeId2);
		ni2.setCreated(ni2.getInstruction().getInstructionDate());
		ni2.getInstruction().setParams(Map.of("a", "one"));
		ni2 = nodeInstructionDao.get(nodeInstructionDao.save(ni2));

		// WHEN
		final Instant now = Instant.now();

		// WHEN
		// @formatter:off
		final Snws2AuthorizationBuilder auth = new Snws2AuthorizationBuilder(tokenId)
				.method(HttpMethod.GET.name())
				.host("localhost")
				.path("/api/v1/sec/instr/view")
				.queryParams(Map.of("id", ni2.getId().toString()))
				.useSnDate(true).date(now)
				.saveSigningKey(TEST_TOKEN_SECRET);
		final String authHeader = auth.build();

		final String result = mvc.perform(
				get("/api/v1/sec/instr/view")
				.param("id", ni2.getId().toString())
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
			.as("No data on forbidden response")
			.isAbsent()
			;
		// @formatter:on
	}

	@Test
	@WithMockSecurityUser
	public void addInstruction() throws Exception {
		// GIVEN
		NodeInstruction ni = new NodeInstruction(randomString(), clock.instant(), nodeId);
		ni.setCreated(ni.getInstruction().getInstructionDate());
		ni.getInstruction().setParams(Map.of("a", "one"));
		ni = nodeInstructionDao.get(nodeInstructionDao.save(ni));

		// WHEN
		// @formatter:off
		mvc.perform(post("/api/v1/sec/instr/add/Test")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"nodeId":%d,"params":{"a":"one"}}
						""".formatted(nodeId))
				.accept(MediaType.APPLICATION_JSON)
				.with(csrf())
			)
			.andExpect(status().isOk())
			.andExpect(content().contentType(MediaType.APPLICATION_JSON))
			.andExpect(jsonPath("$.success", is(true)))
			.andExpect(jsonPath("$.data.id", is(notNullValue())))
			.andExpect(jsonPath("$.data.nodeId", is(nodeId)))
			.andExpect(jsonPath("$.data.topic", is("Test")))
			.andExpect(jsonPath("$.data.parameters.length()", is(1)))
			.andExpect(jsonPath("$.data.parameters[0].name", is("a")))
			.andExpect(jsonPath("$.data.parameters[0].value", is("one")))
			;
		// @formatter:on
	}

	@Test
	public void add_asUnrestrictedToken_allowed_nodeIdInAccount() throws Exception {
		// GIVEN
		final String tokenId = randomString(20);
		insertSecurityToken(jdbcTemplate, tokenId, TEST_TOKEN_SECRET, TEST_USER_ID,
				SecurityTokenStatus.Active.name(), SecurityTokenType.User.name(), null);

		// WHEN
		final Instant now = Instant.now();
		final String reqJson = """
				{"nodeId":%d,"params":{"a":"one"}}
				""".formatted(nodeId);

		// WHEN
		// @formatter:off
		final Snws2AuthorizationBuilder auth = new Snws2AuthorizationBuilder(tokenId)
				.method(HttpMethod.POST.name())
				.host("localhost")
				.path("/api/v1/sec/instr/add/Test")
				.contentType(MediaType.APPLICATION_JSON_VALUE + ";charset=UTF-8")
				.contentSha256(DigestUtils.sha256(reqJson))
				.useSnDate(true).date(now)
				.saveSigningKey(TEST_TOKEN_SECRET);
		final String authHeader = auth.build();

		final String result = mvc.perform(
				post("/api/v1/sec/instr/add/Test")
				.header(HttpHeaders.AUTHORIZATION, authHeader)
				.header(SN_DATE_HEADER, AUTHORIZATION_DATE_HEADER_FORMATTER.format(now))
				.accept(MediaType.APPLICATION_JSON)
				.contentType(MediaType.APPLICATION_JSON + ";charset=UTF-8")
				.content(reqJson)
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
			.as("Data is entity object")
			.isObject()
			.as("ID assigned")
			.containsKey("id")
			.contains(
				entry("nodeId", nodeId),
				entry("topic", "Test")
			)
			.node("parameters")
			.as("Parameters encoded as array of objects")
			.isArray()
			.as("One parameter encoded")
			.hasSize(1)
			.element(0)
			.as("Parameter is object")
			.isObject()
			.as("Parameter values from input")
			.containsExactly(
				entry("name", "a"),
				entry("value", "one")
			)
			;
		// @formatter:on
	}

	@Test
	public void add_asUnrestrictedToken_deined_nodeIdNodeInAccount() throws Exception {
		// GIVEN
		final String tokenId = randomString(20);
		insertSecurityToken(jdbcTemplate, tokenId, TEST_TOKEN_SECRET, TEST_USER_ID,
				SecurityTokenStatus.Active.name(), SecurityTokenType.User.name(), null);

		final UserLongCompositePK otherUserNode = setupTestUserAndNode();

		// WHEN
		final Instant now = Instant.now();
		final String reqJson = """
				{"nodeId":%d,"params":{"a":"one"}}
				""".formatted(otherUserNode.getEntityId());

		// WHEN
		// @formatter:off
		final Snws2AuthorizationBuilder auth = new Snws2AuthorizationBuilder(tokenId)
				.method(HttpMethod.POST.name())
				.host("localhost")
				.path("/api/v1/sec/instr/add/Test")
				.contentType(MediaType.APPLICATION_JSON_VALUE + ";charset=UTF-8")
				.contentSha256(DigestUtils.sha256(reqJson))
				.useSnDate(true).date(now)
				.saveSigningKey(TEST_TOKEN_SECRET);
		final String authHeader = auth.build();

		final String result = mvc.perform(
				post("/api/v1/sec/instr/add/Test")
				.header(HttpHeaders.AUTHORIZATION, authHeader)
				.header(SN_DATE_HEADER, AUTHORIZATION_DATE_HEADER_FORMATTER.format(now))
				.accept(MediaType.APPLICATION_JSON)
				.contentType(MediaType.APPLICATION_JSON + ";charset=UTF-8")
				.content(reqJson)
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
			.as("No data on forbidden response")
			.isAbsent()
			;
		// @formatter:on
	}

	@Test
	public void add_restrictedToken_allowed_nodeIdInPolicy() throws Exception {
		// GIVEN
		final String tokenId = randomString(20);
		insertSecurityToken(jdbcTemplate, tokenId, TEST_TOKEN_SECRET, TEST_USER_ID,
				SecurityTokenStatus.Active.name(), SecurityTokenType.User.name(),
				getJSONString(BasicSecurityPolicy.builder().withNodeIds(Set.of(nodeId)).build()));

		// WHEN
		final Instant now = Instant.now();
		final String reqJson = """
				{"nodeId":%d,"params":{"a":"one"}}
				""".formatted(nodeId);

		// WHEN
		// @formatter:off
		final Snws2AuthorizationBuilder auth = new Snws2AuthorizationBuilder(tokenId)
				.method(HttpMethod.POST.name())
				.host("localhost")
				.path("/api/v1/sec/instr/add/Test")
				.contentType(MediaType.APPLICATION_JSON_VALUE + ";charset=UTF-8")
				.contentSha256(DigestUtils.sha256(reqJson))
				.useSnDate(true).date(now)
				.saveSigningKey(TEST_TOKEN_SECRET);
		final String authHeader = auth.build();

		final String result = mvc.perform(
				post("/api/v1/sec/instr/add/Test")
				.header(HttpHeaders.AUTHORIZATION, authHeader)
				.header(SN_DATE_HEADER, AUTHORIZATION_DATE_HEADER_FORMATTER.format(now))
				.accept(MediaType.APPLICATION_JSON)
				.contentType(MediaType.APPLICATION_JSON + ";charset=UTF-8")
				.content(reqJson)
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
			.as("Data is entity object")
			.isObject()
			.as("ID assigned")
			.containsKey("id")
			.contains(
				entry("nodeId", nodeId),
				entry("topic", "Test")
			)
			.node("parameters")
			.as("Parameters encoded as array of objects")
			.isArray()
			.as("One parameter encoded")
			.hasSize(1)
			.element(0)
			.as("Parameter is object")
			.isObject()
			.as("Parameter values from input")
			.containsExactly(
				entry("name", "a"),
				entry("value", "one")
			)
			;
		// @formatter:on
	}

	@Test
	public void add_restrictedToken_deined_nodeIdNotInPolicy() throws Exception {
		// GIVEN
		final String tokenId = randomString(20);
		insertSecurityToken(jdbcTemplate, tokenId, TEST_TOKEN_SECRET, TEST_USER_ID,
				SecurityTokenStatus.Active.name(), SecurityTokenType.User.name(),
				getJSONString(BasicSecurityPolicy.builder().withNodeIds(Set.of(nodeId)).build()));

		final Long otherNodeId = setupTestUserNode(TEST_USER_ID);

		final Instant now = Instant.now();
		final String reqJson = """
				{"nodeId":%d,"params":{"a":"one"}}
				""".formatted(otherNodeId);

		// WHEN
		// @formatter:off
		final Snws2AuthorizationBuilder auth = new Snws2AuthorizationBuilder(tokenId)
				.method(HttpMethod.POST.name())
				.host("localhost")
				.path("/api/v1/sec/instr/add/Test")
				.contentType(MediaType.APPLICATION_JSON_VALUE + ";charset=UTF-8")
				.contentSha256(DigestUtils.sha256(reqJson))
				.useSnDate(true).date(now)
				.saveSigningKey(TEST_TOKEN_SECRET);
		final String authHeader = auth.build();

		final String result = mvc.perform(
				post("/api/v1/sec/instr/add/Test")
				.header(HttpHeaders.AUTHORIZATION, authHeader)
				.header(SN_DATE_HEADER, AUTHORIZATION_DATE_HEADER_FORMATTER.format(now))
				.accept(MediaType.APPLICATION_JSON)
				.contentType(MediaType.APPLICATION_JSON + ";charset=UTF-8")
				.content(reqJson)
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
			.as("No data on forbidden response")
			.isAbsent()
			;
		// @formatter:on
	}

	@Test
	@WithMockSecurityUser
	public void add_SolarSSH() throws Exception {
		// GIVEN
		final String reqBody = """
				parameters[0].name=host&parameters[0].value=ssh.solarnetwork.net&parameters[1].name=user&parameters[1].value=1442d538-ee1a-4057-a158-e5638b9ecb26&parameters[2].name=port&parameters[2].value=8022&parameters[3].name=rport&parameters[3].value=43342&nodeId=%d&topic=StartRemoteSsh
				"""
				.formatted(nodeId);

		// WHEN
		// @formatter:off
		final String result = mvc.perform(
			post("/api/v1/sec/instr/add")
				.accept(MediaType.APPLICATION_JSON)
				.contentType(MediaType.APPLICATION_FORM_URLENCODED_VALUE)
				.content(reqBody)
				.accept(MediaType.APPLICATION_JSON)
				.with(csrf())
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
			.as("Data is instruction")
			.isObject()
			;
		// @formatter:on
	}

	private NodeInstruction saveInstruction(Long nodeId, InstructionState state) {
		final NodeInstruction instr = new NodeInstruction(randomString(), clock.instant(), nodeId);
		instr.setCreated(instr.getInstruction().getInstructionDate());
		instr.getInstruction().setState(state);
		return nodeInstructionDao.get(nodeInstructionDao.save(instr));
	}

	private InstructionState instructionState(NodeInstruction instr) {
		return InstructionState.valueOf(jdbcTemplate.queryForObject(
				"SELECT deliver_state::text FROM solarnet.sn_node_instruction WHERE id = ?",
				String.class, instr.getId()));
	}

	private void thenIsUnknownObject(MockHttpServletRequestBuilder request) throws Exception {
		// @formatter:off
		mvc.perform(request
				.accept(MediaType.APPLICATION_JSON)
			)
			.andExpect(status().isForbidden())
			.andExpect(jsonPath("$.success", is(false)))
			.andExpect(jsonPath("$.message", is("UNKNOWN_OBJECT")))
			;
		// @formatter:on
	}

	@Test
	@WithMockSecurityUser
	public void viewInstruction_unknown() throws Exception {
		thenIsUnknownObject(get("/api/v1/sec/instr/view").param("id", randomLong().toString()));
	}

	@Test
	@WithMockSecurityUser
	public void updateState_unknown() throws Exception {
		thenIsUnknownObject(post("/api/v1/sec/instr/updateState").param("id", randomLong().toString())
				.param("state", "Declined"));
	}

	@Test
	@WithMockSecurityUser
	public void updateState() throws Exception {
		// GIVEN
		final NodeInstruction instr = saveInstruction(nodeId, InstructionState.Queued);
		final NodeInstruction other = saveInstruction(nodeId, InstructionState.Queued);

		// WHEN
		// @formatter:off
		mvc.perform(post("/api/v1/sec/instr/updateState")
				.param("id", instr.getId().toString())
				.param("state", "Declined")
				.accept(MediaType.APPLICATION_JSON)
			)
			.andExpect(status().isOk())
			.andExpect(content().json("{\"success\":true}", JsonCompareMode.STRICT))
			;

		// THEN
		then(instructionState(instr))
			.as("State updated")
			.isEqualTo(InstructionState.Declined)
			;
		then(instructionState(other))
			.as("Other instruction unchanged")
			.isEqualTo(InstructionState.Queued)
			;
		// @formatter:on
	}

	@Test
	@WithMockSecurityUser
	public void updateState_idAndIds() throws Exception {
		// GIVEN
		final NodeInstruction one = saveInstruction(nodeId, InstructionState.Queued);
		final NodeInstruction two = saveInstruction(nodeId, InstructionState.Queued);
		final NodeInstruction three = saveInstruction(nodeId, InstructionState.Queued);

		// WHEN
		// @formatter:off
		mvc.perform(post("/api/v1/sec/instr/updateState")
				.param("id", one.getId().toString())
				.param("ids", two.getId() + "," + three.getId() + "," + randomLong())
				.param("state", "Declined")
				.accept(MediaType.APPLICATION_JSON)
			)
			.andExpect(status().isOk())
			.andExpect(content().json("{\"success\":true}", JsonCompareMode.STRICT))
			;

		// THEN
		then(List.of(one, two, three))
			.as("The list of IDs takes precedence over the single ID")
			.extracting(this::instructionState)
			.containsExactly(InstructionState.Queued, InstructionState.Declined,
					InstructionState.Declined)
			;
		// @formatter:on
	}

	@ParameterizedTest
	@ValueSource(strings = { "id", "ids", "instructionId" })
	@WithMockSecurityUser
	public void updateState_statusDate(String parameter) throws Exception {
		// GIVEN
		final Instant ts = clock.instant().minusSeconds(3600);
		final Map<InstructionState, NodeInstruction> instructions = new EnumMap<>(
				InstructionState.class);
		for ( InstructionState state : List.of(InstructionState.Queued, InstructionState.Declined) ) {
			final NodeInstruction instr = new NodeInstruction(randomString(), ts, nodeId);
			instr.getInstruction().setState(state);
			instr.getInstruction().setStatusDate(ts);
			instructions.put(state, nodeInstructionDao.get(nodeInstructionDao.save(instr)));
		}

		// @formatter:off
		for ( NodeInstruction instr : instructions.values() ) {
			// WHEN
			mvc.perform(post("/api/v1/sec/instr/updateState")
					.param(parameter, instr.getId().toString())
					.param("state", "Declined")
					.accept(MediaType.APPLICATION_JSON)
				)
				.andExpect(status().isOk())
				;
		}

		// THEN
		then(statusDate(instructions.get(InstructionState.Queued)))
			.as("Status date updated with the state")
			.isAfter(ts)
			;
		then(statusDate(instructions.get(InstructionState.Declined)))
			.as("Status date unchanged as the state did not change")
			.isEqualTo(ts)
			;
		// @formatter:on
	}

	private Instant statusDate(NodeInstruction instr) throws Exception {
		final byte[] result = mvc
				.perform(get("/api/v1/sec/instr/view").param("id", instr.getId().toString())
						.accept(MediaType.APPLICATION_JSON))
				.andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
		return DateUtils.ISO_DATE_TIME_ALT_UTC.parse(
				objectMapper.readTree(result).path("data").path("statusDate").stringValue(),
				Instant::from);
	}

	/**
	 * Update the state of instructions matching criteria to {@code Declined},
	 * and get the IDs of those that were updated.
	 */
	private List<Long> performDecline(Map<String, ?> criteria) throws Exception {
		final var request = post("/api/v1/sec/instr/updateState").param("state", "Declined")
				.accept(MediaType.APPLICATION_JSON);
		criteria.forEach((name, value) -> request.param(name, value.toString()));
		// @formatter:off
		final byte[] result = mvc.perform(request)
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.success", is(true)))
			.andReturn().getResponse().getContentAsByteArray()
			;
		// @formatter:on
		return objectMapper.readTree(result).path("data").valueStream().map(JsonNode::longValue)
				.toList();
	}

	@Test
	@WithMockSecurityUser
	public void updateState_criteria_withoutStates() throws Exception {
		// GIVEN
		final Long nodeId2 = setupTestUserNode(TEST_USER_ID);
		final NodeInstruction queued = saveInstruction(nodeId, InstructionState.Queued);
		final NodeInstruction completed = saveInstruction(nodeId, InstructionState.Completed);
		final NodeInstruction declined = saveInstruction(nodeId, InstructionState.Declined);
		final NodeInstruction other = saveInstruction(nodeId2, InstructionState.Queued);

		// WHEN
		final List<Long> result = performDecline(Map.of("nodeId", nodeId));

		// THEN
		// @formatter:off
		then(result)
			.as("IDs of instructions in every other state returned")
			.containsExactlyInAnyOrder(queued.getId(), completed.getId())
			;
		then(List.of(queued, completed, declined, other))
			.as("Only instructions matching the criteria updated")
			.extracting(this::instructionState)
			.containsExactly(InstructionState.Declined, InstructionState.Declined,
					InstructionState.Declined, InstructionState.Queued)
			;
		// @formatter:on
	}

	@Test
	@WithMockSecurityUser
	public void updateState_criteria_states() throws Exception {
		// GIVEN
		final NodeInstruction queued = saveInstruction(nodeId, InstructionState.Queued);
		final NodeInstruction received = saveInstruction(nodeId, InstructionState.Received);
		final NodeInstruction completed = saveInstruction(nodeId, InstructionState.Completed);

		// WHEN
		final List<Long> result = performDecline(Map.of("states", "Queued,Received"));

		// THEN
		// @formatter:off
		then(result)
			.as("IDs of instructions in given states returned")
			.containsExactlyInAnyOrder(queued.getId(), received.getId())
			;
		then(instructionState(completed))
			.as("Instruction in other state unchanged")
			.isEqualTo(InstructionState.Completed)
			;
		// @formatter:on
	}

	@Test
	@WithMockSecurityUser
	public void updateState_criteria_instructionId() throws Exception {
		// GIVEN
		final NodeInstruction one = saveInstruction(nodeId, InstructionState.Queued);
		final NodeInstruction two = saveInstruction(nodeId, InstructionState.Queued);
		final NodeInstruction three = saveInstruction(nodeId, InstructionState.Queued);

		// WHEN
		final List<Long> result = performDecline(
				Map.of("instructionId", one.getId(), "states", "Queued,Received"));
		final List<Long> result2 = performDecline(
				Map.of("instructionId", two.getId(), "instructionIds", three.getId()));

		// THEN
		// @formatter:off
		then(result)
			.as("ID of the instruction with the given ID returned")
			.containsExactly(one.getId())
			;
		then(result2)
			.as("The list of IDs takes precedence over the single ID")
			.containsExactly(three.getId())
			;
		then(instructionState(two))
			.as("Other instruction unchanged")
			.isEqualTo(InstructionState.Queued)
			;
		// @formatter:on
	}

	@Test
	@WithMockSecurityUser
	public void updateState_criteria_nodeIdsAndDates() throws Exception {
		// GIVEN
		final Long nodeId2 = setupTestUserNode(TEST_USER_ID);
		final NodeInstruction one = saveInstruction(nodeId, InstructionState.Queued);
		final NodeInstruction two = saveInstruction(nodeId2, InstructionState.Queued);

		// WHEN
		final List<Long> before = performDecline(Map.of("endDate", "2001-01-01"));
		final List<Long> after = performDecline(Map.of("startDate", "2099-01-01"));
		final List<Long> between = performDecline(Map.of("nodeId", nodeId, "nodeIds", nodeId2,
				"startDate", "2001-01-01T00:00", "endDate", "2099-01-01T00:00"));

		// THEN
		// @formatter:off
		then(before)
			.as("No instruction before end date")
			.isEmpty()
			;
		then(after)
			.as("No instruction after start date")
			.isEmpty()
			;
		then(between)
			.as("Instruction matching all criteria updated, where node IDs take precedence over node ID")
			.containsExactly(two.getId())
			;
		then(instructionState(one))
			.as("Instruction of other node unchanged")
			.isEqualTo(InstructionState.Queued)
			;
		// @formatter:on
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|',
			textBlock = """
					                                | At least one node ID, instruction ID, state to match, start date, or end date is required.
					nodeId=                         | At least one node ID, instruction ID, state to match, start date, or end date is required.
					nodeIds=                        | The node IDs must not be empty.
					nodeIds=&states=Queued          | The node IDs must not be empty.
					instructionIds=&states=Queued   | The instruction IDs must not be empty.
					states=&nodeId=1                | The states to match must not be empty.
					states=Queued,&nodeId=1         | The states to match must not be empty.
					states=Foo&nodeId=1             | The 'states' value is not valid.
					instructionId=x&nodeId=1        | The 'instructionId' value is not valid.
					""")
	@WithMockSecurityUser
	public void updateState_criteria_invalid(String criteria, String message) throws Exception {
		// GIVEN
		final NodeInstruction instr = saveInstruction(nodeId, InstructionState.Queued);

		// WHEN
		// @formatter:off
		mvc.perform(post("/api/v1/sec/instr/updateState")
				.contentType(MediaType.APPLICATION_FORM_URLENCODED)
				.content("state=Declined" + (criteria != null ? "&" + criteria : ""))
				.accept(MediaType.APPLICATION_JSON)
			)
			.andExpect(status().isUnprocessableContent())
			.andExpect(jsonPath("$.success", is(false)))
			.andExpect(jsonPath("$.message", is(message)))
			;

		// THEN
		then(instructionState(instr))
			.as("Instruction unchanged")
			.isEqualTo(InstructionState.Queued)
			;
		// @formatter:on
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', textBlock = """
			# accept                 | response
			application/json         | application/json
			application/cbor         | application/cbor
			*/*                      | application/json
			application/cbor, */*    | application/cbor
			                         | application/json
			""")
	@WithMockSecurityUser
	public void lists(@Nullable String accept, String mediaType) throws Exception {
		// GIVEN
		final NodeInstruction one = saveInstruction(nodeId, InstructionState.Queued);
		final NodeInstruction two = saveInstruction(nodeId, InstructionState.Queued);
		final ObjectMapper mapper = (mediaType.equals(MediaType.APPLICATION_CBOR_VALUE)
				? CborUtils.CBOR_OBJECT_MAPPER
				: objectMapper);

		// @formatter:off
		for ( MockHttpServletRequestBuilder request : List.of(
				get("/api/v1/sec/instr").param("nodeId", nodeId.toString()),
				get("/api/v1/sec/instr/view").param("ids", one.getId() + "," + two.getId()),
				get("/api/v1/sec/instr/viewActive").param("nodeId", nodeId.toString()),
				get("/api/v1/sec/instr/viewPending").param("nodeIds", nodeId.toString())) ) {
			if ( accept != null ) {
				request.header(HttpHeaders.ACCEPT, accept);
			}

			// WHEN
			final byte[] result = mvc.perform(request)
				.andExpect(status().isOk())
				.andExpect(content().contentTypeCompatibleWith(mediaType))
				.andReturn().getResponse().getContentAsByteArray()
				;

			// THEN
			final JsonNode json = mapper.readTree(result);
			then(json.path("success").booleanValue())
				.as("Success returned")
				.isTrue()
				;
			then(json.path("data"))
				.as("Every instruction returned")
				.extracting(n -> n.path("id").longValue())
				.containsExactly(one.getId(), two.getId())
				;
		}
		// @formatter:on
	}

	/**
	 * Perform a request that gives an instruction, and get the response data.
	 */
	private JsonNode performQueue(MockHttpServletRequestBuilder request) throws Exception {
		MvcResult result = mvc.perform(request.accept(MediaType.APPLICATION_JSON).with(csrf()))
				.andReturn();
		if ( result.getRequest().isAsyncStarted() ) {
			result = mvc.perform(asyncDispatch(result)).andReturn();
		}
		final JsonNode json = objectMapper.readTree(result.getResponse().getContentAsByteArray());
		// @formatter:off
		thenObject(json)
			.as("Success returned")
			.returns(true, from(n -> n.path("success").booleanValue()))
			;
		// @formatter:on
		return json.path("data");
	}

	private void thenIsQueued(JsonNode instr, Long nodeId) {
		// @formatter:off
		thenObject(instr)
			.as("Instruction ID returned")
			.returns(true, from(n -> n.path("id").isNumber()))
			.as("Node ID as given")
			.returns(nodeId, from(n -> n.path("nodeId").longValue()))
			.as("Topic as given")
			.returns("Test", from(n -> n.path("topic").stringValue()))
			.as("Expiration date as given")
			.returns("2099-01-02 03:04:05Z", from(n -> n.path("expirationDate").stringValue()))
			.as("Queued")
			.returns("Queued", from(n -> n.path("state").stringValue()))
			.as("Parameters as given, without the one that has no name")
			.returns(objectMapper.readTree("""
					[{"name":"a", "value":"one"}, {"name":"a", "value":"two"}]
					"""), from(n -> n.path("parameters")))
			;
		// @formatter:on
	}

	private static MockHttpServletRequestBuilder queueForm(String uri) {
		// a topic in the path takes precedence
		return queueForm(uri, uri.contains("/Test") ? "Other" : "Test");
	}

	private static MockHttpServletRequestBuilder queueForm(String uri, String topic) {
		// @formatter:off
		return post(uri)
			.contentType(MediaType.APPLICATION_FORM_URLENCODED)
			.param("topic", topic)
			.param("expirationDate", "2099-01-02 03:04:05")
			.param("parameters[0].name", "a")
			.param("parameters[0].value", "one")
			.param("parameters[1].name", "a")
			.param("parameters[1].value", "two")
			.param("parameters[2].value", "three")
			;
		// @formatter:on
	}

	@ParameterizedTest
	@ValueSource(
			strings = { "/add", "/add/Test", "/exec?resultMaxWait=0", "/exec/Test?resultMaxWait=0" })
	@WithMockSecurityUser
	public void queue_form(String path) throws Exception {
		// WHEN
		final JsonNode result = performQueue(
				queueForm("/api/v1/sec/instr" + path).param("nodeId", nodeId.toString()));

		// THEN
		thenIsQueued(result, nodeId);
	}

	@ParameterizedTest
	@ValueSource(
			strings = { "/add", "/add/Test", "/exec?resultMaxWait=0", "/exec/Test?resultMaxWait=0" })
	@WithMockSecurityUser
	public void queue_form_nodeIds(String path) throws Exception {
		// GIVEN
		final Long nodeId2 = setupTestUserNode(TEST_USER_ID);

		// WHEN
		final JsonNode result = performQueue(queueForm("/api/v1/sec/instr" + path)
				.param("nodeId", randomLong().toString()).param("nodeIds", nodeId + "," + nodeId2));

		// THEN
		// @formatter:off
		then(result)
			.as("An instruction queued for each of the node IDs, not the single node ID")
			.hasSize(2)
			;
		// @formatter:on
		thenIsQueued(result.path(0), nodeId);
		thenIsQueued(result.path(1), nodeId2);
	}

	@ParameterizedTest
	@ValueSource(strings = { "/add/Test", "/exec/Test?resultMaxWait=0" })
	@WithMockSecurityUser
	public void queue_form_bodyTopicIgnored(String path) throws Exception {
		for ( String topic : List.of("", "Other".repeat(50)) ) {
			for ( boolean many : new boolean[] { false, true } ) {
				// WHEN
				final JsonNode result = performQueue(queueForm("/api/v1/sec/instr" + path, topic)
						.param(many ? "nodeIds" : "nodeId", nodeId.toString()));

				// THEN
				thenIsQueued(many ? result.path(0) : result, nodeId);
			}
		}
	}

	@ParameterizedTest
	@ValueSource(
			strings = { "/add", "/add/Test", "/exec?resultMaxWait=0", "/exec/Test?resultMaxWait=0" })
	@WithMockSecurityUser
	public void queue_json(String path) throws Exception {
		// WHEN
		// @formatter:off
		final JsonNode result = performQueue(post("/api/v1/sec/instr" + path)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"nodeId":%d, "topic":"%s", "expirationDate":"2099-01-02 03:04:05Z", "parameters":[
							{"name":"a", "value":"one"}, {"name":"a", "value":"two"}
						]}
						""".formatted(nodeId, path.contains("/Test") ? "Other" : "Test"))
			);
		// @formatter:on

		// THEN
		thenIsQueued(result, nodeId);
	}

	@ParameterizedTest
	@ValueSource(
			strings = { "/add", "/add/Test", "/exec?resultMaxWait=0", "/exec/Test?resultMaxWait=0" })
	@WithMockSecurityUser
	public void queue_json_paramsNotStrings(String path) throws Exception {
		// WHEN
		// @formatter:off
		final JsonNode result = performQueue(post("/api/v1/sec/instr" + path)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"nodeId":%d, "topic":"Test", "params":{
							"int":50, "dec":2.50, "bool":true, "none":null, "text":"one"
						}, "unknown":{"topic":"Other"}, "expirationDate":"2099-01-02 03:04:05Z"}
						""".formatted(nodeId))
			);
		// @formatter:on

		// THEN
		// @formatter:off
		thenObject(result)
			.as("Topic as given")
			.returns("Test", from(n -> n.path("topic").stringValue()))
			.as("Expiration date after unknown property as given")
			.returns("2099-01-02 03:04:05Z", from(n -> n.path("expirationDate").stringValue()))
			.as("Numbers and booleans saved as text, without the null")
			.returns(objectMapper.readTree("""
					[{"name":"int", "value":"50"}, {"name":"dec", "value":"2.50"},
					{"name":"bool", "value":"true"}, {"name":"text", "value":"one"}]
					"""), from(n -> n.path("parameters")))
			;
		// @formatter:on
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', quoteCharacter = '`', textBlock = """
			"params":{"a":{"b":1}}                       | params.a
			"params":{"a":[1]}                           | params.a
			"parameters":[{"name":"a", "value":{"b":1}}] | parameters[0].value
			"parameters":["a"]                           | parameters[0]
			"params":"a=1"                               | params
			""")
	@WithMockSecurityUser
	public void queue_json_invalidParameters(String json, String property) throws Exception {
		for ( String path : List.of("/add", "/add/Test", "/exec", "/exec/Test") ) {
			// WHEN
			// @formatter:off
			mvc.perform(post("/api/v1/sec/instr" + path)
					.accept(MediaType.APPLICATION_JSON)
					.with(csrf())
					.contentType(MediaType.APPLICATION_JSON)
					.content("{\"nodeId\":%d, \"topic\":\"Test\", %s}".formatted(nodeId, json))
				)
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.success", is(false)))
				.andExpect(jsonPath("$.message", is("The '%s' value is not valid.".formatted(property))))
				;
			// @formatter:on
		}

		// THEN
		// @formatter:off
		then(jdbcTemplate.queryForObject(
				"SELECT count(*) FROM solarnet.sn_node_instruction WHERE node_id = ?", Long.class, nodeId))
			.as("Nothing queued")
			.isZero()
			;
		// @formatter:on
	}

	@ParameterizedTest
	@ValueSource(strings = { "nodeId", "nodeIds" })
	@WithMockSecurityUser
	public void exec_requestTimeout(String nodeIdParam) throws Exception {
		// WHEN
		// @formatter:off
		final MvcResult mvcResult = mvc.perform(post("/api/v1/sec/instr/exec")
				.accept(MediaType.APPLICATION_JSON)
				.with(csrf())
				.contentType(MediaType.APPLICATION_FORM_URLENCODED)
				.param("topic", "Test")
				.param(nodeIdParam, nodeId.toString())
				.param("resultMaxWait", "1000")
			)
			.andExpect(request().asyncStarted())
			.andReturn();

		// time out the request before the wait for the instruction ends, like a web server can do
		final var ctx = (MockAsyncContext) mvcResult.getRequest().getAsyncContext();
		for ( AsyncListener listener : List.copyOf(ctx.getListeners()) ) {
			listener.onTimeout(new AsyncEvent(ctx));
		}

		final String response = mvc.perform(asyncDispatch(mvcResult))
			.andExpect(status().isOk())
			.andReturn().getResponse().getContentAsString();

		// THEN
		final JsonNode result = objectMapper.readTree(response);
		thenObject(result)
			.as("Response has envelope")
			.returns(true, from(n -> n.path("success").asBoolean(false)))
			;
		thenObject("nodeIds".equals(nodeIdParam) ? result.path("data").path(0) : result.path("data"))
			.as("Instruction for requested node provided")
			.returns(nodeId, from(n -> n.path("nodeId").asLong(0)))
			.as("State as queued")
			.returns("Queued", from(n -> n.path("state").asString("")))
			.as("Result parameters have timeout message")
			.returns("Timeout waiting for instruction result.",
					from(n -> n.path("resultParameters").path("message").asString("")))
			;
		// @formatter:on
	}

}
