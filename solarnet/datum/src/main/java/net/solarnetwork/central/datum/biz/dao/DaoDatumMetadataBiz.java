/* ==================================================================
 * DaoDatumMetadataBiz.java - Oct 3, 2014 4:02:04 PM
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

package net.solarnetwork.central.datum.biz.dao;

import static java.util.stream.Collectors.toList;
import static java.util.stream.StreamSupport.stream;
import static net.solarnetwork.util.ObjectUtils.nonnull;
import static net.solarnetwork.util.ObjectUtils.requireNonNullArgument;
import static org.springframework.util.StringUtils.hasText;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.BiFunction;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;
import org.jspecify.annotations.Nullable;
import org.springframework.context.MessageSource;
import org.springframework.core.task.TaskExecutor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import net.solarnetwork.central.common.dao.BasicLocationRequestCriteria;
import net.solarnetwork.central.common.dao.LocationRequestCriteria;
import net.solarnetwork.central.common.dao.LocationRequestDao;
import net.solarnetwork.central.datum.biz.DatumMetadataBiz;
import net.solarnetwork.central.datum.domain.GeneralLocationDatumMetadataFilter;
import net.solarnetwork.central.datum.domain.GeneralLocationDatumMetadataFilterMatch;
import net.solarnetwork.central.datum.domain.GeneralNodeDatumMetadataFilter;
import net.solarnetwork.central.datum.domain.GeneralNodeDatumMetadataFilterMatch;
import net.solarnetwork.central.datum.domain.LocationSourcePK;
import net.solarnetwork.central.datum.domain.NodeSourcePK;
import net.solarnetwork.central.datum.domain.ObjectSourcePK;
import net.solarnetwork.central.datum.v2.dao.BasicDatumCriteria;
import net.solarnetwork.central.datum.v2.dao.DatumStreamMetadataDao;
import net.solarnetwork.central.datum.v2.dao.ObjectStreamCriteria;
import net.solarnetwork.central.datum.v2.support.DatumUtils;
import net.solarnetwork.central.domain.LocationRequest;
import net.solarnetwork.central.domain.LocationRequestInfo;
import net.solarnetwork.central.domain.LocationRequestStatus;
import net.solarnetwork.central.domain.ObjectDatumStreamMetadataId;
import net.solarnetwork.central.mail.MailService;
import net.solarnetwork.central.mail.support.BasicMailAddress;
import net.solarnetwork.central.mail.support.ClasspathResourceMessageTemplateDataSource;
import net.solarnetwork.central.security.AuthorizationException;
import net.solarnetwork.central.security.AuthorizationException.Reason;
import net.solarnetwork.central.support.SearchFilterUtils;
import net.solarnetwork.codec.jackson.JsonUtils;
import net.solarnetwork.dao.BasicFilterResults;
import net.solarnetwork.dao.FilterResults;
import net.solarnetwork.domain.BasicLocation;
import net.solarnetwork.domain.Location;
import net.solarnetwork.domain.SortDescriptor;
import net.solarnetwork.domain.datum.GeneralDatumMetadata;
import net.solarnetwork.domain.datum.ObjectDatumKind;
import net.solarnetwork.domain.datum.ObjectDatumStreamMetadata;
import net.solarnetwork.util.MapPathMatcher;
import net.solarnetwork.util.SearchFilter;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

/**
 * DAO-based implementation of {@link DatumMetadataBiz}.
 *
 * @author matt
 * @version 3.2
 */
public class DaoDatumMetadataBiz implements DatumMetadataBiz {

	/**
	 * The maximum number of location datum metadata search results, also used
	 * when no maximum is given.
	 *
	 * @since 3.1
	 */
	public static final int LOCATION_METADATA_MAX_RESULTS = 1000;

	/**
	 * The error message when searching for location datum metadata without
	 * enough criteria.
	 *
	 * @since 3.1
	 */
	public static final String LOCATION_METADATA_CRITERIA_REQUIRED_MESSAGE = "At least one query, "
			+ "locationId, locationIds, sourceId, sourceIds, or location.* parameter is required; "
			+ "tags alone are not supported.";

	private final DatumStreamMetadataDao metaDao;
	private final LocationRequestDao locationRequestDao;
	private final ObjectMapper objectMapper;

	private @Nullable String locationRequestSubmittedAlertEmailRecipient;
	private @Nullable MailService mailService;
	private @Nullable MessageSource messageSource;
	private @Nullable TaskExecutor taskExecutor;

	/**
	 * Constructor.
	 *
	 * @param metaDao
	 *        the metadata DAO to use
	 * @param locationRequestDao
	 *        the location request DAO to use
	 * @param objectMapper
	 *        the mapper to use
	 * @throws IllegalArgumentException
	 *         if any argument is {@code null}
	 */
	public DaoDatumMetadataBiz(DatumStreamMetadataDao metaDao, LocationRequestDao locationRequestDao,
			ObjectMapper objectMapper) {
		super();
		this.metaDao = requireNonNullArgument(metaDao, "metaDao");
		this.locationRequestDao = requireNonNullArgument(locationRequestDao, "locationRequestDao");
		this.objectMapper = requireNonNullArgument(objectMapper, "objectMapper");
	}

	private static @Nullable GeneralDatumMetadata extractGeneralDatumMetadata(
			Iterable<ObjectDatumStreamMetadata> metas) {
		if ( metas != null ) {
			// assume at most 1 result... use first available
			for ( ObjectDatumStreamMetadata m : metas ) {
				return JsonUtils.getObjectFromJSON(m.getMetaJson(), GeneralDatumMetadata.class);
			}
		}
		return null;
	}

	private void mergeMetadata(ObjectSourcePK id, GeneralDatumMetadata meta) {
		BasicDatumCriteria filter = new BasicDatumCriteria();
		if ( id instanceof LocationSourcePK ) {
			filter.setLocationId(id.getObjectId());
			filter.setObjectKind(ObjectDatumKind.Location);
		} else {
			filter.setNodeId(id.getObjectId());
			filter.setObjectKind(ObjectDatumKind.Node);
		}
		filter.setSourceId(id.getSourceId());
		Iterable<ObjectDatumStreamMetadata> metas = metaDao.findDatumStreamMetadata(filter);

		final GeneralDatumMetadata existingMeta = extractGeneralDatumMetadata(metas);
		GeneralDatumMetadata newMeta = meta;
		if ( existingMeta != null && !existingMeta.equals(meta) ) {
			newMeta = new GeneralDatumMetadata(existingMeta);
			newMeta.merge(meta, true);
		}
		if ( newMeta != null && !newMeta.equals(existingMeta) ) {
			// have changes, so persist
			String json = JsonUtils.getJSONString(newMeta, null);
			metaDao.replaceJsonMeta(id, json);
		}
	}

	@Transactional(readOnly = false, propagation = Propagation.REQUIRED)
	@Override
	public void addGeneralNodeDatumMetadata(Long nodeId, String sourceId, GeneralDatumMetadata meta) {
		assert nodeId != null;
		assert sourceId != null;
		assert meta != null;
		mergeMetadata(new NodeSourcePK(nodeId, sourceId), meta);
	}

	@Transactional(readOnly = false, propagation = Propagation.REQUIRED)
	@Override
	public void storeGeneralNodeDatumMetadata(Long nodeId, String sourceId, GeneralDatumMetadata meta) {
		assert nodeId != null;
		assert sourceId != null;
		assert meta != null;
		String json = JsonUtils.getJSONString(meta, null);
		metaDao.replaceJsonMeta(new NodeSourcePK(nodeId, sourceId), json);
	}

	@Transactional(readOnly = false, propagation = Propagation.REQUIRED)
	@Override
	public void removeGeneralNodeDatumMetadata(Long nodeId, String sourceId) {
		metaDao.replaceJsonMeta(new NodeSourcePK(nodeId, sourceId), null);
	}

	@Transactional(readOnly = true, propagation = Propagation.SUPPORTS)
	@Override
	public FilterResults<GeneralNodeDatumMetadataFilterMatch, NodeSourcePK> findGeneralNodeDatumMetadata(
			GeneralNodeDatumMetadataFilter filter, @Nullable List<SortDescriptor> sortDescriptors,
			@Nullable Long offset, @Nullable Integer max) {
		BasicDatumCriteria criteria = requireNonNullArgument(
				DatumUtils.criteriaFromFilter(filter, sortDescriptors, offset, max), "criteria");
		criteria.setObjectKind(ObjectDatumKind.Node);
		Iterable<ObjectDatumStreamMetadata> data = metaDao.findDatumStreamMetadata(criteria);
		List<GeneralNodeDatumMetadataFilterMatch> matches = stream(data.spliterator(), false)
				.map(DatumUtils::toGeneralNodeDatumMetadataMatch).collect(toList());
		return new BasicFilterResults<>(matches, (long) matches.size(), 0L, matches.size());
	}

	@Transactional(readOnly = false, propagation = Propagation.REQUIRED)
	@Override
	public void addGeneralLocationDatumMetadata(Long locationId, String sourceId,
			GeneralDatumMetadata meta) {
		assert locationId != null;
		assert sourceId != null;
		assert meta != null;
		mergeMetadata(new LocationSourcePK(locationId, sourceId), meta);
	}

	@Transactional(readOnly = false, propagation = Propagation.REQUIRED)
	@Override
	public void storeGeneralLocationDatumMetadata(Long locationId, String sourceId,
			GeneralDatumMetadata meta) {
		assert locationId != null;
		assert sourceId != null;
		assert meta != null;
		String json = JsonUtils.getJSONString(meta, null);
		metaDao.replaceJsonMeta(new LocationSourcePK(locationId, sourceId), json);
	}

	@Transactional(readOnly = false, propagation = Propagation.REQUIRED)
	@Override
	public void removeGeneralLocationDatumMetadata(Long locationId, String sourceId) {
		metaDao.replaceJsonMeta(new LocationSourcePK(locationId, sourceId), null);
	}

	@Transactional(readOnly = true, propagation = Propagation.SUPPORTS)
	@Override
	public FilterResults<GeneralLocationDatumMetadataFilterMatch, LocationSourcePK> findGeneralLocationDatumMetadata(
			GeneralLocationDatumMetadataFilter filter, @Nullable List<SortDescriptor> sortDescriptors,
			@Nullable Long offset, @Nullable Integer max) {
		if ( !hasLocationMetadataSearchCriteria(requireNonNullArgument(filter, "filter")) ) {
			// tags alone are not supported, as matching the JSON metadata of every
			// location is expensive
			throw new IllegalArgumentException(LOCATION_METADATA_CRITERIA_REQUIRED_MESSAGE);
		}
		BasicDatumCriteria criteria = requireNonNullArgument(
				DatumUtils.criteriaFromFilter(filter, sortDescriptors, offset,
						(max != null && max > 0 && max < LOCATION_METADATA_MAX_RESULTS ? max
								: LOCATION_METADATA_MAX_RESULTS)),
				"criteria");
		criteria.setObjectKind(ObjectDatumKind.Location);
		return metaDao.findFilteredDatumStreamMetadata(criteria,
				meta -> nonnull(DatumUtils.toGeneralLocationDatumMetadataMatch(meta), "match"));
	}

	private static boolean hasLocationMetadataSearchCriteria(GeneralLocationDatumMetadataFilter filter) {
		// match the criteria the DAO treats as enough to also apply tags
		final Long[] locationIds = filter.getLocationIds();
		if ( locationIds != null && locationIds.length > 0 ) {
			return true;
		}
		final String[] sourceIds = filter.getSourceIds();
		if ( sourceIds != null && sourceIds.length > 0 ) {
			return true;
		}
		final Location loc = filter.getLocation();
		return (loc != null && (hasText(loc.getName()) || hasText(loc.getCountry())
				|| hasText(loc.getRegion()) || hasText(loc.getStateOrProvince())
				|| hasText(loc.getLocality()) || hasText(loc.getPostalCode())
				|| hasText(loc.getTimeZoneId()) || hasText(loc.getStreet())));
	}

	private <T extends ObjectSourcePK> Set<T> findMetadataForMetadataFilter(
			ObjectStreamCriteria criteria, String metadataFilter, BiFunction<Long, String, T> factory) {
		// parse metadata filter into SearchFilter
		SearchFilter filter = SearchFilterUtils.parseSearchFilter(metadataFilter);
		if ( filter == null ) {
			throw new IllegalArgumentException("Invalid metadata filter.");
		}

		// execute query to find all metadata matching IDS
		Iterable<ObjectDatumStreamMetadata> metas = metaDao.findDatumStreamMetadata(criteria);

		// filter out only those matching the SearchFilter
		return StreamSupport.stream(metas.spliterator(), false).filter(m -> {
			Map<String, Object> map = JsonUtils.getStringMap(m.getMetaJson());
			return (map != null && MapPathMatcher.matches(map, filter));
		}).map(m -> factory.apply(m.getObjectId(), m.getSourceId()))
				.collect(Collectors.toCollection(LinkedHashSet::new));
	}

	@Transactional(readOnly = true, propagation = Propagation.SUPPORTS)
	@Override
	public Set<NodeSourcePK> getGeneralNodeDatumMetadataFilteredSources(Long[] nodeIds,
			String metadataFilter) {
		if ( nodeIds == null || nodeIds.length < 1 || metadataFilter == null
				|| metadataFilter.isEmpty() ) {
			return Collections.emptySet();
		}
		BasicDatumCriteria criteria = new BasicDatumCriteria();
		criteria.setNodeIds(nodeIds);
		return findMetadataForMetadataFilter(criteria, metadataFilter, NodeSourcePK::new);
	}

	@Transactional(readOnly = true, propagation = Propagation.SUPPORTS)
	@Override
	public Set<LocationSourcePK> getGeneralLocationDatumMetadataFilteredSources(Long[] locationIds,
			String metadataFilter) {
		if ( locationIds == null || locationIds.length < 1 || metadataFilter == null
				|| metadataFilter.isEmpty() ) {
			return Collections.emptySet();
		}
		BasicDatumCriteria criteria = new BasicDatumCriteria();
		criteria.setLocationIds(locationIds);
		return findMetadataForMetadataFilter(criteria, metadataFilter, LocationSourcePK::new);
	}

	@Transactional(readOnly = true, propagation = Propagation.SUPPORTS)
	@Override
	public Iterable<ObjectDatumStreamMetadata> findDatumStreamMetadata(ObjectStreamCriteria filter) {
		return metaDao.findDatumStreamMetadata(filter);
	}

	@Transactional(readOnly = true, propagation = Propagation.SUPPORTS)
	@Override
	public Set<ObjectDatumStreamMetadataId> findDatumStreamMetadataIds(ObjectStreamCriteria filter) {
		Iterable<ObjectDatumStreamMetadataId> result = metaDao.findDatumStreamMetadataIds(filter);
		if ( result instanceof Set ) {
			return (Set<ObjectDatumStreamMetadataId>) result;
		}
		return StreamSupport.stream(result.spliterator(), false)
				.collect(Collectors.toCollection(LinkedHashSet::new));
	}

	@Transactional(readOnly = true, propagation = Propagation.SUPPORTS)
	@Override
	public net.solarnetwork.dao.FilterResults<LocationRequest, Long> findLocationRequests(
			final Long userId, final LocationRequestCriteria filter,
			final @Nullable List<SortDescriptor> sortDescriptors, final @Nullable Long offset,
			final @Nullable Integer max) {
		requireNonNullArgument(userId, "userId");
		BasicLocationRequestCriteria criteria = new BasicLocationRequestCriteria(filter);
		criteria.setUserId(userId);
		return locationRequestDao.findFiltered(criteria, sortDescriptors, offset, max);
	}

	@Transactional(readOnly = true, propagation = Propagation.SUPPORTS)
	@Override
	public LocationRequest getLocationRequest(final Long userId, final Long id) {
		BasicLocationRequestCriteria criteria = new BasicLocationRequestCriteria();
		criteria.setUserId(requireNonNullArgument(userId, "userId"));
		List<LocationRequest> results = locationRequestDao.find(requireNonNullArgument(id, "id"),
				criteria);
		if ( results.isEmpty() ) {
			throw new AuthorizationException(Reason.UNKNOWN_OBJECT, id);
		}
		return results.getFirst();
	}

	private LocationRequestInfo normalizedInfo(LocationRequestInfo info) {
		LocationRequestInfo infoToSave = requireNonNullArgument(info, "info").clone();
		BasicLocation norm = BasicLocation
				.normalizedLocation(requireNonNullArgument(info.getLocation(), "info.location"));
		if ( !norm.hasLocationCriteria() || norm.getCountry() == null || norm.getTimeZoneId() == null
				|| (norm.getRegion() == null && norm.getStateOrProvince() == null)
				|| norm.getLocality() == null ) {
			throw new IllegalArgumentException(
					"Location details must be provided, i.e. country, zone, stateOrProvince, locality, etc.");
		}
		infoToSave.setLocation(norm);
		return infoToSave;
	}

	@Transactional(readOnly = false, propagation = Propagation.REQUIRED)
	@Override
	public LocationRequest submitLocationRequest(final Long userId, final LocationRequestInfo info) {
		LocationRequest entity = new LocationRequest();
		entity.setUserId(requireNonNullArgument(userId, "userId"));
		LocationRequestInfo infoToSave = normalizedInfo(info);
		try {
			entity.setJsonData(objectMapper.writeValueAsString(infoToSave));
		} catch ( JacksonException e ) {
			throw new IllegalArgumentException("Invalid JSON data: " + e.getMessage(), e);
		}
		entity.setStatus(LocationRequestStatus.Submitted);
		Long id = locationRequestDao.save(entity);

		final MailService mailService = this.mailService;
		final MessageSource messageSource = this.messageSource;
		final String recipient = this.locationRequestSubmittedAlertEmailRecipient;
		if ( mailService != null && messageSource != null && recipient != null ) {
			Runnable task = () -> {
				Map<String, Object> mailModel = new HashMap<>(4);
				mailModel.put("userId", userId);
				mailModel.put("requestId", id);
				mailModel.put("info", infoToSave);
				mailService.sendMail(new BasicMailAddress(null, recipient),
						new ClasspathResourceMessageTemplateDataSource(Locale.getDefault(),
								messageSource.getMessage("location.request.submitted.mail.subject", null,
										Locale.getDefault()),
								"META-INF/mail/location-request-submitted.txt", mailModel));
			};
			if ( taskExecutor != null ) {
				taskExecutor.execute(task);
			} else {
				task.run();
			}
		}

		return nonnull(locationRequestDao.get(id), "Saved request");
	}

	@Transactional(readOnly = false, propagation = Propagation.REQUIRED)
	@Override
	public LocationRequest updateLocationRequest(final Long userId, final Long id,
			final LocationRequestInfo info) {
		LocationRequest entity = getLocationRequest(userId, id);
		if ( entity.getStatus() != LocationRequestStatus.Submitted ) {
			throw new DataIntegrityViolationException(String.format(
					"Only requests with status %s can be updated.", LocationRequestStatus.Submitted));
		}
		LocationRequestInfo infoToSave = normalizedInfo(info);
		try {
			entity.setJsonData(objectMapper.writeValueAsString(infoToSave));
		} catch ( JacksonException e ) {
			throw new RuntimeException("Error generating JSON data: " + e.getMessage(), e);
		}
		return nonnull(locationRequestDao.get(locationRequestDao.save(entity)), "Saved request");
	}

	@Transactional(readOnly = false, propagation = Propagation.REQUIRED)
	@Override
	public void removeLocationRequest(final Long userId, final Long id) {
		BasicLocationRequestCriteria criteria = new BasicLocationRequestCriteria();
		criteria.setUserId(requireNonNullArgument(userId, "userId"));
		criteria.setRequestStatus(LocationRequestStatus.Submitted);
		int count = locationRequestDao.delete(requireNonNullArgument(id, "id"), criteria);
		if ( count < 1 ) {
			// this throws an exception if the request is unknown
			getLocationRequest(userId, id);
			throw new DataIntegrityViolationException(String.format(
					"Only requests with status %s can be deleted.", LocationRequestStatus.Submitted));
		}
	}

	/**
	 * Set the recipient mail address for location request submission alerts.
	 *
	 * @param locationRequestSubmittedAlertEmailRecipient
	 *        the locationRequestSubmittedAlertEmailRecipient to set
	 */
	public final void setLocationRequestSubmittedAlertEmailRecipient(
			String locationRequestSubmittedAlertEmailRecipient) {
		this.locationRequestSubmittedAlertEmailRecipient = locationRequestSubmittedAlertEmailRecipient;
	}

	/**
	 * Set a mail service to send emails with.
	 *
	 * @param mailService
	 *        the service to set
	 */
	public final void setMailService(MailService mailService) {
		this.mailService = mailService;
	}

	/**
	 * Set a message source.
	 *
	 * @param messageSource
	 *        the source to set
	 */
	public final void setMessageSource(MessageSource messageSource) {
		this.messageSource = messageSource;
	}

	/**
	 * Set a task executor.
	 *
	 * @param taskExecutor
	 *        the taskExecutor to set
	 */
	public final void setTaskExecutor(TaskExecutor taskExecutor) {
		this.taskExecutor = taskExecutor;
	}

}
