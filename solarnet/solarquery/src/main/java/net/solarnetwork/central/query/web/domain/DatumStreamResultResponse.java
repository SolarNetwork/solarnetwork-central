/* ==================================================================
 * DatumStreamResultResponse.java - 16/12/2026 6:10:16 pm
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
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import net.solarnetwork.central.web.domain.DatumStreamMetadataResponse;
import net.solarnetwork.central.web.domain.ResultResponse;

/**
 * The datum stream methods' response.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "DatumStreamResult",
		description = "The datum stream metadata and the datum arrays that refer to it.")
@JsonPropertyOrder({ "success", "code", "message", "meta", "data" })
public interface DatumStreamResultResponse extends ResultResponse {

	/**
	 * Get the stream metadata.
	 *
	 * @return the metadata
	 */
	@Schema(description = "The metadata of each stream in `data`.")
	DatumStreamMetadataResponse[] getMeta();

	/**
	 * Get the datum.
	 *
	 * @return the datum
	 */
	@ArraySchema(arraySchema = @Schema(description = QueryApiDocs.STREAM_DATA_DESCRIPTION),
			schema = @Schema(type = "array", description = "A datum stream datum array."))
	Object[] getData();

}
