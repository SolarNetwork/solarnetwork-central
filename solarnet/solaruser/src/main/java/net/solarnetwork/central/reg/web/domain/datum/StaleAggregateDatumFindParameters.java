/* ==================================================================
 * StaleAggregateDatumFindParameters.java - 25/12/2026 7:03:23 am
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
import net.solarnetwork.central.web.domain.PagingParameters;
import net.solarnetwork.central.web.domain.SortParameters;
import net.solarnetwork.central.web.domain.SourceIdsParameters;

/**
 * Stale datum aggregate search criteria.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "StaleDatumAggregateFindParameters",
		description = "Stale datum aggregate search criteria.")
@JsonPropertyOrder({ "nodeId", "nodeIds", "sourceId", "sourceIds", "startDate", "endDate",
		"localStartDate", "localEndDate", "type", "withoutTotalResultsCount", "max", "offset",
		"sorts[0].sortKey", "sorts[0].descending", "sorts[1].sortKey", "sorts[1].descending" })
public interface StaleAggregateDatumFindParameters extends NodeIdsParameters, SourceIdsParameters,
		DateRangeParameters, LocalDateRangeParameters, PagingParameters, SortParameters {

	/**
	 * Get the aggregation level.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The aggregation level to list: `h` for hours, `d` for days, or `m` for months. All levels
			are listed if not given.""", allowableValues = { "h", "d", "m" })
	String getType();

	/**
	 * Get the without total results count flag.
	 *
	 * @return the value
	 */
	@Schema(description = """
			If `true` then a page of results, when `max` is given, does **not** include a
			`totalResults` value, so the query runs faster. To get every page of results, request
			pages until one has fewer than the requested `max` results.""")
	Boolean getWithoutTotalResultsCount();

	/**
	 * Get the first sort key.
	 *
	 * @return the value
	 */
	@Override
	@Schema(description = ApiDocs.SORT_KEY_DESCRIPTION + " The `time` key is the start of the period. "
			+ "The default order is by `kind`, `time`, then `stream`. " + ApiDocs.SORT_NOTE,
			allowableValues = { "kind", "stream", "time" })
	String getSort0Key();

	/**
	 * Get the second sort key.
	 *
	 * @return the value
	 */
	@Override
	@Schema(description = "A second property name to sort the results by, after `sorts[0].sortKey`.",
			allowableValues = { "kind", "stream", "time" })
	String getSort1Key();

}
