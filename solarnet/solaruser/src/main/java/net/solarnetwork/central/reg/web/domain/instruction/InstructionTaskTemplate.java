/* ==================================================================
 * InstructionTaskTemplate.java - 25/12/2026 11:24:02 am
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
 * The instruction template of an instruction task.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "InstructionTaskTemplate",
		description = "A template of the instructions of a task, without the node ID and topic.")
@JsonPropertyOrder({ "params", "parameters" })
public interface InstructionTaskTemplate {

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
			The instruction parameters, as an array of objects. A value that is a number, `true`, or
			`false` is converted to a string. An object without both a `name` and a `value` is ignored.
			Use this **or** `params`, not both. If the task has expressions, only the last of any
			parameters with the same name is used.""")
	List<InstructionParameterResponse> getParameters();

}
