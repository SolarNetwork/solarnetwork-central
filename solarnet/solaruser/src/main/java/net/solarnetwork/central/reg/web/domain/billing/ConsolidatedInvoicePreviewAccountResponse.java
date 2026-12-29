/* ==================================================================
 * ConsolidatedInvoicePreviewAccountResponse.java - 30/12/2026 8:30:00 am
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
import net.solarnetwork.central.user.billing.domain.InvoicePreviewState;

/**
 * The status of the preview invoice of an account.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "ConsolidatedInvoicePreviewAccount",
		description = "The state of the preview of one account.")
@JsonPropertyOrder({ "userId", "name", "state", "invoiceNumber", "localizedAmount" })
public interface ConsolidatedInvoicePreviewAccountResponse {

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
	 * Get the state.
	 *
	 * @return the value
	 */
	@Schema(description = BillingApiDocs.PREVIEW_STATE, example = "Done")
	InvoicePreviewState getState();

	/**
	 * Get the invoice number.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The number shown on a preview, the same for all of them. Only if the `state` is `Done`
			and there is something to charge.""", example = "INV-3W5E1125R16CN")
	String getInvoiceNumber();

	/**
	 * Get the localized amount.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The amount of the preview, to show to people. Only if the `state` is `Done` and there
			is something to charge.""", example = "$6.22")
	String getLocalizedAmount();

}
