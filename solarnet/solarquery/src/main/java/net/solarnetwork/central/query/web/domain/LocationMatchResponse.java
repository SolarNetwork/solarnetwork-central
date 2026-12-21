/* ==================================================================
 * LocationMatchResponse.java - 16/12/2026 6:10:18 pm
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

package net.solarnetwork.central.query.web.domain;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * A location found by the location lookup method.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "LocationMatch",
		description = "A location. Only the properties that are set are " + "included.")
@JsonPropertyOrder({ "id", "country", "region", "stateOrProvince", "locality", "postalCode", "zone" })
public interface LocationMatchResponse {

	/**
	 * Get the ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The unique ID of the location.", example = "11")
	Long getId();

	/**
	 * Get the country.
	 *
	 * @return the value
	 */
	@Schema(description = "The 2-character country code of the location.", example = "NZ")
	String getCountry();

	/**
	 * Get the region.
	 *
	 * @return the value
	 */
	@Schema(description = "The region of the location.")
	String getRegion();

	/**
	 * Get the state or province.
	 *
	 * @return the value
	 */
	@Schema(description = "The state or province of the location.")
	String getStateOrProvince();

	/**
	 * Get the locality.
	 *
	 * @return the value
	 */
	@Schema(description = "The locality or city of the location.", example = "Wellington")
	String getLocality();

	/**
	 * Get the postal code.
	 *
	 * @return the value
	 */
	@Schema(description = "The postal code of the location.")
	String getPostalCode();

	/**
	 * Get the time zone.
	 *
	 * @return the value
	 */
	@Schema(description = "The time zone of the location.", example = "Pacific/Auckland")
	String getZone();

}
