/* ==================================================================
 * InstructionInputResponseTransformResponse.java - 30/12/2026 3:30:00 pm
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

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * An instruction input response transform.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "InstructionInputResponseTransform",
		description = "A conversion of the results of instructions to a response, by a transform service.")
@JsonPropertyOrder({ "userId", "transformId", "created", "modified", "enabled", "name", "phase",
		"serviceIdentifier", "serviceProperties", "tokenId" })
public interface InstructionInputResponseTransformResponse extends InstructionInputTransformResponse {

	/**
	 * Get the name.
	 *
	 * @return the value
	 */
	@Schema(description = "The name of the transform.", example = "Power limit response")
	String getName();

	/**
	 * Get the phase.
	 *
	 * @return the value
	 */
	@Schema(description = "Always `Response`.", allowableValues = "Response", example = "Response")
	String getPhase();

	/**
	 * Get the service identifier.
	 *
	 * @return the value
	 */
	@Schema(description = "The identifier of the transform service.",
			example = "net.solarnetwork.central.inin.XsltResponseTransformService")
	String getServiceIdentifier();

}
