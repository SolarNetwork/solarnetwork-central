/* ==================================================================
 * ResultResponse.java - 16/12/2026 6:10:25 pm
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
 * The general response object.
 *
 * <p>
 * API methods that return data extend this with a {@code data} property.
 * </p>
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "Result", description = "The general response object.")
@JsonPropertyOrder({ "success", "code", "message" })
public interface ResultResponse {

	/**
	 * Get the success flag.
	 *
	 * @return {@code true} if the request was processed successfully
	 */
	@Schema(description = "Indicates if the request was processed successfully.",
			requiredMode = Schema.RequiredMode.REQUIRED)
	Boolean getSuccess();

	/**
	 * Get the code.
	 *
	 * @return the code
	 */
	@Schema(description = "An optional error code, included sometimes when `success` is `false`.")
	String getCode();

	/**
	 * Get the message.
	 *
	 * @return the message
	 */
	@Schema(description = "An optional message, often an error message when `success` is `false`.")
	String getMessage();

}
