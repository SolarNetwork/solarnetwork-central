/* ==================================================================
 * DatumStreamController.java - 29/04/2022 10:44:01 AM
 *
 * Copyright 2022 SolarNetwork.net Dev Team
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

import static java.lang.String.format;
import static net.solarnetwork.central.query.config.DatumQueryBizConfig.STREAM_DATUM_FILTER;
import static net.solarnetwork.central.web.WebUtils.throwUnlessCommitted;
import static net.solarnetwork.util.ObjectUtils.requireNonNullArgument;
import java.io.IOException;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.Period;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.zip.GZIPOutputStream;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Controller;
import org.springframework.util.MimeType;
import org.springframework.validation.BindingResult;
import org.springframework.validation.SmartValidator;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.context.request.WebRequest;
import io.swagger.v3.oas.annotations.ExternalDocumentation;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.Explode;
import io.swagger.v3.oas.annotations.enums.ParameterStyle;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import net.solarnetwork.central.ValidationException;
import net.solarnetwork.central.datum.domain.StreamDatumFilter;
import net.solarnetwork.central.datum.domain.StreamDatumFilterCommand;
import net.solarnetwork.central.query.biz.QueryBiz;
import net.solarnetwork.central.query.config.JsonConfig;
import net.solarnetwork.central.query.web.domain.DatumStreamListParameters;
import net.solarnetwork.central.query.web.domain.DatumStreamReadingParameters;
import net.solarnetwork.central.query.web.domain.DatumStreamResultResponse;
import net.solarnetwork.central.query.web.domain.QueryApiDocs;
import net.solarnetwork.central.query.web.domain.QueryApiExamples;
import net.solarnetwork.central.web.GlobalExceptionRestController;
import net.solarnetwork.central.web.domain.ApiDocs;
import net.solarnetwork.codec.CsvStreamDatumFilteredResultsProcessor;
import net.solarnetwork.codec.jackson.ObjectMapperStreamDatumFilteredResultsProcessor;
import net.solarnetwork.dao.StreamDatumFilteredResultsProcessor;
import net.solarnetwork.domain.datum.DatumReadingType;
import net.solarnetwork.io.ProvidedOutputStream;
import net.solarnetwork.util.StringUtils;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.dataformat.cbor.CBORMapper;

/**
 * Controller for querying datum stream related data.
 *
 * @author matt
 * @version 2.4
 */
@Controller("v1DatumStreamController")
@RequestMapping({ "/api/v1/pub/datum/stream", "/api/v1/sec/datum/stream" })
@Tag(name = "datum-stream", description = """
		Methods to query datum streams with streaming result. These methods are similar to
		the `/datum` API methods, but stream the results directly to the client, and offer
		unlimited results for most criteria.
		""")
@GlobalExceptionRestController
public class DatumStreamController {

	private final ObjectMapper objectMapper;
	private final ObjectMapper cborObjectMapper;
	private final QueryBiz queryBiz;
	private SmartValidator filterValidator;
	private Duration mostRecentStartPeriod = DatumController.DEFAULT_MOST_RECENT_START_PERIOD;

	/**
	 * Constructor.
	 *
	 * @param queryBiz
	 *        the QueryBiz to use
	 * @param objectMapper
	 *        the object mapper to use for JSON
	 * @param cborObjectMapper
	 *        the mapper to use for CBOR
	 */
	@Autowired
	public DatumStreamController(QueryBiz queryBiz,
			@Qualifier(JsonConfig.JSON_STREAMING_MAPPER) JsonMapper objectMapper,
			@Qualifier(JsonConfig.CBOR_STREAMING_MAPPER) CBORMapper cborObjectMapper) {
		super();
		this.queryBiz = requireNonNullArgument(queryBiz, "queryBiz");
		this.objectMapper = requireNonNullArgument(objectMapper, "objectMapper");
		this.cborObjectMapper = requireNonNullArgument(cborObjectMapper, "cborObjectMapper");
	}

	private static final Pattern GZIP_ENCODING = Pattern.compile("\\bgzip\\b", Pattern.CASE_INSENSITIVE);

	/** The CSV media type, as produced by the CSV results processor. */
	private static final String TEXT_CSV_MEDIA_TYPE = "text/csv";

	private static OutputStream responseOutputStream(HttpServletResponse response,
			String acceptEncoding) {
		return new ProvidedOutputStream(() -> {
			try {
				OutputStream out = response.getOutputStream();
				if ( acceptEncoding != null && GZIP_ENCODING.matcher(acceptEncoding).find() ) {
					out = new GZIPOutputStream(out);
					response.setHeader(HttpHeaders.CONTENT_ENCODING, "gzip");
				}
				return out;
			} catch ( IOException e ) {
				throw new IllegalStateException(e);
			}
		});
	}

	private static Writer responseWriter(HttpServletResponse response, String acceptEncoding) {
		return new OutputStreamWriter(responseOutputStream(response, acceptEncoding),
				StandardCharsets.UTF_8);
	}

	private StreamDatumFilteredResultsProcessor processorForType(final List<MediaType> acceptTypes,
			final String acceptEncoding, final Set<String> allowedPropertyNames,
			final HttpServletResponse response) throws IOException {
		StreamDatumFilteredResultsProcessor processor = null;
		for ( MediaType acceptType : !acceptTypes.isEmpty() ? acceptTypes
				: List.of(MediaType.APPLICATION_JSON) ) {
			// JSON first, so it is used for */* and application/*
			if ( MediaType.APPLICATION_JSON.isCompatibleWith(acceptType) ) {
				processor = new ObjectMapperStreamDatumFilteredResultsProcessor(
						objectMapper.createGenerator(responseOutputStream(response, acceptEncoding)),
						objectMapper._serializationContext(), // FIXME use "allowed" method
						MimeType.valueOf(MediaType.APPLICATION_JSON_VALUE), allowedPropertyNames);
				break;
			} else if ( MediaType.APPLICATION_CBOR.isCompatibleWith(acceptType) ) {
				processor = new ObjectMapperStreamDatumFilteredResultsProcessor(
						cborObjectMapper.createGenerator(responseOutputStream(response, acceptEncoding)),
						cborObjectMapper._serializationContext(), // FIXME use "allowed" method
						MimeType.valueOf(MediaType.APPLICATION_CBOR_VALUE), allowedPropertyNames);
				break;
			} else if ( CsvStreamDatumFilteredResultsProcessor.TEXT_CSV_MIME_TYPE
					.isCompatibleWith(acceptType) ) {
				processor = new CsvStreamDatumFilteredResultsProcessor(
						responseWriter(response, acceptEncoding), allowedPropertyNames);
				break;
			}
		}
		if ( processor == null ) {
			throw new IllegalArgumentException(format("No supported media type within [%s]",
					StringUtils.commaDelimitedStringFromCollection(acceptTypes)));

		}
		response.setContentType(processor.getMimeType().toString());
		return processor;
	}

	@SuppressWarnings("JavaDurationGetSecondsToToSeconds")
	private void populateMostRecentImplicitStartDate(final StreamDatumFilterCommand cmd) {
		if ( mostRecentStartPeriod != null && cmd.isMostRecent() && cmd.getStartDate() == null
				&& cmd.getLocalStartDate() == null ) {
			// add implicit start date, to speed up query
			cmd.setStartDate(Instant.now().truncatedTo(ChronoUnit.DAYS)
					.minusSeconds(mostRecentStartPeriod.getSeconds()));
		}
	}

	/**
	 * Query for a listing of datum.
	 *
	 * @param criteria
	 *        the query criteria
	 * @param accept
	 *        the HTTP accept header value, or {@code null} to use JSON
	 * @param acceptEncoding
	 *        the HTTP accept-encoding header value
	 * @param request
	 *        the request
	 * @param locale
	 *        the request locale
	 * @param response
	 *        the HTTP response
	 */
	// @formatter:off
	@Operation(operationId = "datumStreamList",
			summary = "List stream datum",
			description = """
					Query for raw or aggregate datum by time, node, source, or stream. The datum
					are returned in the compact datum stream form: the metadata of each stream once
					in `meta`, then each datum as an array of values without property names in
					`data`.

					""" + QueryApiDocs.STREAM_MEDIA_NOTE + """


					**Notes:**

					*\s""" + ApiDocs.DATE_STYLE_NOTE + """

					* Virtual IDs need an `aggregation`: a `combiningType` without one gives a `422`
					  error.
					* The `*Minute` aggregations are limited to a time range of 840 hours (5 weeks),
					  and give a `422` error for a longer range.
					""",
			externalDocs = @ExternalDocumentation(description = "Datum stream datum list",
					url = QueryApiDocs.STREAM_API_URL + "#datum-stream-datum-list"),
			parameters = @Parameter(name = "criteria", description = "The search criteria.",
					schema = @Schema(implementation = DatumStreamListParameters.class),
					style = ParameterStyle.FORM, explode = Explode.TRUE))
	@ApiResponse(description = "The matching datum.", responseCode = "200",
			content = {
					@Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = DatumStreamResultResponse.class),
							examples = {
								@ExampleObject(name = "raw", summary = "Raw datum",
										value = QueryApiExamples.STREAM_DATUM_LIST),
								@ExampleObject(name = "aggregate", summary = "Day aggregate datum",
										value = QueryApiExamples.STREAM_DATUM_LIST_AGGREGATE) }),
					@Content(mediaType = MediaType.APPLICATION_CBOR_VALUE,
							schema = @Schema(implementation = DatumStreamResultResponse.class)),
					@Content(mediaType = TEXT_CSV_MEDIA_TYPE,
							schema = @Schema(type = "string", description = """
									The datum as CSV, one row per datum, with a column for each
									property of all the streams."""),
							examples = @ExampleObject(name = "raw", summary = "Raw datum",
									value = QueryApiExamples.STREAM_DATUM_LIST_CSV)) })
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = "/datum", method = RequestMethod.GET)
	public void listDatum(
	// @formatter:off
			final StreamDatumFilterCommand criteria,
			final @RequestHeader(name = HttpHeaders.ACCEPT, required = false) @Nullable String accept,
			final @RequestHeader(name = HttpHeaders.ACCEPT_ENCODING, required = false) String acceptEncoding,
			final WebRequest request,
			final Locale locale,
			final HttpServletResponse response,
			final BindingResult validationResult
			// @formatter:on
	) throws IOException {
		if ( filterValidator != null ) {
			filterValidator.validate(criteria, validationResult);
			if ( validationResult.hasErrors() ) {
				throw new ValidationException(validationResult);
			}
		}
		populateMostRecentImplicitStartDate(criteria);
		final List<MediaType> acceptTypes = MediaType.parseMediaTypes(accept);
		try (StreamDatumFilteredResultsProcessor processor = processorForType(acceptTypes,
				acceptEncoding, criteria.allowedPropertyNames(), response)) {
			queryBiz.findFilteredStreamDatum(criteria, processor, criteria.getSortDescriptors(),
					criteria.getOffset(), criteria.getMax());
		} catch ( RuntimeException e ) {
			throwUnlessCommitted(e, request, response);
		}
	}

	/**
	 * Query for a reading datum.
	 *
	 * @param criteria
	 *        the query criteria
	 * @param readingType
	 *        the reading type
	 * @param tolerance
	 *        the tolerance
	 * @param accept
	 *        the HTTP accept header value, or {@code null} to use JSON
	 * @param acceptEncoding
	 *        the HTTP accept-encoding header value
	 * @param request
	 *        the request
	 * @param locale
	 *        the request locale
	 * @param response
	 *        the HTTP response
	 */
	// @formatter:off
	@Operation(operationId = "readingDatumStreamList",
			summary = "List stream readings",
			description = """
					Query for datum readings: either derived values at specific dates, or the
					difference between datum at two dates, such as how much energy a meter measured
					over a month. The results are returned in the compact datum stream form, like
					the stream datum list method.

					""" + QueryApiDocs.STREAM_MEDIA_NOTE + """


					**Notes:**

					*\s""" + ApiDocs.DATE_STYLE_NOTE + """

					* With an `aggregation`, a result for each aggregate period between the start
					  and end dates is returned _per stream_. For example, a range of `2000-01-01`
					  to `2001-01-01` with `Month` aggregation returns 12 results per stream, each
					  with the reading values for just that month.
					*\s""" + QueryApiDocs.READING_NOTES + """
					""",
			externalDocs = @ExternalDocumentation(description = "Datum stream reading list",
					url = QueryApiDocs.STREAM_API_URL + "#datum-stream-reading-list"),
			parameters = {
					@Parameter(name = "criteria", description = "The search criteria.",
							schema = @Schema(implementation = DatumStreamReadingParameters.class),
							style = ParameterStyle.FORM, explode = Explode.TRUE),
					@Parameter(name = "readingType",
							description = QueryApiDocs.READING_TYPE_DESCRIPTION),
					@Parameter(name = "tolerance", description = QueryApiDocs.TOLERANCE_DESCRIPTION
							+ " The default is `P1M` (one month).") })
	@ApiResponse(description = "The matching readings.", responseCode = "200",
			content = {
					@Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = DatumStreamResultResponse.class),
							examples = @ExampleObject(name = "difference",
									summary = "Difference reading",
									value = QueryApiExamples.STREAM_READING_LIST)),
					@Content(mediaType = MediaType.APPLICATION_CBOR_VALUE,
							schema = @Schema(implementation = DatumStreamResultResponse.class)),
					@Content(mediaType = TEXT_CSV_MEDIA_TYPE,
							schema = @Schema(type = "string", description = """
									The readings as CSV, one row per reading, with columns for
									the start and end dates and each property of all the
									streams."""),
							examples = @ExampleObject(name = "difference",
									summary = "Difference reading",
									value = QueryApiExamples.STREAM_READING_LIST_CSV)) })
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = "/reading", method = RequestMethod.GET)
	public void listReadings(
	// @formatter:off
			final StreamDatumFilterCommand criteria,
			final @RequestParam("readingType") DatumReadingType readingType,
			final @RequestParam(value = "tolerance", required = false, defaultValue = "P1M") Period tolerance,
			final @RequestHeader(name = HttpHeaders.ACCEPT, required = false) @Nullable String accept,
			final @RequestHeader(name = HttpHeaders.ACCEPT_ENCODING, required = false) String acceptEncoding,
			final WebRequest request,
			final Locale locale,
			final HttpServletResponse response,
			final BindingResult validationResult
			// @formatter:on
	) throws IOException {
		if ( filterValidator != null ) {
			filterValidator.validate(criteria, validationResult, readingType, tolerance);
			if ( validationResult.hasErrors() ) {
				throw new ValidationException(validationResult);
			}
		}
		final List<MediaType> acceptTypes = MediaType.parseMediaTypes(accept);
		try (StreamDatumFilteredResultsProcessor processor = processorForType(acceptTypes,
				acceptEncoding, criteria.allowedPropertyNames(), response)) {
			queryBiz.findFilteredStreamReadings(criteria, readingType, tolerance, processor,
					criteria.getSortDescriptors(), criteria.getOffset(), criteria.getMax());
		} catch ( RuntimeException e ) {
			throwUnlessCommitted(e, request, response);
		}
	}

	/**
	 * Get the filter validator to use.
	 *
	 * @return the validator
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
	 *         {@link StreamDatumFilter} class
	 */
	@Autowired
	@Qualifier(STREAM_DATUM_FILTER)
	public void setFilterValidator(SmartValidator filterValidator) {
		if ( filterValidator != null && !filterValidator.supports(StreamDatumFilter.class) ) {
			throw new IllegalArgumentException(
					"The Validator must support the StreamDatumFilter class.");
		}
		this.filterValidator = filterValidator;
	}

	/**
	 * Get the length of time to use to determine an implicit start date in most
	 * recent queries.
	 *
	 * @return the mostRecentStartPeriod the duration
	 * @since 1.3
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
	 * @since 1.3
	 */
	public void setMostRecentStartPeriod(Duration mostRecentStartPeriod) {
		this.mostRecentStartPeriod = mostRecentStartPeriod;
	}

}
