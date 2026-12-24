/* ==================================================================
 * NodeInstructionFindParameters.java - 25/12/2026 10:51:14 am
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

package net.solarnetwork.central.reg.web.domain.instruction;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;
import net.solarnetwork.central.web.domain.ApiDocs;
import net.solarnetwork.central.web.domain.DateRangeParameters;
import net.solarnetwork.domain.InstructionStatus.InstructionState;

/**
 * Node instruction search criteria.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "NodeInstructionFindParameters", description = "Node instruction search criteria.")
@JsonPropertyOrder({ "nodeId", "nodeIds", "instructionIds", "state", "states", "startDate", "endDate" })
public interface NodeInstructionFindParameters extends DateRangeParameters {

	/**
	 * Get the node ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of a node to list the instructions of.")
	Long getNodeId();

	/**
	 * Get the node IDs.
	 *
	 * @return the value
	 */
	@Schema(description = "A list of node IDs to list the instructions of. This takes precedence over `nodeId`. "
			+ ApiDocs.LIST_FORMS)
	Long[] getNodeIds();

	/**
	 * Get the instruction IDs.
	 *
	 * @return the value
	 */
	@Schema(description = "A list of instruction IDs to match. " + ApiDocs.LIST_FORMS)
	Long[] getInstructionIds();

	/**
	 * Get the state.
	 *
	 * @return the value
	 */
	@Schema(description = "An " + InstructionApiDocs.STATE_LINK + " to match.")
	InstructionState getState();

	/**
	 * Get the states.
	 *
	 * @return the value
	 */
	@Schema(description = "A list of states to match. This takes precedence over `state`. "
			+ ApiDocs.LIST_FORMS)
	InstructionState[] getStates();

}
