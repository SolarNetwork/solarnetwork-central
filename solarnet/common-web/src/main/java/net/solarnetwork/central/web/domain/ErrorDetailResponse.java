/* ==================================================================
 * ErrorDetailResponse.java - 16/12/2026 6:10:26 pm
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

package net.solarnetwork.central.web.domain;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * A detail of an error response, such as a property that failed validation.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "ErrorDetail",
		description = "A detail of an error, such as a request parameter that is not valid.")
@JsonPropertyOrder({ "location", "code", "message", "rejectedValue" })
public interface ErrorDetailResponse {

	/**
	 * Get the location.
	 *
	 * @return the location
	 */
	@Schema(description = "The location of the error, such as the name of a request parameter.")
	String getLocation();

	/**
	 * Get the code.
	 *
	 * @return the code
	 */
	@Schema(description = "An error code.")
	String getCode();

	/**
	 * Get the message.
	 *
	 * @return the message
	 */
	@Schema(description = "An error message.")
	String getMessage();

	/**
	 * Get the rejected value.
	 *
	 * @return the rejected value
	 */
	@Schema(description = "The value that was rejected, if any.")
	String getRejectedValue();

}
