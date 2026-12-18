/* ==================================================================
 * UserNodeResponse.java - 18/12/2026 4:27:49 pm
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

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;
import net.solarnetwork.central.reg.web.domain.UserApiDocs;

/**
 * A node of an account.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "UserNode", description = "A node of an account.")
@JsonPropertyOrder({ "id", "userId", "created", "name", "description", "idAndName",
		"requiresAuthorization", "node", "nodeLocation", "user", "certificate", "transfer" })
public interface UserNodeResponse {

	@Schema(description = "The node ID.", example = "123")
	Long getId();

	@Schema(description = "The ID of the account that owns the node.", example = "234")
	Long getUserId();

	@Schema(description = "The date the node was added to the account, " + UserApiDocs.TIMESTAMP_FORM
			+ ".", example = "2026-12-15 22:01:00.195261Z")
	String getCreated();

	@Schema(description = "The name given to the node, if any.", example = "Home")
	String getName();

	@Schema(description = "The description given to the node, if any.", example = "Example SolarNode")
	String getDescription();

	@Schema(description = """
			The node ID and name, as `{id} - {name}`, or the ID alone when the node has no
			name.""", example = "123 - Home")
	String getIdAndName();

	@Schema(description = """
			`true` if the node's data is private, so that reading it needs a security token.""")
	Boolean getRequiresAuthorization();

	@Schema(description = "More details of the node.")
	SolarNodeResponse getNode();

	@Schema(description = "The node's location.")
	SolarLocationResponse getNodeLocation();

	@Schema(description = "The account that owns the node.")
	UserResponse getUser();

	@Schema(description = "The node's certificate, when the response includes it.")
	UserNodeCertificateResponse getCertificate();

	@Schema(description = "A pending transfer of the node to another account, if any.")
	UserNodeTransferResponse getTransfer();

}
