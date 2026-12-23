/* ==================================================================
 * LocationRequestLocationInput.java - 24/12/2026 9:38:20 am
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
import io.swagger.v3.oas.annotations.media.Schema.RequiredMode;
import net.solarnetwork.central.web.domain.LocationResponse;

/**
 * The location of a location request to submit.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "LocationRequestLocationInput", description = """
		The details of a requested location. Either `region` or `stateOrProvince` is required, as
		well as the properties marked required. Details more specific than the locality, such as a
		street address or GPS coordinates, are usually not appropriate, because locations are
		public.""")
@JsonPropertyOrder({ "name", "country", "region", "stateOrProvince", "postalCode", "locality", "street",
		"lat", "lon", "el", "zone" })
public interface LocationRequestLocationInput extends LocationResponse {

	@Override
	@Schema(description = """
			A general display name for the location, such as the locality along with the state or
			province abbreviation.""", requiredMode = RequiredMode.REQUIRED,
			example = "Windy Wellington")
	String getName();

	@Override
	@Schema(description = "The 2-character ISO 3166 country code.", requiredMode = RequiredMode.REQUIRED,
			example = "NZ")
	String getCountry();

	@Override
	@Schema(description = "The locality, or city.", requiredMode = RequiredMode.REQUIRED,
			example = "Wellington City")
	String getLocality();

	@Override
	@Schema(description = "The time zone identifier, from the tz database.",
			requiredMode = RequiredMode.REQUIRED, example = "Pacific/Auckland")
	String getZone();

}
