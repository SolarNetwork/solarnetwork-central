/* ==================================================================
 * ScheduleValidatorTests.java - 26/12/2026 8:45:00 pm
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

package net.solarnetwork.central.domain.validation.test;

import static org.assertj.core.api.BDDAssertions.then;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import net.solarnetwork.central.domain.validation.ScheduleValidator;

/**
 * Test cases for the {@link ScheduleValidator} class.
 *
 * @author matt
 * @version 1.0
 */
public class ScheduleValidatorTests {

	private final ScheduleValidator validator = new ScheduleValidator();

	@ParameterizedTest
	@NullSource
	@ValueSource(strings = { "", " " })
	public void noValue(@Nullable String schedule) {
		// @formatter:off
		then(validator.isValid(schedule, null))
			.as("No value is valid, to leave required values to other constraints")
			.isTrue()
			;
		// @formatter:on
	}

	@ParameterizedTest
	@ValueSource(strings = { "1", "900", "0 0 8 * * *", "0 0/15 * * * *" })
	public void valid(String schedule) {
		// @formatter:off
		then(validator.isValid(schedule, null))
			.as("Schedule that repeats is valid")
			.isTrue()
			;
		// @formatter:on
	}

	@ParameterizedTest
	@ValueSource(strings = { "nope", "0", "-5", "* * * * *", "0 0 0 30 2 *", "99999999999999" })
	public void notValid(String schedule) {
		// @formatter:off
		then(validator.isValid(schedule, null))
			.as("Schedule that cannot repeat is not valid")
			.isFalse()
			;
		// @formatter:on
	}

}
