/* ==================================================================
 * NodeMetadataController.java - 14/11/2016 8:48:21 AM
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

package net.solarnetwork.central.query.web.api;

import static net.solarnetwork.central.security.SecurityUtils.authorizedNodeIdsForCurrentActor;
import static net.solarnetwork.domain.Result.success;
import static net.solarnetwork.util.ObjectUtils.requireNonNullArgument;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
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
import jakarta.servlet.http.HttpServletRequest;
import net.solarnetwork.central.biz.SolarNodeMetadataBiz;
import net.solarnetwork.central.dao.SolarNodeOwnershipDao;
import net.solarnetwork.central.datum.domain.DatumFilterCommand;
import net.solarnetwork.central.domain.SolarNodeMetadata;
import net.solarnetwork.central.query.web.domain.NodeMetadataListParameters;
import net.solarnetwork.central.query.web.domain.NodeMetadataPagedListResultResponse;
import net.solarnetwork.central.query.web.domain.NodeMetadataResultResponse;
import net.solarnetwork.central.query.web.domain.QueryApiDocs;
import net.solarnetwork.central.query.web.domain.QueryApiExamples;
import net.solarnetwork.central.web.BaseTransientDataAccessRetryController;
import net.solarnetwork.central.web.GlobalExceptionRestController;
import net.solarnetwork.central.web.WebUtils;
import net.solarnetwork.dao.FilterResults;
import net.solarnetwork.domain.Result;

/**
 * Controller for read-only node metadata access.
 *
 * @author matt
 * @version 2.5
 */
@Controller("v1NodeMetadataController")
@RequestMapping({ "/api/v1/pub/nodes/meta", "/api/v1/sec/nodes/meta" })
@Tag(name = "node-meta", description = """
		Methods to query node metadata: metadata associated with a node ID and no source ID.""")
@GlobalExceptionRestController
public class NodeMetadataController extends BaseTransientDataAccessRetryController {

	private final SolarNodeOwnershipDao nodeOwnershipDao;
	private final SolarNodeMetadataBiz solarNodeMetadataBiz;

	/**
	 * Constructor.
	 *
	 * @param nodeOwnershipDao
	 *        the node ownership DAO to use
	 * @param solarNodeMetadataBiz
	 *        the SolarNodeMetadataBiz to use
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
					List the metadata of one or more nodes. Node metadata is associated with a node ID
					and **no** source ID.""",
			externalDocs = @ExternalDocumentation(description = "Node metadata list",
					url = QueryApiDocs.QUERY_API_URL + "#node-metadata-list"),
			parameters = {
					@Parameter(name = "criteria", description = "The search criteria.",
							schema = @Schema(implementation = NodeMetadataListParameters.class),
							style = ParameterStyle.FORM, explode = Explode.TRUE) })
	@ApiResponse(responseCode = "200", description = "The matching metadata.",
			content = @Content(schema = @Schema(implementation = NodeMetadataPagedListResultResponse.class),
					examples = @ExampleObject(name = "list", summary = "Node metadata",
							value = QueryApiExamples.NODE_METADATA_LIST)))
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = { "", "/" }, method = RequestMethod.GET)
	public Result<FilterResults<SolarNodeMetadata, Long>> findMetadata(final HttpServletRequest req,
			final DatumFilterCommand criteria) {
		return WebUtils.doWithTransientDataAccessExceptionRetry(() -> {
			if ( criteria.getNodeId() == null ) {
				// default to all nodes for actor
				criteria.setNodeIds(authorizedNodeIdsForCurrentActor(nodeOwnershipDao));
			}
			FilterResults<SolarNodeMetadata, Long> results = solarNodeMetadataBiz.findSolarNodeMetadata(
					criteria, criteria.getSortDescriptors(), criteria.getOffset(), criteria.getMax());
			return success(results);
		}, req, getTransientExceptionRetryCount(), getTransientExceptionRetryDelay(), log);
	}

	/**
	 * Find all metadata for a specific node ID.
	 *
	 * @param nodeId
	 *        the node ID to find
	 * @return the results
	 */
	// @formatter:off
	@Operation(operationId = "nodeMetadataView",
			summary = "View node metadata",
			description = """
					Get the metadata of a node. Without metadata, the response has no `data`.""",
			externalDocs = @ExternalDocumentation(description = "Node metadata view",
					url = QueryApiDocs.QUERY_API_URL + "#node-metadata-view"),
			parameters = {
					@Parameter(name = "nodeId", in = ParameterIn.PATH,
							description = "The node ID to get metadata for.") })
	@ApiResponse(responseCode = "200", description = "The metadata of the node.",
			content = @Content(schema = @Schema(implementation = NodeMetadataResultResponse.class),
					examples = @ExampleObject(name = "view", summary = "Node metadata",
							value = QueryApiExamples.NODE_METADATA)))
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = { "/{nodeId}" }, method = RequestMethod.GET)
	public Result<SolarNodeMetadata> getMetadata(final HttpServletRequest req,
			@PathVariable final Long nodeId) {
		DatumFilterCommand criteria = new DatumFilterCommand();
		criteria.setNodeId(nodeId);
		return WebUtils.doWithTransientDataAccessExceptionRetry(() -> {
			FilterResults<SolarNodeMetadata, Long> results = solarNodeMetadataBiz
					.findSolarNodeMetadata(criteria, null, null, null);
			return success(results != null ? results.firstResult() : null);
		}, req, getTransientExceptionRetryCount(), getTransientExceptionRetryDelay(), log);
	}

}
