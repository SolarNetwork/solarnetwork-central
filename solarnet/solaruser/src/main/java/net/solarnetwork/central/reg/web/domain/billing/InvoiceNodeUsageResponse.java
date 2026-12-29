/* ==================================================================
 * InvoiceNodeUsageResponse.java - 30/12/2026 8:30:00 am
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

import java.math.BigInteger;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;
import net.solarnetwork.central.reg.web.domain.UserApiDocs;

/**
 * The usage of a node on an invoice.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "InvoiceNodeUsage",
		description = "The usage of a node. The costs are not known for each node.")
@JsonPropertyOrder({ "created", "datumDaysStored", "datumOut", "datumPropertiesIn", "description",
		"fluxDataIn", "instructionsIssued", "invoiceId", "nodeId" })
public interface InvoiceNodeUsageResponse {

	/**
	 * Get the creation date.
	 *
	 * @return the value
	 */
	@Schema(description = "The date the invoice was made, " + UserApiDocs.TIMESTAMP_FORM + ".",
			example = "2026-11-30 14:00:00Z")
	String getCreated();

	/**
	 * Get the datum days stored.
	 *
	 * @return the value
	 */
	@Schema(description = "The number of datum stored on each day, added up.", example = "300")
	BigInteger getDatumDaysStored();

	/**
	 * Get the datum out.
	 *
	 * @return the value
	 */
	@Schema(description = "The number of datum in the results of queries.", example = "2400")
	BigInteger getDatumOut();

	/**
	 * Get the datum properties in.
	 *
	 * @return the value
	 */
	@Schema(description = "The number of datum properties that were posted.", example = "1234567")
	BigInteger getDatumPropertiesIn();

	/**
	 * Get the description.
	 *
	 * @return the value
	 */
	@Schema(description = "The name of the node. Left out if it has none.", example = "Workshop")
	String getDescription();

	/**
	 * Get the flux data in.
	 *
	 * @return the value
	 */
	@Schema(description = "The number of bytes that were published to SolarFlux.", example = "0")
	BigInteger getFluxDataIn();

	/**
	 * Get the instructions issued.
	 *
	 * @return the value
	 */
	@Schema(description = "The number of instructions that were given to the node.", example = "0")
	BigInteger getInstructionsIssued();

	/**
	 * Get the invoice ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of the invoice.", example = "2001")
	Long getInvoiceId();

	/**
	 * Get the node ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of the node.", example = "123")
	Long getNodeId();

}
