/* ==================================================================
 * DatumStreamAliasGrantReceivedFindParameters.java - 24/12/2026 11:57:52 am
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
import net.solarnetwork.central.web.domain.PagingParameters;

/**
 * Search criteria for the datum stream alias grants made to an account.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "DatumStreamAliasGrantReceivedFindParameters",
		description = "Search criteria for the datum stream alias grants made to an account.")
@JsonPropertyOrder({ "userId", "userIds", "grantId", "grantIds", "max", "offset" })
public interface DatumStreamAliasGrantReceivedFindParameters extends PagingParameters {

	/**
	 * Get the user ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of a single account that made the grants.")
	Long getUserId();

	/**
	 * Get the user IDs.
	 *
	 * @return the value
	 */
	@Schema(description = "A list of IDs of accounts that made the grants. " + ApiDocs.LIST_FORMS)
	Long[] getUserIds();

	/**
	 * Get the grant ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of a single grant to match.")
	Long getGrantId();

	/**
	 * Get the grant IDs.
	 *
	 * @return the value
	 */
	@Schema(description = "A list of grant IDs to match. " + ApiDocs.LIST_FORMS)
	Long[] getGrantIds();

}
