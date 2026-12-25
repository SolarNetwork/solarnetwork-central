/* ==================================================================
 * NodeInstructionStateUpdateParameters.java - 25/12/2026 10:53:40 am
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
import net.solarnetwork.domain.InstructionStatus.InstructionState;

/**
 * The form fields of a node instruction state update.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "NodeInstructionStateUpdateParameters",
		description = "The new state, and the instructions to change: by their IDs, or by criteria.")
@JsonPropertyOrder({ "state", "id", "ids", "nodeId", "nodeIds", "instructionId", "instructionIds",
		"states", "startDate", "endDate" })
public interface NodeInstructionStateUpdateParameters {

	/**
	 * Get the new state.
	 *
	 * @return the value
	 */
	@Schema(description = "The new " + InstructionApiDocs.STATE_LINK + ".",
			requiredMode = Schema.RequiredMode.REQUIRED, example = "Declined")
	InstructionState getState();

	/**
	 * Get the instruction ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of one instruction to change.", example = "4316548")
	Long getId();

	/**
	 * Get the instruction IDs.
	 *
	 * @return the value
	 */
	@Schema(description = """
			A comma-delimited list of IDs of the instructions to change. This takes precedence over
			`id`.""")
	String getIds();

	/**
	 * Get the node ID to match.
	 *
	 * @return the value
	 */
	@Schema(description = "With criteria, the ID of a node to match.")
	Long getNodeId();

	/**
	 * Get the node IDs to match.
	 *
	 * @return the value
	 */
	@Schema(description = """
			With criteria, a comma-delimited list of node IDs to match. This takes precedence over
			`nodeId`.""")
	String getNodeIds();

	/**
	 * Get the instruction ID to match.
	 *
	 * @return the value
	 */
	@Schema(description = "With criteria, the ID of an instruction to match.")
	Long getInstructionId();

	/**
	 * Get the instruction IDs to match.
	 *
	 * @return the value
	 */
	@Schema(description = """
			With criteria, a comma-delimited list of instruction IDs to match. This takes precedence
			over `instructionId`.""")
	String getInstructionIds();

	/**
	 * Get the states to match.
	 *
	 * @return the value
	 */
	@Schema(description = """
			With criteria, a comma-delimited list of states to match. Instructions in any state match
			without it.""")
	String getStates();

	/**
	 * Get the start date to match.
	 *
	 * @return the value
	 */
	@Schema(description = "With criteria, an **inclusive** starting instruction date to match, "
			+ ApiDocs.DATE_FORMS + ". The date must be provided in the UTC time zone.")
	String getStartDate();

	/**
	 * Get the end date to match.
	 *
	 * @return the value
	 */
	@Schema(description = "With criteria, an **exclusive** ending instruction date to match, "
			+ ApiDocs.DATE_FORMS + ". The date must be provided in the UTC time zone.")
	String getEndDate();

}
