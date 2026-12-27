/* ==================================================================
 * DatumExportTaskDestinationResponse.java - 27/12/2026 10:00:00 pm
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
 * The destination of an ad hoc export task.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "DatumExportTaskDestination", description = "The destination of an ad hoc export task.")
@JsonPropertyOrder({ "name", "serviceIdentifier", "serviceProperties" })
public interface DatumExportTaskDestinationResponse {

	/**
	 * Get the name.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The name of the destination configuration, or of the export if it has its own
			destination settings.""", example = "My bucket")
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

}
