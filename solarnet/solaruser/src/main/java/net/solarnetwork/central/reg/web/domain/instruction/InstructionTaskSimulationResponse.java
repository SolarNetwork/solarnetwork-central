/* ==================================================================
 * InstructionTaskSimulationResponse.java - 25/12/2026 11:38:31 am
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

import java.util.List;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;
import net.solarnetwork.central.reg.web.domain.UserEventResponse;

/**
 * The results of an instruction task simulation.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "InstructionTaskSimulation",
		description = "The results of an instruction task simulation.")
@JsonPropertyOrder({ "task", "instruction", "events", "expressionResults", "message" })
public interface InstructionTaskSimulationResponse {

	/**
	 * Get the task.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The task as it would be after it was executed, with the date it would be executed next. It has
			a placeholder for its ID.""")
	InstructionTaskResponse getTask();

	/**
	 * Get the instruction.
	 *
	 * @return the value
	 */
	@Schema(description = "The instruction the node would be given. Left out if the task failed.")
	SimulatedInstructionResponse getInstruction();

	/**
	 * Get the events.
	 *
	 * @return the value
	 */
	@Schema(description = "The events that would be recorded, in order.")
	List<UserEventResponse> getEvents();

	/**
	 * Get the expression results.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The results of the expressions, in the order they were evaluated. If an expression failed, these
			are the results of the ones before it.""")
	List<InstructionTaskExpressionResultResponse> getExpressionResults();

	/**
	 * Get the error message.
	 *
	 * @return the value
	 */
	@Schema(description = "Why the task failed. Left out if it did not.",
			example = "Missing instruction template.")
	String getMessage();

}
