/* ==================================================================
 * NodeAssociationResponse.java - 18/12/2026 4:31:17 pm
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
 * The result of a node association.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "NodeAssociation", description = "The new node's details and certificate.")
@JsonPropertyOrder({ "networkId", "confirmationKey", "forceTLS", "networkCertificateStatus",
		"networkCertificateSubjectDN", "networkCertificate" })
public interface NodeAssociationResponse {

	@Schema(description = "The ID of the new node.", example = "234")
	Long getNetworkId();

	@Schema(description = """
			A confirmation code for the association, calculated from the node ID and the
			confirmation date. It is not the invitation's confirmation key.""",
			example = "7bc96069d022903245314d43ded5c39b48114028db83936b9b1fea40e08799b5")
	String getConfirmationKey();

	@Schema(description = "Always `false`.")
	Boolean getForceTLS();

	@Schema(description = """
			The status of the node's certificate: `Requested`, `Active` or `Disabled`. Omitted when
			no `keystorePassword` was given, as then no certificate is created.""",
			allowableValues = { "Requested", "Active", "Disabled" })
	String getNetworkCertificateStatus();

	@Schema(description = "The subject distinguished name of the node's certificate.",
			example = "UID=234,CN=234,OU=SolarNode,O=SolarNetwork")
	String getNetworkCertificateSubjectDN();

	@Schema(description = """
			When the certificate is `Active`, the node's PKCS#12 certificate store, holding its
			private key and certificate chain, encrypted with the `keystorePassword` and Base64
			encoded.""", example = "MIIOgAIBAzCCDioGCSqGSIb3DQEHAaCCDhsEgg4X...")
	String getNetworkCertificate();

}
