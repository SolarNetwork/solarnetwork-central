/* ==================================================================
 * UserNodeCertificateResponse.java - 18/12/2026 4:25:35 pm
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
 * A node certificate summary.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "UserNodeCertificate", description = """
		A node's certificate: its status, without the certificate itself.""")
@JsonPropertyOrder({ "userId", "nodeId", "created", "requestId", "status" })
public interface UserNodeCertificateResponse {

	@Schema(description = "The ID of the account that owns the node.", example = "123")
	Long getUserId();

	@Schema(description = "The node ID.", example = "234")
	Long getNodeId();

	@Schema(description = "The date the certificate was created, " + UserApiDocs.TIMESTAMP_FORM + ".",
			example = "2026-12-18 02:44:08.081264Z")
	String getCreated();

	@Schema(description = "The ID of the certificate request.",
			example = "e88169e1ca5ed622a9fa9240ea6adef0")
	String getRequestId();

	@Schema(description = """
			The certificate status: `a` when it has been requested but not yet issued, `v` when it
			is active, or `z` when it is disabled.""", allowableValues = { "a", "v", "z" })
	String getStatus();

}
