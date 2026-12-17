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

package net.solarnetwork.central.query.web.api;

import static net.solarnetwork.domain.Result.success;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.PathVariable;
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
import net.solarnetwork.central.datum.biz.DatumMetadataBiz;
import net.solarnetwork.central.datum.domain.DatumFilterCommand;
import net.solarnetwork.central.datum.domain.GeneralNodeDatumMetadataFilterMatch;
import net.solarnetwork.central.datum.domain.NodeSourcePK;
import net.solarnetwork.central.query.web.domain.NodeSourceMetadataPagedListResultResponse;
import net.solarnetwork.central.query.web.domain.QueryApiDocs;
import net.solarnetwork.central.query.web.domain.QueryApiExamples;
import net.solarnetwork.central.web.GlobalExceptionRestController;
import net.solarnetwork.central.web.domain.StreamAliasParameters;
import net.solarnetwork.dao.FilterResults;
import net.solarnetwork.domain.Result;

/**
 * Controller for datum metadata actions.
 *
 * @author matt
 * @version 2.3
 */
@Controller("v1DatumMetadataController")
@RequestMapping({ "/api/v1/pub/datum/meta/{nodeId}", "/api/v1/sec/datum/meta/{nodeId}" })
@Tag(name = "datum-meta", description = """
		Methods to query node datum metadata: metadata associated with a specific source ID of a
		specific node ID.""")
@GlobalExceptionRestController
public class DatumMetadataController {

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
	 * Find all metadata for a node ID.
	 *
	 * @param nodeId
	 *        the node ID
	 * @param sourceId
	 *        the optional source ID
	 * @param criteria
	 *        any sort or limit criteria
	 * @return the results
	 */

	// @formatter:off
	@Operation(operationId = "datumMetadataListForNode",
			summary = "List node datum metadata",
			description = """
					List the metadata of all the datum sources of a node, or of one source when
					`sourceId` is given.""",
			externalDocs = @ExternalDocumentation(description = "List node datum metadata",
					url = QueryApiDocs.QUERY_API_URL + "#list-node-datum-metadata"),
			parameters = {
					@Parameter(name = "nodeId", in = ParameterIn.PATH,
							description = "The node ID to get metadata for."),
					@Parameter(name = "sourceId", in = ParameterIn.QUERY, required = false,
							description = "An optional source ID to get the metadata for.",
							example = "/power/1"),
					@Parameter(name = "criteria", description = "The stream alias criteria.",
							schema = @Schema(implementation = StreamAliasParameters.class),
							style = ParameterStyle.FORM, explode = Explode.TRUE) })
	@ApiResponse(responseCode = "200", description = "The matching metadata.",
			content = @Content(
					schema = @Schema(
							implementation = NodeSourceMetadataPagedListResultResponse.class),
					examples = {
						@ExampleObject(name = "list", summary = "Node datum metadata",
								value = QueryApiExamples.NODE_SOURCE_METADATA),
						@ExampleObject(name = "source",
								summary = "Node datum metadata for one source",
								value = QueryApiExamples.NODE_SOURCE_METADATA_SOURCE) }))
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = { "", "/" }, method = RequestMethod.GET)
	public Result<FilterResults<GeneralNodeDatumMetadataFilterMatch, NodeSourcePK>> findMetadataForNode(
			@PathVariable Long nodeId,
			@RequestParam(name = "sourceId", required = false) String sourceId,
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
	 *        any sort or limit criteria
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
					Get the metadata of a node datum source.

					**Deprecated:** a source ID that contains `/` characters cannot be used in a URL
					path. Use the list node datum metadata method with a `sourceId` query parameter
					instead, for example `/datum/meta/123?sourceId=/power/1`.""",
			externalDocs = @ExternalDocumentation(description = "Get node datum metadata",
					url = QueryApiDocs.QUERY_API_URL + "#get-node-datum-metadata"),
			parameters = {
					@Parameter(name = "nodeId", in = ParameterIn.PATH,
							description = "The node ID to get metadata for."),
					@Parameter(name = "sourceId", in = ParameterIn.PATH,
							description = "The source ID to get metadata for."),
					@Parameter(name = "criteria", description = "The stream alias criteria.",
							schema = @Schema(implementation = StreamAliasParameters.class),
							style = ParameterStyle.FORM, explode = Explode.TRUE) })
	@ApiResponse(responseCode = "200", description = "The matching metadata.",
			content = @Content(
					schema = @Schema(
							implementation = NodeSourceMetadataPagedListResultResponse.class),
					examples = @ExampleObject(name = "source",
							summary = "Node datum metadata for one source",
							value = QueryApiExamples.NODE_SOURCE_METADATA_SOURCE)))
	// @formatter:on
	@Deprecated
	@ResponseBody
	@RequestMapping(value = { "/{sourceId}" }, method = RequestMethod.GET)
	public Result<FilterResults<GeneralNodeDatumMetadataFilterMatch, NodeSourcePK>> findMetadataForSource(
			@PathVariable Long nodeId, @PathVariable String sourceId, DatumFilterCommand criteria) {
		return success(findForNodeAndSource(nodeId, sourceId, criteria));
	}

	private FilterResults<GeneralNodeDatumMetadataFilterMatch, NodeSourcePK> findForNodeAndSource(
			Long nodeId, String sourceId, DatumFilterCommand criteria) {
		final var filter = new DatumFilterCommand();
		filter.setNodeId(nodeId);
		filter.setSourceId(sourceId);
		filter.setIncludeStreamAliases(criteria.getIncludeStreamAliases());
		return datumMetadataBiz.findGeneralNodeDatumMetadata(filter, criteria.getSortDescriptors(),
				criteria.getOffset(), criteria.getMax());
	}

}
