/* ==================================================================
 * OcppChargerActionStatusFindParameters.java - 31/12/2026 5:27:00 pm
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

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;
import net.solarnetwork.central.web.domain.ApiDocs;
import net.solarnetwork.central.web.domain.DateRangeParameters;
import net.solarnetwork.central.web.domain.PagingParameters;

/**
 * Charger action status search criteria.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "OcppChargerActionStatusFindParameters",
		description = "Charger action status search criteria.")
@JsonPropertyOrder({ "startDate", "endDate", "chargePointId", "chargePointIds", "evseId", "evseIds",
		"connectorId", "connectorIds", "action", "actions", "orderBy", "max", "offset" })
public interface OcppChargerActionStatusFindParameters extends DateRangeParameters, PagingParameters {

	@Override
	@Schema(description = "The **inclusive** start of the `ts` date to match, " + ApiDocs.DATE_FORMS
			+ ", in the UTC time zone.", example = "2026-12-01")
	String getStartDate();

	@Override
	@Schema(description = "The **exclusive** end of the `ts` date to match, " + ApiDocs.DATE_FORMS
			+ ", in the UTC time zone.", example = "2027-01-01")
	String getEndDate();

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
	 * Get the action.
	 *
	 * @return the value
	 */
	@Schema(description = "A single OCPP message name to match.")
	String getAction();

	/**
	 * Get the actions.
	 *
	 * @return the value
	 */
	@Schema(description = "A list of OCPP message names to match. " + ApiDocs.LIST_FORMS)
	String[] getActions();

	/**
	 * Get the order by.
	 *
	 * @return the value
	 */
	@Schema(description = ApiDocs.ORDER_BY_DESCRIPTION + """
			 The keys are `action`, `charger`,
			`connector`, `created`, `evse`, and `time`, for the `ts` date.
			If no keys are given, the results are sorted by charger,
			EVSE, connector, and action.""", example = "[\"time~\"]")
	String[] getOrderBy();

}
