/* ==================================================================
 * DaoUserExportBiz_SaveTests.java - 27/12/2026 9:40:00 pm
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

package net.solarnetwork.central.user.datum.export.biz.dao.test;

import static net.solarnetwork.central.domain.UserLongCompositePK.unassignedEntityIdKey;
import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static net.solarnetwork.central.test.CommonTestUtils.randomString;
import static org.assertj.core.api.BDDAssertions.and;
import static org.assertj.core.api.BDDAssertions.from;
import static org.assertj.core.api.BDDAssertions.thenExceptionOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import java.time.Instant;
import java.time.InstantSource;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.context.support.DefaultMessageSourceResolvable;
import org.springframework.security.crypto.encrypt.Encryptors;
import net.solarnetwork.central.ValidationException;
import net.solarnetwork.central.datum.domain.CombiningType;
import net.solarnetwork.central.datum.domain.DatumFilterCommand;
import net.solarnetwork.central.datum.export.biz.DatumExportDestinationService;
import net.solarnetwork.central.datum.export.biz.DatumExportOutputFormatService;
import net.solarnetwork.central.datum.export.dest.s3.S3DatumExportDestinationService;
import net.solarnetwork.central.datum.export.domain.OutputCompressionType;
import net.solarnetwork.central.datum.export.domain.ScheduleType;
import net.solarnetwork.central.domain.SolarLocation;
import net.solarnetwork.central.domain.UserLongCompositePK;
import net.solarnetwork.central.security.AuthorizationException;
import net.solarnetwork.central.security.AuthorizationException.Reason;
import net.solarnetwork.central.user.dao.UserDao;
import net.solarnetwork.central.user.datum.export.biz.UserExportTaskBiz;
import net.solarnetwork.central.user.datum.export.biz.dao.DaoUserExportBiz;
import net.solarnetwork.central.user.datum.export.dao.UserAdhocDatumExportTaskInfoDao;
import net.solarnetwork.central.user.datum.export.dao.UserDataConfigurationDao;
import net.solarnetwork.central.user.datum.export.dao.UserDatumExportConfigurationDao;
import net.solarnetwork.central.user.datum.export.dao.UserDatumExportTaskInfoDao;
import net.solarnetwork.central.user.datum.export.dao.UserDestinationConfigurationDao;
import net.solarnetwork.central.user.datum.export.dao.UserOutputConfigurationDao;
import net.solarnetwork.central.user.datum.export.domain.BaseExportConfigurationEntity;
import net.solarnetwork.central.user.datum.export.domain.UserDataConfiguration;
import net.solarnetwork.central.user.datum.export.domain.UserDatumExportConfiguration;
import net.solarnetwork.central.user.datum.export.domain.UserDestinationConfiguration;
import net.solarnetwork.central.user.datum.export.domain.UserOutputConfiguration;
import net.solarnetwork.central.user.domain.User;

/**
 * Test cases for saving configurations with the {@link DaoUserExportBiz} class,
 * when they exist and when they do not.
 *
 * @author matt
 * @version 1.0
 */
@SuppressWarnings("static-access")
@ExtendWith(MockitoExtension.class)
public class DaoUserExportBiz_SaveTests {

	/** A Saturday in UTC, and a Sunday in New Zealand. */
	private static final InstantSource CLOCK = InstantSource
			.fixed(Instant.parse("2026-12-26T14:35:10.123Z"));

	private static final String OUTPUT_SERVICE_ID = "test.output";

	private static final String DESTINATION_SERVICE_ID = "test.destination";

	private static final String S3_DESTINATION_SERVICE_ID = "net.solarnetwork.central.datum.export.dest.s3.S3DatumExportDestinationService";

	private static final String S3_PATH_MESSAGE = "The S3 Path must be an AWS S3 path, such as s3.us-west-2.amazonaws.com/my-bucket/folder.";

	@Mock
	private UserDao userDao;

	@Mock
	private UserDatumExportConfigurationDao datumExportConfigDao;

	@Mock
	private UserDataConfigurationDao dataConfigDao;

	@Mock
	private UserDestinationConfigurationDao destinationConfigDao;

	@Mock
	private UserOutputConfigurationDao outputConfigDao;

	@Mock
	private UserDatumExportTaskInfoDao taskDao;

	@Mock
	private UserAdhocDatumExportTaskInfoDao adhocTaskDao;

	@Mock
	private UserExportTaskBiz userExportTaskBiz;

	@Mock
	private DatumExportOutputFormatService outputService;

	@Mock
	private DatumExportDestinationService destinationService;

	@Mock
	private ExecutorService executorService;

	@Captor
	private ArgumentCaptor<UserDatumExportConfiguration> exportCaptor;

	private Long userId;
	private DaoUserExportBiz biz;

	@BeforeEach
	public void setup() {
		userId = randomLong();
		given(outputService.getSettingUid()).willReturn(OUTPUT_SERVICE_ID);
		lenient().when(outputService.getId()).thenReturn(OUTPUT_SERVICE_ID);
		given(destinationService.getSettingUid()).willReturn(DESTINATION_SERVICE_ID);
		lenient().when(destinationService.getId()).thenReturn(DESTINATION_SERVICE_ID);
		biz = new DaoUserExportBiz(CLOCK, userDao, datumExportConfigDao, dataConfigDao,
				destinationConfigDao, outputConfigDao, taskDao, adhocTaskDao, userExportTaskBiz,
				Encryptors.noOpText(), List.of(outputService), List.of(destinationService));
	}

	private UserLongCompositePK id() {
		return new UserLongCompositePK(userId, randomLong());
	}

	private UserDatumExportConfiguration export(UserLongCompositePK id) {
		return new UserDatumExportConfiguration(id, Instant.now(), randomString(), ScheduleType.Daily, 0,
				Instant.now());
	}

	private UserDataConfiguration data(UserLongCompositePK id) {
		return new UserDataConfiguration(id, Instant.now(), randomString(), randomString());
	}

	private UserOutputConfiguration output(UserLongCompositePK id) {
		return output(id, OUTPUT_SERVICE_ID);
	}

	private UserOutputConfiguration output(UserLongCompositePK id, String serviceId) {
		return new UserOutputConfiguration(id, Instant.now(), randomString(), serviceId,
				OutputCompressionType.None);
	}

	private UserDestinationConfiguration destination(UserLongCompositePK id) {
		return destination(id, DESTINATION_SERVICE_ID);
	}

	private UserDestinationConfiguration destination(UserLongCompositePK id, String serviceId) {
		return new UserDestinationConfiguration(id, Instant.now(), randomString(), serviceId);
	}

	@Test
	public void export_create() {
		// GIVEN
		final var config = export(unassignedEntityIdKey(userId));
		final var createdId = id();
		given(datumExportConfigDao.create(userId, config)).willReturn(createdId);

		// WHEN
		Long result = biz.saveDatumExportConfiguration(config);

		// THEN
		then(datumExportConfigDao).should(never()).get(any(), any());
		and.then(result).as("ID of the new export returned").isEqualTo(createdId.getEntityId());
	}

	/**
	 * A new export without a date starts with the current hour, day, week, or
	 * month of its account.
	 */
	@ParameterizedTest
	@CsvSource(delimiter = '|', textBlock = """
			Hourly  | Pacific/Auckland    | 2026-12-26T14:00:00Z
			Daily   | Pacific/Auckland    | 2026-12-26T11:00:00Z
			Weekly  | Pacific/Auckland    | 2026-12-20T11:00:00Z
			Monthly | Pacific/Auckland    | 2026-11-30T11:00:00Z
			Hourly  | Asia/Kolkata        | 2026-12-26T14:30:00Z
			Daily   | America/Los_Angeles | 2026-12-26T08:00:00Z
			Weekly  | America/Los_Angeles | 2026-12-21T08:00:00Z
			Monthly | America/Los_Angeles | 2026-12-01T08:00:00Z
			Hourly  |                     | 2026-12-26T14:00:00Z
			Daily   |                     | 2026-12-26T00:00:00Z
			Weekly  |                     | 2026-12-21T00:00:00Z
			Monthly |                     | 2026-12-01T00:00:00Z
			""")
	public void export_create_noDate(ScheduleType schedule, @Nullable String zoneId, Instant expected) {
		// GIVEN
		final var user = new User(userId, randomString());
		if ( zoneId != null ) {
			final var location = new SolarLocation();
			location.setTimeZoneId(zoneId);
			user.setLocation(location);
		}
		given(userDao.getUserWithLocation(userId)).willReturn(user);

		final var config = new UserDatumExportConfiguration(unassignedEntityIdKey(userId),
				CLOCK.instant(), randomString(), schedule, 0, null);
		given(datumExportConfigDao.create(eq(userId), any())).willReturn(id());

		// WHEN
		biz.saveDatumExportConfiguration(config);

		// THEN
		then(datumExportConfigDao).should().create(eq(userId), exportCaptor.capture());
		// @formatter:off
		and.then(exportCaptor.getValue())
			.as("Starts with the current period, in the time zone of the account")
			.returns(expected, from(UserDatumExportConfiguration::getMinimumExportDate))
			;
		// @formatter:on
	}

	/**
	 * A date in the middle of an hour, day, week, or month is moved to its
	 * start, or the export would run too late.
	 */
	@ParameterizedTest
	@CsvSource(delimiter = '|', textBlock = """
			Hourly  | 2026-11-12T13:00:00Z
			Daily   | 2026-11-12T11:00:00Z
			Weekly  | 2026-11-08T11:00:00Z
			Monthly | 2026-10-31T11:00:00Z
			""")
	public void export_create_date(ScheduleType schedule, Instant expected) {
		// GIVEN
		final var location = new SolarLocation();
		location.setTimeZoneId("Pacific/Auckland");
		final var user = new User(userId, randomString());
		user.setLocation(location);
		given(userDao.getUserWithLocation(userId)).willReturn(user);

		final Instant date = Instant.parse("2026-11-12T13:14:15Z");
		final var config = new UserDatumExportConfiguration(unassignedEntityIdKey(userId),
				CLOCK.instant(), randomString(), schedule, 0, date);
		given(datumExportConfigDao.create(eq(userId), any())).willReturn(id());

		// WHEN
		biz.saveDatumExportConfiguration(config);

		// THEN
		then(datumExportConfigDao).should().create(eq(userId), exportCaptor.capture());
		// @formatter:off
		and.then(exportCaptor.getValue())
			.as("Starts with the period that has the given date")
			.returns(expected, from(UserDatumExportConfiguration::getMinimumExportDate))
			;
		// @formatter:on
	}

	/**
	 * Only ad hoc exports, which are not saved, have the ad hoc schedule.
	 */
	@ParameterizedTest
	@ValueSource(booleans = { false, true })
	public void export_adhocSchedule(boolean update) {
		// GIVEN
		final var config = export(update ? id() : unassignedEntityIdKey(userId));
		config.setSchedule(ScheduleType.Adhoc);

		// WHEN
		thenRefused(() -> biz.saveDatumExportConfiguration(config),
				"The Export Job schedule must be hourly, daily, weekly, or monthly.");

		// THEN
		then(datumExportConfigDao).should(never()).create(any(), any());
	}

	@Test
	public void export_update() {
		// GIVEN
		final var config = export(id());
		given(datumExportConfigDao.get(config.id(), userId)).willReturn(export(config.id()));
		given(datumExportConfigDao.create(userId, config)).willReturn(config.id());

		// WHEN
		Long result = biz.saveDatumExportConfiguration(config);

		// THEN
		and.then(result).as("ID of the updated export returned").isEqualTo(config.getConfigId());
	}

	@Test
	public void export_update_unknown() {
		// GIVEN
		final var config = export(id());
		given(datumExportConfigDao.get(config.id(), userId)).willReturn(null);

		// WHEN
		// @formatter:off
		thenExceptionOfType(AuthorizationException.class)
			.as("An export the account does not have cannot be updated")
			.isThrownBy(() -> biz.saveDatumExportConfiguration(config))
			.returns(Reason.UNKNOWN_OBJECT, from(AuthorizationException::getReason))
			.returns(config.getConfigId(), from(AuthorizationException::getId))
			;
		// @formatter:on

		// THEN
		then(datumExportConfigDao).should(never()).create(any(), any());
	}

	@Test
	public void export_withConfigurations() {
		// GIVEN
		final var config = export(unassignedEntityIdKey(userId));
		final var createdId = id();
		config.setUserDataConfigurationId(randomLong());
		config.setUserOutputConfigurationId(randomLong());
		config.setUserDestinationConfigurationId(randomLong());
		final var dataId = new UserLongCompositePK(userId, config.getUserDataConfigurationId());
		given(dataConfigDao.get(dataId, userId)).willReturn(data(dataId));
		final var outputId = new UserLongCompositePK(userId, config.getUserOutputConfigurationId());
		given(outputConfigDao.get(outputId, userId)).willReturn(output(outputId));
		final var destinationId = new UserLongCompositePK(userId,
				config.getUserDestinationConfigurationId());
		given(destinationConfigDao.get(destinationId, userId)).willReturn(destination(destinationId));
		given(datumExportConfigDao.create(userId, config)).willReturn(createdId);

		// WHEN
		Long result = biz.saveDatumExportConfiguration(config);

		// THEN
		and.then(result).as("ID of the new export returned").isEqualTo(createdId.getEntityId());
	}

	@ParameterizedTest
	@ValueSource(strings = { "data", "output", "destination" })
	@MockitoSettings(strictness = Strictness.LENIENT)
	public void export_unknownConfiguration(String kind) {
		// GIVEN
		// the account has all but one of the configurations
		final var config = export(unassignedEntityIdKey(userId));
		config.setUserDataConfigurationId(1L);
		config.setUserOutputConfigurationId(2L);
		config.setUserDestinationConfigurationId(3L);
		final var dataId = new UserLongCompositePK(userId, 1L);
		given(dataConfigDao.get(dataId, userId)).willReturn("data".equals(kind) ? null : data(dataId));
		final var outputId = new UserLongCompositePK(userId, 2L);
		given(outputConfigDao.get(outputId, userId))
				.willReturn("output".equals(kind) ? null : output(outputId));
		final var destinationId = new UserLongCompositePK(userId, 3L);
		given(destinationConfigDao.get(destinationId, userId))
				.willReturn("destination".equals(kind) ? null : destination(destinationId));

		// WHEN
		// @formatter:off
		thenExceptionOfType(AuthorizationException.class)
			.as("An export can only use configurations that its account has")
			.isThrownBy(() -> biz.saveDatumExportConfiguration(config))
			.returns(Reason.UNKNOWN_OBJECT, from(AuthorizationException::getReason))
			.returns("data".equals(kind) ? 1L : "output".equals(kind) ? 2L : 3L,
					from(AuthorizationException::getId))
			;
		// @formatter:on

		// THEN
		then(datumExportConfigDao).should(never()).create(any(), any());
	}

	@Test
	public void data_create() {
		// GIVEN
		final var config = data(unassignedEntityIdKey(userId));
		final var createdId = id();
		given(dataConfigDao.save(config)).willReturn(createdId);

		// WHEN
		Long result = biz.saveConfiguration(config);

		// THEN
		then(dataConfigDao).should(never()).get(any(), any());
		and.then(result).as("ID of the new configuration returned").isEqualTo(createdId.getEntityId());
	}

	@Test
	public void data_update_unknown() {
		// GIVEN
		final var config = data(id());
		given(dataConfigDao.get(config.id(), userId)).willReturn(null);

		// WHEN
		// @formatter:off
		thenExceptionOfType(AuthorizationException.class)
			.as("A data configuration the account does not have cannot be updated")
			.isThrownBy(() -> biz.saveConfiguration(config))
			.returns(Reason.UNKNOWN_OBJECT, from(AuthorizationException::getReason))
			.returns(config.getConfigId(), from(AuthorizationException::getId))
			;
		// @formatter:on

		// THEN
		then(dataConfigDao).should(never()).save(any());
	}

	@Test
	public void output_update_unknown() {
		// GIVEN
		final var config = output(id());
		given(outputConfigDao.get(config.id(), userId)).willReturn(null);

		// WHEN
		// @formatter:off
		thenExceptionOfType(AuthorizationException.class)
			.as("An output configuration the account does not have cannot be updated")
			.isThrownBy(() -> biz.saveConfiguration(config))
			.returns(Reason.UNKNOWN_OBJECT, from(AuthorizationException::getReason))
			.returns(config.getConfigId(), from(AuthorizationException::getId))
			;
		// @formatter:on

		// THEN
		then(outputConfigDao).should(never()).save(any());
	}

	@Test
	public void destination_update_unknown() {
		// GIVEN
		final var config = destination(id());
		given(destinationConfigDao.get(config.id(), userId)).willReturn(null);

		// WHEN
		// @formatter:off
		thenExceptionOfType(AuthorizationException.class)
			.as("A destination configuration the account does not have cannot be updated")
			.isThrownBy(() -> biz.saveConfiguration(config))
			.returns(Reason.UNKNOWN_OBJECT, from(AuthorizationException::getReason))
			.returns(config.getConfigId(), from(AuthorizationException::getId))
			;
		// @formatter:on

		// THEN
		then(destinationConfigDao).should(never()).save(any());
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', textBlock = """
			false | nope             | The Export Format service ID [nope] is not supported.
			false | test.destination | The Export Format service ID [test.destination] is not supported.
			false | ''               | The Export Format service ID is required.
			true  | nope             | The Export Format service ID [nope] is not supported.
			""")
	public void output_unsupportedService(boolean update, String serviceId, String message) {
		// GIVEN
		final var config = output(update ? id() : unassignedEntityIdKey(userId), serviceId);

		// WHEN
		thenRefused(config, message);

		// THEN
		then(outputConfigDao).should(never()).save(any());
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', textBlock = """
			false | nope        | The Export Destination service ID [nope] is not supported.
			false | test.output | The Export Destination service ID [test.output] is not supported.
			false | ''          | The Export Destination service ID is required.
			true  | nope        | The Export Destination service ID [nope] is not supported.
			""")
	public void destination_unsupportedService(boolean update, String serviceId, String message) {
		// GIVEN
		final var config = destination(update ? id() : unassignedEntityIdKey(userId), serviceId);
		config.setServiceProps(Map.of("password", "secret"));

		// WHEN
		thenRefused(config, message);

		// THEN
		then(destinationConfigDao).should(never()).save(any());
	}

	private void useS3Destination() {
		biz = new DaoUserExportBiz(CLOCK, userDao, datumExportConfigDao, dataConfigDao,
				destinationConfigDao, outputConfigDao, taskDao, adhocTaskDao, userExportTaskBiz,
				Encryptors.noOpText(), List.of(outputService),
				List.of(destinationService, new S3DatumExportDestinationService(executorService)));
	}

	private UserDestinationConfiguration s3Destination(UserLongCompositePK id, String path) {
		final var result = destination(id, S3_DESTINATION_SERVICE_ID);
		result.setServiceProps(Map.of("path", path, "secretKey", "secret"));
		return result;
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', textBlock = """
			false | minio.example.com/my-bucket/folder
			false | s3.us-east-1.wasabisys.com/my-bucket/folder
			true  | s3.us-east-1.wasabisys.com/my-bucket/folder
			""")
	public void destination_s3_otherServer(boolean update, String path) {
		// GIVEN
		useS3Destination();
		final var config = s3Destination(update ? id() : unassignedEntityIdKey(userId), path);

		// WHEN
		thenRefused(config, S3_PATH_MESSAGE);

		// THEN
		then(destinationConfigDao).should(never()).save(any());
	}

	@Test
	public void destination_s3() {
		// GIVEN
		useS3Destination();
		final var config = s3Destination(unassignedEntityIdKey(userId),
				"s3.us-west-2.amazonaws.com/my-bucket/folder");
		final var createdId = id();
		given(destinationConfigDao.save(any())).willReturn(createdId);

		// WHEN
		Long result = biz.saveConfiguration(config);

		// THEN
		and.then(result).as("A destination on AWS S3 is saved").isEqualTo(createdId.getEntityId());
	}

	@ParameterizedTest
	@ValueSource(booleans = { true, false })
	public void destination_s3_noPath(boolean update) {
		// GIVEN
		useS3Destination();
		final var config = destination(update ? id() : unassignedEntityIdKey(userId),
				S3_DESTINATION_SERVICE_ID);
		config.setServiceProps(Map.of("path", "", "secretKey", "secret"));

		// WHEN
		thenRefused(config, "The S3 Path is required.");

		// THEN
		then(destinationConfigDao).should(never()).save(any());
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|',
			textBlock = """
					s3.us-east-1.wasabisys.com/my-bucket/folder | The S3 Path must be an AWS S3 path, such as s3.us-west-2.amazonaws.com/my-bucket/folder.
					''                                          | The S3 Path is required.
					""")
	public void adhoc_s3_unsupportedPath(String path, String message) {
		// GIVEN
		useS3Destination();
		final var filter = new DatumFilterCommand();
		filter.setStartDate(Instant.parse("2026-01-01T00:00:00Z"));
		filter.setEndDate(Instant.parse("2026-01-02T00:00:00Z"));
		final var data = data(id());
		data.setFilter(filter);
		final var config = export(unassignedEntityIdKey(userId));
		config.setUserDataConfiguration(data);
		config.setUserOutputConfiguration(output(id()));
		config.setUserDestinationConfiguration(s3Destination(id(), path));

		// WHEN
		thenRefused(() -> biz.saveAdhocDatumExportTaskForConfiguration(config), message);

		// THEN
		then(adhocTaskDao).shouldHaveNoInteractions();
	}

	private void thenRefused(BaseExportConfigurationEntity<?> config, String message) {
		thenRefused(() -> biz.saveConfiguration(config), message);
	}

	private void thenRefused(ThrowingCallable save, String message) {
		// @formatter:off
		thenExceptionOfType(ValidationException.class)
			.as("A configuration that cannot work is refused")
			.isThrownBy(save)
			.extracting(ValidationException::getErrors)
			.isNotNull()
			.satisfies(e -> and.then(e.getAllErrors())
				.extracting(DefaultMessageSourceResolvable::getDefaultMessage)
				.containsExactly(message)
			)
			;
		// @formatter:on
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', textBlock = """
			1:2,3 |
			      | V:/a,/b
			1:2,3 | V:/a,/b
			""")
	public void data_virtualIds(@Nullable String nodeIdMap, @Nullable String sourceIdMap) {
		// GIVEN
		final var filter = new DatumFilterCommand();
		filter.setNodeIdMaps(nodeIdMap != null ? new String[] { nodeIdMap } : null);
		filter.setSourceIdMaps(sourceIdMap != null ? new String[] { sourceIdMap } : null);
		final var config = data(unassignedEntityIdKey(userId));
		config.setFilter(filter);

		// WHEN
		thenRefused(config, "The Export Data Set does not support virtual node or source IDs.");

		// THEN
		then(dataConfigDao).should(never()).save(any());
	}

	@Test
	public void data_combiningTypeWithoutVirtualIds() {
		// GIVEN
		final var filter = new DatumFilterCommand();
		filter.setCombiningType(CombiningType.Sum);
		final var config = data(unassignedEntityIdKey(userId));
		config.setFilter(filter);
		final var createdId = id();
		given(dataConfigDao.save(config)).willReturn(createdId);

		// WHEN
		Long result = biz.saveConfiguration(config);

		// THEN
		and.then(result).as("Saved, as it changes nothing").isEqualTo(createdId.getEntityId());
	}

	@Test
	public void output_create() {
		// GIVEN
		final var config = output(unassignedEntityIdKey(userId));
		final var createdId = id();
		given(outputConfigDao.save(config)).willReturn(createdId);

		// WHEN
		Long result = biz.saveConfiguration(config);

		// THEN
		and.then(result).as("ID of the new configuration returned").isEqualTo(createdId.getEntityId());
	}

	@Test
	public void destination_create() {
		// GIVEN
		final var config = destination(unassignedEntityIdKey(userId));
		final var createdId = id();
		given(destinationConfigDao.save(config)).willReturn(createdId);

		// WHEN
		Long result = biz.saveConfiguration(config);

		// THEN
		and.then(result).as("ID of the new configuration returned").isEqualTo(createdId.getEntityId());
	}

}
