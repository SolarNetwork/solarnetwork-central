/* ==================================================================
 * DatumExpireFilterResponse.java - 27/12/2026 8:20:00 am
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

package net.solarnetwork.central.reg.web.domain.expire;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * The datum an expire policy applies to, with the aggregation name.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "DatumExpireFilter", description = "The datum an expire policy applies to.")
@JsonPropertyOrder({ "nodeIds", "sourceIds", "aggregation", "aggregationKey" })
public interface DatumExpireFilterResponse extends DatumExpireFilterInput {

	/**
	 * Get the key of the largest aggregation to delete.
	 *
	 * @return the value
	 */
	@Override
	@Schema(description = ExpireApiDocs.POLICY_AGGREGATION_KEY,
			allowableValues = { "0", "15m", "h", "d", "M" }, example = "0")
	String getAggregationKey();

	/**
	 * Get the name of the largest aggregation to delete.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The name of the `aggregationKey`. Left out if the policy was saved without one.""",
			allowableValues = { "None", "FifteenMinute", "Hour", "Day", "Month" }, example = "None")
	String getAggregation();

}
