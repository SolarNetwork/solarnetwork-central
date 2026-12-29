/* ==================================================================
 * InvoiceResponse.java - 30/12/2026 8:30:00 am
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
import net.solarnetwork.central.reg.web.domain.UserApiDocs;

/**
 * An invoice.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "Invoice", description = """
		An invoice, or a preview of one. Some lists are repeated under other names that start
		with `localized`, for the web pages of SolarUser. Those are not described here.""")
@JsonPropertyOrder({ "amount", "balance", "consolidated", "consolidatedInvoiceNumber", "created",
		"creditAmount", "currencyCode", "draft", "id", "invoiceItems", "invoiceMonth", "invoiceNumber",
		"localizedAccountInvoices", "localizedAmount", "localizedBalance", "localizedCreditAmount",
		"localizedDate", "localizedInvoiceDateRange", "localizedNonTaxAmount",
		"localizedRemainingCreditAmount", "localizedTaxAmount",
		"localizedTaxInvoiceItemsGroupedByDescription", "nodeUsageRecords", "remainingCreditAmount",
		"taxAmount", "timeZoneId" })
public interface InvoiceResponse {

	/**
	 * Get the amount.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The total amount, including tax and credit. The amounts of a preview are not rounded.""",
			example = "6.22")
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
	@Schema(description = "`true` for a consolidated invoice.", example = "false")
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
	 * Get the credit amount.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The total amount of credit used, as a negative number. Left out if there is none.""")
	BigDecimal getCreditAmount();

	/**
	 * Get the currency code.
	 *
	 * @return the value
	 */
	@Schema(description = "The currency of the amounts, as an ISO 4217 currency code.", example = "NZD")
	String getCurrencyCode();

	/**
	 * Get the draft.
	 *
	 * @return the value
	 */
	@Schema(description = "`true` for a preview.", example = "false")
	boolean getDraft();

	/**
	 * Get the ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of the invoice, to use in other methods.", example = "2001")
	String getId();

	/**
	 * Get the invoice items.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The items of the invoice. Those of a consolidated invoice are the items of all its
			accounts.""")
	List<InvoiceItemResponse> getInvoiceItems();

	/**
	 * Get the invoice month.
	 *
	 * @return the value
	 */
	@Schema(description = "The month the invoice is for, in `YYYY-MM` form.", example = "2026-11")
	String getInvoiceMonth();

	/**
	 * Get the invoice number.
	 *
	 * @return the value
	 */
	@Schema(description = "The number shown on the invoice.", example = "INV-1JL")
	String getInvoiceNumber();

	/**
	 * Get the localized account invoices.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The invoices that a consolidated invoice is made of. Left out for other invoices.""")
	List<InvoiceAccountResponse> getLocalizedAccountInvoices();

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
	 * Get the localized credit amount.
	 *
	 * @return the value
	 */
	@Schema(description = "The `creditAmount`, to show to people.")
	String getLocalizedCreditAmount();

	/**
	 * Get the localized date.
	 *
	 * @return the value
	 */
	@Schema(description = "The date the invoice was made, to show to people.",
			example = "1 December 2026")
	String getLocalizedDate();

	/**
	 * Get the localized invoice date range.
	 *
	 * @return the value
	 */
	@Schema(description = "The `invoiceMonth`, to show to people.", example = "Nov 2026")
	String getLocalizedInvoiceDateRange();

	/**
	 * Get the localized non tax amount.
	 *
	 * @return the value
	 */
	@Schema(description = "The amount without tax and credit, to show to people.", example = "$5.41")
	String getLocalizedNonTaxAmount();

	/**
	 * Get the localized remaining credit amount.
	 *
	 * @return the value
	 */
	@Schema(description = "The `remainingCreditAmount`, to show to people.")
	String getLocalizedRemainingCreditAmount();

	/**
	 * Get the localized tax amount.
	 *
	 * @return the value
	 */
	@Schema(description = "The `taxAmount`, to show to people.", example = "$0.81")
	String getLocalizedTaxAmount();

	/**
	 * Get the localized tax invoice items grouped by description.
	 *
	 * @return the value
	 */
	@Schema(description = "The total of each kind of tax.")
	List<InvoiceTaxTotalResponse> getLocalizedTaxInvoiceItemsGroupedByDescription();

	/**
	 * Get the node usage records.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The usage of each node, in order of node ID. Empty for a consolidated invoice.""")
	List<InvoiceNodeUsageResponse> getNodeUsageRecords();

	/**
	 * Get the remaining credit amount.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The credit that was left after the invoice. Left out if there is none.""")
	BigDecimal getRemainingCreditAmount();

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
