/* ==================================================================
 * SelectCloudIntegrationConfiguration.java - 2/10/2024 8:46:14 am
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

package net.solarnetwork.central.c2c.dao.jdbc.sql;

import static net.solarnetwork.dao.jdbc.CommonJdbcUtils.prepareOptimizedArrayParameter;
import static net.solarnetwork.dao.jdbc.CommonJdbcUtils.prepareOptimizedLikeSubstringParameter;
import static net.solarnetwork.dao.jdbc.CommonJdbcUtils.prepareParameter;
import static net.solarnetwork.dao.jdbc.CommonSqlUtils.whereEqual;
import static net.solarnetwork.dao.jdbc.CommonSqlUtils.whereOptimizedArrayContains;
import static net.solarnetwork.dao.jdbc.CommonSqlUtils.whereOptimizedLike;
import static net.solarnetwork.util.ObjectUtils.requireNonNullArgument;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import org.springframework.jdbc.core.PreparedStatementCreator;
import org.springframework.jdbc.core.SqlProvider;
import net.solarnetwork.central.c2c.dao.CloudIntegrationFilter;
import net.solarnetwork.central.c2c.domain.CloudIntegrationConfiguration;
import net.solarnetwork.dao.jdbc.CommonJdbcUtils;
import net.solarnetwork.dao.jdbc.CommonSqlUtils;
import net.solarnetwork.dao.jdbc.CountPreparedStatementCreatorProvider;

/**
 * Support for SELECT for {@link CloudIntegrationConfiguration} entities.
 *
 * @author matt
 * @version 1.4
 */
public final class SelectCloudIntegrationConfiguration
		implements PreparedStatementCreator, SqlProvider, CountPreparedStatementCreatorProvider {

	/** The {@code fetchSize} property default value. */
	public static final int DEFAULT_FETCH_SIZE = 1000;

	private final CloudIntegrationFilter filter;
	private final int fetchSize;

	/**
	 * Constructor.
	 *
	 * @param filter
	 *        the filter
	 */
	public SelectCloudIntegrationConfiguration(CloudIntegrationFilter filter) {
		this(filter, DEFAULT_FETCH_SIZE);
	}

	/**
	 * Constructor.
	 *
	 * @param filter
	 *        the filter
	 */
	public SelectCloudIntegrationConfiguration(CloudIntegrationFilter filter, int fetchSize) {
		super();
		this.filter = requireNonNullArgument(filter, "filter");
		this.fetchSize = fetchSize;
	}

	@Override
	public String getSql() {
		StringBuilder buf = new StringBuilder();
		sqlCore(buf);
		sqlWhere(buf);
		sqlOrderBy(buf);
		CommonSqlUtils.limitOffset(filter, buf);
		return buf.toString();
	}

	private void sqlCore(StringBuilder buf) {
		buf.append("""
				SELECT ci.user_id, ci.id, ci.created, ci.modified, ci.enabled
					, ci.cname, ci.sident, ci.sprops
				FROM solardin.cin_integration ci
				""");
	}

	private void sqlWhere(StringBuilder buf) {
		StringBuilder where = new StringBuilder();
		int idx = 0;
		if ( filter.hasUserCriteria() ) {
			idx += whereOptimizedArrayContains(filter.getUserIds(), "ci.user_id", where);
		}
		if ( filter.hasIntegrationCriteria() ) {
			idx += whereOptimizedArrayContains(filter.getIntegrationIds(), "ci.id", where);
		}
		if ( filter.hasServiceIdentifierCriteria() ) {
			idx += whereOptimizedArrayContains(filter.getServiceIdentifiers(), "ci.sident", where);
		}
		if ( filter.hasDatumStreamMappingCriteria() || filter.hasDatumStreamCriteria() ) {
			// not a join, because that returns an integration once for each match
			where.append("""
						AND EXISTS (
							SELECT 1
							FROM solardin.cin_datum_stream_map cdsm
					""");
			if ( filter.hasDatumStreamCriteria() ) {
				where.append("""
								INNER JOIN solardin.cin_datum_stream cds ON cds.user_id = cdsm.user_id
									AND cds.map_id = cdsm.id
						""");
			}
			where.append("""
							WHERE cdsm.user_id = ci.user_id
							AND cdsm.int_id = ci.id
					""");
			if ( filter.hasDatumStreamMappingCriteria() ) {
				idx += whereOptimizedArrayContains(filter.getDatumStreamMappingIds(), "cdsm.id", where);
			}
			if ( filter.hasDatumStreamCriteria() ) {
				idx += whereOptimizedArrayContains(filter.getDatumStreamIds(), "cds.id", where);
			}
			where.append("\t)\n");
		}
		if ( filter.hasEnabledCriteria() ) {
			idx += whereEqual(filter.getEnabled(), "ci.enabled", where);
		}
		if ( filter.hasNameCriteria() ) {
			idx += whereOptimizedLike(filter.getNames(), "ci.cname", where);
		}
		if ( idx > 0 ) {
			buf.append("WHERE").append(where.substring(4));
		}
	}

	private void sqlOrderBy(StringBuilder buf) {
		buf.append("ORDER BY ci.user_id, ci.id");
	}

	@Override
	public PreparedStatement createPreparedStatement(Connection con) throws SQLException {
		PreparedStatement stmt = con.prepareStatement(getSql(), ResultSet.TYPE_FORWARD_ONLY,
				ResultSet.CONCUR_READ_ONLY, ResultSet.CLOSE_CURSORS_AT_COMMIT);
		int p = prepareCore(con, stmt, 0);
		CommonJdbcUtils.prepareLimitOffset(filter, stmt, p);
		if ( fetchSize > 0 ) {
			stmt.setFetchSize(fetchSize);
		}
		return stmt;
	}

	private int prepareCore(Connection con, PreparedStatement stmt, int p) throws SQLException {
		if ( filter.hasUserCriteria() ) {
			p = prepareOptimizedArrayParameter(con, stmt, p, filter.getUserIds());
		}
		if ( filter.hasIntegrationCriteria() ) {
			p = prepareOptimizedArrayParameter(con, stmt, p, filter.getIntegrationIds());
		}
		if ( filter.hasServiceIdentifierCriteria() ) {
			p = prepareOptimizedArrayParameter(con, stmt, p, filter.getServiceIdentifiers());
		}
		if ( filter.hasDatumStreamMappingCriteria() ) {
			p = prepareOptimizedArrayParameter(con, stmt, p, filter.getDatumStreamMappingIds());
		}
		if ( filter.hasDatumStreamCriteria() ) {
			p = prepareOptimizedArrayParameter(con, stmt, p, filter.getDatumStreamIds());
		}
		if ( filter.hasEnabledCriteria() ) {
			p = prepareParameter(stmt, p, filter.getEnabled());
		}
		if ( filter.hasNameCriteria() ) {
			p = prepareOptimizedLikeSubstringParameter(stmt, p, filter.getNames());
		}
		return p;
	}

	@Override
	public PreparedStatementCreator countPreparedStatementCreator() {
		return new CountPreparedStatementCreator();
	}

	private final class CountPreparedStatementCreator implements PreparedStatementCreator, SqlProvider {

		@Override
		public String getSql() {
			StringBuilder buf = new StringBuilder();
			sqlCore(buf);
			sqlWhere(buf);
			return CommonSqlUtils.wrappedCountQuery(buf.toString());
		}

		@Override
		public PreparedStatement createPreparedStatement(Connection con) throws SQLException {
			PreparedStatement stmt = con.prepareStatement(getSql());
			prepareCore(con, stmt, 0);
			return stmt;
		}

	}

}
