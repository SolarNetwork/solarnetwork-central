/* ==================================================================
 * UserDatumExportTaskPKTests.java - 28/12/2026 2:00:00 pm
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

package net.solarnetwork.central.user.datum.export.domain.test;

import static org.assertj.core.api.BDDAssertions.then;
import java.time.Instant;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import net.solarnetwork.central.datum.export.domain.ScheduleType;
import net.solarnetwork.central.user.datum.export.domain.UserDatumExportTaskPK;

/**
 * Test cases for the {@link UserDatumExportTaskPK} class.
 *
 * @author matt
 * @version 1.0
 */
public class UserDatumExportTaskPKTests {

	private static final Instant DATE = Instant.parse("2026-12-28T00:00:00Z");

	private static UserDatumExportTaskPK pk(long userId, ScheduleType type, Instant date,
			long configId) {
		return new UserDatumExportTaskPK(userId, type, date, configId);
	}

	@Test
	public void equality() {
		// GIVEN
		final var pk = pk(1, ScheduleType.Hourly, DATE, 2);

		// THEN
		// @formatter:off
		then(pk)
			.isEqualTo(pk(1, ScheduleType.Hourly, DATE, 2))
			.hasSameHashCodeAs(pk(1, ScheduleType.Hourly, DATE, 2))
			.as("User differs")
			.isNotEqualTo(pk(2, ScheduleType.Hourly, DATE, 2))
			.as("Schedule differs")
			.isNotEqualTo(pk(1, ScheduleType.Daily, DATE, 2))
			.as("Date differs")
			.isNotEqualTo(pk(1, ScheduleType.Hourly, DATE.plusSeconds(1), 2))
			.as("Configuration differs")
			.isNotEqualTo(pk(1, ScheduleType.Hourly, DATE, 3))
			;
		// @formatter:on
	}

	@Test
	public void order() {
		// GIVEN
		final var ordered = List.of(pk(1, ScheduleType.Hourly, DATE, 1),
				pk(1, ScheduleType.Hourly, DATE, 2), pk(1, ScheduleType.Hourly, DATE.plusSeconds(1), 1),
				pk(1, ScheduleType.Daily, DATE, 1), pk(2, ScheduleType.Hourly, DATE, 1));

		// THEN
		// @formatter:off
		then(Stream.of(4, 2, 0, 3, 1).map(ordered::get).sorted())
			.as("Sorted by user, schedule, date, configuration")
			.containsExactlyElementsOf(ordered)
			;
		// @formatter:on
	}

}
