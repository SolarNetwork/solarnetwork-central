/* ==================================================================
 * InstructionParameterInput.java - 25/12/2026 10:31:02 am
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

import org.jspecify.annotations.Nullable;
import jakarta.validation.constraints.Size;
import net.solarnetwork.central.instructor.domain.InstructionParameter;

/**
 * A parameter of an instruction to queue.
 *
 * <p>
 * The name and value can be missing: such a parameter is ignored when the
 * instruction is queued.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
public class InstructionParameterInput {

	@Size(max = 256)
	private @Nullable String name;

	private @Nullable String value;

	/**
	 * Constructor.
	 */
	public InstructionParameterInput() {
		super();
	}

	/**
	 * Create from an instruction parameter, to validate it.
	 *
	 * @param parameter
	 *        the parameter to copy the values of
	 */
	InstructionParameterInput(InstructionParameter parameter) {
		super();
		this.name = parameter.getName();
		this.value = parameter.getValue();
	}

	/**
	 * Create an instruction parameter from this validated input.
	 *
	 * @return the new parameter
	 */
	final InstructionParameter toParameter() {
		final InstructionParameter result = new InstructionParameter();
		result.setName(name);
		result.setValue(value);
		return result;
	}

	/**
	 * Get the parameter name.
	 *
	 * @return the name
	 */
	public final @Nullable String getName() {
		return name;
	}

	/**
	 * Set the parameter name.
	 *
	 * @param name
	 *        the name to set
	 */
	public final void setName(@Nullable String name) {
		this.name = name;
	}

	/**
	 * Get the parameter value.
	 *
	 * @return the value
	 */
	public final @Nullable String getValue() {
		return value;
	}

	/**
	 * Set the parameter value.
	 *
	 * @param value
	 *        the value to set
	 */
	public final void setValue(@Nullable String value) {
		this.value = value;
	}

}
