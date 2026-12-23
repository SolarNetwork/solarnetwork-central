/* ==================================================================
 * LocationRequestInfoInput.java - 24/12/2026 9:35:42 am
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

/**
 * The location request details to submit.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "LocationRequestInfoInput", description = "The details of a requested location source.")
@JsonPropertyOrder({ "sourceId", "features", "location" })
public interface LocationRequestInfoInput {

	/**
	 * Get the source ID.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The source ID wanted for the location source, or the base source ID if more than one
			source will be needed.""", requiredMode = RequiredMode.REQUIRED, example = "OpenWeatherMap")
	String getSourceId();

	/**
	 * Get the features.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The features wanted from the source: `day` for day information such as sunrise and
			sunset, `forecast` for weather forecasts, `price` for pricing, and `weather` for
			weather observations.""", requiredMode = RequiredMode.REQUIRED,
			example = "[\"weather\", \"day\", \"forecast\"]")
	String[] getFeatures();

	/**
	 * Get the location.
	 *
	 * @return the value
	 */
	@Schema(description = "The details of the location.", requiredMode = RequiredMode.REQUIRED)
	LocationRequestLocationInput getLocation();

}
