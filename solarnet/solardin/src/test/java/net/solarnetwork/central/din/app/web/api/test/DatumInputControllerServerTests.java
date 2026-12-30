/* ==================================================================
 * DatumInputControllerServerTests.java - 30/12/2026 5:10:00 pm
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

package net.solarnetwork.central.din.app.web.api.test;

import static java.nio.charset.StandardCharsets.UTF_8;
import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static net.solarnetwork.central.test.CommonTestUtils.randomString;
import static org.assertj.core.api.BDDAssertions.and;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.tomcat.servlet.TomcatServletWebServerFactory;
import org.springframework.boot.web.server.WebServer;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.util.MimeType;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;
import org.springframework.web.servlet.DispatcherServlet;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import jakarta.servlet.Filter;
import net.solarnetwork.central.din.app.web.api.DatumInputController;
import net.solarnetwork.central.din.biz.DatumInputEndpointBiz;
import net.solarnetwork.central.din.security.AuthenticatedEndpointCredentials;
import net.solarnetwork.central.din.security.SecurityUtils;

/**
 * Test cases for the {@link DatumInputController} class, with a web server.
 *
 * <p>
 * The servlet container decides if form data ends up in the request parameters
 * or the input stream, so that can not be tested with a mock request.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@SuppressWarnings("static-access")
@ExtendWith(MockitoExtension.class)
public class DatumInputControllerServerTests {

	/** The web configuration. */
	@EnableWebMvc
	public static class TestWebConfig {
		// nothing more
	}

	@Mock
	private DatumInputEndpointBiz inputBiz;

	private Long userId;
	private UUID endpointId;
	private WebServer server;

	@BeforeEach
	public void setup() {
		userId = randomLong();
		endpointId = UUID.randomUUID();

		final var user = new AuthenticatedEndpointCredentials(userId, endpointId, randomString(),
				randomString(), true, false);
		final Filter authFilter = (req, res, chain) -> {
			SecurityContextHolder.getContext().setAuthentication(
					new TestingAuthenticationToken(user, user.getUsername(), SecurityUtils.ROLE_DIN));
			try {
				chain.doFilter(req, res);
			} finally {
				SecurityContextHolder.clearContext();
			}
		};

		final var context = new AnnotationConfigWebApplicationContext();
		context.register(TestWebConfig.class);
		context.addBeanFactoryPostProcessor(beanFactory -> beanFactory.registerSingleton("controller",
				new DatumInputController(inputBiz, 8196L)));

		server = new TomcatServletWebServerFactory(0).getWebServer(servletContext -> {
			servletContext.addFilter("auth", authFilter).addMappingForUrlPatterns(null, false, "/*");
			servletContext.addServlet("web", new DispatcherServlet(context)).addMapping("/");
		});
		server.start();
	}

	@AfterEach
	public void teardown() {
		server.stop();
	}

	@ParameterizedTest
	@ValueSource(strings = { "application/x-www-form-urlencoded", "text/plain", "application/json" })
	public void content(String contentType) throws Exception {
		// GIVEN
		final String content = """
				{"a":"b=c&nodeId=2&d"}
				""";
		final AtomicReference<String> imported = new AtomicReference<>();
		given(inputBiz.importDatum(any(), any(), any(), any(), any())).willAnswer(invocation -> {
			final InputStream in = invocation.getArgument(3);
			imported.set(new String(in.readAllBytes(), UTF_8));
			return List.of();
		});

		// WHEN
		final HttpResponse<String> response;
		try (HttpClient client = HttpClient.newHttpClient()) {
			// @formatter:off
			response = client.send(HttpRequest.newBuilder()
					.uri(URI.create("http://localhost:%d/api/v1/datum/endpoint/%s?nodeId=1&sourceId=a%%2Fb"
							.formatted(server.getPort(), endpointId)))
					.header(HttpHeaders.CONTENT_TYPE, contentType)
					.POST(BodyPublishers.ofString(content))
					.build(), BodyHandlers.ofString());
			// @formatter:on
		}

		// THEN
		// @formatter:off
		and.then(response.statusCode())
			.as("Request accepted")
			.isEqualTo(200)
			;

		then(inputBiz).should().importDatum(eq(userId), eq(endpointId),
				eq(MimeType.valueOf(contentType)), any(),
				eq(Map.of("nodeId", "1", "sourceId", "a/b")));

		and.then(imported.get())
			.as("Content provided as data, and not as parameters")
			.isEqualTo(content)
			;
		// @formatter:on
	}

}
