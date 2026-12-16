/* ==================================================================
 * DatumStreamMetadataController.java - 22/11/2021 7:26:19 AM
 * 
 * Copyright 2021 SolarNetwork.net Dev Team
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
import static net.solarnetwork.domain.Result.result;
import java.util.List;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.InitBinder;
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
import net.solarnetwork.central.datum.biz.DatumStreamMetadataBiz;
import net.solarnetwork.central.datum.v2.dao.BasicDatumCriteria;
import net.solarnetwork.central.datum.v2.dao.ObjectStreamCriteria;
import net.solarnetwork.central.domain.ObjectDatumStreamMetadataId;
import net.solarnetwork.central.query.web.domain.DatumStreamMetadataIdListResultResponse;
import net.solarnetwork.central.query.web.domain.DatumStreamMetadataListResultResponse;
import net.solarnetwork.central.query.web.domain.DatumStreamMetadataParameters;
import net.solarnetwork.central.query.web.domain.LocationDatumStreamMetadataParameters;
import net.solarnetwork.central.query.web.domain.QueryApiDocs;
import net.solarnetwork.central.query.web.domain.QueryApiExamples;
import net.solarnetwork.central.security.SecurityActor;
import net.solarnetwork.central.security.SecurityUtils;
import net.solarnetwork.central.web.GlobalExceptionRestController;
import net.solarnetwork.domain.Result;
import net.solarnetwork.domain.datum.ObjectDatumKind;
import net.solarnetwork.domain.datum.ObjectDatumStreamMetadata;
import net.solarnetwork.util.ObjectUtils;

/**
 * Controller for accessing datum stream metadata.
 * 
 * @author matt
 * @version 1.1
 */
@GlobalExceptionRestController
@Controller("v1DatumStreamMetadataController")
@Tag(name = "datum-stream-meta", description = """
		Methods to query the metadata of datum streams: their IDs, time zone, location, and datum
		property names. These methods need authentication, so they are offered only under the
		`sec` access path.""")
@RequestMapping(value = "/api/v1/sec/datum/stream/meta")
public class DatumStreamMetadataController {

	private final DatumStreamMetadataBiz datumStreamMetadataBiz;

	/**
	 * Constructor.
	 * 
	 * @param datumStreamMetadataBiz
	 *        the stream metadata biz to use
	 * @throws IllegalArgumentException
	 *         if any argument is {@code null}
	 */
	public DatumStreamMetadataController(DatumStreamMetadataBiz datumStreamMetadataBiz) {
		super();
		this.datumStreamMetadataBiz = ObjectUtils.requireNonNullArgument(datumStreamMetadataBiz,
				"datumStreamMetadataBiz");
	}

	@InitBinder
	public void initBinder(WebDataBinder binder) {
		binder.setIgnoreInvalidFields(true);
	}

	/**
	 * Find node datum stream metadata.
	 * 
	 * @param criteria
	 *        any search criteria, supporting only
	 *        {@link net.solarnetwork.central.datum.v2.dao.ObjectStreamCriteria}
	 *        properties
	 * @return the results, never {@code null}
	 */
	// @formatter:off
	@Operation(operationId = "datumStreamMetadataList",
			summary = "List node stream metadata",
			description = """
					Query for node datum stream metadata. This can list the metadata of a set of stream
					IDs, or the metadata matching a set of node and source IDs.""",
			externalDocs = @ExternalDocumentation(description = "Datum stream metadata list",
					url = QueryApiDocs.QUERY_API_URL + "#datum-stream-metadata-list"),
			parameters = {
					@Parameter(name = "criteria", description = "The search criteria.",
							schema = @Schema(implementation = DatumStreamMetadataParameters.class),
							style = ParameterStyle.FORM, explode = Explode.TRUE) })
	@ApiResponse(responseCode = "200", description = "The matching stream metadata.",
			content = @Content(
					schema = @Schema(
							implementation = DatumStreamMetadataListResultResponse.class),
					examples = @ExampleObject(name = "list",
							summary = "Node stream metadata",
							value = QueryApiExamples.STREAM_META_NODE_LIST)))
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = { "/node" }, method = RequestMethod.GET)
	public Result<List<ObjectDatumStreamMetadata>> findNodeMetadata(BasicDatumCriteria criteria) {
		criteria.setObjectKind(ObjectDatumKind.Node);
		return result(findMetadata(criteria));
	}

	/**
	 * Find location datum stream metadata IDs.
	 * 
	 * @param criteria
	 *        any search criteria, supporting only
	 *        {@link net.solarnetwork.central.datum.v2.dao.ObjectStreamCriteria}
	 *        properties
	 * @return the results, never {@code null}
	 */
	// @formatter:off
	@Operation(operationId = "locationDatumStreamMetadataList",
			summary = "List location stream metadata",
			description = """
					Query for location datum stream metadata. This works like the node stream metadata
					list method, for location streams instead of node streams: the metadata has a `kind`
					of `l` and the location ID as the `objectId`.""",
			externalDocs = @ExternalDocumentation(description = "Location datum stream metadata list",
					url = QueryApiDocs.QUERY_API_URL + "#location-datum-stream-metadata-list"),
			parameters = {
					@Parameter(name = "criteria", description = "The search criteria.",
							schema = @Schema(
									implementation = LocationDatumStreamMetadataParameters.class),
							style = ParameterStyle.FORM, explode = Explode.TRUE) })
	@ApiResponse(responseCode = "200", description = "The matching stream metadata.",
			content = @Content(
					schema = @Schema(
							implementation = DatumStreamMetadataListResultResponse.class),
					examples = @ExampleObject(name = "list",
							summary = "Location stream metadata",
							value = QueryApiExamples.STREAM_META_LOC_LIST)))
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = { "/loc" }, method = RequestMethod.GET)
	public Result<List<ObjectDatumStreamMetadata>> findLocationMetadata(BasicDatumCriteria criteria) {
		criteria.setObjectKind(ObjectDatumKind.Location);
		return result(findMetadata(criteria));
	}

	private List<ObjectDatumStreamMetadata> findMetadata(ObjectStreamCriteria criteria) {
		SecurityActor actor = SecurityUtils.getCurrentActor();
		return datumStreamMetadataBiz.findDatumStreamMetadata(actor, criteria);
	}

	/**
	 * Find node datum stream metadata IDs.
	 * 
	 * @param criteria
	 *        any search criteria, supporting only
	 *        {@link net.solarnetwork.central.datum.v2.dao.ObjectStreamCriteria}
	 *        properties
	 * @return the results, never {@code null}
	 */
	// @formatter:off
	@Operation(operationId = "datumStreamMetadataIdList",
			extensions = @Extension(properties = @ExtensionProperty(
					name = RESPONSE_MEDIA_TYPES_EXTENSION, value = TEXT_CSV_MEDIA_TYPE_VALUE)),
			summary = "List node stream IDs",
			description = """
					Query for node datum stream IDs. This is like the node stream metadata list method,
					but returns only the identifying properties of each stream (`streamId`, `kind`,
					`objectId`, and `sourceId`), and executes more quickly.""",
			externalDocs = @ExternalDocumentation(description = "Datum stream metadata ID list",
					url = QueryApiDocs.QUERY_API_URL + "#datum-stream-metadata-id-list"),
			parameters = {
					@Parameter(name = "criteria", description = "The search criteria.",
							schema = @Schema(implementation = DatumStreamMetadataParameters.class),
							style = ParameterStyle.FORM, explode = Explode.TRUE) })
	@ApiResponse(responseCode = "200", description = "The matching stream IDs.",
			content = {
					@Content(
							schema = @Schema(
									implementation = DatumStreamMetadataIdListResultResponse.class),
							examples = @ExampleObject(name = "list",
									summary = "Node stream IDs",
									value = QueryApiExamples.STREAM_META_NODE_ID_LIST)),
					@Content(mediaType = TEXT_CSV_MEDIA_TYPE_VALUE,
							schema = @Schema(type = "string", description = """
									The stream IDs as CSV, one row per stream. The `kind` column has the
									full kind name, such as `Node`."""),
							examples = @ExampleObject(name = "list", summary = "Node stream IDs",
									value = QueryApiExamples.STREAM_META_NODE_ID_LIST_CSV)) })
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = { "/node/ids" }, method = RequestMethod.GET)
	public Result<List<ObjectDatumStreamMetadataId>> findNodeMetadataIds(BasicDatumCriteria criteria) {
		criteria.setObjectKind(ObjectDatumKind.Node);
		return result(findMetadataIds(criteria));
	}

	/**
	 * Find location datum stream metadata IDs.
	 * 
	 * @param criteria
	 *        any search criteria, supporting only
	 *        {@link net.solarnetwork.central.datum.v2.dao.ObjectStreamCriteria}
	 *        properties
	 * @return the results, never {@code null}
	 */
	// @formatter:off
	@Operation(operationId = "locationDatumStreamMetadataIdList",
			extensions = @Extension(properties = @ExtensionProperty(
					name = RESPONSE_MEDIA_TYPES_EXTENSION, value = TEXT_CSV_MEDIA_TYPE_VALUE)),
			summary = "List location stream IDs",
			description = """
					Query for location datum stream IDs. This works like the node stream ID list method,
					for location streams instead of node streams.""",
			externalDocs = @ExternalDocumentation(description = "Location datum stream metadata ID list",
					url = QueryApiDocs.QUERY_API_URL + "#location-datum-stream-metadata-id-list"),
			parameters = {
					@Parameter(name = "criteria", description = "The search criteria.",
							schema = @Schema(
									implementation = LocationDatumStreamMetadataParameters.class),
							style = ParameterStyle.FORM, explode = Explode.TRUE) })
	@ApiResponse(responseCode = "200", description = "The matching stream IDs.",
			content = {
					@Content(
							schema = @Schema(
									implementation = DatumStreamMetadataIdListResultResponse.class),
							examples = @ExampleObject(name = "list",
									summary = "Location stream IDs",
									value = QueryApiExamples.STREAM_META_LOC_ID_LIST)),
					@Content(mediaType = TEXT_CSV_MEDIA_TYPE_VALUE,
							schema = @Schema(type = "string", description = """
									The stream IDs as CSV, one row per stream. The `kind` column has the
									full kind name, such as `Node`."""),
							examples = @ExampleObject(name = "list", summary = "Location stream IDs",
									value = QueryApiExamples.STREAM_META_LOC_ID_LIST_CSV)) })
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = { "/loc/ids" }, method = RequestMethod.GET)
	public Result<List<ObjectDatumStreamMetadataId>> findLocationMetadataIds(
			BasicDatumCriteria criteria) {
		criteria.setObjectKind(ObjectDatumKind.Location);
		return result(findMetadataIds(criteria));
	}

	private List<ObjectDatumStreamMetadataId> findMetadataIds(ObjectStreamCriteria criteria) {
		SecurityActor actor = SecurityUtils.getCurrentActor();
		return datumStreamMetadataBiz.findDatumStreamMetadataIds(actor, criteria);
	}

}
