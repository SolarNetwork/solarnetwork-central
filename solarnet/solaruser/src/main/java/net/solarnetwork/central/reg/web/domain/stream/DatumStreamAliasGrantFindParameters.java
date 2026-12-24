/* ==================================================================
 * DatumStreamAliasGrantFindParameters.java - 24/12/2026 11:57:15 am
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
 * Datum stream alias grant search criteria.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "DatumStreamAliasGrantFindParameters",
		description = "Datum stream alias grant search criteria.")
@JsonPropertyOrder({ "grantId", "grantIds", "granteeId", "granteeIds", "enabled", "max", "offset" })
public interface DatumStreamAliasGrantFindParameters extends PagingParameters {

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

	/**
	 * Get the grantee ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of a single account the grants were made to.")
	Long getGranteeId();

	/**
	 * Get the grantee IDs.
	 *
	 * @return the value
	 */
	@Schema(description = "A list of IDs of accounts the grants were made to. " + ApiDocs.LIST_FORMS)
	Long[] getGranteeIds();

	/**
	 * Get the enabled flag.
	 *
	 * @return the value
	 */
	@Schema(description = "`true` to match only enabled grants, or `false` to match only disabled ones.")
	Boolean getEnabled();

}
