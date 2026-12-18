/* ==================================================================
 * ValidTimeZoneId.java - 26 Sept 2026 3:16:19 pm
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

import static java.lang.annotation.ElementType.ANNOTATION_TYPE;
import static java.lang.annotation.ElementType.FIELD;
import static java.lang.annotation.ElementType.METHOD;
import static java.lang.annotation.RetentionPolicy.RUNTIME;
import java.lang.annotation.Documented;
import java.lang.annotation.Retention;
import java.lang.annotation.Target;
import jakarta.validation.Constraint;
import jakarta.validation.Payload;

/**
 * Valid time zone ID value.
 *
 * <p>
 * Any ID {@link java.time.ZoneId#of(String)} accepts is valid, including
 * offsets such as {@code +12:00}, unless {@link #region()} is {@code true}.
 * </p>
 * 
 * @author matt
 * @version 1.1
 */
@Retention(RUNTIME)
@Target({ FIELD, METHOD, ANNOTATION_TYPE })
@Constraint(validatedBy = TimeZoneIdValidator.class)
@Documented
public @interface ValidTimeZoneId {

	/**
	 * The associated error message.
	 * 
	 * @return the message
	 */
	String message() default "Invalid time zone ID";

	/**
	 * The validation groups.
	 * 
	 * @return the groups
	 */
	Class<?>[] groups() default {};

	/**
	 * The optional payloads.
	 * 
	 * @return the payloads
	 */
	Class<? extends Payload>[] payload() default {};

	/**
	 * Accept only region IDs, such as {@code Pacific/Auckland}.
	 *
	 * <p>
	 * When {@code true}, only an ID of
	 * {@link java.time.ZoneId#getAvailableZoneIds()} is valid: not an offset
	 * such as {@code +12:00} or {@code GMT+12:00}, which
	 * {@link java.util.TimeZone#getTimeZone(String)} does not always know, and
	 * which Postgres reads with the opposite sign.
	 * </p>
	 *
	 * @return {@code true} to accept only region IDs
	 * @since 1.1
	 */
	boolean region() default false;

}
