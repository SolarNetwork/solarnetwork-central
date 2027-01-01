/* ==================================================================
 * ResetNextCapacityGroupMeasurementDate.java - 1/01/2027 4:00:00 pm
 *
 * Copyright 2027 SolarNetwork.net Dev Team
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
import java.sql.SQLException;
import java.sql.Types;
import org.springframework.jdbc.core.PreparedStatementCreator;
import org.springframework.jdbc.core.SqlProvider;
import net.solarnetwork.central.domain.UserLongCompositePK;
import net.solarnetwork.central.oscp.domain.OscpRole;

/**
 * Update the date from which the measurements of capacity groups can be tried
 * to the current date, after a change of the group or its system.
 *
 * <p>
 * A row that is locked is skipped, so this never waits for a message that is
 * being sent. That updates the date itself when it is done.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
public final class ResetNextCapacityGroupMeasurementDate
		implements PreparedStatementCreator, SqlProvider {

	private final OscpRole type;
	private final UserLongCompositePK id;
	private final boolean system;

	private ResetNextCapacityGroupMeasurementDate(OscpRole type, UserLongCompositePK id,
			boolean system) {
		super();
		this.type = requireNonNullArgument(type, "type");
		this.id = requireNonNullArgument(id, "id");
		this.system = system;
	}

	/**
	 * Create an instance for one capacity group.
	 *
	 * @param type
	 *        the type of system the measurements are sent to
	 * @param groupId
	 *        the ID of the capacity group
	 * @return the new instance
	 * @throws IllegalArgumentException
	 *         if any argument is {@code null}
	 */
	public static ResetNextCapacityGroupMeasurementDate forGroup(OscpRole type,
			UserLongCompositePK groupId) {
		return new ResetNextCapacityGroupMeasurementDate(type, groupId, false);
	}

	/**
	 * Create an instance for all capacity groups of a system.
	 *
	 * @param type
	 *        the type of system the measurements are sent to
	 * @param systemId
	 *        the ID of the system
	 * @return the new instance
	 * @throws IllegalArgumentException
	 *         if any argument is {@code null}
	 */
	public static ResetNextCapacityGroupMeasurementDate forSystem(OscpRole type,
			UserLongCompositePK systemId) {
		return new ResetNextCapacityGroupMeasurementDate(type, systemId, true);
	}

	@Override
	public String getSql() {
		return """
				UPDATE solaroscp.oscp_cg_%1$s_meas
				SET next_at = CURRENT_TIMESTAMP
				WHERE (user_id, cg_id) IN (
					SELECT m.user_id, m.cg_id
					FROM solaroscp.oscp_cg_%1$s_meas m
					INNER JOIN solaroscp.oscp_cg_conf g ON g.user_id = m.user_id AND g.id = m.cg_id
					WHERE g.user_id = ? AND g.%2$s = ?
					FOR UPDATE OF m SKIP LOCKED
				)
				""".formatted(type.getAlias(), system ? type.getAlias() + "_id" : "id");
	}

	@Override
	public PreparedStatement createPreparedStatement(Connection con) throws SQLException {
		PreparedStatement stmt = con.prepareStatement(getSql());
		stmt.setObject(1, id.getUserId(), Types.BIGINT);
		stmt.setObject(2, id.getEntityId(), Types.BIGINT);
		return stmt;
	}

}
