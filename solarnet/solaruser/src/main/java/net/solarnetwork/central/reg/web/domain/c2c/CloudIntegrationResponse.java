/* ==================================================================
 * CloudIntegrationResponse.java - 31/12/2026 8:00:00 am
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
 * A cloud integration.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "CloudIntegration", description = "A connection to an external cloud service.")
@JsonPropertyOrder({ "userId", "configId", "created", "modified", "enabled", "name", "serviceIdentifier",
		"serviceProperties" })
public interface CloudIntegrationResponse {

	/**
	 * Get the user ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of the account that owns the cloud integration.", example = "123")
	Long getUserId();

	/**
	 * Get the config ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of the cloud integration.", example = "1")
	Long getConfigId();

	/**
	 * Get the creation date.
	 *
	 * @return the value
	 */
	@Schema(description = "The date the cloud integration was created, " + UserApiDocs.TIMESTAMP_FORM
			+ ".", example = "2026-12-31 01:30:00.123456Z")
	String getCreated();

	/**
	 * Get the modification date.
	 *
	 * @return the value
	 */
	@Schema(description = "The date the cloud integration was last saved, " + UserApiDocs.TIMESTAMP_FORM
			+ ".", example = "2026-12-31 01:30:00.123456Z")
	String getModified();

	/**
	 * Get the enabled flag.
	 *
	 * @return the value
	 */
	@Schema(description = "`true` if the cloud integration is enabled.")
	Boolean getEnabled();

	/**
	 * Get the name.
	 *
	 * @return the value
	 */
	@Schema(description = "The display name.", example = "Site 1")
	String getName();

	/**
	 * Get the service identifier.
	 *
	 * @return the value
	 */
	@Schema(description = "The identifier of the cloud integration service.",
			example = "s10k.c2c.i9n.locus")
	String getServiceIdentifier();

	/**
	 * Get the service properties.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The settings of the service, by their keys. The values of secret settings, like
			passwords, are not given: a hash that starts with `{SSHA-256}` shows that one is saved.
			It is different each time.""",
			example = "{\"username\":\"user@example.com\",\"password\":\"{SSHA-256}f8L3O2njHmnyLFIh3+q8cylTiGzmFsAmub//OA10QPX5nHx7QEj7kA==\"}")
	Map<String, Object> getServiceProperties();

}
