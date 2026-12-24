/* ==================================================================
 * LocationRequestResponse.java - 24/12/2026 9:44:18 am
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

package net.solarnetwork.central.reg.web.domain.location;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;
import net.solarnetwork.central.reg.web.domain.UserApiDocs;

/**
 * A location request.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "LocationRequest", description = "A request for a new location source.")
@JsonPropertyOrder({ "id", "created", "modified", "userId", "status", "locationId", "message", "data" })
public interface LocationRequestResponse {

	/**
	 * Get the ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The request ID, assigned by SolarNetwork.", example = "1")
	Long getId();

	/**
	 * Get the creation date.
	 *
	 * @return the value
	 */
	@Schema(description = "The date the request was submitted, " + UserApiDocs.TIMESTAMP_FORM + ".",
			example = "2026-12-24 03:51:42.380936Z")
	String getCreated();

	/**
	 * Get the modification date.
	 *
	 * @return the value
	 */
	@Schema(description = "The date the request was last changed, " + UserApiDocs.TIMESTAMP_FORM + ".",
			example = "2026-12-24 03:51:42.380936Z")
	String getModified();

	/**
	 * Get the user ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of the account that submitted the request.", example = "123")
	Long getUserId();

	/**
	 * Get the status.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The request status. `Submitted` requests have not been processed yet. SolarNetwork
			administrators then set one of the others: `Rejected`, with the reason in `message`; or
			`Duplicate` or `Created`, with the ID of the location in `locationId`.""",
			allowableValues = { "Submitted", "Rejected", "Duplicate", "Created" })
	String getStatus();

	/**
	 * Get the location ID.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The ID of the location assigned to the request, either an existing location or one
			created for the request. SolarNetwork administrators assign it when they process the
			request.""")
	Long getLocationId();

	/**
	 * Get the message.
	 *
	 * @return the value
	 */
	@Schema(description = "A message about the status, such as why the request was rejected.")
	String getMessage();

	/**
	 * Get the request details.
	 *
	 * @return the value
	 */
	@Schema(description = "The request details, as submitted.")
	LocationRequestInfoResponse getData();

}
