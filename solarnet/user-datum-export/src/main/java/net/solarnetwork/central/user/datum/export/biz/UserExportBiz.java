/* ==================================================================
 * UserExportBiz.java - 22/03/2018 8:33:56 PM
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

package net.solarnetwork.central.user.datum.export.biz;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.jspecify.annotations.Nullable;
import net.solarnetwork.central.dao.UserRelatedIdentifiableConfigurationEntity;
import net.solarnetwork.central.datum.export.biz.DatumExportDestinationService;
import net.solarnetwork.central.datum.export.biz.DatumExportOutputFormatService;
import net.solarnetwork.central.datum.export.domain.DatumExportState;
import net.solarnetwork.central.user.datum.export.domain.UserAdhocDatumExportTaskInfo;
import net.solarnetwork.central.user.datum.export.domain.UserDatumExportConfiguration;
import net.solarnetwork.central.user.datum.export.domain.UserDatumExportTaskInfo;
import net.solarnetwork.domain.LocalizedServiceInfo;

/**
 * Service API for user export feature.
 *
 * @author matt
 * @version 1.3
 */
public interface UserExportBiz {

	/**
	 * Get a list of all available output format services.
	 *
	 * @return the available services, never {@code null}
	 */
	Iterable<DatumExportOutputFormatService> availableOutputFormatServices();

	/**
	 * Get a list of all available destination services.
	 *
	 * @return the available services, never {@code null}
	 */
	Iterable<DatumExportDestinationService> availableDestinationServices();

	/**
	 * Get a localized list of all available compression type information.
	 *
	 * @param locale
	 *        the desired locale
	 * @return the compression type info
	 */
	Iterable<LocalizedServiceInfo> availableOutputCompressionTypes(Locale locale);

	/**
	 * Get a localized list of all available schedule type information.
	 *
	 * @param locale
	 *        the desired locale
	 * @return the schedule type info
	 */
	Iterable<LocalizedServiceInfo> availableScheduleTypes(Locale locale);

	/**
	 * Get a localized list of all available aggregation type information.
	 *
	 * @param locale
	 *        the desired locale
	 * @return the aggregation type info
	 */
	Iterable<LocalizedServiceInfo> availableAggregationTypes(Locale locale);

	/**
	 * Get a saved datum export configuration.
	 *
	 * @param userId
	 *        the user ID to get configurations for
	 * @param id
	 *        the ID of the configuration to get
	 * @return the configuration, or {@code null} if not available
	 */
	@Nullable
	UserDatumExportConfiguration datumExportConfigurationForUser(Long userId, Long id);

	/**
	 * Save a datum export configuration for a user.
	 *
	 * <p>
	 * A configuration without an assigned primary key is created. Otherwise the
	 * existing configuration with that primary key is updated. Either way, the
	 * configuration is associated with the security token of the active user,
	 * or with none if a token is not used.
	 * </p>
	 *
	 * <p>
	 * If {@code configuration} has no minimum export date, a new one starts
	 * with the current hour, day, week, or month of its schedule, in the time
	 * zone of the user, and an existing one continues from the date it has. The
	 * date is saved as the start of its hour, day, week, or month.
	 * </p>
	 *
	 * @param configuration
	 *        the configuration to save
	 * @return the primary key of the saved configuration
	 * @throws net.solarnetwork.central.security.AuthorizationException
	 *         if {@code configuration} has an assigned primary key, and the
	 *         user has no configuration with that key, or if it refers to a
	 *         data, output, or destination configuration that the user does not
	 *         have
	 * @throws net.solarnetwork.central.ValidationException
	 *         if {@code configuration} has the ad hoc schedule
	 */
	Long saveDatumExportConfiguration(UserDatumExportConfiguration configuration);

	/**
	 * Delete a specific datum export configuration.
	 *
	 * @param configuration
	 *        the configuration to delete
	 */
	void deleteDatumExportConfiguration(UserDatumExportConfiguration configuration);

	/**
	 * Get a list of all available datum export configurations for a given user.
	 *
	 * @param userId
	 *        the user ID to get configurations for
	 * @return the available configurations, never {@code null}
	 */
	List<UserDatumExportConfiguration> datumExportsForUser(Long userId);

	/**
	 * Get a specific configuration kind for a given user.
	 *
	 * @param <T>
	 *        the desired configuration type
	 * @param userId
	 *        the user ID to get configurations for
	 * @param configurationClass
	 *        the configuration type to get
	 * @param id
	 *        the primary key of the configuration to get
	 * @return the configuration, or {@code null} if not available
	 */
	<T extends UserRelatedIdentifiableConfigurationEntity<?>> @Nullable T configurationForUser(
			Long userId, Class<T> configurationClass, Long id);

	/**
	 * Save a configuration for a user.
	 *
	 * <p>
	 * A configuration without an assigned primary key is created. Otherwise the
	 * existing configuration with that primary key is updated. Either way, the
	 * configuration is associated with the security token of the active user,
	 * or with none if a token is not used.
	 * </p>
	 *
	 * @param configuration
	 *        the configuration to save
	 * @return the primary key of the saved configuration
	 * @throws net.solarnetwork.central.security.AuthorizationException
	 *         if {@code configuration} has an assigned primary key, and the
	 *         user has no configuration with that key
	 * @throws net.solarnetwork.central.ValidationException
	 *         if {@code configuration} is for an output or destination, and
	 *         does not have a supported service, or has destination settings
	 *         the service does not support, or is for data with virtual IDs
	 */
	Long saveConfiguration(UserRelatedIdentifiableConfigurationEntity<?> configuration);

	/**
	 * Delete a specific configuration.
	 *
	 * @param configuration
	 *        the configuration to delete
	 */
	void deleteConfiguration(UserRelatedIdentifiableConfigurationEntity<?> configuration);

	/**
	 * Get a list of all available data export configurations for a given user.
	 *
	 * @param <T>
	 *        the desired configuration type
	 * @param userId
	 *        the user ID to get configurations for
	 * @param configurationClass
	 *        the desired configuration type
	 * @return the available configurations, never {@code null}
	 */
	<T extends UserRelatedIdentifiableConfigurationEntity<?>> List<T> configurationsForUser(Long userId,
			Class<T> configurationClass);

	/**
	 * Submit a datum export configuration for execution, returning the task
	 * created.
	 *
	 * @param configuration
	 *        the configuration to save the tasks for
	 * @param exportDate
	 *        the export date to use
	 * @return the created task, never {@code null}
	 * @throws IllegalArgumentException
	 *         if {@code configuration} is not complete enough to create an
	 *         export task
	 */
	UserDatumExportTaskInfo saveDatumExportTaskForConfiguration(
			UserDatumExportConfiguration configuration, Instant exportDate);

	/**
	 * Submit an ad hoc datum export configuration for execution, returning the
	 * task created.
	 *
	 * @param configuration
	 *        the configuration to save the task for
	 * @return the created task, never {@code null}
	 * @throws net.solarnetwork.central.ValidationException
	 *         if {@code configuration} has no date range, or one that does not
	 *         end after it starts, or virtual IDs, or no output or destination
	 *         with a supported service, or destination settings the service
	 *         does not support, or the user has no nodes to export datum from
	 * @since 1.1
	 */
	UserAdhocDatumExportTaskInfo saveAdhocDatumExportTaskForConfiguration(
			UserDatumExportConfiguration configuration);

	/**
	 * Find all available ad hoc export tasks for a given user.
	 *
	 * @param userId
	 *        the ID of the user to get tasks for
	 * @param states
	 *        if provided, a specific set of states to filter the results by
	 *        (only tasks in one of the given states are returned)
	 * @param success
	 *        if provided, filter the results to only include jobs with a
	 *        matching success flag
	 * @return the matching tasks, never {@code null}
	 * @since 1.1
	 */
	List<UserAdhocDatumExportTaskInfo> adhocExportTasksForUser(Long userId,
			@Nullable Set<DatumExportState> states, @Nullable Boolean success);

}
