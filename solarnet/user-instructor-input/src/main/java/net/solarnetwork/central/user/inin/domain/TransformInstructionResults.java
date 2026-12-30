/* ==================================================================
 * InstructionResults.java - 29/03/2024 9:45:11 am
 *
 * Copyright 2024 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.user.inin.domain;

import java.util.Map;
import org.jspecify.annotations.Nullable;
import io.swagger.v3.oas.annotations.media.Schema;
import net.solarnetwork.domain.InstructionStatus.InstructionState;

/**
 * Transform instruction results for a single node ID.
 *
 * @param nodeId
 *        the ID of the node to provide the results for
 * @param state
 *        the instruction state
 * @param resultParameters
 *        the result parameters
 * @author matt
 * @version 1.1
 */
@Schema(name = "InstructionInputPreviewInstructionResult",
		description = "The result to use for the instructions of a node.")
public record TransformInstructionResults(
// @formatter:off
		@Schema(description = "The ID of the node.", example = "123")
		Long nodeId,

		@Schema(description = """
				The instruction state: see [node instruction states](\
				https://github.com/SolarNetwork/solarnetwork/wiki/SolarUser-API-enumerated-types#node-instruction-state-type).""",
				example = "Completed")
		InstructionState state,

		@Schema(description = "The result parameters, as an object with any properties.",
				example = "{\"watts\":1500}")
		@Nullable Map<String, Object> resultParameters) {
// @formatter:on

}
