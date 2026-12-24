/* ==================================================================
 * StaleAggregateDatumMarkParameters.java - 25/12/2026 7:03:23 am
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

package net.solarnetwork.central.reg.web.domain.datum;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;
import net.solarnetwork.central.web.domain.ApiDocs;
import net.solarnetwork.central.web.domain.DateRangeParameters;
import net.solarnetwork.central.web.domain.LocalDateRangeParameters;
import net.solarnetwork.central.web.domain.NodeIdsParameters;
import net.solarnetwork.central.web.domain.SourceIdsParameters;

/**
 * The form fields that choose the datum aggregates to mark as stale.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "StaleDatumAggregateMarkParameters",
		description = "The criteria of the datum aggregates to mark as stale.")
@JsonPropertyOrder({ "nodeId", "nodeIds", "sourceId", "sourceIds", "startDate", "endDate",
		"localStartDate", "localEndDate", "type" })
public interface StaleAggregateDatumMarkParameters
		extends NodeIdsParameters, SourceIdsParameters, DateRangeParameters, LocalDateRangeParameters {

	/**
	 * Get the node IDs.
	 *
	 * @return the value
	 */
	@Override
	@Schema(description = "A comma-delimited list of node IDs.", implementation = String.class)
	Long[] getNodeIds();

	/**
	 * Get the source ID.
	 *
	 * @return the value
	 */
	@Override
	@Schema(description = "The ID of a single source to mark. A " + ApiDocs.WILDCARD_PATTERN_LINK
			+ " can be used to mark all the sources with IDs that match the pattern.")
	String getSourceId();

	/**
	 * Get the source IDs.
	 *
	 * @return the value
	 */
	@Override
	@Schema(description = """
			A comma-delimited list of source IDs to mark. All the sources of the nodes are marked if no
			source ID is given.""", implementation = String.class)
	String[] getSourceIds();

	/**
	 * Get the aggregation level.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The aggregation level to mark: `h` for hours, `d` for days, or `m` for months. Hours are
			computed from datum, days from hours, and months from days. Re-computing an hour also
			re-computes its day, and re-computing a day its month.""",
			allowableValues = { "h", "d", "m" }, defaultValue = "h")
	String getType();

}
