/* ==================================================================
 * LocationSearchParameters.java - 16/12/2026 6:10:11 pm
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

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;
import net.solarnetwork.central.web.domain.PagingParameters;

/**
 * The query parameters of the location lookup method.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@JsonPropertyOrder({ "location.name", "location.country", "location.region", "location.stateOrProvince",
		"location.locality", "location.postalCode", "location.timeZoneId", "max", "offset" })
public interface LocationSearchParameters extends PagingParameters {

	/**
	 * Get the name.
	 *
	 * @return the value
	 */
	@JsonProperty("location.name")
	@Schema(description = "Text to search for, such as a location name.")
	String getName();

	/**
	 * Get the country.
	 *
	 * @return the value
	 */
	@JsonProperty("location.country")
	@Schema(description = "A 2-character country code for the country the " + "location represents.",
			example = "NZ")
	String getCountry();

	/**
	 * Get the region.
	 *
	 * @return the value
	 */
	@JsonProperty("location.region")
	@Schema(description = "A region name the location represents.")
	String getRegion();

	/**
	 * Get the state or province.
	 *
	 * @return the value
	 */
	@JsonProperty("location.stateOrProvince")
	@Schema(description = "A state or province name the location represents.")
	String getStateOrProvince();

	/**
	 * Get the locality.
	 *
	 * @return the value
	 */
	@JsonProperty("location.locality")
	@Schema(description = "A locality or city name the location represents.")
	String getLocality();

	/**
	 * Get the postal code.
	 *
	 * @return the value
	 */
	@JsonProperty("location.postalCode")
	@Schema(description = "A postal code for the place the location represents.")
	String getPostalCode();

	/**
	 * Get the time zone ID.
	 *
	 * @return the value
	 */
	@JsonProperty("location.timeZoneId")
	@Schema(description = "A time zone name for the location, such as "
			+ "`Pacific/Auckland`. This must match exactly.", example = "Pacific/Auckland")
	String getTimeZoneId();

}
