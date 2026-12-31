/* ==================================================================
 * OcppSessionFindParameters.java - 31/12/2026 5:28:00 pm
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

package net.solarnetwork.central.reg.web.domain.ocpp;

import java.util.UUID;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;
import net.solarnetwork.central.web.domain.ApiDocs;
import net.solarnetwork.central.web.domain.DateRangeParameters;
import net.solarnetwork.central.web.domain.PagingParameters;
import net.solarnetwork.ocpp.domain.ChargeSessionEndReason;

/**
 * Charge session search criteria.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "OcppSessionFindParameters", description = "Charge session search criteria.")
@JsonPropertyOrder({ "startDate", "endDate", "active", "chargePointId", "chargePointIds", "identifier",
		"identifiers", "evseId", "evseIds", "connectorId", "connectorIds", "chargeSessionId",
		"chargeSessionIds", "transactionId", "transactionIds", "endReason", "endReasons", "orderBy",
		"max", "offset" })
public interface OcppSessionFindParameters extends DateRangeParameters, PagingParameters {

	@Override
	@Schema(description = "The **inclusive** start of the session start dates to match, "
			+ ApiDocs.DATE_FORMS + ", in the UTC time zone.", example = "2026-12-01")
	String getStartDate();

	@Override
	@Schema(description = "The **exclusive** end of the session start dates to match, "
			+ ApiDocs.DATE_FORMS + ", in the UTC time zone.", example = "2027-01-01")
	String getEndDate();

	/**
	 * Get the active flag.
	 *
	 * @return the value
	 */
	@Schema(description = """
			`true` to match only sessions that have not ended, or `false` for only those that have.""")
	Boolean getActive();

	/**
	 * Get the charge point ID.
	 *
	 * @return the value
	 */
	@Schema(description = "A single charger ID to match.")
	Long getChargePointId();

	/**
	 * Get the charge point IDs.
	 *
	 * @return the value
	 */
	@Schema(description = "A list of charger IDs to match. " + ApiDocs.LIST_FORMS)
	Long[] getChargePointIds();

	/**
	 * Get the identifier.
	 *
	 * @return the value
	 */
	@Schema(description = "A single `info.id` identifier of a charger to match.")
	String getIdentifier();

	/**
	 * Get the identifiers.
	 *
	 * @return the value
	 */
	@Schema(description = "A list of `info.id` identifiers of chargers to match. " + ApiDocs.LIST_FORMS)
	String[] getIdentifiers();

	/**
	 * Get the EVSE ID.
	 *
	 * @return the value
	 */
	@Schema(description = "A single EVSE ID to match.")
	Integer getEvseId();

	/**
	 * Get the EVSE IDs.
	 *
	 * @return the value
	 */
	@Schema(description = "A list of EVSE IDs to match. " + ApiDocs.LIST_FORMS)
	Integer[] getEvseIds();

	/**
	 * Get the connector ID.
	 *
	 * @return the value
	 */
	@Schema(description = "A single connector ID to match.")
	Integer getConnectorId();

	/**
	 * Get the connector IDs.
	 *
	 * @return the value
	 */
	@Schema(description = "A list of connector IDs to match. " + ApiDocs.LIST_FORMS)
	Integer[] getConnectorIds();

	/**
	 * Get the charge session ID.
	 *
	 * @return the value
	 */
	@Schema(description = "A single session ID to match.")
	UUID getChargeSessionId();

	/**
	 * Get the charge session IDs.
	 *
	 * @return the value
	 */
	@Schema(description = "A list of session IDs to match. " + ApiDocs.LIST_FORMS)
	UUID[] getChargeSessionIds();

	/**
	 * Get the transaction ID.
	 *
	 * @return the value
	 */
	@Schema(description = "A single transaction ID to match.")
	String getTransactionId();

	/**
	 * Get the transaction IDs.
	 *
	 * @return the value
	 */
	@Schema(description = "A list of transaction IDs to match. " + ApiDocs.LIST_FORMS)
	String[] getTransactionIds();

	/**
	 * Get the end reason.
	 *
	 * @return the value
	 */
	@Schema(description = "A single end reason to match.")
	ChargeSessionEndReason getEndReason();

	/**
	 * Get the end reasons.
	 *
	 * @return the value
	 */
	@Schema(description = "A list of end reasons to match. " + ApiDocs.LIST_FORMS)
	ChargeSessionEndReason[] getEndReasons();

	/**
	 * Get the order by.
	 *
	 * @return the value
	 */
	@Schema(description = ApiDocs.ORDER_BY_DESCRIPTION + """
			 The keys are `charger`, `evse`, `connector`,
			`date`, and `id`, in lower or upper case.
			If no keys are given, the results are sorted by charger,
			EVSE, connector, and start date.""", example = "[\"date~\"]")
	String[] getOrderBy();

}
