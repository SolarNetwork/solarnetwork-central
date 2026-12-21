/* ==================================================================
 * DatumStreamMetadataIdResponse.java - 16/12/2026 6:10:33 pm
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
 * Datum stream metadata IDs.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "DatumStreamMetadataId", description = "The IDs of a datum stream.")
@JsonPropertyOrder({ "streamId", "kind", "objectId", "sourceId" })
public interface DatumStreamMetadataIdResponse {

	/**
	 * Get the stream ID.
	 *
	 * @return the stream ID
	 */
	@Schema(description = "The stream's unique ID, assigned by SolarNetwork.", format = "uuid",
			example = "7714f762-2361-4ec2-98ab-7e96807b32a6")
	String getStreamId();

	/**
	 * Get the stream kind.
	 *
	 * @return the kind
	 */
	@Schema(description = "The stream kind: `n` for a node stream or `l` for a location stream.",
			allowableValues = { "n", "l" }, example = "n")
	String getKind();

	/**
	 * Get the object ID.
	 *
	 * @return the object ID
	 */
	@Schema(description = "The node or location ID, as `kind` says.", example = "123")
	Long getObjectId();

	/**
	 * Get the source ID.
	 *
	 * @return the source ID
	 */
	@Schema(description = "The source ID.", example = "/meter/1")
	String getSourceId();

}
