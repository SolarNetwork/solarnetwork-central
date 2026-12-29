/* ==================================================================
 * InvoiceAccountResponse.java - 30/12/2026 8:30:00 am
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

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * The invoice of an account in a consolidated invoice.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "InvoiceAccount", description = "The invoice of one account, in a consolidated invoice.")
@JsonPropertyOrder({ "userId", "name", "invoiceNumber", "localizedAmount" })
public interface InvoiceAccountResponse {

	/**
	 * Get the user ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of the user the account belongs to.", example = "123")
	Long getUserId();

	/**
	 * Get the name.
	 *
	 * @return the value
	 */
	@Schema(description = "The name in the billing address of the account.", example = "Tester Dude")
	String getName();

	/**
	 * Get the invoice number.
	 *
	 * @return the value
	 */
	@Schema(description = "The number of the invoice of the account.", example = "INV-1JL")
	String getInvoiceNumber();

	/**
	 * Get the localized amount.
	 *
	 * @return the value
	 */
	@Schema(description = "The amount of the invoice of the account, to show to people.",
			example = "$6.22")
	String getLocalizedAmount();

}
