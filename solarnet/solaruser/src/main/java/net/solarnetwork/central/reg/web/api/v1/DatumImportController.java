/* ==================================================================
 * DatumImportController.java - 7/11/2018 6:57:54 AM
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

import static java.util.Collections.singleton;
import static net.solarnetwork.central.datum.imp.domain.DatumImportState.Claimed;
import static net.solarnetwork.central.datum.imp.domain.DatumImportState.Queued;
import static net.solarnetwork.central.datum.imp.domain.DatumImportState.Retracted;
import static net.solarnetwork.central.datum.imp.domain.DatumImportState.Staged;
import static net.solarnetwork.central.security.AuthorizationException.requireNonNullObject;
import static net.solarnetwork.domain.Result.error;
import static net.solarnetwork.domain.Result.success;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import io.swagger.v3.oas.annotations.ExternalDocumentation;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Encoding;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import net.solarnetwork.central.datum.domain.GeneralNodeDatumComponents;
import net.solarnetwork.central.datum.domain.GeneralNodeDatumPK;
import net.solarnetwork.central.datum.imp.biz.DatumImportBiz;
import net.solarnetwork.central.datum.imp.biz.DatumImportException;
import net.solarnetwork.central.datum.imp.biz.DatumImportInputFormatService;
import net.solarnetwork.central.datum.imp.biz.DatumImportValidationException;
import net.solarnetwork.central.datum.imp.domain.BasicDatumImportPreviewRequest;
import net.solarnetwork.central.datum.imp.domain.BasicDatumImportRequest;
import net.solarnetwork.central.datum.imp.domain.DatumImportReceipt;
import net.solarnetwork.central.datum.imp.domain.DatumImportState;
import net.solarnetwork.central.datum.imp.domain.DatumImportStatus;
import net.solarnetwork.central.datum.imp.support.BasicDatumImportResource;
import net.solarnetwork.central.reg.web.domain.ConfigurableServiceInfoListResultResponse;
import net.solarnetwork.central.reg.web.domain.UserApiDocs;
import net.solarnetwork.central.reg.web.domain.imp.DatumImportConfigurationInput;
import net.solarnetwork.central.reg.web.domain.imp.DatumImportJobListResultResponse;
import net.solarnetwork.central.reg.web.domain.imp.DatumImportJobResultResponse;
import net.solarnetwork.central.reg.web.domain.imp.DatumImportSubmitInput;
import net.solarnetwork.central.reg.web.domain.imp.ImportApiDocs;
import net.solarnetwork.central.reg.web.domain.imp.ImportApiExamples;
import net.solarnetwork.central.security.AuthorizationException;
import net.solarnetwork.central.security.SecurityUtils;
import net.solarnetwork.central.web.GlobalExceptionRestController;
import net.solarnetwork.central.web.domain.ApiDocs;
import net.solarnetwork.dao.FilterResults;
import net.solarnetwork.domain.LocalizedServiceInfo;
import net.solarnetwork.domain.Result;
import net.solarnetwork.web.jakarta.support.MultipartFileResource;

/**
 * Web service API for datum import management.
 *
 * @author matt
 * @version 1.2
 * @since 1.33
 */
@GlobalExceptionRestController
@RestController("v1DatumImportController")
@RequestMapping(value = { "/u/sec/import", "/api/v1/sec/user/import" })
public class DatumImportController {

	/** The API documentation tag of the methods. */
	private static final String IMPORT_TAG = "datum-import";

	private final Logger log = LoggerFactory.getLogger(DatumImportController.class);

	private final DatumImportBiz importBiz;

	/**
	 * Constructor.
	 *
	 * @param importBiz
	 *        the import biz to use
	 */
	public DatumImportController(@Autowired(required = false) DatumImportBiz importBiz) {
		super();
		this.importBiz = importBiz;
	}

	/**
	 * Handle an {@link DatumImportValidationException}.
	 *
	 * @param e
	 *        the exception
	 * @return an error response object
	 */
	@ExceptionHandler(DatumImportValidationException.class)
	@ResponseBody
	@ResponseStatus(code = HttpStatus.UNPROCESSABLE_CONTENT)
	public Result<?> handleDatumImportValidationException(DatumImportValidationException e) {
		log.debug("DatumImportValidationException in {} controller", getClass().getSimpleName(), e);
		return datumImportExceptionResponse(e, "DI.00400");
	}

	/**
	 * Handle an {@link DatumImportValidationException}.
	 *
	 * @param e
	 *        the exception
	 * @return an error response object
	 */
	@ExceptionHandler(DatumImportException.class)
	@ResponseBody
	public Result<?> handleDatumImportException(DatumImportException e) {
		log.debug("DatumImportException in {} controller", getClass().getSimpleName(), e);
		return datumImportExceptionResponse(e, "DI.00401");
	}

	@SuppressWarnings("ReferenceEquality")
	private static Result<Object> datumImportExceptionResponse(DatumImportException e, String code) {
		Throwable cause = e;
		while ( cause.getCause() != null ) {
			cause = cause.getCause();
		}
		StringBuilder buf = new StringBuilder(e.getMessage());
		if ( cause != e ) {
			buf.append(" Root cause: ").append(cause);
		}
		Map<String, Object> data = new LinkedHashMap<>(4);
		if ( e.getLoadedCount() != null ) {
			data.put("loadedCount", e.getLoadedCount());
		}
		if ( e.getLineNumber() != null ) {
			data.put("lineNumber", e.getLineNumber());
		}
		if ( e.getLine() != null ) {
			data.put("line", e.getLine());
		}
		return new Result<>(Boolean.FALSE, code, buf.toString(), data);
	}

	/**
	 * Get a list of all available input format services.
	 *
	 * @param locale
	 *        the locale to use
	 * @return the services
	 */
	// @formatter:off
	@Tag(name = IMPORT_TAG, description = """
			Methods to import datum in bulk, from a file or from a Cloud Integrations datum stream. An
			import is a **job**: submit it, then use the view an import job method to find out when it
			is done and what the result is. Submit a job **staged** to check it first: preview the
			datum it would import, correct its configuration if needed, and then confirm it.

			The account needs the `ROLE_IMPORT` authority for these methods, which SolarNetwork
			grants on request. Without it, they get a `403` response.""",
			externalDocs = @ExternalDocumentation(description = "SolarUser Datum Import API",
					url = UserApiDocs.DATUM_IMPORT_API_URL))
	@Operation(operationId = "datumImportInputServiceList",
			summary = "List input formats",
			description = """
					List the formats that data can be imported from, with the settings of each. The names
					and descriptions are in the language of the `Accept-Language` header, if a translation
					is available.""",
			externalDocs = @ExternalDocumentation(description = "Input format list",
					url = UserApiDocs.DATUM_IMPORT_API_URL + "#input-format-list"))
	@ApiResponse(responseCode = "200", description = "The input formats.", content = {
					@Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ConfigurableServiceInfoListResultResponse.class),
							examples = @ExampleObject(name = "list", summary = "One of the input formats, with some of its settings",
							value = ImportApiExamples.INPUT_SERVICES)),
					@Content(mediaType = MediaType.APPLICATION_CBOR_VALUE,
							schema = @Schema(implementation = ConfigurableServiceInfoListResultResponse.class)) })
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = "/services/input", method = RequestMethod.GET)
	public Result<List<LocalizedServiceInfo>> availableInputFormatServices(Locale locale) {
		List<LocalizedServiceInfo> result = null;
		if ( importBiz != null ) {
			Iterable<DatumImportInputFormatService> services = importBiz.availableInputFormatServices();
			result = new ArrayList<>();
			for ( DatumImportInputFormatService s : services ) {
				result.add(s.getLocalizedServiceInfo(locale));
			}
			result.sort(LocalizedServiceInfo.SORT_BY_NAME);
		}
		return success(result);
	}

	/**
	 * Upload a datum import configuration with associated data.
	 *
	 * <p>
	 * The actor must have an associated user ID as provided by
	 * {@link SecurityUtils#getCurrentActorUserId()}.
	 * </p>
	 *
	 * @param config
	 *        the import configuration
	 * @param data
	 *        the data to import
	 * @return a status entity
	 */
	// @formatter:off
	@Tag(name = IMPORT_TAG)
	@Operation(operationId = "datumImportJobSubmit",
			summary = "Submit an import job",
			description = """
					Submit an import, as `multipart/form-data` with two parts: `config` has the
					configuration as JSON, and `data` the file to import. A job with `stage` set to `true`
					waits to be confirmed. Any other job is queued, and runs some time later."""
					+ "\n\n" + ImportApiDocs.CSV_DATA_EXAMPLE
					+ "\n\n" + ImportApiDocs.CONFIGURATION_NOTE
					+ "\n\n" + ImportApiDocs.TOKEN_LIMIT_NOTE
					+ "\n\n" + """
					The import adds user events with the tags `datum` and `import`, and `error` if it
					fails.""",
			externalDocs = @ExternalDocumentation(description = "Import task submit",
					url = UserApiDocs.DATUM_IMPORT_API_URL + "#import-task-submit"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
			content = @Content(mediaType = MediaType.MULTIPART_FORM_DATA_VALUE,
					schema = @Schema(implementation = DatumImportSubmitInput.class),
					encoding = @Encoding(name = "config", contentType = MediaType.APPLICATION_JSON_VALUE),
					examples = {
							@ExampleObject(name = "csv", summary = "Stage a CSV file",
									value = ImportApiExamples.SUBMIT_INPUT),
							@ExampleObject(name = "cloud",
									summary = "Stage an import from a cloud datum stream",
									value = ImportApiExamples.CLOUD_SUBMIT_INPUT) }))
	@ApiResponse(responseCode = "200", description = "The new job.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "job", summary = "A staged job",
							value = ImportApiExamples.RECEIPT)))
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = { "/jobs", "/jobs/" }, method = RequestMethod.POST,
			consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public Result<DatumImportReceipt> createJob(
			@Valid @RequestPart("config") DatumImportConfigurationInput config,
			@RequestPart("data") MultipartFile data) {
		DatumImportReceipt result = null;
		if ( importBiz != null ) {
			Long userId = SecurityUtils.getCurrentActorUserId();
			BasicDatumImportResource resource = new BasicDatumImportResource(
					new MultipartFileResource(data), data.getContentType());
			BasicDatumImportRequest request = new BasicDatumImportRequest(config.toConfiguration(userId),
					userId);
			try {
				result = importBiz.submitDatumImportRequest(request, resource);
			} catch ( IOException e ) {
				throw new RuntimeException(e);
			}
		}
		return success(result);
	}

	/**
	 * Preview a previously staged import request.
	 *
	 * @param jobId
	 *        the ID of the staged import job to preview
	 * @param count
	 *        the maximum number of datum to preview
	 * @return an asynchronous result
	 */
	// @formatter:off
	@Tag(name = IMPORT_TAG)
	@Operation(operationId = "datumImportJobPreview",
			summary = "Preview an import job",
			description = """
					Read the first datum of a staged job, to check that its configuration is right. This does
					not import or change anything. If one cannot be read, or is of a node or source that
					cannot be imported to, the response is a `422` with the reason. For a line that cannot
					be read, `data` has its number, and its content unless it is not valid CSV. The
					`totalResults` is an estimate. A job that is not staged gets a `422` response as
					well."""
					+ " " + ImportApiDocs.UNKNOWN_JOB_NOTE,
			externalDocs = @ExternalDocumentation(description = "Import task preview",
					url = UserApiDocs.DATUM_IMPORT_API_URL + "#import-task-preview"))
	@ApiResponse(responseCode = "200", description = "The first datum of the job.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "preview", summary = "A preview",
							value = ImportApiExamples.PREVIEW)))
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = "/jobs/{jobId}/preview", method = RequestMethod.GET)
	public Callable<Result<FilterResults<GeneralNodeDatumComponents, GeneralNodeDatumPK>>> previewStagedImport(
			@Parameter(description = "The ID of the job to preview.",
					example = ImportApiDocs.JOB_ID_EXAMPLE) @PathVariable UUID jobId,
			@Parameter(description = "The most datum to give, up to `100`.",
					example = "10") @RequestParam(value = "count", required = false,
							defaultValue = "100") int count) {
		final Future<FilterResults<GeneralNodeDatumComponents, GeneralNodeDatumPK>> future;
		if ( importBiz != null ) {
			Long userId = SecurityUtils.getCurrentActorUserId();
			BasicDatumImportPreviewRequest req = new BasicDatumImportPreviewRequest(userId,
					jobId.toString(), count);
			future = importBiz.previewStagedImportRequest(req);
		} else {
			future = null;
		}
		// we have to wrap our FilterResults response with a Response; hence the Callable result here
		return () -> {
			if ( future == null ) {
				return error(null, "Import service not available");
			}
			try {
				FilterResults<GeneralNodeDatumComponents, GeneralNodeDatumPK> result = future.get();
				return success(result);
			} catch ( ExecutionException e ) {
				Throwable t = e.getCause();
				if ( t instanceof AuthorizationException ae ) {
					if ( ae.getId() instanceof Long ) {
						// treat as node ID, and re-throw as validation exception for preview
						throw new DatumImportValidationException(
								"Import not allowed for node " + ae.getId());
					}
				}
				if ( t instanceof Exception ex ) {
					throw ex;
				}
				throw e;
			}
		};
	}

	/**
	 * Get the statuses of all jobs.
	 *
	 * <p>
	 * The actor must have an associated user ID as provided by
	 * {@link SecurityUtils#getCurrentActorUserId()}.
	 * </p>
	 *
	 * @param states
	 *        an optional array of states to limit the results to, or
	 *        {@code null} to include all states
	 * @return the statuses
	 */
	// @formatter:off
	@Tag(name = IMPORT_TAG)
	@Operation(operationId = "datumImportJobList",
			summary = "List import jobs",
			description = """
					List the import jobs of the account, the newest first. A completed job is removed some
					hours after it completed, 12 by default. A staged job stays until it is confirmed or
					deleted.""",
			externalDocs = @ExternalDocumentation(description = "Import task list",
					url = UserApiDocs.DATUM_IMPORT_API_URL + "#import-task-list"))
	@ApiResponse(responseCode = "200", description = "The import jobs.", content = {
					@Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = DatumImportJobListResultResponse.class),
							examples = @ExampleObject(name = "list", summary = "A staged job, and one that failed",
							value = ImportApiExamples.JOBS)),
					@Content(mediaType = MediaType.APPLICATION_CBOR_VALUE,
							schema = @Schema(implementation = DatumImportJobListResultResponse.class)) })
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = "/jobs", method = RequestMethod.GET)
	public Result<Collection<DatumImportStatus>> jobStatusesForUser(@Parameter(
			description = "The " + ImportApiDocs.JOB_STATE_LINK
					+ "s of the jobs to list. If left out, all jobs are listed. " + ApiDocs.LIST_FORMS,
			example = "Staged") @RequestParam(value = "states",
					required = false) DatumImportState[] states) {
		Collection<DatumImportStatus> result = null;
		if ( importBiz != null ) {
			Set<DatumImportState> stateFilter = null;
			if ( states != null && states.length > 0 ) {
				stateFilter = new HashSet<>(states.length);
				Collections.addAll(stateFilter, states);
				stateFilter = EnumSet.copyOf(stateFilter);
			}
			Long userId = SecurityUtils.getCurrentActorUserId();
			result = importBiz.datumImportJobStatusesForUser(userId, stateFilter);
		}
		return success(result);
	}

	/**
	 * Get the status for a specific job.
	 *
	 * <p>
	 * The actor must have an associated user ID as provided by
	 * {@link SecurityUtils#getCurrentActorUserId()}.
	 * </p>
	 *
	 * @param jobId
	 *        the ID of the job to get the status for
	 * @return the status
	 */
	// @formatter:off
	@Tag(name = IMPORT_TAG)
	@Operation(operationId = "datumImportJobView",
			summary = "View an import job",
			description = """
					View an import job, with its progress and result."""
					+ " " + ImportApiDocs.UNKNOWN_JOB_NOTE,
			externalDocs = @ExternalDocumentation(description = "Import task view",
					url = UserApiDocs.DATUM_IMPORT_API_URL + "#import-task-view"))
	@ApiResponse(responseCode = "200", description = "The job.", content = {
					@Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = DatumImportJobResultResponse.class),
							examples = @ExampleObject(name = "job", summary = "A completed job",
							value = ImportApiExamples.JOB)),
					@Content(mediaType = MediaType.APPLICATION_CBOR_VALUE,
							schema = @Schema(implementation = DatumImportJobResultResponse.class)) })
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = "/jobs/{jobId}", method = RequestMethod.GET)
	public Result<DatumImportStatus> jobStatus(@Parameter(description = "The ID of the job.",
			example = ImportApiDocs.JOB_ID_EXAMPLE) @PathVariable UUID jobId) {
		DatumImportStatus result = null;
		if ( importBiz != null ) {
			Long userId = SecurityUtils.getCurrentActorUserId();
			result = importBiz.datumImportJobStatusForUser(userId, jobId.toString());
		}
		return success(result);
	}

	/**
	 * Change the state of a job from {@code Staged} to {@code Queued}.
	 *
	 * <p>
	 * The actor must have an associated user ID as provided by
	 * {@link SecurityUtils#getCurrentActorUserId()}.
	 * </p>
	 *
	 * @param jobId
	 *        the ID of the job to get the status for
	 * @return the status
	 */
	// @formatter:off
	@Tag(name = IMPORT_TAG)
	@Operation(operationId = "datumImportJobConfirm",
			summary = "Confirm an import job",
			description = """
					Queue a staged job, so that it runs some time later. A job in any other state, for
					example one that was confirmed before, gets a `422` response."""
					+ " " + ImportApiDocs.UNKNOWN_JOB_NOTE
					+ "\n\n" + ImportApiDocs.JOB_TOKEN_LIMIT_NOTE
					+ " " + ImportApiDocs.SAVED_TOKEN_NOTE,
			externalDocs = @ExternalDocumentation(description = "Import task confirm",
					url = UserApiDocs.DATUM_IMPORT_API_URL + "#import-task-confirm"))
	@ApiResponse(responseCode = "200", description = "The job.", content = {
					@Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = DatumImportJobResultResponse.class),
							examples = @ExampleObject(name = "job", summary = "A queued job",
							value = ImportApiExamples.CONFIRMED_JOB)),
					@Content(mediaType = MediaType.APPLICATION_CBOR_VALUE,
							schema = @Schema(implementation = DatumImportJobResultResponse.class)) })
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = "/jobs/{jobId}/confirm", method = RequestMethod.POST)
	public Result<DatumImportStatus> confirmStagedJob(
			@Parameter(description = "The ID of the job to confirm.",
					example = ImportApiDocs.JOB_ID_EXAMPLE) @PathVariable UUID jobId) {
		DatumImportStatus result = null;
		if ( importBiz != null ) {
			Long userId = SecurityUtils.getCurrentActorUserId();
			result = requireNonNullObject(importBiz.updateDatumImportJobStateForUser(userId,
					jobId.toString(), DatumImportState.Queued, Set.of(DatumImportState.Staged)), jobId);
		}
		return success(result);
	}

	/**
	 * Update the configuration of a job.
	 *
	 * <p>
	 * The actor must have an associated user ID as provided by
	 * {@link SecurityUtils#getCurrentActorUserId()}.
	 * </p>
	 *
	 * @param jobId
	 *        the ID of the job to update
	 * @param config
	 *        the configuration to save with the job
	 * @return the status
	 */
	// @formatter:off
	@Tag(name = IMPORT_TAG)
	@Operation(operationId = "datumImportJobUpdate",
			summary = "Update an import job",
			description = """
					Replace the configuration of a staged job, for example to correct it after a preview.
					The job stays staged. From then on, the limits of the token of this request apply to the
					import, or none if the token has none. A job in any other state gets a `422`
					response."""
					+ " " + ImportApiDocs.UNKNOWN_JOB_NOTE
					+ "\n\n" + ImportApiDocs.CONFIGURATION_NOTE
					+ "\n\n" + ImportApiDocs.SAVED_TOKEN_NOTE,
			externalDocs = @ExternalDocumentation(description = "Import task update",
					url = UserApiDocs.DATUM_IMPORT_API_URL + "#import-task-update"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					examples = @ExampleObject(name = "update", summary = "Change the date format",
							value = ImportApiExamples.CONFIGURATION_INPUT)))
	@ApiResponse(responseCode = "200", description = "The job.", content = {
					@Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = DatumImportJobResultResponse.class),
							examples = @ExampleObject(name = "job", summary = "A staged job",
							value = ImportApiExamples.STAGED_JOB)),
					@Content(mediaType = MediaType.APPLICATION_CBOR_VALUE,
							schema = @Schema(implementation = DatumImportJobResultResponse.class)) })
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = "/jobs/{jobId}", method = RequestMethod.POST)
	public Result<DatumImportStatus> updateJob(
			@Parameter(description = "The ID of the job to update.",
					example = ImportApiDocs.JOB_ID_EXAMPLE) @PathVariable UUID jobId,
			@Valid @RequestBody DatumImportConfigurationInput config) {
		DatumImportStatus result = null;
		if ( importBiz != null ) {
			Long userId = SecurityUtils.getCurrentActorUserId();
			result = requireNonNullObject(importBiz.updateDatumImportJobConfigurationForUser(userId,
					jobId.toString(), config.toConfiguration(userId)), jobId);
		}
		return success(result);
	}

	/**
	 * Retract a job from executing.
	 *
	 * <p>
	 * The actor must have an associated user ID as provided by
	 * {@link SecurityUtils#getCurrentActorUserId()}.
	 * </p>
	 *
	 * @param jobId
	 *        the ID of the job to retract
	 * @param force
	 *        {@code true} to retract regardless of the job's current state
	 * @return the status
	 */
	// @formatter:off
	@Tag(name = IMPORT_TAG)
	@Operation(operationId = "datumImportJobDelete",
			summary = "Delete an import job",
			description = """
					Cancel a job that has not started, or remove one that completed. The datum it imported
					are kept. A job that is executing is not changed, unless `force` is `true`. A job that
					does not exist is ignored, and the response has no `data`."""
					+ "\n\n" + ImportApiDocs.SAVED_TOKEN_NOTE,
			externalDocs = @ExternalDocumentation(description = "Import task delete",
					url = UserApiDocs.DATUM_IMPORT_API_URL + "#import-task-delete"))
	@ApiResponse(responseCode = "200", description = "The job, if it existed. It was deleted, unless its `jobState` is `Executing`.", content = {
					@Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = DatumImportJobResultResponse.class),
							examples = @ExampleObject(name = "job", summary = "A deleted job",
							value = ImportApiExamples.DELETED_JOB)),
					@Content(mediaType = MediaType.APPLICATION_CBOR_VALUE,
							schema = @Schema(implementation = DatumImportJobResultResponse.class)) })
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = "/jobs/{jobId}", method = RequestMethod.DELETE)
	public Result<DatumImportStatus> retractJob(
			@Parameter(description = "The ID of the job to delete.",
					example = ImportApiDocs.JOB_ID_EXAMPLE) @PathVariable UUID jobId,
			@Parameter(
					description = """
							If `true`, then a job that is executing is removed as well, and its import stops. Datum
							that it saved already are kept: with a `batchSize`, those of the batches before.""") @RequestParam(
							name = "force", required = false, defaultValue = "false") boolean force) {
		DatumImportStatus result = null;
		if ( importBiz != null ) {
			Long userId = SecurityUtils.getCurrentActorUserId();
			final String id = jobId.toString();
			result = importBiz.updateDatumImportJobStateForUser(userId, id, Retracted,
					force ? null : EnumSet.of(Staged, Queued, Claimed));
			if ( result != null ) {
				importBiz.deleteDatumImportJobsForUser(userId, singleton(id), force);
			}
		}
		return success(result);
	}
}
