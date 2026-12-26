/* ==================================================================
 * SecurityTokenAuthenticationFilter_ContainerTests.java - 27/12/2026 6:58:20 am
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

package net.solarnetwork.central.security.web.test;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.BDDAssertions.entry;
import static org.assertj.core.api.BDDAssertions.then;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.apache.catalina.Context;
import org.apache.catalina.startup.Tomcat;
import org.apache.commons.codec.digest.DigestUtils;
import org.apache.tomcat.util.descriptor.web.FilterDef;
import org.apache.tomcat.util.descriptor.web.FilterMap;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.util.AntPathMatcher;
import org.springframework.util.unit.DataSize;
import org.springframework.web.filter.CharacterEncodingFilter;
import jakarta.servlet.Filter;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import net.solarnetwork.central.security.web.SecurityTokenAuthenticationFilter;
import net.solarnetwork.central.security.web.config.FormContentFilterConfig;
import net.solarnetwork.central.security.web.config.SecurityTokenFilterSettings;
import net.solarnetwork.security.AuthorizationUtils;
import net.solarnetwork.security.Snws2AuthorizationBuilder;
import net.solarnetwork.security.http.sig.ContentDigest;
import net.solarnetwork.security.http.sig.HttpSignatureBuilder;
import net.solarnetwork.security.http.sig.HttpSignatureFields;
import net.solarnetwork.security.http.sig.SignatureComponent;
import net.solarnetwork.web.jakarta.security.HttpSignatureAuthenticationEntryPoint;
import net.solarnetwork.web.jakarta.security.WebConstants;

/**
 * Test cases for the {@link SecurityTokenAuthenticationFilter} class running in
 * a servlet container.
 *
 * <p>
 * A container parses form parameters from the request content, so they depend
 * on what the filter does with that content. A mock request keeps its
 * parameters apart from its content, and can not show this.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
public class SecurityTokenAuthenticationFilter_ContainerTests {

	private static final String TEST_AUTH_TOKEN = "12345678901234567890";
	private static final String TEST_PASSWORD = "lsdjfpse9jfoeijfe09j";
	private static final String TEST_PATH = "/mock/path/here";
	private static final String FORM = "nodeIds=901%2C902&archived=false&name=caf%C3%A9+%26+bar";
	private static final String FORM_TYPE = MediaType.APPLICATION_FORM_URLENCODED_VALUE;
	private static final int MAX_BODY_SIZE = 1024;

	@TempDir
	private Path tmpDir;

	private SecurityTokenFilterSettings settings;
	private Tomcat tomcat;
	private HttpClient client;

	/** The parameters seen by the servlet, if the request made it that far. */
	private volatile @Nullable Map<String, List<String>> parameters;

	/** The content seen by the servlet, if the request made it that far. */
	private volatile @Nullable String content;

	@BeforeEach
	public void setup() throws Exception {
		settings = new SecurityTokenFilterSettings();
		settings.setMaxRequestBodySize(DataSize.ofBytes(MAX_BODY_SIZE));

		final var user = new User(TEST_AUTH_TOKEN, TEST_PASSWORD,
				List.of(new SimpleGrantedAuthority("ROLE_TEST")));
		final var filter = new SecurityTokenAuthenticationFilter(username -> user,
				new HttpSignatureAuthenticationEntryPoint(settings.getHttpSignatures()), null,
				new AntPathMatcher(), "/mock", settings);

		tomcat = new Tomcat();
		tomcat.setBaseDir(tmpDir.toString());
		tomcat.setPort(0);
		tomcat.getConnector();

		final Context context = tomcat.addContext("", tmpDir.toString());
		Tomcat.addServlet(context, "test", new RecordingServlet());
		context.addServletMappingDecoded("/*", "test");

		// Spring Boot adds the same encoding filter to the apps
		final var formConfig = new FormContentFilterConfig();
		addFilter(context, "encoding", new CharacterEncodingFilter(UTF_8.name(), true));
		addFilter(context, "form", formConfig.formContentFilter());
		addFilter(context, "auth", filter);
		addFilter(context, "httpSignatureForm",
				formConfig.httpSignatureFormContentFilterRegistration().getFilter());

		tomcat.start();
		client = HttpClient.newHttpClient();
	}

	private static void addFilter(Context context, String name, Filter filter) {
		final var filterDef = new FilterDef();
		filterDef.setFilterName(name);
		filterDef.setFilter(filter);
		context.addFilterDef(filterDef);
		final var filterMap = new FilterMap();
		filterMap.setFilterName(name);
		filterMap.addURLPattern("/*");
		context.addFilterMap(filterMap);
	}

	@AfterEach
	public void teardown() throws Exception {
		client.close();
		tomcat.stop();
		tomcat.destroy();
	}

	private final class RecordingServlet extends HttpServlet {

		private static final long serialVersionUID = 1L;

		@Override
		protected void service(HttpServletRequest req, HttpServletResponse resp) throws IOException {
			final var params = new LinkedHashMap<String, List<String>>();
			req.getParameterMap().forEach((k, v) -> params.put(k, List.of(v)));
			parameters = params;
			content = new String(req.getInputStream().readAllBytes(), UTF_8);
		}

	}

	private String host() {
		return "localhost:" + tomcat.getConnector().getLocalPort();
	}

	private int send(@Nullable String query, String contentType, String body,
			Map<String, String> headers) throws IOException, InterruptedException {
		return send("POST", query, contentType, body, headers);
	}

	private int send(String method, @Nullable String query, String contentType, String body,
			Map<String, String> headers) throws IOException, InterruptedException {
		final var req = HttpRequest.newBuilder(uri(query)).timeout(Duration.ofSeconds(10))
				.header(HttpHeaders.CONTENT_TYPE, contentType)
				.method(method, HttpRequest.BodyPublishers.ofString(body));
		headers.forEach(req::header);
		return client.send(req.build(), HttpResponse.BodyHandlers.discarding()).statusCode();
	}

	private URI uri(@Nullable String query) {
		return URI.create("http://" + host() + TEST_PATH + (query != null ? "?" + query : ""));
	}

	private Map<String, String> httpSignature(@Nullable String query, String contentType, String body,
			boolean derivedSigningKey) {
		return httpSignature("POST", query, contentType, body, derivedSigningKey);
	}

	private Map<String, String> httpSignature(String method, @Nullable String query, String contentType,
			String body, boolean derivedSigningKey) {
		final String digest = ContentDigest.fieldValue(ContentDigest.SHA_256, body.getBytes(UTF_8));
		final var components = new ArrayList<String>(
				List.of(SignatureComponent.METHOD, SignatureComponent.AUTHORITY, SignatureComponent.PATH,
						"content-type", "content-digest"));
		if ( query != null ) {
			components.add(SignatureComponent.QUERY);
		}
		// @formatter:off
		final HttpSignatureBuilder builder = new HttpSignatureBuilder(TEST_AUTH_TOKEN)
				.label("sn")
				.tag("solarnetwork")
				.created(Instant.now())
				.derivedSigningKey(derivedSigningKey)
				.method(method)
				.uri(uri(query).toString())
				.header(HttpHeaders.CONTENT_TYPE, contentType)
				.header(ContentDigest.CONTENT_DIGEST_HEADER, digest)
				.covered(components.toArray(String[]::new))
				;
		// @formatter:on
		return Map.of(ContentDigest.CONTENT_DIGEST_HEADER, digest,
				HttpSignatureFields.SIGNATURE_INPUT_HEADER, builder.signatureInputHeaderValue(),
				HttpSignatureFields.SIGNATURE_HEADER, builder.signatureHeaderValue(TEST_PASSWORD));
	}

	private Snws2AuthorizationBuilder snws2(Instant date, String contentType) {
		return snws2(HttpMethod.POST.name(), date, contentType);
	}

	private Snws2AuthorizationBuilder snws2(String method, Instant date, String contentType) {
		// @formatter:off
		return new Snws2AuthorizationBuilder(TEST_AUTH_TOKEN)
				.date(date)
				.useSnDate(true)
				.method(method)
				.host(host())
				.path(TEST_PATH)
				.header(HttpHeaders.CONTENT_TYPE, contentType)
				;
		// @formatter:on
	}

	private static String snDate(Instant date) {
		return AuthorizationUtils.AUTHORIZATION_DATE_HEADER_FORMATTER.format(date);
	}

	private void thenFormReceived(int status) {
		// @formatter:off
		then(status)
			.as("Request authenticated")
			.isEqualTo(HttpStatus.OK.value())
			;
		then(parameters)
			.as("Form parameters available to servlet")
			.containsExactly(
				entry("nodeIds", List.of("901,902")),
				entry("archived", List.of("false")),
				entry("name", List.of("caf\u00e9 & bar"))
			)
			;
		// @formatter:on
	}

	@Test
	public void httpSignature_form() throws Exception {
		// WHEN
		final int status = send(null, FORM_TYPE, FORM, httpSignature(null, FORM_TYPE, FORM, true));

		// THEN
		thenFormReceived(status);
	}

	@Test
	public void httpSignature_form_directSecretKey() throws Exception {
		// WHEN
		final int status = send(null, FORM_TYPE, FORM, httpSignature(null, FORM_TYPE, FORM, false));

		// THEN
		thenFormReceived(status);
	}

	@Test
	public void httpSignature_form_withQuery() throws Exception {
		// GIVEN
		final String query = "nodeIds=1&q=2";
		final String type = FORM_TYPE + ";charset=UTF-8";

		// WHEN
		final int status = send(query, type, FORM, httpSignature(query, type, FORM, true));

		// THEN
		// @formatter:off
		then(status)
			.as("Request authenticated")
			.isEqualTo(HttpStatus.OK.value())
			;
		then(parameters)
			.as("Query parameters come before form parameters, as when the container parses both")
			.containsExactly(
				entry("nodeIds", List.of("1", "901,902")),
				entry("q", List.of("2")),
				entry("archived", List.of("false")),
				entry("name", List.of("caf\u00e9 & bar"))
			)
			;
		// @formatter:on
	}

	@Test
	public void httpSignature_form_tampered() throws Exception {
		// WHEN
		final int status = send(null, FORM_TYPE, FORM.replace("902", "903"),
				httpSignature(null, FORM_TYPE, FORM, true));

		// THEN
		// @formatter:off
		then(status)
			.as("Form that does not match the signed digest is refused")
			.isEqualTo(HttpStatus.UNAUTHORIZED.value())
			;
		then(parameters)
			.as("Request does not reach servlet")
			.isNull()
			;
		// @formatter:on
	}

	@Test
	public void httpSignature_form_malformed() throws Exception {
		// GIVEN
		final String form = "nodeIds=901&archived=%zz";

		// WHEN
		final int status = send(null, FORM_TYPE, form, httpSignature(null, FORM_TYPE, form, true));

		// THEN
		// @formatter:off
		then(status)
			.as("Form that cannot be parsed is refused")
			.isEqualTo(HttpStatus.UNAUTHORIZED.value())
			;
		then(parameters)
			.as("Request does not reach servlet")
			.isNull()
			;
		// @formatter:on
	}

	@Test
	public void httpSignature_form_tooLarge() throws Exception {
		// GIVEN
		final String form = "a=" + "x".repeat(MAX_BODY_SIZE);

		// WHEN
		final int status = send(null, FORM_TYPE, form, httpSignature(null, FORM_TYPE, form, true));

		// THEN
		// @formatter:off
		then(status)
			.as("Form over the maximum body size is refused")
			.isGreaterThanOrEqualTo(HttpStatus.BAD_REQUEST.value())
			;
		then(parameters)
			.as("Request does not reach servlet")
			.isNull()
			;
		// @formatter:on
	}

	@Test
	public void httpSignature_multipart() throws Exception {
		// GIVEN
		final String type = MediaType.MULTIPART_FORM_DATA_VALUE + "; boundary=abc";
		final String body = """
				--abc\r
				Content-Disposition: form-data; name="foo"\r
				\r
				bar\r
				--abc--\r
				""";

		// WHEN
		final int status = send(null, type, body, httpSignature(null, type, body, true));

		// THEN
		// @formatter:off
		then(status)
			.as("Request authenticated")
			.isEqualTo(HttpStatus.OK.value())
			;
		then(parameters)
			.as("Multipart content is not parsed as parameters")
			.isEmpty()
			;
		then(content)
			.as("Multipart content is available for the application to parse")
			.isEqualTo(body)
			;
		// @formatter:on
	}

	@Test
	public void snws2_form() throws Exception {
		// GIVEN
		final Instant now = Instant.now();

		// the form parameters are signed as if in the query, and the content as empty
		final String auth = snws2(now, FORM_TYPE)
				.queryParams(
						Map.of("nodeIds", "901,902", "archived", "false", "name", "caf\u00e9 & bar"))
				.build(TEST_PASSWORD);

		// WHEN
		final int status = send(null, FORM_TYPE, FORM,
				Map.of(WebConstants.HEADER_DATE, snDate(now), HttpHeaders.AUTHORIZATION, auth));

		// THEN
		thenFormReceived(status);
	}

	@Test
	public void snws2_form_withDigest() throws Exception {
		// GIVEN
		final Instant now = Instant.now();
		final byte[] sha256 = DigestUtils.sha256(FORM);
		final String digest = "sha-256=" + Base64.getEncoder().encodeToString(sha256);

		// the filter reads the content to validate the Digest header, before the container can
		// parse the form from it, so the content is signed instead of the form parameters
		final String auth = snws2(now, FORM_TYPE).header("Digest", digest).contentSha256(sha256)
				.build(TEST_PASSWORD);

		// WHEN
		final int status = send(null, FORM_TYPE, FORM, Map.of(WebConstants.HEADER_DATE, snDate(now),
				"Digest", digest, HttpHeaders.AUTHORIZATION, auth));

		// THEN
		thenFormReceived(status);
	}

	@ParameterizedTest
	@ValueSource(strings = { "PUT", "PATCH", "DELETE" })
	public void httpSignature_form_notPost(String method) throws Exception {
		// WHEN
		final int status = send(method, null, FORM_TYPE, FORM,
				httpSignature(method, null, FORM_TYPE, FORM, true));

		// THEN
		thenFormReceived(status);
	}

	@Test
	public void httpSignature_form_notPost_directSecretKey() throws Exception {
		// WHEN
		final int status = send("PATCH", null, FORM_TYPE, FORM,
				httpSignature("PATCH", null, FORM_TYPE, FORM, false));

		// THEN
		thenFormReceived(status);
	}

	@Test
	public void httpSignature_form_notPost_withQuery() throws Exception {
		// GIVEN
		final String query = "nodeIds=1&q=2";

		// WHEN
		final int status = send("PATCH", query, FORM_TYPE, FORM,
				httpSignature("PATCH", query, FORM_TYPE, FORM, true));

		// THEN
		// @formatter:off
		then(status)
			.as("Request authenticated")
			.isEqualTo(HttpStatus.OK.value())
			;
		then(parameters)
			.as("Query parameters come before form parameters")
			.containsOnly(
				entry("nodeIds", List.of("1", "901,902")),
				entry("q", List.of("2")),
				entry("archived", List.of("false")),
				entry("name", List.of("caf\u00e9 & bar"))
			)
			;
		// @formatter:on
	}

	@Test
	public void httpSignature_form_notPost_tampered() throws Exception {
		// WHEN
		final int status = send("PATCH", null, FORM_TYPE, FORM.replace("902", "903"),
				httpSignature("PATCH", null, FORM_TYPE, FORM, true));

		// THEN
		// @formatter:off
		then(status)
			.as("Form that does not match the signed digest is refused")
			.isEqualTo(HttpStatus.UNAUTHORIZED.value())
			;
		then(parameters)
			.as("Request does not reach servlet")
			.isNull()
			;
		// @formatter:on
	}

	@Test
	public void httpSignature_form_notPost_tooLarge() throws Exception {
		// GIVEN
		final String form = "a=" + "x".repeat(MAX_BODY_SIZE);

		// WHEN
		final int status = send("PATCH", null, FORM_TYPE, form,
				httpSignature("PATCH", null, FORM_TYPE, form, true));

		// THEN
		// @formatter:off
		then(status)
			.as("Form over the maximum body size is refused")
			.isGreaterThanOrEqualTo(HttpStatus.BAD_REQUEST.value())
			;
		then(parameters)
			.as("Request does not reach servlet")
			.isNull()
			;
		// @formatter:on
	}

	@ParameterizedTest
	@ValueSource(booleans = { false, true })
	public void snws2_form_notPost(boolean withSignatureInput) throws Exception {
		// GIVEN
		final Instant now = Instant.now();
		final String auth = snws2("PATCH", now, FORM_TYPE)
				.queryParams(
						Map.of("nodeIds", "901,902", "archived", "false", "name", "caf\u00e9 & bar"))
				.build(TEST_PASSWORD);
		final Map<String, String> headers = new LinkedHashMap<>(
				Map.of(WebConstants.HEADER_DATE, snDate(now), HttpHeaders.AUTHORIZATION, auth));
		if ( withSignatureInput ) {
			// the Authorization header takes precedence over an HTTP signature
			headers.put(HttpSignatureFields.SIGNATURE_INPUT_HEADER, "proxy=(\"@authority\")");
		}

		// WHEN
		final int status = send("PATCH", null, FORM_TYPE, FORM, headers);

		// THEN
		thenFormReceived(status);
	}

}
