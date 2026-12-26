/* ==================================================================
 * DatumIdResponse.java - 27/12/2026 8:20:00 am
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
 * The identifier of a datum that was deleted.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "DatumId", description = "The identifier of a node datum.")
@JsonPropertyOrder({ "kind", "streamId", "objectId", "sourceId", "timestamp", "aggregation" })
public interface DatumIdResponse {

	/**
	 * Get the kind.
	 *
	 * @return the value
	 */
	@Schema(description = "The kind of datum, which is always `n` for node.", allowableValues = { "n" },
			example = "n")
	String getKind();

	/**
	 * Get the stream ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The stream ID.", format = "uuid", example = ExpireApiDocs.STREAM_ID_EXAMPLE)
	String getStreamId();

	/**
	 * Get the node ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The node ID.", example = "123")
	Long getObjectId();

	/**
	 * Get the source ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The source ID.", example = "/meter/1")
	String getSourceId();

	/**
	 * Get the datum date.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The date of the datum, in `yyyy-MM-dd HH:mm:ss.SSSSSS'Z'` form in the UTC time zone, without
			the fraction of a second when it is zero.""", example = "2026-12-24 02:30:00Z")
	String getTimestamp();

	/**
	 * Get the aggregation.
	 *
	 * @return the value
	 */
	@Schema(description = "The aggregation, which is always `None`.", allowableValues = { "None" },
			example = "None")
	String getAggregation();

}
