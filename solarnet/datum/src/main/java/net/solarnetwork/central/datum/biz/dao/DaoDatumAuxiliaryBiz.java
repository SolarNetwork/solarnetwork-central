/* ==================================================================
 * DaoDatumAuxiliaryBiz.java - 4/02/2019 12:24:16 pm
 *
 * Copyright 2019 SolarNetwork.net Dev Team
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

import static net.solarnetwork.central.datum.v2.support.DatumUtils.toGeneralNodeDatumAuxiliaryFilterMatch;
import static net.solarnetwork.util.ObjectUtils.nonnull;
import static net.solarnetwork.util.ObjectUtils.requireNonNullArgument;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.BindException;
import org.springframework.validation.Errors;
import net.solarnetwork.central.ValidationException;
import net.solarnetwork.central.datum.biz.DatumAuxiliaryBiz;
import net.solarnetwork.central.datum.domain.GeneralNodeDatumAuxiliary;
import net.solarnetwork.central.datum.domain.GeneralNodeDatumAuxiliaryFilter;
import net.solarnetwork.central.datum.domain.GeneralNodeDatumAuxiliaryFilterMatch;
import net.solarnetwork.central.datum.domain.GeneralNodeDatumAuxiliaryPK;
import net.solarnetwork.central.datum.v2.dao.BasicDatumCriteria;
import net.solarnetwork.central.datum.v2.dao.DatumAuxiliaryEntity;
import net.solarnetwork.central.datum.v2.dao.DatumAuxiliaryEntityDao;
import net.solarnetwork.central.datum.v2.dao.DatumStreamMetadataDao;
import net.solarnetwork.central.datum.v2.domain.DatumAuxiliary;
import net.solarnetwork.central.datum.v2.domain.DatumAuxiliaryPK;
import net.solarnetwork.central.datum.v2.support.DatumUtils;
import net.solarnetwork.central.security.AuthorizationException;
import net.solarnetwork.central.security.AuthorizationException.Reason;
import net.solarnetwork.dao.BasicFilterResults;
import net.solarnetwork.dao.FilterResults;
import net.solarnetwork.domain.SortDescriptor;
import net.solarnetwork.domain.datum.DatumAuxiliaryType;
import net.solarnetwork.domain.datum.ObjectDatumKind;
import net.solarnetwork.domain.datum.ObjectDatumStreamMetadata;

/**
 * DAO based implementation of {@link DatumAuxiliaryBiz}.
 *
 * @author matt
 * @version 2.2
 * @since 1.4
 */
public class DaoDatumAuxiliaryBiz implements DatumAuxiliaryBiz {

	private final DatumAuxiliaryEntityDao datumAuxiliaryDao;
	private final DatumStreamMetadataDao metaDao;

	/**
	 * Constructor.
	 *
	 * @param datumAuxiliaryDao
	 *        the DAO to use
	 * @param metaDao
	 *        the metadata DAO to use
	 * @throws IllegalArgumentException
	 *         if any argument is {@code null}
	 */
	public DaoDatumAuxiliaryBiz(DatumAuxiliaryEntityDao datumAuxiliaryDao,
			DatumStreamMetadataDao metaDao) {
		super();
		this.datumAuxiliaryDao = requireNonNullArgument(datumAuxiliaryDao, "datumAuxiliaryDao");
		this.metaDao = requireNonNullArgument(metaDao, "metaDao");
	}

	private ObjectDatumStreamMetadata metaForId(GeneralNodeDatumAuxiliaryPK id) {
		BasicDatumCriteria filter = new BasicDatumCriteria();
		filter.setNodeId(id.getNodeId());
		filter.setSourceId(id.getSourceId());
		filter.setObjectKind(ObjectDatumKind.Node);
		Iterable<ObjectDatumStreamMetadata> metas = metaDao.findDatumStreamMetadata(filter);
		for ( ObjectDatumStreamMetadata meta : metas ) {
			// the DAO supports source ID patterns, but an ID must name exactly one stream
			if ( id.getSourceId().equals(meta.getSourceId()) ) {
				return meta;
			}
		}
		throw new AuthorizationException(Reason.UNKNOWN_OBJECT, id);
	}

	@Transactional(readOnly = true, propagation = Propagation.SUPPORTS)
	@Override
	public @Nullable GeneralNodeDatumAuxiliary getGeneralNodeDatumAuxiliary(
			GeneralNodeDatumAuxiliaryPK id) {
		ObjectDatumStreamMetadata meta = metaForId(id);
		DatumAuxiliaryPK auxId = new DatumAuxiliaryPK(meta.getStreamId(),
				requireNonNullArgument(id.getCreated(), "id.created"),
				id.getType() != null ? id.getType() : DatumAuxiliaryType.Reset);
		DatumAuxiliaryEntity datum = datumAuxiliaryDao.get(auxId);
		if ( datum == null ) {
			throw new AuthorizationException(Reason.UNKNOWN_OBJECT, id);
		}
		return DatumUtils.toGeneralNodeDatumAuxiliary(datum, meta);
	}

	private DatumAuxiliaryEntity convert(GeneralNodeDatumAuxiliary d, UUID streamId) {
		return new DatumAuxiliaryEntity(streamId, d.getCreated(),
				d.getType() != null ? d.getType() : DatumAuxiliaryType.Reset, d.getCreated(),
				d.getSamplesFinal(), d.getSamplesStart(), d.getNotes(), d.getMeta());
	}

	@Transactional(readOnly = false, propagation = Propagation.REQUIRED)
	@Override
	public void storeGeneralNodeDatumAuxiliary(GeneralNodeDatumAuxiliary datum) {
		ObjectDatumStreamMetadata meta = metaForId(datum.getId());
		DatumAuxiliaryEntity d = convert(datum, meta.getStreamId());
		datumAuxiliaryDao.save(d);
	}

	@Transactional(readOnly = false, propagation = Propagation.REQUIRED)
	@Override
	public boolean moveGeneralNodeDatumAuxiliary(GeneralNodeDatumAuxiliaryPK from,
			GeneralNodeDatumAuxiliary to) {
		ObjectDatumStreamMetadata fromMeta = metaForId(from);
		DatumAuxiliaryPK fromId = new DatumAuxiliaryPK(fromMeta.getStreamId(), from.getCreated(),
				from.getType() != null ? from.getType() : DatumAuxiliaryType.Reset);

		// re-use the same metadata if node+source same in from & to
		ObjectDatumStreamMetadata toMeta = (from.getNodeId().equals(to.getId().getNodeId())
				&& from.getSourceId().equals(to.getId().getSourceId()) ? fromMeta
						: metaForId(to.getId()));
		DatumAuxiliaryEntity toDatum = convert(to, toMeta.getStreamId());
		return datumAuxiliaryDao.move(fromId, toDatum);
	}

	@Transactional(readOnly = false, propagation = Propagation.REQUIRED)
	@Override
	public void removeGeneralNodeDatumAuxiliary(GeneralNodeDatumAuxiliaryPK id) {
		ObjectDatumStreamMetadata meta = metaForId(id);
		DatumAuxiliaryPK datumId = new DatumAuxiliaryPK(meta.getStreamId(), id.getCreated(),
				id.getType());
		DatumAuxiliaryEntity aux = datumAuxiliaryDao.get(datumId);
		if ( aux == null ) {
			throw new AuthorizationException(Reason.UNKNOWN_OBJECT, id);
		}
		datumAuxiliaryDao.delete(aux);
	}

	@Transactional(readOnly = true, propagation = Propagation.SUPPORTS)
	@Override
	public FilterResults<GeneralNodeDatumAuxiliaryFilterMatch, GeneralNodeDatumAuxiliaryPK> findGeneralNodeDatumAuxiliary(
			GeneralNodeDatumAuxiliaryFilter criteria, @Nullable List<SortDescriptor> sortDescriptors,
			@Nullable Long offset, @Nullable Integer max) {
		final BasicDatumCriteria c = requireNonNullArgument(
				DatumUtils.criteriaFromFilter(criteria, sortDescriptors, offset, max), "criteria");
		c.setObjectKind(ObjectDatumKind.Node);
		requireDateRange(c);

		// search on demand for streams based on found aux stream IDs
		final BasicDatumCriteria metaCriteria = new BasicDatumCriteria();
		metaCriteria.setObjectKind(ObjectDatumKind.Node);
		metaCriteria.setUserIds(criteria.getUserIds());

		FilterResults<DatumAuxiliary, DatumAuxiliaryPK> r = datumAuxiliaryDao.findFiltered(c);

		final Map<UUID, ObjectDatumStreamMetadata> metaCache = new HashMap<>(8);
		List<GeneralNodeDatumAuxiliaryFilterMatch> data = new ArrayList<>(r.getReturnedResultCount());
		for ( DatumAuxiliary aux : r ) {
			ObjectDatumStreamMetadata meta = metaCache.get(aux.getStreamId());
			if ( meta == null ) {
				metaCriteria.setStreamId(aux.getStreamId());
				meta = nonnull(metaDao.findStreamMetadata(metaCriteria), "Stream metadata");
				metaCache.put(aux.getStreamId(), meta);
			}
			data.add(toGeneralNodeDatumAuxiliaryFilterMatch(aux, meta));
		}

		return new BasicFilterResults<>(data, r.getTotalResults(), r.getStartingOffset(),
				r.getReturnedResultCount());
	}

	private static void requireDateRange(BasicDatumCriteria criteria) {
		if ( criteria.hasDateOrLocalDateRange() ) {
			return;
		}
		final Errors errors = new BindException(criteria, "filter");
		errors.reject("error.filter.dateRange.required", "A date range is required.");
		throw new ValidationException(errors);
	}

}
