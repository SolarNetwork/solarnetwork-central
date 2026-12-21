/* ==================================================================
 * NodeAssociationResultResponse.java - 18/12/2026 4:32:24 pm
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

package net.solarnetwork.central.reg.web.domain.node;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * The JSON response of a node association.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "NodeAssociationResult", description = """
		The JSON response of a node association. Unlike other methods, the details are in a
		`result` property, with no `success` property.""")
public interface NodeAssociationResultResponse {

	@Schema(description = "The new node's details and certificate.")
	NodeAssociationResponse getResult();

}
