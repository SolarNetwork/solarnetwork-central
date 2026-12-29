/* ==================================================================
 * InvoiceMatchResponse.java - 30/12/2026 8:30:00 am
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
import net.solarnetwork.central.reg.web.domain.UserApiDocs;

/**
 * A summary of an invoice.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "InvoiceMatch", description = "A summary of an invoice.")
@JsonPropertyOrder({ "amount", "balance", "consolidated", "consolidatedInvoiceNumber", "created",
		"currencyCode", "id", "invoiceNumber", "localizedAmount", "localizedBalance", "localizedDate",
		"taxAmount", "timeZoneId" })
public interface InvoiceMatchResponse {

	/**
	 * Get the amount.
	 *
	 * @return the value
	 */
	@Schema(description = "The total amount, including tax.", example = "6.22")
	BigDecimal getAmount();

	/**
	 * Get the balance.
	 *
	 * @return the value
	 */
	@Schema(description = "The amount that is not paid yet.", example = "6.22")
	BigDecimal getBalance();

	/**
	 * Get the consolidated.
	 *
	 * @return the value
	 */
	@Schema(description = """
			`true` for a consolidated invoice: use the consolidated invoice methods with its `id`.""",
			example = "false")
	boolean getConsolidated();

	/**
	 * Get the consolidated invoice number.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The number of the consolidated invoice that this invoice is part of. Left out if there
			is none.""")
	String getConsolidatedInvoiceNumber();

	/**
	 * Get the creation date.
	 *
	 * @return the value
	 */
	@Schema(description = "The date the invoice was made, " + UserApiDocs.TIMESTAMP_FORM + ".",
			example = "2026-11-30 14:00:00Z")
	String getCreated();

	/**
	 * Get the currency code.
	 *
	 * @return the value
	 */
	@Schema(description = "The currency of the amounts, as an ISO 4217 currency code.", example = "NZD")
	String getCurrencyCode();

	/**
	 * Get the ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of the invoice, to use in other methods.", example = "2001")
	String getId();

	/**
	 * Get the invoice number.
	 *
	 * @return the value
	 */
	@Schema(description = "The number shown on the invoice.", example = "INV-1JL")
	String getInvoiceNumber();

	/**
	 * Get the localized amount.
	 *
	 * @return the value
	 */
	@Schema(description = "The `amount`, to show to people.", example = "$6.22")
	String getLocalizedAmount();

	/**
	 * Get the localized balance.
	 *
	 * @return the value
	 */
	@Schema(description = "The `balance`, to show to people.", example = "$6.22")
	String getLocalizedBalance();

	/**
	 * Get the localized date.
	 *
	 * @return the value
	 */
	@Schema(description = "The date the invoice was made, to show to people.",
			example = "Tuesday, 1 December 2026")
	String getLocalizedDate();

	/**
	 * Get the tax amount.
	 *
	 * @return the value
	 */
	@Schema(description = "The total amount of tax.", example = "0.81")
	BigDecimal getTaxAmount();

	/**
	 * Get the time zone.
	 *
	 * @return the value
	 */
	@Schema(description = "The time zone of the account when the invoice was made.",
			example = "Pacific/Auckland")
	String getTimeZoneId();

}
