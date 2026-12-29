/* ==================================================================
 * InvoiceTaxTotalResponse.java - 30/12/2026 8:30:00 am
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
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * The total of a kind of tax.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "InvoiceTaxTotal", description = "The total of one kind of tax on an invoice.")
@JsonPropertyOrder({ "amount", "id", "localizedAmount", "localizedDescription", "localizedEndDate",
		"localizedStartDate" })
public interface InvoiceTaxTotalResponse {

	/**
	 * Get the amount.
	 *
	 * @return the value
	 */
	@Schema(description = "The amount of tax.", example = "0.81")
	BigDecimal getAmount();

	/**
	 * Get the ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of the first invoice item with this tax.",
			example = "c13d13e9-080b-475c-a929-040bb1c88a7b")
	String getId();

	/**
	 * Get the localized amount.
	 *
	 * @return the value
	 */
	@Schema(description = "The `amount`, to show to people.", example = "$0.81")
	String getLocalizedAmount();

	/**
	 * Get the localized description.
	 *
	 * @return the value
	 */
	@Schema(description = "The name of the tax, to show to people.", example = "GST")
	String getLocalizedDescription();

	/**
	 * Get the localized end date.
	 *
	 * @return the value
	 */
	@Schema(description = "The day after the last day the tax is for, to show to people.",
			example = "1 Dec 2026")
	String getLocalizedEndDate();

	/**
	 * Get the localized start date.
	 *
	 * @return the value
	 */
	@Schema(description = "The first day the tax is for, to show to people.", example = "1 Nov 2026")
	String getLocalizedStartDate();

}
