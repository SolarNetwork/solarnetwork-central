/* ==================================================================
 * TimeZoneIdValidator.java - 26 Sept 2026 3:16:53 pm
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

package net.solarnetwork.central.domain.validation;

import java.time.ZoneId;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

/**
 * Validate a time zone ID.
 * 
 * @author matt
 * @version 1.1
 */
public class TimeZoneIdValidator implements ConstraintValidator<ValidTimeZoneId, String> {

	private boolean region;

	@Override
	public void initialize(final ValidTimeZoneId constraintAnnotation) {
		region = constraintAnnotation.region();
	}

	@Override
	public boolean isValid(final String value, final ConstraintValidatorContext context) {
		if ( value == null ) {
			return true;
		}
		if ( region ) {
			return ZoneId.getAvailableZoneIds().contains(value);
		}
		try {
			ZoneId.of(value);
			return true;
		} catch ( Exception e ) {
			return false;
		}
	}

}
