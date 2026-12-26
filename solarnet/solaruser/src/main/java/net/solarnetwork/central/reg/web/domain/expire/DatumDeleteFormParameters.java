/* ==================================================================
 * DatumDeleteFormParameters.java - 27/12/2026 8:20:00 am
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

package net.solarnetwork.central.reg.web.domain.expire;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;
import net.solarnetwork.central.web.domain.ApiDocs;
import net.solarnetwork.central.web.domain.LocalDateRangeParameters;
import net.solarnetwork.central.web.domain.NodeIdsParameters;
import net.solarnetwork.central.web.domain.SourceIdsParameters;

/**
 * The form fields that choose the datum to delete.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * <p>
 * The dates have no example on purpose. API tools fill in the required fields
 * with their examples and can leave out the optional ones, and a delete without
 * a node ID matches all the nodes of the account.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "DatumDeleteParameters", description = "The criteria of the datum to delete.")
@JsonPropertyOrder({ "nodeId", "nodeIds", "sourceId", "sourceIds", "localStartDate", "localEndDate" })
public interface DatumDeleteFormParameters
		extends NodeIdsParameters, SourceIdsParameters, LocalDateRangeParameters {

	/**
	 * Get the node IDs.
	 *
	 * @return the value
	 */
	@Override
	@Schema(description = "A comma-delimited list of node IDs.", implementation = String.class)
	Long[] getNodeIds();

	/**
	 * Get the source ID.
	 *
	 * @return the value
	 */
	@Override
	@Schema(description = "The ID of a single source. A " + ApiDocs.WILDCARD_PATTERN_LINK
			+ " can be used to match all the sources with IDs that match the pattern.")
	String getSourceId();

	/**
	 * Get the source IDs.
	 *
	 * @return the value
	 */
	@Override
	@Schema(description = "A comma-delimited list of source IDs, or wildcard patterns.",
			implementation = String.class)
	String[] getSourceIds();

	/**
	 * Get the local start date.
	 *
	 * @return the value
	 */
	@Override
	@Schema(description = "The **inclusive** starting date of the datum to delete, "
			+ ExpireApiDocs.LOCAL_DATE_NOTE, requiredMode = Schema.RequiredMode.REQUIRED)
	String getLocalStartDate();

	/**
	 * Get the local end date.
	 *
	 * @return the value
	 */
	@Override
	@Schema(description = "The **exclusive** ending date of the datum to delete, "
			+ ExpireApiDocs.LOCAL_DATE_NOTE, requiredMode = Schema.RequiredMode.REQUIRED)
	String getLocalEndDate();

}
