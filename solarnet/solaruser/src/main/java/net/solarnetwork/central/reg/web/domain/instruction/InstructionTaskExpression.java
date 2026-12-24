/* ==================================================================
 * InstructionTaskExpression.java - 25/12/2026 11:22:40 am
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
 * An expression of an instruction task.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "InstructionTaskExpression",
		description = "An expression that sets a part of an instruction.")
@JsonPropertyOrder({ "key", "value" })
public interface InstructionTaskExpression {

	/**
	 * Get the key.
	 *
	 * @return the value
	 */
	@Schema(description = """
			What to set: the name of an instruction parameter, or `topic` or `expirationDate` for those
			properties of the instruction. A key that starts with `_` is not included in the instruction,
			so it can hold a value for the expressions that follow it.""", example = "expirationDate")
	String getKey();

	/**
	 * Get the expression.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The expression to evaluate, in the Spring Expression Language. Nothing is set if the result
			is `null`. The result for `expirationDate` must be a date. If it does not have a time zone,
			that of the node is used.""", example = "nowTz().plusHours(1)")
	String getValue();

}
