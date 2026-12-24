/* ==================================================================
 * InstructionTaskExpressionResultResponse.java - 25/12/2026 11:36:50 am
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

import java.util.Map;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * The result of an expression of a simulated instruction task.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "InstructionTaskExpressionResult",
		description = "The result of an expression of a simulated instruction task.")
@JsonPropertyOrder({ "expression", "parameters", "instruction" })
public interface InstructionTaskExpressionResultResponse {

	/**
	 * Get the expression.
	 *
	 * @return the value
	 */
	@Schema(description = "The expression.", example = "nowTz().plusHours(1)")
	String getExpression();

	/**
	 * Get the parameters.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The parameters after the expression was evaluated, as an object with a property for each
			parameter. This includes the parameters of the template, and the results of the expressions
			before this one.""")
	Map<String, Object> getParameters();

	/**
	 * Get the instruction.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The instruction after the expression was evaluated. It has the parameters of the template
			only, as the others are not added until all the expressions have been evaluated.""")
	SimulatedInstructionResponse getInstruction();

}
