/* ==================================================================
 * BasicHttpOperations.java - 19/11/2025 9:52:42 am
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

package net.solarnetwork.central.common.http;

import static java.lang.String.format;
import static net.solarnetwork.central.domain.LogEventInfo.event;
import static net.solarnetwork.codec.jackson.JsonUtils.getJSONString;
import static net.solarnetwork.util.ObjectUtils.nonnull;
import static net.solarnetwork.util.ObjectUtils.requireNonNullArgument;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.net.InetAddress;
import java.net.URI;
import java.net.UnknownHostException;
import java.time.Clock;
import java.time.InstantSource;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Function;
import java.util.function.Supplier;
import javax.cache.Cache;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.core.ResolvableType;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.RequestEntity;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.GenericHttpMessageConverter;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.converter.HttpMessageConverters;
import org.springframework.http.converter.SmartHttpMessageConverter;
import org.springframework.security.oauth2.core.OAuth2AuthorizationException;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MimeTypeUtils;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.RestOperations;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.client.UnknownContentTypeException;
import org.springframework.web.util.UriComponentsBuilder;
import net.solarnetwork.central.biz.UserEventAppenderBiz;
import net.solarnetwork.central.biz.UserServiceAuditor;
import net.solarnetwork.central.domain.CommonUserEvents;
import net.solarnetwork.central.domain.CompositeKey;
import net.solarnetwork.central.domain.UserIdRelated;
import net.solarnetwork.central.domain.UserRelatedCompositeKey;
import net.solarnetwork.central.support.NetUtils;
import net.solarnetwork.codec.jackson.JsonUtils;
import net.solarnetwork.dao.Entity;
import net.solarnetwork.domain.Result;
import net.solarnetwork.service.RemoteServiceException;

/**
 * Basic implementation of {@link HttpOperations}.
 * 
 * <p>
 * The {@link #httpGet(String, Map, Map, Class, Object, Map)} has caching
 * support, if {@link #setHttpCache(Cache)} is configured.
 * </p>
 *
 * <p>
 * When created with a {@link RestClient}, requests are sent as a
 * {@code RestTemplate} would send them: a request without an {@code Accept}
 * header gets one listing the media types Spring's default client message
 * converters can read the response type from. The length of each response body
 * is tracked, for the user events and the
 * {@link #setUserServiceAuditor(UserServiceAuditor) user service auditor}.
 * </p>
 * 
 * @author matt
 * @version 2.3
 */
public class BasicHttpOperations implements HttpOperations, CommonUserEvents, HttpUserEvents {

	/** A maximum error response body length to include in user events. */
	public static final int USER_EVENT_MAX_RESPONSE_BODY_LENGTH = 4096;

	/**
	 * A runtime data key for a runtime-specific {@link UserEventAppenderBiz} to
	 * use.
	 * 
	 * <p>
	 * This can be used to provide a request-specific event appender to use, for
	 * example during a simulation.
	 * </p>
	 */
	public static final String USER_EVENT_APPENDER_RUNTIME = "userEventAppender";

	/**
	 * The value to use for masked query parameter values.
	 * 
	 * @see #maskedUri(URI)
	 * @since 2.1
	 */
	public static final String SENSITIVE_QUERY_PARAM_MASKED_VALUE = "*****";

	/** A clock. */
	protected final InstantSource clock;

	/** A logger. */
	protected final Logger log;

	/** The user event appender. */
	protected final UserEventAppenderBiz userEventAppenderBiz;

	/**
	 * Spring's default client message converters, to resolve {@code Accept}
	 * headers from.
	 */
	private static final List<HttpMessageConverter<?>> DEFAULT_MESSAGE_CONVERTERS = defaultMessageConverters();

	/** The {@code Accept} media types, by response type. */
	private static final ConcurrentMap<Class<?>, List<MediaType>> ACCEPT_MEDIA_TYPES = new ConcurrentHashMap<>(
			8);

	/**
	 * The REST operations.
	 *
	 * @deprecated since 2.3 for removal, for {@link #restClient}; {@code null}
	 *             when created with a {@link RestClient}
	 */
	@Deprecated(since = "2.3", forRemoval = true)
	protected final @Nullable RestOperations restOps;

	/**
	 * The REST client, with the response length tracker added.
	 *
	 * @since 2.3
	 */
	protected final @Nullable RestClient restClient;

	private final @Nullable ThreadLocal<AtomicLong> responseLengthTracker;
	private final List<String> errorEventTags;
	private final List<String> eventTags;

	private boolean allowLocalHosts;
	private @Nullable Cache<CachableRequestEntity, Result<?>> httpCache;

	/**
	 * An optional user service key to audit, if {@code userServiceAuditor}
	 * configured.
	 */
	private @Nullable String userServiceKey;

	/**
	 * An optional user service auditor, for response body counts, if
	 * {@code userServiceKey} configured.
	 */
	private @Nullable UserServiceAuditor userServiceAuditor;

	/**
	 * An optional set of query parameter names to redact from events.
	 * 
	 * @since 2.1
	 */
	private @Nullable Set<String> sensitiveQueryParameterNames;

	/**
	 * Constructor.
	 *
	 * <p>
	 * The system clock will be used.
	 * </p>
	 *
	 * @param log
	 *        the logger
	 * @param userEventAppenderBiz
	 *        the user event appender service
	 * @param restOps
	 *        the REST operations
	 * @param errorEventTags
	 *        the error event tags
	 * @throws IllegalArgumentException
	 *         if any argument is {@code null}
	 * @deprecated since 2.3 for removal, for
	 *             {@link #BasicHttpOperations(Logger, UserEventAppenderBiz, RestClient, List)}
	 */
	@Deprecated(since = "2.3", forRemoval = true)
	public BasicHttpOperations(Logger log, UserEventAppenderBiz userEventAppenderBiz,
			RestOperations restOps, List<String> errorEventTags) {
		this(Clock.systemUTC(), log, userEventAppenderBiz, restOps, errorEventTags);
	}

	/**
	 * Constructor.
	 *
	 * <p>
	 * The system clock will be used.
	 * </p>
	 *
	 * @param log
	 *        the logger
	 * @param userEventAppenderBiz
	 *        the user event appender service
	 * @param restClient
	 *        the REST client
	 * @param errorEventTags
	 *        the error event tags
	 * @throws IllegalArgumentException
	 *         if any argument is {@code null}
	 * @since 2.3
	 */
	public BasicHttpOperations(Logger log, UserEventAppenderBiz userEventAppenderBiz,
			RestClient restClient, List<String> errorEventTags) {
		this(Clock.systemUTC(), log, userEventAppenderBiz, restClient, errorEventTags);
	}

	/**
	 * Constructor.
	 *
	 * @param clock
	 *        the clock to use
	 * @param log
	 *        the logger
	 * @param userEventAppenderBiz
	 *        the user event appender service
	 * @param restOps
	 *        the REST operations
	 * @param errorEventTags
	 *        the error event tags
	 * @throws IllegalArgumentException
	 *         if any argument is {@code null}
	 * @since 1.2
	 * @deprecated since 2.3 for removal, for
	 *             {@link #BasicHttpOperations(InstantSource, Logger, UserEventAppenderBiz, RestClient, List)}
	 */
	@Deprecated(since = "2.3", forRemoval = true)
	public BasicHttpOperations(InstantSource clock, Logger log,
			UserEventAppenderBiz userEventAppenderBiz, RestOperations restOps,
			List<String> errorEventTags) {
		super();
		this.clock = requireNonNullArgument(clock, "clock");
		this.log = requireNonNullArgument(log, "log");
		this.userEventAppenderBiz = requireNonNullArgument(userEventAppenderBiz, "userEventAppenderBiz");
		this.restOps = requireNonNullArgument(restOps, "restOps");
		this.restClient = null;
		this.errorEventTags = requireNonNullArgument(errorEventTags, "errorEventTags");

		this.eventTags = this.errorEventTags.stream().filter(t -> !ERROR_TAG.equals(t)).toList();

		// look for a ContentLengthTrackingClientHttpRequestInterceptor to track response body length
		ThreadLocal<AtomicLong> tracker = null;
		if ( restOps instanceof RestTemplate rt ) {
			var interceptors = rt.getInterceptors();
			for ( var interceptor : interceptors ) {
				if ( interceptor instanceof ContentLengthTrackingClientHttpRequestInterceptor t ) {
					tracker = t.countThreadLocal();
				}
			}
		}
		this.responseLengthTracker = tracker;
	}

	/**
	 * Constructor.
	 *
	 * <p>
	 * The client is copied with {@link RestClient#mutate()}, to add a
	 * {@link ContentLengthTrackingClientHttpRequestInterceptor} as its first
	 * interceptor, so the response body length of every request made by this
	 * instance is tracked.
	 * </p>
	 *
	 * @param clock
	 *        the clock to use
	 * @param log
	 *        the logger
	 * @param userEventAppenderBiz
	 *        the user event appender service
	 * @param restClient
	 *        the REST client
	 * @param errorEventTags
	 *        the error event tags
	 * @throws IllegalArgumentException
	 *         if any argument is {@code null}
	 * @since 2.3
	 */
	public BasicHttpOperations(InstantSource clock, Logger log,
			UserEventAppenderBiz userEventAppenderBiz, RestClient restClient,
			List<String> errorEventTags) {
		super();
		this.clock = requireNonNullArgument(clock, "clock");
		this.log = requireNonNullArgument(log, "log");
		this.userEventAppenderBiz = requireNonNullArgument(userEventAppenderBiz, "userEventAppenderBiz");
		requireNonNullArgument(restClient, "restClient");
		this.restOps = null;
		this.errorEventTags = requireNonNullArgument(errorEventTags, "errorEventTags");

		this.eventTags = this.errorEventTags.stream().filter(t -> !ERROR_TAG.equals(t)).toList();

		final ThreadLocal<AtomicLong> tracker = ThreadLocal.withInitial(AtomicLong::new);
		final var trackerInterceptor = new ContentLengthTrackingClientHttpRequestInterceptor(tracker);
		this.restClient = restClient.mutate().requestInterceptors(l -> l.addFirst(trackerInterceptor))
				.build();
		this.responseLengthTracker = tracker;
	}

	private static List<HttpMessageConverter<?>> defaultMessageConverters() {
		List<HttpMessageConverter<?>> result = new ArrayList<>();
		HttpMessageConverters.forClient().registerDefaults().build().forEach(result::add);
		return List.copyOf(result);
	}

	@SuppressWarnings("unchecked")
	@Override
	public <I extends @Nullable Object, O extends @Nullable Object> HttpExchange<I, O> http(
			HttpMethod method, URI uri, @Nullable HttpHeaders headers, @Nullable I body,
			Class<O> responseType, @Nullable Object context, @Nullable Map<String, ?> runtimeData) {
		final RequestEntity.BodyBuilder reqBuilder = RequestEntity.method(method, uri).headers(headers);
		final RequestEntity<I> req;
		if ( body == null ) {
			req = (RequestEntity<I>) reqBuilder.build();
		} else {
			req = reqBuilder.body(body);
		}
		return exchange(() -> req, responseType, context, runtimeData,
				BasicHttpOperations::defaultRequestEventMessage,
				BasicHttpOperations::defaultRequestErrorEventMessage);
	}

	@SuppressWarnings("unchecked")
	@Override
	public <O extends @Nullable Object> Result<O> httpGet(String uri,
			@Nullable Map<String, ?> parameters, @Nullable Map<String, ?> headers, Class<O> responseType,
			@Nullable Object context, @Nullable Map<String, ?> runtimeData) {
		URI u = HttpOperations.uri(uri, parameters);
		HttpHeaders h = HttpOperations.headersForMap(headers);
		RequestEntity<Void> req = (httpCache != null && context != null
				? new CachableRequestEntity(context, h, HttpMethod.GET, u)
				: new RequestEntity<>(null, h, HttpMethod.GET, u));

		Result<O> result = null;
		if ( httpCache != null && req instanceof CachableRequestEntity cacheableReq ) {
			result = (Result<O>) httpCache.get(cacheableReq);
		}
		if ( result == null ) {
			HttpExchange<Void, O> res = exchange(() -> req, responseType, context, runtimeData,
					BasicHttpOperations::defaultRequestEventMessage,
					BasicHttpOperations::defaultRequestErrorEventMessage);
			result = Result.success(res.response().getBody());
			if ( httpCache != null && req instanceof CachableRequestEntity cacheableReq ) {
				httpCache.put(cacheableReq, result);
			}
		}

		return result;
	}

	/**
	 * A default event message supplier.
	 * 
	 * @return the default event message
	 */
	public static String defaultRequestEventMessage() {
		return "HTTP request";
	}

	/**
	 * A default error event message function.
	 * 
	 * @param t
	 *        the exception
	 * @return the error message to use
	 */
	public static String defaultRequestErrorEventMessage(Throwable t) {
		return switch (t) {
			case ResourceAccessException e -> format("Communication error: %s", e.getMessage());
			case RestClientResponseException e -> format("Invalid HTTP status returned: %s",
					e.getStatusCode());
			case OAuth2AuthorizationException e -> format("OAuth error: %s", e.getMessage());
			case UnknownContentTypeException e -> {
				if ( e.getStatusCode().is4xxClientError() ) {
					yield format("Invalid HTTP status returned (with unexpected Content-Type [%s]): %s",
							e.getContentType(), e.getStatusCode());
				}
				yield format("Invalid HTTP Content-Type returned: %s", e.getContentType());
			}
			default -> format("HTTP request error: %s", t);
		};
	}

	/**
	 * Make an HTTP request, with standard user event logging and exception
	 * handling.
	 * 
	 * @param <O>
	 *        the output body type
	 * @param reqProvider
	 *        the request provider
	 * @param responseType
	 *        the desired response type, or {@code Void.class} for no content
	 * @param context
	 *        a user-related context item, such as the user ID or a user-related
	 * @param runtimeData
	 *        optional runtime data entity or primary key
	 * @param eventMessageProvider
	 *        an event message supplier, for example
	 *        {@link #defaultRequestEventMessage()}
	 * @param errorEventMessageProvider
	 *        an error event message resolver, for example
	 *        {@link #defaultRequestErrorEventMessage(Throwable)}
	 * @return the HTTP response entity
	 */
	protected final <I extends @Nullable Object, O extends @Nullable Object> HttpExchange<I, O> exchange(
			final Supplier<RequestEntity<I>> reqProvider, final Class<O> responseType,
			final @Nullable Object context, final @Nullable Map<String, ?> runtimeData,
			final Supplier<String> eventMessageProvider,
			final Function<Throwable, String> errorEventMessageProvider) {
		// cache some log/event details
		final Long userId = contextUserId(context);
		final Object confId = (context instanceof Entity<?> e ? e.getId() : null);
		final String confIdDesc = (confId instanceof CompositeKey pk ? pk.ident()
				: confId != null ? confId.toString() : null);
		final String eventDescription = eventMessageProvider.get();

		final Map<String, Object> eventData = new LinkedHashMap<>(3);
		if ( confId instanceof UserRelatedCompositeKey<?> pk ) {
			CommonUserEvents.populateUserRelatedKeyEventParameters(pk, eventData);
		}

		final UserEventAppenderBiz eventAppender = (runtimeData != null
				&& runtimeData.get(USER_EVENT_APPENDER_RUNTIME) instanceof UserEventAppenderBiz b ? b
						: this.userEventAppenderBiz);

		List<String> tags = eventTags;
		String eventMsg = eventDescription;

		RequestEntity<I> req = null;
		try {
			req = reqProvider.get();

			if ( req.getMethod() != null ) {
				eventData.put(HTTP_METHOD_DATA_KEY, req.getMethod().toString());
			}
			eventData.put(HTTP_URI_DATA_KEY, maskedUri(req.getUrl()).toString());
			if ( req.getBody() != null ) {
				eventData.put(HTTP_BODY_DATA_KEY, req.getBody() instanceof String s ? s
						: JsonUtils.getTreeFromObject(req.getBody()));
			}

			validateRequest(req);

			final long startAt = clock.millis();
			ResponseEntity<O> result;
			try {
				result = send(req, responseType);
			} finally {
				eventData.put(CommonUserEvents.DURATION_DATA_KEY, clock.millis() - startAt);
			}

			eventData.put(HTTP_STATUS_CODE_DATA_KEY, result.getStatusCode().value());
			populateResponseBodyEventData(result, eventData);

			return new HttpExchange<>(req, result);
		} catch ( ResourceAccessException e ) {
			log.warn("[{}] for {} {} failed at [{}] because of a communication error: {}",
					eventDescription, (context != null ? context.getClass().getSimpleName() : null),
					confIdDesc, req != null ? req.getUrl() : null, e.getMessage());
			tags = errorEventTags;
			eventMsg = errorEventMessageProvider.apply(e);
			throw new RemoteServiceException("%s failed because of a communication error: %s"
					.formatted(eventDescription, e.getMessage()), e);
		} catch ( RestClientResponseException e ) {
			log.warn("[{}] for {} {} failed at [{}] because the HTTP status {} was returned.",
					eventDescription, (context != null ? context.getClass().getSimpleName() : null),
					confIdDesc, req != null ? req.getUrl() : null, e.getStatusCode());

			// try to capture response body
			try {
				String respBody = e.getResponseBodyAsString();
				if ( respBody.length() > USER_EVENT_MAX_RESPONSE_BODY_LENGTH ) {
					respBody = respBody.substring(0, USER_EVENT_MAX_RESPONSE_BODY_LENGTH);
				}
				eventData.put(HTTP_RESPONSE_BODY_DATA_KEY, respBody);
			} catch ( Exception e2 ) {
				// forget it, we don't need the drama
			}
			eventData.put(HTTP_STATUS_CODE_DATA_KEY, e.getStatusCode().value());
			tags = errorEventTags;
			eventMsg = errorEventMessageProvider.apply(e);
			throw new RemoteServiceException("%s failed because an invalid HTTP status was returned: %s"
					.formatted(eventDescription, e.getStatusCode()), e);
		} catch ( UnknownContentTypeException e ) {
			eventData.put(HTTP_STATUS_CODE_DATA_KEY, e.getStatusCode().value());
			tags = errorEventTags;
			eventMsg = errorEventMessageProvider.apply(e);
			if ( e.getStatusCode().is4xxClientError() ) {
				// we see some APIs return text/html on a 404, but our Accept might only expect something like JSON
				// so treat this more like a RestClientResponseException
				log.warn(
						"[{}] for {} {} failed at [{}] because the HTTP status {} was returned (with unexpected Content-Type [{}]).",
						eventDescription, (context != null ? context.getClass().getSimpleName() : null),
						confIdDesc, req != null ? req.getUrl() : null, e.getStatusCode(),
						e.getContentType());
				throw new RemoteServiceException(
						"%s failed because an invalid HTTP status (with unexpected Content-Type [%s]) was returned: %s"
								.formatted(eventDescription, e.getContentType(), e.getStatusCode()),
						HttpClientErrorException.create(e.getMessage(), e.getStatusCode(),
								e.getStatusText(),
								e.getResponseHeaders() != null ? e.getResponseHeaders()
										: new HttpHeaders(),
								e.getResponseBody(), null));
			} else {
				log.warn(
						"[{}] for {} {} failed at [{}] because the response Content-Type [{}] is not supported.",
						eventDescription, (context != null ? context.getClass().getSimpleName() : null),
						confIdDesc, req != null ? req.getUrl() : null, e.getContentType());
				throw new RemoteServiceException(
						"%s failed because the respones Content-Type is not supported: %s"
								.formatted(context, e.getContentType()),
						e);
			}
		} catch ( OAuth2AuthorizationException e ) {
			log.warn("[{}] for {} {} failed at [{}] because of an OAuth error: {}", eventDescription,
					(context != null ? context.getClass().getSimpleName() : null), confIdDesc,
					req != null ? req.getUrl() : null, e.getMessage());
			tags = errorEventTags;
			eventMsg = errorEventMessageProvider.apply(e);
			throw new RemoteServiceException("%s failed because of an authorization error: %s"
					.formatted(eventDescription, e.getMessage()), e);
		} catch ( RemoteServiceException e ) {
			// assume already logged
			throw e;
		} catch ( RuntimeException e ) {
			tags = errorEventTags;
			eventMsg = errorEventMessageProvider.apply(e);
			throw e;
		} finally {
			if ( responseLengthTracker != null && userId != null ) {
				long len = responseLengthTracker.get().get();
				log.debug("Tracked [{}] response body length for service [{}]: {}",
						req != null ? req.getUrl() : null, userServiceKey, len);
				if ( userServiceKey != null && userServiceAuditor != null ) {
					userServiceAuditor.auditUserService(userId, userServiceKey, (int) len);
				}
				eventData.put(HTTP_RESPONSE_BODY_LENGTH_DATA_KEY, len);
			}
			if ( userId != null ) {
				eventAppender.addEvent(userId, event(tags, eventMsg, getJSONString(eventData)));
			}
		}
	}

	@SuppressWarnings("unchecked")
	private <I extends @Nullable Object, O extends @Nullable Object> ResponseEntity<O> send(
			RequestEntity<I> req, Class<O> responseType) {
		final RestClient client = this.restClient;
		if ( client == null ) {
			return nonnull(restOps, "restOps").exchange(req, responseType);
		}
		final HttpHeaders reqHeaders = req.getHeaders();
		// @formatter:off
		final RestClient.RequestBodySpec spec = client
				.method(requireNonNullArgument(req.getMethod(), "method"))
				.uri(req.getUrl())
				.headers(h -> h.addAll(reqHeaders));
		// @formatter:on
		if ( !reqHeaders.containsHeader(HttpHeaders.ACCEPT) ) {
			List<MediaType> accept = acceptMediaTypes(responseType);
			if ( !accept.isEmpty() ) {
				spec.accept(accept.toArray(MediaType[]::new));
			}
		}
		final I body = req.getBody();
		if ( body != null ) {
			if ( req.getType() instanceof ParameterizedType type ) {
				spec.body(body, ParameterizedTypeReference.forType(type));
			} else {
				spec.body(body);
			}
		}
		final RestClient.ResponseSpec res = spec.retrieve();
		if ( responseType == Void.class ) {
			return (ResponseEntity<O>) res.toBodilessEntity();
		}
		return res.toEntity(responseType);
	}

	/**
	 * Get the {@code Accept} media types for a response type.
	 *
	 * <p>
	 * This lists the media types the default client message converters can read
	 * the response type from, as {@code RestTemplate} does.
	 * </p>
	 *
	 * @param responseType
	 *        the response type
	 * @return the media types, never {@code null}
	 * @since 2.3
	 */
	public static List<MediaType> acceptMediaTypes(Class<?> responseType) {
		return ACCEPT_MEDIA_TYPES.computeIfAbsent(responseType,
				type -> acceptMediaTypes(type, DEFAULT_MESSAGE_CONVERTERS));
	}

	/**
	 * Get the {@code Accept} media types for a response type, from a list of
	 * message converters.
	 *
	 * <p>
	 * This lists the media types the given message converters can read the
	 * response type from, as {@code RestTemplate} does with its own converters.
	 * Unlike {@link #acceptMediaTypes(Class)} the result is not cached.
	 * </p>
	 *
	 * @param responseType
	 *        the response type
	 * @param converters
	 *        the message converters, in the order the client uses them
	 * @return the media types, never {@code null}
	 * @throws IllegalArgumentException
	 *         if any argument is {@code null}
	 * @since 2.3
	 */
	public static List<MediaType> acceptMediaTypes(Class<?> responseType,
			Iterable<? extends HttpMessageConverter<?>> converters) {
		requireNonNullArgument(responseType, "responseType");
		requireNonNullArgument(converters, "converters");
		List<MediaType> result = new ArrayList<>(4);
		for ( HttpMessageConverter<?> converter : converters ) {
			if ( !canRead(converter, responseType) ) {
				continue;
			}
			for ( MediaType mediaType : converter.getSupportedMediaTypes(responseType) ) {
				if ( mediaType.getCharset() != null ) {
					mediaType = new MediaType(mediaType.getType(), mediaType.getSubtype());
				}
				if ( !result.contains(mediaType) ) {
					result.add(mediaType);
				}
			}
		}
		MimeTypeUtils.sortBySpecificity(result);
		return List.copyOf(result);
	}

	private static boolean canRead(HttpMessageConverter<?> converter, Type type) {
		if ( converter instanceof GenericHttpMessageConverter<?> c ) {
			return c.canRead(type, null, null);
		} else if ( converter instanceof SmartHttpMessageConverter<?> c ) {
			return c.canRead(ResolvableType.forType(type), null);
		} else if ( type instanceof Class<?> clazz ) {
			return converter.canRead(clazz, null);
		}
		return false;
	}

	/**
	 * Mask sensitive query parameter values.
	 * 
	 * <p>
	 * Any query parameters whose names are found in
	 * {@link #getSensitiveQueryParameterNames()} will have their associated
	 * value replaced by {@link #SENSITIVE_QUERY_PARAM_MASKED_VALUE}.
	 * </p>
	 * 
	 * @param uri
	 *        the URI to mask
	 * @return the masked URI
	 * @see #setSensitiveQueryParameterNames(Set)
	 * @since 2.1
	 */
	public URI maskedUri(URI uri) {
		if ( sensitiveQueryParameterNames == null || sensitiveQueryParameterNames.isEmpty()
				|| uri.getRawQuery() == null ) {
			return uri;
		}
		UriComponentsBuilder b = UriComponentsBuilder.fromUri(uri);
		MultiValueMap<String, String> queryParams = b.build(true).getQueryParams();
		MultiValueMap<String, String> maskedParams = null;
		for ( Entry<String, List<String>> e : queryParams.entrySet() ) {
			for ( String sensitiveName : sensitiveQueryParameterNames ) {
				if ( sensitiveName.compareToIgnoreCase(e.getKey()) == 0 ) {
					if ( maskedParams == null ) {
						maskedParams = new LinkedMultiValueMap<>(queryParams.size());
					}
					maskedParams.put(e.getKey(), List.of(SENSITIVE_QUERY_PARAM_MASKED_VALUE));
				}
			}
		}
		if ( maskedParams == null ) {
			return uri;
		}
		return b.replaceQueryParams(maskedParams).build(true).toUri();
	}

	private void populateResponseBodyEventData(ResponseEntity<?> result, Map<String, Object> eventData) {
		String respBody = result.hasBody() ? nonnull(result.getBody(), "result.body").toString() : null;
		if ( respBody == null ) {
			return;
		}
		if ( respBody.length() <= USER_EVENT_MAX_RESPONSE_BODY_LENGTH ) {
			eventData.put(HTTP_RESPONSE_BODY_DATA_KEY, result.getBody());
		}
	}

	private @Nullable Long contextUserId(@Nullable Object context) {
		final Long userId = switch (context) {
			case null -> null;
			case Long id -> id;
			case UserIdRelated u -> u.getUserId();
			default -> null;
		};
		if ( responseLengthTracker != null && userId != null ) {
			responseLengthTracker.get().set(0);
		}
		return userId;
	}

	private void validateRequest(RequestEntity<?> req) {
		if ( allowLocalHosts ) {
			return;
		}
		String host = req.getUrl().getHost();
		try {
			// check every address, as the HTTP client may connect to any of them
			for ( InetAddress addr : InetAddress.getAllByName(host) ) {
				if ( NetUtils.isInternalAddress(addr) ) {
					throw new IllegalArgumentException("Host [" + host + "] is not allowed");
				}
			}
		} catch ( UnknownHostException e ) {
			throw new IllegalArgumentException("Unknown host [" + host + "]");
		}
	}

	/**
	 * Get the error event tags.
	 * 
	 * @return the tags
	 */
	public final List<String> getErrorEventTags() {
		return errorEventTags;
	}

	/**
	 * Get the event tags.
	 * 
	 * @return the tags
	 */
	public final List<String> getEventTags() {
		return eventTags;
	}

	/**
	 * Get the REST operations.
	 *
	 * @return the REST operations
	 * @throws IllegalStateException
	 *         if created with a {@link RestClient}
	 * @deprecated since 2.3 for removal, for {@link #getRestClient()}
	 */
	@Deprecated(since = "2.3", forRemoval = true)
	public final RestOperations getRestOps() {
		final RestOperations ops = restOps;
		if ( ops == null ) {
			throw new IllegalStateException("Created with a RestClient, not a RestOperations");
		}
		return ops;
	}

	/**
	 * Get the REST client.
	 *
	 * <p>
	 * This is a copy of the client given to the constructor, with a response
	 * length tracking interceptor added.
	 * </p>
	 *
	 * @return the REST client, or {@code null} if created with a
	 *         {@link RestOperations}
	 * @since 2.3
	 */
	public final @Nullable RestClient getRestClient() {
		return restClient;
	}

	/**
	 * Get the user service key, for auditing.
	 * 
	 * @return the key
	 */
	public final @Nullable String getUserServiceKey() {
		return userServiceKey;
	}

	/**
	 * Set the user service key, for auditing.
	 * 
	 * @param userServiceKey
	 *        the key to set; requires
	 *        {@link #setUserServiceAuditor(UserServiceAuditor)} be configured
	 */
	public final void setUserServiceKey(@Nullable String userServiceKey) {
		this.userServiceKey = userServiceKey != null && !userServiceKey.isBlank() ? userServiceKey
				: null;
	}

	/**
	 * Get the user service auditor.
	 *
	 * @return the auditor, or {@code null}
	 */
	public final @Nullable UserServiceAuditor getUserServiceAuditor() {
		return userServiceAuditor;
	}

	/**
	 * Set the user service auditor.
	 *
	 * @param userServiceAuditor
	 *        the auditor to set, or {@code null}; requires
	 *        {@code #setUserServiceKey(String)} be configured
	 */
	public final void setUserServiceAuditor(@Nullable UserServiceAuditor userServiceAuditor) {
		this.userServiceAuditor = userServiceAuditor;
	}

	/**
	 * Get the HTTP cache.
	 *
	 * @return the cache
	 */
	public final @Nullable Cache<CachableRequestEntity, Result<?>> getHttpCache() {
		return httpCache;
	}

	/**
	 * Set the HTTP cache.
	 *
	 * @param httpCache
	 *        the cache to set
	 */
	public final void setHttpCache(@Nullable Cache<CachableRequestEntity, Result<?>> httpCache) {
		this.httpCache = httpCache;
	}

	/**
	 * Get the "allow local hosts" mode.
	 *
	 * @return {@code true} to allow HTTP requests to local hosts; defaults to
	 *         {@code false}
	 */
	public final boolean isAllowLocalHosts() {
		return allowLocalHosts;
	}

	/**
	 * Set the "allow local hosts" mode.
	 *
	 * <p>
	 * When {@code false}, a request is rejected if any address of its host is
	 * an internal address, as defined by {@link NetUtils}. This only checks the
	 * request URL: the HTTP client must also refuse to connect to internal
	 * addresses, for example with an
	 * {@link InternalAddressFilteringDnsResolver}, to cover redirects and
	 * addresses that change between this check and the connection.
	 * </p>
	 *
	 * @param allowLocalHosts
	 *        {@code true} to allow HTTP requests to local hosts
	 */
	public final void setAllowLocalHosts(boolean allowLocalHosts) {
		this.allowLocalHosts = allowLocalHosts;
	}

	/**
	 * Get the sensitive query parameter names.
	 * 
	 * @return the sensitive names, or {@code null}
	 * @since 2.1
	 */
	public final @Nullable Set<String> getSensitiveQueryParameterNames() {
		return sensitiveQueryParameterNames;
	}

	/**
	 * Set the sensitive query parameter names.
	 * 
	 * @param sensitiveQueryParameterNames
	 *        the names to set
	 * @since 2.1
	 */
	public final void setSensitiveQueryParameterNames(
			@Nullable Set<String> sensitiveQueryParameterNames) {
		this.sensitiveQueryParameterNames = sensitiveQueryParameterNames;
	}

}
