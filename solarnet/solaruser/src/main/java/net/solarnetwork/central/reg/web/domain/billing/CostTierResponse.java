/* ==================================================================
 * CostTierResponse.java - 30/12/2026 8:30:00 am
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

import java.math.BigDecimal;
import java.math.BigInteger;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * The price of a kind of usage.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "CostTier", description = "The price of one kind of usage, from a quantity in a month.")
@JsonPropertyOrder({ "cost", "localizedDescription", "name", "quantity" })
public interface CostTierResponse {

	/**
	 * Get the cost.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The price of each unit. It has no currency: it is the same number in the currency of
			the account.""", example = "0.00000575")
	BigDecimal getCost();

	/**
	 * Get the localized description.
	 *
	 * @return the value
	 */
	@Schema(description = "The name of the kind of usage to show to people.",
			example = "Posted Properties")
	String getLocalizedDescription();

	/**
	 * Get the name.
	 *
	 * @return the value
	 */
	@Schema(description = "The key of the kind of usage, such as `datum-props-in`.",
			example = "datum-props-in")
	String getName();

	/**
	 * Get the quantity.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The quantity in a month that must be reached for the price to apply. It applies to the
			units after that, up to the `quantity` of the next tier.""", example = "500000")
	BigInteger getQuantity();

}
