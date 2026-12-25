/* ==================================================================
 * TopicInstructionJsonParameters.java - 25/12/2026 10:39:11 am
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

/**
 * The JSON properties of an instruction whose topic is in the request path.
 *
 * <p>
 * This is an API documentation type only: nothing implements it. See
 * {@link NodeInstructionInput}.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "TopicInstructionInput",
		description = "An instruction to queue for a node, without its topic.")
@JsonPropertyOrder({ "nodeId", "expirationDate", "params", "parameters" })
public interface TopicInstructionJsonParameters {

	/**
	 * Get the node ID.
	 *
	 * @return the value
	 */
	@Schema(description = InstructionApiDocs.NODE_ID, requiredMode = Schema.RequiredMode.REQUIRED,
			example = "123")
	Long getNodeId();

	/**
	 * Get the expiration date.
	 *
	 * @return the value
	 */
	@Schema(description = InstructionApiDocs.EXPIRATION_DATE,
			example = InstructionApiDocs.EXPIRATION_DATE_EXAMPLE)
	String getExpirationDate();

	/**
	 * Get the parameters, as an object.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The instruction parameters, as an object with a property for each parameter. A value that is a
			number, `true`, or `false` is converted to a string. Use this **or** `parameters`, not both.""",
			example = "{\"/switch/1\":\"1\"}")
	Map<String, String> getParams();

	/**
	 * Get the parameters, as an array.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The instruction parameters, as an array of objects, for example to give many parameters the
			same name. A value that is a number, `true`, or `false` is converted to a string. An object
			without both a `name` and a `value` is ignored. Use this **or** `params`, not both.""")
	List<InstructionParameterResponse> getParameters();

}
