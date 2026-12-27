/* ==================================================================
 * DatumExportDestinationConfigurationResponse.java - 27/12/2026 10:00:00 pm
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

package net.solarnetwork.central.reg.web.domain.export;

import java.util.Map;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;
import net.solarnetwork.central.reg.web.domain.UserApiDocs;

/**
 * A place to export datum to.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "DatumExportDestinationConfiguration", description = "A place to export datum to.")
@JsonPropertyOrder({ "id", "created", "userId", "name", "serviceIdentifier", "serviceProperties",
		"tokenId" })
public interface DatumExportDestinationConfigurationResponse {

	/**
	 * Get the destination configuration ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The destination configuration ID.",
			example = ExportApiDocs.DESTINATION_ID_EXAMPLE)
	Long getId();

	/**
	 * Get the creation date.
	 *
	 * @return the value
	 */
	@Schema(description = "The date the configuration was created, " + UserApiDocs.TIMESTAMP_FORM + ".",
			example = "2026-12-27 02:30:00.692667Z")
	String getCreated();

	/**
	 * Get the user ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of the account that owns the configuration.", example = "42")
	Long getUserId();

	/**
	 * Get the name.
	 *
	 * @return the value
	 */
	@Schema(description = "The name of the destination configuration.", example = "My bucket")
	String getName();

	/**
	 * Get the service identifier.
	 *
	 * @return the value
	 */
	@Schema(description = ExportApiDocs.DESTINATION_SERVICE_IDENTIFIER,
			example = ExportApiDocs.S3_SERVICE_ID)
	String getServiceIdentifier();

	/**
	 * Get the service properties.
	 *
	 * @return the value
	 */
	@Schema(description = ExportApiDocs.DESTINATION_SERVICE_PROPERTIES + " "
			+ ExportApiDocs.SECRET_PROPERTIES_NOTE,
			example = "{\"path\":\"s3-us-west-2.amazonaws.com/my-bucket/data-exports\",\"filenameTemplate\":\"data-export-{date}.{ext}\",\"accessKey\":\"mRWO6qzn57AFfIq0Qo60zyD3\",\"secretKey\":\"{SSHA-256}CXZ3Rz5botMSZi4AOyKgxoJr8OoCw==\"}")
	Map<String, Object> getServiceProperties();

	/**
	 * Get the token ID.
	 *
	 * @return the value
	 */
	@Schema(description = ExportApiDocs.TOKEN_ID, example = ExportApiDocs.TOKEN_ID_EXAMPLE)
	String getTokenId();

}
