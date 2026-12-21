/* ==================================================================
 * UserFluxSettingsControllerWebTests.java - 18/12/2026 11:32:05 am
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
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.matchesRegex;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import com.jayway.jsonpath.JsonPath;
import net.solarnetwork.central.reg.web.api.v1.UserFluxSettingsController;
import net.solarnetwork.central.test.AbstractJUnit5CentralTransactionalTest;
import net.solarnetwork.central.test.security.WithMockSecurityUser;

/**
 * Web API level integration tests for the {@link UserFluxSettingsController}
 * class.
 *
 * @author matt
 * @version 1.0
 */
@SpringBootTest
@AutoConfigureMockMvc
public class UserFluxSettingsControllerWebTests extends AbstractJUnit5CentralTransactionalTest {

	private static final Long TEST_USER_ID = 1L;
	private static final String TEST_EMAIL = "test1@localhost";

	private static final String SETTINGS_PATH = "/api/v1/sec/user/flux/agg/pub/settings";
	private static final String DEFAULT_SETTINGS_PATH = "/api/v1/sec/user/flux/agg/pub/default-settings";

	@Autowired
	private MockMvc mvc;

	@BeforeEach
	public void setup() {
		setupTestUser(TEST_USER_ID, TEST_EMAIL);
	}

	private int settingsCount() {
		return jdbcTemplate.queryForObject(
				"SELECT COUNT(*) FROM solaruser.user_flux_agg_pub_settings WHERE user_id = ?",
				Integer.class, TEST_USER_ID);
	}

	private String createSettings(String body) throws Exception {
		// @formatter:off
		return mvc.perform(post(SETTINGS_PATH)
				.content(body)
				.contentType(MediaType.APPLICATION_JSON)
				.accept(MediaType.APPLICATION_JSON)
			)
			.andExpect(status().isCreated())
			.andExpect(header().string("Location", matchesRegex(".*" + SETTINGS_PATH + "/\\d+")))
			.andReturn().getResponse().getContentAsString()
			;
		// @formatter:on
	}

	private String getJson(String path) throws Exception {
		// @formatter:off
		return mvc.perform(get(path)
				.accept(MediaType.APPLICATION_JSON)
			)
			.andExpect(status().isOk())
			.andReturn().getResponse().getContentAsString()
			;
		// @formatter:on
	}

	@Test
	@WithMockSecurityUser
	public void viewSettings_unknown() throws Exception {
		// WHEN
		// @formatter:off
		mvc.perform(get(SETTINGS_PATH + "/123")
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
	public void updateSettings_unknown() throws Exception {
		// WHEN
		// @formatter:off
		mvc.perform(put(SETTINGS_PATH + "/123")
				.content("""
						{"nodeIds":[1], "publish":true}
						""")
				.contentType(MediaType.APPLICATION_JSON)
				.accept(MediaType.APPLICATION_JSON)
			)
			.andExpect(status().isForbidden())
			.andExpect(jsonPath("$.success", is(false)))
			.andExpect(jsonPath("$.message", is("UNKNOWN_OBJECT")))
			;

		// THEN
		then(settingsCount())
			.as("No settings created")
			.isZero()
			;
		// @formatter:on
	}

	@Test
	@WithMockSecurityUser
	public void updateSettings_responseIsSaved() throws Exception {
		// GIVEN
		String created = createSettings("""
				{"nodeIds":[1], "sourceIds":["a"], "publish":true}
				""");
		Number id = JsonPath.read(created, "$.data.id");
		String path = SETTINGS_PATH + "/" + id;
		String stored = getJson(path);

		// WHEN
		// @formatter:off
		String updated = mvc.perform(put(path)
				.content("""
						{"nodeIds":[2], "publish":false}
						""")
				.contentType(MediaType.APPLICATION_JSON)
				.accept(MediaType.APPLICATION_JSON)
			)
			.andExpect(status().isOk())
			.andReturn().getResponse().getContentAsString()
			;

		// THEN
		then(JsonPath.<String> read(created, "$.data.created"))
			.as("Create response has the stored creation date")
			.isEqualTo(JsonPath.read(stored, "$.data.created"))
			;
		then(JsonPath.<String> read(updated, "$.data.created"))
			.as("Update response has the stored creation date, from the create")
			.isEqualTo(JsonPath.read(stored, "$.data.created"))
			;
		then(JsonPath.<String> read(updated, "$.data.modified"))
			.as("Update response has the stored modification date")
			.isEqualTo(JsonPath.read(getJson(path), "$.data.modified"))
			;
		then(updated)
			.as("Update response has the updated settings")
			.isEqualTo(getJson(path))
			;
		// @formatter:on
	}

	@Test
	@WithMockSecurityUser
	public void saveDefaultSettings_responseIsSaved() throws Exception {
		// GIVEN
		// @formatter:off
		mvc.perform(put(DEFAULT_SETTINGS_PATH)
				.content("""
						{"publish":true}
						""")
				.contentType(MediaType.APPLICATION_JSON)
				.accept(MediaType.APPLICATION_JSON)
			)
			.andExpect(status().isOk())
			;
		// @formatter:on
		String stored = getJson(DEFAULT_SETTINGS_PATH);

		// WHEN
		// @formatter:off
		String updated = mvc.perform(put(DEFAULT_SETTINGS_PATH)
				.content("""
						{"publish":true, "retain":true}
						""")
				.contentType(MediaType.APPLICATION_JSON)
				.accept(MediaType.APPLICATION_JSON)
			)
			.andExpect(status().isOk())
			.andReturn().getResponse().getContentAsString()
			;

		// THEN
		then(JsonPath.<String> read(updated, "$.data.created"))
			.as("Save response has the stored creation date, from the first save")
			.isEqualTo(JsonPath.read(stored, "$.data.created"))
			;
		then(updated)
			.as("Save response has the saved settings")
			.isEqualTo(getJson(DEFAULT_SETTINGS_PATH))
			;
		// @formatter:on
	}

	@Test
	@WithMockSecurityUser
	public void listSettings_sourceIds() throws Exception {
		// GIVEN
		Number id1 = JsonPath.read(createSettings("""
				{"sourceIds":["a","b"], "publish":true}
				"""), "$.data.id");
		Number id2 = JsonPath.read(createSettings("""
				{"sourceIds":["c"], "publish":true}
				"""), "$.data.id");
		createSettings("""
				{"sourceIds":["d"], "publish":true}
				""");

		// WHEN
		// @formatter:off
		mvc.perform(get(SETTINGS_PATH)
				.param("sourceIds", "a", "c")
				.accept(MediaType.APPLICATION_JSON)
			)
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.totalResults", is(2)))
			.andExpect(jsonPath("$.data.results[*].id", contains(id1.intValue(), id2.intValue())))
			;
		// @formatter:on
	}

	@Test
	@WithMockSecurityUser
	public void createSettings_sourceIdTooLong() throws Exception {
		// WHEN
		// @formatter:off
		mvc.perform(post(SETTINGS_PATH)
				.content("""
						{"sourceIds":["a", "%s"], "publish":true}
						""".formatted("x".repeat(65)))
				.contentType(MediaType.APPLICATION_JSON)
				.accept(MediaType.APPLICATION_JSON)
			)
			.andExpect(status().isUnprocessableContent())
			.andExpect(jsonPath("$.success", is(false)))
			.andExpect(jsonPath("$.code", is("VAL.00004")))
			.andExpect(jsonPath("$.errors[0].location", is("sourceIds[1].<list element>")))
			.andExpect(jsonPath("$.errors[0].code", is("Size")))
			;

		// THEN
		then(settingsCount())
			.as("No settings created")
			.isZero()
			;
		// @formatter:on
	}

}
