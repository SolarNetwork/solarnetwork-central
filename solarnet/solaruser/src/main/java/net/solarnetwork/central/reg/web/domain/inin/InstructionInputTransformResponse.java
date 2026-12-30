/* ==================================================================
 * InstructionInputTransformResponse.java - 30/12/2026 3:30:00 pm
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

import java.util.Map;
import io.swagger.v3.oas.annotations.media.Schema;
import net.solarnetwork.central.reg.web.domain.UserApiDocs;

/**
 * The properties that instruction input request and response transforms have in
 * common.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
public interface InstructionInputTransformResponse {

	/**
	 * Get the user ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of the account that owns the transform.", example = "123")
	Long getUserId();

	/**
	 * Get the transform ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of the transform.", example = "1")
	Long getTransformId();

	/**
	 * Get the creation date.
	 *
	 * @return the value
	 */
	@Schema(description = "The date the transform was created, " + UserApiDocs.TIMESTAMP_FORM + ".",
			example = "2026-12-30 01:30:00.123456Z")
	String getCreated();

	/**
	 * Get the modification date.
	 *
	 * @return the value
	 */
	@Schema(description = "The date the transform was last saved, " + UserApiDocs.TIMESTAMP_FORM + ".",
			example = "2026-12-30 01:30:00.123456Z")
	String getModified();

	/**
	 * Get the enabled flag.
	 *
	 * @return the value
	 */
	@Schema(description = "Always `true`: transforms can not be disabled.")
	Boolean getEnabled();

	/**
	 * Get the service properties.
	 *
	 * @return the value
	 */
	@Schema(description = "The settings of the transform service, by their keys.",
			example = "{\"xslt\":\"<xsl:stylesheet version=...\"}")
	Map<String, Object> getServiceProperties();

	/**
	 * Get the token ID.
	 *
	 * @return the value
	 */
	@Schema(description = InstructionInputApiDocs.TOKEN_ID,
			example = InstructionInputApiDocs.TOKEN_ID_EXAMPLE)
	String getTokenId();

}
