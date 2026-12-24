/* ==================================================================
 * DatumSqlUtils.java - 17/11/2020 12:19:21 pm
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
import static net.solarnetwork.central.datum.v2.dao.CombiningConfig.OBJECT_IDS_CONFIG;
import static net.solarnetwork.central.datum.v2.dao.CombiningConfig.SOURCE_IDS_CONFIG;
import static net.solarnetwork.util.ObjectUtils.nonnull;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.Array;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import net.solarnetwork.central.datum.support.DatumUtils;
import net.solarnetwork.central.datum.v2.dao.CombiningConfig;
import net.solarnetwork.central.datum.v2.dao.CombiningIdsConfig;
import net.solarnetwork.central.datum.v2.dao.DatumStreamCriteria;
import net.solarnetwork.central.datum.v2.dao.ObjectMetadataCriteria;
import net.solarnetwork.central.datum.v2.dao.ObjectStreamCriteria;
import net.solarnetwork.central.datum.v2.dao.StreamMetadataCriteria;
import net.solarnetwork.dao.DateRangeCriteria;
import net.solarnetwork.dao.LocalDateRangeCriteria;
import net.solarnetwork.dao.PaginationCriteria;
import net.solarnetwork.dao.StreamCriteria;
import net.solarnetwork.dao.jdbc.CommonJdbcUtils;
import net.solarnetwork.dao.jdbc.CommonSqlUtils;
import net.solarnetwork.domain.ByteOrdering;
import net.solarnetwork.domain.Location;
import net.solarnetwork.domain.SimpleSortDescriptor;
import net.solarnetwork.domain.SortDescriptor;
import net.solarnetwork.domain.datum.Aggregation;
import net.solarnetwork.domain.datum.ObjectDatumKind;
import net.solarnetwork.util.ByteUtils;
import net.solarnetwork.util.SearchFilter;
import net.solarnetwork.util.SearchFilter.LogicOperator;
import net.solarnetwork.util.SearchFilter.VisitorCallback;

/**
 * SQL utilities for datum.
 *
 * @author matt
 * @version 2.13
 * @since 3.8
 */
public final class DatumSqlUtils {

	private static final Logger log = LoggerFactory.getLogger(DatumSqlUtils.class);

	private DatumSqlUtils() {
		// don't construct me
	}

	/**
	 * Regex for a line starting with a {@literal --} SQL style comment
	 * character.
	 */
	public static final Pattern SQL_COMMENT = Pattern.compile("^\\s*--");

	/**
	 * A sort descriptor name for sorting by datum stream kind (node, location).
	 *
	 * @since 2.6
	 */
	public static final String SORT_BY_KIND = "kind";

	/**
	 * A sort descriptor name for sorting by time.
	 *
	 * @since 2.6
	 */
	public static final String SORT_BY_TIME = "time";

	/**
	 * A sort descriptor name for sorting by creation date, often an alias for
	 * {@link #SORT_BY_TIME}.
	 *
	 * @since 2.6
	 */
	public static final String SORT_BY_CREATED = "created";

	/**
	 * A sort descriptor name for sorting by node ID.
	 *
	 * @since 2.6
	 */
	public static final String SORT_BY_NODE = "node";

	/**
	 * A sort descriptor name for sorting by location ID.
	 *
	 * @since 2.6
	 */
	public static final String SORT_BY_LOCATION = "loc";

	/**
	 * A sort descriptor name for sorting by object ID (node, location, and so
	 * on).
	 *
	 * @since 2.6
	 */
	public static final String SORT_BY_OBJECT = "obj";

	/**
	 * A sort descriptor name for sorting by source ID.
	 *
	 * @since 2.6
	 */
	public static final String SORT_BY_SOURCE = "source";

	/**
	 * A sort descriptor name for sorting by datum stream ID.
	 *
	 * @since 2.6
	 */
	public static final String SORT_BY_STREAM = "stream";

	/**
	 * Standard sort descriptor list for sorting by stream, time.
	 *
	 * @since 2.9
	 */
	public static final List<SortDescriptor> SORTS_BY_STREAM_TIME = List
			.of(new SimpleSortDescriptor(SORT_BY_STREAM), new SimpleSortDescriptor(SORT_BY_TIME));

	/**
	 * A standard mapping of sort keys to SQL column names suitable for ordering
	 * by stream metadata.
	 *
	 * <p>
	 * This map contains the following entries:
	 * </p>
	 *
	 * <ol>
	 * <li>kind -&gt; agg_kind</li>
	 * <li>stream -&gt; stream_id</li>
	 * <li>time -&gt; ts_start</li>
	 * </ol>
	 *
	 * @see #orderBySorts(Iterable, Map, StringBuilder)
	 */
	public static final Map<String, String> STALE_AGGREGATE_SORT_KEY_MAPPING;

	static {
		Map<String, String> map = new LinkedHashMap<>(4);
		map.put(SORT_BY_KIND, "agg_kind");
		map.put(SORT_BY_STREAM, "stream_id");
		map.put(SORT_BY_TIME, "ts_start");
		STALE_AGGREGATE_SORT_KEY_MAPPING = Collections.unmodifiableMap(map);
	}

	/**
	 * A standard mapping of sort keys to SQL column names suitable for ordering
	 * by stream metadata.
	 *
	 * <p>
	 * This map contains the following entries:
	 * </p>
	 *
	 * <ol>
	 * <li>loc -&gt; obj_id</li>
	 * <li>node -&gt; obj_id</li>
	 * <li>obj -&gt; obj_id</li>
	 * <li>source -&gt; source_id</li>
	 * <li>stream -&gt; stream_id</li>
	 * </ol>
	 *
	 * @see #orderBySorts(Iterable, Map, StringBuilder)
	 */
	public static final Map<String, String> STREAM_METADATA_SORT_KEY_MAPPING;

	static {
		Map<String, String> map = new LinkedHashMap<>(4);
		map.put(SORT_BY_LOCATION, "obj_id");
		map.put(SORT_BY_NODE, "obj_id");
		map.put(SORT_BY_OBJECT, "obj_id");
		map.put(SORT_BY_SOURCE, "source_id");
		map.put(SORT_BY_STREAM, "stream_id");
		STREAM_METADATA_SORT_KEY_MAPPING = Collections.unmodifiableMap(map);
	}

	/**
	 * A standard mapping of sort keys to SQL column names suitable for ordering
	 * by datum stream metadata.
	 *
	 * <p>
	 * This map contains the following entries:
	 * </p>
	 *
	 * <ol>
	 * <li>node -&gt; node_id</li>
	 * <li>source -&gt; source_id</li>
	 * <li>stream -&gt; stream_id</li>
	 * </ol>
	 *
	 * @see #orderBySorts(Iterable, Map, StringBuilder)
	 */
	public static final Map<String, String> NODE_STREAM_METADATA_SORT_KEY_MAPPING;

	static {
		Map<String, String> map = new LinkedHashMap<>(4);
		map.put(SORT_BY_NODE, "node_id");
		map.put(SORT_BY_SOURCE, "source_id");
		map.put(SORT_BY_STREAM, "stream_id");
		NODE_STREAM_METADATA_SORT_KEY_MAPPING = Collections.unmodifiableMap(map);
	}

	/**
	 * A standard mapping of sort keys to SQL column names suitable for ordering
	 * by datum stream columns.
	 *
	 * <p>
	 * This map contains the entries from
	 * {@link #NODE_STREAM_METADATA_SORT_KEY_MAPPING} and following entries:
	 * </p>
	 *
	 * <ol>
	 * <li>created -&gt; ts</li>
	 * <li>time -&gt; ts</li>
	 * </ol>
	 *
	 * @see #orderBySorts(Iterable, Map, StringBuilder)
	 */
	public static final Map<String, String> NODE_STREAM_SORT_KEY_MAPPING;

	static {
		Map<String, String> map = new LinkedHashMap<>(5);
		map.putAll(NODE_STREAM_METADATA_SORT_KEY_MAPPING);
		map.put(SORT_BY_CREATED, "ts");
		map.put(SORT_BY_TIME, "ts");
		NODE_STREAM_SORT_KEY_MAPPING = Collections.unmodifiableMap(map);
	}

	/**
	 * A standard mapping of sort keys to SQL column names suitable for ordering
	 * by datum stream columns.
	 *
	 * <p>
	 * This map contains the entries from
	 * {@link #NODE_STREAM_METADATA_SORT_KEY_MAPPING} and following entries:
	 * </p>
	 *
	 * <ol>
	 * <li>created -&gt; ts_start</li>
	 * <li>time -&gt; ts_start</li>
	 * </ol>
	 *
	 * @see #orderBySorts(Iterable, Map, StringBuilder)
	 * @since 2.9
	 */
	public static final Map<String, String> NODE_AGGREGATE_STREAM_SORT_KEY_MAPPING;

	static {
		Map<String, String> map = new LinkedHashMap<>(5);
		map.putAll(NODE_STREAM_METADATA_SORT_KEY_MAPPING);
		map.put(SORT_BY_CREATED, "ts_start");
		map.put(SORT_BY_TIME, "ts_start");
		NODE_AGGREGATE_STREAM_SORT_KEY_MAPPING = Collections.unmodifiableMap(map);
	}

	/**
	 * A standard mapping of sort keys to SQL column names suitable for ordering
	 * by location datum stream metadata.
	 *
	 * <p>
	 * This map contains the following entries:
	 * </p>
	 *
	 * <ol>
	 * <li>node -&gt; node_id</li>
	 * <li>source -&gt; source_id</li>
	 * <li>stream -&gt; stream_id</li>
	 * </ol>
	 *
	 * @see #orderBySorts(Iterable, Map, StringBuilder)
	 */
	public static final Map<String, String> LOCATION_STREAM_METADATA_SORT_KEY_MAPPING;

	static {
		Map<String, String> map = new LinkedHashMap<>(4);
		map.put(SORT_BY_LOCATION, "loc_id");
		map.put(SORT_BY_SOURCE, "source_id");
		map.put(SORT_BY_STREAM, "stream_id");
		LOCATION_STREAM_METADATA_SORT_KEY_MAPPING = Collections.unmodifiableMap(map);
	}

	/**
	 * A standard mapping of sort keys to SQL column names suitable for ordering
	 * by location datum stream columns.
	 *
	 * <p>
	 * This map contains the entries from
	 * {@link #LOCATION_STREAM_METADATA_SORT_KEY_MAPPING} and following entries:
	 * </p>
	 *
	 * <ol>
	 * <li>created -&gt; ts</li>
	 * <li>time -&gt; ts</li>
	 * </ol>
	 *
	 * @see #orderBySorts(Iterable, Map, StringBuilder)
	 */
	public static final Map<String, String> LOCATION_STREAM_SORT_KEY_MAPPING;

	static {
		Map<String, String> map = new LinkedHashMap<>(5);
		map.putAll(LOCATION_STREAM_METADATA_SORT_KEY_MAPPING);
		map.put(SORT_BY_CREATED, "ts");
		map.put(SORT_BY_TIME, "ts");
		LOCATION_STREAM_SORT_KEY_MAPPING = Collections.unmodifiableMap(map);
	}

	/**
	 * A standard mapping of sort keys to SQL column names suitable for ordering
	 * by location aggregate datum stream columns.
	 *
	 * <p>
	 * This map contains the entries from
	 * {@link #LOCATION_STREAM_METADATA_SORT_KEY_MAPPING} and following entries:
	 * </p>
	 *
	 * <ol>
	 * <li>created -&gt; ts_start</li>
	 * <li>time -&gt; ts_start</li>
	 * </ol>
	 *
	 * @see #orderBySorts(Iterable, Map, StringBuilder)
	 * @since 2.9
	 */
	public static final Map<String, String> LOCATION_AGGREGATE_STREAM_SORT_KEY_MAPPING;

	static {
		Map<String, String> map = new LinkedHashMap<>(5);
		map.putAll(LOCATION_STREAM_METADATA_SORT_KEY_MAPPING);
		map.put(SORT_BY_CREATED, "ts_start");
		map.put(SORT_BY_TIME, "ts_start");
		LOCATION_AGGREGATE_STREAM_SORT_KEY_MAPPING = Collections.unmodifiableMap(map);
	}

	/**
	 * A standard mapping of sort keys to SQL column names suitable for ordering
	 * by datum stream metadata.
	 *
	 * <p>
	 * This map contains the following entries:
	 * </p>
	 *
	 * <ol>
	 * <li>created -&gt; aud_ts</li>
	 * <li>node -&gt; aud_node_id</li>
	 * <li>source -&gt; aud_source_id</li>
	 * <li>time -&gt; aud_ts</li>
	 * </ol>
	 *
	 * @see #orderBySorts(Iterable, Map, StringBuilder)
	 */
	public static final Map<String, String> AUDIT_DATUM_SORT_KEY_MAPPING;

	static {
		Map<String, String> map = new LinkedHashMap<>(4);
		map.put(SORT_BY_CREATED, "aud_ts");
		map.put(SORT_BY_NODE, "aud_node_id");
		map.put(SORT_BY_SOURCE, "aud_source_id");
		map.put(SORT_BY_TIME, "aud_ts");
		AUDIT_DATUM_SORT_KEY_MAPPING = Collections.unmodifiableMap(map);
	}

	/**
	 * Generate SQL {@literal ORDER BY} criteria for a set of
	 * {@link SortDescriptor}.
	 *
	 * <p>
	 * The buffer is populated with a pattern of {@literal , key} for each key.
	 * The leading comma and space characters are <b>not</b> stripped, but the
	 * returned value indicates the number of characters to trim from the
	 * results if needed.
	 * </p>
	 *
	 * @param sorts
	 *        the sorts
	 * @param sortKeyMapping
	 *        the mapping of sort keys to SQL sort names
	 * @param buf
	 *        the buffer to append the SQL to
	 * @return the number of leading "joining" characters added to {@code buf};
	 *         will either be {@literal 0} or {@literal 2}
	 */
	public static int orderBySorts(@Nullable Iterable<SortDescriptor> sorts,
			@Nullable Map<String, String> sortKeyMapping, StringBuilder buf) {
		return CommonSqlUtils.orderBySorts(sorts, sortKeyMapping, buf);
	}

	private static final String[] DEFAULT_METADATA_SORT_KEYS = new String[] { "loc", "node", "source" };

	/**
	 * Test if a default stream metadata sort key is present in a list of sort
	 * descriptors.
	 *
	 * <p>
	 * The default list of metadata sort keys used is:
	 * </p>
	 *
	 * <ol>
	 * <li>loc</li>
	 * <li>node</li>
	 * <li>source</li>
	 * </ol>
	 *
	 * @param sorts
	 *        the sort descriptors to search for metadata keys in
	 * @return {@literal true} if some sort descriptor in {@code sorts} is also
	 *         in the default list of list of metadata sort keys
	 */
	public static boolean hasMetadataSortKey(@Nullable Iterable<SortDescriptor> sorts) {
		return hasMetadataSortKey(sorts, DEFAULT_METADATA_SORT_KEYS);
	}

	/**
	 * Test if a stream metadata sort key is present in a list of sort
	 * descriptors.
	 *
	 * <p>
	 * This method can be useful for sorting datum stream result sets, to know
	 * if stream metadata must be available to sort by. For example a SQL query
	 * might need to include a {@literal JOIN} clause to a stream metadata table
	 * if a metadata sort key is requested.
	 * </p>
	 *
	 * @param sorts
	 *        the sort descriptors to search for metadata keys in
	 * @param orderedMetaSortKeys
	 *        a sorted list of metadata keys that represent all possible
	 *        metadata sort keys
	 * @return {@literal true} if some sort descriptor in {@code sorts} is also
	 *         in {@code orderedMetaSortKeys}
	 */
	public static boolean hasMetadataSortKey(@Nullable Iterable<SortDescriptor> sorts,
			String[] orderedMetaSortKeys) {
		if ( sorts == null ) {
			return false;
		}
		for ( SortDescriptor s : sorts ) {
			if ( Arrays.binarySearch(orderedMetaSortKeys, s.getSortKey()) >= 0 ) {
				return true;
			}
		}
		return false;
	}

	/**
	 * Get a sort mapping for a datum stream.
	 *
	 * <p>
	 * This will return one of:
	 * </p>
	 *
	 * <ul>
	 * <li>{@link #NODE_STREAM_SORT_KEY_MAPPING}</li>
	 * <li>{@link #NODE_AGGREGATE_STREAM_SORT_KEY_MAPPING}</li>
	 * <li>{@link #LOCATION_STREAM_SORT_KEY_MAPPING}</li>
	 * <li>{@link #LOCATION_AGGREGATE_STREAM_SORT_KEY_MAPPING}</li>
	 * </ul>
	 *
	 * @param kind
	 *        the kind of stream
	 * @param aggregation
	 *        the aggregation type
	 * @return the appropriate sort mapping
	 * @since 2.9
	 */
	public static Map<String, String> datumStreamSortMapping(@Nullable ObjectDatumKind kind,
			@Nullable Aggregation aggregation) {
		final boolean nonAgg = (aggregation == null || aggregation == Aggregation.None
				|| aggregation == Aggregation.RunningTotal);
		if ( kind == ObjectDatumKind.Location ) {
			return (nonAgg ? LOCATION_STREAM_SORT_KEY_MAPPING
					: LOCATION_AGGREGATE_STREAM_SORT_KEY_MAPPING);
		}
		return (nonAgg ? NODE_STREAM_SORT_KEY_MAPPING : NODE_AGGREGATE_STREAM_SORT_KEY_MAPPING);
	}

	/**
	 * Generate SQL {@literal WHERE} criteria for matching a set of source IDs,
	 * any of which can be a wildcard pattern.
	 *
	 * <p>
	 * The buffer is populated with a pattern of {@literal \tAND c = ?\n}, or
	 * {@literal \tAND c ~ ...\n} if any source ID is a pattern. Source IDs are
	 * matched as security policies match them, so letter case matters.
	 * </p>
	 *
	 * @param sourceIds
	 *        the source IDs or source ID patterns to match any of, to be
	 *        prepared as an optimized array parameter
	 * @param colName
	 *        the SQL column name
	 * @param buf
	 *        the buffer to append the SQL to
	 * @return the number of JDBC query parameters generated
	 * @see CommonJdbcUtils#prepareOptimizedArrayParameter(Connection,
	 *      PreparedStatement, int, String[])
	 * @since 2.13
	 */
	public static int whereOptimizedSourceIdsMatch(String @Nullable [] sourceIds, String colName,
			StringBuilder buf) {
		if ( sourceIds == null
				|| Arrays.stream(sourceIds).noneMatch(DatumUtils.WILDCARD_PATTERN_MATCHER::isPattern) ) {
			return CommonSqlUtils.whereOptimizedArrayContains(sourceIds, colName, buf);
		}
		buf.append("\tAND ").append(colName).append(" ~ ");
		if ( sourceIds.length > 1 ) {
			buf.append("ANY(solarcommon.ant_patterns_to_regexps(?))");
		} else {
			buf.append("solarcommon.ant_pattern_to_regexp(?)");
		}
		buf.append("\n");
		return 1;
	}

	/**
	 * Generate SQL {@literal WHERE} criteria to find stream metadata.
	 *
	 * <p>
	 * The buffer is populated with a pattern of {@literal \tAND c = ?\n} for
	 * each clause. The leading tab and {@literal AND} and space characters are
	 * <b>not</b> stripped.
	 * </p>
	 *
	 * @param filter
	 *        the search criteria
	 * @param buf
	 *        the buffer to append the SQL to
	 * @return the number of JDBC query parameters generated
	 */
	public static int whereStreamMetadata(StreamMetadataCriteria filter, StringBuilder buf) {
		int paramCount = 0;
		if ( filter.getStreamIds() != null ) {
			buf.append("\tAND s.stream_id = ");
			if ( filter.getStreamIds().length > 1 ) {
				buf.append("ANY(?)");
			} else {
				buf.append("?");

			}
			buf.append("\n");
			paramCount += 1;
		}
		if ( filter.getSourceIds() != null ) {
			buf.append("\tAND s.source_id ");

			boolean havePattern = false;
			for ( String sourceId : filter.getSourceIds() ) {
				if ( DatumUtils.WILDCARD_PATTERN_MATCHER.isPattern(sourceId) ) {
					havePattern = true;
					break;
				}
			}

			if ( havePattern ) {
				buf.append("~* ");
			} else {
				buf.append("= ");
			}

			if ( filter.getSourceIds().length > 1 ) {
				buf.append("ANY(");
				if ( havePattern ) {
					buf.append("ARRAY(SELECT solarcommon.ant_pattern_to_regexp(unnest(?)))");
				} else {
					buf.append("?");
				}
				buf.append(")");
			} else {
				if ( havePattern ) {
					buf.append("solarcommon.ant_pattern_to_regexp(?)");
				} else {
					buf.append("?");
				}
			}
			buf.append("\n");

			paramCount += 1;
		}
		if ( filter.hasPropertyNameCriteria() ) {
			buf.append("	AND (s.names_i && ? OR s.names_a && ? OR s.names_s && ?)\n");
			paramCount += 3;
		}
		if ( filter.hasInstantaneousPropertyNameCriteria() ) {
			buf.append("	AND s.names_i @> ?\n");
			paramCount += 1;
		}
		if ( filter.hasAccumulatingPropertyNameCriteria() ) {
			buf.append("	AND s.names_a @> ?\n");
			paramCount += 1;
		}
		if ( filter.hasStatusPropertyNameCriteria() ) {
			buf.append("	AND s.names_s @> ?\n");
			paramCount += 1;
		}
		if ( filter.getLocationId() == null && filter.getUserIds() != null ) {
			buf.append("\tAND un.user_id = ");
			if ( filter.getUserIds().length > 1 ) {
				buf.append("ANY(?)");
			} else {
				buf.append("?");
			}
			buf.append("\n");
			paramCount += 1;
		}
		if ( filter.getTokenIds() != null ) {
			buf.append("\tAND ut.auth_token = ANY(?)\n");
			buf.append("	AND (COALESCE(jsonb_array_length(ut.jpolicy->'sourceIds'), 0) < 1\n");
			buf.append(
					"		OR s.source_id ~* ANY(ARRAY(SELECT solarcommon.ant_pattern_to_regexp(jsonb_array_elements_text(ut.jpolicy->'sourceIds'))))\n");
			buf.append("	)\n");
			buf.append("	AND (COALESCE(jsonb_array_length(ut.jpolicy->'nodeIds'), 0) < 1\n");
			buf.append(
					"		OR s.node_id = ANY(ARRAY(SELECT solarcommon.jsonb_array_to_bigint_array(ut.jpolicy->'nodeIds')))\n");
			buf.append("	)\n");
			paramCount += 1;
		}
		if ( filter.hasLocationCriteria() ) {
			Location l = filter.location();
			if ( l.getCountry() != null ) {
				buf.append("	AND l.country = ?\n");
				paramCount += 1;
			}
			if ( l.getRegion() != null ) {
				buf.append("	AND l.region = ?\n");
				paramCount += 1;
			}
			if ( l.getStateOrProvince() != null ) {
				buf.append("	AND l.state_prov = ?\n");
				paramCount += 1;
			}
			if ( l.getLocality() != null ) {
				buf.append("	AND l.locality = ?\n");
				paramCount += 1;
			}
			if ( l.getPostalCode() != null ) {
				buf.append("	AND l.postal_code = ?\n");
				paramCount += 1;
			}
			if ( l.getTimeZoneId() != null ) {
				buf.append("	AND l.time_zone = ?\n");
				paramCount += 1;
			}

			if ( l.getName() != null ) {
				// full-text search implies public-only locations that don't include address/lat/lon values
				buf.append("	AND l.address IS NULL\n");
				buf.append("	AND l.latitude IS NULL\n");
				buf.append("	AND l.longitude IS NULL\n");
				buf.append("	AND l.elevation IS NULL\n");
				buf.append("	AND l.fts_default @@ solarcommon.plainto_prefix_tsquery(?)\n");
				paramCount += 1;
			} else {
				if ( l.getStreet() != null ) {
					buf.append("	AND l.address = ?\n");
					paramCount += 1;
				}
				// TODO lat/lon/el
			}
		}
		return paramCount;
	}

	/**
	 * Generate SQL {@literal WHERE} criteria to find node metadata.
	 *
	 * <p>
	 * The buffer is populated with a pattern of {@literal \tAND c = ?\n} for
	 * each clause. The leading tab and {@literal AND} and space characters are
	 * <b>not</b> stripped.
	 * </p>
	 *
	 * @param filter
	 *        the search criteria
	 * @param buf
	 *        the buffer to append the SQL to
	 * @return the number of JDBC query parameters generated
	 */
	public static int whereNodeMetadata(ObjectMetadataCriteria filter, StringBuilder buf) {
		int paramCount = 0;
		if ( filter.getObjectIds() != null ) {
			buf.append("\tAND s.node_id = ");
			if ( filter.getObjectIds().length > 1 ) {
				buf.append("ANY(?)");
			} else {
				buf.append("?");
			}
			buf.append("\n");
			paramCount += 1;
		}
		paramCount += whereStreamMetadata(filter, buf);
		return paramCount;
	}

	/**
	 * Generate SQL {@literal WHERE} criteria to find location metadata.
	 *
	 * <p>
	 * The buffer is populated with a pattern of {@literal \tAND c = ?\n} for
	 * each clause. The leading tab and {@literal AND} and space characters are
	 * <b>not</b> stripped.
	 * </p>
	 *
	 * @param filter
	 *        the search criteria
	 * @param buf
	 *        the buffer to append the SQL to
	 * @return the number of JDBC query parameters generated
	 */
	public static int whereLocationMetadata(ObjectMetadataCriteria filter, StringBuilder buf) {
		int paramCount = 0;
		if ( filter.getObjectIds() != null ) {
			buf.append("\tAND s.loc_id = ");
			if ( filter.getObjectIds().length > 1 ) {
				buf.append("ANY(?)");
			} else {
				buf.append("?");
			}
			buf.append("\n");
			paramCount += 1;
		}
		paramCount += whereStreamMetadata(filter, buf);
		return paramCount;
	}

	/**
	 * Generate SQL {@literal WHERE} criteria to find location metadata.
	 *
	 * <p>
	 * The filter is assumed to be for location metadata if a location ID is
	 * available; otherwise node metadata is assumed.
	 * </p>
	 *
	 * <p>
	 * The buffer is populated with a pattern of {@literal \tAND c = ?\n} for
	 * each clause. The leading tab and {@literal AND} and space characters are
	 * <b>not</b> stripped.
	 * </p>
	 *
	 * @param filter
	 *        the search criteria
	 * @param buf
	 *        the buffer to append the SQL to
	 * @return the number of JDBC query parameters generated
	 */
	public static int whereDatumMetadata(DatumStreamCriteria filter, StringBuilder buf) {
		int paramCount = 0;
		if ( filter.hasLocationIdCriteria() ) {
			buf.append("\tAND s.loc_id = ");
			if ( filter.locationIds().length > 1 ) {
				buf.append("ANY(?)");
			} else {
				buf.append("?");
			}
			buf.append("\n");
			paramCount += 1;
		} else if ( filter.hasNodeCriteria() ) {
			buf.append("\tAND s.node_id = ");
			if ( filter.nodeIds().length > 1 ) {
				buf.append("ANY(?)");
			} else {
				buf.append("?");
			}
			buf.append("\n");
			paramCount += 1;
		}
		paramCount += whereStreamMetadata(filter, buf);
		return paramCount;
	}

	/**
	 * A metadata select style, to optimize queries.
	 */
	public enum MetadataSelectStyle {
		/**
		 * Query for the minimum metadata.
		 *
		 * <p>
		 * This will output the following columns:
		 * </p>
		 *
		 * <ol>
		 * <li>stream_id</li>
		 * <li>obj_id</li>
		 * <li>source_id</li>
		 * </ol>
		 */
		Minimum,

		/**
		 * Query for the minimum metadata with time zone information.
		 *
		 * <p>
		 * This will output the following columns:
		 * </p>
		 *
		 * <ol>
		 * <li>stream_id</li>
		 * <li>obj_id</li>
		 * <li>source_id</li>
		 * <li>time_zone</li>
		 * </ol>
		 */
		WithZone,

		/**
		 * Query for metadata with time zone and geography information.
		 *
		 * <p>
		 * This will output the following columns:
		 * </p>
		 *
		 * <ol>
		 * <li>stream_id</li>
		 * <li>obj_id</li>
		 * <li>source_id</li>
		 * <li>jdata</li>
		 * <li>country</li>
		 * <li>region</li>
		 * <li>state_prov</li>
		 * <li>locality</li>
		 * <li>postal_code</li>
		 * <li>address</li>
		 * <li>latitude</li>
		 * <li>longitude</li>
		 * <li>elevation</li>
		 * <li>time_zone</li>
		 * </ol>
		 */
		WithGeography,

		/**
		 * Query for the full metadata including time zone.
		 *
		 * <p>
		 * This will output the following columns:
		 * </p>
		 *
		 * <ol>
		 * <li>stream_id</li>
		 * <li>obj_id</li>
		 * <li>source_id</li>
		 * <li>names_i</li>
		 * <li>names_a</li>
		 * <li>names_s</li>
		 * <li>jdata</li>
		 * <li>kind</li>
		 * <li>time_zone</li>
		 * </ol>
		 */
		Full;
	}

	/**
	 * Generate SQL query to find node metadata.
	 *
	 * @param filter
	 *        the search criteria
	 * @param style
	 *        the select style
	 * @param buf
	 *        the buffer to append the SQL to
	 * @return the number of JDBC query parameters generated
	 * @see #whereNodeMetadata(ObjectMetadataCriteria, StringBuilder)
	 * @see #prepareObjectMetadataFilter(ObjectMetadataCriteria,
	 *      ObjectDatumKind, Connection, PreparedStatement, int)
	 */
	public static int nodeMetadataFilterSql(ObjectMetadataCriteria filter, MetadataSelectStyle style,
			StringBuilder buf) {
		return nodeMetadataFilterSql(filter, style, null, null, null, null,
				SQL_AT_STREAM_METADATA_TIME_ZONE, buf);
	}

	/**
	 * Generate SQL query to find node metadata.
	 *
	 * @param filter
	 *        the search criteria
	 * @param style
	 *        the select style
	 * @param combiningConfig
	 *        an optional combining configuration to remap source/node IDs
	 * @param buf
	 *        the buffer to append the SQL to
	 * @return the number of JDBC query parameters generated
	 * @see #whereNodeMetadata(ObjectMetadataCriteria, StringBuilder)
	 * @see #prepareObjectMetadataFilter(ObjectMetadataCriteria,
	 *      ObjectDatumKind, Connection, PreparedStatement, int)
	 */
	public static int nodeMetadataFilterSql(ObjectMetadataCriteria filter, MetadataSelectStyle style,
			@Nullable CombiningConfig combiningConfig, StringBuilder buf) {
		return nodeMetadataFilterSql(filter, style, null, null, null, combiningConfig,
				SQL_AT_STREAM_METADATA_TIME_ZONE, buf);
	}

	/**
	 * Generate a SQL clause for metadata object ID selection.
	 *
	 * @param combiningConfig
	 *        the optional combining configuration
	 * @param kind
	 *        the object kind
	 * @param buf
	 *        the buffer to append the SQL to
	 * @return the number of JDBC query parameters generated
	 */
	public static int metadataObjectSourceIdsSql(@Nullable CombiningConfig combiningConfig,
			ObjectDatumKind kind, StringBuilder buf) {
		final String objName = (kind == ObjectDatumKind.Location ? "loc" : "node");
		int paramCount = 0;
		if ( combiningConfig == null || !combiningConfig.isWithObjectIds() ) {
			if ( combiningConfig != null ) {
				buf.append("\n");
			}
			buf.append(", s.").append(objName).append("_id");
			if ( combiningConfig != null ) {
				buf.append("\n, 0 AS obj_rank");
			}
		} else {
			CombiningIdsConfig<Long> objIdConfig = combiningConfig.idsConfig(OBJECT_IDS_CONFIG);
			buf.append("\n, CASE\n");
			for ( Iterator<Long> iterator = objIdConfig.getIdSets().keySet().iterator(); iterator
					.hasNext(); ) {
				buf.append("	WHEN array_position(?, s.").append(objName)
						.append("_id) IS NOT NULL THEN ?\n");
				paramCount += 2;
				iterator.next();
			}
			buf.append("	ELSE s.").append(objName).append("_id\n");
			buf.append("	END AS ").append(objName).append("_id\n");
			buf.append(", COALESCE(array_position(?, s.").append(objName).append("_id), 0) AS obj_rank");
			paramCount += 1;
		}
		if ( combiningConfig == null || !combiningConfig.isWithSourceIds() ) {
			if ( combiningConfig != null ) {
				buf.append("\n");
			}
			buf.append(", s.source_id");
			if ( combiningConfig != null ) {
				buf.append("\n, 0 AS source_rank");
			}
		} else {
			CombiningIdsConfig<String> objIdConfig = combiningConfig.idsConfig(SOURCE_IDS_CONFIG);
			buf.append("\n, CASE\n");
			for ( Iterator<String> iterator = objIdConfig.getIdSets().keySet().iterator(); iterator
					.hasNext(); ) {
				buf.append("	WHEN array_position(?, s.source_id::TEXT) IS NOT NULL THEN ?\n");
				paramCount += 2;
				iterator.next();
			}
			buf.append("	ELSE s.source_id\n");
			buf.append("	END AS source_id\n");
			buf.append(", COALESCE(array_position(?, s.source_id::TEXT), 0) AS source_rank");
			paramCount += 1;
		}
		if ( combiningConfig != null ) {
			buf.append("\n, s.names_i\n");
			buf.append(", s.names_a");
			if ( kind != ObjectDatumKind.Location ) {
				// the virtual IDs replace these, but auditing needs them
				buf.append("\n, s.node_id AS rnode_id\n");
				buf.append(", s.source_id AS rsource_id");
			}
		}
		return paramCount;
	}

	/**
	 * Generate SQL query to find node metadata.
	 *
	 * @param filter
	 *        the search criteria
	 * @param style
	 *        the select style
	 * @param streamFilter
	 *        the filter whose date or local date range to use
	 * @param datumTableName
	 *        the datum table name to use
	 * @param aggregation
	 *        the aggregation level of the datum table name to determine the SQL
	 * @param combiningConfig
	 *        an optional combining configuration to remap source/node IDs
	 * @param zoneClause
	 *        the time zone clause to use for local date ranges (e.g.
	 *        {@link #SQL_AT_STREAM_METADATA_TIME_ZONE} column name
	 * @param buf
	 *        the buffer to append the SQL to
	 * @return the number of JDBC query parameters generated
	 * @see #whereNodeMetadata(ObjectMetadataCriteria, StringBuilder)
	 * @see #prepareObjectMetadataFilter(ObjectMetadataCriteria,
	 *      ObjectDatumKind, Connection, PreparedStatement, int)
	 */
	public static int nodeMetadataFilterSql(ObjectMetadataCriteria filter, MetadataSelectStyle style,
			@Nullable ObjectStreamCriteria streamFilter, @Nullable String datumTableName,
			@Nullable Aggregation aggregation, @Nullable CombiningConfig combiningConfig,
			@Nullable String zoneClause, StringBuilder buf) {
		return nodeMetadataFilterSql(filter,
				filter.includeStreamAliases() ? MetadataAliasStyle.Resolvable : MetadataAliasStyle.None,
				style, streamFilter, datumTableName, aggregation, combiningConfig, zoneClause, buf);
	}

	/**
	 * Generate SQL query to find node metadata, ignoring any stream alias
	 * criteria.
	 *
	 * <p>
	 * Statements that use the resulting {@code stream_id} column directly, such
	 * as to change datum or to find anything other than datum through an alias
	 * original stream, must use this method so that they only ever act on real
	 * streams.
	 * </p>
	 *
	 * @param filter
	 *        the search criteria
	 * @param style
	 *        the select style
	 * @param buf
	 *        the buffer to append the SQL to
	 * @return the number of JDBC query parameters generated
	 * @see #nodeMetadataFilterSql(ObjectMetadataCriteria, MetadataSelectStyle,
	 *      StringBuilder)
	 * @since 2.10
	 */
	public static int nodeMetadataWithoutAliasesFilterSql(ObjectMetadataCriteria filter,
			MetadataSelectStyle style, StringBuilder buf) {
		return nodeMetadataFilterSql(filter, MetadataAliasStyle.None, style, null, null, null, null,
				SQL_AT_STREAM_METADATA_TIME_ZONE, buf);
	}

	/**
	 * Generate SQL query to find node metadata for accounting, where stream
	 * alias criteria includes aliases that are not allowed to resolve to their
	 * original stream.
	 *
	 * <p>
	 * Statements that read the usage recorded on a stream alias must use this
	 * method so that usage that is billed is also reported, whether or not the
	 * alias may currently resolve. Such statements must not read anything from
	 * the original stream.
	 * </p>
	 *
	 * @param filter
	 *        the search criteria
	 * @param style
	 *        the select style
	 * @param buf
	 *        the buffer to append the SQL to
	 * @return the number of JDBC query parameters generated
	 * @see #nodeMetadataFilterSql(ObjectMetadataCriteria, MetadataSelectStyle,
	 *      StringBuilder)
	 * @since 2.11
	 */
	public static int nodeMetadataForAccountingFilterSql(ObjectMetadataCriteria filter,
			MetadataSelectStyle style, StringBuilder buf) {
		return nodeMetadataFilterSql(filter,
				filter.includeStreamAliases() ? MetadataAliasStyle.All : MetadataAliasStyle.None, style,
				null, null, null, null, SQL_AT_STREAM_METADATA_TIME_ZONE, buf);
	}

	/** The stream aliases to include in a metadata query. */
	private enum MetadataAliasStyle {

		/** No aliases, only real streams. */
		None,

		/** Real streams and the aliases allowed to resolve. */
		Resolvable,

		/** Real streams and all aliases. */
		All,

	}

	private static int nodeMetadataFilterSql(ObjectMetadataCriteria filter,
			MetadataAliasStyle aliasStyle, MetadataSelectStyle style,
			@Nullable ObjectStreamCriteria streamFilter, @Nullable String datumTableName,
			@Nullable Aggregation aggregation, @Nullable CombiningConfig combiningConfig,
			@Nullable String zoneClause, StringBuilder buf) {
		final boolean aliased = (aliasStyle != MetadataAliasStyle.None);
		buf.append("SELECT s.stream_id");
		int paramCount = metadataObjectSourceIdsSql(combiningConfig, ObjectDatumKind.Node, buf);
		if ( style == MetadataSelectStyle.WithGeography ) {
			buf.append(", s.jdata\n");
			buf.append("	, l.country, l.region, l.state_prov, l.locality, l.postal_code\n");
			buf.append("	, l.address, l.latitude, l.longitude, l.elevation\n\t");
		} else if ( style == MetadataSelectStyle.Full ) {
			buf.append(", s.names_i, s.names_a, s.names_s, s.jdata, 'n'::CHARACTER AS kind");
		}
		if ( style != MetadataSelectStyle.Minimum ) {
			buf.append(", COALESCE(l.time_zone, 'UTC') AS time_zone");
		}
		if ( aliased ) {
			buf.append(", s.orig_stream_id");
		}
		final String metaTableName = switch (aliasStyle) {
			case None -> "solardatm.da_datm_meta";
			case Resolvable -> "solardatm.da_datm_meta_aliased";
			case All -> "solardatm.da_datm_meta_aliased_all";
		};
		final boolean ownerCriteria = (filter != null
				&& (filter.hasUserCriteria() || filter.hasTokenCriteria()));
		if ( aliased && ownerCriteria && filter != null && filter.getObjectIds() == null ) {
			// only look at the owner's nodes, or every alias is found before any join to the owner
			buf.append("\nFROM solaruser.user_node un\n");
			buf.append("INNER JOIN LATERAL (\n");
			buf.append("	SELECT * FROM ").append(metaTableName).append(" m\n");
			buf.append("	WHERE m.node_id = un.node_id\n");
			buf.append("	OFFSET 0\n");
			buf.append(") s ON TRUE\n");
		} else {
			buf.append("\nFROM ").append(metaTableName).append(" s\n");
			if ( ownerCriteria ) {
				buf.append("INNER JOIN solaruser.user_node un ON un.node_id = s.node_id\n");
			}
		}
		if ( filter != null && filter.hasTokenCriteria() ) {
			buf.append("INNER JOIN solaruser.user_auth_token ut ON ut.user_id = un.user_id\n");
		}
		// for Minimum style we don't need to find the time zone so don't have to join to sn_loc table
		if ( style != MetadataSelectStyle.Minimum
				|| (streamFilter != null && streamFilter.hasLocalDate()) ) {
			String joinStyle = (style == MetadataSelectStyle.WithGeography ? "INNER JOIN"
					: "LEFT OUTER JOIN");
			// stored aggregates are in the time zone of the original node, but keep its location private
			final boolean originalNode = (aliasStyle == MetadataAliasStyle.Resolvable
					&& style != MetadataSelectStyle.WithGeography);
			buf.append(joinStyle).append(" solarnet.sn_node n ON n.node_id = s.")
					.append(originalNode ? "orig_node_id" : "node_id").append('\n');
			buf.append(joinStyle).append(" solarnet.sn_loc l ON l.id = n.loc_id\n");
		}
		if ( filter != null || streamFilter != null ) {
			StringBuilder where = new StringBuilder();
			if ( streamFilter != null ) {
				// NOTE join added directly to buf
				paramCount += joinStreamMetadataDateRangeSql(streamFilter,
						nonnull(datumTableName, "datumTableName"), aggregation, zoneClause, buf);
			}
			if ( filter != null ) {
				paramCount += whereNodeMetadata(filter, where);
			}
			if ( !where.isEmpty() ) {
				buf.append("WHERE");
				buf.append(where.substring(4));
			}
		}
		return paramCount;
	}

	/**
	 * Generate SQL {@code INNER JOIN} clause for stream metadata to a datum
	 * table on the most extreme datum available (earliest or latest).
	 *
	 * @param filter
	 *        the filter whose date or local date range to use
	 * @param tableName
	 *        the datum table name
	 * @param aggregation
	 *        the aggregation level of the datum table name to determine the SQL
	 *        column name
	 * @param zoneClause
	 *        the time zone clause to use for local date ranges (e.g.
	 *        {@link #SQL_AT_STREAM_METADATA_TIME_ZONE}
	 * @param latest
	 *        {@literal true} for the highest time value and a join table name
	 *        of {@literal late}, {@literal false} for the smallest time value
	 *        and a join table name of {@literal early}
	 * @param buf
	 *        the buffer to append the SQL to
	 * @since 2.8
	 */
	public static int joinStreamMetadataExtremeDatumSql(ObjectStreamCriteria filter, String tableName,
			@Nullable Aggregation aggregation, @Nullable String zoneClause, boolean latest,
			StringBuilder buf) {
		final StringBuilder where = new StringBuilder();
		final int paramCount = filter.hasLocalDate()
				? DatumSqlUtils.whereLocalDateRange(filter, aggregation, zoneClause, where)
				: DatumSqlUtils.whereDateRange(filter, aggregation, where);
		final boolean aliased = (filter.includeStreamAliases()
				&& filter.getObjectKind() != ObjectDatumKind.Location);

		buf.append("INNER JOIN LATERAL (\n");
		buf.append("		SELECT datum.*\n");
		buf.append("		FROM ").append(tableName).append(" datum\n");
		buf.append("		WHERE datum.stream_id = s.");
		if ( aliased ) {
			buf.append("orig_");
		}
		buf.append("stream_id\n");
		buf.append(where);
		buf.append("		ORDER BY datum.").append(timeColumnName(aggregation));
		if ( latest ) {
			buf.append(" DESC");
		}
		buf.append("\n");
		buf.append("		LIMIT 1\n");
		buf.append("	) ").append(latest ? "late" : "early").append(" ON ")
				.append(latest ? "late" : "early").append(".stream_id = s.");
		if ( aliased ) {
			buf.append("orig_");
		}
		buf.append("stream_id\n");
		return paramCount;
	}

	/**
	 * Generate a SQL {@literal INNER JOIN} clause to limit metadata to a date
	 * range.
	 *
	 * @param filter
	 *        the filter whose date or local date range to use
	 * @param tableName
	 *        the datum table name to use
	 * @param aggregation
	 *        the aggregation level of the datum table name to determine the SQL
	 *        column name
	 * @param zoneClause
	 *        the time zone clause to use for local date ranges (e.g.
	 *        {@link #SQL_AT_STREAM_METADATA_TIME_ZONE}
	 * @param buf
	 *        the buffer to append the SQL to
	 * @return the number of JDBC query parameters generated
	 */
	public static int joinStreamMetadataDateRangeSql(ObjectStreamCriteria filter, String tableName,
			@Nullable Aggregation aggregation, @Nullable String zoneClause, StringBuilder buf) {
		final StringBuilder where = new StringBuilder();
		final int paramCount = filter.hasLocalDate()
				? DatumSqlUtils.whereLocalDateRange(filter, aggregation, zoneClause, where)
				: DatumSqlUtils.whereDateRange(filter, aggregation, where);
		if ( paramCount < 1 ) {
			return 0;
		}
		final boolean aliased = (filter.includeStreamAliases()
				&& filter.getObjectKind() != ObjectDatumKind.Location);

		buf.append("INNER JOIN LATERAL (\n");
		buf.append("	SELECT stream_id\n");
		buf.append("	FROM ").append(tableName).append(" datum\n");
		buf.append("	WHERE datum.stream_id = s.");
		if ( aliased ) {
			buf.append("orig_");
		}
		buf.append("stream_id\n");
		buf.append(where);
		buf.append("	LIMIT 1\n");
		buf.append(") d ON d.stream_id = s.");
		if ( aliased ) {
			buf.append("orig_");
		}
		buf.append("stream_id\n");
		return paramCount;
	}

	/**
	 * Generate SQL query to find full location metadata.
	 *
	 * @param filter
	 *        the search criteria
	 * @param buf
	 *        the buffer to append the SQL to
	 * @return the number of JDBC query parameters generated
	 */
	public static int locationMetadataFilterSql(ObjectMetadataCriteria filter, StringBuilder buf) {
		return locationMetadataFilterSql(filter, MetadataSelectStyle.Full, buf);
	}

	/**
	 * Generate SQL query to find location metadata.
	 *
	 * @param filter
	 *        the search criteria
	 * @param style
	 *        the select style
	 * @param buf
	 *        the buffer to append the SQL to
	 * @return the number of JDBC query parameters generated
	 */
	public static int locationMetadataFilterSql(ObjectMetadataCriteria filter, MetadataSelectStyle style,
			StringBuilder buf) {
		return locationMetadataFilterSql(filter, style, null, null, null, null,
				SQL_AT_STREAM_METADATA_TIME_ZONE, buf);
	}

	/**
	 * Generate SQL query to find location metadata.
	 *
	 * @param filter
	 *        the search criteria
	 * @param style
	 *        the select style
	 * @param combiningConfig
	 *        an optional combining configuration to remap source/node IDs
	 * @param buf
	 *        the buffer to append the SQL to
	 * @return the number of JDBC query parameters generated
	 */
	public static int locationMetadataFilterSql(ObjectMetadataCriteria filter, MetadataSelectStyle style,
			@Nullable CombiningConfig combiningConfig, StringBuilder buf) {
		return locationMetadataFilterSql(filter, style, null, null, null, combiningConfig,
				SQL_AT_STREAM_METADATA_TIME_ZONE, buf);
	}

	/**
	 * Generate SQL query to find location metadata.
	 *
	 * @param filter
	 *        the search criteria
	 * @param style
	 *        the select style
	 * @param streamFilter
	 *        the filter whose date or local date range to use
	 * @param datumTableName
	 *        the datum table name to use
	 * @param aggregation
	 *        the aggregation level of the datum table name to determine the SQL
	 * @param combiningConfig
	 *        an optional combining configuration to remap source/node IDs
	 * @param zoneClause
	 *        the time zone clause to use for local date ranges (e.g.
	 *        {@link #SQL_AT_STREAM_METADATA_TIME_ZONE} column name
	 * @param buf
	 *        the buffer to append the SQL to
	 * @return the number of JDBC query parameters generated
	 */
	public static int locationMetadataFilterSql(ObjectMetadataCriteria filter, MetadataSelectStyle style,
			@Nullable ObjectStreamCriteria streamFilter, @Nullable String datumTableName,
			@Nullable Aggregation aggregation, @Nullable CombiningConfig combiningConfig,
			@Nullable String zoneClause, StringBuilder buf) {
		buf.append("SELECT s.stream_id");
		int paramCount = metadataObjectSourceIdsSql(combiningConfig, ObjectDatumKind.Location, buf);
		if ( style == MetadataSelectStyle.WithGeography ) {
			buf.append(", s.jdata\n");
			buf.append("	, l.country, l.region, l.state_prov, l.locality, l.postal_code\n");
			buf.append("	, l.address, l.latitude, l.longitude, l.elevation\n\t");
		} else if ( style == MetadataSelectStyle.Full ) {
			buf.append(", s.names_i, s.names_a, s.names_s, s.jdata, 'l'::CHARACTER AS kind");
		}
		if ( style != MetadataSelectStyle.Minimum ) {
			buf.append(", COALESCE(l.time_zone, 'UTC') AS time_zone");
		}
		buf.append("\nFROM solardatm.da_loc_datm_meta s\n");
		// for Minimum style we don't need to find the time zone so don't have to join to sn_loc table
		if ( style != MetadataSelectStyle.Minimum
				|| (streamFilter != null && streamFilter.hasLocalDate()) ) {
			String joinStyle = (style == MetadataSelectStyle.WithGeography ? "INNER JOIN"
					: "LEFT OUTER JOIN");
			buf.append(joinStyle).append(" solarnet.sn_loc l ON l.id = s.loc_id\n");
		}

		if ( filter != null || streamFilter != null ) {
			StringBuilder where = new StringBuilder();
			if ( streamFilter != null ) {
				// NOTE join added directly to buf
				paramCount += joinStreamMetadataDateRangeSql(streamFilter,
						nonnull(datumTableName, "datumTableName"), aggregation, zoneClause, buf);
			}
			if ( filter != null ) {
				paramCount += whereLocationMetadata(filter, where);
			}
			if ( !where.isEmpty() ) {
				buf.append("WHERE");
				buf.append(where.substring(4));
			}
		}
		return paramCount;
	}

	/**
	 * Prepare a SQL query to find streams.
	 *
	 * @param filter
	 *        the search criteria
	 * @param con
	 *        the JDBC connection
	 * @param stmt
	 *        the JDBC statement
	 * @param parameterOffset
	 *        the zero-based starting JDBC statement parameter offset
	 * @return the new JDBC statement parameter offset
	 * @throws SQLException
	 *         if any SQL error occurs
	 */
	public static int prepareStreamFilter(@Nullable StreamCriteria filter, Connection con,
			PreparedStatement stmt, int parameterOffset) throws SQLException {
		if ( filter != null ) {
			if ( filter.getStreamIds() != null ) {
				if ( filter.getStreamIds().length > 1 ) {
					Array array = con.createArrayOf("uuid", filter.getStreamIds());
					stmt.setArray(++parameterOffset, array);
					array.free();
				} else {
					stmt.setObject(++parameterOffset, filter.getStreamId());
				}
			}
		}
		return parameterOffset;
	}

	/**
	 * Prepare a SQL query to find stream metadata.
	 *
	 * @param filter
	 *        the search criteria
	 * @param kind
	 *        the stream kind
	 * @param con
	 *        the JDBC connection
	 * @param stmt
	 *        the JDBC statement
	 * @param parameterOffset
	 *        the zero-based starting JDBC statement parameter offset
	 * @return the new JDBC statement parameter offset
	 * @throws SQLException
	 *         if any SQL error occurs
	 */
	public static int prepareStreamMetadataFilter(@Nullable StreamMetadataCriteria filter,
			@Nullable ObjectDatumKind kind, Connection con, PreparedStatement stmt, int parameterOffset)
			throws SQLException {
		if ( filter != null ) {
			parameterOffset = prepareStreamFilter(filter, con, stmt, parameterOffset);
			if ( filter.getSourceIds() != null ) {
				if ( filter.getSourceIds().length > 1 ) {
					Array array = con.createArrayOf("text", filter.getSourceIds());
					stmt.setArray(++parameterOffset, array);
					array.free();
				} else {
					stmt.setString(++parameterOffset, filter.getSourceId());
				}
			}
			if ( filter.hasPropertyNameCriteria() ) {
				Array array = con.createArrayOf("text", filter.getPropertyNames());
				stmt.setArray(++parameterOffset, array);
				stmt.setArray(++parameterOffset, array);
				stmt.setArray(++parameterOffset, array);
				array.free();
			}
			if ( filter.hasInstantaneousPropertyNameCriteria() ) {
				Array array = con.createArrayOf("text", filter.getInstantaneousPropertyNames());
				stmt.setArray(++parameterOffset, array);
				array.free();
			}
			if ( filter.hasAccumulatingPropertyNameCriteria() ) {
				Array array = con.createArrayOf("text", filter.getAccumulatingPropertyNames());
				stmt.setArray(++parameterOffset, array);
				array.free();
			}
			if ( filter.hasStatusPropertyNameCriteria() ) {
				Array array = con.createArrayOf("text", filter.getStatusPropertyNames());
				stmt.setArray(++parameterOffset, array);
				array.free();
			}
			if ( kind != ObjectDatumKind.Location && filter.getUserIds() != null ) {
				if ( filter.getUserIds().length > 1 ) {
					Array array = con.createArrayOf("bigint", filter.getUserIds());
					stmt.setArray(++parameterOffset, array);
					array.free();
				} else {
					stmt.setObject(++parameterOffset, filter.getUserId());
				}
			}
			if ( filter.getTokenIds() != null ) {
				Array array = con.createArrayOf("text", filter.getTokenIds());
				stmt.setArray(++parameterOffset, array);
				array.free();
			}
			if ( filter.hasLocationCriteria() ) {
				Location l = filter.location();
				if ( l.getCountry() != null ) {
					stmt.setString(++parameterOffset, l.getCountry());
				}
				if ( l.getRegion() != null ) {
					stmt.setString(++parameterOffset, l.getRegion());
				}
				if ( l.getStateOrProvince() != null ) {
					stmt.setString(++parameterOffset, l.getStateOrProvince());
				}
				if ( l.getLocality() != null ) {
					stmt.setString(++parameterOffset, l.getLocality());
				}
				if ( l.getPostalCode() != null ) {
					stmt.setString(++parameterOffset, l.getPostalCode());
				}
				if ( l.getTimeZoneId() != null ) {
					stmt.setString(++parameterOffset, l.getTimeZoneId());
				}

				if ( l.getName() != null ) {
					stmt.setString(++parameterOffset, l.getName());
				} else {
					if ( l.getStreet() != null ) {
						stmt.setString(++parameterOffset, l.getStreet());
					}
					// TODO lat/lon/el
				}
			}
		}
		return parameterOffset;
	}

	/**
	 * Prepare a SQL query to find node metadata.
	 *
	 * @param filter
	 *        the search criteria
	 * @param kind
	 *        the stream kind; if {@code null} then
	 *        {@code filter.getObjectKind()} will be used if available,
	 *        otherwise if {@code filter.getLocationId()} is available
	 *        {@code Location} will be used, otherwise {@code Node}
	 * @param con
	 *        the JDBC connection
	 * @param stmt
	 *        the JDBC statement
	 * @param parameterOffset
	 *        the zero-based starting JDBC statement parameter offset
	 * @return the new JDBC statement parameter offset
	 * @throws SQLException
	 *         if any SQL error occurs
	 * @see #nodeMetadataFilterSql(ObjectMetadataCriteria, MetadataSelectStyle,
	 *      StringBuilder)
	 * @see #locationMetadataFilterSql(ObjectMetadataCriteria, StringBuilder)
	 * @see #prepareStreamMetadataFilter(StreamMetadataCriteria,
	 *      ObjectDatumKind, Connection, PreparedStatement, int)
	 */
	public static int prepareObjectMetadataFilter(ObjectMetadataCriteria filter,
			@Nullable ObjectDatumKind kind, Connection con, PreparedStatement stmt, int parameterOffset)
			throws SQLException {
		if ( filter != null ) {
			if ( filter.getObjectIds() != null ) {
				if ( filter.getObjectIds().length > 1 ) {
					Array array = con.createArrayOf("bigint", filter.getObjectIds());
					stmt.setArray(++parameterOffset, array);
					array.free();
				} else {
					stmt.setObject(++parameterOffset, filter.getObjectId());
				}
			}
			// @formatter:off
			parameterOffset = prepareStreamMetadataFilter(filter, (
						kind != null
						? kind
						: filter.getObjectKind() != null
						? filter.getObjectKind()
						: filter.getLocationId() != null
						? ObjectDatumKind.Location
						: ObjectDatumKind.Node
					), con, stmt, parameterOffset);
			// @formatter:on
		}
		return parameterOffset;
	}

	/**
	 * Prepare a SQL query to find datum metadata.
	 *
	 * <p>
	 * The first parameter set If a location ID is provided on the filter, then
	 * the filter is assumed to be for location metadata; otherwise node
	 * metadata is assumed.
	 * </p>
	 *
	 * @param filter
	 *        the search criteria
	 * @param con
	 *        the JDBC connection
	 * @param stmt
	 *        the JDBC statement
	 * @param parameterOffset
	 *        the zero-based starting JDBC statement parameter offset
	 * @return the new JDBC statement parameter offset
	 * @throws SQLException
	 *         if any SQL error occurs
	 * @see #whereDatumMetadata(DatumStreamCriteria, StringBuilder)
	 * @see #prepareStreamMetadataFilter(StreamMetadataCriteria,
	 *      ObjectDatumKind, Connection, PreparedStatement, int)
	 */
	public static int prepareDatumMetadataFilter(ObjectStreamCriteria filter, Connection con,
			PreparedStatement stmt, int parameterOffset) throws SQLException {
		return prepareDatumMetadataFilter(filter, null, con, stmt, parameterOffset);
	}

	/**
	 * Prepare a SQL query to find datum metadata.
	 *
	 * <p>
	 * If a location ID is provided on the filter, then the filter is assumed to
	 * be for location metadata; otherwise node metadata is assumed.
	 * </p>
	 *
	 * @param filter
	 *        the search criteria
	 * @param combiningConfig
	 *        an optional combining configuration to remap source/node IDs
	 * @param con
	 *        the JDBC connection
	 * @param stmt
	 *        the JDBC statement
	 * @param parameterOffset
	 *        the zero-based starting JDBC statement parameter offset
	 * @return the new JDBC statement parameter offset
	 * @throws SQLException
	 *         if any SQL error occurs
	 * @see #whereDatumMetadata(DatumStreamCriteria, StringBuilder)
	 * @see #prepareStreamMetadataFilter(StreamMetadataCriteria,
	 *      ObjectDatumKind, Connection, PreparedStatement, int)
	 */
	public static int prepareDatumMetadataFilter(ObjectStreamCriteria filter,
			@Nullable CombiningConfig combiningConfig, Connection con, PreparedStatement stmt,
			int parameterOffset) throws SQLException {
		if ( combiningConfig != null && combiningConfig.isWithObjectIds() ) {
			CombiningIdsConfig<Long> objIdConfig = combiningConfig.idsConfig(OBJECT_IDS_CONFIG);
			List<Long> allIds = new ArrayList<>();
			for ( Map.Entry<Long, Set<Long>> me : objIdConfig.getIdSets().entrySet() ) {
				allIds.addAll(me.getValue());
				Long[] ids = me.getValue().toArray(Long[]::new);
				Array array = con.createArrayOf("bigint", ids);
				stmt.setArray(++parameterOffset, array);
				array.free();
				stmt.setObject(++parameterOffset, me.getKey());
			}
			Array array = con.createArrayOf("bigint", allIds.toArray(Long[]::new));
			stmt.setArray(++parameterOffset, array);
			array.free();
		}
		if ( combiningConfig != null && combiningConfig.isWithSourceIds() ) {
			CombiningIdsConfig<String> sourceIdConfig = combiningConfig.idsConfig(SOURCE_IDS_CONFIG);
			List<String> allIds = new ArrayList<>();
			for ( Map.Entry<String, Set<String>> me : sourceIdConfig.getIdSets().entrySet() ) {
				allIds.addAll(me.getValue());
				String[] ids = me.getValue().toArray(String[]::new);
				Array array = con.createArrayOf("text", ids);
				stmt.setArray(++parameterOffset, array);
				array.free();
				stmt.setString(++parameterOffset, me.getKey());
			}
			Array array = con.createArrayOf("text", allIds.toArray(String[]::new));
			stmt.setArray(++parameterOffset, array);
			array.free();
		}
		if ( filter != null ) {
			if ( filter.hasLocationIdCriteria() ) {
				if ( filter.locationIds().length > 1 ) {
					Array array = con.createArrayOf("bigint", filter.locationIds());
					stmt.setArray(++parameterOffset, array);
					array.free();
				} else {
					stmt.setObject(++parameterOffset, filter.locationId());
				}
			} else if ( filter.hasNodeCriteria() ) {
				if ( filter.nodeIds().length > 1 ) {
					Array array = con.createArrayOf("bigint", filter.nodeIds());
					stmt.setArray(++parameterOffset, array);
					array.free();
				} else {
					stmt.setObject(++parameterOffset, filter.nodeId());
				}
			}
			parameterOffset = prepareStreamMetadataFilter(filter, filter.getObjectKind(), con, stmt,
					parameterOffset);
		}
		return parameterOffset;
	}

	/**
	 * Get the SQL column name representing the time component of a query.
	 *
	 * @param aggregation
	 *        the aggregate level being queried
	 * @return if {@code aggregation} is provided and not {@literal None} then
	 *         {@code ts_start}; otherwise {@code ts}
	 */
	public static String timeColumnName(@Nullable Aggregation aggregation) {
		return (aggregation == null || aggregation == Aggregation.None ? "ts" : "ts_start");
	}

	/**
	 * Generate SQL {@literal WHERE} criteria to find stream metadata.
	 *
	 * <p>
	 * The buffer is populated with a pattern of {@literal \tAND c = ?\n} for
	 * each clause. The leading tab and {@literal AND} and space characters are
	 * <b>not</b> stripped.
	 * </p>
	 *
	 * @param filter
	 *        the search criteria
	 * @param buf
	 *        the buffer to append the SQL to
	 * @return the number of JDBC query parameters generated
	 * @see #whereDateRange(DateRangeCriteria, Aggregation, StringBuilder)
	 */
	public static int whereDateRange(DateRangeCriteria filter, StringBuilder buf) {
		return whereDateRange(filter, null, buf);
	}

	/**
	 * Generate SQL {@literal WHERE} criteria to find stream metadata.
	 *
	 * <p>
	 * The buffer is populated with a pattern of {@literal \tAND c = ?\n} for
	 * each clause. The leading tab and {@literal AND} and space characters are
	 * <b>not</b> stripped.
	 * </p>
	 *
	 * @param filter
	 *        the search criteria
	 * @param aggregation
	 *        if provided and not {@code None} then treat the time criteria
	 *        column name as {@code ts_start}; otherwise use {@code ts}
	 * @param buf
	 *        the buffer to append the SQL to
	 * @return the number of JDBC query parameters generated
	 */
	public static int whereDateRange(DateRangeCriteria filter, @Nullable Aggregation aggregation,
			StringBuilder buf) {
		int paramCount = 0;
		if ( filter.getStartDate() != null ) {
			buf.append("\tAND datum.").append(timeColumnName(aggregation)).append(" >= ?\n");
			paramCount += 1;
		}
		if ( filter.getEndDate() != null ) {
			buf.append("\tAND datum.").append(timeColumnName(aggregation)).append(" < ?\n");
			paramCount += 1;
		}
		return paramCount;
	}

	/**
	 * A standardized SQL clause for casting a local date to a stream's time
	 * zone.
	 *
	 * <p>
	 * Can be passed as the {@code zoneClause} to
	 * {@link #whereLocalDateRange(LocalDateRangeCriteria, Aggregation, String, StringBuilder)}.
	 * </p>
	 */
	public static final String SQL_AT_STREAM_METADATA_TIME_ZONE = "AT TIME ZONE s.time_zone";

	/**
	 * Generate SQL {@literal WHERE} criteria to find stream metadata.
	 *
	 * <p>
	 * The buffer is populated with a pattern of {@literal \tAND c = ?\n} for
	 * each clause. The leading tab and {@literal AND} and space characters are
	 * <b>not</b> stripped.
	 * </p>
	 *
	 * <p>
	 * The {@code zoneClause} argument can be used to cast the local date
	 * parameters into absolute dates. For example, assuming a stream metadata
	 * table is available under the alias {@literal s}, a {@code zoneClause} of
	 * {@literal AT TIME ZONE s.time_zone} would generate SQl like:
	 * </p>
	 *
	 * <pre>
	 * 	AND datum.ts &gt;= ? AT TIME ZONE s.time_zone
	 * 	AND datum.ts &lt; ? AT TIME ZONE s.time_zone
	 * </pre>
	 *
	 * @param filter
	 *        the search criteria
	 * @param aggregation
	 *        if provided and not {@code None} then treat the time criteria
	 *        column name as {@code ts_start}; otherwise use {@code ts}
	 * @param zoneClause
	 *        if provided, then an extra clause to add after each local date
	 *        parameter placeholder
	 * @param buf
	 *        the buffer to append the SQL to
	 * @return the number of JDBC query parameters generated
	 */
	public static int whereLocalDateRange(LocalDateRangeCriteria filter,
			@Nullable Aggregation aggregation, @Nullable String zoneClause, StringBuilder buf) {
		return whereLocalDateRange(filter, aggregation, zoneClause, null, null, buf);
	}

	/**
	 * Generate SQL {@literal WHERE} criteria to find stream metadata.
	 *
	 * <p>
	 * The generated SQL will include {@literal date_trunc()} calls on the start
	 * and/or end date parameters, according to the {@code startRoundingMode}
	 * and {@code endRoundingMode} parameters.
	 *
	 * <p>
	 * The buffer is populated with a pattern of {@literal \tAND c = ?\n} for
	 * each clause. The leading tab and {@literal AND} and space characters are
	 * <b>not</b> stripped.
	 * </p>
	 *
	 * <p>
	 * The {@code zoneClause} argument can be used to cast the local date
	 * parameters into absolute dates. For example, assuming a stream metadata
	 * table is available under the alias {@literal s}, a {@code zoneClause} of
	 * {@literal AT TIME ZONE s.time_zone} would generate SQl like:
	 * </p>
	 *
	 * <pre>
	 * 	AND datum.ts &gt;= ? AT TIME ZONE s.time_zone
	 * 	AND datum.ts &lt; ? AT TIME ZONE s.time_zone
	 * </pre>
	 *
	 * @param filter
	 *        the search criteria
	 * @param aggregation
	 *        if provided and not {@code None} then treat the time criteria
	 *        column name as {@code ts_start}; otherwise use {@code ts}
	 * @param zoneClause
	 *        if provided, then an extra clause to add after each local date
	 *        parameter placeholder
	 * @param startRoundingMode
	 *        the rounding mode to apply to the start date, or {@code null} for
	 *        none
	 * @param endRoundingMode
	 *        the rounding mode to apply to the end date, or {@code null}
	 * @param buf
	 *        the buffer to append the SQL to
	 * @return the number of JDBC query parameters generated
	 */
	public static int whereLocalDateRange(LocalDateRangeCriteria filter,
			@Nullable Aggregation aggregation, @Nullable String zoneClause,
			@Nullable RoundingMode startRoundingMode, @Nullable RoundingMode endRoundingMode,
			StringBuilder buf) {
		int paramCount = 0;
		if ( filter.getLocalStartDate() != null ) {
			buf.append("\tAND datum.").append(timeColumnName(aggregation)).append(" >= ");
			dateRoundedParameter(aggregation, startRoundingMode, buf);
			if ( zoneClause != null ) {
				buf.append(" ").append(zoneClause);
			}
			buf.append("\n");
			paramCount += 1;
		}
		if ( filter.getLocalEndDate() != null ) {
			buf.append("\tAND datum.").append(timeColumnName(aggregation)).append(" < ");
			dateRoundedParameter(aggregation, endRoundingMode, buf);
			if ( zoneClause != null ) {
				buf.append(" ").append(zoneClause);
			}
			buf.append("\n");
			paramCount += 1;
		}
		return paramCount;
	}

	/**
	 * Generate a rounded date SQL parameter clause.
	 *
	 * <p>
	 * The output is along the lines of {@literal date_trunc('day', ?)}. If no
	 * rounding mode is needed (because {@code roundingMode} is {@code null} or
	 * {@literal UNNECESSARY}) then a simple {@literal ?} placeholder will be
	 * generated.
	 * </p>
	 *
	 * @param aggregation
	 *        the aggregation mode
	 * @param roundingMode
	 *        the rounding mode
	 * @param buf
	 *        the buffer to append the generated SQL to
	 * @throws IllegalArgumentException
	 *         if {@code roundingMode} is not supported
	 */
	@SuppressWarnings("StatementSwitchToExpressionSwitch")
	public static void dateRoundedParameter(@Nullable Aggregation aggregation,
			@Nullable RoundingMode roundingMode, StringBuilder buf) {
		if ( roundingMode == null || roundingMode == RoundingMode.UNNECESSARY || aggregation == null
				|| !(aggregation == Aggregation.Hour || aggregation == Aggregation.Day
						|| aggregation == Aggregation.Month || aggregation == Aggregation.Year) ) {
			buf.append("?");
			return;
		}

		buf.append("date_trunc('").append(sqlDateRoundingInterval(aggregation)).append("', ?");
		switch (roundingMode) {
			case DOWN:
			case FLOOR:
				// nothing more
				break;

			case UP:
			case CEILING:
				buf.append(" + ").append(sqlInterval(aggregation, 1));
				break;

			default:
				throw new IllegalArgumentException(format(
						"The rounding mode %s is not supported for date parameters.", roundingMode));
		}
		buf.append(')');
	}

	/**
	 * Generate a SQL {@literal INTERVAL} clause for an aggregation.
	 *
	 * @param aggregation
	 *        the aggregation
	 * @param count
	 *        the interval count
	 * @return the SQL clause
	 * @throws IllegalArgumentException
	 *         if {@code aggregation} is {@code null} or not supported
	 */
	public static String sqlInterval(Aggregation aggregation, int count) {
		if ( aggregation == null ) {
			throw new IllegalArgumentException("The aggregation argument must not be null.");
		}
		StringBuilder buf = new StringBuilder();
		buf.append("INTERVAL 'P");
		if ( aggregation == Aggregation.Hour ) {
			buf.append('T');
		}
		buf.append(count);
		buf.append(switch (aggregation) {
			case Hour -> 'H';
			case Day -> 'D';
			case Month -> 'M';
			case Year -> 'Y';
			default -> throw new IllegalArgumentException(
					format("The aggregation %s cannot be translated into a SQL interval.", aggregation));
		});
		buf.append("'");
		return buf.toString();
	}

	/**
	 * Get a SQL interval type for an aggregation.
	 *
	 * @param aggregation
	 *        the aggregation to get the type for
	 * @return the type
	 * @throws IllegalArgumentException
	 *         if {@code aggregation} is {@code null} or not supported
	 */
	public static String sqlDateRoundingInterval(Aggregation aggregation) {
		return switch (aggregation) {
			case Hour -> "hour";
			case Day -> "day";
			case Month -> "month";
			case Year -> "year";
			default -> throw new IllegalArgumentException(
					format("The aggregation %s cannot be converted to a SQL interval.", aggregation));
		};
	}

	/**
	 * Prepare a SQL query date range filter.
	 *
	 * @param filter
	 *        the search criteria
	 * @param stmt
	 *        the JDBC statement
	 * @param parameterOffset
	 *        the zero-based starting JDBC statement parameter offset
	 * @return the new JDBC statement parameter offset
	 * @throws SQLException
	 *         if any SQL error occurs
	 * @see CommonJdbcUtils#prepareDateRange(DateRangeCriteria,
	 *      PreparedStatement, int)
	 */
	public static int prepareDateRangeFilter(DateRangeCriteria filter, PreparedStatement stmt,
			int parameterOffset) throws SQLException {
		return CommonJdbcUtils.prepareDateRange(filter, stmt, parameterOffset);
	}

	/**
	 * Prepare a SQL query local date range filter.
	 *
	 * @param filter
	 *        the search criteria
	 * @param stmt
	 *        the JDBC statement
	 * @param parameterOffset
	 *        the zero-based starting JDBC statement parameter offset
	 * @return the new JDBC statement parameter offset
	 * @throws SQLException
	 *         if any SQL error occurs
	 */
	public static int prepareLocalDateRangeFilter(LocalDateRangeCriteria filter, PreparedStatement stmt,
			int parameterOffset) throws SQLException {
		if ( filter.getLocalStartDate() != null ) {
			stmt.setObject(++parameterOffset, filter.getLocalStartDate(), Types.TIMESTAMP);
		}
		if ( filter.getLocalEndDate() != null ) {
			stmt.setObject(++parameterOffset, filter.getLocalEndDate(), Types.TIMESTAMP);
		}
		return parameterOffset;
	}

	/**
	 * Prepare a SQL query limit/offset.
	 *
	 * @param filter
	 *        the search criteria
	 * @param con
	 *        the JDBC connection
	 * @param stmt
	 *        the JDBC statement
	 * @param parameterOffset
	 *        the zero-based starting JDBC statement parameter offset
	 * @return the new JDBC statement parameter offset
	 * @throws SQLException
	 *         if any SQL error occurs
	 * @see CommonJdbcUtils#prepareLimitOffset(PaginationCriteria,
	 *      PreparedStatement, int)
	 */
	public static int preparePaginationFilter(PaginationCriteria filter, Connection con,
			PreparedStatement stmt, int parameterOffset) throws SQLException {
		return CommonJdbcUtils.prepareLimitOffset(filter, stmt, parameterOffset);
	}

	/**
	 * Wrap a SQL query with a {@literal SELECT COUNT(*)} clause.
	 *
	 * @param sql
	 *        the SQL query to wrap
	 * @return the wrapped query
	 * @see CommonSqlUtils#wrappedCountQuery(String)
	 */
	public static String wrappedCountQuery(String sql) {
		return CommonSqlUtils.wrappedCountQuery(sql);
	}

	/**
	 * Generate a cache key out of a stream filter.
	 *
	 * <p>
	 * If the filter defines a single stream ID, then the
	 * {@link UUID#toString()} version of that is returned directly. Otherwise,
	 * the stream IDs are hashed into a SHA-1 digest value, and the hex-encoded
	 * result of that is returned.
	 * </p>
	 *
	 * @param filter
	 *        the filter
	 * @param sortKeyMapping
	 *        the sort mapping to use if sorts are included in the filter
	 * @return the cache key, as a string, or {@code null} if one cannot be
	 *         generated
	 */
	public static @Nullable String streamMetadataCacheKey(StreamMetadataCriteria filter,
			Map<String, String> sortKeyMapping) {
		final UUID[] streamIds = filter.getStreamIds();
		if ( streamIds == null || streamIds.length < 1 ) {
			return null;
		}

		// specialized case for single stream ID: use ID directly as cache key
		if ( streamIds.length == 1 ) {
			return streamIds[0].toString();
		}

		// otherwise, compute SHA1 digest
		try {
			final MessageDigest digest = MessageDigest.getInstance("SHA-1");
			final byte[] buf = new byte[8];
			// for >1 stream ID, sort them for a stable cache key
			final UUID[] sortedStreamIds = new UUID[streamIds.length];
			System.arraycopy(streamIds, 0, sortedStreamIds, 0, sortedStreamIds.length);
			Arrays.sort(sortedStreamIds);
			for ( UUID uuid : sortedStreamIds ) {
				ByteUtils.encodeUnsignedInt64(uuid.getMostSignificantBits(), buf, 0,
						ByteOrdering.BigEndian);
				digest.update(buf);
				ByteUtils.encodeUnsignedInt64(uuid.getLeastSignificantBits(), buf, 0,
						ByteOrdering.BigEndian);
				digest.update(buf);
			}
			if ( filter.getSorts() != null && !filter.getSorts().isEmpty() ) {
				StringBuilder order = new StringBuilder();
				orderBySorts(filter.getSorts(), sortKeyMapping, order);
				digest.update(order.toString().getBytes(StandardCharsets.UTF_8));
			}
			return ByteUtils.encodeHexString(digest.digest(), 0, digest.getDigestLength(), false, true);
		} catch ( NoSuchAlgorithmException e ) {
			log.warn("SHA-1 digest not available; cache key cannot be generated.");
			return null;
		}
	}

	/**
	 * Generate a {@code solardatm.rollup_agg_data()} SQL clause for aggregating
	 * {@code agg_data} rows.
	 *
	 * @param buf
	 *        the buffer to append the SQL to
	 */
	public static void rollupAggDataSql(StringBuilder buf) {
		buf.append("	(solardatm.rollup_agg_data(\n");
		buf.append("		(datum.data_i, datum.data_a, datum.data_s, datum.data_t, datum.stat_i")
				.append(", datum.read_a)::solardatm.agg_data\n");
		buf.append("		ORDER BY datum.ts_start)).*\n");
	}

	/**
	 * Generate SQL {@code WHERE} clause components for a metadata search
	 * filter.
	 *
	 * @param filter
	 *        the filter to use
	 * @param buf
	 *        the buffer to append the SQL to
	 * @return the number of JDBC parameters generated
	 */
	public static int metadataSearchFilterSql(@Nullable SearchFilter filter, StringBuilder buf) {
		if ( filter == null ) {
			return 0;
		}
		final int[] parameterCount = new int[] { 0 };
		final boolean[] withTags = new boolean[] { false };
		filter.walk(new VisitorCallback() {

			private @Nullable SearchFilter root = null;

			@SuppressWarnings("ReferenceEquality")
			@Override
			public boolean visit(SearchFilter node, @Nullable SearchFilter parentNode) {
				if ( parentNode == null ) {
					root = node;
				} else if ( parentNode != root ) {
					// TODO: work on this
					throw new IllegalArgumentException("Nested search filter logic is not supported.");
				}
				if ( node.getFilter() == null ) {
					return true;
				}
				for ( Map.Entry<String, ?> me : node.getFilter().entrySet() ) {
					String path = me.getKey();
					if ( me.getValue() instanceof SearchFilter || path.isEmpty()
							|| me.getValue() == null ) {
						continue;
					}
					if ( "/t".equals(path) ) {
						withTags[0] = true;
					} else {
						if ( node.getLogicOperator() == LogicOperator.AND ) {
							buf.append("\tAND ");
						} else {
							buf.append("\tOR ");
						}
						// generate "json value at path" clause for filter path to match
						buf.append("(s.jdata #>> ?) = ?\n");
						parameterCount[0] += 2;
					}
				}
				return true;
			}
		});
		if ( withTags[0] ) {
			buf.append("	AND solarcommon.json_array_to_text_array(s.jdata -> 't') ");
			if ( filter.getLogicOperator() == LogicOperator.AND ) {
				// generate "array contains value" clause for AND tags to match
				buf.append("@>");
			} else {
				// generate "array overlaps value" clause for OR tags to match
				buf.append("&&");
			}
			buf.append(" ?\n");
			parameterCount[0]++;

		}
		return parameterCount[0];
	}

	/**
	 * Prepare a SQL query local date range filter.
	 *
	 * @param filter
	 *        the search criteria
	 * @param con
	 *        the JDBC connection
	 * @param stmt
	 *        the JDBC statement
	 * @param parameterOffset
	 *        the zero-based starting JDBC statement parameter offset
	 * @return the new JDBC statement parameter offset
	 * @throws SQLException
	 *         if any SQL error occurs
	 */
	@SuppressWarnings("ReferenceEquality")
	public static int prepareMetadataSearchFilter(@Nullable SearchFilter filter, Connection con,
			PreparedStatement stmt, int parameterOffset) throws SQLException {
		if ( filter == null ) {
			return parameterOffset;
		}
		final int[] offset = new int[] { parameterOffset };
		// collect all tags into single array for end
		final List<String> tags = new ArrayList<>();
		try {
			filter.walk(new VisitorCallback() {

				private @Nullable SearchFilter root = null;

				@Override
				public boolean visit(SearchFilter node, @Nullable SearchFilter parentNode) {
					if ( parentNode == null ) {
						root = node;
					} else if ( parentNode != root ) {
						// TODO: work on this
						throw new IllegalArgumentException(
								"Nested search filter logic is not supported.");
					}
					if ( node.getFilter() == null ) {
						return true;
					}
					for ( Map.Entry<String, ?> me : node.getFilter().entrySet() ) {
						String path = me.getKey();
						if ( me.getValue() instanceof SearchFilter || path.isEmpty()
								|| me.getValue() == null ) {
							continue;
						}
						try {
							if ( "/t".equals(path) ) {
								tags.add(me.getValue().toString());
							} else {
								if ( path.charAt(0) == '/' ) {
									path = path.substring(1);
								}
								String[] jsonPath = path.split("/");
								Array array = con.createArrayOf("text", jsonPath);
								stmt.setArray(++offset[0], array);
								array.free();
								stmt.setString(++offset[0], me.getValue().toString());
							}
						} catch ( SQLException e ) {
							throw new RuntimeException(e);
						}
					}
					return true;
				}
			});
		} catch ( RuntimeException e ) {
			if ( e.getCause() instanceof SQLException ) {
				throw (SQLException) e.getCause();
			}
			throw e;
		}
		if ( !tags.isEmpty() ) {
			Array array = con.createArrayOf("text", tags.toArray(String[]::new));
			stmt.setArray(++offset[0], array);
			array.free();
		}
		return offset[0];
	}

}
