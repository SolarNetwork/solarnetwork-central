/* ==================================================================
 * JdbcDatumEntityDao.java - 19/11/2020 3:12:06 pm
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

package net.solarnetwork.central.datum.v2.dao.jdbc;

import static java.lang.String.format;
import static java.util.Collections.singleton;
import static java.util.Collections.singletonMap;
import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;
import static java.util.stream.StreamSupport.stream;
import static net.solarnetwork.central.datum.support.DatumUtils.convertGeneralDatum;
import static net.solarnetwork.central.datum.v2.dao.jdbc.AggregateDatumEntityRowMapper.mapperForAggregate;
import static net.solarnetwork.dao.StreamDatumFilteredResultsProcessor.METADATA_PROVIDER_ATTR;
import static net.solarnetwork.dao.jdbc.CommonJdbcUtils.executeCountQuery;
import static net.solarnetwork.dao.jdbc.CommonJdbcUtils.executeFilterQuery;
import static net.solarnetwork.domain.datum.ObjectDatumStreamMetadataProvider.staticProvider;
import static net.solarnetwork.util.ObjectUtils.nonnull;
import static net.solarnetwork.util.ObjectUtils.requireNonNullArgument;
import java.io.IOException;
import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import javax.cache.Cache;
import javax.sql.DataSource;
import org.jspecify.annotations.Nullable;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataRetrievalFailureException;
import org.springframework.jdbc.core.JdbcOperations;
import org.springframework.jdbc.core.PreparedStatementCreator;
import org.springframework.jdbc.core.ResultSetExtractor;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.transaction.PlatformTransactionManager;
import net.solarnetwork.central.common.dao.jdbc.ObjectDatumStreamMetadataIdRowMapper;
import net.solarnetwork.central.datum.domain.GeneralLocationDatum;
import net.solarnetwork.central.datum.domain.GeneralNodeDatum;
import net.solarnetwork.central.datum.domain.GeneralNodeDatumFilterMatch;
import net.solarnetwork.central.datum.domain.GeneralObjectDatum;
import net.solarnetwork.central.datum.domain.GeneralObjectDatumKey;
import net.solarnetwork.central.datum.domain.LocationSourcePK;
import net.solarnetwork.central.datum.domain.NodeSourcePK;
import net.solarnetwork.central.datum.domain.ObjectSourcePK;
import net.solarnetwork.central.datum.domain.ReportingGeneralNodeDatum;
import net.solarnetwork.central.datum.v2.dao.BasicDatumCriteria;
import net.solarnetwork.central.datum.v2.dao.BasicObjectDatumStreamFilterResults;
import net.solarnetwork.central.datum.v2.dao.DatumCriteria;
import net.solarnetwork.central.datum.v2.dao.DatumEntity;
import net.solarnetwork.central.datum.v2.dao.DatumEntityDao;
import net.solarnetwork.central.datum.v2.dao.DatumMaintenanceDao;
import net.solarnetwork.central.datum.v2.dao.DatumStreamCriteria;
import net.solarnetwork.central.datum.v2.dao.DatumStreamMetadataDao;
import net.solarnetwork.central.datum.v2.dao.MaterializedViewCriteria;
import net.solarnetwork.central.datum.v2.dao.ObjectDatumStreamFilterResults;
import net.solarnetwork.central.datum.v2.dao.ObjectMetadataCriteria;
import net.solarnetwork.central.datum.v2.dao.ObjectStreamCriteria;
import net.solarnetwork.central.datum.v2.dao.ProviderObjectDatumStreamFilterResults;
import net.solarnetwork.central.datum.v2.dao.ReadingDatumDao;
import net.solarnetwork.central.datum.v2.dao.ReadingDatumEntity;
import net.solarnetwork.central.datum.v2.dao.jdbc.sql.DatumSqlUtils.MetadataSelectStyle;
import net.solarnetwork.central.datum.v2.dao.jdbc.sql.DeleteDatum;
import net.solarnetwork.central.datum.v2.dao.jdbc.sql.DeleteDatumById;
import net.solarnetwork.central.datum.v2.dao.jdbc.sql.GetDatum;
import net.solarnetwork.central.datum.v2.dao.jdbc.sql.InsertDatum;
import net.solarnetwork.central.datum.v2.dao.jdbc.sql.InsertStaleAggregateDatumSelect;
import net.solarnetwork.central.datum.v2.dao.jdbc.sql.SelectDatum;
import net.solarnetwork.central.datum.v2.dao.jdbc.sql.SelectDatumAvailableTimeRange;
import net.solarnetwork.central.datum.v2.dao.jdbc.sql.SelectDatumCalculatedAt;
import net.solarnetwork.central.datum.v2.dao.jdbc.sql.SelectDatumPartialAggregate;
import net.solarnetwork.central.datum.v2.dao.jdbc.sql.SelectDatumRecordCounts;
import net.solarnetwork.central.datum.v2.dao.jdbc.sql.SelectDatumRunningTotal;
import net.solarnetwork.central.datum.v2.dao.jdbc.sql.SelectObjectStreamMetadata;
import net.solarnetwork.central.datum.v2.dao.jdbc.sql.SelectReadingDifference;
import net.solarnetwork.central.datum.v2.dao.jdbc.sql.SelectStaleAggregateDatum;
import net.solarnetwork.central.datum.v2.dao.jdbc.sql.SelectStreamMetadata;
import net.solarnetwork.central.datum.v2.dao.jdbc.sql.StoreDatum;
import net.solarnetwork.central.datum.v2.dao.jdbc.sql.StoreGeneralObjectDatum;
import net.solarnetwork.central.datum.v2.dao.jdbc.sql.UpdateObjectStreamMetadataAttributes;
import net.solarnetwork.central.datum.v2.dao.jdbc.sql.UpdateObjectStreamMetadataJson;
import net.solarnetwork.central.datum.v2.domain.AuditDatum;
import net.solarnetwork.central.datum.v2.domain.Datum;
import net.solarnetwork.central.datum.v2.domain.DatumDateInterval;
import net.solarnetwork.central.datum.v2.domain.DatumPK;
import net.solarnetwork.central.datum.v2.domain.DatumRecordCounts;
import net.solarnetwork.central.datum.v2.domain.ObjectDatumId;
import net.solarnetwork.central.datum.v2.domain.ReadingDatum;
import net.solarnetwork.central.datum.v2.domain.StaleAggregateDatum;
import net.solarnetwork.central.datum.v2.domain.StreamKindPK;
import net.solarnetwork.central.datum.v2.support.DatumUtils;
import net.solarnetwork.central.domain.ObjectDatumStreamMetadataId;
import net.solarnetwork.dao.BasicBulkExportResult;
import net.solarnetwork.dao.BasicFilterResults;
import net.solarnetwork.dao.BulkLoadingDao;
import net.solarnetwork.dao.FilterResults;
import net.solarnetwork.dao.PaginationCriteria;
import net.solarnetwork.dao.StreamDatumFilteredResultsProcessor;
import net.solarnetwork.dao.jdbc.CountPreparedStatementCreatorProvider;
import net.solarnetwork.dao.jdbc.JdbcDatumBulkLoadingContextSupport;
import net.solarnetwork.domain.Location;
import net.solarnetwork.domain.SortDescriptor;
import net.solarnetwork.domain.Unique;
import net.solarnetwork.domain.datum.Aggregation;
import net.solarnetwork.domain.datum.DatumPropertiesStatistics;
import net.solarnetwork.domain.datum.DatumReadingType;
import net.solarnetwork.domain.datum.DatumSamples;
import net.solarnetwork.domain.datum.DatumStreamMetadata;
import net.solarnetwork.domain.datum.GeneralDatum;
import net.solarnetwork.domain.datum.ObjectDatumKind;
import net.solarnetwork.domain.datum.ObjectDatumStreamMetadata;
import net.solarnetwork.domain.datum.ObjectDatumStreamMetadataProvider;
import net.solarnetwork.domain.datum.StreamDatum;
import net.solarnetwork.util.StringLongMapping;

/**
 * {@link JdbcOperations} based implementation of {@link DatumEntityDao}.
 *
 * @author matt
 * @version 3.8
 * @since 3.8
 */
public class JdbcDatumEntityDao
		implements DatumEntityDao, DatumStreamMetadataDao, DatumMaintenanceDao, ReadingDatumDao {

	/**
	 * The default value for the {@code bulkLoadJdbcCall} property.
	 */
	public static final String DEFAULT_BULK_LOADING_JDBC_CALL = JdbcDatumBulkLoadingSupport.DEFAULT_STORE_DATUM_JDBC_CALL;

	/**
	 * The default value for the {@code bulkLoadStreamJdbcCall} property.
	 */
	public static final String DEFAULT_BULK_LOADING_STREAM_JDBC_CALL = JdbcDatumBulkLoadingSupport.DEFAULT_STORE_STREAM_DATUM_JDBC_CALL;

	/**
	 * The default value for the {@code bulkLoadMarkStaleJdbcCall} property.
	 */
	public static final String DEFAULT_BULK_LOADING_MARK_STALE_JDBC_CALL = JdbcDatumBulkLoadingSupport.DEFAULT_MARK_STALE_DATUM_HOURS_JDBC_CALL;

	/**
	 * The default value for the {@code bulkLoadAuditJdbcCall} property.
	 */
	public static final String DEFAULT_BULK_LOADING_AUDIT_CALL = JdbcDatumBulkLoadingSupport.DEFAULT_AUDIT_INCREMENT_DATUM_COUNT_CALL;

	/**
	 * The {@code maxMinuteAggregationHours} property default value.
	 *
	 * <p>
	 * This represents a 5-week time span to that full months can be queried.
	 * </p>
	 */
	public static final int DEFAULT_MAX_MINUTE_AGG_HOURS = (24 * 7 * 5);

	private final JdbcOperations jdbcTemplate;
	private @Nullable Cache<UUID, ObjectDatumStreamMetadata> streamMetadataCache;
	private @Nullable Cache<net.solarnetwork.domain.datum.ObjectDatumStreamMetadataId, ObjectDatumStreamMetadata> streamObjectMetadataCache;
	private @Nullable PlatformTransactionManager bulkLoadTransactionManager;
	private @Nullable DataSource bulkLoadDataSource;
	private String bulkLoadJdbcCall = DEFAULT_BULK_LOADING_JDBC_CALL;
	private String bulkLoadStreamJdbcCall = DEFAULT_BULK_LOADING_STREAM_JDBC_CALL;
	private String bulkLoadMarkStaleJdbcCall = DEFAULT_BULK_LOADING_MARK_STALE_JDBC_CALL;
	private String bulkLoadAuditJdbcCall = DEFAULT_BULK_LOADING_AUDIT_CALL;
	private int maxMinuteAggregationHours = DEFAULT_MAX_MINUTE_AGG_HOURS;

	/**
	 * Constructor.
	 *
	 * @param jdbcTemplate
	 *        the JDBC template
	 * @throws IllegalArgumentException
	 *         if {@code jdbcTemplate} is {@code null}
	 */
	public JdbcDatumEntityDao(JdbcOperations jdbcTemplate) {
		super();
		this.jdbcTemplate = requireNonNullArgument(jdbcTemplate, "jdbcTemplate");
	}

	@Override
	public Class<? extends DatumEntity> getObjectType() {
		return DatumEntity.class;
	}

	@Override
	public DatumPK save(DatumEntity entity) {
		jdbcTemplate.update(new InsertDatum(requireNonNullArgument(entity, "entity")));
		return entity.pk();
	}

	@Override
	public @Nullable DatumPK persist(GeneralObjectDatum<? extends GeneralObjectDatumKey> datum) {
		if ( datum == null || datum.getId() == null || datum.getId().getObjectId() == null
				|| datum.getId().getSourceId() == null ) {
			return null;
		}
		DatumSamples s = datum.getSamples();
		if ( s == null || s.isEmpty() ) {
			return null;
		}
		var sql = new StoreGeneralObjectDatum(datum);

		return jdbcTemplate.execute(sql, (CallableStatement cs) -> {
			cs.execute();
			UUID streamId = uuidFromCall(cs, 1);
			if ( streamId == null ) {
				return null;
			}
			return new DatumPK(streamId, sql.getTimestamp());
		});
	}

	private static @Nullable UUID uuidFromCall(CallableStatement call, int parameterIndex)
			throws SQLException {
		Object streamId = call.getObject(parameterIndex);
		return (streamId instanceof UUID uuid ? uuid
				: streamId != null ? UUID.fromString(streamId.toString()) : null);
	}

	@Override
	public @Nullable DatumPK store(net.solarnetwork.domain.datum.Datum datum) {
		if ( datum == null || datum.getObjectId() == null || datum.getSourceId() == null ) {
			return null;
		}
		var d = convertGeneralDatum(datum, Instant.now());
		if ( d == null ) {
			return null;
		}
		return persist(d);
	}

	@Override
	public @Nullable DatumPK store(StreamDatum datum) {
		DatumEntity entity = switch (datum) {
			case DatumEntity d -> d;
			default -> new DatumEntity(datum.getStreamId(), datum.getTimestamp(), Instant.now(),
					datum.getProperties());
		};
		StoreDatum sql = new StoreDatum(entity);
		return jdbcTemplate.execute(sql, cs -> {
			cs.execute();
			return entity.pk();
		});
	}

	@Override
	public @Nullable DatumPK store(GeneralNodeDatum datum) {
		return persist(datum);
	}

	@Override
	public @Nullable DatumPK store(GeneralLocationDatum datum) {
		return persist(datum);
	}

	@Override
	public @Nullable DatumEntity get(DatumPK id) {
		List<Datum> result = jdbcTemplate.query(new GetDatum(id), DatumEntityRowMapper.INSTANCE);
		return (!result.isEmpty() ? (DatumEntity) result.getFirst() : null);
	}

	@Override
	public Collection<DatumEntity> getAll(@Nullable List<SortDescriptor> sorts) {
		throw new UnsupportedOperationException();
	}

	@Override
	public void delete(DatumEntity entity) {
		throw new UnsupportedOperationException();
	}

	private static PreparedStatementCreator filterSql(DatumCriteria filter) {
		DatumReadingType readingType = filter.getReadingType();
		if ( readingType != null
				&& (filter.getAggregation() == null || filter.getAggregation() == Aggregation.None) ) {
			return switch (readingType) {
				case Difference, DifferenceWithin, NearestDifference, CalculatedAtDifference -> new SelectReadingDifference(
						filter);
				case CalculatedAt -> new SelectDatumCalculatedAt(filter);
			};
		}
		if ( (filter.getPartialAggregation() != null
				&& filter.getPartialAggregation() != Aggregation.None)
				|| filter.getAggregation() == Aggregation.Year ) {
			return new SelectDatumPartialAggregate(filter,
					filter.getPartialAggregation() != null
							&& filter.getPartialAggregation() != Aggregation.None
									? filter.getPartialAggregation()
									: Aggregation.Month);
		} else if ( filter.getAggregation() == Aggregation.RunningTotal ) {
			return new SelectDatumRunningTotal(filter);
		}
		return new SelectDatum(filter);
	}

	@SuppressWarnings({ "unchecked", "rawtypes" })
	private static RowMapper<Datum> mapper(DatumCriteria filter) {
		if ( filter.hasDatumRollupCriteria() ) {
			return (RowMapper) readingMapper(filter.getAggregation());
		} else if ( filter.getReadingType() == DatumReadingType.CalculatedAt
				|| filter.hasDatumRollupCriteria() ) {
			return DatumEntityRowMapper.INSTANCE;
		} else if ( filter.hasIdMappings() && filter.getAggregation() != null
				&& filter.getAggregation() != Aggregation.None
				&& filter.getAggregation() != Aggregation.RunningTotal ) {
			return (RowMapper) new VirtualAggregateDatumEntityRowMapper(filter.getAggregation(),
					filter.getObjectKind() == ObjectDatumKind.Location ? ObjectDatumKind.Location
							: ObjectDatumKind.Node);
		} else if ( filter.getAggregation() != null && filter.getAggregation() != Aggregation.None ) {
			return (RowMapper) mapperForAggregate(filter.getAggregation(),
					filter.getReadingType() != null);
		} else if ( filter.getReadingType() != null ) {
			return (RowMapper) ReadingDatumEntityRowMapper.INSTANCE;
		}
		return DatumEntityRowMapper.INSTANCE;
	}

	/**
	 * Test if a filter's aggregates are computed from the datum when the query
	 * runs.
	 *
	 * <p>
	 * The minute levels finer than {@code FifteenMinute} always are. The
	 * {@code FifteenMinute}, {@code ThirtyMinute}, and {@code Hour} levels are
	 * read from stored aggregates, unless the filter asks to recalculate them.
	 * </p>
	 *
	 * @param filter
	 *        the filter
	 * @return {@code true} if the aggregates are computed from the datum
	 */
	private static boolean isAggregateComputed(DatumCriteria filter) {
		final Aggregation agg = filter.getAggregation();
		if ( agg == null || agg == Aggregation.None ) {
			return false;
		}
		if ( agg.compareLevel(Aggregation.FifteenMinute) < 0 ) {
			return true;
		}
		return ((agg == Aggregation.FifteenMinute || agg == Aggregation.ThirtyMinute
				|| agg == Aggregation.Hour) && filter instanceof MaterializedViewCriteria c
				&& c.isRecalculateAggregate());
	}

	private void validateFilter(DatumCriteria filter) {
		// restrict aggregates computed from the datum to a maximum length
		final int maxHours = getMaxMinuteAggregationHours();
		if ( maxHours > 0 && isAggregateComputed(filter) ) {
			if ( filter.hasDateOrLocalDateRange() ) {
				LocalDateTime s = (filter.hasLocalDateRange() ? filter.localStartDate()
						: filter.startDate().atOffset(ZoneOffset.UTC).toLocalDateTime());
				LocalDateTime e = (filter.hasLocalDateRange() ? filter.localEndDate()
						: filter.endDate().atOffset(ZoneOffset.UTC).toLocalDateTime());
				long hours = ChronoUnit.HOURS.between(s, e);
				if ( hours > maxHours ) {
					throw new IllegalArgumentException("Aggregation time span must be at most "
							+ maxHours + " hours when computed from the datum.");
				}
			}
		}
	}

	@Override
	public ObjectDatumStreamFilterResults<Datum, DatumPK> findFiltered(DatumCriteria filter,
			@Nullable List<SortDescriptor> sorts, @Nullable Long offset, @Nullable Integer max) {
		if ( filter == null ) {
			throw new IllegalArgumentException("The filter argument must be provided.");
		}
		validateFilter(filter);
		final PreparedStatementCreator sql = filterSql(filter);
		final RowMapper<Datum> mapper = mapper(filter);

		FilterResults<Datum, DatumPK> results = executeFilterQuery(jdbcTemplate, filter, sql, mapper);

		if ( mapper instanceof ObjectDatumStreamMetadataProvider p ) {
			// virtual streams use this
			return new ProviderObjectDatumStreamFilterResults<>(p, results.getResults(),
					results.getTotalResults(), results.getStartingOffset(),
					results.getReturnedResultCount());
		}

		Map<UUID, ObjectDatumStreamMetadata> metaMap;
		if ( filter.getStreamIds() != null && filter.getStreamIds().length == 1 ) {
			ObjectDatumStreamMetadata meta = findStreamMetadata(filter);
			if ( meta != null ) {
				metaMap = Map.of(meta.getStreamId(), meta);
			} else {
				metaMap = Map.of();
			}
		} else {
			ObjectStreamCriteria metaCriteria = DatumUtils.criteriaWithoutDates(filter);
			Iterable<ObjectDatumStreamMetadata> metas = findDatumStreamMetadata(metaCriteria);
			metaMap = stream(metas.spliterator(), false).collect(toMap(DatumStreamMetadata::getStreamId,
					identity(), (u, _) -> u, LinkedHashMap::new));
		}
		return new BasicObjectDatumStreamFilterResults<>(metaMap, results.getResults(),
				results.getTotalResults(), results.getStartingOffset(),
				results.getReturnedResultCount());
	}

	@Override
	public void findFilteredStream(DatumCriteria filter, StreamDatumFilteredResultsProcessor processor,
			@Nullable List<SortDescriptor> sortDescriptors, @Nullable Long offset, @Nullable Integer max)
			throws IOException {
		requireNonNullArgument(filter, "filter");
		requireNonNullArgument(processor, "processor");
		validateFilter(filter);
		final PreparedStatementCreator sql = filterSql(filter);
		final RowMapper<Datum> mapper = mapper(filter);

		if ( mapper instanceof ObjectDatumStreamMetadataProvider p ) {
			// virtual streams use this; the mapper provides metadata for the rows it has mapped, and
			// the processor needs the metadata first, so all rows must be mapped before starting
			final List<Datum> results = jdbcTemplate.query(sql, mapper);
			processor.start(null, null, null, singletonMap(METADATA_PROVIDER_ATTR, p));
			for ( Datum d : results ) {
				processor.handleResultItem(d);
			}
			return;
		}

		ObjectDatumStreamMetadataProvider metadataProvider = null;
		if ( filter.getStreamIds() != null && filter.getStreamIds().length == 1 ) {
			ObjectDatumStreamMetadata meta = findStreamMetadata(filter);
			if ( meta != null ) {
				metadataProvider = staticProvider(singleton(meta));
			}
		} else {
			ObjectStreamCriteria metaCriteria = DatumUtils.criteriaWithoutDates(filter);
			Iterable<ObjectDatumStreamMetadata> metas = findDatumStreamMetadata(metaCriteria);
			metadataProvider = staticProvider(metas);
		}
		if ( metadataProvider == null ) {
			throw new DataRetrievalFailureException(
					"No streams available that match the given criteria.");
		}
		final Map<String, ?> attributes = singletonMap(METADATA_PROVIDER_ATTR, metadataProvider);
		try {
			jdbcTemplate.execute(sql, (PreparedStatement ps) -> {
				try (ResultSet rs = ps.executeQuery()) {
					// start only now, so an error in the query can still be returned as an error
					processor.start(null, null, null, attributes); // TODO: support count total results/offset/max
					int row = 0;
					while ( rs.next() ) {
						Datum d = mapper.mapRow(rs, ++row);
						processor.handleResultItem(d);
					}
				} catch ( IOException e ) {
					throw new RuntimeException(e);
				}
				return null;
			});
		} catch ( RuntimeException e ) {
			if ( e.getCause() instanceof IOException ) {
				throw (IOException) e.getCause();
			}
			throw e;
		}
	}

	@Override
	public Iterable<DatumDateInterval> findAvailableInterval(ObjectStreamCriteria filter) {
		return jdbcTemplate.query(new SelectDatumAvailableTimeRange(filter),
				DatumDateIntervalRowMapper.INSTANCE);
	}

	@Override
	public @Nullable DatumRecordCounts countDatumRecords(ObjectStreamCriteria filter) {
		List<AuditDatum> result = jdbcTemplate.query(new SelectDatumRecordCounts(filter),
				AuditDatumAccumulativeEntityRowMapper.INSTANCE);
		return (result.isEmpty() ? null : result.getFirst());
	}

	@Override
	public long deleteFiltered(ObjectStreamCriteria filter) {
		return jdbcTemplate.query(new DeleteDatum(filter), rs -> {
			if ( rs.next() ) {
				return rs.getLong(1);
			}
			return 0L;
		});
	}

	@Override
	public Set<ObjectDatumId> deleteForIds(Long userId, @Nullable Set<ObjectDatumId> ids) {
		if ( ids == null || ids.isEmpty() ) {
			return Set.of();
		}

		List<ObjectDatumId> fullySpecedIds = ids.stream().filter(ObjectDatumId::isFullySpecified)
				.toList();

		if ( fullySpecedIds.isEmpty() ) {
			return Set.of();
		}

		Set<ObjectDatumId> result = new LinkedHashSet<>(fullySpecedIds.size());

		// track stale rows, so the aggregates and audits of the deleted datum are computed again
		var sql = new DeleteDatumById(userId, fullySpecedIds, true);

		jdbcTemplate.execute(sql, (PreparedStatement ps) -> {
			for ( int i = 0, len = sql.getBatchSize(); i < len; i++ ) {
				sql.setValues(ps, i);
				if ( ps.execute() ) {
					try (var rs = ps.getResultSet()) {
						int row = 0;
						while ( rs.next() ) {
							result.add(ObjectDatumIdRowMapper.INSTANCE.mapRow(rs, ++row));
						}
					}
				}
			}
			return null;
		});

		return result;
	}

	@Override
	public @Nullable ObjectDatumStreamMetadata findStreamMetadata(ObjectMetadataCriteria filter) {
		List<ObjectDatumStreamMetadata> results = null;
		net.solarnetwork.domain.datum.ObjectDatumStreamMetadataId key = null;
		if ( filter.hasStreamCriteria() ) {
			if ( streamMetadataCache != null ) {
				ObjectDatumStreamMetadata meta = streamMetadataCache.get(filter.getStreamId());
				if ( meta != null ) {
					return meta;
				}
			}
			results = jdbcTemplate.query(new SelectStreamMetadata(filter),
					ObjectDatumStreamMetadataRowMapper.INSTANCE);
		} else if ( filter.hasObjectCriteria() && filter.hasSourceCriteria() ) {
			if ( streamObjectMetadataCache != null ) {
				key = new net.solarnetwork.domain.datum.ObjectDatumStreamMetadataId(filter.objectKind(),
						filter.objectId(), filter.sourceId());
				ObjectDatumStreamMetadata meta = streamObjectMetadataCache.get(key);
				if ( meta != null ) {
					return meta;
				}
			}
			ObjectStreamCriteria osc = switch (filter) {
				case ObjectStreamCriteria c -> c;
				case PaginationCriteria c -> new BasicDatumCriteria(c);
				default -> throw new IllegalStateException(
						"Unsupported filter type [%s]".formatted(filter.getClass()));
			};
			results = findDatumStreamMetadataInternal(osc);
		} else {
			throw new IllegalArgumentException(
					"Either a stream ID or kind/ID/source combination is required.");
		}
		ObjectDatumStreamMetadata meta = (results.isEmpty() ? null : results.getFirst());
		if ( meta != null ) {
			if ( streamMetadataCache != null && filter.hasStreamCriteria() ) {
				streamMetadataCache.put(filter.getStreamId(), meta);
			} else if ( streamObjectMetadataCache != null && key != null ) {
				streamObjectMetadataCache.put(key, meta);
			}
		}
		return meta;
	}

	@Override
	public Iterable<ObjectDatumStreamMetadata> findDatumStreamMetadata(ObjectStreamCriteria filter) {
		return findDatumStreamMetadataInternal(filter);
	}

	private static RowMapper<ObjectDatumStreamMetadata> metadataRowMapper(ObjectStreamCriteria filter,
			ObjectDatumKind kind) {
		if ( filter.hasLocationCriteria() ) {
			return (kind == ObjectDatumKind.Location
					? ObjectDatumStreamMetadataGeoRowMapper.LOCATION_INSTANCE
					: ObjectDatumStreamMetadataGeoRowMapper.NODE_INSTANCE);
		}
		return (kind == ObjectDatumKind.Location ? ObjectDatumStreamMetadataRowMapper.LOCATION_INSTANCE
				: ObjectDatumStreamMetadataRowMapper.NODE_INSTANCE);
	}

	private List<ObjectDatumStreamMetadata> findDatumStreamMetadataInternal(
			ObjectStreamCriteria filter) {
		ObjectDatumKind kind = filter.effectiveObjectKind();
		RowMapper<ObjectDatumStreamMetadata> mapper = metadataRowMapper(filter, kind);
		PreparedStatementCreator sql = new SelectObjectStreamMetadata(filter, kind);
		return jdbcTemplate.query(sql, mapper);
	}

	@Override
	public <M extends Unique<K>, K extends Comparable<K>> FilterResults<M, K> findFilteredDatumStreamMetadata(
			ObjectStreamCriteria filter, Function<ObjectDatumStreamMetadata, M> mapper) {
		requireNonNullArgument(filter, "filter");
		requireNonNullArgument(mapper, "mapper");
		final ObjectDatumKind kind = filter.effectiveObjectKind();
		final RowMapper<ObjectDatumStreamMetadata> metaMapper = metadataRowMapper(filter, kind);
		final PreparedStatementCreator sql = new SelectObjectStreamMetadata(filter, kind, null, true);
		return executeFilterQuery(jdbcTemplate, filter, sql,
				(rs, rowNum) -> mapper.apply(metaMapper.mapRow(rs, rowNum)));
	}

	@Override
	public Iterable<ObjectDatumStreamMetadataId> findDatumStreamMetadataIds(
			ObjectStreamCriteria filter) {
		ObjectDatumKind kind = filter.effectiveObjectKind();
		RowMapper<ObjectDatumStreamMetadataId> mapper = (kind == ObjectDatumKind.Location
				? ObjectDatumStreamMetadataIdRowMapper.LOCATION_INSTANCE
				: ObjectDatumStreamMetadataIdRowMapper.NODE_INSTANCE);
		PreparedStatementCreator sql = new SelectObjectStreamMetadata(filter, kind,
				MetadataSelectStyle.Minimum);
		return jdbcTemplate.query(sql, mapper);
	}

	@Override
	public void replaceJsonMeta(ObjectSourcePK id, @Nullable String json) {
		BasicDatumCriteria filter = new BasicDatumCriteria();
		filter.setSourceId(id.getSourceId());
		if ( id instanceof LocationSourcePK pk ) {
			filter.setObjectKind(ObjectDatumKind.Location);
			filter.setLocationId(pk.getLocationId());
		} else {
			filter.setObjectKind(ObjectDatumKind.Node);
			filter.setNodeId(((NodeSourcePK) id).getNodeId());
		}
		jdbcTemplate.update(new UpdateObjectStreamMetadataJson(filter, json));

	}

	@Override
	public @Nullable ObjectDatumStreamMetadataId updateIdAttributes(ObjectDatumKind kind, UUID streamId,
			@Nullable Long objectId, @Nullable String sourceId) {
		ObjectDatumStreamMetadata result = updateAttributes(kind, streamId, objectId, sourceId, null,
				null, null);
		return (result != null ? ObjectDatumStreamMetadataId.idForMetadata(result) : null);
	}

	@Override
	public @Nullable ObjectDatumStreamMetadata updateAttributes(ObjectDatumKind kind, UUID streamId,
			@Nullable Long objectId, @Nullable String sourceId,
			String @Nullable [] instantaneousProperties, String @Nullable [] accumulatingProperties,
			String @Nullable [] statusProperties) {
		UpdateObjectStreamMetadataAttributes sql = new UpdateObjectStreamMetadataAttributes(kind,
				streamId, objectId, sourceId, instantaneousProperties, accumulatingProperties,
				statusProperties);
		ObjectDatumStreamMetadata result = jdbcTemplate.execute(sql, (PreparedStatement ps) -> {
			RowMapper<ObjectDatumStreamMetadata> rowMapper;
			if ( kind == ObjectDatumKind.Location ) {
				rowMapper = ObjectDatumStreamMetadataRowMapper.LOCATION_INSTANCE;
			} else {
				rowMapper = ObjectDatumStreamMetadataRowMapper.NODE_INSTANCE;
			}

			if ( ps.execute() ) {
				try (ResultSet rs = ps.getResultSet()) {
					if ( rs.next() ) {
						return rowMapper.mapRow(rs, 1);
					}
				}
			}
			return null;
		});
		if ( result != null ) {
			// remove from cache
			final Cache<UUID, ObjectDatumStreamMetadata> cache = getStreamMetadataCache();
			if ( cache != null ) {
				cache.remove(streamId);
			}
		}
		return result;
	}

	@Override
	public int markDatumAggregatesStale(DatumStreamCriteria criteria) {
		return jdbcTemplate.update(new InsertStaleAggregateDatumSelect(criteria));

	}

	@Override
	public FilterResults<StaleAggregateDatum, StreamKindPK> findStaleAggregateDatum(
			DatumStreamCriteria filter) {
		final PreparedStatementCreator sql = new SelectStaleAggregateDatum(filter);
		return executeFilterQuery(jdbcTemplate, filter, sql,
				StaleAggregateDatumEntityRowMapper.INSTANCE);
	}

	private static RowMapper<ReadingDatum> readingMapper(@Nullable Aggregation agg) {
		if ( agg == null ) {
			agg = Aggregation.None;
		}
		return switch (agg) {
			case Hour -> ReadingDatumEntityRowMapper.HOUR_INSTANCE;
			case Day -> ReadingDatumEntityRowMapper.DAY_INSTANCE;
			case Month -> ReadingDatumEntityRowMapper.MONTH_INSTANCE;
			default -> ReadingDatumEntityRowMapper.INSTANCE;
		};
	}

	@Override
	public ObjectDatumStreamFilterResults<ReadingDatum, DatumPK> findDatumReadingFiltered(
			DatumCriteria filter) {
		if ( filter == null || filter.getReadingType() == null ) {
			throw new IllegalArgumentException("The filter reading type must be provided.");
		}
		final PreparedStatementCreator sql = filterSql(filter);
		final DatumReadingType readingType = filter.getReadingType();

		FilterResults<ReadingDatum, DatumPK> results;
		if ( readingType == DatumReadingType.CalculatedAt ) {
			// this returns Datum, not ReadingDatum... so adapt
			FilterResults<Datum, DatumPK> datumResults = executeFilterQuery(jdbcTemplate, filter, sql,
					DatumEntityRowMapper.INSTANCE);
			List<ReadingDatum> readingDatum = stream(datumResults.spliterator(), false)
					.map(e -> new ReadingDatumEntity(e.getStreamId(), e.getTimestamp(), Aggregation.None,
							null, e.getProperties(), new DatumPropertiesStatistics()))
					.collect(Collectors.toList());
			results = new BasicFilterResults<>(readingDatum, datumResults.getTotalResults(),
					datumResults.getStartingOffset(), datumResults.getReturnedResultCount());
		} else {
			results = executeFilterQuery(jdbcTemplate, filter, sql,
					readingMapper(filter.getAggregation()));
		}

		Map<UUID, ObjectDatumStreamMetadata> metaMap;
		if ( filter.getStreamIds() != null && filter.getStreamIds().length == 1 ) {
			ObjectDatumStreamMetadata meta = findStreamMetadata(filter);
			if ( meta != null ) {
				metaMap = Map.of(meta.getStreamId(), meta);
			} else {
				metaMap = Map.of();
			}
		} else {
			ObjectStreamCriteria metaCriteria = DatumUtils.criteriaWithoutDates(filter);
			Iterable<ObjectDatumStreamMetadata> metas = findDatumStreamMetadata(metaCriteria);
			metaMap = stream(metas.spliterator(), false).collect(toMap(DatumStreamMetadata::getStreamId,
					identity(), (u, _) -> u, LinkedHashMap::new));
		}
		return new BasicObjectDatumStreamFilterResults<>(metaMap, results.getResults(),
				results.getTotalResults(), results.getStartingOffset(),
				results.getReturnedResultCount());

	}

	@Override
	public ExportResult bulkExport(ExportCallback<GeneralNodeDatumFilterMatch> callback,
			ExportOptions options) {
		if ( options == null ) {
			throw new IllegalArgumentException("ExportOptions is required");
		}

		// filter
		DatumCriteria filter = options.getParameter(DatumEntityDao.EXPORT_PARAMETER_DATUM_CRITERIA);
		if ( filter == null ) {
			throw new IllegalArgumentException(
					format("DatumCriteria is required on export options parameter '%s'",
							DatumEntityDao.EXPORT_PARAMETER_DATUM_CRITERIA));
		}

		Aggregation agg = filter.getAggregation();
		if ( agg != null ) {
			if ( agg.getLevel() > 0 && agg.compareLevel(Aggregation.FiveMinute) < 0 ) {
				throw new IllegalArgumentException(
						"Must be FiveMinute aggregation or more. For finer granularity results, request without any aggregation.");
			} else if ( agg == Aggregation.RunningTotal && filter.getSourceId() == null ) {
				// source ID is required for RunningTotal currently
				throw new IllegalArgumentException(
						"A sourceId is required for RunningTotal aggregation.");
			}
		} else {
			agg = Aggregation.None;
		}

		/*- TODO
		// combining
		CombiningConfig combining = getCombiningFilterProperties(filter);
		if ( combining != null ) {
			sqlProps.put(PARAM_COMBINING, combining);
		}
		
		// get query name to execute
		String query = getQueryForFilter(filter);
		*/

		PreparedStatementCreator sql = filterSql(filter);
		RowMapper<? extends Datum> mapper = (agg != Aggregation.None
				? mapperForAggregate(agg, filter.getReadingType() != null)
				: DatumEntityRowMapper.INSTANCE);

		// attempt count first, if NOT mostRecent query and NOT a *Minute, *DayOfWeek, or *HourOfDay, or RunningTotal aggregate levels
		Long totalCount = null;
		if ( !filter.isMostRecent() && !filter.isWithoutTotalResultsCount()
				&& (agg.getLevel() < 1 || agg.compareTo(Aggregation.Hour) >= 0)
				&& agg != Aggregation.DayOfWeek && agg != Aggregation.SeasonalDayOfWeek
				&& agg != Aggregation.HourOfDay && agg != Aggregation.SeasonalHourOfDay
				&& agg != Aggregation.RunningTotal
				&& (sql instanceof CountPreparedStatementCreatorProvider c) ) {
			totalCount = executeCountQuery(jdbcTemplate, c.countPreparedStatementCreator());
		}

		callback.didBegin(totalCount);
		return jdbcTemplate.query(sql, new ExportResultSetExtractor(mapper, callback));
	}

	private class ExportResultSetExtractor implements ResultSetExtractor<ExportResult> {

		private final RowMapper<? extends Datum> mapper;
		private final ExportCallback<GeneralNodeDatumFilterMatch> callback;
		private long count;

		private ExportResultSetExtractor(RowMapper<? extends Datum> mapper,
				ExportCallback<GeneralNodeDatumFilterMatch> callback) {
			super();
			this.mapper = mapper;
			this.callback = callback;
			this.count = 0;
		}

		@Override
		public ExportResult extractData(ResultSet rs) throws SQLException, DataAccessException {
			final StreamIdStreamMetadataCriteria metaCriteria = new StreamIdStreamMetadataCriteria();
			while ( rs.next() ) {
				Datum d = mapper.mapRow(rs, (int) ++count);
				if ( d == null ) {
					continue;
				}
				metaCriteria.setStreamId(d.getStreamId());
				ObjectDatumStreamMetadata meta = findStreamMetadata(metaCriteria);
				if ( meta != null ) {
					ReportingGeneralNodeDatum gnd = DatumUtils.toGeneralNodeDatum(d, meta);
					if ( gnd != null ) {
						callback.handle(gnd);
					}
				}
			}
			return new BasicBulkExportResult(count);
		}

	}

	/**
	 * An {@link ObjectMetadataCriteria} for internal use where the stream ID is
	 * mutable.
	 */
	private static class StreamIdStreamMetadataCriteria implements ObjectMetadataCriteria {

		private final UUID[] streamIds = new UUID[1];

		/**
		 * Set the stream ID.
		 *
		 * @param streamId
		 *        the stream ID to set
		 */
		private void setStreamId(UUID streamId) {
			streamIds[0] = streamId;
		}

		@Override
		public @Nullable UUID getStreamId() {
			return streamIds[0];
		}

		@Override
		public UUID @Nullable [] getStreamIds() {
			return streamIds;
		}

		@Override
		public Long @Nullable [] getObjectIds() {
			return null;
		}

		@Override
		public @Nullable ObjectDatumKind getObjectKind() {
			return null;
		}

		@Override
		public @Nullable String getSourceId() {
			return null;
		}

		@Override
		public String @Nullable [] getSourceIds() {
			return null;
		}

		@Override
		public @Nullable Long getLocationId() {
			return null;
		}

		@Override
		public Long @Nullable [] getLocationIds() {
			return null;
		}

		@Override
		public @Nullable Location getLocation() {
			return null;
		}

		@Override
		public @Nullable Long getUserId() {
			return null;
		}

		@Override
		public Long @Nullable [] getUserIds() {
			return null;
		}

		@Override
		public @Nullable String getTokenId() {
			return null;
		}

		@Override
		public String @Nullable [] getTokenIds() {
			return null;
		}

		@Override
		public @Nullable List<SortDescriptor> getSorts() {
			return null;
		}

		@Override
		public @Nullable String getSearchFilter() {
			return null;
		}

		@Override
		public String @Nullable [] getPropertyNames() {
			return null;
		}

		@Override
		public String @Nullable [] getInstantaneousPropertyNames() {
			return null;
		}

		@Override
		public String @Nullable [] getAccumulatingPropertyNames() {
			return null;
		}

		@Override
		public String @Nullable [] getStatusPropertyNames() {
			return null;
		}

		@Override
		public @Nullable Boolean getIncludeStreamAliases() {
			return null;
		}

	}

	@Override
	public LoadingContext<GeneralNodeDatum> createBulkLoadingContext(LoadingOptions options,
			LoadingExceptionHandler<GeneralNodeDatum> exceptionHandler) {
		return new BulkLoadingContext(options, exceptionHandler);
	}

	private class BulkLoadingContext extends JdbcDatumBulkLoadingContextSupport<GeneralNodeDatum> {

		private final Timestamp start;
		private JdbcDatumBulkLoadingSupport support;
		private @Nullable CallableStatement streamStmt;

		private BulkLoadingContext(LoadingOptions options,
				LoadingExceptionHandler<GeneralNodeDatum> exceptionHandler) {
			super(bulkLoadTransactionManager, nonnull(bulkLoadDataSource, "bulkLoadDataSource"),
					bulkLoadJdbcCall, options, exceptionHandler);
			start = new Timestamp(System.currentTimeMillis());
			support = new JdbcDatumBulkLoadingSupport(Clock.systemUTC());
			support.setDatumStreamMetadataDao(JdbcDatumEntityDao.this);
			setCountTrackerProvider(StringLongMapping::new);
		}

		@Override
		protected PreparedStatement createJdbcStatement(Connection con) throws SQLException {
			CallableStatement call = (CallableStatement) super.createJdbcStatement(con);
			call.registerOutParameter(1, Types.OTHER);

			return call;
		}

		@Override
		protected boolean doLoadDatum(GeneralNodeDatum d, PreparedStatement stmt, long index)
				throws SQLException {
			final StreamDatum sd = support.datumStreamDatum(d, new GeneralDatum(d, d.getSamples()));
			if ( sd != null ) {
				return support.storeDatum(sd, d.getKind(), streamStmt(stmt.getConnection()),
						d.getPosted() != null ? Timestamp.from(d.getPosted()) : start);
			}
			return support.storeDatum(d, (CallableStatement) stmt, start);
		}

		private CallableStatement streamStmt(Connection con) throws SQLException {
			if ( streamStmt != null ) {
				return streamStmt;
			}
			streamStmt = con.prepareCall(bulkLoadStreamJdbcCall);
			return streamStmt;
		}

		@Override
		public void commit() {
			try {
				support.persistStreamStats(getConnection());
			} catch ( SQLException e ) {
				BulkLoadingDao.LoadingExceptionHandler<GeneralNodeDatum> handler = getExceptionHandler();
				String msg = "Error updating audit/stale datum records.";
				if ( handler != null ) {
					handler.handleLoadingException(new RuntimeException(msg, e), this);
				} else {
					log.error(msg, e);
				}
			}
			super.commit();
		}

		@Override
		public void close() {
			if ( streamStmt != null ) {
				try {
					if ( !streamStmt.isClosed() ) {
						streamStmt.close();
					}
				} catch ( SQLException e ) {
					log.warn("Error closing bulk loading statement", e);
				}
				streamStmt = null;
			}
			super.close();
		}

	}

	/**
	 * Get the stream metadata cache.
	 *
	 * @return the cache, or {@code null}
	 */
	public final @Nullable Cache<UUID, ObjectDatumStreamMetadata> getStreamMetadataCache() {
		return streamMetadataCache;
	}

	/**
	 * Set the stream metadata cache.
	 *
	 * @param streamMetadataCache
	 *        the cache to set
	 */
	public final void setStreamMetadataCache(
			@Nullable Cache<UUID, ObjectDatumStreamMetadata> streamMetadataCache) {
		this.streamMetadataCache = streamMetadataCache;
	}

	/**
	 * Get the bulk load transaction manager.
	 *
	 * @return the manager
	 */
	public final @Nullable PlatformTransactionManager getBulkLoadTransactionManager() {
		return bulkLoadTransactionManager;
	}

	/**
	 * Set the bulk load transaction manager.
	 *
	 * @param bulkLoadTransactionManager
	 *        the manager to set
	 */
	public final void setBulkLoadTransactionManager(
			@Nullable PlatformTransactionManager bulkLoadTransactionManager) {
		this.bulkLoadTransactionManager = bulkLoadTransactionManager;
	}

	/**
	 * Get the bulk load data source.
	 *
	 * @return the data source
	 */
	public final @Nullable DataSource getBulkLoadDataSource() {
		return bulkLoadDataSource;
	}

	/**
	 * Set the bulk load data source.
	 *
	 * @param bulkLoadDataSource
	 *        the data source to set
	 */
	public final void setBulkLoadDataSource(@Nullable DataSource bulkLoadDataSource) {
		this.bulkLoadDataSource = bulkLoadDataSource;
	}

	/**
	 * Get the bulk load JDBC call.
	 *
	 * @return the bulk load JDBC call; defaults to
	 *         {@link #DEFAULT_BULK_LOADING_JDBC_CALL}
	 */
	public final String getBulkLoadJdbcCall() {
		return bulkLoadJdbcCall;
	}

	/**
	 * Set the bulk load JDBC call.
	 *
	 * @param bulkLoadJdbcCall
	 *        the call to set; if {@code null} then
	 *        {@link #DEFAULT_BULK_LOADING_JDBC_CALL} will be used
	 */
	public final void setBulkLoadJdbcCall(String bulkLoadJdbcCall) {
		this.bulkLoadJdbcCall = (bulkLoadJdbcCall != null ? bulkLoadJdbcCall
				: DEFAULT_BULK_LOADING_JDBC_CALL);
	}

	/**
	 * Get the bulk load "mark stale" JDBC call.
	 *
	 * @return the call; defaults to
	 *         {@link #DEFAULT_BULK_LOADING_MARK_STALE_JDBC_CALL}
	 */
	public final String getBulkLoadMarkStaleJdbcCall() {
		return bulkLoadMarkStaleJdbcCall;
	}

	/**
	 * Set the bulk load "mark stale" JDBC call.
	 *
	 * @param bulkLoadMarkStaleJdbcCall
	 *        the call to set; if {@code null} then
	 *        {@link #DEFAULT_BULK_LOADING_MARK_STALE_JDBC_CALL} will be used
	 */
	public final void setBulkLoadMarkStaleJdbcCall(String bulkLoadMarkStaleJdbcCall) {
		this.bulkLoadMarkStaleJdbcCall = (bulkLoadMarkStaleJdbcCall != null ? bulkLoadMarkStaleJdbcCall
				: DEFAULT_BULK_LOADING_MARK_STALE_JDBC_CALL);
	}

	/**
	 * Get the bulk load "update audit counts" JDBC call.
	 *
	 * @return the call; defaults to {@link #DEFAULT_BULK_LOADING_AUDIT_CALL}
	 */
	public final String getBulkLoadAuditJdbcCall() {
		return bulkLoadAuditJdbcCall;
	}

	/**
	 * Set the bulk load "update audit counts" JDBC call.
	 *
	 * @param bulkLoadAuditJdbcCall
	 *        the call to set; if {@code null} then
	 *        {@link #DEFAULT_BULK_LOADING_AUDIT_CALL} will be used
	 */
	public final void setBulkLoadAuditJdbcCall(String bulkLoadAuditJdbcCall) {
		this.bulkLoadAuditJdbcCall = (bulkLoadAuditJdbcCall != null ? bulkLoadAuditJdbcCall
				: DEFAULT_BULK_LOADING_AUDIT_CALL);
		;
	}

	/**
	 * Get the maximum number of hours to allow in minute-level aggregation
	 * queries.
	 *
	 * @return the maximum hours; defaults to
	 *         {@link #DEFAULT_MAX_MINUTE_AGG_HOURS}
	 */
	public final int getMaxMinuteAggregationHours() {
		return maxMinuteAggregationHours;
	}

	/**
	 * Set the maximum number of hours to allow in minute-level aggregation
	 * queries.
	 *
	 * <p>
	 * This applies to the aggregates computed from the datum when the query
	 * runs: the minute levels finer than {@code FifteenMinute}, and the
	 * {@code FifteenMinute}, {@code ThirtyMinute}, and {@code Hour} levels when
	 * the criteria asks to recalculate them. Those levels are otherwise read
	 * from stored aggregates.
	 * </p>
	 *
	 * @param maxMinuteAggregationHours
	 *        the maximum hours to set; anything less than {@literal 1} means
	 *        there is no maximum
	 */
	public final void setMaxMinuteAggregationHours(int maxMinuteAggregationHours) {
		this.maxMinuteAggregationHours = maxMinuteAggregationHours;
	}

	/**
	 * Get the bulk loading stream JDBC call.
	 *
	 * @return the call; defaults to
	 *         {@link #DEFAULT_BULK_LOADING_STREAM_JDBC_CALL}
	 * @since 3.1
	 */
	public final String getBulkLoadStreamJdbcCall() {
		return bulkLoadStreamJdbcCall;
	}

	/**
	 * Set the bulk loading stream JDBC call.
	 *
	 * @param bulkLoadStreamJdbcCall
	 *        the call to set; if {@code null} then
	 *        {@link #DEFAULT_BULK_LOADING_STREAM_JDBC_CALL} will be used
	 * @since 3.1
	 */
	public final void setBulkLoadStreamJdbcCall(String bulkLoadStreamJdbcCall) {
		this.bulkLoadStreamJdbcCall = (bulkLoadStreamJdbcCall != null ? bulkLoadStreamJdbcCall
				: DEFAULT_BULK_LOADING_STREAM_JDBC_CALL);
	}

	/**
	 * Get the stream object metadata cache.
	 *
	 * @return the cache, or {@code null}
	 */
	public final @Nullable Cache<net.solarnetwork.domain.datum.ObjectDatumStreamMetadataId, ObjectDatumStreamMetadata> getStreamObjectMetadataCache() {
		return streamObjectMetadataCache;
	}

	/**
	 * Set the stream object metadata cache.
	 *
	 * @param streamObjectMetadataCache
	 *        the cache to set, or {@code null}
	 */
	public final void setStreamObjectMetadataCache(
			@Nullable Cache<net.solarnetwork.domain.datum.ObjectDatumStreamMetadataId, ObjectDatumStreamMetadata> streamObjectMetadataCache) {
		this.streamObjectMetadataCache = streamObjectMetadataCache;
	}

}
