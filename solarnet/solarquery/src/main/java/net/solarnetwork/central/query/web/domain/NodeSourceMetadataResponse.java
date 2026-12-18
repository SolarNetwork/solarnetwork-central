/* ==================================================================
 * NodeSourceMetadataResponse.java - 16/12/2026 6:10:27 pm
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

package net.solarnetwork.central.query.web.domain;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;
import net.solarnetwork.central.web.domain.MetadataResponse;

/**
 * Node datum metadata.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "NodeSourceMetadata", description = "The metadata of a node datum source.")
@JsonPropertyOrder({ "nodeId", "sourceId", "m", "pm", "t" })
public interface NodeSourceMetadataResponse extends MetadataResponse {

	/**
	 * Get the node ID.
	 *
	 * @return the node ID
	 */
	@Schema(description = "The node ID.", example = "123")
	Long getNodeId();

	/**
	 * Get the source ID.
	 *
	 * @return the source ID
	 */
	@Schema(description = "The source ID.", example = "/meter/1")
	String getSourceId();

}
