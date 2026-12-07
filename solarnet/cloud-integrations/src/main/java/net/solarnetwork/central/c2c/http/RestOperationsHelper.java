/* ==================================================================
 * RestOperationsHelper.java - 7/10/2024 8:18:33 am
 *
 * Copyright 2024 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.c2c.http;

import static net.solarnetwork.central.c2c.biz.CloudIntegrationService.CONTENT_PROCESSED_AUDIT_SERVICE;
import static net.solarnetwork.util.ObjectUtils.requireNonNullArgument;
import java.net.URI;
import java.time.Clock;
import java.time.InstantSource;
import java.util.List;
import java.util.Set;
import java.util.function.BiFunction;
import java.util.function.Function;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.springframework.core.retry.RetryException;
import org.springframework.core.retry.RetryOperations;
import org.springframework.core.retry.Retryable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.RequestEntity;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.security.crypto.encrypt.TextEncryptor;
import org.springframework.web.client.RestClient;
import net.solarnetwork.central.biz.UserEventAppenderBiz;
import net.solarnetwork.central.c2c.domain.CloudIntegrationsConfigurationEntity;
import net.solarnetwork.central.common.http.BasicHttpOperations;
import net.solarnetwork.central.common.http.HttpExchange;
import net.solarnetwork.central.domain.UserRelatedCompositeKey;
import net.solarnetwork.codec.jackson.JsonUtils;
import net.solarnetwork.service.RemoteServiceException;

/**
 * Helper for HTTP interactions using {@link RestClient}.
 *
 * @author matt
 * @version 2.2
 */
public class RestOperationsHelper extends BasicHttpOperations {

	/** A JSON media type list, suitable for an HTTP Accept header. */
	public static final List<MediaType> ACCEPT_JSON = List.of(MediaType.APPLICATION_JSON);

	/** The sensitive key encryptor. */
	protected final TextEncryptor encryptor;

	/** The sensitive key provider. */
	protected final Function<String, @Nullable Set<String>> sensitiveKeyProvider;

	private @Nullable RetryOperations retryOps;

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
	 * @param encryptor
	 *        the sensitive key encryptor
	 * @param sensitiveKeyProvider
	 *        the sensitive key provider
	 * @throws IllegalArgumentException
	 *         if any argument is {@code null}
	 */
	public RestOperationsHelper(Logger log, UserEventAppenderBiz userEventAppenderBiz,
			RestClient restClient, List<String> errorEventTags, TextEncryptor encryptor,
			Function<String, @Nullable Set<String>> sensitiveKeyProvider) {
		this(Clock.systemUTC(), log, userEventAppenderBiz, restClient, errorEventTags, encryptor,
				sensitiveKeyProvider);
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
	 * @param restClient
	 *        the REST client; a copy that reads JSON with
	 *        {@link JsonUtils#JSON_OBJECT_MAPPER} is used
	 * @param errorEventTags
	 *        the error event tags
	 * @param encryptor
	 *        the sensitive key encryptor
	 * @param sensitiveKeyProvider
	 *        the sensitive key provider
	 * @throws IllegalArgumentException
	 *         if any argument is {@code null}
	 */
	public RestOperationsHelper(InstantSource clock, Logger log,
			UserEventAppenderBiz userEventAppenderBiz, RestClient restClient,
			List<String> errorEventTags, TextEncryptor encryptor,
			Function<String, @Nullable Set<String>> sensitiveKeyProvider) {
		super(clock, log, userEventAppenderBiz, jsonObjectMapperClient(restClient), errorEventTags);
		this.encryptor = requireNonNullArgument(encryptor, "encryptor");
		this.sensitiveKeyProvider = requireNonNullArgument(sensitiveKeyProvider, "sensitiveKeyProvider");
		setUserServiceKey(CONTENT_PROCESSED_AUDIT_SERVICE);
	}

	/**
	 * Copy a client to read JSON with {@link JsonUtils#JSON_OBJECT_MAPPER}.
	 *
	 * <p>
	 * That mapper reads floating point numbers as {@code BigDecimal}, so
	 * response values keep their exact decimal form.
	 * </p>
	 *
	 * @param restClient
	 *        the client to copy
	 * @return the new client
	 * @throws IllegalArgumentException
	 *         if {@code restClient} is {@code null}
	 */
	private static RestClient jsonObjectMapperClient(RestClient restClient) {
		// @formatter:off
		return requireNonNullArgument(restClient, "restClient").mutate()
				.configureMessageConverters(c -> c.withJsonConverter(
						new JacksonJsonHttpMessageConverter(JsonUtils.JSON_OBJECT_MAPPER)))
				.build();
		// @formatter:on
	}

	/**
	 * Make an HTTP GET request.
	 *
	 * @param <R>
	 *        the HTTP response type
	 * @param <C>
	 *        the configuration type
	 * @param <K>
	 *        the configuration primary key type
	 * @param <T>
	 *        the result type
	 * @param description
	 *        a description of the operation, for example "List sites"
	 * @param configuration
	 *        the integration making the request on behalf of
	 * @param responseType
	 *        the HTTP response type
	 * @param setup
	 *        function to customize the HTTP request headers, for example to
	 *        populate authorization values
	 * @param handler
	 *        function to parse the HTTP response
	 * @return the parsed response object
	 * @throws IllegalArgumentException
	 *         if {@code integration} is {@code null}
	 */
	public <R, C extends CloudIntegrationsConfigurationEntity<C, K>, K extends UserRelatedCompositeKey<K>, T extends @Nullable Object> T httpGet(
			String description, C configuration, Class<R> responseType, Function<HttpHeaders, URI> setup,
			BiFunction<RequestEntity<Void>, ResponseEntity<R>, T> handler) {
		return http(description, HttpMethod.GET, null, configuration, responseType, setup, handler);
	}

	/**
	 * Make an HTTP request.
	 *
	 * <p>
	 * If {@link #getRetryOps()} is configured then it will be used to retry the
	 * HTTP request using its retry policy.
	 * </p>
	 *
	 * @param <B>
	 *        the HTTP request body type
	 * @param <R>
	 *        the HTTP response type
	 * @param <C>
	 *        the configuration type
	 * @param <K>
	 *        the configuration primary key type
	 * @param <T>
	 *        the result type
	 * @param description
	 *        a description of the operation, for example "List sites"
	 * @param method
	 *        the HTTP method
	 * @param body
	 *        the optional request body content
	 * @param configuration
	 *        the integration making the request on behalf of
	 * @param responseType
	 *        the HTTP response type
	 * @param setup
	 *        function to customize the HTTP request headers, for example to
	 *        populate authorization values
	 * @param handler
	 *        function to parse the HTTP response
	 * @return the parsed response object
	 * @throws IllegalArgumentException
	 *         if {@code integration} is {@code null}
	 * @since 1.2
	 */
	public <B extends @Nullable Object, R, C extends CloudIntegrationsConfigurationEntity<C, K>, K extends UserRelatedCompositeKey<K>, T extends @Nullable Object> T http(
			String description, HttpMethod method, @Nullable B body, C configuration,
			Class<R> responseType, Function<HttpHeaders, URI> setup,
			BiFunction<RequestEntity<B>, ResponseEntity<R>, T> handler) {
		requireNonNullArgument(configuration, "configuration");

		final var task = new Retryable<T>() {

			@Override
			public String getName() {
				return description;
			}

			@Override
			public T execute() throws Throwable {
				@SuppressWarnings("unchecked")
				final HttpExchange<B, R> res = exchange(() -> {
					// resolve URI and headers
					final var headers = new HttpHeaders();
					final URI uri = setup.apply(headers);
					final RequestEntity.BodyBuilder reqBuilder = RequestEntity.method(method, uri)
							.headers(headers);
					if ( body == null ) {
						return (RequestEntity<B>) reqBuilder.build();
					}
					return reqBuilder.body(body);
				}, responseType, configuration, null, () -> description,
						BasicHttpOperations::defaultRequestErrorEventMessage);
				return handler.apply(res.request(), res.response());
			}

		};

		final RetryOperations ops = getRetryOps();
		try {
			if ( ops == null ) {
				// do it
				return task.execute();
			} else {
				return ops.execute(task);
			}
		} catch ( RetryException e ) {
			Throwable t = e.getLastException();
			String msg = "Giving up [%s] after %d %s; last exception: %s".formatted(task.getName(),
					e.getRetryCount() + 1, e.getRetryCount() > 1 ? "tries" : "try", t.getMessage());
			throw new RemoteServiceException(msg, t);
		} catch ( RemoteServiceException e ) {
			throw e;
		} catch ( Throwable e ) {
			throw new RemoteServiceException(
					"Failed to execute [%s]: %s".formatted(task.getName(), e.getMessage()), e);
		}
	}

	/**
	 * Get a retry API.
	 *
	 * @return the retry API
	 * @since 2.1
	 */
	public @Nullable RetryOperations getRetryOps() {
		return retryOps;
	}

	/**
	 * Set a retry API.
	 *
	 * @param retryOps
	 *        the retry API to set
	 * @since 2.1
	 */
	public void setRetryOps(@Nullable RetryOperations retryOps) {
		this.retryOps = retryOps;
	}

}
