/* ==================================================================
 * NodesController.java - 28/05/2018 2:34:24 PM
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

package net.solarnetwork.central.query.web.api;

import static net.solarnetwork.central.web.SwaggerUtils.RESPONSE_MEDIA_TYPES_EXTENSION;
import static net.solarnetwork.central.web.WebUtils.TEXT_CSV_MEDIA_TYPE_VALUE;
import static net.solarnetwork.domain.Result.success;
import java.util.Set;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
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
import net.solarnetwork.central.datum.domain.DatumFilterCommand;
import net.solarnetwork.central.datum.domain.NodeSourcePK;
import net.solarnetwork.central.query.biz.QueryBiz;
import net.solarnetwork.central.query.web.domain.NodeListResultResponse;
import net.solarnetwork.central.query.web.domain.NodeSourceListResultResponse;
import net.solarnetwork.central.query.web.domain.NodeSourcesParameters;
import net.solarnetwork.central.query.web.domain.QueryApiDocs;
import net.solarnetwork.central.query.web.domain.QueryApiExamples;
import net.solarnetwork.central.security.SecurityActor;
import net.solarnetwork.central.security.SecurityUtils;
import net.solarnetwork.central.web.BaseTransientDataAccessRetryController;
import net.solarnetwork.central.web.GlobalExceptionRestController;
import net.solarnetwork.central.web.WebUtils;
import net.solarnetwork.domain.Result;

/**
 * Controller for querying node related data.
 * 
 * @author matt
 * @version 1.3
 */
@Controller("v1NodesController")
@RequestMapping("/api/v1/sec/nodes")
@Tag(name = "node", description = """
		Methods to query the node IDs and source IDs available to the request's security
		token.""")
@GlobalExceptionRestController
public class NodesController extends BaseTransientDataAccessRetryController {

	private final QueryBiz queryBiz;

	/**
	 * Constructor.
	 * 
	 * @param queryBiz
	 *        the QueryBiz to use
	 */
	@Autowired
	public NodesController(QueryBiz queryBiz) {
		super();
		this.queryBiz = queryBiz;
	}

	/**
	 * Get a listing of nodes for the active user.
	 * 
	 * @param req
	 *        the HTTP request
	 * @return The list of nodes available to the active user.
	 */
	// @formatter:off
	@Operation(operationId = "nodeList",
			summary = "List nodes",
			description = """
					List the node IDs available to the active token. With a user token, these are all
					the nodes the user owns. With a data token, these are the nodes in the token's
					security policy that the token's issuer owns, or all the issuer's nodes if the
					policy does not restrict node IDs.

					**Notes:**

					* Archived nodes are not returned. * This method is like the SolarUser `/nodes`
					  method, but works with data tokens.""",
			externalDocs = @ExternalDocumentation(description = "Reportable nodes",
					url = QueryApiDocs.QUERY_API_URL + "#reportable-nodes"))
	@ApiResponse(responseCode = "200", description = "The node IDs.",
			content = @Content(schema = @Schema(implementation = NodeListResultResponse.class),
					examples = @ExampleObject(name = "list", summary = "Node IDs",
							value = QueryApiExamples.NODES)))
	// @formatter:on
	@RequestMapping(value = { "", "/" }, method = RequestMethod.GET)
	@ResponseBody
	public Result<Set<Long>> getAvailableNodes(final HttpServletRequest req) {
		SecurityActor actor = SecurityUtils.getCurrentActor();
		return WebUtils.doWithTransientDataAccessExceptionRetry(() -> {
			Set<Long> result = queryBiz.findAvailableNodes(actor);
			return success(result);
		}, req, getTransientExceptionRetryCount(), getTransientExceptionRetryDelay(), log);
	}

	/**
	 * Find available node sources that match a search criteria.
	 * 
	 * @param req
	 *        the HTTP request
	 * @param criteria
	 *        the search criteria
	 * @return the matching set of node sources
	 * @since 1.1
	 */
	// @formatter:off
	@Operation(operationId = "nodeSourceList",
			extensions = @Extension(properties = @ExtensionProperty(
					name = RESPONSE_MEDIA_TYPES_EXTENSION, value = TEXT_CSV_MEDIA_TYPE_VALUE)),
			summary = "List node sources",
			description = """
					List the node ID and source ID combinations that match the criteria. All criteria
					are optional, and all the given criteria must match.

					This method is like the reportable sources method with `withNodeIds=true`, but
					supports more criteria and does not need node IDs.""",
			externalDocs = @ExternalDocumentation(description = "Reportable node sources",
					url = QueryApiDocs.QUERY_API_URL + "#reportable-node-sources"),
			parameters = {
					@Parameter(name = "criteria", description = "The search criteria.",
							schema = @Schema(implementation = NodeSourcesParameters.class),
							style = ParameterStyle.FORM, explode = Explode.TRUE) })
	@ApiResponse(responseCode = "200", description = "The matching node and source IDs.",
			content = {
					@Content(schema = @Schema(implementation = NodeSourceListResultResponse.class),
							examples = @ExampleObject(name = "list",
									summary = "Node and source IDs",
									value = QueryApiExamples.NODE_SOURCES)),
					@Content(mediaType = TEXT_CSV_MEDIA_TYPE_VALUE,
							schema = @Schema(type = "string", description = """
									The node and source IDs as CSV, one row per source."""),
							examples = @ExampleObject(name = "list", summary = "Node and source IDs",
									value = QueryApiExamples.NODE_SOURCES_CSV)) })
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = "/sources", method = RequestMethod.GET)
	public Result<Set<NodeSourcePK>> findAvailableSources(final HttpServletRequest req,
			final DatumFilterCommand criteria) {
		SecurityActor actor = SecurityUtils.getCurrentActor();
		return WebUtils.doWithTransientDataAccessExceptionRetry(() -> {
			Set<NodeSourcePK> result = queryBiz.findAvailableSources(actor, criteria);
			return success(result);
		}, req, getTransientExceptionRetryCount(), getTransientExceptionRetryDelay(), log);
	}

}
