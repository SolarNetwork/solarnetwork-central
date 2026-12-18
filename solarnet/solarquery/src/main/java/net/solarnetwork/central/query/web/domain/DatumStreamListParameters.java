/* ==================================================================
 * DatumStreamListParameters.java - 16/12/2026 6:10:12 pm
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
import net.solarnetwork.central.web.domain.CombiningParameters;
import net.solarnetwork.central.web.domain.DateRangeParameters;
import net.solarnetwork.central.web.domain.LocalDateRangeParameters;
import net.solarnetwork.central.web.domain.MostRecentParameters;
import net.solarnetwork.central.web.domain.NodeIdsParameters;
import net.solarnetwork.central.web.domain.PagingParameters;
import net.solarnetwork.central.web.domain.PropertyNamesParameters;
import net.solarnetwork.central.web.domain.SortParameters;
import net.solarnetwork.central.web.domain.SourceIdsParameters;
import net.solarnetwork.central.web.domain.StreamAliasParameters;
import net.solarnetwork.central.web.domain.StreamIdsParameters;

/**
 * The query parameters of the datum stream datum list method.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@JsonPropertyOrder({ "nodeId", "nodeIds", "sourceId", "sourceIds", "streamId", "streamIds", "startDate",
		"endDate", "localStartDate", "localEndDate", "mostRecent", "aggregation", "partialAggregation",
		"propertyName", "propertyNames", "includeStreamAliases", "combiningType", "nodeIdMaps",
		"sourceIdMaps", "max", "offset", "sorts[0].sortKey", "sorts[0].descending", "sorts[1].sortKey",
		"sorts[1].descending" })
public interface DatumStreamListParameters
		extends NodeIdsParameters, SourceIdsParameters, StreamIdsParameters, DateRangeParameters,
		LocalDateRangeParameters, MostRecentParameters, AggregationParameters, CombiningParameters,
		PropertyNamesParameters, StreamAliasParameters, PagingParameters, SortParameters {

	/**
	 * Get the source ID.
	 *
	 * @return the value
	 */
	@Override
	@Schema(description = "The ID of a single source to restrict the results to. A "
			+ ApiDocs.WILDCARD_PATTERN_LINK + " can be used to restrict the results to only "
			+ "source IDs that match the pattern. Also, read more" + " about how [source IDs resolve]("
			+ ApiDocs.QUERY_GLOBAL_OBJECTS_URL + "#source-id-resolving) with [security policy]("
			+ ApiDocs.SOLARNET_GLOBAL_OBJECTS_URL + "#security-policy) restrictions.")
	String getSourceId();

	/**
	 * Get the most recent flag.
	 *
	 * @return the value
	 */
	@Override
	@Schema(description = ApiDocs.MOST_RECENT_DESCRIPTION + " " + QueryApiDocs.MOST_RECENT_START_NOTE)
	Boolean getMostRecent();

	/**
	 * Get the aggregation.
	 *
	 * @return the value
	 */
	@Override
	@Schema(description = ApiDocs.AGGREGATION_DESCRIPTION
			+ " The `Minute` type is not supported, and the "
			+ "`*Minute` types are limited to a time range of 840"
			+ " hours (5 weeks): a longer range gives a `422` " + "error.",
			allowableValues = { "FiveMinute", "TenMinute", "FifteenMinute", "ThirtyMinute", "Hour",
					"HourOfDay", "SeasonalHourOfDay", "HourOfYear", "Day", "DayOfWeek",
					"SeasonalDayOfWeek", "DayOfYear", "Week", "WeekOfYear", "Month", "Year",
					"RunningTotal" })
	String getAggregation();

	/**
	 * Get the maximum result count.
	 *
	 * @return the value
	 */
	@Override
	@Schema(description = ApiDocs.MAX_DESCRIPTION + " There is no limit by default.", minimum = "1")
	Integer getMax();

	/**
	 * Get the first sort key.
	 *
	 * @return the value
	 */
	@Override
	@Schema(description = ApiDocs.SORT_KEY_DESCRIPTION + " " + QueryApiDocs.STREAM_SORT_NOTE + " "
			+ ApiDocs.SORT_NOTE, allowableValues = { "created", "node", "source", "stream", "time" })
	String getSort0Key();

	/**
	 * Get the second sort key.
	 *
	 * @return the value
	 */
	@Override
	@Schema(description = "A second property name to sort the results by, after `sorts[0].sortKey`.",
			allowableValues = { "created", "node", "source", "stream", "time" })
	String getSort1Key();

}
