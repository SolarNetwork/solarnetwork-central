/* ==================================================================
 * LocationRequestFindParameters.java - 24/12/2026 9:32:10 am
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

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import net.solarnetwork.central.web.domain.ApiDocs;

/**
 * The query parameters of the location request list method.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "LocationRequestFindParameters", description = "Location request search criteria.")
@JsonPropertyOrder({ "requestStatus", "requestStatuses", "location.name", "locationId", "locationIds" })
public interface LocationRequestFindParameters {

	/**
	 * Get the request status.
	 *
	 * @return the value
	 */
	@Schema(description = "A single request status to match.",
			allowableValues = { "Submitted", "Rejected", "Duplicate", "Created" })
	String getRequestStatus();

	/**
	 * Get the request statuses.
	 *
	 * @return the value
	 */
	@ArraySchema(
			arraySchema = @Schema(
					description = "A list of request statuses to match. " + ApiDocs.LIST_FORMS),
			schema = @Schema(allowableValues = { "Submitted", "Rejected", "Duplicate", "Created" }))
	String[] getRequestStatuses();

	/**
	 * Get the location name.
	 *
	 * @return the value
	 */
	@JsonProperty("location.name")
	@Schema(description = """
			Text to search for, matching words that start with the given text in the source ID, or
			in the name, country, region, state or province, locality, or postal code of the
			location.""", example = "Wellington")
	String getLocationName();

	/**
	 * Get the location ID.
	 *
	 * @return the value
	 */
	@Schema(description = """
			A single location ID to match: the location created for a request, or the existing one
			a request duplicates.""")
	Long getLocationId();

	/**
	 * Get the location IDs.
	 *
	 * @return the value
	 */
	@Schema(description = "A list of location IDs to match. " + ApiDocs.LIST_FORMS)
	Long[] getLocationIds();

}
