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
import io.swagger.v3.oas.models.ExternalDocumentation;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Paths;
import io.swagger.v3.oas.models.info.Info;
import net.solarnetwork.central.query.web.domain.QueryApiDocs;
import net.solarnetwork.central.web.SwaggerUtils;
import net.solarnetwork.dao.FilterResults;

/**
 * Configuration for Springdoc OpenAPI v3 generation.
 *
 * <p>
 * Springdoc runs in the tests only, where it generates the OpenAPI document at
 * {@code /api-docs/generated} (set in the tests'
 * {@code config/application.yml}). {@code WebConfig_OpenApiDocsTests} keeps the
 * copy the app serves, {@code src/main/resources/openapi/api-docs.json}, the
 * same as that document.
 * </p>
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
	 * Methods that support a different set declare their own. CSV is left out,
	 * because only some methods give readable CSV: those add it with the
	 * {@link SwaggerUtils#RESPONSE_MEDIA_TYPES_EXTENSION} extension.
	 * </p>
	 *
	 * @since 1.2
	 */
	public static final List<String> RESPONSE_MEDIA_TYPES = List.of(MediaType.APPLICATION_JSON_VALUE,
			MediaType.APPLICATION_CBOR_VALUE, MediaType.TEXT_XML_VALUE);

	/**
	 * The path of the API methods, under the context path.
	 *
	 * <p>
	 * The methods are under the {@code sec} and {@code pub} paths below it.
	 * </p>
	 *
	 * @since 1.2
	 */
	public static final String API_BASE_PATH = "/api/v1";

	@Bean
	public OpenAPI customOpenAPI(@Value("${app.meta.api-version}") String appApiVersion) {
		// @formatter:off
	    return new OpenAPI()
	        .info(new Info()
	            .title("SolarQuery Application")
	            .description(QueryApiDocs.API_DESCRIPTION)
	            .version(appApiVersion)
	            .termsOfService("https://solarnetwork.net/legal.html"))
	        .externalDocs(new ExternalDocumentation()
	            .description("SolarQuery API")
	            .url(QueryApiDocs.QUERY_API_URL));
	    // @formatter:on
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
	 * Customize the paths, parameters, responses and security of the document,
	 * for use by clients such as Swagger UI.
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
	 * {@link #RESPONSE_MEDIA_TYPES}, plus any an operation adds</li>
	 * <li>describe the error responses, with one error schema</li>
	 * <li>declare the SolarNetwork security token security scheme, and require
	 * it on every operation of a {@code /sec/} path</li>
	 * <li>document each pair of {@code /sec/} and {@code /pub/} paths once,
	 * under a server URL with an {@code access} variable to choose between
	 * them</li>
	 * <li>sort the tags and paths</li>
	 * </ol>
	 *
	 * @param contextPath
	 *        the servlet context path, which becomes the start of the
	 *        document's relative server URL
	 * @return the customizer
	 * @since 1.2
	 */
	@Bean
	public OpenApiCustomizer apiCustomizer(
			@Value("${server.servlet.context-path:}") String contextPath) {
		return (api) -> {
			SwaggerUtils.removeTrailingSlashPaths(api);
			SwaggerUtils.removeIgnoredHeaderParameters(api);
			SwaggerUtils.explodeObjectQueryParameters(api);
			SwaggerUtils.replaceWildcardResponseMediaTypes(api, RESPONSE_MEDIA_TYPES);
			SwaggerUtils.describeErrorResponses(api);
			SwaggerUtils.addTokenSecurity(api);
			SwaggerUtils.mergeAccessPaths(api, contextPath, API_BASE_PATH);
			sortTagsAndPaths(api);
		};
	}

	private static void sortTagsAndPaths(OpenAPI api) {
		if ( api.getTags() != null ) {
			api.setTags(api.getTags().stream().sorted(new SwaggerUtils.ApiTagSorter()).toList());
		}
		if ( api.getPaths() != null ) {
			api.setPaths(api.getPaths().entrySet().stream().sorted(new SwaggerUtils.PathsSorter())
					.collect(toMap(e -> e.getKey(), e -> e.getValue(), (l, _) -> l, Paths::new)));
		}
	}

}
