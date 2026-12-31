/* ==================================================================
 * OscpAssetResponse.java - 1/01/2027 11:30:00 am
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

import java.util.Map;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;
import net.solarnetwork.central.oscp.domain.AssetCategory;
import net.solarnetwork.central.oscp.domain.OscpRole;
import net.solarnetwork.central.oscp.domain.Phase;
import net.solarnetwork.central.reg.web.domain.UserApiDocs;

/**
 * An asset of a capacity group, such as a charger, with the datum stream that
 * its measurements come from.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "OscpAsset", description = """
		An asset of a capacity group, such as a charger, with the datum stream that its measurements
		come from.""")
@JsonPropertyOrder({ "userId", "configId", "created", "modified", "name", "enabled", "serviceProps",
		"audience", "capacityGroupId", "category", "energy", "identifier", "instantaneous", "nodeId",
		"phase", "sourceId" })
public interface OscpAssetResponse {

	/**
	 * Get the user ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of the account that owns it.", example = "123")
	Long getUserId();

	/**
	 * Get the configuration ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of the asset.", example = "1")
	Long getConfigId();

	/**
	 * Get the created.
	 *
	 * @return the value
	 */
	@Schema(description = "The date it was created, " + UserApiDocs.TIMESTAMP_FORM + ".",
			example = "2026-12-31 02:30:00.123456Z")
	String getCreated();

	/**
	 * Get the modified.
	 *
	 * @return the value
	 */
	@Schema(description = "The date it was last saved, " + UserApiDocs.TIMESTAMP_FORM + ".",
			example = "2026-12-31 02:30:00.123456Z")
	String getModified();

	/**
	 * Get the name.
	 *
	 * @return the value
	 */
	@Schema(description = "The name, for display.", example = "Charger 1")
	String getName();

	/**
	 * Get the enabled flag.
	 *
	 * @return the value
	 */
	@Schema(description = "`true` if it can be used.", example = "true")
	Boolean getEnabled();

	/**
	 * Get the service properties.
	 *
	 * @return the value
	 */
	@Schema(description = "Extra settings, if there are any.", example = "{\"note\":\"Car park\"}")
	Map<String, Object> getServiceProps();

	/**
	 * Get the audience.
	 *
	 * @return the value
	 */
	@Schema(description = "The system of the group that the measurements are sent to.",
			allowableValues = { "CapacityProvider", "CapacityOptimizer" }, example = "CapacityProvider")
	OscpRole getAudience();

	/**
	 * Get the capacity group ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of the capacity group.", example = "1")
	Long getCapacityGroupId();

	/**
	 * Get the category.
	 *
	 * @return the value
	 */
	@Schema(description = "The kind of asset.", example = "Charging")
	AssetCategory getCategory();

	/**
	 * Get the energy settings.
	 *
	 * @return the value
	 */
	@Schema(description = "How energy is measured, if it is.")
	OscpAssetEnergyResponse getEnergy();

	/**
	 * Get the identifier.
	 *
	 * @return the value
	 */
	@Schema(description = "The identifier of the asset in OSCP messages.", example = "XYZ.ABC.123")
	String getIdentifier();

	/**
	 * Get the instantaneous settings.
	 *
	 * @return the value
	 */
	@Schema(description = "How instantaneous values are measured, if they are.")
	OscpAssetInstantaneousResponse getInstantaneous();

	/**
	 * Get the node ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of the node of the datum stream.", example = "101")
	Long getNodeId();

	/**
	 * Get the phase.
	 *
	 * @return the value
	 */
	@Schema(description = "The AC phase that is measured.", example = "All")
	Phase getPhase();

	/**
	 * Get the source ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The source ID of the datum stream.", example = "charger/1")
	String getSourceId();

}
