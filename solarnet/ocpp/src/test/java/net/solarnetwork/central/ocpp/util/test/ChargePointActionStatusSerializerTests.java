/* ==================================================================
 * ChargePointActionStatusSerializerTests.java - 1/01/2027 10:03:27 am
 *
 * Copyright 2027 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.ocpp.util.test;

import static net.javacrumbs.jsonunit.assertj.JsonAssertions.assertThatJson;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import net.solarnetwork.central.ocpp.domain.ChargePointActionStatus;
import net.solarnetwork.central.ocpp.util.ChargePointActionStatusSerializer;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.cfg.DateTimeFeature;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.module.SimpleModule;

/**
 * Test cases for the {@link ChargePointActionStatusSerializer} class.
 *
 * @author matt
 * @version 1.0
 */
public class ChargePointActionStatusSerializerTests {

	private static ObjectMapper createObjectMapper() {
		final var mod = new SimpleModule("Test");
		mod.addSerializer(ChargePointActionStatus.class, ChargePointActionStatusSerializer.INSTANCE);
		return JsonMapper.builder().disable(DateTimeFeature.WRITE_DATES_AS_TIMESTAMPS).addModule(mod)
				.build();
	}

	@Test
	public void serialize() {
		// GIVEN
		final var status = new ChargePointActionStatus(1L, 2L, 3, 4, "MeterValues",
				Instant.parse("2027-01-01T00:00:00Z"));
		status.setMessageId("abc");
		status.setTimestamp(Instant.parse("2027-01-01T00:00:01Z"));

		// WHEN
		final String json = createObjectMapper().writeValueAsString(status);

		// THEN
		// @formatter:off
		assertThatJson(json)
			.as("All properties written, with the EVSE")
			.isEqualTo("""
				{
					"created"       : "2027-01-01T00:00:00Z",
					"userId"        : 1,
					"chargePointId" : 2,
					"evseId"        : 3,
					"connectorId"   : 4,
					"action"        : "MeterValues",
					"messageId"     : "abc",
					"ts"            : "2027-01-01T00:00:01Z"
				}
				""")
			;
		// @formatter:on
	}

}
