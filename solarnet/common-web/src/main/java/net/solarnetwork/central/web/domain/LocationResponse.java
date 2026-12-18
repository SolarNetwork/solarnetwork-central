/* ==================================================================
 * LocationResponse.java - 16/12/2026 6:10:32 pm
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

import java.math.BigDecimal;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * A location, as included in other objects.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "Location", description = "A location. Only the properties that are set are included.")
@JsonPropertyOrder({ "name", "country", "region", "stateOrProvince", "postalCode", "locality", "street",
		"lat", "lon", "el", "zone" })
public interface LocationResponse {

	/**
	 * Get the name.
	 *
	 * @return the name
	 */
	@Schema(description = "The location name.")
	String getName();

	/**
	 * Get the country.
	 *
	 * @return the country
	 */
	@Schema(description = "The 2-character country code.", example = "NZ")
	String getCountry();

	/**
	 * Get the region.
	 *
	 * @return the region
	 */
	@Schema(description = "The region.")
	String getRegion();

	/**
	 * Get the state or province.
	 *
	 * @return the state or province
	 */
	@Schema(description = "The state or province.")
	String getStateOrProvince();

	/**
	 * Get the postal code.
	 *
	 * @return the postal code
	 */
	@Schema(description = "The postal code.")
	String getPostalCode();

	/**
	 * Get the locality.
	 *
	 * @return the locality
	 */
	@Schema(description = "The locality, or city.", example = "Wellington")
	String getLocality();

	/**
	 * Get the street.
	 *
	 * @return the street
	 */
	@Schema(description = "The street address.")
	String getStreet();

	/**
	 * Get the latitude.
	 *
	 * @return the latitude
	 */
	@Schema(description = "The latitude, in decimal degrees.")
	BigDecimal getLat();

	/**
	 * Get the longitude.
	 *
	 * @return the longitude
	 */
	@Schema(description = "The longitude, in decimal degrees.")
	BigDecimal getLon();

	/**
	 * Get the elevation.
	 *
	 * @return the elevation
	 */
	@Schema(description = "The elevation, in meters.")
	BigDecimal getEl();

	/**
	 * Get the time zone.
	 *
	 * @return the time zone
	 */
	@Schema(description = "The time zone identifier.", example = "Pacific/Auckland")
	String getZone();

}
