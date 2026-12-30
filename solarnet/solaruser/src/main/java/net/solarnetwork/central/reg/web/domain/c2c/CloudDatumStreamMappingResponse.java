/* ==================================================================
 * CloudDatumStreamMappingResponse.java - 31/12/2026 8:00:00 am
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

package net.solarnetwork.central.reg.web.domain.c2c;

import java.util.Map;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;
import net.solarnetwork.central.reg.web.domain.UserApiDocs;

/**
 * A cloud datum stream mapping.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "CloudDatumStreamMapping",
		description = "A group of mappings of cloud data values to datum properties.")
@JsonPropertyOrder({ "userId", "configId", "created", "modified", "name", "integrationId",
		"serviceProperties" })
public interface CloudDatumStreamMappingResponse {

	/**
	 * Get the user ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of the account that owns the datum stream mapping.", example = "123")
	Long getUserId();

	/**
	 * Get the config ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of the datum stream mapping.", example = "1")
	Long getConfigId();

	/**
	 * Get the creation date.
	 *
	 * @return the value
	 */
	@Schema(description = "The date the datum stream mapping was created, " + UserApiDocs.TIMESTAMP_FORM
			+ ".", example = "2026-12-31 01:30:00.123456Z")
	String getCreated();

	/**
	 * Get the modification date.
	 *
	 * @return the value
	 */
	@Schema(description = "The date the datum stream mapping was last saved, "
			+ UserApiDocs.TIMESTAMP_FORM + ".", example = "2026-12-31 01:30:00.123456Z")
	String getModified();

	/**
	 * Get the name.
	 *
	 * @return the value
	 */
	@Schema(description = "The display name.", example = "Site 1 meter")
	String getName();

	/**
	 * Get the integration id.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of the cloud integration.", example = "1")
	Long getIntegrationId();

	/**
	 * Get the service properties.
	 *
	 * @return the value
	 */
	@Schema(description = "Any extra details that were saved with the mapping.",
			example = "{\"note\":\"For site 1\"}")
	Map<String, Object> getServiceProperties();

}
