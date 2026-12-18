/* ==================================================================
 * SelectDatum.java - 19/11/2020 8:23:34 pm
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

package net.solarnetwork.central.datum.v2.dao.jdbc.sql;

import static java.lang.String.format;
import static java.time.ZoneOffset.UTC;
import static net.solarnetwork.central.datum.v2.dao.jdbc.sql.DatumSqlUtils.LOCATION_STREAM_METADATA_SORT_KEY_MAPPING;
import static net.solarnetwork.central.datum.v2.dao.jdbc.sql.DatumSqlUtils.NODE_STREAM_METADATA_SORT_KEY_MAPPING;
import static net.solarnetwork.central.datum.v2.dao.jdbc.sql.DatumSqlUtils.datumStreamSortMapping;
import static net.solarnetwork.central.datum.v2.dao.jdbc.sql.DatumSqlUtils.orderBySorts;
import static net.solarnetwork.central.datum.v2.dao.jdbc.sql.DatumSqlUtils.timeColumnName;
import static net.solarnetwork.domain.datum.ObjectDatumKind.Location;
import static net.solarnetwork.domain.datum.ObjectDatumKind.Node;
import static net.solarnetwork.util.ObjectUtils.requireNonNullArgument;
import static net.solarnetwork.util.StringUtils.nonEmptyString;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.jdbc.core.PreparedStatementCreator;
import org.springframework.jdbc.core.SqlProvider;
import net.solarnetwork.central.datum.domain.DatumRollupType;
import net.solarnetwork.central.datum.support.DatumUtils;
import net.solarnetwork.central.datum.v2.dao.CombiningConfig;
import net.solarnetwork.central.datum.v2.dao.DatumCriteria;
import net.solarnetwork.central.datum.v2.dao.DatumEntity;
import net.solarnetwork.central.datum.v2.dao.MaterializedViewCriteria;
import net.solarnetwork.dao.jdbc.CommonSqlUtils;
import net.solarnetwork.dao.jdbc.CountPreparedStatementCreatorProvider;
import net.solarnetwork.domain.SortDescriptor;
import net.solarnetwork.domain.datum.Aggregation;

/**
 * Select for {@link DatumEntity} instances via a {@link DatumCriteria} filter.
 *
 * <p>
 * When the criteria has a maximum result count and the rows of each stream are
 * ordered by time, the limit can be applied to each stream in a lateral join,
 * ordered by time alone, before the overall ordering and limit. TimescaleDB can
 * then stop reading each stream at the limit, however the statement is planned.
 * A plain join often does not: on a large database PostgreSQL was seen to read
 * every row of the stream in the date range, and all the stream metadata in
 * stream order, and sort them, both when it planned the statement with its
 * parameter values and when it used a generic plan. This per-stream limit is
 * used when it cannot read more rows than the plain join: when the criteria can
 * match only one stream, or when the results are sorted by time first (as a
 * plain join must then read every row of every stream in the date range before
 * sorting them). For criteria that can match many streams sorted by stream
 * first, a plain join can stop after the first stream, so the plain join is
 * kept.
 * </p>
 *
 * <p>
 * Minute-level aggregates are computed by one of two database functions that
 * return the same rows. {@link #SLOTS_STREAM_FUNCTION_NAME} is used when the
 * criteria can match only one stream, or when the date range is given as local
 * dates, and {@link #SLOTS_FUNCTION_NAME} otherwise. The first is plpgsql, so a
 * session plans its query once for later calls; the second is SQL inlined into
 * the statement, which plans its reads of the date range once for all streams,
 * and can stop once a page is full, but is planned again with every execution.
 * </p>
 *
 * <p>
 * The {@code FifteenMinute} aggregates are read from the stored 15 minute
 * aggregates, much as {@code Hour} aggregates are read from the stored hourly
 * aggregates. The {@code ThirtyMinute} aggregates combine the 15 minute
 * aggregates of each half hour: the rows of each stream are read in one ordered
 * scan and paired by half hour, and the pairs are sorted and limited before
 * they are combined, so the rows a page skips are read but not combined. An
 * absolute date range of half hours is bound already rounded up to the half
 * hour, so that chunks are excluded when the statement is planned. The most
 * recent half hour of each stream is paired from its two newest 15 minute
 * aggregates.
 * </p>
 *
 * <p>
 * When the criteria is a {@link MaterializedViewCriteria} that asks to
 * recalculate aggregates, the {@code FifteenMinute} and {@code ThirtyMinute}
 * aggregates are instead computed from the datum like the other minute-level
 * aggregates, and the {@code Hour} aggregates by {@link #HOUR_FUNCTION_NAME}
 * for each hour of the date range.
 * </p>
 *
 * @author matt
 * @version 1.12
 * @since 3.8
 */
public final class SelectDatum
		implements PreparedStatementCreator, SqlProvider, CountPreparedStatementCreatorProvider {

	/**
	 * The {@code fetchSize} property default value.
	 *
	 * @since 1.2
	 */
	public static final int DEFAULT_FETCH_SIZE = 1000;

	/**
	 * The database function that computes minute-level aggregates for many
	 * streams.
	 *
	 * @since 1.12
	 */
	public static final String SLOTS_FUNCTION_NAME = "solardatm.rollup_datm_for_time_span_slots";

	/**
	 * The database function that computes minute-level aggregates for one
	 * stream, or for a local date range.
	 *
	 * @since 1.12
	 */
	public static final String SLOTS_STREAM_FUNCTION_NAME = "solardatm.rollup_datm_for_time_span_slots_stream";

	/**
	 * The database function that computes an hourly aggregate from the datum.
	 *
	 * @since 1.12
	 */
	public static final String HOUR_FUNCTION_NAME = "solardatm.rollup_datm_for_time_span";

	/** The stored 15 minute aggregates. */
	private static final String AGG_15M_TABLE_NAME = "solardatm.agg_datm_15m";

	/** The seconds in a half hour. */
	private static final long HALF_HOUR_SECONDS = 1800L;

	/**
	 * The columns of the stored 15 minute aggregates paired into half hours.
	 */
	private static final String[] HALF_HOUR_PAIR_COLUMNS = new String[] { "data_i", "data_a", "data_s",
			"data_t", "stat_i", "read_a" };

	private final DatumCriteria filter;
	private final Aggregation aggregation;
	private final boolean recalculate;
	private final boolean aliased;
	private final String metaStreamIdColumnName;
	private final @Nullable CombiningConfig combine;
	private final @Nullable DatumRollupType rollup;
	private final int fetchSize;
	private final boolean contributors;
	private final StreamLimit streamLimit;

	/** The time order of a limit applied to each stream. */
	private enum StreamLimit {

		/** No per-stream limit. */
		None,

		/** Limit each stream, ordered by time ascending. */
		Ascending,

		/** Limit each stream, ordered by time descending. */
		Descending,

	}

	/**
	 * Constructor.
	 *
	 * @param filter
	 *        the search criteria
	 * @throws IllegalArgumentException
	 *         if {@code filter} is {@code null} or invalid
	 */
	public SelectDatum(DatumCriteria filter) {
		this(filter, DEFAULT_FETCH_SIZE);
	}

	/**
	 * Constructor.
	 *
	 * @param filter
	 *        the search criteria
	 * @param fetchSize
	 *        the row fetch size
	 * @throws IllegalArgumentException
	 *         if {@code filter} is {@code null} or invalid
	 * @since 1.2
	 */
	public SelectDatum(DatumCriteria filter, int fetchSize) {
		super();
		this.filter = requireNonNullArgument(filter, "filter");
		this.aggregation = (filter.getAggregation() != null ? filter.getAggregation()
				: Aggregation.None);
		if ( aggregation == Aggregation.Minute ) {
			throw new IllegalArgumentException(
					"The Minute aggregation is not supported; please query the data directly by omitting the aggregation criteria or using None.");
		} else if ( aggregation == Aggregation.RunningTotal ) {
			throw new IllegalArgumentException(
					"The RunningTotal aggregation is not supported; use the SelectDatumRunningTotal class.");
		}
		this.recalculate = isRecalculate(filter, aggregation);
		if ( filter.isMostRecent() && !isMostRecentSupported() ) {
			throw new IllegalArgumentException(
					format("The mostRecent flag cannot be used with aggregation %s%s.", aggregation,
							(recalculate ? " when recalculating aggregates" : "")));
		}
		if ( isDateOrLocalDateRangeRequired() && !filter.hasDateOrLocalDateRange() ) {
			throw new IllegalArgumentException(
					format("A date range must be specified for aggregation %s.", aggregation));
		}
		this.combine = CombiningConfig.configFromCriteria(filter);
		if ( this.combine != null && aggregation == Aggregation.None ) {
			// the combining SQL reads aggregate statistics, which raw datum do not have
			throw new IllegalArgumentException("Virtual combinations require an aggregation.");
		}

		// support the All rollup
		if ( filter.hasDatumRollupCriteria() ) {
			if ( this.combine != null ) {
				throw new IllegalArgumentException("Virtual combinations are not suported with rollup.");
			}
			if ( filter.getDatumRollupType() == DatumRollupType.All ) {
				this.rollup = filter.getDatumRollupType();
			} else {
				throw new IllegalArgumentException("Only the `All` DatumRollupType is supported.");
			}
		} else {
			this.rollup = null;
		}

		this.fetchSize = fetchSize;
		this.aliased = (filter.includeStreamAliases() && filter.getObjectKind() != Location);
		this.metaStreamIdColumnName = (aliased ? "s.orig_stream_id" : "s.stream_id");
		this.contributors = (combine != null && filter.getObjectKind() != Location);
		this.streamLimit = streamLimit(filter, aggregation, recalculate, combine, rollup);
	}

	/**
	 * Test if aggregates are to be computed from the datum rather than read
	 * from the stored aggregates.
	 *
	 * <p>
	 * Only the {@code FifteenMinute}, {@code ThirtyMinute}, and {@code Hour}
	 * aggregations can be either; the finer minute levels are always computed,
	 * and the coarser levels always read.
	 * </p>
	 *
	 * @param filter
	 *        the criteria
	 * @param aggregation
	 *        the aggregation
	 * @return {@code true} to compute the aggregates from the datum
	 */
	private static boolean isRecalculate(DatumCriteria filter, Aggregation aggregation) {
		return ((aggregation == Aggregation.FifteenMinute || aggregation == Aggregation.ThirtyMinute
				|| aggregation == Aggregation.Hour) && filter instanceof MaterializedViewCriteria c
				&& c.isRecalculateAggregate());
	}

	/**
	 * Test if the aggregation supports the most recent mode.
	 *
	 * @return {@code true} if the most recent mode is supported
	 */
	private boolean isMostRecentSupported() {
		return switch (aggregation) {
			case None, Day, Month -> true;
			case FifteenMinute, ThirtyMinute, Hour -> !recalculate;
			default -> false;
		};
	}

	/**
	 * Decide if, and in what time order, to apply the limit to each stream.
	 *
	 * <p>
	 * Each stream then provides at most offset + max rows, so the overall
	 * ordering, offset and limit return the same rows as a plain join only if
	 * the requested ordering, within one stream, is by time in one direction.
	 * Sort keys that map to stream metadata (stream, node, location, source)
	 * are constant within a stream, so they may come before the time key.
	 * </p>
	 *
	 * @param filter
	 *        the criteria
	 * @param aggregation
	 *        the aggregation
	 * @param recalculate
	 *        {@code true} if the aggregates are computed from the datum
	 * @param combine
	 *        the virtual stream combining configuration
	 * @param rollup
	 *        the rollup type
	 * @return the per-stream limit style, never {@code null}
	 */
	private static StreamLimit streamLimit(DatumCriteria filter, Aggregation aggregation,
			boolean recalculate, @Nullable CombiningConfig combine, @Nullable DatumRollupType rollup) {
		// the most recent query already limits each stream to one row; virtual streams are combined
		// from all the rows of their real streams, and a rollup reads every row
		if ( filter.isMostRecent() || combine != null || rollup != null ) {
			return StreamLimit.None;
		}
		// only the stored tables, joined directly to the stream metadata or, for the half hours,
		// read in time order and paired; the other aggregations query functions given the date
		// range, or GROUP BY the Week
		final boolean stored = switch (aggregation) {
			case None, Day, Month -> true;
			case FifteenMinute, ThirtyMinute, Hour -> !recalculate;
			default -> false;
		};
		if ( !stored ) {
			return StreamLimit.None;
		}
		final Integer max = filter.getMax();
		if ( max == null || max < 1 ) {
			return StreamLimit.None;
		}
		// find the time direction exactly as sqlOrderBy() renders the sorts
		final List<SortDescriptor> filterSorts = filter.getSorts();
		final List<SortDescriptor> sorts = (filterSorts != null ? filterSorts
				: DatumSqlUtils.SORTS_BY_STREAM_TIME);
		final boolean location = (filter.getLocationId() != null);
		final Map<String, String> sortMapping = datumStreamSortMapping(location ? Location : Node,
				aggregation);
		final Map<String, String> metaSortMapping = (location ? LOCATION_STREAM_METADATA_SORT_KEY_MAPPING
				: NODE_STREAM_METADATA_SORT_KEY_MAPPING);
		final String timeColumnName = timeColumnName(aggregation);
		boolean timeFirst = true;
		for ( SortDescriptor sort : sorts ) {
			final String sortKey = nonEmptyString(sort.getSortKey());
			if ( sortKey == null ) {
				continue;
			}
			final String sqlName = nonEmptyString(sortMapping.get(sortKey));
			if ( sqlName == null ) {
				// not included in the ORDER BY
				continue;
			}
			if ( timeColumnName.equals(sqlName) ) {
				// when sorted by time first, a plain join must read every row of every stream in
				// the date range before sorting, so the per-stream limit cannot read more; otherwise
				// a plain join can stop after the first stream, so limit each stream only if just
				// one can match
				if ( timeFirst || isSingleStream(filter) ) {
					return (sort.isDescending() ? StreamLimit.Descending : StreamLimit.Ascending);
				}
				return StreamLimit.None;
			}
			if ( !metaSortMapping.containsKey(sortKey) ) {
				// not known to be constant within a stream
				return StreamLimit.None;
			}
			timeFirst = false;
		}
		// no time ordering within a stream
		return StreamLimit.None;
	}

	/**
	 * Test if a criteria can match at most one stream.
	 *
	 * <p>
	 * This is true for one stream ID, or for one node or location ID with one
	 * source ID that is not a pattern, as the stream metadata (including the
	 * aliased views) has one stream per object and source ID.
	 * </p>
	 *
	 * @param filter
	 *        the criteria
	 * @return {@code true} if the metadata filter can match at most one stream
	 */
	private static boolean isSingleStream(DatumCriteria filter) {
		final UUID[] streamIds = filter.getStreamIds();
		if ( streamIds != null && streamIds.length == 1 ) {
			return true;
		}
		final Long[] objectIds = filter.getObjectIds();
		final String[] sourceIds = filter.getSourceIds();
		return (objectIds != null && objectIds.length == 1 && sourceIds != null && sourceIds.length == 1
				&& sourceIds[0] != null && !DatumUtils.WILDCARD_PATTERN_MATCHER.isPattern(sourceIds[0]));
	}

	/**
	 * Get the per-stream limit, which is the offset plus maximum result count.
	 *
	 * @return the limit
	 */
	private long streamLimitMax() {
		final Integer max = filter.getMax();
		final Long offset = filter.getOffset();
		long result = (max != null ? max : 0L);
		if ( offset != null && offset > 0 ) {
			result = (offset > Long.MAX_VALUE - result ? Long.MAX_VALUE : result + offset);
		}
		return result;
	}

	private boolean isDateOrLocalDateRangeRequired() {
		// the minute levels are computed from the datum, or read from the stored 15 minute
		// aggregates, over a date range, except the most recent 15 or 30 minute aggregate of each
		// stream; hours computed from the datum are computed for each hour of the date range
		return ((isMinuteAggregation() && !filter.isMostRecent()) || isComputedHour());
	}

	private boolean isMinuteAggregation() {
		return (aggregation != Aggregation.None && aggregation.compareLevel(Aggregation.Hour) < 0);
	}

	/**
	 * Test if the aggregation is computed from the datum by a slot function.
	 *
	 * @return {@code true} if a slot function computes the aggregates
	 */
	private boolean isSlotAggregation() {
		return (isMinuteAggregation()
				&& (aggregation.compareLevel(Aggregation.FifteenMinute) < 0 || recalculate));
	}

	/**
	 * Test if the aggregation combines the stored 15 minute aggregates into
	 * half hours.
	 *
	 * @return {@code true} if the stored 15 minute aggregates are combined
	 */
	private boolean isStoredHalfHour() {
		return (aggregation == Aggregation.ThirtyMinute && !recalculate);
	}

	/**
	 * Test if the aggregation computes hours from the datum.
	 *
	 * @return {@code true} if hours are computed from the datum
	 */
	private boolean isComputedHour() {
		return (aggregation == Aggregation.Hour && recalculate);
	}

	/**
	 * Test if the date range is given as local dates.
	 *
	 * <p>
	 * When the date range is required, or given to a function, the local dates
	 * are used only when both are given. Otherwise they are used when either
	 * is.
	 * </p>
	 *
	 * @return {@code true} if the local dates are used
	 */
	private boolean useLocalDates() {
		return ((isDateRangeFunction() || isDateOrLocalDateRangeRequired()) ? filter.hasLocalDateRange()
				: filter.hasLocalDate());
	}

	private boolean isMetadataTimeZoneRequired() {
		return (filter.hasLocalDate() || isDefaultLocalDateRange()
				|| filter.getAggregation() == Aggregation.Week);
	}

	private void sqlCte(StringBuilder buf) {
		buf.append("WITH ").append(combine != null ? "rs" : "s").append(" AS (\n");
		if ( filter.getObjectKind() == Location ) {
			DatumSqlUtils.locationMetadataFilterSql(filter,
					isMetadataTimeZoneRequired() ? DatumSqlUtils.MetadataSelectStyle.WithZone
							: DatumSqlUtils.MetadataSelectStyle.Minimum,
					combine, buf);
		} else {
			DatumSqlUtils.nodeMetadataFilterSql(filter,
					isMetadataTimeZoneRequired() ? DatumSqlUtils.MetadataSelectStyle.WithZone
							: DatumSqlUtils.MetadataSelectStyle.Minimum,
					combine, buf);
		}
		buf.append(")\n");
		if ( combine != null ) {
			buf.append(", s AS (\n");
			buf.append("	SELECT solardatm.virutal_stream_id(")
					.append(filter.getObjectKind() == Location ? "loc_id" : "node_id")
					.append(", source_id) AS vstream_id\n");
			buf.append("	, *\n");
			buf.append("	FROM rs\n");
			buf.append(")\n");
			buf.append(", vs AS (\n");
			buf.append("	SELECT DISTINCT ON (vstream_id) vstream_id, ")
					.append(filter.getObjectKind() == Location ? "loc_id" : "node_id")
					.append(", source_id\n");
			buf.append("	FROM s\n");
			buf.append(")\n");
		}
	}

	private void sqlSelect(StringBuilder buf) {
		if ( rollup != null ) {
			buf.append("""
					SELECT rlp.stream_id
						, MIN(rlp.ts) AS ts_start
						, MAX(rlp.ts) AS ts_end
						, (solardatm.rollup_agg_data(
								(rlp.data_i
								, rlp.data_a
								, rlp.data_s
								, rlp.data_t
								, rlp.stat_i
								, rlp.read_a)::solardatm.agg_data
							ORDER BY rlp.ts)).*
					FROM (
					""");
		}
		buf.append("SELECT ");
		if ( combine != null ) {
			buf.append("s.vstream_id AS stream_id,\n");
			buf.append("	s.obj_rank,\n");
			buf.append("	s.source_rank,\n");
			buf.append("	s.names_i,\n");
			buf.append("	s.names_a,\n");
			if ( contributors ) {
				buf.append("	s.rnode_id,\n");
				buf.append("	s.rsource_id,\n");
			}
		} else if ( aliased || isStoredHalfHour() ) {
			buf.append("s.stream_id,\n");
		} else {
			buf.append("datum.stream_id,\n");
		}
		if ( combine != null && isSlotAggregation() ) {
			buf.append("	ds.ts,\n");
			buf.append("	ds.data_i,\n");
			buf.append("	ds.data_a,\n");
			buf.append("	ds.data_s,\n");
			buf.append("	ds.data_t,\n");
			buf.append("	ds.stat_i,\n");
			buf.append("	ds.read_a\n");
			buf.append("FROM s\n");
			buf.append("INNER JOIN (\n");
			buf.append("	SELECT datum.stream_id,\n");
			buf.append("	datum.ts_start AS ts,\n");
			DatumSqlUtils.rollupAggDataSql(buf);
		} else if ( isStoredHalfHour() ) {
			buf.append("	datum.ts_start");
			if ( combine != null || rollup != null ) {
				buf.append(" AS ts");
			}
			buf.append(",\n");
			sqlHalfHourColumns(buf);
		} else {
			if ( aggregation == Aggregation.Week ) {
				buf.append(
						"	date_trunc('week', datum.ts_start AT TIME ZONE s.time_zone) AT TIME ZONE s.time_zone AS ts");
				if ( combine == null && rollup == null ) {
					buf.append("_start");
				}
				buf.append(",\n");
			} else if ( aggregation != Aggregation.None ) {
				buf.append("	datum.ts_start");
				if ( combine != null || rollup != null ) {
					buf.append(" AS ts");
				}
				buf.append(",\n");
			} else {
				buf.append("	datum.ts,\n");
				buf.append("	datum.received,\n");
			}
			if ( aggregation == Aggregation.Week ) {
				DatumSqlUtils.rollupAggDataSql(buf);
			} else {
				buf.append("	datum.data_i,\n");
				buf.append("	datum.data_a,\n");
				buf.append("	datum.data_s,\n");
				buf.append("	datum.data_t");
				if ( aggregation != Aggregation.None ) {
					buf.append(",\n	datum.stat_i,\n");
					if ( isSlotAggregation() ) {
						// reading data not available from the slot functions
						buf.append("	NULL::BIGINT[][] AS read_a\n");
					} else {
						buf.append("	datum.read_a");
					}
				}
				buf.append("\n");
			}
		}
	}

	private boolean isDateRangeInJoin() {
		return isDateRangeFunction() || filter.isMostRecent() || isStoredHalfHour();
	}

	/**
	 * Test if the aggregation queries a function given the date range as
	 * arguments, which uses the local dates only when both are given.
	 */
	private boolean isDateRangeFunction() {
		return switch (aggregation) {
			case FiveMinute, TenMinute, DayOfWeek, SeasonalDayOfWeek, DayOfYear, HourOfDay, SeasonalHourOfDay, HourOfYear, WeekOfYear -> true;

			case FifteenMinute, ThirtyMinute, Hour -> recalculate;

			default -> false;
		};
	}

	private boolean isDefaultLocalDateRange() {
		return !filter.hasDateOrLocalDateRange() && (filter.getAggregation() == Aggregation.DayOfWeek
				|| filter.getAggregation() == Aggregation.SeasonalDayOfWeek
				|| filter.getAggregation() == Aggregation.DayOfYear
				|| filter.getAggregation() == Aggregation.HourOfDay
				|| filter.getAggregation() == Aggregation.SeasonalHourOfDay
				|| filter.getAggregation() == Aggregation.HourOfYear
				|| filter.getAggregation() == Aggregation.WeekOfYear);
	}

	private String sqlTableName() {
		return switch (aggregation) {
			case FiveMinute, TenMinute -> sqlSlotsFunction();

			case FifteenMinute, ThirtyMinute -> (recalculate ? sqlSlotsFunction() : AGG_15M_TABLE_NAME);

			case Hour -> (recalculate ? sqlComputedHours() : "solardatm.agg_datm_hourly");

			case Day, Week -> "solardatm.agg_datm_daily";

			case Month -> "solardatm.agg_datm_monthly";

			case DayOfWeek -> String.format(filter.hasLocalDateRange() || isDefaultLocalDateRange()
					? "solardatm.find_agg_datm_dow(%s, ? AT TIME ZONE s.time_zone, ? AT TIME ZONE s.time_zone)"
					: "solardatm.find_agg_datm_dow(%s, ?, ?)", metaStreamIdColumnName);

			case SeasonalDayOfWeek -> String
					.format(filter.hasLocalDateRange() || isDefaultLocalDateRange()
							? "solardatm.find_agg_datm_dow_seasonal(%s, ? AT TIME ZONE s.time_zone, ? AT TIME ZONE s.time_zone)"
							: "solardatm.find_agg_datm_dow_seasonal(%s, ?, ?)", metaStreamIdColumnName);

			case DayOfYear -> String.format(filter.hasLocalDateRange() || isDefaultLocalDateRange()
					? "solardatm.find_agg_datm_doy(%s, ? AT TIME ZONE s.time_zone, ? AT TIME ZONE s.time_zone)"
					: "solardatm.find_agg_datm_doy(%s, ?, ?)", metaStreamIdColumnName);

			case HourOfDay -> String.format(filter.hasLocalDateRange() || isDefaultLocalDateRange()
					? "solardatm.find_agg_datm_hod(%s, ? AT TIME ZONE s.time_zone, ? AT TIME ZONE s.time_zone)"
					: "solardatm.find_agg_datm_hod(%s, ?, ?)", metaStreamIdColumnName);

			case SeasonalHourOfDay -> String
					.format(filter.hasLocalDateRange() || isDefaultLocalDateRange()
							? "solardatm.find_agg_datm_hod_seasonal(%s, ? AT TIME ZONE s.time_zone, ? AT TIME ZONE s.time_zone)"
							: "solardatm.find_agg_datm_hod_seasonal(%s, ?, ?)", metaStreamIdColumnName);

			case HourOfYear -> String.format(filter.hasLocalDateRange() || isDefaultLocalDateRange()
					? "solardatm.find_agg_datm_hoy(%s, ? AT TIME ZONE s.time_zone, ? AT TIME ZONE s.time_zone)"
					: "solardatm.find_agg_datm_hoy(%s, ?, ?)", metaStreamIdColumnName);

			case WeekOfYear -> String.format(filter.hasLocalDateRange() || isDefaultLocalDateRange()
					? "solardatm.find_agg_datm_woy(%s, ? AT TIME ZONE s.time_zone, ? AT TIME ZONE s.time_zone)"
					: "solardatm.find_agg_datm_woy(%s, ?, ?)", metaStreamIdColumnName);

			default -> "solardatm.da_datm";
		};
	}

	/**
	 * Get the database function that computes minute-level aggregates.
	 *
	 * <p>
	 * For one stream, the plpgsql function is faster, as the inlined SQL
	 * function's body is planned with every execution of the statement, which
	 * costs more than it saves for one stream. With a local date range, the
	 * inlined function's plan holds every chunk, as its range is computed for
	 * each stream.
	 * </p>
	 *
	 * @return the function name
	 */
	private String slotsFunctionName() {
		return (filter.hasLocalDateRange() || isSingleStream(filter) ? SLOTS_STREAM_FUNCTION_NAME
				: SLOTS_FUNCTION_NAME);
	}

	private String sqlSlotsFunction() {
		return String.format(filter.hasLocalDateRange()
				? "%s(%s, ? AT TIME ZONE s.time_zone, ? AT TIME ZONE s.time_zone, ?)"
				: "%s(%s, ?, ?, ?)", slotsFunctionName(), metaStreamIdColumnName);
	}

	/**
	 * Get a date range parameter placeholder.
	 *
	 * @return the placeholder, cast to an absolute date
	 */
	private String sqlDateParameter() {
		return (useLocalDates() ? "(? AT TIME ZONE s.time_zone)"
				: "CAST(? AS TIMESTAMP WITH TIME ZONE)");
	}

	/**
	 * Get the SQL that computes from the datum each hour of the date range.
	 *
	 * <p>
	 * The hours are those that start in the date range, as read from the stored
	 * hourly aggregates.
	 * </p>
	 *
	 * @return the SQL, for a lateral join to the stream metadata
	 */
	private String sqlComputedHours() {
		final String date = sqlDateParameter();
		return """
				LATERAL (
						SELECT r.*
						FROM generate_series(
							  time_bucket(INTERVAL '1 hour', %s - INTERVAL '1 microsecond') + INTERVAL '1 hour'
							, %s - INTERVAL '1 microsecond'
							, INTERVAL '1 hour') AS h(ts_start)
						CROSS JOIN LATERAL %s(%s, h.ts_start, h.ts_start + INTERVAL '1 hour') r
					)"""
				.formatted(date, date, HOUR_FUNCTION_NAME, metaStreamIdColumnName);
	}

	/**
	 * Append the date range of the stored 15 minute aggregates of the half
	 * hours that start in the date range.
	 *
	 * <p>
	 * A half hour starts in the date range when its first 15 minute aggregate
	 * starts at or after the start date rounded up to the half hour, and before
	 * the end date rounded up to the half hour; its second starts before then
	 * too.
	 * </p>
	 *
	 * <p>
	 * Absolute dates are bound already rounded, by
	 * {@link #prepareHalfHourDateRange(PreparedStatement, int)}, so the planner
	 * can exclude chunks with them when it plans the statement. Rounded in SQL,
	 * by {@code time_bucket()} over the date less a microsecond (a stable
	 * expression), they are not evaluated when the statement is planned: every
	 * chunk is planned and the chunks are excluded only when it starts, which
	 * costs several milliseconds of planning on a large database. Local dates
	 * are rounded in SQL, as each stream's time zone gives their absolute date.
	 * </p>
	 *
	 * @param buf
	 *        the buffer to append to
	 * @param indent
	 *        the indentation of each line
	 */
	private void sqlHalfHourDateRange(StringBuilder buf, String indent) {
		final boolean local = useLocalDates();
		if ( local ? filter.getLocalStartDate() != null : filter.getStartDate() != null ) {
			buf.append(indent).append("AND d.ts_start >= ");
			sqlHalfHourCeiling(buf, local);
			buf.append("\n");
		}
		if ( local ? filter.getLocalEndDate() != null : filter.getEndDate() != null ) {
			buf.append(indent).append("AND d.ts_start < ");
			sqlHalfHourCeiling(buf, local);
			buf.append("\n");
		}
	}

	private void sqlHalfHourCeiling(StringBuilder buf, boolean local) {
		if ( !local ) {
			// bound rounded up to the half hour, by prepareHalfHourDateRange()
			buf.append(sqlDateParameter());
			return;
		}
		buf.append("time_bucket(INTERVAL '30 minutes', ").append(sqlDateParameter())
				.append(" - INTERVAL '1 microsecond') + INTERVAL '30 minutes'");
	}

	/**
	 * Append the stored 15 minute aggregates of a stream paired into half
	 * hours.
	 *
	 * <p>
	 * The rows of the stream are read in one ordered scan. Each half hour is
	 * given by the first of its rows, with the row after it, so it has the
	 * columns of the half hour's first 15 minute aggregate when that row starts
	 * the half hour, and of its second when either row starts 15 minutes after
	 * the half hour. With a per-stream limit, the scan stops at twice the
	 * limit, as each half hour has at most two rows.
	 * </p>
	 *
	 * <p>
	 * For the most recent half hour, the scan reads the two newest rows of the
	 * stream, newest first, as they hold every row of the newest half hour.
	 * Only the newest pair is kept: an older half hour among those rows may
	 * lack its first row.
	 * </p>
	 *
	 * @param buf
	 *        the buffer to append to
	 * @param withStreamLimit
	 *        {@code true} to apply the per-stream limit
	 */
	private void sqlHalfHourPairs(StringBuilder buf, boolean withStreamLimit) {
		final boolean mostRecent = filter.isMostRecent();
		buf.append("		SELECT r.ts_start, r.ts, r.next_ts");
		for ( String col : HALF_HOUR_PAIR_COLUMNS ) {
			buf.append(", r.").append(col);
		}
		for ( String col : HALF_HOUR_PAIR_COLUMNS ) {
			buf.append(", r.next_").append(col);
		}
		buf.append("\n");
		buf.append("		FROM (\n");
		buf.append("			SELECT d.ts_start AS ts\n");
		buf.append("				, time_bucket(INTERVAL '30 minutes', d.ts_start) AS ts_start\n");
		buf.append("				, d.data_i, d.data_a, d.data_s, d.data_t, d.stat_i, d.read_a\n");
		buf.append(
				"				, lag(time_bucket(INTERVAL '30 minutes', d.ts_start)) OVER w AS prev_ts_start\n");
		buf.append("				, lead(d.ts_start) OVER w AS next_ts\n");
		for ( String col : HALF_HOUR_PAIR_COLUMNS ) {
			buf.append("				, lead(d.").append(col).append(") OVER w AS next_").append(col)
					.append("\n");
		}
		buf.append("			FROM (\n");
		buf.append("				SELECT d.*\n");
		buf.append("				FROM ").append(AGG_15M_TABLE_NAME).append(" d\n");
		buf.append("				WHERE d.stream_id = ").append(metaStreamIdColumnName).append("\n");
		sqlHalfHourDateRange(buf, "					");
		// order by time alone: TimescaleDB uses its ordered ChunkAppend only then
		buf.append("				ORDER BY d.ts_start");
		if ( mostRecent || (withStreamLimit && streamLimit == StreamLimit.Descending) ) {
			buf.append(" DESC");
		}
		buf.append("\n");
		if ( mostRecent ) {
			// the newest half hour has at most the two newest rows
			buf.append("				LIMIT 2\n");
		} else if ( withStreamLimit && streamLimit != StreamLimit.None ) {
			buf.append("				LIMIT ?\n");
		}
		buf.append("			) d\n");
		buf.append("			WINDOW w AS (ORDER BY d.ts_start)\n");
		buf.append("		) r\n");
		buf.append("		WHERE r.prev_ts_start IS DISTINCT FROM r.ts_start\n");
		if ( mostRecent ) {
			buf.append("		ORDER BY r.ts_start DESC\n");
			buf.append("		LIMIT 1\n");
		}
	}

	/**
	 * Append the joins that combine the 15 minute aggregates of each half hour,
	 * paired as {@code datum} by
	 * {@link #sqlHalfHourPairs(StringBuilder, boolean)}.
	 *
	 * <p>
	 * They are combined as the daily aggregates combine hourly ones: the
	 * instantaneous averages are weighted by count, accumulating differences
	 * are added, readings start from the first aggregate with a reading and end
	 * at the last, and the status of each property is the most frequent value,
	 * which for two different values is the one that sorts first.
	 * </p>
	 *
	 * @param buf
	 *        the buffer to append to
	 */
	private static void sqlHalfHourCombine(StringBuilder buf) {
		buf.append("CROSS JOIN LATERAL (\n");
		buf.append("	SELECT ");
		for ( int i = 0; i < HALF_HOUR_PAIR_COLUMNS.length; i++ ) {
			String col = HALF_HOUR_PAIR_COLUMNS[i];
			if ( i > 0 ) {
				buf.append("		, ");
			}
			buf.append("CASE WHEN datum.ts = datum.ts_start THEN datum.").append(col).append(" END AS ")
					.append(col).append("\n");
		}
		buf.append(") a\n");
		buf.append("CROSS JOIN LATERAL (\n");
		buf.append("	SELECT ");
		for ( int i = 0; i < HALF_HOUR_PAIR_COLUMNS.length; i++ ) {
			String col = HALF_HOUR_PAIR_COLUMNS[i];
			if ( i > 0 ) {
				buf.append("		, ");
			}
			buf.append("CASE WHEN datum.ts > datum.ts_start THEN datum.").append(col).append(
					" WHEN datum.next_ts = datum.ts_start + INTERVAL '15 minutes' THEN datum.next_")
					.append(col).append(" END AS ").append(col).append("\n");
		}
		buf.append(") b\n");
		// each lateral below refers to the row's time, so the planner does not cache their results
		// by the arrays they combine
		buf.append(
				"""
						CROSS JOIN LATERAL (
							SELECT vec_trim_scale(array_agg(
									COALESCE(x.ai * a.stat_i[x.idx][1] + x.bi * b.stat_i[x.idx][1]
										, x.ai * a.stat_i[x.idx][1], x.bi * b.stat_i[x.idx][1])
									/ COALESCE(a.stat_i[x.idx][1] + b.stat_i[x.idx][1], a.stat_i[x.idx][1], b.stat_i[x.idx][1])
									ORDER BY x.idx)) AS data_i
								, array_agg(ARRAY[
									  COALESCE(a.stat_i[x.idx][1] + b.stat_i[x.idx][1], a.stat_i[x.idx][1], b.stat_i[x.idx][1])
									, LEAST(b.stat_i[x.idx][2], a.stat_i[x.idx][2])
									, GREATEST(b.stat_i[x.idx][3], a.stat_i[x.idx][3])
									] ORDER BY x.idx) AS stat_i
							FROM unnest(a.data_i, b.data_i) WITH ORDINALITY AS x(ai, bi, idx)
							WHERE datum.ts_start IS NOT NULL
						) ci
						CROSS JOIN LATERAL (
							SELECT vec_trim_scale(array_agg(COALESCE(x.aa + x.ba, x.aa, x.ba) ORDER BY x.idx)) AS data_a
								, array_agg(ARRAY[
									  COALESCE(a.read_a[x.idx][1] + b.read_a[x.idx][1], a.read_a[x.idx][1], b.read_a[x.idx][1])
									, CASE WHEN x.aa IS NULL AND x.ba IS NOT NULL
										THEN COALESCE(b.read_a[x.idx][2], a.read_a[x.idx][2])
										ELSE COALESCE(a.read_a[x.idx][2], b.read_a[x.idx][2]) END
									, CASE WHEN x.ba IS NULL AND x.aa IS NOT NULL
										THEN COALESCE(a.read_a[x.idx][3], b.read_a[x.idx][3])
										ELSE COALESCE(b.read_a[x.idx][3], a.read_a[x.idx][3]) END
									] ORDER BY x.idx) AS read_a
							FROM unnest(a.data_a, b.data_a) WITH ORDINALITY AS x(aa, ba, idx)
							WHERE datum.ts_start IS NOT NULL
						) ca
						""");
	}

	/**
	 * Append the columns of the half hours combined by
	 * {@link #sqlHalfHourCombine(StringBuilder)}, after the time column.
	 *
	 * @param buf
	 *        the buffer to append to
	 */
	private static void sqlHalfHourColumns(StringBuilder buf) {
		buf.append("""
					ci.data_i,
					ca.data_a,
					CASE WHEN a.data_s IS NOT NULL OR b.data_s IS NOT NULL THEN (
						SELECT array_agg(LEAST(x.sa, x.sb) ORDER BY x.idx)
						FROM unnest(a.data_s, b.data_s) WITH ORDINALITY AS x(sa, sb, idx)
						) END AS data_s,
					CASE WHEN a.data_t IS NOT NULL OR b.data_t IS NOT NULL THEN (
						SELECT array_agg(DISTINCT t.val)
						FROM unnest(a.data_t || b.data_t) AS t(val)
						) END AS data_t,
					ci.stat_i,
					ca.read_a
				""");
	}

	private void sqlFrom(StringBuilder buf, boolean withStreamLimit) {
		buf.append("FROM s\n");
		if ( isStoredHalfHour() ) {
			buf.append("INNER JOIN LATERAL (\n");
			sqlHalfHourPairs(buf, withStreamLimit);
			buf.append("	) datum ON TRUE\n");
			sqlHalfHourCombine(buf);
		} else if ( filter.isMostRecent() ) {
			sqlFromLateral(buf, true, "1");
		} else if ( withStreamLimit && streamLimit != StreamLimit.None ) {
			sqlFromLateral(buf, streamLimit == StreamLimit.Descending, "?");
		} else {
			buf.append("INNER JOIN ").append(sqlTableName()).append(" datum ON datum.stream_id = ")
					.append(metaStreamIdColumnName).append("\n");
		}
	}

	private void sqlFromLateral(StringBuilder buf, boolean descending, String limit) {
		buf.append("INNER JOIN LATERAL (\n");
		buf.append("		SELECT datum.*\n");
		buf.append("		FROM ").append(sqlTableName()).append(" datum\n");
		buf.append("		WHERE datum.stream_id = ").append(metaStreamIdColumnName).append("\n");
		if ( filter.hasDateOrLocalDate() ) {
			addSqlWhere(buf, true);
		}
		// order by time alone: TimescaleDB uses its ordered ChunkAppend only then
		buf.append("		ORDER BY datum.").append(timeColumnName(aggregation));
		if ( descending ) {
			buf.append(" DESC");
		}
		buf.append("\n");
		buf.append("		LIMIT ").append(limit).append("\n");
		buf.append("	) datum ON datum.stream_id = ").append(metaStreamIdColumnName).append("\n");
	}

	private void sqlWhere(StringBuilder buf, boolean withStreamLimit) {
		if ( isDateRangeInJoin() || (withStreamLimit && streamLimit != StreamLimit.None) ) {
			return;
		}
		addSqlWhere(buf, false);
	}

	private void addSqlWhere(StringBuilder buf, boolean and) {
		StringBuilder where = new StringBuilder();
		int idx = useLocalDates()
				? DatumSqlUtils.whereLocalDateRange(filter, aggregation,
						DatumSqlUtils.SQL_AT_STREAM_METADATA_TIME_ZONE, where)
				: DatumSqlUtils.whereDateRange(filter, aggregation, where);
		if ( idx > 0 ) {
			if ( and ) {
				buf.append(where);
			} else {
				buf.append("WHERE").append(where.substring(4));
			}
		}
	}

	private void sqlOrderByJoins(StringBuilder buf) {
		if ( combine == null ) {
			return;
		}
		buf.append("INNER JOIN vs ON vs.vstream_id = datum.stream_id\n");
	}

	private void sqlOrderBy(StringBuilder buf) {
		StringBuilder order = new StringBuilder();
		int idx = orderBySorts(
				filter.getSorts() != null ? filter.getSorts() : DatumSqlUtils.SORTS_BY_STREAM_TIME,
				datumStreamSortMapping(filter.getLocationId() != null ? Location : Node, aggregation),
				order);
		if ( idx > 0 ) {
			buf.append("ORDER BY ").append(order.substring(idx));
		}
	}

	private void sqlCore(StringBuilder buf, boolean withContributors, boolean withStreamLimit) {
		sqlCte(buf);
		if ( combine != null ) {
			buf.append(", d AS (\n");
		}
		sqlSelect(buf);
		sqlFrom(buf, withStreamLimit);
		sqlWhere(buf, withStreamLimit);
		if ( aggregation == Aggregation.Week ) {
			buf.append("GROUP BY ");
			if ( combine != null ) {
				// each real stream must produce its own rows to be combined
				buf.append(
						"s.vstream_id, datum.stream_id, s.obj_rank, s.source_rank, s.names_i, s.names_a");
				if ( contributors ) {
					buf.append(", s.rnode_id, s.rsource_id");
				}
			} else if ( aliased ) {
				buf.append("s.stream_id");
			} else {
				buf.append("datum.stream_id");
			}
			buf.append(
					", date_trunc('week', datum.ts_start AT TIME ZONE s.time_zone) AT TIME ZONE s.time_zone\n");
		}
		if ( combine != null ) {
			if ( isSlotAggregation() ) {
				buf.append("	GROUP BY datum.stream_id, ts\n");
				buf.append(") AS ds ON ds.stream_id = ").append(metaStreamIdColumnName).append("\n");
			}
			buf.append(")\n");
			buf.append(VirtualDatumSqlUtils.combineCteSql(combine.getType())).append("\n");
			if ( withContributors ) {
				buf.append(VirtualDatumSqlUtils.combineContributorsCteSql()).append("\n");
			}
			buf.append("SELECT datum.*, vs.")
					.append(filter.getObjectKind() == Location ? "loc_id" : "node_id")
					.append(", vs.source_id");
			if ( withContributors ) {
				buf.append(VirtualDatumSqlUtils.COMBINE_CONTRIBUTORS_SELECT_SQL);
			}
			buf.append("\nFROM datum\n");
			if ( withContributors ) {
				buf.append(VirtualDatumSqlUtils.COMBINE_CONTRIBUTORS_JOIN_SQL);
			}
		}
	}

	@Override
	public String getSql() {
		StringBuilder buf = new StringBuilder();
		if ( isStoredHalfHour() && combine == null && rollup == null ) {
			sqlHalfHours(buf);
			return buf.toString();
		}
		sqlCore(buf, contributors, true);
		sqlOrderByJoins(buf);
		if ( rollup != null ) {
			if ( isStoredHalfHour() ) {
				// keep the half hours a subquery: the rollup expands into an aggregate for each of
				// its columns, which share one state only if their arguments are plain columns,
				// not the subqueries that combine the status and tag properties
				buf.append("OFFSET 0\n");
			}
			buf.append("""
					) rlp
					GROUP BY rlp.stream_id
					ORDER BY rlp.stream_id
					""");
		} else {
			sqlOrderBy(buf);
		}
		CommonSqlUtils.limitOffset(filter, buf);
		return buf.toString();
	}

	/**
	 * Generate the SQL that combines the stored 15 minute aggregates into half
	 * hours.
	 *
	 * <p>
	 * The pairs of each stream are sorted and limited before they are combined,
	 * so the rows a page skips are read but not combined.
	 * </p>
	 *
	 * @param buf
	 *        the buffer to append to
	 */
	private void sqlHalfHours(StringBuilder buf) {
		sqlCte(buf);
		buf.append("SELECT datum.stream_id,\n");
		buf.append("	datum.ts_start,\n");
		sqlHalfHourColumns(buf);
		buf.append("FROM (\n");
		buf.append("	SELECT s.*, p.*\n");
		buf.append("	FROM s\n");
		buf.append("	INNER JOIN LATERAL (\n");
		sqlHalfHourPairs(buf, true);
		buf.append("	) p ON TRUE\n");
		sqlOrderBy(buf);
		CommonSqlUtils.limitOffset(filter, buf);
		buf.append("\n) datum\n");
		sqlHalfHourCombine(buf);
		sqlOrderBy(buf);
	}

	private int prepareCore(Connection con, PreparedStatement stmt, int p) throws SQLException {
		p = DatumSqlUtils.prepareDatumMetadataFilter(filter, combine, con, stmt, p);
		if ( isDefaultLocalDateRange() ) {
			// currently this implies a DOW/HOD style query; default date range will be the past 2 years
			stmt.setObject(++p, LocalDate.now(UTC).minusYears(2).atStartOfDay(), Types.TIMESTAMP);
			stmt.setObject(++p, LocalDate.now(UTC).plusDays(1).atStartOfDay(), Types.TIMESTAMP);
		} else if ( useLocalDates() ) {
			p = DatumSqlUtils.prepareLocalDateRangeFilter(filter, stmt, p);
		} else if ( isStoredHalfHour() ) {
			p = prepareHalfHourDateRange(stmt, p);
		} else {
			p = DatumSqlUtils.prepareDateRangeFilter(filter, stmt, p);
		}
		if ( isSlotAggregation() ) {
			// add "secs" parameter
			stmt.setObject(++p, aggregation.getLevel());
		}
		return p;
	}

	/**
	 * Prepare the absolute date range of the half hours, with each date rounded
	 * up to the half hour.
	 *
	 * @param stmt
	 *        the JDBC statement
	 * @param p
	 *        the zero-based starting JDBC statement parameter offset
	 * @return the new JDBC statement parameter offset
	 * @throws SQLException
	 *         if any SQL error occurs
	 * @see #sqlHalfHourDateRange(StringBuilder, String)
	 */
	private int prepareHalfHourDateRange(PreparedStatement stmt, int p) throws SQLException {
		final Instant start = filter.getStartDate();
		if ( start != null ) {
			stmt.setTimestamp(++p, Timestamp.from(halfHourCeiling(start)));
		}
		final Instant end = filter.getEndDate();
		if ( end != null ) {
			stmt.setTimestamp(++p, Timestamp.from(halfHourCeiling(end)));
		}
		return p;
	}

	/**
	 * Round a date up to the half hour.
	 *
	 * <p>
	 * The half hours are UTC half hours, as {@code time_bucket()} gives them.
	 * </p>
	 *
	 * @param date
	 *        the date
	 * @return the first half hour at or after {@code date}
	 */
	private static Instant halfHourCeiling(Instant date) {
		final long secs = date.getEpochSecond();
		final long floor = Math.floorDiv(secs, HALF_HOUR_SECONDS) * HALF_HOUR_SECONDS;
		return (secs == floor && date.getNano() == 0 ? date
				: Instant.ofEpochSecond(floor + HALF_HOUR_SECONDS));
	}

	@Override
	public PreparedStatement createPreparedStatement(Connection con) throws SQLException {
		PreparedStatement stmt = con.prepareStatement(getSql(), ResultSet.TYPE_FORWARD_ONLY,
				ResultSet.CONCUR_READ_ONLY, ResultSet.CLOSE_CURSORS_AT_COMMIT);
		int p = prepareCore(con, stmt, 0);
		if ( streamLimit != StreamLimit.None ) {
			// the per-stream limit follows the date range, before the overall limit and offset
			long limit = streamLimitMax();
			if ( isStoredHalfHour() ) {
				// the limit is of 15 minute rows, and each half hour has at most two
				limit = (limit > Long.MAX_VALUE / 2 ? Long.MAX_VALUE : limit * 2);
			}
			stmt.setLong(++p, limit);
		}
		DatumSqlUtils.preparePaginationFilter(filter, con, stmt, p);
		if ( fetchSize > 0 ) {
			stmt.setFetchSize(fetchSize);
		}
		return stmt;
	}

	@Override
	public PreparedStatementCreator countPreparedStatementCreator() {
		return new CountPreparedStatementCreator();
	}

	private final class CountPreparedStatementCreator implements PreparedStatementCreator, SqlProvider {

		@Override
		public String getSql() {
			StringBuilder buf = new StringBuilder();
			if ( isSlotAggregation() && combine == null ) {
				// We use a specialized count query here because the actual query does a lot
				// of computation to produce minute-level aggregation. The
				// solardatm.count_datm_time_span_slots() function is designed to run faster.
				// It counts the slots of each real stream, so cannot be used when combining.
				sqlCte(buf);
				buf.append("SELECT SUM(datum.dcount) AS dcount\n");
				buf.append("FROM s\n");
				buf.append("INNER JOIN solardatm.count_datm_time_span_slots(%s"
						.formatted(metaStreamIdColumnName));
				if ( filter.hasLocalDateRange() ) {
					buf.append(", ? AT TIME ZONE s.time_zone, ? AT TIME ZONE s.time_zone");
				} else {
					buf.append(", ?, ?");
				}
				buf.append(", ?) datum(dcount) ON TRUE\n");
				return buf.toString();
			}
			if ( isStoredHalfHour() && combine == null && rollup == null && !filter.isMostRecent() ) {
				// count the half hours of each real stream from the primary key, without
				// combining their 15 minute aggregates; the most recent half hours, one a stream,
				// are counted by the wrapped count query below
				sqlCte(buf);
				buf.append("SELECT SUM(datum.dcount) AS dcount\n");
				buf.append("FROM s\n");
				buf.append("INNER JOIN LATERAL (\n");
				buf.append(
						"	SELECT COUNT(DISTINCT time_bucket(INTERVAL '30 minutes', d.ts_start)) AS dcount\n");
				buf.append("	FROM ").append(AGG_15M_TABLE_NAME).append(" d\n");
				buf.append("	WHERE d.stream_id = ").append(metaStreamIdColumnName).append("\n");
				sqlHalfHourDateRange(buf, "		");
				buf.append(") datum ON TRUE\n");
				return buf.toString();
			}

			// use normal wrapped count query, without any per-stream limit so every row is counted
			sqlCore(buf, false, false);
			sqlOrderByJoins(buf);
			if ( rollup != null ) {
				// the rollup has one row per stream
				buf.append(") rlp\nGROUP BY rlp.stream_id\n");
			}
			return DatumSqlUtils.wrappedCountQuery(buf.toString());
		}

		@Override
		public PreparedStatement createPreparedStatement(Connection con) throws SQLException {
			PreparedStatement stmt = con.prepareStatement(getSql());
			prepareCore(con, stmt, 0);
			return stmt;
		}

	}

}
