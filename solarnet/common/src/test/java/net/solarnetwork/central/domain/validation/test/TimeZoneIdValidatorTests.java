/* ==================================================================
 * TimeZoneIdValidatorTests.java - 19/12/2026 10:05:00 AM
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
import org.junit.jupiter.api.Test;
import org.jspecify.annotations.Nullable;
import net.solarnetwork.central.domain.validation.TimeZoneIdValidator;
import net.solarnetwork.central.domain.validation.ValidTimeZoneId;

/**
 * Test cases for the {@link TimeZoneIdValidator} class.
 *
 * @author matt
 * @version 1.0
 */
public class TimeZoneIdValidatorTests {

	@ValidTimeZoneId
	private static final String ANY_ZONE = "";

	@ValidTimeZoneId(region = true)
	private static final String REGION_ZONE = "";

	private static boolean isValid(String field, @Nullable String zone) {
		final ValidTimeZoneId constraint;
		try {
			constraint = TimeZoneIdValidatorTests.class.getDeclaredField(field)
					.getAnnotation(ValidTimeZoneId.class);
		} catch ( NoSuchFieldException e ) {
			throw new IllegalStateException(e);
		}
		TimeZoneIdValidator validator = new TimeZoneIdValidator();
		validator.initialize(constraint);
		return validator.isValid(zone, null);
	}

	private static boolean anyValid(@Nullable String zone) {
		return isValid("ANY_ZONE", zone);
	}

	private static boolean regionValid(@Nullable String zone) {
		return isValid("REGION_ZONE", zone);
	}

	@Test
	public void nullValue() {
		// @formatter:off
		then(anyValid(null))
			.as("Null is valid, to leave required values to other constraints")
			.isTrue()
			;
		then(regionValid(null))
			.as("Null is valid in region mode too")
			.isTrue()
			;
		// @formatter:on
	}

	@Test
	public void regionId() {
		// @formatter:off
		then(anyValid("Pacific/Auckland"))
			.as("Region ID valid")
			.isTrue()
			;
		then(regionValid("Pacific/Auckland"))
			.as("Region ID valid in region mode")
			.isTrue()
			;
		then(regionValid("Etc/GMT+12"))
			.as("IANA fixed-offset zone valid in region mode")
			.isTrue()
			;
		// @formatter:on
	}

	@Test
	public void offset() {
		// @formatter:off
		then(anyValid("+12:00"))
			.as("Offset valid by default")
			.isTrue()
			;
		then(regionValid("+12:00"))
			.as("Offset not valid in region mode")
			.isFalse()
			;
		then(regionValid("GMT+12:00"))
			.as("Prefixed offset not valid in region mode")
			.isFalse()
			;
		// @formatter:on
	}

	@Test
	public void unknown() {
		// @formatter:off
		then(anyValid("Pacific/Nowhere"))
			.as("Unknown region not valid")
			.isFalse()
			;
		then(regionValid("Pacific/Nowhere"))
			.as("Unknown region not valid in region mode")
			.isFalse()
			;
		then(regionValid("pacific/auckland"))
			.as("Region ID with the wrong case not valid in region mode")
			.isFalse()
			;
		// @formatter:on
	}

}
