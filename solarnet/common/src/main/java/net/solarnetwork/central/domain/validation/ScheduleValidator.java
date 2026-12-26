/* ==================================================================
 * ScheduleValidator.java - 26/12/2026 8:45:00 pm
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

import static net.solarnetwork.central.scheduler.SchedulerUtils.repeatingTriggerForExpression;
import java.util.concurrent.TimeUnit;
import org.jspecify.annotations.Nullable;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

/**
 * Validate a schedule.
 *
 * @author matt
 * @version 1.0
 */
public class ScheduleValidator implements ConstraintValidator<ValidSchedule, String> {

	@Override
	public boolean isValid(final @Nullable String value,
			final @Nullable ConstraintValidatorContext context) {
		return (value == null || value.isBlank()
				|| repeatingTriggerForExpression(value, TimeUnit.SECONDS) != null);
	}

}
