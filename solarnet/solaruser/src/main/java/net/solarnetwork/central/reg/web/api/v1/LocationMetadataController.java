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

package net.solarnetwork.central.reg.web.api.v1;

import static net.solarnetwork.central.domain.EntityConstants.SOURCE_ID_MAX_LENGTH;
import static net.solarnetwork.central.security.SecurityUtils.getCurrentActorUserId;
import static net.solarnetwork.domain.Result.success;
import static net.solarnetwork.util.ObjectUtils.requireNonNullArgument;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Controller;
import org.springframework.validation.Validator;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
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
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import net.solarnetwork.central.common.dao.BasicLocationRequestCriteria;
import net.solarnetwork.central.datum.biz.DatumMetadataBiz;
import net.solarnetwork.central.datum.domain.DatumFilterCommand;
import net.solarnetwork.central.datum.domain.GeneralLocationDatumMetadataFilterMatch;
import net.solarnetwork.central.datum.domain.LocationSourcePK;
import net.solarnetwork.central.domain.LocationRequest;
import net.solarnetwork.central.domain.LocationRequestInfo;
import net.solarnetwork.central.domain.SolarLocation;
import net.solarnetwork.central.reg.web.domain.LocationRequestInfoValidator;
import net.solarnetwork.central.reg.web.domain.UserApiDocs;
import net.solarnetwork.central.reg.web.domain.location.LocationRequestApiExamples;
import net.solarnetwork.central.reg.web.domain.location.LocationRequestFindParameters;
import net.solarnetwork.central.web.GlobalExceptionRestController;
import net.solarnetwork.central.web.domain.ApiDocs;
import net.solarnetwork.central.web.domain.ApiExamples;
import net.solarnetwork.central.web.domain.LocationMetadataSearchParameters;
import net.solarnetwork.central.web.domain.LocationMetadataSortParameters;
import net.solarnetwork.central.web.domain.ResultResponse;
import net.solarnetwork.dao.FilterResults;
import net.solarnetwork.domain.Result;
import net.solarnetwork.domain.datum.GeneralDatumMetadata;

/**
 * Controller for location metadata and location request actions.
 *
 * <p>
 * Location metadata can be read without a token, so the methods that read it
 * are mapped to public paths as well as secure ones. The methods that write it,
 * and the location request methods, are mapped to secure paths only.
 * </p>
 *
 * <p>
 * The methods that write location metadata are for SolarNetwork administrators
 * only, so they are left out of the API documentation.
 * </p>
 *
 * @author matt
 * @version 2.3
 */
@Controller("v1LocationMetadataController")
@RequestMapping("/api/v1")
@GlobalExceptionRestController
public class LocationMetadataController {

	/** The public path of location metadata, for reading. */
	private static final String PUB_PATH = "/pub/location/meta";

	/** The secure path of location metadata, the only path for writing. */
	private static final String SEC_PATH = "/sec/location/meta";

	/** The path of location requests. */
	private static final String REQUEST_PATH = SEC_PATH + "/request";

	/** The API documentation tag of the location metadata methods. */
	private static final String META_TAG = "location-meta";

	/** The API documentation tag of the location request methods. */
	private static final String REQUEST_TAG = "location-request";

	private final DatumMetadataBiz datumMetadataBiz;
	private final Validator locationRequestInfoValidator;

	/**
	 * Constructor.
	 *
	 * @param datumMetadataBiz
	 *        the DatumMetadataBiz to use
	 * @param locationRequestInfoValidator
	 *        the validator of location request information
	 */
	@Autowired
	public LocationMetadataController(DatumMetadataBiz datumMetadataBiz,
			@Qualifier(LocationRequestInfoValidator.LOCATION_REQUEST_INFO) Validator locationRequestInfoValidator) {
		super();
		this.datumMetadataBiz = requireNonNullArgument(datumMetadataBiz, "datumMetadataBiz");
		this.locationRequestInfoValidator = requireNonNullArgument(locationRequestInfoValidator,
				"locationRequestInfoValidator");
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
	@Tag(name = META_TAG, description = """
			Methods to query location datum metadata: metadata associated with a specific source ID
			of a specific location ID.""",
			externalDocs = @ExternalDocumentation(description = "Metadata",
					url = ApiDocs.SOLARNET_GLOBAL_OBJECTS_URL + "#metadata"))
	@Operation(operationId = "locationDatumMetadataList",
			summary = "Find location datum metadata",
			description = """
					Find location datum metadata, with the details of each location, by location,
					source, tags, or text. Location datum metadata is used for things like identifying
					locations with weather data. Multiple parameters are logically `AND`-ed together.

					At least one `query`, `locationId`, `locationIds`, `sourceId`, `sourceIds`, or
					`location.*` parameter is required, otherwise a `422` response is returned. `tags`
					alone are not enough: they are applied only along with one of those parameters.

					The results are paged, returning at most 1,000 results, also when `max` is not
					given. They are sorted by location ID then source ID unless sort parameters are
					given.""",
			externalDocs = @ExternalDocumentation(description = "Find location datum metadata",
					url = UserApiDocs.QUERY_API_URL + "#find-location-datum-metadata"),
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
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "query",
					summary = "Location datum metadata found by a query",
					value = ApiExamples.LOCATION_METADATA_QUERY)))
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = { PUB_PATH, PUB_PATH + "/", PUB_PATH + "/query", SEC_PATH, SEC_PATH + "/",
			SEC_PATH + "/query" }, method = RequestMethod.GET)
	public Result<FilterResults<GeneralLocationDatumMetadataFilterMatch, LocationSourcePK>> findGeneralLocations(
			@RequestParam(value = "query", required = false) @Nullable String query,
			DatumFilterCommand criteria) {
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
		return success(datumMetadataBiz.findGeneralLocationDatumMetadata(c,
				criteria.getSortDescriptors(), criteria.getOffset(), criteria.getMax()));
	}

	/**
	 * Find all metadata for a location ID, or for one of its source IDs.
	 *
	 * @param locationId
	 *        the location ID
	 * @param sourceId
	 *        the optional source ID
	 * @param criteria
	 *        any sort or limit criteria
	 * @return the results
	 */
	// @formatter:off
	@Tag(name = META_TAG)
	@Operation(operationId = "locationDatumMetadataListForLocation",
			summary = "List location datum metadata",
			description = """
					List the metadata of all the datum sources of a location, or of one source when
					`sourceId` is given.""",
			externalDocs = @ExternalDocumentation(description = "List location datum metadata",
					url = UserApiDocs.QUERY_API_URL + "#list-location-datum-metadata"),
			parameters = {
					@Parameter(name = "locationId", in = ParameterIn.PATH,
							description = "The location ID to get metadata for.", example = "1"),
					@Parameter(name = "sourceId", in = ParameterIn.QUERY, required = false,
							description = "An optional source ID to get the metadata for.",
							example = "/weather/1"),
					@Parameter(name = "criteria", description = "The sort criteria.",
							schema = @Schema(implementation = LocationMetadataSortParameters.class),
							style = ParameterStyle.FORM, explode = Explode.TRUE) })
	@ApiResponse(responseCode = "200", description = "The matching metadata.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "list",
					summary = "Location datum metadata",
					value = ApiExamples.LOCATION_METADATA)))
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = { PUB_PATH + "/{locationId}", SEC_PATH + "/{locationId}" },
			method = RequestMethod.GET)
	public Result<FilterResults<GeneralLocationDatumMetadataFilterMatch, LocationSourcePK>> findMetadataForLocation(
			@PathVariable Long locationId,
			@RequestParam(name = "sourceId", required = false) @Nullable String sourceId,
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
	@Tag(name = META_TAG)
	@Operation(operationId = "datumMetadataListForLocationSource",
			deprecated = true,
			summary = "Get location datum metadata",
			description = """
					Get the metadata of a location datum source.

					**Deprecated:** a source ID that contains `/` characters cannot be used in a URL
					path. Use the list location datum metadata method with a `sourceId` query parameter
					instead, for example `/location/meta/123?sourceId=/weather/1`.""",
			externalDocs = @ExternalDocumentation(description = "Get location datum metadata",
					url = UserApiDocs.QUERY_API_URL + "#get-location-datum-metadata"),
			parameters = {
					@Parameter(name = "locationId", in = ParameterIn.PATH,
							description = "The location ID to get metadata for.", example = "1"),
					@Parameter(name = "sourceId", in = ParameterIn.PATH,
							description = "The source ID to get metadata for.", example = "weather"),
					@Parameter(name = "criteria", description = "The sort criteria.",
							schema = @Schema(implementation = LocationMetadataSortParameters.class),
							style = ParameterStyle.FORM, explode = Explode.TRUE) })
	@ApiResponse(responseCode = "200", description = "The matching metadata.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "source",
					summary = "Location datum metadata for one source",
					value = ApiExamples.LOCATION_METADATA)))
	// @formatter:on
	@Deprecated
	@ResponseBody
	@RequestMapping(
			value = { PUB_PATH + "/{locationId}/{sourceId}", SEC_PATH + "/{locationId}/{sourceId}" },
			method = RequestMethod.GET)
	public Result<FilterResults<GeneralLocationDatumMetadataFilterMatch, LocationSourcePK>> findMetadata(
			@PathVariable Long locationId, @PathVariable String sourceId, DatumFilterCommand criteria) {
		return success(findForLocationAndSource(locationId, sourceId, criteria));
	}

	private FilterResults<GeneralLocationDatumMetadataFilterMatch, LocationSourcePK> findForLocationAndSource(
			Long locationId, @Nullable String sourceId, DatumFilterCommand criteria) {
		final var filter = new DatumFilterCommand();
		filter.setLocationId(locationId);
		filter.setSourceId(sourceId);
		return datumMetadataBiz.findGeneralLocationDatumMetadata(filter, criteria.getSortDescriptors(),
				criteria.getOffset(), criteria.getMax());
	}

	/**
	 * Add metadata to a source. The metadata is merged: values replace existing
	 * values with the same key, and tags are added.
	 *
	 * @param locationId
	 *        the location ID
	 * @param sourceId
	 *        the source ID
	 * @param meta
	 *        the metadata to merge
	 * @return the results
	 */
	@Operation(hidden = true)
	@ResponseBody
	@RequestMapping(value = SEC_PATH + "/{locationId}/{sourceId}", method = RequestMethod.POST)
	public Result<Object> addMetadata(@PathVariable Long locationId,
			@PathVariable @NotBlank @Size(max = SOURCE_ID_MAX_LENGTH) String sourceId,
			@RequestBody GeneralDatumMetadata meta) {
		datumMetadataBiz.addGeneralLocationDatumMetadata(locationId, sourceId, meta);
		return success();
	}

	@Operation(hidden = true)
	@ResponseBody
	@RequestMapping(value = SEC_PATH + "/{locationId}", method = RequestMethod.POST)
	public Result<Object> addMetadataAlt(@PathVariable Long locationId,
			@RequestParam("sourceId") @NotBlank @Size(max = SOURCE_ID_MAX_LENGTH) String sourceId,
			@RequestBody GeneralDatumMetadata meta) {
		return addMetadata(locationId, sourceId, meta);
	}

	/**
	 * Completely replace the metadata for a given source ID, or create it if it
	 * doesn't already exist.
	 *
	 * @param locationId
	 *        the location ID
	 * @param sourceId
	 *        the source ID
	 * @param meta
	 *        the metadata to store
	 * @return the results
	 */
	@Operation(hidden = true)
	@ResponseBody
	@RequestMapping(value = SEC_PATH + "/{locationId}/{sourceId}", method = RequestMethod.PUT)
	public Result<Object> replaceMetadata(@PathVariable Long locationId,
			@PathVariable @NotBlank @Size(max = SOURCE_ID_MAX_LENGTH) String sourceId,
			@RequestBody GeneralDatumMetadata meta) {
		datumMetadataBiz.storeGeneralLocationDatumMetadata(locationId, sourceId, meta);
		return success();
	}

	@Operation(hidden = true)
	@ResponseBody
	@RequestMapping(value = SEC_PATH + "/{locationId}", method = RequestMethod.PUT)
	public Result<Object> replaceMetadataAlt(@PathVariable Long locationId,
			@RequestParam("sourceId") @NotBlank @Size(max = SOURCE_ID_MAX_LENGTH) String sourceId,
			@RequestBody GeneralDatumMetadata meta) {
		return replaceMetadata(locationId, sourceId, meta);
	}

	/**
	 * Completely remove the metadata for a given source ID.
	 *
	 * @param locationId
	 *        the location ID
	 * @param sourceId
	 *        the source ID
	 * @return the results
	 */
	@Operation(hidden = true)
	@ResponseBody
	@RequestMapping(value = SEC_PATH + "/{locationId}/{sourceId}", method = RequestMethod.DELETE)
	public Result<Object> deleteMetadata(@PathVariable Long locationId,
			@PathVariable @NotBlank @Size(max = SOURCE_ID_MAX_LENGTH) String sourceId) {
		datumMetadataBiz.removeGeneralLocationDatumMetadata(locationId, sourceId);
		return success();
	}

	@Operation(hidden = true)
	@ResponseBody
	@RequestMapping(value = SEC_PATH + "/{locationId}", method = RequestMethod.DELETE)
	public Result<Object> deleteMetadataAlt(@PathVariable Long locationId,
			@RequestParam("sourceId") @NotBlank @Size(max = SOURCE_ID_MAX_LENGTH) String sourceId) {
		return deleteMetadata(locationId, sourceId);
	}

	/**
	 * List location requests matching a search filter.
	 *
	 * @param filter
	 *        the search filter
	 * @return the matching results
	 */
	// @formatter:off
	@Tag(name = REQUEST_TAG, description = """
			Methods to request new location datum sources, used for things like weather and market
			price datum streams, and to follow the status of those requests. SolarNetwork
			administrators create the sources.""",
			externalDocs = @ExternalDocumentation(description = "SolarUser Location Request API",
					url = UserApiDocs.LOCATION_REQUEST_API_URL))
	@Operation(operationId = "locationRequestList",
			summary = "List location requests",
			description = """
					List the account's location requests, sorted by ID. All the matching requests are
					returned: the results are not paged.""",
			externalDocs = @ExternalDocumentation(description = "Location request list",
					url = UserApiDocs.LOCATION_REQUEST_API_URL + "#location-request-list"),
			parameters = @Parameter(name = "filter", description = "The search criteria.",
					schema = @Schema(implementation = LocationRequestFindParameters.class),
					style = ParameterStyle.FORM, explode = Explode.TRUE))
	@ApiResponse(responseCode = "200", description = "The matching location requests.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "list", summary = "Location requests",
					value = LocationRequestApiExamples.LOCATION_REQUEST_LIST)))
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = REQUEST_PATH, method = RequestMethod.GET)
	public Result<FilterResults<LocationRequest, Long>> findLocationRequests(
			BasicLocationRequestCriteria filter) {
		return success(datumMetadataBiz.findLocationRequests(getCurrentActorUserId(), filter, null, null,
				null));
	}

	@InitBinder(value = LocationRequestInfoValidator.LOCATION_REQUEST_INFO)
	public void initLocationRequestInfoBinder(WebDataBinder binder) {
		binder.setValidator(locationRequestInfoValidator);
	}

	/**
	 * Submit a location request.
	 *
	 * @param locationRequestInfo
	 *        the info to submit
	 * @return the submitted request
	 */
	// @formatter:off
	@Tag(name = REQUEST_TAG)
	@Operation(operationId = "locationRequestAdd",
			summary = "Submit a location request",
			description = """
					Request a new location datum source. SolarNetwork administrators are notified, and
					update the request's status once they have processed it. The location's values are
					trimmed, and its country code is saved in upper case.""",
			externalDocs = @ExternalDocumentation(description = "Location request add",
					url = UserApiDocs.LOCATION_REQUEST_API_URL + "#location-request-add"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					examples = @ExampleObject(name = "weather", summary = "Weather source",
							value = LocationRequestApiExamples.LOCATION_REQUEST_INPUT)))
	@ApiResponse(responseCode = "200", description = "The submitted location request.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "request", summary = "Location request",
					value = LocationRequestApiExamples.LOCATION_REQUEST)))
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = REQUEST_PATH, method = RequestMethod.POST)
	public Result<LocationRequest> submitLocationRequest(
			@RequestBody @Valid LocationRequestInfo locationRequestInfo) {
		return success(
				datumMetadataBiz.submitLocationRequest(getCurrentActorUserId(), locationRequestInfo));
	}

	/**
	 * View a specific location request.
	 *
	 * @param id
	 *        the ID of the request to view
	 * @return the request
	 */
	// @formatter:off
	@Tag(name = REQUEST_TAG)
	@Operation(operationId = "locationRequestView",
			summary = "View a location request",
			description = """
					View one of the account's location requests. An unknown request, or one of another
					account, gets a `403` response.""",
			externalDocs = @ExternalDocumentation(description = "Location request view",
					url = UserApiDocs.LOCATION_REQUEST_API_URL + "#location-request-view"),
			parameters = @Parameter(name = "id", in = ParameterIn.PATH,
					description = "The ID of the request.", example = "1"))
	@ApiResponse(responseCode = "200", description = "The location request.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "request", summary = "Location request",
					value = LocationRequestApiExamples.LOCATION_REQUEST)))
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = REQUEST_PATH + "/{id}", method = RequestMethod.GET)
	public Result<LocationRequest> getLocationRequest(@PathVariable Long id) {
		return success(datumMetadataBiz.getLocationRequest(getCurrentActorUserId(), id));
	}

	/**
	 * Update a specific location request.
	 *
	 * @param id
	 *        the ID of the request to update
	 * @param locationRequestInfo
	 *        the info to save
	 * @return the updated request
	 */
	// @formatter:off
	@Tag(name = REQUEST_TAG)
	@Operation(operationId = "locationRequestUpdate",
			summary = "Update a location request",
			description = """
					Replace the details of one of the account's location requests. Only a request with
					the `Submitted` status can be updated: any other gets a `422` response. An unknown
					request, or one of another account, gets a `403` response.""",
			externalDocs = @ExternalDocumentation(description = "Location request update",
					url = UserApiDocs.LOCATION_REQUEST_API_URL + "#location-request-update"),
			parameters = @Parameter(name = "id", in = ParameterIn.PATH,
					description = "The ID of the request.", example = "1"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					examples = @ExampleObject(name = "weather", summary = "Weather source",
							value = LocationRequestApiExamples.LOCATION_REQUEST_INPUT)))
	@ApiResponse(responseCode = "200", description = "The updated location request.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "request", summary = "Location request",
					value = LocationRequestApiExamples.LOCATION_REQUEST)))
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = REQUEST_PATH + "/{id}", method = RequestMethod.POST)
	public Result<LocationRequest> updateLocationRequest(@PathVariable Long id,
			@RequestBody @Valid LocationRequestInfo locationRequestInfo) {
		return success(datumMetadataBiz.updateLocationRequest(getCurrentActorUserId(), id,
				locationRequestInfo));
	}

	/**
	 * Delete a specific location request.
	 *
	 * @param id
	 *        the ID of the request to delete
	 * @return an empty result
	 */
	// @formatter:off
	@Tag(name = REQUEST_TAG)
	@Operation(operationId = "locationRequestDelete",
			summary = "Delete a location request",
			description = """
					Delete one of the account's location requests. Only a request with the `Submitted`
					status can be deleted: any other gets a `422` response. An unknown request, or one
					of another account, gets a `403` response.""",
			externalDocs = @ExternalDocumentation(description = "Location request delete",
					url = UserApiDocs.LOCATION_REQUEST_API_URL + "#location-request-delete"),
			parameters = @Parameter(name = "id", in = ParameterIn.PATH,
					description = "The ID of the request.", example = "1"))
	@ApiResponse(responseCode = "200", description = "The location request was deleted.",
			content = @Content(schema = @Schema(implementation = ResultResponse.class),
					examples = @ExampleObject(name = "success", summary = "Success",
							value = ApiExamples.SUCCESS)))
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = REQUEST_PATH + "/{id}", method = RequestMethod.DELETE)
	public Result<LocationRequest> deleteLocationRequest(@PathVariable Long id) {
		datumMetadataBiz.removeLocationRequest(getCurrentActorUserId(), id);
		return success();
	}

}
