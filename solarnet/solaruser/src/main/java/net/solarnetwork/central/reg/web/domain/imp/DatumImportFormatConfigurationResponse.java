/* ==================================================================
 * DatumImportFormatConfigurationResponse.java - 29/12/2026 7:30:00 am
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

package net.solarnetwork.central.reg.web.domain.imp;

import java.util.Map;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * The input format of a datum import job.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "DatumImportFormatConfiguration", description = "How to read the data to import.")
@JsonPropertyOrder({ "name", "timeZoneId", "serviceIdentifier", "serviceProperties" })
public interface DatumImportFormatConfigurationResponse {

	/**
	 * Get the name.
	 *
	 * @return the value
	 */
	@Schema(description = ImportApiDocs.FORMAT_NAME, example = "Meter CSV")
	String getName();

	/**
	 * Get the time zone ID.
	 *
	 * @return the value
	 */
	@Schema(description = ImportApiDocs.TIME_ZONE_ID, example = ImportApiDocs.TIME_ZONE_EXAMPLE)
	String getTimeZoneId();

	/**
	 * Get the service identifier.
	 *
	 * @return the value
	 */
	@Schema(description = ImportApiDocs.SERVICE_IDENTIFIER, example = ImportApiDocs.BASIC_CSV_SERVICE_ID)
	String getServiceIdentifier();

	/**
	 * Get the service properties.
	 *
	 * @return the value
	 */
	@Schema(description = "The settings of the input format, by their keys, as they were given.",
			example = "{\"headerRowCount\":\"1\",\"dateFormat\":\"yyyy-MM-dd HH:mm:ss\"}")
	Map<String, Object> getServiceProperties();

}
