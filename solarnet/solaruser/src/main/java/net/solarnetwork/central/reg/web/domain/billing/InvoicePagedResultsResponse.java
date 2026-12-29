/* ==================================================================
 * InvoicePagedResultsResponse.java - 30/12/2026 8:30:00 am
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
import net.solarnetwork.central.web.domain.PagedResultsResponse;

/**
 * A page of invoices, with totals.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "InvoicePagedResults", description = """
		A page of invoices, with the totals of the invoices on the page. The totals and the
		currency are left out if there are no invoices. There also is a `localizedInvoices`
		list, which is the same as `results`.""")
@JsonPropertyOrder({ "currencyCode", "localizedTotalAmount", "localizedTotalBalance",
		"localizedTotalTaxAmount", "results", "returnedResultCount", "startingOffset", "totalAmount",
		"totalBalance", "totalResults", "totalTaxAmount" })
public interface InvoicePagedResultsResponse extends PagedResultsResponse {

	/**
	 * Get the results.
	 *
	 * @return the value
	 */
	@Schema(description = "The invoices, the most recent one first.")
	List<InvoiceMatchResponse> getResults();

	/**
	 * Get the currency code.
	 *
	 * @return the value
	 */
	@Schema(description = "The currency of the totals: that of the first invoice.", example = "NZD")
	String getCurrencyCode();

	/**
	 * Get the total amount.
	 *
	 * @return the value
	 */
	@Schema(description = "The sum of the `amount` of the invoices.", example = "6.22")
	BigDecimal getTotalAmount();

	/**
	 * Get the total balance.
	 *
	 * @return the value
	 */
	@Schema(description = "The sum of the `balance` of the invoices.", example = "6.22")
	BigDecimal getTotalBalance();

	/**
	 * Get the total tax amount.
	 *
	 * @return the value
	 */
	@Schema(description = "The sum of the `taxAmount` of the invoices.", example = "0.81")
	BigDecimal getTotalTaxAmount();

	/**
	 * Get the localized total amount.
	 *
	 * @return the value
	 */
	@Schema(description = "The `totalAmount`, to show to people.", example = "$6.22")
	String getLocalizedTotalAmount();

	/**
	 * Get the localized total balance.
	 *
	 * @return the value
	 */
	@Schema(description = "The `totalBalance`, to show to people.", example = "$6.22")
	String getLocalizedTotalBalance();

	/**
	 * Get the localized total tax amount.
	 *
	 * @return the value
	 */
	@Schema(description = "The `totalTaxAmount`, to show to people.", example = "$0.81")
	String getLocalizedTotalTaxAmount();

}
