/* ==================================================================
 * DatumMaintenanceControllerWebTests.java - 25/12/2026 7:45:00 am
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

import static net.solarnetwork.central.datum.test.dao.jdbc.DatumDbUtils.listStaleAggregateDatum;
import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static net.solarnetwork.central.test.CommonTestUtils.randomString;
import static net.solarnetwork.central.test.security.WithMockSecurityUser.DEFAULT_USER_ID;
import static org.assertj.core.api.BDDAssertions.from;
import static org.assertj.core.api.BDDAssertions.then;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import java.net.URI;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import net.solarnetwork.central.datum.v2.domain.StaleAggregateDatum;
import net.solarnetwork.central.datum.v2.domain.StreamKindPK;
import net.solarnetwork.central.reg.web.api.v1.DatumMaintenanceController;
import net.solarnetwork.central.test.AbstractJUnit5CentralTransactionalTest;
import net.solarnetwork.central.test.security.WithMockSecurityUser;

/**
 * Web API level integration tests for the {@link DatumMaintenanceController}
 * class.
 *
 * @author matt
 * @version 1.0
 */
@SpringBootTest
@AutoConfigureMockMvc
@WithMockSecurityUser
public class DatumMaintenanceControllerWebTests extends AbstractJUnit5CentralTransactionalTest {

	private static final String STALE_PATH = "/api/v1/sec/datum/maint/agg/stale";

	private static final String SOURCE_ID = "/test/meter";

	@Autowired
	private MockMvc mvc;

	private Long nodeId;
	private UUID streamId;

	@BeforeEach
	public void setup() {
		setupTestLocation();

		setupTestUser(DEFAULT_USER_ID, randomString() + "@localhost");
		nodeId = randomLong();
		setupTestNode(nodeId);
		setupTestUserNode(DEFAULT_USER_ID, nodeId);

		streamId = UUID.randomUUID();
		jdbcTemplate.update("""
				INSERT INTO solardatm.da_datm_meta (stream_id, node_id, source_id, names_a)
				VALUES (?, ?, ?, '{wattHours}')
				""", streamId, nodeId, SOURCE_ID);
	}

	@Test
	public void listStale() throws Exception {
		// GIVEN
		final Instant startDate = Instant.parse("2026-12-01T10:00:00Z");
		final Instant created = Instant.parse("2026-12-02T03:04:05.678912Z");
		jdbcTemplate.update("""
				INSERT INTO solardatm.agg_stale_datm (stream_id, ts_start, agg_kind, created)
				VALUES (?, ?, 'h', ?)
				""", streamId, Timestamp.from(startDate), Timestamp.from(created));

		// WHEN
		// @formatter:off
		mvc.perform(get(STALE_PATH).param("nodeId", nodeId.toString())
				.accept(MediaType.APPLICATION_JSON))
			// THEN
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.success", is(true)))
			.andExpect(jsonPath("$.data.results", hasSize(1)))
			.andExpect(jsonPath("$.data.results[0].nodeId", is(nodeId)))
			.andExpect(jsonPath("$.data.results[0].sourceId", is(SOURCE_ID)))
			.andExpect(jsonPath("$.data.results[0].startDate", is("2026-12-01 10:00:00Z")))
			.andExpect(jsonPath("$.data.results[0].kind", is("h")))
			.andExpect(jsonPath("$.data.results[0].created", is("2026-12-02 03:04:05.678912Z")))
			;
		// @formatter:on
	}

	private Instant insertHour() {
		final Instant startDate = Instant.parse("2026-12-01T10:00:00Z");
		jdbcTemplate.update("INSERT INTO solardatm.agg_datm_hourly (stream_id, ts_start) VALUES (?, ?)",
				streamId, Timestamp.from(startDate));
		return startDate;
	}

	@ParameterizedTest
	@ValueSource(strings = { "sourceId=/test/meter&startDate=2026-12-01&endDate=2026-12-02",
			"sourceIds=/test/meter,&localStartDate=2026-12-01&localEndDate=2026-12-02",
			"sourceIds=**,/**&startDate=2026-12-01&endDate=2026-12-02" })
	public void markStale(String criteria) throws Exception {
		// GIVEN
		final Instant startDate = insertHour();

		// WHEN
		// @formatter:off
		mvc.perform(post(URI.create(STALE_PATH + "?nodeId=" + nodeId + '&' + criteria))
				.accept(MediaType.APPLICATION_JSON))
			// THEN
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.success", is(true)))
			;
		then(listStaleAggregateDatum(jdbcTemplate))
			.as("Hour in date range marked")
			.singleElement()
			.returns(new StreamKindPK(streamId, startDate, "h"), from(StaleAggregateDatum::getId))
			;
		// @formatter:on
	}

	@ParameterizedTest
	@ValueSource(strings = { "", "&sourceId=", "&sourceId=%20", "&sourceIds=", "&sourceIds=," })
	public void markStale_sourceRequired(String params) throws Exception {
		// GIVEN
		insertHour();

		// WHEN
		// @formatter:off
		mvc.perform(post(URI.create(STALE_PATH + "?nodeId=" + nodeId
						+ "&startDate=2026-12-01&endDate=2026-12-02" + params))
				.accept(MediaType.APPLICATION_JSON))
			// THEN
			.andExpect(status().isUnprocessableContent())
			.andExpect(jsonPath("$.success", is(false)))
			.andExpect(jsonPath("$.message", is("A source ID is required.")))
			;
		then(listStaleAggregateDatum(jdbcTemplate))
			.as("Nothing marked")
			.isEmpty()
			;
		// @formatter:on
	}

	@ParameterizedTest
	@ValueSource(
			strings = { "", "&startDate=2026-12-01", "&endDate=2026-12-02", "&localStartDate=2026-12-01",
					"&localEndDate=2026-12-02", "&startDate=2026-12-01&localEndDate=2026-12-02" })
	public void markStale_dateRangeRequired(String params) throws Exception {
		// WHEN
		// @formatter:off
		mvc.perform(post(URI.create(STALE_PATH + "?nodeId=" + nodeId + "&sourceId=" + SOURCE_ID + params))
				.accept(MediaType.APPLICATION_JSON))
			// THEN
			.andExpect(status().isUnprocessableContent())
			.andExpect(jsonPath("$.success", is(false)))
			.andExpect(jsonPath("$.message", is("A date range is required.")))
			;
		// @formatter:on
	}

}
