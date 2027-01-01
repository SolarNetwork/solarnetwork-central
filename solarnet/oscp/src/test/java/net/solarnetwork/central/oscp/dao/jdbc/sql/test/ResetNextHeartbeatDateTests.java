/* ==================================================================
 * ResetNextHeartbeatDateTests.java - 1/01/2027 5:30:00 pm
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

package net.solarnetwork.central.oscp.dao.jdbc.sql.test;

import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static org.assertj.core.api.BDDAssertions.and;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Types;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import net.solarnetwork.central.domain.UserLongCompositePK;
import net.solarnetwork.central.oscp.dao.jdbc.sql.ResetNextHeartbeatDate;
import net.solarnetwork.central.oscp.domain.OscpRole;

/**
 * Test cases for the {@link ResetNextHeartbeatDate} class.
 *
 * @author matt
 * @version 1.0
 */
@SuppressWarnings("static-access")
@ExtendWith(MockitoExtension.class)
public class ResetNextHeartbeatDateTests {

	@Mock
	private Connection con;

	@Mock
	private PreparedStatement stmt;

	@Captor
	private ArgumentCaptor<String> sqlCaptor;

	@Test
	public void capacityProvider() throws SQLException {
		// GIVEN
		final var id = new UserLongCompositePK(randomLong(), randomLong());
		given(con.prepareStatement(any())).willReturn(stmt);

		// WHEN
		PreparedStatement result = new ResetNextHeartbeatDate(OscpRole.CapacityProvider, id)
				.createPreparedStatement(con);

		// THEN
		then(con).should().prepareStatement(sqlCaptor.capture());
		then(stmt).should().setObject(1, id.getUserId(), Types.BIGINT);
		then(stmt).should().setObject(2, id.getEntityId(), Types.BIGINT);
		// @formatter:off
		and.then(sqlCaptor.getValue())
			.as("SQL generated")
			.isEqualTo("""
				UPDATE solaroscp.oscp_cp_heartbeat
				SET next_at = CURRENT_TIMESTAMP
				WHERE (user_id, id) IN (
					SELECT user_id, id
					FROM solaroscp.oscp_cp_heartbeat
					WHERE user_id = ? AND id = ?
					FOR UPDATE SKIP LOCKED
				)
				""")
			;
		and.then(result)
			.as("Connection statement returned")
			.isSameAs(stmt)
			;
		// @formatter:on
	}

	@Test
	public void capacityOptimizer() throws SQLException {
		// GIVEN
		final var id = new UserLongCompositePK(randomLong(), randomLong());
		given(con.prepareStatement(any())).willReturn(stmt);

		// WHEN
		PreparedStatement result = new ResetNextHeartbeatDate(OscpRole.CapacityOptimizer, id)
				.createPreparedStatement(con);

		// THEN
		then(con).should().prepareStatement(sqlCaptor.capture());
		then(stmt).should().setObject(1, id.getUserId(), Types.BIGINT);
		then(stmt).should().setObject(2, id.getEntityId(), Types.BIGINT);
		// @formatter:off
		and.then(sqlCaptor.getValue())
			.as("SQL generated")
			.isEqualTo("""
				UPDATE solaroscp.oscp_co_heartbeat
				SET next_at = CURRENT_TIMESTAMP
				WHERE (user_id, id) IN (
					SELECT user_id, id
					FROM solaroscp.oscp_co_heartbeat
					WHERE user_id = ? AND id = ?
					FOR UPDATE SKIP LOCKED
				)
				""")
			;
		and.then(result)
			.as("Connection statement returned")
			.isSameAs(stmt)
			;
		// @formatter:on
	}

}
