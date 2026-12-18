/* ==================================================================
 * LocationDatumMostRecentParameters.java - 16/12/2026 6:10:13 pm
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
import net.solarnetwork.central.web.domain.ApiDocs;
import net.solarnetwork.central.web.domain.DateRangeParameters;
import net.solarnetwork.central.web.domain.LocalDateRangeParameters;
import net.solarnetwork.central.web.domain.LocationIdsParameters;
import net.solarnetwork.central.web.domain.PagingParameters;
import net.solarnetwork.central.web.domain.PropertyNamesParameters;
import net.solarnetwork.central.web.domain.SourceIdsParameters;

/**
 * The query parameters of the most recent location datum method.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@JsonPropertyOrder({ "locationId", "locationIds", "sourceId", "sourceIds", "startDate", "endDate",
		"localStartDate", "localEndDate", "aggregation", "propertyName", "propertyNames", "max",
		"offset" })
public interface LocationDatumMostRecentParameters extends LocationIdsParameters, SourceIdsParameters,
		DateRangeParameters, LocalDateRangeParameters, PropertyNamesParameters, PagingParameters {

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
	 * Get the source IDs.
	 *
	 * @return the value
	 */
	@Override
	@Schema(description = "A list of source IDs to restrict the results to. "
			+ "If not provided, the most recent datum of _all_ " + "sources is returned. "
			+ ApiDocs.LIST_FORMS)
	String[] getSourceIds();

	/**
	 * Get the aggregation.
	 *
	 * @return the value
	 */
	@Schema(description = "An optional " + ApiDocs.AGGREGATION_TYPE_LINK
			+ " to return the most recent aggregate datum of that"
			+ " level, instead of the raw datum. See the " + "[SolarNet aggregation]("
			+ ApiDocs.AGGREGATION_GUIDE_URL + ") guide for more info.",
			allowableValues = { "Hour", "Day", "Month" })
	String getAggregation();

}
