/* ==================================================================
 * InstructionInputEndpointBiz.java - 29/03/2024 9:56:16 am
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

package net.solarnetwork.central.inin.biz;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.util.MimeType;
import net.solarnetwork.central.instructor.domain.NodeInstruction;

/**
 * API for an instruction input endpoint service.
 *
 * @author matt
 * @version 2.0
 */
public interface InstructionInputEndpointBiz {

	/** A node IDs parameter name. */
	String PARAM_NODE_IDS = "nodeIds";

	/**
	 * Import instructions, submitting them for execution.
	 *
	 * <p>
	 * No instruction is submitted if the endpoint can not generate a response,
	 * for example because it has no response transform, or that does not
	 * support the response content type.
	 * </p>
	 *
	 * @param userId
	 *        the endpoint owner user ID
	 * @param endpointId
	 *        the endpoint ID to import to
	 * @param contentType
	 *        the data content type
	 * @param in
	 *        the data stream to import
	 * @param outputType
	 *        the response content type that
	 *        {@link #generateResponse(Long, UUID, List, MimeType, OutputStream, Map)}
	 *        will be called with
	 * @param parameters
	 *        optional parameters, such as {@link #PARAM_NODE_IDS}
	 * @return the collection of instructions successfully imported
	 * @throws IOException
	 *         if any IO error occurs
	 * @throws IllegalArgumentException
	 *         if any argument is {@code null}
	 */
	List<NodeInstruction> importInstructions(Long userId, UUID endpointId, MimeType contentType,
			InputStream in, MimeType outputType, @Nullable Map<String, String> parameters)
			throws IOException;

	/**
	 * Get the content type of the response of an endpoint.
	 *
	 * @param userId
	 *        the endpoint owner user ID
	 * @param endpointId
	 *        the endpoint ID
	 * @param outputType
	 *        the content type requested for the response, to use if the
	 *        endpoint does not have an explicit one
	 * @return the content type
	 * @throws IllegalArgumentException
	 *         if any argument is {@code null}, or the content type of the
	 *         endpoint is not valid
	 * @since 2.0
	 */
	MimeType responseContentType(Long userId, UUID endpointId, MimeType outputType);

	/**
	 * Generate instructions response.
	 *
	 * @param userId
	 *        the endpoint owner user ID
	 * @param endpointId
	 *        the endpoint ID to import to
	 * @param instructions
	 *        the instructions to generate the response for
	 * @param outputType
	 *        the response content type
	 * @param out
	 *        the output destination
	 * @param parameters
	 *        optional parameters
	 * @throws IOException
	 *         if any IO error occurs
	 * @throws IllegalArgumentException
	 *         if any argument is {@code null}
	 */
	void generateResponse(Long userId, UUID endpointId, List<NodeInstruction> instructions,
			MimeType outputType, OutputStream out, @Nullable Map<String, String> parameters)
			throws IOException;

}
