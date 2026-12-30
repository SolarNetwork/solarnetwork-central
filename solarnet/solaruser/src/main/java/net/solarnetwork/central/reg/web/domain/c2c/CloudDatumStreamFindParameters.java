/* ==================================================================
 * CloudDatumStreamFindParameters.java - 31/12/2026 8:00:00 am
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
 * Cloud datum stream search criteria.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "CloudDatumStreamFindParameters", description = "Cloud datum stream search criteria.")
@JsonPropertyOrder({ "datumStreamId", "datumStreamIds", "enabled", "name", "names", "serviceIdentifier",
		"serviceIdentifiers", "nodeId", "nodeIds", "sourceId", "sourceIds", "datumStreamMappingId",
		"datumStreamMappingIds", "integrationId", "integrationIds", "max", "offset" })
public interface CloudDatumStreamFindParameters extends PagingParameters {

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
	 * Get the enabled flag.
	 *
	 * @return the value
	 */
	@Schema(description = """
			`true` to match only enabled datum streams, or `false` for only disabled ones.""")
	Boolean getEnabled();

	/**
	 * Get the name.
	 *
	 * @return the value
	 */
	@Schema(description = "Text the name must contain, ignoring letter case.")
	String getName();

	/**
	 * Get the names.
	 *
	 * @return the value
	 */
	@Schema(description = "A list of texts, any of which the name must contain, ignoring letter case. "
			+ ApiDocs.LIST_FORMS)
	String[] getNames();

	/**
	 * Get the service identifier.
	 *
	 * @return the value
	 */
	@Schema(description = "A single service identifier to match.")
	String getServiceIdentifier();

	/**
	 * Get the service identifiers.
	 *
	 * @return the value
	 */
	@Schema(description = "A list of service identifiers to match. " + ApiDocs.LIST_FORMS)
	String[] getServiceIdentifiers();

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
	 * Get the source ID.
	 *
	 * @return the value
	 */
	@Schema(description = "A single source ID or " + ApiDocs.WILDCARD_PATTERN_LINK + " to match.")
	String getSourceId();

	/**
	 * Get the source IDs.
	 *
	 * @return the value
	 */
	@Schema(description = "A list of source IDs or " + ApiDocs.WILDCARD_PATTERN_LINK + "s to match. "
			+ ApiDocs.LIST_FORMS)
	String[] getSourceIds();

	/**
	 * Get the datum stream mapping ID.
	 *
	 * @return the value
	 */
	@Schema(description = "A single datum stream mapping ID to match.")
	Long getDatumStreamMappingId();

	/**
	 * Get the datum stream mapping IDs.
	 *
	 * @return the value
	 */
	@Schema(description = "A list of datum stream mapping IDs to match. " + ApiDocs.LIST_FORMS)
	Long[] getDatumStreamMappingIds();

	/**
	 * Get the integration ID.
	 *
	 * @return the value
	 */
	@Schema(description = "A single cloud integration ID to match.")
	Long getIntegrationId();

	/**
	 * Get the integration IDs.
	 *
	 * @return the value
	 */
	@Schema(description = "A list of cloud integration IDs to match. " + ApiDocs.LIST_FORMS)
	Long[] getIntegrationIds();

}
