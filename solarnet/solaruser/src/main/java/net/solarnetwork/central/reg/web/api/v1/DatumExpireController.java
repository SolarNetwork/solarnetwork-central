/* ==================================================================
 * DatumExpireController.java - 10/07/2018 12:00:38 PM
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

import static net.solarnetwork.central.security.AuthorizationException.requireNonNullObject;
import static net.solarnetwork.central.web.SwaggerUtils.RESPONSE_MEDIA_TYPES_EXTENSION;
import static net.solarnetwork.central.web.WebUtils.TEXT_CSV_MEDIA_TYPE_VALUE;
import static net.solarnetwork.domain.Result.error;
import static net.solarnetwork.domain.Result.success;
import java.time.Instant;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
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
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import net.solarnetwork.central.datum.domain.DatumFilterCommand;
import net.solarnetwork.central.datum.domain.DatumRecordCounts;
import net.solarnetwork.central.datum.v2.domain.ObjectDatumId;
import net.solarnetwork.central.reg.web.domain.DatumExpireFullConfigurations;
import net.solarnetwork.central.reg.web.domain.ExpireUserDataConfigurationInput;
import net.solarnetwork.central.reg.web.domain.UserApiDocs;
import net.solarnetwork.central.reg.web.domain.expire.DatumDeleteFormParameters;
import net.solarnetwork.central.reg.web.domain.expire.DatumDeleteJobListResultResponse;
import net.solarnetwork.central.reg.web.domain.expire.DatumDeleteJobResultResponse;
import net.solarnetwork.central.reg.web.domain.expire.DatumExpirePoliciesResultResponse;
import net.solarnetwork.central.reg.web.domain.expire.DatumExpirePolicyResultResponse;
import net.solarnetwork.central.reg.web.domain.expire.DatumIdInput;
import net.solarnetwork.central.reg.web.domain.expire.ExpireApiDocs;
import net.solarnetwork.central.reg.web.domain.expire.ExpireApiExamples;
import net.solarnetwork.central.security.SecurityUtils;
import net.solarnetwork.central.user.datum.expire.biz.UserDatumDeleteBiz;
import net.solarnetwork.central.user.datum.expire.biz.UserExpireBiz;
import net.solarnetwork.central.user.datum.expire.domain.DataConfiguration;
import net.solarnetwork.central.user.datum.expire.domain.DatumDeleteJobInfo;
import net.solarnetwork.central.user.datum.expire.domain.DatumDeleteJobState;
import net.solarnetwork.central.user.datum.expire.domain.ExpireUserDataConfiguration;
import net.solarnetwork.central.web.GlobalExceptionRestController;
import net.solarnetwork.central.web.domain.ApiDocs;
import net.solarnetwork.central.web.domain.ApiExamples;
import net.solarnetwork.central.web.domain.ResultResponse;
import net.solarnetwork.domain.LocalizedServiceInfo;
import net.solarnetwork.domain.Result;

/**
 * Web service API for datum expire management.
 *
 * @author matt
 * @version 2.4
 * @since 1.29
 */
@GlobalExceptionRestController
@RestController("v1DatumExpireController")
@RequestMapping(value = { "/u/sec/expire", "/api/v1/sec/user/expire" })
public class DatumExpireController {

	/** The API documentation tag of the expire policy methods. */
	private static final String EXPIRE_TAG = "datum-expire";

	/** The API documentation tag of the datum delete methods. */
	private static final String DELETE_TAG = "datum-delete";

	private final UserExpireBiz expireBiz;
	private final UserDatumDeleteBiz datumDeleteBiz;

	/**
	 * Constructor.
	 *
	 * @param expireBiz
	 *        the expire service to use
	 * @param datumDeleteBiz
	 *        the datum delete service to use
	 */
	public DatumExpireController(@Autowired(required = false) UserExpireBiz expireBiz,
			@Autowired(required = false) UserDatumDeleteBiz datumDeleteBiz) {
		super();
		this.expireBiz = expireBiz;
		this.datumDeleteBiz = datumDeleteBiz;
	}

	// @formatter:off
	@Tag(name = EXPIRE_TAG, description = """
			Methods to manage datum expire policies, which delete the datum of an account when they reach
			an age. SolarNetwork applies the active policies about once a day, and every policy on its
			own: datum are deleted if any one of the policies matches them.""",
			externalDocs = @ExternalDocumentation(description = "SolarUser Datum Expire API",
					url = UserApiDocs.DATUM_EXPIRE_API_URL))
	@Operation(operationId = "datumExpireAggregationList",
			extensions = @Extension(properties = @ExtensionProperty(
					name = RESPONSE_MEDIA_TYPES_EXTENSION, value = TEXT_CSV_MEDIA_TYPE_VALUE)),
			summary = "List aggregation types",
			description = """
					List the values of the `aggregationKey` property of an expire policy's `datumFilter`, with
					a name for each. The names are in the language of the `Accept-Language` header, if a
					translation is available.""",
			externalDocs = @ExternalDocumentation(description = "List aggregation types",
					url = UserApiDocs.DATUM_EXPIRE_API_URL + "#list-aggregation-types"))
	@ApiResponse(responseCode = "200", description = "The aggregation types.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "list", summary = "Aggregation types",
							value = ExpireApiExamples.AGGREGATIONS)))
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = "/services/aggregation", method = RequestMethod.GET)
	public Result<Iterable<LocalizedServiceInfo>> availableAggregationServices(Locale locale) {
		Iterable<LocalizedServiceInfo> result = null;
		if ( expireBiz != null ) {
			result = expireBiz.availableAggregationTypes(locale);
		}
		return success(result);
	}

	// @formatter:off
	@Tag(name = EXPIRE_TAG)
	@Operation(operationId = "datumExpirePolicyList",
			summary = "List datum expire policies",
			description = """
					List all the datum expire policies of the account, in order of their names. If the
					token's security policy has `nodeIds` or `sourceIds`, then policies that also match
					others are left out.""",
			externalDocs = @ExternalDocumentation(description = "List expire configurations",
					url = UserApiDocs.DATUM_EXPIRE_API_URL + "#list-expire-configurations"))
	@ApiResponse(responseCode = "200", description = "The policies.", content = {
					@Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = DatumExpirePoliciesResultResponse.class),
							examples = @ExampleObject(name = "list", summary = "Datum expire policies",
							value = ExpireApiExamples.POLICY_LIST)),
					@Content(mediaType = MediaType.APPLICATION_CBOR_VALUE,
							schema = @Schema(implementation = DatumExpirePoliciesResultResponse.class)) })
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = "/configs", method = RequestMethod.GET)
	public Result<DatumExpireFullConfigurations> viewDataConfigurations() {
		final Long userId = SecurityUtils.getCurrentActorUserId();

		List<ExpireUserDataConfiguration> dataConfigs = List.of();
		if ( expireBiz != null ) {
			dataConfigs = expireBiz.configurationsForUser(userId, ExpireUserDataConfiguration.class);
		}

		return success(new DatumExpireFullConfigurations(dataConfigs));
	}

	// @formatter:off
	@Tag(name = EXPIRE_TAG)
	@Operation(operationId = "datumExpirePolicySave",
			summary = "Save a datum expire policy",
			description = """
					Create a datum expire policy, or update one by giving its `id`. An update replaces all the
					properties of the policy.""" + " " + ExpireApiDocs.UNKNOWN_POLICY_NOTE + """


					**The datum that an active policy deletes cannot be restored.** To see what a policy would
					delete, save it with `active` set to `false`, and use the preview method.

					""" + ExpireApiDocs.TOKEN_ACCESS_NOTE + " " + ExpireApiDocs.TOKEN_LIMIT_NOTE
					+ "\n\n" + UserApiDocs.SAVED_TOKEN_NOTE,
			externalDocs = @ExternalDocumentation(description = "Store expire data configuration",
					url = UserApiDocs.DATUM_EXPIRE_API_URL + "#store-expire-data-configuration"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, examples = {
					@ExampleObject(name = "create", summary = "Create a policy",
							value = ExpireApiExamples.POLICY_INPUT),
					@ExampleObject(name = "update", summary = "Update a policy, to make it active",
							value = ExpireApiExamples.POLICY_UPDATE_INPUT) }))
	@ApiResponse(responseCode = "200", description = "The saved policy.", content = {
					@Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = DatumExpirePolicyResultResponse.class),
							examples = @ExampleObject(name = "policy", summary = "A datum expire policy",
							value = ExpireApiExamples.POLICY)),
					@Content(mediaType = MediaType.APPLICATION_CBOR_VALUE,
							schema = @Schema(implementation = DatumExpirePolicyResultResponse.class)) })
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = "/configs/data", method = RequestMethod.POST)
	public Result<DataConfiguration> saveDataConfiguration(
			@Valid @RequestBody ExpireUserDataConfigurationInput input) {
		if ( expireBiz != null ) {
			ExpireUserDataConfiguration config = input.toEntity(SecurityUtils.getCurrentActorUserId(),
					Instant.now());
			Long id = expireBiz.saveConfiguration(config);
			return success(requireNonNullObject(expireBiz.configurationForUser(config.getUserId(),
					ExpireUserDataConfiguration.class, id), id));
		}
		return error();
	}

	// @formatter:off
	@Tag(name = EXPIRE_TAG)
	@Operation(operationId = "datumExpirePolicyDelete",
			summary = "Delete a datum expire policy",
			description = """
					Delete a datum expire policy. No datum are deleted. A policy that does not exist is
					ignored."""
					+ " " + UserApiDocs.SAVED_TOKEN_NOTE,
			externalDocs = @ExternalDocumentation(description = "Delete expire data configuration",
					url = UserApiDocs.DATUM_EXPIRE_API_URL + "#delete-expire-data-configuration"))
	@ApiResponse(responseCode = "200", description = "The policy, if it existed, was deleted.",
			content = @Content(schema = @Schema(implementation = ResultResponse.class),
					examples = @ExampleObject(name = "success", summary = "Success",
							value = ApiExamples.SUCCESS)))
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = "/configs/data/{id}", method = RequestMethod.DELETE)
	public Result<Void> deleteDataConfiguration(
			@Parameter(description = "The ID of the policy to delete.",
					example = ExpireApiDocs.POLICY_ID_EXAMPLE) @PathVariable Long id) {
		if ( expireBiz != null ) {
			Long userId = SecurityUtils.getCurrentActorUserId();
			ExpireUserDataConfiguration config = expireBiz.configurationForUser(userId,
					ExpireUserDataConfiguration.class, id);
			if ( config != null ) {
				expireBiz.deleteConfiguration(config);
			}
		}
		return success();
	}

	// @formatter:off
	@Tag(name = EXPIRE_TAG)
	@Operation(operationId = "datumExpirePolicyPreview",
			summary = "Preview a datum expire policy",
			description = """
					Count the datum that would be deleted if a policy were applied now, active or not. Nothing
					is deleted. The counts of aggregates larger than the policy's `aggregationKey` are left
					out, as those are kept. The limits of the token the policy was last saved with apply here
					too.

					""" + ExpireApiDocs.UNKNOWN_POLICY_NOTE + " " + ExpireApiDocs.SLOW_COUNT_NOTE,
			externalDocs = @ExternalDocumentation(description = "Preview expire data",
					url = UserApiDocs.DATUM_EXPIRE_API_URL + "#preview-expire-data"))
	@ApiResponse(responseCode = "200", description = "The counts.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "counts",
							summary = "A policy that deletes datum and hours",
							value = ExpireApiExamples.POLICY_COUNTS)))
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = "/configs/data/{id}/preview", method = RequestMethod.GET)
	public Result<DatumRecordCounts> previewDataConfiguration(
			@Parameter(description = "The ID of the policy to preview.",
					example = ExpireApiDocs.POLICY_ID_EXAMPLE) @PathVariable Long id) {
		DatumRecordCounts counts = null;
		if ( expireBiz != null ) {
			Long userId = SecurityUtils.getCurrentActorUserId();
			ExpireUserDataConfiguration config = requireNonNullObject(
					expireBiz.configurationForUser(userId, ExpireUserDataConfiguration.class, id), id);
			counts = expireBiz.countExpiredDataForConfiguration(config);
		}
		return success(counts);
	}

	// @formatter:off
	@Tag(name = DELETE_TAG, description = """
			Methods to delete some of the node datum of an account, once: those of a date range, with a
			job that runs in the background, or a few specific datum, right away. Use a datum expire
			policy to delete datum continuously, as they reach an age.""",
			externalDocs = @ExternalDocumentation(description = "SolarUser Datum Expire API",
					url = UserApiDocs.DATUM_EXPIRE_API_URL))
	@Operation(operationId = "datumDeletePreview",
			summary = "Preview a datum delete",
			description = """
					Count the datum that a datum delete with the same criteria would delete. Nothing is
					deleted.

					""" + ExpireApiDocs.DELETE_CRITERIA_NOTE + """


					The counts include the aggregates of datum streams that have no datum left in the date
					range, which a datum delete would keep.""" + " " + ExpireApiDocs.SLOW_COUNT_NOTE,
			externalDocs = @ExternalDocumentation(description = "Delete datum preview",
					url = UserApiDocs.DATUM_EXPIRE_API_URL + "#delete-datum-preview"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
			content = @Content(mediaType = MediaType.APPLICATION_FORM_URLENCODED_VALUE,
					schema = @Schema(implementation = DatumDeleteFormParameters.class),
					examples = @ExampleObject(name = "month", summary = "Two sources, for one month",
							value = ExpireApiExamples.DELETE_INPUT)))
	@ApiResponse(responseCode = "200", description = "The counts.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "counts", summary = "Datum counts",
							value = ExpireApiExamples.DELETE_COUNTS)))
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = "/datum-delete", method = RequestMethod.POST)
	public Result<DatumRecordCounts> previewDataDelete(
			@Parameter(hidden = true) DatumFilterCommand filter) {
		DatumRecordCounts counts = null;
		if ( datumDeleteBiz != null ) {
			Long userId = SecurityUtils.getCurrentActorUserId();
			filter.setUserId(userId);
			counts = datumDeleteBiz.countDatumRecords(filter);
		}
		return success(counts);
	}

	// @formatter:off
	@Tag(name = DELETE_TAG)
	@Operation(operationId = "datumDeleteSubmit",
			summary = "Delete datum",
			description = """
					Submit a job that deletes the node datum in a date range. The response is the new job,
					which is `Queued` and runs some time later. Use the view datum delete job method, with the
					job's `id`, to find out when it is done. The job also adds
					[user events](""" + UserApiDocs.DATUM_EXPIRE_API_URL + """
					#datum-delete-user-application-events) with the tags `datum` and `delete`.

					**Deleted datum cannot be restored.** Use the preview method first, with the same criteria,
					to see how many datum would be deleted.

					""" + ExpireApiDocs.DELETE_CRITERIA_NOTE + """


					""" + ExpireApiDocs.DELETE_AGGREGATES_NOTE,
			externalDocs = @ExternalDocumentation(description = "Delete datum",
					url = UserApiDocs.DATUM_EXPIRE_API_URL + "#delete-datum"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
			content = @Content(mediaType = MediaType.APPLICATION_FORM_URLENCODED_VALUE,
					schema = @Schema(implementation = DatumDeleteFormParameters.class)))
	@ApiResponse(responseCode = "200", description = "The new job.", content = {
					@Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = DatumDeleteJobResultResponse.class),
							examples = @ExampleObject(name = "job", summary = "A job that has not started",
							value = ExpireApiExamples.JOB)),
					@Content(mediaType = MediaType.APPLICATION_CBOR_VALUE,
							schema = @Schema(implementation = DatumDeleteJobResultResponse.class)) })
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = "/datum-delete/confirm", method = RequestMethod.POST)
	public Result<DatumDeleteJobInfo> confirmDataDelete(
			@Parameter(hidden = true) DatumFilterCommand filter) {
		DatumDeleteJobInfo result = null;
		if ( datumDeleteBiz != null ) {
			Long userId = SecurityUtils.getCurrentActorUserId();
			filter.setUserId(userId);
			result = datumDeleteBiz.submitDatumDeleteRequest(filter);
		}
		return success(result);
	}

	// @formatter:off
	@Tag(name = DELETE_TAG)
	@Operation(operationId = "datumDeleteJobList",
			summary = "List datum delete jobs",
			description = "List the datum delete jobs of the account, the newest first. "
					+ ExpireApiDocs.JOB_RETENTION_NOTE,
			externalDocs = @ExternalDocumentation(description = "Delete datum jobs list",
					url = UserApiDocs.DATUM_EXPIRE_API_URL + "#delete-datum-jobs-list"))
	@ApiResponse(responseCode = "200", description = "The jobs.", content = {
					@Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = DatumDeleteJobListResultResponse.class),
							examples = @ExampleObject(name = "list", summary = "Datum delete jobs",
							value = ExpireApiExamples.JOB_LIST)),
					@Content(mediaType = MediaType.APPLICATION_CBOR_VALUE,
							schema = @Schema(implementation = DatumDeleteJobListResultResponse.class)) })
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = "/datum-delete/jobs", method = RequestMethod.GET)
	public Result<Collection<DatumDeleteJobInfo>> jobsForUser(@Parameter(description = "A list of job "
			+ ExpireApiDocs.JOB_STATE_LINK + "s to match. All the jobs are listed if left out. "
			+ ApiDocs.LIST_FORMS) @RequestParam(value = "states",
					required = false) DatumDeleteJobState[] states) {
		Collection<DatumDeleteJobInfo> result = null;
		if ( datumDeleteBiz != null ) {
			Set<DatumDeleteJobState> stateFilter = null;
			if ( states != null && states.length > 0 ) {
				stateFilter = new HashSet<>(states.length);
				Collections.addAll(stateFilter, states);
				stateFilter = EnumSet.copyOf(stateFilter);
			}
			Long userId = SecurityUtils.getCurrentActorUserId();
			result = datumDeleteBiz.datumDeleteJobsForUser(userId, stateFilter);
		}
		return success(result);
	}

	// @formatter:off
	@Tag(name = DELETE_TAG)
	@Operation(operationId = "datumDeleteJobView",
			summary = "View a datum delete job",
			description = """
					View one datum delete job, to follow its progress. A job that does not exist, or belongs to
					another account, gets a `403` response.""" + " " + ExpireApiDocs.JOB_RETENTION_NOTE,
			externalDocs = @ExternalDocumentation(description = "Delete datum job view",
					url = UserApiDocs.DATUM_EXPIRE_API_URL + "#delete-datum-job-view"))
	@ApiResponse(responseCode = "200", description = "The job.", content = {
					@Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = DatumDeleteJobResultResponse.class),
							examples = {
							@ExampleObject(name = "queued", summary = "A job that has not started",
							value = ExpireApiExamples.JOB),
							@ExampleObject(name = "completed", summary = "A job that completed",
							value = ExpireApiExamples.COMPLETED_JOB) }),
					@Content(mediaType = MediaType.APPLICATION_CBOR_VALUE,
							schema = @Schema(implementation = DatumDeleteJobResultResponse.class)) })
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = "/datum-delete/jobs/{id}", method = RequestMethod.GET)
	public Result<DatumDeleteJobInfo> jobStatus(@Parameter(description = "The ID of the job to view.",
			schema = @Schema(type = "string", format = "uuid"),
			example = ExpireApiDocs.JOB_ID_EXAMPLE) @PathVariable String id) {
		DatumDeleteJobInfo result = null;
		if ( datumDeleteBiz != null ) {
			Long userId = SecurityUtils.getCurrentActorUserId();
			result = requireNonNullObject(datumDeleteBiz.datumDeleteJobForUser(userId, id), id);
		}
		return success(result);
	}

	/**
	 * Delete datum matching a set of IDs.
	 *
	 * @param ids
	 *        the IDs to match
	 * @return the IDds of the datum that were deleted
	 */
	// @formatter:off
	@Tag(name = DELETE_TAG)
	@Operation(operationId = "datumDeleteByIds",
			summary = "Delete datum by ID",
			description = """
					Delete up to **100** specific node datum, right away. Each is identified by its exact
					`timestamp`, with either the ID of its datum stream or both its node and source IDs.
					Location datum cannot be deleted: a request with the `kind` of a location gets a `422`
					response.

					The response has the identifiers of the datum that were deleted, always with the node,
					source, and stream IDs. An identifier that matches no datum of the account is left out, and
					so is one that does not have enough properties. **Deleted datum cannot be restored.** Their
					aggregates are computed again soon afterwards.""",
			externalDocs = @ExternalDocumentation(description = "Delete datum by ID",
					url = UserApiDocs.DATUM_EXPIRE_API_URL + "#delete-datum-by-id"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					array = @ArraySchema(schema = @Schema(implementation = DatumIdInput.class),
							maxItems = 100),
					examples = {
							@ExampleObject(name = "source", summary = "By node and source ID",
							value = ExpireApiExamples.IDS_INPUT),
							@ExampleObject(name = "stream", summary = "By stream ID",
							value = ExpireApiExamples.STREAM_IDS_INPUT) }))
	@ApiResponse(responseCode = "200", description = "The identifiers of the datum that were deleted.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "ids", summary = "Deleted datum",
							value = ExpireApiExamples.DELETED_IDS)))
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = "/datum-delete/ids", method = RequestMethod.POST)
	public Result<Set<ObjectDatumId>> deleteForIds(@RequestBody List<@NotNull @Valid DatumIdInput> ids) {
		Set<ObjectDatumId> result = null;
		if ( datumDeleteBiz != null ) {
			Long userId = SecurityUtils.getCurrentActorUserId();
			result = datumDeleteBiz.deleteDatum(userId, ids.stream().map(DatumIdInput::toDatumId)
					.collect(Collectors.toCollection(LinkedHashSet::new)));
		}
		return success(result);
	}

}
