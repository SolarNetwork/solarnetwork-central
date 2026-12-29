/* ==================================================================
 * InvoiceFindParameters.java - 30/12/2026 8:30:00 am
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
 * Invoice search criteria.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "InvoiceFindParameters", description = "Invoice search criteria.")
@JsonPropertyOrder({ "unpaid", "includeConsolidated", "max", "offset" })
public interface InvoiceFindParameters extends ConsolidatedInvoiceFindParameters {

	@Override
	@Schema(description = """
			A non-negative integer for the starting offset of the results to return. It is only used
			together with `max`, to return individual _pages_ of the overall results.""", minimum = "0")
	Long getOffset();

	/**
	 * Get the consolidated flag.
	 *
	 * @return the value
	 */
	@Schema(description = """
			`true` to list the consolidated invoices of the account as well, and to leave out the
			invoices that are part of any consolidated invoice. Only the invoices of the account
			itself are listed otherwise, all of them.""")
	Boolean getIncludeConsolidated();

}
