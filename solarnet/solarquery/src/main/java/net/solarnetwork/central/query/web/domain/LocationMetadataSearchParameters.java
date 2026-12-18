/* ==================================================================
 * LocationMetadataSearchParameters.java - 16/12/2026 6:10:16 pm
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

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;
import net.solarnetwork.central.web.domain.ApiDocs;
import net.solarnetwork.central.web.domain.LocationIdsParameters;
import net.solarnetwork.central.web.domain.PagingParameters;
import net.solarnetwork.central.web.domain.SourceIdsParameters;

/**
 * The query parameters of the find location datum metadata method.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@JsonPropertyOrder({ "locationId", "locationIds", "sourceId", "sourceIds", "tags", "location.country",
		"location.region", "location.stateOrProvince", "location.locality", "location.postalCode",
		"location.timeZoneId", "max", "offset", "sorts[0].sortKey", "sorts[0].descending",
		"sorts[1].sortKey", "sorts[1].descending" })
public interface LocationMetadataSearchParameters extends LocationIdsParameters, SourceIdsParameters,
		PagingParameters, LocationMetadataSortParameters {

	/**
	 * Get the location ID.
	 *
	 * @return the value
	 */
	@Override
	@Schema(description = "The ID of a single location to restrict the results to.")
	Long getLocationId();

	/**
	 * Get the location IDs.
	 *
	 * @return the value
	 */
	@Override
	@Schema(description = "A list of location IDs to restrict the results to. " + ApiDocs.LIST_FORMS)
	Long[] getLocationIds();

	/**
	 * Get the tags.
	 *
	 * @return the value
	 */
	@Schema(description = """
			A list of tag values to restrict the results to, such as `day`, `price`, or `weather`.
			Tags alone are not accepted: at least one other search parameter, such as `query`,
			`locationId`, `sourceId`, or a `location.*` parameter, is also required.\s"""
			+ ApiDocs.LIST_FORMS)
	String[] getTags();

	/**
	 * Get the country.
	 *
	 * @return the value
	 */
	@JsonProperty("location.country")
	@Schema(description = "The 2-character country code of the location. This"
			+ " must match exactly, including letter case.", example = "NZ")
	String getCountry();

	/**
	 * Get the region.
	 *
	 * @return the value
	 */
	@JsonProperty("location.region")
	@Schema(description = "The region name of the location. This must match "
			+ "exactly, including letter case.")
	String getRegion();

	/**
	 * Get the state or province.
	 *
	 * @return the value
	 */
	@JsonProperty("location.stateOrProvince")
	@Schema(description = "The state or province name of the location. This "
			+ "must match exactly, including letter case.")
	String getStateOrProvince();

	/**
	 * Get the locality.
	 *
	 * @return the value
	 */
	@JsonProperty("location.locality")
	@Schema(description = "The locality or city name of the location. This "
			+ "must match exactly, including letter case.")
	String getLocality();

	/**
	 * Get the postal code.
	 *
	 * @return the value
	 */
	@JsonProperty("location.postalCode")
	@Schema(description = "The postal code of the location. This must match "
			+ "exactly, including letter case.")
	String getPostalCode();

	/**
	 * Get the time zone ID.
	 *
	 * @return the value
	 */
	@JsonProperty("location.timeZoneId")
	@Schema(description = "The time zone name of the location, such as "
			+ "`Pacific/Auckland`. This must match exactly, " + "including letter case.",
			example = "Pacific/Auckland")
	String getTimeZoneId();

}
