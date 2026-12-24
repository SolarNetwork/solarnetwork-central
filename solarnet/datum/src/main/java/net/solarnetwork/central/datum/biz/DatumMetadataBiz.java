/* ==================================================================
 * DatumMetadataBiz.java - Oct 3, 2014 3:58:16 PM
 *
 * Copyright 2007-2014 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.datum.biz;

import java.util.List;
import java.util.Set;
import org.jspecify.annotations.Nullable;
import net.solarnetwork.central.common.dao.LocationRequestCriteria;
import net.solarnetwork.central.datum.domain.GeneralLocationDatumMetadataFilter;
import net.solarnetwork.central.datum.domain.GeneralLocationDatumMetadataFilterMatch;
import net.solarnetwork.central.datum.domain.GeneralNodeDatumMetadataFilter;
import net.solarnetwork.central.datum.domain.GeneralNodeDatumMetadataFilterMatch;
import net.solarnetwork.central.datum.domain.LocationSourcePK;
import net.solarnetwork.central.datum.domain.NodeSourcePK;
import net.solarnetwork.central.datum.v2.dao.ObjectStreamCriteria;
import net.solarnetwork.central.domain.LocationRequest;
import net.solarnetwork.central.domain.LocationRequestInfo;
import net.solarnetwork.central.domain.LocationRequestStatus;
import net.solarnetwork.central.domain.ObjectDatumStreamMetadataId;
import net.solarnetwork.central.security.AuthorizationException;
import net.solarnetwork.dao.FilterResults;
import net.solarnetwork.domain.SortDescriptor;
import net.solarnetwork.domain.datum.GeneralDatumMetadata;
import net.solarnetwork.domain.datum.ObjectDatumKind;
import net.solarnetwork.domain.datum.ObjectDatumStreamMetadata;

/**
 * API for manipulating general datum metadata.
 *
 * @author matt
 * @version 2.4
 */
public interface DatumMetadataBiz {

	/**
	 * Add metadata to a specific node and source. If metadata already exists
	 * for the given node and source, the values will be merged such that tags
	 * are added and info values are added or updated.
	 *
	 * @param nodeId
	 *        the node ID to add to
	 * @param sourceId
	 *        the source ID to add to
	 * @param meta
	 *        the metadata to add
	 */
	void addGeneralNodeDatumMetadata(Long nodeId, String sourceId, GeneralDatumMetadata meta);

	/**
	 * Store metadata to a specific node and source, replacing any existing
	 * metadata with the provided metadata.
	 *
	 * @param nodeId
	 *        the node ID to add to
	 * @param sourceId
	 *        the source ID to add to
	 * @param meta
	 *        the metadata to store
	 */
	void storeGeneralNodeDatumMetadata(Long nodeId, String sourceId, GeneralDatumMetadata meta);

	/**
	 * Remove all metadata to a specific node and source.
	 *
	 * @param nodeId
	 *        the node ID to remove from
	 * @param sourceId
	 *        the source ID to remove from
	 */
	void removeGeneralNodeDatumMetadata(Long nodeId, String sourceId);

	/**
	 * Search for datum metadata.
	 *
	 * @param criteria
	 *        the search criteria
	 * @param sortDescriptors
	 *        the optional sort descriptors
	 * @param offset
	 *        an optional result offset
	 * @param max
	 *        an optional maximum number of returned results
	 * @return the results, never {@code null}
	 */
	FilterResults<GeneralNodeDatumMetadataFilterMatch, NodeSourcePK> findGeneralNodeDatumMetadata(
			GeneralNodeDatumMetadataFilter criteria, @Nullable List<SortDescriptor> sortDescriptors,
			@Nullable Long offset, @Nullable Integer max);

	/**
	 * Add metadata to a specific location and source. If metadata already
	 * exists for the given location and source, the values will be merged such
	 * that tags are added and info values are added or updated.
	 *
	 * @param locationId
	 *        the location ID to add to
	 * @param sourceId
	 *        the source ID to add to
	 * @param meta
	 *        the metadata to add
	 * @since 1.1
	 */
	void addGeneralLocationDatumMetadata(Long locationId, String sourceId, GeneralDatumMetadata meta);

	/**
	 * Store metadata to a specific location and source, replacing any existing
	 * metadata with the provided metadata.
	 *
	 * @param locationId
	 *        the location ID to add to
	 * @param sourceId
	 *        the source ID to add to
	 * @param meta
	 *        the metadata to store
	 * @since 1.1
	 */
	void storeGeneralLocationDatumMetadata(Long locationId, String sourceId, GeneralDatumMetadata meta);

	/**
	 * Remove all metadata to a specific location and source.
	 *
	 * @param locationId
	 *        the location ID to remove from
	 * @param sourceId
	 *        the source ID to remove from
	 * @since 1.1
	 */
	void removeGeneralLocationDatumMetadata(Long locationId, String sourceId);

	/**
	 * Search for location datum metadata.
	 *
	 * <p>
	 * At least one location ID, source ID, or location value (such as a name
	 * for a text search, or a country) is required: tags alone are not enough,
	 * as they are applied only along with other criteria. The results are
	 * paged, and implementations may limit the number of results to a maximum
	 * that is also used when {@code max} is not given. The total result count
	 * is included unless the criteria's {@code withoutTotalResultsCount} is
	 * {@code true}. When no supported sort descriptor is provided, the results
	 * are sorted by location ID then source ID.
	 * </p>
	 *
	 * @param criteria
	 *        the search criteria
	 * @param sortDescriptors
	 *        the optional sort descriptors, supporting the keys {@code loc} or
	 *        {@code location}, {@code source}, {@code stream}, {@code created},
	 *        and {@code updated}
	 * @param offset
	 *        an optional result offset
	 * @param max
	 *        an optional maximum number of returned results; if not provided,
	 *        less than {@code 1}, or more than the implementation's limit then
	 *        that limit is used
	 * @return the results, never {@code null}
	 * @throws IllegalArgumentException
	 *         if {@code criteria} has no location ID, source ID, or location
	 *         value
	 * @since 1.1
	 */
	FilterResults<GeneralLocationDatumMetadataFilterMatch, LocationSourcePK> findGeneralLocationDatumMetadata(
			GeneralLocationDatumMetadataFilter criteria, @Nullable List<SortDescriptor> sortDescriptors,
			@Nullable Long offset, @Nullable Integer max);

	/**
	 * Find available datum source IDs that match a datum metadata filter.
	 *
	 * <p>
	 * The metadata filter must be expressed in LDAP search filter style, using
	 * JSON pointer style paths for keys, for example {@code (/m/foo=bar)},
	 * {@code (t=foo)}, or <code>(&amp;(&#47;**&#47;foo=bar)(t=special))</code>.
	 * </p>
	 *
	 * @param nodeIds
	 *        the node IDs to search for
	 * @param metadataFilter
	 *        A metadata search filter, in LDAP search filter syntax.
	 * @return the distinct node ID and source IDs combinations that match the
	 *         given filter (never {@code null})
	 * @since 1.2
	 */
	Set<NodeSourcePK> getGeneralNodeDatumMetadataFilteredSources(Long[] nodeIds, String metadataFilter);

	/**
	 * Find available location source IDs that match a location metadata filter.
	 *
	 * <p>
	 * The metadata filter must be expressed in LDAP search filter style, using
	 * JSON pointer style paths for keys, for example {@code (/m/foo=bar)},
	 * {@code (t=foo)}, or <code>(&amp;(&#47;**&#47;foo=bar)(t=special))</code>.
	 * </p>
	 *
	 * @param locationIds
	 *        the node IDs to search for
	 * @param metadataFilter
	 *        A metadata search filter, in LDAP search filter syntax.
	 * @return the distinct node ID and source IDs combinations that match the
	 *         given filter (never {@code null})
	 * @since 1.2
	 */
	Set<LocationSourcePK> getGeneralLocationDatumMetadataFilteredSources(Long[] locationIds,
			String metadataFilter);

	/**
	 * Find all available object datum stream metadata for a given search
	 * filter.
	 *
	 * <p>
	 * The {@link ObjectStreamCriteria#getObjectKind()} determines the type of
	 * metadata returned. If not specified, {@link ObjectDatumKind#Node} will be
	 * assumed.
	 * </p>
	 *
	 * @param filter
	 *        the search filter
	 * @return the matching results, never {@code null}
	 * @since 1.3
	 */
	Iterable<ObjectDatumStreamMetadata> findDatumStreamMetadata(ObjectStreamCriteria filter);

	/**
	 * Find all available object datum stream metadata for a given search
	 * filter.
	 *
	 * <p>
	 * The {@link ObjectStreamCriteria#getObjectKind()} determines the type of
	 * metadata returned. If not specified, {@link ObjectDatumKind#Node} will be
	 * assumed.
	 * </p>
	 *
	 * @param filter
	 *        the search filter
	 * @return the matching results, never {@code null}
	 * @since 2.0
	 */
	Set<ObjectDatumStreamMetadataId> findDatumStreamMetadataIds(ObjectStreamCriteria filter);

	/**
	 * Get a set of location requests for a given user and filter.
	 *
	 * @param userId
	 *        the user ID to get requests for
	 * @param filter
	 *        the search criteria
	 * @param sortDescriptors
	 *        optional sort descriptors
	 * @param offset
	 *        optional starting offset
	 * @param max
	 *        optional max number of results
	 * @return the results, never {@code null}
	 * @since 2.1
	 */
	net.solarnetwork.dao.FilterResults<LocationRequest, Long> findLocationRequests(Long userId,
			LocationRequestCriteria filter, @Nullable List<SortDescriptor> sortDescriptors,
			@Nullable Long offset, @Nullable Integer max);

	/**
	 * Get a specific location request.
	 *
	 * @param userId
	 *        the user ID to get the request for
	 * @param id
	 *        the request ID
	 * @return the matching entity
	 * @throws AuthorizationException
	 *         with {@link AuthorizationException.Reason#UNKNOWN_OBJECT} if the
	 *         user has no such request
	 * @since 2.1
	 */
	LocationRequest getLocationRequest(Long userId, Long id);

	/**
	 * Submit a location request.
	 *
	 * @param userId
	 *        the user ID
	 * @param info
	 *        the request info
	 * @return the request entity
	 */
	LocationRequest submitLocationRequest(Long userId, LocationRequestInfo info);

	/**
	 * Delete a specific location request.
	 *
	 * <p>
	 * Only requests in the {@link LocationRequestStatus#Submitted} state can be
	 * removed.
	 * </p>
	 *
	 * @param userId
	 *        the user ID of the request to delete
	 * @param id
	 *        the ID of the request to delete
	 * @throws AuthorizationException
	 *         with {@link AuthorizationException.Reason#UNKNOWN_OBJECT} if the
	 *         user has no such request
	 * @throws org.springframework.dao.DataIntegrityViolationException
	 *         if the request is not in the
	 *         {@link LocationRequestStatus#Submitted} state
	 * @since 2.1
	 */
	void removeLocationRequest(Long userId, Long id);

	/**
	 * Update an existing location request.
	 *
	 * <p>
	 * Only requests in the {@link LocationRequestStatus#Submitted} state can be
	 * updated.
	 * </p>
	 *
	 * @param userId
	 *        the user ID of the request to save
	 * @param id
	 *        the ID of the request to update
	 * @param info
	 *        the request details to save
	 * @return the saved request details
	 * @throws AuthorizationException
	 *         with {@link AuthorizationException.Reason#UNKNOWN_OBJECT} if the
	 *         user has no such request
	 * @throws org.springframework.dao.DataIntegrityViolationException
	 *         if the request is not in the
	 *         {@link LocationRequestStatus#Submitted} state
	 * @since 2.1
	 */
	LocationRequest updateLocationRequest(Long userId, Long id, LocationRequestInfo info);

}
