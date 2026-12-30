/* ==================================================================
 * CloudDatumResponse.java - 31/12/2026 8:00:00 am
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

package net.solarnetwork.central.reg.web.domain.c2c;

import java.util.List;
import java.util.Map;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;
import net.solarnetwork.central.reg.web.domain.UserApiDocs;

/**
 * A datum collected from a cloud service.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "CloudDatum", description = "A datum that was collected from a cloud service.")
@JsonPropertyOrder({ "created", "nodeId", "locationId", "sourceId", "i", "a", "s", "t" })
public interface CloudDatumResponse {

	/**
	 * Get the date.
	 *
	 * @return the value
	 */
	@Schema(description = "The date of the datum, " + UserApiDocs.TIMESTAMP_FORM + ".",
			example = "2026-12-31 01:30:00Z")
	String getCreated();

	/**
	 * Get the node ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The node ID, for the datum stream of a node.", example = "123")
	Long getNodeId();

	/**
	 * Get the location ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The location ID, for the datum stream of a location.")
	Long getLocationId();

	/**
	 * Get the source ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The source ID.", example = "/METER/1")
	String getSourceId();

	/**
	 * Get the instantaneous properties.
	 *
	 * @return the value
	 */
	@Schema(description = "The instantaneous properties, if there are any.",
			example = "{\"watts\":1500}")
	Map<String, Number> getI();

	/**
	 * Get the accumulating properties.
	 *
	 * @return the value
	 */
	@Schema(description = "The accumulating properties, if there are any.",
			example = "{\"wattHours\":10200}")
	Map<String, Number> getA();

	/**
	 * Get the status properties.
	 *
	 * @return the value
	 */
	@Schema(description = "The status properties, if there are any.", example = "{\"mode\":\"auto\"}")
	Map<String, Object> getS();

	/**
	 * Get the tags.
	 *
	 * @return the value
	 */
	@Schema(description = "The tags, if there are any.", example = "[\"online\"]")
	List<String> getT();

}
