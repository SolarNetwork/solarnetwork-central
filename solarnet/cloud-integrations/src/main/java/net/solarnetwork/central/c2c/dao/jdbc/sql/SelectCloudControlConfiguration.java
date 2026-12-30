/* ==================================================================
 * SelectCloudControlConfiguration.java - 3/11/2025 7:51:24 am
 *
 * Copyright 2025 SolarNetwork.net Dev Team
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
import net.solarnetwork.central.c2c.dao.CloudControlFilter;
import net.solarnetwork.central.c2c.domain.CloudControlConfiguration;
import net.solarnetwork.dao.jdbc.CommonJdbcUtils;
import net.solarnetwork.dao.jdbc.CommonSqlUtils;
import net.solarnetwork.dao.jdbc.CountPreparedStatementCreatorProvider;

/**
 * Support for SELECT for {@link CloudControlConfiguration} entities.
 *
 * @author matt
 * @version 1.1
 */
public class SelectCloudControlConfiguration
		implements PreparedStatementCreator, SqlProvider, CountPreparedStatementCreatorProvider {

	/** The {@code fetchSize} property default value. */
	public static final int DEFAULT_FETCH_SIZE = 1000;

	private final CloudControlFilter filter;
	private final int fetchSize;

	/**
	 * Constructor.
	 *
	 * @param filter
	 *        the filter
	 */
	public SelectCloudControlConfiguration(CloudControlFilter filter) {
		this(filter, DEFAULT_FETCH_SIZE);
	}

	/**
	 * Constructor.
	 *
	 * @param filter
	 *        the filter
	 */
	public SelectCloudControlConfiguration(CloudControlFilter filter, int fetchSize) {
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
				SELECT cc.user_id, cc.id, cc.created, cc.modified, cc.enabled
					, cc.cname, cc.sident
					, cc.int_id, cc.node_id, cc.control_id, cc.cref
					, cc.sprops
				FROM solardin.cin_control cc
				""");
	}

	private void sqlWhere(StringBuilder buf) {
		StringBuilder where = new StringBuilder();
		int idx = 0;
		if ( filter.hasUserCriteria() ) {
			idx += whereOptimizedArrayContains(filter.getUserIds(), "cc.user_id", where);
		}
		if ( filter.hasCloudControlCriteria() ) {
			idx += whereOptimizedArrayContains(filter.getCloudControlIds(), "cc.id", where);
		}
		if ( filter.hasNodeCriteria() ) {
			idx += whereOptimizedArrayContains(filter.getNodeIds(), "cc.node_id", where);
		}
		if ( filter.hasControlCriteria() ) {
			idx += whereOptimizedArrayContains(filter.getControlIds(), "cc.control_id", where);
		}
		if ( filter.hasIntegrationCriteria() ) {
			idx += whereOptimizedArrayContains(filter.getIntegrationIds(), "cc.int_id", where);
		}
		if ( filter.hasServiceIdentifierCriteria() ) {
			idx += whereOptimizedArrayContains(filter.getServiceIdentifiers(), "cc.sident", where);
		}
		if ( filter.hasEnabledCriteria() ) {
			idx += whereEqual(filter.getEnabled(), "cc.enabled", where);
		}
		if ( filter.hasNameCriteria() ) {
			idx += whereOptimizedLike(filter.getNames(), "cc.cname", where);
		}
		if ( idx > 0 ) {
			buf.append("WHERE").append(where.substring(4));
		}
	}

	private void sqlOrderBy(StringBuilder buf) {
		buf.append("ORDER BY cc.user_id, cc.id");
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
		if ( filter.hasCloudControlCriteria() ) {
			p = prepareOptimizedArrayParameter(con, stmt, p, filter.getCloudControlIds());
		}
		if ( filter.hasNodeCriteria() ) {
			p = prepareOptimizedArrayParameter(con, stmt, p, filter.getNodeIds());
		}
		if ( filter.hasControlCriteria() ) {
			p = prepareOptimizedArrayParameter(con, stmt, p, filter.getControlIds());
		}
		if ( filter.hasIntegrationCriteria() ) {
			p = prepareOptimizedArrayParameter(con, stmt, p, filter.getIntegrationIds());
		}
		if ( filter.hasServiceIdentifierCriteria() ) {
			p = prepareOptimizedArrayParameter(con, stmt, p, filter.getServiceIdentifiers());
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
