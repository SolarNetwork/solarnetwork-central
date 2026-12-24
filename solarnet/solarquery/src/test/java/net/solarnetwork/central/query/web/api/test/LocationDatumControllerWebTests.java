/* ==================================================================
 * LocationDatumControllerWebTests.java - 16/12/2026 5:52:40 pm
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

import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import net.solarnetwork.central.query.web.api.LocationDatumController;
import net.solarnetwork.central.test.AbstractJUnit5CentralTransactionalTest;

/**
 * Web test cases for the {@link LocationDatumController}.
 *
 * @author matt
 * @version 1.2
 */
@SpringBootTest
@AutoConfigureMockMvc
public class LocationDatumControllerWebTests extends AbstractJUnit5CentralTransactionalTest {

	@Autowired
	private MockMvc mvc;

	@Test
	public void sources() throws Exception {
		// @formatter:off
		mvc.perform(get("/api/v1/pub/location/datum/sources")
				.param("locationId", "1")
				.accept(MediaType.APPLICATION_JSON))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.success", is(true)))
			.andExpect(jsonPath("$.data").isArray())
			;
		// @formatter:on
	}

	@Test
	public void sources_locationIdRequired() throws Exception {
		// @formatter:off
		mvc.perform(get("/api/v1/pub/location/datum/sources")
				.accept(MediaType.APPLICATION_JSON))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.success", is(false)))
			.andExpect(jsonPath("$.code", is("VAL.00008")))
			.andExpect(jsonPath("$.message", is("Missing required parameter [locationId].")))
			;
		// @formatter:on
	}

	@ParameterizedTest
	@ValueSource(strings = { "/sources", "/list" })
	public void locationIdWrongType(String path) throws Exception {
		// @formatter:off
		mvc.perform(get("/api/v1/pub/location/datum" + path)
				.param("locationId", "x")
				.accept(MediaType.APPLICATION_JSON))
			.andExpect(status().isUnprocessableContent())
			.andExpect(jsonPath("$.success", is(false)))
			.andExpect(jsonPath("$.message", is("The 'locationId' value is not valid.")))
			;
		// @formatter:on
	}

	@Test
	public void sources_locationIdsNotAccepted() throws Exception {
		// @formatter:off
		mvc.perform(get("/api/v1/pub/location/datum/sources")
				.param("locationIds", "1")
				.accept(MediaType.APPLICATION_JSON))
			.andExpect(status().isBadRequest())
			;
		// @formatter:on
	}

	@Test
	public void interval_locationIdRequired() throws Exception {
		// @formatter:off
		mvc.perform(get("/api/v1/pub/location/datum/interval")
				.accept(MediaType.APPLICATION_JSON))
			.andExpect(status().isBadRequest())
			;
		// @formatter:on
	}

}
