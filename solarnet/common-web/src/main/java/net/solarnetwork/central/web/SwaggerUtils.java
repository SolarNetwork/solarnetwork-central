/* ==================================================================
 * SwaggerUtils.java - 31/01/2025 11:18:55 am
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

package net.solarnetwork.central.web;

import static net.solarnetwork.util.StringUtils.compareComponentsIgnoreCase;
import static org.apache.commons.lang3.StringUtils.splitByCharacterTypeCamelCase;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import io.github.classgraph.ClassGraph;
import io.github.classgraph.ClassInfo;
import io.github.classgraph.ClassInfoList;
import io.github.classgraph.ScanResult;
import io.swagger.v3.core.converter.AnnotatedType;
import io.swagger.v3.core.converter.ModelConverters;
import io.swagger.v3.core.converter.ResolvedSchema;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.Paths;
import io.swagger.v3.oas.models.media.ArraySchema;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.tags.Tag;
import net.solarnetwork.dao.FilterResults;

/**
 * Swagger documentation utilities.
 *
 * <p>
 * When using Springdoc, the sorters provided here can be used like this:
 * </p>
 *
 * <pre>{@code
 *
 * @Bean
 * public OpenApiCustomizer sortTagsAndPaths() {
 * 	return (api) -> {
 * 		if ( api.getTags() != null ) {
 * 			api.setTags(api.getTags().stream().sorted(new SwaggerUtils.ApiTagSorter()).toList());
 * 		}
 * 		if ( api.getPaths() != null ) {
 * 			api.setPaths(api.getPaths().entrySet().stream().sorted(new SwaggerUtils.PathsSorter())
 * 					.collect(toMap(e -> e.getKey(), e -> e.getValue(), (l, r) -> l, Paths::new)));
 * 		}
 * 	};
 * }
 *
 * }</pre>
 *
 * @author matt
 * @version 1.4
 */
public class SwaggerUtils {

	/**
	 * The name of the SolarNetwork security token security scheme.
	 *
	 * @since 1.4
	 */
	public static final String TOKEN_SECURITY_SCHEME_NAME = "SolarNetworkToken";

	/**
	 * The HTTP authentication scheme of the SolarNetwork security token
	 * security scheme.
	 *
	 * @since 1.4
	 */
	public static final String TOKEN_SECURITY_HTTP_SCHEME = "SNWS2";

	/**
	 * The description of the SolarNetwork security token security scheme, in
	 * Markdown.
	 *
	 * @since 1.4
	 */
	public static final String TOKEN_SECURITY_SCHEME_DESCRIPTION = """
			Methods under a `/sec/` path must be signed with a SolarNetwork security token, \
			using either the \
			[SNWS2](https://github.com/SolarNetwork/solarnetwork/wiki/SolarNet-API-authentication-scheme-V2) \
			scheme in the `Authorization` header, or \
			[HTTP Message Signatures (RFC 9421)](https://github.com/SolarNetwork/solarnetwork/wiki/SolarNet-API-authentication-scheme-Message-Signatures) \
			in the `Signature-Input` and `Signature` headers. Both schemes accept the same token.""";

	/**
	 * The path segment that marks a path as requiring authentication.
	 *
	 * @since 1.4
	 */
	public static final String SECURE_PATH_SEGMENT = "sec";

	private static final Logger log = LoggerFactory.getLogger(SwaggerUtils.class);

	/**
	 * Sort API tags by name.
	 *
	 * <p>
	 * Names are split on the {@code -} character, and each component compared
	 * in order.
	 * </p>
	 */
	public static class ApiTagSorter implements Comparator<Tag> {

		@Override
		public int compare(Tag a, Tag b) {
			return compareComponentsIgnoreCase(a.getName(), b.getName(), "-");
		}

	}

	/**
	 * Sort API paths by name.
	 *
	 * <p>
	 * Paths are split on the {@code /} character, and each component compared
	 * in order, with shorter paths coming before longer paths.
	 * </p>
	 *
	 * @since 1.2
	 */
	public static class PathsSorter implements Comparator<Entry<String, PathItem>> {

		@Override
		public int compare(Entry<String, PathItem> a, Entry<String, PathItem> b) {
			return compareComponentsIgnoreCase(a.getKey(), b.getKey(), "/");
		}

	}

	/**
	 * Test if a path requires authentication.
	 *
	 * @param path
	 *        the path to test, for example {@code /api/v1/sec/nodes}
	 * @return {@code true} if {@code path} has a {@link #SECURE_PATH_SEGMENT}
	 *         path segment
	 * @since 1.4
	 */
	public static boolean isSecurePath(String path) {
		return ('/' + path + '/').contains('/' + SECURE_PATH_SEGMENT + '/');
	}

	/**
	 * Declare the SolarNetwork security token security scheme, and require it
	 * on every operation of a secure path.
	 *
	 * <p>
	 * The scheme is declared as an HTTP authentication scheme named
	 * {@link #TOKEN_SECURITY_SCHEME_NAME}, using the
	 * {@link #TOKEN_SECURITY_HTTP_SCHEME} scheme. Its description says that
	 * requests may instead be signed with RFC 9421 HTTP Message Signatures,
	 * using the same token, as OpenAPI has no security scheme type for those.
	 * </p>
	 *
	 * <p>
	 * A security requirement for the scheme is added to every operation of a
	 * path for which {@link #isSecurePath(String)} returns {@code true}.
	 * Operations that already require the scheme are left as they are, so this
	 * method can be applied more than once.
	 * </p>
	 *
	 * @param api
	 *        the API to update
	 * @since 1.4
	 */
	public static void addTokenSecurity(OpenAPI api) {
		Components components = api.getComponents();
		if ( components == null ) {
			components = new Components();
			api.setComponents(components);
		}
		// @formatter:off
		components.addSecuritySchemes(TOKEN_SECURITY_SCHEME_NAME, new SecurityScheme()
				.type(SecurityScheme.Type.HTTP)
				.scheme(TOKEN_SECURITY_HTTP_SCHEME)
				.description(TOKEN_SECURITY_SCHEME_DESCRIPTION));
		// @formatter:on

		final Paths paths = api.getPaths();
		if ( paths == null ) {
			return;
		}
		for ( Entry<String, PathItem> e : paths.entrySet() ) {
			if ( !isSecurePath(e.getKey()) ) {
				continue;
			}
			for ( Operation op : e.getValue().readOperations() ) {
				List<SecurityRequirement> reqs = op.getSecurity();
				if ( reqs == null
						|| reqs.stream().noneMatch(r -> r.containsKey(TOKEN_SECURITY_SCHEME_NAME)) ) {
					op.addSecurityItem(new SecurityRequirement().addList(TOKEN_SECURITY_SCHEME_NAME));
				}
			}
		}
	}

	@SuppressWarnings({ "rawtypes", "unchecked" })
	public static void fixupFilterResultsSchemas(OpenAPI api) {
		Map<String, Schema> schemas = api.getComponents().getSchemas();
		ScanResult cpScanResult = null;
		ClassInfoList cpInfoList = null;
		try {
			// we might mutate the schemas map, so iterate over array copy of current names
			for ( String schemaName : schemas.keySet().toArray(String[]::new) ) {
				Schema s = schemas.get(schemaName);
				if ( s == null || !s.getName().startsWith(FilterResults.class.getSimpleName()) ) {
					continue;
				}
				Object resProp = s.getProperties().get("results");
				if ( resProp instanceof Schema ) {
					// The schema name will be along the lines of FilterResultsMyType, but for types that are
					// themselves generic then FilterResultsMyTypeGeneric. We take the part of the name after
					// FilterResults and split that by CamelCase into potential component schema names,
					// starting with the full name and dropping the last CamelCase component until we find a
					// match. For example FilterResultsUserEntityLong would look for UserEntityLong,
					// UserEntity, and User.
					boolean fixed = false;
					String[] nameComponents = splitByCharacterTypeCamelCase(s.getName().substring(13));
					for ( int i = nameComponents.length; i > 0; i-- ) {
						String targetSchemaName = StringUtils.join(nameComponents, "", 0, i);
						if ( !schemas.containsKey(targetSchemaName) ) {
							continue;
						}
						log.info(
								"Fixing FilterResults component schema {} results property as array of {}",
								s.getName(), targetSchemaName);
						ArraySchema targetArraySchema = new ArraySchema();
						Schema targetArrayItemSchema = new Schema();
						targetArrayItemSchema.set$ref("#/components/schemas/" + targetSchemaName);
						targetArraySchema.items(targetArrayItemSchema);
						s.getProperties().put("results", targetArraySchema);
						fixed = true;
						break;
					}
					if ( !fixed ) {
						// search classpath for class with simple name that matches schema name,
						// and dynamically add that schema if one is found, and then associate
						// the schema with the FilterResults
						for ( int i = nameComponents.length; i > 0; i-- ) {
							String targetSchemaName = StringUtils.join(nameComponents, "", 0, i);
							if ( cpInfoList == null ) {
								cpScanResult = new ClassGraph().enableClassInfo()
										.acceptPackages("net.solarnetwork").scan();
								cpInfoList = cpScanResult.getAllClasses();
							}
							ClassInfo classInfo = cpInfoList.stream()
									.filter(c -> targetSchemaName.equals(c.getSimpleName())).findAny()
									.orElse(null);
							if ( classInfo != null ) {
								// create schema for target
								ResolvedSchema resolvedSchema = ModelConverters.getInstance()
										.resolveAsResolvedSchema(
												new AnnotatedType(classInfo.loadClass()));
								api.schema(targetSchemaName, resolvedSchema.schema);
								log.info(
										"Fixing FilterResults component schema {} results property as array of {}",
										s.getName(), targetSchemaName);
								ArraySchema targetArraySchema = new ArraySchema();
								Schema targetArrayItemSchema = new Schema();
								targetArrayItemSchema
										.set$ref("#/components/schemas/" + targetSchemaName);
								targetArraySchema.items(targetArrayItemSchema);
								s.getProperties().put("results", targetArraySchema);
								fixed = true;
								break;
							}
						}
					}
				}
			}
		} finally {
			if ( cpScanResult != null ) {
				cpScanResult.close();
			}
		}
	}

}
