/* ==================================================================
 * InvoicePreviewStatusResponse.java - 30/12/2026 8:30:00 am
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
 * The status of a preview invoice.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "InvoicePreviewStatus", description = "The state of a preview.")
@JsonPropertyOrder({ "state", "invoice" })
public interface InvoicePreviewStatusResponse {

	/**
	 * Get the state.
	 *
	 * @return the value
	 */
	@Schema(description = BillingApiDocs.PREVIEW_STATE, example = "Done")
	InvoicePreviewState getState();

	/**
	 * Get the invoice.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The preview, if the `state` is `Done`. Left out then if there is nothing to charge.""")
	InvoiceResponse getInvoice();

}
