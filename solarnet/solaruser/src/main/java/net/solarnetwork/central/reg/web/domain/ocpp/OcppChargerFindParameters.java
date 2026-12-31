/* ==================================================================
 * OcppChargerFindParameters.java - 31/12/2026 5:24:00 pm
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
import net.solarnetwork.central.web.domain.PagingParameters;

/**
 * OCPP charger list options.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "OcppChargerFindParameters", description = "OCPP charger list options.")
@JsonPropertyOrder({ "orderBy", "max", "offset" })
public interface OcppChargerFindParameters extends PagingParameters {

	/**
	 * Get the order by.
	 *
	 * @return the value
	 */
	@Schema(description = ApiDocs.ORDER_BY_DESCRIPTION + """
			 The keys are `created`, `identifier`, `node`, and `id`.
			If no keys are given, the results are sorted by ID.""", example = "[\"identifier\"]")
	String[] getOrderBy();

}
