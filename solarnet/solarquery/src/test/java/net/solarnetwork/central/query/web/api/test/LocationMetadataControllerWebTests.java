/* ==================================================================
 * LocationMetadataControllerWebTests.java - 17/12/2026 7:52:40 am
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

package net.solarnetwork.central.query.web.api.test;

import static java.util.UUID.randomUUID;
import static net.solarnetwork.central.datum.test.dao.jdbc.DatumDbUtils.insertObjectDatumStreamMetadata;
import static net.solarnetwork.central.datum.v2.domain.BasicObjectDatumStreamMetadata.emptyMeta;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import net.solarnetwork.central.query.web.api.LocationMetadataController;
import net.solarnetwork.central.test.AbstractJUnit5CentralTransactionalTest;
import net.solarnetwork.domain.datum.ObjectDatumKind;

/**
 * Web test cases for the {@link LocationMetadataController}.
 *
 * @author matt
 * @version 1.0
 */
@SpringBootTest
@AutoConfigureMockMvc
public class LocationMetadataControllerWebTests extends AbstractJUnit5CentralTransactionalTest {

	@Autowired
	private MockMvc mvc;

	@Test
	public void find_noCriteria() throws Exception {
		// @formatter:off
		mvc.perform(get("/api/v1/pub/location/meta")
				.accept(MediaType.APPLICATION_JSON))
			.andExpect(status().is(422))
			.andExpect(jsonPath("$.success", is(false)))
			;
		// @formatter:on
	}

	@Test
	public void find_tagsOnly() throws Exception {
		// @formatter:off
		mvc.perform(get("/api/v1/pub/location/meta")
				.param("tags", "weather")
				.accept(MediaType.APPLICATION_JSON))
			.andExpect(status().is(422))
			.andExpect(jsonPath("$.success", is(false)))
			;
		// @formatter:on
	}

	@Test
	public void find_paged() throws Exception {
		// GIVEN
		setupTestLocation();
		insertObjectDatumStreamMetadata(log, jdbcTemplate,
				List.of(emptyMeta(randomUUID(), "UTC", ObjectDatumKind.Location, TEST_LOC_ID, "b"),
						emptyMeta(randomUUID(), "UTC", ObjectDatumKind.Location, TEST_LOC_ID, "a"),
						emptyMeta(randomUUID(), "UTC", ObjectDatumKind.Location, TEST_LOC_ID, "c")));

		// @formatter:off
		mvc.perform(get("/api/v1/pub/location/meta")
				.param("locationId", TEST_LOC_ID.toString())
				.param("max", "2")
				.param("offset", "1")
				.accept(MediaType.APPLICATION_JSON))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.success", is(true)))
			.andExpect(jsonPath("$.data.totalResults", is(3)))
			.andExpect(jsonPath("$.data.startingOffset", is(1)))
			.andExpect(jsonPath("$.data.returnedResultCount", is(2)))
			.andExpect(jsonPath("$.data.results[0].sourceId", is("b")))
			.andExpect(jsonPath("$.data.results[1].sourceId", is("c")))
			;
		// @formatter:on
	}

}
