/* ==================================================================
 * NodeInstructionResponse.java - 25/12/2026 10:46:50 am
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
import java.util.Map;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;
import net.solarnetwork.central.reg.web.domain.UserApiDocs;
import net.solarnetwork.domain.InstructionStatus.InstructionState;

/**
 * A node instruction.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "NodeInstruction", description = "An instruction for a node.")
@JsonPropertyOrder({ "id", "created", "nodeId", "topic", "instructionDate", "state", "statusDate",
		"expirationDate", "parameters", "resultParameters" })
public interface NodeInstructionResponse {

	/**
	 * Get the instruction ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The instruction ID.", example = "4316548")
	Long getId();

	/**
	 * Get the creation date.
	 *
	 * @return the value
	 */
	@Schema(description = "The date the instruction was queued, " + UserApiDocs.TIMESTAMP_FORM + ".",
			example = "2026-12-24 21:25:34.679928Z")
	String getCreated();

	/**
	 * Get the node ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of the node the instruction is for.", example = "123")
	Long getNodeId();

	/**
	 * Get the topic.
	 *
	 * @return the value
	 */
	@Schema(description = "The instruction topic: see " + InstructionApiDocs.TOPICS_LINK + ".",
			example = "SetControlParameter")
	String getTopic();

	/**
	 * Get the instruction date.
	 *
	 * @return the value
	 */
	@Schema(description = "The date of the instruction, " + UserApiDocs.TIMESTAMP_FORM + ".",
			example = "2026-12-24 21:25:34.679908Z")
	String getInstructionDate();

	/**
	 * Get the state.
	 *
	 * @return the value
	 */
	@Schema(description = "The " + InstructionApiDocs.STATE_LINK + ".", example = "Queued")
	InstructionState getState();

	/**
	 * Get the status date.
	 *
	 * @return the value
	 */
	@Schema(description = "The date the state was last set, " + UserApiDocs.TIMESTAMP_FORM + """
			. Some changes of the state do not update it, such as one made with `/instr/updateState`, or
			when the instruction expires.""", example = "2026-12-24 21:25:34.679151Z")
	String getStatusDate();

	/**
	 * Get the expiration date.
	 *
	 * @return the value
	 */
	@Schema(description = "The date the instruction expires, " + UserApiDocs.TIMESTAMP_FORM
			+ ". Left out if it does not expire.", example = "2026-12-26 09:00:00Z")
	String getExpirationDate();

	/**
	 * Get the parameters.
	 *
	 * @return the value
	 */
	@Schema(description = "The instruction parameters. Left out if there are none.")
	List<InstructionParameterResponse> getParameters();

	/**
	 * Get the result parameters.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The results reported by the node, as an object with any properties. The standard ones are
			`code` for an error code, and `message` for a message, such as an error message. Left out if
			there are none.""")
	Map<String, Object> getResultParameters();

}
