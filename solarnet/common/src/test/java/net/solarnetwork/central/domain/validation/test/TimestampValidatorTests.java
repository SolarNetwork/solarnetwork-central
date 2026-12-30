/* ==================================================================
 * TimestampValidatorTests.java - 30/12/2026 3:20:00 pm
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
import net.solarnetwork.central.domain.validation.TimestampValidator;

/**
 * Test cases for the {@link TimestampValidator} class.
 *
 * @author matt
 * @version 1.0
 */
public class TimestampValidatorTests {

	private final TimestampValidator validator = new TimestampValidator();

	@ParameterizedTest
	@NullSource
	@ValueSource(strings = { "", " " })
	public void none(@Nullable String value) {
		// @formatter:off
		then(validator.isValid(value, null))
			.as("Null and blank are valid, to leave required values to other constraints")
			.isTrue()
			;
		// @formatter:on
	}

	@ParameterizedTest
	@ValueSource(strings = { "2027-12-31", "2027-12-31 10:30:00Z", "2027-12-31T10:30:00Z" })
	public void valid(String value) {
		// @formatter:off
		then(validator.isValid(value, null))
			.as("Timestamp is valid")
			.isTrue()
			;
		// @formatter:on
	}

	@ParameterizedTest
	@ValueSource(strings = { "soon", "2027-12-32", "2027-12-31 ", "31/12/2027", "1830000000000" })
	public void notValid(String value) {
		// @formatter:off
		then(validator.isValid(value, null))
			.as("Other text is not valid")
			.isFalse()
			;
		// @formatter:on
	}

}
