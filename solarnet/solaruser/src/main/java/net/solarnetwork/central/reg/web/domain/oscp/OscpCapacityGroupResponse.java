/* ==================================================================
 * OscpCapacityGroupResponse.java - 1/01/2027 11:30:00 am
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
import net.solarnetwork.central.oscp.domain.MeasurementPeriod;
import net.solarnetwork.central.reg.web.domain.UserApiDocs;

/**
 * A capacity group: the assets that one capacity provider and one capacity
 * optimizer manage together.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "OscpCapacityGroup", description = """
		A capacity group: the assets that one capacity provider and one capacity optimizer manage
		together.""")
@JsonPropertyOrder({ "userId", "configId", "created", "modified", "name", "enabled", "serviceProps",
		"capacityOptimizerId", "capacityOptimizerMeasurementDate", "capacityOptimizerMeasurementPeriod",
		"capacityProviderId", "capacityProviderMeasurementDate", "capacityProviderMeasurementPeriod",
		"identifier" })
public interface OscpCapacityGroupResponse {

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
	@Schema(description = "The ID of the group.", example = "1")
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
	@Schema(description = "The name, for display.", example = "My Group")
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
	@Schema(description = "The extra settings, if there are any.",
			example = "{\"group-combined-asset-id\":\"site-1\"}")
	Map<String, Object> getServiceProps();

	/**
	 * Get the capacity optimizer ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of the capacity optimizer.", example = "2")
	Long getCapacityOptimizerId();

	/**
	 * Get the capacity optimizer measurement date.
	 *
	 * @return the value
	 */
	@Schema(description = "The date up to which measurements were sent to the capacity optimizer, "
			+ UserApiDocs.TIMESTAMP_FORM + ", if there were any.",
			example = "2026-12-31 02:30:00.123456Z")
	String getCapacityOptimizerMeasurementDate();

	/**
	 * Get the capacity optimizer measurement period.
	 *
	 * @return the value
	 */
	@Schema(description = "How often measurements are sent to the capacity optimizer.",
			example = "FiveMinute")
	MeasurementPeriod getCapacityOptimizerMeasurementPeriod();

	/**
	 * Get the capacity provider ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of the capacity provider.", example = "1")
	Long getCapacityProviderId();

	/**
	 * Get the capacity provider measurement date.
	 *
	 * @return the value
	 */
	@Schema(description = "The date up to which measurements were sent to the capacity provider, "
			+ UserApiDocs.TIMESTAMP_FORM + ", if there were any.",
			example = "2026-12-31 02:30:00.123456Z")
	String getCapacityProviderMeasurementDate();

	/**
	 * Get the capacity provider measurement period.
	 *
	 * @return the value
	 */
	@Schema(description = "How often measurements are sent to the capacity provider.",
			example = "FifteenMinute")
	MeasurementPeriod getCapacityProviderMeasurementPeriod();

	/**
	 * Get the identifier.
	 *
	 * @return the value
	 */
	@Schema(description = "The identifier of the group in OSCP messages.", example = "my-group")
	String getIdentifier();

}
