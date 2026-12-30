/* ==================================================================
 * SettingSpecifierResponse.java - 27/12/2026 10:00:00 pm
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

import java.util.Map;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * A setting of a service.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "SettingSpecifier", description = "A setting of a service.")
@JsonPropertyOrder({ "key", "type", "defaultValue", "secureTextEntry", "trueValue", "falseValue",
		"valueTitles" })
public interface SettingSpecifierResponse {

	/**
	 * Get the key.
	 *
	 * @return the value
	 */
	@Schema(description = "The name of the setting, as used in the service properties.",
			example = "includeHeader")
	String getKey();

	/**
	 * Get the type.
	 *
	 * @return the value
	 */
	@Schema(description = "The kind of setting, such as text or an on/off toggle.",
			example = "net.solarnetwork.settings.ToggleSettingSpecifier")
	String getType();

	/**
	 * Get the default value.
	 *
	 * @return the value
	 */
	@Schema(description = "The value used if the setting is left out.", example = "true")
	Object getDefaultValue();

	/**
	 * Get the secure flag.
	 *
	 * @return the value
	 */
	@Schema(description = """
			`true` if the value is a secret, such as a password. Only text settings have this.""",
			example = "false")
	boolean getSecureTextEntry();

	/**
	 * Get the true value.
	 *
	 * @return the value
	 */
	@Schema(description = "The value that turns a toggle on. Only toggles have this.", example = "true")
	Object getTrueValue();

	/**
	 * Get the false value.
	 *
	 * @return the value
	 */
	@Schema(description = "The value that turns a toggle off. Only toggles have this.",
			example = "false")
	Object getFalseValue();

	/**
	 * Get the choices.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The values to choose from, with the name of each. Only settings with a choice have
			this.""", example = "{\"FiveMinute\":\"FiveMinute\",\"Hour\":\"Hour\"}")
	Map<String, String> getValueTitles();

}
