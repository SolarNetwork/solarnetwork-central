/* ==================================================================
 * ReportableIntervalController.java - Dec 18, 2012 9:19:43 AM
 *
 * Copyright 2007-2012 SolarNetwork.net Dev Team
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
import static net.solarnetwork.domain.Result.success;
import java.util.LinkedHashSet;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Controller;
import org.springframework.util.PathMatcher;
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
import jakarta.servlet.http.HttpServletRequest;
import net.solarnetwork.central.datum.biz.DatumMetadataBiz;
import net.solarnetwork.central.datum.domain.DatumFilterCommand;
import net.solarnetwork.central.datum.domain.NodeSourcePK;
import net.solarnetwork.central.datum.support.DatumUtils;
import net.solarnetwork.central.query.biz.QueryBiz;
import net.solarnetwork.central.query.domain.ReportableInterval;
import net.solarnetwork.central.query.web.domain.GeneralReportableIntervalCommand;
import net.solarnetwork.central.query.web.domain.QueryApiDocs;
import net.solarnetwork.central.query.web.domain.QueryApiExamples;
import net.solarnetwork.central.query.web.domain.ReportableIntervalParameters;
import net.solarnetwork.central.query.web.domain.ReportableIntervalResultResponse;
import net.solarnetwork.central.query.web.domain.ReportableSourcesParameters;
import net.solarnetwork.central.query.web.domain.SourceListResultResponse;
import net.solarnetwork.central.web.GlobalExceptionRestController;
import net.solarnetwork.central.web.WebUtils;
import net.solarnetwork.domain.Result;

/**
 * Controller for querying for reportable interval values.
 *
 * <p>
 * See the {@link ReportableInterval} class for information about what is
 * returned to the view.
 * </p>
 *
 * @author matt
 * @version 3.4
 */
@Controller("v1ReportableIntervalController")
@RequestMapping({ "/api/v1/sec/range", "/api/v1/pub/range" })
@Tag(name = "range", description = """
		Methods to query the time span and source IDs of the available data of nodes.""")
@GlobalExceptionRestController
public class ReportableIntervalController {

	/** The {@code transientExceptionRetryCount} property default value. */
	public static final int DEFAULT_TRANSIENT_EXCEPTION_RETRY_COUNT = 1;

	/** The {@code transientExceptionRetryDelay} property default value. */
	public static final long DEFAULT_TRANSIENT_EXCEPTION_RETRY_DELAY = 2000L;

	private static final Logger log = LoggerFactory.getLogger(ReportableIntervalController.class);

	private final QueryBiz queryBiz;
	private final DatumMetadataBiz datumMetadataBiz;
	private final PathMatcher pathMatcher;
	private int transientExceptionRetryCount = DEFAULT_TRANSIENT_EXCEPTION_RETRY_COUNT;
	private long transientExceptionRetryDelay = DEFAULT_TRANSIENT_EXCEPTION_RETRY_DELAY;

	/**
	 * Constructor.
	 *
	 * @param queryBiz
	 *        the QueryBiz to use
	 * @param datumMetadataBiz
	 *        the DatumMetadataBiz to use
	 */
	public ReportableIntervalController(QueryBiz queryBiz, DatumMetadataBiz datumMetadataBiz) {
		this(queryBiz, datumMetadataBiz, null);
	}

	/**
	 * Constructor.
	 *
	 * @param queryBiz
	 *        the QueryBiz to use
	 * @param datumMetadataBiz
	 *        the DatumMetadataBiz to use
	 * @param pathMatcher
	 *        the PathMatcher to use
	 * @since 2.2
	 */
	@Autowired
	public ReportableIntervalController(QueryBiz queryBiz, DatumMetadataBiz datumMetadataBiz,
			@Qualifier("sourceIdPathMatcher") PathMatcher pathMatcher) {
		super();
		this.queryBiz = queryBiz;
		this.datumMetadataBiz = datumMetadataBiz;
		this.pathMatcher = pathMatcher;
	}

	/**
	 * Get a date range of available GeneralNodeData for a node and an optional
	 * source ID.
	 *
	 * <p>
	 * This method returns a start/end date range.
	 * </p>
	 *
	 * <p>
	 * Example URL: <code>/api/v1/sec/range/interval?nodeId=1</code>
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
	 * @param criteria
	 *        the input command
	 * @return the {@link ReportableInterval}
	 */
	// @formatter:off
	@Operation(operationId = "datumStreamTimeRangeView",
			extensions = @Extension(properties = @ExtensionProperty(
					name = RESPONSE_MEDIA_TYPES_EXTENSION, value = TEXT_CSV_MEDIA_TYPE_VALUE)),
			summary = "Get the reportable interval",
			description = """
					Get the span of time that data is available for, for a node or one of its sources.
					Use either the UTC `startDate` and `endDate` parameters or the `localStartDate` and
					`localEndDate` parameters, not both. Omit the dates to get the complete time span
					available. Without data, the response has no `data`.""",
			externalDocs = @ExternalDocumentation(description = "Reportable interval",
					url = QueryApiDocs.QUERY_API_URL + "#reportable-interval"),
			parameters = {
					@Parameter(name = "criteria", description = "The search criteria.",
							schema = @Schema(implementation = ReportableIntervalParameters.class),
							style = ParameterStyle.FORM, explode = Explode.TRUE) })
	@ApiResponse(responseCode = "200", description = "The time span of the matching data.",
			content = {
					@Content(schema = @Schema(implementation = ReportableIntervalResultResponse.class),
							examples = @ExampleObject(name = "interval",
									summary = "Reportable interval",
									value = QueryApiExamples.REPORTABLE_INTERVAL)),
					@Content(mediaType = TEXT_CSV_MEDIA_TYPE_VALUE,
							schema = @Schema(type = "string", description = """
									The time span as CSV, with one row."""),
							examples = @ExampleObject(name = "interval",
									summary = "Reportable interval",
									value = QueryApiExamples.REPORTABLE_INTERVAL_CSV)) })
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = "/interval", method = RequestMethod.GET)
	public Result<ReportableInterval> getReportableInterval(final HttpServletRequest req,
			final GeneralReportableIntervalCommand criteria) {
		final DatumFilterCommand filter = new DatumFilterCommand();
		filter.setNodeId(criteria.getNodeId());
		filter.setSourceId(criteria.getSourceId());
		if ( criteria.getLocalStartDate() != null || criteria.getLocalEndDate() != null ) {
			filter.setLocalStartDate(criteria.getLocalStartDate());
			filter.setLocalEndDate(criteria.getLocalEndDate());
		} else {
			filter.setStartDate(criteria.getStartDate());
			filter.setEndDate(criteria.getEndDate());
		}
		return WebUtils.doWithTransientDataAccessExceptionRetry(() -> {
			ReportableInterval data = queryBiz.findReportableInterval(filter);
			return success(data);
		}, req, transientExceptionRetryCount, transientExceptionRetryDelay, log);
	}

	/**
	 * Get all available node+source ID pairs.
	 *
	 * <p>
	 * A <code>sourceId</code> path pattern may also be provided, to restrict
	 * the resulting source ID set to. Also {@code startDate} and
	 * {@code endDate} values may be provided to restrict the query further.
	 * </p>
	 *
	 * <p>
	 * Example URL:
	 * <code>/api/v1/sec/range/sources?nodeIds=1,2&amp;withNodeIds=true</code>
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
	 *     { nodeId: 1, sourceId: "A" },
	 *     { nodeId: 2, "sourceId: "B" }
	 *   ]
	 * }
	 * </pre>
	 *
	 * <p>
	 * If {@code withNodeIds} is specified as {@literal false} and a single
	 * {@code nodeId} query parameter is provided then the result will be simply
	 * a set of string source ID values.
	 * </p>
	 *
	 * @param criteria
	 *        the criteria
	 * @return the found source IDs
	 */
	// @formatter:off
	@Operation(operationId = "datumStreamSourceList",
			summary = "List reportable sources",
			description = """
					List the source IDs of a node or set of nodes, or the source IDs that match a datum
					metadata filter. A `nodeId` or `nodeIds` value is required.

					This method is like the node sources method, but needs node IDs and supports fewer
					criteria. The response is an array of source ID strings when a single node ID is
					given and `withNodeIds` is not `true`; otherwise it is an array of objects with
					`nodeId` and `sourceId` properties.""",
			externalDocs = @ExternalDocumentation(description = "Reportable sources",
					url = QueryApiDocs.QUERY_API_URL + "#reportable-sources"),
			parameters = {
					@Parameter(name = "criteria", description = "The search criteria.",
							schema = @Schema(implementation = ReportableSourcesParameters.class),
							style = ParameterStyle.FORM, explode = Explode.TRUE) })
	@ApiResponse(responseCode = "200", description = "The matching sources.",
			content = @Content(schema = @Schema(implementation = SourceListResultResponse.class),
					examples = {
						@ExampleObject(name = "node", summary = "Sources of one node",
								value = QueryApiExamples.SOURCES),
						@ExampleObject(name = "nodes", summary = "Sources of several nodes",
								value = QueryApiExamples.NODE_SOURCES) }))
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = "/sources", method = RequestMethod.GET)
	public Result<Set<?>> findAvailableSources(final HttpServletRequest req,
			final GeneralReportableIntervalCommand criteria) {
		return WebUtils.doWithTransientDataAccessExceptionRetry(() -> {
			Set<NodeSourcePK> data;
			if ( criteria.getMetadataFilter() == null ) {
				DatumFilterCommand f = new DatumFilterCommand();
				f.setNodeIds(criteria.getNodeIds());
				f.setStartDate(criteria.getStartDate());
				f.setEndDate(criteria.getEndDate());
				f.setIncludeStreamAliases(criteria.getIncludeStreamAliases());
				data = queryBiz.findAvailableSources(f);
			} else {
				data = datumMetadataBiz.getGeneralNodeDatumMetadataFilteredSources(criteria.getNodeIds(),
						criteria.getMetadataFilter());
			}

			// support filtering based on sourceId path pattern
			data = DatumUtils.filterNodeSources(data, this.pathMatcher, criteria.getSourceId());

			if ( !criteria.isWithNodeIds() && criteria.getNodeIds() != null
					&& criteria.getNodeIds().length < 2 ) {
				// at most 1 node ID, so simplify results to just source ID values
				Set<String> sourceIds = new LinkedHashSet<>(data.size());
				for ( NodeSourcePK pk : data ) {
					sourceIds.add(pk.getSourceId());
				}
				return success(sourceIds);
			}

			return success(data);
		}, req, transientExceptionRetryCount, transientExceptionRetryDelay, log);
	}

	/**
	 * Get the number of retry attempts for transient DAO exceptions.
	 *
	 * @return the retry count; defaults to
	 *         {@link #DEFAULT_TRANSIENT_EXCEPTION_RETRY_COUNT}.
	 * @since 2.5
	 */
	public int getTransientExceptionRetryCount() {
		return transientExceptionRetryCount;
	}

	/**
	 * Set the number of retry attempts for transient DAO exceptions.
	 *
	 * @param transientExceptionRetryCount
	 *        the retry count, or {@literal 0} for no retries
	 * @since 2.5
	 */
	public void setTransientExceptionRetryCount(int transientExceptionRetryCount) {
		this.transientExceptionRetryCount = transientExceptionRetryCount;
	}

	/**
	 * Get the length of time, in milliseconds, to sleep before retrying a
	 * request after a transient exception.
	 *
	 * @return the delay, in milliseconds; defaults to
	 *         {@link #DEFAULT_TRANSIENT_EXCEPTION_RETRY_DELAY}
	 * @since 3.1
	 */
	public long getTransientExceptionRetryDelay() {
		return transientExceptionRetryDelay;
	}

	/**
	 * Set the length of time, in milliseconds, to sleep before retrying a
	 * request after a transient exception.
	 *
	 * @param transientExceptionRetryDelay
	 *        the delay to set
	 * @since 3.1
	 */
	public void setTransientExceptionRetryDelay(long transientExceptionRetryDelay) {
		this.transientExceptionRetryDelay = transientExceptionRetryDelay;
	}

}
