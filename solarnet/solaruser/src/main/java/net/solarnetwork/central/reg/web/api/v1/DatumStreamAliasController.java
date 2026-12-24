/* ==================================================================
 * DatumStreamAliasController.java - 1/04/2026 6:20:46 am
 *
 * Copyright 2026 SolarNetwork.net Dev Team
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

import static net.solarnetwork.central.domain.EntityConstants.UNASSIGNED_LONG_ID;
import static net.solarnetwork.central.domain.EntityConstants.UNASSIGNED_UUID_ID;
import static net.solarnetwork.central.security.SecurityUtils.getCurrentActorUserId;
import static net.solarnetwork.central.web.SwaggerUtils.RESPONSE_MEDIA_TYPES_EXTENSION;
import static net.solarnetwork.central.web.WebUtils.TEXT_CSV_MEDIA_TYPE_VALUE;
import static net.solarnetwork.central.web.WebUtils.uriWithoutHost;
import static net.solarnetwork.domain.Result.success;
import static net.solarnetwork.util.ArrayUtils.isOnlyNull;
import static net.solarnetwork.util.ObjectUtils.requireNonNullArgument;
import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.fromMethodCall;
import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.on;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindException;
import org.springframework.validation.Errors;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import io.swagger.v3.oas.annotations.ExternalDocumentation;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.Explode;
import io.swagger.v3.oas.annotations.enums.ParameterStyle;
import io.swagger.v3.oas.annotations.extensions.Extension;
import io.swagger.v3.oas.annotations.extensions.ExtensionProperty;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import net.solarnetwork.central.ValidationException;
import net.solarnetwork.central.datum.v2.dao.BasicDatumCriteria;
import net.solarnetwork.central.datum.v2.dao.BasicObjectDatumStreamAliasGrantFilter;
import net.solarnetwork.central.datum.v2.domain.ObjectDatumStreamAliasEntity;
import net.solarnetwork.central.datum.v2.domain.ObjectDatumStreamAliasGrantEntity;
import net.solarnetwork.central.datum.v2.domain.ObjectDatumStreamAliasGrantStream;
import net.solarnetwork.central.datum.v2.domain.ObjectDatumStreamAliasMatchType;
import net.solarnetwork.central.domain.UserLongCompositePK;
import net.solarnetwork.central.domain.UserLongStringCompositePK;
import net.solarnetwork.central.reg.web.domain.UserApiDocs;
import net.solarnetwork.central.reg.web.domain.stream.DatumStreamAliasCriteriaParameters;
import net.solarnetwork.central.reg.web.domain.stream.DatumStreamAliasFindParameters;
import net.solarnetwork.central.reg.web.domain.stream.DatumStreamAliasGrantFindParameters;
import net.solarnetwork.central.reg.web.domain.stream.DatumStreamAliasGrantReceivedFindParameters;
import net.solarnetwork.central.reg.web.domain.stream.DatumStreamApiExamples;
import net.solarnetwork.central.user.datum.stream.biz.UserDatumStreamAliasBiz;
import net.solarnetwork.central.user.datum.stream.domain.ObjectDatumStreamAliasEntityInput;
import net.solarnetwork.central.user.datum.stream.domain.ObjectDatumStreamAliasGrantEntityInput;
import net.solarnetwork.central.web.GlobalExceptionRestController;
import net.solarnetwork.central.web.domain.ApiDocs;
import net.solarnetwork.central.web.domain.ApiExamples;
import net.solarnetwork.central.web.domain.ResultResponse;
import net.solarnetwork.dao.FilterResults;
import net.solarnetwork.domain.Result;

/**
 * Controller for managing datum stream aliases.
 *
 * @author matt
 * @version 1.3
 */
@GlobalExceptionRestController
@RestController("v1DatumStreamAliasController")
@RequestMapping(value = "/api/v1/sec/datum/stream/alias")
// @formatter:off
@Tag(name = "datum-stream-alias", description = """
		Methods to manage datum stream aliases: extra node and source IDs that refer to the datum
		stream of another node and source ID.

		A _grant_ allows another account to create aliases of some of the account's streams, on its
		own nodes. The other account then queries the streams through its aliases, and pays for those
		queries. Grants are checked each time an alias is used, so an alias stops resolving when the
		grant it depends on is disabled, deleted, or changed to exclude the stream.""",
		externalDocs = @ExternalDocumentation(description = "Datum stream alias guide",
				url = ApiDocs.SOLARNET_GLOBAL_OBJECTS_URL + "#datum-stream-alias"))
// @formatter:on
public class DatumStreamAliasController {

	/** A note on the tokens that can use grants, in Markdown. */
	private static final String GRANT_TOKEN_NOTE = "\n\nA token with a " + ApiDocs.SECURITY_POLICY_LINK
			+ " that has more than `notAfter` and `refreshAllowed` gets a `403` response.";

	private static final String ALIAS_ID_EXAMPLE = "949e2fc5-38b9-4e9b-9486-abe369da0eff";

	private final UserDatumStreamAliasBiz userDatumStreamAliasBiz;

	/**
	 * Constructor.
	 *
	 * @param userDatumStreamAliasBiz
	 *        the stream metadata biz to use
	 * @throws IllegalArgumentException
	 *         if any argument is {@code null}
	 */
	public DatumStreamAliasController(UserDatumStreamAliasBiz userDatumStreamAliasBiz) {
		super();
		this.userDatumStreamAliasBiz = requireNonNullArgument(userDatumStreamAliasBiz,
				"userDatumStreamAliasBiz");
	}

	/**
	 * List the datum stream aliases of the current user.
	 *
	 * @param filter
	 *        the search criteria
	 * @return the matching aliases
	 */
	// @formatter:off
	@Operation(operationId = "datumStreamAliasList",
			extensions = @Extension(properties = @ExtensionProperty(
					name = RESPONSE_MEDIA_TYPES_EXTENSION, value = TEXT_CSV_MEDIA_TYPE_VALUE)),
			summary = "List datum stream aliases",
			description = """
					List the aliases on the account's nodes that match optional search criteria. All the
					kinds of criteria given must match. The aliases are sorted by the node and source ID of
					the stream they point to, then their own node and source ID.""",
			externalDocs = @ExternalDocumentation(description = "Datum stream alias list",
					url = UserApiDocs.STREAM_ALIAS_API_URL + "#list"),
			parameters = @Parameter(name = "filter", description = "The search criteria.",
					schema = @Schema(implementation = DatumStreamAliasFindParameters.class),
					style = ParameterStyle.FORM, explode = Explode.TRUE))
	@ApiResponse(responseCode = "200", description = "The matching aliases.",
			useReturnTypeSchema = true,
			content = {
					@Content(examples = @ExampleObject(name = "list", summary = "Aliases",
							value = DatumStreamApiExamples.ALIAS_LIST)),
					@Content(mediaType = TEXT_CSV_MEDIA_TYPE_VALUE,
							schema = @Schema(type = "string", description = """
									The aliases as CSV, one row per alias. The `id` column is the same
									as `streamId`."""),
							examples = @ExampleObject(name = "list", summary = "Aliases",
									value = DatumStreamApiExamples.ALIAS_LIST_CSV)) })
	// @formatter:on
	@RequestMapping(value = { "", "/" }, method = RequestMethod.GET)
	public Result<FilterResults<ObjectDatumStreamAliasEntity, UUID>> listAliases(
			BasicDatumCriteria filter) {
		var result = userDatumStreamAliasBiz.listAliases(getCurrentActorUserId(), filter);
		return success(result);
	}

	/**
	 * Create a datum stream alias.
	 *
	 * @param input
	 *        the alias to create
	 * @return the created alias
	 */
	// @formatter:off
	@Operation(operationId = "datumStreamAliasCreate",
			summary = "Create a datum stream alias",
			description = """
					Create an alias of a datum stream. An alias of another account's stream needs a grant from
					that account, and a token without a security policy, or with one that has only
					`notAfter` and `refreshAllowed`.

					The stream must exist, and no stream or other alias can have the node and source ID of the
					alias, or the response is a `422`. A node that is not the account's, or a stream that is
					not granted to it, gets a `403`.""",
			externalDocs = @ExternalDocumentation(description = "Datum stream alias create",
					url = UserApiDocs.STREAM_ALIAS_API_URL + "#create"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					examples = @ExampleObject(name = "alias", summary = "An alias of another node's stream",
							value = DatumStreamApiExamples.ALIAS_INPUT)))
	@ApiResponse(responseCode = "201", description = "The created alias, with its ID.",
			useReturnTypeSchema = true,
			headers = @Header(name = "Location", description = "The path of the created alias.",
					schema = @Schema(type = "string",
							example = "/solaruser/api/v1/sec/datum/stream/alias/949e2fc5-38b9-4e9b-9486-abe369da0eff")),
			content = @Content(examples = @ExampleObject(name = "alias", summary = "Alias",
					value = DatumStreamApiExamples.ALIAS)))
	// @formatter:on
	@RequestMapping(value = { "", "/" }, method = RequestMethod.POST)
	public ResponseEntity<Result<ObjectDatumStreamAliasEntity>> createAlias(
			@Valid @RequestBody ObjectDatumStreamAliasEntityInput input) {
		var result = userDatumStreamAliasBiz.saveAlias(getCurrentActorUserId(), UNASSIGNED_UUID_ID,
				input);
		URI loc = uriWithoutHost(
				fromMethodCall(on(DatumStreamAliasController.class).getAlias(result.id())));
		return ResponseEntity.created(loc).body(success(result));
	}

	/**
	 * Create a set of datum stream aliases.
	 *
	 * @param inputs
	 *        the aliases to create
	 * @return the created aliases, in the order given
	 */
	// @formatter:off
	@Operation(operationId = "datumStreamAliasCreateBulk",
			summary = "Create several datum stream aliases",
			description = """
					Create up to 1,000 aliases at once, for example of the streams that other accounts have
					granted. If any of them is invalid or not allowed then none are created, and the response is
					the one that creating that alias by itself gets.""",
			externalDocs = @ExternalDocumentation(description = "Datum stream alias bulk create",
					url = UserApiDocs.STREAM_ALIAS_API_URL + "#bulk-create"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					examples = @ExampleObject(name = "aliases", summary = "Aliases of two streams of another account",
							value = DatumStreamApiExamples.ALIAS_BULK_INPUT)))
	@ApiResponse(responseCode = "200", description = "The created aliases, with their IDs, in the order given.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "aliases", summary = "Aliases",
					value = DatumStreamApiExamples.ALIAS_BULK)))
	// @formatter:on
	@RequestMapping(value = "/bulk", method = RequestMethod.POST)
	public Result<List<ObjectDatumStreamAliasEntity>> createAliases(
			@RequestBody List<@Valid ObjectDatumStreamAliasEntityInput> inputs) {
		return success(userDatumStreamAliasBiz.saveAliases(getCurrentActorUserId(), inputs));
	}

	/**
	 * Delete the datum stream aliases of the current user that match a filter.
	 *
	 * @param filter
	 *        the search criteria
	 * @return an empty result
	 * @throws ValidationException
	 *         if {@code filter} has no node, source, or stream ID
	 */
	// @formatter:off
	@Operation(operationId = "datumStreamAliasDeleteMatching",
			summary = "Delete matching datum stream aliases",
			description = """
					Delete the aliases on the account's nodes that match search criteria. At least one node,
					source, or stream ID is required, or the response is a `422`. All the kinds of criteria
					given must match. The datum streams they point to are not changed.

					To delete every alias, match all source IDs with `sourceIds=**,/**`.""",
			externalDocs = @ExternalDocumentation(description = "Datum stream alias delete by filter",
					url = UserApiDocs.STREAM_ALIAS_API_URL + "#delete-by-filter"),
			parameters = @Parameter(name = "filter", description = "The search criteria.",
					schema = @Schema(implementation = DatumStreamAliasCriteriaParameters.class),
					style = ParameterStyle.FORM, explode = Explode.TRUE))
	@ApiResponse(responseCode = "200", description = "The matching aliases, if any, were deleted.",
			content = @Content(schema = @Schema(implementation = ResultResponse.class),
					examples = @ExampleObject(name = "success", summary = "Success",
							value = ApiExamples.SUCCESS)))
	// @formatter:on
	@RequestMapping(value = { "", "/" }, method = RequestMethod.DELETE)
	public Result<Void> deleteAliases(BasicDatumCriteria filter) {
		// check here because a security policy can add criteria before the service gets the filter
		if ( isOnlyNull(filter.getNodeIds()) && isOnlyNull(filter.getSourceIds())
				&& isOnlyNull(filter.getStreamIds()) ) {
			final Errors errors = new BindException(filter, "filter");
			errors.reject("error.filter.nodeSourceOrStreamId.required",
					"A node, source, or stream ID is required.");
			throw new ValidationException(errors);
		}
		userDatumStreamAliasBiz.deleteAliases(getCurrentActorUserId(), filter);
		return success();
	}

	/**
	 * Get a datum stream alias.
	 *
	 * @param id
	 *        the ID of the alias to get
	 * @return the alias
	 */
	// @formatter:off
	@Operation(operationId = "datumStreamAliasView",
			summary = "View a datum stream alias",
			description = """
					View an alias. An alias that does not exist, or belongs to another account, gets a `403`
					response.""",
			externalDocs = @ExternalDocumentation(description = "Datum stream alias view",
					url = UserApiDocs.STREAM_ALIAS_API_URL + "#view"))
	@ApiResponse(responseCode = "200", description = "The alias.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "alias", summary = "Alias",
					value = DatumStreamApiExamples.ALIAS)))
	// @formatter:on
	@RequestMapping(value = "/{aliasId}", method = RequestMethod.GET)
	public Result<ObjectDatumStreamAliasEntity> getAlias(
			@Parameter(description = "The ID of the alias to view.",
					example = ALIAS_ID_EXAMPLE) @PathVariable("aliasId") UUID id) {
		return success(userDatumStreamAliasBiz.aliasForUser(getCurrentActorUserId(), id));
	}

	/**
	 * Update a datum stream alias.
	 *
	 * @param id
	 *        the ID of the alias to update
	 * @param input
	 *        the alias details to save
	 * @return the updated alias
	 */
	// @formatter:off
	@Operation(operationId = "datumStreamAliasUpdate",
			summary = "Update a datum stream alias",
			description = """
					Change the node and source IDs of an alias, or of the datum stream it points to. The alias
					keeps its ID. The same rules apply as when creating an alias, and an alias that does not
					exist, or belongs to another account, gets a `403` response.""",
			externalDocs = @ExternalDocumentation(description = "Datum stream alias update",
					url = UserApiDocs.STREAM_ALIAS_API_URL + "#update"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					examples = @ExampleObject(name = "alias", summary = "An alias of another node's stream",
							value = DatumStreamApiExamples.ALIAS_INPUT)))
	@ApiResponse(responseCode = "200", description = "The updated alias.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "alias", summary = "Alias",
					value = DatumStreamApiExamples.ALIAS)))
	// @formatter:on
	@RequestMapping(value = "/{aliasId}", method = RequestMethod.PUT)
	public Result<ObjectDatumStreamAliasEntity> updateAlias(
			@Parameter(description = "The ID of the alias to update.",
					example = ALIAS_ID_EXAMPLE) @PathVariable("aliasId") UUID id,
			@Valid @RequestBody ObjectDatumStreamAliasEntityInput input) {
		return success(userDatumStreamAliasBiz.saveAlias(getCurrentActorUserId(), id, input));
	}

	/**
	 * Delete a datum stream alias.
	 *
	 * @param id
	 *        the ID of the alias to delete
	 * @return an empty result
	 */
	// @formatter:off
	@Operation(operationId = "datumStreamAliasDelete",
			summary = "Delete a datum stream alias",
			description = """
					Delete an alias. The datum stream it points to is not changed. An alias that does not
					exist, or belongs to another account, gets a `403` response.""",
			externalDocs = @ExternalDocumentation(description = "Datum stream alias delete",
					url = UserApiDocs.STREAM_ALIAS_API_URL + "#delete"))
	@ApiResponse(responseCode = "200", description = "The alias was deleted.",
			content = @Content(schema = @Schema(implementation = ResultResponse.class),
					examples = @ExampleObject(name = "success", summary = "Success",
							value = ApiExamples.SUCCESS)))
	// @formatter:on
	@RequestMapping(value = "/{aliasId}", method = RequestMethod.DELETE)
	public Result<Void> deleteAlias(@Parameter(description = "The ID of the alias to delete.",
			example = ALIAS_ID_EXAMPLE) @PathVariable("aliasId") UUID id) {
		final var filter = new BasicDatumCriteria();
		filter.setStreamAliasMatchType(ObjectDatumStreamAliasMatchType.AliasOnly);
		filter.setStreamId(id);
		userDatumStreamAliasBiz.deleteAliases(getCurrentActorUserId(), filter);
		return success();
	}

	/**
	 * List the datum stream alias grants made by the current user.
	 *
	 * @param filter
	 *        the search criteria
	 * @return the matching grants
	 */
	// @formatter:off
	@Operation(operationId = "datumStreamAliasGrantList",
			summary = "List datum stream alias grants",
			description = """
					List the grants the account has made that match optional search criteria, sorted by ID.
					All the kinds of criteria given must match.""" + GRANT_TOKEN_NOTE,
			externalDocs = @ExternalDocumentation(description = "Datum stream alias grant list",
					url = UserApiDocs.STREAM_ALIAS_API_URL + "#list-grants"),
			parameters = @Parameter(name = "filter", description = "The search criteria.",
					schema = @Schema(implementation = DatumStreamAliasGrantFindParameters.class),
					style = ParameterStyle.FORM, explode = Explode.TRUE))
	@ApiResponse(responseCode = "200", description = "The matching grants.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "list", summary = "Grants",
					value = DatumStreamApiExamples.GRANT_LIST)))
	// @formatter:on
	@RequestMapping(value = "/grants", method = RequestMethod.GET)
	public Result<FilterResults<ObjectDatumStreamAliasGrantEntity, UserLongCompositePK>> listAliasGrants(
			BasicObjectDatumStreamAliasGrantFilter filter) {
		return success(userDatumStreamAliasBiz.listAliasGrants(getCurrentActorUserId(), filter));
	}

	/**
	 * Create a datum stream alias grant.
	 *
	 * @param input
	 *        the grant to create
	 * @return the created grant
	 */
	// @formatter:off
	@Operation(operationId = "datumStreamAliasGrantCreate",
			summary = "Create a datum stream alias grant",
			description = """
					Allow another account, the _grantee_, to create aliases of some of the account's datum
					streams. The grantee can see the property names, metadata, and datum of the streams it
					creates aliases of. A grant covers only nodes the account owns, and not archived nodes.

					A node that is not the account's gets a `403` response.""" + GRANT_TOKEN_NOTE,
			externalDocs = @ExternalDocumentation(description = "Datum stream alias grant create",
					url = UserApiDocs.STREAM_ALIAS_API_URL + "#create-grant"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					examples = @ExampleObject(name = "grant", summary = "The meters of one node",
							value = DatumStreamApiExamples.GRANT_INPUT)))
	@ApiResponse(responseCode = "201", description = "The created grant, with its ID.",
			useReturnTypeSchema = true,
			headers = @Header(name = "Location", description = "The path of the created grant.",
					schema = @Schema(type = "string",
							example = "/solaruser/api/v1/sec/datum/stream/alias/grants/1")),
			content = @Content(examples = @ExampleObject(name = "grant", summary = "Grant",
					value = DatumStreamApiExamples.GRANT)))
	// @formatter:on
	@RequestMapping(value = "/grants", method = RequestMethod.POST)
	public ResponseEntity<Result<ObjectDatumStreamAliasGrantEntity>> createAliasGrant(
			@Valid @RequestBody ObjectDatumStreamAliasGrantEntityInput input) {
		var result = userDatumStreamAliasBiz.saveAliasGrant(getCurrentActorUserId(), UNASSIGNED_LONG_ID,
				input);
		URI loc = uriWithoutHost(
				fromMethodCall(on(DatumStreamAliasController.class).getAliasGrant(result.getGrantId())));
		return ResponseEntity.created(loc).body(success(result));
	}

	/**
	 * List the enabled datum stream alias grants made to the current user.
	 *
	 * @param filter
	 *        the search criteria
	 * @return the matching grants
	 */
	// @formatter:off
	@Operation(operationId = "datumStreamAliasGrantReceivedList",
			summary = "List received datum stream alias grants",
			description = """
					List the enabled grants other accounts have made to the account, that match optional search
					criteria, sorted by account ID and then grant ID. Disabled grants are not listed. All the
					kinds of criteria given must match.""" + GRANT_TOKEN_NOTE,
			externalDocs = @ExternalDocumentation(description = "Datum stream alias received grant list",
					url = UserApiDocs.STREAM_ALIAS_API_URL + "#list-received-grants"),
			parameters = @Parameter(name = "filter", description = "The search criteria.",
					schema = @Schema(implementation = DatumStreamAliasGrantReceivedFindParameters.class),
					style = ParameterStyle.FORM, explode = Explode.TRUE))
	@ApiResponse(responseCode = "200", description = "The matching grants.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "list", summary = "Grants",
					value = DatumStreamApiExamples.GRANT_LIST)))
	// @formatter:on
	@RequestMapping(value = "/grants/received", method = RequestMethod.GET)
	public Result<FilterResults<ObjectDatumStreamAliasGrantEntity, UserLongCompositePK>> listReceivedAliasGrants(
			BasicObjectDatumStreamAliasGrantFilter filter) {
		return success(userDatumStreamAliasBiz.listReceivedAliasGrants(getCurrentActorUserId(), filter));
	}

	/**
	 * List the datum streams the current user can create aliases of.
	 *
	 * @param objectId
	 *        the ID of the node to create the aliases on
	 * @param filter
	 *        the search criteria
	 * @return the matching streams
	 */
	// @formatter:off
	@Operation(operationId = "datumStreamAliasGrantReceivedStreamList",
			summary = "List the streams that can be aliased",
			description = """
					List the datum streams of other accounts that the account can create aliases of on one of
					its nodes, based on the grants it has received. For a public node, only the streams of
					grants with `allowPublic` set are listed. The streams are sorted by account, node, and
					source ID.

					A node that is not the account's gets a `403` response.""" + GRANT_TOKEN_NOTE,
			externalDocs = @ExternalDocumentation(description = "Datum stream alias available stream list",
					url = UserApiDocs.STREAM_ALIAS_API_URL + "#list-available-streams"),
			parameters = {
					@Parameter(name = "objectId",
							description = "The ID of the account's node to create the aliases on.",
							example = "321"),
					@Parameter(name = "filter", description = "The search criteria.",
							schema = @Schema(
									implementation = DatumStreamAliasGrantReceivedFindParameters.class),
							style = ParameterStyle.FORM, explode = Explode.TRUE) })
	@ApiResponse(responseCode = "200", description = "The matching streams.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "list", summary = "Two streams of another account",
					value = DatumStreamApiExamples.GRANT_STREAM_LIST)))
	// @formatter:on
	@RequestMapping(value = "/grants/received/streams", method = RequestMethod.GET)
	public Result<FilterResults<ObjectDatumStreamAliasGrantStream, UserLongStringCompositePK>> listAvailableAliasStreams(
			@RequestParam("objectId") Long objectId, BasicObjectDatumStreamAliasGrantFilter filter) {
		return success(userDatumStreamAliasBiz.listAvailableAliasStreams(getCurrentActorUserId(),
				objectId, filter));
	}

	/**
	 * Get a datum stream alias grant made by the current user.
	 *
	 * @param grantId
	 *        the ID of the grant to get
	 * @return the grant
	 */
	// @formatter:off
	@Operation(operationId = "datumStreamAliasGrantView",
			summary = "View a datum stream alias grant",
			description = """
					View a grant the account has made. A grant that does not exist, or was made by another
					account, gets a `403` response.""" + GRANT_TOKEN_NOTE,
			externalDocs = @ExternalDocumentation(description = "Datum stream alias grant view",
					url = UserApiDocs.STREAM_ALIAS_API_URL + "#view-grant"))
	@ApiResponse(responseCode = "200", description = "The grant.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "grant", summary = "Grant",
					value = DatumStreamApiExamples.GRANT)))
	// @formatter:on
	@RequestMapping(value = "/grants/{grantId}", method = RequestMethod.GET)
	public Result<ObjectDatumStreamAliasGrantEntity> getAliasGrant(
			@Parameter(description = "The ID of the grant to view.",
					example = "1") @PathVariable("grantId") Long grantId) {
		return success(userDatumStreamAliasBiz.aliasGrantForUser(getCurrentActorUserId(), grantId));
	}

	/**
	 * Update a datum stream alias grant made by the current user.
	 *
	 * @param grantId
	 *        the ID of the grant to update
	 * @param input
	 *        the grant details to save
	 * @return the updated grant
	 */
	// @formatter:off
	@Operation(operationId = "datumStreamAliasGrantUpdate",
			summary = "Update a datum stream alias grant",
			description = """
					Replace a grant the account has made with the complete grant given. Aliases of streams it no
					longer covers are kept, but stop resolving. A grant that does not exist, or was made by
					another account, gets a `403` response, as does a node that is not the account's.""" + GRANT_TOKEN_NOTE,
			externalDocs = @ExternalDocumentation(description = "Datum stream alias grant update",
					url = UserApiDocs.STREAM_ALIAS_API_URL + "#update-grant"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					examples = @ExampleObject(name = "grant", summary = "The meters of one node",
							value = DatumStreamApiExamples.GRANT_INPUT)))
	@ApiResponse(responseCode = "200", description = "The updated grant.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "grant", summary = "Grant",
					value = DatumStreamApiExamples.GRANT)))
	// @formatter:on
	@RequestMapping(value = "/grants/{grantId}", method = RequestMethod.PUT)
	public Result<ObjectDatumStreamAliasGrantEntity> updateAliasGrant(
			@Parameter(description = "The ID of the grant to update.",
					example = "1") @PathVariable("grantId") Long grantId,
			@Valid @RequestBody ObjectDatumStreamAliasGrantEntityInput input) {
		return success(userDatumStreamAliasBiz.saveAliasGrant(getCurrentActorUserId(), grantId, input));
	}

	/**
	 * Enable or disable a datum stream alias grant made by the current user.
	 *
	 * @param grantId
	 *        the ID of the grant to update
	 * @param enabled
	 *        {@code true} to enable the grant, or {@code false} to disable it
	 * @return the updated grant
	 */
	// @formatter:off
	@Operation(operationId = "datumStreamAliasGrantEnable",
			summary = "Enable or disable a datum stream alias grant",
			description = """
					Enable or disable a grant the account has made. Aliases that depend on a disabled grant stop
					resolving, and work again once it is enabled. A grant that does not exist, or was made by
					another account, gets a `403` response.""" + GRANT_TOKEN_NOTE,
			externalDocs = @ExternalDocumentation(description = "Datum stream alias grant enable",
					url = UserApiDocs.STREAM_ALIAS_API_URL + "#enable-grant"))
	@ApiResponse(responseCode = "200", description = "The updated grant.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "grant", summary = "Enabled grant",
					value = DatumStreamApiExamples.GRANT)))
	// @formatter:on
	@RequestMapping(value = "/grants/{grantId}/enabled/{enabled}", method = RequestMethod.POST)
	public Result<ObjectDatumStreamAliasGrantEntity> enableAliasGrant(
			@Parameter(description = "The ID of the grant to enable or disable.",
					example = "1") @PathVariable("grantId") Long grantId,
			@Parameter(description = "`true` to enable the grant, or `false` to disable it.",
					example = "true") @PathVariable("enabled") boolean enabled) {
		return success(userDatumStreamAliasBiz.updateAliasGrantEnabled(getCurrentActorUserId(), grantId,
				enabled));
	}

	/**
	 * Delete a datum stream alias grant made by the current user.
	 *
	 * @param grantId
	 *        the ID of the grant to delete
	 * @return an empty result
	 */
	// @formatter:off
	@Operation(operationId = "datumStreamAliasGrantDelete",
			summary = "Delete a datum stream alias grant",
			description = """
					Delete a grant the account has made. Aliases that depend on it are kept, but stop resolving.
					A grant that does not exist is ignored.""" + GRANT_TOKEN_NOTE,
			externalDocs = @ExternalDocumentation(description = "Datum stream alias grant delete",
					url = UserApiDocs.STREAM_ALIAS_API_URL + "#delete-grant"))
	@ApiResponse(responseCode = "200", description = "The grant was deleted.",
			content = @Content(schema = @Schema(implementation = ResultResponse.class),
					examples = @ExampleObject(name = "success", summary = "Success",
							value = ApiExamples.SUCCESS)))
	// @formatter:on
	@RequestMapping(value = "/grants/{grantId}", method = RequestMethod.DELETE)
	public Result<Void> deleteAliasGrant(@Parameter(description = "The ID of the grant to delete.",
			example = "1") @PathVariable("grantId") Long grantId) {
		userDatumStreamAliasBiz.deleteAliasGrant(getCurrentActorUserId(), grantId);
		return success();
	}

}
