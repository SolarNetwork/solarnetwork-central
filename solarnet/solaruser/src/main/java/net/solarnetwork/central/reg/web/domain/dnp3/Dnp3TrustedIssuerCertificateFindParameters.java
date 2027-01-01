/* ==================================================================
 * Dnp3TrustedIssuerCertificateFindParameters.java - 1/01/2027 5:30:00 pm
 *
 * Copyright 2027 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.reg.web.domain.dnp3;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;
import net.solarnetwork.central.web.domain.PagingParameters;

/**
 * DNP3 trusted issuer certificate search criteria.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "Dnp3TrustedIssuerCertificateFindParameters",
		description = "DNP3 trusted issuer certificate search criteria.")
@JsonPropertyOrder({ "subjectDn", "subjectDns", "enabled", "max", "offset" })
public interface Dnp3TrustedIssuerCertificateFindParameters extends PagingParameters {

	/**
	 * Get the subject DN.
	 *
	 * @return the value
	 */
	@Schema(description = "A single subject distinguished name to match.")
	String getSubjectDn();

	/**
	 * Get the subject DNs.
	 *
	 * @return the value
	 */
	@Schema(description = """
			A list of subject distinguished names to match. Repeat the parameter for each: with
			only one value, it is split at its commas.""")
	String[] getSubjectDns();

	/**
	 * Get the enabled flag.
	 *
	 * @return the value
	 */
	@Schema(description = "`true` to match only enabled certificates, or `false` for only disabled ones.")
	Boolean getEnabled();

}
