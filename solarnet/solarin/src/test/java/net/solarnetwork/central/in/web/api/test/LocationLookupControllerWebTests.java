/* ==================================================================
 * LocationLookupControllerWebTests.java - 24/12/2026 8:20:31 pm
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

package net.solarnetwork.central.in.web.api.test;

import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import net.solarnetwork.central.in.web.api.LocationLookupController;
import net.solarnetwork.central.test.security.WithMockAuthenticatedNode;

/**
 * Web test cases for the {@link LocationLookupController}.
 *
 * @author matt
 * @version 1.0
 */
@SpringBootTest
@AutoConfigureMockMvc
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("logging-user-event-appender")
@WithMockAuthenticatedNode
public class LocationLookupControllerWebTests {

	private static final String URL = "/solarin/api/v1/sec/location";

	@Autowired
	private MockMvc mvc;

	private void performInvalid(MockHttpServletRequestBuilder request, String message) throws Exception {
		// @formatter:off
		mvc.perform(request.accept(MediaType.APPLICATION_JSON))
			.andExpect(status().isUnprocessableContent())
			.andExpect(jsonPath("$.success", is(false)))
			.andExpect(jsonPath("$.message", is(message)))
			;
		// @formatter:on
	}

	@ParameterizedTest
	@ValueSource(strings = { "/x?sourceId=a", "?locationId=x" })
	public void locationIdWrongType(String uri) throws Exception {
		performInvalid(get(URL + uri), "The 'locationId' value is not valid.");
	}

	@Test
	public void updateLocation_wrongType() throws Exception {
		performInvalid(post(URL + "/update").contentType(MediaType.APPLICATION_JSON).content("""
				{"name":"Test", "lat":"x"}
				"""), "The 'lat' value is not valid.");
	}

}
