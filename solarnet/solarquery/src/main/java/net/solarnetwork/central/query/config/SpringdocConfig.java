/* ==================================================================
 * SpringdocConfig.java - 31/01/2025 11:05:18 am
 * 
 * Copyright 2025 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.query.config;

import static java.util.stream.Collectors.toMap;
import java.util.List;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Paths;
import io.swagger.v3.oas.models.info.Info;
import net.solarnetwork.central.web.SwaggerUtils;
import net.solarnetwork.dao.FilterResults;

/**
 * Configuration for Springdoc OpenAPI v3 generation.
 * 
 * @author matt
 * @version 1.2
 */
@Configuration
public class SpringdocConfig {

	/**
	 * The media types the API methods can respond with, in order of preference.
	 *
	 * <p>
	 * Methods that support a different set declare their own.
	 * </p>
	 *
	 * @since 1.2
	 */
	public static final List<String> RESPONSE_MEDIA_TYPES = List.of(MediaType.APPLICATION_JSON_VALUE,
			MediaType.APPLICATION_CBOR_VALUE, MediaType.TEXT_XML_VALUE, "text/csv");

	@Bean
	public OpenAPI customOpenAPI(@Value("${app.meta.api-version}") String appApiVersion) {
		// @formatter:off
	    return new OpenAPI()
	        .info(new Info()
	            .title("SolarQuery Application")
	            .version(appApiVersion)
	            .termsOfService("https://solarnetwork.net/legal.html"));
	    // @formatter:on
	}

	@Bean
	public OpenApiCustomizer sortTagsAndPaths() {
		return (api) -> {
			if ( api.getTags() != null ) {
				api.setTags(api.getTags().stream().sorted(new SwaggerUtils.ApiTagSorter()).toList());
			}
			if ( api.getPaths() != null ) {
				api.setPaths(api.getPaths().entrySet().stream().sorted(new SwaggerUtils.PathsSorter())
						.collect(toMap(e -> e.getKey(), e -> e.getValue(), (l, _) -> l, Paths::new)));
			}

		};
	}

	/**
	 * Customize OpenAPI {@link FilterResults} component {@code results}
	 * properties into array schemas of the appropriate item type.
	 * 
	 * @return the customizer
	 */
	@Bean
	public OpenApiCustomizer filterResultsComponentCustomizer() {
		return (api) -> {
			SwaggerUtils.fixupFilterResultsSchemas(api);
		};
	}

	/**
	 * Declare the SolarNetwork security token security scheme, and require it
	 * on every operation of a {@code /sec/} path.
	 *
	 * @return the customizer
	 * @since 1.2
	 */
	@Bean
	public OpenApiCustomizer tokenSecurityCustomizer() {
		return SwaggerUtils::addTokenSecurity;
	}

	/**
	 * Adapt parameters, paths, and response media types for use by clients such
	 * as Swagger UI.
	 *
	 * <p>
	 * The steps run in a fixed order, as Springdoc does not order customizers:
	 * </p>
	 *
	 * <ol>
	 * <li>remove the trailing-slash copies of paths</li>
	 * <li>remove header parameters like {@code Accept} that clients cannot
	 * use</li>
	 * <li>explode object query parameters, like {@code criteria}, into one
	 * parameter per property</li>
	 * <li>replace wildcard response media types with
	 * {@link #RESPONSE_MEDIA_TYPES}</li>
	 * </ol>
	 *
	 * @return the customizer
	 * @since 1.2
	 */
	@Bean
	public OpenApiCustomizer clientCompatibilityCustomizer() {
		return (api) -> {
			SwaggerUtils.removeTrailingSlashPaths(api);
			SwaggerUtils.removeIgnoredHeaderParameters(api);
			SwaggerUtils.explodeObjectQueryParameters(api);
			SwaggerUtils.replaceWildcardResponseMediaTypes(api, RESPONSE_MEDIA_TYPES);
		};
	}

}
