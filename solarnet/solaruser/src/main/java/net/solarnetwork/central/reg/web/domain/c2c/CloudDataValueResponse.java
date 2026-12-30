/* ==================================================================
 * CloudDataValueResponse.java - 31/12/2026 8:00:00 am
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

import java.util.List;
import java.util.Map;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;
import net.solarnetwork.central.reg.web.domain.UserApiDocs;

/**
 * A cloud data value.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "CloudDataValue", description = """
		A level of the data that a cloud service has, such as a site, device, or measurement.""")
@JsonPropertyOrder({ "name", "reference", "identifiers", "metadata", "children" })
public interface CloudDataValueResponse {

	/**
	 * Get the name.
	 *
	 * @return the value
	 */
	@Schema(description = "The display name.", example = "AC Power avg")
	String getName();

	/**
	 * Get the reference.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The value to use as the `valueReference` of a mapping property, or the
			`controlReference` of a control. Only the values at the end of the tree, without
			`children`, can be used.""", example = "/1122334/5555566/W/W_avg")
	String getReference();

	/**
	 * Get the identifiers.
	 *
	 * @return the value
	 */
	@Schema(description = "The identifiers of all levels down to this one.",
			example = "[\"1122334\",\"5555566\",\"W\",\"W_avg\"]")
	List<String> getIdentifiers();

	/**
	 * Get the metadata.
	 *
	 * @return the value
	 */
	@Schema(description = "Any [details](" + UserApiDocs.CLOUD_INTEGRATIONS_API_URL
			+ "#datum-stream-data-value-metadata) the service has, which depend on the service.",
			example = "{\"unit\":\"W\"}")
	Map<String, Object> getMetadata();

	/**
	 * Get the children.
	 *
	 * @return the value
	 */
	@Schema(description = "The next level of the data, if the service gives it at once.")
	List<CloudDataValueResponse> getChildren();

}
