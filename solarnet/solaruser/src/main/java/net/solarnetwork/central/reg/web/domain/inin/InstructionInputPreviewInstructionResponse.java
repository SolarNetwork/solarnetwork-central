/* ==================================================================
 * InstructionInputPreviewInstructionResponse.java - 30/12/2026 3:30:00 pm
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

package net.solarnetwork.central.reg.web.domain.inin;

import java.util.List;
import java.util.Map;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;
import net.solarnetwork.central.reg.web.domain.UserApiDocs;
import net.solarnetwork.central.reg.web.domain.instruction.InstructionApiDocs;
import net.solarnetwork.central.reg.web.domain.instruction.InstructionParameterResponse;
import net.solarnetwork.domain.InstructionStatus.InstructionState;

/**
 * An instruction of the preview of an instruction input endpoint.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "InstructionInputPreviewInstruction",
		description = "An instruction, as it would be given to a node.")
@JsonPropertyOrder({ "nodeId", "topic", "instructionDate", "state", "expirationDate", "parameters",
		"resultParameters" })
public interface InstructionInputPreviewInstructionResponse {

	/**
	 * Get the node ID.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The ID of the node. Left out if neither the endpoint nor the request transform gives one: a
			post would then get a `422` response.""", example = "123")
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
	@Schema(description = "The date of the instruction, " + UserApiDocs.TIMESTAMP_FORM
			+ ", if the request transform gives one.", example = "2026-12-30 01:30:00Z")
	String getInstructionDate();

	/**
	 * Get the state.
	 *
	 * @return the value
	 */
	@Schema(description = "The " + InstructionApiDocs.STATE_LINK
			+ " that was provided for the instruction, or else `Unknown`.", example = "Completed")
	InstructionState getState();

	/**
	 * Get the expiration date.
	 *
	 * @return the value
	 */
	@Schema(description = "The date the instruction expires, " + UserApiDocs.TIMESTAMP_FORM
			+ ", if the request transform gives one.", example = "2026-12-31 01:30:00Z")
	String getExpirationDate();

	/**
	 * Get the parameters.
	 *
	 * @return the value
	 */
	@Schema(description = "The instruction parameters, if there are any.")
	List<InstructionParameterResponse> getParameters();

	/**
	 * Get the result parameters.
	 *
	 * @return the value
	 */
	@Schema(description = "The result parameters that were provided for the instruction, if any.")
	Map<String, Object> getResultParameters();

}
