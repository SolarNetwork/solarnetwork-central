/* ==================================================================
 * ConsolidatedInvoicePreviewStatusResponse.java - 30/12/2026 8:30:00 am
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
import net.solarnetwork.central.user.billing.domain.InvoicePreviewState;

/**
 * The status of a preview consolidated invoice.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "ConsolidatedInvoicePreviewStatus",
		description = "The state of a preview of a consolidated invoice.")
@JsonPropertyOrder({ "state", "accounts", "invoice" })
public interface ConsolidatedInvoicePreviewStatusResponse {

	/**
	 * Get the state.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The state of all the previews together: `Failed` if one of them failed, and `Done`
			once all of them are done.""", example = "Running")
	InvoicePreviewState getState();

	/**
	 * Get the accounts.
	 *
	 * @return the value
	 */
	@Schema(description = "The state of the preview of each account.")
	List<ConsolidatedInvoicePreviewAccountResponse> getAccounts();

	/**
	 * Get the invoice.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The preview, if the `state` is `Done`. Left out then if there is nothing to charge.""")
	InvoiceResponse getInvoice();

}
