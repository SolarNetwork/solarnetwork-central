/* ==================================================================
 * InstructionInputPreviewResponse.java - 30/12/2026 3:30:00 pm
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

import java.util.List;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * The result of a preview of an instruction input endpoint.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "InstructionInputEndpointPreview",
		description = "The result of a preview of an endpoint.")
@JsonPropertyOrder({ "instructions", "response", "transformOutput", "message" })
public interface InstructionInputPreviewResponse {

	/**
	 * Get the instructions.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The instructions that the data was converted to, with the results that were provided for them.
			The `instructionResults` of the request are in the same order. Left out if the conversion
			failed.""")
	List<InstructionInputPreviewInstructionResponse> getInstructions();

	/**
	 * Get the response.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The response that the response transform made. It is Base64 encoded if it is not UTF-8 text.""",
			example = "{\"done\":true}")
	String getResponse();

	/**
	 * Get the transform output.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The output of the request transform, before it was converted to instructions. For the XSLT
			service it is the JSON that the stylesheet made.""")
	String getTransformOutput();

	/**
	 * Get the message.
	 *
	 * @return the value
	 */
	@Schema(description = "What went wrong, if a conversion failed.",
			example = "Error executing XSLT transform. Invalid JSON input on line 1: Property name must be a string literal (found <eof>")
	String getMessage();

}
