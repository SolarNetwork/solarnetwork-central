/* ==================================================================
 * ConfigurableServiceInfoResponse.java - 27/12/2026 10:00:00 pm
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

package net.solarnetwork.central.reg.web.domain;

import java.util.List;
import java.util.Map;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;
import net.solarnetwork.central.web.domain.ApiDocs;

/**
 * A service to use in a configuration, with its settings.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "ConfigurableServiceInfo",
		description = "A service to use in a configuration, with its settings.")
@JsonPropertyOrder({ "id", "locale", "localizedName", "localizedDescription", "settingSpecifiers",
		"localizedInfoMessages" })
public interface ConfigurableServiceInfoResponse extends LocalizedServiceInfoResponse {

	/**
	 * Get the ID.
	 *
	 * @return the value
	 */
	@Override
	@Schema(description = """
			The identifier to use as the `serviceIdentifier` of a configuration.""",
			example = "net.solarnetwork.central.datum.export.standard.CsvDatumExportOutputFormatService")
	String getId();

	/**
	 * Get the name.
	 *
	 * @return the value
	 */
	@Override
	@Schema(description = "The name to show.", example = "CSV")
	String getLocalizedName();

	/**
	 * Get the description.
	 *
	 * @return the value
	 */
	@Override
	@Schema(description = "A description to show.",
			example = "Export data in comma separated values (spreadsheet) format.")
	String getLocalizedDescription();

	/**
	 * Get the settings.
	 *
	 * @return the value
	 */
	@Schema(description = "The [settings](" + ApiDocs.SOLARNET_GLOBAL_OBJECTS_URL
			+ "#setting-specifier) that the service has.")
	List<SettingSpecifierResponse> getSettingSpecifiers();

	/**
	 * Get the setting names.
	 *
	 * @return the value
	 */
	@Schema(description = "The names and descriptions of the settings, as pairs of [localized messages]("
			+ ApiDocs.SOLARNET_GLOBAL_OBJECTS_URL
			+ "#localized-setting-specifiers): `X.key` is the name of the setting with the key `X`, and `X.desc` its description.",
			example = "{\"includeHeader.key\":\"Include Header\",\"includeHeader.desc\":\"Toggle the inclusion of a CSV header row.\"}")
	Map<String, String> getLocalizedInfoMessages();

}
