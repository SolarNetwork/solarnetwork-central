/* ==================================================================
 * DefaultUserExportJobsService.java - 19/04/2018 6:37:47 AM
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

package net.solarnetwork.central.user.datum.export.jobs;

import static net.solarnetwork.util.ObjectUtils.requireNonNullArgument;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import net.solarnetwork.central.datum.export.domain.ScheduleType;
import net.solarnetwork.central.user.datum.export.biz.UserExportTaskBiz;
import net.solarnetwork.central.user.datum.export.dao.UserDatumExportConfigurationDao;
import net.solarnetwork.central.user.datum.export.domain.UserDatumExportConfiguration;
import net.solarnetwork.central.user.datum.export.domain.UserDatumExportTaskInfo;

/**
 * Helper class for user export jobs.
 *
 * @author matt
 * @version 2.1
 */
public class DefaultUserExportJobsService implements UserExportJobsService {

	private final UserDatumExportConfigurationDao configurationDao;
	private final UserExportTaskBiz taskBiz;

	private final Logger log = LoggerFactory.getLogger(getClass());

	/**
	 * Constructor.
	 *
	 * @param configurationDao
	 *        the configuration DAO
	 * @param taskBiz
	 *        the task service
	 * @throws IllegalArgumentException
	 *         if any argument is {@code null}
	 */
	public DefaultUserExportJobsService(UserDatumExportConfigurationDao configurationDao,
			UserExportTaskBiz taskBiz) {
		super();
		this.configurationDao = requireNonNullArgument(configurationDao, "configurationDao");
		this.taskBiz = requireNonNullArgument(taskBiz, "taskBiz");
	}

	@Override
	public int createExportExecutionTasks(Instant date, ScheduleType scheduleType) {
		// NOTE in time as the number of users grows we could enhance this job and the DAO API to restrict
		// the execution to a range of user IDs so different jobs could run in parallel without overlapping
		if ( scheduleType == null ) {
			throw new IllegalArgumentException("scheduleType must be provided");
		}
		List<UserDatumExportConfiguration> configs = configurationDao.findForExecution(date,
				scheduleType);
		for ( UserDatumExportConfiguration config : configs ) {
			ZoneId zone = config.zone();
			ZonedDateTime maxExportDate = scheduleType.exportDate(date.atZone(zone));
			while ( scheduleType.nextExportDate(maxExportDate).isAfter(ZonedDateTime.now(zone)) ) {
				maxExportDate = scheduleType.previousExportDate(maxExportDate);
			}

			final Instant minExportDate = config.getMinimumExportDate();
			ZonedDateTime currExportDate = (minExportDate != null
					? scheduleType.exportDate(minExportDate.atZone(zone))
					: maxExportDate);
			try {
				while ( !currExportDate.isAfter(maxExportDate) ) {
					UserDatumExportTaskInfo task = taskBiz.submitDatumExportConfiguration(config,
							currExportDate.toInstant());
					if ( task != null ) {
						log.info("Submitted user datum export task {}", task);
					}
					currExportDate = scheduleType.nextExportDate(currExportDate);
				}
			} catch ( Exception e ) {
				log.error("Error submitting user {} export task for config {}", config.getUserId(),
						config.getId(), e);
			}
		}

		return configs.size();
	}

}
