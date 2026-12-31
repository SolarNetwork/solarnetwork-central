/* ==================================================================
 * OcppChargerStatusFindParameters.java - 31/12/2026 5:26:00 pm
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
 * Charger status search criteria.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "OcppChargerStatusFindParameters", description = "Charger status search criteria.")
@JsonPropertyOrder({ "startDate", "endDate", "chargePointId", "chargePointIds", "identifier",
		"identifiers", "orderBy", "max", "offset" })
public interface OcppChargerStatusFindParameters extends DateRangeParameters, PagingParameters {

	@Override
	@Schema(description = "The **inclusive** start of the `connectedDate` to match, "
			+ ApiDocs.DATE_FORMS + ", in the UTC time zone.", example = "2026-12-01")
	String getStartDate();

	@Override
	@Schema(description = "The **exclusive** end of the `connectedDate` to match, " + ApiDocs.DATE_FORMS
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
	 * Get the identifier.
	 *
	 * @return the value
	 */
	@Schema(description = "A single `sessionId` to match.")
	String getIdentifier();

	/**
	 * Get the identifiers.
	 *
	 * @return the value
	 */
	@Schema(description = "A list of `sessionId` values to match. " + ApiDocs.LIST_FORMS)
	String[] getIdentifiers();

	/**
	 * Get the order by.
	 *
	 * @return the value
	 */
	@Schema(description = ApiDocs.ORDER_BY_DESCRIPTION + """
			 The keys are `charger`, `created`, and `time`, for the `connectedDate`.
			If no keys are given, the results are sorted by charger.""", example = "[\"time~\"]")
	String[] getOrderBy();

}
