/* ==================================================================
 * UserNodeCertificateDetailsResponse.java - 18/12/2026 4:30:10 pm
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
 * The details of a node certificate.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "UserNodeCertificateDetails", description = """
		A node's certificate details, read from its certificate store, with the certificate chain
		in PEM form.""")
@JsonPropertyOrder({ "userId", "nodeId", "created", "requestId", "certificateSubjectDN",
		"certificateIssuerDN", "certificateSerialNumber", "certificateValidFromDate",
		"certificateValidUntilDate", "certificateRenewAfterDate", "installationStatus", "pemValue" })
public interface UserNodeCertificateDetailsResponse {

	@Schema(description = "The ID of the account that owns the node.", example = "123")
	Long getUserId();

	@Schema(description = "The node ID.", example = "234")
	Long getNodeId();

	@Schema(description = "The date the certificate was created, " + UserApiDocs.TIMESTAMP_FORM + ".",
			example = "2026-12-18 02:44:08.081265Z")
	String getCreated();

	@Schema(description = "The ID of the certificate request.",
			example = "e88169e1ca5ed622a9fa9240ea6adef0")
	String getRequestId();

	@Schema(description = "The certificate's subject distinguished name.",
			example = "UID=234,CN=234,OU=SolarNode,O=SolarNetwork")
	String getCertificateSubjectDN();

	@Schema(description = "The certificate's issuer distinguished name.",
			example = "CN=SolarNetwork Root CA,OU=SolarNetwork Certification Authority,O=SolarNetwork")
	String getCertificateIssuerDN();

	@Schema(description = "The certificate's serial number, in hexadecimal.", example = "0x1a287071a6c")
	String getCertificateSerialNumber();

	@Schema(description = """
			The date the certificate is valid from, in `yyyy-MM-dd HH:mm:ss'Z'` form in the UTC
			time zone.""", example = "2026-12-18 02:44:08Z")
	String getCertificateValidFromDate();

	@Schema(description = "The date the certificate is valid until, in the same form.",
			example = "2028-12-17 02:44:08Z")
	String getCertificateValidUntilDate();

	@Schema(description = """
			The date after which the certificate can be
			[renewed](#tag/node/POST/nodes/cert/renew/{nodeId}), in the same form.""",
			example = "2028-09-17 02:44:08Z")
	String getCertificateRenewAfterDate();

	@Schema(description = """
			The status of the node's installation of a renewed certificate, while a renewal is
			pending.""",
			allowableValues = { "RequestQueued", "RequestReceived", "Installed", "Declined" })
	String getInstallationStatus();

	@Schema(description = "The certificate chain, in PEM form.",
			example = "-----BEGIN CERTIFICATE CHAIN-----\nMIIHDgYJKoZIhvcNAQcCoIIG/zCCBvsCAQEx...\n-----END CERTIFICATE CHAIN-----\n")
	String getPemValue();

}
