/* ==================================================================
 * CloudDatumStreamSettingsFindParameters.java - 31/12/2026 8:00:00 am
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

package net.solarnetwork.central.reg.web.domain.c2c;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;
import net.solarnetwork.central.web.domain.ApiDocs;
import net.solarnetwork.central.web.domain.PagingParameters;

/**
 * Cloud datum stream settings search criteria.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "CloudDatumStreamSettingsFindParameters",
		description = "Cloud datum stream settings search criteria.")
@JsonPropertyOrder({ "datumStreamId", "datumStreamIds", "nodeId", "nodeIds", "max", "offset" })
public interface CloudDatumStreamSettingsFindParameters extends PagingParameters {

	/**
	 * Get the datum stream ID.
	 *
	 * @return the value
	 */
	@Schema(description = "A single cloud datum stream ID to match.")
	Long getDatumStreamId();

	/**
	 * Get the datum stream IDs.
	 *
	 * @return the value
	 */
	@Schema(description = "A list of cloud datum stream IDs to match. " + ApiDocs.LIST_FORMS)
	Long[] getDatumStreamIds();

	/**
	 * Get the node ID.
	 *
	 * @return the value
	 */
	@Schema(description = "A single node ID to match.")
	Long getNodeId();

	/**
	 * Get the node IDs.
	 *
	 * @return the value
	 */
	@Schema(description = "A list of node IDs to match. " + ApiDocs.LIST_FORMS)
	Long[] getNodeIds();

}
