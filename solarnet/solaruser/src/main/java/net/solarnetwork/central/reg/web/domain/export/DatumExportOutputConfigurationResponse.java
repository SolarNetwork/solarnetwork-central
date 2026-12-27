/* ==================================================================
 * DatumExportOutputConfigurationResponse.java - 27/12/2026 10:00:00 pm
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
 * A format to export datum in.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "DatumExportOutputConfiguration", description = "A format to export datum in.")
@JsonPropertyOrder({ "id", "created", "userId", "name", "serviceIdentifier", "compressionTypeKey",
		"serviceProperties", "tokenId" })
public interface DatumExportOutputConfigurationResponse {

	/**
	 * Get the output configuration ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The output configuration ID.", example = ExportApiDocs.OUTPUT_ID_EXAMPLE)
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
	@Schema(description = "The name of the output configuration.", example = "CSV, compressed")
	String getName();

	/**
	 * Get the service identifier.
	 *
	 * @return the value
	 */
	@Schema(description = ExportApiDocs.OUTPUT_SERVICE_IDENTIFIER,
			example = ExportApiDocs.CSV_SERVICE_ID)
	String getServiceIdentifier();

	/**
	 * Get the compression type key.
	 *
	 * @return the value
	 */
	@Schema(description = ExportApiDocs.COMPRESSION_TYPE_KEY, allowableValues = { "n", "g", "x" },
			example = "x")
	String getCompressionTypeKey();

	/**
	 * Get the service properties.
	 *
	 * @return the value
	 */
	@Schema(description = ExportApiDocs.OUTPUT_SERVICE_PROPERTIES, example = "{\"includeHeader\":true}")
	Map<String, Object> getServiceProperties();

	/**
	 * Get the token ID.
	 *
	 * @return the value
	 */
	@Schema(description = ExportApiDocs.TOKEN_ID, example = ExportApiDocs.TOKEN_ID_EXAMPLE)
	String getTokenId();

}
