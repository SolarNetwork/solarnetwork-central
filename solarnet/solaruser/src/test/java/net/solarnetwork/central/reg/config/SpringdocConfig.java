/* ==================================================================
 * SpringdocConfig.java - 18/12/2026 7:45:00 am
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

package net.solarnetwork.central.reg.config;

import static java.util.stream.Collectors.toMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springdoc.core.filters.GlobalOpenApiMethodFilter;
import org.springdoc.core.utils.SpringDocUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import io.swagger.v3.oas.models.ExternalDocumentation;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Paths;
import io.swagger.v3.oas.models.info.Info;
import net.solarnetwork.central.reg.web.api.v1.AuthenticationController;
import net.solarnetwork.central.reg.web.api.v1.ConfigurationController;
import net.solarnetwork.central.reg.web.api.v1.UserAuthTokenController;
import net.solarnetwork.central.reg.web.api.v1.UserFluxSettingsController;
import net.solarnetwork.central.reg.web.api.v1.UserSecretsController;
import net.solarnetwork.central.reg.web.domain.UserApiDocs;
import net.solarnetwork.central.reg.web.domain.flux.FluxAggregatePublishSettingsResponse;
import net.solarnetwork.central.reg.web.domain.flux.FluxDefaultAggregatePublishSettingsResponse;
import net.solarnetwork.central.reg.web.domain.secret.UserKeyPairResponse;
import net.solarnetwork.central.reg.web.domain.secret.UserSecretResponse;
import net.solarnetwork.central.reg.web.domain.token.GeneratedSecurityTokenResponse;
import net.solarnetwork.central.reg.web.domain.token.SecurityPolicyResponse;
import net.solarnetwork.central.reg.web.domain.token.SecurityTokenResponse;
import net.solarnetwork.central.user.datum.flux.domain.UserFluxAggregatePublishConfiguration;
import net.solarnetwork.central.user.datum.flux.domain.UserFluxDefaultAggregatePublishConfiguration;
import net.solarnetwork.central.user.domain.GeneratedUserAuthToken;
import net.solarnetwork.central.user.domain.UserAuthToken;
import net.solarnetwork.central.user.domain.UserKeyPair;
import net.solarnetwork.central.user.domain.UserSecret;
import net.solarnetwork.central.web.SwaggerUtils;
import net.solarnetwork.central.web.support.IterableModelConverter;
import net.solarnetwork.dao.FilterResults;
import net.solarnetwork.domain.SecurityPolicy;

/**
 * Configuration for Springdoc OpenAPI v3 generation.
 *
 * <p>
 * Springdoc runs in the tests only, where it generates the OpenAPI document at
 * {@code /api-docs/generated} (set in the tests'
 * {@code config/application.yml}), from the API paths only: the {@code /api/**}
 * paths, not the paths of the browser UI. {@code WebConfig_OpenApiDocsTests}
 * keeps the copy the app serves,
 * {@code src/main/resources/openapi/api-docs.json}, the same as that document.
 * </p>
 *
 * <p>
 * The document includes only the controllers in
 * {@link #DOCUMENTED_CONTROLLERS}, so it grows a controller at a time as each
 * one's documentation is reviewed.
 * </p>
 *
 * @author matt
 * @version 1.0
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
	 */
	public static final List<String> RESPONSE_MEDIA_TYPES = List.of(MediaType.APPLICATION_JSON_VALUE,
			MediaType.APPLICATION_CBOR_VALUE, MediaType.TEXT_XML_VALUE);

	/**
	 * The path of the API methods, under the context path.
	 *
	 * <p>
	 * The methods are under the {@code sec} and {@code pub} paths below it.
	 * </p>
	 */
	public static final String API_BASE_PATH = "/api/v1";

	/**
	 * The controllers whose API methods are documented.
	 *
	 * <p>
	 * Each controller is added once its documentation has been reviewed. The
	 * methods of other controllers are left out of the document.
	 * </p>
	 */
	public static final Set<Class<?>> DOCUMENTED_CONTROLLERS = Set.of(AuthenticationController.class,
			ConfigurationController.class, UserAuthTokenController.class,
			UserFluxSettingsController.class, UserSecretsController.class);

	/**
	 * The domain types documented by API-only types, as a mapping of domain
	 * type to API type.
	 *
	 * <p>
	 * Each domain type is documented as its API type wherever it appears: as a
	 * request body, as response data, or in a list or page of results.
	 * </p>
	 */
	// @formatter:off
	public static final Map<Class<?>, Class<?>> API_TYPES = Map.of(
			UserAuthToken.class, SecurityTokenResponse.class,
			GeneratedUserAuthToken.class, GeneratedSecurityTokenResponse.class,
			SecurityPolicy.class, SecurityPolicyResponse.class,
			UserKeyPair.class, UserKeyPairResponse.class,
			UserSecret.class, UserSecretResponse.class,
			UserFluxDefaultAggregatePublishConfiguration.class,
				FluxDefaultAggregatePublishSettingsResponse.class,
			UserFluxAggregatePublishConfiguration.class, FluxAggregatePublishSettingsResponse.class);
	// @formatter:on

	static {
		API_TYPES.forEach((domain, api) -> SpringDocUtils.getConfig().replaceWithClass(domain, api));
	}

	@Bean
	public OpenAPI customOpenAPI(@Value("${app.meta.api-version}") String appApiVersion) {
		// @formatter:off
	    return new OpenAPI()
	        .info(new Info()
	            .title("SolarUser Application")
	            .description(UserApiDocs.API_DESCRIPTION)
	            .version(appApiVersion)
	            .termsOfService("https://solarnetwork.net/legal.html"))
	        .externalDocs(new ExternalDocumentation()
	            .description("SolarUser API")
	            .url(UserApiDocs.USER_API_URL));
	    // @formatter:on
	}

	/**
	 * Include only the methods of the {@link #DOCUMENTED_CONTROLLERS}.
	 *
	 * @return the filter
	 */
	@Bean
	public GlobalOpenApiMethodFilter documentedControllersMethodFilter() {
		return (method) -> DOCUMENTED_CONTROLLERS.contains(method.getDeclaringClass());
	}

	/**
	 * Resolve {@code Iterable} types, such as the results of
	 * {@link FilterResults}, as arrays of their item type.
	 *
	 * <p>
	 * Springdoc registers {@code ModelConverter} beans with swagger-core.
	 * </p>
	 *
	 * @return the converter
	 */
	@Bean
	public IterableModelConverter iterableModelConverter() {
		return new IterableModelConverter();
	}

	/**
	 * Customize the paths, parameters, responses and security of the document,
	 * for use by clients such as API explorer sites.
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
	 * <li>rename the generic envelope schemas, such as
	 * {@code ResultFilterResultsUserAuthTokenString}, after the type of their
	 * data, such as {@code UserAuthTokenPagedListResult}</li>
	 * <li>sort the tags and paths</li>
	 * </ol>
	 *
	 * @param contextPath
	 *        the servlet context path, which becomes the start of the
	 *        document's relative server URL
	 * @return the customizer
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
			SwaggerUtils.renameEnvelopeSchemas(api);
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
