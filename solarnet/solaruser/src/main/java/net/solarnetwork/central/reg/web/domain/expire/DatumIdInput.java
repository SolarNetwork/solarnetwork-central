/* ==================================================================
 * DatumIdInput.java - 27/12/2026 8:20:00 am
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

package net.solarnetwork.central.reg.web.domain.expire;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * The identifier of a datum to delete.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "DatumIdInput", description = """
		The identifier of a node datum to delete: a `timestamp` and either a `streamId`, or an `objectId`
		and a `sourceId`.""")
@JsonPropertyOrder({ "objectId", "sourceId", "streamId", "timestamp" })
public interface DatumIdInput {

	/**
	 * Get the node ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The node ID. Ignored if there is a `streamId`.", example = "123")
	Long getObjectId();

	/**
	 * Get the source ID.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The source ID. A wildcard pattern cannot be used. Ignored if there is a `streamId`.""",
			example = "/meter/1")
	String getSourceId();

	/**
	 * Get the stream ID.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The ID of the datum stream, which can be used in place of the node and source IDs.""",
			format = "uuid", example = ExpireApiDocs.STREAM_ID_EXAMPLE)
	String getStreamId();

	/**
	 * Get the datum date.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The exact date of the datum, in `yyyy-MM-dd HH:mm:ss.SSS'Z'` form in the UTC time zone. The
			fraction of a second is optional, and a `T` can be used in place of the space. It can also be
			a number of milliseconds since the epoch.""", requiredMode = Schema.RequiredMode.REQUIRED,
			example = "2026-12-24 02:30:00Z")
	String getTimestamp();

}
