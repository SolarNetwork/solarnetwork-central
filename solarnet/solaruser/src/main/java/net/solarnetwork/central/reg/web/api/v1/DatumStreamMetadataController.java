/* ==================================================================
 * DatumStreamMetadataController.java - 21/11/2021 3:09:54 PM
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

package net.solarnetwork.central.reg.web.api.v1;

import static net.solarnetwork.central.security.AuthorizationException.requireNonNullObject;
import static net.solarnetwork.domain.Result.success;
import java.util.List;
import java.util.UUID;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import io.swagger.v3.oas.annotations.ExternalDocumentation;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import net.solarnetwork.central.datum.biz.DatumStreamMetadataBiz;
import net.solarnetwork.central.datum.v2.dao.BasicDatumCriteria;
import net.solarnetwork.central.domain.ObjectDatumStreamMetadataId;
import net.solarnetwork.central.reg.web.domain.UserApiDocs;
import net.solarnetwork.central.reg.web.domain.stream.DatumStreamApiExamples;
import net.solarnetwork.central.reg.web.domain.stream.DatumStreamMetadataIdsInput;
import net.solarnetwork.central.reg.web.domain.stream.DatumStreamMetadataInput;
import net.solarnetwork.central.security.SecurityActor;
import net.solarnetwork.central.security.SecurityUtils;
import net.solarnetwork.central.web.GlobalExceptionRestController;
import net.solarnetwork.central.web.domain.ApiDocs;
import net.solarnetwork.central.web.domain.ApiExamples;
import net.solarnetwork.domain.Result;
import net.solarnetwork.domain.datum.ObjectDatumKind;
import net.solarnetwork.domain.datum.ObjectDatumStreamMetadata;
import net.solarnetwork.util.ObjectUtils;

/**
 * Controller for managing datum stream metadata.
 *
 * @author matt
 * @version 1.2
 * @since 2.0
 */
@GlobalExceptionRestController
@RestController("v1DatumStreamMetadataController")
@RequestMapping(value = "/api/v1/sec/datum/stream/meta")
// @formatter:off
@Tag(name = "datum-stream-meta", description = """
		Methods to view and change the metadata of the account's node datum streams: their node and
		source IDs, and their datum property names.""",
		externalDocs = @ExternalDocumentation(description = "Datum stream metadata guide",
				url = ApiDocs.SOLARNET_GLOBAL_OBJECTS_URL + "#datum-stream-metadata"))
// @formatter:on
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

	/**
	 * Update the ID attributes of a datum stream.
	 *
	 * <p>
	 * This is
	 * {@link #updateNodeDatumStreamMetadataIdAttributesViaPath(UUID, DatumStreamMetadataIdsInput)}
	 * with the stream ID as a request parameter.
	 * </p>
	 *
	 * @param streamId
	 *        the ID of the stream to update
	 * @param input
	 *        the new node and/or source ID to associate with the stream
	 * @return the updated stream metadata ID
	 * @throws IllegalArgumentException
	 *         if {@code input} has neither ID
	 */
	@RequestMapping(method = RequestMethod.PATCH, path = "/node")
	public Result<ObjectDatumStreamMetadataId> updateNodeDatumStreamMetadataIdAttributes(
			@RequestParam("streamId") UUID streamId, @Valid DatumStreamMetadataIdsInput input) {
		return updateNodeDatumStreamMetadataIdAttributesViaPath(streamId, input);
	}

	/**
	 * Update the ID attributes of a datum stream.
	 *
	 * <p>
	 * One or both of the node and source IDs must be provided. If either is
	 * {@code null} that ID will remain unchanged.
	 * </p>
	 *
	 * @param streamId
	 *        the ID of the stream to update
	 * @param input
	 *        the new node and/or source ID to associate with the stream
	 * @return the updated stream metadata ID
	 * @throws IllegalArgumentException
	 *         if {@code input} has neither ID
	 */
	// @formatter:off
	@Operation(operationId = "datumStreamMetadataUpdateIds",
			summary = "Update the IDs of a node datum stream",
			description = """
					Change the node ID or the source ID of a datum stream, or both. The stream keeps
					its stream ID and its datum, and any aliases of it follow the change.

					A stream that does not exist, or belongs to another account, gets a `403` response,
					as does the ID of an alias, or of a node of another account. A new node and source
					ID that another stream or an alias has get a `422`.""",
			externalDocs = @ExternalDocumentation(description = "Datum stream metadata update IDs",
					url = UserApiDocs.USER_API_URL + "#datum-stream-metadata-update-ids"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
			content = @Content(mediaType = MediaType.APPLICATION_FORM_URLENCODED_VALUE,
					schema = @Schema(implementation = DatumStreamMetadataIdsInput.class)))
	@ApiResponse(responseCode = "200", description = "The updated IDs of the stream.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "ids", summary = "Stream IDs",
					value = DatumStreamApiExamples.STREAM_META_ID)))
	// @formatter:on
	@RequestMapping(method = RequestMethod.PATCH, path = "/node/{streamId}")
	public Result<ObjectDatumStreamMetadataId> updateNodeDatumStreamMetadataIdAttributesViaPath(
			@Parameter(description = "The ID of the datum stream to update.",
					example = "7714f762-2361-4ec2-98ab-7e96807b32a6") @PathVariable UUID streamId,
			@Parameter(hidden = true) @Valid DatumStreamMetadataIdsInput input) {
		if ( input.getNodeId() == null && input.getSourceId() == null ) {
			throw new IllegalArgumentException("One of nodeId or sourceId parameters is required.");
		}
		ObjectDatumStreamMetadataId result = datumStreamMetadataBiz.updateIdAttributes(
				ObjectDatumKind.Node, streamId, input.getNodeId(), input.getSourceId());
		return success(result);
	}

	/**
	 * Update the attributes of a datum stream.
	 *
	 * <p>
	 * This is
	 * {@link #updateNodeDatumStreamMetadataAttributesViaPath(UUID, DatumStreamMetadataInput)}
	 * with the stream ID as a request parameter.
	 * </p>
	 *
	 * @param streamId
	 *        the ID of the stream metadata to update
	 * @param input
	 *        the attributes to set
	 * @return the updated stream metadata, or {@code null} if the metadata was
	 *         not updated
	 * @throws IllegalArgumentException
	 *         if {@code input} has no attributes
	 * @since 1.1
	 */
	@RequestMapping(method = RequestMethod.POST, path = "/node")
	public Result<ObjectDatumStreamMetadata> updateNodeDatumStreamMetadataAttributes(
			@RequestParam("streamId") UUID streamId, @Valid DatumStreamMetadataInput input) {
		return updateNodeDatumStreamMetadataAttributesViaPath(streamId, input);
	}

	/**
	 * Update the attributes of a datum stream.
	 *
	 * <p>
	 * At least one attribute must be provided. Any that is {@code null} will
	 * remain unchanged.
	 * </p>
	 *
	 * @param streamId
	 *        the ID of the stream metadata to update
	 * @param input
	 *        the attributes to set
	 * @return the updated stream metadata, or {@code null} if the metadata was
	 *         not updated
	 * @throws IllegalArgumentException
	 *         if {@code input} has no attributes
	 * @since 1.1
	 */
	// @formatter:off
	@Operation(operationId = "datumStreamMetadataUpdate",
			summary = "Update the metadata of a node datum stream",
			description = """
					Change the node ID, source ID, or datum property names of a datum stream. Names can
					be changed, and new names added to the end of a list, including one that has no
					names yet. None can be removed. The stream's datum refer to the names by position,
					so a changed name applies to the datum the stream already has.

					**Nothing is changed**, and the response has no `data`, when any of the lists has
					fewer names than the stream has now. A stream that does not exist, or belongs to
					another account, gets a `403` response, as does the ID of an alias, or of a node of
					another account. A new node and source ID that another stream or an alias has get a
					`422`, as does a blank name, or a name given twice in one list.""",
			externalDocs = @ExternalDocumentation(description = "Datum stream metadata update",
					url = UserApiDocs.USER_API_URL + "#datum-stream-metadata-update"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
			content = @Content(mediaType = MediaType.APPLICATION_FORM_URLENCODED_VALUE,
					schema = @Schema(implementation = DatumStreamMetadataInput.class)))
	@ApiResponse(responseCode = "200",
			description = "The updated stream metadata, or no `data` if nothing was changed.",
			useReturnTypeSchema = true,
			content = @Content(examples = {
					@ExampleObject(name = "updated", summary = "A name added",
							value = DatumStreamApiExamples.STREAM_META_UPDATED),
					@ExampleObject(name = "unchanged", summary = "Too few names, nothing changed",
							value = ApiExamples.SUCCESS) }))
	// @formatter:on
	@RequestMapping(method = RequestMethod.POST, path = "/node/{streamId}")
	public Result<ObjectDatumStreamMetadata> updateNodeDatumStreamMetadataAttributesViaPath(
			@Parameter(description = "The ID of the datum stream to update.",
					example = "7714f762-2361-4ec2-98ab-7e96807b32a6") @PathVariable UUID streamId,
			@Parameter(hidden = true) @Valid DatumStreamMetadataInput input) {
		ObjectDatumStreamMetadata result = datumStreamMetadataBiz.updateAttributes(ObjectDatumKind.Node,
				streamId, input.getNodeId(), input.getSourceId(), input.getI(), input.getA(),
				input.getS());
		return success(result);
	}

	/**
	 * View the metadata of a datum stream.
	 *
	 * @param streamId
	 *        the ID of the stream metadata to get
	 * @return the stream metadata
	 * @throws net.solarnetwork.central.security.AuthorizationException
	 *         if the stream does not exist, or the actor may not view it
	 * @since 1.1
	 */
	// @formatter:off
	@Operation(operationId = "datumStreamMetadataView",
			summary = "View the metadata of a node datum stream",
			description = """
					View the metadata of a node datum stream. A stream that does not exist, or that the
					token cannot access, gets a `403` response, as does the ID of an alias.""",
			externalDocs = @ExternalDocumentation(description = "Datum stream metadata view",
					url = UserApiDocs.USER_API_URL + "#datum-stream-metadata-view"))
	@ApiResponse(responseCode = "200", description = "The stream metadata.", useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "metadata", summary = "Stream metadata",
					value = DatumStreamApiExamples.STREAM_META)))
	// @formatter:on
	@RequestMapping(method = RequestMethod.GET, path = "/node/{streamId}")
	public Result<ObjectDatumStreamMetadata> viewNodeDatumStreamMetadataViaPath(
			@Parameter(description = "The ID of the datum stream to view.",
					example = "7714f762-2361-4ec2-98ab-7e96807b32a6") @PathVariable UUID streamId) {
		BasicDatumCriteria filter = new BasicDatumCriteria();
		filter.setStreamId(streamId);
		SecurityActor actor = SecurityUtils.getCurrentActor();
		List<ObjectDatumStreamMetadata> results = datumStreamMetadataBiz.findDatumStreamMetadata(actor,
				filter);
		return success(requireNonNullObject(results.isEmpty() ? null : results.getFirst(), streamId));
	}

}
