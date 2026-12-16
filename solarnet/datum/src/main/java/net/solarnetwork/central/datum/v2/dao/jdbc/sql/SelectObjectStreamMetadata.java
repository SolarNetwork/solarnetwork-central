/* ==================================================================
 * SelectNodeStreamMetadata.java - 19/11/2020 3:21:24 pm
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

import static net.solarnetwork.central.datum.v2.dao.jdbc.sql.DatumSqlUtils.orderBySorts;
import static net.solarnetwork.util.ObjectUtils.requireNonNullArgument;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import org.jspecify.annotations.Nullable;
import org.springframework.jdbc.core.PreparedStatementCreator;
import org.springframework.jdbc.core.SqlProvider;
import net.solarnetwork.central.datum.v2.dao.ObjectStreamCriteria;
import net.solarnetwork.central.datum.v2.dao.jdbc.sql.DatumSqlUtils.MetadataSelectStyle;
import net.solarnetwork.dao.jdbc.CommonJdbcUtils;
import net.solarnetwork.dao.jdbc.CommonSqlUtils;
import net.solarnetwork.dao.jdbc.CountPreparedStatementCreatorProvider;
import net.solarnetwork.domain.datum.Aggregation;
import net.solarnetwork.domain.datum.ObjectDatumKind;
import net.solarnetwork.util.SearchFilter;

/**
 * Generate dynamic SQL for a "find stream metadata" query.
 *
 * <p>
 * Location metadata supports the sort keys {@code loc} or {@code location} (the
 * location ID), {@code source}, {@code stream}, {@code created}, and
 * {@code updated}. Unknown sort keys are ignored.
 * </p>
 *
 * <p>
 * When constructed as {@code paged}, the filter's {@code max} and
 * {@code offset} are applied, and when no sort key applies the results are
 * sorted by object ID then source ID. The
 * {@link #countPreparedStatementCreator()} method provides a query for the
 * total result count, whether or not {@code paged} is used.
 * </p>
 *
 * @author matt
 * @version 2.4
 * @since 3.8
 */
public final class SelectObjectStreamMetadata
		implements PreparedStatementCreator, SqlProvider, CountPreparedStatementCreatorProvider {

	private static final String SQL_AT_LOCATION_TIME_ZONE = "AT TIME ZONE COALESCE(l.time_zone, 'UTC')";

	/**
	 * The {@code location} sort key, an alias of
	 * {@link DatumSqlUtils#SORT_BY_LOCATION}.
	 *
	 * @since 2.4
	 */
	public static final String SORT_BY_LOCATION_ALIAS = "location";

	/**
	 * The {@code updated} sort key.
	 *
	 * @since 2.4
	 */
	public static final String SORT_BY_UPDATED = "updated";

	/** The alias of the metadata table joined to a full-text search query. */
	private static final String FTS_META_ALIAS = "sm";

	/**
	 * The location metadata sort key mapping.
	 *
	 * <p>
	 * The {@code created} and {@code updated} columns are qualified by the
	 * {@code s} metadata table alias, as they are not in the select list.
	 * </p>
	 */
	private static final Map<String, String> LOCATION_METADATA_SORT_KEY_MAPPING = locationMetadataSortKeyMapping(
			"s");

	/**
	 * The location metadata sort key mapping for a full-text search query,
	 * where the {@code created} and {@code updated} columns come from a joined
	 * metadata table.
	 */
	private static final Map<String, String> LOCATION_METADATA_FTS_SORT_KEY_MAPPING = locationMetadataSortKeyMapping(
			FTS_META_ALIAS);

	private static Map<String, String> locationMetadataSortKeyMapping(String metaAlias) {
		Map<String, String> map = new LinkedHashMap<>(8);
		map.putAll(DatumSqlUtils.LOCATION_STREAM_METADATA_SORT_KEY_MAPPING);
		map.put(SORT_BY_LOCATION_ALIAS, "loc_id");
		map.put(DatumSqlUtils.SORT_BY_CREATED, metaAlias + ".created");
		map.put(SORT_BY_UPDATED, metaAlias + ".updated");
		return Collections.unmodifiableMap(map);
	}

	private final ObjectStreamCriteria filter;
	private final ObjectDatumKind kind;
	private final @Nullable SearchFilter searchFilter;
	private final MetadataSelectStyle style;
	private final boolean paged;

	/**
	 * Constructor.
	 *
	 * <p>
	 * The {@code filter.getObjectKind()} value will be used if available,
	 * otherwise the {@code Node} kind will be used.
	 * </p>
	 *
	 * @param filter
	 *        the filter
	 * @throws IllegalArgumentException
	 *         if {@code filter} is {@code null}
	 */
	@SuppressWarnings("NullAway")
	public SelectObjectStreamMetadata(ObjectStreamCriteria filter) {
		this(requireNonNullArgument(filter, "filter"),
				filter.getObjectKind() != null ? filter.getObjectKind() : ObjectDatumKind.Node);
	}

	/**
	 * Constructor.
	 *
	 * @param filter
	 *        the filter
	 * @param kind
	 *        the datum kind
	 * @throws IllegalArgumentException
	 *         if {@code filter} or {@code kind} are {@code null}
	 */
	public SelectObjectStreamMetadata(ObjectStreamCriteria filter, ObjectDatumKind kind) {
		this(filter, kind, null);
	}

	/**
	 * Constructor.
	 *
	 * @param filter
	 *        the filter
	 * @param kind
	 *        the datum kind
	 * @param style
	 *        the select style; if not provided then {@code WithGeography} will
	 *        be used for location criteria, {@code Full} otherwise
	 * @throws IllegalArgumentException
	 *         if {@code filter} or {@code kind} are {@code null}
	 */
	public SelectObjectStreamMetadata(ObjectStreamCriteria filter, ObjectDatumKind kind,
			@Nullable MetadataSelectStyle style) {
		this(filter, kind, style, false);
	}

	/**
	 * Constructor.
	 *
	 * @param filter
	 *        the filter
	 * @param kind
	 *        the datum kind
	 * @param style
	 *        the select style; if not provided then {@code WithGeography} will
	 *        be used for location criteria, {@code Full} otherwise
	 * @param paged
	 *        {@code true} to apply the filter's {@code max} and {@code offset},
	 *        and sort by object ID then source ID when no sort key applies
	 * @throws IllegalArgumentException
	 *         if {@code filter} or {@code kind} are {@code null}
	 * @since 2.4
	 */
	public SelectObjectStreamMetadata(ObjectStreamCriteria filter, ObjectDatumKind kind,
			@Nullable MetadataSelectStyle style, boolean paged) {
		super();
		this.filter = requireNonNullArgument(filter, "filter");
		this.kind = requireNonNullArgument(kind, "kind");
		this.style = (style != null ? style
				: filter.hasLocationCriteria() ? MetadataSelectStyle.WithGeography
						: MetadataSelectStyle.Full);
		this.searchFilter = filter.toSearchFilter();
		this.paged = paged;
	}

	private boolean withNameFts() {
		return (kind == ObjectDatumKind.Location && style == MetadataSelectStyle.WithGeography
				&& filter.hasLocationCriteria() && filter.location().getName() != null);
	}

	/**
	 * Generate the core query, without any ordering or pagination.
	 *
	 * @param withNameFts
	 *        {@code true} if the location name full-text search is used
	 * @param ftsMetaJoin
	 *        {@code true} to join the metadata table to a full-text search
	 *        query, to sort by its columns
	 * @param buf
	 *        the buffer to append the SQL to
	 */
	private void sqlCore(final boolean withNameFts, final boolean ftsMetaJoin, final StringBuilder buf) {
		int idx;
		if ( withNameFts ) {
			buf.append(ftsMetaJoin ? "SELECT s.* FROM (\n" : "SELECT * FROM (\n");
		}
		if ( kind == ObjectDatumKind.Location ) {
			idx = DatumSqlUtils.locationMetadataFilterSql(filter, style, filter, "solardatm.da_datm",
					Aggregation.None, null, SQL_AT_LOCATION_TIME_ZONE, buf);
		} else {
			idx = DatumSqlUtils.nodeMetadataFilterSql(filter, style, filter, "solardatm.da_datm",
					Aggregation.None, null, SQL_AT_LOCATION_TIME_ZONE, buf);
		}
		// only allowing searchFilter if some other criteria specified as well
		if ( idx > 0 && searchFilter != null ) {
			DatumSqlUtils.metadataSearchFilterSql(searchFilter, buf);
		}

		if ( withNameFts ) {
			// add metadata rows that FTS match on stream metadata (in addition to location metadata above)
			buf.append("\nUNION\n\n");
			var tmp = new StringBuilder();
			DatumSqlUtils.locationMetadataFilterSql(filter, style, filter, "solardatm.da_datm",
					Aggregation.None, null, SQL_AT_LOCATION_TIME_ZONE, tmp);
			buf.append(tmp.toString().replace("l.fts_default", "s.fts_default"));
			if ( searchFilter != null ) {
				DatumSqlUtils.metadataSearchFilterSql(searchFilter, buf);
			}
			buf.append(") s\n");
			if ( ftsMetaJoin ) {
				buf.append("INNER JOIN solardatm.da_loc_datm_meta ").append(FTS_META_ALIAS)
						.append(" ON ").append(FTS_META_ALIAS).append(".stream_id = s.stream_id\n");
			}
		}
	}

	@Override
	public String getSql() {
		final boolean withNameFts = withNameFts();

		StringBuilder order = new StringBuilder();
		int idx = orderBySorts(filter.getSorts(),
				kind == ObjectDatumKind.Location
						? (withNameFts ? LOCATION_METADATA_FTS_SORT_KEY_MAPPING
								: LOCATION_METADATA_SORT_KEY_MAPPING)
						: DatumSqlUtils.NODE_STREAM_METADATA_SORT_KEY_MAPPING,
				order);
		if ( idx < 1 && paged ) {
			// default to object then source order, so pages are stable
			order.setLength(0);
			order.append(kind == ObjectDatumKind.Location ? ", loc_id" : ", node_id");
			order.append(", source_id");
			idx = 2;
		}
		final boolean ftsMetaJoin = withNameFts && order.indexOf(" " + FTS_META_ALIAS + ".") >= 0;

		StringBuilder buf = new StringBuilder();
		sqlCore(withNameFts, ftsMetaJoin, buf);
		if ( idx > 0 ) {
			buf.append("ORDER BY ");
			buf.append(order.substring(idx));
		}
		if ( paged ) {
			CommonSqlUtils.limitOffset(filter, buf);
		}
		return buf.toString();
	}

	private int prepareCore(Connection con, PreparedStatement stmt) throws SQLException {
		final boolean withNameFts = withNameFts();

		int p = 0;
		// match DatumSqlUtils.joinStreamMetadataDateRangeSql(), which uses either local date
		if ( filter.hasLocalDate() ) {
			p = DatumSqlUtils.prepareLocalDateRangeFilter(filter, stmt, p);
		} else {
			p = DatumSqlUtils.prepareDateRangeFilter(filter, stmt, p);
		}
		p = DatumSqlUtils.prepareObjectMetadataFilter(filter, kind, con, stmt, p);
		if ( p > 0 && searchFilter != null ) {
			p = DatumSqlUtils.prepareMetadataSearchFilter(searchFilter, con, stmt, p);
		}

		if ( withNameFts ) {
			p = DatumSqlUtils.prepareObjectMetadataFilter(filter, kind, con, stmt, p);
			if ( searchFilter != null ) {
				p = DatumSqlUtils.prepareMetadataSearchFilter(searchFilter, con, stmt, p);
			}
		}

		return p;
	}

	@Override
	public PreparedStatement createPreparedStatement(Connection con) throws SQLException {
		PreparedStatement stmt = con.prepareStatement(getSql(), ResultSet.TYPE_FORWARD_ONLY,
				ResultSet.CONCUR_READ_ONLY, ResultSet.CLOSE_CURSORS_AT_COMMIT);
		int p = prepareCore(con, stmt);
		if ( paged ) {
			CommonJdbcUtils.prepareLimitOffset(filter, stmt, p);
		}
		return stmt;
	}

	/**
	 * Get a statement creator for the total result count of this query.
	 *
	 * @return the statement creator
	 * @since 2.4
	 */
	@Override
	public PreparedStatementCreator countPreparedStatementCreator() {
		return new CountPreparedStatementCreator();
	}

	private final class CountPreparedStatementCreator implements PreparedStatementCreator, SqlProvider {

		@Override
		public String getSql() {
			StringBuilder buf = new StringBuilder();
			sqlCore(withNameFts(), false, buf);
			return CommonSqlUtils.wrappedCountQuery(buf.toString());
		}

		@Override
		public PreparedStatement createPreparedStatement(Connection con) throws SQLException {
			PreparedStatement stmt = con.prepareStatement(getSql());
			prepareCore(con, stmt);
			return stmt;
		}

	}

}
