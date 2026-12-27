/* ==================================================================
 * DefaultUserExportJobsService_DaoTests.java - 28/12/2026 2:00:00 pm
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

package net.solarnetwork.central.user.datum.export.jobs.test;

import static net.solarnetwork.central.domain.UserLongCompositePK.unassignedEntityIdKey;
import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static org.assertj.core.api.BDDAssertions.then;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import net.solarnetwork.central.datum.export.domain.OutputCompressionType;
import net.solarnetwork.central.datum.export.domain.ScheduleType;
import net.solarnetwork.central.user.dao.UserNodeDao;
import net.solarnetwork.central.user.datum.export.biz.dao.DaoUserExportTaskBiz;
import net.solarnetwork.central.user.datum.export.dao.mybatis.MyBatisUserAdhocDatumExportTaskInfoDao;
import net.solarnetwork.central.user.datum.export.dao.mybatis.MyBatisUserDataConfigurationDao;
import net.solarnetwork.central.user.datum.export.dao.mybatis.MyBatisUserDatumExportConfigurationDao;
import net.solarnetwork.central.user.datum.export.dao.mybatis.MyBatisUserDatumExportTaskInfoDao;
import net.solarnetwork.central.user.datum.export.dao.mybatis.MyBatisUserDestinationConfigurationDao;
import net.solarnetwork.central.user.datum.export.dao.mybatis.MyBatisUserOutputConfigurationDao;
import net.solarnetwork.central.user.datum.export.dao.mybatis.test.AbstractMyBatisUserDaoTestSupport;
import net.solarnetwork.central.user.datum.export.domain.UserDataConfiguration;
import net.solarnetwork.central.user.datum.export.domain.UserDatumExportConfiguration;
import net.solarnetwork.central.user.datum.export.domain.UserDestinationConfiguration;
import net.solarnetwork.central.user.datum.export.domain.UserOutputConfiguration;
import net.solarnetwork.central.user.datum.export.jobs.DefaultUserExportJobsService;

/**
 * Test cases for the {@link DefaultUserExportJobsService} class, using the
 * database.
 *
 * @author matt
 * @version 1.0
 */
public class DefaultUserExportJobsService_DaoTests extends AbstractMyBatisUserDaoTestSupport {

	private Long userId;
	private MyBatisUserDatumExportConfigurationDao exportDao;
	private MyBatisUserDataConfigurationDao dataDao;
	private MyBatisUserDestinationConfigurationDao destinationDao;
	private MyBatisUserOutputConfigurationDao outputDao;
	private DefaultUserExportJobsService service;

	@BeforeEach
	public void setupService() {
		userId = storeNewUser(TEST_EMAIL);
		exportDao = new MyBatisUserDatumExportConfigurationDao();
		exportDao.setSqlSessionFactory(getSqlSessionFactory());
		dataDao = new MyBatisUserDataConfigurationDao();
		dataDao.setSqlSessionFactory(getSqlSessionFactory());
		destinationDao = new MyBatisUserDestinationConfigurationDao();
		destinationDao.setSqlSessionFactory(getSqlSessionFactory());
		outputDao = new MyBatisUserOutputConfigurationDao();
		outputDao.setSqlSessionFactory(getSqlSessionFactory());
		final var taskDao = new MyBatisUserDatumExportTaskInfoDao();
		taskDao.setSqlSessionFactory(getSqlSessionFactory());
		final var adhocTaskDao = new MyBatisUserAdhocDatumExportTaskInfoDao();
		adhocTaskDao.setSqlSessionFactory(getSqlSessionFactory());
		final var userNodeDao = mock(UserNodeDao.class);
		given(userNodeDao.findNodeIdsForUser(any())).willReturn(Set.of(randomLong()));
		service = new DefaultUserExportJobsService(exportDao,
				new DaoUserExportTaskBiz(taskDao, adhocTaskDao, userNodeDao));
	}

	private Long addExport(String name, ScheduleType schedule, Instant date) {
		final var id = unassignedEntityIdKey(userId);
		final var now = Instant.now();
		final var export = new UserDatumExportConfiguration(id, now, name, schedule, 0, date);
		export.setUserDataConfigurationId(
				dataDao.save(new UserDataConfiguration(id, now, name, "test")).getEntityId());
		export.setUserOutputConfigurationId(outputDao
				.save(new UserOutputConfiguration(id, now, name, "test", OutputCompressionType.None))
				.getEntityId());
		export.setUserDestinationConfigurationId(destinationDao
				.save(new UserDestinationConfiguration(id, now, name, "test")).getEntityId());
		return exportDao.save(export).getEntityId();
	}

	/** Get the name and date of the task of each export. */
	private List<String> tasks() {
		return jdbcTemplate.query("""
				SELECT c.cname, t.export_date, d.config->>'name' AS task_name
				FROM solaruser.user_export_task t
				INNER JOIN solaruser.user_export_datum_conf c ON c.id = t.conf_id
				INNER JOIN solarnet.sn_datum_export_task d ON d.id = t.task_id
				WHERE t.user_id = ?
				ORDER BY c.cname, t.export_date
				""", (rs, _) -> "%s %s %s".formatted(rs.getString(1), rs.getTimestamp(2).toInstant(),
				rs.getString(3)), userId);
	}

	@Test
	public void sameSchedule_eachExportHasItsOwnTasks() {
		// GIVEN
		final Instant hour = Instant.now().truncatedTo(ChronoUnit.HOURS);
		final Instant first = hour.minus(2, ChronoUnit.HOURS);
		final Instant second = hour.minus(1, ChronoUnit.HOURS);
		addExport("A", ScheduleType.Hourly, first);
		addExport("B", ScheduleType.Hourly, first);
		addExport("C", ScheduleType.Hourly, second);

		// WHEN
		final int count = service.createExportExecutionTasks(Instant.now(), ScheduleType.Hourly);
		final List<String> tasks = tasks();
		service.createExportExecutionTasks(Instant.now(), ScheduleType.Hourly);

		// THEN
		// @formatter:off
		then(count)
			.as("All exports found")
			.isEqualTo(3)
			;
		then(tasks)
			.as("Every export has a task for each of its hours")
			.containsExactly(
					"A %s A".formatted(first), "A %s A".formatted(second),
					"B %s B".formatted(first), "B %s B".formatted(second),
					"C %s C".formatted(second))
			;
		then(tasks())
			.as("The same tasks are not made again")
			.isEqualTo(tasks)
			;
		// @formatter:on
	}

}
