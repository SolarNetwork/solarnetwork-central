/* ==================================================================
 * InvoiceItemUsageTierResponse.java - 30/12/2026 8:30:00 am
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
 * The usage of an invoice item at one price.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "InvoiceItemUsageTier", description = "The usage and cost at one price.")
@JsonPropertyOrder({ "localizedDescription", "cost", "effectiveRate", "localizedCost",
		"localizedEffectiveRate", "localizedQuantity", "name", "quantity" })
public interface InvoiceItemUsageTierResponse {

	/**
	 * Get the localized description.
	 *
	 * @return the value
	 */
	@Schema(description = "The name of the tier, to show to people.", example = "Tier 1")
	String getLocalizedDescription();

	/**
	 * Get the cost.
	 *
	 * @return the value
	 */
	@Schema(description = "The cost of the `quantity`, not rounded.", example = "2.875")
	BigDecimal getCost();

	/**
	 * Get the effective rate.
	 *
	 * @return the value
	 */
	@Schema(description = "The cost of each unit, cut off after 9 decimals.", example = "0.00000575")
	BigDecimal getEffectiveRate();

	/**
	 * Get the localized cost.
	 *
	 * @return the value
	 */
	@Schema(description = "The `cost`, to show to people.", example = "$2.88")
	String getLocalizedCost();

	/**
	 * Get the localized effective rate.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The `effectiveRate`, to show to people. As it has the decimals of the currency, it
			often is zero.""", example = "$0.00")
	String getLocalizedEffectiveRate();

	/**
	 * Get the localized quantity.
	 *
	 * @return the value
	 */
	@Schema(description = "The `quantity`, to show to people.", example = "500,000")
	String getLocalizedQuantity();

	/**
	 * Get the name.
	 *
	 * @return the value
	 */
	@Schema(description = "The name of the tier.", example = "Tier 1")
	String getName();

	/**
	 * Get the quantity.
	 *
	 * @return the value
	 */
	@Schema(description = "The quantity that was used at this price.", example = "500000")
	BigInteger getQuantity();

}
