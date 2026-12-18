/* ==================================================================
 * FluxAggregatePublishSettingsResponse.java - 18/12/2026 10:24:12 am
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

package net.solarnetwork.central.reg.web.domain.flux;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;
import net.solarnetwork.central.reg.web.domain.UserApiDocs;

/**
 * SolarFlux aggregate datum publish settings.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "FluxAggregatePublishSettings",
		description = "SolarFlux aggregate datum publish settings for some nodes and sources.")
@JsonPropertyOrder({ "userId", "id", "created", "modified", "nodeIds", "sourceIds", "publish", "retain",
		"enabled" })
public interface FluxAggregatePublishSettingsResponse {

	/**
	 * Get the user ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of the account that owns the settings.", example = "123")
	Long getUserId();

	/**
	 * Get the settings ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of the settings.", example = "1")
	Long getId();

	/**
	 * Get the creation date.
	 *
	 * @return the value
	 */
	@Schema(description = "The date the settings were created, " + UserApiDocs.TIMESTAMP_FORM + ".",
			example = "2026-12-17 20:33:36.720797Z")
	String getCreated();

	/**
	 * Get the modification date.
	 *
	 * @return the value
	 */
	@Schema(description = "The date the settings were last saved, " + UserApiDocs.TIMESTAMP_FORM + ".",
			example = "2026-12-17 20:34:24.003325Z")
	String getModified();

	/**
	 * Get the node IDs.
	 *
	 * @return the value
	 */
	@Schema(description = "The IDs of the nodes the settings apply to, in ascending order. Omitted "
			+ "when the settings apply to all the account's nodes.", example = "[1, 2]")
	Long[] getNodeIds();

	/**
	 * Get the source IDs.
	 *
	 * @return the value
	 */
	@Schema(description = "The source IDs the settings apply to, in ascending order. Omitted when "
			+ "the settings apply to all sources.", example = "[\"/meter/1\", \"/meter/2\"]")
	String[] getSourceIds();

	/**
	 * Get the publish flag.
	 *
	 * @return the value
	 */
	@Schema(description = "`true` to publish the aggregate datum of matching streams to SolarFlux.")
	Boolean getPublish();

	/**
	 * Get the retain flag.
	 *
	 * @return the value
	 */
	@Schema(description = "`true` to publish with the MQTT _retain_ flag set.")
	Boolean getRetain();

	/**
	 * Get the enabled flag.
	 *
	 * @return the value
	 */
	@Schema(description = "Always `true`: settings cannot be disabled. Set `publish` to `false` to "
			+ "stop publishing instead.")
	Boolean getEnabled();

}
