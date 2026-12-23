/* ==================================================================
 * LocationRequestTests.java - 24/12/2026 2:30:00 pm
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

package net.solarnetwork.central.domain.test;

import static net.javacrumbs.jsonunit.assertj.JsonAssertions.assertThatJson;
import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static org.assertj.core.api.BDDAssertions.then;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import net.solarnetwork.central.domain.LocationRequest;
import net.solarnetwork.central.domain.LocationRequestStatus;
import net.solarnetwork.codec.jackson.JsonUtils;
import tools.jackson.databind.JsonNode;
import tools.jackson.dataformat.cbor.CBORMapper;

/**
 * Test cases for the {@link LocationRequest} class.
 *
 * @author matt
 * @version 1.0
 */
public class LocationRequestTests {

	private static final String DATA_JSON = """
			{"sourceId":"weather","features":["day","weather"],"location":{"country":"NZ",\
			"lat":-41.2865,"zone":"Pacific/Auckland"}}
			""";

	private static LocationRequest newRequest() {
		final LocationRequest req = new LocationRequest(randomLong(), Instant.now());
		req.setUserId(randomLong());
		req.setStatus(LocationRequestStatus.Submitted);
		req.setJsonData(DATA_JSON);
		return req;
	}

	@Test
	public void json() {
		// GIVEN
		final LocationRequest req = newRequest();

		// WHEN
		final String json = JsonUtils.JSON_OBJECT_MAPPER.writeValueAsString(req);

		// THEN
		// @formatter:off
		assertThatJson(json)
			.as("Details written as object")
			.node("data").isEqualTo(DATA_JSON)
			;
		assertThatJson(json)
			.as("Raw details not written")
			.node("jsonData").isAbsent()
			;
		// @formatter:on
	}

	@Test
	public void json_noData() {
		// GIVEN
		final LocationRequest req = newRequest();
		req.setJsonData(null);

		// WHEN
		final String json = JsonUtils.JSON_OBJECT_MAPPER.writeValueAsString(req);

		// THEN
		// @formatter:off
		assertThatJson(json)
			.as("Missing details not written")
			.node("data").isAbsent()
			;
		// @formatter:on
	}

	@Test
	public void cbor() {
		// GIVEN
		final LocationRequest req = newRequest();
		final var builder = CBORMapper.builder();
		JsonUtils.setupMapperBuilder(builder);
		final CBORMapper mapper = builder.build();

		// WHEN
		final byte[] cbor = mapper.writeValueAsBytes(req);

		// THEN
		final JsonNode result = mapper.readTree(cbor);
		// @formatter:off
		then(result.path("id").longValue())
			.as("ID written")
			.isEqualTo(req.getId())
			;
		assertThatJson(result.path("data").toString())
			.as("Details written as object")
			.isEqualTo(DATA_JSON)
			;
		// @formatter:on
	}

}
