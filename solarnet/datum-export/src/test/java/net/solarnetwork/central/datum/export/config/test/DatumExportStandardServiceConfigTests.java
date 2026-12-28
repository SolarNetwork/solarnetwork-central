/* ==================================================================
 * DatumExportStandardServiceConfigTests.java - 28/12/2026 5:30:00 pm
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

package net.solarnetwork.central.datum.export.config.test;

import static java.util.Collections.singleton;
import static org.assertj.core.api.BDDAssertions.catchThrowable;
import static org.assertj.core.api.BDDAssertions.then;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.eclipse.jetty.server.Handler;
import org.eclipse.jetty.server.Request;
import org.eclipse.jetty.server.Response;
import org.eclipse.jetty.util.Callback;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockftpserver.fake.FakeFtpServer;
import org.mockftpserver.fake.UserAccount;
import org.mockftpserver.fake.filesystem.DirectoryEntry;
import org.mockftpserver.fake.filesystem.UnixFakeFileSystem;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.io.ByteArrayResource;
import net.solarnetwork.central.datum.export.biz.DatumExportDestinationService;
import net.solarnetwork.central.datum.export.config.DatumExportStandardServiceConfig;
import net.solarnetwork.central.datum.export.dest.http.test.BaseHttpClientTests;
import net.solarnetwork.central.datum.export.domain.BasicConfiguration;
import net.solarnetwork.central.datum.export.domain.BasicDatumExportResource;
import net.solarnetwork.central.datum.export.domain.BasicDestinationConfiguration;

/**
 * Test cases for the {@link DatumExportStandardServiceConfig} class.
 *
 * @author matt
 * @version 1.0
 */
public class DatumExportStandardServiceConfigTests extends BaseHttpClientTests {

	private static final String ALLOW_LOCAL_HOSTS = "app.datum.export.allow-local-hosts";

	/**
	 * Export with a destination service of the application configuration.
	 *
	 * @return the exception, or {@code null} if the export succeeded
	 */
	private static @Nullable Throwable export(Map<String, Object> settings, String beanName,
			Map<String, Object> serviceProps) {
		try (var context = new AnnotationConfigApplicationContext()) {
			context.getEnvironment().getPropertySources().addFirst(new MapPropertySource("test",
					Map.of("app.datum.export.temporary-dir", System.getProperty("java.io.tmpdir"))));
			context.getEnvironment().getPropertySources()
					.addFirst(new MapPropertySource("settings", settings));
			context.register(DatumExportStandardServiceConfig.class);
			context.refresh();
			final var service = context.getBean(beanName, DatumExportDestinationService.class);

			final var destination = new BasicDestinationConfiguration();
			destination.setServiceIdentifier(service.getId());
			destination.setServiceProps(serviceProps);
			final var config = new BasicConfiguration();
			config.setDestinationConfiguration(destination);
			final var resource = new BasicDatumExportResource(
					new ByteArrayResource("test".getBytes(StandardCharsets.UTF_8)), "text/plain");
			return catchThrowable(() -> service.export(config, singleton(resource), Map.of(), null));
		}
	}

	private record Outcome(@Nullable Throwable exception, int requestCount) {
	}

	private Outcome exportToHttpServer(Map<String, Object> settings, String host) throws Exception {
		final var requests = new AtomicInteger();
		final Handler handler = new Handler.Abstract() {

			@Override
			public boolean handle(Request request, Response response, Callback callback) {
				requests.incrementAndGet();
				callback.succeeded();
				return true;
			}
		};
		return doWithHttpServer(handler, (_, port, _) -> {
			final Throwable t = export(settings, "httpDatumExportDestinationService",
					Map.of("url", "http://%s:%d/save".formatted(host, port)));
			return new Outcome(t, requests.get());
		});
	}

	private Outcome exportToFtpServer(Map<String, Object> settings, String host) {
		final var fileSystem = new UnixFakeFileSystem();
		fileSystem.add(new DirectoryEntry("/"));
		final var server = new FakeFtpServer();
		server.setFileSystem(fileSystem);
		server.setServerControlPort(0);
		server.addUserAccount(new UserAccount("user", "password", "/"));
		server.start();
		try {
			final Throwable t = export(settings, "ftpDatumExportDestinationService",
					Map.of("url", "ftp://%s:%d/save.txt".formatted(host, server.getServerControlPort()),
							"username", "user", "password", "password"));
			return new Outcome(t, fileSystem.exists("/save.txt") ? 1 : 0);
		} finally {
			server.stop();
		}
	}

	private static void thenRefused(Outcome outcome, String host) {
		// @formatter:off
		then(outcome.exception())
			.as("Local host refused")
			.isNotNull()
			.hasMessage("Host [%s] is not allowed", host)
			;
		then(outcome.requestCount()).as("Nothing exported").isZero();
		// @formatter:on
	}

	@ParameterizedTest
	@ValueSource(strings = { "localhost", "127.0.0.1", "0.0.0.0" })
	public void http_localHost(String host) throws Exception {
		thenRefused(exportToHttpServer(Map.of(), host), host);
	}

	@ParameterizedTest
	@ValueSource(strings = { "localhost", "127.0.0.1", "0.0.0.0" })
	public void ftp_localHost(String host) {
		thenRefused(exportToFtpServer(Map.of(), host), host);
	}

	/**
	 * Other forms of a local address do not reach it, whatever the reason is.
	 */
	@ParameterizedTest
	@ValueSource(strings = { "2130706433", "127.1", "0", "[::1]", "[::]", "[::ffff:127.0.0.1]" })
	public void localHost_otherForms(String host) throws Exception {
		for ( Outcome outcome : new Outcome[] { exportToHttpServer(Map.of(), host),
				exportToFtpServer(Map.of(), host) } ) {
			// @formatter:off
			then(outcome.exception()).as("Local host refused").isNotNull();
			then(outcome.requestCount()).as("Nothing exported").isZero();
			// @formatter:on
		}
	}

	@Test
	public void http_localHost_allowed() throws Exception {
		// WHEN
		final Outcome outcome = exportToHttpServer(Map.of(ALLOW_LOCAL_HOSTS, true), "localhost");

		// THEN
		then(outcome).as("Exported, for development").isEqualTo(new Outcome(null, 1));
	}

	@Test
	public void ftp_localHost_allowed() {
		// WHEN
		final Outcome outcome = exportToFtpServer(Map.of(ALLOW_LOCAL_HOSTS, true), "localhost");

		// THEN
		then(outcome).as("Exported, for development").isEqualTo(new Outcome(null, 1));
	}

}
