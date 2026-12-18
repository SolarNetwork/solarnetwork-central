/* ==================================================================
 * SecurityTokenFindParameters.java - 18/12/2026 10:56:31 am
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

package net.solarnetwork.central.reg.web.domain.token;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import net.solarnetwork.central.web.domain.ApiDocs;

/**
 * Security token search criteria.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "SecurityTokenFindParameters", description = "Security token search criteria.")
@JsonPropertyOrder({ "identifier", "identifiers", "active", "tokenType", "tokenTypes", "orderBy" })
public interface SecurityTokenFindParameters {

	/**
	 * Get the token ID.
	 *
	 * @return the value
	 */
	@Schema(description = "A single token ID to match.")
	String getIdentifier();

	/**
	 * Get the token IDs.
	 *
	 * @return the value
	 */
	@Schema(description = "A list of token IDs to match. " + ApiDocs.LIST_FORMS)
	String[] getIdentifiers();

	/**
	 * Get the active flag.
	 *
	 * @return the value
	 */
	@Schema(description = "`true` to match `Active` tokens only, `false` to match `Disabled` "
			+ "tokens only.")
	Boolean getActive();

	/**
	 * Get the token type.
	 *
	 * @return the value
	 */
	@Schema(description = "A single token type to match.", allowableValues = { "User", "ReadNodeData" })
	String getTokenType();

	/**
	 * Get the token types.
	 *
	 * @return the value
	 */
	@ArraySchema(
			arraySchema = @Schema(description = "A list of token types to match. " + ApiDocs.LIST_FORMS),
			schema = @Schema(allowableValues = { "User", "ReadNodeData" }))
	String[] getTokenTypes();

	/**
	 * Get the sort keys.
	 *
	 * @return the value
	 */
	@Schema(description = ApiDocs.ORDER_BY_DESCRIPTION
			+ " The keys are `created`, `status` and `type`; any other key sorts by token ID. "
			+ "If no keys are given, the results are sorted by token ID.",
			example = "[\"type\", \"created~\"]")
	String[] getOrderBy();

}
