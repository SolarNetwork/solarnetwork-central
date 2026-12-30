/* ==================================================================
 * DatumInputEndpointResponse.java - 30/12/2026 1:30:00 pm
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

package net.solarnetwork.central.reg.web.domain.din;

import java.util.UUID;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;
import net.solarnetwork.central.reg.web.domain.UserApiDocs;

/**
 * A datum input endpoint.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "DatumInputEndpoint", description = "A URL to post data to.")
@JsonPropertyOrder({ "userId", "endpointId", "created", "modified", "enabled", "name", "nodeId",
		"sourceId", "transformId", "publishToSolarFlux", "previousInputTracking", "includeResponseBody",
		"requestContentType", "tokenId" })
public interface DatumInputEndpointResponse {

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
	@Schema(description = "The ID of the endpoint, which is part of the URL to post data to.",
			example = DatumInputApiDocs.ENDPOINT_ID_EXAMPLE)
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
	@Schema(description = "The name of the endpoint.", example = "Power meter")
	String getName();

	/**
	 * Get the node ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of the node that all datum are saved to, if the endpoint has one.",
			example = "123")
	Long getNodeId();

	/**
	 * Get the source ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The source ID that all datum are saved with, if the endpoint has one.",
			example = "/meter/1")
	String getSourceId();

	/**
	 * Get the transform ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of the transform of the endpoint. Left out if the transform was deleted: posts "
			+ "are then refused.", example = "1")
	Long getTransformId();

	/**
	 * Get the SolarFlux flag.
	 *
	 * @return the value
	 */
	@Schema(description = "`true` if the datum are also published to SolarFlux.")
	Boolean getPublishToSolarFlux();

	/**
	 * Get the previous input flag.
	 *
	 * @return the value
	 */
	@Schema(description = "`true` if the transform is given the data of the previous post as well.")
	Boolean getPreviousInputTracking();

	/**
	 * Get the response body flag.
	 *
	 * @return the value
	 */
	@Schema(description = "`true` if the response to a post lists the saved datum.")
	Boolean getIncludeResponseBody();

	/**
	 * Get the request content type.
	 *
	 * @return the value
	 */
	@Schema(description = "The content type to treat the posted data as, if the endpoint has one.",
			example = "application/json")
	String getRequestContentType();

	/**
	 * Get the token ID.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The ID of the security token the endpoint was last saved with, whose security policy limits
			the datum that can be posted. Left out if it was last saved in the SolarUser web
			application.""", example = DatumInputApiDocs.TOKEN_ID_EXAMPLE)
	String getTokenId();

}
