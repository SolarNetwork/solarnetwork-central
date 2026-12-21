/* ==================================================================
 * DatumStreamMetadataResponse.java - 16/12/2026 6:10:34 pm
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
 * Datum stream metadata.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "DatumStreamMetadata",
		description = """
				The metadata of a datum stream: its IDs, time zone, location, and datum property names.
				The
				property name lists only grow: new names are added at the end, and none is removed or
				reordered. See [datum stream metadata](""" + ApiDocs.SOLARNET_GLOBAL_OBJECTS_URL
				+ "#datum-stream-metadata).")
@JsonPropertyOrder({ "streamId", "zone", "kind", "objectId", "sourceId", "location", "i", "a", "s" })
public interface DatumStreamMetadataResponse extends DatumStreamMetadataIdResponse {

	/**
	 * Get the time zone.
	 *
	 * @return the time zone
	 */
	@Schema(description = "The time zone of the stream's location.", example = "Pacific/Auckland")
	String getZone();

	/**
	 * Get the location.
	 *
	 * @return the location
	 */
	@Schema(description = "The stream's location, if available.")
	LocationResponse getLocation();

	/**
	 * Get the instantaneous property names.
	 *
	 * @return the names
	 */
	@Schema(description = "The instantaneous datum property names, in order.")
	String[] getI();

	/**
	 * Get the accumulating property names.
	 *
	 * @return the names
	 */
	@Schema(description = "The accumulating datum property names, in order.")
	String[] getA();

	/**
	 * Get the status property names.
	 *
	 * @return the names
	 */
	@Schema(description = "The status datum property names, in order.")
	String[] getS();

}
