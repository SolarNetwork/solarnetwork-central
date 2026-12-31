/* ==================================================================
 * UserCloudIntegrationsBiz.java - 30/09/2024 11:08:18 am
 *
 * Copyright 2024 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.user.c2c.biz;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.jspecify.annotations.Nullable;
import net.solarnetwork.central.c2c.biz.CloudControlService;
import net.solarnetwork.central.c2c.biz.CloudDatumStreamService;
import net.solarnetwork.central.c2c.biz.CloudIntegrationService;
import net.solarnetwork.central.c2c.dao.CloudDatumStreamPollTaskFilter;
import net.solarnetwork.central.c2c.dao.CloudDatumStreamRakeTaskFilter;
import net.solarnetwork.central.c2c.dao.CloudIntegrationsFilter;
import net.solarnetwork.central.c2c.domain.CloudDataValue;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamConfiguration;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamPollTaskEntity;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamPropertyConfiguration;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamQueryFilter;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamQueryResult;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamRakeTaskEntity;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamSettings;
import net.solarnetwork.central.c2c.domain.CloudIntegrationConfiguration;
import net.solarnetwork.central.c2c.domain.CloudIntegrationsConfigurationEntity;
import net.solarnetwork.central.c2c.domain.UserSettingsEntity;
import net.solarnetwork.central.dao.ModifiableServicePropertiesDao.MergeMode;
import net.solarnetwork.central.domain.BasicClaimableJobState;
import net.solarnetwork.central.domain.UserLongCompositePK;
import net.solarnetwork.central.domain.UserRelatedCompositeKey;
import net.solarnetwork.central.security.AuthorizationException;
import net.solarnetwork.central.user.c2c.domain.CloudDatumStreamPollTaskEntityInput;
import net.solarnetwork.central.user.c2c.domain.CloudDatumStreamPropertyConfigurationInput;
import net.solarnetwork.central.user.c2c.domain.CloudDatumStreamRakeTaskEntityBaseInput;
import net.solarnetwork.central.user.c2c.domain.CloudDatumStreamRakeTaskEntityInput;
import net.solarnetwork.central.user.c2c.domain.CloudIntegrationsConfigurationInput;
import net.solarnetwork.central.user.c2c.domain.UserSettingsEntityInput;
import net.solarnetwork.dao.FilterResults;
import net.solarnetwork.domain.Result;
import net.solarnetwork.domain.datum.Datum;
import net.solarnetwork.service.ServiceConfiguration;

/**
 * Service API for SolarUser cloud integrations support.
 *
 * @author matt
 * @version 1.10
 */
public interface UserCloudIntegrationsBiz {

	/**
	 * Get a list of all available {@link CloudIntegrationService}
	 * implementations.
	 *
	 * @return the integration services, never {@code null}
	 */
	Iterable<CloudIntegrationService> availableIntegrationServices();

	/**
	 * Get a specific {@link CloudIntegrationService} based on its service
	 * identifier.
	 *
	 * @return the integration service, or {@code null} if not available
	 */
	@Nullable
	CloudIntegrationService integrationService(String identifier);

	/**
	 * Get a specific {@link CloudDatumStreamService} based on its service
	 * identifier.
	 *
	 * @return the datum stream service, or {@code null} if not available
	 */
	@Nullable
	CloudDatumStreamService datumStreamService(String identifier);

	/**
	 * Get a specific {@link CloudControlService} based on its service
	 * identifier.
	 *
	 * @return the control service, or {@code null} if not available
	 * @since 1.8
	 */
	@Nullable
	CloudControlService controlService(String identifier);

	/**
	 * Get the user-level settings.
	 *
	 * @param userId
	 *        the user ID
	 * @return the settings ,or {@code null} if none exist
	 * @since 1.3
	 */
	@Nullable
	UserSettingsEntity settingsForUser(Long userId);

	/**
	 * Save user-level settings.
	 *
	 * @param userId
	 *        the ID of the user to save the settings for
	 * @param input
	 *        the settings to save
	 * @return the saved settings
	 */
	UserSettingsEntity saveSettings(Long userId, UserSettingsEntityInput input);

	/**
	 * Delete user-level settings.
	 *
	 * @param userId
	 *        the ID of the user to delete the settings for
	 */
	void deleteSettings(Long userId);

	/**
	 * Get a list of all available cloud integration configurations for a given
	 * user.
	 *
	 * @param <C>
	 *        the configuration type
	 * @param userId
	 *        the user ID to get configurations for
	 * @param filter
	 *        an optional filter
	 * @param configurationClass
	 *        the desired configuration type
	 * @return the available configurations, never {@code null}
	 */
	<C extends CloudIntegrationsConfigurationEntity<C, K>, K extends UserRelatedCompositeKey<K>> FilterResults<C, K> listConfigurationsForUser(
			Long userId, @Nullable CloudIntegrationsFilter filter, Class<C> configurationClass);

	/**
	 * Get a specific configuration kind for a given ID.
	 *
	 * @param <C>
	 *        the configuration type
	 * @param <K>
	 *        the primary key type
	 * @param id
	 *        the primary key of the configuration to get
	 * @param configurationClass
	 *        the configuration type to get
	 * @return the configuration
	 * @throws AuthorizationException
	 *         if the configuration is not available
	 */
	<C extends CloudIntegrationsConfigurationEntity<C, K>, K extends UserRelatedCompositeKey<K>> C configurationForId(
			K id, Class<C> configurationClass);

	/**
	 * Save a cloud integration configuration for a user.
	 *
	 * <p>
	 * Updating an existing configuration replaces all its service properties,
	 * except for sensitive ones like passwords: one that is not given, or given
	 * as the digest returned in its place, keeps its value, as long as the
	 * service identifier stays the same. A sensitive property given as
	 * {@code null} or a blank value is removed. If an integration or datum
	 * stream is changed so that its sensitive properties are sent to another
	 * server, they must be given again, or as {@code null} to remove them.
	 * OAuth tokens that are not given again are removed. If an integration or
	 * mapping is changed so that a datum stream uses another server, the
	 * sensitive properties of that datum stream are removed.
	 * </p>
	 *
	 * @param <T>
	 *        the configuration input type
	 * @param <C>
	 *        the configuration type
	 * @param <K>
	 *        the primary key type
	 * @param id
	 *        the ID of the configuration to save; at a minimum the user ID
	 *        component must be provided
	 * @param input
	 *        the configuration input to save
	 * @return the saved configuration
	 */
	<T extends CloudIntegrationsConfigurationInput<C, K>, C extends CloudIntegrationsConfigurationEntity<C, K>, K extends UserRelatedCompositeKey<K>> C saveConfiguration(
			K id, T input);

	/**
	 * Save a list of cloud datum stream mapping property configurations.
	 *
	 * <p>
	 * This method will first <b>delete</b> all configurations for the given
	 * {@code datumStreamMappingId}, then <b>insert</b> the given
	 * configurations, assigning {@code index} key component values based on
	 * list order.
	 * </p>
	 * </p>
	 *
	 * @param datumStreamMappingId
	 *        the datum stream mapping ID of the configurations to delete
	 * @param inputs
	 *        the configuration inputs to save
	 * @return the saved configurations
	 */
	List<CloudDatumStreamPropertyConfiguration> replaceDatumStreamPropertyConfiguration(
			UserLongCompositePK datumStreamMappingId,
			List<CloudDatumStreamPropertyConfigurationInput> inputs);

	/**
	 * Merge a set of service properties into an existing entity.
	 *
	 * @param <C>
	 *        the configuration type
	 * @param <K>
	 *        the primary key type
	 * @param id
	 *        the ID of the configuration to merge service properties on
	 * @param configurationClass
	 *        the configuration type to update
	 * @param serviceProperties
	 *        the service properties to merge
	 * @return the saved configuration
	 * @since 1.4
	 */
	<C extends CloudIntegrationsConfigurationEntity<C, K>, K extends UserRelatedCompositeKey<K>> C mergeConfigurationServiceProperties(
			K id, Map<String, ?> serviceProperties, Class<C> configurationClass);

	/**
	 * Merge a set of service properties into an existing entity.
	 *
	 * @param <C>
	 *        the configuration type
	 * @param <K>
	 *        the primary key type
	 * @param id
	 *        the ID of the configuration to merge service properties on
	 * @param configurationClass
	 *        the configuration type to update
	 * @param serviceProperties
	 *        the service properties to merge; a sensitive property given as the
	 *        digest returned in its place is ignored, so it keeps its value; if
	 *        the server they are sent to is changed, they must be given again,
	 *        or as {@code null} to remove them
	 * @return the saved service properties
	 * @throws net.solarnetwork.central.ValidationException
	 *         if a sensitive property must be given again, and is not
	 * @since 1.9
	 */
	<C extends CloudIntegrationsConfigurationEntity<C, K> & ServiceConfiguration, K extends UserRelatedCompositeKey<K>> Map<String, ?> mergeConfigurationServiceProperties(
			K id, MergeMode mode, Map<String, Object> serviceProperties, Class<C> configurationClass);

	/**
	 * Fetch an access token from the external service of an integration, after
	 * an external authorization request, for example from an OAuth
	 * authorization code flow redirect URI callback.
	 *
	 * <p>
	 * The service is given the integration as it is saved, so that it can use
	 * its credentials. The integration returned by
	 * {@link #configurationForId(UserRelatedCompositeKey, Class)} does not have
	 * those. The token is not saved: use
	 * {@link #mergeConfigurationServiceProperties(UserRelatedCompositeKey, Map, Class)}
	 * to save it.
	 * </p>
	 *
	 * @param id
	 *        the ID of the integration to fetch the token for
	 * @param parameters
	 *        the external authorization request parameters
	 * @param locale
	 *        the locale to use for error messages
	 * @return map of integration service properties with the new token values
	 * @throws net.solarnetwork.central.security.AuthorizationException
	 *         if no such integration exists, or its service does not exist
	 * @throws UnsupportedOperationException
	 *         if external authorization requests are not supported by the
	 *         service of the integration
	 * @since 1.10
	 * @see CloudIntegrationService#fetchAccessToken(CloudIntegrationConfiguration,
	 *      Map, Locale)
	 */
	Map<String, ?> fetchIntegrationAccessToken(UserLongCompositePK id, Map<String, ?> parameters,
			Locale locale);

	/**
	 * Update the enabled status of configurations, optionally filtered.
	 *
	 * @param <C>
	 *        the configuration type
	 * @param <K>
	 *        the entity key type
	 * @param id
	 *        the ID of the configuration to save; at a minimum the user ID
	 *        component must be provided
	 * @param enabled
	 *        the enabled status to set
	 * @param configurationClass
	 *        the configuration type to update
	 * @throws net.solarnetwork.central.security.AuthorizationException
	 *         if {@code id} is for a single configuration that does not exist
	 */
	<C extends CloudIntegrationsConfigurationEntity<C, K>, K extends UserRelatedCompositeKey<K>> void updateConfigurationEnabled(
			K id, boolean enabled, Class<C> configurationClass);

	/**
	 * Delete a specific cloud integration configuration.
	 *
	 * @param <C>
	 *        the configuration type
	 * @param <K>
	 *        the primary key type
	 * @param id
	 *        the primary key of the configuration to delete
	 * @param configurationClass
	 *        the type of the configuration to delete
	 */
	<C extends CloudIntegrationsConfigurationEntity<C, K>, K extends UserRelatedCompositeKey<K>> void deleteConfiguration(
			K id, Class<C> configurationClass);

	/**
	 * Validate a {@link CloudIntegrationConfiguration} is configured
	 * appropriately.
	 *
	 * @param id
	 *        the ID of the configuration to validate
	 * @param locale
	 *        the desired locale for any error messages
	 * @return the validation result, never {@code null}
	 */
	Result<Void> validateIntegrationConfigurationForId(UserLongCompositePK id, Locale locale);

	/**
	 * List datum stream data values.
	 *
	 * @param integrationId
	 *        the ID of the {@link CloudIntegrationConfiguration} to get the
	 *        data values for
	 * @param datumStreamServiceIdentifier
	 *        the service identifier of the {@link CloudDatumStreamService} to
	 *        use; if not provided then the first service available for the
	 *        {@link CloudIntegrationService} specified in the specified
	 *        {@link CloudIntegrationConfiguration} will be used
	 * @param filters
	 *        an optional set of search filters to limit the data value groups
	 *        to; the available key values come from the identifiers returned by
	 *        {@link CloudDatumStreamService#dataValueFilters(Locale)}
	 * @return the available values, never {@code null}
	 */
	Iterable<CloudDataValue> listDatumStreamDataValues(UserLongCompositePK integrationId,
			String datumStreamServiceIdentifier, @Nullable Map<String, ?> filters);

	/**
	 * List control data values.
	 *
	 * @param integrationId
	 *        the ID of the {@link CloudIntegrationConfiguration} to get the
	 *        data values for
	 * @param controlServiceIdentifier
	 *        the service identifier of the {@link CloudControlService} to use;
	 *        if not provided then the first service available for the
	 *        {@link CloudIntegrationService} specified in the specified
	 *        {@link CloudIntegrationConfiguration} will be used
	 * @param filters
	 *        an optional set of search filters to limit the data value groups
	 *        to; the available key values come from the identifiers returned by
	 *        {@link CloudControlService#dataValueFilters(Locale)}
	 * @return the available values, never {@code null}
	 * @since 1.8
	 */
	Iterable<CloudDataValue> listControlDataValues(UserLongCompositePK integrationId,
			String controlServiceIdentifier, @Nullable Map<String, ?> filters);

	/**
	 * Get the latest available datum from a datum stream.
	 *
	 * <p>
	 * The latest available datum for each source ID generated by the datum
	 * stream will be returned.
	 * </p>
	 * .
	 *
	 * @param id
	 *        the ID of the {@link CloudDatumStreamConfiguration} to get the
	 *        datum for
	 * @return the result, never {@code null}
	 */
	Iterable<Datum> latestDatumStreamDatumForId(UserLongCompositePK id);

	/**
	 * List datum matching search criteria for a datum stream configuration.
	 *
	 * @param id
	 *        the ID of the {@link CloudDatumStreamConfiguration} to get the
	 *        datum for
	 * @param filter
	 *        the search criteria
	 * @return the result, never {@code null}
	 */
	CloudDatumStreamQueryResult listDatumStreamDatum(UserLongCompositePK id,
			CloudDatumStreamQueryFilter filter);

	/**
	 * Get a list of all available cloud datum stream poll tasks for a given
	 * user.
	 *
	 * @param userId
	 *        the user ID to get entities for
	 * @param filter
	 *        an optional filter
	 * @return the available entities, never {@code null}
	 */
	FilterResults<CloudDatumStreamPollTaskEntity, UserLongCompositePK> listDatumStreamPollTasksForUser(
			Long userId, @Nullable CloudDatumStreamPollTaskFilter filter);

	/**
	 * Update the state of a datum stream poll task.
	 *
	 * @param id
	 *        the ID of the task to update the state of
	 * @param desiredState
	 *        the state to update the task to
	 * @param expectedStates
	 *        a set of states that must include the task's current state in
	 *        order to change it to {@code desiredState}, or {@code null} if the
	 *        current state of the task does not matter
	 * @return the resulting task, never {@code null}
	 * @throws net.solarnetwork.central.security.AuthorizationException
	 *         if no such task exists
	 */
	CloudDatumStreamPollTaskEntity updateDatumStreamPollTaskState(UserLongCompositePK id,
			BasicClaimableJobState desiredState, BasicClaimableJobState @Nullable... expectedStates);

	/**
	 * Save a datum stream poll task.
	 *
	 * @param id
	 *        the ID of the {@link CloudDatumStreamConfiguration}
	 * @param input
	 *        the info to save
	 * @param expectedStates
	 *        a set of states that must include the task's current state in
	 *        order to change it to the info's given state, or {@code null} if
	 *        the current state of the task does not matter
	 * @return the resulting task
	 */
	CloudDatumStreamPollTaskEntity saveDatumStreamPollTask(UserLongCompositePK id,
			CloudDatumStreamPollTaskEntityInput input,
			BasicClaimableJobState @Nullable... expectedStates);

	/**
	 * Delete a specific datum stream poll task.
	 *
	 * @param id
	 *        the primary key of the entity to delete
	 */
	void deleteDatumStreamPollTask(UserLongCompositePK id);

	/**
	 * Get the default datum stream settings, if no stream-level or user-level
	 * settings are available.
	 *
	 * @return the default cloud datum stream settings, never {@code null}
	 * @since 1.3
	 */
	CloudDatumStreamSettings defaultDatumStreamSettings();

	/**
	 * Get a list of all available cloud datum stream rake tasks for a given
	 * user.
	 *
	 * @param userId
	 *        the user ID to get entities for
	 * @param filter
	 *        an optional filter
	 * @return the available entities, never {@code null}
	 * @since 1.5
	 */
	FilterResults<CloudDatumStreamRakeTaskEntity, UserLongCompositePK> listDatumStreamRakeTasksForUser(
			Long userId, @Nullable CloudDatumStreamRakeTaskFilter filter);

	/**
	 * Update the state of a datum stream rake task.
	 *
	 * @param id
	 *        the ID of the task to update the state of
	 * @param desiredState
	 *        the state to update the task to
	 * @param expectedStates
	 *        a set of states that must include the task's current state in
	 *        order to change it to {@code desiredState}, or {@code null} if the
	 *        current state of the task does not matter
	 * @return the resulting task, never {@code null}
	 * @throws net.solarnetwork.central.security.AuthorizationException
	 *         if no such task exists
	 * @since 1.5
	 */
	CloudDatumStreamRakeTaskEntity updateDatumStreamRakeTaskState(UserLongCompositePK id,
			BasicClaimableJobState desiredState, BasicClaimableJobState @Nullable... expectedStates);

	/**
	 * Save a datum stream rake task.
	 *
	 * @param id
	 *        the ID of the {@link CloudDatumStreamRakeTaskEntity} to save
	 * @param input
	 *        the info to save
	 * @param expectedStates
	 *        a set of states that must include the task's current state in
	 *        order to change it to the info's given state, or {@code null} if
	 *        the current state of the task does not matter
	 * @return the resulting task
	 * @since 1.5
	 */
	CloudDatumStreamRakeTaskEntity saveDatumStreamRakeTask(UserLongCompositePK id,
			CloudDatumStreamRakeTaskEntityInput input,
			BasicClaimableJobState @Nullable... expectedStates);

	/**
	 * Delete a specific datum stream rake task.
	 *
	 * @param id
	 *        the primary key of the entity to delete
	 * @since 1.5
	 */
	void deleteDatumStreamRakeTask(UserLongCompositePK id);

	/**
	 * Save a list of cloud datum stream rake tasks for a given datum stream.
	 *
	 * <p>
	 * This method will first <b>delete</b> all tasks for the given
	 * {@code datumStreamId}, then <b>insert</b> the given tasks.
	 * </p>
	 *
	 * @param datumStreamId
	 *        the datum stream ID of the tasks to replace
	 * @param inputs
	 *        the task inputs to save
	 * @return the saved tasks
	 * @since 1.7
	 */
	List<CloudDatumStreamRakeTaskEntity> replaceDatumStreamRakeTasks(UserLongCompositePK datumStreamId,
			List<CloudDatumStreamRakeTaskEntityBaseInput> inputs);

}
