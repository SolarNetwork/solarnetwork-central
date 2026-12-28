/* ==================================================================
 * S3DatumExportDestinationService_PathTests.java - 29/12/2026 9:00:00 am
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

package net.solarnetwork.central.datum.export.dest.s3.test;

import static org.assertj.core.api.BDDAssertions.and;
import static org.assertj.core.api.BDDAssertions.thenIOException;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.validation.BindException;
import org.springframework.validation.ObjectError;
import net.solarnetwork.central.datum.export.dest.s3.S3DatumExportDestinationService;
import net.solarnetwork.central.datum.export.domain.BasicConfiguration;
import net.solarnetwork.central.datum.export.domain.BasicDestinationConfiguration;
import net.solarnetwork.central.datum.export.domain.DatumExportResource;
import net.solarnetwork.codec.jackson.JsonUtils;

/**
 * Test cases for the {@code path} setting of the
 * {@link S3DatumExportDestinationService} class, that do not need S3.
 *
 * @author matt
 * @version 1.0
 */
@SuppressWarnings("static-access")
@ExtendWith(MockitoExtension.class)
public class S3DatumExportDestinationService_PathTests {

	private static final String PATH_MESSAGE = "The S3 Path must be an AWS S3 path, such as s3.us-west-2.amazonaws.com/my-bucket/folder.";

	private static final String NO_PATH_MESSAGE = "The S3 Path is required.";

	@Mock
	private ExecutorService executorService;

	@Mock
	private DatumExportResource resource;

	private S3DatumExportDestinationService service;

	@BeforeEach
	public void setup() {
		service = new S3DatumExportDestinationService(executorService);
	}

	private static BasicDestinationConfiguration destination(@Nullable Map<String, Object> props) {
		final BasicDestinationConfiguration result = new BasicDestinationConfiguration();
		result.setServiceProps(props);
		return result;
	}

	@ParameterizedTest
	@ValueSource(strings = { "minio.example.com/my-bucket/folder",
			"s3.us-east-1.wasabisys.com/my-bucket/folder", "not a path" })
	public void validate_otherServer(String path) {
		// GIVEN
		final var config = destination(Map.of("path", path));
		final var errors = new BindException(config, "configuration");

		// WHEN
		service.validate(config, errors);

		// THEN
		// @formatter:off
		and.then(errors.getAllErrors())
			.as("A path that is not on AWS S3 is refused")
			.extracting(ObjectError::getDefaultMessage)
			.containsExactly(PATH_MESSAGE)
			;
		// @formatter:on
	}

	@ParameterizedTest
	@ValueSource(strings = { "/my-bucket/folder", "s3://my-bucket/folder",
			"s3-us-west-2.amazonaws.com/my-bucket/folder",
			"https://my-bucket.s3.us-west-2.amazonaws.com/folder" })
	public void validate_ok(String path) {
		// GIVEN
		final var config = destination(Map.of("path", path));
		final var errors = new BindException(config, "configuration");

		// WHEN
		service.validate(config, errors);

		// THEN
		and.then(errors.getAllErrors()).as("An AWS S3 path is accepted").isEmpty();
	}

	@ParameterizedTest
	@NullSource
	@ValueSource(strings = { "", " " })
	public void validate_noPath(@Nullable String path) {
		// GIVEN
		final var props = new HashMap<String, Object>();
		props.put("path", path);

		// THEN
		thenPathRequired(destination(props));
	}

	@Test
	public void validate_noSettings() {
		thenPathRequired(new BasicDestinationConfiguration());
	}

	private void thenPathRequired(BasicDestinationConfiguration config) {
		// GIVEN
		final var errors = new BindException(config, "configuration");

		// WHEN
		service.validate(config, errors);

		// THEN
		// @formatter:off
		and.then(errors.getAllErrors())
			.as("A destination without a path is refused")
			.extracting(ObjectError::getDefaultMessage)
			.containsExactly(NO_PATH_MESSAGE)
			;
		// @formatter:on
	}

	@ParameterizedTest
	@ValueSource(strings = { "{}", "{\"path\":\"\"}", "{\"path\":\" \",\"accessKey\":\"key\"}" })
	public void export_noPath(String props) throws IOException {
		// GIVEN
		final var config = new BasicConfiguration();
		config.setDestinationConfiguration(destination(JsonUtils.getStringMap(props)));

		// WHEN
		// @formatter:off
		thenIOException()
			.as("A destination without a path fails with a message for the user")
			.isThrownBy(() -> service.export(config, List.of(resource), Map.of(), null))
			.withMessage(NO_PATH_MESSAGE)
			.withNoCause()
			;
		// @formatter:on

		// THEN
		then(resource).should(never()).getInputStream();
	}

	@ParameterizedTest
	@ValueSource(strings = { "minio.example.com/my-bucket/folder",
			"s3.us-east-1.wasabisys.com/my-bucket/folder", "not a path" })
	public void export_otherServer(String path) throws IOException {
		// GIVEN
		final var config = new BasicConfiguration();
		config.setDestinationConfiguration(destination(Map.of("path", path)));

		// WHEN
		// @formatter:off
		thenIOException()
			.as("A path that is not on AWS S3 fails with a message for the user")
			.isThrownBy(() -> service.export(config, List.of(resource), Map.of(), null))
			.withMessage(PATH_MESSAGE)
			.withNoCause()
			;
		// @formatter:on

		// THEN
		then(resource).should(never()).getInputStream();
	}

}
