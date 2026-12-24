/* ==================================================================
 * DatumMaintenanceController.java - 10/04/2019 11:54:16 am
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
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;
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
import net.solarnetwork.central.datum.biz.DatumMaintenanceBiz;
import net.solarnetwork.central.datum.domain.DatumFilterCommand;
import net.solarnetwork.central.datum.domain.GeneralNodeDatumKindPK;
import net.solarnetwork.central.datum.domain.StaleAggregateDatum;
import net.solarnetwork.central.reg.web.domain.UserApiDocs;
import net.solarnetwork.central.reg.web.domain.datum.DatumApiExamples;
import net.solarnetwork.central.reg.web.domain.datum.StaleAggregateDatumFindParameters;
import net.solarnetwork.central.reg.web.domain.datum.StaleAggregateDatumMarkParameters;
import net.solarnetwork.central.web.GlobalExceptionRestController;
import net.solarnetwork.central.web.domain.ApiDocs;
import net.solarnetwork.central.web.domain.ApiExamples;
import net.solarnetwork.central.web.domain.ResultResponse;
import net.solarnetwork.dao.FilterResults;
import net.solarnetwork.domain.Result;

/**
 * Web controller for datum maintenance functions.
 *
 * @author matt
 * @version 2.2
 * @since 1.39
 */
@GlobalExceptionRestController
@RestController("v1DatumMaintenanceController")
@RequestMapping(value = { "/u/sec/datum/maint", "/api/v1/sec/datum/maint" })
// @formatter:off
@Tag(name = "datum-maintenance", description = """
		Methods to list the datum aggregates that are waiting to be re-computed, and to have more of
		them re-computed.""",
		externalDocs = @ExternalDocumentation(description = "SolarNet aggregation",
				url = ApiDocs.AGGREGATION_GUIDE_URL))
// @formatter:on
public class DatumMaintenanceController {

	private final DatumMaintenanceBiz datumMaintenanceBiz;

	/**
	 * Constructor.
	 *
	 * @param datumMaintenanceBiz
	 *        the biz to use
	 */
	@Autowired
	public DatumMaintenanceController(DatumMaintenanceBiz datumMaintenanceBiz) {
		super();
		this.datumMaintenanceBiz = datumMaintenanceBiz;
	}

	/**
	 * Find datum aggregates marked as "stale".
	 *
	 * <p>
	 * The following criteria should be specified at a minimum:
	 * </p>
	 *
	 * <ul>
	 * <li>node ID(s)</li>
	 * <li>source ID(s)</li>
	 * <li>start date (inclusive)</li>
	 * <li>end date (exclusive)</li>
	 * </ul>
	 *
	 * @param criteria
	 *        the search criteria
	 * @return the results
	 * @since 1.1
	 */
	// @formatter:off
	@Operation(operationId = "staleDatumAggregateList",
			summary = "List stale datum aggregates",
			description = """
					List the aggregate periods of node datum streams that are _stale_: waiting to be
					re-computed. SolarNetwork marks a period as stale when its datum change, and re-computes
					it soon afterwards, so there are usually few or none.

					At least one node ID is required, and the other criteria are optional. `localStartDate`
					and `localEndDate` only work together.""",
			externalDocs = @ExternalDocumentation(description = "Datum maintenance aggregates stale list",
					url = UserApiDocs.USER_API_URL + "#datum-maintenance-aggregates-stale-list"),
			parameters = @Parameter(name = "criteria", description = "The search criteria.",
					schema = @Schema(implementation = StaleAggregateDatumFindParameters.class),
					style = ParameterStyle.FORM, explode = Explode.TRUE))
	@ApiResponse(responseCode = "200", description = "The matching stale aggregate periods.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "list", summary = "Stale datum aggregates",
					value = DatumApiExamples.STALE_AGGREGATE_LIST)))
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = "/agg/stale", method = RequestMethod.GET)
	public Result<FilterResults<StaleAggregateDatum, GeneralNodeDatumKindPK>> findStaleAggregatesDatum(
			DatumFilterCommand criteria) {
		FilterResults<StaleAggregateDatum, GeneralNodeDatumKindPK> results = datumMaintenanceBiz
				.findStaleAggregateDatum(criteria, criteria.getSortDescriptors(), criteria.getOffset(),
						criteria.getMax());
		return success(results);
	}

	/**
	 * Mark a set of datum aggregates as "stale" so they are re-computed.
	 *
	 * <p>
	 * The following criteria should be specified at a minimum:
	 * </p>
	 *
	 * <ul>
	 * <li>node ID(s)</li>
	 * <li>source ID(s)</li>
	 * <li>start date (inclusive)</li>
	 * <li>end date (exclusive)</li>
	 * </ul>
	 *
	 * @param criteria
	 *        the datum criteria to mark
	 * @return empty response
	 */
	// @formatter:off
	@Operation(operationId = "staleDatumAggregateMark",
			summary = "Mark datum aggregates as stale",
			description = """
					Mark the aggregate periods of node datum streams in a date range as _stale_, so they are
					re-computed. This is not normally needed, as SolarNetwork does it whenever datum change.
					Use it if some aggregate data does not match the datum it was computed from.

					At least one node ID, at least one source ID, and a date range are required. The date
					range is both `startDate` and `endDate`, or both `localStartDate` and `localEndDate`. To
					mark all the sources of a node, match them with `sourceIds=**,/**`.

					The periods are re-computed after the response, so the data takes some time to change:
					the longer the date range and the more sources there are, the longer it takes. The list
					stale datum aggregates method shows the periods still to be done. Marking a long date
					range of several sources can take too long for one request, which then gets a `504`
					response, so mark it in smaller parts.""",
			externalDocs = @ExternalDocumentation(description = "Datum maintenance aggregates stale mark",
					url = UserApiDocs.USER_API_URL + "#datum-maintenance-aggregates-stale-mark"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
			content = @Content(mediaType = MediaType.APPLICATION_FORM_URLENCODED_VALUE,
					schema = @Schema(implementation = StaleAggregateDatumMarkParameters.class),
					examples = @ExampleObject(name = "source", summary = "One source, for part of a month",
							value = DatumApiExamples.STALE_AGGREGATE_MARK_INPUT)))
	@ApiResponse(responseCode = "200", description = "The aggregate periods, if any, were marked as stale.",
			content = @Content(schema = @Schema(implementation = ResultResponse.class),
					examples = @ExampleObject(name = "success", summary = "Success",
							value = ApiExamples.SUCCESS)))
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = { "/agg/stale", "/agg/mark-stale" }, method = RequestMethod.POST)
	public Result<Void> markDatumAggregatesStale(@Parameter(hidden = true) DatumFilterCommand criteria) {
		datumMaintenanceBiz.markDatumAggregatesStale(criteria);
		return success();
	}
}
