/* ==================================================================
 * LocationMetadataController.java - Oct 19, 2014 5:08:40 PM
 *
 * Copyright 2007-2014 SolarNetwork.net Dev Team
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

import static net.solarnetwork.domain.Result.success;
import static org.springframework.util.StringUtils.hasText;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import io.swagger.v3.oas.annotations.ExternalDocumentation;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.Explode;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.enums.ParameterStyle;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import net.solarnetwork.central.datum.biz.DatumMetadataBiz;
import net.solarnetwork.central.datum.domain.DatumFilterCommand;
import net.solarnetwork.central.datum.domain.GeneralLocationDatumMetadataFilterMatch;
import net.solarnetwork.central.datum.domain.LocationSourcePK;
import net.solarnetwork.central.domain.SolarLocation;
import net.solarnetwork.central.query.web.domain.LocationMetadataSearchParameters;
import net.solarnetwork.central.query.web.domain.LocationMetadataSortParameters;
import net.solarnetwork.central.query.web.domain.LocationSourceMetadataListResultResponse;
import net.solarnetwork.central.query.web.domain.QueryApiDocs;
import net.solarnetwork.central.query.web.domain.QueryApiExamples;
import net.solarnetwork.central.web.GlobalExceptionRestController;
import net.solarnetwork.dao.FilterResults;
import net.solarnetwork.domain.Result;

/**
 * Controller for location metadata actions.
 *
 * @author matt
 * @version 2.2
 */
@Controller("v1LocationMetadataController")
@RequestMapping({ "/api/v1/pub/location/meta", "/api/v1/sec/location/meta" })
@Tag(name = "location-meta", description = """
		Methods to query location datum metadata: metadata associated with a specific source ID
		of a specific location ID.""")
@GlobalExceptionRestController
public class LocationMetadataController {

	/**
	 * The default maximum number of results returned when searching for
	 * location metadata.
	 *
	 * @since 2.2
	 */
	public static final int DEFAULT_MAX_RESULTS = 1000;

	/**
	 * The error message when searching for location metadata without enough
	 * criteria.
	 *
	 * @since 2.2
	 */
	public static final String SEARCH_CRITERIA_REQUIRED_MESSAGE = "At least one query, "
			+ "locationId, locationIds, sourceId, sourceIds, or location.* parameter is required; "
			+ "tags alone are not supported.";

	private final DatumMetadataBiz datumMetadataBiz;

	/**
	 * Constructor.
	 *
	 * @param datumMetadataBiz
	 *        the DatumMetadataBiz to use
	 */
	@Autowired
	public LocationMetadataController(DatumMetadataBiz datumMetadataBiz) {
		super();
		this.datumMetadataBiz = datumMetadataBiz;
	}

	@InitBinder
	public void initBinder(WebDataBinder binder) {
		binder.setIgnoreInvalidFields(true);
	}

	/**
	 * Query for metadata.
	 *
	 * @param query
	 *        a general search query
	 * @param criteria
	 *        specific criteria, such as source ID, sort order, max results,
	 *        etc.
	 * @return the results
	 * @since 1.2
	 */
	// @formatter:off
	@Operation(operationId = "locationDatumMetadataList",
			summary = "Find location datum metadata",
			description = """
					Find location datum metadata, with the details of each location, by location,
					source, tags, or text. Location datum metadata is used for things like identifying
					locations with weather data. Multiple parameters are logically `AND`-ed together.
					The same method is also available at `/location/meta/query`.

					At least one `query`, `locationId`, `locationIds`, `sourceId`, `sourceIds`, or
					`location.*` parameter is required, otherwise a 422 error is returned. `tags` alone
					are not enough: they are applied only along with one of those parameters.

					The results are paged, returning at most 1,000 results when `max` is not given.
					They are sorted by location ID then source ID unless sort parameters are given.""",
			externalDocs = @ExternalDocumentation(description = "Find location datum metadata",
					url = QueryApiDocs.QUERY_API_URL + "#find-location-datum-metadata"),
			parameters = {
					@Parameter(name = "query", in = ParameterIn.QUERY, required = false,
							description = """
									An optional general text-based query to search for, matching
									words that start with the given text in the location or in
									the metadata."""),
					@Parameter(name = "criteria", description = "The search criteria.",
							schema = @Schema(implementation = LocationMetadataSearchParameters.class),
							style = ParameterStyle.FORM, explode = Explode.TRUE) })
	@ApiResponse(responseCode = "200", description = "The matching metadata.",
			content = @Content(
					schema = @Schema(
							implementation = LocationSourceMetadataListResultResponse.class),
					examples = @ExampleObject(name = "query",
							summary = "Location datum metadata found by a query",
							value = QueryApiExamples.LOCATION_METADATA_QUERY)))
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = { "", "/", "/query" }, method = RequestMethod.GET)
	public Result<FilterResults<GeneralLocationDatumMetadataFilterMatch, LocationSourcePK>> findGeneralLocations(
			@RequestParam(value = "query", required = false) String query, DatumFilterCommand criteria) {
		final SolarLocation loc = new SolarLocation(criteria.getLocation());
		if ( query != null ) {
			loc.setName(query);
		}
		final DatumFilterCommand c = new DatumFilterCommand(loc);
		if ( criteria.getLocationIds() != null ) {
			c.setLocationIds(criteria.getLocationIds());
		}
		if ( criteria.getSourceIds() != null ) {
			c.setSourceIds(criteria.getSourceIds());
		}
		if ( criteria.getTags() != null ) {
			c.setTags(criteria.getTags());
		}
		if ( !hasSearchCriteria(c, loc) ) {
			// tags alone are not supported, as matching the JSON metadata of every
			// location is expensive
			throw new IllegalArgumentException(SEARCH_CRITERIA_REQUIRED_MESSAGE);
		}
		final Integer max = criteria.getMax();
		FilterResults<GeneralLocationDatumMetadataFilterMatch, LocationSourcePK> results = datumMetadataBiz
				.findGeneralLocationDatumMetadata(c, criteria.getSortDescriptors(), criteria.getOffset(),
						(max != null && max > 0 ? max : DEFAULT_MAX_RESULTS));
		return success(results);
	}

	private static boolean hasSearchCriteria(DatumFilterCommand c, SolarLocation loc) {
		// match the criteria the DAO treats as enough to also apply tags
		return (c.getLocationIds() != null && c.getLocationIds().length > 0)
				|| (c.getSourceIds() != null && c.getSourceIds().length > 0) || hasText(loc.getName())
				|| hasText(loc.getCountry()) || hasText(loc.getRegion())
				|| hasText(loc.getStateOrProvince()) || hasText(loc.getLocality())
				|| hasText(loc.getPostalCode()) || hasText(loc.getTimeZoneId())
				|| hasText(loc.getStreet());
	}

	/**
	 * Find all metadata for a location ID.
	 *
	 * @param locationId
	 *        the location ID
	 * @param sourceId
	 *        an optional source ID to match
	 * @param criteria
	 *        any sort or limit criteria
	 * @return the results
	 */
	// @formatter:off
	@Operation(operationId = "locationDatumMetadataListForLocation",
			summary = "List location datum metadata",
			description = """
					List the metadata of all the datum sources of a location, or of one source when
					`sourceId` is given.""",
			externalDocs = @ExternalDocumentation(description = "List location datum metadata",
					url = QueryApiDocs.QUERY_API_URL + "#list-location-datum-metadata"),
			parameters = {
					@Parameter(name = "locationId", in = ParameterIn.PATH,
							description = "The location ID to get metadata for."),
					@Parameter(name = "sourceId", in = ParameterIn.QUERY, required = false,
							description = "An optional source ID to get the metadata for.",
							example = "/weather/1"),
					@Parameter(name = "criteria", description = "The sort criteria.",
							schema = @Schema(implementation = LocationMetadataSortParameters.class),
							style = ParameterStyle.FORM, explode = Explode.TRUE) })
	@ApiResponse(responseCode = "200", description = "The matching metadata.",
			content = @Content(
					schema = @Schema(
							implementation = LocationSourceMetadataListResultResponse.class),
					examples = @ExampleObject(name = "list",
							summary = "Location datum metadata",
							value = QueryApiExamples.LOCATION_METADATA)))
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = "/{locationId}", method = RequestMethod.GET)
	public Result<FilterResults<GeneralLocationDatumMetadataFilterMatch, LocationSourcePK>> findMetadataForLocation(
			@PathVariable Long locationId,
			@RequestParam(name = "sourceId", required = false) String sourceId,
			DatumFilterCommand criteria) {
		return success(findForLocationAndSource(locationId, sourceId, criteria));
	}

	/**
	 * Get metadata for a single location ID and source ID combination.
	 *
	 * @param locationId
	 *        the location ID
	 * @param sourceId
	 *        the source ID
	 * @param criteria
	 *        any sort or limit criteria
	 * @return the results
	 * @deprecated use
	 *             {@link #findMetadataForLocation(Long, String, DatumFilterCommand)}
	 *             instead
	 */
	// @formatter:off
	@Operation(operationId = "datumMetadataListForLocationSource",
			deprecated = true,
			summary = "Get location datum metadata",
			description = """
					Get the metadata of a location datum source.

					**Deprecated:** a source ID that contains `/` characters cannot be used in a URL
					path. Use the list location datum metadata method with a `sourceId` query parameter
					instead, for example `/location/meta/123?sourceId=/weather/1`.""",
			externalDocs = @ExternalDocumentation(description = "Get location datum metadata",
					url = QueryApiDocs.QUERY_API_URL + "#get-location-datum-metadata"),
			parameters = {
					@Parameter(name = "locationId", in = ParameterIn.PATH,
							description = "The location ID to get metadata for."),
					@Parameter(name = "sourceId", in = ParameterIn.PATH,
							description = "The source ID to get metadata for."),
					@Parameter(name = "criteria", description = "The sort criteria.",
							schema = @Schema(implementation = LocationMetadataSortParameters.class),
							style = ParameterStyle.FORM, explode = Explode.TRUE) })
	@ApiResponse(responseCode = "200", description = "The matching metadata.",
			content = @Content(
					schema = @Schema(
							implementation = LocationSourceMetadataListResultResponse.class),
					examples = @ExampleObject(name = "source",
							summary = "Location datum metadata for one source",
							value = QueryApiExamples.LOCATION_METADATA)))
	// @formatter:on
	@Deprecated
	@ResponseBody
	@RequestMapping(value = { "/{locationId}/{sourceId}" }, method = RequestMethod.GET)
	public Result<FilterResults<GeneralLocationDatumMetadataFilterMatch, LocationSourcePK>> findMetadata(
			@PathVariable Long locationId, @PathVariable String sourceId, DatumFilterCommand criteria) {
		return success(findForLocationAndSource(locationId, sourceId, criteria));
	}

	private FilterResults<GeneralLocationDatumMetadataFilterMatch, LocationSourcePK> findForLocationAndSource(
			Long locationId, String sourceId, DatumFilterCommand criteria) {
		DatumFilterCommand filter = new DatumFilterCommand();
		filter.setLocationId(locationId);
		filter.setSourceId(sourceId);
		return datumMetadataBiz.findGeneralLocationDatumMetadata(filter, criteria.getSortDescriptors(),
				criteria.getOffset(), criteria.getMax());
	}

}
