/* ==================================================================
 * DatumController.java - Mar 22, 2013 4:36:00 PM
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

import static net.solarnetwork.central.query.config.DatumQueryBizConfig.DATUM_FILTER;
import static net.solarnetwork.central.web.SwaggerUtils.RESPONSE_MEDIA_TYPES_EXTENSION;
import static net.solarnetwork.central.web.WebUtils.TEXT_CSV_MEDIA_TYPE_VALUE;
import static net.solarnetwork.domain.Result.success;
import java.time.Duration;
import java.time.Instant;
import java.time.Period;
import java.time.temporal.ChronoUnit;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;
import org.springframework.validation.SmartValidator;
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
import net.solarnetwork.central.ValidationException;
import net.solarnetwork.central.datum.domain.DatumFilterCommand;
import net.solarnetwork.central.datum.domain.GeneralNodeDatumFilter;
import net.solarnetwork.central.datum.domain.GeneralNodeDatumFilterMatch;
import net.solarnetwork.central.datum.domain.GeneralNodeDatumPK;
import net.solarnetwork.central.datum.domain.ReportingGeneralNodeDatumMatch;
import net.solarnetwork.central.query.biz.QueryBiz;
import net.solarnetwork.central.query.web.domain.DatumListParameters;
import net.solarnetwork.central.query.web.domain.DatumMostRecentParameters;
import net.solarnetwork.central.query.web.domain.DatumPagedListResultResponse;
import net.solarnetwork.central.query.web.domain.DatumReadingParameters;
import net.solarnetwork.central.query.web.domain.QueryApiDocs;
import net.solarnetwork.central.query.web.domain.QueryApiExamples;
import net.solarnetwork.central.query.web.domain.ReadingDatumPagedListResultResponse;
import net.solarnetwork.central.web.BaseTransientDataAccessRetryController;
import net.solarnetwork.central.web.GlobalExceptionRestController;
import net.solarnetwork.central.web.WebUtils;
import net.solarnetwork.central.web.domain.ApiDocs;
import net.solarnetwork.dao.FilterResults;
import net.solarnetwork.domain.Result;
import net.solarnetwork.domain.datum.Aggregation;
import net.solarnetwork.domain.datum.DatumReadingType;

/**
 * Controller for querying datum related data.
 *
 * @author matt
 * @version 3.9
 */
@Controller("v1DatumController")
@RequestMapping({ "/api/v1/sec/datum", "/api/v1/pub/datum" })
@Tag(name = "datum", description = """
		Methods to query node datum: raw or aggregate datum, the most recent datum, and datum
		readings. The results are paged.""")
@GlobalExceptionRestController
public class DatumController extends BaseTransientDataAccessRetryController {

	/** The {@code mostRecentStartPeriod} property default value. */
	public static final Duration DEFAULT_MOST_RECENT_START_PERIOD = Duration.ofDays(90);

	private final QueryBiz queryBiz;
	private SmartValidator filterValidator;

	private Duration mostRecentStartPeriod = DEFAULT_MOST_RECENT_START_PERIOD;

	/**
	 * Constructor.
	 *
	 * @param queryBiz
	 *        the QueryBiz to use
	 */
	public DatumController(QueryBiz queryBiz) {
		super();
		this.queryBiz = queryBiz;
	}

	@SuppressWarnings("JavaDurationGetSecondsToToSeconds")
	private void populateMostRecentImplicitStartDate(final DatumFilterCommand cmd) {
		if ( mostRecentStartPeriod != null && cmd.isMostRecent() && cmd.getStartDate() == null
				&& cmd.getLocalStartDate() == null ) {
			// add implicit start date, to speed up query
			cmd.setStartDate(Instant.now().truncatedTo(ChronoUnit.DAYS)
					.minusSeconds(mostRecentStartPeriod.getSeconds()));
		}
	}

	// @formatter:off
	@Operation(operationId = "datumList",
			extensions = @Extension(properties = @ExtensionProperty(
					name = RESPONSE_MEDIA_TYPES_EXTENSION, value = TEXT_CSV_MEDIA_TYPE_VALUE)),
			summary = "List datum",
			description = """
					Query for raw or aggregate datum by time, node, and source. Without an `aggregation`
					the raw datum are returned, otherwise aggregate datum. The results are paged.

					**Notes:**

					*\s""" + ApiDocs.DATE_STYLE_NOTE + """

					* At most 1000 results are returned per page.""",
			externalDocs = @ExternalDocumentation(description = "Datum list",
					url = QueryApiDocs.QUERY_API_URL + "#datum-list"),
			parameters = {
					@Parameter(name = "criteria", description = "The search criteria.",
							schema = @Schema(implementation = DatumListParameters.class),
							style = ParameterStyle.FORM, explode = Explode.TRUE) })
	@ApiResponse(responseCode = "200", description = "The matching datum.",
			content = {
					@Content(schema = @Schema(implementation = DatumPagedListResultResponse.class),
							examples = {
								@ExampleObject(name = "raw", summary = "Raw datum",
										value = QueryApiExamples.DATUM_LIST),
								@ExampleObject(name = "aggregate", summary = "Day aggregate datum",
										value = QueryApiExamples.DATUM_LIST_AGGREGATE) }),
					@Content(mediaType = TEXT_CSV_MEDIA_TYPE_VALUE,
							schema = @Schema(type = "string", description = """
									The datum as CSV, one row per datum, with a column for each property
									of all the datum."""),
							examples = @ExampleObject(name = "raw", summary = "Raw datum",
									value = QueryApiExamples.DATUM_LIST_CSV)) })
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = "/list", method = RequestMethod.GET, params = "!type")
	public Result<FilterResults<? extends GeneralNodeDatumFilterMatch, GeneralNodeDatumPK>> filterGeneralDatumData(
			final HttpServletRequest req, final DatumFilterCommand criteria,
			BindingResult validationResult) {
		if ( filterValidator != null ) {
			filterValidator.validate(criteria, validationResult);
			if ( validationResult.hasErrors() ) {
				throw new ValidationException(validationResult);
			}
		}
		populateMostRecentImplicitStartDate(criteria);
		return WebUtils.doWithTransientDataAccessExceptionRetry(() -> {
			FilterResults<? extends GeneralNodeDatumFilterMatch, GeneralNodeDatumPK> results;
			if ( criteria.getAggregation() != null ) {
				results = queryBiz.findFilteredAggregateGeneralNodeDatum(criteria,
						criteria.getSortDescriptors(), criteria.getOffset(), criteria.getMax());
			} else {
				results = queryBiz.findFilteredGeneralNodeDatum(criteria, criteria.getSortDescriptors(),
						criteria.getOffset(), criteria.getMax());
			}
			return success(results);
		}, req, getTransientExceptionRetryCount(), getTransientExceptionRetryDelay(), log);
	}

	// @formatter:off
	@Operation(operationId = "datumListMostRecent",
			extensions = @Extension(properties = @ExtensionProperty(
					name = RESPONSE_MEDIA_TYPES_EXTENSION, value = TEXT_CSV_MEDIA_TYPE_VALUE)),
			summary = "List the most recent datum",
			description = """
					Query for the most recently posted datum of each source of a node or set of nodes.

					**Notes:**

					* With date criteria, the results are the most recent datum within the date range.
					*\s""" + QueryApiDocs.MOST_RECENT_START_NOTE,
			externalDocs = @ExternalDocumentation(description = "Most recent datum",
					url = QueryApiDocs.QUERY_API_URL + "#most-recent-datum"),
			parameters = {
					@Parameter(name = "criteria", description = "The search criteria.",
							schema = @Schema(implementation = DatumMostRecentParameters.class),
							style = ParameterStyle.FORM, explode = Explode.TRUE) })
	@ApiResponse(responseCode = "200", description = "The most recent datum of each matching source.",
			content = {
					@Content(schema = @Schema(implementation = DatumPagedListResultResponse.class),
							examples = @ExampleObject(name = "list",
									summary = "Most recent datum",
									value = QueryApiExamples.DATUM_MOST_RECENT)),
					@Content(mediaType = TEXT_CSV_MEDIA_TYPE_VALUE,
							schema = @Schema(type = "string", description = """
									The datum as CSV, one row per datum, with a column for each property
									of all the datum."""),
							examples = @ExampleObject(name = "list", summary = "Most recent datum",
									value = QueryApiExamples.DATUM_MOST_RECENT_CSV)) })
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = "/mostRecent", method = RequestMethod.GET, params = "!type")
	public Result<FilterResults<? extends GeneralNodeDatumFilterMatch, GeneralNodeDatumPK>> getMostRecentGeneralNodeDatumData(
			final HttpServletRequest req, final DatumFilterCommand criteria,
			BindingResult validationResult) {
		criteria.setMostRecent(true);
		return filterGeneralDatumData(req, criteria, validationResult);
	}

	/**
	 * Query for reading datum.
	 * 
	 * @param criteria
	 *        the filter
	 * @param readingType
	 *        the reading type
	 * @param tolerance
	 *        the query tolerance
	 * @param validationResult
	 *        a result for validations
	 * @return the results
	 * @since 2.3
	 */
	// @formatter:off
	@Operation(operationId = "readingDatumList",
			extensions = @Extension(properties = @ExtensionProperty(
					name = RESPONSE_MEDIA_TYPES_EXTENSION, value = TEXT_CSV_MEDIA_TYPE_VALUE)),
			summary = "List datum readings",
			description = """
					Query for datum readings: either "virtual" raw values derived from the raw datum
					around a date, or the difference between the raw datum at two dates. This suits
					"meter reading" applications that need to know how much of something was measured
					over time, such as the energy a meter measured over a billing period.

					The calculations are not the same as the datum list method's. That method calculates
					aggregates from hourly time slots, and ignores differences between raw datum too far
					apart in time. This method looks for the raw datum as close as possible to the
					requested dates, and uses just those: like reading a meter at the start and end of a
					billing cycle.
					""" + QueryApiDocs.READING_RESET_NOTE + """

					**Notes:**

					*\s""" + ApiDocs.DATE_STYLE_NOTE + """

					* With an `aggregation`, a result for each aggregate period between the start and
					  end dates is returned _per node and source_. For example, a range of `2000-01-01`
					  to `2001-01-01` with `Month` aggregation returns 12 results per node and source,
					  each with the reading values for just that month.
					*\s""" + QueryApiDocs.READING_NOTES,
			externalDocs = @ExternalDocumentation(description = "Datum reading",
					url = QueryApiDocs.QUERY_API_URL + "#datum-reading"),
			parameters = {
					@Parameter(name = "criteria", description = "The search criteria.",
							schema = @Schema(implementation = DatumReadingParameters.class),
							style = ParameterStyle.FORM, explode = Explode.TRUE),
					@Parameter(name = "readingType",
							description = QueryApiDocs.READING_TYPE_DESCRIPTION),
					@Parameter(name = "tolerance", description = QueryApiDocs.TOLERANCE_DESCRIPTION
							+ " The default is `P1M` (one month).") })
	@ApiResponse(responseCode = "200", description = "The matching readings.",
			content = {
					@Content(schema = @Schema(implementation = ReadingDatumPagedListResultResponse.class),
							examples = {
								@ExampleObject(name = "difference", summary = "Difference reading",
										value = QueryApiExamples.DATUM_READING),
								@ExampleObject(name = "aggregate",
										summary = "Difference reading with Day aggregation",
										value = QueryApiExamples.DATUM_READING_AGGREGATE) }),
					@Content(mediaType = TEXT_CSV_MEDIA_TYPE_VALUE,
							schema = @Schema(type = "string", description = """
									The readings as CSV, one row per reading, with a column for each
									property of all the readings."""),
							examples = @ExampleObject(name = "difference",
									summary = "Difference reading",
									value = QueryApiExamples.DATUM_READING_CSV)) })
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = "/reading", method = RequestMethod.GET)
	public Result<FilterResults<ReportingGeneralNodeDatumMatch, GeneralNodeDatumPK>> datumReading(
			final HttpServletRequest req, final DatumFilterCommand criteria,
			@RequestParam("readingType") DatumReadingType readingType,
			@RequestParam(value = "tolerance", required = false, defaultValue = "P1M") Period tolerance,
			BindingResult validationResult) {
		if ( filterValidator != null ) {
			filterValidator.validate(criteria, validationResult, readingType, tolerance);
			if ( validationResult.hasErrors() ) {
				throw new ValidationException(validationResult);
			}
		}
		return WebUtils.doWithTransientDataAccessExceptionRetry(() -> {
			FilterResults<ReportingGeneralNodeDatumMatch, GeneralNodeDatumPK> results;
			if ( criteria.getAggregation() != null && criteria.getAggregation() != Aggregation.None ) {
				results = queryBiz.findFilteredAggregateReading(criteria, readingType, tolerance,
						criteria.getSortDescriptors(), criteria.getOffset(), criteria.getMax());
			} else {
				results = queryBiz.findFilteredReading(criteria, readingType, tolerance);
			}
			return success(results);
		}, req, getTransientExceptionRetryCount(), getTransientExceptionRetryDelay(), log);
	}

	/**
	 * Get the filter validator to use.
	 *
	 * @return the validator
	 * @since 2.9
	 */
	public SmartValidator getFilterValidator() {
		return filterValidator;
	}

	/**
	 * Set the filter validator to use.
	 *
	 * @param filterValidator
	 *        the validator to set
	 * @throws IllegalArgumentException
	 *         if {@code validator} does not support the
	 *         {@link GeneralNodeDatumFilter} class
	 * @since 3.3
	 */
	@Autowired
	@Qualifier(DATUM_FILTER)
	public void setFilterValidator(SmartValidator filterValidator) {
		if ( filterValidator != null && !filterValidator.supports(GeneralNodeDatumFilter.class) ) {
			throw new IllegalArgumentException(
					"The Validator must support the GeneralNodeDatumFilter class.");
		}
		this.filterValidator = filterValidator;
	}

	/**
	 * Get the length of time to use to determine an implicit start date in most
	 * recent queries.
	 *
	 * @return the mostRecentStartPeriod the duration
	 * @since 3.5
	 */
	public Duration getMostRecentStartPeriod() {
		return mostRecentStartPeriod;
	}

	/**
	 * Set the length of time to use to determine an implicit start date in most
	 * recent queries.
	 *
	 * @param mostRecentStartPeriod
	 *        the period to set
	 * @since 3.5
	 */
	public void setMostRecentStartPeriod(Duration mostRecentStartPeriod) {
		this.mostRecentStartPeriod = mostRecentStartPeriod;
	}

}
