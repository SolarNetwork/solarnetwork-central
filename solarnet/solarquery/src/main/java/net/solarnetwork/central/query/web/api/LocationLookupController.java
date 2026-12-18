/* ==================================================================
 * LocationLookupController.java - Nov 19, 2013 7:30:21 AM
 * 
 * Copyright 2007-2013 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.query.web.api;

import static net.solarnetwork.central.web.SwaggerUtils.RESPONSE_MEDIA_TYPES_EXTENSION;
import static net.solarnetwork.central.web.WebUtils.TEXT_CSV_MEDIA_TYPE_VALUE;
import static net.solarnetwork.domain.Result.error;
import static net.solarnetwork.domain.Result.success;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.ResponseBody;
import io.swagger.v3.oas.annotations.ExternalDocumentation;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.Explode;
import io.swagger.v3.oas.annotations.enums.ParameterStyle;
import io.swagger.v3.oas.annotations.extensions.Extension;
import io.swagger.v3.oas.annotations.extensions.ExtensionProperty;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import net.solarnetwork.central.domain.LocationMatch;
import net.solarnetwork.central.query.biz.QueryBiz;
import net.solarnetwork.central.query.web.domain.LocationMatchPagedListResultResponse;
import net.solarnetwork.central.query.web.domain.LocationSearchParameters;
import net.solarnetwork.central.query.web.domain.QueryApiDocs;
import net.solarnetwork.central.query.web.domain.QueryApiExamples;
import net.solarnetwork.central.support.SourceLocationFilter;
import net.solarnetwork.central.web.GlobalExceptionRestController;
import net.solarnetwork.dao.FilterResults;
import net.solarnetwork.domain.Result;

/**
 * Controller for querying location data.
 * 
 * @author matt
 * @version 2.3
 */
@Controller("v1LocationLookupController")
@RequestMapping({ "/api/v1/pub/location", "/api/v1/sec/location" })
@Tag(name = "location-lookup", description = "Methods to look up the unique ID of a location.")
@GlobalExceptionRestController
public class LocationLookupController {

	private final QueryBiz queryBiz;

	/**
	 * Constructor.
	 * 
	 * @param queryBiz
	 *        the QueryBiz to use
	 */
	@Autowired
	public LocationLookupController(QueryBiz queryBiz) {
		super();
		this.queryBiz = queryBiz;
	}

	@InitBinder
	public void initBinder(WebDataBinder binder) {
		binder.setIgnoreInvalidFields(true);
	}

	/**
	 * Search for locations.
	 * 
	 * @param criteria
	 *        the search criteria
	 * @return the search results
	 * @since 1.2
	 */
	// @formatter:off
	@Operation(operationId = "locationList",
			extensions = @Extension(properties = @ExtensionProperty(
					name = RESPONSE_MEDIA_TYPES_EXTENSION, value = TEXT_CSV_MEDIA_TYPE_VALUE)),
			summary = "Look up locations",
			description = """
					Look up the unique ID of a location by its attributes. Location data is not
					associated with a specific node, so many nodes can share the same data. At least one
					`location.*` parameter is required.

					The `location.name`, `location.country`, `location.region`,
					`location.stateOrProvince`, `location.locality`, and `location.postalCode` values
					are combined into one search for words that start with the given text, ignoring
					letter case, across the country, region, state or province, locality, postal code,
					and street of each location. The `location.timeZoneId` value must match exactly.
					Only shared locations, those without a street address or coordinates, are returned.
					They are sorted by country, time zone, state or province, region, locality, then
					postal code.""",
			externalDocs = @ExternalDocumentation(description = "Location lookup",
					url = QueryApiDocs.QUERY_API_URL + "#location-lookup"),
			parameters = {
					@Parameter(name = "criteria", description = "The search criteria.",
							schema = @Schema(implementation = LocationSearchParameters.class),
							style = ParameterStyle.FORM, explode = Explode.TRUE) })
	@ApiResponse(responseCode = "200", description = "The matching locations.",
			content = {
					@Content(schema = @Schema(implementation = LocationMatchPagedListResultResponse.class),
							examples = @ExampleObject(name = "list", summary = "Locations",
									value = QueryApiExamples.LOCATIONS)),
					@Content(mediaType = TEXT_CSV_MEDIA_TYPE_VALUE,
							schema = @Schema(type = "string", description = """
									The locations as CSV, one row per location. The CSV has a `created`
									column, and a `timeZoneId` column in place of `zone`."""),
							examples = @ExampleObject(name = "list", summary = "Locations",
									value = QueryApiExamples.LOCATIONS_CSV)) })
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = { "", "/" }, method = RequestMethod.GET)
	public Result<FilterResults<LocationMatch, Long>> findLocations(SourceLocationFilter criteria) {
		if ( criteria == null ) {
			return error("422", "Search filter is required.");
		}
		// convert empty strings to null
		criteria.removeEmptyValues();

		FilterResults<LocationMatch, Long> results = queryBiz.findFilteredLocations(
				criteria.getLocation(), criteria.getSortDescriptors(), criteria.getOffset(),
				criteria.getMax());
		return success(results);
	}

}
