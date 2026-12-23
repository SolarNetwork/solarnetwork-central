/* ==================================================================
 * DatumMetadataController.java - Oct 3, 2014 2:13:51 PM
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

import static net.solarnetwork.domain.Result.success;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Controller;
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
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import net.solarnetwork.central.datum.biz.DatumMetadataBiz;
import net.solarnetwork.central.datum.domain.DatumFilterCommand;
import net.solarnetwork.central.datum.domain.GeneralNodeDatumMetadataFilterMatch;
import net.solarnetwork.central.datum.domain.NodeSourcePK;
import net.solarnetwork.central.reg.web.domain.UserApiDocs;
import net.solarnetwork.central.reg.web.domain.meta.MetadataApiExamples;
import net.solarnetwork.central.web.GlobalExceptionRestController;
import net.solarnetwork.central.web.domain.ApiDocs;
import net.solarnetwork.central.web.domain.ApiExamples;
import net.solarnetwork.central.web.domain.ResultResponse;
import net.solarnetwork.central.web.domain.StreamAliasParameters;
import net.solarnetwork.dao.FilterResults;
import net.solarnetwork.domain.Result;
import net.solarnetwork.domain.datum.GeneralDatumMetadata;

/**
 * Controller for datum metadata actions.
 *
 * <p>
 * Metadata of public nodes can be read without a token, so the methods that
 * read are mapped to public paths as well as secure ones. The methods that
 * write are mapped to secure paths only.
 * </p>
 *
 * @author matt
 * @version 2.2
 */
@Controller("v1DatumMetadataController")
@RequestMapping("/api/v1")
// @formatter:off
@Tag(name = "datum-meta", description = """
		Methods to manage node datum metadata: metadata associated with a specific source ID of a
		specific node ID.""",
		externalDocs = @ExternalDocumentation(description = "Metadata",
				url = ApiDocs.SOLARNET_GLOBAL_OBJECTS_URL + "#metadata"))
// @formatter:on
@GlobalExceptionRestController
public class DatumMetadataController {

	/** The public path of a node's metadata, for reading public nodes. */
	private static final String PUB_NODE_PATH = "/pub/datum/meta/{nodeId}";

	/** The secure path of a node's metadata, the only path for writing. */
	private static final String SEC_NODE_PATH = "/sec/datum/meta/{nodeId}";

	/** The maximum length of a source ID. */
	private static final int SOURCE_ID_MAX_LENGTH = 64;

	private final DatumMetadataBiz datumMetadataBiz;

	/**
	 * Constructor.
	 *
	 * @param datumMetadataBiz
	 *        the DatumMetadataBiz to use
	 */
	@Autowired
	public DatumMetadataController(DatumMetadataBiz datumMetadataBiz) {
		super();
		this.datumMetadataBiz = datumMetadataBiz;
	}

	@InitBinder
	public void initBinder(WebDataBinder binder) {
		binder.setIgnoreInvalidFields(true);
	}

	/**
	 * Find all metadata for a node ID, or for one of its source IDs.
	 *
	 * @param nodeId
	 *        the node ID
	 * @param sourceId
	 *        the optional source ID
	 * @param criteria
	 *        the stream alias criteria
	 * @return the results
	 */
	// @formatter:off
	@Operation(operationId = "datumMetadataListForNode",
			summary = "List node datum metadata",
			description = """
					List the metadata of all the datum sources of a node, or of one source when
					`sourceId` is given. A source without metadata is included, without `m`, `pm`
					or `t` values. Without a token only public nodes can be used, and other nodes
					get a `403` response.""",
			externalDocs = @ExternalDocumentation(description = "List node datum metadata",
					url = UserApiDocs.QUERY_API_URL + "#list-node-datum-metadata"),
			parameters = {
					@Parameter(name = "nodeId", in = ParameterIn.PATH,
							description = "The node ID to get metadata for.", example = "123"),
					@Parameter(name = "sourceId", in = ParameterIn.QUERY, required = false,
							description = "An optional source ID to get the metadata for.",
							example = "/power/1"),
					@Parameter(name = "criteria", description = "The stream alias criteria.",
							schema = @Schema(implementation = StreamAliasParameters.class),
							style = ParameterStyle.FORM, explode = Explode.TRUE) })
	@ApiResponse(responseCode = "200", description = "The matching metadata.",
			useReturnTypeSchema = true,
			content = @Content(examples = {
					@ExampleObject(name = "list", summary = "Node datum metadata",
							value = ApiExamples.NODE_SOURCE_METADATA),
					@ExampleObject(name = "source", summary = "Node datum metadata for one source",
							value = ApiExamples.NODE_SOURCE_METADATA_SOURCE) }))
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = { PUB_NODE_PATH, PUB_NODE_PATH + "/", SEC_NODE_PATH, SEC_NODE_PATH + "/" },
			method = RequestMethod.GET)
	public Result<FilterResults<GeneralNodeDatumMetadataFilterMatch, NodeSourcePK>> findMetadataForNode(
			@PathVariable Long nodeId,
			@RequestParam(name = "sourceId", required = false) @Nullable String sourceId,
			DatumFilterCommand criteria) {
		return success(findForNodeAndSource(nodeId, sourceId, criteria));
	}

	/**
	 * Get metadata for a single node ID and source ID combination.
	 *
	 * @param nodeId
	 *        the node ID
	 * @param sourceId
	 *        the source ID
	 * @param criteria
	 *        the stream alias criteria
	 * @return the results
	 * @deprecated use
	 *             {@link #findMetadataForNode(Long, String, DatumFilterCommand)}
	 *             instead
	 */
	// @formatter:off
	@Operation(operationId = "datumMetadataListForNodeSource",
			deprecated = true,
			summary = "Get node datum metadata",
			description = """
					Get the metadata of a node datum source. Without a token only public nodes can be
					used, and other nodes get a `403` response.

					**Deprecated:** a source ID that contains `/` characters cannot be used in a URL
					path. Use the list node datum metadata method with a `sourceId` query parameter
					instead, for example `/datum/meta/123?sourceId=/power/1`.""",
			externalDocs = @ExternalDocumentation(description = "Get node datum metadata",
					url = UserApiDocs.QUERY_API_URL + "#get-node-datum-metadata"),
			parameters = {
					@Parameter(name = "nodeId", in = ParameterIn.PATH,
							description = "The node ID to get metadata for.", example = "123"),
					@Parameter(name = "sourceId", in = ParameterIn.PATH,
							description = "The source ID to get metadata for.", example = "meter"),
					@Parameter(name = "criteria", description = "The stream alias criteria.",
							schema = @Schema(implementation = StreamAliasParameters.class),
							style = ParameterStyle.FORM, explode = Explode.TRUE) })
	@ApiResponse(responseCode = "200", description = "The matching metadata.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "source",
					summary = "Node datum metadata for one source",
					value = ApiExamples.NODE_SOURCE_METADATA_SOURCE)))
	// @formatter:on
	@Deprecated
	@ResponseBody
	@RequestMapping(value = { PUB_NODE_PATH + "/{sourceId}", SEC_NODE_PATH + "/{sourceId}" },
			method = RequestMethod.GET)
	public Result<FilterResults<GeneralNodeDatumMetadataFilterMatch, NodeSourcePK>> findMetadataForSource(
			@PathVariable Long nodeId, @PathVariable String sourceId, DatumFilterCommand criteria) {
		return success(findForNodeAndSource(nodeId, sourceId, criteria));
	}

	private FilterResults<GeneralNodeDatumMetadataFilterMatch, NodeSourcePK> findForNodeAndSource(
			Long nodeId, @Nullable String sourceId, DatumFilterCommand criteria) {
		final var filter = new DatumFilterCommand();
		filter.setNodeId(nodeId);
		filter.setSourceId(sourceId);
		filter.setIncludeStreamAliases(criteria.getIncludeStreamAliases());
		return datumMetadataBiz.findGeneralNodeDatumMetadata(filter, criteria.getSortDescriptors(),
				criteria.getOffset(), criteria.getMax());
	}

	/**
	 * Add metadata to a source. The metadata is merged: values replace existing
	 * values with the same key, and tags are added.
	 *
	 * @param nodeId
	 *        the node ID
	 * @param sourceId
	 *        the source ID
	 * @param meta
	 *        the metadata to merge
	 * @return the results
	 */
	// @formatter:off
	@Operation(operationId = "datumMetadataAdd",
			summary = "Add node datum metadata",
			description = """
					Merge metadata into the metadata of a node datum source, creating it if the
					source has none. Each value given replaces the value with the same key, other
					values are kept, and the tags given are added. A node that is not the account's
					gets a `403` response.""",
			externalDocs = @ExternalDocumentation(description = "Datum metadata add",
					url = UserApiDocs.USER_API_URL + "#datum-metadata-add"),
			parameters = {
					@Parameter(name = "nodeId", in = ParameterIn.PATH,
							description = "The ID of the node.", example = "123"),
					@Parameter(name = "sourceId", in = ParameterIn.QUERY,
							description = "The source ID.", example = "/power/1") })
	@io.swagger.v3.oas.annotations.parameters.RequestBody(
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					examples = @ExampleObject(name = "metadata", summary = "Metadata",
							value = MetadataApiExamples.DATUM_METADATA_INPUT)))
	@ApiResponse(responseCode = "200", description = "The metadata was saved.",
			content = @Content(schema = @Schema(implementation = ResultResponse.class),
					examples = @ExampleObject(name = "success", summary = "Success",
							value = ApiExamples.SUCCESS)))
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = { SEC_NODE_PATH, SEC_NODE_PATH + "/" }, method = RequestMethod.POST)
	public Result<Object> addMetadata(@PathVariable Long nodeId,
			@RequestParam("sourceId") @NotBlank @Size(max = SOURCE_ID_MAX_LENGTH) String sourceId,
			@RequestBody GeneralDatumMetadata meta) {
		datumMetadataBiz.addGeneralNodeDatumMetadata(nodeId, sourceId, meta);
		return success();
	}

	/**
	 * Add metadata to a source. The metadata is merged: values replace existing
	 * values with the same key, and tags are added.
	 *
	 * @param nodeId
	 *        the node ID
	 * @param sourceId
	 *        the source ID
	 * @param meta
	 *        the metadata to merge
	 * @return the results
	 * @deprecated use {@link #addMetadata(Long, String, GeneralDatumMetadata)}
	 *             instead
	 */
	// @formatter:off
	@Operation(operationId = "datumMetadataAddForSource",
			deprecated = true,
			summary = "Add node datum metadata",
			description = """
					Merge metadata into the metadata of a node datum source, creating it if the
					source has none. Each value given replaces the value with the same key, other
					values are kept, and the tags given are added. A node that is not the account's
					gets a `403` response.

					**Deprecated:** a source ID that contains `/` characters cannot be used in a URL
					path. Use the add node datum metadata method with a `sourceId` query parameter
					instead, for example `/datum/meta/123?sourceId=/power/1`.""",
			externalDocs = @ExternalDocumentation(description = "Datum metadata add",
					url = UserApiDocs.USER_API_URL + "#datum-metadata-add"),
			parameters = {
					@Parameter(name = "nodeId", in = ParameterIn.PATH,
							description = "The ID of the node.", example = "123"),
					@Parameter(name = "sourceId", in = ParameterIn.PATH,
							description = "The source ID.", example = "meter") })
	@io.swagger.v3.oas.annotations.parameters.RequestBody(
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					examples = @ExampleObject(name = "metadata", summary = "Metadata",
							value = MetadataApiExamples.DATUM_METADATA_INPUT)))
	@ApiResponse(responseCode = "200", description = "The metadata was saved.",
			content = @Content(schema = @Schema(implementation = ResultResponse.class),
					examples = @ExampleObject(name = "success", summary = "Success",
							value = ApiExamples.SUCCESS)))
	// @formatter:on
	@Deprecated
	@ResponseBody
	@RequestMapping(value = SEC_NODE_PATH + "/{sourceId}", method = RequestMethod.POST)
	public Result<Object> addMetadataForSource(@PathVariable Long nodeId,
			@PathVariable @NotBlank @Size(max = SOURCE_ID_MAX_LENGTH) String sourceId,
			@RequestBody GeneralDatumMetadata meta) {
		return addMetadata(nodeId, sourceId, meta);
	}

	/**
	 * Completely replace the metadata for a given source ID, or create it if it
	 * doesn't already exist.
	 *
	 * @param nodeId
	 *        the node ID
	 * @param sourceId
	 *        the source ID
	 * @param meta
	 *        the metadata to store
	 * @return the results
	 */
	// @formatter:off
	@Operation(operationId = "datumMetadataStore",
			summary = "Store node datum metadata",
			description = """
					Replace the metadata of a node datum source with the metadata given, creating it
					if the source has none. A node that is not the account's gets a `403`
					response.""",
			externalDocs = @ExternalDocumentation(description = "Datum metadata store",
					url = UserApiDocs.USER_API_URL + "#datum-metadata-store"),
			parameters = {
					@Parameter(name = "nodeId", in = ParameterIn.PATH,
							description = "The ID of the node.", example = "123"),
					@Parameter(name = "sourceId", in = ParameterIn.QUERY,
							description = "The source ID.", example = "/power/1") })
	@io.swagger.v3.oas.annotations.parameters.RequestBody(
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					examples = @ExampleObject(name = "metadata", summary = "Metadata",
							value = MetadataApiExamples.DATUM_METADATA_INPUT)))
	@ApiResponse(responseCode = "200", description = "The metadata was saved.",
			content = @Content(schema = @Schema(implementation = ResultResponse.class),
					examples = @ExampleObject(name = "success", summary = "Success",
							value = ApiExamples.SUCCESS)))
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = { SEC_NODE_PATH, SEC_NODE_PATH + "/" }, method = RequestMethod.PUT)
	public Result<Object> replaceMetadata(@PathVariable Long nodeId,
			@RequestParam("sourceId") @NotBlank @Size(max = SOURCE_ID_MAX_LENGTH) String sourceId,
			@RequestBody GeneralDatumMetadata meta) {
		datumMetadataBiz.storeGeneralNodeDatumMetadata(nodeId, sourceId, meta);
		return success();
	}

	/**
	 * Completely replace the metadata for a given source ID, or create it if it
	 * doesn't already exist.
	 *
	 * @param nodeId
	 *        the node ID
	 * @param sourceId
	 *        the source ID
	 * @param meta
	 *        the metadata to store
	 * @return the results
	 * @deprecated use
	 *             {@link #replaceMetadata(Long, String, GeneralDatumMetadata)}
	 *             instead
	 */
	// @formatter:off
	@Operation(operationId = "datumMetadataStoreForSource",
			deprecated = true,
			summary = "Store node datum metadata",
			description = """
					Replace the metadata of a node datum source with the metadata given, creating it
					if the source has none. A node that is not the account's gets a `403`
					response.

					**Deprecated:** a source ID that contains `/` characters cannot be used in a URL
					path. Use the store node datum metadata method with a `sourceId` query parameter
					instead, for example `/datum/meta/123?sourceId=/power/1`.""",
			externalDocs = @ExternalDocumentation(description = "Datum metadata store",
					url = UserApiDocs.USER_API_URL + "#datum-metadata-store"),
			parameters = {
					@Parameter(name = "nodeId", in = ParameterIn.PATH,
							description = "The ID of the node.", example = "123"),
					@Parameter(name = "sourceId", in = ParameterIn.PATH,
							description = "The source ID.", example = "meter") })
	@io.swagger.v3.oas.annotations.parameters.RequestBody(
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					examples = @ExampleObject(name = "metadata", summary = "Metadata",
							value = MetadataApiExamples.DATUM_METADATA_INPUT)))
	@ApiResponse(responseCode = "200", description = "The metadata was saved.",
			content = @Content(schema = @Schema(implementation = ResultResponse.class),
					examples = @ExampleObject(name = "success", summary = "Success",
							value = ApiExamples.SUCCESS)))
	// @formatter:on
	@Deprecated
	@ResponseBody
	@RequestMapping(value = SEC_NODE_PATH + "/{sourceId}", method = RequestMethod.PUT)
	public Result<Object> replaceMetadataForSource(@PathVariable Long nodeId,
			@PathVariable @NotBlank @Size(max = SOURCE_ID_MAX_LENGTH) String sourceId,
			@RequestBody GeneralDatumMetadata meta) {
		return replaceMetadata(nodeId, sourceId, meta);
	}

	/**
	 * Completely remove the metadata for a given source ID.
	 *
	 * @param nodeId
	 *        the node ID
	 * @param sourceId
	 *        the source ID
	 * @return the results
	 */
	// @formatter:off
	@Operation(operationId = "datumMetadataDelete",
			summary = "Delete node datum metadata",
			description = """
					Delete all the metadata of a node datum source. The source's datum are kept. A
					source without metadata, or that does not exist, also succeeds. A node that is not
					the account's gets a `403` response.""",
			externalDocs = @ExternalDocumentation(description = "Datum metadata delete",
					url = UserApiDocs.USER_API_URL + "#datum-metadata-delete"),
			parameters = {
					@Parameter(name = "nodeId", in = ParameterIn.PATH,
							description = "The ID of the node.", example = "123"),
					@Parameter(name = "sourceId", in = ParameterIn.QUERY,
							description = "The source ID.", example = "/power/1") })
	@ApiResponse(responseCode = "200", description = "The metadata was deleted.",
			content = @Content(schema = @Schema(implementation = ResultResponse.class),
					examples = @ExampleObject(name = "success", summary = "Success",
							value = ApiExamples.SUCCESS)))
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = { SEC_NODE_PATH, SEC_NODE_PATH + "/" }, method = RequestMethod.DELETE)
	public Result<Object> deleteMetadata(@PathVariable Long nodeId,
			@RequestParam("sourceId") @NotBlank @Size(max = SOURCE_ID_MAX_LENGTH) String sourceId) {
		datumMetadataBiz.removeGeneralNodeDatumMetadata(nodeId, sourceId);
		return success();
	}

	/**
	 * Completely remove the metadata for a given source ID.
	 *
	 * @param nodeId
	 *        the node ID
	 * @param sourceId
	 *        the source ID
	 * @return the results
	 * @deprecated use {@link #deleteMetadata(Long, String)} instead
	 */
	// @formatter:off
	@Operation(operationId = "datumMetadataDeleteForSource",
			deprecated = true,
			summary = "Delete node datum metadata",
			description = """
					Delete all the metadata of a node datum source. The source's datum are kept. A
					source without metadata, or that does not exist, also succeeds. A node that is not
					the account's gets a `403` response.

					**Deprecated:** a source ID that contains `/` characters cannot be used in a URL
					path. Use the delete node datum metadata method with a `sourceId` query parameter
					instead, for example `/datum/meta/123?sourceId=/power/1`.""",
			externalDocs = @ExternalDocumentation(description = "Datum metadata delete",
					url = UserApiDocs.USER_API_URL + "#datum-metadata-delete"),
			parameters = {
					@Parameter(name = "nodeId", in = ParameterIn.PATH,
							description = "The ID of the node.", example = "123"),
					@Parameter(name = "sourceId", in = ParameterIn.PATH,
							description = "The source ID.", example = "meter") })
	@ApiResponse(responseCode = "200", description = "The metadata was deleted.",
			content = @Content(schema = @Schema(implementation = ResultResponse.class),
					examples = @ExampleObject(name = "success", summary = "Success",
							value = ApiExamples.SUCCESS)))
	// @formatter:on
	@Deprecated
	@ResponseBody
	@RequestMapping(value = SEC_NODE_PATH + "/{sourceId}", method = RequestMethod.DELETE)
	public Result<Object> deleteMetadataForSource(@PathVariable Long nodeId,
			@PathVariable @NotBlank @Size(max = SOURCE_ID_MAX_LENGTH) String sourceId) {
		return deleteMetadata(nodeId, sourceId);
	}

}
