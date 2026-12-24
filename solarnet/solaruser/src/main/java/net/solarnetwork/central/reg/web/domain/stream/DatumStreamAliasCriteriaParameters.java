/* ==================================================================
 * DatumStreamAliasCriteriaParameters.java - 24/12/2026 11:56:03 am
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

package net.solarnetwork.central.reg.web.domain.stream;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;
import net.solarnetwork.central.web.domain.ApiDocs;

/**
 * Datum stream alias criteria.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "DatumStreamAliasCriteriaParameters", description = "Datum stream alias criteria.")
@JsonPropertyOrder({ "nodeId", "nodeIds", "sourceId", "sourceIds", "streamId", "streamIds",
		"streamAliasMatchType" })
public interface DatumStreamAliasCriteriaParameters {

	/**
	 * Get the node ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of a single node to match.")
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
	@Schema(description = "A list of source IDs to match. " + ApiDocs.WILDCARD_PATTERN_LINK
			+ " values can be used. " + ApiDocs.LIST_FORMS)
	String[] getSourceIds();

	/**
	 * Get the stream ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of a single alias, or of a datum stream that aliases point to, to match.",
			format = "uuid")
	String getStreamId();

	/**
	 * Get the stream IDs.
	 *
	 * @return the value
	 */
	@Schema(description = "A list of IDs of aliases, or of datum streams that aliases point to, to match. "
			+ ApiDocs.LIST_FORMS)
	String[] getStreamIds();

	/**
	 * Get the match type.
	 *
	 * @return the value
	 */
	@Schema(description = """
			What the node, source, and stream criteria match: the IDs of the alias (`AliasOnly`), of
			the datum stream it points to (`OriginalOnly`), or either.""",
			allowableValues = { "OriginalOrAlias", "OriginalOnly", "AliasOnly" },
			defaultValue = "OriginalOrAlias")
	String getStreamAliasMatchType();

}
