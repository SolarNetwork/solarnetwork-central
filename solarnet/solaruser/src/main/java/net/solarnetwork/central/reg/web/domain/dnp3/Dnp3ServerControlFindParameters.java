/* ==================================================================
 * Dnp3ServerControlFindParameters.java - 1/01/2027 5:30:00 pm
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

package net.solarnetwork.central.reg.web.domain.dnp3;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;
import net.solarnetwork.central.web.domain.ApiDocs;
import net.solarnetwork.central.web.domain.PagingParameters;

/**
 * DNP3 server control search criteria.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "Dnp3ServerControlFindParameters", description = "DNP3 server control search criteria.")
@JsonPropertyOrder({ "serverId", "serverIds", "index", "indexes", "nodeId", "nodeIds", "controlId",
		"controlIds", "sourceId", "sourceIds", "enabled", "max", "offset" })
public interface Dnp3ServerControlFindParameters extends PagingParameters {

	/**
	 * Get the server ID.
	 *
	 * @return the value
	 */
	@Schema(description = "A single server ID to match.")
	Long getServerId();

	/**
	 * Get the server IDs.
	 *
	 * @return the value
	 */
	@Schema(description = "A list of server IDs to match. " + ApiDocs.LIST_FORMS)
	Long[] getServerIds();

	/**
	 * Get the index.
	 *
	 * @return the value
	 */
	@Schema(description = "A single index to match.")
	Integer getIndex();

	/**
	 * Get the indexes.
	 *
	 * @return the value
	 */
	@Schema(description = "A list of indexes to match. " + ApiDocs.LIST_FORMS)
	Integer[] getIndexes();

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

	/**
	 * Get the control ID.
	 *
	 * @return the value
	 */
	@Schema(description = "A single control ID to match.")
	String getControlId();

	/**
	 * Get the control IDs.
	 *
	 * @return the value
	 */
	@Schema(description = "A list of control IDs to match. " + ApiDocs.LIST_FORMS)
	String[] getControlIds();

	/**
	 * Get the source ID.
	 *
	 * @return the value
	 */
	@Schema(description = "Another name of `controlId`.")
	String getSourceId();

	/**
	 * Get the source IDs.
	 *
	 * @return the value
	 */
	@Schema(description = "A list of source IDs to match, or control IDs of controls. "
			+ ApiDocs.LIST_FORMS)
	String[] getSourceIds();

	/**
	 * Get the enabled flag.
	 *
	 * @return the value
	 */
	@Schema(description = "`true` to match only enabled controls, or `false` for only disabled ones.")
	Boolean getEnabled();

}
