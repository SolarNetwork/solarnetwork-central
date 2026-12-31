/* ==================================================================
 * UserOcppBiz.java - 29/02/2020 4:24:46 pm
 * 
 * Copyright 2020 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.user.ocpp.biz;

import java.io.IOException;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import java.util.stream.StreamSupport;
import org.jspecify.annotations.Nullable;
import net.solarnetwork.central.ocpp.dao.ChargePointActionStatusFilter;
import net.solarnetwork.central.ocpp.dao.ChargePointStatusFilter;
import net.solarnetwork.central.ocpp.dao.ChargeSessionFilter;
import net.solarnetwork.central.ocpp.domain.CentralAuthorization;
import net.solarnetwork.central.ocpp.domain.CentralChargePoint;
import net.solarnetwork.central.ocpp.domain.CentralChargePointConnector;
import net.solarnetwork.central.ocpp.domain.CentralChargePointFilter;
import net.solarnetwork.central.ocpp.domain.CentralSystemUser;
import net.solarnetwork.central.ocpp.domain.ChargePointActionStatus;
import net.solarnetwork.central.ocpp.domain.ChargePointSettings;
import net.solarnetwork.central.ocpp.domain.ChargePointStatus;
import net.solarnetwork.central.ocpp.domain.UserSettings;
import net.solarnetwork.central.security.AuthorizationException;
import net.solarnetwork.dao.FilterResults;
import net.solarnetwork.dao.FilteredResultsProcessor;
import net.solarnetwork.domain.SortDescriptor;
import net.solarnetwork.ocpp.domain.ChargePointConnectorKey;
import net.solarnetwork.ocpp.domain.ChargeSession;
import net.solarnetwork.ocpp.domain.ChargeSessionEndReason;

/**
 * Service API for SolarUser OCPP support.
 * 
 * @author matt
 * @version 1.5
 */
public interface UserOcppBiz {

	/**
	 * Get an OCPP system user for a given username.
	 * 
	 * @param userId
	 *        the SolarUser user ID to get OCPP system user for
	 * @param username
	 *        the username to find
	 * @return the system user
	 * @throws AuthorizationException
	 *         with {@code UNKNOWN_OBJECT} if the user does not have it
	 */
	CentralSystemUser systemUserForUser(Long userId, String username);

	/**
	 * Get an OCPP system user for a given ID.
	 * 
	 * @param userId
	 *        the SolarUser user ID to get OCPP system user for
	 * @param id
	 *        the system user ID to find
	 * @return the system user
	 * @throws AuthorizationException
	 *         with {@code UNKNOWN_OBJECT} if the user does not have it
	 */
	CentralSystemUser systemUserForUser(Long userId, Long id);

	/**
	 * Delete an OCPP system user for a given ID.
	 * 
	 * @param userId
	 *        the SolarUser user ID to delete the OCPP system user for
	 * @param id
	 *        the system user ID to delete
	 * @throws RuntimeException
	 *         if not available
	 */
	void deleteUserSystemUser(Long userId, Long id);

	/**
	 * List the available OCPP system users for a given user.
	 * 
	 * @param userId
	 *        the SolarUser user ID to get OCPP system users for
	 * @return all available system users; never {@code null}
	 */
	Collection<CentralSystemUser> systemUsersForUser(Long userId);

	/**
	 * Create a new OCPP system user, or update an existing user.
	 * 
	 * @param systemUser
	 *        the details to save
	 * @return the persisted system user, with any default values populated and
	 *         ID assigned if creating a new entity
	 */
	CentralSystemUser saveSystemUser(CentralSystemUser systemUser);

	/**
	 * Get an OCPP authorization for a given ID.
	 * 
	 * @param userId
	 *        the SolarUser user ID to get OCPP authorization for
	 * @param id
	 *        the authorization ID to find
	 * @return the authorization
	 * @throws AuthorizationException
	 *         with {@code UNKNOWN_OBJECT} if the user does not have it
	 */
	CentralAuthorization authorizationForUser(Long userId, Long id);

	/**
	 * Delete an OCPP authorization for a given ID.
	 * 
	 * @param userId
	 *        the SolarUser user ID to delete the OCPP authorization for
	 * @param id
	 *        the authorization ID to delete
	 * @throws RuntimeException
	 *         if not available
	 */
	void deleteUserAuthorization(Long userId, Long id);

	/**
	 * Get the available OCPP authorizations for a given user.
	 * 
	 * @param userId
	 *        the SolarUser user ID to get OCPP authorizations for
	 * @return all available authorizations; never {@code null}
	 */
	Collection<CentralAuthorization> authorizationsForUser(Long userId);

	/**
	 * Create a new OCPP authorization, or update an existing authorization.
	 * 
	 * @param authorization
	 *        the details to save
	 * @return the persisted authorization, with any default values populated
	 *         and ID assigned if creating a new entity
	 */
	CentralAuthorization saveAuthorization(CentralAuthorization authorization);

	/**
	 * List the available charge points for a given user.
	 * 
	 * @param userId
	 *        the SolarUser user ID to get charge points for
	 * @return all available charge points; never {@code null}
	 */
	default Collection<CentralChargePoint> chargePointsForUser(Long userId) {
		FilterResults<CentralChargePoint, Long> result = listChargePointsForUser(userId, null);
		return (result != null ? StreamSupport.stream(result.spliterator(), false).toList() : List.of());
	}

	/**
	 * Get a list of all available charge points for a given user.
	 *
	 * @param userId
	 *        the user ID to get entities for
	 * @param filter
	 *        an optional filter
	 * @return the available entities, never {@code null}
	 * @since 1.4
	 */
	FilterResults<CentralChargePoint, Long> listChargePointsForUser(Long userId,
			@Nullable CentralChargePointFilter filter);

	/**
	 * Create a new charge point registration, or update an existing
	 * registration.
	 * 
	 * @param chargePoint
	 *        the details to save
	 * @return the persisted charge point, with any default values populated and
	 *         ID assigned if creating a new entity
	 */
	CentralChargePoint saveChargePoint(CentralChargePoint chargePoint);

	/**
	 * Get an OCPP charge point for a given ID.
	 * 
	 * @param userId
	 *        the SolarUser user ID to get OCPP charge point for
	 * @param id
	 *        the charge point ID to find
	 * @return the charge point
	 * @throws AuthorizationException
	 *         with {@code UNKNOWN_OBJECT} if the user does not have it
	 */
	CentralChargePoint chargePointForUser(Long userId, Long id);

	/**
	 * Delete an OCPP charge point for a given ID.
	 * 
	 * @param userId
	 *        the SolarUser user ID to delete the OCPP charge point for
	 * @param id
	 *        the charge point ID to delete
	 * @throws RuntimeException
	 *         if not available
	 */
	void deleteUserChargePoint(Long userId, Long id);

	/**
	 * Get an OCPP connector for a given ID.
	 * 
	 * @param userId
	 *        the SolarUser user ID to get OCPP connector for
	 * @param id
	 *        the connector ID to find
	 * @return the connector
	 * @throws AuthorizationException
	 *         with {@code UNKNOWN_OBJECT} if the user does not have it
	 */
	CentralChargePointConnector chargePointConnectorForUser(Long userId, ChargePointConnectorKey id);

	/**
	 * Delete an OCPP connector for a given ID.
	 * 
	 * @param userId
	 *        the SolarUser user ID to delete the OCPP connector for
	 * @param id
	 *        the connector ID to delete
	 * @throws RuntimeException
	 *         if not available
	 */
	void deleteUserChargePointConnector(Long userId, ChargePointConnectorKey id);

	/**
	 * Get the available OCPP connectors for a given user.
	 * 
	 * @param userId
	 *        the SolarUser user ID to get OCPP connectors for
	 * @return all available connectors; never {@code null}
	 */
	Collection<CentralChargePointConnector> chargePointConnectorsForUser(Long userId);

	/**
	 * Get the available OCPP connectors for a given charger and user.
	 * 
	 * @param userId
	 *        the SolarUser user ID to get OCPP connectors for
	 * @param chargePointId
	 *        the charge point ID to list connectors for
	 * @return all available connectors for the given charger; never
	 *         {@code null}
	 * @since 1.4
	 */
	Collection<CentralChargePointConnector> chargePointConnectorsForUser(Long userId,
			long chargePointId);

	/**
	 * Create a new OCPP connector, or update an existing connector.
	 * 
	 * @param connector
	 *        the details to save
	 * @return the persisted connector, with any default values populated and ID
	 *         assigned if creating a new entity
	 * @throws AuthorizationException
	 *         with {@code UNKNOWN_OBJECT} if the user does not have the charge
	 *         point of the connector
	 */
	CentralChargePointConnector saveChargePointConnector(CentralChargePointConnector connector);

	/**
	 * Get a charge point settings for a given ID.
	 * 
	 * @param userId
	 *        the SolarUser user ID to get OCPP connector for
	 * @param chargePointId
	 *        the charge point ID to find settings for
	 * @return the settings
	 * @throws AuthorizationException
	 *         with {@code UNKNOWN_OBJECT} if the user does not have it
	 */
	ChargePointSettings chargePointSettingsForUser(Long userId, Long chargePointId);

	/**
	 * Delete a charge point settings entity for a given ID.
	 * 
	 * @param userId
	 *        the SolarUser user ID to delete the charge point settings for
	 * @param chargePointId
	 *        the charge point ID to delete the settings for
	 * @throws RuntimeException
	 *         if not available
	 */
	void deleteUserChargePointSettings(Long userId, Long chargePointId);

	/**
	 * Get the available charge point settings entities for a given user.
	 * 
	 * @param userId
	 *        the SolarUser user ID to get settings entities for
	 * @return all available settings entities; never {@code null}
	 */
	Collection<ChargePointSettings> chargePointSettingsForUser(Long userId);

	/**
	 * Create a new charge point settings entity, or update an existing entity.
	 * 
	 * @param settings
	 *        the settings to save
	 * @return the persisted settings, with any default values populated and ID
	 *         assigned if creating a new entity
	 */
	ChargePointSettings saveChargePointSettings(ChargePointSettings settings);

	/**
	 * API for querying for a filtered set of charger point statuses, streaming
	 * the results.
	 * 
	 * @param filter
	 *        the query filter
	 * @param processor
	 *        the processor for the results
	 * @param sortDescriptors
	 *        the optional sort descriptors
	 * @param offset
	 *        an optional result offset
	 * @param max
	 *        an optional maximum number of returned results
	 * @throws IOException
	 *         if any IO error occurs
	 * @since 1.1
	 */
	void findFilteredChargePointStatus(ChargePointStatusFilter filter,
			FilteredResultsProcessor<ChargePointStatus> processor,
			@Nullable List<SortDescriptor> sortDescriptors, @Nullable Long offset, @Nullable Integer max)
			throws IOException;

	/**
	 * API for querying for a filtered set of charger point action statuses,
	 * streaming the results.
	 * 
	 * @param filter
	 *        the query filter
	 * @param processor
	 *        the processor for the results
	 * @param sortDescriptors
	 *        the optional sort descriptors
	 * @param offset
	 *        an optional result offset
	 * @param max
	 *        an optional maximum number of returned results
	 * @throws IOException
	 *         if any IO error occurs
	 * @since 1.1
	 */
	void findFilteredChargePointActionStatus(ChargePointActionStatusFilter filter,
			FilteredResultsProcessor<ChargePointActionStatus> processor,
			@Nullable List<SortDescriptor> sortDescriptors, @Nullable Long offset, @Nullable Integer max)
			throws IOException;

	/**
	 * Get the available settings entities for a given user.
	 * 
	 * @param userId
	 *        the SolarUser user ID to get settings entity for
	 * @return the settings entity, or {@code null} if not available
	 */
	@Nullable
	UserSettings settingsForUser(Long userId);

	/**
	 * Delete a settings entity for a given user.
	 * 
	 * @param userId
	 *        the SolarUser user ID to delete the settings for
	 * @throws RuntimeException
	 *         if not available
	 */
	void deleteUserSettings(Long userId);

	/**
	 * Create a new settings entity, or update an existing entity.
	 * 
	 * @param settings
	 *        the settings to save
	 * @return the persisted settings, with any default values populated and ID
	 *         assigned if creating a new entity
	 */
	UserSettings saveSettings(UserSettings settings);

	/**
	 * Get a charge session for a given user.
	 * 
	 * @param userId
	 *        the SolarUser user ID to get charge session for
	 * @param sessionId
	 *        the charge session ID to get
	 * @return the session entity, or {@code null} if not available
	 */
	@Nullable
	ChargeSession chargeSessionForUser(Long userId, UUID sessionId);

	/**
	 * Get all incomplete charge sessions for a given charge point.
	 * 
	 * @param userId
	 *        the SolarUser user ID to delete the charge point settings for
	 * @param chargePointId
	 *        the charge point ID to get the sessions for
	 * @return all matching incomplete sessions; never {@code null}
	 */
	Collection<ChargeSession> incompleteChargeSessionsForChargePoint(Long userId, Long chargePointId);

	/**
	 * Find charge sessions matching a search filter.
	 * 
	 * @param filter
	 *        the search criteria
	 * @return the results
	 */
	FilterResults<ChargeSession, UUID> findFilteredChargeSessions(ChargeSessionFilter filter);

	/**
	 * End an active charge session.
	 * 
	 * @param userId
	 *        the SolarUser user ID to delete the charge point settings for
	 * @param sessionId
	 *        the charge session ID to end
	 * @param reason
	 *        the end reason
	 * @param endAuthId
	 *        the optional end auth ID
	 * @return {@literal true} if the session was ended, or {@literal false} if
	 *         the session was already ended or does not exist
	 */
	boolean endChargeSession(Long userId, UUID sessionId, ChargeSessionEndReason reason,
			@Nullable String endAuthId);

}
