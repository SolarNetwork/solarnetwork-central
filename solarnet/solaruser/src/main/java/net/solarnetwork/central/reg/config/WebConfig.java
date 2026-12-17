/* ==================================================================
 * WebConfig.java - 9/10/2021 3:20:51 PM
 *
 * Copyright 2021 SolarNetwork.net Dev Team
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

import static net.solarnetwork.central.reg.config.ContentCachingServiceConfig.QUERY_CACHE;
import static net.solarnetwork.central.reg.config.ContentCachingServiceConfig.QUERY_CACHING_SERVICE;
import static net.solarnetwork.central.reg.config.RateLimitConfig.RATE_LIMIT;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.task.AsyncTaskExecutor;
import org.springframework.format.FormatterRegistry;
import org.springframework.format.datetime.standard.TemporalAccessorParser;
import org.springframework.format.datetime.standard.TemporalAccessorPrinter;
import org.springframework.http.HttpHeaders;
import org.springframework.http.converter.ByteArrayHttpMessageConverter;
import org.springframework.http.converter.HttpMessageConverters.ServerBuilder;
import org.springframework.http.converter.ResourceHttpMessageConverter;
import org.springframework.http.converter.cbor.JacksonCborHttpMessageConverter;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.session.config.SessionRepositoryCustomizer;
import org.springframework.session.jdbc.JdbcIndexedSessionRepository;
import org.springframework.session.jdbc.PostgreSqlJdbcIndexedSessionRepositoryCustomizer;
import org.springframework.stereotype.Controller;
import org.springframework.util.unit.DataSize;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.multipart.commons.CommonsMultipartResolver;
import org.springframework.web.servlet.HandlerExceptionResolver;
import org.springframework.web.servlet.config.annotation.AsyncSupportConfigurer;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import io.github.bucket4j.BucketConfiguration;
import io.github.bucket4j.distributed.proxy.ProxyManager;
import net.solarnetwork.central.datum.support.GeneralDatumMapPropertySerializer;
import net.solarnetwork.central.support.DelegatingParser;
import net.solarnetwork.central.support.InstantFormatter;
import net.solarnetwork.central.web.OpenApiDocsController;
import net.solarnetwork.central.web.PingController;
import net.solarnetwork.central.web.support.ContentCachingFilter;
import net.solarnetwork.central.web.support.ContentCachingService;
import net.solarnetwork.central.web.support.RateLimitingFilter;
import net.solarnetwork.central.web.support.WebServiceControllerSupport;
import net.solarnetwork.central.web.support.WebServiceErrorAttributes;
import net.solarnetwork.central.web.support.WebServiceGlobalControllerSupport;
import net.solarnetwork.codec.BindingResultSerializer;
import net.solarnetwork.codec.PropertySerializer;
import net.solarnetwork.codec.PropertySerializerRegistrar;
import net.solarnetwork.codec.TimeZonePropertySerializer;
import net.solarnetwork.security.http.sig.ContentDigest;
import net.solarnetwork.security.http.sig.HttpSignatureFields;
import net.solarnetwork.service.PingTest;
import net.solarnetwork.util.DateUtils;
import net.solarnetwork.web.jakarta.security.WebConstants;
import net.solarnetwork.web.jakarta.support.JSONView;
import net.solarnetwork.web.jakarta.support.SimpleCsvHttpMessageConverter;
import net.solarnetwork.web.jakarta.support.SimpleXmlHttpMessageConverter;
import net.solarnetwork.web.jakarta.support.SimpleXmlView;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.dataformat.cbor.CBORMapper;

/**
 * Web layer configuration.
 *
 * @author matt
 * @version 2.3
 */
@Configuration
@Import({ WebServiceErrorAttributes.class, WebServiceControllerSupport.class,
		WebServiceGlobalControllerSupport.class })
public class WebConfig implements WebMvcConfigurer {

	@Autowired
	private AsyncTaskExecutor taskExecutor;

	@Value("${app.query-cache.filter.lock-pool-capacity:128}")
	private int lockPoolCapacity = 128;

	@Autowired(required = false)
	@Qualifier(QUERY_CACHE)
	private ContentCachingService contentCachingService;

	@Autowired
	private JsonMapper jsonMapper;

	@Autowired
	@Qualifier(JsonConfig.CBOR_MAPPER)
	private CBORMapper cborMapper;

	@Override
	public void configureAsyncSupport(AsyncSupportConfigurer configurer) {
		configurer.setTaskExecutor(taskExecutor);
	}

	@Controller
	@RequestMapping("/ping")
	static class SolarUserPingController extends PingController {

		public SolarUserPingController(List<PingTest> tests) {
			super(tests);
		}

	}

	/**
	 * Serve the OpenAPI document generated by the tests, at {@code /api-docs}.
	 *
	 * @since 2.3
	 */
	@Controller
	@RequestMapping(OpenApiDocsController.DEFAULT_PATH)
	static class SolarUserOpenApiDocsController extends OpenApiDocsController {

		public SolarUserOpenApiDocsController() {
			super(new ClassPathResource(DEFAULT_RESOURCE_PATH));
		}

	}

	@Override
	public void addFormatters(FormatterRegistry registry) {
		registry.addFormatterForFieldType(LocalDateTime.class,
				new TemporalAccessorPrinter(DateUtils.ISO_DATE_OPT_TIME_OPT_MILLIS_ALT_UTC),
				new DelegatingParser<>(
						new TemporalAccessorParser(LocalDateTime.class,
								DateUtils.ISO_DATE_OPT_TIME_OPT_MILLIS_UTC),
						new TemporalAccessorParser(LocalDateTime.class,
								DateUtils.ISO_DATE_OPT_TIME_OPT_MILLIS_ALT_UTC)));
		registry.addFormatterForFieldType(Instant.class,
				new InstantFormatter(DateUtils.ISO_DATE_OPT_TIME_OPT_MILLIS_ALT_UTC,
						DateUtils.ISO_DATE_OPT_TIME_OPT_MILLIS_UTC, DateUtils.ISO_DATE_TIME_ALT_UTC,
						DateTimeFormatter.ISO_INSTANT, DateTimeFormatter.ISO_DATE_TIME));
	}

	@Bean
	public SimpleXmlView xml() {
		SimpleXmlView view = new SimpleXmlView();
		view.setContentType("text/xml;charset=UTF-8");
		view.setPropertySerializerRegistrar(propertySerializerRegistrar());
		view.setClassNamesAllowedForNesting(Set.of("net.solarnetwork"));
		return view;
	}

	@Bean
	public JSONView json() {
		JSONView view = new JSONView();
		view.setContentType("application/json;charset=UTF-8");
		view.setPropertySerializerRegistrar(propertySerializerRegistrar());
		view.setIncludeParentheses(false);
		return view;
	}

	@Bean
	public SessionRepositoryCustomizer<JdbcIndexedSessionRepository> sessionRepositoryCustomizer() {
		return new PostgreSqlJdbcIndexedSessionRepositoryCustomizer();
	}

	@Bean
	public TimeZonePropertySerializer timeZonePropertySerializer() {
		return new TimeZonePropertySerializer();
	}

	@Bean
	public BindingResultSerializer bindingResultSerializer() {
		return new BindingResultSerializer();
	}

	@Bean
	public PropertySerializerRegistrar propertySerializerRegistrar() {
		final PropertySerializerRegistrar reg = new PropertySerializerRegistrar();

		final GeneralDatumMapPropertySerializer generalDatumMapSerializer = new GeneralDatumMapPropertySerializer();

		final Map<String, PropertySerializer> classSerializers = new LinkedHashMap<>(4);
		classSerializers.put("sun.util.calendar.ZoneInfo", timeZonePropertySerializer());
		classSerializers.put("org.springframework.validation.BeanPropertyBindingResult",
				bindingResultSerializer());
		classSerializers.put("net.solarnetwork.domain.datum.GeneralDatum", generalDatumMapSerializer);
		classSerializers.put("net.solarnetwork.central.datum.v2.domain.ObjectDatum",
				generalDatumMapSerializer);
		reg.setClassSerializers(classSerializers);

		return reg;
	}

	@Override
	public void configureMessageConverters(ServerBuilder builder) {
		var csv = new SimpleCsvHttpMessageConverter();
		csv.setPropertySerializerRegistrar(propertySerializerRegistrar());

		var xml = new SimpleXmlHttpMessageConverter();
		xml.setClassNamesAllowedForNesting(Set.of("net.solarnetwork"));
		xml.setPropertySerializerRegistrar(propertySerializerRegistrar());

		var json = new JacksonJsonHttpMessageConverter(jsonMapper);
		var cbor = new JacksonCborHttpMessageConverter(cborMapper);

		// NOTE json added twice because custom converters ordered BEFORE
		// the "default" converters like withJsonConverter(); to avoid instantiating
		// another JSON converter but have JSON handled before CSV, we add both
		// via withJsonConverter() then addCustomConverter().

		// NOTE byte[] and Resource converters added first so a byte[] or Resource
		// response body, such as the OpenAPI document, is written as-is; the JSON
		// converter would otherwise write a byte[] as a Base64 string and a Resource
		// as an object of its properties

		// @formatter:off
		builder.withJsonConverter(json)
				.withCborConverter(cbor)
				.addCustomConverter(new ByteArrayHttpMessageConverter())
				.addCustomConverter(new ResourceHttpMessageConverter())
				.addCustomConverter(json)
				.addCustomConverter(csv)
				.addCustomConverter(xml);
		// @formatter:on
	}

	@Bean(autowireCandidate = false)
	@ConditionalOnBean(name = QUERY_CACHING_SERVICE)
	@ConfigurationProperties(prefix = "app.query-cache.filter")
	public ContentCachingFilter contentCachingFilter() {
		return new ContentCachingFilter(contentCachingService, lockPoolCapacity);
	}

	@Bean
	@ConditionalOnBean(name = QUERY_CACHING_SERVICE)
	public PingTest contentCachingFilterPingTest() {
		return contentCachingFilter();
	}

	@Bean
	@ConditionalOnBean(name = QUERY_CACHING_SERVICE)
	public FilterRegistrationBean<ContentCachingFilter> contentCachingFilterRegistration() {
		FilterRegistrationBean<ContentCachingFilter> reg = new FilterRegistrationBean<>();
		reg.setOrder(0);
		reg.setFilter(contentCachingFilter());
		// @formatter:off
		reg.addUrlPatterns(
				"/api/v1/sec/datum/auxiliary",
				"/api/v1/sec/nodes",
				"/api/v1/sec/user/auth-tokens",
				"/api/v1/sec/user/auth-tokens/find"
		);
		// @formatter:on
		return reg;
	}

	@Bean
	@Profile(RATE_LIMIT)
	public FilterRegistrationBean<RateLimitingFilter> rateLimitFilterRegistration(
			@Qualifier(RATE_LIMIT) ProxyManager<Long> proxyManager,
			@Qualifier(RATE_LIMIT) Supplier<BucketConfiguration> configurationProvider,
			@Value("${app.web.rate-limit.key-prefix:}") String keyPrefix,
			HandlerExceptionResolver handlerExceptionResolver) {
		var filter = new RateLimitingFilter(proxyManager, configurationProvider, keyPrefix);
		filter.setExceptionResolver(handlerExceptionResolver);
		FilterRegistrationBean<RateLimitingFilter> reg = new FilterRegistrationBean<>();
		reg.setOrder(1);
		reg.setFilter(filter);
		// @formatter:off
		reg.addUrlPatterns(
				"/api/*"
				);
		// @formatter:on
		return reg;
	}

	@Override
	public void addCorsMappings(CorsRegistry registry) {
		// allow cross-origin access only to the API, without credentials, as it is authenticated
		// by the Authorization header; the cookie-based browser UI is same-origin only
		// @formatter:off
		registry.addMapping("/api/**")
			.allowedOrigins(CorsConfiguration.ALL)
			.maxAge(TimeUnit.HOURS.toSeconds(24))
			.allowedMethods("GET", "HEAD", "POST", "PUT", "DELETE", "OPTIONS", "PATCH")
			.allowedHeaders(
					  HttpHeaders.AUTHORIZATION
					, ContentDigest.CONTENT_DIGEST_HEADER
					, "Content-MD5"
					, HttpHeaders.CONTENT_TYPE
					, "Digest"
					, HttpSignatureFields.SIGNATURE_HEADER
					, HttpSignatureFields.SIGNATURE_INPUT_HEADER
					, WebConstants.HEADER_DATE
			)
			.exposedHeaders(
					  HttpSignatureFields.ACCEPT_SIGNATURE_HEADER
					, WebConstants.HEADER_ERROR_MESSAGE
			)
			;

		// allow cross-origin access to the OpenAPI document, for API explorer sites
		registry.addMapping(OpenApiDocsController.DEFAULT_PATH)
			.allowedOrigins(CorsConfiguration.ALL)
			.maxAge(TimeUnit.HOURS.toSeconds(24))
			.allowedMethods("GET", "HEAD", "OPTIONS")
			;
		// @formatter:on
	}

	@Bean
	public CommonsMultipartResolver multipartResolver(
			@Value("${spring.servlet.multipart.max-file-size:10MB}") DataSize maxFileSize,
			@Value("${spring.servlet.multipart.max-request-size:10MB}") DataSize maxRequestSize,
			@Value("${spring.servlet.multipart.file-size-threshold:1MB}") DataSize fileSizeThreshold) {
		CommonsMultipartResolver multipartResolver = new CommonsMultipartResolver();
		multipartResolver.setMaxUploadSize(maxRequestSize.toBytes());
		multipartResolver.setMaxUploadSizePerFile(maxFileSize.toBytes());
		multipartResolver.setMaxInMemorySize((int) fileSizeThreshold.toBytes());
		return multipartResolver;
	}

}
