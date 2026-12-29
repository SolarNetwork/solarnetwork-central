/* ==================================================================
 * CostTiersResponse.java - 30/12/2026 8:30:00 am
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

package net.solarnetwork.central.reg.web.domain.billing;

import java.util.List;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Prices with their start date.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "CostTiers", description = "The prices that apply from a date.")
@JsonPropertyOrder({ "date", "tiers" })
public interface CostTiersResponse {

	/**
	 * Get the date.
	 *
	 * @return the value
	 */
	@Schema(description = "The first day the prices apply, in `YYYY-MM-DD` form.",
			example = "2025-02-01")
	String getDate();

	/**
	 * Get the tiers.
	 *
	 * @return the value
	 */
	@Schema(description = "The prices, in order of `name` and `quantity`.")
	List<CostTierResponse> getTiers();

}
