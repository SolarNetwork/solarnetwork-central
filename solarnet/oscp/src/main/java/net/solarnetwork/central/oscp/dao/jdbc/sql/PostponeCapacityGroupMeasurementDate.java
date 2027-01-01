/* ==================================================================
 * PostponeCapacityGroupMeasurementDate.java - 1/01/2027 4:00:00 pm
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
import java.time.Duration;
import org.springframework.jdbc.core.PreparedStatementCreator;
import org.springframework.jdbc.core.SqlProvider;
import net.solarnetwork.central.domain.UserLongCompositePK;
import net.solarnetwork.central.oscp.domain.OscpRole;

/**
 * Update the date from which a measurement can be tried again, after it failed.
 *
 * <p>
 * The delay is as long as the measurement is overdue, within the given limits.
 * A row that is not due any more is not changed, as something else has updated
 * it in the meantime.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
public final class PostponeCapacityGroupMeasurementDate
		implements PreparedStatementCreator, SqlProvider {

	private final OscpRole type;
	private final UserLongCompositePK id;
	private final Duration minimumDelay;
	private final Duration maximumDelay;

	/**
	 * Constructor.
	 *
	 * @param type
	 *        the type of system
	 * @param id
	 *        the ID of the capacity group
	 * @param minimumDelay
	 *        the minimum delay
	 * @param maximumDelay
	 *        the maximum delay
	 * @throws IllegalArgumentException
	 *         if any argument is {@code null} or the entity ID is not assigned
	 */
	public PostponeCapacityGroupMeasurementDate(OscpRole type, UserLongCompositePK id,
			Duration minimumDelay, Duration maximumDelay) {
		super();
		this.type = requireNonNullArgument(type, "type");
		this.id = requireNonNullArgument(id, "id");
		if ( !id.entityIdIsAssigned() ) {
			throw new IllegalArgumentException("The entity ID must be assigned.");
		}
		this.minimumDelay = requireNonNullArgument(minimumDelay, "minimumDelay");
		this.maximumDelay = requireNonNullArgument(maximumDelay, "maximumDelay");
	}

	@Override
	public String getSql() {
		return """
				UPDATE solaroscp.oscp_cg_%1$s_meas m
				SET next_at = CURRENT_TIMESTAMP + LEAST(GREATEST(CURRENT_TIMESTAMP
						- COALESCE(m.meas_at + g.%1$s_meas_secs * INTERVAL '1 second', m.created)
						, ? * INTERVAL '1 second'), ? * INTERVAL '1 second')
				FROM solaroscp.oscp_cg_conf g
				WHERE m.user_id = ? AND m.cg_id = ? AND m.next_at <= CURRENT_TIMESTAMP
					AND g.user_id = m.user_id AND g.id = m.cg_id
				""".formatted(type.getAlias());
	}

	@Override
	public PreparedStatement createPreparedStatement(Connection con) throws SQLException {
		PreparedStatement stmt = con.prepareStatement(getSql());
		stmt.setLong(1, minimumDelay.toSeconds());
		stmt.setLong(2, maximumDelay.toSeconds());
		stmt.setObject(3, id.getUserId(), Types.BIGINT);
		stmt.setObject(4, id.getEntityId(), Types.BIGINT);
		return stmt;
	}

}
