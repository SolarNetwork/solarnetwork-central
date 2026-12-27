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
import static org.mockito.Mockito.never;
import java.time.Instant;
import java.time.InstantSource;
import java.util.List;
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
import org.springframework.security.crypto.encrypt.Encryptors;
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

	@Captor
	private ArgumentCaptor<UserDatumExportConfiguration> exportCaptor;

	private Long userId;
	private DaoUserExportBiz biz;

	@BeforeEach
	public void setup() {
		userId = randomLong();
		biz = new DaoUserExportBiz(CLOCK, userDao, datumExportConfigDao, dataConfigDao,
				destinationConfigDao, outputConfigDao, taskDao, adhocTaskDao, userExportTaskBiz,
				Encryptors.noOpText(), List.of(), List.of());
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
		return new UserOutputConfiguration(id, Instant.now(), randomString(), randomString(),
				OutputCompressionType.None);
	}

	private UserDestinationConfiguration destination(UserLongCompositePK id) {
		return new UserDestinationConfiguration(id, Instant.now(), randomString(), randomString());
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

}
