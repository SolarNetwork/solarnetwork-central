/* ==================================================================
 * DatumExportOutputConfigurationInput.java - 27/12/2026 10:00:00 pm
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
 * A format to export datum in, to save.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "DatumExportOutputConfigurationInput",
		description = "A format to export datum in, to save.")
@JsonPropertyOrder({ "id", "name", "serviceIdentifier", "compressionTypeKey", "serviceProperties" })
public interface DatumExportOutputConfigurationInput {

	/**
	 * Get the ID.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The ID of the configuration to update. Leave it out to create one.""",
			example = ExportApiDocs.OUTPUT_ID_EXAMPLE)
	Long getId();

	/**
	 * Get the name.
	 *
	 * @return the value
	 */
	@Schema(description = "A name for the configuration.", maxLength = 64,
			requiredMode = Schema.RequiredMode.REQUIRED, example = "CSV, compressed")
	String getName();

	/**
	 * Get the service identifier.
	 *
	 * @return the value
	 */
	@Schema(description = ExportApiDocs.OUTPUT_SERVICE_IDENTIFIER
			+ ExportApiDocs.UNSUPPORTED_SERVICE_NOTE, maxLength = 128,
			requiredMode = Schema.RequiredMode.REQUIRED, example = ExportApiDocs.CSV_SERVICE_ID)
	String getServiceIdentifier();

	/**
	 * Get the compression type key.
	 *
	 * @return the value
	 */
	@Schema(description = ExportApiDocs.COMPRESSION_TYPE_KEY, allowableValues = { "n", "g", "x" },
			requiredMode = Schema.RequiredMode.REQUIRED, example = "x")
	String getCompressionTypeKey();

	/**
	 * Get the service properties.
	 *
	 * @return the value
	 */
	@Schema(description = ExportApiDocs.OUTPUT_SERVICE_PROPERTIES, example = "{\"includeHeader\":true}")
	Map<String, Object> getServiceProperties();

}
