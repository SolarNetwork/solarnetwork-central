/* ==================================================================
 * DatumExportController.java - 29/03/2018 6:22:43 AM
 *
 * Copyright 2018 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.reg.web.api.v1;

import static java.util.stream.StreamSupport.stream;
import static net.solarnetwork.central.security.AuthorizationException.requireNonNullObject;
import static net.solarnetwork.central.security.SecurityUtils.getCurrentActorUserId;
import static net.solarnetwork.central.web.SwaggerUtils.RESPONSE_MEDIA_TYPES_EXTENSION;
import static net.solarnetwork.central.web.WebUtils.TEXT_CSV_MEDIA_TYPE_VALUE;
import static net.solarnetwork.domain.Result.error;
import static net.solarnetwork.domain.Result.success;
import static net.solarnetwork.service.IdentifiableConfiguration.maskConfiguration;
import static net.solarnetwork.service.IdentifiableConfiguration.maskConfigurations;
import static net.solarnetwork.service.LocalizedServiceInfoProvider.localizedServiceSettings;
import static net.solarnetwork.util.ObjectUtils.nonnull;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.temporal.ChronoField;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.stream.Collectors;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;
import io.swagger.v3.oas.annotations.ExternalDocumentation;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.extensions.Extension;
import io.swagger.v3.oas.annotations.extensions.ExtensionProperty;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import net.solarnetwork.central.datum.export.domain.BasicConfiguration;
import net.solarnetwork.central.datum.export.domain.BasicDataConfiguration;
import net.solarnetwork.central.datum.export.domain.BasicDestinationConfiguration;
import net.solarnetwork.central.datum.export.domain.BasicOutputConfiguration;
import net.solarnetwork.central.datum.export.domain.Configuration;
import net.solarnetwork.central.datum.export.domain.DataConfiguration;
import net.solarnetwork.central.datum.export.domain.DatumExportState;
import net.solarnetwork.central.datum.export.domain.DestinationConfiguration;
import net.solarnetwork.central.datum.export.domain.OutputConfiguration;
import net.solarnetwork.central.datum.export.domain.ScheduleType;
import net.solarnetwork.central.domain.UserLongCompositePK;
import net.solarnetwork.central.reg.web.domain.ConfigurableServiceInfoListResultResponse;
import net.solarnetwork.central.reg.web.domain.DatumExportFullConfigurations;
import net.solarnetwork.central.reg.web.domain.DatumExportProperties;
import net.solarnetwork.central.reg.web.domain.UserApiDocs;
import net.solarnetwork.central.reg.web.domain.UserDataConfigurationInput;
import net.solarnetwork.central.reg.web.domain.UserDatumExportConfigurationInput;
import net.solarnetwork.central.reg.web.domain.UserDatumExportDateInput;
import net.solarnetwork.central.reg.web.domain.UserDestinationConfigurationInput;
import net.solarnetwork.central.reg.web.domain.UserOutputConfigurationInput;
import net.solarnetwork.central.reg.web.domain.export.DatumExportAdhocInput;
import net.solarnetwork.central.reg.web.domain.export.DatumExportAdhocReferenceInput;
import net.solarnetwork.central.reg.web.domain.export.DatumExportConfigurationResultResponse;
import net.solarnetwork.central.reg.web.domain.export.DatumExportConfigurationsResultResponse;
import net.solarnetwork.central.reg.web.domain.export.DatumExportDataConfigurationResultResponse;
import net.solarnetwork.central.reg.web.domain.export.DatumExportDateResultResponse;
import net.solarnetwork.central.reg.web.domain.export.DatumExportDestinationConfigurationResultResponse;
import net.solarnetwork.central.reg.web.domain.export.DatumExportOutputConfigurationResultResponse;
import net.solarnetwork.central.reg.web.domain.export.DatumExportTaskListResultResponse;
import net.solarnetwork.central.reg.web.domain.export.DatumExportTaskResultResponse;
import net.solarnetwork.central.reg.web.domain.export.ExportApiDocs;
import net.solarnetwork.central.reg.web.domain.export.ExportApiExamples;
import net.solarnetwork.central.security.SecurityUtils;
import net.solarnetwork.central.user.datum.export.biz.UserExportBiz;
import net.solarnetwork.central.user.datum.export.domain.UserAdhocDatumExportTaskInfo;
import net.solarnetwork.central.user.datum.export.domain.UserDataConfiguration;
import net.solarnetwork.central.user.datum.export.domain.UserDatumExportConfiguration;
import net.solarnetwork.central.user.datum.export.domain.UserDestinationConfiguration;
import net.solarnetwork.central.user.datum.export.domain.UserOutputConfiguration;
import net.solarnetwork.central.web.GlobalExceptionRestController;
import net.solarnetwork.central.web.domain.ApiDocs;
import net.solarnetwork.central.web.domain.ApiExamples;
import net.solarnetwork.central.web.domain.ResultResponse;
import net.solarnetwork.domain.LocalizedServiceInfo;
import net.solarnetwork.domain.Result;
import net.solarnetwork.settings.SettingSpecifier;

/**
 * Web service API for datum export management.
 *
 * @author matt
 * @version 2.4
 * @since 1.26
 */
@GlobalExceptionRestController
@RestController("v1DatumExportController")
@RequestMapping(value = { "/u/sec/export", "/api/v1/sec/user/export" })
public class DatumExportController {

	/** The API documentation tag of the methods. */
	private static final String EXPORT_TAG = "datum-export";

	/** The form of the starting date of an export, like 2026-12-01 14:00. */
	private static final DateTimeFormatter STARTING_DATE_FORMAT = new DateTimeFormatterBuilder()
			.appendPattern("yyyy-MM-dd[ HH:mm]").parseDefaulting(ChronoField.HOUR_OF_DAY, 0)
			.parseDefaulting(ChronoField.MINUTE_OF_HOUR, 0).toFormatter(Locale.ROOT);

	/** The maximum length of a starting date, to the minute. */
	private static final int STARTING_DATE_MAX_LENGTH = 16;

	private final UserExportBiz exportBiz;
	private final ConcurrentMap<String, List<SettingSpecifier>> serviceSettings;

	/**
	 * Constructor.
	 *
	 * @param exportBiz
	 *        the export exportBiz to use
	 */

	public DatumExportController(@Autowired(required = false) UserExportBiz exportBiz) {
		super();
		this.exportBiz = exportBiz;
		serviceSettings = new ConcurrentHashMap<>(8);
	}

	// @formatter:off
	@Tag(name = EXPORT_TAG, description = """
			Methods to export the datum of an account to another place, such as an S3 bucket or a
			web server. An **ad hoc** export runs once. A **scheduled** export runs each hour,
			day, week, or month, and exports the datum of the hour, day, week, or month before. It
			joins three other configurations: a **data** configuration chooses the datum, an
			**output** configuration the format, and a **destination** configuration the place.

			The account needs the `ROLE_EXPORT` authority for these methods, which SolarNetwork
			grants on request. Without it, they get a `403` response.""",
			externalDocs = @ExternalDocumentation(description = "SolarUser Datum Export API",
					url = UserApiDocs.DATUM_EXPORT_API_URL))
	@Operation(operationId = "datumExportOutputServiceList",
			summary = "List output formats",
			description = """
					List the formats that datum can be exported in, with the settings of each. The names
					and descriptions are in the language of the `Accept-Language` header, if a translation
					is available.""",
			externalDocs = @ExternalDocumentation(description = "List output formats",
					url = UserApiDocs.DATUM_EXPORT_API_URL + "#list-output-formats"))
	@ApiResponse(responseCode = "200", description = "The output formats.", content = {
					@Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ConfigurableServiceInfoListResultResponse.class),
							examples = @ExampleObject(name = "list", summary = "Output formats",
							value = ExportApiExamples.OUTPUT_SERVICES)),
					@Content(mediaType = MediaType.APPLICATION_CBOR_VALUE,
							schema = @Schema(implementation = ConfigurableServiceInfoListResultResponse.class)) })
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = "/services/output", method = RequestMethod.GET)
	public Result<List<LocalizedServiceInfo>> availableOutputFormatServices(Locale locale) {
		List<LocalizedServiceInfo> result = null;
		if ( exportBiz != null ) {
			result = localizedServiceSettings(exportBiz.availableOutputFormatServices(), locale);
			if ( result != null ) {
				result.sort(LocalizedServiceInfo.SORT_BY_NAME);
			}
		}
		return success(result);
	}

	/**
	 * Parse the starting date of an export.
	 *
	 * @param date
	 *        the date to parse, with an optional time; anything after the
	 *        minutes is ignored
	 * @return the date
	 * @throws java.time.format.DateTimeParseException
	 *         if {@code date} is not a date
	 */
	private static LocalDateTime parseStartingExportDate(String date) {
		return LocalDateTime.parse(
				date.length() > STARTING_DATE_MAX_LENGTH ? date.substring(0, STARTING_DATE_MAX_LENGTH)
						: date,
				STARTING_DATE_FORMAT);
	}

	// @formatter:off
	@Tag(name = EXPORT_TAG)
	@Operation(operationId = "datumExportDestinationServiceList",
			summary = "List destinations",
			description = """
					List the kinds of destination that datum can be exported to, with the settings of
					each. The names and descriptions are in the language of the `Accept-Language` header,
					if a translation is available.""",
			externalDocs = @ExternalDocumentation(description = "List destinations",
					url = UserApiDocs.DATUM_EXPORT_API_URL + "#list-destinations"))
	@ApiResponse(responseCode = "200", description = "The destinations.", content = {
					@Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ConfigurableServiceInfoListResultResponse.class),
							examples = @ExampleObject(name = "list", summary = "One of the destinations",
							value = ExportApiExamples.DESTINATION_SERVICES)),
					@Content(mediaType = MediaType.APPLICATION_CBOR_VALUE,
							schema = @Schema(implementation = ConfigurableServiceInfoListResultResponse.class)) })
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = "/services/destination", method = RequestMethod.GET)
	public Result<List<LocalizedServiceInfo>> availableDestinationServices(Locale locale) {
		List<LocalizedServiceInfo> result = null;
		if ( exportBiz != null ) {
			result = localizedServiceSettings(exportBiz.availableDestinationServices(), locale);
			if ( result != null ) {
				result.sort(LocalizedServiceInfo.SORT_BY_NAME);
			}
		}
		return success(result);
	}

	// @formatter:off
	@Tag(name = EXPORT_TAG)
	@Operation(operationId = "datumExportCompressionTypeList",
			extensions = @Extension(properties = @ExtensionProperty(
					name = RESPONSE_MEDIA_TYPES_EXTENSION, value = TEXT_CSV_MEDIA_TYPE_VALUE)),
			summary = "List compression types",
			description = """
					List the values of the `compressionTypeKey` property of an output configuration, with
					a name for each. The names and descriptions are in the language of the
					`Accept-Language` header, if a translation is available.""",
			externalDocs = @ExternalDocumentation(description = "List compression types",
					url = UserApiDocs.DATUM_EXPORT_API_URL + "#list-compression-types"))
	@ApiResponse(responseCode = "200", description = "The compression types.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "list", summary = "Compression types",
							value = ExportApiExamples.COMPRESSION_TYPES)))
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = "/services/compression", method = RequestMethod.GET)
	public Result<Iterable<LocalizedServiceInfo>> availableCompressionServices(Locale locale) {
		Iterable<LocalizedServiceInfo> result = null;
		if ( exportBiz != null ) {
			result = exportBiz.availableOutputCompressionTypes(locale);
			if ( result != null ) {
				result = stream(result.spliterator(), false).sorted(LocalizedServiceInfo.SORT_BY_NAME)
						.toList();
			}
		}
		return success(result);
	}

	// @formatter:off
	@Tag(name = EXPORT_TAG)
	@Operation(operationId = "datumExportScheduleTypeList",
			extensions = @Extension(properties = @ExtensionProperty(
					name = RESPONSE_MEDIA_TYPES_EXTENSION, value = TEXT_CSV_MEDIA_TYPE_VALUE)),
			summary = "List schedule types",
			description = """
					List the values of the `scheduleKey` property of an export configuration, with a name
					for each. The names and descriptions are in the language of the `Accept-Language`
					header, if a translation is available.""",
			externalDocs = @ExternalDocumentation(description = "SolarUser datum export API",
					url = UserApiDocs.DATUM_EXPORT_API_URL))
	@ApiResponse(responseCode = "200", description = "The schedule types.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "list", summary = "Schedule types",
							value = ExportApiExamples.SCHEDULE_TYPES)))
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = "/services/schedule", method = RequestMethod.GET)
	public Result<Iterable<LocalizedServiceInfo>> availableScheduleServices(Locale locale) {
		Iterable<LocalizedServiceInfo> result = null;
		if ( exportBiz != null ) {
			result = exportBiz.availableScheduleTypes(locale);
		}
		return success(result);
	}

	// @formatter:off
	@Tag(name = EXPORT_TAG)
	@Operation(operationId = "datumExportAggregationTypeList",
			extensions = @Extension(properties = @ExtensionProperty(
					name = RESPONSE_MEDIA_TYPES_EXTENSION, value = TEXT_CSV_MEDIA_TYPE_VALUE)),
			summary = "List aggregation types",
			description = """
					List the values of the `aggregationKey` property of a `datumFilter`, with a name for
					each. The names and descriptions are in the language of the `Accept-Language` header,
					if a translation is available. The `m` key, for minutes, is not supported by exports.""",
			externalDocs = @ExternalDocumentation(description = "SolarUser datum export API",
					url = UserApiDocs.DATUM_EXPORT_API_URL))
	@ApiResponse(responseCode = "200", description = "The aggregation types.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "list", summary = "Some of the aggregation types",
							value = ExportApiExamples.AGGREGATION_TYPES)))
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = "/services/aggregation", method = RequestMethod.GET)
	public Result<Iterable<LocalizedServiceInfo>> availableAggregationServices(Locale locale) {
		Iterable<LocalizedServiceInfo> result = null;
		if ( exportBiz != null ) {
			result = exportBiz.availableAggregationTypes(locale);
		}
		return success(result);
	}

	// @formatter:off
	@Tag(name = EXPORT_TAG)
	@Operation(operationId = "datumExportConfigurationList",
			summary = "List export configurations",
			description = """
					List all the scheduled exports of the account, and all its data, output, and
					destination configurations."""
					+ " " + ExportApiDocs.SECRET_PROPERTIES_NOTE,
			externalDocs = @ExternalDocumentation(description = "SolarUser datum export API",
					url = UserApiDocs.DATUM_EXPORT_API_URL))
	@ApiResponse(responseCode = "200", description = "The configurations.", content = {
					@Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = DatumExportConfigurationsResultResponse.class),
							examples = @ExampleObject(name = "list", summary = "Export configurations",
							value = ExportApiExamples.CONFIGURATIONS)),
					@Content(mediaType = MediaType.APPLICATION_CBOR_VALUE,
							schema = @Schema(implementation = DatumExportConfigurationsResultResponse.class)) })
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = "/configs", method = RequestMethod.GET)
	public Result<DatumExportFullConfigurations> fullConfiguration() {
		final Long userId = SecurityUtils.getCurrentActorUserId();
		List<DatumExportProperties> configs = null;
		List<UserDataConfiguration> dataConfigs = List.of();
		List<UserDestinationConfiguration> destConfigs = List.of();
		List<UserOutputConfiguration> outputConfigs = List.of();
		if ( exportBiz != null ) {
			configs = exportBiz.datumExportsForUser(userId).stream().map(DatumExportProperties::new)
					.collect(Collectors.toList());
			dataConfigs = exportBiz.configurationsForUser(userId, UserDataConfiguration.class);
			destConfigs = maskConfigurations(
					exportBiz.configurationsForUser(userId, UserDestinationConfiguration.class),
					serviceSettings, exportBiz::availableDestinationServices);
			outputConfigs = maskConfigurations(
					exportBiz.configurationsForUser(userId, UserOutputConfiguration.class),
					serviceSettings, exportBiz::availableOutputFormatServices);
		}
		return success(
				new DatumExportFullConfigurations(configs, dataConfigs, destConfigs, outputConfigs));
	}

	// @formatter:off
	@Tag(name = EXPORT_TAG)
	@Operation(operationId = "datumExportConfigurationSave",
			summary = "Save an export configuration",
			description = """
					Create a scheduled export, or update one by giving its `id`. An update replaces all
					the properties of the export, but keeps its `minimumExportDate` if that is left out."""
					+ " " + ExportApiDocs.UNKNOWN_CONFIGURATION_NOTE
					+ "\n\n" + """
					An export runs once it has a data, an output, and a destination configuration, and the
					hour, day, week, or month to export is over. An hour, day, week, or month starts in
					the time zone of the account, and a week on Monday. If an export fails, a user event
					with the reason is added, tagged `export` and `error`, and the export is tried again
					some hours later, unless a later one has succeeded by then.

					Exports with the same schedule run at about the same time. If they are saved in the
					same place, use a file name with `{jobName}` or `{id}` in it, so that they do not
					replace each other's files."""
					+ "\n\n" + """
					An export includes only the datum that the security policy of the token it was last
					saved with allows, with its `nodeIds` and `sourceIds` as they are when the export runs.
					The token cannot be deleted while the export uses it. An export that was last saved in
					the SolarUser web application is not limited."""
					+ " " + ExportApiDocs.TOKEN_ACCESS_NOTE
					+ "\n\n" + UserApiDocs.SAVED_TOKEN_NOTE,
			externalDocs = @ExternalDocumentation(description = "SolarUser datum export API",
					url = UserApiDocs.DATUM_EXPORT_API_URL))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					examples = @ExampleObject(name = "create", summary = "Create a daily export",
							value = ExportApiExamples.EXPORT_INPUT)))
	@ApiResponse(responseCode = "200", description = "The saved export.", content = {
					@Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = DatumExportConfigurationResultResponse.class),
							examples = @ExampleObject(name = "export", summary = "An export configuration",
							value = ExportApiExamples.EXPORT)),
					@Content(mediaType = MediaType.APPLICATION_CBOR_VALUE,
							schema = @Schema(implementation = DatumExportConfigurationResultResponse.class)) })
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = "/configs", method = RequestMethod.POST)
	public Result<DatumExportProperties> saveExportConfiguration(
			@Valid @RequestBody UserDatumExportConfigurationInput input) {
		return saveExportConfigurationForId(input, input.getId());
	}

	// @formatter:off
	@Tag(name = EXPORT_TAG)
	@Operation(operationId = "datumExportConfigurationUpdate",
			summary = "Update an export configuration",
			description = """
					Update a scheduled export. All its properties are replaced, and it is associated with
					the token of the request. If `minimumExportDate` is left out, the export continues
					from the date it already has. With a shorter schedule it then exports every hour,
					day, or week since that date: a monthly export that is made hourly starts with all
					the hours of the month so far."""
					+ " " + ExportApiDocs.UNKNOWN_CONFIGURATION_NOTE
					+ " " + ExportApiDocs.TOKEN_ACCESS_NOTE
					+ "\n\n" + UserApiDocs.SAVED_TOKEN_NOTE,
			externalDocs = @ExternalDocumentation(description = "SolarUser datum export API",
					url = UserApiDocs.DATUM_EXPORT_API_URL))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					examples = @ExampleObject(name = "update", summary = "Change to a weekly export",
							value = ExportApiExamples.EXPORT_UPDATE_INPUT)))
	@ApiResponse(responseCode = "200", description = "The updated export.", content = {
					@Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = DatumExportConfigurationResultResponse.class),
							examples = @ExampleObject(name = "export", summary = "An export configuration",
							value = ExportApiExamples.EXPORT)),
					@Content(mediaType = MediaType.APPLICATION_CBOR_VALUE,
							schema = @Schema(implementation = DatumExportConfigurationResultResponse.class)) })
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = "/configs/{configId}", method = RequestMethod.POST)
	public Result<DatumExportProperties> saveExportConfiguration(
			@Valid @RequestBody UserDatumExportConfigurationInput input,
			@Parameter(description = "The ID of the export configuration to update.",
					example = ExportApiDocs.EXPORT_ID_EXAMPLE) @PathVariable Long configId) {
		return saveExportConfigurationForId(input, configId);
	}

	private Result<DatumExportProperties> saveExportConfigurationForId(
			UserDatumExportConfigurationInput input, @Nullable Long configId) {
		if ( exportBiz != null ) {
			final Long userId = getCurrentActorUserId();
			final Long id = exportBiz
					.saveDatumExportConfiguration(input.toEntity(new UserLongCompositePK(userId,
							configId != null ? configId : UserLongCompositePK.UNASSIGNED_ENTITY_ID)));
			return success(new DatumExportProperties(
					requireNonNullObject(exportBiz.datumExportConfigurationForUser(userId, id), id)));
		}
		return error();
	}

	// @formatter:off
	@Tag(name = EXPORT_TAG)
	@Operation(operationId = "datumExportConfigurationDelete",
			summary = "Delete an export configuration",
			description = """
					Delete a scheduled export. The data, output, and destination configurations it uses
					are kept. An export that does not exist is ignored."""
					+ " " + UserApiDocs.SAVED_TOKEN_NOTE,
			externalDocs = @ExternalDocumentation(description = "SolarUser datum export API",
					url = UserApiDocs.DATUM_EXPORT_API_URL))
	@ApiResponse(responseCode = "200", description = "The export, if it existed, was deleted.",
			content = @Content(schema = @Schema(implementation = ResultResponse.class),
					examples = @ExampleObject(name = "success", summary = "Success",
							value = ApiExamples.SUCCESS)))
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = "/configs/{configId}", method = RequestMethod.DELETE)
	public Result<Void> deleteExportConfiguration(
			@Parameter(description = "The ID of the export configuration to delete.",
					example = ExportApiDocs.EXPORT_ID_EXAMPLE) @PathVariable Long configId) {
		if ( exportBiz != null ) {
			UserDatumExportConfiguration config = exportBiz
					.datumExportConfigurationForUser(SecurityUtils.getCurrentActorUserId(), configId);
			if ( config != null ) {
				exportBiz.deleteDatumExportConfiguration(config);
			}
		}
		return success();
	}

	// @formatter:off
	@Tag(name = EXPORT_TAG)
	@Operation(operationId = "datumExportConfigurationDateUpdate",
			summary = "Change the date of an export configuration",
			description = """
					Change the date that a scheduled export continues from, for example to export the same
					datum again. The export continues with the hour, day, week, or month that has the
					date, and then exports everything since then."""
					+ " " + ExportApiDocs.UNKNOWN_CONFIGURATION_NOTE
					+ " " + UserApiDocs.SAVED_TOKEN_NOTE,
			externalDocs = @ExternalDocumentation(description = "SolarUser datum export API",
					url = UserApiDocs.DATUM_EXPORT_API_URL))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					examples = @ExampleObject(name = "date", summary = "Continue from a date",
							value = ExportApiExamples.DATE_INPUT)))
	@ApiResponse(responseCode = "200", description = "The start of the hour, day, week, or month that has the date, in the time zone of the account.", content = {
					@Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = DatumExportDateResultResponse.class),
							examples = @ExampleObject(name = "date", summary = "The new date",
							value = ExportApiExamples.DATE)),
					@Content(mediaType = MediaType.APPLICATION_CBOR_VALUE,
							schema = @Schema(implementation = DatumExportDateResultResponse.class)) })
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = "/configs/{configId}/date", method = RequestMethod.POST)
	public Result<LocalDateTime> updateExportConfigurationDate(
			@Parameter(description = "The ID of the export configuration to change.",
					example = ExportApiDocs.EXPORT_ID_EXAMPLE) @PathVariable Long configId,
			@Valid @RequestBody UserDatumExportDateInput input) {
		LocalDateTime result = null;
		if ( exportBiz != null ) {
			final Long userId = getCurrentActorUserId();
			final UserDatumExportConfiguration config = requireNonNullObject(
					exportBiz.datumExportConfigurationForUser(userId, configId), configId);
			config.setStartingExportDate(parseStartingExportDate(
					nonnull(input.getStartingExportDate(), "startingExportDate")));
			exportBiz.saveDatumExportConfiguration(config);
			result = requireNonNullObject(exportBiz.datumExportConfigurationForUser(userId, configId),
					configId).getStartingExportDate();
		}
		return success(result);
	}

	// @formatter:off
	@Tag(name = EXPORT_TAG)
	@Operation(operationId = "datumExportDataConfigurationSave",
			summary = "Save a data configuration",
			description = """
					Create a data configuration, which chooses the datum of a scheduled export, or update
					one by giving its `id`. An update replaces all its properties."""
					+ " " + ExportApiDocs.UNKNOWN_CONFIGURATION_NOTE
					+ " " + ExportApiDocs.TOKEN_ACCESS_NOTE
					+ "\n\n" + ExportApiDocs.SAVED_TOKEN_NOTE,
			externalDocs = @ExternalDocumentation(description = "SolarUser datum export API",
					url = UserApiDocs.DATUM_EXPORT_API_URL))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					examples = @ExampleObject(name = "create", summary = "Create a data configuration",
							value = ExportApiExamples.DATA_INPUT)))
	@ApiResponse(responseCode = "200", description = "The saved configuration.", content = {
					@Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = DatumExportDataConfigurationResultResponse.class),
							examples = @ExampleObject(name = "data", summary = "A data configuration",
							value = ExportApiExamples.DATA)),
					@Content(mediaType = MediaType.APPLICATION_CBOR_VALUE,
							schema = @Schema(implementation = DatumExportDataConfigurationResultResponse.class)) })
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = "/configs/data", method = RequestMethod.POST)
	public Result<DataConfiguration> saveDataConfiguration(
			@Valid @RequestBody UserDataConfigurationInput input) {
		if ( exportBiz != null ) {
			UserDataConfiguration config = input.toEntity(new UserLongCompositePK(
					getCurrentActorUserId(),
					input.getId() != null ? input.getId() : UserLongCompositePK.UNASSIGNED_ENTITY_ID));
			Long id = exportBiz.saveConfiguration(config);
			return success(requireNonNullObject(
					exportBiz.configurationForUser(config.getUserId(), UserDataConfiguration.class, id),
					id));
		}
		return error();
	}

	// @formatter:off
	@Tag(name = EXPORT_TAG)
	@Operation(operationId = "datumExportDataConfigurationDelete",
			summary = "Delete a data configuration",
			description = """
					Delete a data configuration."""
					+ " " + ExportApiDocs.IN_USE_NOTE
					+ " " + UserApiDocs.SAVED_TOKEN_NOTE,
			externalDocs = @ExternalDocumentation(description = "SolarUser datum export API",
					url = UserApiDocs.DATUM_EXPORT_API_URL))
	@ApiResponse(responseCode = "200", description = "The configuration, if it existed, was deleted.",
			content = @Content(schema = @Schema(implementation = ResultResponse.class),
					examples = @ExampleObject(name = "success", summary = "Success",
							value = ApiExamples.SUCCESS)))
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = "/configs/data/{id}", method = RequestMethod.DELETE)
	public Result<Void> deleteDataConfiguration(
			@Parameter(description = "The ID of the data configuration to delete.",
					example = ExportApiDocs.DATA_ID_EXAMPLE) @PathVariable Long id) {
		if ( exportBiz != null ) {
			Long userId = SecurityUtils.getCurrentActorUserId();
			UserDataConfiguration config = exportBiz.configurationForUser(userId,
					UserDataConfiguration.class, id);
			if ( config != null ) {
				exportBiz.deleteConfiguration(config);
			}
		}
		return success();
	}

	// @formatter:off
	@Tag(name = EXPORT_TAG)
	@Operation(operationId = "datumExportOutputConfigurationSave",
			summary = "Save an output configuration",
			description = """
					Create an output configuration, which chooses the format of an export, or update one
					by giving its `id`. An update replaces all its properties."""
					+ " " + ExportApiDocs.UNKNOWN_CONFIGURATION_NOTE
					+ "\n\n" + ExportApiDocs.SAVED_TOKEN_NOTE,
			externalDocs = @ExternalDocumentation(description = "SolarUser datum export API",
					url = UserApiDocs.DATUM_EXPORT_API_URL))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					examples = @ExampleObject(name = "create", summary = "Create an output configuration",
							value = ExportApiExamples.OUTPUT_INPUT)))
	@ApiResponse(responseCode = "200", description = "The saved configuration.", content = {
					@Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = DatumExportOutputConfigurationResultResponse.class),
							examples = @ExampleObject(name = "output", summary = "An output configuration",
							value = ExportApiExamples.OUTPUT)),
					@Content(mediaType = MediaType.APPLICATION_CBOR_VALUE,
							schema = @Schema(implementation = DatumExportOutputConfigurationResultResponse.class)) })
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = "/configs/output", method = RequestMethod.POST)
	public Result<OutputConfiguration> saveOutputConfiguration(
			@Valid @RequestBody UserOutputConfigurationInput input) {
		if ( exportBiz != null ) {
			UserOutputConfiguration config = input.toEntity(new UserLongCompositePK(
					getCurrentActorUserId(),
					input.getId() != null ? input.getId() : UserLongCompositePK.UNASSIGNED_ENTITY_ID));
			Long id = exportBiz.saveConfiguration(config);
			return success(maskConfiguration(
					requireNonNullObject(exportBiz.configurationForUser(config.getUserId(),
							UserOutputConfiguration.class, id), id),
					serviceSettings, exportBiz::availableOutputFormatServices));
		}
		return error();
	}

	// @formatter:off
	@Tag(name = EXPORT_TAG)
	@Operation(operationId = "datumExportOutputConfigurationDelete",
			summary = "Delete an output configuration",
			description = """
					Delete an output configuration."""
					+ " " + ExportApiDocs.IN_USE_NOTE
					+ " " + UserApiDocs.SAVED_TOKEN_NOTE,
			externalDocs = @ExternalDocumentation(description = "SolarUser datum export API",
					url = UserApiDocs.DATUM_EXPORT_API_URL))
	@ApiResponse(responseCode = "200", description = "The configuration, if it existed, was deleted.",
			content = @Content(schema = @Schema(implementation = ResultResponse.class),
					examples = @ExampleObject(name = "success", summary = "Success",
							value = ApiExamples.SUCCESS)))
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = "/configs/output/{id}", method = RequestMethod.DELETE)
	public Result<Void> deleteOutputConfiguration(
			@Parameter(description = "The ID of the output configuration to delete.",
					example = ExportApiDocs.OUTPUT_ID_EXAMPLE) @PathVariable Long id) {
		if ( exportBiz != null ) {
			Long userId = SecurityUtils.getCurrentActorUserId();
			UserOutputConfiguration config = exportBiz.configurationForUser(userId,
					UserOutputConfiguration.class, id);
			if ( config != null ) {
				exportBiz.deleteConfiguration(config);
			}
		}
		return success();
	}

	// @formatter:off
	@Tag(name = EXPORT_TAG)
	@Operation(operationId = "datumExportDestinationConfigurationSave",
			summary = "Save a destination configuration",
			description = """
					Create a destination configuration, which chooses the place to export to, or update
					one by giving its `id`. An update replaces all its properties."""
					+ " " + ExportApiDocs.UNKNOWN_CONFIGURATION_NOTE
					+ "\n\n" + """
					A secret setting, such as a password, keeps its value in an update if it is left out,
					or given as an empty value, or as the digest that the responses have in its place. It
					is removed if it is given as a single space, or left out when the `serviceIdentifier`
					is changed.

					If the `url` is changed, a secret setting that has a value must be given again, in the
					same request, or as a single space to remove it. Otherwise the response is a `422`, and
					nothing is changed. That way it is not sent to another server without the client
					knowing it."""
					+ "\n\n" + ExportApiDocs.SAVED_TOKEN_NOTE,
			externalDocs = @ExternalDocumentation(description = "SolarUser datum export API",
					url = UserApiDocs.DATUM_EXPORT_API_URL))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					examples = {
					@ExampleObject(name = "s3", summary = "Create an S3 destination",
							value = ExportApiExamples.DESTINATION_S3_INPUT),
					@ExampleObject(name = "http", summary = "Create an HTTP destination",
							value = ExportApiExamples.DESTINATION_HTTP_INPUT) }))
	@ApiResponse(responseCode = "200", description = "The saved configuration.", content = {
					@Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = DatumExportDestinationConfigurationResultResponse.class),
							examples = @ExampleObject(name = "destination", summary = "An S3 destination",
							value = ExportApiExamples.DESTINATION)),
					@Content(mediaType = MediaType.APPLICATION_CBOR_VALUE,
							schema = @Schema(implementation = DatumExportDestinationConfigurationResultResponse.class)) })
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = "/configs/destination", method = RequestMethod.POST)
	public Result<DestinationConfiguration> saveDestinationConfiguration(
			@Valid @RequestBody UserDestinationConfigurationInput input) {
		if ( exportBiz != null ) {
			UserDestinationConfiguration config = input.toEntity(new UserLongCompositePK(
					getCurrentActorUserId(),
					input.getId() != null ? input.getId() : UserLongCompositePK.UNASSIGNED_ENTITY_ID));
			Long id = exportBiz.saveConfiguration(config);
			return success(maskConfiguration(
					requireNonNullObject(exportBiz.configurationForUser(config.getUserId(),
							UserDestinationConfiguration.class, id), id),
					serviceSettings, exportBiz::availableDestinationServices));
		}
		return error();
	}

	// @formatter:off
	@Tag(name = EXPORT_TAG)
	@Operation(operationId = "datumExportDestinationConfigurationDelete",
			summary = "Delete a destination configuration",
			description = """
					Delete a destination configuration."""
					+ " " + ExportApiDocs.IN_USE_NOTE
					+ " " + UserApiDocs.SAVED_TOKEN_NOTE,
			externalDocs = @ExternalDocumentation(description = "SolarUser datum export API",
					url = UserApiDocs.DATUM_EXPORT_API_URL))
	@ApiResponse(responseCode = "200", description = "The configuration, if it existed, was deleted.",
			content = @Content(schema = @Schema(implementation = ResultResponse.class),
					examples = @ExampleObject(name = "success", summary = "Success",
							value = ApiExamples.SUCCESS)))
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = "/configs/destination/{id}", method = RequestMethod.DELETE)
	public Result<Void> deleteDestinationConfiguration(
			@Parameter(description = "The ID of the destination configuration to delete.",
					example = ExportApiDocs.DESTINATION_ID_EXAMPLE) @PathVariable Long id) {
		if ( exportBiz != null ) {
			Long userId = SecurityUtils.getCurrentActorUserId();
			UserDestinationConfiguration config = exportBiz.configurationForUser(userId,
					UserDestinationConfiguration.class, id);
			if ( config != null ) {
				exportBiz.deleteConfiguration(config);
			}
		}
		return success();
	}

	/**
	 * Submit an ad hoc export job request.
	 *
	 * @param input
	 *        the export job configuration
	 * @return the task info
	 * @since 1.1
	 */
	// @formatter:off
	@Tag(name = EXPORT_TAG)
	@Operation(operationId = "datumExportTaskSubmit",
			summary = "Submit an ad hoc export",
			description = """
					Export the datum in a date range, once, with the given output and destination."""
					+ " " + ExportApiDocs.TASK_NOTE
					+ "\n\n" + ExportApiDocs.TASK_INCOMPLETE_NOTE
					+ " " + ExportApiDocs.TOKEN_LIMIT_NOTE,
			externalDocs = @ExternalDocumentation(description = "Submit ad hoc export task",
					url = UserApiDocs.DATUM_EXPORT_API_URL + "#submit-ad-hoc-export-task"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					schema = @Schema(implementation = DatumExportAdhocInput.class),
					examples = @ExampleObject(name = "s3", summary = "Export a month to S3",
							value = ExportApiExamples.TASK_INPUT)))
	@ApiResponse(responseCode = "200", description = "The new task.", content = {
					@Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = DatumExportTaskResultResponse.class),
							examples = @ExampleObject(name = "task", summary = "A task that has not started",
							value = ExportApiExamples.TASK)),
					@Content(mediaType = MediaType.APPLICATION_CBOR_VALUE,
							schema = @Schema(implementation = DatumExportTaskResultResponse.class)) })
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = "/adhoc", method = RequestMethod.POST)
	public Result<UserAdhocDatumExportTaskInfo> submitAdhocExportJobRequest(
			@RequestBody UserDatumExportConfigurationInput input) {
		if ( exportBiz != null ) {
			input.setSchedule(ScheduleType.Adhoc);
			UserDatumExportConfiguration config = input.toEntity(new UserLongCompositePK(
					getCurrentActorUserId(),
					input.getId() != null ? input.getId() : UserLongCompositePK.UNASSIGNED_ENTITY_ID));
			UserAdhocDatumExportTaskInfo info = exportBiz
					.saveAdhocDatumExportTaskForConfiguration(config);
			if ( info != null ) {
				info.setConfig(maskExportConfiguration(info.getConfig(), exportBiz));
				return success(info);
			}
		}
		return error();
	}

	/**
	 * Submit an ad hoc export job request that refers to existing format and
	 * destination configurations, instead of submitting ad-hoc versions of
	 * those.
	 *
	 * @param input
	 *        the export job configuration
	 * @return the task info
	 * @since 1.3
	 */
	// @formatter:off
	@Tag(name = EXPORT_TAG)
	@Operation(operationId = "datumExportTaskSubmitReference",
			summary = "Submit an ad hoc export with saved configurations",
			description = """
					Export the datum in a date range, once, with a saved output configuration and
					destination configuration."""
					+ " " + ExportApiDocs.TASK_NOTE
					+ "\n\n" + ExportApiDocs.TASK_INCOMPLETE_NOTE
					+ " " + ExportApiDocs.UNKNOWN_CONFIGURATION_NOTE
					+ " " + ExportApiDocs.TOKEN_LIMIT_NOTE,
			externalDocs = @ExternalDocumentation(description = "Submit ad hoc reference export task",
					url = UserApiDocs.DATUM_EXPORT_API_URL + "#submit-ad-hoc-reference-export-task"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					schema = @Schema(implementation = DatumExportAdhocReferenceInput.class),
					examples = @ExampleObject(name = "month", summary = "Export a month",
							value = ExportApiExamples.TASK_REFERENCE_INPUT)))
	@ApiResponse(responseCode = "200", description = "The new task.", content = {
					@Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = DatumExportTaskResultResponse.class),
							examples = @ExampleObject(name = "task", summary = "A task that has not started",
							value = ExportApiExamples.TASK)),
					@Content(mediaType = MediaType.APPLICATION_CBOR_VALUE,
							schema = @Schema(implementation = DatumExportTaskResultResponse.class)) })
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = "/adhocRef", method = RequestMethod.POST)
	public Result<UserAdhocDatumExportTaskInfo> submitAdhocExportReferenceJobRequest(
			@RequestBody UserDatumExportConfigurationInput input) {
		if ( exportBiz != null ) {
			input.setSchedule(ScheduleType.Adhoc);
			UserDatumExportConfiguration config = input.toEntity(new UserLongCompositePK(
					getCurrentActorUserId(),
					input.getId() != null ? input.getId() : UserLongCompositePK.UNASSIGNED_ENTITY_ID));
			if ( input.getDestinationConfigurationId() != null ) {
				config.setUserDestinationConfiguration(requireNonNullObject(
						exportBiz.configurationForUser(config.getUserId(),
								UserDestinationConfiguration.class,
								input.getDestinationConfigurationId()),
						input.getDestinationConfigurationId()));
			}
			if ( input.getOutputConfigurationId() != null ) {
				config.setUserOutputConfiguration(
						requireNonNullObject(
								exportBiz.configurationForUser(config.getUserId(),
										UserOutputConfiguration.class, input.getOutputConfigurationId()),
								input.getOutputConfigurationId()));
			}
			UserAdhocDatumExportTaskInfo info = exportBiz
					.saveAdhocDatumExportTaskForConfiguration(config);
			if ( info != null ) {
				info.setConfig(maskExportConfiguration(info.getConfig(), exportBiz));
				return success(info);
			}
		}
		return error();
	}

	/**
	 * Get the available ad hoc export tasks for the active actor.
	 *
	 * @param stateKeys
	 *        an optional list of {@link DatumExportState} keys (or names) to
	 *        filter the results by, or {@code null} for any state
	 * @param success
	 *        an optional "success" flag to filter the results by, or
	 *        {@code null} for any success value (including {@code null})
	 * @return the results
	 * @since 1.1
	 */
	// @formatter:off
	@Tag(name = EXPORT_TAG)
	@Operation(operationId = "datumExportTaskList",
			summary = "List ad hoc export tasks",
			description = """
					List the ad hoc exports of the account, the oldest first, with the progress and result
					of each. A task is removed some hours after it completes."""
					+ " " + ExportApiDocs.SECRET_PROPERTIES_NOTE,
			externalDocs = @ExternalDocumentation(description = "List ad hoc export tasks",
					url = UserApiDocs.DATUM_EXPORT_API_URL + "#list-ad-hoc-export-tasks"))
	@ApiResponse(responseCode = "200", description = "The tasks.", content = {
					@Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = DatumExportTaskListResultResponse.class),
							examples = @ExampleObject(name = "list", summary = "A task that completed",
							value = ExportApiExamples.TASK_LIST)),
					@Content(mediaType = MediaType.APPLICATION_CBOR_VALUE,
							schema = @Schema(implementation = DatumExportTaskListResultResponse.class)) })
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = "/adhoc", method = RequestMethod.GET)
	public Result<List<UserAdhocDatumExportTaskInfo>> allAdhocTasks(
			@Parameter(description = "A list of task " + ExportApiDocs.TASK_STATE_LINK
					+ " keys to match, such as `q` or `c`. All the tasks are listed if left out. "
					+ ApiDocs.LIST_FORMS) @RequestParam(value = "states",
							required = false) String[] stateKeys,
			@Parameter(description = "`true` to list only the tasks that completed without an error, "
					+ "or `false` for the ones that failed.") @RequestParam(value = "success",
							required = false) Boolean success) {
		if ( exportBiz != null ) {
			Long userId = SecurityUtils.getCurrentActorUserId();
			Set<DatumExportState> states = null;
			if ( stateKeys != null && stateKeys.length > 0 ) {
				states = new HashSet<>(stateKeys.length);
				for ( String key : stateKeys ) {
					if ( key.isEmpty() ) {
						continue;
					}
					DatumExportState state = DatumExportState.forKey(key.charAt(0));
					if ( state == DatumExportState.Unknown ) {
						// try via full name
						try {
							state = DatumExportState.valueOf(key);
						} catch ( IllegalArgumentException e ) {
							throw new IllegalArgumentException("Unsupported state value [" + key + "]");
						}
					}
					if ( state != null && state != DatumExportState.Unknown ) {
						states.add(state);
					}
				}
				states = EnumSet.copyOf(states);
			}
			List<UserAdhocDatumExportTaskInfo> tasks = exportBiz.adhocExportTasksForUser(userId, states,
					success);
			for ( UserAdhocDatumExportTaskInfo task : tasks ) {
				task.setConfig(maskExportConfiguration(task.getConfig(), exportBiz));
			}
			return success(tasks);
		}
		return error();
	}

	private Configuration maskExportConfiguration(Configuration config, UserExportBiz exportBiz) {
		if ( config == null || exportBiz == null ) {
			return config;
		}
		BasicConfiguration respConfig = (config instanceof BasicConfiguration bc ? bc
				: new BasicConfiguration(config));

		if ( respConfig.getDataConfiguration() instanceof UserDataConfiguration u
				&& !u.getId().entityIdIsAssigned() ) {
			// convert to basic configuration if user configuration has no ID (ad-hoc)
			respConfig.setDataConfiguration(new BasicDataConfiguration(u));
		}

		if ( respConfig.getOutputConfiguration() instanceof UserOutputConfiguration u
				&& !u.getId().entityIdIsAssigned() ) {
			// convert to basic configuration if user configuration has no ID (ad-hoc)
			respConfig.setOutputConfiguration(new BasicOutputConfiguration(u));
		}

		// mask destination config settings, such as S3 password
		BasicDestinationConfiguration respDestConfig = (respConfig
				.getDestinationConfiguration() instanceof BasicDestinationConfiguration
						? (BasicDestinationConfiguration) respConfig.getDestinationConfiguration()
						: new BasicDestinationConfiguration(respConfig.getDestinationConfiguration()));
		respDestConfig = maskConfiguration(respDestConfig, serviceSettings,
				exportBiz::availableDestinationServices);
		respConfig.setDestinationConfiguration(respDestConfig);
		return respConfig;
	}

}
