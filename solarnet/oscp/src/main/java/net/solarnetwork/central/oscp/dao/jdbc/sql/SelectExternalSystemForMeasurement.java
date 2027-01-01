/* ==================================================================
 * SelectExternalSystemForMeasurement.java - 21/08/2022 5:23:34 pm
 *
 * Copyright 2022 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.oscp.dao.jdbc.sql;

import static net.solarnetwork.util.ObjectUtils.requireNonNullArgument;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import org.springframework.jdbc.core.PreparedStatementCreator;
import org.springframework.jdbc.core.SqlProvider;
import net.solarnetwork.central.oscp.dao.LockingFilter;
import net.solarnetwork.central.oscp.domain.OscpRole;
import net.solarnetwork.dao.jdbc.CommonJdbcUtils;
import net.solarnetwork.dao.jdbc.CommonSqlUtils;

/**
 * Select for expired system measurement rows, oldest {@code next_at} first.
 *
 * <p>
 * The {@code next_at} column is indexed, and a claim should only read the first
 * row of the index. The details are looked up with a {@code LATERAL} query with
 * a limit, because the planner might read and sort all rows if it was free to
 * choose the order of the joins.
 * </p>
 *
 * <p>
 * The {@code next_at} date is the earliest one to try, so the query also
 * verifies that a measurement is due. Groups that are not enabled, or without
 * any enabled asset for the type of system, are left out.
 * </p>
 *
 * @author matt
 * @version 1.1
 */
public final class SelectExternalSystemForMeasurement implements PreparedStatementCreator, SqlProvider {

	private static final String[] LOCK_TABLE_NAMES = new String[] { "m" };

	private final OscpRole type;
	private final LockingFilter filter;

	/**
	 * Constructor.
	 *
	 * @param type
	 *        the type of token
	 * @param filter
	 *        the pagination and/or locking criteria to use
	 * @throws IllegalArgumentException
	 *         if any argument is {@code null}
	 */
	public SelectExternalSystemForMeasurement(OscpRole type, LockingFilter filter) {
		super();
		this.type = requireNonNullArgument(type, "type");
		this.filter = requireNonNullArgument(filter, "filter");
	}

	@Override
	public String getSql() {
		final boolean cp = (type == OscpRole.CapacityProvider);
		final StringBuilder buf = new StringBuilder(
				"""
						SELECT s.*
							, %3$s AS cp_meas_at, %4$s AS co_meas_at
						FROM solaroscp.oscp_cg_%1$s_meas m
						INNER JOIN LATERAL (
							SELECT c.id, c.created, c.modified, c.user_id, c.enabled
								, c.fp_id, c.reg_status, c.cname, c.url, c.oscp_ver
								, c.heartbeat_secs, c.meas_styles, NULL::timestamptz AS heartbeat_at, c.offline_at
								, c.sprops
								, g.id, g.created, g.modified, g.user_id, g.enabled, g.cname
								, g.ident, g.cp_meas_secs, g.co_meas_secs, g.cp_id, g.co_id, g.sprops
							FROM solaroscp.oscp_cg_conf g
							INNER JOIN solaroscp.oscp_%1$s_conf c ON c.user_id = g.user_id AND c.id = g.%1$s_id
							WHERE g.user_id = m.user_id AND g.id = m.cg_id
								AND c.reg_status = ascii('r')
								AND c.enabled = TRUE
								AND g.enabled = TRUE
								AND (m.meas_at IS NULL OR m.meas_at + (g.%1$s_meas_secs * INTERVAL '1 second') < CURRENT_TIMESTAMP)
								AND EXISTS (
									SELECT 1
									FROM solaroscp.oscp_asset_conf a
									WHERE a.user_id = g.user_id AND a.cg_id = g.id AND a.audience = %2$d
										AND a.enabled = TRUE
								)
							LIMIT 1
						) s ON TRUE
						WHERE m.next_at <= CURRENT_TIMESTAMP
						ORDER BY m.next_at"""
						.formatted(type.getAlias(), type.getCode(),
								cp ? "m.meas_at" : "NULL::timestamptz",
								cp ? "NULL::timestamptz" : "m.meas_at"));
		CommonSqlUtils.limitOffset(filter, buf);
		if ( filter.isLockResults() ) {
			CommonSqlUtils.forUpdate(filter.isSkipLockedResults(), LOCK_TABLE_NAMES, buf);
		}
		return buf.toString();
	}

	@Override
	public PreparedStatement createPreparedStatement(Connection con) throws SQLException {
		PreparedStatement stmt = con.prepareStatement(getSql(), ResultSet.TYPE_FORWARD_ONLY,
				ResultSet.CONCUR_READ_ONLY, ResultSet.CLOSE_CURSORS_AT_COMMIT);
		CommonJdbcUtils.prepareLimitOffset(filter, stmt, 0);
		return stmt;
	}

}
