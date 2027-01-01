/* ==================================================================
 * ExternalSystemConfigurationDao.java - 18/08/2022 8:32:15 am
 *
 * Copyright 2022 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.oscp.dao;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.function.Function;
import org.jspecify.annotations.Nullable;
import net.solarnetwork.central.common.dao.GenericCompositeKey2Dao;
import net.solarnetwork.central.domain.UserLongCompositePK;
import net.solarnetwork.central.oscp.domain.BaseOscpExternalSystemConfiguration;
import net.solarnetwork.central.oscp.domain.CapacityGroupConfiguration;
import net.solarnetwork.central.oscp.domain.OscpUserEvents;
import net.solarnetwork.central.oscp.domain.SystemSettings;
import net.solarnetwork.central.oscp.util.CapacityGroupTaskContext;
import net.solarnetwork.central.oscp.util.TaskContext;
import net.solarnetwork.dao.FilterableDao;

/**
 * DAO API for external system configuration DAOs.
 *
 * @author matt
 * @version 1.2
 */
public interface ExternalSystemConfigurationDao<C extends BaseOscpExternalSystemConfiguration<C>>
		extends GenericCompositeKey2Dao<C, UserLongCompositePK, Long, Long>,
		FilterableDao<C, UserLongCompositePK, ConfigurationFilter>, ExternalSystemAuthTokenDao {

	/** User event tags for Capacity Provider heartbeat events. */
	List<String> CAPACITY_PROVIDER_HEARTBEAT_TAGS = List.of(OscpUserEvents.OSCP_TAG,
			OscpUserEvents.CAPACITY_PROVIDER_TAG, OscpUserEvents.HEARTBEAT_TAG);

	/** User event tags for Capacity Provider heartbeat error events. */
	List<String> CAPACITY_PROVIDER_HEARTBEAT_ERROR_TAGS = List.of(OscpUserEvents.OSCP_TAG,
			OscpUserEvents.CAPACITY_PROVIDER_TAG, OscpUserEvents.HEARTBEAT_TAG,
			OscpUserEvents.ERROR_TAG);

	/** User event tags for Capacity Optimizer heartbeat events. */
	List<String> CAPACITY_OPTIMIZER_HEARTBEAT_TAGS = List.of(OscpUserEvents.OSCP_TAG,
			OscpUserEvents.CAPACITY_OPTIMIZER_TAG, OscpUserEvents.HEARTBEAT_TAG);

	/** User event tags for Capacity Optimizer heartbeat error events. */
	List<String> CAPACITY_OPTIMIZER_HEARTBEAT_ERROR_TAGS = List.of(OscpUserEvents.OSCP_TAG,
			OscpUserEvents.CAPACITY_OPTIMIZER_TAG, OscpUserEvents.HEARTBEAT_TAG,
			OscpUserEvents.ERROR_TAG);

	/** User event tags for Capacity Provider measurement events. */
	List<String> CAPACITY_PROVIDER_MEASUREMENT_TAGS = List.of(OscpUserEvents.OSCP_TAG,
			OscpUserEvents.CAPACITY_PROVIDER_TAG, OscpUserEvents.MEASUREMENT_TAG);

	/** User event tags for Capacity Provider measurement error events. */
	List<String> CAPACITY_PROVIDER_MEASUREMENT_ERROR_TAGS = List.of(OscpUserEvents.OSCP_TAG,
			OscpUserEvents.CAPACITY_PROVIDER_TAG, OscpUserEvents.MEASUREMENT_TAG,
			OscpUserEvents.ERROR_TAG);

	/** User event tags for Capacity Optimizer measurement events. */
	List<String> CAPACITY_OPTIMIZER_MEASUREMENT_TAGS = List.of(OscpUserEvents.OSCP_TAG,
			OscpUserEvents.CAPACITY_OPTIMIZER_TAG, OscpUserEvents.MEASUREMENT_TAG);

	/** User event tags for Capacity Optimizer measurement error events. */
	List<String> CAPACITY_OPTIMIZER_MEASUREMENT_ERROR_TAGS = List.of(OscpUserEvents.OSCP_TAG,
			OscpUserEvents.CAPACITY_OPTIMIZER_TAG, OscpUserEvents.MEASUREMENT_TAG,
			OscpUserEvents.ERROR_TAG);

	/**
	 * Get a persisted entity by its primary key, locking the row for updates
	 * within the current transaction.
	 *
	 * @param id
	 *        the primary key to retrieve
	 * @return the domain object, or {@code null} if not available
	 */
	@Nullable
	C getForUpdate(UserLongCompositePK id);

	/**
	 * Save system settings for a given configuration.
	 *
	 * <p>
	 * The configuration must exist prior to saving any settings for it.
	 * </p>
	 *
	 * @param id
	 *        the primary key to save the settings for
	 * @param settings
	 *        the settings to save
	 */
	void saveSettings(UserLongCompositePK id, SystemSettings settings);

	/**
	 * Compare and update the heartbeat date.
	 *
	 * @param id
	 *        the primary key to save the heartbeat date for
	 * @param expected
	 *        the expected value
	 * @param ts
	 *        the timestamp to set of {@code expected} matches the current value
	 * @return {@code true} if the update occurred
	 */
	boolean compareAndSetHeartbeat(UserLongCompositePK id, @Nullable Instant expected, Instant ts);

	/**
	 * Compare and update the heartbeat date.
	 *
	 * @param groupId
	 *        the primary key of the {@link CapacityGroupConfiguration} to save
	 *        the measurement date for
	 * @param expected
	 *        the expected value
	 * @param ts
	 *        the timestamp to set of {@code expected} matches the current value
	 * @return {@code true} if the update occurred
	 */
	boolean compareAndSetMeasurement(UserLongCompositePK groupId, @Nullable Instant expected,
			Instant ts);

	/**
	 * Update the offline date.
	 *
	 * @param id
	 *        the primary key to save the settings for
	 * @param ts
	 *        the timestamp
	 */
	void updateOfflineDate(UserLongCompositePK id, Instant ts);

	/**
	 * Lay claim to an external system who needs to have a heartbeat sent.
	 *
	 * @param handler
	 *        a function that will be passed a task context for an external
	 *        system that needs to have a heartbeat sent, and returns a new
	 *        heartbeat date if a heartbeat was successfully sent, or
	 *        {@code null} otherwise
	 * @return {@literal true} if the heartbeat date was updated with the value
	 *         returned from {@code handler}
	 */
	boolean processExternalSystemWithExpiredHeartbeat(
			Function<TaskContext<C>, @Nullable Instant> handler);

	/**
	 * Lay claim to an external system who needs to have a measurement sent.
	 *
	 * @param handler
	 *        a function that will be passed a task context for an external
	 *        system that needs to have a measurement sent, and returns a new
	 *        heartbeat date if a heartbeat was successfully sent, or
	 *        {@code null} otherwise
	 * @return {@literal true} if the heartbeat date was updated with the value
	 *         returned from {@code handler}
	 */
	boolean processExternalSystemWithExpiredMeasurement(
			Function<CapacityGroupTaskContext<C>, @Nullable Instant> handler);

	/**
	 * Postpone the next heartbeat of a system, after it failed.
	 *
	 * <p>
	 * The longer the heartbeat is overdue, the longer it is postponed, within
	 * the given limits. Nothing is changed if it is not due any more.
	 * </p>
	 *
	 * @param id
	 *        the ID of the system
	 * @param minimumDelay
	 *        the minimum time to postpone it
	 * @param maximumDelay
	 *        the maximum time to postpone it
	 * @return {@code true} if it was postponed
	 * @since 1.2
	 */
	boolean postponeHeartbeat(UserLongCompositePK id, Duration minimumDelay, Duration maximumDelay);

	/**
	 * Postpone the next measurement of a capacity group, after it failed.
	 *
	 * <p>
	 * The longer the measurement is overdue, the longer it is postponed, within
	 * the given limits. Nothing is changed if it is not due any more.
	 * </p>
	 *
	 * @param groupId
	 *        the ID of the capacity group
	 * @param minimumDelay
	 *        the minimum time to postpone it
	 * @param maximumDelay
	 *        the maximum time to postpone it
	 * @return {@code true} if it was postponed
	 * @since 1.2
	 */
	boolean postponeMeasurement(UserLongCompositePK groupId, Duration minimumDelay,
			Duration maximumDelay);

}
