/* ==================================================================
 * DaoUserExportBiz_DaoTests.java - 28/12/2026 6:00:00 pm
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
import static org.assertj.core.api.BDDAssertions.from;
import static org.assertj.core.api.BDDAssertions.then;
import static org.mockito.Mockito.mock;
import java.time.Instant;
import java.time.InstantSource;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.security.crypto.encrypt.Encryptors;
import net.solarnetwork.central.datum.export.domain.OutputCompressionType;
import net.solarnetwork.central.datum.export.domain.ScheduleType;
import net.solarnetwork.central.domain.UserLongCompositePK;
import net.solarnetwork.central.user.datum.export.biz.UserExportTaskBiz;
import net.solarnetwork.central.user.datum.export.biz.dao.DaoUserExportBiz;
import net.solarnetwork.central.user.datum.export.dao.UserAdhocDatumExportTaskInfoDao;
import net.solarnetwork.central.user.datum.export.dao.UserDatumExportTaskInfoDao;
import net.solarnetwork.central.user.datum.export.dao.mybatis.MyBatisUserDataConfigurationDao;
import net.solarnetwork.central.user.datum.export.dao.mybatis.MyBatisUserDatumExportConfigurationDao;
import net.solarnetwork.central.user.datum.export.dao.mybatis.MyBatisUserDestinationConfigurationDao;
import net.solarnetwork.central.user.datum.export.dao.mybatis.MyBatisUserOutputConfigurationDao;
import net.solarnetwork.central.user.datum.export.dao.mybatis.test.AbstractMyBatisUserDaoTestSupport;
import net.solarnetwork.central.user.datum.export.domain.UserDataConfiguration;
import net.solarnetwork.central.user.datum.export.domain.UserDatumExportConfiguration;
import net.solarnetwork.central.user.datum.export.domain.UserDestinationConfiguration;
import net.solarnetwork.central.user.datum.export.domain.UserOutputConfiguration;
import net.solarnetwork.central.user.domain.User;

/**
 * Test cases for the {@link DaoUserExportBiz} class, using the database.
 *
 * @author matt
 * @version 1.0
 */
public class DaoUserExportBiz_DaoTests extends AbstractMyBatisUserDaoTestSupport {

	private static final ZoneId ZONE = ZoneId.of(TEST_TZ);

	/** The time that exports are saved at, in the middle of a month. */
	private static final LocalDateTime NOW = LocalDateTime.parse("2026-10-27T15:35:10");

	private Long userId;
	private MyBatisUserDatumExportConfigurationDao exportDao;
	private Long dataId;
	private Long outputId;
	private Long destinationId;
	private DaoUserExportBiz biz;

	@BeforeEach
	public void setupService() {
		setupTestLocation();
		final User user = createNewUser(TEST_EMAIL);
		user.setLocationId(TEST_LOC_ID);
		userId = userDao.save(user);

		exportDao = new MyBatisUserDatumExportConfigurationDao();
		exportDao.setSqlSessionFactory(getSqlSessionFactory());
		final var dataDao = new MyBatisUserDataConfigurationDao();
		dataDao.setSqlSessionFactory(getSqlSessionFactory());
		final var destinationDao = new MyBatisUserDestinationConfigurationDao();
		destinationDao.setSqlSessionFactory(getSqlSessionFactory());
		final var outputDao = new MyBatisUserOutputConfigurationDao();
		outputDao.setSqlSessionFactory(getSqlSessionFactory());

		final var id = unassignedEntityIdKey(userId);
		final Instant now = instant(NOW);
		dataId = dataDao.save(new UserDataConfiguration(id, now, "data", "test")).getEntityId();
		outputId = outputDao
				.save(new UserOutputConfiguration(id, now, "output", "test", OutputCompressionType.None))
				.getEntityId();
		destinationId = destinationDao
				.save(new UserDestinationConfiguration(id, now, "destination", "test")).getEntityId();

		biz = new DaoUserExportBiz(InstantSource.fixed(now), userDao, exportDao, dataDao, destinationDao,
				outputDao, mock(UserDatumExportTaskInfoDao.class),
				mock(UserAdhocDatumExportTaskInfoDao.class), mock(UserExportTaskBiz.class),
				Encryptors.noOpText(), List.of(), List.of());
	}

	private static Instant instant(LocalDateTime date) {
		return date.atZone(ZONE).toInstant();
	}

	/** Save an export like an API request does. */
	private UserLongCompositePK save(UserLongCompositePK id, String name, ScheduleType schedule,
			@Nullable LocalDateTime date) {
		final var export = new UserDatumExportConfiguration(id, instant(NOW), name, schedule, 0,
				date != null ? instant(date) : null);
		export.setUserDataConfigurationId(dataId);
		export.setUserOutputConfigurationId(outputId);
		export.setUserDestinationConfigurationId(destinationId);
		return new UserLongCompositePK(userId, biz.saveDatumExportConfiguration(export));
	}

	private boolean isDue(UserLongCompositePK id, ScheduleType schedule, LocalDateTime date) {
		return exportDao.findForExecution(instant(date), schedule).stream()
				.anyMatch(e -> id.equals(e.getId()));
	}

	/**
	 * A new export runs as soon as its first hour, day, week, or month is over.
	 */
	@ParameterizedTest
	@CsvSource(delimiter = '|', textBlock = """
			Hourly  | 2026-10-27T15:00 | 2026-10-27T16:00
			Daily   | 2026-10-27T00:00 | 2026-10-28T00:00
			Weekly  | 2026-10-26T00:00 | 2026-11-02T00:00
			Monthly | 2026-10-01T00:00 | 2026-11-01T00:00
			""")
	public void create_noDate(ScheduleType schedule, LocalDateTime start, LocalDateTime end) {
		// WHEN
		final var id = save(unassignedEntityIdKey(userId), "New", schedule, null);

		// THEN
		// @formatter:off
		then(exportDao.get(id, userId))
			.as("Starts with the current period")
			.returns(start, from(UserDatumExportConfiguration::getStartingExportDate))
			;
		then(isDue(id, schedule, end))
			.as("Runs when the current period is over")
			.isTrue()
			;
		// @formatter:on
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', textBlock = """
			Hourly  | 2026-10-20T08:00
			Daily   | 2026-10-20T00:00
			Weekly  | 2026-10-19T00:00
			Monthly | 2026-09-01T00:00
			""")
	public void update_noDate_isKept(ScheduleType schedule, LocalDateTime date) {
		// GIVEN
		final var id = save(unassignedEntityIdKey(userId), "Before", schedule, date);

		// WHEN
		save(id, "After", schedule, null);

		// THEN
		// @formatter:off
		then(exportDao.get(id, userId))
			.as("Other properties are updated")
			.returns("After", from(UserDatumExportConfiguration::getName))
			.as("Date is kept")
			.returns(date, from(UserDatumExportConfiguration::getStartingExportDate))
			;
		// @formatter:on
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', textBlock = """
			Hourly  | 2026-09-16T06:00 | 2026-09-16T07:00
			Daily   | 2026-09-16T00:00 | 2026-09-17T00:00
			Weekly  | 2026-09-14T00:00 | 2026-09-21T00:00
			Monthly | 2026-09-01T00:00 | 2026-10-01T00:00
			""")
	public void update_date(ScheduleType schedule, LocalDateTime start, LocalDateTime end) {
		// GIVEN
		final var id = save(unassignedEntityIdKey(userId), "Before", schedule, null);

		// WHEN
		save(id, "After", schedule, LocalDateTime.parse("2026-09-16T06:30"));

		// THEN
		// @formatter:off
		then(exportDao.get(id, userId))
			.as("Continues with the period that has the given date")
			.returns(start, from(UserDatumExportConfiguration::getStartingExportDate))
			;
		then(isDue(id, schedule, end))
			.as("Runs when that period is over")
			.isTrue()
			;
		// @formatter:on
	}

	/**
	 * An export continues from the same date with another schedule, but from
	 * the start of the hour, day, week, or month with the date, or it would run
	 * too late.
	 */
	@ParameterizedTest
	@CsvSource(delimiter = '|', textBlock = """
			Daily   | 2026-10-27T00:00 | Monthly | 2026-10-01T00:00 | 2026-11-01T00:00
			Daily   | 2026-10-27T00:00 | Weekly  | 2026-10-26T00:00 | 2026-11-02T00:00
			Hourly  | 2026-10-27T15:00 | Daily   | 2026-10-27T00:00 | 2026-10-28T00:00
			Monthly | 2026-10-01T00:00 | Daily   | 2026-10-01T00:00 | 2026-10-02T00:00
			""")
	public void update_noDate_otherSchedule(ScheduleType before, LocalDateTime date, ScheduleType after,
			LocalDateTime start, LocalDateTime end) {
		// GIVEN
		final var id = save(unassignedEntityIdKey(userId), "Test", before, date);

		// WHEN
		save(id, "Test", after, null);

		// THEN
		// @formatter:off
		then(exportDao.get(id, userId))
			.as("Continues with the period that has the date")
			.returns(start, from(UserDatumExportConfiguration::getStartingExportDate))
			;
		then(isDue(id, after, end))
			.as("Runs when that period is over")
			.isTrue()
			;
		// @formatter:on
	}

	/**
	 * Exports were stored with the hour they were saved in, so they run too
	 * late the first time.
	 */
	@Test
	public void update_noDate_middleOfMonth() {
		// GIVEN
		final var id = save(unassignedEntityIdKey(userId), "Test", ScheduleType.Monthly, null);
		exportDao.updateMinimumExportDate(id.getEntityId(), userId,
				instant(LocalDateTime.parse("2026-10-27T15:00")));

		// WHEN
		save(id, "Test", ScheduleType.Monthly, null);

		// THEN
		// @formatter:off
		then(exportDao.get(id, userId))
			.as("The same month is exported")
			.returns(LocalDateTime.parse("2026-10-01T00:00"),
					from(UserDatumExportConfiguration::getStartingExportDate))
			;
		then(isDue(id, ScheduleType.Monthly, LocalDateTime.parse("2026-11-01T00:00")))
			.as("Runs when the month is over")
			.isTrue()
			;
		// @formatter:on
	}

}
