/* ==================================================================
 * SolarNodeResponse.java - 18/12/2026 4:22:14 pm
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

package net.solarnetwork.central.reg.web.domain.node;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;
import net.solarnetwork.central.reg.web.domain.UserApiDocs;

/**
 * A node, as part of an account's node.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "SolarNode", description = "A node.")
@JsonPropertyOrder({ "id", "created", "locationId", "name", "timeZone" })
public interface SolarNodeResponse {

	@Schema(description = "The node ID.", example = "123")
	Long getId();

	@Schema(description = "The date the node was created, " + UserApiDocs.TIMESTAMP_FORM + ".",
			example = "2026-12-15 22:01:00.195261Z")
	String getCreated();

	@Schema(description = "The ID of the node's location.", example = "11536819")
	Long getLocationId();

	@Schema(description = "The name of the node, if it has one.", example = "Home")
	String getName();

	@Schema(description = "The time zone identifier of the node's location.",
			example = "Pacific/Auckland")
	String getTimeZone();

}
