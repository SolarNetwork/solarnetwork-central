/* ==================================================================
 * MyBatisUserDatumExportTaskInfoDaoTests.java - 18/04/2018 9:43:43 AM
 *
 * Copyright 2018 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.user.datum.export.dao.mybatis.test;

import static net.solarnetwork.central.domain.UserLongCompositePK.unassignedEntityIdKey;
import static net.solarnetwork.central.test.CommonDbTestUtils.MS_CLOCK;
import static net.solarnetwork.central.test.CommonDbTestUtils.allTableData;
import static net.solarnetwork.central.test.CommonTestUtils.randomString;
import static org.assertj.core.api.BDDAssertions.and;
import static org.assertj.core.api.BDDAssertions.from;
import static org.assertj.core.api.BDDAssertions.then;
import static org.assertj.core.api.InstanceOfAssertFactories.map;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;
import static org.hamcrest.Matchers.sameInstance;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import net.solarnetwork.central.datum.export.dao.mybatis.MyBatisDatumExportTaskInfoDao;
import net.solarnetwork.central.datum.export.domain.BasicConfiguration;
import net.solarnetwork.central.datum.export.domain.DatumExportState;
import net.solarnetwork.central.datum.export.domain.DatumExportTaskInfo;
import net.solarnetwork.central.datum.export.domain.ScheduleType;
import net.solarnetwork.central.domain.UserLongCompositePK;
import net.solarnetwork.central.user.datum.export.dao.mybatis.MyBatisUserDatumExportConfigurationDao;
import net.solarnetwork.central.user.datum.export.dao.mybatis.MyBatisUserDatumExportTaskInfoDao;
import net.solarnetwork.central.user.datum.export.domain.UserDatumExportConfiguration;
import net.solarnetwork.central.user.datum.export.domain.UserDatumExportTaskInfo;
import net.solarnetwork.central.user.datum.export.domain.UserDatumExportTaskPK;
import net.solarnetwork.central.user.domain.User;

/**
 * Test cases for the {@link MyBatisUserDatumExportTaskInfoDao} class.
 *
 * @author matt
 * @version 2.3
 */
@SuppressWarnings("static-access")
public class MyBatisUserDatumExportTaskInfoDaoTests extends AbstractMyBatisUserDaoTestSupport {

	private MyBatisUserDatumExportConfigurationDao confDao;
	private MyBatisDatumExportTaskInfoDao datumTaskDao;
	private MyBatisUserDatumExportTaskInfoDao dao;

	private User user;
	private UserDatumExportConfiguration userDatumExportConfig;
	private UserDatumExportTaskInfo info;

	@BeforeEach
	public void setUp() throws Exception {
		dao = new MyBatisUserDatumExportTaskInfoDao();
		dao.setSqlSessionFactory(getSqlSessionFactory());

		confDao = new MyBatisUserDatumExportConfigurationDao();
		confDao.setSqlSessionFactory(getSqlSessionFactory());

		datumTaskDao = new MyBatisDatumExportTaskInfoDao();
		datumTaskDao.setSqlSessionFactory(getSqlSessionFactory());

		this.user = createNewUser(TEST_EMAIL);
		assertThat("Test user", this.user, notNullValue());

		this.userDatumExportConfig = createNewUserDatumExportConfig();
		assertThat("Test user datum export config", this.userDatumExportConfig, notNullValue());

		info = null;
	}

	private UserDatumExportConfiguration createNewUserDatumExportConfig() {
		UserDatumExportConfiguration conf = new UserDatumExportConfiguration(
				unassignedEntityIdKey(this.user.getId()), MS_CLOCK.instant(), TEST_NAME,
				ScheduleType.Weekly, 2, MS_CLOCK.instant());

		UserLongCompositePK id = confDao.save(conf);
		assertThat("Primary key assigned", id, notNullValue());

		return conf.copyWithId(id);
	}

	@Test
	public void storeNew() {
		Instant date = LocalDateTime.of(2017, 4, 18, 9, 0, 0).toInstant(ZoneOffset.UTC);
		UserDatumExportTaskInfo info = new UserDatumExportTaskInfo(
				new UserDatumExportTaskPK(this.user.getId(), ScheduleType.Hourly, date,
						this.userDatumExportConfig.getConfigId()),
				MS_CLOCK.instant());
		info.setConfig(this.userDatumExportConfig);

		UserDatumExportTaskPK id = dao.save(info);
		assertThat("Primary key assigned", id, notNullValue());
		assertThat("Primary key matches", id, equalTo(info.getId()));

		// @formatter:off
		then(datumExportTaskRows())
			.as("Datum export task row created")
			.hasSize(1)
			.element(0, map(String.class, Object.class))
			.as("User ID copied to datum export task")
			.containsEntry("user_id", this.user.getId())
			.as("No token available to copy, as from a cookie authenticated session")
			.containsEntry("auth_token", null)
			;
		// @formatter:on

		// stash results for other tests to use
		info.setId(id);
		this.info = info;
	}

	@Test
	public void storeNew_sameSchedule_otherConfiguration() {
		// GIVEN
		storeNew();
		final UserDatumExportTaskInfo other = new UserDatumExportTaskInfo(this.user.getId(),
				ScheduleType.Hourly, this.info.getExportDate(),
				createNewUserDatumExportConfig().getConfigId(), MS_CLOCK.instant());
		other.setConfig(this.userDatumExportConfig);

		// WHEN
		final UserDatumExportTaskPK otherId = dao.save(other);
		final UserDatumExportTaskPK otherIdAgain = dao.save(other);

		// THEN
		final UserDatumExportTaskInfo result = dao.get(this.info.getId(), this.user.getId());
		final UserDatumExportTaskInfo otherResult = dao.get(otherId, this.user.getId());
		// @formatter:off
		then(datumExportTaskRows())
			.as("Each configuration has its own task, which is not made again")
			.hasSize(2)
			;
		then(otherIdAgain)
			.as("Same key returned")
			.isEqualTo(otherId)
			;
		then(result)
			.as("First task is that of its own configuration")
			.returns(this.userDatumExportConfig.getConfigId(),
					from(UserDatumExportTaskInfo::getUserDatumExportConfigurationId))
			;
		then(otherResult)
			.as("Second task is that of its own configuration")
			.isNotNull()
			.returns(other.getUserDatumExportConfigurationId(),
					from(UserDatumExportTaskInfo::getUserDatumExportConfigurationId))
			.extracting(UserDatumExportTaskInfo::getTaskId)
			.as("Tasks are not shared")
			.isNotEqualTo(result.getTaskId())
			;
		// @formatter:on

		// WHEN
		dao.delete(otherResult);

		// THEN
		then(dao.get(otherId, this.user.getId())).as("Second task deleted").isNull();
		then(dao.get(this.info.getId(), this.user.getId())).as("First task kept").isNotNull();
	}

	@Test
	public void storeNew_withToken() {
		// GIVEN
		Instant date = LocalDateTime.of(2017, 4, 18, 9, 0, 0).toInstant(ZoneOffset.UTC);
		UserDatumExportTaskInfo info = new UserDatumExportTaskInfo(
				new UserDatumExportTaskPK(this.user.getId(), ScheduleType.Hourly, date,
						this.userDatumExportConfig.getConfigId()),
				MS_CLOCK.instant());
		info.setConfig(this.userDatumExportConfig);
		info.setTokenId(randomString());

		// WHEN
		UserDatumExportTaskPK id = dao.save(info);

		// THEN
		then(id).as("Primary key assigned").isEqualTo(info.getId());

		// @formatter:off
		and.then(datumExportTaskRows())
			.as("Datum export task row created")
			.hasSize(1)
			.element(0, map(String.class, Object.class))
			.as("User ID copied to datum export task")
			.containsEntry("user_id", this.user.getId())
			.as("Token copied to datum export task")
			.containsEntry("auth_token", info.getTokenId())
			;
		// @formatter:on

		// stash results for other tests to use
		info.setId(id);
		this.info = info;
	}

	@Test
	public void getByPrimaryKey_withToken() {
		// GIVEN
		storeNew_withToken();

		// WHEN
		UserDatumExportTaskInfo info = dao.get(this.info.getId(), this.user.getId());

		// THEN
		// @formatter:off
		then(info)
			.as("Found by PK")
			.isNotNull()
			.as("Token not populated on load: it is read from the associated task")
			.returns(null, from(UserDatumExportTaskInfo::getTokenId))
			;

		and.then(info.getTask())
			.as("Datum export task provided")
			.isNotNull()
			.as("User ID provided without joining back to the user tables")
			.returns(this.user.getId(), from(DatumExportTaskInfo::getUserId))
			.as("Token provided without joining back to the user tables")
			.returns(this.info.getTokenId(), from(DatumExportTaskInfo::getTokenId))
			;
		// @formatter:on
	}

	private List<Map<String, Object>> datumExportTaskRows() {
		return jdbcTemplate.queryForList("select * from solarnet.sn_datum_export_task");
	}

	@Test
	public void getByPrimaryKey() {
		storeNew();
		UserDatumExportTaskInfo info = dao.get(this.info.getId(), this.user.getId());
		assertThat("Found by PK", info, notNullValue());
		assertThat("PK", info.getId(), equalTo(this.info.getId()));
		assertThat("Created assigned", info.getCreated(), notNullValue());
		assertThat("User ID", info.getUserId(), equalTo(this.user.getId()));
		assertThat("Schedule type", info.getScheduleType(), equalTo(ScheduleType.Hourly));
		assertThat("Config", info.getConfig(), notNullValue());
		assertThat("Export date", info.getExportDate(), sameInstance(info.getId().getDate()));
		assertThat("Modified date not used", info.getModified(), nullValue());
		assertThat("Task ID", info.getTaskId(), notNullValue());
		assertThat("Config ID", info.getUserDatumExportConfigurationId(),
				equalTo(this.userDatumExportConfig.getConfigId()));

		// stash results for other tests to use
		this.info = info;
	}

	@Test
	public void update() {
		storeNew();

		// updates are actually NOT allowed; we will get back the same task ID and
		// no properties will change when we check

		UserDatumExportTaskInfo info = dao.get(this.info.getId(), this.user.getId());
		Instant originalCreated = info.getCreated();
		info.setCreated(MS_CLOCK.instant());
		((BasicConfiguration) info.getConfig()).setHourDelayOffset(1);

		UserDatumExportTaskPK id = dao.save(info);
		assertThat("PK unchanged", id, equalTo(this.info.getId()));

		UserDatumExportTaskInfo updatedConf = dao.get(id, this.user.getId());
		assertThat("Found by PK", updatedConf, notNullValue());
		assertThat("New entity returned", updatedConf, not(sameInstance(this.info)));
		assertThat("PK", updatedConf.getId(), equalTo(this.info.getId()));
		assertThat("Created unchanged", updatedConf.getCreated(), equalTo(originalCreated));
		assertThat("Config unchanged", updatedConf.getConfig().getHourDelayOffset(),
				equalTo(this.info.getConfig().getHourDelayOffset()));
	}

	@Test
	public void purgeCompletedNoneCompleted() {
		// GIVEN
		getByPrimaryKey();

		// WHEN
		long result = datumTaskDao.purgeCompletedTasks(MS_CLOCK.instant());

		// THEN
		then(result).as("Deleted no expired rows").isEqualTo(0L);
		var rows = allTableData(log, jdbcTemplate, "solaruser.user_export_task", "task_id");
		// @formatter:off
		then(rows)
			.as("User export task row remains")
			.hasSize(1)
			.element(0, map(String.class, Object.class))
			.hasEntrySatisfying("task_id", id -> {
				then(id)
					.as("task_id present")
					.isNotNull()
					.as("ID for expected task")
					.hasToString(this.info.getTaskId().toString())
					;
			})
			;
		// @formatter:on
	}

	@Test
	public void purgeCompletedNoneExpired() {
		// GIVEN
		getByPrimaryKey();

		// WHEN
		long result = datumTaskDao.purgeCompletedTasks(
				MS_CLOCK.instant().truncatedTo(ChronoUnit.HOURS).plus(1, ChronoUnit.HOURS));

		// THEN
		then(result).as("Deleted no expired rows").isEqualTo(0L);

		var rows = allTableData(log, jdbcTemplate, "solaruser.user_export_task", "task_id");
		// @formatter:off
		then(rows)
			.as("User export task row remains")
			.hasSize(1)
			.element(0, map(String.class, Object.class))
			.hasEntrySatisfying("task_id", id -> {
				then(id)
					.as("task_id present")
					.isNotNull()
					.as("ID for expected task")
					.hasToString(this.info.getTaskId().toString())
					;
			})
			;
		// @formatter:on
	}

	@Test
	public void purgeCompleted() {
		// GIVEN
		getByPrimaryKey();
		DatumExportTaskInfo datumTask = datumTaskDao.get(this.info.getTaskId());
		datumTask.setStatus(DatumExportState.Completed);
		datumTask.setCompleted(MS_CLOCK.instant().truncatedTo(ChronoUnit.MINUTES));
		datumTaskDao.save(datumTask);

		UserDatumExportTaskInfo info = new UserDatumExportTaskInfo(
				new UserDatumExportTaskPK(this.user.getId(), ScheduleType.Hourly,
						LocalDateTime.of(2017, 4, 18, 10, 0, 0).toInstant(ZoneOffset.UTC),
						this.userDatumExportConfig.getConfigId()),
				MS_CLOCK.instant());
		info.setConfig(this.userDatumExportConfig);
		info = dao.get(dao.save(info), this.user.getId());
		datumTask = datumTaskDao.get(info.getTaskId());
		datumTask.setStatus(DatumExportState.Completed);
		datumTask.setCompleted(MS_CLOCK.instant().truncatedTo(ChronoUnit.HOURS));
		datumTaskDao.save(datumTask);

		// WHEN
		long result = datumTaskDao.purgeCompletedTasks(
				MS_CLOCK.instant().truncatedTo(ChronoUnit.HOURS).plus(1, ChronoUnit.HOURS));

		// THEN
		then(result).as("Deleted expired rows").isEqualTo(2L);

		var rows = allTableData(log, jdbcTemplate, "solaruser.user_export_task", "task_id");
		// @formatter:off
		then(rows)
			.as("User export task rows deleted via CASCADE on solarnet.sn_datum_export_task")
			.hasSize(0)
			;
		// @formatter:on
	}

	@Test
	public void delete() {
		// GIVEN
		storeNew();

		// WHEN
		dao.delete(this.info);

		List<Map<String, Object>> rows = jdbcTemplate
				.queryForList("select * from solaruser.user_export_task");
		assertThat("Task row deleted", rows, hasSize(0));
	}

	@Test
	public void deleteConfCascadeToTask() {
		// GIVEN
		storeNew();

		// WHEN
		confDao.delete(this.userDatumExportConfig);

		List<Map<String, Object>> rows = jdbcTemplate
				.queryForList("select * from solaruser.user_export_task");
		assertThat("Task row deleted with conf", rows, hasSize(0));
	}

}
