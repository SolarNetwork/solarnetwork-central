/* ==================================================================
 * LocationSourceMetadataResponse.java - 16/12/2026 6:10:24 pm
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
import net.solarnetwork.central.web.domain.LocationResponse;
import net.solarnetwork.central.web.domain.MetadataResponse;

/**
 * The metadata of a location datum source.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "LocationSourceMetadata", description = "The metadata of a location datum source.")
@JsonPropertyOrder({ "locationId", "sourceId", "location", "m", "pm", "t" })
public interface LocationSourceMetadataResponse extends MetadataResponse {

	/**
	 * Get the location ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The location ID.", example = "11")
	Long getLocationId();

	/**
	 * Get the source ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The source ID.", example = "OpenWeatherMap")
	String getSourceId();

	/**
	 * Get the location.
	 *
	 * @return the value
	 */
	@Schema(description = "The location, included only when a `query` or "
			+ "`location.*` parameter is given.")
	LocationResponse getLocation();

}
