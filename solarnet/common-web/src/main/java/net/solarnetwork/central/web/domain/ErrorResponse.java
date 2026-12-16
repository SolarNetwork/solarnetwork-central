/* ==================================================================
 * ErrorResponse.java - 16/12/2026 6:10:27 pm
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
 * An error response.
 *
 * <p>
 * Errors found by an API method give a general response object with
 * {@code success} {@code false}. Errors found before an API method runs, such
 * as a missing required parameter or an unknown path, also include
 * {@code timestamp}, {@code status}, {@code error}, and {@code path}.
 * </p>
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "Error", description = """
		An error response. Errors found by the API method give a general response object with
		`success` set to `false` and usually a `message`. Errors found before the API method runs,
		such as a missing required parameter, also have `timestamp`, `status`, `error`, and `path`.""")
@JsonPropertyOrder({ "success", "code", "message", "errors", "timestamp", "status", "error", "path" })
public interface ErrorResponse extends ResultResponse {

	/**
	 * Get the success flag.
	 *
	 * @return always {@code false}
	 */
	@Override
	@Schema(description = "Always `false` for an error.", requiredMode = Schema.RequiredMode.REQUIRED,
			example = "false")
	Boolean getSuccess();

	/**
	 * Get the error details.
	 *
	 * @return the details
	 */
	@Schema(description = "Details of the error, such as each request parameter that is not valid.")
	ErrorDetailResponse[] getErrors();

	/**
	 * Get the timestamp.
	 *
	 * @return the timestamp
	 */
	@Schema(description = "The date of the error, for errors found before the API method runs.",
			example = "2026-12-16 08:52:07.552Z")
	String getTimestamp();

	/**
	 * Get the HTTP status.
	 *
	 * @return the status
	 */
	@Schema(description = "The HTTP status code, for errors found before the API method runs.",
			example = "400")
	Integer getStatus();

	/**
	 * Get the HTTP status reason.
	 *
	 * @return the reason
	 */
	@Schema(description = "The HTTP status reason, for errors found before the API method runs.",
			example = "Bad Request")
	String getError();

	/**
	 * Get the request path.
	 *
	 * @return the path
	 */
	@Schema(description = "The request path, for errors found before the API method runs.")
	String getPath();

}
