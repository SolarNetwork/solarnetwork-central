/* ==================================================================
 * InstructionInputEndpointResponse.java - 30/12/2026 3:30:00 pm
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

import java.util.Set;
import java.util.UUID;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;
import net.solarnetwork.central.reg.web.domain.UserApiDocs;

/**
 * An instruction input endpoint.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "InstructionInputEndpoint",
		description = "A URL to post messages to, that are converted to instructions.")
@JsonPropertyOrder({ "userId", "endpointId", "created", "modified", "enabled", "name", "nodeIds",
		"requestTransformId", "responseTransformId", "maxExecutionSeconds", "userMetadataPath",
		"requestContentType", "responseContentType", "tokenId" })
public interface InstructionInputEndpointResponse {

	/**
	 * Get the user ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of the account that owns the endpoint.", example = "123")
	Long getUserId();

	/**
	 * Get the endpoint ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of the endpoint, which is part of the URL to post messages to.",
			example = InstructionInputApiDocs.ENDPOINT_ID_EXAMPLE)
	UUID getEndpointId();

	/**
	 * Get the creation date.
	 *
	 * @return the value
	 */
	@Schema(description = "The date the endpoint was created, " + UserApiDocs.TIMESTAMP_FORM + ".",
			example = "2026-12-30 01:30:00.123456Z")
	String getCreated();

	/**
	 * Get the modification date.
	 *
	 * @return the value
	 */
	@Schema(description = "The date the endpoint was last saved, " + UserApiDocs.TIMESTAMP_FORM + ".",
			example = "2026-12-30 01:30:00.123456Z")
	String getModified();

	/**
	 * Get the enabled flag.
	 *
	 * @return the value
	 */
	@Schema(description = "`true` if the endpoint is enabled. A disabled endpoint refuses posts.")
	Boolean getEnabled();

	/**
	 * Get the name.
	 *
	 * @return the value
	 */
	@Schema(description = "The name of the endpoint.", example = "Power limit")
	String getName();

	/**
	 * Get the node IDs.
	 *
	 * @return the value
	 */
	@Schema(description = "The IDs of the nodes that all instructions are given to, if the endpoint has any.",
			example = "[123]")
	Set<Long> getNodeIds();

	/**
	 * Get the request transform ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of the request transform. Left out if the transform was deleted: posts then "
			+ "fail.", example = "1")
	Long getRequestTransformId();

	/**
	 * Get the response transform ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of the response transform. Left out if the transform was deleted: posts then "
			+ "fail.", example = "1")
	Long getResponseTransformId();

	/**
	 * Get the maximum execution seconds.
	 *
	 * @return the value
	 */
	@Schema(description = "The number of seconds to wait for the results of the instructions, up to 60.",
			example = "10")
	Integer getMaxExecutionSeconds();

	/**
	 * Get the user metadata path.
	 *
	 * @return the value
	 */
	@Schema(description = "The path of the metadata of the account to give to the transforms, if the "
			+ "endpoint has one.", example = "/pm/tariffs/schedule-01")
	String getUserMetadataPath();

	/**
	 * Get the request content type.
	 *
	 * @return the value
	 */
	@Schema(description = "The content type to treat the posted message as, if the endpoint has one.",
			example = "application/json")
	String getRequestContentType();

	/**
	 * Get the response content type.
	 *
	 * @return the value
	 */
	@Schema(description = "The content type to ask the response transform for, if the endpoint has one.",
			example = "application/json")
	String getResponseContentType();

	/**
	 * Get the token ID.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The ID of the security token the endpoint was last saved with, whose security policy limits
			the instructions that can be posted. Left out if it was last saved in the SolarUser web
			application.""", example = InstructionInputApiDocs.TOKEN_ID_EXAMPLE)
	String getTokenId();

}
