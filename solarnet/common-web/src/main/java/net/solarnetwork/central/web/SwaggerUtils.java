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

import static net.solarnetwork.util.ObjectUtils.nonnull;
import static net.solarnetwork.util.StringUtils.compareComponentsIgnoreCase;
import static org.apache.commons.lang3.StringUtils.splitByCharacterTypeCamelCase;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.Strings;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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
import io.swagger.v3.oas.models.PathItem.HttpMethod;
import io.swagger.v3.oas.models.Paths;
import io.swagger.v3.oas.models.SpecVersion;
import io.swagger.v3.oas.models.headers.Header;
import io.swagger.v3.oas.models.media.ArraySchema;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.parameters.Parameter;
import io.swagger.v3.oas.models.parameters.RequestBody;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import io.swagger.v3.oas.models.servers.ServerVariable;
import io.swagger.v3.oas.models.servers.ServerVariables;
import io.swagger.v3.oas.models.tags.Tag;
import net.solarnetwork.central.web.domain.ApiDocs;
import net.solarnetwork.central.web.domain.ErrorResponse;
import net.solarnetwork.central.web.domain.PagedResultsResponse;
import net.solarnetwork.central.web.domain.ResultResponse;
import net.solarnetwork.central.web.support.IterableModelConverter;
import net.solarnetwork.central.web.support.RateLimitingFilter;
import net.solarnetwork.dao.FilterResults;
import tools.jackson.databind.JsonNode;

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
 * @version 1.6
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
	 * The path segment that marks a path as not requiring authentication.
	 *
	 * @since 1.4
	 */
	public static final String PUBLIC_PATH_SEGMENT = "pub";

	/**
	 * The name of the server variable that
	 * {@link #mergeAccessPaths(OpenAPI, String, String)} adds, whose value is
	 * {@link #SECURE_PATH_SEGMENT} or {@link #PUBLIC_PATH_SEGMENT}.
	 *
	 * @since 1.4
	 */
	public static final String ACCESS_SERVER_VARIABLE = "access";

	/**
	 * The name of an operation extension that marks an operation mapped under
	 * both {@link #SECURE_PATH_SEGMENT} and {@link #PUBLIC_PATH_SEGMENT} paths
	 * as meant to be called under the public one.
	 *
	 * <p>
	 * Its value must be {@link #PUBLIC_PATH_SEGMENT}. Declare it as an
	 * {@code @ExtensionProperty} in the {@code extensions} of the method's
	 * {@code @Operation}. {@link #mergeAccessPaths(OpenAPI, String, String)}
	 * reads and removes it.
	 * </p>
	 *
	 * @since 1.4
	 */
	public static final String ACCESS_EXTENSION = "x-sn-access";

	/**
	 * The name of an operation extension that adds response media types to the
	 * ones {@link #replaceWildcardResponseMediaTypes(OpenAPI, List)} declares.
	 *
	 * <p>
	 * Its value is a comma-delimited list of media types, such as
	 * {@code text/csv}, for a format only some operations support. Declare it
	 * as an {@code @ExtensionProperty} in the {@code extensions} of the
	 * method's {@code @Operation}.
	 * {@link #replaceWildcardResponseMediaTypes(OpenAPI, List)} reads and
	 * removes it.
	 * </p>
	 *
	 * @since 1.4
	 */
	public static final String RESPONSE_MEDIA_TYPES_EXTENSION = "x-sn-response-media-types";

	/**
	 * The description of the {@link #ACCESS_SERVER_VARIABLE} server variable,
	 * in Markdown.
	 *
	 * @since 1.4
	 */
	public static final String ACCESS_SERVER_VARIABLE_DESCRIPTION = """
			`sec` for requests signed with a security token, or `pub` for public data \
			without one. Methods available under only one of them, or meant to be called \
			under `pub`, declare their own servers.""";

	/**
	 * The name of the component schema of error responses that
	 * {@link #describeErrorResponses(OpenAPI)} declares.
	 *
	 * @since 1.4
	 */
	public static final String ERROR_SCHEMA_NAME = "Error";

	/**
	 * The name of the response header that gives the reason a request was not
	 * authenticated.
	 *
	 * @since 1.4
	 */
	public static final String ERROR_MESSAGE_HEADER = "X-SN-ErrorMessage";

	/**
	 * The name of the response header that describes an acceptable HTTP Message
	 * Signature.
	 *
	 * @since 1.4
	 */
	public static final String ACCEPT_SIGNATURE_HEADER = "Accept-Signature";

	/**
	 * The name of the response header that gives the authentication scheme.
	 *
	 * @since 1.4
	 */
	public static final String WWW_AUTHENTICATE_HEADER = "WWW-Authenticate";

	/**
	 * The descriptions of the error responses that
	 * {@link #describeErrorResponses(OpenAPI)} sets, by HTTP status code, in
	 * Markdown.
	 *
	 * @since 1.4
	 */
	public static final Map<String, String> ERROR_RESPONSE_DESCRIPTIONS = Map.of(
	// @formatter:off
			"400", """
					The request could not be read, such as when a required parameter is missing or \
					a parameter value has the wrong type.""",
			"401", """
					The request needs authentication: a `/sec/` path was called without a \
					signature. The `X-SN-ErrorMessage` header gives the reason.""",
			"403", """
					The request is not allowed: the signature is not valid, such as when the token is \
					unknown, the signature does not match, or the request date is missing or too far \
					from the server's date; or the security token or its security policy does not \
					allow access to the requested data. When the signature is not valid, the \
					`X-SN-ErrorMessage` header gives the reason.""",
			"404", "The request path, or the entity it asks for, was not found.",
			"422", """
					The request is not valid or not supported, such as when required criteria are \
					missing. The `message` describes the problem.""",
			"429", """
					Too many requests: the request rate limit was exceeded, or the server is too busy \
					to handle the request. Try again after a short wait. See \
					[API rate limiting](""" + ApiDocs.WIKI_URL + """
					SolarNet-API-rate-limiting) for more information.""",
			"500", "An unexpected error occurred.");
	// @formatter:on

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

	private static final String RESULT_SCHEMA_NAME = "Result";

	private static final String FILTER_RESULTS_SCHEMA_PREFIX = "FilterResults";

	private static final String PAGED_RESULTS_SUFFIX = "PagedResults";

	private static final String PAGED_LIST_RESULT_SUFFIX = "PagedListResult";

	private static final String LIST_RESULT_SUFFIX = "ListResult";

	private static final String VOID_TYPE_NAME = "Void";

	private static final String SUCCESS_PROPERTY = "success";

	private static final String DATA_PROPERTY = "data";

	private static final String RESULTS_PROPERTY = "results";

	private static final Pattern COLLECTION_NAME_PATTERN = Pattern
			.compile("^(?:Iterable|List|Collection|Set)(.+)$");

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
	 * Document each pair of secure and public paths as one path, with a server
	 * variable to choose between them.
	 *
	 * <p>
	 * Handlers are often mapped to both {@code /api/v1/sec/foo} and
	 * {@code /api/v1/pub/foo}, which would otherwise document every such
	 * operation twice. Here each path under
	 * {@code basePath/}{@link #SECURE_PATH_SEGMENT} or
	 * {@code basePath/}{@link #PUBLIC_PATH_SEGMENT} is documented once, without
	 * that prefix, as {@code /foo}. The document gets one server, with the URL
	 * {@code serverUrl + basePath + "/{access}"}, where the
	 * {@link #ACCESS_SERVER_VARIABLE} variable is {@code sec} (the default) or
	 * {@code pub}. A relative {@code serverUrl}, such as the context path, is
	 * resolved by clients against the URL of the document, so the document
	 * names no host.
	 * </p>
	 *
	 * <p>
	 * For a path under both prefixes, the secure path's operations are kept, as
	 * the main way to call them. The security requirements of an operation
	 * under both get an empty requirement too, which makes authentication
	 * optional, and its operation ID is the public copy's when the secure
	 * copy's ID is that ID with a numeric suffix, as Springdoc gives to methods
	 * mapped to several paths. An operation with the {@link #ACCESS_EXTENSION}
	 * extension gets its own servers, public first. An operation under only one
	 * prefix gets its own server for that prefix. A path under neither prefix
	 * keeps its full path, and its operations get a server with the URL
	 * {@code serverUrl}.
	 * </p>
	 *
	 * <p>
	 * A document with no paths at all, such as one whose operations are not yet
	 * documented, also gets the server with the {@link #ACCESS_SERVER_VARIABLE}
	 * variable, in place of any it has. Since version 1.5.
	 * </p>
	 *
	 * <p>
	 * This method should run after any method that relies on the full paths,
	 * such as {@link #addTokenSecurity(OpenAPI)}, and before paths are sorted.
	 * </p>
	 *
	 * @param api
	 *        the API to update
	 * @param serverUrl
	 *        the URL of the application, which may be relative, for example the
	 *        context path {@code /solarquery}, or empty
	 * @param basePath
	 *        the path under which the {@code sec} and {@code pub} paths are,
	 *        for example {@code /api/v1}
	 * @since 1.4
	 */
	public static void mergeAccessPaths(OpenAPI api, String serverUrl, String basePath) {
		final String rootUrl = Strings.CS.removeEnd(serverUrl, "/");
		final String baseUrl = rootUrl + basePath;
		final Paths paths = api.getPaths();
		if ( paths == null || paths.isEmpty() ) {
			setAccessServer(api, baseUrl);
			return;
		}
		final String securePrefix = basePath + '/' + SECURE_PATH_SEGMENT + '/';
		final String publicPrefix = basePath + '/' + PUBLIC_PATH_SEGMENT + '/';

		// group the secure [0] and public [1] path items by their path without the prefix
		final Map<String, PathItem[]> groups = new LinkedHashMap<>(paths.size());
		final Map<String, PathItem> others = new LinkedHashMap<>(4);
		for ( Entry<String, PathItem> e : paths.entrySet() ) {
			final String path = e.getKey();
			if ( path.startsWith(securePrefix) ) {
				groups.computeIfAbsent(path.substring(securePrefix.length() - 1),
						_ -> new PathItem[2])[0] = e.getValue();
			} else if ( path.startsWith(publicPrefix) ) {
				groups.computeIfAbsent(path.substring(publicPrefix.length() - 1),
						_ -> new PathItem[2])[1] = e.getValue();
			} else {
				others.put(path, e.getValue());
			}
		}
		if ( groups.isEmpty() ) {
			return;
		}

		// @formatter:off
		final Server secureServer = new Server()
				.url(baseUrl + '/' + SECURE_PATH_SEGMENT)
				.description("sec: signed with a security token");
		final Server publicServer = new Server()
				.url(baseUrl + '/' + PUBLIC_PATH_SEGMENT)
				.description("pub: public data, without a security token");
		// @formatter:on

		final Paths result = new Paths();
		result.setExtensions(paths.getExtensions());
		for ( Entry<String, PathItem[]> e : groups.entrySet() ) {
			if ( others.containsKey(e.getKey()) ) {
				// a path outside the base path already has this name, so keep the full paths
				log.warn("Not merging secure and public paths for [{}]: path already used", e.getKey());
				if ( e.getValue()[0] != null ) {
					result.addPathItem(securePrefix + e.getKey().substring(1),
							withServers(e.getValue()[0], List.of(secureServer)));
				}
				if ( e.getValue()[1] != null ) {
					result.addPathItem(publicPrefix + e.getKey().substring(1),
							withServers(e.getValue()[1], List.of(publicServer)));
				}
				continue;
			}
			result.addPathItem(e.getKey(),
					mergePathItems(e.getValue()[0], e.getValue()[1], secureServer, publicServer));
		}
		final Server rootServer = new Server().url(rootUrl.isEmpty() ? "/" : rootUrl);
		for ( Entry<String, PathItem> e : others.entrySet() ) {
			result.addPathItem(e.getKey(), withServers(e.getValue(), List.of(rootServer)));
		}
		api.setPaths(result);
		setAccessServer(api, baseUrl);
	}

	/**
	 * Set the document's only server to one with the
	 * {@link #ACCESS_SERVER_VARIABLE} variable.
	 *
	 * @param api
	 *        the API to update
	 * @param baseUrl
	 *        the URL of the base path, under which are the {@code sec} and
	 *        {@code pub} paths
	 */
	private static void setAccessServer(OpenAPI api, String baseUrl) {
		// @formatter:off
		api.setServers(new ArrayList<>(List.of(new Server()
				.url(baseUrl + "/{" + ACCESS_SERVER_VARIABLE + '}')
				.variables(new ServerVariables().addServerVariable(ACCESS_SERVER_VARIABLE,
						new ServerVariable()
							._enum(List.of(SECURE_PATH_SEGMENT, PUBLIC_PATH_SEGMENT))
							._default(SECURE_PATH_SEGMENT)
							.description(ACCESS_SERVER_VARIABLE_DESCRIPTION))))));
		// @formatter:on
	}

	private static PathItem mergePathItems(@Nullable PathItem secure, @Nullable PathItem pub,
			Server secureServer, Server publicServer) {
		if ( secure == null ) {
			return withServers(nonnull(pub, "pub"), List.of(publicServer));
		}
		if ( pub == null ) {
			return withServers(secure, List.of(secureServer));
		}
		final Map<HttpMethod, Operation> secureOps = secure.readOperationsMap();
		final Map<HttpMethod, Operation> publicOps = pub.readOperationsMap();
		for ( Entry<HttpMethod, Operation> e : secureOps.entrySet() ) {
			final Operation op = e.getValue();
			final Operation pubOp = publicOps.get(e.getKey());
			if ( pubOp == null ) {
				op.setServers(List.of(secureServer));
				removeAccessExtension(op);
				continue;
			}
			op.setOperationId(mergedOperationId(op.getOperationId(), pubOp.getOperationId()));
			if ( op.getSecurity() != null && !op.getSecurity().isEmpty()
					&& op.getSecurity().stream().noneMatch(Map::isEmpty) ) {
				op.addSecurityItem(new SecurityRequirement());
			}
			final boolean secureMarked = removeAccessExtension(op);
			final boolean publicMarked = removeAccessExtension(pubOp);
			if ( secureMarked || publicMarked ) {
				op.setServers(List.of(publicServer, secureServer));
			}
		}
		for ( Entry<HttpMethod, Operation> e : publicOps.entrySet() ) {
			if ( !secureOps.containsKey(e.getKey()) ) {
				final Operation op = e.getValue();
				op.setServers(List.of(publicServer));
				removeAccessExtension(op);
				secure.operation(e.getKey(), op);
			}
		}
		return secure;
	}

	private static PathItem withServers(PathItem item, List<Server> servers) {
		for ( Operation op : item.readOperations() ) {
			op.setServers(servers);
			removeAccessExtension(op);
		}
		return item;
	}

	/**
	 * Remove the {@link #ACCESS_EXTENSION} extension from an operation.
	 *
	 * @param op
	 *        the operation
	 * @return {@code true} if the extension was present with the
	 *         {@link #PUBLIC_PATH_SEGMENT} value
	 */
	private static boolean removeAccessExtension(Operation op) {
		final Map<String, Object> extensions = op.getExtensions();
		if ( extensions == null || !extensions.containsKey(ACCESS_EXTENSION) ) {
			return false;
		}
		final Object value = extensions.remove(ACCESS_EXTENSION);
		if ( extensions.isEmpty() ) {
			op.setExtensions(null);
		}
		if ( !PUBLIC_PATH_SEGMENT.equals(value) ) {
			log.warn("Ignoring {} extension value [{}] on operation [{}]: only [{}] is supported",
					ACCESS_EXTENSION, value, op.getOperationId(), PUBLIC_PATH_SEGMENT);
			return false;
		}
		return true;
	}

	/**
	 * Get the operation ID for a merged pair of operations.
	 *
	 * @param keptId
	 *        the ID of the operation that is kept, such as the secure one
	 * @param otherId
	 *        the ID of the operation merged into it, such as the public one
	 * @return {@code otherId} if {@code keptId} is {@code otherId} with a
	 *         numeric suffix like {@code _1}, otherwise {@code keptId}, or
	 *         {@code otherId} if {@code keptId} is {@code null}
	 */
	private static @Nullable String mergedOperationId(@Nullable String keptId,
			@Nullable String otherId) {
		if ( keptId == null ) {
			return otherId;
		}
		if ( otherId != null && keptId.length() > otherId.length() + 1
				&& keptId.startsWith(otherId + '_')
				&& StringUtils.isNumeric(keptId.substring(otherId.length() + 1)) ) {
			return otherId;
		}
		return keptId;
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
	 * Remove paths that are aliases of another path.
	 *
	 * <p>
	 * A handler can be mapped to a second spelling of its path, which would
	 * otherwise document every such operation twice. An alias is removed only
	 * when the document has the path it is an alias of. The kept path's
	 * operations take the operation IDs of the alias where those are the same
	 * ID without the numeric suffix that Springdoc gives to methods mapped to
	 * several paths.
	 * </p>
	 *
	 * <p>
	 * This method should run before
	 * {@link #mergeAccessPaths(OpenAPI, String, String)}, so the paths are the
	 * full ones.
	 * </p>
	 *
	 * @param api
	 *        the API to update
	 * @param aliases
	 *        a mapping of alias path to the path to document in its place
	 * @since 1.6
	 */
	public static void removeAliasPaths(OpenAPI api, Map<String, String> aliases) {
		final Paths paths = api.getPaths();
		if ( paths == null ) {
			return;
		}
		for ( Entry<String, String> e : aliases.entrySet() ) {
			final PathItem alias = paths.get(e.getKey());
			final PathItem kept = paths.get(e.getValue());
			if ( alias == null ) {
				continue;
			}
			if ( kept == null ) {
				log.warn("Not removing alias path [{}]: path [{}] is not documented", e.getKey(),
						e.getValue());
				continue;
			}
			final Map<HttpMethod, Operation> aliasOps = alias.readOperationsMap();
			for ( Entry<HttpMethod, Operation> op : kept.readOperationsMap().entrySet() ) {
				final Operation aliasOp = aliasOps.get(op.getKey());
				if ( aliasOp != null ) {
					op.getValue().setOperationId(
							mergedOperationId(op.getValue().getOperationId(), aliasOp.getOperationId()));
				}
			}
			paths.remove(e.getKey());
		}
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
	 * Each media type gets the wildcard's schema. Only JSON media types get the
	 * wildcard's examples, because API examples are written as JSON: other
	 * media types are left for clients to show an example generated from the
	 * schema. Media types that a response already declares are left as they
	 * are, so an operation can declare its own. A response without wildcard
	 * content is not changed. An operation can add media types for its own
	 * responses with the {@link #RESPONSE_MEDIA_TYPES_EXTENSION} extension,
	 * which is then removed.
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
				final List<String> opMediaTypes = withExtensionMediaTypes(op, mediaTypes);
				if ( op.getResponses() == null ) {
					continue;
				}
				for ( ApiResponse response : op.getResponses().values() ) {
					response.setContent(withoutWildcard(response.getContent(), opMediaTypes));
				}
			}
		}
	}

	/**
	 * Remove the {@link #RESPONSE_MEDIA_TYPES_EXTENSION} extension from an
	 * operation, and add its media types to a list.
	 *
	 * @param op
	 *        the operation
	 * @param mediaTypes
	 *        the media types
	 * @return the media types followed by the extension's media types not
	 *         already listed, or {@code mediaTypes} if the operation has no
	 *         such extension
	 */
	private static List<String> withExtensionMediaTypes(Operation op, List<String> mediaTypes) {
		final Map<String, Object> extensions = op.getExtensions();
		if ( extensions == null || !extensions.containsKey(RESPONSE_MEDIA_TYPES_EXTENSION) ) {
			return mediaTypes;
		}
		final Object value = extensions.remove(RESPONSE_MEDIA_TYPES_EXTENSION);
		if ( extensions.isEmpty() ) {
			op.setExtensions(null);
		}
		final List<String> result = new ArrayList<>(mediaTypes);
		for ( String type : StringUtils.split(String.valueOf(value), ',') ) {
			final String t = type.trim();
			if ( !t.isEmpty() && !result.contains(t) ) {
				result.add(t);
			}
		}
		return result;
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
						.encoding(any.getEncoding())
						.extensions(any.getExtensions());
				// @formatter:on
				if ( isJsonMediaType(type) ) {
					mt.setExamples(any.getExamples());
					if ( any.getExampleSetFlag() ) {
						mt.setExample(any.getExample());
					}
				}
				result.addMediaType(type, mt);
			}
		}
		return result;
	}

	/**
	 * Test if a media type is JSON.
	 *
	 * @param type
	 *        the media type
	 * @return {@code true} if {@code type} is {@code application/json} or has a
	 *         {@code +json} suffix
	 */
	private static boolean isJsonMediaType(String type) {
		final String t = type.toLowerCase(Locale.ROOT);
		return t.equals("application/json") || t.endsWith("+json");
	}

	/**
	 * Describe the error responses of every operation.
	 *
	 * <p>
	 * Each response whose status code is a key of
	 * {@link #ERROR_RESPONSE_DESCRIPTIONS} gets that description, and each of
	 * its media types the {@link #ERROR_SCHEMA_NAME} component schema, which
	 * this method declares from {@link ErrorResponse}. The {@code 401} and
	 * {@code 403} responses get the {@link #ERROR_MESSAGE_HEADER},
	 * {@link #ACCEPT_SIGNATURE_HEADER} and {@link #WWW_AUTHENTICATE_HEADER}
	 * headers that the authentication filters add, and the {@code 429} response
	 * the {@link RateLimitingFilter#X_SN_RATE_LIMIT_RETRY_AFTER} header; the
	 * headers are declared once as component headers. Component schemas that
	 * only the replaced error schemas used are removed.
	 * </p>
	 *
	 * <p>
	 * Clients such as Swagger UI generate error responses from the exception
	 * handlers, which describe them only with the HTTP reason and a generic
	 * result schema. This method documents what the errors mean instead.
	 * </p>
	 *
	 * @param api
	 *        the API to update
	 * @since 1.4
	 */
	@SuppressWarnings("rawtypes")
	public static void describeErrorResponses(OpenAPI api) {
		final Paths paths = api.getPaths();
		if ( paths == null ) {
			return;
		}
		final boolean openapi31 = (api.getSpecVersion() == SpecVersion.V31);
		final String schemaRef = "#/components/schemas/" + ERROR_SCHEMA_NAME;
		final Set<String> replacedSchemaNames = new HashSet<>();
		final Set<String> headerNames = new HashSet<>();
		boolean found = false;
		for ( PathItem pathItem : paths.values() ) {
			for ( Operation op : pathItem.readOperations() ) {
				if ( op.getResponses() == null ) {
					continue;
				}
				for ( Entry<String, ApiResponse> e : op.getResponses().entrySet() ) {
					final String desc = ERROR_RESPONSE_DESCRIPTIONS.get(e.getKey());
					if ( desc == null ) {
						continue;
					}
					found = true;
					final ApiResponse response = e.getValue();
					response.setDescription(desc);
					if ( response.getContent() != null ) {
						for ( MediaType mt : response.getContent().values() ) {
							final String name = (mt.getSchema() != null
									? schemaRefName(mt.getSchema().get$ref())
									: null);
							if ( name != null && !ERROR_SCHEMA_NAME.equals(name) ) {
								replacedSchemaNames.add(name);
							}
							mt.setSchema(new Schema<>().$ref(schemaRef));
						}
					}
					for ( String header : errorResponseHeaderNames(e.getKey()) ) {
						response.addHeaderObject(header,
								new Header().$ref("#/components/headers/" + header));
						headerNames.add(header);
					}
				}
			}
		}
		if ( !found ) {
			return;
		}
		if ( api.getComponents() == null ) {
			api.setComponents(new Components());
		}
		final Map<String, Schema> errorSchemas = ModelConverters.getInstance(openapi31)
				.readAll(new AnnotatedType(ErrorResponse.class));
		for ( Entry<String, Schema> e : errorSchemas.entrySet() ) {
			api.getComponents().addSchemas(e.getKey(), e.getValue());
		}
		for ( String header : headerNames ) {
			api.getComponents().addHeaders(header, errorResponseHeader(header, openapi31));
		}
		replacedSchemaNames.removeAll(errorSchemas.keySet());
		removeUnreferencedSchemas(api, replacedSchemaNames);
	}

	private static List<String> errorResponseHeaderNames(String statusCode) {
		return switch (statusCode) {
			case "401", "403" -> List.of(ERROR_MESSAGE_HEADER, ACCEPT_SIGNATURE_HEADER,
					WWW_AUTHENTICATE_HEADER);
			case "429" -> List.of(RateLimitingFilter.X_SN_RATE_LIMIT_RETRY_AFTER);
			default -> List.of();
		};
	}

	private static Header errorResponseHeader(String name, boolean openapi31) {
		final String desc = switch (name) {
			case ERROR_MESSAGE_HEADER -> "The reason the request was not authenticated.";
			case ACCEPT_SIGNATURE_HEADER -> """
					The components that an acceptable [HTTP Message Signature]\
					(https://www.rfc-editor.org/rfc/rfc9421.html#name-the-accept-signature-field) \
					must cover.""";
			case WWW_AUTHENTICATE_HEADER -> "The authentication scheme to use, `SNWS2`.";
			default -> """
					When the request rate limit was exceeded, the date after which another request \
					will succeed, as a millisecond Unix epoch.""";
		};
		final boolean epoch = RateLimitingFilter.X_SN_RATE_LIMIT_RETRY_AFTER.equals(name);
		final Schema<?> schema = new Schema<>();
		if ( openapi31 ) {
			schema.addType(epoch ? "integer" : "string");
		} else {
			schema.setType(epoch ? "integer" : "string");
		}
		if ( epoch ) {
			schema.setFormat("int64");
		}
		return new Header().description(desc).schema(schema);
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

	@SuppressWarnings("rawtypes")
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
				if ( "$ref".equals(e.getKey()) && e.getValue().isString() ) {
					String name = schemaRefName(e.getValue().asString());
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

	/**
	 * Rename the generic envelope schemas springdoc generates, after the type
	 * of their data.
	 *
	 * <p>
	 * springdoc names the schema of a generic type by joining the type names,
	 * such as {@code ResultFilterResultsUserAuthTokenString} for
	 * {@code Result<FilterResults<UserAuthToken, String>>}. This method renames
	 * each envelope after the schema its data refers to:
	 * </p>
	 *
	 * <ul>
	 * <li>{@code Result<X>} becomes {@code XResult}</li>
	 * <li>{@code Result<List<X>>}, or another collection, becomes
	 * {@code XListResult}</li>
	 * <li>{@code FilterResults<X, K>} becomes {@code XPagedResults}</li>
	 * <li>{@code Result<FilterResults<X, K>>} becomes
	 * {@code XPagedListResult}</li>
	 * <li>{@code Result<Void>} becomes {@code Result}</li>
	 * <li>any other {@code Result<X>} without a schema reference, such as
	 * {@code Result<Object>}, keeps its joined name in reverse, such as
	 * {@code ObjectResult}</li>
	 * </ul>
	 *
	 * <p>
	 * The {@code success}, {@code code} and {@code message} properties, and the
	 * paging properties, take their descriptions from {@link ResultResponse}
	 * and {@link PagedResultsResponse}. The {@code errors} property is removed,
	 * as only error responses include it. Every reference in the document is
	 * updated. Envelopes that come out the same share one name. An envelope
	 * whose new name is taken by a different schema keeps its name, and a
	 * warning is logged.
	 * </p>
	 *
	 * <p>
	 * The data of each envelope must already be typed, which for
	 * {@code FilterResults} and {@code Iterable} data needs the
	 * {@link IterableModelConverter}. This method should run after
	 * {@link #describeErrorResponses(OpenAPI)}.
	 * </p>
	 *
	 * @param api
	 *        the API to update
	 * @return the renamed schemas, as a mapping of old to new names
	 * @since 1.5
	 */
	@SuppressWarnings({ "rawtypes", "unchecked" })
	public static Map<String, String> renameEnvelopeSchemas(OpenAPI api) {
		if ( api.getComponents() == null || api.getComponents().getSchemas() == null ) {
			return Map.of();
		}
		final boolean openapi31 = (api.getSpecVersion() == SpecVersion.V31);
		final Map<String, Schema> schemas = api.getComponents().getSchemas();
		final Map<String, String> renames = new LinkedHashMap<>(16);
		final Map<String, Schema> renamed = new LinkedHashMap<>(16);
		final Map<String, String> pageItemNames = new HashMap<>(8);
		Map<String, Schema> resultProperties = null;
		Map<String, Schema> pagedResultsProperties = null;

		// FilterResults<X, K> to XPagedResults
		for ( Entry<String, Schema> e : schemas.entrySet() ) {
			final String name = e.getKey();
			final Schema s = e.getValue();
			if ( !name.startsWith(FILTER_RESULTS_SCHEMA_PREFIX) || s.getProperties() == null
					|| !(s.getProperties().get(RESULTS_PROPERTY) instanceof Schema results) ) {
				continue;
			}
			final String itemName = (results.getItems() != null
					? schemaRefName(results.getItems().get$ref())
					: null);
			if ( itemName == null ) {
				log.warn("Envelope schema [{}] not renamed: its results refer to no schema", name);
				continue;
			}
			if ( pagedResultsProperties == null ) {
				pagedResultsProperties = schemaProperties(PagedResultsResponse.class, openapi31);
			}
			final Map<String, Schema> props = clonedProperties(pagedResultsProperties, openapi31);
			if ( results.getDescription() == null ) {
				results.setDescription("The results.");
			}
			props.put(RESULTS_PROPERTY, results);
			s.setProperties(props);
			s.setDescription("A page of `" + itemName + "` results.");
			if ( renameSchema(schemas, renames, renamed, name, itemName + PAGED_RESULTS_SUFFIX, s) ) {
				pageItemNames.put(name, itemName);
			}
		}

		// Result<X> to XResult, XListResult, XPagedListResult
		for ( Entry<String, Schema> e : schemas.entrySet() ) {
			final String name = e.getKey();
			final Schema s = e.getValue();
			if ( !name.startsWith(RESULT_SCHEMA_NAME) || name.equals(RESULT_SCHEMA_NAME)
					|| s.getProperties() == null || !s.getProperties().containsKey(SUCCESS_PROPERTY) ) {
				continue;
			}
			if ( resultProperties == null ) {
				resultProperties = schemaProperties(ResultResponse.class, openapi31);
			}
			final String javaName = name.substring(RESULT_SCHEMA_NAME.length());
			Schema data = (Schema) s.getProperties().get(DATA_PROPERTY);
			final String dataRef = (data != null ? schemaRefName(data.get$ref()) : null);
			final String newName;
			final String description;
			if ( dataRef != null && pageItemNames.containsKey(dataRef) ) {
				final String itemName = pageItemNames.get(dataRef);
				newName = itemName + PAGED_LIST_RESULT_SUFFIX;
				description = "A response whose `data` is a page of `" + itemName + "` results.";
			} else if ( dataRef != null ) {
				newName = dataRef + RESULT_SCHEMA_NAME;
				description = "A response whose `data` is a `" + dataRef + "`.";
			} else if ( data != null && data.getItems() != null ) {
				String itemName = schemaRefName(data.getItems().get$ref());
				if ( itemName == null ) {
					Matcher m = COLLECTION_NAME_PATTERN.matcher(javaName);
					itemName = (m.matches() ? m.group(1) : javaName);
				}
				newName = itemName + LIST_RESULT_SUFFIX;
				description = "A response whose `data` is a list of `" + itemName + "`.";
			} else if ( VOID_TYPE_NAME.equals(javaName) ) {
				data = null;
				newName = RESULT_SCHEMA_NAME;
				description = null;
			} else {
				newName = javaName + RESULT_SCHEMA_NAME;
				description = "A response whose `data` is a `" + javaName + "`.";
			}
			final Map<String, Schema> props = clonedProperties(resultProperties, openapi31);
			if ( data != null ) {
				props.put(DATA_PROPERTY, data);
			}
			s.setProperties(props);
			s.setRequired(new ArrayList<>(List.of(SUCCESS_PROPERTY)));
			s.setDescription(description != null ? description : resultDescription(openapi31));
			renameSchema(schemas, renames, renamed, name, newName, s);
		}

		if ( renames.isEmpty() ) {
			return renames;
		}
		final Map<String, Schema> result = new TreeMap<>();
		for ( Entry<String, Schema> e : schemas.entrySet() ) {
			if ( !renames.containsKey(e.getKey()) ) {
				result.put(e.getKey(), e.getValue());
			}
		}
		result.putAll(renamed);
		api.getComponents().setSchemas(result);
		renameSchemaRefs(api, renames);
		return renames;
	}

	@SuppressWarnings("rawtypes")
	private static boolean renameSchema(Map<String, Schema> schemas, Map<String, String> renames,
			Map<String, Schema> renamed, String oldName, String newName, Schema schema) {
		Schema existing = renamed.get(newName);
		if ( existing == null && !renames.containsKey(newName) ) {
			existing = schemas.get(newName);
		}
		if ( existing == null ) {
			renames.put(oldName, newName);
			renamed.put(newName, schema);
			return true;
		}
		if ( Json31.mapper().valueToTree(existing).equals(Json31.mapper().valueToTree(schema)) ) {
			// same as the schema already given that name, so share it
			renames.put(oldName, newName);
			return true;
		}
		log.warn("Envelope schema [{}] not renamed: [{}] is already a different schema", oldName,
				newName);
		return false;
	}

	@SuppressWarnings({ "rawtypes", "unchecked" })
	private static Map<String, Schema> schemaProperties(Class<?> type, boolean openapi31) {
		final Map<String, Schema> result = new LinkedHashMap<>(4);
		for ( Schema s : ModelConverters.getInstance(openapi31).readAll(new AnnotatedType(type))
				.values() ) {
			if ( s.getProperties() != null ) {
				result.putAll(s.getProperties());
			}
		}
		return result;
	}

	@SuppressWarnings("rawtypes")
	private static Map<String, Schema> clonedProperties(Map<String, Schema> properties,
			boolean openapi31) {
		final Map<String, Schema> result = new LinkedHashMap<>(properties.size() + 1);
		for ( Entry<String, Schema> e : properties.entrySet() ) {
			result.put(e.getKey(), AnnotationsUtils.clone(e.getValue(), openapi31));
		}
		return result;
	}

	@SuppressWarnings("rawtypes")
	private static @Nullable String resultDescription(boolean openapi31) {
		for ( Schema s : ModelConverters.getInstance(openapi31)
				.readAll(new AnnotatedType(ResultResponse.class)).values() ) {
			if ( s.getDescription() != null ) {
				return s.getDescription();
			}
		}
		return null;
	}

	/**
	 * Update every schema reference in a document to renamed schemas.
	 *
	 * @param api
	 *        the API to update
	 * @param renames
	 *        the renamed schemas, as a mapping of old to new names
	 */
	@SuppressWarnings("rawtypes")
	private static void renameSchemaRefs(OpenAPI api, Map<String, String> renames) {
		final Set<Schema> seen = Collections.newSetFromMap(new IdentityHashMap<>());
		final Components components = api.getComponents();
		if ( components != null ) {
			if ( components.getSchemas() != null ) {
				for ( Schema s : components.getSchemas().values() ) {
					renameSchemaRefs(s, renames, seen);
				}
			}
			if ( components.getResponses() != null ) {
				for ( ApiResponse r : components.getResponses().values() ) {
					renameSchemaRefs(r, renames, seen);
				}
			}
			if ( components.getParameters() != null ) {
				for ( Parameter p : components.getParameters().values() ) {
					renameSchemaRefs(p, renames, seen);
				}
			}
			if ( components.getRequestBodies() != null ) {
				for ( RequestBody b : components.getRequestBodies().values() ) {
					renameSchemaRefs(b.getContent(), renames, seen);
				}
			}
			if ( components.getHeaders() != null ) {
				for ( Header h : components.getHeaders().values() ) {
					renameSchemaRefs(h.getSchema(), renames, seen);
				}
			}
		}
		if ( api.getPaths() == null ) {
			return;
		}
		for ( PathItem item : api.getPaths().values() ) {
			if ( item.getParameters() != null ) {
				for ( Parameter p : item.getParameters() ) {
					renameSchemaRefs(p, renames, seen);
				}
			}
			for ( Operation op : item.readOperations() ) {
				if ( op.getParameters() != null ) {
					for ( Parameter p : op.getParameters() ) {
						renameSchemaRefs(p, renames, seen);
					}
				}
				if ( op.getRequestBody() != null ) {
					renameSchemaRefs(op.getRequestBody().getContent(), renames, seen);
				}
				if ( op.getResponses() != null ) {
					for ( ApiResponse r : op.getResponses().values() ) {
						renameSchemaRefs(r, renames, seen);
					}
				}
			}
		}
	}

	@SuppressWarnings("rawtypes")
	private static void renameSchemaRefs(Parameter p, Map<String, String> renames, Set<Schema> seen) {
		renameSchemaRefs(p.getSchema(), renames, seen);
		renameSchemaRefs(p.getContent(), renames, seen);
	}

	@SuppressWarnings("rawtypes")
	private static void renameSchemaRefs(ApiResponse r, Map<String, String> renames, Set<Schema> seen) {
		renameSchemaRefs(r.getContent(), renames, seen);
		if ( r.getHeaders() != null ) {
			for ( Header h : r.getHeaders().values() ) {
				renameSchemaRefs(h.getSchema(), renames, seen);
			}
		}
	}

	@SuppressWarnings("rawtypes")
	private static void renameSchemaRefs(@Nullable Content content, Map<String, String> renames,
			Set<Schema> seen) {
		if ( content == null ) {
			return;
		}
		for ( MediaType mt : content.values() ) {
			renameSchemaRefs(mt.getSchema(), renames, seen);
		}
	}

	@SuppressWarnings({ "rawtypes", "unchecked" })
	private static void renameSchemaRefs(@Nullable Schema s, Map<String, String> renames,
			Set<Schema> seen) {
		if ( s == null || !seen.add(s) ) {
			return;
		}
		final String ref = schemaRefName(s.get$ref());
		if ( ref != null && renames.containsKey(ref) ) {
			s.set$ref(SCHEMA_REF_PREFIX + renames.get(ref));
		}
		if ( s.getProperties() != null ) {
			for ( Object p : s.getProperties().values() ) {
				renameSchemaRefs((Schema) p, renames, seen);
			}
		}
		if ( s.getPatternProperties() != null ) {
			for ( Object p : s.getPatternProperties().values() ) {
				renameSchemaRefs((Schema) p, renames, seen);
			}
		}
		if ( s.getAdditionalProperties() instanceof Schema a ) {
			renameSchemaRefs(a, renames, seen);
		}
		renameSchemaRefs(s.getItems(), renames, seen);
		renameSchemaRefs(s.getNot(), renames, seen);
		for ( List<Schema> l : Arrays.asList(s.getAllOf(), s.getAnyOf(), s.getOneOf(),
				s.getPrefixItems()) ) {
			if ( l != null ) {
				for ( Schema x : l ) {
					renameSchemaRefs(x, renames, seen);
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
