/* ==================================================================
 * InvoiceItemUsageResponse.java - 30/12/2026 8:30:00 am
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
import java.util.List;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * The usage of an invoice item.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "InvoiceItemUsage", description = "The usage an invoice item charges for.")
@JsonPropertyOrder({ "amount", "cost", "localizedAmount", "localizedCost", "localizedUnitType",
		"localizedUsageTiers", "unitType" })
public interface InvoiceItemUsageResponse {

	/**
	 * Get the amount.
	 *
	 * @return the value
	 */
	@Schema(description = "The quantity that was used.", example = "1234567")
	BigDecimal getAmount();

	/**
	 * Get the cost.
	 *
	 * @return the value
	 */
	@Schema(description = "The cost of it, not rounded.", example = "5.40925615")
	BigDecimal getCost();

	/**
	 * Get the localized amount.
	 *
	 * @return the value
	 */
	@Schema(description = "The `amount`, to show to people.", example = "1,234,567")
	String getLocalizedAmount();

	/**
	 * Get the localized cost.
	 *
	 * @return the value
	 */
	@Schema(description = "The `cost`, to show to people.", example = "$5.41")
	String getLocalizedCost();

	/**
	 * Get the localized unit type.
	 *
	 * @return the value
	 */
	@Schema(description = "The name of the unit, to show to people.", example = "Properties")
	String getLocalizedUnitType();

	/**
	 * Get the localized usage tiers.
	 *
	 * @return the value
	 */
	@Schema(description = "The usage and cost at each price.")
	List<InvoiceItemUsageTierResponse> getLocalizedUsageTiers();

	/**
	 * Get the unit type.
	 *
	 * @return the value
	 */
	@Schema(description = "The key of the kind of usage, such as `datum-props-in`.",
			example = "datum-props-in")
	String getUnitType();

}
