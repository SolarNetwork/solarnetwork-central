/* ==================================================================
 * NodesControllerWebTests.java - 18/12/2026 4:02:11 pm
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

import static org.assertj.core.api.BDDAssertions.then;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import net.solarnetwork.central.reg.web.api.v1.NodesController;
import net.solarnetwork.central.test.AbstractJUnit5CentralTransactionalTest;
import net.solarnetwork.central.test.security.WithMockSecurityUser;

/**
 * Web API level integration tests for the {@link NodesController} class.
 *
 * @author matt
 * @version 1.1
 */
@SpringBootTest
@AutoConfigureMockMvc
public class NodesControllerWebTests extends AbstractJUnit5CentralTransactionalTest {

	private static final Long TEST_USER_ID = 1L;
	private static final String TEST_EMAIL = "test1@localhost";
	private static final Long NODE_1 = -11L;
	private static final Long NODE_2 = -12L;

	@Autowired
	private MockMvc mvc;

	@BeforeEach
	public void setup() {
		setupTestUser(TEST_USER_ID, TEST_EMAIL);
		setupTestLocation();
		for ( Long nodeId : List.of(NODE_1, NODE_2) ) {
			setupTestNode(nodeId);
			setupTestUserNode(TEST_USER_ID, nodeId);
		}
	}

	private Long nodeCount() {
		return jdbcTemplate.queryForObject("SELECT count(*) FROM solaruser.user_node WHERE user_id = ?",
				Long.class, TEST_USER_ID);
	}

	private List<Long> archivedNodeIds() {
		return jdbcTemplate.queryForList(
				"SELECT node_id FROM solaruser.user_node WHERE user_id = ? AND archived ORDER BY node_id",
				Long.class, TEST_USER_ID);
	}

	@Test
	@WithMockSecurityUser
	public void archive_commaDelimitedNodeIds() throws Exception {
		// WHEN
		// @formatter:off
		mvc.perform(post("/api/v1/sec/nodes/archived")
				.param("nodeIds", NODE_2 + "," + NODE_1)
				.param("archived", "true")
				.accept(MediaType.APPLICATION_JSON)
			)
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.success", is(true)))
			;

		// THEN
		then(archivedNodeIds())
			.as("Nodes in comma-delimited list archived")
			.containsExactly(NODE_2, NODE_1)
			;
		// @formatter:on
	}

	@Test
	@WithMockSecurityUser
	public void archive_repeatedNodeIds() throws Exception {
		// WHEN
		// @formatter:off
		mvc.perform(post("/api/v1/sec/nodes/archived")
				.param("nodeIds", NODE_1.toString(), NODE_2.toString())
				.param("archived", "true")
				.accept(MediaType.APPLICATION_JSON)
			)
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.success", is(true)))
			;

		// THEN
		then(archivedNodeIds())
			.as("Nodes in repeated parameters archived")
			.containsExactly(NODE_2, NODE_1)
			;
		// @formatter:on
	}

	@Test
	@WithMockSecurityUser
	public void archive_archivedMissing() throws Exception {
		// WHEN
		// @formatter:off
		mvc.perform(post("/api/v1/sec/nodes/archived")
				.param("nodeIds", NODE_1.toString())
				.accept(MediaType.APPLICATION_JSON)
			)
			.andExpect(status().isUnprocessableContent())
			.andExpect(jsonPath("$.success", is(false)))
			.andExpect(jsonPath("$.errors[0].location", is("archived")))
			;

		// THEN
		then(archivedNodeIds())
			.as("No node archived")
			.isEmpty()
			;
		// @formatter:on
	}

	@Test
	@WithMockSecurityUser
	public void archive_nodeIdsMissing() throws Exception {
		// WHEN
		// @formatter:off
		mvc.perform(post("/api/v1/sec/nodes/archived")
				.param("archived", "true")
				.accept(MediaType.APPLICATION_JSON)
			)
			.andExpect(status().isUnprocessableContent())
			.andExpect(jsonPath("$.success", is(false)))
			.andExpect(jsonPath("$.errors[0].location", is("nodeIds")))
			;
		// @formatter:on
	}

	@Test
	@WithMockSecurityUser
	public void createCert_countryInvalid() throws Exception {
		// WHEN
		// @formatter:off
		mvc.perform(post("/api/v1/sec/nodes/create-cert")
				.param("timeZone", "Pacific/Auckland")
				.param("country", "NZL")
				.param("keystorePassword", "secret.123")
				.accept(MediaType.APPLICATION_JSON)
			)
			.andExpect(status().isUnprocessableContent())
			.andExpect(jsonPath("$.success", is(false)))
			.andExpect(jsonPath("$.errors[*].location", everyItem(is("country"))))
			.andExpect(jsonPath("$.errors[*].code", containsInAnyOrder("Size", "ValidCountryCode")))
			;
		// @formatter:on
	}

	@Test
	@WithMockSecurityUser
	public void createCert_timeZoneUnknown() throws Exception {
		// WHEN
		// @formatter:off
		mvc.perform(post("/api/v1/sec/nodes/create-cert")
				.param("timeZone", "Pacific/Nowhere")
				.param("country", "NZ")
				.param("keystorePassword", "secret.123")
				.accept(MediaType.APPLICATION_JSON)
			)
			.andExpect(status().isUnprocessableContent())
			.andExpect(jsonPath("$.success", is(false)))
			.andExpect(jsonPath("$.errors[0].location", is("timeZone")))
			.andExpect(jsonPath("$.errors[0].code", is("ValidTimeZoneId")))
			;

		// THEN
		then(nodeCount())
			.as("No node created")
			.isEqualTo(2L)
			;
		// @formatter:on
	}

	@Test
	@WithMockSecurityUser
	public void createCert_timeZoneOffset() throws Exception {
		// WHEN
		// @formatter:off
		mvc.perform(post("/api/v1/sec/nodes/create-cert")
				.param("timeZone", "+12:00")
				.param("country", "NZ")
				.param("keystorePassword", "secret.123")
				.accept(MediaType.APPLICATION_JSON)
			)
			.andExpect(status().isUnprocessableContent())
			.andExpect(jsonPath("$.success", is(false)))
			.andExpect(jsonPath("$.errors[0].location", is("timeZone")))
			.andExpect(jsonPath("$.errors[0].code", is("ValidTimeZoneId")))
			;

		// THEN
		then(nodeCount())
			.as("No node created")
			.isEqualTo(2L)
			;
		// @formatter:on
	}

	@Test
	@WithMockSecurityUser
	public void createCert_countryUnknown() throws Exception {
		// WHEN
		// @formatter:off
		mvc.perform(post("/api/v1/sec/nodes/create-cert")
				.param("timeZone", "Pacific/Auckland")
				.param("country", "ZZ")
				.param("keystorePassword", "secret.123")
				.accept(MediaType.APPLICATION_JSON)
			)
			.andExpect(status().isUnprocessableContent())
			.andExpect(jsonPath("$.success", is(false)))
			.andExpect(jsonPath("$.errors[0].location", is("country")))
			.andExpect(jsonPath("$.errors[0].code", is("ValidCountryCode")))
			;

		// THEN
		then(nodeCount())
			.as("No node created")
			.isEqualTo(2L)
			;
		// @formatter:on
	}

	@Test
	@WithMockSecurityUser
	public void createCert_keystorePasswordMissing() throws Exception {
		// WHEN
		// @formatter:off
		mvc.perform(post("/api/v1/sec/nodes/create-cert")
				.param("timeZone", "Pacific/Auckland")
				.param("country", "NZ")
				.accept(MediaType.APPLICATION_JSON)
			)
			.andExpect(status().isUnprocessableContent())
			.andExpect(jsonPath("$.success", is(false)))
			.andExpect(jsonPath("$.errors[0].location", is("keystorePassword")))
			;
		// @formatter:on
	}

	@Test
	@WithMockSecurityUser
	public void viewCert_passwordMissing() throws Exception {
		// WHEN
		// @formatter:off
		mvc.perform(post("/api/v1/sec/nodes/cert/{nodeId}", NODE_1)
				.accept(MediaType.APPLICATION_JSON)
			)
			.andExpect(status().isUnprocessableContent())
			.andExpect(jsonPath("$.success", is(false)))
			.andExpect(jsonPath("$.errors[0].location", is("password")))
			;
		// @formatter:on
	}

	@Test
	@WithMockSecurityUser
	public void renewCert_passwordMissing() throws Exception {
		// WHEN
		// @formatter:off
		mvc.perform(post("/api/v1/sec/nodes/cert/renew/{nodeId}", NODE_1)
				.accept(MediaType.APPLICATION_JSON)
			)
			.andExpect(status().isUnprocessableContent())
			.andExpect(jsonPath("$.success", is(false)))
			.andExpect(jsonPath("$.errors[0].location", is("password")))
			;
		// @formatter:on
	}

	@Test
	@WithMockSecurityUser
	public void downloadCert_noCertificate_certificateAccept() throws Exception {
		// GIVEN
		final String certificateType = "application/x-pkcs12";

		// WHEN
		// @formatter:off
		mvc.perform(get("/api/v1/sec/nodes/cert/{nodeId}", NODE_1)
				.accept(certificateType)
				)
			.andExpect(status().isForbidden())
			.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
			.andExpect(jsonPath("$.success", is(false)))
			;
		// @formatter:on
	}

}
