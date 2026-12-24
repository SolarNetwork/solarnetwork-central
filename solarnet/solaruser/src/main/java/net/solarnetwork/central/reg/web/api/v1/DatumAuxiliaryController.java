/* ==================================================================
 * DatumAuxiliaryController.java - 6/02/2019 4:00:49 pm
 *
 * Copyright 2019 SolarNetwork.net Dev Team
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
import static net.solarnetwork.util.ObjectUtils.nonnull;
import java.time.Instant;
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
import io.swagger.v3.oas.annotations.enums.Explode;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.enums.ParameterStyle;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import net.solarnetwork.central.datum.biz.DatumAuxiliaryBiz;
import net.solarnetwork.central.datum.domain.DatumFilterCommand;
import net.solarnetwork.central.datum.domain.GeneralNodeDatumAuxiliary;
import net.solarnetwork.central.datum.domain.GeneralNodeDatumAuxiliaryFilterMatch;
import net.solarnetwork.central.datum.domain.GeneralNodeDatumAuxiliaryPK;
import net.solarnetwork.central.reg.web.domain.DatumAuxiliaryMove;
import net.solarnetwork.central.reg.web.domain.UserApiDocs;
import net.solarnetwork.central.reg.web.domain.datum.DatumApiDocs;
import net.solarnetwork.central.reg.web.domain.datum.DatumApiExamples;
import net.solarnetwork.central.reg.web.domain.datum.DatumAuxiliaryFindParameters;
import net.solarnetwork.central.reg.web.domain.datum.DatumAuxiliaryFindResultResponse;
import net.solarnetwork.central.reg.web.domain.datum.DatumAuxiliaryFormParameters;
import net.solarnetwork.central.reg.web.domain.datum.DatumAuxiliaryIdInput;
import net.solarnetwork.central.reg.web.domain.datum.DatumAuxiliaryInput;
import net.solarnetwork.central.reg.web.domain.datum.DatumAuxiliaryMoveFormParameters;
import net.solarnetwork.central.security.SecurityUtils;
import net.solarnetwork.central.web.GlobalExceptionRestController;
import net.solarnetwork.central.web.domain.ApiDocs;
import net.solarnetwork.central.web.domain.ApiExamples;
import net.solarnetwork.central.web.domain.ResultResponse;
import net.solarnetwork.dao.FilterResults;
import net.solarnetwork.domain.Result;
import net.solarnetwork.domain.datum.DatumAuxiliaryType;

/**
 * Web controller for datum auxiliary record management.
 *
 * @author matt
 * @version 2.2
 * @since 1.35
 */
@GlobalExceptionRestController
@RestController("v1DatumAuxiliaryController")
@RequestMapping(value = { "/u/sec/datum/auxiliary", "/api/v1/sec/datum/auxiliary" })
// @formatter:off
@Tag(name = "datum-auxiliary", description = """
		Methods to manage datum auxiliary records: events at a specific point in time of a node's datum
		stream, such as a meter being replaced or reset.""",
		externalDocs = @ExternalDocumentation(description = "Datum auxiliary",
				url = ApiDocs.SOLARNET_GLOBAL_OBJECTS_URL + "#datum-auxiliary"))
// @formatter:on
public class DatumAuxiliaryController {

	private final DatumAuxiliaryBiz datumAuxiliaryBiz;

	/**
	 * Constructor.
	 *
	 * @param datumAuxiliaryBiz
	 *        the biz to use
	 */
	@Autowired
	public DatumAuxiliaryController(DatumAuxiliaryBiz datumAuxiliaryBiz) {
		super();
		this.datumAuxiliaryBiz = datumAuxiliaryBiz;
	}

	/**
	 * Get a specific auxiliary record.
	 *
	 * @param type
	 *        the type
	 * @param nodeId
	 *        the node ID
	 * @param date
	 *        the date
	 * @param sourceId
	 *        the source ID
	 * @return the record
	 * @deprecated use
	 *             {@link #viewNodeDatumAuxiliaryFormPost(DatumAuxiliaryType, Long, Instant, String)}
	 *             instead
	 */
	// @formatter:off
	@Operation(operationId = "datumAuxiliaryViewByPath",
			deprecated = true,
			summary = "View a datum auxiliary record",
			description = """
					View one datum auxiliary record. A record that does not exist gets a `403` response.

					**Deprecated:** a source ID that contains `/` characters cannot be used in a URL path.
					Use the list datum auxiliary records method with a `date` query parameter instead, for
					example `/datum/auxiliary?type=Reset&nodeId=123&date=2026-12-24T02:30:00Z&sourceId=/meter/1`.""",
			externalDocs = @ExternalDocumentation(description = "Datum auxiliary view",
					url = UserApiDocs.USER_API_URL + "#datum-auxiliary-view"),
			parameters = {
					@Parameter(name = "type", in = ParameterIn.PATH,
							description = DatumApiDocs.AUXILIARY_TYPE, example = "Reset"),
					@Parameter(name = "nodeId", in = ParameterIn.PATH,
							description = DatumApiDocs.NODE_ID, example = "123"),
					@Parameter(name = "date", in = ParameterIn.PATH,
							description = DatumApiDocs.EVENT_DATE,
							schema = @Schema(type = "string"),
							example = DatumApiDocs.EVENT_DATE_EXAMPLE),
					@Parameter(name = "sourceId", in = ParameterIn.PATH,
							description = DatumApiDocs.SOURCE_ID, example = "meter") })
	@ApiResponse(responseCode = "200", description = "The record.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "record", summary = "Datum auxiliary record",
					value = DatumApiExamples.AUXILIARY)))
	// @formatter:on
	@Deprecated
	@ResponseBody
	@RequestMapping(value = "/{type}/{nodeId}/{date}/{sourceId}", method = RequestMethod.GET)
	public Result<GeneralNodeDatumAuxiliary> viewNodeDatumAuxiliary(
			@PathVariable DatumAuxiliaryType type, @PathVariable Long nodeId, @PathVariable Instant date,
			@PathVariable String sourceId) {
		GeneralNodeDatumAuxiliary aux = datumAuxiliaryBiz.getGeneralNodeDatumAuxiliary(
				new GeneralNodeDatumAuxiliaryPK(nodeId, date, sourceId, type));
		return success(aux);
	}

	/**
	 * View a specific auxiliary record, using request parameters.
	 *
	 * <p>
	 * The API documentation of this form is part of
	 * {@link #findNodeDatumAuxiliary(DatumFilterCommand, DatumAuxiliaryType)},
	 * which has the same path.
	 * </p>
	 *
	 * @param type
	 *        the type
	 * @param nodeId
	 *        the node ID
	 * @param date
	 *        the date
	 * @param sourceId
	 *        the source ID
	 * @return the record
	 */
	@Operation(hidden = true)
	@ResponseBody
	@RequestMapping(value = { "", "/" }, method = RequestMethod.GET, params = "date")
	public Result<GeneralNodeDatumAuxiliary> viewNodeDatumAuxiliaryFormPost(
			@RequestParam(value = "type", required = false,
					defaultValue = "Reset") DatumAuxiliaryType type,
			@RequestParam("nodeId") Long nodeId, @RequestParam("date") Instant date,
			@RequestParam("sourceId") String sourceId) {
		return viewNodeDatumAuxiliary(type, nodeId, date, sourceId);
	}

	/**
	 * Find auxiliary records matching a search filter.
	 *
	 * @param criteria
	 *        the search criteria
	 * @param type
	 *        the type to find, if {@code criteria} does not have a
	 *        {@code datumAuxiliaryType}
	 * @return the results
	 */
	// @formatter:off
	@Operation(operationId = "datumAuxiliaryList",
			summary = "List datum auxiliary records",
			description = """
					List the datum auxiliary records that match search criteria, or view one record.

					**To list records**, give at least one node ID and a date range: both `startDate` and
					`endDate`, or both `localStartDate` and `localEndDate`. Only `Reset` records are listed,
					unless another `type` is given. The records are sorted by datum stream, then date, by
					default.

					**To view one record**, give its `date`, `nodeId`, and `sourceId`, and its `type` if that
					is not `Reset`. The response has that record alone, not a page of records, and the other
					parameters are ignored. A record that does not exist gets a `403` response.""",
			externalDocs = @ExternalDocumentation(description = "Datum auxiliary list",
					url = UserApiDocs.USER_API_URL + "#datum-auxiliary-list"),
			parameters = @Parameter(name = "criteria", description = "The search criteria.",
					schema = @Schema(implementation = DatumAuxiliaryFindParameters.class),
					style = ParameterStyle.FORM, explode = Explode.TRUE))
	@ApiResponse(responseCode = "200", description = "The matching records, or the record at `date`.",
			content = @Content(schema = @Schema(implementation = DatumAuxiliaryFindResultResponse.class),
					examples = {
							@ExampleObject(name = "list", summary = "Datum auxiliary records",
									value = DatumApiExamples.AUXILIARY_LIST),
							@ExampleObject(name = "record", summary = "One record, with date given",
									value = DatumApiExamples.AUXILIARY) }))
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = { "", "/" }, method = RequestMethod.GET, params = "!date")
	public Result<FilterResults<GeneralNodeDatumAuxiliaryFilterMatch, GeneralNodeDatumAuxiliaryPK>> findNodeDatumAuxiliary(
			DatumFilterCommand criteria, @Parameter(hidden = true) @RequestParam(value = "type",
					required = false, defaultValue = "Reset") DatumAuxiliaryType type) {
		Long userId = SecurityUtils.getCurrentActorUserId();
		criteria.setUserId(userId);
		if ( criteria.getDatumAuxiliaryType() == null ) {
			criteria.setDatumAuxiliaryType(type);
		}
		FilterResults<GeneralNodeDatumAuxiliaryFilterMatch, GeneralNodeDatumAuxiliaryPK> results = datumAuxiliaryBiz
				.findGeneralNodeDatumAuxiliary(criteria, criteria.getSortDescriptors(),
						criteria.getOffset(), criteria.getMax());
		return success(results);
	}

	/**
	 * Store (add/update) a datum auxiliary record.
	 *
	 * @param auxiliary
	 *        the record to add
	 * @return empty result
	 */
	// @formatter:off
	@Operation(operationId = "datumAuxiliaryStore",
			summary = "Store a datum auxiliary record",
			description = """
					Save a datum auxiliary record. The `created`, `nodeId`, `sourceId`, and `type` values
					identify a record: if there already is one with the same values, the new record replaces
					it, along with all its other properties. The node must be one of the account's, with a
					datum stream for the source ID, or the response is a `403`.

					A `Reset` record splits a datum stream in two, so that replacing or resetting a device
					does not affect the difference calculated between its readings: `final` has the last
					readings before the event, and `start` the first readings after it. Saving one causes the
					aggregate data around its date to be re-computed.

					**Do not** give a `Reset` record the exact date of a datum, as the differences calculated
					can then be wrong. Use a date between the last datum before the event and the first datum
					after it.""",
			externalDocs = @ExternalDocumentation(description = "Datum auxiliary store",
					url = UserApiDocs.USER_API_URL + "#datum-auxiliary-store"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(required = true, content = {
			@Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					schema = @Schema(implementation = DatumAuxiliaryInput.class),
					examples = @ExampleObject(name = "reset", summary = "A replaced meter",
							value = DatumApiExamples.AUXILIARY_INPUT)),
			@Content(mediaType = MediaType.APPLICATION_FORM_URLENCODED_VALUE,
					schema = @Schema(implementation = DatumAuxiliaryFormParameters.class)) })
	@ApiResponse(responseCode = "200", description = "The record was saved.",
			content = @Content(schema = @Schema(implementation = ResultResponse.class),
					examples = @ExampleObject(name = "success", summary = "Success",
							value = ApiExamples.SUCCESS)))
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = { "", "/" }, method = RequestMethod.POST,
			consumes = "!" + MediaType.APPLICATION_FORM_URLENCODED_VALUE)
	public Result<Void> storeNodeDatumAuxiliary(@Valid @RequestBody DatumAuxiliaryInput auxiliary) {
		datumAuxiliaryBiz.storeGeneralNodeDatumAuxiliary(auxiliary.toEntity());
		return success();
	}

	/**
	 * Store (add/update) a datum auxiliary record via a web form post.
	 *
	 * <p>
	 * The API documentation of this form is part of
	 * {@link #storeNodeDatumAuxiliary(DatumAuxiliaryInput)}, which has the same
	 * path.
	 * </p>
	 *
	 * @param auxiliary
	 *        the record to add
	 * @return empty result
	 */
	@Operation(hidden = true)
	@ResponseBody
	@RequestMapping(value = { "", "/" }, method = RequestMethod.POST,
			consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
	public Result<Void> storeNodeDatumAuxiliaryFormPost(@Valid DatumAuxiliaryInput auxiliary) {
		return storeNodeDatumAuxiliary(auxiliary);
	}

	/**
	 * Move (delete/insert) a datum auxiliary record.
	 *
	 * @param move
	 *        the record to move
	 * @return {@code true} if the record was moved, or {@code false} if there
	 *         is no such record
	 */
	// @formatter:off
	@Operation(operationId = "datumAuxiliaryMove",
			summary = "Move a datum auxiliary record",
			description = """
					Change the date, node, source, or type of a datum auxiliary record: the `from` record is
					deleted, and the `to` record is saved in its place. The `to` record needs all of its
					properties, as none are copied from the `from` record, and it replaces any existing record
					with the same `created`, `nodeId`, `sourceId`, and `type` values.

					If there is no `from` record, then nothing is saved, and the `data` of the response is
					`false`. The node of each record must be one of the account's, with a datum stream for the
					source ID, or the response is a `403`.""",
			externalDocs = @ExternalDocumentation(description = "Datum auxiliary move",
					url = UserApiDocs.USER_API_URL + "#datum-auxiliary-move"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(required = true, content = {
			@Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					schema = @Schema(implementation = DatumAuxiliaryMove.class),
					examples = @ExampleObject(name = "move", summary = "Move a record to a later date",
							value = DatumApiExamples.AUXILIARY_MOVE_INPUT)),
			@Content(mediaType = MediaType.APPLICATION_FORM_URLENCODED_VALUE,
					schema = @Schema(implementation = DatumAuxiliaryMoveFormParameters.class)) })
	@ApiResponse(responseCode = "200",
			description = "`data` is `true` if the record was moved, or `false` if there is no such record.",
			useReturnTypeSchema = true,
			content = @Content(examples = {
					@ExampleObject(name = "moved", summary = "Record moved",
							value = DatumApiExamples.AUXILIARY_MOVED),
					@ExampleObject(name = "notMoved", summary = "No such record",
							value = DatumApiExamples.AUXILIARY_NOT_MOVED) }))
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = "/move", method = RequestMethod.POST,
			consumes = "!" + MediaType.APPLICATION_FORM_URLENCODED_VALUE)
	public Result<Boolean> moveNodeDatumAuxiliary(@Valid @RequestBody DatumAuxiliaryMove move) {
		boolean moved = datumAuxiliaryBiz.moveGeneralNodeDatumAuxiliary(
				nonnull(move.getFrom(), "from").toId(), nonnull(move.getTo(), "to").toEntity());
		return success(moved);
	}

	/**
	 * Move (delete/insert) a datum auxiliary record via a web form post.
	 *
	 * <p>
	 * The API documentation of this form is part of
	 * {@link #moveNodeDatumAuxiliary(DatumAuxiliaryMove)}, which has the same
	 * path.
	 * </p>
	 *
	 * @param move
	 *        the record to move
	 * @return {@code true} if the record was moved, or {@code false} if there
	 *         is no such record
	 */
	@Operation(hidden = true)
	@ResponseBody
	@RequestMapping(value = "/move", method = RequestMethod.POST,
			consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
	public Result<Boolean> moveNodeDatumAuxiliaryFormPost(@Valid DatumAuxiliaryMove move) {
		return moveNodeDatumAuxiliary(move);
	}

	/**
	 * Remove a specific auxiliary record.
	 *
	 * @param type
	 *        the type
	 * @param nodeId
	 *        the node ID
	 * @param date
	 *        the date
	 * @param sourceId
	 *        the source ID
	 * @return empty response
	 * @deprecated use
	 *             {@link #removeNodeDatumAuxiliaryFormPost(DatumAuxiliaryType, Long, Instant, String)}
	 *             instead
	 */
	// @formatter:off
	@Operation(operationId = "datumAuxiliaryDeleteByPath",
			deprecated = true,
			summary = "Delete a datum auxiliary record",
			description = """
					Delete one datum auxiliary record. Deleting a `Reset` record causes the aggregate data
					around its date to be re-computed. A record that does not exist gets a `403` response.

					**Deprecated:** a source ID that contains `/` characters cannot be used in a URL path.
					Use the delete a datum auxiliary record method with query parameters instead, for example
					`/datum/auxiliary?type=Reset&nodeId=123&date=2026-12-24T02:30:00Z&sourceId=/meter/1`.""",
			externalDocs = @ExternalDocumentation(description = "Datum auxiliary delete",
					url = UserApiDocs.USER_API_URL + "#datum-auxiliary-delete"),
			parameters = {
					@Parameter(name = "type", in = ParameterIn.PATH,
							description = DatumApiDocs.AUXILIARY_TYPE, example = "Reset"),
					@Parameter(name = "nodeId", in = ParameterIn.PATH,
							description = DatumApiDocs.NODE_ID, example = "123"),
					@Parameter(name = "date", in = ParameterIn.PATH,
							description = DatumApiDocs.EVENT_DATE,
							schema = @Schema(type = "string"),
							example = DatumApiDocs.EVENT_DATE_EXAMPLE),
					@Parameter(name = "sourceId", in = ParameterIn.PATH,
							description = DatumApiDocs.SOURCE_ID, example = "meter") })
	@ApiResponse(responseCode = "200", description = "The record was deleted.",
			content = @Content(schema = @Schema(implementation = ResultResponse.class),
					examples = @ExampleObject(name = "success", summary = "Success",
							value = ApiExamples.SUCCESS)))
	// @formatter:on
	@Deprecated
	@ResponseBody
	@RequestMapping(value = "/{type}/{nodeId}/{date}/{sourceId}", method = RequestMethod.DELETE)
	public Result<Void> removeNodeDatumAuxiliary(@PathVariable DatumAuxiliaryType type,
			@PathVariable Long nodeId, @PathVariable Instant date, @PathVariable String sourceId) {
		datumAuxiliaryBiz.removeGeneralNodeDatumAuxiliary(
				new GeneralNodeDatumAuxiliaryPK(nodeId, date, sourceId, type));
		return success();
	}

	/**
	 * Remove a datum auxiliary record, given its ID as JSON.
	 *
	 * <p>
	 * The API documentation of this form is part of
	 * {@link #removeNodeDatumAuxiliaryFormPost(DatumAuxiliaryType, Long, Instant, String)},
	 * which has the same path.
	 * </p>
	 *
	 * @param id
	 *        the ID of the record to delete
	 * @return empty result
	 */
	@Operation(hidden = true)
	@ResponseBody
	@RequestMapping(value = { "", "/" }, method = RequestMethod.DELETE,
			params = { "!nodeId", "!date", "!sourceId" })
	public Result<Void> removeNodeDatumAuxiliary(@Valid @RequestBody DatumAuxiliaryIdInput id) {
		datumAuxiliaryBiz.removeGeneralNodeDatumAuxiliary(id.toId());
		return success();
	}

	/**
	 * Remove a specific auxiliary record, using request parameters.
	 *
	 * <p>
	 * This does not map on the parameters it requires, so a request with only
	 * some of them gets an error that names one that is missing. A request with
	 * none of them is for
	 * {@link #removeNodeDatumAuxiliary(DatumAuxiliaryIdInput)}.
	 * </p>
	 *
	 * @param type
	 *        the type
	 * @param nodeId
	 *        the node ID
	 * @param date
	 *        the date
	 * @param sourceId
	 *        the source ID
	 * @return empty response
	 */
	// @formatter:off
	@Operation(operationId = "datumAuxiliaryDelete",
			summary = "Delete a datum auxiliary record",
			description = """
					Delete one datum auxiliary record. Deleting a `Reset` record causes the aggregate data
					around its date to be re-computed. A record that does not exist gets a `403` response.

					The record can also be given as a JSON request body, with `created`, `nodeId`, `sourceId`,
					and `type` properties, instead of the query parameters.""",
			externalDocs = @ExternalDocumentation(description = "Datum auxiliary delete",
					url = UserApiDocs.USER_API_URL + "#datum-auxiliary-delete"),
			parameters = {
					@Parameter(name = "type", in = ParameterIn.QUERY,
							description = DatumApiDocs.AUXILIARY_TYPE),
					@Parameter(name = "nodeId", in = ParameterIn.QUERY,
							description = DatumApiDocs.NODE_ID, example = "123"),
					@Parameter(name = "date", in = ParameterIn.QUERY,
							description = DatumApiDocs.EVENT_DATE,
							schema = @Schema(type = "string"),
							example = DatumApiDocs.EVENT_DATE_EXAMPLE),
					@Parameter(name = "sourceId", in = ParameterIn.QUERY,
							description = DatumApiDocs.SOURCE_ID, example = "/meter/1") })
	@ApiResponse(responseCode = "200", description = "The record was deleted.",
			content = @Content(schema = @Schema(implementation = ResultResponse.class),
					examples = @ExampleObject(name = "success", summary = "Success",
							value = ApiExamples.SUCCESS)))
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = { "", "/" }, method = RequestMethod.DELETE)
	public Result<Void> removeNodeDatumAuxiliaryFormPost(
			@RequestParam(value = "type", required = false,
					defaultValue = "Reset") DatumAuxiliaryType type,
			@RequestParam("nodeId") Long nodeId, @RequestParam("date") Instant date,
			@RequestParam("sourceId") String sourceId) {
		return removeNodeDatumAuxiliary(type, nodeId, date, sourceId);
	}

}
