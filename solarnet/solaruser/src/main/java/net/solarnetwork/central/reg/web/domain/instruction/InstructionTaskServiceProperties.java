/* ==================================================================
 * InstructionTaskServiceProperties.java - 25/12/2026 11:25:30 am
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

package net.solarnetwork.central.reg.web.domain.instruction;

import java.util.List;
import java.util.Map;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * The service properties of an instruction task.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "InstructionTaskServiceProperties",
		description = "What to put in the instructions of a task.")
@JsonPropertyOrder({ "instruction", "expressions", "settings", "secrets" })
public interface InstructionTaskServiceProperties {

	/**
	 * Get the instruction template.
	 *
	 * @return the value
	 */
	@Schema(description = """
			A template to make each instruction from. It is needed to execute the task, but can be an
			empty object.""")
	InstructionTaskTemplate getInstruction();

	/**
	 * Get the expressions.
	 *
	 * @return the value
	 */
	@Schema(description = """
			Expressions to evaluate each time the task is executed, to set parameters that are not always
			the same. They are evaluated in order. An expression can refer to a parameter of the template,
			or the result of an expression before it, as `#name` or as `parameters['/switch/1']`.

			Functions such as these can be used as well:

			 * `now()` for the date and time at the node, as in `now().hour < 12`, `today()` for the date
			   at the node, and `nowTz()` for the date and time with the time zone of the node. All date
			   functions use the time zone of the node, unless another one is given, as in `now('UTC')`.
			 * `nodeMetadata(path)`, `userMetadata(path)`, and `sourceMetadata(sourceId, path)` for a
			   metadata value.
			 * `secret(key)` for the value of a user secret with the topic `instr`.
			 * `httpGet(url, parameters, headers)` to make an HTTP request. The `data` of its result is the
			   JSON object of the response, as in `httpGet('https://example.com/weather').data.sky`.""")
	List<InstructionTaskExpression> getExpressions();

	/**
	 * Get the settings.
	 *
	 * @return the value
	 */
	@Schema(description = """
			Settings for the HTTP requests of `httpGet()`. They are saved as given, and included in
			responses: use `secrets` for a value to keep private.

			To use OAuth client credentials, provide `oauthTokenUrl`, `oauthClientId`, and
			`oauthClientSecret`. To use the OAuth password grant instead, provide `username` and `password`
			as well. `oauthClientId` is required for both. `oauthAuthenticationMethod` is how to give the
			client ID and secret to the OAuth server: `ClientSecretBasic` for HTTP Basic authentication (the
			default), `ClientSecretForm` for form parameters, or `None` for the client ID alone, as a form
			parameter.

			The OAuth access token is saved, and used each time the task is executed until it expires. It is
			deleted when the service properties of the task are changed, but not when only the value of a
			user secret is changed.""")
	Map<String, Object> getSettings();

	/**
	 * Get the secret settings.
	 *
	 * @return the value
	 */
	@Schema(description = """
			Settings to take from user secrets with the topic `instr`, by the name of the secret, for
			example `{"oauthClientSecret": "weather"}`. Only the names are saved with the task and included
			in responses. A setting given here is used instead of the same one in `settings`, even if there
			is no secret with that name. If a secret cannot be decrypted, executing the task fails.

			`oauthTokenUrl` must be in `settings`.""")
	Map<String, String> getSecrets();

}
