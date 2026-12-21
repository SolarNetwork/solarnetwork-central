/* ==================================================================
 * NodeMetadataController.java - 11/11/2016 7:40:39 PM
 *
 * Copyright 2007-2016 SolarNetwork.net Dev Team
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
import static net.solarnetwork.util.ObjectUtils.requireNonNullArgument;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.ResponseBody;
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
import net.solarnetwork.central.biz.SolarNodeMetadataBiz;
import net.solarnetwork.central.dao.SolarNodeOwnershipDao;
import net.solarnetwork.central.datum.domain.DatumFilterCommand;
import net.solarnetwork.central.domain.SolarNodeMetadata;
import net.solarnetwork.central.reg.web.domain.UserApiDocs;
import net.solarnetwork.central.reg.web.domain.node.NodeApiExamples;
import net.solarnetwork.central.security.SecurityUtils;
import net.solarnetwork.central.web.GlobalExceptionRestController;
import net.solarnetwork.central.web.domain.ApiDocs;
import net.solarnetwork.central.web.domain.ApiExamples;
import net.solarnetwork.central.web.domain.NodeMetadataListParameters;
import net.solarnetwork.central.web.domain.ResultResponse;
import net.solarnetwork.dao.FilterResults;
import net.solarnetwork.domain.Result;
import net.solarnetwork.domain.datum.GeneralDatumMetadata;

/**
 * Controller for node metadata.
 *
 * @author matt
 * @version 2.4
 * @since 1.18
 */
@GlobalExceptionRestController
@Controller("v1NodeMetadataController")
@RequestMapping(value = "/api/v1/sec/nodes/meta")
// @formatter:off
@Tag(name = "node-meta", description = """
		Methods to manage node metadata: metadata associated with a node ID and **no** source
		ID.""",
		externalDocs = @ExternalDocumentation(description = "Metadata",
				url = ApiDocs.SOLARNET_GLOBAL_OBJECTS_URL + "#metadata"))
// @formatter:on
public class NodeMetadataController {

	private final SolarNodeOwnershipDao nodeOwnershipDao;
	private final SolarNodeMetadataBiz solarNodeMetadataBiz;

	/**
	 * Constructor.
	 *
	 * @param nodeOwnershipDao
	 *        the node ownership DAO
	 * @param solarNodeMetadataBiz
	 *        the SolarNodeMetadataBiz to use
	 * @throws IllegalArgumentException
	 *         if any argument is {@code null}
	 */
	@Autowired
	public NodeMetadataController(SolarNodeOwnershipDao nodeOwnershipDao,
			SolarNodeMetadataBiz solarNodeMetadataBiz) {
		super();
		this.nodeOwnershipDao = requireNonNullArgument(nodeOwnershipDao, "nodeOwnershipDao");
		this.solarNodeMetadataBiz = requireNonNullArgument(solarNodeMetadataBiz, "solarNodeMetadataBiz");
	}

	@InitBinder
	public void initBinder(WebDataBinder binder) {
		binder.setIgnoreInvalidFields(true);
	}

	/**
	 * Find all metadata for any number of node IDs.
	 *
	 * @param criteria
	 *        any sort or limit criteria
	 * @return the results
	 */
	// @formatter:off
	@Operation(operationId = "nodeMetadataList",
			summary = "List node metadata",
			description = """
					List the metadata of one or more of the account's nodes. Node metadata is
					associated with a node ID and **no** source ID. A node that is not the account's
					gets a `403` response.""",
			externalDocs = @ExternalDocumentation(description = "Node metadata list",
					url = UserApiDocs.USER_API_URL + "#node-metadata-list"),
			parameters = {
					@Parameter(name = "criteria", description = "The search criteria.",
							schema = @Schema(implementation = NodeMetadataListParameters.class),
							style = ParameterStyle.FORM, explode = Explode.TRUE) })
	@ApiResponse(responseCode = "200", description = "The matching metadata.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "list", summary = "Node metadata",
					value = ApiExamples.NODE_METADATA_LIST)))
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = { "", "/" }, method = RequestMethod.GET)
	public Result<FilterResults<SolarNodeMetadata, Long>> findMetadata(DatumFilterCommand criteria) {
		if ( criteria.getNodeId() == null ) {
			// default to all nodes for actor
			criteria.setNodeIds(SecurityUtils.authorizedNodeIdsForCurrentActor(nodeOwnershipDao));
		}
		FilterResults<SolarNodeMetadata, Long> results = solarNodeMetadataBiz.findSolarNodeMetadata(
				criteria, criteria.getSortDescriptors(), criteria.getOffset(), criteria.getMax());
		return success(results);
	}

	/**
	 * Find all metadata for a specific node ID.
	 *
	 * @param nodeId
	 *        the node ID
	 * @return the results
	 */
	// @formatter:off
	@Operation(operationId = "nodeMetadataView",
			summary = "View node metadata",
			description = """
					Get the metadata of a node. Without metadata, the response has no `data`. A node
					that is not the account's gets a `403` response.""",
			externalDocs = @ExternalDocumentation(description = "Node metadata view",
					url = UserApiDocs.USER_API_URL + "#node-metadata-view"),
			parameters = @Parameter(name = "nodeId", description = "The node ID to get metadata for.",
					example = "123"))
	@ApiResponse(responseCode = "200", description = "The metadata of the node.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "view", summary = "Node metadata",
					value = ApiExamples.NODE_METADATA)))
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = { "/{nodeId}" }, method = RequestMethod.GET)
	public Result<SolarNodeMetadata> getMetadata(@PathVariable Long nodeId) {
		DatumFilterCommand criteria = new DatumFilterCommand();
		criteria.setNodeId(nodeId);
		FilterResults<SolarNodeMetadata, Long> results = solarNodeMetadataBiz
				.findSolarNodeMetadata(criteria, null, null, null);
		return success(results != null ? results.firstResult() : null);
	}

	/**
	 * Add metadata to a node. The metadata is merged: values replace existing
	 * values with the same key, and tags are added.
	 *
	 * @param nodeId
	 *        the node ID
	 * @param meta
	 *        the metadata to merge
	 * @return the results
	 */
	// @formatter:off
	@Operation(operationId = "nodeMetadataAdd",
			summary = "Add node metadata",
			description = """
					Merge metadata into a node's metadata, creating it if the node has none. Each
					value given replaces the value with the same key, other values are kept, and the
					tags given are added. A node that is not the account's gets a `403`
					response.""",
			externalDocs = @ExternalDocumentation(description = "Node metadata add",
					url = UserApiDocs.USER_API_URL + "#node-metadata-add"),
			parameters = @Parameter(name = "nodeId", description = "The ID of the node.",
					example = "123"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					examples = @ExampleObject(name = "metadata", summary = "Metadata",
							value = NodeApiExamples.METADATA_INPUT)))
	@ApiResponse(responseCode = "200", description = "The metadata was saved.",
			content = @Content(schema = @Schema(implementation = ResultResponse.class),
					examples = @ExampleObject(name = "success", summary = "Success",
							value = ApiExamples.SUCCESS)))
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = { "/{nodeId}" }, method = RequestMethod.POST)
	public Result<Object> addMetadata(@PathVariable Long nodeId,
			@RequestBody GeneralDatumMetadata meta) {
		solarNodeMetadataBiz.addSolarNodeMetadata(nodeId, meta);
		return success();
	}

	/**
	 * Completely replace the metadata for a given node ID, or create it if it
	 * doesn't already exist.
	 *
	 * @param nodeId
	 *        the node ID
	 * @param meta
	 *        the metadata to store
	 * @return the results
	 */
	// @formatter:off
	@Operation(operationId = "nodeMetadataStore",
			summary = "Store node metadata",
			description = """
					Replace a node's metadata with the metadata given, creating it if the node has
					none. A node that is not the account's gets a `403` response.""",
			externalDocs = @ExternalDocumentation(description = "Node metadata store",
					url = UserApiDocs.USER_API_URL + "#node-metadata-store"),
			parameters = @Parameter(name = "nodeId", description = "The ID of the node.",
					example = "123"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					examples = @ExampleObject(name = "metadata", summary = "Metadata",
							value = NodeApiExamples.METADATA_INPUT)))
	@ApiResponse(responseCode = "200", description = "The metadata was saved.",
			content = @Content(schema = @Schema(implementation = ResultResponse.class),
					examples = @ExampleObject(name = "success", summary = "Success",
							value = ApiExamples.SUCCESS)))
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = { "/{nodeId}" }, method = RequestMethod.PUT)
	public Result<Object> replaceMetadata(@PathVariable Long nodeId,
			@RequestBody GeneralDatumMetadata meta) {
		solarNodeMetadataBiz.storeSolarNodeMetadata(nodeId, meta);
		return success();
	}

	/**
	 * Completely remove the metadata for a given node ID.
	 *
	 * @param nodeId
	 *        the node ID
	 * @return the results
	 */
	// @formatter:off
	@Operation(operationId = "nodeMetadataDelete",
			summary = "Delete node metadata",
			description = """
					Delete all of a node's metadata. A node without metadata also succeeds. A node
					that is not the account's gets a `403` response.""",
			externalDocs = @ExternalDocumentation(description = "Node metadata delete",
					url = UserApiDocs.USER_API_URL + "#node-metadata-delete"),
			parameters = @Parameter(name = "nodeId", description = "The ID of the node.",
					example = "123"))
	@ApiResponse(responseCode = "200", description = "The metadata was deleted.",
			content = @Content(schema = @Schema(implementation = ResultResponse.class),
					examples = @ExampleObject(name = "success", summary = "Success",
							value = ApiExamples.SUCCESS)))
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = { "/{nodeId}" }, method = RequestMethod.DELETE)
	public Result<Object> deleteMetadata(@PathVariable Long nodeId) {
		solarNodeMetadataBiz.removeSolarNodeMetadata(nodeId);
		return success();
	}

}
