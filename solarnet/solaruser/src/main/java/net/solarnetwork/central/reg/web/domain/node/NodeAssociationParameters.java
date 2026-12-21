/* ==================================================================
 * NodeAssociationParameters.java - 18/12/2026 4:33:31 pm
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

/**
 * The form fields of a node association.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "NodeAssociationParameters", description = "The details of a node invitation to accept.")
@JsonPropertyOrder({ "username", "confirmationKey", "keystorePassword" })
public interface NodeAssociationParameters {

	@Schema(description = "The email address of the account that made the invitation.",
			requiredMode = Schema.RequiredMode.REQUIRED, example = "tester@localhost")
	String getUsername();

	@Schema(description = "The confirmation key from the invitation.",
			requiredMode = Schema.RequiredMode.REQUIRED, example = "3d0c1f4c9b5e6a7d8f9e0a1b2c3d4e5f")
	String getConfirmationKey();

	@Schema(description = """
			A password to encrypt the node's new private key and certificate with. If not given,
			no certificate is created.""", format = "password", example = "Secret.123")
	String getKeystorePassword();

}
