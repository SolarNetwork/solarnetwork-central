/* ==================================================================
 * ConsolidatedInvoiceFindParameters.java - 30/12/2026 8:30:00 am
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
import net.solarnetwork.central.web.domain.PagingParameters;

/**
 * Consolidated invoice search criteria.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "ConsolidatedInvoiceFindParameters",
		description = "Consolidated invoice search criteria.")
@JsonPropertyOrder({ "unpaid", "max", "offset" })
public interface ConsolidatedInvoiceFindParameters extends PagingParameters {

	@Override
	@Schema(description = """
			A positive integer for the maximum number of invoices to return. All matching invoices are
			returned without it.""", minimum = "1")
	Integer getMax();

	/**
	 * Get the unpaid flag.
	 *
	 * @return the value
	 */
	@Schema(description = """
			`true` for only the invoices that are not fully paid, or `false` for only those that are.
			All invoices are returned without it.""")
	Boolean getUnpaid();

}
