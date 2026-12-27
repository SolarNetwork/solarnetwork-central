/* ==================================================================
 * DatumExportFilterResponse.java - 27/12/2026 10:00:00 pm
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

package net.solarnetwork.central.reg.web.domain.export;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;
import net.solarnetwork.domain.datum.Aggregation;
import net.solarnetwork.domain.datum.DatumReadingType;

/**
 * The datum an export includes.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "DatumExportFilter", description = "The datum to export.")
@JsonPropertyOrder({ "nodeIds", "sourceIds", "aggregation", "aggregationKey", "readingType" })
public interface DatumExportFilterResponse {

	/**
	 * Get the node IDs.
	 *
	 * @return the value
	 */
	@Schema(description = ExportApiDocs.NODE_IDS, example = "[123,234]")
	Long[] getNodeIds();

	/**
	 * Get the source IDs.
	 *
	 * @return the value
	 */
	@Schema(description = ExportApiDocs.SOURCE_IDS, example = "[\"/meter/1\",\"/inverter/*\"]")
	String[] getSourceIds();

	/**
	 * Get the aggregation.
	 *
	 * @return the value
	 */
	@Schema(description = "The aggregation. Left out if none was given.", example = "Hour")
	Aggregation getAggregation();

	/**
	 * Get the aggregation key.
	 *
	 * @return the value
	 */
	@Schema(description = "The key of the `aggregation`, which is `0` for none.", example = "h")
	String getAggregationKey();

	/**
	 * Get the reading type.
	 *
	 * @return the value
	 */
	@Schema(description = "The reading type. Left out if none was given.")
	DatumReadingType getReadingType();

}
