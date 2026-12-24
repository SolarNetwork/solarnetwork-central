/* ==================================================================
 * NodeInstructionFormParameters.java - 25/12/2026 10:44:26 am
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

/**
 * The form fields of an instruction.
 *
 * <p>
 * This is an API documentation type only: nothing implements it. An
 * {@link InstructionInput} is bound from these fields, other than the node IDs.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "NodeInstructionFormParameters",
		description = "An instruction to queue for one or more nodes.")
@JsonPropertyOrder({ "nodeId", "nodeIds", "topic", "expirationDate", "parameters[0].name",
		"parameters[0].value", "parameters[1].name", "parameters[1].value" })
public interface NodeInstructionFormParameters extends TopicInstructionFormParameters {

	/**
	 * Get the topic.
	 *
	 * @return the value
	 */
	@Schema(description = InstructionApiDocs.TOPIC, requiredMode = Schema.RequiredMode.REQUIRED,
			maxLength = 128, example = "SetControlParameter")
	String getTopic();

}
