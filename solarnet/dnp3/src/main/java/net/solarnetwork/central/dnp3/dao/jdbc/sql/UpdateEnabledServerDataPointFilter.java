/* ==================================================================
 * UpdateEnabledServerFilter.java - 8/08/2023 8:29:22 am
 *
 * Copyright 2023 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.dnp3.dao.jdbc.sql;

import static net.solarnetwork.dao.jdbc.CommonJdbcUtils.prepareOptimizedArrayParameter;
import static net.solarnetwork.dao.jdbc.CommonSqlUtils.whereOptimizedArrayContains;
import static net.solarnetwork.util.ObjectUtils.requireNonNullArgument;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import org.jspecify.annotations.Nullable;
import org.springframework.jdbc.core.PreparedStatementCreator;
import org.springframework.jdbc.core.SqlProvider;
import net.solarnetwork.central.dnp3.dao.ServerDataPointFilter;

/**
 * Update the enabled flag of server data point-related entities.
 *
 * @author matt
 * @version 1.1
 */
public final class UpdateEnabledServerDataPointFilter implements PreparedStatementCreator, SqlProvider {

	private final String tableName;
	private final String serverIdColumnName;
	private final String sourceIdColumnName;
	private final Long userId;
	private final @Nullable ServerDataPointFilter filter;
	private final boolean enabled;

	/**
	 * Constructor.
	 *
	 * @param tableName
	 *        the table name to update
	 * @param serverIdColumnName
	 *        the server ID column name
	 * @param sourceIdColumnName
	 *        the source ID (or control ID) column name
	 * @param userId
	 *        the user ID of the entity to update
	 * @param filter
	 *        the optional filter
	 * @param enabled
	 *        the desired enabled state
	 * @throws IllegalArgumentException
	 *         if any argument other than {@code filter} is {@code null}
	 */
	public UpdateEnabledServerDataPointFilter(String tableName, String serverIdColumnName,
			String sourceIdColumnName, Long userId, @Nullable ServerDataPointFilter filter,
			boolean enabled) {
		super();
		this.tableName = requireNonNullArgument(tableName, "tableName");
		this.serverIdColumnName = requireNonNullArgument(serverIdColumnName, "serverIdColumnName");
		this.sourceIdColumnName = requireNonNullArgument(sourceIdColumnName, "sourceIdColumnName");
		this.userId = requireNonNullArgument(userId, "userId");
		this.filter = filter;
		this.enabled = enabled;
	}

	@Override
	public String getSql() {
		StringBuilder buf = new StringBuilder();
		sqlCore(buf);
		sqlWhere(buf);

		return buf.toString();
	}

	private void sqlCore(StringBuilder buf) {
		buf.append("""
				UPDATE %s
				SET enabled = ?, modified = CURRENT_TIMESTAMP
				WHERE user_id = ?
				""".formatted(tableName));
	}

	private void sqlWhere(StringBuilder where) {
		if ( filter == null ) {
			return;
		}
		if ( filter.hasServerCriteria() ) {
			whereOptimizedArrayContains(filter.getServerIds(), serverIdColumnName, where);
		}
		if ( filter.hasIdentifierCriteria() ) {
			whereOptimizedArrayContains(filter.getIdentifiers(), "ident", where);
		}
		if ( filter.hasIndexCriteria() ) {
			whereOptimizedArrayContains(filter.getIndexes(), "idx", where);
		}
		if ( filter.hasNodeCriteria() ) {
			whereOptimizedArrayContains(filter.getNodeIds(), "node_id", where);
		}
		if ( filter.hasSourceCriteria() ) {
			whereOptimizedArrayContains(filter.getSourceIds(), sourceIdColumnName, where);
		}
		if ( filter.hasEnabledCriteria() ) {
			where.append("\tAND enabled = ?\n");
		}
	}

	@Override
	public PreparedStatement createPreparedStatement(Connection con) throws SQLException {
		PreparedStatement stmt = con.prepareStatement(getSql());
		int p = 0;
		stmt.setBoolean(++p, enabled);
		stmt.setObject(++p, userId);
		if ( filter != null ) {
			p = prepareWhere(con, stmt, p);
		}
		return stmt;
	}

	private int prepareWhere(Connection con, PreparedStatement stmt, int p) throws SQLException {
		if ( filter == null ) {
			return p;
		}
		if ( filter.hasServerCriteria() ) {
			p = prepareOptimizedArrayParameter(con, stmt, p, filter.getServerIds());
		}
		if ( filter.hasIdentifierCriteria() ) {
			p = prepareOptimizedArrayParameter(con, stmt, p, filter.getIdentifiers());
		}
		if ( filter.hasIndexCriteria() ) {
			p = prepareOptimizedArrayParameter(con, stmt, p, filter.getIndexes());
		}
		if ( filter.hasNodeCriteria() ) {
			p = prepareOptimizedArrayParameter(con, stmt, p, filter.getNodeIds());
		}
		if ( filter.hasSourceCriteria() ) {
			p = prepareOptimizedArrayParameter(con, stmt, p, filter.getSourceIds());
		}
		if ( filter.hasEnabledCriteria() ) {
			stmt.setBoolean(++p, filter.enabled());
		}
		return p;
	}

}
