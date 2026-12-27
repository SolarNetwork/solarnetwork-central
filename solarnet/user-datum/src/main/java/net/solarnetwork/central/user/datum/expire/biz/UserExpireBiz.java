/* ==================================================================
 * UserExpireBiz.java - 9/07/2018 10:16:09 AM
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

package net.solarnetwork.central.user.datum.expire.biz;

import java.util.List;
import java.util.Locale;
import org.jspecify.annotations.Nullable;
import net.solarnetwork.central.dao.UserRelatedIdentifiableConfigurationEntity;
import net.solarnetwork.central.datum.domain.DatumRecordCounts;
import net.solarnetwork.central.user.datum.expire.domain.ExpireUserDataConfiguration;
import net.solarnetwork.domain.LocalizedServiceInfo;

/**
 * Service API for user datum expire feature.
 * 
 * @author matt
 * @version 1.1
 */
public interface UserExpireBiz {

	/**
	 * Get a localized list of all available aggregation type information.
	 * 
	 * @param locale
	 *        the desired locale
	 * @return the aggregation type info
	 */
	Iterable<LocalizedServiceInfo> availableAggregationTypes(Locale locale);

	/**
	 * Get a specific configuration kind for a given user.
	 * 
	 * @param <T>
	 *        the configuration type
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
	 * if a token is used.
	 * </p>
	 * 
	 * @param configuration
	 *        the configuration to save
	 * @return the primary key of the saved configuration
	 * @throws net.solarnetwork.central.security.AuthorizationException
	 *         if {@code configuration} has an assigned primary key, and the
	 *         user has no configuration with that key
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
	 *        the configuration type
	 * @param userId
	 *        the user ID to get configurations for
	 * @param configurationClass
	 *        the desired configuration type
	 * @return the available configurations, never {@code null}
	 */
	<T extends UserRelatedIdentifiableConfigurationEntity<?>> List<T> configurationsForUser(Long userId,
			Class<T> configurationClass);

	/**
	 * Count all expired data for a given configuration.
	 * 
	 * <p>
	 * This counts what {@link UserExpireJobBiz} would delete, so nothing is
	 * counted if the token of the configuration does not allow any of the data.
	 * </p>
	 * 
	 * @param config
	 *        the configuration to count expired data for
	 * @return the count of expired data that would be deleted
	 */
	DatumRecordCounts countExpiredDataForConfiguration(ExpireUserDataConfiguration config);

}
