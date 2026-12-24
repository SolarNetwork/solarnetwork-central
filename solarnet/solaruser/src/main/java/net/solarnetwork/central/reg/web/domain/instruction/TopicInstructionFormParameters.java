/* ==================================================================
 * TopicInstructionFormParameters.java - 25/12/2026 10:42:03 am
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

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * The form fields of an instruction whose topic is in the request path.
 *
 * <p>
 * This is an API documentation type only: nothing implements it. An
 * {@link InstructionInput} is bound from these fields, other than the node IDs.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "TopicInstructionFormParameters",
		description = "An instruction to queue for one or more nodes, without its topic.")
@JsonPropertyOrder({ "nodeId", "nodeIds", "expirationDate", "parameters[0].name", "parameters[0].value",
		"parameters[1].name", "parameters[1].value" })
public interface TopicInstructionFormParameters {

	/**
	 * Get the node ID.
	 *
	 * @return the value
	 */
	@Schema(description = InstructionApiDocs.FORM_NODE_ID, example = "123")
	Long getNodeId();

	/**
	 * Get the node IDs.
	 *
	 * @return the value
	 */
	@Schema(description = InstructionApiDocs.FORM_NODE_IDS)
	String getNodeIds();

	/**
	 * Get the expiration date.
	 *
	 * @return the value
	 */
	@Schema(description = InstructionApiDocs.FORM_EXPIRATION_DATE,
			example = InstructionApiDocs.EXPIRATION_DATE_EXAMPLE)
	String getExpirationDate();

	/**
	 * Get the name of the first parameter.
	 *
	 * @return the value
	 */
	@JsonProperty("parameters[0].name")
	@Schema(description = """
			The name of the first instruction parameter. More parameters can be added with the next
			indexes: `parameters[1].name` and `parameters[1].value`, and so on.""",
			example = "/switch/1")
	String getFirstParameterName();

	/**
	 * Get the value of the first parameter.
	 *
	 * @return the value
	 */
	@JsonProperty("parameters[0].value")
	@Schema(description = "The value of the first instruction parameter.", example = "1")
	String getFirstParameterValue();

	/**
	 * Get the name of the second parameter.
	 *
	 * @return the value
	 */
	@JsonProperty("parameters[1].name")
	@Schema(description = "The name of the second instruction parameter.")
	String getSecondParameterName();

	/**
	 * Get the value of the second parameter.
	 *
	 * @return the value
	 */
	@JsonProperty("parameters[1].value")
	@Schema(description = "The value of the second instruction parameter.")
	String getSecondParameterValue();

}
