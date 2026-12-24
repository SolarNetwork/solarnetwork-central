/* ==================================================================
 * InstructionTaskFindParameters.java - 25/12/2026 11:33:05 am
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
import net.solarnetwork.central.web.domain.PagingParameters;

/**
 * Instruction task search criteria.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "InstructionTaskFindParameters", description = "Instruction task search criteria.")
@JsonPropertyOrder({ "nodeId", "nodeIds", "topic", "topics", "taskId", "taskIds", "claimableJobStates",
		"max", "offset" })
public interface InstructionTaskFindParameters extends PagingParameters {

	/**
	 * Get the node ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of a single node to match.")
	Long getNodeId();

	/**
	 * Get the node IDs.
	 *
	 * @return the value
	 */
	@Schema(description = "A list of node IDs to match. " + ApiDocs.LIST_FORMS)
	Long[] getNodeIds();

	/**
	 * Get the topic.
	 *
	 * @return the value
	 */
	@Schema(description = "A single instruction topic to match.")
	String getTopic();

	/**
	 * Get the topics.
	 *
	 * @return the value
	 */
	@Schema(description = "A list of instruction topics to match. " + ApiDocs.LIST_FORMS)
	String[] getTopics();

	/**
	 * Get the task ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of a single task to match.")
	Long getTaskId();

	/**
	 * Get the task IDs.
	 *
	 * @return the value
	 */
	@Schema(description = "A list of task IDs to match. " + ApiDocs.LIST_FORMS)
	Long[] getTaskIds();

	/**
	 * Get the states.
	 *
	 * @return the value
	 */
	@Schema(description = "A list of task states to match. " + ApiDocs.LIST_FORMS)
	InstructionTaskState[] getClaimableJobStates();

}
