/* ==================================================================
 * NodeInstructionInput.java - 25/12/2026 10:35:48 am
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
import jakarta.validation.constraints.NotNull;
import net.solarnetwork.central.instructor.domain.NodeInstruction;

/**
 * An instruction to queue for a node, from JSON.
 *
 * <p>
 * A {@link NodeInstruction} is parsed from the JSON, and this copy of it is
 * validated, by the same rules as an instruction from a form. The API
 * documentation of the JSON is in {@link NodeInstructionJsonParameters} and
 * {@link TopicInstructionJsonParameters}.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@SuppressWarnings("MultipleNullnessAnnotations")
public class NodeInstructionInput extends InstructionInput {

	@NotNull
	private final @Nullable Long nodeId;

	/**
	 * Constructor.
	 *
	 * @param instruction
	 *        the instruction to validate
	 */
	public NodeInstructionInput(NodeInstruction instruction) {
		super(instruction.getInstruction());
		this.nodeId = instruction.getNodeId();
	}

	/**
	 * Get the node ID.
	 *
	 * @return the node ID
	 */
	public final @Nullable Long getNodeId() {
		return nodeId;
	}

}
