/* ==================================================================
 * DatumExportDestinationConfigurationInput.java - 27/12/2026 10:00:00 pm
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

/**
 * A place to export datum to, to save.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "DatumExportDestinationConfigurationInput",
		description = "A place to export datum to, to save.")
@JsonPropertyOrder({ "id", "name", "serviceIdentifier", "serviceProperties" })
public interface DatumExportDestinationConfigurationInput {

	/**
	 * Get the ID.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The ID of the configuration to update. Leave it out to create one.""",
			example = ExportApiDocs.DESTINATION_ID_EXAMPLE)
	Long getId();

	/**
	 * Get the name.
	 *
	 * @return the value
	 */
	@Schema(description = "A name for the configuration.", maxLength = 64,
			requiredMode = Schema.RequiredMode.REQUIRED, example = "My bucket")
	String getName();

	/**
	 * Get the service identifier.
	 *
	 * @return the value
	 */
	@Schema(description = ExportApiDocs.DESTINATION_SERVICE_IDENTIFIER
			+ ExportApiDocs.UNSUPPORTED_SERVICE_NOTE, maxLength = 128,
			requiredMode = Schema.RequiredMode.REQUIRED, example = ExportApiDocs.S3_SERVICE_ID)
	String getServiceIdentifier();

	/**
	 * Get the service properties.
	 *
	 * @return the value
	 */
	@Schema(description = ExportApiDocs.DESTINATION_SERVICE_PROPERTIES,
			example = "{\"path\":\"s3-us-west-2.amazonaws.com/my-bucket/data-exports\",\"filenameTemplate\":\"data-export-{date}.{ext}\",\"accessKey\":\"mRWO6qzn57AFfIq0Qo60zyD3\",\"secretKey\":\"alkjdsfoaseifuasldfasdfas\"}")
	Map<String, Object> getServiceProperties();

}
