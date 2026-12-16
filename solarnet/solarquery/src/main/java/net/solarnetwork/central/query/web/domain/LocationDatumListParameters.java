/* ==================================================================
 * LocationDatumListParameters.java - 16/12/2026 6:10:12 pm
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
import io.swagger.v3.oas.annotations.media.Schema;
import net.solarnetwork.central.web.domain.AggregationParameters;
import net.solarnetwork.central.web.domain.ApiDocs;
import net.solarnetwork.central.web.domain.DateRangeParameters;
import net.solarnetwork.central.web.domain.LocalDateRangeParameters;
import net.solarnetwork.central.web.domain.LocationIdsParameters;
import net.solarnetwork.central.web.domain.MostRecentParameters;
import net.solarnetwork.central.web.domain.PagingParameters;
import net.solarnetwork.central.web.domain.PropertyNamesParameters;
import net.solarnetwork.central.web.domain.SortParameters;
import net.solarnetwork.central.web.domain.SourceIdsParameters;

/**
 * The query parameters of the location datum list method.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@JsonPropertyOrder({ "locationId", "locationIds", "sourceId", "sourceIds", "startDate", "endDate",
		"localStartDate", "localEndDate", "mostRecent", "aggregation", "partialAggregation",
		"propertyName", "propertyNames", "withoutTotalResultsCount", "max", "offset", "sorts[0].sortKey",
		"sorts[0].descending", "sorts[1].sortKey", "sorts[1].descending" })
public interface LocationDatumListParameters extends LocationIdsParameters, SourceIdsParameters,
		DateRangeParameters, LocalDateRangeParameters, MostRecentParameters, AggregationParameters,
		PropertyNamesParameters, PagingParameters, SortParameters {

	/**
	 * Get the location ID.
	 *
	 * @return the value
	 */
	@Override
	@Schema(description = "The ID of a single location to return data for. "
			+ "You can look up available IDs with the " + "[location lookup]("
			+ QueryApiDocs.QUERY_API_URL + "#location-lookup)" + " method.")
	Long getLocationId();

	/**
	 * Get the source ID.
	 *
	 * @return the value
	 */
	@Override
	@Schema(description = "The ID of a single source to restrict the results " + "to. A "
			+ ApiDocs.WILDCARD_PATTERN_LINK + " can be used to restrict the results to only "
			+ "source IDs that match the pattern.")
	String getSourceId();

	/**
	 * Get the aggregation.
	 *
	 * @return the value
	 */
	@Override
	@Schema(description = ApiDocs.AGGREGATION_DESCRIPTION + """
			 Some aggregations limit the time range: a longer range switches to a larger
			aggregation. `*Minute` aggregations switch to `Hour` past 7 days, `Hour` to `Day`
			past 32 days, `Day` to `Month` past 731 days, and the `*HourOf*` and `*DayOf*` types
			to `Month` past 3653 days. To avoid the switch, break the query into several with
			ranges no larger than these limits.""",
			allowableValues = { "FiveMinute", "TenMinute", "FifteenMinute", "ThirtyMinute", "Hour",
					"HourOfDay", "SeasonalHourOfDay", "HourOfYear", "Day", "DayOfWeek",
					"SeasonalDayOfWeek", "DayOfYear", "Week", "WeekOfYear", "Month", "Year",
					"RunningTotal" })
	String getAggregation();

	/**
	 * Get the without total results count flag.
	 *
	 * @return the value
	 */
	@Schema(description = """
			If `true` then the results do **not** include a `totalResults` value, so the query
			runs faster. To get every page of results, request pages until one has fewer than the
			requested `max` results.""")
	Boolean getWithoutTotalResultsCount();

	/**
	 * Get the maximum result count.
	 *
	 * @return the value
	 */
	@Override
	@Schema(description = ApiDocs.MAX_DESCRIPTION + " At most 1000 results are returned per page: a "
			+ "larger value returns 1000 results.", minimum = "1", maximum = "1000")
	Integer getMax();

	/**
	 * Get the first sort key.
	 *
	 * @return the value
	 */
	@Override
	@Schema(description = ApiDocs.SORT_KEY_DESCRIPTION + " " + ApiDocs.SORT_NOTE,
			allowableValues = { "created", "loc", "source", "stream", "time" })
	String getSort0Key();

	/**
	 * Get the second sort key.
	 *
	 * @return the value
	 */
	@Override
	@Schema(description = "A second property name to sort the results by, "
			+ "after `sorts[0].sortKey`.",
			allowableValues = { "created", "loc", "source", "stream", "time" })
	String getSort1Key();

}
