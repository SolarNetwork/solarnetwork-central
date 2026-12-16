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
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Set;
import org.apache.commons.lang3.StringUtils;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.fasterxml.jackson.databind.JsonNode;
import io.github.classgraph.ClassGraph;
import io.github.classgraph.ClassInfo;
import io.github.classgraph.ClassInfoList;
import io.github.classgraph.ScanResult;
import io.swagger.v3.core.converter.AnnotatedType;
import io.swagger.v3.core.converter.ModelConverters;
import io.swagger.v3.core.converter.ResolvedSchema;
import io.swagger.v3.core.util.AnnotationsUtils;
import io.swagger.v3.core.util.Json31;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.Paths;
import io.swagger.v3.oas.models.SpecVersion;
import io.swagger.v3.oas.models.media.ArraySchema;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.parameters.Parameter;
import io.swagger.v3.oas.models.responses.ApiResponse;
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

	/**
	 * The names of header parameters that
	 * {@link #removeIgnoredHeaderParameters(OpenAPI)} removes, in lower case.
	 *
	 * <p>
	 * OpenAPI says a header parameter named {@code Accept},
	 * {@code Content-Type} or {@code Authorization} is ignored, as other parts
	 * of the document describe those. Browsers do not let scripts set
	 * {@code Accept-Encoding}, so a parameter for it cannot be used either.
	 * </p>
	 *
	 * @since 1.4
	 */
	public static final Set<String> IGNORED_HEADER_PARAMETER_NAMES = Set.of("accept", "accept-encoding",
			"authorization", "content-type");

	/**
	 * The wildcard media type that
	 * {@link #replaceWildcardResponseMediaTypes(OpenAPI, List)} replaces.
	 *
	 * @since 1.4
	 */
	public static final String WILDCARD_MEDIA_TYPE = "*/*";

	/** The prefix of a component schema reference. */
	private static final String SCHEMA_REF_PREFIX = "#/components/schemas/";

	/** The deepest nesting of object properties to explode. */
	private static final int MAX_EXPLODE_DEPTH = 4;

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

	/**
	 * Remove paths that differ from another path only by a trailing slash.
	 *
	 * <p>
	 * Handlers often map both {@code /foo} and {@code /foo/} to the same
	 * method, which would otherwise document every such operation twice. The
	 * root path {@code /} is never removed.
	 * </p>
	 *
	 * @param api
	 *        the API to update
	 * @since 1.4
	 */
	public static void removeTrailingSlashPaths(OpenAPI api) {
		final Paths paths = api.getPaths();
		if ( paths == null ) {
			return;
		}
		paths.keySet().removeIf(path -> path.length() > 1 && path.endsWith("/")
				&& paths.containsKey(path.substring(0, path.length() - 1)));
	}

	/**
	 * Remove header parameters whose names are in
	 * {@link #IGNORED_HEADER_PARAMETER_NAMES}.
	 *
	 * <p>
	 * Handler arguments such as {@code @RequestHeader("Accept") String accept}
	 * would otherwise be documented as header parameters that no client can
	 * use. Names are compared case-insensitively, and both path and operation
	 * parameters are checked.
	 * </p>
	 *
	 * @param api
	 *        the API to update
	 * @since 1.4
	 */
	public static void removeIgnoredHeaderParameters(OpenAPI api) {
		final Paths paths = api.getPaths();
		if ( paths == null ) {
			return;
		}
		for ( PathItem pathItem : paths.values() ) {
			pathItem.setParameters(withoutIgnoredHeaders(pathItem.getParameters()));
			for ( Operation op : pathItem.readOperations() ) {
				op.setParameters(withoutIgnoredHeaders(op.getParameters()));
			}
		}
	}

	private static @Nullable List<Parameter> withoutIgnoredHeaders(@Nullable List<Parameter> params) {
		if ( params == null ) {
			return null;
		}
		params.removeIf(p -> "header".equalsIgnoreCase(p.getIn()) && p.getName() != null
				&& IGNORED_HEADER_PARAMETER_NAMES.contains(p.getName().toLowerCase(Locale.ROOT)));
		return (params.isEmpty() ? null : params);
	}

	/**
	 * Replace the {@link #WILDCARD_MEDIA_TYPE} content of every response with
	 * specific media types.
	 *
	 * <p>
	 * Each media type gets the wildcard's schema and examples. Media types that
	 * a response already declares are left as they are, so an operation can
	 * declare its own. A response without wildcard content is not changed.
	 * </p>
	 *
	 * <p>
	 * Clients such as Swagger UI send an {@code Accept} header from the
	 * response media types, and offer a choice only when there are several, so
	 * this lets them request a specific format. The first media type is the
	 * usual default.
	 * </p>
	 *
	 * @param api
	 *        the API to update
	 * @param mediaTypes
	 *        the media types to declare, in order
	 * @since 1.4
	 */
	public static void replaceWildcardResponseMediaTypes(OpenAPI api, List<String> mediaTypes) {
		final Paths paths = api.getPaths();
		if ( paths == null ) {
			return;
		}
		for ( PathItem pathItem : paths.values() ) {
			for ( Operation op : pathItem.readOperations() ) {
				if ( op.getResponses() == null ) {
					continue;
				}
				for ( ApiResponse response : op.getResponses().values() ) {
					response.setContent(withoutWildcard(response.getContent(), mediaTypes));
				}
			}
		}
	}

	private static @Nullable Content withoutWildcard(@Nullable Content content,
			List<String> mediaTypes) {
		if ( content == null || !content.containsKey(WILDCARD_MEDIA_TYPE) ) {
			return content;
		}
		final Content result = new Content();
		for ( Entry<String, MediaType> e : content.entrySet() ) {
			if ( !WILDCARD_MEDIA_TYPE.equals(e.getKey()) ) {
				result.addMediaType(e.getKey(), e.getValue());
				continue;
			}
			final MediaType any = e.getValue();
			for ( String type : mediaTypes ) {
				if ( content.containsKey(type) || result.containsKey(type) ) {
					continue;
				}
				// @formatter:off
				MediaType mt = new MediaType()
						.schema(any.getSchema())
						.examples(any.getExamples())
						.encoding(any.getEncoding())
						.extensions(any.getExtensions());
				// @formatter:on
				if ( any.getExampleSetFlag() ) {
					mt.setExample(any.getExample());
				}
				result.addMediaType(type, mt);
			}
		}
		return result;
	}

	/**
	 * Replace each object query parameter with one query parameter per property
	 * of the object.
	 *
	 * <p>
	 * A query parameter is exploded when its style is {@code form} (the
	 * default), its {@code explode} flag is {@code true} (the default), and its
	 * schema is an object with properties, or a reference to one. OpenAPI
	 * already defines such a parameter as one query parameter per property, so
	 * the document means the same afterwards. Clients such as Swagger UI then
	 * offer one field per property instead of one JSON text field, and do not
	 * send nested arrays as JSON text.
	 * </p>
	 *
	 * <p>
	 * Each new parameter is named after its property, and gets the property's
	 * description, schema, and {@code deprecated} flag. It is required only if
	 * the object schema lists the property as required. Array properties get
	 * the {@code form} style with {@code explode}, so each value is its own
	 * parameter. Object properties are exploded in turn, with dotted names like
	 * {@code location.country}. Properties that cannot be expressed as query
	 * parameters, which are maps and arrays of objects, are left out. A
	 * property with the same name as a parameter of the operation that is not
	 * exploded is left out too, so the explicit parameter wins, as is a
	 * property whose name an earlier exploded property already took.
	 * </p>
	 *
	 * <p>
	 * Component schemas that were exploded, and the schemas they refer to, are
	 * then removed if nothing else in the document refers to them.
	 * </p>
	 *
	 * @param api
	 *        the API to update
	 * @since 1.4
	 */
	@SuppressWarnings("rawtypes")
	public static void explodeObjectQueryParameters(OpenAPI api) {
		final Paths paths = api.getPaths();
		if ( paths == null ) {
			return;
		}
		final Map<String, Schema> schemas = (api.getComponents() != null
				&& api.getComponents().getSchemas() != null ? api.getComponents().getSchemas()
						: Map.of());
		final boolean openapi31 = (api.getSpecVersion() == SpecVersion.V31);
		final Set<String> explodedSchemaNames = new HashSet<>();
		for ( PathItem pathItem : paths.values() ) {
			pathItem.setParameters(explodeParameters(pathItem.getParameters(), schemas, openapi31,
					explodedSchemaNames));
			for ( Operation op : pathItem.readOperations() ) {
				op.setParameters(
						explodeParameters(op.getParameters(), schemas, openapi31, explodedSchemaNames));
			}
		}
		removeUnreferencedSchemas(api, explodedSchemaNames);
	}

	@SuppressWarnings("rawtypes")
	private static @Nullable List<Parameter> explodeParameters(@Nullable List<Parameter> params,
			Map<String, Schema> schemas, boolean openapi31, Set<String> explodedSchemaNames) {
		if ( params == null || params.isEmpty() ) {
			return params;
		}
		// names taken, starting with the parameters that are not exploded
		final Set<String> names = new HashSet<>(params.size() + 16);
		boolean explode = false;
		for ( Parameter p : params ) {
			if ( explodableObjectSchema(p, schemas, null) == null ) {
				if ( p.getName() != null ) {
					names.add(p.getName());
				}
			} else {
				explode = true;
			}
		}
		if ( !explode ) {
			return params;
		}
		final List<Parameter> result = new ArrayList<>(params.size() + 16);
		for ( Parameter p : params ) {
			final Schema<?> obj = explodableObjectSchema(p, schemas, explodedSchemaNames);
			if ( obj == null ) {
				result.add(p);
				continue;
			}
			addPropertyParameters(result, names, "", obj, schemas, openapi31, explodedSchemaNames, 0);
		}
		return result;
	}

	@SuppressWarnings({ "rawtypes", "unchecked" })
	private static void addPropertyParameters(List<Parameter> result, Set<String> names, String prefix,
			Schema<?> obj, Map<String, Schema> schemas, boolean openapi31,
			Set<String> explodedSchemaNames, int depth) {
		final Map<String, Schema> props = obj.getProperties();
		if ( props == null ) {
			return;
		}
		final List<String> required = obj.getRequired();
		for ( Entry<String, Schema> e : props.entrySet() ) {
			final String name = prefix + e.getKey();
			final Schema<?> prop = e.getValue();
			final Schema<?> nested = objectSchema(prop, schemas, explodedSchemaNames);
			if ( nested != null ) {
				if ( depth < MAX_EXPLODE_DEPTH ) {
					addPropertyParameters(result, names, name + '.', nested, schemas, openapi31,
							explodedSchemaNames, depth + 1);
				} else {
					log.debug("Not exploding query parameter property [{}]: nested too deeply", name);
				}
				continue;
			}
			if ( isMapOrObjectArray(prop, schemas) ) {
				log.debug("Not exploding query parameter property [{}]: not a simple value", name);
				continue;
			}
			if ( !names.add(name) ) {
				log.debug("Not exploding query parameter property [{}]: name already used", name);
				continue;
			}
			final Schema<?> paramSchema = AnnotationsUtils.clone(prop, openapi31);
			paramSchema.setDescription(null);
			// @formatter:off
			final Parameter param = new Parameter()
					.in("query")
					.name(name)
					.description(prop.getDescription())
					.schema(paramSchema);
			// @formatter:on
			if ( required != null && required.contains(e.getKey()) ) {
				param.setRequired(true);
			}
			if ( Boolean.TRUE.equals(prop.getDeprecated()) ) {
				param.setDeprecated(true);
			}
			if ( isType(prop, "array") ) {
				param.setStyle(Parameter.StyleEnum.FORM);
				param.setExplode(true);
			}
			result.add(param);
		}
	}

	/**
	 * Get the object schema of an explodable query parameter.
	 *
	 * @param p
	 *        the parameter
	 * @param schemas
	 *        the component schemas
	 * @param refNames
	 *        if provided, the name of a referenced component schema is added
	 * @return the object schema, or {@code null} if {@code p} is not an
	 *         explodable query parameter
	 */
	@SuppressWarnings("rawtypes")
	private static @Nullable Schema<?> explodableObjectSchema(Parameter p, Map<String, Schema> schemas,
			@Nullable Set<String> refNames) {
		if ( !"query".equals(p.getIn()) || p.get$ref() != null || p.getContent() != null ) {
			return null;
		}
		if ( p.getStyle() != null && p.getStyle() != Parameter.StyleEnum.FORM ) {
			return null;
		}
		if ( Boolean.FALSE.equals(p.getExplode()) ) {
			return null;
		}
		return objectSchema(p.getSchema(), schemas, refNames);
	}

	/**
	 * Resolve a schema to an object schema with properties.
	 *
	 * @param s
	 *        the schema, which may be a reference
	 * @param schemas
	 *        the component schemas
	 * @param refNames
	 *        if provided, the name of a referenced component schema is added
	 * @return the object schema, or {@code null} if {@code s} is not an object
	 *         with properties
	 */
	@SuppressWarnings("rawtypes")
	private static @Nullable Schema<?> objectSchema(@Nullable Schema<?> s, Map<String, Schema> schemas,
			@Nullable Set<String> refNames) {
		if ( s == null ) {
			return null;
		}
		if ( s.get$ref() != null ) {
			final String name = schemaRefName(s.get$ref());
			if ( name == null ) {
				return null;
			}
			final Schema<?> target = schemas.get(name);
			final Schema<?> resolved = (target != null ? objectSchema(target, schemas, refNames) : null);
			if ( resolved != null && refNames != null ) {
				refNames.add(name);
			}
			return resolved;
		}
		if ( s.getAllOf() != null && s.getAllOf().size() == 1 ) {
			return objectSchema(s.getAllOf().getFirst(), schemas, refNames);
		}
		if ( s.getProperties() == null || s.getProperties().isEmpty() ) {
			return null;
		}
		final boolean typed = (s.getType() != null || (s.getTypes() != null && !s.getTypes().isEmpty()));
		return (!typed || isType(s, "object") ? s : null);
	}

	@SuppressWarnings("rawtypes")
	private static boolean isMapOrObjectArray(Schema<?> s, Map<String, Schema> schemas) {
		Schema<?> resolved = s;
		if ( s.get$ref() != null ) {
			final String name = schemaRefName(s.get$ref());
			resolved = (name != null ? schemas.get(name) : null);
			if ( resolved == null ) {
				return false;
			}
		}
		if ( isType(resolved, "object") || resolved.getAdditionalProperties() != null ) {
			return true;
		}
		if ( isType(resolved, "array") && resolved.getItems() != null ) {
			final Schema<?> items = resolved.getItems();
			return (objectSchema(items, schemas, null) != null || isMapOrObjectArray(items, schemas));
		}
		return false;
	}

	private static boolean isType(Schema<?> s, String type) {
		return type.equals(s.getType()) || (s.getTypes() != null && s.getTypes().contains(type));
	}

	private static @Nullable String schemaRefName(@Nullable String ref) {
		return (ref != null && ref.startsWith(SCHEMA_REF_PREFIX)
				? ref.substring(SCHEMA_REF_PREFIX.length())
				: null);
	}

	/**
	 * Remove component schemas that nothing in the document refers to.
	 *
	 * <p>
	 * The candidates are the exploded schemas and every schema they refer to,
	 * directly or not. A candidate is kept when a reference to it appears
	 * anywhere other than in a candidate schema, or in a candidate schema that
	 * is itself kept.
	 * </p>
	 *
	 * @param api
	 *        the API to update
	 * @param explodedSchemaNames
	 *        the names of the component schemas that were exploded
	 */
	@SuppressWarnings("rawtypes")
	private static void removeUnreferencedSchemas(OpenAPI api, Set<String> explodedSchemaNames) {
		if ( explodedSchemaNames.isEmpty() || api.getComponents() == null
				|| api.getComponents().getSchemas() == null ) {
			return;
		}
		final Map<String, Schema> schemas = api.getComponents().getSchemas();
		final JsonNode root = Json31.mapper().valueToTree(api);
		final JsonNode schemaNodes = root.path("components").path("schemas");

		// the schemas the candidates refer to may be removed too
		final Set<String> candidates = new HashSet<>(explodedSchemaNames);
		final List<String> toScan = new ArrayList<>(candidates);
		while ( !toScan.isEmpty() ) {
			final Set<String> found = new HashSet<>();
			collectSchemaRefs(schemaNodes.path(toScan.removeLast()), found);
			for ( String name : found ) {
				if ( candidates.add(name) ) {
					toScan.add(name);
				}
			}
		}

		// collect references from everywhere except the candidate schemas
		final Set<String> refs = new HashSet<>();
		for ( Entry<String, JsonNode> e : root.properties() ) {
			if ( !"components".equals(e.getKey()) ) {
				collectSchemaRefs(e.getValue(), refs);
			}
		}
		for ( Entry<String, JsonNode> e : root.path("components").properties() ) {
			if ( "schemas".equals(e.getKey()) ) {
				for ( Entry<String, JsonNode> s : e.getValue().properties() ) {
					if ( !candidates.contains(s.getKey()) ) {
						collectSchemaRefs(s.getValue(), refs);
					}
				}
			} else {
				collectSchemaRefs(e.getValue(), refs);
			}
		}

		// then from candidates that are kept, until nothing new is found
		final Set<String> scanned = new HashSet<>();
		boolean found = true;
		while ( found ) {
			found = false;
			for ( String name : candidates ) {
				if ( refs.contains(name) && scanned.add(name) ) {
					int count = refs.size();
					collectSchemaRefs(schemaNodes.path(name), refs);
					found |= (refs.size() > count);
				}
			}
		}

		for ( String name : candidates ) {
			if ( !refs.contains(name) ) {
				log.debug("Removing component schema [{}], used only by exploded parameters", name);
				schemas.remove(name);
			}
		}
	}

	private static void collectSchemaRefs(JsonNode node, Set<String> refs) {
		if ( node.isObject() ) {
			for ( Entry<String, JsonNode> e : node.properties() ) {
				if ( "$ref".equals(e.getKey()) && e.getValue().isTextual() ) {
					String name = schemaRefName(e.getValue().asText());
					if ( name != null ) {
						refs.add(name);
					}
				} else {
					collectSchemaRefs(e.getValue(), refs);
				}
			}
		} else if ( node.isArray() ) {
			for ( JsonNode n : node ) {
				collectSchemaRefs(n, refs);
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
