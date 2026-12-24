/* ==================================================================
 * DatumStreamAliasGrantResponse.java - 24/12/2026 11:54:32 am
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
import net.solarnetwork.central.reg.web.domain.UserApiDocs;
import net.solarnetwork.central.web.domain.ApiDocs;

/**
 * A datum stream alias grant.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "DatumStreamAliasGrant", description = """
		A grant that allows another account to create aliases of some of the datum streams of the
		account that made it. A stream must match both the node and the source IDs.""")
@JsonPropertyOrder({ "userId", "grantId", "created", "modified", "enabled", "allowPublic", "granteeId",
		"nodeIds", "sourceIds" })
public interface DatumStreamAliasGrantResponse {

	/**
	 * Get the user ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of the account that made the grant and owns the streams.",
			example = "2")
	Long getUserId();

	/**
	 * Get the grant ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of the grant.", example = "1")
	Long getGrantId();

	/**
	 * Get the creation date.
	 *
	 * @return the value
	 */
	@Schema(description = "The date the grant was created, " + UserApiDocs.TIMESTAMP_FORM + ".",
			example = "2026-12-23 22:21:28.573149Z")
	String getCreated();

	/**
	 * Get the modification date.
	 *
	 * @return the value
	 */
	@Schema(description = "The date the grant was last saved, " + UserApiDocs.TIMESTAMP_FORM + ".",
			example = "2026-12-23 22:21:28.682701Z")
	String getModified();

	/**
	 * Get the enabled flag.
	 *
	 * @return the value
	 */
	@Schema(description = "`true` if the grant is in effect. Aliases that depend on it resolve only "
			+ "while it is.")
	Boolean getEnabled();

	/**
	 * Get the allow public flag.
	 *
	 * @return the value
	 */
	@Schema(description = "`true` if aliases on public nodes resolve too, so that anyone can read the "
			+ "streams through them without a token.")
	Boolean getAllowPublic();

	/**
	 * Get the grantee ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of the account that can create the aliases.", example = "1")
	Long getGranteeId();

	/**
	 * Get the node IDs.
	 *
	 * @return the value
	 */
	@Schema(description = "The IDs of the nodes whose streams the grant covers. Omitted when it "
			+ "covers all the nodes of the account that made it.", example = "[123]")
	Long[] getNodeIds();

	/**
	 * Get the source IDs.
	 *
	 * @return the value
	 */
	@Schema(description = "The source IDs the grant covers, which can be a "
			+ ApiDocs.WILDCARD_PATTERN_LINK + ". Omitted when it covers all sources.",
			example = "[\"meter/*\"]")
	String[] getSourceIds();

}
