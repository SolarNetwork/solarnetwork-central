/* ==================================================================
 * ConfigurationController.java - 2/10/2017 10:10:39 AM
 * 
 * Copyright 2017 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.query.web.api;

import static net.solarnetwork.central.web.SwaggerUtils.ACCESS_EXTENSION;
import static net.solarnetwork.central.web.SwaggerUtils.PUBLIC_PATH_SEGMENT;
import static net.solarnetwork.domain.Result.success;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;
import io.swagger.v3.oas.annotations.ExternalDocumentation;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.extensions.Extension;
import io.swagger.v3.oas.annotations.extensions.ExtensionProperty;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import net.solarnetwork.central.biz.AppConfigurationBiz;
import net.solarnetwork.central.domain.AppConfiguration;
import net.solarnetwork.central.query.web.domain.AppConfigurationResultResponse;
import net.solarnetwork.central.query.web.domain.QueryApiDocs;
import net.solarnetwork.central.query.web.domain.QueryApiExamples;
import net.solarnetwork.central.web.GlobalExceptionRestController;
import net.solarnetwork.domain.Result;

/**
 * REST controller for configuration API.
 * 
 * @author matt
 * @version 1.2
 */
@RestController("v1ConfigurationController")
@RequestMapping(value = { "/api/v1/pub/config", "/api/v1/sec/config" })
@Tag(name = "config", description = "Methods to discover application settings, such as service URLs.")
@GlobalExceptionRestController
public class ConfigurationController {

	private final AppConfigurationBiz appConfigurationBiz;

	/**
	 * Constructor.
	 * 
	 * @param appConfigurationBiz
	 *        the service to use
	 */
	@Autowired
	public ConfigurationController(AppConfigurationBiz appConfigurationBiz) {
		super();
		this.appConfigurationBiz = appConfigurationBiz;
	}

	/**
	 * Get the application configuration.
	 * 
	 * @return the app configuration response
	 */
	// @formatter:off
	@Operation(operationId = "getAppConfiguration",
			extensions = @Extension(properties = @ExtensionProperty(
					name = ACCESS_EXTENSION, value = PUBLIC_PATH_SEGMENT)),
			summary = "View the application configuration",
			description = """
					Get the application configuration, including the URLs of related SolarNetwork
					services. It does not need authentication, so the `/pub` path is the usual one.""",
			externalDocs = @ExternalDocumentation(description = "Application configuration",
					url = QueryApiDocs.QUERY_API_URL + "#application-configuration"))
	@ApiResponse(responseCode = "200", description = "The application configuration.",
			content = @Content(schema = @Schema(implementation = AppConfigurationResultResponse.class),
					examples = @ExampleObject(name = "config",
							summary = "Application configuration",
							value = QueryApiExamples.APP_CONFIGURATION)))
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = "", method = RequestMethod.GET)
	public Result<AppConfiguration> getAppConfiguration() {
		return success(appConfigurationBiz.getAppConfiguration());
	}

}
