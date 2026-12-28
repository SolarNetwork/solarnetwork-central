/* ==================================================================
 * DaoUserExportTaskBiz.java - 5/11/2021 9:15:33 AM
 *
 * Copyright 2021 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.user.datum.export.biz.dao;

import static net.solarnetwork.util.ObjectUtils.requireNonNullArgument;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.PathMatcher;
import org.springframework.validation.BindException;
import org.springframework.validation.Errors;
import net.solarnetwork.central.ValidationException;
import net.solarnetwork.central.datum.domain.DatumFilterCommand;
import net.solarnetwork.central.datum.export.domain.BasicConfiguration;
import net.solarnetwork.central.datum.export.domain.BasicDataConfiguration;
import net.solarnetwork.central.datum.export.domain.BasicDestinationConfiguration;
import net.solarnetwork.central.datum.export.domain.BasicOutputConfiguration;
import net.solarnetwork.central.datum.export.domain.ScheduleType;
import net.solarnetwork.central.security.SecurityUtils;
import net.solarnetwork.central.user.dao.UserNodeDao;
import net.solarnetwork.central.user.datum.export.biz.UserExportTaskBiz;
import net.solarnetwork.central.user.datum.export.dao.UserAdhocDatumExportTaskInfoDao;
import net.solarnetwork.central.user.datum.export.dao.UserDatumExportTaskInfoDao;
import net.solarnetwork.central.user.datum.export.domain.UserAdhocDatumExportTaskInfo;
import net.solarnetwork.central.user.datum.export.domain.UserDatumExportConfiguration;
import net.solarnetwork.central.user.datum.export.domain.UserDatumExportTaskInfo;
import net.solarnetwork.central.user.datum.export.domain.UserDatumExportTaskPK;

/**
 * DAO implementation of {@link UserExportTaskBiz}.
 *
 * @author matt
 * @version 1.6
 */
public class DaoUserExportTaskBiz implements UserExportTaskBiz {

	private final UserDatumExportTaskInfoDao taskDao;
	private final UserAdhocDatumExportTaskInfoDao adhocTaskDao;
	private final UserNodeDao userNodeDao;

	private final Logger log = LoggerFactory.getLogger(getClass());

	/**
	 * Constructor.
	 *
	 * @param taskDao
	 *        the task DAO to use
	 * @param adhocTaskDao
	 *        the ad hoc task DAO to use
	 * @param userNodeDao
	 *        the user node DAO to use
	 * @throws IllegalArgumentException
	 *         if any argument is {@code null}
	 */
	public DaoUserExportTaskBiz(UserDatumExportTaskInfoDao taskDao,
			UserAdhocDatumExportTaskInfoDao adhocTaskDao, UserNodeDao userNodeDao) {
		super();
		this.taskDao = requireNonNullArgument(taskDao, "taskDao");
		this.adhocTaskDao = requireNonNullArgument(adhocTaskDao, "adhocTaskDao");
		this.userNodeDao = requireNonNullArgument(userNodeDao, "userNodeDao");
	}

	/**
	 * Filter a set of sources using a source ID path pattern.
	 *
	 * <p>
	 * If any arguments are {@code null}, or {@code pattern} is {@code null} or
	 * empty, then {@code sources} will be returned without filtering.
	 * Otherwise, a singleton set with just {@code pattern} will be returned.
	 * </p>
	 *
	 * @param sources
	 *        the sources to filter
	 * @param pathMatcher
	 *        the path matcher to use
	 * @param pattern
	 *        the pattern to test
	 * @return the filtered sources
	 */
	public static Set<String> filterSources(Set<String> sources, PathMatcher pathMatcher,
			String pattern) {
		if ( sources == null || sources.isEmpty() || pathMatcher == null || pattern == null
				|| !pathMatcher.isPattern(pattern) ) {
			return (pattern == null || pattern.isEmpty() ? sources : Set.of(pattern));
		}
		Set<String> result = new LinkedHashSet<>(sources);
		result.removeIf(source -> !pathMatcher.match(pattern, source));
		return result;
	}

	@Transactional(propagation = Propagation.SUPPORTS)
	@Override
	public UserAdhocDatumExportTaskInfo submitAdhocDatumExportConfiguration(
			UserDatumExportConfiguration config) {
		ScheduleType scheduleType = ScheduleType.Adhoc;

		// set up the configuration for the task(s), in which we must resolve
		// the node IDs associated with the export
		BasicConfiguration taskConfig = new BasicConfiguration(config);
		taskConfig.setSchedule(scheduleType);
		BasicDataConfiguration taskDataConfig = new BasicDataConfiguration(
				taskConfig.getDataConfiguration());
		DatumFilterCommand taskDatumFilter = new DatumFilterCommand(taskDataConfig.getDatumFilter());
		taskDatumFilter.setUserId(config.getUserId());

		if ( taskDatumFilter.getNodeId() == null ) {
			// set to all available node IDs
			Set<Long> nodeIds = userNodeDao.findNodeIdsForUser(config.getUserId());
			if ( nodeIds != null && !nodeIds.isEmpty() ) {
				taskDatumFilter.setNodeIds(nodeIds.toArray(Long[]::new));
			} else {
				log.info("User {} has no nodes available for datum export", config.getUserId());
				final Errors errors = new BindException(config, "export");
				errors.reject("error.export.nodes.required", null,
						"The account has no nodes to export datum from.");
				throw new ValidationException(errors);
			}
		}

		taskDataConfig.setDatumFilter(taskDatumFilter);
		taskConfig.setDataConfiguration(taskDataConfig);

		if ( taskConfig.getOutputConfiguration() != null
				&& !(taskConfig.getOutputConfiguration() instanceof BasicOutputConfiguration) ) {
			taskConfig.setOutputConfiguration(
					new BasicOutputConfiguration(taskConfig.getOutputConfiguration()));
		}

		if ( taskConfig.getDestinationConfiguration() != null && !(taskConfig
				.getDestinationConfiguration() instanceof BasicDestinationConfiguration) ) {
			taskConfig.setDestinationConfiguration(
					new BasicDestinationConfiguration(taskConfig.getDestinationConfiguration()));
		}

		// NOTE: assume node and source IDs will be enforced by query, using userId and tokenId
		// see net.solarnetwork.central.datum.v2.dao.jdbc.sql.DatumSqlUtils.whereStreamMetadata()

		UserAdhocDatumExportTaskInfo task = new UserAdhocDatumExportTaskInfo(config.getUserId());
		task.setCreated(Instant.now());
		task.setScheduleType(scheduleType);
		task.setConfig(taskConfig);
		task.setTokenId(SecurityUtils.currentTokenId());
		UUID pk = adhocTaskDao.save(task);
		task.setId(pk);
		return task;
	}

	@Transactional(propagation = Propagation.SUPPORTS)
	@Override
	public UserDatumExportTaskInfo submitDatumExportConfiguration(UserDatumExportConfiguration config,
			Instant exportDate) {
		ScheduleType scheduleType = config.getSchedule();
		if ( scheduleType == null ) {
			throw new IllegalArgumentException("The schedule type is required.");
		}
		if ( scheduleType == ScheduleType.Adhoc ) {
			throw new IllegalArgumentException("The Adhoc schedule type is not allowed.");
		}
		// set up the configuration for the task(s), in which we must resolve
		// the node IDs associated with the export
		BasicConfiguration taskConfig = new BasicConfiguration(config);
		BasicDataConfiguration taskDataConfig = new BasicDataConfiguration(
				taskConfig.getDataConfiguration());
		DatumFilterCommand taskDatumFilter = new DatumFilterCommand(taskDataConfig.getDatumFilter());
		taskDatumFilter.setUserId(config.getUserId());

		if ( taskDatumFilter.getNodeId() == null ) {
			// set to all available node IDs
			Set<Long> nodeIds = userNodeDao.findNodeIdsForUser(config.getUserId());
			if ( nodeIds != null && !nodeIds.isEmpty() ) {
				taskDatumFilter.setNodeIds(nodeIds.toArray(Long[]::new));
			} else {
				log.info("User {} has no nodes available for datum export", config.getUserId());
				throw new IllegalStateException("No nodes available for datum export.");
			}
		}

		taskDataConfig.setDatumFilter(taskDatumFilter);
		taskConfig.setDataConfiguration(taskDataConfig);

		if ( taskConfig.getOutputConfiguration() != null
				&& !(taskConfig.getOutputConfiguration() instanceof BasicOutputConfiguration) ) {
			taskConfig.setOutputConfiguration(
					new BasicOutputConfiguration(taskConfig.getOutputConfiguration()));
		}

		if ( taskConfig.getDestinationConfiguration() != null && !(taskConfig
				.getDestinationConfiguration() instanceof BasicDestinationConfiguration) ) {
			taskConfig.setDestinationConfiguration(
					new BasicDestinationConfiguration(taskConfig.getDestinationConfiguration()));
		}

		ZoneId zone = (config.getTimeZoneId() != null ? ZoneId.of(config.getTimeZoneId())
				: ZoneOffset.UTC);
		ZonedDateTime currExportDate = scheduleType
				.exportDate(exportDate != null ? exportDate.atZone(zone) : ZonedDateTime.now(zone));

		UserDatumExportTaskInfo task = new UserDatumExportTaskInfo(
				new UserDatumExportTaskPK(config.getUserId(), scheduleType, currExportDate.toInstant(),
						config.getConfigId()),
				Instant.now());
		task.setCreated(Instant.now());
		task.setConfig(taskConfig);
		task.setTokenId(config.getTokenId()); // copy token from config, if available
		UserDatumExportTaskPK pk = taskDao.save(task);
		task.setId(pk);
		return task;
	}

}
