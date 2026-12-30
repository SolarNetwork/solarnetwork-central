/* ==================================================================
 * InstructionInputEndpointAuthorizationFindParameters.java - 30/12/2026 3:30:00 pm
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

package net.solarnetwork.central.reg.web.domain.inin;

import java.util.UUID;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;
import net.solarnetwork.central.web.domain.ApiDocs;
import net.solarnetwork.central.web.domain.PagingParameters;

/**
 * Instruction input endpoint authorization search criteria.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "InstructionInputEndpointAuthorizationFindParameters",
		description = "Instruction input endpoint authorization search criteria.")
@JsonPropertyOrder({ "endpointId", "endpointIds", "credentialId", "credentialIds", "enabled", "max",
		"offset" })
public interface InstructionInputEndpointAuthorizationFindParameters extends PagingParameters {

	/**
	 * Get the endpoint ID.
	 *
	 * @return the value
	 */
	@Schema(description = "A single endpoint ID to match.")
	UUID getEndpointId();

	/**
	 * Get the endpoint IDs.
	 *
	 * @return the value
	 */
	@Schema(description = "A list of endpoint IDs to match. " + ApiDocs.LIST_FORMS)
	UUID[] getEndpointIds();

	/**
	 * Get the credential ID.
	 *
	 * @return the value
	 */
	@Schema(description = "A single credential ID to match.")
	Long getCredentialId();

	/**
	 * Get the credential IDs.
	 *
	 * @return the value
	 */
	@Schema(description = "A list of credential IDs to match. " + ApiDocs.LIST_FORMS)
	Long[] getCredentialIds();

	/**
	 * Get the enabled flag.
	 *
	 * @return the value
	 */
	@Schema(description = "`true` to match only enabled authorizations, or `false` for only disabled ones.")
	Boolean getEnabled();

}
