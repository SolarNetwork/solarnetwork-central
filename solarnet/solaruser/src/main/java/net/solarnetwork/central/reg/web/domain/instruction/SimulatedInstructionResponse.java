/* ==================================================================
 * SimulatedInstructionResponse.java - 25/12/2026 11:35:18 am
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
import net.solarnetwork.central.reg.web.domain.UserApiDocs;

/**
 * An instruction of a simulated instruction task.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "SimulatedInstruction", description = "An instruction that was not given to a node.")
@JsonPropertyOrder({ "expirationDate", "parameters", "state", "topic" })
public interface SimulatedInstructionResponse {

	/**
	 * Get the expiration date.
	 *
	 * @return the value
	 */
	@Schema(description = "The date the instruction expires, " + UserApiDocs.TIMESTAMP_FORM
			+ ". Left out if it does not expire.", example = "2026-12-24 22:33:39.571854Z")
	String getExpirationDate();

	/**
	 * Get the parameters.
	 *
	 * @return the value
	 */
	@Schema(description = "The instruction parameters. Left out if there are none.")
	List<InstructionParameterResponse> getParameters();

	/**
	 * Get the state.
	 *
	 * @return the value
	 */
	@Schema(description = "The " + InstructionApiDocs.STATE_LINK + ".", example = "Queued")
	String getState();

	/**
	 * Get the topic.
	 *
	 * @return the value
	 */
	@Schema(description = "The instruction topic.", example = "SetControlParameter")
	String getTopic();

}
