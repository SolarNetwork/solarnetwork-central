/* ==================================================================
 * LocationDatumResponse.java - 16/12/2026 6:10:31 pm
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
 * A location datum.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "LocationDatum", description = "A location datum. " + """
		The datum sample properties, such as `watts`, are returned directly on the object. For an
		aggregate, instantaneous properties also have `_min` and `_max` values, such as
		`watts_min` and `watts_max`.""", additionalProperties = Schema.AdditionalPropertiesValue.TRUE)
@JsonPropertyOrder({ "created", "localDate", "localTime", "locationId", "sourceId", "tags" })
public interface LocationDatumResponse extends BaseDatumResponse {

	/**
	 * Get the location ID.
	 *
	 * @return the location ID
	 */
	@Schema(description = "The location ID.", example = "11")
	Long getLocationId();

}
