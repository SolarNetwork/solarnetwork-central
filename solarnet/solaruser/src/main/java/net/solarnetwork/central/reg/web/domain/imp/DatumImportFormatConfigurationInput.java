/* ==================================================================
 * DatumImportFormatConfigurationInput.java - 29/12/2026 7:30:00 am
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
import org.jspecify.annotations.Nullable;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import net.solarnetwork.central.datum.imp.domain.BasicInputConfiguration;

/**
 * The input format of a datum import.
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "DatumImportFormatConfigurationInput", description = "How to read the data to import.")
@JsonPropertyOrder({ "name", "timeZoneId", "serviceIdentifier", "serviceProperties" })
public class DatumImportFormatConfigurationInput {

	@Schema(description = ImportApiDocs.FORMAT_NAME, example = "Meter CSV")
	private @Nullable String name;

	@Schema(description = ImportApiDocs.TIME_ZONE_ID, example = ImportApiDocs.TIME_ZONE_EXAMPLE)
	private @Nullable String timeZoneId;

	@Schema(description = ImportApiDocs.SERVICE_IDENTIFIER, requiredMode = Schema.RequiredMode.REQUIRED,
			example = ImportApiDocs.BASIC_CSV_SERVICE_ID)
	@NotBlank
	private @Nullable String serviceIdentifier;

	@Schema(description = ImportApiDocs.SERVICE_PROPERTIES,
			example = "{\"headerRowCount\":\"1\",\"dateFormat\":\"yyyy-MM-dd HH:mm:ss\"}")
	private @Nullable Map<String, Object> serviceProperties;

	/**
	 * Constructor.
	 */
	public DatumImportFormatConfigurationInput() {
		super();
	}

	/**
	 * Create a configuration from this input.
	 *
	 * @param userId
	 *        the ID of the user that owns the configuration
	 * @return the new configuration
	 */
	public final BasicInputConfiguration toConfiguration(Long userId) {
		final BasicInputConfiguration result = new BasicInputConfiguration(userId);
		result.setName(name);
		result.setTimeZoneId(timeZoneId);
		result.setServiceIdentifier(serviceIdentifier);
		result.setServiceProps(serviceProperties);
		return result;
	}

	/**
	 * Get the name.
	 *
	 * @return the name
	 */
	public final @Nullable String getName() {
		return name;
	}

	/**
	 * Set the name.
	 *
	 * @param name
	 *        the name to set
	 */
	public final void setName(@Nullable String name) {
		this.name = name;
	}

	/**
	 * Get the time zone ID.
	 *
	 * @return the time zone ID
	 */
	public final @Nullable String getTimeZoneId() {
		return timeZoneId;
	}

	/**
	 * Set the time zone ID.
	 *
	 * @param timeZoneId
	 *        the time zone ID to set
	 */
	public final void setTimeZoneId(@Nullable String timeZoneId) {
		this.timeZoneId = timeZoneId;
	}

	/**
	 * Get the input format service identifier.
	 *
	 * @return the identifier
	 */
	public final @Nullable String getServiceIdentifier() {
		return serviceIdentifier;
	}

	/**
	 * Set the input format service identifier.
	 *
	 * @param serviceIdentifier
	 *        the identifier to set
	 */
	public final void setServiceIdentifier(@Nullable String serviceIdentifier) {
		this.serviceIdentifier = serviceIdentifier;
	}

	/**
	 * Get the input format settings.
	 *
	 * @return the settings
	 */
	public final @Nullable Map<String, Object> getServiceProperties() {
		return serviceProperties;
	}

	/**
	 * Set the input format settings.
	 *
	 * @param serviceProperties
	 *        the settings to set
	 */
	public final void setServiceProperties(@Nullable Map<String, Object> serviceProperties) {
		this.serviceProperties = serviceProperties;
	}

}
