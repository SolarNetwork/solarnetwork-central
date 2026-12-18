/* ==================================================================
 * NodeFindParameters.java - 18/12/2026 4:34:38 pm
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

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;
import net.solarnetwork.central.web.domain.ApiDocs;
import net.solarnetwork.central.web.domain.PagingParameters;

/**
 * The query parameters of the node find method.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "NodeFindParameters", description = "Node search criteria.")
@JsonPropertyOrder({ "nodeId", "nodeIds", "name", "names", "locationId", "locationIds",
		"location.country", "location.timeZoneId", "orderBy", "max", "offset" })
public interface NodeFindParameters extends PagingParameters {

	@Schema(description = "A single node ID to match.")
	Long getNodeId();

	@Schema(description = "A list of node IDs to match. " + ApiDocs.LIST_FORMS)
	Long[] getNodeIds();

	@Schema(description = """
			A pattern to match against the node's name and description, as a case-insensitive
			POSIX regular expression: plain text matches anywhere in them.""")
	String getName();

	@Schema(description = "A list of name patterns, any of which can match. " + ApiDocs.LIST_FORMS)
	String[] getNames();

	@Schema(description = "A single node location ID to match.")
	Long getLocationId();

	@Schema(description = "A list of node location IDs to match. " + ApiDocs.LIST_FORMS)
	Long[] getLocationIds();

	@JsonProperty("location.country")
	@Schema(description = "A 2-character country code to match.", example = "NZ")
	String getLocationCountry();

	@JsonProperty("location.timeZoneId")
	@Schema(description = "A time zone identifier to match.", example = "Pacific/Auckland")
	String getLocationTimeZoneId();

	@Schema(description = ApiDocs.ORDER_BY_DESCRIPTION + """
			 The keys are `created`, `name`, `node` and `zone`; any other key sorts by node ID.
			If no keys are given, the results are sorted by node ID.""", example = "[\"name\"]")
	String[] getOrderBy();

}
