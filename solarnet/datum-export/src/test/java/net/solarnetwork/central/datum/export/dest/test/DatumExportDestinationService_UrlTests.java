/* ==================================================================
 * DatumExportDestinationService_UrlTests.java - 29/12/2026 9:00:00 am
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

package net.solarnetwork.central.datum.export.dest.test;

import static org.assertj.core.api.BDDAssertions.and;
import static org.assertj.core.api.BDDAssertions.thenIOException;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.apache.hc.client5.http.classic.HttpClient;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.validation.BindException;
import org.springframework.validation.ObjectError;
import net.solarnetwork.central.datum.export.biz.DatumExportDestinationService;
import net.solarnetwork.central.datum.export.dest.ftp.FtpDatumExportDestinationService;
import net.solarnetwork.central.datum.export.dest.http.HttpDatumExportDestinationService;
import net.solarnetwork.central.datum.export.domain.BasicConfiguration;
import net.solarnetwork.central.datum.export.domain.BasicDestinationConfiguration;
import net.solarnetwork.central.datum.export.domain.DatumExportResource;

/**
 * Test cases for the required {@code url} setting of the
 * {@link FtpDatumExportDestinationService} and
 * {@link HttpDatumExportDestinationService} classes.
 *
 * @author matt
 * @version 1.0
 */
@SuppressWarnings("static-access")
@ExtendWith(MockitoExtension.class)
public class DatumExportDestinationService_UrlTests {

	private static final String NO_URL = """
			FTP  |
			FTP  | ''
			FTP  | ' '
			HTTP |
			HTTP | ''
			HTTP | ' '
			""";

	@Mock
	private HttpClient client;

	@Mock
	private DatumExportResource resource;

	private DatumExportDestinationService service(String name) {
		return switch (name) {
			case "FTP" -> new FtpDatumExportDestinationService();
			case "HTTP" -> new HttpDatumExportDestinationService(client);
			default -> throw new IllegalArgumentException(name);
		};
	}

	private static BasicDestinationConfiguration destination(@Nullable String url) {
		final Map<String, Object> props = new HashMap<>();
		props.put("url", url);
		props.put("username", "user");
		final BasicDestinationConfiguration result = new BasicDestinationConfiguration();
		result.setServiceProps(props);
		return result;
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', textBlock = NO_URL)
	public void validate_noUrl(String name, @Nullable String url) {
		thenUrlRequired(name, destination(url));
	}

	@ParameterizedTest
	@CsvSource({ "FTP", "HTTP" })
	public void validate_noSettings(String name) {
		thenUrlRequired(name, new BasicDestinationConfiguration());
	}

	private void thenUrlRequired(String name, BasicDestinationConfiguration config) {
		// GIVEN
		final var errors = new BindException(config, "configuration");

		// WHEN
		service(name).validate(config, errors);

		// THEN
		// @formatter:off
		and.then(errors.getAllErrors())
			.as("A destination without a URL is refused")
			.extracting(ObjectError::getDefaultMessage)
			.containsExactly("The %s URL is required.".formatted(name))
			;
		// @formatter:on
	}

	@ParameterizedTest
	@CsvSource({ "FTP,ftp://example.com/{date}.{ext}", "HTTP,https://example.com/{date}.{ext}" })
	public void validate_ok(String name, String url) {
		// GIVEN
		final var config = destination(url);
		final var errors = new BindException(config, "configuration");

		// WHEN
		service(name).validate(config, errors);

		// THEN
		and.then(errors.getAllErrors()).as("A destination with a URL is accepted").isEmpty();
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', textBlock = NO_URL)
	public void export_noUrl(String name, @Nullable String url) throws IOException {
		// GIVEN
		final var config = new BasicConfiguration();
		config.setDestinationConfiguration(destination(url));

		// WHEN
		// @formatter:off
		thenIOException()
			.as("A destination without a URL fails with a message for the user")
			.isThrownBy(() -> service(name).export(config, List.of(resource), Map.of(), null))
			.withMessage("The %s URL is required.", name)
			.withNoCause()
			;
		// @formatter:on

		// THEN
		then(resource).should(never()).getInputStream();
		then(client).shouldHaveNoInteractions();
	}

}
