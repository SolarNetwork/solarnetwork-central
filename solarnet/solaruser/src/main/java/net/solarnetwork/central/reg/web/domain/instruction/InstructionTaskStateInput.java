/* ==================================================================
 * InstructionTaskStateInput.java - 25/12/2026 11:29:47 am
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

/**
 * An instruction task state to save.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "InstructionTaskStateInput", description = "A new state for an instruction task.")
@JsonPropertyOrder({ "state", "requiredStates" })
public interface InstructionTaskStateInput {

	/**
	 * Get the state.
	 *
	 * @return the value
	 */
	@Schema(description = InstructionTaskApiDocs.NEW_STATE, requiredMode = Schema.RequiredMode.REQUIRED,
			allowableValues = { "Queued", "Completed", "q", "c" }, example = "Completed")
	String getState();

	/**
	 * Get the required states.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The states to change the task from. If the task is not in one of these, then it is not
			changed. Leave this out to change the task from any state.""")
	List<InstructionTaskState> getRequiredStates();

}
