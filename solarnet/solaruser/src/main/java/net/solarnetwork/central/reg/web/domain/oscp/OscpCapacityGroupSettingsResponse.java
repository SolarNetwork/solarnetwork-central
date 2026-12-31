/* ==================================================================
 * OscpCapacityGroupSettingsResponse.java - 1/01/2027 11:30:00 am
 *
 * Copyright 2027 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.reg.web.domain.oscp;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;
import net.solarnetwork.central.reg.web.domain.UserApiDocs;

/**
 * OSCP settings of one capacity group, which it uses in place of those of the
 * account.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "OscpCapacityGroupSettings", description = """
		OSCP settings of one capacity group, which it uses in place of those of the account.""")
@JsonPropertyOrder({ "groupId", "userId", "created", "publishToSolarIn", "publishToSolarFlux", "nodeId",
		"sourceIdTemplate", "modified" })
public interface OscpCapacityGroupSettingsResponse {

	/**
	 * Get the group ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of the capacity group.", example = "1")
	Long getGroupId();

	/**
	 * Get the user ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of the account that owns it.", example = "123")
	Long getUserId();

	/**
	 * Get the created.
	 *
	 * @return the value
	 */
	@Schema(description = "The date it was created, " + UserApiDocs.TIMESTAMP_FORM + ".",
			example = "2026-12-31 02:30:00.123456Z")
	String getCreated();

	/**
	 * Get the publish to solar in flag.
	 *
	 * @return the value
	 */
	@Schema(description = "`true` to save OSCP datum in SolarNetwork.", example = "true")
	Boolean getPublishToSolarIn();

	/**
	 * Get the publish to solar flux flag.
	 *
	 * @return the value
	 */
	@Schema(description = "`true` to publish OSCP datum to SolarFlux.", example = "true")
	Boolean getPublishToSolarFlux();

	/**
	 * Get the node ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of the node to save OSCP datum for.", example = "101")
	Long getNodeId();

	/**
	 * Get the source ID template.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The source ID to save OSCP datum with, which can have parameters.""",
			example = "/oscp/{role}/{action}/{cp}/{co}/{cgIdentifier}")
	String getSourceIdTemplate();

	/**
	 * Get the modified.
	 *
	 * @return the value
	 */
	@Schema(description = "The date it was last saved, " + UserApiDocs.TIMESTAMP_FORM + ".",
			example = "2026-12-31 02:30:00.123456Z")
	String getModified();

}
