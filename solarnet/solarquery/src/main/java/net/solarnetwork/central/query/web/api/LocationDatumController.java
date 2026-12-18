/* ==================================================================
 * LocationDatumController.java - Oct 18, 2014 3:47:51 PM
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

import static net.solarnetwork.central.datum.support.DatumUtils.filterSources;
import static net.solarnetwork.central.web.SwaggerUtils.RESPONSE_MEDIA_TYPES_EXTENSION;
import static net.solarnetwork.central.web.WebUtils.TEXT_CSV_MEDIA_TYPE_VALUE;
import static net.solarnetwork.domain.Result.success;
import java.util.LinkedHashSet;
import java.util.Set;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Controller;
import org.springframework.util.PathMatcher;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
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
import jakarta.servlet.http.HttpServletRequest;
import net.solarnetwork.central.datum.domain.DatumFilterCommand;
import net.solarnetwork.central.datum.domain.GeneralLocationDatumFilterMatch;
import net.solarnetwork.central.datum.domain.GeneralLocationDatumPK;
import net.solarnetwork.central.query.biz.QueryBiz;
import net.solarnetwork.central.query.domain.ReportableInterval;
import net.solarnetwork.central.query.web.domain.GeneralReportableIntervalCommand;
import net.solarnetwork.central.query.web.domain.LocationDatumListParameters;
import net.solarnetwork.central.query.web.domain.LocationDatumMostRecentParameters;
import net.solarnetwork.central.query.web.domain.LocationDatumPagedListResultResponse;
import net.solarnetwork.central.query.web.domain.LocationSourceListResultResponse;
import net.solarnetwork.central.query.web.domain.LocationSourcesParameters;
import net.solarnetwork.central.query.web.domain.QueryApiDocs;
import net.solarnetwork.central.query.web.domain.QueryApiExamples;
import net.solarnetwork.central.query.web.domain.ReportableIntervalResultResponse;
import net.solarnetwork.central.web.BaseTransientDataAccessRetryController;
import net.solarnetwork.central.web.GlobalExceptionRestController;
import net.solarnetwork.central.web.WebUtils;
import net.solarnetwork.central.web.domain.ApiDocs;
import net.solarnetwork.dao.FilterResults;
import net.solarnetwork.domain.Result;

/**
 * Controller for location-based data.
 *
 * @author matt
 * @version 2.5
 */
@Controller("v1LocationDatumController")
@RequestMapping({ "/api/v1/sec/location/datum", "/api/v1/pub/location/datum" })
@Tag(name = "location-datum", description = """
		Methods to query location datum. Location data is not node-specific, so it can be shared
		across any number of nodes.""")
@GlobalExceptionRestController
public class LocationDatumController extends BaseTransientDataAccessRetryController {

	private final QueryBiz queryBiz;
	private final PathMatcher pathMatcher;

	/**
	 * Constructor.
	 *
	 * @param queryBiz
	 *        the QueryBiz to use
	 */
	public LocationDatumController(QueryBiz queryBiz) {
		this(queryBiz, null);
	}

	/**
	 * Constructor.
	 *
	 * @param queryBiz
	 *        the QueryBiz to use
	 * @param pathMatcher
	 *        the source ID path matcher to use
	 * @since 1.1
	 */
	@Autowired
	public LocationDatumController(QueryBiz queryBiz,
			@Qualifier("sourceIdPathMatcher") PathMatcher pathMatcher) {
		super();
		this.queryBiz = queryBiz;
		this.pathMatcher = pathMatcher;
	}

	/**
	 * Get the set of source IDs available for the available
	 * GeneralLocationDatum for a single location, optionally constrained within
	 * a date range.
	 *
	 * <p>
	 * A <code>sourceId</code> path pattern may also be provided, to restrict
	 * the resulting source ID set to.
	 * </p>
	 *
	 * <p>
	 * Example URL: <code>/api/v1/sec/location/datum/sources?locationId=1</code>
	 * </p>
	 *
	 * <p>
	 * Example JSON response:
	 * </p>
	 *
	 * <pre>
	 * {
	 *   "success": true,
	 *   "data": [
	 *     "Main"
	 *   ]
	 * }
	 * </pre>
	 * 
	 * @param req
	 *        the HTTP request
	 * @param locationId
	 *        the location ID
	 * @param criteria
	 *        the input command, for the optional source ID and date range
	 * @return the available sources
	 */
	// @formatter:off
	@Operation(operationId = "locationDatumSources",
			summary = "List location reportable sources",
			description = """
					List the source IDs available for a location, in no particular order.""",
			externalDocs = @ExternalDocumentation(description = "Location reportable sources",
					url = QueryApiDocs.QUERY_API_URL + "#location-reportable-sources"),
			parameters = {
					@Parameter(name = "locationId",
							description = """
									The location ID to get the sources for."""),
					@Parameter(name = "criteria", description = "The search criteria.",
							schema = @Schema(implementation = LocationSourcesParameters.class),
							style = ParameterStyle.FORM, explode = Explode.TRUE) })
	@ApiResponse(responseCode = "200", description = "The matching source IDs.",
			content = @Content(schema = @Schema(implementation = LocationSourceListResultResponse.class),
					examples = @ExampleObject(name = "list",
							summary = "Location source IDs",
							value = QueryApiExamples.LOCATION_SOURCES)))
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = "/sources", method = RequestMethod.GET)
	public Result<Set<String>> getAvailableSources(final HttpServletRequest req,
			@RequestParam(name = "locationId") Long locationId,
			final GeneralReportableIntervalCommand criteria) {
		return WebUtils.doWithTransientDataAccessExceptionRetry(() -> {
			Set<String> data = queryBiz.getLocationAvailableSources(locationId, criteria.getStartDate(),
					criteria.getEndDate());

			// support filtering based on sourceId path pattern
			data = filterSources(data, this.pathMatcher, criteria.getSourceId());

			return success(data);
		}, req, getTransientExceptionRetryCount(), getTransientExceptionRetryDelay(), log);
	}

	/**
	 * Get a date range of available GeneralLocationDatum for a single location
	 * and an optional source ID.
	 *
	 * <p>
	 * This method returns a start/end date range.
	 * </p>
	 *
	 * <p>
	 * Example URL:
	 * <code>/api/v1/sec/location/datum/interval?locationId=1</code>
	 * </p>
	 *
	 * <p>
	 * Example JSON response:
	 * </p>
	 *
	 * <pre>
	 * {
	 *   "success": true,
	 *   "data": {
	 *     "timeZone": "Pacific/Auckland",
	 *     "endDate": "2012-12-11 01:49",
	 *     "startDate": "2012-12-11 00:30",
	 *     "dayCount": 1683,
	 *     "monthCount": 56,
	 *     "yearCount": 6
	 *   }
	 * }
	 * </pre>
	 * 
	 * @param req
	 *        the HTTP request
	 * @param locationId
	 *        the location ID
	 * @param sourceId
	 *        the optional source ID
	 * @return the {@link ReportableInterval}
	 */
	// @formatter:off
	@Operation(operationId = "locationDatumReportableInterval",
			extensions = @Extension(properties = @ExtensionProperty(
					name = RESPONSE_MEDIA_TYPES_EXTENSION, value = TEXT_CSV_MEDIA_TYPE_VALUE)),
			summary = "Get the location reportable interval",
			description = """
					Get the span of time that data is available for, for a location or one of its
					sources. Without data, the response has no `data`.""",
			externalDocs = @ExternalDocumentation(description = "Location reportable interval",
					url = QueryApiDocs.QUERY_API_URL + "#location-reportable-interval"),
			parameters = {
					@Parameter(name = "locationId",
							description = """
									The location ID to get the interval for."""),
					@Parameter(name = "sourceId",
							description = """
									An optional source ID to limit the result to. If not
									provided, the interval covers all the location's data.""") })
	@ApiResponse(responseCode = "200", description = "The time span of the matching data.",
			content = {
					@Content(schema = @Schema(implementation = ReportableIntervalResultResponse.class),
							examples = @ExampleObject(name = "interval",
									summary = "Location reportable interval",
									value = QueryApiExamples.LOCATION_REPORTABLE_INTERVAL)),
					@Content(mediaType = TEXT_CSV_MEDIA_TYPE_VALUE,
							schema = @Schema(type = "string", description = """
									The time span as CSV, with one row."""),
							examples = @ExampleObject(name = "interval",
									summary = "Location reportable interval",
									value = QueryApiExamples.LOCATION_REPORTABLE_INTERVAL_CSV)) })
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = "/interval", method = RequestMethod.GET)
	public Result<ReportableInterval> getReportableInterval(final HttpServletRequest req,
			@RequestParam(name = "locationId") Long locationId,
			@RequestParam(name = "sourceId", required = false) String sourceId) {
		return WebUtils.doWithTransientDataAccessExceptionRetry(() -> {
			ReportableInterval data = queryBiz.getLocationReportableInterval(locationId, sourceId);
			return success(data);
		}, req, getTransientExceptionRetryCount(), getTransientExceptionRetryDelay(), log);
	}

	private void resolveSourceIdPattern(DatumFilterCommand cmd) {
		if ( cmd == null || pathMatcher == null || queryBiz == null ) {
			return;
		}
		String sourceId = cmd.getSourceId();
		if ( sourceId != null && pathMatcher.isPattern(sourceId) && cmd.getLocationIds() != null ) {
			Set<String> allSources = new LinkedHashSet<>();
			for ( Long locationId : cmd.getLocationIds() ) {
				Set<String> data = queryBiz.getLocationAvailableSources(locationId, cmd.getStartDate(),
						cmd.getEndDate());
				if ( data != null ) {
					allSources.addAll(data);
				}
			}
			allSources = filterSources(allSources, pathMatcher, sourceId);
			if ( !allSources.isEmpty() ) {
				cmd.setSourceIds(allSources.toArray(String[]::new));
			}
		}
	}

	// @formatter:off
	@Operation(operationId = "locationDatumList",
			extensions = @Extension(properties = @ExtensionProperty(
					name = RESPONSE_MEDIA_TYPES_EXTENSION, value = TEXT_CSV_MEDIA_TYPE_VALUE)),
			summary = "List location datum",
			description = """
					Query for raw or aggregate location datum by time, location, and source. Location
					data is not node-specific, so it can be shared across any number of nodes. Without
					an `aggregation` the raw datum are returned, otherwise aggregate datum. The results
					are paged.

					**Notes:**

					*\s""" + ApiDocs.DATE_STYLE_NOTE + """

					* At most 1000 results are returned per page.""",
			externalDocs = @ExternalDocumentation(description = "Location datum list",
					url = QueryApiDocs.QUERY_API_URL + "#location-datum-list"),
			parameters = {
					@Parameter(name = "criteria", description = "The search criteria.",
							schema = @Schema(implementation = LocationDatumListParameters.class),
							style = ParameterStyle.FORM, explode = Explode.TRUE) })
	@ApiResponse(responseCode = "200", description = "The matching datum.",
			content = {
					@Content(schema = @Schema(implementation = LocationDatumPagedListResultResponse.class),
							examples = {
								@ExampleObject(name = "raw", summary = "Raw location datum",
										value = QueryApiExamples.LOCATION_DATUM_LIST),
								@ExampleObject(name = "aggregate",
										summary = "Day aggregate location datum",
										value = QueryApiExamples.LOCATION_DATUM_LIST_AGGREGATE) }),
					@Content(mediaType = TEXT_CSV_MEDIA_TYPE_VALUE,
							schema = @Schema(type = "string", description = """
									The datum as CSV, one row per datum, with a column for each property
									of all the datum."""),
							examples = @ExampleObject(name = "raw", summary = "Raw location datum",
									value = QueryApiExamples.LOCATION_DATUM_LIST_CSV)) })
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = "/list", method = RequestMethod.GET)
	public Result<FilterResults<? extends GeneralLocationDatumFilterMatch, GeneralLocationDatumPK>> filterGeneralDatumData(
			final HttpServletRequest req, final DatumFilterCommand criteria) {
		return WebUtils.doWithTransientDataAccessExceptionRetry(() -> {
			// support filtering based on sourceId path pattern, by simply finding the sources that match first
			resolveSourceIdPattern(criteria);

			FilterResults<? extends GeneralLocationDatumFilterMatch, GeneralLocationDatumPK> results;
			if ( criteria.getAggregation() != null ) {
				results = queryBiz.findAggregateGeneralLocationDatum(criteria,
						criteria.getSortDescriptors(), criteria.getOffset(), criteria.getMax());
			} else {
				results = queryBiz.findGeneralLocationDatum(criteria, criteria.getSortDescriptors(),
						criteria.getOffset(), criteria.getMax());
			}
			return success(results);
		}, req, getTransientExceptionRetryCount(), getTransientExceptionRetryDelay(), log);
	}

	// @formatter:off
	@Operation(operationId = "locationDatumListMostRecent",
			extensions = @Extension(properties = @ExtensionProperty(
					name = RESPONSE_MEDIA_TYPES_EXTENSION, value = TEXT_CSV_MEDIA_TYPE_VALUE)),
			summary = "List the most recent location datum",
			description = """
					Query for the most recently posted datum of each source of a location or set of
					locations. With date criteria, the results are the most recent datum within the date
					range.""",
			externalDocs = @ExternalDocumentation(description = "Location datum most recent",
					url = QueryApiDocs.QUERY_API_URL + "#location-datum-most-recent"),
			parameters = {
					@Parameter(name = "criteria", description = "The search criteria.",
							schema = @Schema(implementation = LocationDatumMostRecentParameters.class),
							style = ParameterStyle.FORM, explode = Explode.TRUE) })
	@ApiResponse(responseCode = "200", description = "The most recent datum of each matching source.",
			content = {
					@Content(schema = @Schema(implementation = LocationDatumPagedListResultResponse.class),
							examples = @ExampleObject(name = "list",
									summary = "Most recent location datum",
									value = QueryApiExamples.LOCATION_DATUM_MOST_RECENT)),
					@Content(mediaType = TEXT_CSV_MEDIA_TYPE_VALUE,
							schema = @Schema(type = "string", description = """
									The datum as CSV, one row per datum, with a column for each property
									of all the datum."""),
							examples = @ExampleObject(name = "list",
									summary = "Most recent location datum",
									value = QueryApiExamples.LOCATION_DATUM_MOST_RECENT_CSV)) })
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = "/mostRecent", method = RequestMethod.GET)
	public Result<FilterResults<? extends GeneralLocationDatumFilterMatch, GeneralLocationDatumPK>> getMostRecentGeneralNodeDatumData(
			final HttpServletRequest req, final DatumFilterCommand criteria) {
		criteria.setMostRecent(true);
		return filterGeneralDatumData(req, criteria);
	}

}
